# Gökyüzü (üst yarıküre, eş dikdörtgen): derinlikli mavi, ışık alan kümülüs bulutları ve güneş. Tamamen hesapla üretilir.
# Kullanım: python -P build_sky.py <sky.jpg>
import sys, numpy as np
from PIL import Image
W, H = 2048, 512; rng = np.random.default_rng(11)
SUN = np.array([.50, .72, .42]); SUN /= np.linalg.norm(SUN)      # Renderer.SUN ile aynı
u = (np.arange(W) + .5) / W * 2 * np.pi; el = (1 - (np.arange(H) + .5) / H) * np.pi / 2
E, U = np.meshgrid(el, u, indexing='ij'); D = np.stack([np.cos(E) * np.sin(U), np.sin(E), -np.cos(E) * np.cos(U)], -1)
P = rng.random((256, 256))
def vn(x, y):
    xi = np.floor(x).astype(int); yi = np.floor(y).astype(int); fx = x - xi; fy = y - yi; fx = fx * fx * fx * (fx * (fx * 6 - 15) + 10); fy = fy * fy * fy * (fy * (fy * 6 - 15) + 10)
    g = lambda a, b: P[a & 255, b & 255]
    return (g(xi, yi) * (1 - fx) + g(xi + 1, yi) * fx) * (1 - fy) + (g(xi, yi + 1) * (1 - fx) + g(xi + 1, yi + 1) * fx) * fy
def fbm(x, y, o=7):
    s = 0; a = .5
    for k in range(o): s += a * vn(x + 17.3 * k, y + 9.1 * k); x, y = (x * 1.6 + y * 1.2) , (-x * 1.2 + y * 1.6); a *= .5
    return s
t = 1 / (D[..., 1] + .11); X = D[..., 0] * t * 1.25 + 40; Z = D[..., 2] * t * 1.25 + 40
def dens(x, z):
    w = fbm(x * .7 + 5, z * .7, 4); return np.clip((fbm(x + w * .9, z + w * .9) - .52 + .10 * (vn(x * .35, z * .35) - .5)) * 5.2, 0, 1)
d = dens(X, Z); l = np.clip(1.15 - .55 * dens(X + SUN[0] * .22, Z + SUN[2] * .22) - .5 * dens(X + SUN[0] * .5, Z + SUN[2] * .5) - .25 * d, .25, 1.1)
h = np.clip(D[..., 1], 0, 1); c = (D @ SUN).clip(0, 1)
sky = np.array([.86, .90, .95]) * np.exp(-h * 5.0)[..., None] + np.array([.22, .43, .74]) * (1 - np.exp(-h * 5.0))[..., None]
sky += np.array([1, .85, .6]) * (.30 * c ** 12 + .35 * c ** 90)[..., None]
cl = np.array([.60, .65, .73]) * (1 - l)[..., None] + np.array([1.03, 1.0, .96]) * l[..., None]
a = (d * np.clip((h - .015) * 9, 0, 1) * .94)[..., None]; img = sky * (1 - a) + cl * a
img += np.array([1, .97, .88]) * (np.clip((c - .99935) * 4000, 0, 1) * (1 - a[..., 0] * .6))[..., None]
img[-6:] = img[-6:].mean(1, keepdims=True) * .5 + img[-6:] * .5
Image.fromarray((np.clip(img, 0, 1) * 255).astype('uint8')).save(sys.argv[1], quality=88); print('SKY')
