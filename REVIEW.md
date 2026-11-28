# Miqāt — Scan, Review, and a v-next Proposal

Prepared for Youssef, 28 Nov 2026. Context: Abdullah Radman (IslamHouse.com / QuranEnc.com / HadeethEnc.com) wrote on 27 Nov offering their content for free, credit-only, and asked for the project name and its needs so he can add Miqāt to the IslamHouse partners. This document covers four things: what the app is today, an honest review, a proposed next version built around that offer, and the points to send back to Abdullah.

Style note: no em dashes anywhere, per request.

---

## 1. Scan — what Miqāt is and what it runs on

**In one line.** Miqāt (ميقات, "an appointed time") is a serene, local-first desktop app for prayer times, Qibla, the Hijri calendar, and Athan playback. It ships for Windows, macOS, and Linux from miqaaat.com, is MIT licensed, and is at version 1.0.9.

**Stack and shape.** It is a three-process Electron app organised as an npm-workspaces monorepo:

- **`server/`** — NestJS 10, SQLite via `better-sqlite3` with raw prepared SQL, prayer math via `adhan` 4, `axios`, `luxon`. Runs in-process inside Electron's main (not a child process), bound to `127.0.0.1:3001` with CORS locked.
- **`client/`** — React 18, Vite 6, TanStack Query 5, Tailwind 4, shadcn/ui, MapLibre GL, zustand, lucide-react. Seven swappable home layouts, four themes (Miqāt default, Light, Dark, Paper).
- **`electron/`** — Electron 34, electron-builder (ZIP/DMG/AppImage/deb), electron-updater, tray, always-on-top widget (`?mode=widget`), athan scheduler, port scanner.

**Why in-process NestJS.** Documented in [docs/architecture.md](docs/architecture.md): spawning a Node child in a packaged Electron app fails with `ENOENT` because `process.execPath` is the Electron binary. A `Module._resolveFilename` shim lets the required server resolve deps from Electron's own `node_modules`, saving roughly 200 MB. This is a deliberate, well-reasoned design, not an accident.

**Current features** (confirmed from code, not just the README):

- Prayer times: Fajr, Sunrise, Dhuhr, Asr, Maghrib, Isha, computed offline with `adhan`, then verified against Aladhan in the background. 14 calculation methods plus a custom-angle mode, four madhabs. ([server/src/prayer-times](server/src/prayer-times))
- Location: GPS plus worldwide city search via Nominatim, saved locations, one `is_current` at a time.
- Athan player: four built-in reciters (Makkah, Madina, Al-Aqsa, Egypt), Dua-after-Athan, per-prayer reciter overrides, user-uploaded custom reciters.
- Live radio: eight curated streams, seven inline from qurango.net plus one external (SNRT Assadissa). ([client/src/types/index.ts](client/src/types/index.ts))
- Qibla: bearing arrow plus a MapLibre map with a line to Makkah.
- Hijri: Umm al-Qura offline via `Intl`, plus a Gregorian/Hijri converter.
- Jumu'ah mode (Fridays): a live "ajr ladder" meter from a hadith (Bukhari 881 / Muslim 850), a Salawat tasbih counter, an hour-of-acceptance banner, and three Friday notifications. ([client/src/lib/jumuah.ts](client/src/lib/jumuah.ts))
- Notifications, pre-alerts (0/5/10/15/30 min), auto-launch on login, monthly calendar with print-to-PDF, compact and widget modes, product tour.
- i18n: English, French, Arabic with full RTL. 246 string keys in one dictionary. ([client/src/i18n/dict.ts](client/src/i18n/dict.ts))

**What content and data it uses today — the key question.** This is the crux for the IslamHouse decision:

