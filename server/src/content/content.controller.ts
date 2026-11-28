import { BadRequestException, Controller, Get, Param, Query } from '@nestjs/common';
import type { Attributed, Ayah, TranslationInfo } from '@miqaat/content';
import { ContentService } from './content.service';

const SUPPORTED_LANGS = new Set(['en', 'fr', 'ar']);

function parseLang(raw: string | undefined): string {
  const lang = (raw ?? 'en').toLowerCase();
  // Unknown languages fall back to English rather than erroring; the client
  // only ever sends en/fr/ar, but a stray value should still read.
  return SUPPORTED_LANGS.has(lang) ? lang : 'en';
}

function parseSura(raw: string): number {
  const n = Number(raw);
  if (!Number.isInteger(n) || n < 1 || n > 114) {
    throw new BadRequestException('sura must be an integer in 1..114');
  }
  return n;
}

@Controller('content')
export class ContentController {
  constructor(private readonly content: ContentService) {}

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

  /** Live QuranEnc translation list. */
  @Get('translations')
  async translations(): Promise<TranslationInfo[]> {
    return this.content.listTranslations();
  }
}
