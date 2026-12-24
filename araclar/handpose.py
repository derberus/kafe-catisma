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

# ---------------- Doldurma ve kurma: her silah gerçekteki yöntemiyle ----------------
# Zaman, doldurma süresinin oranıdır (0..1). Şarjör ve sürgü yolu, iki elin duruşu ve silahın eldeki hareketi burada;
# export_arms.py hepsini "fp_r<silah>" kliplerine yazar, Renderer.kt yalnızca oynatır. Ses anları: Game.kt RELOAD_EV.
# Kavrama yerleri silah uzayında (parça sınırlarından ölçüldü).
def hermite1(K, t):
    """(zaman, değer...) anahtarları arasında yumuşak geçiş; son eleman 'a' ise hızlanarak (düşme), 'j' ise anında."""
    if t <= K[0][0]: return np.asarray(K[0][1], float)
    for a, b in zip(K, K[1:]):
        if t <= b[0]:
            u = (t - a[0]) / (b[0] - a[0]); m = b[2] if len(b) > 2 else 's'
            u = u * u if m == 'a' else (0. if u < 1 else 1.) if m == 'j' else sm(u)
            return np.asarray(a[1], float) * (1 - u) + np.asarray(b[1], float) * u
    return np.asarray(K[-1][1], float)

def grab(at, elbow=(-.38, -.52, .76), n=(1, .10, .12), f=(.05, .20, -1)):
    """Sol el şarjörü yandan kavrar: parmaklar önden sarar, başparmak arkada."""
    return P(at, n, f, (52, 74, 42), (26, 22, 16), elbow, index=(46, 66, 36))
def cup(at, elbow=(-.42, -.70, .58)):
    """Sol avuç şarjörü alttan iter."""
    return P(at, (.10, 1, .02), (.62, .02, -.78), (44, 52, 30), (24, 14, 10), elbow)
def pinch(H, s, knob, n, f, elbow, curl=(62, 78, 45), index=(46, 60, 32), thumb=(40, 26, 16)):
    """Kol başparmak ile işaret ve orta parmağın arasında."""
    p = P((0, 0, 0), n, f, curl, thumb, elbow, index=index); h = H.hand(s, p); M = H.fingers(s, p, h)
    u = [(M[f'{b}_03_{s}'] @ np.append(H.rest[f'{b}_04_leaf_{s}'], 1))[:3] for b in ('thumb', 'index', 'middle')]
    p['at'] = np.asarray(knob, float) - (.45 * u[0] + .35 * u[1] + .20 * u[2]); return p

MAG = {0: (0, -.02, .062), 1: (0, .02, -.09), 2: (-.011, .02, -.03), 4: (-.009, .05, .068), 6: (0, 0, -.005), 7: (0, -.02, .008), 8: (0, -.02, .165), 9: (0, .03, .075)}   # şarjörün döndüğü yer
def moved(p, M):
    r = dict(p); R = M[:3, :3]; r['at'] = R @ np.asarray(p['at'], float) + M[:3, 3]
    for q in ('n', 'f', 'elbow'): r[q] = R @ nrm(p[q]) if q != 'elbow' else nrm(p[q])
    return r
def shift(v, a=0., c=(0, 0, 0)):
    m = about(c, rot((1, 0, 0), a)); m[:3, 3] += np.asarray(v, float); return m

DOWN = (-.10, -.42, .12)
def straight(o=(0, -1, 0), t0=.10):
    o = np.asarray(o, float); return [(t0, (0, 0, 0, 0)), (t0 + .07, (*o * .055, 0)), (.29, (*DOWN, 18)), (.36, (*DOWN, 18)), (.47, (*o * .085, 5)), (.515, (*o * .040, 0)), (.545, (*o * .036, 0)), (.58, (0, 0, 0, 0))]
def rock(t0=.10):
    return [(t0, (0, 0, 0, 0)), (t0 + .07, (0, -.006, -.002, 24)), (.29, (*DOWN, 40)), (.36, (*DOWN, 40)), (.47, (0, -.030, -.012, 34)), (.525, (0, -.007, -.003, 24)), (.58, (0, 0, 0, 0))]
