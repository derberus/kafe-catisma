# Yumruk ve araç sesleri: gerçek kayıtlardan (freesound.org, mp3 önizleme, hepsi CC0): 269232 "punch to body", 276600 "body hit thud",
# 208791 "punches", 460509 "hit in face". Kol savurma hışırtısı kumaş kaydından (ses_freesound/138981, CC BY 4.0) gelir.
# Kullanım: python -I build_yumruk.py <kaynaklar> <res/raw>
import sys, subprocess, numpy as np
from scipy.signal import butter, sosfiltfilt, resample
SRC, RAW = sys.argv[1:3]; SR = 44100; r = np.random.default_rng(7)
def oku(ad): return np.frombuffer(subprocess.run(['ffmpeg', '-v', 'error', '-i', f'{SRC}/{ad}.mp3', '-ac', '1', '-ar', str(SR), '-f', 's16le', '-'], capture_output=True, check=True).stdout, '<i2') / 32768.
def suz(a, lo=None, hi=None, n=2):
    if lo: a = sosfiltfilt(butter(n, lo, 'high', fs=SR, output='sos'), a)
    if hi: a = sosfiltfilt(butter(n, hi, 'low', fs=SR, output='sos'), a)
    return a
bir = lambda a: a / (np.abs(a).max() + 1e-9)
def kes(x, a, b, gir=.006, cik=.03):
    y = x[int(a * SR):int(b * SR)].copy(); g, c = int(gir * SR), int(cik * SR); y[:g] *= np.linspace(0, 1, g); y[-c:] *= np.linspace(1, 0, c) ** 1.5; return y
def hiz(a, k): return resample(a, int(len(a) / k))      # k < 1: yavaş ve kalın
def koy(m, at, a, g=1.): i = int(at * SR); a = a[:max(0, len(m) - i)]; m[i:i + len(a)] += a * g
def yaz(ad, m, g=.9, sik=1.3):
    m = bir(np.tanh(sik * bir(m))) * g
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 's16le', '-ar', str(SR), '-ac', '1', '-i', '-', '-c:a', 'libvorbis', '-q:a', '5', f'{RAW}/{ad}.ogg'], input=(m * 32767).astype('<i2').tobytes(), check=True)
    w = abs(np.fft.rfft(m)) ** 2; f = np.fft.rfftfreq(len(m), 1 / SR); print(f'{ad:16} {len(m) / SR:.2f} sn, merkez {(w * f).sum() / w.sum():.0f} Hz, rms {np.sqrt((m ** 2).mean()):.2f}')
def dengeli(a, hedef=.16, pencere=.35):   # kaydın iniş çıkışını yumuşatır
    k = int(pencere * SR); e = np.sqrt(np.convolve(a ** 2, np.ones(k) / k, 'same')) + 1e-4; return a * np.minimum(hedef / e, 12) ** .6

T = lambda n: np.arange(int(n * SR)) / SR
def tepe(x, a, b): i = int(a * SR); return (np.argmax(np.abs(x[i:int(b * SR)])) + i) / SR
A, G, P, Y = (suz(oku('ses_arac/' + a), 40) for a in ('269232_5094889', '276600_464940', '208791_2901073', '460509_6253486')); B = suz(oku('ses_freesound/138981_1394014'), 120)
def al(x, a, b, cik): p = tepe(x, a, b); return bir(kes(x, max(0, p - .004), min(len(x) / SR, p + cik), .001, cik * .6))
# İsabet: önce derinin "şak"ı, hemen altında gövdenin tok "güm"ü ve göğsün boğuk çınlaması
for i, (pa, ya, k) in enumerate((((.35, .6), (.3, .55), 1.), ((1.6, 1.9), (1.6, 1.85), .93), ((2.65, 2.9), (2.85, 3.05), .88))):
    m = np.zeros(int(.42 * SR)); koy(m, 0, suz(hiz(al(P, *pa, .16), k), 180, 7500), .75); koy(m, .001, hiz(al(A, .1, .3, .28), .86 * k), .95); koy(m, .004, suz(hiz(al(G, .15, .3, .30), .80 * k), None, 1400), .75)
    koy(m, 0, suz(al(Y, *ya, .10), 700, 6000), .32); t = T(.20); koy(m, .003, np.sin(2 * np.pi * (62 * t + 48 * (1 - np.exp(-t * 38)) / 38)) * np.exp(-t * 21) * np.clip(t / .003, 0, 1), .62)
    yaz(f's_yumruk_{i + 1}', m, .97, 1.9)
# Boşa savurma: ceketin hışırtısı ve kolun havayı yarması ("vıss"), arkasından hafif kumaş çarpması
for i, a in enumerate((9.5, 14.2), 1):
    n = .26; t = T(n); z = np.exp(-((t - .10) / .045) ** 2); w = suz(r.normal(size=len(t)), 350, 2600) * z; f = np.fft.rfftfreq(len(t), 1 / SR); m = np.zeros(int(.3 * SR)); koy(m, 0, bir(w), .55); koy(m, .02, bir(suz(kes(B, a, a + .22, .05, .12), 500, 5000)), .55); koy(m, .13, bir(suz(kes(B, a + .3, a + .40, .003, .07), 200, 1800)), .30)
    yaz(f's_savur_{i}', m, .6, 1.2)
