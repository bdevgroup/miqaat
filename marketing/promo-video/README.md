# Miqāt launch motion video + carousel

A short vertical promo for **Miqāt**, the prayer-times, Athan and Qibla iOS app,
now live on the App Store. Built for Instagram Reels, TikTok / Shorts, LinkedIn
video and the App Store app preview, plus a matching poster carousel.

Brand: gold `#dfae56` on near-black `#0e0c0a`, cream `#f4efe4`, elegant serif.
Pulled from the live site with the `motion-video` skill (`mv brand`), see
`brand.json`.

> This folder (in the app repo) holds the **versioned text and the pipeline**:
> the voice-over script, the audio direction, the captions, the dispatch brief and
> the build scripts (including `scripts/make-live-reel.sh`, the motion-graphic Home
> replica `scripts/home-anim.html`, and the frame/caption overlays). The **rendered
> media** (the MP4s, the carousel PNGs and the PDF) and the **live screen recording**
> (`footage/live/session.mp4`, ~110 MB) live in the working folder
> `~/Documents/projects/miqaat-campaign/` and are not committed to the app repo. The
> build commands below are written for that folder; the scripts here are the same
> ones. Re-run them there to regenerate.

## The audio decision (important)

This is an adhan and prayer app, so there is **no background music** (instruments
are not acceptable as a bed here) and **no silence** either. The bed is a calm
natural **dawn ambiance**, with soft non-instrumental sound design on the cuts and
an optional distant real-adhan signature. The spine is an **Arabic voice-over**.
Full direction and the exact mix command are in `docs/audio-direction.md`. The
script is in `docs/voice-over.md` (Arabic plus an English gloss).

The rendered videos in `out/` are **silent masters**. They are finished picture.
The audio is added once Youssef records the Arabic take; nothing here synthesises an
Arabic voice.

## Deliverables (in `out/`)

**Primary: the live reel** (real app footage, framed in an iPhone over the dawn
skies and the masjid photo):

| File | What | Use |
|---|---|---|
| `out/launch-v2-social-silent.mp4` | 1080x1920, 29.5s, silent | the social reel |
| `out/launch-v2-appstore-silent.mp4` | 1080x1920, 29.5s, silent | App Store preview (clean end card, no store badge or link) |
| `out/carousel/slide-01..08.png` | 8x 1080x1350 | the poster carousel |
| `out/carousel/carousel.pdf` | 8-page PDF | LinkedIn document carousel |

**Alternate: a static cut** (the App Store marketing screenshots floated whole, no
simulator needed) is in `out/launch-social-silent.mp4` and
`out/launch-appstore-silent.mp4`. A fallback; the live cut above is the one to post.

Two reel variants on purpose:
- **social** ends on a card that says "Now on the App Store" with the link.
- **appstore** drops the App Store badge and link, because Apple rejects previews
  that show the App Store badge, the word "Download", or a price.

## The live reel, scene by scene (29.3s)

1. Open card: مِيقات wordmark on a dawn ground
2. Home, **motion-graphic intro**: a pixel-faithful replica of the Home screen
   assembles itself (the countdown ticks in, the prayer cards stagger up, the compass
   needle swings to the Qibla), settles at 00:58:56, and match-cuts into the live app
3. Home, the real app running the same screen ("Pray on time.") over the horizon dawn sky
4. Qibla, the live map with the great-circle line to Makkah ("Face the Kaaba.") over the masjid photo
5. Verse, Surah Al-Kahf of the day ("Surah Al-Kahf, ready.") over a morning sky
6. Radio, a reciter playing live ("Recitation, all day.") over a night sky
7. Surah, Surah Ar-Rahman of the day ("A surah of the day.") over a dusk sky
8. End card: name, tagline, link

What moves inside the phone is the real app running: the countdown ticks, the Qibla
map holds its line to Makkah, the radio shows "LIVE". The iPhone frame, the dawn
backgrounds and the serif captions are composited around it.

### The motion-graphic intro (scene 2)

`scripts/home-anim.html` is a faithful HTML/CSS rebuild of the Home screen. Its final
settled frame is matched to the live footage (same layout, same 00:58:56), so the
crossfade reads as the interface coming alive. `scripts/render-home-anim.mjs` renders
its entrance animation to a deterministic 90-frame PNG sequence (puppeteer, a
`render(t)` driver), and `make-live-reel.sh` composites that into the iPhone frame
exactly like the live scenes. To re-tune the animation, edit `home-anim.html` and
re-run the renderer.

## How the live footage was made (reproducible)

1. Built the iOS app for the Simulator (`xcodegen` + the Simulator build), launched
   it, set the location to Istanbul so the times and Qibla are real.
2. Recorded one ~2 minute session with `xcrun simctl io <udid> recordVideo` while
   driving the app (home countdown, Verse, Surah, Radio play, Qibla map). Saved to
   `footage/live/session.mp4` (1320x2868).
3. `scripts/make-live-reel.sh` cuts the feature moments out of that recording, scales
   each into the transparent iPhone frame (`footage/iphone-frame.png`), lays it over
   a darkened AI sky or the masjid photo, adds the caption, and crossfades the
   scenes. Per-scene in-points are in the script.

The AI skies and the masjid photo come from the landing-site repo
(`miqaat-landing/public/bg/*` and `public/masjid.webp`), copied into `assets/bg/`.

## Note for the App Store listing

This App Store cut uses the Simulator recording, which Apple accepts as device
footage, and the end card carries no store badge or price. If a reviewer flags the
captions or the title cards, the fallback is to upload a trimmed clip of the raw
`session.mp4` on its own. For every social channel, the live cut has no such
restriction.

## How it was built (reproducible)

Node uses the `motion-video` skill's own `node_modules` (symlinked here for
puppeteer).

```bash
# cards, iphone frame + captions -> footage/
node scripts/render-cards.mjs
node scripts/render-overlays.mjs

# the motion-graphic Home intro -> footage/home-anim/ (90-frame sequence)
node scripts/render-home-anim.mjs

# the live reel, both variants -> out/launch-v2-<variant>-silent.mp4
bash scripts/make-live-reel.sh social
bash scripts/make-live-reel.sh appstore

# the static fallback reel -> out/launch-<variant>-silent.mp4
bash scripts/make-reel.sh social
bash scripts/make-reel.sh appstore

# the carousel -> out/carousel/slide-*.png and carousel.pdf
node scripts/render-carousel.mjs
node scripts/make-pdf.mjs
```

## Adding the voice-over (Youssef)

1. Record the six Arabic lines in `docs/voice-over.md` as one take, export to
   `audio/launch-vo.mp4`.
2. Source a dawn ambiance bed to `audio/ambiance-dawn.wav` (see
   `docs/audio-direction.md`).
3. Mix the voice over the ducked ambiance onto the live reel. The simplest is a
   direct mux once the voice is placed; the mechanics (ducking, -16 LUFS, line
   placement) are in `docs/audio-direction.md`.

## Scheduling

Nothing is scheduled or posted here. `docs/dispatch-brief.md` is the draft brief for
the Dispatch scheduler session, and it needs the launch date and the accounts before
anyone schedules. Captions are in `docs/captions.md`.
