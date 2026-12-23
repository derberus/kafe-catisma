# Çömelme ve çömelerek yürüme: gövde öne kapanıp yana yatmaz, dik durur; eller silahta aynı yerde kalır.
# Kullanım: python -P comelme.py <girdi soldier.skn> <çıktı.skn>      Klipler zaten düzeltilmişse sonuç değişmez.
import os, sys, struct, math, numpy as np
D = os.path.dirname(os.path.abspath(__file__))
sat = [l for l in open(os.path.join(D, 'olum_klipleri.py'), encoding='utf8') if l.startswith('REST = ')]; assert len(sat) == 1
exec(sat[0])
LEAN = {'crouch': 9., 'crouchwalk': 13.}   # gövdenin öne eğimi, derece
BAS_Z = -.02                                # başın yeri: vurulma kutusunun ortası
def nrm(v): return v / np.linalg.norm(v)
def rot(a, deg):
    a = nrm(np.asarray(a, float)); t = math.radians(deg); K = np.array([[0, -a[2], a[1]], [a[2], 0, -a[0]], [-a[1], a[0], 0]])
    return np.eye(3) + math.sin(t) * K + (1 - math.cos(t)) * K @ K
def swing(a, b):
    a, b = nrm(a), nrm(b); c = np.cross(a, b); s = np.linalg.norm(c)
    return np.eye(3) if s < 1e-7 else rot(c, math.degrees(math.atan2(s, a @ b)))
def mix(a, b, t):
    q = b @ a.T; an = math.acos(max(-1, min(1, (np.trace(q) - 1) / 2)))
    if an < 1e-5: return a
    return rot([q[2, 1] - q[1, 2], q[0, 2] - q[2, 0], q[1, 0] - q[0, 1]], math.degrees(an) * t) @ a
def ap(m, p): return m[:3, :3] @ p + m[:3, 3]
def yer(R, j, at): m = np.eye(4); m[:3, :3] = R; m[:3, 3] = at - R @ REST[j]; return m
def duzelt(M, G, lean):
    S = [np.vstack([m, [0, 0, 0, 1]]).astype(float) for m in M]; g = np.vstack([G, [0, 0, 0, 1]]).astype(float)
    # Deri matrislerindeki dönüşler
    R = [m[:3, :3].copy() for m in S]; el = {j: np.linalg.inv(g) @ S[j] for j in (9, 13)}
    a, b = ap(S[7], REST[7]), ap(S[11], REST[11]); sil = g[:3, 3] - b
    don = math.degrees(math.atan2(-(a[2] - b[2]), -(a[0] - b[0])))      # omuzların sağa dönüklüğü
    don0 = math.degrees(math.atan2(-(REST[7][2] - REST[11][2]), -(REST[7][0] - REST[11][0])))
    X = rot((1, 0, 0), -lean); g3 = X @ rot((0, 1, 0), -(don - don0))
    S[1] = yer(mix(R[0], X, .55), 1, ap(S[0], REST[1]))
    S[2] = yer(X @ rot((0, 1, 0), -(don - don0) * .5), 2, ap(S[1], REST[2]))
    S[3] = yer(g3, 3, ap(S[2], REST[3]))
    S[4] = yer(mix(g3, R[5], .5), 4, ap(S[3], REST[4])); S[5] = yer(R[5], 5, ap(S[4], REST[5]))
    for c in (6, 10): S[c] = yer(g3 @ R[3].T @ R[c], c, ap(S[3], REST[c]))
    g[:3, 3] = ap(S[10], REST[11]) + sil
    for c, sg in ((6, -1), (10, 1)):
        u, d, h = c + 1, c + 2, c + 3; H = g @ el[h]; w = ap(H, REST[h]); l1 = np.linalg.norm(REST[d] - REST[u]); l2 = np.linalg.norm(REST[h] - REST[d])
        A = ap(S[c], REST[u]); V = w - A; n = np.linalg.norm(V); lim = (l1 + l2) * .985
        if n > lim:   # omuz öne uzanır
            o = ap(S[c], REST[c]); q = swing(A - o, A + V / n * (n - lim) - o); S[c] = yer(q @ S[c][:3, :3], c, o); A = ap(S[c], REST[u]); V = w - A
        n = min(np.linalg.norm(V), (l1 + l2) * .999); t = nrm(V); pole = np.array([sg * (.55 if sg > 0 else .35), -1., .1]); pole = nrm(pole - t * (pole @ t))
        ca = max(-1, min(1, (l1 * l1 + n * n - l2 * l2) / (2 * l1 * n))); E = A + t * l1 * ca + pole * l1 * math.sqrt(1 - ca * ca)
        Rc = S[c][:3, :3]; Ru = swing(Rc @ (REST[d] - REST[u]), E - A) @ Rc; S[u] = yer(Ru, u, A); rl = REST[h] - REST[d]
        # Önkol: bilekle birlikte döner
        Re = swing(Ru @ rl, w - E) @ Ru; Rh = swing(H[:3, :3] @ rl, w - E) @ H[:3, :3]; Rl = mix(Re, Rh, .55); Rl = swing(Rl @ rl, w - E) @ Rl
        S[d] = yer(Rl, d, E); S[h] = H
    return np.array(S), g
if __name__ == '__main__':
    b = open(sys.argv[1], 'rb').read(); assert b[:4] == b'SKN2'; nv, nb, ni, nc = struct.unpack_from('<4i', b, 4); o = 32 + nv * 76 + ni * 2; out = [b[:o]]
    for _ in range(nc):
        L = struct.unpack_from('<i', b, o)[0]; n = b[o + 4:o + 4 + L].decode(); bas = o; o += 4 + L; nf, fps = struct.unpack_from('<if', b, o); o += 8; hd = b[bas:o]
        M = np.frombuffer(b, '<f4', nf * nb * 12, o).reshape(nf, nb, 3, 4); o += nf * nb * 48; G = np.frombuffer(b, '<f4', nf * 12, o).reshape(nf, 3, 4); o += nf * 48
        k = n.split('_')[0]
        if k in LEAN:
            Q = [duzelt(M[f], G[f], LEAN[k]) for f in range(nf)]; M = np.array([q[0] for q in Q]); G = np.array([q[1] for q in Q])
            kay = BAS_Z - np.mean([ap(m[5], REST[5])[2] for m in M]); M[:, :, 2, 3] += kay; G[:, 2, 3] += kay; M = M[:, :, :3]; G = G[:, :3]
            print(n, 'one kayma %.3f' % kay, 'bas y %.3f' % np.mean([ap(np.vstack([m[5], [0, 0, 0, 1]]), REST[5])[1] for m in M]))
        out.append(hd + M.astype('<f4').tobytes() + G.astype('<f4').tobytes())
    open(sys.argv[2], 'wb').write(b''.join(out))
