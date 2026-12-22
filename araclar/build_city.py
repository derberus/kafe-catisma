# Sokak ayrıntıları: dükkân cepheleri, ağaçlar, variller, beton bariyerler, sokak lambaları, durak, çöp kutuları, klimalar...
# Çarpışma kutuları World.kt'de kalır; burada yalnız görüntü üretilir. Oyun ekseni ve dünya koordinatı (metre).
# Kullanım: python -P build_city.py <dükkân png klasörü> <assets>   ->  models/city.bin, tex/shops.jpg, tex/props.jpg, tex/leaves.png
# city.bin: "CTY1", parça sayısı; parça: isim uzunluğu, isim (doku), bayrak (0 düz, 1 yaprak/delikli, 2 ışıklı), köşe sayısı, köşe başına 11 float (konum, normal, uv, renk)
import sys, math, struct, numpy as np
from PIL import Image, ImageDraw, ImageFont, ImageFilter
SRC, A = sys.argv[1:3]; rng = np.random.default_rng(7); PARTS = {}
TS = dict(brick_wall_001=2.2, painted_concrete_02=3., concrete_floor_worn_001=4., asphalt_02=5., worn_planks=2., rusty_metal_02=2., corrugated_iron_02=2.5, plastered_wall_02=3.)
PC, RU, PL, IR, BR = 'painted_concrete_02', 'rusty_metal_02', 'worn_planks', 'corrugated_iron_02', 'brick_wall_001'
def tri(tex, P, N, U, C=(1, 1, 1), flag=0):
    P = np.asarray(P, float).reshape(-1, 3); n = len(P); C = np.broadcast_to(np.asarray(C, float), (n, 3))
    PARTS.setdefault((tex, flag), []).append(np.hstack([P, np.asarray(N, float).reshape(-1, 3), np.asarray(U, float).reshape(-1, 2), C]))
def quad(tex, a, b, c, d, uv=None, col=(1, 1, 1), flag=0, n=None):
    """a,b,c,d saat yönünün tersine; uv verilmezse gerçek ölçüyle döşenir."""
    a, b, c, d = [np.asarray(q, float) for q in (a, b, c, d)]
    if n is None: n = np.cross(b - a, d - a); n = n / (np.linalg.norm(n) + 1e-12)
    if uv is None:
        s = TS.get(tex, 1.); w = np.linalg.norm(b - a) / s; h = np.linalg.norm(d - a) / s; o = (a[0] + a[2]) / s; uv = [(o, h), (o + w, h), (o + w, 0), (o, 0)]
    tri(tex, [a, b, c, a, c, d], np.tile(n, (6, 1)) if np.ndim(n) == 1 else n, [uv[i] for i in (0, 1, 2, 0, 2, 3)], col, flag)
def box(tex, x0, y0, z0, x1, y1, z1, col=(1, 1, 1), skip='', uv=None, flag=0):
    p = lambda x, y, z: (x, y, z)
    F = dict(s=[p(x0, y0, z1), p(x1, y0, z1), p(x1, y1, z1), p(x0, y1, z1)], n=[p(x1, y0, z0), p(x0, y0, z0), p(x0, y1, z0), p(x1, y1, z0)], e=[p(x1, y0, z1), p(x1, y0, z0), p(x1, y1, z0), p(x1, y1, z1)],
             w=[p(x0, y0, z0), p(x0, y0, z1), p(x0, y1, z1), p(x0, y1, z0)], t=[p(x0, y1, z1), p(x1, y1, z1), p(x1, y1, z0), p(x0, y1, z0)], b=[p(x0, y0, z0), p(x1, y0, z0), p(x1, y0, z1), p(x0, y0, z1)])
    for k, q in F.items():
        if k not in skip: quad(tex, *q, uv=uv, col=col, flag=flag)
def lathe(tex, x, z, prof, col=(1, 1, 1), n=14, uvs=None, cap=True):
    """prof: (y, yarıçap) listesi; dikey eksen etrafında döner."""
    s = TS.get(tex, 1.); an = np.linspace(0, 2 * np.pi, n + 1); L = 0
    for (y0, r0), (y1, r1) in zip(prof, prof[1:]):
        l = math.hypot(y1 - y0, r1 - r0); ny = (r0 - r1) / (l + 1e-9); nh = (y1 - y0) / (l + 1e-9)
        for i in range(n):
            c0, s0, c1, s1 = math.cos(an[i]), math.sin(an[i]), math.cos(an[i + 1]), math.sin(an[i + 1])
            P = [(x + r0 * c0, y0, z + r0 * s0), (x + r0 * c1, y0, z + r0 * s1), (x + r1 * c1, y1, z + r1 * s1), (x + r1 * c0, y1, z + r1 * s0)]
            N = [(nh * c0, ny, nh * s0), (nh * c1, ny, nh * s1), (nh * c1, ny, nh * s1), (nh * c0, ny, nh * s0)]
            u0, u1 = i / n * 2 * math.pi * max(r0, r1) / s, (i + 1) / n * 2 * math.pi * max(r0, r1) / s
            U = [(u0, -L / s), (u1, -L / s), (u1, -(L + l) / s), (u0, -(L + l) / s)]
            k = [0, 1, 2, 0, 2, 3]; tri(tex, [P[q] for q in k], [N[q] for q in k], [U[q] for q in k], col)
        L += l
    if tex == 'props':
        u0, v0, u1, v1 = REG['siyah']
        for q in PARTS[(tex, 0)][-(len(prof) - 1) * n:]: q[:, 6:8] = (u0 + u1) / 2, (v0 + v1) / 2
    if cap:
        y, r = prof[-1]
        for i in range(n): tri(tex, [(x, y, z), (x + r * math.cos(an[i]), y, z + r * math.sin(an[i])), (x + r * math.cos(an[i + 1]), y, z + r * math.sin(an[i + 1]))], np.tile((0, 1, 0), (3, 1)), [(0, 0), (r * math.cos(an[i]) / s, r * math.sin(an[i]) / s), (r * math.cos(an[i + 1]) / s, r * math.sin(an[i + 1]) / s)], col)
def tube(tex, pts, r, col=(1, 1, 1), n=6, r2=None):
    fl = 3 if tex == 'props' and r < .015 else 0
    pts = [np.asarray(p, float) for p in pts]; s = TS.get(tex, 1.); m = len(pts); rings = []; ns = []; up = np.array([0, 1., 0])
    for i, p in enumerate(pts):
        d = pts[min(i + 1, m - 1)] - pts[max(i - 1, 0)]; d /= np.linalg.norm(d); a = np.cross(d, up if abs(d[1]) < .9 else (1., 0, 0)); a /= np.linalg.norm(a); b = np.cross(a, d)
        t = np.linspace(0, 2 * np.pi, n + 1); q = np.cos(t)[:, None] * a + np.sin(t)[:, None] * b; rr = r if r2 is None else r + (r2 - r) * i / (m - 1); rings.append(p + q * rr); ns.append(q)
    L = 0
    for i in range(m - 1):
        l = np.linalg.norm(pts[i + 1] - pts[i])
        for j in range(n):
            P = [rings[i][j], rings[i][j + 1], rings[i + 1][j + 1], rings[i + 1][j]]; N = [ns[i][j], ns[i][j + 1], ns[i + 1][j + 1], ns[i + 1][j]]; w = 2 * math.pi * r / n / s
            U = [(j * w, L / s), ((j + 1) * w, L / s), ((j + 1) * w, (L + l) / s), (j * w, (L + l) / s)]; k = [0, 1, 2, 0, 2, 3]; tri(tex, [P[q] for q in k], [N[q] for q in k], [U[q] for q in k], col, fl)
        L += l
    if tex == 'props':   # boya karesinin ortası: bütün resim boruya sarılmasın
        u0, v0, u1, v1 = REG['kablo' if r < .015 else 'koyu']
        for q in PARTS[(tex, fl)][-(m - 1) * n:]: q[:, 6:8] = (u0 + u1) / 2, (v0 + v1) / 2

