import { describe, it, expect, vi } from 'vitest';
import { createContentClients } from './index';
import { ISLAMHOUSE_PUBLIC_KEY, createIslamHouseClient } from './islamhouse';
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

const K = ISLAMHOUSE_PUBLIC_KEY;

const LIST_URL = `https://api3.islamhouse.com/v3/${K}/main/books/en/showall/1/40/json`;
const LIST_WIRE = {
  data: [
    {
      id: 2847107,
      title: "The Virtues and Etiquettes of the Prophet's Mosque",
      type: 'books',
      description: 'A short treatise.',
      source_language: 'en',
      translated_language: 'en',
      num_attachments: 1,
      prepared_by: [
        { id: 8636, title: 'Islamic Propagation Office in Rabwah', type: 'source', kind: 'source' },
      ],
    },
    {
      id: 2847108,
      title: 'Hisn Al-Muslim (Fortress of the Muslim)',
      type: 'books',
      description: 'Morning and evening remembrances.',
      translated_language: 'en',
      prepared_by: [
        { id: 999, title: 'Said bin Ali al-Qahtani', type: 'author', kind: 'author' },
      ],
    },
    // malformed row (no title) must be dropped, not crash
    { id: 'bad-no-title', type: 'books' },
  ],
};

const ITEM_URL = `https://api3.islamhouse.com/v3/${K}/main/get-item/2847108/en/json`;
const ITEM_WIRE = {
  id: 2847108,
  title: 'Hisn Al-Muslim (Fortress of the Muslim)',
  description: 'Morning and evening remembrances.',
  full_description: '<p>A complete collection of authentic supplications.</p>',
  type: 'books',
  translation_language: 'en',
  source_language: 'ar',
  prepared_by: [
    { id: 999, title: 'Said bin Ali al-Qahtani', type: 'author', kind: 'author' },
    { id: 8636, title: 'Islamic Propagation Office in Rabwah', type: 'source', kind: 'source' },
  ],
  attachments: [
    {
      order: 0,
      size: '1.44 MB',
      extension_type: 'PDF',
      description: 'Fortress of the Muslim',
      url: 'https://d1.islamhouse.com/data/en/ih_books/single/hisn.pdf',
    },
    {
      order: 1,
      size: '20.1 MB',
      extension_type: 'MP3',
      description: 'Audio recitation',
      url: 'https://d1.islamhouse.com/data/en/ih_sounds/single/hisn.mp3',
    },
  ],
};

const AUTHORS_URL =
  `https://api3.islamhouse.com/v3/${K}/main/get-authors-data/showall/showall/countdesc/en/1/40/json`;
const AUTHORS_WIRE = {
  links: { current_page: 1, pages_number: 273, total_items: 5442 },
  data: [
    { id: 8636, title: 'Islamic Propagation Office in Rabwah', items_count: '9682', description: 'A charity.' },
    { id: 8712, title: 'Islam : Question & Answer', items_count: 2637, description: '' },
    { id: 'bad', items_count: 1 }, // no title -> dropped
  ],
};

describe('IslamHouse library — listItems', () => {
  it('lists items by type+language, mapping fields and dropping bad rows', async () => {
    const { cache } = makeCache();
    const { http } = makeHttp({ [LIST_URL]: LIST_WIRE });
    const clients = createContentClients({ http, cache });

    const items = await clients.library.listItems({ type: 'books', language: 'en' });
    expect(items).toHaveLength(2);
    expect(items[0].id).toBe('2847107');
    expect(items[0].type).toBe('books');
    expect(items[0].publisher).toBe('Islamic Propagation Office in Rabwah');
    expect(items[1].title).toContain('Hisn Al-Muslim');
    expect(items[1].author).toBe('Said bin Ali al-Qahtani');
    // list rows carry a source url but no attachments yet
    expect(items[0].sourceUrl).toBe('https://islamhouse.com/en/p/2847107/');
    expect(items[0].attachments).toEqual([]);
  });

  it('defaults an empty type to showall', async () => {
    const SHOWALL_URL = `https://api3.islamhouse.com/v3/${K}/main/showall/en/showall/1/40/json`;
    const { cache } = makeCache();
    const { http, calls } = makeHttp({ [SHOWALL_URL]: { data: [] } });
    const clients = createContentClients({ http, cache });
    await clients.library.listItems({ type: '', language: 'en' });
    expect(calls[0]).toBe(SHOWALL_URL);
  });

  it('treats the v3 "no data" sentinel as an empty list, not an error', async () => {
    const { cache } = makeCache();
    const { http } = makeHttp({ [LIST_URL]: { error: 'Error: There is no Data' } });
    const clients = createContentClients({ http, cache });
    const items = await clients.library.listItems({ type: 'books', language: 'en' });
    expect(items).toEqual([]);
  });

  it('is cache-first: a second list read does not hit the network', async () => {
    const { cache } = makeCache();
    const { http, calls } = makeHttp({ [LIST_URL]: LIST_WIRE });
    const clients = createContentClients({ http, cache });
    await clients.library.listItems({ type: 'books', language: 'en' });
    await clients.library.listItems({ type: 'books', language: 'en' });
    expect(calls).toHaveLength(1);
  });

  it('throws on a malformed list body', async () => {
    const { cache } = makeCache();
    const { http } = makeHttp({ [LIST_URL]: { nope: true } });
    const clients = createContentClients({ http, cache });
    await expect(clients.library.listItems({ type: 'books', language: 'en' })).rejects.toThrow(
      /malformed/,
    );
  });
});

