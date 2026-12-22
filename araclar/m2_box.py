# Blender: ayrıntılı küçük eşyaları (klima, sandık) 3 yönden pişirir; oyunda 6 yüzlü kutu olarak çizilir. Çıktı: b_<isim>.png (512x512: ön, üst, yan) ve ölçüler
# Kullanım: blender -b --factory-startup --python m2_box.py -- <ph2> <çıkış>
import bpy, sys, math, mathutils, numpy as np
R, OUT = sys.argv[sys.argv.index('--') + 1:][:2]
for nm, md, keep in (('klima', 'exterior_aircon_unit', lambda n: 'rust' not in n), ('asker', 'old_military_crate', lambda n: n.endswith('_a') or n == 'old_military_crate_a'), ('sandikb', 'wooden_crate_02', lambda n: True)):
    if len(sys.argv) and '--yalniz' in sys.argv and nm != sys.argv[-1]: continue
    bpy.ops.wm.read_factory_settings(use_empty=True); bpy.ops.import_scene.gltf(filepath=f'{R}/{md}/{md}.gltf'); sc = bpy.context.scene; P = []
    for o in list(sc.objects):
        if o.type != 'MESH': continue
        print('N', o.name, [round(v, 2) for v in o.location], [round(v, 2) for v in o.dimensions], keep(o.name))
        if not keep(o.name): bpy.data.objects.remove(o); continue
        P += [o.matrix_world @ mathutils.Vector(c) for c in o.bound_box]
    for m in bpy.data.materials:   # ızgara: saydamlık haritası taban renge bağlanmış, koyu boya yap
        if md == 'exterior_aircon_unit' and '02' in m.name: b = next(n for n in m.node_tree.nodes if n.type == 'BSDF_PRINCIPLED'); [m.node_tree.links.remove(l) for l in list(b.inputs['Base Color'].links)]; b.inputs['Base Color'].default_value = (.35, .35, .34, 1)
    lo = mathutils.Vector([min(p[i] for p in P) for i in range(3)]); hi = mathutils.Vector([max(p[i] for p in P) for i in range(3)]); d = hi - lo; c0 = (lo + hi) / 2; ax = 0 if d.x >= d.y else 1
    w = bpy.data.worlds.new('w'); sc.world = w; w.use_nodes = True; w.node_tree.nodes['Background'].inputs[0].default_value = (1, 1, 1, 1); w.node_tree.nodes['Background'].inputs[1].default_value = .85
    sc.render.engine = 'CYCLES'; sc.cycles.samples = 24; sc.cycles.use_denoising = True; sc.cycles.max_bounces = 2; sc.view_settings.view_transform = 'Standard'
    c = bpy.data.cameras.new('c'); cam = bpy.data.objects.new('c', c); sc.collection.objects.link(cam); sc.camera = cam; c.type = 'ORTHO'
    L, S = (d.x, d.y) if ax == 0 else (d.y, d.x)
    for v, dr, rot, wm, hm, W, H in (('on', (0, -1, 0) if ax == 0 else (1, 0, 0), (math.pi / 2, 0, 0 if ax == 0 else math.pi / 2), L, d.z, 512, 256), ('ust', (0, 0, 1), (0, 0, 0 if ax == 0 else math.pi / 2), L, S, 512, 128), ('yan', (1, 0, 0) if ax == 0 else (0, 1, 0), (math.pi / 2, 0, math.pi / 2 if ax == 0 else math.pi), S, d.z, 256, 128)):
        cam.location = c0 + mathutils.Vector(dr) * 5; cam.rotation_euler = rot; k = 512 / max(wm, hm); c.ortho_scale = max(wm, hm); sc.render.resolution_x = max(8, round(wm * k)); sc.render.resolution_y = max(8, round(hm * k)); sc.render.filepath = f'{OUT}/b_{nm}_{v}.png'; bpy.ops.render.render(write_still=True)
    np.save(f'{OUT}/b_{nm}.npy', np.array([L, d.z, S])); print('BOX', nm, L, d.z, S)
