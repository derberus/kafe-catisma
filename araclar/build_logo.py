# GUNS OF NEXUS yazısı, nişan halkası ve uygulama simgesi. Harfler kendi çizimimiz: köşesi kesik, şablon boşluklu blok harf; metal dokusu hesapla üretilir.
# Kullanım: python -P build_logo.py <assets> <res>    çıktı: logo/n e x u s guns halka logo .png, mipmap simgeleri
import sys, os, math, numpy as np
from PIL import Image, ImageDraw, ImageFilter
A, RES = sys.argv[1:3]; os.makedirs(A + '/logo', exist_ok=True); rng = np.random.default_rng(4)
# 100 yükseklik, gövde 24: her harf çokgen listesi (artı), sonra kesikler (eksi)
H = {
 'N': (92, [[(0, 100), (0, 0), (22, 0), (68, 62), (68, 0), (92, 0), (92, 88), (80, 100), (70, 100), (24, 38), (24, 100)]], [[(0, 60), (24, 60), (24, 65), (0, 65)], [(68, 30), (92, 30), (92, 35), (68, 35)]]),
 'E': (78, [[(12, 0), (78, 0), (70, 23), (25, 23), (25, 38), (66, 38), (58, 61), (25, 61), (25, 77), (78, 77), (70, 100), (12, 100), (0, 88), (0, 12)]], [[(0, 47), (25, 47), (25, 52), (0, 52)]]),
 'X': (94, [[(0, 0), (29, 0), (47, 29), (65, 0), (94, 0), (62, 50), (94, 100), (65, 100), (47, 71), (29, 100), (0, 100), (32, 50)]], []),
 'U': (88, [[(0, 0), (25, 0), (25, 68), (34, 77), (54, 77), (63, 68), (63, 0), (88, 0), (88, 80), (68, 100), (20, 100), (0, 80)]], [[(41, 74), (47, 74), (47, 100), (41, 100)]]),
 'S': (84, [[(16, 0), (84, 0), (75, 23), (30, 23), (25, 28), (25, 34), (30, 39), (68, 39), (84, 55), (84, 84), (68, 100), (0, 100), (9, 77), (54, 77), (59, 72), (59, 66), (54, 61), (16, 61), (0, 45), (0, 16)]], [[(39, 36), (45, 36), (45, 64), (39, 64)]]),
 'G': (88, [[(18, 0), (88, 0), (80, 23), (34, 23), (25, 32), (25, 68), (34, 77), (64, 77), (64, 62), (46, 62), (46, 42), (88, 42), (88, 100), (18, 100), (0, 82), (0, 18)]], [[(0, 47), (25, 47), (25, 52), (0, 52)]]),
 'O': (90, [[(18, 0), (72, 0), (90, 18), (90, 82), (72, 100), (18, 100), (0, 82), (0, 18)]], [[(33, 23), (57, 23), (65, 31), (65, 69), (57, 77), (33, 77), (25, 69), (25, 31)], [(42, 0), (48, 0), (48, 24), (42, 24)], [(42, 76), (48, 76), (48, 100), (42, 100)]]),
 'F': (76, [[(12, 0), (76, 0), (68, 23), (25, 23), (25, 42), (64, 42), (56, 65), (25, 65), (25, 100), (0, 100), (0, 12)]], [[(0, 70), (25, 70), (25, 75), (0, 75)]])}
