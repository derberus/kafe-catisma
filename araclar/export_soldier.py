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
        c = (0.07, 0.07, 0.07)  # eldiven
    elif dom in ('foot_l', 'foot_r', 'ball_l', 'ball_r') or (dom in ('calf_l', 'calf_r') and v.co.z < 0.2):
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

# Tüfek tutuşu: sol el ters kinematikle (IK) namlu altına gider
ik_target = bpy.data.objects.new("ik_hedef", None)
bpy.context.scene.collection.objects.link(ik_target)
ik = pbs['lowerarm_l'].constraints.new('IK')
ik.target = ik_target
ik.chain_count = 2
ik.influence = 0.0
POLE = float(os.environ.get("POLE", "-90"))
pole_l = bpy.data.objects.new("dirsek_l", None)
bpy.context.scene.collection.objects.link(pole_l)
pole_r = bpy.data.objects.new("dirsek_r", None)
bpy.context.scene.collection.objects.link(pole_r)
ik.pole_target = pole_l
ik.pole_angle = math.radians(float(os.environ.get("POLE_L", "-90")))
ik_target_r = bpy.data.objects.new("ik_hedef_r", None)
bpy.context.scene.collection.objects.link(ik_target_r)
ik_r = pbs['lowerarm_r'].constraints.new('IK')
ik_r.target = ik_target_r
ik_r.chain_count = 2
ik_r.influence = 0.0
ik_r.pole_target = pole_r
ik_r.pole_angle = math.radians(POLE)
PALM_BONE = 'middle_01_r' if 'middle_01_r' in pbs else 'hand_r'

def clip(lower, upper, upper_frame=None, step=1, rifle=False, only_first=False):
    la = act(lower)
    f0, f1 = int(la.frame_range[0]), int(la.frame_range[1])
    ua = act(upper) if upper else None
    up_pose = None
    if ua:
        uf = upper_frame if upper_frame is not None else int(ua.frame_range[0])
        up_pose = use_action(ua, uf)
    frames = []
    loop = lower.endswith('Loop')
    end = f1 if loop else f1 + 1
    if only_first:
        end = f0 + 1
    for f in range(f0, end, step):
        ik.influence = 0.0
        ik_r.influence = 0.0
        low = use_action(la, f)
        ad.action = None
        for pb in pbs:
            if up_pose and pb.name in UPPER:
                pb.matrix_basis = up_pose[pb.name]
            else:
                pb.matrix_basis = low[pb.name]
        bpy.context.view_layer.update()
        # Silah yönü: iki elin ortası ile sağ omuz arası (tabanca duruşundan)
        hr = A_w @ pbs['hand_r'].matrix
        hl = A_w @ pbs['hand_l'].matrix
        pm = A_w @ pbs[PALM_BONE].matrix
        ua_r = A_w @ pbs['upperarm_r'].matrix
        palm = (hr.translation + pm.translation) * 0.5
        hand_p = (hr.translation + hl.translation) * 0.5
        fwd = (hand_p - ua_r.translation)
        fwd.z *= 0.6
        fwd.normalize()
        up = Vector((0, 0, 1))
        right = fwd.cross(up).normalized()
        up = right.cross(fwd).normalized()
        if rifle:
            # Dipçik omuzda: sağ bilek omzun önünde, sol el namlu altında
            sh = ua_r.translation
            sh_l = (A_w @ pbs['upperarm_l'].matrix).translation
            # dirsekler aşağıda ve dışarıda
            pole_r.location = sh + right * 0.35 - up * 0.6 + fwd * 0.1
            pole_l.location = sh_l - right * 0.35 - up * 0.6 + fwd * 0.2
            ik_r.influence = 1.0
            ik_target_r.location = sh + fwd * 0.18 - up * 0.07 - right * 0.08
            bpy.context.view_layer.update()
            hr = A_w @ pbs['hand_r'].matrix
            pm = A_w @ pbs[PALM_BONE].matrix
            palm = (hr.translation + pm.translation) * 0.5
            ik.influence = 1.0
            ik_target.location = palm + fwd * 0.22 - up * 0.03 - right * 0.02
            bpy.context.view_layer.update()
            if only_first:
                for side, shp in (('l', sh_l), ('r', sh)):
                    el = (A_w @ pbs['lowerarm_' + side].matrix).translation - shp
                    wr = (A_w @ pbs['hand_' + side].matrix).translation - shp
                    print("ELBOW", side, "fwd %.2f right %.2f up %.2f" % (el.dot(fwd), el.dot(right), el.dot(up)),
                          "WRIST fwd %.2f right %.2f up %.2f" % (wr.dot(fwd), wr.dot(right), wr.dot(up)))
                tl = ik_target.location - (A_w @ pbs['hand_l'].matrix).translation
                tr = ik_target_r.location - (A_w @ pbs['hand_r'].matrix).translation
                print("MISS l %.3f r %.3f" % (tl.length, tr.length), "upperarm len", arm.data.bones['upperarm_l'].length, "lower", arm.data.bones['lowerarm_l'].length, "shl-shr", (sh_l - sh).dot(right), (sh_l - sh).dot(fwd))
        mats = []
        for n in SKIN_BONES:
            S = A_w @ pbs[n].matrix @ bind_inv[n] @ A_wi
            M = G @ S @ Gi
            mats.append(M)
        # Silah: sağ avucun içinde, -z namlu yönü
        # oyun ekseninde: -z namlu (fwd), y yukarı, x sağ
        Bm = Matrix((
            (right.x, up.x, -fwd.x, palm.x),
            (right.y, up.y, -fwd.y, palm.y),
            (right.z, up.z, -fwd.z, palm.z),
            (0, 0, 0, 1)))
        gun = G @ Bm
        frames.append((mats, gun))
    return frames

clips = [
    ("idle", clip('Idle_Loop', 'Pistol_Aim_Neutral', step=2), 15.0),
    ("walk", clip('Walk_Loop', 'Pistol_Aim_Neutral'), 30.0),
    ("run", clip('Jog_Fwd_Loop', 'Pistol_Aim_Neutral'), 30.0),
    ("crouch", clip('Crouch_Idle_Loop', 'Pistol_Aim_Neutral', step=2), 15.0),
    ("crouchwalk", clip('Crouch_Fwd_Loop', 'Pistol_Aim_Neutral'), 30.0),
    ("idle_r", clip('Idle_Loop', 'Pistol_Aim_Neutral', step=2, rifle=True), 15.0),
    ("walk_r", clip('Walk_Loop', 'Pistol_Aim_Neutral', rifle=True), 30.0),
    ("run_r", clip('Jog_Fwd_Loop', 'Pistol_Aim_Neutral', rifle=True), 30.0),
    ("crouch_r", clip('Crouch_Idle_Loop', 'Pistol_Aim_Neutral', step=2, rifle=True), 15.0),
    ("crouchwalk_r", clip('Crouch_Fwd_Loop', 'Pistol_Aim_Neutral', rifle=True), 30.0),
    ("fp_p", clip('Idle_Loop', 'Pistol_Aim_Neutral', only_first=True), 1.0),
    ("fp_r", clip('Idle_Loop', 'Pistol_Aim_Neutral', only_first=True, rifle=True), 1.0),
    ("death", clip('Death01', None), 30.0),
]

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
