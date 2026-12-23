# "Karlı Üs" haritasının yerleşimi (build_map2.py ... karli). x doğu, z güney. Bombayı kuran batıdan, imha eden doğudan başlar.
# Kar, dağ ve çam görüntüleri burada üretilir (hiçbiri indirilmez). Konteyner, tank, tır ve ambar araçları Demir Liman'dan alınır.
exec(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'map3_yerlesim.py'), encoding='utf8').read().split('# ---------------- zemin ----------------')[0])
W, D = 80, 64; r4 = np.random.default_rng(44); X0, Z0, X1, Z1 = 6., 6., 74., 58.
# ---------------- yazılar ----------------
I3 = Image.new('RGBA', (1024, 1024), (255, 255, 255, 0)); I3U = {}
yaz3('KARLI ÜS', 0, 1024); yaz3('NEXUS DAĞ KOMUTANLIĞI', 2, 1024)
for i, n in enumerate(('HANGAR 1', 'KIŞLA 1', 'KIŞLA 2', 'KIŞLA 3', 'RADAR', 'NEXUS', 'YAKIT', 'DUR', 'KARADENİZ', 'DENİZHAN', 'NEXUS LINE', 'POYRAZ LOJİSTİK')): yaz3(n, 4 + i, 512)
I3.save(A + '/tex/isaret4.png', optimize=True)
def lab(n, x, y, z, face, w, col=(1, 1, 1), d=.03):
    if n not in I3U: return
    u, k = I3U[n]; _, e, nn = AX[face]; o = f3((x, y, z)) + f3(nn) * d; e = f3(e); h = w / k; quad('isaret4', o - e * w / 2, o + e * w / 2, o + e * w / 2 + (0, h, 0), o - e * w / 2 + (0, h, 0), uv=u, col=col, flag=1)
RENK = [(.30, .38, .32), (.46, .47, .48), (.24, .32, .42), (.58, .30, .20), (.62, .62, .58)]
# ---------------- dokular: kar, ezilmiş karlı yol, dağ, çam ----------------
def gurultu(n, a, b, s):   # dikişsiz, a..b dalga boyu (piksel)
    f = np.fft.fft2(np.random.default_rng(s).normal(size=(n, n))); q = np.hypot(*np.meshgrid(np.fft.fftfreq(n), np.fft.fftfreq(n))) + 1e-6; h = np.real(np.fft.ifft2(f / q * (q < 1 / a) * (q > 1 / b))); return h / h.std()
def bas(a, n, q=86): Image.fromarray((np.clip(a, 0, 1) * 255).astype('u1')).save(f'{A}/tex/{n}', quality=q)
h_ = gurultu(512, 5, 200, 1) + .25 * gurultu(512, 2, 12, 2); l_ = (np.roll(h_, 2, 1) - h_) + (np.roll(h_, 2, 0) - h_); l_ /= l_.std()
kar_ = f3((.565, .590, .625)) * (1 + .035 * l_ + .02 * h_)[..., None]; kar_ += (.10 * (np.random.default_rng(3).random((512, 512)) > .996))[..., None]; bas(kar_, 'kar.jpg', 88)
as_ = np.asarray(Image.open(A + '/tex/asphalt_02.jpg').convert('RGB').resize((512, 512), Image.LANCZOS)).astype(float) / 255; as_ = as_ * .30 / as_.mean()
m_ = 1 / (1 + np.exp(-4 * (gurultu(512, 8, 160, 5) + .45 + .5 * gurultu(512, 3, 24, 6)))); bas(as_ * (1 - m_[..., None]) + kar_ * f3((.90, .89, .88)) * m_[..., None], 'karyol.jpg', 86)
for n, s in (('kar', 4.), ('karyol', 5.)): T[n] = len(TEX); TS[n] = s; TEX.append((n, s))
KY = 'karyol'
DX0, DX1, DZ0, DZ1 = -78., 158., -78., 142.; ND = 1024
def dort(a, x, z):   # dünya noktasında harita değeri
    u, v = np.clip((f3(x) - DX0) / (DX1 - DX0) * (ND - 1), 0, ND - 1.001), np.clip((f3(z) - DZ0) / (DZ1 - DZ0) * (ND - 1), 0, ND - 1.001); i, j = u.astype(int), v.astype(int); p, q = u - i, v - j; return a[j, i] * (1 - p) * (1 - q) + a[j, i + 1] * p * (1 - q) + a[j + 1, i] * (1 - p) * q + a[j + 1, i + 1] * p * q
gx_, gz_ = np.meshgrid(np.linspace(DX0, DX1, ND), np.linspace(DZ0, DZ1, ND)); d_ = np.hypot(np.maximum(0, np.maximum(X0 - gx_, gx_ - X1)), np.maximum(0, np.maximum(Z0 - gz_, gz_ - Z1)))
sm = lambda a, b, x: (lambda t: t * t * (3 - 2 * t))(np.clip((x - a) / (b - a), 0, 1))
rid = np.clip(1 - np.abs(gurultu(ND, 110, 520, 11)) * .5, 0, 1) * .8 + .1 * np.clip(gurultu(ND, 70, 160, 12) * .5 + 1, 0, 2); BH = .25 + .05 * d_ + sm(16, 78, d_) * (5 + 40 * rid ** 1.5) + sm(2, 12, d_) * .5 * gurultu(ND, 30, 120, 13) * .6
det = BH + sm(10, 40, d_) * 1.3 * gurultu(ND, 5, 40, 14); sx_ = (DX1 - DX0) / ND; gz1, gx1 = np.gradient(det, sx_); eg = np.hypot(gx1, gz1); kaya = sm(.75, 1.5, eg + .25 * gurultu(ND, 4, 30, 15)) * sm(14, 34, d_)
isik_ = np.clip(1 + .10 * (gx1 * -.51 + gz1 * -.43), .72, 1.18); bas((f3((.56, .59, .635)) * (1 - kaya[..., None]) + f3((.235, .225, .225)) * (1 + .16 * gurultu(ND, 3, 14, 16))[..., None] * kaya[..., None]) * isik_[..., None], 'dag.jpg', 86)
def dal(d, p, a, L, g, rr, kar=.5):   # iğneli dal: p kökü, a açısı, L boyu, g iğne boyu
    p = np.array(p, float); n = int(L / 3); Q = [p.copy()]
    for i in range(n): a += rr.uniform(-.03, .03); p = p + 3 * np.array([math.cos(a), math.sin(a)]); Q.append(p.copy())
    d.line([tuple(q) for q in Q], fill=(44, 34, 28, 255), width=4)
    for i, q in enumerate(Q):
        t = i / n; gg = g * (1 - .75 * t ** 2)
        for s in (-1, 1):
            for _ in range(2): b = a + s * rr.uniform(.6, 1.2); k = rr.uniform(.6, 1.25); d.line((*q, *(q + gg * rr.uniform(.7, 1.1) * np.array([math.cos(b), math.sin(b)]))), fill=(int(27 * k), int(43 * k), int(33 * k), 255), width=3)
    for q in Q[2:-1]:
        if rr.random() < kar: r = rr.uniform(3, 8); k = rr.uniform(.9, 1.1); o = q + rr.uniform(-g * .3, g * .3, 2); d.ellipse((o[0] - r * 1.4, o[1] - r * .8, o[0] + r * 1.4, o[1] + r * .8), fill=(int(122 * k), int(130 * k), int(140 * k), 255))
CM = Image.new('RGBA', (1024, 1024), (40, 54, 46, 0)); cd_ = ImageDraw.Draw(CM); cr_ = np.random.default_rng(21)
cd_.rectangle((248, 900, 264, 1016), fill=(44, 34, 28, 255))
for y in np.arange(930, 20, -15.):   # soldaki yarı: bütün ağaç
    w = (y / 930) ** .9 * 215 + 8
    for s in (-1, 1):
        for _ in range(2): dal(cd_, (256, y), (.42 if s > 0 else math.pi - .42) + cr_.uniform(-.22, .22), w * cr_.uniform(.7, 1.08), 24, cr_, .42)
for y in (256, 768):   # sağda iki dal (kökü solda)
    for t in range(10): x = 548 + t * 36; [dal(cd_, (x, y), s * cr_.uniform(.45, .75), (205 - t * 17) * cr_.uniform(.8, 1.05), 30, cr_, .34) for s in (-1, 1)]
    dal(cd_, (520, y), 0., 480, 34, cr_, .5)
a_ = np.asarray(CM).copy(); m_ = a_[..., 3] > 100; a_[..., 3] = m_ * 255; a_[~m_, :3] = a_[m_, :3].mean(0); Image.fromarray(a_).save(A + '/tex/yaprak_cam.png', optimize=True)
CU = [(.004, .996), (.496, .996), (.496, .004), (.004, .004)]

