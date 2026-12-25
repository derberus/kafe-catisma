# Araç, motosiklet, kapı ve eşya toplama sesleri. Motor sesleri gerçek kayıtlardan (freesound.org önizleme, hepsi CC0):
# 141459 (Escort: rölanti ve tam gaz), 433584 (egzoz yanında sabit gaz), 141240 (Renault 19: marş), 148868 (Honda CRM 250), 181161 (Honda Hornet 600).
# Döngüler WAV: SoundPool dikişsiz çevirir. Kapı, fren, çarpma ve eşya sesleri kendi üretimimiz. Kullanım: python -I build_motorses.py <kaynaklar> <res/raw>
import sys, subprocess, wave, numpy as np
from scipy.signal import butter, sosfiltfilt, resample
SRC, RAW = sys.argv[1:3]; SR = 44100; r = np.random.default_rng(11)
def oku(ad): return np.frombuffer(subprocess.run(['ffmpeg', '-v', 'error', '-i', f'{SRC}/ses_arac/{ad}.mp3', '-ac', '1', '-ar', str(SR), '-f', 's16le', '-'], capture_output=True, check=True).stdout, '<i2') / 32768.
def suz(a, lo=None, hi=None, n=2):
    if lo: a = sosfiltfilt(butter(n, lo, 'high', fs=SR, output='sos'), a)
    if hi: a = sosfiltfilt(butter(n, hi, 'low', fs=SR, output='sos'), a)
    return a
bir = lambda a: a / (np.abs(a).max() + 1e-9)
z = lambda s: np.arange(int(s * SR)) / SR
def koy(m, at, a, g=1.): i = int(at * SR); a = a[:max(0, len(m) - i)]; m[i:i + len(a)] += a * g
def gur(t, lo, hi): return bir(suz(r.normal(size=len(t)), lo, hi))
def olc(ad, m): w = abs(np.fft.rfft(m)) ** 2; f = np.fft.rfftfreq(len(m), 1 / SR); print(f'{ad:14} {len(m) / SR:.2f} sn, merkez {(w * f).sum() / w.sum():.0f} Hz, rms {np.sqrt((m ** 2).mean()):.2f}')
def yaz(ad, m, g=.9, sik=1.2):
    k = min(len(m) // 4, int(.015 * SR)); m = m.copy(); m[-k:] *= np.linspace(1, 0, k); m = bir(np.tanh(sik * bir(m))) * g
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 's16le', '-ar', str(SR), '-ac', '1', '-i', '-', '-c:a', 'libvorbis', '-q:a', '5', f'{RAW}/{ad}.ogg'], input=(m * 32767).astype('<i2').tobytes(), check=True); olc(ad, m)
def wav(ad, m):
    m = resample(m, int(len(m) * 32000 / SR))
    with wave.open(f'{RAW}/{ad}.wav', 'wb') as w: w.setnchannels(1); w.setsampwidth(2); w.setframerate(32000); w.writeframes((m.clip(-1, 1) * 32767).astype('<i2').tobytes())
def egim(a, f0=420., us=.8):   # telefon hoparlörü 150 Hz altını veremez: orta sesler öne alınır
    f = np.fft.rfftfreq(len(a), 1 / SR); return np.fft.irfft(np.fft.rfft(a) * (f / (f + f0)) ** us, len(a))
