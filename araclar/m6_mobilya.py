# Blender: ev mobilyalarını (Poly Haven, CC0; kaynaklar/ph6) sadeleştirir -> q_<ad>.npz. map6_yerlesim.py kullanır.
# Kullanım: blender -b --factory-startup --python m6_mobilya.py -- <ph6> <çıkış> <ad> <model> <üçgen>
import bpy, bmesh, sys, numpy as np
R, OUT, nm, md, T = sys.argv[sys.argv.index('--') + 1:][:5]; T = int(T)
bpy.ops.wm.read_factory_settings(use_empty=True); bpy.ops.import_scene.gltf(filepath=f'{R}/{md}/{md}.gltf'); ob = [o for o in bpy.context.scene.objects if o.type == 'MESH']; bpy.ops.object.select_all(action='DESELECT')
for o in ob: o.data = o.data.copy(); o.select_set(True)
bpy.context.view_layer.objects.active = ob[0]
if len(ob) > 1: bpy.ops.object.join()
o = bpy.context.view_layer.objects.active; bpy.ops.object.parent_clear(type='CLEAR_KEEP_TRANSFORM'); bpy.ops.object.transform_apply(location=True, rotation=True, scale=True)
mats = [s.material.name for s in o.material_slots]; bm = bmesh.new(); bm.from_mesh(o.data); bmesh.ops.delete(bm, geom=[f for f in bm.faces if 'glass' in mats[f.material_index].lower()], context='FACES'); bmesh.ops.remove_doubles(bm, verts=bm.verts, dist=1e-4)
for f in bm.faces: f.smooth = True
bm.to_mesh(o.data); bm.free(); n = sum(len(p.vertices) - 2 for p in o.data.polygons)
if n > T: d = o.modifiers.new('d', 'DECIMATE'); d.ratio = T / n; bpy.ops.object.modifier_apply(modifier='d')
o.data.set_sharp_from_angle(angle=.7); m = o.data; m.calc_loop_triangles(); uv = m.uv_layers.active.data; cn = m.corner_normals; V = []
for t in m.loop_triangles:
    for li in t.loops: p = m.vertices[m.loops[li].vertex_index].co; q = cn[li].vector; V.append((p.x, p.z, -p.y, q.x, q.z, -q.y, uv[li].uv[0], 1 - uv[li].uv[1]))
V = np.array(V, 'f4'); np.savez(f'{OUT}/q_{nm}.npz', v=V); print('OUT', nm, n, '->', len(V) // 3, V[:, :3].min(0).round(2), V[:, :3].max(0).round(2), mats)
