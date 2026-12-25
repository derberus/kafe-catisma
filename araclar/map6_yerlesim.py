# "Karayel Adası" haritasının yerleşimi (build_map2.py ... buyuk): 320 x 320 m, hayatta kalma türü. x doğu, z güney; ortası (160, 160).
# Yardımcılar Zehirli Ada'dan (map5_yerlesim.py) alınır. Evler yerel ölçüyle kurulup çevrilerek yerleştirilir: yer(x, z, k).
import re, contextlib
M5 = open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'map5_yerlesim.py'), encoding='utf8').read()
exec(M5.split('# ---------------- zemin: tek örgü')[0].replace('> 163.', '> 1e9'))
W, D = 320, 320; CX, CZ = 160., 160.; ORG = 160.
r5 = np.random.default_rng(65); r6 = np.random.default_rng(76)
def add(t, fl, *a):
    if t == 'kar': return
    if TAMPON is not None: TAMPON.append((t, 10 if ICF[0] and fl == 0 else fl, a)); return
    q = f3(a[0]).reshape(-1, 3)[:, [0, 2]]
    if (q.min() < -3.5 or q.max() > 323.5) and fl not in (5, 6, 7): fl = 5
    ADD1('yaprak_cam5' if t == 'yaprak_cam' else t, fl, *a)
ADD0 = add; TAMPON = None; ICF = [False]   # ICF: evin içi, yalnız yakından çizilir
# ---------------- yazılar ----------------
I3 = Image.new('RGBA', (1024, 1024), (255, 255, 255, 0)); I3U = {}
yaz3('KARAYEL ADASI', 0, 1024); yaz3('NEXUS HAVA KARGO', 2, 1024)
for i, n in enumerate(('MARKET', 'KIŞLA', 'YAKIT', 'BAKKAL', 'LİMAN', 'FABRİKA', 'NEXUS LINE', 'KARADENİZ', 'DENİZHAN', 'POYRAZ LOJİSTİK', 'NEXUS', 'ÇİFTLİK')): yaz3(n, 4 + i, 512)
I3.save(A + '/tex/isaret6.png', optimize=True)
def lab(n, x, y, z, face, w, col=(1, 1, 1), d=.03):
    if n not in I3U: return
    u, k = I3U[n]; _, e, nn = AX[face]; o = f3((x, y, z)) + f3(nn) * d; e = f3(e); h = w / k; quad('isaret6', o - e * w / 2, o + e * w / 2, o + e * w / 2 + (0, h, 0), o - e * w / 2 + (0, h, 0), uv=u, col=col, flag=1)
# mobilya atlası (kaynaklar/ph6 -> esya3.jpg, 1536 x 1024)
MOB = dict(tabure6=('masa6', 'WoodenTable_02'), yatak6=('yatak6', 'vintage_day_bed'), dolap6=('dolap6', 'painted_wooden_cabinet'), tv=('tv', 'Television_01'), koltuk=('koltuk', 'Sofa_01'))
A6 = Image.new('RGB', (1536, 1024)); MOD6 = {}
for i, (n, (q, m)) in enumerate(MOB.items()):
    p = f'{KOK_}/ph6/{m}/textures/{m}'; d = np.asarray(Image.open(p + '_diff_1k.jpg').convert('RGB'), float); ao = np.asarray(Image.open(p + '_arm_1k.jpg').convert('RGB').resize((d.shape[1], d.shape[0])), float)[..., :1] / 255; g_ = {'tabure6': 1.7}.get(n, 1.12)
    X_, Y_ = i % 3 * 512, i // 3 * 512; A6.paste(Image.fromarray((d * (.45 + .55 * ao) * g_).clip(0, 255).astype('u1')).resize((512, 512), Image.LANCZOS), (X_, Y_))
    v = np.load(f'{KOK_}/out6/q_{q}.npz')['v'].astype(float); v[:, 6] = (X_ + np.clip(v[:, 6] % 1.0001, .004, .996) * 512) / 1536; v[:, 7] = (Y_ + np.clip(v[:, 7] % 1.0001, .004, .996) * 512) / 1024
    c = (v[:, :3].min(0) + v[:, :3].max(0)) / 2; v[:, 0] -= c[0]; v[:, 2] -= c[2]; v[:, 1] -= v[:, 1].min(); u, ix = np.unique(v.round(4), axis=0, return_inverse=True); MOD6[n] = (u, ix.ravel())
A6.save(A + '/tex/esya3.jpg', quality=88)
VB0 = vbox
def mob(n, x, y, z, yaw=0., sc=(1, 1, 1), kati=True):
    if n == 'raf6':   # tahta kitaplık: 1,1 x 1,9 m, yedi raf
        a, b = (.55, .15) if yaw % 180 == 0 else (.15, .55); vb = VB0; c = (.62, .47, .36); [vb(TH, *((x + s * a - .02, y, z - b, x + s * a + .02, y + 1.9, z + b) if a > b else (x - a, y, z + s * b - .02, x + a, y + 1.9, z + s * b + .02)), c, skip='b', flag=10) for s in (-1, 1)]; [vb(TH, x - a, y + .06 + i * .36, z - b, x + a, y + .09 + i * .36, z + b, c, skip='', flag=10) for i in range(6)]; e = f3((0, 0, 1)) if yaw % 180 == 0 else f3((1, 0, 0)); e = e * (1 if yaw % 360 in (0, 90) else -1); m = f3((x, 0, z)) - e * .14; t = f3((e[2], 0, -e[0])) * .55; quad(TH, m - t + (0, y, 0), m + t + (0, y, 0), m + t + (0, y + 1.9, 0), m - t + (0, y + 1.9, 0), n=e, col=(.42, .32, .25), flag=10)
        for i in range(5):
            u = -.48
            while u < .40:
                w, h = Y5(.03, .06), Y5(.18, .28); g = ('bordo', 'mavi', 'yesil', 'krem', 'koyu', 'tahta')[int(r5.integers(6))]; q = m + t / .55 * u + e * .05
                if r5.random() < .55: q2 = q + t / .55 * w + e * .16; vb('esya', min(q[0], q2[0]), y + .09 + i * .36, min(q[2], q2[2]), max(q[0], q2[0]), y + .09 + i * .36 + h, max(q[2], q2[2]), (.8, .74, .68), skip='b', uv=[SWU[g]] * 4, flag=10)
                u += w + .004
        solid(x - a, y, z - b, x + a, y + 1.9, z + b); return
    v, I = MOD6[n]; P = v[:, :3] * f3(sc); a = math.radians(yaw); R = np.array([[math.cos(a), 0, math.sin(a)], [0, 1, 0], [-math.sin(a), 0, math.cos(a)]]); P = P @ R.T; add('esya3', 10, P + (x, y, z), v[:, 3:6] / f3(sc) @ R.T, v[:, 6:8], (1, 1, 1), I)
    if kati: a, b = P.min(0), P.max(0); solid(x + a[0], y, z + a[2], x + b[0], y + min(b[1], {'koltuk': .45, 'yatak6': .5}.get(n, 9)), z + b[2])

# ---------------- yollar ve zemin ----------------
def egri(L, n=10):   # Catmull-Rom
    L = [f3(p) for p in L]; L = [2 * L[0] - L[1]] + L + [2 * L[-1] - L[-2]]; R = []
    for a, b, c, d in zip(L, L[1:], L[2:], L[3:]):
        for i in range(n): t = i / n; R.append(.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t ** 3))
    return np.array(R + [L[-2]])
ASF = [egri(L) for L in ([(26, 172), (60, 166), (100, 158), (160, 160), (210, 164), (255, 156), (290, 151)], [(167, 26), (162, 60), (158, 110), (160, 160), (163, 205), (158, 250), (162, 292)],
      [(60, 166), (52, 120), (66, 80), (105, 62), (162, 60)], [(162, 60), (215, 58), (255, 80), (266, 120), (255, 156)], [(255, 156), (270, 200), (252, 245), (205, 262), (158, 250)], [(158, 250), (110, 258), (70, 240), (56, 205), (60, 166)])]
