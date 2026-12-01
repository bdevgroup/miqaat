/**
 * IslamHouse v3 library client — Phase 3.
 *
 * Endpoints (verified live against api3.islamhouse.com on 2026-11-30):
 *   - list items:  GET /v3/{key}/main/{type}/{flang}/{slang}/{pageNum}/{limit}/json
 *                  type in {showall, books, articles, audios, videos, fatwa};
 *                  flang = interface/display language (the user's), slang =
 *                  "showall" (any source language). limit max 50.
 *                  -> { data: [ { id, title, type, description,
 *                       source_language, translated_language, num_attachments,
 *                       image, prepared_by: [{ id, title, type, kind }] } ] }
 *   - item details: GET /v3/{key}/main/get-item/{id}/{lang}/json
 *                  -> { id, title, description, full_description, type,
 *                       translation_language, source_language, locales,
 *                       prepared_by: [...],
 *                       attachments: [{ order, size, extension_type,
 *                                       description, url }] }
 *                  attachments[].url is a direct CDN link (mp3/pdf/...), so no
 *                  separate attachment call is needed.
 *   - authors:     GET /v3/{key}/main/get-authors-data/{type}/{kind}/{sorttype}/{lang}/{pageNum}/{limit}/json
 *                  (type=showall, kind=showall, sorttype=countdesc)
 *                  -> { links: {...}, data: [{ id, title, items_count, description }] }
 *
 * api_key: every v3 request takes a `key` path segment. IslamHouse publishes a
 * free public key in its API overview ("It's free to use"), used here as the
 * default so the library works out of the box. A caller may inject its own key
 * (e.g. a higher-tier gateway key, pending) via `apiKey`; it is NEVER hardcoded
 * as a secret, only this documented public default is baked in. The client
 * degrades gracefully: with or without an injected key it returns whatever the
 * public endpoints give, and never crashes when no injected key is set.
 *
 * Caching contract (Appendix 6, constraint 4): read cache first and return on a
 * hit; on a miss fetch, write through, and return; on a network failure fall
 * back to any cached copy before throwing. Library metadata is stable, so
 * entries are long-lived. The api_key is deliberately kept OUT of the cache key
 * so rotating the key does not orphan the cache (the same item is the same item
 * whichever key fetched it).
 *
 * Platform rule: zero platform imports. Dependencies are injected.
 */
import type { ContentCache, HttpClient } from './ports';
import type {
  Attributed,
  Attribution,
  LibraryAttachment,
  LibraryAuthor,
  LibraryItem,
} from './types';

const BASE = 'https://api3.islamhouse.com/v3';
const DEFAULT_TIMEOUT_MS = 10_000;
/** First page is plenty for an opt-in browse surface. v3 caps limit at 50. */
const LIST_LIMIT = 40;

/**
 * IslamHouse's documented free, public API key (from the v3 API overview,
 * labelled "It's free to use"). This is NOT a secret and carries no account of
 * ours; it is the published demo/public key, baked in only so the library has
 * a working default. A real/gateway key, when one exists, is injected via
 * `IslamHouseDeps.apiKey` and overrides this.
 */
export const ISLAMHOUSE_PUBLIC_KEY = 'paV29H2gm56kvLPy';

/** Item type slugs the v3 API understands. `showall` = every type. Exposed so
 *  callers (and the UI) share one vocabulary rather than hardcoding strings. */
export const LIBRARY_TYPES = ['showall', 'books', 'articles', 'audios', 'videos', 'fatwa'] as const;
export type LibraryType = (typeof LIBRARY_TYPES)[number];

export interface IslamHouseClient {
  /** List items of a type in a language (first page). `type` defaults to
   *  "showall"; unknown types are passed through to the API untouched. */
  listItems(opts: { type: string; language: string }): Promise<LibraryItem[]>;
  /** Full details for one item (incl. attachments), wrapped with attribution. */
  item(id: string, language: string): Promise<Attributed<LibraryItem>>;
  /** List authors/sources (first page), most prolific first. Additive to the
   *  Appendix 6 surface; the seams are untouched. */
  listAuthors(language: string): Promise<LibraryAuthor[]>;
}

