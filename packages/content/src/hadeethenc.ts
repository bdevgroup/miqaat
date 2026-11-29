/**
 * HadeethEnc client — Phase 2.
 *
 * Endpoints (verified live against hadeethenc.com on 2026-11-28):
 *   - categories:  GET /api/v1/categories/list/?language={lang}
 *                  → RawCategory[]  (flat list; each row has id, title,
 *                    hadeeths_count, parent_id)
 *   - one hadith:  GET /api/v1/hadeeths/one/?language={lang}&id={id}
 *                  → RawHadith  (object with hadeeth, hadeeth_ar, explanation,
 *                    attribution, grade, title, ...)
 *   - list in a category (used only to seed a "hadith of the day" / browse):
 *                  GET /api/v1/hadeeths/list/?language={lang}&category_id={id}&page={n}&per_page={m}
 *                  → { data: [{ id, title, translations }], ... }
 *
 * Shape notes (narrowed defensively at the boundary, never trusted):
 *   - `one` returns the translation in `hadeeth` and the Arabic source in
 *     `hadeeth_ar`. We map text=hadeeth_ar (original), translation=hadeeth
 *     (served language), explanation=explanation, plus title and grade.
 *   - `references` carries the narration attribution and the grade line, which
 *     is where HadeethEnc puts a hadith's provenance.
 *
 * Caching contract (Appendix 6, constraint 4): read cache first and return on
 * a hit; on a miss fetch, write through, and return; on a network failure fall
 * back to any cached copy before throwing. Hadith text is stable, so entries do
 * not auto-expire here. Categories are cached too (plain list, no attribution
 * payload of their own) so the browse UI works offline after a first load.
 */
import type { ContentCache, HttpClient } from './ports';
import type { Attributed, Attribution, Category, Hadith, HadithListItem } from './types';

const BASE = 'https://hadeethenc.com/api/v1';
const DEFAULT_TIMEOUT_MS = 10_000;
/** Page size for a category listing — a "small browsable collection", not a
 *  full index, so one page is plenty. */
const LIST_PER_PAGE = 20;

export interface HadeethEncClient {
  categories(lang: string): Promise<Category[]>;
  /** First page of hadiths in a category, for a browsable index. Additive to
   *  the Phase 1 surface (categories + byId); the seams are untouched. */
  list(categoryId: string, lang: string): Promise<HadithListItem[]>;
  byId(id: number, lang: string): Promise<Attributed<Hadith>>;
}

export interface HadeethEncDeps {
  http: HttpClient;
  cache: ContentCache;
}

// --- narrowing helpers (untrusted wire shapes) ----------------------------

function isRecord(v: unknown): v is Record<string, unknown> {
  return typeof v === 'object' && v !== null;
}

function asString(v: unknown): string {
  if (typeof v === 'string') return v;
  if (typeof v === 'number') return String(v);
  return '';
}

/** HadeethEnc `hints` arrive as a JSON array of benefit strings (or, on some
 *  rows, a stringified array). Not part of our Hadith shape, but harmless to
 *  ignore. Kept as a note for future use. */

function parseCategories(body: unknown): Category[] {
  if (!Array.isArray(body)) {
    throw new Error('HadeethEnc: malformed categories (not an array)');
  }
  const out: Category[] = [];
  for (const row of body) {
    if (!isRecord(row)) continue;
    const id = asString(row.id);
    const title = asString(row.title);
    if (!id || !title) continue;
    out.push({ id, title });
  }
  return out;
}

/** Parse a category listing (`{ data: [{ id, title }], ... }`). Rows missing
 *  an id or title are dropped rather than crashing the whole list. */
function parseList(body: unknown): HadithListItem[] {
  if (!isRecord(body) || !Array.isArray(body.data)) {
    throw new Error('HadeethEnc: malformed hadith list (no data array)');
  }
  const out: HadithListItem[] = [];
  for (const row of body.data) {
    if (!isRecord(row)) continue;
    const id = Number(row.id);
    const title = asString(row.title);
    if (!Number.isFinite(id) || !title) continue;
    out.push({ id, title });
  }
  return out;
}