AG = [3.2, 3.2, 2.7, 2.7, 2.7, 2.7]
PAT = [egri(L, 5) for L in ([(105, 62), (112, 88), (108, 112), (100, 158)], [(210, 164), (214, 190), (208, 214), (205, 262)], [(210, 164), (222, 138), (218, 112), (215, 58)], [(56, 205), (84, 210), (112, 206), (163, 205)], [(66, 80), (46, 66), (40, 48)], [(252, 245), (272, 262), (280, 278)], [(110, 258), (104, 276), (88, 284)])]
ALAN = [(160, 172, 9), (285, 150, 24), (246, 62, 20), (160, 282, 20), (78, 226, 12), (112, 118, 10), (200, 214, 9), (228, 118, 9), (276, 266, 9)]
def uzak(p, L):
    L = f3(L); p = f3(p); m = np.full(len(p), 1e9)
    for a, b in zip(L, L[1:]): t = np.clip(((p - a) @ (b - a)) / ((b - a) @ (b - a) + 1e-9), 0, 1); m = np.minimum(m, np.linalg.norm(p - a - t[:, None] * (b - a), axis=1))
    return m
asf = lambda p: np.min([uzak(p, L) - g for L, g in zip(ASF, AG)], 0)   # asfaltın kenarına uzaklık
nb_ = gurultu(512, 20, 170, 81); ns_ = gurultu(512, 6, 40, 82); lk = lambda a, p: a[(p[:, 1] * 3.2).astype(int) % 512, (p[:, 0] * 3.2).astype(int) % 512]
KY = 147.
kare = lambda a, r=KY: r / (np.abs(np.cos(a)) ** 5 + np.abs(np.sin(a)) ** 5) ** .2   # köşeleri yuvarlak kare: Game.kt shore ile aynı
def kiyi(a):
    a = np.asarray(a, float); k = kare(a) + 6.5 + 2.6 * np.sin(4 * a + .7) + 2.2 * np.sin(7 * a + 2.3) + 1.4 * np.sin(11 * a + .4) + .9 * np.sin(19 * a + 1.3) + .5 * np.sin(37 * a + 2.)
    d = np.angle(np.exp(1j * a)); w = np.exp(-(d / .14) ** 2); k = k * (1 - w) + 149.2 * w; return np.maximum(k, kare(a) + 2.2)
aci = lambda p: np.arctan2(p[:, 1] - CZ, p[:, 0] - CX)
def agirlik(p):
    p = f3(p); r = np.hypot(p[:, 0] - CX, p[:, 1] - CZ); t = 1 - sm(-.4, 2.2, asf(p) + .5 * lk(ns_, p))
    for L in PAT: t = np.maximum(t, 1 - sm(.9, 2.6, uzak(p, L) + .4 * lk(ns_, p)))
    for x, z, q in ALAN: t = np.maximum(t, .92 * (1 - sm(q * .55, q * 1.15, np.hypot(p[:, 0] - x, p[:, 1] - z) + 1.8 * lk(nb_, p))))
    t = np.maximum(t, .55 * (lk(nb_, p) > 1.35)); K_ = kiyi(aci(p)); k = sm(K_ - 10.5, K_ - 5., r + 1.5 * lk(nb_, p)); g = .86 + .10 * lk(nb_, p) + .05 * lk(ns_, p); return np.stack([np.clip(t, 0, 1), k, np.clip(g, .55, 1.25)], 1)
zy = lambda p: -2.8 * sm(-1.4, 12, np.hypot(p[:, 0] - CX, p[:, 1] - CZ) - kiyi(aci(p))) - .07 * (1 - sm(-.9, .5, asf(p)))
st = 2.
for ci in range(-16, 176, 16):
    for cj in range(-16, 176, 16):
        G_ = np.arange(17); gx, gz = np.meshgrid((ci + G_) * st, (cj + G_) * st); p = np.stack([gx.ravel(), gz.ravel()], 1); r = np.hypot(p[:, 0] - CX, p[:, 1] - CZ) - kiyi(aci(p)); I = []
        for b in range(16):
            for a in range(16):
                k = b * 17 + a; q = [k, k + 17, k + 18, k + 1]
                if min(r[v] for v in q) < 12: I += [q[0], q[1], q[2], q[0], q[2], q[3]] if (a + b) % 2 else [q[0], q[1], q[3], q[1], q[2], q[3]]
        if I: y = zy(p); e = .5; N_ = np.stack([zy(p - (e, 0)) - zy(p + (e, 0)), np.full(len(p), 2 * e), zy(p - (0, e)) - zy(p + (0, e))], 1); N_ /= np.linalg.norm(N_, axis=1, keepdims=True); ADD1('zemin5', 7, np.stack([p[:, 0], y, p[:, 1]], 1), N_, p / 4., agirlik(p), I)
solid(0, -.15, 0, W, 0., D)
for i, (L, g) in enumerate(zip(ASF, AG)):   # asfalt şerit, kenar çizgisi, orta kesik çizgi
    s = np.r_[0, np.cumsum(np.linalg.norm(np.diff(L, axis=0), axis=1))]; T_ = np.arange(0, s[-1], 2.); C_ = np.stack([np.interp(T_, s, L[:, k]) for k in (0, 1)], 1); d = np.gradient(C_, axis=0); d /= np.linalg.norm(d, axis=1, keepdims=True); nn = np.stack([-d[:, 1], d[:, 0]], 1); y = .03 + i * .004
    ot = np.min([uzak(C_, M) - h for j, (M, h) in enumerate(zip(ASF, AG)) if j != i], 0); sar = lambda j, c0, c1, yy: [(C_[j, 0] + nn[j, 0] * o, yy, C_[j, 1] + nn[j, 1] * o) for o in (c0, c1)]
    for j in range(len(C_) - 1):
        k0, k1 = (.92 + .10 * float(lk(nb_, C_[[q]])[0]) for q in (j, j + 1)); P = sar(j, -g, 0, y) + sar(j, g, g, y)[:1] + sar(j + 1, -g, 0, y) + sar(j + 1, g, g, y)[:1]; U = [(o / 5. + .5, T_[q] / 5.) for q in (j, j + 1) for o in (-g, 0, g)]; c = [(.62 * k0,) * 3, (.86 * k0,) * 3, (.62 * k0,) * 3, (.62 * k1,) * 3, (.86 * k1,) * 3, (.62 * k1,) * 3]; add(AS, 0, P, (0, 1, 0), U, c, [0, 3, 1, 1, 3, 4, 1, 4, 2, 2, 4, 5])
        if min(ot[j], ot[j + 1]) > .4:
            for a, b in ((-g + .22, -g + .32), (g - .32, g - .22)) + (((-.06, .06),) if j % 3 != 2 and i < 2 else ()): p = sar(j, a, b, y + .012) + sar(j + 1, a, b, y + .012); add('esya', 10, p, (0, 1, 0), [SWU['beyaz']] * 4, (.66, .66, .62), [0, 2, 1, 1, 2, 3])
# deniz ve çevredeki adacıklar
OF = [-5., -1.6, -.4, .6, 1.8, 3.6, 6.5, 11., 18., 30., 50., 90., 170., 330., 640., 1180.]; na = 200; P, U, C, I = [], [], [], []
for i, o in enumerate(OF):
    for j in range(na + 1): a = 2 * math.pi * (j % na) / na; w = float(sm(0, 90, o)); q = (float(kiyi(a)) + 4.6) * (1 - w) + 190 * w + o; x, z = CX + q * math.cos(a), CZ + q * math.sin(a); P.append((x, -1.1, z)); U.append((x / 9, z / 9)); C.append((math.exp(-max(0, o) / 13.), max(0., 1 - max(0., o) / 4.), 1.)); I += [i * (na + 1) + j + e for e in (-na - 1, 1, 0, -na - 1, -na, 1)] if i and j < na else []
ADD1('su', 6, P, (0, 1, 0), U, C, I)
exec(M5[M5.index('for ax, az, R_, H_ in'):M5.index('# ---------------- yapılar')].replace('((-300, -160, 120, 62), (420, -260, 170, 90), (520, 330, 130, 48), (-180, 470, 150, 70), (90, -420, 90, 34), (-420, 180, 100, 40))', '((-420, -260, 160, 84), (640, -340, 220, 118), (760, 470, 170, 66), (-300, 700, 190, 92), (130, -520, 120, 46), (-560, 260, 130, 54))'))

