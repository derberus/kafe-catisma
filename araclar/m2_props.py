# Blender: Poly Haven (CC0) eşyalarını sadeleştirir; build_map2.py için .npz (konum, normal, uv, malzeme) ve doku resimleri yazar. Oyun ekseni, metre.
# Kullanım: blender -b --factory-startup --python m2_props.py -- <ph2> <çıkış>
import bpy, bmesh, sys, os, numpy as np
R, OUT = sys.argv[sys.argv.index('--') + 1:][:2]
# isim: (model, hedef üçgen, nesne adı süzgeci)
J = dict(bariyer=('concrete_road_barrier_02', 260, None), lamba=('street_lamp_01', 700, None), cop=('metal_trash_can', 420, 'can|handle_left|handle_right'), klima=('exterior_aircon_unit', 260, 'unit'), pano=('utility_box_02', 260, None), ortulu=('covered_car', 2600, None),
         varil=('barrel_03', 300, None), sandik=('wooden_crate_02', 260, None), asker=('old_military_crate', 420, '_b'), kepenk=('rollershutter_door', 60, 'door'), merdiven=('modular_fire_escape', 0, None), cali=('shrub_03', 0, None), saksi=('planter_box_02', 320, None), lastik=('old_tyre', 260, None))
for nm, (md, tris, flt) in J.items():
    bpy.ops.wm.read_factory_settings(use_empty=True); bpy.ops.import_scene.gltf(filepath=f'{R}/{md}/{md}.gltf')
    ob = [o for o in bpy.context.scene.objects if o.type == 'MESH']; print('IN', nm, [(o.name, len(o.data.polygons), [round(v, 2) for v in o.dimensions]) for o in ob])
    if flt: ob = [o for o in ob if any(o.name == md[:-len(o.name.rsplit('_', 1)[-1])] or o.name.endswith(s) for s in flt.split('|')) and 'rust' not in o.name] or ob[:1]
    if nm == 'cop':   # kapak ve kulplar takımda ayrı duruyor: gövdenin üstüne taşı
        b = next(o for o in ob if o.name.endswith('can'))
        for o in ob: print('  cop', o.name, [round(v, 2) for v in o.location])
    groups = [[o] for o in ob] if nm in ('merdiven', 'cali') else [ob]
    for gi, g in enumerate(groups):
        bpy.ops.object.select_all(action='DESELECT')
        for o in g: o.select_set(True)
        bpy.context.view_layer.objects.active = g[0]
        if len(g) > 1: bpy.ops.object.join()
        o = bpy.context.view_layer.objects.active; bpy.ops.object.transform_apply(location=nm != 'cali' and nm != 'merdiven', rotation=True, scale=True)
        bm = bmesh.new(); bm.from_mesh(o.data); bmesh.ops.remove_doubles(bm, verts=bm.verts, dist=1e-4)
        for f in bm.faces: f.smooth = True
        bm.to_mesh(o.data); bm.free(); n = sum(len(p.vertices) - 2 for p in o.data.polygons); T = tris or {'cali': 420, 'merdiven': min(420, n)}[nm]
        if n > T: d = o.modifiers.new('d', 'DECIMATE'); d.ratio = T / n; bpy.ops.object.modifier_apply(modifier='d')
        o.data.set_sharp_from_angle(angle=.7); m = o.data; m.calc_loop_triangles(); uv = m.uv_layers.active.data; cn = m.corner_normals; V = []; M = []
        for t in m.loop_triangles:
            for li in t.loops: p = m.vertices[m.loops[li].vertex_index].co; q = cn[li].vector; V.append((p.x, p.z, -p.y, q.x, q.z, -q.y, uv[li].uv[0], 1 - uv[li].uv[1]))
            M.append(t.material_index)
        V = np.array(V, 'f4'); name = nm + (f'_{o.name.replace(md + "_", "")}' if len(groups) > 1 else '')
        mats = [s.material.name if s.material else '' for s in o.material_slots]; np.savez(f'{OUT}/p_{name}.npz', v=V, m=np.array(M), mats=mats)
        print('OUT', name, len(V) // 3, V[:, :3].min(0).round(2), V[:, :3].max(0).round(2), 'uv', V[:, 6:].min(0).round(2), V[:, 6:].max(0).round(2), mats)
    for mt in bpy.data.materials:
        if not mt.use_nodes: continue
        im = [n.image for n in mt.node_tree.nodes if n.type == 'TEX_IMAGE' and n.image]; print('  TEX', mt.name, [(i.name, os.path.basename(i.filepath), tuple(i.size)) for i in im])
