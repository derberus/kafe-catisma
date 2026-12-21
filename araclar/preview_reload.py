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
def skin(M, off=None):
    M = M.astype(np.float64).copy()
    if off is not None:
        for j, k in ((7, .5), (8, 1), (9, 1)): M[j, :, 3] += off * k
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
    return A[:, :3], tex[v, u, :3], np.arange(len(A)).reshape(-1, 3), A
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

def mdl_parts(name):
    bb = open(D + '/' + name + '.mdl', 'rb').read(); n = struct.unpack_from('<i', bb, 4)[0]; o = 8; R = []
    tex = mpimg.imread(D + '/' + name + '.jpg') / 255.0; h, w = tex.shape[:2]
    for _ in range(n):
        m, c = struct.unpack_from('<ii', bb, o); o += 8
        A = np.frombuffer(bb, '<f4', c * 8, o).reshape(-1, 8).astype(np.float64); o += c * 32
        u = np.clip((A[:, 6] % 1) * w, 0, w - 1).astype(int); v = np.clip((A[:, 7] % 1) * h, 0, h - 1).astype(int)
        R.append((m // 10, A[:, :3], tex[v, u, :3], np.arange(len(A)).reshape(-1, 3)))
    return R
def sm(t): t = min(max(t, 0), 1); return t * t * (3 - 2 * t)
def mix(a, b, t): return a + (b - a) * sm(t)
MP = {0: [0, -.11, .02], 1: [0, -.13, -.18], 2: [0, -.12, -.2]}
BP = {0: [0, .075, .05], 1: [0, .10, -.29], 2: [.035, .12, -.17]}
TR = {0: .045, 1: .07, 2: .08}
def pose(id, f, rest):
    mp = np.array(MP[id]); bp = np.array(BP[id]); tr = TR[id]
    down = mp + [.03, -.42, .1]; near = mp + [0, -.05, 0]; back = bp + [0, 0, tr]
    held = False; bz = 0; hp = rest
    if f < .12: hp = mix(rest, mp, f / .12)
    elif f < .3: hp = mix(mp, down, (f - .12) / .18); held = True
    elif f < .4: hp = down; held = True
    elif f < .52: hp = mix(down, near, (f - .4) / .12); held = True
    elif f < .6: hp = mix(near, mp, (f - .52) / .08); held = True
    elif f < .68: hp = mix(mp, bp, (f - .6) / .08)
    elif f < .8: hp = mix(bp, back, (f - .68) / .12); bz = hp[2] - bp[2]
    elif f < .84: hp = back; bz = tr * (1 - min(max((f - .81) / .015, 0), 1))
    elif f < .95: hp = mix(back, rest, (f - .84) / .11)
    return hp, (hp - mp if held else np.zeros(3)), bz
GRIP = {0: (-.01, .05, 'm1911', 'fp_p'), 1: (0, .06, 'mp5', 'fp_r'), 2: (-.03, .2, 'ak47', 'fp_r')}
fig, axs = plt.subplots(len(SPECS), 1, figsize=(9, 4.2 * len(SPECS))); axs = np.atleast_1d(axs)
for a, spec in enumerate(SPECS):
    id, f = spec.split(':'); id = int(id); f = float(f)
    gY, gZ, name, cl = GRIP[id]
    M, Gm = clips[cl]; g = np.vstack([Gm[0], [0, 0, 0, 1]]).astype(np.float64); gi = np.linalg.inv(g)
    sp0 = skin(M[0]); m9 = (J[:, 0] == 9) & (Wt[:, 0] > .8)
    rest = (np.hstack([sp0[m9].mean(0), 1]) @ gi.T)[:3]
    hp, mo, bz = pose(id, f, rest)
    off = g[:3, :3] @ (hp - rest)
    pal = np.array([.11, -.20, -.38]) if id else np.array([.07, -.16, -.36])
    base = np.eye(4); base[:3, 3] = pal
    sp = skin(M[0], off); sp = (np.hstack([sp, np.ones((nv, 1))]) @ (base @ gi).T)[:, :3]
    img = np.ones((H, W, 3)) * .55; zb = np.full((H, W), 1e9)
    raster(img, zb, sp, np.clip(C * 1.3, 0, 1), armI)
    for role, pp, cc, tt in mdl_parts(name):
        q = pp + [0, -gY, -gZ] + pal
        if role == 1: q = q + mo
        if role == 2: q = q + [0, 0, bz]
        raster(img, zb, q, cc, tt)
    axs[a].imshow(img); axs[a].set_title(spec + ' hand %s' % np.round(hp, 2)); axs[a].axis('off')
plt.tight_layout(); plt.savefig(OUT, dpi=60)
