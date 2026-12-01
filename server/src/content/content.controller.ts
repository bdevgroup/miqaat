import { BadRequestException, Controller, Get, Param, Query } from '@nestjs/common';
import type {
  Attributed,
  Ayah,
  Category,
  Hadith,
  HadithListItem,
  LibraryAuthor,
  LibraryItem,
  Tafsir,
  TranslationInfo,
} from '@miqaat/content';
import { LIBRARY_TYPES } from '@miqaat/content';
import { ContentService } from './content.service';

const SUPPORTED_LANGS = new Set(['en', 'fr', 'ar', 'ur']);
const SUPPORTED_LIBRARY_TYPES = new Set<string>(LIBRARY_TYPES);

function parseLang(raw: string | undefined): string {
  const lang = (raw ?? 'en').toLowerCase();
  // Unknown languages fall back to English rather than erroring; the client
  // only ever sends a supported code, but a stray value should still read.
  return SUPPORTED_LANGS.has(lang) ? lang : 'en';
}

function parseSura(raw: string): number {
  const n = Number(raw);
  if (!Number.isInteger(n) || n < 1 || n > 114) {
    throw new BadRequestException('sura must be an integer in 1..114');
  }
  return n;
}

function parseAya(raw: string): number {
  const n = Number(raw);
  if (!Number.isInteger(n) || n < 1 || n > 286) {
    throw new BadRequestException('aya must be an integer in 1..286');
  }
  return n;
}

function parseId(raw: string): number {
  const n = Number(raw);
  if (!Number.isInteger(n) || n < 1) {
    throw new BadRequestException('id must be a positive integer');
  }
  return n;
}

function parseLibraryType(raw: string | undefined): string {
  const type = (raw ?? 'showall').toLowerCase();
  // An unknown type falls back to "showall" rather than erroring; the UI only
  // sends a known slug, but a stray value should still return something.
  return SUPPORTED_LIBRARY_TYPES.has(type) ? type : 'showall';
}

/** IslamHouse item ids are large positive integers but arrive as strings; keep
 *  them as strings end-to-end (the client/API treat them as path segments),
 *  validating only that it is a plausible id. */
function parseLibraryId(raw: string): string {
  if (!/^\d{1,12}$/.test(raw)) {
    throw new BadRequestException('id must be a numeric library item id');
  }
  return raw;
}

@Controller('content')
export class ContentController {
  constructor(private readonly content: ContentService) {}

  // --- Quran ---------------------------------------------------------------

  /** Surah Al-Kahf (18) in the chosen language — the Phase 1 reader. */
  @Get('kahf')
  async kahf(@Query('lang') lang: string): Promise<Attributed<Ayah[]>> {
    return this.content.getKahf(parseLang(lang));
  }

  /** Any surah by number, in the chosen language. */
  @Get('surah/:sura')
  async surah(
    @Param('sura') sura: string,
    @Query('lang') lang: string,
  ): Promise<Attributed<Ayah[]>> {
    return this.content.getSurah(parseLang(lang), parseSura(sura));
  }

  /** Daily-rotating "Surah of the day" with its number. */
  @Get('surah-of-day')
  async surahOfDay(
    @Query('lang') lang: string,
  ): Promise<{ sura: number } & Attributed<Ayah[]>> {
    return this.content.getSurahOfDay(parseLang(lang));
  }

  /** Live QuranEnc translation list. */
  @Get('translations')
  async translations(): Promise<TranslationInfo[]> {
    return this.content.listTranslations();
  }

  // --- Tafsir --------------------------------------------------------------

  /** Tafsir for a single ayah in the chosen language. */
  @Get('tafsir/:sura/:aya')
  async tafsir(
    @Param('sura') sura: string,
    @Param('aya') aya: string,
    @Query('lang') lang: string,
  ): Promise<Attributed<Tafsir>> {
    return this.content.getTafsir(parseLang(lang), parseSura(sura), parseAya(aya));
  }

  /** Live QuranEnc tafsir list. */
  @Get('tafsirs')
  async tafsirs(): Promise<TranslationInfo[]> {
    return this.content.listTafsirs();
  }

  // --- Hadith --------------------------------------------------------------

  /** HadeethEnc category list in the chosen language. */
  @Get('hadith/categories')
  async hadithCategories(@Query('lang') lang: string): Promise<Category[]> {
    return this.content.getHadithCategories(parseLang(lang));
  }

  /** "Hadith of the day" — a daily-rotating explained hadith. */
  @Get('hadith/of-day')
  async hadithOfDay(@Query('lang') lang: string): Promise<Attributed<Hadith>> {
    return this.content.getHadithOfDay(parseLang(lang));
  }

  /** First page of hadiths in a category, for the browsable collection. */
  @Get('hadith/category/:id')
  async hadithCategory(
    @Param('id') id: string,
    @Query('lang') lang: string,
  ): Promise<HadithListItem[]> {
    return this.content.getHadithList(parseLang(lang), id);
  }

  /** One explained hadith by id, in the chosen language. */
  @Get('hadith/:id')
  async hadith(
    @Param('id') id: string,
    @Query('lang') lang: string,
  ): Promise<Attributed<Hadith>> {
    return this.content.getHadith(parseId(id), parseLang(lang));
  }

  // --- Library (IslamHouse.com) --------------------------------------------

  /** First page of library items of a type, in the chosen language. The type
   *  comes in as a query param so one route serves books/articles/audios/.... */
  @Get('library/items')
  async libraryItems(
    @Query('type') type: string,
    @Query('lang') lang: string,
  ): Promise<LibraryItem[]> {
    return this.content.getLibraryItems(parseLang(lang), parseLibraryType(type));
  }

  /** Library authors/sources list, in the chosen language. Declared before the
   *  :id route so "authors" is never mistaken for an item id. */
  @Get('library/authors')
  async libraryAuthors(@Query('lang') lang: string): Promise<LibraryAuthor[]> {
    return this.content.getLibraryAuthors(parseLang(lang));
  }

  /** One library item with its attachments, in the chosen language. */
  @Get('library/item/:id')
  async libraryItem(
    @Param('id') id: string,
    @Query('lang') lang: string,
  ): Promise<Attributed<LibraryItem>> {
    return this.content.getLibraryItem(parseLibraryId(id), parseLang(lang));
  }
}