def dongu(ad, x, a, b, boy, rms, hizi=1., lo=30, hi=9000, ek=None):
    """[a, b] arasında kendine en çok benzeyen iki ânı bulur, aradaki parçayı dikişsiz döngü yapar; ses düzeyi parça boyunca eşitlenir."""
    y = egim(suz(x[int(a * SR):int(b * SR)], lo, hi)); e = np.sqrt(np.convolve(y ** 2, np.ones(SR // 4) / (SR // 4), 'same')) + 1e-4; y = y / e; X = int(.12 * SR); best = (-9, 0, 0); d = suz(y, None, 1200)[::8]; x8 = X // 8
    for i in range(x8, len(d) - int(boy * SR) // 8 - x8, SR // 8 // 16):
        p = d[i - x8:i]; p0 = p / np.linalg.norm(p)
        lo_, hi_ = i + int(boy * .82 * SR) // 8, min(len(d), i + int(boy * 1.18 * SR) // 8)
        if hi_ - lo_ < x8 * 2: break
        s = d[lo_ - x8:hi_]; c = np.correlate(s, p0, 'valid'); q = np.sqrt(np.convolve(s ** 2, np.ones(x8), 'valid')) + 1e-6; c = c / q; j = int(c.argmax())
        if c[j] > best[0]: best = (c[j], i, lo_ + j)
    c, i, j = best; i *= 8; j *= 8; m = y[i:j].copy(); k = np.linspace(0, 1, X); m[-X:] = m[-X:] * np.sqrt(1 - k) + y[i - X:i] * np.sqrt(k) if c < .5 else m[-X:] * (1 - k) + y[i - X:i] * k
    if hizi != 1.: m = resample(m, int(len(m) / hizi))
    if ek is not None: m = m + ek(len(m))
    m = m / np.sqrt((m ** 2).mean()) * rms; m = np.tanh(m * 1.15) / 1.15
    wav(ad, m); print(f'  benzerlik {c:.2f}', end=' '); olc(ad, m)
def halka(n, lo, hi, seviye):   # başı sonuna bağlı gürültü
    w = np.fft.rfft(r.normal(size=n)); f = np.fft.rfftfreq(n, 1 / SR); y = np.fft.irfft(w / (1 + (lo / np.maximum(f, 1)) ** 4) / (1 + (f / hi) ** 4), n); return y / y.std() * seviye
ESC, SAB, REN, CRM, HOR = (oku(a) for a in ('141459_2527354', '433584_5618682', '141240_581937', '148868_84709', '181161_84709'))
dongu('d_oto_1', ESC, 9., 13.4, 1.6, .16, hi=5000)
dongu('d_oto_2', SAB, 3.2, 9.8, 1.6, .20, hi=6000)
dongu('d_oto_3', ESC, 36.5, 41.5, 1.5, .24, hi=7000)
dongu('d_mot_1', CRM, .1, 2.6, 1.2, .16, hi=6000)
dongu('d_mot_2', HOR, 101.2, 106.5, 1.4, .20, 1.25, lo=60, hi=8000)
dongu('d_mot_3', HOR, 88.5, 92.2, 1.3, .24, 1.6, lo=80, hi=9000)
# Yol uğultusu ve kayan lastik (döngü)
def duz(ad, m, rms):
    m = m / m.std() * rms; m = np.tanh(m); wav(ad, m); olc(ad, m)
n = int(1.6 * SR); duz('d_yol', halka(n, 90, 700, 1.) + halka(n, 900, 3200, .35) * (1 + .5 * halka(n, 2, 14, 1.)).clip(0), .20)
n = int(1.2 * SR); t = np.arange(n) / SR; fm = np.cumsum(halka(n, 3, 25, 26.) + 0) / SR; fm -= t / t[-1] * fm[-1]; ph = 2 * np.pi * (np.round(905 * 1.2) / 1.2 * t + fm)
duz('d_lastik', sum(np.sin(k * ph + k) / k ** 1.3 for k in (1, 2, 3, 4)) * (1 + .35 * halka(n, 8, 60, 1.)) + halka(n, 700, 5000, .55), .17)
# Marş: motor döner, tutar
m = suz(REN, 45, 7000); e = [np.sqrt((m[int(q * SR):int((q + .1) * SR)] ** 2).mean()) for q in np.arange(0, 6, .1)]; print('marş zarfı', ' '.join(f'{v * 100:.1f}' for v in e))
a = egim(m[int(2.95 * SR):int(5.05 * SR)]); g = np.sqrt(np.convolve(a ** 2, np.ones(SR // 10) / (SR // 10), 'same')) + 2e-3; a = a / g ** .75 * np.interp(np.arange(len(a)) / SR, [0, .03, 1.5, 2.1], [0, 1, 1, 0]); yaz('s_mars', a, .8)
def tik(frek, son, g=.5, s=.1): t = z(s); return bir(sum(np.sin(2 * np.pi * f * t + i) * np.exp(-t * son * (1 + .3 * i)) / (1 + .5 * i) for i, f in enumerate(frek)) + g * gur(t, 1200, 7000) * np.exp(-t * son * 2.2))
def tok(f, son, s=.3): t = z(s); return bir(np.sin(2 * np.pi * (f * t + f * .02 * (1 - np.exp(-t * 60)))) * np.exp(-t * son) + .7 * gur(t, 60, 900) * np.exp(-t * son * 1.6))
# Ev kapısı: kol, dil, menteşenin gıcırtısı; kapanırken kasaya oturma
def gicir(s, f0, f1):   # yapış-kay: gittikçe sıklaşan küçük vuruşlar tahtayı çınlatır
    m = np.zeros(int(s * SR)); q = 0.
    while q < s - .03: k = q / s; koy(m, q, tik((f0 * (1 + .5 * k), f0 * 2.13, f0 * 3.4), 150, .25, .03), np.sin(np.pi * k) ** .8 * r.uniform(.6, 1)); q += 1 / (f1 * (.6 + .8 * np.sin(np.pi * k)) * r.uniform(.9, 1.1))
    return suz(m, 250, 5200)
for i, (f0, f1) in enumerate(((520, 95), (640, 130)), 1):
    m = np.zeros(int(.85 * SR)); koy(m, 0, tik((1350, 2600, 4100), 85), .8); koy(m, .055, tik((760, 1900), 70), .9); koy(m, .075, tok(120, 28), .5); koy(m, .13, bir(gicir(.6, f0, f1)), .38); koy(m, .10, gur(z(.6), 200, 1400) * np.sin(np.pi * z(.6) / .6) ** 2, .10); yaz(f's_kapi_ac_{i}', m, .8)
m = np.zeros(int(.6 * SR)); koy(m, 0, bir(gicir(.18, 480, 90)), .2); koy(m, .17, tok(88, 20, .4), 1.); koy(m, .172, tik((310, 560, 940), 45, .8), .6); koy(m, .20, tik((1500, 2900), 90), .5); yaz('s_kapi_kapa', m, .85)
# Araç kapısı: sac ve fitilin tok kapanışı
m = np.zeros(int(.6 * SR)); koy(m, 0, tik((900, 2100, 3300), 80), .35); koy(m, .13, tok(72, 17, .45), 1.); koy(m, .132, tik((230, 415, 690), 38, 1.), .55); koy(m, .15, tik((1250, 2350), 85), .35); yaz('s_arac_kapi', m, .9)
# Çarpma: sac ezilmesi, cam ve parça dökülmesi
m = np.zeros(int(1.3 * SR)); koy(m, 0, tok(58, 9, .8), 1.); koy(m, 0, gur(z(.5), 300, 4500) * np.exp(-z(.5) * 13), .8)
for f in (187, 263, 391, 587, 913, 1330): koy(m, r.uniform(0, .02), tik((f, f * 1.52, f * 2.31), r.uniform(9, 20), .2, .6), .28)
for _ in range(38): koy(m, .05 + abs(r.normal(0, .32)), tik((r.uniform(2400, 5200), r.uniform(5200, 8200)), r.uniform(60, 160), .4, .06), r.uniform(.03, .16))
yaz('s_carpma', m, .95, 1.8)
m = np.zeros(int(.45 * SR)); koy(m, 0, tok(80, 18, .4), 1.); koy(m, 0, tik((240, 420, 760), 30, 1., .3), .5); yaz('s_carpma_2', m, .8, 1.5)
# Eşya toplama: 0 mermi kutusu, 1 kumaş (çanta, yelek), 2 kask, 3 dürbün, 4 bomba, 5 silah
def kumas(s, lo, hi, tane=80):
    m = np.zeros(int(s * SR))
    for a in r.uniform(0, s * .85, int(tane * s)): q = z(r.uniform(.012, .05)); koy(m, a, gur(q, lo * r.uniform(.8, 1.3), hi * r.uniform(.6, 1.1)) * np.sin(np.pi * q / q[-1]).clip(0) ** 1.5, r.uniform(.15, 1))
    return bir(m)
m = np.zeros(int(.5 * SR)); koy(m, 0, kumas(.12, 700, 4000), .3)
for _ in range(16): koy(m, .05 + abs(r.normal(.06, .06)), tik((r.uniform(2300, 3400), r.uniform(4200, 6400)), r.uniform(70, 140), .2, .06), r.uniform(.2, .8))
koy(m, .24, tik((620, 1450), 60, .8), .7); yaz('s_al_mermi', m, .7)
m = np.zeros(int(.62 * SR)); koy(m, 0, kumas(.34, 350, 3000, 120), .9); koy(m, .30, tik((1500, 3100), 90), .5); koy(m, .36, kumas(.2, 500, 3600), .5); koy(m, .42, tik((1150, 2600), 95), .55); yaz('s_al_kumas', m, .75)
m = np.zeros(int(.5 * SR)); koy(m, 0, tik((420, 830, 1500), 38, .6, .2), .9); koy(m, .08, kumas(.22, 500, 3000), .5); koy(m, .30, tik((1700, 3400), 100), .6); yaz('s_al_kask', m, .75)
m = np.zeros(int(.42 * SR)); koy(m, 0, tik((980, 2250, 3900), 60, .4), .8); koy(m, .10, kumas(.12, 900, 4500), .25); koy(m, .22, tik((1900, 3650), 85, .4), .9); yaz('s_al_durbun', m, .7)
m = np.zeros(int(.5 * SR)); koy(m, 0, tik((310, 560, 980), 40, 1., .2), .8); koy(m, .03, kumas(.16, 400, 2600), .4); koy(m, .20, tik((760, 1750, 2900), 55, .5), 1.); koy(m, .27, tik((1250, 2700), 75), .5); yaz('s_al_silah', m, .8)
