/**
 * Content cache (v1.1) — IslamHouse / QuranEnc text layer, Phase 1.
 *
 *   quran_translations  → the cached content payload, keyed by the
 *                         @miqaat/content cache key (e.g.
 *                         "quranenc:sura:english_saheeh:18"). `payload` is
 *                         the JSON-serialized Ayah or Ayah[]. Quran text is
 *                         immutable, so rows are long-lived; a translation
 *                         version bump invalidates by deleting the row.
 *
 *   content_sources     → attribution that travels with each cached payload
 *                         (translation_key, version, translator, language,
 *                         fetched_at, ...). Kept in its own table so the
 *                         citation survives offline and is queryable for a
 *                         future "Sources and credits" panel.
 *
 * Both are keyed by the same `cache_key` so the ContentCache adapter reads
 * the payload and its attribution together. No seed data: content is fetched
 * on demand and nothing in the prayer-times critical path is touched.
 */
export const migration013ContentCache = {
  version: 13,
  up(db: any) {
    db.exec(`
      CREATE TABLE IF NOT EXISTS quran_translations (
        cache_key       TEXT PRIMARY KEY,
        payload         TEXT NOT NULL,
        translation_key TEXT,
        language        TEXT,
        version         TEXT,
        fetched_at      INTEGER NOT NULL
      );
      CREATE INDEX IF NOT EXISTS idx_quran_translations_key
        ON quran_translations(translation_key);

      CREATE TABLE IF NOT EXISTS content_sources (
        cache_key       TEXT PRIMARY KEY,
        platform        TEXT NOT NULL,
        translation_key TEXT,
        version         TEXT,
        translator      TEXT,
        author          TEXT,
        publisher       TEXT,
        language        TEXT NOT NULL,
        source_url      TEXT NOT NULL,
        fetched_at      INTEGER NOT NULL
      );
    `);
  },
};
