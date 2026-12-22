# Yeni silahların son işlemi: koyu dokular biraz açılır; KT-21'in rayına kırmızı nokta nişangâh (kendi modelimiz) takılır.
# Kullanım: python -P silah_son.py <ham klasör> <çıktı klasörü>
import sys, struct, math, numpy as np
from PIL import Image
A, O = sys.argv[1:3]
def oku(n):
    b = open(f'{A}/{n}.mdl', 'rb').read(); k = struct.unpack_from('<i', b, 4)[0]; o = 8; R = {}
    for _ in range(k): m, c = struct.unpack_from('<ii', b, o); o += 8; R[m] = np.frombuffer(b, '<f4', c * 8, o).reshape(-1, 8).copy(); o += c * 32
    return R
def yaz(n, R): open(f'{O}/{n}.mdl', 'wb').write(b'MDL1' + struct.pack('<i', len(R)) + b''.join(struct.pack('<ii', m, len(v)) + v.astype('<f4').tobytes() for m, v in sorted(R.items())))
for n, g in (('tec9', 1.45), ('mac10', 1.4), ('bullpup', 1.5), ('m14', 1.1)):
    a = np.asarray(Image.open(f'{A}/{n}.jpg').convert('RGB'), float) / 255; a = 1 - (1 - a) ** g if g > 1.2 else a * g; im = Image.fromarray((a * 255).clip(0, 255).astype('u1'))
    if n == 'bullpup':   # nişangâhın düz koyu rengi için dokunun köşesinde 12 piksellik alan
        q = np.asarray(im).copy(); q[:14, :14] = (44, 45, 48); im = Image.fromarray(q)
    im.save(f'{O}/{n}.jpg', quality=92)
R = oku('bullpup'); T = []
def dort(a, b, c, d, dis):
    a, b, c, d = map(np.asarray, (a, b, c, d)); n = np.cross(b - a, c - a); n = n / np.linalg.norm(n)
    if n @ np.asarray(dis) < 0: b, d = d, b; n = -n
    for t in ((a, b, c), (a, c, d)): T.extend((*p, *n, .012, .012) for p in t)
def kutu(x0, y0, z0, x1, y1, z1):
    for e in range(3):
        for s in (0, 1):
            k = [(u, v) for u, v in ((0, 0), (1, 0), (1, 1), (0, 1))]; P = []
            for u, v in k: q = [0, 0, 0]; q[e] = s; q[(e + 1) % 3] = u; q[(e + 2) % 3] = v; P.append([(x0, x1)[q[0]], (y0, y1)[q[1]], (z0, z1)[q[2]]])
            d = [0, 0, 0]; d[e] = 1 if s else -1; dort(*P, d)
YC, ZC = .1690, .055   # camın ortası
kutu(-.0135, .1425, ZC - .024, .0135, .1500, ZC + .024); kutu(-.017, .144, ZC - .012, -.0135, .149, ZC + .012); kutu(.0135, .1445, ZC - .006, .0205, .1495, ZC + .006)
def cerceve(k, z0, z1, n=32):   # köşeleri yuvarlak boru: iç 25x24 mm
    P = lambda a, w, h: (math.copysign(abs(math.cos(a)) ** .55, math.cos(a)) * w, YC + math.copysign(abs(math.sin(a)) ** .55, math.sin(a)) * h)
    for i in range(n):
        a, b = 2 * math.pi * i / n, 2 * math.pi * (i + 1) / n; o0, o1, i0, i1 = P(a, .0158, .0200), P(b, .0158, .0200), P(a, .0133, .0168), P(b, .0133, .0168); m = np.array([math.cos((a + b) / 2), math.sin((a + b) / 2), 0])
        dort((*o0, z0), (*o1, z0), (*o1, z1), (*o0, z1), m); dort((*i0, z0), (*i1, z0), (*i1, z1), (*i0, z1), -m)
        for z, s in ((z0, -1), (z1, 1)): dort((*o0, z), (*o1, z), (*i1, z), (*i0, z), (0, 0, s))
cerceve(0, ZC - .016, ZC + .016)
R[0] = np.vstack([R[0], np.array(T, '<f4')]); yaz('bullpup', R)
for n in ('tec9', 'mac10'): yaz(n, oku(n))
# MD-14: dürbün rayı sökülür, yoksa delikli gezden bakınca arpacığın önünü kapatır
R = oku('m14'); V = R[0].reshape(-1, 3, 8); k = (V[:, :, 1].max(1) > .0815) & (V[:, :, 2].min(1) > .045) & (V[:, :, 2].max(1) < .172); R[0] = V[~k].reshape(-1, 8)
for v in R.values(): v[:, 0] = .0089 - v[:, 0]; v[:, 3] *= -1   # ortalanır; kurma kolu gerçekteki gibi sağda olsun
yaz('m14', R); print('ray', k.sum())
print('nisangah ucgen', len(T) // 3)
