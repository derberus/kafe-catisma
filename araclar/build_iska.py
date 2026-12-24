# Iskalayan mermi sesleri: yanından geçen (s_vizz) ve yakına düşüp seken (s_sek). Hepsi burada hesaplanır.
# Kullanım: python -P build_iska.py <res/raw>
import sys, subprocess, numpy as np
RAW = sys.argv[1]; SR = 44100
def band(a, lo, hi): w = np.fft.rfft(a); f = np.fft.rfftfreq(len(a), 1 / SR); return np.fft.irfft(w * (f / lo) ** 2 / (1 + (f / lo) ** 2) / (1 + (f / hi) ** 4), len(a))
def yaz(n, m):
    m = np.tanh(1.3 * m / np.abs(m).max()); k = int(.03 * SR); m[-k:] *= np.linspace(1, 0, k); m *= .95 / np.abs(m).max()
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 's16le', '-ar', str(SR), '-ac', '1', '-i', '-', '-c:a', 'libvorbis', '-q:a', '5', f'{RAW}/{n}.ogg'], input=(m * 32767).astype('<i2').tobytes(), check=True)
for i, (ust, alt, orta, t0) in enumerate(((5200, 1500, .045, 1.), (6400, 2100, .035, .8), (4300, 1200, .055, 1.2)), 1):
    r = np.random.default_rng(i); n = int(.34 * SR); t = np.arange(n) / SR; m = np.zeros(n)
    # ses üstü şaklama: çok kısa N dalgası
    k = int(.0011 * SR * t0); s = int(orta * SR); m[s:s + 2 * k] += np.concatenate([np.linspace(1, -1, 2 * k)]) * 1.5; m += band(r.normal(size=n), 1800, 9000) * np.where(t >= orta, np.exp(-(t - orta) * 190), 0) * .9
    # vızıltı: yaklaşırken ince, geçince kalın (Doppler); dar bantlı hışırtı
    f = alt + (ust - alt) / (1 + np.exp((t - orta - .012) / .016)); ph = 2 * np.pi * np.cumsum(f) / SR; g = np.where(t < orta, np.exp((t - orta) / .022), np.exp(-(t - orta) / .075)); nz = band(r.normal(size=n), 60, 420); nz /= nz.std()
    m += np.sin(ph + .9 * np.cumsum(nz) / SR * 900) * (.75 + .25 * nz.clip(-2, 2)) * g * .55 + band(r.normal(size=n), 900, 5200) * g * .35
    yaz(f's_vizz_{i}', m)
for i, (f0, f1, sr) in enumerate(((3600, 1900, .30), (2700, 1300, .36), (0, 0, .20)), 1):
    r = np.random.default_rng(20 + i); n = int(.5 * SR); t = np.arange(n) / SR
    # çarpma: tok darbe + saçılan parça hışırtısı
    m = np.sin(2 * np.pi * (170 * t - 160 * t * t)) * np.exp(-t * 46) * .9 + band(r.normal(size=n), 500, 6500) * np.exp(-t * 62) * 1.1
    for _ in range(9): a = int(r.uniform(.03, .22) * SR); q = n - a; m[a:] += band(r.normal(size=q), 1500, 7000) * np.exp(-np.arange(q) / SR * 260) * r.uniform(.1, .3)
    if f0:   # seken merminin ıslığı
        f = f0 + (f1 - f0) * (1 - np.exp(-t / sr * 2.2)); f *= 1 + .012 * np.sin(2 * np.pi * 31 * t); ph = 2 * np.pi * np.cumsum(f) / SR; m += (np.sin(ph) + .35 * np.sin(2.02 * ph)) * np.exp(-t / sr * 3.2) * np.clip(t / .01, 0, 1) * .42
    yaz(f's_sek_{i}', m)
