# Savaş bıçağı, sis ve flaş bombası (kendi tasarımımız). Oyun ekseni, metre; bıçakta kabza y boyunca, namlu yukarı.
import math
# Kullanım: python -P build_bicak.py <mdl çıktı klasörü> <doku klasörü>
import sys, struct, math, numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont
O, TX = sys.argv[1:3]; rng = np.random.default_rng(6); n = 512
def ns(k): return np.asarray(Image.fromarray((rng.random((k, k)) * 255).astype('u1')).resize((n, n), Image.BICUBIC), float) / 255
def yaz(ad, P):
    open(f'{O}/{ad}.mdl', 'wb').write(b'MDL1' + struct.pack('<i', len(P)) + b''.join(struct.pack('<ii', m, len(T) * 3) + np.array(T, '<f4').reshape(-1, 8).tobytes() for m, T in P)); print(ad, [len(T) for _, T in P])
def duz(T, a, b, c, ua, ub, uc):
    a, b, c = map(np.asarray, (a, b, c)); N = np.cross(b - a, c - a); N = N / (np.linalg.norm(N) + 1e-12); T.append(((*a, *N, *ua), (*b, *N, *ub), (*c, *N, *uc)))
def cark(T, prof, u0=0., u1=1., k=32, sert=False):
    """y ekseni çevresinde döndürme; prof: (yarıçap, y, v). sert: her basamak kendi normaliyle."""
    for (r0, y0, v0), (r1, y1, v1) in zip(prof, prof[1:]):
        d = np.array([y1 - y0, -(r1 - r0)]); d = d / (np.linalg.norm(d) + 1e-12)
        V = lambda r, y, v, i: (r * math.cos(2 * math.pi * i / k), y, r * math.sin(2 * math.pi * i / k), d[0] * math.cos(2 * math.pi * i / k), d[1], d[0] * math.sin(2 * math.pi * i / k), u0 + (u1 - u0) * i / k, v)
        for i in range(k):
            a, b, c, e = V(r0, y0, v0, i), V(r0, y0, v0, i + 1), V(r1, y1, v1, i + 1), V(r1, y1, v1, i); T += [(a, c, b), (a, e, c)]
# ---------------- bıçak: 17 cm bowie namlu, kan oluğu, testere sırt, balçak, boğumlu lastik kabza ----------------
T = []; Y0 = .066; L = .172; m = 40
sirt = lambda t: .0165 if t < .62 else .0165 - .0265 * ((t - .62) / .38) ** 1.6    # -z sırt, +z ağız (oyuncudan öne bakan ağız -z olsun diye çevrilir)
agiz = lambda t: -.0165 + (.0065 * ((t - .55) / .45) ** 2.2 if t > .55 else 0)
S = []
for i in range(m + 1):
    t = i / m; y = Y0 + L * t; b, k = sirt(t), agiz(t); g = max(b - k, 0); h = .0026 * (1 - .55 * t) if t < .97 else .0004; tst = .0022 * (i % 2) if .10 < t < .46 else 0; S.append((y, b - tst, b - tst - g * .30, k + g * .34, k, h, t))
for s in (1, -1):
    for p, q in zip(S, S[1:]):
        def V(e, j): return np.array([s * (e[5] * .75, e[5], e[5], .0)[j], e[0], -e[1 + j]])
        U = lambda e, j: (.02 + .70 * e[6], (.10, .32, .62, .98)[j] * .48)
        for j in range(3):
            a, b, c, d = V(p, j), V(q, j), V(q, j + 1), V(p, j + 1); f = ((a, b, c), (U(p, j), U(q, j), U(q, j + 1))), ((a, c, d), (U(p, j), U(q, j + 1), U(p, j + 1)))
            for v, u in f: duz(T, *(v if s < 0 else v[::-1]), *(u if s < 0 else u[::-1]))
for p, q in zip(S, S[1:]):   # sırt kalınlığı
    a, b = (np.array([x * p[5] * .75, p[0], -p[1]]) for x in (1, -1)); c, d = (np.array([x * q[5] * .75, q[0], -q[1]]) for x in (-1, 1)); duz(T, a, d, c, (.1, .05), (.1, .06), (.12, .06)); duz(T, a, c, b, (.1, .05), (.12, .06), (.12, .05))
