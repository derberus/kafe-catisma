# Blender ile çalışır: Quaternius insan modelinden asker yapar ve iskelet animasyonlarını hazır matris olarak kaydeder.
# Kullanım: blender -b --factory-startup --python export_soldier.py -- <karakter.gltf> <animasyon.glb> <çıktı.skn> [üçgen_hedefi]
#
# Çıktı (little endian):
#   "SKN1", int köşe, int kemik, int indeks, int klip
#   köşe başına 14 float: x y z nx ny nz r g b j0 j1 w0 w1 w2? -> aşağıdaki VSTRIDE'a bakın
#   indeksler (uint16), sonra her klip: int ad_uzunluğu, ad, int kare, float fps, kare*kemik*12 float (3x4 deri matrisi),
#   kare*12 float (silah matrisi: sağ elde, -z namlu yönü)
# Oyun ekseni: x sağ, y yukarı, karakter -z yönüne bakar. Birim metre, ayak tabanı y=0.
import bpy, bmesh, sys, struct, math, random
from mathutils import Vector, Matrix

a = sys.argv[sys.argv.index("--") + 1:]
char_path, anim_path, out_path = a[0], a[1], a[2]
TARGET = int(a[3]) if len(a) > 3 else 6000

SKIN_BONES = ['pelvis', 'spine_01', 'spine_02', 'spine_03', 'neck_01', 'Head',
              'clavicle_l', 'upperarm_l', 'lowerarm_l', 'hand_l',
              'clavicle_r', 'upperarm_r', 'lowerarm_r', 'hand_r',
              'thigh_l', 'calf_l', 'foot_l', 'ball_l', 'thigh_r', 'calf_r', 'foot_r', 'ball_r']
UPPER = {'spine_02', 'spine_03', 'neck_01', 'Head', 'clavicle_l', 'upperarm_l', 'lowerarm_l', 'hand_l',
         'clavicle_r', 'upperarm_r', 'lowerarm_r', 'hand_r'}

bpy.ops.wm.read_factory_settings(use_empty=True)
bpy.ops.import_scene.gltf(filepath=char_path)
char_objs = set(bpy.data.objects)
arm = [o for o in char_objs if o.type == 'ARMATURE'][0]
body = [o for o in char_objs if o.type == 'MESH' and o.name.startswith('SuperHero')][0]
for o in list(char_objs):
    if o.type == 'MESH' and o.name.startswith('Icosphere'):
        bpy.data.objects.remove(o)

# --- Animasyonları içe al (aynı kemik isimleri) ---
before = set(bpy.data.objects)
bpy.ops.import_scene.gltf(filepath=anim_path)
for act in bpy.data.actions:
    act.use_fake_user = True
for o in set(bpy.data.objects) - before:
    bpy.data.objects.remove(o)

# --- Gövde dokusu (yüz ve deri tonu için) ---
def find_image(o):
    for m in o.data.materials:
        if m and m.use_nodes:
            for n in m.node_tree.nodes:
                if n.type == 'TEX_IMAGE' and n.image and 'Normal' not in n.image.name and 'Rough' not in n.image.name:
                    return n.image
    return None

body_img = find_image(body)
img_px = None
if body_img:
    W, H = body_img.size
    img_px = list(body_img.pixels[:])

def sample(u, v):
    if not img_px:
        return (0.75, 0.58, 0.46)
    x = int((u % 1.0) * (W - 1))
    y = int((v % 1.0) * (H - 1))
    i = (y * W + x) * 4
    return (img_px[i], img_px[i + 1], img_px[i + 2])

# Gözlerin ve kaşların rengi (gövdeye katılmadan önce sabit renk grubu)
def tag_group(o, name):
    g = o.vertex_groups.get(name) or o.vertex_groups.new(name=name)
    g.add([v.index for v in o.data.vertices], 1.0, 'REPLACE')

# Her köşenin deri rengini doku üzerinden kaydet (renk özniteliği)
def bake_texture_color(o):
    me = o.data
    attr = me.color_attributes.new("skin", 'FLOAT_COLOR', 'POINT')
    uv = me.uv_layers.active.data if me.uv_layers.active else None
    done = set()
    for l in me.loops:
        if l.vertex_index in done:
            continue
        done.add(l.vertex_index)
        c = sample(uv[l.index].uv[0], uv[l.index].uv[1]) if uv else (0.75, 0.58, 0.46)
        attr.data[l.vertex_index].color = (c[0], c[1], c[2], 1.0)

bake_texture_color(body)
for o in list(bpy.data.objects):
    if o.type == 'MESH' and o != body:
        tag_group(o, 'EYEBROWS' if o.name.startswith('Eyebrow') else 'EYES')
        attr = o.data.color_attributes.new("skin", 'FLOAT_COLOR', 'POINT')
        for d in attr.data:
            d.color = (0.1, 0.08, 0.06, 1) if o.name.startswith('Eyebrow') else (0.85, 0.85, 0.82, 1)