# ---------------- kar biçimleri ve üs eşyaları ----------------
KC = (.80, .84, .89)
def kapak(x0, z0, x1, z1, y, h=.13, ov=.04):
    """Bir şeyin üstünde duran, kenarı yuvarlak kar örtüsü."""
    e = min(.16, (x1 - x0) * .3, (z1 - z0) * .3); a = [(x0 - ov, y, z1 + ov), (x1 + ov, y, z1 + ov), (x1 + ov, y, z0 - ov), (x0 - ov, y, z0 - ov)]; b = [(x0 + e, y + h, z1 - e), (x1 - e, y + h, z1 - e), (x1 - e, y + h, z0 + e), (x0 + e, y + h, z0 + e)]; m = [tuple((f3(p) * .75 + f3(q) * .25) + (0, h * .4, 0)) for p, q in zip(a, b)]
    c = f3((x0 + x1, 0, z0 + z1)) / 2; P, N, U, I = [], [], [], []
    for ring, up in ((a, .1), (m, .9), (b, 3.)):
        for p in ring: o = np.sign(f3(p) - c) * (1, 0, 1); n = o + (0, up, 0); P.append(p); N.append(n / np.linalg.norm(n)); U.append((p[0] / 4, p[2] / 4 + p[1] / 4))
    for r in (0, 4):
        for i in range(4): j = (i + 1) % 4; I += [r + i, r + j, r + 4 + j, r + i, r + 4 + j, r + 4 + i]
    add('kar', 0, P, N, U, KC, I + [8, 9, 10, 8, 10, 11])
def yaslan(face, p, a, b, h=.45, w=1.):
    """Duvar dibine savrulmuş kar: a..b boyunca, p duvarın konumu."""
    _, e, nn = AX[face]; nn = f3(nn); n = max(2, int(abs(b - a) / 1.3)); t = np.linspace(a, b, n + 1); H = h * r4.uniform(.45, 1.15, n + 1); G_ = w * r4.uniform(.6, 1.3, n + 1); H[[0, -1]] *= .25; G_[[0, -1]] *= .35; P, N, U = [], [], []
    for q, hh, g in zip(t, H, G_):
        o = f3((q, 0, p)) if face in 'ns' else f3((p, 0, q))
        for d, y, up in ((0, hh, 2.5), (g * .4, hh * .52, 1.6), (g, -.03, 4.)): v = o + nn * d + (0, y, 0); m = nn + (0, up, 0); P.append(v); N.append(m / np.linalg.norm(m)); U.append(((q) / 4, (y + d) / 4))
    I = []
    for i in range(n):
        for j in (0, 1): k = i * 3 + j; f = [k, k + 3, k + 4, k, k + 4, k + 1]; I += f if face in 'se' and face == 'e' or face == 'n' else [f[0], f[2], f[1], f[3], f[5], f[4]]
    add('kar', 0, P, N, U, KC, I)
def tumsek(x, z, r, h, kati=False):
    """Kar yığını."""
    n = 14; t = np.linspace(0, 2 * np.pi, n + 1)[:-1]; P, N, U, I = [(x, h, z)], [(0, 1, 0)], [(x / 4, z / 4)], []
    k = 1 + .16 * np.sin(t * 2 + r4.uniform(0, 6)) + .08 * np.sin(t * 3 + r4.uniform(0, 6))
    for f, y in ((.4, .9), (.72, .52), (1., -.03)):
        for a, kk in zip(t, k): c, s = math.cos(a), math.sin(a); m = f3((c * h / r * 1.6 * f, 1, s * h / r * 1.6 * f)); P.append((x + r * f * kk * c, h * y if y > 0 else y, z + r * f * kk * s)); N.append(m / np.linalg.norm(m)); U.append((P[-1][0] / 4, P[-1][2] / 4))
    for i in range(n):
        j = (i + 1) % n; I += [0, 1 + j, 1 + i]
        for q in (0, 1): a, b = 1 + q * n, 1 + q * n + n; I += [a + i, a + j, b + j, a + i, b + j, b + i]
    add('kar', 0, P, N, U, KC, I)
    if kati: solid(x - r * .62, 0, z - r * .62, x + r * .62, h * .72, z + r * .62)
def cam(x, z, h=7., y=0., kati=True, kat=9, n=8):
    """Karlı çam: gövde çevresinde aşağı eğik dallar."""
    tube(TH, [(x, y - .1, z), (x, y + h * .95, z)], .15 * h / 7, (.55, .46, .40), 7, .02); R = h * .27; f0 = max(.17, 2.9 / h) if kati else .17   # dallar göz hizasının üstünde kalır: kimse yaprağın arkasına saklanamaz
    for i in range(kat):
        t = i / (kat - 1); yy = y + h * (f0 + (.91 - f0) * t); L = R * (1 - t) ** .85 + .28; o = r4.uniform(0, 6.28); m = n if t < .7 else 5
        for j in range(m):
            a = o + j * 6.2832 / m + r4.uniform(-.15, .15); l = L * r4.uniform(.85, 1.12); d = f3((math.cos(a), 0, math.sin(a))); s = f3((-d[2], 0, d[0])); p = f3((x, yy, z)); u = p + d * l - (0, l * (.42 - .2 * t), 0); w = l * .46; v0 = .5 * int(r4.integers(2)); c = r4.uniform(.8, 1.12) * (.72 + .36 * t)
            for g in (-1, 1): quad('yaprak_cam', p, u, u + s * g * w - (0, w * .38, 0), p + s * g * w - (0, w * .38, 0), uv=[(.505, v0 + .25), (.985, v0 + .25), (.985, v0 + .25 + g * .235), (.505, v0 + .25 + g * .235)], col=(c, c, c), flag=1, n=f3((d[0] * .5, .85, d[2] * .5)) / 1.0)
    q = h * .11; [quad('yaprak_cam', (x - q * a, y + h * .86, z - q * b), (x + q * a, y + h * .86, z + q * b), (x + q * a, y + h * 1.03, z + q * b), (x - q * a, y + h * 1.03, z - q * b), uv=[(.17, .22), (.33, .22), (.33, .004), (.17, .004)], flag=1, n=(0, 1, 0)) for a, b in ((1, 0), (0, 1))]
    if kati: solid(x - .17, 0, z - .17, x + .17, h * .6, z + .17)
def cam_uzak(x, z, h, y):
    a = r4.uniform(0, 3.14); c = r4.uniform(.7, 1.05); w = h * .26
    for b in (a, a + 1.5708): d = f3((math.cos(b) * w, 0, math.sin(b) * w)); p = f3((x, y - .3, z)); quad('yaprak_cam', p - d, p + d, p + d + (0, h, 0), p - d + (0, h, 0), uv=CU, col=(c, c, c), flag=1, n=(.35, .86, .3))
def torba(x, z, L, kat=6, alongZ=False):
    """Kum torbası siperi; x, z: başlangıç ucu."""
    b, hh = .62, .165; n = max(2, round(L / b)); b = L / n
    for k in range(kat):
        o = b / 2 if k % 2 else 0
        for i in range(n - (k % 2)):
            u = (i + .5) * b + o; g = float(r4.uniform(.82, 1.08)); F_ = ((x, z + u) if alongZ else (x + u, z)) + ((90 if alongZ else 0) + float(r4.uniform(-5, 5)),); s = .20 - .008 * k
            rbox('kum', -b / 2 - .02, k * hh, -s, b / 2 + .02, (k + 1) * hh + .015, s, r=.07, col=(g, g * .97, g * .92), F=F_)
    h = kat * hh; (kapak(x - .16, z + .1, x + .16, z + L - .1, h, .08) if alongZ else kapak(x + .1, z - .16, x + L - .1, z + .16, h, .08)); solid(*((x - .2, 0, z, x + .2, h + .04, z + L) if alongZ else (x, 0, z - .2, x + L, h + .04, z + .2)))
def bariyer(x, z, n=1, alongZ=False):
    barrier(x, z, n, alongZ); a = (x - .09, z - .74, x + .09, z + (n - 1) * 1.56 + .74) if alongZ else (x - .74, z - .09, x + (n - 1) * 1.56 + .74, z + .09); kapak(*a, .99, .07, .02)
def sandiklar(x, z, nx=1, ny=1, nz=1, alongZ=False, s=1.6, y=0., kar=True):
    crates(x, z, nx, ny, nz, s, alongZ, y); a, b = (.53 * s, 1.18 * s) if alongZ else (1.18 * s, .53 * s)
    if kar: kapak(x + .03, z + .03, x + nx * a - .03, z + nz * b - .03, y + ny * .46 * s, .11)
