/**
 * QuranEnc client (Phase 1).
 *
 * Endpoints (verified live against quranenc.com on 2026-11-28):
 *   - full surah:  GET /api/v1/translation/sura/{translation_key}/{sura}
 *                  → { result: RawAya[] }
 *   - single ayah: GET /api/v1/translation/aya/{translation_key}/{sura}/{aya}
 *                  → { result: RawAya }
 *   - translation list: GET /api/v1/translations/list
 *                  → { translations: RawTranslationInfo[] }
 *
 * Caching contract (Appendix 6, constraint 4): read cache first and return
 * immediately on a hit; on a miss, fetch, write through, and return; on a
 * network failure, fall back to any cached copy before throwing. Quran text
 * is immutable, so a cached entry is good indefinitely and never auto-expires
 * here. A translation-version bump is handled by the caller invalidating the
 * cache (the stored version travels with every entry for exactly this).
 */
import type { ContentCache, HttpClient } from './ports';
import type { Attributed, Attribution, Ayah, TranslationInfo } from './types';

const BASE = 'https://quranenc.com/api/v1';
const DEFAULT_TIMEOUT_MS = 10_000;

/** Hard fallback key, used when no configured key matches an app language.
 *  English Saheeh is complete, widely trusted, and always present. */
const FALLBACK_KEY = 'english_saheeh';

/**
 * Default app-language → translation-key map.
 *
 * Keys verified live against the QuranEnc list/translation endpoints on
 * 2026-11-28. `arabic_moyassar` (Tafsir al-Muyassar) is served by the
 * translation endpoint but is intentionally absent from `translations/list`
 * (the list only holds non-Arabic translations, since Arabic is the source
 * language); it is the standard plain Arabic exegesis paired with the text,
 * so it is the sensible "meaning in Arabic" for an Arabic-UI reader.
 *
 * This is deliberately a small, configurable table: pass `translationKeys`
 * to `createQuranEncClient` to override per app language.
 */
export const DEFAULT_TRANSLATION_KEYS: Record<string, string> = {
  en: 'english_saheeh',
  fr: 'french_rashid',
  ar: 'arabic_moyassar',
};

/**
 * Bundled attribution metadata per translation key. Versions captured from
 * the live `translations/list` endpoint on 2026-11-28. Bundling it (rather
 * than only reading it live) means attribution travels with cached content
 * and renders correctly offline. `listTranslations()` still returns the
 * current live versions when the network is available.
 */
export const TRANSLATION_META: Record<string, TranslationInfo & { translator?: string; publisher?: string }> = {
  english_saheeh: {
    key: 'english_saheeh',
    language: 'en',
    direction: 'ltr',
    version: '1.1.2',
    title: 'English Translation - Noor International Center',
    translator: 'Saheeh International',
  },
  french_rashid: {
    key: 'french_rashid',
    language: 'fr',
    direction: 'ltr',
    version: '1.0.3',
    title: 'French Translation - Rachid Maach',
    translator: 'Rachid Maach',
  },
  arabic_moyassar: {
    key: 'arabic_moyassar',
    language: 'ar',
    direction: 'rtl',
    version: '1',
    title: 'Tafsir al-Muyassar',
    publisher: 'King Fahd Complex for the Printing of the Holy Quran',
  },
};

export interface QuranEncClient {
  listTranslations(): Promise<TranslationInfo[]>;
  aya(key: string, sura: number, aya: number): Promise<Attributed<Ayah>>;
  sura(key: string, sura: number): Promise<Attributed<Ayah[]>>;
  ayaAudioUrl(reciter: string, sura: number, aya: number): string;
  /** Resolve an app language (e.g. "en") to a translation key, using the
   *  configured table. Falls back to English Saheeh for unknown languages. */
  keyForLanguage(language: string): string;
}

export interface QuranEncDeps {
  http: HttpClient;
  cache: ContentCache;
  /** Override the app-language → translation-key map. */
  translationKeys?: Record<string, string>;
}

// --- raw wire shapes (untrusted at the boundary) --------------------------

function isRecord(v: unknown): v is Record<string, unknown> {
  return typeof v === 'object' && v !== null;
}

function asString(v: unknown): string {
  return typeof v === 'string' ? v : '';
}

/** Narrow one raw ayah object from the QuranEnc wire shape into an `Ayah`.
 *  Throws if the required fields are missing/malformed so a bad response is
 *  never cached or rendered as empty text. */
function parseRawAya(raw: unknown): Ayah {
  if (!isRecord(raw)) {
    throw new Error('QuranEnc: malformed ayah (not an object)');
  }
  const sura = Number(raw.sura);
  const aya = Number(raw.aya);
  const arabic = asString(raw.arabic_text);
  const translation = asString(raw.translation);
  if (!Number.isFinite(sura) || !Number.isFinite(aya) || !arabic) {
    throw new Error('QuranEnc: malformed ayah (missing sura/aya/arabic_text)');
  }
  return {
    sura,
    aya,
    arabic,
    translation,
    footnotes: asString(raw.footnotes),
  };
}

