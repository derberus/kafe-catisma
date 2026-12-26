# Büyük harita ("Meydan", 128 x 96 m): görüntü, çarpışma, doğuş ve bomba noktaları tek yerden üretilir. Kendi tasarımımız.
# Girdi: m2_bake.py, m2_shops.py, m2_props.py çıktıları ve Poly Haven (CC0) dokuları.
# Kullanım: python -P build_map2.py <ara klasör> <ph2> <assets> <Map2.kt> [ilk | liman | karli | ada | buyuk]   (ilk: 64 x 48 m'lik ilk harita, city.bin; liman: Demir Liman, city3.bin ve Map3.kt; karli: Karlı Üs, city4.bin ve Map4.kt; ada: Zehirli Ada, city5.bin ve Map5.kt)
# city2.bin: "CTY2", parça sayısı; parça: isim, bayrak, 6 float sınır, köşe sayısı, sıra sayısı,
#   bayrak: 0 düz, 1 delikli, 3 ince tel, 10 cephe kabartması (yakın), 11 aynı cephenin düz hâli (uzak), 20/21/22 eşyaların yakın/orta/uzak hâli, 5 uzak arazi ve 6 uzak deniz (konum x20), 7 ada zemini (köşe rengi = toprak, kum, parlaklık);
#   köşe 24 bayt (konum 3 short x200 + boş, normal 3 bayt + boş, uv 2 float, renk 3 bayt + boş), sıra (ushort, çift sayıya tamamlanır)
import sys, math, struct, os, numpy as np
from PIL import Image, ImageDraw, ImageFont, ImageFilter
IN, PH, A, KT = sys.argv[1:5]; ILK = 'ilk' in sys.argv[5:]; LIM = 'liman' in sys.argv[5:]; KAR = 'karli' in sys.argv[5:]; ADA = 'ada' in sys.argv[5:]; BUY = 'buyuk' in sys.argv[5:]; ORG = 0.; CELL, NX, NZ = (16, 4, 3) if ILK else (32, 40, 40) if BUY else (32, 5, 5) if ADA else (32, 4, 3); NODES = []; rng = np.random.default_rng(12); W, D = 128, 96
TEX = [('asphalt_02', 5.), ('concrete_pavers_02', 2.4), ('cobblestone_square', 2.6), ('pavement_02', 3.2), ('hangar_concrete_floor', 5.), ('factory_wall', 2.6), ('box_profile_metal_sheet', 2.6), ('container_side', 2.5),
       ('grey_plaster_03', 3.), ('worn_plaster_wall', 3.), ('brick_wall_09', 2.2), ('leafy_grass', 3.), ('painted_concrete_02', 3.), ('worn_planks', 2.), ('rusty_metal_02', 2.)]
T = {n: i for i, (n, _) in enumerate(TEX)}; TS = dict(TEX)
AS, KA, PK, TA, BE, FW, SA, KO, GP, WP, BR, CI, PC, TH, PA = [n for n, _ in TEX]
Q = {}; BOX, SOL, PROPS = [], [], []
f3 = lambda v: np.asarray(v, float)

# ---------------- Geometri ----------------
def add(tex, flag, P, N, U, C, I):
    """Köşeler ve sıra; merkezine göre 32 m'lik kareye yazılır."""
    P = f3(P).reshape(-1, 3); n = len(P); c = P.mean(0); K_ = CELL // 2 if tex in ('esya', 'esya2', 'esya3') and flag == 0 or flag in (8, 20, 21, 22) else CELL; q_ = CELL // K_; k = (tex, flag, int(np.clip(c[0] // K_, 0, NX * q_ - 1)), int(np.clip(c[2] // K_, 0, NZ * q_ - 1)))   # eşyalar daha küçük bölgelere ayrılır
    N = np.broadcast_to(f3(N), (n, 3)); C = np.broadcast_to(f3(C), (n, 3)); Q.setdefault(k, []).append((np.hstack([P, N, f3(U).reshape(-1, 2), C]), np.asarray(I, int).ravel()))
def quad(tex, a, b, c, d, uv=None, col=(1, 1, 1), flag=0, n=None):
    a, b, c, d = map(f3, (a, b, c, d))
    if n is None: n = np.cross(b - a, d - a); n = n / (np.linalg.norm(n) + 1e-12)
    if uv is None:
        s = TS.get(tex, 1.); w = np.linalg.norm(b - a) / s; h = np.linalg.norm(d - a) / s; o = ((a[0] + a[2]) / s) % 1; uv = [(o, h), (o + w, h), (o + w, 0), (o, 0)]
    add(tex, flag, [a, b, c, d], n, uv, col, [0, 1, 2, 0, 2, 3])
def vbox(tex, x0, y0, z0, x1, y1, z1, col=(1, 1, 1), skip='b', uv=None, flag=0):
    F = dict(s=[(x0, y0, z1), (x1, y0, z1), (x1, y1, z1), (x0, y1, z1)], n=[(x1, y0, z0), (x0, y0, z0), (x0, y1, z0), (x1, y1, z0)], e=[(x1, y0, z1), (x1, y0, z0), (x1, y1, z0), (x1, y1, z1)],
             w=[(x0, y0, z0), (x0, y0, z1), (x0, y1, z1), (x0, y1, z0)], t=[(x0, y1, z1), (x1, y1, z1), (x1, y1, z0), (x0, y1, z0)], b=[(x0, y0, z0), (x1, y0, z0), (x1, y0, z1), (x0, y0, z1)])
    for k, q in F.items():
        if k not in skip: quad(tex, *q, uv=uv, col=col, flag=flag)
def lathe(tex, x, z, prof, col=(1, 1, 1), n=16, uv=None):
    s = TS.get(tex, 1.); t = np.linspace(0, 2 * np.pi, n + 1); L = 0
    for (y0, r0), (y1, r1) in zip(prof, prof[1:]):
        l = math.hypot(y1 - y0, r1 - r0) + 1e-9; ny = (r0 - r1) / l; nh = (y1 - y0) / l; c, q = np.cos(t), np.sin(t); r = max(r0, r1)
        P = np.vstack([np.stack([x + r0 * c, 0 * c + y0, z + r0 * q], 1), np.stack([x + r1 * c, 0 * c + y1, z + r1 * q], 1)]); N = np.stack([nh * c, 0 * c + ny, nh * q], 1); u = t * r / s
        U = np.vstack([np.stack([u, 0 * u - L / s], 1), np.stack([u, 0 * u - (L + l) / s], 1)]); i = np.arange(n); m = n + 1
        if uv: U[:] = uv
        add(tex, 0, P, np.vstack([N, N]), U, col, np.stack([i, i + 1, i + 1 + m, i, i + 1 + m, i + m], 1)); L += l
def tube(tex, pts, r, col=(1, 1, 1), n=6, r2=None, flag=0, uv=None):
    pts = [f3(p) for p in pts]; s = TS.get(tex, 1.); m = len(pts); t = np.linspace(0, 2 * np.pi, n + 1); P, N, U, L = [], [], [], 0
    for i, p in enumerate(pts):
        d = pts[min(i + 1, m - 1)] - pts[max(i - 1, 0)]; d /= np.linalg.norm(d); a = np.cross(d, (0, 1., 0) if abs(d[1]) < .9 else (1., 0, 0)); a /= np.linalg.norm(a); b = np.cross(a, d); q = np.cos(t)[:, None] * a + np.sin(t)[:, None] * b
        rr = r if r2 is None else r + (r2 - r) * i / (m - 1); P.append(p + q * rr); N.append(q); U.append(np.stack([t * r / s, 0 * t + L / s], 1)); L += np.linalg.norm(pts[min(i + 1, m - 1)] - p)
    k = n + 1; j = np.arange(n); I = [np.stack([i * k + j, i * k + j + 1, i * k + k + j + 1, i * k + j, i * k + k + j + 1, i * k + k + j], 1) for i in range(m - 1)]; U = np.vstack(U)
    if uv: U[:] = uv
    add(tex, flag, np.vstack(P), np.vstack(N), U, col, np.vstack(I))

