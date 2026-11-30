# Petite valse façon boîte à musique (composition originale), en boucle.
import numpy as np, wave
SR = 44100
BEAT = 60 / 84
def freq(m): return 440 * 2 ** ((m - 69) / 12)
def bell(m, dur, amp):
    t = np.arange(int(SR * (dur + 1.6))) / SR
    f = freq(m)
    tone = (np.sin(2*np.pi*f*t) + 0.35*np.sin(2*np.pi*2*f*t)*np.exp(-t*4) + 0.12*np.sin(2*np.pi*3.01*f*t)*np.exp(-t*6)
            + 0.05*np.sin(2*np.pi*4.2*f*t)*np.exp(-t*9))
    env = np.exp(-t * 2.6) * np.minimum(1, t / 0.004)
    return amp * tone * env
melody = [
    [(69,1),(72,1),(77,1)], [(76,1.5),(74,.5),(72,1)], [(74,1),(70,1),(67,1)], [(69,2),(72,1)],
    [(69,1),(72,1),(77,1)], [(79,1.5),(77,.5),(76,1)], [(77,1),(74,1),(70,1)], [(72,3)],
    [(74,1),(77,1),(74,1)], [(72,1),(69,1),(65,1)], [(70,1),(74,1),(79,1)], [(77,1.5),(76,.5),(74,1)],
    [(72,1),(69,1),(72,1)], [(74,1),(70,1),(67,1)], [(69,1),(67,1),(64,1)], [(65,3)],
]
chords = {'F':(53,57,60),'C':(48,55,64),'Bb':(46,53,62),'Gm':(43,50,58),'Dm':(50,57,65)}
prog = ['F','C','Bb','F','F','C','Bb','C','Dm','F','Bb','Gm','F','Bb','C','F']
total = int(SR * BEAT * 3 * len(melody))
out = np.zeros(total + SR * 3)
pos = 0.0
for bar, notes in enumerate(melody):
    start = bar * 3 * BEAT
    b = start
    for m, d in notes:
        s = bell(m, d*BEAT, 0.32); i = int(b*SR); out[i:i+len(s)] += s; b += d*BEAT
    for k, m in enumerate(chords[prog[bar]]):
        s = bell(m + 12, BEAT, 0.12); i = int((start + k*BEAT)*SR); out[i:i+len(s)] += s
# Petite réverbération douce.
for delay, g in [(0.083, .25), (0.127, .18), (0.191, .12)]:
    d = int(delay*SR); out[d:] += g * out[:-d]
# Boucle sans couture : la queue de fin se superpose au début.
tail = out[total:]
out = out[:total]
out[:len(tail)] += tail
out = out / np.max(np.abs(out)) * 0.8
data = (out * 32767).astype(np.int16)
with wave.open('music_box.wav', 'wb') as w:
    w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR); w.writeframes(data.tobytes())
print(len(data)/SR, "s")
