# Petite valse de Noël (composition originale), en boucle, en stéréo.
# Deux tours de la même mélodie, arrangés différemment pour ne pas lasser :
#   1er tour : boîte à musique, nappe de cordes douce, contrebasse en pizzicato.
#   2e tour  : flûte (la mélodie), contre-chant au célesta, valse « oum-pa-pa », balais légers,
#              quelques étincelles de glockenspiel.
# Usage : python3 compose.py && ffmpeg -y -i music_box.wav -c:a libvorbis -q:a 3 music_box.ogg
import numpy as np
import wave

SR = 44100
BEAT = 60 / 84
BAR = 3 * BEAT
rng = np.random.default_rng(7)


def freq(m):
    return 440 * 2 ** ((m - 69) / 12)


def t_of(dur):
    return np.arange(int(SR * dur)) / SR


def bell(m, dur, amp):
    """Boîte à musique : partiels inharmoniques, attaque nette, longue résonance."""
    t = t_of(dur + 1.6)
    f = freq(m)
    tone = (np.sin(2 * np.pi * f * t) + 0.35 * np.sin(2 * np.pi * 2 * f * t) * np.exp(-t * 4)
            + 0.12 * np.sin(2 * np.pi * 3.01 * f * t) * np.exp(-t * 6)
            + 0.05 * np.sin(2 * np.pi * 4.2 * f * t) * np.exp(-t * 9))
    return amp * tone * np.exp(-t * 2.6) * np.minimum(1, t / 0.004)


def celesta(m, dur, amp):
    """Célesta : plus rond et plus court que la boîte à musique."""
    t = t_of(dur + 0.9)
    f = freq(m)
    tone = np.sin(2 * np.pi * f * t) + 0.25 * np.sin(2 * np.pi * 4 * f * t) * np.exp(-t * 10)
    return amp * tone * np.exp(-t * 4.2) * np.minimum(1, t / 0.003)


def glock(m, amp):
    t = t_of(1.4)
    f = freq(m)
    tone = np.sin(2 * np.pi * f * t) + 0.4 * np.sin(2 * np.pi * 2.76 * f * t) * np.exp(-t * 7)
    return amp * tone * np.exp(-t * 3.2) * np.minimum(1, t / 0.002)


def flute(m, dur, amp):
    """Flûte : vibrato, souffle léger, attaque et fin douces."""
    t = t_of(dur + 0.15)
    f = freq(m)
    vib = 1 + 0.004 * np.sin(2 * np.pi * 5.2 * t) * np.minimum(1, t / 0.35)
    phase = 2 * np.pi * np.cumsum(f * vib) / SR
    tone = np.sin(phase) + 0.18 * np.sin(2 * phase) + 0.06 * np.sin(3 * phase)
    breath = rng.normal(0, 1, len(t))
    breath = np.convolve(breath, np.ones(30) / 30, mode="same") * 0.05
    env = np.minimum(1, t / 0.06) * np.clip((dur + 0.15 - t) / 0.18, 0, 1)
    return amp * (tone + breath) * env


def strings(notes, dur, amp):
    """Nappe de cordes : dents de scie adoucies, désaccord léger, entrée et sortie lentes."""
    t = t_of(dur + 0.6)
    out = np.zeros(len(t))
    for m in notes:
        for detune in (-0.06, 0.06):
            f = freq(m + detune)
            for n in range(1, 9):
                out += np.sin(2 * np.pi * f * n * t + n) / n ** 1.6
    env = np.minimum(1, t / 0.45) * np.clip((dur + 0.6 - t) / 0.6, 0, 1)
    return amp * out * env / len(notes)


def pizz(m, amp):
    """Contrebasse en pizzicato."""
    t = t_of(1.2)
    f = freq(m)
    tone = np.sin(2 * np.pi * f * t) + 0.3 * np.sin(2 * np.pi * 2 * f * t) * np.exp(-t * 6)
    return amp * tone * np.exp(-t * 3.5) * np.minimum(1, t / 0.005)


def brush(amp):
    """Balai sur caisse claire : souffle filtré, très court."""
    t = t_of(0.18)
    noise = rng.normal(0, 1, len(t))
    noise = noise - np.convolve(noise, np.ones(6) / 6, mode="same")
    return amp * noise * np.exp(-t * 28) * np.minimum(1, t / 0.004)


