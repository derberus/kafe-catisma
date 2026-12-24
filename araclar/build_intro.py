# Açılış animasyonunun sesi, baştan sona burada hesaplanır (hazır kayıt yok). Zamanlar Menu.kt HIT / LOCK / BOOM ile aynı;
# Menu.kt animasyonun saatini bu sesin çaldığı yerden okur, o yüzden ikisi hep birlikte gider.
# Kullanım: python -P build_intro.py <res/raw>
import sys, subprocess, numpy as np
RAW = sys.argv[1]; SR = 44100; HIT = (.95, 1.2, 1.45, 1.7, 1.95); LOCK = .75; TURN = 2.15; BOOM = 2.7; T = 5.2; rng = np.random.default_rng(5)
m = np.zeros(int(T * SR)); t = np.arange(len(m)) / SR
def put(at, a, g=1.): i = int(at * SR); a = a[:len(m) - i]; m[i:i + len(a)] += a * g
def sure(s): return np.arange(int(s * SR)) / SR
def band(a, lo, hi): w = np.fft.rfft(a); f = np.fft.rfftfreq(len(a), 1 / SR); return np.fft.irfft(w * (f / lo) ** 2 / (1 + (f / lo) ** 2) / (1 + (f / hi) ** 4), len(a))
def gur(n): a = rng.normal(size=n); return a
# 0,15 – 0,75: nişangâh soldan kayarak gelir (hışırtı ekranla birlikte yükselir), yerine oturunca iki tık
u = sure(.62); f = 380 + 1500 * np.sin(np.pi * np.clip(u / .6, 0, 1)); g = np.sin(np.pi * np.clip(u / .62, 0, 1)) ** 2
w = band(gur(len(u)), 300, 3000); put(.13, w * g * (1 + .5 * np.sin(2 * np.pi * np.cumsum(f) / SR)), .20)
for at, fr, a in ((LOCK - .06, 2300, .16), (LOCK, 3100, .24)): v = sure(.06); put(at, (np.sin(2 * np.pi * fr * v) + .6 * np.sin(2 * np.pi * fr * 1.47 * v)) * np.exp(-v * 95), a)
# Her harf: çelik levhaya vuran balyoz. Beşi yükselen bir ezgi kurar (re, fa, sol, la, do)
def balyoz(f0, guc):
    v = sure(1.3); a = np.sin(2 * np.pi * (46 * v + 60 * (1 - np.exp(-v * 28)) / 28)) * np.exp(-v * 9) * 1.15
    a += band(gur(len(v)), 700, 7000) * np.exp(-v * 85) * .75
    for k, (o, d, q) in enumerate(((1, 5., .30), (1.503, 6.5, .20), (2.0, 7.5, .22), (2.756, 9., .20), (4.07, 13., .15), (5.404, 17., .12), (6.79, 23., .08))): a += np.sin(2 * np.pi * f0 * o * v + k) * np.exp(-v * d) * q
    return a * guc
for i, (at, n) in enumerate(zip(HIT, (146.8, 174.6, 196.0, 220.0, 261.6))): put(at, balyoz(n, .60 + .07 * i))
# 2,15 – 2,6: halka döner; dişli tıkırtısı hızlanır, altında yükselen gerilim
for k in range(9): v = sure(.03); put(TURN + .45 * (k / 9) ** .75, np.sin(2 * np.pi * (1500 + 130 * k) * v) * np.exp(-v * 190), .13 + .012 * k)
u = sure(BOOM - 2.0); k = u / u[-1]; ph = 2 * np.pi * np.cumsum(110 * 2 ** (2 * k)) / SR; put(2.0, (sum(np.sin(ph * q + q) / q for q in (1, 2.01, 3.02)) * .30 + band(gur(len(u)), 900, 6000) * .5) * k ** 2.6, .55)
i = int((BOOM - .045) * SR); m[i:int(BOOM * SR)] *= np.linspace(1, 0, int(BOOM * SR) - i)   # patlamadan önce bir soluk sessizlik
# 2,7: patlama ve GUNS OF: derin düşüş, gürültü, çelik ve geniş re minör akor
v = sure(2.4); put(BOOM, np.sin(2 * np.pi * (31 * v + 95 * (1 - np.exp(-v * 9)) / 9)) * np.exp(-v * 2.1), 1.25); put(BOOM, band(gur(len(v)), 90, 5200) * (np.exp(-v * 16) * 1.0 + np.exp(-v * 3.4) * .22), .95); put(BOOM, balyoz(146.8, .9))
for j, fr in enumerate((73.4, 110., 146.8, 174.6, 220., 293.7)):
    for d in (-.35, .35): x = ((fr + d) * v + j * .37) % 1 * 2 - 1; put(BOOM, band(x, 60, 900 + 900) * np.clip(v / .02, 0, 1) * np.exp(-v * 1.25), .095)
for d, g in ((.031, .22), (.047, .19), (.071, .15), (.113, .13), (.173, .10), (.251, .08), (.367, .06)): k = int(d * SR); m[k:] += band(m, 120, 3200)[:-k] * g   # salon yankısı
m = np.tanh(1.15 * m); n = int(.9 * SR); m[-n:] *= np.linspace(1, 0, n) ** 1.4; m[:200] *= np.linspace(0, 1, 200); m /= abs(m).max() / .95
subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 's16le', '-ar', str(SR), '-ac', '1', '-i', '-', '-c:a', 'libvorbis', '-q:a', '6', RAW + '/s_intro.ogg'], input=(m * 32767).astype('<i2').tobytes(), check=True); k = 2205
e = np.array([abs(m[i:i + k]).max() for i in range(0, len(m), k)]); print(' '.join(f'{i * .05:.2f}:{x:.2f}' for i, x in enumerate(e)))