# --- Dünya koordinatında tek gövde ---
bpy.ops.object.select_all(action='DESELECT')
meshes = [o for o in bpy.data.objects if o.type == 'MESH']
for o in meshes:
    o.select_set(True)
bpy.context.view_layer.objects.active = body
bpy.ops.object.join()
body = bpy.context.view_layer.objects.active
# Köşeleri dünya koordinatına taşı (iskelet değiştiricisi kalır, uygulanmaz)
mw = body.matrix_world.copy()
body.parent = None
body.matrix_world = mw
bpy.ops.object.select_all(action='DESELECT')
body.select_set(True)
bpy.context.view_layer.objects.active = body
bpy.ops.object.transform_apply(location=True, rotation=True, scale=True)

def dominant(v, me_groups):
    best, bw = None, 0.0
    for g in v.groups:
        if g.weight > bw:
            bw = g.weight
            best = me_groups[g.group].name
    return best

# --- Yelek: göğüs ve sırt köşelerini kopyalayıp dışarı şişir ---
bm = bmesh.new()
bm.from_mesh(body.data)
bmesh.ops.remove_doubles(bm, verts=bm.verts, dist=1e-4)  # doku dikişlerindeki çift köşeler çatlak yapmasın
deform = bm.verts.layers.deform.verify()
gnames = {g.index: g.name for g in body.vertex_groups}
vest_bones = {'spine_01', 'spine_02', 'spine_03'}
def vdom(v):
    d = v[deform]
    if not d:
        return None
    gi = max(d.keys(), key=lambda k: d[k])
    return gnames.get(gi)
vest_faces = [f for f in bm.faces if all(vdom(v) in vest_bones for v in f.verts)]
geom = bmesh.ops.duplicate(bm, geom=vest_faces)
new_verts = [e for e in geom['geom'] if isinstance(e, bmesh.types.BMVert)]
bm.normal_update()
vest_group = body.vertex_groups.new(name='VEST').index
for v in new_verts:
    v.co += v.normal * 0.028
    v[deform][vest_group] = 1.0
# --- Kumaş ve bot: kas çizgileri yumuşar, pantolon bollaşır, ayak parmakları bot içinde kaybolur ---
vest_set = set(new_verts)
def region(names): return [v for v in bm.verts if v not in vest_set and (vdom(v) or '').rsplit('_', 1)[0] in names]
foot = region({'foot', 'ball', 'ball_leaf'})
cloth = region({'thigh', 'calf', 'upperarm', 'lowerarm'}) + [v for v in bm.verts if v not in vest_set and vdom(v) == 'pelvis']
cloth = [v for v in cloth if not any(gnames[k].startswith(('hand', 'thumb', 'index', 'middle', 'ring', 'pinky')) for k in v[deform].keys())]
for _ in range(40): bmesh.ops.smooth_vert(bm, verts=foot, factor=.5, use_axis_x=True, use_axis_y=True, use_axis_z=False)
for _ in range(8): bmesh.ops.smooth_vert(bm, verts=foot, factor=.5, use_axis_x=True, use_axis_y=True, use_axis_z=True)
for _ in range(7): bmesh.ops.smooth_vert(bm, verts=cloth, factor=.5, use_axis_x=True, use_axis_y=True, use_axis_z=True)
bm.normal_update()
zmin = min(v.co.z for v in bm.verts)
for v in foot: v.co += v.normal * .024; v.co.y -= .02 * (1 if v.co.z - zmin < .09 else 0); v.co.z = max(v.co.z, zmin)
for v in cloth:
    h = v.co.z - zmin
    v.co += v.normal * (.022 if h < .22 else .020 if h < .95 else .012)
bm.to_mesh(body.data)
bm.free()

# --- Kask: başın üst yarısını örten yarım küre ---
me = body.data
head_vs = [v.co for v in me.vertices if dominant(v, body.vertex_groups) == 'Head']
hmin = Vector((min(c[i] for c in head_vs) for i in range(3)))
hmax = Vector((max(c[i] for c in head_vs) for i in range(3)))
hc = (hmin + hmax) / 2
hs = hmax - hmin
bpy.ops.mesh.primitive_uv_sphere_add(segments=20, ring_count=12, radius=1.0, location=(0, 0, 0))
helmet = bpy.context.active_object
hb = bmesh.new()
hb.from_mesh(helmet.data)
bmesh.ops.delete(hb, geom=[v for v in hb.verts if v.co.z < -0.15], context='VERTS')
for v in hb.verts:
    v.co.x *= hs.x * 0.62
    v.co.y *= hs.y * 0.62
    v.co.z *= hs.z * 0.5
    v.co += Vector((hc.x, hc.y, hc.z + hs.z * 0.12))