| Content type | Today | Source |
| --- | --- | --- |
| Prayer-time calculation | Bundled (offline) | `adhan` library, verified by Aladhan API |
| Hijri dates | Bundled (offline) | `Intl` Umm al-Qura, Aladhan fallback |
| Geocoding | Live | Nominatim (OpenStreetMap) |
| Athan audio | Bundled MP3s, re-fetched by a script | islamcan.com, archive.org |
| Live Quran radio | Live streams | qurango.net, SNRT |
| **Quran text** | **None in-app** | A button deep-links out to quran.com |
| **Quran translations (meanings)** | **None** | Not present |
| **Tafsir** | **None** | Not present |
| **Hadith** | **None in-app** | Al-Kahf is an external link to `quran.com/al-kahf` ([JumuahAdhkar.tsx](client/src/components/jumuah/JumuahAdhkar.tsx)) |
| **Books / articles / audio library** | **None** | Not present |

The headline finding: **Miqāt today owns the "time" layer completely and owns almost none of the "text" layer.** Every Quran or hadith touchpoint is an outbound link to someone else's website. There is no in-app reading surface. The roadmap already flags Quran integration as the next feature and even names a candidate (Al-Quran Cloud API). IslamHouse arrives at exactly the moment this gap is the top of the backlog.

---

## 2. Review — quality, architecture, risks

Short version: this is an unusually clean, mature solo codebase. The engineering bar is high. The real gaps are product-content gaps, not code-rot gaps.

### What is strong

- **Architecture is coherent and documented.** The three-process split, the in-process NestJS rationale, the state layering (TanStack Query for server state, a single 1 Hz `TickContext` for countdowns instead of per-component timers, zustand for audio) are all deliberate and written down in `docs/`. The 1 Hz tick broadcaster is a genuinely good decision that keeps the render path cheap.
- **Offline-first is real, not a slogan.** Prayer times compute locally and instantly, then reconcile with Aladhan in the background. The source badge honestly shows "Local" versus "Verified".
- **Security posture is thoughtful.** The server binds to loopback only with CORS locked. The custom-reciter upload does magic-byte sniffing (ID3, MPEG sync, OggS, RIFF/WAVE, ftyp) rather than trusting the browser MIME header, with a 10 MB cap. ([custom-reciters.controller.ts](server/src/custom-reciters/custom-reciters.controller.ts)) That is the kind of check most hobby projects skip.
- **i18n and RTL are wired from the foundation, not bolted on.** Arabic is a first-class locale with a dedicated Amiri wordmark, locale-aware Hijri formatting, and `dir: 'rtl'` in the language table. Adding Urdu or other RTL languages would reuse the same path. This matters a lot for the IslamHouse direction, where most new value is multilingual text.
- **Tests exist and are meaningful.** A 250-case Aladhan parity sweep plus adhan-compute and qibla specs on the server, and a Playwright smoke test. CI and a full release matrix (`ci.yml`, `release.yml`) are in place.
- **Honest docs.** The audio, architecture, and releasing docs are specific and candid about trade-offs (for example, why Assadissa is an external link, why universal mac binaries were dropped). The CHANGELOG and ROADMAP are disciplined.

### Risks and gaps (concrete)

1. **Security: `script-src` allows `'unsafe-eval'` and `'unsafe-inline'`.** ([client/index.html](client/index.html) CSP) The project's own ROADMAP already names removing `'unsafe-eval'` as the blocker for a web build. In a packaged Electron app the blast radius is smaller, but any future remote-content feature (which the IslamHouse direction implies) raises the stakes. Tighten this before pulling in remote text.
2. **Signing not yet wired, though the Apple cert is now in hand.** macOS builds currently ship unsigned and need a `xattr -cr` Terminal step; Windows trips SmartScreen. Youssef already holds an Apple Developer license, so macOS signing and notarization is now an afternoon of plumbing, not a budget decision: wire `CSC_LINK`, `APPLE_ID`, `APPLE_APP_SPECIFIC_PASSWORD`, and `APPLE_TEAM_ID` into the GitHub repo secrets the release workflow already references, and drop the `mac.identity: null` flag. That removes the biggest macOS adoption tax immediately. Windows signing (an OV/EV cert) remains a separate, still-open budget item.
3. **Content is all outbound links.** As above. Users leave the app to read Al-Kahf. There is no offline Quran, no translation, no tafsir, no hadith text. This is the product ceiling right now.
4. **A few data-model nits.** `MADHABS` in [types/index.ts](client/src/types/index.ts) gives three entries the same `id: '0'` (Shafi/Maliki/Hanbali), which is correct for the Asr calc but means the UI cannot distinguish them on save; minor, but worth a comment or a display-only field. `AppSettings` stores everything as strings (SQLite key-value), which is pragmatic but pushes parsing into many call sites.
5. **Single maintainer, no SLA.** Stated openly in the ROADMAP. Any partnership plan has to respect that bandwidth is the scarcest resource. Favor integrations that are "fetch, cache, attribute" over anything that needs ongoing editorial work.
6. **Audio sourcing is informal.** Athan MP3s come from islamcan.com and archive.org via a fetch script, with a hand-maintained `LICENSES.md`. Licensing is handled honestly but is fragile. IslamHouse audio could put some of this on firmer, clearly-licensed footing.

