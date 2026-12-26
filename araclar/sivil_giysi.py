# Sivil kıyafetler: asker_giysi.py'nin gövdesi, yeleği, kaskları ve çantaları aynen kullanılır (hayatta kalma türünde üstüne giyilir); altına sivil elbise, yüz ve saç yapılır.
# Yüz, saç ve göz: Quaternius Universal Base Characters (CC0), aynı iskelet; 180 derece döndürülür.
# Kullanım: python -P sivil_giysi.py <ham.skn> <UBC klasörü> <assets/models> <ad> [<ad> ...]      -> sivil_<ad>.skn / .jpg
# Doku 1024x2048: üst yarı askerin teçhizatı, alt yarı elbise.
import os, sys, json, base64
KAYNAK, UBC, CIKTI = sys.argv[1:4]; ADLAR = sys.argv[4:]; YOL = os.path.dirname(os.path.abspath(__file__))
if len(ADLAR) > 1:
    import subprocess
    r = [subprocess.Popen([sys.executable, '-P', os.path.abspath(__file__), KAYNAK, UBC, CIKTI, a]) for a in ADLAR]; sys.exit(max(p.wait() for p in r))
AD = ADLAR[0]; S_ = open(os.path.join(YOL, 'asker_giysi.py'), encoding='utf8').read(); ara = lambda a, b: S_[S_.index(a):S_.index(b)]
sys.argv = ['asker_giysi.py', KAYNAK, os.path.join(CIKTI, f'sivil_{AD}.skn'), os.path.join(CIKTI, f'sivil_{AD}.jpg')]; __file__ = os.path.join(YOL, 'asker_giysi.py')
# ust: gövde kumaşı; pac: pantolon; kol: 0 uzun, 1 kısa; bol: ek bolluk; yaka: hangi yaka; bas: saç / şapka
KIYAFET = {
    'sokak': dict(sac='Hair_SimpleParted', sacr=(58, 40, 28), sakal=0, ten='Ligh', bol=.008, yaka='kapus', kemer=0),
    'esofman': dict(sac='Hair_Buzzed', sacr=(34, 28, 26), sakal=0, ten='Dark', bol=.006, yaka='dik', kemer=0),
    'yaz': dict(sac='Hair_SimpleParted', sacr=(120, 84, 44), sakal=0, ten='Ligh', bol=.010, yaka='gomlek', kisa=1, sort=1, gozluk=1, kemer=0),
    'deri': dict(sac='Hair_SimpleParted', sacr=(30, 24, 22), sakal=1, ten='Ligh', bol=.006, yaka='ceket', kemer=1),
    'oduncu': dict(sac='sapka', sacr=(92, 50, 26), sakal=1, ten='Ligh', bol=.007, yaka='gomlek', kemer=1, bot=1),
    'takim': dict(sac='Hair_SimpleParted', sacr=(26, 22, 20), sakal=0, ten='Ligh', bol=.005, yaka='klapa', gozluk=1, kemer=1),
    'parka': dict(sac='Hair_Buzzed', sacr=(40, 32, 28), sakal=1, ten='Dark', bol=.020, yaka='kapus', kemer=0, bot=1),
    'altin': dict(sac='Hair_SimpleParted', sacr=(196, 190, 180), sakal=1, ten='Dark', bol=.005, yaka='klapa', gozluk=1, kemer=1),
}[AD]
Kg = lambda k: KIYAFET.get(k, 0)
exec(compile(ara('import os, sys', '# ================= gövdenin görünen'), 'govde', 'exec'))
for n, *q in (('yuz', 0, 1024, 512, 512), ('ust', 512, 1024, 512, 512), ('pac', 0, 1536, 384, 448), ('kolu', 384, 1536, 320, 384), ('sac', 704, 1536, 160, 160), ('gom', 864, 1536, 160, 160), ('ten', 704, 1696, 160, 160), ('goz', 864, 1696, 128, 128), ('ayk', 704, 1856, 224, 128), ('aykt', 928, 1856, 96, 64), ('kap', 0, 1984, 384, 64), ('kem', 384, 1920, 320, 40), ('yak', 384, 1960, 320, 88)): R[n] = q
def gltf(p):
    p = os.path.join(UBC, p); j = json.load(open(p)); B = [open(os.path.join(os.path.dirname(p), b['uri']), 'rb').read() if not b['uri'].startswith('data:') else base64.b64decode(b['uri'].split(',')[1]) for b in j['buffers']]
    def acc(i): a = j['accessors'][i]; v = j['bufferViews'][a['bufferView']]; t = {5121: 'u1', 5123: '<u2', 5125: '<u4', 5126: '<f4'}[a['componentType']]; k = {'SCALAR': 1, 'VEC2': 2, 'VEC3': 3, 'VEC4': 4}[a['type']]; return np.frombuffer(B[v['buffer']], t, a['count'] * k, v.get('byteOffset', 0) + a.get('byteOffset', 0)).reshape(-1, k)
    return {m['name']: tuple(acc(q).astype(t) for q, t in ((m['primitives'][0]['attributes']['POSITION'], float), (m['primitives'][0]['indices'], int), (m['primitives'][0]['attributes']['TEXCOORD_0'], float))) for m in j['meshes']}
def cevir(m): P, F, U = m; return P * (-1, 1, -1), F.reshape(-1, 3), U
SBAS = 'Hairstyles/Rigged to Head Bone/glTF (Godot -Unreal)/'
# ---------- kumaş kabuğu: ham gövdenin yüzleri yumuşatılıp dışarı itilir ----------
u_, inv_ = np.unique(P0.round(4), axis=0, return_inverse=True); inv_ = inv_.ravel(); FW = inv_[I0]; PW = np.zeros((len(u_), 3)); np.add.at(PW, inv_, P0); PW /= np.bincount(inv_)[:, None]; WW = np.zeros((len(u_), 22)); np.add.at(WW, inv_, W22); WW /= WW.sum(1, keepdims=True)
def komsu(F, n):
    A = np.zeros((n, 3)); return np.unique(np.sort(np.concatenate([F[:, [0, 1]], F[:, [1, 2]], F[:, [2, 0]]]), 1), axis=0)
