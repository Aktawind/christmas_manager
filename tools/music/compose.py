# Petite valse de Noël (composition originale), en boucle, en stéréo (environ 2 min 20).
# Quatre parties, pour ne pas lasser :
#   A1 : boîte à musique, nappe de cordes douce, contrebasse en pizzicato.
#   A2 : flûte (la mélodie), contre-chant au célesta, valse « oum-pa-pa », balais légers,
#        quelques étincelles de glockenspiel.
#   B  : un pont en ré mineur, au célesta et à la boîte à musique, la flûte en notes tenues.
#   A3 : la mélodie en berceuse, de plus en plus douce ; la dernière note et les cordes se
#        prolongent sous le début de A1 : la boucle repart sans à-coup.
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
chords = {
    'F': (53, 57, 60), 'C': (48, 55, 64), 'Bb': (46, 53, 62), 'Gm': (43, 50, 58), 'Dm': (50, 57, 65),
    'A': (45, 52, 61),
}
roots = {'F': 41, 'C': 36, 'Bb': 34, 'Gm': 31, 'Dm': 38, 'A': 33}
prog = ['F', 'C', 'Bb', 'F', 'F', 'C', 'Bb', 'C', 'Dm', 'F', 'Bb', 'Gm', 'F', 'Bb', 'C', 'F']

# Le pont (B), en ré mineur, qui revient vers fa majeur.
bridge = [
    [(74, 1.5), (72, .5), (69, 1)], [(70, 2), (74, 1)], [(72, 1), (69, 1), (65, 1)], [(67, 3)],
    [(69, 1), (74, 1), (77, 1)], [(79, 1.5), (77, .5), (74, 1)], [(76, 1), (73, 1), (69, 1)], [(73, 3)],
    [(74, 1), (77, 1), (74, 1)], [(72, 1.5), (69, .5), (72, 1)], [(70, 1), (74, 1), (79, 1)], [(76, 2), (72, 1)],
    [(77, 1), (74, 1), (69, 1)], [(70, 1), (74, 1), (77, 1)], [(76, 1.5), (74, .5), (72, 1)], [(72, 2), (67, 1)],
]
bridge_prog = ['Dm', 'Bb', 'F', 'C', 'Dm', 'Gm', 'A', 'A', 'Bb', 'F', 'Gm', 'C', 'Dm', 'Bb', 'C', 'C']

sections = [(melody, prog, 'box'), (melody, prog, 'flute'), (bridge, bridge_prog, 'bridge'), (melody, prog, 'lullaby')]
bars = len(melody)
total = int(SR * BAR * bars * len(sections))
left = np.zeros(total + SR * 8)
right = np.zeros(total + SR * 8)


def add(sig, at, pan=0.0):
    """Ajoute un son à l'instant [at] (secondes), placé dans l'espace stéréo (-1 gauche, 1 droite)."""
    i = int(at * SR)
    n = min(len(sig), len(left) - i)
    left[i:i + n] += sig[:n] * np.sqrt((1 - pan) / 2)
    right[i:i + n] += sig[:n] * np.sqrt((1 + pan) / 2)


def counter_line(progression):
    """Contre-chant : une note des accords, la plus proche de la précédente, deux temps puis un."""
    line, prev = [], 84
    for name in progression:
        tones = sorted({c + 24 for c in chords[name]} | {c + 12 for c in chords[name]})
        first = min(tones, key=lambda x: abs(x - prev))
        second = min((x for x in tones if x != first), key=lambda x: abs(x - first))
        line.append([(first, 2), (second, 1)])
        prev = second
    return line


for index, (tune, progression, style) in enumerate(sections):
    offset = index * bars * BAR
    counter = counter_line(progression)
    for bar, notes in enumerate(tune):
        start = offset + bar * BAR
        name = progression[bar]
        last = style == 'lullaby' and bar == bars - 1
        # Berceuse : de plus en plus doux sur les quatre dernières mesures.
        soft = 1.0 if style != 'lullaby' else max(0.45, 1 - max(0, bar - 11) * 0.13)
        b = start
        for m, d in notes:
            hold = d * BEAT + (2 * BAR if last else 0)
            if style == 'box':
                add(bell(m, hold, 0.30), b, pan=0.1)
            elif style == 'flute':
                add(flute(m, hold, 0.20), b, pan=-0.15)
                add(bell(m + 12, hold, 0.07), b, pan=0.35)
            elif style == 'bridge':
                add(celesta(m, hold, 0.22), b, pan=-0.1)
                add(bell(m + 12, hold, 0.08), b, pan=0.3)
            else:
                add(bell(m, hold, 0.24 * soft), b, pan=0.1)
                add(flute(m + 12, hold, 0.06 * soft), b, pan=-0.3)
            b += d * BEAT
        # Contrebasse : la fondamentale au premier temps, la quinte au troisième de temps en temps.
        add(pizz(roots[name], 0.30 * soft), start, pan=0.0)
        if bar % 2 == 1 and not last:
            add(pizz(roots[name] + 7, 0.18 * soft), start + 2 * BEAT, pan=0.0)
        # La nappe de cordes ; la toute dernière se prolonge sous le début de la boucle.
        pad = BAR * (3 if last else 1)
        if style == 'box':
            add(strings(chords[name], pad, 0.08), start, pan=-0.3)
            for k, m in enumerate(chords[name]):
                add(bell(m + 12, BEAT, 0.09), start + k * BEAT, pan=0.4)
        elif style == 'flute':
            add(strings([c + 12 for c in chords[name]], pad, 0.05), start, pan=0.3)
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
        elif style == 'bridge':
            add(strings(chords[name], pad, 0.09), start, pan=-0.2)
            # La flûte tient une note du contre-chant, une mesure sur deux.
            if bar % 2 == 0:
                add(flute(counter[bar][0][0] - 12, 2 * BAR - 0.2, 0.08), start, pan=-0.45)
            for k in (1, 2):
                add(celesta(chords[name][2] + 12, BEAT * 0.8, 0.05), start + k * BEAT, pan=0.5)
        else:
            add(strings(chords[name], pad, 0.07 * soft), start, pan=-0.2)
            add(celesta(chords[name][1] + 24, BEAT, 0.04 * soft), start + BEAT, pan=0.5)
            if last:
                add(glock(89, 0.04), start + BEAT, pan=0.6)

# Réverbération douce, différente à gauche et à droite pour l'ampleur.
for ch, taps in ((left, [(0.083, .24), (0.131, .17), (0.197, .11), (0.29, .06)]),
                 (right, [(0.071, .24), (0.143, .17), (0.211, .11), (0.31, .06)])):
    src = ch.copy()
    for delay, g in taps:
        d = int(delay * SR)
        ch[d:] += g * src[:-d]

# Boucle sans couture : la fin (dernière note, cordes, réverbération) se superpose au début.
mix = []
for ch in (left, right):
    tail = ch[total:].copy()
    ch = ch[:total]
    # Le début monte doucement pendant deux mesures, pendant que la fin s'éteint dessous.
    ramp = int(2 * BAR * SR)
    ch[:ramp] *= 0.3 + 0.7 * np.sin(np.linspace(0, np.pi / 2, ramp)) ** 2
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