melody = [
    [(69, 1), (72, 1), (77, 1)], [(76, 1.5), (74, .5), (72, 1)], [(74, 1), (70, 1), (67, 1)], [(69, 2), (72, 1)],
    [(69, 1), (72, 1), (77, 1)], [(79, 1.5), (77, .5), (76, 1)], [(77, 1), (74, 1), (70, 1)], [(72, 3)],
    [(74, 1), (77, 1), (74, 1)], [(72, 1), (69, 1), (65, 1)], [(70, 1), (74, 1), (79, 1)], [(77, 1.5), (76, .5), (74, 1)],
    [(72, 1), (69, 1), (72, 1)], [(74, 1), (70, 1), (67, 1)], [(69, 1), (67, 1), (64, 1)], [(65, 3)],
]
chords = {'F': (53, 57, 60), 'C': (48, 55, 64), 'Bb': (46, 53, 62), 'Gm': (43, 50, 58), 'Dm': (50, 57, 65)}
roots = {'F': 41, 'C': 36, 'Bb': 34, 'Gm': 31, 'Dm': 38}
prog = ['F', 'C', 'Bb', 'F', 'F', 'C', 'Bb', 'C', 'Dm', 'F', 'Bb', 'Gm', 'F', 'Bb', 'C', 'F']

bars = len(melody)
total = int(SR * BAR * bars * 2)
left = np.zeros(total + SR * 4)
right = np.zeros(total + SR * 4)


def add(sig, at, pan=0.0):
    """Ajoute un son à l'instant [at] (secondes), placé dans l'espace stéréo (-1 gauche, 1 droite)."""
    i = int(at * SR)
    n = min(len(sig), len(left) - i)
    left[i:i + n] += sig[:n] * np.sqrt((1 - pan) / 2)
    right[i:i + n] += sig[:n] * np.sqrt((1 + pan) / 2)


def counter_line():
    """Contre-chant : une note des accords, la plus proche de la précédente, deux temps puis un."""
    line, prev = [], 84
    for name in prog:
        tones = sorted({c + 24 for c in chords[name]} | {c + 12 for c in chords[name]})
        first = min(tones, key=lambda x: abs(x - prev))
        second = min((x for x in tones if x != first), key=lambda x: abs(x - first))
        line.append([(first, 2), (second, 1)])
        prev = second
    return line


counter = counter_line()

for rnd in range(2):
    offset = rnd * bars * BAR
    for bar, notes in enumerate(melody):
        start = offset + bar * BAR
        name = prog[bar]
        b = start
        for m, d in notes:
            if rnd == 0:
                add(bell(m, d * BEAT, 0.30), b, pan=0.1)
            else:
                add(flute(m, d * BEAT, 0.20), b, pan=-0.15)
                add(bell(m + 12, d * BEAT, 0.07), b, pan=0.35)
            b += d * BEAT
        # Contrebasse : la fondamentale au premier temps, la quinte au troisième de temps en temps.
        add(pizz(roots[name], 0.30), start, pan=0.0)
        if bar % 2 == 1:
            add(pizz(roots[name] + 7, 0.18), start + 2 * BEAT, pan=0.0)
        if rnd == 0:
            add(strings(chords[name], BAR, 0.08), start, pan=-0.3)
            for k, m in enumerate(chords[name]):
                add(bell(m + 12, BEAT, 0.09), start + k * BEAT, pan=0.4)
        else:
            add(strings([c + 12 for c in chords[name]], BAR, 0.05), start, pan=0.3)
            for k in (1, 2):
                for m in chords[name][1:]:
                    add(celesta(m + 12, BEAT * 0.8, 0.07), start + k * BEAT, pan=0.45)
            c = start
            for m, d in counter[bar]:
                add(celesta(m, d * BEAT, 0.09), c, pan=-0.5)
                c += d * BEAT
            for k in range(3):
                add(brush(0.025 if k == 0 else 0.015), start + k * BEAT, pan=0.2)
            if bar in (3, 7, 11, 15):
                for j, m in enumerate((96, 100, 103)):
                    add(glock(m, 0.05), start + 2 * BEAT + j * BEAT / 3, pan=0.6 - j * 0.4)

# Réverbération douce, différente à gauche et à droite pour l'ampleur.
for ch, taps in ((left, [(0.083, .24), (0.131, .17), (0.197, .11), (0.29, .06)]),
                 (right, [(0.071, .24), (0.143, .17), (0.211, .11), (0.31, .06)])):
    src = ch.copy()
    for delay, g in taps:
        d = int(delay * SR)
        ch[d:] += g * src[:-d]

# Boucle sans couture : la queue de fin se superpose au début.
mix = []
for ch in (left, right):
    tail = ch[total:].copy()
    ch = ch[:total]
    ch[:len(tail)] += tail
    mix.append(ch)
peak = max(np.max(np.abs(c)) for c in mix)
stereo = np.stack([c / peak * 0.8 for c in mix], axis=1)
data = (stereo * 32767).astype(np.int16)
with wave.open('music_box.wav', 'wb') as w:
    w.setnchannels(2)
    w.setsampwidth(2)
    w.setframerate(SR)
    w.writeframes(data.tobytes())
print(len(data) / SR, "s")