### Verdict

The code does not need rescuing. It needs **content depth**, and that is precisely what the IslamHouse offer provides. The right framing for v-next is not "rewrite", it is "add the text layer the architecture was already built to hold".

---

## 3. Proposed v-next — Miqāt as a time-and-text companion

**Thesis.** Keep the local-first, no-account, ad-free soul of the app. Use IslamHouse's free, credit-only content to turn every existing outbound link into an in-app surface, and to add a small, well-curated reading layer. Cache aggressively in the SQLite the app already runs, so offline-first still holds. Attribution becomes a first-class, visible feature, not fine print.

### What IslamHouse unlocks, mapped to concrete features

All endpoints below are from IslamHouse's public hub. QuranEnc and HadeethEnc need no API key; some IslamHouse gateway endpoints take an `api_key` parameter. Everything is JSON.

| Miqāt feature | IslamHouse source | Endpoint shape |
| --- | --- | --- |
| **In-app Surah of the day** card | QuranEnc translations (meanings) in the user's language | `GET quranenc.com/api/v1/translation/aya/{translation_key}/{sura}/{aya}` and the full-surah variant |
| **Al-Kahf reader** (replaces the quran.com link) with verse text plus a chosen-language meaning | QuranEnc full-surah translation, optional ayah audio | full-surah endpoint, `quranenc_aya_audio` for MP3 per ayah |
| **Tafsir drawer** under any ayah | QuranEnc (service advertises "tafsirs and translations") | translation/tafsir resource keyed by `{key}/{sura}/{aya}` |
| **Hadith of the day** plus a small browsable collection with explanation and references | HadeethEnc, explained hadith in 72 languages | `GET hadeethenc.com/api/v1/hadeeths/one/`, categories, list, details by `id` and `language` |
| **Adhkar / reading library** (the ROADMAP's morning/evening adhkar and Hisn al-Muslim idea) | IslamHouse books, articles, audio in 100+ languages | `api3.islamhouse.com/v3` list-items / item-details / list-authors |
| **Expanded, clearly-licensed audio** | IslamHouse audio library | IslamHouse audio endpoints |
| **More languages, free** | QuranEnc 56 languages, HadeethEnc 72, IslamHouse 100+ | per-request `?language=` |

Two things to note. First, this directly retires the weakest part of the app (every Quran/hadith touchpoint is currently a link out). Second, it leans on the exact strength the codebase already has: RTL-ready, multilingual, SQLite-cached, offline-first.

### Attribution design (this is a feature, not a footnote)

IslamHouse's terms are simple and generous, and the app should honor them visibly:

- Do not alter the original text (no edits to attributed content).
- Cite the source clearly: IslamHouse.com, QuranEnc.com, or HadeethEnc.com, with the author, translator, or publisher when available.
- Keep version information, especially QuranEnc translation version numbers and metadata.

Concrete implementation:
- Every ayah, tafsir, and hadith surface shows a small, persistent source line (for example "Translation: Saheeh International via QuranEnc.com, v{n}").
- Store the translation key, version number, author/translator, and fetch date in the SQLite cache row, so attribution travels with the cached text and survives offline.
- Add a dedicated "Sources and credits" panel in Settings and in the About/Help dialog listing IslamHouse, QuranEnc, HadeethEnc with links, matching the style of the existing Acknowledgments in the README.
- Keep a cache-invalidation hook on translation version so a bumped QuranEnc version re-fetches rather than silently serving stale text.

### Technical integration plan

- **New NestJS modules** mirroring the existing `prayer-times` + `aladhan-client` pattern: a thin `quranenc-client`, `hadeethenc-client`, and `islamhouse-client`, each `axios`-based with a timeout and a warn-on-fail fallback, exactly like [aladhan-client.ts](server/src/prayer-times/aladhan-client.ts). This keeps all network calls server-side and off the renderer.
- **New SQLite migrations** (the project is already at migration 012) for `quran_translations`, `tafsir`, `hadith`, and a `content_sources` table holding attribution metadata. Quran text is immutable, so cache can be long-lived and keyed by `{translation_key, sura, aya}`.
- **CSP**: since all remote fetches go through the loopback NestJS server, the renderer's `connect-src` does not need to widen to islamhouse hosts at all. Add the three API hosts only to the server's outbound allowlist. This is cleaner and safer than letting the renderer call them directly, and it sidesteps the `'unsafe-eval'` concern for this feature.
- **i18n**: the content language should follow the app language where a matching translation exists, with a per-surface override (a user reading in French UI may want an English Saheeh meaning). Map Miqāt's `en/fr/ar` to QuranEnc/HadeethEnc language keys, and expand the app's own UI languages using the same `dict.ts` path the ROADMAP already describes.
- **Offline-first stays intact**: fetch on demand, cache permanently, show cached content with its stored attribution when offline. Nothing in the critical path (prayer times) changes.

### Phased roadmap

**Phase 0 — Reply and confirm (this week).** Send Abdullah the project summary and the specific content needs (Section 4). Confirm attribution expectations in writing. No code yet.

**Phase 1 — Quran reading layer (v1.1).** QuranEnc client plus cache. Ship: in-app Al-Kahf reader (retires the quran.com deep-link) and a "Surah of the day" card on the home layout. Visible attribution and the Settings sources panel land here. This is the single highest-value, lowest-risk step and it is already the top of the ROADMAP.

**Phase 2 — Meanings, tafsir, and hadith (v1.2).** Per-ayah translation and a tafsir drawer. A "Hadith of the day" card plus a small browsable HadeethEnc collection with explanation and references. Start expanding UI languages (Urdu first, since RTL is wired).

**Phase 3 — Library and audio (v1.3+).** IslamHouse books/articles/audio surfaced as an optional "Read and listen" section, feeding the ROADMAP's adhkar/Hisn al-Muslim goal with real sourced text. Clearly-licensed IslamHouse audio where it improves on the current informal athan sourcing.

**Next release — mobile (iOS + Android), planned.** Youssef plans iOS and Android apps in the next release. This is a major and well-timed move: the ROADMAP already names React Native + Expo so the mobile apps can share `client/src/lib/*` (prayer-calc, qibla, time, i18n), and the IslamHouse text layer is a natural fit for phones, where a Quran reader, a hadith-of-the-day, and adhkar get far more daily use than on desktop. Two things to plan for:
- **Reuse the IslamHouse integration across platforms.** The three content clients (QuranEnc, HadeethEnc, IslamHouse) live in one platform-agnostic package the desktop server wraps and the mobile app calls directly. This is now locked, with the full contract in Appendix 6, so the Quran reader is written once.
- **Attribution and offline caching carry over unchanged.** The same visible source lines, stored version metadata, and credits panel apply on mobile. SQLite is available on both React Native (for example `expo-sqlite`) and desktop, so the cache model ports cleanly.

This also strengthens the reply to Abdullah: a desktop-plus-mobile footprint makes Miqāt a more valuable place for IslamHouse content to live, and worth mentioning to him.

**Cross-cutting (signing).** macOS signing and notarization is now unblocked (Apple license in hand) and should ship with the next richer release. iOS signing is covered by the same Apple Developer account. Android signing is self-managed (a keystore, no yearly cert) plus a one-time 25 USD Play Console fee. Windows signing (OV/EV cert) stays the one still-open signing cost.

---

## 4. Reply plan — points for Youssef's message to Abdullah

This is the substance to send manually from Zoho. Plain, warm, concrete. Not a signed formal letter, just the material. No em dashes.

**Project name and one-line description.**
Miqāt (ميقات), a free, open-source, local-first app for prayer times, Qibla, the Hijri calendar, and Athan playback. Today on Windows, macOS, and Linux, with iOS and Android apps planned for the next release. MIT licensed. Site: miqaaat.com. Repo: github.com/bdevgroup/miqaat. Already available in English, French, and Arabic with full right-to-left support.

**Why the offer fits.**
The app currently owns the "time" side of worship completely (offline prayer calculation verified against Aladhan, Qibla, Hijri, Athan). It has deliberately held back from bundling Quran and hadith text, and today those are only outbound links to other sites. IslamHouse's content is exactly the missing piece, and it lets us keep our offline-first, no-account, ad-free principles because we can cache the text locally.

**Specific content and APIs we would use, and why.**
1. QuranEnc translations (meanings) and tafsir, via `quranenc.com/api/v1`. Why: to build an in-app Quran reader (starting with Surah Al-Kahf for Fridays and a "Surah of the day" card), showing the Arabic text with a meaning in the user's language, and a tafsir view. Your 56 languages let this follow the app's own language and grow well beyond our current three.
2. HadeethEnc explained and translated hadith, via `hadeethenc.com/api/v1`. Why: a "Hadith of the day" and a small, browsable collection with the explanation and references you provide, in the user's language.
3. IslamHouse books, articles, and audio, via `api3.islamhouse.com/v3`. Why: a modest reading-and-listening library and, later, a proper morning/evening adhkar surface sourced from authentic material rather than assembled by hand.
4. Audio recitations where available (ayah audio from QuranEnc, and IslamHouse audio), to enrich the existing Athan and radio features with clearly-licensed sources.

**How we will handle attribution.**
We will treat credit as a visible product feature, not fine print. Every Quran, tafsir, and hadith surface will carry a clear source line citing IslamHouse.com, QuranEnc.com, or HadeethEnc.com together with the author, translator, or publisher when available. We will preserve the original text unchanged, keep your version information (especially QuranEnc translation version numbers and metadata) with the cached content, and add a dedicated "Sources and credits" panel in the app and the repo. We would welcome your confirmation that this meets your attribution policy.

**What we would ask from you.**
- Confirmation that the attribution approach above is sufficient.
- Guidance on whether any IslamHouse gateway endpoints we would use need an `api_key`, and if so how to request one (QuranEnc and HadeethEnc appear key-free).
- Any rate-limit or caching guidance, since we cache aggressively offline and want to be a good citizen.
- Pointers to the Postman collections or canonical docs for the exact endpoint paths, so we map them correctly.

**Close.**
Thanks for reaching out and for making this work freely available. We would be glad to be listed among the IslamHouse partners, and we will share the integration as it ships so you can see your content in use.

---

## 5. What Youssef should decide

1. **Go or no-go on the partnership.** Recommendation: yes. The offer fills the single biggest product gap (no in-app Quran/hadith text) with free, well-structured, multilingual, credit-only content, and the codebase is already built to hold it (SQLite cache, RTL, offline-first, server-side fetch pattern). The only obligation is attribution, which is easy and good practice anyway.

2. **How much to commit in the reply.** Recommendation: commit to the direction and to attribution, but frame the phases as intentions, matching the ROADMAP's honest "solo project, no SLA" tone. Promise Phase 1 (the Al-Kahf reader and Surah-of-the-day), not a full library on a deadline.

3. **Whether to pivot the ROADMAP's Quran plan to QuranEnc.** The ROADMAP currently names Al-Quran Cloud API as the Quran candidate. Recommendation: switch to QuranEnc for translations and tafsir (richer multilingual meanings, explicit attribution model, and a direct partner relationship), while keeping options open for audio.

4. **Scope of the first release.** Recommendation: ship the Al-Kahf reader first. It retires an existing outbound link, it is self-contained, and it lands on a surface (Jumu'ah mode) that already exists and is loved.

5. **Signing (mostly unblocked).** The Apple license is already in hand, so macOS notarization and iOS signing are plumbing, not budget. Wire them into the next release and drop the `xattr -cr` step. Android signing is self-managed plus a one-time 25 USD Play Console fee. The only remaining signing cost to decide on is a Windows OV/EV cert.

6. **Mobile-first shape of the IslamHouse integration — locked.** Since iOS and Android land next release, the three content clients are built as one shared, platform-agnostic TypeScript package (`@miqaat/content`) rather than inside the desktop server, so the Quran reader and attribution are written once and reused. The concrete contract (injection seams, types, client surface, per-platform consumption) is fixed in Appendix 6. Phase 1 is built against it.

7. **Attribution wording sign-off.** Ask Abdullah to confirm the attribution design in Section 3 before building, so there is no rework later.

Nothing in this repo has been committed, pushed, or changed beyond adding this file locally. The reply above is written for you to send yourself from Zoho when you are ready.

---

## 6. Appendix — the shared content module (locked spec)

This is the decision referenced in Sections 3 and 5.6, now fixed so Phase 1 is built against it and nothing has to be rewritten when the mobile apps arrive. Decision status: **locked**. Build Phase 1 to this contract.

### The rule in one sentence

All IslamHouse network access (QuranEnc, HadeethEnc, IslamHouse v3) lives in one platform-agnostic TypeScript package, `@miqaat/content`, that knows nothing about NestJS, Electron, React Native, SQLite, or `fetch` implementations. Desktop wraps it behind the loopback server; mobile imports it directly. It is written once.

### Non-negotiable constraints (what "platform-agnostic" means here)

1. **Zero platform imports.** No `node:*`, no `better-sqlite3`, no `@nestjs/*`, no Electron, no React, no Expo. If a file in this package imports any of those, the boundary is broken.
2. **Dependencies are injected, not imported.** The package never reaches for a global `fetch` or a concrete database. It receives an `HttpClient` and a `ContentCache` through its constructor. Desktop passes a Node-backed cache (SQLite) and Node fetch; mobile passes an `expo-sqlite` cache and React Native fetch; tests pass in-memory fakes.
3. **Attribution travels with every result.** No method returns bare text. Every result is wrapped with the source metadata IslamHouse requires, so a caller physically cannot render content without having the attribution in hand.
4. **Cache is write-through and offline-first.** Read cache first, return immediately if present, fetch and store on miss, and on network failure fall back to any cached copy before throwing.

### Where it lives

A standalone package so a separate mobile repo can consume it without pulling in the desktop server:

```
@miqaat/content/              # publishable package (npm private, or git dependency)
  src/
    types.ts                  # shared result + attribution types
    ports.ts                  # HttpClient, ContentCache interfaces (the injection seams)
    quranenc.ts               # QuranEnc client
    hadeethenc.ts             # HadeethEnc client
    islamhouse.ts             # IslamHouse v3 client
    index.ts                  # createContentClients(deps) factory
  package.json                # deps: none at runtime. devDeps: typescript, vitest
```

In the desktop monorepo it can start life as a workspace (`packages/content`) and be extracted to its own repo when the mobile repo is created. Either way the import path stays `@miqaat/content`.

### The two injection seams (`ports.ts`)

```ts
// The only two things the package needs from the outside world.
export interface HttpClient {
  getJson<T>(url: string, opts?: { timeoutMs?: number }): Promise<T>;
}

export interface ContentCache {
  get<T>(key: string): Promise<CachedEntry<T> | null>;
  set<T>(key: string, value: T, meta: Attribution): Promise<void>;
}

export interface CachedEntry<T> {
  value: T;
  attribution: Attribution;
  fetchedAt: number; // epoch ms
}
```

Desktop implements `HttpClient` with the existing `axios` setup and `ContentCache` over `better-sqlite3`. Mobile implements the same two interfaces with RN `fetch` and `expo-sqlite`. Neither implementation lives in the package.

### Attribution and result types (`types.ts`)

```ts
/** Carries exactly what IslamHouse's policy requires: unaltered-source
 *  provenance, clear citation, and version info (esp. QuranEnc). */
export interface Attribution {
  platform: 'QuranEnc.com' | 'HadeethEnc.com' | 'IslamHouse.com';
  translationKey?: string;   // e.g. "english_saheeh"
  version?: string | number; // QuranEnc translation version — keep it
  translator?: string;
  author?: string;
  publisher?: string;
  language: string;          // the language the text was served in
  sourceUrl: string;         // canonical link back to the platform
}

/** Nothing in the app renders content without one of these. */
export interface Attributed<T> {
  data: T;
  attribution: Attribution;
}

export interface Ayah {
  sura: number;
  aya: number;
  arabic: string;
  translation: string;
}

export interface Hadith {
  id: number;
  text: string;
  translation: string;
  explanation: string;
  references: string[];
}
```

### Client surface (`index.ts`)

```ts
export function createContentClients(deps: {
  http: HttpClient;
  cache: ContentCache;
}): {
  quran: {
    listTranslations(): Promise<TranslationInfo[]>;
    aya(key: string, sura: number, aya: number): Promise<Attributed<Ayah>>;
    sura(key: string, sura: number): Promise<Attributed<Ayah[]>>;
    ayaAudioUrl(reciter: string, sura: number, aya: number): string;
  };
  hadith: {
    categories(lang: string): Promise<Category[]>;
    byId(id: number, lang: string): Promise<Attributed<Hadith>>;
  };
  library: {
    listItems(opts: { type: string; language: string }): Promise<LibraryItem[]>;
    item(id: string, language: string): Promise<Attributed<LibraryItem>>;
  };
};
```

The Al-Kahf reader (Phase 1) is then just: `clients.quran.sura(userTranslationKey, 18)`, rendered with the returned `attribution` shown as a source line. The same call works unchanged on iOS and Android.

### How each platform consumes it

- **Desktop (now).** A thin NestJS `content` module instantiates `createContentClients` once with the axios `HttpClient` and the SQLite `ContentCache`, and exposes `/api/content/*` routes to the renderer. The renderer's CSP never widens to IslamHouse hosts, because all outbound calls stay server-side. This matches the existing `prayer-times` + `aladhan-client` pattern.
- **Mobile (next release).** The RN app instantiates `createContentClients` directly with RN `fetch` and `expo-sqlite`. No server process, no HTTP hop. Same package, same types, same attribution.

### Why this is the right lock

- The Quran reader, tafsir drawer, hadith card, and attribution logic are written and tested exactly once.
- The desktop/mobile difference collapses to two small adapter classes (`HttpClient`, `ContentCache`), which is where the platforms genuinely differ and nowhere else.
- Attribution is enforced by the type system (`Attributed<T>`), not by developer discipline, so no surface can ship uncredited.
- It is pure and dependency-free, so it is trivially unit-testable with in-memory fakes and carries no supply-chain weight into either app.

### First build step (when Phase 1 starts)

Scaffold `@miqaat/content` with `ports.ts`, `types.ts`, and `quranenc.ts` only, plus a desktop `HttpClient`/`ContentCache` adapter and the `/api/content` route, and ship the Al-Kahf reader against it. HadeethEnc and IslamHouse clients slot into the same package in later phases without touching the seams.
