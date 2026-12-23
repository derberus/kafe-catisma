# Paraşüt modunun modelleri: uçak, pervane, paraşüt, yardım sandığı, ağrı kesici, sargı bezi, sağlık kiti.
# Hepsi burada hesaplanır, hiçbir şey indirilmez. Kullanım: python -P build_hava.py <models klasörü>
# Eksen: x sağ, y yukarı, ön taraf -z. Üç kademesi olmayan sade örgüler (MDL1).
import sys, struct, math, numpy as np
from PIL import Image, ImageDraw, ImageFont
OUT = sys.argv[1]; f3 = lambda v: np.asarray(v, float)
# ---- ortak doku: 8x8 renk karesi; alt yarıda yazılar ----
N = 512; im = Image.new('RGB', (N, N), (128, 128, 128)); d = ImageDraw.Draw(im); C = 32
RENK = dict(zeytin=(98, 106, 78), acik=(150, 156, 138), koyu=(44, 47, 50), cam=(38, 58, 74), turuncu=(226, 108, 24), beyaz=(232, 232, 226), kirmizi=(196, 34, 30), sari=(232, 182, 40),
            ip=(196, 190, 172), ahsap=(150, 112, 70), metal=(140, 144, 148), krem=(226, 214, 190), yesil=(52, 92, 58), siyah=(18, 18, 20), mavi=(40, 88, 150), alt=(170, 174, 164))
UV = {}
for i, (k, c) in enumerate(RENK.items()):
    x, y = i % 8 * C, i // 8 * C; d.rectangle((x, y, x + C - 1, y + C - 1), fill=c); UV[k] = ((x + C / 2) / N, (y + C / 2) / N)
def font(s):
    for f in ('arialbd.ttf', 'DejaVuSans-Bold.ttf'):
        try: return ImageFont.truetype(f, s)
        except OSError: pass
    return ImageFont.load_default()
def yazi(ad, kutu, s, zemin, renk, boy):
    d.rectangle(kutu, fill=zemin); b = d.textbbox((0, 0), s, font=font(boy)); d.text(((kutu[0] + kutu[2] - b[2] - b[0]) / 2, (kutu[1] + kutu[3] - b[3] - b[1]) / 2), s, fill=renk, font=font(boy)); UV[ad] = tuple(v / N for v in (kutu[0] + 1, kutu[1] + 1, kutu[2] - 1, kutu[3] - 1))
yazi('nexus', (0, 128, 255, 191), 'NEXUS', RENK['zeytin'], (236, 236, 228), 56)
# Sandık yüzü: yeşil levha, sarı şerit, yazı
d.rectangle((256, 128, 511, 383), fill=(58, 82, 52)); r = np.random.default_rng(4)
for x in range(256, 512, 32): d.line((x, 128, x, 383), fill=(46, 66, 42), width=3)
d.rectangle((256, 216, 511, 292), fill=(222, 170, 36)); q = 'NEXUS'; b = d.textbbox((0, 0), q, font=font(60)); d.text((384 - b[2] / 2, 254 - (b[3] + b[1]) / 2), q, fill=(24, 24, 24), font=font(60))
d.rectangle((256, 128, 511, 383), outline=(96, 100, 104), width=14); d.text((282, 324), 'YARDIM', fill=(230, 230, 220), font=font(34)); UV['sandik'] = (257 / N, 129 / N, 511 / N, 383 / N)
d.rectangle((0, 256, 127, 383), fill=(214, 34, 30)); d.rectangle((46, 272, 81, 367), fill=(245, 245, 245)); d.rectangle((16, 302, 111, 337), fill=(245, 245, 245)); UV['hac'] = (1 / N, 257 / N, 127 / N, 383 / N)
d.rectangle((128, 256, 255, 383), fill=(246, 244, 238)); d.rectangle((128, 256, 255, 292), fill=(40, 96, 170)); d.rectangle((180, 304, 203, 372), fill=(200, 36, 32)); d.rectangle((158, 326, 225, 349), fill=(200, 36, 32)); UV['hap'] = (129 / N, 257 / N, 255 / N, 383 / N)
a = np.asarray(im).astype(float) + r.normal(0, 3.2, (N, N, 1)); im = Image.fromarray(np.clip(a, 0, 255).astype('u1'))
T = []
def tri(p, n, u):
    for k in range(3): T.append([*p[k], *n[k], *u[k]])
