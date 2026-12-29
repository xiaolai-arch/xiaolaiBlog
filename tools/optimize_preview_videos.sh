#!/usr/bin/env bash
# Offline preview video optimizer for xiaolaiBlog homepage Bento cards.
# Converts local MP4 / WebM / Remotion / Three.js captures into lightweight
# looping WebM clips plus JPG poster frames under blog-frontend/public/videos/.
#
# Typical offline creative pipeline:
#   1. Render procedural 3D / UI loops locally with Remotion + Three.js (or screen capture)
#   2. Optional: synthesize subtle UI/ambient audio offline with SuperCollider (WAV)
#   3. Run this script to transcode to muted, fast-start WebM + poster JPG:
#        bash tools/optimize_preview_videos.sh [input.mp4|input.webm] [name]
#      Without args, extracts/refreshes poster frames for gallery & sketchbook.
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
OUT_DIR="$ROOT_DIR/blog-frontend/public/videos"

if ! command -v ffmpeg >/dev/null 2>&1; then
  echo "ffmpeg is required (brew install ffmpeg)" >&2
  exit 1
fi

extract_poster() {
  local src="$1"
  local dst="$2"
  local seek="${3:-00:00:00.2}"
  ffmpeg -y -loglevel error -ss "$seek" -i "$src" -vf "scale=960:-2" -frames:v 1 -q:v 4 "$dst"
  echo "poster -> $dst"
}

if [[ $# -ge 2 ]]; then
  SRC="$1"
  NAME="$2"
  OUT_WEBM="$OUT_DIR/${NAME}.webm"
  OUT_JPG="$OUT_DIR/${NAME}-poster.jpg"

  ffmpeg -y -loglevel error -i "$SRC" \
    -an \
    -vf "scale=960:-2:flags=lanczos,fps=24" \
    -c:v libvpx-vp9 -crf 34 -b:v 0 -row-mt 1 -deadline good \
    "$OUT_WEBM"
  echo "webm   -> $OUT_WEBM"
  extract_poster "$OUT_WEBM" "$OUT_JPG"
else
  [[ -f "$OUT_DIR/gallery.webm" ]] && extract_poster "$OUT_DIR/gallery.webm" "$OUT_DIR/gallery-poster.jpg"
  [[ -f "$OUT_DIR/sketchbook.webm" ]] && extract_poster "$OUT_DIR/sketchbook.webm" "$OUT_DIR/sketchbook-poster.jpg"
  [[ -f "$OUT_DIR/polaroid.webm" ]] && extract_poster "$OUT_DIR/polaroid.webm" "$OUT_DIR/polaroid-poster.jpg"
fi
