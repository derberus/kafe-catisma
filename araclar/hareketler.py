# On hareket (el sallama, alkış, öpücük, selam, reverans, şınav, dans, öne takla, ters takla, çark): h_0 .. h_9 klipleri.
# Kullanım: python -P hareketler.py <girdi soldier.skn> <UAL1_Standard.glb (CC0)> <çıktı.skn>     tekrar çalıştırılabilir; diğer klipler değişmez.
# Duruşlar gövde düzeninde yazılır (ayakta: kalça .93, yüz -z); acrobasi bütün gövdeyi döndürüp taşıyan ek bir dönüşümle yapılır.
import os, sys, struct, json, math, numpy as np
sys.path.append(os.path.dirname(os.path.abspath(__file__)))
from comelme import REST, nrm, rot, mix, ap, yer
from surunme import uzuv
REST = np.array(REST, float); X, Y, Z = (1, 0, 0), (0, 1, 0), (0, 0, 1); FPS = 30
VAR = dict(kal=(0, .925, 0), one=2., yan=0., don=0., bone=0., byan=0., bdon=0., sag=(.27, .90, -.06), sol=(-.27, .90, -.04), sagr=0., solr=0., sagp=(.5, -.3, .9), solp=(-.5, -.3, .9),
           asag=(.13, .088, .02), asol=(-.13, .088, -.02), bsag=0., bsol=0., diz=.16, takla=0., cark=0., ty=0., tx=0., tz=0., dunya=0.)
def kare(k, t, dongu=False):   # anahtarlar arası yumuşak geçiş (tekdüze Hermite)
    T = [q[0] for q in k]; i = min(len(T) - 2, max(0, int(np.searchsorted(T, t, 'right')) - 1)); h = T[i + 1] - T[i]; u = min(1, max(0, (t - T[i]) / h)); V = lambda j, a: np.asarray(k[j][1].get(a, VAR[a]), float); r = {}
    for a in VAR:
        p, q = V(i, a), V(i + 1, a); d = (q - p) / h
        def eg(j):
            if j in (0, len(T) - 1): return 0 * p
            x, y = (V(j, a) - V(j - 1, a)) / (T[j] - T[j - 1]), (V(j + 1, a) - V(j, a)) / (T[j + 1] - T[j]); return np.where(x * y > 0, 2 * x * y / np.where(x + y == 0, 1, x + y), 0)
        r[a] = p * (1 + 2 * u) * (1 - u) ** 2 + eg(i) * h * u * (1 - u) ** 2 + q * u * u * (3 - 2 * u) + eg(i + 1) * h * u * u * (u - 1)
    return r
def poz(q):
    S = [None] * 22; kal = q['kal']; R = rot(Z, q['cark']) @ rot(X, -q['takla']) if q['cark'] or q['takla'] else np.eye(3); c = np.array([0, .98, 0]); tr = np.array([q['tx'], q['ty'], q['tz']]); W = lambda p: R.T @ (np.asarray(p, float) - c - tr) + c
    g = lambda a: rot(Y, q['don'] * a) @ rot(Z, q['yan'] * a) @ rot(X, -q['one'] * a)
    S[0] = yer(g(.30), 0, np.asarray(kal, float))
    for j, a in ((1, .55), (2, .80), (3, 1.)): S[j] = yer(g(a), j, ap(S[j - 1], REST[j]))
    b = rot(Y, q['bdon']) @ rot(Z, q['byan']) @ rot(X, -q['bone']); S[4] = yer(g(.8) @ mix(np.eye(3), b, .4), 4, ap(S[3], REST[4])); S[5] = yer(g(.6) @ b, 5, ap(S[4], REST[5])); dn = q['dunya']
    for k, a, sg in ((6, 'sol', -1), (10, 'sag', 1)):
        w = np.asarray(q[a], float); w = w * (1 - dn) + W(w) * dn; o = ap(S[3], REST[k]); kalk = min(1., max(0., (w[1] - 1.45) / .45)); S[k] = yer(S[3][:3, :3] @ rot(Z, sg * 22 * kalk), k, o); uzuv(S, k + 1, k + 2, k + 3, w, q[a + 'p'])
        if q[a + 'r']: e = nrm(ap(S[k + 2], REST[k + 3]) - ap(S[k + 2], REST[k + 2])); H = rot(e, q[a + 'r']) @ S[k + 2][:3, :3]; uzuv(S, k + 1, k + 2, k + 3, ap(S[k + 2], REST[k + 3]), q[a + 'p'], H)
    for k, a, sg in ((14, 'asol', -1), (18, 'asag', 1)):
        w = np.asarray(q[a], float); w = w * (1 - dn) + W(w) * dn; ay = rot(Y, -sg * 8) @ rot(X, -q['b' + a[1:]]); uzuv(S, k, k + 1, k + 2, w, (sg * q['diz'], .15, -1.)); S[k + 2] = yer(ay, k + 2, ap(S[k + 1], REST[k + 2])); S[k + 3] = yer(ay, k + 3, ap(S[k + 2], REST[k + 3]))
    M = np.eye(4); M[:3, :3] = R; M[:3, 3] = c + tr - R @ c; return np.array([M @ s for s in S])
