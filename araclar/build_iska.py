# Iskalayan mermi sesleri: mermi toprağa gömülür. Tok, boğuk vuruş ve dökülen toprak; vızıltı, ıslık, metal sekmesi yoktur.
# Altı çeşit (s_vizz_1..3, s_sek_1..3). Kullanım: python -P build_iska.py <res/raw>
import sys, subprocess, numpy as np
RAW = sys.argv[1]; SR = 44100
def band(a, lo, hi): w = np.fft.rfft(a); f = np.fft.rfftfreq(len(a), 1 / SR); return np.fft.irfft(w * (f / lo) ** 2 / (1 + (f / lo) ** 2) / (1 + (f / hi) ** 4), len(a))
def birim(a): return a / (np.abs(a).max() + 1e-9)
def yaz(n, m):
    m = np.tanh(1.5 * birim(m)); k = int(.05 * SR); m[-k:] *= np.linspace(1, 0, k) ** 1.5; m = birim(m) * .95
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 's16le', '-ar', str(SR), '-ac', '1', '-i', '-', '-c:a', 'libvorbis', '-q:a', '5', f'{RAW}/{n}.ogg'], input=(m * 32767).astype('<i2').tobytes(), check=True)
    w = np.abs(np.fft.rfft(m)) ** 2; f = np.fft.rfftfreq(len(m), 1 / SR); print(n, 'agirlik merkezi %.0f Hz' % ((w * f).sum() / w.sum()), '1500 Hz ustu %%%.1f' % (100 * w[f > 1500].sum() / w.sum()))
for i, ad in enumerate(('s_vizz_1', 's_vizz_2', 's_vizz_3', 's_sek_1', 's_sek_2', 's_sek_3')):
    r = np.random.default_rng(60 + i); n = int(.42 * SR); t = np.arange(n) / SR; f0 = r.uniform(125, 175); d = r.uniform(24, 34)
    # vuruş: hızla pesleşen gövde + kısa boğuk gürültü
    m = np.sin(2 * np.pi * (f0 * t + 130 * (1 - np.exp(-t * 55)) / 55)) * np.exp(-t * d) * np.clip(t / .0015, 0, 1) * 1.0
    m += birim(band(r.normal(size=n), 110, 620)) * np.exp(-t * r.uniform(38, 52)) * .9
    # savrulan ve geri dökülen toprak: seyrek, yumuşak taneler
    m += birim(band(r.normal(size=n), 200, 850)) * np.exp(-((t - .10) / .07) ** 2) * .13
    for _ in range(14): a = int(r.uniform(.05, .30) * SR); q = n - a; u = np.arange(q) / SR; m[a:] += birim(band(r.normal(size=q), 180, 1000)) * np.exp(-u * r.uniform(110, 200)) * np.clip(u / .003, 0, 1) * r.uniform(.03, .11)
    yaz(ad, m)
