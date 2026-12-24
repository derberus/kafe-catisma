# Askerin kıyafeti ve teçhizatı: export_soldier.py çıktısındaki gövde, iskelet ve animasyonlar kalır; üstüne dokulu üniforma, kask, gözlük, plaka taşıyıcı yelek, bot vb. giydirilir.
# Kullanım: python asker_giysi.py <ham.skn> <soldier.skn> <asker.jpg>          mavi takım: lacivert kamuflaj, kask, gözlük, siyah teçhizat
#            python asker_giysi.py <ham.skn> <soldier2.skn> <asker2.jpg> -t2    kırmızı takım: kiremit ceket, kum rengi teçhizat, şapka, kefiye; animasyonsuz (oyun birincininkini kullanır)
# Çıktı SKN2: SKN1 ile aynı; başlıkta ek 3 int (yakın, orta, uzak indeks sayısı), köşede ek olarak u v (19 float). Duruş: T pozu, x sağ, y yukarı, yüz -z.
import os, sys, struct, math, numpy as np
from PIL import Image, ImageDraw, ImageFont, ImageFilter
HAM, OUT, TEX = sys.argv[1:4]; T2 = '-t2' in sys.argv; b = open(HAM, 'rb').read(); nv, nb, ni, nc = struct.unpack_from('<4i', b, 4)
V = np.frombuffer(b, '<f4', nv * 17, 20).reshape(nv, 17).astype(float); I0 = np.frombuffer(b, '<u2', ni, 20 + nv * 68).reshape(-1, 3).astype(int); KLIP = b[20 + nv * 68 + ni * 2:]
BN = 'pelvis spine_01 spine_02 spine_03 neck_01 Head clavicle_l upperarm_l lowerarm_l hand_l clavicle_r upperarm_r lowerarm_r hand_r thigh_l calf_l foot_l ball_l thigh_r calf_r foot_r ball_r'.split(); BI = {n: i for i, n in enumerate(BN)}
f3 = lambda a: np.asarray(a, float); rg = np.random.default_rng(7)
# ---- gövde parçası (kask, eski yelek ve göz parçaları atılır) ----
_, ix = np.unique(V[:, :3].round(5), axis=0, return_inverse=True); ix = ix.ravel(); par = np.arange(ix.max() + 1)
def kok(a):
    while par[a] != a: par[a] = par[par[a]]; a = par[a]
    return a
for t in ix[I0]: par[kok(t[0])] = kok(t[1]); par[kok(t[1])] = kok(t[2])
kk = np.array([kok(a) for a in ix]); ana = np.bincount(kk[I0[:, 0]]).argmax(); I0 = I0[kk[I0[:, 0]] == ana]
W22 = np.zeros((nv, 22)); [np.add.at(W22, (np.arange(nv), V[:, 9 + k].astype(int)), V[:, 13 + k]) for k in range(4)]; DOM = W22.argmax(1); P0 = V[:, :3]; KUL = np.unique(I0)
def grup(*n): return np.isin(DOM, [BI[a] for a in n])
def agirlik(P, izin, k=5):
    s = KUL[izin[KUL]]; D = np.linalg.norm(P[:, None] - P0[s][None], axis=2); j = np.argsort(D, 1)[:, :k]; w = 1 / (np.take_along_axis(D, j, 1) + .01) ** 2; w /= w.sum(1, keepdims=True); return np.einsum('nk,nkb->nb', w, W22[s][j])
# ---- biriktirici ----
OUTV, OUTI, INCE, sayac = [], [], [], 0; GRUP = []; GR = 0   # GR: parçanın öbeği (oyun seviyeye göre öbek çizer)
OB = {n: i for i, n in enumerate('govde y0 y2 y3 k0 k1 k2 k3 c0 c1 c2 c3'.split())}
def obek(n): global GR; GR = OB[n]
   # INCE: uzaktan çizilmeyen ayrıntı parçaları
def ekle(P, F, UV, W, col=1., kir=50., ters=False):
    """Yüz köşesi başına yumuşak normal (kir dereceden keskin kenar ayrılır); UV köşe ya da yüz köşesi başına."""
    global sayac
    GRUP.append(GR); P, F = f3(P), np.asarray(F, int).reshape(-1, 3); F = F[:, ::-1] if ters else F; n = np.cross(P[F[:, 1]] - P[F[:, 0]], P[F[:, 2]] - P[F[:, 0]]); al = np.linalg.norm(n, axis=1); ok = al > 1e-9; F, n, al = F[ok], n[ok], al[ok]; un = n / al[:, None]
    _, q = np.unique(P.round(5), axis=0, return_inverse=True); q = q.ravel(); kom = {}
    if '-d' in sys.argv: cc = P[F].mean(1); o = cc - P[np.unique(F)].mean(0); print(sys._getframe(1).f_lineno, len(F), 'ort yon', (n.sum(0) / al.sum()).round(2), 'hacim', round(float((o * n).sum() / 6 * 1e6), 1), 'merkez', P.mean(0).round(2))
    for i, f in enumerate(q[F]):
        for c in f: kom.setdefault(c, []).append(i)
    N = np.zeros((len(F), 3, 3)); c = math.cos(math.radians(kir))
    for i, f in enumerate(F):
        for j in range(3): g = kom[q[f[j]]]; g = [h for h in g if un[h] @ un[i] > c]; v = n[g].sum(0); N[i, j] = v / (np.linalg.norm(v) + 1e-12)
    UV = f3(UV); uv = UV[ok].reshape(-1, 2) if UV.ndim == 3 and not ters else UV[ok][:, ::-1].reshape(-1, 2) if UV.ndim == 3 else UV[F].reshape(-1, 2)
    W = f3(W); W = np.broadcast_to(W, (len(P), 22)); C = np.broadcast_to(f3(col).reshape(-1, 1) if np.ndim(col) == 1 and len(col) == len(P) else f3(col), (len(P), 3)); fl = F.ravel(); J = np.argsort(-W[fl], 1)[:, :4]; w4 = np.take_along_axis(W[fl], J, 1); w4 /= w4.sum(1, keepdims=True)
    A = np.hstack([P[fl], N.reshape(-1, 3), C[fl], J, w4, uv]); u, inv = np.unique(A.round(5), axis=0, return_inverse=True); OUTV.append(u); g = uv.mean(0) * 1024; INCE.append(any(R[k][0] <= g[0] <= R[k][0] + R[k][2] and R[k][1] <= g[1] <= R[k][1] + R[k][3] for k in ('kayis', 'plastik', 'celik', 'taban', 'dizlik'))); OUTI.append(inv.ravel().reshape(-1, 3) + sayac); sayac += len(u)
def tek(n, **k): w = np.zeros(22); w[BI[n]] = 1; [w.__setitem__(BI[a], v) for a, v in k.items()]; return w / w.sum()
R = {}   # atlas kareleri
def bol(n, u, v): x, y, w, h = R[n]; return np.stack([(x + 1.5 + np.clip(u, 0, 1) * (w - 3)) / 1024, (y + 1.5 + np.clip(v, 0, 1) * (h - 3)) / 1024], -1)
for n, *q in (('paca', 0, 0, 320, 448), ('kol', 320, 0, 256, 320), ('ceket', 576, 0, 448, 320), ('kask', 0, 448, 320, 256), ('orgu', 320, 320, 256, 192), ('molle', 576, 320, 448, 256), ('sarjor', 320, 512, 128, 192), ('cep', 448, 512, 128, 192), ('deri', 576, 576, 224, 224), ('taban', 800, 576, 96, 96), ('cam', 896, 576, 128, 96), ('eldiven', 800, 672, 224, 128), ('dizlik', 0, 704, 160, 160), ('plastik', 160, 704, 64, 64), ('kayis', 224, 704, 64, 160), ('celik', 160, 768, 64, 96), ('sirt', 320, 704, 256, 288), ('bez', 576, 800, 224, 160), ('kefiye', 0, 868, 316, 152), ('moto', 800, 800, 224, 160), ('vizor', 800, 962, 110, 60), ('minder', 912, 962, 110, 60)): R[n] = q
def halkalar(L, kare, W, col=1., kapak=(False, False), acik=False, ters=False, kir=50., uv=(0, 1, 0, 1)):
    """Halka dizisinden yüzey. acik: halka kapanmaz (şerit)."""
    L = f3(L); r, n = L.shape[:2]; m = n if acik else n + 1; G = L if acik else np.concatenate([L, L[:, :1]], 1); t = np.linspace(uv[0], uv[1], m); s = np.linspace(uv[2], uv[3], r); UV = bol(kare, *np.meshgrid(t, s)).reshape(-1, 2); P = G.reshape(-1, 3); F = []
    for i in range(r - 1):
        for j in range(m - 1): a = i * m + j; F += [[a, a + 1, a + m + 1], [a, a + m + 1, a + m]]
    W = np.broadcast_to(W, (r, n, 22)) if np.ndim(W) < 3 else W; W = W if acik else np.concatenate([W, W[:, :1]], 1); W = W.reshape(-1, 22); P, UV, W = list(P), list(UV), list(W); C = list(np.broadcast_to(f3(col).reshape(-1, *([1] * (f3(col).ndim - 1))) if np.ndim(col) else col, (r * m,)) if np.ndim(col) == 0 else np.repeat(f3(col), m))
    for e, k in enumerate(kapak):
        if not k: continue
        g = L[-e]; c = len(P); P.append(g.mean(0)); UV.append(bol(kare, .5, .5)); W.append(W[-1 if e else 0]); C.append(C[-1 if e else 0]); o = (r - 1) * m if e else 0
        for j in range(n): F.append([c, o + j, o + j + 1] if e == 0 else [c, o + j + 1, o + j]); 
        if not e: F[-n:] = [[f[0], f[2], f[1]] for f in F[-n:]]
        else: F[-n:] = [[f[0], f[2], f[1]] for f in F[-n:]]
    ekle(P, F, UV, W, C, kir, ters)