function parseSuraResult(body: unknown): Ayah[] {
  if (!isRecord(body) || !Array.isArray(body.result)) {
    throw new Error('QuranEnc: malformed surah response (no result array)');
  }
  return body.result.map(parseRawAya);
}

function parseAyaResult(body: unknown): Ayah {
  if (!isRecord(body)) {
    throw new Error('QuranEnc: malformed ayah response');
  }
  return parseRawAya(body.result);
}

function parseTranslationList(body: unknown): TranslationInfo[] {
  if (!isRecord(body) || !Array.isArray(body.translations)) {
    throw new Error('QuranEnc: malformed translation list');
  }
  const out: TranslationInfo[] = [];
  for (const item of body.translations) {
    if (!isRecord(item)) continue;
    const key = asString(item.key);
    if (!key) continue;
    const dir = item.direction === 'rtl' ? 'rtl' : 'ltr';
    const version =
      typeof item.version === 'string' || typeof item.version === 'number'
        ? item.version
        : '';
    out.push({
      key,
      language: asString(item.language_iso_code),
      direction: dir,
      version,
      title: asString(item.title),
    });
  }
  return out;
}

// --- attribution ----------------------------------------------------------

/** Canonical QuranEnc browse URL for a surah under a translation key. */
function suraSourceUrl(key: string, sura: number): string {
  return `https://quranenc.com/en/browse/${key}/${sura}`;
}

/** Build the attribution that must accompany a QuranEnc result. Pulls from
 *  the bundled meta table when the key is known, and degrades gracefully to
 *  a minimal-but-valid citation for an unknown key. */
function buildAttribution(key: string, sura: number): Attribution {
  const meta = TRANSLATION_META[key];
  if (meta) {
    return {
      platform: 'QuranEnc.com',
      translationKey: key,
      version: meta.version,
      translator: meta.translator,
      publisher: meta.publisher,
      language: meta.language,
      sourceUrl: suraSourceUrl(key, sura),
    };
  }
  // Unknown key: derive a language hint from the key prefix, keep the rest
  // minimal. Still a complete, renderable citation.
  const language = key.split('_')[0] || key;
  return {
    platform: 'QuranEnc.com',
    translationKey: key,
    language,
    sourceUrl: suraSourceUrl(key, sura),
  };
}

// --- client ---------------------------------------------------------------

export function createQuranEncClient(deps: QuranEncDeps): QuranEncClient {
  const { http, cache } = deps;
  const keyMap = deps.translationKeys ?? DEFAULT_TRANSLATION_KEYS;

  /** Cache-first, write-through, offline-fallback read for a given cache key
   *  and fetcher. */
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
      // Network (or parse) failure on a miss: last-ditch re-read in case a
      // concurrent write landed, otherwise surface the failure.
      const fallback = await cache.get<T>(cacheKey);
      if (fallback) {
        return { data: fallback.value, attribution: fallback.attribution };
      }
      throw err;
    }
  }

  return {
    keyForLanguage(language: string): string {
      return keyMap[language] ?? FALLBACK_KEY;
    },

    async listTranslations(): Promise<TranslationInfo[]> {
      const body = await http.getJson(`${BASE}/translations/list`, {
        timeoutMs: DEFAULT_TIMEOUT_MS,
      });
      return parseTranslationList(body);
    },

    async sura(key: string, sura: number): Promise<Attributed<Ayah[]>> {
      const attribution = buildAttribution(key, sura);
      return readThrough<Ayah[]>(
        `quranenc:sura:${key}:${sura}`,
        `${BASE}/translation/sura/${key}/${sura}`,
        parseSuraResult,
        attribution,
      );
    },

    async aya(key: string, sura: number, aya: number): Promise<Attributed<Ayah>> {
      const attribution = buildAttribution(key, sura);
      return readThrough<Ayah>(
        `quranenc:aya:${key}:${sura}:${aya}`,
        `${BASE}/translation/aya/${key}/${sura}/${aya}`,
        parseAyaResult,
        attribution,
      );
    },

    ayaAudioUrl(reciter: string, sura: number, aya: number): string {
      // Per-ayah recitation audio. QuranEnc advertises `quranenc_aya_audio`;
      // the exact CDN path is not needed by the Phase 1 reader (text only),
      // so this builds a deterministic, documented URL shape and is not yet
      // wired into any surface. Confirm the canonical path before using it.
      const s = String(sura).padStart(3, '0');
      const a = String(aya).padStart(3, '0');
      return `https://quranenc.com/audio/${reciter}/${s}${a}.mp3`;
    },
  };
}
