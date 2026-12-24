# Yerde bulunan kask ve yelek: askerin kendi teçhizatından (soldier.skn + asker.jpg) ayrılır, seviyesine göre boyanır; çanta ekranının resimleri de burada çizilir.
# Kullanım: python -P build_kask.py <assets>    Çıktı: models/kask2,3 yelek2,3 (.mdl .jpg), canta/kask1..3 yelek1..3 ilac0..2 el sis flas (.png)
import sys, os, struct, numpy as np
from PIL import Image, ImageFilter
A = sys.argv[1]; os.makedirs(A + '/canta', exist_ok=True)
# Öbekler: araclar/asker_giysi.py OB (govde y0 y2 y3 k0 k1 k2 k3 c0 c1 c2 c3)
OB = {n: i for i, n in enumerate('govde y0 y2 y3 k0 k1 k2 k3 c0 c1 c2 c3'.split())}
b = open(A + '/models/soldier2.skn', 'rb').read(); nv, nb, ni, nc, n0, _, _ = struct.unpack_from('<7i', b, 4); GS = struct.unpack_from('<12i', b, 32)
V = np.frombuffer(b, '<f4', nv * 19, 176).reshape(nv, 19).astype(float); I = np.frombuffer(b, '<u2', ni, 176 + nv * 76)[:n0]; BAS = np.concatenate([[0], np.cumsum(GS)])
def parca(*ad): x = np.concatenate([I[BAS[OB[a]]:BAS[OB[a] + 1]] for a in ad]).reshape(-1, 3).astype(int); return np.concatenate([V[x][:, :, :6], V[x][:, :, 17:19]], 2)
dok = np.asarray(Image.open(A + '/models/asker2.jpg').convert('RGB')).astype(float) / 255
def boya(sv): return np.clip(dok * 1.25 + .02, 0, 1)
def yaz(ad, sec, sv, boy):
    t = parca(*sec); t = t[t[:, :, 1].mean(1) > 1.05] if ad == 'yelek' else t   # kemer pantolonda kalır; p = t[:, :, :3].reshape(-1, 3); m = (p.min(0) + p.max(0)) / 2; m[1] = p[:, 1].min(); t[:, :, :3] = (t[:, :, :3] - m) * boy
    im = Image.fromarray((boya(sv) * 255).astype('u1'))
    if sv > 1:
        v = t.reshape(-1, 8).astype('<f4'); open(f'{A}/models/{ad}{sv}.mdl', 'wb').write(b'MDL1' + struct.pack('<iii', 1, 0, len(v)) + v.tobytes()); im.resize((512, 512), Image.LANCZOS).save(f'{A}/models/{ad}{sv}.jpg', quality=90); print(ad, sv, len(t), np.ptp(t[:, :, :3].reshape(-1, 3), 0).round(2))
    return t, np.asarray(im) / 255.