def drop(o):
    """Şarjör kendiliğinden düşer; sol el yenisini aşağıdan getirir."""
    o = np.asarray(o, float); return [(.09, (0, 0, 0, 0)), (.26, (*o * .75, -14), 'a'), (.30, (*DOWN, 12), 'j'), (.36, (*DOWN, 12)), (.47, (*o * .10, 3)), (.51, (*o * .055, 0)), (.545, (*o * .050, 0)), (.58, (0, 0, 0, 0))]

def reload_track(H, w):
    """mag, bolt: anahtarlar; l, r: (zaman, duruş, bağlı olduğu parça '' | 'm' | 'b'); hold: silahın avuç uzayındaki hareketi (x, y, z, yunuslama, sapma, yatış)."""
    L0 = POSES[w]['l']; R0 = POSES[w]['r']; T = dict(mag=[(0, (0, 0, 0, 0))], bolt=[(0, 0.)], r=[(0, R0, '')], shell=None)
    away = dict(grab((-.20, -.50, .16))); hip = [(0, (0,) * 6)]; low = (-.045, .070, .045, 17, 9, -42); hi = (-.045, .085, .030, 8, 8, 26)
    def left(g, t0=.10, after=()): T['l'] = [(0, L0, ''), (t0 - .005, g, 'm'), (.585, g, 'm'), *after]
    def hold(a, b=None, pull=0., snap=1.):
        """a: şarjör duruşu, b: kurma duruşu (.64-.90)"""
        a = np.array(a, float); b = a if b is None else np.array(b, float); q = np.array
        T['hold'] = [(0, q([0.] * 6)), (.11, a), (.165, a + (0, -.006, 0, -2, 0, 3)), (.27, a + (.004, .006, 0, 2, 1, 0)), (.50, a), (.565, a + (0, -.004, 0, -1, 0, 1)), (.585, a + (0, .012, .004, 4, 0, -3)), (.61, a), (.685, b),
                     (.71, b), (.785, b + (0, -.004, pull, -3, 0, 0)), (.80, b + (0, -.004, pull, -3, 0, 0)), (.825, b + (0, .006, -.016 * snap, 5 * snap, 1.5, 0)), (.86, b), (.985, q([0.] * 6))]
    def rack(tr): T['bolt'] = [(0, 0.), (.715, 0.), (.785, tr), (.803, tr), (.818, 0.)]
    if w == 2:     # OT-556: şarjör öne devrilerek çıkar; sağ el gövdenin sağındaki kolu çeker
        T['mag'] = rock(); left(grab((-.034, -.070, -.040))); T['l'] += [(.67, L0, '')]; rack(.085)
        b = pinch(H, 'r', (.042, .098, -.0215), (-.80, .10, .45), (-.10, .62, -.78), (.42, -.62, .66), index=(40, 58, 30)); T['r'] += [(.60, R0, ''), (.70, b, 'b'), (.803, b, 'b'), (.835, moved(b, shift((.035, .010, .105))), ''), (.95, R0, '')]; hold(low, hi, .012)
    elif w == 9:   # MD-14: aynı düzen, kol daha geride
        T['mag'] = rock(); left(grab((-.022, -.060, .108))); T['l'] += [(.67, L0, '')]; rack(.070)
        b = pinch(H, 'r', (.046, .062, .106), (-.80, .10, .45), (-.10, .62, -.78), (.42, -.62, .66), index=(40, 58, 30)); T['r'] += [(.61, R0, ''), (.70, b, 'b'), (.803, b, 'b'), (.835, moved(b, shift((.035, .010, .09))), ''), (.95, R0, '')]; hold(low, hi, .012)
    elif w == 1:   # HM-9: önce kol çekilip geride bırakılır, şarjör değişir, sonra kola avuçla vurulur
        T['mag'] = [(k[0] + (.13 if k[0] < .2 else .10), *k[1:]) for k in straight((0, -.95, -.28))]; T['mag'] = [(.23, (0, 0, 0, 0)), (.29, (0, -.050, -.012, 4)), (.38, (*DOWN, 18)), (.44, (*DOWN, 18)), (.54, (0, -.080, -.022, 8)), (.58, (0, -.038, -.008, 3)), (.60, (0, -.034, -.007, 3)), (.635, (0, 0, 0, 0))]
        g = grab((-.018, -.060, -.122)); knob = np.array((-.031, .102, -.224)); b = pinch(H, 'l', knob, (.80, -.10, .52), (.16, .62, -.78), (-.50, -.62, .60), index=(40, 58, 30))
        s1 = P(knob + (-.012, .085, .078), (.30, -.95, .05), (.72, .10, -.68), (12, 16, 10), (10, 8, 6), (-.70, -.05, .72)); s2 = dict(s1, at=knob + (-.006, .018, .080)); s3 = dict(s1, at=knob + (-.012, -.060, .060))
        T['l'] = [(0, L0, ''), (.085, b, 'b'), (.175, b, 'b'), (.225, g, 'm'), (.64, g, 'm'), (.735, s1, ''), (.755, s1, ''), (.79, s2, ''), (.825, s3, ''), (.94, L0, '')]
        T['bolt'] = [(0, 0.), (.095, 0.), (.165, .085), (.785, .085), (.80, 0.)]; q = np.array; a = q((-.045, .070, .045, 14, 9, -34)); c = q((-.040, .050, .040, 10, 14, -26))
        T['hold'] = [(0, q([0.] * 6)), (.08, c), (.165, c + (0, -.004, .012, -3, 0, 0)), (.23, a), (.29, a + (0, -.006, 0, -2, 0, 3)), (.38, a), (.60, a), (.635, a + (0, .012, .004, 4, 0, -3)), (.67, a), (.74, c), (.785, c + (0, .004, 0, 1, 0, 0)), (.81, c + (0, -.016, 0, -4, 0, -6)), (.86, c), (.985, q([0.] * 6))]
    elif w == 6:   # TK-9: kol solda; sol el başparmakla çeker bırakır
        T['mag'] = straight(); g = grab((-.014, -.088, -.006)); b = pinch(H, 'l', (-.027, .115, -.002), (.80, -.12, .50), (.14, .55, -.82), (-.55, -.55, .62), index=(40, 58, 30))
        left(g, after=[(.70, b, 'b'), (.803, b, 'b'), (.835, moved(b, shift((-.035, .010, .085))), ''), (.96, L0, '')]); rack(.060); hold((-.030, .050, .030, 14, 8, -34), (-.030, .045, .020, 8, 16, -22), .012)
    elif w == 7:   # MK-10: şarjör kabzadan düşer; üstteki topuz geri çekilir
        T['mag'] = drop((0, -1, 0)); g = cup((-.002, -.146, .010)); b = pinch(H, 'l', (0, .124, -.001), (.34, -.90, .28), (.70, -.10, -.70), (-.72, -.22, .66), index=(44, 56, 28))
        T['l'] = [(0, L0, ''), (.24, away, ''), (.32, g, 'm'), (.585, g, 'm'), (.70, b, 'b'), (.803, b, 'b'), (.835, moved(b, shift((-.02, .020, .070))), ''), (.96, L0, '')]; rack(.045); hold((-.030, .095, .010, 22, 8, -32), (-.030, .035, .020, 6, 10, -14), .012)
    elif w == 0:   # P-9: şarjör kabzadan düşer; sol el sürgüyü üstten kavrayıp çeker
        ax = (0, -.965, .262); T['mag'] = drop(ax); g = cup((-.002, -.094, .083)); b = P((-.006, .083, .066), (.42, -.90, .0), (.86, .16, -.48), (46, 62, 36), (30, 26, 18), (-.74, -.20, .64))
        T['l'] = [(0, L0, ''), (.24, away, ''), (.32, g, 'm'), (.585, g, 'm'), (.69, b, 'b'), (.803, b, 'b'), (.835, moved(b, shift((-.03, .025, .065))), ''), (.96, L0, '')]; rack(.040); hold((-.030, .080, .020, 22, 8, -32), (-.030, .035, .020, 6, 14, -16), .010)
    elif w == 8:   # KT-21: kol taşıma sapının altında; sol el yandan girip çeker
        T['mag'] = straight(); g = grab((-.020, -.105, .178), elbow=(-.45, -.62, .62)); b = pinch(H, 'l', (-.010, .110, -.112), (.55, -.35, .76), (.72, .30, -.62), (-.66, -.50, .55), index=(40, 58, 30))
        left(g, after=[(.70, b, 'b'), (.803, b, 'b'), (.835, moved(b, shift((-.045, .000, .09))), ''), (.96, L0, '')]); rack(.070); hold((-.095, .165, -.150, 32, 14, -40), (-.040, .055, .010, 8, 12, -24), .012)
    elif w == 4:   # Kartal: şarjör alttan; kurma kolunu sağ el çeker (bolt_hands)
        T['mag'] = straight(); left(cup((-.010, .012, .066))); T['l'] += [(.70, L0, '')]; low = np.array((-.045, .070, .045, 17, 9, -44.)); hi = np.array((-.040, .075, .030, 9, 8, 25.))
        T['hold'] = [(0, np.zeros(6)), (.11, low), (.27, low), (.50, low), (.585, low + (0, .010, .004, 4, 0, -3)), (.61, low), (.68, hi), (.80, hi + (0, -.004, .010, -2, 0, 0)), (.90, hi), (.985, np.zeros(6))]
    elif w == 3:   # PM-12: dört fişek tek tek alttan sürülür, sonra kundak çekilir
        port = np.array((0, -.062, .034)); sh = lambda p, k=0.: pinch(H, 'l', p, (.30, .92, .20), (.55, .10, -.82), (-.45, -.62, .64), curl=(40, 52, 26), index=(34, 44, 20), thumb=(44, 20, 12))
        T['l'] = [(0, L0, '')]; T['shell'] = []; T['hold'] = [(0, np.zeros(6))]; a = np.array((-.050, .075, .045, 17, 9, -40.))
        for i in range(4):
            t = .055 + .17 * i; far = sh(port + (-.10, -.36, .10)); near = sh(port + (-.004, -.035, .026)); at = sh(port + (0, -.002, .010)); push = sh(port + (0, .016, -.030))
            T['l'] += [(t, far, ''), (t + .070, near, ''), (t + .092, at, ''), (t + .118, push, ''), (t + .134, sh(port + (-.006, -.030, .010)), '')]; T['shell'] += [(t, t + .118)]
            T['hold'] += [(t + .05, a), (t + .092, a), (t + .118, a + (0, .007, -.004, 2.5, 0, -2)), (t + .15, a)]
        T['l'] += [(.735, far, ''), (.795, L0, 'b'), (1., L0, 'b')]; T['bolt'] = [(0, 0.), (.805, 0.), (.850, .085), (.865, .085), (.910, 0.)]
        b = np.array((-.030, .040, .025, 6, 5, 8.)); T['hold'] += [(.79, b), (.850, b + (0, -.008, .014, -4, 0, 0)), (.910, b + (0, .008, -.014, 4, 0, 0)), (.985, np.zeros(6))]
    return T

