# Gerçek insandan kaydedilmiş adımları askere uydurur: yürüme, koşu ve çömelerek yürüme kliplerini değiştirir, geri ve yan adımları ekler.
# Kaynaklar: "The 100STYLE Dataset - Ian Mason" (CC BY 4.0), CMU Graphics Lab Motion Capture Database (mocap.cs.cmu.edu; serbest).
# Kullanım: python -P hareket_uydur.py <soldier.skn> <hareket_100style> <hareket_cmu> <çıktı.skn>     Tekrar çalıştırılabilir.
import os, sys, struct, math, csv, numpy as np
D = os.path.dirname(os.path.abspath(__file__))
sat = [l for l in open(os.path.join(D, 'olum_klipleri.py'), encoding='utf8') if l.startswith('REST = ')]; exec(sat[0])
sys.path.append(D); from comelme import nrm, rot, swing, mix, ap, yer
SKN, D100, DCMU, OUT = sys.argv[1:5]; N = 24
# ---- kayıt okuma ----
def eksen(a, k):
    a = np.radians(a); c, s = np.cos(a), np.sin(a); o = np.zeros(a.shape + (3, 3)); i, j = [(1, 2), (2, 0), (0, 1)]['XYZ'.index(k)]
    o[..., 'XYZ'.index(k), 'XYZ'.index(k)] = 1; o[..., i, i] = c; o[..., j, j] = c; o[..., i, j] = -s; o[..., j, i] = s; return o
def oku(p):
    h, m = open(p).read().split('MOTION'); ad, ust, of, sira, st, cur = [], [], [], [], [], 0
    for l in h.split('\n'):
        w = l.split()
        if not w: continue
        if w[0] in ('ROOT', 'JOINT'): ad.append(w[1]); ust.append(st[-1] if st else -1); of.append([0, 0, 0]); cur = len(ad) - 1
        elif w[0] == 'End': cur = -2
        elif w[0] == '{': st.append(cur)
        elif w[0] == '}': st.pop()
        elif w[0] == 'OFFSET' and st[-1] >= 0: of[st[-1]] = [float(x) for x in w[1:]]
        elif w[0] == 'CHANNELS': sira = [x[0] for x in w[2:] if x.endswith('rotation')]
    l = m.strip().split('\n'); fps = 1 / float(l[1].split()[-1]); M = np.array([x.split() for x in l[2:]], float); n = len(ad)
    A = M[:, 3:].reshape(len(M), n, 3); R = eksen(A[..., 0], sira[0]) @ eksen(A[..., 1], sira[1]) @ eksen(A[..., 2], sira[2]); W, P = [], []
    for j in range(n):
        if ust[j] < 0: W.append(R[:, j]); P.append(M[:, :3])
        else: W.append(W[ust[j]] @ R[:, j]); P.append(P[ust[j]] + W[ust[j]] @ np.array(of[j], float))
    return {a: P[j] * [-1, 1, -1] for j, a in enumerate(ad)}, fps      # oyun ekseni: x sağ, y yukarı, -z ön
AD1 = dict(hl='LeftHip', kl='LeftKnee', al='LeftAnkle', tl='LeftToe', hr='RightHip', kr='RightKnee', ar='RightAnkle', tr='RightToe', sl='LeftShoulder', sr='RightShoulder', gb='Chest4')
AD2 = dict(hl='LeftUpLeg', kl='LeftLeg', al='LeftFoot', tl='LeftToeBase', hr='RightUpLeg', kr='RightLeg', ar='RightFoot', tr='RightToeBase', sl='LeftArm', sr='RightArm', gb='Neck')
BACAK = np.linalg.norm(REST[15] - REST[14]) + np.linalg.norm(REST[16] - REST[15])
def al(ad):
    if ad[0].isdigit(): P, fps = oku(f'{DCMU}/{ad}.bvh'); m = AD2; a, b = 2, 10 ** 9
    else:
        P, fps = oku(f'{D100}/{ad}.bvh'); m = AD1; s, t = ad.split('_')
        r = [r for r in csv.DictReader(open(D100 + '/cuts.csv')) if r['STYLE_NAME'] == s][0]; a, b = int(r[t + '_START']), int(r[t + '_STOP'])
    Q = {k: P[v][a:b] for k, v in m.items()}
    b0 = np.mean([np.linalg.norm(Q['h' + s] - Q['k' + s], axis=1).mean() + np.linalg.norm(Q['k' + s] - Q['a' + s], axis=1).mean() for s in 'lr'])
    return {k: v * BACAK / b0 for k, v in Q.items()}, fps
