# Açılış animasyonunun sesi: karanlık savaş. Baştan sona burada hesaplanır (hazır kayıt yok). Zamanlar Menu.kt HIT / LOCK / BOOM ile aynı;
# Menu.kt animasyonun saatini bu sesin çaldığı yerden okur, o yüzden ikisi hep birlikte gider.
# Kullanım: python -P build_intro.py <res/raw>
import sys, subprocess, numpy as np
RAW = sys.argv[1]; SR = 44100; HIT = (.95, 1.2, 1.45, 1.7, 1.95); LOCK = .75; TURN = 2.15; BOOM = 2.7; T = 5.2; rng = np.random.default_rng(11)
N = int(T * SR); m = np.zeros(N); yer = np.zeros(N)   # yer: vuruşlar gelince geri çekilen alt katman
def sure(s): return np.arange(int(s * SR)) / SR
def put(at, a, g=1., o=None): o = m if o is None else o; i = int(at * SR); a = a[:N - i]; o[i:i + len(a)] += a * g
def band(a, lo, hi): w = np.fft.rfft(a); f = np.fft.rfftfreq(len(a), 1 / SR); return np.fft.irfft(w * (f / lo) ** 2 / (1 + (f / lo) ** 2) / (1 + (f / hi) ** 4), len(a))
def bir(a): return a / (np.abs(a).max() + 1e-9)
def gur(n): return rng.normal(size=n)
def testere(f, v, p=0.): return ((f * v + p) % 1) * 2 - 1
def ez(a, k): return np.tanh(k * a) / np.tanh(k)
def boru(v, f, kir, ust):   # savaş borusu: bozulmuş alçak testereler, aralarında uğursuz yarım ses ve üçlü ton
    a = sum(testere(f * q * (1 + d), v, j * .31) * g for j, (q, d, g) in enumerate(((1, 0, 1), (1, .006, .9), (1, -.007, .9), (.5, 0, .8), (1.414, .003, .55), (2, -.004, .5), (2.12, .002, .35))))
    return bir(band(ez(bir(a), kir), 45, ust))
# 0 – 0,95: yerin altından gelen uğultu, uzak top sesleri, kabaran soluk; nişangâh yerine sürgü sesiyle oturur
v = sure(2.7); g = np.clip(v / 1.1, 0, 1) ** 1.6 * (.55 + .45 * np.clip((v - .9) / 1.7, 0, 1)); put(0, boru(v, 36.7, 3., 420) * g * (.8 + .2 * np.sin(2 * np.pi * 5.5 * v)), .36, yer); put(0, bir(band(gur(len(v)), 50, 260)) * g, .22, yer)
for at, q in ((.04, .55), (.40, .42)): v = sure(.9); put(at, bir(band(gur(len(v)), 60, 420)) * np.exp(-v * 7) * np.clip(v / .012, 0, 1) + .8 * np.sin(2 * np.pi * (52 * v + 1.2 * (1 - np.exp(-v * 25)))) * np.exp(-v * 6), q)
v = sure(LOCK - .15); put(.15, bir(band(gur(len(v)), 260, 2300)) * (v / v[-1]) ** 3, .34)
def surgu(at, g):   # sürgü çekme: iki sert metal vuruşu
    for dt, lo, hi, d in ((0, 700, 3200, 90), (.055, 450, 2400, 60)): u = sure(.16); put(at + dt, bir(band(gur(len(u)), lo, hi)) * np.exp(-u * d) + .5 * sum(np.sin(2 * np.pi * f * u + f) for f in (612, 1043, 1687)) / 3 * np.exp(-u * 42), g)
surgu(LOCK - .055, .60)
# Her harf: ağır silah patlaması + çelik kapı darbesi + kısa boru. Beşi giderek ağırlaşır
def vurus(guc, f, uzun=.55):
    u = sure(uzun + .5); a = 1.25 * np.sin(2 * np.pi * (43 * u + 140 * (1 - np.exp(-u * 42)) / 42)) * np.exp(-u * 8.5)
    a += bir(band(gur(len(u)), 160, 5200)) * (np.exp(-u * 70) * 1.25 + np.exp(-u * 15) * .42)
    a += sum(np.sin(2 * np.pi * h * u * (1 - .015 * np.exp(-u * 9)) + h) * np.exp(-u * d) * q for h, d, q in ((87, 6, .34), (131, 8, .30), (203, 10, .26), (317, 13, .20), (489, 18, .15), (771, 26, .10)))
    a += boru(u, f, 6., 1100) * np.exp(-u / uzun * 2.4) * np.clip(u / .008, 0, 1) * .62
    return ez(a / 2.1, 2.6) * guc
