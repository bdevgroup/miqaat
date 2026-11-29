/**
 * Mobile ContentCache adapter for @miqaat/content.
 *
 * This scaffold ships an IN-MEMORY cache: correct against the seam contract
 * (never throws on a miss; write-through stores value + attribution together so
 * attribution survives alongside the data) but NOT persistent across app
 * launches. The real adapter will be an `expo-sqlite` table that mirrors the
 * desktop's better-sqlite3 cache (see README "Wiring in @miqaat/content" and
 * "Next steps"). Both satisfy the same `ContentCache` interface, so swapping
 * this for the SQLite one is a one-line change in content/clients.ts.
 */
import type { Attribution, CachedEntry, ContentCache } from '@miqaat/content';

export function createMemoryContentCache(): ContentCache {
  const store = new Map<string, CachedEntry<unknown>>();
  return {
    async get<T>(key: string): Promise<CachedEntry<T> | null> {
      const hit = store.get(key);
      return hit ? (hit as CachedEntry<T>) : null;
    },
    async set<T>(key: string, value: T, meta: Attribution): Promise<void> {
      store.set(key, { value, attribution: meta, fetchedAt: Date.now() });
    },
  };
}