def ciz(t, tx, yaw, pitch, B=176, SS=3):
    cy, sy, cp, sp = np.cos(yaw), np.sin(yaw), np.cos(pitch), np.sin(pitch); R = np.array([[1, 0, 0], [0, cp, -sp], [0, sp, cp]]) @ np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    P = t[:, :, :3] @ R.T; N = t[:, :, 3:6] @ R.T; X, Y, Z = -P[:, :, 0], -P[:, :, 1], -P[:, :, 2]; W = B * SS; s = (W - 8 * SS) / max(np.ptp(X), np.ptp(Y)); ox = W / 2 - (X.min() + X.max()) / 2 * s; oy = W / 2 - (Y.min() + Y.max()) / 2 * s
    zb = np.full((W, W), -1e9); C = np.zeros((W, W, 3)); th, tw = tx.shape[:2]
    for i in range(len(t)):
        q = np.stack([X[i] * s + ox, Y[i] * s + oy], 1); lo = np.floor(q.min(0)).astype(int); hi = np.ceil(q.max(0)).astype(int) + 1; a, e, f = q; d = (e[0] - a[0]) * (f[1] - a[1]) - (f[0] - a[0]) * (e[1] - a[1])
        if abs(d) < 1e-6: continue
        gx, gy = np.meshgrid(np.arange(lo[0], hi[0]) + .5, np.arange(lo[1], hi[1]) + .5); u = ((gx - a[0]) * (f[1] - a[1]) - (f[0] - a[0]) * (gy - a[1])) / d; v = ((e[0] - a[0]) * (gy - a[1]) - (gx - a[0]) * (e[1] - a[1])) / d; k = 1 - u - v; m = (u >= -.002) & (v >= -.002) & (k >= -.002) & (gx >= 0) & (gy >= 0) & (gx < W) & (gy < W)
        if not m.any(): continue
        w = np.stack([k[m], u[m], v[m]], 1); z = w @ Z[i]; px, py = gx[m].astype(int), gy[m].astype(int); g = z > zb[py, px]
        if not g.any(): continue
        px, py, w = px[g], py[g], w[g]; zb[py, px] = z[g]; n = w @ N[i]; n /= np.linalg.norm(n, axis=1, keepdims=True) + 1e-9; h = w @ t[i][:, 6:8]
        r = tx[(np.clip(h[:, 1] % 1, 0, .9999) * th).astype(int), (np.clip(h[:, 0] % 1, 0, .9999) * tw).astype(int)]; on = np.abs(n @ np.array([-.35, .75, -.56])); C[py, px] = r * (.55 + .85 * on)[:, None]
    al = Image.fromarray(((zb > -1e8) * 255).astype('u1')); im = Image.fromarray((np.clip(C, 0, 1) ** .8 * 255).astype('u1')); k = al.filter(ImageFilter.MaxFilter(5)); g = Image.new('RGB', im.size, (205, 210, 216)); g.paste(im, (0, 0), al)
    return Image.merge('RGBA', (*g.split(), k)).resize((B, B), Image.LANCZOS)
for ad, L, boy, yaw in (('kask', (('k1',), ('k2',), ('k2', 'k3')), 1.15, .6), ('yelek', (('y0',), ('y0', 'y2'), ('y0', 'y2', 'y3')), 1.05, .35), ('canta', (('c1',), ('c2',), ('c3',)), 1., 3.5)):
    for sv, sec in enumerate(L, 1): t, tx = yaz(ad, sec, sv, boy); ciz(t, tx, yaw, -.12).save(f'{A}/canta/{ad}{sv}.png', optimize=True)
def mdl(n):
    b = open(f'{A}/models/{n}.mdl', 'rb').read(); k = struct.unpack_from('<i', b, 4)[0]; o = 8; R = []
    for _ in range(k):
        if b[:4] == b'MDL1': m, c = struct.unpack_from('<ii', b, o); o += 8; R.append(np.frombuffer(b, '<f4', c * 8, o).reshape(-1, 3, 8)); o += c * 32
        else: m, c, n0, n1, n2 = struct.unpack_from('<5i', b, o); o += 20; v = np.frombuffer(b, '<f4', c * 8, o).reshape(-1, 8); o += c * 32; R.append(v[np.frombuffer(b, '<u2', n0, o)].reshape(-1, 3, 8)); o += (n0 + n1 + n2) * 2
    return np.concatenate(R).astype(float), np.asarray(Image.open(f'{A}/models/{n}.jpg').convert('RGB')) / 255.
for ad, n, y in (('ilac0', 'saglik0', 2.9), ('ilac1', 'saglik1', 2.9), ('ilac2', 'saglik2', 2.7), ('el', 'grenade', .4), ('sis', 'sis', .4), ('flas', 'flas', .4)):
    t, tx = mdl(n); ciz(t, np.clip(tx * (1.5 if ad in ('el', 'sis', 'flas') else 1.1), 0, 1), y, -.3).transpose(Image.FLIP_LEFT_RIGHT).save(f'{A}/canta/{ad}.png', optimize=True)
O = Image.new('RGB', (176 * 6, 528), (60, 66, 74))
for i, n in enumerate(('kask1', 'kask2', 'kask3', 'yelek1', 'yelek2', 'yelek3', 'ilac0', 'ilac1', 'ilac2', 'el', 'sis', 'flas', 'canta1', 'canta2', 'canta3')): q = Image.open(f'{A}/canta/{n}.png'); O.paste(q, (i % 6 * 176, i // 6 * 176), q)
if len(sys.argv) > 2: O.save(sys.argv[2])