PUMP_T = .62   # PM-12 atıştan sonra (sn); sesler Game.kt'de .25 ve .47
def pump_frame(t):
    b = float(hermite1([(.17, 0.), (.30, .085), (.35, .085), (.49, 0.)], t)); m = np.eye(4); m[2, 3] = b
    h = hermite1([(.10, (0,) * 6), (.19, (-.012, .020, .010, 5, 2, 7)), (.31, (-.012, .012, .026, 1, 2, 7)), (.36, (-.012, .012, .026, 1, 2, 7)), (.49, (-.008, .020, -.006, 6, 1, 4)), (.62, (0,) * 6)], t)
    return dict(l=moved(POSES[3]['l'], m), r=POSES[3]['r']), np.eye(4), m, hold_mat(h)
def hold_mat(v):
    m = np.eye(4); m[:3, :3] = rot((1, 0, 0), v[3]) @ rot((0, 1, 0), v[4]) @ rot((0, 0, 1), v[5]); m[:3, 3] = v[:3]; return m
def bolt_mat(t):
    m = about(BOLT_AXIS, rot((0, 0, 1), bolt_turn(t))); m[2, 3] += bolt_back(t); return m
def bolt_hold(t):
    k = ramp(t, .14, .40) - ramp(t, 1.05, 1.34); z = bolt_back(t); return hold_mat((-.035 * k, .035 * k, -.01 * k + z * .12, 5 * k - 20 * z, 7 * k, 24 * k))