def kesit(eks, d, secim):   # gövdeyi eks ekseninde d düzlemiyle keser: (diğer iki eksen) dışbükey çevre
    o = [a for a in range(3) if a != eks]; T = P0[I0[secim[I0].all(1)]]; pts = []
    for a, c in ((0, 1), (1, 2), (2, 0)):
        p, q = T[:, a], T[:, c]; m = (p[:, eks] - d) * (q[:, eks] - d) < 0; t = ((d - p[m, eks]) / (q[m, eks] - p[m, eks]))[:, None]; pts.append((p[m] + (q[m] - p[m]) * t)[:, o])
    return np.vstack(pts)
def cevre(pts, n, faz=0., merkez=None):   # dışbükey zarfın n ışınla örneklenmesi
    pts = sorted(map(tuple, pts)); H = []
    for s in (pts, pts[::-1]):
        h = []
        for p in s:
            while len(h) > 1 and (h[-1][0] - h[-2][0]) * (p[1] - h[-2][1]) - (h[-1][1] - h[-2][1]) * (p[0] - h[-2][0]) <= 0: h.pop()
            h.append(p)
        H += h[:-1]
    H = f3(H); c = f3(merkez) if merkez is not None else (H.min(0) + H.max(0)) / 2; r = []
    for k in range(n):
        a = faz + k * 2 * math.pi / n; d = np.array([math.cos(a), math.sin(a)]); best = 0
        for p, q in zip(H, np.roll(H, -1, 0)):
            e = q - p; den = d[0] * -e[1] + d[1] * e[0]
            if abs(den) < 1e-12: continue
            w = p - c; t = (w[0] * -e[1] + w[1] * e[0]) / den; u = (d[0] * w[1] - d[1] * w[0]) / den
            if t > 0 and -1e-6 <= u <= 1 + 1e-6: best = max(best, t)
        r.append(best)
    return c, np.array(r)
YUM = lambda A, k=1: A if k == 0 else YUM((np.roll(A, 1, 0) + 2 * A + np.roll(A, -1, 0)) / 4, k - 1)
# ================= gövdenin görünen kalanı =================
c = P0[I0].mean(1); d = DOM[I0]; ax = np.abs(c[:, 0]); bacak = (c[:, 1] > .23) & (c[:, 1] < .90) & np.isin(d, [14, 15, 18, 19]).all(1); kol = (ax > .235) & (ax < .675); kafa = (c[:, 1] > 1.765)
gizli = (c[:, 1] > 1.13) & (c[:, 1] < 1.43) & (ax < .13) & (~kol)   # yeleğin altı
kal = ~(bacak | kol | kafa | gizli); T = I0[kal]; ct = c[kal]; dt = d[kal]
def yerel(sec, kare, fn, col=1., kir=70.):
    F = T[sec]; u, inv = np.unique(F, return_inverse=True); P = P0[u]; UV = fn(P[inv.ravel()].reshape(-1, 3, 3)); ekle(P, inv.reshape(-1, 3), UV, W22[u], col(P) if callable(col) else col, kir)
el = np.isin(dt, [9, 13]).sum(1) >= 2; bot = ct[:, 1] < .235; bas = (ct[:, 1] > 1.575) & (np.abs(ct[:, 0]) < .13); gov = ~(el | bot | bas)
def uel(q): x = (np.abs(q[..., 0]) - .66) / .20; z = (q[..., 2] + .01) / .13; ust = (np.cross(q[:, 1] - q[:, 0], q[:, 2] - q[:, 0])[:, 1] > 0)[:, None]; return bol('eldiven', np.where(ust, x * .5, .5 + x * .5), z)
def ubot(q): return bol('deri', (q[..., 2] + .14) / .28, 1 - q[..., 1] / .24)
def ubas(q): a = np.arctan2(q[..., 0], -q[..., 2] + .02) / (2 * math.pi) + .5; a = np.where((a.max(1) - a.min(1) > .5)[:, None] & (a < .5), 1., a); return bol('orgu', a, 1 - (q[..., 1] - 1.5) / .3)
def ugov(q): on = (np.cross(q[:, 1] - q[:, 0], q[:, 2] - q[:, 0])[:, 2] < 0)[:, None]; return bol('ceket', (q[..., 0] + .27) / .54 * .5 + np.where(on, 0, .5), 1 - (q[..., 1] - .86) / .75)
yerel(el, 'eldiven', uel); yerel(bot, 'deri', ubot, .95); yerel(bas, 'orgu', ubas, lambda P: np.clip(.62 + (P[:, 1] - 1.55) * 4, .6, 1.)); alt = gov & T2 & (ct[:, 1] < .992); gov = gov & ~alt
if T2: yerel(alt, 'paca', lambda q: bol('paca', (q[..., 0] + .27) / .54, 1 - (q[..., 1] - .80) / .80), .8)
yerel(gov, 'ceket', ugov, lambda P: np.clip(.7 + np.abs(P[:, 1] - .92) * 4, .7, 1.) )
# ================= pantolon =================
for s in (-1, 1):
    y_ = [.985, .95, .91, .86, .80, .73, .66, .60, .555, .52, .48, .42, .36, .30, .255, .225, .205, .20]; n = 18; L = []; ayak = 'thigh_' + ('l' if s < 0 else 'r'); taraf = grup('pelvis', 'thigh_l', 'calf_l', 'foot_l', 'thigh_r', 'calf_r', 'foot_r'); ks = grup('pelvis', *(('thigh_l', 'calf_l', 'foot_l') if s < 0 else ('thigh_r', 'calf_r', 'foot_r')))
    for i, y in enumerate(y_):
        p = kesit(1, y, taraf); p = p[p[:, 0] * s > -.001]; ce, r = cevre(p, n); r = YUM(r, 1); of = np.interp(y, [.20, .21, .24, .32, .45, .52, .62, .8, .92, .985], [.004, .012, .026, .017, .013, .016, .016, .015, .010, .002]); a = np.arange(n) * 2 * math.pi / n
        kv = .006 * np.sin(a * 2 + y * 38 + s) * np.exp(-((y - .53) / .06) ** 2) + .005 * np.sin(a * 3 - y * 70) * np.exp(-((y - .27) / .06) ** 2) + .003 * np.sin(a + y * 45) * np.exp(-((y - .86) / .07) ** 2); r = r + of + kv
        X = ce[0] + np.cos(a) * r; X = np.where(X * s < .001, .001 * s, X) if y > .87 else X; L.append(np.stack([X, 0 * a + y, ce[1] + np.sin(a) * r], 1))
    L = f3(L); W = agirlik(L.reshape(-1, 3), ks, 6).reshape(len(y_), n, 22); g = np.clip([.72, .74, .78, .84, .92, 1, 1, 1, 1, 1, 1, 1, 1, .98, .95, .9, .75, .6], 0, 1); halkalar(L, 'paca', W, g, ters=False)
    # dizlik
    i = np.linspace(-1.05, 1.05, 7); G = []
    for y in (.465, .485, .53, .575, .598):
        p = kesit(1, y, ks); p = p[p[:, 0] * s > 0]; ce, r = cevre(p, 72); r = YUM(r, 3); h = .030 + .012 * (1 - ((y - .53) / .07) ** 2); q = np.interp((i - math.pi / 2) % (2 * math.pi), np.arange(73) * 2 * math.pi / 72, np.append(r, r[0])) + h * np.clip(1.25 - np.abs(i) * .35, .7, 1.); G.append(np.stack([ce[0] + np.cos(i - math.pi / 2) * q, 0 * i + y, ce[1] + np.sin(i - math.pi / 2) * q], 1))
    kab = np.array(G); w = .35 * tek(ayak) + .65 * tek('calf_' + ayak[-1]); ort = f3([ce[0], .53, ce[1]]); ic = lambda A: ort + (A - ort) * f3([.80, 1., .74]); halkalar(np.concatenate([ic(kab[:1]), kab, ic(kab[-1:])]), 'dizlik', w, acik=True, ters=True)
    for kn in (0, -1): halkalar(np.stack([kab[:, kn], ic(kab)[:, kn]]), 'plastik', w, acik=True, ters=kn != 0)
    for y in (.488, .580):   # dizlik kayışı
        p = kesit(1, y, ks); p = p[p[:, 0] * s > 0]; ce, r = cevre(p, 14); a = np.arange(14) * 2 * math.pi / 14; halkalar([[(ce[0] + math.cos(t) * (q + .021), y + dy, ce[1] + math.sin(t) * (q + .021)) for t, q in zip(a, YUM(r, 1))] for dy in (.011, -.011)], 'kayis', w)
    # bot tabanı
    ft = grup(*(('foot_l', 'ball_l') if s < 0 else ('foot_r', 'ball_r'))); p = P0[KUL[ft[KUL]]]; p = p[p[:, 1] < .06]; ce, r = cevre(p[:, [0, 2]], 20); a = np.arange(20) * 2 * math.pi / 20; tb = lambda o, y: [(ce[0] + math.cos(t) * (q + o), y, ce[1] + math.sin(t) * (q + o)) for t, q in zip(a, r)]; L = f3([tb(-.006, .036), tb(.009, .034), tb(.010, .004), tb(.004, .0)]); halkalar(L, 'taban', agirlik(L.reshape(-1, 3), ft, 6).reshape(4, 20, 22), kapak=(False, True))
