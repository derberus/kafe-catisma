# Blender ile çalışır: silah FBX'ini küçültüp oyunun okuyacağı basit ikili biçime çevirir.
# Kullanım: blender -b --factory-startup --python export_weapon.py -- <fbx> <renk.png> <ao.png|-> <çıktı_adı> <üçgen_hedefi> <doku_boyu> <çıktı_klasörü>
#
# Çıktı (<ad>.mdl, little endian):
#   "MDL1", int parça_sayısı; her parça: int malzeme (birler: 0 doku, 1 pirinç mermi; onlar: 0 gövde,
#   1 şarjör, 2 kurma kolu / sürgü), int köşe_sayısı,
#   köşe başına 8 float: x y z nx ny nz u v  (oyun ekseni: x sağ, y yukarı, -z namlu yönü; metre)
# ve <ad>.jpg doku (renk x ortam kapatma).
import bpy, bmesh, sys, struct, os
from mathutils import Vector, Matrix

a = sys.argv[sys.argv.index("--") + 1:]
fbx, col_png, ao_png, name, target, texsize, outdir = a[0], a[1], a[2], a[3], int(a[4]), int(a[5]), a[6]

bpy.ops.wm.read_factory_settings(use_empty=True)
bpy.ops.import_scene.fbx(filepath=fbx)
meshes = [o for o in bpy.data.objects if o.type == 'MESH']

# Tüm parçaları dünya koordinatında tek bir nesnede birleştir
for o in meshes:
    for m in o.modifiers:
        if m.type == 'ARMATURE':
            o.modifiers.remove(m)
bpy.ops.object.select_all(action='DESELECT')
for o in meshes:
    o.select_set(True)
    o.parent = None
bpy.context.view_layer.objects.active = meshes[0]
bpy.ops.object.transform_apply(location=True, rotation=True, scale=True)
if len(meshes) > 1:
    bpy.ops.object.join()
obj = bpy.context.view_layer.objects.active
for o in list(bpy.data.objects):
    if o != obj:
        bpy.data.objects.remove(o)

me = obj.data
tris = sum(len(p.vertices) - 2 for p in me.polygons)
if tris > target:
    d = obj.modifiers.new("dec", 'DECIMATE')
    d.ratio = target / tris
    d.use_collapse_triangulate = True
    bpy.ops.object.modifier_apply(modifier="dec")
tri = obj.modifiers.new("tri", 'TRIANGULATE')
bpy.ops.object.modifier_apply(modifier="tri")
me = obj.data
me.calc_loop_triangles()

# Eksenler: en uzun eksen namlu boyu. Namlu ucu: kesitin en ince olduğu uç.
co = [v.co.copy() for v in me.vertices]
mn = Vector((min(c[i] for c in co) for i in range(3)))
mx = Vector((max(c[i] for c in co) for i in range(3)))
dims = mx - mn
long_ax = max(range(3), key=lambda i: dims[i])
up_ax = 2 if long_ax != 2 else 1
side_ax = [i for i in range(3) if i not in (long_ax, up_ax)][0]

def thickness(end):
    # uca yakın %8'lik dilimdeki köşelerin yukarı eksen yüksekliği
    lo = mn[long_ax] + (0.0 if end < 0 else 0.92) * dims[long_ax]
    hi = lo + 0.08 * dims[long_ax]
    ys = [c[up_ax] for c in co if lo <= c[long_ax] <= hi]
    return (max(ys) - min(ys)) if ys else 1e9

muzzle_sign = 1.0 if thickness(1) < thickness(-1) else -1.0
if len(a) > 7 and a[7] in ('+', '-'):
    muzzle_sign = 1.0 if a[7] == '+' else -1.0
center = (mn + mx) / 2

def to_game(v):
    # oyun: -z namlu yönü, y yukarı, x sağ
    z = -(v[long_ax] - center[long_ax]) * muzzle_sign
    y = v[up_ax] - center[up_ax]
    x = (v[side_ax] - center[side_ax]) * muzzle_sign
    return (x, y, z)