# kenarlık
hb.to_mesh(helmet.data)
hb.free()
hg = helmet.vertex_groups.new(name='Head')
hg.add([v.index for v in helmet.data.vertices], 1.0, 'REPLACE')
tag_group(helmet, 'HELMET')
attr = helmet.data.color_attributes.new("skin", 'FLOAT_COLOR', 'POINT')
bpy.ops.object.select_all(action='DESELECT')
helmet.select_set(True)
body.select_set(True)
bpy.context.view_layer.objects.active = body
bpy.ops.object.join()
body = bpy.context.view_layer.objects.active

# --- Parmakları kavrar biçimde bük ve bu hali gövdeye işle (parmak kemikleri sonra ele katılır) ---
import os
CURL_AXIS = "X"
CURL_SIGN = float(os.environ.get("CURL_SIGN", "1"))
for pb in arm.pose.bones:
    nm = pb.name
    parts_ = nm.split('_')
    if len(parts_) == 3 and parts_[0] in ('index', 'middle', 'ring', 'pinky', 'thumb'):
        seg = int(parts_[1])
        ang = {1: 55, 2: 75, 3: 55}.get(seg, 50)
        if parts_[0] == 'thumb':
            ang = {1: 10, 2: 30, 3: 30}.get(seg, 20)
        pb.rotation_mode = 'XYZ'
        e = [0.0, 0.0, 0.0]
        e["XYZ".index(CURL_AXIS)] = math.radians(ang) * CURL_SIGN
        pb.rotation_euler = e
bpy.context.view_layer.update()
dg = bpy.context.evaluated_depsgraph_get()
ev = body.evaluated_get(dg)
tmp_me = ev.to_mesh()
# İskeletin dünya dönüşümünü geri al: gövde köşeleri dünya koordinatında
assert len(tmp_me.vertices) == len(body.data.vertices)
for v, w in zip(body.data.vertices, tmp_me.vertices):
    hand_w = 0.0
    for g in v.groups:
        n = body.vertex_groups[g.group].name
        if n.split('_')[0] in ('index', 'middle', 'ring', 'pinky', 'thumb'):
            hand_w += g.weight
    if hand_w > 0.0:
        v.co = w.co.copy()
ev.to_mesh_clear()
for pb in arm.pose.bones:
    pb.rotation_euler = (0, 0, 0)
    pb.rotation_quaternion = (1, 0, 0, 0)
    pb.location = (0, 0, 0)
bpy.context.view_layer.update()

# --- Parmak ağırlıklarını ele topla, 4 ağırlığa indir ---
def merge_group(src, dst):
    gs = body.vertex_groups.get(src)
    gd = body.vertex_groups.get(dst) or body.vertex_groups.new(name=dst)
    if not gs:
        return
    for v in body.data.vertices:
        for g in v.groups:
            if g.group == gs.index and g.weight > 0:
                gd.add([v.index], g.weight, 'ADD')
    body.vertex_groups.remove(gs)

for g in list(body.vertex_groups):
    n = g.name
    for side in ('l', 'r'):
        if n.endswith('_' + side) and n.split('_')[0] in ('index', 'middle', 'pinky', 'ring', 'thumb'):
            merge_group(n, 'hand_' + side)
for n in ('root',):
    if body.vertex_groups.get(n):
        merge_group(n, 'pelvis')
for n in ('ball_leaf_l', 'ball_leaf_r'):
    if body.vertex_groups.get(n):
        merge_group(n, 'ball_' + n[-1])

# --- Küçült ---
bpy.context.view_layer.objects.active = body
tris = sum(len(p.vertices) - 2 for p in body.data.polygons)
if tris > TARGET:
    d = body.modifiers.new("dec", 'DECIMATE')
    d.ratio = TARGET / tris
    # Arm modifier must not be applied: decimate is first
    body.modifiers.move(len(body.modifiers) - 1, 0)
    bpy.ops.object.modifier_apply(modifier="dec")
t = body.modifiers.new("tri", 'TRIANGULATE')
body.modifiers.move(len(body.modifiers) - 1, 0)
bpy.ops.object.modifier_apply(modifier="tri")
me = body.data
me.calc_loop_triangles()

# --- Renkler: bölgeye göre üniforma ---
def hash3(x, y, z):
    h = math.sin(x * 127.1 + y * 311.7 + z * 74.7) * 43758.5453
    return h - math.floor(h)

