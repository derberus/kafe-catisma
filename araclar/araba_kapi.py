# Arabaların ön kapılarını gövdeden kesip ayrı parça yapar (80 sol +x, 90 sağ -x; menteşe ön kenarda), içine koltuk, gösterge
# paneli, direksiyon ve iç kaplama koyar, dokuya arka kapı çizgilerini işler ve camları koyulaştırır.
# Sıra: export_car.py (Blender, 16000 üçgen) -> hafiflet.py car_x:6500:2800 -> build_arac.py -> bu dosya.
# Kullanım: python -P araba_kapi.py <giriş klasörü: car_x.mdl, car_x.jpg (2048), car_x_n.png (normal haritası)> <assets/models>
import sys, struct, numpy as np
from PIL import Image, ImageFilter
from scipy.ndimage import uniform_filter
G, C = sys.argv[1:3]; SEC = sys.argv[3:]; f3 = lambda q: np.asarray(q, float)
# kapı: dışbükey parçalar (z, y); esik: yan yüzün en az |x|'i; ic: taban y, tavan y, arka z, ön z (panel), yarı genişlik, koltuk y, koltuk z
ARAC = dict(
    sedan=dict(kapi=[[(-.10, .33), (.93, .33), (.93, 1.05), (.42, 1.40), (-.10, 1.47)]], esik=.5, kemer=1.08, ic=(.30, 1.42, -.93, .86, .74, .52, -.02), cizgi=[[(-.10, .33), (-.90, .33), (-1.0, .72), (-1.17, 1.06)]]),
    suv=dict(kapi=[[(-.06, .60), (.92, .60), (.92, 1.42), (.50, 1.84), (-.06, 1.87)]], esik=.6, kemer=1.42, ic=(.58, 1.84, -.74, .86, .78, .86, .0), cizgi=[[(-.06, .60), (-.72, .60), (-.84, 1.0), (-.98, 1.16), (-1.0, 1.42), (-.92, 1.86)]]),
    city=dict(kapi=[[(-.52, .28), (.74, .28), (.74, 1.05), (.30, 1.48), (-.52, 1.54)]], esik=.5, kemer=1.10, ic=(.26, 1.50, -.92, .62, .66, .50, -.18), cizgi=[]),
    van=dict(kapi=[[(.86, .84), (1.75, .84), (1.75, 1.36), (1.30, 2.0), (.86, 2.02)], [(.86, .42), (1.27, .42), (1.27, .84), (.86, .84)]], esik=.7, kemer=1.38, ic=(.55, 2.05, .74, 1.78, .84, .95, 1.0), cizgi=[]))

def oku(p):
    b = open(p, 'rb').read(); n = struct.unpack_from('<i', b, 4)[0]; o = 8; P = []
    for _ in range(n):
        m, c = struct.unpack_from('<ii', b, o); l = struct.unpack_from('<3i', b, o + 8); o += 20; v = np.frombuffer(b, '<f4', c * 8, o).reshape(c, 8).astype(float); o += c * 32; ix = np.frombuffer(b, '<u2', sum(l), o).astype(int); o += sum(l) * 2; k = np.r_[0, np.cumsum(l)]; P.append((m, v, [ix[k[i]:k[i + 1]].reshape(-1, 3) for i in range(3)]))
    return P
def duzlemler(pl):   # içe bakan yarı düzlemler (a, b, c): a z + b y + c >= 0
    p = f3(pl); o = p.mean(0); R = []
    for i in range(len(p)):
        d = p[(i + 1) % len(p)] - p[i]; n = f3((-d[1], d[0])) / np.hypot(*d); n = n if n @ (o - p[i]) > 0 else -n; R.append((n[0], n[1], -n @ p[i]))
    return R
def bol(t, h, pay=0.):   # çokgeni (k, 8) yarı düzlemle keser: (içteki, dıştaki)
    d = t[:, 2] * h[0] + t[:, 1] * h[1] + h[2] - pay; A, B = [], []
    for i in range(len(t)):
        j = (i + 1) % len(t); (A if d[i] >= 0 else B).append(t[i])
        if (d[i] >= 0) != (d[j] >= 0): q = t[i] + (t[j] - t[i]) * (d[i] / (d[i] - d[j])); A.append(q); B.append(q)
    return A, B
