# Kurulan bomba (kendi modelimiz): üç bantlı kalıp, tuş takımlı kumanda kutusu, ekran, dört kablo. Doku burada çizilir.
# Kullanım: python -P build_bomb.py <assets/models>   -> bomb.mdl, bomb.jpg
# Uzay: metre, x sağ, y yukarı, +z kullanan kişiye bakar; taban y=0. Tuş ve kablo yerleri handpose.py ile ortak.
# Parçalar (mat): 0 gövde, 30-33 sağlam kablo, 40-43 kopuk kablo, 100-109 ekran rakamları (merkezi 0,0,0), 50 lamba.
import sys, os, struct, math, numpy as np
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import handpose as hp
from PIL import Image, ImageDraw, ImageFont, ImageFilter
OUT = sys.argv[1]; S = 1024; rng = np.random.default_rng(5)

# ---------------- Doku ----------------
def noise(w, h, s, a):
    n = Image.fromarray((rng.random((max(2, h // s), max(2, w // s))) * 255).astype('u1')).resize((w, h), Image.BICUBIC); return (np.asarray(n) / 255. - .5) * a
def fill(im, box, col, n1=.10, n2=.06):
    x0, y0, x1, y1 = box; w, h = x1 - x0, y1 - y0; k = 1 + noise(w, h, 40, n1) + noise(w, h, 7, n2) + noise(w, h, 2, n2 * .7)
    im.paste(Image.fromarray(np.clip(np.array(col)[None, None] * k[..., None], 0, 255).astype('u1')), (x0, y0))
def font(s, b=True): return ImageFont.truetype('C:/Windows/Fonts/' + ('arialbd.ttf' if b else 'arial.ttf'), s)
im = Image.new('RGB', (S, S), (60, 60, 60)); d = ImageDraw.Draw(im)
fill(im, (0, 0, 512, 512), (168, 150, 108), .16, .07)          # kalıp kâğıdı, üst yüz (yazılı)
for _ in range(26):                                            # kırışıklar
    x, y = rng.integers(0, 512, 2); a = rng.uniform(0, 6.28); l = rng.uniform(30, 120); q = (x, y, x + l * math.cos(a), y + l * math.sin(a))
    d.line(q, fill=(140, 124, 88), width=2); d.line([v + 2 for v in q], fill=(188, 171, 128), width=1)
d.rectangle((40, 330, 472, 486), outline=(70, 58, 40), width=5)
for t, y, s in (('PATLAYICI', 342, 66), ('M-4  KALIP  0,5 KG', 416, 36)): d.text((256, y), t, font=font(s), fill=(66, 54, 38), anchor='ma')
fill(im, (0, 512, 256, 768), (150, 133, 95), .2, .08)          # kalıp yanı
fill(im, (256, 512, 512, 768), (34, 35, 37), .10, .22)         # bant
for y in range(516, 768, 6): d.line((256, y, 512, y), fill=(26, 27, 28), width=1)
P0 = (512, 0, 1024, 492); fill(im, P0, (62, 68, 60), .07, .09)  # kumanda yüzü
d.rectangle((518, 6, 1018, 486), outline=(40, 44, 39), width=5)
for x in (540, 996):
    for y in (28, 464): d.ellipse((x - 13, y - 13, x + 13, y + 13), fill=(120, 122, 118), outline=(30, 32, 30), width=3); d.line((x - 8, y - 5, x + 8, y + 5), fill=(40, 40, 40), width=4)
K = Image.new('RGB', (S, S)); 
fill(im, (512, 492, 1024, 640), (36, 38, 38), .06, .10)         # siyah plastik
KEYS = '123456789*0#'
for i, k in enumerate(KEYS):
    x, y = 512 + i % 6 * 85, 640 + i // 6 * 64; c = (150, 46, 38) if k == '*' else (52, 120, 62) if k == '#' else (196, 197, 190)
    fill(im, (x, y, x + 85, y + 64), c, .05, .05); d.text((x + 42, y + 33), k, font=font(52), fill=(250, 250, 245) if k in '*#' else (28, 30, 32), anchor='mm')
fill(im, (0, 768, 256, 1024), (150, 152, 154), .10, .12)        # metal
fill(im, (256, 768, 512, 1024), (30, 6, 6), .05, .05)           # ekran camı
WC = [(190, 34, 28), (34, 84, 176), (214, 178, 40), (36, 134, 62)]
for i, c in enumerate(WC + [(196, 110, 50), (230, 230, 225)]): fill(im, (512 + i * 85, 768, 597 + i * 85, 853), c, .05, .04)
im = im.filter(ImageFilter.GaussianBlur(.5)); im.save(OUT + '/bomb.jpg', quality=90)
R = dict(top=(4, 4, 508, 508), yan=(8, 520, 248, 760), bant=(262, 518, 506, 762), yuz=(512, 0, 1024, 492), plastik=(520, 500, 1016, 632), metal=(8, 776, 248, 1016), cam=(264, 776, 504, 1016))
for i in range(6): R[f'k{i}'] = (522 + i * 85, 778, 587 + i * 85, 843)
for i in range(12): R['t' + KEYS[i]] = (513 + i % 6 * 85, 641 + i // 6 * 64, 596 + i % 6 * 85, 703 + i // 6 * 64)

# ---------------- Geometri ----------------
Q = {}
def tri(m, P, N, U): Q.setdefault(m, []).append(np.hstack([np.asarray(P, float), np.asarray(N, float), np.asarray(U, float)]))
def uvr(r, a, b): x0, y0, x1, y1 = R[r]; return ((x0 + (x1 - x0) * a) / S, (y0 + (y1 - y0) * b) / S)
def quad(m, p, n, r, st=((0, 1), (1, 1), (1, 0), (0, 0))):
    n = np.asarray(n, float); n = n if n.ndim == 2 else np.tile(n / np.linalg.norm(n), (4, 1)); u = [uvr(r, *s) for s in st]; i = [0, 1, 2, 0, 2, 3]
    tri(m, [p[k] for k in i], [n[k] for k in i], [u[k] for k in i])
def bbox(m, x0, y0, z0, x1, y1, z1, side, top=None, b=.003):
    """Üst ve dik kenarları pahlı kutu; kenar normalleri yumuşak."""
    top = top or side; a = [(x0, z1), (x1, z1), (x1, z0), (x0, z0)]; ring = []
    for (x, z), (sx, sz) in zip(a, ((1, -1), (-1, -1), (-1, 1), (1, 1))):
        p, q = (x + sx * b, z), (x, z + sz * b); ring += [p, q] if (sx * sz > 0) else [q, p]
    ring = [(a[0][0], a[0][1] - b), (a[0][0] + b, a[0][1]), (a[1][0] - b, a[1][1]), (a[1][0], a[1][1] - b), (a[2][0], a[2][1] + b), (a[2][0] - b, a[2][1]), (a[3][0] + b, a[3][1]), (a[3][0], a[3][1] + b)]
    cx, cz = (x0 + x1) / 2, (z0 + z1) / 2; w, dd = x1 - x0, z1 - z0; nn = [(-1, 0), (0, 1), (0, 1), (1, 0), (1, 0), (0, -1), (0, -1), (-1, 0)]
    ins = lambda p: (p[0] - np.sign(p[0] - cx) * b, p[1] - np.sign(p[1] - cz) * b); per = 0
    for k in range(8):
        p, q = ring[k], ring[(k + 1) % 8]; np_, nq = nn[k], nn[(k + 1) % 8]; l = math.dist(p, q); s0, s1 = (0, 1) if k % 2 else (0, .03)
        quad(m, [(p[0], y0, p[1]), (q[0], y0, q[1]), (q[0], y1 - b, q[1]), (p[0], y1 - b, p[1])], [(np_[0], 0, np_[1]), (nq[0], 0, nq[1])] + [(nq[0], .2, nq[1]), (np_[0], .2, np_[1])], side, ((s0, 1), (s1, 1), (s1, 0), (s0, 0)))
        pi, qi = ins(p), ins(q); quad(m, [(p[0], y1 - b, p[1]), (q[0], y1 - b, q[1]), (qi[0], y1, qi[1]), (pi[0], y1, pi[1])], [(np_[0], .4, np_[1]), (nq[0], .4, nq[1]), (0, 1, 0), (0, 1, 0)], side, ((s0, .1), (s1, .1), (s1, 0), (s0, 0)))
        st = [((v[0] - x0) / w, (v[1] - z0) / dd) for v in (pi, qi)]; c = (cx, y1, cz)
        tri(m, [(pi[0], y1, pi[1]), (qi[0], y1, qi[1]), c], [(0, 1, 0)] * 3, [uvr(top, *st[0]), uvr(top, *st[1]), uvr(top, .5, .5)])
    quad(m, [(x0, y0, z0), (x1, y0, z0), (x1, y0, z1), (x0, y0, z1)], (0, -1, 0), side)
def tube(m, pts, r, reg, n=7):
    pts = np.asarray(pts, float); t = np.linspace(0, 2 * np.pi, n + 1); rings = []
    for i, p in enumerate(pts):
        g = pts[min(i + 1, len(pts) - 1)] - pts[max(i - 1, 0)]; g /= np.linalg.norm(g); a = np.cross(g, (0, 0, 1.)); a /= np.linalg.norm(a) + 1e-9; b = np.cross(a, g); q = np.cos(t)[:, None] * a + np.sin(t)[:, None] * b; rings.append((p + q * r, q))
    for (p, a), (q, b) in zip(rings, rings[1:]):
        for j in range(n): quad(m, [p[j], p[j + 1], q[j + 1], q[j]], np.array([a[j], a[j + 1], b[j + 1], b[j]]), reg, ((.3, 1), (.7, 1), (.7, 0), (.3, 0)))
def cyl(m, x, y0, y1, z, r, reg, n=10):
    tube(m, [(x, y0, z), (x, y1, z)], r, reg, n); t = np.linspace(0, 2 * np.pi, n + 1)
    for j in range(n): tri(m, [(x, y1, z), (x + r * math.cos(t[j]), y1, z + r * math.sin(t[j])), (x + r * math.cos(t[j + 1]), y1, z + r * math.sin(t[j + 1]))], [(0, 1, 0)] * 3, [uvr(reg, .5, .5)] * 3)

for x in (-.095, 0., .095): bbox(0, x - .046, 0, -.085, x + .046, .044, .085, 'yan', 'top', .006)
for z in (-.066, .066): bbox(0, -.1425, -.0008, z - .012, .1425, .0456, z + .012, 'bant', b=.0055)
cx, cz, top = hp.BOX; bbox(0, cx - .065, .043, cz - .062, cx + .065, top, cz + .062, 'plastik', 'yuz', .0035)
bbox(0, cx - .056, top - .001, cz - .054, cx + .056, top + .003, cz - .022, 'plastik', b=.0015)
quad(0, [(cx - .052, top + .0033, cz - .025), (cx + .040, top + .0033, cz - .025), (cx + .040, top + .0033, cz - .051), (cx - .052, top + .0033, cz - .051)], (0, 1, 0), 'cam')
for k in KEYS: x, y, z = hp.key(k); bbox(0, x - .0105, top - .001, z - .0065, x + .0105, y, z + .0065, 't' + k, b=.0016)
cyl(0, cx + .0480, top, top + .005, cz - .038, .0042, 'metal'); cyl(50, cx + .0480, top + .004, top + .0075, cz - .038, .0030, 'k5')
bbox(0, .046, .043, -.022, .070, .060, .034, 'plastik', b=.002)
for k in range(4):   # fünyeler ve kablolar
    x, y, z = hp.WIRE_END[k]; cyl(0, x, .040, .056, z, .0048, 'metal'); a = np.array([cx + .064, .056, hp.WIRE_Z[k]]); b = np.array([x, .055, z]); t = hp.wire(k)
    c = [a + (b - a) * u + np.array([0, (t[1] - .0555) * 4 * u * (1 - u), 0]) for u in np.linspace(0, 1, 11)]; tube(30 + k, c, .0019, f'k{k}')
    s = np.sign(k - 1.5) * .006; e = lambda p, dx: [p, p + (dx * .3, .012, s * .3), p + (dx * .75, .013, s), p + (dx, .003, s * 1.6)]
    for p, dx in ((a, .020), (b, -.018)): q = e(p, dx); tube(40 + k, q, .0019, f'k{k}'); g = q[-1] - q[-2]; tube(40 + k, [q[-1], q[-1] + g * .35], .0009, 'k4', 5)
tube(0, [(-.128, .04, -.078), (-.128, .135, -.082)], .0014, 'plastik', 6); cyl(0, -.128, .043, .050, -.0782, .004, 'metal')
# Yedi parçalı rakamlar (ekranda yatık durur; üst taraf -z)
SEG = dict(a=(0, -1, 1), g=(0, 0, 1), d=(0, 1, 1), f=(-1, -.5, 0), b=(1, -.5, 0), e=(-1, .5, 0), c=(1, .5, 0)); DG = ['abcdef', 'bc', 'abged', 'abgcd', 'fgbc', 'afgcd', 'afgedc', 'abc', 'abcdefg', 'abcdfg']; HW, HH, TH = .0040, .0082, .00105
for n, segs in enumerate(DG):
    for s in segs:
        x, z, hor = SEG[s]; x *= HW; z *= HH; l, w = (HW - TH * .7, TH) if hor else (TH, HH / 2 - TH * .7); quad(100 + n, [(x - l, 0, z + w), (x + l, 0, z + w), (x + l, 0, z - w), (x - l, 0, z - w)], (0, 1, 0), 'k0')
with open(OUT + '/bomb.mdl', 'wb') as f:
    f.write(b'MDL1' + struct.pack('<i', len(Q)))
    for m in sorted(Q): v = np.vstack(Q[m]).astype('<f4'); f.write(struct.pack('<ii', m, len(v)) + v.tobytes())
print('BOMBA', {m: sum(map(len, q)) // 3 for m, q in Q.items()})
