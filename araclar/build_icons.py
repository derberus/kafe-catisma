# Ölüm mesajı simgeleri: oyundaki silah modellerinin yandan beyaz görüntüsü (namlu sağda, yani ölen kişiye bakar).
# Kullanım: python -P build_icons.py <assets>
import sys, os, struct, numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageChops
A = sys.argv[1]; os.makedirs(A + '/icons', exist_ok=True); H, SS = 72, 6
def save(im, i):   # im: L (gri), alfa ile
    g, a = im; a = a.resize((a.width // SS, a.height // SS), Image.LANCZOS); g = g.resize(a.size, Image.LANCZOS)
    Image.merge('RGBA', (g, g, g, a)).save(f'{A}/icons/w{i}.png', optimize=True); print(i, a.size)
for i, n in enumerate(('m1911', 'mp5', 'ak47', 'pm12', 'm700')):
    b = open(f'{A}/models/{n}.mdl', 'rb').read(); k = struct.unpack_from('<i', b, 4)[0]; o = 8; T = []
    for _ in range(k):
        m, c = struct.unpack_from('<ii', b, o); o += 8; T.append(np.frombuffer(b, '<f4', c * 8, o).reshape(-1, 3, 8)); o += c * 32
    T = np.concatenate(T); X, Y = -T[:, :, 2], -T[:, :, 1]; x0, x1, y0, y1 = X.min(), X.max(), Y.min(), Y.max(); s = (H - 6) * SS / (y1 - y0); W = int((x1 - x0) * s / SS) + 7
    g = Image.new('L', (W * SS, H * SS), 235); a = Image.new('L', g.size, 0); dg, da = ImageDraw.Draw(g), ImageDraw.Draw(a)
    for q in np.argsort(T[:, :, 0].mean(1)):
        P = [((X[q, v] - x0) * s + 3 * SS, (Y[q, v] - y0) * s + 3 * SS) for v in range(3)]; nr = T[q, :, 3:6].mean(0); sh = int(150 + 105 * min(1, abs(nr[0]) * .75 + max(0, nr[1]) * .5)); dg.polygon(P, fill=sh); da.polygon(P, fill=255)
    a = a.filter(ImageFilter.MaxFilter(5)); save((g, a), i)
W = 52; g = Image.new('L', (W * SS, H * SS), 240); a = Image.new('L', g.size, 0); q = SS
d, e = ImageDraw.Draw(a), ImageDraw.Draw(g)
d.ellipse((6*q, 22*q, 42*q, 70*q), fill=255); d.rectangle((17*q, 10*q, 31*q, 26*q), fill=255); d.polygon([(28*q, 8*q), (40*q, 12*q), (48*q, 38*q), (43*q, 40*q), (35*q, 18*q), (28*q, 16*q)], fill=255); d.ellipse((2*q, 4*q, 18*q, 20*q), outline=255, width=3*q)
for y in (34, 46, 58): e.line((6*q, y*q, 42*q, y*q), fill=130, width=2*q)
for x in (16, 24, 32): e.line((x*q, 26*q, x*q, 70*q), fill=130, width=2*q)
save((g, a), 5)