# ================= kollar =================
for s in (-1, 1):
    o = 'l' if s < 0 else 'r'; ks = grup('spine_03', 'clavicle_' + o, 'upperarm_' + o, 'lowerarm_' + o, 'hand_' + o); x_ = [.175, .205, .235, .27, .32, .37, .41, .44, .47, .51, .56, .61, .655, .685, .69]; n = 14; L = []; a = np.arange(n) * 2 * math.pi / n
    for x in x_:
        p = kesit(0, x * s, grup('spine_03', 'clavicle_l', 'clavicle_r', 'upperarm_l', 'upperarm_r', 'lowerarm_l', 'lowerarm_r', 'hand_l', 'hand_r')); p = p[p[:, 0] > 1.33]; ce, r = cevre(p, n); r = YUM(r, 1); of = np.interp(x, [.175, .205, .25, .35, .44, .6, .66, .685, .69], [-.004, .004, .012, .015, .016, .015, .014, .006, -.002])
        r = r + of + .005 * np.sin(a * 2 + x * 60) * np.exp(-((x - .44) / .06) ** 2) + .004 * np.sin(a * 3 - x * 90) * np.exp(-((x - .63) / .05) ** 2) + .003 * np.sin(a + x * 70) * np.exp(-((x - .27) / .05) ** 2); L.append(np.stack([0 * a + x * s, ce[0] + np.cos(a) * r, ce[1] + np.sin(a) * r], 1))
    L = f3(L); halkalar(L, 'kol', agirlik(L.reshape(-1, 3), ks, 6).reshape(len(x_), n, 22), [.85, .9] + [1] * 11 + [.9, .7], ters=s < 0)
# ================= yelek =================
obek('y0')
gt = grup('pelvis', 'spine_01', 'spine_02', 'spine_03', 'clavicle_l', 'clavicle_r', 'neck_01'); YY = np.linspace(1.06, 1.50, 23); ON, AR, XX = [], [], np.linspace(-.17, .17, 18)
for y in YY:
    p = kesit(1, y, gt); ce, r = cevre(p, 96); a = np.arange(97) * 2 * math.pi / 96; r = np.append(r, r[0]); q = np.stack([ce[0] + np.cos(a) * r, ce[1] + np.sin(a) * r], 1); on, ar = q[q[:, 1] < ce[1]], q[q[:, 1] >= ce[1]]; on = on[np.argsort(on[:, 0])]; ar = ar[np.argsort(ar[:, 0])]; ON.append(np.interp(XX, on[:, 0], on[:, 1])); AR.append(np.interp(XX, ar[:, 0], ar[:, 1]))
def duzle(A, isr):   # plaka gibi: en çıkık noktaların üstünden geçen yumuşak yüzey
    X, Y = np.meshgrid(XX / .17, (YY - 1.28) / .22); B = np.stack([1 + 0 * X, X ** 2, Y, Y ** 2, X ** 4], -1).reshape(-1, 5); k, *_ = np.linalg.lstsq(B, f3(A).ravel(), rcond=None); e = (f3(A).ravel() - B @ k) * isr; m = np.quantile(e, .80); return lambda x, y: np.stack([1 + 0 * x, (x / .17) ** 2, (y - 1.28) / .22, ((y - 1.28) / .22) ** 2, (x / .17) ** 4], -1) @ k + isr * m
zon, zar = duzle(ON, -1), duzle(AR, 1); wg = lambda y: (lambda t: (1 - t) * tek('spine_02') + t * tek('spine_03'))(min(1, max(0, (y - 1.12) / .2)))
def plaka(zf, isr, y0, y1, kal, kare):
    ys = np.linspace(y0, y1, 8); G = []
    for y in ys: h = np.interp(y, [y0, y0 + .02, 1.33, 1.40, y1], [.142, .150, .150, .118, .100]); x = np.linspace(-h, h, 9); G.append(np.stack([x, 0 * x + y, zf(x, 0 * x + y) + isr * kal], 1))
    G = f3(G)[::-1]; W = np.stack([np.broadcast_to(wg(g[0, 1]), (9, 22)) for g in G]); halkalar(G, kare, W, acik=True, ters=isr > 0, kir=60)
    k = np.concatenate([G[0], G[1:, -1], G[-1, ::-1][1:], G[::-1, 0][1:-1]]); wk = np.stack([wg(p[1]) for p in k]); m = k.mean(0); d1 = k + (k - m) * f3([.03, .02, 0]) - f3([0, 0, isr * .008]); d2 = d1 - f3([0, 0, isr * (kal + .03)]); halkalar([k, d1, d2], 'bez', np.stack([wk] * 3), .8, ters=isr < 0, uv=(0, 1, 0, .3))
plaka(zon, -1, 1.10, 1.475, .026, 'molle'); plaka(zar, 1, 1.10, 1.49, .024, 'molle')
def kusak(y0, y1, of, kare, n=24, w=None, col=.95):
    L = []
    for y, o in ((y0, of - .012), (y0 + .004, of), (y1 - .004, of), (y1, of - .012)): p = kesit(1, y, gt); ce, r = cevre(p, n); r = YUM(r, 2); a = np.arange(n) * 2 * math.pi / n; L.append(np.stack([ce[0] + np.cos(a) * (r + o), 0 * a + y, ce[1] + np.sin(a) * (r + o)], 1))
    L = f3(L)[::-1]; halkalar(L, kare, agirlik(L.reshape(-1, 3), gt, 6).reshape(4, n, 22) if w is None else w, col)
kusak(1.115, 1.255, .020, 'bez'); kusak(.985, 1.035, .034, 'kayis', w=np.stack([np.broadcast_to(tek('pelvis'), (24, 22))] * 4))
def kutu(mrk, en, boy, der, yaw, kare, w, yan='bez', ust=1., n=12, col=1., ex=.35, egim=0.):
    """Köşeleri yuvarlak cep: ön yüzünde kare resmi, yanları bez. yaw 0: -z'ye bakar."""
    a = (np.arange(n) + .5) * 2 * math.pi / n; cx, cz = np.sign(np.cos(a)) * np.abs(np.cos(a)) ** ex, np.sign(np.sin(a)) * np.abs(np.sin(a)) ** ex; q = math.radians(yaw); M = np.array([[math.cos(q), 0, math.sin(q)], [0, 1, 0], [-math.sin(q), 0, math.cos(q)]]); L = []
    for t, k in ((-.5, .84), (-.44, 1.), (.40, 1. * ust), (.5, .86 * ust)): L.append(f3([(x * en / 2 * k, t * boy, z * der / 2 * k + egim * t * boy) for x, z in zip(cx, cz)]) @ M.T + f3(mrk))
    L = f3(L)[::-1]; P = L.reshape(-1, 3); F, UV = [], []; lok = (P - f3(mrk)) @ M; U1 = bol(kare, .5 - lok[:, 0] / en, .5 - lok[:, 1] / boy); U2 = bol(yan, .5 + lok[:, 2] / .3 + lok[:, 0] / .4, .5 - lok[:, 1] / .4)
    for i in range(3):
        for j in range(n):
            g = [i * n + j, i * n + (j + 1) % n, (i + 1) * n + (j + 1) % n, (i + 1) * n + j]; on = cz[j] < -.3 and cz[(j + 1) % n] < -.3; U = U1 if on else U2
            for f in ([g[0], g[1], g[2]], [g[0], g[2], g[3]]): F.append(f); UV.append(U[f])
    for o, sg in ((0, 1), (3 * n, -1)):
        for j in range(1, n - 1): f = [o, o + (j + 1), o + j] if sg > 0 else [o, o + j, o + j + 1]; F.append(f); UV.append(U2[f])
    ekle(P, F, UV, w, col, 40.)
