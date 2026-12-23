# "Zehirli Ada" haritasının yerleşimi (build_map2.py ... ada): paraşütle inilen yuvarlak ada. x doğu, z güney; ortası (80, 80).
# Toprak, çimen, kum ve yaz çamı görüntüleri burada üretilir (hiçbiri indirilmez). Çadır, kule, konteyner, tank gibi parçalar öteki haritalardan alınır.
exec(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'map4_yerlesim.py'), encoding='utf8').read().split('\n# ---------------- zemin')[0])
W, D = 160, 160; CX, CZ = 80., 80.; RG = 62.   # RG: gazın başladığı yarıçap (Game.kt GAS_R ile aynı)
r5 = np.random.default_rng(55); Y5 = lambda a, b: float(r5.uniform(a, b))
NODES = []; r6 = np.random.default_rng(66); Y6 = lambda a, b: float(r6.uniform(a, b))
# Kar örtüleri yazlık haritada yok; karlı parçalar taş ya da boş olur
kapak = lambda *a, **k: None
yaslan = lambda *a, **k: None
ADD1, QUAD1 = add, quad
def add(t, fl, *a):
    if t == 'kar': t = GP; a = (a[0], a[1], a[2], (.60, .60, .58), *a[4:])
    if np.max(f3(a[0])) > 163.:   # 1/200 m'lik köşe sayısı 163 m'ye yeter: dışarıdakiler uzak arazi ölçeğiyle yazılır
        assert fl in (0, 5), (t, fl)
        fl = 5
    ADD1('yaprak_cam5' if t == 'yaprak_cam' else t, fl, *a)
ADD0 = add   # yakin() bunu geri koyar
def quad(t, *a, **k):
    if t != 'kar': QUAD1(t, *a, **k)
# ---------------- yazılar ----------------
I3 = Image.new('RGBA', (1024, 1024), (255, 255, 255, 0)); I3U = {}
yaz3('ZEHİRLİ ADA', 0, 1024); yaz3('NEXUS HAVA KARGO', 2, 1024)
for i, n in enumerate(('AMBAR', 'KARAKOL', 'YAKIT', 'BAKKAL', 'İSKELE', 'DUR', 'NEXUS LINE', 'KARADENİZ', 'DENİZHAN', 'POYRAZ LOJİSTİK', 'NEXUS', 'ÇİFTLİK')): yaz3(n, 4 + i, 512)
I3.save(A + '/tex/isaret5.png', optimize=True)
def lab(n, x, y, z, face, w, col=(1, 1, 1), d=.03):
    if n not in I3U: return
    u, k = I3U[n]; _, e, nn = AX[face]; o = f3((x, y, z)) + f3(nn) * d; e = f3(e); h = w / k; quad('isaret5', o - e * w / 2, o + e * w / 2, o + e * w / 2 + (0, h, 0), o - e * w / 2 + (0, h, 0), uv=u, col=col, flag=1)
RENK = [(.62, .20, .15), (.17, .33, .52), (.72, .50, .16), (.22, .42, .32), (.46, .47, .48), (.70, .34, .14)]
# ---------------- dokular ----------------
# zemin5: tek resimde üç ayrıntı: kırmızı çimen, yeşil toprak, mavi kum. Renkleri gölgelendirici verir (malzeme 20).
N5 = 1024; ot = np.zeros((N5, N5)); rr_ = np.random.default_rng(70); im_ = Image.new('L', (N5 * 2, N5 * 2), 60); dd_ = ImageDraw.Draw(im_)
for i in range(52000):   # üstten görünen ot yaprakları
    x, y, a, l = rr_.uniform(0, N5 * 2), rr_.uniform(0, N5 * 2), rr_.uniform(0, 6.283), rr_.uniform(14, 44); c = int(np.clip(60 + 150 * i / 52000 + rr_.normal(0, 26), 20, 250)); x1, y1 = x + l * math.cos(a), y + l * math.sin(a)
    for ox in ((0, -N5 * 2) if x1 > N5 * 2 - 50 or x > N5 * 2 - 50 else (0, N5 * 2) if x1 < 50 else (0,)):
        for oy in ((0, -N5 * 2) if y1 > N5 * 2 - 50 or y > N5 * 2 - 50 else (0, N5 * 2) if y1 < 50 else (0,)): dd_.line((x + ox, y + oy, x1 + ox, y1 + oy), fill=c, width=int(rr_.integers(2, 5)))
ot = np.asarray(im_.resize((N5, N5), Image.LANCZOS)).astype(float) / 255; ot = np.clip(.5 + (ot - ot.mean()) / ot.std() * .16 + .05 * gurultu(N5, 40, 300, 71), 0, 1)
tp = .5 + .09 * gurultu(N5, 3, 14, 72) + .06 * gurultu(N5, 20, 200, 73); tk = gurultu(N5, 6, 22, 74); tp = np.clip(tp + .22 * (tk > 1.9) - .10 * (np.roll(tk, 4, 0) > 1.9) * (tk <= 1.9), 0, 1)
u_ = np.linspace(0, 2 * np.pi, N5, endpoint=False); km = np.clip(.5 + .10 * np.sin(u_[:, None] * 14 + 1.5 * gurultu(N5, 90, 500, 75)) + .06 * gurultu(N5, 2, 8, 76), 0, 1)
Image.fromarray((np.stack([ot, tp, km], 2) * 255).astype('u1')).save(A + '/tex/zemin5.jpg', quality=90, subsampling=0)
def dal5(d, p, a, L, g, rr):   # iğneli dal, karsız
    p = np.array(p, float); n = int(L / 3); Q_ = [p.copy()]
    for i in range(n): a += rr.uniform(-.03, .03); p = p + 3 * np.array([math.cos(a), math.sin(a)]); Q_.append(p.copy())
    d.line([tuple(q) for q in Q_], fill=(74, 60, 47, 255), width=4)
    for i, q in enumerate(Q_):
        gg = g * (1 - .75 * (i / n) ** 2)
        for s in (-1, 1):
            for _ in range(3): b = a + s * rr.uniform(.5, 1.2); k = rr.uniform(.6, 1.35); d.line((*q, *(q + gg * rr.uniform(.7, 1.1) * np.array([math.cos(b), math.sin(b)]))), fill=(int(56 * k), int(69 * k), int(42 * k), 255), width=3)
CM = Image.new('RGBA', (1024, 1024), (56, 68, 43, 0)); cd_ = ImageDraw.Draw(CM); cr_ = np.random.default_rng(23); cd_.rectangle((248, 900, 264, 1016), fill=(70, 54, 40, 255))
for y in np.arange(930, 20, -15.):
    w = (y / 930) ** .9 * 215 + 8
    for s in (-1, 1):
        for _ in range(2): dal5(cd_, (256, y), (.42 if s > 0 else math.pi - .42) + cr_.uniform(-.22, .22), w * cr_.uniform(.7, 1.08), 24, cr_)
for y in (256, 768):
    for t in range(10): x = 548 + t * 36; [dal5(cd_, (x, y), s * cr_.uniform(.45, .75), (205 - t * 17) * cr_.uniform(.8, 1.05), 30, cr_) for s in (-1, 1)]
    dal5(cd_, (520, y), 0., 480, 34, cr_)
a_ = np.asarray(CM).copy(); m_ = a_[..., 3] > 100; a_[..., 3] = m_ * 255; a_[~m_, :3] = a_[m_, :3].mean(0); Image.fromarray(a_).resize((512, 512), Image.LANCZOS).save(A + '/tex/yaprak_cam5.png', optimize=True)

# kiremit5: sıra sıra yuvarlak kiremit; her kiremidin tonu ayrı, üstünde yosun lekesi (2.4 m'lik parça)
KR = 'kiremit5'; TS[KR] = 2.4; n_ = 512; yy_, xx_ = np.mgrid[0:n_, 0:n_]; rw = 8; cl_ = 12; ry = yy_ * rw / n_; ri = ry.astype(int); fy = ry % 1; cx = xx_ * cl_ / n_; ci_ = cx.astype(int); fx = cx % 1
tn = np.random.default_rng(90).normal(1, .10, (rw, cl_))[ri % rw, ci_ % cl_]; yv = np.sin(np.pi * fx); L_ = (.50 + .55 * yv ** .7 + .10 * (fx - .5)) * (1 - .55 * np.exp(-((fy) / .07) ** 2)) * (.88 + .16 * fy) * tn * (1 + .05 * gurultu(n_, 2, 8, 91)); ys = np.clip((gurultu(n_, 14, 70, 92) - 1.0) * .5, 0, .55)[..., None]
KM = f3((.46, .285, .215)) * L_[..., None]; KM = KM * (1 - ys) + f3((.36, .36, .25)) * L_[..., None] * ys; Image.fromarray((np.clip(KM, 0, 1) * 255).astype('u1')).save(A + '/tex/kiremit5.jpg', quality=88)

