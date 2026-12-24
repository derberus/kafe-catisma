# Birinci şahıs kolları: tam ayrıntılı eller, her silah için ayrı tutuş (handpose.py).
# Kullanım: blender -b --factory-startup --python export_arms.py -- <karakter.gltf> <arms.skn>
# Klipler: fp_0 .. fp_10 (silah numarası; fp_5 bombalar, fp_10 bıçak) tek kare; fp_plant, fp_defuse (bomba kurma/imha), fp_bolt (Kartal kurma kolu), fp_throw (bomba fırlatma, kamera uzayında), fp_pump (PM-12), fp_r0.. (doldurma, zaman 0..1) çok kareli; köşeler silah uzayında, "gun" = kabza noktası.
import bpy, sys, os, struct, math, numpy as np
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import handpose as hp
a = sys.argv[sys.argv.index('--') + 1:]
bpy.ops.wm.read_factory_settings(use_empty=True)
bpy.ops.import_scene.gltf(filepath=a[0])
arm = [o for o in bpy.data.objects if o.type == 'ARMATURE'][0]
body = [o for o in bpy.data.objects if o.type == 'MESH' and o.name.startswith('SuperHero')][0]
mw = body.matrix_world; me = body.data
import bmesh
_b = bmesh.new(); _b.from_mesh(me); bmesh.ops.remove_doubles(_b, verts=_b.verts, dist=1e-4); _b.normal_update(); _b.to_mesh(me); _b.free()
minz = min((mw @ v.co).z for v in me.vertices)
g = lambda p: np.array([-p[0], p[2] - minz, p[1]])
gd = lambda p: np.array([-p[0], p[2], p[1]])
rest = {b.name: g(arm.matrix_world @ b.head_local) for b in arm.data.bones}
BONES = []
for s in 'lr':
    BONES += ['lowerarm_' + s, 'hand_' + s] + [f'{f}_0{k}_{s}' for f in hp.FINGERS + ['thumb'] for k in (1, 2, 3)]
ix = {n: i for i, n in enumerate(BONES)}
gn = {x.index: x.name for x in body.vertex_groups}
def bone(n):
    n = n.replace('_04_leaf', '_03')
    if n.startswith('upperarm') or n.startswith('clavicle'): n = 'lowerarm_' + n[-1]
    return ix.get(n)
VW = []
for v in me.vertices:
    d = {}; arm_w = 0
    for x in v.groups:
        n = gn[x.group]; b = bone(n)
        if b is None: continue
        d[b] = d.get(b, 0) + x.weight
        if not n.startswith(('upperarm', 'clavicle')): arm_w += x.weight
    VW.append((d, arm_w))
me.calc_loop_triangles()
used = {}; idx = []
for t in me.loop_triangles:
    if min(VW[i][1] for i in t.vertices) < .35: continue
    for i in t.vertices: idx.append(used.setdefault(i, len(used)))
def h3(x, y, z):
    h = math.sin(x * 127.1 + y * 311.7 + z * 74.7) * 43758.5453; return h - math.floor(h)
def noise(p, s):
    q = p * s; i = np.floor(q); f = q - i; f = f * f * (3 - 2 * f); r = 0
    for c in range(8):
        o = np.array([c & 1, c >> 1 & 1, c >> 2 & 1]); r += h3(*(i + o)) * np.prod(np.where(o, f, 1 - f))
    return r
def color(p):
    s = 'r' if p[0] > 0 else 'l'; d = abs(p[0]) - abs(rest['hand_' + s][0])
    up = p[1] - rest['hand_' + s][1]
    if d > -.045:  # eldiven
        k = 1 + .25 * (noise(p, 120) - .5)
        if d < -.028: return np.array([.10, .10, .10]) * k            # bilek bandı
        if d > .075 and d < .135 and up > .012: return np.array([.15, .15, .14]) * k   # parmak üstü koruma
        if up < -.008: return np.array([.17, .17, .18]) * k            # avuç içi (deri)
        return np.array([.15, .16, .18]) * k
    n = noise(p, 14) * .65 + noise(p, 34) * .35; k = 1 + .15 * (noise(p, 150) - .5)
    if -.062 < d: return np.array([.15, .17, .22]) * k                 # kol manşeti
    return np.array((.12, .14, .19) if n < .38 else (.25, .29, .37) if n < .55 else (.17, .20, .27) if n < .7 else (.36, .40, .47)) * k