obek('y2')
for x in (-.093, 0, .093):   # üç şarjör cebi ve şarjör
    y = 1.185; z = float(zon(np.array(x), np.array(y))) - .046; yw = -x * 160; kutu((x, y, z), .082, .150, .044, yw, 'sarjor', wg(y)); kutu((x, y + .078, z + .002), .060, .05, .024, yw, 'celik', wg(y), 'celik', n=8)
kutu((-.055, 1.345, float(zon(np.array(-.055), np.array(1.345))) - .042), .105, .085, .030, 8, 'cep', wg(1.35)); kutu((.075, 1.335, float(zon(np.array(.075), np.array(1.335))) - .046), .062, .12, .04, -12, 'cep', wg(1.35)); boru_ = []
def boru(pts, r, kare, w, n=6):
    pts = f3(pts); L = []
    for i, p in enumerate(pts):
        t = pts[min(i + 1, len(pts) - 1)] - pts[max(i - 1, 0)]; t /= np.linalg.norm(t); u = np.cross(t, (0, 0, 1) if abs(t[2]) < .9 else (1, 0, 0)); u /= np.linalg.norm(u); v = np.cross(t, u); L.append([p + (u * math.cos(k) + v * math.sin(k)) * r for k in np.arange(n) * 2 * math.pi / n])
    halkalar(L, kare, w, kapak=(True, True), ters=False)
boru([(.088, 1.39, -.20), (.088, 1.44, -.196)], .008, 'plastik', wg(1.35)); boru([(-.115, 1.40, .215), (-.120, 1.60, .20), (-.128, 1.72, .185)], .004, 'plastik', wg(1.4), 5)
for s in (-1, 1): kutu((s * .192, 1.185, .01), .085, .125, .045, -90 * s, 'cep', wg(1.2)); 
obek('govde'); kutu((-.150, 1.005, -.055), .07, .10, .04, 55, 'cep', tek('pelvis')); kutu((.155, 1.0, .09), .10, .12, .05, -130, 'cep', tek('pelvis'))
# omuz askıları
obek('y0')
for s in (-1, 1):
    x = .098 * s; p = kesit(0, x, gt); p = p[p[:, 0] > 1.38]; ce, r = cevre(p, 48, merkez=(1.43, .03)); a = np.linspace(-1.75, 1.75, 11); r = np.interp(a % (2 * math.pi), np.arange(49) * 2 * math.pi / 48, np.append(YUM(r, 2), r[0])); L = []
    for t, q in zip(a, r): L.append([(x + dx, ce[0] + math.cos(t) * (q + o), ce[1] + math.sin(t) * (q + o)) for dx, o in ((-.030, .0), (-.028, .022), (.028, .022), (.030, .0))])
    halkalar(L, 'bez', np.stack([np.broadcast_to(tek('spine_03'), (4, 22))] * 11), acik=True, ters=True)
# 3. seviye yelek: göğüste kalın ek plaka, omuz ve boyun koruması, kasık önlüğü
obek('y3'); zz = float(zon(np.array(0.), np.array(1.36))); kutu((0, 1.360, zz - .056), .270, .185, .052, 0, 'molle', wg(1.36), n=16, ex=.4); kutu((0, 1.400, zz - .088), .150, .050, .016, 0, 'kayis', wg(1.38), n=8)
for s in (-1, 1):
    o = 'l' if s < 0 else 'r'; w = tek('upperarm_' + o, **{'clavicle_' + o: .35})
    for k, (x, y, en, boy) in enumerate(((.212, 1.505, .115, .150), (.262, 1.492, .095, .135), (.306, 1.484, .080, .120))):   # üst üste binen omuz plakaları
        L = []
        for q in np.linspace(-1.75, 1.75, 9): L.append([(s * (x + dx), y - .045 + math.cos(q) * (boy * .55 + o_) - .0, .012 + math.sin(q) * (boy * .62 + o_)) for dx, o_ in ((-en / 2, .0), (-en / 2 + .006, .014), (en / 2 - .006, .010), (en / 2, -.006))])
        halkalar(L, 'molle' if k == 0 else 'bez', w, [1, .97, .92][k], acik=True, ters=s > 0)
L = []
for y, rx, rz, o_ in ((1.478, .098, .088, 0), (1.482, .122, .108, 0), (1.545, .108, .104, 0), (1.560, .096, .094, 0), (1.545, .088, .086, 0)): L.append([(math.sin(q) * rx, y - .020 * max(0, math.cos(q)), .012 - math.cos(q) * rz) for q in np.arange(20) * 2 * math.pi / 20])
halkalar(f3(L)[::-1], 'bez', tek('spine_03', neck_01=.3), [.7, .9, 1, 1, .9]); kutu((0, .945, -.135), .175, .150, .022, 0, 'molle', tek('pelvis'), n=12, ust=1.25)
for s in (-1, 1): kutu((s * .200, 1.300, .005), .150, .100, .030, -90 * s, 'molle', wg(1.28))
# sırt çantası
z = float(zar(np.array(0.), np.array(1.3)))
if T2: obek('c0'); kutu((0, 1.17, z + .045), .20, .13, .075, 180, 'cep', wg(1.17)); kutu((0, 1.40, z + .035), .13, .10, .045, 180, 'cep', wg(1.40))
obek('c2')
if 1: kutu((0, 1.315, z + .085), .275, .34, .125, 180, 'sirt', tek('spine_03', spine_02=.4), n=16, ex=.4); kutu((0, 1.245, z + .165), .205, .17, .05, 180, 'cep', tek('spine_03', spine_02=.4)); boru([(-.13, 1.505, z + .07), (0, 1.512, z + .075), (.13, 1.505, z + .07)], .036, 'bez', tek('spine_03'), 8)
sw = tek('spine_03', spine_02=.4)
obek('c1'); kutu((0, 1.365, z + .052), .185, .215, .070, 180, 'cep', sw, n=14, ex=.45); kutu((0, 1.318, z + .092), .120, .085, .022, 180, 'cep', sw)   # 1: küçük
# 3: dağcı çantası; yan cepler, üstte uyku tulumu, altta minder
obek('c3'); kutu((0, 1.300, z + .105), .315, .440, .165, 180, 'sirt', sw, n=18, ex=.42); kutu((0, 1.215, z + .205), .235, .200, .055, 180, 'cep', sw); kutu((0, 1.415, z + .200), .200, .110, .045, 180, 'cep', sw)
for s in (-1, 1): kutu((s * .192, 1.235, z + .105), .120, .260, .078, 90 * s, 'cep', sw); kutu((s * .186, 1.440, z + .105), .100, .110, .060, 90 * s, 'cep', sw)
boru([(-.215, 1.585, z + .095), (-.205, 1.585, z + .095), (.205, 1.585, z + .095), (.215, 1.585, z + .095)], .062, 'minder', sw, 14); boru([(-.200, 1.035, z + .100), (-.19, 1.035, z + .100), (.19, 1.035, z + .100), (.200, 1.035, z + .100)], .050, 'minder', sw, 12)
for s in (-1, 1): boru([(s * .10 - .012, 1.585, z + .095), (s * .10 + .012, 1.585, z + .095)], .0655, 'kayis', sw, 14); boru([(s * .10 - .012, 1.035, z + .100), (s * .10 + .012, 1.035, z + .100)], .0535, 'kayis', sw, 12)
obek('govde')
# tabanca kılıfı (sağ kalça)
kutu((.226, .84, .035), .062, .185, .050, -92, 'cep', tek('thigh_r', pelvis=.25), 'plastik'); kutu((.228, .945, .045), .030, .07, .055, -92, 'plastik', tek('thigh_r', pelvis=.25), 'plastik', n=8)
for y in (.79, .86):
    p = kesit(1, y, grup('thigh_r', 'pelvis')); p = p[p[:, 0] > 0]; ce, r = cevre(p, 14); a = np.arange(14) * 2 * math.pi / 14; halkalar([[(max(.002, ce[0] + math.cos(t) * (q + .021)), y + dy, ce[1] + math.sin(t) * (q + .021)) for t, q in zip(a, YUM(r, 1))] for dy in (.013, -.013)], 'kayis', tek('thigh_r'))