def vnoise(p, s):
    x, y, z = p.x * s, p.y * s, p.z * s
    xi, yi, zi = math.floor(x), math.floor(y), math.floor(z)
    xf, yf, zf = x - xi, y - yi, z - zi
    def L(a, b, t):
        t = t * t * (3 - 2 * t)
        return a + (b - a) * t
    c = [[[hash3(xi + i, yi + j, zi + k) for k in (0, 1)] for j in (0, 1)] for i in (0, 1)]
    return L(L(L(c[0][0][0], c[0][0][1], zf), L(c[0][1][0], c[0][1][1], zf), yf),
             L(L(c[1][0][0], c[1][0][1], zf), L(c[1][1][0], c[1][1][1], zf), yf), xf)

def camo(p):
    n = vnoise(p, 9.0) * 0.65 + vnoise(p, 23.0) * 0.35
    if n < 0.38:
        return (0.20, 0.22, 0.14)
    if n < 0.55:
        return (0.36, 0.36, 0.24)
    if n < 0.7:
        return (0.27, 0.21, 0.14)
    return (0.48, 0.45, 0.33)

skin_attr = me.color_attributes.get("skin")
colors = []
groups = body.vertex_groups
for v in me.vertices:
    names = {groups[g.group].name: g.weight for g in v.groups}
    dom = max(names, key=names.get) if names else 'pelvis'
    sc = skin_attr.data[v.index].color if skin_attr else (0.7, 0.55, 0.45, 1)
    if names.get('HELMET', 0) > 0.5:
        n = vnoise(v.co, 30.0)
        c = (0.30 + 0.04 * n, 0.31 + 0.04 * n, 0.20 + 0.03 * n)
    elif names.get('VEST', 0) > 0.5:
        n = vnoise(v.co, 40.0)
        c = (0.16 + 0.03 * n, 0.15 + 0.03 * n, 0.12 + 0.02 * n)
    elif names.get('EYES', 0) > 0.5 or names.get('EYEBROWS', 0) > 0.5:
        c = (sc[0], sc[1], sc[2])
    elif dom in ('Head', 'neck_01'):
        c = (sc[0], sc[1], sc[2])
    elif dom in ('hand_l', 'hand_r'):
        c = (0.20, 0.18, 0.15)  # eldiven
    elif dom in ('foot_l', 'foot_r', 'ball_l', 'ball_r') or (dom in ('calf_l', 'calf_r') and v.co.z < 0.22):
        c = (0.16, 0.12, 0.08)  # bot
    else:
        c = camo(v.co)
        if dom == 'pelvis' and 0.93 < v.co.z < 1.0:
            c = (0.1, 0.1, 0.1)  # kemer
    colors.append(c)

# --- Eksen ve yön: oyun -z ileri ---
eyes = [v.co for v in me.vertices if groups.get('EYES') and any(groups[g.group].name == 'EYES' and g.weight > 0.5 for g in v.groups)]
eye_y = sum(c.y for c in eyes) / max(1, len(eyes))
face_neg_y = eye_y < hc.y
minz = min(v.co.z for v in me.vertices)

def g_pt(p):
    # Blender (x, y, z) -> oyun; yüz -z'ye bakacak
    if face_neg_y:
        return (-p[0], p[2] - minz, p[1])
    return (p[0], p[2] - minz, -p[1])

def g_dir(n):
    if face_neg_y:
        return (-n[0], n[2], n[1])
    return (n[0], n[2], -n[1])

# Oyun <- Blender dönüşüm matrisi (G), deri matrisleri G * S * G^-1
if face_neg_y:
    G = Matrix(((-1, 0, 0, 0), (0, 0, 1, -minz), (0, 1, 0, 0), (0, 0, 0, 1)))
else:
    G = Matrix(((1, 0, 0, 0), (0, 0, 1, -minz), (0, -1, 0, 0), (0, 0, 0, 1)))
Gi = G.inverted()

bone_index = {n: i for i, n in enumerate(SKIN_BONES)}
verts = []
for v in me.vertices:
    ws = []
    for g in v.groups:
        n = groups[g.group].name
        if n in bone_index and g.weight > 0.001:
            ws.append((g.weight, bone_index[n]))
    ws.sort(reverse=True)
    ws = ws[:4]
    if not ws:
        ws = [(1.0, bone_index['pelvis'])]
    tot = sum(w for w, _ in ws)
    ws = [(w / tot, j) for w, j in ws]
    while len(ws) < 4:
        ws.append((0.0, 0))
    p = g_pt(v.co)
    n = g_dir(v.normal)
    c = colors[v.index]
    verts.append(p + n + c + tuple(float(j) for _, j in ws) + tuple(w for w, _ in ws))

idx = []
for lt in me.loop_triangles:
    idx += [lt.vertices[0], lt.vertices[1], lt.vertices[2]]

