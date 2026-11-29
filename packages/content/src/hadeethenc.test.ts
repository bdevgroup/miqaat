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

/** HttpClient fake backed by a route table, counting calls. */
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

const CATS_URL = 'https://hadeethenc.com/api/v1/categories/list/?language=en';
const CATS_WIRE = [
  { id: '1', title: "The Noble Qur'an and Qur'anic Sciences", hadeeths_count: '81', parent_id: null },
  { id: '3', title: 'The Creed', hadeeths_count: '471', parent_id: null },
  // a malformed row (no title) must be dropped, not crash
  { id: '9', hadeeths_count: '8', parent_id: '1' },
];

const ONE_URL = 'https://hadeethenc.com/api/v1/hadeeths/one/?language=en&id=66535';
const ONE_WIRE = {
  id: '66535',
  title: 'None of you truly believes until his desire follows what I brought',
  hadeeth: 'The Messenger of Allah said: None of you believes...',
  hadeeth_ar: 'عن النبي صلى الله عليه وسلم قال: لا يؤمن أحدكم...',
  explanation: 'The Prophet clarified that complete faith requires...',
  attribution: "We narrated it in the book 'Al-Hujjah' with an authentic chain",
  grade: 'An-Nawawi said: This is an authentic Hadith',
  hints: ['A rule of yielding to the Shariah.'],
};

describe('HadeethEnc client — categories', () => {
  it('fetches and maps the flat category list, dropping malformed rows', async () => {
    const { cache } = makeCache();
    const { http } = makeHttp({ [CATS_URL]: CATS_WIRE });
    const clients = createContentClients({ http, cache });

    const cats = await clients.hadith.categories('en');
    expect(cats).toEqual([
      { id: '1', title: "The Noble Qur'an and Qur'anic Sciences" },
      { id: '3', title: 'The Creed' },
    ]);
  });

  it('is cache-first: a second read does not hit the network', async () => {
    const { cache } = makeCache();
    const { http, calls } = makeHttp({ [CATS_URL]: CATS_WIRE });
    const clients = createContentClients({ http, cache });

    await clients.hadith.categories('en');
    await clients.hadith.categories('en');
    expect(calls).toHaveLength(1);
  });

  it('throws on a malformed categories body', async () => {
    const { cache } = makeCache();
    const { http } = makeHttp({ [CATS_URL]: { not: 'an array' } });
    const clients = createContentClients({ http, cache });
    await expect(clients.hadith.categories('en')).rejects.toThrow(/malformed/);
  });
});

const LIST_URL =
  'https://hadeethenc.com/api/v1/hadeeths/list/?language=en&category_id=3&page=1&per_page=20';
const LIST_WIRE = {
  data: [
    { id: '66535', title: 'None of you truly believes...', translations: ['en', 'ar'] },
    { id: '3272', title: 'By the One in Whose Hand...', translations: ['en'] },
    { id: 'bad', title: 'dropped: non-numeric id' },
  ],
  total: 471,
};

describe('HadeethEnc client — category listing', () => {
  it('fetches a category page and maps id/title, dropping bad rows', async () => {
    const { cache } = makeCache();
    const { http } = makeHttp({ [LIST_URL]: LIST_WIRE });
    const clients = createContentClients({ http, cache });

    const items = await clients.hadith.list('3', 'en');
    expect(items).toEqual([
      { id: 66535, title: 'None of you truly believes...' },
      { id: 3272, title: 'By the One in Whose Hand...' },
    ]);
  });

  it('is cache-first for a category page', async () => {
    const { cache } = makeCache();
    const { http, calls } = makeHttp({ [LIST_URL]: LIST_WIRE });
    const clients = createContentClients({ http, cache });
    await clients.hadith.list('3', 'en');
    await clients.hadith.list('3', 'en');
    expect(calls).toHaveLength(1);
  });
});

describe('HadeethEnc client — one hadith', () => {
  it('maps text/translation/explanation/references and attributes it', async () => {
    const { cache } = makeCache();
    const { http } = makeHttp({ [ONE_URL]: ONE_WIRE });
    const clients = createContentClients({ http, cache });

    const res = await clients.hadith.byId(66535, 'en');
    // Arabic is the canonical source text; translation is the served language.
    expect(res.data.text).toBe(ONE_WIRE.hadeeth_ar);
    expect(res.data.translation).toBe(ONE_WIRE.hadeeth);
    expect(res.data.explanation).toBe(ONE_WIRE.explanation);
    expect(res.data.title).toContain('None of you');
    expect(res.data.grade).toContain('authentic');
    // references carry narration attribution + grade
    expect(res.data.references).toHaveLength(2);
    expect(res.data.references[0]).toContain('Al-Hujjah');
    // attribution is mandatory and cites HadeethEnc with a working source url
    expect(res.attribution.platform).toBe('HadeethEnc.com');
    expect(res.attribution.language).toBe('en');
    expect(res.attribution.sourceUrl).toBe('https://hadeethenc.com/en/browse/hadith/66535');
  });

  it('writes attribution through so it survives offline, then serves from cache', async () => {
    const { cache, store } = makeCache();
    const { http, calls } = makeHttp({ [ONE_URL]: ONE_WIRE });
    const clients = createContentClients({ http, cache });

    await clients.hadith.byId(66535, 'en');
    const entry = store.get('hadeethenc:one:en:66535');
    expect(entry).toBeTruthy();
    expect(entry?.attribution.platform).toBe('HadeethEnc.com');

    await clients.hadith.byId(66535, 'en');
    expect(calls).toHaveLength(1);
  });

  it('falls back to the cached copy when the network later fails', async () => {
    const { cache } = makeCache();
    const { http: okHttp } = makeHttp({ [ONE_URL]: ONE_WIRE });
    await createContentClients({ http: okHttp, cache }).hadith.byId(66535, 'en');

    const deadHttp: HttpClient = {
      getJson: vi.fn(async () => {
        throw new Error('ENETUNREACH');
      }),
    };
    const res = await createContentClients({ http: deadHttp, cache }).hadith.byId(66535, 'en');
    expect(res.data.translation).toBe(ONE_WIRE.hadeeth);
    expect(res.attribution.platform).toBe('HadeethEnc.com');
  });

  it('throws on a cold miss when the network fails and nothing is cached', async () => {
    const { cache } = makeCache();
    const deadHttp: HttpClient = {
      getJson: vi.fn(async () => {
        throw new Error('ENETUNREACH');
      }),
    };
    const clients = createContentClients({ http: deadHttp, cache });
    await expect(clients.hadith.byId(66535, 'en')).rejects.toThrow('ENETUNREACH');
  });

  it('rejects a hadith with no text instead of caching an empty card', async () => {
    const { cache, store } = makeCache();
    const { http } = makeHttp({ [ONE_URL]: { id: '66535', title: 'x' } });
    const clients = createContentClients({ http, cache });
    await expect(clients.hadith.byId(66535, 'en')).rejects.toThrow(/malformed/);
    expect(store.size).toBe(0);
  });
});