def konteyner(x, z, c, alongZ=False, y=0., ad=None, kar=True):
    kont(x, z, c, alongZ, y, ad=ad); L, w = 6.06, 2.44
    if kar: kapak(x + .05, z + .05, x + (w if alongZ else L) - .05, z + (L if alongZ else w) - .05, y + 2.58, .17, .06)
def cati(x0, z0, x1, z1, h, g=.55, yon='x', sac=.45, c=(.9, .9, .9), tex=FW):
    """Karlı beşik çatı: kalın kar, altında saçak, alın üçgenleri ve buz sarkıtları."""
    m = (z0 + z1) / 2 if yon == 'x' else (x0 + x1) / 2; yr = (z1 - z0) / 2 if yon == 'x' else (x1 - x0) / 2; t = h + yr * g; k = .24; P = (lambda a, y, b: (a, y, b)) if yon == 'x' else (lambda a, y, b: (b, y, a)); a0, a1 = (x0 - sac, x1 + sac) if yon == 'x' else (z0 - sac, z1 + sac); q = yr + sac; ye = h - sac * g
    for s in (1, -1):
        e = m + s * q; up = f3(P(0, 1, s * g)); up = up / np.linalg.norm(up); f = lambda *v: v if (s > 0) == (yon == 'x') else v[::-1]
        quad('kar', *f(P(a0, ye + k, e), P(a1, ye + k, e), P(a1, t + k, m), P(a0, t + k, m)), col=KC, n=up); quad('esya', *f(P(a1, ye, e), P(a0, ye, e), P(a0, t, m), P(a1, t, m)), uv=[SWU['koyu']] * 4, n=-up); quad('kar', *f(P(a0, ye, e + s * .02), P(a1, ye, e + s * .02), P(a1, ye + k, e), P(a0, ye + k, e)), col=(.74, .79, .86), n=f3(P(0, .5, s * .86)))
        for a, d in ((a0, -1), (a1, 1)): quad('kar', P(a, ye, e), P(a, ye + k, e), P(a, t + k, m), P(a, t, m), col=(.74, .79, .86), n=f3(P(d, 0, 0)))
        for a in np.arange(a0 + .5, a1 - .3, .55):
            if r4.random() < .6: l = float(r4.uniform(.12, .5)); p = P(float(a + r4.uniform(-.15, .15)), 0, e); lathe('esya', p[0], p[2], [(ye - l, .002), (ye + .02, .03)], n=4, uv=SWU['beyaz'])
    for a, d in ((x0, -1), (x1, 1)) if yon == 'x' else ((z0, -1), (z1, 1)): add(tex, 0, [P(a, h, m - yr), P(a, h, m + yr), P(a, t, m)], P(d, 0, 0), [(0, yr * g / 2.6), (yr * 2 / 2.6, yr * g / 2.6), (yr / 2.6, 0)], c, [0, 1, 2])
    return t
def pencere(face, x0, z0, x1, z1, p, y=1.25, w=1.1, h=1., isik=False):
    _, e, nn = AX[face]; o = f3((p, y, z1 if face == 's' else z0) if face in 'ns' else (x1 if face == 'e' else x0, y, p)); e, nn = f3(e), f3(nn)
    def r(a, b, c, d, t, cc): L = [o + e * a + (0, b, 0) + nn * .0, o + e * c + (0, d, 0) + nn * t]; cbox(cc, *(float(min(L[0][i], L[1][i])) for i in range(3)), *(float(max(L[0][i], L[1][i])) for i in range(3)), skip='')
    r(-w / 2, 0, w / 2, h, .02, 'isik' if isik else 'siyah'); r(-w / 2 - .08, -.08, w / 2 + .08, .0, .10, 'acik'); r(-w / 2 - .08, h, w / 2 + .08, h + .08, .07, 'acik'); [r(a, 0, a + .07, h, .06, 'acik') for a in (-w / 2 - .07, -.035, w / 2)]; r(-w / 2, h * .5 - .03, w / 2, h * .5 + .03, .05, 'acik')
    q = o + (0, -.0, 0); a, b = q - e * (w / 2 + .06), q + e * (w / 2 + .06) + nn * .10; kapak(min(a[0], b[0]), min(a[2], b[2]), max(a[0], b[0]), max(a[2], b[2]), y, .07, .01)
def kapi(face, x0, z0, x1, z1, p, c='mavi'):
    _, e, nn = AX[face]; o = f3((p, 0, z1 if face == 's' else z0) if face in 'ns' else (x1 if face == 'e' else x0, 0, p)); e, nn = f3(e), f3(nn)
    def r(a, b, u, v, t0, t, cc): L = [o + e * a + (0, b, 0) + nn * t0, o + e * u + (0, v, 0) + nn * t]; cbox(cc, *(float(min(L[0][i], L[1][i])) for i in range(3)), *(float(max(L[0][i], L[1][i])) for i in range(3)), skip='')
    r(-.5, .1, .5, 2.15, 0, .05, c); r(-.6, .1, -.5, 2.25, 0, .09, 'acik'); r(.5, .1, .6, 2.25, 0, .09, 'acik'); r(-.6, 2.15, .6, 2.27, 0, .09, 'acik'); r(-.28, 1.35, .28, 1.95, 0, .07, 'siyah'); r(.34, 1., .42, 1.12, 0, .12, 'gri'); r(-.8, 2.42, .8, 2.5, 0, .75, 'koyu'); r(-.8, 0, .8, .1, 0, .9, 'gri'); r(-.12, 2.62, .12, 2.76, 0, .2, 'isik')
    a, b = o - e * .8, o + e * .8 + nn * .75; kapak(min(a[0], b[0]), min(a[2], b[2]), max(a[0], b[0]), max(a[2], b[2]), 2.5, .12)
def kisla(x0, z0, x1, z1, c, ad, yon='x', h=2.9, kapilar=(), baca=None):
    """Kapalı ahşap kışla: beton etek, tahta duvar, pencereler, karlı çatı."""
    B(TH, x0, .45, z0, x1, h, z1, c); B(PC, x0 - .05, 0, z0 - .05, x1 + .05, .45, z1 + .05, (225, 224, 220)); t = cati(x0, z0, x1, z1, h, .55, yon, .5, [v / 128 for v in c], TH); solid(x0, h, z0, x1, h + (t - h) * .6, z1)
    dolu = {(f, round(p)) for f, p in kapilar}; [kapi(f, x0, z0, x1, z1, p, 'yesil') for f, p in kapilar]
    for f in 'nsew':
        a, b = (x0, x1) if f in 'ns' else (z0, z1)
        for p in np.arange(a + 1.6, b - 1.2, 2.4):
            if not any(f == g and abs(p - q) < 1.6 for g, q in kapilar): pencere(f, x0, z0, x1, z1, float(p), isik=bool(r4.random() < .4))
        yaslan(f, dict(n=z0, s=z1, e=x1, w=x0)[f], a + .3, b - .3, .5, .9)
    if baca: lathe('esya', *baca, [(h, .16), (t + .9, .16), (t + .92, .24), (t + 1.02, .24), (t + 1.1, .05)], n=9, uv=SWU['koyu'])
    [lab(ad, x1 if f == 'e' else x0, 2.86, (z0 + z1) / 2, f, 2.6, (.95, .95, .92), .03) for f in 'ew']
