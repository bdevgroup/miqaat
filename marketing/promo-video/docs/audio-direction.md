# Miqāt launch reel — audio direction

This is an adhan and prayer app, so the audio is held to the same respect as the
app itself. Two rules decided with Youssef:

1. **No background music.** Instruments are not acceptable as a bed for this app.
2. **No silence either.** A reverent piece still needs air and texture.

So the bed is not music. It is a calm **natural dawn ambiance**, with gentle,
non-instrumental sound design on the cuts, and an optional distant real adhan used
once as a signature, not as a music bed. The Arabic voice-over is the spine.

Qur'an recitation is never laid under marketing visuals as a background track.

---

## The layers

**1. Voice-over (the spine).** The six Arabic lines from `voice-over.md`, recorded
by Youssef. This sits on top and is always the clearest thing.

**2. Dawn ambiance (the bed), the whole 30 seconds.** Soft wind, a few distant
birds at first light, the quiet of a room before fajr. Low and even, well under the
voice. This replaces music. Source it, do not generate it as music:
- Free, cleared sources: Freesound.org (filter to CC0), the BBC Sound Effects
  library (free for personal and some commercial use, check the term), or a phone
  recording of a real quiet dawn if you have one.
- Search terms: "calm dawn ambience", "gentle morning wind birds", "quiet room
  tone", "pre-dawn ambience". Pick one that is even and has no music, no traffic, no
  voices, no roosters crowing over everything.
- Want it at least 35 seconds so it covers the video with room to fade. Save it as
  `audio/ambiance-dawn.wav` (or .mp3).
- Do NOT use the Google Vids music generator for this bed. That makes instrumental
  music, which is exactly what we are avoiding. The generator is skipped for this
  app.

**3. Transition sound design (non-instrumental), on the three card cuts.** A soft
air swell or a breath-like whoosh made from wind or a vocal "hah", not a synth or a
cymbal. One gentle swell on each card transition (open to home, into Jumu'ah, into
the end card). Keep them barely there. Freesound search: "soft wind whoosh", "airy
transition no music", "breath swell".

**4. Optional adhan signature (once, at the very end).** A short, distant, real
adhan motif can play under the end card as a signature, four to six seconds, low and
far, like hearing it from another street. Use a real muezzin recording you have the
right to use, kept quiet and brief. This is a signature, not a bed, and it is
optional. If in any doubt, leave it off; the dawn ambiance alone closes the piece
well.

---

## How to mix it (reuses the skill, with ambiance in place of music)

The skill's `mix` command ducks the bed under the voice, fades it, and normalises to
-16 LUFS. We feed it the dawn ambiance where it expects "music". The ducking,
fades and loudness are exactly what we want; nothing about the command assumes the
bed is musical.

From `~/Documents/projects/miqaat-campaign`, once `audio/launch-vo.mp4` exists.
The live reel is bespoke, so first give the skill the picture it expects to mux onto:

```bash
cp out/launch-v2-social-silent.mp4 out/launch.mp4
node ~/.claude/skills/motion-video/scripts/mv.mjs mix \
  --v launch \
  --vo audio/launch-vo.mp4 \
  --music audio/ambiance-dawn.wav \
  --music-start 0
```

For the App Store version, repeat with `out/launch-v2-appstore-silent.mp4`.

It will transcribe the take locally (nothing leaves the Mac), find the pause after
each of the six lines, place each line on its scene, duck the ambiance under the
voice, and write `out/launch-vo.mp4` plus the stems. Read the printed table: every
line should say it fits. If a line runs into the next scene it exits with code 3,
and the fix is a brisker read of that line or a slightly longer scene.

If you add the optional adhan signature, lay it by hand on the last four seconds in
your editor after the mix, kept low, rather than through the command.

To preview the placement without the full mix:

```bash
node ~/.claude/skills/motion-video/scripts/mv.mjs split --vo audio/launch-vo.mp4 --v launch
```

---

## Levels, as a target

- Voice: the clear top layer, peaks around -3 dBFS, even throughout.
- Ambiance under the voice: roughly 18 to 22 dB below the voice (the duck handles
  this).
- Ambiance in the gaps between lines: it can come up a little, but never loud.
- Whole mix normalised to -16 LUFS integrated (the command does this).
- Optional adhan signature: quiet and distant, never competing with anything.

## What not to do

- No instrumental music bed, anywhere, at any volume.
- No Qur'an recitation under the visuals as a background track.
- No nasheed with instruments. A pure vocal nasheed is still a creative choice that
  should be Youssef's call, not a default; the dawn ambiance is the safe, agreed bed.
- No sudden loud stingers. Everything stays soft and reverent.
