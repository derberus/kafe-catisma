# MDL2 modelinde bir bölgedeki üçgenleri gövdeden ayırıp şarjör (10) ya da sürgü (20) parçasına alır.
# Kullanım: python -P parca_ayir.py <models klasörü>   (bir kez çalışır; ayrılmış modele dokunmaz)
import struct, sys, numpy as np
D = sys.argv[1]
KURAL = {'mac10': (20, lambda p: (p[:, 1] > .1105) & (abs(p[:, 2]) < .02) & (abs(p[:, 0]) < .0145), .116),   # üst topuz
         'm1911': (10, lambda p: p[:, 1] < -.0625, None)}                                                       # şarjör tabanı
for ad, (rol, sec, ust) in KURAL.items():
    b = open(f'{D}/{ad}.mdl', 'rb').read(); assert b[:4] == b'MDL2'; n = struct.unpack_from('<i', b, 4)[0]; o = 8; P = []
    for _ in range(n):
        m, c, *i = struct.unpack_from('<5i', b, o); o += 20; A = np.frombuffer(b, '<f4', c * 8, o).reshape(-1, 8); o += c * 32; L = []
        for k in i: L.append(np.frombuffer(b, '<u2', k, o).reshape(-1, 3)); o += 2 * k
        P.append((m, A, L))
    if len(P) > 1 and any(m == rol and len(A) == 0 for m, A, L in P): continue
    if any(m == rol for m, A, L in P) and ad == 'm1911': print(ad, 'zaten ayrik'); continue
    R = []
    for m, A, L in P:
        if m != 0: R.append((m, A, L)); continue
        g = sec(A[:, :3]); K = [t[g[t].all(1) & ((A[t, 1].max(1) > ust) if ust else True)] for t in L]; G = [t[~(g[t].all(1) & ((A[t, 1].max(1) > ust) if ust else True))] for t in L]
        print(ad, 'ayrilan', [len(k) for k in K], 'kalan', [len(k) for k in G]); R.append((0, A, G))
        s = {}; sira = [v for k in K[::-1] for v in k.ravel()]   # uzak hâlin köşeleri önde
        for v in sira: s.setdefault(int(v), len(s))
        if s: R.append((rol, A[list(s)], [np.array([[s[int(v)] for v in t] for t in k], '<u2').reshape(-1, 3) for k in K]))
    with open(f'{D}/{ad}.mdl', 'wb') as f:
        f.write(b'MDL2' + struct.pack('<i', len(R)))
        for m, A, L in R: f.write(struct.pack('<5i', m, len(A), *[t.size for t in L]) + A.astype('<f4').tobytes() + b''.join(t.astype('<u2').tobytes() for t in L))
