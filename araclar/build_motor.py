# Motosiklet ve ev kapısı: kendi modelimiz. Ön taraf +z. Parçalar: 0 gövde, 30 arka teker, 50 ön teker, 70 gidon ve çatal (direksiyonla döner).
# Kullanım: python -P build_motor.py <assets/models>
import sys, struct, numpy as np
from PIL import Image, ImageDraw, ImageFilter
A = sys.argv[1]; r = np.random.default_rng(5); f3 = lambda q: np.asarray(q, float); nrm = lambda v: v / (np.linalg.norm(v, axis=-1, keepdims=True) + 1e-12)
# ---- renk levhası: 8 x 8 göz ----
SW = dict(siyah=(26, 27, 30), lastik=(30, 30, 32), boya=(150, 22, 20), boya2=(196, 198, 202), krom=(188, 192, 198), celik=(120, 124, 130), dokum=(74, 78, 84), motor=(96, 100, 106), deri=(38, 34, 32), far=(236, 240, 246), stop=(170, 16, 14), sinyal=(228, 128, 24), plaka=(232, 232, 226), disk=(150, 154, 160), egzoz=(168, 160, 150), ayna=(150, 170, 190), kadran=(18, 24, 30))
PX, PY = 0, 384   # gösterge: 256 x 128
G = 64; im = np.zeros((G * 8, G * 8, 3)); UV = {}
for i, (n, c) in enumerate(SW.items()):
    x, y = i % 8 * G, i // 8 * G; v = np.linspace(1.12, .86, G)[:, None, None]; k = np.ones((G, G, 1)) * v + r.normal(0, .02, (G, G, 1))
    if n in ('krom', 'egzoz', 'boya', 'boya2', 'disk'): k = k + .22 * np.exp(-((np.arange(G) - 18) / 5.) ** 2)[:, None, None]
    if n == 'lastik': yy, xx = np.mgrid[0:G, 0:G]; k = k * np.where((xx + abs(yy - 32) // 2) % 16 < 4, .55, 1.15)[:, :, None]
    if n in ('dokum', 'motor'): k = k * (1 + r.normal(0, .05, (G, G, 1)))
    if n == 'deri': k = k * (1 + .10 * r.normal(0, 1, (G // 4, G // 4, 1)).repeat(4, 0).repeat(4, 1))
    im[y:y + G, x:x + G] = f3(c) * k; UV[n] = (x, y)
I = Image.fromarray(np.clip(im, 0, 255).astype('uint8')); D = ImageDraw.Draw(I); x, y = UV['kadran']
assert max(q[1] for q in UV.values()) + G <= PY
import os
from PIL import ImageFont
FN = lambda b: ImageFont.truetype(os.path.join(os.path.dirname(os.path.abspath(A.rstrip('/'))), 'yazi', 'kalin.ttf'), b)
g_ = Image.new('RGB', (1024, 512), (20, 21, 23)); dg = ImageDraw.Draw(g_)
for cx, son, ara, ad_ in ((256, 120, 20, 'km/sa'), (768, 6, 1, 'x1000')):   # hız ve devir; ibreler ayrı parça (90, 91)
    dg.ellipse((cx - 236, 20, cx + 236, 492), fill=(9, 10, 12), outline=(190, 194, 198), width=12)
    for k in range(son // ara * 2 + 1):
        v = k * ara / 2 / son; q = np.radians(225 - 270 * v); c, s = np.cos(q), -np.sin(q); dg.line((cx + 180 * c, 256 + 180 * s, cx + 218 * c, 256 + 218 * s), fill=(226, 60, 34) if son == 6 and v > .82 else (236, 236, 226), width=12 if k % 2 == 0 else 6)
        if k % 2 == 0: dg.text((cx + 132 * c, 256 + 132 * s), str(k // 2 * ara), font=FN(58 if son == 120 else 72), fill=(236, 236, 226), anchor='mm')
    dg.text((cx, 430), ad_, font=FN(44), fill=(190, 190, 180), anchor='mm')
I.paste(g_.resize((256, 128), Image.LANCZOS), (PX, PY))
x, y = UV['plaka']; D.rectangle((x, y, x + 9, y + G), fill=(30, 60, 160)); D.text((x + 13, y + 26), '34 NXS', fill=(20, 20, 20)); I.save(f'{A}/motor.jpg', quality=93)
class M:
    def __init__(s): s.P = {}
    def add(s, mat, V, F, sw, uv=None, duz=False):
        V, F = f3(V), np.asarray(F, int); x, y = UV[sw]
        if duz: V, F = V[F.ravel()], np.arange(F.size).reshape(-1, 3); uv = None
        n = np.zeros_like(V); fn = np.cross(V[F[:, 1]] - V[F[:, 0]], V[F[:, 2]] - V[F[:, 0]]); [np.add.at(n, F[:, k], fn) for k in range(3)]; n = nrm(n)
        if uv is None: uv = np.c_[np.full(len(V), .5), np.clip(.5 - n[:, 1] * .42, .06, .94)]
        t = (f3(uv).clip(.03, .97) * G + (x, y)) / (G * 8); s.P.setdefault(mat, []).append((np.c_[V, n, t], F))
def izgara(n, m, kapa=False):   # n halka, her birinde m nokta (halka kapalı)
    F = []
    for i in range(n - 1):
        for j in range(m): a, b, c, d = i * m + j, i * m + (j + 1) % m, (i + 1) * m + (j + 1) % m, (i + 1) * m + j; F += [(a, b, c), (a, c, d)]
    return F
def boru(o, mat, yol, cap, sw, q, n=10, kapak=True):
    P = f3(yol); R = np.broadcast_to(f3(cap), (len(P),)); T = nrm(np.gradient(P, axis=0)); u = nrm(np.cross(T[0], (0, 1, 0) if abs(T[0][1]) < .9 else (1, 0, 0))); V = []; m = max(4, int(n * q))
    for p, t, c in zip(P, T, R): u = nrm(u - t * (u @ t)); w = np.cross(t, u); a = np.linspace(0, 2 * np.pi, m, endpoint=False); V.append(p + c * (np.cos(a)[:, None] * u + np.sin(a)[:, None] * w))
    F = izgara(len(P), m); V = np.vstack(V)
    if kapak: k = len(V); V = np.vstack([V, P[:1], P[-1:]]); F += [(k, (j + 1) % m, j) for j in range(m)] + [(k + 1, k - m + j, k - m + (j + 1) % m) for j in range(m)]
    o.add(mat, V, F, sw)
def egri(P, n): P = f3(P); t = np.linspace(0, len(P) - 1, n); i = np.clip(t.astype(int), 0, len(P) - 2); s = (t - i)[:, None]; g = lambda k: P[np.clip(k, 0, len(P) - 1)]; a, b, c, d = g(i - 1), g(i), g(i + 1), g(i + 2); return .5 * (2 * b + (c - a) * s + (2 * a - 5 * b + 4 * c - d) * s ** 2 + (3 * b - a - 3 * c + d) * s ** 3)
def govde(o, mat, kes, sw, q, m=18, us=2.4):   # kesitler: (z, y orta, yarı en, yarı boy)
    K = egri(kes, max(4, int(len(kes) * 3 * q))); m = max(6, int(m * q)); a = np.linspace(0, 2 * np.pi, m, endpoint=False); c, s = np.cos(a), np.sin(a); cx, cy = np.sign(c) * abs(c) ** (2 / us), np.sign(s) * abs(s) ** (2 / us)
    V = np.vstack([np.c_[cx * w, y + cy * h, np.full(m, z)] for z, y, w, h in K]); F = [(p, s_, q_) for p, q_, s_ in izgara(len(K), m)]; k = len(V); V = np.vstack([V, (0, K[0][1], K[0][0]), (0, K[-1][1], K[-1][0])]); F += [(k, j, (j + 1) % m) for j in range(m)] + [(k + 1, k - m + (j + 1) % m, k - m + j) for j in range(m)]
    n_ = np.cross(f3(V)[F[0][1]] - f3(V)[F[0][0]], f3(V)[F[0][2]] - f3(V)[F[0][0]]); c_ = f3(V)[list(F[0])].mean(0) - (0, K[0][1], K[0][0])
    F = F if n_ @ c_ > 0 else [(a, c, b) for a, b, c in F]; o.add(mat, V, F, sw)
def kutu(o, mat, x0, y0, z0, x1, y1, z1, sw):
    V = f3([(x, y, z) for x in (x0, x1) for y in (y0, y1) for z in (z0, z1)]); F = [(0, 1, 3), (0, 3, 2), (4, 6, 7), (4, 7, 5), (0, 4, 5), (0, 5, 1), (2, 3, 7), (2, 7, 6), (0, 2, 6), (0, 6, 4), (1, 5, 7), (1, 7, 3)]; o.add(mat, V, F, sw, duz=True)
def tekerlek(o, mat, cz, cy, R, en, q, on):
    m = max(12, int(36 * q)); a = np.linspace(0, 2 * np.pi, m, endpoint=False); prof = [(-en * .55, R - .085), (-en * .98, R - .05), (-en * .72, R - .012), (0, R), (en * .72, R - .012), (en * .98, R - .05), (en * .55, R - .085)]
    if q < .5: prof = prof[::2]
    V = np.vstack([np.c_[np.full(m, x), cy + rr * np.sin(a), cz + rr * np.cos(a)] for x, rr in prof]); u = np.tile(np.linspace(0, 6, m) % 1 * .9 + .05, len(prof)); v = np.repeat(np.linspace(.1, .9, len(prof)), m); F = izgara(len(prof), m); o.add(mat, V, F, 'lastik', np.c_[u, v])
    prof = [(-en * .55, R - .082), (-en * .5, R - .105), (en * .5, R - .105), (en * .55, R - .082)]; V = np.vstack([np.c_[np.full(m, x), cy + rr * np.sin(a), cz + rr * np.cos(a)] for x, rr in prof]); o.add(mat, V, [(p, c, b) for p, b, c in izgara(4, m)], 'dokum')
    boru(o, mat, [(-.045, cy, cz), (.045, cy, cz)], .042, 'dokum', q, 12)
    for k in range(5):
        for s in (-.13, .13): b = k * 2 * np.pi / 5; p = f3((0, cy + .03 * np.sin(b), cz + .03 * np.cos(b))); e = f3((0, cy + (R - .095) * np.sin(b + s), cz + (R - .095) * np.cos(b + s))); boru(o, mat, [p, e], (.017, .012), 'dokum', q, 6, False)
    for x in ((-.062, .062) if on else (.07,)):
        rd = .145 if on else .11; k = max(12, int(28 * q)); a = np.linspace(0, 2 * np.pi, k, endpoint=False); V = np.vstack([np.c_[np.full(k, x + d), cy + c * np.sin(a), cz + c * np.cos(a)] for d, c in ((-.003, .055), (-.003, rd), (.003, rd), (.003, .055))]); o.add(mat, V, izgara(4, k), 'disk')
KD = f3((0, 1.085, .425)); KE = .62   # gösterge: ortası ve sürücüye doğru dikliği (Arac.kt ile aynı)
def gosterge(o, q):
    y, n = f3((0, np.sin(KE), np.cos(KE))), f3((0, np.cos(KE), -np.sin(KE))); p = lambda a, b, c: KD + f3((-a, 0, 0)) + y * b + n * c
    if q < .5: return
    V = f3([p(-.09, -.045, 0), p(.09, -.045, 0), p(.09, .045, 0), p(-.09, .045, 0)]); o.P.setdefault(92, []).append((np.c_[V, np.tile(n, (4, 1)), f3([(PX, PY + 128), (PX + 256, PY + 128), (PX + 256, PY), (PX, PY)]) / (G * 8)], np.array([(0, 1, 2), (0, 2, 3)])))
    kose = f3([p(a, b, c) for a in (-.096, .096) for b in (-.050, .050) for c in (-.030, -.0015)]); F = [(0, 1, 3), (0, 3, 2), (4, 6, 7), (4, 7, 5), (0, 4, 5), (0, 5, 1), (2, 3, 7), (2, 7, 6), (0, 2, 6), (0, 6, 4), (1, 5, 7), (1, 7, 3)]; o.add(70, kose, [f[::-1] for f in F], 'siyah', duz=True)
    for m, x in ((90, -.045), (91, .045)): o.add(m, f3([p(x - .0018, -.008, .003), p(x + .0018, -.008, .003), p(x + .0010, .031, .003), p(x - .0010, .031, .003)]), [(0, 1, 2), (0, 2, 3)], 'sinyal'); a = np.linspace(0, 2 * np.pi, 11)[:-1]; o.add(m, f3([p(x, 0, .004)] + [p(x + .005 * np.cos(t), .005 * np.sin(t), .0035) for t in a]), [(0, 1 + k, 1 + (k + 1) % 10) for k in range(10)], 'siyah')
WR, ZR, ZF = .315, -.70, .735; EK = f3((0, .43, -.20))   # çatal ekseni (geriye yatık)
def motor(q):
    o = M(); b = lambda *a, **k: boru(o, 0, *a, q, **k) if False else None
    tekerlek(o, 30, ZR, WR, WR, .085, q, False); tekerlek(o, 50, ZF, WR, WR, .062, q, True)
    # çatal, üçlü tabla, gidon, far, gösterge, aynalar
    ust = f3((0, 1.00, .415)); alt = f3((0, WR, ZF - .02)); d = alt - ust
    for s in (-1, 1):
        x = f3((s * .098, 0, 0)); boru(o, 70, [ust + x, ust + d * .55 + x], .022, 'krom', q, 10); boru(o, 70, [ust + d * .50 + x, alt + x], .030, 'celik', q, 10); boru(o, 70, egri([(0, 1.03, .40), (s * .10, 1.07, .37), (s * .26, 1.09, .31), (s * .39, 1.07, .25)], 10), .012, 'siyah', q, 8); boru(o, 70, [(s * .27, 1.089, .308), (s * .40, 1.068, .245)], .018, 'deri', q, 8)
        boru(o, 70, [(s * .26, 1.10, .335), (s * .39, 1.085, .305)], .006, 'krom', q, 5); boru(o, 70, egri([(s * .24, 1.09, .31), (s * .28, 1.18, .30), (s * .31, 1.235, .285)], 6), .006, 'siyah', q, 5); govde_x(o, 70, (s * .325, 1.265, .285), .062, .040, .014, 'siyah', q); kutu(o, 70, s * .325 - .05, 1.24, .270, s * .325 + .05, 1.29, .2712, 'ayna')
        boru(o, 70, [(s * .12, .93, .50), (s * .19, .93, .50)], .014, 'sinyal', q, 6)
    kutu(o, 70, -.125, .985, .37, .125, 1.012, .455, 'dokum'); kutu(o, 70, -.125, .80, .46, .125, .828, .545, 'dokum'); boru(o, 70, [(0, .93, .44), (0, .93, .50), (0, .93, .565), (0, .93, .585)], (.06, .098, .102, .092), 'siyah', q, 18); boru(o, 70, [(0, .93, .584), (0, .93, .597)], (.088, .070), 'far', q, 18)
    gosterge(o, q)
    camurluk(o, 70, ZF, WR, WR + .022, .058, .30, 2.35, 'boya', q)
    # gövde: şasi, depo, sele, kuyruk
    for s in (-1, 1):
        boru(o, 0, egri([(s * .03, .93, .40), (s * .13, .80, .22), (s * .15, .62, -.10), (s * .13, .46, -.26)], 9), .024, 'dokum', q, 8); boru(o, 0, egri([(s * .03, .84, .43), (s * .11, .55, .33), (s * .12, .30, .20), (s * .13, .27, -.12), (s * .13, .42, -.26)], 11), .019, 'dokum', q, 8)
        boru(o, 0, egri([(s * .13, .70, -.12), (s * .11, .76, -.42), (s * .07, .84, -.80)], 7), .015, 'dokum', q, 6); boru(o, 0, [(s * .12, .42, -.24), (s * .105, WR, ZR)], .030, 'celik', q, 8); boru(o, 0, [(s * .13, .34, -.14), (s * .25, .345, -.14)], .014, 'siyah', q, 7); boru(o, 0, [(s * .13, .47, -.45), (s * .24, .475, -.45)], .012, 'siyah', q, 6)
        boru(o, 0, [(s * .10, .82, -.86), (s * .17, .82, -.86)], .013, 'sinyal', q, 6)
    boru(o, 0, [(0, .60, -.20), (0, .74, -.36)], .042, 'boya', q, 10); [boru(o, 0, [(0, .60 + .14 * t - .008, -.20 - .16 * t), (0, .60 + .14 * t + .008, -.20 - .16 * t)], .050, 'krom', q, 10) for t in np.linspace(.1, .9, 6 if q > .5 else 2)]
    govde(o, 0, [(-.10, .84, .085, .075), (.0, .885, .125, .115), (.14, .905, .150, .135), (.27, .895, .135, .120), (.37, .87, .070, .075)], 'boya', q, 22, 2.6); boru(o, 0, [(0, 1.025, .15), (0, 1.045, .15)], .034, 'krom', q, 12)
    govde(o, 0, [(-.66, .865, .085, .030), (-.52, .855, .115, .045), (-.30, .815, .130, .050), (-.12, .825, .105, .050), (-.06, .845, .070, .035)], 'deri', q, 18, 3.); govde(o, 0, [(-.93, .885, .040, .022), (-.80, .865, .075, .045), (-.60, .81, .095, .045), (-.40, .765, .085, .040)], 'boya', q, 16, 2.6)
    kutu(o, 0, -.055, .855, -.945, .055, .895, -.925, 'stop'); boru(o, 0, [(0, .80, -.86), (0, .66, -.98)], .012, 'siyah', q, 6); V = f3([(-.09, .60, -1.0), (.09, .60, -1.0), (.09, .72, -.975), (-.09, .72, -.975)]); o.add(0, V, [(0, 2, 1), (0, 3, 2)], 'plaka', [(1, 1), (0, 1), (0, 0), (1, 0)]); o.add(0, V, [(0, 1, 2), (0, 2, 3)], 'siyah')
    camurluk(o, 0, ZR, WR, WR + .035, .085, .6, 1.9, 'siyah', q)
    # motor: karter, silindirler ve soğutma dilimleri, radyatör
    govde(o, 0, [(-.24, .42, .10, .10), (-.18, .42, .155, .135), (.10, .39, .160, .130), (.20, .38, .10, .09)], 'motor', q, 16, 4.); [boru(o, 0, [(s * .15, .41, z), (s * .182, .41, z)], (c, c * .9), 'dokum', q, 18) for s in (-1, 1) for z, c in ((-.10, .095), (.09, .070))]
    kutu(o, 0, -.135, .48, .03, .135, .70, .20, 'motor')
    for y in np.linspace(.50, .69, 9 if q > .5 else 0): kutu(o, 0, -.152, y, .012, .152, y + .008, .218, 'celik')
    kutu(o, 0, -.14, .70, .0, .14, .755, .21, 'dokum'); kutu(o, 0, -.15, .50, .30, .15, .76, .335, 'siyah')
    for x in np.linspace(-.135, .135, 10 if q > .5 else 0): kutu(o, 0, x - .003, .515, .334, x + .003, .745, .340, 'celik')
    # egzoz: dört boru, birleşme, susturucu (sağda)
    for x in (-.10, -.035, .035, .10): boru(o, 0, egri([(x, .66, .20), (x, .62, .29), (x * 1.0, .42, .285), (x * .8, .235, .16), (x * .3 + .05, .205, -.05)], 12), .018, 'egzoz', q, 7)
    boru(o, 0, egri([(.05, .205, -.05), (.10, .21, -.22), (.17, .29, -.40)], 7), .030, 'egzoz', q, 9); boru(o, 0, [(.17, .29, -.40), (.182, .325, -.47), (.205, .44, -.82), (.206, .445, -.84)], (.032, .055, .058, .046), 'krom', q, 14); boru(o, 0, [(.206, .4452, -.841), (.2065, .4455, -.846)], .032, 'siyah', q, 10)
    # zincir ve dişliler (solda), yan ayak
    for y in (.045, -.055): boru(o, 0, [(-.128, WR + y, ZR), (-.150, .41 + y * .7, -.14)], .008, 'siyah', q, 4)
    boru(o, 0, [(-.12, WR, ZR), (-.134, WR, ZR)], .075, 'celik', q, 16); boru(o, 0, [(-.12, .30, -.05), (-.24, .12, -.25)], .010, 'siyah', q, 5)
    return o
def govde_x(o, mat, c, a, b, d, sw, q):   # yassı elips (ayna kapağı)
    m = max(6, int(14 * q)); t = np.linspace(0, 2 * np.pi, m, endpoint=False); K = [(0, 1.), (.6, .95), (1., .55)]; V = np.vstack([np.c_[c[0] + a * k * np.cos(t), c[1] + b * k * np.sin(t), np.full(m, c[2] + d * z * 1.4)] for z, k in K] + [f3([(c[0], c[1], c[2] + d * 1.6), (c[0], c[1], c[2] - .001)])]); F = izgara(3, m); k = 3 * m; F += [(k, 2 * m + j, 2 * m + (j + 1) % m) for j in range(m)] + [(k + 1, (j + 1) % m, j) for j in range(m)]; o.add(mat, V, F, sw)
def camurluk(o, mat, cz, cy, R, en, a0, a1, sw, q):   # tekerleğin üstünü saran yay (açı: 0 öne, pi/2 yukarı)
    n = max(5, int(16 * q)); K = [(-1., -.030), (-.93, -.004), (-.5, .008), (0, .012), (.5, .008), (.93, -.004), (1., -.030)]; A_ = np.linspace(a0, a1, n); V = np.vstack([[(e * en, cy + (R + h) * np.sin(a), cz + (R + h) * np.cos(a)) for e, h in K] for a in A_]); m = len(K); F = []
    for i in range(n - 1):
        for j in range(m - 1): a, b, c, d = i * m + j, i * m + j + 1, (i + 1) * m + j + 1, (i + 1) * m + j; F += [(a, c, b), (a, d, c)]
    F += [(a, c, b) for a, b, c in F]; h = len(F) // 2; o.add(mat, V, F[:h], sw); o.add(mat, V, F[h:], 'siyah')
def yaz(ad, hal):
    P = []
    for mat in sorted({m for h in hal for m in h.P}):
        V, L, k = [], [], 0
        for h in hal:
            F_ = []
            for v, f in h.P.get(mat, []): V.append(v); F_.append(f + k); k += len(v)
            L.append(np.vstack(F_) if F_ else np.zeros((0, 3), int))
        P.append((mat, np.vstack(V), L))
    with open(f'{A}/{ad}.mdl', 'wb') as f:
        f.write(b'MDL2' + struct.pack('<i', len(P)))
        for m, v, L in P: assert len(v) < 65536; f.write(struct.pack('<5i', m, len(v), *(len(q) * 3 for q in L)) + v.astype('<f4').tobytes() + np.concatenate(L).astype('<u2').tobytes())
    print(ad, [(m, len(v), [len(q) for q in L]) for m, v, L in P])
yaz('motor', [motor(1.), motor(.62), motor(.36)])
# ---- ev kapısı: menteşe x=0'da, eni 1, boyu 1 (oyunda ölçeklenir); açık renk ahşap, oyunda evin rengine boyanır ----
W, H = 256, 448; yy, xx = np.mgrid[0:H, 0:W]; dam = np.sin(xx * .35 + 3 * np.sin(yy * .012) + r.normal(0, .5, (1, W)).cumsum(1) * .25) * .035 + r.normal(0, .018, (H, W)); a = 1 + dam; pan = [(30, 26, 226, 150), (30, 176, 122, 418), (134, 176, 226, 418)]
for x0, y0, x1, y1 in pan:
    d = np.minimum.reduce([xx - x0, x1 - xx, yy - y0, y1 - yy]).astype(float); ic = d > 0; a[ic & (d < 5)] *= .62; k = ic & (d >= 5) & (d < 13); a[k] *= (np.where((yy - y0 < 13) | (xx - x0 < 13), .80, 1.16))[k]; a[ic & (d >= 13)] *= 1.03
kir = np.clip((yy - 380) / 68, 0, 1) * .22 + (np.abs(xx - 128) > 122) * .15; im = np.dstack([a * (1 - kir) * c for c in (214, 208, 198)]); im[:, 0:2] *= .6; Image.fromarray(np.clip(im, 0, 255).astype('uint8')).filter(ImageFilter.GaussianBlur(.5)).save(f'{A}/kapi.jpg', quality=92)
V, F = [], []
def yuz(P, n, uv): k = len(V); V.extend([(*p, *n, *t) for p, t in zip(P, uv)]); F.extend([(k, k + 1, k + 2), (k, k + 2, k + 3)])
t = .024; u4 = [(0, 1), (1, 1), (1, 0), (0, 0)]
yuz([(0, 0, t), (1, 0, t), (1, 1, t), (0, 1, t)], (0, 0, 1), u4); yuz([(1, 0, -t), (0, 0, -t), (0, 1, -t), (1, 1, -t)], (0, 0, -1), [(1, 1), (0, 1), (0, 0), (1, 0)]); ken = [(.02, .5)] * 4
yuz([(1, 0, t), (1, 0, -t), (1, 1, -t), (1, 1, t)], (1, 0, 0), ken); yuz([(0, 0, -t), (0, 0, t), (0, 1, t), (0, 1, -t)], (-1, 0, 0), ken); yuz([(0, 1, t), (1, 1, t), (1, 1, -t), (0, 1, -t)], (0, 1, 0), ken)
kapi = np.array(V, float), np.array(F)
UV.clear(); UV['kol'] = (0, 0)
class K: P = {0: [kapi]}
kol = M(); G8 = G * 8
for s in (-1, 1): boru(kol, 1, [(.93, .47, s * t), (.93, .47, s * (t + .055))], .016, 'kol', 1, 8); boru(kol, 1, egri([(.93, .47, s * (t + .05)), (.90, .47, s * (t + .06)), (.82, .468, s * (t + .055))], 5), (.013, .013, .013, .012, .010), 'kol', 1, 8)
for m in kol.P: K.P[m] = [(np.c_[v[:, :3] * (1, .57, 1) + (0, .20, 0), v[:, 3:]], f) for v, f in kol.P[m]]
yaz('kapi', [K, K, K])
