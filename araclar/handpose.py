# El duruşları: her silah için iki elin silaha göre yeri ve parmakların bükülmesi.
# Hepsi silah modelinin kendi uzayında (x sağ, y yukarı, -z namlu). export_arms.py ve export_soldier.py kullanır.
import numpy as np, math

FINGERS = ['index', 'middle', 'ring', 'pinky']
GRIP = {0: (-.01, .075), 1: (-.045, .055), 2: (-.02, .2), 3: (-.03, .195), 4: (0., .265), 5: (0., 0.),
        6: (.015, .100), 7: (.030, .015), 8: (-.010, .035), 9: (-.010, .305), 10: (0., 0.)}  # oyundaki gripY/gripZ ile aynı

def nrm(v): v = np.asarray(v, float); return v / np.linalg.norm(v)

def rot(axis, deg):
    a = nrm(axis); t = math.radians(deg); K = np.array([[0, -a[2], a[1]], [a[2], 0, -a[0]], [-a[1], a[0], 0]])
    return np.eye(3) + math.sin(t) * K + (1 - math.cos(t)) * K @ K

def about(p, R):
    m = np.eye(4); m[:3, :3] = R; m[:3, 3] = np.asarray(p) - R @ np.asarray(p); return m

def swing(a, b):
    a, b = nrm(a), nrm(b); c = np.cross(a, b); s = np.linalg.norm(c)
    return np.eye(3) if s < 1e-7 else rot(c, math.degrees(math.atan2(s, a @ b)))

def P(at, n, f, curl, thumb, elbow, index=None, spread=0):
    return dict(at=at, n=n, f=f, curl=curl, thumb=thumb, elbow=elbow, index=index or curl, spread=spread)

SL = (-.4, -.30, -.85)   # kabza eğimine dik parmak yönü
def right(at, f=SL, elbow=(.10, -.11, .30)):
    return P(at, (-.87, .02, -.5), f, (55, 80, 45), (35, 30, 25), elbow, index=(22, 45, 20))
def under(at, elbow, f=(.72, .05, -.62)):
    return P(at, (-.1, 1, .05), f, (48, 58, 35), (20, 10, 10), elbow)

POSES = {
    0: dict(r=right((.013, -.019, .095), elbow=(.13, -.27, .30)),
            l=P((-.036, -.033, .055), (1, .05, .12), (.12, -.36, -.9), (50, 72, 40), (20, 10, 10), (-.22, -.28, .27))),
    1: dict(r=right((.014, -.030, .074)), l=under((-.004, .043, -.20), (-.17, -.14, .02))),
    2: dict(r=right((.004, -.006, .216)), l=under((-.014, .055, -.12), (-.18, -.13, .10))),
    3: dict(r=right((.014, -.024, .212)), l=under((-.002, -.010, -.215), (-.18, -.19, .02))),
    4: dict(r=right((.006, .008, .285), (-.35, -.55, -.75)), l=under((-.012, .034, -.09), (-.18, -.15, .13))),
    # el bombası: sağ avuç gövdeyi arkadan sarar; sol el aşağıda, ekran dışında
    5: dict(r=P((.031, -.004, .017), (-.86, .02, -.5), (-.32, .62, -.72), (42, 58, 38), (30, 25, 20), (.10, -.28, .20)),
            l=P((-.26, -.36, .06), (.9, .2, .1), (.1, -.2, -.95), (40, 55, 30), (20, 10, 10), (-.10, -.25, .25))),
    # TK-9 ve MK-10: iki elle tabanca gibi; KT-21 ve MD-14: sol el kundağın altında
    6: dict(r=right((.014, .008, .118), elbow=(.13, -.27, .30)),
            l=P((-.034, -.008, .078), (1, .05, .12), (.12, -.36, -.9), (50, 72, 40), (20, 10, 10), (-.22, -.28, .27))),
    7: dict(r=right((.014, .026, .036), elbow=(.13, -.27, .30)),
            l=P((-.034, .010, -.004), (1, .05, .12), (.12, -.36, -.9), (50, 72, 40), (20, 10, 10), (-.22, -.28, .27))),
    8: dict(r=right((.013, -.002, .052)), l=under((-.004, .024, -.165), (-.17, -.14, .02))),
    9: dict(r=right((.006, -.020, .322), (-.35, -.50, -.80), elbow=(.12, -.16, .30)), l=under((-.006, .022, -.105), (-.18, -.15, .13))),
    # bıçak: kabza yumrukta, namlu başparmak tarafından çıkar; sol el ekran dışında
    10: dict(r=P((.013, -.004, .014), (-.866, .0, .50), (-.50, -.05, -.866), (62, 84, 48), (38, 40, 30), (0.222, -0.896, 0.384)),
             l=P((-.26, -.36, .06), (.9, .2, .1), (.1, -.2, -.95), (40, 55, 30), (20, 10, 10), (-.10, -.25, .25))),
}

