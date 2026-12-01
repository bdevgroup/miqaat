import { Injectable, Logger } from '@nestjs/common';
import {
  createContentClients,
  type Attributed,
  type Ayah,
  type Category,
  type ContentClients,
  type Hadith,
  type HadithListItem,
  type LibraryAuthor,
  type LibraryItem,
  type Tafsir,
  type TranslationInfo,
} from '@miqaat/content';
import { DatabaseService } from '../common/database.service';
import { AxiosHttpClient } from './http-client';
import { SqliteContentCache } from './content-cache';

/**
 * Curated pool of HadeethEnc hadith IDs for the "Hadith of the day" rotation.
 * Every id was verified live (2026-11-28) to resolve through
 * `hadeeths/one` and to carry en/fr/ar/ur translations, so the daily pick
 * reads in every app language. The list is bundled (not fetched) so the daily
 * hadith is deterministic and works offline after the pick is first cached.
 */
const HADITH_OF_DAY_POOL = [
  2758, 2941, 3017, 3044, 3061, 3154, 3229, 3313, 3330, 3331,
  3336, 3339, 3342, 3347, 3350, 3359, 3384, 3390, 3402, 3410,
  3418, 3475, 3553, 3567, 3581, 3588, 3591, 3686, 3854, 4196,
  4309, 5330, 5335, 5907, 5913, 6208, 6274, 6275, 6276, 8402,
  10112, 10114, 10842, 10847, 65001, 65057, 66510, 66535, 66536,
];

/**
 * "Surah of the day" rotation. Short, well-known surahs that render quickly as
 * a home card (a full long surah would be a heavy daily fetch). Rotates by the
 * day index so the card changes daily but is stable within a day.
 */
const SURAH_OF_DAY_POOL = [
  1, 36, 55, 56, 67, 18, 112, 113, 114, 109,
  108, 110, 103, 94, 93, 99, 97, 105, 106, 107,
];

/** Days since the Unix epoch in local time — the rotation index source. A
 *  deterministic daily seed so every surface agrees on "today's" pick. */
function dayIndex(now = new Date()): number {
  const utcMidnight = Date.UTC(now.getFullYear(), now.getMonth(), now.getDate());
  return Math.floor(utcMidnight / 86_400_000);
}

/**
 * Wraps the platform-agnostic @miqaat/content clients for the desktop server.
 * Instantiates the factory once with the axios HttpClient and the SQLite
 * ContentCache, and resolves the app language to QuranEnc / tafsir keys and
 * HadeethEnc language codes. All outbound network stays here (server-side);
 * the renderer never calls quranenc.com or hadeethenc.com, so the renderer CSP
 * does not widen.
 */
@Injectable()
export class ContentService {
  private readonly logger = new Logger(ContentService.name);
  private readonly clients: ContentClients;

  constructor(private readonly database: DatabaseService) {
    // Optional IslamHouse gateway api_key, read server-side only. When unset,
    // the @miqaat/content client falls back to IslamHouse's documented free
    // public key, so the library works out of the box. The key never reaches
    // the renderer: all outbound IslamHouse calls happen here.
    const islamHouseApiKey = process.env.ISLAMHOUSE_API_KEY?.trim() || undefined;
    if (islamHouseApiKey) {
      this.logger.log('IslamHouse: using an injected api_key from the environment.');
    }
    this.clients = createContentClients({
      http: new AxiosHttpClient(),
      cache: new SqliteContentCache(this.database),
      islamHouseApiKey,
    });
  }

  // --- Quran ---------------------------------------------------------------

  /** Full surah in the chosen app language, wrapped with its attribution. */
  async getSurah(language: string, sura: number): Promise<Attributed<Ayah[]>> {
    const key = this.clients.quran.keyForLanguage(language);
    return this.clients.quran.sura(key, sura);
  }

  /** Surah Al-Kahf (18) — the Phase 1 Friday reader. */
  async getKahf(language: string): Promise<Attributed<Ayah[]>> {
    return this.getSurah(language, 18);
  }

  /** Daily-rotating "Surah of the day" with its number and attribution. */
  async getSurahOfDay(
    language: string,
  ): Promise<{ sura: number } & Attributed<Ayah[]>> {
    const sura = SURAH_OF_DAY_POOL[dayIndex() % SURAH_OF_DAY_POOL.length];
    const res = await this.getSurah(language, sura);
    return { sura, ...res };
  }

  /** Live QuranEnc translation list (for a future picker / sources panel). */
  async listTranslations(): Promise<TranslationInfo[]> {
    return this.clients.quran.listTranslations();
  }

  // --- Tafsir --------------------------------------------------------------

  /** Tafsir (As-Saadi family) for a single ayah in the chosen app language,
   *  wrapped with its attribution. */
  async getTafsir(
    language: string,
    sura: number,
    aya: number,
  ): Promise<Attributed<Tafsir>> {
    const key = this.clients.quran.tafsirKeyForLanguage(language);
    return this.clients.quran.tafsir(key, sura, aya);
  }

  /** Live QuranEnc tafsir list. */
  async listTafsirs(): Promise<TranslationInfo[]> {
    return this.clients.quran.listTafsirs();
  }

  // --- Hadith --------------------------------------------------------------

  /** HadeethEnc category list in the chosen app language. */
  async getHadithCategories(language: string): Promise<Category[]> {
    return this.clients.hadith.categories(language);
  }

  /** First page of hadiths in a category, for the browsable collection. */
  async getHadithList(
    language: string,
    categoryId: string,
  ): Promise<HadithListItem[]> {
    return this.clients.hadith.list(categoryId, language);
  }

  /** One explained hadith by id, in the chosen app language. */
  async getHadith(id: number, language: string): Promise<Attributed<Hadith>> {
    return this.clients.hadith.byId(id, language);
  }

  /** Daily-rotating "Hadith of the day" from the bundled pool. */
  async getHadithOfDay(language: string): Promise<Attributed<Hadith>> {
    const id = HADITH_OF_DAY_POOL[dayIndex() % HADITH_OF_DAY_POOL.length];
    return this.getHadith(id, language);
  }

  // --- Library (IslamHouse.com) --------------------------------------------

  /** First page of library items of a type ("books" | "articles" | "audios" |
   *  "videos" | "fatwa" | "showall") in the chosen app language. */
  async getLibraryItems(language: string, type: string): Promise<LibraryItem[]> {
    return this.clients.library.listItems({ type, language });
  }

  /** One library item with its attachments, in the chosen app language. */
  async getLibraryItem(id: string, language: string): Promise<Attributed<LibraryItem>> {
    return this.clients.library.item(id, language);
  }

  /** First page of library authors/sources in the chosen app language. */
  async getLibraryAuthors(language: string): Promise<LibraryAuthor[]> {
    return this.clients.library.listAuthors(language);
  }
}