def yumusat(P, F, k, sabit=None):
    E_ = komsu(F, len(P)); d = np.zeros(len(P)); np.add.at(d, E_.ravel(), 1); P = P.copy(); s = d > 0
    if sabit is not None: s &= ~sabit
    for _ in range(k): T_ = np.zeros_like(P); np.add.at(T_, E_[:, 0], P[E_[:, 1]]); np.add.at(T_, E_[:, 1], P[E_[:, 0]]); P[s] = P[s] * .4 + .6 * T_[s] / d[s][:, None]
    return P
def normal(P, F): n = np.cross(P[F[:, 1]] - P[F[:, 0]], P[F[:, 2]] - P[F[:, 0]]); N_ = np.zeros_like(P); [np.add.at(N_, F[:, k], n) for k in range(3)]; return N_ / (np.linalg.norm(N_, axis=1, keepdims=True) + 1e-12)
cw = PW[FW].mean(1); dw = WW.argmax(1)[FW]; axw = np.abs(cw[:, 0]); kolw = axw > .235; govx = axw > .275; UB = Kg('bol')
def parca(sec, kare, fn, of=0., yum=0, col=1., kir=70.):
    F = FW[sec]; e_ = np.sort(np.concatenate([F[:, [0, 1]], F[:, [1, 2]], F[:, [2, 0]]]), 1); e_, c_ = np.unique(e_, axis=0, return_counts=True); kn = np.zeros(len(PW), bool); kn[e_[c_ == 1].ravel()] = 1; P = yumusat(PW, F, yum, kn) if yum else PW.copy(); Q = P + normal(PW, FW) * (of(PW) if callable(of) else of)[..., None] if callable(of) else P + normal(PW, FW) * of
    if kare == 'ust': r_ = np.hypot(Q[:, 0], Q[:, 2] - .02); Q[:, 1] = np.minimum(Q[:, 1], 1.500 + np.maximum(0, r_ - .080) * .95)
    k, i = np.unique(F, return_inverse=True); i = i.reshape(-1, 3); ekle(Q[k], i, fn(Q[F]), WW[k], col(PW[k]) if callable(col) else col, kir)
def uust(q): on = (np.cross(q[:, 1] - q[:, 0], q[:, 2] - q[:, 0])[:, 2] < 0)[:, None]; return bol('ust', (np.where(on, -1, 1) * q[..., 0] + .27) / .54 * .5 + np.where(on, 0, .5), 1 - (q[..., 1] - .86) / .75)
yok = np.isin(dw, [9, 13]).sum(1) >= 2; bacw = np.isin(dw, [14, 15, 16, 17, 18, 19, 20, 21]).all(1)
govw = (cw[:, 1] > .955) & (cw[:, 1] < 1.565) & ~govx & ~bacw
obek('govde')
parca(govw, 'ust', uust, lambda P: np.interp(P[:, 1], [.95, 1.05, 1.30, 1.44, 1.50, 1.54, 1.57], [.012, .012, .015, .018, .016, .012, .010]) + UB * np.interp(P[:, 1], [1.0, 1.4, 1.52], [1, 1, .2]), 5, lambda P: np.clip(.80 + np.abs(P[:, 1] - .92) * 3, .8, 1.))
# etek: gövdenin altında kumaş kalçadan sarkar
gtb = grup('pelvis', 'spine_01', 'spine_02', 'spine_03', 'thigh_l', 'thigh_r'); ALT = {'parka': .80, 'takim': .86, 'altin': .86, 'yaz': .90}.get(AD, .925); nE = 32; aE = np.arange(nE) * 2 * math.pi / nE; L = []; ysE = [1.10, 1.05, 1.00, .96, ALT + .012, ALT, ALT + .010]
for i, y in enumerate(ysE):
    p = kesit(1, max(y, .90), gtb); ce, r = cevre(p, nE); r = YUM(r, 3); o = [.004, .013, .016, .018, .019, .017, .004][i] + UB * min(1, i / 2) + .003 * np.sin(aE * 3 + 1) + .002 * np.sin(aE * 7 + 2); L.append(np.stack([ce[0] + np.cos(aE) * (r + o), 0 * aE + y, ce[1] + np.sin(aE) * (r + o)], 1))
L = f3(L); We = agirlik(L.reshape(-1, 3) * (1, 1, 1) + (0, 0, 0), gtb, 8).reshape(len(ysE), nE, 22)
def serit(L, W, fn, col=1., ters=False, kir=60.):   # halka dizisi, izdüşüm UV
    r, n = L.shape[:2]; F = []
    for i in range(r - 1):
        for j in range(n): a_, b_ = i * n + j, i * n + (j + 1) % n; F += [[a_, b_, b_ + n], [a_, b_ + n, a_ + n]]
    P = L.reshape(-1, 3); F = np.asarray(F); F = F[:, ::-1] if ters else F; ekle(P, F, fn(P[F]), W.reshape(-1, 22), np.repeat(f3(col), n) if np.ndim(col) else col, kir)
uetek = lambda q: (lambda on: bol('ust', (np.where(on, -1, 1) * np.clip(q[..., 0], -.265, .265) + .27) / .54 * .5 + np.where(on, 0, .5), np.clip(1 - (q[..., 1] - .86) / .75, 0, .995)))((q[..., 2].mean(1) < .01)[:, None])
serit(L, We, uetek, [1, 1, 1, 1, .97, .85, .5])
if Kg('kemer') and ALT > .9:   # kemer
    pass
