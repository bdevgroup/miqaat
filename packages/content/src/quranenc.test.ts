import { describe, it, expect, vi } from 'vitest';
import { createContentClients } from './index';
import type { ContentCache, HttpClient } from './ports';
import type { Attribution, CachedEntry } from './types';

/** In-memory ContentCache fake. No platform, no SQLite. */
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

/** HttpClient fake backed by a route table. Each call is counted so we can
 *  assert cache-first behaviour (no second fetch). */
function makeHttp(routes: Record<string, unknown>) {
  const calls: string[] = [];
  const http: HttpClient = {
    getJson: vi.fn(async <T>(url: string): Promise<T> => {
      calls.push(url);
      if (!(url in routes)) {
        throw new Error(`no route: ${url}`);
      }
      return routes[url] as T;
    }),
  };
  return { http, calls };
}

const KAHF_FIRST_TWO = {
  result: [
    { id: '2141', sura: '18', aya: '1', arabic_text: 'ٱلۡحَمۡدُ', translation: 'All praise', footnotes: '' },
    { id: '2142', sura: '18', aya: '2', arabic_text: 'قَيِّمٗا', translation: 'Straight', footnotes: 'note' },
  ],
};

const SURA_URL = 'https://quranenc.com/api/v1/translation/sura/english_saheeh/18';
const AYA_URL = 'https://quranenc.com/api/v1/translation/aya/english_saheeh/18/10';

describe('QuranEnc client — surah', () => {
  it('fetches, maps the wire shape to Ayah[], and wraps it with attribution', async () => {
    const { cache } = makeCache();
    const { http } = makeHttp({ [SURA_URL]: KAHF_FIRST_TWO });
    const clients = createContentClients({ http, cache });

    const res = await clients.quran.sura('english_saheeh', 18);

    expect(res.data).toHaveLength(2);
    expect(res.data[0]).toEqual({
      sura: 18,
      aya: 1,
      arabic: 'ٱلۡحَمۡدُ',
      translation: 'All praise',
      footnotes: '',
    });
    // footnotes from the source are preserved verbatim
    expect(res.data[1].footnotes).toBe('note');
    // attribution is mandatory and carries the version + platform
    expect(res.attribution.platform).toBe('QuranEnc.com');
    expect(res.attribution.translationKey).toBe('english_saheeh');
    expect(res.attribution.version).toBe('1.1.2');
    expect(res.attribution.translator).toBe('Saheeh International');
    expect(res.attribution.language).toBe('en');
    expect(res.attribution.sourceUrl).toContain('english_saheeh');
  });

  it('is cache-first: a second read does not hit the network', async () => {
    const { cache } = makeCache();
    const { http, calls } = makeHttp({ [SURA_URL]: KAHF_FIRST_TWO });
    const clients = createContentClients({ http, cache });

    await clients.quran.sura('english_saheeh', 18);
    await clients.quran.sura('english_saheeh', 18);

    expect(calls).toHaveLength(1);
    expect(cache.set).toHaveBeenCalledTimes(1);
  });

  it('writes attribution through to the cache so it survives offline', async () => {
    const { cache, store } = makeCache();
    const { http } = makeHttp({ [SURA_URL]: KAHF_FIRST_TWO });
    const clients = createContentClients({ http, cache });

    await clients.quran.sura('english_saheeh', 18);

    const entry = store.get('quranenc:sura:english_saheeh:18');
    expect(entry).toBeTruthy();
    expect(entry?.attribution.version).toBe('1.1.2');
    expect(typeof entry?.fetchedAt).toBe('number');
  });

  it('falls back to the cached copy when the network later fails', async () => {
    const { cache } = makeCache();
    // First client has a working route and warms the shared cache.
    const { http: okHttp } = makeHttp({ [SURA_URL]: KAHF_FIRST_TWO });
    await createContentClients({ http: okHttp, cache }).quran.sura('english_saheeh', 18);

    // Second client shares the cache but its network is dead.
    const deadHttp: HttpClient = {
      getJson: vi.fn(async () => {
        throw new Error('ENETUNREACH');
      }),
    };
    const offline = createContentClients({ http: deadHttp, cache });
    const res = await offline.quran.sura('english_saheeh', 18);

    expect(res.data).toHaveLength(2);
    expect(res.attribution.version).toBe('1.1.2');
  });

  it('throws on a cold miss when the network fails and nothing is cached', async () => {
    const { cache } = makeCache();
    const deadHttp: HttpClient = {
      getJson: vi.fn(async () => {
        throw new Error('ENETUNREACH');
      }),
    };
    const clients = createContentClients({ http: deadHttp, cache });

    await expect(clients.quran.sura('english_saheeh', 18)).rejects.toThrow('ENETUNREACH');
  });

  it('rejects a malformed response instead of caching empty text', async () => {
    const { cache, store } = makeCache();
    const { http } = makeHttp({ [SURA_URL]: { result: [{ sura: '18' /* no arabic */ }] } });
    const clients = createContentClients({ http, cache });

    await expect(clients.quran.sura('english_saheeh', 18)).rejects.toThrow(/malformed/);
    expect(store.size).toBe(0);
  });
});

