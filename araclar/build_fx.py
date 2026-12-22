# Efekt dokusu (4x2 kare, 256 px): 0-1 duman, 2 alev, 3 namlu yıldızı / 4 yandan namlu alevi, 5 parıltı, 6 halka, 7 parça. Hepsi hesapla üretilir.
# Kullanım: python -P build_fx.py <assets>
import sys, numpy as np
from PIL import Image
N = 256; g = (np.arange(N) + .5) / N * 2 - 1; X, Y = np.meshgrid(g, g); R = np.hypot(X, Y); TH = np.arctan2(Y, X); ss = lambda a, b, x: (lambda t: t * t * (3 - 2 * t))(np.clip((x - a) / (b - a), 0, 1))
def fbm(seed, k0=3, oc=6, gain=.55):
    r = np.random.default_rng(seed); o = 0; w = 1; s = 0
    for i in range(oc):
        k = min(N, k0 * 2 ** i); im = Image.fromarray(r.random((k + 3, k + 3)).astype('f4')).resize((N + 60, N + 60), Image.BICUBIC); o = o + w * np.asarray(im)[30:30 + N, 30:30 + N]; s += w; w *= gain
    return o / s
def warp(im, a, b): yy = np.clip((np.arange(N)[:, None] + a).astype(int), 0, N - 1); xx = np.clip((np.arange(N)[None] + b).astype(int), 0, N - 1); return im[yy, xx]
def tile(rgb, a): return np.dstack([np.broadcast_to(np.asarray(rgb, float), (N, N, 3)) if np.ndim(rgb) < 3 else rgb, a])
def smoke(s):   # yumuşak, kabarık
    n = warp(fbm(s, 4, 5, .42), 26 * (fbm(s + 1) - .5), 26 * (fbm(s + 2) - .5)); d = R + (n - .5) * .85; a = (1 - ss(.32, .88, d)) * (1 - ss(.75, .98, R))
    gy, gx = np.gradient(n); li = np.clip(.74 + (-gy - gx * .6) * 9 - Y * .16 + (n - .5) * .5, .25, 1.05); return tile(np.repeat(li[..., None], 3, 2), a * .95)
def ramp(t):
    k = np.array([0, .25, .5, .75, 1]); C = np.array([(.25, .02, 0), (.75, .13, .01), (1, .42, .05), (1, .78, .28), (1, .97, .8)]); return np.stack([np.interp(t, k, C[:, i]) for i in range(3)], -1)
n = warp(fbm(11, 4, 6, .5), 55 * (fbm(12) - .5), 55 * (fbm(13) - .5)); t = np.clip(1.35 - R * 1.25 - np.abs(n - .5) * 3.6 + .2, 0, 1); fire = tile(ramp(t), ss(.02, .5, t) * (1 - ss(.72, .97, R)))
rr = np.random.default_rng(5); st = np.zeros((N, N))
for a0, L, w in [(.3, .95, .16), (1.4, .7, .13), (2.35, .9, .15), (3.5, .75, .14), (4.4, .95, .16), (5.45, .7, .13), (.9, .45, .1), (2.9, .45, .1), (5., .4, .1)]:
    d = np.abs((TH - a0 + np.pi) % (2 * np.pi) - np.pi); st = np.maximum(st, np.clip(1 - d / (w * (1.25 - R * .6)), 0, 1) ** .8 * np.clip(1 - R / L, 0, 1) ** .7)
t = np.clip((st + 1.3 * np.exp(-(R / .2) ** 2)) * (.65 + .7 * fbm(21, 6)), 0, 1); star = tile(ramp(np.clip(t * 1.1 + .15, 0, 1)), ss(.03, .4, t))
u = (X + 1) / 2; h = .10 + .62 * np.sin(np.clip(u, 0, 1) ** .6 * np.pi) * (1 - u * .45); nn = fbm(31, 5); t = np.clip((1 - np.abs(Y + (nn - .5) * .5 * u) / h) * 1.5, 0, 1) * (1 - ss(.55, .98, u + (nn - .5) * .5)); side = tile(ramp(np.clip(t * 1.05 + .1 - u * .15, 0, 1)), ss(.03, .5, t))
glow = tile((1, 1, 1), np.clip(np.exp(-(R / .38) ** 2) - .0015 / 1, 0, 1) * (1 - ss(.8, 1, R))); ring = tile((1, 1, 1), np.clip(np.exp(-((R - .82) / .07) ** 2) + .18 * (R < .82) + np.exp(-(R / .09) ** 2), 0, 1) * (1 - ss(.93, 1, R)))
q = np.maximum(np.abs(X * .8 + Y * .3), np.abs(Y * .9 - X * .25)) + (fbm(41) - .5) * .6; chunk = tile(np.repeat((.5 + .7 * fbm(42, 5))[..., None], 3, 2), 1 - ss(.55, .62, q))
S = [smoke(51), smoke(61), fire, star, side, glow, ring, chunk]; I = np.concatenate([np.concatenate(S[:4], 1), np.concatenate(S[4:], 1)], 0)
Image.fromarray((np.clip(I, 0, 1) * 255 + .5).astype('u1'), 'RGBA').save(sys.argv[1] + '/tex/fx.png', optimize=True)
B = np.full(I.shape[:2] + (3,), .35); Image.fromarray((np.clip(B * (1 - I[..., 3:]) + I[..., :3] * I[..., 3:], 0, 1) * 255).astype('u1')).save(sys.argv[2])
