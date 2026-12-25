# Yere yatma ("yat": çömelmeden yüzükoyuna geçiş), yatarak bekleme ("prone") ve sürünme ("crawl"); her silah tutuşu için ayrı klip. Tekrar çalıştırılabilir.
# Kullanım: python -P surunme.py <girdi soldier.skn> <çıktı.skn>      comelme.py ve hareket_uydur.py'den SONRA çalıştırılmalı.
# Kök noktası göğsün altındadır: baş öne, bacaklar arkaya uzanır. STRIDE, Renderer.GAIT_V["crawl"] ile aynı hızı verir.
import os, sys, struct, math, numpy as np
sys.path.append(os.path.dirname(os.path.abspath(__file__)))
from comelme import REST, nrm, rot, swing, mix, ap, yer
REST = np.array(REST, float); STRIDE = .80; HIZ = .95
X = (1, 0, 0); Y = (0, 1, 0); Z = (0, 0, 1); I3 = np.eye(3)
UST = [-1, 0, 1, 2, 3, 4, 3, 6, 7, 8, 3, 10, 11, 12, 0, 14, 15, 16, 0, 18, 19, 20]
sm = lambda t: (lambda u: u * u * (3 - 2 * u))(min(1., max(0., t)))
def sagla(R):   # ölçekten arındırılmış dönüş
    u, _, v = np.linalg.svd(R); return u @ v
def uzuv(S, u, d, h, w, pole, H=None):
    """İki kemikli uzuv: u ve d döner, ucu w'ye gider, eklem pole yönüne bakar. H: ucun kendi dönüşü."""
    p = S[UST[u]]; A = ap(p, REST[u]); l1 = np.linalg.norm(REST[d] - REST[u]); l2 = np.linalg.norm(REST[h] - REST[d]); V = w - A; n = min(max(np.linalg.norm(V), abs(l1 - l2) + .02), (l1 + l2) * .998); t = nrm(V); w = A + t * n
    pole = np.asarray(pole, float); pole = nrm(pole - t * (pole @ t)); ca = max(-1, min(1, (l1 * l1 + n * n - l2 * l2) / (2 * l1 * n))); E = A + t * l1 * ca + pole * l1 * math.sqrt(1 - ca * ca)
    Rp = p[:3, :3]; Ru = swing(Rp @ (REST[d] - REST[u]), E - A) @ Rp; Rd = swing(Ru @ (REST[h] - REST[d]), w - E) @ Ru
    if H is not None: Rh = swing(H @ (REST[h] - REST[d]), w - E) @ H; Rd = mix(Rd, Rh, .5); Rd = swing(Rd @ (REST[h] - REST[d]), w - E) @ Rd
    S[u] = yer(Ru, u, A); S[d] = yer(Rd, d, E); S[h] = yer(Rd if H is None else H, h, w); return E
def diz_yonu(S, k, w, sg, yer_y=.085):
    """Dizin yere değdiği (yer_y) ve dışa baktığı yön: bacak yana en az açılır, diz havada kalmaz, yere de gömülmez."""
    A = ap(S[UST[k]], REST[k]); l1 = np.linalg.norm(REST[k + 1] - REST[k]); l2 = np.linalg.norm(REST[k + 2] - REST[k + 1]); V = w - A; n = min(np.linalg.norm(V), (l1 + l2) * .998); t = nrm(V); ca = max(-1, min(1, (l1 * l1 + n * n - l2 * l2) / (2 * l1 * n)))
    u = nrm(np.array([sg, 0, 0.]) - t * (t[0] * sg)); v = np.cross(t, u); v = v if v[1] < 0 else -v; h = l1 * math.sqrt(1 - ca * ca); y0 = (A + t * l1 * ca)[1]
    return min((u * math.cos(a) + v * math.sin(a) for a in np.linspace(0, 1.45, 60)), key=lambda q: abs(y0 + h * q[1] - yer_y))