def cadir(x0, z0, x1, z1, yon='z', h=1.7, t=2.9):
    """Askeri çadır; iki ucu açık, içinden geçilir."""
    m = (x0 + x1) / 2 if yon == 'z' else (z0 + z1) / 2; P = (lambda a, y, b: (a, y, b)) if yon == 'z' else (lambda a, y, b: (b, y, a)); a0, a1, b0, b1 = (x0, x1, z0, z1) if yon == 'z' else (z0, z1, x0, x1); g = (1.15, .86, .72); n = 6
    for s, a in ((-1, a0), (1, a1)):
        for i in range(n):
            u, v = b0 + (b1 - b0) * i / n, b0 + (b1 - b0) * (i + 1) / n; w = f3(P(s, .06 * (-1) ** i, .10 * (-1) ** i)); w /= np.linalg.norm(w); r = f3(P(s * .55, .83, .05 * (-1) ** i)); k = [SWU['yesil']] * 4
            for d, sg, cc in ((0, 1, g), (.03, -1, (.76, .57, .48))): quad('esya', P(a - s * d, 0, u), P(a - s * d, 0, v), P(a - s * d, h, v), P(a - s * d, h, u), uv=k, col=cc, n=w * sg); quad('esya', P(a - s * d, h - d, u), P(a - s * d, h - d, v), P(m, t - d, v), P(m, t - d, u), uv=k, col=cc, n=r * sg)
        q = a - s * .0; c_ = m + s * .12; r = f3(P(s * .55, .83, 0)); quad('kar', P(q + s * .05, h + .02, b0 - .05), P(q + s * .05, h + .02, b1 + .05), P(m, t + .13, b1 + .05), P(m, t + .13, b0 - .05), col=KC, n=r)
        for bb, d in ((b0 - .05, -1), (b1 + .05, 1)): quad('kar', P(q + s * .05, h - .03, bb), P(q + s * .05, h + .02, bb), P(m, t + .13, bb), P(m, t, bb), col=(.74, .79, .86), n=f3(P(0, 0, d)))
        x = [P(a - .05, 0, b0), P(a + .05, h, b1)]; solid(x[0][0], 0, x[0][2], x[1][0], h, x[1][2])
        for b in (b0 + .1, (b0 + b1) / 2, b1 - .1): tube('esya', [P(a - s * .06, 0, b), P(a - s * .06, h - .03, b), P(m, t - .06, b)], .03, uv=SWU['gri'], n=5)
        for b, o in ((b0, -1), (b1, 1)): tube('esya', [P(a, h, b), P(a + s * .9, 0, b + o * .7)], .012, uv=SWU['krem'], n=3); quad('esya', P(a, 0, b), P(a - s * .95, 0, b + o * .25), P(a - s * .35, h * .9, b + o * .06), P(a, h, b), uv=[SWU['yesil']] * 4, col=g, n=f3(P(0, 0, o)))
        _ = yaslan({(-1, 'z'): 'w', (1, 'z'): 'e', (-1, 'x'): 'n', (1, 'x'): 's'}[s, yon], a, b0 + .2, b1 - .2, .3, .6)
    x = [P(a0 + .5, h + .35, b0), P(a1 - .5, t, b1)]; solid(x[0][0], h + .5, x[0][2], x[1][0], t, x[1][2])
def kule(x, z, h=5.2):
    """Nöbet kulesi (çıkılmaz)."""
    for a in (-1.1, 1.1):
        for b in (-1.1, 1.1): cbox('tahta', x + a - .1, 0, z + b - .1, x + a + .1, h, z + b + .1, skip='bt'); solid(x + a - .12, 0, z + b - .12, x + a + .12, h, z + b + .12)
        bagla((x + a, .3, z - 1.1), (x + a, h - .4, z + 1.1), .07, 'tahta'); bagla((x - 1.1, .3, z + a), (x + 1.1, h - .4, z + a), .07, 'tahta')
    vbox(TH, x - 1.5, h, z - 1.5, x + 1.5, h + .14, z + 1.5, (.8, .72, .64), skip=''); [vbox(TH, *q, (.85, .76, .68), skip='') for q in ((x - 1.45, h + .14, z - 1.45, x + 1.45, h + 1.15, z - 1.38), (x - 1.45, h + .14, z + 1.38, x + 1.45, h + 1.15, z + 1.45), (x - 1.45, h + .14, z - 1.45, x - 1.38, h + 1.15, z + 1.45), (x + 1.38, h + .14, z - 1.45, x + 1.45, h + 1.15, z + 1.45))]
    for a in (-1.38, 1.38): [cbox('tahta', x + a - .06, h + 1.1, z + b - .06, x + a + .06, h + 2.4, z + b + .06, skip='bt') for b in (-1.38, 1.38)]
    kapak(x - 1.75, z - 1.75, x + 1.75, z + 1.75, h + 2.45, .3, .02); cbox('koyu', x - 1.75, h + 2.36, z - 1.75, x + 1.75, h + 2.46, z + 1.75, skip=''); solid(x - 1.5, h, z - 1.5, x + 1.5, h + 1.15, z + 1.5)
    for y in np.arange(.35, h + .2, .35): cbox('tahta', x - .28, y, z + 1.3, x + .28, y + .05, z + 1.36, skip='')
    for a in (-.3, .24): cbox('tahta', x + a, 0, z + 1.28, x + a + .06, h + .6, z + 1.38, skip='')
    lathe('esya', x + .9, z + 1.5, [(h + 1.2, .05), (h + 1.25, .16), (h + 1.45, .2)], n=9, uv=SWU['koyu']); lathe('esya', x + .9, z + 1.5, [(h + 1.44, .19), (h + 1.45, .0)], n=9, uv=SWU['isik'])
def govde(st, uv, col=(1, 1, 1), n=16, acik_=None, tex='esya'):
    """İstasyonlar arasında gerilmiş gövde. st: (x, y, z, yarı yükseklik, yarı en)."""
    t = np.linspace(0, 2 * np.pi, n + 1); P, N, U, I = [], [], [], []; S_ = f3(st)
    for i, (x, y, z, a, b) in enumerate(S_):
        d = S_[min(i + 1, len(S_) - 1)] - S_[max(i - 1, 0)]; egim = -(d[3] + d[4]) / 2 / (abs(d[0]) + 1e-6) * np.sign(d[0])
        c, s = np.cos(t), np.sin(t); k = lambda v: np.sign(v) * np.abs(v) ** .8; P.append(np.stack([0 * t + x, y + a * k(s), z + b * k(c)], 1)); m = np.stack([0 * t + egim, s / max(a, .05), c / max(b, .05)], 1); m[:, 1:] /= np.linalg.norm(m[:, 1:], axis=1, keepdims=True); N.append(m / np.linalg.norm(m, axis=1, keepdims=True)); U += [uv] * (n + 1)
    for i in range(len(S_) - 1):
        for j in range(n):
            if acik_ and not acik_(i, (t[j] + t[j + 1]) / 2): continue
            a, b = i * (n + 1) + j, (i + 1) * (n + 1) + j; I += [a, b, b + 1, a, b + 1, a + 1]
    add(tex, 0, np.vstack(P), np.vstack(N), U, col, I)
