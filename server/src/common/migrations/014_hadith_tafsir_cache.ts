/**
 * Content cache (v1.2) — hadith + tafsir payload tables, Phase 2.
 *
 * Phase 1 (migration 013) added `quran_translations` (Quran payloads) and
 * `content_sources` (the attribution that travels with any cached payload).
 * Phase 2 adds two more payload tables so each content type is legible in the
 * cache on its own, rather than overloading `quran_translations`:
 *
 *   hadith_cache  → one HadeethEnc payload per cache key
 *                   (e.g. "hadeethenc:one:en:66535" or
 *                   "hadeethenc:categories:en"). `payload` is the JSON-
 *                   serialized Hadith or Category[]. Hadith text is stable, so
 *                   rows are long-lived.
 *
 *   tafsir_cache  → one QuranEnc tafsir payload per cache key
 *                   (e.g. "quranenc:tafsir:arabic_saadi:18:1"). `payload` is
 *                   the JSON-serialized Tafsir. Tafsir text is immutable; a
 *                   version bump invalidates by deleting the row.
 *
 * Attribution is NOT duplicated: the citation for every hadith and tafsir row
 * is written to the shared `content_sources` table (created in 013), keyed by
 * the same `cache_key`, so one query powers the "Sources and credits" panel
 * across all content types. This migration is purely additive: it creates two
 * new tables and touches nothing existing, and nothing in the prayer-times
 * critical path is affected.
 */
export const migration014HadithTafsirCache = {
  version: 14,
  up(db: any) {
    db.exec(`
      CREATE TABLE IF NOT EXISTS hadith_cache (
        cache_key   TEXT PRIMARY KEY,
        payload     TEXT NOT NULL,
        language    TEXT,
        fetched_at  INTEGER NOT NULL
      );

      CREATE TABLE IF NOT EXISTS tafsir_cache (
        cache_key       TEXT PRIMARY KEY,
        payload         TEXT NOT NULL,
        translation_key TEXT,
        language        TEXT,
        version         TEXT,
        fetched_at      INTEGER NOT NULL
      );
      CREATE INDEX IF NOT EXISTS idx_tafsir_cache_key
        ON tafsir_cache(translation_key);
    `);
  },
};
