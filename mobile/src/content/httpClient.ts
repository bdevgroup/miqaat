/**
 * Mobile HttpClient adapter for @miqaat/content.
 *
 * The shared package declares the `HttpClient` seam (packages/content/src/ports.ts)
 * and NEVER imports a transport itself. Desktop injects an axios-based client;
 * mobile injects this one, built on React Native's global `fetch`. The contract:
 * resolve with parsed JSON on 2xx, and REJECT (throw) on network error, non-2xx,
 * or an unparseable body, so the package's cache-fallback path can engage.
 */
import type { HttpClient } from '@miqaat/content';

const DEFAULT_TIMEOUT_MS = 10_000;

export function createFetchHttpClient(): HttpClient {
  return {
    async getJson<T = unknown>(url: string, opts?: { timeoutMs?: number }): Promise<T> {
      const controller = new AbortController();
      const timeoutMs = opts?.timeoutMs ?? DEFAULT_TIMEOUT_MS;
      const timer = setTimeout(() => controller.abort(), timeoutMs);
      try {
        const res = await fetch(url, {
          method: 'GET',
          headers: { Accept: 'application/json' },
          signal: controller.signal,
        });
        if (!res.ok) {
          throw new Error(`HTTP ${res.status} for ${url}`);
        }
        // `res.json()` throws on an unparseable body, which satisfies the
        // "reject on unparseable" part of the contract.
        return (await res.json()) as T;
      } finally {
        clearTimeout(timer);
      }
    },
  };
}
