# Buggy, askeri cip ve şehir arabalarının tekerleri: hepsi burada çizilir (hazır model yok). Çıktı car_buggy, car_cip, teker (.mdl MDL2 + .jpg).
# Parçalar: 0 sabit, 10 boya (oyunda bölge rengiyle çarpılır), 20 ön cam, 21 yan ve arka cam, 70 bez, 80 direksiyon, 90/91 ibreler, 30/40 arka, 50/60 ön teker (sağ -x / sol +x). Ön +z, sol +x.
# Ardından arac_golge.py çalıştırılır (kuytuların gölgesi).
# Kullanım: python -P build_savasarac.py <assets/models>
import sys, struct, numpy as np
from PIL import Image, ImageDraw, ImageFilter
C = sys.argv[1]; f3 = lambda *q: np.array(q, float); nrm = lambda v: v / (np.linalg.norm(v) + 1e-12); PI = np.pi
# ---------------- doku: 1024; sol üst yan görünüş boya, sağ üst üst/ön boya, altta parçalar ----------------
rg = np.random.default_rng(5)
def gurultu(h, w, k):
    a = np.zeros((h, w)); g = 1.
    for s in k: q = Image.fromarray((rg.random((max(2, h // s), max(2, w // s))) * 255).astype('u1')).resize((w, h), Image.BICUBIC); a += np.asarray(q, float) / 255 * g; g *= .6
    return (a - a.min()) / np.ptp(a)
YAMA = dict(yan=(0, 0, 1024, 512), ust=(1024, 0, 2048, 512), on=(0, 512, 512, 1024), kara=(512, 512, 640, 640), cam=(512, 640, 640, 768), jant=(640, 512, 896, 768), dis=(896, 512, 1408, 640), yanak=(896, 640, 1408, 768), bez=(1408, 512, 1792, 896), far=(512, 768, 640, 896), demir=(640, 768, 768, 896), stop=(768, 768, 832, 832), ic=(832, 768, 896, 832), yesil=(768, 832, 896, 896), koltuk=(896, 768, 1152, 1024), motor=(1152, 768, 1408, 1024), sari=(512, 896, 576, 960), gost=(576, 896, 832, 1024), plaka=(1408, 896, 1664, 1024), krom=(832, 896, 896, 1024), pano=(1792, 512, 2048, 1024))
BOY = [2048, 1024]
def yazi(d, xy, s, boy, renk, yer='la'):   # köşeli şablon yazı: oyunun yazı tipi
    from PIL import ImageFont; import os
    d.text(xy, s, font=ImageFont.truetype(os.path.join(os.path.dirname(os.path.abspath(C.rstrip('/'))), 'yazi', sorted(x for x in os.listdir(os.path.join(os.path.dirname(os.path.abspath(C.rstrip('/'))), 'yazi')) if x.endswith('.ttf'))[0]), boy), fill=renk, anchor=yer)
def doku(cip):
    T = np.zeros((BOY[1], BOY[0], 3))
    def koy(ad, a): x0, y0, x1, y1 = YAMA[ad]; T[y0:y1, x0:x1] = a
    def leke(h, w, boylar, esik, yum=.06): q = gurultu(h, w, boylar); e = np.quantile(q, esik); return np.clip((q - e) / yum, 0, 1)
    def boya(h, w, camur, yer=.0):   # açık gri taban (renk oyunda gelir): solma, yağmur izi, toz, çamur, kenarları paslı kopmalar
        a = np.full((h, w, 3), 202.) * (.93 + .10 * gurultu(h, w, (220, 60)))[..., None] * (.975 + .05 * rg.random((h, w)))[..., None]
        if cip:   # iki tonlu kamuflaj
            k = leke(h, w, (210, 70), .54, .025); a *= (1 - .36 * k)[..., None]; k2 = leke(h, w, (170, 60), .80, .025); a *= (1 - .30 * k2)[..., None]
        y = np.linspace(0, 1, h)[:, None]
        if camur:
            iz = np.asarray(Image.fromarray((rg.random((3, w // 5)) * 255).astype('u1')).resize((w, h), Image.BICUBIC), float) / 255
            a *= (1 - .13 * np.clip(iz - .45, 0, 1) * np.clip(1.3 - y, 0, 1) * 2)[..., None]
            c = np.clip((y - .60) * 2.6 + (gurultu(h, w, (120, 36, 10, 4)) - .52) * 1.7, 0, 1); sic = leke(h, w, (26, 9, 4), .93 , .05) * np.clip((y - .35) * 2.2, 0, 1); c = np.maximum(c * .82, sic * .8)[..., None]
        else: c = (np.clip(gurultu(h, w, (150, 40, 9)) - .52, 0, 1) * 1.1)[..., None]
        a = a * (1 - c) + f3(150, 128, 98) * (.78 + .4 * gurultu(h, w, (18, 5)))[..., None] * c
        ks = leke(h, w, (90, 22, 7, 3), .9965, .02); dis = np.asarray(Image.fromarray((ks * 255).astype('u1')).filter(ImageFilter.MaxFilter(5)), float) / 255
        a = a * (1 - .45 * dis[..., None]) + f3(104, 62, 38) * .45 * dis[..., None]; a = a * (1 - ks[..., None]) + f3(74, 60, 54) * ks[..., None]
        im = Image.new('L', (w, h)); d = ImageDraw.Draw(im)
        for _ in range(26): x, yy = rg.random() * w, rg.random() * h; L = rg.uniform(12, 90); q = rg.normal(0, .25); d.line((x, yy, x + L * np.cos(q), yy + L * np.sin(q)), fill=int(rg.uniform(60, 190)), width=1)
        z = np.asarray(im, float)[..., None] / 255 * .4; return a * (1 - z) + 232 * z
    def ciz(ad, a, f):
        x0, y0, x1, y1 = YAMA[ad]; im = Image.fromarray(np.clip(a, 0, 255).astype('u1')).resize(((x1 - x0) * 3, (y1 - y0) * 3), Image.BICUBIC); f(ImageDraw.Draw(im), (x1 - x0) * 3, (y1 - y0) * 3); koy(ad, np.asarray(im.resize((x1 - x0, y1 - y0), Image.LANCZOS), float))
    L_ = 4.1 if cip else 3.5; Hh = 2.1
    def yan(d, w, h):
        X = lambda z: (z / L_ + .5) * w; Y = lambda y: (1 - y / Hh) * h; K = (70, 70, 66)
        def cz(*p, g=4): d.line([(X(z), Y(y)) for z, y in p], fill=(46, 44, 41), width=g * 2); d.line([(X(z) + 6, Y(y) + 6) for z, y in p], fill=(226, 224, 216), width=3)
        if cip:
            cz((.62, 1.16), (.62, .52), (-.16, .52), (-.16, 1.16)); cz((-.26, 1.16), (-.26, .52), (-.66, .52), (-.80, .80), (-.92, 1.0), (-.92, 1.16)); cz((-1.95, 1.05), (-1.0, 1.05), g=3)
            pass
            for z in (.60, .60, -.28): 
                for y in (.62, 1.05): pass
            yazi(d, (X(-1.74), Y(1.02)), 'NX-07', 84, (232, 232, 224))
        else:
            cz((.72, .82), (.72, .36), (-.45, .36)); cz((1.5, .55), (.75, .62), g=3)
        for z in np.arange(-L_ / 2 + .1, L_ / 2, .16): d.ellipse([X(z) - 7, Y(.56) - 7, X(z) + 7, Y(.56) + 7], fill=(96, 94, 88)); d.ellipse([X(z) - 5, Y(.56) - 6, X(z) + 4, Y(.56) + 3], fill=(196, 194, 186))
    ciz('yan', boya(512, 1024, True), yan)
    def ust(d, w, h):
        X = lambda z: (z / L_ + .5) * w; Z = lambda x: (x / 2. + .5) * h; K = (76, 76, 72)
        if cip:
            for x in (-.42, .42): d.line([(X(.74), Z(x)), (X(1.86), Z(x * .9))], fill=(46, 44, 41), width=8)
            for i in range(6): d.rounded_rectangle([X(.90 + i * .075), Z(-.22), X(.93 + i * .075), Z(.22)], 8, fill=(38, 37, 35))
        for z in np.arange(-L_ / 2 + .1, L_ / 2, .2):
            for x in (-.88, .88): d.ellipse([X(z) - 7, Z(x) - 7, X(z) + 7, Z(x) + 7], fill=(96, 94, 88)); d.ellipse([X(z) - 5, Z(x) - 6, X(z) + 4, Z(x) + 3], fill=(196, 194, 186))
    ciz('ust', boya(512, 1024, False), ust); ciz('on', boya(512, 512, True), lambda d, w, h: None); malzeme(koy, 'cip' if cip else 'buggy')
    return Image.fromarray(np.clip(T, 0, 255).astype('u1'))
def pano(koy):
    d = 4; im = Image.new('RGB', (512 * d, 256 * d), (24, 24, 25)); dr = ImageDraw.Draw(im); dr.rounded_rectangle((6 * d, 6 * d, 506 * d, 250 * d), 20 * d, outline=(66, 66, 66), width=3 * d)   # gösterge: hız (0-120) ve devir (0-6); ibreler ayrı parçadır
    for cx, son, ad_, ara in ((128, 120, 'km/sa', 20), (384, 6, 'x1000', 1)):
        cx, cy, R_ = cx * d, 128 * d, 112 * d; dr.ellipse((cx - R_, cy - R_, cx + R_, cy + R_), fill=(9, 10, 11), outline=(150, 150, 146), width=5 * d)
        for k in range(son // ara * 5 + 1):
            v = k / (son // ara * 5); q = np.radians(225 - 270 * v); c_, s_ = np.cos(q), -np.sin(q); ana = k % 5 == 0; kir = ad_ == 'x1000' and v > .82
            dr.line((cx + R_ * (.78 if ana else .85) * c_, cy + R_ * (.78 if ana else .85) * s_, cx + R_ * .93 * c_, cy + R_ * .93 * s_), fill=(226, 60, 34) if kir else (236, 236, 226), width=(5 if ana else 2) * d)
            if ana: yazi(dr, (cx + R_ * .58 * c_, cy + R_ * .58 * s_), str(k // 5 * ara), (24 if son == 120 else 32) * d, (236, 236, 226), 'mm')
        yazi(dr, (cx, cy + 78 * d), ad_, 19 * d, (190, 190, 180), 'mm')
    koy('pano', np.rot90(np.asarray(im.resize((512, 256), Image.LANCZOS), float)))
def malzeme(koy, tur):   # boyasız parçalar
    n = gurultu(128, 128, (32, 8, 2)); koy('kara', f3(36, 36, 37) * (.75 + .6 * n)[..., None])
    n = gurultu(128, 128, (64, 12, 3)); koy('demir', f3(118, 115, 110) * (.62 + .6 * n)[..., None] * (1 - .5 * np.clip(gurultu(128, 128, (40, 10)) - .6, 0, 1) * 2)[..., None])
    koy('yesil', (f3(74, 80, 52) * (.7 + .5 * n)[..., None])[:64]); koy('ic', (f3(64, 66, 54) * (.7 + .5 * n)[..., None])[:64, :64]); koy('cam', np.tile(f3(16, 23, 31), (128, 128, 1)) * (.85 + .3 * np.linspace(1, 0, 128))[:, None, None])
    k = np.linspace(-1, 1, 64)[None, :, None]; koy('krom', np.tile(f3(196, 198, 202) * (.55 + .55 * np.exp(-((k + .25) / .22) ** 2) + .25 * np.exp(-((k - .55) / .12) ** 2)), (128, 1, 1)))
    # diş deseni (u çevre, v genişlik): şerit oluklar ve çapraz kesikler; yanak: kabartma yazı
    v, u = np.mgrid[0:128, 0:512]; w = np.abs(v - 64)
    if tur == 'teker': a = np.where((np.abs(w - 14) < 3) | (np.abs(w - 38) < 3), 12., 62.); a[((u + v * .7) % 32 < 3) & (w > 17) & (w < 35)] = 16; a[((u - v * .4) % 24 < 3.5) & (w > 41)] = 18
    else: a = np.where((u + w * .5) % 64 < 38, 52., 24.); a[w < 6] = 26
    m = gurultu(128, 512, (60, 14, 4)); toz = np.clip(m - (.62 if tur == 'teker' else .42), 0, 1)[..., None]; koy('dis', a[..., None] * f3(1, .99, .97) * (.78 + .4 * m)[..., None] * (1 - toz) + f3(122, 106, 82) * toz)
    im = Image.new('L', (1024, 256), 40); d = ImageDraw.Draw(im)
    for y in (18, 60, 236): d.line((0, y, 1024, y), fill=70, width=4); d.line((0, y + 5, 1024, y + 5), fill=18, width=4)
    for i in range(0, 1024, 16): d.line((i, 20, i + 6, 56), fill=62, width=4)
    yazi(d, (60, 96), 'NEXUS', 110, 78); yazi(d, (560, 116), 'A/T 31x10' if tur != 'teker' else 'ROAD 225/55', 70, 64)
    a = np.asarray(im.resize((512, 128), Image.LANCZOS), float); m = gurultu(128, 512, (70, 16, 4)); toz = np.clip(m - .5, 0, 1)[..., None] * (.35 if tur == 'teker' else .9); koy('yanak', a[..., None] * f3(1, .99, .97) * (.8 + .35 * m)[..., None] * (1 - toz) + f3(116, 100, 78) * toz)
    yy, xx = np.mgrid[-1:1:256j, -1:1:256j]; r = np.hypot(xx, yy); t = np.arctan2(yy, xx); a = np.full((256, 256), 168.) - 26 * np.clip((r - .5) * 2, 0, 1); a[r > .95] = 90
    N_ = 8 if tur == 'cip' else 10 if tur == 'teker' else 6; q = (t / (2 * PI) * N_) % 1 - .5; da = np.hypot((r - .70) / .115, q * 2 * PI * .70 / N_ / .115 / 1.15); a = np.where(da < 1, 14, np.where(da < 1.22, 90, a)); a[(r < .34) & (r > .31)] = 70; a[r < .17] = 120; a[(r < .17) & (r > .145)] = 50
    for i in range(5): a[np.hypot(xx - .235 * np.cos(i * 2 * PI / 5), yy - .235 * np.sin(i * 2 * PI / 5)) < .04] = 62
    pas = np.clip(gurultu(256, 256, (50, 14, 5)) - .52, 0, 1)[..., None] * (1.5 if tur != 'teker' else .5); jr = dict(cip=f3(.50, .53, .38), buggy=f3(.82, .80, .76), teker=f3(.92, .93, .96))[tur]; koy('jant', a[..., None] * jr * (.82 + .3 * gurultu(256, 256, (40, 9)))[..., None] * (1 - pas) + f3(112, 82, 56) * pas)
    y, x = np.mgrid[0:384, 0:384]; kiv = gurultu(384, 384, (190, 70, 22)); a = 118 + 12 * np.sin(x * 1.9) * np.sin(y * 1.9) + 5 * rg.normal(size=(384, 384)); koy('bez', a[..., None] * f3(.86, .82, .60) * (.60 + .60 * kiv)[..., None])
    y, x = np.mgrid[0:256, 0:256]; dk = (x % 64 < 3) | (y % 85 < 3); a = np.where(dk, 22., 62.) + 10 * np.cos((x % 64 - 32) / 11) * ~dk; koy('koltuk', a[..., None] * (f3(1, .97, .84) if tur == 'cip' else f3(1, .97, .94)) * (.7 + .5 * gurultu(256, 256, (90, 22, 5)))[..., None])
    yy, xx = np.mgrid[-1:1:128j, -1:1:128j]; r = np.hypot(xx, yy); a = np.where(r < .94, 205., 60.); a = np.where((np.abs((xx * 7) % 1 - .5) < .10) & (r < .94), 150., a); a = a + 60 * np.exp(-((xx + .25) ** 2 + (yy + .3) ** 2) / .06); a[r < .16] = 250; koy('far', a[..., None] * f3(1, .99, .94))
    s = np.mgrid[0:64, 0:64][1]; koy('stop', f3(158, 20, 14) * (.7 + .5 * (np.abs(s % 10 - 5) / 5))[..., None]); koy('sari', f3(220, 122, 18) * (.7 + .5 * (np.abs(s % 10 - 5) / 5))[..., None])
    a = np.where(y % 16 < 6, 30., 112.); koy('motor', a[..., None] * f3(1, .97, .93) * (.55 + .7 * gurultu(256, 256, (60, 16, 5)))[..., None])
    if 'pano' in YAMA: pano(koy)
    im = Image.new('RGB', (512, 256), (30, 30, 30)); d = ImageDraw.Draw(im)
    for cx, rr in ((110, 86), (300, 86), (440, 48), (440, 0)):
        if rr == 0: continue
        d.ellipse((cx - rr, 128 - rr, cx + rr, 128 + rr), fill=(12, 12, 13), outline=(150, 150, 148), width=6); [d.line((cx + rr * .74 * np.cos(q), 128 + rr * .74 * np.sin(q), cx + rr * .90 * np.cos(q), 128 + rr * .90 * np.sin(q)), fill=(226, 226, 220), width=5) for q in np.linspace(2.4, 7.0, 10)]; d.line((cx, 128, cx + rr * .66 * np.cos(3.6), 128 + rr * .66 * np.sin(3.6)), fill=(232, 80, 30), width=6)
    koy('gost', np.asarray(im.resize((256, 128), Image.LANCZOS), float)); im = Image.new('RGB', (512, 256), (206, 204, 196)); d = ImageDraw.Draw(im); d.rectangle((6, 6, 505, 249), outline=(30, 30, 30), width=8); yazi(d, (36, 62), '34 NXS 07', 110, (24, 24, 24)); koy('plaka', np.asarray(im.resize((256, 128), Image.LANCZOS), float) * (.75 + .3 * gurultu(128, 256, (60, 12)))[..., None])
def uv(ad, u, v): ad = 'on' if ad == 'boya' else ad; x0, y0, x1, y1 = YAMA[ad]; u, v = np.clip(u, .012, .988), np.clip(v, .012, .988); return np.stack([(x0 + u * (x1 - x0)) / BOY[0], (y0 + v * (y1 - y0)) / BOY[1]], -1)
# ---------------- geometri ----------------
class M:
    def __init__(s, L): s.P = {}; s.D = {}; s.L = L; s.duz = 3   # duz: parçanın çizildiği en uzak kademe (1 yalnız yakın, 2 orta, 3 hep)
    def uc(s, m, p, n, t): s.D.setdefault(m, []).append(s.duz); s.P.setdefault(m, []).append(np.hstack([np.asarray(p, float), np.asarray(n, float), np.asarray(t, float)]))
    def kap(s, ad, p, n):   # boyanın izdüşümü; öteki yamalar 0.5 m'lik tekrar
        p = np.asarray(p, float); a = np.abs(np.mean(n, 0)); L = s.L
        if ad == 'boya':
            if a[0] >= max(a[1], a[2]) * .9: return uv('yan', p[:, 2] / L + .5, 1 - p[:, 1] / 2.1)
            if a[1] >= a[2]: return uv('ust', p[:, 2] / L + .5, p[:, 0] / 2 + .5)
            return uv('on', p[:, 0] / 2 + .5, 1 - p[:, 1] / 2.1)
        q = p[:, [2, 1]] if a[0] >= max(a[1], a[2]) else p[:, [0, 2]] if a[1] >= a[2] else p[:, [0, 1]]
        k = dict(bez=.9, koltuk=1.3).get(ad, 1.); o = np.floor(q.min(0) * k); r = q * k - q.min(0) * k; r = r / max(1., r.max()); return uv(ad, r[:, 0] * .96 + .02, 1 - r[:, 1] * .96 - .02)
    def cok(s, m, ad, p, n):   # çokgen (dışbükey), yönü normale göre
        p = np.asarray(p, float); n = np.asarray(n, float); n = np.tile(n, (len(p), 1)) if n.ndim == 1 else n; t = s.kap(ad, p, n)
        for i in range(1, len(p) - 1):
            j = [0, i, i + 1]; c = np.cross(p[i] - p[0], p[i + 1] - p[0])
            if np.linalg.norm(c) < 1e-9: continue
            if c @ n[j].mean(0) < 0: j = j[::-1]
            s.uc(m, p[j], n[j], t[j])
    def kutu(s, m, ad, a, b, r=.02, f=None, yok=''):   # yuvarlatılmış kutu
        if f is not None:   # aynalayan bükme yüzleri ters çevirir
            c_ = (np.asarray(a, float) + np.asarray(b, float)) / 2; J = np.array([(f(c_ + 1e-3 * d) - f(c_ - 1e-3 * d)) for d in np.eye(3)]); assert np.linalg.det(J) > 0, ('ters kutu', a, b)
        a, b = np.minimum(a, b).astype(float), np.maximum(a, b).astype(float); c, h = (a + b) / 2, (b - a) / 2; r = min(r, h.min() * .9); D = np.eye(3); g = f or (lambda p: p)
        def yaz(P, Nn):
            P = np.array([g(c + p) for p in P]); s.cok(m, ad, P, np.array(Nn))
        for e in range(3):
            for sg in (-1, 1):
                if '-+'[(sg + 1) // 2] + 'xyz'[e] in yok: continue
                i, j = [k for k in range(3) if k != e]; n = D[e] * sg; P = []
                for si, sj in ((-1, -1), (1, -1), (1, 1), (-1, 1)): p = np.zeros(3); p[e] = sg * h[e]; p[i] = si * (h[i] - r); p[j] = sj * (h[j] - r); P.append(p)
                yaz(P, [n] * 4)
        if r < 1e-4: return
        for e in range(3):
            i, j = [k for k in range(3) if k != e]
            for si in (-1, 1):
                for sj in (-1, 1):
                    P, Q = [], []
                    for se, w in ((-1, 0), (1, 0), (1, 1), (-1, 1)):
                        p = np.zeros(3); p[e] = se * (h[e] - r); p[i] = si * (h[i] - (r if w else 0)); p[j] = sj * (h[j] - (0 if w else r)); P.append(p); Q.append(D[j] * sj if w else D[i] * si)
                    yaz(P, Q)
        for x in (-1, 1):
            for y in (-1, 1):
                for z in (-1, 1): q = f3(x, y, z); yaz([q * (h - r) + D[k] * q[k] * r for k in range(3)], [D[k] * q[k] for k in range(3)])
    def boru(s, m, ad, yol, r, n=8, uc=True):
        yol = np.asarray(yol, float); T = np.gradient(yol, axis=0) if len(yol) > 2 else np.tile(yol[1] - yol[0], (2, 1)); T = np.array([nrm(t) for t in T]); up = f3(0, 1, 0) if abs(T[0][1]) < .9 else f3(1, 0, 0); H = []
        for p, t in zip(yol, T): x = nrm(np.cross(up, t)); y = np.cross(t, x); up = y; H.append((p, x, y))
        for i in range(len(yol) - 1):
            for k in range(n):
                q = []; w = []
                for (p, x, y), kk in ((H[i], k), (H[i], k + 1), (H[i + 1], k + 1), (H[i + 1], k)): a = kk * 2 * PI / n; d = x * np.cos(a) + y * np.sin(a); q.append(p + d * r); w.append(d)
                s.cok(m, ad, q, w)
        if uc:
            for (p, x, y), t in ((H[0], -T[0]), (H[-1], T[-1])): s.cok(m, ad, [p + (x * np.cos(k * 2 * PI / n) + y * np.sin(k * 2 * PI / n)) * r for k in range(n)], t)
    def silindir(s, m, ad, o, ek, r, b, n=16, on=None):   # ekseni ek olan silindir; on: ön yüz yaması
        o, ek = np.asarray(o, float), nrm(np.asarray(ek, float)); x = nrm(np.cross(ek, f3(0, 1, 0) if abs(ek[1]) < .9 else f3(1, 0, 0))); y = np.cross(ek, x); K = [(x * np.cos(k * 2 * PI / n) + y * np.sin(k * 2 * PI / n)) for k in range(n + 1)]
        for k in range(n): s.cok(m, ad, [o + K[k] * r - ek * b, o + K[k + 1] * r - ek * b, o + K[k + 1] * r + ek * b, o + K[k] * r + ek * b], [K[k], K[k + 1], K[k + 1], K[k]])
        for sg in (-1, 1):
            for k in range(n):
                p = f3(o + ek * b * sg, o + ek * b * sg + K[k] * r, o + ek * b * sg + K[k + 1] * r).reshape(3, 3); q = on if on and sg > 0 else ad; t = np.array([uv(q, .5, .5), uv(q, .5 + .48 * np.cos(k * 2 * PI / n), .5 - .48 * np.sin(k * 2 * PI / n)), uv(q, .5 + .48 * np.cos((k + 1) * 2 * PI / n), .5 - .48 * np.sin((k + 1) * 2 * PI / n))])
                j = [0, 1, 2] if np.cross(p[1] - p[0], p[2] - p[0]) @ (ek * sg) > 0 else [0, 2, 1]; s.uc(m, p[j], np.tile(ek * sg, (3, 1)), t[j])
    def kesit(s, m, ad, pr, x0, x1, r=.03, f=None, ust=None):   # yan kesit (z, y) x boyunca; kenarı pahlı
        pr = np.asarray(pr, float); A = np.sum(pr[:, 0] * np.roll(pr[:, 1], -1) - np.roll(pr[:, 0], -1) * pr[:, 1]); pr = pr if A > 0 else pr[::-1]; k = len(pr); g = f or (lambda p: p)
        E = np.roll(pr, -1, 0) - pr; en = np.array([nrm(np.array([e[1], -e[0]])) for e in E]); Vn = []
        for i in range(k): a, b = en[i - 1], en[i]; Vn.append((a, b) if a @ b < .80 else (nrm(a + b),) * 2)
        ic = np.array([pr[i] - nrm(en[i - 1] + en[i]) * r / max(.5, np.sqrt((1 + en[i - 1] @ en[i]) / 2)) for i in range(k)]); D3 = lambda q, x: g(f3(x, q[1], q[0])); N3 = lambda q: f3(0, q[1], q[0])
        for i in range(k):
            j = (i + 1) % k; a, b = N3(Vn[i][1]), N3(Vn[j][0]); s.cok(m, ust or ad, [D3(pr[i], x0 + r), D3(pr[j], x0 + r), D3(pr[j], x1 - r), D3(pr[i], x1 - r)], np.array([a, b, b, a]))
            for x, sg in ((x0, -1), (x1, 1)): nx = f3(sg, 0, 0); s.cok(m, ad, [D3(pr[i], x - sg * r), D3(pr[j], x - sg * r), D3(ic[j], x), D3(ic[i], x)], np.array([a, b, nx, nx]))
        for x, sg in ((x0, -1), (x1, 1)):
            for t in kulak(ic): s.cok(m, ad, [D3(ic[i], x) for i in t], f3(sg, 0, 0))
    def torna(s, m, ad, o, pr, n=40, tur=5):   # (yarıçap, x) kesitini x ekseni çevresinde döndürür; ad yama ya da u-v işlevi
        pr = np.asarray(pr, float); d = np.diff(pr, axis=0); en = np.array([nrm(np.array([q[1], -q[0]])) for q in d]); o = np.asarray(o, float); K = len(pr); v = np.r_[0, np.cumsum(np.hypot(*d.T))]; v /= v[-1]
        N2 = [(en[i], en[i]) if i in (0,) else (en[i - 1], en[min(i, K - 2)]) for i in range(K)]; nn = [(q[0], q[1]) if q[0] @ q[1] < .72 else (nrm(q[0] + q[1]),) * 2 for q in N2]
        for k in range(n):
            a = [k * 2 * PI / n, (k + 1) * 2 * PI / n]; e = [f3(0, np.sin(x), np.cos(x)) for x in a]
            for i in range(K - 1):
                q = []; w = []; t = []
                for kk, j, nv in ((0, i, nn[i][1]), (1, i, nn[i][1]), (1, i + 1, nn[i + 1][0]), (0, i + 1, nn[i + 1][0])): q.append(o + e[kk] * pr[j][0] + f3(pr[j][1], 0, 0)); w.append(e[kk] * nv[0] + f3(nv[1], 0, 0)); t.append(uv(ad, (lambda q: 1 - q if ad == 'yanak' and pr[0][1] + pr[-1][1] < 0 else q)((k % (n // tur) + kk) / (n // tur)), v[j] if ad != 'yanak' or pr[0][1] + pr[-1][1] > 0 else 1 - v[j]) if ad != 'jant' else uv(ad, .5 + .49 * pr[j][0] / s.jr * e[kk][2], .5 - .49 * pr[j][0] / s.jr * e[kk][1]))
                for tr in ((0, 1, 2), (0, 2, 3)):
                    tr = list(tr); p = np.array(q)[tr]; c = np.cross(p[1] - p[0], p[2] - p[0])
                    if np.linalg.norm(c) < 1e-10: continue
                    s.uc(m, np.array(q)[tr] if c @ np.array(w)[tr].mean(0) > 0 else np.array(q)[tr[::-1]], np.array(w)[tr] if c @ np.array(w)[tr].mean(0) > 0 else np.array(w)[tr[::-1]], np.array(t)[tr] if c @ np.array(w)[tr].mean(0) > 0 else np.array(t)[tr[::-1]])
    def teker(s, m, o, r, w, sg, stil='celik', jr=.60, kol=5):
        """Lastik, jant, fren diski. stil: celik (delikli sac), alasim (kollu), bead (kenarı cıvatalı çelik). Kaba dişliler (celik cip, bead) kabartma bloklu."""
        o = np.asarray(o, float); iri = stil == 'bead' or stil == 'celik' and w > .21 and jr < .62; R = r * (.955 if iri else 1.); s.jr = r * jr; eski = s.duz
        yb = [(r * jr, .40), (r * (jr + .035), .47), (r * (jr + .40 * (1 - jr)), .525), (R - r * .055, .50), (R - r * .02, .455)]
        for q in (1, -1): s.torna(m, 'yanak', o, [(a, b * w * q) for a, b in (yb if q < 0 else yb[::-1])])
        s.torna(m, 'dis', o, [(R - r * .02, -.455 * w), (R, -.36 * w), (R, 0), (R, .36 * w), (R - r * .02, .455 * w)])
        if iri:
            s.duz = 2; n = 20
            for k in range(n):
                for q in (-1, 1):
                    for x0, x1, kay, en in ((.24, .515, .0, .58), (.03, .20, .5, .62)):
                        a = (k + kay + (.25 if q > 0 else -.25)) * 2 * PI / n; h = en * PI / n * r
                        def yer(p, a=a, q=q): e, t = f3(0, np.sin(a), np.cos(a)), f3(0, -np.cos(a), np.sin(a)); return o + e * p[1] + t * (p[2] + .35 * h * (abs(p[0]) / w - .25) * 4 * .5) + f3(p[0], 0, 0)
                        s.kutu(m, 'kara', (q * x0 * w, R - .012, -h), (q * x1 * w, r - (.020 * r if x0 > .2 else 0), h), .0, yer, '-y')
            s.duz = eski
        # jantın teknesi: dudak, iç silindir; arkada karanlık kapak ve fren diski
        L = r * jr; dud = [(L + .004, .43), (L - .010, .435), (L - .022, .40), (L - .030, .30), (L - .042, -.30)]; ad = 'krom' if stil == 'alasim' else 'demir'
        s.torna(m, ad, o, [(a, b * w * sg) for a, b in dud][::sg])
        s.silindir(m, 'kara', o + f3(-sg * w * .32, 0, 0), f3(sg, 0, 0), L, w * .06, 20)
        s.silindir(m, 'demir', o + f3(-sg * w * .10, 0, 0), f3(sg, 0, 0), L * .74, .008, 24); s.duz = 1; s.kutu(m, 'stop' if stil == 'alasim' and kol == 5 else 'kara', o + f3(-sg * w * .10 - .03, L * .38, -L * .30), o + f3(-sg * w * .10 + .03, L * .82, L * .18), .012); s.duz = eski
        if stil == 'alasim':
            for k in range(kol):
                for dd in ((-.17, .17) if kol == 5 else (0,)):
                    a = k * 2 * PI / kol + dd; e, t = f3(0, np.sin(a), np.cos(a)), f3(0, np.cos(a), -np.sin(a)) * -sg; en = L * (.085 if kol == 5 else .13)
                    s.kutu(m, 'krom', (.10 * L, -.5, -.5), (L - .024, .5, .5), .0 if s.duz < 3 else .22, lambda p, e=e, t=t: o + e * p[0] + t * (p[1] * 2 * en * (1.25 - .55 * p[0] / L)) + f3(sg * (w * (.27 + .10 * (p[0] / L) ** 2) + p[2] * .030), 0, 0))
            s.silindir(m, 'krom', o + f3(sg * w * .27, 0, 0), f3(sg, 0, 0), L * .26, .020, 20); s.silindir(m, 'kara', o + f3(sg * w * .31, 0, 0), f3(sg, 0, 0), L * .115, .018, 14)
        else:
            s.torna(m, 'jant', o, [(q[0] * L, q[1] * w * sg) for q in ((.0, .30), (.30, .30), (.38, .22), (.60, .17), (.86, .17), (.955, .24))][::-sg]); s.silindir(m, 'kara', o + f3(sg * w * .34, 0, 0), f3(sg, 0, 0), L * .15, .03, 14)
            if stil == 'bead':
                s.torna(m, 'demir', o, [(q[0] * L, q[1] * w * sg) for q in ((.86, .40), (.88, .47), (1.02, .475), (1.05, .43))][::-sg]); s.duz = 1
                for k in range(16): a = k * PI / 8; s.silindir(m, 'krom', o + f3(sg * w * .48, L * .95 * np.sin(a), L * .95 * np.cos(a)), f3(sg, 0, 0), .009, .008, 6)
        s.duz = 1
        for k in range(5): a = k * 2 * PI / 5 + .3; s.silindir(m, 'demir', o + f3(sg * w * (.325 if stil != 'alasim' else .345), L * (.225 if stil != 'alasim' else .185) * np.sin(a), L * (.225 if stil != 'alasim' else .185) * np.cos(a)), f3(sg, 0, 0), .011, .010, 6)
        s.duz = eski
    def levha(s, m, ad, p, n):   # yamanın tamamı: sol alt, sağ alt, sağ üst, sol üst
        p = np.asarray(p, float); t = np.array([uv(ad, *q) for q in ((0, 1), (1, 1), (1, 0), (0, 0))])
        for j in ((0, 1, 2), (0, 2, 3)): j = list(j); s.uc(m, p[j], np.tile(np.asarray(n, float), (3, 1)), t[j])
    def bitir(s, ad, im):   # üç uzaklık: yakın tam; orta ve uzak için ince parçalar atılır
        n0 = 0; b = b''
        for m in sorted(s.P):
            t = np.array(s.P[m]); kos = t.reshape(-1, 8); q = np.round(kos * (4000, 4000, 4000, 100, 100, 100, 8192, 8192)).astype(int); _, ix, inv = np.unique(q, axis=0, return_index=True, return_inverse=True); v = kos[ix]; I = inv.reshape(-1, 3); al = np.linalg.norm(np.cross(t[:, 1, :3] - t[:, 0, :3], t[:, 2, :3] - t[:, 0, :3]), axis=1) / 2
            dz = np.array(s.D[m]); L = [I, I[(al > 4e-4) & (dz > 1)], I[(al > (1.2e-3 if m < 30 or m > 69 else 9e-4)) & (dz > 2)]]; assert len(v) < 65536; n0 += len(I); b += struct.pack('<5i', m, len(v), *(len(l) * 3 for l in L)) + v.astype('<f4').tobytes() + np.concatenate(L).astype('<u2').tobytes()
        open(f'{C}/{ad}.mdl', 'wb').write(b'MDL2' + struct.pack('<i', len(s.P)) + b); assert not np.isnan(kos).any(); im.save(f'{C}/{ad}.jpg', quality=90, subsampling=0); print(ad, 'ucgen', n0, 'parca', sorted(s.P))
def surucu(m, o, r, kol, pan, eg, ortu):
    """Direksiyon (80), gösterge kutusu ve ibreler (90 hız, 91 devir). o: direksiyon ortası, pan: panonun ortası, eg: panonun geriye yatması. Yerler Arac.kt ile aynı."""
    e = nrm(f3(0, .45, -1)); u = f3(1, 0, 0); w = np.cross(e, u); w = w if w[1] > 0 else -w; q = np.linspace(0, 2 * PI, 33); m.boru(80, 'kara', [o + (u * np.cos(a) + w * np.sin(a)) * r for a in q], .0135, 10, False)
    for a in np.linspace(0, 2 * PI, 25)[:-1]: k = o + (u * np.cos(a) + w * np.sin(a)) * r - e * .0125; m.silindir(80, 'kara', k, e, .0045, .003, 6)   # kavrama tırtılı
    for a in (np.radians(8), np.radians(172), np.radians(270)): d = u * np.cos(a) + w * np.sin(a); m.boru(80, 'demir', [o - e * .012 + d * .03, o + d * (r - .004)], .0085, 7); m.silindir(80, 'kara', o + d * r * .62, e, .012, .006, 10)
    m.silindir(80, 'kara', o, e, .040, .016, 20); m.silindir(80, 'demir', o + e * .017, e, .024, .003, 16); m.boru(0, 'demir', [o - e * .015, kol], .017, 8)
    n = f3(0, np.sin(eg), -np.cos(eg)); y = f3(0, np.cos(eg), np.sin(eg)); B_ = np.stack([-u, y, n], 1); yer_ = lambda p: pan + B_ @ p; m.kutu(0, 'kara', (-.168, -.088, -.075), (.168, .088, -.002), .012, yer_)
    for a, b in (((-.172, .078, -.06), (.172, .096, .035)), ((-.172, -.09, -.06), (-.158, .09, .022)), ((.158, -.09, -.06), (.172, .09, .022))): m.kutu(0, ortu, a, b, .004, yer_)   # siperlik
    for t in ((0, 1, 2), (0, 2, 3)): t = list(t); m.uc(0, np.array([yer_(f3(*c)) for c in ((-.15, -.075, .001), (.15, -.075, .001), (.15, .075, .001), (-.15, .075, .001))])[t], np.tile(n, (3, 1)), np.array([uv('pano', *c) for c in ((1, 1), (1, 0), (0, 0), (0, 1))])[t])
    for k, x in ((90, -.075), (91, .075)): m.kutu(k, 'sari', (x - .0022, -.012, .004), (x + .0022, .050, .0055), .0, yer_); m.silindir(k, 'kara', yer_(f3(x, 0, .005)), n, .008, .003, 12)
def kulak(p):   # kulak kesme
    I = list(range(len(p))); R = []; cr = lambda a, b, c: (b[0] - a[0]) * (c[1] - a[1]) - (b[1] - a[1]) * (c[0] - a[0]); g = 0
    while len(I) > 3 and g < 9999:
        g += 1
        for k in range(len(I)):
            a, b, c = I[k - 1], I[k], I[(k + 1) % len(I)]
            if cr(p[a], p[b], p[c]) <= 1e-10: continue
            if any(cr(p[a], p[b], p[q]) >= 0 and cr(p[b], p[c], p[q]) >= 0 and cr(p[c], p[a], p[q]) >= 0 for q in I if q not in (a, b, c)): continue
            R.append((a, b, c)); I.pop(k); break
        else: break
    return R + [tuple(I)]
yay = lambda z, y, r, a0, a1, n: [(z + r * np.cos(a), y + r * np.sin(a)) for a in np.linspace(np.radians(a0), np.radians(a1), n)]
def cift(f):
    for sg in (-1, 1): f(sg)
# ================= askeri cip =================
B = 10; m = M(4.1); ZO, ZA, Y, R = 1.20, -1.18, .385, .385
govde = [(-1.96, .60), (-1.97, 1.14), (-1.93, 1.17), (.72, 1.17), (.80, 1.13), (.80, .50), (.62, .46), (-.68, .46)] + yay(ZA, .42, .50, 5, 175, 9) + [(-1.70, .56)]
cift(lambda s: m.kesit(B, 'boya', govde, *sorted((s * .82, s * .90)), .03))
# içi: taban, teker yuvaları, arka kapak, göğüs, koltuklar, direksiyon
m.kutu(B, 'boya', (-.84, .54, -1.97), (.84, 1.17, -1.90), .02); m.kutu(B, 'boya', (-.84, .46, .70), (.84, 1.16, .80), .01); m.kutu(B, 'boya', (-.88, 1.12, .62), (.88, 1.17, .80), .015)
m.kutu(0, 'ic', (-.83, .44, -.70), (.83, .52, .72), .01); m.kutu(0, 'ic', (-.56, .44, -1.92), (.56, .52, -.70), .01); cift(lambda s: m.kutu(0, 'ic', (s * .54, .50, -1.72), (s * .83, .94, -.66), .03))
m.kutu(0, 'kara', (-.82, .97, .50), (.82, 1.165, .70), .03); m.kutu(0, 'demir', (-.62, 1.02, .492), (-.22, 1.12, .50), .006)
def koltuk(c, z, en):
    m.kutu(0, 'kara', (c - en + .04, .52, z - .40), (c + en - .04, .64, z + .06), .01); m.kutu(0, 'koltuk', (c - en, .63, z - .44), (c + en, .77, z + .12), .05); m.kutu(0, 'koltuk', (c - en, .72, z - .56), (c + en, 1.34, z - .43), .05, lambda p: p - f3(0, 0, .20 * (p[1] - .72)))
for c in (.36, -.36): koltuk(c, -.10, .21); m.kutu(0, 'koltuk', (c - .12, 1.35, -.80), (c + .12, 1.52, -.70), .035); m.boru(0, 'demir', [(c, 1.28, -.76), (c, 1.40, -.76)], .012, 6)
koltuk(0, -.80, .52)
surucu(m, f3(.36, 1.20, .10), .165, f3(.36, 1.02, .52), f3(.36, 1.235, .47), .35, 'kara')
for x, y in ((.02, .84), (-.07, .78)): m.boru(0, 'demir', [(x, .52, .18), (x + .02, y, .10)], .010, 6); m.silindir(0, 'kara', (x + .02, y + .02, .098), (0, 1, 0), .024, .024, 10)
m.boru(0, 'ic', [(.80, 1.0, -.62), (.79, 1.70, -.62), (.70, 1.79, -.62), (-.70, 1.79, -.62), (-.79, 1.70, -.62), (-.80, 1.0, -.62)], .028, 8)   # devrilme demiri
# kapılar, menteşeler, kollar, çamurluk ağzı, kaput sacı
def kapi(s):
    a, b = sorted((s * .892, s * .913)); m.kesit(B, 'boya', [(-.14, .52), (.60, .52), (.60, 1.15), (-.14, 1.15)], a, b, .008); m.kesit(B, 'boya', [(-.67, .52), (-.28, .52), (-.28, 1.15), (-.90, 1.15), (-.90, .98), (-.76, .80)], a, b, .008)
    for z in (-.06, -.78): m.kutu(0, 'kara', (s * .912, 1.03, z), (s * .938, 1.055, z + .15), .008); m.silindir(0, 'kara', (s * .915, 1.04, z + .13), (s, 0, 0), .022, .006, 10)
    for z in (.61, -.27):
        for y in (.64, 1.02): m.silindir(0, 'demir', (s * .918, y, z), (0, 1, 0), .014, .05, 8)
    for z, x, r_, a0, a1 in ((ZO, .925, .50, 8, 172), (ZA, .905, .51, 2, 178)): m.boru(0, 'kara', [(s * x, p[1], p[0]) for p in yay(z, .42, r_, a0, a1, 15)], .026, 7)
    m.silindir(0, 'kara', (s * .905, .98, -1.38), (s, 0, 0), .05, .012, 14) if s < 0 else None   # yakıt kapağı
    m.kutu(0, 'kara', (s * .60, 1.02, 1.46), (s * .64, 1.13, 1.52), .008); m.kutu(0, 'kara', (s * .66, .18, -1.74), (s * .88, .52, -1.71), .004)   # kaput mandalı, paçalık
cift(kapi)
kap = lambda p: f3(p[0] * (1 - .10 * np.clip((p[2] - .8) / 1.1, 0, 1)), p[1] + .025 * (1 - (p[0] / .66) ** 2) * (p[1] > 1.0), p[2])
m.kesit(B, 'boya', [(.76, .62), (.76, 1.165), (1.30, 1.155), (1.80, 1.10), (1.90, 1.04), (1.92, .62)], -.66, .66, .05, kap)
m.kesit(B, 'boya', [(.84, 1.16), (1.30, 1.152), (1.80, 1.098), (1.80, 1.12), (1.30, 1.176), (.84, 1.186)], -.58, .58, .012, kap)
def camurluk(sg):
    a, b = sorted((sg * .56, sg * .92)); m.kesit(B, 'boya', [(.70, .52), (.70, .98), (.80, .985)] + [(z, y) for z, y in [(1.50, .975), (1.74, .93), (1.90, .82), (1.92, .66)]] + [(1.72, .60)] + yay(ZO, .42, .49, 12, 172, 9), a, b, .03)
    m.silindir(B, 'boya', (sg * .60, .93, 1.90), (0, 0, 1), .125, .06, 18); m.silindir(0, 'krom', (sg * .60, .93, 1.955), (0, 0, 1), .128, .012, 24); m.silindir(0, 'demir', (sg * .60, .93, 1.966), (0, 0, 1), .108, .010, 24, 'far'); m.silindir(0, 'sari', (sg * .80, .80, 1.915), (0, 0, 1), .04, .012, 10)
    m.kutu(0, 'kara', (sg * .905, .60, -1.80), (sg * .925, .98, -1.62), .005); m.kutu(0, 'stop', (sg * .74 - .05, .74, -1.99), (sg * .74 + .05, .90, -1.965), .008)   # yan yansıtıcı ve stop
    m.boru(0, 'kara', [(sg * .90, 1.18, .60), (sg * 1.03, 1.28, .66), (sg * 1.05, 1.36, .66)], .011, 6); m.kutu(0, 'kara', (sg * 1.05 - .075, 1.34, .645), (sg * 1.05 + .075, 1.56, .675), .012)   # ayna
    m.kutu(0, 'demir', (sg * .86, .30, -.52), (sg * .98, .335, .55), .01); [m.boru(0, 'kara', [(sg * .80, .46, z), (sg * .92, .32, z)], .016, 6) for z in (-.4, .42)]   # basamak
    # bez kapı üstü: çerçeveli pencere
    on, ar = [(.60, 1.18), (.42, 1.80), (-.20, 1.84), (-.20, 1.18)], [(-.26, 1.18), (-.26, 1.84), (-1.02, 1.83), (-1.02, 1.18)]
    for q in (on, ar):
        q = np.array(q); o = q.mean(0); ic = o + (q - o) * .80; X = lambda y: sg * (.888 - .06 * (y - 1.18) / .66)
        for i in range(4): j = (i + 1) % 4; m.cok(70, 'bez', [f3(X(p[1]) + sg * .012, p[1], p[0]) for p in (q[i], q[j], ic[j], ic[i])], f3(sg, .09, 0)); m.cok(70, 'kara', [f3(X(ic[i][1]) + sg * .012, ic[i][1], ic[i][0]), f3(X(ic[j][1]) + sg * .012, ic[j][1], ic[j][0]), f3(X(ic[j][1]) - sg * .01, ic[j][1], ic[j][0]), f3(X(ic[i][1]) - sg * .01, ic[i][1], ic[i][0])], np.append([0], (o - (ic[i] + ic[j]) / 2)[::-1]))
        m.cok(21, 'cam', [f3(X(p[1]) - sg * .004, p[1], p[0]) for p in ic], f3(sg, .09, 0))
    m.boru(0, 'demir', [(sg * .905, .86, -.30), (sg * .93, .86, -.30), (sg * .93, .86, -.18), (sg * .905, .86, -.18)], .009, 5)
cift(camurluk)
# bez tavan: hafif çökük, arkada dik; önde cam çerçevesi
bz = lambda p: f3(p[0] * (1 - .075 * np.clip((p[1] - 1.18) / .7, 0, 1)), p[1] - .018 * np.sin((p[2] + 1.9) * 7.5) ** 2 * (p[1] > 1.7) - .03 * (p[0] / .85) ** 2 * (p[1] > 1.7), p[2])
for z0, z1 in ((-1.92, -1.40), (-1.40, -.90), (-.90, -.40), (-.40, .08), (.08, .44)): m.kutu(70, 'bez', (-.89, 1.83, z0), (.89, 1.93, z1), .045 if z1 > .4 or z0 < -1.9 else .001, bz)
m.kutu(70, 'bez', (-.888, 1.17, -1.94), (.888, 1.90, -1.02), .05, bz, '+z'); m.kutu(21, 'cam', (-.42, 1.38, -1.955), (.42, 1.68, -1.93), .003)
cp = lambda p: f3(p[0] * (1 - .06 * (p[1] - 1.17) / .7), p[1], p[2] - .27 * (p[1] - 1.17))
for a, b in (((-.86, 1.17, .66), (.86, 1.25, .72)), ((-.86, 1.81, .66), (.86, 1.89, .72)), ((-.86, 1.17, .66), (-.79, 1.89, .72)), ((.79, 1.17, .66), (.86, 1.89, .72)), ((-.025, 1.2, .665), (.025, 1.86, .715))): m.kutu(B, 'boya', a, b, .015, cp)
m.kutu(20, 'cam', (-.80, 1.24, .675), (.80, 1.83, .69), .001, cp)
for x in (-.40, .36): m.boru(0, 'kara', [cp(f3(x, 1.27, .73)), cp(f3(x - .28, 1.50, .725))], .008, 5)
# ızgara: dikey yarıklar; tampon, çekme halkası, vinç
for i in range(9): x = -.34 + i * .085; m.kutu(0, 'kara', (x - .024, .70, 1.905), (x + .024, 1.0, 1.932), .004)
m.kutu(0, 'kara', (-.92, .50, 1.95), (.92, .64, 2.05), .025); m.kutu(0, 'kara', (-.86, .50, -2.06), (-.40, .62, -1.97), .02); m.kutu(0, 'kara', (.40, .50, -2.06), (.86, .62, -1.97), .02)
cift(lambda s: (m.boru(0, 'demir', [(s * .5 + .05 * np.cos(a), .57 + .05 * np.sin(a), 2.07) for a in np.linspace(0, 2 * PI, 9)], .011, 5, False), m.kutu(0, 'kara', (s * .34 - .04, .44, .9), (s * .34 + .04, .56, 1.98), .01)))
m.silindir(0, 'demir', (0, .60, 2.0), (1, 0, 0), .06, .16, 12); m.kutu(0, 'kara', (-.23, .52, 1.95), (-.17, .69, 2.08), .01); m.kutu(0, 'kara', (.17, .52, 1.95), (.23, .69, 2.08), .01)
m.boru(0, 'kara', [(.44, .60, 2.03), (.44, .98, 2.10), (.38, 1.07, 2.11), (-.38, 1.07, 2.11), (-.44, .98, 2.10), (-.44, .60, 2.03)], .026, 8); m.boru(0, 'kara', [(.44, .84, 2.08), (-.44, .84, 2.08)], .02, 8)
m.levha(0, 'plaka', [(-.80, .515, 2.056), (-.46, .515, 2.056), (-.46, .625, 2.056), (-.80, .625, 2.056)][::1], (0, 0, 1)); m.levha(0, 'plaka', [(-.22, .60, -1.985), (-.62, .60, -1.985), (-.62, .73, -1.985), (-.22, .73, -1.985)], (0, 0, -1))
# yedek teker, bidon, kürek, anten, egzoz, dingiller
m.teker(0, (0, 0, 0), .37, .2, 1); q = m.P[0][-1:]; son = len(m.P[0])
ek = [i for i in range(len(m.P[0]))]; M0 = M(4.1); M0.teker(0, (0, 0, 0), .37, .2, 1); kc = len(M0.P[0]); yd = np.array(m.P[0][-kc:]); m.P[0] = m.P[0][:-kc]; assert len(m.D[0]) == len(m.P[0]) + kc
z = yd.copy(); z[..., [0, 1, 2]] = yd[..., [2, 1, 0]] * (1, 1, -1); z[..., [3, 4, 5]] = yd[..., [5, 4, 3]] * (1, 1, -1); z[..., 0] += .30; z[..., 1] += .98; z[..., 2] -= 2.09; m.P[0] += list(z)
m.kutu(0, 'yesil', (-.62, .66, -2.13), (-.28, 1.12, -1.98), .03); m.boru(0, 'yesil', [(-.55, 1.12, -2.055), (-.55, 1.17, -2.055), (-.35, 1.17, -2.055), (-.35, 1.12, -2.055)], .012, 6); m.kutu(0, 'kara', (-.64, .85, -2.14), (-.26, .90, -1.97), .004)
m.boru(0, 'ic', [(.915, 1.10, -1.72), (.915, 1.10, -.98)], .014, 6); m.kutu(0, 'demir', (.90, 1.02, -1.02), (.93, 1.18, -.80), .008); m.boru(0, 'kara', [(-.84, 1.17, -1.86), (-.86, 1.9, -1.90), (-.90, 2.75, -2.02)], .006, 5)
m.boru(0, 'demir', [(-.45, .36, .6), (-.5, .34, -.5), (-.72, .34, -.75), (-.96, .34, -.78)], .03, 7)
for z in (ZO, ZA): m.boru(0, 'kara', [(-.72, Y, z), (.72, Y, z)], .045, 8); m.silindir(0, 'kara', (.12, Y, z), (0, 0, 1), .13, .10, 12)
m.kutu(0, 'kara', (-.60, .34, -1.6), (.60, .50, 1.6), .03)
for k, x, z in ((30, -1, ZA), (40, 1, ZA), (50, -1, ZO), (60, 1, ZO)): m.teker(k, (x * .755, Y, z), R, .215, x)
m.bitir('car_cip', doku(True))
# ================= buggy =================
m = M(3.5); ZO, ZA = 1.25, -1.10; RO, RA = .33, .36
def yan(s):
    T = lambda *y, r=.024, n=8: m.boru(10, 'boya', [f3(s * p[0], p[1], p[2]) for p in y], r, n)
    T((.56, .34, .85), (.62, .34, .3), (.62, .34, -.55), (.46, .40, -1.45)); T((.30, .42, 1.52), (.44, .60, 1.15), (.58, .74, .72), (.64, .78, .2), (.64, .78, -.55), (.50, .82, -1.5))
    T((.58, .74, .72), (.57, .98, .56), (.53, 1.50, .18), (.50, 1.64, -.02), (.50, 1.68, -.30), (.50, 1.66, -.62), (.50, 1.52, -.80), (.48, .98, -1.45), (.46, .82, -1.62)); T((.62, .34, -.55), (.64, .78, -.58), (.50, 1.66, -.62)); T((.56, .34, .85), (.58, .74, .72)); T((.62, .34, .1), (.64, .78, .1)); T((.62, .36, .1), (.63, .76, -.55), r=.018); T((.46, .40, -1.45), (.46, .82, -1.62)); T((.63, .78, -.58), (.49, 1.25, -1.12), r=.018); T((.30, .36, 1.50), (.56, .34, .85)); T((.30, .36, 1.50), (.30, .42, 1.52))
    # salıncak ve yaylar
    for z, rr in ((ZO, RO), (ZA, RA)):
        k = .30 if z > 0 else .44
        for dz in (-.16, .16): m.boru(0, 'kara', [(s * k, .36, z + dz * 1.3), (s * .70, rr, z)], .02, 7); m.boru(0, 'kara', [(s * k, .50, z + dz), (s * .70, rr + .09, z)], .016, 7)
        a, b = f3(s * .62, rr + .06, z), f3(s * (.40 if z > 0 else .47), .84 if z > 0 else .98, z - (.10 if z > 0 else .06)); m.boru(0, 'demir', [a, b], .018, 7); d = b - a; u = nrm(np.cross(d, f3(0, 0, 1))); w = nrm(np.cross(d, u)); m.boru(0, 'stop', [a + d * (.25 + .6 * t) + (u * np.cos(t * 6 * 2 * PI) + w * np.sin(t * 6 * 2 * PI)) * .045 for t in np.linspace(0, 1, 49)], .009, 5)
    # çamurluk: bükülmüş sac
    for z, rr, x0, x1, a0, a1 in ((ZO, RO + .09, .58, .92, 35, 150), (ZA, RA + .10, .58, .94, 25, 150)):
        q = yay(z, rr - .03, rr, a0, a1, 9)
        for i in range(8):
            A, Bb = q[i], q[i + 1]; na = lambda p: nrm(f3(0, p[1] - rr + .03, p[0] - z)); U = [f3(s * x0, A[1], A[0]), f3(s * x0, Bb[1], Bb[0]), f3(s * x1, Bb[1], Bb[0]), f3(s * x1, A[1], A[0])]; nn = np.array([na(A), na(Bb), na(Bb), na(A)]); m.cok(10, 'boya', U, nn); m.cok(0, 'kara', [p - n * .012 for p, n in zip(U, nn)], -nn)
    m.kutu(10, 'boya', (s * .625, .40, -.52), (s * .645, .74, .70), .006)   # yan sac
    # koltuk, kemer, far, stop, ayna
    c = s * .27; m.kutu(0, 'koltuk', (c - .20, .42, -.42), (c + .20, .56, .12), .05); m.kutu(0, 'koltuk', (c - .20, .50, -.56), (c + .20, 1.12, -.42), .05, lambda p: p - f3(0, 0, .22 * (p[1] - .5))); m.kutu(0, 'koltuk', (c - .11, 1.13, -.70), (c + .11, 1.30, -.58), .04)
    for k in (-.09, .09): m.boru(0, 'stop', [(c + k, 1.10, -.565), (c + k * .8, .85, -.455), (c + k * .5, .60, -.36)], .014, 5)
    m.silindir(0, 'kara', (s * .30, .70, 1.42), (0, .1, 1), .095, .05, 16); m.silindir(0, 'demir', (s * .30, .706, 1.475), (0, .1, 1), .085, .01, 16, 'far'); m.kutu(0, 'stop', (s * .40 - .05, .84, -1.66), (s * .40 + .05, .89, -1.63), .01)
    for x in (.14, .38): m.silindir(0, 'kara', (s * x, 1.74, .0), (0, 0, 1), .075, .045, 14); m.silindir(0, 'demir', (s * x, 1.74, .05), (0, 0, 1), .066, .008, 14, 'far')
cift(yan)
for q, r in (([(-.50, 1.64, -.02), (.50, 1.64, -.02)], .024), ([(-.50, 1.66, -.62), (.50, 1.66, -.62)], .024), ([(-.57, .98, .56), (.57, .98, .56)], .02), ([(-.58, .74, .72), (.58, .74, .72)], .024), ([(-.50, 1.66, -.62), (.62, .80, -.60)], .018), ([(-.46, .82, -1.62), (.46, .82, -1.62)], .024), ([(-.46, .40, -1.45), (.46, .40, -1.45)], .024), ([(-.30, .42, 1.52), (.30, .42, 1.52)], .024), ([(-.30, .66, 1.60), (.30, .66, 1.60)], .022), ([(-.48, .98, -1.45), (.48, .98, -1.45)], .02), ([(-.50, 1.68, -.3), (.50, 1.68, -.3)], .02)): m.boru(10, 'boya', q, r)
cift(lambda s: (m.boru(10, 'boya', [(s * .30, .42, 1.52), (s * .30, .66, 1.60), (s * .36, .60, 1.30)], .02), None))
m.kutu(0, 'demir', (-.60, .30, -.95), (.60, .335, .90), .008); m.kesit(10, 'boya', [(.70, .40), (.70, .82), (1.10, .74), (1.48, .58), (1.50, .40)], -.28, .28, .03, lambda p: f3(p[0] * (1.55 - .62 * np.clip((p[2] - .7) / .8, 0, 1)), p[1], p[2]))   # burun
m.kutu(0, 'kara', (-.55, .74, .50), (.55, .92, .66), .03); m.kutu(0, 'kara', (-.11, .33, -.35), (.11, .50, .55), .02); m.boru(0, 'demir', [(0, .50, .12), (0, .72, .06)], .012, 6); m.silindir(0, 'kara', (0, .74, .055), (0, 1, 0), .028, .025, 10)
surucu(m, f3(.27, 1.0, .20), .16, f3(.27, .86, .56), f3(.27, 1.02, .53), .40, 'kara')
m.kutu(10, 'boya', (-.50, 1.685, -.60), (.50, 1.70, -.03), .004)   # tavan sacı
# motor: blok, kapak, filtre, egzoz, radyatör
m.kutu(0, 'motor', (-.27, .42, -1.42), (.27, .78, -.72), .03); m.kutu(0, 'demir', (-.20, .78, -1.34), (.20, .90, -.82), .03); m.silindir(0, 'kara', (.0, .98, -1.05), (0, 1, 0), .12, .06, 16); m.silindir(0, 'demir', (0, 1.05, -1.05), (0, 1, 0), .125, .012, 16)
for x in (-.16, -.05, .06, .17): m.boru(0, 'demir', [(x, .72, -1.36), (x, .74, -1.50), (x * .4 + .12, .66, -1.62)], .022, 7)
m.boru(0, 'demir', [(.12, .66, -1.60), (.30, .64, -1.70), (.42, .70, -1.78)], .045, 10); m.kutu(0, 'motor', (-.42, .88, -.86), (.42, 1.24, -.78), .01, lambda p: p - f3(0, 0, .3 * (p[1] - .88))); m.kutu(0, 'yesil', (-.60, .80, -1.5), (-.30, 1.12, -1.30), .03); m.kutu(0, 'yesil', (.36, .82, -1.46), (.60, 1.02, -1.12), .03)
for z, r in ((ZO, RO), (ZA, RA)): m.boru(0, 'kara', [(-.70, r, z), (.70, r, z)], .02, 7)
m.boru(0, 'kara', [(-.46, .82, -1.60), (-.50, 1.6, -1.66), (-.56, 2.35, -1.78)], .006, 5); m.boru(0, 'stop', [(-.56, 2.35, -1.78), (-.575, 2.5, -1.80)], .011, 5)
for k, x, z, r, w in ((30, -1, ZA, RA, .29), (40, 1, ZA, RA, .29), (50, -1, ZO, RO, .22), (60, 1, ZO, RO, .22)): m.teker(k, (x * .77, r, z), r, w, x, 'bead', .58)
m.levha(0, 'plaka', [(-.17, .46, 1.625), (.17, .46, 1.625), (.17, .57, 1.625), (-.17, .57, 1.625)], (0, 0, 1))
m.bitir('car_buggy', doku(False))
# ================= şehir arabalarının tekerleri =================
YAMA.clear(); YAMA.update(dis=(0, 0, 512, 128), yanak=(0, 128, 512, 256), jant=(512, 0, 768, 256), krom=(768, 0, 832, 128), demir=(832, 0, 960, 128), kara=(768, 128, 896, 256), stop=(896, 128, 960, 192)); BOY[:] = [1024, 256]; T = np.zeros((256, 1024, 3))
def koy(ad, a):
    if ad in YAMA: x0, y0, x1, y1 = YAMA[ad]; T[y0:y1, x0:x1] = a
malzeme(koy, 'teker'); m = M(1.)
for k, r, w, stil, jr, kol in ((0, .367, .225, 'alasim', .70, 5), (10, .446, .27, 'alasim', .63, 6), (20, .307, .185, 'alasim', .68, 7), (30, .37, .21, 'celik', .66, 5)): m.teker(k, (0, 0, 0), r, w, 1, stil, jr, kol)
m.bitir('teker', Image.fromarray(np.clip(T, 0, 255).astype('u1')))