def heli(x, z, y=0.):
    """Askeri yük helikopteri; burnu batıya bakar."""
    c = SWU['yesil']; g = (1., .74, .62); q = lambda *s: [(x + a, y + b, z + e, h, w) for a, b, e, h, w in s]
    ST = q((-3.55, 1.25, 0, .06, .08), (-3.4, 1.27, 0, .34, .42), (-3., 1.35, 0, .60, .74), (-2.4, 1.50, 0, .84, .96), (-1.6, 1.62, 0, 1., 1.06), (.9, 1.64, 0, 1.02, 1.08), (1.9, 1.72, 0, .90, .92), (2.9, 1.92, 0, .60, .56), (3.9, 2.08, 0, .36, .30), (7., 2.32, 0, .20, .15), (7.2, 2.34, 0, .05, .05))
    govde(ST, c, g, 18); govde([(a, b, e, h + .018, w + .018) for a, b, e, h, w in ST[1:5]], SWU['siyah'], n=18, acik_=lambda i, t: (.30 < t < 1.30 or 1.84 < t < 2.84) if i else .45 < t < 2.69)   # ön camlar
    govde(q((-1.3, 2.75, 0, .10, .3), (-.9, 2.82, 0, .30, .52), (1.1, 2.84, 0, .32, .54), (2.2, 2.6, 0, .12, .26)), c, tuple(v * .9 for v in g), 12)   # motor
    for s in (-1, 1):
        tube('esya', [(x + 1.7, y + 2.84, z + s * .42), (x + 2.35, y + 2.86, z + s * .66)], .16, uv=SWU['koyu'], n=9); cbox('siyah', x - .95, y + .85, min(z + s * 1.02, z + s * 1.105), x + .65, y + 2.28, max(z + s * 1.02, z + s * 1.105), skip=''); cbox('gri', x - 1.05, y + 2.28, min(z + s * 1.0, z + s * 1.14), x + 2., y + 2.36, max(z + s * 1.0, z + s * 1.14), skip='')
        cbox('yesil', x + .7, y + .82, min(z + s * 1.06, z + s * 1.15), x + 2.05, y + 2.28, max(z + s * 1.06, z + s * 1.15), skip='', col=g); cbox('siyah', x + 1.05, y + 1.5, min(z + s * 1.1, z + s * 1.165), x + 1.7, y + 2.05, max(z + s * 1.1, z + s * 1.165), skip='')
        tube('esya', [(x - 2.9, y + .32, z + s * 1.25), (x - 2.6, y + .09, z + s * 1.25), (x + 1.9, y + .09, z + s * 1.25)], .05, uv=SWU['koyu'], n=6); [tube('esya', [(x + a, y + .1, z + s * 1.25), (x + a, y + .75, z + s * .7)], .045, uv=SWU['koyu'], n=5) for a in (-1.6, 1.)]
        cbox('yesil', x + 5.9, y + 2.3, min(z, z + s * 1.15), x + 6.5, y + 2.36, max(z, z + s * 1.15), skip='', col=g); lab('NEXUS', x + 5., 0, 0, 's', .01) if False else None
    add('esya', 0, [(x + 6.5, y + 2.3, z - .05), (x + 7.3, y + 2.3, z - .05), (x + 7.95, y + 3.7, z - .05), (x + 7.4, y + 3.7, z - .05), (x + 6.5, y + 2.3, z + .05), (x + 7.3, y + 2.3, z + .05), (x + 7.95, y + 3.7, z + .05), (x + 7.4, y + 3.7, z + .05)], (0, .3, .95), [c] * 8, g, [0, 1, 2, 0, 2, 3, 4, 5, 6, 4, 6, 7, 3, 2, 6, 3, 6, 7, 1, 5, 6, 1, 6, 2, 0, 3, 7, 0, 7, 4])
    tube('esya', [(x - .1, y + 3.05, z), (x - .1, y + 3.55, z)], .09, uv=SWU['gri'], n=8); lathe('esya', x - .1, z, [(y + 3.42, .02), (y + 3.44, .26), (y + 3.58, .26), (y + 3.64, .02)], n=10, uv=SWU['koyu'])
    for a in (.45, 2.02, 3.59, 5.16):   # pervane: ucu hafif sarkık
        d = f3((math.cos(a), 0, math.sin(a))); s = f3((-d[2], 0, d[0])) * .15; o = f3((x - .1, y + 3.52, z)); L_ = [(.25, 0), (2.6, -.05), (5., -.26)]
        for (r0, y0), (r1, y1) in zip(L_, L_[1:]):
            for up, h in ((1, .02), (-1, -.02)): quad('esya', o + d * r0 - s + (0, y0 + h, 0), o + d * r1 - s + (0, y1 + h, 0), o + d * r1 + s + (0, y1 + h, 0), o + d * r0 + s + (0, y0 + h, 0), uv=[SWU['koyu']] * 4, n=(0, up, 0))
    for a in (.3, 1.87): d = f3((math.cos(a), math.sin(a), 0)) * .85; s = f3((-math.sin(a), math.cos(a), 0)) * .07; o = f3((x + 7.55, y + 3.2, z + .16)); [quad('esya', o - d - s, o + d - s, o + d + s, o - d + s, uv=[SWU['koyu']] * 4, n=(0, 0, k)) for k in (1, -1)]
    kapak(x - 1., z - .5, x + 1.3, z + .5, y + 3.08, .1, .0); kapak(x - 2.2, z - .4, x - 1.35, z + .4, y + 2.5, .08, .0)
    solid(x - 3.4, .35, z - .75, x - 2.4, y + 2.1, z + .75); solid(x - 2.4, .35, z - 1.05, x + 2., y + 2.65, z + 1.05); solid(x + 2., 1.2, z - .5, x + 3.6, y + 2.55, z + .5); solid(x + 3.6, 1.95, z - .25, x + 7.2, y + 2.55, z + .25); solid(x - 1.2, y + 2.65, z - .5, x + 2.2, y + 3.15, z + .5); solid(x + 6.6, 2.3, z - .08, x + 7.9, 3.7, z + .08); [solid(x - 2.9, 0, z + s * 1.25 - .06, x + 1.9, .16, z + s * 1.25 + .06) for s in (-1, 1)]
def odun(x, z, n=7, kat=4, L=2.2):
    """Kesilmiş odun yığını (tomruklar x boyunca)."""
    r = .16
    for k in range(kat):
        for i in range(n - k):
            zz, yy, rr = z + (i + k * .5) * r * 2, r + k * r * 1.74, r * float(r4.uniform(.88, 1.)); g = float(r4.uniform(.7, 1.)); u = float(r4.uniform(-.08, .08)); tube(TH, [(x + u, yy, zz), (x + L + u, yy, zz)], rr, (.62 * g, .50 * g, .42 * g), 8)
            for a, d in ((x + u, -1), (x + L + u, 1)): add('esya', 0, [(a, yy, zz)] + [(a, yy + rr * math.sin(t), zz + rr * math.cos(t)) for t in np.linspace(0, 6.2832, 9)], (d, 0, 0), [SWU['krem']] * 10, (.85 * g, .72 * g, .55 * g), [(0, i_, i_ + 1) for i_ in range(1, 9)])
    h = r * 2 + (kat - 1) * r * 1.74; kapak(x + .05, z + (kat - 1) * r - .1, x + L - .05, z + (n - kat) * 2 * r + (kat - 1) * r + .1, h - .04, .12); solid(x, 0, z - r, x + L, h, z + (n - 1) * 2 * r + r)
def kaya(x, z, r, h):
    """Üstü karlı kaya."""
    n = 9; t = np.linspace(0, 2 * np.pi, n + 1)[:-1]; k = r4.uniform(.78, 1.12, (3, n)); R_ = [[f3((x + r * f * kk * math.cos(a), y * h, z + r * f * kk * math.sin(a))) for a, kk in zip(t, k[i])] for i, (f, y) in enumerate(((1., -.03), (.92, .5), (.55, .95)))]
    for a, b in zip(R_, R_[1:]):
        for i in range(n): j = (i + 1) % n; nn = np.cross(b[i] - a[i], a[j] - a[i]); quad(GP, a[j], a[i], b[i], b[j], col=(.62, .62, .64), n=nn / (np.linalg.norm(nn) + 1e-9) * (1 if np.dot(nn, a[i] - f3((x, 0, z))) > 0 else -1), uv=[(j / 3, .6), (i / 3, .6), (i / 3, 0), (j / 3, 0)])
    o = f3((x, h * 1.08, z)); [add('kar', 0, [o, R_[2][i] + (0, .03, 0), R_[2][(i + 1) % n] + (0, .03, 0)], (0, 1, 0), [(0, 0), (.2, 0), (.2, .2)], KC, [0, 2, 1]) for i in range(n)]; solid(x - r * .72, 0, z - r * .72, x + r * .72, h * .92, z + r * .72)

# ---------------- zemin ----------------
SC = (166, 172, 180); G = (170, 170, 170)
ground('kar', 0, 0, W, D, -.02, SC); ground(KY, 6, 32.4, 74, 38.4, .0, G); ground(KY, 31.6, 6, 36.4, 32.4, .0, G); ground(KY, 62.6, 8, 68, 32.4, .0, G); ground(KY, 39.4, 38.4, 44.4, 58, .0, G)
ground(PC, 36.6, 12.6, 42, 21, .02, (215, 217, 222)); ground(PC, 46, 25, 58, 29.6, .02, (215, 217, 222)); ground(BE, 42, 9, 62, 25, .05, (172, 172, 174)); ground(PC, 47, 41.4, 60.4, 54.6, .03, (215, 217, 222))
vbox('kar', 34.4, .0, 27.2, 46.2, .0, 37.4, skip='bnsew') if False else None
lathe(PC, 40.2, 32.6, [(.0, 5.6), (.05, 5.5), (.05, 0)], (.80, .81, .83), n=36)   # helikopter pisti
for r0, r1 in ((4.7, 5.05),):
    t = np.linspace(0, 2 * np.pi, 41); add('esya', 0, [(40.2 + r * math.cos(a), .058, 32.6 + r * math.sin(a)) for r in (r0, r1) for a in t], (0, 1, 0), [SWU['sari']] * 82, .68, [q for i in range(40) for q in (i, i + 42, i + 41, i, i + 1, i + 42)])
# ---------------- çevre: duvar, tel, kapı, arazi, dağlar ----------------
for a, f, p in (((X0, Z0, X1, Z0), 's', Z0), ((X0, Z1, X1, Z1), 'n', Z1), ((X0, Z0, X0, 31.6), 'e', X0), ((X0, 39.2, X0, Z1), 'e', X0), ((X1, Z0, X1, 31.6), 'w', X1), ((X1, 39.2, X1, Z1), 'w', X1)):
    wall(*a, h=2.7, tex=PC, col=(250, 250, 250), th=.14); x0, z0, x1, z1 = a; al = x0 == x1; kapak(x0 - .16 if al else x0, z0 if al else z0 - .16, x1 + .16 if al else x1, z1 if al else z1 + .16, 2.79, .12); u0, u1 = (z0, z1) if al else (x0, x1); yaslan(f, p + (.13 if f in 'se' else -.13), u0 + .2, u1 - .2, .55, 1.1); n = int((u1 - u0) / 3); iç = 1 if f in 'se' else -1
    for i in range(n + 1): u = u0 + (u1 - u0) * i / n; v = (p, 2.7, u) if al else (u, 2.7, p); w = f3((iç * .35, .55, 0) if al else (0, .55, iç * .35)); tube('esya', [v, f3(v) + w], .025, uv=SWU['koyu'], n=4); cbox('acik', *((p - .19, 0, u - .16, p + .19, 2.72, u + .16) if al else (u - .16, 0, p - .19, u + .16, 2.72, p + .19)), skip='b')
    for k in (.35, .68, 1.): o = f3((iç * .35 * k, .55 * k, 0) if al else (0, .55 * k, iç * .35 * k)); tube('esya', [f3((p, 2.7, u0) if al else (u0, 2.7, p)) + o, f3((p, 2.7, u1) if al else (u1, 2.7, p)) + o], .012, uv=SWU['gri'], n=3, flag=3)