# ---------------- zemin: tek örgü, köşe rengi = (toprak, kum, parlaklık) ----------------
YOL = [[(80, 17), (80.5, 34), (78.5, 50), (80, 64), (80, 80), (81, 98), (79, 112), (81, 128), (80, 143)], [(17, 81), (34, 82), (50, 79), (64, 80), (80, 80), (97, 80), (110, 79), (126, 81), (143, 80)],
       [(50, 79), (47, 62), (42, 48), (46, 38)], [(80.5, 46), (98, 42), (113, 44)], [(81, 104), (96, 110), (112, 114)], [(79, 112), (62, 110), (46, 112)], [(110, 79), (116, 92), (117, 104)]]; YG = [2.5, 2.5, 1.5, 1.5, 1.5, 1.5, 1.4]
def uzak(p, L):   # noktaların çizgiye uzaklığı
    m = np.full(len(p), 1e9)
    for a, b in zip(L, L[1:]): a, b = f3(a), f3(b); t = np.clip(((p - a) @ (b - a)) / ((b - a) @ (b - a)), 0, 1); m = np.minimum(m, np.linalg.norm(p - a - t[:, None] * (b - a), axis=1))
    return m
ALAN = [(80, 80, 7.5), (80, 124, 10), (123, 81, 12), (36, 75, 9), (80, 35, 15), (44, 112, 7), (114, 45, 6), (115, 113, 9)]   # çıplak toprak alanlar
nb_ = gurultu(512, 20, 170, 81); ns_ = gurultu(512, 6, 40, 82); lk = lambda a, p: a[(p[:, 1] * 3.2).astype(int) % 512, (p[:, 0] * 3.2).astype(int) % 512]
def kiyi(a):   # kıyının uzaklığı: burunlar ve koylar; iskelelerin olduğu yerde (doğu, güney) koy. Oyun alanı 73 m'de biter, kıyı hep daha dışarıda
    a = np.asarray(a, float); k = 80.5 + 3.6 * np.sin(2 * a + .7) + 3. * np.sin(3 * a + 2.3) + 1.7 * np.sin(5 * a + .4) + 1. * np.sin(9 * a + 1.3) + .55 * np.sin(17 * a + 2.) + .3 * np.sin(31 * a)
    for q in (0., np.pi / 2): d = np.angle(np.exp(1j * (a - q))); w = np.exp(-(d / .2) ** 2); k = k * (1 - w) + 75.4 * w
    return np.maximum(k, 75.2)
aci = lambda p: np.arctan2(p[:, 1] - CZ, p[:, 0] - CX)
def agirlik(p):
    p = f3(p); r = np.hypot(p[:, 0] - CX, p[:, 1] - CZ); t = np.zeros(len(p))
    for L, g in zip(YOL, YG): t = np.maximum(t, 1 - sm(g - .6, g + 1.6, uzak(p, L)))
    for x, z, q in ALAN: t = np.maximum(t, .9 * (1 - sm(q * .55, q * 1.15, np.hypot(p[:, 0] - x, p[:, 1] - z) + 1.6 * lk(nb_, p))))
    tar = (np.abs(p[:, 0] - 33) < 8.5) & (np.abs(p[:, 1] - 57) < 6.5); t = np.where(tar, .95, t); t = np.maximum(t, .55 * (lk(nb_, p) > 1.35)); K_ = kiyi(aci(p)); k = sm(K_ - 9.5, K_ - 4.5, r + 1.5 * lk(nb_, p)); g = .86 + .10 * lk(nb_, p) + .05 * lk(ns_, p)
    return np.stack([np.clip(t, 0, 1), k, np.clip(g, .55, 1.25)], 1)
zy = lambda p: -2.8 * sm(-1.4, 12, np.hypot(p[:, 0] - CX, p[:, 1] - CZ) - kiyi(aci(p)))
st = 2.
for ci in range(-16, 96, 16):
    for cj in range(-16, 96, 16):
        G_ = np.arange(17); gx, gz = np.meshgrid((ci + G_) * st, (cj + G_) * st); p = np.stack([gx.ravel(), gz.ravel()], 1); r = np.hypot(p[:, 0] - CX, p[:, 1] - CZ) - kiyi(aci(p)); I = []
        for b in range(16):
            for a in range(16):
                k = b * 17 + a; q = [k, k + 17, k + 18, k + 1]
                if min(r[v] for v in q) < 12: I += [q[0], q[1], q[2], q[0], q[2], q[3]] if (a + b) % 2 else [q[0], q[1], q[3], q[1], q[2], q[3]]
        if I:
            y = zy(p); e = .5; N_ = np.stack([zy(p - (e, 0)) - zy(p + (e, 0)), np.full(len(p), 2 * e), zy(p - (0, e)) - zy(p + (0, e))], 1); N_ /= np.linalg.norm(N_, axis=1, keepdims=True); ADD1('zemin5', 7, np.stack([p[:, 0], y, p[:, 1]], 1), N_, p / 4., agirlik(p), I)
solid(0, -.15, 0, W, 0., D)
# deniz (bayrak 6: 1/20 m ölçekli uzak yüzey), çevredeki adacıklar (bayrak 5)
OF = [-5., -1.6, -.4, .6, 1.8, 3.6, 6.5, 11., 18., 30., 50., 90., 170., 330., 700., 1400.]; na = 128; P, U, C, I = [], [], [], []   # köşe rengi: (sığlık, köpük, 1); renkleri gölgelendirici verir (malzeme 21)
for i, o in enumerate(OF):
    for j in range(na + 1):
        a = 2 * math.pi * (j % na) / na; w = float(sm(0, 70, o)); q = (float(kiyi(a)) + 4.6) * (1 - w) + 86 * w + o; x, z = CX + q * math.cos(a), CZ + q * math.sin(a); P.append((x, -1.1, z)); U.append((x / 9, z / 9)); C.append((math.exp(-max(0, o) / 13.), max(0., 1 - max(0., o) / 4.), 1.))
        if i and j < na: k = i * (na + 1) + j; I += [k - na - 1, k + 1, k, k - na - 1, k - na, k + 1]
ADD1('su', 6, P, (0, 1, 0), U, C, I)
for ax, az, R_, H_ in ((-300, -160, 120, 62), (420, -260, 170, 90), (520, 330, 130, 48), (-180, 470, 150, 70), (90, -420, 90, 34), (-420, 180, 100, 40)):
    n = 26; m = 7; P, N, U, C, I = [], [], [], [], []; o = r5.uniform(0, 6.28, 5)
    hh = lambda a, f: max(0., (1 - f * f) ** 1.6 * (1 + .30 * math.sin(3 * a + o[0]) + .22 * math.sin(5 * a + o[1] + 4 * f) + .12 * math.sin(9 * a + o[2] - 6 * f)))
    for i in range(m + 1):
        for j in range(n + 1):
            a = 2 * math.pi * (j % n) / n; f = i / m; rr = R_ * f * (1 + .16 * math.sin(2 * a + o[3]) + .10 * math.sin(5 * a + o[4])); y = H_ * hh(a, f) - 2.; P.append((ax + rr * math.cos(a), y, az + rr * math.sin(a))); e = .05; s = H_ * (hh(a, max(0, f - e)) - hh(a, min(1, f + e))) / (2 * e * R_); t = H_ * (hh(a - .1, f) - hh(a + .1, f)) / (.2 * max(8., rr)); v = f3((s * math.cos(a) - t * math.sin(a), 1, s * math.sin(a) + t * math.cos(a))); N.append(v / np.linalg.norm(v)); U.append((P[-1][0] / 40, P[-1][2] / 40)); k = Y5(.85, 1.1); C.append((.50 * k, .60 * k, .44 * k) if f < .93 else (.95, .88, .70))
    for i in range(m):
        for j in range(n): a = i * (n + 1) + j; b = a + n + 1; I += [a, b + 1, b, a, a + 1, b + 1]
    ADD1(CI, 5, P, N, U, C, I)

# ---------------- yapılar ----------------
def dq(tex, a, b, c, d, n, col=(1, 1, 1), uv=None, flag=0):   # köşe sırası normale göre düzeltilir
    a, b, c, d, n = map(f3, (a, b, c, d, n)); n = n / np.linalg.norm(n)
    if np.dot(np.cross(b - a, d - a), n) < 0: b, d = d, b; uv = [uv[0], uv[3], uv[2], uv[1]] if uv else None
    quad(tex, a, b, c, d, n=n, col=col, uv=uv, flag=flag)