# ---------------- Çarpışma ve kutular ----------------
def solid(x0, y0, z0, x1, y1, z1): SOL.append((min(x0, x1), y0, min(z0, z1), max(x0, x1), y1, max(z0, z1)))
def B(tex, x0, y0, z0, x1, y1, z1, col=(170, 170, 170), s=1): BOX.append((min(x0, x1), y0, min(z0, z1), max(x0, x1), y1, max(z0, z1), (int(col[0]) << 16) | (int(col[1]) << 8) | int(col[2]), 20 + T[tex] if isinstance(tex, str) else tex, s))
def ground(tex, x0, z0, x1, z1, top, col=(170, 170, 170)): B(tex, x0, -.15, z0, x1, top, z1, col)

# ---------------- Dokular ----------------
def norm(im, lum, sat=1., tint=None):
    a = np.asarray(im.convert('RGB')).astype(float) / 255; g = a.mean(2, keepdims=True); a = g + (a - g) * sat; a *= lum / a.mean()
    if tint: a *= f3(tint)
    return Image.fromarray((np.clip(a, 0, 1) * 255).astype('u1'))
def out(im, name, q=85): im.save(f'{A}/tex/{name}', quality=q)
for n, px, lum, sat, tint in ((KA, 1024, .47, .45, None), (TA, 1024, .46, .7, None), (PK, 512, .45, .55, None), (BE, 1024, .52, .4, None), (FW, 512, .47, .30, None), (SA, 512, .50, .10, None), (KO, 512, .62, 0., None), (GP, 512, .52, .6, None), (WP, 1024, .48, .8, None), (BR, 512, .42, .8, None), (CI, 512, .36, .9, None)):
    out(norm(Image.open(f'{PH}/tex/{n}.jpg').resize((px, px), Image.LANCZOS), lum, sat, tint), n + '.jpg', 82)
if True:   # iç duvar sıvası: rulo izli düz boya, dikişsiz
    f_ = np.fft.fft2(np.random.default_rng(3).normal(size=(512, 512))); q_ = np.hypot(*np.meshgrid(np.fft.fftfreq(512), np.fft.fftfreq(512))) + 1e-4; g_ = lambda a, b: (lambda z: z / z.std())(np.real(np.fft.ifft2(f_ * np.exp(-(q_ / b) ** 2) * (1 - np.exp(-(q_ / a) ** 2)))))
    out(Image.fromarray(np.repeat((158 + 1.1 * g_(.06, .24) + 1.6 * g_(.002, .012))[..., None], 3, 2).clip(0, 255).astype('u1')), 'ic_duvar.jpg', 88)