# ---------- pantolon ----------
SORT = Kg('sort')
for s in (-1, 1):
    y_ = [.985, .95, .91, .86, .80, .73, .66, .60, .555, .55, .54] if SORT else [.985, .95, .91, .86, .80, .73, .66, .60, .555, .52, .48, .42, .36, .30, .25, .20, .16, .125, .10, .098]; n = 18; L = []; yn = 'lr'[s > 0]; taraf = grup('pelvis', 'thigh_l', 'calf_l', 'foot_l', 'thigh_r', 'calf_r', 'foot_r'); ks = grup('pelvis', 'thigh_' + yn, 'calf_' + yn, 'foot_' + yn)
    dar = AD in ('takim', 'altin', 'deri')
    for i, y in enumerate(y_):
        yk = max(y, .135); p = kesit(1, yk, taraf); p = p[p[:, 0] * s > -.001]; ce, r = cevre(p, n); r = YUM(r, 1); of = np.interp(y, [.095, .10, .13, .24, .32, .45, .52, .62, .8, .92, .985], [.006, .020, .022, .022, .018, .014, .017, .017, .016, .010, .002]) * (.8 if dar else 1.) if not SORT else np.interp(y, [.54, .55, .8, .92, .985], [.004, .034, .020, .010, .002]); a = np.arange(n) * 2 * math.pi / n
        kv = 0 if SORT else .005 * np.sin(a * 2 + y * 38 + s) * np.exp(-((y - .53) / .06) ** 2) + .005 * np.sin(a * 3 - y * 70) * np.exp(-((y - .20) / .07) ** 2) + .003 * np.sin(a + y * 45) * np.exp(-((y - .86) / .07) ** 2); r = r + of + kv
        X = ce[0] + np.cos(a) * r; X = np.where(X * s < .001, .001 * s, X) if y > .87 else X; L.append(np.stack([X, 0 * a + y, ce[1] + np.sin(a) * r], 1))
    L = f3(L); halkalar(L, 'pac', agirlik(L.reshape(-1, 3), ks, 6).reshape(len(y_), n, 22), np.interp(np.arange(len(y_)), [0, 3, 5, len(y_) - 2, len(y_) - 1], [.72, .85, 1, .95, .55]))
    ayak = (cw[:, 1] < (.135 if not Kg('bot') else .20)) & (cw[:, 0] * s > 0); uay = lambda q: bol('ayk', (q[..., 2] + .14) / .28, 1 - q[..., 1] / .16)
    parca(ayak, 'ayk', uay, lambda P: np.interp(P[:, 1], [0, .02, .08, .135], [.007, .009, .007, .002 if SORT else .004]), 1)
    ft = grup('foot_' + yn, 'ball_' + yn); p = P0[KUL[ft[KUL]]]; p = p[p[:, 1] < .06]; ce, r = cevre(p[:, [0, 2]], 24); r = YUM(r, 1); a = np.arange(24) * 2 * math.pi / 24; tb = lambda o, y: [(ce[0] + math.cos(t) * (q + o), y, ce[1] + math.sin(t) * (q + o)) for t, q in zip(a, r)]
    L = f3([tb(.004, .040), tb(.014, .036), tb(.015, .008), tb(.010, .001)]); Wt = agirlik(L.reshape(-1, 3), ft, 4).reshape(4, 24, 22); halkalar(L, 'aykt', Wt, [1, 1, .9, .6], kapak=(False, True), ters=False)
    if SORT:   # çorap
        L = []
        for y, o_ in ((.215, -.002), (.214, .005), (.20, .005), (.16, .005), (.12, .006), (.095, .004)): p = kesit(1, max(y, .125), ks); p = p[p[:, 0] * s > 0]; ce, r = cevre(p, 16); a = np.arange(16) * 2 * math.pi / 16; L.append(np.stack([ce[0] + np.cos(a) * (r + o_), 0 * a + y, ce[1] + np.sin(a) * (r + o_)], 1))
        L = f3(L); halkalar(L, 'gom', agirlik(L.reshape(-1, 3), ks, 5).reshape(len(L), 16, 22), [.7, .95, 1, 1, .95, .7])
    if SORT: parca(bacw & (cw[:, 1] > .125) & (cw[:, 1] < .62) & (cw[:, 0] * s > 0), 'ten', lambda q: bol('ten', (q[..., 0] * s - .02) / .22, 1 - q[..., 1] / .65), 0., 1)
# ---------- kollar, eller ----------
KISA = Kg('kisa')
for s in (-1, 1):
    o = 'l' if s < 0 else 'r'; ks = grup('spine_03', 'clavicle_' + o, 'upperarm_' + o, 'lowerarm_' + o, 'hand_' + o); x_ = [.165, .200, .235, .27, .32, .355, .375, .378, .374] if KISA else [.165, .200, .235, .27, .32, .37, .41, .44, .47, .51, .56, .61, .655, .690, .700, .698]; n = 16; L = []; a = np.arange(n) * 2 * math.pi / n
    for i, x in enumerate(x_):
        p = kesit(0, x * s, grup('spine_03', 'clavicle_l', 'clavicle_r', 'upperarm_l', 'upperarm_r', 'lowerarm_l', 'lowerarm_r', 'hand_l', 'hand_r')); p = p[p[:, 0] > 1.33]; ce, r = cevre(p, n); r = YUM(r, 1)
        of = np.interp(x, [.165, .200, .235, .30, .355, .375, .378], [-.030, -.006, .013, .020, .026, .028, .026]) if KISA else np.interp(x, [.165, .200, .25, .35, .44, .6, .66, .69, .70], [-.030, -.006, .015, .015, .016, .015, .014, .012, .010])
        of += UB * np.interp(x, [.20, .26], [.0, .8]); of = .002 if i == len(x_) - 1 else of
        r = r + of + (0 if KISA else .005 * np.sin(a * 2 + x * 60) * np.exp(-((x - .44) / .06) ** 2) + .004 * np.sin(a * 3 - x * 90) * np.exp(-((x - .62) / .05) ** 2)) + .003 * np.sin(a + x * 70) * np.exp(-((x - .27) / .05) ** 2); L.append(np.stack([0 * a + x * s, ce[0] + np.cos(a) * r, ce[1] + np.sin(a) * r], 1))
    L = f3(L); halkalar(L, 'kolu', agirlik(L.reshape(-1, 3), ks, 6).reshape(len(x_), n, 22), [.9, .95] + [1] * (len(x_) - 4) + [.95, .5], ters=s < 0)
    if KISA: parca(kolw & ~yok & (cw[:, 0] * s > .33), 'ten', lambda q: bol('ten', (np.abs(q[..., 0]) - .3) / .45, (q[..., 2] + .02) / .18), 0., 0)
