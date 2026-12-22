# make_voices.ps1 çıktısını işler: sessizlik kırpılır, takım konuşmaları telsiz gibi süzülür, ses düzeyi eşitlenir.
# Kullanım: python -P build_voices.py <wav klasörü> <res/raw>
import sys, os, glob, subprocess, numpy as np, soundfile as sf
from scipy.signal import butter, sosfilt
SRC, OUT = sys.argv[1:3]
TMP = os.path.join(SRC, 'tmp'); os.makedirs(TMP, exist_ok=True)
for p in sorted(glob.glob(os.path.join(SRC, 'v_*.wav'))):
    n = os.path.basename(p)[:-4]
    if n.endswith('_t'): continue
    radio = not (n.startswith('v_win') or n == 'v_draw')
    a, sr = sf.read(p)
    if a.ndim > 1: a = a.mean(1)
    a = a / np.abs(a).max()
    on = np.flatnonzero(np.abs(a) > 0.02); a = a[max(0, on[0] - sr // 100):on[-1] + sr // 20]
    if radio: a = sosfilt(butter(2, [380, 3600], 'band', fs=sr, output='sos'), a); a /= np.abs(a).max()
    a = np.tanh(a * (2.6 if radio else 1.7)); a *= 0.92 / np.abs(a).max()
    k = sr // 50; a[-k:] *= np.linspace(1, 0, k)
    t = os.path.join(TMP, n + '.wav'); sf.write(t, a, sr, subtype='PCM_16')
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-i', t, '-c:a', 'libvorbis', '-q:a', '5', os.path.join(OUT, n + '.ogg')], check=True)
    b, r2 = sf.read(os.path.join(OUT, n + '.ogg'))
    print(n, sr, round(len(b) / r2, 2), 's tepe', round(float(np.abs(b).max()), 2), 'rms', round(float(np.sqrt((b ** 2).mean())), 3))
