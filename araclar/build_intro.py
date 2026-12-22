# Açılış animasyonunun sesi: beş atış (N E X U S), kurma kolu, büyük patlama ve derin uğultu. Zamanlar Menu.kt HIT / BOOM ile aynı.
# Kullanım: python -P build_intro.py <res/raw>
import sys, subprocess, numpy as np
RAW = sys.argv[1]; SR = 44100; HIT = (.95, 1.2, 1.45, 1.7, 1.95); BOLT = (2.2, 2.42); BOOM = 2.7; T = 5.2; rng = np.random.default_rng(2)
def rd(p, k=1.): a = np.frombuffer(subprocess.run(['ffmpeg', '-v', 'error', '-i', p, '-ac', '1', '-ar', str(SR), '-f', 's16le', '-'], check=True, capture_output=True).stdout, '<i2') / 32768.; a = a / abs(a).max(); return np.interp(np.arange(0, len(a) - 1, k), np.arange(len(a)), a)
m = np.zeros(int(T * SR)); t = np.arange(len(m)) / SR
def put(at, a, g): i = int(at * SR); a = a[:len(m) - i]; m[i:i + len(a)] += a * g
def low(a, f): w = np.fft.rfft(a); fr = np.fft.rfftfreq(len(a), 1 / SR); return np.fft.irfft(w / (1 + (fr / f) ** 4), len(a))
drone = sum(np.sin(2 * np.pi * f * t + p) * g for f, p, g in ((41.2, 0, .6), (55, 1, .45), (82.4, 2, .35), (110.4, .5, .16), (164.8, .2, .08))) * (1 + .25 * np.sin(2 * np.pi * .7 * t)) + low(rng.normal(size=len(m)), 260) * 1.5
m += drone * np.interp(t, (0, .9, 2.0, 2.65, 2.75, 3.4, T), (0, .16, .24, .05, .34, .22, 0))
rise = low(rng.normal(size=len(m)), 2600); m += rise * np.interp(t, (0, 2.1, 2.66, 2.7, T), (0, 0, .20, 0, 0))
for i, (at, n) in enumerate(zip(HIT, ('s_rifle_1', 's_rifle_2', 's_rifle_3', 's_rifle_1', 's_rifle_2'))): put(at, rd(f'{RAW}/{n}.ogg', .96 + .02 * i), .52); put(at, rd(f'{RAW}/s_bolt_close.ogg', 1.3), .18)
put(BOLT[0], rd(RAW + '/s_bolt_open.ogg'), .55); put(BOLT[1], rd(RAW + '/s_bolt_close.ogg'), .55)
put(BOOM, rd(RAW + '/s_sniper_1.ogg', .86), .95); put(BOOM, rd(RAW + '/s_shotgun_1.ogg', .7), .45)
u = np.arange(int(1.9 * SR)) / SR; put(BOOM, np.sin(2 * np.pi * (34 * u + 26 * (1 - np.exp(-u * 7)) / 7 * 1.5)) * np.exp(-u * 2.3), .85)
for at, g in ((.32, .10), (.5, .10), (.68, .12), (.86, .2)): v = np.arange(int(.04 * SR)) / SR; put(at, np.sin(2 * np.pi * 1900 * v) * np.exp(-v * 120), g)
for d, g in ((.11, .20), (.19, .15), (.31, .10), (.47, .06)): k = int(d * SR); m[k:] += low(m, 1800)[:-k] * g
m = np.tanh(1.25 * m); n = int(.7 * SR); m[-n:] *= np.linspace(1, 0, n) ** 1.5; m /= abs(m).max() / .93
subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 's16le', '-ar', str(SR), '-ac', '1', '-i', '-', '-c:a', 'libvorbis', '-q:a', '5', RAW + '/s_intro.ogg'], input=(m * 32767).astype('<i2').tobytes(), check=True); k = 4410; print(''.join(str(min(9, int(abs(m[i:i + k]).max() * 10))) for i in range(0, len(m), k)))
