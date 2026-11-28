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
}

export interface Category {
  id: string;
  title: string;
}

export interface LibraryItem {
  id: string;
  title: string;
  language: string;
}