# ================= Dokular =================
F = 'C:/Windows/Fonts/'; font = lambda n, s: ImageFont.truetype(F + n, s)
at = Image.new('RGB', (2048, 1872))
for i in range(8): at.paste(Image.open(f'{SRC}/shop_{i}.png').convert('RGB'), (i % 2 * 1024, i // 2 * 468))
at.resize((2048, 2048), Image.LANCZOS).save(A + '/tex/shops.jpg', quality=86)
def noise(h, w, o=5, seed=1):
    r = np.random.default_rng(seed); a = np.zeros((h, w))
    for k in range(o):
        g = Image.fromarray((r.random((max(2, h >> (6 - k)), max(2, w >> (6 - k)))) * 255).astype('uint8')).resize((w, h), Image.BICUBIC); a += np.asarray(g) / 255. / 2 ** k
    return (a - a.min()) / (a.max() - a.min())
pr = Image.new('RGB', (1024, 1024), (128, 128, 128)); d = ImageDraw.Draw(pr); REG = {}
def reg(n, x, y, w, h): REG[n] = (x / 1024, y / 1024, (x + w) / 1024, (y + h) / 1024); return x, y, w, h
def uvr(n): u0, v0, u1, v1 = REG[n]; e = .0012; return [(u0 + e, v1 - e), (u1 - e, v1 - e), (u1 - e, v0 + e), (u0 + e, v0 + e)]
def grime(x, y, w, h, k=.35, seed=1):
    a = np.asarray(pr.crop((x, y, x + w, y + h))).astype(float); n = noise(h, w, 6, seed); g = 1 - k * n[..., None]; g *= 1 - .25 * (np.linspace(0, 1, h) ** 3)[:, None, None]
    pr.paste(Image.fromarray((a * g).clip(0, 255).astype('uint8')), (x, y))
x, y, w, h = reg('neon', 0, 0, 1024, 256); d.rectangle((x, y, x + w, y + h), fill=(9, 12, 22)); g = Image.new('RGB', (w, h)); gd = ImageDraw.Draw(g)
gd.rounded_rectangle((16, 16, w - 16, h - 16), 34, outline=(255, 50, 160), width=7); gd.text((w / 2, 98), 'İNTERNET KAFE', font=font('arialbd.ttf', 118), fill=(60, 215, 255), anchor='mm'); gd.text((w / 2, 196), 'OYUN  •  TURNUVA  •  7/24 AÇIK', font=font('arialbd.ttf', 44), fill=(255, 190, 60), anchor='mm')
gl = np.asarray(g.filter(ImageFilter.GaussianBlur(14))).astype(float) * 1.1 + np.asarray(g.filter(ImageFilter.GaussianBlur(4))).astype(float) * .5 + np.asarray(g).astype(float); pr.paste(Image.fromarray(np.clip(gl + (8, 10, 18), 0, 255).astype('uint8')), (x, y))
x, y, w, h = reg('klima', 0, 256, 320, 232); d.rectangle((x, y, x + w, y + h), fill=(206, 204, 196)); d.ellipse((x + 22, y + 26, x + 202, y + 206), fill=(38, 38, 40))
for r in range(12, 90, 9): d.ellipse((x + 112 - r, y + 116 - r, x + 112 + r, y + 116 + r), outline=(176, 174, 168), width=3)
for t in range(8): d.line((x + 112, y + 116, x + 112 + 90 * math.cos(t * .785), y + 116 + 90 * math.sin(t * .785)), fill=(176, 174, 168), width=3)
for k in range(9): d.rectangle((x + 224, y + 40 + k * 18, x + 300, y + 47 + k * 18), fill=(150, 148, 142))
grime(x, y, w, h, .4, 3)
x, y, w, h = reg('rogar', 320, 256, 232, 232); d.rectangle((x, y, x + w, y + h), fill=(74, 72, 70)); d.ellipse((x + 6, y + 6, x + 226, y + 226), fill=(52, 50, 48), outline=(96, 92, 88), width=8)
for i in range(-5, 6):
    for j in range(-5, 6):
        if i * i + j * j < 27: d.rectangle((x + 116 + i * 18 - 6, y + 116 + j * 18 - 6, x + 116 + i * 18 + 6, y + 116 + j * 18 + 6), fill=(88, 84, 78))
grime(x, y, w, h, .5, 4)
def poster(n, x, y, w, h, bg, a, b, c, fc=(255, 255, 255)):
    reg(n, x, y, w, h); gr = np.linspace(0, 1, h)[:, None, None]; pr.paste(Image.fromarray(np.broadcast_to(np.array(bg) * (1 - gr * .55), (h, w, 3)).astype('uint8')), (x, y))
    d.rectangle((x + 8, y + 8, x + w - 8, y + h - 8), outline=fc, width=3); cx_, cy_, r_ = x + w / 2, y + h * .46, w * .27
    if n == 'afis1':      # gitar
        d.ellipse((cx_ - 42, cy_ + 6, cx_ + 42, cy_ + 82), fill=(230, 160, 70)); d.ellipse((cx_ - 30, cy_ - 34, cx_ + 30, cy_ + 26), fill=(230, 160, 70)); d.ellipse((cx_ - 13, cy_ + 14, cx_ + 13, cy_ + 40), fill=(50, 25, 15)); d.rectangle((cx_ - 5, cy_ - 92, cx_ + 5, cy_ + 20), fill=(70, 35, 20))
    elif n == 'afis2':    # oyun kolu
        d.rounded_rectangle((cx_ - 72, cy_ - 30, cx_ + 72, cy_ + 34), 30, fill=(235, 235, 240)); d.ellipse((cx_ - 82, cy_ - 8, cx_ - 26, cy_ + 66), fill=(235, 235, 240)); d.ellipse((cx_ + 26, cy_ - 8, cx_ + 82, cy_ + 66), fill=(235, 235, 240)); d.rectangle((cx_ - 58, cy_ - 4, cx_ - 26, cy_ + 6), fill=(40, 40, 50)); d.rectangle((cx_ - 47, cy_ - 15, cx_ - 37, cy_ + 17), fill=(40, 40, 50))
        for a_, b_, c_ in ((34, 0, (220, 60, 60)), (56, 0, (60, 180, 90)), (45, -12, (240, 200, 60)), (45, 12, (70, 120, 230))): d.ellipse((cx_ + a_ - 6, cy_ + b_ - 6, cx_ + a_ + 6, cy_ + b_ + 6), fill=c_)
    else:                 # ince belli çay bardağı
        d.ellipse((cx_ - 62, cy_ + 62, cx_ + 62, cy_ + 84), fill=(235, 235, 230)); d.polygon([(cx_ - 36, cy_ - 60), (cx_ + 36, cy_ - 60), (cx_ + 20, cy_), (cx_ + 34, cy_ + 50), (cx_ + 22, cy_ + 72), (cx_ - 22, cy_ + 72), (cx_ - 34, cy_ + 50), (cx_ - 20, cy_)], fill=(235, 240, 235)); d.polygon([(cx_ - 30, cy_ - 42), (cx_ + 30, cy_ - 42), (cx_ + 16, cy_), (cx_ + 29, cy_ + 48), (cx_ + 18, cy_ + 66), (cx_ - 18, cy_ + 66), (cx_ - 29, cy_ + 48), (cx_ - 16, cy_)], fill=(180, 50, 15))
    for t, yy, sz in ((a, .15, .17), (b, .78, .115), (c, .90, .075)):
        f = font('arialbd.ttf', int(w * sz))
        while f.getlength(t) > w * .86: f = font('arialbd.ttf', f.size - 1)
        d.text((x + w / 2, y + h * yy), t, font=f, fill=fc, anchor='mm')
    grime(x, y, w, h, .3, x + y)
poster('afis1', 552, 256, 236, 340, (190, 40, 30), 'KONSER', 'HALK MEYDANI', 'CUMARTESİ 20.00'); poster('afis2', 788, 256, 236, 340, (24, 70, 150), 'TURNUVA', 'ÖDÜL 10.000 TL', 'KAYITLAR BAŞLADI', (255, 230, 120)); poster('afis3', 552, 596, 236, 340, (30, 110, 60), 'ÇAY BAHÇESİ', 'HER GÜN AÇIK', 'SAHİL CADDESİ')
x, y, w, h = reg('levha', 788, 596, 236, 120); d.rounded_rectangle((x, y, x + w - 1, y + h - 1), 12, fill=(22, 60, 140), outline=(240, 240, 240), width=5); d.text((x + w / 2, y + 44), 'KAFE', font=font('arialbd.ttf', 44), fill=(255, 255, 255), anchor='mm'); d.text((x + w / 2, y + 88), 'CADDESİ', font=font('arialbd.ttf', 30), fill=(255, 255, 255), anchor='mm'); grime(x, y, w, h, .2, 6)
x, y, w, h = reg('durak', 788, 716, 236, 236); d.rectangle((x, y, x + w, y + h), fill=(20, 80, 170)); d.rectangle((x + 34, y + 44, x + 202, y + 170), fill=(240, 240, 240)); d.rectangle((x + 48, y + 60, x + 188, y + 112), fill=(40, 60, 90)); d.ellipse((x + 52, y + 150, x + 88, y + 186), fill=(30, 30, 30)); d.ellipse((x + 148, y + 150, x + 184, y + 186), fill=(30, 30, 30)); d.text((x + w / 2, y + 212), 'DURAK', font=font('arialbd.ttf', 30), fill=(255, 255, 255), anchor='mm')
# düz boyalar (metal parçalar için)
SW = dict(koyu=(46, 48, 52), acik=(196, 196, 192), yesil=(44, 74, 48), kirmizi=(168, 34, 28), sari=(208, 150, 30), siyah=(16, 16, 17), cam=(120, 150, 165), kablo=(20, 20, 22))
for i, (k, c) in enumerate(SW.items()): x, y, w, h = reg(k, i % 4 * 138, 488 + i // 4 * 138, 134, 134); d.rectangle((x, y, x + w, y + h), fill=c); grime(x, y, w, h, .28, 20 + i)
# monitör görüntüleri: oyunun kendi sahneleri + arayüz; dolap ve raf: dükkân çiziminden kesit
sc_ = Image.open(SRC + '/oyun.jpg').convert('RGB')
for i in range(4):
    x, y, w, h = reg(f'ekran{i}', i % 2 * 276, 768 + i // 2 * 128, 274, 126); pr.paste(sc_.crop(((i % 2) * 960, i * 444 // 2 * 2 % 1776, (i % 2) * 960 + 960, i * 444 // 2 * 2 % 1776 + 444)).resize((w, h), Image.LANCZOS), (x, y)); cx_, cy_ = x + w // 2, y + h // 2
    if i < 3:
        for a_ in ((-9, 0, -4, 0), (4, 0, 9, 0), (0, -9, 0, -4), (0, 4, 0, 9)): d.line((cx_ + a_[0], cy_ + a_[1], cx_ + a_[2], cy_ + a_[3]), fill=(120, 255, 120), width=2)
        d.rectangle((x + 6, y + h - 16, x + 60, y + h - 8), fill=(60, 200, 90)); d.text((x + w - 8, y + h - 4), ('30', '12', '7')[i], font=font('arialbd.ttf', 20), fill=(255, 255, 255), anchor='rs'); d.rectangle((x + w - 40, y + 5, x + w - 6, y + 32), fill=(20, 40, 30))
    else:
        d.rounded_rectangle((x + 50, y + 16, x + 224, y + 108), 5, fill=(28, 30, 40)); d.text((x + 137, y + 30), 'SKOR TABLOSU', font=font('arialbd.ttf', 13), fill=(255, 200, 80), anchor='mm')
        for q in range(5): d.rectangle((x + 62, y + 44 + q * 12, x + 212, y + 53 + q * 12), fill=(44, 60, 96) if q % 2 else (90, 40, 44))
x, y, w, h = reg('dolap', 554, 956, 230, 66); pr.paste(Image.open(SRC + '/shop_0.png').convert('RGB').crop((36, 150, 160, 400)).resize((66, 230), Image.LANCZOS).rotate(90, expand=True), (x, y))
x, y, w, h = reg('raf', 788, 956, 234, 66); pr.paste(Image.open(SRC + '/shop_0.png').convert('RGB').crop((380, 255, 770, 400)).resize((w, h), Image.LANCZOS), (x, y))
pr.save(A + '/tex/props.jpg', quality=92)
# yaprak kümesi (delikli)
lf = Image.new('RGBA', (1024, 1024), (60, 82, 30, 0)); ld = ImageDraw.Draw(lf)
for tw in range(26):
    a = rng.uniform(0, 2 * math.pi); q = np.array([512., 512.]); dd = np.array([math.cos(a), math.sin(a)])
    for k in range(17):
        q2 = q + dd * 27; r_ = rng.uniform(-.25, .25); dd = np.array([dd[0] * math.cos(r_) - dd[1] * math.sin(r_), dd[0] * math.sin(r_) + dd[1] * math.cos(r_)])
        ld.line((*q, *q2), fill=(70, 54, 34, 255), width=max(2, 8 - k // 3)); q = q2
        for s_ in (-1, 1):
            la = math.atan2(dd[1], dd[0]) + s_ * rng.uniform(.5, 1.3); L_ = rng.uniform(36, 62); W_ = L_ * .27; t = np.linspace(0, 1, 9); e = np.array([math.cos(la), math.sin(la)]); nrm = np.array([-e[1], e[0]]); wd = np.sin(np.pi * t ** .8) * W_
            b = rng.uniform(.62, 1.25); yl = rng.uniform(0, 1) ** 2; c = tuple(int(min(255, v * b)) for v in (72 + 50 * yl, 104 + 22 * yl, 34)); p1 = [tuple(q + e * L_ * u + nrm * v) for u, v in zip(t, wd)]; p2 = [tuple(q + e * L_ * u - nrm * v) for u, v in zip(t, wd)]
            ld.polygon(p1 + p2[::-1], fill=c + (255,)); ld.polygon(p1 + [tuple(q + e * L_), tuple(q)], fill=tuple(int(v * .84) for v in c) + (255,))
a_ = np.asarray(lf).copy(); m_ = a_[..., 3] > 0; a_[~m_, :3] = a_[m_, :3].mean(0); Image.fromarray(a_).resize((512, 512), Image.LANCZOS).save(A + '/tex/leaves.png', optimize=True)

# ================= Binalar (World.building ile aynı liste) =================
BL = [(0, 0, 14, 5, 9, 0), (14, 0, 27, 5, 12, 0), (27, 0, 38, 5, 8, 0), (38, 0, 50, 5, 10, 0), (50, 0, 64, 5, 7, 0), (0, 5, 5, 18, 10, 1), (0, 18, 5, 30, 8, 1), (0, 30, 5, 48, 11, 1), (5, 44, 22, 48, 9, 2), (22, 44, 40, 48, 7, 2), (40, 44, 47, 48, 6, 2)]
SH = [0, 3, 1, 4, 7, 5, 2, 6, 7, 0, 2]
for bi, (x0, z0, x1, z1, H, face) in enumerate(BL):
    a0, a1 = (z0, z1) if face == 1 else (x0, x1)
    if face == 1 and a0 < 5: a0 = 5
    if bi == 0: a0 = 5
    if bi == 7: a1 = 44
    if bi == 4: a1 = 62
    f = z1 if face == 0 else x1 if face == 1 else z0; mid = ((x0 + x1) / 2 if face != 1 else (z0 + z1) / 2)
    if bi == 0: mid = 9.5
    if bi == 7: mid = 37.
    if bi == 4: mid = 56.
    half = min(3.5, (a1 - a0) / 2 - .5); yb = .15 if face != 2 else .03
    # dışa doğru: o; cepheye karşıdan bakınca soldan sağa: t
    P = {0: lambda t, y, o: (mid + t, y, f + o), 1: lambda t, y, o: (f + o, y, mid - t), 2: lambda t, y, o: (mid - t, y, f - o)}[face]
    def fq(tex, t0, y0, t1, y1, o, uv, col=(1, 1, 1), flag=0): quad(tex, P(t0, y0, o), P(t1, y0, o), P(t1, y1, o), P(t0, y1, o), uv, col, flag)
    def fb(tex, t0, y0, t1, y1, o0, o1, uvn=None, col=(1, 1, 1)):
        U = uvr(uvn) if uvn else None
        for q in ([(t0, y0, o1), (t1, y0, o1), (t1, y1, o1), (t0, y1, o1)], [(t0, y0, o0), (t0, y0, o1), (t0, y1, o1), (t0, y1, o0)], [(t1, y0, o1), (t1, y0, o0), (t1, y1, o0), (t1, y1, o1)], [(t0, y1, o1), (t1, y1, o1), (t1, y1, o0), (t0, y1, o0)], [(t0, y0, o0), (t1, y0, o0), (t1, y0, o1), (t0, y0, o1)]): quad(tex, *[P(*c) for c in q], uv=U, col=col)
    s = SH[bi]; u0, v0 = s % 2 / 2, s // 2 * .25; uv = lambda a, b, c, e: [(u0 + a / 2, v0 + (1 - b) * .25), (u0 + c / 2, v0 + (1 - b) * .25), (u0 + c / 2, v0 + (1 - e) * .25), (u0 + a / 2, v0 + (1 - e) * .25)]
    sy = 2.56 / 3.2; e = .0015
    fq('shops', -half, yb, half, yb + 2.56, .03, uv(e, e, 1 - e, sy)); so = .24
    fq('shops', -half, yb + 2.56, half, yb + 3.2, so, uv(e, sy, 1 - e, 1 - e))
    fb(PC, -half, yb + 2.56, half, yb + 3.2, 0, so - .03, col=(.55, .55, .55)); fb(PC, -half - .08, yb + 3.2, half + .08, yb + 3.27, 0, so + .06, col=(.6, .6, .6))
    # tente (bazılarında)
    if bi in (0, 5, 7, 9):
        c1, c2 = {0: ((.55, .06, .05), (.75, .72, .66)), 5: ((.62, .30, .32), (.78, .74, .68)), 7: ((.08, .30, .12), (.76, .74, .66)), 9: ((.55, .06, .05), (.75, .72, .66))}[bi]; n = int(half * 2 / .35); st = 2 * half / n
        for k in range(n):
            t0 = -half + k * st; c = c1 if k % 2 else c2; A_ = [P(t0, yb + 2.16, 1.25), P(t0 + st, yb + 2.16, 1.25), P(t0 + st, yb + 2.60, .25), P(t0, yb + 2.60, .25)]
            quad('plastered_wall_02', *A_, col=np.array(c) * 1.25); quad('plastered_wall_02', P(t0, yb + 1.96, 1.25), P(t0 + st, yb + 1.96, 1.25), P(t0 + st, yb + 2.16, 1.25), P(t0, yb + 2.16, 1.25), col=np.array(c) * 1.15)
    # kat silmesi, klimalar, yağmur borusu, çatı bacası
    L0, L1 = (a0 - mid, a1 - mid) if face == 0 else (mid - a1, mid - a0)
    fb(PC, L0, yb + 3.42, L1, yb + 3.60, 0, .14, col=(.72, .70, .66)); fb(PC, L0, H - .25, L1, H + .05, 0, .22, col=(.70, .68, .65))
    for k in range(int((L1 - L0) / 3.4)):
        if rng.random() < .62:
            t = L0 + 1.4 + k * 3.4 + rng.uniform(-.4, .4); yy = 4.2 + 3.0 * rng.integers(0, max(1, int((H - 4.4) / 3)))
            if yy + .7 < H - .3:
                for q, nm in (((t, t + .84, .02, .34), 'klima'),): fb('props', q[0], yy, q[1], yy + .60, 0, .33, 'acik'); fq('props', q[0], yy, q[1], yy + .60, .335, uvr('klima'))
                fb('props', t + .08, yy - .06, t + .12, yy, 0, .34, 'koyu'); fb('props', t + .72, yy - .06, t + .76, yy, 0, .34, 'koyu')
    for t in (L0 + .28,):
        tube('props', [P(t, yb, .10), P(t, H - .1, .10)], .055, n=8)
        for yy in np.arange(1.5, H - .5, 2.2): fb('props', t - .09, yy, t + .09, yy + .05, 0, .16, 'koyu')
    if bi % 2: cx, cz = (x0 + x1) / 2 + 1.5, (z0 + z1) / 2; box(BR, cx - .4, H + .3, cz - .4, cx + .4, H + 1.9, cz + .4, (.9, .9, .9)); box(PC, cx - .48, H + 1.9, cz - .48, cx + .48, H + 2.02, cz + .48, (.7, .7, .7))
    else:
        cx, cz = (x0 + x1) / 2 - 2, (z0 + z1) / 2; tube('props', [(cx, H + .3, cz), (cx, H + 2.6, cz)], .02, n=5)
        for k in range(6): tube('props', [(cx - .5 + k * .05, H + 1.6 + k * .17, cz), (cx + .5 - k * .05, H + 1.6 + k * .17, cz)], .008, n=4)
    # duvar afişleri
    for k, nm in enumerate(('afis1', 'afis2', 'afis3')):
        t = L1 - 1.2 - k * .72
        if t > half + .5 and (bi + k) % 3 != 1: fq('props', t - .32, yb + 1.0 + .05 * (k % 2), t + .32, yb + 1.92 + .05 * (k % 2), .02 + .002 * k, uvr(nm))

# ================= Kafe tabelaları (ışıklı) =================
quad('props', (19.78, 2.42, 24.4), (19.78, 2.42, 28.4), (19.78, 3.42, 28.4), (19.78, 3.42, 24.4), uvr('neon'), (1.15, 1.15, 1.15), 2); quad('props', (23.9, 2.42, 15.78), (19.9 + .1, 2.42, 15.78), (20.0, 3.42, 15.78), (23.9, 3.42, 15.78), uvr('neon'), (1.15, 1.15, 1.15), 2)
box('props', 19.79, 2.38, 24.36, 19.86, 3.46, 28.44, uv=uvr('siyah')); box('props', 19.96, 2.38, 15.79, 23.94, 3.46, 15.86, uv=uvr('siyah'))
for nm, zz in (('afis2', 21.2), ('afis1', 22.4), ('afis3', 30.2)): quad('props', (19.84, 1.0, zz), (19.84, 1.0, zz + .7), (19.84, 2.0, zz + .7), (19.84, 2.0, zz), uvr(nm))
for nm, xx in (('afis1', 27.), ('afis2', 28.2), ('afis3', 35.)): quad('props', (xx + .7, 1.0, 15.84), (xx, 1.0, 15.84), (xx, 2., 15.84), (xx + .7, 2., 15.84), uvr(nm))
for z_ in (18.2, 30.9): tube('props', [(19.76, .15, z_), (19.76, 3.8, z_)], .05, n=8)

# ================= Bordür, rögar, yol =================
for a in ((5, 7., 62, 7.14), (17, 12.36, 46, 12.5), (16.86, 16, 17., 32), (7., 7.14, 7.14, 44)):
    x0, z0, x1, z1 = a; n = int(max(x1 - x0, z1 - z0) / 1.0)
    for k in range(n):
        q = (x0 + k * (x1 - x0) / n + .008, z0, x0 + (k + 1) * (x1 - x0) / n - .008, z1) if x1 - x0 > z1 - z0 else (x0, z0 + k * (z1 - z0) / n + .008, x1, z0 + (k + 1) * (z1 - z0) / n - .008); c = rng.uniform(.88, 1.06); box(PC, q[0], -.1, q[1], q[2], .165, q[3], (c * 1.0, c * .98, c * .94), 'b')
for x_, z_ in ((13.4, 24.6), (22.6, 10.8), (40.5, 9.9), (9.6, 12.4), (31., 34.6), (45.4, 35.2)):
    y_ = -.012 if z_ < 32 else .038; quad('props', (x_ - .36, y_, z_ + .36), (x_ + .36, y_, z_ + .36), (x_ + .36, y_, z_ - .36), (x_ - .36, y_, z_ - .36), uvr('rogar'))

# ================= Bariyerler (New Jersey kesiti) =================
def jersey(x0, z0, x1, z1):
    ax = x1 - x0 > z1 - z0; L_ = max(x1 - x0, z1 - z0); c = ((x0 + x1) / 2, (z0 + z1) / 2); pf = [(0, .30), (.08, .30), (.30, .17), (.95, .10)]
    Q = (lambda l, w, y: (c[0] + l, y, c[1] + w)) if ax else (lambda l, w, y: (c[0] - w, y, c[1] + l))
    n = max(1, round(L_ / 1.5))
    for k in range(n):
        a, b = -L_ / 2 + k * L_ / n + .012, -L_ / 2 + (k + 1) * L_ / n - .012; g = rng.uniform(.92, 1.08) * np.array([1.05, 1.04, 1.0])
        for (y0, w0), (y1, w1) in zip(pf, pf[1:]):
            quad(PC, Q(a, w0, y0), Q(b, w0, y0), Q(b, w1, y1), Q(a, w1, y1), col=g); quad(PC, Q(b, -w0, y0), Q(a, -w0, y0), Q(a, -w1, y1), Q(b, -w1, y1), col=g)
            quad(PC, Q(b, w0, y0), Q(b, -w0, y0), Q(b, -w1, y1), Q(b, w1, y1), col=g); quad(PC, Q(a, -w0, y0), Q(a, w0, y0), Q(a, w1, y1), Q(a, -w1, y1), col=g)
        quad(PC, Q(a, .10, .95), Q(b, .10, .95), Q(b, -.10, .95), Q(a, -.10, .95), col=g)
        for s_ in (-1, 1):  # reflektör şeridi
            for q in range(3): t = a + (b - a) * (q + .5) / 3; w_ = .137; e_ = [Q(t - .13 * s_, s_ * (w_ + .018), .56), Q(t + .13 * s_, s_ * (w_ + .018), .56), Q(t + .13 * s_, s_ * (w_ + .001), .70), Q(t - .13 * s_, s_ * (w_ + .001), .70)]; quad('props', *e_, uv=uvr('kirmizi' if q % 2 else 'acik'))
for b in ((11.7, 20, 12.3, 23), (11.7, 30, 12.3, 33), (18, 9.5, 21, 10.1), (43, 8.4, 46, 9), (33, 41, 36, 41.6)): jersey(*b)

# ================= Variller, çöp konteynerleri, lambalar, durak =================
for i, (x_, z_) in enumerate(((44, 42.5), (44.7, 43.1), (43.4, 43.2), (55, 33.5), (55.7, 34.1), (60.5, 18.5), (61, 19.3))):
    c = [(.35, .50, .85), (.85, .45, .32), (.7, .7, .7), (.38, .58, .40), (.85, .66, .30)][i % 5]; R = .29
    lathe(RU, x_, z_, [(.03, R), (.05, R + .012), (.08, R), (.30, R), (.315, R + .014), (.33, R), (.58, R), (.595, R + .014), (.61, R), (.86, R), (.88, R + .012), (.90, R + .004), (.90, R - .02), (.875, R - .03)], c, 18)
def dumpster(x, z, alongZ):
    Q = (lambda l, w, y: (x + w, y, z - l)) if alongZ else (lambda l, w, y: (x + l, y, z + w)); g = (.34, .56, .38)
    def pr_(l0, l1, wb, wt, y0, y1, c, tex=RU):
        quad(tex, Q(l0, wb, y0), Q(l1, wb, y0), Q(l1, wt, y1), Q(l0, wt, y1), col=c); quad(tex, Q(l1, -wb, y0), Q(l0, -wb, y0), Q(l0, -wt, y1), Q(l1, -wt, y1), col=c)
        quad(tex, Q(l1, wb, y0), Q(l1, -wb, y0), Q(l1, -wt, y1), Q(l1, wt, y1), col=c); quad(tex, Q(l0, -wb, y0), Q(l0, wb, y0), Q(l0, wt, y1), Q(l0, -wt, y1), col=c)
    pr_(-.96, .96, .56, .68, .16, 1.14, g)
    for l in (-.7, -.25, .25, .7): pr_(l - .035, l + .035, .60, .72, .20, 1.12, np.array(g) * .85)
    pr_(-1., 1., .72, .72, 1.12, 1.20, np.array(g) * .75)
    for s in (-1, 1): quad('props', Q(s * .5 - .47, .70, 1.21), Q(s * .5 + .47, .70, 1.21), Q(s * .5 + .47, -.70, 1.40), Q(s * .5 - .47, -.70, 1.40), uv=uvr('yesil')); quad('props', Q(s * .5 - .47, .70, 1.17), Q(s * .5 + .47, .70, 1.17), Q(s * .5 + .47, .70, 1.21), Q(s * .5 - .47, .70, 1.21), uv=uvr('yesil'))
    for s in (-1, 1): quad('props', Q(s, s * .70, 1.2), Q(s, -s * .70, 1.2), Q(s, -s * .70, 1.40 if s > 0 else 1.2), Q(s, s * .70, 1.2 if s > 0 else 1.40), uv=uvr('yesil'))
    for l in (-.8, .8):
        for w in (-.42, .42): p0 = Q(l, w - .03, .09); p1 = Q(l, w + .03, .09); tube('props', [p0, p1], .085, n=10)
for q in ((45.5, 21, True), (45.5, 27.5, True), (42.2, 33.6, False)): dumpster(*q)
LAMPS = [(x_, 6.3, (0, 1)) for x_ in (10, 22, 34, 46, 58)] + [(x_, 15.6, (0, -1)) for x_ in (24, 40)] + [(5.7, z_, (1, 0)) for z_ in (14, 26, 38)] + [(17.7, 28, (-1, 0))]
def ucol(n): return tuple(np.array(SW[n]) / 255.)
for x_, z_, (dx, dz) in LAMPS:
    lathe(PC, x_, z_, [(.0, .15), (.45, .13), (.50, .075), (5.2, .045)], (.34, .36, .38), 10)
    tube(PC, [(x_, 5.1, z_), (x_ + dx * .25, 5.5, z_ + dz * .25), (x_ + dx * .7, 5.68, z_ + dz * .7), (x_ + dx * 1.3, 5.72, z_ + dz * 1.3)], .035, (.34, .36, .38), 6)
    hx, hz = x_ + dx * 1.5, z_ + dz * 1.5; w_, l_ = (.30, .12) if dx else (.12, .30); box(PC, hx - w_, 5.66, hz - l_, hx + w_, 5.78, hz + l_, (.40, .42, .44)); quad('props', (hx - w_ + .03, 5.655, hz - l_ + .03), (hx + w_ - .03, 5.655, hz - l_ + .03), (hx + w_ - .03, 5.655, hz + l_ - .03), (hx - w_ + .03, 5.655, hz + l_ - .03), uv=uvr('acik'), col=(1.2, 1.2, 1.1))
def wire(a, b, sag=.5): a, b = np.array(a, float), np.array(b, float); tube('props', [a + (b - a) * t - np.array([0, sag * 4 * t * (1 - t), 0]) for t in np.linspace(0, 1, 9)], .011, n=3)
for i in range(4): wire((10 + 12 * i, 5.15, 6.3), (22 + 12 * i, 5.15, 6.3), .45)
for a, b in (((5.7, 5.15, 14), (5.7, 5.15, 26)), ((5.7, 5.15, 26), (5.7, 5.15, 38)), ((24, 5.15, 15.6), (40, 5.15, 15.6)), ((10, 5.15, 6.3), (5.7, 5.15, 14)), ((22, 5.15, 6.3), (24, 5.15, 15.6)), ((34, 5.15, 6.3), (40, 5.15, 15.6))): wire(a, b, .5)
# durak: kavisli çatı, direkler, bank, afiş panosu
for x_ in (27.05, 30.45):
    for z_ in (15.53,): tube(PC, [(x_, .15, z_), (x_, 2.45, z_)], .045, (.38, .40, .42), 8)
arc = [(15.72, 2.36), (15.5, 2.46), (15.1, 2.53), (14.6, 2.54), (14.2, 2.50)]
for (z0, y0), (z1, y1) in zip(arc, arc[1:]): quad('props', (26.85, y0, z0), (30.65, y0, z0), (30.65, y1, z1), (26.85, y1, z1), uv=uvr('koyu')); quad('props', (26.85, y1 - .05, z1), (30.65, y1 - .05, z1), (30.65, y0 - .05, z0), (26.85, y0 - .05, z0), uv=uvr('acik'))
box('props', 26.85, 2.42, 14.17, 30.65, 2.56, 14.22, uv=uvr('kirmizi'))
for k in range(4): box(PL, 27.5, .56, 15.08 + k * .1, 30., .60, 15.16 + k * .1, (.95, .85, .75))
for x_ in (27.7, 28.75, 29.8): box('props', x_ - .03, .15, 15.12, x_ + .03, .56, 15.42, uv=uvr('koyu'))
quad('props', (30.52, .5, 15.3), (30.52, .5, 14.4), (30.52, 2.1, 14.4), (30.52, 2.1, 15.3), uvr('afis2')); quad('props', (30.42, .5, 14.4), (30.42, .5, 15.3), (30.42, 2.1, 15.3), (30.42, 2.1, 14.4), uvr('afis3')); box('props', 30.43, .42, 14.34, 30.51, 2.18, 15.36, uv=uvr('koyu'))
tube(PC, [(26.3, .15, 14.0), (26.3, 2.9, 14.0)], .035, (.5, .5, .52), 8); quad('props', (26.55, 2.35, 13.96), (26.05, 2.35, 13.96), (26.05, 2.85, 13.96), (26.55, 2.85, 13.96), uvr('durak')); quad('props', (26.05, 2.35, 14.04), (26.55, 2.35, 14.04), (26.55, 2.85, 14.04), (26.05, 2.85, 14.04), uvr('durak'))
for x_, z_ in ((16.6, 6.6), (6.4, 33.8)): tube(PC, [(x_, .15, z_), (x_, 2.8, z_)], .03, (.5, .5, .52), 8); quad('props', (x_ - .42, 2.4, z_ + .035), (x_ + .42, 2.4, z_ + .035), (x_ + .42, 2.83, z_ + .035), (x_ - .42, 2.83, z_ + .035), uvr('levha')); quad('props', (x_ + .42, 2.4, z_ - .035), (x_ - .42, 2.4, z_ - .035), (x_ - .42, 2.83, z_ - .035), (x_ + .42, 2.83, z_ - .035), uvr('levha'))

# ================= Ağaçlar ve çalılar =================
def leafs(c, r, n, size, col=(1, 1, 1)):
    c = np.asarray(c, float)
    for _ in range(n):
        v = rng.normal(size=3); v /= np.linalg.norm(v); p = c + v * np.asarray(r) * rng.uniform(.55, 1.) ; nn = v + rng.normal(size=3) * .55; nn /= np.linalg.norm(nn); a = np.cross(nn, rng.normal(size=3)); a /= np.linalg.norm(a); b = np.cross(nn, a); s = size * rng.uniform(.75, 1.2)
        out = v * .75 + np.array([0, .45, 0]); out /= np.linalg.norm(out); dk = .62 + .38 * np.clip((p[1] - c[1]) / (r[1] if np.ndim(r) else r) * .5 + .6, 0, 1); q = [p - a * s - b * s, p + a * s - b * s, p + a * s + b * s, p - a * s + b * s]
        quad('leaves', *q, uv=[(0, 1), (1, 1), (1, 0), (0, 0)], col=np.array(col) * dk * rng.uniform(.88, 1.12), flag=1, n=out)
def tree(x, z, y0, h, spread, n=95, col=(1, 1, 1)):
    bark = (.62, .52, .44); top = np.array([x + rng.uniform(-.2, .2), y0 + h * .56, z + rng.uniform(-.2, .2)]); mid = np.array([x, y0, z]) * .5 + top * .5 + np.array([rng.uniform(-.1, .1), 0, rng.uniform(-.1, .1)])
    tube(PL, [(x, y0 - .05, z), (x, y0 + .25, z), mid, top], .15, bark, 9, .085); cc = top + np.array([0, h * .18, 0])
    for k in range(6):
        a = k * 1.05 + rng.uniform(-.3, .3); e = top + np.array([math.cos(a) * spread * .62, h * rng.uniform(.10, .30), math.sin(a) * spread * .62]); s = top - np.array([0, h * rng.uniform(.02, .16), 0]); tube(PL, [s, (s + e) / 2 + np.array([0, .12, 0]), e], .05, bark, 5, .018); leafs(e, (spread * .52, h * .17, spread * .52), n // 9, .52, col)
    leafs(cc, (spread * .85, h * .26, spread * .85), n // 3, .60, col)
for x_, z_, h_, s_ in ((16., 6.05, 5.6, 1.5), (28., 6.05, 5.2, 1.4), (40., 6.05, 5.9, 1.6), (52., 6.05, 5.1, 1.4), (6., 20., 5.5, 1.5), (6., 32., 5.8, 1.6)):
    tree(x_, z_, .15, h_, s_, 100, (rng.uniform(.9, 1.1), 1., rng.uniform(.85, 1.1)))
    for q in ((-.45, -.45, .45, -.39), (-.45, .39, .45, .45), (-.45, -.39, -.39, .39), (.39, -.39, .45, .39)): box('props', x_ + q[0], .15, z_ + q[1], x_ + q[2], .20, z_ + q[3], uv=uvr('koyu'))
    quad('asphalt_02', (x_ - .39, .165, z_ + .39), (x_ + .39, .165, z_ + .39), (x_ + .39, .165, z_ - .39), (x_ - .39, .165, z_ - .39), col=(.55, .42, .30))
for x_ in (33., 36.5):
    quad('asphalt_02', (x_ + .08, .72, 13.82), (x_ + 1.12, .72, 13.82), (x_ + 1.12, .72, 13.08), (x_ + .08, .72, 13.08), col=(.5, .38, .27))
    for a in ((0, 13., 1.2, 13.08), (0, 13.82, 1.2, 13.9), (0, 13., .08, 13.9), (1.12, 13., 1.2, 13.9)): box(PC, x_ + a[0], .70, a[1], x_ + a[2], .80, a[3], (1.05, 1.04, 1.))
    for q in range(3): leafs((x_ + .25 + q * .35, 1.0, 13.45), (.30, .28, .32), 16, .24, (.9, 1.05, .9))

# ================= Sandık çerçeveleri, konteyner ayrıntıları =================
def frame(x0, y0, z0, x1, y1, z1, w=.09, o=.014, c=(1.12, 1.0, .86)):
    X, Y, Z = (x0, x1), (y0, y1), (z0, z1)
    for y in (0, 1):
        ya, yb = (Y[0] + .002, Y[0] + w) if y == 0 else (Y[1] - w, Y[1] + .006)
        for z, s in ((z0, -1), (z1, 1)): box(PL, x0 - o, ya, min(z, z + s * o), x1 + o, yb, max(z, z + s * o), c)
        for x, s in ((x0, -1), (x1, 1)): box(PL, min(x, x + s * o), ya, z0 - o, max(x, x + s * o), yb, z1 + o, c)
    for x in (x0 - o, x1 + o - w):
        for z, s in ((z0, -1), (z1, 1)): box(PL, x, y0 + w, min(z, z + s * o), x + w, y1 - w, max(z, z + s * o), c)
    for z in (z0 - o, z1 + o - w):
        for x, s in ((x0, -1), (x1, 1)): box(PL, min(x, x + s * o), y0 + w, z, max(x, x + s * o), y1 - w, z + w, c)
for x_, z_, s_, k_ in ((44.3, 30.2, .9, 2), (36, 33.2, 1, 2), (37.1, 33.3, .8, 1), (20, 41.5, 1.1, 2), (21.3, 42.2, .9, 1), (15, 40.5, 1, 1), (55.5, 11.8, 1, 2), (48.5, 16, 1.2, 2), (49.8, 16.2, 1, 1), (48.3, 36.5, 1.2, 2), (60, 26, 1.2, 3), (59.6, 28.5, 1, 2)):
    for k in range(k_): o_ = .08 if k % 2 else 0; frame(x_ + o_, k * s_, z_ - o_, x_ + s_ + o_, (k + 1) * s_, z_ + s_ - o_)
for (x0, z0, x1, z1, y0, c) in ((48.5, 7.6, 54.6, 10, 0, (.42, .20, .16)), (48.5, 7.6, 54.6, 10, 2.6, (.18, .27, .38)), (57.5, 7.5, 59.9, 13.6, 0, (.18, .34, .24)), (50, 11.5, 53, 13.4, 0, (.44, .38, .20))):
    for x_ in (x0, x1):
        for z_ in (z0, z1): box(RU, x_ - .07, y0, z_ - .07, x_ + .07, y0 + 2.62, z_ + .07, c)
    lx = x1 - x0 > z1 - z0
    for y_ in (y0 + .02, y0 + 2.48):
        if lx: [box(RU, x0, y_, z_ - .05, x1, y_ + .12, z_ + .05, c) for z_ in (z0, z1)]
        else: [box(RU, x_ - .05, y_, z0, x_ + .05, y_ + .12, z1, c) for x_ in (x0, x1)]
    for t in (.18, .38, .62, .82):   # kapı kolları
        if lx: z_ = z0 + (z1 - z0) * t; tube('props', [(x0 - .05, y0 + .1, z_), (x0 - .05, y0 + 2.5, z_)], .02, n=6)
        else: x_ = x0 + (x1 - x0) * t; tube('props', [(x_, y0 + .1, z1 + .05), (x_, y0 + 2.5, z1 + .05)], .02, n=6)
# Depo: dış duvar dikmeleri, saçak, tavan kirişleri
for z_ in np.arange(14.6, 40, 3.0):
    if not 23.7 < z_ < 29.8: box(RU, 46.88, 0, z_ - .08, 47.0, 7, z_ + .08, (.7, .72, .75))
for z_ in np.arange(15.5, 39.5, 3.0):
    box('props', 47.3, 6.55, z_ - .05, 62, 6.70, z_ + .05, uv=uvr('koyu')); tube('props', [(47.4, 6.0, z_), (50.2, 6.6, z_)], .03, n=5); tube('props', [(61.9, 6.0, z_), (59.2, 6.6, z_)], .03, n=5)
box('props', 46.85, 4.42, 23.9, 47.32, 4.54, 29.6, uv=uvr('sari'))
# Doğu duvarının üstü: pencere bandı (güneş içeri girer)
for y0, y1 in ((4., 4.7), (6.3, 7.)): box(IR, 61.92, y0, 14.2, 62.06, y1, 39.8, (.75, .77, .8))
for z_ in np.arange(14.3, 39.9, 1.7): box('props', 61.95, 4.7, z_ - .04, 62.03, 6.3, z_ + .04, uv=uvr('koyu'))
box('props', 61.95, 5.47, 14.2, 62.03, 5.53, 39.8, uv=uvr('koyu'))
# Forklift (çatallar kuzeye bakar)
def wheel(x, z, r, w):
    t = np.linspace(0, 2 * np.pi, 19)
    for a, b in zip(t, t[1:]):
        p = lambda q, rr, s: (x + s * w / 2, r + rr * math.sin(q), z + rr * math.cos(q))
        quad('props', p(a, r, -1), p(b, r, -1), p(b, r, 1), p(a, r, 1), uvr('siyah'), n=(0, math.sin((a + b) / 2), math.cos((a + b) / 2)))
        for s in (-1, 1): tri('props', [p(0, 0, s), p(a, r, s), p(b, r, s)], np.tile((s, 0, 0), (3, 1)), [uvr('siyah')[i] for i in (0, 1, 2)]); tri('props', [p(0, 0, s * 1.03), p(a, r * .55, s * 1.03), p(b, r * .55, s * 1.03)], np.tile((s, 0, 0), (3, 1)), [uvr('sari')[i] for i in (0, 1, 2)])
Y, K_ = uvr('sari'), uvr('koyu')
box('props', 53.62, .28, 25.55, 55.18, .62, 27.2, uv=Y); box('props', 53.56, .26, 27.1, 55.24, 1.18, 28., uv=Y); box('props', 53.66, 1.18, 27.15, 55.14, 1.30, 27.9, uv=K_); box('props', 53.7, .62, 25.6, 55.1, 1.0, 25.85, uv=Y); box('props', 53.95, .62, 26.35, 54.85, .95, 27.1, uv=K_)
box('props', 54.1, .95, 26.4, 54.7, 1.05, 26.95, uv=uvr('siyah')); box('props', 54.1, 1.05, 26.88, 54.7, 1.55, 27.02, uv=uvr('siyah')); tube('props', [(54.4, .95, 25.8), (54.4, 1.28, 26.05)], .025, n=6); box('props', 54.22, 1.28, 25.92, 54.58, 1.31, 26.22, uv=uvr('siyah'))
for x_ in (53.72, 55.08): tube('props', [(x_, .95, 25.72), (x_, 2.25, 26.0)], .035, n=6); tube('props', [(x_, 1.25, 27.75), (x_, 2.25, 27.5)], .035, n=6)
for q in range(7): z_ = 26.0 + q * .25; box('props', 53.7, 2.24, z_ - .025, 55.1, 2.28, z_ + .025, uv=K_)
for x_ in (53.7, 55.1): box('props', x_ - .03, 2.22, 25.95, x_ + .03, 2.30, 27.55, uv=K_)
for x_ in (53.72, 54.98): wheel(x_, 25.95, .27, .2); wheel(x_ , 27.45, .23, .18)
for x_ in (53.95, 54.75): box('props', x_, .05, 25.33, x_ + .10, 2.6, 25.47, uv=K_)
for y_ in (.5, 1.5, 2.5): box('props', 53.95, y_, 25.36, 54.85, y_ + .08, 25.44, uv=K_)
box('props', 53.75, .12, 25.24, 55.05, .52, 25.31, uv=K_)
for x_ in (53.85, 54.8): box('props', x_, .06, 24.25, x_ + .13, .11, 25.28, uv=uvr('acik'))
# Bilardo masası: ahşap gövde, bantlar, cepler ve toplar (kumaş üst World.kt'deki kutu)
w_ = (.75, .50, .34)
box(PL, 38.27, .0, 21.17, 40.53, .80, 22.63, w_, 'tb')
for q in ((38.22, 21.12, 40.58, 21.24), (38.22, 22.56, 40.58, 22.68), (38.22, 21.24, 38.34, 22.56), (40.46, 21.24, 40.58, 22.56)): box(PL, q[0], .76, q[1], q[2], .915, q[3], w_)
for x_ in (38.36, 39.4, 40.44):
    for z_ in (21.27, 22.53): lathe('props', x_, z_, [(.85, .062), (.856, .06)], n=12)
for i, (x_, z_) in enumerate([(39.9 + r * .055, 21.9 + (c - r / 2) * .062) for r in range(4) for c in range(r + 1)] + [(38.8, 21.95)]): lathe('props', x_, z_, [(.852, .008), (.862, .022), (.88, .029), (.898, .022), (.908, .006)], n=8); L_ = PARTS[('props', 0)]; k_ = REG[('kirmizi', 'sari', 'yesil')[i % 3] if i < 10 else 'acik']; [q.__setitem__((slice(None), slice(6, 8)), ((k_[0] + k_[2]) / 2, (k_[1] + k_[3]) / 2)) for q in L_[-(4 * 8 + 8):]]
# Duvar üstü tel (doğu ve güney sınırı)
for a, b in (((62.1, 5), (62.1, 44)), ((47, 44.1), (62, 44.1))):
    n = int(max(abs(b[0] - a[0]), abs(b[1] - a[1])) / 3)
    for k in range(n + 1): x_, z_ = a[0] + (b[0] - a[0]) * k / n, a[1] + (b[1] - a[1]) * k / n; tube('props', [(x_, 4, z_), (x_, 4.7, z_)], .02, n=4)
    for y_ in (4.25, 4.45, 4.65): tube('props', [(a[0], y_, a[1]), (b[0], y_, b[1])], .007, n=3)

# ================= Kafenin içi: ekran görüntüleri ve oyuncu koltukları (kutular veri/harita_kutulari.txt) =================
import os
BX = [list(map(float, l.split())) for l in open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'veri', 'harita_kutulari.txt')) if len(l.split()) == 9 and l[0] != 'T']
k = 0
for b in BX:
    x0, y0, z0, x1, y1, z1, c, m = b[:8]
    if m != 4 or y1 - y0 < .2: continue
    al = z1 - z0 < x1 - x0; L_ = (x1 - x0) if al else (z1 - z0); dolap = abs(L_ - 1.) < .02 and y1 - y0 > 1.5; raf = L_ > 2.5 and y1 - y0 < .5; U = uvr(f'ekran{(k * 7 // 3) % 4}'); k += 1
    if raf: U = uvr('raf')
    if dolap: u0, v0, u1, v1 = REG['dolap']; U = [(u0, v0 + .001), (u0, v1 - .001), (u1, v1 - .001), (u1, v0 + .001)]
    g = (.8, .8, .8) if raf or dolap else (1.05, 1.05, 1.05); e = .003
    if al:
        quad('props', (x0, y0, z1 + e), (x1, y0, z1 + e), (x1, y1, z1 + e), (x0, y1, z1 + e), U, g, 2); quad('props', (x1, y0, z0 - e), (x0, y0, z0 - e), (x0, y1, z0 - e), (x1, y1, z0 - e), U, g, 2)
    else:
        quad('props', (x1 + e, y0, z1), (x1 + e, y0, z0), (x1 + e, y1, z0), (x1 + e, y1, z1), U, g, 2); quad('props', (x0 - e, y0, z0), (x0 - e, y0, z1), (x0 - e, y1, z1), (x0 - e, y1, z0), U, g, 2)
for i, b in enumerate(BX):
    x0, y0, z0, x1, y1, z1 = b[:6]
    if not (abs(y0 - .42) < .01 and abs(y1 - .5) < .01 and abs(x1 - x0 - .52) < .02 and abs(z1 - z0 - .52) < .02): continue
    q = BX[i + 1]; cx, cz = (x0 + x1) / 2, (z0 + z1) / 2; dx, dz = np.sign(round((q[0] + q[3]) / 2 - cx, 2)), np.sign(round((q[2] + q[5]) / 2 - cz, 2)); red = int(b[6]) >> 16 > 100
    def bx(a0, y_0, w0, a1, y_1, w1, sw):   # a: yana, w: geriye doğru
        P_ = [(cx + (a if dz else w * dx), cz + (w * dz if dz else a)) for a, w in ((a0, w0), (a1, w1))]; box('props', min(P_[0][0], P_[1][0]), y_0, min(P_[0][1], P_[1][1]), max(P_[0][0], P_[1][0]), y_1, max(P_[0][1], P_[1][1]), uv=uvr(sw))
    dk = 'siyah'; ac = 'kirmizi' if red else 'koyu'
    for s_ in (-1, 1):
        bx(s_ * .20, .46, -.25, s_ * .275, .55, .24, dk); bx(s_ * .18, .52, .19, s_ * .265, 1.12, .32, dk)           # yan destekler
        bx(s_ * .28, .66, -.12, s_ * .345, .70, .16, dk); bx(s_ * .30, .46, .0, s_ * .325, .66, .05, 'koyu')           # kolçaklar
    bx(-.13, .56, .185, .13, .70, .225, dk); bx(-.11, 1.12, .19, .11, 1.32, .31, ac); bx(-.12, 1.16, .175, .12, 1.27, .2, dk)
    for a_ in range(5):
        t = a_ * 1.2566; tube('props', [(cx, .12, cz), (cx + .30 * math.cos(t), .07, cz + .30 * math.sin(t))], .022, n=5); lathe('props', cx + .30 * math.cos(t), cz + .30 * math.sin(t), [(.0, .028), (.055, .028)], n=6, cap=False)
with open(A + '/models/city.bin', 'wb') as f:
    f.write(b'CTY1' + struct.pack('<i', len(PARTS))); tot = 0
    for (t, fl), L in PARTS.items():
        V = np.vstack(L).astype('<f4'); b = t.encode(); f.write(struct.pack('<i', len(b)) + b + struct.pack('<ii', fl, len(V)) + V.tobytes()); tot += len(V) // 3; print(t, fl, len(V) // 3)
    print('CITY tris', tot, 'bytes', f.tell())
