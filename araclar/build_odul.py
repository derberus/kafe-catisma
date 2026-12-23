# Seviye ödülleri: silah kaplaması desenleri (assets/desen/s1..s9.jpg, 256, kenarı birleşir) ve asker kıyafetleri (assets/models/kit1..6.jpg, 1024: asker.jpg'nin yeniden boyanmışı).
# Kullanım: python -I araclar/build_odul.py     Hepsi burada üretilir, dışarıdan resim kullanılmaz.
import os, numpy as np
from PIL import Image, ImageFilter
A = 'app/src/main/assets/'; os.makedirs(A + 'desen', exist_ok=True); N = 256
f3 = lambda s: np.array([int(s[i:i + 2], 16) for i in (0, 2, 4)]) / 255.
def gur(seed, lo, hi, sx=1., sy=1.):
    """Kenarı birleşen yumuşak gürültü (0..1, sıralamaya göre düzgün dağılımlı)."""
    r = np.random.default_rng(seed); F = np.fft.fft2(r.normal(size=(N, N))); fy, fx = np.meshgrid(np.fft.fftfreq(N) * N, np.fft.fftfreq(N) * N, indexing='ij')
    k = np.hypot(fx * sx, fy * sy); F *= np.exp(-(k / hi) ** 2) * (1 - np.exp(-(k / lo) ** 2)); v = np.fft.ifft2(F).real; return v.ravel().argsort().argsort().reshape(N, N) / N / N
def kat(taban, *k):
    im = np.tile(f3(taban), (N, N, 1))
    for g, esik, renk in k: a = np.clip((g - esik) * 60 + .5, 0, 1)[..., None]; im = im * (1 - a) + f3(renk) * a
    return im
