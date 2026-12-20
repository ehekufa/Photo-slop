#!/usr/bin/env python3
"""
Builds the four looping stroke textures used by the editor from CC0 recordings.

Sources (downloaded by tools/fetch_sounds.sh into /tmp/sfx):
  pen     - "Pen writing on paper (close up)" by khenshom,
            Freesound 565206, CC0-1.0
            mirror: LudicDynamics/WorldLines (worldlines/audio/sfx/pen-scratch.mp3)
  pencil  - "writing - pencil - wide 01" by Anthousai,
            Freesound 337085, CC0-1.0
            mirror: ErwanR123/animart-studio (public/sfx/accents/pencil-1.wav)
  marker  - "marker-whiteboard-squeak02" by newagesoup,
            Freesound 335955, CC0-1.0
            mirror: jessenaiman/moppets (fs-335955.mp3)
  eraser  - "SFX_Eraser_Slow" by Al3x-K,
            Freesound 848692, CC0-1.0
            mirror: nhxzjt/chess-in-the-margins (assets/sfx/erase.mp3)

Each source is resampled to 22.05 kHz mono, the steadiest window is cut out,
the loop point is cross-faded and the peak is normalised, so the result can be
played by SoundPool with `loop = -1` without clicks.

Run: python3 tools/fetch_sounds.sh && python3 tools/prepare_sounds.py
"""

import os
import wave

import numpy as np
import soundfile as sf

SR = 22050
FADE = int(SR * 0.03)
SRC_DIR = "/tmp/sfx"
OUT_DIR = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "res", "raw")

TRACKS = [
    # name, source file, loop seconds, target RMS
    ("sound_pen.wav", "pen-scratch.mp3", 1.00, 0.10),
    ("sound_pencil.wav", "pencil-1.wav", 0.65, 0.085),
    ("sound_marker.wav", "marker.mp3", 1.10, 0.09),
    ("sound_eraser.wav", "erase.mp3", 1.20, 0.11),
]


def load_mono(path):
    data, rate = sf.read(path, dtype="float32", always_2d=True)
    mono = data.mean(axis=1)
    if rate != SR:
        count = int(round(len(mono) * SR / rate))
        source = np.linspace(0.0, len(mono) - 1.0, count)
        mono = np.interp(source, np.arange(len(mono)), mono)
    return mono.astype(np.float64)


def steadiest_window(signal, seconds):
    """Window with the strongest, most even energy: loops sound continuous."""
    size = min(int(seconds * SR), len(signal))
    if size >= len(signal):
        return signal.copy()
    hop = max(1, int(0.025 * SR))
    block = 512
    best_start, best_score = 0, -1.0
    for start in range(0, len(signal) - size + 1, hop):
        segment = signal[start:start + size]
        usable = len(segment) // block * block
        if usable < block * 2:
            continue
        blocks = segment[:usable].reshape(-1, block)
        rms = np.sqrt(np.mean(blocks ** 2, axis=1) + 1e-12)
        score = float(rms.mean() / (rms.std() + 1e-6))
        if score > best_score:
            best_start, best_score = start, score
    return signal[best_start:best_start + size].copy()


def crossfade_loop(signal):
    n = len(signal) - FADE
    out = signal[:n].copy()
    ramp = np.linspace(0.0, 1.0, FADE, endpoint=False)
    out[:FADE] = signal[n:n + FADE] * (1.0 - ramp) + signal[:FADE] * ramp
    return out


def high_pass(signal, cutoff=70.0):
    alpha = 1.0 / (1.0 + 2.0 * np.pi * cutoff / SR)
    out = np.empty_like(signal)
    previous_in = 0.0
    previous_out = 0.0
    for i, value in enumerate(signal):
        current = alpha * (previous_out + value - previous_in)
        out[i] = current
        previous_in = value
        previous_out = current
    return out


def build(signal, seconds, target_rms):
    window = steadiest_window(signal, seconds)
    window = high_pass(window)
    window -= np.mean(window)
    loop = crossfade_loop(window)
    rms = float(np.sqrt(np.mean(loop ** 2) + 1e-12))
    if rms > 0:
        loop = loop / rms * target_rms
    # Keep transients from clipping without flattening the texture.
    limit = 0.9
    if np.max(np.abs(loop)) > limit:
        loop = np.tanh(loop / limit) * limit
    return loop


def write_wav(name, signal):
    os.makedirs(OUT_DIR, exist_ok=True)
    path = os.path.join(OUT_DIR, name)
    pcm = (np.clip(signal, -1.0, 1.0) * 32767.0).astype(np.int16)
    with wave.open(path, "wb") as handle:
        handle.setnchannels(1)
        handle.setsampwidth(2)
        handle.setframerate(SR)
        handle.writeframes(pcm.tobytes())
    print(f"wrote {os.path.relpath(path)}  {len(pcm) / SR:.2f}s")


def main():
    for name, source, seconds, target_rms in TRACKS:
        path = os.path.join(SRC_DIR, source)
        if not os.path.exists(path):
            raise SystemExit(f"missing {path}; run tools/fetch_sounds.sh first")
        signal = load_mono(path)
        loop = build(signal, seconds, target_rms)
        write_wav(name, loop)


if __name__ == "__main__":
    main()
