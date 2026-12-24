# Lobi müziği: özgün, telifsiz (tamamı burada üretilir). Karanlık, ağır, tedirgin edici; dikişsiz döner.
# Kullanım: python -P araclar/build_lobi.py   ->  res/raw/m_lobi.ogg
import os, subprocess
import numpy as np
from scipy.signal import butter, sosfilt, fftconvolve
SR = 44100; BAR = 4.0; T = 16 * BAR; N = int(T * SR); rng = np.random.default_rng(13)
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'app', 'src', 'main', 'res', 'raw', 'm_lobi.ogg')

def f(a, lo=None, hi=None, o=2):
    if lo: a = sosfilt(butter(o, lo, 'hp', fs=SR, output='sos'), a)
    if hi: a = sosfilt(butter(o, hi, 'lp', fs=SR, output='sos'), a)
    return a
def tm(d): return np.arange(int(d * SR)) / SR
def noise(n): return rng.normal(size=n)
hz = lambda m: 440 * 2 ** ((m - 69) / 12)
def bus(): return np.zeros((2, N))
def put(b, at, a, g=1., p=0.):
    # Sondan taşan ses başa sarılır: döngüde kesinti olmaz
    i = (int(at * SR) + np.arange(len(a))) % N
    np.add.at(b[0], i, a * g * np.sqrt((1 - p) / 2) * 1.414)
    np.add.at(b[1], i, a * g * np.sqrt((1 + p) / 2) * 1.414)
def saw(fr, t, det, n): return sum(2 * ((fr * (1 + det * (k - (n - 1) / 2) / n * 2) * t + rng.random()) % 1) - 1 for k in range(n)) / n
def strings(m, L, a, r, cut):
    t = tm(L); vib = 1 + .0035 * np.sin(2 * np.pi * (4.7 + rng.random()) * t + rng.random() * 6)
    p = np.cumsum(hz(m) * vib) / SR
    w = sum(2 * ((p * (1 + .004 * (k - 2)) + rng.random()) % 1) - 1 for k in range(5)) / 5
    return f(w, 90, cut) * np.interp(t, (0, a, L - r, L), (0, 1, .85, 0))

LOW, STR, HIT, AIR = bus(), bus(), bus(), bus()
n = np.arange(N) / SR
# Sürekli uğultu: frekanslar tam sayıda dalga yapar, döngüde birleşir
per = lambda fr: round(fr * T) / T
for fr, g in ((36.71, .55), (36.95, .35), (55.0, .22), (73.42, .16), (77.78, .07)):
    s = np.sin(2 * np.pi * per(fr) * n) * (1 + .25 * np.sin(2 * np.pi * n * round(T / 11) / T + fr)); LOW += s * g
