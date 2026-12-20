"""
Generates the four seamless stroke loops used by the editor.

The app ships with original, synthesized textures (no third-party samples,
no licensing questions). Every sound is a short (1 s) loop: band-limited
noise + periodic modulation + a few tonal components, cross-faded at the
loop point.

Run: python3 tools/generate_sounds.py
"""

import os
import wave

import numpy as np

SR = 22050
DUR = 1.0
FADE = int(SR * 0.04)
OUT_DIR = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "res", "raw")


def band_noise(n, low, high, rng):
    """White noise shaped into a soft band between low..high Hz."""
    noise = rng.standard_normal(n)
    spectrum = np.fft.rfft(noise)
    freqs = np.fft.rfftfreq(n, 1.0 / SR)
    mask = np.zeros_like(freqs)
    inside = (freqs >= low) & (freqs <= high)
    mask[inside] = 1.0
    edge = max(60.0, (high - low) * 0.2)

    lower = (freqs >= low - edge) & (freqs < low)
    mask[lower] = 0.5 - 0.5 * np.cos(np.pi * (freqs[lower] - (low - edge)) / edge)
    upper = (freqs > high) & (freqs <= high + edge)
    mask[upper] = 0.5 + 0.5 * np.cos(np.pi * (freqs[upper] - high) / edge)

    shaped = np.fft.irfft(spectrum * mask, n)
    peak = np.max(np.abs(shaped))
    return shaped / peak if peak > 0 else shaped


def periodic_env(n, base, components):
    """Envelope built from sines with whole cycles per loop -> seamless."""
    t = np.arange(n) / n
    env = np.full(n, base, dtype=np.float64)
    for cycles, amp, phase in components:
        env += amp * np.sin(2 * np.pi * cycles * t + phase)
    return np.clip(env, 0.0, None)


def tone(n, cycles, phase=0.0):
    t = np.arange(n) / n
    return np.sin(2 * np.pi * cycles * t + phase)


def loopify(signal, fade):
    """Cross-fade the tail into the head so the loop point is smooth."""
    n = len(signal) - fade
    out = signal[:n].copy()
    ramp = np.linspace(0.0, 1.0, fade, endpoint=False)
    out[:fade] = signal[n:n + fade] * (1.0 - ramp) + signal[:fade] * ramp
    return out


def finish(signal, peak=0.4):
    signal = loopify(signal, FADE)
    signal = np.nan_to_num(signal)
    signal -= np.mean(signal)
    max_abs = np.max(np.abs(signal))
    if max_abs > 0:
        signal = signal / max_abs * peak
    return signal


def write_wav(name, signal):
    os.makedirs(OUT_DIR, exist_ok=True)
    path = os.path.join(OUT_DIR, name)
    pcm = (np.clip(signal, -1.0, 1.0) * 32767.0).astype(np.int16)
    with wave.open(path, "wb") as handle:
        handle.setnchannels(1)
        handle.setsampwidth(2)
        handle.setframerate(SR)
        handle.writeframes(pcm.tobytes())
    print("wrote", os.path.relpath(path), len(pcm), "samples")


def make_pen(rng):
    n = int(SR * DUR) + FADE
    hiss = band_noise(n, 1500, 5200, rng)
    body = band_noise(n, 700, 2000, rng)
    squeak = 0.05 * tone(n, 37, 0.4) + 0.03 * tone(n, 53, 1.1)
    wobble = periodic_env(n, 0.82, [(2, 0.10, 0.3), (5, 0.06, 2.0), (11, 0.03, 4.0)])
    texture = 0.7 * hiss + 0.35 * body
    return finish(texture * wobble + squeak * wobble, peak=0.32)


def make_pencil(rng):
    n = int(SR * DUR) + FADE
    graphite = band_noise(n, 2400, 7200, rng)
    paper = band_noise(n, 900, 2600, rng)
    scratch = periodic_env(n, 0.55, [(13, 0.20, 0.8), (23, 0.12, 3.3), (31, 0.06, 5.1)])
    # Sparse sharp grains make it read as graphite on paper.
    grains = np.zeros(n)
    positions = rng.integers(0, n, size=190)
    grains[positions] = rng.uniform(0.3, 1.0, size=positions.size)
    kernel = np.hanning(11)
    grains = np.convolve(grains, kernel / kernel.sum(), mode="same")
    texture = 0.85 * graphite + 0.3 * paper
    return finish((texture * scratch + grains * 0.5 * scratch), peak=0.44)


def make_marker(rng):
    n = int(SR * DUR) + FADE
    hiss = band_noise(n, 1200, 4300, rng)
    body = band_noise(n, 300, 1200, rng)
    # Felt tip squeak: two close tones plus slow pitch shimmer.
    shimmer = 0.5 * np.sin(2 * np.pi * 3 * np.arange(n) / n)
    squeak = 0.10 * tone(n, 29, 0.7 + shimmer) + 0.06 * tone(n, 43, 1.4)
    sway = periodic_env(n, 0.72, [(2, 0.16, 1.2), (4, 0.10, 0.2), (7, 0.05, 3.0)])
    texture = 0.6 * hiss + 0.5 * body
    return finish(texture * sway + squeak * sway, peak=0.36)


def make_eraser(rng):
    n = int(SR * DUR) + FADE
    rubber = band_noise(n, 200, 2400, rng)
    dust = band_noise(n, 2200, 6000, rng)
    rub = periodic_env(n, 0.62, [(5, 0.22, 0.4), (9, 0.12, 2.2), (17, 0.05, 4.6)])
    thump = 0.08 * tone(n, 4, 0.2) * rub
    texture = 0.9 * rubber + 0.22 * dust
    return finish(texture * rub + thump, peak=0.46)


def main():
    rng = np.random.default_rng(7281)
    write_wav("sound_pen.wav", make_pen(rng))
    write_wav("sound_pencil.wav", make_pencil(rng))
    write_wav("sound_marker.wav", make_marker(rng))
    write_wav("sound_eraser.wav", make_eraser(rng))


if __name__ == "__main__":
    main()
