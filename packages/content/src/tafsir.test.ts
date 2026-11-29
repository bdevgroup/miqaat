import { describe, it, expect, vi } from 'vitest';
import { createContentClients } from './index';
import type { ContentCache, HttpClient } from './ports';
import type { Attribution, CachedEntry } from './types';

function makeCache() {
  const store = new Map<string, CachedEntry<unknown>>();
  const cache: ContentCache = {
    get: vi.fn(async <T>(key: string): Promise<CachedEntry<T> | null> => {
      const hit = store.get(key);
      return hit ? (hit as CachedEntry<T>) : null;
    }),
    set: vi.fn(async <T>(key: string, value: T, meta: Attribution): Promise<void> => {
      store.set(key, { value, attribution: meta, fetchedAt: Date.now() });
    }),
  };
  return { cache, store };
}

function makeHttp(routes: Record<string, unknown>) {
  const calls: string[] = [];
  const http: HttpClient = {
    getJson: vi.fn(async <T>(url: string): Promise<T> => {
      calls.push(url);
      if (!(url in routes)) throw new Error(`no route: ${url}`);
      return routes[url] as T;
    }),
  };
  return { http, calls };
}

const TAFSIR_URL = 'https://quranenc.com/api/v1/tafsir/aya/arabic_saadi/18/1';
// The tafsir endpoint returns passage segments; 18:1 is covered by a 1–6 block
// (plus, here, an unrelated intro segment that must be filtered out).
const TAFSIR_WIRE = {
  result: [
    { id: 2900, sura: '18', from_aya: '0', to_aya: '0', type: 'مقدمة', text: 'Introduction to the surah' },
    { id: 2904, sura: '18', from_aya: '1', to_aya: '6', type: 'المقطع', text: 'Praise belongs to Allah who revealed the Book...' },
  ],
};

describe('QuranEnc tafsir — key mapping', () => {
  it('maps languages to As-Saadi keys and falls back to Arabic As-Saadi', async () => {
    const { cache } = makeCache();
    const { http } = makeHttp({});
    const q = createContentClients({ http, cache }).quran;
    expect(q.tafsirKeyForLanguage('ar')).toBe('arabic_saadi');
    expect(q.tafsirKeyForLanguage('ur')).toBe('urdu_saadi');
    // No English/French tafsir on QuranEnc → Arabic As-Saadi fallback.
    expect(q.tafsirKeyForLanguage('en')).toBe('arabic_saadi');
    expect(q.tafsirKeyForLanguage('fr')).toBe('arabic_saadi');
    expect(q.tafsirKeyForLanguage('xx')).toBe('arabic_saadi');
  });

  it('honours an overridden tafsir-key table', async () => {
    const { cache } = makeCache();
    const { http } = makeHttp({});
    const q = createContentClients({
      http,
      cache,
      tafsirKeys: { en: 'english_custom' },
    }).quran;
    expect(q.tafsirKeyForLanguage('en')).toBe('english_custom');
  });
});

describe('QuranEnc tafsir — fetch for an ayah', () => {
  it('keeps only the covering segment, reports the range, and attributes it', async () => {
    const { cache } = makeCache();
    const { http } = makeHttp({ [TAFSIR_URL]: TAFSIR_WIRE });
    const q = createContentClients({ http, cache }).quran;

    const res = await q.tafsir('arabic_saadi', 18, 1);
    expect(res.data.sura).toBe(18);
    expect(res.data.fromAya).toBe(1);
    expect(res.data.toAya).toBe(6);
    // intro segment (0–0) filtered out; only the 1–6 passage remains
    expect(res.data.text).toContain('Praise belongs to Allah');
    expect(res.data.text).not.toContain('Introduction');
    expect(res.attribution.platform).toBe('QuranEnc.com');
    expect(res.attribution.translationKey).toBe('arabic_saadi');
    expect(res.attribution.version).toBe('1.0.0');
    expect(res.attribution.author).toBe('Abd al-Rahman al-Saadi');
    expect(res.attribution.language).toBe('ar');
  });

  it('is cache-first and writes attribution through for offline', async () => {
    const { cache, store } = makeCache();
    const { http, calls } = makeHttp({ [TAFSIR_URL]: TAFSIR_WIRE });
    const q = createContentClients({ http, cache }).quran;

    await q.tafsir('arabic_saadi', 18, 1);
    await q.tafsir('arabic_saadi', 18, 1);
    expect(calls).toHaveLength(1);
    expect(store.get('quranenc:tafsir:arabic_saadi:18:1')?.attribution.author).toBe(
      'Abd al-Rahman al-Saadi',
    );
  });

  it('falls back to all segments when none explicitly cover the aya', async () => {
    const { cache } = makeCache();
    const url = 'https://quranenc.com/api/v1/tafsir/aya/arabic_saadi/18/99';
    const { http } = makeHttp({
      [url]: { result: [{ sura: '18', from_aya: '7', to_aya: '8', text: 'passage seven to eight' }] },
    });
    const q = createContentClients({ http, cache }).quran;
    const res = await q.tafsir('arabic_saadi', 18, 99);
    expect(res.data.text).toBe('passage seven to eight');
    expect(res.data.fromAya).toBe(7);
    expect(res.data.toAya).toBe(8);
  });

  it('throws on an empty tafsir result instead of caching blank text', async () => {
    const { cache, store } = makeCache();
    const { http } = makeHttp({ [TAFSIR_URL]: { result: [] } });
    const q = createContentClients({ http, cache }).quran;
    await expect(q.tafsir('arabic_saadi', 18, 1)).rejects.toThrow(/malformed/);
    expect(store.size).toBe(0);
  });
});
