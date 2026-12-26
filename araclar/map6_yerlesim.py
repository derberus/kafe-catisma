# "Karayel Adası" haritasının yerleşimi (build_map2.py ... buyuk): 1280 x 1280 m, hayatta kalma türü. x doğu, z güney; ortası (640, 640).
# Bölgeler: kuzeybatı kar ve buz, güneydoğu çöl, güneybatı yeşil ova ve orman, kuzeydoğu şehir ve konteyner limanı, ortada kasaba.
# Yardımcılar Zehirli Ada'dan (map5_yerlesim.py) alınır. Evler yerel ölçüyle kurulup çevrilerek yerleştirilir: yer(x, z, k).
import re, contextlib
M5 = open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'map5_yerlesim.py'), encoding='utf8').read()
exec(M5.split('# ---------------- zemin: tek örgü')[0].replace('> 163.', '> 1e9'))
W, D = 1280, 1280; CX, CZ = 640., 640.; STIL = ['']   # STIL: kurulan yapının bölgesi (kar, col ya da boş)
r5 = np.random.default_rng(65); r6 = np.random.default_rng(76)
def add(t, fl, *a):
    if t == 'kar' and STIL[0] != 'kar': return
    if TAMPON is not None: TAMPON.append((t, 10 if ICF[0] and fl == 0 else fl, a)); return
    if fl == -1: fl = 0   # evin içinde de olsa uzaktan görünen parça
    q = f3(a[0]).reshape(-1, 3)[:, [0, 2]]
    if (q.min() < -3.5 or q.max() > 1283.5) and fl not in (5, 6, 7): fl = 5
    ADD1('yaprak_cam5' if t == 'yaprak_cam' else t, fl, *a)
