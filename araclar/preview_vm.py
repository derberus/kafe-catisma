# Oyundaki birinci şahıs görüntüsünün aynısı: kollar + dokulu silah, z-buffer ile.
# Kullanım: python preview_vm.py <models klasörü> <çıktı.png> name:gripY:gripZ:clip:gx:gy:gz ...
import struct, sys, math, numpy as np, matplotlib
matplotlib.use('Agg'); import matplotlib.pyplot as plt, matplotlib.image as mpimg
D = sys.argv[1]; OUT = sys.argv[2]; SPECS = sys.argv[3:]
b = open(D + '/soldier.skn', 'rb').read()
nv, nb, ni, nc = struct.unpack_from('<iiii', b, 4); off = 20
V = np.frombuffer(b, '<f4', nv * 17, off).reshape(nv, 17).astype(np.float64); off += nv * 68
I = np.frombuffer(b, '<u2', ni, off).reshape(-1, 3).astype(int); off += ni * 2
clips = {}
for _ in range(nc):
    L = struct.unpack_from('<i', b, off)[0]; off += 4
    name = b[off:off + L].decode(); off += L
    nf, fps = struct.unpack_from('<if', b, off); off += 8
    M = np.frombuffer(b, '<f4', nf * nb * 12, off).reshape(nf, nb, 3, 4); off += nf * nb * 48
    Gm = np.frombuffer(b, '<f4', nf * 12, off).reshape(nf, 3, 4); off += nf * 48
    clips[name] = (M, Gm)
P = V[:, :3]; C = V[:, 6:9]; J = V[:, 9:13].astype(int); Wt = V[:, 13:17]
armw = sum(np.where(np.isin(J[:, k], [8, 9, 12, 13]), Wt[:, k], 0) for k in range(4))
armI = np.array([t for t in I if armw[t].min() > 0.5])
def skin(M):
    ph = np.hstack([P, np.ones((nv, 1))]); out = np.zeros((nv, 3))
    for k in range(4): out += Wt[:, k:k+1] * np.einsum('nij,nj->ni', M[J[:, k]], ph)
    return out
def mdl(name):
    bb = open(D + '/' + name + '.mdl', 'rb').read(); n = struct.unpack_from('<i', bb, 4)[0]; o = 8; A = []
    for _ in range(n):
        m, c = struct.unpack_from('<ii', bb, o); o += 8
        A.append(np.frombuffer(bb, '<f4', c * 8, o).reshape(-1, 8)); o += c * 32
    A = np.vstack(A).astype(np.float64); tex = mpimg.imread(D + '/' + name + '.jpg') / 255.0
    h, w = tex.shape[:2]
    u = np.clip((A[:, 6] % 1) * w, 0, w - 1).astype(int); v = np.clip((A[:, 7] % 1) * h, 0, h - 1).astype(int)
    return A[:, :3], tex[v, u, :3], np.arange(len(A)).reshape(-1, 3)
W, H = 660, 300; ASP = W / H; F = 1 / math.tan(math.radians(52) / 2)
def raster(img, zb, pos, col, tris):
    z = -pos[:, 2]; ok = z > 0.01
    sx = (pos[:, 0] / np.maximum(z, 1e-3) * F / ASP * 0.5 + 0.5) * W
    sy = (0.5 - pos[:, 1] / np.maximum(z, 1e-3) * F * 0.5) * H
    for t in tris:
        if not ok[t].all(): continue
        xs, ys = sx[t], sy[t]
        x0, x1 = max(0, int(xs.min())), min(W - 1, int(xs.max())); y0, y1 = max(0, int(ys.min())), min(H - 1, int(ys.max()))
        if x1 < x0 or y1 < y0: continue
        gx, gy = np.meshgrid(np.arange(x0, x1 + 1) + .5, np.arange(y0, y1 + 1) + .5)
        d = (ys[1] - ys[2]) * (xs[0] - xs[2]) + (xs[2] - xs[1]) * (ys[0] - ys[2])
        if abs(d) < 1e-9: continue
        w0 = ((ys[1] - ys[2]) * (gx - xs[2]) + (xs[2] - xs[1]) * (gy - ys[2])) / d
        w1 = ((ys[2] - ys[0]) * (gx - xs[2]) + (xs[0] - xs[2]) * (gy - ys[2])) / d
        w2 = 1 - w0 - w1; m = (w0 >= 0) & (w1 >= 0) & (w2 >= 0)
        zz = w0 * z[t[0]] + w1 * z[t[1]] + w2 * z[t[2]]
        sub = zb[y0:y1+1, x0:x1+1]; m &= zz < sub; sub[m] = zz[m]
        img[y0:y1+1, x0:x1+1][m] = col[t].mean(0)
fig, axs = plt.subplots(len(SPECS), 1, figsize=(9, 4.2 * len(SPECS)))
axs = np.atleast_1d(axs)
for a, spec in enumerate(SPECS):
    name, gY, gZ, cl, gx, gy, gz = spec.split(':'); gY, gZ, gx, gy, gz = map(float, (gY, gZ, gx, gy, gz))
    M, Gm = clips[cl]; g = np.vstack([Gm[0], [0, 0, 0, 1]]).astype(np.float64)
    base = np.eye(4); base[:3, 3] = [gx, gy, gz]
    armM = base @ np.linalg.inv(g)
    sp = skin(M[0]); sp = (np.hstack([sp, np.ones((nv, 1))]) @ armM.T)[:, :3]
    img = np.ones((H, W, 3)) * 0.55; zb = np.full((H, W), 1e9)
    raster(img, zb, sp, np.clip(C * 1.3, 0, 1), armI)
    gp, gc, gt = mdl(name); gp = gp + np.array([0, -gY, -gZ]) + np.array([gx, gy, gz])
    if gY < 5: raster(img, zb, gp, gc, gt)
    img[H//2, W//2-6:W//2+6] = [0, 1, 0]; img[H//2-6:H//2+6, W//2] = [0, 1, 0]
    axs[a].imshow(img); axs[a].set_title(spec); axs[a].axis('off')
plt.tight_layout(); plt.savefig(OUT, dpi=70)