def cati5(x0, z0, x1, z1, h, yon='x', g=.5, c=(.62, .28, .22), duvar=GP, dc=(1, 1, 1), ov=.45, ust=SA):
    """Beşik çatı: üstü boyalı sac, altı tahta; üstünde yürünür (basamaklı görünmez kutular)."""
    P = (lambda a, y, b: (a, y, b)) if yon == 'x' else (lambda a, y, b: (b, y, a)); a0, a1, b0, b1 = (x0, x1, z0, z1) if yon == 'x' else (z0, z1, x0, x1); m = (b0 + b1) / 2; yr = (b1 - b0) / 2; t = h + yr * g; q = yr + ov; ye = h - ov * g; A0, A1 = a0 - ov, a1 + ov; k = .09
    for s in (1, -1):
        e = m + s * q; n = f3(P(0, 1, s * g)); L = math.hypot(q, q * g) / (2.4 if ust == KR else 2.6); w = (A1 - A0) / (2.4 if ust == KR else 2.6)
        if ust == KR: tube('esya', [P(A0, ye + .02, e + s * .06), P(A1, ye + .02, e + s * .06)], .065, uv=SWU['gri'], n=5); tube('esya', [P(a1 - .1, ye, e + s * .02), P(a1 - .1, ye - .25, m + s * (yr + .07)), P(a1 - .1, .1, m + s * (yr + .07))], .045, uv=SWU['gri'], n=5)   # oluk ve iniş borusu
        dq(ust, P(A0, ye + k, e), P(A1, ye + k, e), P(A1, t + k, m), P(A0, t + k, m), n, c, [(0, L), (w, L), (w, 0), (0, 0)]); dq(TH, P(A0, ye, e), P(A1, ye, e), P(A1, t, m), P(A0, t, m), -n, (.62, .54, .46)); dq('esya', P(A0, ye, e), P(A1, ye, e), P(A1, ye + k, e), P(A0, ye + k, e), P(0, 0, s), (1, 1, 1), [SWU['koyu']] * 4)
        for a, d in ((A0, -1), (A1, 1)): dq('esya', P(a, ye - .06, e), P(a, ye + k, e), P(a, t + k, m), P(a, t - .06, m), P(d, 0, 0), (1, 1, 1), [SWU['krem']] * 4)
    if ust == KR: tube(KR, [P(A0, t + k + .02, m), P(A1, t + k + .02, m)], .11, [v * .92 for v in c], 6)
    for a, d in ((a0, -1), (a1, 1)):
        for dd in (0, 1): aa = a - d * .22 * dd; pts = [P(aa, h, b0), P(aa, h, b1), P(aa, t, m)]; nn = f3(P(d if dd == 0 else -d, 0, 0)); add(duvar, 0, pts, nn, [(0, yr * g / 3), (yr * 2 / 3, yr * g / 3), (yr / 3, 0)], dc, [0, 1, 2] if np.dot(np.cross(f3(pts[1]) - pts[0], f3(pts[2]) - pts[0]), nn) > 0 else [0, 2, 1])
    n = max(1, round((t - h) / .4))
    for i in range(n): y0, y1 = h + (t - h) * i / n, h + (t - h) * (i + 1) / n; w = yr * (1 - (i + .5) / n); a, b = P(a0, y0, m - w), P(a1, y1, m + w); solid(a[0], y0, a[2], b[0], y1, b[2])
    return t
def duvar5(face, x0, z0, x1, z1, h, tex, c, ac, th=.24, etek=None):
    """Bir duvar: ac = [(konum, en, alt, üst, tür)], tür k kapı, p pencere, a açıklık."""
    al = face in 'ew'; a, e = (z0, z1) if al else (x0, x1); p0, p1 = {'n': (z0, z0 + th), 's': (z1 - th, z1), 'w': (x0, x0 + th), 'e': (x1 - th, x1)}[face]
    def bx(u, v, y0, y1, t=tex, cc=c): (B(t, p0, y0, u, p1, y1, v, cc) if al else B(t, u, y0, p0, v, y1, p1, cc)) if v - u > .01 and y1 - y0 > .01 else None
    def cb(cc, u, v, y0, y1, d=.05): cbox(cc, *((p0 - d, y0, u, p1 + d, y1, v) if al else (u, y0, p0 - d, v, y1, p1 + d)), skip='')
    dis = -1 if face in 'nw' else 1; yz = p1 if dis > 0 else p0   # dış yüz
    def dc_(tx, u, v, y0, y1, d, cc=None): b_ = (min(yz, yz + dis * d), y0, u, max(yz, yz + dis * d), y1, v) if al else (u, y0, min(yz, yz + dis * d), v, y1, max(yz, yz + dis * d)); cbox(tx, *b_, skip='') if cc is None else vbox(tx, *b_, cc)
    q = a
    for m, w, y0, y1, t in sorted(ac) + [(e, 0, 0, 0, '')]:
        u, v = (m - w / 2, m + w / 2) if t else (e, e); bx(q, u, 0, h)
        if etek:
            dc_(PK, q, u, 0, .48, .06, (.86, .84, .80)) if u - q > .05 else None   # taş etek
            if t == 'p':
                dc_(PK, u, v, 0, .48, .06, (.86, .84, .80))
                for s0 in (u - .09 - w * .46, v + .09): dc_(etek, s0, s0 + w * .46, y0, y1, .05); [dc_('koyu', s0 + .06, s0 + w * .46 - .06, yy, yy + .035, .062) for yy in (y0 + .28, y1 - .3)]   # açık kepenkler
            if t == 'k': dc_(TH, v + .1, v + 1.3, .06, y1, .06, (.66, .52, .42)); [dc_('koyu', v + .1, v + 1.2, yy, yy + .06, .075) for yy in (.45, 1.75)]; dc_(PK, u - .15, v + .15, 0, .06, .7, (.9, .88, .84))   # dışa açık kapı ve eşik
        if t:
            bx(u, v, 0, y0); bx(u, v, y1, h); cc = 'krem' if t == 'p' else 'tahta'
            if t != 'a': cb(cc, u - .07, u, y0, y1 + .07); cb(cc, v, v + .07, y0, y1 + .07); cb(cc, u - .07, v + .07, y1, y1 + .07)
            if t == 'p': cb('krem', u - .1, v + .1, y0 - .05, y0, .09)
            NODES.append(((p0 + p1) / 2, m) if al else (m, (p0 + p1) / 2)) if y0 < .1 else None
            if y0 < .1:
                for d in (-1.35, 1.35): NODES.append((((p0 + p1) / 2 + d, m) if al else (m, (p0 + p1) / 2 + d)))
        q = v
EVN = [0]; KTR = [(1., 1., 1.), (.78, .74, .74), (1.12, 1.08, .98), (.74, .84, .90), (.92, .88, .82), (.58, .68, .74)]; KPR = ['yesil', 'mavi', 'bordo', 'tahta', 'yesil', 'koyu']
def ev(x0, z0, x1, z1, kapi, pen, c=(214, 206, 190), cat=(.62, .28, .22), yon=None, h=2.9, tex=GP, g=.5):
    """İçine girilen köy evi. kapi / pen: (yüz, konum) listeleri."""
    i_ = EVN[0] % 6; EVN[0] += 1; cat = KTR[i_]
    for f in 'nsew': duvar5(f, x0, z0, x1, z1, h, tex, c, [(p, 1.5, 0, 2.25, 'k') for q, p in kapi if q == f] + [(p, 1.3, 1.0, 2.1, 'p') for q, p in pen if q == f], etek=KPR[i_])
    B(TH, x0 + .02, -.1, z0 + .02, x1 - .02, .05, z1 - .02, (176, 160, 140)); B(TH, x0 + .1, h - .08, z0 + .1, x1 - .1, h - .001, z1 - .1, (150, 138, 122))
    t = cati5(x0, z0, x1, z1, h, yon or ('x' if x1 - x0 > z1 - z0 else 'z'), g, cat, tex, [v / 200 for v in c], ust=KR); xb, zb = x0 + (x1 - x0) * .25, z0 + (z1 - z0) * .3; vbox(BR, xb - .32, h + .2, zb - .32, xb + .32, t + .55, zb + .32); cbox('koyu', xb - .38, t + .55, zb - .38, xb + .38, t + .65, zb + .38, skip='')
