# Miqāt launch motion video + carousel

A short vertical promo for **Miqāt**, the prayer-times, Athan and Qibla iOS app,
now live on the App Store. Built for Instagram Reels, TikTok / Shorts, LinkedIn
video and the App Store app preview, plus a matching poster carousel.

Brand: gold `#dfae56` on near-black `#0e0c0a`, cream `#f4efe4`, elegant serif.
Pulled from the live site with the `motion-video` skill (`mv brand`), see
`brand.json`.

> This folder (in the app repo) holds the **versioned text and the pipeline**:
> the voice-over script, the audio direction, the captions, the dispatch brief and
> the build scripts. The **rendered media** (the MP4s, the carousel PNGs and the
> PDF) lives in the working folder `~/Documents/projects/miqaat-campaign/` and is
> not committed to the app repo. The build commands below are written for that
> folder; the scripts here are the same ones. Re-run them there to regenerate.

## The audio decision (important)

This is an adhan and prayer app, so there is **no background music** (instruments
are not acceptable as a bed here) and **no silence** either. The bed is a calm
natural **dawn ambiance**, with soft non-instrumental sound design on the cuts and
an optional distant real-adhan signature. The spine is an **Arabic voice-over**.
Full direction and the exact mix command are in `docs/audio-direction.md`. The
script is in `docs/voice-over.md` (Arabic plus an English gloss).

The rendered videos in `out/` are **silent masters**. They are finished picture.
The audio is added once Youssef records the Arabic take, by running one mix command
that lays the voice over the dawn ambiance and ducks it. Nothing here synthesises an
Arabic voice.

## Deliverables (in `out/`)

| File | What | Use |
|---|---|---|
| `out/launch-social-silent.mp4` | 1080x1920, 30.5s, silent | the social reel (picture) |
| `out/launch-appstore-silent.mp4` | 1080x1920, 29.5s, silent | App Store app preview (clean end card, no store badge or link) |
| `out/carousel/slide-01..08.png` | 8x 1080x1350 | the poster carousel |
| `out/carousel/carousel.pdf` | 8-page PDF | LinkedIn document carousel |
| `footage/card-*.png` | the open / Jumu'ah / end cards | reused by the reel |

Two reel variants on purpose:
- **social** ends on a card that says "Now on the App Store" with the link.
- **appstore** drops the App Store badge and link, because Apple rejects previews
  that show the App Store badge, the word "Download" or a price.

## The reel, scene by scene (both ~30s)

1. Open card: مِيقات wordmark on a dawn ground
2. Home, "Pray on time." (accurate times + live countdown)
3. Widget, "Always a glance away."
4. Qibla, "Face the Kaaba." (AR Qibla through the camera)
5. Jumu'ah card: Surah Al-Kahf and the Friday adhkar
6. Radio, "Recitation, all day."
7. Hadith, "A hadith each day." (verse, surah, hadith)
8. End card: name, tagline, link

The app's six App Store screenshots (gold-on-black, with their own elegant
headlines) float whole on the near-black ground with a gentle settle, so nothing is
cropped and every headline stays readable. The three cards are rendered to match.

## Honest note on the App Store preview

Apple's app previews are meant to be **on-device screen recordings** of the app in
use. The `appstore` cut here is built from the App Store marketing screenshots and
title cards, which is perfect for social but may not pass App Store review as the
listing's preview video. For the actual App Store listing, the safer path is a real
screen recording of the app (Qibla moving, the countdown ticking, the radio
playing). If Youssef records those, the same pipeline will cut them in. For every
social channel, the `social` cut is the primary deliverable and has no such
restriction.

## How it was built (reproducible)

The build scripts are `scripts/` here in the repo, and `build/` in the working
folder. Node uses the `motion-video` skill's own `node_modules` (symlinked in the
working folder for puppeteer).

```bash
# 1. brand (already done -> brand.json)
node ~/.claude/skills/motion-video/scripts/mv.mjs brand --url https://www.miqaaat.com

# 2. the three cards (open / jumuah / end / end-store) -> footage/card-*.png
node build/render-cards.mjs

# 3. the reel, both variants -> out/launch-<variant>-silent.mp4
bash build/make-reel.sh social
bash build/make-reel.sh appstore

# 4. the carousel -> out/carousel/slide-*.png and carousel.pdf
node build/render-carousel.mjs
node build/make-pdf.mjs
```

Sources: the app's 6.9" App Store screenshots in
`/Users/macbook/Documents/projects/miqaat/ios/screenshots/6.9/`.

## Adding the voice-over (Youssef)

1. Record the six Arabic lines in `docs/voice-over.md` as one take, export to
   `audio/launch-vo.mp4`.
2. Source a dawn ambiance bed to `audio/ambiance-dawn.wav` (see
   `docs/audio-direction.md`).
3. Mix:
   ```bash
   node ~/.claude/skills/motion-video/scripts/mv.mjs mix \
     --v launch --vo audio/launch-vo.mp4 --music audio/ambiance-dawn.wav --music-start 0
   ```
   This ducks the ambiance under the voice, normalises to -16 LUFS, and writes the
   final `out/launch-vo.mp4`. Re-run the picture note above if you change scene
   lengths.

## Scheduling

Nothing is scheduled or posted here. `docs/dispatch-brief.md` is the draft brief for
the Dispatch scheduler session, and it needs the launch date and the accounts before
anyone schedules. Captions are in `docs/captions.md`.