MAVI_BAS = r'''
obek('k2')
K = kask(0.); ic = kask(-.010)[-1] + (0, .006, 0); halkalar(np.concatenate([K, (K[-1:] + (0, -.004, 0)) * (1, 1, 1), ic[None]]), 'kask', HB, [1] * 7 + [.7, .5], kapak=(True, False), ters=False)
def yuzey(q, t): i = q / (2 * math.pi) * n; j = np.interp(t, [.10, .28, .46, .63, .79, .92, 1.], range(7)); i0, j0 = int(i) % n, min(int(j), 5); u, v = i - int(i), j - j0; g = lambda y, x: K[y, x % n]; return (g(j0, i0) * (1 - u) + g(j0, i0 + 1) * u) * (1 - v) + (g(j0 + 1, i0) * (1 - u) + g(j0 + 1, i0 + 1) * u) * v
o = yuzey(1e-3, .86); kutu(o + (0, .004, -.006), .046, .040, .016, 0, 'plastik', HB, 'plastik', n=8, egim=.25); o = yuzey(math.pi, .74); kutu(o + (0, 0, .010), .07, .045, .026, 180, 'plastik', HB, 'plastik', n=8, egim=.35)
for s in (1, -1):
    qs = np.linspace(.75, 2.25, 7); L = []
    for t, o_ in ((.80, .002), (.82, .012), (.95, .012), (.97, .002)): L.append([(lambda p: p + (s * o_, 0, 0))(yuzey(q if s > 0 else 2 * math.pi - q, t)) for q in qs])
    halkalar(L, 'plastik', HB, acik=True, ters=s < 0)   # yan ray
    # kulaklık
    e = kmax[0] + .004; L = [[(s * (e + dx), 1.690 + math.cos(k) * r * 1.2, .025 + math.sin(k) * r) for k in np.arange(12) * 2 * math.pi / 12] for dx, r in ((-.012, .036), (.020, .036), (.030, .029), (.032, .012))]; halkalar(L, 'plastik', HB, kapak=(False, True), ters=s < 0)
    for p in ([(s * (e + .006), 1.735, -.035), (s * .070, 1.63, -.060), (s * .030, 1.588, -.085), (0, 1.583, -.090)], [(s * (e + .006), 1.71, .07), (s * .078, 1.63, -.035)]):   # çene kayışı
        p = f3(p); halkalar([[q + (0, .0, -.008), q + (s * .004, 0, .008)] for q in p], 'kayis', HB, acik=True, ters=False); halkalar([[q + (0, .0, -.008), q + (s * .004, 0, .008)] for q in p], 'kayis', HB, acik=True, ters=True)
boru([(-(kmax[0] + .02), 1.675, .0), (-.085, 1.640, -.07), (-.040, 1.622, -.118)], .0045, 'plastik', HB, 5)
# gözlük
gz = lambda x, o: -.082 - o + 6.2 * x * x + 60 * x ** 4 * 0; n = 22; a = np.arange(n) * 2 * math.pi / n; kn = lambda ex, rx, ry, o, dy=0: [(math.copysign(abs(math.cos(t)) ** ex, math.cos(t)) * rx, 1.707 + dy + math.copysign(abs(math.sin(t)) ** ex, math.sin(t)) * ry - .010 * max(0, 1 - abs(math.cos(t) * rx) / .022) * (math.sin(t) < 0) * -1, gz(math.copysign(abs(math.cos(t)) ** ex, math.cos(t)) * rx, o)) for t in a]
halkalar([kn(.55, .082, .036, .0), kn(.55, .084, .037, .026), kn(.55, .078, .032, .030), kn(.55, .073, .028, .027)], 'plastik', HB, ters=True, kir=40); C_ = f3(kn(.55, .073, .028, .027)); L = [C_, *(np.stack([C_[:, 0] * k, 1.707 + (C_[:, 1] - 1.707) * k, [gz(x * k, .029) for x in C_[:, 0]]], 1) for k in (.66, .33))]; P = np.vstack(L + [[(0, 1.707, gz(0, .029))]]); F = []
for i in range(2):
    for j in range(n): p, q = i * n + j, i * n + (j + 1) % n; F += [[p, q, q + n], [p, q + n, p + n]]
F += [[2 * n + j, 2 * n + (j + 1) % n, 3 * n] for j in range(n)]; ekle(P, F, bol('cam', .5 + P[:, 0] / .15, .5 - (P[:, 1] - 1.707) / .062), HB, 1., 80, ters=True)
for s in (-1, 1): q = [(s * .080, gz(.080, .010)), (s * .094, -.012), (s * (kmax[0] + .010), .035)]; [halkalar([[(x, 1.722, z) for x, z in q], [(x, 1.694, z) for x, z in q]], 'kayis', HB, acik=True, ters=t) for t in (False, True)]
'''
KIRMIZI_BAS = r'''
obek('k0')
def sapka(of):   # kasket kubbesi: kenarı düz, başa yakın
    L = []
    for t in np.array([.08, .28, .48, .68, .86, 1.]):
        r = []
        for q in a:
            c_, s_ = math.cos(q), math.sin(q); dip = 1.744 - .006 * (1 - c_); h = 1.838 + of - cy; e = math.acos(np.clip((dip - cy) / h, -1, 1)); f = t * e; rx, rz = kmax[0] + .012 + of, ((zc - kmin[2]) if c_ > 0 else (kmax[2] - zc)) + .012 + of; k = min(1, math.sin(f) ** .62) * (1 + .006 * math.sin(q * 6) * (t < .9)); r.append((s_ * rx * k, cy + h * math.cos(f) - .008 * (t < .2), zc - c_ * rz * k))
        L.append(r)
    return f3(L)
K = sapka(0.); ic = sapka(-.012)[-1] + (0, .004, 0); halkalar(np.concatenate([K, ic[None]]), 'bez', HB, [1, 1, 1, 1, .95, .8, .5], kapak=(True, False), ters=False)
qs = np.linspace(-.95, .95, 11); D0 = f3([(math.sin(q) * (kmax[0] + .013), 1.745, zc - math.cos(q) * (zc - kmin[2] + .013)) for q in qs])   # siperlik
sp = lambda k, y: f3([p + (0, -.018 * k - .010 * k * abs(math.sin(q)) ** 2 + y, -.068 * k * max(0, math.cos(q * 1.55)) ** .6) for p, q in zip(D0, qs)])
for y, tr in ((0, False), (-.005, True)): halkalar([sp(0, y), sp(.5, y), sp(1, y)], 'bez', HB, [.95, 1, 1] if y == 0 else [.5, .45, .4], acik=True, ters=tr)
halkalar([sp(1, 0), sp(1, -.005)], 'bez', HB, .8, acik=True, ters=False)
kutu((0, 1.790, float(K[3, 0, 2]) - .001), .052, .030, .006, 0, 'kayis', HB, 'kayis', n=8, egim=.35)
# güneş gözlüğü: iki cam, köprü, saplar
for s in (-1, 1):
    m = 14; g = np.arange(m) * 2 * math.pi / m; ca = lambda rx, ry, o: [(s * .036 + math.copysign(abs(math.cos(u)) ** .7, math.cos(u)) * rx, 1.712 + math.copysign(abs(math.sin(u)) ** .7, math.sin(u)) * ry, -.106 - o + 7. * (s * .036 + math.cos(u) * rx) ** 2) for u in g]
    halkalar([ca(.030, .020, -.010), ca(.031, .021, .002), ca(.027, .017, .004)], 'plastik', HB, ters=True, kir=40); C_ = f3(ca(.027, .017, .004)); P = np.vstack([C_, C_.mean(0) + (0, 0, -.002)]); F = [[j, (j + 1) % m, m] for j in range(m)]; ekle(P, F, bol('cam', .5 + (P[:, 0] - s * .036) / .06, .5 - (P[:, 1] - 1.712) / .04), HB, .8, 80, ters=True)
    boru([(s * .064, 1.716, -.074), (s * (kmax[0] + .008), 1.714, -.03), (s * (kmax[0] + .006), 1.706, .03)], .0035, 'plastik', HB, 5)
boru([(-.010, 1.716, -.108), (.010, 1.716, -.108)], .004, 'plastik', HB, 5)
'''
KEFIYE = r'''
obek('govde')
# kefiye: boyna dolanmış kalın kumaş, önde üçgen sarkar; ağzı ve burnu örter
n2 = 26; a2 = np.arange(n2) * 2 * math.pi / n2; wn = lambda y: (lambda u: (1 - u) * tek('spine_03') + u * tek('neck_01', Head=.6))(min(1, max(0, (y - 1.50) / .12))); L = []
for i, (y, rx, rz, on) in enumerate(((1.440, .118, .092, .030), (1.468, .142, .112, .040), (1.505, .140, .116, .030), (1.528, .116, .100, .018), (1.552, .124, .112, .020), (1.590, .106, .108, .014), (1.620, .090, .102, .010), (1.655, .082, .098, .006), (1.672, .076, .090, .0))):
    kv = .007 * np.sin(a2 * 5 + i * 1.7) + .004 * np.sin(a2 * 9 - i * 2.3); c_ = np.cos(a2); L.append(np.stack([np.sin(a2) * (rx + kv), y - .030 * np.clip(c_, 0, 1) ** 2 * (i < 3) + .006 * np.sin(a2 * 3 + i) + .012 * np.clip(c_, 0, 1) * (i > 6), .012 - .010 * (i > 4) - c_ * (rz + kv + on * np.clip(c_, 0, 1))], 1))
L = f3(L)[::-1]; halkalar(L, 'kefiye', np.stack([np.stack([wn(p[1]) for p in g]) for g in L]), [.75, .95, 1, .95, 1, .7, .95, 1, .8], ters=False)
u = np.linspace(-1, 1, 7); G = [f3([(x * .115 * (1 - k * .86), 1.462 - .150 * k - .012 * (1 - x * x), float(zon(np.array(x * .10 * (1 - k)), np.array(1.40 - .10 * k))) - .060 + .006 * math.sin(x * 7 + k * 4)) for x in u]) for k in np.linspace(0, 1, 5)]
for tr in (True, False): halkalar(G, 'kefiye', np.stack([np.broadcast_to(wg(1.42), (7, 22))] * 5), [1, .97, 1, .95, .9], acik=True, ters=tr)
'''
# ================= baş =================
HB = tek('Head'); kf = P0[KUL]; kf = kf[(kf[:, 1] > 1.70) & (np.abs(kf[:, 0]) < .12)]; kmin, kmax = kf.min(0), kf.max(0); print('bas', kmin.round(3), kmax.round(3)); zc = (kmin[2] + kmax[2]) / 2 + .004
n = 28; a = np.arange(n) * 2 * math.pi / n; cy = 1.700
def kask(of, t0=0.):
    L = []
    for t in np.array([.10, .28, .46, .63, .79, .92, 1.]):
        r = []
        for q in a:   # q=0 ön
            c_, s_ = math.cos(q), math.sin(q); dip = np.interp(abs((q + math.pi) % (2 * math.pi) - math.pi), [0, .55, 1.05, 1.35, 1.75, 2.1, 3.15], [1.752, 1.750, 1.742, 1.738, 1.700, 1.676, 1.668]); h = 1.846 + of - cy; e = math.acos(np.clip((dip - cy) / h, -1, 1)); f = t * e; rx, rz = kmax[0] + .024 + of, ((zc - kmin[2]) if c_ > 0 else (kmax[2] - zc)) + .022 + of; k = math.sin(f) ** .86 if f < math.pi / 2 else 1 - .06 * (f - math.pi / 2); r.append((s_ * rx * k, cy + h * math.cos(f), zc - c_ * rz * k))
        L.append(r)
    return f3(L)
