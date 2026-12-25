# "Karayel Adası" haritasının yerleşimi (build_map2.py ... buyuk): 640 x 640 m, hayatta kalma türü. x doğu, z güney; ortası (320, 320).
# Yardımcılar Zehirli Ada'dan (map5_yerlesim.py) alınır. Evler yerel ölçüyle kurulup çevrilerek yerleştirilir: yer(x, z, k).
import re, contextlib
M5 = open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'map5_yerlesim.py'), encoding='utf8').read()
exec(M5.split('# ---------------- zemin: tek örgü')[0].replace('> 163.', '> 1e9'))
W, D = 640, 640; CX, CZ = 320., 320.
r5 = np.random.default_rng(65); r6 = np.random.default_rng(76)
def add(t, fl, *a):
    if t == 'kar': return
    if TAMPON is not None: TAMPON.append((t, 10 if ICF[0] and fl == 0 else fl, a)); return
    if fl == -1: fl = 0   # evin içinde de olsa uzaktan görünen parça
    q = f3(a[0]).reshape(-1, 3)[:, [0, 2]]
    if (q.min() < -3.5 or q.max() > 643.5) and fl not in (5, 6, 7): fl = 5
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
ASF = [egri(L) for L in ([(48, 344), (120, 332), (200, 316), (320, 320), (420, 328), (510, 312), (568, 316), (603, 311)], [(334, 48), (324, 120), (320, 200), (320, 320), (326, 410), (316, 500), (320, 535), (324, 577)],
      [(120, 332), (104, 240), (132, 160), (210, 124), (324, 120)], [(324, 120), (430, 116), (510, 160), (532, 240), (510, 312)], [(510, 312), (540, 400), (504, 490), (410, 524), (316, 500)], [(316, 500), (220, 516), (140, 480), (112, 410), (120, 332)],
      # köşelerdeki halkalar ve iç köy yolları
      [(210, 124), (190, 72), (126, 46), (72, 78), (64, 132), (132, 160)], [(430, 116), (424, 62), (480, 40), (560, 58), (574, 112), (510, 160)], [(540, 400), (590, 440), (584, 520), (530, 584), (440, 590), (410, 524)], [(140, 480), (74, 486), (50, 548), (104, 594), (190, 588), (220, 516)],
      [(320, 200), (262, 196), (216, 224), (194, 268), (200, 316)], [(430, 116), (420, 196), (446, 256), (420, 328)], [(420, 328), (434, 392), (396, 432), (326, 410)], [(112, 410), (170, 422), (236, 396), (326, 410)])]
AG = [3.2, 3.2] + [2.7] * 8 + [2.3] * 4
PAT = [egri(L, 5) for L in ([(200, 316), (228, 350), (236, 396)], [(446, 256), (490, 262), (532, 240)], [(262, 196), (256, 160), (210, 124)], [(396, 432), (404, 480), (410, 524)], [(104, 240), (64, 238), (62, 200)], [(170, 422), (178, 462), (140, 480)], [(532, 240), (562, 222), (580, 214)], [(170, 422), (206, 470), (220, 516)], [(510, 160), (470, 190), (420, 196)])]
ALAN = [(320, 332, 9), (598, 310, 24), (492, 108, 22), (322, 566, 20), (172, 446, 14), (240, 262, 10), (386, 484, 9), (458, 236, 9), (556, 556, 9), (62, 238, 20), (580, 214, 16), (540, 500, 12)]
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
KY = 300.
kare = lambda a, r=KY: r / (np.abs(np.cos(a)) ** 5 + np.abs(np.sin(a)) ** 5) ** .2   # köşeleri yuvarlak kare: Game.kt shore ile aynı
def kiyi(a):
    a = np.asarray(a, float); k = kare(a) + 6.5 + 2.6 * np.sin(4 * a + .7) + 2.2 * np.sin(7 * a + 2.3) + 1.4 * np.sin(11 * a + .4) + .9 * np.sin(19 * a + 1.3) + .5 * np.sin(37 * a + 2.)
    d = np.angle(np.exp(1j * a)); w = np.exp(-(d / .075) ** 2); k = k * (1 - w) + 302.2 * w; return np.maximum(k, kare(a) + 2.2)
aci = lambda p: np.arctan2(p[:, 1] - CZ, p[:, 0] - CX)
def agirlik(p):
    p = f3(p); r = np.hypot(p[:, 0] - CX, p[:, 1] - CZ); t = 1 - sm(-.4, 2.2, asf(p) + .5 * lk(ns_, p))
    t = np.maximum(t, 1 - sm(.9, 2.6, oku_(ZP, p) + .4 * lk(ns_, p)))
    for x, z, q in ALAN: t = np.maximum(t, .92 * (1 - sm(q * .55, q * 1.15, np.hypot(p[:, 0] - x, p[:, 1] - z) + 1.8 * lk(nb_, p))))
    t = np.maximum(t, .55 * (lk(nb_, p) > 1.35)); K_ = kiyi(aci(p)); k = sm(K_ - 10.5, K_ - 5., r + 1.5 * lk(nb_, p)); g = .86 + .10 * lk(nb_, p) + .05 * lk(ns_, p); return np.stack([np.clip(t, 0, 1), k, np.clip(g, .55, 1.25)], 1)