export interface IslamHouseDeps {
  http: HttpClient;
  cache: ContentCache;
  /** Optional injected api_key (e.g. a gateway key). Falls back to the
   *  documented public key. Injected, never a hardcoded secret. */
  apiKey?: string;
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

function asInt(v: unknown): number {
  const n = Number(v);
  return Number.isFinite(n) ? Math.trunc(n) : 0;
}

/** The v3 API signals an empty result as `{ "error": "...There is no Data" }`
 *  with HTTP 200. Treat that as an empty list rather than a parse failure. */
function isNoData(body: unknown): boolean {
  return isRecord(body) && typeof body.error === 'string';
}

/** Map a v3 `prepared_by` list into display author + publisher. `kind` is one
 *  of author/writer/translator/source/publisher/...; we surface a human author
 *  and a publisher/source, preferring the most specific match. */
function peopleFrom(preparedBy: unknown): { author: string; publisher: string } {
  let author = '';
  let publisher = '';
  if (Array.isArray(preparedBy)) {
    for (const p of preparedBy) {
      if (!isRecord(p)) continue;
      const kind = asString(p.kind).toLowerCase();
      const title = asString(p.title);
      if (!title) continue;
      if (!author && (kind === 'author' || kind === 'writer' || kind === 'translator')) {
        author = title;
      } else if (!publisher && (kind === 'source' || kind === 'publisher')) {
        publisher = title;
      }
    }
    // Fallback: if nothing matched a known kind, use the first named person as
    // the author so an item is never shown entirely uncredited.
    if (!author && !publisher) {
      for (const p of preparedBy) {
        if (isRecord(p) && asString(p.title)) {
          author = asString(p.title);
          break;
        }
      }
    }
  }
  return { author, publisher };
}

/** File extension -> attachment kind, for choosing a player vs an open link. */
function attachmentKind(extension: string): LibraryAttachment['kind'] {
  const ext = extension.toLowerCase();
  if (ext === 'mp3' || ext === 'wav' || ext === 'aac' || ext === 'm4a' || ext === 'ogg') {
    return 'audio';
  }
  if (ext === 'pdf') return 'pdf';
  if (ext === 'mp4' || ext === 'mkv' || ext === 'webm' || ext === 'mov') return 'video';
  if (ext === 'doc' || ext === 'docx' || ext === 'epub' || ext === 'txt') return 'document';
  return 'other';
}

function parseAttachments(body: unknown): LibraryAttachment[] {
  if (!isRecord(body) || !Array.isArray(body.attachments)) return [];
  const out: LibraryAttachment[] = [];
  for (const row of body.attachments) {
    if (!isRecord(row)) continue;
    const url = asString(row.url);
    if (!url) continue;
    out.push({
      url,
      kind: attachmentKind(asString(row.extension_type)),
      label: asString(row.description),
      sizeLabel: asString(row.size),
    });
  }
  return out;
}

/** Canonical islamhouse.com page for an item, in a language. The type-agnostic
 *  `/p/{id}/` permalink is used (verified to resolve), so we need not know the
 *  item's type to cite it. */
function itemSourceUrl(id: string, lang: string): string {
  return `https://islamhouse.com/${lang}/p/${id}/`;
}

/** Map one raw list/detail row into a LibraryItem. Returns null if it has no
 *  id or title (dropped from a list; thrown for a single-item fetch). */
function parseItem(row: unknown, lang: string, withAttachments: boolean): LibraryItem | null {
  if (!isRecord(row)) return null;
  const id = asString(row.id);
  const title = asString(row.title);
  if (!id || !title) return null;
  const { author, publisher } = peopleFrom(row.prepared_by);
  return {
    id,
    title,
    language: asString(row.translation_language) || asString(row.translated_language) || lang,
    type: asString(row.type),
    description: asString(row.full_description) || asString(row.description),
    author,
    publisher,
    sourceUrl: itemSourceUrl(id, lang),
    attachments: withAttachments ? parseAttachments(row) : [],
  };
}

function parseItemList(body: unknown, lang: string): LibraryItem[] {
  if (isNoData(body)) return [];
  if (!isRecord(body) || !Array.isArray(body.data)) {
    throw new Error('IslamHouse: malformed item list (no data array)');
  }
  const out: LibraryItem[] = [];
  for (const row of body.data) {
    const item = parseItem(row, lang, false);
    if (item) out.push(item);
  }
  return out;
}

function parseAuthors(body: unknown): LibraryAuthor[] {
  if (isNoData(body)) return [];
  if (!isRecord(body) || !Array.isArray(body.data)) {
    throw new Error('IslamHouse: malformed authors list (no data array)');
  }
  const out: LibraryAuthor[] = [];
  for (const row of body.data) {
    if (!isRecord(row)) continue;
    const id = asString(row.id);
    const title = asString(row.title);
    if (!id || !title) continue;
    out.push({
      id,
      title,
      itemsCount: asInt(row.items_count),
      description: asString(row.description),
    });
  }
  return out;
}

// --- attribution ----------------------------------------------------------

function buildAttribution(item: LibraryItem): Attribution {
  const attribution: Attribution = {
    platform: 'IslamHouse.com',
    language: item.language,
    sourceUrl: item.sourceUrl,
  };
  if (item.author) attribution.author = item.author;
  if (item.publisher) attribution.publisher = item.publisher;
  return attribution;
}

/** Attribution for a plain list (no single author of its own): cite the
 *  platform and the served language so a cached list opens offline credited. */
function listAttribution(lang: string): Attribution {
  return {
    platform: 'IslamHouse.com',
    language: lang,
    sourceUrl: `https://islamhouse.com/${lang}/`,
  };
}

// --- client ---------------------------------------------------------------

export function createIslamHouseClient(deps: IslamHouseDeps): IslamHouseClient {
  const { http, cache } = deps;
  const key = deps.apiKey && deps.apiKey.trim() ? deps.apiKey.trim() : ISLAMHOUSE_PUBLIC_KEY;

  /** Cache-first read-through. The cache key is key-agnostic (no api_key in
   *  it) so rotating the key never orphans cached content. */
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
    async listItems(opts: { type: string; language: string }): Promise<LibraryItem[]> {
      const type = opts.type && opts.type.trim() ? opts.type.trim() : 'showall';
      const lang = opts.language;
      // flang = the user's language; slang = showall (any original language).
      const url =
        `${BASE}/${encodeURIComponent(key)}/main/${encodeURIComponent(type)}/` +
        `${encodeURIComponent(lang)}/showall/1/${LIST_LIMIT}/json`;
      const res = await readThrough<LibraryItem[]>(
        `islamhouse:list:${type}:${lang}`,
        url,
        (body) => parseItemList(body, lang),
        listAttribution(lang),
      );
      return res.data;
    },

    async item(id: string, language: string): Promise<Attributed<LibraryItem>> {
      const url =
        `${BASE}/${encodeURIComponent(key)}/main/get-item/` +
        `${encodeURIComponent(id)}/${encodeURIComponent(language)}/json`;
      const cacheKey = `islamhouse:item:${language}:${id}`;
      const cached = await cache.get<LibraryItem>(cacheKey);
      if (cached) {
        return { data: cached.value, attribution: cached.attribution };
      }
      try {
        const body = await http.getJson(url, { timeoutMs: DEFAULT_TIMEOUT_MS });
        if (isNoData(body)) {
          throw new Error(`IslamHouse: item ${id} not found`);
        }
        const item = parseItem(body, language, true);
        if (!item) {
          throw new Error('IslamHouse: malformed item (no id/title)');
        }
        const attribution = buildAttribution(item);
        await cache.set(cacheKey, item, attribution);
        return { data: item, attribution };
      } catch (err) {
        const fallback = await cache.get<LibraryItem>(cacheKey);
        if (fallback) {
          return { data: fallback.value, attribution: fallback.attribution };
        }
        throw err;
      }
    },

    async listAuthors(language: string): Promise<LibraryAuthor[]> {
      const url =
        `${BASE}/${encodeURIComponent(key)}/main/get-authors-data/` +
        `showall/showall/countdesc/${encodeURIComponent(language)}/1/${LIST_LIMIT}/json`;
      const res = await readThrough<LibraryAuthor[]>(
        `islamhouse:authors:${language}`,
        url,
        parseAuthors,
        listAttribution(language),
      );
      return res.data;
    },
  };
}