# ---------------- yapı yardımcıları (kapısı kendi açılan evler) ----------------
s_ = M5[M5.index('# ---------------- yapılar'):M5.index('# ---------------- KÖY (orta)')]
YB = 0.
a_ = "if t == 'k': dc_(TH, v + .1, v + 1.3, .06, y1, .085, (.66, .52, .42)); [dc_('koyu', v + .1, v + 1.2, yy, yy + .06, .105) for yy in (.45, 1.75)]; "; assert a_ in s_; s_ = s_.replace(a_, "if t == 'k': DOOR.append((((p0 + p1) / 2, m) if al else (m, (p0 + p1) / 2)) + (1 if al else 0, w, y1, KPN[0])); ")
for a_, b_ in (("dc_(PK, q, u, 0, .48, .06, (.86, .84, .80)) if u - q > .05 else None", "dc_(PK, q, u, 0, .48, .06, (.86, .84, .80)) if u - q > .05 and not YB else None"), ("                dc_(PK, u, v, 0, .48, .06, (.86, .84, .80))\n", "                None if YB else dc_(PK, u, v, 0, .48, .06, (.86, .84, .80))\n")): assert a_ in s_, a_; s_ = s_.replace(a_, b_)
DOOR = []; KPN = [0]; LOOT = []; ARAC = []; exec(s_)
for n in ('su_kulesi', 'verici', 'tutam', 'cicek', 'cakil'):
    i = M5.index(f'def {n}('); exec(re.match(r'def .*?\n(?=\S)', M5[i:], re.S).group(0))
SAY = {}; HAC = []   # yerleşen yapıların dikdörtgenleri
@contextlib.contextmanager
def yer(x, z, k):
    """İçerideki her şey (0,0) çevresinde kurulur; k çeyrek dönüşle (x,z) noktasına taşınır."""
    global TAMPON
    ICF[0] = False; n = [len(L) for L in (BOX, SOL, NODES, CATI, DOOR, LOOT, ODA)]; TAMPON = []; c, s = ((1, 0), (0, 1), (-1, 0), (0, -1))[k % 4]; yield
    ICF[0] = False; T_, TAMPON = TAMPON, None; R = f3([(c, 0, -s), (0, 1, 0), (s, 0, c)]); f = lambda a, b: (a * c - b * s + x, a * s + b * c + z)
    for t, fl, a in T_: add(t, fl, f3(a[0]).reshape(-1, 3) @ R.T + (x, 0, z), f3(a[1]) @ R.T, *a[2:])
    def kut_(b): p, q = f(b[0], b[2]), f(b[3], b[5]); return (min(p[0], q[0]), b[1], min(p[1], q[1]), max(p[0], q[0]), b[4], max(p[1], q[1])) + tuple(b[6:])
    for L, m in ((BOX, n[0]), (SOL, n[1])): L[m:] = [kut_(b) for b in L[m:]]
    NODES[n[2]:] = [f(*p) for p in NODES[n[2]:]]
    for i in range(n[3], len(CATI)):
        a0, b0, a1, b1, h, t, al = CATI[i]; q = kut_((a0, 0, b0, a1, 0, b1) if not al else (b0, 0, a0, b1, 0, a1)); al = al ^ (k % 2); CATI[i] = ((q[0], q[2], q[3], q[5]) if not al else (q[2], q[0], q[5], q[3])) + (h, t, al)
    DOOR[n[4]:] = [f(d[0], d[1]) + (d[2] ^ (k % 2),) + d[3:] for d in DOOR[n[4]:]]; LOOT[n[5]:] = [f(l[0], l[2])[:1] + (l[1],) + f(l[0], l[2])[1:] + (l[3],) for l in LOOT[n[5]:]]
    ODA[n[6]:] = [(lambda q: (q[0], q[2], q[3], q[5]))(kut_((o[0], 0, o[1], o[2], 0, o[3]))) for o in ODA[n[6]:]]
@contextlib.contextmanager
def kat(y):
    """İçerideki kutular y kadar yukarıda kurulur (üst kat)."""
    global B, cbox, vbox, solid, NODES, YB, mob
    o = (B, cbox, vbox, solid, NODES, mob, YB); B_, c_, v_, s2_, _, m_, _ = o; YB = y; NODES = []
    B = lambda t, x0, y0, z0, x1, y1, z1, *a, **k: B_(t, x0, y0 + y, z0, x1, y1 + y, z1, *a, **k); vbox = lambda t, x0, y0, z0, x1, y1, z1, *a, **k: v_(t, x0, y0 + y, z0, x1, y1 + y, z1, *a, **k)
    cbox = lambda c, *a, **k: vbox('esya', *a, uv=[SWU[c]] * 4, **k); solid = lambda x0, y0, z0, x1, y1, z1: s2_(x0, y0 + y, z0, x1, y1 + y, z1); mob = lambda n, x, yy, z, *a, **k: m_(n, x, yy + y if solid is s2_ else yy, z, *a, **k); yield
    B, cbox, vbox, solid, NODES, mob, YB = o
IC = (222, 216, 204)
def bolme(al, p, a, b, h, ac=(), c=IC):
    """İç duvar: al ise z boyunca x=p'de; ac: 1,2 m'lik geçitlerin ortaları."""
    q = a
    for m in sorted(ac) + [None]:
        u = b if m is None else m - .6
        if u - q > .02: B(GP, *((p - .06, 0, q, p + .06, h, u) if al else (q, 0, p - .06, u, h, p + .06)), c)
        if m is not None:
            B(GP, *((p - .06, 2.2, u, p + .06, h, u + 1.2) if al else (u, 2.2, p - .06, u + 1.2, h, p + .06)), c); q = u + 1.2
            for d in (0., -.8, .8): NODES.append((p + d, m) if al else (m, p + d))
            for s in (u, u + 1.14): cbox('tahta', *((p - .08, 0, s, p + .08, 2.2, s + .06) if al else (s, 0, p - .08, s + .06, 2.2, p + .08)), skip='b')
def mutfak(x, z, yaw=0):   # tezgâh, ocak, evye: arkası -z yüzünde, 2,2 m
    a = math.radians(yaw); c, s = round(math.cos(a)), round(math.sin(a)); f = lambda u, v: (x + u * c + v * s, z - u * s + v * c)
    def k(fn, t, u0, y0, v0, u1, y1, v1, *q, **w): p, r = f(u0, v0), f(u1, v1); fn(t, min(p[0], r[0]), y0, min(p[1], r[1]), max(p[0], r[0]), y1, max(p[1], r[1]), *q, **w)
    k(vbox, TH, -1.1, .1, 0, .45, .86, .56, (.80, .74, .66)); k(cbox, 'krem', -1.12, .86, 0, 1.12, .91, .6, skip=''); k(cbox, 'beyaz', .47, .02, .02, 1.1, .86, .58, skip='b'); k(cbox, 'siyah', .53, .16, .58, 1.04, .62, .59, skip=''); k(cbox, 'gri', .53, .66, .59, 1.04, .69, .62, skip='')
    for u in (.62, .94):
        for v in (.17, .43): k(cbox, 'siyah', u - .09, .91, v - .09, u + .09, .925, v + .09, skip='b')
    k(cbox, 'acik', -.75, .905, .12, -.25, .917, .48, skip='b'); k(cbox, 'gri', -.52, .91, .05, -.48, 1.12, .09, skip='b'); k(cbox, 'gri', -.52, 1.09, .05, -.48, 1.12, .28, skip='')
    for u in (-.7, -.18): k(cbox, 'gri', u - .06, .62, .56, u + .06, .64, .585, skip='')
    p, r = f(-1.12, 0), f(1.12, .6); solid(p[0], 0, p[1], r[0], .91, r[1])
