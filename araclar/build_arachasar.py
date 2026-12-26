# Araç hasar sesleri: lastik patlaması, tutuşma, araç patlaması; döngüler: yangın ve inik lastikle sürüş.
# Patlamanın gövdesi yavaşlatılmış gerçek atış kayıtlarından (audio.zip, CC0), kalanı kendi üretimimiz. Kullanım: python -I build_arachasar.py <kaynaklar> <res/raw>
import sys, subprocess, wave, numpy as np
from scipy.signal import butter, sosfiltfilt, resample, fftconvolve
SRC, RAW = sys.argv[1:3]; SR = 44100; r = np.random.default_rng(23)
def oku(p): return np.frombuffer(subprocess.run(['ffmpeg', '-v', 'error', '-i', f'{SRC}/x_audio/audio/ogg/{p}.ogg', '-ac', '1', '-ar', str(SR), '-f', 's16le', '-'], capture_output=True, check=True).stdout, '<i2') / 32768.
def suz(a, lo=None, hi=None, n=2):
    if lo: a = sosfiltfilt(butter(n, lo, 'high', fs=SR, output='sos'), a)
    if hi: a = sosfiltfilt(butter(n, hi, 'low', fs=SR, output='sos'), a)
    return a
bir = lambda a: a / (np.abs(a).max() + 1e-9)
gur = lambda n, lo, hi: bir(suz(r.normal(size=n), lo, hi))
def koy(m, at, a, g=1.): i = int(at * SR); a = a[:max(0, len(m) - i)]; m[i:i + len(a)] += a * g
def olc(ad, m): w = abs(np.fft.rfft(m)) ** 2; f = np.fft.rfftfreq(len(m), 1 / SR); print(f'{ad:14} {len(m) / SR:.2f} sn, merkez {(w * f).sum() / w.sum():.0f} Hz, rms {np.sqrt((m ** 2).mean()):.2f}')
def yaz(ad, m, g=.95, sik=1.4):
    k = int(.05 * SR); m = m.copy(); m[-k:] *= np.linspace(1, 0, k); m = bir(np.tanh(sik * bir(m))) * g
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 's16le', '-ar', str(SR), '-ac', '1', '-i', '-', '-c:a', 'libvorbis', '-q:a', '5', f'{RAW}/{ad}.ogg'], input=(m * 32767).astype('<i2').tobytes(), check=True); olc(ad, m)
def wav(ad, m):
    olc(ad, m); m = resample(m, int(len(m) * 32000 / SR))
    with wave.open(f'{RAW}/{ad}.wav', 'wb') as w: w.setnchannels(1); w.setsampwidth(2); w.setframerate(32000); w.writeframes((m.clip(-1, 1) * 32767).astype('<i2').tobytes())
T = lambda n: np.arange(n) / SR
# --- lastik: sert pat, ardından boşalan hava ---
n = int(.95 * SR); t = T(n); m = np.zeros(n); koy(m, 0, gur(n, 250, 5200) * np.exp(-t * 55), 1.); koy(m, 0, np.sin(2 * np.pi * (150 * t + 60 * (1 - np.exp(-t * 30)) / 30)) * np.exp(-t * 24), .9)
koy(m, .012, gur(n, 1300, 7000) * (1 - np.exp(-t * 60)) * np.exp(-t * 6.5), .42); f = 26 - 10 * t; koy(m, .02, gur(n, 200, 900) * np.exp(-t * 6) * (.5 + .5 * np.sin(2 * np.pi * np.cumsum(f) / SR)), .5); yaz('s_lastik_pat', m, sik=1.8)
# --- tutuşma: içe çekilen hava ve harlayan alev ---
n = int(1.4 * SR); t = T(n); z = np.minimum(1, t / .10) * np.exp(-np.maximum(0, t - .12) * 3.2); m = gur(n, 90, 900) * z + .35 * gur(n, 900, 4000) * z ** 1.5; yaz('s_alev', m * (1 + .4 * np.sin(2 * np.pi * 11 * t)))
# --- araç patlaması: ilk çatlak, tok gövde, gürleyen kuyruk, düşen saclar ---
n = int(3.6 * SR); t = T(n); m = np.zeros(n); koy(m, 0, gur(n, 500, 9000) * np.exp(-t * 60), .9)
for ad, yav, at, g in (('762', 2.6, 0, 1.), ('fal', 3.4, .015, .9), ('m14', 4.4, .05, .7)):
    import glob, os
    q = sorted(p for p in glob.glob(f'{SRC}/x_audio/audio/ogg/{ad}/*.ogg') if any(k in p.lower() for k in ('fire', 'shot', 'far', 'cl_')) and 'dry' not in p.lower())
    if q: a = oku(f'{ad}/{os.path.basename(q[0])[:-4]}'); a = resample(a, int(len(a) * yav)); koy(m, at, bir(suz(a, 35, 6000)), g)
koy(m, 0, np.sin(2 * np.pi * (46 * t + 70 * (1 - np.exp(-t * 7)) / 7)) * np.exp(-t * 2.9), .9); kuy = gur(n, 60, 480) * np.minimum(1, t / .05) * np.exp(-t * 1.55); koy(m, 0, kuy * (.75 + .25 * bir(suz(r.normal(size=n), None, 7))), .85); koy(m, .05, gur(n, 500, 2600) * np.exp(-t * 3.4), .25)
for at, f0, g in ((.75, 640, .20), (1.05, 910, .16), (1.32, 480, .22), (1.6, 1250, .10), (1.95, 730, .10)):
    k = int(.5 * SR); u = T(k); koy(m, at, sum(np.sin(2 * np.pi * f0 * c * u + c) * np.exp(-u * (9 + 5 * i)) / (1 + i) for i, c in enumerate((1, 1.52, 2.37, 3.41))) + gur(k, 800, 5000) * np.exp(-u * 50) * .8, g)
yaz('s_arac_patla', m, sik=2.6)
# --- döngüler (başı sonuna bağlı) ---
def halka(n, lo, hi): w = np.fft.rfft(r.normal(size=n)); f = np.fft.rfftfreq(n, 1 / SR); y = np.fft.irfft(w / (1 + (lo / np.maximum(f, 1)) ** 4) / (1 + (f / hi) ** 4), n); return y / y.std()
n = int(2.6 * SR); dal = halka(n, 1.2, 9); m = halka(n, 110, 620) * (1 + .38 * dal).clip(.2) * .16 + halka(n, 900, 3600) * (1 + .5 * halka(n, 2, 14)).clip(.1) * .035
for _ in range(34):   # çıtırtılar
    k = int(r.uniform(.004, .014) * SR); at = r.integers(0, n); c = r.normal(size=k) * np.exp(-np.arange(k) / (k * .25)) * r.uniform(.10, .42); np.add.at(m, (at + np.arange(k)) % n, c)
wav('d_ates', np.tanh(m * 1.3) / 1.1)
n = int(.60 * SR); t = T(n); m = np.zeros(n)   # iki tur: jantın üstüne binen lastik "flap flap"
for at, g in ((.02, 1.), (.17, .55), (.32, .95), (.47, .6)):
    k = int(.13 * SR); u = T(k); s = (np.sin(2 * np.pi * (72 * u + 40 * (1 - np.exp(-u * 40)) / 40)) * np.exp(-u * 26) + .75 * gur(k, 180, 1500) * np.exp(-u * 34) + .18 * gur(k, 1500, 5000) * np.exp(-u * 60)) * g; np.add.at(m, (int(at * SR) + np.arange(k)) % n, s)
wav('d_jant', np.tanh((m + halka(n, 200, 1100) * .06) * 1.1) * .85)