BIR = {}
# 0 el sallama
sal = dict(sag=(.36, 1.78, -.16), sagp=(1, -.6, .1), sagr=0, yan=-3, bdon=0, byan=-5, one=0)
def dalga(t, x): return (t, dict(sal, sag=(.36 + x, 1.80 - abs(x) * .35, -.16), yan=-3 - x * 10, byan=-5 - x * 14))
BIR[0] = [(0, {})] + [dalga(.42 + i * .19, (.13, -.11)[i % 2]) for i in range(8)] + [(2.35, {})]
# 1 alkış: eller göğüs önünde, avuçlar karşılıklı
def el(t, a, y=1.26, **k): return (t, dict(sag=(.030 + a, y, -.36), sol=(-.030 - a, y - .02, -.36), sagr=70, solr=-70, sagp=(.9, -.6, .5), solp=(-.9, -.6, .5), one=3, **k))
BIR[1] = [(0, {}), el(.30, .15)] + [el(.30 + .13 * (i + 1), (.012, .13)[i % 2], 1.27 + .02 * math.sin(i), bone=-4 + 3 * math.sin(i * .8), yan=2 * math.sin(i * .5)) for i in range(15)] + [(2.65, {})]
# 2 öpücük: el dudağa gider, sonra öne doğru uçar
BIR[2] = [(0, {}), (.40, dict(sag=(.045, 1.585, -.20), sagp=(1, -.7, .2), bone=4, byan=4, one=1)), (.75, dict(sag=(.040, 1.590, -.185), sagp=(1, -.7, .2), bone=6, byan=6, one=0)), (1.10, dict(sag=(.16, 1.55, -.62), sagp=(.9, -.8, .2), sagr=150, bone=-5, byan=-3, one=9, kal=(0, .92, -.03))), (1.60, dict(sag=(.24, 1.52, -.60), sagp=(.9, -.8, .2), sagr=150, bone=-3, byan=-6, one=7, kal=(0, .92, -.03))), (2.15, {})]
# 3 asker selamı
sel = dict(sag=(.165, 1.720, -.075), sagp=(1, .05, -.10), sagr=25, sol=(-.225, .885, .0), asag=(.075, .088, 0), asol=(-.075, .088, 0), one=-2, bone=-2, kal=(0, .935, 0))
BIR[3] = [(0, {}), (.18, dict(sel, sag=(.33, 1.25, -.28))), (.36, sel), (1.55, sel), (1.80, dict(sel, sag=(.26, .90, -.03))), (2.05, {})]
# 4 reverans: bir ayak geri, kol önde, diğer kol yana açık
rev = dict(kal=(0, .85, .07), one=48, bone=18, sag=(-.04, .98, -.40), sagp=(1, -.3, -.2), sol=(-.62, 1.18, .02), solp=(-.2, -1, .4), asag=(.10, .088, -.16), asol=(-.12, .115, .34), bsol=30, diz=.3)
BIR[4] = [(0, {}), (.38, dict(sag=(.50, 1.45, -.30), sagp=(.5, -1, .3), sol=(-.45, 1.12, -.02), one=0, bone=-5)), (.95, rev), (1.55, dict(rev, one=50)), (2.05, dict(one=3)), (2.25, {})]
# 5 şınav: eller ve ayak uçları yerde
el_ = dict(sag=(.26, .075, -.52), sol=(-.26, .075, -.52), sagp=(1, .3, .6), solp=(-1, .3, .6), dunya=1.)
def sn(t, y, a, k=1.): return (t, dict(el_, takla=a, ty=y - .98, tz=.12, kal=(0, .98, 0), one=2, bone=-22, asag=(.11, .12, 1.02), asol=(-.11, .12, 1.02), bsag=62, bsol=62, diz=.05))
BIR[5] = [(0, dict(dunya=1.)), (.45, dict(el_, kal=(0, .925, 0), ty=-.42, takla=42, one=30, bone=-10, asag=(.12, .10, .12), asol=(-.12, .10, .12), bsag=25, bsol=25, sag=(.24, .09, -.50), sol=(-.24, .09, -.50))), sn(.90, .47, 73)] + [sn(.90 + .45 * (i + 1), (.235, .47)[i % 2], (83, 73)[i % 2]) for i in range(6)] + [(4.05, dict(el_, kal=(0, .925, 0), ty=-.42, takla=42, one=30, bone=-10, asag=(.12, .10, .12), asol=(-.12, .10, .12), bsag=25, bsol=25, sag=(.24, .09, -.50), sol=(-.24, .09, -.50))), (4.55, dict(dunya=1.))]
# 8 ters takla (salto): çömel, sıçra, toplan, aç, yere bas
top = dict(asag=(.11, .74, -.30), asol=(-.11, .74, -.30), sag=(.17, .86, -.40), sol=(-.17, .86, -.40), one=34, bone=24, kal=(0, .98, 0), bsag=20, bsol=20)
cok = dict(kal=(0, .66, .08), one=34, bone=-10, sag=(.34, .95, .38), sol=(-.34, .95, .38), sagp=(.6, .2, .8), solp=(-.6, .2, .8), diz=.3)
BIR[8] = [(0, {}), (.32, cok), (.50, dict(kal=(0, .98, 0), one=-10, bone=-18, sag=(.20, 1.98, -.10), sol=(-.20, 1.98, -.10), sagp=(1, 0, .4), solp=(-1, 0, .4), asag=(.12, .05, .04), asol=(-.12, .05, .04), bsag=45, bsol=45, ty=.10, takla=-14)),
          (.68, dict(top, ty=.52, takla=-105)), (.84, dict(top, ty=.60, takla=-205)), (.98, dict(top, asag=(.12, .45, -.16), asol=(-.12, .45, -.16), one=18, ty=.44, takla=-300)), (1.12, dict(kal=(0, .93, 0), one=16, sag=(.45, 1.15, -.30), sol=(-.45, 1.15, -.30), asag=(.14, .09, -.05), asol=(-.14, .09, -.05), ty=.06, takla=-356)),
          (1.28, dict(kal=(0, .66, .06), one=38, bone=-14, sag=(.42, .98, -.38), sol=(-.42, .98, -.38), diz=.3, takla=-360)), (1.70, dict(takla=-360)), (1.85, dict(takla=-360))]
