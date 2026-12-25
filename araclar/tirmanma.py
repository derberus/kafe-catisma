# Pencereden geçiş klibi ("atla"): eller pervaza dayanır, sağ ayak pervaza basar, gövde eğilip aşar, sol bacak içeri çekilir, dizler bükülerek inilir.
# Kullanım: python -P tirmanma.py <girdi soldier.skn> <çıktı.skn>      surunme.py'den SONRA çalıştırılır; tekrar çalıştırılabilir.
# Yerler pervaza göredir: pervazın üstü y = PER, ortası z = 0, içerisi -z. Kök (ayakların altı) YOL'daki yerdedir; Game.vaulting aynı yolu izler.
import os, sys, struct, math, numpy as np
sys.path.append(os.path.dirname(os.path.abspath(__file__)))
from comelme import REST, nrm, rot, mix, ap, yer
from surunme import uzuv, sagla
REST = np.array(REST, float); X = (1, 0, 0); Y = (0, 1, 0); Z = (0, 0, 1); PER = .92; NF = 36
#      t    kökz   kalça x,y,z          öne  yan  dön   sağ ayak x,y,z,burun      sol ayak x,y,z,burun      el
KARE = [
 (0.00,  .55, ( .00, .93,  .55),   6,  0,   0, ( .11, .09,  .58,   0), (-.11, .09,  .52,   0), 0.),
 (0.13,  .47, ( .00, .84,  .47),  26,  0,   0, ( .12, .09,  .55,   0), (-.12, .09,  .40,   0), .8),
 (0.22,  .42, (-.01, .80,  .40),  38,  2,   4, ( .14, .10,  .55,  15), (-.12, .09,  .38,   0), 1.),
 (0.34,  .30, (-.05, 1.05, .30),  46,  8,  10, ( .27, .80,  .30,  10), (-.10, .14,  .42,  35), 1.),
 (0.45,  .12, (-.05, 1.20, .15),  54, 10,  12, ( .24, 1.00, .00,   0), (-.12, .56,  .46,  60), 1.),
 (0.56, -.08, (-.03, 1.24, -.05), 56,  4,   4, ( .22, 1.00, -.03,  5), (-.17, 1.12, .34,  55), 1.),
 (0.67, -.30, ( .00, 1.17, -.30), 46, -4,  -6, ( .17, 1.00, -.10, 40), (-.16, .92, -.42,   0), .7),
 (0.78, -.52, ( .00, .88, -.54),  36, -4,  -6, ( .16, .86, -.30,  50), (-.13, .20, -.66,  10), .1),
 (0.88, -.66, ( .00, .60, -.64),  36,  0,   0, ( .15, .26, -.52,  35), (-.13, .09, -.74,   0), 0.),
 (1.00, -.75, ( .00, .62, -.68),  22,  0,   0, ( .15, .09, -.60,   8), (-.13, .09, -.82,   0), 0.)]
T = np.array([k[0] for k in KARE]); D_ = np.array([[k[1], *k[2], *k[3:6], *k[6], *k[7], k[8]] for k in KARE], float)
def egri(t):   # yumuşak ara kareler (tekdüze Hermite: taşma yapmaz)
    i = min(len(T) - 2, max(0, int(np.searchsorted(T, t, 'right')) - 1)); h = T[i + 1] - T[i]; u = (t - T[i]) / h; d = np.diff(D_, axis=0) / np.diff(T)[:, None]
    def eg(j):
        if j == 0 or j == len(T) - 1: return 0 * D_[0]
        a, b = d[j - 1], d[j]; return np.where(a * b > 0, 2 * a * b / np.where(a + b == 0, 1, a + b), 0)
    return D_[i] * (1 + 2 * u) * (1 - u) ** 2 + eg(i) * h * u * (1 - u) ** 2 + D_[i + 1] * u * u * (3 - 2 * u) + eg(i + 1) * h * u * u * (u - 1)
