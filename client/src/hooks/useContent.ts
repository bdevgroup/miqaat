import { useQuery } from '@tanstack/react-query';
import { api } from '@/lib/api';
import type { Lang } from '@/i18n/dict';

/**
 * Renderer-side mirrors of the @miqaat/content result shapes. The renderer
 * never imports the package (all outbound stays server-side via /api/content),
 * so these are kept in sync by hand with the server contract.
 */
export interface Ayah {
  sura: number;
  aya: number;
  arabic: string;
  translation: string;
  footnotes: string;
}

export interface Attribution {
  platform: string;
  translationKey?: string;
  version?: string | number;
  translator?: string;
  author?: string;
  publisher?: string;
  language: string;
  sourceUrl: string;
}

export interface AttributedAyat {
  data: Ayah[];
  attribution: Attribution;
}

export interface SurahOfDay extends AttributedAyat {
  sura: number;
}

export interface Tafsir {
  sura: number;
  fromAya: number;
  toAya: number;
  text: string;
}

export interface AttributedTafsir {
  data: Tafsir;
  attribution: Attribution;
}

export interface Hadith {
  id: number;
  text: string;
  translation: string;
  explanation: string;
  references: string[];
  title: string;
  grade: string;
}

export interface AttributedHadith {
  data: Hadith;
  attribution: Attribution;
}

export interface HadithCategory {
  id: string;
  title: string;
}

export interface HadithListItem {
  id: number;
  title: string;
}

/** One downloadable/playable file on a library item (Phase 3). */
export interface LibraryAttachment {
  url: string;
  kind: 'audio' | 'pdf' | 'document' | 'video' | 'other';
  label: string;
  sizeLabel: string;
}

/** One IslamHouse library item (Phase 3). Mirrors @miqaat/content LibraryItem. */
export interface LibraryItem {
  id: string;
  title: string;
  language: string;
  type: string;
  description: string;
  author: string;
  publisher: string;
  sourceUrl: string;
  attachments: LibraryAttachment[];
}

export interface AttributedLibraryItem {
  data: LibraryItem;
  attribution: Attribution;
}

/** One IslamHouse author/source (Phase 3). */
export interface LibraryAuthor {
  id: string;
  title: string;
  itemsCount: number;
  description: string;
}

/** Library item type slugs the server understands. */
export type LibraryType = 'showall' | 'books' | 'articles' | 'audios' | 'videos' | 'fatwa';

/** Content is immutable (Quran/tafsir) or stable (hadith); the server caches
 *  it permanently, so the renderer keeps it forever too. */
const IMMUTABLE = { staleTime: Infinity, gcTime: Infinity, retry: 1 } as const;

/**
 * Surah Al-Kahf (18) in the given UI language. Fetched lazily (gated by
 * `enabled`) so opening the reader is what triggers the one network call;
 * the server caches it permanently, so reopening is instant and offline-safe.
 * Quran text is immutable, hence the long staleTime and no refetching.
 */
export function useKahf(lang: Lang, enabled: boolean) {
  return useQuery({
    queryKey: ['content', 'kahf', lang],
    queryFn: async (): Promise<AttributedAyat> => {
      const { data } = await api.get<AttributedAyat>('/content/kahf', {
        params: { lang },
      });
      return data;
    },
    enabled,
    ...IMMUTABLE,
  });
}

/** Any surah by number, in the given UI language. Lazy (gated by `enabled`). */
export function useSurah(lang: Lang, sura: number, enabled: boolean) {
  return useQuery({
    queryKey: ['content', 'surah', lang, sura],
    queryFn: async (): Promise<AttributedAyat> => {
      const { data } = await api.get<AttributedAyat>(`/content/surah/${sura}`, {
        params: { lang },
      });
      return data;
    },
    enabled: enabled && sura > 0,
    ...IMMUTABLE,
  });
}

/** Daily-rotating "Surah of the day". The pick changes daily (server-side), so
 *  this is keyed by the local date to refetch across a midnight rollover. */
export function useSurahOfDay(lang: Lang, enabled: boolean) {
  const day = new Date().toISOString().slice(0, 10);
  return useQuery({
    queryKey: ['content', 'surah-of-day', lang, day],
    queryFn: async (): Promise<SurahOfDay> => {
      const { data } = await api.get<SurahOfDay>('/content/surah-of-day', {
        params: { lang },
      });
      return data;
    },
    enabled,
    ...IMMUTABLE,
  });
}

