# İlk yardım sesleri: her el hareketinin kendi kısa sesi (Game.HEAL_AT sırasıyla). Kendi üretimimiz, kayıt değil.
# Kullanım: python -P build_ilac.py <res/raw>
import sys, subprocess, numpy as np
RAW = sys.argv[1]; SR = 44100; r = np.random.default_rng(41)
def z(s): return np.arange(int(s * SR)) / SR
def band(a, lo, hi, n=4): w = np.fft.rfft(a); f = np.fft.rfftfreq(len(a), 1 / SR); return np.fft.irfft(w / (1 + (lo / np.maximum(f, 1)) ** n) / (1 + (f / hi) ** n), len(a))
def bir(a): return a / (np.abs(a).max() + 1e-9)
def gur(t, lo, hi): return bir(band(r.normal(size=len(t)), lo, hi))
def koy(m, at, a, g=1.): i = int(at * SR); a = a[:max(0, len(m) - i)]; m[i:i + len(a)] += a * g
def tik(frek, son, gurultu=.5, s=.08):   # plastik/cam tıkırtısı: çok kısa, çabuk sönen birkaç titreşim
    t = z(s); return bir(sum(np.sin(2 * np.pi * f * t + i) * np.exp(-t * son * (1 + .3 * i)) / (1 + .5 * i) for i, f in enumerate(frek)) + gurultu * gur(t, 1500, 7000) * np.exp(-t * son * 2.2))
def kumas(s, lo, hi, tane=70):   # kumaş hışırtısı: iç içe geçen düzensiz sürtünme taneleri
    t = z(s); m = np.zeros(len(t))
    for a in r.uniform(0, s * .92, int(tane * s)): q = z(r.uniform(.012, .05)); koy(m, a, gur(q, lo * r.uniform(.8, 1.3), hi * r.uniform(.6, 1.1)) * np.sin(np.pi * q / q[-1]).clip(0) ** 1.5, r.uniform(.15, 1))
    return bir(bir(m) * .8 + gur(t, lo, hi * .7) * .35)
def yaz(ad, m, g=.9):
    k = min(len(m) // 4, int(.02 * SR)); m[-k:] *= np.linspace(1, 0, k); m = bir(np.tanh(1.2 * bir(m))) * g
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 's16le', '-ar', str(SR), '-ac', '1', '-i', '-', '-c:a', 'libvorbis', '-q:a', '5', f'{RAW}/{ad}.ogg'], input=(m * 32767).astype('<i2').tobytes(), check=True)
    w = abs(np.fft.rfft(m)) ** 2; f = np.fft.rfftfreq(len(m), 1 / SR); print(f'{ad:16} {len(m) / SR:.2f} sn, merkez {(w * f).sum() / w.sum():.0f} Hz')
# İğne
m = np.zeros(int(.22 * SR)); koy(m, 0, kumas(.05, 1800, 6000), .25); koy(m, .06, tik((980, 2140, 3300), 75), 1.); yaz('s_igne_kapak', m, .7)
m = np.zeros(int(.13 * SR)); koy(m, 0, tik((1450, 2900, 4700), 95, .25), 1.); koy(m, 0, tik((420, 700), 110, 0), .5); yaz('s_igne_fiske', m, .6)          # tırnakla şırıngaya fiske
t = z(.26); m = gur(t, 220, 1100) * np.exp(-t * 34) + .55 * np.sin(2 * np.pi * (150 * t + 1.2 * (1 - np.exp(-t * 60)))) * np.exp(-t * 26); koy(m, .012, gur(z(.10), 2500, 7000) * np.exp(-z(.10) * 45), .30); yaz('s_igne_bat', m, .9)   # kumaşı delip girme
t = z(1.15); a = np.clip(t / .05, 0, 1) * np.clip((1.15 - t) / .25, 0, 1); ses = gur(t, 2300, 6200) * a * (.55 + .25 * np.sin(2 * np.pi * 7 * t + 2 * np.sin(5 * t)))   # sıvının dar iğneden fısıltısı
for q in np.arange(.06, .98, .085): koy(ses, q + r.uniform(-.01, .01), tik((610 * (1 + q * .35), 1330), 130, .7, .03), .30)   # pistonun kesik kesik sürtünmesi
koy(ses, 1.0, tik((820, 1700), 90), .7); yaz('s_igne_bas', ses, .65)
t = z(.20); m = gur(t, 900, 4200) * np.exp(-((t - .05) / .035) ** 2); koy(m, .09, tik((760, 1900), 80), .35); yaz('s_igne_cek', m, .55)
# Sargı bezi: kolun çevresinde bir tur (iki ayrı ses) ve yırtma
for i in (1, 2):
    m = kumas(.46, 700, 4200, 95); t = z(.46)[:len(m)]; m *= .35 + .65 * np.sin(np.pi * np.clip(t / .46, 0, 1)).clip(0) ** 1.2; koy(m, .30, gur(z(.12), 350, 1500) * np.sin(np.pi * z(.12) / .12), .45); yaz(f's_sargi_{i}', m, .75)
s = .34; m = np.zeros(int(s * SR)); a = 0.   # yırtma: gittikçe sıklaşan iplik kopmaları
while a < s - .05: koy(m, a, gur(z(.014), 1400, 8000) * np.exp(-z(.014) * 260), r.uniform(.5, 1)); a += r.uniform(.0025, .009) * (1.5 - a / s)
koy(m, 0, kumas(s, 900, 5200, 60), .35); yaz('s_sargi_yirt', m, .8)
# Hap: kapağın dişli tıkırtısı, açılma, çalkalama, avuca dökülme, yutkunma
m = np.zeros(int(.20 * SR)); [koy(m, q, tik((1700 + 60 * i, 3100), 160, .6, .03), .55) for i, q in enumerate((0, .026, .052, .078))]; koy(m, .125, tik((520, 1240, 2300), 55), 1.); yaz('s_hap_kapak', m, .7)
m = np.zeros(int(.34 * SR))
for v in (0, .10, .20):
    for _ in range(11): koy(m, v + abs(r.normal(0, .022)), tik((r.uniform(1500, 2500), r.uniform(3200, 4800)), r.uniform(140, 240), .3, .03), r.uniform(.25, 1))
yaz('s_hap_salla', m, .75)
m = np.zeros(int(.20 * SR)); koy(m, 0, tik((2100, 3900), 180, .3, .03), .7); koy(m, .045, tik((700, 1500), 120, .6, .04), 1.); koy(m, .10, tik((760, 1650), 130, .6, .04), .8); yaz('s_hap_dok', m, .6)
t = z(.30); m = np.zeros(len(t))   # yutkunma: gırtlağın iki alçak "gluk"u
for a, f0, g in ((.02, 210, 1.), (.13, 165, .8)): q = z(.10); koy(m, a, np.sin(2 * np.pi * (f0 * q + 380 * q ** 2 * 3)) * np.sin(np.pi * q / .10) ** 2 + .25 * gur(q, 300, 1200) * np.sin(np.pi * q / .10) ** 3, g)
yaz('s_hap_yut', m, .75)
