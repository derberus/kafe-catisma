# Blender: PM-12 pompalıyı baştan modelleyip dokusunu pişirir (kendi tasarımımız), oyunun .mdl biçiminde yazar.
# Kullanım: blender -b --factory-startup --python build_shotgun.py -- <çıktı klasörü>
# Modelleme doğrudan oyun ekseninde: x sağ, y yukarı, -z namlu (metre).
import bpy, bmesh, sys, os, struct, math, numpy as np
from mathutils import Vector, Matrix
OUT = sys.argv[sys.argv.index('--') + 1]
bpy.ops.wm.read_factory_settings(use_empty=True)
sc = bpy.context.scene; objs = []

def material(name, base, rough, metal, wear, grain=None):
    """base renk, kenar aşınması ve kir; grain: ahşap damarı."""
    m = bpy.data.materials.new(name); m.use_nodes = True; nt = m.node_tree; N = nt.nodes; L = nt.links
    b = next(n for n in N if n.type == 'BSDF_PRINCIPLED'); b.inputs['Roughness'].default_value = rough
    geo = N.new('ShaderNodeNewGeometry'); co = N.new('ShaderNodeTexCoord')
    n1 = N.new('ShaderNodeTexNoise'); n1.inputs['Scale'].default_value = 60; n1.inputs['Detail'].default_value = 8; L.new(co.outputs['Object'], n1.inputs['Vector'])
    col = N.new('ShaderNodeMixRGB'); col.inputs[1].default_value = (*[c * .72 for c in base], 1); col.inputs[2].default_value = (*[min(1, c * 1.3) for c in base], 1)
    L.new(n1.outputs['Fac'], col.inputs[0]); last = col
    if grain:
        mp = N.new('ShaderNodeMapping'); mp.inputs['Scale'].default_value = (55, 55, 5); L.new(co.outputs['Object'], mp.inputs['Vector'])
        w = N.new('ShaderNodeTexNoise'); w.inputs['Scale'].default_value = 1.6; w.inputs['Detail'].default_value = 10; w.inputs['Distortion'].default_value = 1.5; L.new(mp.outputs[0], w.inputs['Vector'])
        r = N.new('ShaderNodeValToRGB'); r.color_ramp.elements[0].position = .32; r.color_ramp.elements[1].position = .68
        r.color_ramp.elements[0].color = (*grain, 1); r.color_ramp.elements[1].color = (*base, 1); L.new(w.outputs['Fac'], r.inputs[0])
        mx = N.new('ShaderNodeMixRGB'); mx.inputs[0].default_value = .85; L.new(col.outputs[0], mx.inputs[1]); L.new(r.outputs[0], mx.inputs[2]); last = mx
    # kenar aşınması: pah verilmiş (bevel) normal ile gerçek normal farkı
    bv = N.new('ShaderNodeBevel'); bv.samples = 8; bv.inputs['Radius'].default_value = .0022
    dt = N.new('ShaderNodeVectorMath'); dt.operation = 'DOT_PRODUCT'; L.new(bv.outputs[0], dt.inputs[0]); L.new(geo.outputs['True Normal'], dt.inputs[1])
    ed = N.new('ShaderNodeMapRange'); ed.inputs['From Min'].default_value = .995; ed.inputs['From Max'].default_value = .90; L.new(dt.outputs['Value'], ed.inputs['Value'])
    n2 = N.new('ShaderNodeTexNoise'); n2.inputs['Scale'].default_value = 130; n2.inputs['Detail'].default_value = 6; L.new(co.outputs['Object'], n2.inputs['Vector'])
    mu = N.new('ShaderNodeMath'); mu.operation = 'MULTIPLY'; L.new(ed.outputs[0], mu.inputs[0]); L.new(n2.outputs['Fac'], mu.inputs[1])
    e = N.new('ShaderNodeMixRGB'); e.inputs[2].default_value = (*wear, 1); L.new(mu.outputs[0], e.inputs[0]); L.new(last.outputs[0], e.inputs[1])
    ao = N.new('ShaderNodeAmbientOcclusion'); ao.inputs['Distance'].default_value = .03; ao.samples = 16
    aom = N.new('ShaderNodeMapRange'); aom.inputs['To Min'].default_value = .25; L.new(ao.outputs['AO'], aom.inputs['Value'])
    f = N.new('ShaderNodeMixRGB'); f.blend_type = 'MULTIPLY'; f.inputs[0].default_value = 1; L.new(e.outputs[0], f.inputs[1]); L.new(aom.outputs[0], f.inputs[2])
    em = N.new('ShaderNodeEmission'); L.new(f.outputs[0], em.inputs[0]); o = next(n for n in N if n.type == 'OUTPUT_MATERIAL'); L.new(em.outputs[0], o.inputs['Surface'])
    return m
