# Kan dokuları: efekt dokusunun (tex/fx.png) altına iki sıra daha ekler: 8-9 sıçrama, 10 birikinti, 11 damla, 12 pus; ekran kenarındaki kan (tex/kan_kenar.png).
# Kullanım: python -P build_kan.py <assets>      build_fx.py'den sonra; tekrar çalıştırılabilir. Hepsi hesapla üretilir.
import sys, numpy as np
from PIL import Image
A = sys.argv[1] + '/tex/'; N = 256; g = (np.arange(N) + .5) / N * 2 - 1; X, Y = np.meshgrid(g, g); R = np.hypot(X, Y); TH = np.arctan2(Y, X)
ss = lambda a, b, x: (lambda t: t * t * (3 - 2 * t))(np.clip((x - a) / (b - a), 0, 1))
def gur(s, k0, w, h, oc=5):
    r = np.random.default_rng(s); o = 0; t = 0
    for i in range(oc):
        k = min(w, k0 * 2 ** i); o = o + .55 ** i * np.asarray(Image.fromarray(r.random((k + 3, k + 3)).astype('f4')).resize((w + 60, h + 60), Image.BICUBIC))[30:30 + h, 30:30 + w]; t += .55 ** i
    return o / t
def leke(s, r0, dal, yon=0.):   # düzensiz gövde, saçılan damlalar; yon: bir yana savrulma
    r = np.random.default_rng(s); kenar = sum(r.uniform(.2, 1) / k * np.cos(k * TH + r.uniform(0, 6.28)) for k in range(2, 9)) * .10; a = 1 - ss(-.02, .035, R - r0 * (1 + kenar) - (gur(s, 8, N, N) - .5) * .14)
    for _ in range(dal):
        t = r.uniform(0, 6.283) if yon == 0 else r.normal(0, .55); d = r.uniform(r0 * .9, .92) ; c = (np.cos(t) * d, np.sin(t) * d); b = r.uniform(.012, .055) * (1.25 - d); uz = 1 + 2.4 * d * r.random()
        u = (X - c[0]) * np.cos(t) + (Y - c[1]) * np.sin(t); v = -(X - c[0]) * np.sin(t) + (Y - c[1]) * np.cos(t); a = np.maximum(a, 1 - ss(.7, 1.15, np.hypot(u / uz, v) / b))
    return a * (1 - ss(.93, .99, R))
def kare(a, koyu): L = np.clip(koyu, 0, 1); return np.dstack([L, L, L, np.clip(a, 0, 1)])
n = gur(3, 5, N, N); a8, a9 = leke(5, .30, 60), leke(9, .22, 75, 1.)
pool = 1 - ss(-.015, .03, R - .74 * (1 + .10 * np.cos(2 * TH + 1) + .07 * np.cos(3 * TH + 4) + .04 * np.cos(5 * TH)) - (n - .5) * .16)
# Birikintide göğün yansıması: bir yanda ıslak parlaklık
par = np.exp(-((X + .22) ** 2 / .05 + (Y + .30 + .15 * X) ** 2 / .006)) * .9; pus = (1 - ss(.15, .95, R + (gur(17, 5, N, N) - .5) * 1.1)) * (1 - ss(.7, .98, R))
S = [kare(a8, .72 + .5 * n), kare(a9, .72 + .5 * n), kare(pool, .55 + .45 * n + par * 1.2), kare(1 - ss(.55, .75, R), .8 + 0 * R), kare(pus * .9, .9 + 0 * R)] + [np.zeros((N, N, 4))] * 3
ust = np.asarray(Image.open(A + 'fx.png').convert('RGBA'))[:512]; alt = (np.concatenate([np.concatenate(S[:4], 1), np.concatenate(S[4:], 1)], 0) * 255 + .5).astype('u1')
Image.fromarray(np.concatenate([ust, alt]), 'RGBA').save(A + 'fx.png', optimize=True)
# Ekran kenarı: ortası boş, köşelere doğru koyulaşan, düzensiz kan
W, H = 640, 320; x, y = np.meshgrid((np.arange(W) + .5) / W * 2 - 1, (np.arange(H) + .5) / H * 2 - 1); d = (np.abs(x) ** 2.6 + np.abs(y) ** 2.6) ** (1 / 2.6)
q = gur(31, 6, W, H, 6); a = ss(.72, 1.16, d + (q - .5) * .55) * .92; dam = ss(.60, .66, gur(33, 26, W, H, 3)) * ss(.80, 1.0, d); a = np.clip(a + dam * .5, 0, 1); k = .55 + .6 * q
Image.fromarray((np.dstack([.52 * k, .015 * k, .015 * k, a]).clip(0, 1) * 255 + .5).astype('u1'), 'RGBA').save(A + 'kan_kenar.png', optimize=True)
