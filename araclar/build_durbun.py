# Dürbünler (1x 2x 3x 4x 6x 8x; kendi modellerimiz) ve çantadaki resimleri. Yerel ölçü: (0,0,0) silahın rayı, -z namlu, y yukarı.
# KT-21'in modele gömülü kırmızı noktası da burada sökülür: artık o da takılıp çıkarılan 1x.
# Kullanım: python -P build_durbun.py <assets>
import sys, struct, math, numpy as np
from PIL import Image, ImageDraw
A = sys.argv[1] if len(sys.argv) > 1 else "."; PI = math.pi
# Doku: 8 renkli hücre (4x2, 32 piksel)
RENK = [(38, 40, 44), (24, 25, 28), (70, 73, 78), (92, 120, 150), (46, 22, 60), (200, 60, 30), (225, 225, 228), (96, 88, 70)]
SIYAH, KOYU, METAL, CAM, MOR, TURUNCU, BEYAZ, KUM = range(8)
im = Image.new('RGB', (128, 64)); d = ImageDraw.Draw(im); g = np.random.default_rng(3)
for i, c in enumerate(RENK): d.rectangle((i % 4 * 32, i // 4 * 32, i % 4 * 32 + 31, i // 4 * 32 + 31), fill=c)
a = np.asarray(im, float); im = Image.fromarray((a + g.normal(0, 2.2, a.shape[:2])[..., None]).clip(0, 255).astype('u1'))
uv = lambda m: ((m % 4 * 32 + 16) / 128, (m // 4 * 32 + 16) / 64)
class M:
    def __init__(s): s.T = []
    def uc(s, p, n, m): s.T.extend((*map(float, q), *map(float, k), *uv(m)) for q, k in zip(p, n))
    def dort(s, a, b, c, d, dis, m):
        a, b, c, d = map(np.asarray, (a, b, c, d)); n = np.cross(b - a, c - a); n = n / np.linalg.norm(n)
        if n @ np.asarray(dis, float) < 0: b, d = d, b; n = -n
        s.uc((a, b, c), (n,) * 3, m); s.uc((a, c, d), (n,) * 3, m)
    def kutu(s, x0, y0, z0, x1, y1, z1, m):
        lo, hi = (x0, y0, z0), (x1, y1, z1)
        for e in range(3):
            for k in (0, 1):
                P = []
                for u, v in ((0, 0), (1, 0), (1, 1), (0, 1)): q = [0] * 3; q[e] = k; q[(e + 1) % 3] = u; q[(e + 2) % 3] = v; P.append([hi[i] if q[i] else lo[i] for i in range(3)])
                n = [0] * 3; n[e] = 1 if k else -1; s.dort(*P, n, m)
    def torna(s, prof, m, yon='z', c=(0, 0, 0), n=20):
        """prof: (eksen boyunca yer, yarıçap[, malzeme]); köşeler sert, yan yüzler yumuşak."""
        def P(t, r, a):
            u, v = math.cos(a) * r, math.sin(a) * r
            return np.array({'z': (u, v, t), 'y': (u, t, v), 'x': (t, u, v)}[yon]) + c
        for p, q in zip(prof, prof[1:]):
            dz, dr = q[0] - p[0], q[1] - p[1]; l = math.hypot(dz, dr) or 1; mm = q[2] if len(q) > 2 else m
            for i in range(n):
                a, b = 2 * PI * i / n, 2 * PI * (i + 1) / n
                N = lambda w: (P(-dr / l, dz / l, w) - c) * (1 if dz >= 0 else -1) * (1 if dz else 1)
                A0, A1, B0, B1 = P(p[0], p[1], a), P(q[0], q[1], a), P(p[0], p[1], b), P(q[0], q[1], b)
                for tri, nr in (((A0, A1, B1), (N(a), N(a), N(b))), ((A0, B1, B0), (N(a), N(b), N(b)))):
                    f = np.cross(tri[1] - tri[0], tri[2] - tri[0])
                    if np.linalg.norm(f) < 1e-12: continue
                    if f @ sum(nr) < 0: tri = (tri[0], tri[2], tri[1]); nr = (nr[0], nr[2], nr[1])
                    s.uc(tri, nr, mm)
    def cam(s, z, r, y, yon, m, n=20):
        for i in range(n):
            a, b = 2 * PI * i / n, 2 * PI * (i + 1) / n; t = [(0, y, z), (math.cos(a) * r, y + math.sin(a) * r, z), (math.cos(b) * r, y + math.sin(b) * r, z)]
            s.uc(t if yon > 0 else (t[0], t[2], t[1]), ((0, 0, yon),) * 3, m)
def halka(o, z, r, y): o.torna(((-.006, r * .9), (-.006, r + .0035), (.006, r + .0035), (.006, r * .9)), SIYAH, c=(0, y, z)); o.kutu(-.010, 0, z - .006, .010, y - r * .8, z + .006, SIYAH); o.kutu(.010, .001, z - .004, .0145, .007, z + .004, METAL); o.kutu(-r - .006, y - .003, z - .004, r + .006, y + .003, z + .004, KOYU)
def borulu(y, prof, on, arka, tepe, halkalar, yan=False):
    o = M(); o.torna(prof, SIYAH, c=(0, y, 0)); o.cam(on[0], on[1], y, -1, MOR); o.cam(arka[0], arka[1], y, 1, CAM); r = tepe[1]; z = tepe[0]
    o.kutu(-r, y - r, z - .013, r, y + r, z + .013, SIYAH)
    for yn, s in (('y', 1), ('x', 1)) + ((('x', -1),) if yan else ()):
        R = tepe[2] * (1.25 if s < 0 else 1); P = [(s * r, R * .8), (s * (r + .004), R * .8, KOYU), (s * (r + .004), R, KOYU), (s * (r + tepe[3]), R, KOYU), (s * (r + tepe[3]), 0, METAL)]; o.torna(P, KOYU, yon=yn, c=(0, y, z), n=14)
        o.kutu(*((-.001, y + r + tepe[3], z - R * .9, .001, y + r + tepe[3] + .0004, z) if yn == 'y' else (sorted((s * (r + tepe[3]), s * (r + tepe[3] + .0004)))[0], y - .001, z - R * .9, max(s * (r + tepe[3]), s * (r + tepe[3] + .0004)), y + .001, z)), BEYAZ)
    for q, rr in halkalar: halka(o, q, rr, y)
    return o
K = []
# 1x: açık çerçeveli kırmızı nokta
o = M(); H = .025; o.kutu(-.0165, -.0035, -.026, .0165, .0062, .030, SIYAH); o.kutu(-.0200, -.001, -.012, -.0165, .005, .012, KOYU); o.kutu(.0165, .0002, -.006, .0225, .0055, .006, METAL)
for q in (-.0095, 0, .0095): o.kutu(q - .0034, -.0012, .030, q + .0034, .0040, .0312, METAL if q else KOYU)   # arkadaki düğmeler
o.kutu(-.0120, .0062, .016, -.0040, .0070, .026, KOYU); o.kutu(.0040, .0062, .016, .0120, .0070, .026, KOYU)
P = lambda a, w, h: (math.copysign(abs(math.cos(a)) ** .55, math.cos(a)) * w, H + math.copysign(abs(math.sin(a)) ** .55, math.sin(a)) * h); n = 32
for i in range(n):
    a, b = 2 * PI * i / n, 2 * PI * (i + 1) / n; o0, o1, i0, i1 = P(a, .0222, .0204), P(b, .0222, .0204), P(a, .0192, .0176), P(b, .0192, .0176); m = np.array([math.cos((a + b) / 2), math.sin((a + b) / 2), 0]); u, v = -.016, .016
    o.dort((*o0, u), (*o1, u), (*o1, v), (*o0, v), m, SIYAH); o.dort((*i0, u), (*i1, u), (*i1, v), (*i0, v), -m, KOYU)
    for z, s in ((u, -1), (v, 1)): o.dort((*o0, z), (*o1, z), (*i1, z), (*i0, z), (0, 0, s), SIYAH)
K.append(o)
# 2x: kısa, tombul
o = borulu(.030, [(.044, .0150), (.044, .0185), (.028, .0185, KOYU), (.024, .0165), (-.026, .0165), (-.030, .0200), (-.052, .0200), (-.052, .0165)], (-.049, .0168), (.041, .0152), (-.002, .0165, .008, .007), []); o.kutu(-.0125, 0, -.030, .0125, .016, .026, SIYAH); o.kutu(.0125, .002, -.016, .017, .009, .010, METAL); K.append(o)
# 3x: köşeli gövde, üstünde ışık toplayan turuncu çubuk
o = M(); y = .032; o.torna([(.066, .0135), (.066, .0170), (.046, .0170, KOYU), (.034, .0135)], SIYAH, c=(0, y, 0)); o.torna([(-.040, .0170), (-.048, .0215), (-.074, .0215), (-.074, .0180)], SIYAH, c=(0, y, 0)); o.cam(-.070, .0182, y, -1, MOR); o.cam(.063, .0137, y, 1, CAM)
for (z0, w0, h0), (z1, w1, h1) in (((.040, .012, .012), (.012, .0175, .0165)), ((.012, .0175, .0165), (-.036, .0175, .0165)), ((-.036, .0175, .0165), (-.046, .0195, .0195))):
    A0 = [(-w0, y - h0), (-w0 * .55, y + h0), (w0 * .55, y + h0), (w0, y - h0)]; B0 = [(-w1, y - h1), (-w1 * .55, y + h1), (w1 * .55, y + h1), (w1, y - h1)]
    for i in range(4): j = (i + 1) % 4; dx = (A0[i][0] + A0[j][0], A0[i][1] + A0[j][1] - 2 * y, 0); o.dort((*A0[i], z0), (*A0[j], z0), (*B0[j], z1), (*B0[i], z1), dx, SIYAH)
o.kutu(-.0028, y + .0160, -.034, .0028, y + .0195, .014, TURUNCU); o.kutu(-.0115, 0, -.032, .0115, .018, .024, KOYU); o.kutu(-.0165, .001, -.022, -.0115, .008, .012, METAL); K.append(o)
# 4x, 6x, 8x: ince borulu keskin nişancı dürbünleri; büyüdükçe ön camı ve boyu büyür
K.append(borulu(.034, [(.098, .0150), (.098, .0180), (.070, .0180, KOYU), (.058, .0125), (-.050, .0125), (-.074, .0190), (-.104, .0190), (-.104, .0165)], (-.100, .0168), (.094, .0152), (.004, .0140, .0095, .010), [(.036, .0125), (-.032, .0125)]))
K.append(borulu(.040, [(.120, .0165), (.120, .0200), (.108, .0200, KOYU), (.106, .0185), (.082, .0200, KOYU), (.068, .0140), (-.056, .0140), (-.090, .0245), (-.140, .0245), (-.140, .0215)], (-.134, .0218), (.115, .0168), (.006, .0155, .0115, .013), [(.042, .014), (-.036, .014)], True))
K.append(borulu(.047, [(.140, .0180), (.140, .0225), (.124, .0225, KOYU), (.122, .0205), (.096, .0225, KOYU), (.078, .0160), (-.060, .0160), (-.100, .0300), (-.142, .0300), (-.144, .0315), (-.190, .0315, KOYU), (-.190, .0290)], (-.150, .0292), (.134, .0183), (.008, .0180, .0140, .017), [(.046, .016), (-.040, .016)], True))
def ciz(V, n, w=256):
    """Çantadaki resim: yandan, hafif önden ve üstten."""
    S = 3; W = w * S; Y, X = math.radians(-52), math.radians(20); cy, sy, cx, sx = math.cos(Y), math.sin(Y), math.cos(X), math.sin(X)
    R = np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]]) @ np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]]); P = V[:, :3] @ R.T; N = V[:, 3:6] @ R.T; o = (P.min(0) + P.max(0)) / 2; k = W * .9 / max(np.ptp(P[:, 0]), np.ptp(P[:, 1])); Q = (P - o) * k * [1, -1, 1] + [W / 2, W / 2, 0]; I = np.zeros((W, W, 4)); Z = np.full((W, W), -1e9); L = np.array([-.45, .75, .5]); L /= np.linalg.norm(L); doku = np.asarray(im, float)
    for t in range(0, len(V), 3):
        q = Q[t:t + 3]; x0, y0 = np.floor(q[:, :2].min(0)).astype(int).clip(0); x1, y1 = np.ceil(q[:, :2].max(0)).astype(int).clip(0, W - 1); D = (q[1, 0] - q[0, 0]) * (q[2, 1] - q[0, 1]) - (q[2, 0] - q[0, 0]) * (q[1, 1] - q[0, 1])
        if abs(D) < 1e-6 or x1 < x0 or y1 < y0: continue
        gy, gx = np.mgrid[y0:y1 + 1, x0:x1 + 1]; b = ((gx - q[0, 0]) * (q[2, 1] - q[0, 1]) - (q[2, 0] - q[0, 0]) * (gy - q[0, 1])) / D; c = ((q[1, 0] - q[0, 0]) * (gy - q[0, 1]) - (gx - q[0, 0]) * (q[1, 1] - q[0, 1])) / D; a = 1 - b - c; z = a * q[0, 2] + b * q[1, 2] + c * q[2, 2]; M_ = (a >= -1e-4) & (b >= -1e-4) & (c >= -1e-4) & (z > Z[y0:y1 + 1, x0:x1 + 1])
        if not M_.any(): continue
        nn = a[..., None] * N[t] + b[..., None] * N[t + 1] + c[..., None] * N[t + 2]; nn /= np.linalg.norm(nn, axis=2, keepdims=True) + 1e-9; dif = (nn @ L).clip(0); hv = L + [0, 0, 1]; hv = hv / np.linalg.norm(hv); sp = (nn @ hv).clip(0) ** 28; kol = doku[int(V[t, 7] * 64), int(V[t, 6] * 128)]
        r = kol * (.85 + 1.5 * dif)[..., None] + 120 * sp[..., None] + 26 * (1 - nn[..., 2:3].clip(0, 1)) ** 2; Z[y0:y1 + 1, x0:x1 + 1][M_] = z[M_]; I[y0:y1 + 1, x0:x1 + 1][M_] = np.concatenate([r, np.full(r.shape[:2] + (1,), 255)], 2)[M_]
    Image.fromarray(I.clip(0, 255).astype('u1'), 'RGBA').resize((w, w), Image.LANCZOS).save(f'{A}/canta/{n}.png', optimize=True)