STEEL = material('celik', (.050, .053, .060), .4, 1, (.42, .43, .45))
RAIL = material('ray', (.030, .031, .034), .5, 1, (.30, .30, .32))
WOOD = material('ahsap', (.30, .125, .042), .5, 0, (.45, .25, .12), grain=(.105, .036, .012))
RUBB = material('lastik', (.022, .022, .023), .9, 0, (.08, .08, .08))
BRASS = material('pirinc', (.62, .40, .12), .3, 1, (.8, .6, .3))
RED = material('fisek', (.42, .025, .02), .5, 0, (.5, .1, .08))

def finish(o, mat, role, bevel=0., seg=2, smooth=40):
    if bevel:
        b = o.modifiers.new('b', 'BEVEL'); b.width = bevel; b.segments = seg; b.limit_method = 'ANGLE'; b.angle_limit = .6; b.harden_normals = False
    o.data.materials.append(mat); o['role'] = role
    bpy.context.view_layer.objects.active = o; bpy.ops.object.select_all(action='DESELECT'); o.select_set(True)
    for m in list(o.modifiers): bpy.ops.object.modifier_apply(modifier=m.name)
    for p in o.data.polygons: p.use_smooth = True
    o.data.set_sharp_from_angle(angle=math.radians(smooth)); objs.append(o); return o
def new(bm, name):
    me = bpy.data.meshes.new(name); bmesh.ops.recalc_face_normals(bm, faces=bm.faces); bm.to_mesh(me); bm.free()
    o = bpy.data.objects.new(name, me); sc.collection.objects.link(o); return o
def cyl(name, x, y, z0, z1, r, mat, role=0, r2=None, n=24, bevel=0., axis='z', hole=0):
    bm = bmesh.new(); r2 = r if r2 is None else r2; prof = [(r, z0), (r2, z1)]
    a = [[bm.verts.new((x + R * math.cos(t), y + R * math.sin(t), z) if axis == 'z' else (z, y + R * math.cos(t), x + R * math.sin(t))) for t in np.linspace(0, 2 * math.pi, n, False)] for R, z in prof]
    for i in range(n): bm.faces.new((a[0][i], a[0][(i + 1) % n], a[1][(i + 1) % n], a[1][i]))
    if hole:   # içi boş namlu ağzı (z0 ucunda)
        h = [[bm.verts.new((x + hole * math.cos(t), y + hole * math.sin(t), z)) for t in np.linspace(0, 2 * math.pi, n, False)] for z in (z0, z0 + .05)]
        for i in range(n):
            bm.faces.new((a[0][(i + 1) % n], a[0][i], h[0][i], h[0][(i + 1) % n])); bm.faces.new((h[0][(i + 1) % n], h[0][i], h[1][i], h[1][(i + 1) % n]))
        bm.faces.new(h[1])
    else: bm.faces.new(a[0])
    bm.faces.new(a[1]); return finish(new(bm, name), mat, role, bevel)
