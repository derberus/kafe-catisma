# Buggy ve askeri cip: bütün gövde burada çizilir (hazır model yok). Çıktı car_buggy, car_cip (.mdl MDL2 + .jpg 1024).
# Parçalar: 0 sabit, 10 boya (oyunda bölge rengiyle çarpılır), 30/40 arka, 50/60 ön teker (sağ -x / sol +x). Ön +z, sol +x.
# Kullanım: python -P build_savasarac.py <assets/models>
import sys, struct, numpy as np
from PIL import Image, ImageDraw, ImageFilter
C = sys.argv[1]; f3 = lambda *q: np.array(q, float); nrm = lambda v: v / (np.linalg.norm(v) + 1e-12); PI = np.pi
# ---------------- doku: 1024; sol üst yan görünüş boya, sağ üst üst/ön boya, altta parçalar ----------------
rg = np.random.default_rng(5)
def gurultu(h, w, k):
    a = np.zeros((h, w)); g = 1.
    for s in k: q = Image.fromarray((rg.random((max(2, h // s), max(2, w // s))) * 255).astype('u1')).resize((w, h), Image.BICUBIC); a += np.asarray(q, float) / 255 * g; g *= .6
    return (a - a.min()) / np.ptp(a)
YAMA = dict(yan=(0, 0, 512, 256), ust=(512, 0, 1024, 256), on=(0, 256, 256, 512), kara=(256, 256, 384, 384), jant=(384, 256, 512, 384), lastik=(512, 256, 768, 384), bez=(768, 256, 1024, 512), cam=(256, 384, 384, 512), far=(384, 384, 512, 512), demir=(512, 384, 640, 512), stop=(640, 384, 704, 448), koltuk=(0, 512, 256, 768), motor=(256, 512, 512, 768), yesil=(640, 448, 768, 512), ic=(704, 384, 768, 448), sari=(0, 768, 64, 832))
def doku(cip):
    T = np.zeros((1024, 1024, 3)); 
    def koy(ad, a): x0, y0, x1, y1 = YAMA[ad]; T[y0:y1, x0:x1] = a
    def boya(h, w, camur):   # açık gri taban: renk oyunda gelir; altta çamur, kenarda çizik
        n = gurultu(h, w, (64, 16, 4)); a = np.full((h, w, 3), 196.) * (.90 + .16 * n)[..., None]; c = gurultu(h, w, (90, 24, 8, 3)); y = np.linspace(0, 1, h)[:, None] if camur else np.zeros((h, 1)) + .15
        k = np.clip((y * 1.25 - .62 + (c - .5) * .55) * 2.6, 0, 1)[..., None] * .8; a = a * (1 - k) + f3(158, 138, 108) * (.75 + .4 * n)[..., None] * k
        z = rg.random((h, w)) > .9985; z = np.asarray(Image.fromarray((z * 255).astype('u1')).filter(ImageFilter.MaxFilter(3)), float)[..., None] / 255 * .5; return a * (1 - z) + 110 * z
    def ciz(ad, a, f):
        x0, y0, x1, y1 = YAMA[ad]; im = Image.fromarray(np.clip(a, 0, 255).astype('u1')).resize(((x1 - x0) * 3, (y1 - y0) * 3), Image.BICUBIC); f(ImageDraw.Draw(im), (x1 - x0) * 3, (y1 - y0) * 3); koy(ad, np.asarray(im.resize((x1 - x0, y1 - y0), Image.LANCZOS), float))
    L_ = 4.1 if cip else 3.5; Hh = 2.1
    def yan(d, w, h):
        X = lambda z: (z / L_ + .5) * w; Y = lambda y: (1 - y / Hh) * h; K = (70, 70, 66)
        def cz(*p, g=4): d.line([(X(z), Y(y)) for z, y in p], fill=K, width=g); d.line([(X(z) + 4, Y(y) + 4) for z, y in p], fill=(222, 222, 214), width=2)
        if cip:
            cz((.62, 1.16), (.62, .52), (-.16, .52), (-.16, 1.16)); cz((-.26, 1.16), (-.26, .52), (-.66, .52), (-.80, .80), (-.92, 1.0), (-.92, 1.16)); cz((-1.95, 1.05), (-1.0, 1.05), g=3)
            for z in (-.08, -.84): d.rounded_rectangle([X(z), Y(1.05), X(z) + 40, Y(1.05) + 12], 4, fill=(48, 48, 46))
            for z in (.60, .60, -.28): 
                for y in (.62, 1.05): d.rectangle([X(z) - 8, Y(y), X(z) + 8, Y(y) + 22], fill=(120, 120, 112))
            # beyaz yıldız yerine sade birlik numarası
            for i, s in enumerate('0110'): 
                q = dict(zip('017', ([(0, 0), (1, 0), (1, 2), (0, 2), (0, 0)], [(.5, 0), (.5, 2)], [(0, 0), (1, 0), (.4, 2)])))[s]; d.line([(X(-1.72) + 34 * i + 20 * a, Y(.98) + 22 * b) for a, b in q], fill=(236, 236, 230), width=6)
        else:
            cz((.72, .82), (.72, .36), (-.45, .36)); cz((1.5, .55), (.75, .62), g=3)
        for z in np.arange(-L_ / 2 + .1, L_ / 2, .16): d.ellipse([X(z) - 3, Y(.56) - 3, X(z) + 3, Y(.56) + 3], fill=(120, 120, 112))
    ciz('yan', boya(256, 512, True), yan)
    def ust(d, w, h):
        X = lambda z: (z / L_ + .5) * w; Z = lambda x: (x / 2. + .5) * h; K = (76, 76, 72)
        if cip:
            for x in (-.42, .42): d.line([(X(.74), Z(x)), (X(1.86), Z(x * .9))], fill=K, width=4)
            for i in range(6): d.rounded_rectangle([X(.90 + i * .075), Z(-.22), X(.93 + i * .075), Z(.22)], 5, fill=(52, 52, 50))
        for z in np.arange(-L_ / 2 + .1, L_ / 2, .2):
            for x in (-.88, .88): d.ellipse([X(z) - 3, Z(x) - 3, X(z) + 3, Z(x) + 3], fill=(120, 120, 112))
    ciz('ust', boya(256, 512, False), ust); ciz('on', boya(256, 256, True), lambda d, w, h: None)
    n = gurultu(128, 128, (32, 8, 2)); koy('kara', f3(40, 40, 40) * (.8 + .5 * n)[..., None]); koy('demir', f3(112, 110, 106) * (.7 + .55 * n)[..., None]); koy('yesil', (f3(70, 76, 50) * (.8 + .4 * n)[..., None])[:64]); koy('ic', (f3(58, 60, 48) * (.8 + .4 * n)[..., None])[:64, :64])
    a = np.tile(f3(16, 23, 31), (128, 128, 1)) * (.85 + .3 * np.linspace(1, 0, 128))[:, None, None]; koy('cam', a)
    # lastik: u çevre, v genişlik; yanak ve kesik dişler
    v, u = np.mgrid[0:128, 0:256]; dis = ((u + np.abs(v - 64) * .5) % 32 < 19) & (np.abs(v - 64) > 7); a = np.where(dis, 58., 24.); a[(v < 22) | (v > 105)] = 44; m = gurultu(128, 256, (48, 12, 3)); koy('lastik', a[..., None] * (.75 + .5 * m)[..., None] * f3(1, .98, .93) + (np.clip(m - .55, 0, 1) * 1.6)[..., None] * f3(92, 80, 60))
    yy, xx = np.mgrid[-1:1:128j, -1:1:128j]; r = np.hypot(xx, yy); t = np.arctan2(yy, xx); a = np.full((128, 128), 150.); a[r > .93] = 95; a[(r > .55) & (r < .78) & (np.cos(t * (8 if cip else 5)) > .35)] = 32; a[r < .30] = 175; a[r < .16] = 70; a[(np.hypot(r * np.cos(t * 1) - .0, 0) < 0)] = 0
    for i in range(5): a[np.hypot(xx - .23 * np.cos(i * 2 * PI / 5), yy - .23 * np.sin(i * 2 * PI / 5)) < .035] = 60
    jr = f3(.62, .66, .48) if cip else f3(.95, .95, .92); koy('jant', a[..., None] * jr * (.8 + .35 * gurultu(128, 128, (24, 6)))[..., None])
    y, x = np.mgrid[0:256, 0:256]; a = 118 + 13 * np.sin(x * 1.6) * np.sin(y * 1.6); kiv = gurultu(256, 256, (128, 48, 16)); koy('bez', a[..., None] * f3(.86, .82, .60) * (.62 + .62 * kiv)[..., None])
    a = np.where((x % 42 < 3) | (y % 42 < 3), 30., 64.); koy('koltuk', a[..., None] * f3(1, .97, .9) * (.75 + .4 * gurultu(256, 256, (64, 12)))[..., None])
    a = np.where(r < .92, 225., 60.); a = np.where((np.abs((xx * 6) % 1 - .5) < .06) & (r < .92), 185., a); koy('far', a[..., None] * f3(1, .98, .90)); koy('stop', np.tile(f3(150, 22, 16), (64, 64, 1))); koy('sari', np.tile(f3(214, 120, 20), (64, 64, 1)))
    a = np.where(y % 14 < 5, 34., 105.); koy('motor', a[..., None] * f3(1, .97, .93) * (.6 + .6 * gurultu(256, 256, (48, 12, 4)))[..., None])
    return Image.fromarray(np.clip(T, 0, 255).astype('u1'))
def uv(ad, u, v): ad = 'on' if ad == 'boya' else ad; x0, y0, x1, y1 = YAMA[ad]; u, v = np.clip(u, .012, .988), np.clip(v, .012, .988); return np.stack([(x0 + u * (x1 - x0)) / 1024, (y0 + v * (y1 - y0)) / 1024], -1)
# ---------------- geometri ----------------
class M:
    def __init__(s, L): s.P = {}; s.L = L
    def uc(s, m, p, n, t): s.P.setdefault(m, []).append(np.hstack([np.asarray(p, float), np.asarray(n, float), np.asarray(t, float)]))
    def kap(s, ad, p, n):   # boyanın izdüşümü; öteki yamalar 0.5 m'lik tekrar
        p = np.asarray(p, float); a = np.abs(np.mean(n, 0)); L = s.L
        if ad == 'boya':
            if a[0] >= max(a[1], a[2]) * .9: return uv('yan', p[:, 2] / L + .5, 1 - p[:, 1] / 2.1)
            if a[1] >= a[2]: return uv('ust', p[:, 2] / L + .5, p[:, 0] / 2 + .5)
            return uv('on', p[:, 0] / 2 + .5, 1 - p[:, 1] / 2.1)
        q = p[:, [2, 1]] if a[0] >= max(a[1], a[2]) else p[:, [0, 2]] if a[1] >= a[2] else p[:, [0, 1]]
        k = dict(bez=.9, koltuk=1.3).get(ad, 1.); o = np.floor(q.min(0) * k); r = q * k - q.min(0) * k; r = r / max(1., r.max()); return uv(ad, r[:, 0] * .96 + .02, 1 - r[:, 1] * .96 - .02)
    def cok(s, m, ad, p, n):   # çokgen (dışbükey), yönü normale göre
        p = np.asarray(p, float); n = np.asarray(n, float); n = np.tile(n, (len(p), 1)) if n.ndim == 1 else n; t = s.kap(ad, p, n)
        for i in range(1, len(p) - 1):
            j = [0, i, i + 1]; c = np.cross(p[i] - p[0], p[i + 1] - p[0])
            if np.linalg.norm(c) < 1e-9: continue
            if c @ n[j].mean(0) < 0: j = j[::-1]
            s.uc(m, p[j], n[j], t[j])
    def kutu(s, m, ad, a, b, r=.02, f=None, yok=''):   # yuvarlatılmış kutu
        a, b = np.minimum(a, b).astype(float), np.maximum(a, b).astype(float); c, h = (a + b) / 2, (b - a) / 2; r = min(r, h.min() * .9); D = np.eye(3); g = f or (lambda p: p)
        def yaz(P, Nn):
            P = np.array([g(c + p) for p in P]); s.cok(m, ad, P, np.array(Nn))
        for e in range(3):
            for sg in (-1, 1):
                if '-+'[(sg + 1) // 2] + 'xyz'[e] in yok: continue
                i, j = [k for k in range(3) if k != e]; n = D[e] * sg; P = []
                for si, sj in ((-1, -1), (1, -1), (1, 1), (-1, 1)): p = np.zeros(3); p[e] = sg * h[e]; p[i] = si * (h[i] - r); p[j] = sj * (h[j] - r); P.append(p)
                yaz(P, [n] * 4)
        if r < 1e-4: return
        for e in range(3):
            i, j = [k for k in range(3) if k != e]
            for si in (-1, 1):
                for sj in (-1, 1):
                    P, Q = [], []
                    for se, w in ((-1, 0), (1, 0), (1, 1), (-1, 1)):
                        p = np.zeros(3); p[e] = se * (h[e] - r); p[i] = si * (h[i] - (r if w else 0)); p[j] = sj * (h[j] - (0 if w else r)); P.append(p); Q.append(D[j] * sj if w else D[i] * si)
                    yaz(P, Q)
        for x in (-1, 1):
            for y in (-1, 1):
                for z in (-1, 1): q = f3(x, y, z); yaz([q * (h - r) + D[k] * q[k] * r for k in range(3)], [D[k] * q[k] for k in range(3)])
    def boru(s, m, ad, yol, r, n=8, uc=True):
        yol = np.asarray(yol, float); T = np.gradient(yol, axis=0) if len(yol) > 2 else np.tile(yol[1] - yol[0], (2, 1)); T = np.array([nrm(t) for t in T]); up = f3(0, 1, 0) if abs(T[0][1]) < .9 else f3(1, 0, 0); H = []
        for p, t in zip(yol, T): x = nrm(np.cross(up, t)); y = np.cross(t, x); up = y; H.append((p, x, y))
        for i in range(len(yol) - 1):
            for k in range(n):
                q = []; w = []
                for (p, x, y), kk in ((H[i], k), (H[i], k + 1), (H[i + 1], k + 1), (H[i + 1], k)): a = kk * 2 * PI / n; d = x * np.cos(a) + y * np.sin(a); q.append(p + d * r); w.append(d)
                s.cok(m, ad, q, w)
        if uc:
            for (p, x, y), t in ((H[0], -T[0]), (H[-1], T[-1])): s.cok(m, ad, [p + (x * np.cos(k * 2 * PI / n) + y * np.sin(k * 2 * PI / n)) * r for k in range(n)], t)
    def silindir(s, m, ad, o, ek, r, b, n=16, on=None):   # ekseni ek olan silindir; on: ön yüz yaması
        o, ek = np.asarray(o, float), nrm(np.asarray(ek, float)); x = nrm(np.cross(ek, f3(0, 1, 0) if abs(ek[1]) < .9 else f3(1, 0, 0))); y = np.cross(ek, x); K = [(x * np.cos(k * 2 * PI / n) + y * np.sin(k * 2 * PI / n)) for k in range(n + 1)]
        for k in range(n): s.cok(m, ad, [o + K[k] * r - ek * b, o + K[k + 1] * r - ek * b, o + K[k + 1] * r + ek * b, o + K[k] * r + ek * b], [K[k], K[k + 1], K[k + 1], K[k]])
        for sg in (-1, 1):
            for k in range(n):
                p = f3(o + ek * b * sg, o + ek * b * sg + K[k] * r, o + ek * b * sg + K[k + 1] * r).reshape(3, 3); q = on if on and sg > 0 else ad; t = np.array([uv(q, .5, .5), uv(q, .5 + .48 * np.cos(k * 2 * PI / n), .5 - .48 * np.sin(k * 2 * PI / n)), uv(q, .5 + .48 * np.cos((k + 1) * 2 * PI / n), .5 - .48 * np.sin((k + 1) * 2 * PI / n))])
                j = [0, 1, 2] if np.cross(p[1] - p[0], p[2] - p[0]) @ (ek * sg) > 0 else [0, 2, 1]; s.uc(m, p[j], np.tile(ek * sg, (3, 1)), t[j])
    def kesit(s, m, ad, pr, x0, x1, r=.03, f=None, ust=None):   # yan kesit (z, y) x boyunca; kenarı pahlı
        pr = np.asarray(pr, float); A = np.sum(pr[:, 0] * np.roll(pr[:, 1], -1) - np.roll(pr[:, 0], -1) * pr[:, 1]); pr = pr if A > 0 else pr[::-1]; k = len(pr); g = f or (lambda p: p)
        E = np.roll(pr, -1, 0) - pr; en = np.array([nrm(np.array([e[1], -e[0]])) for e in E]); Vn = []
        for i in range(k): a, b = en[i - 1], en[i]; Vn.append((a, b) if a @ b < .80 else (nrm(a + b),) * 2)
        ic = np.array([pr[i] - nrm(en[i - 1] + en[i]) * r / max(.5, np.sqrt((1 + en[i - 1] @ en[i]) / 2)) for i in range(k)]); D3 = lambda q, x: g(f3(x, q[1], q[0])); N3 = lambda q: f3(0, q[1], q[0])
        for i in range(k):
            j = (i + 1) % k; a, b = N3(Vn[i][1]), N3(Vn[j][0]); s.cok(m, ust or ad, [D3(pr[i], x0 + r), D3(pr[j], x0 + r), D3(pr[j], x1 - r), D3(pr[i], x1 - r)], np.array([a, b, b, a]))
            for x, sg in ((x0, -1), (x1, 1)): nx = f3(sg, 0, 0); s.cok(m, ad, [D3(pr[i], x - sg * r), D3(pr[j], x - sg * r), D3(ic[j], x), D3(ic[i], x)], np.array([a, b, nx, nx]))
        for x, sg in ((x0, -1), (x1, 1)):
            for t in kulak(ic): s.cok(m, ad, [D3(ic[i], x) for i in t], f3(sg, 0, 0))
    def teker(s, m, o, r, w, sg, n=28, jr=.55):   # iri dişli lastik; sg: dış yan
        P = [(.60, .42), (.80, .50), (.93, .50), (.985, .40), (1., .22), (1., -.22), (.985, -.40), (.93, -.50), (.80, -.50), (.60, -.42)]; o = np.asarray(o, float); Nn = []
        for i in range(len(P)): a = f3(*P[max(0, i - 1)], 0); b = f3(*P[min(len(P) - 1, i + 1)], 0); d = (b - a) * f3(r, w, 1); q = nrm(f3(-d[1], d[0], 0)); Nn.append(q if q[0] > -.2 else -q)
        Nn = [nrm(f3(*(q[:2]), 0)) if i not in (0, 9) else f3(.2, np.sign(P[i][1]), 0) for i, q in enumerate(Nn)]; Nn = [q if q @ f3(P[i][0] - .75, P[i][1], 0) > 0 else -q for i, q in enumerate(Nn)]
        for k in range(n):
            a0, a1 = k * 2 * PI / n, (k + 1) * 2 * PI / n
            for i in range(len(P) - 1):
                q, nn, t = [], [], []
                for a, j, kk in ((a0, i, k), (a1, i, k + 1), (a1, i + 1, k + 1), (a0, i + 1, k)):
                    d = f3(0, np.sin(a), np.cos(a)); rr = P[j][0] * r * (1 + (.012 if (k % 2) and 3 <= j <= 6 else 0)); q.append(o + d * rr + f3(P[j][1] * w, 0, 0)); nn.append(d * Nn[j][0] + f3(Nn[j][1], 0, 0)); t.append(uv('lastik', (k % 8 + kk - k) / 8, j / 9))
                for tr in ((0, 1, 2), (0, 2, 3)):
                    tr = list(tr); p = np.array(q)[tr]; c = np.cross(p[1] - p[0], p[2] - p[0]); tr = tr if c @ np.array(nn)[tr].mean(0) > 0 else tr[::-1]; s.uc(m, np.array(q)[tr], np.array(nn)[tr], np.array(t)[tr])
        s.silindir(m, 'kara', o, f3(1, 0, 0), r * .62, w * .30, 20); s.silindir(m, 'demir', o + f3(sg * w * .31, 0, 0), f3(sg, 0, 0), r * .60, w * .05, 20, 'jant'); s.silindir(m, 'demir', o + f3(sg * w * .40, 0, 0), f3(sg, 0, 0), r * .13, w * .08, 10)
    def bitir(s, ad, im):   # üç uzaklık: yakın tam; orta ve uzak için ince parçalar atılır
        n0 = 0; b = b''
        for m in sorted(s.P):
            t = np.array(s.P[m]); kos = t.reshape(-1, 8); q = np.round(kos * (4000, 4000, 4000, 100, 100, 100, 8192, 8192)).astype(int); _, ix, inv = np.unique(q, axis=0, return_index=True, return_inverse=True); v = kos[ix]; I = inv.reshape(-1, 3); al = np.linalg.norm(np.cross(t[:, 1, :3] - t[:, 0, :3], t[:, 2, :3] - t[:, 0, :3]), axis=1) / 2
            L = [I, I[al > 4e-4], I[al > (1.2e-3 if m < 30 else 9e-4)]]; assert len(v) < 65536; n0 += len(I); b += struct.pack('<5i', m, len(v), *(len(l) * 3 for l in L)) + v.astype('<f4').tobytes() + np.concatenate(L).astype('<u2').tobytes()
        open(f'{C}/car_{ad}.mdl', 'wb').write(b'MDL2' + struct.pack('<i', len(s.P)) + b); im.save(f'{C}/car_{ad}.jpg', quality=90, subsampling=0); print(ad, 'ucgen', n0, 'parca', sorted(s.P))
def kulak(p):   # kulak kesme
    I = list(range(len(p))); R = []; cr = lambda a, b, c: (b[0] - a[0]) * (c[1] - a[1]) - (b[1] - a[1]) * (c[0] - a[0]); g = 0
    while len(I) > 3 and g < 9999:
        g += 1
        for k in range(len(I)):
            a, b, c = I[k - 1], I[k], I[(k + 1) % len(I)]
            if cr(p[a], p[b], p[c]) <= 1e-10: continue
            if any(cr(p[a], p[b], p[q]) >= 0 and cr(p[b], p[c], p[q]) >= 0 and cr(p[c], p[a], p[q]) >= 0 for q in I if q not in (a, b, c)): continue
            R.append((a, b, c)); I.pop(k); break
        else: break
    return R + [tuple(I)]
yay = lambda z, y, r, a0, a1, n: [(z + r * np.cos(a), y + r * np.sin(a)) for a in np.linspace(np.radians(a0), np.radians(a1), n)]
def cift(f):
    for sg in (-1, 1): f(sg)
# ================= askeri cip =================
B = 10; m = M(4.1); ZO, ZA, Y, R = 1.20, -1.18, .385, .385
govde = [(-1.96, .60), (-1.97, 1.14), (-1.93, 1.17), (.72, 1.17), (.80, 1.13), (.80, .50), (.62, .46), (-.68, .46)] + yay(ZA, .42, .50, 5, 175, 9) + [(-1.70, .56)]
m.kesit(B, 'boya', govde, -.90, .90, .035)
kap = lambda p: f3(p[0] * (1 - .10 * np.clip((p[2] - .8) / 1.1, 0, 1)), p[1] + .025 * (1 - (p[0] / .66) ** 2) * (p[1] > 1.0), p[2])
m.kesit(B, 'boya', [(.76, .62), (.76, 1.165), (1.30, 1.155), (1.80, 1.10), (1.90, 1.04), (1.92, .62)], -.66, .66, .05, kap)
def camurluk(sg):
    a, b = sorted((sg * .56, sg * .92)); m.kesit(B, 'boya', [(.70, .52), (.70, .98), (.80, .985)] + [(z, y) for z, y in [(1.50, .975), (1.74, .93), (1.90, .82), (1.92, .66)]] + [(1.72, .60)] + yay(ZO, .42, .49, 12, 172, 9), a, b, .03)
    m.silindir(B, 'boya', (sg * .60, .93, 1.90), (0, 0, 1), .125, .06, 18); m.silindir(0, 'demir', (sg * .60, .93, 1.955), (0, 0, 1), .112, .012, 18, 'far'); m.silindir(0, 'sari', (sg * .80, .80, 1.915), (0, 0, 1), .04, .012, 10)
    m.kutu(0, 'kara', (sg * .905, .60, -1.80), (sg * .925, .98, -1.62), .005); m.kutu(0, 'stop', (sg * .74 - .05, .74, -1.99), (sg * .74 + .05, .90, -1.965), .008)   # yan yansıtıcı ve stop
    m.boru(0, 'kara', [(sg * .90, 1.18, .60), (sg * 1.03, 1.28, .66), (sg * 1.05, 1.36, .66)], .011, 6); m.kutu(0, 'kara', (sg * 1.05 - .075, 1.34, .645), (sg * 1.05 + .075, 1.56, .675), .012)   # ayna
    m.kutu(0, 'demir', (sg * .86, .30, -.52), (sg * .98, .335, .55), .01); [m.boru(0, 'kara', [(sg * .80, .46, z), (sg * .92, .32, z)], .016, 6) for z in (-.4, .42)]   # basamak
    # bez kapı üstü: çerçeveli pencere
    on, ar = [(.60, 1.18), (.42, 1.80), (-.20, 1.84), (-.20, 1.18)], [(-.26, 1.18), (-.26, 1.84), (-1.02, 1.83), (-1.02, 1.18)]
    for q in (on, ar):
        q = np.array(q); o = q.mean(0); ic = o + (q - o) * .80; X = lambda y: sg * (.888 - .06 * (y - 1.18) / .66)
        for i in range(4): j = (i + 1) % 4; m.cok(0, 'bez', [f3(X(p[1]) + sg * .012, p[1], p[0]) for p in (q[i], q[j], ic[j], ic[i])], f3(sg, .09, 0)); m.cok(0, 'kara', [f3(X(ic[i][1]) + sg * .012, ic[i][1], ic[i][0]), f3(X(ic[j][1]) + sg * .012, ic[j][1], ic[j][0]), f3(X(ic[j][1]) - sg * .01, ic[j][1], ic[j][0]), f3(X(ic[i][1]) - sg * .01, ic[i][1], ic[i][0])], np.append([0], (o - (ic[i] + ic[j]) / 2)[::-1]))
        m.cok(0, 'cam', [f3(X(p[1]) - sg * .004, p[1], p[0]) for p in ic], f3(sg, .09, 0))
    m.boru(0, 'demir', [(sg * .905, .86, -.30), (sg * .93, .86, -.30), (sg * .93, .86, -.18), (sg * .905, .86, -.18)], .009, 5)
cift(camurluk)
# bez tavan: hafif çökük, arkada dik; önde cam çerçevesi
bz = lambda p: f3(p[0] * (1 - .075 * np.clip((p[1] - 1.18) / .7, 0, 1)), p[1] - .018 * np.sin((p[2] + 1.9) * 7.5) ** 2 * (p[1] > 1.7) - .03 * (p[0] / .85) ** 2 * (p[1] > 1.7), p[2])
for z0, z1 in ((-1.92, -1.40), (-1.40, -.90), (-.90, -.40), (-.40, .08), (.08, .44)): m.kutu(0, 'bez', (-.89, 1.83, z0), (.89, 1.93, z1), .045 if z1 > .4 or z0 < -1.9 else .001, bz)
m.kutu(0, 'bez', (-.888, 1.17, -1.94), (.888, 1.90, -1.02), .05, bz); m.kutu(0, 'cam', (-.42, 1.38, -1.955), (.42, 1.68, -1.93), .003)
cp = lambda p: f3(p[0] * (1 - .06 * (p[1] - 1.17) / .7), p[1], p[2] - .27 * (p[1] - 1.17))
for a, b in (((-.86, 1.17, .66), (.86, 1.25, .72)), ((-.86, 1.81, .66), (.86, 1.89, .72)), ((-.86, 1.17, .66), (-.79, 1.89, .72)), ((.79, 1.17, .66), (.86, 1.89, .72)), ((-.025, 1.2, .665), (.025, 1.86, .715))): m.kutu(B, 'boya', a, b, .015, cp)
m.kutu(0, 'cam', (-.80, 1.24, .675), (.80, 1.83, .69), .001, cp)
for x in (-.40, .36): m.boru(0, 'kara', [cp(f3(x, 1.27, .73)), cp(f3(x - .28, 1.50, .725))], .008, 5)
# ızgara: dikey yarıklar; tampon, çekme halkası, vinç
for i in range(9): x = -.34 + i * .085; m.kutu(0, 'kara', (x - .024, .70, 1.905), (x + .024, 1.0, 1.932), .004)
m.kutu(0, 'kara', (-.92, .50, 1.95), (.92, .64, 2.05), .025); m.kutu(0, 'kara', (-.86, .50, -2.06), (-.40, .62, -1.97), .02); m.kutu(0, 'kara', (.40, .50, -2.06), (.86, .62, -1.97), .02)
cift(lambda s: (m.boru(0, 'demir', [(s * .5 + .05 * np.cos(a), .57 + .05 * np.sin(a), 2.07) for a in np.linspace(0, 2 * PI, 9)], .011, 5, False), m.kutu(0, 'kara', (s * .34 - .04, .44, .9), (s * .34 + .04, .56, 1.98), .01)))
m.silindir(0, 'demir', (0, .60, 2.0), (1, 0, 0), .06, .16, 12); m.kutu(0, 'kara', (-.23, .52, 1.95), (-.17, .69, 2.08), .01); m.kutu(0, 'kara', (.17, .52, 1.95), (.23, .69, 2.08), .01)
# yedek teker, bidon, kürek, anten, egzoz, dingiller
m.teker(0, (0, 0, 0), .37, .2, 1, 24); q = m.P[0][-1:]; son = len(m.P[0])
ek = [i for i in range(len(m.P[0]))]; M0 = M(4.1); M0.teker(0, (0, 0, 0), .37, .2, 1, 24); kc = len(M0.P[0]); yd = np.array(m.P[0][-kc:]); m.P[0] = m.P[0][:-kc]
z = yd.copy(); z[..., [0, 1, 2]] = yd[..., [2, 1, 0]] * (1, 1, -1); z[..., [3, 4, 5]] = yd[..., [5, 4, 3]] * (1, 1, -1); z[..., 0] += .30; z[..., 1] += .98; z[..., 2] -= 2.09; m.P[0] += list(z)
m.kutu(0, 'yesil', (-.62, .66, -2.13), (-.28, 1.12, -1.98), .03); m.boru(0, 'yesil', [(-.55, 1.12, -2.055), (-.55, 1.17, -2.055), (-.35, 1.17, -2.055), (-.35, 1.12, -2.055)], .012, 6); m.kutu(0, 'kara', (-.64, .85, -2.14), (-.26, .90, -1.97), .004)
m.boru(0, 'ic', [(.915, 1.10, -1.72), (.915, 1.10, -.98)], .014, 6); m.kutu(0, 'demir', (.90, 1.02, -1.02), (.93, 1.18, -.80), .008); m.boru(0, 'kara', [(-.84, 1.17, -1.86), (-.86, 1.9, -1.90), (-.90, 2.75, -2.02)], .006, 5)
m.boru(0, 'demir', [(-.45, .36, .6), (-.5, .34, -.5), (-.72, .34, -.75), (-.96, .34, -.78)], .03, 7)
for z in (ZO, ZA): m.boru(0, 'kara', [(-.72, Y, z), (.72, Y, z)], .045, 8); m.silindir(0, 'kara', (.12, Y, z), (0, 0, 1), .13, .10, 12)
m.kutu(0, 'kara', (-.60, .34, -1.6), (.60, .50, 1.6), .03)
for k, x, z in ((30, -1, ZA), (40, 1, ZA), (50, -1, ZO), (60, 1, ZO)): m.teker(k, (x * .755, Y, z), R, .215, x)
m.bitir('cip', doku(True))
# ================= buggy =================
m = M(3.5); ZO, ZA = 1.25, -1.10; RO, RA = .33, .36
def yan(s):
    T = lambda *y, r=.024, n=8: m.boru(10, 'boya', [f3(s * p[0], p[1], p[2]) for p in y], r, n)
    T((.56, .34, .85), (.62, .34, .3), (.62, .34, -.55), (.46, .40, -1.45)); T((.30, .42, 1.52), (.44, .60, 1.15), (.58, .74, .72), (.64, .78, .2), (.64, .78, -.55), (.50, .82, -1.5))
    T((.58, .74, .72), (.57, .98, .56), (.53, 1.50, .18), (.50, 1.64, -.02), (.50, 1.68, -.30), (.50, 1.66, -.62), (.50, 1.52, -.80), (.48, .98, -1.45), (.46, .82, -1.62)); T((.62, .34, -.55), (.64, .78, -.58), (.50, 1.66, -.62)); T((.56, .34, .85), (.58, .74, .72)); T((.62, .34, .1), (.64, .78, .1)); T((.62, .36, .1), (.63, .76, -.55), r=.018); T((.46, .40, -1.45), (.46, .82, -1.62)); T((.63, .78, -.58), (.49, 1.25, -1.12), r=.018); T((.30, .36, 1.50), (.56, .34, .85)); T((.30, .36, 1.50), (.30, .42, 1.52))
    # salıncak ve yaylar
    for z, rr in ((ZO, RO), (ZA, RA)):
        k = .30 if z > 0 else .44
        for dz in (-.16, .16): m.boru(0, 'kara', [(s * k, .36, z + dz * 1.3), (s * .70, rr, z)], .02, 7); m.boru(0, 'kara', [(s * k, .50, z + dz), (s * .70, rr + .09, z)], .016, 7)
        a, b = f3(s * .62, rr + .06, z), f3(s * (.40 if z > 0 else .47), .84 if z > 0 else .98, z - (.10 if z > 0 else .06)); m.boru(0, 'demir', [a, b], .018, 7); d = b - a; u = nrm(np.cross(d, f3(0, 0, 1))); w = nrm(np.cross(d, u)); m.boru(0, 'stop', [a + d * (.25 + .6 * t) + (u * np.cos(t * 6 * 2 * PI) + w * np.sin(t * 6 * 2 * PI)) * .045 for t in np.linspace(0, 1, 49)], .009, 5)
    # çamurluk: bükülmüş sac
    for z, rr, x0, x1, a0, a1 in ((ZO, RO + .09, .58, .92, 35, 150), (ZA, RA + .10, .58, .94, 25, 150)):
        q = yay(z, rr - .03, rr, a0, a1, 9)
        for i in range(8):
            A, Bb = q[i], q[i + 1]; na = lambda p: nrm(f3(0, p[1] - rr + .03, p[0] - z)); U = [f3(s * x0, A[1], A[0]), f3(s * x0, Bb[1], Bb[0]), f3(s * x1, Bb[1], Bb[0]), f3(s * x1, A[1], A[0])]; nn = np.array([na(A), na(Bb), na(Bb), na(A)]); m.cok(10, 'boya', U, nn); m.cok(0, 'kara', [p - n * .012 for p, n in zip(U, nn)], -nn)
    m.kutu(10, 'boya', (s * .625, .40, -.52), (s * .645, .74, .70), .006)   # yan sac
    # koltuk, kemer, far, stop, ayna
    c = s * .27; m.kutu(0, 'koltuk', (c - .20, .42, -.42), (c + .20, .56, .12), .05); m.kutu(0, 'koltuk', (c - .20, .50, -.56), (c + .20, 1.12, -.42), .05, lambda p: p - f3(0, 0, .22 * (p[1] - .5))); m.kutu(0, 'koltuk', (c - .11, 1.13, -.70), (c + .11, 1.30, -.58), .04)
    for k in (-.09, .09): m.boru(0, 'stop', [(c + k, 1.10, -.565), (c + k * .8, .85, -.455), (c + k * .5, .60, -.36)], .014, 5)
    m.silindir(0, 'kara', (s * .30, .70, 1.42), (0, .1, 1), .095, .05, 16); m.silindir(0, 'demir', (s * .30, .706, 1.475), (0, .1, 1), .085, .01, 16, 'far'); m.kutu(0, 'stop', (s * .40 - .05, .84, -1.66), (s * .40 + .05, .89, -1.63), .01)
    for x in (.14, .38): m.silindir(0, 'kara', (s * x, 1.74, .0), (0, 0, 1), .075, .045, 14); m.silindir(0, 'demir', (s * x, 1.74, .05), (0, 0, 1), .066, .008, 14, 'far')
cift(yan)
for q, r in (([(-.50, 1.64, -.02), (.50, 1.64, -.02)], .024), ([(-.50, 1.66, -.62), (.50, 1.66, -.62)], .024), ([(-.57, .98, .56), (.57, .98, .56)], .02), ([(-.58, .74, .72), (.58, .74, .72)], .024), ([(-.50, 1.66, -.62), (.62, .80, -.60)], .018), ([(-.46, .82, -1.62), (.46, .82, -1.62)], .024), ([(-.46, .40, -1.45), (.46, .40, -1.45)], .024), ([(-.30, .42, 1.52), (.30, .42, 1.52)], .024), ([(-.30, .66, 1.60), (.30, .66, 1.60)], .022), ([(-.48, .98, -1.45), (.48, .98, -1.45)], .02), ([(-.50, 1.68, -.3), (.50, 1.68, -.3)], .02)): m.boru(10, 'boya', q, r)
cift(lambda s: (m.boru(10, 'boya', [(s * .30, .42, 1.52), (s * .30, .66, 1.60), (s * .36, .60, 1.30)], .02), None))
m.kutu(0, 'demir', (-.60, .30, -.95), (.60, .335, .90), .008); m.kesit(10, 'boya', [(.70, .40), (.70, .82), (1.10, .74), (1.48, .58), (1.50, .40)], -.28, .28, .03, lambda p: f3(p[0] * (1.55 - .62 * np.clip((p[2] - .7) / .8, 0, 1)), p[1], p[2]))   # burun
m.kutu(0, 'kara', (-.55, .74, .50), (.55, .92, .66), .03); m.kutu(0, 'kara', (-.11, .33, -.35), (.11, .50, .55), .02); m.boru(0, 'demir', [(0, .50, .12), (0, .72, .06)], .012, 6); m.silindir(0, 'kara', (0, .74, .055), (0, 1, 0), .028, .025, 10)
o = f3(.27, .93, .33); e = nrm(f3(0, .45, -1)); u = f3(1, 0, 0); w = np.cross(e, u); m.boru(0, 'kara', [o + (u * np.cos(a) + w * np.sin(a)) * .16 for a in np.linspace(0, 2 * PI, 19)], .015, 7, False); m.boru(0, 'kara', [o - u * .15, o + u * .15], .012, 6); m.boru(0, 'demir', [o, (.27, .84, .55)], .018, 7)
m.kutu(10, 'boya', (-.50, 1.685, -.60), (.50, 1.70, -.03), .004)   # tavan sacı
# motor: blok, kapak, filtre, egzoz, radyatör
m.kutu(0, 'motor', (-.27, .42, -1.42), (.27, .78, -.72), .03); m.kutu(0, 'demir', (-.20, .78, -1.34), (.20, .90, -.82), .03); m.silindir(0, 'kara', (.0, .98, -1.05), (0, 1, 0), .12, .06, 16); m.silindir(0, 'demir', (0, 1.05, -1.05), (0, 1, 0), .125, .012, 16)
for x in (-.16, -.05, .06, .17): m.boru(0, 'demir', [(x, .72, -1.36), (x, .74, -1.50), (x * .4 + .12, .66, -1.62)], .022, 7)
m.boru(0, 'demir', [(.12, .66, -1.60), (.30, .64, -1.70), (.42, .70, -1.78)], .045, 10); m.kutu(0, 'motor', (-.42, .88, -.86), (.42, 1.24, -.78), .01, lambda p: p - f3(0, 0, .3 * (p[1] - .88))); m.kutu(0, 'yesil', (-.60, .80, -1.5), (-.30, 1.12, -1.30), .03); m.kutu(0, 'yesil', (.36, .82, -1.46), (.60, 1.02, -1.12), .03)
for z, r in ((ZO, RO), (ZA, RA)): m.boru(0, 'kara', [(-.70, r, z), (.70, r, z)], .02, 7)
m.boru(0, 'kara', [(-.46, .82, -1.60), (-.50, 1.6, -1.66), (-.56, 2.35, -1.78)], .006, 5); m.boru(0, 'stop', [(-.56, 2.35, -1.78), (-.575, 2.5, -1.80)], .011, 5)
for k, x, z, r, w in ((30, -1, ZA, RA, .29), (40, 1, ZA, RA, .29), (50, -1, ZO, RO, .22), (60, 1, ZO, RO, .22)): m.teker(k, (x * .77, r, z), r, w, x)
m.bitir('buggy', doku(False))