def B(tex, x0, y0, z0, x1, y1, z1, col=(170, 170, 170), s=1):
    """Kutu: çarpışması BOX'ta, görüntüsü harita parçalarında (bölge bölge çizilir); doku dünya ölçüsüne oturur."""
    x0, x1 = min(x0, x1), max(x0, x1); z0, z1 = min(z0, z1), max(z0, z1)
    if s: BOX.append((x0, y0, z0, x1, y1, z1, (int(col[0]) << 16) | (int(col[1]) << 8) | int(col[2]), 20 + T[tex], 2))
    q = TS[tex]; c = [v / 200 for v in col]; P, N_, U = [], [], []
    for n, a, b in (((0, 0, 1), (x0, z1), (x1, z1)), ((0, 0, -1), (x1, z0), (x0, z0)), ((1, 0, 0), (x1, z1), (x1, z0)), ((-1, 0, 0), (x0, z0), (x0, z1))):
        k = 2 if n[0] else 0; i = 1 if n[0] else 0; P += [(a[0], y0, a[1]), (b[0], y0, b[1]), (b[0], y1, b[1]), (a[0], y1, a[1])]; N_ += [n] * 4; U += [(a[i] / q, -y0 / q), (b[i] / q, -y0 / q), (b[i] / q, -y1 / q), (a[i] / q, -y1 / q)]
    for y, n in ((y1, 1), (y0, -1)):
        if n < 0 and y0 <= .06: continue
        p = [(x0, y, z1), (x1, y, z1), (x1, y, z0), (x0, y, z0)][::n]; P += p; N_ += [(0, n, 0)] * 4; U += [(v[0] / q, v[2] / q) for v in p]
    add(tex, -1, P, N_, U, c, (np.arange(len(P) // 4)[:, None] * 4 + [0, 1, 2, 0, 2, 3]))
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
YOL = dict(   # ad: (yarım genişlik, noktalar)
    bati_dogu=(3.2, [(60, 652), (200, 662), (340, 650), (480, 632), (640, 640), (800, 650), (940, 636), (1090, 650), (1224, 640)]), kuzey_guney=(3.2, [(652, 58), (636, 180), (628, 320), (640, 480), (640, 640), (650, 790), (638, 930), (650, 1080), (640, 1224)]),
    kar_yolu=(2.7, [(340, 650), (300, 560), (226, 470), (196, 350), (240, 270), (330, 238), (430, 240), (540, 262), (628, 320)]), kar_koyu=(2.3, [(196, 350), (120, 290), (126, 180), (220, 112), (320, 140), (330, 238)]),
    sehir=(3.2, [(628, 320), (720, 290), (830, 260), (930, 260), (1030, 260), (1110, 270), (1168, 330)]), cad1=(2.7, [(830, 100), (830, 180), (830, 260), (830, 330), (830, 400)]), cad2=(2.7, [(930, 100), (930, 180), (930, 260), (930, 330), (930, 400), (960, 520), (940, 636)]), cad3=(2.7, [(1030, 100), (1030, 180), (1030, 260), (1030, 330), (1030, 400)]),
    sok1=(2.7, [(830, 100), (880, 100), (930, 100), (980, 100), (1030, 100)]), sok2=(2.7, [(830, 400), (880, 400), (930, 400), (980, 400), (1030, 400)]), sahil=(2.7, [(1168, 330), (1172, 430), (1140, 540), (1090, 650)]),
    col_yolu=(2.7, [(1090, 650), (1108, 750), (1060, 860), (960, 900), (850, 890), (740, 850), (650, 790)]), col_koyu=(2.3, [(960, 900), (1010, 970), (970, 1050), (880, 1060), (820, 980), (850, 890)]), pist=(9., [(950, 1144), (1020, 1144), (1090, 1144), (1160, 1144)]), us_yolu=(2.7, [(1060, 860), (1130, 950), (1140, 1050), (1120, 1136)]),
    ova=(2.7, [(638, 930), (540, 962), (430, 990), (310, 1000), (206, 940), (168, 830), (206, 730), (200, 662)]), orman_koyu=(2.3, [(430, 990), (452, 1080), (390, 1160), (280, 1156), (232, 1086), (310, 1000)]), kasaba1=(2.3, [(640, 480), (560, 500), (512, 560), (480, 632)]), kasaba2=(2.3, [(480, 632), (520, 716), (584, 772), (650, 790)]),
    kasaba3=(2.3, [(650, 790), (736, 768), (790, 712), (800, 650)]), kasaba4=(2.3, [(640, 480), (730, 500), (788, 562), (800, 650)]), fabrika=(2.7, [(650, 1080), (590, 1094), (530, 1090), (452, 1080)]))
YI = {n: i for i, n in enumerate(YOL)}; ASF = [egri(L) for _, L in YOL.values()]; AG = [g for g, _ in YOL.values()]; KALDIRIM = {YI[n] for n in ('sehir', 'cad1', 'cad2', 'cad3', 'sok1', 'sok2')}
PAT = [egri(L, 5) for L in ([(226, 470), (190, 480), (150, 500)], [(430, 240), (440, 300), (462, 336)], [(300, 560), (380, 540), (440, 560), (480, 632)], [(330, 238), (380, 180), (386, 120)], [(540, 262), (520, 200), (540, 150)], [(636, 180), (700, 176), (744, 196)], [(168, 830), (120, 860), (100, 900)], [(310, 1000), (330, 930), (400, 880), (436, 850)], [(520, 716), (440, 740), (400, 800)], [(1108, 750), (1150, 790), (1180, 830)], [(880, 1060), (820, 1090), (780, 1110)], [(740, 850), (720, 920), (730, 980), (820, 980)], [(1010, 970), (1070, 1000), (1140, 1050)], [(960, 520), (1040, 540), (1140, 540)], [(452, 1080), (400, 1060), (310, 1000)], [(512, 560), (570, 600), (640, 640)], [(730, 500), (780, 420), (830, 400)])]
ALAN = [(640, 652, 9), (1200, 330, 44), (540, 1130, 24), (150, 505, 22), (386, 118, 12), (540, 140, 14), (90, 900, 18), (520, 700, 9), (930, 330, 14), (880, 180, 14), (980, 180, 12), (880, 330, 12), (980, 330, 12), (780, 700, 9), (584, 560, 9)]
# şelaleler: (x, z, çeyrek dönüş, yükseklik, donmuş mu); göller (x, z, yarıçap, tohum); dereler. Su bilek boyudur, içinden yürünür
SEL = [(436, 822, 0, 11., False), (752, 168, 1, 9., False), (470, 322, 0, 10., True)]
def on_(s, d): return (s[0], s[1] + d) if s[2] == 0 else (s[0] - d, s[1])   # şelalenin önündeki nokta
GOL = [(*on_(SEL[0], 15.), 14., 1.), (*on_(SEL[1], 13.), 12., 2.), (344, 890, 36., 3.)]; BUZ = [(470, 396, 66., 4.)]
DERE = [(2.3, egri([(434, 846), (418, 862), (396, 870), (378, 886), (362, 888)], 6)), (2., egri([(738, 176), (730, 196), (726, 214)], 5))]
gol_r = lambda g, a: g[2] * (1 + .12 * np.sin(3 * a + g[3]) + .06 * np.sin(5 * a + 2 * g[3]) + .03 * np.sin(9 * a + g[3]))
def uzak(p, L):
    L = f3(L); p = f3(p); m = np.full(len(p), 1e9)
    for a, b in zip(L, L[1:]): t = np.clip(((p - a) @ (b - a)) / ((b - a) @ (b - a) + 1e-9), 0, 1); m = np.minimum(m, np.linalg.norm(p - a - t[:, None] * (b - a), axis=1))
    return m
def izgara_(LL, GG, s=.5, R=30.):
    """Yollara uzaklık ızgarası (yarım metre): her parça yalnız yakınını günceller."""
    n = int(W / s) + 1; Z = np.full((n, n), R)
    for L, g in zip(LL, GG):
        for a, b in zip(L, L[1:]):
            i0, i1 = (int(np.clip(v / s, 0, n - 1)) for v in (min(a[0], b[0]) - R - g, max(a[0], b[0]) + R + g)); j0, j1 = (int(np.clip(v / s, 0, n - 1)) for v in (min(a[1], b[1]) - R - g, max(a[1], b[1]) + R + g))
            x, z = np.meshgrid(np.arange(i0, i1 + 1) * s, np.arange(j0, j1 + 1) * s); e = b - a; t = np.clip(((x - a[0]) * e[0] + (z - a[1]) * e[1]) / (e @ e + 1e-9), 0, 1); Z[j0:j1 + 1, i0:i1 + 1] = np.minimum(Z[j0:j1 + 1, i0:i1 + 1], np.hypot(x - a[0] - t * e[0], z - a[1] - t * e[1]) - g)
    return Z
def oku_(Z, p, s=.5): p = f3(p); n = len(Z); u = np.clip(p[:, 0] / s, 0, n - 1.001); v = np.clip(p[:, 1] / s, 0, n - 1.001); i, j = u.astype(int), v.astype(int); u = u - i; v = v - j; return (Z[j, i] * (1 - u) + Z[j, i + 1] * u) * (1 - v) + (Z[j + 1, i] * (1 - u) + Z[j + 1, i + 1] * u) * v
ZA, ZP = izgara_(ASF, AG), izgara_(PAT, [0] * len(PAT))
asf = lambda p: oku_(ZA, p)   # asfaltın kenarına uzaklık
nb_ = gurultu(512, 20, 170, 81); ns_ = gurultu(512, 6, 40, 82); lk = lambda a, p: a[(p[:, 1] * 3.2).astype(int) % 512, (p[:, 0] * 3.2).astype(int) % 512]
def golu(p, L=GOL, dere=True):
    """Su kenarına uzaklık (içeride eksi, 30 metreden ötede 30)."""
    p = f3(p); m = np.full(len(p), 30.)
    for g in L:
        i = np.nonzero((np.abs(p[:, 0] - g[0]) < g[2] * 1.25 + 30) & (np.abs(p[:, 1] - g[1]) < g[2] * 1.25 + 30))[0]
        if len(i): d = p[i] - g[:2]; m[i] = np.minimum(m[i], np.hypot(*d.T) - gol_r(g, np.arctan2(d[:, 1], d[:, 0])))
    for w, Y in DERE if dere else ():
        i = np.nonzero((p[:, 0] > Y[:, 0].min() - 32) & (p[:, 0] < Y[:, 0].max() + 32) & (p[:, 1] > Y[:, 1].min() - 32) & (p[:, 1] < Y[:, 1].max() + 32))[0]
        if len(i): m[i] = np.minimum(m[i], uzak(p[i], Y) - w)
    return m
def iklim(p):
    """Kar (0..1, buz üstünde 2'ye kadar) ve çöl ağırlığı."""
    p = f3(p); x, z = p.T; u = x + 46 * dalga_(0, p); w = z + 46 * dalga_(1, p); n = 40 * dalga_(2, p) + 30 * dalga_(3, p); acik = lambda i, s: sm(.55, 1.5, s * dalga_(i, p) + .45 * dalga_(3, p)); b = golu(p, BUZ, False)
    kar = sm(-105, 85, np.minimum(588 - u, 562 - w) + n) * (1 - .60 * acik(4, 1)); col = sm(-105, 85, np.minimum(u - 700, w - 728) + n) * (1 - .55 * acik(4, -1)); kar = np.maximum(kar, 1 - sm(6, 27, b))
    return np.stack([kar * (1 + (1 - sm(-3., 1.5, b + .8 * lk(ns_, p)))), col], 1)
def _dal():   # yönü ve boyu rastgele dalgaların toplamı: hiçbir yerde düz çizgi bırakmaz
    r = np.random.default_rng(66); L = [(150, 420), (150, 420), (60, 170), (24, 58), (70, 190)]; o = []
    for a, b in L: k = 2 * np.pi / r.uniform(a, b, 9); t = r.uniform(0, 6.283, 9); o.append((k * np.cos(t), k * np.sin(t), r.uniform(0, 6.283, 9)))
    return o
DAL = _dal(); dalga_ = lambda i, p: sum(np.sin(p[:, 0] * a + p[:, 1] * b + c) for a, b, c in zip(*DAL[i])) / 2.6
KY = 620.
kare = lambda a, r=KY: r / (np.abs(np.cos(a)) ** 5 + np.abs(np.sin(a)) ** 5) ** .2   # köşeleri yuvarlak kare: Game.kt shore ile aynı
def kiyi(a):
    a = np.asarray(a, float); k = kare(a) + 9.5 + 4. * np.sin(4 * a + .7) + 3.4 * np.sin(7 * a + 2.3) + 2.4 * np.sin(11 * a + .4) + 1.6 * np.sin(19 * a + 1.3) + .9 * np.sin(37 * a + 2.)
    d = np.angle(np.exp(1j * (a + .47))); w = np.exp(-(d / .09) ** 2); k = k * (1 - w) + (kare(a) + 2.2) * w;   # liman kıyısı düz
    return np.maximum(k, kare(a) + 2.2)
aci = lambda p: np.arctan2(p[:, 1] - CZ, p[:, 0] - CX)
def agirlik(p):
    p = f3(p); r = np.hypot(p[:, 0] - CX, p[:, 1] - CZ); t = 1 - sm(-.4, 2.2, asf(p) + .5 * lk(ns_, p))
    t = np.maximum(t, 1 - sm(.9, 2.6, oku_(ZP, p) + .4 * lk(ns_, p)))
    for x, z, q in ALAN: t = np.maximum(t, .92 * (1 - sm(q * .55, q * 1.15, np.hypot(p[:, 0] - x, p[:, 1] - z) + 1.8 * lk(nb_, p))))
    t = np.maximum(t, .55 * (lk(nb_, p) > 1.35)); t = np.maximum(t, .8 * (1 - sm(.4, 2.4, golu(p) + .5 * lk(ns_, p)))); K_ = kiyi(aci(p)); k = sm(K_ - 10.5, K_ - 5., r + 1.5 * lk(nb_, p)); g = .86 + .10 * lk(nb_, p) + .05 * lk(ns_, p); return np.stack([np.clip(t, 0, 1), k, np.clip(g, .55, 1.25)], 1)
zy = lambda p: (lambda g: -2.8 * sm(-1.4, 12, np.hypot(p[:, 0] - CX, p[:, 1] - CZ) - kiyi(aci(p))) - .07 * (1 - sm(-.9, .5, asf(p))) + .15 * np.exp(-((g - 1.2) / 1.7) ** 2) - .35 * (1 - sm(-3.5, -.2, g)))(golu(p))
BU = 1000.   # zemin dokusunun koordinatı dünya yerinden bulunur; uv burada kar ve çöl ağırlığını taşır (+1000)
st = 2.; KN = 656; ince = kaba = 0
def zemin_(fl, ci, cj, nx, nz, k, e):
    """Bir zemin karosu: köşesi (ci, cj) * 2 m, k kat aralık."""
    gx, gz = np.meshgrid((ci + np.arange(nx + 1) * k) * st, (cj + np.arange(nz + 1) * k) * st); p = np.stack([gx.ravel(), gz.ravel()], 1); r = np.hypot(p[:, 0] - CX, p[:, 1] - CZ) - kiyi(aci(p)); g = nx + 1
    a, b = np.meshgrid(np.arange(nx), np.arange(nz)); a, b = a.ravel(), b.ravel(); q = b * g + a; Q4 = np.stack([q, q + g, q + g + 1, q + 1], 1); m = r[Q4].min(1) < 12; s_ = (a + b) % 2 == 0; I = np.concatenate([Q4[m & s_][:, [0, 1, 2, 0, 2, 3]].ravel(), Q4[m & ~s_][:, [0, 1, 3, 1, 2, 3]].ravel()])
    if not len(I): return
    N_ = np.stack([zy(p - (e, 0)) - zy(p + (e, 0)), np.full(len(p), 2 * e), zy(p - (0, e)) - zy(p + (0, e))], 1); N_ /= np.linalg.norm(N_, axis=1, keepdims=True); ADD1('zemin5', fl, np.stack([p[:, 0], zy(p), p[:, 1]], 1), N_, iklim(p) + BU, agirlik(p), I)
for ci in range(-16, KN, 16):
    for cj in range(-16, KN, 16):   # düz ve tek renk yerde dört metre aralık yeter
        gx, gz = np.meshgrid((ci + np.arange(17)) * st, (cj + np.arange(17)) * st); p = np.stack([gx.ravel(), gz.ravel()], 1); w = np.c_[agirlik(p), iklim(p), zy(p) * 4].reshape(17, 17, 6); o_ = w[::2, ::2]; u = np.zeros_like(w); u[::2, ::2] = o_; u[1::2, ::2] = (o_[1:] + o_[:-1]) / 2; u[:, 1::2] = (u[:, 2::2] + u[:, :-2:2]) / 2; k = 2 if (np.abs(u - w).max((0, 1)) < (.62, .34, .34, .34, .34, .3)).all() and asf(p).min() > 1. else 1; kaba += k == 2; ince += k == 1; zemin_(7, ci, cj, 16 // k, 16 // k, k, .5)
print('zemin ince', ince, 'kaba', kaba)
# uzak zemin (bayrak 25): 128 m'lik kare tek parça, 4 m aralıklı
for ci in range(-16, KN, 64):
    for cj in range(-16, KN, 64): zemin_(25, ci, cj, min(64, KN - ci) // 2, min(64, KN - cj) // 2, 2, 1.)
solid(0, -.15, 0, W, 0., D)
for i, (L, g) in enumerate(zip(ASF, AG)):   # asfalt şerit, kenar çizgisi, orta kesik çizgi
    s = np.r_[0, np.cumsum(np.linalg.norm(np.diff(L, axis=0), axis=1))]; T_ = np.arange(0, s[-1], 2.); C_ = np.stack([np.interp(T_, s, L[:, k]) for k in (0, 1)], 1); d = np.gradient(C_, axis=0); d /= np.linalg.norm(d, axis=1, keepdims=True); nn = np.stack([-d[:, 1], d[:, 0]], 1); y = .03 + i * .004
    ot = np.min([uzak(C_, M) - h for j, (M, h) in enumerate(zip(ASF, AG)) if j != i], 0); sar = lambda j, c0, c1, yy: [(C_[j, 0] + nn[j, 0] * o, yy, C_[j, 1] + nn[j, 1] * o) for o in (c0, c1)]
    for j in range(len(C_) - 1):
        k0, k1 = (.92 + .10 * float(lk(nb_, C_[[q]])[0]) for q in (j, j + 1)); P = sar(j, -g, 0, y) + sar(j, g, g, y)[:1] + sar(j + 1, -g, 0, y) + sar(j + 1, g, g, y)[:1]; U = [(o / 5. + .5, T_[q] / 5.) for q in (j, j + 1) for o in (-g, 0, g)]; c = [(.62 * k0,) * 3, (.86 * k0,) * 3, (.62 * k0,) * 3, (.62 * k1,) * 3, (.86 * k1,) * 3, (.62 * k1,) * 3]; add(AS, 0, P, (0, 1, 0), U, c, [0, 3, 1, 1, 3, 4, 1, 4, 2, 2, 4, 5])
        if i in KALDIRIM and min(ot[j], ot[j + 1]) > 2.6:
            for a, b in ((-g - 2.3, -g), (g, g + 2.3)): add(KA, 0, sar(j, a, b, .055) + sar(j + 1, a, b, .055), (0, 1, 0), [(o / 2.4, T_[q] / 2.4) for q in (j, j + 1) for o in (a, b)], (.98, .97, .95), [0, 2, 1, 1, 2, 3]); u = a if a < -g else b; add(KA, 0, [(*sar(j, u, u, y_)[0],) for y_ in (-.1, .055)] + [(*sar(j + 1, u, u, y_)[0],) for y_ in (-.1, .055)], (nn[j, 0] * np.sign(u), 0, nn[j, 1] * np.sign(u)), [(0, 0), (0, .06), (.8, 0), (.8, .06)], (.8, .8, .8), [0, 1, 2, 1, 3, 2] if u < 0 else [0, 2, 1, 1, 2, 3])
        if min(ot[j], ot[j + 1]) > .4 and g > 2.5:
            for a, b in ((-g + .22, -g + .32), (g - .32, g - .22)) + (((-.06, .06),) if j % 3 != 2 and g > 3 else ()): p = sar(j, a, b, y + .012) + sar(j + 1, a, b, y + .012); add('esya', 10, p, (0, 1, 0), [SWU['beyaz']] * 4, (.66, .66, .62), [0, 2, 1, 1, 2, 3])
# deniz ve çevredeki adacıklar
OF = [-5., -1.6, -.4, .6, 1.8, 3.6, 6.5, 11., 18., 30., 50., 90., 170., 330., 600., 840.]; na = 480; P, U, C, I = [], [], [], []
for i, o in enumerate(OF):
    for j in range(na + 1): a = 2 * math.pi * (j % na) / na; w = float(sm(0, 90, o)); q = (float(kiyi(a)) + 4.6) * (1 - w) + 772 * w + o; x, z = CX + q * math.cos(a), CZ + q * math.sin(a); P.append((x, -1.1, z)); U.append((x / 9, z / 9)); C.append((math.exp(-max(0, o) / 13.), max(0., 1 - max(0., o) / 4.), 1.)); I += [i * (na + 1) + j + e for e in (-na - 1, 1, 0, -na - 1, -na, 1)] if i and j < na else []
ADD1('su', 6, P, (0, 1, 0), U, C, I)
exec(M5[M5.index('for ax, az, R_, H_ in'):M5.index('# ---------------- yapılar')].replace('((-300, -160, 120, 62), (420, -260, 170, 90), (520, 330, 130, 48), (-180, 470, 150, 70), (90, -420, 90, 34), (-420, 180, 100, 40))', '((-480, -170, 230, 120), (1560, -330, 300, 155), (1860, 1220, 230, 92), (-230, 1700, 260, 124), (610, -640, 180, 66), (-730, 850, 190, 74))').replace('(1 + .30 *', '(1 + min(1., 3 * f) * (.30 *').replace('- 6 * f)))', '- 6 * f))))'))   # doruk tek nokta olsun

# ---------------- yapı yardımcıları (kapısı kendi açılan evler) ----------------
s_ = M5[M5.index('# ---------------- yapılar'):M5.index('# ---------------- KÖY (orta)')]
YB = 0.
a_ = "if t == 'k': dc_(TH, v + .1, v + 1.3, .06, y1, .085, (.66, .52, .42)); [dc_('koyu', v + .1, v + 1.2, yy, yy + .06, .105) for yy in (.45, 1.75)]; "; assert a_ in s_; s_ = s_.replace(a_, "if t == 'k': DOOR.append((((p0 + p1) / 2, m) if al else (m, (p0 + p1) / 2)) + (1 if al else 0, w, y1, KPN[0])); ")
for a_, b_ in (("dc_(PK, q, u, 0, .48, .06, (.86, .84, .80)) if u - q > .05 else None", "dc_(PK, q, u, 0, .48, .06, (.86, .84, .80)) if u - q > .05 and not YB else None"), ("                dc_(PK, u, v, 0, .48, .06, (.86, .84, .80))\n", "                None if YB else dc_(PK, u, v, 0, .48, .06, (.86, .84, .80))\n")): assert a_ in s_, a_; s_ = s_.replace(a_, b_)
a_ = "            if t == 'p': cb('krem', u - .1, v + .1, y0 - .05, y0, .09)\n"; assert a_ in s_; s_ = s_.replace(a_, a_ + "            if t == 'p': PENC.append((((p0 + p1) / 2, m) if al else (m, (p0 + p1) / 2)) + (1 if al else 0, w, y0 + YB))\n")
DOOR = []; PENC = []; KPN = [0]; LOOT = []; ARAC = []; exec(s_)
cati5_ = cati5; KC6 = (1.2, 1.24, 1.3); DUZ = []; COL6 = (1.28, 1.02, .74)
def cati5(x0, z0, x1, z1, h, yon='x', g=.5, *a, **k):
    """Çatı; karlı bölgede üstüne kalın kar örtüsü serilir."""
    t = cati5_(x0, z0, x1, z1, h, yon, g, *a, **k)
    if STIL[0] != 'kar': return t
    P = (lambda a, y, b: (a, y, b)) if yon == 'x' else (lambda a, y, b: (b, y, a)); a0, a1, b0, b1 = (x0, x1, z0, z1) if yon == 'x' else (z0, z1, x0, x1); m = (b0 + b1) / 2; yr = (b1 - b0) / 2; A0, A1 = a0 - .40, a1 + .40; n = max(3, round((A1 - A0) / 1.6)); L = np.linspace(A0, A1, n + 1); K = [Y6(.02, .55) for _ in L]
    for s in (1, -1):
        nn = f3(P(0, 1, s * g)); q = [yr + .38 - k_ * (.6 if i % 2 else 1.) for i, k_ in enumerate(K)]; y = lambda d: h + (yr - d) * g + .09
        for i in range(n):
            a, b, qa, qb = L[i], L[i + 1], q[i], q[i + 1]; uv = lambda u, d: (u / 4, d / 4)
            dq_('kar', P(a, y(qa) + .10, m + s * qa), P(b, y(qb) + .10, m + s * qb), P(b, y(0) + .13, m), P(a, y(0) + .13, m), nn, KC6, [uv(a, qa), uv(b, qb), uv(b, 0), uv(a, 0)]); dq_('kar', P(a, y(qa), m + s * qa), P(b, y(qb), m + s * qb), P(b, y(qb) + .10, m + s * qb), P(a, y(qa) + .10, m + s * qa), P(0, .3, s), (.95, 1., 1.1), [uv(a, 0), uv(b, 0), uv(b, .1), uv(a, .1)])
    return t
def dq_(tex, a, b, c, d, n, col, uv):
    a, b, c, d, n = map(f3, (a, b, c, d, n)); n = n / np.linalg.norm(n); ters = np.dot(np.cross(b - a, d - a), n) < 0; add(tex, 0, [a, b, c, d], n, uv, col, [0, 2, 1, 0, 3, 2] if ters else [0, 1, 2, 0, 2, 3])
def duz_dam(x0, z0, x1, z1, H, tex, c, merd=None, y=.55):
    """Düz dam: alçak korkuluklu, üstünde yürünür; merd: dıştan çıkan merdivenin (doğu yüzü) korkuluktaki açıklığı."""
    DUZ.append((x0, z0, x1, z1)); B(PC, x0, H, z0, x1, H + .14, z1, (190, 172, 146) if STIL[0] == 'col' else (150, 150, 150)); a = .2
    for q in ((x0, z0, x1, z0 + a), (x0, z1 - a, x1, z1), (x0, z0 + a, x0 + a, z1 - a)): B(tex, q[0], H + .14, q[1], q[2], H + .14 + y, q[3], c)
    for u, v in ((z0 + a, z1 - a),) if merd is None else ((z0 + a, merd[0]), (merd[1], z1 - a)):
        if v - u > .05: B(tex, x1 - a, H + .14, u, x1, H + .14 + y, v, c)
def basamak(P0, d, n, en, y0, dy, ince=.34, col=(.84, .73, .60), tex=None):
    """Merdiven: P0 başlangıç köşesi (x, z), d yönü (+x, -x, +z ya da -z), n basamak x .27 m, en genişlik; altı boş, çarpışması yarım basamaklı."""
    (x, z), (dx, dz) = P0, d
    def kt(i, m, k, a, b): u, v = i * .27 / m, (i + k) * .27 / m; return (x + dx * u, a, z, x + dx * v, b, z + en) if dx else (x, a, z + dz * u, x + en, b, z + dz * v)
    for i in range(n): q = kt(i, 1, 1, max(y0, y0 + (i + 1) * dy - ince) if y0 > 1 else max(y0, y0 + (i + 1) * dy - ince), y0 + (i + 1) * dy); vbox(tex or TH, min(q[0], q[3]), q[1], min(q[2], q[5]), max(q[0], q[3]), q[4], max(q[2], q[5]), col, skip='', flag=0)
    for i in range(n * 2): solid(*kt(i, 2, 1, max(y0 - .05, y0 + (i + 1) * dy / 2 - ince), y0 + (i + 1) * dy / 2))
kaya_ = kaya
def kaya(x, z, r, h, y0=0., kati=True, L=0):
    """Kaya; karlı yerde üstü beyaz, çölde kızıl. Uzak ölçekle yazılır."""
    i = int(r6.integers(len(KAYA5))); a = Y6(0, 6.283); C_, S_ = math.cos(a), math.sin(a); M = f3([(C_, 0, S_), (0, 1, 0), (-S_, 0, C_)]); g = Y6(.9, 1.12); v = KAYA5[i][L]; P = v[:, :3] @ M.T; e = np.ptp(KAYA5[i][0][:, :3] @ M.T, 0); k = f3((r * 1.9 / e[0], h * 1.20 / e[1], r * 1.9 / e[2])); N = (v[:, 3:6] @ M.T) / k; N /= np.linalg.norm(N, axis=1, keepdims=True) + 1e-9; P = P * k + (x, y0 - h * .20, z)
    s = STIL[0] or ((lambda q: 'kar' if q[0] > .5 else 'col' if q[1] > .5 else '')(iklim(f3([(x, z)]))[0]) if TAMPON is None else ''); C = np.repeat((g * (.66 + .34 * np.clip((P[:, 1] - y0) / .45, 0, 1)))[:, None], 3, 1)
    if s == 'col': C = C * COL6
    if s == 'kar': u = sm(.45, .75, N[:, 1])[:, None]; C = C * (.9, .95, 1.05) * (1 - u) + f3((2.2, 2.3, 2.45)) * u
    add('kaya5', 5, P, N, v[:, 6:8], np.minimum(C, 1.3 if s != 'kar' else 1.3), np.arange(len(P)))
    if kati: solid(x - r * .72, 0, z - r * .72, x + r * .72, h * .92, z + r * .72)
for n in ('su_kulesi', 'verici', 'tutam', 'cicek', 'cakil'):
    i = M5.index(f'def {n}('); exec(re.match(r'def .*?\n(?=\S)', M5[i:], re.S).group(0))
SAY = {}; DEPL = []; HAC = []   # yerleşen yapıların dikdörtgenleri
SABLON = {}; KOPYA = []   # evin içi her ev türü ve yön için bir kez saklanır; öbür evler aynı parçayı başka yerde çizer
@contextlib.contextmanager
def yer(x, z, k, sab=None):
    """İçerideki her şey (0,0) çevresinde kurulur; k çeyrek dönüşle (x,z) noktasına taşınır."""
    global TAMPON
    LL_ = (BOX, SOL, NODES, CATI, DOOR, LOOT, ODA, HAC, DEPL, PENC); ICF[0] = False; n = [len(L) for L in LL_]; TAMPON = []; c, s = ((1, 0), (0, 1), (-1, 0), (0, -1))[k % 4]; yield
    ICF[0] = False; T_, TAMPON = TAMPON, None; R = f3([(c, 0, -s), (0, 1, 0), (s, 0, c)]); f = lambda a, b: (a * c - b * s + x, a * s + b * c + z); key = (sab, k % 4); ilk = sab and key not in SABLON
    if sab: KOPYA.append((key, x, z)); S_ = SABLON.setdefault(key, [])
    for t, fl, a in T_:
        if sab and fl == 10:
            if ilk: S_.append((t, 10, f3(a[0]).reshape(-1, 3) @ R.T, f3(a[1]) @ R.T, *a[2:]))
        else: add(t, fl, f3(a[0]).reshape(-1, 3) @ R.T + (x, 0, z), f3(a[1]) @ R.T, *a[2:])
    def kut_(b): p, q = f(b[0], b[2]), f(b[3], b[5]); return (min(p[0], q[0]), b[1], min(p[1], q[1]), max(p[0], q[0]), b[4], max(p[1], q[1])) + tuple(b[6:])
    for L, m in ((BOX, n[0]), (SOL, n[1])): L[m:] = [kut_(b) for b in L[m:]]
    NODES[n[2]:] = [f(*p) for p in NODES[n[2]:]]
    for i in range(n[3], len(CATI)):
        a0, b0, a1, b1, h, t, al = CATI[i]; q = kut_((a0, 0, b0, a1, 0, b1) if not al else (b0, 0, a0, b1, 0, a1)); al = al ^ (k % 2); CATI[i] = ((q[0], q[2], q[3], q[5]) if not al else (q[2], q[0], q[5], q[3])) + (h, t, al)
    for L, m in ((DOOR, n[4]), (PENC, n[9])): L[m:] = [f(d[0], d[1]) + (d[2] ^ (k % 2),) + d[3:] for d in L[m:]]
    for L, m in ((LOOT, n[5]), (DEPL, n[8])): L[m:] = [f(l[0], l[2])[:1] + (l[1],) + f(l[0], l[2])[1:] + (l[3],) for l in L[m:]]
    for L, m in ((ODA, n[6]), (HAC, n[7])): L[m:] = [(lambda q: (q[0], q[2], q[3], q[5]))(kut_((o[0], 0, o[1], o[2], 0, o[3]))) for o in L[m:]]
def bolge(cx, cz, X, Z, k=0):
    """Ölçüleri (cx, cz) çevresinde yazılmış yapı topluluğunu döndürüp (X, Z)'ye kurar."""
    c, s = ((1, 0), (0, 1), (-1, 0), (0, -1))[k % 4]; return yer(X - (cx * c - cz * s), Z - (cx * s + cz * c), k)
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
    """İç duvar: al ise z boyunca x=p'de; ac: 1,5 m'lik geçitlerin ortaları."""
    q = a
    for m in sorted(ac) + [None]:
        u = b if m is None else m - .75
        if u - q > .02: B(GP, *((p - .06, 0, q, p + .06, h, u) if al else (q, 0, p - .06, u, h, p + .06)), c)
        if m is not None:
            B(GP, *((p - .06, 2.55, u, p + .06, h, u + 1.5) if al else (u, 2.55, p - .06, u + 1.5, h, p + .06)), c); q = u + 1.5
            for d in (0., -.8, .8): NODES.append((p + d, m) if al else (m, p + d))
            for s in (u, u + 1.44): cbox('tahta', *((p - .08, 0, s, p + .08, 2.55, s + .06) if al else (s, 0, p - .08, s + .06, 2.55, p + .08)), skip='b')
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
RNKC = [(206, 178, 138), (214, 190, 150), (196, 166, 126), (220, 198, 162), (202, 172, 130), (188, 158, 122), (224, 204, 172), (210, 182, 146)]; RNKS = [(214, 200, 176), (190, 176, 166), (176, 190, 200), (214, 178, 150), (206, 206, 200), (178, 188, 168), (222, 204, 156), (196, 164, 150)]
HI, UK, T1K = 3.5, 3.2, 3.65   # oda yüksekliği, üst kat, üst katın tabanı
def govde6(w, d, h, kapi, pen, c, yon='x', g=.5, tex=GP, ust=(), baca=True):
    if STIL[0] == 'col' and not ust: pen = [q for q in pen if q[0] != 'e']; kapi = [q for q in kapi if q[0] != 'e']   # doğu yüzünde dama çıkan merdiven
    i = EVN[0]; EVN[0] += 1; KPN[0] = i % 5; x0, z0, x1, z1 = -w / 2, -d / 2, w / 2, d / 2; ODA.append((x0, z0, x1, z1)); et = KPR[i % 6]; T1 = T1K if ust else h
    for f in 'nsew': duvar5(f, x0, z0, x1, z1, T1, tex, c, [(p, 1.45, 0, 2.55, 'k') for q, p in kapi if q == f] + [(p, 1.35, .85, 2.35, 'p') for q, p in pen if q == f], etek=et)
    B(TH, x0 + .02, -.1, z0 + .02, x1 - .02, .05, z1 - .02, (176, 160, 140)); H = T1
    if ust:
        with kat(T1K): [duvar5(f, x0, z0, x1, z1, UK, tex, c, [(p, 1.35, .85, 2.3, 'p') for q, p in ust if q == f], etek=et) for f in 'nsew']
        H = T1K + UK; a, b = T1K - .09, T1K + .05; [cbox('krem', *q, skip='') for q in ((x0 - .05, a, z0 - .05, x1 + .05, b, z0), (x0 - .05, a, z1, x1 + .05, b, z1 + .05), (x0 - .05, a, z0, x0, b, z1), (x1, a, z0, x1 + .05, b, z1))]
    B(TH, x0 + .1, H - .08, z0 + .1, x1 - .1, H - .001, z1 - .1, (190, 180, 164)); COLDE = STIL[0] == 'col'
    if COLDE: t = H; duz_dam(x0, z0, x1, z1, H, tex, c, (-3.3, -1.7) if not ust else None)
    else: t = cati5(x0, z0, x1, z1, H, yon, g, KTR[i % 6], tex, [v / 200 for v in c], ust=KR)
    if COLDE and not ust: basamak((x1, 3.1), (0, -1), 18, 1.25, 0., (H + .14) / 18, 9., [v / 200 for v in c], tex); [cbox('tahta', x0 - .3, H - .28, q - .07, x1 + .3, H - .14, q + .07, skip='') for q in np.arange(z0 + .8, z1 - .5, 1.3)]
    if baca and not COLDE: xb, zb = x0 + w * .25, z0 + d * .3; vbox(BR, xb - .32, H + .2, zb - .32, xb + .32, t + .55, zb + .32); cbox('koyu', xb - .38, t + .55, zb - .38, xb + .38, t + .65, zb + .38, skip='')
    vbox(PK, *next((p - .95, 0, z1, p + .95, .05, z1 + 1.2) for q, p in kapi if q == 's'), (.9, .88, .84))
L_ = lambda *p, t=0: LOOT.extend((float(a), float(y), float(b), t) for a, y, b in p)
TB = (1.15, 1.1, 1.15)
def ev1(c, ay=1):
    """Tek katlı, iki odalı ev (10,4 x 8,4)."""
    govde6(10.4, 8.4, HI, [('s', -2.4), ('n', .2)], [('s', 3.), ('n', -4.15), ('n', 3.2), ('w', .2), ('e', .4)], c); ICF[0] = True; bolme(True, 1.3, -3.96, 3.96, HI, (1.7,))
    mob('koltuk', -4.5, .05, .2, 90); hali(-3.8, -.9, -1.4, 1.3, 'bordo'); mutfak(-2.1, -3.95); mob('dolap6', .88, .05, -1.2, -90, (.9, 1, .9)); mob('tv', .88, 1.23, -1.2, -90, kati=False); masa(-.2, 3.1); mob('tabure6', -1.2, .05, 3.2, 0, TB) if False else mob('tabure6', .75, .05, 3.2, 0, TB); mob('tabure6', -.2, .05, 2.4, 0, TB, False)
    mob('yatak6', 3.8, .05, -3.4, 0); mob('raf6', 1.75, .05, -1.7, 90, (.8, .95, .8)); mob('dolap6', 4.6, .05, 2.9, -90, (1., 1.3, 1.))
    NODES.extend([(-2.4, .6), (-.7, .7), (.1, -2.5), (2.8, 1.7), (3.2, -1.3)]); L_((-3.7, .05, 3.1), (-.4, .05, -.6), (-2.8, .05, -2.2), (2.5, .05, 3.0), (3.9, .05, -1.8), (3.3, .05, .7))
def ev2(c, ay=1):
    """İki katlı ev (11 x 9): geniş merdiven kuzey duvarında, doğuya çıkar."""
    govde6(11., 9., 0, [('s', -2.6), ('e', 2.4)], [('s', 3.3), ('w', 1.4), ('w', -2.4), ('n', -3.4), ('e', -1.)], c, ust=[('s', -2.8), ('s', 2.4), ('n', -3.2), ('w', .6), ('e', 1.4)])
    ICF[0] = True; mx, mz, my = -1.2, -2.96, T1K; zk = -4.26
    for i in range(18): vbox(TH, mx + i * .27, .05, zk, mx + (i + 1) * .27, .05 + (i + 1) * .2, mz, (.84, .73, .60), skip='b' if i == 17 else 'be', flag=0); cbox('koyu', mx + i * .27 - .02, .05 + (i + 1) * .2 - .03, mz, mx + (i + 1) * .27, .05 + (i + 1) * .2 + .004, mz + .04, skip='')
    for i in range(36): solid(mx + i * .135, .05, zk, mx + (i + 1) * .135, .05 + (i + 1) * .1, mz)   # ayak yumuşak çıksın: yarım basamaklı çarpışma
    x9 = mx + 18 * .27; x8 = -.6
    for q in ((-5.26, zk, x8, -2.9), (x9, zk, 5.26, -2.9), (-5.26, -2.9, 5.26, 4.26)): B(TH, q[0], HI, q[1], q[2], T1K, q[3], (182, 164, 140))
    for u in np.arange(x8 + .05, x9, .4): cbox('tahta', u - .025, my, -2.9, u + .025, my + .93, -2.85, skip='tb')
    cbox('tahta', x8, my + .93, -2.92, x9, my + 1., -2.83, skip=''); solid(x8, my, -2.9, x9, my + 1., -2.84); cbox('tahta', x8 - .06, my + .93, zk, x8, my + 1., -2.84, skip=''); [cbox('tahta', x8 - .055, my, v - .025, x8 - .005, my + .93, v + .025, skip='tb') for v in (-4., -3.5, -3.)]; solid(x8 - .06, my, zk, x8, my + 1., -2.84)
    bolme(True, 1., -2.9, 4.26, HI, (-1.3,)); mob('koltuk', -4.8, .05, -.5, 90); hali(-4.1, -1.6, -1.7, .7, 'mavi'); mob('dolap6', .58, .05, 1.1, -90, (.9, 1, .9)); mob('tv', .58, 1.23, 1.1, -90, kati=False); mob('raf6', -4.92, .05, 3.4, 90, (.8, 1, .8)); mutfak(1.07, 2.7, 90); masa(3.5, -.5); mob('tabure6', 4.5, .05, -.4, 0, TB); mob('tabure6', 3.5, .05, .3, 0, TB, False)
    NODES.extend([(-2.6, 1.1), (-1., -1.3), (-2.2, -2.8), (2.4, -1.7), (4.2, 1.7), (2.6, 1.6)]); L_((-3.3, .05, 3.0), (-3.7, .05, -3.2), (-.4, .05, 3.1), (4.4, .05, -2.0), (2.5, .05, 3.2))
    with kat(T1K): bolme(True, -.6, -2.6, 4.26, UK, (-.3,))
    mob('yatak6', -4.78, my, 2.6, 90); mob('dolap6', -1.0, my, 3.3, -90, (1., 1.3, 1.)); mob('raf6', -4.92, my, -1.5, 90, (.8, .95, .8)); mob('yatak6', 4.15, my, 3.8, 180); mob('dolap6', 4.92, my, -.9, -90, (.9, 1, .9)); hali(.6, -.8, 3.4, 1.5, 'yesil', my + .02)
    L_((-3.2, my, -.6), (-2.6, my, 3.0), (1.0, my, 2.8), (3.4, my, .2), (-1.8, my, -3.4))
def ev3(c, ay=1):
    """Uzun ev (13,4 x 7,8): üç oda."""
    govde6(13.4, 7.8, HI, [('s', 0.), ('w', 1.8)], [('s', -4.4), ('s', 4.4), ('w', -1.3), ('n', 0.), ('n', 4.4), ('e', 0.)], c); ICF[0] = True; bolme(True, -2.2, -3.66, 3.66, HI, (.9,)); bolme(True, 2.4, -3.66, 3.66, HI, (.5,))
    mutfak(-4., -3.65); masa(-3.3, 3.); mob('tabure6', -3.4, .05, 2.2, 0, TB); mob('koltuk', .1, .05, -3.25, 0); hali(-1.1, -2.5, 1.3, -.5, 'kirmizi'); mob('raf6', 2.06, .05, 2.6, -90, (.8, 1, .8)); mob('yatak6', 6.0, .05, -2.4, -90); mob('dolap6', 6.1, .05, 2.6, -90); mob('tv', 6.1, 1.23, 2.6, -90, kati=False)
    NODES.extend([(-4.4, 1.), (-3.2, -1.8), (0., 1.4), (0., -.2), (3.9, .5), (4.1, -2.)]); L_((-5.6, .05, -.4), (-2.9, .05, -.9), (-1.3, .05, 2.9), (1.4, .05, -.6), (3.4, .05, 2.6), (4.6, .05, -.8))
def kulube(c, ay=1):
    """Tahta kulübe (6 x 5,4)."""
    govde6(6., 5.4, 3.1, [('s', -.6)], [('w', .1), ('e', .2), ('n', 1.)], (150, 118, 90), tex=TH, g=.55, baca=False); ICF[0] = True; mob('yatak6', 1.6, .05, -2., 0); masa(-2.35, -1.6, True); mob('tabure6', -1.6, .05, -1.9, 0, TB); NODES.extend([(-.6, 1.1), (-.2, -.5)]); L_((1.8, .05, 1.5), (-.6, .05, -1.8), (1.5, .05, -.2)); ICF[0] = False; odun(-2.8, -4.2, 5, 3, 1.8)
def apartman(c, ay=1):
    """Üç katlı, düz damlı apartman (12 x 10,4): her katına ve damına içeriden çıkılır."""
    i = EVN[0]; EVN[0] += 1; KPN[0] = i % 5; x0, z0, x1, z1 = -6., -5.2, 6., 5.2; ODA.append((x0, z0, x1, z1)); T1 = T1K; N3 = 3; c2 = [v / 200 for v in c]; bant = ('krem', 'beyaz', 'acik')[i % 3]
    P0 = dict(s=[(-2.6, 'k'), (3.3, 'p')], n=[(-4.4, 'p')], w=[(1.8, 'p'), (-1.4, 'p')], e=[(-1.2, 'p'), (2.6, 'p')]); P1 = dict(s=[(-3.6, 'p'), (0., 'p'), (3.6, 'p')], n=[(-4.4, 'p')], w=[(1.8, 'p'), (-1.4, 'p')], e=[(-1.2, 'p'), (2.6, 'p')])
    for k_ in range(N3):
        with (kat(T1 * k_) if k_ else contextlib.nullcontext()):
            for f in 'nsew': duvar5(f, x0, z0, x1, z1, T1, GP, c, [(p, 1.45, 0, 2.55, 'k') if q == 'k' else (p, 1.5, .85, 2.4, 'p') for p, q in (P1 if k_ else P0)[f]])
            if k_: a, b = -.12, .06; [cbox(bant, *q, skip='') for q in ((x0 - .06, a, z0 - .06, x1 + .06, b, z0), (x0 - .06, a, z1, x1 + .06, b, z1 + .06), (x0 - .06, a, z0, x0, b, z1), (x1, a, z0, x1 + .06, b, z1))]
            if k_:   # balkonlar
                for bx in (-3.6, 3.6): B(PC, bx - 1.3, -.12, z1, bx + 1.3, .02, z1 + 1.15, (205, 202, 196)); [cbox('koyu', bx + u - .02, .02, z1 + 1.08, bx + u + .02, .95, z1 + 1.12, skip='tb', flag=10) for u in np.arange(-1.25, 1.3, .25)]; cbox('koyu', bx - 1.3, .95, z1 + 1.05, bx + 1.3, 1.01, z1 + 1.15, skip=''); [cbox('koyu', bx + s * 1.27 - .03, .5, z1, bx + s * 1.27 + .03, 1.01, z1 + 1.1, skip='') for s in (-1, 1)]; solid(bx - 1.3, .02, z1 + 1.05, bx + 1.3, 1., z1 + 1.15); [solid(bx + s * 1.27 - .04, .02, z1, bx + s * 1.27 + .04, 1., z1 + 1.1) for s in (-1, 1)]
    B(BE, x0 + .02, -.1, z0 + .02, x1 - .02, .05, z1 - .02, (176, 170, 160)); vbox(PK, -3.6, 0, z1, -1.6, .05, z1 + 1.2, (.9, .88, .84)); mx, zk, mz = -1.9, z0 + .24, z0 + 1.56; x9 = mx + 18 * .27; x8 = -1.3; H = T1 * N3
    for k_ in range(1, N3 + 1):   # kat döşemeleri: merdiven boşluğu açık
        y = T1 * k_
        for q in ((x0 + .24, zk, x8, mz + .06), (x9, zk, x1 - .24, mz + .06), (x0 + .24, mz + .06, x1 - .24, z1 - .24)): B(TH if k_ < N3 else BE, q[0], y - .15, q[1], q[2], y, q[3], (182, 164, 140) if k_ < N3 else (170, 168, 162))
        cbox('gri', x8, y + .93, mz + .04, x9, y + 1., mz + .12, skip=''); [cbox('koyu', u - .025, y, mz + .06, u + .025, y + .93, mz + .11, skip='tb', flag=10) for u in np.arange(x8 + .05, x9, .4)]; solid(x8, y, mz + .06, x9, y + 1., mz + .12); cbox('gri', x8 - .07, y + .93, zk, x8, y + 1., mz + .12, skip=''); solid(x8 - .07, y, zk, x8, y + 1., mz + .12)
        basamak((mx, zk), (1, 0), 18, mz - zk, .05 if k_ == 1 else T1 * (k_ - 1), (T1 - (.05 if k_ == 1 else 0)) / 18, .34, (.70, .68, .64), BE)
    DUZ.append((x0, z0, x1, z1)); a = .22; y = .7
    for q in ((x0, z0, x1, z0 + a), (x0, z1 - a, x1, z1), (x0, z0 + a, x0 + a, z1 - a), (x1 - a, z0 + a, x1, z1 - a)): B(GP, q[0], H - .15, q[1], q[2], H + y, q[3], c); B(PC, q[0] - .04, H + y, q[1] - .04, q[2] + .04, H + y + .07, q[3] + .04, (225, 222, 214), 0)
    put('klima', 4.2, H, 1.2, 90, 1.3); cbox('acik', -4.6, H, 1.6, -3.2, H + 1.2, 3., skip='b'); solid(-4.6, H, 1.6, -3.2, H + 1.2, 3.); L_((2.4, H, 2.6), (-1.6, H, 3.4))
    ICF[0] = True; bolme(True, 1.4, mz + .1, z1 - .24, T1 - .15, (-1.6,)); mutfak(-4.4, 4.96, 180); mob('koltuk', -4.6, .05, -.9 + 1.2, 90) if False else mob('koltuk', -5.1, .05, .2, 90); hali(-4.3, -1., -1.8, 1.3, 'kirmizi'); mob('dolap6', .98, .05, 1.6, -90, (.9, 1, .9)); mob('tv', .98, 1.23, 1.6, -90, kati=False); mob('yatak6', 4.75, .05, 4.2, 180); mob('raf6', 5.55, .05, .7, -90, (.8, 1, .8)); masa(3.2, .4)
    NODES.extend([(-2.6, 2.4), (-2.6, -.4), (-.6, -2.4), (-3.4, -3.), (3., -1.7), (3.3, 2.2)]); L_((-3.4, .05, 2.6), (-.4, .05, 3.6), (3.3, .05, 2.6), (4.6, .05, -2.6), (-4.6, .05, -3.6))
    for k_ in (1, 2):
        y = T1 * k_
        with kat(y): bolme(True, 1.4 if k_ == 1 else -.4, mz + .1, z1 - .24, T1 - .15, (-1.6 if k_ == 1 else 1.4,))
        if k_ == 1: mob('yatak6', -4.95, y, 3.6, 90); mob('raf6', -5.55, y, .2, 90, (.8, 1, .8)); mob('dolap6', 1., y, 3., -90, (.9, 1.2, .9)); mob('koltuk', 4., y, 4.35, 180); mob('dolap6', 5.4, y, .7, -90, (.9, 1, .9)); mob('tv', 5.4, y + 1.18, .7, -90, kati=False); hali(2.4, 1.4, 5., 3.4, 'mavi', y + .02)
        else: mob('koltuk', -5.1, y, .3, 90); hali(-4.4, -.8, -2.2, 1.6, 'yesil', y + .02); mob('raf6', -.8, y, -2.6 + 5.6, -90, (.8, 1, .8)); mob('yatak6', 4.75, y, 4.2, 180); mob('dolap6', 5.4, y, .8, -90, (1, 1.3, 1)); masa(-3., 3.9) if False else None
        L_((-3.2, y, 1.6), (-1.6, y, 4.2), (3., y, -2.), (4., y, 2.2), (-4.4, y, -3.4))
def blok(c, ay=1, st='gri'):
    """Kapalı iş hanı: gerçek cephe fotoğraflı, beş katlı."""
    global rng
    ODA.append((-9., -7.5, 9., 7.5)); g_ = rng; rng = np.random.default_rng(5); block(-9., -7.5, 9., 7.5, st, 5, g=dict(s='0Z1', n='PKDPDP', e='DPKPD', w='PDPKD')); rng = g_; DUZ.append((-9., -7.5, 9., 7.5)); [L_((a, 0., 9.), t=0) for a in (-6.,)]
def blok2(c, ay=1): blok(c, st='sari')
OLC = {apartman: (12., 12.8), blok: (18., 15.6), blok2: (18., 15.6), ev1: (10.4, 8.4), ev2: (11., 9.), ev3: (13.4, 7.8), kulube: (6., 5.4)}
def bos_yer(q, p=1.2): return all(q[0] - p > b[2] or q[2] + p < b[0] or q[1] - p > b[3] or q[3] + p < b[1] for b in HAC)
def koy(fn, x, z, k, c=None):
    w, d = OLC[fn]; ik = iklim(f3([(x, z)]))[0]; st_ = 'kar' if ik[0] > .5 else 'col' if ik[1] > .5 else ''; w += 2.8 if st_ == 'col' and fn in (ev1, ev3) else 0.; w, d = (w, d) if k % 2 == 0 else (d, w); q = (x - w / 2 - .5, z - d / 2 - .5, x + w / 2 + .5, z + d / 2 + .5); P = f3([(a, b) for a in np.linspace(q[0], q[2], 6) for b in np.linspace(q[1], q[3], 6)])
    if not bos_yer(q) or asf(P).min() < 1.6 or (np.hypot(*(P - CX).T) - kiyi(aci(P))).max() > -9 or golu(P).min() < 2. or golu(P, BUZ, False).min() < 1. or st_ == 'col' and fn is kulube: return False
    HAC.append(q); STIL[0] = st_
    with yer(x, z, k, fn.__name__): fn(c or (RNKC if st_ == 'col' else RNKS if fn is apartman else RNK)[EVN[0] * 3 % 8])
    STIL[0] = ''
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

# ---------------- YAPI TOPLULUKLARI: kendi eski ölçüleriyle yazılır, bolge() ile yerine konur ----------------
def cesme():
    alan(152, 164.6, 169, 180); lathe(PK, 171.5, 172.5, [(0, 2.4), (.55, 2.4), (.62, 2.3), (.62, 2.05), (.2, 2.0)], (.95, .92, .86), n=26); lathe(PK, 171.5, 172.5, [(.2, .3), (1.5, .28), (1.6, .8), (1.72, .8), (1.74, 0)], (.95, .92, .86), n=18); lathe('esya', 171.5, 172.5, [(.46, 2.1), (.47, 0)], n=18, uv=SWU['su']); solid(169.5, 0, 170.5, 173.5, .62, 174.5); alan(168, 169, 175, 176)
def market(ad='MARKET'):
    dep(176.5, 171.6, 188.5, 180.6, 3.6, [('n', 182.5, 3.), ('w', 176., 1.8)], (206, 214, 214), (.62, .28, .22), PC, 'x', (ad, 182.5, 2.75, 171.6, 'n', 3.4), .24, 0, 6)
    for i in range(3): [vbox(TH, 178.6 + i * 3.2, y, 175.4, 180.6 + i * 3.2, y + .06, 176.1, (.8, .7, .6), skip='') for y in (.1, .7, 1.3)]; [cbox('gri', 178.6 + i * 3.2 + a, 0, 175.4, 178.65 + i * 3.2 + a, 1.6, 176.1, skip='b') for a in (0, 1.95)]; solid(178.6 + i * 3.2, 0, 175.4, 180.6 + i * 3.2, 1.6, 176.1)
def benzinlik(x, z):
    alan(x - 6, z - 5, x + 6, z + 5); cbox('bordo', x - 5, 4.3, z - 3, x + 5, 4.9, z + 3, skip=''); cbox('beyaz', x - 5.02, 4.5, z - 3.02, x + 5.02, 4.7, z + 3.02, skip=''); solid(x - 5, 4.3, z - 3, x + 5, 4.9, z + 3); B(BE, x - 5, -.1, z - 3.4, x + 5, .06, z + 3.4, (150, 148, 142))
    for a in (-3., 3.):
        cbox('acik', x + a - .14, .06, z - .14, x + a + .14, 4.3, z + .14, skip='b'); solid(x + a - .14, 0, z - .14, x + a + .14, 4.3, z + .14); rbox('kirmizi', x + a - .28, .06, z + .5, x + a + .28, 1.5, z + .95); cbox('siyah', x + a - .2, .95, z + .955, x + a + .2, 1.25, z + .965, skip=''); solid(x + a - .28, 0, z + .5, x + a + .28, 1.5, z + .95)
    lab('YAKIT', x, 4.5, z + 3.03, 's', 2.4, d=.04); lab('YAKIT', x, 4.5, z - 3.03, 'n', 2.4, d=.04)
def fabrika(ad='FABRİKA'):
    dep(228, 34, 254, 50, 6., [('s', 236., 5.), ('s', 248., 5.), ('w', 42., 4.4), ('e', 42., 4.4)], (150, 160, 166), (.34, .42, .46), ad=(ad, 242, 4.7, 50., 's', 5.), n=12); dep(204, 36, 218, 47, 4.6, [('s', 211., 4.4), ('e', 41., 3.6)], (176, 150, 120), (.40, .30, .24), n=7); dep(268, 60, 280, 74, 5., [('w', 67., 4.6), ('s', 274., 4.)], (140, 150, 140), (.32, .38, .34), yon='z', n=7)
    SD(230.4, 35.2, 2, 2, 1); SD(246.4, 35.4, 2, 1, 1); SD(240.6, 40.4, 1, 2, 1); forklift(234.4, 44.4); ammo(243., 35.4, 3); tyres(252.6, 47.6, 5); barrel((229.2, 47.), (229.3, 47.9), (252.8, 36.6)); SD(205.4, 37.4, 1, 2, 1); SD(214.4, 43.8, 1, 1, 1, True); SD(278., 62., 1, 2, 1, True); SD(269.6, 71.6, 1, 1, 1)
    for x, z in ((262.4, 40.), (262.4, 45.4)): tank(x, z, 2.2, 4.2, 'YAKIT'); alan(x - 2.6, z - 2.6, x + 2.6, z + 2.6)
    kont(222.4, 38., (.62, .20, .15), True, ad='KARADENİZ'); alan(222, 37.6, 225.2, 44.4); tir(236.6, 53.8 + .2, (.17, .33, .52)) if False else None
def liman():
    for x, z, H, al in ((276.4, 124.6, [[2, 1], [1, 2]], False), (292.6, 126., [[2]], True), (276.6, 170.4, [[1, 1], [2, 1]], False), (294.4, 166.4, [[2, 2]], True)): istif(x, z, H, al)
    for q in ((275, 123.6, 291, 131.6), (292, 125, 296, 133), (275.6, 169.4, 291.6, 177.6), (293.6, 165.6, 300, 173.6)): alan(*q)
    acik(282.6, 137.4, (.72, .50, .16), False); kont(282.4, 160.6, (.17, .33, .52), ad='DENİZHAN'); acik(297.4, 137.4, (.22, .42, .32), True); kont(274.4, 142.2 - 2.4, (.46, .47, .48), True, ad='NEXUS LINE'); [alan(*q) for q in ((282, 137, 289.2, 140.4), (282, 160, 289, 163.6), (297, 137, 300.4, 144), (274, 139.4, 277.4, 146.4))]
    dep(286.6, 184., 300.4, 195.4, 5., [('n', 293., 5.), ('w', 190., 3.4)], (120, 146, 160), (.30, .36, .42), ad=('LİMAN', 293, 3.9, 184., 'n', 3.4), n=8); SD(288., 193., 2, 1, 1); SD(298.4, 187., 1, 2, 1); ammo(292.6, 193.8, 3); SD(291.4, 145.6, 1, 2, 1); SD(291.6, 158., 2, 1, 1); barrel((288.4, 143.6), (289.2, 143.9), (279.6, 158.2)); forklift(286.4, 166.2 - 1.4); tyres(293.4, 160.8, 5); direk(286., 146.4); direk(290., 163.4)
def kisla(ad='KIŞLA'):
    for q, yo in (((142.4, 270., 147., 277.2), 'z'), ((142.4, 281., 147., 288.2), 'z'), ((174., 270., 178.6, 277.2), 'z'), ((173., 284., 180.2, 288.4), 'x')): cadir(*q, yo); alan(q[0] - .6, q[1] - .6, q[2] + .6, q[3] + .6); DEPL.extend(((q[0] + q[2]) / 2 + a, 0., (q[1] + q[3]) / 2 + b, 2) for a, b in ((0, 1.9 if yo == 'z' else 0), (0 if yo == 'z' else 1.9, -1.9 if yo == 'z' else 0)))
    dep(182.6, 266., 193.6, 276.4, 3.8, [('w', 271., 3.), ('s', 188., 2.4)], (128, 134, 112), (.34, .38, .28), PC, 'x', (ad, 182.6, 2.9, 271., 'w', 2.4), .24, 2, 8); ammo(191.4, 267.4, 3); SD(190.8, 274., 1, 1, 1); SD(184., 267.4, 1, 1, 1)
    for x, z in ((136.4, 262.6 + 2), (184.6, 291.), (136.2, 292.4)): kule(x, z); alan(x - 2, z - 2, x + 2, z + 2)
    for x, z, n, al in ((150.6, 264.4, 3.7, False), (166.4, 264.4, 3.7, False), (152., 279.6, 3.1, True), (168.6, 279.4, 3.1, True), (138.4, 274., 3.7, True), (155.4, 293.4, 3.7, False)): torba(x, z, n, 6, al)
    SD(150., 285.4, 1, 2, 1, True); SD(170.4, 291.6, 1, 1, 1); ammo(148.6, 272.4, 3); ammo(171.6, 273.6, 2); barrel((150.2, 268.4), (151., 268.9)); heli(194.4, 284.6); alan(184, 279, 200, 290); tube('esya', [(160.4 + 6.4, 0, 268.6), (166.8, 8.6, 268.6)], .06, uv=SWU['acik'], n=7, r2=.035); solid(166.7, 0, 268.5, 166.9, 5, 268.7)
def ciftlik(ad='ÇİFTLİK'):
    dep(82., 218., 98., 230., 4.4, [('w', 224., 4.4), ('e', 224., 3.6)], (158, 82, 66), (.36, .36, .38), TH, 'x', (ad, 82., 3.55, 224., 'w', 3.4), .5, n=8); dep(105.6, 214.6, 116.4, 223.4, 3.8, [('s', 111., 3.6), ('e', 219., 2.4)], (150, 120, 92), (.42, .34, .28), TH, 'x', None, .5, n=5)
    saman(84.4, 219.8); saman(86.2, 219.8); saman(85.3, 228.4); saman(95.6, 219.6); SD(95.4, 227.4, 1, 1, 1); tyres(83.4, 228.6, 3)
    for x, z, r, h in ((101.6, 220.6, 1.9, 6.4), (101.8, 226.4, 1.9, 6.4)): lathe(SA, x, z, [(0, r), (h, r), (h + 1.1, .2), (h + 1.12, 0)], (.80, .82, .82), n=20); solid(x - r * .86, 0, z - r * .86, x + r * .86, h, z + r * .86); alan(x - r, z - r, x + r, z + r)
def konteyner_sahasi():   # rıhtımdaki istif sıraları (kendi ölçüsü: ortası 0, 0)
    for x, z, H, al in ((-34, -44, [[2, 3, 1]], False), (-34, -38, [[3, 2, 2]], False), (-34, -26, [[1, 2, 2]], False), (-34, 26, [[2, 2, 3]], False), (-34, 34, [[3, 1, 2]], False), (-34, 40, [[2, 2, 1]], False)): istif(x, z, H, al); n, m = len(H[0]), len(H); alan(x - .5, z - .5, x + n * 6.16 + .5, z + m * 2.52 + .5)
    for x, z, a in ((-12, -46, 1), (-6, 40, 0), (4, -50, 0)): acik(x, z, RENK[int(r5.integers(len(RENK)))], bool(a)); alan(x - 1.2, z - 1.2, x + (2.6 if a else 7.2), z + (7.2 if a else 3.6)); L_((x + (1.2 if a else 3.), .05, z + (3. if a else 1.2)), t=1)
def vinc6(x, z):   # kolu denizin üstüne (doğuya) uzanan rıhtım vinci
    with yer(x, z, 1): vinc(0.)
    [alan(x - 18.6, z + s - 1.4, x - 6.8, z + s + 1.4) for s in (-5.2, 5.2)]
with bolge(160, 160, 640, 640): cesme()
with bolge(160, 160, 640, 640): market()
benzinlik(614.4, 657.); su_kulesi(676.6, 656.4); alan(674, 654, 679, 659)
with bolge(242, 54, 540, 1134): fabrika()
with bolge(285, 150, 1222, 318): liman()
with bolge(0, 0, 1212, 366): konteyner_sahasi()
for z in (292., 352.): vinc6(1254., z)
STIL[0] = 'kar'
with bolge(165, 279, 148, 506): kisla('KIŞLA')
with bolge(99, 222, 540, 132, 1): ciftlik('POYRAZ LOJİSTİK')
STIL[0] = 'col'
with bolge(165, 279, 1190, 1060, 1): kisla('NEXUS')
def petrol(x, z, k):   # at başlı petrol pompası
    with yer(x, z, k):
        B(BE, -3.4, -.1, -1.2, 3.4, .25, 1.2, (170, 160, 144)); [bagla((a, .25, b), (0, 4.4, b * .3), .22, 'bordo') for a in (-1.3, 1.3) for b in (-.8, .8)]; solid(-1.4, .2, -.9, 1.4, 3.2, .9); bagla((-3.2, 5.1, 0), (3., 4.1, 0), .42, 'sari'); tube('esya', [(-3.2, 5.7, 0), (-3.75, 5., 0), (-3.6, 4.2, 0)], .3, uv=SWU['sari'], n=7); tube('esya', [(-3.62, 4.3, 0), (-3.62, .3, 0)], .035, uv=SWU['siyah'], n=4); lathe('esya', -3.62, 0, [(1.1, .1), (1.1, .2), (.3, .2)], n=8, uv=SWU['gri']); [cbox('koyu', 2.2, .3, s * .9 - .12, 3.6, 1.9, s * .9 + .12, skip='') for s in (-1, 1)]; [bagla((2.9, 1.1, s * .7), (2.9, 4.1, s * .3), .12, 'gri') for s in (-1, 1)]; solid(2.1, .2, -1.1, 3.7, 2., 1.1); solid(-3.9, 0, -.25, -3.3, 1.3, .25)
    alan(x - 4.4, z - 4.4, x + 4.4, z + 4.4)
for x, z, k in ((1168, 812, 0), (1190, 838, 1), (1160, 846, 2), (1204, 802, 3), (1142, 822, 1), (1186, 866, 0)): petrol(x, z, k)
for x, z in ((1206, 846), (1214, 852.5), (1212, 838)): tank(x, z, 2.6, 5., 'YAKIT'); alan(x - 3, z - 3, x + 3, z + 3)
with bolge(276, 67, 1172, 788): dep(268, 60, 280, 74, 5., [('w', 67., 4.6), ('s', 274., 4.)], (190, 164, 128), (.52, .40, .28), yon='z', n=7)
for x0, x1, a_ in ((966, 986, 976.), (1000, 1020, 1010.), (1034, 1054, 1044.)): dep(x0, 1164, x1, 1184, 6.4, [('n', a_, 9.), ('s', a_, 3.)], (168, 158, 134), (.46, .42, .34), yon='z', ad=('NEXUS HAVA KARGO', a_, 5., 1164., 'n', 6.) if x0 == 1000 else None, t=2, n=8); SD(x0 + 1.2, 1180, 1, 2, 1, True); ammo(x1 - 2., 1181.5, 3); tyres(x1 - 1.4, 1176., 4)
for x, z in ((970, 1126.), (1030, 1124.)):
    with yer(x, z, 1): heli(0., 0.)
    alan(x - 5, z - 7, x + 5, z + 8)
for x, z in ((952, 1166), (1072, 1168), (1170, 1122)): kule(x, z); alan(x - 2, z - 2, x + 2, z + 2)
def sutun(x, z, h, kirik=False):   # antik sütun
    c = (1.22, 1.08, .86); lathe(PK, x, z, [(h, 0), (h, .38), (.5, .46), (.5, .62), (.2, .66), (.2, .8), (0, .8)], c, n=12); solid(x - .42, 0, z - .42, x + .42, h, z + .42)
    if not kirik: vbox(PK, x - .7, h, z - .7, x + .7, h + .35, z + .7, c, skip=''); solid(x - .7, h, z - .7, x + .7, h + .35, z + .7)
def tapinak(x, z):
    B(PK, x - 9, -.1, z - 6, x + 9, .14, z + 6, (226, 200, 160)); alan(x - 11, z - 8, x + 11, z + 8); k = 0
    for a in np.arange(-8., 8.1, 3.2):
        for b in (-5., 5.): k += 1; q = k in (3, 6, 7, 12); sutun(x + a, z + b, Y5(1., 2.6) if q else 5.2, q)
    for a, b in ((-8., -1.6), (8., -1.6), (8., 1.6)): sutun(x + a, z + b, 5.2)
    vbox(PK, x - 8.7, 5.55, z - 5.7, x - .9, 6.2, z - 4.3, (1.2, 1.06, .84), skip=''); solid(x - 8.7, 5.55, z - 5.7, x - .9, 6.2, z - 4.3); B(PK, x - 2, .14, z - 1, x + 2, .95, z + 1, (220, 196, 158))
    [tube(PK, [(x + a, .4, z + b), (x + a + c, .4, z + b + d)], .42, (1.2, 1.06, .84), 10) or solid(x + min(a, a + c) - .3, 0, z + min(b, b + d) - .3, x + max(a, a + c) + .3, .8, z + max(b, b + d) + .3) for a, b, c, d in ((3., 2.6, 2.4, 0), (-5., 1., 0, 2.2))]; L_((x - 4, .14, z - 2), (x + 4.6, .14, z - 2.4), (x, .14, z + 2.6), t=2)
tapinak(772, 1116)
STIL[0] = ''
with bolge(99, 222, 92, 902): ciftlik('ÇİFTLİK')
with bolge(99, 222, 524, 690, 1): ciftlik('POYRAZ LOJİSTİK')
def yanina(i, t, o):   # yolun t metresinde, o metre yanındaki nokta
    L = ASF[i]; s = np.r_[0, np.cumsum(np.linalg.norm(np.diff(L, axis=0), axis=1))]; p = f3([np.interp(t, s, L[:, k]) for k in (0, 1)]); e = f3([np.interp(t + 1, s, L[:, k]) for k in (0, 1)]) - p; e /= np.linalg.norm(e); return p + f3((-e[1], e[0])) * o
YOLB = [float(np.linalg.norm(np.diff(L, axis=0), axis=1).sum()) for L in ASF]; print('yol boylari', {n: round(v) for n, v in zip(YOL, YOLB)})
benzinlik(780., 258.); benzinlik(1076., 628.) if False else None
for x, z, k, ad in ((986., 378., 0, 'MARKET'), (874., 240., 2, 'BAKKAL'), (1112., 668., 0, 'BAKKAL')):
    bos_yer((x - 7, z - 6, x + 7, z + 6)) or print('market sigmadi', x, z); w_ = bolge(182.5, 176, x, z, k); w_.__enter__(); market(ad); w_.__exit__(None, None, None)
def selale(x, z, k, H, buz):
    """Kayalıktan dökülen su (buz: donmuş). Önü +z; sular bayrak 9 ile akar."""
    STIL[0] = 'kar' if buz else ''; q = [(-24, -17, 24, 3)]; c, s = ((1, 0), (0, 1))[k]; alan(*((x - 23, z - 17, x + 23, z + 3) if k == 0 else (x - 3, z - 23, x + 17, z + 23)))
    with yer(x, z, k):
        for u in np.arange(-20, 20.1, 5.):
            f = 1 - .5 * (u / 21) ** 2
            if abs(u) > 4: kaya(u + Y5(-.8, .8), Y5(-2., .2), Y5(3.8, 4.8), H * f * Y5(.74, .98), L=1)
            kaya(u + Y5(-1, 1), -7. + Y5(-.8, .8), Y5(4.6, 5.6), H * f * Y5(1.02, 1.3) + .3, L=1); kaya(u * .9, -13., Y5(3.8, 4.8), H * f * Y5(.55, .8), L=1)
        for u, h in ((-2.6, .97), (2.6, .95), (0., .93)): kaya(u, -1.9, 3.3, H * h, L=1)
        solid(-18, 0, -14, 18, H * .6, -1.); solid(-4.5, 0, -4., 4.5, H * .9, .6)
        for u, w in ((0., 4.4), (-3.6, 1.2), (3.3, 1.6)) if not buz else ():
            n = 12; P, U, C, N_ = [], [], [], []; W_ = 7
            for i in range(n + 1):
                t = i / n; z_ = -2.2 + 1.9 * min(1, t * 4) ** .8 + 2.9 * t; y = H * .985 * (1 - max(0, t - .06) ** 1.5 / .94 ** 1.5) * 1. + (.05 if t < .1 else 0)
                for j in range(W_): e = j / (W_ - 1) * 2 - 1; P.append((u + e * w * (.40 + .16 * t), max(y, .06), z_ + .35 * (1 - e * e))); U.append((u * .37 + e * w * .22, t * H * .16)); C.append((.35 + .5 * t, 1 - e * e, 0.)); N_.append((e * .3, .35, 1.))
            N_ = f3(N_); N_ /= np.linalg.norm(N_, axis=1, keepdims=True); add('su', 9, P, N_, U, C, [v for i in range(n) for j in range(W_ - 1) for v in ((i + 1) * W_ + j, (i + 1) * W_ + j + 1, i * W_ + j + 1, (i + 1) * W_ + j, i * W_ + j + 1, i * W_ + j)])
        for j in range(26 if buz else 0):   # buz sütunları
            u = -4.4 + j * .352; h0 = H * Y5(.86, .97); z_ = .6 + Y5(-.3, .5); m = Y5(.15, .5) if j % 5 == 2 else 0.; r_ = Y5(.28, .55); k_ = Y5(.85, 1.1); lathe('kar', u, z_ + 1., [(h0, 0), (h0 - .3, r_ * .8), (H * .5, r_), (max(m * H, 0), .02 if m else r_ * 1.35)], (.78 * k_, 1.02 * k_, 1.25 * k_), n=8)
        if buz: solid(-4.6, 0, .4, 4.6, H * .8, 2.2)
    STIL[0] = ''
for q in SEL: selale(*q)
def su_yuzu(g, dus=None):
    """Göl yüzü: bilek boyu; kıyıda sığ ve açık renk, şelalenin düştüğü yerde köpüklü."""
    n = 40; F_ = (0., .35, .62, .82, .94, 1.05); P, U, C = [], [], []
    for f in F_:
        for j in range(n + 1):
            a = 2 * math.pi * (j % n) / n; q = gol_r(g, a) * f; x, z = g[0] + q * math.cos(a), g[1] + q * math.sin(a); P.append((x, .10, z)); U.append((x / 5, z / 5)); d = 99 if dus is None else math.hypot(x - dus[0], z - dus[1]); C.append((.42 + .6 * float(sm(.5, 1., f)), max(0., 1.15 - d / 5.5), 1.))
    ADD1('su', 6, P, (0, 1, 0), U, C, [v for i in range(len(F_) - 1) for j in range(n) for v in (i * (n + 1) + j, i * (n + 1) + j + 1, (i + 1) * (n + 1) + j + 1, i * (n + 1) + j, (i + 1) * (n + 1) + j + 1, (i + 1) * (n + 1) + j)])
su_yuzu(GOL[0], on_(SEL[0], 3.2)); su_yuzu(GOL[1], on_(SEL[1], 3.2)); su_yuzu(GOL[2])
for w, L in DERE:
    d = np.gradient(L, axis=0); d /= np.linalg.norm(d, axis=1, keepdims=True); nn = np.stack([-d[:, 1], d[:, 0]], 1); P = [(L[i, 0] + nn[i, 0] * o * (w + .25), .098, L[i, 1] + nn[i, 1] * o * (w + .25)) for i in range(len(L)) for o in (-1, 0, 1)]; ADD1('su', 6, P, (0, 1, 0), [(p[0] / 5, p[2] / 5) for p in P], [(1. if j % 3 != 1 else .7, .35 if j % 3 != 1 else .1, 1.) for j in range(len(P))], [v for i in range(len(L) - 1) for o in (0, 1) for v in (i * 3 + o, i * 3 + 3 + o, i * 3 + 4 + o, i * 3 + o, i * 3 + 4 + o, i * 3 + 1 + o)][::1])
for g in GOL:   # kıyı taşları
    for j in range(int(g[2] * 1.7)): a = Y5(0, 6.283); q = gol_r(g, a) + Y5(-.3, .9); x, z = g[0] + q * math.cos(a), g[1] + q * math.sin(a); (golu(f3([(x, z)]))[0] > -.8 and asf(f3([(x, z)]))[0] > 1.5) and kaya(x, z, Y5(.35, .8), Y5(.25, .6), kati=False, L=1)
for q in HAC:   # topluluklar yola binmesin
    P = f3([(a, b) for a in np.linspace(q[0], q[2], 9) for b in np.linspace(q[1], q[3], 9)])
    if asf(P).min() < .3 or (np.hypot(*(P - CX).T) - kiyi(aci(P))).max() > -1.5: print('YOLDA/KIYIDA', [round(v, 1) for v in q], round(float(asf(P).min()), 1), round(float((np.hypot(*(P - CX).T) - kiyi(aci(P))).max()), 1))
# ---------------- ŞEHİR, KASABA VE KÖYLER: yol boyunca evler ----------------
Y_ = lambda n, t0, t1, tur, ara=20, arka=4.6, taraf=(-1, 1): boyunca(YI[n], t0, YOLB[YI[n]] + t1 if t1 <= 0 else t1, tur, ara, arka, taraf)
Y_('sok1', 12, -8, [apartman, blok, apartman], 36, 3.4); Y_('sok2', 12, -8, [apartman, blok2, apartman], 38, 3.4, (1,)); Y_('sehir', 206, 400, [apartman, blok, apartman, apartman], 34, 3.4)
for n in ('cad1', 'cad3'): Y_(n, 28, -26, [apartman, ev2, blok2], 42, 3.4)
Y_('cad2', 28, 290, [blok, apartman, ev2], 42, 3.4)
Y_('bati_dogu', 494, 552, [ev2, ev1, ev3], 24); Y_('bati_dogu', 612, 700, [apartman, ev2, ev1, ev3], 25); Y_('kuzey_guney', 486, 556, [ev1, apartman, ev3], 25); Y_('kuzey_guney', 614, 690, [ev2, ev1, ev3], 25)   # kasaba
for n in ('kasaba1', 'kasaba2', 'kasaba3', 'kasaba4'): Y_(n, 40, -30, [ev1, ev2, kulube, ev3], 74)
Y_('kar_koyu', 24, -20, [ev2, ev1, kulube, ev3], 46); Y_('kar_yolu', 60, 330, [kulube, ev1, kulube, ev2], 120); Y_('kar_yolu', 420, -30, [ev1, kulube, ev3], 110)
Y_('col_koyu', 20, -20, [ev1, ev2, ev3], 40); Y_('col_yolu', 60, -40, [ev1, ev2, ev3], 116); Y_('us_yolu', 60, -60, [ev3, ev1], 130)
Y_('orman_koyu', 24, -20, [ev1, ev2, ev3], 46); Y_('ova', 40, -40, [ev2, kulube, ev1, ev3], 124); Y_('fabrika', 60, -40, [ev1, ev3], 90); Y_('sahil', 60, -40, [ev2, ev1, ev3], 62)
Y_('bati_dogu', 40, 380, [ev1, kulube, ev3], 124); Y_('bati_dogu', 800, -60, [ev2, ev1, kulube], 104); Y_('kuzey_guney', 40, 380, [kulube, ev2, ev1], 116); Y_('kuzey_guney', 760, -40, [ev1, ev3, ev2], 116)
# ---------------- ORMAN VE GÖL KULÜBELERİ ----------------
for x, z, k in ((404, 330, 1), (536, 330, 3), (404, 452, 1), (540, 448, 3), (470, 476, 2), (360, 470, 0), (300, 420, 1), (420, 170, 0), (300, 330, 2), (90, 400, 0), (560, 100, 1), (330, 80, 0), (400, 924, 2), (300, 850, 0), (296, 920, 1), (480, 880, 3), (250, 860, 1), (380, 740, 0), (300, 740, 2), (90, 760, 0), (130, 1010, 1), (330, 1080, 0), (520, 1010, 2), (560, 860, 3), (700, 120, 0), (780, 160, 3), (720, 420, 1), (860, 540, 0), (1040, 480, 2), (1000, 580, 0), (720, 230, 2), (600, 1180, 1), (470, 1190, 0), (150, 1090, 2)): koy(kulube, x, z, k) or print('kulube sigmadi', x, z)
for x, z, k in ((1150, 720, 1), (900, 790, 0), (1000, 800, 2), (800, 780, 3), (720, 1010, 0), (900, 1130, 1), (1210, 960, 2), (1000, 860, 0), (860, 1000, 1), (930, 990, 0), (740, 1190, 0)): koy((ev1, ev3)[int(x) % 3 == 0], x, z, k) or print('col evi sigmadi', x, z)
# ---------------- TARLALAR ----------------
def tarla(x0, z0, x1, z1, ot='ot1'):
    alan(x0, z0, x1, z1); cit([(x0 - .6, z0 - 1), (x1 + .6, z0 - 1)]); cit([(x0 - .6, z1 + 1), (x0 + (x1 - x0) * .6, z1 + 1)])
    for z in np.arange(z0 + .5, z1, 2.):
        for s_ in (-1, 1): dq(GP, (x0, 0, z + s_ * .42), (x1, 0, z + s_ * .42), (x1, .13, z), (x0, .13, z), (0, .9, s_ * .4), (.44, .355, .28))
        for x in np.arange(x0 + .3, x1, .8): a = Y6(0, 3.14); k = Y6(.8, 1.1); [kart(ot, (x + Y6(-.1, .1), z), yon5(q), .8, .0, .5, (0, 1, 0), k * 1.1, k * .7, 8) for q in (a, a + 1.57)]
def tarla_(x, z, w, d):
    if bos_yer((x, z, x + w, z + d)) and asf(f3([(x + a * w, z + b * d) for a in np.linspace(0, 1, 7) for b in np.linspace(0, 1, 7)])).min() > 2.5: tarla(float(x), float(z), float(x + w), float(z + d))
    else: print('tarla sigmadi', x, z)
for q in ((120, 930, 20, 14), (50, 860, 22, 16), (130, 780, 20, 16), (230, 800, 20, 16), (244, 940, 18, 14), (60, 720, 22, 14), (110, 700, 20, 14), (560, 720, 18, 16), (470, 780, 20, 14), (560, 820, 22, 16), (590, 900, 18, 14), (460, 920, 22, 14), (330, 1030, 20, 14), (180, 1020, 20, 16), (480, 1140, 20, 16), (700, 560, 18, 14), (1000, 700 - 20, 20, 14), (860, 670, 20, 14)): tarla_(*q)
# ---------------- HARABE, KAYALIK, DÜŞEN KONTEYNER ----------------
def harabe(x, z, k):
    with yer(x, z, k):
        yikik(-5., -5., 5., -5., [2.8, 2.8, 2.6, 2.2, 1.4, .8, 0, 0, 0, .9, 1.6, 2.4, 2.8, 2.8]); yikik(-5., -4.8, -5., 4.2, [2.8, 2.4, 1.2, 0, 0, 0, 1., 1.8, 2.2, 2.6, 2.6]); yikik(5., -4.8, 5., 5.4, [2.8, 2.8, 2.2, 1.2, .9, 0, 0, 0, 1., 1.1, 1.9, 2.5, 2.8]); yikik(-5., 5.6, 5., 5.6, [0, 0, 1.2, 1.9, 2.6, 2.6, 1.5, 0, 0, 0, 1.1, 2.1, 2.8]); yikik(0., -2., 0., 2.6, [1.1, 1.9, 2.3, 1.7, 1., .9]); [moloz(a, b) for a, b in ((-2.6, -4), (1.8, .2), (4., 1.8), (-2.8, 4.2))]
        L_((-3., 0., 1.), (2.6, 0., -2.6), (2.4, 0., 3.4), t=0)
    alan(x - 6, z - 6, x + 6, z + 6)
for x, z, k in ((560, 440, 0), (720, 380, 1), (400, 1110, 2), (820, 740, 3), (690, 880, 1), (900, 960, 0), (1080, 920, 2), (90, 560, 1), (280, 560, 0), (1000, 1010, 2), (740, 1010 + 40, 3), (1180, 560, 1), (370, 690, 0), (560, 1030, 2)):
    STIL[0] = (lambda q: 'kar' if q[0] > .5 else 'col' if q[1] > .5 else '')(iklim(f3([(x, z)]))[0]); harabe(x, z, k) if bos_yer((x - 6, z - 6, x + 6, z + 6)) and asf(f3([(x + a, z + b) for a in (-5, 0, 5) for b in (-5, 0, 5)])).min() > 1. else print('harabe sigmadi', x, z)
STIL[0] = 'kar'; verici(380., 112.); alan(377, 109.6, 383, 114.4)
with bolge(221.8, 125.2, 392, 126): dep(218.6, 122., 225., 128.4, 2.8, [('s', 221.8, 1.8), ('w', 124.6, 1.6)], (188, 186, 178), (.36, .36, .34), PC, 'x', None, .2, 2, 4)
STIL[0] = ''
KTL = {}; KTN = [0, 0]
def dolu(x, z, d=.1):   # kutular 8 m'lik karelere dağıtılır: tek tek hepsine bakılmaz
    for L, w in ((SOL, 0), (BOX, 1)):
        for b in L[KTN[w]:]:
            if b[1] < .5 and b[3] - b[0] < 100: [KTL.setdefault((i, j), []).append(b) for i in range(int(b[0] - 2) // 8, int(b[3] + 2) // 8 + 1) for j in range(int(b[2] - 2) // 8, int(b[5] + 2) // 8 + 1)]
        KTN[w] = len(L)
    return any(b[0] - d < x < b[3] + d and b[2] - d < z < b[5] + d for b in KTL.get((int(x) // 8, int(z) // 8), ()))
PATP = lambda p: oku_(ZP, p)
def uygun(x, z, r, yol=1.2): p = f3([(x, z)]); return golu(p)[0] > r + .4 and golu(p, BUZ, False)[0] > r + .4 and bos_yer((x - r, z - r, x + r, z + r), .6) and asf(p)[0] > r + yol and PATP(p)[0] > r + 1. and math.hypot(x - CX, z - CZ) < float(kiyi(math.atan2(z - CZ, x - CX))) - 5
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
# karlı çam: aynı fotoğraf dallarının üstüne kar serpilmiş küçük atlas (yaprak_kar.png)
ka_ = np.asarray(Image.open(A + '/tex/yaprak5.png')).astype(float); KA_ = np.zeros((1024, 1024, 4)); KU = {}; kn = gurultu(1024, 7, 34, 91)
for n, (ax, ay, aw, ah), (bx, by, bw, bh) in (('cam0', (0, 0, 512, 768), (0, 0, 512, 640)), ('cam1', (512, 0, 512, 768), (512, 0, 512, 640)), ('camdal0', (1024, 512, 512, 384), (0, 640, 512, 384)), ('camdal1', (1536, 512, 512, 384), (512, 640, 512, 384))):
    q = np.asarray(Image.fromarray(ka_[ay:ay + ah, ax:ax + aw].astype('u1')).resize((bw, bh), Image.LANCZOS)).astype(float); s = kn[by:by + bh, bx:bx + bw]; l = q[..., :3].mean(2); m = sm(-.15, .55, s + .012 * (l - np.median(l[q[..., 3] > 120])))[..., None] * .92; q[..., :3] = q[..., :3] * .85 * (1 - m) + f3((196, 206, 220)) * (.86 + .1 * s[..., None].clip(-1, 1)) * m; KA_[by:by + bh, bx:bx + bw] = q; KU[n] = ((ax / 2048, ay / 2048, aw / 2048, ah / 2048), (bx / 1024, by / 1024, bw / 1024, bh / 1024))
Image.fromarray(KA_.clip(0, 255).astype('u1')).save(A + '/tex/yaprak_kar.png', optimize=True)
def KCAM(x, z, h=None):
    """Karlı çam: çamın kartları karlı atlasa çevrilir."""
    global add
    e_ = add
    def cev(t, fl, *q):
        if t == 'yaprak5':
            U = f3(q[2]).reshape(-1, 2); m = U.mean(0); a, b = next(v for v in KU.values() if v[0][0] <= m[0] <= v[0][0] + v[0][2] and v[0][1] <= m[1] <= v[0][1] + v[0][3]); U = (U - a[:2]) / a[2:] * b[2:] + b[:2]; t = 'yaprak_kar'; q = (q[0], q[1], U, *q[3:])
        e_(t, fl, *q)
    add = cev; CAM(x, z) if h is None else iki_hal(cam5, x, z, h, seyrek=9); add = e_
KAY = lambda x, z: kaya(x, z, Y5(1., 2.2), Y5(1.2, 2.5))
def bolgede(n, fn, r, ara, sart, kenar=30.):   # haritanın her yerine, yalnız şartın tuttuğu bölgeye
    K_ = {}; k = 0; S_ = r5.uniform(kenar, W - kenar, (n * 26, 2)); ik = iklim(S_); S_ = S_[sart(ik, S_)]
    for x, z in S_:
        if k >= n: break
        i, j = int(x // ara), int(z // ara)
        if any((x - u) ** 2 + (z - v) ** 2 < ara * ara for a in (-1, 0, 1) for b in (-1, 0, 1) for u, v in K_.get((i + a, j + b), ())) or not uygun(x, z, r) or dolu(x, z, r): continue
        K_.setdefault((i, j), []).append((x, z)); fn(float(x), float(z)); k += 1
    if k < n * .8: print('bolgede az', fn, k, n)
karda = lambda k, p: k[:, 0] > .6; colde = lambda k, p: k[:, 1] > .75; sehirde = lambda p: (p[:, 0] > 800) & (p[:, 1] < 440)
yesilde = lambda k, p: (k[:, 0] < .25) & (k[:, 1] < .2) & ~sehirde(p); orta_ = lambda k, p: (k[:, 0] < .25) & (k[:, 1] < .2) & sehirde(p)
def kaktus(x, z):   # kollu kaktüs
    h = Y5(1.9, 3.3); g = Y5(.8, 1.1); c = (.95 * g, 1.1 * g, .8 * g); tube('esya', [(x, -.1, z), (x, h * .6, z), (x, h * .97, z), (x, h, z)], .17, c, 8, .10, uv=SWU['yesil']); a = Y5(0, 6.283); solid(x - .16, 0, z - .16, x + .16, h, z + .16)
    for s in (1, -1) if h > 2.4 else (1,): y = h * Y5(.3, .5); d = f3((math.cos(a), 0, math.sin(a))) * s; o = f3((x, y, z)); tube('esya', [o, o + d * .42 + (0, .04, 0), o + d * .52 + (0, .2, 0), o + d * .54 + (0, h * Y5(.25, .4), 0)], .11, c, 7, .075, uv=SWU['yesil'])
def kuru(x, z):   # kuru çalı: ters duran sarı ot öbeği
    g = Y6(1.0, 1.3); o = Y6(0, 3.14); w = Y6(1.2, 2.); h = w * AT5['ot2']['h'] / AT5['ot2']['w'] * 1.3; [kart('ot2', (x, z), yon5(o + i * 1.047), w, -.04, h, (0, 1, 0), g, g * .7, ters=i == 1) for i in range(3)]
def tepe(x, z):   # çölün kızıl kaya öbeği
    STIL[0] = 'col'; n = int(r5.integers(3, 6)); kaya(x, z, Y5(3.4, 5.2), Y5(4.5, 9.), L=1)
    for _ in range(n): a, q = Y5(0, 6.283), Y5(3.2, 6.); kaya(x + q * math.cos(a), z + q * math.sin(a), Y5(1.4, 3.), Y5(1.4, 4.5), L=1)
    STIL[0] = ''
def buzul(x, z): STIL[0] = 'kar'; kaya(x, z, Y5(2.6, 4.2), Y5(3., 6.5), L=1); kaya(x + Y5(-4, 4), z + Y5(2.5, 4), Y5(1.4, 2.4), Y5(1.4, 3.), L=1); STIL[0] = ''
def yigin6(x, z): STIL[0] = 'kar'; r_ = Y5(1.2, 2.2); tumsek(x, z, r_, r_ * Y5(.42, .6), True); STIL[0] = ''
KC = (1.2, 1.24, 1.3)
for x, z, R_, n in ((410, 540, 60, 90), (520, 190, 50, 50), (300, 420, 46, 60), (90, 380, 40, 44), (420, 100, 44, 44), (240, 200, 40, 26), (130, 610, 46, 44), (540, 500, 40, 40), (390, 300, 34, 26)): serp(x, z, R_, n, KCAM, .5, 4.2)
for x, z, R_, n in ((300, 860, 54, 70), (440, 780, 40, 44), (120, 1010, 50, 54), (330, 1090, 50, 40), (560, 1190, 40, 34), (380, 740, 44, 46), (250, 720, 34, 26), (560, 860, 36, 32), (730, 160, 44, 40), (720, 450, 44, 44), (890, 560, 50, 44), (1040, 500, 36, 30), (1180, 500, 24, 14), (470, 1010, 30, 18)): serp(x, z, R_, n, CAM, .5, 4.2)
bolgede(230, KCAM, .6, 13., karda); bolgede(330, AGC, .6, 12., yesilde); bolgede(70, CAM, .6, 16., yesilde); bolgede(70, AGC, .6, 9., orta_, 60.)
gec_k = lambda k, p: (k[:, 0] > .12) & (k[:, 0] <= .62) & ~sehirde(p); gec_c = lambda k, p: (k[:, 1] > .12) & (k[:, 1] <= .76)
bolgede(70, lambda x, z: (KCAM if r5.random() < .12 + .9 * iklim(f3([(x, z)]))[0, 0] else CAM)(x, z), .6, 11., gec_k); bolgede(26, AGC, .6, 13., lambda k, p: gec_k(k, p) & (k[:, 0] < .4)); bolgede(22, KAY, 1.6, 15., gec_k); bolgede(12, yigin6, 1.8, 18., lambda k, p: gec_k(k, p) & (k[:, 0] > .35))
bolgede(24, AGC, .6, 16., lambda k, p: gec_c(k, p) & (k[:, 1] < .45)); bolgede(130, kuru, .5, 6., gec_c); bolgede(26, KAY, 1.6, 14., gec_c); bolgede(60, lambda x, z: cali(x, z, Y5(.35, .6)), .5, 5., gec_c)
bolgede(90, kaktus, .5, 13., colde); bolgede(280, kuru, .5, 7., colde); bolgede(19, tepe, 6.5, 60., colde, 60.); bolgede(80, KAY, 1.6, 15., colde); bolgede(26, buzul, 5., 40., karda, 50.); bolgede(60, KAY, 1.6, 15., karda); bolgede(34, yigin6, 1.8, 20., karda); bolgede(100, KAY, 1.6, 15., yesilde)
bolgede(520, lambda x, z: cali(x, z, Y5(.4, .7)), .5, 4., yesilde)
for i in range(150):   # kumsaldaki kayalar
    a = i / 150 * 6.283 + Y5(-.02, .02); q = float(kiyi(a)) - Y5(1., 5.); x, z = CX + q * math.cos(a), CZ + q * math.sin(a)
    if not (x > 1150 and 270 < z < 420) and not (abs(z - CZ) < 16 and x > CX): kaya(x, z, Y5(.8, 1.9), Y5(.7, 1.8), L=1)
# açıkta siper: kasalar, taş duvar, balya, variller
hep = lambda k, p: np.ones(len(p), bool); bolgede(100, lambda x, z: SD(x - .9, z - .6, 1, 1, 1, bool(r5.random() < .5)), 1.4, 34., hep); bolgede(74, lambda x, z: wall(x - 2, z, x + 2, z, h=1.05, tex=PK, col=(200, 192, 180)) if r5.random() < .5 else wall(x, z - 2, x, z + 2, h=1.05, tex=PK, col=(200, 192, 180)), 2.4, 38., hep); bolgede(34, lambda x, z: barrel((x, z), (x + .7, z + .2)), 1.2, 40., hep); bolgede(40, lambda x, z: saman(x, z, int(r5.integers(2))), 1.2, 22., yesilde)
bolgede(26, lambda x, z: torba(x - 1.5, z, 3.1, 6, False) if r5.random() < .5 else torba(x, z - 1.5, 3.1, 6, True), 2., 50., lambda k, p: (k[:, 1] > .7) | (k[:, 0] > .7))
for x, z, k in ((452, 380, 0), (488, 412, 1)): SD(x, z, 2 - k, 1, 1); DEPL.append((x - 1.4, .02, z + .5, 1))   # buzun üstünde kasalar
for x, z in ((840, 806), (1050, 1010), (700, 700), (1096, 540), (180, 420), (590, 220)): bos_yer((x - 4, z - 2, x + 4, z + 2)) and asf(f3([(x, z)]))[0] > 5 and (kont(x - 3, z - 1.2, RENK[int(r5.integers(len(RENK)))]), alan(x - 3.5, z - 1.7, x + 3.6, z + 1.8))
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
k_ = 0   # 28 araç, hepsi savaş aracı (5 buggy, 6 askeri cip, 4 motosiklet); boyası bölgeye göre (0 haki, 1 kum, 2 beyaz, 3 koyu gri, 4 pas; +10 üstü açık cip)
top_ = sum(YOLB); ara_ = top_ / 28.; u_ = ara_ * .5; bas_ = 0.
for i, b_ in enumerate(YOLB):
    while u_ < bas_ + b_:
        s_u = min(max(u_ - bas_, 14.), b_ - 14.); u_ += ara_
        if AG[i] > 8: continue
        tur = (6, 5, 4, 6, 6, 5, 6, 5, 5, 4, 6, 5, 6, 4)[k_ % 14]; acik = k_ % 14 in (3, 12); k_ += 1; n0 = len(ARAC); o = 1.6 if AG[i] > 3 else 1.2 if AG[i] > 2.5 else .9; arac(tur, i, float(s_u), (o + (.5 if tur == 4 else 0)) * (1 if k_ % 2 else -1))
        if len(ARAC) > n0: q = iklim(f3([ARAC[-1][1:3]]))[0]; ARAC[-1] += ((2 if q[0] > .5 else 1 if q[1] > .5 else 0) + 10 * acik if tur == 6 else (3 if q[0] > .5 or k_ % 3 else 4) if tur == 5 else 0,)
    bas_ += b_
print('araclar', len(ARAC), {t: sum(q[0] == t for q in ARAC) for t in range(7)})
# ---------------- ot, çiçek, çakıl ----------------
IZ = np.zeros((2560, 2560), bool)   # yarım metrelik doluluk
for b in SOL + [q[:6] for q in BOX]:
    if b[1] < .5 and b[3] - b[0] < 100: IZ[int(max(0, b[2] - .05) * 2):int(b[5] * 2 + 1), int(max(0, b[0] - .05) * 2):int(b[3] * 2 + 1)] = True
for a, b, c, d in ODA: IZ[int(b * 2):int(d * 2 + 1), int(a * 2):int(c * 2 + 1)] = True
def otlar(x, z, h, k, sari, orx=0., orz=0.):
    """Ot tutamları topluca: her biri iki çapraz fotoğraf kartı. (köşeler, sıralar) döner."""
    n = len(x); T5 = ['ot0', 'ot0', 'ot1', 'ot3', 'ot4', 'ot2']; ti = np.where(r6.random(n) < sari * .8, 5, r6.integers(5, size=n)); uv = f3([AT5[t]['uv'] for t in T5])[ti]; or_ = f3([AT5[t]['h'] / AT5[t]['w'] for t in T5])[ti]; dl = f3([AT5[t]['dolu'][3] for t in T5])[ti]
    w = h * r6.uniform(4., 5.2, n); hh = w * or_; o = r6.uniform(0, 3.14, n); g = k * r6.uniform(1., 1.25, n); V = []
    for i in range(2):
        a = o + i * 1.5708; s = np.stack([np.cos(a), 0 * a, np.sin(a)], 1); y0 = -.02 - hh * (1 - dl); d = np.stack([-s[:, 2], 0 * a, s[:, 0]], 1) * r6.uniform(-.06, .06, n)[:, None]; p = np.stack([x - orx, y0, z - orz], 1); up = np.stack([0 * a, hh, 0 * a], 1) + d; e = s * w[:, None] / 2
        P = np.stack([p - e, p + e, p + e + up, p - e + up], 1); u0, v0, u1, v1 = uv.T; u0, u1 = (u1, u0) if i else (u0, u1); U = np.stack([np.stack(q, 1) for q in ((u0, v1), (u1, v1), (u1, v0), (u0, v0))], 1); C = np.stack([g * .62, g * .62, g, g], 1)[..., None] * np.ones(3); V.append(np.concatenate([P, np.broadcast_to(f3((0, 1, 0)), P.shape), U, C], 2))
    V = np.stack(V, 1).reshape(-1, 11); return V, (np.arange(len(V) // 4)[:, None] * 4 + [0, 1, 2, 0, 2, 3]).ravel()
def ot_sec(X_, hep=False):
    G_ = agirlik(X_); y = lk(ns_, X_); b = lk(nb_, X_); m = y >= .20
    if not hep: m &= (G_[:, 0] <= .42) & (G_[:, 1] <= .3)
    ik = iklim(X_); m &= r6.random(len(X_)) >= np.clip(ik[:, 0] * 1.6, 0, 1); m &= r6.random(len(X_)) >= np.clip(ik[:, 1] * 1.3, 0, .955); m &= golu(X_) > .3; X, y, b = X_[m], y[m], b[m] + 3 * ik[m, 1]; return X, r6.uniform(.13, .29, len(X)) * np.where(y > .9, 1.15, 1), r6.uniform(.85, 1.1, len(X)), np.clip(b * .5, 0, 1)
# 16 m'lik kareler: içi bomboş olanlar sekiz hazır kareden birini kullanır, ötekiler kendi otunu taşır
YOG = 74000 / 312. ** 2; OTK = 8; kopya_ot = 0; ayri = []
for a in range(OTK):
    cx_, cz_ = [(600 + 16 * a, 700.)][0]; X, h, k, sr = ot_sec(r6.uniform(-8, 8, (int(YOG * 256), 2)) + (cx_, cz_), True); V, I = otlar(X[:, 0], X[:, 1], h, k, sr, cx_, cz_); SABLON[('ot', a)] = [('yaprak5', 8, V[:, :3], V[:, 3:6], V[:, 6:8], V[:, 8:11], I)]
for i in range(80):
    for j in range(80):
        gx, gz = np.meshgrid(np.arange(i * 16, i * 16 + 17, 2.), np.arange(j * 16, j * 16 + 17, 2.)); p = np.stack([gx.ravel(), gz.ravel()], 1); G_ = agirlik(p)
        ik = iklim(p)
        if ik[:, 0].min() > .7: continue
        if ik.max() < .16 and golu(p).min() > 1. and G_[:, 0].max() < .6 and G_[:, 1].max() < .3 and IZ[j * 32:j * 32 + 32, i * 32:i * 32 + 32].sum() <= 14: KOPYA.append((('ot', int(r6.integers(OTK))), i * 16. + 8, j * 16. + 8)); kopya_ot += 1; continue
        if G_[:, 1].min() > .5: continue
        ayri.append(r6.uniform(0, 16, (int(YOG * 200), 2)) + (i * 16, j * 16))
X_ = np.vstack(ayri); X_ = X_[~IZ[(X_[:, 1] * 2).astype(int), (X_[:, 0] * 2).astype(int)]]; X_ = X_[np.hypot(*(X_ - CX).T) < kiyi(aci(X_)) - 3]; G_ = agirlik(X_); X, h, k, sr = ot_sec(X_); V, I = otlar(X[:, 0], X[:, 1], h, k, sr); V = V.reshape(-1, 8, 11)
hu = (X // 16).astype(int)
for c in np.unique(hu[:, 0] * 1000 + hu[:, 1]): m = hu[:, 0] * 1000 + hu[:, 1] == c; v = V[m].reshape(-1, 11); Q.setdefault(('yaprak5', 8, int(c // 1000), int(c % 1000)), []).append((v, (np.arange(len(v) // 4)[:, None] * 4 + [0, 1, 2, 0, 2, 3]).ravel()))
for x, z in X_[((G_[:, 0] > .55) | (G_[:, 1] > .5)) & (r6.random(len(X_)) < .06)]: cakil(float(x), float(z))
for x, z in X[(sr > .5) & (r6.random(len(X)) < .10)]: cicek(float(x + Y6(-.4, .4)), float(z + Y6(-.4, .4)))
print('ot', len(X), 'hazir kare', kopya_ot, 'ayri kare', len(ayri))
SOL[:] = [b for b in SOL if b[3] > b[0] and b[5] > b[2]]
HK_ = f3([b[:6] for b in SOL] + [b[:6] for b in BOX])
def bosluk(l, r=.35): return not ((HK_[:, 0] - r < l[0]) & (l[0] < HK_[:, 3] + r) & (HK_[:, 2] - r < l[2]) & (l[2] < HK_[:, 5] + r) & (HK_[:, 1] < l[1] + .5) & (HK_[:, 4] > l[1] + .12)).any()
n0 = len(LOOT); LOOT += DEPL; kot = [l for l in LOOT if not bosluk(l, .12)]; LOOT[:] = [l for l in LOOT if bosluk(l, .12)]; print('pencere', len(PENC), 'yapi', SAY, 'kapi', len(DOOR), 'ganimet yeri', len(LOOT), 'dolu yere dusen', len(kot), 'arac', len(ARAC))
LIGHTS = [(0., -50., 0.)] * 8; INDOOR = [-9., -9., -8., -8., 0.]
ATT = [(638., 652.), (636., 656.), (644., 656.), (640., 658.), (635., 650.)]; DEF = [(642., 582.), (639., 584.), (645., 584.), (644., 685.), (648., 688.)]; SITES = [(632., 646., 648., 658.), (630., 680., 638., 688.)]
TEX[:] = [t for t in TEX if t[0] not in ('kar', 'karyol')]

# ---------------- üstten harita resmi (assets/harita/karayel_ust.jpg): sol üst haritada ve büyük haritada ----------------
from PIL import ImageFilter
n_ = 2048; s_ = n_ / W; g_ = (np.arange(n_) + .5) / s_; X_, Z_ = np.meshgrid(g_, g_); p = np.stack([X_.ravel(), Z_.ravel()], 1); w = agirlik(p); ik_ = iklim(p); go_ = golu(p); R_ = (np.hypot(p[:, 0] - CX, p[:, 1] - CZ) - kiyi(aci(p))); f_ = gurultu(n_, 3, 40, 9).ravel()[:, None]
c = f3((.375, .42, .235)) * (w[:, 2:] + .05 * f_); c = c * (1 - w[:, :1]) + f3((.56, .49, .37)) * (1 + .04 * f_) * w[:, :1]; k = sm(.30, .70, np.minimum(ik_[:, :1], 1) + .22 * f_) * (1 - .55 * w[:, :1]); c = c * (1 - .30 * sm(.03, .5, ik_[:, :1])) + f3((.62, .63, .58)) * .30 * sm(.03, .5, ik_[:, :1]); c = c * (1 - k) + f3((.86, .89, .93)) * (1 + .03 * f_) * k; k = np.clip(ik_[:, :1] - 1, 0, 1); c = c * (1 - k) + f3((.60, .77, .86)) * (1 + .05 * f_) * k; k = .6 * sm(.03, .5, ik_[:, 1:2]); c = c * (1 - k) + f3((.56, .52, .30)) * (1 + .05 * f_) * k; k = sm(.32, .68, ik_[:, 1:2] + .22 * f_) * (1 - .45 * w[:, :1]); c = c * (1 - k) + f3((.83, .69, .45)) * (1 + .045 * f_) * k; c = c * (1 - w[:, 1:2]) + f3((.80, .73, .56)) * w[:, 1:2]; k = (1 - sm(-.8, .4, go_))[:, None]; c = c * (1 - k) + f3((.25, .52, .58)) * k; d_ = np.clip(R_ / 26, 0, 1)[:, None]; su = f3((.33, .60, .62)) * (1 - d_) + f3((.10, .29, .40)) * d_; k = sm(1.2, 2.6, R_)[:, None]; c = c * (1 - k) + su * k; k = (np.abs(R_ - 2.6) < .5)[:, None] * .5; c = c * (1 - k) + k * .95
a_ = asf(p)[:, None]; k = 1 - sm(-.25, .1, a_); c = c * (1 - k) + f3((.36, .36, .37)) * k; k = ((a_ > -.35) & (a_ < -.05)) * .35; c = c * (1 - k) + k * .9
im = Image.fromarray((np.clip(c, 0, 1).reshape(n_, n_, 3) * 255).astype('u1')); gol = Image.new('L', im.size); gd = ImageDraw.Draw(gol); ds = ImageDraw.Draw(im); q_ = lambda *b: tuple(v * s_ for v in b)
AGC_ = [((b[0] + b[3]) / 2, (b[2] + b[5]) / 2, b[4]) for b in SOL if .335 < b[3] - b[0] < .345 and b[1] == 0 and 3.2 < b[4] < 7]; CTR = [(min(a, c_), min(b, d), max(a, c_), max(b, d)) for a, b, c_, d in [((q[0], q[1], q[2], q[3]) if not q[6] else (q[1], q[0], q[3], q[2])) for q in CATI]]
DUZW = [q for q in DUZ]
for q in CTR: gd.rectangle(q_(q[0] - 1.6, q[1] - 1.4, q[2] + .2, q[3] + .2), fill=120)
for x, z, h in AGC_: gd.ellipse(q_(x - 2.6, z - 2.4, x + 1.4, z + 1.6), fill=110)
for q in DUZW: gd.rectangle(q_(q[0] - 2.2, q[1] - 2., q[2] + .2, q[3] + .2), fill=125)
im.paste(Image.new('RGB', im.size, (18, 24, 20)), (0, 0), gol.filter(ImageFilter.GaussianBlur(1.6))); ds = ImageDraw.Draw(im)
for b in SOL + [q[:6] for q in BOX]:
    if b[1] < .5 and .8 < b[4] < 6 and b[3] - b[0] < 40 and (b[3] - b[0]) * (b[5] - b[2]) > .8 and not any(o[0] - .5 < b[0] and b[3] < o[2] + .5 and o[1] - .5 < b[2] and b[5] < o[3] + .5 for o in ODA): ds.rectangle(q_(b[0], b[2], b[3], b[5]), fill=(118, 116, 108), outline=(70, 70, 66))
for q, o in zip(CTR, CATI):
    al = o[6]; m = (q[0] + q[2]) / 2 if al else (q[1] + q[3]) / 2; k = Y6(.88, 1.1); c1, c2 = tuple(int(v * k) for v in (176, 98, 72)), tuple(int(v * k) for v in (138, 74, 56))
    if q[2] - q[0] > 13.6 or q[3] - q[1] > 13.6: c1, c2 = (150, 156, 160), (118, 124, 130)
    if iklim(f3([((q[0] + q[2]) / 2, (q[1] + q[3]) / 2)]))[0, 0] > .5: c1, c2 = tuple(int(v * k) for v in (226, 232, 240)), tuple(int(v * k) for v in (176, 186, 202))
    ds.rectangle(q_(q[0] - .4, q[1] - .4, *((m, q[3] + .4) if al else (q[2] + .4, m))), fill=c2); ds.rectangle(q_(*((m, q[1] - .4) if al else (q[0] - .4, m)), q[2] + .4, q[3] + .4), fill=c1)
for q in DUZW: k = Y6(.9, 1.08); c1 = tuple(int(v * k) for v in ((196, 170, 130) if iklim(f3([(q[0], q[1])]))[0, 1] > .5 else (168, 166, 162))); ds.rectangle(q_(*q), fill=c1, outline=tuple(int(v * .72) for v in c1), width=2)
for x, z, h in AGC_: r = 1.9 if h < 4.6 else 1.6; k = Y6(.8, 1.15); ds.ellipse(q_(x - r, z - r, x + r, z + r), fill=(int(52 * k), int(78 * k), int(40 * k))); kr_ = iklim(f3([(x, z)]))[0, 0] > .5; ds.ellipse(q_(x - r * .4, z - r * .7, x + r * .7, z + r * .3), fill=(200, 210, 222) if kr_ else (int(72 * k), int(100 * k), int(52 * k)))
im.filter(ImageFilter.GaussianBlur(.6)).save(A + '/harita/karayel_ust.jpg', quality=88)

# ---------------- ayağın altındaki yer (5 m kareler): '.' sert, k kar, c kum, o çimen ve toprak ----------------
g_ = (np.arange(256) + .5) * 5.; X_, Z_ = np.meshgrid(g_, g_); p = np.stack([X_.ravel(), Z_.ravel()], 1); q_k = iklim(p); q_a = agirlik(p); t_ = np.where(q_k[:, 0] > 1.5, '.', np.where((q_k[:, 0] > .5) & (q_a[:, 1] < .5), 'k', np.where((q_k[:, 1] > .5) | (q_a[:, 1] > .5), 'c', 'o'))); t_[asf(p) < .3] = '.'
for a, b, c, d in ODA: t_[(p[:, 0] > a) & (p[:, 0] < c) & (p[:, 1] > b) & (p[:, 1] < d)] = '.'
YERTUR = [''.join(t_[i * 256:i * 256 + 256]) for i in range(256)]; print('yer', {k: int((t_ == k).sum()) for k in '.kco'})
