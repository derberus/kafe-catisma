# Modellerin uzaktan çizilen hafif hâllerini üretir (kenar çökertme; köşe eklemez, var olanların alt kümesini kullanır).
# Kullanım: python -P hafiflet.py <kaynak .mdl klasörü (MDL1)> <assets/models> ad:orta:uzak ...
# MDL2: parça başına malzeme, köşe sayısı, 3 indeks sayısı, köşeler (8 float), indeksler (yakın, orta, uzak; u16).
# Uzak hâlin köşeleri en başta durur: kimi ekran kartı 0..en büyük indeks arasındaki bütün köşeleri işler.
import struct, sys, heapq
import numpy as np

def sirala(T, n, cache=16):
    """Üçgen sırası: aynı köşeler art arda gelsin (köşe önbelleği)."""
    T = np.asarray(T); adj = [[] for _ in range(n)]
    for i, t in enumerate(T):
        for v in t: adj[v].append(i)
    live = [len(a) for a in adj]; done = bytearray(len(T)); st = [-10**9] * n; clk = 0; out = []; dead = []; cur = 0; f = int(T[0][0]) if len(T) else -1
    while f >= 0:
        cand = []
        for i in adj[f]:
            if done[i]: continue
            done[i] = 1; out.append(i)
            for v in T[i]:
                v = int(v); cand.append(v); dead.append(v); live[v] -= 1
                if clk - st[v] > cache: st[v] = clk; clk += 1
        best = -1; f = -1
        for v in cand:
            if live[v] > 0:
                p = clk - st[v]; p = p if p + 2 * live[v] <= cache else 0
                if p > best: best = p; f = v
        while f < 0 and dead:
            v = dead.pop()
            if live[v] > 0: f = v
        while f < 0 and cur < n:
            if live[cur] > 0: f = cur
            cur += 1
    return T[out]

def sade(P, N, UV, T, hedef, agirlik=None, sinir=None):
    """T: üçgenler; hedef: azalan üçgen sayıları. sinir: her hedefte izin verilen en büyük biçim hatası (m). Döner: her hedef için üçgen listesi."""
    P = np.asarray(P, float); N = np.asarray(N, float); UV = np.asarray(UV, float); olc = np.ptp(P, 0).max(); _, pid = np.unique(np.round(P / olc * 20000).astype(int), axis=0, return_inverse=True); pid = pid.ravel(); m = pid.max() + 1
    X = np.zeros((m, 3)); X[pid] = P / olc; W = None
    if agirlik is not None: W = np.zeros((m, agirlik.shape[1])); W[pid] = agirlik
    T = [tuple(map(int, t)) for t in np.asarray(T).reshape(-1, 3)]; T = [t for t in T if len({pid[t[0]], pid[t[1]], pid[t[2]]}) == 3]; sag = [True] * len(T); say = len(T)
    Q = np.zeros((m, 4, 4)); AL = np.zeros(m); komsu = [set() for _ in range(m)]; kenar = {}
    for i, t in enumerate(T):
        a, b, c = (int(pid[v]) for v in t); n = np.cross(X[b] - X[a], X[c] - X[a]); A = np.linalg.norm(n)
        if A > 0: n /= A; q = np.append(n, -n @ X[a]); q = np.outer(q, q) * (A + 1e-6); Q[a] += q; Q[b] += q; Q[c] += q; AL[a] += A; AL[b] += A; AL[c] += A
        for u, v in ((a, b), (b, c), (c, a)): kenar.setdefault((min(u, v), max(u, v)), []).append(n)
        for v in (a, b, c): komsu[v].add(i)
    for (u, v), L in kenar.items():
        if len(L) == 1:
            e = X[v] - X[u]; n = np.cross(e, L[0]); l = np.linalg.norm(n)
            if l > 0: n /= l; q = np.append(n, -n @ X[u]); q = np.outer(q, q) * (e @ e) * 3; Q[u] += q; Q[v] += q
    AL = np.maximum(AL, 1e-9); bekle = []
    ver = [0] * m; H = []
    def bedel(a, b):
        x = np.append(X[b], 1.); d = X[a] - X[b]; c = float(x @ (Q[a] + Q[b]) @ x) + 1e-7 * float(d @ d)
        if W is not None: c += .02 * float(np.abs(W[a] - W[b]).sum()) * float(d @ d) ** 1.5
        return c
    def ekle(u, v): heapq.heappush(H, (bedel(u, v), u, v, ver[u], ver[v])); heapq.heappush(H, (bedel(v, u), v, u, ver[v], ver[u]))
    for u, v in kenar: ekle(u, v)
    son = []
    for hi, h in enumerate(hedef):
        for q in bekle: heapq.heappush(H, q)
        bekle = []; es = (sinir[hi] / olc) ** 2 if sinir else 1e9
        while say > h and H:
            c_, a, b, va, vb = heapq.heappop(H)
            if ver[a] != va or ver[b] != vb: continue
            if c_ > es * (AL[a] + AL[b]): bekle.append((c_, a, b, va, vb)); continue
            ta = [i for i in komsu[a] if sag[i]]; ort = [i for i in ta if b in (pid[T[i][0]], pid[T[i][1]], pid[T[i][2]])]
            if not ort: continue
            esle = {}
            for i in ort:
                w = {int(pid[v]): v for v in T[i]}; esle[w[a]] = w[b]
            tut = True; kalan = [i for i in ta if i not in ort]; bw = {v for i in komsu[b] if sag[i] for v in T[i] if pid[v] == b}
            for i in kalan:
                wa = next(v for v in T[i] if pid[v] == a)
                if wa not in esle:
                    k = min(bw, key=lambda v: 1 - N[v] @ N[wa] + 6 * np.abs(UV[v] - UV[wa]).sum())
                    if np.abs(UV[k] - UV[wa]).sum() > .07 or N[k] @ N[wa] < .2: tut = False; break
                    esle[wa] = k
                p = [X[pid[v]] for v in T[i]]; q = [X[b] if pid[v] == a else X[pid[v]] for v in T[i]]; n0 = np.cross(p[1] - p[0], p[2] - p[0]); n1 = np.cross(q[1] - q[0], q[2] - q[0])
                if n0 @ n1 < .25 * np.linalg.norm(n0) * np.linalg.norm(n1): tut = False; break
            if not tut: continue
            for i in ort: sag[i] = False; say -= 1
            for i in kalan: T[i] = tuple(esle[v] if pid[v] == a else v for v in T[i]); komsu[b].add(i)
            Q[b] += Q[a]; AL[b] += AL[a]; ver[a] += 1; ver[b] += 1; komsu[a] = set(); komsu[b] = {i for i in komsu[b] if sag[i]}
            for u in {int(pid[v]) for i in komsu[b] for v in T[i]} - {b}: ekle(u, b)
        son.append(np.array([t for t, s in zip(T, sag) if s]).reshape(-1, 3))
    return son

