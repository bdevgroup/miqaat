#!/bin/bash
# Build the Miqāt launch reel (1080x1920, 30fps) from app screenshots + cards.
# Pan-and-reveal Ken Burns on the real app footage, gentle push on the cards,
# crossfaded. Variant: social (App Store badge end card) or appstore (clean).
set -euo pipefail

PROJ="$(cd "$(dirname "$0")/.." && pwd)"
SHOTS="/Users/macbook/Documents/projects/miqaat/ios/screenshots/6.9"
FOOT="$PROJ/footage"
SEG="$PROJ/build/seg"
OUT="$PROJ/out"
mkdir -p "$SEG" "$OUT"

VARIANT="${1:-social}"            # social | appstore
FPS=30
XF=0.5                            # crossfade seconds

# segment list: name|source-image|kind(shot|card)|duration
if [ "$VARIANT" = "appstore" ]; then END_CARD="card-end.png"; else END_CARD="card-end-store.png"; fi

SEGMENTS=(
  "01open|$FOOT/card-open.png|card|4.0"
  "02home|$SHOTS/01-home.png|shot|4.6"
  "03widget|$SHOTS/03-widget.png|shot|3.8"
  "04qibla|$SHOTS/02-qibla.png|shot|4.6"
  "05jumuah|$FOOT/card-jumuah.png|card|4.4"
  "06radio|$SHOTS/06-radio.png|shot|4.4"
  "07hadith|$SHOTS/05-hadith.png|shot|4.0"
  "08end|$FOOT/$END_CARD|card|4.2"
)

echo "Building segments ($VARIANT)..."
FILES=()
DURS=()
for s in "${SEGMENTS[@]}"; do
  IFS='|' read -r name src kind dur <<< "$s"
  outf="$SEG/${name}.mp4"
  frames=$(printf '%.0f' "$(echo "$dur * $FPS" | bc -l)")
  if [ "$kind" = "shot" ]; then
    # Whole App Store card floats on the ink ground; gentle centred settle 1.06 -> 1.00
    # (nothing is ever cropped off, so the headline stays readable throughout).
    ffmpeg -y -loglevel error -loop 1 -i "$src" \
      -vf "scale=1080:1920:force_original_aspect_ratio=decrease:flags=lanczos,pad=1080:1920:(ow-iw)/2:(oh-ih)/2:color=0x0e0c0a,zoompan=z='if(eq(on,0),1.06,max(1.0,zoom-0.0009))':d=1:x='(iw-iw/zoom)/2':y='(ih-ih/zoom)/2':s=1080x1920:fps=$FPS,format=yuv420p" \
      -frames:v "$frames" -r "$FPS" \
      -c:v libx264 -preset medium -crf 18 "$outf"
  else
    # Card: same gentle centred settle; text is centred with margin, never cropped.
    ffmpeg -y -loglevel error -loop 1 -i "$src" \
      -vf "scale=1080:1920,zoompan=z='if(eq(on,0),1.05,max(1.0,zoom-0.0008))':d=1:x='(iw-iw/zoom)/2':y='(ih-ih/zoom)/2':s=1080x1920:fps=$FPS,format=yuv420p" \
      -frames:v "$frames" -r "$FPS" \
      -c:v libx264 -preset medium -crf 18 "$outf"
  fi
  FILES+=("$outf")
  DURS+=("$dur")
  echo "  $name ${dur}s"
done

# Chain crossfades
echo "Crossfading..."
inputs=()
for f in "${FILES[@]}"; do inputs+=(-i "$f"); done

# Build xfade filter chain
filter=""
prev="0:v"
offset=0
acc=0
n=${#FILES[@]}
for ((i=1;i<n;i++)); do
  # offset = (sum of durations of segments 0..i-1) - i*XF
  acc=$(echo "$acc + ${DURS[$((i-1))]}" | bc -l)
  offset=$(echo "$acc - $i*$XF" | bc -l)
  out="x$i"
  filter+="[$prev][$i:v]xfade=transition=fade:duration=$XF:offset=$offset[$out];"
  prev="$out"
done
# strip trailing ';' and final label
filter="${filter%;}"

MASTER="$OUT/launch-${VARIANT}-silent.mp4"
ffmpeg -y -loglevel error "${inputs[@]}" \
  -filter_complex "$filter" -map "[$prev]" \
  -c:v libx264 -preset medium -crf 18 -pix_fmt yuv420p -movflags +faststart "$MASTER"

dur=$(ffprobe -v error -show_entries format=duration -of csv=p=0 "$MASTER")
echo "Wrote $MASTER  (${dur}s)"