def kes(t, pls, pay=0.):   # (kapıya düşen çokgenler, dışarıda kalanlar)
    ic, kal = [], [t]
    for h in pls:
        yeni = []
        for c in kal:
            for q in h:
                a, b = bol(c, q, pay)
                if len(b) > 2: yeni.append(f3(b))
                if len(a) < 3: c = None; break
                c = f3(a)
            if c is not None: ic.append(c)
        kal = yeni
    return ic, kal
yel = lambda c: [c[[0, i, i + 1]] for i in range(1, len(c) - 1)]
def kutu(L, x0, y0, z0, x1, y1, z1, uv, egim=0.):   # egim: üstünün z kayması
    P = f3([(x, y, z + (egim if y == y1 else 0)) for x in (x0, x1) for y in (y0, y1) for z in (z0, z1)])
    for q, n in (((0, 1, 3, 2), (-1, 0, 0)), ((4, 6, 7, 5), (1, 0, 0)), ((0, 4, 5, 1), (0, -1, 0)), ((2, 3, 7, 6), (0, 1, 0)), ((0, 2, 6, 4), (0, 0, -1)), ((1, 5, 7, 3), (0, 0, 1))):
        v = np.hstack([P[list(q)], np.tile(f3(n), (4, 1)), np.tile(uv, (4, 1))])
        for t in (v[[0, 1, 2]], v[[0, 2, 3]]): L.append(t if np.cross(t[1, :3] - t[0, :3], t[2, :3] - t[0, :3]) @ f3(n) > 0 else t[[0, 2, 1]])
def halka(L, o, r, k, egim, uv, n=16, m=5):   # direksiyon
    u = f3((1, 0, 0)); w = f3((0, np.cos(egim), -np.sin(egim))); e = np.cross(u, w); P = lambda i, j: o + (u * np.cos(i) + w * np.sin(i)) * (r + k * np.cos(j)) + e * k * np.sin(j); M = lambda i, j: (u * np.cos(i) + w * np.sin(i)) * np.cos(j) + e * np.sin(j)
    for a in range(n):
        for b in range(m):
            i0, i1, j0, j1 = a * 2 * np.pi / n, (a + 1) * 2 * np.pi / n, b * 2 * np.pi / m, (b + 1) * 2 * np.pi / m; q = [np.r_[P(i, j), M(i, j), uv] for i, j in ((i0, j0), (i1, j0), (i1, j1), (i0, j1))]
            for t in (f3([q[0], q[1], q[2]]), f3([q[0], q[2], q[3]])): L.append(t if np.cross(t[1, :3] - t[0, :3], t[2, :3] - t[0, :3]) @ t[0, 3:6] > 0 else t[[0, 2, 1]])
def cizgi_uzak(p, pl):
    d = np.full(p.shape[:-1], 9.)
    for a, b in zip(f3(pl)[:-1], f3(pl)[1:]): s = b - a; k = np.clip(((p - a) @ s) / (s @ s), 0, 1); d = np.minimum(d, np.linalg.norm(p - a - k[..., None] * s, axis=-1))
    return d
