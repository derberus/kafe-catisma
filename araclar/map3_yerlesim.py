# "Demir Liman" haritasının yerleşimi (build_map2.py ... liman). x doğu, z güney; kuzeyde deniz. Bombayı kuran batıdan, imha eden doğudan başlar.
r3 = np.random.default_rng(31)
# ---------------- yazılar (delikli resim, 1024 x 1024) ----------------
I3 = Image.new('RGBA', (1024, 1024), (255, 255, 255, 0)); I3U = {}
def yaz3(n, i, w, s=None):
    x, y = (i % 2) * 512, (i // 2) * 128; im = Image.new('RGBA', (w, 128), (255, 255, 255, 0)); d = ImageDraw.Draw(im); s = s or n; f = F(104)
    while d.textlength(s, font=f) > w - 24: f = F(f.size - 4)
    d.text((w / 2, 66), s, font=f, fill=(255, 255, 255, 255), anchor='mm'); I3.paste(paint(im, 90 + i), (x, y)); e = .5 / 1024; I3U[n] = ([(x / 1024 + e, (y + 127) / 1024), ((x + w) / 1024 - e, (y + 127) / 1024), ((x + w) / 1024 - e, y / 1024 + e), (x / 1024 + e, y / 1024 + e)], w / 128)
for i, n in enumerate(('NEXUS LINE', 'KARADENİZ', 'DENİZHAN', 'POYRAZ LOJİSTİK')): yaz3(n, i, 512)
yaz3('M/V DEMİR YILDIZ', 4, 1024); yaz3('DEMİR LİMAN', 6, 1024)
for i, n in enumerate(('RIHTIM 1', 'RIHTIM 2', 'DEPO 3', 'GÜMRÜK', 'VİNÇ SAHASI', 'NXLU 482 610', 'AKARYAKIT', '40 T')): yaz3(n, 8 + i, 512)
I3.save(A + '/tex/isaret3.png', optimize=True)
def lab(n, x, y, z, face, w, col=(1, 1, 1), d=.03):
    u, k = I3U[n]; _, e, nn = AX[face]; o = f3((x, y, z)) + f3(nn) * d; e = f3(e); h = w / k; quad('isaret3', o - e * w / 2, o + e * w / 2, o + e * w / 2 + (0, h, 0), o - e * w / 2 + (0, h, 0), uv=u, col=col, flag=1)
# deniz: iki yönde dikişsiz dalga eğimi (kırmızı-yeşil) ve köpük (mavi)
if True:
    n_ = 256; fx_, fy_ = np.meshgrid(np.fft.fftfreq(n_) * n_, np.fft.fftfreq(n_) * n_); q_ = np.hypot(fx_, fy_) + 1e-6; a_ = np.exp(-(q_ / 26.) ** 2) / q_ ** 1.1 * (q_ > 2.5) * (.35 + np.abs(fx_ * .85 + fy_ * .5) / q_); h_ = np.real(np.fft.ifft2(np.fft.fft2(np.random.default_rng(8).normal(size=(n_, n_))) * a_)); h_ /= h_.std()
    gx_ = np.roll(h_, -1, 1) - np.roll(h_, 1, 1); gy_ = np.roll(h_, -1, 0) - np.roll(h_, 1, 0); s_ = max(gx_.std(), gy_.std()); Image.fromarray(np.stack([gx_ / s_ * 42 + 128, gy_ / s_ * 42 + 128, h_ * 40 + 128], 2).clip(0, 255).astype('u1')).save(A + '/tex/su.jpg', quality=92)

# ---------------- liman eşyaları ----------------
RENK = [(.62, .20, .15), (.17, .33, .52), (.72, .50, .16), (.22, .42, .32), (.46, .47, .48), (.70, .34, .14), (.13, .22, .36), (.52, .16, .18), (.66, .66, .62)]
ADD0 = add
def yakin(fn):   # içindeki her şey yalnız yakından çizilir (bayrak 10)
    globals()['add'] = lambda t, fl, *a: ADD0(t, 10 if fl == 0 else fl, *a)
    try: fn()
    finally: globals()['add'] = ADD0
def kont(x0, z0, col=None, alongZ=False, y=0., faces='nsew', ad=None):
    """Konteyner: yakından gerçek oluklu, uzaktan düz kutu."""
    col = RENK[r3.integers(len(RENK))] if col is None else col; k = float(r3.uniform(.86, 1.08)); c = tuple(v * k for v in col); L, w, h = 6.06, 2.44, 2.59; x1, z1 = (x0 + w, z0 + L) if alongZ else (x0 + L, z0 + w)
    yakin(lambda: container(x0, z0, c, alongZ, y, faces=faces)); vbox(KO, x0, y, z0, x1, y + h, z1, c, skip='b' + ''.join(q for q in 'nsew' if q not in faces), flag=11)
    if ad:
        for f in (('n', 's') if not alongZ else ('e', 'w')):
            if f in faces: lab(ad, (x0 + x1) / 2 if not alongZ else (x1 if f == 'e' else x0), y + 1.25, (z0 + z1) / 2 if alongZ else (z1 if f == 's' else z0), f, 3.6, (.95, .95, .92))
ADLAR = ['NEXUS LINE', 'KARADENİZ', 'DENİZHAN', 'POYRAZ LOJİSTİK', None, None, None]
def istif(x0, z0, H, alongZ=False):
    """Konteyner istifi: H[sıra z][sütun x] = kat sayısı. Birbirine değen yüzler çizilmez."""
    H = np.array(H); a, b = (6.16, 2.52) if not alongZ else (2.52, 6.16); hh = lambda j, i: H[j, i] if 0 <= j < H.shape[0] and 0 <= i < H.shape[1] else 0
    for j in range(H.shape[0]):
        for i in range(H.shape[1]):
            for y in range(H[j, i]):
                f = ''.join(k for k, d in (('n', (j - 1, i)), ('s', (j + 1, i)), ('w', (j, i - 1)), ('e', (j, i + 1))) if hh(*d) <= y); kont(x0 + i * a, z0 + j * b, alongZ=alongZ, y=y * 2.6, faces=f or 'n', ad=ADLAR[r3.integers(len(ADLAR))])
def acik(x0, z0, c, alongZ=False):
    """İçinden geçilen boş konteyner."""
    L, w, h, t = 6.06, 2.44, 2.59, .07; x1, z1 = (x0 + w, z0 + L) if alongZ else (x0 + L, z0 + w); ic = tuple(v * .75 for v in c)
    for s in (0, 1):
        q = (x0 if s == 0 else x1 - t, z0, x0 + t if s == 0 else x1, z1) if alongZ else (x0, z0 if s == 0 else z1 - t, x1, z0 + t if s == 0 else z1); vbox(KO, q[0], 0, q[1], q[2], h, q[3], c, skip='tb'); solid(q[0], 0, q[1], q[2], h, q[3])
        for m in range(10):   # iç kaburgalar
            u = .35 + m * .6
            if alongZ: a = x0 + t if s == 0 else x1 - t - .05; vbox(KO, a, .05, z0 + u, a + .05, h - .1, z0 + u + .22, ic, skip='tb')
            else: a = z0 + t if s == 0 else z1 - t - .05; vbox(KO, x0 + u, .05, a, x0 + u + .22, h - .1, a + .05, ic, skip='tb')
    vbox(KO, x0, h - .12, z0, x1, h, z1, c, skip=''); solid(x0, h - .12, z0, x1, h, z1); vbox(TH, x0 + .05, 0, z0 + .05, x1 - .05, .05, z1 - .05, (.7, .66, .6))
    for e in (0, 1):   # açık kapı kanatları
        for s in (0, 1):
            if alongZ: X = x0 - .02 if s == 0 else x1 - .04; Z = z0 - 1.12 if e == 0 else z1; vbox(KO, X, .1, Z, X + .06, h - .1, Z + 1.12, c, skip='')
            else: X = x0 - 1.12 if e == 0 else x1; Z = z0 - .02 if s == 0 else z1 - .04; vbox(KO, X, .1, Z, X + 1.12, h - .1, Z + .06, c, skip='')
def teker(x, z, yaw, s=1.35):
    """Lastik ve içinde jant (iki yüzü kapalı)."""
    put('lastik', x, 0, z, yaw, s); r, y = .205 * s, .33 * s; d = f3((1, 0, 0)) if yaw == 0 else f3((0, 0, 1)); u = f3((0, 0, 1)) if yaw == 0 else f3((1, 0, 0))
    for sg in (-1, 1):
        for q, w_, c in ((r, .035 * s, 'gri'), (r * .42, .055 * s, 'koyu')):
            o = f3((x, y, z)) + d * sg * w_; add('esya', 0, [o] + [o + u * q * math.cos(t) + f3((0, q * math.sin(t), 0)) for t in np.linspace(0, 6.2832, 13)], d * sg, [SWU[c]] * 14, 1, [(0, i, i + 1) for i in range(1, 13)])
def tir(x, z, c, alongZ=False, ters=False, yuk=True):
    """Çekici ve konteyner taşıyan dorse; boy 9.6 m. x, z: merkez."""
    fr_ = lambda u, v: (x + (v if alongZ else (-u if ters else u)), z + ((-u if ters else u) if alongZ else v))
    def kb(cc, u0, y0, v0, u1, y1, v1, **k): (a, b), (d, e) = fr_(u0, v0), fr_(u1, v1); cbox(cc, min(a, d), y0, min(b, e), max(a, d), y1, max(b, e), **k)
    def ks(u0, y0, v0, u1, y1, v1): (a, b), (d, e) = fr_(u0, v0), fr_(u1, v1); solid(a, y0, b, d, y1, e)
    kb('koyu', -4.7, .95, -.45, 4.2, 1.18, .45, skip=''); kb('koyu', -4.7, 1.12, -1.2, 1.5, 1.24, 1.2, skip='')
    for u in (-4.0, -2.7, 1.9, 3.95):
        for v in (-1.02, 1.02): a, b = fr_(u, v); teker(a, b, 90 if not alongZ else 0, 1.45)
    kb('koyu', -4.75, .5, -1.15, -4.6, 1.1, 1.15, skip=''); [kb('kirmizi', -4.78, .95, v, -4.7, 1.08, v + .3, skip='') for v in (-1.1, .8)]
    kb('beyaz', 2.75, .75, -1.2, 4.75, 2.0, 1.2, skip=''); kb('beyaz', 2.75, 2.0, -1.2, 4.6, 3.05, 1.2, skip=''); kb('siyah', 4.55, 2.02, -1.05, 4.66, 2.8, 1.05, skip=''); [kb('siyah', 3.6, 2.05, v, 4.45, 2.75, v + .03, skip='') for v in (-1.22, 1.19)]
    kb('koyu', 4.7, .45, -1.2, 4.88, .95, 1.2, skip=''); kb('gri', 4.74, 1.05, -.7, 4.79, 1.75, .7, skip=''); [kb('isik', 4.86, .6, v, 4.91, .8, v + .3, skip='') for v in (-1.05, .75)]; kb('gri', 2.45, 1.2, .85, 2.6, 3.2, 1.0, skip='')
    ks(2.6, .3, -1.2, 4.9, 3.05, 1.2); ks(-4.75, .9, -1.2, 2.6, 1.25, 1.2); ks(-4.6, .3, -1.2, -2.1, .95, 1.2)
    if yuk: a, b = fr_(-1.58, 0); kont(a - (1.22 if alongZ else 3.03), b - (3.03 if alongZ else 1.22), c, alongZ, 1.25, ad='NEXUS LINE')
def forklift(x, z, yaw=0):
    s = {0: 1, 180: -1}[yaw]; b = lambda c, x0, y0, z0, x1, y1, z1: cbox(c, x + min(s * x0, s * x1), y0, z + z0, x + max(s * x0, s * x1), y1, z + z1, skip='')
    b('sari', -1.1, .35, -.55, .75, .95, .55); b('koyu', -1.25, .4, -.5, -1.05, 1.15, .5); b('koyu', -.65, .95, -.25, -.1, 1.1, .25); b('koyu', -.75, 1.1, -.25, -.62, 1.6, .25)
    for u in (-.95, .6):
        for v in (-.5, .47): b('koyu', u, .95, v, u + .06, 2.1, v + .05)
    b('sari', -.98, 2.08, -.53, .68, 2.14, .55); [b('koyu', .82, .1, v, .92, 2.3, v + .1) for v in (-.42, .32)]; b('koyu', .9, .5, -.5, .96, .95, .5); [b('gri', .92, .12, v, 2.0, .17, v + .12) for v in (-.35, .23)]
    for u in (-.75, .5):
        for v in (-.5, .5): teker(x + s * u, z + v, 90, .95)
    solid(x - 1.2, 0, z - .57, x + 1.0, 1.15, z + .57); solid(x - .95, 1.1, z - .52, x + .7, 2.14, z + .52)
def baba(x, z=6.9): lathe('esya', x, z, [(.03, .34), (.10, .34), (.12, .19), (.42, .17), (.50, .30), (.58, .28), (.60, 0)], n=10, uv=SWU['koyu']); solid(x - .28, 0, z - .28, x + .28, .6, z + .28)
def direk(x, z):   # saha aydınlatma direği
    tube('esya', [(x, 0, z), (x, 17, z)], .16, uv=SWU['gri'], n=8, r2=.08); vbox(PC, x - .4, 0, z - .4, x + .4, .5, z + .4, (1, .98, .94)); solid(x - .4, 0, z - .4, x + .4, .5, z + .4); solid(x - .16, .5, z - .16, x + .16, 6, z + .16); cbox('gri', x - 1.3, 16.8, z - .08, x + 1.3, 16.95, z + .08, skip='')
    for a in (-1.1, -.4, .4, 1.1): cbox('acik', x + a - .25, 16.5, z - .15, x + a + .25, 16.95, z + .22, skip='')
def bagla(a, b, w, c, skip=''):   # iki nokta arasında köşeli kiriş
    tube('esya', [a, b], w * .7, uv=SWU[c], n=4)
def vinc(x, c='sari', kol=True):
    """Rıhtım vinci: raylar z 8.2 ve 17.4; kolu geminin üstüne uzanır."""
    for z in (8.2, 17.4):
        for s in (-5.2, 5.2):
            cbox(c, x + s - .42, .9, z - .42, x + s + .42, 17., z + .42, skip=''); cbox('koyu', x + s - 1.1, .12, z - .3, x + s + 1.1, .95, z + .3, skip=''); solid(x + s - 1.1, 0, z - .42, x + s + 1.1, .95, z + .42); solid(x + s - .42, 0, z - .42, x + s + .42, 17, z + .42); [cbox('sari' if c != 'sari' else 'siyah', x + s - .44, h, z - .44, x + s + .44, h + .22, z + .44, skip='tb') for h in (1.1, 1.55)]
        cbox(c, x - 5.2, 6.6, z - .4, x + 5.2, 7.7, z + .4, skip=''); solid(x - 5.2, 6.6, z - .4, x + 5.2, 7.7, z + .4); cbox(c, x - 5.2, 16.2, z - .4, x + 5.2, 17.3, z + .4, skip='')
    for s in (-5.2, 5.2): cbox(c, x + s - .3, 11.2, 8.2, x + s + .3, 12., 17.4, skip=''); bagla((x + s, 1.2, 17.2), (x + s, 11.2, 8.6), .45, c); bagla((x + s, 16.6, 8.4), (x + s * .3, 26, 12.8), .5, c); bagla((x + s, 16.6, 17.2), (x + s * .3, 26, 12.8), .4, c)
    for s in (-1.7, 1.7):   # ana kiriş, iki yanı korkuluklu
        cbox(c, x + s - .32, 17.3, -18, x + s + .32, 18.7, 27, skip=''); bagla((x + s * .9, 26, 12.8), (x + s, 18.7, -15), .16, 'gri'); bagla((x + s * .9, 26, 12.8), (x + s, 18.7, -3), .16, 'gri'); bagla((x + s * .9, 26, 12.8), (x + s, 18.7, 26), .16, 'gri'); cbox('gri', x + s * 1.25 - .02, 19.6, -18, x + s * 1.25 + .02, 19.66, 27, skip='')
        for z in np.arange(-18, 27.1, 3.): cbox('gri', x + s * 1.25 - .02, 18.7, z - .02, x + s * 1.25 + .02, 19.6, z + .02, skip='tb')
    for z in np.arange(-17.8, 27, 4.9): cbox(c, x - 1.7, 17.6, z - .2, x + 1.7, 18.2, z + .2, skip='')
    cbox('beyaz', x - 2.1, 18.8, 16.5, x + 2.1, 21.6, 24, skip=''); cbox('koyu', x - 2.2, 21.6, 16.4, x + 2.2, 21.75, 24.1, skip=''); [cbox('siyah', x + s, 19.7, z, x + s + .06, 20.7, z + 1., skip='') for s in (-2.13, 2.07) for z in (17.5, 20, 22.4)]
    cbox('beyaz', x + 1.9, 15., -4.5, x + 3.6, 17., -2.6, skip=''); cbox('siyah', x + 1.95, 15.1, -4.56, x + 3.55, 16.4, -4.48, skip=''); cbox('siyah', x + 3.56, 15.4, -4.4, x + 3.64, 16.5, -2.9, skip='')   # operatör kabini
    cbox('koyu', x - 1.4, 16.9, -3.4, x + 1.4, 17.4, -.6, skip=''); [tube('esya', [(x + a, 16.9, -2 + b), (x + a, 11.4, -2 + b)], .03, uv=SWU['siyah'], n=3) for a in (-1.2, 1.2) for b in (-.8, .8)]; cbox('sari', x - 3., 11., -3.1, x + 3., 11.4, -.9, skip=''); vbox(KO, x - 3.03, 8.35, -3.2, x + 3.03, 10.94, -.76, (.70, .34, .14), skip='')
    for y in range(3, 33):   # merdiven
        cbox('gri', x + 5.65, y * .5, 17.15, x + 5.69, y * .5 + .04, 17.65, skip='')
    for z in (17.15, 17.63): cbox('gri', x + 5.64, 1.4, z, x + 5.7, 17, z + .04, skip='')
    lab('40 T', x, 6.85, 17.82, 's', 2.4, (.12, .12, .12) if c == 'sari' else (1, 1, 1)); lab('40 T', x, 6.85, 7.78, 'n', 2.4, (.12, .12, .12) if c == 'sari' else (1, 1, 1))
def tank(x, z, r, h, ad=None):
    lathe(GP, x, z, [(0, r), (h, r), (h + .05, r + .06), (h + .16, r + .06), (h + .2, r - .1), (h + 1., 0)], (1.25, 1.25, 1.22), n=28)
    for y in (h * .33, h * .66): lathe('esya', x, z, [(y, r + .02), (y + .1, r + .02)], n=28, uv=SWU['gri'])
    for a in (.38, .92): solid(x - r * math.sin(a * math.pi / 2), 0, z - r * math.cos(a * math.pi / 2), x + r * math.sin(a * math.pi / 2), h, z + r * math.cos(a * math.pi / 2))
    solid(x - r * .71, 0, z - r * .71, x + r * .71, h, z + r * .71)
    for s in (-.22, .22): tube('esya', [(x + s, .1, z + r + .16), (x + s, h + .9, z + r + .16)], .03, uv=SWU['gri'], n=4)
    for y in np.arange(.4, h + .6, .4): cbox('gri', x - .22, y, z + r + .14, x + .22, y + .03, z + r + .18, skip='')
    if ad:
        for t in np.linspace(-.35, .35, 1): lab(ad, x - 2.2 if False else x, h * .72, z - r, 'n', 2.6, (.7, .12, .1), .12)
def vagon(x, z, tip, c=(.5, .3, .22)):
    """Yük vagonu, boy 12.4 m."""
    cbox('koyu', x - 6.2, .85, z - 1.25, x + 6.2, 1.15, z + 1.25, skip='')
    for b in (-4.4, 4.4):
        cbox('koyu', x + b - 1.2, .45, z - 1., x + b + 1.2, .85, z + 1., skip='')
        for a in (-.8, .8):
            for s in (-.75, .75): tube('esya', [(x + b + a, .5, z + s - .06), (x + b + a, .5, z + s + .06)], .42, uv=SWU['koyu'], n=12); P = [(x + b + a, .5, z + s * 1.09)] + [(x + b + a + .42 * math.cos(t), .5 + .42 * math.sin(t), z + s * 1.09) for t in np.linspace(0, 6.2832, 13)]; add('esya', 0, P, (0, 0, np.sign(s)), [SWU['gri']] * 14, 1, [(0, i, i + 1) for i in range(1, 13)])
    for s in (-6.2, 6.2): [tube('esya', [(x + s, 1., z + v), (x + s * 1.06, 1., z + v)], .14, uv=SWU['koyu'], n=8) for v in (-.8, .8)]
    solid(x - 6.2, .35, z - 1.25, x + 6.2, 1.15, z + 1.25)
    if tip == 'kapali':
        vbox(FW, x - 6.1, 1.15, z - 1.35, x + 6.1, 3.7, z + 1.35, c, skip='bt'); quad(SA, (x - 6.15, 3.7, z + 1.42), (x + 6.15, 3.7, z + 1.42), (x + 6.15, 4.15, z), (x - 6.15, 4.15, z), col=(.5, .5, .5)); quad(SA, (x + 6.15, 3.7, z - 1.42), (x - 6.15, 3.7, z - 1.42), (x - 6.15, 4.15, z), (x + 6.15, 4.15, z), col=(.5, .5, .5)); solid(x - 6.1, 1.1, z - 1.35, x + 6.1, 4., z + 1.35)
        for s in (-6.1, 6.1): add(FW, 0, [(x + s, 3.7, z - 1.35), (x + s, 3.7, z + 1.35), (x + s, 4.15, z)], (np.sign(s), 0, 0), [(0, .2), (1, .2), (.5, 0)], c, [0, 1, 2])
        for s, f in ((1.36, 1), (-1.36, -1)):
            cbox('pas', x - 1.4, 1.2, z + s - .04, x + 1.4, 3.55, z + s + .04, skip=''); [cbox('koyu', x + a, 1.2, z + s - .06, x + a + .06, 3.6, z + s + .06, skip='') for a in (-1.45, -.03, 1.4, -5.9, -3.6, 3.6, 5.8)]
    elif tip == 'kont': kont(x - 6.13, z - 1.22, y=1.16, ad='KARADENİZ'); kont(x + .07, z - 1.22, y=1.16, ad='DENİZHAN')
    else:
        for s in (-1.3, 1.24): vbox(PA, x - 6.1, 1.15, z + s, x + 6.1, 2.25, z + s + .06, (1., .9, .85), skip='b'); solid(x - 6.1, 1.1, z + s, x + 6.1, 2.25, z + s + .06)
        for s in (-6.1, 6.04): vbox(PA, x + s, 1.15, z - 1.3, x + s + .06, 2.25, z + 1.3, (1., .9, .85), skip='b')
        solid(x - 6.1, 1.1, z - 1.3, x + 6.1, 1.85, z + 1.3); quad(TA, (x - 6., 1.8, z + 1.24), (x + 6., 1.8, z + 1.24), (x + 6., 1.8, z - 1.24), (x - 6., 1.8, z - 1.24), col=(.45, .42, .40))
def hangar(x0, z0, x1, z1, h, c=IRC if 'IRC' in globals() else (176, 180, 178), yon='x', kapi=(), ad=None):
    """Kapalı sac ambar (içine girilmez): beton etek, beşik çatı, kepenkler. kapi: (yüz, konum)."""
    B(FW, x0, 1.1, z0, x1, h, z1, c); B(PC, x0 - .04, 0, z0 - .04, x1 + .04, 1.1, z1 + .04, (240, 236, 228)); g = .22
    if yon == 'x':
        m = (z0 + z1) / 2; t = h + (m - z0) * g; quad(SA, (x0 - .3, h - .05, z1 + .35), (x1 + .3, h - .05, z1 + .35), (x1 + .3, t, m), (x0 - .3, t, m), col=(.62, .63, .62)); quad(SA, (x1 + .3, h - .05, z0 - .35), (x0 - .3, h - .05, z0 - .35), (x0 - .3, t, m), (x1 + .3, t, m), col=(.62, .63, .62))
        for x, s in ((x0, -1), (x1, 1)): add(FW, 0, [(x, h, z0), (x, h, z1), (x, t, m)], (s, 0, 0), [(0, .5), ((z1 - z0) / 2.6, .5), ((z1 - z0) / 5.2, 0)], [v / 200 for v in c], [0, 1, 2])
    else:
        m = (x0 + x1) / 2; t = h + (m - x0) * g; quad(SA, (x1 + .35, h - .05, z1 + .3), (x1 + .35, h - .05, z0 - .3), (m, t, z0 - .3), (m, t, z1 + .3), col=(.62, .63, .62)); quad(SA, (x0 - .35, h - .05, z0 - .3), (x0 - .35, h - .05, z1 + .3), (m, t, z1 + .3), (m, t, z0 - .3), col=(.62, .63, .62))
        for z, s in ((z0, -1), (z1, 1)): add(FW, 0, [(x0, h, z), (x1, h, z), (m, t, z)], (0, 0, s), [(0, .5), ((x1 - x0) / 2.6, .5), ((x1 - x0) / 5.2, 0)], [v / 200 for v in c], [0, 1, 2])
    for f, p in kapi:
        _, e, nn = AX[f]; o = f3((p, 0, z1 if f == 's' else z0) if f in 'ns' else (x1 if f == 'e' else x0, 0, p)); e, nn = f3(e), f3(nn); q = lambda u, v, d: o + e * u + f3((0, v, 0)) + nn * d
        for i in range(12): v0, v1 = .05 + i * .33, .05 + (i + 1) * .33; quad(SA, q(-2, v0, .12), q(2, v0, .12), q(2, v1, .07), q(-2, v1, .07), col=(.40, .50, .62) if int(p) % 2 else (.66, .60, .46))
        for a, b in ((-2.18, -2), (2, 2.18)): r = [q(a, 0, .06), q(b, 4.2, .2)]; cbox('sari', *(float(min(r[0][i], r[1][i])) for i in range(3)), *(float(max(r[0][i], r[1][i])) for i in range(3)), skip='')
        r = [q(-2.18, 4.0, .06), q(2.18, 4.3, .26)]; cbox('gri', *(float(min(r[0][i], r[1][i])) for i in range(3)), *(float(max(r[0][i], r[1][i])) for i in range(3)), skip='')
    if ad: f, n, p, w = ad; lab(n, *((p, 4.6, z1 if f == 's' else z0) if f in 'ns' else (x1 if f == 'e' else x0, 4.6, p)), f, w, (.12, .16, .24), .06)

# ---------------- zemin ----------------
G = (170, 170, 170)
ground(AS, 0, 19, W, D, -.02, (152, 152, 152)); ground(BE, 0, 6, W, 19, .02, (196, 194, 188)); ground(BE, 22, 20.5, 84, 61, .02, (170, 168, 164)); ground(PC, 88, 20.5, 111, 36, .03, (245, 240, 230)); ground(BE, 90, 54, 116, 80, .06, (176, 176, 176))
for a in ((6, 62, 24, 90), (20.6, 48.6, 24, 62)): pass
ground(KA, 6, 19.5, 7.8, 80, .13, G); ground(KA, 120.2, 19.5, 122, 80, .13, G); ground(TA, 6, 81.4, 122, 89.4, .0, (128, 124, 118))
for x in np.arange(12, 118, 5.): mark('serit', x, 19.55, x + 2.4, 19.7, .03)
for z in np.arange(24, 78, 5.): mark('serit', 14.9, z, 15.05, z + 2.2, .0); mark('serit', 117.6, z, 117.75, z + 2.2, .0)
for x in np.arange(24, 84, 4.): mark('serit', x, 46.9, x + 2., 47.05, .03)
for k in range(7): mark('serit', 9. + k * 1.6, 52, 9.7 + k * 1.6, 55.4, .0)
mark('ok', 11, 30, 13, 34, .0); mark('ok', 118.4, 66, 120, 70, .0, 2); mark('tara', 34, 6.7, 44, 7.5, .03); mark('tara', 74, 6.7, 84, 7.5, .03)
for z in (7.75, 8.6, 16.95, 17.8): cbox('koyu', 6.2, .02, z - .04, 121.8, .045, z + .04)   # vinç rayları
# rıhtım kenarı: bordür, babalar, lastik usturmaçalar, korkuluk zinciri
vbox(PC, 0, -3.2, 5.7, W, .0, 6.02, (.78, .76, .72), skip='bs'); B(PC, 0, 0, 5.75, W, .28, 6.15, (250, 248, 240), 0)
for x in np.arange(1, 127, 2.): cbox('sari' if int(x) % 4 == 1 else 'siyah', x, .02, 5.74, x + 1, .285, 6.16)
for x in np.arange(9, 122, 9.): baba(x)
for x in np.arange(6, 122.1, 2.32):
    cbox('gri', x - .03, .28, 6.0, x + .03, 1.12, 6.06, skip='b')
for y in (.66, 1.08): tube('esya', [(6, y, 6.03), (122, y, 6.03)], .022, uv=SWU['gri'], n=4)
solid(0, 0, 4.8, W, 1.12, 6.12)
# deniz, karşı kıyı ve fener
for x in range(-160, 160, 40):
    for z0, z1 in ((-150, -90), (-90, -45), (-45, -15), (-15, 5.8)): quad('su', (x, -1.6, z1), (x + 40, -1.6, z1), (x + 40, -1.6, z0), (x, -1.6, z0), uv=[(x / 9, z1 / 9), ((x + 40) / 9, z1 / 9), ((x + 40) / 9, z0 / 9), (x / 9, z0 / 9)], flag=4)
yk = np.convolve(np.random.default_rng(4).random(60), np.ones(5) / 5, 'same') * 26 - 3
for i in range(40): x = -160 + i * 8.; quad(CI, (x, -1.8, -148), (x + 8, -1.8, -148), (x + 8, max(1., yk[i + 6]), -152), (x, max(1., yk[i + 5]), -152), col=(.50, .60, .62))
for i in range(26): put('bariyer', -62 + i * 5.2 + float(r3.uniform(-1, 1)), -1.9 + float(r3.uniform(-.3, .3)), -64 + float(r3.uniform(-1, 1)), float(r3.uniform(0, 180)), 3.2, (.7, .7, .68)) if i % 1 == 0 else None
lathe('esya', 74, -64, [(-1.6, 3.4), (1.2, 3.)], n=16, uv=SWU['gri'])
for k in range(5): lathe('esya', 74, -64, [(1.2 + k * 2.2, 1.7 - k * .14), (3.4 + k * 2.2, 1.7 - (k + 1) * .14)], n=16, uv=SWU['kirmizi' if k % 2 == 0 else 'beyaz'])
lathe('esya', 74, -64, [(12.2, 1.5), (12.4, 1.5), (12.4, .8), (14, .8)], n=16, uv=SWU['isik']); lathe('esya', 74, -64, [(14, 1.1), (15.2, 0)], n=16, uv=SWU['kirmizi'])
# ---------------- gemi: M/V Demir Yıldız ----------------
GX0, GX1, GZ = 23., 101., -2.6
def yari(t): return 6.3 * (math.sqrt(max(0., 1 - (1 - t / .2) ** 2)) if t < .2 else 1. if t < .92 else 1 - .22 * ((t - .92) / .08) ** 2)
ts = np.concatenate([np.linspace(0, .2, 11), np.linspace(.2, .92, 7)[1:], np.linspace(.92, 1, 4)[1:]]); XS = GX0 + ts * (GX1 - GX0); BB = [max(.12, yari(t)) for t in ts]; UST = [5.2 + 1.9 * max(0., 1 - t / .2) ** 1.5 for t in ts]
for s in (1, -1):
    for i in range(len(ts) - 1):
        for tex, c, lo, hi, k0, k1 in ((PA, (.95, .42, .36), (-1.8, -1.8), (-.4, -.4), .90, .95), (GP, (.20, .29, .42), (-.4, -.4), (UST[i], UST[i + 1]), .95, 1.)):
            kk = lambda j, k: BB[j] * (k if ts[j] > .15 else k * (.62 + .38 * ts[j] / .15) if k < 1 else 1.); q = [(XS[i], lo[0], GZ + s * kk(i, k0)), (XS[i + 1], lo[1], GZ + s * kk(i + 1, k0)), (XS[i + 1], hi[1], GZ + s * kk(i + 1, k1)), (XS[i], hi[0], GZ + s * kk(i, k1))]; q = q if s > 0 else [q[1], q[0], q[3], q[2]]; quad(tex, *q, col=c)
        q = [(XS[i], UST[i] - .12, GZ + s * (BB[i] + .03)), (XS[i + 1], UST[i + 1] - .12, GZ + s * (BB[i + 1] + .03)), (XS[i + 1], UST[i + 1] + .12, GZ + s * (BB[i + 1] + .03)), (XS[i], UST[i] + .12, GZ + s * (BB[i] + .03))]; quad('esya', *(q if s > 0 else [q[1], q[0], q[3], q[2]]), uv=[SWU['beyaz']] * 4)
quad(GP, (GX1, -1.8, GZ + BB[-1]), (GX1, -1.8, GZ - BB[-1]), (GX1, 5.2, GZ - BB[-1]), (GX1, 5.2, GZ + BB[-1]), col=(.20, .29, .42))
for i in range(len(ts) - 1): quad(SA, (XS[i], UST[i] - .3, GZ + BB[i]), (XS[i + 1], UST[i + 1] - .3, GZ + BB[i + 1]), (XS[i + 1], UST[i + 1] - .3, GZ - BB[i + 1]), (XS[i], UST[i] - .3, GZ - BB[i]), col=(.50, .28, .24))
solid(GX0 + 9, -2, GZ - 6.3, GX1, 5.2, GZ + 6.3); lab('M/V DEMİR YILDIZ', 47.5, 2.6, GZ + 6.3, 's', 12.5, (.95, .95, .93), .05); lab('NEXUS LINE', 74, 1.1, GZ + 6.3, 's', 15, (.95, .95, .93), .05)
for i in range(7):   # güverte yükü: uzaktan görülen düz kutular
    for j in range(4):
        for y in range(int(r3.integers(1, 4)) if i else 1): c = RENK[r3.integers(len(RENK))]; vbox(KO, 38.5 + i * 6.3, 5.3 + y * 2.62, GZ - 5.2 + j * 2.6, 44.5 + i * 6.3, 7.86 + y * 2.62, GZ - 2.7 + j * 2.6, c)
for y, x0, x1, b in ((5.2, 84.6, 96., 5.6), (8., 85.4, 95.4, 5.2), (10.8, 85.4, 95., 5.2), (13.6, 85.4, 94., 5.2), (16.4, 85.2, 92.5, 6.6)):
    vbox(GP, x0, y, GZ - b, x1, y + 2.8, GZ + b, (1.35, 1.35, 1.32), skip='b'); cbox('beyaz', x0 - .3, y + 2.72, GZ - b - .3, x1 + .3, y + 2.86, GZ + b + .3, skip='')
    for x in np.arange(x0 + .8, x1 - 1., 1.7): [cbox('siyah', x, y + 1.1, z - .04, x + .8, y + 2., z + .04, skip='') for z in (GZ - b, GZ + b)]
    [cbox('siyah', x0 - .05, y + (1. if y < 16 else 1.2), z, x0 + .04, y + (1.9 if y < 16 else 2.3), z + (.8 if y < 16 else 1.6), skip='') for z in np.arange(GZ - b + .6, GZ + b - 1., 1.8)]
vbox(GP, 95.2, 8, GZ - 1.6, 98.4, 15.5, GZ + 1.6, (.20, .29, .42)); vbox('esya', 95.15, 13, GZ - 1.65, 98.45, 14.1, GZ + 1.65, uv=[SWU['kirmizi']] * 4, skip='bt'); tube('esya', [(88, 19.2, GZ), (88, 24.5, GZ)], .14, uv=SWU['beyaz'], n=6); cbox('beyaz', 86.8, 22, GZ - 1.6, 87.2, 22.3, GZ + 1.6, skip=''); tube('esya', [(29, 6.4, GZ), (29, 13, GZ)], .16, uv=SWU['beyaz'], n=6)
for a, b in (((25.5, 6.2, -1.4), (18, .5, 6.9)), ((27, 6., .1), (9, .5, 6.9)), ((99, 5.2, 2.6), (108, .5, 6.9)), ((97, 5.2, 3.6), (117, .5, 6.9))): tube('esya', [f3(a) + (f3(b) - f3(a)) * t - (0, 2.2 * t * (1 - t), 0) for t in np.linspace(0, 1, 9)], .035, uv=SWU['krem'], n=4)
# ---------------- vinçler, rıhtım ----------------
vinc(39, 'kirmizi'); vinc(79, 'mavi')
forklift(56.5, 13.4); palet(58.4, 12.8, 59.6, 14., .02); yigin('koli', 58.45, .17, 12.85, 59.55, 1.25, 13.95, .2); solid(58.4, 0, 12.8, 59.6, 1.3, 14.)
kont(24.5, 12.6, (.70, .34, .14), ad='NEXUS LINE'); crates(48.2, 11.2, 1, 2, 1); barrier(50.8, 15.2, 2); kont(64.4, 9.6, (.17, .33, .52), ad='DENİZHAN'); crates(66.2, 14.6, 1, 1, 1); kont(90.2, 11.4, (.22, .42, .32), ad='POYRAZ LOJİSTİK'); barrier(99.4, 14.6, 3); ammo(18.6, 12.2, 3); barrel((20.6, 15.6), (21.3, 15.9), (20.9, 16.3)); barrier(12.2, 13.4, 2); crates(108.4, 10.6, 1, 2, 1); crates(110.4, 10.7, 1, 1, 1); palet(70.2, 15.8, 71.4, 17., .02); cimentolar(70.22, .145, 15.82, 71.38, 16.98, 6); solid(70.2, 0, 15.8, 71.4, 1.12, 17.)
tir(105.6, 17.2, (.62, .20, .15), ters=True)
# ---------------- konteyner sahası ----------------
istif(25, 22.4, [[2, 3], [3, 3], [2, 1]]); istif(43.4, 22.4, [[1, 2], [2, 2]]); istif(61.6, 22.4, [[3, 2], [3, 3], [1, 2]])
acik(43.6, 28.4, (.72, .50, .16)); istif(78.6, 21.6, [[2], [1]], True)
istif(25, 35.2, [[2], [3], [3], [1]]); istif(37.4, 35.2, [[2, 3], [1, 2]]); istif(56, 34.8, [[3, 3], [2, 3], [2, 1]]); istif(74.6, 35.4, [[2], [3], [2]])
acik(33.4, 41.8, (.17, .33, .52), True); istif(43.4, 41.4, [[1]]); kont(70.4, 39.6, (.46, .47, .48), True, ad='KARADENİZ')
istif(44.2, 50.6, [[2], [2], [1]]); istif(56, 52., [[1, 2], [3, 2]]); istif(75.4, 50.8, [[1], [2]]); kont(63.4, 57.8, (.70, .34, .14), ad='NEXUS LINE') if False else None
block(25, 50.4, 37, 59.4, 'gri', 3, g=dict(n='KPDP', s='PKPD', e='DZD', w='PKD')); lab('GÜMRÜK', 31, 5.75, 50.4, 'n', 3.4, (.85, .84, .8), .1)
tir(65.6, 48.6, (.72, .50, .16)); barrier(41.4, 47.6, 2, True); crates(51.2, 46.2, 1, 2, 1); crates(38.4, 31.8, 1, 1, 1); barrier(54.6, 31.6, 3); ammo(72.6, 31.4, 3); crates(51.4, 37.2, 1, 2, 1, alongZ=True); crates(69., 55.2, 1, 2, 1, alongZ=True); barrel((49.6, 56.6), (50.2, 57.2), (55.2, 42.9), (54.9, 43.6)); tyres(37.8, 27.6, 5); tyres(38.4, 28.2, 3); barrier(26.2, 47.4, 2); palet(62.6, 44.2, 63.8, 45.4, .02); yigin('kap', 62.65, .17, 44.25, 63.75, 1.2, 45.35, .2); solid(62.6, 0, 44.2, 63.8, 1.25, 45.4)
for x, z in ((40.8, 32.6), (59.4, 33), (22.6, 47.4), (71.8, 47.4), (52.4, 60.4)): direk(x, z)
# ---------------- A bölgesi: yükleme alanı x 88-111, z 20-36 ----------------
wall(88, 20.5, 88, 25.2, tex=PC, col=(225, 222, 214)); wall(88, 30.2, 88, 36, tex=PC, col=(225, 222, 214)); wall(88, 36, 94.4, 36, tex=PC, col=(225, 222, 214)); wall(99.8, 36, 111, 36, tex=PC, col=(225, 222, 214)); wall(111, 20.5, 111, 24.4, tex=PC, col=(225, 222, 214)); wall(111, 29.4, 111, 36, tex=PC, col=(225, 222, 214))
istif(107.9, 21, [[2]], True); istif(89, 21.2, [[1]]); acik(98.4, 31.2, (.62, .20, .15)); crates(93, 31.2, 1, 2, 1); crates(102.4, 23.2, 2, 1, 1); crates(102.6, 23.3, 1, 1, 1, y=.74); barrier(90.6, 29.2, 2); ammo(105.6, 30., 3, True); barrel((94.9, 25.2), (95.4, 25.9), (108.8, 33.6), (109.5, 34.1)); tyres(89.2, 33.4, 5); tyres(89.9, 33.9, 3)
for k in range(3): x = 104.4 + (k % 2) + (.5 if k == 2 else 0); y = .53 + (.88 if k == 2 else 0); tube(PC, [(x, y, 32.4), (x, y, 35.2)], .5, n=14); tube('esya', [(x, y, 32.36), (x, y, 35.24)], .4, uv=SWU['siyah'], n=14); [add('esya', 0, [(x, y, z)] + [(x + .4 * math.cos(t), y + .4 * math.sin(t), z) for t in np.linspace(0, 6.2832, 13)], (0, 0, s), [SWU['siyah']] * 14, 1, [(0, i, i + 1) for i in range(1, 13)]) for z, s in ((32.39, -1), (35.21, 1))]
solid(103.9, 0, 32.4, 105.9, 1.03, 35.2); solid(104.4, 1., 32.4, 105.4, 1.9, 35.2)
mark('A', 96.2, 25.4, 101.2, 30.4, .045); mark('tara', 95, 24.2, 102, 24.7, .042); direk(112.6, 38.2)
# ---------------- doğu ara saha ----------------
tir(97.4, 43.4, (.22, .42, .32), ters=True); crates(106.2, 40.8, 1, 2, 1); barrier(88.2, 48.6, 3, True); istif(104.6, 46.4, [[1]]); covered(111.6, 50.4, 90); barrier(96.6, 49.6, 2); car(3, 86.4, 41.2, True); ammo(101.2, 39., 2); trash(111.8, 42.6, .0); trash(111.8, 43.3, .0)
# ---------------- B bölgesi: depo x 90-116, z 54-80 ----------------
WH = 7.4; IR = (150, 166, 178)
def ww(x0, z0, x1, z1, gaps):
    al = z1 - z0 > x1 - x0; a = z0 if al else x0; e = z1 if al else x1
    for g0, g1 in list(gaps) + [(e, e)]:
        bx = lambda p, q, y0, y1, t=FW, c=IR: B(t, *((x0, y0, p, x1, y1, q) if al else (p, y0, z0, q, y1, z1)), c)
        if g0 > a: bx(a, g0, 1.1, WH); bx(a, g0, 0, 1.1, PC, (255, 250, 240))
        if g1 > g0:
            bx(g0, g1, 3.8, WH)
            for q in (g0, g1): (cbox('sari', x0 - .06, 0, q - .08, x1 + .06, 3.8, q + .08) if al else cbox('sari', q - .08, 0, z0 - .06, q + .08, 3.8, z1 + .06))
        a = g1
ww(90, 54, 90.3, 80, [(61.6, 66.8)]); ww(115.7, 54, 116, 80, [(63.4, 68.2)]); ww(90, 54, 116, 54.3, [(97.6, 102.6)]); ww(90, 79.7, 116, 80, [(104.4, 108.4)])
for x0, x1 in ((90, 96), (98.4, 107.6), (110, 116)): B(SA, x0 - .25 * (x0 == 90), WH, 53.7, x1 + .25 * (x1 == 116), WH + .2, 80.3, (150, 152, 152))
for z0, z1 in ((53.7, 57.5), (65.4, 68.6), (76.5, 80.3)):
    for x0, x1 in ((96, 98.4), (107.6, 110)): B(SA, x0, WH, z0, x1, WH + .2, z1, (150, 152, 152))
for z in np.arange(56.5, 80, 4.7):
    cbox('mavi', 90.3, WH - .3, z - .08, 115.7, WH - .14, z + .08, skip=''); [tube('esya', [(x, WH - .2, z), (x + 1.3, WH, z)], .03, uv=SWU['gri'], n=4) for x in np.arange(91, 115, 2.6)]
def rack(x, z0, z1):
    n = round((z1 - z0) / 2.5)
    for i in range(n + 1):
        z = z0 + i * (z1 - z0) / n
        for a in (x, x + 1.): cbox('mavi', a, .06, z - .05, a + .09, 3.7, z + .05)
    for y in (.2, 1.45, 2.7):
        for a in (x, x + 1.03): cbox('sari' if y > 1 else 'mavi', a, y - .1, z0, a + .06, y, z1, skip='')
        vbox(TH, x + .06, y - .02, z0, x + 1.03, y + .02, z1, (.95, .9, .85), skip='')
        for i in range(n):
            z = z0 + (i + .5) * (z1 - z0) / n; q = r3.random(); yigin('koli' if q < .45 else 'kap' if q < .75 else 'kasa1', x + .1, y + .02, z - 1.05, x + .98, y + (.9 if q < .6 else .6), z + .02, .2); yigin(('kasa2', 'koli', 'kasa1')[int(q * 97) % 3], x + .1, y + .02, z + .12, x + .98, y + (.9 if q < .4 else .6), z + 1.05, .2)
    solid(x, 0, z0 - .05, x + 1.09, 3.7, z1 + .05)
rack(93.6, 56.4, 61.4); rack(112.2, 71.6, 79.1); rack(105.6, 55.8, 60.8); rack(93.8, 70.6, 75.6)
kont(98.6, 74.6, (.17, .33, .52), ad='DENİZHAN'); crates(98.8, 68.4, 1, 2, 1); crates(107.8, 67.6, 1, 1, 2); crates(107.9, 67.7, 1, 1, 1, y=.74); ammo(100.8, 61.2, 3); ammo(102.2, 61.1, 2); crates(112.8, 57.4, 1, 2, 1); barrel((110.9, 62.2), (111.4, 62.9), (92.2, 78.4)); forklift(107.6, 73.6, 180); tyres(114.6, 60.4, 5)
mark('B', 101.6, 63.4, 106.6, 68.4, .075); mark('tara', 100.6, 62.4, 107.6, 62.9, .072); mark('tara', 101.4, 69., 107.4, 69.5, .072)
for z in (59, 73):
    for x in (96.4, 103, 109.6): B(7, x - .7, WH - .5, z - .15, x + .7, WH - .4, z + .15, (255, 246, 226), 0); wire((x, WH, z), (x, WH - .4, z), 0)
LIGHTS = [(x, 6.6, z) for x in (93.5, 100, 106, 112.5) for z in (60, 74)]; INDOOR = [90., 54., 116., 80., 7.5]; lab('DEPO 3', 94., 4.7, 54, 'n', 4.4, (.95, .95, .92), .05); lab('DEPO 3', 90, 4.7, 72, 'w', 5., (.95, .95, .92), .05)
# ---------------- güney: ambarlar, akaryakıt, demiryolu ----------------
hangar(26, 64, 44, 78.6, 6.2, (150, 104, 84), 'x', (('n', 30.5), ('n', 39.5), ('s', 35), ('e', 71.3)), ('s', 'RIHTIM 1', 30.6, 4.2)); hangar(50, 64.6, 65, 78.6, 6.8, (112, 134, 150), 'y', (('n', 57.5), ('s', 57.5), ('w', 71.6)), ('n', 'RIHTIM 2', 53., 3.4))
crates(46.2, 67.2, 1, 2, 1, alongZ=True); barrel((45.2, 74.4), (45.9, 75.), (45.1, 75.5)); tyres(48.8, 69.6, 5); trash(49.2, 76.6, .0); covered(48.4, 62.4, 90)
tank(74, 67.4, 3.9, 7.2, 'AKARYAKIT'); tank(83.4, 66.6, 3.1, 6., None); tank(74, 76.2, 3.1, 6., None)
for a in ((69.4, 62.6, 79, 62.6), (69.4, 80, 79.6, 80)): wall(*a, h=.9, tex=PC, col=(235, 230, 220))
for p in ([(77.9, .6, 67.4), (79.2, .6, 67.4), (79.2, .6, 66.6), (80.3, .6, 66.6)], [(74, .6, 71.3), (74, .6, 73.1)], [(79.2, .6, 67.4), (79.2, .6, 76.2), (77.1, .6, 76.2)]): tube('esya', p, .13, uv=SWU['sari'], n=7)
solid(77.9, 0, 66.4, 80.3, .75, 67.6); solid(79., 0, 67.4, 79.4, .75, 76.4); barrier(82, 74.2, 2); crates(84.6, 76.6, 1, 2, 1); crates(70.6, 71.4, 1, 1, 1) if False else None
for z in (83.4, 87.):
    for s in (-.72, .72): cbox('gri', 6, .12, z + s - .035, 122, .25, z + s + .035)
    for x in np.arange(6.4, 122, .8): vbox(TH, x, .0, z - 1.25, x + .24, .13, z + 1.25, (.52, .48, .44), skip='bew')
vagon(30, 87, 'kapali', (.62, .34, .26)); vagon(43.4, 87, 'kapali', (.40, .46, .42)); vagon(62, 83.4, 'acik'); vagon(20, 83.4, 'kont'); vagon(88, 87, 'kont'); vagon(101.6, 83.4, 'kapali', (.62, .34, .26)); vagon(74.6, 87, 'acik')
crates(50.8, 84.2, 1, 2, 1); barrier(36.4, 81.6, 2) if False else None; barrier(82, 82.6, 1, True)
# ---------------- batı kapısı ve doğu yolu ----------------
vbox(GP, 14.2, .0, 37.2, 16.6, 2.7, 40.4, (1.2, 1.2, 1.16)); cbox('mavi', 14., 2.7, 37., 16.8, 2.95, 40.6, skip=''); cbox('siyah', 14.17, 1.1, 37.5, 14.22, 2.2, 40.1, skip=''); cbox('siyah', 16.58, 1.1, 37.5, 16.63, 2.2, 40.1, skip=''); cbox('siyah', 14.6, 1.1, 40.38, 16.2, 2.2, 40.43, skip=''); solid(14.2, 0, 37.2, 16.6, 2.95, 40.4)
for x0, x1 in ((8.4, 13.9), (16.9, 21.2)): cbox('kirmizi', x0, 1.02, 41.1, x1, 1.12, 41.2, skip=''); [cbox('beyaz', x, 1.01, 41.09, x + .6, 1.13, 41.21, skip='') for x in np.arange(x0 + .5, x1 - .5, 1.2)]; cbox('koyu', x1 - .3 if x0 < 10 else x0, 0, 41., x1 if x0 < 10 else x0 + .3, 1.2, 41.3, skip='')
tir(18.4, 27.6, (.46, .47, .48), True); car(3, 10.6, 24.4, True, True); barrier(9.6, 35.6, 2); covered(18.6, 53.4, 0); car(0, 10.2, 63.6, True); barrier(13.8, 60.6, 3); crates(17.4, 66.6, 1, 2, 1); planter(8.9, 47.2, True) if False else None; car(1, 18.8, 73.6, True, True); crates(9.4, 74.4, 1, 2, 1); barrier(16.6, 47.2, 1, True)
barrier(113.6, 40.6, 1, True); car(2, 119, 26.4, True); crates(114.2, 31.6, 1, 2, 1); barrier(116.8, 34.4, 2); covered(119., 58.2, 0); crates(117.4, 71.4, 1, 1, 1); barrier(117.2, 76.2, 2)
for z in (24, 34, 58, 70): lamp(7.2, z, 90)
for z in (22, 38, 52, 66): lamp(120.8, z, -90)
# ---------------- çevre: batı ve doğu binaları, güney ambarları, arkada silolar ----------------
Wb = ((6, 24, 'fabrika', 3, 'GDPKDP'), (24, 42, 'tugla', 2, 'DPKPDP'), (42, 60, 'gri', 3, 'PKDPPD'), (60, 78, 'fabrika', 2, 'DGKPGD')); Eb = ((6, 24, 'tugla', 3, 'DKPDPD'), (24, 45, 'fabrika', 2, 'DGPKDP'), (45, 63, 'gri', 2, 'PDKPDP'), (63, 81, 'fabrika', 3, 'PGDKGD'))
for x0, L_, k in ((0, Wb, 'e'), (122, Eb, 'w')):
    for z0, z1, s, f, g in L_: block(x0, z0, x0 + 6, z1, s, f, k, {k: g}); pipe(6 if k == 'e' else 122, z1, f * 3, k)
    for p, q in zip(L_, L_[1:]):
        if p[3] > q[3]: yanduvar(x0, p[0], x0 + 6, p[1], p[2], q[3] * 3, p[3] * 3, 's')
        if q[3] > p[3]: yanduvar(x0, q[0], x0 + 6, q[1], q[2], p[3] * 3, q[3] * 3, 'n')
for z0, z1, x0, x1 in ((78, 90, 0, 6), (81, 90, 122, 128)): B(FW, x0, 0, z0, x1, 5.4, z1, (134, 140, 136))
for x0, x1, h, c, n in ((0, 26, 5.6, (150, 156, 150), None), (26, 48, 6.6, (150, 104, 84), 'RIHTIM 1'), (48, 74, 5.8, (112, 134, 150), 'DEMİR LİMAN'), (74, 98, 6.8, (160, 150, 122), None), (98, 128, 5.6, (134, 140, 136), 'RIHTIM 2')): hangar(x0, 90, x1, 99, h, c, 'x', [('n', x) for x in np.arange(x0 + 5, x1 - 3, 7.)], ('n', n, (x0 + x1) / 2, 7. if n == 'DEMİR LİMAN' else 4.4) if n else None)
for x in (30, 40.4, 50.8): lathe(GP, x, 112, [(0, 5), (21, 5), (24, .6), (24.4, 0)], (1.15, 1.13, 1.08), n=20)
lathe(BR, 92, 110, [(0, 1.8), (30, 1.1), (30.4, 1.3), (31, 1.3)], n=16); lathe('esya', -14, 40, [(0, 5), (13, 5), (15, 0)], n=20, uv=SWU['acik'])
for a in (('A>', 6.0, 1.6, 30, 'e'), ('B>', 6.0, 1.6, 66, 'e'), ('A>', 88, .8, 33, 'w'), ('B>', 90, 4.6, 58.4, 'w'), ('A', 97.1, 0, 0, 'n'), ('B', 100.1, 4.2, 54, 'n'), ('A', 91.2, .7, 36.12, 's'), ('B', 111, 4.4, 80, 's')):
    if a[2]: sign(*a)
for a, b in (((6, 7, 30), (14.8, 2.9, 38)), ((6, 7.6, 52), (25, 8.2, 54)), ((37, 8, 56), (50.5, 6.6, 66)), ((65, 6.6, 70), (74, 7, 68)), ((116, 7, 60), (122, 5.6, 58))): wire(a, b, .6)
# ---------------- doğuş ve bomba noktaları ----------------
ATT = [(9.8, 46.4), (9.8, 44.2), (12.2, 45.2), (12.2, 47.6), (9.8, 48.8)]; DEF = [(118.4, 46.4), (118.4, 44.), (116., 45.), (116., 47.8), (118.4, 48.8)]
SITES = [(94., 23.6, 103.2, 32.), (99.4, 61.6, 108.4, 70.2)]