for i, (at, f) in enumerate(zip(HIT, (55., 55., 51.9, 51.9, 49.))): put(at, vurus(.74 + .055 * i, f))
# 2,15 – 2,65: halka dönerken alçaktan tırmanan siren ve hızlanan kalp / makineli vuruşları
u = sure(BOOM - TURN); k = u / u[-1]; ph = np.cumsum(120 * 2 ** (1.7 * k)) / SR; s = sum(((ph * q + q) % 1 * 2 - 1) for q in (1, 1.059, 1.414)); put(TURN, bir(band(ez(bir(s), 4), 110, 2100)) * k ** 1.7, .62); put(TURN, bir(band(gur(len(u)), 300, 3400)) * k ** 3, .42)
for j in range(8): v = sure(.10); put(TURN + .50 * (j / 8) ** .72, ez(np.sin(2 * np.pi * (70 * v + 2.2 * (1 - np.exp(-v * 60)))) * np.exp(-v * 34) + bir(band(gur(len(v)), 200, 1500)) * np.exp(-v * 80) * .6, 2), .34 + .045 * j)
for at in HIT: i = int(at * SR); q = np.arange(N - i) / SR; yer[i:] *= 1 - .55 * np.exp(-q * 9)
m += yer; i = int((BOOM - .06) * SR); e = int(BOOM * SR); m[i:e] *= np.linspace(1, 0, e - i) ** 2; m[e:] *= 0   # patlamadan önce ölüm sessizliği
# 2,7: patlama ve GUNS OF: yeri sarsan düşüş, üst üste iki infilak, uğursuz boru, yağan enkaz ve uzaklaşan toplar
v = sure(T - BOOM); put(BOOM, np.sin(2 * np.pi * (29 * v + 170 * (1 - np.exp(-v * 10)) / 10)) * np.exp(-v * 1.9), 1.35); put(BOOM, vurus(1.15, 36.7, 1.2)); put(BOOM + .085, vurus(.8, 38.9, .8))
put(BOOM, ez(bir(band(gur(len(v)), 60, 2600)) * (np.exp(-v * 9) + .30 * np.exp(-v * 2.1)), 2.2), .85); put(BOOM, boru(v, 36.7, 7., 900 ) * np.clip(v / .03, 0, 1) * np.exp(-v * .95) * (1 - .25 * np.sin(2 * np.pi * 4.3 * v) ** 2), .80); put(BOOM, boru(v, 73.4, 5., 1500) * np.clip(v / .05, 0, 1) * np.exp(-v * 1.7), .34)
for _ in range(34): at = BOOM + .22 + rng.exponential(.5); q = sure(.07); at < T - .3 and put(at, bir(band(gur(len(q)), 250, rng.uniform(900, 2600))) * np.exp(-q * rng.uniform(60, 130)), rng.uniform(.04, .16) * np.exp(-(at - BOOM) * .7))
for at, q in ((BOOM + .95, .30), (BOOM + 1.32, .22), (BOOM + 1.62, .16)): w = sure(.8); put(at, bir(band(gur(len(w)), 50, 380)) * np.exp(-w * 7) * np.clip(w / .015, 0, 1), q)
y = m.copy()
for d, g in ((.037, .20), (.059, .17), (.089, .15), (.131, .13), (.197, .11), (.283, .09), (.401, .07)): k = int(d * SR); y[k:] += band(m, 80, 1700)[:-k] * g   # yıkık şehir yankısı
y[int((BOOM - .04) * SR):int(BOOM * SR)] *= .12
# Telefon hoparlörü alçakları veremez: enerji boğazdan gelen sert bölgeye (300 – 3500 Hz) taşınır
w = np.fft.rfft(y); f = np.fft.rfftfreq(len(y), 1 / SR); w *= (.55 + .45 / (1 + np.exp(-(f - 95) / 12))) * (1 + 1.7 * np.exp(-(np.log2((f + 1) / 1050) / 1.55) ** 2)); y = np.fft.irfft(w, len(y)); y /= np.sort(abs(y))[-int(.004 * len(y))]
m = np.tanh(1.5 * y); n = int(.9 * SR); m[-n:] *= np.linspace(1, 0, n) ** 1.4; m[:200] *= np.linspace(0, 1, 200); m /= abs(m).max() / .97
subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 's16le', '-ar', str(SR), '-ac', '1', '-i', '-', '-c:a', 'libvorbis', '-q:a', '6', RAW + '/s_intro.ogg'], input=(m * 32767).astype('<i2').tobytes(), check=True); k = 2205
e = np.array([abs(m[i:i + k]).max() for i in range(0, len(m), k)]); w = abs(np.fft.rfft(m)) ** 2; f = np.fft.rfftfreq(len(m), 1 / SR); print([round(float(w[(f >= a) & (f < b)].sum() / w.sum()), 3) for a, b in ((0, 120), (120, 300), (300, 900), (900, 3000), (3000, 9000))]); print(' '.join(f'{i * .05:.2f}:{x:.2f}' for i, x in enumerate(e)))
