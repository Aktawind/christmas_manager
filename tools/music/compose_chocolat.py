# « Chocolat chaud » (composition originale) : petit air de piano un peu jazzy, en fa, swing doux.
# Forme AABA, deux fois : le piano, puis le vibraphone ; contrebasse qui marche, piano électrique, balais.
# Usage : python3 compose_chocolat.py && ffmpeg -y -i cocoa.wav -c:a libvorbis -q:a 3 music_cocoa.ogg
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from instruments import Mix, brush, piano, pizz, rhodes, vibes  # noqa: E402

BEAT = 60 / 92
SWING = 2 / 3  # la croche « en l'air » arrive aux deux tiers du temps


def at(beat):
    """Le swing : une croche sur le temps et une croche décalée."""
    whole = int(beat)
    frac = beat - whole
    return (whole + (SWING if abs(frac - 0.5) < 1e-6 else frac)) * BEAT


chords = {
    'Fmaj7': (41, (57, 60, 64)), 'D7': (38, (54, 57, 60)), 'Gm7': (43, (58, 62, 65)), 'C7': (36, (52, 55, 58)),
    'Am7': (45, (55, 60, 64)), 'F6': (41, (57, 60, 62)), 'Bbmaj7': (46, (57, 62, 65)), 'Bbm6': (46, (55, 61, 65)),
}
A = [['Fmaj7'], ['D7'], ['Gm7'], ['C7'], ['Am7', 'D7'], ['Gm7', 'C7'], ['F6', 'D7'], ['Gm7', 'C7']]
B = [['Bbmaj7'], ['Bbm6'], ['Am7'], ['D7'], ['Gm7'], ['C7'], ['Fmaj7'], ['Gm7', 'C7']]
mel_a = [
    [(69, 1), (72, 1), (76, 1.5), (74, .5)], [(72, 2), (69, 1), (66, 1)], [(67, 1), (70, 1), (74, 1.5), (72, .5)],
    [(70, 2), (67, 1), (64, 1)], [(69, 1), (72, .5), (76, .5), (74, 1), (72, 1)], [(70, 1), (74, .5), (77, .5), (76, 1), (74, 1)],
    [(72, 1.5), (69, .5), (74, 1), (72, 1)], [(70, 1), (69, 1), (67, 2)],
]
mel_a_end = mel_a[:7] + [[(67, 1), (69, 1), (65, 2)]]
mel_b = [
    [(74, 1), (77, 1), (81, 2)], [(79, 1), (77, 1), (73, 2)], [(72, 1), (76, 1), (79, 2)], [(78, 1.5), (76, .5), (74, 2)],
    [(70, 1), (74, 1), (77, 1.5), (76, .5)], [(76, 1), (74, 1), (72, 1), (70, 1)], [(69, 1), (72, 1), (76, 2)],
    [(74, 1), (72, 1), (70, 1), (67, 1)],
]
form = [(A, mel_a), (A, mel_a_end), (B, mel_b), (A, mel_a_end)]
bars = sum(len(c) for c, _ in form)
choruses = 2
mix = Mix(bars * 4 * BEAT * choruses)

for chorus in range(choruses):
    bar_index = chorus * bars
    for section, (progression, melody) in enumerate(form):
        for b, names in enumerate(progression):
            start_beat = bar_index * 4
            last = chorus == choruses - 1 and section == len(form) - 1 and b == len(progression) - 1
            soft = 1.0 if not (chorus == choruses - 1 and section == len(form) - 1) else max(0.5, 1 - b * 0.07)
            # Les accords : un ou deux par mesure.
            per = 4 / len(names)
            for k, name in enumerate(names):
                root, shell = chords[name]
                beat = start_beat + k * per
                # Le piano électrique « répond » sur le 2 et le 4 un peu en l'air.
                for hit in ([1.5, 3.5] if per == 4 else [1.5]):
                    if hit < per:
                        for m in shell:
                            mix.add(rhodes(m, 0.6, 0.05 * soft), at(beat + hit), pan=0.35)
                # La contrebasse marche : fondamentale, tierce ou quinte, puis une note d'approche.
                nxt = progression[b + 1][0] if b + 1 < len(progression) else names[0]
                next_root = chords[names[k + 1]][0] if k + 1 < len(names) else chords[nxt][0]
                walk = [root, root + 4 if name in ('Fmaj7', 'F6', 'Bbmaj7', 'D7', 'C7') else root + 3, root + 7, next_root - 1]
                for q in range(int(per)):
                    mix.add(pizz(walk[q if per == 4 else (0, 2)[q]], 0.26 * soft, length=0.9), (beat + q) * BEAT, pan=-0.05)
                if last:
                    for m in shell:
                        mix.add(rhodes(m, 4 * BEAT, 0.06), beat * BEAT, pan=0.35)
            # Les balais : un souffle continu, et le 2 et le 4.
            for q in range(4):
                mix.add(brush(0.007 * soft, length=0.35, decay=9), at(start_beat + q), pan=0.25)
                if q % 2 == 1:
                    mix.add(brush(0.02 * soft), at(start_beat + q), pan=0.3)
                mix.add(brush(0.006 * soft), at(start_beat + q + 0.5), pan=0.2)
            # La mélodie : au piano le premier tour, au vibraphone le second.
            beat = start_beat
            for m, d in melody[b]:
                hold = d * BEAT + (3 * BEAT if last else 0)
                if chorus == 0:
                    mix.add(piano(m, hold, 0.26), at(beat), pan=-0.1)
                else:
                    mix.add(vibes(m + 12, hold, 0.16 * soft), at(beat), pan=-0.2)
                    mix.add(piano(m, hold, 0.08 * soft), at(beat), pan=0.1)
                beat += d
            bar_index += 1
mix.write('cocoa.wav', fade_in_seconds=4 * BEAT)
