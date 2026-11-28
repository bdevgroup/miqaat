import axios from 'axios';
import { Logger } from '@nestjs/common';
import type { HttpClient } from '@miqaat/content';

const logger = new Logger('ContentHttpClient');

/**
 * Desktop HttpClient adapter over axios, matching the aladhan-client pattern
 * (bounded timeout, warn-on-fail). Unlike aladhan-client it RETHROWS on
 * failure rather than returning null: the @miqaat/content cache layer needs
 * the rejection to trigger its offline cached-copy fallback.
 */
export class AxiosHttpClient implements HttpClient {
  async getJson<T = unknown>(url: string, opts?: { timeoutMs?: number }): Promise<T> {
    try {
      const res = await axios.get<T>(url, {
        timeout: opts?.timeoutMs ?? 10_000,
        // Content payloads (a full surah) are small JSON; no redirects to
        // non-API hosts are expected.
        maxRedirects: 2,
        responseType: 'json',
      });
      return res.data;
    } catch (err) {
      logger.warn(`Content fetch failed for ${url}: ${(err as Error).message}`);
      throw err;
    }
  }
}