# 9 çark: sağa bir, sonra sola bir (başladığı yerde biter)
ac = dict(kal=(0, .98, 0), one=0, sag=(.27, 2.14, 0), sol=(-.27, 2.14, 0), sagp=(1, 0, .5), solp=(-1, 0, .5), asag=(.52, .24, 0), asol=(-.52, .24, 0), bsag=30, bsol=30, diz=.8)
hz = dict(sag=(.62, 1.62, -.03), sol=(-.62, 1.62, -.03), sagp=(0, -1, .4), solp=(0, -1, .4), asag=(.34, .088, 0), asol=(-.20, .088, 0), kal=(.03, .88, 0), diz=.6)
son = dict(sag=(.62, 1.62, -.03), sol=(-.62, 1.62, -.03), sagp=(0, -1, .4), solp=(0, -1, .4), asag=(.24, .088, 0), asol=(-.30, .088, 0), kal=(-.03, .88, 0), diz=.6)
BIR[9] = [(0, {}), (.35, hz), (.62, dict(ac, asag=(.42, .16, 0), cark=-70, tx=.62, ty=-.14)), (.80, dict(ac, cark=-135, tx=.98, ty=.02)), (.96, dict(ac, cark=-185, tx=1.25, ty=.04)), (1.12, dict(ac, cark=-240, tx=1.52, ty=.02)), (1.32, dict(ac, asol=(-.42, .16, 0), cark=-300, tx=1.86, ty=-.14)), (1.55, dict(son, cark=-360, tx=2.2)), (1.80, dict(hz, asag=(.20, .088, 0), asol=(-.34, .088, 0), kal=(-.03, .88, 0), cark=-360, tx=2.2)),
          (2.07, dict(ac, asol=(-.42, .16, 0), cark=-290, tx=1.58, ty=-.14)), (2.25, dict(ac, cark=-225, tx=1.22, ty=.02)), (2.41, dict(ac, cark=-175, tx=.95, ty=.04)), (2.57, dict(ac, cark=-120, tx=.68, ty=.02)), (2.77, dict(ac, asag=(.42, .16, 0), cark=-60, tx=.34, ty=-.14)), (3.00, dict(hz, cark=0, tx=0)), (3.35, {})]
