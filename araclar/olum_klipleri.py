# Vurulma yönüne göre farklı düşüşler: soldier.skn'deki "death" klibinin yanına eklenir (tekrar çalıştırılabilir).
# Kullanım: python -P olum_klipleri.py <soldier.skn>      asker_giysi.py'den SONRA çalıştırılmalı.
# death: geriye çöker  death2: aynası  death3: dizüstü çöküp yüzüstü  death4: kafadan, sırtüstü devrilir  death5: sağa  death6: death3 aynası  death7: sola
import struct, sys, math, numpy as np
REST = np.array([(-0.0, 0.959, 0.043), (-0.0, 1.082, 0.007), (-0.0, 1.187, -0.004), (-0.0, 1.32, -0.007), (-0.0, 1.53, 0.041), (-0.0, 1.609, 0.017), (-0.031, 1.505, -0.033), (-0.212, 1.465, 0.065), (-0.463, 1.465, 0.073), (-0.706, 1.465, 0.065), (0.031, 1.505, -0.033), (0.212, 1.465, 0.065), (0.463, 1.465, 0.073), (0.706, 1.465, 0.065), (-0.114, 0.981, 0.036), (-0.114, 0.552, 0.036), (-0.114, 0.096, 0.088), (-0.114, 0.025, -0.055), (0.114, 0.981, 0.036), (0.114, 0.552, 0.036), (0.114, 0.096, 0.088), (0.114, 0.025, -0.055)])
UST = [-1, 0, 1, 2, 3, 4, 3, 6, 7, 8, 3, 10, 11, 12, 0, 14, 15, 16, 0, 18, 19, 20]
AYNA = [0, 1, 2, 3, 4, 5, 10, 11, 12, 13, 6, 7, 8, 9, 18, 19, 20, 21, 14, 15, 16, 17]
b = open(sys.argv[1], 'rb').read(); assert b[:4] in (b'SKN2', b'SKN3'); nv, nb, ni, nc = struct.unpack_from('<4i', b, 4); o = 32 if b[3:4] == b'2' else 176
V = np.frombuffer(b, '<f4', nv * 19, o).reshape(nv, 19).astype(float); o += nv * 76 + ni * 2; bas = b[:o]; K = []
for _ in range(nc):
    L = struct.unpack_from('<i', b, o)[0]; n = b[o + 4:o + 4 + L].decode(); o += 4 + L; nf, fps = struct.unpack_from('<if', b, o); o += 8
    M = np.frombuffer(b, '<f4', nf * nb * 12, o).reshape(nf, nb, 3, 4).copy(); o += nf * nb * 48; G = np.frombuffer(b, '<f4', nf * 12, o).reshape(nf, 3, 4).copy(); o += nf * 48; K.append([n, M, G, fps])
K = [k for k in K if not (k[0].startswith('death') and k[0] != 'death')]; D = [k for k in K if k[0] == 'death'][0]
J = V[:, 9:13].astype(int); W = V[:, 13:17]; PH = np.c_[V[:, :3], np.ones(nv)]
def alt(M): return sum(W[:, k] * np.einsum('nj,nj->n', M[J[:, k], 1], PH) for k in range(4)).min()
def rot(x, y, z):
    x, y, z = map(math.radians, (x, y, z)); c, s = math.cos, math.sin
    return np.array([[c(z), -s(z), 0], [s(z), c(z), 0], [0, 0, 1]]) @ np.array([[c(y), 0, s(y)], [0, 1, 0], [-s(y), 0, c(y)]]) @ np.array([[1, 0, 0], [0, c(x), -s(x)], [0, s(x), c(x)]])
