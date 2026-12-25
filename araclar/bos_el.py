# Eli boş askerin hareketleri: kollar gerçek insandan kaydedildiği gibi adımla karşılıklı savrulur ("_b" klipleri).
# Kaynaklar hareket_uydur.py ile aynı (100STYLE Neutral yürüyüşü, CMU koşuları).
# Kullanım: python -P bos_el.py <soldier.skn> <hareket_100style> <hareket_cmu> <çıktı.skn>     Tekrar çalıştırılabilir.
import os, sys
D = os.path.dirname(os.path.abspath(__file__))
exec(open(os.path.join(D, 'hareket_uydur.py'), encoding='utf8').read().split('# ---- klipler ----')[0])
AD1.update(el='LeftElbow', bl='LeftWrist', er='RightElbow', br='RightWrist'); AD2.update(el='LeftForeArm', bl='LeftHand', er='RightForeArm', br='RightHand')
_sec = sec; SON = {}
def sec(*a):
    d, n = _sec(*a); SON['d'] = d; return d, n
b = open(SKN, 'rb').read(); assert b[:4] == b'SKN3'; nv, nb, ni, nc = struct.unpack_from('<4i', b, 4); o = 176 + nv * 76 + ni * 2; bas = b[:o]; K = {}
for _ in range(nc):
    L = struct.unpack_from('<i', b, o)[0]; n = b[o + 4:o + 4 + L].decode(); o += 4 + L; nf, fps = struct.unpack_from('<if', b, o); o += 8
    M = np.frombuffer(b, '<f4', nf * nb * 12, o).reshape(nf, nb, 3, 4).copy(); o += nf * nb * 48; G = np.frombuffer(b, '<f4', nf * 12, o).reshape(nf, 3, 4).copy(); o += nf * 48
    if not n.endswith('_b'): K[n] = (M, G, fps)
V = np.frombuffer(b, '<f4', nv * 19, 176).reshape(nv, 19).astype(float); J, W = V[:, 9:13].astype(int), V[:, 13:17]; PH = np.c_[V[:, :3], np.ones(nv)]
TA = np.isin(J[np.arange(nv), W.argmax(1)], (16, 17, 20, 21)); J, W, PH = J[TA], W[TA], PH[TA]
def taban(M): R = np.array([m[1] for m in M]); return sum(W[:, k] * np.einsum('nj,nj->n', R[J[:, k]], PH) for k in range(4)).min()
def oturt(A):
    k = np.array([max(0., -taban([m if m is not None else np.eye(4) for m in M])) for M, _ in A]); q = k.copy()
    for _ in range(3): q = np.maximum(k, (np.roll(q, 1) + 2 * q + np.roll(q, -1)) / 4)
    for (M, _), y in zip(A, q):
        for m in M:
            if m is not None: m[1, 3] += y
E4 = lambda m: np.vstack([m, [0, 0, 0, 1]]).astype(float)
def ust_govde(M, Rg, ust, kol, bas=0.):
    """Rg: göğsün dönüşü; kol: her yan için üst kol ve ön kolun yönü (göğse göre)."""
    M[1] = yer(mix(M[0][:3, :3], Rg, .5), 1, ap(M[0], REST[1])); M[2] = yer(mix(M[0][:3, :3], Rg, .8), 2, ap(M[1], REST[2])); M[3] = yer(Rg, 3, ap(M[2], REST[3]))
    I = np.eye(3); M[4] = yer(mix(Rg, I, .5), 4, ap(M[3], REST[4])); M[5] = yer(mix(Rg, I, .85) @ rot((1, 0, 0), bas), 5, ap(M[4], REST[5]))
    for c, sg, s in ((6, -1, 'l'), (10, 1, 'r')):
        u, d, h = c + 1, c + 2, c + 3; uu, ff = [Rg @ nrm(np.asarray(v, float)) for v in kol[s]]
        # Omuz başı kolun gittiği yana azıcık kayar, aşağı sarkan kolla düşer
        k = Rg.T @ uu; Rc = Rg @ rot((0, 1, 0), sg * 9 * max(-1, min(1, -k[2]))) @ rot((0, 0, 1), -sg * 5); M[c] = yer(Rc, c, ap(M[3], REST[c])); A = ap(M[c], REST[u])
        Ru = swing(Rc @ (REST[d] - REST[u]), uu) @ Rc; M[u] = yer(Ru, u, A); E = ap(M[u], REST[d]); rl = REST[h] - REST[d]
        # Avuç içe bakar: ön kol kendi ekseninde biraz döner
        Re = swing(Ru @ rl, ff) @ Ru; Re = rot(ff, -sg * 22) @ Re; M[d] = yer(Re, d, E); w = ap(M[d], REST[h]); M[h] = yer(rot(ff, -sg * 14) @ Re, h, w)
    return np.array(M)[:, :3]