zy = lambda p: -2.8 * sm(-1.4, 12, np.hypot(p[:, 0] - CX, p[:, 1] - CZ) - kiyi(aci(p))) - .07 * (1 - sm(-.9, .5, asf(p)))
st = 2.
for ci in range(-16, 336, 16):
    for cj in range(-16, 336, 16):
        G_ = np.arange(17); gx, gz = np.meshgrid((ci + G_) * st, (cj + G_) * st); p = np.stack([gx.ravel(), gz.ravel()], 1); r = np.hypot(p[:, 0] - CX, p[:, 1] - CZ) - kiyi(aci(p)); I = []
        for b in range(16):
            for a in range(16):
                k = b * 17 + a; q = [k, k + 17, k + 18, k + 1]
                if min(r[v] for v in q) < 12: I += [q[0], q[1], q[2], q[0], q[2], q[3]] if (a + b) % 2 else [q[0], q[1], q[3], q[1], q[2], q[3]]
        if I: y = zy(p); e = .5; N_ = np.stack([zy(p - (e, 0)) - zy(p + (e, 0)), np.full(len(p), 2 * e), zy(p - (0, e)) - zy(p + (0, e))], 1); N_ /= np.linalg.norm(N_, axis=1, keepdims=True); ADD1('zemin5', 7, np.stack([p[:, 0], y, p[:, 1]], 1), N_, p / 4., agirlik(p), I)
