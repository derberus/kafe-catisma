# .skn önizleme: animasyon karelerini deri matrisleriyle çizen basit z-buffer
import struct, sys, numpy as np, matplotlib
matplotlib.use('Agg'); import matplotlib.pyplot as plt
b = open(sys.argv[1], 'rb').read(); out = sys.argv[2]
nv, nb, ni, nc = struct.unpack_from('<iiii', b, 4); off = 20
V = np.frombuffer(b, '<f4', nv * 17, off).reshape(nv, 17).astype(np.float64); off += nv * 68
I = np.frombuffer(b, '<u2', ni, off).reshape(-1, 3); off += ni * 2
clips = {}
for _ in range(nc):
    L = struct.unpack_from('<i', b, off)[0]; off += 4
    name = b[off:off + L].decode(); off += L
    nf, fps = struct.unpack_from('<if', b, off); off += 8
    M = np.frombuffer(b, '<f4', nf * nb * 12, off).reshape(nf, nb, 3, 4); off += nf * nb * 48
    Gm = np.frombuffer(b, '<f4', nf * 12, off).reshape(nf, 3, 4); off += nf * 48
    clips[name] = (M, Gm)
P = V[:, 0:3]; N = V[:, 3:6]; C = V[:, 6:9]; J = V[:, 9:13].astype(int); Wt = V[:, 13:17]
def skin(M):
    ph = np.hstack([P, np.ones((nv, 1))])
    out = np.zeros((nv, 3)); on = np.zeros((nv, 3))
    for k in range(4):
        Mk = M[J[:, k]]
        out += Wt[:, k:k + 1] * np.einsum('nij,nj->ni', Mk, ph)
        on += Wt[:, k:k + 1] * np.einsum('nij,nj->ni', Mk[:, :, :3], N)
    return out, on / (np.linalg.norm(on, axis=1, keepdims=True) + 1e-9)
def render(pos, nrm, view, size=260, gun=None):
    # view: 'front' bakış +z'den (karakter -z'ye bakıyor, biz önünden görürüz: kamera -z tarafında)
    if view == 'front': X, Y, Z = -pos[:, 0], pos[:, 1], -pos[:, 2]; L = np.array([0.3, 0.5, -0.8])
    else: X, Y, Z = pos[:, 2], pos[:, 1], pos[:, 0]; L = np.array([0.8, 0.5, 0.3])
    img = np.ones((size, size, 3)) * 0.85; zb = np.full((size, size), 1e9)
    s = size / 2.1; ox = size / 2; oy = size * 0.97
    px = ox + X * s; py = oy - Y * s
    lit = np.clip(nrm @ (L / np.linalg.norm(L)), 0, 1) * 0.7 + 0.35
    col = np.clip(C * lit[:, None] * 1.3, 0, 1)
    for t in I:
        a, b_, c = t
        xs = px[[a, b_, c]]; ys = py[[a, b_, c]]
        x0, x1 = int(max(0, xs.min())), int(min(size - 1, xs.max())); y0, y1 = int(max(0, ys.min())), int(min(size - 1, ys.max()))
        if x1 < x0 or y1 < y0: continue
        gx, gy = np.meshgrid(np.arange(x0, x1 + 1) + 0.5, np.arange(y0, y1 + 1) + 0.5)
        d = (ys[1] - ys[2]) * (xs[0] - xs[2]) + (xs[2] - xs[1]) * (ys[0] - ys[2])
        if abs(d) < 1e-9: continue
        w0 = ((ys[1] - ys[2]) * (gx - xs[2]) + (xs[2] - xs[1]) * (gy - ys[2])) / d
        w1 = ((ys[2] - ys[0]) * (gx - xs[2]) + (xs[0] - xs[2]) * (gy - ys[2])) / d
        w2 = 1 - w0 - w1
        m = (w0 >= 0) & (w1 >= 0) & (w2 >= 0)
        z = w0 * Z[a] + w1 * Z[b_] + w2 * Z[c]
        sub = zb[y0:y1 + 1, x0:x1 + 1]; m &= z < sub
        sub[m] = z[m]
        cc = (col[a] + col[b_] + col[c]) / 3
        img[y0:y1 + 1, x0:x1 + 1][m] = cc
    if gun is not None:
        o = gun[:, 3]; f = -gun[:, 2]
        for tt in np.linspace(-0.25, 0.6, 60):
            p = o + f * tt
            gx = ox + (-p[0] if view == 'front' else p[2]) * s; gy = oy - p[1] * s
            if 0 <= gx < size and 0 <= gy < size: img[int(gy), int(gx)] = [0.9, 0.1, 0.1]
    return img
rows = [('idle', 0), ('walk_r', 8), ('run_r', 5), ('crouchwalk_r', 12), ('fp_r', 0), ('fp_p', 0)]
fig, axs = plt.subplots(2, len(rows), figsize=(3 * len(rows), 6))
for k, (n, f) in enumerate(rows):
    M, Gm = clips[n]; f = min(f, len(M) - 1)
    pos, nrm = skin(M[f])
    for r, v in enumerate(['front', 'side']):
        axs[r][k].imshow(render(pos, nrm, v, gun=Gm[f])); axs[r][k].set_title(n + ' ' + v); axs[r][k].axis('off')
plt.tight_layout(); plt.savefig(out, dpi=70)
print('ok', {k: len(v[0]) for k, v in clips.items()})
