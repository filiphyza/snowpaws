"""Synthesizes the app's sound effects into app/src/main/res/raw (no recorded or licensed audio).

Loops (seamless, played while the finger moves): brush, crayon, spray, eraser.
One-shots: bucket (a bubbly "bloop"), stamp (a pop with a sparkle).

    python tools/generate_sounds.py
"""
import wave
from pathlib import Path

import numpy as np

RATE = 22050
OUT = Path(__file__).resolve().parent.parent / "app" / "src" / "main" / "res" / "raw"
rng = np.random.default_rng(7)


def lowpass(x, a):
    """One-pole low-pass; a in (0,1], smaller = darker."""
    y = np.empty_like(x)
    acc = 0.0
    for i, v in enumerate(x):
        acc += a * (v - acc)
        y[i] = acc
    return y


def highpass(x, a):
    return x - lowpass(x, a)


def seamless(x, fade=0.08):
    """Crossfades the end into the start so the sound loops without a click."""
    n = int(len(x) * fade)
    head, body = x[:n], x[n:]
    t = np.linspace(0, 1, n)
    body[-n:] = body[-n:] * (1 - t) + head * t
    return body


def norm(x, peak):
    return x / (np.max(np.abs(x)) + 1e-9) * peak


def write(name, x):
    OUT.mkdir(parents=True, exist_ok=True)
    data = (np.clip(x, -1, 1) * 32767).astype(np.int16)
    with wave.open(str(OUT / f"{name}.wav"), "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(RATE)
        w.writeframes(data.tobytes())
    print(f"{name}.wav  {len(x) / RATE:.2f}s")


def secs(s):
    return int(RATE * s)


def brush():
    # Soft swish: dark noise, gently breathing.
    n = secs(1.6)
    t = np.arange(n) / RATE
    x = lowpass(rng.standard_normal(n), 0.06)
    x = highpass(x, 0.01)
    x *= 0.75 + 0.25 * np.sin(2 * np.pi * 1.25 * t)
    return norm(seamless(x), 0.45)


def crayon():
    # Waxy scratch: brighter noise chopped by tiny random grains.
    n = secs(1.4)
    x = highpass(lowpass(rng.standard_normal(n), 0.35), 0.05)
    grains = lowpass((rng.random(n) < 0.004).astype(float) * rng.uniform(0.5, 1.0, n), 0.02)
    env = 0.35 + norm(grains, 1.0)
    return norm(seamless(x * env), 0.42)


def spray():
    # Airy hiss.
    n = secs(1.5)
    t = np.arange(n) / RATE
    x = highpass(rng.standard_normal(n), 0.25)
    x = lowpass(x, 0.7)
    x *= 0.85 + 0.15 * np.sin(2 * np.pi * 2 * t)
    return norm(seamless(x), 0.35)


def eraser():
    # Rubbery rub: low, slightly tonal noise.
    n = secs(1.5)
    t = np.arange(n) / RATE
    x = lowpass(rng.standard_normal(n), 0.03)
    x = highpass(x, 0.004)
    x *= 0.7 + 0.3 * np.abs(np.sin(2 * np.pi * 3.3 * t))
    return norm(seamless(x), 0.45)


def bucket():
    # Bubbly "bloop": a sine gliding up, then a second smaller bubble.
    out = np.zeros(secs(0.55))
    for start, f0, f1, dur, amp in [(0.0, 260, 620, 0.22, 1.0), (0.16, 420, 900, 0.16, 0.55)]:
        n = secs(dur)
        t = np.arange(n) / RATE
        f = f0 * (f1 / f0) ** (t / dur)
        phase = 2 * np.pi * np.cumsum(f) / RATE
        env = np.sin(np.pi * t / dur) ** 1.5
        s = secs(start)
        out[s:s + n] += amp * np.sin(phase) * env
    return norm(out, 0.6)


def stamp():
    # A soft "pop" followed by a little sparkle of bell tones.
    out = np.zeros(secs(0.7))
    n = secs(0.08)
    t = np.arange(n) / RATE
    f = 900 * np.exp(-t * 30) + 180
    out[:n] += np.sin(2 * np.pi * np.cumsum(f) / RATE) * np.exp(-t * 45)
    for i, freq in enumerate([1568, 2093, 2637]):  # G6, C7, E7
        s = secs(0.06 + i * 0.07)
        m = secs(0.45)
        tt = np.arange(m) / RATE
        bell = (np.sin(2 * np.pi * freq * tt) + 0.3 * np.sin(2 * np.pi * freq * 2.01 * tt)) * np.exp(-tt * 9)
        out[s:s + m] += 0.28 * bell[: len(out) - s]
    return norm(out, 0.6)


def shutter():
    # Camera click: two short noise clicks.
    out = np.zeros(secs(0.25))
    for start, amp in [(0.0, 1.0), (0.09, 0.7)]:
        n = secs(0.035)
        t = np.arange(n) / RATE
        click = highpass(rng.standard_normal(n), 0.3) * np.exp(-t * 120)
        s = secs(start)
        out[s:s + n] += amp * click
    return norm(out, 0.6)


if __name__ == "__main__":
    for name, fn in [("brush", brush), ("crayon", crayon), ("spray", spray), ("eraser", eraser),
                     ("bucket", bucket), ("stamp", stamp), ("shutter", shutter)]:
        write(f"sfx_{name}", fn())
