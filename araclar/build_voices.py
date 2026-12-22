# make_voices.ps1 çıktısını bağırmaya çevirir: perde yükselir ve cümle içinde tırmanır (PSOLA), sesliler uzar,
# ses yolu gerginleşir (2-4 kHz parlaklık), gırtlak pürüzü, sıkıştırma ve kısa sokak yankısı eklenir.
# Kullanım: python -P build_voices.py <wav klasörü> <res/raw>
import sys, os, glob, subprocess, numpy as np, soundfile as sf
from scipy.signal import butter, sosfilt, resample_poly, lfilter
from scipy.ndimage import median_filter, gaussian_filter1d
SRC, OUT = sys.argv[1:3]
SR = 24000
TMP = os.path.join(SRC, 'tmp'); os.makedirs(TMP, exist_ok=True)

def f0_track(x, hop=120, lo=75, hi=215):
    n = 960; X = np.pad(x, n); F = []; V = []
    for i in range(0, len(x), hop):
        w = X[i + n // 2:i + n // 2 + n] * np.hanning(n); r = np.fft.irfft(np.abs(np.fft.rfft(w, 2 * n)) ** 2); e = r[0]
        if e < 1e-4: F.append(0); V.append(0); continue
        r = r / e / np.maximum(.2, 1 - np.arange(len(r)) / n); a, b = SR // hi, SR // lo; k = a + int(np.argmax(r[a:b]))
        # iki kat hatasına karşı: yarım gecikme de iyiyse onu al
        if k // 2 >= a and r[k // 2] > .88 * r[k]: k //= 2
        F.append(SR / k); V.append(r[k])
    F = np.array(F); V = np.array(V) > .45; F = np.where(V, F, 0); G = F.copy()
    G[V] = median_filter(F[V], 5) if V.sum() > 5 else F[V]
    return G, V, hop

def shout(x, ratio, climb, stretch, form):
    """TD-PSOLA: perdeyi ratio..ratio*climb katına çıkarır, sesli bölümleri uzatır; form: biçimlendirici kayması."""
    F, V, hop = f0_track(x); fr = lambda t: min(len(F) - 1, int(t / hop))
    marks = []; t = 0.
    while t < len(x):
        v = V[fr(t)]; T = SR / F[fr(t)] if v and F[fr(t)] else SR / 150
        if v:   # tepeye kilitlen
            a = int(max(0, t - T * .3)); b = int(min(len(x), t + T * .3)) + 1; t = a + int(np.argmax(np.abs(x[a:b])))
        marks.append((t, T, v)); t += max(20, T)
    mt = np.array([m[0] for m in marks]); dur = len(x)
    # zaman haritası: sesliler uzar, son hece daha çok uzar
    st = np.array([1 + (stretch - 1) * (.5 + 1.0 * m[0] / dur) if m[2] else .92 for m in marks]); st = gaussian_filter1d(st, 2)
    seg = np.diff(np.append(mt, dur)) * st; ot = np.concatenate([[0], np.cumsum(seg)]); y = np.zeros(int(ot[-1]) + 4000)
    t = 0.; j = 0
    while t < ot[-1] - 1:
        while j < len(marks) - 1 and ot[j + 1] <= t: j += 1
        m, T, v = marks[j]; pos = t / ot[-1]
        g = int(T * (1.0 if v else 1.0)); a = int(m) - g; q = x[max(0, a):int(m) + g]
        if a < 0: q = np.pad(q, (-a, 0))
        q = np.pad(q, (0, max(0, 2 * g - len(q)))) * np.hanning(2 * g)
        if form != 1: q = np.interp(np.arange(0, 2 * g - 1, form), np.arange(2 * g), q)
        o = int(t) - len(q) // 2 + 1500
        if o >= 0 and o + len(q) < len(y): y[o:o + len(q)] += q
        if v:
            k = ratio * (1 + (climb - 1) * np.sin(min(1, pos * 1.15) * np.pi * .62)); k *= 1 + .012 * np.random.randn()
            T2 = SR / min(345, F[fr(m)] * k) if F[fr(m)] else T / k
        else: T2 = T
        t += T2
    return y

def env(x, ms): return np.sqrt(gaussian_filter1d(x * x, SR * ms / 1000) + 1e-9)
def eq(x, lo, hi, g): return x + g * sosfilt(butter(2, [lo, hi], 'band', fs=SR, output='sos'), x)

np.random.seed(5)
for p in sorted(glob.glob(os.path.join(SRC, 'v_*.wav'))):
    n = os.path.basename(p)[:-4]; ann = n.startswith('v_win') or n == 'v_draw'
    a, sr = sf.read(p); a = a.mean(1) if a.ndim > 1 else a
    a = resample_poly(a, 3, 2) if sr == 16000 else resample_poly(a, SR, sr)
    a /= np.abs(a).max(); on = np.flatnonzero(np.abs(a) > .02); a = a[max(0, on[0] - 200):on[-1] + 800]
    f00 = f0_track(a); m0 = np.median(f00[0][f00[1]])
    y = shout(a, (185 if ann else 225) / m0, (1.2 if ann else 1.36), (1.14 if ann else 1.22), (1.04 if ann else 1.10)); y /= np.abs(y).max()
    ee = env(y, 12); y = y / (ee + .08) * .25                                   # her hece aynı güçte
    y *= np.clip(gaussian_filter1d((ee > .035).astype(float), SR * .008), 0, 1)
    if not ann:   # gırtlak pürüzü: düşük frekanslı titreşim
        t = np.arange(len(y)) / SR; nz = gaussian_filter1d(np.random.randn(len(y)), SR / 260); nz /= np.abs(nz).max()
        y *= 1 + .38 * np.sin(2 * np.pi * 68 * t + 6 * np.cumsum(nz) / SR * 60) * env(y, 20) / env(y, 20).max()
    y = eq(y, 900, 1900, .9); y = eq(y, 2200, 4200, 2.4); y = sosfilt(butter(2, 190 if ann else 260, 'high', fs=SR, output='sos'), y)
    y /= np.abs(y).max(); y = np.tanh(y * (2.6 if ann else 3.6))
    # Sokakta yankı: birkaç kısa yansıma
    w = np.concatenate([y, np.zeros(int(SR * .32))])
    for d, g in (((.023, .30), (.041, .22), (.079, .16), (.131, .11), (.19, .07))):
        k = int(d * SR); r = sosfilt(butter(1, 2600, 'low', fs=SR, output='sos'), y); w[k:k + len(r)] += g * r
    if ann:       # hoparlörden anons
        w = sosfilt(butter(2, [240, 5200], 'band', fs=SR, output='sos'), w)
    on = np.flatnonzero(np.abs(w) > .02); w = w[max(0, on[0] - 100):on[-1] + 1200]
    w *= .94 / np.abs(w).max(); k = SR // 25; w[-k:] *= np.linspace(1, 0, k)
    t = os.path.join(TMP, n + '.wav'); sf.write(t, w, SR, subtype='PCM_16')
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-i', t, '-c:a', 'libvorbis', '-q:a', '5', os.path.join(OUT, n + '.ogg')], check=True)
    b, _ = sf.read(os.path.join(OUT, n + '.ogg')); f1 = f0_track(y / np.abs(y).max(), lo=130, hi=400)
    sp = lambda z: (lambda q, f: q[(f > 1500) & (f < 4500)].sum() / q[(f > 100) & (f < 1000)].sum())(np.abs(np.fft.rfft(z)) ** 2, np.fft.rfftfreq(len(z), 1 / SR))
    print(f'{n:11s} {len(a)/SR:.2f}->{len(b)/SR:.2f}s perde {m0:.0f}->{np.median(f1[0][f1[1]]):.0f} (en cok {np.percentile(f1[0][f1[1]],95):.0f}) parlaklik {sp(a):.2f}->{sp(b):.2f} rms {np.sqrt((b**2).mean()):.2f}')