def depo5(x0, z0, x1, z1, h, kapi, c, cat, tex=FW, yon='x', ad=None, g=.36):
    """Büyük ambar: geniş kapılar, tavanı açık makas çatı."""
    for f in 'nsew': duvar5(f, x0, z0, x1, z1, h, tex, c, [(p, w, 0, min(3.6, h - .4), 'a') for q, p, w in kapi if q == f], .26)
    for f, p, w in kapi:
        for s in (-1, 1): q = p + s * w / 2; k = {'n': (q - .1, z0 - .06, q + .1, z0 + .32), 's': (q - .1, z1 - .32, q + .1, z1 + .06), 'w': (x0 - .06, q - .1, x0 + .32, q + .1), 'e': (x1 - .32, q - .1, x1 + .06, q + .1)}[f]; cbox('sari', k[0], 0, k[1], k[2], min(3.6, h - .4), k[3], skip='')
    B(BE, x0 + .02, -.1, z0 + .02, x1 - .02, .04, z1 - .02, (165, 162, 156)); t = cati5(x0, z0, x1, z1, h, yon, g, cat, tex, [v / 200 for v in c]); a0, a1, b0, b1 = (x0, x1, z0, z1) if yon == 'x' else (z0, z1, x0, x1); P = (lambda a, y, b: (a, y, b)) if yon == 'x' else (lambda a, y, b: (b, y, a)); m = (b0 + b1) / 2
    for a in np.arange(a0 + 3, a1 - 2, 4.): [bagla(P(a, h + .02, b0 + .2), P(a, h + .02, b1 - .2), .12, 'tahta'), bagla(P(a, h, m), P(a, t - .1, m), .10, 'tahta')]; [bagla(P(a, h, m + s * (b1 - b0) * .25), P(a, t - .1, m), .08, 'tahta') for s in (-1, 1)]
    if ad: lab(ad[0], *ad[1:], (.95, .94, .9), .05)
def saman(x, z, yon=0, k=1.):
    """Yuvarlak saman balyası."""
    r = .72 * k; L = 1.25 * k; n = 14; t = np.linspace(0, 2 * np.pi, n + 1); d = f3((1, 0, 0)) if yon == 0 else f3((0, 0, 1)); s = f3((0, 0, 1)) if yon == 0 else f3((1, 0, 0)); o = f3((x, r, z)); tube(CI, [o - d * L / 2, o + d * L / 2], r, (1.36, 1.12, .68), n)
    for q in (-1, 1): add(CI, 0, [o + d * q * L / 2] + [o + d * q * L / 2 + (s * math.cos(a) + f3((0, 1, 0)) * math.sin(a)) * r for a in t], d * q, [(.5, .5)] + [(.5 + .35 * math.cos(a), .5 + .35 * math.sin(a)) for a in t], (1.2, .98, .58), [v for i in range(n) for v in ((0, i + 1, i + 2) if (q > 0) == (yon == 1) else (0, i + 2, i + 1))])
    a, b = (L / 2, r * .85) if yon == 0 else (r * .85, L / 2); solid(x - a, 0, z - b, x + a, r * 1.85, z + b)
def cit(pts, h=1.05):
    """Tahta çit: arasından ateş edilir, üstünden atlanır."""
    for p, q in zip(pts, pts[1:]):
        p, q = f3((p[0], 0, p[1])), f3((q[0], 0, q[1])); L = np.linalg.norm(q - p); n = max(1, round(L / 2.2)); [cbox('tahta', *(v - (.06, 0, .06)), *(v + (.06, h, .06)), skip='b') for v in (p + (q - p) * i / n for i in range(n + 1))]
        for y in (.42, .82): bagla(p + (0, y, 0), q + (0, y, 0), .055, 'tahta')
        solid(min(p[0], q[0]) - .06, .30, min(p[2], q[2]) - .06, max(p[0], q[0]) + .06, .95, max(p[2], q[2]) + .06)
def yikik(x0, z0, x1, z1, H, tex=BR, c=(205, 196, 186)):
    """Yıkık duvar: çarpışması yarım metrelik parçalar; üstü tuğla tuğla kopmuş görünür, dibinde dökülmüş tuğlalar."""
    al = x0 == x1; L = (z1 - z0) if al else (x1 - x0); n = len(H); s = L / n; cc = [v / 200 for v in c]
    P = (lambda u, y, v: (x0 + v, y, u)) if al else (lambda u, y, v: (u, y, z0 + v)); q_ = TS[tex]
    def ku(a, b, h):   # tuğla sırası parçadan parçaya kesintisiz sürer
        for s_ in (-1, 1): dq(tex, P(a, 0, s_ * .2), P(b, 0, s_ * .2), P(b, h, s_ * .2), P(a, h, s_ * .2), (s_, 0, 0) if al else (0, 0, s_), cc, [(a / q_ % 8, 0), (a / q_ % 8 + (b - a) / q_, 0), (a / q_ % 8 + (b - a) / q_, -h / q_), (a / q_ % 8, -h / q_)])
        for e, d in ((a, -1), (b, 1)): dq(tex, P(e, 0, -.2), P(e, 0, .2), P(e, h, .2), P(e, h, -.2), (0, 0, d) if al else (d, 0, 0), cc, [(0, 0), (.4 / q_, 0), (.4 / q_, -h / q_), (0, -h / q_)])
        dq(tex, P(a, h, -.2), P(b, h, -.2), P(b, h, .2), P(a, h, .2), (0, 1, 0), [v * .92 for v in cc], [(a % 1, 0), (a % 1 + (b - a) / q_, 0), (a % 1 + (b - a) / q_, .4 / q_), (a % 1, .4 / q_)])
    for i, h in enumerate(H):
        if h <= 0: continue
        a = (z0 if al else x0) + i * s; solid(*((x0 - .2, 0, a, x0 + .2, h, a + s) if al else (a, 0, z0 - .2, a + s, h, z0 + .2)))
        l, r_ = (H[i - 1] if i else h), (H[i + 1] if i < n - 1 else h)
        for j in range(3): t = (j + .5) / 3; k = (l + (h - l) * (t * 2)) * .5 + h * .5 if t < .5 else h * .5 + (h + (r_ - h) * (t * 2 - 1)) * .5; k = h if h > 2.7 and min(l, r_) > 2.7 else k + Y6(-.20, .16); ku(a + s * j / 3, a + s * (j + 1) / 3, max(.15, round(k / .075) * .075))
        for _ in range(2 if h < 2. else 0): u, v = a + Y6(0, s), Y6(.25, .8) * (1 if r6.random() < .5 else -1); q = Y6(0, 180); rbox('pas', -.11, 0, -.055, .11, .07, .055, r=.008, col=(1.05, .8, .72), F=(x0 + v, u, q) if al else (u, z0 + v, q))
def moloz(x, z, r=.8, k=9):
    for _ in range(k): a, q, s = Y5(0, 6.28), Y5(0, r), Y5(.10, .26); rbox('gri', -s, 0, -s * .7, s, s * 1.1, s * .7, r=.03, col=(.95, .82, .72), F=(x + q * math.cos(a), z + q * math.sin(a), Y5(0, 180)))
def cali(x, z, r=.55): leafs((x, r * .55, z), (r, r * .55, r), 9, .75 * r / .55, (1.05, 1.1, .8))
def agac5(x, z, h=6., r=2.1):
    """Geniş yapraklı ağaç: birkaç yaprak öbeği; dalların altı göz hizasının üstünde kalır."""
    q = [(x, -.1, z)]; dx, dz = r6.uniform(-.3, .3, 2)
    for t in (.3, .52): q.append((x + dx * t * 2, h * t, z + dz * t * 2))
    tube(TH, q, .21, (.78, .72, .66), 9, .12); top = f3(q[-1]); t0 = Y6(.82, 1.08); renk = (.84 * t0 * Y6(.94, 1.12), 1.00 * t0, .74 * t0); o = Y6(0, 6.28); K = [(top + (0, h * .30, 0), (r * .80, h * .20, r * .80), 42)]
    for i in range(5): a = o + i * 1.2566 + Y6(-.25, .25); e = top + (math.cos(a) * r * .62, h * Y6(.10, .26), math.sin(a) * r * .62); tube(TH, [top - (0, .35 * (i % 3), 0), (top + e) / 2 + (0, .12, 0), e], .065, (.62, .56, .50), 5, .02); w = Y6(.42, .56); K.append((e + (0, .15, 0), (r * w, h * .15, r * w), 19))
    for c_, r_, n in K: leafs(c_, r_, n, 1.12, renk)
    solid(x - .17, 0, z - .17, x + .17, h * .6, z + .17)