HIP = {0: (.10, -.135, -.44), 1: (.13, -.185, -.36), 2: (.13, -.19, -.33), 3: (.13, -.19, -.33), 4: (.12, -.17, -.38), 6: (.10, -.135, -.42), 7: (.10, -.145, -.42), 8: (.13, -.175, -.36), 9: (.125, -.18, -.34)}   # Renderer.kt HIP
SHOULDER = {'l': (-.26, -.72, .02), 'r': (.34, -.66, .06)}
def arm_dir(w, s, at, h):
    """Kol, silah nasıl dönerse dönsün oyuncunun omzundan gelir: kameradaki hedef silah uzayına çevrilir."""
    M = np.eye(4); M[:3, 3] = HIP[w]; M = M @ h; M[:3, 3] -= M[:3, :3] @ np.array((0, *GRIP[w])); return nrm(np.linalg.inv(M)[:3, :3] @ (np.array(SHOULDER[s]) - (M[:3, :3] @ np.asarray(at) + M[:3, 3])))
def reload_frame(H, T, w, f):
    """f anında: (eller, şarjör matrisi, sürgü matrisi, silahın hareketi). Matrisler silah uzayında, hareket avuç uzayında."""
    h = hold_mat(hermite1(T['hold'], f)); v = hermite1(T['mag'], f); M = shift(v[:3], v[3], MAG.get(w, (0, 0, 0))); B = np.eye(4); B[2, 3] = float(hermite1(T['bolt'], f)); X = {'': np.eye(4), 'm': M, 'b': B}; ps = {}
    for s in 'lr':
        K = T[s]; i = max([j for j in range(len(K)) if K[j][0] <= f] or [0]); a = K[i]; b = K[min(i + 1, len(K) - 1)]; u = sm((f - a[0]) / (b[0] - a[0])) if b[0] > a[0] else 0.
        A = moved(a[1], X[a[2]]); C = moved(b[1], X[b[2]])
        for q, k in ((A, a), (C, b)):
            if k[1] is not POSES[w][s]: q['elbow'] = arm_dir(w, s, q['at'], h)
        r = mixp(A, C, u); r['n'] = nrm(A['n']) * (1 - u) + nrm(C['n']) * u; r['f'] = nrm(A['f']) * (1 - u) + nrm(C['f']) * u; r['elbow'] = nrm(A['elbow']) * (1 - u) + nrm(C['elbow']) * u; ps[s] = r
    if w == 4:
        t = .14 + (f - .605) * 3.1
        if 0 <= t <= BOLT_T: ps['r'] = bolt_hands(H, t)['r']; B = bolt_mat(t)
    if T['shell'] is not None:   # eldeki fişek şarjör kemiğiyle taşınır; elde yoksa ekran dışında
        M = np.eye(4); M[:3, 3] = (0, -9, 0)
        if any(a <= f < b for a, b in T['shell']):
            p = ps['l']; h_ = H.hand('l', p); F = H.fingers('l', p, h_); u = [(F[f'{b}_03_l'] @ np.append(H.rest[f'{b}_04_leaf_l'], 1))[:3] for b in ('thumb', 'index', 'middle')]; M[:3, 3] = .45 * u[0] + .35 * u[1] + .20 * u[2]
    return ps, M, B, h

