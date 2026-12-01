import { Logger } from '@nestjs/common';
import type { Attribution, CachedEntry, ContentCache } from '@miqaat/content';
import { DatabaseService } from '../common/database.service';

interface PayloadRow {
  payload: string;
  fetched_at: number;
}

interface SourceRow {
  platform: string;
  translation_key: string | null;
  version: string | null;
  translator: string | null;
  author: string | null;
  publisher: string | null;
  language: string;
  source_url: string;
}

/**
 * Which payload table a cache key belongs to. Attribution for every key lives
 * in the shared `content_sources` table regardless; only the payload is split
 * per content type so the cache stays legible (migrations 013 + 014).
 */
function payloadTableForKey(key: string): string {
  if (key.startsWith('hadeethenc:')) return 'hadith_cache';
  if (key.startsWith('islamhouse:')) return 'library_cache';
  if (key.startsWith('quranenc:tafsir:')) return 'tafsir_cache';
  return 'quran_translations';
}

/**
 * Desktop ContentCache adapter over better-sqlite3.
 *
 * Stores each @miqaat/content payload in a per-type table (Quran text in
 * `quran_translations`, hadith in `hadith_cache`, tafsir in `tafsir_cache`)
 * and its attribution in the shared `content_sources`, all keyed by the same
 * cache key, so a cached item and its citation always travel together (and
 * survive offline). Writes are wrapped in a transaction so a payload row never
 * exists without its attribution. `get` never throws on a miss (returns null);
 * a serialization or DB error is logged and surfaced as a miss so a bad cache
 * row can never block a live fetch.
 */
export class SqliteContentCache implements ContentCache {
  private readonly logger = new Logger('ContentCache');

  constructor(private readonly database: DatabaseService) {}

  async get<T>(key: string): Promise<CachedEntry<T> | null> {
    try {
      const db = this.database.db;
      const table = payloadTableForKey(key);
      const payloadRow = db
        .prepare(`SELECT payload, fetched_at FROM ${table} WHERE cache_key = ?`)
        .get(key) as PayloadRow | undefined;
      if (!payloadRow) return null;

      const sourceRow = db
        .prepare(
          `SELECT platform, translation_key, version, translator, author,
                  publisher, language, source_url
             FROM content_sources WHERE cache_key = ?`,
        )
        .get(key) as SourceRow | undefined;
      if (!sourceRow) {
        // Payload without attribution must never render: treat as a miss.
        this.logger.warn(`Cache row ${key} has no attribution; ignoring.`);
        return null;
      }

      const value = JSON.parse(payloadRow.payload) as T;
      const attribution = rowToAttribution(sourceRow);
      return { value, attribution, fetchedAt: payloadRow.fetched_at };
    } catch (err) {
      this.logger.warn(`Cache get failed for ${key}: ${(err as Error).message}`);
      return null;
    }
  }

  async set<T>(key: string, value: T, meta: Attribution): Promise<void> {
    const db = this.database.db;
    const now = Date.now();
    const payload = JSON.stringify(value);
    const version = meta.version == null ? null : String(meta.version);
    const table = payloadTableForKey(key);

    const tx = db.transaction(() => {
      if (table === 'hadith_cache') {
        db.prepare(
          `INSERT OR REPLACE INTO hadith_cache
             (cache_key, payload, language, fetched_at)
           VALUES (?, ?, ?, ?)`,
        ).run(key, payload, meta.language, now);
      } else if (table === 'library_cache') {
        // The library cache key encodes the type for list rows
        // ("islamhouse:list:{type}:{lang}"); store it when present so the
        // table is legible/filterable, else null.
        const type = key.startsWith('islamhouse:list:') ? key.split(':')[2] ?? null : null;
        db.prepare(
          `INSERT OR REPLACE INTO library_cache
             (cache_key, payload, type, language, fetched_at)
           VALUES (?, ?, ?, ?, ?)`,
        ).run(key, payload, type, meta.language, now);
      } else {
        // quran_translations and tafsir_cache share the same column shape.
        db.prepare(
          `INSERT OR REPLACE INTO ${table}
             (cache_key, payload, translation_key, language, version, fetched_at)
           VALUES (?, ?, ?, ?, ?, ?)`,
        ).run(key, payload, meta.translationKey ?? null, meta.language, version, now);
      }

      db.prepare(
        `INSERT OR REPLACE INTO content_sources
           (cache_key, platform, translation_key, version, translator,
            author, publisher, language, source_url, fetched_at)
         VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`,
      ).run(
        key,
        meta.platform,
        meta.translationKey ?? null,
        version,
        meta.translator ?? null,
        meta.author ?? null,
        meta.publisher ?? null,
        meta.language,
        meta.sourceUrl,
        now,
      );
    });
    tx();
  }
}

function rowToAttribution(row: SourceRow): Attribution {
  const platform = row.platform as Attribution['platform'];
  const attribution: Attribution = {
    platform,
    language: row.language,
    sourceUrl: row.source_url,
  };
  if (row.translation_key) attribution.translationKey = row.translation_key;
  if (row.version) attribution.version = row.version;
  if (row.translator) attribution.translator = row.translator;
  if (row.author) attribution.author = row.author;
  if (row.publisher) attribution.publisher = row.publisher;
  return attribution;
}