# 6 dans: sağa sola salınıp sırayla kol kaldırma, sonunda dönerek yumruk
def adim(t, s, k):   # s: ağırlığın olduğu yan; k: 0 kol yukarıda, 1 kollar dirsekten bükük döner
    kol = dict(sag=(.42, 1.98, -.20), sol=(-.22, 1.10, -.22)) if s > 0 else dict(sol=(-.42, 1.98, -.20), sag=(.22, 1.10, -.22))
    if k: kol = dict(sag=(.24 + .10 * s, 1.30 + .10 * s, -.34), sol=(-.24 + .10 * s, 1.30 - .10 * s, -.34))
    return (t, dict(kol, kal=(.085 * s, .865, 0), yan=-9 * s, don=-16 * s, byan=8 * s, bdon=10 * s, one=5, asag=(.17, .088 + (.05 if s < 0 else 0), -.02), asol=(-.17, .088 + (.05 if s > 0 else 0), -.02), bsag=18 if s < 0 else 0, bsol=18 if s > 0 else 0, diz=.35, sagp=(.8, -.6, .5), solp=(-.8, -.6, .5)))
orta = lambda t, k=0: (t, dict(kal=(0, .92, 0), sag=(.34, 1.35, -.30), sol=(-.34, 1.35, -.30), asag=(.16, .088, 0), asol=(-.16, .088, 0), one=3, sagp=(.8, -.6, .5), solp=(-.8, -.6, .5)))
BIR[6] = [(0, {})]
for i in range(12): BIR[6] += [adim(.34 + i * .36, (1, -1)[i % 2], (i // 4) % 2), orta(.52 + i * .36)]
BIR[6] += [(5.05, {})]
def yere(M, pay=.0):   # ayak ve eller yerin altına girmez
    dip = min(ap(M[j], REST[j])[1] - h for j, h in ((16, .085), (20, .085), (17, .02), (21, .02), (9, .05), (13, .05), (5, .0))); return dip
def kitaplik(glb, ad, bas, son, dongu):   # Quaternius UAL klibi -> deri matrisleri
    b = open(glb, 'rb').read(); n = struct.unpack_from('<I', b, 12)[0]; j = json.loads(b[20:20 + n]); B = b[28 + n:]
    def acc(i): a = j['accessors'][i]; v = j['bufferViews'][a['bufferView']]; k = {'SCALAR': 1, 'VEC3': 3, 'VEC4': 4, 'MAT4': 16}[a['type']]; return np.frombuffer(B, '<f4', a['count'] * k, v.get('byteOffset', 0) + a.get('byteOffset', 0)).reshape(-1, k).astype(float)
    A = next(a for a in j['animations'] if a['name'] == ad); N = j['nodes']; ata = {c: i for i, q in enumerate(N) for c in q.get('children', [])}; K = {}
    for c in A['channels']: s = A['samplers'][c['sampler']]; K[(c['target']['node'], c['target']['path'])] = (acc(s['input'])[:, 0], acc(s['output']))
    AD = 'pelvis spine_01 spine_02 spine_03 neck_01 Head clavicle_l upperarm_l lowerarm_l hand_l clavicle_r upperarm_r lowerarm_r hand_r thigh_l calf_l foot_l ball_l thigh_r calf_r foot_r ball_r'.split(); isim = {q.get('name'): i for i, q in enumerate(N)}; D = np.diag([-1., 1, -1, 1]); sk = j['skins'][0]; ib = {N[k]['name']: m.reshape(4, 4).T for k, m in zip(sk['joints'], acc(sk['inverseBindMatrices']))}
    def ornek(i, yol, t, v):
        if (i, yol) not in K: return np.array(N[i].get(yol, v), float)
        T, O = K[(i, yol)]; k = min(len(T) - 2, max(0, int(np.searchsorted(T, t, 'right')) - 1)); u = min(1, max(0, (t - T[k]) / (T[k + 1] - T[k]))); a, c = O[k], O[k + 1]; c = -c if len(a) == 4 and a @ c < 0 else c; r = a * (1 - u) + c * u; return r / np.linalg.norm(r) if len(a) == 4 else r
    def yerel(i, t):
        q = ornek(i, 'rotation', t, (0, 0, 0, 1)); x, y, z, w = q; R = np.array([[1 - 2 * (y * y + z * z), 2 * (x * y - z * w), 2 * (x * z + y * w)], [2 * (x * y + z * w), 1 - 2 * (x * x + z * z), 2 * (y * z - x * w)], [2 * (x * z - y * w), 2 * (y * z + x * w), 1 - 2 * (x * x + y * y)]]); M = np.eye(4); M[:3, :3] = R * ornek(i, 'scale', t, (1, 1, 1)); M[:3, 3] = ornek(i, 'translation', t, (0, 0, 0)); return M
    F = []; nf = int(round((son - bas) * FPS))
    for f in range(nf + (0 if dongu else 1)):
        t = bas + f / FPS; G = {}
        def kur(i):
            if i not in G: G[i] = (kur(ata[i]) if i in ata else np.eye(4)) @ yerel(i, t)
            return G[i]
        F.append(np.array([D @ kur(isim[a]) @ ib[a] @ D for a in AD]))
    return F
def karis(a, b, u):   # iki duruş arası: kemik dönüşleri ve yerleri
    S = np.array(b); 
    for j in range(22): S[j] = yer(mix(a[j][:3, :3], b[j][:3, :3], u), j, ap(a[j], REST[j]) * (1 - u) + ap(b[j], REST[j]) * u)
    return S
if __name__ == '__main__':
    b = open(sys.argv[1], 'rb').read(); assert b[:4] == b'SKN3'; nv, nb, ni, nc = struct.unpack_from('<4i', b, 4); o = 176 + nv * 76 + ni * 2; bas = b[:o]; K = []
    for _ in range(nc):
        L = struct.unpack_from('<i', b, o)[0]; n = b[o + 4:o + 4 + L].decode(); o += 4 + L; nf, fps = struct.unpack_from('<if', b, o); o += 8; u = nf * nb * 48 + nf * 48; K.append((n, nf, fps, b[o:o + u])); o += u
    K = [k for k in K if not k[0].startswith('h_')]; C = {}
    for i, k in BIR.items(): C[i] = [poz(kare(k, f / FPS)) for f in range(int(round(k[-1][0] * FPS)) + 1)]
    r = kitaplik(sys.argv[2], 'Roll', 0, 1.46, False); C[7] = r; dur = poz(kare([(0, {}), (1, {})], 0))
    for i in (7,):   # ayakta duruştan yumuşak giriş ve çıkış
        n = 7
        for f in range(n): u = (f / n) ** 2 * (3 - 2 * f / n); C[i][f] = karis(dur, C[i][f], u); C[i][-1 - f] = karis(dur, C[i][-1 - f], u)
    for i in sorted(C):
        dip = [yere(m) for m in C[i]]
        for m, q in zip(C[i], dip):
            if q < 0 or i == 9: m[:, 1, 3] -= q
        print(i, 'kare', len(C[i]), 'sure %.2f' % (len(C[i]) / FPS), 'dip %.3f' % min(dip), 'bas', [round(float(ap(m[5], REST[5])[1]), 2) for m in C[i][::6]]); M = np.array(C[i])[:, :, :3]; G = np.zeros((len(M), 3, 4)); G[:, :, :3] = M[:, 13, :, :3]; G[:, :, 3] = [ap(np.vstack([m[13], [0, 0, 0, 1]]), REST[13]) for m in M]
        K.append((f'h_{i}', len(M), float(FPS), M.astype('<f4').tobytes() + G.astype('<f4').tobytes()))
    with open(sys.argv[3], 'wb') as f:
        f.write(bas[:16] + struct.pack('<i', len(K)) + bas[20:])
        for n, nf, fps, d in K: f.write(struct.pack('<i', len(n)) + n.encode() + struct.pack('<if', nf, fps) + d)