_c, _s = math.cos(math.radians(145)), math.sin(math.radians(145)); T[:] = [tuple((_c * v[0] + _s * v[2], v[1], -_s * v[0] + _c * v[2], _c * v[3] + _s * v[5], v[4], -_s * v[3] + _c * v[5], *v[6:]) for v in q) for q in T]   # ağız öne, namlunun yüzü hafif oyuncuya
def oval(T, kes, u, v0, v1, k=20):
    """kes: (y, yarım en x, yarım derinlik z, z merkezi)"""
    R = []
    for y, a, b, cz in kes: R.append([(np.array([a * math.copysign(abs(math.cos(q)) ** .8, math.cos(q)), y, cz + b * math.copysign(abs(math.sin(q)) ** .8, math.sin(q))])) for q in np.arange(k) * 2 * math.pi / k])
    R = np.array(R); N = np.zeros_like(R)
    for i in range(len(R)): dy = R[min(i + 1, len(R) - 1)] - R[max(i - 1, 0)]; du = np.roll(R[i], -1, 0) - np.roll(R[i], 1, 0); q = np.cross(dy, du); N[i] = q / (np.linalg.norm(q, axis=1)[:, None] + 1e-12)
    vv = lambda i: v0 + (v1 - v0) * i / (len(R) - 1); W = lambda i, j: (*R[i, j % k], *N[i, j % k], u[0] + (u[1] - u[0]) * j / k, vv(i))
    for i in range(len(R) - 1):
        for j in range(k): T += [(W(i, j), W(i + 1, j + 1), W(i, j + 1)), (W(i, j), W(i + 1, j), W(i + 1, j + 1))]
    for i, s in ((0, -1), (len(R) - 1, 1)):
        c = R[i].mean(0)
        for j in range(k): q = [(*c, 0, s, 0, u[0], vv(i)), (*R[i, j], 0, s, 0, u[0], vv(i)), (*R[i, (j + 1) % k], 0, s, 0, u[0], vv(i))]; T.append(tuple(q if s < 0 else q[::-1]))
oval(T, [(.058, .0070, .030, -.004), (.060, .0085, .0325, -.004), (.066, .0085, .0325, -.004), (.068, .0070, .030, -.004)], (.02, .4), .86, .98)
kb = []
for i in range(46):
    y = -.062 + .120 * i / 45; b = .0021 * (abs((i % 5) - 2.5) < 1.6) * (4 < i < 42); e = .0014 * math.sin((y + .06) / .12 * math.pi * 2); kb.append((y, .0112 + b, .0152 + b + e, .001))
