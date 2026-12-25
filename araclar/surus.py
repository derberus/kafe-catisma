# Motosiklete binmiş askerin duruşu: "surus" klibi (12 kare; hafif sarsıntı ve soluk). Kalça selede, ayaklar mahmuzda, eller gidonda
# (ölçüler build_motor.py ile aynı; motorun önü +z, askerin önü -z). Kullanım: python -P surus.py <soldier.skn> <çıktı.skn>
import os, sys, struct, math, numpy as np
D = os.path.dirname(os.path.abspath(__file__)); exec([l for l in open(os.path.join(D, 'olum_klipleri.py'), encoding='utf8') if l.startswith('REST = ')][0])
sys.path.append(D); from comelme import nrm, rot, swing, mix, ap, yer
S = .96; f3 = lambda *q: np.array(q, float) / S
b = open(sys.argv[1], 'rb').read(); assert b[:4] == b'SKN3'; nv, nb, ni, nc = struct.unpack_from('<4i', b, 4); o = 176 + nv * 76 + ni * 2; bas = b[:o]; K = {}
for _ in range(nc):
    L = struct.unpack_from('<i', b, o)[0]; n = b[o + 4:o + 4 + L].decode(); o += 4 + L; nf, fps = struct.unpack_from('<if', b, o); o += 8; e = nf * nb * 48 + nf * 48; K[n] = (nf, fps, b[o:o + e]); o += e
def ik(M, ust, a, kok, hedef, dirsek):   # iki kemikli uzanma: kok, hedef bilek; dirsek: eklemin baktığı yön
    A = ap(M[ust], REST[kok]); l1, l2 = np.linalg.norm(REST[kok + 1] - REST[kok]), np.linalg.norm(REST[kok + 2] - REST[kok + 1]); d = hedef - A; L = min(np.linalg.norm(d), (l1 + l2) * .995); u = nrm(d)
    c = (l1 ** 2 + L ** 2 - l2 ** 2) / (2 * l1 * L); w = nrm(dirsek - u * (dirsek @ u)); E = A + u * l1 * c + w * l1 * math.sqrt(max(0, 1 - c * c)); H = A + u * L; R0 = M[ust][:3, :3]
    R1 = swing(R0 @ (REST[kok + 1] - REST[kok]), E - A) @ R0; M[kok] = yer(R1, kok, A); R2 = swing(R1 @ (REST[kok + 2] - REST[kok + 1]), H - E) @ R1; M[kok + 1] = yer(R2, kok + 1, E); return H, R2
F = []
for f in range(12):
    a = 2 * math.pi * f / 12; M = [None] * 22; t = .004 * math.sin(3 * a); M[0] = yer(rot((1, 0, 0), -14), 0, f3(0, .955 + t, .33) + REST[0] - (REST[14] + REST[18]) / 2)
    Rg = rot((1, 0, 0), -27 + .8 * math.sin(a)); R0 = M[0][:3, :3]
    M[1] = yer(mix(R0, Rg, .5), 1, ap(M[0], REST[1])); M[2] = yer(mix(R0, Rg, .8), 2, ap(M[1], REST[2])); M[3] = yer(Rg, 3, ap(M[2], REST[3])); I = np.eye(3); M[4] = yer(mix(Rg, I, .5), 4, ap(M[3], REST[4])); M[5] = yer(rot((1, 0, 0), -5 + .6 * math.sin(a + 1)), 5, ap(M[4], REST[5]))
    for c, sg in ((6, -1), (10, 1)):
        M[c] = yer(Rg, c, ap(M[3], REST[c])); el = f3(sg * .325, 1.115 + t * 1.5, -.215); H, R = ik(M, c, 0, c + 1, el, np.array([sg * .75, -.55, .35]))
        # El gidonu kavrar: parmaklar öne ve aşağı kıvrılır
        yon = nrm(np.array([-sg * .10, -.42, -1.])); M[c + 3] = yer(swing(R @ nrm(REST[c + 3] - REST[c + 2]), yon) @ R, c + 3, H)
    for c, sg in ((14, -1), (18, 1)):
        H, R = ik(M, 0, 0, c, f3(sg * .225, .455, .175), np.array([sg * .38, .55, -1.])); Ra = rot((0, 1, 0), -sg * 7) @ rot((1, 0, 0), -4); M[c + 2] = yer(Ra, c + 2, H); M[c + 3] = yer(Ra, c + 3, ap(M[c + 2], REST[c + 3]))
    F.append(np.array(M)[:, :3])
F = np.array(F); K['surus'] = (12, 8., F.astype('<f4').tobytes() + np.repeat(np.eye(4)[None, :3], 12, 0).astype('<f4').tobytes())
with open(sys.argv[2], 'wb') as h:
    h.write(bas[:16] + struct.pack('<i', len(K)) + bas[20:])
    for n, (nf, fps, v) in K.items(): h.write(struct.pack('<i', len(n)) + n.encode() + struct.pack('<if', nf, fps) + v)
print('klip', len(K), 'kemik', nb)