def yatis(f0, faz=None, nefes=0.):
    """Yüzükoyun duruş. f0: tutuşun ayakta durduğu kare (eller silahta). faz: sürünme döngüsü (0..1), None ise nişan duruşu."""
    M, G = f0; S = [None] * 22; sur = faz is not None; a = 2 * math.pi * (faz or 0.); s = math.sin(a) if sur else 0.; c = math.cos(a) if sur else 0.
    # Gövde: kalça yerde, göğüs dirseklerin üstünde kalkık
    kal = rot(Y, 5 * s) @ rot(Z, 6 * s) @ rot(X, -86 if sur else -87); S[0] = yer(kal, 0, np.array([.018 * s if sur else -.08, (.135 if sur else .125) + .008 * abs(c), .50]))
    bel = rot(Y, 1 * s if sur else -5) @ rot(X, -83 if sur else -76); S[1] = yer(bel, 1, ap(S[0], REST[1]))
    ort = rot(Y, -4 * s if sur else -12) @ rot(X, -78 if sur else -70 - nefes); S[2] = yer(ort, 2, ap(S[1], REST[2]))
    gog = rot(Y, -11 * s if sur else -20) @ rot(Z, 7 * s) @ rot(X, -74 if sur else -64 - 1.4 * nefes); S[3] = yer(gog, 3, ap(S[2], REST[3]))
    bas = rot(Y, -3 * s) @ rot(X, 2 if sur else 4); S[4] = yer(mix(gog, bas, .55), 4, ap(S[3], REST[4])); S[5] = yer(bas, 5, ap(S[4], REST[5]))
    # Silah: ayaktaki göz-silah aralığı korunur (nişan); sürünürken iki elde, öne ve sola çapraz taşınır
    g0 = np.vstack([G, [0, 0, 0, 1]]).astype(float); goz = ap(M[5], REST[5]); ara = g0[:3, 3] - goz; g = np.eye(4); b = ap(S[5], REST[5])
    if sur: g[:3, :3] = rot(Y, 24 + 9 * s) @ rot(X, 3) @ rot(Z, -14); g[:3, 3] = b + np.array([.13 + .03 * s, -.245, -.17 - .055 * s])
    else: g[:3, 3] = b + ara + np.array([.01, -.03, .0])
    el = {j: np.linalg.inv(g0) @ np.vstack([M[j], [0, 0, 0, 1]]) for j in (9, 13)}
    # Yatarken sol el kundağın gerisinden tutar: dirsek yere iner
    if not sur and np.linalg.norm(ap(M[9], REST[9]) - g0[:3, 3]) > .15: el[9][2, 3] += .15
    for k, sg in ((6, -1), (10, 1)):
        ileri = sg * s if sur else 0.
        S[k] = yer(rot(Y, sg * 6) @ gog, k, ap(S[3], REST[k])); H = g @ el[k + 3]; w = ap(H, REST[k + 3])
        uzuv(S, k + 1, k + 2, k + 3, w, (sg * (.75 if sur else .30), -1., -.35 * ileri), H[:3, :3])
    # Bacaklar: bir ayak iterken öbür diz yandan öne çekilir
    for k, sg in ((14, -1), (18, 1)):
        q = ((faz or 0.) + (.5 if sg < 0 else 0.)) % 1.; kalca = ap(S[0], REST[k])
        if sur:
            # 0-.5 bacak düz, yerde sürüklenir; .5-.72 diz öne çekilir; .72-1 ayak yere basıp gövdeyi iter (öbür bacak o sırada düzdür)
            it = 0. if q < .5 else sm((q - .5) / .22) if q < .72 else 1 - sm((q - .72) / .28); uz = .885 - .21 * it; yan = .09 + .05 * it; yuk = .075 + .02 * it
        else: uz, yan, yuk = .815, .24, .075
        w = np.array([kalca[0] + sg * (yan - .02), yuk, kalca[2] + uz]); E = uzuv(S, k, k + 1, k + 2, w, diz_yonu(S, k, w, sg) if sur else (sg * 1., -.6, -.35))
        # Ayak: taban arkaya bakar, burun dışa düşer
        y = nrm(w - E); ayak = rot(Y, math.degrees(math.atan2(y[0], y[2]))) @ rot(Z, -sg * (38 if not sur else 24)) @ rot(X, -146); S[k + 2] = yer(ayak, k + 2, w); S[k + 3] = yer(ayak, k + 3, ap(S[k + 2], REST[k + 3]))
    return np.array(S), g