def quad(a, b, c, e, col, n=None, uv=None):
    a, b, c, e = map(f3, (a, b, c, e))
    if n is None: n = np.cross(b - a, e - a); n = n / (np.linalg.norm(n) + 1e-9)
    N_ = n if np.ndim(n) == 2 else [n] * 4
    if uv is None: q = UV[col]; u = [q] * 4 if len(q) == 2 else [(q[0], q[3]), (q[2], q[3]), (q[2], q[1]), (q[0], q[1])]
    else: u = uv
    tri((a, b, c), (N_[0], N_[1], N_[2]), (u[0], u[1], u[2])); tri((a, c, e), (N_[0], N_[2], N_[3]), (u[0], u[2], u[3]))
def kutu(x0, y0, z0, x1, y1, z1, col, yan=None):
    y = yan or col
    quad((x0, y0, z1), (x1, y0, z1), (x1, y1, z1), (x0, y1, z1), y); quad((x1, y0, z0), (x0, y0, z0), (x0, y1, z0), (x1, y1, z0), y); quad((x1, y0, z1), (x1, y0, z0), (x1, y1, z0), (x1, y1, z1), y); quad((x0, y0, z0), (x0, y0, z1), (x0, y1, z1), (x0, y1, z0), y)
    quad((x0, y1, z1), (x1, y1, z1), (x1, y1, z0), (x0, y1, z0), col); quad((x0, y0, z0), (x1, y0, z0), (x1, y0, z1), (x0, y0, z1), col)
def govde(K, n, renk):   # K: (z, x yarıçap, y yarıçap, x, y merkez); renk(halka, dilim) -> ad
    P = [[f3((k[3] + k[1] * math.sin(2 * math.pi * j / n), k[4] + k[2] * math.cos(2 * math.pi * j / n), k[0])) for j in range(n + 1)] for k in K]
    def nor(i, j):
        k = K[i]; a = 2 * math.pi * j / n; i0, i1 = max(0, i - 1), min(len(K) - 1, i + 1); s = -(K[i1][1] - K[i0][1]) / (K[i1][0] - K[i0][0] + 1e-9); v = f3((math.sin(a), math.cos(a), max(-3, min(3, s)))); return v / np.linalg.norm(v)
    for i in range(len(K) - 1):
        for j in range(n): quad(P[i][j], P[i + 1][j], P[i + 1][j + 1], P[i][j + 1], renk(i, j), np.array([nor(i, j), nor(i + 1, j), nor(i + 1, j + 1), nor(i, j + 1)]))
def cubuk(a, b, r, col, n=5):
    a, b = f3(a), f3(b); t = (b - a) / np.linalg.norm(b - a); s = np.cross(t, (0, 1, 0) if abs(t[1]) < .9 else (1, 0, 0)); s /= np.linalg.norm(s); u = np.cross(s, t)
    for j in range(n):
        v = [s * math.cos(2 * math.pi * q / n) + u * math.sin(2 * math.pi * q / n) for q in (j, j + 1)]; quad(a + v[0] * r, b + v[0] * r, b + v[1] * r, a + v[1] * r, col, np.array([v[0], v[0], v[1], v[1]]))
def kanat(x0, x1, y0, y1, z0a, z0b, z1a, z1b, h0, h1, col, alt):   # x0 kök, x1 uç
    A = [(x0, y0 + h0, z0a + (z0b - z0a) * .3), (x1, y1 + h1, z1a + (z1b - z1a) * .3)]; B = [(x0, y0 - h0 * .5, z0a + (z0b - z0a) * .3), (x1, y1 - h1 * .5, z1a + (z1b - z1a) * .3)]; O = [(x0, y0, z0a), (x1, y1, z1a)]; R = [(x0, y0, z0b), (x1, y1, z1b)]
    for p, q, c, s in ((O, A, col, 1), (A, R, col, 1), (O, B, alt, -1), (B, R, alt, -1)):
        n = np.cross(f3(p[1]) - f3(p[0]), f3(q[0]) - f3(p[0])); n = n / np.linalg.norm(n); n = n if n[1] * s > 0 else -n; quad(p[0], p[1], q[1], q[0], c, n)
    quad(O[1], A[1], R[1], B[1], col)
