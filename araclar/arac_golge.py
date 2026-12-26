# Araç modellerinin kuytularını karartır: her köşenin gökyüzünü ne kadar gördüğü hesaplanır, normalin boyuna yazılır (Renderer.VS okur).
# Büyük düz yüzler yakın kademede bölünür ki gölge düzgün dağılsın. Şehir arabalarının eski tekerleri de burada atılır (yerlerine teker.mdl çizilir).
# Kullanım: blender -b --factory-startup -P arac_golge.py -- <assets/models> [ad ...]   (yeniden çalıştırılabilir)
import sys, struct, numpy as np
from mathutils import Vector
from mathutils.bvhtree import BVHTree
a = sys.argv[sys.argv.index('--') + 1:]; C = a[0]; ADLAR = a[1:] or ['car_cip', 'car_buggy', 'car_sedan', 'car_suv', 'car_city', 'car_van', 'motor', 'teker']
r = np.random.default_rng(3); NI = 48; UZ = .75
def oku(p):
    b = open(p, 'rb').read(); n = struct.unpack_from('<i', b, 4)[0]; o = 8; P = []
    for _ in range(n):
        m, c = struct.unpack_from('<ii', b, o); o += 8; l = struct.unpack_from('<3i', b, o); o += 12
        v = np.frombuffer(b, '<f4', c * 8, o).reshape(c, 8).astype(float); o += c * 32; ix = np.frombuffer(b, '<u2', sum(l), o).astype(int); o += sum(l) * 2; k = np.r_[0, np.cumsum(l)]
        P.append([m, v, [ix[k[i]:k[i + 1]].reshape(-1, 3) for i in range(3)]])
    return P
def bol(v, T, en):   # en uzun kenarı en'den büyük üçgenleri ortadan böler
    v = list(v); T = [tuple(t) for t in T]; orta = {}; R = []
    while T:
        t = T.pop(); L = [np.linalg.norm(v[t[i]][:3] - v[t[(i + 1) % 3]][:3]) for i in range(3)]; i = int(np.argmax(L))
        alan = np.linalg.norm(np.cross(v[t[1]][:3] - v[t[0]][:3], v[t[2]][:3] - v[t[0]][:3])) / 2
        if L[i] <= en or alan < .009 or len(v) > 60000: R.append(t); continue
        p, q, s = t[i], t[(i + 1) % 3], t[(i + 2) % 3]; k = (min(p, q), max(p, q))
        if k not in orta: m = (v[p] + v[q]) / 2; m[3:6] /= np.linalg.norm(m[3:6]) + 1e-12; orta[k] = len(v); v.append(m)
        T += [(p, orta[k], s), (orta[k], q, s)]
    return np.array(v), np.array(R)
u = (np.arange(NI) + .5) / NI; f = np.arange(NI) * 2.39996; YON = np.c_[np.sqrt(u) * np.cos(f), np.sqrt(u) * np.sin(f), np.sqrt(1 - u)]
for ad in ADLAR:
    P = oku(f'{C}/{ad}.mdl')
    if ad in ('car_sedan', 'car_suv', 'car_city', 'car_van'): P = [p for p in P if not 30 <= p[0] < 70]
    for p in P: p[1][:, 3:6] /= np.linalg.norm(p[1][:, 3:6], axis=1, keepdims=True) + 1e-12
    if ad not in ('teker', 'motor'):
        for p in P:
            if p[0] in (0, 10, 70, 80, 90): v, t = bol(p[1], p[2][0], .26); p[1], p[2][0] = v, t
    topl = []
    for g in (range(len(P)) if ad == 'teker' else [None]):   # tekerler tek tek
        Q = [P[g]] if g is not None else P; X = []; I = []; o = 0
        for m, v, L in Q:
            if (m in (20, 21) or m >= 90) and ad != 'teker': continue   # cam ışığı geçirir
            X += [tuple(q) for q in v[:, :3]]; I += [tuple(int(k) + o for k in t) for t in L[0]]; o += len(v)
        if ad != 'teker': k = len(X); X += [(-6, 0, -6), (6, 0, -6), (6, 0, 6), (-6, 0, 6)]; I += [(k, k + 1, k + 2), (k, k + 2, k + 3)]
        ag = BVHTree.FromPolygons(X, I)
        for p in Q:
            v = p[1]; key = {}; ao = np.ones(len(v))
            for i in range(len(v)):
                k = tuple(np.round(v[i, :6], 2)); 
                if k in key: ao[i] = key[k]; continue
                n = v[i, 3:6]; t = np.cross(n, (0, 1, 0) if abs(n[1]) < .9 else (1, 0, 0)); t /= np.linalg.norm(t); b = np.cross(n, t); a_ = r.random() * 6.283; c, s = np.cos(a_), np.sin(a_); D = (YON[:, :1] * c - YON[:, 1:2] * s) * t + (YON[:, :1] * s + YON[:, 1:2] * c) * b + YON[:, 2:] * n
                q = Vector(v[i, :3] + n * .006); h = 0.
                for d in D:
                    z = ag.ray_cast(q, Vector(d), UZ)[3]
                    if z is not None: h += 1 - (z / UZ) ** .7
                ao[i] = key[k] = 1 - h / NI
            boy = np.clip(.16 + .90 * ao ** 1.15, .16, 1.) if p[0] < 90 or ad == 'teker' else np.ones(len(ao)); p[1][:, 3:6] *= boy[:, None]; topl.append(boy)
    with open(f'{C}/{ad}.mdl', 'wb') as w:
        w.write(b'MDL2' + struct.pack('<i', len(P)))
        for m, v, L in P: w.write(struct.pack('<5i', m, len(v), *(len(t) * 3 for t in L)) + v.astype('<f4').tobytes() + np.concatenate(L).astype('<u2').tobytes())
    b = np.concatenate(topl); print('GOLGE', ad, 'kose', len(b), 'ucgen', [sum(len(p[2][k]) for p in P) for k in range(3)], 'ortalama %.2f en az %.2f' % (b.mean(), b.min()))