for ad, A in ARAC.items():
    if SEC and ad not in SEC: continue
    P = oku(f'{G}/car_{ad}.mdl'); T = np.asarray(Image.open(f'{G}/car_{ad}.jpg').convert('RGB')).astype(float); H, W = T.shape[:2]; NM = np.asarray(Image.open(f'{G}/car_{ad}_n.png').convert('RGB').resize((W, H))).astype(float) / 127.5 - 1
    # ---- doku: kabartma çizgileri koyulaşır, cam koyu mavi olur, arka kapının çizgisi işlenir, boş yere iç mekân renkleri konur ----
    dolu = np.zeros((H, W), bool); POS = np.full((H, W, 3), 99., 'f4')
    for m, v, L in P:
        for t in v[L[0]]:
            a = t[:, 6:8] * (W, H); x0, y0 = np.floor(a.min(0)).astype(int) - 1; x1, y1 = np.ceil(a.max(0)).astype(int) + 1; D = (a[1, 0] - a[0, 0]) * (a[2, 1] - a[0, 1]) - (a[2, 0] - a[0, 0]) * (a[1, 1] - a[0, 1])
            if abs(D) < 1e-9 or x1 - x0 > 900: continue
            X, Y = np.meshgrid(np.arange(max(0, x0), min(W, x1)), np.arange(max(0, y0), min(H, y1))); px, py = X + .5, Y + .5; u = ((px - a[0, 0]) * (a[2, 1] - a[0, 1]) - (a[2, 0] - a[0, 0]) * (py - a[0, 1])) / D; r = ((a[1, 0] - a[0, 0]) * (py - a[0, 1]) - (px - a[0, 0]) * (a[1, 1] - a[0, 1])) / D; k = (u >= -.06) & (r >= -.06) & (u + r <= 1.06)
            dolu[Y[k], X[k]] = True
            if m == 0: POS[Y[k], X[k]] = t[0, :3] * (1 - u - r)[k, None] + t[1, :3] * u[k, None] + t[2, :3] * r[k, None]
    kr = np.hypot(NM[..., 0], NM[..., 1]); T *= (1 - .55 * np.clip((kr - .10) / .5, 0, 1))[..., None]
    lum = T.mean(-1); w_ = dolu * (lum < 125) + 1e-3; bl = lambda q: np.stack([uniform_filter(q[..., k], 25) for k in range(q.shape[-1])], -1)
    S_ = bl(T * w_[..., None]) / bl(w_[..., None]); y_ = POS[..., 1]; UST = (y_ > A['kemer'] - .03) & (y_ < A['ic'][1] + dict(sedan=.03, city=.10).get(ad, .03))
    if ad == 'city': cam = UST & (np.ptp(T, axis=-1) < 34) & (lum < 222)
    else: cam = UST & (S_[..., 0] - S_[..., 2] > (-1.8 if ad in ('sedan', 'suv') else .3)) & (S_[..., 0] - S_[..., 2] < 12) & (np.abs(T[..., 0] - T[..., 2]) < 20) & (lum < 125) & (POS[..., 2] > -1.8)
    cm = np.asarray(Image.fromarray((cam * 255).astype('u1')).filter(ImageFilter.MedianFilter(7)).filter(ImageFilter.GaussianBlur(1))).astype(float)[..., None] / 255
    T = T * (1 - cm) + f3((15, 21, 28)) * (.8 + .5 * np.clip(lum / 100, 0, 1))[..., None] * cm
    for pl in A['cizgi']: d = cizgi_uzak(POS[..., [2, 1]], pl); T *= (1 - .72 * np.clip(1.6 - d / .0045, 0, 1) * (np.abs(POS[..., 0]) > A['esik'] * .8))[..., None]
    I = np.pad(np.cumsum(np.cumsum(dolu, 0), 1), ((1, 0), (1, 0)))
    for K in (48, 32, 24, 16, 12, 10):
        S = I[K:, 2 * K:] - I[:-K, 2 * K:] - I[K:, :-2 * K] + I[:-K, :-2 * K]; y, x = np.unravel_index(S.argmin(), S.shape)
        if S[y, x] == 0: break
    assert S[y, x] == 0, ad
    T[y:y + K, x:x + K] = (30, 30, 33); T[y:y + K, x + K:x + 2 * K] = (72, 66, 60); KOYU = f3(((x + K / 2) / W, (y + K / 2) / H)); KUMAS = f3(((x + 1.5 * K) / W, (y + K / 2) / H))
    Image.fromarray(np.clip(T, 0, 255).astype('u1')).save(f'{C}/car_{ad}.jpg', quality=90, subsampling=0)
    # ---- kapı ----
    PL = [duzlemler(p) for p in A['kapi']]; men = max(q[0] for p in A['kapi'] for q in p); kiyi = np.vstack(A['kapi']); out = {}
    y0, ytav, zar, zon, xi, ko, kz = A['ic']
    def kenar_mi(a, b):   # kesik kenar: iki ucu da aynı kesim çizgisinde (iki parçanın ortak çizgisi sayılmaz)
        for hi, h in enumerate(PL):
            for q in h:
                if len(PL) > 1 and abs(q[0]) < .01 and abs(-q[2] / q[1] - .84) < .02 and max(a[2], b[2]) < 1.275: continue
                if all(abs(p[2] * q[0] + p[1] * q[1] + q[2]) < .0075 for p in (a, b)): return True
        return False
    for li in range(3):
        m, v, L = P[0]; govde = []; K_ = {80: [], 90: []}; kap = []
        for t in v[L[li]]:
            s = np.sign(t[:, 0].mean()); z, y = t[:, 2], t[:, 1]
            if np.abs(t[:, 0]).min() < A['esik'] or z.max() < kiyi[:, 0].min() or z.min() > kiyi[:, 0].max() or y.max() < kiyi[:, 1].min() or y.min() > kiyi[:, 1].max(): govde.append(t); continue
            ic, dis = kes(t, PL); govde += [q for c in dis for q in yel(c)]
            if ic: K_[80 if s > 0 else 90] += [q for c in kes(t, [[(a, b, c - .004) for a, b, c in h] for h in PL])[0] for q in yel(c)]; kap += [(s, c) for c in ic]
        if li < 2:   # kesiğin gövde yanındaki kalınlığı (koyu) ve iç kaplama
            ek = []
            for s, c in kap:
                for i in range(len(c)):
                    a, b = c[i], c[(i + 1) % len(c)]
                    if not kenar_mi(a, b): continue
                    i_ = f3((-s * .10, 0, 0)); mer = f3((0, kiyi[:, 1].mean(), kiyi[:, 0].mean())); n = np.cross(b[:3] - a[:3], i_); n /= np.linalg.norm(n) + 1e-9; o = (a[:3] + b[:3]) / 2; n = n if n @ (mer - o) * f3((0, 1, 1)).max() > 0 else -n
                    V = [np.r_[p, n, KOYU] for p in (a[:3], b[:3], b[:3] + i_, a[:3] + i_)]
                    for t in (f3([V[0], V[1], V[2]]), f3([V[0], V[2], V[3]])): ek.append(t if np.cross(t[1, :3] - t[0, :3], t[2, :3] - t[0, :3]) @ n > 0 else t[[0, 2, 1]])
            for t in list(govde):
                o = t[:, :3].mean(0)
                if not (zar - .25 < o[2] < zon + .55 and o[1] > y0 + .05): continue
                n = t[:, 3:6].mean(0)
                if n @ f3((o[0], (o[1] - (y0 + ytav) / 2) * .8, 0 if o[2] < zon else .3)) < 0: continue
                q = t[[0, 2, 1]].copy(); q[:, :3] -= q[:, 3:6] * .045; q[:, 3:6] *= -1
                if o[1] < A['kemer'] or np.abs(n[1]) > .8: q[:, 6:8] = KOYU
                ek.append(q)
            kutu(ek, -xi, y0 - .02, zar, xi, y0 + .03, zon + .1, KOYU); kutu(ek, -xi * .98, y0, zon - .02, xi * .98, A['kemer'] - .06, zon + .25, KOYU); kutu(ek, -xi, y0, zar - .05, xi, A['kemer'], zar, KOYU)
            kutu(ek, -xi * .96, A['kemer'] - .30, zon - .16, xi * .96, A['kemer'] - .05, zon, KOYU, .05); kutu(ek, -.11, y0, kz - .1, .11, ko + .02, zon - .1, KOYU)
            for s in (-1, 1):
                c = s * xi * .5; w = min(.27, xi * .5 - .10); kutu(ek, c - w, y0 + .04, kz - .22, c + w, ko, kz + .30, KUMAS); kutu(ek, c - w * .94, ko - .02, kz - .34, c + w * .94, ko + .56, kz - .19, KUMAS, -.12); kutu(ek, c - .12, ko + .57, kz - .46, c + .12, min(ko + .76, ytav - .06), kz - .35, KUMAS)
            if ad != 'van': kutu(ek, -xi * .9, y0 + .04, zar + .05, xi * .9, ko, zar + .50, KUMAS); kutu(ek, -xi * .9, ko, zar, xi * .9, ko + .48, zar + .14, KUMAS, -.05)
            c = xi * .5; o = f3((c, A['kemer'] - .13, zon - .30)); halka(ek, o, .175, .016, .42, KOYU); kutu(ek, c - .16, o[1] - .016, o[2] - .02, c + .16, o[1] + .016, o[2] + .005, KOYU); kutu(ek, c - .03, o[1] - .05, o[2], c + .03, o[1] + .02, zon - .1, KOYU)
            kutu(ek, c - .19, A['kemer'] - .06, zon - .15, c + .19, A['kemer'] + .015, zon - .02, KOYU)
            govde += ek
        for mk, s in ((80, 1), (90, -1)):   # kapının iç yüzü ve kalınlığı
            D = K_[mk]; ek = []; i_ = f3((-s * .055, 0, 0)); mer = f3((0, kiyi[:, 1].mean(), kiyi[:, 0].mean()))
            say = {}
            for t in D:
                for i in range(3): a, b = t[i], t[(i + 1) % 3]; ka, kb = tuple(np.round(a[:3], 3)), tuple(np.round(b[:3], 3)); say.setdefault((min(ka, kb), max(ka, kb)), []).append((a, b))
            for t in D:
                q = t[[0, 2, 1]].copy(); q[:, :3] += i_; q[:, 3:6] = (-s, 0, 0)
                if t[:, 1].mean() < A['kemer']: q[:, 6:8] = KOYU
                ek.append(q)
            for e in say.values():
                if len(e) > 1 or not kenar_mi(*e[0]): continue
                a, b = e[0]; n = -np.cross(b[:3] - a[:3], i_); n /= np.linalg.norm(n) + 1e-9; n = n if n @ ((a[:3] + b[:3]) / 2 - mer) > 0 else -n; V = [np.r_[p[:3] + k, n, p[6:8]] for p, k in ((a, 0), (b, 0), (b, i_), (a, i_))]
                for t in (f3([V[0], V[1], V[2]]), f3([V[0], V[2], V[3]])): ek.append(t if np.cross(t[1, :3] - t[0, :3], t[2, :3] - t[0, :3]) @ n > 0 else t[[0, 2, 1]])
            if li < 2:   # kol dayama ve iç kulp
                xk = s * np.median(np.abs(f3([t[:, 0].mean() for t in D if t[:, 1].mean() < A['kemer']]))) - s * .055; z0 = kiyi[:, 0].min(); h = A['kemer'] - .28; kutu(ek, *sorted((xk, xk - s * .06))[:1], h, z0 + .12, max(xk, xk - s * .06), h + .05, z0 + .58, KUMAS); kutu(ek, min(xk, xk - s * .025), h + .12, z0 + .50, max(xk, xk - s * .025), h + .15, z0 + .64, KUMAS)
            out.setdefault(mk, []).append(D + ek)
        out.setdefault(0, []).append(govde)
    R = []
    for mk in (0, 80, 90):   # uzak hâl önce: köşeler ortak dizide
        V = []; n = 0; Ls = [None] * 3; bak = {}
        for li in (2, 1, 0):
            t = f3(out[mk][li]).reshape(-1, 8); k = np.round(t * (2000, 2000, 2000, 60, 60, 60, 4096, 4096)).astype(int); ix = np.empty(len(t), int)
            for i, q in enumerate(map(tuple, k)):
                if q not in bak: bak[q] = len(V); V.append(t[i])
                ix[i] = bak[q]
            ix = ix.reshape(-1, 3); Ls[li] = ix[(ix[:, 0] != ix[:, 1]) & (ix[:, 1] != ix[:, 2]) & (ix[:, 0] != ix[:, 2])]
        R.append((mk, f3(V), Ls))
    R[1:1] = P[1:]
    with open(f'{C}/car_{ad}.mdl', 'wb') as f:
        f.write(b'MDL2' + struct.pack('<i', len(R)))
        for m, v, L in R: assert len(v) < 65535; f.write(struct.pack('<5i', m, len(v), *(q.size for q in L)) + v.astype('<f4').tobytes() + b''.join(q.astype('<u2').tobytes() for q in L))
    print(ad, 'mentese z', men, [(m, len(v), [len(q) for q in L]) for m, v, L in R], 'cam %', round(cam.mean() * 100, 1), flush=True)