def loft(name, secs, mat, role=0, n=20, bevel=0., p=3.2):
    """secs: (z, merkez y, yarım genişlik, yarım yükseklik[, x]) yuvarlatılmış dikdörtgen kesitler z boyunca birleşir."""
    bm = bmesh.new(); R = []
    for s in secs:
        z, cy, w, h = s[:4]; cz = s[4] if len(s) > 4 else 0   # cz: kesitin eğimi (y arttıkça z kayması)
        ring = []
        for t in np.linspace(0, 2 * math.pi, n, False) + math.pi / n:
            c, d = math.cos(t), math.sin(t); k = (abs(c) ** p + abs(d) ** p) ** (-1 / p); ring.append(bm.verts.new((w * k * c, cy + h * k * d, z + cz * h * k * d)))
        R.append(ring)
    for a, b in zip(R, R[1:]):
        for i in range(n): bm.faces.new((a[i], a[(i + 1) % n], b[(i + 1) % n], b[i]))
    bm.faces.new(R[0]); bm.faces.new(R[-1]); return finish(new(bm, name), mat, role, bevel, smooth=38)
def box(name, x0, y0, z0, x1, y1, z1, mat, role=0, bevel=.0015, seg=2):
    bm = bmesh.new(); bmesh.ops.create_cube(bm, size=1)
    for v in bm.verts: v.co = Vector(((x0 + x1) / 2 + v.co.x * (x1 - x0), (y0 + y1) / 2 + v.co.y * (y1 - y0), (z0 + z1) / 2 + v.co.z * (z1 - z0)))
    return finish(new(bm, name), mat, role, bevel, seg)
def side(name, pts, w, mat, role=0, bevel=.002, seg=2):
    """Yandan görünüş çokgeni (z, y), x yönünde kalınlık w."""
    bm = bmesh.new(); a = [bm.verts.new((-w / 2, y, z)) for z, y in pts]; b = [bm.verts.new((w / 2, y, z)) for z, y in pts]; n = len(pts)
    for i in range(n): bm.faces.new((a[i], a[(i + 1) % n], b[(i + 1) % n], b[i]))
    bm.faces.new(a); bm.faces.new(b); return finish(new(bm, name), mat, role, bevel, seg)
def cut(o, x0, y0, z0, x1, y1, z1):
    c = box('kes', x0, y0, z0, x1, y1, z1, STEEL, 0, 0); objs.remove(c)
    m = o.modifiers.new('c', 'BOOLEAN'); m.operation = 'DIFFERENCE'; m.object = c; m.solver = 'EXACT'
    bpy.context.view_layer.objects.active = o; bpy.ops.object.modifier_apply(modifier='c'); bpy.data.objects.remove(c)
    for p in o.data.polygons: p.use_smooth = True
    o.data.set_sharp_from_angle(angle=math.radians(38))