def duzenle(L, n):
    """L: yakından uzağa üçgen listeleri. Köşeleri uzak hâl önce gelecek biçimde sıralar: (eski köşe numaraları, yeni listeler)."""
    yeni = -np.ones(n, int); eski = []
    for T in reversed(L):
        for v in sirala(T, n).ravel():
            if yeni[v] < 0: yeni[v] = len(eski); eski.append(int(v))
    return np.array(eski), [sirala(yeni[T], len(eski)) for T in L]

if __name__ == '__main__':
    KA, HE = sys.argv[1:3]
    for a in sys.argv[3:]:
        ad, orta, uzak = a.split(':'); b = open(f'{KA}/{ad}.mdl', 'rb').read(); assert b[:4] == b'MDL1', ad; n, = struct.unpack_from('<i', b, 4); o = 8; R = []; top = 0
        for _ in range(n): mat, c = struct.unpack_from('<2i', b, o); o += 8; V = np.frombuffer(b, '<f4', c * 8, o).reshape(-1, 8); o += c * 32; R.append((mat, V)); top += c // 3
        out = [b'MDL2', struct.pack('<i', n)]; yaz = []
        for mat, V in R:
            _, i, inv = np.unique(np.round(V, 5), axis=0, return_index=True, return_inverse=True); U = V[i]; T = inv.ravel().reshape(-1, 3); T = T[(T[:, 0] != T[:, 1]) & (T[:, 1] != T[:, 2]) & (T[:, 0] != T[:, 2])]; k = len(T) / top
            L = [T] + sade(U[:, :3], U[:, 3:6], U[:, 6:8], T, [int(int(orta) * k), int(int(uzak) * k)], sinir=(.018, .045) if ad.startswith('car') else (.005, .016)); e, L = duzenle(L, len(U)); U = U[e]; assert len(U) < 65535
            out.append(struct.pack('<5i', mat, len(U), *(l.size for l in L)) + U.astype('<f4').tobytes() + b''.join(l.astype('<u2').tobytes() for l in L)); yaz.append((len(V), len(U), [len(l) for l in L], [int(l.max()) + 1 for l in L]))
        open(f'{HE}/{ad}.mdl', 'wb').write(b''.join(out)); print(ad, yaz, flush=True)
