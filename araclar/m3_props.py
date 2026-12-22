# Blender: Poly Haven (CC0) iç mekân, şantiye ve depo eşyalarını sadeleştirir (.npz) ve istiflenecek kutuları üç yönden pişirir (k_*.png). esya2.py kullanır.
# Kullanım: blender -b --factory-startup --python m3_props.py -- <ph3> <çıkış>
import bpy, bmesh, sys, math, mathutils, numpy as np
R, OUT = sys.argv[sys.argv.index('--') + 1:][:2]
J = dict(kanepe=('sofa_02', 1500), berjer=('modern_arm_chair_01', 1000), sehpa=('modern_coffee_table_01', 260), bitki=('potted_plant_02', 2600), koli=('cardboard_box_01', 260), cimento=('cement_bag', 110), elarabasi=('hand_truck', 1000), jenerator=('portable_generator', 1700),
         saat=('wall_clock', 260), torba=('trashbag', 420), kaygan=('WetFloorSign_01', 90), tup=('propane_tank', 420), alet=('metal_tool_chest', 900), kamera=('security_camera_01', 420), sigorta=('power_box_01', 300), raf3=('worn_metal_rack', 600),
         konsol=('modern_wooden_cabinet', 700), tabure=('bar_chair_round_01', 600), merdiven3=('wooden_ladder', 500), dart=('dartboard', 260), bahce=('outdoor_table_chair_set_01', 1500), cekmece=('drawer_cabinet', 900), sarkit=('caged_hanging_light', 700), tezgah=('tool_cart', 1100), kap=('industrial_pastic_container', 620))
def load(md):
    bpy.ops.wm.read_factory_settings(use_empty=True); bpy.ops.import_scene.gltf(filepath=f'{R}/{md}/{md}.gltf'); return [o for o in bpy.context.scene.objects if o.type == 'MESH']
for nm, (md, T) in J.items():
    ob = load(md); bpy.ops.object.select_all(action='DESELECT')
    for o in ob: o.data = o.data.copy(); o.select_set(True)
    bpy.context.view_layer.objects.active = ob[0]
    if len(ob) > 1: bpy.ops.object.join()
    o = bpy.context.view_layer.objects.active; bpy.ops.object.transform_apply(location=True, rotation=True, scale=True)
    mats = [s.material.name for s in o.material_slots]; bm = bmesh.new(); bm.from_mesh(o.data); bmesh.ops.delete(bm, geom=[f for f in bm.faces if 'glass' in mats[f.material_index]], context='FACES'); bmesh.ops.remove_doubles(bm, verts=bm.verts, dist=1e-4)
    for f in bm.faces: f.smooth = True
    bm.to_mesh(o.data); bm.free(); n = sum(len(p.vertices) - 2 for p in o.data.polygons)
    if n > T: d = o.modifiers.new('d', 'DECIMATE'); d.ratio = T / n; bpy.ops.object.modifier_apply(modifier='d')
    o.data.set_sharp_from_angle(angle=.7); m = o.data; m.calc_loop_triangles(); uv = m.uv_layers.active.data; cn = m.corner_normals; V = []; M = []
    for t in m.loop_triangles:
        for li in t.loops: p = m.vertices[m.loops[li].vertex_index].co; q = cn[li].vector; V.append((p.x, p.z, -p.y, q.x, q.z, -q.y, uv[li].uv[0], 1 - uv[li].uv[1]))
        M.append(t.material_index)
    V = np.array(V, 'f4'); np.savez(f'{OUT}/q_{nm}.npz', v=V, m=np.array(M), mats=mats); print('OUT', nm, n, '->', len(M), V[:, :3].min(0).round(2), V[:, :3].max(0).round(2), 'uv', V[:, 6:].min(0).round(2), V[:, 6:].max(0).round(2), mats)
for nm, md in (('koli', 'cardboard_box_01'), ('kasa1', 'plastic_crate_01'), ('kasa2', 'plastic_crate_02'), ('kap', 'industrial_pastic_container')):
    ob = load(md); sc = bpy.context.scene; P = [o.matrix_world @ mathutils.Vector(c) for o in ob for c in o.bound_box]; lo = mathutils.Vector([min(p[i] for p in P) for i in range(3)]); hi = mathutils.Vector([max(p[i] for p in P) for i in range(3)]); d = hi - lo; c0 = (lo + hi) / 2
    w = bpy.data.worlds.new('w'); sc.world = w; w.use_nodes = True; w.node_tree.nodes['Background'].inputs[0].default_value = (1, 1, 1, 1); w.node_tree.nodes['Background'].inputs[1].default_value = .85
    sc.render.engine = 'CYCLES'; sc.cycles.samples = 24; sc.cycles.use_denoising = True; sc.cycles.max_bounces = 2; sc.view_settings.view_transform = 'Standard'; sc.render.film_transparent = True
    c = bpy.data.cameras.new('c'); cam = bpy.data.objects.new('c', c); sc.collection.objects.link(cam); sc.camera = cam; c.type = 'ORTHO'
    for v, dr, rot, wm, hm in (('on', (0, -1, 0), (math.pi / 2, 0, 0), d.x, d.z), ('ust', (0, 0, 1), (0, 0, 0), d.x, d.y), ('yan', (1, 0, 0), (math.pi / 2, 0, math.pi / 2), d.y, d.z)):
        cam.location = c0 + mathutils.Vector(dr) * 5; cam.rotation_euler = rot; k = 256 / max(wm, hm); c.ortho_scale = max(wm, hm); sc.render.resolution_x = round(wm * k); sc.render.resolution_y = round(hm * k); sc.render.filepath = f'{OUT}/k_{nm}_{v}.png'; bpy.ops.render.render(write_still=True)
    np.save(f'{OUT}/k_{nm}.npy', np.array([d.x, d.z, d.y])); print('BOX', nm, d.x, d.z, d.y)