parca(yok, 'ten', lambda q: bol('ten', (np.abs(q[..., 0]) - .3) / .6, .1 + .8 * (q[..., 2] + .02) / .18), 0., 0, lambda P: np.clip(1.02 - .10 * np.clip((np.abs(P[:, 0]) - .78) / .06, 0, 1), 0, 1.02))
# ---------- baş ----------
HBk = tek('Head'); g = gltf('Base Characters/Godot - UE/Superhero_Male_FullBody.gltf'); P, F, U = cevir(g['Sphere.005_Retopology.004']); c_ = P[F].mean(1); sec_ = (c_[:, 1] > 1.470) & (np.abs(c_[:, 0]) < .115); yzl = U[F].max((1, 2)) < .52; Fn = F[sec_ & ~yzl]; F = F[sec_ & yzl]
def wbas(P): t = np.clip((P[:, 1] - 1.50) / .05, 0, 1)[:, None]; h = np.clip((P[:, 1] - 1.56) / .06 + (P[:, 2] < -.03) * .8, 0, 1)[:, None]; return (1 - t) * tek('spine_03') + t * ((1 - h) * tek('neck_01') + h * tek('Head'))
t_ = np.clip((1.565 - P[:, 1]) / .035, 0, 1); r_ = np.hypot(P[:, 0], P[:, 2] - .018) + 1e-6; q_ = 1 - t_ * (1 - np.minimum(1, .050 / r_)); P = np.stack([P[:, 0] * q_, P[:, 1], .018 + (P[:, 2] - .018) * q_], 1); lambda_boyun = lambda P: np.clip(.92 - np.clip((P[:, 1] - 1.55) / .06, 0, 1) * .22 * (P[:, 2] < .02), .6, 1.); k, i = np.unique(F, return_inverse=True); i = i.reshape(-1, 3); PB = P[k].copy(); dar_ = np.clip((1.50 - PB[:, 1]) / .03 + 0, 0, 1); ekle(PB, i, bol('yuz', U[k][:, 0] / .52, U[k][:, 1] / .52), wbas(PB), 1., 89.); k, i = np.unique(Fn, return_inverse=True); i = i.reshape(-1, 3); ekle(P[k], i, bol('ten', .5 + P[k][:, 0] / .3, (P[k][:, 1] - 1.45) / .3), wbas(P[k]), lambda_boyun(P[k]), 89.)
P, F, U = cevir(g['Face.001']); ekle(P, F, bol('goz', U[:, 0], U[:, 1]), HBk, 1., 80.)
P, F, U = cevir(g['Face']); ekle(P, F, bol('sac', U[:, 0] % 1, U[:, 1] % 1), HBk, .55, 80.)
def sac(n, col): (P, F, U), = [cevir(m) for m in gltf(SBAS + n + '.gltf').values()]; ekle(P, F, bol('sac', U[:, 0] % 1, U[:, 1] % 1), HBk, col, 75.)
if Kg('sakal'): sac('Hair_Beard', .82)
# ---------- yakalar ----------
nY = 28; aY = np.arange(nY) * 2 * math.pi / nY; wY = lambda y: (lambda u: (1 - u) * tek('spine_03') + u * tek('neck_01'))(min(1, max(0, (y - 1.50) / .10)))
def halka(rows, kare, col, uv=(0, 1, 0, 1), on=None):   # rows: (y, rx, rz, z0, öne eğim)
    y0, rx0, rz0, z0_, e0 = rows[0]; rows = [(y0 - .022, rx0 + .040, rz0 + .022, z0_ + .006, e0 * 1.6), (y0, rx0 + .012, rz0 + .010, z0_, e0)] + rows[1:]; col = [col[0]] + list(col); L = f3([[(math.sin(q) * rx, y + e * math.cos(q), z0 - math.cos(q) * rz) for q in aY] for y, rx, rz, z0, e in rows])[::-1]; W = np.stack([np.stack([wY(p[1]) for p in l]) for l in L]); halkalar(L, kare, W, col[::-1], ters=False, uv=uv)
yk = Kg('yaka')
if yk == 'dik': halka([(1.500, .085, .082, .020, -.02), (1.520, .078, .078, .020, -.016), (1.560, .068, .074, .018, -.012), (1.575, .067, .073, .016, -.012), (1.572, .062, .068, .016, -.012), (1.535, .060, .066, .018, -.012)], 'yak', [1, 1, 1, 1, .8, .5])
if yk in ('gomlek', 'klapa', 'ceket'):
    halka([(1.505, .076, .076, .022, -.026), (1.535, .068, .072, .020, -.022), (1.562, .064, .070, .018, -.020), (1.566, .062, .067, .018, -.020), (1.540, .058, .064, .020, -.020)], 'gom' if yk != 'gomlek' else 'yak', [.9, 1, 1, .9, .55])
    # devrik yaka: önde açık, uçları göğse iner
    ucu = {'gomlek': .050, 'klapa': .17, 'ceket': .12}[yk]; qs = np.linspace(.20 if yk == 'gomlek' else .34, 2 * math.pi - (.20 if yk == 'gomlek' else .34), 25); kr = 'yak'
    def ykn(k, o, dy):
        r_ = []
        for q in qs:
            on = max(0., math.cos(q)) ** 2.2; rx = .070 + .040 * k + o; rz = .074 + .026 * k + o; y = 1.572 - .020 * math.cos(q) - .034 * k - ucu * on * k + dy; r_.append((math.sin(q) * rx * (1 - .10 * on * (ucu > .1)), y, .018 - math.cos(q) * (rz + (.030 * on * k if ucu > .1 else .012 * on * k))))
        return r_
    for tr, o in ((True, 0.), (False, -.004)): L = f3([ykn(0, o, 0), ykn(.35, o + .004, .003), ykn(1, o, 0)]); W = np.stack([np.stack([wY(min(p[1], 1.55)) for p in l]) for l in L]); halkalar(L, kr, W, [.92, 1, 1] if tr else [.6, .5, .45], acik=True, ters=not tr)