def gecis(A, B, u):
    """Çömelme (A) ile yatış (B) arası: dizler yere iner, gövde öne uzanır, ayaklar geriye kayar."""
    (Sa, ga), (Sb, gb) = A, B; k = lambda x0, x1: sm((u - x0) / (x1 - x0)); S = [None] * 22; Ra = [sagla(m[:3, :3]) for m in Sa]; Rb = [sagla(m[:3, :3]) for m in Sb]
    p = lambda j: (ap(Sa[j], REST[j]), ap(Sb[j], REST[j])); a, b = p(0); v = k(0, .85); kp = a + (b - a) * v; kp[1] = a[1] + (b[1] - a[1]) * k(.08, .92)
    S[0] = yer(mix(Ra[0], Rb[0], k(.0, .85)), 0, kp)
    for j, t0, t1 in ((1, 0, .88), (2, 0, .92), (3, 0, .95), (4, .05, 1), (5, .05, 1)): S[j] = yer(mix(Ra[j], Rb[j], k(t0, t1)), j, ap(S[UST[j]], REST[j]))
    bas = lambda S0, g0: g0[:3, 3] - ap(S0[5], REST[5]); w = k(.05, 1); g = np.eye(4); yay = math.sin(math.pi * k(.05, .95)); g[:3, :3] = rot(X, 14 * yay) @ rot(Y, 16 * yay) @ mix(ga[:3, :3], gb[:3, :3], w); g[:3, 3] = ap(S[5], REST[5]) + bas(Sa, ga) * (1 - w) + bas(Sb, gb) * w + np.array([.02, -.05, 0]) * yay
    for c, sg in ((6, -1), (10, 1)):
        S[c] = yer(mix(Ra[c], Rb[c], w), c, ap(S[3], REST[c])); e0 = np.linalg.inv(ga) @ Sa[c + 3]; e1 = np.linalg.inv(gb) @ Sb[c + 3]; q0, q1 = e0[:3, :3] @ REST[c + 3] + e0[:3, 3], e1[:3, :3] @ REST[c + 3] + e1[:3, 3]; e0 = yer(mix(sagla(e0[:3, :3]), sagla(e1[:3, :3]), w), c + 3, q0 + (q1 - q0) * w); H = g @ e0; uzuv(S, c + 1, c + 2, c + 3, ap(H, REST[c + 3]), (sg * .55, -1., 0), sagla(H[:3, :3]))
    for c, sg in ((14, -1), (18, 1)):
        a, b = p(c + 2); f = k(.12 if sg > 0 else .22, .88 if sg > 0 else 1.); w3 = a + (b - a) * f; w3[1] += .05 * math.sin(math.pi * f); (ka, kb), (ha, hb) = p(c + 1), p(c); pa = ka - (ha + a) / 2; pb = kb - (hb + b) / 2; pole = nrm(nrm(pa) * (1 - f) + nrm(pb + np.array([sg * .05, -.02, 0])) * f + 1e-6)
        uzuv(S, c, c + 1, c + 2, w3, pole); R = mix(Ra[c + 2], Rb[c + 2], f); S[c + 2] = yer(R, c + 2, ap(S[c + 1], REST[c + 2])); S[c + 3] = yer(mix(Ra[c + 3], Rb[c + 3], f), c + 3, ap(S[c + 2], REST[c + 3]))
    return np.array(S), g
if __name__ == '__main__':
    b = open(sys.argv[1], 'rb').read(); assert b[:4] == b'SKN3'; nv, nb, ni, nc = struct.unpack_from('<4i', b, 4); o = 176; V = np.frombuffer(b, '<f4', nv * 19, o).reshape(nv, 19).astype(float); o += nv * 76 + ni * 2; bas = b[:o]; K = []
    for _ in range(nc):
        L = struct.unpack_from('<i', b, o)[0]; n = b[o + 4:o + 4 + L].decode(); o += 4 + L; nf, fps = struct.unpack_from('<if', b, o); o += 8
        M = np.frombuffer(b, '<f4', nf * nb * 12, o).reshape(nf, nb, 3, 4); o += nf * nb * 48; G = np.frombuffer(b, '<f4', nf * 12, o).reshape(nf, 3, 4); o += nf * 48; K.append((n, M, G, fps))
    K = [k for k in K if k[0].split('_')[0] not in ('yat', 'prone', 'crawl')]; kl = {k[0]: k for k in K}
    J = V[:, 9:13].astype(int); W = V[:, 13:17]; PH = np.c_[V[:, :3], np.ones(nv)]; D4 = lambda M: np.array([np.vstack([m, [0, 0, 0, 1]]) for m in M]).astype(float)
    # Yalnız bedenin kendisi (köşe başına en ağır kemik) yere değer; en alçak nokta yerde
    def otur(F, gom=.012, en=None):
        S, g = F; y = sum(W[:, k] * np.einsum('nj,nj->n', S[J[:, k], 1], PH) for k in range(4)); a = np.sort(y)[40] + gom; a = a if en is None else a * en; S = S.copy(); g = g.copy(); S[:, 1, 3] -= a; g[1, 3] -= a; return S, g, a
    for ek in ('', '_m', '_r', '_g', '_s'):
        f0 = (kl['idle' + ek][1][0].astype(float), kl['idle' + ek][2][0]); c = kl['crouch' + ek]; A = (D4(c[1][0]), np.vstack([c[2][0], [0, 0, 0, 1]]).astype(float))
        def yaz(ad, F, fps): K.append((ad + ek, np.array([f[0][:, :3] for f in F]).astype('<f4'), np.array([f[1][:3] for f in F]).astype('<f4'), fps)); print(ad + ek, 'kayma', np.round([f[2] for f in F], 3).tolist() if ek == '_r' else '')
        yaz('prone', [otur(yatis(f0, None, math.sin(2 * math.pi * i / 16))) for i in range(16)], 16 / 3.4)
        yaz('crawl', [otur(yatis(f0, i / 24)) for i in range(24)], 24 / (STRIDE / HIZ))
        B = otur(yatis(f0)); yaz('yat', [otur(gecis(A, B[:2], i / 17), .012) for i in range(18)], 17.)
    with open(sys.argv[2], 'wb') as f:
        f.write(bas[:16] + struct.pack('<i', len(K)) + bas[20:])
        for n, M, G, fps in K: f.write(struct.pack('<i', len(n)) + n.encode() + struct.pack('<if', len(M), fps) + M.astype('<f4').tobytes() + G.astype('<f4').tobytes())
    print('klip', len(K))
