/**
 * @miqaat/content — platform-agnostic IslamHouse content clients.
 *
 * The rule (REVIEW.md Appendix 6): all IslamHouse network access lives here,
 * knowing nothing about NestJS, Electron, React Native, SQLite, or `fetch`.
 * Desktop wraps it behind the loopback server; mobile imports it directly.
 * Dependencies (an HttpClient and a ContentCache) are injected, never
 * imported. Attribution is enforced by the type system via Attributed<T>.
 *
 * Phase 1 ships the QuranEnc client (the Al-Kahf reader). HadeethEnc and
 * IslamHouse are stubbed with a stable surface for Phases 2 and 3.
 */
import type { ContentCache, HttpClient } from './ports';
import { createQuranEncClient, type QuranEncClient } from './quranenc';
import { createHadeethEncClient, type HadeethEncClient } from './hadeethenc';
import { createIslamHouseClient, type IslamHouseClient } from './islamhouse';

export interface ContentClients {
  quran: QuranEncClient;
  hadith: HadeethEncClient;
  library: IslamHouseClient;
}

export interface ContentClientDeps {
  http: HttpClient;
  cache: ContentCache;
  /** Override the app-language → QuranEnc translation-key map. */
  translationKeys?: Record<string, string>;
  /** Override the app-language → QuranEnc tafsir-key map. */
  tafsirKeys?: Record<string, string>;
  /** Optional IslamHouse gateway api_key (Phase 3). */
  islamHouseApiKey?: string;
}

export function createContentClients(deps: ContentClientDeps): ContentClients {
  const { http, cache } = deps;
  return {
    quran: createQuranEncClient({
      http,
      cache,
      translationKeys: deps.translationKeys,
      tafsirKeys: deps.tafsirKeys,
    }),
    hadith: createHadeethEncClient({ http, cache }),
    library: createIslamHouseClient({ http, cache, apiKey: deps.islamHouseApiKey }),
  };
}

export type {
  Attribution,
  Attributed,
  CachedEntry,
  Ayah,
  Hadith,
  Category,
  HadithListItem,
  Tafsir,
  LibraryItem,
  LibraryAttachment,
  LibraryAuthor,
  TranslationInfo,
} from './types';
export type { HttpClient, ContentCache } from './ports';
export type { QuranEncClient } from './quranenc';
export {
  DEFAULT_TRANSLATION_KEYS,
  TRANSLATION_META,
  DEFAULT_TAFSIR_KEYS,
  TAFSIR_META,
} from './quranenc';
export type { HadeethEncClient } from './hadeethenc';
export type { IslamHouseClient, LibraryType } from './islamhouse';
export { ISLAMHOUSE_PUBLIC_KEY, LIBRARY_TYPES } from './islamhouse';