# Namlu, şarjör borusu, kelepçe
cyl('namlu', 0, .050, -.545, .0, .0118, STEEL, hole=.0094)
cyl('agiz', 0, .050, -.549, -.520, .0136, STEEL, hole=.0094, bevel=.001)
cyl('boru', 0, .018, -.470, .0, .0125, STEEL)
cyl('kapak', 0, .018, -.492, -.462, .0142, RAIL, bevel=.002, n=14)
box('kelepce', -.0075, .010, -.452, .0075, .058, -.436, RAIL, bevel=.002)
cyl('kelepce2', 0, .050, -.453, -.435, .0152, RAIL, bevel=.001); cyl('kelepce3', 0, .018, -.453, -.435, .0158, RAIL, bevel=.001)
# Isı kalkanı: namlunun üstünde delikli yay
sh = side('kalkan', [(-.420, .0585), (-.420, .0665), (-.045, .0665), (-.045, .0585)], .026, RAIL, bevel=.004, seg=3)
for k in range(9): cut(sh, -.006, .050, -.408 + k * .040, .006, .080, -.386 + k * .040)
# Gövde
gv = side('govde', [(-.022, .004), (-.034, .030), (-.034, .062), (-.022, .076), (.150, .076), (.176, .060), (.176, .016), (.158, .000), (.0, .000)], .040, STEEL, bevel=.005, seg=3)
cut(gv, .012, .036, .012, .030, .062, .088)          # kovan atma yatağı
cut(gv, -.012, -.010, -.005, .012, .008, .070)       # doldurma ağzı
box('mekanizma', .006, .037, .010, .0165, .061, .090, RAIL, 0, .001)
cyl('fisek', .010, .049, .030, .086, .0095, RED, n=14); cyl('fisekdip', .010, .049, .018, .030, .0100, BRASS, n=14)
box('kaldirac', -.010, .003, .0, .010, .006, .066, RAIL, 0, .001)
for z, y in ((.118, .020), (.135, .044), (.0, .052)): cyl('pim', z, y, -.0212, .0212, .0032, RAIL, axis='x', n=12)
# Ray ve halka gez, arpacık
box('ray', -.0095, .075, -.018, .0095, .0815, .150, RAIL, 0, .001)
for k in range(12): box('dis', -.0105, .0805, -.014 + k * .0138, .0105, .0850, -.0068 + k * .0138, RAIL, 0, .0008, 1)
box('gezayak', -.010, .084, .096, .010, .090, .124, RAIL, 0, .0015)
for s in (-1, 1): side('gezkulak', [(.099, .088), (.103, .112), (.115, .112), (.121, .088)], .003, RAIL, bevel=.0008, seg=1).data.transform(Matrix.Translation((s * .0125, 0, 0)))
bm = bmesh.new(); R1, r1, n1, n2 = .0072, .0016, 24, 8; ring = []
for i in range(n1):
    t = 2 * math.pi * i / n1; ring.append([bm.verts.new(((R1 + r1 * math.cos(u)) * math.cos(t), .1035 + (R1 + r1 * math.cos(u)) * math.sin(t), .110 + r1 * 1.6 * math.sin(u))) for u in np.linspace(0, 2 * math.pi, n2, False)])
for i in range(n1):
    for j in range(n2): bm.faces.new((ring[i][j], ring[(i + 1) % n1][j], ring[(i + 1) % n1][(j + 1) % n2], ring[i][(j + 1) % n2]))
finish(new(bm, 'halka'), RAIL, 0)
side('arpacikayak', [(-.528, .060), (-.522, .090), (-.508, .090), (-.492, .060)], .007, RAIL, bevel=.001)
side('arpacik', [(-.520, .088), (-.519, .1035), (-.514, .1035), (-.510, .088)], .0024, RAIL, bevel=.0004, seg=1)
cyl('boncuk', 0, .1015, -.5095, -.5135, .0014, BRASS, n=10)
# Pompa: yivli ahşap kundak (hareketli parça), kolları
secs = [(-.315, .018, .0185, .0185)]
z = -.310
while z < -.128: secs += [(z, .016, .0232, .0232), (z + .0095, .016, .0232, .0232), (z + .0118, .016, .0208, .0208), (z + .0150, .016, .0208, .0208)]; z += .0173
secs += [(-.124, .016, .0232, .0232), (-.112, .018, .0180, .0185)]
loft('pompa', secs, WOOD, 20, n=22, p=2.6)
for s in (-1, 1): box('kol', s * .0165 - .0018, .012, -.120, s * .0165 + .0018, .022, .0, STEEL, 20, .0008, 1)
# Tetik ve korkuluk
side('korkuluk', [(.070, .002), (.070, -.018), (.082, -.030), (.120, -.030), (.142, -.012), (.150, .002), (.144, .002), (.136, -.011), (.118, -.0255), (.084, -.0255), (.0755, -.016), (.0755, .002)], .010, STEEL, bevel=.0012, seg=1)
side('tetik', [(.104, .002), (.101, -.010), (.105, -.0215), (.109, -.0215), (.108, -.010), (.114, .002)], .006, RAIL, bevel=.001, seg=1)
# Tabanca kabzası ve dipçik (tek parça ahşap)
def grip():
    bm = bmesh.new(); R = []; n = 20; p = 2.7
    for y, zc, hw, hz in ((.014, .180, .0165, .032), (-.004, .183, .0160, .027), (-.022, .190, .0165, .0225), (-.050, .199, .0172, .0220), (-.078, .209, .0168, .0215), (-.100, .217, .0172, .0225), (-.108, .220, .0150, .0200)):
        ring = []
        for t in np.linspace(0, 2 * math.pi, n, False) + math.pi / n:
            c, d = math.cos(t), math.sin(t); k = (abs(c) ** p + abs(d) ** p) ** (-1 / p); ring.append(bm.verts.new((hw * k * c, y - .18 * hz * k * d, zc + hz * k * d)))
        R.append(ring)
    for a, b in zip(R, R[1:]):
        for i in range(n): bm.faces.new((a[i], a[(i + 1) % n], b[(i + 1) % n], b[i]))
    bm.faces.new(R[0]); bm.faces.new(R[-1]); return finish(new(bm, 'kabza'), WOOD, 0, smooth=45)