R3 = mw.to_3x3(); V = []
for i in used:
    v = me.vertices[i]; p = g(mw @ v.co); n = hp.nrm(gd(R3 @ v.normal))
    # kol manşeti ve yen hafif bol dursun
    d = abs(p[0]) - abs(rest['hand_' + ('r' if p[0] > 0 else 'l')][0])
    if d < -.045: p = p + n * .008
    if d < -.13: p[0] += (1 if p[0] > 0 else -1) * (d + .13) * .8   # yen uzar: kesik ucu ekrana girmez
    w = sorted(((x, b) for b, x in VW[i][0].items()), reverse=True)[:4]; t = sum(x for x, _ in w)
    w = [(x / t, b) for x, b in w] + [(0., 0)] * (4 - len(w))
    V.append([*p, *n, *np.clip(color(p), 0, 1), *[float(b) for _, b in w], *[x for x, _ in w]])
BONES += ['mag', 'bolt', 'hold']; I4 = np.eye(4)   # silah parçaları: şarjör, sürgü (silah uzayı) ve silahın eldeki hareketi (avuç uzayı)
H = hp.Hands(rest); clips = []
def mats(ps, mag=I4, bolt=I4, hold=I4):
    M = {'mag': mag, 'bolt': bolt, 'hold': hold}
    for s in 'lr':
        h = H.hand(s, ps[s]); M['hand_' + s] = h; M.update(H.fingers(s, ps[s], h))
        W = h[:3, :3] @ rest['hand_' + s] + h[:3, 3]
        L = np.linalg.norm(rest['hand_' + s] - rest['lowerarm_' + s])
        e = W + hp.nrm(ps[s]["elbow"]) * L  # elbow: bilekten dirseğe doğru yön
        M['lowerarm_' + s] = H.forearm(s, h, e)
    return M
for wid, ps in hp.POSES.items():
    gm = np.eye(4); gm[1, 3], gm[2, 3] = hp.GRIP[wid]
    clips.append((f'fp_{wid}', [mats(ps)], gm, 1.))
FPS = 24.
for name, seq in (('fp_plant', hp.PLANT), ('fp_defuse', hp.DEFUSE)):   # bomba elde: tuşlara basma, kablo koparma
    clips.append((name, [mats(hp.bomb_hands(H, seq, i / FPS)) for i in range(int(seq['T'] * FPS) + 1)], np.eye(4), FPS))
g4 = np.eye(4); g4[1, 3], g4[2, 3] = hp.GRIP[4]
clips.append(('fp_bolt', [mats(hp.bolt_hands(H, i / 30), I4, hp.bolt_mat(i / 30), hp.bolt_hold(i / 30)) for i in range(int(hp.BOLT_T * 30) + 1)], g4, 30.))
thr = [hp.throw_frame(i / 40) for i in range(int(hp.THROW_T * 40) + 1)]; clips.append(('fp_throw', [mats(q[1]) for q in thr], [q[0] for q in thr], 40.))   # "gun": bombanın yeri
g3 = np.eye(4); g3[1, 3], g3[2, 3] = hp.GRIP[3]; clips.append(('fp_pump', [mats(*hp.pump_frame(i / 40)) for i in range(int(hp.PUMP_T * 40) + 2)], g3, 40.))
for ad, sag in (('fp_fistr', True), ('fp_fistl', False)): clips.append((ad, [mats(hp.punch_frame(i / 50, sag)) for i in range(int(hp.PUNCH_T * 50) + 2)], np.eye(4), 50.))   # boş el (kamera uzayında)
NR = 96   # doldurma: süreye oranlı, 0..1
for wid in (0, 1, 2, 3, 4, 6, 7, 8, 9):
    T = hp.reload_track(H, wid); gm = np.eye(4); gm[1, 3], gm[2, 3] = hp.GRIP[wid]
    clips.append((f'fp_r{wid}', [mats(*hp.reload_frame(H, T, wid, i / NR)) for i in range(NR + 1)], gm, float(NR)))
for k in (0, 1, 2):   # sağlık malzemesi (kamera uzayında, süreye oranlı): "gun" eşyanın, "mag" kapağın yeri
    q = [hp.tedavi_frame(k, i / 120) for i in range(121)]; clips.append((f'fp_h{k}', [mats(x[1], x[2]) for x in q], [x[0] for x in q], 120.))
with open(a[1], 'wb') as f:
    f.write(b'SKN1' + struct.pack('<iiii', len(V), len(BONES), len(idx), len(clips)))
    for v in V: f.write(struct.pack('<17f', *v))
    f.write(struct.pack('<%dH' % len(idx), *idx))
    for n, F, gm, fps in clips:
        f.write(struct.pack('<i', len(n)) + n.encode() + struct.pack('<if', len(F), fps))
        for M in F:
            for b in BONES: f.write(struct.pack('<12f', *M[b][:3].ravel()))
        for i in range(len(F)): f.write(struct.pack('<12f', *(gm[i] if isinstance(gm, list) else gm)[:3].ravel()))
print('ARMS verts', len(V), 'tris', len(idx) // 3)