# ---------------- Boş el: iki yumruk gardda; ateşe basınca sırayla sağ ve sol yumruk ----------------
# Kamera uzayında (x sağ, y yukarı, -z ileri). Süreler Game.kt PUNCH ve PUNCH_HIT ile aynı olmalı.
PUNCH_T = .42; PUNCH_HIT = .13
_K = dict(curl=(84, 98, 62), index=(82, 98, 62), thumb=(46, 44, 40))
def _fist(at, n, f, elbow): return dict(at=np.array(at, float), n=nrm(n), f=nrm(f), elbow=nrm(elbow), spread=0, **{k: np.array(v, float) for k, v in _K.items()})
def _mir(p):
    r = dict(p)
    for q in ('at', 'n', 'f', 'elbow'): r[q] = p[q] * np.array([-1, 1, 1])
    return r
GARD = _fist((.128, -.118, -.335), (-.84, -.52, .10), (-.26, .42, -.87), (.34, -.80, .50))
GERI = _fist((.146, -.132, -.285), (-.84, -.52, .10), (-.26, .38, -.89), (.34, -.78, .52))
VUR = _fist((.030, -.040, -.500), (-.30, -.94, .10), (-.12, .10, -.99), (.36, -.66, .66))
def punch_frame(t, sag=True):
    """t anında iki elin duruşu; sag: vuran el."""
    k = ramp(t, .045, PUNCH_HIT) - ramp(t, .175, PUNCH_T); g = ramp(t, 0, .045) - ramp(t, .05, .12); a = mixp(mixp(GARD, GERI, g), VUR, k); b = mixp(GARD, GERI, .8 * (ramp(t, .02, .14) - ramp(t, .2, .4)))
    return dict(r=a, l=_mir(b)) if sag else dict(r=b, l=_mir(a))