Y, X = np.mgrid[0:N, 0:N] / N; P2 = 2 * np.pi; ince = gur(99, 20, 90)[..., None]
def kareli(a, n): b = a[N // n // 2::N // n, N // n // 2::N // n]; return np.repeat(np.repeat(b, N // n, 0), N // n, 1)
def cizgi(seed): g = gur(seed, 1, 5) - .5; return np.sin(P2 * (3 * Y + 2 * X) + g * 7) + (gur(seed + 1, 2, 9) - .5) * .9
D = {}
D[1] = kat('5f6b3a', (gur(1, 2, 7), .60, '39452a'), (gur(2, 2, 7), .72, '6e5434'), (gur(3, 2, 8), .82, '1d2119'))
D[2] = kat('c2a272', (gur(4, 2, 7), .58, '9a7646'), (gur(5, 2, 7), .74, 'dcc79c'), (gur(6, 2, 8), .84, '6b5032'))
D[3] = kat('e4e8ec', (gur(7, 2, 7), .62, 'b4bec8'), (gur(8, 2, 8), .80, '78858f'))
t = cizgi(11); D[4] = kat('b8201c', ((t + 1.6) / 3.2, .60, '120c0c'))
D[5] = kat('2b3a5c', (kareli(gur(13, 2, 9), 32), .55, '18213a'), (kareli(gur(14, 2, 9), 32), .72, '5c78a8'), (kareli(gur(15, 2, 9), 32), .86, '0b0f1a'))
q = (np.floor(X * 32) + np.floor(Y * 32)) % 2; ic = np.where(q == 0, (X * 32) % 1, (Y * 32) % 1); D[6] = np.repeat((.10 + .22 * np.sin(np.pi * ic) ** 1.5)[..., None], 3, 2) * np.array([1, 1.02, 1.08])
g = np.abs(gur(17, 2, 6) - .5) * 2; g2 = np.abs(gur(18, 3, 11) - .5) * 2; D[7] = kat('1c6fae', (gur(19, 1, 5), .5, '3da2d8')); buz = np.clip(1 - np.minimum(g * 9, g2 * 12), 0, 1)[..., None]; D[7] = D[7] * (1 - buz) + np.array([.92, .98, 1]) * buz
# Ejder pulu: üst üste binen yarım daireler
im = np.zeros((N, N, 3)); n = 8
for s in range(2 * n + 1, -3, -1):
    dx = ((X * n + (.5 if s % 2 else 0)) % 1) - .5; dy = (Y - s / (2 * n)) * n; d = np.hypot(dx, dy); m = (d < .60) & (dy >= 0); c = np.clip(.35 + d * 1.5, .1, 1.15)[..., None]; pul = f3('12694a') * c * (1 - np.clip((d - .50) * 25, 0, 1)[..., None]) + f3('d8b045') * np.clip((d - .50) * 25, 0, 1)[..., None]; im = np.where(m[..., None], pul, im)
D[8] = im
t = cizgi(23); k9 = np.exp(-(np.sin(P2 * (2 * X - 3 * Y) + (gur(25, 1, 4) - .5) * 6) * 5) ** 2)[..., None]; D[9] = kat('15161a', (gur(26, 2, 6), .7, '26282f')) * (1 - k9) + f3('ff7a10') * k9
for k, im in D.items():
    im = im * (.90 + .20 * ince); Image.fromarray((np.clip(im, 0, 1) * 255).astype('u1')).save(A + f'desen/s{k}.jpg', quality=88)

# ---- kıyafetler ----
o = np.asarray(Image.open(A + 'models/asker.jpg').convert('RGB')).astype(float) / 255; L = o @ [.3, .59, .11]; H = 1024
kamuf = np.zeros((H, H), bool); kamuf[:322] = 1; kamuf[:448, :320] = 1; kask = np.zeros((H, H), bool); kask[448:694, :320] = 1
don = np.zeros((H, H), bool); don[322:, 320:] = 1; don[694:862, :320] = 1; don[576:672, 895:] = 0
def ton(l, renk):
    s = np.quantile(l, [.02, .30, .62, .97]); c = np.array([f3(r) for r in renk]); return np.stack([np.interp(l, s, c[:, i]) for i in range(3)], -1)
KIT = {1: (('161c12', '37452a', '5d6a3c', '8a8a58'), ('2a3322', '4a5636', '66704a', '848a62'), (1.05, 1.12, .78)),
       2: (('5a4428', '9a7a4c', 'c4a674', 'e4d0a4'), ('7a6240', 'a88c5e', 'c8ae7e', 'e0cda0'), (1.9, 1.55, 1.05)),
       3: (('5c6874', '9aa6b2', 'c0c8d0', 'd8dee4'), ('808c98', 'a8b2bc', 'c2cad2', 'd6dce2'), (2.5, 2.6, 2.5)),
       4: (('08090b', '14161a', '22252b', '3a3e46'), ('0c0d10', '181a1f', '262930', '3c4048'), (.62, .60, .56)),
       5: (('22262b', '4c525a', '7a828c', 'aab2ba'), ('3a4048', '5a626c', '7c8690', 'a0a8b0'), (1.15, 1.12, 1.02)),
       6: (('0d0a06', '1e1a14', '4a3812', 'd8a93c'), ('1a150c', '6e5418', 'a8822a', 'e8c460'), (1.0, .86, .52))}
for k, (ku, ka, te) in KIT.items():
    im = o.copy(); im[kamuf] = ton(L[kamuf], ku); im[kask] = ton(L[kask], ka); im[don] = np.clip(o[don] * np.array(te), 0, 1) if k != 3 else np.clip(L[don][:, None] * np.array(te), 0, .93)
    Image.fromarray((np.clip(im, 0, 1) * 255).astype('u1')).save(A + f'models/kit{k}.jpg', quality=84)
# Seçim kutularının resimleri
for k in range(7): im = Image.open(A + (f'models/kit{k}.jpg' if k else 'models/asker.jpg')).crop((330, 20, 630, 320)).resize((128, 128), Image.LANCZOS); im.save(A + f'desen/k{k}.jpg', quality=88)
