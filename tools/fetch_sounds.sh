#!/usr/bin/env bash
# Downloads the CC0 marker/eraser recordings used by tools/prepare_sounds.py.
# The pen and pencil textures are the author's own recordings and already live
# in sounds/source/. Public GitHub mirrors are used for the CC0 samples so the
# download does not depend on access to Freesound; see SOUNDS.md.
set -euo pipefail

DIR="${1:-/tmp/sfx}"
mkdir -p "$DIR"

fetch() {
    local repo="$1" path="$2" out="$3"
    echo "→ $out"
    curl -sSL -H "Accept: application/vnd.github.raw" \
        "https://api.github.com/repos/${repo}/contents/${path}" -o "$DIR/$out"
}

# marker-whiteboard-squeak02 — newagesoup, Freesound 335955, CC0
fetch "jessenaiman/moppets" "videos/one-note/public/audio/sfx/fs-335955.mp3" "marker.mp3"
# SFX_Eraser_Slow — Al3x-K, Freesound 848692, CC0
fetch "nhxzjt/chess-in-the-margins" "assets/sfx/erase.mp3" "erase.mp3"

echo "done: $DIR"