def hali(x0, z0, x1, z1, c, y=.055): cbox(c, x0, y - .02, z0, x1, y, z1, skip='b', col=(.8, .72, .66)); cbox('krem', x0 + .12, y, z0 + .12, x1 - .12, y + .002, z1 - .12, skip='b', col=(.72, .62, .52)); cbox(c, x0 + .2, y + .002, z0 + .2, x1 - .2, y + .004, z1 - .2, skip='b', col=(.95, .85, .8))
RNK = [(226, 206, 168), (232, 196, 150), (190, 206, 212), (224, 182, 164), (236, 226, 204), (176, 196, 176), (228, 200, 130), (206, 184, 170)]
def govde6(w, d, h, kapi, pen, c, yon='x', g=.5, tex=GP, ust=(), baca=True):
    i = EVN[0]; EVN[0] += 1; KPN[0] = i % 5; x0, z0, x1, z1 = -w / 2, -d / 2, w / 2, d / 2; ODA.append((x0, z0, x1, z1)); et = KPR[i % 6]; T1 = 3.05 if ust else h
    for f in 'nsew': duvar5(f, x0, z0, x1, z1, T1, tex, c, [(p, 1.25, 0, 2.2, 'k') for q, p in kapi if q == f] + [(p, 1.2, 1.0, 2.1, 'p') for q, p in pen if q == f], etek=et)
    B(TH, x0 + .02, -.1, z0 + .02, x1 - .02, .05, z1 - .02, (176, 160, 140)); H = T1
    if ust:
        with kat(3.05): [duvar5(f, x0, z0, x1, z1, 2.7, tex, c, [(p, 1.2, .95, 2.05, 'p') for q, p in ust if q == f], etek=et) for f in 'nsew']
        H = 5.75; [cbox('krem', *q, skip='') for q in ((x0 - .05, 2.96, z0 - .05, x1 + .05, 3.10, z0), (x0 - .05, 2.96, z1, x1 + .05, 3.10, z1 + .05), (x0 - .05, 2.96, z0, x0, 3.10, z1), (x1, 2.96, z0, x1 + .05, 3.10, z1))]
    B(TH, x0 + .1, H - .08, z0 + .1, x1 - .1, H - .001, z1 - .1, (190, 180, 164)); t = cati5(x0, z0, x1, z1, H, yon, g, KTR[i % 6], tex, [v / 200 for v in c], ust=KR)
    if baca: xb, zb = x0 + w * .25, z0 + d * .3; vbox(BR, xb - .32, H + .2, zb - .32, xb + .32, t + .55, zb + .32); cbox('koyu', xb - .38, t + .55, zb - .38, xb + .38, t + .65, zb + .38, skip='')
    vbox(PK, *next((p - .8, 0, z1, p + .8, .05, z1 + 1.1) for q, p in kapi if q == 's'), (.9, .88, .84))
L_ = lambda *p, t=0: LOOT.extend((float(a), float(y), float(b), t) for a, y, b in p)
def ev1(c, ay=1):
    """Tek katlı, iki odalı ev (9,4 x 7,6)."""
    govde6(9.4, 7.6, 2.9, [('s', -2.2), ('n', .2)], [('s', 2.8), ('n', -2.8), ('n', 2.9), ('w', .2), ('e', .4)], c); ICF[0] = True; bolme(True, 1.2, -3.56, 3.56, 2.9, (1.6,))
    mob('koltuk', -4.0, .05, .2, 90); hali(-3.4, -.8, -1.2, 1.2, 'bordo'); mutfak(-1.9, -3.55); mob('dolap6', .78, .05, -.9, -90, (.9, 1, .9)); mob('tv', .78, 1.23, -.9, -90, kati=False); masa(-1.1, 2.9 - .4); mob('tabure6', -.1, .05, 2.4, 0, (1.15, 1.1, 1.15)); mob('tabure6', -2.2 + .1, .05, 1.35, 0, (1.15, 1.1, 1.15), False)
    mob('yatak6', 3.4, .05, -3.0, 0); mob('raf6', 1.65, .05, -1.6, 90, (.8, .95, .8)); mob('dolap6', 4.1, .05, 2.9, -90, (1., 1.3, 1.))
    NODES.extend([(-2.2, .6), (-.6, .6), (.1, -2.2), (2.6, 1.6), (3.0, -1.2)]); L_((-3.2, .05, 2.9), (-.4, .05, -.6), (-2.6, .05, -1.9), (2.4, .05, 2.8), (3.6, .05, -1.6), (3.0, .05, .6))
def ev2(c, ay=1):
    """İki katlı ev (10 x 8): merdiven kuzey duvarında, doğuya çıkar."""
    govde6(10., 8., 0, [('s', -2.4), ('e', 2.2)], [('s', 2.2), ('w', 1.4), ('w', -2.4), ('n', -3.4), ('e', -1.)], c, ust=[('s', -2.6), ('s', 2.4), ('n', -3.), ('w', 1.), ('e', 1.4)])
    ICF[0] = True
    for i in range(16): B(TH, -.8 + i * .28, .05, -3.76, -.8 + (i + 1) * .28, .05 + (i + 1) * .1875, -2.72, (168, 146, 120)); cbox('koyu', -.8 + i * .28 - .02, .05 + (i + 1) * .1875 - .03, -2.72, -.8 + (i + 1) * .28, .05 + (i + 1) * .1875 + .004, -2.68, skip='')
    for q in ((-4.76, -3.76, .4, -2.66), (3.68, -3.76, 4.76, -2.66), (-4.76, -2.66, 4.76, 3.76)): B(TH, q[0], 2.9, q[1], q[2], 3.05, q[3], (182, 164, 140))
    for u in np.arange(.45, 3.7, .4): cbox('tahta', u - .025, 3.05, -2.66, u + .025, 3.98, -2.61, skip='tb')
    cbox('tahta', .4, 3.98, -2.68, 3.68, 4.05, -2.59, skip=''); solid(.4, 3.05, -2.67, 3.68, 4.05, -2.6); cbox('tahta', .36, 3.98, -3.76, .44, 4.05, -2.6, skip=''); [cbox('tahta', .37, 3.05, v - .025, .42, 3.98, v + .025, skip='tb') for v in (-3.5, -3.1, -2.7)]; solid(.36, 3.05, -3.76, .44, 4.05, -2.6)
    bolme(True, .9, -2.66, 3.76, 2.9, (-1.2,)); mob('koltuk', -4.3, .05, -.4, 90); hali(-3.7, -1.4, -1.5, .7, 'mavi'); mob('dolap6', .48, .05, .9, -90, (.9, 1, .9)); mob('tv', .48, 1.23, .9, -90, kati=False); mob('raf6', -4.42, .05, 3.0, 90, (.8, 1, .8)); mutfak(2.4, 3.75, 180); masa(2.6, -.4); mob('tabure6', 3.6, .05, -.4, 0, (1.15, 1.1, 1.15)); mob('tabure6', 1.55, .05, -.3 + .9, 0, (1.15, 1.1, 1.15), False)
    NODES.extend([(-2.4, .9), (-1., -1.2), (-2.2, -2.6), (2.2, -1.6), (3.7, 1.6), (2., 1.6)]); L_((-3.0, .05, 2.6), (-3.4, .05, -2.9), (-.4, .05, 2.8), (3.9, .05, -1.7), (1.7, .05, 2.3))
    with kat(3.05):
        bolme(True, -.6, -2.4, 3.76, 2.7, (-.2,)); mob('yatak6', -4.2, 0, 2.2, 90) if False else None
    mob('yatak6', -4.28, 3.05, 2.0, 90); mob('dolap6', -1.0, 3.05, 2.9, -90, (1., 1.3, 1.)); mob('raf6', -4.4, 3.05, -1.2, 90, (.8, .95, .8)); mob('yatak6', 3.5, 3.05, 3.3, 180); mob('dolap6', 4.42, 3.05, -.6, -90, (.9, 1, .9)); hali(.6, -.6, 3.0, 1.4, 'yesil', 3.07)
    L_((-3.0, 3.05, -.6), (-2.4, 3.05, 2.6), (1.0, 3.05, 2.6), (3.2, 3.05, .2), (-1.6, 3.05, -3.0))
def ev3(c, ay=1):
    """Uzun ev (12,4 x 7): üç oda."""
    govde6(12.4, 7., 2.9, [('s', 0.), ('w', 1.6)], [('s', -4.), ('s', 4.), ('n', -4.2), ('n', 0.), ('n', 4.2), ('e', 0.)], c); ICF[0] = True; bolme(True, -2., -3.26, 3.26, 2.9, (.8,)); bolme(True, 2.2, -3.26, 3.26, 2.9, (.4,))
    mutfak(-4.2, -3.25); masa(-3.6, 2.6); mob('tabure6', -4.7, .05, 2.5, 0, (1.15, 1.1, 1.15)); mob('koltuk', .1, .05, -2.85, 0); hali(-1., -2.2, 1.2, -.4, 'kirmizi'); mob('raf6', 1.86, .05, 2.2, -90, (.8, 1, .8)); mob('yatak6', 5.6, .05, -2.0, -90); mob('dolap6', 4.2, .05, 2.95, 180); mob('tv', 4.2, 1.23, 2.95, 180, kati=False)
    NODES.extend([(-4.2, .9), (-3., -1.6), (0., 1.2), (0., -.4 + .2), (3.6, .4), (3.8, -1.8)]); L_((-5.2, .05, -.8), (-2.7, .05, -.9), (-1.2, .05, 2.6), (1.3, .05, -.6), (3.2, .05, 2.2), (4.2, .05, -.6))
