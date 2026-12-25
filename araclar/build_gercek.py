# Gerçek kayıtlardan oyun sesleri: paraşüt bezi (branda) ve iğne.
# Kaynaklar (freesound.org, mp3 önizleme): 138981 "tarp flapping" Huggy13ear (CC BY 4.0, adı NASIL OYNANIR sayfasında yazar);
# 465495 "syringe" taure, 856236 "Syringe with Air" RICHERlandTV, 458424 "Syringe plunger multiple pop" Coniela (hepsi CC0).
# Kullanım: python -I build_gercek.py <kaynaklar/ses_freesound> <res/raw>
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
B = suz(oku('138981_1394014'), 55); T = lambda n: np.arange(int(n * SR)) / SR
# Açılış: ipler boşalır, bez hışırtıyla uzar, "GUMP" diye dolar, sonra gergin bez çırpınır
m = np.zeros(int(2.6 * SR))
koy(m, 0, bir(suz(kes(B, 9.45, 9.92), 500)) * np.linspace(0, 1, int(9.92 * SR) - int(9.45 * SR)) ** 1.6, .55); koy(m, .0, bir(suz(kes(B, 14.2, 14.7), 900)) * np.linspace(.2, 1, int(.5 * SR))[:len(kes(B, 14.2, 14.7))], .35)
p = int(np.argmax(np.convolve(np.abs(suz(B, 90, 1500)), np.ones(900) / 900, 'same')) / SR * 1000) / 1000; print('en sert carpma %.2f sn' % p)
vur = kes(B, max(0, p - .012), p + .45, .002, .3); koy(m, .45, bir(hiz(vur, .55)), 1.); koy(m, .455, bir(hiz(vur, .8)), .7); t = T(.55); koy(m, .45, np.sin(2 * np.pi * (46 * t + 34 * (1 - np.exp(-t * 14)) / 14)) * np.exp(-t * 8.5) * np.clip(t / .006, 0, 1), .75)
u = kes(B, 10.4, 12.3, .05, 1.1); t = np.arange(len(u)) / SR; koy(m, .53, bir(dengeli(hiz(u, .92))) * np.exp(-np.arange(int(len(u) / .92)) / SR * 1.0), .62)
yaz('s_parasut', m, .95, 1.6)
# Süzülürken gerilen bezin çırpınması: uçları iç içe geçen üç parça
for i, a in enumerate((11.2, 15.6, 20.3), 1): u = bir(dengeli(hiz(kes(B, a, a + 1.75, .28, .45), .9))); yaz(f's_branda_{i}', suz(u, 80, 6500), .8, 1.4)
# İğne
C, H, P = oku('465495_2940947'), oku('856236_3450800'), oku('458424_9092070')
yaz('s_igne_fiske', suz(kes(C, *(lambda q: (q - .004, q + .13))((np.argmax(np.abs(C[int(18.0 * SR):int(18.35 * SR)])) / SR) + 18.0), .001, .06), 250), .6, 1.1)
m = np.zeros(int(.24 * SR)); koy(m, 0, suz(kes(P, .87, 1.08, .01, .05), 900, n=4), 1.); q = np.argmax(np.abs(C[int(21.3 * SR):int(21.55 * SR)])) / SR + 21.3; koy(m, .13, suz(kes(C, q - .002, q + .07, .001, .04), 500), .8 * np.abs(P).max()); yaz('s_igne_kapak', m, .6)
# Batma: kumaştan geçen kısa, tok "çıt"
pp = np.argmax(np.abs(P[int(2.2 * SR):int(2.6 * SR)])) / SR + 2.2; m = np.zeros(int(.30 * SR)); koy(m, 0, bir(suz(hiz(kes(P, pp - .003, pp + .09, .001, .07), .75), None, 2600)), 1.); koy(m, .018, bir(suz(kes(B, 12.0, 12.12, .004, .09), 1200)), .35); yaz('s_igne_bat', m, .85)
# Enjekte: dar iğneden basınçla giden sıvı "fışşş": hava basma kaydı + gerçek su fışkırması; piston dibe vurunca "tık"
m = np.zeros(int(1.25 * SR)); a = bir(suz(hiz(kes(H, 6.12, 6.88, .03, .12), .78), 700)); koy(m, .02, a * np.linspace(.75, 1.1, len(a)), .8); s = bir(suz(kes(C, 1.12, 1.72, .05, .2), 900, 9000)); koy(m, .10, hiz(s, .72), .55)
koy(m, 1.0, bir(suz(kes(P, pp - .002, pp + .05, .001, .04), 500)), .42); yaz('s_igne_bas', m, .85, 1.5)
m = np.zeros(int(.26 * SR)); koy(m, 0, bir(suz(kes(P, 2.03, 2.17, .02, .04), 500)), .8); koy(m, .11, bir(suz(kes(C, 1.55, 1.68, .005, .1), 1500)), .35); yaz('s_igne_cek', m, .55)
# Sürünme: dirsek yere basar ("pat"), sonra gövde ve üniforma otu, toprağı sürtüp çekilir ("hışşrt"). Kaynak: kaynaklar/steps (adım sesleriyle aynı paket)
def tane(parca, sure, boy=.055, sik=2.6):   # kısa parçalar üst üste binerek kesintisiz sürtünmeye dönüşür
    m = np.zeros(int((sure + boy) * SR)); k = int(boy * SR); pen = np.hanning(k)
    for at in np.arange(0, sure, boy / sik): a = parca[r.integers(len(parca))]; i = r.integers(0, len(a) - k); u = a[i:i + k]; koy(m, max(0, at + r.uniform(-.006, .006)), u / (np.sqrt((u ** 2).mean()) + .02) * pen, r.uniform(.5, 1.))
    return m[:int(sure * SR)]
ADIM = lambda a: bir(np.frombuffer(subprocess.run(['ffmpeg', '-v', 'error', '-i', f'{SRC}/../steps/x/{a}.ogg', '-ac', '1', '-ar', str(SR), '-f', 's16le', '-'], capture_output=True, check=True).stdout, '<i2') / 32768.)
YAP = [suz(ADIM(a), 250) for a in ('leaves01', 'leaves02')]; TOP = [suz(ADIM('gravel'), 200, 3000), suz(ADIM('mud02'), 150, 2500)]; CAM = ADIM('mud02')
for i in range(3):
    n = .46 + .03 * i; m = np.zeros(int((n + .1) * SR)); t = T(n); zarf = np.clip(t / .13, 0, 1) ** 1.3 * np.clip((n - t) / .20, 0, 1) ** 1.2 * (.8 + .2 * np.sin(2 * np.pi * (3.1 + i) * t + i))
    koy(m, 0, bir(suz(hiz(CAM, .62), 60, 420)), .55); koy(m, .05, bir(tane(YAP, n)) * zarf, .75); koy(m, .05, bir(tane(TOP, n, .07)) * zarf, .55); koy(m, .06, bir(suz(tane([B[int(2 * SR):int(12 * SR)]], n, .09), 200, 1800)) * zarf, .3)
    yaz(f's_surun_{i + 1}', suz(m, 70, 7500), .7, 1.3)
