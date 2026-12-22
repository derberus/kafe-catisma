# Blender: GLB araç modelini oyunun .mdl biçimine çevirir (sadeleştirir, gerçek boyuta ölçekler, dokuyu JPEG yazar).
# Kullanım: -- <glb> <isim> <hedef_üçgen> <gerçek_uzunluk_m> <doku_px> <çıkış_klasörü>
# Oyun ekseni: araç z boyunca uzanır, x yana, y yukarı; tabanı y=0, merkezi x=z=0.
import bpy, sys, struct, os, mathutils
a = sys.argv[sys.argv.index('--') + 1:]
glb, name, tris, length, texsize, outdir = a[0], a[1], int(a[2]), float(a[3]), int(a[4]), a[5]
bpy.ops.wm.read_factory_settings(use_empty=True)
bpy.ops.import_scene.gltf(filepath=glb)
objs = [o for o in bpy.context.scene.objects if o.type == 'MESH']
bpy.ops.object.select_all(action='DESELECT')
for o in objs: o.select_set(True)
bpy.context.view_layer.objects.active = objs[0]
if len(objs) > 1: bpy.ops.object.join()
obj = bpy.context.view_layer.objects.active
bpy.ops.object.transform_apply(location=True, rotation=True, scale=True)
# Doku dikişlerindeki çift köşeleri birleştir: yoksa sadeleştirme gövdede çatlak açar
import bmesh
bm = bmesh.new(); bm.from_mesh(obj.data)
bmesh.ops.remove_doubles(bm, verts=bm.verts, dist=1e-4 * max(obj.dimensions))
for f in bm.faces: f.smooth = True
bm.to_mesh(obj.data); bm.free()
cur = sum(len(p.vertices) - 2 for p in obj.data.polygons)
if cur > tris:
    d = obj.modifiers.new('d', 'DECIMATE'); d.ratio = tris / cur
    bpy.ops.object.modifier_apply(modifier='d')
obj.data.set_sharp_from_angle(angle=0.6)
# Büyük düz yüzeylerin normali baskın olsun: kasa ve kapılar lekeli görünmez
w = obj.modifiers.new('w', 'WEIGHTED_NORMAL'); w.mode = 'FACE_AREA_WITH_ANGLE'; w.weight = 80; w.keep_sharp = True
bpy.ops.object.modifier_apply(modifier='w')
me = obj.data
me.calc_loop_triangles()
cn = me.corner_normals
co = [v.co.copy() for v in me.vertices]
mn = mathutils.Vector([min(c[i] for c in co) for i in range(3)])
mx = mathutils.Vector([max(c[i] for c in co) for i in range(3)])
dims = mx - mn
k = length / max(dims.x, dims.y)
along_y = dims.y >= dims.x
cx, cy = (mn.x + mx.x) / 2, (mn.y + mx.y) / 2
def g(v):
    if along_y: return ((v.x - cx) * k, (v.z - mn.z) * k, -(v.y - cy) * k)
    return ((v.y - cy) * k, (v.z - mn.z) * k, (v.x - cx) * k)
def gn(n):
    if along_y: return (n.x, n.z, -n.y)
    return (n.y, n.z, n.x)
uv = me.uv_layers.active.data
vs = []
for lt in me.loop_triangles:
    for li in lt.loops:
        l = me.loops[li]
        n = cn[li].vector
        vs.append(g(me.vertices[l.vertex_index].co) + gn(n) + (uv[li].uv[0], 1.0 - uv[li].uv[1]))
os.makedirs(outdir, exist_ok=True)
with open(os.path.join(outdir, name + '.mdl'), 'wb') as f:
    f.write(b'MDL1'); f.write(struct.pack('<i', 1)); f.write(struct.pack('<ii', 0, len(vs)))
    for v in vs: f.write(struct.pack('<8f', *v))
img = None
for m in me.materials:
    for nd in m.node_tree.nodes:
        if nd.type == 'TEX_IMAGE' and nd.image and any(l.to_socket.name == 'Base Color' for o in nd.outputs for l in o.links):
            img = nd.image
img = img or next(i for i in bpy.data.images if i.size[0] > 0)
img.scale(texsize, texsize)
img.filepath_raw = os.path.join(outdir, name + '.jpg'); img.file_format = 'JPEG'
bpy.context.scene.render.image_settings.quality = 88
img.save(quality=88)
print('CAR', name, 'tris', len(vs) // 3, 'size', tuple(round(x * k, 2) for x in dims))