# uzak zemin (bayrak 25): 128 m'lik kare tek parça, 4 m aralıklı
for ci in range(-16, 336, 64):
    for cj in range(-16, 336, 64):
        nx, nz = (min(64, 336 - q) // 2 for q in (ci, cj)); gx, gz = np.meshgrid((ci + np.arange(nx + 1) * 2) * st, (cj + np.arange(nz + 1) * 2) * st); p = np.stack([gx.ravel(), gz.ravel()], 1); r = np.hypot(p[:, 0] - CX, p[:, 1] - CZ) - kiyi(aci(p)); I = []; g = nx + 1
        for b in range(nz):
            for a in range(nx):
                k = b * g + a; q = [k, k + g, k + g + 1, k + 1]
                if min(r[v] for v in q) < 12: I += [q[0], q[1], q[2], q[0], q[2], q[3]] if (a + b) % 2 else [q[0], q[1], q[3], q[1], q[2], q[3]]
        if I: y = zy(p); e = 1.; N_ = np.stack([zy(p - (e, 0)) - zy(p + (e, 0)), np.full(len(p), 2 * e), zy(p - (0, e)) - zy(p + (0, e))], 1); N_ /= np.linalg.norm(N_, axis=1, keepdims=True); ADD1('zemin5', 25, np.stack([p[:, 0], y, p[:, 1]], 1), N_, p / 4., agirlik(p), I)
solid(0, -.15, 0, W, 0., D)
for i, (L, g) in enumerate(zip(ASF, AG)):   # asfalt şerit, kenar çizgisi, orta kesik çizgi
    s = np.r_[0, np.cumsum(np.linalg.norm(np.diff(L, axis=0), axis=1))]; T_ = np.arange(0, s[-1], 2.); C_ = np.stack([np.interp(T_, s, L[:, k]) for k in (0, 1)], 1); d = np.gradient(C_, axis=0); d /= np.linalg.norm(d, axis=1, keepdims=True); nn = np.stack([-d[:, 1], d[:, 0]], 1); y = .03 + i * .004
    ot = np.min([uzak(C_, M) - h for j, (M, h) in enumerate(zip(ASF, AG)) if j != i], 0); sar = lambda j, c0, c1, yy: [(C_[j, 0] + nn[j, 0] * o, yy, C_[j, 1] + nn[j, 1] * o) for o in (c0, c1)]
    for j in range(len(C_) - 1):
        k0, k1 = (.92 + .10 * float(lk(nb_, C_[[q]])[0]) for q in (j, j + 1)); P = sar(j, -g, 0, y) + sar(j, g, g, y)[:1] + sar(j + 1, -g, 0, y) + sar(j + 1, g, g, y)[:1]; U = [(o / 5. + .5, T_[q] / 5.) for q in (j, j + 1) for o in (-g, 0, g)]; c = [(.62 * k0,) * 3, (.86 * k0,) * 3, (.62 * k0,) * 3, (.62 * k1,) * 3, (.86 * k1,) * 3, (.62 * k1,) * 3]; add(AS, 0, P, (0, 1, 0), U, c, [0, 3, 1, 1, 3, 4, 1, 4, 2, 2, 4, 5])
        if min(ot[j], ot[j + 1]) > .4 and g > 2.5:
            for a, b in ((-g + .22, -g + .32), (g - .32, g - .22)) + (((-.06, .06),) if j % 3 != 2 and i < 2 else ()): p = sar(j, a, b, y + .012) + sar(j + 1, a, b, y + .012); add('esya', 10, p, (0, 1, 0), [SWU['beyaz']] * 4, (.66, .66, .62), [0, 2, 1, 1, 2, 3])
# deniz ve çevredeki adacıklar
OF = [-5., -1.6, -.4, .6, 1.8, 3.6, 6.5, 11., 18., 30., 50., 90., 170., 330., 620., 900.]; na = 300; P, U, C, I = [], [], [], []
for i, o in enumerate(OF):
    for j in range(na + 1): a = 2 * math.pi * (j % na) / na; w = float(sm(0, 90, o)); q = (float(kiyi(a)) + 4.6) * (1 - w) + 370 * w + o; x, z = CX + q * math.cos(a), CZ + q * math.sin(a); P.append((x, -1.1, z)); U.append((x / 9, z / 9)); C.append((math.exp(-max(0, o) / 13.), max(0., 1 - max(0., o) / 4.), 1.)); I += [i * (na + 1) + j + e for e in (-na - 1, 1, 0, -na - 1, -na, 1)] if i and j < na else []
ADD1('su', 6, P, (0, 1, 0), U, C, I)
exec(M5[M5.index('for ax, az, R_, H_ in'):M5.index('# ---------------- yapılar')].replace('((-300, -160, 120, 62), (420, -260, 170, 90), (520, 330, 130, 48), (-180, 470, 150, 70), (90, -420, 90, 34), (-420, 180, 100, 40))', '((-520, -300, 220, 112), (1010, -420, 300, 150), (1230, 760, 230, 86), (-330, 1110, 260, 120), (300, -640, 170, 62), (-700, 470, 180, 70))').replace('(1 + .30 *', '(1 + min(1., 3 * f) * (.30 *').replace('- 6 * f)))', '- 6 * f))))'))   # doruk tek nokta olsun

# ---------------- yapı yardımcıları (kapısı kendi açılan evler) ----------------
s_ = M5[M5.index('# ---------------- yapılar'):M5.index('# ---------------- KÖY (orta)')]
YB = 0.
a_ = "if t == 'k': dc_(TH, v + .1, v + 1.3, .06, y1, .085, (.66, .52, .42)); [dc_('koyu', v + .1, v + 1.2, yy, yy + .06, .105) for yy in (.45, 1.75)]; "; assert a_ in s_; s_ = s_.replace(a_, "if t == 'k': DOOR.append((((p0 + p1) / 2, m) if al else (m, (p0 + p1) / 2)) + (1 if al else 0, w, y1, KPN[0])); ")
for a_, b_ in (("dc_(PK, q, u, 0, .48, .06, (.86, .84, .80)) if u - q > .05 else None", "dc_(PK, q, u, 0, .48, .06, (.86, .84, .80)) if u - q > .05 and not YB else None"), ("                dc_(PK, u, v, 0, .48, .06, (.86, .84, .80))\n", "                None if YB else dc_(PK, u, v, 0, .48, .06, (.86, .84, .80))\n")): assert a_ in s_, a_; s_ = s_.replace(a_, b_)
a_ = "            if t == 'p': cb('krem', u - .1, v + .1, y0 - .05, y0, .09)\n"; assert a_ in s_; s_ = s_.replace(a_, a_ + "            if t == 'p': PENC.append((((p0 + p1) / 2, m) if al else (m, (p0 + p1) / 2)) + (1 if al else 0, w, y0 + YB))\n")
DOOR = []; PENC = []; KPN = [0]; LOOT = []; ARAC = []; exec(s_)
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
HI, UK, T1K = 3.5, 3.2, 3.65   # oda yüksekliği, üst kat, üst katın tabanı
def govde6(w, d, h, kapi, pen, c, yon='x', g=.5, tex=GP, ust=(), baca=True):
    i = EVN[0]; EVN[0] += 1; KPN[0] = i % 5; x0, z0, x1, z1 = -w / 2, -d / 2, w / 2, d / 2; ODA.append((x0, z0, x1, z1)); et = KPR[i % 6]; T1 = T1K if ust else h
    for f in 'nsew': duvar5(f, x0, z0, x1, z1, T1, tex, c, [(p, 1.45, 0, 2.55, 'k') for q, p in kapi if q == f] + [(p, 1.35, .85, 2.35, 'p') for q, p in pen if q == f], etek=et)
    B(TH, x0 + .02, -.1, z0 + .02, x1 - .02, .05, z1 - .02, (176, 160, 140)); H = T1
    if ust:
        with kat(T1K): [duvar5(f, x0, z0, x1, z1, UK, tex, c, [(p, 1.35, .85, 2.3, 'p') for q, p in ust if q == f], etek=et) for f in 'nsew']
        H = T1K + UK; a, b = T1K - .09, T1K + .05; [cbox('krem', *q, skip='') for q in ((x0 - .05, a, z0 - .05, x1 + .05, b, z0), (x0 - .05, a, z1, x1 + .05, b, z1 + .05), (x0 - .05, a, z0, x0, b, z1), (x1, a, z0, x1 + .05, b, z1))]
    B(TH, x0 + .1, H - .08, z0 + .1, x1 - .1, H - .001, z1 - .1, (190, 180, 164)); t = cati5(x0, z0, x1, z1, H, yon, g, KTR[i % 6], tex, [v / 200 for v in c], ust=KR)
    if baca: xb, zb = x0 + w * .25, z0 + d * .3; vbox(BR, xb - .32, H + .2, zb - .32, xb + .32, t + .55, zb + .32); cbox('koyu', xb - .38, t + .55, zb - .38, xb + .38, t + .65, zb + .38, skip='')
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
OLC = {ev1: (10.4, 8.4), ev2: (11., 9.), ev3: (13.4, 7.8), kulube: (6., 5.4)}
def bos_yer(q, p=1.2): return all(q[0] - p > b[2] or q[2] + p < b[0] or q[1] - p > b[3] or q[3] + p < b[1] for b in HAC)
def koy(fn, x, z, k, c=None):
    w, d = OLC[fn] if k % 2 == 0 else OLC[fn][::-1]; q = (x - w / 2 - .5, z - d / 2 - .5, x + w / 2 + .5, z + d / 2 + .5); P = f3([(a, b) for a in np.linspace(q[0], q[2], 6) for b in np.linspace(q[1], q[3], 6)])
    if not bos_yer(q) or asf(P).min() < 1.6 or (np.hypot(*(P - CX).T) - kiyi(aci(P))).max() > -9: return False
    HAC.append(q)
    with yer(x, z, k, fn.__name__): fn(c or RNK[EVN[0] * 3 % 8])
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
with bolge(160, 160, 320, 320): cesme()
with bolge(160, 160, 320, 320): market()
benzinlik(294.4, 336.); su_kulesi(356.6, 336.4); alan(354, 334, 359, 339)
with bolge(242, 54, 492, 112): fabrika()
with bolge(242, 54, 62, 238, 1): fabrika('NEXUS')
with bolge(285, 150, 598, 310): liman()
with bolge(165, 279, 327, 564): kisla()
with bolge(165, 279, 580, 216, 1): kisla('NEXUS')
with bolge(99, 222, 176, 446): ciftlik()
with bolge(99, 222, 541, 500, 1): ciftlik('POYRAZ LOJİSTİK')
def yanina(i, t, o):   # yolun t metresinde, o metre yanındaki nokta
    L = ASF[i]; s = np.r_[0, np.cumsum(np.linalg.norm(np.diff(L, axis=0), axis=1))]; p = f3([np.interp(t, s, L[:, k]) for k in (0, 1)]); e = f3([np.interp(t + 1, s, L[:, k]) for k in (0, 1)]) - p; e /= np.linalg.norm(e); return p + f3((-e[1], e[0])) * o
YOLB = [float(np.linalg.norm(np.diff(L, axis=0), axis=1).sum()) for L in ASF]; print('yol boylari', [round(v) for v in YOLB])
for i, t, o in ((2, 66, 13.), (8, 60, -13.)):
    x, z = yanina(i, t, o); benzinlik(float(x), float(z))
for i, t, o, k in ((6, 96, 13., 0), (9, 150, -13., 0)): x, z = yanina(i, t, o); d = contextlib.nullcontext(); (bos_yer((x - 7, z - 6, x + 7, z + 6)) or print('market sigmadi', i)); w_ = bolge(182.5, 176, float(x), float(z), k); w_.__enter__(); market('BAKKAL'); w_.__exit__(None, None, None)
for q in HAC:   # topluluklar yola binmesin
    P = f3([(a, b) for a in np.linspace(q[0], q[2], 9) for b in np.linspace(q[1], q[3], 9)])
    if asf(P).min() < .3 or (np.hypot(*(P - CX).T) - kiyi(aci(P))).max() > -1.5: print('YOLDA/KIYIDA', [round(v, 1) for v in q], round(float(asf(P).min()), 1), round(float((np.hypot(*(P - CX).T) - kiyi(aci(P))).max()), 1))
# ---------------- KASABA VE KÖYLER: yol boyunca evler ----------------
boyunca(0, 214, 268, [ev2, ev1, ev3], 20); boyunca(0, 290, 372, [ev3, ev2, ev1], 20); boyunca(1, 206, 264, [ev1, ev2, ev3], 20); boyunca(1, 296, 360, [ev2, ev1, ev3], 20)   # kasaba
boyunca(2, 84, 250, [ev1, ev3, ev2, kulube], 33); boyunca(4, 96, 236, [ev2, ev1, kulube, ev3], 33); boyunca(5, 60, 300, [ev1, kulube, ev2, ev3], 36); boyunca(3, 150, 270, [ev3, kulube, ev1], 33, taraf=(1,))
boyunca(6, 40, 200, [ev2, ev1, ev3], 26); boyunca(8, 70, 250, [ev1, ev2, ev3], 26); boyunca(9, 60, 260, [ev3, ev1, ev2], 26); boyunca(7, 60, 190, [ev1, ev2, kulube], 31)
boyunca(10, 30, 170, [ev1, kulube, ev3], 33); boyunca(11, 40, 180, [ev2, kulube, ev1], 36); boyunca(12, 50, 170, [ev3, ev1, ev2], 30); boyunca(13, 60, 190, [kulube, ev1, ev3], 33); boyunca(1, 30, 110, [kulube, ev1], 26, 5.)
# ---------------- ORMAN KULÜBELERİ ----------------
for x, z, k in ((232, 376, 0), (184, 366, 1), (256, 440, 2), (408, 246, 0), (280, 150, 3), (176, 206, 0), (380, 460, 1), (72, 390, 3), (32, 170, 0), (604, 420, 2), (470, 372, 0), (376, 160, 1), (150, 290, 2), (290, 252, 1), (270, 90, 2), (380, 60, 0), (596, 150, 3), (470, 420, 2), (260, 560, 0), (390, 560, 1), (34, 440, 1), (160, 540, 0), (474, 548, 3), (560, 360, 0), (250, 480, 1)): koy(kulube, x, z, k) or print('kulube sigmadi', x, z)
# ---------------- TARLALAR ----------------
def tarla(x0, z0, x1, z1, ot='ot1'):
    alan(x0, z0, x1, z1); cit([(x0 - .6, z0 - 1), (x1 + .6, z0 - 1)]); cit([(x0 - .6, z1 + 1), (x0 + (x1 - x0) * .6, z1 + 1)])
    for z in np.arange(z0 + .5, z1, 2.):
        for s_ in (-1, 1): dq(GP, (x0, 0, z + s_ * .42), (x1, 0, z + s_ * .42), (x1, .13, z), (x0, .13, z), (0, .9, s_ * .4), (.44, .355, .28))
        for x in np.arange(x0 + .3, x1, .8): a = Y6(0, 3.14); k = Y6(.8, 1.1); [kart(ot, (x + Y6(-.1, .1), z), yon5(q), .8, .0, .5, (0, 1, 0), k * 1.1, k * .7, 8) for q in (a, a + 1.57)]
def tarla_(x, z, w, d):
    if bos_yer((x, z, x + w, z + d)) and asf(f3([(x + a * w, z + b * d) for a in np.linspace(0, 1, 7) for b in np.linspace(0, 1, 7)])).min() > 2.5: tarla(float(x), float(z), float(x + w), float(z + d))
    else: print('tarla sigmadi', x, z)
for q in ((132, 380, 18, 14), (200, 452, 22, 12), (150, 262, 16, 14), (452, 452, 18, 16), (166, 470, 20, 12), (496, 520, 18, 14), (270, 360, 18, 14), (476, 206, 18, 14), (92, 520, 20, 14), (360, 238, 16, 16)): tarla_(*q)
# ---------------- HARABE, KAYALIK, DÜŞEN KONTEYNER ----------------
def harabe(x, z, k):
    with yer(x, z, k):
        yikik(-5., -5., 5., -5., [2.8, 2.8, 2.6, 2.2, 1.4, .8, 0, 0, 0, .9, 1.6, 2.4, 2.8, 2.8]); yikik(-5., -4.8, -5., 4.2, [2.8, 2.4, 1.2, 0, 0, 0, 1., 1.8, 2.2, 2.6, 2.6]); yikik(5., -4.8, 5., 5.4, [2.8, 2.8, 2.2, 1.2, .9, 0, 0, 0, 1., 1.1, 1.9, 2.5, 2.8]); yikik(-5., 5.6, 5., 5.6, [0, 0, 1.2, 1.9, 2.6, 2.6, 1.5, 0, 0, 0, 1.1, 2.1, 2.8]); yikik(0., -2., 0., 2.6, [1.1, 1.9, 2.3, 1.7, 1., .9]); [moloz(a, b) for a, b in ((-2.6, -4), (1.8, .2), (4., 1.8), (-2.8, 4.2))]
        L_((-3., 0., 1.), (2.6, 0., -2.6), (2.4, 0., 3.4), t=0)
    alan(x - 6, z - 6, x + 6, z + 6)
for x, z, k in ((240, 262, 0), (254, 230, 1), (386, 484, 2), (556, 556, 3), (430, 470, 1), (480, 268, 0), (300, 440, 1), (120, 300, 2)): harabe(x, z, k) if bos_yer((x - 6, z - 6, x + 6, z + 6)) else print('harabe sigmadi', x, z)
verici(458.8, 236.); alan(456, 233.6, 461.4, 238.4)
with bolge(221.8, 125.2, 451, 246): dep(218.6, 122., 225., 128.4, 2.8, [('s', 221.8, 1.8), ('w', 124.6, 1.6)], (188, 186, 178), (.36, .36, .34), PC, 'x', None, .2, 2, 4)
KTL = {}; KTN = [0, 0]
def dolu(x, z, d=.1):   # kutular 8 m'lik karelere dağıtılır: tek tek hepsine bakılmaz
    for L, w in ((SOL, 0), (BOX, 1)):
        for b in L[KTN[w]:]:
            if b[1] < .5 and b[3] - b[0] < 100: [KTL.setdefault((i, j), []).append(b) for i in range(int(b[0] - 2) // 8, int(b[3] + 2) // 8 + 1) for j in range(int(b[2] - 2) // 8, int(b[5] + 2) // 8 + 1)]
        KTN[w] = len(L)
    return any(b[0] - d < x < b[3] + d and b[2] - d < z < b[5] + d for b in KTL.get((int(x) // 8, int(z) // 8), ()))
PATP = lambda p: oku_(ZP, p)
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
for x, z, R_, n in ((224, 408, 40, 46), (240, 190, 36, 34), (412, 200, 38, 36), (464, 380, 34, 36), (74, 380, 24, 22), (40, 160, 26, 26), (380, 470, 30, 28), (150, 220, 26, 20), (270, 270, 30, 26), (480, 460, 24, 20), (270, 560, 34, 30), (380, 70, 30, 28), (600, 480, 24, 18), (160, 560, 26, 20), (280, 90, 28, 24)): serp(x, z, R_, n, CAM, .5, 3.8)
serp(320, 320, 288, 230, AGC, .6, 11.); serp(320, 320, 290, 60, CAM, .5, 14.); serp(444, 224, 34, 16, KAY, 1.6, 6.); serp(320, 320, 288, 100, KAY, 1.6, 15.)
serp(320, 320, 288, 480, lambda x, z: cali(x, z, Y5(.4, .7)), .5, 3.5)
for i in range(84):   # kumsaldaki kayalar
    a = i / 84 * 6.283 + Y5(-.03, .03); q = float(kiyi(a)) - Y5(1., 5.); x, z = CX + q * math.cos(a), CZ + q * math.sin(a)
    if abs(z - 320) > 16 or x < 320: kaya(x, z, Y5(.8, 1.9), Y5(.7, 1.8))
# açıkta siper: kasalar, taş duvar, balya, variller
serp(320, 320, 280, 44, lambda x, z: SD(x - .9, z - .6, 1, 1, 1, bool(r5.random() < .5)), 1.4, 20.); serp(320, 320, 280, 34, lambda x, z: wall(x - 2, z, x + 2, z, h=1.05, tex=PK, col=(200, 192, 180)) if r5.random() < .5 else wall(x, z - 2, x, z + 2, h=1.05, tex=PK, col=(200, 192, 180)), 2.4, 22.); serp(320, 320, 280, 20, lambda x, z: barrel((x, z), (x + .7, z + .2)), 1.2, 22.); serp(320, 320, 280, 22, lambda x, z: saman(x, z, int(r5.integers(2))), 1.2, 18.)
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
k_ = 0
for i, b_ in enumerate(YOLB):
    for t in np.arange(26 + 11 * (i % 3), b_ - 16, 74 if i < 2 else 88):
        tur = (0, 4, 1, 2, 4, 3, 0, 2, 4, 1)[k_ % 10]; k_ += 1; o = 1.6 if AG[i] > 3 else 1.2 if AG[i] > 2.5 else .9; arac(tur, i, float(t), (o + (.5 if tur == 4 else 0)) * (1 if k_ % 2 else -1))
# ---------------- ot, çiçek, çakıl ----------------
IZ = np.zeros((1280, 1280), bool)   # yarım metrelik doluluk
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
    G_ = agirlik(X_); y = lk(ns_, X_); b = lk(nb_, X_); m = y >= .05
    if not hep: m &= (G_[:, 0] <= .42) & (G_[:, 1] <= .3)
    X, y, b = X_[m], y[m], b[m]; return X, r6.uniform(.13, .29, len(X)) * np.where(y > .9, 1.15, 1), r6.uniform(.85, 1.1, len(X)), np.clip(b * .5, 0, 1)
# 16 m'lik kareler: içi bomboş olanlar sekiz hazır kareden birini kullanır, ötekiler kendi otunu taşır
YOG = 74000 / 312. ** 2; OTK = 8; kopya_ot = 0; ayri = []
for a in range(OTK):
    cx_, cz_ = [(200 + 16 * a, 280.)][0]; X, h, k, sr = ot_sec(r6.uniform(-8, 8, (int(YOG * 256), 2)) + (cx_, cz_), True); V, I = otlar(X[:, 0], X[:, 1], h, k, sr, cx_, cz_); SABLON[('ot', a)] = [('yaprak5', 8, V[:, :3], V[:, 3:6], V[:, 6:8], V[:, 8:11], I)]
for i in range(40):
    for j in range(40):
        gx, gz = np.meshgrid(np.arange(i * 16, i * 16 + 17, 2.), np.arange(j * 16, j * 16 + 17, 2.)); p = np.stack([gx.ravel(), gz.ravel()], 1); G_ = agirlik(p)
        if G_[:, 0].max() < .6 and G_[:, 1].max() < .3 and IZ[j * 32:j * 32 + 32, i * 32:i * 32 + 32].sum() <= 14: KOPYA.append((('ot', int(r6.integers(OTK))), i * 16. + 8, j * 16. + 8)); kopya_ot += 1; continue
        if G_[:, 1].min() > .5: continue
        ayri.append(r6.uniform(0, 16, (int(YOG * 256), 2)) + (i * 16, j * 16))
X_ = np.vstack(ayri); X_ = X_[~IZ[(X_[:, 1] * 2).astype(int), (X_[:, 0] * 2).astype(int)]]; X_ = X_[np.hypot(*(X_ - CX).T) < kiyi(aci(X_)) - 3]; G_ = agirlik(X_); X, h, k, sr = ot_sec(X_); V, I = otlar(X[:, 0], X[:, 1], h, k, sr); V = V.reshape(-1, 8, 11)
hu = (X // 16).astype(int)
for c in np.unique(hu[:, 0] * 100 + hu[:, 1]): m = hu[:, 0] * 100 + hu[:, 1] == c; v = V[m].reshape(-1, 11); Q.setdefault(('yaprak5', 8, int(c // 100), int(c % 100)), []).append((v, (np.arange(len(v) // 4)[:, None] * 4 + [0, 1, 2, 0, 2, 3]).ravel()))
for x, z in X_[((G_[:, 0] > .55) | (G_[:, 1] > .5)) & (r6.random(len(X_)) < .06)]: cakil(float(x), float(z))
for x, z in X[(sr > .5) & (r6.random(len(X)) < .10)]: cicek(float(x + Y6(-.4, .4)), float(z + Y6(-.4, .4)))
print('ot', len(X), 'hazir kare', kopya_ot, 'ayri kare', len(ayri))
for z in (314., 326.):   # iskeleler
    vbox(TH, 619.5, .05, z - 1.2, 639, .2, z + 1.2, (.9, .8, .68), skip=''); [cbox('tahta', 622 + i * 3. - .12, -2.6, z + s - .12, 622 + i * 3. + .12, .75, z + s + .12, skip='b') for i in range(5) for s in (-1.1, 1.1)]
SOL[:] = [b for b in SOL if b[3] > b[0] and b[5] > b[2]]
HK_ = f3([b[:6] for b in SOL] + [b[:6] for b in BOX])
def bosluk(l, r=.35): return not ((HK_[:, 0] - r < l[0]) & (l[0] < HK_[:, 3] + r) & (HK_[:, 2] - r < l[2]) & (l[2] < HK_[:, 5] + r) & (HK_[:, 1] < l[1] + .5) & (HK_[:, 4] > l[1] + .12)).any()
n0 = len(LOOT); LOOT += DEPL; kot = [l for l in LOOT if not bosluk(l, .12)]; LOOT[:] = [l for l in LOOT if bosluk(l, .12)]; print('pencere', len(PENC), 'yapi', SAY, 'kapi', len(DOOR), 'ganimet yeri', len(LOOT), 'dolu yere dusen', len(kot), 'arac', len(ARAC))
LIGHTS = [(0., -50., 0.)] * 8; INDOOR = [-9., -9., -8., -8., 0.]
ATT = [(318., 332.), (316., 336.), (324., 336.), (320., 338.), (315., 330.)]; DEF = [(322., 262.), (319., 264.), (325., 264.), (324., 365.), (328., 368.)]; SITES = [(312., 326., 328., 338.), (310., 360., 318., 368.)]
TEX[:] = [t for t in TEX if t[0] not in ('kar', 'karyol')]

# ---------------- üstten harita resmi (assets/harita/karayel_ust.jpg): sol üst haritada ve büyük haritada ----------------
from PIL import ImageFilter
n_ = 2048; s_ = n_ / 640; g_ = (np.arange(n_) + .5) / s_; X_, Z_ = np.meshgrid(g_, g_); p = np.stack([X_.ravel(), Z_.ravel()], 1); w = agirlik(p); R_ = (np.hypot(p[:, 0] - CX, p[:, 1] - CZ) - kiyi(aci(p))); f_ = gurultu(n_, 3, 40, 9).ravel()[:, None]
c = f3((.375, .42, .235)) * (w[:, 2:] + .05 * f_); c = c * (1 - w[:, :1]) + f3((.56, .49, .37)) * (1 + .04 * f_) * w[:, :1]; c = c * (1 - w[:, 1:2]) + f3((.80, .73, .56)) * w[:, 1:2]; d_ = np.clip(R_ / 26, 0, 1)[:, None]; su = f3((.33, .60, .62)) * (1 - d_) + f3((.10, .29, .40)) * d_; k = sm(1.2, 2.6, R_)[:, None]; c = c * (1 - k) + su * k; k = (np.abs(R_ - 2.6) < .5)[:, None] * .5; c = c * (1 - k) + k * .95
a_ = asf(p)[:, None]; k = 1 - sm(-.25, .1, a_); c = c * (1 - k) + f3((.36, .36, .37)) * k; k = ((a_ > -.35) & (a_ < -.05)) * .35; c = c * (1 - k) + k * .9
im = Image.fromarray((np.clip(c, 0, 1).reshape(n_, n_, 3) * 255).astype('u1')); gol = Image.new('L', im.size); gd = ImageDraw.Draw(gol); ds = ImageDraw.Draw(im); q_ = lambda *b: tuple(v * s_ for v in b)
AGC_ = [((b[0] + b[3]) / 2, (b[2] + b[5]) / 2, b[4]) for b in SOL if .30 < b[3] - b[0] < .36 and 3.2 < b[4] < 7]; CTR = [(min(a, c_), min(b, d), max(a, c_), max(b, d)) for a, b, c_, d in [((q[0], q[1], q[2], q[3]) if not q[6] else (q[1], q[0], q[3], q[2])) for q in CATI]]
for q in CTR: gd.rectangle(q_(q[0] - 1.6, q[1] - 1.4, q[2] + .2, q[3] + .2), fill=120)
for x, z, h in AGC_: gd.ellipse(q_(x - 2.6, z - 2.4, x + 1.4, z + 1.6), fill=110)
im.paste(Image.new('RGB', im.size, (18, 24, 20)), (0, 0), gol.filter(ImageFilter.GaussianBlur(2.2))); ds = ImageDraw.Draw(im)
for b in SOL + [q[:6] for q in BOX]:
    if b[1] < .5 and .8 < b[4] < 6 and b[3] - b[0] < 40 and (b[3] - b[0]) * (b[5] - b[2]) > .8 and not any(o[0] - .5 < b[0] and b[3] < o[2] + .5 and o[1] - .5 < b[2] and b[5] < o[3] + .5 for o in ODA): ds.rectangle(q_(b[0], b[2], b[3], b[5]), fill=(118, 116, 108), outline=(70, 70, 66))
for q, o in zip(CTR, CATI):
    al = o[6]; m = (q[0] + q[2]) / 2 if al else (q[1] + q[3]) / 2; k = Y6(.88, 1.1); c1, c2 = tuple(int(v * k) for v in (176, 98, 72)), tuple(int(v * k) for v in (138, 74, 56))
    if q[2] - q[0] > 13.6 or q[3] - q[1] > 13.6: c1, c2 = (150, 156, 160), (118, 124, 130)
    ds.rectangle(q_(q[0] - .4, q[1] - .4, *((m, q[3] + .4) if al else (q[2] + .4, m))), fill=c2); ds.rectangle(q_(*((m, q[1] - .4) if al else (q[0] - .4, m)), q[2] + .4, q[3] + .4), fill=c1)
for x, z, h in AGC_: r = 1.9 if h < 4.6 else 1.6; k = Y6(.8, 1.15); ds.ellipse(q_(x - r, z - r, x + r, z + r), fill=(int(52 * k), int(78 * k), int(40 * k))); ds.ellipse(q_(x - r * .4, z - r * .7, x + r * .7, z + r * .3), fill=(int(72 * k), int(100 * k), int(52 * k)))
im.filter(ImageFilter.GaussianBlur(.6)).save(A + '/harita/karayel_ust.jpg', quality=88)