class Hands:
    """rest: kemik adı -> dinlenme konumu (oyun ekseninde, T duruşu, avuç aşağı)."""
    def __init__(self, rest): self.rest = {k: np.asarray(v, float) for k, v in rest.items()}

    def basis(self, s):
        f = np.array([1., 0, 0]) if s == 'r' else np.array([-1., 0, 0])
        return f, np.array([0, -1., 0]), np.array([0, 0, -1.])

    def hand(self, s, p):
        """Elin deri matrisi (4x4)."""
        f, n, l = self.basis(s)
        nn = nrm(p['n']); ff = np.asarray(p['f'], float); ff = nrm(ff - nn * (ff @ nn))
        ll = np.cross(ff, nn) * (1 if s == 'r' else -1)
        R = np.stack([ff, nn, ll], 1) @ np.stack([f, n, l], 1).T
        c = self.rest['hand_' + s] + f * .088 + n * .020 + l * 0.0
        c[2] = self.rest['middle_01_' + s][2] + .005
        m = np.eye(4); m[:3, :3] = R; m[:3, 3] = np.asarray(p['at']) - R @ c
        return m

    def fingers(self, s, p, H):
        """Parmak kemiklerinin deri matrisleri."""
        f, n, l = self.basis(s); out = {}
        ax = np.cross(f, n)
        for fi in FINGERS:
            m = H
            for k, a in enumerate(p['index'] if fi == 'index' else p['curl'], 1):
                b = f'{fi}_0{k}_{s}'; m = m @ about(self.rest[b], rot(ax, a)); out[b] = m
        # Başparmak: tabanı avuca doğru döner, sonra bükülür
        a1, a2, a3 = p['thumb']; m = H
        b = f'thumb_01_{s}'; m = m @ about(self.rest[b], rot(np.cross(l, n), a1)); out[b] = m
        d = nrm(self.rest[f'thumb_03_{s}'] - self.rest[b]); tax = np.cross(d, f)
        for k, a in ((2, a2), (3, a3)):
            b = f'thumb_0{k}_{s}'; m = m @ about(self.rest[b], rot(tax, a)); out[b] = m
        return out

    def forearm(self, s, H, elbow, twist=1.0):
        w = self.rest['hand_' + s]; e = self.rest['lowerarm_' + s]
        W = H[:3, :3] @ w + H[:3, 3]
        d0 = H[:3, :3] @ (w - e); R = swing(d0, W - np.asarray(elbow)) @ H[:3, :3]
        m = np.eye(4); m[:3, :3] = R; m[:3, 3] = W - R @ w
        return m

