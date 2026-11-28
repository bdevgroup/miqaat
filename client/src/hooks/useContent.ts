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
    staleTime: Infinity,
    gcTime: Infinity,
    retry: 1,
  });
}