def kaya(x, z, r, h, y0=0., kati=True):
    """Yuvarlak hatlı, üstü yosunlu kaya; çarpışması kutu."""
    nj, ni = 12, 6; o = r6.uniform(0, 6.28, 6); P = np.zeros((ni + 1, nj, 3)); yan = Y6(.88, 1.12)
    for i in range(ni + 1):
        f = i / ni * 1.5708
        for j in range(nj):
            a = 2 * math.pi * j / nj; b = 1 + .10 * math.sin(2 * a + o[0]) + .10 * math.sin(3 * a + o[1] + 2 * f) + .07 * math.sin(5 * a + o[2] - 3 * f); q = r * b * max(.0, math.cos(f)) ** .62; P[i, j] = (x + q * math.cos(a) * yan, y0 - .06 + h * (math.sin(f) ** .85) * (1 + .09 * math.sin(2 * a + o[3]) * math.cos(f) + .05 * math.sin(4 * a + o[4])), z + q * math.sin(a) / yan)
    V = P.reshape(-1, 3); T_ = [t for i in range(ni) for j in range(nj) for a, b, c, d in ((i * nj + j, i * nj + (j + 1) % nj, (i + 1) * nj + (j + 1) % nj, (i + 1) * nj + j),) for t in ((a, c, b), (a, d, c))]; N = np.zeros_like(V)
    for a, b, c in T_: n = np.cross(V[b] - V[a], V[c] - V[a]); N[a] += n; N[b] += n; N[c] += n
    N[-nj:] = N[-nj:].sum(0); N /= np.linalg.norm(N, axis=1, keepdims=True) + 1e-9; N = N if N[-1, 1] > 0 else -N; g = Y6(.88, 1.08); C = np.array([(f3((.66, .65, .62)) * (1 - m_) + f3((.46, .54, .30)) * m_) * g * (.62 + .38 * min(1, (v[1] - y0) / .5)) for v, n in zip(V, N) for m_ in (float(np.clip((n[1] - .62) * 2.4 + .35 * math.sin(v[0] * 3 + o[5]) + .2 * math.sin(v[2] * 4), 0, .85)),)])
    U = np.stack([(V[:, 0] - V[:, 2] * .6) / 1.9, (V[:, 1] * 1.1 + V[:, 2] * .5) / 1.9], 1); add(GP, 0, V, N, U, C, np.array(T_)[:, ::-1] if np.dot(np.cross(V[T_[0][1]] - V[T_[0][0]], V[T_[0][2]] - V[T_[0][0]]), N[T_[0][0]]) < 0 else T_)
    if kati: solid(x - r * .72, 0, z - r * .72, x + r * .72, h * .92, z + r * .72)
def cam5(x, z, h=8.): cam(x, z, h, 0., True, 7, 6)
def masa(x, z, al=False):
    a, b = (.35, .7) if al else (.7, .35); vbox(TH, x - a, .74, z - b, x + a, .8, z + b, (.9, .78, .66), skip=''); [cbox('tahta', x + s * (a - .06) - .03, .05, z + t * (b - .06) - .03, x + s * (a - .06) + .03, .74, z + t * (b - .06) + .03, skip='tb') for s in (-1, 1) for t in (-1, 1)]; solid(x - a, 0, z - b, x + a, .8, z + b)
def yatak(x, z, al=False):
    a, b = (.45, 1.) if al else (1., .45); cbox('tahta', x - a, .05, z - b, x + a, .38, z + b, skip='b'); cbox('krem', x - a + .03, .38, z - b + .03, x + a - .03, .55, z + b - .03, skip='b'); cbox('mavi', *((x - a + .02, .4, z - b * .3, x + a - .02, .58, z + b - .02) if al else (x - a * .3, .4, z - b + .02, x + a - .02, .58, z + b - .02)), skip='b'); solid(x - a, 0, z - b, x + a, .6, z + b)
def dolap(x0, z0, x1, z1, h=1.9): vbox(TH, x0, .05, z0, x1, h, z1, (.62, .50, .40)); solid(x0, 0, z0, x1, h, z1)
SD = lambda *a, **k: sandiklar(*a, kar=False, **k)

# ---------------- KÖY (orta) ----------------
ev(63.6, 63.2, 73.0, 70.6, [('s', 70.4), ('e', 66.4)], [('s', 66.2), ('n', 66.4), ('n', 70.2), ('w', 67.)], (222, 208, 180)); masa(67.4, 65.2); yatak(65.4, 69.6); dolap(71.4, 63.5, 72.6, 64.1)
ev(87.2, 62.4, 96.8, 69.8, [('s', 89.6), ('w', 65.8)], [('s', 93.6), ('n', 90.), ('n', 94.), ('e', 66.)], (196, 206, 206), (.30, .38, .48)); masa(93.8, 64.4); yatak(95.6, 68., True); dolap(88., 62.7, 89.2, 63.3)
ev(63.2, 88.6, 71.2, 97.6, [('n', 65.6), ('e', 94.8)], [('n', 69.), ('e', 91.2), ('w', 91.), ('w', 95.2), ('s', 67.)], (210, 190, 176), (.50, .34, .24)); masa(69.6, 97. - .6); dolap(63.5, 95.8, 64.1, 97.2); yatak(64.8, 90.8 + 1.6, True)
ev(88.6, 88.8, 98.0, 96.4, [('n', 91.), ('w', 93.6)], [('n', 95.), ('e', 92.4), ('s', 91.4), ('s', 95.2)], (226, 220, 204), (.34, .42, .32)); masa(94.4, 92.4, True); dolap(96.4, 95.4, 97.6, 96.1); lab('BAKKAL', 94.9, 2.28, 88.8, 'n', 2., (.7, .2, .14), .05)
lathe(PK, 80, 80, [(0, 1.5), (.85, 1.5), (.95, 1.42), (.95, 1.1), (.3, 1.05)], (.95, .92, .86), n=22); lathe('esya', 80, 80, [(.55, 1.1), (.56, 0)], n=14, uv=SWU['su']); solid(78.7, 0, 78.7, 81.3, .95, 81.3)   # taş kuyu
for s in (-1.25, 1.25): cbox('tahta', 80 + s - .08, .9, 79.92, 80 + s + .08, 2.7, 80.08, skip='b')
tube('esya', [(78.7, 2.2, 80), (81.3, 2.2, 80)], .07, uv=SWU['tahta'], n=8); cati5(78.7, 79.2, 81.3, 80.8, 2.65, 'x', .6, (.5, .26, .2), TH, (.7, .6, .5), .25); SOL[-1:] = []
wall(74.4, 72.4, 74.4, 76.2, h=1.05, tex=PK, col=(200, 192, 180)); wall(85.6, 84., 85.6, 87.4, h=1.05, tex=PK, col=(200, 192, 180)); wall(85.8, 73.4, 89.6, 73.4, h=1.05, tex=PK, col=(200, 192, 180)); wall(70.6, 86.2, 74.6, 86.2, h=1.05, tex=PK, col=(200, 192, 180))
car(0, 84.8, 77.2 - 1.4, False); car(1, 74.6, 91.6, True, True); bench(76.4, 75.2, y=0.); SD(76.6, 65.8, 1, 2, 1); SD(98.6, 74.4, 1, 2, 1, True); barrel((73.7, 69.4), (86.6, 71.), (98.7, 90.2)); trash(87.8, 87.9, 0.); odun(60.4, 91.8, 6, 3, 1.9); SD(60.4, 71.2, 1, 1, 1)
for x, z in ((75.6, 60.4), (60.6, 66.4), (99.6, 68.6), (74.8, 100.4), (100.6, 94.6), (60., 86.4)): agac5(x, z, Y5(5.4, 7.), Y5(1.7, 2.3))
def su_kulesi(x, z, h=9.):
    for a in (-1.4, 1.4):
        for b in (-1.4, 1.4): bagla((x + a, 0, z + b), (x + a * .8, h, z + b * .8), .16, 'gri'); solid(x + a - .14, 0, z + b - .14, x + a + .14, h, z + b + .14)
        for y in (2.2, 5.2): bagla((x + a, y, z - 1.35), (x + a, y + 2.6, z + 1.35), .07, 'gri'); bagla((x - 1.35, y, z + a), (x + 1.35, y + 2.6, z + a), .07, 'gri')
    lathe(PA, x, z, [(h - .1, 0), (h, 2.), (h + 2.8, 2.), (h + 3.7, .1), (h + 3.72, 0)], (.92, .78, .66), n=20); solid(x - 1.7, h, z - 1.7, x + 1.7, h + 2.8, z + 1.7); lab('NEXUS', x, h + .9, z + 2., 's', 2.4, (.95, .95, .9), .06)