# --- Animasyonlar ---
ad = arm.animation_data_create()
pbs = arm.pose.bones
A_w = arm.matrix_world.copy()
A_wi = A_w.inverted()
# Gövde artık dünya koordinatında; iskelet ile aynı uzaydaydı
bind_inv = {n: arm.data.bones[n].matrix_local.inverted() for n in SKIN_BONES}

def use_action(act, frame):
    ad.action = act
    try:
        if act.slots:
            ad.action_slot = act.slots[0]
    except Exception:
        pass
    bpy.context.scene.frame_set(int(frame))
    bpy.context.view_layer.update()
    return {pb.name: pb.matrix_basis.copy() for pb in pbs}

def act(name):
    a_ = bpy.data.actions.get(name)
    if a_ is None:
        raise RuntimeError("animasyon yok: " + name)
    return a_

# --- Silah tutuşu: eller handpose.py'deki yerlerine, kollar iki kemikli ters kinematikle oraya gider ---
import numpy as np
from mathutils import Quaternion
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import handpose as hp
GN = np.array(G)
REST = {b.name: np.array(G @ (A_w @ b.matrix_local)) for b in arm.data.bones}
RP = {n: m[:3, 3].copy() for n, m in REST.items()}
HANDS = hp.Hands(RP)
# Dipçiğin arka ucu (silah uzayında); tabancada kullanılmaz
BUTT = {1: (0, .02, .355), 2: (-.011, .015, .512), 3: (0, -.008, .476), 4: (-.009, -.01, .528)}
TWIST = {0: 6, 1: 24, 2: 34, 3: 34, 4: 36}  # gövdenin sağa dönmesi (sol omuz öne)

def apply(m, p): return m[:3, :3] @ np.asarray(p) + m[:3, 3]

def mixrot(a, b, t):
    q = Matrix(a.tolist()).to_quaternion().slerp(Matrix(b.tolist()).to_quaternion(), t)
    return np.array(q.to_matrix())