if yk == 'kapus':   # arkada duran kapüşon ve boyunda kalın kenarı
    kl = 1.25 if AD == 'parka' else 1.
    halka([(1.485, .100, .092, .020, -.020), (1.520, .096 * kl ** .5, .090, .024, -.022), (1.556, .082, .086, .024, -.024), (1.566, .075, .080, .022, -.024), (1.545, .066, .072, .020, -.022)], 'yak', [.95, 1, 1, .9, .5])
    L = []
    for t, (rx, rz, y, z) in enumerate(((.060, .030, 1.585, .090), (.098, .046, 1.575, .108), (.118, .062, 1.530, .124), (.110, .062, 1.470, .134), (.070, .044, 1.415, .138), (.010, .010, 1.392, .138))): L.append([(math.sin(q) * rx * kl, y + .012 * math.cos(q * 2) * (t < 3), z + math.cos(q) * rz * kl) for q in np.arange(20) * 2 * math.pi / 20])
    L = f3(L); halkalar(L, 'yak', tek('spine_03', neck_01=.25), [.45, .95, 1, 1, .95, .9], kapak=(True, True), ters=False)
# ---------- teçhizat: yelek katları, çantalar ----------
Q = ara('# ================= yelek', '# tabanca kılıfı'); Q = '\n'.join(l for l in Q.split('\n') if not l.startswith("obek('govde')")); exec(compile(Q, 'yelek', 'exec'))
B = ara('# ================= baş', '# ================= doku'); B = B.replace("exec(compile(KIRMIZI_BAS, 'kirmizi_bas', 'exec'))", ''); exec(compile(ara("MAVI_BAS = r'''", '# ================= baş') + B, 'bas', 'exec'))
# saç (kask yokken görünür), şapka, gözlük
obek('k0')
if Kg('sac') == 'sapka': n = 28; a = np.arange(n) * 2 * math.pi / n; exec(compile(KIRMIZI_BAS[KIRMIZI_BAS.index("obek('k0')"):KIRMIZI_BAS.index('# güneş gözlüğü')].replace("'bez'", "'kap'"), 'sapka', 'exec'))
else: sac(Kg('sac'), 1.)
if Kg('gozluk'): exec(compile(KIRMIZI_BAS[KIRMIZI_BAS.index('# güneş gözlüğü'):], 'gozluk', 'exec'))
# ================= doku =================
D = ara('# ================= doku', "if '-y' in sys.argv"); exec(compile(D, 'doku', 'exec'))
AT = np.vstack([AT, np.full((1024, 1024, 3), 60.)])
im = lambda p: np.asarray(Image.open(os.path.join(UBC, p)).convert('RGB'), float)
tn = im('Base Characters/Textures/T_Superhero_Male_%s.png' % Kg('ten')); h_ = tn.shape[0]; yz = tn[:int(h_ * .52), :int(h_ * .52)]; yz = np.asarray(Image.fromarray(yz.astype('u1')).resize((512, 512), Image.LANCZOS), float)
def ten_duz(a):   # boyalı turuncu ton gerçeğe yakınlaştırılır, gözenek ve hafif leke eklenir
    g_ = a.mean(2, keepdims=True); a = g_ + (a - g_) * .72; h, w = a.shape[:2]; return a * f3((1.06, 1.0, .97)) * (1 + .018 * rg.normal(size=(h, w)) + .010 * alan(w, h, .02, .10))[..., None]
SC = f3(Kg('sacr')); w, h = R['yuz'][2:]; a = ten_duz(yz); yaz('yuz', a); TON = f3(np.median(a[120:250, 60:320].reshape(-1, 3), 0)) if 1 else 0
w, h = R['ten'][2:]; yaz('ten', TON * (1 + .025 * rg.normal(size=(h, w)) + .015 * alan(w, h, .01, .05))[..., None])
gz_ = Image.fromarray(im('Base Characters/Textures/T_Eye_Brown.png').astype('u1')).resize((128, 128), Image.LANCZOS); yaz('goz', np.asarray(gz_, float) * .92)
w, h = R['sac'][2:]; y, x = np.mgrid[0:h, 0:w]; tel = np.asarray(Image.fromarray(im('Hairstyles/Textures/T_Hair_1_BaseColor.png').astype('u1')).resize((w, h), Image.LANCZOS), float).mean(2); tel = tel / tel.mean(); yaz('sac', SC * (.55 + .45 * tel + .10 * alan(w, h, .02, .3, 1.8, .12))[..., None])
def kir(w, h, k=1.): return kivrim(w, h, [(.80, .16, .9), (.30, .15, .5)], .11 * k)[..., None]
def orme(w, h, k=.05): y, x = np.mgrid[0:h, 0:w]; return (1 + k * np.sin(x * 1.57) * (.5 + .5 * np.sin(y * 1.57)) + k * .8 * rg.normal(size=(h, w)))[..., None]
def kot(w, h, c): y, x = np.mgrid[0:h, 0:w]; return f3(c) * (1 + .10 * (((x + y) % 3) == 0) - .05 + .07 * rg.normal(size=(h, w)) + .16 * alan(w, h, .004, .012))[..., None]
def derik(w, h, c): z = alan(w, h, .05, .16); return f3(c) * (1 + .13 * z * (z > 0) - .10 * np.abs(alan(w, h, .02, .07)) + .03 * rg.normal(size=(h, w)))[..., None]
# gövde karesi: sol yarı ön (ortası .25), sağ yarı arka; v: 0 omuz üstü, 1 kalça
w, h = R['ust'][2:]; OR = w * .25; Y = lambda y: h * (1 - (y - .86) / .75); X = lambda x: OR + x * w * .5 / .54
def ucgen(d, y0, y1, gen, c): d.polygon([(X(-gen), Y(y0)), (X(gen), Y(y0)), (X(0), Y(y1))], fill=c)
def pantolon(c, tur):
    w, h = R['pac'][2:]; k_ = kivrim(w, h, [(.50, .07, 1.2), (.93, .07, 1.3), (.10, .07, 1.)], .05 if SORT else .10)[..., None]
    if tur == 'kot':
        a = kot(w, h, c); y, x = np.mgrid[0:h, 0:w] / f3([h, w])[:, None, None]; sol = np.exp(-((y - .33) / .20) ** 2) * (np.exp(-((x - .75) / .11) ** 2)); a = a * (1 + .34 * sol)[..., None]
    else: a = f3(c) * dokuma(w, h, .035)[..., None]
    def ciz(d, w, h):
        dk = tuple(int(q * .62) for q in c); ip = (176, 128, 66) if tur == 'kot' else dk
        for x in (.0, .5): dik(d, [(w * x + 2, 0), (w * x + 2, h)], dk, 2); [dik(d, [(w * x + 6, y), (w * x + 6, y + 3)], ip) for y in range(0, h, 6)] if tur == 'kot' else 0
        if tur == 'serit': [d.rectangle((w * (.0 if s_ < 0 else 1) - (0 if s_ < 0 else 26), 0, w * (.0 if s_ < 0 else 1) + (26 if s_ < 0 else 0), h), fill=(226, 226, 224)) for s_ in (-1, 1)]; [d.rectangle((w * x - 13, 0, w * x + 13, h), fill=(226, 226, 224)) for x in (.5,)]
        if tur == 'utu': dik(d, [(w * .75, h * .04), (w * .75, h)], tuple(int(q * 1.22) for q in c), 2); dik(d, [(w * .75 + 2, h * .04), (w * .75 + 2, h)], dk, 1)
        d.rectangle((0, h - 12, w, h), outline=dk, width=2); d.rectangle((0, 0, w, h * .035), fill=dk)
    resim('pac', a * k_, ciz)