su_kulesi(101.8, 83.4 + 3.2)
# ---------------- AMBAR (kuzey) ----------------
depo5(68., 27., 92., 41., 5.2, [('s', 80., 5.), ('w', 34., 4.4), ('e', 34., 4.4)], (150, 160, 166), (.34, .42, .46), ad=('AMBAR', 80, 4.0, 41., 's', 4.4))
SD(70.6, 28.2, 2, 2, 1); SD(70.8, 38.2, 1, 1, 1); SD(86.6, 28.4, 2, 1, 1); SD(86.8, 28.45, 1, 1, 1, y=.74); SD(77.6, 32.6, 1, 2, 1); SD(83.4, 34.4, 1, 1, 1, True); forklift(74.4, 30.4); SD(88.4, 38.4, 1, 2, 1); ammo(79.2, 28.4, 3); ammo(80.4, 28.4, 2); tyres(91., 30.2, 5); barrel((68.9, 31.), (69., 31.8), (91.2, 37.2)); SD(76.2, 37.4, 1, 1, 1, True)
kont(58.2, 30.2, (.62, .20, .15), True, ad='KARADENİZ'); acik(98.4, 29.4, (.22, .42, .32), True); kont(64.2, 44.4, (.17, .33, .52), ad='NEXUS LINE'); barrier(86.2, 45.6, 2); barrier(72.4, 48.6, 2); car(3, 95.4, 46.6, False); torba(83.4, 53.4, 3.7, 6); torba(70.4, 55.4, 3.1, 6)
tank(62.2, 37.8, 1.9, 3.4, 'YAKIT'); barrel((59.4, 40.2), (60., 40.8))
# ---------------- KONTEYNER SAHASI (doğu) ----------------
istif(112.6, 68.6, [[2, 1], [1, 2]]); acik(127.6, 66.4, (.72, .50, .16), True); istif(112.4, 85.6, [[1, 1], [2, 1]]); kont(126.4, 77.4, (.17, .33, .52), True, ad='DENİZHAN'); istif(131.6, 76.4, [[2]], True); kont(121.2, 91.4, (.62, .20, .15), ad='POYRAZ LOJİSTİK'); acik(107.2, 74.6, (.46, .47, .48)); kont(131.8, 86.4, (.22, .42, .32), True, ad='NEXUS LINE')
SD(120.4, 76.2, 1, 2, 1); SD(119.2, 82.6, 2, 1, 1); SD(108.4, 84.6, 1, 1, 1, True); barrier(105.4, 88.6, 2); barrel((125.4, 74.4), (125.6, 86.6), (118.4, 73.8)); tyres(124.2, 84.2, 5); forklift(121.8, 72.2); direk(118.6, 79.8 + 4.); tir(119.6, 63.4, (.72, .50, .16)); ammo(130.2, 73.4, 2)
# ---------------- KARAKOL (güney) ----------------
cadir(68.4, 118.4, 73., 125.6, 'z'); cadir(87.4, 118.8, 92., 126., 'z'); cadir(76.8, 129.6, 84., 134., 'x'); kule(66.2, 131.2); kule(94.6, 113.6)
for x, z in ((69.3, 120.6), (69.3, 123.4), (91.1, 121.)): yatak(x, z, True)
torba(76.2, 114.8, 3.1, 6); torba(82.4, 119.4, 3.7, 6); torba(74.6, 126.4, 3.1, 6, True); torba(85.4, 128.2, 3.1, 6, True); torba(63.4, 118.4, 3.7, 6, True); torba(96.6, 121.4, 3.7, 6, True); bariyer(88., 134.8, 2); SD(78.4, 121.6, 1, 2, 1, True); SD(84.4, 123.6, 1, 1, 1); ammo(71.8, 119.6, 3); ammo(88.4, 125., 2); ammo(80.4, 132.8, 2); barrel((86.2, 116.6), (86.9, 116.9), (74.2, 131.))
tube('esya', [(80.6, 0, 124.6), (80.6, 8.6, 124.6)], .06, uv=SWU['acik'], n=7, r2=.035); solid(80.5, 0, 124.5, 80.7, 5, 124.7); FL = [(80.64 + i * .3, 0, 124.6 + .09 * math.sin(i * 1.5)) for i in range(7)]
for p, q in zip(FL, FL[1:]): [quad('esya', (p[0], 7.1, p[2]), (q[0], 7.1, q[2]), (q[0], 8.4, q[2]), (p[0], 8.4, p[2]), uv=[SWU['bordo']] * 4, n=(0, 0, s)) for s in (1, -1)]
car(1, 97.6, 128.6, True); lab('KARAKOL', 80, .4, 114.4, 'n', .01)
# ---------------- ÇİFTLİK (batı) ----------------
depo5(28.4, 66.4, 42.4, 76.4, 3.9, [('e', 71.4, 4.2), ('w', 71.4, 3.4)], (176, 74, 60), (.36, .36, .38), TH, 'x', ('ÇİFTLİK', 42.4, 3.55, 71.4, 'e', 3.4), .5)
saman(30.6, 68.2); saman(32.4, 68.2); saman(31.5, 74.8); saman(38.6, 68.); SD(39.6, 74.2, 1, 2, 1); SD(35.4, 74.8, 1, 1, 1); tyres(29.4, 73.8 - .2, 3)
ev(30.2, 86.8, 38.8, 94.2, [('n', 35.8), ('e', 91.6)], [('n', 32.4), ('w', 90.4), ('s', 34.4), ('e', 88.6)], (220, 214, 198), (.44, .30, .22)); masa(32.6, 92.4); yatak(31.6, 88.4); dolap(37.2, 93.3, 38.4, 93.9)
cit([(24.8, 50.6), (41.4, 50.6)]); cit([(24.8, 63.6), (34.4, 63.6)]); cit([(41.4, 50.6), (41.4, 58.8)]); cit([(44.6, 87.2), (44.6, 95.6)]); cit([(26., 97.6), (37., 97.6)])
for x, z, q in ((28.2, 54.6, 0), (33.6, 58.4, 1), (37.6, 53.4, 0), (47.4, 71.2, 1), (45.2, 74.6, 0), (52.4, 66.2, 0), (24.6, 84., 1), (54.6, 87.4, 1), (48.6, 92.2, 0)): saman(x, z, q)
for i in range(6):   # tarla: toprak sırtlar ve üstünde ekin (diz boyu: kimse saklanamaz)
    z = 52.2 + i * 2.
    for s_ in (-1, 1): dq(GP, (25.2, 0, z + s_ * .42), (40.8, 0, z + s_ * .42), (40.8, .13, z), (25.2, .13, z), (0, .9, s_ * .4), (.44, .355, .28))
    for x in np.arange(25.6, 40.6, .62):
        a = Y6(0, 3.14); k = Y6(.8, 1.1); w = .33
        for q in (a, a + 1.57): d = f3((math.cos(q) * w, 0, math.sin(q) * w)); p = f3((x + Y6(-.1, .1), .08, z)); quad('yaprak', p - d, p + d, p + d + (0, .46, 0), p - d + (0, .46, 0), uv=[(0, 1), (1, 1), (1, 0), (0, 0)], col=(1.02 * k, 1.05 * k, .52 * k), flag=1, n=(0, 1, 0))
car(3, 46.8, 83.6, False, True); odun(40.4, 86.6, 6, 3, 1.9); SD(27.2, 79.6, 1, 2, 1); wall(56.4, 72.8, 56.4, 76.4, h=1.05, tex=PK, col=(200, 192, 180)); barrel((43.2, 67.4), (43.3, 75.8))
# ---------------- ORMAN (kuzeybatı) ----------------
ev(44.2, 32.6, 51.6, 39.4, [('s', 46.4), ('e', 35.6)], [('n', 47.8), ('w', 36.), ('s', 49.4)], (150, 118, 90), (.30, .30, .30), tex=TH); masa(49.6, 33.8); yatak(45.2, 34.2, True)
for x, z in ((36.4, 44.2), (41.8, 41.), (39.2, 48.4), (45.6, 46.), (50.6, 44.4), (55.4, 40.8), (52.4, 50.2), (47.2, 52.6), (56.6, 47.2), (40.6, 35.6), (54.8, 30.6), (48.8, 28.8), (59.8, 52.8), (52.8, 57.4), (33.8, 41.2), (62.4, 27.4), (46., 57.8), (57.6, 58.)): cam5(x, z, Y5(7., 10.5))
for x, z, r, h in ((43.6, 49.6, 1.3, 1.5), (54.2, 45.2, 1.1, 1.2), (49.2, 48.4, 1., 1.1), (37.4, 38.8, 1.2, 1.4), (57.8, 55., 1.1, 1.3)): kaya(x, z, r, h)
odun(52.8, 36.2, 7, 4); odun(42., 44.6 - .4, 5, 3, 1.8)
# ---------------- TEPE KAYALIĞI VE VERİCİ (kuzeydoğu) ----------------
def verici(x, z, h=30.):
    for a, b in ((-1, -1), (1, -1), (1, 1), (-1, 1)): bagla((x + a * 1.2, 0, z + b * 1.2), (x + a * .25, h, z + b * .25), .13, 'kirmizi'); solid(x + a * 1.2 - .14, 0, z + b * 1.2 - .14, x + a * 1.2 + .14, 6, z + b * 1.2 + .14)
    for i in range(10):
        k = lambda y: 1.2 - .95 * y / h; y0, y1 = 1.9 + i * 2.8, 1.9 + (i + 1) * 2.8; c = 'beyaz' if i % 2 else 'kirmizi'
        for (a, b), (c_, d) in (((-1, -1), (1, -1)), ((1, -1), (1, 1)), ((1, 1), (-1, 1)), ((-1, 1), (-1, -1))): bagla((x + a * k(y0), y0, z + b * k(y0)), (x + c_ * k(y1), y1, z + d * k(y1)), .06, c); bagla((x + a * k(y0), y0, z + b * k(y0)), (x + c_ * k(y0), y0, z + d * k(y0)), .06, c)
    lathe('esya', x, z, [(h - .2, .02), (h, .22), (h + .3, .22), (h + .5, .02)], n=8, uv=SWU['kirmizi'])