def poz(t, f0):
    """Deri matrisleri (pervaz düzeninde) ve kök z."""
    q = egri(t); kz, kal, one, yan, don, sa, so, el = q[0], q[1:4], q[4], q[5], q[6], q[7:11], q[11:15], min(1., max(0., q[15])); S = [None] * 22
    g = lambda a: rot(Y, don * a) @ rot(Z, yan * a) @ rot(X, -one * a)
    S[0] = yer(g(.55), 0, kal); S[1] = yer(g(.75), 1, ap(S[0], REST[1])); S[2] = yer(g(.95), 2, ap(S[1], REST[2])); S[3] = yer(g(1.08), 3, ap(S[2], REST[3]))
    S[4] = yer(g(.75), 4, ap(S[3], REST[4])); S[5] = yer(g(.38), 5, ap(S[4], REST[5]))   # baş ileriye bakar
    for k, sg in ((6, -1), (10, 1)):
        S[k] = yer(g(1.05), k, ap(S[3], REST[k])); h = k + 3; e0 = f0[h]
        per = np.array([sg * .21 + (.04 if sg > 0 else -.02), PER + .055, .03]); ser = ap(S[3], REST[k + 1]) + np.array([sg * .10, -.40, -.22]); w = ser + (per - ser) * el
        R1 = rot(Y, -sg * 14) @ rot(X, 62) @ rot(Z, 0); R0 = g(1.) @ rot(X, 35); uzuv(S, k + 1, k + 2, h, w, (sg * .8, -.35, .75), mix(R0, R1 @ el_duz(k), el))
    for k, sg, w in ((14, -1, so), (18, 1, sa)):
        uzuv(S, k, k + 1, k + 2, np.array(w[:3]), (sg * (.42 if w[1] > .5 else .16), .15, -1.)); ayak = rot(Y, -sg * 8 + don * .5) @ rot(X, -w[3]); S[k + 2] = yer(ayak, k + 2, ap(S[k + 1], REST[k + 2])); S[k + 3] = yer(ayak, k + 3, ap(S[k + 2], REST[k + 3]))
    return np.array(S), kz
def el_duz(k):   # dinlenme duruşunda yana uzanan eli öne çevirir
    d = nrm(REST[k + 3] - REST[k + 2]); from comelme import swing; return swing(d, np.array([0, -.94, -.34])) @ np.eye(3)
if __name__ == '__main__':
    b = open(sys.argv[1], 'rb').read(); assert b[:4] == b'SKN3'; nv, nb, ni, nc = struct.unpack_from('<4i', b, 4); o = 176 + nv * 76 + ni * 2; bas = b[:o]; K = []
    for _ in range(nc):
        L = struct.unpack_from('<i', b, o)[0]; n = b[o + 4:o + 4 + L].decode(); o += 4 + L; nf, fps = struct.unpack_from('<if', b, o); o += 8; u = nf * nb * 48 + nf * 48; K.append((n, nf, fps, b[o:o + u])); o += u
    K = [k for k in K if k[0] != 'atla']; f0 = np.frombuffer(next(k for k in K if k[0] == 'idle_b')[3], '<f4', nb * 12).reshape(nb, 3, 4).astype(float); M = []; G = np.zeros((NF + 1, 3, 4)); G[:, :3, :3] = np.eye(3)
    for i in range(NF + 1): S, z = poz(i / NF, f0); S = S.copy(); S[:, 2, 3] -= z; M.append(S[:, :3]); G[i, :3, 3] = ap(S[13], REST[13])
    M = np.array(M)
    if len(sys.argv) > 2:
        K.append(('atla', NF + 1, float(NF), M.astype('<f4').tobytes() + G.astype('<f4').tobytes()))
        with open(sys.argv[2], 'wb') as f:
            f.write(bas[:16] + struct.pack('<i', len(K)) + bas[20:])
            for n, nf, fps, d in K: f.write(struct.pack('<i', len(n)) + n.encode() + struct.pack('<if', nf, fps) + d)
        print('klip', len(K), 'bas yuksekligi', [round(float(ap(np.vstack([m[5], [0, 0, 0, 1]]), REST[5])[1]), 2) for m in M[::4]], 'bas z', [round(float(ap(np.vstack([m[5], [0, 0, 0, 1]]), REST[5])[2]), 2) for m in M[::4]])