def kulube(c, ay=1):
    """Tahta kulübe (5,4 x 4,8)."""
    govde6(5.4, 4.8, 2.5, [('s', -.6)], [('w', -.2), ('e', .2), ('n', 1.)], (150, 118, 90), tex=TH, g=.55, baca=False); ICF[0] = True; mob('yatak6', 1.35, .05, -1.72, 0); masa(-2.05, -1.3, True); mob('tabure6', -1.3, .05, -1.7, 0, (1.15, 1.1, 1.15)); NODES.extend([(-.6, 1.), (-.2, -.4)]); L_((1.6, .05, 1.3), (-.4, .05, -1.6), (1.4, .05, -.2)); odun(-2.6, -3.6, 5, 3, 1.8)
OLC = {ev1: (9.4, 7.6), ev2: (10., 8.), ev3: (12.4, 7.), kulube: (5.4, 4.8)}
def bos_yer(q, p=1.2): return all(q[0] - p > b[2] or q[2] + p < b[0] or q[1] - p > b[3] or q[3] + p < b[1] for b in HAC)
def koy(fn, x, z, k, c=None):
    w, d = OLC[fn] if k % 2 == 0 else OLC[fn][::-1]; q = (x - w / 2 - .5, z - d / 2 - .5, x + w / 2 + .5, z + d / 2 + .5); P = f3([(a, b) for a in np.linspace(q[0], q[2], 6) for b in np.linspace(q[1], q[3], 6)])
    if not bos_yer(q) or asf(P).min() < 1.6 or (np.hypot(*(P - 160).T) - kiyi(aci(P))).max() > -9: return False
    HAC.append(q)
    with yer(x, z, k): fn(c or RNK[EVN[0] * 3 % 8])
    SAY[fn.__name__] = SAY.get(fn.__name__, 0) + 1; return True
def boyunca(i, t0, t1, tur, ara=15., arka=4.6, taraf=(-1, 1)):
    """Yol boyunca evler: ön yüzleri yola bakar."""
    L = ASF[i]; s = np.r_[0, np.cumsum(np.linalg.norm(np.diff(L, axis=0), axis=1))]; n = 0
    for t in np.arange(t0, t1, ara):
        for sd in taraf:
            u = t + (ara * .4 if sd > 0 else 0); p = f3([np.interp(u, s, L[:, k]) for k in (0, 1)]); e = f3([np.interp(u + 1, s, L[:, k]) for k in (0, 1)]) - p; e /= np.linalg.norm(e); nn = f3((-e[1], e[0])) * sd; fn = tur[n % len(tur)]; yuz = -nn; k = (0 if yuz[1] > 0 else 2) if abs(yuz[1]) > abs(yuz[0]) else (3 if yuz[0] > 0 else 1); d = OLC[fn][1] / 2 + AG[i] + arka
            for ek in (0, 2.5, 5): 
                if koy(fn, *(p + nn * (d + ek)), k): n += 1; break
    return n
def alan(x0, z0, x1, z1): HAC.append((x0, z0, x1, z1))
SD = lambda *a, **k: sandiklar(*a, kar=False, **k)
def dep(x0, z0, x1, z1, h, kapi, c, cat, tex=FW, yon='x', ad=None, g=.36, t=1, n=7):
    alan(x0 - .5, z0 - .5, x1 + .5, z1 + .5); depo5(x0, z0, x1, z1, h, kapi, c, cat, tex, yon, ad, g); k = 0
    for _ in range(200):
        x, z = Y5(x0 + 1., x1 - 1.), Y5(z0 + 1., z1 - 1.)
        if k < n and all(abs(x - l[0]) + abs(z - l[2]) > 3.5 for l in LOOT[-12:]): DEPL.append((x, .04, z, t)); k += 1 if all(math.hypot(x - l[0], z - l[2]) > 3 for l in DEPL[:-1]) else (DEPL.pop() and 0)
DEPL = []   # ambar içi adayları: eşyalar konduktan sonra boş olanları seçilir

# ---------------- KASABA (orta) ----------------
alan(152, 164.6, 169, 180); lathe(PK, 171.5, 172.5, [(0, 2.4), (.55, 2.4), (.62, 2.3), (.62, 2.05), (.2, 2.0)], (.95, .92, .86), n=26); lathe(PK, 171.5, 172.5, [(.2, .3), (1.5, .28), (1.6, .8), (1.72, .8), (1.74, 0)], (.95, .92, .86), n=18); lathe('esya', 171.5, 172.5, [(.46, 2.1), (.47, 0)], n=18, uv=SWU['su']); solid(169.5, 0, 170.5, 173.5, .62, 174.5); alan(168, 169, 175, 176)
for q in ((227, 33, 255, 51), (203, 35, 219, 48), (267, 59, 281, 75), (286, 183, 301, 196), (81, 217, 99, 231), (182, 265, 194.5, 277), (105, 214, 117, 224), (176, 171, 189, 181.5), (128, 171, 141, 181)): alan(*q)
boyunca(0, 98, 132, [ev2, ev1, ev3], 15); boyunca(0, 150, 190, [ev3, ev2, ev1], 15); boyunca(1, 98, 128, [ev1, ev2, ev3], 15); boyunca(1, 158, 184, [ev2, ev1], 15)
# market ve benzinlik
dep(176.5, 171.6, 188.5, 180.6, 3.6, [('n', 182.5, 3.), ('w', 176., 1.8)], (206, 214, 214), (.62, .28, .22), PC, 'x', ('MARKET', 182.5, 2.75, 171.6, 'n', 3.4), .24, 0, 6)
for i in range(3): [vbox(TH, 178.6 + i * 3.2, y, 175.4, 180.6 + i * 3.2, y + .06, 176.1, (.8, .7, .6), skip='') for y in (.1, .7, 1.3)]; [cbox('gri', 178.6 + i * 3.2 + a, 0, 175.4, 178.65 + i * 3.2 + a, 1.6, 176.1, skip='b') for a in (0, 1.95)]; solid(178.6 + i * 3.2, 0, 175.4, 180.6 + i * 3.2, 1.6, 176.1)
def benzinlik(x, z):
    alan(x - 6, z - 5, x + 6, z + 5); cbox('bordo', x - 5, 4.3, z - 3, x + 5, 4.9, z + 3, skip=''); cbox('beyaz', x - 5.02, 4.5, z - 3.02, x + 5.02, 4.7, z + 3.02, skip=''); solid(x - 5, 4.3, z - 3, x + 5, 4.9, z + 3); B(BE, x - 5, -.1, z - 3.4, x + 5, .06, z + 3.4, (150, 148, 142))
    for a in (-3., 3.):
        cbox('acik', x + a - .14, .06, z - .14, x + a + .14, 4.3, z + .14, skip='b'); solid(x + a - .14, 0, z - .14, x + a + .14, 4.3, z + .14); rbox('kirmizi', x + a - .28, .06, z + .5, x + a + .28, 1.5, z + .95); cbox('siyah', x + a - .2, .95, z + .955, x + a + .2, 1.25, z + .965, skip=''); solid(x + a - .28, 0, z + .5, x + a + .28, 1.5, z + .95)
    lab('YAKIT', x, 4.5, z + 3.03, 's', 2.4, d=.04); lab('YAKIT', x, 4.5, z - 3.03, 'n', 2.4, d=.04)