/** Map the raw `one` response into our Hadith. Throws if the core text is
 *  missing, so an empty hadith is never cached or rendered. */
function parseHadith(body: unknown, id: number): Hadith {
  if (!isRecord(body)) {
    throw new Error('HadeethEnc: malformed hadith (not an object)');
  }
  const arabic = asString(body.hadeeth_ar);
  const translation = asString(body.hadeeth);
  // Arabic source is the canonical text; a response with neither Arabic nor a
  // translation is unusable.
  const text = arabic || translation;
  if (!text) {
    throw new Error('HadeethEnc: malformed hadith (no hadeeth text)');
  }
  const attribution = asString(body.attribution);
  const grade = asString(body.grade);
  const references = [attribution, grade].filter((s) => s.length > 0);
  return {
    id,
    text,
    translation,
    explanation: asString(body.explanation),
    references,
    title: asString(body.title),
    grade,
  };
}

// --- attribution ----------------------------------------------------------

/** Canonical HadeethEnc browse URL for a hadith in a language. Verified live:
 *  https://hadeethenc.com/{lang}/browse/hadith/{id} resolves 200. */
function hadithSourceUrl(id: number, lang: string): string {
  return `https://hadeethenc.com/${lang}/browse/hadith/${id}`;
}

function buildAttribution(id: number, lang: string): Attribution {
  return {
    platform: 'HadeethEnc.com',
    language: lang,
    sourceUrl: hadithSourceUrl(id, lang),
  };
}

// --- client ---------------------------------------------------------------

export function createHadeethEncClient(deps: HadeethEncDeps): HadeethEncClient {
  const { http, cache } = deps;

  async function readThrough<T>(
    cacheKey: string,
    url: string,
    parse: (body: unknown) => T,
    attribution: Attribution,
  ): Promise<Attributed<T>> {
    const cached = await cache.get<T>(cacheKey);
    if (cached) {
      return { data: cached.value, attribution: cached.attribution };
    }
    try {
      const body = await http.getJson(url, { timeoutMs: DEFAULT_TIMEOUT_MS });
      const value = parse(body);
      await cache.set(cacheKey, value, attribution);
      return { data: value, attribution };
    } catch (err) {
      const fallback = await cache.get<T>(cacheKey);
      if (fallback) {
        return { data: fallback.value, attribution: fallback.attribution };
      }
      throw err;
    }
  }

  return {
    async categories(lang: string): Promise<Category[]> {
      // Categories carry no per-item attribution of their own; cache them with
      // a platform citation so the browse list opens offline after first load.
      const attribution = buildAttribution(0, lang);
      const res = await readThrough<Category[]>(
        `hadeethenc:categories:${lang}`,
        `${BASE}/categories/list/?language=${encodeURIComponent(lang)}`,
        parseCategories,
        attribution,
      );
      return res.data;
    },

    async list(categoryId: string, lang: string): Promise<HadithListItem[]> {
      const attribution = buildAttribution(0, lang);
      const res = await readThrough<HadithListItem[]>(
        `hadeethenc:list:${lang}:${categoryId}`,
        `${BASE}/hadeeths/list/?language=${encodeURIComponent(lang)}` +
          `&category_id=${encodeURIComponent(categoryId)}&page=1&per_page=${LIST_PER_PAGE}`,
        parseList,
        attribution,
      );
      return res.data;
    },

    async byId(id: number, lang: string): Promise<Attributed<Hadith>> {
      const attribution = buildAttribution(id, lang);
      return readThrough<Hadith>(
        `hadeethenc:one:${lang}:${id}`,
        `${BASE}/hadeeths/one/?language=${encodeURIComponent(lang)}&id=${encodeURIComponent(String(id))}`,
        (body) => parseHadith(body, id),
        attribution,
      );
    },
  };
}