for x0, z0, x1, z1 in ((0, 0, W, Z0 + .14), (0, Z1 - .14, W, D), (0, 0, X0 + .14, D), (X1 - .14, 0, W, D)): solid(x0, 2.8, z0, x1, 14, z1)
for x, s in ((X0, 1), (X1, -1)):   # sac kanatlı ana kapı
    vbox(SA, x - .06, .08, 31.8, x + .06, 2.9, 35.36, (.42, .50, .44), skip=''); vbox(SA, x - .06, .08, 35.44, x + .06, 2.9, 39., (.42, .50, .44), skip=''); solid(x - .14, 0, 31.6, x + .14, 2.9, 39.2)
    for z in (31.6, 39.2): B(PC, x - .35, 0, z - .35, x + .35, 3.5, z + .35, (250, 250, 250)); kapak(x - .35, z - .35, x + .35, z + .35, 3.5, .16)
    for z in (33.6, 37.2): bagla((x + s * .09, .3, z - 1.6), (x + s * .09, 2.7, z + 1.6), .05, 'koyu')
    lab('KARLI ÜS', x, 1.6, 35.4, 'e' if s > 0 else 'w', 5.2, (.95, .95, .92), .08)
XS4 = np.r_[np.linspace(DX0, X0, 21), np.linspace(X0, X1, 9)[1:], np.linspace(X1, DX1, 21)[1:]]; ZS4 = np.r_[np.linspace(DZ0, Z0, 21), np.linspace(Z0, Z1, 9)[1:], np.linspace(Z1, DZ1, 21)[1:]]
yuk = lambda x, z: float(dort(BH, x, z))
for bi in range(0, len(XS4) - 1, 8):
    for bj in range(0, len(ZS4) - 1, 8):
        P, N, U, I = [], [], [], []; ii, jj = range(bi, min(bi + 9, len(XS4))), range(bj, min(bj + 9, len(ZS4))); m = len(ii)
        for j in jj:
            for i in ii: x, z = XS4[i], ZS4[j]; P.append((x, yuk(x, z), z)); e = 2.; nv = f3((yuk(x - e, z) - yuk(x + e, z), 2 * e, yuk(x, z - e) - yuk(x, z + e))); N.append(nv / np.linalg.norm(nv)); U.append(((x - DX0) / (DX1 - DX0) * .998 + .001, (z - DZ0) / (DZ1 - DZ0) * .998 + .001))
        for b in range(len(jj) - 1):
            for a in range(m - 1):
                xa, za = (XS4[bi + a] + XS4[bi + a + 1]) / 2, (ZS4[bj + b] + ZS4[bj + b + 1]) / 2
                if X0 < xa < X1 and Z0 < za < Z1: continue
                k = b * m + a; I += [k, k + m, k + m + 1, k, k + m + 1, k + 1]
        if I: add('dag', 0, P, N, U, (.84, .87, .92), I)
k = 0
while k < 210:   # dışarıdaki çam ormanı
    x, z = float(r4.uniform(-50, 130)), float(r4.uniform(-50, 114)); d = math.hypot(max(0, X0 - x, x - X1), max(0, Z0 - z, z - Z1))
    if d < 2.6 or d > 46 or r4.random() > 1.15 - d / 50 or (abs(z - 35.4) < 5 and d < 26): continue
    cam_uzak(x, z, float(r4.uniform(5.5, 10.5)), yuk(x, z)); k += 1
lathe('esya', 118, 4, [(yuk(118, 4) - 1, .5), (yuk(118, 4) + 16, .16)], n=6, uv=SWU['kirmizi']); lathe('esya', 118, 4, [(yuk(118, 4) + 13, .02), (yuk(118, 4) + 13.4, 1.4), (yuk(118, 4) + 13.8, .02)], n=12, uv=SWU['beyaz'])   # yamaçtaki verici

# ---------------- hangar (B bölgesi) x 42-62, z 9-25 ----------------
WH = 5.6; IR = (134, 150, 146); HX0, HZ0, HX1, HZ1 = 42., 9., 62., 25.
def ww(x0, z0, x1, z1, gaps, KH=3.8):
    al = z1 - z0 > x1 - x0; a = z0 if al else x0; e = z1 if al else x1
    for g0, g1 in list(gaps) + [(e, e)]:
        bx = lambda p, q, y0, y1, t=FW, c=IR: B(t, *((x0, y0, p, x1, y1, q) if al else (p, y0, z0, q, y1, z1)), c)
        if g0 > a: bx(a, g0, 1.1, WH); bx(a, g0, 0, 1.1, PC, (235, 234, 230))
        if g1 > g0:
            bx(g0, g1, KH, WH)
            for q in (g0, g1): (cbox('sari', x0 - .06, 0, q - .08, x1 + .06, KH, q + .08) if al else cbox('sari', q - .08, 0, z0 - .06, q + .08, KH, z1 + .06))
        a = g1
ww(42, 9, 42.3, 25, [(13.8, 19.6)]); ww(61.7, 9, 62, 25, [(11.4, 14.4)]); ww(42, 9, 62, 9.3, []); ww(42, 24.7, 62, 25, [(49.6, 54.4)])
n = 12; TT = np.linspace(0, np.pi, n + 1); yay = [(17 - 8.35 * math.cos(a), WH + 2.5 * math.sin(a)) for a in TT]
for (za, ya), (zb, yb), a, b in zip(yay, yay[1:], TT, TT[1:]):   # kemer çatı: dışı karlı, içi sac
    q = (a + b) / 2; nn = f3((0, math.sin(q), -math.cos(q) * .5)); nn /= np.linalg.norm(nn); quad('kar', (42 - .25, yb + .2, zb), (62.25, yb + .2, zb), (62.25, ya + .2, za), (41.75, ya + .2, za), col=KC, n=nn); quad(SA, (41.75, ya, za), (62.25, ya, za), (62.25, yb, zb), (41.75, yb, zb), col=(.62, .64, .66), n=-nn)
    for x, s in ((41.75, -1), (62.25, 1)): quad('kar', (x, ya, za), (x, yb, zb), (x, yb + .2, zb), (x, ya + .2, za), col=(.74, .79, .86), n=(s, 0, 0))
    for x, s in ((42, -1), (42.3, 1), (61.7, -1), (62, 1)): add(FW, 0, [(x, WH, za), (x, WH, zb), (x, yb, zb), (x, ya, za)], (s, 0, 0), [(za / 2.6, WH / 2.6), (zb / 2.6, WH / 2.6), (zb / 2.6, -(yb - 2 * WH) / 2.6), (za / 2.6, -(ya - 2 * WH) / 2.6)], [v / 200 for v in IR], [0, 1, 2, 0, 2, 3])
solid(42, WH + .1, 9, 62, WH + 2.4, 25)
for x in np.arange(45, 61, 4.):
    [tube('esya', [(x, y - .06, z) for z, y in yay], .09, uv=SWU['gri'], n=5)]; cbox('gri', x - .08, WH - .06, 9.3, x + .08, WH + .06, 24.7, skip=''); [cbox('gri', x - .12, .05, z - .12, x + .12, WH, z + .12, skip='bt') for z in (9.44, 24.56) if not (z > 20 and 49 < x < 55)]
for x in (47, 52, 57):
    for z in (13.4, 20.6): B(7, x - .7, WH - .55, z - .15, x + .7, WH - .45, z + .15, (255, 246, 226), 0); wire((x, WH, z), (x, WH - .45, z), 0)