# ---------------- Bomba kurma ve imha ----------------
# Bombanın kendi uzayı (build_bomb.py): kumanda kutusunun ortası x, z ve üst yüzü; tuşlar, kablolar.
# Süreler Game.kt'deki PLANT_TIME / DEFUSE_TIME ve PLANT_KEYS / DEFUSE_KEYS / WIRE_CUTS ile aynı olmalı.
BOX = (-.032, .004, .064)
WIRE_Z = [-.046, -.016, .016, .046]; WIRE_END = [(.112, .055, -.046), (.104, .055, -.016), (.112, .055, .016), (.104, .055, .046)]
def key(k):
    i = '123456789*0#'.index(k); return np.array([BOX[0] - .026 + i % 3 * .026, BOX[2] + .0035, BOX[1] - .010 + i // 3 * .0165])
def wire(k):
    """Kablonun tepe noktası."""
    return np.array([(BOX[0] + .064 + WIRE_END[k][0]) / 2, .086, (WIRE_Z[k] + WIRE_END[k][2]) / 2])
PLANT = dict(T=3.5, keys=[(.70, '7'), (1.05, '3'), (1.40, '5'), (1.75, '1'), (2.10, '9'), (2.45, '0'), (2.85, '#')], cuts=[], up=.40, down=.45)
DEFUSE = dict(T=6.0, keys=[(.80, '0'), (1.15, '9'), (1.50, '1'), (1.85, '5'), (2.20, '3'), (2.55, '7')], cuts=[3.30, 4.00, 4.70, 5.40], up=.45, down=.30)
sm = lambda t: (lambda u: u * u * (3 - 2 * u))(min(1., max(0., t)))
POINT = dict(n=(-.62, -.72, .10), f=(-.52, -.40, -.76), curl=(70, 88, 55), index=(6, 14, 8), thumb=(38, 40, 30), elbow=(.66, .20, .72))
PINCH = dict(n=(-.66, -.68, .10), f=(-.50, -.48, -.66), curl=(60, 74, 45), index=(34, 44, 22), thumb=(46, 22, 14), elbow=(.68, .20, .70))
LEFT = P((-.118, -.003, .020), (.25, .96, .05), (.86, -.18, -.48), (8, 14, 10), (30, 34, 24), (-.62, -.30, .72), index=(6, 12, 8))

def right_track(seq):
    """Sağ parmak ucunun yolu: [(zaman, konum, kıstırma 0..1)]."""
    rest_ = np.array([.105, .135, .115]); K = [(0, rest_, 0.)]
    for t, k in seq['keys']:
        p = key(k); up = p + (0, .024, .004); K += [(t - .13, up, 0.), (t - .02, p + (0, .001, 0), 0.), (t + .05, p + (0, .001, 0), 0.), (t + .15, up, 0.)]
    for i, t in enumerate(seq['cuts']):
        w = wire(i); K += [(t - .34, w + (.012, .030, .012), .1), (t - .20, w, 1.), (t - .05, w + (.003, .008, .004), 1.), (t + .10, w + (.045, .070, .040), 1.), (t + .22, w + (.055, .060, .050), .2)]
    K.append((seq['T'] - .1, rest_, 0.)); return K

def lift(seq, t):
    """Bombanın yerden ele kalkması: 1 yerde/aşağıda, 0 elde."""
    return max(1 - sm(t / seq['up']), sm((t - seq['T'] + seq['down']) / seq['down']))

def bomb_hands(H, seq, t):
    """t anında iki elin duruşu (bomba uzayında): {'l': pose, 'r': pose}."""
    K = right_track(seq); i = max(j for j in range(len(K)) if K[j][0] <= t or j == 0); a = K[i]; b = K[min(i + 1, len(K) - 1)]
    u = sm((t - a[0]) / (b[0] - a[0])) if b[0] > a[0] else 0.; tip = a[1] + (b[1] - a[1]) * u; k = a[2] + (b[2] - a[2]) * u
    r = {q: tuple(np.asarray(POINT[q], float) * (1 - k) + np.asarray(PINCH[q], float) * k) for q in POINT}
    r['at'] = np.zeros(3); h = H.hand('r', r); M = H.fingers('r', r, h); e = M['index_03_r']; q = H.rest['index_04_leaf_r']
    r['at'] = tip - (e[:3, :3] @ q + e[:3, 3]) + np.array([0, .006, 0.]); l = dict(LEFT)
    return dict(l=l, r=r)

# ---------------- Kartal: her atıştan sonra kurma kolu ----------------
# Süreler atıştan itibaren (sn); Renderer.kt boltTurn/boltBack ve Game.kt sesleri ile aynı olmalı.
BOLT_T = 1.36; BOLT_AXIS = np.array([-.009, .075, 0.]); BOLT_KNOB = np.array([.031, .036, .162])
def ramp(t, a, b): return sm((t - a) / (b - a))
def bolt_turn(t): return 68. * (ramp(t, .42, .53) - ramp(t, .95, 1.05))
def bolt_back(t): return .088 * (ramp(t, .55, .70) - ramp(t, .79, .92))
def mixp(a, b, k):
    f = lambda q: np.asarray(a[q], float) * (1 - k) + np.asarray(b[q], float) * k
    r = {q: f(q) for q in ('at', 'n', 'f', 'elbow', 'curl', 'thumb', 'index')}; r['spread'] = 0; return r
def bolt_hands(H, t):
    """Sağ el kabzadan kola gider, kaldırır, çeker, iter, indirir ve döner (silah uzayında)."""
    a = bolt_turn(t); R = rot((0, 0, 1), a); knob = BOLT_AXIS + R @ (BOLT_KNOB - BOLT_AXIS) + (0, 0, bolt_back(t)); R2 = rot((0, 0, 1), a * .55)
    n = R2 @ nrm((-.72, .30, -.62)); f = R2 @ nrm((-.38, .52, -.76)); 
    B = dict(at=np.zeros(3), n=n, f=f, curl=(62, 78, 45), index=(48, 62, 34), thumb=(40, 26, 16), elbow=np.array((.30, -.62, .62)), spread=0)
    h = H.hand('r', B); M = H.fingers('r', B, h); u = [M[b + '_03_r'] @ np.append(H.rest[b + '_04_leaf_r'], 1) for b in ('thumb', 'index', 'middle')]; B['at'] = knob - (.45 * u[0] + .35 * u[1] + .20 * u[2])[:3]   # topuz başparmakla işaret parmağının arasında
    k = ramp(t, .20, .40) - ramp(t, 1.08, 1.32); r = mixp(POSES[4]['r'], B, k); w = math.sin(math.pi * k) if 0 < k < 1 else 0.; r['at'] = r['at'] + np.array([.035, .012, .02]) * w
    return dict(l=POSES[4]['l'], r=r)

# ---------------- El bombası fırlatma: kol kulağın yanından kavis çizip öne savrulur ----------------
# Kamera uzayında (x sağ, y yukarı, -z ileri). İlk kare, Renderer.drawNadeView'deki pim çekilmiş duruşla aynıdır.
THROW_T = .72; THROW_OUT = .20   # bomba bu anda elden çıkar (Game.kt THROW_OUT)
THROW = [  # zaman, avucun yeri, öne eğim, içe dönüş, yana yatış
    (.00, (.175, -.080, -.340), 28., 14., 0.), (.09, (.255, .035, -.235), 62., 10., -14.), (.15, (.220, .100, -.320), 34., 12., -10.), (.20, (.140, .100, -.420), -8., 16., 4.),
    (.27, (.050, .010, -.450), -48., 22., 18.), (.36, (-.030, -.130, -.410), -78., 28., 30.), (.48, (-.080, -.290, -.360), -98., 32., 38.), (.72, (-.130, -.620, -.300), -118., 34., 46.)]
def hermite(K, t):
    T = [k[0] for k in K]; V = np.array([[*k[1], *k[2:]] for k in K], float); i = min(max(0, sum(x <= t for x in T) - 1), len(T) - 2); h = T[i + 1] - T[i]; u = min(1., (t - T[i]) / h)
    m = lambda j: np.zeros(6) if j in (0, len(T) - 1) else (V[j + 1] - V[j - 1]) / (T[j + 1] - T[j - 1])
    return (2*u**3 - 3*u**2 + 1) * V[i] + (u**3 - 2*u**2 + u) * h * m(i) + (-2*u**3 + 3*u**2) * V[i + 1] + (u**3 - u**2) * h * m(i + 1)
def throw_frame(t):
    """(bombanın kamera uzayındaki matrisi, iki elin duruşu)"""
    v = hermite(THROW, t); M = np.eye(4); M[:3, :3] = rot((0, 0, 1), v[5]) @ rot((1, 0, 0), v[3]) @ rot((0, 1, 0), v[4]); M[:3, 3] = v[:3]; p = POSES[5]['r']; o = ramp(t, .185, .25) - .55 * ramp(t, .36, .6); r = {q: M[:3, :3] @ np.asarray(p[q], float) for q in ('n', 'f', 'elbow')}
    r['at'] = M[:3, :3] @ np.asarray(p['at']) + M[:3, 3]; r['spread'] = 0
    for q, a in (('curl', (12, 16, 10)), ('index', (6, 10, 6)), ('thumb', (6, 8, 6))): r[q] = np.asarray(p[q], float) * (1 - o) + np.asarray(a, float) * o
    # Önkol omuza doğru: el yükselince dirsek öne, savrulunca kol uzar
    S = np.array([.30, -.46, .14]); d = S - r['at'] + np.array([.10, -.10, 0]) * (1 - ramp(t, .10, .24)); r['elbow'] = nrm(nrm(r['elbow']) * (1 - ramp(t, 0, .08)) + nrm(d) * ramp(t, 0, .08))
    l = dict(POSES[5]['l']); l['at'] = (-.30, -.95, .06); return M, dict(l=l, r=r)