def ustu(a, fn, k=1.): w, h = R['ust'][2:]; resim('ust', a * kir(w, h, k), fn)
def kolu(a, fn=lambda d, w, h: 0, k=1.): w, h = R['kolu'][2:]; resim('kolu', a * kivrim(w, h, [(.5, .1, 1.3), (.90, .08, 1.2), (.1, .1, 1.)], .12 * k)[..., None], fn)
def duz(n, c, t=.05): w, h = R[n][2:]; yaz(n, f3(c) * (1 + t * rg.normal(size=(h, w)))[..., None])
def ayakkabi(c, taban, bag=(230, 230, 228), tur='spor'):
    w, h = R['ayk'][2:]
    def ciz(d, w, h):
        k = tuple(int(q * .6) for q in c)
        if tur == 'spor': d.polygon([(w * .30, h * .98), (w * .52, h * .50), (w * .60, h * .50), (w * .42, h * .98)], fill=bag); d.polygon([(w * .46, h * .98), (w * .62, h * .56), (w * .68, h * .56), (w * .56, h * .98)], fill=bag); d.arc((w * -.2, h * .5, w * .25, h * 1.4), 270, 360, fill=k, width=3)
        for i in range(5): d.line((w * (.24 + i * .055), h * (.60 - i * .085), w * (.34 + i * .055), h * (.66 - i * .085)), fill=bag if tur != 'klasik' else k, width=3)
        d.rectangle((0, 0, w, h * .10), fill=k)
    resim('ayk', (derik(w, h, c) if tur != 'spor' else f3(c) * orme(w, h, .04)), ciz); duz('aykt', taban, .03); w, h = R['aykt'][2:]; resim('aykt', AT[R['aykt'][1]:R['aykt'][1] + h, R['aykt'][0]:R['aykt'][0] + w].copy(), lambda d, w, h: d.line((0, h * .42, w, h * .42), fill=tuple(int(q * .7) for q in taban), width=2))
def fermuar(d, y0, y1, c=(168, 168, 172), kc=(40, 40, 44)): d.rectangle((X(0) - 5, Y(y0), X(0) + 5, Y(y1)), fill=kc); [d.line((X(0) - 3, y, X(0) + 3, y), fill=c) for y in range(int(Y(y0)), int(Y(y1)), 3)]
def dugme(d, ys, x=0., c=(230, 226, 214)): [d.ellipse((X(x) - 3, Y(y) - 3, X(x) + 3, Y(y) + 3), fill=c, outline=(60, 56, 50)) for y in ys]
koyu = lambda c, k=.6: tuple(int(q * k) for q in c); w, h = R['ust'][2:]; kw, kh = R['kolu'][2:]; yw_, yh_ = R['yak'][2:]; duz('gom', (222, 220, 214), .03); duz('kap', (54, 58, 64)); duz('kem', (44, 32, 24))
if AD == 'sokak':
    c = (126, 129, 134)
    def on(d, w, h):
        d.polygon([(X(-.13), Y(1.12)), (X(.13), Y(1.12)), (X(.165), Y(.97)), (X(-.165), Y(.97))], outline=koyu(c), width=3); d.rectangle((0, Y(.925), w, h), fill=koyu(c, .86)); [d.line((q, Y(.925), q, h), fill=koyu(c, .7)) for q in range(0, w, 5)]
        [d.line((X(s * .030), Y(1.50), X(s * .034), Y(1.33)), fill=(232, 232, 230), width=4) for s in (-1, 1)]; f_ = ImageFont.truetype('arialbd.ttf', 40); d.text((X(0), Y(1.245)), 'NEXUS', font=f_, fill=(44, 47, 54), anchor='mm'); [d.line((w * q, 0, w * q, h), fill=koyu(c, .75)) for q in (0, .5)]
    ustu(f3(c) * orme(w, h), on); kolu(f3(c) * orme(kw, kh), lambda d, w, h: [d.rectangle((0, h * .93, w, h), fill=koyu(c, .86)), [d.line((q, h * .93, q, h), fill=koyu(c, .7)) for q in range(0, w, 5)]]); yaz('yak', f3(c) * orme(yw_, yh_)); pantolon((58, 78, 110), 'kot'); ayakkabi((226, 226, 224), (240, 240, 238), (40, 44, 52))