LIGHTS = [(x, WH - .8, z) for x in (45., 50., 55., 59.5) for z in (13.2, 20.8)]; INDOOR = [42.03, 9.03, 61.97, 24.97, WH + .02]
lab('HANGAR 1', 42, 4.35, 16.7, 'w', 4.6, (.95, .95, .92), .05); lab('HANGAR 1', 52, 4.35, 25, 's', 4.4, (.95, .95, .92), .05); lab('NEXUS DAĞ KOMUTANLIĞI', 52, 3.2, 9.3, 's', 9., (.9, .9, .86), .05)
def raf(x, z, n=2):
    for i in range(n + 1): [cbox('mavi', x + i * 2.2 - .04, .05, z + b, x + i * 2.2 + .04, 2.6, z + b + .06) for b in (0, .84)]
    for y in (.25, 1.35, 2.45):
        vbox(TH, x, y - .02, z + .05, x + n * 2.2, y + .02, z + .85, (.9, .85, .8), skip=''); [cbox('sari', x, y - .1, z + b, x + n * 2.2, y, z + b + .04, skip='') for b in (.02, .84)]
        for i in range(n): yigin(('koli', 'kap', 'kasa1', 'kasa2')[int(r4.integers(4))], x + i * 2.2 + .15, y + .02, z + .1, x + i * 2.2 + 1.05, y + .75, z + .82, .2); yigin(('kap', 'koli', 'kasa1')[int(r4.integers(3))], x + i * 2.2 + 1.2, y + .02, z + .1, x + i * 2.2 + 2.05, y + .7, z + .82, .2)
    solid(x, 0, z, x + n * 2.2, 2.6, z + .9)
raf(43.4, 9.5); raf(55.6, 9.5); raf(56.4, 23.75)
sandiklar(47.4, 17.4, 1, 2, 1, True, kar=False); sandiklar(55.6, 14.6, 1, 2, 1, kar=False); sandiklar(57.5, 14.7, 1, 1, 1, kar=False); ammo(52.2, 12.2, 3); ammo(53.5, 12.1, 2); sandiklar(57.6, 18.9, 1, 2, 1, True, kar=False); forklift(46.2, 22.8); barrel((43.2, 21.6), (43.9, 21.9), (60.9, 16.6), (60.8, 17.4)); tyres(60.9, 19.6, 5); tyres(43.1, 11.9, 4); put('jenerator', 50.9, .05, 23.4, 0, 1.2) if 'jenerator' in MOD2 else None
mark('B', 49.6, 14.6, 54.4, 19.4, .065); mark('tara', 48.8, 13.7, 55.2, 14.2, .062); mark('tara', 48.8, 19.8, 55.2, 20.3, .062)
for f, p, a, b in (('n', 9, 42.4, 61.6), ('s', 25, 42.4, 49), ('s', 25, 55, 61.6), ('w', 42, 9.4, 13), ('w', 42, 20.4, 24.6), ('e', 62, 15.4, 24.6)): yaslan(f, p, a, b, .5, .9)

# ---------------- kışlalar ----------------
kisla(15, 11, 29, 17.6, (150, 128, 108), 'KIŞLA 1', kapilar=(('s', 19.4), ('s', 25.6), ('e', 14.3)), baca=(18.6, 12.9)); kisla(15.6, 22.6, 28.6, 28.8, (124, 132, 118), 'KIŞLA 2', kapilar=(('s', 18.6), ('n', 25.4), ('w', 25.7)), baca=(25.6, 24.4)); kisla(15, 43.6, 29.4, 50.2, (150, 112, 96), 'KIŞLA 3', kapilar=(('n', 18.8), ('n', 26.2), ('e', 46.9)), baca=(26., 48.2))
# ---------------- radar sahası (A bölgesi) x 47-60, z 41-55 ----------------
RX, RZ = 65.4, 46.6
B(PC, RX - 2.6, 0, RZ - 2.6, RX + 2.6, 5.2, RZ + 2.6, (250, 250, 250)); kapak(RX - 2.7, RZ - 2.7, RX + 2.7, RZ + 2.7, 5.2, .2, .06)
for f, a in (('w', RZ - 1.2), ('w', RZ + 1.3), ('n', RX + 1.2), ('s', RX - .8)): pencere(f, RX - 2.6, RZ - 2.6, RX + 2.6, RZ + 2.6, a, 3.1, 1., .8, True)
kapi('n', RX - 2.6, RZ - 2.6, RX + 2.6, RZ + 2.6, RX - 1.1, 'gri'); lab('RADAR', RX - 2.6, 2.1, RZ, 'w', 2.8, (.70, .16, .12), .03)
lathe('esya', RX, RZ, [(5.2, 1.3), (6.1, 1.3)], n=16, uv=SWU['gri']); t = np.linspace(-.55, math.pi / 2, 10); lathe('esya', RX, RZ, [(7.6 + 2.35 * math.sin(a), max(.01, 2.35 * math.cos(a))) for a in t], n=22, uv=SWU['beyaz'])   # radar küresi
for a in np.linspace(0, 6.2832, 12)[:-1]: tube('esya', [(RX + 2.37 * math.cos(b) * math.cos(a), 7.6 + 2.37 * math.sin(b), RZ + 2.37 * math.cos(b) * math.sin(a)) for b in np.linspace(-.5, 1.45, 7)], .018, uv=SWU['gri'], n=3)
tube('esya', [(RX + 2.2, 5.2, RZ + 2.2), (RX + 2.2, 11.5, RZ + 2.2)], .06, uv=SWU['kirmizi'], n=5, r2=.02); [cbox('gri', RX + 2.2 - w, y, RZ + 2.17, RX + 2.2 + w, y + .04, RZ + 2.23, skip='') for y, w in ((8.2, .7), (9.2, .5), (10.2, .35))]
[yaslan(f, p, a, b, .45, .8) for f, p, a, b in (('w', RX - 2.6, RZ - 2.5, RZ + 2.5), ('s', RZ + 2.6, RX - 2.5, RX + 2.5), ('e', RX + 2.6, RZ - 2.5, RZ + 2.5))]
def canak(x, z, yaw):
    """Yerdeki uydu çanağı."""
    a = math.radians(yaw); vbox(PC, x - .7, 0, z - .7, x + .7, .35, z + .7, (.9, .9, .92)); solid(x - .7, 0, z - .7, x + .7, .35, z + .7); tube('esya', [(x, .3, z), (x, 1.5, z)], .11, uv=SWU['gri'], n=8); d = f3((math.sin(a) * .8, .6, -math.cos(a) * .8)); s = f3((math.cos(a), 0, math.sin(a))); u = np.cross(s, d); u = u if u[1] > 0 else -u; o = f3((x, 1.75, z)); solid(x - .9, .35, z - .9, x + .9, 2.5, z + .9)
    for sg, dd in ((1, 0), (-1, -.03)):
        P, N, I = [], [], []; m = 18
        for r, h in ((0, 0), (.6, .09), (1.05, .28), (1.35, .47)):
            for t in np.linspace(0, 2 * np.pi, m + 1): e = s * math.cos(t) + u * math.sin(t); P.append(o + e * r + d * (h + dd)); q = d - e * r * .55; N.append(q / np.linalg.norm(q) * sg)
        for i in range(3):
            for j in range(m): k = i * (m + 1) + j; I += [k, k + m + 1, k + m + 2, k, k + m + 2, k + 1]
        add('esya', 0, P, N, [SWU['beyaz' if sg > 0 else 'gri']] * len(P), 1, I)
    f = o + d * 1.15; [tube('esya', [o + (s * math.cos(t) + u * math.sin(t)) * 1.3 + d * .45, f], .018, uv=SWU['gri'], n=3) for t in (.5, 2.6, 4.7)]; tube('esya', [f, f - d * .18], .07, uv=SWU['koyu'], n=7)