describe('QuranEnc client — single ayah', () => {
  it('maps the single-object result shape and attributes it', async () => {
    const { cache } = makeCache();
    const { http } = makeHttp({
      [AYA_URL]: {
        result: { id: '2150', sura: '18', aya: '10', arabic_text: 'إِذۡ', translation: 'When', footnotes: '' },
      },
    });
    const clients = createContentClients({ http, cache });

    const res = await clients.quran.aya('english_saheeh', 18, 10);
    expect(res.data.aya).toBe(10);
    expect(res.data.translation).toBe('When');
    expect(res.attribution.platform).toBe('QuranEnc.com');
  });
});

describe('QuranEnc client — language mapping & config', () => {
  it('maps en/fr/ar to the default keys', async () => {
    const { cache } = makeCache();
    const { http } = makeHttp({});
    const q = createContentClients({ http, cache }).quran;
    expect(q.keyForLanguage('en')).toBe('english_saheeh');
    expect(q.keyForLanguage('fr')).toBe('french_rashid');
    expect(q.keyForLanguage('ar')).toBe('arabic_moyassar');
  });

  it('falls back to English Saheeh for an unknown language', async () => {
    const { cache } = makeCache();
    const { http } = makeHttp({});
    const q = createContentClients({ http, cache }).quran;
    expect(q.keyForLanguage('xx')).toBe('english_saheeh');
  });

  it('honours an overridden translation-key table', async () => {
    const { cache } = makeCache();
    const { http } = makeHttp({});
    const q = createContentClients({
      http,
      cache,
      translationKeys: { en: 'english_hilali_khan' },
    }).quran;
    expect(q.keyForLanguage('en')).toBe('english_hilali_khan');
  });

  it('still attributes an unknown key with a complete citation', async () => {
    const { cache } = makeCache();
    // A key with no bundled meta: language is derived from the key prefix.
    const url = 'https://quranenc.com/api/v1/translation/sura/bengali_zakaria/18';
    const { http } = makeHttp({
      [url]: { result: [{ sura: '18', aya: '1', arabic_text: 'ا', translation: 'ত', footnotes: '' }] },
    });
    const res = await createContentClients({ http, cache }).quran.sura('bengali_zakaria', 18);
    expect(res.attribution.platform).toBe('QuranEnc.com');
    expect(res.attribution.translationKey).toBe('bengali_zakaria');
    expect(res.attribution.language).toBe('bengali');
    expect(res.attribution.sourceUrl).toContain('bengali_zakaria');
  });
});

describe('factory shape', () => {
  it('exposes a real hadith client (Phase 2) and a stubbed library (Phase 3)', async () => {
    const { cache } = makeCache();
    const { http } = makeHttp({});
    const clients = createContentClients({ http, cache });
    expect(clients.hadith).toBeTruthy();
    expect(clients.library).toBeTruthy();
    // Library is still a Phase 3 stub and rejects accordingly.
    await expect(clients.library.listItems({ type: 'book', language: 'en' })).rejects.toThrow(/Phase 3/);
    // Hadith is implemented: with no matching route the fake http throws a
    // network error (not a "not implemented" message), and the cold-miss path
    // surfaces it. Behaviour is covered in full by hadeethenc.test.ts.
    await expect(clients.hadith.categories('en')).rejects.toThrow(/no route/);
  });
});