def about(p, R): m = np.eye(4); m[:3, :3] = R; m[:3, 3] = p - R @ p; return m
AD = {'kalca': 0, 'bel': 1, 'gogus': 3, 'boyun': 4, 'kafa': 5, 'kolL': 7, 'dirL': 8, 'kolR': 11, 'dirR': 12, 'butL': 14, 'dizL': 15, 'ayakL': 16, 'butR': 18, 'dizR': 19, 'ayakR': 20}
def klip(ad, anahtar, sure, fps=30, gom=0.):
    """anahtar: (zaman, {kemik: (x, y, z derece)}, (yatay kayma x, z)); yükseklik, en alçak köşe yere değecek biçimde bulunur."""
    N = int(sure * fps) + 1; F = []; son = {}
    for i in range(len(anahtar)): son = {**son, **anahtar[i][1]}; anahtar[i] = (anahtar[i][0], son, anahtar[i][2])
    for i in range(N):
        t = i / fps; j = max(k for k in range(len(anahtar)) if anahtar[k][0] <= t); a = anahtar[j]; c = anahtar[min(j + 1, len(anahtar) - 1)]; u = (t - a[0]) / (c[0] - a[0]) if c[0] > a[0] else 0.; u = u * u * (3 - 2 * u) if c[0] - a[0] > .12 and j == 0 else u
        S = []; g = lambda q: np.array(a[1].get(q, (0, 0, 0)), float) * (1 - u) + np.array(c[1].get(q, (0, 0, 0)), float) * u; Rr = {AD[q]: rot(*g(q)) for q in AD}
        for k in range(nb): m = about(REST[k], Rr.get(k, np.eye(3))); S.append(m if UST[k] < 0 else S[UST[k]] @ m)
        S = np.array(S)[:, :3]; kx, kz = (np.array(a[2], float) * (1 - u) + np.array(c[2], float) * u); S[:, 0, 3] += kx; S[:, 2, 3] += kz; S[:, 1, 3] -= alt(S) + .015 + gom * min(1, max(0, (t - .3) / .25)); F.append(S)
    K.append([ad, np.array(F).astype('<f4'), np.repeat(D[2][:1], N, 0), float(fps)])
def ayna(ad, k):
    M = k[1][:, AYNA].copy(); M[:, :, 0, 1:] *= -1; M[:, :, 1:, 0] *= -1; K.append([ad, M, k[2].copy(), k[3]])
KOL = {'kolL': (0, 0, 68), 'kolR': (0, 0, -68), 'dirL': (0, -40, 0), 'dirR': (0, 40, 0)}
# Sırt çantası yere gömülmesin: yatarken biraz kalkar
for f in range(len(D[1])):
    a = alt(D[1][f]); D[1][f][:, 1, 3] += min(.13, max(0., -a))
ayna('death2', D)
klip('death3', [
    (0, KOL, (0, 0)),
    (.12, {'bel': (14, 0, 0), 'gogus': (12, 0, 0), 'kafa': (22, 0, 0), 'butL': (6, 0, 0), 'dizL': (-14, 0, 0), 'butR': (14, 0, 0), 'dizR': (-24, 0, 0), 'kolL': (0, -25, 55), 'kolR': (0, 25, -55)}, (0, -.05)),
    (.40, {'kalca': (-6, 0, 4), 'bel': (-10, 0, 0), 'gogus': (-12, 6, 0), 'kafa': (-26, 0, 0), 'butL': (8, 0, 0), 'dizL': (-100, 0, 0), 'butR': (14, 0, 0), 'dizR': (-108, 0, 0), 'ayakL': (-30, 0, 0), 'ayakR': (-30, 0, 0), 'kolL': (0, 0, 74), 'kolR': (0, 0, -74)}, (0, -.18)),
    (.52, {'kalca': (-16, 0, 6)}, (0, -.22)),
    (.74, {'kalca': (-66, 0, 6), 'bel': (-2, 0, 0), 'gogus': (0, 8, 0), 'kafa': (8, 0, 0), 'butL': (2, 0, 0), 'butR': (4, 0, 0), 'dizL': (-66, 0, 0), 'dizR': (-72, 0, 0), 'kolL': (0, -30, 40), 'kolR': (0, 20, -60)}, (0, -.46)),
    (.86, {'kalca': (-88, 0, 3), 'bel': (3, 0, 0), 'gogus': (4, 0, 0), 'kafa': (12, 34, 0), 'dizL': (-34, 0, 0), 'dizR': (-46, 0, 0), 'ayakL': (-45, 0, 0), 'ayakR': (-45, 0, 0), 'kolL': (0, -4, 12), 'dirL': (0, -4, -58), 'kolR': (0, 4, -48), 'dirR': (0, 4, 24)}, (0, -.56)),
    (1.02, {'kalca': (-90, 0, 0), 'bel': (0, 0, 0), 'gogus': (0, 0, 0), 'kafa': (2, 58, 0), 'dizL': (-4, 0, 0), 'dizR': (-14, 0, 0), 'butR': (6, 0, -14)}, (0, -.58)),
    (1.2, {}, (0, -.58))], 1.2)
