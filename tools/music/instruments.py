# Instruments de synthèse partagés par les petits airs de l'application (compositions originales).
import wave

import numpy as np

SR = 44100
rng = np.random.default_rng(11)


def freq(m):
    return 440 * 2 ** ((m - 69) / 12)


def t_of(dur):
    return np.arange(int(SR * dur)) / SR


def celesta(m, dur, amp):
    t = t_of(dur + 0.9)
    f = freq(m)
    tone = np.sin(2 * np.pi * f * t) + 0.25 * np.sin(2 * np.pi * 4 * f * t) * np.exp(-t * 10)
    return amp * tone * np.exp(-t * 4.2) * np.minimum(1, t / 0.003)


def bell(m, dur, amp):
    t = t_of(dur + 1.6)
    f = freq(m)
    tone = (np.sin(2 * np.pi * f * t) + 0.35 * np.sin(2 * np.pi * 2 * f * t) * np.exp(-t * 4)
            + 0.12 * np.sin(2 * np.pi * 3.01 * f * t) * np.exp(-t * 6))
    return amp * tone * np.exp(-t * 2.6) * np.minimum(1, t / 0.004)


def harp(m, amp, length=2.2):
    """Harpe : corde pincée (Karplus-Strong), douce et ronde."""
    f = freq(m)
    period = int(SR / f)
    n = int(SR * length)
    buf = rng.uniform(-1, 1, period)
    buf = np.convolve(buf, np.ones(4) / 4, mode="same")
    out = np.zeros(n)
    for i in range(n):
        out[i] = buf[i % period]
        buf[i % period] = 0.996 * 0.5 * (buf[i % period] + buf[(i + 1) % period])
    return amp * out * np.minimum(1, np.arange(n) / (SR * 0.002))


def flute(m, dur, amp):
    t = t_of(dur + 0.15)
    f = freq(m)
    vib = 1 + 0.004 * np.sin(2 * np.pi * 5.2 * t) * np.minimum(1, t / 0.35)
    phase = 2 * np.pi * np.cumsum(f * vib) / SR
    tone = np.sin(phase) + 0.18 * np.sin(2 * phase) + 0.06 * np.sin(3 * phase)
    breath = np.convolve(rng.normal(0, 1, len(t)), np.ones(30) / 30, mode="same") * 0.05
    env = np.minimum(1, t / 0.06) * np.clip((dur + 0.15 - t) / 0.18, 0, 1)
    return amp * (tone + breath) * env


def strings(notes, dur, amp):
    t = t_of(dur + 0.6)
    out = np.zeros(len(t))
    for m in notes:
        for detune in (-0.06, 0.06):
            f = freq(m + detune)
            for n in range(1, 9):
                out += np.sin(2 * np.pi * f * n * t + n) / n ** 1.6
    env = np.minimum(1, t / 0.45) * np.clip((dur + 0.6 - t) / 0.6, 0, 1)
    return amp * out * env / len(notes)


def piano(m, dur, amp):
    """Piano doux : partiels légèrement étirés, attaque feutrée, extinction naturelle."""
    t = t_of(dur + 1.2)
    f = freq(m)
    tone = np.zeros(len(t))
    for n, g in ((1, 1.0), (2, 0.45), (3, 0.22), (4, 0.12), (5, 0.06)):
        tone += g * np.sin(2 * np.pi * f * n * (1 + 0.0004 * n * n) * t) * np.exp(-t * (1.6 + n * 0.9))
    release = np.clip((dur + 1.2 - t) / 1.2, 0, 1) ** 2
    return amp * tone * np.minimum(1, t / 0.006) * release


def rhodes(m, dur, amp):
    """Piano électrique : un peu de cloche (FM), très doux."""
    t = t_of(dur + 0.8)
    f = freq(m)
    mod = 1.2 * np.exp(-t * 6) * np.sin(2 * np.pi * f * t)
    tone = np.sin(2 * np.pi * f * t + mod)
    env = np.exp(-t * 2.2) * np.minimum(1, t / 0.004) * np.clip((dur + 0.8 - t) / 0.3, 0, 1)
    return amp * tone * env


def vibes(m, dur, amp):
    """Vibraphone : cloche douce avec un léger trémolo."""
    t = t_of(dur + 1.0)
    f = freq(m)
    tone = np.sin(2 * np.pi * f * t) + 0.2 * np.sin(2 * np.pi * 4 * f * t) * np.exp(-t * 8)
    trem = 1 - 0.25 * (0.5 + 0.5 * np.sin(2 * np.pi * 5.5 * t))
    return amp * tone * trem * np.exp(-t * 2.0) * np.minimum(1, t / 0.003)


def pizz(m, amp, length=1.2):
    t = t_of(length)
    f = freq(m)
    tone = np.sin(2 * np.pi * f * t) + 0.3 * np.sin(2 * np.pi * 2 * f * t) * np.exp(-t * 6)
    return amp * tone * np.exp(-t * 3.5) * np.minimum(1, t / 0.005)


def brush(amp, length=0.18, decay=28):
    t = t_of(length)
    noise = rng.normal(0, 1, len(t))
    noise = noise - np.convolve(noise, np.ones(6) / 6, mode="same")
    return amp * noise * np.exp(-t * decay) * np.minimum(1, t / 0.004)


def glock(m, amp):
    t = t_of(1.4)
    f = freq(m)
    tone = np.sin(2 * np.pi * f * t) + 0.4 * np.sin(2 * np.pi * 2.76 * f * t) * np.exp(-t * 7)
    return amp * tone * np.exp(-t * 3.2) * np.minimum(1, t / 0.002)


class Mix:
    """Une table de mixage stéréo, qui sait boucler sans couture."""

    def __init__(self, total_seconds, tail=8):
        self.total = int(SR * total_seconds)
        self.left = np.zeros(self.total + SR * tail)
        self.right = np.zeros(self.total + SR * tail)

    def add(self, sig, at, pan=0.0):
        i = int(at * SR)
        n = min(len(sig), len(self.left) - i)
        if n <= 0:
            return
        self.left[i:i + n] += sig[:n] * np.sqrt((1 - pan) / 2)
        self.right[i:i + n] += sig[:n] * np.sqrt((1 + pan) / 2)

    def write(self, path, fade_in_seconds):
        for ch, taps in ((self.left, [(0.083, .24), (0.131, .17), (0.197, .11), (0.29, .06)]),
                         (self.right, [(0.071, .24), (0.143, .17), (0.211, .11), (0.31, .06)])):
            src = ch.copy()
            for delay, g in taps:
                d = int(delay * SR)
                ch[d:] += g * src[:-d]
        mix = []
        for ch in (self.left, self.right):
            tail = ch[self.total:].copy()
            ch = ch[:self.total]
            ramp = int(fade_in_seconds * SR)
            ch[:ramp] *= 0.3 + 0.7 * np.sin(np.linspace(0, np.pi / 2, ramp)) ** 2
            ch[:len(tail)] += tail
            mix.append(ch)
        peak = max(np.max(np.abs(c)) for c in mix)
        data = (np.stack([c / peak * 0.8 for c in mix], axis=1) * 32767).astype(np.int16)
        with wave.open(path, 'wb') as w:
            w.setnchannels(2)
            w.setsampwidth(2)
            w.setframerate(SR)
            w.writeframes(data.tobytes())
        print(path, len(data) / SR, "s")