describe('IslamHouse library — item details', () => {
  it('maps details, derives attachment kinds, and attributes it', async () => {
    const { cache } = makeCache();
    const { http } = makeHttp({ [ITEM_URL]: ITEM_WIRE });
    const clients = createContentClients({ http, cache });

    const res = await clients.library.item('2847108', 'en');
    expect(res.data.title).toContain('Hisn Al-Muslim');
    // full_description wins over description, kept verbatim
    expect(res.data.description).toContain('authentic supplications');
    expect(res.data.language).toBe('en'); // served (translation) language
    expect(res.data.attachments).toHaveLength(2);
    expect(res.data.attachments[0].kind).toBe('pdf');
    expect(res.data.attachments[1].kind).toBe('audio');
    expect(res.data.attachments[1].url).toContain('.mp3');
    // attribution is mandatory and cites IslamHouse with author + publisher
    expect(res.attribution.platform).toBe('IslamHouse.com');
    expect(res.attribution.author).toBe('Said bin Ali al-Qahtani');
    expect(res.attribution.publisher).toBe('Islamic Propagation Office in Rabwah');
    expect(res.attribution.sourceUrl).toBe('https://islamhouse.com/en/p/2847108/');
  });

  it('writes attribution through so it survives offline, then serves from cache', async () => {
    const { cache, store } = makeCache();
    const { http, calls } = makeHttp({ [ITEM_URL]: ITEM_WIRE });
    const clients = createContentClients({ http, cache });

    await clients.library.item('2847108', 'en');
    const entry = store.get('islamhouse:item:en:2847108');
    expect(entry?.attribution.platform).toBe('IslamHouse.com');

    await clients.library.item('2847108', 'en');
    expect(calls).toHaveLength(1);
  });

  it('falls back to the cached copy when the network later fails', async () => {
    const { cache } = makeCache();
    const { http: okHttp } = makeHttp({ [ITEM_URL]: ITEM_WIRE });
    await createContentClients({ http: okHttp, cache }).library.item('2847108', 'en');

    const deadHttp: HttpClient = {
      getJson: vi.fn(async () => {
        throw new Error('ENETUNREACH');
      }),
    };
    const res = await createContentClients({ http: deadHttp, cache }).library.item('2847108', 'en');
    expect(res.data.title).toContain('Hisn Al-Muslim');
  });

  it('rejects a not-found item instead of caching an empty card', async () => {
    const { cache, store } = makeCache();
    const { http } = makeHttp({ [ITEM_URL]: { error: 'Error: There is no Data' } });
    const clients = createContentClients({ http, cache });
    await expect(clients.library.item('2847108', 'en')).rejects.toThrow(/not found/);
    expect(store.size).toBe(0);
  });
});

describe('IslamHouse library — authors', () => {
  it('lists authors with item counts, dropping bad rows', async () => {
    const { cache } = makeCache();
    const { http } = makeHttp({ [AUTHORS_URL]: AUTHORS_WIRE });
    const clients = createContentClients({ http, cache });
    const authors = await clients.library.listAuthors('en');
    expect(authors).toHaveLength(2);
    expect(authors[0]).toEqual({
      id: '8636',
      title: 'Islamic Propagation Office in Rabwah',
      itemsCount: 9682,
      description: 'A charity.',
    });
    expect(authors[1].itemsCount).toBe(2637);
  });
});

describe('IslamHouse library — api_key handling', () => {
  it('uses the documented public key by default', async () => {
    const { cache } = makeCache();
    const { http, calls } = makeHttp({ [LIST_URL]: { data: [] } });
    const clients = createContentClients({ http, cache });
    await clients.library.listItems({ type: 'books', language: 'en' });
    expect(calls[0]).toContain(`/v3/${ISLAMHOUSE_PUBLIC_KEY}/`);
  });

  it('uses an injected api_key when provided, overriding the public default', async () => {
    const MY_KEY = 'gatewayKey123';
    const url = `https://api3.islamhouse.com/v3/${MY_KEY}/main/books/en/showall/1/40/json`;
    const { cache } = makeCache();
    const { http, calls } = makeHttp({ [url]: { data: [] } });
    const client = createIslamHouseClient({ http, cache, apiKey: MY_KEY });
    await client.listItems({ type: 'books', language: 'en' });
    expect(calls[0]).toContain(`/v3/${MY_KEY}/`);
    expect(calls[0]).not.toContain(ISLAMHOUSE_PUBLIC_KEY);
  });

  it('falls back to the public key when the injected key is blank', async () => {
    const { cache } = makeCache();
    const { http, calls } = makeHttp({ [LIST_URL]: { data: [] } });
    const client = createIslamHouseClient({ http, cache, apiKey: '   ' });
    await client.listItems({ type: 'books', language: 'en' });
    expect(calls[0]).toContain(`/v3/${ISLAMHOUSE_PUBLIC_KEY}/`);
  });

  it('keeps the api_key out of the cache key so rotating it never orphans cache', async () => {
    const { cache, store } = makeCache();
    const { http } = makeHttp({ [LIST_URL]: LIST_WIRE });
    const client = createIslamHouseClient({ http, cache, apiKey: ISLAMHOUSE_PUBLIC_KEY });
    await client.listItems({ type: 'books', language: 'en' });
    expect([...store.keys()]).toContain('islamhouse:list:books:en');
    expect([...store.keys()].join()).not.toContain(ISLAMHOUSE_PUBLIC_KEY);
  });
});
