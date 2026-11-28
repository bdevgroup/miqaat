/**
 * HadeethEnc client — Phase 2 (stub).
 *
 * Declared now so the factory surface in index.ts is stable across phases.
 * The real implementation (categories + explained hadith by id/language)
 * slots in here without touching the ports or the desktop/mobile adapters.
 */
import type { ContentCache, HttpClient } from './ports';
import type { Attributed, Category, Hadith } from './types';

export interface HadeethEncClient {
  categories(lang: string): Promise<Category[]>;
  byId(id: number, lang: string): Promise<Attributed<Hadith>>;
}

export interface HadeethEncDeps {
  http: HttpClient;
  cache: ContentCache;
}

const NOT_IMPLEMENTED = 'HadeethEnc client is not implemented until Phase 2';

export function createHadeethEncClient(_deps: HadeethEncDeps): HadeethEncClient {
  return {
    categories(): Promise<Category[]> {
      return Promise.reject(new Error(NOT_IMPLEMENTED));
    },
    byId(): Promise<Attributed<Hadith>> {
      return Promise.reject(new Error(NOT_IMPLEMENTED));
    },
  };
}