if AD == 'esofman':
    c = (24, 38, 84)
    def on(d, w, h): fermuar(d, 1.53, .93); d.polygon([(0, Y(1.36)), (w * .25, Y(1.27)), (w * .5, Y(1.36)), (w * .5, Y(1.30)), (w * .25, Y(1.21)), (0, Y(1.30))], fill=(226, 226, 226)); d.polygon([(0, Y(1.29)), (w * .25, Y(1.20)), (w * .5, Y(1.29)), (w * .5, Y(1.27)), (w * .25, Y(1.18)), (0, Y(1.27))], fill=(196, 32, 36)); d.rectangle((w * .5, Y(1.36), w, Y(1.30)), fill=(226, 226, 226)); d.rectangle((w * .5, Y(1.29), w, Y(1.27)), fill=(196, 32, 36)); fermuar(d, 1.53, .93); d.rectangle((0, Y(.925), w, h), fill=koyu(c)); d.text((w * .75, Y(1.20)), 'NEXUS', font=ImageFont.truetype('arialbd.ttf', 34), fill=(226, 226, 226), anchor='mm')
    parl = lambda w, h: f3(c) * (1 + .05 * rg.normal(size=(h, w)) + .14 * alan(w, h, .008, .03, .4, 1.4))[..., None]; ustu(parl(w, h), on); kolu(parl(kw, kh), lambda d, w, h: [[d.rectangle((w * q - 11, 0, w * q + 11, h), fill=(226, 226, 226)) for q in (.25, .75)], d.rectangle((0, h * .94, w, h), fill=koyu(c))]); yaz('yak', f3(c) * orme(yw_, yh_)); pantolon(c, 'serit'); ayakkabi((196, 34, 36), (238, 238, 236), (240, 240, 240))