def hold(S, wid, seq=None, t=0.):
    """seq verilirse silah yerine bomba tutulur (handpose.PLANT / DEFUSE, t saniye). S: kemik -> deri matrisi (oyun ekseni). Gövdeyi döndürür, silahı omuza koyar, kolları bağlar; silah matrisini döndürür."""
    up = np.array([0, 1., 0])
    tw = 0 if seq else TWIST[wid]
    if seq:   # öne eğilir; bomba yerden alınırken / yere konurken daha çok
        low = hp.lift(seq, t); j = apply(S['spine_01'], RP['spine_01']); R1 = hp.about(j, hp.rot((1, 0, 0), -(6 + 13 * low))); S['spine_01'] = R1 @ S['spine_01']
        for n in UPPER: S[n] = R1 @ S[n]
        j = apply(S['spine_02'], RP['spine_02']); R2 = hp.about(j, hp.rot((1, 0, 0), -(8 + 15 * low)))
        for n in UPPER: S[n] = R2 @ S[n]
    piv = apply(S['spine_02'], RP['spine_02'])
    # Omuz çizgisi şu an ne kadar dönük? İstenen açıya tamamla
    sl, sr = apply(S['clavicle_l'], RP['upperarm_l']), apply(S['clavicle_r'], RP['upperarm_r'])
    cur = math.degrees(math.atan2(-(sl[2] - sr[2]), -(sl[0] - sr[0])))
    d = tw - cur
    half = hp.about(piv, hp.rot(up, -d * .5)); full = hp.about(piv, hp.rot(up, -d))
    S['spine_02'] = half @ S['spine_02']
    for n in ('spine_03', 'neck_01', 'clavicle_l', 'clavicle_r'): S[n] = full @ S[n]
    # Baş ileri bakar, tüfekte biraz dipçiğe yatar
    hd = hp.about(apply(S['neck_01'], RP['neck_01']), hp.rot((1, 0, 0), -34) if seq else hp.rot((0, 0, 1), 0 if wid == 0 else -9))
    S['Head'] = np.eye(4); S['Head'][:3, 3] = apply(S['neck_01'], RP['Head']) - RP['Head']
    S['Head'] = hd @ S['Head']
    neck = np.eye(4); neck[:3, :3] = mixrot(S['neck_01'][:3, :3], S['Head'][:3, :3], .5)
    np_ = apply(S['neck_01'], RP['neck_01']); neck[:3, 3] = np_ - neck[:3, :3] @ RP['neck_01']; S['neck_01'] = neck
    S['Head'][:3, 3] += apply(neck, RP['Head']) - apply(S['Head'], RP['Head'])
    sh = {s: apply(S['clavicle_' + s], RP['upperarm_' + s]) for s in 'lr'}
    g = np.eye(4)
    if seq:
        mid = (sh['l'] + sh['r']) / 2; g[:3, :3] = hp.rot((1, 0, 0), 24 * (1 - low)); g[:3, 3] = [mid[0], mid[1] - .30 - .17 * low, mid[2] - .37 - .03 * low]
    elif wid == 0:
        mid = (sh['l'] + sh['r']) / 2
        g[:3, 3] = [mid[0] + .035, max(sh['l'][1], sh['r'][1]) + .03, mid[2] - .47]
    else:
        g[:3, 3] = sh['r'] + np.array([-.03, .015, -.085] if wid == 4 else [-.055, .055, -.085]) - np.array(BUTT[wid])
    for s in 'lr':
        ps = hp.bomb_hands(HANDS, seq, t)[s] if seq else hp.POSES[wid][s]; h = g @ HANDS.hand(s, ps); sgn = 1 if s == 'r' else -1
        W = apply(h, RP['hand_' + s]); A = sh[s]
        l1 = np.linalg.norm(RP['lowerarm_' + s] - RP['upperarm_' + s]); l2 = np.linalg.norm(RP['hand_' + s] - RP['lowerarm_' + s])
        D = W - A; dist = np.linalg.norm(D); lim = (l1 + l2) * .985
        if dist > lim:  # omuz öne uzanır
            mv = D / dist * (dist - lim); A = A + mv; D = W - A
            c = S['clavicle_' + s]; o = apply(c, RP['clavicle_' + s])
            r = hp.swing(sh[s] - o, A - o); S['clavicle_' + s] = hp.about(o, r) @ c
            A = apply(S['clavicle_' + s], RP['upperarm_' + s]); D = W - A
            if VERB: print('REACH', wid, s, 'eksik %.3f' % (dist - lim))
        dist = min(np.linalg.norm(D), (l1 + l2) * .999); u = D / np.linalg.norm(D)
        pole = np.array([sgn * (.55 if s == 'r' else .35), -1., .1]); pole = hp.nrm(pole - u * (pole @ u))
        ca = (l1 * l1 + dist * dist - l2 * l2) / (2 * l1 * dist); ca = max(-1, min(1, ca))
        E = A + u * l1 * ca + pole * l1 * math.sqrt(1 - ca * ca)
        r0 = RP['lowerarm_' + s] - RP['upperarm_' + s]; Rc = S['clavicle_' + s][:3, :3]
        Ru = hp.swing(Rc @ r0, E - A) @ Rc
        m = np.eye(4); m[:3, :3] = Ru; m[:3, 3] = A - Ru @ RP['upperarm_' + s]; S['upperarm_' + s] = m
        Rh = HANDS.forearm(s, h, E)[:3, :3]
        rl = RP['hand_' + s] - RP['lowerarm_' + s]; Re = hp.swing(Ru @ rl, W - E) @ Ru
        Rl = mixrot(Re, Rh, .55); Rl = hp.swing(Rl @ rl, W - E) @ Rl
        m = np.eye(4); m[:3, :3] = Rl; m[:3, 3] = E - Rl @ RP['lowerarm_' + s]; S['lowerarm_' + s] = m
        S['hand_' + s] = h
    return g

VERB = False
def grip_mat(wid):
    m = np.eye(4); m[1, 3], m[2, 3] = hp.GRIP[wid]; return m

# --- Yürüyüş: hazır koşu animasyonunda kalça her adımda 23 cm zıplıyordu. Adım burada hesaplanır:
# yere basan ayak gövde hızıyla geriye gider (kaymaz), kalça neredeyse sabit kalır, dizler ters kinematikle bükülür.
# v: tasarım hızı (m/sn), T: iki adımın süresi, d: ayağın yerde kaldığı oran, H: ayak kaldırma, th: topuk açısı
GAIT = {
    'walk': dict(v=1.5, T=.92, d=.62, drop=.060, H=.07, fold=14, th=40, st=16, bob=.012, yaw=5, sway=.018, lean=2, front=.45, nar=.62),
    'jog': dict(v=2.7, T=.66, d=.50, drop=.072, H=.13, fold=30, th=48, st=9, bob=.014, yaw=7, sway=.012, lean=6, front=.43, nar=.60),
    'run': dict(v=4.2, T=.56, d=.40, drop=.080, H=.20, fold=42, th=52, st=6, bob=.018, yaw=8, sway=.010, lean=10, front=.43, nar=.55),
    'crouchwalk': dict(v=1.3, T=.80, d=.60, hip=.60, H=.08, fold=10, th=34, st=10, bob=.010, yaw=5, sway=.015, lean=0, front=.52, nar=.95),
}
NF = 16
def foot_path(g, u):
    """u: ayağın evresi (0 yere basış). Döner: parmak kökü z, yükseklik, topuk açısı, parmak bükümü (0..1)."""
    L = g['v'] * g['T'] * g['d']; zf = -L * g['front']; d = g['d']
    if u < d:
        s_ = u / d; th = g['th'] * max(0, (s_ - .5) / .5) ** 1.7
        if s_ < .15: th = -g['st'] * (1 - s_ / .15)
        return zf + L * s_, 0., th, 1. if th > 0 else 0.
    w = (u - d) / (1 - d); z1 = zf + L; m = L / d * (1 - d) * .7
    h00, h10, h01, h11 = 2*w**3-3*w*w+1, w**3-2*w*w+w, -2*w**3+3*w*w, w**3-w*w
    z = h00 * z1 + h10 * m + h01 * zf + h11 * m; k = w * w * (3 - 2 * w)
    y = g['H'] * math.sin(math.pi * w ** .8) ** 1.3 if w > 0 else 0.
    return z, y, g['th'] * (1 - k) - g['st'] * k + g['fold'] * math.sin(math.pi * w) * (1 - w) * 1.6, max(0, 1 - w * 4)

