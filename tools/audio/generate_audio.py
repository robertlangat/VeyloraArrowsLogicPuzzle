#!/usr/bin/env python3
"""Synthesises Arrovexa's original sound effects and music loops from scratch.

Every sound is generated here with simple additive synthesis, so all audio in the game is original.
Output: app/src/main/res/raw/*.ogg (Vorbis). Requires numpy, scipy and ffmpeg with libvorbis.
Usage: python3 tools/audio/generate_audio.py
"""
import os
import subprocess
import tempfile
import numpy as np
from scipy.io import wavfile
from scipy.signal import lfilter

SR = 44100
ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
RAW = os.path.join(ROOT, "app", "src", "main", "res", "raw")


def t(d):
    return np.arange(int(SR * d)) / SR


def env(n, a=0.005, r=0.2, total=None):
    """Attack / exponential release envelope of n samples."""
    x = np.arange(n) / SR
    e = np.minimum(1.0, x / max(a, 1e-4))
    return e * np.exp(-x / max(r, 1e-4))


def tone(freq, d, a=0.005, r=0.2, harmonics=((1, 1.0), (2, 0.3), (3, 0.1)), detune=0.0):
    x = t(d)
    s = np.zeros_like(x)
    for h, amp in harmonics:
        s += amp * np.sin(2 * np.pi * freq * h * x * (1 + detune))
    return s * env(len(x), a, r)


def bell(freq, d, r=0.6):
    return tone(freq, d, 0.002, r, ((1, 1.0), (2.76, 0.35), (5.4, 0.12), (8.9, 0.05)))


def mix(length, *parts):
    out = np.zeros(int(SR * length))
    for start, sig in parts:
        i = int(SR * start)
        j = min(len(out), i + len(sig))
        out[i:j] += sig[: j - i]
    return out


def reverb(x, wet=0.25, decay=0.45):
    out = x.copy()
    for ms, g in ((29.7, decay), (37.1, decay * 0.9), (41.1, decay * 0.8), (43.7, decay * 0.75)):
        d = int(SR * ms / 1000)
        b = np.zeros(d + 1); b[0] = 1
        a = np.zeros(d + 1); a[0] = 1; a[d] = -g
        out += wet * lfilter(b, a, x) * 0.25
    return out


def lowpass(x, alpha=0.15):
    return lfilter([alpha], [1, alpha - 1], x)


def normalise(x, peak=0.85):
    m = np.max(np.abs(x)) or 1.0
    return x / m * peak


def write(name, x, quality=4):
    x = normalise(x)
    os.makedirs(RAW, exist_ok=True)
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as f:
        wavfile.write(f.name, SR, (x * 32767).astype(np.int16))
        subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", f.name, "-ac", "1", "-c:a", "libvorbis",
                        "-q:a", str(quality), os.path.join(RAW, name + ".ogg")], check=True)
        os.unlink(f.name)


def noise(d, seed=1):
    return np.random.default_rng(seed).uniform(-1, 1, int(SR * d))