def donder(v, a): c, s = math.cos(a), math.sin(a); return np.stack([c * v[..., 0] - s * v[..., 2], v[..., 1], s * v[..., 0] + c * v[..., 2]], -1)
def donguler(ad, yon, elle=None):
    """Kayıttaki düz ve tek hızlı adımlar; sağ ayağın yere değdiği andan yine ona. yon: gövdeye göre gidilen açı (0 ileri, 90 sağ)."""
    Q, fps = al(ad); kal = (Q['hl'] + Q['hr']) / 2; F = len(kal); out = []; w = int(fps * .5)
    k5 = np.ones(max(3, int(fps * .05)) | 1); sm = lambda x: np.convolve(np.pad(x, len(k5) // 2, 'edge'), k5 / len(k5), 'valid')
    bas = 0; ad_son = -1; pk = []
    vx = np.gradient(np.array([sm(kal[:, 0]), sm(kal[:, 2])]), axis=1); gen = np.ones(int(fps * .6) | 1); gen /= len(gen)
    vx = np.array([np.convolve(np.pad(x, len(gen) // 2, 'edge'), gen, 'valid') for x in vx]); u = vx / np.maximum(np.hypot(*vx), 1e-6)
    ile = sm((Q['ar'][:, 0] - kal[:, 0]) * u[0] + (Q['ar'][:, 2] - kal[:, 2]) * u[1]); g = int(fps * .22)
    pk = [i for i in range(g, F - g) if ile[i] == ile[i - g:i + g + 1].max() and ile[i] - ile[i - g:i + 2 * g].min() > .12]
    for a, b in ([elle] if elle else zip(pk, pk[1:])):
        T = (b - a) / fps
        if not .35 < T < 1.7: continue
        d = kal[b] - kal[a]; v = math.hypot(d[0], d[2]) / T; y = math.atan2(d[0], -d[2]); sg = Q['hr'][a:b] - Q['hl'][a:b]
        yuz = math.atan2(sg[:, 2].mean(), sg[:, 0].mean()); f = (math.degrees(y - yuz) - yon + 180) % 360 - 180
        if abs(f) > (55 if yon in (90, -90) else 32) or v < .4: continue
        t = a + np.arange(N) / N * (b - a); i = t.astype(int); q = (t - i)[:, None]; C = {}
        for k, V in Q.items():
            V = V - kal[a] * [1, 0, 1]; X = V[i] * (1 - q) + V[np.minimum(i + 1, F - 1)] * q; s = (np.arange(N) / N)[:, None]
            X = X - s * (V[b] - V[a]); X = donder(X, -y + math.radians(yon)); C[k] = X          # döngü kapanır, yerinde sayar
        ek = sum(np.linalg.norm((Q[k][b] - kal[b]) - (Q[k][a] - kal[a])) for k in ('kl', 'al', 'kr', 'ar', 'sl', 'sr'))
        yer_ = (Q['al'][a:b, 1].min() + Q['ar'][a:b, 1].min()) / 2
        for X in C.values(): X[:, 1] -= yer_
        o = sum(C[k].mean(0) for k in ('hl', 'hr')) / 2 * [1, 0, 1]
        out.append(dict(C={k: X - o for k, X in C.items()}, v=v, T=T, hata=ek + abs(f) * .012, f=f))
    return out
def sec(adlar, yon, hiz):
    H = [d for a in adlar for d in (donguler(a[0], yon, a[1:]) if isinstance(a, tuple) else donguler(a, yon))]; assert H, (adlar, yon)
    for d in H: d['puan'] = d['hata'] * 1.2 + abs(d['v'] - hiz) * .9
    H.sort(key=lambda d: d['puan']); H = H[:8]
    ort = {k: np.mean([d['C'][k] for d in H], 0) for k in H[0]['C']}
    return min(H, key=lambda d: sum(np.linalg.norm(d['C'][k] - ort[k], axis=1).mean() for k in ort) + d['puan'] * .3), len(H)
# ---- askere uydurma ----
def adim(d, yon, k, kal_y, ince=1., don=.6):
    """Belden aşağı deri matrisleri ve üst gövdenin salınımı (kare kare). k: adım boyu çarpanı, kal_y: kalça yüksekliği farkı."""
    C = d['C']; e = np.array([math.sin(math.radians(yon)), 0, -math.cos(math.radians(yon))]); out = []; hm = (C['hl'] + C['hr']) / 2; yan = (C['hr'] - C['hl'])
    def aci(v): return np.arctan2(v[:, 2], v[:, 0]), np.arcsin(np.clip(v[:, 1] / np.linalg.norm(v, axis=1), -1, 1))
    py, pr = aci(yan); oy, orr = aci(C['sr'] - C['sl']); ty = lambda x: x - x.mean()
    ayak0 = {s: math.atan2(*(REST[j + 1] - REST[j])[[0, 2]] * [1, -1]) for s, j in (('l', 16), ('r', 20))}
    for f in range(N):
        P = np.array([hm[f, 0] * .8, hm[f, 1] + kal_y, hm[f, 2] * .5]); M = [None] * 22
        Rp = rot((0, 1, 0), -math.degrees(ty(py)[f] + py.mean() * .5)) @ rot((0, 0, 1), math.degrees(ty(pr)[f]))
        orta = (REST[14] + REST[18]) / 2; hedef = P - Rp @ (orta - REST[0]) ; M[0] = yer(Rp, 0, hedef)
        for s, t in (('l', 14), ('r', 18)):
            A = ap(M[0], REST[t]); w = C['a' + s][f].copy(); g = w @ e; w += e * g * (k - 1)
            # Ayak bileğinin yerden yüksekliği askerin kendi botuna göre
            w[1] = REST[t + 2][1] + max(0., w[1]) ; w[0] += (0 if yon in (90, -90) else (REST[t + 2][0] * ince - C['a' + s][:, 0].mean()) * .7)
            l1, l2 = np.linalg.norm(REST[t + 1] - REST[t]), np.linalg.norm(REST[t + 2] - REST[t + 1]); V = w - A; n = np.linalg.norm(V)
            if n > (l1 + l2) * .992: w = A + V * (l1 + l2) * .992 / n; V = w - A; n = np.linalg.norm(V)
            u = V / n; c = C['k' + s][f] - (C['h' + s][f] + C['a' + s][f]) / 2; c = c + np.array([0, 0, -.10]); po = nrm(c - u * (c @ u))
            ca = max(-1, min(1, (l1 * l1 + n * n - l2 * l2) / (2 * l1 * n))); E = A + u * l1 * ca + po * l1 * math.sqrt(1 - ca * ca)
            M[t] = yer(swing(REST[t + 1] - REST[t], E - A), t, A); M[t + 1] = yer(swing(REST[t + 2] - REST[t + 1], w - E), t + 1, E)
            h = C['t' + s][f] - C['a' + s][f]; yv = math.atan2(h[0], -h[2]); eg = math.degrees(math.asin(np.clip(h[1] / np.linalg.norm(h), -1, 1)))
            out_eg = eg - d['duz'][s]; Rf = rot((0, 1, 0), -math.degrees(yv - ayak0[s]) * .8) @ rot((1, 0, 0), out_eg); M[t + 2] = yer(Rf, t + 2, w)
            # Topuk kalkınca parmaklar yerde kalır
            uc = ap(M[t + 2], REST[t + 3]); bk = -out_eg if out_eg < 0 and uc[1] < REST[t + 3][1] + .03 else 0.
            M[t + 3] = yer(Rf @ rot((1, 0, 0), bk * .9), t + 3, uc)
        ust = rot((0, 1, 0), -math.degrees(ty(oy)[f]) * don) @ rot((0, 0, 1), math.degrees(ty(orr)[f]) * don * .7)
        out.append((M, ust))
    # Taban yere otursun: en alçak ayak ucu ya da topuk karesi
    return out
def uydur(isim, adlar, yon, hiz, hedef_v, kal_y=0., ince=1., don=.6):
    d, n = sec(adlar, yon, hiz); d['duz'] = {}
    if yon in (0, 180):
        # Sol ve sağ adım eşitlenir (aynadaki yarım döngüyle ortalama): sürekli tekrar edince topallamaz
        E = d['C']; es = lambda k: k if k == 'gb' else k[0] + ('r' if k[1] == 'l' else 'l')
        fark = max(np.linalg.norm(E[k] - np.roll(E[es(k)] * [-1, 1, 1], N // 2, 0), axis=1).max() for k in ('al', 'ar'))
        d['C'] = {k: (E[k] + np.roll(E[es(k)] * [-1, 1, 1], N // 2, 0)) / 2 for k in E}; print(f'   sol-sag farki en cok {fark:.2f} m, esitlendi')
    for s in 'lr':
        h = d['C']['t' + s] - d['C']['a' + s]; e = np.degrees(np.arcsin(h[:, 1] / np.linalg.norm(h, axis=1))); al_ = np.argsort(d['C']['t' + s][:, 1] + d['C']['a' + s][:, 1])[:N // 4]; d['duz'][s] = float(np.median(e[al_]))
        d['C']['a' + s][:, 1] -= np.sort(d['C']['a' + s][:, 1])[:N // 5].mean()
    k = min(1.7, max(.85, hedef_v / d['v'])) if hedef_v else 1.; A = adim(d, yon, k, kal_y, ince, don)
    print(f"{isim:12s} {str(adlar):34s} kayit {d['v']:.2f} m/sn {d['T']:.2f} sn  aday {n} adim x{k:.2f} -> {d['v'] * k:.2f} m/sn  aci {d['f']:.0f}")
    return A, d['v'] * k, d['T']
# ---- klipler ----
b = open(SKN, 'rb').read(); nv, nb, ni, nc = struct.unpack_from('<4i', b, 4); o = (32 if b[3:4] == b'2' else 176) + nv * 76 + ni * 2; bas = b[:o]; K = {}
for _ in range(nc):
    L = struct.unpack_from('<i', b, o)[0]; n = b[o + 4:o + 4 + L].decode(); o += 4 + L; nf, fps = struct.unpack_from('<if', b, o); o += 8
    M = np.frombuffer(b, '<f4', nf * nb * 12, o).reshape(nf, nb, 3, 4).copy(); o += nf * nb * 48; G = np.frombuffer(b, '<f4', nf * 12, o).reshape(nf, 3, 4).copy(); o += nf * 48; K[n] = (M, G, fps)
SW = dict(yuru=['Swat_FW'], kos=['Swat_FR'], geri=['Swat_BW'], gerik=['Swat_BR'], yan=['Swat_SW'], yank=['Swat_SR'])
HAREKET = {
    'walk': (SW['yuru'], 0, 1.2, 1.5, .06), 'walkb': (SW['geri'], 180, .9, 1.15, .04), 'walkr': (SW['yan'], 90, .9, .88, .04), 'walkl': (SW['yan'], -90, .9, .88, .04),
    'jog': (['16_35', '16_36', '16_45', '35_17', '35_18', '35_22', '35_24', '09_01'], 0, 2.7, 2.9, .03), 'jogb': (SW['gerik'], 180, 1.4, 1.95, .04), 'jogr': (SW['yank'], 90, 1.4, 1.65, .04), 'jogl': (SW['yank'], -90, 1.4, 1.65, .04),
    # Kısa kayıt: döngünün kareleri elle verildi. sprint: aynı koşunun uzun adımlısı
    'run': ([('16_46', 11, 92)], 0, 4.4, None, .06, 1., 1.05), 'sprint': ([('16_46', 11, 92)], 0, 4.4, 5.6, .06, 1., 1.1),
    'crouchwalk': (SW['kos'], 0, 1.5, 1.8, -.24), 'crouchwalkb': (SW['gerik'], 180, 1.4, 1.6, -.25), 'crouchwalkr': (SW['yank'], 90, 1.4, 1.4, -.24), 'crouchwalkl': (SW['yank'], -90, 1.4, 1.4, -.24)}
hiz = {}
V = np.frombuffer(b, '<f4', nv * 19, 32 if b[3:4] == b'2' else 176).reshape(nv, 19).astype(float); J, W = V[:, 9:13].astype(int), V[:, 13:17]; PH = np.c_[V[:, :3], np.ones(nv)]
TA = np.isin(J[np.arange(nv), W.argmax(1)], (16, 17, 20, 21)); J, W, PH = J[TA], W[TA], PH[TA]
def taban(M): R = np.array([m[1] for m in M]); return sum(W[:, k] * np.einsum('nj,nj->n', R[J[:, k]], PH) for k in range(4)).min()
def oturt(A):
    """Bot yere girmesin: giren karelerde bütün gövde yumuşakça kalkar."""
    k = np.array([max(0., -taban(M[:14] and [m if m is not None else np.eye(4) for m in M])) for M, _ in A]); q = k.copy()
    for _ in range(3): q = np.maximum(k, (np.roll(q, 1) + 2 * q + np.roll(q, -1)) / 4)
    for (M, _), y in zip(A, q):
        for m in M:
            if m is not None: m[1, 3] += y
    return round(float(k.max()), 3)
for kind, a in HAREKET.items():
    A, v, T = uydur(kind, *a); hiz[kind] = round(v, 2); print('   yere giren en cok', oturt(A))
    for suf in ('', '_m', '_r', '_g', '_s'):
        cr = kind.startswith('crouch'); M0, G0, _ = K[('crouch' if cr else 'idle') + suf]; S0 = [np.vstack([m, [0, 0, 0, 1]]).astype(float) for m in M0[0]]; g0 = np.vstack([G0[0], [0, 0, 0, 1]]).astype(float)
        kal0 = ap(S0[0], REST[0]); p2 = ap(S0[2], REST[2]); FM, FG = [], []
        py = np.mean([ap(M[0], REST[0])[1] for M, _ in A])
        for M, ust in A:
            M = [None if m is None else m.copy() for m in M]; kay = np.array([kal0[0], 0, kal0[2]])
            for m in M:
                if m is not None: m[:3, 3] += kay
            # Bel iki dönüşü paylaşır, üst gövde silahı tuttuğu duruşuyla omuz salınımına uyar
            M[1] = yer(mix(M[0][:3, :3], ust @ S0[1][:3, :3], .5), 1, ap(M[0], REST[1])); piv = ap(M[1], REST[2])
            T_ = np.eye(4); T_[:3, :3] = ust; T_[:3, 3] = piv - ust @ p2
            for j in range(2, 14): M[j] = T_ @ S0[j]
            # Baş öne bakmayı sürdürür
            q = mix(M[5][:3, :3], S0[5][:3, :3], .7); M[5] = yer(q, 5, ap(M[4], REST[5])); FM.append(np.array(M)[:, :3]); FG.append((T_ @ g0)[:3])
        K[kind + suf] = (np.array(FM), np.array(FG), N / T)
with open(OUT, 'wb') as f:
    f.write(bas[:16] + struct.pack('<i', len(K)) + bas[20:])
    for n, (M, G, fps) in K.items(): f.write(struct.pack('<i', len(n)) + n.encode() + struct.pack('<if', len(M), fps) + np.asarray(M, '<f4').tobytes() + np.asarray(G, '<f4').tobytes())
print('GAIT_V', hiz); print('klip', len(K), 'boyut', os.path.getsize(OUT))