oval(T, kb, (0, 1), .52, .82); oval(T, [(-.070, .0100, .0135, .001), (-.068, .0118, .0158, .001), (-.062, .0118, .0158, .001)], (.45, .7), .86, .98)
yaz('bicak', [(0, T)])
I = np.zeros((n, n, 3)); N = ns(8) * .35 + ns(48) * .35 + ns(256) * .3; y, x = np.mgrid[0:n, 0:n] / n
I[:] = f = 0; I[:] = np.array([58, 60, 64]) * (.78 + .44 * N)[..., None]; e = (y > .325) & (y < .5); c = np.asarray(Image.fromarray((rng.random((8, n)) * 255).astype('u1')).resize((n, n), Image.BILINEAR), float) / 255; I[e] = (np.array([172, 176, 182]) * (.80 + .16 * c + .10 * N)[..., None])[e]
o = (y > .145) & (y < .185) & (x > .06) & (x < .5); I[o] *= .55; g = y > .51; I[g] = (np.array([30, 31, 30]) * (.75 + .5 * ns(200) )[..., None])[g]; I[y > .85] = (np.array([70, 71, 74]) * (.7 + .5 * N)[..., None])[y > .85]
im = Image.fromarray(I.clip(0, 255).astype('u1')); d = ImageDraw.Draw(im); [d.line((q, w, q + rng.integers(4, 30), w + rng.integers(-2, 3)), fill=(120, 122, 126)) for q, w in zip(rng.integers(5, 360, 60), rng.integers(8, 160, 60))]
im.filter(ImageFilter.GaussianBlur(.5)).save(TX + '/bicak.jpg', quality=92)
# ---------------- sis ve flaş: silindir gövde, tapa, kol, pim (çekilince görünmeyen parça) ----------------
def kutu(ad, R, H, bant, zemin, yazi, delik):
    T, Q = [], []; t0 = H * .5; c = .003
    P = [(.0001, -t0, .02), (R - c, -t0, .05), (R, -t0 + c, .07)]
    if delik:   # flaş: gövdede iki sıra delik oyuğu yerine boğum
        for y in np.linspace(-t0 + .012, t0 - .012, 7): P += [(R, y - .0052, 0), (R - .0022, y - .0040, 0), (R - .0022, y + .0040, 0), (R, y + .0052, 0)]
    P += [(R, t0 - c, 0), (R - c, t0, 0), (.0115, t0 + .001, 0)]; P = [(r, y, .07 + .66 * (y + t0) / H if .07 < 1 else v) for r, y, v in P]; cark(T, P)
    cark(T, [(.0115, t0, .78), (.0130, t0 + .002, .80), (.0130, t0 + .008, .84), (.0095, t0 + .010, .86), (.0095, t0 + .024, .93), (.0080, t0 + .026, .95), (.0001, t0 + .0262, .96)], k=20)
    p = np.array([(-.010, t0 + .0272), (.006, t0 + .0285), (.015, t0 + .0265), (R + .0035, t0 + .012), (R + .0048, t0 - .004), (R + .0045, t0 - H * .55)]); w = .0062
    for a, b in zip(p, p[1:]):
        dd = np.array([-(b - a)[1], (b - a)[0]]); dd = dd / np.linalg.norm(dd) * .0008
        for s in (1, -1):
            q = [np.array([*(e + dd * s), z]) for e, z in ((a, -w), (b, -w), (b, w), (a, w))]; u = [(.1, .80), (.2, .80), (.2, .9), (.1, .9)]; o = (0, 1, 2), (0, 2, 3)
            for i in o: i = i if s < 0 else i[::-1]; duz(T, *(q[j] for j in i), *(u[j] for j in i))
    for i in range(20):   # halka
        for k in range(6):
            V = lambda i, k: (lambda a, b: (-.021 + (.0112 + .0011 * math.cos(b)) * math.cos(a), t0 + .018 + (.0112 + .0011 * math.cos(b)) * math.sin(a), .0011 * math.sin(b), math.cos(b) * math.cos(a), math.cos(b) * math.sin(a), math.sin(b), .6, .985))(2 * math.pi * i / 20, 2 * math.pi * k / 6)
            Q += [(V(i, k), V(i + 1, k), V(i + 1, k + 1)), (V(i, k), V(i + 1, k + 1), V(i, k + 1))]
    yaz(ad, [(0, T), (10, Q)]); N = ns(8) * .4 + ns(40) * .3 + ns(160) * .3; I = np.zeros((n, n, 3)); I[:] = np.array(zemin) * (.80 + .36 * N)[..., None]; y = np.arange(n) / n
    for a, b in ((.52, .58),): I[(y > a) & (y < b)] = (np.array(bant) * (.85 + .25 * N)[..., None])[(y > a) & (y < b)]
    I[y > .77] = (np.array([96, 97, 100]) * (.6 + .6 * N)[..., None])[y > .77]; I[y > .97] = 170; im = Image.fromarray(I.clip(0, 255).astype('u1')); d = ImageDraw.Draw(im); F = ImageFont.truetype('arialbd.ttf', 40)
    for q in (0, 256): e = Image.new('L', (230, 60), 0); ImageDraw.Draw(e).text((115, 30), yazi, 255, F, 'mm'); e = e.transpose(Image.FLIP_TOP_BOTTOM).transpose(Image.FLIP_LEFT_RIGHT) if False else e.transpose(Image.FLIP_TOP_BOTTOM); im.paste(Image.new('RGB', e.size, tuple(bant)), (q + 13, 150), e)
    [d.line((a, b, a + rng.integers(3, 16), b + rng.integers(-2, 3)), fill=tuple(int(min(255, v * 1.7 + 20)) for v in zemin)) for a, b in zip(rng.integers(0, n, 50), rng.integers(20, 380, 50))]
    im.filter(ImageFilter.GaussianBlur(.5)).save(f'{TX}/{ad}.jpg', quality=90)
kutu('sis', .0285, .112, (214, 216, 212), (92, 100, 96), 'SİS', False)
kutu('flas', .0225, .104, (232, 190, 60), (44, 46, 48), 'FLAŞ', True)
