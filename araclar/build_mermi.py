# Yerdeki mermi kutuları: 0 9 mm, 1 5.56, 2 7.62, 3 12 kalibre. Üstü açık kutu, içinde sıra sıra fişek, yanında iki boşta fişek. Kendi modelimiz.
# Kullanım: python -P build_mermi.py <assets/models>
import sys, struct, math, numpy as np
from PIL import Image, ImageDraw, ImageFont
A = sys.argv[1]; r = np.random.default_rng(3)
# ad, kutu rengi, şerit, kutu (en, boy, derin), fişek çapı, kovan boyu, uç boyu, sıra
T = [('9 mm', (38, 52, 84), (214, 178, 60), (.150, .055, .100), .0125, .026, .013, (8, 5)), ('5.56', (62, 74, 44), (222, 214, 170), (.170, .075, .105), .0120, .042, .020, (9, 5)),
     ('7.62', (92, 70, 42), (236, 226, 196), (.180, .085, .115), .0145, .048, .024, (8, 5)), ('12 CAL', (120, 26, 22), (240, 232, 214), (.165, .075, .110), .0235, .052, 0, (5, 3))]
def F(n):
    for p in ('C:/Windows/Fonts/arialbd.ttf', 'C:/Windows/Fonts/Arial.ttf'):
        try: return ImageFont.truetype(p, n)
        except OSError: pass
    return ImageFont.load_default()
for i, (ad, renk, ser, (w, h, d), cap, kov, uc, (nx, nz)) in enumerate(T):
    im = Image.new('RGB', (256, 256), renk); D = ImageDraw.Draw(im)
    # 0..128: yan yüz (yazılı), 128..192: düz karton, 192..: fişek renkleri
    D.rectangle((0, 30, 256, 100), fill=tuple(int(c * .72) for c in renk)); D.rectangle((0, 24, 256, 30), fill=ser); D.rectangle((0, 100, 256, 106), fill=ser)
    f = F(54); b = D.textbbox((0, 0), ad, font=f); D.text((128 - (b[2] - b[0]) / 2, 65 - (b[1] + b[3]) / 2), ad, font=f, fill=ser)
    D.rectangle((0, 128, 256, 191), fill=tuple(int(c * .55) for c in renk))
    for k, c in enumerate([(214, 168, 78), (190, 112, 66) if i != 2 else (196, 120, 70), (176, 30, 26), (122, 92, 44)]):
        for x in range(64): t = .62 + .55 * math.sin(math.pi * x / 63) ** 1.5; D.line((k * 64 + x, 192, k * 64 + x, 255), fill=tuple(min(255, int(v * t)) for v in c))
    a = np.asarray(im, float); a = a + r.normal(0, 3, a.shape[:2])[..., None]; Image.fromarray(a.clip(0, 255).astype('u1')).save(f'{A}/mermi{i}.jpg', quality=94)
    V = []
    def dort(P, n, uv):
        for k in (0, 1, 2, 0, 2, 3): V.append((*P[k], *n, uv[k][0] / 256, uv[k][1] / 256))
    x, z = w / 2, d / 2; yz = [(4, 124), (252, 124), (252, 4), (4, 4)]; dz = [(4, 188), (252, 188), (252, 132), (4, 132)]
    dort([(-x, 0, z), (x, 0, z), (x, h, z), (-x, h, z)], (0, 0, 1), yz); dort([(x, 0, -z), (-x, 0, -z), (-x, h, -z), (x, h, -z)], (0, 0, -1), yz)
    dort([(x, 0, z), (x, 0, -z), (x, h, -z), (x, h, z)], (1, 0, 0), yz); dort([(-x, 0, -z), (-x, 0, z), (-x, h, z), (-x, h, -z)], (-1, 0, 0), yz)
    # iç taban ve geriye açılmış kapak
    y = h * .62; dort([(-x, y, z), (x, y, z), (x, y, -z), (-x, y, -z)], (0, 1, 0), dz)
    kx, ky = d * .75, d * .62; n = np.array((0, kx, ky)) / math.hypot(kx, ky)
    e = n * .003; ust = lambda s: [(s * x, h, -z), (-s * x, h, -z), (-s * x, h + ky, -z - kx), (s * x, h + ky, -z - kx)]
    dort(ust(-1), (0, n[1], n[2]), dz); dort([tuple(np.array(q) - e) for q in ust(1)], (0, -n[1], -n[2]), yz)
    def fisek(o, e1, e2, e3, m):   # e2: eksen
        o, e1, e2, e3 = (np.array(q, float) for q in (o, e1, e2, e3)); R = cap / 2
        prof = [(0, R, 0), (kov, R, 0)] + ([(kov, R * .8, 1), (kov + uc * .55, R * .62, 1), (kov + uc, .0004, 1)] if uc else [])
        if not uc: prof = [(0, R * 1.04, 0), (kov * .28, R * 1.04, 0), (kov * .28, R, 2), (kov, R * .96, 2), (kov, .0004, 2)]
        for (a0, r0, _), (a1, r1, c) in zip(prof, prof[1:]):
            for k in range(m):
                t0, t1 = k * 2 * math.pi / m, (k + 1) * 2 * math.pi / m; g = lambda a, q, t: o + e2 * a + (e1 * math.cos(t) + e3 * math.sin(t)) * q; nn = lambda t: e1 * math.cos(t) + e3 * math.sin(t) + e2 * ((r0 - r1) / max(1e-4, abs(a1 - a0)) if abs(a1 - a0) > 1e-5 else 3.); nn_ = lambda t: nn(t) / np.linalg.norm(nn(t))
                u = lambda t: (c * 64 + 4 + 56 * (.5 + .5 * math.cos(t))) / 256; P = [g(a0, r0, t0), g(a1, r1, t0), g(a1, r1, t1), g(a0, r0, t1)]; N_ = [nn_(t0), nn_(t0), nn_(t1), nn_(t1)]; U = [u(t0), u(t0), u(t1), u(t1)]
                for q in (0, 1, 2, 0, 2, 3): V.append((*P[q], *N_[q], U[q], .88))
    m = 6
    for a in range(nx):
        for b in range(nz):
            if i < 3 and (a + b * 3) % 11 == 7 and b == nz - 1: continue
            fisek((-x + (a + .5) * w / nx, y - .004 - (kov + uc - (h - y)) * .55, -z + (b + .5) * d / nz), (1, 0, 0), (0, 1, 0), (0, 0, 1), m)
    for s, an in ((x + .035, .5), (x + .02, 1.25)):
        e = (math.cos(an), 0, math.sin(an)); fisek((s - e[0] * .01, cap / 2, .02 + (an - .9) * .05), (0, 1, 0), e, (-e[2], 0, e[0]), 8)
    v = np.array(V, '<f4'); open(f'{A}/mermi{i}.mdl', 'wb').write(b'MDL1' + struct.pack('<iii', 1, 0, len(v)) + v.tobytes()); print(ad, len(v) // 3)
