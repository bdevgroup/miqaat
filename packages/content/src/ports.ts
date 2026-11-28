/**
 * The two injection seams. These are the ONLY things the package needs from
 * the outside world. Desktop implements them with axios + better-sqlite3;
 * mobile implements them with RN fetch + expo-sqlite; tests implement them
 * with in-memory fakes. No implementation lives in this package.
 */
import type { Attribution, CachedEntry } from './types';

export interface HttpClient {
  /**
   * Fetch and parse JSON. MUST reject (throw) on network error, non-2xx,
   * or unparseable body, so the cache-fallback path in the clients can
   * engage. The returned value is untyped at the boundary (`unknown`): the
   * clients narrow it themselves rather than trusting the generic.
   */
  getJson<T = unknown>(url: string, opts?: { timeoutMs?: number }): Promise<T>;
}

export interface ContentCache {
  /** Return the cached entry for `key`, or null on miss. MUST NOT throw on
   *  a miss; a thrown error is treated as a hard cache failure. */
  get<T>(key: string): Promise<CachedEntry<T> | null>;
  /** Write through: store the value together with its attribution so the
   *  pair survives offline. */
  set<T>(key: string, value: T, meta: Attribution): Promise<void>;
}

export type { CachedEntry };
