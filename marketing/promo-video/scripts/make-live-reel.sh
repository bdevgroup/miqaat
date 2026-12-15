#!/bin/bash
# Miqāt launch reel v2: live app footage framed in an iPhone over AI dawn skies
# and the masjid photo, with motion. 1080x1920, 30fps. Variant: social | appstore.
set -euo pipefail
PROJ="$(cd "$(dirname "$0")/.." && pwd)"
SESS="$PROJ/footage/live/session.mp4"
FR="$PROJ/footage/iphone-frame.png"
BG="$PROJ/assets/bg"
CARD="$PROJ/footage"
SEG="$PROJ/build/seg2"; OUT="$PROJ/out"
mkdir -p "$SEG" "$OUT"
VARIANT="${1:-social}"; FPS=30; XF=0.5
if [ "$VARIANT" = "appstore" ]; then ENDCARD="$CARD/card-end.png"; else ENDCARD="$CARD/card-end-store.png"; fi

# name | type | arg1 | arg2(ss) | arg3(cap) | dur
#   card:  arg1=card png
#   live:  arg1=bg png, arg2=session in-point, arg3=caption png
SCENES=(
  "01open|card|$CARD/card-open.png|0|-|3.5"
  "02home|anim|$BG/horizon.png|$PROJ/footage/anim-home|$CARD/cap-home.png|5.6"
  "03qibla|anim|$BG/masjid.png|$PROJ/footage/anim-qibla|$CARD/cap-qibla.png|5.0"
  "04verse|anim|$BG/morning.png|$PROJ/footage/anim-verse|$CARD/cap-verse.png|5.2"
  "05radio|anim|$BG/deepnight.png|$PROJ/footage/anim-radio|$CARD/cap-radio.png|4.6"
  "06surah|anim|$BG/dusk.png|$PROJ/footage/anim-surah|$CARD/cap-daily.png|4.1"
  "07end|card|$ENDCARD|0|-|4.3"
)

echo "Building scenes ($VARIANT)..."
FILES=(); DURS=()
for s in "${SCENES[@]}"; do
  IFS='|' read -r name type a1 ss cap dur <<< "$s"
  outf="$SEG/${name}.mp4"
  frames=$(printf '%.0f' "$(echo "$dur*$FPS"|bc -l)")
  if [ "$type" = "card" ]; then
    ffmpeg -y -loglevel error -loop 1 -i "$a1" \
      -vf "scale=1080:1920,zoompan=z='if(eq(on,0),1.05,max(1.0,zoom-0.0008))':d=1:x='(iw-iw/zoom)/2':y='(ih-ih/zoom)/2':s=1080x1920:fps=$FPS,format=yuv420p" \
      -frames:v "$frames" -r "$FPS" -c:v libx264 -preset medium -crf 18 "$outf"
  elif [ "$type" = "anim" ]; then
    # motion-graphic replica (PNG sequence in $ss) composited into the frame, same as live
    ffmpeg -y -loglevel error \
      -loop 1 -t "$dur" -i "$a1" \
      -framerate "$FPS" -i "$ss/f-%03d.png" \
      -loop 1 -t "$dur" -i "$FR" \
      -loop 1 -t "$dur" -i "$cap" \
      -filter_complex "\
[0:v]scale=1080:1920:force_original_aspect_ratio=increase:flags=lanczos,crop=1080:1920,eq=brightness=-0.17:saturation=1.05,vignette=PI/4.5,format=yuv420p[bg];\
[1:v]scale=500:1083[pv];\
[bg][pv]overlay=290:210[o1];\
[o1][2:v]overlay=0:0[o2];\
[o2][3:v]overlay=0:0,fps=$FPS[o3]" \
      -map "[o3]" -t "$dur" -c:v libx264 -preset medium -crf 18 -pix_fmt yuv420p "$outf"
  else
    # bg cover-scale (center crop) + darken + vignette; live video in frame; caption on top
    ffmpeg -y -loglevel error \
      -loop 1 -t "$dur" -i "$a1" \
      -ss "$ss" -t "$dur" -i "$SESS" \
      -loop 1 -t "$dur" -i "$FR" \
      -loop 1 -t "$dur" -i "$cap" \
      -filter_complex "\
[0:v]scale=1080:1920:force_original_aspect_ratio=increase:flags=lanczos,crop=1080:1920,eq=brightness=-0.17:saturation=1.05,vignette=PI/4.5,format=yuv420p[bg];\
[1:v]scale=500:1083[pv];\
[bg][pv]overlay=290:210[o1];\
[o1][2:v]overlay=0:0[o2];\
[o2][3:v]overlay=0:0,fps=$FPS[o3]" \
      -map "[o3]" -t "$dur" -c:v libx264 -preset medium -crf 18 -pix_fmt yuv420p "$outf"
  fi
  FILES+=("$outf"); DURS+=("$dur"); echo "  $name ${dur}s"
done

echo "Crossfading..."
inputs=(); for f in "${FILES[@]}"; do inputs+=(-i "$f"); done
filter=""; prev="0:v"; acc=0; n=${#FILES[@]}
for ((i=1;i<n;i++)); do
  acc=$(echo "$acc + ${DURS[$((i-1))]}"|bc -l)
  offset=$(echo "$acc - $i*$XF"|bc -l)
  out="x$i"
  filter+="[$prev][$i:v]xfade=transition=fade:duration=$XF:offset=$offset[$out];"
  prev="$out"
done
filter="${filter%;}"
MASTER="$OUT/launch-v2-${VARIANT}-silent.mp4"
ffmpeg -y -loglevel error "${inputs[@]}" -filter_complex "$filter" -map "[$prev]" \
  -c:v libx264 -preset medium -crf 18 -pix_fmt yuv420p -movflags +faststart "$MASTER"
echo "Wrote $MASTER ($(ffprobe -v error -show_entries format=duration -of csv=p=0 "$MASTER")s)"
