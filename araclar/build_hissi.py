# Çatışma hissi sesleri; tamamı hesapla üretilir.
# s_yanki_ic_*: kapalı yerde atışın oda yankısı; s_yanki_dis_*: açıkta uzaktaki duvarlardan dönen ses (1 hafif silah, 2 ağır silah). Atışın üstüne ayrı çalınır.
# s_madalya_1..3: kafadan vuruş ve üst üste öldürme.  Kullanım: python -P build_hissi.py <res/raw> <geçici klasör>
import sys, os, subprocess, numpy as np, soundfile as sf
from scipy.signal import butter, sosfilt, fftconvolve
OUT, TMP = sys.argv[1:3]; SR = 48000; os.makedirs(TMP, exist_ok=True)
bp = lambda x, lo, hi, n=2: sosfilt(butter(n, [lo, hi], 'band', fs=SR, output='sos'), x)
def kaydet(ad, a, tepe, son=.12):
    n = int(son * SR); a = a.copy(); a[-n:] *= np.linspace(1, 0, n) ** 2; a = a / abs(a).max() * tepe; w = f'{TMP}/{ad}.wav'; sf.write(w, a, SR, subtype='PCM_16')
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-i', w, '-c:a', 'libvorbis', '-q:a', '5', f'{OUT}/{ad}.ogg'], check=True); print(ad, round(len(a) / SR, 2), 'sn  rms', round(float(np.sqrt((a ** 2).mean())), 3))
def atis(agir, r):   # patlamanın kaba hali: gürültü + bas
    t = np.arange(int(.12 * SR)) / SR; g = r.normal(0, 1, len(t)); return bp(g, 90 if agir else 180, 2600 if agir else 3600) * np.exp(-t * (38 if agir else 60)) + np.sin(2 * np.pi * (120 if agir else 170) * t) * np.exp(-t * 40) * (.5 if agir else .25)
for agir in (0, 1):
    r = np.random.default_rng(20 + agir); x = atis(agir, r)
    # Oda: sık yansımalar, tizler çabuk söner
    n = int((.75 if agir else .55) * SR); t = np.arange(n) / SR; ir = np.zeros(n)
    for _ in range(46): k = r.uniform(.006, .075); ir[int(k * SR)] += r.choice([-1, 1]) * np.exp(-k * 16)
    ir += bp(r.normal(0, 1, n), 160, 1500) * np.exp(-t * (8.5 if agir else 11)) * .11 * np.minimum(1, t / .02) + bp(r.normal(0, 1, n), 1500, 5200) * np.exp(-t * 20) * .07
    kaydet(f's_yanki_ic_{agir + 1}', fftconvolve(x, ir)[:n], .8)
    # Açık alan: seyrek, gecikmeli dönüşler ve uzayan boğuk gürleme
    n = int((1.9 if agir else 1.3) * SR); t = np.arange(n) / SR; ir = np.zeros(n)
    for k, g in ((.11, .5), (.19, .42), (.31, .34), (.46, .24), (.68, .16)): ir[int(k * SR):int(k * SR) + 1400] += r.normal(0, 1, 1400) * np.hanning(1400) * g * .09
    ir += bp(r.normal(0, 1, n), 110, 900) * np.exp(-t * (2.9 if agir else 4)) * np.minimum(1, t / .09) * .06
    y = fftconvolve(x, ir)[:n]; kaydet(f's_yanki_dis_{agir + 1}', bp(y, 80, 2400), .8, .4)
# Madalya: kısa tok vuruş + metal çınlaması; seri büyüdükçe bir nota daha eklenir
for k, notalar in enumerate(((880,), (740, 988), (740, 988, 1318)), 1):
    n = int((.55 + .09 * k) * SR); t = np.arange(n) / SR; a = np.sin(2 * np.pi * (150 * t - 160 * t * t)) * np.exp(-t * 26) * .7
    for i, f in enumerate(notalar):
        q = np.maximum(0, t - .015 - .075 * i); z = (q > 0) * np.minimum(1, q * 700)
        a += z * sum(g * np.sin(2 * np.pi * f * m * q) * np.exp(-q * d) for m, g, d in ((1, .42, 7), (2.01, .20, 11), (3.02, .12, 16), (4.9, .06, 26)))
    kaydet(f's_madalya_{k}', a, .75)