# ---------------- Sağlık malzemesi: 0 hap şişesi ağza götürülür, 1 sargı ön kola dolanır, 2 iğne ön kola batırılır ----------------
# Kamera uzayında; zaman kullanma süresinin oranıdır (0..1). Aynı hareketin dışarıdan görüneni: Durus.kt Tedavi.
def _tut(at, d, n0, curl, thumb, elbow, index=None):
    """Sağ el: d eksenli eşyayı sarar (başparmak d yönünde), avuç n0'a bakar."""
    d = nrm(d); n = np.asarray(n0, float); n = nrm(n - d * (n @ d)); f = np.cross(n, d); return P(np.asarray(at, float) - n * .016, n, f, curl, thumb, elbow, index=index)
def _eks(d):
    """+y eksenini d yönüne götüren dönüş."""
    return swing((0, 1, 0), d)
def _kar(a, b, k):
    r = mixp(a, b, k)
    for q in ('n', 'f', 'elbow'): r[q] = nrm(nrm(a[q]) * (1 - k) + nrm(b[q]) * k)
    return r
# Sol ön kol ekranın altında yatay durur (saate bakar gibi): iğne üstüne batar, sargı çevresine dolanır. Yön: bilekten dirseğe.
KOL_ON = nrm((-.93, -.30, .20))
def tedavi_sar(q): return min(1., max(0., (q - .13) / .72))
def tedavi_frame(k, q):
    """(eşyanın kamera uzayındaki matrisi, iki el, kapağın yeri)"""
    v = np.array; gir = 1 - ramp(q, 0, .10) * (1 - ramp(q, .90, 1.)); as_ = v([0, -.34, .06]) * gir; M = np.eye(4); C = np.eye(4); C[1, 3] = -9
    yumruk = lambda at, c=0.: P(v(at, float), (.05, -.72, -.69), -KOL_ON, (46 + 22 * c, 62 + 20 * c, 34), (22, 22, 14), KOL_ON, index=(40 + 24 * c, 56 + 22 * c, 30))
    if k == 2:
        # iğne: önce yukarı kaldırılıp fiskelenir, sonra ön kola yukarıdan saplanır; başparmak pistona basar
        L = v([.095, -.150, -.43]); F = L + KOL_ON * .125 + v([0, .030, .012]); a = ramp(q, .22, .32); j = ramp(q, .335, .36) - ramp(q, .71, .745); c = ramp(q, .80, .90); fis = .006 * math.sin(q * 230) if .10 < q < .22 else 0.
        dA = nrm((-.18, .97, -.12)); dB = nrm((-.34, -.90, -.26)); A = v([.085 + fis, -.045, -.40]); B = F - dB * (.185 - .078 * j); d = nrm(dA * (1 - a) + dB * a + v([-.9, 0, -.2]) * a * (1 - a) * 2)
        at = (A * (1 - a) + B * a + v([.05, .05, 0]) * a * (1 - a) * 4) * (1 - c) + v([.20, -.13, -.36]) * c + as_; M[:3, :3] = _eks(d); s = 1 if a > .5 else -1
        r = _tut(at, -d if a > .5 else d, (-.90, .10, -.10 + .45 * a), (56, 74, 42), (10, 34, 40) if a > .5 else (30, 26, 22), (.52, -.76, .38), index=(48, 66, 36))
        if .38 < a < .62:   # parmaklar şırıngayı avuçta çevirir
            z = (a - .38) / .24; r = _kar(_tut(at, d, (-.90, .10, .08), (40, 54, 32), (30, 26, 22), (.52, -.76, .38)), _tut(at, -d, (-.90, .10, .16), (40, 54, 32), (10, 34, 40), (.52, -.76, .38)), z)
        l = yumruk(L + as_ + v([0, -.10, .02]) * (1 - ramp(q, .14, .28)), ramp(q, .33, .38) * (1 - ramp(q, .70, .80)))
    elif k == 0:
        # hap: kapak çevrilip çıkarılır, şişe çalkalanır, sol avuca iki hap dökülür, avuç ağza gider
        c = ramp(q, .12, .22); y = .020 * math.sin(q * 90) * ramp(q, .23, .26) * (1 - ramp(q, .33, .36)); m = ramp(q, .37, .46) - ramp(q, .58, .66); at = v([.075, -.105 + y, -.40]) * (1 - m) + v([.070, -.015, -.40]) * m + as_; at = at + v([.06, -.05, .04]) * ramp(q, .60, .72); d = nrm(v([.06, 1, -.10]) * (1 - m) + v([-.86, -.42, -.10]) * m)
        r = _tut(at, d, (-.90, .05, -.35) if m < .5 else (-.35, .40, -.85), (52, 66, 40), (28, 26, 22), (.50, -.74, .44)) if m < .3 or m > .7 else _kar(_tut(at, d, (-.90, .05, -.35), (52, 66, 40), (28, 26, 22), (.50, -.74, .44)), _tut(at, d, (-.35, .40, -.85), (52, 66, 40), (28, 26, 22), (.50, -.74, .44)), (m - .3) / .4)
        lt = v([.066, -.030, -.405]); lt = lt + v([-.004 * math.sin(q * 160), 0, .004 * math.cos(q * 160)]) * (1 - c) * (q > .04); lt = lt * (1 - c) + v([-.13, -.135, -.40]) * c + as_
        kap = P(lt + v([-.030, .030, .012]), (.62, -.70, -.12), (.62, .42, -.62), (46, 52, 32), (34, 26, 18), (-.60, -.62, .50), index=(40, 48, 28)); g = ramp(q, .58, .70) * (1 - ramp(q, .80, .88)); pl = v([-.045, -.125, -.39]) * (1 - g) + v([-.010, -.105, -.19]) * g + as_
        avuc = P(pl, (.10, .96, .24), (.62, .10, -.78), (20, 26, 14), (16, 12, 8), (-.66, -.60, .45), index=(16, 20, 12)); z = ramp(q, .26, .37); l = kap if z <= 0 else avuc if z >= 1 else _kar(kap, avuc, z); C[:3, 3] = lt; M[:3, :3] = _eks(d)
        if z > .3: C[1, 3] = -9
    else:
        # sargı: rulo kolun çevresinde dört tur döner, bilekten dirseğe ilerler; sonunda çekilip koparılır
        w = tedavi_sar(q); L = v([.115, -.135, -.43]); s = .02 + .150 * w; c = L + KOL_ON * s; p1 = nrm(np.cross(KOL_ON, (0, 0, 1))); p2 = np.cross(KOL_ON, p1); a = w * 2 * math.pi * 4 + .4; T = ramp(q, .86, .90); y = p1 * math.cos(a) + p2 * math.sin(a); u = p2 * math.cos(a) - p1 * math.sin(a)
        at = c + y * .088 + u * .012 + v([.09, .05, .05]) * T + as_; r = _tut(at - KOL_ON * .040, KOL_ON, (-.10, -.55, -.83), (54, 66, 40), (26, 22, 18), (.72, -.52, .46)); l = yumruk(L + as_, .5); M[:3, :3] = _eks(KOL_ON)
    M[:3, 3] = at; return M, dict(l=l, r=r), C
