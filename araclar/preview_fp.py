# Birinci şahıs: sadece önkol+el üçgenleri, silah çizgisi; kamera silahın arkasında
import sys, numpy as np, matplotlib
matplotlib.use('Agg'); import matplotlib.pyplot as plt
sys.argv = [sys.argv[0], sys.argv[1], 'x']
exec(open(__file__.replace('preview_fp.py', 'preview_skn.py'), encoding='utf-8').read().split("rows = ")[0])
ARM = {8, 9, 12, 13}
CP = np.array([-0.10, 0.12, 0.24])
armw = np.zeros(nv)
for k in range(4):
    armw += np.where(np.isin(J[:, k], list(ARM)), Wt[:, k], 0)
fig, axs = plt.subplots(1, 2, figsize=(12, 5))
for a, name in enumerate(['fp_r', 'fp_p']):
    M, Gm = clips[name]
    pos, nrm = skin(M[0])
    g = np.vstack([Gm[0], [0, 0, 0, 1]])
    gi = np.linalg.inv(g)
    ph = np.hstack([pos, np.ones((nv, 1))]) @ gi.T  # silah uzayı
    # kamera: silahın 0.3 arkasında, 0.08 yukarıda; perspektif
    cam = ph[:, :3] - CP
    tri = [t for t in I if armw[t].min() > 0.5]
    tri.sort(key=lambda t: cam[t, 2].mean())
    ax = axs[a]
    for t in tri:
        z = -cam[t, 2]
        if (z < 0.02).any(): continue
        x = cam[t, 0] / z; y = cam[t, 1] / z
        nn = nrm[t].mean(0) @ gi[:3, :3].T; c = np.clip(C[t].mean(0) * (0.8 + 1.4 * max(0, nn[1] * 0.6 + nn[2] * 0.5)), 0, 1)
        ax.fill(x, y, color=c, edgecolor=c, lw=0.3)
    gz = np.linspace(-0.7, 0.3, 40)
    gp = np.stack([np.zeros_like(gz), np.zeros_like(gz), gz], 1) - CP
    ok = -gp[:, 2] > 0.02
    ax.plot(gp[ok, 0] / -gp[ok, 2], gp[ok, 1] / -gp[ok, 2], 'r-')
    ax.set_xlim(-1.2, 1.2); ax.set_ylim(-0.8, 0.8); ax.set_aspect('equal'); ax.set_title(name + ' (%d ucgen)' % len(tri))
plt.savefig(sys.argv[2] if len(sys.argv) > 2 else 'fp.png', dpi=70)
