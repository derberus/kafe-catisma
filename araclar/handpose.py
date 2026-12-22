# El duruşları: her silah için iki elin silaha göre yeri ve parmakların bükülmesi.
# Hepsi silah modelinin kendi uzayında (x sağ, y yukarı, -z namlu). export_arms.py ve export_soldier.py kullanır.
import numpy as np, math

FINGERS = ['index', 'middle', 'ring', 'pinky']
GRIP = {0: (-.01, .075), 1: (-.045, .055), 2: (-.02, .2), 3: (-.03, .195), 4: (0., .265), 5: (0., 0.)}  # oyundaki gripY/gripZ ile aynı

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