def yaz(ad):
    v = np.array(T, '<f4'); open(f'{OUT}/{ad}.mdl', 'wb').write(b'MDL1' + struct.pack('<iii', 1, 0, len(v)) + v.tobytes()); im.save(f'{OUT}/{ad}.jpg', quality=92); print(ad, 'ucgen', len(v) // 3, 'boyut', np.ptp(v[:, :3], 0).round(2)); T.clear()
# ---------------- UÇAK: üstten kanatlı, iki pervaneli nakliye uçağı ----------------
n = 16; K = [(-8.2, .05, .05, 0, -.25), (-7.9, .5, .45, 0, -.2), (-7.2, .95, .9, 0, -.05), (-6.2, 1.25, 1.25, 0, .1), (-5., 1.35, 1.45, 0, .2), (-2, 1.4, 1.5, 0, .2), (2.4, 1.4, 1.5, 0, .2), (4.6, 1.15, 1.2, 0, .5), (6.8, .7, .75, 0, .95), (8.6, .25, .3, 0, 1.35), (8.7, .02, .02, 0, 1.4)]
govde(K, n, lambda i, j: 'cam' if i in (2, 3) and j in (13, 14, 15, 0, 1, 2) and not (i == 2 and j in (13, 2)) else 'alt' if j in (6, 7, 8, 9) else 'zeytin')
for s in (-1, 1):
    kanat(s * .9, s * 10.2, 1.55, 1.85, -2.6, .4, -1.7, -.1, .26, .10, 'zeytin', 'alt'); kanat(s * .1, s * 3.7, 1.55, 1.6, 6.9, 8.7, 7.5, 8.6, .12, .05, 'zeytin', 'alt'); quad((s * 10.2, 1.95, -1.7), (s * 10.2, 1.95, -.1), (s * 9.2, 1.95, -.05), (s * 9.2, 1.95, -1.75), 'sari', (0, 1, 0))
    govde([(-4.3, .05, .05, s * 3.6, 1.35), (-4.15, .3, .3, s * 3.6, 1.35), (-3.5, .5, .5, s * 3.6, 1.35), (-1.2, .5, .5, s * 3.6, 1.35), (.8, .22, .22, s * 3.6, 1.5), (1., .02, .02, s * 3.6, 1.5)], 10, lambda i, j: 'koyu' if i == 0 else 'zeytin')
    for z in range(5): x = s * 1.395; z0 = -4. + z * 1.25; quad((x, .45, z0), (x, .45, z0 + .5), (x, .95, z0 + .5), (x, .95, z0), 'cam', (s, 0, 0))
    z0, z1 = (1.2, -2.6) if s > 0 else (-2.6, 1.2); quad((s * 1.42, -.55, z0), (s * 1.42, -.55, z1), (s * 1.42, .3, z1), (s * 1.42, .3, z0), 'nexus', (s, 0, 0))
    for z in (-1.2, .1): govde([(z - .42, .02, .02, s * 1.45, -1.25)] + [(z + .42 * math.sin(a), .16, .42 * math.cos(a), s * 1.45, -1.25) for a in np.linspace(-1.2, 1.2, 5)] + [(z + .42, .02, .02, s * 1.45, -1.25)], 8, lambda i, j: 'siyah')
quad((0, 1.3, 6.2), (0, 1.5, 8.6), (0, 4.2, 8.9), (0, 4.2, 7.8), 'turuncu', (1, 0, 0)); quad((.12, 1.3, 6.2), (.12, 1.5, 8.6), (.0, 4.2, 8.9), (.0, 4.2, 7.8), 'turuncu', (1, 0, 0)); quad((-.12, 1.3, 6.2), (-.12, 1.5, 8.6), (.0, 4.2, 8.9), (.0, 4.2, 7.8), 'turuncu', (-1, 0, 0))
yaz('ucak')
for k in range(4):   # pervane: z ekseninde döner
    a = k * math.pi / 2; e = f3((math.cos(a), math.sin(a), 0)); w = f3((-math.sin(a), math.cos(a), 0)); quad(e * .1 - w * .1, e * 1.45 - w * .07, e * 1.45 + w * .07, e * .1 + w * .1, 'siyah', (0, 0, -1)); quad(e * 1.3 - w * .078, e * 1.47 - w * .07, e * 1.47 + w * .07, e * 1.3 + w * .078, 'sari', (0, 0, -1))
yaz('pervane')
# ---------------- PARAŞÜT: 12 dilimli kubbe, ipler (0, 0, 0)'da toplanır ----------------
def kubbe(c1, c2):
    m = 12; H = [(0., 5.3), (1.1, 5.1), (2.0, 4.5), (2.55, 3.65), (2.6, 3.3)]
    for i in range(len(H) - 1):
        for j in range(m):
            for q in range(2):   # dilim ortası dışa şişer
                a = [2 * math.pi * (j + v / 2) / m for v in (q, q + 1)]; b = [1. if v % 2 == 0 else 1.05 for v in (q, q + 1)]; P = [f3((H[k][0] * b[w] * math.sin(a[w]), H[k][1] + (.0 if i + 1 < len(H) - 1 or k == i or w == (0 if q == 0 else 1) else .16), H[k][0] * b[w] * math.cos(a[w]))) for k, w in ((i, 0), (i + 1, 0), (i + 1, 1), (i, 1))]
                N_ = np.array([(p * (1, 0, 1) + (0, .9 + 1.2 * (1 - i / 4), 0)) for p in P]); N_ /= np.linalg.norm(N_, axis=1)[:, None]; quad(*P, c1 if j % 2 else c2, N_)
    for j in range(m): a = 2 * math.pi * j / m; cubuk((2.6 * math.sin(a), 3.3, 2.6 * math.cos(a)), (.24 * (1 if math.sin(a) > 0 else -1), .25, .05 * math.cos(a)), .012, 'ip', 3)
kubbe('turuncu', 'beyaz'); yaz('parasut'); kubbe('kirmizi', 'sari'); yaz('parasut2')
# ---------------- YARDIM SANDIĞI ----------------
kutu(-.7, .08, -.7, .7, 1.2, .7, 'yesil', 'sandik')
for x in (-.55, .55): kutu(x - .1, 0, -.72, x + .1, .1, .72, 'ahsap')
for x in (-.7, .7):
    for z in (-.7, .7): kutu(x - .05, .08, z - .05, x + .05, 1.24, z + .05, 'metal')
kutu(-.74, 1.18, -.74, .74, 1.27, .74, 'koyu'); kutu(-.45, 1.27, -.45, .45, 1.31, .45, 'sari')
yaz('yardim')
# ---------------- SAĞLIK: 0 ağrı kesici, 1 sargı bezi, 2 sağlık kiti (gerçeğinden biraz iri) ----------------
def silindir(r, y0, y1, col, ust, m=16, yan=None):
    for j in range(m):
        a = [2 * math.pi * (j + v) / m for v in (0, 1)]; p = [f3((r * math.sin(q), 0, r * math.cos(q))) for q in a]; n_ = [q / r for q in p]; q_ = UV[col]
        uv = None if len(q_) == 2 else [(q_[0] + (q_[2] - q_[0]) * ((j + v) / m * 2 % 1.0001), y) for v, y in ((0, q_[3]), (1, q_[3]), (1, q_[1]), (0, q_[1]))]
        quad(p[0] + (0, y0, 0), p[1] + (0, y0, 0), p[1] + (0, y1, 0), p[0] + (0, y1, 0), col, np.array([n_[0], n_[1], n_[1], n_[0]]), uv); tri(((0, y1, 0), p[0] + (0, y1, 0), p[1] + (0, y1, 0)), [(0, 1, 0)] * 3, [UV[ust]] * 3)
silindir(.10, 0, .24, 'hap', 'beyaz'); silindir(.085, .24, .31, 'beyaz', 'beyaz'); yaz('saglik0')
silindir(.15, 0, .16, 'krem', 'beyaz'); silindir(.10, .16, .165, 'krem', 'krem'); silindir(.05, .165, .17, 'ip', 'ip'); kutu(.13, 0, -.02, .16, .15, .16, 'beyaz'); kutu(-.05, .05, .148, .05, .11, .156, 'kirmizi'); yaz('saglik1')
kutu(-.26, .03, -.17, .26, .36, .17, 'kirmizi', 'kirmizi'); q = UV['hac']; u = [(q[0], q[3]), (q[2], q[3]), (q[2], q[1]), (q[0], q[1])]
quad((-.15, .05, .173), (.15, .05, .173), (.15, .34, .173), (-.15, .34, .173), 'hac', uv=u); quad((.15, .05, -.173), (-.15, .05, -.173), (-.15, .34, -.173), (.15, .34, -.173), 'hac', uv=u); quad((-.15, .363, .15), (.15, .363, .15), (.15, .363, -.15), (-.15, .363, -.15), 'hac', uv=u)
kutu(-.262, .19, -.172, .262, .205, .172, 'koyu'); kutu(-.08, .36, -.02, -.06, .43, .02, 'koyu'); kutu(.06, .36, -.02, .08, .43, .02, 'koyu'); kutu(-.08, .42, -.02, .08, .44, .02, 'koyu'); yaz('saglik2')