if AD == 'yaz':
    c = (18, 104, 128)
    def cicek(d, w, h, n, r0=15):
        for _ in range(n):   # yapraklar ve çiçekler
            x, y, a0 = rg.uniform(0, w), rg.uniform(0, h), rg.uniform(0, 6.28); g_ = [(28, 132, 84), (58, 158, 96), (12, 80, 74)][rg.integers(3)]
            for k in range(-3, 4): l = 30 - abs(k) * 4; b_ = a0 + k * .32; d.line((x, y, x + math.cos(b_) * l, y + math.sin(b_) * l), fill=g_, width=5)
        for _ in range(n // 2):
            x, y, a0 = rg.uniform(0, w), rg.uniform(0, h), rg.uniform(0, 6.28); r_ = r0 * rg.uniform(.8, 1.1); q_ = [(240, 236, 226), (244, 150, 60), (232, 84, 92)][rg.integers(3)]
            for k in range(5): b_ = a0 + k * 1.2566; d.ellipse((x + math.cos(b_) * r_ * .62 - r_ * .55, y + math.sin(b_) * r_ * .62 - r_ * .55, x + math.cos(b_) * r_ * .62 + r_ * .55, y + math.sin(b_) * r_ * .62 + r_ * .55), fill=q_, outline=koyu(q_, .82))
            d.ellipse((x - 4, y - 4, x + 4, y + 4), fill=(250, 214, 70))
    ustu(f3(c) * dokuma(w, h, .03)[..., None], lambda d, w, h: [cicek(d, w, h, 70), ucgen(d, 1.56, 1.38, .055, tuple(TON.astype(int))), d.line((X(0), Y(1.38), X(0), h), fill=koyu(c, .5), width=2), dugme(d, (1.33, 1.24, 1.15, 1.06, .97))], .8); kolu(f3(c) * dokuma(kw, kh, .03)[..., None], lambda d, w, h: [cicek(d, w, h, 34), d.line((0, h * .92, w, h * .92), fill=koyu(c, .6), width=2)], .5); w2, h2 = R['yak'][2:]; resim('yak', f3(c) * dokuma(w2, h2, .03)[..., None], lambda d, w, h: cicek(d, w, h, 12)); pantolon((188, 170, 134), 'duz'); ayakkabi((206, 200, 186), (150, 104, 62), (240, 238, 230))
if AD == 'deri':
    c = (40, 36, 35)
    def on(d, w, h):
        ucgen(d, 1.60, 1.16, .085, (214, 212, 208)); d.polygon([(X(-.03), Y(1.60)), (X(.03), Y(1.60)), (X(.016), Y(1.51)), (X(-.016), Y(1.51))], fill=tuple(TON.astype(int))); fermuar(d, 1.18, .93); [d.line((X(s * .088), Y(1.60), X(0), Y(1.16)), fill=(170, 170, 174), width=3) for s in (-1, 1)]
        for s in (-1, 1): d.line((X(s * .15), Y(1.12), X(s * .075), Y(1.02)), fill=(172, 172, 176), width=4); d.line((X(s * .19), Y(1.40), X(s * .06), Y(1.36)), fill=(22, 20, 20), width=2)
        d.line((X(.055), Y(1.33), X(.14), Y(1.35)), fill=(172, 172, 176), width=4); d.rectangle((0, Y(.945), w, h), fill=(26, 24, 24)); d.line((w * .5, Y(1.36), w, Y(1.36)), fill=(20, 18, 18), width=3); d.rectangle((X(-.03), Y(.955), X(.03), Y(.915)), fill=(150, 150, 154), outline=(60, 60, 62), width=2)
    ustu(derik(w, h, c), on, 1.4); kolu(derik(kw, kh, c), lambda d, w, h: [d.line((0, h * .92, w, h * .92), fill=(20, 18, 18), width=3), d.line((w * .5, h * .72, w * .5, h), fill=(172, 172, 176), width=4)], 1.4); yaz('yak', derik(yw_, yh_, c)); pantolon((38, 42, 54), 'kot'); ayakkabi((44, 34, 28), (28, 24, 22), (70, 56, 44), 'bot')
if AD == 'oduncu':
    c = (158, 34, 32)
    def kare(w, h, k=44): y, x = np.mgrid[0:h, 0:w]; a = np.empty((h, w, 3)); a[:] = c; m1 = (x % k) < k * .5; m2 = (y % k) < k * .5; a[m1 ^ m2] = (92, 24, 26); a[m1 & m2] = (30, 24, 28); a[(np.abs(x % k - k * .75) < 1.2) | (np.abs(y % k - k * .75) < 1.2)] = (206, 176, 120); return a * dokuma(w, h, .05)[..., None]
    ustu(kare(w, h), lambda d, w, h: [ucgen(d, 1.60, 1.40, .060, (206, 204, 198)), d.rectangle((X(-.022), Y(1.41), X(.022), h), outline=(66, 18, 20), width=2), dugme(d, (1.38, 1.29, 1.20, 1.11, 1.02, .95)), [d.rectangle((X(s * .10) - 26, Y(1.37), X(s * .10) + 26, Y(1.25)), outline=(56, 16, 18), width=2) or d.line((X(s * .10) - 26, Y(1.345), X(s * .10) + 26, Y(1.345)), fill=(56, 16, 18), width=2) for s in (-1, 1)]]); kolu(kare(kw, kh), lambda d, w, h: d.line((0, h * .90, w, h * .90), fill=(56, 16, 18), width=3)); yaz('yak', kare(yw_, yh_)); pantolon((44, 58, 86), 'kot'); ayakkabi((150, 100, 50), (52, 40, 30), (62, 46, 30), 'bot'); w2, h2 = R['kap'][2:]; yaz('kap', f3((46, 66, 44)) * dokuma(w2, h2, .05)[..., None])
if AD in ('takim', 'altin'):
    c = (32, 34, 42) if AD == 'takim' else (196, 152, 58); ky = (24, 26, 32) if AD == 'takim' else (150, 108, 34); gm = (226, 226, 224) if AD == 'takim' else (24, 22, 24); kr = (128, 22, 30) if AD == 'takim' else (214, 178, 84)
    def on(d, w, h):
        ucgen(d, 1.62, 1.13, .098, gm); d.polygon([(X(-.013), Y(1.525)), (X(.013), Y(1.525)), (X(.026), Y(1.22)), (X(0), Y(1.13)), (X(-.026), Y(1.22))], fill=kr); [d.line((X(-.024), Y(q), X(.024), Y(q + .03)), fill=koyu(kr, .72), width=2) for q in np.arange(1.18, 1.50, .035)]; d.polygon([(X(-.020), Y(1.545)), (X(.020), Y(1.545)), (X(.011), Y(1.505)), (X(-.011), Y(1.505))], fill=koyu(kr, .85))
        for s in (-1, 1): d.polygon([(X(s * .100), Y(1.58)), (X(s * .128), Y(1.36)), (X(s * .092), Y(1.345)), (X(s * .100), Y(1.32)), (X(0), Y(1.125))], fill=ky, outline=koyu(c, .5)); d.rectangle((min(X(s * .07), X(s * .16)), Y(1.055), max(X(s * .07), X(s * .16)), Y(1.03)), fill=koyu(c, .82), outline=koyu(c, .55))
        d.line((X(0), Y(1.125), X(.012), h), fill=koyu(c, .45), width=3); dugme(d, (1.10, 1.01), 0., (18, 18, 20) if AD == 'takim' else (240, 214, 130)); d.polygon([(X(.092), Y(1.355)), (X(.142), Y(1.355)), (X(.130), Y(1.385)), (X(.115), Y(1.37)), (X(.102), Y(1.39))], fill=(232, 232, 230)); d.line((w * .75, Y(1.02), w * .75, h), fill=koyu(c, .5), width=3); d.line((w * .75, 0, w * .75, h), fill=koyu(c, .8))
    ip = (lambda w, h: f3(c) * dokuma(w, h, .03)[..., None]) if AD == 'takim' else (lambda w, h: f3(c) * (1 + .16 * alan(w, h, .006, .025, .5, 1.3) + .10 * (alan(w, h, .03, .12) > .9) + .03 * rg.normal(size=(h, w)))[..., None])
    ustu(ip(w, h), on, .7); kolu(ip(kw, kh), lambda d, w, h: [d.rectangle((0, h * .965, w, h), fill=gm), dugme(d, ()), [d.ellipse((w * .5 - 4, h * q - 4, w * .5 + 4, h * q + 4), fill=(18, 18, 20)) for q in (.85, .885, .92)]], .7); yaz('yak', f3(ky) * dokuma(yw_, yh_, .02)[..., None]); duz('gom', gm, .02); pantolon(c, 'utu'); ayakkabi((26, 22, 22), (16, 14, 14), (30, 26, 26), 'klasik')
if AD == 'parka':
    c = (214, 116, 26)
    def sisme(w, h, k): y, x = np.mgrid[0:h, 0:w]; q = (y % k) / k; return f3(c) * (.70 + .36 * np.sin(q * math.pi) ** .6 + .06 * alan(w, h, .03, .09, 1.6, .5) * np.sin(q * math.pi) + .02 * rg.normal(size=(h, w)))[..., None]
    ustu(sisme(w, h, 46), lambda d, w, h: [d.rectangle((X(-.026), 0, X(.026), h), fill=(38, 40, 46)), fermuar(d, 1.6, .80), [d.line((X(s * .16), Y(1.12), X(s * .11), Y(1.00)), fill=(38, 40, 46), width=6) for s in (-1, 1)], d.text((w * .75, Y(1.36)), 'KARAYEL', font=ImageFont.truetype('arialbd.ttf', 26), fill=(38, 40, 46), anchor='mm')], .5); kolu(sisme(kw, kh, 42), lambda d, w, h: d.rectangle((0, h * .94, w, h), fill=(38, 40, 46)), .5); yaz('yak', f3((52, 54, 60)) * orme(yw_, yh_, .08)); pantolon((44, 48, 56), 'duz'); ayakkabi((58, 52, 46), (30, 28, 26), (200, 120, 40), 'bot')
Image.fromarray(np.clip(AT, 0, 255).astype('u1')).save(TEX, quality=88)
for v in OUTV: v[:, 18] *= .5
T2 = True; exec(compile(ara('VV = np.vstack(OUTV)', "open(OUT, 'wb')") + "open(OUT, 'wb')" + S_[S_.index("open(OUT, 'wb')") + 15:], 'yaz', 'exec'))
