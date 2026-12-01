/**
 * Content cache (v1.3) — IslamHouse library payload table, Phase 3.
 *
 * Phases 1-2 added `quran_translations`, `hadith_cache`, `tafsir_cache` (per-
 * type payload tables) and the shared `content_sources` (the attribution that
 * travels with any cached payload). Phase 3 adds one more payload table so the
 * IslamHouse "Read and listen" library is legible in the cache on its own:
 *
 *   library_cache → one IslamHouse v3 payload per cache key, e.g.
 *                   "islamhouse:list:books:en"   (a LibraryItem[] page),
 *                   "islamhouse:item:en:2847108" (one LibraryItem w/ attachments),
 *                   "islamhouse:authors:en"      (a LibraryAuthor[] page).
 *                   `payload` is the JSON-serialized value. Library metadata is
 *                   stable, so rows are long-lived; a row is simply overwritten
 *                   on the next successful fetch.
 *
 * Attribution is NOT duplicated: the citation for every library row (platform
 * IslamHouse.com, author, publisher, language, source_url) is written to the
 * shared `content_sources` table (created in 013), keyed by the same
 * `cache_key`, so one query powers the "Sources and credits" panel across all
 * content types. This migration is purely additive: it creates one new table
 * and touches nothing existing, and nothing in the prayer-times critical path
 * is affected.
 */
export const migration015LibraryCache = {
  version: 15,
  up(db: any) {
    db.exec(`
      CREATE TABLE IF NOT EXISTS library_cache (
        cache_key   TEXT PRIMARY KEY,
        payload     TEXT NOT NULL,
        type        TEXT,
        language    TEXT,
        fetched_at  INTEGER NOT NULL
      );
      CREATE INDEX IF NOT EXISTS idx_library_cache_type
        ON library_cache(type);
    `);
  },
};
