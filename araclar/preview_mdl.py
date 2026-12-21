# .mdl önizleme: yandan (z-y) ve üstten (z-x) dokulu nokta bulutu
import struct, sys, numpy as np, matplotlib
matplotlib.use('Agg')
import matplotlib.pyplot as plt
import matplotlib.image as mpimg
names = sys.argv[1:-1]; out = sys.argv[-1]
fig, axs = plt.subplots(len(names), 2, figsize=(14, 3.2 * len(names)))
for r, n in enumerate(names):
    b = open(n + '.mdl', 'rb').read()
    np_ = struct.unpack_from('<i', b, 4)[0]; off = 8; V = []; M = []
    for _ in range(np_):
        m, c = struct.unpack_from('<ii', b, off); off += 8
        a = np.frombuffer(b, '<f4', c * 8, off).reshape(-1, 8); off += c * 32
        V.append(a); M += [m] * c
    V = np.vstack(V); M = np.array(M)
    tex = mpimg.imread(n + '.jpg') / 255.0
    h, w = tex.shape[:2]
    u = np.clip((V[:, 6] % 1) * w, 0, w - 1).astype(int); v = np.clip((V[:, 7] % 1) * h, 0, h - 1).astype(int)
    col = tex[v, u, :3]; col[M == 1] = [0.8, 0.6, 0.2]
    lit = 0.45 + 0.55 * np.clip(V[:, 4] * 0.6 + V[:, 3] * 0.4 + 0.3, 0, 1)
    col = np.clip(col * lit[:, None], 0, 1)
    for k, (i, j, t) in enumerate([(2, 1, 'yandan: sol = namlu (-z)'), (2, 0, 'ustten')]):
        ax = axs[r][k]; order = np.argsort(V[:, 0] if k == 0 else V[:, 1])
        ax.scatter(V[order, i], V[order, j], c=col[order], s=1); ax.set_aspect('equal'); ax.set_title(n + ' ' + t)
plt.tight_layout(); plt.savefig(out, dpi=80)