# Hareketli parçalar: silahın kemik grupları (şarjör, sürgü/kurma kolu)
MAG = {'MAGAZINE', 'MAGASINE', 'BULLET', 'BULLET_01', 'BULLET_02', 'BULLET_03'}
BOLT = {'SLIDE', 'BOLT', 'BOLT_02', 'OPERATING_HANDLE'}
gname = {g.index: g.name.upper() for g in obj.vertex_groups}
def vrole(vi):
    best, bw = None, 0.5
    for g in me.vertices[vi].groups:
        if g.weight > bw:
            best, bw = gname.get(g.group), g.weight
    if best in MAG:
        return 1
    if best in BOLT:
        return 2
    return 0
slide_y = float(a[8]) if len(a) > 8 and a[8] != '-' else None
# Kemiksiz modellerde hareketli parçalar yerinden ayrılır: "rol:z0:z1:y0:y1" (üçgenin tamamı kutunun içindeyse)
kutular = [tuple(map(float, q.split(':'))) for q in a[9:] if not q.startswith('metal=')]
metal_png = next((q[6:] for q in a[9:] if q.startswith('metal=')), None)
uv = me.uv_layers.active.data if me.uv_layers.active else None
parts = {}
for lt in me.loop_triangles:
    mat_name = me.materials[lt.material_index].name if me.materials and lt.material_index < len(me.materials) else ''
    m = 1 if 'BULLET' in mat_name.upper() else 0
    roles = [vrole(v) for v in lt.vertices]
    role = max(set(roles), key=roles.count)
    if slide_y is not None:
        cy = sum(to_game(me.vertices[v].co)[1] for v in lt.vertices) / 3
        role = 2 if cy > slide_y else 0
    for q in kutular:
        if all(q[1] <= p[2] <= q[2] and q[3] <= p[1] <= q[4] for p in (to_game(me.vertices[v].co) for v in lt.vertices)):
            role = int(q[0])
    m += 10 * role
    flat = not lt.use_smooth
    for li in lt.loops:
        l = me.loops[li]
        p = to_game(me.vertices[l.vertex_index].co)
        n = lt.normal if flat else l.normal
        nn = (n[side_ax] * muzzle_sign, n[up_ax], -n[long_ax] * muzzle_sign)
        u = (uv[li].uv[0], 1.0 - uv[li].uv[1]) if uv else (0.0, 0.0)
        parts.setdefault(m, []).append(p + nn + u)

os.makedirs(outdir, exist_ok=True)
with open(os.path.join(outdir, name + ".mdl"), "wb") as f:
    f.write(b"MDL1")
    f.write(struct.pack("<i", len(parts)))
    for m, vs in sorted(parts.items()):
        f.write(struct.pack("<ii", m, len(vs)))
        for v in vs:
            f.write(struct.pack("<8f", *v))

# Doku: renk x ortam kapatma, küçültülüp JPEG
img = bpy.data.images.load(col_png)
img.scale(texsize, texsize)
px = list(img.pixels[:])
if ao_png != '-':
    ao = bpy.data.images.load(ao_png)
    ao.scale(texsize, texsize)
    ap = ao.pixels[:]
    for i in range(0, len(px), 4):
        k = 0.35 + 0.65 * ap[i]
        px[i] *= k; px[i + 1] *= k; px[i + 2] *= k
# Metal yerlerin rengi parlak çelik verilmiştir; oyunda yansıma olmadığından koyu çeliğe çekilir
mp = None
if metal_png:
    mi = bpy.data.images.load(metal_png); mi.colorspace_settings.name = 'Non-Color'; mi.scale(texsize, texsize); mp = mi.pixels[:]
for i in range(0, len(px), 4):
    l = (px[i] + px[i + 1] + px[i + 2]) / 3
    if l > .22 and max(px[i:i + 3]) - min(px[i:i + 3]) < .10 and (mp is None or mp[i] > .3):
        k = (.22 + (l - .22) * .25) / l; px[i] *= k; px[i + 1] *= k; px[i + 2] *= k
img.pixels[:] = px
img.filepath_raw = os.path.join(outdir, name + ".jpg")
img.file_format = 'JPEG'
img.save(quality=88)
print("ROLES", {k: len(v) // 3 for k, v in parts.items()})
print("DONE", name, "tris", sum(len(v) for v in parts.values()) // 3, "len_m", round(dims[long_ax], 3),
      "height_m", round(dims[up_ax], 3), "muzzle", muzzle_sign, "axes", long_ax, up_ax, side_ax)
