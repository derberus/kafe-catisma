# Dürbüne göz dayayınca görünen modeller (goz1..goz5: 2x 3x 4x 6x 8x), kendi tasarımımız: kauçuk göz halkası, yazılı iç bilezik,
# gövde, tırtıllı ayar kuleleri, ray kelepçeleri. Camın yeri boştur: içini Renderer.kt yakınlaştırılmış görüntüyle doldurur.
# Yerel ölçü durbunN ile aynı: (0,0,0) silahın rayı, -z namlu. Cam yarıçapı CAM, yüksekliği ve göz yanı Renderer.kt GOZ ile aynı olmalı.
# Kullanım: python -P build_goz.py <assets>
import sys, struct, math, numpy as np
from PIL import Image, ImageDraw, ImageFont, ImageFilter
A = sys.argv[1]; PI = math.pi; W = 1024
KAUCUK, SIYAH, KENAR, KOYU, BEYAZ, TURUNCU, KUM, GRI = range(8)
RENK = [(21, 22, 24), (31, 33, 36), (74, 78, 84), (11, 12, 13), (225, 225, 222), (214, 96, 26), (104, 94, 74), (47, 50, 54)]
def doku(yazi):
    im = Image.new('RGB', (W, W), (16, 17, 19)); d = ImageDraw.Draw(im); g = np.random.default_rng(4)
    for i, c in enumerate(RENK): d.rectangle((i % 4 * 256, i // 4 * 256, i % 4 * 256 + 255, i // 4 * 256 + 255), fill=c)
    a = np.asarray(im, float); n = g.normal(0, 1, (W, W)); ince = np.asarray(Image.fromarray((n * 40 + 128).clip(0, 255).astype('u1')).filter(ImageFilter.GaussianBlur(1.1)), float) - 128
    a = a * (1 + ince[..., None] / 60); im = Image.fromarray(a.clip(0, 255).astype('u1')); d = ImageDraw.Draw(im); F = ImageFont.truetype('C:/Windows/Fonts/bahnschrift.ttf', 40)
    # iki yarım halka: 512..575 üst yarı, 576..639 alt yarı
    for y, s in ((512, yazi[0]), (576, yazi[1])):
        x = (W - d.textlength(s, font=F)) / 2; d.text((x, y + 9), s, font=F, fill=(188, 190, 188))
    # kule yanı: çizgili cetvel ve sayılar
    F2 = ImageFont.truetype('C:/Windows/Fonts/bahnschrift.ttf', 44); d.rectangle((0, 640, W, 767), fill=(26, 27, 30))
    for i in range(64): d.rectangle((i * 16 + 6, 640 + (56 if i % 4 else 34), i * 16 + 9, 716), fill=(200, 200, 196))
    for i in range(16): d.text((i * 64 + 4, 718), str(i % 10), font=F2, fill=(214, 214, 208))
    # kule tepesi: ok ve yazı
    d.rectangle((0, 768, 255, 1023), fill=(33, 35, 38)); d.ellipse((28, 796, 228, 996), outline=(70, 73, 78), width=7); d.polygon([(128, 812), (108, 850), (148, 850)], fill=(205, 205, 200)); F3 = ImageFont.truetype('C:/Windows/Fonts/bahnschrift.ttf', 50); t = 'N-OP'; d.text((128 - d.textlength(t, font=F3) / 2, 872), t, font=F3, fill=(205, 205, 200))
    return im
class G:
    def __init__(s): s.T = []
    def uv(s, m): return ((m % 4 * 256 + 128) / W, (m // 4 * 256 + 128) / W)
    def uc(s, p, n, t): s.T.extend((*map(float, q), *map(float, k), *u) for q, k, u in zip(p, n, t))
    def mt(s, m, q): u, v = s.uv(m); return [(u + (x * 9 % 1 - .5) * .2, v + (y * 9 % 1 - .5) * .2) for x, y in q]   # hücre içinde dolaşır: pürüz görünür
    def dort(s, a, b, c, d, dis, m, t=None):
        a, b, c, d = (np.asarray(q, float) for q in (a, b, c, d)); n = np.cross(b - a, c - a); n = n / (np.linalg.norm(n) + 1e-12); t = t or [s.uv(m)] * 4
        if n @ np.asarray(dis, float) < 0: b, d = d, b; n = -n; t = [t[0], t[3], t[2], t[1]]
        s.uc((a, b, c), (n,) * 3, (t[0], t[1], t[2])); s.uc((a, c, d), (n,) * 3, (t[0], t[2], t[3]))
    def kutu(s, x0, y0, z0, x1, y1, z1, m, p=.0008):
        """Kenarları pahlı kutu (pah çizgisi açık renkte parlar)."""
        X, Y, Z = (x0, x1), (y0, y1), (z0, z1)
        for e in range(3):
            L = [X, Y, Z]; u, v = (e + 1) % 3, (e + 2) % 3
            for k in (0, 1):
                q = []
                for i, j in ((0, 0), (1, 0), (1, 1), (0, 1)): c = [0, 0, 0]; c[e] = L[e][k]; c[u] = L[u][i] + (p if i == 0 else -p); c[v] = L[v][j] + (p if j == 0 else -p); q.append(c)
                n = [0, 0, 0]; n[e] = 1 if k else -1; s.dort(*q, n, m)
        for e in range(3):
            u, v = (e + 1) % 3, (e + 2) % 3; L = [X, Y, Z]
            for i in (0, 1):
                for j in (0, 1):
                    si, sj = (1 if i else -1), (1 if j else -1); q = []
                    for w, uk in ((0, 0), (1, 0), (1, 1), (0, 1)): c = [0, 0, 0]; c[e] = L[e][w] + (p if w == 0 else -p); c[u] = L[u][i] - (si * p if uk else 0); c[v] = L[v][j] - (0 if uk else sj * p); q.append(c)
                    n = [0, 0, 0]; n[u] = si; n[v] = sj; s.dort(*q, n, KENAR if m in (SIYAH, GRI) else m)
    def torna(s, prof, m, yon='z', c=(0, 0, 0), n=72, tir=0, doku=None):
        """prof: (yer, yarıçap[, malzeme]). tir: yan yüzdeki tırtıl derinliği. doku(a0, a1, i): o dilimin uv'leri."""
        def P(t, r, a): u, v = math.cos(a) * r, math.sin(a) * r; return np.array({'z': (u, v, t), 'y': (v, t, u), 'x': (t, u, v)}[yon]) + c
        for no, (p, q) in enumerate(zip(prof, prof[1:])):
            dz, dr = q[0] - p[0], q[1] - p[1]; l = math.hypot(dz, dr)
            if l < 1e-9: continue
            mm = q[2] if len(q) > 2 else m; yan = abs(dz) > abs(dr) and tir
            for i in range(n):
                a, b = 2 * PI * i / n, 2 * PI * (i + 1) / n; k = 1 - (tir if yan and i % 2 else 0)
                N = (lambda w: (P(-dr / l, dz / l, w) - c)) if not yan else (lambda w, o=(a + b) / 2: (P(0, 1, o) - c))
                A0, A1, B0, B1 = P(p[0], p[1] * k, a), P(q[0], q[1] * k, a), P(p[0], p[1] * k, b), P(q[0], q[1] * k, b)
                na, nb = N(a), N(b)
                if yan and i % 2:   # tırtılın yan duvarları: aradan arkası görünmez
                    for w, sg in ((a, 1), (b, -1)): s.dort(P(p[0], p[1] * k, w), P(q[0], q[1] * k, w), P(q[0], q[1], w), P(p[0], p[1], w), (P(0, 1, w + sg * PI / 2) - c), KOYU)
                t = doku(no, i, n) if doku and doku(no, i, n) else [s.uv(mm)] * 4   # A0 A1 B1 B0
                if not (doku and doku(no, i, n)): t = s.mt(mm, ((i / 7, p[0] * 60), (i / 7, q[0] * 60 + q[1] * 60), (i / 7 + .05, q[0] * 60 + q[1] * 60), (i / 7 + .05, p[0] * 60)))
                for tri, nr, tt in (((A0, A1, B1), (na, na, nb), (t[0], t[1], t[2])), ((A0, B1, B0), (na, nb, nb), (t[0], t[2], t[3]))):
                    f = np.cross(tri[1] - tri[0], tri[2] - tri[0])
                    if np.linalg.norm(f) < 1e-14: continue
                    if f @ sum(nr) < 0: tri = (tri[0], tri[2], tri[1]); nr = (nr[0], nr[2], nr[1]); tt = (tt[0], tt[2], tt[1])
                    s.uc(tri, nr, tt)
    def kule(s, yon, isaret, c, r, h, cap=True):
        """Ayar kulesi: taban, cetvelli bilezik, tırtıllı başlık, yazılı tepe. isaret: eksendeki yön."""
        i = isaret; R = r * 1.12
        def cet(no, k, n): u0, u1 = k / n * 1., (k + 1) / n * 1.; return [(u0, .748), (u0, .626), (u1, .626), (u1, .748)] if no == 1 else None
        s.torna([(0, R), (i * h * .22, R, SIYAH), (i * h * .22, r, KENAR), (i * h * .30, r, KENAR)], SIYAH, yon, c, 40)
        s.torna([(i * h * .30, r), (i * h * .305, r), (i * h * .56, r, GRI), (i * h * .56, r * 1.10, KENAR)], GRI, yon, c, 48, doku=cet)
        s.torna([(i * h * .56, r * 1.10), (i * h * .95, r * 1.10, SIYAH)], SIYAH, yon, c, 56, tir=.075); s.torna([(i * h * .95, r * 1.10), (i * h, r * 1.0, KENAR)], KENAR, yon, c, 56)
        # tepe
        n = 40; e = {'y': 1, 'x': 0}[yon]
        for k in range(n):
            a, b = 2 * PI * k / n, 2 * PI * (k + 1) / n; q = []
            for w, rr in ((0, 0), (a, r), (b, r)): u, v = math.cos(w) * rr, math.sin(w) * rr; q.append(np.array((v, i * h, u) if yon == 'y' else (i * h, u, v)) + c)
            t = [(128 / W + math.sin(w) * 118 / W * (rr > 0), 896 / W - math.cos(w) * 118 / W * (rr > 0)) for w, rr in ((0, 0), (a, r), (b, r))]; nr = np.zeros(3); nr[e] = i
            if np.cross(q[1] - q[0], q[2] - q[0]) @ nr < 0: q = [q[0], q[2], q[1]]; t = [t[0], t[2], t[1]]
            s.uc(q, (nr,) * 3, t)
    def goz(s, y, z, cam, dis, boy):
        """Göz halkası: camdan dışarı: yazılı bilezik, ince parlak kenar, kauçuk dudak. z: arka yüz."""
        k = dis - cam; r1, r2 = cam + k * .06, cam + k * .30
        def yaz(no, i, n):
            if no != 1: return None
            def uv(j, ust):
                a = 2 * PI * j / n; h = (PI - a) % (2 * PI) / PI if a <= PI else (2 * PI - a) / PI; return h
            alt = i >= n // 2; f = lambda j: ((PI - 2 * PI * j / n) / PI) if not alt else ((2 * PI * j / n - PI) / PI); v0, v1 = ((512 + 60) / W, (512 + 4) / W) if not alt else ((576 + 4) / W, (576 + 60) / W)
            if alt: g = lambda j: f(j)
            else: g = f
            return [(g(i), v0), (g(i), v1), (g(i + 1), v1), (g(i + 1), v0)]
        s.torna([(z - boy * .62, cam * .985), (z - .0050, r1, KOYU), (z - .0032, r2, GRI), (z - .0031, r2 + k * .02, KENAR), (z - .0034, r2 + k * .07, KOYU)], KOYU, c=(0, y, 0), n=96, doku=yaz)
        # kauçuk dudak: yuvarlak, içe eğimli
        L = [(z - .0034, r2 + k * .07)]; o = (r2 + k * .07 + dis) / 2; q = (dis - r2 - k * .07) / 2
        for i in range(0, 13): a = PI * (1 - i / 12); L.append((z - .0030 + math.sin(a) ** .8 * .0036, o + math.cos(a) * q, KAUCUK))
        L += [(z - .0045, dis, KAUCUK), (z - .0050, dis * .965, KAUCUK), (z - .0062, dis * .965, KAUCUK), (z - .0066, dis, KAUCUK), (z - .0095, dis, KAUCUK), (z - .0100, dis * .965, KAUCUK), (z - .0112, dis * .965, KAUCUK), (z - .0116, dis, KAUCUK), (z - .016, dis * .98, KAUCUK), (z - .020, dis * .90, KAUCUK), (z - .021, dis * .90, KENAR), (z - boy, dis * .88, SIYAH)]
        s.torna(L, KAUCUK, c=(0, y, 0), n=96)
    def kelepce(s, y, z, r, en=.0065):
        s.torna([(z - en, r), (z - en, r + .0032, KENAR), (z + en, r + .0032, SIYAH), (z + en, r, SIYAH)], SIYAH, c=(0, y, 0), n=64); t = r + .0032
        s.kutu(-t - .0045, y - .0035, z - en, -t + .0012, y + .0035, z + en, SIYAH); s.kutu(t - .0012, y - .0035, z - en, t + .0045, y + .0035, z + en, SIYAH)
        for sg in (-1, 1):
            for dz in (-en * .5, en * .5): s.torna([(y + .0035, .0017), (y + .0050, .0017, KENAR), (y + .0050, 0, GRI)], KENAR, 'y', (sg * (t + .0018), 0, z + dz), 12)
        s.kutu(-.0125, .0005, z - en, .0125, y - r * .72, z + en, SIYAH); s.kutu(-.0165, -.0045, z - en, .0165, .0025, z + en, SIYAH); s.torna([(.0165, .0050), (.0215, .0050, SIYAH), (.0225, .0042, KENAR), (.0225, 0, GRI)], SIYAH, 'x', (0, -.0008, z), 24, tir=.09)
K = []
# cam yarıçapı, dış yarıçap, yükseklik, göz yüzünün z'si: Renderer.kt GOZ
OLCU = [(.0150, .0203, .032, .044), (.0145, .0197, .034, .066), (.0165, .0226, .036, .098), (.0172, .0232, .040, .120), (.0180, .0240, .047, .140)]
def temel(i, boy=.030): g = G(); c, d, y, z = OLCU[i]; g.goz(y, z, c, d, boy); return g, c, d, y, z
# 2x: tombul gövde, üstte büyük kule, sağda ikinci kule, altta geniş ayak
g, c, d, y, z = temel(0, .024); g.torna([(z - .024, d * .88), (z - .030, .0172, SIYAH), (-.030, .0172, SIYAH), (-.036, .0212, KENAR), (-.060, .0212, SIYAH), (-.060, .018, KOYU)], SIYAH, c=(0, y, 0)); g.kutu(-.0150, y - .0150, -.018, .0150, y + .0172, .010, SIYAH); g.kule('y', 1, (0, y + .0165, -.004), .0102, .0135); g.kule('x', 1, (.0150, y, -.004), .0085, .0150); g.kutu(-.0150, -.004, -.034, .0150, .0165, .012, SIYAH); g.kutu(-.0195, -.0045, -.030, -.0145, .0060, .008, GRI); [g.kutu(-.0110 + q * .0082, .0030, .0118, -.0054 + q * .0082, .0120, .0128, KOYU, .0004) for q in range(3)]; g.torna([(.0150, .0062), (.0215, .0062, SIYAH), (.0225, .0052, KENAR), (.0225, 0, GRI)], SIYAH, 'x', (0, .0015, -.010), 28, tir=.09); K.append((g, ('GUNS OF NEXUS   N-OPTİK', '2x20   No 0217')))
# 3x: köşeli gövde, üstte ışık çubuğu ve kule, sağda kule
g, c, d, y, z = temel(1, .024); g.torna([(z - .024, d * .88), (z - .032, .0150, SIYAH), (.030, .0150, SIYAH)], SIYAH, c=(0, y, 0)); g.kutu(-.0170, y - .0165, -.036, .0170, y + .0165, .030, SIYAH, .0018); g.kutu(-.0190, y - .0190, -.074, .0190, y + .0190, -.040, SIYAH, .0024); g.kutu(-.0032, y + .0165, -.036, .0032, y + .0205, .020, TURUNCU); g.kutu(-.0050, y + .0160, .018, .0050, y + .0215, .028, GRI); g.kule('y', 1, (0, y + .0165, -.012), .0088, .0125); g.kule('x', 1, (.0170, y, -.006), .0088, .0135); g.kutu(-.0135, -.004, -.034, .0135, y - .0150, .024, SIYAH); [g.kutu(-.0100 + q * .0074, .0030, .0238, -.0050 + q * .0074, .0130, .0248, KOYU, .0004) for q in range(3)]; g.kelepce(y, -.030, .0160); K.append((g, ('GUNS OF NEXUS   N-OPTİK', '3x24   No 0331')))
# 4x: ince boru, iki kelepçe, yanda ve üstte kule
def boru(g, c, d, y, z, r, orta, on, kr, kh, sol=False, boy=.030):
    g.torna([(z - boy, d * .88), (z - boy - .014, r, SIYAH), (orta + .013, r, SIYAH)], SIYAH, c=(0, y, 0)); g.torna([(orta + .015, r), (orta + .013, r + .0030, KENAR), (orta - .013, r + .0030, SIYAH), (orta - .015, r, SIYAH), (on, r, SIYAH), (on - .020, d * .98, KENAR), (on - .050, d * .98, SIYAH), (on - .050, d * .8, KOYU)], SIYAH, c=(0, y, 0)); g.kutu(-r * .78, y - r - .003, orta - .012, r + .0035, y + r * .72, orta + .012, SIYAH)
    g.kule('y', 1, (0, y + r + .0020, orta), kr, kh); g.kule('x', 1, (r + .0025, y, orta), kr, kh)
    if sol: g.kule('x', -1, (-r - .0020, y, orta), kr * 1.25, kh * .85)
g, c, d, y, z = temel(2); boru(g, c, d, y, z, .0125, .004, -.050, .0102, .0220); g.kelepce(y, .036, .0125); g.kelepce(y, -.032, .0125); K.append((g, ('GUNS OF NEXUS   N-OPTİK', '4x32   No 0448')))
g, c, d, y, z = temel(3, .034); boru(g, c, d, y, z, .0140, .006, -.056, .0118, .0235, True, .034); g.kelepce(y, .042, .0140); g.kelepce(y, -.036, .0140); K.append((g, ('GUNS OF NEXUS   N-OPTİK', '6x42   No 0615')))
g, c, d, y, z = temel(4, .038); boru(g, c, d, y, z, .0160, .008, -.060, .0135, .0250, True, .038); g.torna([(z - .036, d * 1.02), (z - .050, d * 1.02, SIYAH)], SIYAH, c=(0, y, 0), n=80, tir=.05); g.kelepce(y, .046, .0160); g.kelepce(y, -.040, .0160); K.append((g, ('GUNS OF NEXUS   N-OPTİK', '8x50   No 0802')))
for i, (g, yz) in enumerate(K, 1):
    V = np.array(g.T, '<f4'); open(f'{A}/models/goz{i}.mdl', 'wb').write(b'MDL1' + struct.pack('<iii', 1, 0, len(V)) + V.tobytes()); doku(yz).save(f'{A}/models/goz{i}.jpg', quality=90, subsampling=0); print(i, len(V) // 3, 'ucgen', V.nbytes // 1024, 'KB', V[:, :3].min(0).round(3), V[:, :3].max(0).round(3), 'nan', np.isnan(V).any())
