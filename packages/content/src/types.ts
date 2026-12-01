/**
 * Shared result + attribution types for @miqaat/content.
 *
 * This file is the single source of truth for the shapes that cross the
 * package boundary. It is the LOCKED contract from REVIEW.md Appendix 6;
 * do not redesign the exported interfaces, only add to them.
 *
 * Platform rule: this file (and every file in this package) imports nothing
 * platform-specific. No `node:*`, no better-sqlite3, no NestJS, no Electron,
 * no React, no Expo, no global `fetch`.
 */

/**
 * Carries exactly what IslamHouse's policy requires: unaltered-source
 * provenance, clear citation, and version info (especially QuranEnc).
 *
 * Every piece of content the app renders travels with one of these, so a
 * caller physically cannot show text without the attribution in hand.
 */
export interface Attribution {
  platform: 'QuranEnc.com' | 'HadeethEnc.com' | 'IslamHouse.com';
  /** e.g. "english_saheeh" — the QuranEnc translation key. */
  translationKey?: string;
  /** QuranEnc translation version. Keep it: a bump must re-fetch, never
   *  silently serve stale text. */
  version?: string | number;
  translator?: string;
  author?: string;
  publisher?: string;
  /** The language the text was served in (ISO code, e.g. "en"). */
  language: string;
  /** Canonical link back to the platform. */
  sourceUrl: string;
}

/** Nothing in the app renders content without one of these. */
export interface Attributed<T> {
  data: T;
  attribution: Attribution;
}

/** A cache row: the stored value plus the attribution that must accompany
 *  it and the moment it was fetched. Written through on every network hit
 *  so attribution survives offline. */
export interface CachedEntry<T> {
  value: T;
  attribution: Attribution;
  /** epoch ms */
  fetchedAt: number;
}

export interface Ayah {
  sura: number;
  aya: number;
  arabic: string;
  translation: string;
  /** QuranEnc translator footnotes for this ayah, when present. Empty
   *  string when the source has none. Part of the unaltered source, so it
   *  is preserved verbatim. */
  footnotes: string;
}

/** Metadata for one QuranEnc translation, as returned by the list endpoint
 *  and/or the package's bundled table. */
export interface TranslationInfo {
  key: string;
  language: string;
  direction: 'ltr' | 'rtl';
  version: string | number;
  title: string;
}

// ---------------------------------------------------------------------------
// Later-phase shapes. Declared now so the factory surface in index.ts stays
// stable across phases (HadeethEnc = Phase 2, IslamHouse library = Phase 3).
// Their clients are stubbed in this phase; these types are the contract they
// will fill.
// ---------------------------------------------------------------------------

export interface Hadith {
  id: number;
  text: string;
  translation: string;
  explanation: string;
  references: string[];
  /** The hadith's short title/heading in the served language, as HadeethEnc
   *  returns it. Additive (Phase 2) so a card has a legible heading without
   *  truncating the text; part of the unaltered source, kept verbatim. Empty
   *  string when the source has none. */
  title: string;
  /** Authentication grading line (e.g. "Sahih"), in the served language.
   *  Additive (Phase 2); empty string when absent. Shown next to the hadith
   *  so its grade travels with the text, as HadeethEnc presents it. */
  grade: string;
}

export interface Category {
  id: string;
  title: string;
}

/** One row of a HadeethEnc category listing: enough to render a browsable
 *  index and open the full hadith by id. */
export interface HadithListItem {
  id: number;
  title: string;
}

/**
 * One tafsir (exegesis) segment for an ayah, as served by the QuranEnc tafsir
 * endpoint. Tafsir is organised by passage, so a single ayah resolves to the
 * segment covering it, and the covered range is kept (`fromAya`..`toAya`) so
 * the UI can say "verses 1–6" honestly rather than implying a per-ayah gloss.
 */
export interface Tafsir {
  sura: number;
  fromAya: number;
  toAya: number;
  text: string;
}

/**
 * One downloadable/playable file attached to an IslamHouse library item
 * (Phase 3). `url` is a direct CDN link from the v3 item-details response;
 * `kind` is derived from the file's extension so the UI can pick a player
 * (audio) or an "open" link (pdf/document). Part of the item, kept verbatim.
 */
export interface LibraryAttachment {
  url: string;
  kind: 'audio' | 'pdf' | 'document' | 'video' | 'other';
  /** The attachment's own description/title, as the source gives it. */
  label: string;
  /** Human-readable size, e.g. "20.1 MB", as the source gives it. */
  sizeLabel: string;
}

/**
 * One IslamHouse library item (Phase 3): a book, article, audio, video or
 * fatwa, served in a given interface language.
 *
 * The three fields `{ id, title, language }` are the LOCKED Appendix 6 shape.
 * Everything below them is ADDITIVE (Phase 3), mirroring the additive-only
 * approach of Phases 1 and 2: the extra fields are what a legible, credited
 * library card and reader need (type, description, author/publisher for the
 * mandatory source line, the canonical source URL, and the attachments that
 * make an item readable or playable). The seams are untouched.
 */
export interface LibraryItem {
  id: string;
  title: string;
  /** Interface language the item was served in (ISO code, e.g. "en"). */
  language: string;
  /** Item type slug: "books" | "articles" | "audios" | "videos" | "fatwa".
   *  A free string (not a union) so a new IslamHouse type never breaks the
   *  contract; the UI treats unknown types generically. */
  type: string;
  /** Short description in the served language. May contain source HTML, which
   *  is preserved verbatim (do-not-alter policy); the UI strips tags for
   *  display. Empty string when the source has none. */
  description: string;
  /** Primary author/writer display name, or "" when the source names none. */
  author: string;
  /** Publisher/source display name, or "" when the source names none. */
  publisher: string;
  /** Canonical islamhouse.com page for this item, in the served language. */
  sourceUrl: string;
  /** Downloadable/playable files (audio mp3, pdf, ...). Empty on a list row
   *  (the v3 list endpoint omits them); filled by `item(id)` details. */
  attachments: LibraryAttachment[];
}

/**
 * One IslamHouse author/source (Phase 3), for a "browse by author" index.
 * Additive; carries just enough to render a row and open the author's items.
 */
export interface LibraryAuthor {
  id: string;
  title: string;
  /** Number of items by this author/source, for sorting and display. */
  itemsCount: number;
  description: string;
}