benzinlik(134.4, 176.)
su_kulesi(196.6, 176.4); alan(194, 174, 199, 179)
# ---------------- KÖYLER ----------------
boyunca(2, 26, 122, [ev1, ev3, ev2, kulube], 19); boyunca(4, 44, 118, [ev2, ev1, kulube, ev3], 19); boyunca(1, 8, 32, [kulube, ev1], 14, 5.); boyunca(5, 96, 150, [ev1, kulube, ev2], 21); boyunca(3, 86, 128, [ev3, kulube], 20, taraf=(1,))
# ---------------- ORMAN KULÜBELERİ ----------------
for x, z, k in ((112, 192, 0), (92, 200, 1), (128, 216, 2), (204, 116, 0), (124, 92, 3), (92, 104, 0), (206, 200 - 6, 1), (36, 196, 3), (40, 44, 0), (282, 280, 2), (234, 190, 0), (188, 90, 1)): koy(kulube, x, z, k) or print('kulube sigmadi', x, z)
# ---------------- FABRİKA (kuzeydoğu) ----------------
dep(228, 34, 254, 50, 6., [('s', 236., 5.), ('s', 248., 5.), ('w', 42., 4.4), ('e', 42., 4.4)], (150, 160, 166), (.34, .42, .46), ad=('FABRİKA', 242, 4.7, 50., 's', 5.), n=12); dep(204, 36, 218, 47, 4.6, [('s', 211., 4.4), ('e', 41., 3.6)], (176, 150, 120), (.40, .30, .24), n=7); dep(268, 60, 280, 74, 5., [('w', 67., 4.6), ('s', 274., 4.)], (140, 150, 140), (.32, .38, .34), yon='z', n=7)
SD(230.4, 35.2, 2, 2, 1); SD(246.4, 35.4, 2, 1, 1); SD(240.6, 40.4, 1, 2, 1); forklift(234.4, 44.4); ammo(243., 35.4, 3); tyres(252.6, 47.6, 5); barrel((229.2, 47.), (229.3, 47.9), (252.8, 36.6)); SD(205.4, 37.4, 1, 2, 1); SD(214.4, 43.8, 1, 1, 1, True); SD(278., 62., 1, 2, 1, True); SD(269.6, 71.6, 1, 1, 1)
for x, z in ((262.4, 40.), (262.4, 45.4)): tank(x, z, 2.2, 4.2, 'YAKIT'); alan(x - 2.6, z - 2.6, x + 2.6, z + 2.6)
kont(222.4, 38., (.62, .20, .15), True, ad='KARADENİZ'); alan(222, 37.6, 225.2, 44.4); tir(236.6, 53.8 + .2, (.17, .33, .52)) if False else None
# ---------------- LİMAN (doğu) ----------------
for x, z, H, al in ((276.4, 124.6, [[2, 1], [1, 2]], False), (292.6, 126., [[2]], True), (276.6, 170.4, [[1, 1], [2, 1]], False), (294.4, 166.4, [[2, 2]], True)): istif(x, z, H, al)
for q in ((275, 123.6, 291, 131.6), (292, 125, 296, 133), (275.6, 169.4, 291.6, 177.6), (293.6, 165.6, 300, 173.6)): alan(*q)
acik(282.6, 137.4, (.72, .50, .16), False); kont(282.4, 160.6, (.17, .33, .52), ad='DENİZHAN'); acik(297.4, 137.4, (.22, .42, .32), True); kont(274.4, 142.2 - 2.4, (.46, .47, .48), True, ad='NEXUS LINE'); [alan(*q) for q in ((282, 137, 289.2, 140.4), (282, 160, 289, 163.6), (297, 137, 300.4, 144), (274, 139.4, 277.4, 146.4))]
dep(286.6, 184., 300.4, 195.4, 5., [('n', 293., 5.), ('w', 190., 3.4)], (120, 146, 160), (.30, .36, .42), ad=('LİMAN', 293, 3.9, 184., 'n', 3.4), n=8); SD(288., 193., 2, 1, 1); SD(298.4, 187., 1, 2, 1); ammo(292.6, 193.8, 3); SD(291.4, 145.6, 1, 2, 1); SD(291.6, 158., 2, 1, 1); barrel((288.4, 143.6), (289.2, 143.9), (279.6, 158.2)); forklift(286.4, 166.2 - 1.4); tyres(293.4, 160.8, 5); direk(286., 146.4); direk(290., 163.4)
# ---------------- KIŞLA (güney) ----------------
for q, yo in (((142.4, 270., 147., 277.2), 'z'), ((142.4, 281., 147., 288.2), 'z'), ((174., 270., 178.6, 277.2), 'z'), ((173., 284., 180.2, 288.4), 'x')): cadir(*q, yo); alan(q[0] - .6, q[1] - .6, q[2] + .6, q[3] + .6); DEPL.extend(((q[0] + q[2]) / 2 + a, 0., (q[1] + q[3]) / 2 + b, 2) for a, b in ((0, 1.9 if yo == 'z' else 0), (0 if yo == 'z' else 1.9, -1.9 if yo == 'z' else 0)))
dep(182.6, 266., 193.6, 276.4, 3.8, [('w', 271., 3.), ('s', 188., 2.4)], (128, 134, 112), (.34, .38, .28), PC, 'x', ('KIŞLA', 182.6, 2.9, 271., 'w', 2.4), .24, 2, 8); ammo(191.4, 267.4, 3); SD(190.8, 274., 1, 1, 1); SD(184., 267.4, 1, 1, 1)
for x, z in ((136.4, 262.6 + 2), (184.6, 291.), (136.2, 292.4)): kule(x, z); alan(x - 2, z - 2, x + 2, z + 2)
for x, z, n, al in ((150.6, 264.4, 3.7, False), (166.4, 264.4, 3.7, False), (152., 279.6, 3.1, True), (168.6, 279.4, 3.1, True), (138.4, 274., 3.7, True), (155.4, 293.4, 3.7, False)): torba(x, z, n, 6, al)
SD(150., 285.4, 1, 2, 1, True); SD(170.4, 291.6, 1, 1, 1); ammo(148.6, 272.4, 3); ammo(171.6, 273.6, 2); barrel((150.2, 268.4), (151., 268.9)); heli(194.4, 284.6); alan(184, 279, 200, 290); tube('esya', [(160.4 + 6.4, 0, 268.6), (166.8, 8.6, 268.6)], .06, uv=SWU['acik'], n=7, r2=.035); solid(166.7, 0, 268.5, 166.9, 5, 268.7)
# ---------------- ÇİFTLİK (güneybatı) ----------------
dep(82., 218., 98., 230., 4.4, [('w', 224., 4.4), ('e', 224., 3.6)], (158, 82, 66), (.36, .36, .38), TH, 'x', ('ÇİFTLİK', 82., 3.55, 224., 'w', 3.4), .5, n=8); dep(105.6, 214.6, 116.4, 223.4, 3.8, [('s', 111., 3.6), ('e', 219., 2.4)], (150, 120, 92), (.42, .34, .28), TH, 'x', None, .5, n=5)
saman(84.4, 219.8); saman(86.2, 219.8); saman(85.3, 228.4); saman(95.6, 219.6); SD(95.4, 227.4, 1, 1, 1); tyres(83.4, 228.6, 3)
for x, z, r, h in ((101.6, 220.6, 1.9, 6.4), (101.8, 226.4, 1.9, 6.4)): lathe(SA, x, z, [(0, r), (h, r), (h + 1.1, .2), (h + 1.12, 0)], (.80, .82, .82), n=20); solid(x - r * .86, 0, z - r * .86, x + r * .86, h, z + r * .86); alan(x - r, z - r, x + r, z + r)
def tarla(x0, z0, x1, z1, ot='ot1'):
    alan(x0, z0, x1, z1); cit([(x0 - .6, z0 - 1), (x1 + .6, z0 - 1)]); cit([(x0 - .6, z1 + 1), (x0 + (x1 - x0) * .6, z1 + 1)])
    for z in np.arange(z0 + .5, z1, 2.):
        for s_ in (-1, 1): dq(GP, (x0, 0, z + s_ * .42), (x1, 0, z + s_ * .42), (x1, .13, z), (x0, .13, z), (0, .9, s_ * .4), (.44, .355, .28))
        for x in np.arange(x0 + .3, x1, .8): a = Y6(0, 3.14); k = Y6(.8, 1.1); [kart(ot, (x + Y6(-.1, .1), z), yon5(q), .8, .0, .5, (0, 1, 0), k * 1.1, k * .7, 8) for q in (a, a + 1.57)]
