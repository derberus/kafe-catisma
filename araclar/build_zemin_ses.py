# Karda, kumda ve otta adım sesleri: tamamı hesapla üretilir (kayıt kullanılmaz).
# Kullanım: python build_zemin_ses.py <res/raw> <geçici klasör>
import sys, os, subprocess, wave, numpy as np
OUT, TMP = sys.argv[1:3]; SR = 44100; os.makedirs(TMP, exist_ok=True)
def bant(n, a, b, r):   # yalnız a..b Hz arası gürültü, kenarları yumuşak
    F = np.fft.rfft(r.normal(0, 1, n)); f = np.fft.rfftfreq(n, 1 / SR); w = 1 / (1 + (a / np.maximum(f, 1)) ** 4) / (1 + (f / b) ** 4); y = np.fft.irfft(F * w, n); return y / abs(y).max()
def zarf(n, t0, yuk, son): t = np.arange(n) / SR - t0; return np.where(t < 0, np.exp(-(t / yuk) ** 2), np.exp(-t / son))
def taneler(n, r, k, t0, t1, a, b, u):   # kırılan kar ve kum taneleri: çok kısa çıtırtılar
    y = np.zeros(n)
    for _ in range(k):
        i = int(r.uniform(t0, t1) * SR); m = int(r.uniform(.0015, u) * SR)
        if i + m < n: f = r.uniform(a, b); s = np.arange(m) / SR; y[i:i + m] += np.sin(2 * np.pi * f * s + r.uniform(0, 6)) * np.hanning(m) * r.uniform(.2, 1) ** 2
    return y / (abs(y).max() + 1e-9)
def yaz(ad, y):
    y = y / abs(y).max() * .8; n = int(.03 * SR); y[-n:] *= np.linspace(1, 0, n); w = os.path.join(TMP, ad + '.wav'); f = wave.open(w, 'wb'); f.setnchannels(1); f.setsampwidth(2); f.setframerate(SR); f.writeframes((y * 32767).astype('<i2').tobytes()); f.close()
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-i', w, '-c:a', 'libvorbis', '-q:a', '4', os.path.join(OUT, ad + '.ogg')], check=True); print(ad, round(len(y) / SR, 2))
for k in (1, 2, 3):
    r = np.random.default_rng(100 + k); n = int(.34 * SR)   # kar: topukta sıkışma gıcırtısı, sonra parmak ucunda ikinci ezilme
    y = .75 * bant(n, 900, 3600, r) * (zarf(n, .035, .014, .045) + .7 * zarf(n, .145, .03, .055)); y += .9 * taneler(n, r, 170, .02, .22, 1400, 5200, .006) * (.4 + zarf(n, .12, .07, .07)); y += .5 * bant(n, 90, 260, r) * zarf(n, .03, .012, .04); yaz(f's_kar_{k}', y)
    r = np.random.default_rng(200 + k); n = int(.28 * SR)   # kum: boğuk basış, tanelerin kayması
    y = .8 * bant(n, 60, 210, r) * zarf(n, .025, .012, .04); y += .55 * bant(n, 1500, 6500, r) * (.6 * zarf(n, .03, .014, .03) + zarf(n, .11, .045, .05)); y += .2 * taneler(n, r, 90, .04, .2, 3000, 8000, .003); yaz(f's_kum_{k}', y)
    r = np.random.default_rng(300 + k); n = int(.28 * SR)   # ot: yumuşak toprak, sapların hışırtısı
    y = .85 * bant(n, 70, 300, r) * zarf(n, .022, .010, .045); h = bant(n, 2200, 7000, r); y += .42 * h * (zarf(n, .05, .03, .035) + .6 * zarf(n, .13, .03, .04)) * (.55 + .45 * np.sin(2 * np.pi * (38 + 7 * k) * np.arange(n) / SR)); y += .12 * taneler(n, r, 26, .03, .17, 1200, 3500, .005); yaz(f's_cim_{k}', y)
