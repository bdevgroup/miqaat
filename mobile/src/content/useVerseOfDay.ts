/**
 * Loads a "Verse of the day" through the shared @miqaat/content QuranEnc client.
 *
 * It fetches a single ayah from Surat al-Kahf (sura 18) in the active language,
 * which ties into the app's Friday / Al-Kahf theme. The verse index rotates by
 * day-of-year so the card changes daily without any backend. This exercises the
 * full shared path: fetch (mobile HttpClient) -> parse/narrow (package) ->
 * write-through (mobile cache) -> Attributed<Ayah> back to the UI.
 */
import { useEffect, useState } from 'react';
import {
  DEFAULT_TRANSLATION_KEYS,
  type Attributed,
  type Ayah,
} from '@miqaat/content';

import { getContentClients } from './clients';
import type { Lang } from '@/i18n/dict';

const AL_KAHF_SURA = 18;
const AL_KAHF_AYAH_COUNT = 110;

function ayahOfToday(now: Date): number {
  const start = new Date(now.getFullYear(), 0, 0);
  const dayOfYear = Math.floor((now.getTime() - start.getTime()) / 86_400_000);
  return (dayOfYear % AL_KAHF_AYAH_COUNT) + 1; // 1..110
}

export type VerseState =
  | { status: 'loading' }
  | { status: 'error'; error: string }
  | { status: 'ready'; verse: Attributed<Ayah> };

export function useVerseOfDay(lang: Lang): VerseState {
  const [state, setState] = useState<VerseState>({ status: 'loading' });

  useEffect(() => {
    let cancelled = false;
    setState({ status: 'loading' });

    const key = DEFAULT_TRANSLATION_KEYS[lang] ?? DEFAULT_TRANSLATION_KEYS.en!;
    const aya = ayahOfToday(new Date());

    getContentClients()
      .quran.aya(key, AL_KAHF_SURA, aya)
      .then((verse) => {
        if (!cancelled) setState({ status: 'ready', verse });
      })
      .catch((err: unknown) => {
        if (!cancelled) {
          setState({
            status: 'error',
            error: err instanceof Error ? err.message : String(err),
          });
        }
      });

    return () => {
      cancelled = true;
    };
  }, [lang]);

  return state;
}