exec(compile(KIRMIZI_BAS, 'kirmizi_bas', 'exec'))
if T2: exec(compile(KEFIYE, 'kefiye', 'exec'))
n = 28; a = np.arange(n) * 2 * math.pi / n; exec(compile(MAVI_BAS, 'mavi_bas', 'exec'))
# 3. seviye kask (2.nin üstüne): alında kaldırılmış dörtlü gece görüşü, çene ve yanak zırhı, ense plakası
obek('k3'); o = yuzey(1e-3, .72); kutu(o + (0, .012, -.018), .060, .050, .036, 0, 'plastik', HB, 'plastik', n=8); kutu(o + (0, .034, -.050), .130, .022, .034, 0, 'plastik', HB, 'plastik', n=8)
for x, yw in ((-.062, .30), (-.022, .06), (.022, -.06), (.062, -.30)):
    e = f3([-math.sin(yw), .30, -math.cos(yw)]); e /= np.linalg.norm(e); q = o + (x, .034, -.052); boru([q, q + e * .012, q + e * .068, q + e * .080], .0185, 'plastik', HB, 12); boru([q + e * .074, q + e * .0835], .0150, 'vizor', HB, 12)
boru([o + (0, .050, -.03), yuzey(1e-3, .30) + (0, .012, 0), yuzey(math.pi, .30) + (0, .010, 0), yuzey(math.pi, .62) + (0, 0, .012)], .0045, 'kayis', HB, 5); kutu(yuzey(math.pi, .84) + (0, -.028, .012), .135, .085, .024, 180, 'kask', HB, 'plastik', n=10, egim=-.15)
cn = lambda q, y, o_: (math.sin(q) * (.090 + o_ - .016 * max(0, (1.655 - y) / .07)), y, .012 - math.cos(q) * (.132 + o_ - .022 * max(0, (1.650 - y) / .07)))   # çene zırhı: gözlüğün altından çeneye
qs = np.linspace(-1.50, 1.50, 15); up = lambda q: 1.683 + .034 * min(1, max(0, (abs(q) - .75) / .5)); halkalar([[cn(q, y0 if y0 else up(q), o_) for q in qs] for y0, o_ in ((0, -.008), (0, .004), (1.655, .010), (1.615, .006), (1.578, -.008), (1.580, -.018))], 'kask', HB, [.7, 1, 1, .95, .8, .5], acik=True, ters=False, uv=(.05, .95, .30, .80))
for s in (-1, 1): kutu(f3(cn(s * .42, 1.638, .014)), .040, .030, .012, s * -24, 'plastik', HB, 'plastik', n=8)
# 1. seviye: motosiklet kaskı; başı bütün kapatan parlak kabuk, koyu camlı vizör, çenelik
obek('k1'); nm = 30; am = np.arange(nm) * 2 * math.pi / nm; mc = f3([0, 1.712, zc - .006])
def moto(q, y, o_=0.):   # q=0 ön
    c_, s_ = math.cos(q), math.sin(q); h = (y - mc[1]) / (.148 + o_ if y > mc[1] else .215); k = math.sqrt(max(0., 1 - h * h)); cik = .020 * max(0., c_) ** 3 * min(1, max(0, (1.690 - y) / .05)); return (s_ * (kmax[0] + .040 + o_) * k, y, mc[2] - c_ * ((zc - kmin[2] if c_ > 0 else kmax[2] - zc) + .038 + o_) * k - cik)
ys = [1.858, 1.850, 1.832, 1.806, 1.775, 1.742, 1.710, 1.680, 1.650, 1.622, 1.600, 1.590]; L = f3([[moto(q, y + (.018 * (1 - math.cos(q)) / 2 if y < 1.63 else 0)) for q in am] for y in ys]); halkalar(np.concatenate([L, L[-1:] * (.86, 1, .90) + (0, .008, .002)]), 'moto', HB, [1] * 11 + [.8, .3], kapak=(True, False), ters=False)
qs = np.linspace(-1.22, 1.22, 15)
for kare, o_, y0, y1, kc in (('plastik', .0035, 1.664, 1.772, .9), ('vizor', .0075, 1.673, 1.763, 1.)): vy = lambda k, q: y0 + (y1 - y0) * k + (.012 * (abs(q) / 1.22) ** 4) * (1 - 2 * k); halkalar([[moto(q * (1 if kare == 'vizor' else 1.04), vy(k, q), o_ + (-.006 if k in (0, 1) else 0)) for q in qs] for k in (1, .97, .75, .5, .25, .03, 0)], kare, HB, kc, acik=True, ters=False)
for s in (-1, 1): p = f3(moto(s * 1.26, 1.722, .004)); halkalar([[p + (s * dx, math.cos(k) * r, math.sin(k) * r) for k in np.arange(12) * 2 * math.pi / 12] for dx, r in ((-.010, .019), (.006, .019), (.010, .015), (.010, .001))], 'celik', HB, ters=s < 0)
for k in (-1, 0, 1): kutu(f3(moto(k * .20, 1.628, .001)), .026, .010, .008, k * -12, 'plastik', HB, 'plastik', n=6)
kutu(f3(moto(math.pi, 1.800, .004)), .100, .022, .030, 180, 'moto', HB, 'plastik', n=10)
# ================= doku =================
def alan(w, h, a, b_, sx=1., sy=1.):   # dikişsiz bant geçiren gürültü
    f = np.fft.fft2(rg.normal(size=(h, w))); q = np.hypot(np.fft.fftfreq(h)[:, None] * sy, np.fft.fftfreq(w)[None] * sx) + 1e-6; z = np.real(np.fft.ifft2(f * np.exp(-(q / b_) ** 2) * (1 - np.exp(-(q / a) ** 2)))); return z / z.std()
AT = np.full((1024, 1024, 3), 40.); yaz = lambda n, a: AT.__setitem__((slice(R[n][1], R[n][1] + R[n][3]), slice(R[n][0], R[n][0] + R[n][2])), a)
def dokuma(w, h, k=.05): y, x = np.mgrid[0:h, 0:w]; return 1 + k * ((x + y) % 2 * 2 - 1) * .6 + k * rg.normal(size=(h, w)) * .8 - .07 * ((x % 8 == 0) | (y % 8 == 0))
def kamuf(w, h, olc=1.):
    KM = ((160, 137, 101), (138, 112, 78), (112, 86, 58), (88, 70, 50), (190, 170, 132)) if T2 else ((70, 78, 92), (50, 58, 74), (38, 44, 56), (23, 26, 34), (100, 108, 120)); c = np.empty((h, w, 3)); c[:] = KM[0]; g = alan(w, h, .004, .012 * olc) + .35 * alan(w, h, .02, .05 * olc); c[g > .15] = KM[1]; g = alan(w, h, .004, .016 * olc, .8, 1.3) + .3 * alan(w, h, .02, .06 * olc); c[g > .75] = KM[2]; g = alan(w, h, .006, .02 * olc, .7, 1.5) + .3 * alan(w, h, .02, .07 * olc); c[g > 1.15] = KM[3]; g = alan(w, h, .008, .024 * olc, .7, 1.4); c[g < -1.55] = KM[4]; im = Image.fromarray(c.astype('u1')).filter(ImageFilter.GaussianBlur(.6)); return np.asarray(im, float) * dokuma(w, h)[..., None]