tarla(66., 186., 84., 200.); tarla(118., 232., 140., 244.); tarla(88., 126., 104., 142.); tarla(222., 218., 240., 234.)
for x, z, q in ((76., 214.6, 0), (106., 232., 1), (110.4, 238., 0), (108., 144., 0), (84.4, 206., 1), (246., 222., 0), (216.4, 226., 1)): saman(x, z, q)
# ---------------- HARABE, KAYALIK, DÜŞEN KONTEYNER ----------------
def harabe(x, z, k):
    with yer(x, z, k):
        yikik(-5., -5., 5., -5., [2.8, 2.8, 2.6, 2.2, 1.4, .8, 0, 0, 0, .9, 1.6, 2.4, 2.8, 2.8]); yikik(-5., -4.8, -5., 4.2, [2.8, 2.4, 1.2, 0, 0, 0, 1., 1.8, 2.2, 2.6, 2.6]); yikik(5., -4.8, 5., 5.4, [2.8, 2.8, 2.2, 1.2, .9, 0, 0, 0, 1., 1.1, 1.9, 2.5, 2.8]); yikik(-5., 5.6, 5., 5.6, [0, 0, 1.2, 1.9, 2.6, 2.6, 1.5, 0, 0, 0, 1.1, 2.1, 2.8]); yikik(0., -2., 0., 2.6, [1.1, 1.9, 2.3, 1.7, 1., .9]); [moloz(a, b) for a, b in ((-2.6, -4), (1.8, .2), (4., 1.8), (-2.8, 4.2))]
        L_((-3., 0., 1.), (2.6, 0., -2.6), (2.4, 0., 3.4), t=0)
    alan(x - 6, z - 6, x + 6, z + 6)
harabe(112, 118, 0); harabe(134, 124, 1) if bos_yer((127, 117, 141, 131)) else None; harabe(200, 214, 2); harabe(272, 268, 3)
verici(229.4, 118.); alan(227, 115.6, 232, 120.4); dep(218.6, 122., 225., 128.4, 2.8, [('s', 221.8, 1.8), ('w', 124.6, 1.6)], (188, 186, 178), (.36, .36, .34), PC, 'x', None, .2, 2, 4)
def dolu(x, z, d=.1): return any(b[0] - d < x < b[3] + d and b[2] - d < z < b[5] + d and b[1] < .5 and b[3] - b[0] < 100 for b in SOL)
PATP = lambda p: np.min([uzak(p, L) for L in PAT], 0)
def uygun(x, z, r, yol=1.2): p = f3([(x, z)]); return bos_yer((x - r, z - r, x + r, z + r), .6) and asf(p)[0] > r + yol and PATP(p)[0] > r + 1. and math.hypot(x - CX, z - CZ) < float(kiyi(math.atan2(z - CZ, x - CX))) - 5
def serp(cx, cz, R_, n, fn, r, ara):
    k = 0; K_ = []
    for _ in range(n * 12):
        if k >= n: break
        a, q = Y5(0, 6.283), R_ * math.sqrt(Y5(0, 1)); x, z = cx + q * math.cos(a), cz + q * math.sin(a)
        if uygun(x, z, r) and all((x - u) ** 2 + (z - v) ** 2 > ara * ara for u, v in K_) and not dolu(x, z, r): K_.append((x, z)); fn(x, z); k += 1
# uzaktan görünen ağaç: az sayıda büyük kart (bayrak 12: 55 m'den uzakta, 13: yakında)
def iki_hal(fn, *a, seyrek=3, **k):
    global TAMPON
    TAMPON = []; fn(*a, **k); T_, TAMPON = TAMPON, None; y = 0
    for t, fl, q in T_:
        if t != 'yaprak5': add(t, fl, *q); continue
        add(t, 13, *q); y += 1; c = f3(q[0]).mean(0)
        if y % seyrek == 0 or seyrek == 9 and y <= 4: s = 1.55 if seyrek != 9 else 1.; add(t, 12, c + (f3(q[0]) - c) * s, *q[1:])
CAM = lambda x, z: iki_hal(cam5, x, z, Y5(7., 11.), seyrek=9); AGC = lambda x, z: iki_hal(agac5, x, z, Y5(5.4, 7.4), Y5(1.8, 2.5))
KAY = lambda x, z: kaya(x, z, Y5(1., 2.2), Y5(1.2, 2.5))
for x, z, R_, n in ((112, 204, 26, 34), (118, 98, 20, 20), (206, 100, 20, 18), (232, 190, 16, 16), (40, 194, 12, 9), (42, 50, 16, 13), (190, 232, 14, 10)): serp(x, z, R_, n, CAM, .5, 3.6)
serp(160, 160, 140, 74, AGC, .6, 9.); serp(160, 160, 142, 16, CAM, .5, 12.); serp(222, 112, 18, 9, KAY, 1.6, 5.); serp(160, 160, 140, 34, KAY, 1.6, 12.)
serp(160, 160, 140, 170, lambda x, z: cali(x, z, Y5(.4, .7)), .5, 3.)
for i in range(40):   # kumsaldaki kayalar
    a = i / 40 * 6.283 + Y5(-.06, .06); q = float(kiyi(a)) - Y5(1., 5.); x, z = CX + q * math.cos(a), CZ + q * math.sin(a)
    if abs(z - 160) > 14 or x < 160: kaya(x, z, Y5(.8, 1.9), Y5(.7, 1.8))
# açıkta siper: kasalar, taş duvar, balya, variller
serp(160, 160, 135, 16, lambda x, z: SD(x - .9, z - .6, 1, 1, 1, bool(r5.random() < .5)), 1.4, 16.); serp(160, 160, 135, 10, lambda x, z: wall(x - 2, z, x + 2, z, h=1.05, tex=PK, col=(200, 192, 180)) if r5.random() < .5 else wall(x, z - 2, x, z + 2, h=1.05, tex=PK, col=(200, 192, 180)), 2.4, 18.); serp(160, 160, 135, 8, lambda x, z: barrel((x, z), (x + .7, z + .2)), 1.2, 18.)
# elektrik direkleri: ana yollar boyunca
for i in (0, 1):
    L = ASF[i]; s = np.r_[0, np.cumsum(np.linalg.norm(np.diff(L, axis=0), axis=1))]; T_ = []
    for t in np.arange(12, s[-1] - 6, 24.):
        p = f3([np.interp(t, s, L[:, k]) for k in (0, 1)]); e = f3([np.interp(t + 1, s, L[:, k]) for k in (0, 1)]) - p; nn = f3((-e[1], e[0]))
        for o in (4.6, 5.2, 4.2, 6.): x, z = p - nn * o
        for o in (4.6, 5.4, 4.1, 6.4):
            x, z = p - nn * o
            if not dolu(x, z, .7) and asf(f3([(x, z)]))[0] > .5: T_.append((x, z)); break
    al = i == 0
    for x, z in T_:
        tube(TH, [(x, -.1, z), (x, 7.4, z)], .15, (.60, .52, .44), 8, .10); solid(x - .15, 0, z - .15, x + .15, 5, z + .15); cbox('tahta', *((x - .07, 6.75, z - .95, x + .07, 6.9, z + .95) if al else (x - .95, 6.75, z - .07, x + .95, 6.9, z + .07)), skip='')
        for q in (-.8, 0, .8): p = (x, z + q) if al else (x + q, z); tube('esya', [(p[0], 6.88, p[1]), (p[0], 7.06, p[1])], .045, uv=SWU['beyaz'], n=5)
    for (a, b), (c, d) in zip(T_, T_[1:]): [wire(*(((a, 7.05, b + q), (c, 7.05, d + q)) if al else ((a + q, 7.05, b), (c + q, 7.05, d))), .55) for q in (-.8, 0, .8)]
# ---------------- araçlar: yol kenarında, binilir (0 sedan, 1 cip, 2 küçük, 3 kamyonet, 4 motosiklet) ----------------
def arac(tur, i, t, o):
    L = ASF[i]; s = np.r_[0, np.cumsum(np.linalg.norm(np.diff(L, axis=0), axis=1))]
    for dt in (0, 3, -3, 6, -6, 9):
        p = f3([np.interp(t + dt, s, L[:, k]) for k in (0, 1)]); e = f3([np.interp(t + dt + 1, s, L[:, k]) for k in (0, 1)]) - p; e /= np.linalg.norm(e); x, z = p + f3((-e[1], e[0])) * o; w = 1.2 if tur < 4 else .7; l = 2.7 if tur < 4 else 1.2; K_ = [p_ for a in (-l, 0, l) for b in (-w, 0, w) for p_ in [(x + e[0] * a - e[1] * b, z + e[1] * a + e[0] * b)]]
        if not any(dolu(a, b, .3) for a, b in K_) and all(math.hypot(x - q[1], z - q[2]) > 6 for q in ARAC): ARAC.append((tur, x, z, math.degrees(math.atan2(e[0], -e[1])) + (180 if o > 0 else 0))); return
    print('arac sigmadi', tur, i, t)
