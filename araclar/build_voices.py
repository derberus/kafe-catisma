# make_voices.ps1 çıktısını oyuna hazırlar. Öncelik anlaşılırlık: perde/yankı/pürüz efekti YOK;
# yalnız kırpma, konuşma bandını öne çıkarma, yumuşak sıkıştırma ve yüksek, eşit ses düzeyi.
# Kullanım: python -P build_voices.py <wav klasörü> <res/raw>
import sys, os, glob, subprocess, numpy as np, soundfile as sf
from scipy.signal import butter, sosfiltfilt
from scipy.ndimage import gaussian_filter1d
SRC, OUT = sys.argv[1:3]; TMP = os.path.join(SRC, 'tmp'); os.makedirs(TMP, exist_ok=True)
for p in sorted(glob.glob(os.path.join(SRC, 'v_*.wav'))):
    n = os.path.basename(p)[:-4]; x, sr = sf.read(p); x = x.mean(1) if x.ndim > 1 else x
    on = np.flatnonzero(np.abs(x) > .012 * np.abs(x).max()); x = x[max(0, on[0] - sr // 50):on[-1] + sr // 12]; raw = x / np.abs(x).max()
    f = lambda lo, hi: sosfiltfilt(butter(2, [lo, hi], 'band', fs=sr, output='sos'), raw)
    y = sosfiltfilt(butter(2, 110, 'high', fs=sr, output='sos'), raw) + .55 * f(1800, min(5500, sr * .45)); y /= np.abs(y).max()
    e = np.sqrt(gaussian_filter1d(y * y, sr * .025) + 1e-7); y *= (np.maximum(e, .03) / e.max()) ** -.45; y /= np.percentile(np.abs(y), 99.7)
    y = np.where(np.abs(y) > .8, np.sign(y) * (.8 + .18 * np.tanh((np.abs(y) - .8) / .18)), y) * .96
    k = sr // 60; y[:k] *= np.linspace(0, 1, k); y[-k:] *= np.linspace(1, 0, k); t = os.path.join(TMP, n + '.wav'); sf.write(t, y, sr, subtype='PCM_16')
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-i', t, '-c:a', 'libvorbis', '-q:a', '7', os.path.join(OUT, n + '.ogg')], check=True)
    # Ölçüm: zaman-frekans zarfı temiz kayda ne kadar benziyor (1 = aynı)
    z, _ = sf.read(os.path.join(OUT, n + '.ogg')); m = min(len(z), len(raw)); sg = lambda q: np.log(1e-3 + np.abs(np.array([np.fft.rfft(q[i:i + 512] * np.hanning(512)) for i in range(0, m - 512, 200)])[:, 5:180]))
    print(f'{n:11s} {sr} Hz {len(z)/sr:.2f} sn  benzerlik {np.corrcoef(sg(z).ravel(), sg(raw).ravel())[0,1]:.2f}  rms {np.sqrt((z**2).mean()):.2f}')