def kivrim(w, h, merk, guc=.17):   # yatık kumaş kırışıkları; merk: [(v, genişlik, güç)]
    z = alan(w, h, .012, .035, .45, 1.6); s = np.roll(z, -2, 0) - np.roll(z, 2, 0); s /= s.std(); v = np.linspace(0, 1, h)[:, None]; k = .45 + sum(g * np.exp(-((v - m) / q) ** 2) for m, q, g in merk); return 1 + guc * s * k * .55
def dik(d, xy, c=(40, 38, 28), w=1): d.line(xy, fill=c, width=w)
def resim(n, a, fn): im = Image.fromarray(np.clip(a, 0, 255).astype('u1')); fn(ImageDraw.Draw(im), *im.size); yaz(n, np.asarray(im, float))
def kargo(d, w, h):
    for x in (0, w // 2): dik(d, [(x + 1, 0), (x + 1, h)]); [d.point((x + 4, y), fill=(170, 160, 120)) for y in range(0, h, 4)]
    for x0 in (w - 46, -46, w // 2 - 46 if False else w - 46): d.rectangle((x0, h * .24, x0 + 92, h * .46), outline=(44, 42, 30), width=2); d.rectangle((x0, h * .24, x0 + 92, h * .30), outline=(40, 38, 28), width=2); d.line((x0 + 2, h * .305, x0 + 90, h * .305), fill=(60, 58, 42), width=3); [d.line((x0 + k, h * .31, x0 + k, h * .46), fill=(74, 72, 50)) for k in (30, 62)]
w, h = R['paca'][2:]; resim('paca', kamuf(w, h) * kivrim(w, h, [(.58, .07, 1.3), (.9, .10, 1.4), (.12, .08, 1.)])[..., None], kargo)
def kolcu(d, w, h): dik(d, [(1, 0), (1, h)]); d.rectangle((0, h - 22, w, h - 1), outline=(44, 42, 30), width=2); d.rectangle((w * .02, h * .16, w * .26, h * .34), outline=(48, 46, 32), width=2); d.rectangle((w * .06, h * .19, w * .22, h * .30), fill=(150, 40, 34) if T2 else (120, 140, 170)); d.line((w * .02, h * .20, w * .26, h * .20), fill=(48, 46, 32), width=2)
w, h = R['kol'][2:]; resim('kol', kamuf(w, h, 1.1) * kivrim(w, h, [(.5, .1, 1.3), (.92, .08, 1.2), (.1, .1, 1.)])[..., None], kolcu)
w, h = R['ceket'][2:]; resim('ceket', kamuf(w, h) * kivrim(w, h, [(.75, .2, .8), (.2, .15, .6)])[..., None], lambda d, w, h: [dik(d, [(w / 4, 0), (w / 4, h)], w=2), dik(d, [(w * .75, h * .3), (w * .75, h)])])
def bez(w, h, c=(84, 80, 58), k=.09): y, x = np.mgrid[0:h, 0:w]; return f3(c) * (1 + k * (((x // 2 + y // 2) % 2) * 2 - 1) * .5 + k * rg.normal(size=(h, w)) * .6 + .05 * alan(w, h, .01, .04))[..., None]
def molle(d, w, h):
    for i in range(8):
        y = h * (.10 + i * .112); d.rectangle((8, y, w - 8, y + 13), fill=(96, 92, 66)); d.line((8, y, w - 8, y), fill=(122, 116, 86)); d.line((8, y + 13, w - 8, y + 13), fill=(34, 32, 24), width=2)
        for x in range(8, w - 6, 40): d.line((x, y, x, y + 13), fill=(48, 46, 32), width=2)
    d.rectangle((w * .33, h * .03, w * .67, h * .12), fill=(62, 62, 46), outline=(38, 36, 26))
w, h = R['molle'][2:]; resim('molle', bez(w, h), molle); w, h = R['bez'][2:]; yaz('bez', bez(w, h))
def sarjorcep(d, w, h):
    d.rectangle((1, 1, w - 2, h - 2), outline=(40, 38, 28), width=3); [(d.rectangle((6, y, w - 7, y + 12), fill=(98, 94, 68)), d.line((6, y + 13, w - 7, y + 13), fill=(34, 32, 24), width=2)) for y in (int(h * .52), int(h * .72))]; [d.line((x, h * .52, x, h * .52 + 12), fill=(46, 44, 32), width=2) or d.line((x, h * .72, x, h * .72 + 12), fill=(46, 44, 32), width=2) for x in range(8, w, 28)]
    d.line((w * .5, 0, w * .5, h * .36), fill=(24, 24, 22), width=7); d.rectangle((w * .40, h * .33, w * .60, h * .41), fill=(30, 30, 28)); d.line((4, h * .10, w - 5, h * .10), fill=(44, 42, 30), width=2)
w, h = R['sarjor'][2:]; resim('sarjor', bez(w, h, (90, 86, 62)), sarjorcep)
def cep(d, w, h): d.rectangle((1, 1, w - 2, h - 2), outline=(40, 38, 28), width=3); d.rectangle((3, 3, w - 4, h * .40), fill=None, outline=(36, 34, 24), width=3); d.line((3, h * .42, w - 4, h * .42), fill=(30, 28, 20), width=5); d.rectangle((w * .38, h * .22, w * .62, h * .56), fill=(100, 96, 70), outline=(48, 46, 32)); d.rectangle((w * .36, h * .40, w * .64, h * .50), fill=(28, 28, 26)); d.line((6, h * .80, w - 7, h * .80), fill=(98, 94, 68), width=10); d.line((6, h * .835, w - 7, h * .835), fill=(36, 34, 24), width=2)
w, h = R['cep'][2:]; resim('cep', bez(w, h, (90, 86, 62)), cep)
def canta(d, w, h):
    d.rounded_rectangle((3, 3, w - 4, h - 4), 26, outline=(42, 40, 28), width=4); d.arc((16, 14, w - 17, h * .9), 180, 360, fill=(26, 26, 22), width=5)
    for y in (.30, .40, .50): d.rectangle((12, h * y, w - 13, h * y + 13), fill=(98, 94, 68)); d.line((12, h * y + 14, w - 13, h * y + 14), fill=(34, 32, 24), width=2); [d.line((x, h * y, x, h * y + 13), fill=(48, 46, 32), width=2) for x in range(16, w - 12, 34)]
    for x in (.2, .8): d.rectangle((w * x - 7, 6, w * x + 7, h - 8), fill=(76, 72, 52), outline=(44, 42, 30)); d.rectangle((w * x - 12, h * .2, w * x + 12, h * .26), fill=(26, 26, 24))
w, h = R['sirt'][2:]; resim('sirt', bez(w, h), canta)
w, h = R['kask'][2:]; a = kamuf(w, h, 1.2) * .5 + f3((104, 102, 76)) * .5; a = a * (1 + .03 * rg.normal(size=(h, w)))[..., None]
def kaskd(d, w, h):   # u: 0 ön, .5 arka; v: tepe -> kenar
    for x in (.12, .88, .38, .62): d.rounded_rectangle((w * x - 17, h * .36, w * x + 17, h * .66), 5, fill=(62, 64, 48), outline=(48, 48, 36))
    for x in (0, 1): d.rectangle((w * x - 20, h * .30, w * x + 20, h * .60), fill=(62, 64, 48))
    d.rectangle((0, h * .955, w, h), fill=(34, 34, 30)); [d.ellipse((w * x - 3, h * .82, w * x + 3, h * .82 + 6), fill=(30, 30, 28)) for x in (.07, .22, .33, .67, .78, .93)]; [d.line((x, y, x + rg.integers(4, 14), y + rg.integers(-3, 4)), fill=(140, 136, 108)) for x, y in zip(rg.integers(0, w, 26), rg.integers(10, h * .9, 26))]
resim('kask', a, kaskd)
w, h = R['orgu'][2:]; y, x = np.mgrid[0:h, 0:w]; a = f3((50, 52, 46)) * (1 + .16 * np.sin(x * 1.57) * (.6 + .4 * np.sin(y * 1.57 + (x // 4) * 3.14)) + .05 * rg.normal(size=(h, w)) + .10 * alan(w, h, .01, .05, .6, 1.4))[..., None]
yaz('orgu', a); w, h = R['deri'][2:]; a = f3((92, 72, 48)) * (1 + .05 * rg.normal(size=(h, w)) + .10 * alan(w, h, .008, .05) + .05 * alan(w, h, .06, .2))[..., None]
def botd(d, w, h):
    d.line((0, h * .62, w * .52, h * .60, w * .60, h * .3), fill=(52, 40, 26), width=3); d.line((w * .70, h, w * .66, h * .55, w * .72, 0), fill=(52, 40, 26), width=3)
    for i in range(7): y = h * (.10 + i * .085); x = w * (.44 - i * .034); d.line((x - 16, y - 5, x + 20, y + 7), fill=(34, 28, 20), width=4); d.line((x - 16, y + 7, x + 20, y - 5), fill=(44, 36, 24), width=3); d.ellipse((x + 18, y - 3, x + 25, y + 4), fill=(150, 140, 110))
resim('deri', a, botd); w, h = R['taban'][2:]; resim('taban', f3((40, 36, 32)) * (1 + .06 * rg.normal(size=(h, w)))[..., None], lambda d, w, h: [d.line((x, h * .35, x, h * .8), fill=(22, 20, 18), width=3) for x in range(2, w, 8)])
w, h = R['cam'][2:]; y, x = np.mgrid[0:h, 0:w] / f3([h, w])[:, None, None]; a = f3((26, 30, 34)) * (1 - y)[..., None] + f3((84, 48, 20)) * y[..., None]; k = np.exp(-(((y - .30 + .12 * np.cos((x - .5) * 5)) / .10) ** 2)); a = a + k[..., None] * f3((120, 140, 150)) * .8; a += (np.abs(x - y * .25 - .62) < .035)[..., None] * 34.; yaz('cam', a)
w, h = R['eldiven'][2:]; a = f3((58, 54, 44)) * (1 + .06 * rg.normal(size=(h, w)) + .08 * alan(w, h, .02, .08))[..., None]; a[:, w // 2:] *= .72; resim('eldiven', a, lambda d, w, h: [d.rounded_rectangle((w * .20, h * .18, w * .30, h * .84), 6, fill=(34, 34, 32), outline=(20, 20, 18)), d.rectangle((0, h * .1, w * .09, h * .95), fill=(40, 40, 36)), [d.line((w * .30, h * q, w * .5, h * q), fill=(38, 36, 28), width=2) for q in (.3, .5, .7)]])
w, h = R['dizlik'][2:]; resim('dizlik', f3((58, 56, 44)) * (1 + .04 * rg.normal(size=(h, w)) + .06 * alan(w, h, .02, .1))[..., None], lambda d, w, h: [d.rounded_rectangle((w * .16, h * .16, w * .84, h * .84), 14, outline=(30, 30, 24), width=4), [d.line((w * .26, h * q, w * .74, h * q), fill=(36, 36, 28), width=5) for q in (.36, .5, .64)], [d.line((x, y, x + 9, y + 3), fill=(110, 106, 86)) for x, y in zip(rg.integers(30, 120, 12), rg.integers(30, 130, 12))]])
for n, c_ in (('plastik', (32, 32, 31)), ('celik', (46, 47, 50)), ('kayis', (70, 66, 48))): w, h = R[n][2:]; yaz(n, f3(c_) * (1 + .05 * rg.normal(size=(h, w)))[..., None] * (1 + (.10 * np.sin(np.arange(w) * 1.57)[None, :, None] if n == 'kayis' else 0)))
# takım renkleri: karenin açık-koyu dokusu kalır, rengi değişir
w, h = R['kefiye'][2:]; y, x = np.mgrid[0:h, 0:w]; k = 14; ko = ((x % k < 7) ^ (y % k < 7)) | (((x + y) % k < 3) & (y % 28 < 14)); a = np.where(ko[..., None], f3((118, 34, 30)), f3((196, 184, 164))) * (1 + .06 * rg.normal(size=(h, w)) + .10 * alan(w, h, .01, .04))[..., None]; a[(x % 84) < 4] = (70, 22, 20); yaz('kefiye', a)
RENK = dict(ceket=(110, 57, 44), kol=(110, 57, 44), molle=(146, 118, 80), bez=(142, 116, 80), sarjor=(150, 122, 84), cep=(146, 118, 80), sirt=(146, 118, 80), kayis=(104, 82, 54), deri=(126, 92, 56), dizlik=(92, 76, 54), eldiven=(86, 70, 50), orgu=(70, 58, 48)) if T2 else dict(molle=(45, 48, 56), bez=(42, 45, 52), sarjor=(48, 51, 59), cep=(46, 49, 57), sirt=(45, 48, 56), kayis=(34, 36, 42), deri=(46, 44, 44), dizlik=(36, 38, 43), eldiven=(42, 44, 50), orgu=(36, 38, 44), kask=(62, 70, 86))
for n, c_ in RENK.items():
    x, y, w, h = R[n]; q = AT[y:y + h, x:x + w].mean(2, keepdims=True); q = q / q.mean(); AT[y:y + h, x:x + w] = f3(c_) * (1 + (q - 1) * (.55 if n in ('ceket', 'kol') else .85))
# motosiklet kaskı: parlak beyaz, kırmızı ve siyah şeritli; vizör ve minder
w, h = R['moto'][2:]; y, x = np.mgrid[0:h, 0:w] / f3([h, w])[:, None, None]; q = np.abs((x + .5) % 1 - .5) * 2; a = np.full((h, w, 3), 214.); a[np.abs(q - .30 - .22 * y) < .085] = (178, 26, 24); a[np.abs(q - .44 - .22 * y) < .030] = (26, 27, 30); a[(q > .62) & (np.abs(y - .55 - .25 * (q - .8)) < .10)] = (178, 26, 24); a[(q > .62) & (np.abs(y - .72 - .25 * (q - .8)) < .035)] = (26, 27, 30); a[y > .93] = (30, 30, 33); yaz('moto', a * (1 + .10 * np.exp(-((y - .22) / .10) ** 2) - .12 * y)[..., None])
w, h = R['vizor'][2:]; y, x = np.mgrid[0:h, 0:w] / f3([h, w])[:, None, None]; a = f3((16, 19, 26)) + np.exp(-((y - .20 - .10 * (2 * x - 1) ** 2) / .09) ** 2)[..., None] * f3((95, 118, 140)) + (np.abs(x - .72 + .20 * y) < .03)[..., None] * 36.; yaz('vizor', a)
w, h = R['minder'][2:]; y = np.mgrid[0:h, 0:w][0]; yaz('minder', (f3((112, 74, 40)) if T2 else f3((86, 92, 62))) * (1 + .05 * rg.normal(size=(h, w)) - .10 * (y % 10 < 2))[..., None])
if '-y' in sys.argv:   # yalnız yeni kareler var olan dokuya işlenir (kıyafet dokuları da dâhil)
    for f in sys.argv[sys.argv.index('-y') + 1:]: q = np.asarray(Image.open(f).convert('RGB')).copy(); q[800:, 800:] = np.clip(AT[800:, 800:], 0, 255).astype('u1'); Image.fromarray(q).save(f, quality=93)
else: Image.fromarray(np.clip(AT * 1.0, 0, 255).astype('u1')).save(TEX, quality=91)
VV = np.vstack(OUTV); II = np.vstack(OUTI); assert len(VV) < 65535
# Uzaktan çizilen hafif hâller: köşe sırası uzak -> yakın
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__))); from hafiflet import sade, duzenle
AG = np.zeros((len(VV), nb)); [np.add.at(AG, (np.arange(len(VV)), VV[:, 9 + k].astype(int)), VV[:, 13 + k]) for k in range(4)]
GR_ = np.concatenate([np.full(len(np.asarray(i).reshape(-1, 3)), g) for i, g in zip(OUTI, GRUP)]); G3 = []
for g in range(len(OB)):   # her öbek ayrı sadeleşir
    F = II.reshape(-1, 3)[GR_ == g]
    if not len(F): G3.append([F, F, F]); continue
    G3.append([F] + sade(VV[:, :3], VV[:, 3:6], VV[:, 17:19], F, [int(len(F) * .42), int(len(F) * .156)], AG, (.012, .035)))
# köşeler: uzak hâlin kullandıkları önde; üçgenler öbek öbek sıralanır
sec, _ = duzenle([np.concatenate([G3[g][k] for g in range(len(OB))]) for k in range(3)], len(VV)); yeni = -np.ones(len(VV), int); yeni[sec] = np.arange(len(sec)); VV = VV[sec]
from hafiflet import sirala
LG = [[sirala(yeni[G3[g][k]], len(VV)) if len(G3[g][k]) else G3[g][k] for g in range(len(OB))] for k in range(3)]; LL = [np.concatenate(l) for l in LG]
if not T2:   # sonradan eklenen klipler (ölüm, hava, çömelme) eldeki dosyadan alınır
    e = open(sys.argv[4], 'rb').read(); _v, _b, _i, nc, *_ = struct.unpack_from('<7i', e, 4); KLIP = e[(32 if e[3:4] == b'2' else 32 + 144) + _v * 76 + _i * 2:]
open(OUT, 'wb').write(b'SKN3' + struct.pack('<7i', len(VV), nb, sum(l.size for l in LL), 0 if T2 else nc, *(l.size for l in LL)) + struct.pack('<36i', *(x.size for l in LG for x in l)) + VV.astype('<f4').tobytes() + b''.join(l.astype('<u2').tobytes() for l in LL) + (b'' if T2 else KLIP)); print('kose', len(VV), 'ucgen', [len(l) for l in LL], 'kose araligi', [int(l.max()) + 1 for l in LL])