def mask(ch, h, pad):
    w, P, M = H[ch]; k = h / 100 * 4; im = Image.new('L', (int(w * k) + pad * 8, int(100 * k) + pad * 8)); d = ImageDraw.Draw(im); q = lambda p: [(pad * 4 + x * k, pad * 4 + y * k) for x, y in p]
    for p in P: d.polygon(q(p), fill=255)
    for p in M: d.polygon(q(p), fill=0)
    return im.resize((im.width // 4, im.height // 4), Image.LANCZOS)
def noise(h, w, s):
    a = rng.random((max(2, int(h / s[0]) + 2), max(2, int(w / s[1]) + 2))); return np.asarray(Image.fromarray((a * 255).astype('u1')).resize((w, h), Image.BICUBIC), float) / 255
def metal(m, tone=(196, 200, 206), warm=.0, holes=0):
    a = np.asarray(m, float) / 255; h, w = a.shape
    # yükseklik: kenardan içeri eğim
    e = sum(np.asarray(m.filter(ImageFilter.GaussianBlur(r)), float) / 255 for r in (1.2, 2.5, 5)) / 3; gx, gy = np.gradient(e, axis=1), np.gradient(e, axis=0); lit = np.clip(-(gx * .55 + gy * .85) * 9, -1, 1) * 0 + np.clip((gx * .5 + gy * .9) * 7, -1, 1)
    y = np.linspace(0, 1, h)[:, None]; g = .62 + .34 * np.cos((y - .22) * 5.2) * (1 - y * .35); br = noise(h, w, (1.2, 60)) * .16 + noise(h, w, (18, 26)) * .22 + noise(h, w, (4, 5)) * .10
    c = np.array(tone, float)[None, None] * (g + br - .22)[..., None]; r = np.clip((noise(h, w, (22, 30)) * .7 + noise(h, w, (5, 6)) * .5 - .74) * 5, 0, 1) * .55; c = c * (1 - r[..., None]) + np.array((112, 66, 38.)) * (.5 + br * 1.4)[..., None] * r[..., None]
    c = c + lit[..., None] * 120; s = Image.new('L', (w, h)); d = ImageDraw.Draw(s)
    for _ in range(int(w * h / 1500)): x0, y0 = rng.integers(0, w), rng.integers(0, h); t = rng.normal(-.35, .25); l = rng.integers(4, 26); d.line([x0, y0, x0 + l * math.cos(t), y0 + l * math.sin(t)], fill=int(rng.integers(60, 200)))
    c = c + np.asarray(s, float)[..., None] * .28; al = a.copy()
    for _ in range(holes):   # kurşun deliği
        for _ in range(200):
            x, yy = rng.integers(20, w - 20), rng.integers(20, h - 20)
            if a[max(0, yy - 15):yy + 15, max(0, x - 15):x + 15].min() > .9: break
        Y, X = np.mgrid[0:h, 0:w]; D = np.hypot(X - x, Y - yy) * (1 + .1 * np.sin(np.arctan2(Y - yy, X - x) * 7)); c = np.where((D < 7)[..., None], 12, c); ring = np.exp(-((D - 9.5) / 2.2) ** 2) * (1 + (X - x + Y - yy) / 14); c = c + (ring * 90)[..., None]; c = c - (np.exp(-((D - 16) / 6) ** 2) * 34)[..., None]
    return np.dstack([c.clip(0, 255), al * 255]).astype('u1')
def shadow(im, col, r, k):   # arkada koyu kenar ve hafif turuncu ışık
    a = im.split()[3]; o = Image.new('RGBA', im.size, (0, 0, 0, 0))
    for c, rr, kk in ((col, r, k), ((8, 9, 12), 2.2, 2.6)): b = np.asarray(a.filter(ImageFilter.GaussianBlur(rr)), float) * kk; o = Image.alpha_composite(o, Image.fromarray(np.dstack([np.full(b.shape + (3,), c), b.clip(0, 255)]).astype('u1')))
    return Image.alpha_composite(o, im)
PAD = 26; h1 = 250; let = {}
for c, n in (('N', 1), ('E', 0), ('X', 0), ('U', 1), ('S', 1)): let[c] = shadow(Image.fromarray(metal(mask(c, h1, PAD), holes=n)), (255, 120, 20), 12, .55); let[c].save(f'{A}/logo/{c.lower()}.png', optimize=True)
# üst satır: GUNS OF, turuncu boya
h2 = 74; row = [mask(c, h2, 12) for c in 'GUNSOF']; gap = [4, 4, 4, 34, 4, 0]; W2 = sum(m.width - 24 + g for m, g in zip(row, gap)) + 24; r = Image.new('L', (W2, row[0].height)); x = 0
for m, g in zip(row, gap): r.paste(m, (x, 0), m); x += m.width - 24 + g
guns = shadow(Image.fromarray(metal(r, (255, 158, 52))), (255, 110, 10), 7, .45); guns.save(A + '/logo/guns.png', optimize=True)
def ring(R, w):   # nişan halkası
    n = R * 2 + 24; k = 4; im = Image.new('RGBA', (n * k, n * k)); d = ImageDraw.Draw(im); c = n * k / 2; o = (255, 132, 24, 255)
    for a in range(4): d.arc([c - R * k, c - R * k, c + R * k, c + R * k], a * 90 + 9, a * 90 + 81, fill=o, width=int(w * k)); t = math.radians(a * 90); d.line([c + (R - 26) * k * math.cos(t), c + (R - 26) * k * math.sin(t), c + (R + 9) * k * math.cos(t), c + (R + 9) * k * math.sin(t)], fill=o, width=int(w * k))
    for a in range(0, 360, 15):
        if a % 90: t = math.radians(a); d.line([c + (R - 12) * k * math.cos(t), c + (R - 12) * k * math.sin(t), c + (R - 5) * k * math.cos(t), c + (R - 5) * k * math.sin(t)], fill=(255, 132, 24, 170), width=int(w * k * .5))
    im = im.resize((n, n), Image.LANCZOS); g = im.filter(ImageFilter.GaussianBlur(7)); return Image.alpha_composite(g, im)
hal = ring(158, 5); hal.save(A + '/logo/halka.png', optimize=True)
# yumuşak ışıklı namlu parlaması
n = 256; Y, X = np.mgrid[0:n, 0:n] - (n - 1) / 2.; R_ = np.hypot(X, Y) / (n / 2); an = np.arctan2(Y, X); ray = np.abs(np.cos(an * 3 + .4)) ** 14 * .8 + np.abs(np.cos(an * 2 + 1.1)) ** 30 * .6; e = np.clip(1 - R_, 0, 1)
v = e ** 3.2 * .8 + np.exp(-(R_ / .13) ** 2) + ray * e ** 2.2 * .65 * np.exp(-R_ * 1.2); v = v.clip(0, 1); w_ = np.clip(v * 1.6 - .5, 0, 1)
Image.fromarray(np.dstack([np.full((n, n), 255.), 140 + 110 * w_, 40 + 190 * w_, v * 255]).astype('u1')).save(A + '/logo/isik.png', optimize=True)
g_ = np.linspace(1, 0, 256); g_ = np.tile((238 * g_ * g_ * (3 - 2 * g_))[None], (4, 1)); Image.fromarray(np.dstack([np.full((4, 256), 6), np.full((4, 256), 8), np.full((4, 256), 12), g_]).astype('u1')).save(A + '/logo/golge.png')
# yerleşim (Kotlin'deki açılış aynı sayıları okur)
adv = 6; xs, x = [], 0
for c in 'NEXUS': xs.append(x); x += let[c].width - 2 * PAD + adv
LW = x - adv + 2 * PAD; top = 92; LH = top + let['N'].height; ox = max(0, 0); L = Image.new('RGBA', (LW, LH + 24)); xx = xs[2] + let['X'].width / 2; yy = top + let['X'].height / 2
L.alpha_composite(hal.crop((0, 0, hal.width, min(hal.height, int(LH + 24 - (yy - hal.height / 2))))), (int(xx - hal.width / 2), max(0, int(yy - hal.height / 2))) if yy - hal.height / 2 >= 0 else (0, 0))
for c, x in zip('NEXUS', xs): L.alpha_composite(let[c], (x, top))
L.alpha_composite(guns, (PAD - 12, 8)); d = ImageDraw.Draw(L); L.save(A + '/logo/logo.png', optimize=True)
print('LOGO', L.size, 'harf x', xs, 'ust', top, 'boy', [let[c].size for c in 'NEXUS'], 'guns', guns.size, (PAD - 12, 8), 'halka', hal.size, (xx, yy))
# uygulama simgesi: koyu zemin, halka ve N
def icon(n, bg=True, k=1.):
    s = 432; im = Image.new('RGBA', (s, s))
    if bg: Y, X = np.mgrid[0:s, 0:s]; q = np.clip(1 - np.hypot(X - s / 2, Y - s * .45) / (s * .75), 0, 1); im = Image.fromarray(np.dstack([18 + q * 46, 20 + q * 30, 26 + q * 22, np.full((s, s), 255)]).astype('u1'))
    if k:
        a = hal.resize((int(s * .82 * k),) * 2, Image.LANCZOS); im.alpha_composite(a, ((s - a.width) // 2,) * 2); b = let['N']; z = s * .50 * k / 250; b = b.resize((int(b.width * z), int(b.height * z)), Image.LANCZOS); im.alpha_composite(b, ((s - b.width) // 2, (s - b.height) // 2))
    return im.resize((n, n), Image.LANCZOS)
def out(p, im): os.makedirs(os.path.dirname(p), exist_ok=True); im.save(p, optimize=True)
def rnd(im): m = Image.new('L', (im.width * 4,) * 2); ImageDraw.Draw(m).rounded_rectangle([0, 0, im.width * 4 - 1] + [im.width * 4 - 1], im.width * .8, fill=255); im.putalpha(m.resize(im.size, Image.LANCZOS)); return im
for dn, n in (('mdpi', 48), ('hdpi', 72), ('xhdpi', 96), ('xxhdpi', 144), ('xxxhdpi', 192)): out(f'{RES}/mipmap-{dn}/ic_launcher.png', rnd(icon(n)))
out(RES + '/drawable-nodpi/ic_arka.png', icon(432, True, 0).convert('RGB')); out(RES + '/drawable-nodpi/ic_on.png', icon(432, False, .74))
os.makedirs(RES + '/mipmap-anydpi-v26', exist_ok=True); open(RES + '/mipmap-anydpi-v26/ic_launcher.xml', 'w', encoding='utf8').write('<?xml version="1.0" encoding="utf-8"?>\n<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n    <background android:drawable="@drawable/ic_arka" />\n    <foreground android:drawable="@drawable/ic_on" />\n</adaptive-icon>\n')
