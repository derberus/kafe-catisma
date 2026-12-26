# Ölüm mesajı simgeleri: oyundaki silah modellerinin yandan beyaz görüntüsü (namlu sağda, yani ölen kişiye bakar).
# Kullanım: python -P build_icons.py <assets>
import sys, os, math, struct, numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageChops
A = sys.argv[1]; os.makedirs(A + '/icons', exist_ok=True); H, SS = 72, 6
def save(im, i):   # im: L (gri), alfa ile
    g, a = im; a = a.resize((a.width // SS, a.height // SS), Image.LANCZOS); g = g.resize(a.size, Image.LANCZOS)
    R = {11: (.66, .86, .74), 12: (1, .84, .36)}.get(i, (1, 1, 1))   # sis yeşilimsi, flaş sarı
    Image.merge('RGBA', (*(g.point(lambda v, k=k: int(v * k)) for k in R), a)).save(f'{A}/icons/w{i}.png', optimize=True); print(i, a.size)
def oku(yol):   # MDL1: düz köşe listesi, MDL2: sıralı (yakın hâl)
    b = open(yol, 'rb').read(); k = struct.unpack_from('<i', b, 4)[0]; o = 8; T = []
    for _ in range(k):
        if b[:4] == b'MDL1':
            m, c = struct.unpack_from('<ii', b, o); o += 8; T.append(np.frombuffer(b, '<f4', c * 8, o).reshape(-1, 3, 8)); o += c * 32
        else:
            m, c, n0, n1, n2 = struct.unpack_from('<5i', b, o); o += 20; V = np.frombuffer(b, '<f4', c * 8, o).reshape(-1, 8); o += c * 32
            T.append(V[np.frombuffer(b, '<u2', n0, o)].reshape(-1, 3, 8)); o += (n0 + n1 + n2) * 2
    return np.concatenate(T)
for i, n in ((0, 'm1911'), (1, 'mp5'), (2, 'ak47'), (3, 'pm12'), (4, 'm700'), (6, 'tec9'), (7, 'mac10'), (8, 'bullpup'), (9, 'm14'), (10, 'bicak'), (11, 'sis'), (12, 'flas'), (20, 'zk17'), (21, 'sm12'), (22, 'kr7'), (23, 'sp8'), (24, 'kuzgun')):
    T = oku(f'{A}/models/{n}.mdl').copy()
    if i == 10:   # bıçak: ucu sağa bakacak biçimde yatırılır, namlunun geniş yüzü görünür
        c, s = math.cos(math.radians(125)), math.sin(math.radians(125)); X, Z = c * T[:, :, 0] - s * T[:, :, 2], s * T[:, :, 0] + c * T[:, :, 2]; Y = T[:, :, 1].copy(); T[:, :, 0], T[:, :, 1], T[:, :, 2] = X, Z, -Y
    X, Y = -T[:, :, 2], -T[:, :, 1]; x0, x1, y0, y1 = X.min(), X.max(), Y.min(), Y.max(); s = (30 if i == 10 else H - 6) * SS / (y1 - y0); W = int((x1 - x0) * s / SS) + 7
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
# 17 yumruk (boş el), 18 kuru kafa (öldürme simgesi)
W = 64; g = Image.new('L', (W * SS, H * SS), 240); a = Image.new('L', g.size, 0); d, e = ImageDraw.Draw(a), ImageDraw.Draw(g)
d.rounded_rectangle((8*q, 10*q, 58*q, 50*q), 11*q, fill=255); d.rounded_rectangle((18*q, 44*q, 52*q, 69*q), 6*q, fill=255); d.rounded_rectangle((3*q, 26*q, 40*q, 44*q), 8*q, fill=255)
for x in (20.5, 33, 45.5): e.line((x*q, 10*q, x*q, 28*q), fill=90, width=2*q)
e.arc((0*q, 24*q, 43*q, 47*q), 200, 350, fill=90, width=2*q); e.line((18*q, 52*q, 52*q, 52*q), fill=110, width=2*q); save((g, a), 17)
W = 64; g = Image.new('L', (W * SS, H * SS), 250); a = Image.new('L', g.size, 0); d = ImageDraw.Draw(a)
d.ellipse((4*q, 3*q, 60*q, 53*q), fill=255); d.rounded_rectangle((16*q, 40*q, 48*q, 69*q), 6*q, fill=255); d.ellipse((12*q, 22*q, 29*q, 41*q), fill=0); d.ellipse((35*q, 22*q, 52*q, 41*q), fill=0); d.polygon([(32*q, 39*q), (27*q, 49*q), (37*q, 49*q)], fill=0)
for x in (24, 32, 40): d.line((x*q, 56*q, x*q, 69*q), fill=0, width=2*q)
save((g, a), 18)
