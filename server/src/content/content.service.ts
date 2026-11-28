import { Injectable, Logger } from '@nestjs/common';
import {
  createContentClients,
  type Attributed,
  type Ayah,
  type ContentClients,
  type TranslationInfo,
} from '@miqaat/content';
import { DatabaseService } from '../common/database.service';
import { AxiosHttpClient } from './http-client';
import { SqliteContentCache } from './content-cache';

/**
 * Wraps the platform-agnostic @miqaat/content clients for the desktop server.
 * Instantiates the factory once with the axios HttpClient and the SQLite
 * ContentCache, and resolves the app language to a QuranEnc translation key.
 * All outbound network stays here (server-side); the renderer never calls
 * quranenc.com, so the renderer CSP does not widen.
 */
@Injectable()
export class ContentService {
  private readonly logger = new Logger(ContentService.name);
  private readonly clients: ContentClients;

  constructor(private readonly database: DatabaseService) {
    this.clients = createContentClients({
      http: new AxiosHttpClient(),
      cache: new SqliteContentCache(this.database),
    });
  }

  /** Full surah in the chosen app language, wrapped with its attribution. */
  async getSurah(language: string, sura: number): Promise<Attributed<Ayah[]>> {
    const key = this.clients.quran.keyForLanguage(language);
    return this.clients.quran.sura(key, sura);
  }

  /** Surah Al-Kahf (18) — the Phase 1 Friday reader. */
  async getKahf(language: string): Promise<Attributed<Ayah[]>> {
    return this.getSurah(language, 18);
  }

  /** Live QuranEnc translation list (for a future picker / sources panel). */
  async listTranslations(): Promise<TranslationInfo[]> {
    return this.clients.quran.listTranslations();
  }
}
