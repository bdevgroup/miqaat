#!/usr/bin/env bash
# Populate the native iOS app's bundled athan audio.
#
# The MP3s are the same openly-licensed recordings the desktop uses. They are
# gitignored (see .gitignore) rather than committed, so run this once after a
# fresh clone (and before building for a device) to put them in the bundle:
#
#   npm run fetch:audio            # downloads into client/public/audio/
#   ios/scripts/copy-audio.sh      # copies them into the iOS bundle
#
# Licenses are tracked at ios/Miqaat/Resources/Audio/LICENSES.md.
set -euo pipefail

here="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"   # ios/
repo="$(cd "$here/.." && pwd)"
src="$repo/client/public/audio"
dst="$here/Miqaat/Resources/Audio"

if [ ! -d "$src" ] || ! ls "$src"/*.mp3 >/dev/null 2>&1; then
  echo "No MP3s in $src. Run 'npm run fetch:audio' from the repo root first." >&2
  exit 1
fi

mkdir -p "$dst"
cp "$src"/*.mp3 "$dst"/
cp "$src/LICENSES.md" "$dst/LICENSES.md"
echo "Copied $(ls "$dst"/*.mp3 | wc -l | tr -d ' ') athan MP3s into $dst"

# Short athan clips for the closed-app prayer notifications. iOS notification
# sounds must be <=30s and a CAF/AIFF/WAV in the bundle, so trim each athan to
# 28s and convert to an IMA4 CAF (with a 2s fade-out). Needs ffmpeg; without it
# the app still schedules notifications, just with the default sound.
if command -v ffmpeg >/dev/null 2>&1; then
  made=0
  for mp3 in "$dst"/athan-*.mp3; do
    [ -e "$mp3" ] || continue
    stem="$(basename "$mp3" .mp3)"
    ffmpeg -y -t 28 -i "$mp3" -ac 1 -ar 22050 \
      -af "afade=t=out:st=26:d=2" -c:a adpcm_ima_qt \
      "$dst/$stem-notif.caf" >/dev/null 2>&1 && made=$((made + 1))
  done
  echo "Generated $made short athan notification clips (.caf) in $dst"
else
  echo "ffmpeg not found — skipping notification clips; prayer alerts will use the default sound." >&2
fi