grip()
loft('dipcik', [(.170, .038, .0175, .024), (.200, .036, .0168, .0215), (.240, .030, .0168, .0225), (.300, .018, .0178, .0330), (.360, .006, .0188, .0450), (.420, -.004, .0195, .0555), (.452, -.008, .0195, .0590)], WOOD, 0, n=24, p=2.8)
loft('taban', [(.452, -.008, .0190, .0585), (.456, -.008, .0198, .0600), (.470, -.009, .0198, .0600), (.476, -.009, .0180, .0580)], RUBB, 0, n=24, p=2.8)
cyl('halkakayis', .400, -.052, -.004, .004, .006, RAIL, axis='x', n=12)

# UV + pişirme
bpy.ops.object.select_all(action='DESELECT')
for o in objs:
    a = o.data.attributes.new('rol', 'INT', 'FACE'); a.data.foreach_set('value', [o['role']] * len(o.data.polygons)); o.select_set(True)
bpy.context.view_layer.objects.active = objs[0]; bpy.ops.object.join(); ob = bpy.context.view_layer.objects.active
t = ob.modifiers.new('t', 'TRIANGULATE'); bpy.ops.object.modifier_apply(modifier='t')
ob.data.uv_layers.new(); bpy.ops.object.mode_set(mode='EDIT'); bpy.ops.mesh.select_all(action='SELECT'); bpy.ops.uv.smart_project(angle_limit=1.1, island_margin=.004); bpy.ops.object.mode_set(mode='OBJECT')
img = bpy.data.images.new('pm12', 1024, 1024)
for m in ob.data.materials:
    nd = m.node_tree.nodes.new('ShaderNodeTexImage'); nd.image = img; m.node_tree.nodes.active = nd
sc.render.engine = 'CYCLES'; sc.cycles.samples = 24; sc.cycles.device = 'CPU'; sc.render.bake.margin = 6
bpy.ops.object.bake(type='EMIT')
img.filepath_raw = os.path.join(OUT, 'pm12.jpg'); img.file_format = 'JPEG'; img.save(quality=90)
me = ob.data; me.calc_loop_triangles(); uv = me.uv_layers.active.data; cn = me.corner_normals; rol = me.attributes['rol'].data; parts = {}
for lt in me.loop_triangles:
    L = parts.setdefault(rol[lt.polygon_index].value, [])
    for li in lt.loops: L.append((*me.vertices[me.loops[li].vertex_index].co, *cn[li].vector, uv[li].uv[0], 1 - uv[li].uv[1]))
with open(os.path.join(OUT, 'pm12.mdl'), 'wb') as f:
    f.write(b'MDL1' + struct.pack('<i', len(parts)))
    for k, v in sorted(parts.items()):
        f.write(struct.pack('<ii', k, len(v)))
        for q in v: f.write(struct.pack('<8f', *q))
print('PM12', {k: len(v) // 3 for k, v in parts.items()})