# Koro gibi karanlık akorlar: re minör - si bemol - sol minör - la (yarım ses gerilimi)
CH = [(38, 50, 57, 65), (34, 50, 58, 65), (31, 50, 55, 58), (33, 49, 52, 58)]
for b in range(16):
    ch = CH[(b // 2) % 4]
    if b % 2: continue
    for j, m in enumerate(ch):
        put(STR, b * BAR, strings(m, 2 * BAR + 1.6, 1.6, 2.4, 520 + 260 * (b >= 8) + 90 * j), .30 - .035 * j, (j - 1.5) * .45)
# Kalp atışı
def heart():
    t = tm(.7); g = lambda d, k: np.where(t > d, np.sin(2 * np.pi * (44 * (t - d) + 3 * (1 - np.exp(-np.maximum(t - d, 0) * 30)))) * np.exp(-np.maximum(t - d, 0) * 15), 0) * k
    return np.tanh(1.8 * (g(0, 1) + g(.2, .7)))
for b in range(16):
    for q in (0, 2): put(HIT, b * BAR + q, heart(), .62 if b < 8 else .75)
# Uzak dev davul ve metal
def drum(L=3.2):
    t = tm(L); return np.tanh(1.7 * (np.sin(2 * np.pi * (33 * t + 1.9 * (1 - np.exp(-t * 14)))) * np.exp(-t * 1.9) + .4 * f(noise(len(t)), None, 420) * np.exp(-t * 7)))
def metal(b0):
    t = tm(5); return sum(np.sin(2 * np.pi * b0 * r * t + rng.random() * 6) * np.exp(-t * d) * g for r, d, g in ((1, .7, 1), (1.483, .9, .7), (2.09, 1.3, .55), (2.76, 1.8, .4), (3.91, 2.8, .3), (5.43, 4, .2)))
for b in range(0, 16, 2): put(HIT, b * BAR, drum(), .85 if b % 4 == 0 else .55)
for b in (6, 8, 14): put(HIT, b * BAR + 3, drum(1.6), .45); put(HIT, b * BAR + 3.5, drum(1.6), .6)
for at, fr, g, p in ((7.5, 146, .13, -.6), (23, 123, .15, .6), (38.2, 164, .13, -.5), (54.5, 110, .17, .4)): put(AIR, at, metal(fr), g, p)
# Saat gibi gergin yaylı: ikinci yarıda gelir
for i in range(64):
    at = 32 + i * .5; m = CH[(int(at / BAR) // 2) % 4][0] + 24 + (0, 0, 1, 0)[i % 4]; t = tm(.42)
    put(STR, at, f(saw(hz(m), t, .008, 3), 150, 1500) * np.exp(-t * 11), .30 * (.35 + .65 * min(1, i / 32)), (-1) ** i * .4)
# Ezgi: yalnız ve uzak
MEL = [(16, 62, 2), (18, 65, 2), (20, 64, 3), (24, 58, 2), (26, 57, 5), (40, 74, 3), (43, 73, 1), (44, 70, 3.5), (48, 69, 2), (50, 70, 2), (52, 67, 3), (56, 64, 3), (59, 61, 4)]
for at, m, L in MEL:
    t = tm(L + 1.6); v = 1 + .005 * np.sin(2 * np.pi * 4.9 * t) * np.clip(t, 0, 1); p = np.cumsum(hz(m) * v) / SR
    w = sum(np.sin(2 * np.pi * p * h) / h ** 1.7 for h in range(1, 7)) + .22 * f(noise(len(t)), 500, 1800)
    put(AIR, at, w * np.interp(t, (0, .5, L, L + 1.6), (0, 1, .7, 0)), .115, .15)
# Tüyler ürperten kayan tiz yaylı kümesi ve ters nefes
for at, m, L, g in ((12, 81, 5, .05), (28, 82, 4, .07), (45, 81, 5, .06), (59, 83, 5, .085)):
    t = tm(L); e = np.interp(t, (0, L * .85, L), (0, 1, 0)) ** 2
    for k in range(5): p = np.cumsum(hz(m + k * .55) * 2 ** (t / L * (k - 2) * .05)) / SR; put(AIR, at, f(2 * ((p + rng.random()) % 1) - 1, 700, 4200) * e, g, (k - 2) * .4)
    put(AIR, at, f(noise(len(t)), 300, 2600) * e, g * 1.6)
# Rüzgâr
t = tm(T + 4); w = f(noise(len(t)), 220, 1100) * (.55 + .45 * np.sin(2 * np.pi * t / 16)); w *= np.interp(t, (0, 4, T, T + 4), (0, 1, 1, 0)); put(AIR, 0, w, .035)

def hall(b, L, mix, hi):
    k = int(L * SR); e = np.exp(-np.arange(k) / SR * 6.9 / L); o = []
    for c in (0, 1):
        ir = f(noise(k) * e, 160, hi); ir /= np.sqrt((ir ** 2).sum()); x = fftconvolve(np.concatenate([b[c][-k:], b[c]]), ir)[k:k + N]; o.append(b[c] + mix * x)
    return np.stack(o)
m = LOW * .42 + hall(STR, 3.6, .75, 3600) * .95 + hall(HIT, 2.8, .30, 2200) * .85 + hall(AIR, 4.5, 1.1, 4200)
# Telefon hoparlörü 100 Hz altını veremez: bas, üst titreşimleriyle de duyulur
lo = np.stack([f(np.concatenate([c[-SR:], c]), None, 110)[SR:] for c in m]); m = m + .55 * np.stack([f(np.tanh(4 * c / abs(lo).max()), 120, 420) for c in lo]) * np.sqrt((lo ** 2).mean()) * 1.6
m = m / np.percentile(abs(m), 99.8) * .72; m = np.tanh(m); m *= .82 / abs(m).max()
subprocess.run(['ffmpeg', '-y', '-v', 'error', '-f', 'f32le', '-ar', str(SR), '-ac', '2', '-i', '-', '-c:a', 'libvorbis', '-q:a', '3', OUT], input=m.T.astype('<f4').tobytes(), check=True)
r = [round(float(np.sqrt((m[:, int(i * SR):int((i + 4) * SR)] ** 2).mean())), 3) for i in range(0, 64, 4)]
print('boyut', os.path.getsize(OUT), 'guc', r, 'dikis', round(float(abs(m[:, 0] - m[:, -1]).max()), 4), 'tepe', round(float(abs(m).max()), 2))