verici(115.4, 42.)
depo5(105.2, 36.4, 111.2, 42.8, 2.7, [('s', 108.2, 1.8), ('w', 38.8, 1.6)], (188, 186, 178), (.36, .36, .34), PC, 'x', ('DUR', 108.2, 2.3, 42.8, 's', .9), .2); ammo(106.2, 37.4, 3); SD(109.4, 37.2, 1, 1, 1)
for x, z, r, h in ((104.6, 48.6, 1.7, 2.1), (110.4, 52.4, 2., 2.4), (119.8, 49.8, 1.8, 2.2), (122.2, 43.4, 1.4, 1.5), (118.4, 36.6, 1.7, 2.), (103.8, 56.8, 1.4, 1.5), (113.8, 58.2, 1.6, 1.9), (124.8, 55.6, 1.8, 2.2), (98.8, 52.6, 1.2, 1.3), (107.8, 60.8, 1.1, 1.2), (109.6, 30.4, 1.5, 1.7), (120.4, 58.6, 1., 1.1)): kaya(x, z, r, h)
for x, z in ((106.8, 54.4), (117., 54.6), (112.4, 47.4), (101.4, 43.6), (124.2, 49.4), (114.4, 32.8), (102.8, 34.4), (99.8, 60.2)): cam5(x, z, Y5(6.5, 9.))
# ---------------- HARABE (güneydoğu) ----------------
yikik(108.4, 106.4, 118.4, 106.4, [2.8, 2.8, 2.6, 2.2, 1.4, .8, 0, 0, 0, .9, 1.6, 2.4, 2.8, 2.8]); yikik(108.4, 106.6, 108.4, 115.6, [2.8, 2.4, 1.2, 0, 0, 0, 1., 1.8, 2.2, 2.6, 2.6]); yikik(118.4, 106.6, 118.4, 118.6, [2.8, 2.8, 2.2, 1.2, .9, 0, 0, 0, 1., 1.1, 1.9, 2.5, 2.8]); yikik(108.4, 118.8, 118.4, 118.8, [0, 0, 1.2, 1.9, 2.6, 2.6, 1.5, 0, 0, 0, 1.1, 2.1, 2.8])
yikik(113.4, 109.6, 113.4, 114.4, [1.1, 1.9, 2.3, 1.7, 1., .9]); yikik(122.4, 109.4, 127.2, 109.4, [.9, 1.7, 2.3, 2.3, 1.2, .8]); yikik(104., 121.2, 104., 126., [.8, 1.3, 2.1, 1.8, 1., .9]); yikik(100.8, 112.8, 104.6, 112.8, [1.3, 2., 1.5, .9])
for x, z in ((111., 107.4), (115.2, 111.8), (117.4, 113.4), (110.8, 118.), (109.4, 111.), (124.6, 110.4), (105., 123.2)): moloz(x, z)
SD(115.6, 115.6, 1, 2, 1, True); SD(110.6, 113.8, 1, 1, 1); barrel((117.4, 108.), (109.4, 117.4))
for x, z in ((122.4, 117.4), (106.4, 102.6), (127.6, 102.4), (112.8, 124.6), (120.2, 100.8), (98.8, 104.8), (101.6, 131.4)): agac5(x, z, Y5(5.6, 7.4), Y5(1.9, 2.5))
for x, z, r, h in ((124.4, 104.8, 1.2, 1.4), (118.2, 124., 1.3, 1.5), (108.6, 128.2, 1.2, 1.3), (131.4, 98.6, 1.3, 1.5)): kaya(x, z, r, h)
# ---------------- DÜŞEN HELİKOPTER VE BAHÇE (güneybatı) ----------------
heli(45.2, 112.4); SD(49.8, 116.6, 1, 2, 1); SD(40.4, 116.4, 1, 1, 1, True); barrel((51.4, 109.2), (38.2, 109.6)); ammo(47.2, 116.2, 3); torba(42.2, 105.6, 3.7, 6); torba(53.8, 112.6, 3.1, 6, True)
for x in (34.4, 40.2, 46., 51.8, 57.6):
    for z in (99.6, 121.4, 127.2):
        if math.hypot(x - CX, z - CZ) < 63 and (x, z) != (57.6, 99.6): agac5(x + Y5(-.8, .8), z + Y5(-.8, .8), Y5(4.6, 5.6), Y5(1.5, 1.9))
for x, z, r, h in ((36.2, 104.4, 1.2, 1.4), (55.8, 103.6, 1.1, 1.2), (60.4, 125.4, 1.3, 1.5), (49.2, 124.4, 1., 1.1), (33.4, 114.8, 1.2, 1.4)): kaya(x, z, r, h)
wall(58.4, 114.2, 58.4, 118.6, h=1.05, tex=PK, col=(200, 192, 180)); saman(62.2, 105.8, 0); SD(65.4, 109.4, 1, 1, 1)
# ---------------- ara siperler, çalılar, sahil ----------------
for x, z, r, h in ((71.6, 57.2, 1.1, 1.3), (91.4, 56.2, 1.2, 1.4), (104.6, 97.4, 1.2, 1.4), (88.6, 104.2, 1.1, 1.2), (69.8, 105., 1.2, 1.4), (55.8, 95.4 + 2.2, 1.1, 1.2), (23.6, 70.6, 1.2, 1.4), (101.4, 23.8 + 3., 1.2, 1.4), (76.8, 21.8, 1.3, 1.5), (136.2, 71.2, 1.2, 1.4), (134.6, 95.6, 1.1, 1.2), (74.4, 138.4, 1.1, 1.3), (22.8, 91.2, 1.1, 1.2)): kaya(x, z, r, h)
for i in range(120):
    a, q = Y5(0, 6.283), 70 * math.sqrt(Y5(.02, 1)); x, z = CX + q * math.cos(a), CZ + q * math.sin(a)
    if agirlik([(x, z)])[0][:2].max() > .25 or any(b[0] - 1. < x < b[3] + 1. and b[2] - 1. < z < b[5] + 1. and b[3] - b[0] < 60 for b in SOL): continue
    cali(x, z, Y5(.35, .6))
for i in range(26):   # kumsal: gazın içindeki kayalar ve çamlar
    a = i / 26 * 6.283 + Y5(-.08, .08); q = Y5(66, 76); x, z = CX + q * math.cos(a), CZ + q * math.sin(a); (kaya(x, z, Y5(.8, 1.7), Y5(.7, 1.6)) if i % 3 else cam5(CX + 66.5 * math.cos(a), CZ + 66.5 * math.sin(a), Y5(6, 9)))
def dolu(x, z, d=.1): return any(b[0] - d < x < b[3] + d and b[2] - d < z < b[5] + d and b[1] < .5 and b[3] - b[0] < 100 for b in SOL)
# burunlardaki ağaçlık (oyun alanının dışında) ve denizdeki kayalar
for i in range(64):
    a = Y6(0, 6.283); k = float(kiyi(a)); q = Y6(69, k - 4.5) if k > 80 else 0
    x, z = CX + q * math.cos(a), CZ + q * math.sin(a)
    if q and max(x, z) < 158: (cam(x, z, Y6(6, 10), 0., True, 6, 6) if i % 4 else agac5(x, z, Y6(5, 7), Y6(1.7, 2.3)))
