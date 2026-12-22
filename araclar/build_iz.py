# Mermi izi dokusu (2x2 kare, 256 px): 0 taş/sıva, 1 sac, 2 tahta, 3 cam. Hesapla üretilir.
# Çizimde yüzeyle çarpılır (sonuç = yüzey * doku * 2): orta gri hiçbir şeyi değiştirmez, böylece iz her renge ve ışığa uyar.
# Kullanım: python -P build_iz.py <assets> [önizleme.png]
import sys, numpy as np
from PIL import Image, ImageDraw, ImageFilter
N = 256; g = (np.arange(N) + .5) / N * 2 - 1; X, Y = np.meshgrid(g, g); R = np.hypot(X, Y); TH = np.arctan2(Y, X); ss = lambda a, b, x: (lambda t: t * t * (3 - 2 * t))(np.clip((x - a) / (b - a), 0, 1))
def fbm(seed, k0=4, oc=5, gain=.55, sx=1):
    r = np.random.default_rng(seed); o = 0; w = 1; s = 0
    for i in range(oc): k = min(N, k0 * 2 ** i); o = o + w * np.asarray(Image.fromarray(r.random((k + 3, max(4, k // sx + 3))).astype('f4')).resize((N + 60, N + 60), Image.BICUBIC))[30:-30, 30:-30]; s += w; w *= gain
    return o / s
def ang(seed, n, a):   # açıya göre pürüzlü yarıçap
    r = np.random.default_rng(seed); return sum(a / (k ** .7) * np.sin(k * TH + r.uniform(0, 6.28)) * r.uniform(.5, 1) for k in range(2, n))
edge = 1 - ss(.80, .98, R); M = lambda im, v, a: im * (1 - a) + v * a
# taş: koyu delik, etrafında kırılmış açık renk çanak, kırıntı ve ince çatlak
n = fbm(1, 6); d = R + ang(2, 14, .09); im = np.full((N, N), .5); im = M(im, .40, (1 - ss(.45, .95, R + (n - .5) * .5)) * .55); can = 1 - ss(.44, .52, d); gy, gx = np.gradient(fbm(3, 8, 5, .6)); im = M(im, np.clip(.66 + (-gx - gy) * 9 - (X + Y) * -.22, .3, .95), can); im = M(im, .80, np.exp(-((d - .47) / .035) ** 2) * .5 * (X + Y > 0)); d2 = R + ang(4, 9, .04)
im = M(im, .22, 1 - ss(.20, .34, d2)); im = M(im, .03, 1 - ss(.13, .20, d2))
for a in (.5, 1.9, 2.8, 4.1, 5.3): q = np.abs((TH - a - .5 * (R - .4) * np.sin(a * 9) + np.pi) % (2 * np.pi) - np.pi) * R; im = M(im, .2, np.clip(1 - q / .014, 0, 1) * ss(.42, .5, R) * (1 - ss(.62, .85, R)))
tas = im
# sac: yuvarlak delik, parlak sıyrılmış kenar, içe çökük gölge
d = R + ang(6, 8, .015); im = np.full((N, N), .5); im = M(im, np.clip(.5 + (X + Y) * .32, .2, .8), 1 - ss(.35, .88, R)); boya = 1 - ss(.36, .42, R + ang(7, 18, .06)); im = M(im, .74 + .16 * (fbm(8, 20) - .5), boya); im = M(im, np.clip(.80 + (X + Y) * .55, .35, 1), np.exp(-((d - .27) / .055) ** 2)); im = M(im, .02, 1 - ss(.19, .235, d)); sac = im
# tahta: damar boyunca uzayan yarık ve açık renk kıymıklar
n = fbm(12, 8, 5, .6, 6).T if False else np.asarray(Image.fromarray(np.random.default_rng(12).random((90, 9)).astype('f4')).resize((N, N), Image.BICUBIC)); d = np.hypot(X * .52, Y * 1.15) + (n - .5) * .22; im = np.full((N, N), .5); im = M(im, .78 + .35 * (n - .5), 1 - ss(.30, .36, d)); im = M(im, .25, (1 - ss(.0, .05, np.abs(Y + (n - .5) * .08))) * (1 - ss(.3, .72, np.abs(X)))); d2 = np.hypot(X * .85, Y) + (n - .5) * .08; im = M(im, .22, 1 - ss(.19, .29, d2)); im = M(im, .03, 1 - ss(.12, .18, d2)); tahta = im
# cam: ezilmiş beyaz merkez, ışınsal ve halka çatlaklar
r = np.random.default_rng(21); L = Image.new('L', (N * 4, N * 4), 0); D = ImageDraw.Draw(L); c = N * 2; A = np.sort(np.linspace(0, 2 * np.pi, 17)[:-1] + r.uniform(-.14, .14, 16)); P = []
for a in A:
    p = [(c, c)]; e = r.uniform(.55, .93); b = a
    for t in np.linspace(.12, e, 7): b += r.uniform(-.05, .05); p.append((c + np.cos(b) * t * c, c + np.sin(b) * t * c))
    P.append(p); [D.line(p[i:i + 2], fill=int(255 - i * 26), width=max(2, 9 - i)) for i in range(7)]
for k, w in ((2, 7), (3, 5), (5, 4)):
    for i in range(16):
        if r.random() < .72: D.line([P[i][k], P[(i + 1) % 16][k]], fill=190 - k * 14, width=w)
L = np.asarray(L.resize((N, N), Image.LANCZOS)) / 255.; bz = 1 - ss(.10, .26, R + (fbm(22, 14) - .5) * .25); im = np.full((N, N), .5); im = M(im, 1., np.clip(L * 1.1 + bz * (.55 + .5 * fbm(23, 30)) + .10 * (1 - ss(.2, .7, R)), 0, 1)); im = M(im, .04, 1 - ss(.045, .075, R + ang(24, 8, .01))); cam = im
T = [M(np.full((N, N), .5), t, edge) for t in (tas, sac, tahta, cam)]; I = np.concatenate([np.concatenate(T[:2], 1), np.concatenate(T[2:], 1)], 0); rgb = np.repeat(I[..., None], 3, 2)
rgb = .5 + (rgb - .5) * np.where(rgb > .5, 1., 1.); Image.fromarray(np.round(np.clip(rgb, 0, 1) * 255).astype('u1')).save(sys.argv[1] + '/tex/iz.png', optimize=True)
if len(sys.argv) > 2:
    B = np.concatenate([np.concatenate([np.full((N, N, 3), c) for c in ((.62, .58, .52), (.22, .40, .68))], 1), np.concatenate([np.full((N, N, 3), c) for c in ((.58, .42, .26), (.22, .23, .25))], 1)], 0); Image.fromarray((np.clip(B * rgb * 2, 0, 1) * 255).astype('u1')).save(sys.argv[2])