def sfx():
    # soft wooden tick when an arrow is touched
    write("sfx_select", tone(880, 0.08, 0.001, 0.025, ((1, 1), (2.3, 0.4))) + 0.3 * lowpass(noise(0.08), 0.3) * env(int(SR * .08), .001, .01))
    # upward whoosh with a sparkle for a successful escape
    x = t(0.35)
    sweep = np.sin(2 * np.pi * np.cumsum(500 + 1500 * (x / 0.35) ** 1.5) / SR)
    wh = lowpass(noise(0.35, 3), 0.25) * np.sin(np.pi * x / 0.35) ** 2
    write("sfx_escape", reverb(0.35 * sweep * env(len(x), 0.01, 0.12) + 0.6 * wh + 0.25 * mix(0.35, (0.12, bell(1760, 0.2, 0.08)))))
    # muffled double knock when blocked
    k = tone(150, 0.12, 0.001, 0.04, ((1, 1), (1.5, 0.5), (2.2, 0.2)))
    write("sfx_blocked", mix(0.25, (0, k), (0.09, 0.7 * k)) + 0.2 * lowpass(noise(0.25, 5), 0.1) * env(int(SR * .25), .001, .05))
    # descending two-note sigh for a lost heart
    write("sfx_heart_loss", reverb(mix(0.5, (0, tone(523, 0.3, 0.01, 0.15)), (0.14, tone(392, 0.36, 0.01, 0.2)))))
    # rising sparkle for hints
    write("sfx_hint", reverb(mix(0.7, *[(i * 0.06, 0.6 * bell(f, 0.5, 0.25)) for i, f in enumerate([1318, 1568, 1976, 2637])]), 0.4))
    # crisp UI click
    write("sfx_click", tone(1200, 0.05, 0.0005, 0.012, ((1, 1), (3, 0.2))))
    # double coin ding
    write("sfx_coin", reverb(mix(0.45, (0, bell(1975, 0.3, 0.12)), (0.08, bell(2637, 0.35, 0.18)))))
    # level complete: bright major arpeggio and chord
    notes = [523.25, 659.25, 783.99, 1046.5]
    parts = [(i * 0.11, 0.7 * tone(f, 0.6, 0.005, 0.3, ((1, 1), (2, 0.35), (3, 0.15)))) for i, f in enumerate(notes)]
    parts += [(0.5, 0.5 * tone(f, 1.2, 0.01, 0.6, ((1, 1), (2, 0.25)))) for f in (523.25, 659.25, 783.99)]
    parts += [(0.5, 0.4 * bell(2093, 0.8, 0.4))]
    write("sfx_level_complete", reverb(mix(1.6, *parts), 0.35))
    # achievement: shimmering chord
    write("sfx_achievement", reverb(mix(1.3, *[(i * 0.05, 0.5 * bell(f, 1.0, 0.5)) for i, f in enumerate([784, 988, 1175, 1568])]), 0.45))
    # daily reward: sparkle cascade
    write("sfx_daily_reward", reverb(mix(1.2, *[(i * 0.07, 0.45 * bell(f, 0.6, 0.3)) for i, f in enumerate([1047, 1319, 1568, 2093, 1568, 2093, 2637])]), 0.45))


def pad(freqs, d, slow=1.2):
    x = t(d)
    s = np.zeros_like(x)
    for f in freqs:
        for det in (-0.003, 0.0, 0.003):
            s += np.sin(2 * np.pi * f * (1 + det) * x) + 0.25 * np.sin(2 * np.pi * 2 * f * (1 + det) * x)
    a = np.minimum(1, x / slow) * np.minimum(1, (d - x) / slow)
    return s * a


def music(name, bpm, chords, arp_pattern, bars_per_chord=2, arp_gain=0.35, quality=3):
    beat = 60 / bpm
    bar = 4 * beat
    total = len(chords) * bars_per_chord * bar
    # render two cycles and keep the second so reverb tails wrap seamlessly
    length = total * 2
    out = np.zeros(int(SR * length) + SR * 4)
    for cycle in range(2):
        for ci, chord in enumerate(chords):
            start = cycle * total + ci * bars_per_chord * bar
            p = pad([f / 2 for f in chord], bars_per_chord * bar + 1.0, 1.0) * 0.12
            i = int(SR * start)
            out[i:i + len(p)] += p
            steps = int(bars_per_chord * 4 * 2)
            for s in range(steps):
                f = chord[arp_pattern[s % len(arp_pattern)] % len(chord)] * (2 if arp_pattern[s % len(arp_pattern)] >= len(chord) else 1)
                n = tone(f, beat * 2.5, 0.004, beat * 0.9, ((1, 1), (2, 0.18), (4, 0.04)))
                j = int(SR * (start + s * beat / 2))
                out[j:j + len(n)] += arp_gain * n * (0.8 + 0.2 * (s % 4 == 0))
    out = reverb(lowpass(out, 0.35), 0.5, 0.55)
    loop = out[int(SR * total): int(SR * total) + int(SR * total)]
    write(name, loop, quality)


def main():
    sfx()
    # main theme: gentle C - Am - F - G progression
    C, Am, F, G = [261.63, 329.63, 392.0], [220.0, 261.63, 329.63], [174.61, 220.0, 261.63], [196.0, 246.94, 293.66]
    music("music_main", 84, [C, Am, F, G, C, Am, F, G], [0, 1, 2, 3, 2, 1, 0, 2])
    # relax theme: slower, airy Fmaj7 - Em7 - Dm7 - Cmaj7 with a sparse arpeggio
    Fm7, Em7, Dm7, Cm7 = [174.61, 220.0, 261.63, 329.63], [164.81, 196.0, 246.94, 293.66], [146.83, 174.61, 220.0, 261.63], [130.81, 164.81, 196.0, 246.94]
    music("music_relax", 66, [Fm7, Em7, Dm7, Cm7], [0, 2, 4, 3, 1, 4, 2, 5], bars_per_chord=2, arp_gain=0.22)
    print("Audio written to", RAW)


if __name__ == "__main__":
    main()
