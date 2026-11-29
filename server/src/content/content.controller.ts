import { BadRequestException, Controller, Get, Param, Query } from '@nestjs/common';
import type {
  Attributed,
  Ayah,
  Category,
  Hadith,
  HadithListItem,
  Tafsir,
  TranslationInfo,
} from '@miqaat/content';
import { ContentService } from './content.service';

const SUPPORTED_LANGS = new Set(['en', 'fr', 'ar', 'ur']);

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
}