klip('death4', [
    (0, KOL, (0, 0)),
    (.09, {'boyun': (22, 0, 0), 'kafa': (34, 8, 0), 'bel': (8, 0, 0), 'gogus': (10, 0, 0), 'dizL': (-14, 0, 0), 'dizR': (-8, 0, 0), 'butL': (8, 0, 0), 'kolL': (0, -30, 48), 'kolR': (0, 30, -48)}, (0, .05)),
    (.26, {'kalca': (26, 0, 0), 'boyun': (4, 0, 0), 'kafa': (-6, 10, 0), 'butL': (26, 0, 0), 'butR': (16, 0, 0), 'dizL': (-52, 0, 0), 'dizR': (-36, 0, 0), 'kolL': (0, -40, 30), 'kolR': (0, 44, -22)}, (0, .22)),
    (.42, {'kalca': (62, 0, 4), 'butL': (34, 0, 0), 'butR': (22, 0, 0), 'dizL': (-62, 0, 0), 'dizR': (-40, 0, 0), 'bel': (0, 0, 0), 'gogus': (0, 0, 0)}, (0, .42)),
    (.54, {'kalca': (88, 0, 4), 'butL': (26, 0, 0), 'butR': (12, 0, 0), 'dizL': (-54, 0, 0), 'dizR': (-24, 0, 0), 'kafa': (10, 14, 0), 'kolL': (0, -8, 6), 'kolR': (0, 6, -14), 'dirL': (0, -24, 0), 'dirR': (0, 30, 0)}, (0, .52)),
    (.74, {'kalca': (90, 0, 0), 'butL': (18, 0, 12), 'butR': (0, 0, -8), 'dizL': (-40, 0, 0), 'dizR': (-4, 0, 0), 'kafa': (4, 40, 0), 'kolL': (4, 0, 2), 'kolR': (4, 0, -20)}, (0, .54)),
    (.95, {}, (0, .54))], .95, gom=.075)
klip('death5', [
    (0, KOL, (0, 0)),
    (.12, {'bel': (-6, -14, -12), 'gogus': (-6, -14, -10), 'kafa': (-8, -10, -14), 'butL': (8, 0, 0), 'dizL': (-20, 0, 0), 'dizR': (-26, 0, 0), 'butR': (12, 0, 0), 'kolR': (0, 40, -60), 'dirR': (0, 84, 0)}, (.05, 0)),
    (.36, {'kalca': (-4, -20, -26), 'bel': (-10, -10, -10), 'gogus': (-14, -8, -8), 'kafa': (-16, 0, -10), 'butL': (22, 0, 0), 'butR': (34, 0, 0), 'dizL': (-66, 0, 0), 'dizR': (-88, 0, 0)}, (.22, 0)),
    (.60, {'kalca': (-6, -26, -66), 'dizL': (-70, 0, 0), 'dizR': (-80, 0, 0), 'kolL': (0, -40, 40)}, (.44, 0)),
    (.74, {'kalca': (-4, -22, -88), 'bel': (-10, 0, 0), 'gogus': (-10, 0, 0), 'kafa': (-10, 0, -8), 'butL': (30, 0, 0), 'butR': (36, 0, 0), 'dizL': (-58, 0, 0), 'dizR': (-70, 0, 0), 'kolL': (0, -52, 58)}, (.54, 0)),
    (.95, {'kalca': (-14, -10, -92), 'kafa': (-14, 0, 4), 'butL': (24, 0, 0), 'dizL': (-46, 0, 0)}, (.56, 0)),
    (1.1, {}, (.56, 0))], 1.1)
i = {k[0]: k for k in K}; ayna('death6', i['death3']); ayna('death7', i['death5'])
with open(sys.argv[1], 'wb') as f:
    f.write(bas[:16] + struct.pack('<i', len(K)) + bas[20:])
    for n, M, G, fps in K: f.write(struct.pack('<i', len(n)) + n.encode() + struct.pack('<if', len(M), fps) + M.astype('<f4').tobytes() + G.astype('<f4').tobytes())
print('klip', len(K))