def kollar(d, f, acik=1., boy=1.):
    """Kayıttaki kolların gövdeye göre yönü."""
    C = d['C']; hm = (C['hl'][f] + C['hr'][f]) / 2; y = nrm(C['gb'][f] - hm); x = C['sr'][f] - C['sl'][f]; x = nrm(x - y * (x @ y)); z = np.cross(x, y); R = np.stack([x, y, z]); o = {}
    for s, sg in (('l', -1), ('r', 1)):
        u = R @ nrm(C['e' + s][f] - C['s' + s][f]); v = R @ nrm(C['b' + s][f] - C['e' + s][f]); u[0] = sg * max(sg * u[0], .16) * acik; u[2] *= boy; o[s] = (u, v)
    return o
KAL = {k: ap(E4(K[k][0][0][0]), REST[0]) for k in ('idle', 'crouch')}
def klip(ad, tanim, bas=0., egim=0., don_g=1.):
    A, v, T = uydur(ad, *tanim); oturt(A); d = SON['d']; FM = []
    for f, (M, ust) in enumerate(A):
        M = [None if m is None else m.copy() for m in M]; kay = KAL['idle'] * [1, 0, 1]
        for m in M:
            if m is not None: m[:3, 3] += kay
        FM.append(ust_govde(M, ust @ rot((1, 0, 0), -egim), ust, kollar(d, f), bas))
    K[ad + '_b'] = (np.array(FM), np.repeat(np.eye(4)[None, :3], N, 0), N / T); return d, v
d, v0 = klip('walk', (['Neutral_FW'], 0, 1.3, 1.5, .05)); YUR = d
_, v1 = klip('jog', (['16_35', '16_36', '16_45', '35_17', '35_18', '35_22', '35_24', '09_01'], 0, 2.7, 2.9, .03))
_, v2 = klip('run', ([('16_46', 11, 92)], 0, 4.4, None, .06, 1., 1.05)); _, v3 = klip('sprint', ([('16_46', 11, 92)], 0, 4.4, 5.6, .06, 1., 1.1))
# Durma, çömelme ve yan/geri adımlar: bacaklar silahlı klipten, kollar gevşek
def gevsek(sal, cok=0.):
    o = {}
    for s, sg in (('l', -1), ('r', 1)):
        q = sal * -sg; o[s] = (np.array([sg * (.17 + .10 * cok), -1, .06 - q - .25 * cok]), np.array([sg * (.05 - .20 * cok), -1 + .55 * cok, -.20 - .9 * q * (q > 0) - .3 * q - .95 * cok]))
    return o
for ad in ['idle', 'crouch'] + [k + y for k in ('walk', 'jog', 'crouchwalk') for y in ('b', 'r', 'l')] + ['crouchwalk']:
    M0, G0, fps = K[ad]; n = len(M0); cr = ad.startswith('crouch'); FM = []; dur = ad in ('idle', 'crouch'); py = [math.atan2(m[0][0, 2], m[0][2, 2]) for m in M0]; po = np.mean(py)
    for f in range(n):
        M = [E4(M0[f][j]) if j in (0, *range(14, 22)) else None for j in range(22)]; a = 2 * math.pi * f / n; Rg = rot((0, 1, 0), 0 if dur else -math.degrees(py[f] - po) * .6) @ rot((1, 0, 0), -(14 if cr else 2) + (.6 * math.sin(a) if dur else 0))
        FM.append(ust_govde(M, Rg, None, gevsek(.02 * math.sin(a) if dur else (.16 if 'jog' in ad else .11) * math.cos(a), .75 if cr else (.35 if 'jog' in ad else 0.)), 0))
    K[ad + '_b'] = (np.array(FM), np.repeat(np.eye(4)[None, :3], n, 0), fps)
with open(OUT, 'wb') as f:
    f.write(bas[:16] + struct.pack('<i', len(K)) + bas[20:])
    for n, (M, G, fps) in K.items(): f.write(struct.pack('<i', len(n)) + n.encode() + struct.pack('<if', len(M), fps) + np.asarray(M, '<f4').tobytes() + np.asarray(G, '<f4').tobytes())
print('GAIT_V', v0, v1, v2, v3, 'klip', len(K), 'boyut', os.path.getsize(OUT))
