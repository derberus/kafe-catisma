# Tek parça telefon kaydını sözlere ayırır: SESLENDIRME.md'deki sırayla, aralarında 2 saniye susarak okunur.
# Kullanım: python -P kayit_ayir.py <kayıt (m4a/mp3/wav/ogg)> <çıktı klasörü>   sonra: build_voices.py <çıktı klasörü> <res/raw>
import sys, os, re, subprocess, numpy as np, soundfile as sf
SRC, OUT = sys.argv[1:3]; SR = 44100; os.makedirs(OUT, exist_ok=True)
md = open(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'SESLENDIRME.md'), encoding='utf8').read()
AD = re.findall(r'^\d+\. .*`(v_\w+)`', md, re.M)
raw = subprocess.run(['ffmpeg', '-v', 'error', '-i', SRC, '-ac', '1', '-ar', str(SR), '-f', 'f32le', '-'], check=True, capture_output=True).stdout
x = np.frombuffer(raw, np.float32).astype(float); h = SR // 100; n = len(x) // h
e = np.sqrt((x[:n * h].reshape(n, h) ** 2).mean(1)); taban = np.percentile(e, 20); esik = max(taban * 3.5, np.percentile(e, 98) * .05)
on = np.flatnonzero(e > esik); parca = []
for i in on:
    if parca and i - parca[-1][1] < 80: parca[-1][1] = i
    else: parca.append([i, i])
parca = [p for p in parca if p[1] - p[0] >= 18]
print(f'{len(parca)} soz bulundu, {len(AD)} bekleniyor')
for k, (a, b) in enumerate(parca): print(f'  {k + 1:2d} {a / 100:6.2f}-{b / 100:6.2f} sn  {AD[k] if k < len(AD) else "?"}')
if len(parca) != len(AD): sys.exit('Sayi tutmuyor: eksik ya da fazla soz var, yukaridaki surelere bak')
for ad, (a, b) in zip(AD, parca): sf.write(os.path.join(OUT, ad + '.wav'), x[max(0, a - 6) * h:(b + 14) * h], SR, subtype='PCM_16')
