# Miqāt launch reel — voice-over script

One continuous take. Modern Standard Arabic (MSA). A calm, warm, unhurried male
voice, read at about two words a second with a short pause (1 to 2 seconds)
between lines. No music under the voice (see `audio-direction.md`).

The link and the App Store are shown on screen, never spoken.

Youssef: please read the Arabic aloud once before recording and adjust anything
that does not sit naturally in your own tongue. The transliteration is only a
guide for timing, not a pronunciation you need to follow.

---

## Reel: `launch` (vertical, 29.5s)

The reel is built from **live screen recordings of the real app** (captured in the
iOS Simulator, location set to Istanbul), framed inside an iPhone and floated over
the AI dawn skies and the masjid photo. The motion you see inside the phone is the
app actually running: the countdown ticking, the Qibla map, the radio going live.

| # | Scene (inside the iPhone) | Hold | Words |
|---|---|---|---|
| 1 | Open card: مِيقات wordmark on a dawn ground | ~3.5s | ~7 |
| 2+3 | Home — motion-graphic intro assembles, then the live countdown ("Pray on time.") | ~6.7s | ~8 |
| 4 | Qibla — the live map, great-circle line to Makkah ("Face the Kaaba.") | ~4.5s | ~8 |
| 5 | Verse — Surah Al-Kahf of the day ("Surah Al-Kahf, ready.") | ~4.8s | ~9 |
| 6 | Radio — a reciter playing live ("Recitation, all day.") | ~4.3s | ~8 |
| 7 | Surah — Surah Ar-Rahman of the day ("A surah of the day.") | ~4.3s | silent |
| 8 | End card — name, tagline, link | ~4.2s | ~7 |

The Home beat (scenes 2 and 3) is one line, carried across the motion-graphic intro
and the live screen. Scene 7 carries no voice line on purpose: the app's own content
does the talking, and the breath keeps the piece reverent, not rushed. The six lines
below map to the Home beat, Qibla, Verse, Radio and the end card.

### The lines, in order

**Line 1 — open**
- Arabic: ميقاتُك إلى الصلاة، في تطبيقٍ واحد.
- Transliteration: *mīqātuka ilā aṣ-ṣalāh, fī taṭbīqin wāḥid.*
- English: Your appointed time for prayer, in one app.

**Line 2 — home / times (over "Pray on time.")**
- Arabic: مواقيتُ دقيقةٌ أينما كنت، والأذانُ يُرفَع في وقته.
- Transliteration: *mawāqītu daqīqatun aynamā kunt, wal-adhānu yurfaʿu fī waqtih.*
- English: Accurate times wherever you are, and the Athan called at its time.

**Line 3 — Qibla (over "Face the Kaaba.")**
- Arabic: ووجِّهْ قِبلتَك نحوَ الكعبة، عبر كاميرتك.
- Transliteration: *wa wajjih qiblataka nahwa al-Kaʿbah, ʿabra kāmīratik.*
- English: And face the Qibla toward the Kaaba, through your camera.

**Line 4 — Jumu'ah (over the Friday card)**
- Arabic: ويومَ الجمعة، سورةُ الكهف وأذكارُها في متناوَلِ يدك.
- Transliteration: *wa yawma al-jumuʿah, sūratu al-Kahf wa adhkāruhā fī mutanāwali yadik.*
- English: And on Friday, Surah Al-Kahf and its adhkar within reach.

**Line 5 — Radio (over "Recitation, all day.")**
- Arabic: تلاوةٌ تصحبُك طوالَ اليوم، بأصواتٍ تعرفها.
- Transliteration: *tilāwatun taṣḥabuka ṭiwāla al-yawm, bi-aṣwātin taʿrifuhā.*
- English: Recitation with you all day, in voices you know.

**Line 6 — close (over the end card)**
- Arabic: ميقات. صَلِّ كلَّ صلاةٍ في وقتها.
- Transliteration: *Mīqāt. Ṣalli kulla ṣalātin fī waqtihā.*
- English: Miqāt. Pray every prayer on time.

Total spoken time is about 23 seconds inside a 30-second video, so the read can
stay slow and even. If a line feels long on the day, lines 2 and 5 are the two
you can shorten first.

---

## On-screen copy (the captions and cards I set)

Each live scene has a short serif caption below the phone, in the house gold-on-black:

- **Open card:** مِيقات · Miqāt · "Prayer times, Athan and Qibla"
- **Home:** Prayer times / "Pray on time."
- **Qibla:** Qibla / "Face the Kaaba."
- **Verse:** Friday / "Surah Al-Kahf, ready."
- **Radio:** Live radio / "Recitation, all day."
- **Surah:** Each day / "A surah of the day."
- **End card (social):** "مِيقات · Miqāt" / "Prayer times, Athan and Qibla" / "Now on
  the App Store" / apps.apple.com/app/id6843912169 / miqaaat.com
- **End card (App Store cut):** same, with the App Store line and the apps.apple.com
  link removed (Apple rejects previews that show the App Store badge, the word
  "Download", or a price). Website only.

No em dashes anywhere, on screen or spoken.

---

## Optional English subtitles

For reach outside Arabic speakers, burn the English gloss as small captions low in
the frame (above the bottom 20% Reels safe zone). The file
`docs/subtitles-en.srt` is ready if you want them; leave them off for the App Store
cut, which should stay clean.

---

## Recording brief

- One continuous take, the six lines above in order, top to bottom.
- MSA, calm and warm, an unhurried pace (about two words a second).
- A natural 1 to 2 second pause between lines. Do not rush the gaps; the edit cuts
  on them.
- Record in a quiet, soft room (a little soft furnishing, no hard echo). Phone or a
  USB mic is fine if the room is quiet.
- Mouth about a hand's width from the mic, slightly off-axis to avoid plosives.
- Keep a steady level; do not whisper the ends of lines.
- Record two or three full takes so there is a choice.
- Export as MP4 or WAV, mono or stereo, named `launch-vo.mp4` (or `.wav`), and drop
  it in `audio/`.
- Then run the mix (see `audio-direction.md`); the tool finds the pauses and places
  each line on its scene automatically.

If you would rather I lay a neutral scratch read first so you can see the timing
before you record, say the word and I will add a placeholder track.
