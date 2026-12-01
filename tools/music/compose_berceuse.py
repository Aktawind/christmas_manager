# « Berceuse au coin du feu » (composition originale) : en 6/8, harpe, célesta, cordes et flûte.
# Trois tours : le célesta, puis la flûte à l'octave, puis la harpe seule qui s'endort ; la fin s'éteint sous le début.
# Usage : python3 compose_berceuse.py && ffmpeg -y -i lullaby.wav -c:a libvorbis -q:a 3 music_lullaby.ogg
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from instruments import Mix, celesta, flute, glock, harp, pizz, strings  # noqa: E402

EIGHTH = 60 / 150  # la croche ; la noire pointée bat à 50
BAR = 6 * EIGHTH

melody = [
    [(71, 3), (69, 1), (67, 2)], [(76, 3), (74, 2), (71, 1)], [(72, 2), (71, 1), (69, 3)], [(69, 3), (66, 3)],
    [(71, 3), (74, 2), (71, 1)], [(79, 3), (78, 2), (76, 1)], [(76, 2), (74, 1), (72, 2), (69, 1)], [(74, 6)],
    [(74, 3), (71, 2), (67, 1)], [(75, 3), (78, 2), (75, 1)], [(76, 3), (79, 2), (76, 1)], [(72, 3), (76, 2), (72, 1)],
    [(71, 2), (74, 1), (79, 3)], [(78, 2), (76, 1), (74, 2), (72, 1)], [(69, 3), (72, 2), (66, 1)], [(67, 6)],
]
chords = {
    'G': (43, 50, 55, 59), 'Em': (40, 47, 52, 55), 'C': (36, 43, 48, 52), 'D': (38, 45, 50, 54),
    'Am': (45, 52, 57, 60), 'B7': (47, 51, 54, 57), 'D7': (38, 45, 48, 54),
}
prog = ['G', 'Em', 'C', 'D', 'G', 'Em', 'Am', 'D', 'G', 'B7', 'Em', 'C', 'G', 'D', 'D7', 'G']

rounds = 3
bars = len(melody)
mix = Mix(BAR * bars * rounds)
for rnd in range(rounds):
    for bar, notes in enumerate(melody):
        start = (rnd * bars + bar) * BAR
        name = prog[bar]
        root, fifth, octave, third = chords[name]
        last = rnd == rounds - 1 and bar == bars - 1
        soft = 1.0 if rnd < rounds - 1 else max(0.5, 1 - max(0, bar - 11) * 0.12)
        # La harpe égrène l'accord, croche par croche.
        for k, m in enumerate((root + 12, fifth + 12, third + 12, octave + 12, third + 12, fifth + 12)):
            mix.add(harp(m, 0.11 * soft), start + k * EIGHTH, pan=-0.35 + 0.12 * k)
        mix.add(pizz(root, 0.22 * soft, length=2.0), start, pan=0.0)
        mix.add(strings((root + 12, third + 12, fifth + 12), BAR * (3 if last else 1), 0.06 * soft), start, pan=0.25)
        b = start
        for m, d in notes:
            hold = d * EIGHTH + (2 * BAR if last else 0)
            if rnd == 0:
                mix.add(celesta(m, hold, 0.34), b, pan=0.1)
            elif rnd == 1:
                mix.add(flute(m + 12, hold, 0.11), b, pan=-0.15)
                mix.add(celesta(m, hold, 0.12), b, pan=0.3)
            else:
                mix.add(harp(m + 12, 0.26 * soft, length=hold + 1.2), b, pan=0.05)
                mix.add(celesta(m + 12, hold, 0.05 * soft), b, pan=0.4)
            b += d * EIGHTH
        if bar in (7, 15):
            for j, m in enumerate((91, 95, 98)):
                mix.add(glock(m, 0.035 * soft), start + (3 + j) * EIGHTH, pan=0.6 - j * 0.4)
mix.write('lullaby.wav', fade_in_seconds=2 * BAR)