for a, q, r_, h in ((.95, 10, 2.6, 3.4), (1.08, 14, 1.5, 2.), (2.3, 9, 2.2, 3.), (2.42, 15, 3., 4.4), (2.55, 11, 1.4, 1.9), (3.6, 10, 2.4, 3.2), (3.72, 16, 1.6, 2.2), (4.5, 12, 2.8, 3.8), (5.3, 9, 1.8, 2.6), (5.42, 14, 2.8, 4.), (.45, 11, 1.7, 2.4)): q += float(kiyi(a)); kaya(CX + q * math.cos(a), CZ + q * math.sin(a), r_, h, -2.2, False)
# elektrik direkleri: yol kenarında, köyü ambara, çiftliğe ve sahaya bağlar
def bos(x, z):
    for q in np.arange(0, 6, .4):
        for a in np.arange(0, 6.28, .5):
            u, v = x + q * math.cos(a), z + q * math.sin(a)
            if not dolu(u, v, .75) and agirlik([(u, v)])[0][0] < .45: return u, v
    raise SystemExit('direk yeri yok')
def elektrik(D_, al):
    T_ = [bos(*p) for p in D_]
    for x, z in T_:
        tube(TH, [(x, -.1, z), (x, 7.4, z)], .15, (.60, .52, .44), 8, .10); solid(x - .15, 0, z - .15, x + .15, 5, z + .15); cbox('tahta', *((x - .07, 6.75, z - .95, x + .07, 6.9, z + .95) if al else (x - .95, 6.75, z - .07, x + .95, 6.9, z + .07)), skip='')
        for s in (-.8, 0, .8): p = (x, z + s) if al else (x + s, z); tube('esya', [(p[0], 6.88, p[1]), (p[0], 7.06, p[1])], .045, uv=SWU['beyaz'], n=5)
    for (a, b), (c, d) in zip(T_, T_[1:]):
        for s in (-.8, 0, .8): wire(*(((a, 7.05, b + s), (c, 7.05, d + s)) if al else ((a + s, 7.05, b), (c + s, 7.05, d))), .55)
elektrik([(24., 85.4), (41.8, 84.6), (58.4, 84.2), (74., 83.8), (92.4, 84.2), (107.4, 82.2)], True); elektrik([(84.4, 23.4), (84.6, 44.4), (84.2, 60.), (84.4, 74.6), (84.4, 101.4), (85.2, 115.)], False)
# yakından görünen ayrıntı (bayrak 10: 24 m içinde çizilir): ot tutamları, çiçekler, çakıllar
def tutam(x, z, h, k, sari=0.):
    P, C, I = [], [], []
    for _ in range(8):
        a, l = Y6(0, 6.283), Y6(.55, 1.) * h; b = a + 1.5708 + Y6(-.5, .5); w = Y6(.014, .026); u, v = x + math.cos(a) * h * .22, z + math.sin(a) * h * .22; g = Y6(.8, 1.15) * k; i = len(P)
        P += [(u - math.cos(b) * w, -.01, v - math.sin(b) * w), (u + math.cos(b) * w, -.01, v + math.sin(b) * w), (u + math.cos(a) * l * .45, l, v + math.sin(a) * l * .45)]; c = f3((.40 + .28 * sari, .50 + .06 * sari, .20 + .06 * sari)) * g; C += [c * .42, c * .42, c * 1.05]; I += [i, i + 1, i + 2]
    add('esya', 10, P, (0, 1, 0), [SWU['kum']] * len(P), C, I)
def cicek(x, z):
    h = Y6(.12, .24); c = [('beyaz', (1, 1, 1)), ('sari', (1.1, 1.05, .8)), ('kum', (.85, .55, 1.05))][int(lk(ns_, f3([(x, z)]))[0] * 7) % 3]; tutam(x, z, h * .8, .9)
    for a in (0, 1.05, 2.1): d = f3((math.cos(a) * .032, .006, math.sin(a) * .032)); e = f3((-math.sin(a) * .013, 0, math.cos(a) * .013)); p = f3((x, h, z)); quad('esya', p - d - e, p + d - e, p + d + e, p - d + e, uv=[SWU[c[0]]] * 4, col=c[1], flag=10, n=(0, 1, 0))
def cakil(x, z):
    s = Y6(.018, .065); t = Y6(0, 6.28); R_ = [(x + math.cos(t + i * 1.5708) * s * Y6(.8, 1.3), 0, z + math.sin(t + i * 1.5708) * s * Y6(.8, 1.3)) for i in range(4)]; o = (x, s * Y6(.6, 1.), z); g = Y6(.7, 1.15); add('esya', 10, R_ + [o], [(math.cos(t + i * 1.5708), .7, math.sin(t + i * 1.5708)) for i in range(4)] + [(0, 1, 0)], [SWU['gri']] * 5, (g, g * .97, g * .92), [0, 4, 1, 1, 4, 2, 2, 4, 3, 3, 4, 0])
nt = 0
for _ in range(9000):   # çimenlikte öbek öbek ot
    a, q = Y6(0, 6.283), 73.5 * math.sqrt(Y6(0, 1)); x, z = CX + q * math.cos(a), CZ + q * math.sin(a); t, k, _g = agirlik([(x, z)])[0]; y = float(lk(ns_, f3([(x, z)]))[0])
    if t > .42 or k > .3 or y < -.35 or dolu(x, z, .02): continue
    tutam(x, z, Y6(.12, .27) * (1.15 if y > .9 else 1), Y6(.85, 1.1), float(np.clip(lk(nb_, f3([(x, z)]))[0] * .5, 0, 1))); nt += 1
    if y > 1.15 and r6.random() < .55: cicek(x + Y6(-.4, .4), z + Y6(-.4, .4))
for b in list(SOL):   # duvar, kaya ve kasa diplerinde biten otlar
    if b[1] > .2 or b[3] - b[0] > 40 or b[4] < .4: continue
    for _ in range(int(min(26, ((b[3] - b[0]) + (b[5] - b[2])) * 2.2))):
        s = int(r6.integers(4)); x = Y6(b[0], b[3]) if s < 2 else (b[0] - .12 if s == 2 else b[3] + .12); z = Y6(b[2], b[5]) if s >= 2 else (b[2] - .12 if s == 0 else b[5] + .12); t, k, _g = agirlik([(x, z)])[0]
        if t < .6 and k < .4 and not dolu(x, z, .03): tutam(x, z, Y6(.14, .30), .95); nt += 1
for _ in range(2600):
    a, q = Y6(0, 6.283), 74 * math.sqrt(Y6(0, 1)); x, z = CX + q * math.cos(a), CZ + q * math.sin(a); t, k, _g = agirlik([(x, z)])[0]
    if (t > .5 or k > .5) and not dolu(x, z, .02): cakil(x, z)
print('ot', nt)
for a, L in ((.35, 2.6), (1.25, 1.9), (2.2, 3.), (3.3, 2.2), (4.1, 2.8), (5.6, 2.4)): q = float(kiyi(a)) - 3; x, z = CX + q * math.cos(a), CZ + q * math.sin(a); b = a + 1.3; tube(TH, [(x, .05, z), (x + math.cos(b) * L / 2, .16, z + math.sin(b) * L / 2), (x + math.cos(b) * L, .10, z + math.sin(b) * L)], .13, (.95, .90, .82), 7, .06)   # kıyıya vurmuş kütükler
for x, z, al in ((80, 146.5, True), (146.5, 80, False)):   # iskeleler
    vbox(TH, *((x - 1.2, .05, z, x + 1.2, .2, z + 16) if al else (x, .05, z - 1.2, x + 16, .2, z + 1.2)), (.9, .8, .68), skip='')
    for i in range(5):
        for s in (-1.1, 1.1): p = (x + s, z + 3 + i * 3.) if al else (x + 3 + i * 3., z + s); cbox('tahta', p[0] - .12, -2.6, p[1] - .12, p[0] + .12, .75, p[1] + .12, skip='b')
SOL[:] = [b for b in SOL if b[3] > b[0] and b[5] > b[2]]
LIGHTS = [(0., -50., 0.)] * 8; INDOOR = [-9., -9., -8., -8., 0.]
ATT = [(76.4, 82.6), (76.6, 77.8), (83.4, 82.6), (83.2, 72.6), (77.2, 85.4)]; DEF = [(80.4, 110.), (78., 110.), (82.6, 111.4), (80., 58.), (78., 58.)]; SITES = [(76., 104., 84., 112.), (74., 44., 82., 52.)]
TEX[:] = [t for t in TEX if t[0] not in ('kar', 'karyol')]