for q in ((0, 0, 20, 1.6), (4, 0, 62, -2.2), (1, 0, 104, 1.6), (2, 0, 146, -1.7), (4, 0, 170, 2.2), (0, 0, 222, -1.6), (3, 0, 252, 1.5), (4, 1, 16, 2.), (0, 1, 52, -1.6), (2, 1, 112, 1.7), (4, 1, 150, 2.1), (1, 1, 192, -1.6), (1, 1, 244, 1.6), (4, 1, 258, -2.), (2, 2, 40, 1.2), (4, 2, 88, -1.6), (1, 2, 120, 1.2), (3, 3, 30, 1.2), (4, 3, 74, -1.6), (0, 3, 106, 1.2), (2, 4, 48, 1.2), (4, 4, 92, -1.6), (0, 4, 128, 1.2), (3, 5, 44, 1.2), (4, 5, 96, 1.6), (2, 5, 130, -1.2)): arac(*q)
# ---------------- ot, çiçek, çakıl ----------------
IZ = np.zeros((640, 640), bool)   # yarım metrelik doluluk
for b in SOL:
    if b[1] < .5 and b[3] - b[0] < 100: IZ[int(max(0, b[2] - .05) * 2):int(b[5] * 2 + 1), int(max(0, b[0] - .05) * 2):int(b[3] * 2 + 1)] = True
for a, b, c, d in ODA: IZ[int(b * 2):int(d * 2 + 1), int(a * 2):int(c * 2 + 1)] = True
X_ = r6.uniform(4, 316, (74000, 2)); X_ = X_[~IZ[(X_[:, 1] * 2).astype(int), (X_[:, 0] * 2).astype(int)]]; X_ = X_[np.hypot(*(X_ - 160).T) < kiyi(aci(X_)) - 3]; G_ = agirlik(X_); y_ = lk(ns_, X_); b_ = lk(nb_, X_); nt = 0
for (x, z), (t, k, _g), y, b in zip(X_, G_, y_, b_):
    if (t > .55 or k > .5) and r6.random() < .10: cakil(x, z)
    if t > .42 or k > .3 or y < .05: continue
    tutam(x, z, Y6(.13, .29) * (1.15 if y > .9 else 1), Y6(.85, 1.1), float(np.clip(b * .5, 0, 1))); nt += 1
    if y > 1.3 and r6.random() < .3: cicek(x + Y6(-.4, .4), z + Y6(-.4, .4))
print('ot', nt)
for z in (154., 166.):   # iskeleler
    vbox(TH, 306.5, .05, z - 1.2, 326, .2, z + 1.2, (.9, .8, .68), skip=''); [cbox('tahta', 309 + i * 3. - .12, -2.6, z + s - .12, 309 + i * 3. + .12, .75, z + s + .12, skip='b') for i in range(5) for s in (-1.1, 1.1)]
SOL[:] = [b for b in SOL if b[3] > b[0] and b[5] > b[2]]
def bosluk(l, r=.35): return not any(b[0] - r < l[0] < b[3] + r and b[2] - r < l[2] < b[5] + r and b[1] < l[1] + .5 and b[4] > l[1] + .12 for b in SOL + [q[:6] for q in BOX])
n0 = len(LOOT); LOOT += DEPL; kot = [l for l in LOOT if not bosluk(l, .12)]; LOOT[:] = [l for l in LOOT if bosluk(l, .12)]; print('yapi', SAY, 'kapi', len(DOOR), 'ganimet yeri', len(LOOT), 'dolu yere dusen', len(kot), 'arac', len(ARAC))
LIGHTS = [(0., -50., 0.)] * 8; INDOOR = [-9., -9., -8., -8., 0.]
ATT = [(158., 172.), (156., 176.), (164., 176.), (160., 178.), (155., 170.)]; DEF = [(160., 110.), (157., 112.), (163., 112.), (160., 205.), (164., 208.)]; SITES = [(152., 166., 168., 178.), (150., 200., 158., 208.)]
TEX[:] = [t for t in TEX if t[0] not in ('kar', 'karyol')]

# ---------------- üstten harita resmi (assets/harita/karayel_ust.jpg): sol üst haritada ve büyük haritada ----------------
from PIL import ImageFilter
n_ = 1280; s_ = n_ / 320; g_ = (np.arange(n_) + .5) / s_; X_, Z_ = np.meshgrid(g_, g_); p = np.stack([X_.ravel(), Z_.ravel()], 1); w = agirlik(p); R_ = (np.hypot(p[:, 0] - CX, p[:, 1] - CZ) - kiyi(aci(p))); f_ = gurultu(n_, 3, 40, 9).ravel()[:, None]
c = f3((.375, .42, .235)) * (w[:, 2:] + .05 * f_); c = c * (1 - w[:, :1]) + f3((.56, .49, .37)) * (1 + .04 * f_) * w[:, :1]; c = c * (1 - w[:, 1:2]) + f3((.80, .73, .56)) * w[:, 1:2]; d_ = np.clip(R_ / 26, 0, 1)[:, None]; su = f3((.33, .60, .62)) * (1 - d_) + f3((.10, .29, .40)) * d_; k = sm(1.2, 2.6, R_)[:, None]; c = c * (1 - k) + su * k; k = (np.abs(R_ - 2.6) < .5)[:, None] * .5; c = c * (1 - k) + k * .95
a_ = asf(p)[:, None]; k = 1 - sm(-.25, .1, a_); c = c * (1 - k) + f3((.36, .36, .37)) * k; k = ((a_ > -.35) & (a_ < -.05)) * .35; c = c * (1 - k) + k * .9
im = Image.fromarray((np.clip(c, 0, 1).reshape(n_, n_, 3) * 255).astype('u1')); gol = Image.new('L', im.size); gd = ImageDraw.Draw(gol); ds = ImageDraw.Draw(im); q_ = lambda *b: tuple(v * s_ for v in b)
AGC_ = [((b[0] + b[3]) / 2, (b[2] + b[5]) / 2, b[4]) for b in SOL if .30 < b[3] - b[0] < .36 and 3.2 < b[4] < 7]; CTR = [(min(a, c_), min(b, d), max(a, c_), max(b, d)) for a, b, c_, d in [((q[0], q[1], q[2], q[3]) if not q[6] else (q[1], q[0], q[3], q[2])) for q in CATI]]
for q in CTR: gd.rectangle(q_(q[0] - 1.6, q[1] - 1.4, q[2] + .2, q[3] + .2), fill=120)
for x, z, h in AGC_: gd.ellipse(q_(x - 2.6, z - 2.4, x + 1.4, z + 1.6), fill=110)
im.paste(Image.new('RGB', im.size, (18, 24, 20)), (0, 0), gol.filter(ImageFilter.GaussianBlur(2.2))); ds = ImageDraw.Draw(im)
for b in SOL:
    if b[1] < .5 and .8 < b[4] < 6 and b[3] - b[0] < 40 and (b[3] - b[0]) * (b[5] - b[2]) > .8 and not any(o[0] - .5 < b[0] and b[3] < o[2] + .5 and o[1] - .5 < b[2] and b[5] < o[3] + .5 for o in ODA): ds.rectangle(q_(b[0], b[2], b[3], b[5]), fill=(118, 116, 108), outline=(70, 70, 66))
for q, o in zip(CTR, CATI):
    al = o[6]; m = (q[0] + q[2]) / 2 if al else (q[1] + q[3]) / 2; k = Y6(.88, 1.1); c1, c2 = tuple(int(v * k) for v in (176, 98, 72)), tuple(int(v * k) for v in (138, 74, 56))
    if q[2] - q[0] > 12.6 or q[3] - q[1] > 12.6: c1, c2 = (150, 156, 160), (118, 124, 130)
    ds.rectangle(q_(q[0] - .4, q[1] - .4, *((m, q[3] + .4) if al else (q[2] + .4, m))), fill=c2); ds.rectangle(q_(*((m, q[1] - .4) if al else (q[0] - .4, m)), q[2] + .4, q[3] + .4), fill=c1)
for x, z, h in AGC_: r = 1.9 if h < 4.6 else 1.6; k = Y6(.8, 1.15); ds.ellipse(q_(x - r, z - r, x + r, z + r), fill=(int(52 * k), int(78 * k), int(40 * k))); ds.ellipse(q_(x - r * .4, z - r * .7, x + r * .7, z + r * .3), fill=(int(72 * k), int(100 * k), int(52 * k)))
im.filter(ImageFilter.GaussianBlur(.6)).save(A + '/harita/karayel_ust.jpg', quality=88)
