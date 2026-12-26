# Silah kutularındaki renkli silah görüntüleri: oyundaki modelin dokusuyla yandan çizimi (namlu sağda), saydam zeminli.
# Kullanım: python -P build_silah_resim.py <assets>      Çıktı: silah/<numara>.png, altın silahlar silah/<numara>a.png
import sys, os, struct, numpy as np
from PIL import Image, ImageFilter
A = sys.argv[1]; os.makedirs(A + '/silah', exist_ok=True); SS = 3; W, H = 300, 96
def oku(yol):
    b = open(yol, 'rb').read(); k = struct.unpack_from('<i', b, 4)[0]; o = 8; T = []
    for _ in range(k):
        if b[:4] == b'MDL1': m, c = struct.unpack_from('<ii', b, o); o += 8; T.append(np.frombuffer(b, '<f4', c * 8, o).reshape(-1, 3, 8)); o += c * 32
        else:
            m, c, n0, n1, n2 = struct.unpack_from('<5i', b, o); o += 20; V = np.frombuffer(b, '<f4', c * 8, o).reshape(-1, 8); o += c * 32
            T.append(V[np.frombuffer(b, '<u2', n0, o)].reshape(-1, 3, 8)); o += (n0 + n1 + n2) * 2
    return np.concatenate(T).astype(float)
def ciz(T, tx, altin):
    X, Y, Z = -T[:, :, 2], -T[:, :, 1], T[:, :, 0]; x0, x1, y0, y1 = X.min(), X.max(), Y.min(), Y.max(); s = min((W - 8) / (x1 - x0), (H - 8) / (y1 - y0)) * SS
    w, h = int((x1 - x0) * s) + 6 * SS, int((y1 - y0) * s) + 6 * SS; P = np.stack([(X - x0) * s + 3 * SS, (Y - y0) * s + 3 * SS], 2); zb = np.full((h, w), -1e9); C = np.zeros((h, w, 3)); th, tw = tx.shape[:2]
    for t in range(len(T)):
        a, b, c = P[t]; lo = np.floor(P[t].min(0)).astype(int); hi = np.ceil(P[t].max(0)).astype(int) + 1; d = (b[0] - a[0]) * (c[1] - a[1]) - (c[0] - a[0]) * (b[1] - a[1])
        if abs(d) < 1e-6: continue
        gx, gy = np.meshgrid(np.arange(lo[0], min(hi[0], w)) + .5, np.arange(lo[1], min(hi[1], h)) + .5); u = ((gx - a[0]) * (c[1] - a[1]) - (c[0] - a[0]) * (gy - a[1])) / d; v = ((b[0] - a[0]) * (gy - a[1]) - (gx - a[0]) * (b[1] - a[1])) / d; k = 1 - u - v
        m = (u >= -.001) & (v >= -.001) & (k >= -.001)
        if not m.any(): continue
        z = k * Z[t, 0] + u * Z[t, 1] + v * Z[t, 2]; iy, ix = np.nonzero(m); py, px = iy + lo[1], ix + lo[0]; zz = z[m]; q = zz > zb[py, px]
        if not q.any(): continue
        ku = np.stack([k[m], u[m], v[m]], 1)[q]; py, px = py[q], px[q]; zb[py, px] = zz[q]; at = ku @ T[t]; n = at[:, 3:6]; n /= np.linalg.norm(n, axis=1, keepdims=True) + 1e-9
        r = tx[(np.clip(at[:, 7] % 1, 0, .9999) * th).astype(int), (np.clip(at[:, 6] % 1, 0, .9999) * tw).astype(int)]; r = r * (np.array([2.3, 1.55, .48]) if altin else 1)
        L = .75 + .75 * np.clip(n @ np.array([.55, .80, -.25]), 0, 1) + .9 * np.clip(n @ np.array([.75, .62, -.2]), 0, 1) ** 24; C[py, px] = r * L[:, None] * 1.5 + .045
    al = Image.fromarray(((zb > -1e8) * 255).astype('u1')); im = Image.fromarray((np.clip(C, 0, 1) ** .85 * 255).astype('u1'))
    kenar = al.filter(ImageFilter.MaxFilter(5)); g = Image.new('RGB', im.size, (196, 202, 210)); g.paste(im, (0, 0), al)   # ince açık kenar: koyu kutuda silah seçilsin
    o = Image.merge('RGBA', (*g.split(), kenar)); return o.resize((w // SS, h // SS), Image.LANCZOS)
for i, n in ((0, 'm1911'), (1, 'mp5'), (2, 'ak47'), (3, 'pm12'), (4, 'm700'), (6, 'tec9'), (7, 'mac10'), (8, 'bullpup'), (9, 'm14'), (20, 'zk17'), (21, 'sm12'), (22, 'kr7'), (23, 'sp8'), (24, 'kuzgun')):
    T = oku(f'{A}/models/{n}.mdl'); tx = np.asarray(Image.open(f'{A}/models/{n}.jpg').convert('RGB')) / 255.
    for a in (False, True) if i in (2, 3, 8, 9) else (False,): o = ciz(T, tx, a); o.save(f"{A}/silah/{i}{'a' if a else ''}.png", optimize=True); print(i, a, o.size)
