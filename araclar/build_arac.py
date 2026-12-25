# Araç modellerinin (car_*.mdl, CC0) tekerleklerini ayrı parçalara böler: 30-40 arka, 50-60 ön (ön taraf +z).
# Aynı dosyanın üstüne yazar; bölünmüş dosyaya dokunmaz. Kullanım: python -P build_arac.py <assets/models>
import struct, sys, numpy as np
from scipy.sparse import coo_matrix
from scipy.sparse.csgraph import connected_components as cc
A = sys.argv[1]
def oku(p):
    b = open(p, 'rb').read(); n = struct.unpack_from('<i', b, 4)[0]; o = 8; P = []
    for _ in range(n):
        m, c = struct.unpack_from('<ii', b, o); o += 8; l = struct.unpack_from('<3i', b, o); o += 12
        v = np.frombuffer(b, '<f4', c * 8, o).reshape(c, 8); o += c * 32; ix = np.frombuffer(b, '<u2', sum(l), o).astype(int); o += sum(l) * 2; P.append((m, v, l, ix))
    return b[:4], P
def yaz(p, sihir, P):
    with open(p, 'wb') as f:
        f.write(sihir + struct.pack('<i', len(P)))
        for m, v, L in P: f.write(struct.pack('<5i', m, len(v), *(len(q) * 3 for q in L)) + v.astype('<f4').tobytes() + np.concatenate(L).astype('<u2').tobytes())
for ad in ('sedan', 'suv', 'city', 'van'):
    p = f'{A}/car_{ad}.mdl'; sihir, P = oku(p)
    if len(P) > 1: print(ad, 'zaten bolunmus'); continue
    _, v, l, ix = P[0]; o = np.r_[0, np.cumsum(l)]; T = [ix[o[k]:o[k + 1]].reshape(-1, 3) for k in range(3)]; X = v[:, :3]
    u, inv = np.unique(np.round(X, 4), axis=0, return_inverse=True); t = inv.ravel()[np.vstack(T)]; g = coo_matrix((np.ones(len(t) * 2), (np.r_[t[:, 0], t[:, 1]], np.r_[t[:, 1], t[:, 2]])), shape=(len(u),) * 2)
    lab = cc(g, directed=False)[1][inv.ravel()]; et = np.zeros(len(v), int); W = []
    for i in np.unique(lab):
        q = X[lab == i]; s = np.ptp(q, 0)
        if s[1] < 1. and s[2] < 1. and q[:, 1].min() < .05 and len(q) > 20: W.append((q.mean(0), lab == i))
    print(ad, 'teker', [np.round(c, 2).tolist() for c, _ in W])
    if ad == 'van':   # arka tekerlekler gövdeye yapışık: yerden bulunur
        for sg in (-1, 1):
            y = X[(X[:, 1] < .06) & (X[:, 2] < 0) & (np.sign(X[:, 0]) == sg)]; z0 = (y[:, 2].min() + y[:, 2].max()) / 2; c = np.array([sg * .84, .37, z0])
            W.append((c, (np.hypot(X[:, 1] - .37, X[:, 2] - z0) < .385) & (sg * X[:, 0] > .68) & (sg * X[:, 0] < 1.0)))
    for c, m in W: et[m] = 30 + (0 if c[0] < 0 else 10) + (0 if c[2] < 0 else 20)
    Q = []
    for k in (0, 30, 40, 50, 60):
        L = [q[(et[q] == k).all(1)] if k else q[~((et[q] == et[q][:, :1]).all(1) & (et[q][:, 0] > 0))] for q in T]; us = np.unique(np.concatenate(L))
        if len(us) == 0: continue
        d = np.zeros(len(v), int); d[us] = np.arange(len(us)); Q.append((k, v[us], [d[q] for q in L]))
        if k: z = v[us][:, :3]; print('  ', k, 'orta', np.round((z.min(0) + z.max(0)) / 2, 3), 'yaricap', round(np.ptp(z[:, 1]) / 2, 3), [len(q) for q in Q[-1][2]])
    yaz(p, sihir, Q)
