# El bombası modeli (kendi tasarımımız): yuvarlak gövde, tapa, kol ve pim halkası. Oyun ekseni, metre; merkez gövdenin ortası.
# Kullanım: python -P build_grenade.py <assets>
import sys, struct, math, numpy as np
from PIL import Image, ImageFilter
A = sys.argv[1]; T = []; rng = np.random.default_rng(4)
RING = []
def tri(a, b, c): T.append((a, b, c))
def lathe(prof, u0, u1, n=28, c=(0, 0, 0)):
    """prof: (yarıçap, y, v) listesi; normaller profilden, yumuşak."""
    P = np.array(prof, float); d = np.gradient(P[:, :2], axis=0); N = np.stack([d[:, 1], -d[:, 0]], 1); N /= np.linalg.norm(N, axis=1)[:, None] + 1e-9
    if N[len(N) // 2, 0] < 0: N = -N
    def V(i, k):
        t = 2 * math.pi * k / n; r, y, v = P[i]; return (c[0] + r * math.cos(t), c[1] + y, c[2] + r * math.sin(t), N[i, 0] * math.cos(t), N[i, 1], N[i, 0] * math.sin(t), u0 + (u1 - u0) * k / n, v)
    for i in range(len(P) - 1):
        for k in range(n):
            a, b, d_, e = V(i, k), V(i, k + 1), V(i + 1, k + 1), V(i + 1, k); tri(a, b, d_); tri(a, d_, e)
def strip(pts, w, th, u, v):
    """zx düzleminde değil xy düzleminde kıvrılan metal şerit (z genişlik)."""
    p = np.array(pts, float); d = np.gradient(p, axis=0); d /= np.linalg.norm(d, axis=1)[:, None]; n = np.stack([-d[:, 1], d[:, 0]], 1)
    for s in (1, -1):
        q = p + n * th * .5 * s
        for i in range(len(p) - 1):
            f = lambda j, z: (q[j, 0], q[j, 1], z, *(n[j] * s), 0, u + .1 * j / len(p), v + z)
            tri(f(i, -w), f(i + 1, -w), f(i + 1, w)); tri(f(i, -w), f(i + 1, w), f(i, w))
    for z in (w, -w):
        a, b = p + n * th * .5, p - n * th * .5
        for i in range(len(p) - 1):
            g = lambda q, j: (q[j, 0], q[j, 1], z, 0, 0, math.copysign(1, z), u, v); tri(g(a, i), g(a, i + 1), g(b, i + 1)); tri(g(a, i), g(b, i + 1), g(b, i))
def torus(c, R, r, u, v, n=24, m=8):
    def V(i, k):
        a, b = 2 * math.pi * i / n, 2 * math.pi * k / m; x, y = math.cos(a), math.sin(a); return (c[0] + (R + r * math.cos(b)) * x, c[1] + (R + r * math.cos(b)) * y, c[2] + r * math.sin(b), math.cos(b) * x, math.cos(b) * y, math.sin(b), u, v)
    for i in range(n):
        for k in range(m): tri(V(i, k), V(i + 1, k), V(i + 1, k + 1)); tri(V(i, k), V(i + 1, k + 1), V(i, k + 1))
# gövde: yarıçap 32 mm, ortasında kaynak dikişi; doku v 0..0.7 zeytin
b = []
for t in np.linspace(-math.pi / 2, math.pi / 2 * .74, 30):
    s = .0012 * math.exp(-(t / .05) ** 2); b.append(((.032 + s) * math.cos(t) + 1e-5, .033 * math.sin(t), .03 + .64 * (t + math.pi / 2) / math.pi / .87))
lathe(b, 0, 1, 40)
# tapa: koyu çelik bant v 0.75..1
f = lambda *a: [(r, y, .76 + .22 * i / len(a)) for i, (r, y) in enumerate(a)]
lathe(f((.0128, .028), (.0136, .0295), (.0136, .034), (.0128, .035)), 0, 1, 6); lathe(f((.0095, .033), (.0098, .0345), (.0098, .049), (.0088, .051), (.0001, .0512)), 0, 1, 24)
strip([(-.010, .0515), (.004, .0535), (.013, .0525), (.0215, .047), (.029, .036), (.0355, .020), (.0372, .004), (.0358, -.012)], .0062, .0014, .3, .87)
BODY = T; T = RING   # pim halkası ayrı parça: çekilince görünmez
torus((-.0205, .046, 0), .0112, .0011, .6, .97); lathe([(.0013, -.004, .97), (.0013, .004, .97)], 0, .1, 8, (-.0098, .045, 0))
D, Q = (np.array(t, '<f4').reshape(-1, 8) for t in (BODY, RING))
open(A + '/models/grenade.mdl', 'wb').write(b'MDL1' + struct.pack('<iii', 2, 0, len(D)) + D.tobytes() + struct.pack('<ii', 10, len(Q)) + Q.tobytes())
# doku
n = 512; ns = lambda k: np.asarray(Image.fromarray((rng.random((k, k)) * 255).astype('u1')).resize((n, n), Image.BICUBIC), float) / 255
N = ns(8) * .4 + ns(32) * .35 + ns(128) * .25; I = np.zeros((n, n, 3)); I[:] = np.array([74, 82, 46]) * (.72 + .5 * N)[..., None]
sc = (ns(200) > .88) & (ns(20) > .6); I[sc] = (120, 118, 100); y = np.arange(n) / n
I[(y > .475) & (y < .50)] = np.array([196, 160, 40]) * (.7 + .4 * N[(y > .475) & (y < .50)])[..., None]
I[y > .73] = (np.array([98, 98, 102]) * (.65 + .6 * N)[..., None])[y > .73]; I[y > .955] = (np.array([165, 165, 168]) * (.8 + .3 * N)[..., None])[y > .955]
Image.fromarray(np.clip(I, 0, 255).astype('u1')).filter(ImageFilter.GaussianBlur(.6)).save(A + '/models/grenade.jpg', quality=90); print('grenade tris', len(D) // 3)
