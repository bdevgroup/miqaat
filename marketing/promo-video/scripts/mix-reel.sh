#!/bin/bash
# Mix: place the 6 VO lines on their scenes, duck the ambiance under the voice,
# normalise to -16 LUFS, mux onto the reel. Usage: mix-reel.sh <reel.mp4> <out.mp4>
set -euo pipefail
PROJ="$(cd "$(dirname "$0")/.." && pwd)"
V="${1:?reel mp4}"; OUT="${2:?out mp4}"
VO="$PROJ/audio/vo.wav"; BED="$PROJ/audio/ambiance-dawn.mp3"
DUR=$(ffprobe -v error -show_entries format=duration -of csv=p=0 "$V")

# line segments [in:out] in the VO take, and where each starts on the reel (ms)
# L1 open, L2 home beat, L3 qibla, L4 Friday/verse, L5 radio, L6 end
ffmpeg -y -loglevel error -i "$VO" -filter_complex "\
[0]asplit=6[s1][s2][s3][s4][s5][s6];\
[s1]atrim=0:2.97,asetpts=N/SR/TB,adelay=400[a1];\
[s2]atrim=2.97:7.90,asetpts=N/SR/TB,adelay=3200[a2];\
[s3]atrim=7.90:10.98,asetpts=N/SR/TB,adelay=8400[a3];\
[s4]atrim=10.98:16.0,asetpts=N/SR/TB,adelay=12800[a4];\
[s5]atrim=16.0:20.47,asetpts=N/SR/TB,adelay=17500[a5];\
[s6]atrim=20.47:23.81,asetpts=N/SR/TB,adelay=25200[a6];\
[a1][a2][a3][a4][a5][a6]amix=inputs=6:normalize=0,pan=stereo|c0=c0|c1=c0[vo]" \
  -map "[vo]" -ac 2 -ar 48000 "$PROJ/audio/vo-placed.wav"

# bed ducked under the voice (sidechain), voice on top, loudnorm, mux
ffmpeg -y -loglevel error -i "$V" -i "$PROJ/audio/vo-placed.wav" -i "$BED" -filter_complex "\
[2]atrim=0:${DUR},asetpts=N/SR/TB,aformat=channel_layouts=stereo:sample_rates=48000,volume=0.42,afade=t=in:st=0:d=1.2,afade=t=out:st=$(echo "$DUR-2"|bc):d=2[bed];\
[1]aformat=channel_layouts=stereo:sample_rates=48000,asplit=2[voc][vok];\
[bed][vok]sidechaincompress=threshold=0.035:ratio=9:attack=15:release=380[bedd];\
[voc][bedd]amix=inputs=2:normalize=0,loudnorm=I=-16:TP=-1.5:LRA=11[aout]" \
  -map 0:v -map "[aout]" -c:v copy -c:a aac -b:a 192k -movflags +faststart -t "$DUR" "$OUT"
echo "Wrote $OUT"