# cephe takımları: 4 x 2 kare
APN = ['kapi', 'duvar', 'genis', 'cift', 'dar', 'ust', 'kapi2', 'serit']; FPN = ['garajL', 'garajR', 'duvar', 'genis', 'uzun', 'kemer', 'kapi', 'serit']; STY = dict(sari=APN, gri=APN, kiremit=APN, tugla=APN, fabrika=FPN); PAN = {}
def relief(d, wm, u0, v0, u1, v1):
    """Derinlik haritasından az üçgenli kabartma: aynı derinlikteki kareler birleştirilir, basamak kenarlarına yan yüz konur."""
    g = 30; d = np.median(d.reshape(g, d.shape[0] // g, -1, 2).transpose(0, 2, 1, 3).reshape(g, d.shape[1] // 2, -1), 2); d = np.round(d / .05) * .05; d[np.abs(d) < .045] = 0; d = np.clip(d, -.25, .2); h, w = d.shape; P, N, U, I = [], [], [], []
    def q(p, n, uv): k = len(P); P.extend(p); N.extend([n] * 4); U.extend(uv); I.extend([k, k + 1, k + 2, k, k + 2, k + 3])
    X = lambda i: i / w * wm; Y = lambda j: 3. - j / h * 3.; uu = lambda i: u0 + (u1 - u0) * i / w; vv = lambda j: v0 + (v1 - v0) * j / h; used = np.zeros((h, w), bool)
    for j in range(h):
        for i in range(w):
            if used[j, i]: continue
            e = i
            while e < w and d[j, e] == d[j, i] and not used[j, e]: e += 1
            f = j + 1
            while f < h and (d[f, i:e] == d[j, i]).all() and not used[f, i:e].any(): f += 1
            used[j:f, i:e] = True; z = d[j, i]; q([(X(i), Y(f), z), (X(e), Y(f), z), (X(e), Y(j), z), (X(i), Y(j), z)], (0, 0, 1), [(uu(i), vv(f)), (uu(e), vv(f)), (uu(e), vv(j)), (uu(i), vv(j))])
    def runs(a, b):   # komşu sıralar arasındaki basamaklar, birleşik
        k = 0
        while k < len(a):
            if a[k] == b[k]: k += 1; continue
            e = k
            while e < len(a) and a[e] == a[k] and b[e] == b[k]: e += 1
            yield k, e, a[k], b[k]; k = e
    for i in range(1, w):
        for j0, j1, a, b in runs(d[:, i - 1], d[:, i]):
            s = 1 if a > b else -1; o = .35 * s; q([(X(i), Y(j1), max(a, b)), (X(i), Y(j1), min(a, b)), (X(i), Y(j0), min(a, b)), (X(i), Y(j0), max(a, b))], (s, 0, 0), [(uu(i - o), vv(j1)), (uu(i - o), vv(j1)), (uu(i - o), vv(j0)), (uu(i - o), vv(j0))])
    for j in range(1, h):
        for i0, i1, a, b in runs(d[j - 1], d[j]):
            s = -1 if a > b else 1; o = .35 * s; q([(X(i0), Y(j), max(a, b)), (X(i1), Y(j), max(a, b)), (X(i1), Y(j), min(a, b)), (X(i0), Y(j), min(a, b))], (0, s, 0), [(uu(i0), vv(j + o)), (uu(i1), vv(j + o)), (uu(i1), vv(j + o)), (uu(i0), vv(j + o))])
    q([(0, 0, -.27), (wm, 0, -.27), (wm, 3, -.27), (0, 3, -.27)], (0, 0, 1), [(u0, v1), (u1, v1), (u1, v0), (u0, v0)])   # arka plaka
    return f3(P), f3(N), f3(U), np.array(I)
tone = lambda st, im: norm(im, np.asarray(im).mean() / 255 * (.93 if st == 'sari' else 1), .62 if st == 'sari' else .85)
for st, ns in STY.items():
    at = Image.new('RGB', (2048, 1024), (120, 115, 108))
    for i, n in enumerate(ns):
        x, y = i % 4 * 512, i // 4 * 512; e = 1.5
        if n == 'garajR': continue
        if n == 'serit':
            for k, (p, yy, hh) in enumerate((('crown', 0, 128), ('cornice', 136, 32), ('base', 176, 128))): at.paste(Image.open(f'{IN}/{st}_serit_{p}.png').convert('RGB').resize((512, hh), Image.LANCZOS), (x, y + yy)); PAN[st, p] = (x / 2048 + .0008, (y + yy + 1) / 1024, (x + 511) / 2048, (y + yy + hh - 1) / 1024)
            continue
        w = 1024 if n == 'garajL' else 512; at.paste(tone(st, Image.open(f'{IN}/{st}_{n}.png').convert('RGB')), (x, y)); PAN[st, n] = relief(np.load(f'{IN}/{st}_{n}.npy'), 3. * w / 512, (x + e) / 2048, (y + e) / 1024, (x + w - e) / 2048, (y + 512 - e) / 1024)
    out(at, f'c_{st}.jpg', 86)
at = Image.new('RGB', (2048, 1024))
for k in range(4): at.paste(Image.open(f'{IN}/dukkan_{k}.png').convert('RGB'), (k % 2 * 1024, k // 2 * 512))
out(at, 'c_dukkan.jpg', 88)
# eşya atlası: 4 x 4 kare; resimlere köşe karartması işlenir
EL = [('bariyer', 'concrete_road_barrier_02', '', .50), ('lamba', 'street_lamp_01', '', 0), ('cop', 'metal_trash_can', '', 0), ('klima', 0, '', 0), ('pano', 'utility_box_02', '', 0), ('ortulu', 'covered_car', '', 0), ('varil', 'barrel_03', '', 0), ('sandik', 'wooden_crate_02', '', .36),
      ('asker', 0, '', 0), ('kepenk', 'rollershutter_door', '', 0), ('sandikb', 0, '', 0), ('merdiven1', 'modular_fire_escape', '_01', .22), ('merdiven2', 'modular_fire_escape', '_02', .22), ('saksi', 'planter_box_02', '', 0), ('lastik', 'old_tyre', '', .2), ('renk', None, '', 0)]
CEL = {}; MOD = {}; at = Image.new('RGB', (2048, 2048)); SW = dict(koyu=(46, 48, 52), acik=(205, 204, 198), beyaz=(235, 235, 230), kirmizi=(168, 40, 32), sari=(214, 160, 40), mavi=(40, 74, 128), siyah=(20, 20, 22), yesil=(52, 84, 58), kum=(188, 170, 138), pas=(120, 74, 48), gri=(128, 128, 126), su=(70, 104, 110), isik=(255, 240, 205), tahta=(150, 112, 74), bordo=(110, 28, 34), krem=(222, 208, 176)); SWU = {}
for i, (n, m, suf, lum) in enumerate(EL):
    x, y = i % 4 * 512, i // 4 * 512; CEL[n] = (x / 2048, y / 2048)
    if m == 0:   # önden, üstten ve yandan pişirilmiş kutu
        l, h, s = np.load(f'{IN}/b_{n}.npy'); CR = dict(klima=((.015, 0, .97, .53), (.02, .3, .96, .87), (.1, 0, .8, .53)), sandikb=((.07, .02, .93, .98), (.06, .02, .94, .98), (.06, .03, .94, .95)), asker=((.02, .03, .98, .97),) * 3)[n]; R_ = []
        for v, cr, (a, b, w, hh) in zip(('on', 'ust', 'yan'), CR, ((0, 0, 512, 208), (0, 212, 512, 160), (0, 376, 256, 136))):
            im = Image.open(f'{IN}/b_{n}_{v}.png').convert('RGB'); im = im.crop(tuple(int(c * q) for c, q in zip(cr, im.size * 2))).resize((w, hh), Image.LANCZOS); at.paste(im, (x + a, y + b)); R_.append(((x + a + 1) / 2048, (y + b + 1) / 2048, (x + a + w - 1) / 2048, (y + b + hh - 1) / 2048))
        if n == 'klima': l, h, s = .78, .50, .30
        X, Z = l / 2 * .98, s / 2 * .97; V_ = []
        for (o_, e_, u_, n_), (u0, v0, u1, v1) in (((((-X, 0, Z)), (2 * X, 0, 0), (0, h, 0), (0, 0, 1)), R_[0]), (((X, 0, -Z), (-2 * X, 0, 0), (0, h, 0), (0, 0, -1)), R_[0]), (((X, 0, Z), (0, 0, -2 * Z), (0, h, 0), (1, 0, 0)), R_[2]), (((-X, 0, -Z), (0, 0, 2 * Z), (0, h, 0), (-1, 0, 0)), R_[2]), (((-X, h, Z), (2 * X, 0, 0), (0, 0, -2 * Z), (0, 1, 0)), R_[1]), (((-X, 0, -Z), (2 * X, 0, 0), (0, 0, 2 * Z), (0, -1, 0)), R_[1])):
            for a, b, u, v in ((0, 0, u0, v1), (1, 0, u1, v1), (1, 1, u1, v0), (0, 1, u0, v0)): V_.append((*(f3(o_) + f3(e_) * a + f3(u_) * b), *n_, u, v))
        MOD[n] = (f3(V_), (np.arange(6)[:, None] * 4 + [0, 1, 2, 0, 2, 3]).ravel()); print('kutu', n, l, h, s); continue
    if m is None:
        for k, (c, v) in enumerate(SW.items()):
            a, b = x + k % 4 * 128, y + k // 4 * 128; g = np.asarray(Image.fromarray((rng.random((16, 16)) * 255).astype('u1')).resize((128, 128), Image.BICUBIC), float)[..., None] / 255; at.paste(Image.fromarray((f3(v) * (.86 + .2 * g)).clip(0, 255).astype('u1')), (a, b)); SWU[c] = ((a + 64) / 2048, (b + 64) / 2048)
        continue
    d = Image.open(f'{PH}/{m}/textures/{m}{suf}_diff_1k.jpg').convert('RGB'); ap = f'{PH}/{m}/textures/{m}{suf if suf != "_graffiti" else ""}_arm_1k.jpg'; ao = np.asarray(Image.open(ap).convert('RGB').resize(d.size))[..., :1] / 255.
    a = np.asarray(d) * (.35 + .65 * ao); g_ = a.mean(2, keepdims=True); a = g_ + (a - g_) * (.55 if n == 'sandik' else 1.); a = a * (lum * 255 / a.mean()) if lum else a; y_ = a.mean(2, keepdims=True); a = a * np.minimum(1, y_.mean() * 1.45 / np.maximum(y_, 1)) if n.startswith('sandik') else a; at.paste(Image.fromarray(a.clip(0, 255).astype('u1')).resize((512, 512), Image.LANCZOS), (x, y))
out(at, 'esya.jpg', 88)
for f in os.listdir(IN):
    if f.startswith('p_') and f.endswith('.npz'):
        z = np.load(f'{IN}/{f}'); v = z['v'].astype(float); n = f[2:-4]; base = {'merdiven': 'merdiven1'}.get(n.split('_')[0], n)
        if n.startswith('merdiven_platform_') and 'railing' not in n: base = 'merdiven2'
        if n.startswith('cali') or n in ('klima', 'asker'): continue
        r = v[:, 6:8] % 1.0001
        r = np.clip(r, .003, .997) / 4 + CEL[base]
        if n == 'lamba':
            for mi, c in ((1, 'krem'), (2, 'isik')): r[np.repeat(z['m'] == mi, 3)] = SWU[c]
        v[:, 6:8] = r; u, ix = np.unique(v.round(4), axis=0, return_inverse=True); c = (u[:, :3].min(0) + u[:, :3].max(0)) / 2
        if not n.startswith('merdiven'): u[:, 0] -= c[0]; u[:, 2] -= c[2]; u[:, 1] -= u[:, 1].min()
        MOD[n] = (u, ix.ravel())
def put(n, x, y, z, yaw=0., s=1., col=(1, 1, 1), sc=None, rx=0.):
    """Eşyayı koyar; yaw derece."""
    v, I = MOD[n]; P = v[:, :3] * (f3(sc) if sc is not None else s); N = v[:, 3:6]
    if rx: a = math.radians(rx); R = np.array([[1, 0, 0], [0, math.cos(a), -math.sin(a)], [0, math.sin(a), math.cos(a)]]); P = P @ R.T; N = N @ R.T
    a = math.radians(yaw); R = np.array([[math.cos(a), 0, math.sin(a)], [0, 1, 0], [-math.sin(a), 0, math.cos(a)]]); add('esya', 0, P @ R.T + (x, y, z), N @ R.T, v[:, 6:8], col, I)
def cbox(c, *a, **k): u = SWU[c]; vbox('esya', *a, uv=[u] * 4, **k)
# yaprak kümesi: gerçek yaprak fotoğrafları (shrub_03 dokusundan kesilir)
sh = Image.open(f'{PH}/shrub_03/textures/shrub_03_diff_1k.jpg').convert('RGB'); ms = Image.new('L', sh.size); md = ImageDraw.Draw(ms)
for k in 'abcd':
    v = np.load(f'{IN}/p_cali_{k}.npz')['v'][:, 6:8].reshape(-1, 3, 2) * 1024
    for t in v:
        if np.ptp(t, axis=0).max() < 260: md.polygon([tuple(p) for p in t], fill=255)
LEAF = []
for x0, y0, x1, y1 in ((40, 60, 270, 320), (320, 110, 530, 370), (40, 330, 330, 650), (460, 370, 610, 600), (290, 620, 430, 810), (470, 640, 790, 930), (50, 740, 240, 930)):
    c = sh.crop((x0, y0, x1, y1)).convert('RGBA'); c.putalpha(ms.crop((x0, y0, x1, y1))); a = np.asarray(c).astype(float).copy(); g = a[..., :3].mean(2, keepdims=True); a[..., :3] = (g * .25 + a[..., :3] * .75) * (.66, .70, .46); LEAF.append(Image.fromarray(a.clip(0, 255).astype('u1')))
lf = Image.new('RGBA', (1024, 1024), (70, 84, 34, 0)); ld = ImageDraw.Draw(lf)
for tw in range(34):
    a = rng.uniform(0, 2 * math.pi); q = np.array([512., 512.]) + rng.uniform(-60, 60, 2); dd = np.array([math.cos(a), math.sin(a)])
    for k in range(int(rng.integers(10, 16))):
        q2 = q + dd * 27; r_ = rng.uniform(-.25, .25); dd = np.array([dd[0] * math.cos(r_) - dd[1] * math.sin(r_), dd[0] * math.sin(r_) + dd[1] * math.cos(r_)]); ld.line((*q, *q2), fill=(66, 52, 36, 255), width=max(2, 6 - k // 3)); q = q2
        for s_ in (-1, 1):
            l = LEAF[rng.integers(len(LEAF))]; h = int(rng.uniform(58, 100)); l = l.resize((max(8, h * l.width // l.height), h), Image.LANCZOS).rotate(math.degrees(-math.atan2(dd[1], dd[0])) + 90 - s_ * rng.uniform(25, 75) + 0, expand=True, resample=Image.BICUBIC); b = rng.uniform(.55, 1.25)
            z = np.asarray(l).astype(float).copy(); z[..., :3] *= b; l = Image.fromarray(z.clip(0, 255).astype('u1')); lf.alpha_composite(l, tuple(int(v) for v in np.clip(q - (l.width / 2, l.height / 2), 0, 1023 - max(l.size))))
a_ = np.asarray(lf).copy(); m_ = a_[..., 3] > 90; a_[..., 3] = m_ * 255; a_[~m_, :3] = a_[m_, :3].mean(0); Image.fromarray(a_).resize((512, 512), Image.LANCZOS).save(A + '/tex/yaprak.png', optimize=True)
# işaret boyaları (delikli resim): 4 x 2 kare  A B A> B> / şerit, yaya, tarama, ok
def paint(im, k):   # aşınmış boya
    a = np.asarray(im).astype(float).copy(); h, w = a.shape[:2]; n = sum(np.asarray(Image.fromarray((np.random.default_rng(k + q).random((max(2, h // s), max(2, w // s))) * 255).astype('u1')).resize((w, h), Image.BICUBIC), float) / 255 * g for q, (s, g) in enumerate(((4, .45), (16, .3), (64, .25)))); a[..., 3] *= n > .33; a[..., :3] *= (.72 + .4 * n)[..., None]; return Image.fromarray(a.clip(0, 255).astype('u1'))
IS = Image.new('RGBA', (1024, 512), (200, 198, 190, 0)); ISU = {}; F = lambda s: ImageFont.truetype('C:/Windows/Fonts/arialbd.ttf', s)
def cell(n, i, draw, col=(222, 220, 212)):
    im = Image.new('RGBA', (256, 256), (*col, 0)); draw(ImageDraw.Draw(im), (*col, 255)); IS.paste(paint(im, 50 + i), (i % 4 * 256, i // 4 * 256)); x, y = i % 4 / 4, i // 4 / 2; e = .003; ISU[n] = [(x + e, y + .5 - e), (x + .25 - e, y + .5 - e), (x + .25 - e, y + e), (x + e, y + e)]
RED = (196, 52, 40)
for i, L in enumerate('AB'):
    cell(L, i, lambda d, c: (d.ellipse((10, 10, 246, 246), outline=c, width=16), d.text((128, 130), L, font=F(170), fill=c, anchor='mm')), RED)
    cell(L + '>', 2 + i, lambda d, c: (d.text((66, 128), L, font=F(150), fill=c, anchor='mm'), d.polygon([(130, 108), (190, 108), (190, 74), (250, 128), (190, 182), (190, 148), (130, 148)], fill=c)), RED)
cell('serit', 4, lambda d, c: d.rectangle((0, 0, 255, 255), fill=c)); cell('tara', 5, lambda d, c: [d.polygon([(x, 0), (x + 34, 0), (x - 222, 256), (x - 256, 256)], fill=c) for x in range(0, 560, 68)], (214, 160, 40)); cell('ok', 6, lambda d, c: (d.rectangle((112, 90, 144, 250), fill=c), d.polygon([(128, 4), (180, 96), (76, 96)], fill=c)))
cell('P', 7, lambda d, c: d.text((128, 130), 'P', font=F(230), fill=c, anchor='mm')); IS.save(A + '/tex/isaret.png', optimize=True)
def mark(n, x0, z0, x1, z1, y, rot=0): u = ISU[n]; u = u[rot:] + u[:rot]; quad('isaret', (x0, y, z1), (x1, y, z1), (x1, y, z0), (x0, y, z0), uv=u, flag=1)
def sign(n, x, y, z, face, w=1.6, h=1.6): o, e, nn = AX[face]; o_ = f3((x, y, z)) + f3(nn) * .02; e = f3(e); quad('isaret', o_ - e * w / 2, o_ + e * w / 2, o_ + e * w / 2 + (0, h, 0), o_ - e * w / 2 + (0, h, 0), uv=ISU[n], flag=1)
# gökyüzü: gerçek HDR fotoğraf, güneşi oyunun güneşine döndürülür
def rgbe(p):
    b = open(p, 'rb').read(); i = b.index(b'\n\n') + 2; j = b.index(b'\n', i); h, w = [int(v) for v in b[i:j].split()[1::2]]; p = j + 1; o = np.zeros((h, w, 4), 'u1')
    for y in range(h):
        assert b[p] == 2 and b[p + 1] == 2; p += 4
        for c in range(4):
            x = 0
            while x < w:
                n = b[p]; p += 1
                if n > 128: o[y, x:x + n - 128, c] = b[p]; x += n - 128; p += 1
                else: o[y, x:x + n, c] = np.frombuffer(b, 'u1', n, p); x += n; p += n
    return o[..., :3] * np.ldexp(1., o[..., 3:].astype(int) - 136)
hd = rgbe(PH + '/sky/sky2k.hdr'); SUN = f3((.5145, .7409, .4322)); H_, W_ = hd.shape[:2]; lum = hd.mean(2); sy, sx = np.unravel_index(np.argmax(lum), lum.shape); print('gunes yukseklik', 90 - (sy + .5) / H_ * 180)
tx = (math.atan2(SUN[0], -SUN[2]) / 2 / math.pi % 1) * W_; hd = np.roll(hd, int(round(tx - sx)), 1)[:H_ // 2]; k = .62 / np.median(hd[:, :, 1]); s_ = hd * k; s_ = np.where(s_ < .75, s_, .75 + .25 * (1 - np.exp(-(s_ - .75) / .35))); s_ = np.clip(s_, 0, 1) ** (1 / 1.35)
hz = np.linspace(0, 1, H_ // 2)[:, None, None] ** 6; s_ = s_ * (1 - hz * .55) + f3((.78, .84, .91)) * hz * .55; out(Image.fromarray((s_ * 255).astype('u1')), 'sky2.jpg', 90)

# ---------------- Binalar ----------------
# yüz: (başlangıç seçimi, sağa yön, dışa yön)
AX = dict(s=(None, (1, 0, 0), (0, 0, 1)), n=(None, (-1, 0, 0), (0, 0, -1)), e=(None, (0, 0, -1), (1, 0, 0)), w=(None, (0, 0, 1), (-1, 0, 0)))
def put_panel(st, n, o, e, nn, y, wd=3., col=(1, 1, 1)):
    P, N, U, I = PAN[st, n]; w0 = P[:, 0].max(); e, nn = f3(e), f3(nn); X = np.minimum(P[:, 0], wd) if wd < w0 else P[:, 0]; U = U.copy()
    if wd < w0: U[:, 0] = np.minimum(U[:, 0], U[:, 0].min() + np.ptp(U[:, 0]) * wd / w0)
    R = np.stack([e, (0, 1, 0), nn]); add('c_' + st, 10, f3(o) + X[:, None] * e + (P[:, 1:2] + y) * f3((0, 1, 0)) + P[:, 2:3] * nn, N @ R, U, col, I)
    # Uzaktan bakış: aynı resim tek düz yüzde (24 m'den ötede kabartma fark edilmez)
    b, v0, v1 = f3(o) + (0, y, 0), U[:, 1].min(), U[:, 1].max(); up = f3((0, 3, 0)); w = min(wd, w0); quad('c_' + st, b, b + e * w, b + e * w + up, b + up, uv=[(U[:, 0].min(), v1), (U[:, 0].max(), v1), (U[:, 0].max(), v0), (U[:, 0].min(), v0)], col=col, flag=11, n=nn)
def strip(st, p, o, e, nn, L, y, h, d0, d1, col=(1, 1, 1)):
    u0, v0, u1, v1 = PAN[st, p]; o, e, nn = f3(o), f3(e), f3(nn); x = 0
    while x < L - .01:
        w = min(3., L - x); u = u0 + (u1 - u0) * w / 3; a, b = o + e * x, o + e * (x + w); up = lambda t: f3((0, y + t, 0)); t = 'c_' + st; m = (v0 + v1) / 2
        quad(t, a + up(0) + nn * d0, b + up(0) + nn * d0, b + up(h) + nn * d1, a + up(h) + nn * d1, uv=[(u0, v1), (u, v1), (u, v0), (u0, v0)], col=col); quad(t, a + up(h) + nn * d1, b + up(h) + nn * d1, b + up(h) - nn * .1, a + up(h) - nn * .1, uv=[(u0, v0 + .004), (u, v0 + .004), (u, v0), (u0, v0)], col=col, n=(0, 1, 0))
        quad(t, a + up(0) - nn * .02, b + up(0) - nn * .02, b + up(0) + nn * d0, a + up(0) + nn * d0, uv=[(u0, v1), (u, v1), (u, v1 - .004), (u0, v1 - .004)], col=[c * .7 for c in col], n=(0, -1, 0)); x += w
SHOPN = 0
def shop(k, o, e, nn, awn=None):
    o, e, nn = f3(o), f3(e), f3(nn); u0, v0 = k % 2 * .5 + .001, k // 2 * .5 + .002; V = lambda y: v0 + (.5 - .004) * (1 - y / 3); U = lambda x: u0 + .498 * x / 6; p = lambda x, y, d: o + e * x + f3((0, y, 0)) + nn * d; t = 'c_dukkan'
    def r(x0, y0, x1, y1, d): quad(t, p(x0, y0, d), p(x1, y0, d), p(x1, y1, d), p(x0, y1, d), uv=[(U(x0), V(y0)), (U(x1), V(y0)), (U(x1), V(y1)), (U(x0), V(y1))])
    r(0, 0, .2, 2.4, .02); r(5.8, 0, 6, 2.4, .02); r(.2, 0, 5.8, 2.4, -.12); r(0, 2.4, 6, 3, .14)
    quad(t, p(.2, 0, .02), p(.2, 0, -.12), p(.2, 2.4, -.12), p(.2, 2.4, .02), uv=[(U(.1), V(0)), (U(.15), V(0)), (U(.15), V(2.4)), (U(.1), V(2.4))]); quad(t, p(5.8, 0, -.12), p(5.8, 0, .02), p(5.8, 2.4, .02), p(5.8, 2.4, -.12), uv=[(U(5.85), V(0)), (U(5.9), V(0)), (U(5.9), V(2.4)), (U(5.85), V(2.4))])
    quad(t, p(0, 2.4, -.12), p(6, 2.4, -.12), p(6, 2.4, .14), p(0, 2.4, .14), uv=[(U(0), V(2.42)), (U(6), V(2.42)), (U(6), V(2.46)), (U(0), V(2.46))], col=(.55, .55, .55))
    if awn:   # çizgili tente
        for i in range(12):
            c = SWU[awn[i % 2]]; a, b = .1 + i * .4833, .1 + (i + 1) * .4833
            quad('esya', p(a, 2.12, 1.25), p(b, 2.12, 1.25), p(b, 2.62, .15), p(a, 2.62, .15), uv=[c] * 4); quad('esya', p(a, 1.92, 1.26), p(b, 1.92, 1.26), p(b, 2.12, 1.25), p(a, 2.12, 1.25), uv=[c] * 4); quad('esya', p(b, 2.10, 1.24), p(a, 2.10, 1.24), p(a, 2.60, .15), p(b, 2.60, .15), uv=[c] * 4, col=(.6, .6, .6))
        for x in (.12, 5.88): tube('esya', [p(x, 2.3, .15), p(x, 2.12, 1.22)], .018, uv=SWU['koyu'], n=4)
def block(x0, z0, x1, z1, st, fl, faces='nsew', g={}, col=(1, 1, 1), win=None, ac=.13):
    """Bina: her yüzde 3 m'lik paneller. g: yüz -> zemin kat dizilimi (K kapı, D duvar, P pencere, Z kapı+pencere, G garaj(2), 0-3 dükkân(2))."""
    f = st == 'fabrika'; h = fl * 3; solid(x0, 0, z0, x1, h, z1); ch, cd = (.32, .13) if f else (.75, .33)
    for k in faces:
        _, e, nn = AX[k]; L = (x1 - x0) if k in 'ns' else (z1 - z0); o = f3(dict(s=(x0, 0, z1), n=(x1, 0, z0), e=(x1, 0, z1), w=(x0, 0, z0))[k]); nc = math.ceil(L / 3 - .01); pat = g.get(k, '')
        i = 0; j = 0
        while i < nc:   # zemin kat
            t = pat[j] if j < len(pat) else ('P' if rng.random() < .45 else 'D'); j += 1; p = o + f3(e) * i * 3; wd = min(3., L - i * 3)
            if t in '0123' and i + 1 < nc: shop(int(t), p, e, nn, [None, ('yesil', 'beyaz'), ('bordo', 'krem'), None, ('mavi', 'beyaz')][(i + int(t)) % 5]); i += 2; continue
            if t == 'G' and i + 1 < nc: put_panel(st, 'garajL', p, e, nn, 0, 6., col); i += 2; continue
            put_panel(st, dict(K='kapi', D='duvar', P='genis', Z='kapi' if f else 'kapi2').get(t, 'duvar') if wd > 2.9 else 'duvar', p, e, nn, 0, wd, col); i += 1
        kinds = (win or {}).get(k) or [str(rng.choice(['genis', 'cift', 'dar', 'genis', 'cift'] if not f else ['uzun', 'genis', 'uzun'])) for _ in range(nc)]
        for y in range(1, fl):
            for i in range(nc):
                wd = min(3., L - i * 3); n = kinds[i % len(kinds)]
                if f and n == 'uzun' and y == fl - 1: n = 'kemer'
                if not f and y == fl - 1 and fl > 2: n = 'ust' if n != 'duvar' else n
                p = o + f3(e) * i * 3; put_panel(st, n if wd > 2.9 else 'duvar', p, e, nn, y * 3, wd, col)
                if not f and wd > 2.9 and n != 'duvar' and rng.random() < ac: q = p + f3(e) * 2.72 + f3(nn) * .24; put('klima', *(q + (0, y * 3 + .15, 0)), dict(s=0, n=180, e=90, w=-90)[k], .85)
        strip(st, 'cornice', o, e, nn, L, 2.92, .2 if not f else .15, .05, .09, col); strip(st, 'crown', o - f3(e) * (cd - .02), e, nn, L + 2 * cd - .04, h - .02, ch, .06, cd, col)
    quad(AS, (x0, h + ch - .1, z1), (x1, h + ch - .1, z1), (x1, h + ch - .1, z0), (x0, h + ch - .1, z0), col=(.8, .78, .75))
    return h
def pipe(x, z, h, face):   # yağmur borusu
    _, _, n = AX[face]; p = f3((x, 0, z)) + f3(n) * .1; tube('esya', [p + (0, .1, 0), p + (0, h, 0)], .05, uv=SWU['gri'], n=6)
def wire(a, b, sag=.5): a, b = f3(a), f3(b); tube('esya', [a + (b - a) * t - (0, sag * 4 * t * (1 - t), 0) for t in np.linspace(0, 1, 8)], .012, n=3, flag=3, uv=SWU['siyah'])

# ---------------- Sokak eşyaları ----------------
def barrier(x, z, n=1, alongZ=False):   # yan yana n beton bariyer
    for i in range(n):
        if alongZ: put('bariyer', x, 0, z + i * 1.56, 90)
        else: put('bariyer', x + i * 1.56, 0, z)
    if alongZ: solid(x - .21, 0, z - .78, x + .21, 1.05, z + (n - 1) * 1.56 + .78)
    else: solid(x - .78, 0, z - .21, x + (n - 1) * 1.56 + .78, 1.05, z + .21)
def lamp(x, z, yaw=0): put('lamba', x, .15, z, yaw, 1.15); solid(x - .1, 0, z - .1, x + .1, 4.5, z + .1)
def barrel(*p):
    for x, z in p: put('varil', x, 0, z, float(rng.uniform(0, 360))); solid(x - .3, 0, z - .3, x + .3, .92, z + .3)
def crates(x, z, nx=1, ny=1, nz=1, s=1.6, alongZ=False, y=0.):
    """Tahta sandık yığını: her biri .83 x .72 x 1.87 m (s=1.6)."""
    cw, ch, cl = .53 * s, .46 * s, 1.18 * s; r = float
    for i in range(nx):
        for j in range(ny):
            for k in range(nz):
                a, b = x + (i + .5) * (cl if not alongZ else cw), z + (k + .5) * (cw if not alongZ else cl); dx, dz = (cl, cw) if not alongZ else (cw, cl); oa, ob, _, c_ = [r(rng.uniform(*q)) for q in ((-.02, .02), (-.02, .02), (-1.5, 1.5), (.85, 1.1))]; h2 = (.5, 1.) if not alongZ else (1., .5)   # yan yana iki çıtalı sandık
                for q in (0, 1): sandik3(a + oa - dx / 2 + q * dx * (1 - h2[0]) + .005, y + j * ch, b + ob - dz / 2 + q * dz * (1 - h2[1]) + .005, dx * h2[0] - .01, ch - .004, dz * h2[1] - .01, c_ * (1 - .08 * q))
    solid(x, y, z, x + nx * (cw if alongZ else cl), y + ny * ch, z + nz * (cl if alongZ else cw))
def ammo(x, z, n=1, alongZ=False, s=1.35):
    for j in range(n): put('asker', x, j * .35 * s / 1.35, z, (0 if not alongZ else 90) + float(rng.uniform(-4, 4)), s)
    a, b = (.52, .3) if not alongZ else (.3, .52); solid(x - a, 0, z - b, x + a, n * .37, z + b)
def tyres(x, z, n=4):
    for j in range(n): put('lastik', x + float(rng.uniform(-.03, .03)), j * .17, z + float(rng.uniform(-.03, .03)), 0, 1.05, rx=90)
    solid(x - .3, 0, z - .3, x + .3, n * .17, z + .3)
def planter(x, z, alongZ=False, bush=True):
    put('saksi', x, .0, z, 90 if alongZ else 0, 1.35); a, b = (.84, .31) if not alongZ else (.31, .84); solid(x - a, 0, z - b, x + a, .66, z + b)
    if bush: leafs((x, .95, z), (a * .95, .34, b * .95), 16, .62)
def leafs(c, r, n, size, col=(1, 1, 1)):
    for _ in range(n):
        d = rng.normal(size=3); d /= np.linalg.norm(d); p = f3(c) + d * r * rng.uniform(.55, 1.); a = np.cross(d + rng.normal(size=3) * .5, (0, 1, 0)); a /= np.linalg.norm(a) + 1e-9; b = np.cross(a, d + rng.normal(size=3) * .5); b /= np.linalg.norm(b) + 1e-9; s = size * rng.uniform(.75, 1.2) / 2; nn = d * .8 + f3((0, .55, 0)); nn /= np.linalg.norm(nn)
        dp = np.linalg.norm((p - f3(c)) / f3(r)); k = (.62 + .42 * dp) * (.86 + .22 * (d[1] * .5 + .5)); quad('yaprak', p - a * s - b * s, p + a * s - b * s, p + a * s + b * s, p - a * s + b * s, uv=[(0, 1), (1, 1), (1, 0), (0, 0)], col=f3(col) * k, flag=1, n=nn)
def tree(x, z, h=6.5, r=2.1, n=120, y=.15):
    q = [(x, y, z)]; dx, dz = rng.uniform(-.3, .3, 2)
    for t in (.35, .6): q.append((x + dx * t, y + h * t, z + dz * t))
    tube(TH, q, .2, (.95, .86, .76), 9, .12); top = f3(q[-1])
    for i in range(6): a = i * 1.047 + rng.uniform(-.3, .3); e = top + (math.cos(a) * r * .7, rng.uniform(.5, 1.7), math.sin(a) * r * .7); tube(TH, [top - (0, .5 * (i % 3), 0), (top + e) / 2 + (0, .15, 0), e], .06, (.62, .54, .46), 5, .02)
    leafs((x + dx, y + h * .78, z + dz), (r, h * .27, r), int(n * 1.7), 1.15); solid(x - .17, 0, z - .17, x + .17, h * .6, z + .17)
def container(x0, z0, col, alongZ=False, y=0., L=6.06, wd=2.44, h=2.59, faces='nsew'):
    """Oluklu sac konteyner: duvar kabartması gerçek üçgen."""
    x1, z1 = (x0 + wd, z0 + L) if alongZ else (x0 + L, z0 + wd); c = f3(col); solid(x0, y, z0, x1, y + h, z1); fr = c * .72
    for k in faces:
        _, e, nn = AX[k]; e, nn = f3(e), f3(nn); LL = (x1 - x0) if k in 'ns' else (z1 - z0); o = f3(dict(s=(x0, y, z1), n=(x1, y, z0), e=(x1, y, z1), w=(x0, y, z0))[k]); end = (k in 'ew') != alongZ; pr = [(0.14, 0.)]
        door = end and k in 'es'
        if door:
            quad('esya', *(o + e * u + f3((0, v, 0)) - nn * .09 for u, v in ((.05, .05), (LL - .05, .05), (LL - .05, h - .05), (.05, h - .05))), uv=[SWU['siyah']] * 4)
            for a, b in ((.1, LL / 2 - .01), (LL / 2 + .01, LL - .1)):
                quad(KO, *(o + e * u + f3((0, v, 0)) - nn * .05 for u, v in ((a, .15), (b, .15), (b, h - .12), (a, h - .12))), col=c * .95)
                for t in (.28, .72): q = o + e * (a + (b - a) * t) - nn * .01; tube('esya', [q + (0, .2, 0), q + (0, h - .16, 0)], .022, uv=SWU['gri'], n=5); quad('esya', *(q + e * u + f3((0, v, 0)) + nn * .03 for u, v in ((-.02, 1.05), (.28, 1.05), (.28, 1.10), (-.02, 1.10))), uv=[SWU['gri']] * 4)
        else:
            x = .14; s = .26; m = int((LL - .28) / s); s = (LL - .28) / m
            for i in range(m): pr += [(x + s * .36, 0.), (x + s * .5, -.045), (x + s * .86, -.045), (x + s, 0.)]; x += s
            pr = np.array(pr); a, b = pr[:-1], pr[1:]; P = []; N = []; U = []
            for (xa, da), (xb, db) in zip(a, b):
                n = nn * (xb - xa) - e * (db - da); n /= np.linalg.norm(n); P += [o + e * xa + nn * (da - .02) + (0, .14, 0), o + e * xb + nn * (db - .02) + (0, .14, 0), o + e * xb + nn * (db - .02) + (0, h - .1, 0), o + e * xa + nn * (da - .02) + (0, h - .1, 0)]; N += [n] * 4; U += [(xa / 2.5, h / 2.5), (xb / 2.5, h / 2.5), (xb / 2.5, 0), (xa / 2.5, 0)]
            i = np.arange(len(a))[:, None] * 4; add(KO, 0, P, N, U, c, (i + [0, 1, 2, 0, 2, 3]))
    for a, b in ((x0, z0), (x1 - .12, z0), (x0, z1 - .12), (x1 - .12, z1 - .12)): vbox(KO, a, y, b, a + .12, y + h, b + .12, fr, skip='bt')
    for yy, hh in ((0, .15), (h - .11, .11)): vbox(KO, x0 + .02, y + yy, z0, x1 - .02, y + yy + hh, z0 + .1, fr); vbox(KO, x0 + .02, y + yy, z1 - .1, x1 - .02, y + yy + hh, z1, fr); vbox(KO, x0, y + yy, z0 + .02, x0 + .1, y + yy + hh, z1 - .02, fr); vbox(KO, x1 - .1, y + yy, z0 + .02, x1, y + yy + hh, z1 - .02, fr)
    quad(PA, (x0, y + h - .02, z1), (x1, y + h - .02, z1), (x1, y + h - .02, z0), (x0, y + h - .02, z0), col=(c + .4) * .6)
CAR = [(2.02, 4.8, 1.53), (2.15, 4.6, 2.04), (1.91, 3.7, 1.68), (2.4, 5.2, 3.28)]
def car(kind, cx, cz, alongZ=True, flip=False):
    w, l, h = CAR[kind]; hw, hl = w / 2 - .05, l / 2 - .15; PROPS.append((kind, cx, cz, (0 if alongZ else 90) + (180 if flip else 0))); lx, lz = (hw, hl) if alongZ else (hl, hw); solid(cx - lx, .25, cz - lz, cx + lx, h * .6, cz + lz); cl, cw = (hw - .1, hl * .55) if alongZ else (hl * .55, hw - .1); solid(cx - cl, h * .6, cz - cw, cx + cl, h - .05, cz + cw)
def covered(x, z, yaw=0): put('ortulu', x, 0, z, yaw, 1.05); a, b = (.92, 2.2) if yaw % 180 == 0 else (2.2, .92); solid(x - a, .1, z - b, x + a, .95, z + b); a, b = (.8, 1.1) if yaw % 180 == 0 else (1.1, .8); solid(x - a, .9, z - b, x + a, 1.45, z + b)
def wall(x0, z0, x1, z1, h=2.6, tex=WP, col=(172, 170, 165), th=.12):   # bahçe duvarı + harpuşta
    if x0 == x1: a, b, c, d = x0 - th, z0, x0 + th, z1
    else: a, b, c, d = x0, z0 - th, x1, z0 + th
    B(tex, a, 0, b, c, h, d, col); B(PC, a - .05, h, b - .05, c + .05, h + .1, d + .05, (250, 248, 240), 0)
def trash(x, z, y=.15): put('cop', x, y, z, float(rng.uniform(0, 360))); solid(x - .28, 0, z - .28, x + .28, y + .9, z + .28)
def bench(x, z, alongZ=False, y=.03):
    a, b = (.9, .25) if not alongZ else (.25, .9)
    for i in range(4): t = -.2 + i * .13; (vbox(TH, x - a, y + .42, z + t - .05, x + a, y + .46, z + t + .05) if not alongZ else vbox(TH, x + t - .05, y + .42, z - b, x + t + .05, y + .46, z + b))
    for s in (-.7, .7): (cbox('koyu', x + s - .04, y, z - .22, x + s + .04, y + .42, z + .22) if not alongZ else cbox('koyu', x - .22, y, z + s - .04, x + .22, y + .42, z + s + .04))
    solid(x - a, 0, z - b, x + a, y + .46, z + b)
for f_ in ('esya2.py', 'map1_yerlesim.py' if ILK else 'map3_yerlesim.py' if LIM else 'map5_yerlesim.py' if ADA else 'map6_yerlesim.py' if BUY else 'map4_yerlesim.py' if KAR else 'map2_yerlesim.py'): exec(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), f_), encoding='utf8').read())

# Eşyaların orta ve uzak hâli: kenar çökertme (hafiflet.py). Aynı biçimli parçalar bir kez hesaplanır; uzakta 11 cm'den küçükler çizilmez.
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__))); from hafiflet import sade
HAF = {}
def hafif(v, ix):
    n = len(ix) // 3; e = np.ptp(v[:, :3], 0).max(); bos = (v[:1], np.zeros(0, int))
    if n < 14: return (v, ix), ((v, ix) if e > .11 else bos)
    T = ix.reshape(-1, 3); l = np.linalg.norm(v[T[:, 0], :3] - v[T[:, 1], :3], axis=1); k = (ix.tobytes(), np.round(l[:400] / l.max(), 2).tobytes())
    if k not in HAF: HAF[k] = sade(v[:, :3], v[:, 3:6], v[:, 6:8], T, [int(n * .4), int(n * .1)] if n > 400 else [int(n * .5), int(n * .2)] if n > 60 else [n, max(12, int(n * .27))], sinir=(.007, .03))
    a, b = (t.ravel() for t in HAF[k]); return (v, a), ((v, b) if e > .11 else bos)
for k in [k for k in Q if k[0] in ('esya', 'esya2') and k[1] == 0]:
    L = Q.pop(k); H = [hafif(v, ix) for v, ix in L]; Q[(k[0], 20) + k[2:]] = L; Q[(k[0], 21) + k[2:]] = [h[0] for h in H]; Q[(k[0], 22) + k[2:]] = [h[1] for h in H]
    if BUY:   # sade kutular her uzaklıkta aynıdır: bir kez saklanır (23: 130 m'ye, 24: 20 m'ye kadar çizilir)
        S = [len(ix) // 3 < 14 for v, ix in L]; e = [np.ptp(v[:, :3], 0).max() > .11 for v, ix in L]
        for fl, m in ((20, [not s for s in S]), (21, [not s for s in S]), (22, [not s for s in S])): Q[(k[0], fl) + k[2:]] = [q for q, u in zip(Q[(k[0], fl) + k[2:]], m) if u]
        Q[(k[0], 23) + k[2:]] = [q for q, s, u in zip(L, S, e) if s and u]; Q[(k[0], 24) + k[2:]] = [q for q, s, u in zip(L, S, e) if s and not u]

for k in [k for k in Q if k[0] == 'esya3' and k[1] == 0]: L = Q.pop(k); Q[(k[0], 20) + k[2:]] = L; Q[(k[0], 21) + k[2:]] = [hafif(v, ix)[0] for v, ix in L]   # mobilya: 20 m'den ötede çizilmez
# ---------------- Yazım ----------------
# CTY4 (dev harita): her parçanın kendi başlangıç noktası (x, z) ve "asıl" numarası vardır; asıl >= 0 ise veri yazılmaz, o parçanınki başka yerde çizilir.
buf = [b'CTY4' if BUY else b'CTY2', b'']; np_ = 0; tri = 0; tot = {}; boy = {}
def parca(tex, flag, L, org=(0., 0.), asil=-1, yer_=None):
    """Bir listeyi (köşeler, sıralar) en çok 65000 köşelik parçalara böler ve yazar; yazılan parçaların numaralarını ve sınırlarını döndürür."""
    global np_, tri
    V, I, n = [], [], 0; parts = []; cik = []
    for v, ix in L:
        if not len(ix): continue
        kul, ix = np.unique(ix, return_inverse=True); v = v[kul]; ix = ix.ravel()
        if n + len(v) > 65000: parts.append((V, I)); V, I, n = [], [], 0
        V.append(v); I.append(ix + n); n += len(v)
    parts.append((V, I))
    for V, I in parts:
        if not V: continue
        V = np.vstack(V); I = np.concatenate(I)
        if not len(I): continue
        kul, I = np.unique(I, return_inverse=True); V = V[kul]; I = I.ravel(); r = np.zeros(len(V), dtype=[('p', '<i2', 4), ('n', 'i1', 4), ('u', '<f4', 2), ('c', 'u1', 4)]); q_ = np.round((V[:, :3] - (W / 2 if BUY else 0, 0, D / 2 if BUY else 0)) * 20 if flag in (5, 6, 7, 25) else (V[:, :3] - (org[0], 0, org[1])) * 200); assert np.abs(q_).max() < 32767, (tex, flag, np.abs(V[:, :3]).max()); r['p'][:, :3] = q_; r['n'][:, :3] = np.round(V[:, 3:6] * 127); r['u'] = V[:, 6:8]; r['c'][:, :3] = np.clip(V[:, 8:11] / 1.3 * 255, 0, 255); u, inv = np.unique(r, return_inverse=True); I = inv.ravel()[I].astype('<u2'); tri += len(I) // 3; tot[tex] = tot.get(tex, 0) + len(I) // 3
        b = tex.encode(); s0 = f3(V[:, :3].min(0)); s1 = f3(V[:, :3].max(0)); y_ = yer_ or (0., 0.); k = struct.pack('<i', len(b)) + b + struct.pack('<i6f', flag, *(s0 + (y_[0], 0, y_[1])), *(s1 + (y_[0], 0, y_[1]))); d = u.tobytes() + I.tobytes() + (b'\0\0' if len(I) % 2 else b''); boy[tex, flag] = boy.get((tex, flag), 0) + len(d)
        if BUY: k += struct.pack('<2fi', *(yer_ or (org if flag not in (5, 6, 7, 25) else (W / 2, D / 2))), -1)
        buf.append(k + struct.pack('<ii', len(u), len(I)) + d); cik.append((np_, b, flag, s0, s1)); np_ += 1
    return cik
for (tex, flag, i, j), L in sorted(Q.items(), key=lambda k: (k[0][1], k[0][0], k[0][2:])):
    q_ = CELL // 2 if BUY and flag in (8, 20, 21, 22, 23, 24) else CELL; parca(tex, flag, L, ((i + .5) * q_, (j + .5) * q_) if BUY and flag not in (5, 6, 7, 25) else (0., 0.))
if BUY:   # hazır parçalar (ev içleri, ot kareleri) ve kopyaları
    HZ = {}; kop = 0
    for key, x, z in KOPYA:
        if key not in HZ:
            G = {}
            for t, fl, P, N, U, C, I in SABLON[key]: P = f3(P).reshape(-1, 3); n = len(P); G.setdefault((t, fl), []).append((np.hstack([P, np.broadcast_to(f3(N), (n, 3)), f3(U).reshape(-1, 2), np.broadcast_to(f3(C), (n, 3))]), np.asarray(I, int).ravel()))
            HZ[key] = [c for (t, fl), L in G.items() for c in parca(t, fl, L, yer_=(x, z))]; continue
        for no, b, fl, s0, s1 in HZ[key]: buf.append(struct.pack('<i', len(b)) + b + struct.pack('<i6f2fi', fl, *(s0 + (x, 0, z)), *(s1 + (x, 0, z)), x, z, no)); np_ += 1; kop += 1
    print('hazir', len(HZ), 'kopya', kop); print('boy MB', {f'{t} {fl}': round(v / 1e6, 2) for (t, fl), v in sorted(boy.items(), key=lambda q: -q[1])[:26]})
buf[1] = struct.pack('<i', np_); open(A + ('/models/city.bin' if ILK else '/models/city3.bin' if LIM else '/models/city5.bin' if ADA else '/models/city6.bin' if BUY else '/models/city4.bin' if KAR else '/models/city2.bin'), 'wb').write(b''.join(buf)); print('parca', np_, 'ucgen', tri, tot, 'MB', sum(map(len, buf)) / 1e6)
if ILK: sys.exit()   # ilk haritanın çarpışması World.kt içinde
fm = lambda v: ('%.2f' % v).rstrip('0').rstrip('.') if isinstance(v, float) else str(v)
def kstr(name, rows):
    s = ';'.join(' '.join(fm(float(v)) if not isinstance(v, (int, np.integer)) else str(v) for v in r) for r in rows); L = [s[i:i + 110] for i in range(0, len(s), 110)]
    if len(s) >= 60000: return f'    override val {name} = listOf(\n        ' + ',\n        '.join(' +\n            '.join(f'"{l}"' for l in L[i:i + 480]) for i in range(0, len(L), 480)) + '\n    ).joinToString("")\n'
    if not L or L == ['']: return f'    override val {name} = ""\n'
    return f'    override val {name} =\n        ' + ' +\n        '.join(f'"{l}"' for l in L) + '\n'
if ADA:   # geçilebilen pencereler: altta 1 m pervaz, üstünde aynı yerde 2,1'den başlayan lento
    PENC = []; ust = {tuple(round(float(b[i]), 2) for i in (0, 2, 3, 5)) for b in BOX if abs(b[1] - 2.1) < .01}
    for b in BOX:
        q = tuple(round(float(b[i]), 2) for i in (0, 2, 3, 5)); en = max(q[2] - q[0], q[3] - q[1])
        if b[1] == 0 and abs(b[4] - 1) < .01 and abs(en - 1.3) < .02 and q in ust: PENC.append(((q[0] + q[2]) / 2, (q[1] + q[3]) / 2, int(q[3] - q[1] > q[2] - q[0]), 1.3, 1.0))
open(KT, 'w', encoding='utf8', newline='\r\n').write('package com.kafecatisma.app\n\n/** %s haritasının verisi: araclar/build_map2.py üretir, elle değiştirmeyin. Kutular x0 y0 z0 x1 y1 z1 [renk malzeme katı]. */\nobject %s : MapData {\n    override val W = %df\n    override val D = %df\n' % ('Demir Liman' if LIM else 'Zehirli Ada' if ADA else 'Karayel Adası' if BUY else 'Karlı Üs' if KAR else 'Taş Meydan', 'Map3' if LIM else 'Map5' if ADA else 'Map6' if BUY else 'Map4' if KAR else 'Map2', W, D) + '    override val TEX = arrayOf(' + ', '.join(f'"{n}"' for n, _ in TEX) + ')\n    override val TEX_SCALE = floatArrayOf(' + ', '.join(f'{s}f' for _, s in TEX) + ')\n' + kstr('BOXES', BOX) + kstr('SOLIDS', SOL) + (kstr('ROOFS', CATI) if ADA or BUY else '') + (kstr('DOORS', DOOR) + kstr('LOOT', LOOT) + kstr('CARS', ARAC) + kstr('WINDOWS', PENC) if BUY else '') + (kstr('WINDOWS', PENC) if ADA else '') + kstr('PROPS', PROPS) + kstr('ATTACK', ATT) + kstr('DEFEND', DEF) + kstr('SITES', SITES) + kstr('LIGHTS', LIGHTS) + (kstr('NODES', NODES) if NODES else '') + '    /** İçi lambalı kapalı alan: x0 z0 x1 z1 yükseklik */\n    override val INDOOR = floatArrayOf(' + ', '.join(f'{v}f' for v in INDOOR) + ')\n}\n'); print('kutu', len(BOX), 'carpisma', len(SOL))
if BUY: s_kt = open(KT, encoding='utf8').read().rstrip(); assert s_kt.endswith('}'); open(KT, 'w', encoding='utf8', newline='\r\n').write(s_kt[:-1] + '    /** Yer türü: 5 metrelik kareler (nokta sert, k kar, c kum, o çimen). */\n    override val YER = arrayOf(\n' + ''.join('        "%s",\n' % s for s in YERTUR) + '    )\n}\n')
import json; json.dump(dict(boxes=BOX, solids=SOL, props=PROPS, lights=LIGHTS, indoor=INDOOR, att=ATT, dfn=DEF, sites=SITES, tex=TEX, nodes=NODES, doors=globals().get('DOOR', []), loot=globals().get('LOOT', []), cars=globals().get('ARAC', []), windows=globals().get('PENC', []), roofs=globals().get('CATI', [])), open(IN + ('/map3.json' if LIM else '/map5.json' if ADA else '/map6.json' if BUY else '/map4.json' if KAR else '/map2.json'), 'w'), default=float)
