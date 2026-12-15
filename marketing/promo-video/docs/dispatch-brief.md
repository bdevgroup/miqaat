# Miqāt launch: scheduling brief for Dispatch (DRAFT, for approval)

Schedule only. Nothing publishes now, nothing publishes from this brief until it is
marked "approved by Youssef, <date>". Do not touch any other scheduled posts.

Status: **draft, not approved.** Three things are still blank and only Youssef can
fill them: the launch date and time, the exact social accounts, and whether the
voice-over has been recorded and mixed (the videos are silent until then).

---

## Still needed before this can be scheduled

1. **Launch date and time**, with timezone (for example Friday, posting the reel in
   the morning so it is up before Jumu'ah). Miqāt is already live on the App Store,
   so any date works; a Thursday or Friday fits the Jumu'ah theme.
2. **The accounts.** Which networks and which profiles or pages: Instagram, TikTok,
   Facebook, LinkedIn, X. Name each exactly. These are Youssef's / Develop Better's
   accounts, not a client's.
3. **The voice-over.** The videos in `out/` are silent masters. Once Youssef records
   the Arabic take and runs the mix (see `docs/audio-direction.md`), the final files
   are `out/launch-vo.mp4` (social) and an App Store cut with the same audio. Use the
   silent cut only if launching before the voice-over is ready.

---

## When
<Day DD Month YYYY>, <timezone> time:
- HH:MM carousel (feed post)
- HH:MM reel (video)

## Accounts
<Whose accounts, exactly, per network.> Never a client's account.
If an account cannot be scheduled, schedule the others and report which one failed.

## Files (absolute paths)

Reel, 1080x1920 MP4:
- Social (Instagram Reel, Facebook Reel, LinkedIn native video, TikTok):
  `/Users/macbook/Documents/projects/miqaat-campaign/out/launch-vo.mp4`
  (until the voice-over is mixed, the silent master is the live cut
  `/Users/macbook/Documents/projects/miqaat-campaign/out/launch-v2-social-silent.mp4`)
- Optional English-subtitled version for TikTok/Reels reach: burn
  `docs/subtitles-en.srt` onto the social cut if wanted.

Carousel, 8 slides, 1080x1350 PNG, in order:
- `/Users/macbook/Documents/projects/miqaat-campaign/out/carousel/slide-01.png`
  … `slide-08.png`
- LinkedIn document version:
  `/Users/macbook/Documents/projects/miqaat-campaign/out/carousel/carousel.pdf`

Do NOT post the App Store cut
(`/Users/macbook/Documents/projects/miqaat-campaign/out/launch-v2-appstore-silent.mp4`)
to social. That one is only for the App Store listing (it omits the App Store badge
and link on purpose).

## Captions
Exactly as in `/Users/macbook/Documents/projects/miqaat-campaign/docs/captions.md`.
Instagram and TikTok use "link in bio"; Facebook, LinkedIn and X can carry the App
Store link inline.

## Report
When done, report each scheduled post's id, account, type and time, plus anything
that failed.
