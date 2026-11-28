/**
 * IslamHouse v3 library client — Phase 3 (stub).
 *
 * Declared now so the factory surface in index.ts is stable across phases.
 * The real implementation (books/articles/audio list + item details) slots
 * in here without touching the ports or the desktop/mobile adapters.
 */
import type { ContentCache, HttpClient } from './ports';
import type { Attributed, LibraryItem } from './types';

export interface IslamHouseClient {
  listItems(opts: { type: string; language: string }): Promise<LibraryItem[]>;
  item(id: string, language: string): Promise<Attributed<LibraryItem>>;
}

export interface IslamHouseDeps {
  http: HttpClient;
  cache: ContentCache;
  /** Some IslamHouse gateway endpoints take an api_key; injected, never
   *  hardcoded. */
  apiKey?: string;
}

const NOT_IMPLEMENTED = 'IslamHouse library client is not implemented until Phase 3';

export function createIslamHouseClient(_deps: IslamHouseDeps): IslamHouseClient {
  return {
    listItems(): Promise<LibraryItem[]> {
      return Promise.reject(new Error(NOT_IMPLEMENTED));
    },
    item(): Promise<Attributed<LibraryItem>> {
      return Promise.reject(new Error(NOT_IMPLEMENTED));
    },
  };
}