def gait(S, kind, ph):
    """S'nin belden aşağısını hesaplanan adımla değiştirir, üst gövdeyi kalçaya bağlı taşır."""
    g = GAIT[kind]; X = np.array([1., 0, 0]); Y = np.array([0, 1., 0]); Z = np.array([0, 0, 1.])
    old2 = apply(S['spine_02'], RP['spine_02']); base = apply(S['pelvis'], RP['pelvis']); a = 2 * math.pi * ph
    hipy = g.get('hip', RP['pelvis'][1] - g.get('drop', 0)); mid = g['d'] / 2 * 2 * math.pi
    sgn = 1 if kind in ('walk', 'crouchwalk') else -1
    P0 = np.array([g['sway'] * math.cos(a - mid), hipy + sgn * g['bob'] * math.cos(2 * (a - mid)), base[2]])
    Rp = hp.rot(Y, g['yaw'] * math.cos(a)) @ hp.rot(Z, -2 * math.cos(a - mid)) @ hp.rot(X, -g['lean'] * .5)
    pm = np.eye(4); pm[:3, :3] = Rp; pm[:3, 3] = P0 - Rp @ RP['pelvis']; S['pelvis'] = pm
    up = hp.rot(X, -g['lean']) @ S['spine_02'][:3, :3]
    j = apply(pm, RP['spine_01']); m = np.eye(4); m[:3, :3] = mixrot(Rp, up, .5); m[:3, 3] = j - m[:3, :3] @ RP['spine_01']; S['spine_01'] = m
    T_ = np.eye(4); T_[:3, :3] = hp.rot(X, -g['lean']); T_[:3, 3] = apply(m, RP['spine_02']) - T_[:3, :3] @ old2
    for n in UPPER: S[n] = T_ @ S[n]
    for s_, off in (('r', 0.), ('l', .5)):
        z, y, th, bend = foot_path(g, (ph + off) % 1.); an, bl = RP['foot_' + s_], RP['ball_' + s_]
        ball = np.array([bl[0] * g['nar'], bl[1] + y, base[2] - .10 + z]); Rf = hp.rot(X, -th)
        A = apply(pm, RP['thigh_' + s_]); W = ball + Rf @ (an - bl)
        l1 = np.linalg.norm(RP['calf_' + s_] - RP['thigh_' + s_]); l2 = np.linalg.norm(an - RP['calf_' + s_]); D = W - A; dist = np.linalg.norm(D)
        if dist > (l1 + l2) * .995:
            if VERB: print('BACAK', kind, s_, '%.2f' % ph, 'eksik %.3f' % (dist - (l1 + l2) * .995))
            D = D * ((l1 + l2) * .995 / dist); W = A + D; dist = np.linalg.norm(D)
        u_ = D / dist; pole = np.array([.10 if s_ == 'r' else -.10, 0, -1.]); pole = hp.nrm(pole - u_ * (pole @ u_))
        ca = max(-1, min(1, (l1 * l1 + dist * dist - l2 * l2) / (2 * l1 * dist))); E = A + u_ * l1 * ca + pole * l1 * math.sqrt(1 - ca * ca)
        for b, p0, p1, q0, q1 in (('thigh_', 'thigh_', 'calf_', A, E), ('calf_', 'calf_', 'foot_', E, W)):
            Rb = hp.swing(RP[p1 + s_] - RP[p0 + s_], q1 - q0); m = np.eye(4); m[:3, :3] = Rb; m[:3, 3] = q0 - Rb @ RP[p0 + s_]; S[b + s_] = m
        m = np.eye(4); m[:3, :3] = Rf; m[:3, 3] = W - Rf @ an; S['foot_' + s_] = m
        Rb = hp.rot(X, -th * (1 - bend)); m2 = np.eye(4); m2[:3, :3] = Rb; m2[:3, 3] = apply(m, bl) - Rb @ bl; S['ball_' + s_] = m2