canak(48.6, 52.4, 220); canak(58.2, 52.8, 150)
mark('A', 50.8, 44.6, 55.6, 49.4, .045); mark('tara', 50, 43.6, 56.4, 44.1, .042); wall(46.6, 41.2, 46.6, 44.4, h=1.15, tex=PC, col=(250, 250, 250)); wall(46.6, 50.2, 46.6, 55, h=1.15, tex=PC, col=(250, 250, 250)); wall(46.6, 41.2, 50.2, 41.2, h=1.15, tex=PC, col=(250, 250, 250)); wall(55.4, 41.2, 61, 41.2, h=1.15, tex=PC, col=(250, 250, 250))
kapak(46.45, 41.2, 46.75, 44.4, 1.24, .09, .02); kapak(46.45, 50.2, 46.75, 55, 1.24, .09, .02); kapak(46.8, 41.05, 50.2, 41.35, 1.24, .09, .02); kapak(55.4, 41.05, 61, 41.35, 1.24, .09, .02)
sandiklar(48., 46.4, 1, 2, 1, True); sandiklar(57., 45.4, 2, 1, 1); sandiklar(57.2, 45.45, 1, 1, 1, y=.74); torba(52., 51.6, 3.1); ammo(50.2, 42.4, 3); ammo(59.6, 49.4, 2, True); barrel((60.6, 42.6), (61.2, 43.1))
# ---------------- pist, çadırlar, ara siperler ----------------
heli(39.4, 32.6, .05)
cadir(32.6, 42.4, 37.2, 49.6, 'z'); cadir(50.4, 31.2, 56.6, 35.6, 'x')
for x, z in ((33.3, 44.6), (33.3, 47.4)): vbox(TH, x - .35, .42, z - .95, x + .35, .5, z + .95, (.8, .72, .62), skip=''); cbox('yesil', x - .33, .5, z - .93, x + .33, .62, z + .93, skip=''); [cbox('koyu', x + a, 0, z + b, x + a + .05, .42, z + b + .05) for a in (-.33, .28) for b in (-.9, .85)]; solid(x - .35, 0, z - .95, x + .35, .62, z + .95)
sandiklar(36., 46.8, 1, 1, 1, True, 1.2, kar=False); ammo(54.4, 34.8, 2); ammo(52., 34.9, 1)
torba(31.4, 30.2, 3.1, 6, True); torba(47.4, 37.2, 3.1, 6); torba(33.4, 39.6, 3.7, 6); torba(12.4, 28.2, 3.7, 6, True); torba(12.4, 38.8, 3.7, 6, True); torba(23.4, 33.4, 3.1, 6, True); torba(66.2, 28.8, 3.1, 6, True); torba(66.4, 40.4, 3.7, 6); torba(38.2, 23., 3.1, 6)
bariyer(18.2, 37.6, 2); bariyer(27.6, 36.8, 2); bariyer(44.4, 26.4, 2, True); bariyer(61.4, 36.4, 2, True); bariyer(9.4, 21.6, 2); bariyer(69.4, 24.6, 2)
konteyner(57.6, 30.6, (.30, .38, .32), True, ad='NEXUS LINE'); konteyner(33.2, 13.4, (.24, .32, .42), True, ad='DENİZHAN') if False else None; konteyner(64.4, 52.4, (.58, .30, .20), ad='KARADENİZ'); konteyner(8.6, 50.2, (.46, .47, .48), True, ad='POYRAZ LOJİSTİK'); konteyner(35.2, 52.8, (.30, .38, .32), ad='NEXUS LINE'); konteyner(18.2, 53.4, (.24, .32, .42), ad='DENİZHAN')
acik(66.2, 9.2, (.30, .38, .32), True); kapak(66.25, 9.25, 68.6, 15.2, 2.58, .17, .06)
tank(70.4, 19.6, 1.9, 3.4, 'YAKIT'); lathe('kar', 70.4, 19.6, [(3.62, 1.86), (3.8, 1.7), (4.62, .3), (4.66, 0)], KC, n=20); barrel((67.6, 17.6), (68.2, 17.2)); jn = put('jenerator', 64.9, 0, 22.6, 90, 1.25) if 'jenerator' in MOD2 else None
sandiklar(37.8, 9.4, 1, 2, 1); sandiklar(32.4, 21.4, 1, 1, 1, True); sandiklar(36.6, 15., 1, 2, 1, True); sandiklar(11.2, 15.4, 1, 2, 1, True); sandiklar(31.4, 38., 1, 1, 1) if False else None; sandiklar(44.6, 46.6, 1, 2, 1, True) if False else None; sandiklar(41.6, 42.6, 1, 2, 1); sandiklar(40.2, 50.4, 1, 1, 1, True); sandiklar(63.4, 26.2, 1, 2, 1); sandiklar(70.2, 42.6, 1, 2, 1, True)
odun(24.4, 19.2); odun(30.4, 55., 6, 3); odun(55., 56.) if False else None; odun(12.6, 41.8 + 3.4, 5, 3, 1.8)
car(1, 10.4, 25.2, True); kapak(9.75, 24.3, 11.05, 26.7, 1.98, .1, .0); car(3, 69.8, 47.2, True, True); kapak(68.9, 45.3, 70.7, 49.3, 3.26, .13, .0); covered(31., 26.) if False else None
put('jenerator', 30.4, 0, 47.4, 0, 1.2) if 'jenerator' in MOD2 else None; solid(64.4, 0, 22.1, 65.4, .8, 23.1)
for a in ((8.8, 9.2), (71.2, 9.2), (8.8, 54.8 - 7.9 if False else 41.6 + 13.2), (71.2, 55)): kule(*a)
# ağaç, kaya, kar yığını, lamba
for x, z, h in ((12.4, 11.6, 7.5), (31., 11.4, 6.8), (32.4, 16.2, 8.), (39.4, 23.8 - 13.8 + 1.4, 6.2), (30.8, 21.2, 6.4), (12.2, 19.8, 7.2), (13.2, 55.2, 7.), (30.8, 52.2, 7.8), (45., 55.8, 6.6), (61.8, 55.8, 7.4), (38.4, 40.8 + 14.9 - 4.2, 6.) if False else (39., 56.2, 6.4), (72., 28., 6.2), (63.2, 39.4 - 11.6 + 1.6, 6.8), (11.4, 46., 6.6), (45.6, 38.8, 5.6)): cam(x, z, h + 1.4)
for x, z, r, h in ((35., 18.8, 1.1, 1.2), (12.6, 48.6, .9, .9), (68.4, 33.8 - 9.2 + 12.4, .8, .8) if False else (45.2, 50.4, .9, 1.), (22.6, 40.4, 1., 1.05), (38.6, 46.4, .85, .95)): kaya(x, z, r, h)
for x, z, r, h, k in ((20.4, 31.4, 1.5, 1.05, True), (29.6, 40.6, 1.4, 1., True), (58.8, 38.9, 1.5, 1.05, True), (40.4, 25.4, 1.3, .95, True) if False else (34.6, 24.6, 1.3, 1., True), (64.4, 34.6, 1.4, 1., True), (13.8, 33.2, 1.1, .3, False), (26.4, 31., 1.2, .28, False), (47., 31.6, 1., .28, False), (38.2, 38.8, 1.3, .3, False), (10.6, 57., 1.6, .45, False), (56., 57.2, 1.4, .4, False), (24., 8.2, 1.5, .4, False), (70., 38., 1.2, .3, False), (43., 7.8, 1., .3, False)): tumsek(x, z, r, h, k)
def isikdirek(x, z, yaw): put('lamba', x, -.02, z, yaw, 1.15); solid(x - .1, 0, z - .1, x + .1, 4.4, z + .1)
for a in ((14.2, 31.8, 0), (30., 39.2, 180), (48.6, 39.4, 180), (66.8, 31.6 - .1, 0), (31.2, 24.2, 90), (62.4, 8., 0)): isikdirek(*a)
# Telsiz direği ve bayrak
tube('esya', [(9.4, 0, 39.9), (9.4, 8.6, 39.9)], .06, uv=SWU['acik'], n=7, r2=.035); solid(9.3, 0, 39.8, 9.5, 5, 40.); lathe('esya', 9.4, 39.9, [(8.6, .07), (8.72, .07), (8.76, 0)], n=8, uv=SWU['sari'])
FL = [(9.44 + i * .3, 0, 39.9 + .09 * math.sin(i * 1.5)) for i in range(7)]
for p, q in zip(FL, FL[1:]): [quad('esya', (p[0], 7.1, p[2]), (q[0], 7.1, q[2]), (q[0], 8.4, q[2]), (p[0], 8.4, p[2]), uv=[SWU['mavi']] * 4, n=(0, 0, s)) for s in (1, -1)]
for s, f in ((.012, 's'), (-.012, 'n')): lab('NEXUS', 10.35, 7.45, 39.9, f, 1.5, (.95, .95, .95), .12)
for a in (('A>', 29.4, 1.2, 44.9, 'e', 1., 1.), ('B>', 15.6, 1.2, 28.0, 'w', 1., 1.) if False else ('B', 42, 4.2, 21.6, 'w', 1.2, 1.2), ('B', 56.6, 4.2, 25, 's', 1.2, 1.2), ('A', RX - 2.6, 3.9, RZ, 'w', 1.1, 1.1), ('A>', 23.4, .1, 41.2, 'n') if False else ('B>', 28.6, .9, 23.6, 'e', 1., 1.)): sign(*a)
for a, b in (((14.2, 5.2, 31.8), (22, 4.3, 25.7)), ((22, 4.3, 25.7), (31.2, 5.2, 24.2)), ((31.2, 5.2, 24.2), (42, 5.4, 22)), ((30, 5.2, 39.2), (22, 4.4, 46.9)), ((30, 5.2, 39.2), (48.6, 5.2, 39.4)), ((48.6, 5.2, 39.4), (62.8, 5., 45.4))): wire(a, b, .5)
# ---------------- doğuş ve bomba noktaları ----------------
ATT = [(8.8, 35.4), (8.8, 33.2), (11., 34.4), (11., 36.8), (8.8, 37.6)]; DEF = [(71.4, 35.4), (71.4, 33.2), (69.2, 34.4), (69.2, 36.4), (71.4, 37.6)]
SITES = [(48.4, 42.8, 57.6, 50.8), (47.6, 12.8, 56.4, 21.2)]