if __name__ == '__main__':
    for i, o in enumerate(K):
        V = np.array(o.T, '<f4'); open(f'{A}/models/durbun{i}.mdl', 'wb').write(b'MDL1' + struct.pack('<iii', 1, 0, len(V)) + V.tobytes()); im.save(f'{A}/models/durbun{i}.jpg', quality=95, subsampling=0); ciz(V, f'durbun{i}'); print(i, len(V) // 3, V[:, :3].min(0).round(3), V[:, :3].max(0).round(3))
    # KT-21: gömülü nişangâh sökülür
    f = f'{A}/models/bullpup.mdl'; b = open(f, 'rb').read(); k, = struct.unpack_from('<i', b, 4); p = 8; C = b[:8]; at = 0
    for _ in range(k):
        m, c, *L = struct.unpack_from('<5i', b, p); V = np.frombuffer(b, '<f4', c * 8, p + 20).reshape(-1, 8); q = p + 20 + c * 32; I = np.frombuffer(b, '<u2', sum(L), q); p = q + 2 * sum(L); Y_ = []; s = 0
        for l in L:
            T = I[s:s + l].reshape(-1, 3); s += l; x = V[T]; sok = (m == 0) & (x[..., 6].max(1) < .02) & (x[..., 7].max(1) < .02) & (x[..., 1].min(1) > .14); at += sok.sum(); Y_.append(T[~sok])
        C += struct.pack('<5i', m, c, *(t.size for t in Y_)) + V.tobytes() + b''.join(t.astype('<u2').tobytes() for t in Y_)
    open(f, 'wb').write(C); print('sokulen', at)