def gait_clip(kind, wid):
    base = use_action(act('Crouch_Idle_Loop' if kind == 'crouchwalk' else 'Idle_Loop'), 1)
    up_pose = use_action(act('Pistol_Aim_Neutral'), int(act('Pistol_Aim_Neutral').frame_range[0])); ad.action = None
    for pb in pbs: pb.matrix_basis = up_pose[pb.name] if pb.name in UPPER else base[pb.name]
    bpy.context.view_layer.update()
    S0 = {n: np.array(G @ (A_w @ pbs[n].matrix @ bind_inv[n] @ A_wi) @ Gi) for n in SKIN_BONES}; out = []
    for f in range(NF):
        S = {n: m.copy() for n, m in S0.items()}; gait(S, kind, f / NF); g = hold(S, wid)
        out.append(([S[n] for n in SKIN_BONES], g @ grip_mat(wid)))
    return (out, NF / GAIT[kind]['T'])

def bomb_clip(seq, fps=12.):
    """Çömelmiş, elindeki bombanın tuşlarına basan / kablolarını koparan asker; silah matrisi bombanın yeridir."""
    base = use_action(act('Crouch_Idle_Loop'), 1); ad.action = None
    for pb in pbs: pb.matrix_basis = base[pb.name]
    bpy.context.view_layer.update()
    S0 = {n: np.array(G @ (A_w @ pbs[n].matrix @ bind_inv[n] @ A_wi) @ Gi) for n in SKIN_BONES}; out = []
    for f in range(int(seq['T'] * fps) + 1):
        S = {n: m.copy() for n, m in S0.items()}; g = hold(S, 0, seq, f / fps); out.append(([S[n] for n in SKIN_BONES], g))
    return out, fps

def clip(lower, upper, wid, step=1):
    la = act(lower)
    f0, f1 = int(la.frame_range[0]), int(la.frame_range[1])
    up_pose = use_action(act(upper), int(act(upper).frame_range[0])) if upper else None
    frames = []
    for f in range(f0, f1 if lower.endswith('Loop') else f1 + 1, step):
        low = use_action(la, f)
        ad.action = None
        for pb in pbs:
            pb.matrix_basis = up_pose[pb.name] if up_pose and pb.name in UPPER else low[pb.name]
        bpy.context.view_layer.update()
        S = {n: np.array(G @ (A_w @ pbs[n].matrix @ bind_inv[n] @ A_wi) @ Gi) for n in SKIN_BONES}
        if up_pose:
            g = hold(S, wid)
        else:
            g = S['hand_r'] @ np.linalg.inv(HANDS.hand('r', hp.POSES[wid]['r']))
        frames.append(([S[n] for n in SKIN_BONES], g @ grip_mat(wid)))
    return frames

clips = []
for wid, suf in ((0, ''), (1, '_m'), (2, '_r'), (3, '_g'), (4, '_s')):
    VERB = True
    clips.append(("idle" + suf, clip('Idle_Loop', 'Pistol_Aim_Neutral', wid, 4), 7.5))
    VERB = False
    for kind in ('walk', 'jog', 'run', 'crouchwalk'):
        VERB = wid == 2
        clips.append((kind + suf, *gait_clip(kind, wid)))
    VERB = False
    clips.append(("crouch" + suf, clip('Crouch_Idle_Loop', 'Pistol_Aim_Neutral', wid, 4), 7.5))
clips.append(("death", clip('Death01', None, 2), 30.0))

VERB = True
clips.append(("use_plant", *bomb_clip(hp.PLANT)))
clips.append(("use_defuse", *bomb_clip(hp.DEFUSE)))

with open(out_path, "wb") as f:
    f.write(b"SKN1")
    f.write(struct.pack("<iiii", len(verts), len(SKIN_BONES), len(idx), len(clips)))
    for v in verts:
        f.write(struct.pack("<17f", *v))
    f.write(struct.pack("<%dH" % len(idx), *idx))
    for name, frames, fps in clips:
        nb = name.encode()
        f.write(struct.pack("<i", len(nb)))
        f.write(nb)
        f.write(struct.pack("<if", len(frames), fps))
        for mats, gun in frames:
            for M in mats:
                for r in range(3):
                    f.write(struct.pack("<4f", *M[r]))
        for mats, gun in frames:
            for r in range(3):
                f.write(struct.pack("<4f", *gun[r]))
print("DONE verts", len(verts), "tris", len(idx) // 3, "clips", [(c[0], len(c[1])) for c in clips],
      "face_neg_y", face_neg_y, "height", round(max(v[1] for v in verts), 3))
