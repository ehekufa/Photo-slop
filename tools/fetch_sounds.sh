#!/usr/bin/env bash
# Downloads the CC0 source recordings used by tools/prepare_sounds.py.
# Public mirrors on GitHub are used because they are reachable from CI sandboxes;
# each file is documented in SOUNDS.md and licensed CC0-1.0.
set -euo pipefail

DIR="${1:-/tmp/sfx}"
mkdir -p "$DIR"

fetch() {
    local repo="$1" path="$2" out="$3"
    echo "→ $out"
    curl -sSL -H "Accept: application/vnd.github.raw" \
        "https://api.github.com/repos/${repo}/contents/${path}" -o "$DIR/$out"
}

# Pen writing on paper (close up) — khenshom, Freesound 565206, CC0
fetch "LudicDynamics/WorldLines" "worldlines/audio/sfx/pen-scratch.mp3" "pen-scratch.mp3"
# writing - pencil - wide 01 — Anthousai, Freesound 337085, CC0
fetch "ErwanR123/animart-studio" "public/sfx/accents/pencil-1.wav" "pencil-1.wav"
# marker-whiteboard-squeak02 — newagesoup, Freesound 335955, CC0
fetch "jessenaiman/moppets" "videos/one-note/public/audio/sfx/fs-335955.mp3" "marker.mp3"
# SFX_Eraser_Slow — Al3x-K, Freesound 848692, CC0
fetch "nhxzjt/chess-in-the-margins" "assets/sfx/erase.mp3" "erase.mp3"

echo "done: $DIR"