/** Tafsir for a single ayah, in the given UI language. Lazy — opening the
 *  drawer is what triggers the fetch. */
export function useTafsir(lang: Lang, sura: number, aya: number, enabled: boolean) {
  return useQuery({
    queryKey: ['content', 'tafsir', lang, sura, aya],
    queryFn: async (): Promise<AttributedTafsir> => {
      const { data } = await api.get<AttributedTafsir>(`/content/tafsir/${sura}/${aya}`, {
        params: { lang },
      });
      return data;
    },
    enabled: enabled && sura > 0 && aya > 0,
    ...IMMUTABLE,
  });
}

/** Daily-rotating "Hadith of the day". Keyed by local date for the rollover. */
export function useHadithOfDay(lang: Lang, enabled: boolean) {
  const day = new Date().toISOString().slice(0, 10);
  return useQuery({
    queryKey: ['content', 'hadith-of-day', lang, day],
    queryFn: async (): Promise<AttributedHadith> => {
      const { data } = await api.get<AttributedHadith>('/content/hadith/of-day', {
        params: { lang },
      });
      return data;
    },
    enabled,
    ...IMMUTABLE,
  });
}

/** HadeethEnc topic list, in the given UI language. */
export function useHadithCategories(lang: Lang, enabled: boolean) {
  return useQuery({
    queryKey: ['content', 'hadith-categories', lang],
    queryFn: async (): Promise<HadithCategory[]> => {
      const { data } = await api.get<HadithCategory[]>('/content/hadith/categories', {
        params: { lang },
      });
      return data;
    },
    enabled,
    ...IMMUTABLE,
  });
}

/** First page of hadiths in a category. */
export function useHadithList(lang: Lang, categoryId: string | null, enabled: boolean) {
  return useQuery({
    queryKey: ['content', 'hadith-list', lang, categoryId],
    queryFn: async (): Promise<HadithListItem[]> => {
      const { data } = await api.get<HadithListItem[]>(
        `/content/hadith/category/${categoryId}`,
        { params: { lang } },
      );
      return data;
    },
    enabled: enabled && !!categoryId,
    ...IMMUTABLE,
  });
}

/** One explained hadith by id, in the given UI language. */
export function useHadith(lang: Lang, id: number | null, enabled: boolean) {
  return useQuery({
    queryKey: ['content', 'hadith', lang, id],
    queryFn: async (): Promise<AttributedHadith> => {
      const { data } = await api.get<AttributedHadith>(`/content/hadith/${id}`, {
        params: { lang },
      });
      return data;
    },
    enabled: enabled && !!id,
    ...IMMUTABLE,
  });
}

// --- Library (IslamHouse.com) ----------------------------------------------

/** First page of library items of a type, in the given UI language. Lazy —
 *  gated by `enabled` so the opt-in library only fetches when opened. */
export function useLibraryItems(lang: Lang, type: LibraryType, enabled: boolean) {
  return useQuery({
    queryKey: ['content', 'library-items', lang, type],
    queryFn: async (): Promise<LibraryItem[]> => {
      const { data } = await api.get<LibraryItem[]>('/content/library/items', {
        params: { lang, type },
      });
      return data;
    },
    enabled,
    ...IMMUTABLE,
  });
}

/** One library item with its attachments, in the given UI language. */
export function useLibraryItem(lang: Lang, id: string | null, enabled: boolean) {
  return useQuery({
    queryKey: ['content', 'library-item', lang, id],
    queryFn: async (): Promise<AttributedLibraryItem> => {
      const { data } = await api.get<AttributedLibraryItem>(`/content/library/item/${id}`, {
        params: { lang },
      });
      return data;
    },
    enabled: enabled && !!id,
    ...IMMUTABLE,
  });
}

/** Library authors/sources list, in the given UI language. */
export function useLibraryAuthors(lang: Lang, enabled: boolean) {
  return useQuery({
    queryKey: ['content', 'library-authors', lang],
    queryFn: async (): Promise<LibraryAuthor[]> => {
      const { data } = await api.get<LibraryAuthor[]>('/content/library/authors', {
        params: { lang },
      });
      return data;
    },
    enabled,
    ...IMMUTABLE,
  });
}
