# Miqāt launch motion video + carousel

A short vertical promo for **Miqāt**, the prayer-times, Athan and Qibla iOS app,
now live on the App Store. Built for Instagram Reels, TikTok / Shorts, LinkedIn
video and the App Store app preview, plus a matching poster carousel.

Brand: gold `#dfae56` on near-black `#0e0c0a`, cream `#f4efe4`, elegant serif.
Pulled from the live site with the `motion-video` skill (`mv brand`), see
`brand.json`.

> This folder (in the app repo) holds the **versioned text and the pipeline**: the
> voice-over script (Arabic + English), the audio direction, the captions, the
> dispatch brief, and the build scripts — the animated screen replicas
> (`scripts/{home,qibla,verse,radio,surah}-anim.html`), the renderer
> (`scripts/render-anim.mjs`), the reel compositor (`scripts/make-live-reel.sh`), the
> VO mix (`scripts/mix-reel.sh`), the cards (`scripts/card.html`) and the App Store QR
> (`scripts/make-qr.py`). The **rendered media** (the MP4s, the carousel PNGs and the
> PDF) lives in the working folder `~/Documents/projects/miqaat-campaign/` and is not
> committed. The build commands below are written for that folder; the scripts here
> are the same ones. Re-run them there to regenerate.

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

## The reel, scene by scene (29.3s)

Every feature screen is a **motion-graphic replica** of the app: a faithful HTML/CSS
rebuild that animates itself in, framed inside an iPhone over an AI sky or the masjid
photo. The Simulator recording is no longer used (it fell back to a flat map for
Qibla, which a real phone shows as a live compass).

1. Open card: مِيقات wordmark on a dawn ground
2. Home: the screen assembles (countdown ticks in, prayer cards stagger up, the compass settles) over the horizon dawn sky ("Pray on time.")
3. Qibla: the real device compass, dial rotating, degrees counting to 151.6°, snapping to "Aligned," over the masjid photo ("Face the Kaaba.")
4. Verse: the Surah Al-Kahf card, Arabic revealing word by word, over a morning sky ("Surah Al-Kahf, ready.")
5. Radio: the live-radio list, a reciter going live with an equalizer, over a night sky ("Recitation, all day.")
6. Surah: the Surah Ar-Rahman card over a dusk sky ("A surah of the day.")
7. End card: name, tagline, link

### How the replicas are built (reproducible)

Each screen is a standalone `scripts/<screen>-anim.html` (home, qibla, verse, radio,
surah) with a deterministic `render(t)` driver, so capture is frame-exact.
`scripts/render-anim.mjs` renders each to a PNG sequence in `footage/anim-<screen>/`
(puppeteer, `deviceScaleFactor:2`). `scripts/make-live-reel.sh` composites each sequence
into the iPhone frame over a darkened background, adds the caption, and crossfades the
scenes. The script still supports "live" scenes (framed real recordings) and "card"
scenes, so the routes can be mixed; this reel is all replicas plus the two cards. To
re-tune a screen, edit its HTML and re-run the renderer. The approach is documented in
the `motion-video` skill (`references/app-replica.md`) for reuse on other apps.

The AI skies and the masjid photo come from the landing-site repo
(`miqaat-landing/public/bg/*` and `public/masjid.webp`), copied into `assets/bg/`.

## Note for the App Store listing

The App Store cut is a stylised promo (animated replicas inside an iPhone frame with
title cards), and the end card carries no store badge or price. Apple generally
prefers app previews to be plain on-device screen recordings, so this cut may be
better suited to social than to the App Store preview slot. For the listing's preview,
the safest path is a real on-device screen recording. The replica reel is the
polished social and website piece.

## How it was built (reproducible)

Node uses the `motion-video` skill's own `node_modules` (symlinked here for
puppeteer).

```bash
# App Store QR for the social end card -> footage/qr-appstore.png
python3 scripts/make-qr.py

# cards (the social end card inlines the QR + the App Store badge) -> footage/
node scripts/render-cards.mjs
node scripts/render-overlays.mjs

# the animated screen replicas -> footage/anim-<screen>/
node scripts/render-anim.mjs home qibla verse radio surah

# the reel, both variants -> out/launch-v2-<variant>-silent.mp4
bash scripts/make-live-reel.sh social
bash scripts/make-live-reel.sh appstore

# lay the recorded VO over the ambiance -> out/launch-v2-<variant>-vo.mp4
bash scripts/mix-reel.sh out/launch-v2-social-silent.mp4 out/launch-v2-social-vo.mp4
bash scripts/mix-reel.sh out/launch-v2-appstore-silent.mp4 out/launch-v2-appstore-vo.mp4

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
