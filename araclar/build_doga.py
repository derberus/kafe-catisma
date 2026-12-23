# Zehirli Ada'nın doğası: Poly Haven (CC0) taramalarından hafif oyun parçaları. Blender ile çalışır:
#   blender -b --factory-startup -P araclar/build_doga.py -- <kaynaklar/ph5> <çıktı> <iş>
# iş: cam | camdal | agac0..agac3 | cali | ot  -> saydam kart resimleri (png + ölçüsü json); kaya0, kaya2..kaya7 (1 açık yüzeyli, bozuk çıkıyor) -> az üçgenli kaya + ayrıntısı pişirilmiş resim
import bpy, sys, os, json, math, random, numpy as np
from mathutils import Vector
PH, OUT, IS = sys.argv[-3:]; os.makedirs(OUT, exist_ok=True)
bpy.ops.wm.read_factory_settings(use_empty=True); S = bpy.context.scene; S.render.engine = 'CYCLES'; S.cycles.device = 'CPU'; S.cycles.samples = 40; S.cycles.use_denoising = False
S.cycles.transparent_max_bounces = 24; S.cycles.max_bounces = 4; S.render.film_transparent = True; S.view_settings.view_transform = 'Standard'; S.render.threads_mode = 'FIXED'; S.render.threads = 2
W = bpy.data.worlds.new('w'); S.world = W; W.use_nodes = True; W.node_tree.nodes['Background'].inputs[0].default_value = (1, 1, 1, 1); W.node_tree.nodes['Background'].inputs[1].default_value = .8

def yukle(n, alfa=None):
    """gltf'i açar; saydamlığı ayrı resimde duran malzemelere bağlar (alfa: malzeme adındaki parça -> dosya)."""
    bpy.ops.import_scene.gltf(filepath=f'{PH}/{n}/{n}.gltf'); O = [o for o in bpy.context.selected_objects if o.type == 'MESH']
    for m in {m for o in O for m in o.data.materials}:
        p = next(q for q in m.node_tree.nodes if q.type == 'BSDF_PRINCIPLED')
        for l in list(p.inputs['Metallic'].links): m.node_tree.links.remove(l)
        p.inputs['Metallic'].default_value = 0; p.inputs['Specular IOR Level'].default_value = .1
        for k, f in (alfa or {}).items():
            if k in m.name:
                for l in list(p.inputs['Alpha'].links): m.node_tree.links.remove(l)
                t = m.node_tree.nodes.new('ShaderNodeTexImage'); t.image = bpy.data.images.load(f'{PH}/{n}/{f}'); t.image.colorspace_settings.name = 'Non-Color'; m.node_tree.links.new(t.outputs['Color'], p.inputs['Alpha'])
    return {o.name: o for o in O}
def goster(L):
    for o in S.objects:
        if o.type == 'MESH': o.hide_render = o not in L
def sinir(L):
    P = np.array([o.matrix_world @ v.co for o in L for v in o.data.vertices]); return P.min(0), P.max(0)
def cek(ad, L, w, h, tabanda=True, kirp=None, pay=.02, gunes=1.6):
    """Yandan (−y'den) dik izdüşümle kart çeker; ölçüsü metre olarak yazılır."""
    goster(L); bpy.context.view_layer.update(); a, b = kirp or sinir(L); cw, ch = (b[0] - a[0]) * (1 + pay), (b[2] - a[2]) * (1 + pay); k = max(cw / w, ch / h); cx = (a[0] + b[0]) / 2; cz = a[2] + h * k / 2 if tabanda else (a[2] + b[2]) / 2
    c = bpy.data.cameras.new('c'); c.type = 'ORTHO'; c.ortho_scale = k * max(w, h); c.clip_end = 100; co = bpy.data.objects.new('c', c); S.collection.objects.link(co); co.location = (cx, -30, cz); co.rotation_euler = (math.pi / 2, 0, 0); S.camera = co
    s = bpy.data.lights.new('s', 'SUN'); s.energy = gunes; s.angle = .9; so = bpy.data.objects.new('s', s); S.collection.objects.link(so); so.rotation_euler = (.55, .25, 0)
    S.render.resolution_x, S.render.resolution_y = w, h; S.render.filepath = f'{OUT}/{ad}.png'; S.render.image_settings.color_mode = 'RGBA'; bpy.ops.render.render(write_still=True); json.dump([float(w * k), float(h * k)], open(f'{OUT}/{ad}.json', 'w')); bpy.data.objects.remove(co); bpy.data.objects.remove(so); print('## cekildi', ad, round(w * k, 2), round(h * k, 2))

if IS in ('cam', 'camdal'):
    O = yukle('fir_sapling', {'twigs': 'alpha_twigs_alpha.png'}); a, b, c = (O['fir_sapling_' + q] for q in 'abc')
    def grup(L):   # (fidan, dönüş, boy, kayma): aynı gövdede birkaç fidan, sık dallı ağaç olur
        R = []
        for o, d, k, z in L: q = bpy.data.objects.new('g', o.data); S.collection.objects.link(q); q.rotation_mode = 'XYZ'; q.rotation_euler = (0, 0, math.radians(d)); q.scale = (k * 1.05, k * 1.05, k); q.location = (0, 0, z); R.append(q)
        return R
    if IS == 'cam': cek('cam0', grup([(a, 0, 1, 0), (a, 75, .97, .03), (a, 150, .94, .06), (b, 30, 1.2, .1), (b, 200, 1.1, .02), (c, 110, 1.3, .12), (a, 250, .8, 0)]), 512, 768); cek('cam1', grup([(b, 0, 1.36, 0), (a, 210, 1, 0), (b, 100, 1.3, .05), (a, 300, .92, .1), (c, 20, 1.5, .1), (b, 240, 1., 0), (c, 160, 1.1, .02)]), 512, 768)
    S.cycles.samples = 20
    for i, L in enumerate(() if IS == 'cam' else ([(c, 0, 1.2, 0), (b, 120, .9, .02), (c, 200, 1., .05)], [(b, 0, .95, 0), (c, 80, 1.15, .03), (b, 170, .85, .05)])):
        G = grup(L); e = bpy.data.objects.new('e', None); S.collection.objects.link(e)
        for q in G: q.parent = e
        e.rotation_euler = (0, math.pi / 2, 0); bpy.context.view_layer.update(); cek(f'camdal{i}', G, 512, 384, False)   # yana yatmış fidan: tek bir çam dalı gibi
elif IS.startswith('agac'):
    i = int(IS[4]); O = yukle('island_tree_02', {'leaves': 'alpha_leaves_alpha.png'}); o = next(iter(O.values())); me = o.data; n = len(me.vertices); co = np.empty(n * 3); me.vertices.foreach_get('co', co); co = co.reshape(-1, 3)
    np_ = len(me.polygons); mi = np.empty(np_, int); me.polygons.foreach_get('material_index', mi); lt = np.empty(np_, int); me.polygons.foreach_get('loop_start', lt); lv = np.empty(len(me.loops), int); me.loops.foreach_get('vertex_index', lv); yap = next(k for k, m in enumerate(me.materials) if 'leaves' in m.name); LP = co[lv[lt[mi == yap]]]
    R = .62; rn = np.random.default_rng(5); H = np.histogramdd(LP, bins=[np.arange(LP[:, k].min(), LP[:, k].max() + .35, .35) for k in range(3)]); I = np.argsort(-H[0].ravel()); C = []
    for q in I:   # en sık yapraklı, birbirinden uzak dört öbek
        u = np.unravel_index(q, H[0].shape); p = np.array([H[1][k][u[k]] + .175 for k in range(3)])
        if all(np.linalg.norm(p - r) > .9 for r in C): C.append(p)
        if len(C) == 4: break
    c = C[i]; pay = 1 + .18 * np.sin(np.arctan2(co[:, 2] - c[2], co[:, 0] - c[0]) * 5 + i); uz = np.linalg.norm((co - c) / (1.25, 1.25, 1.), axis=1); sil = uz > R * pay; go = np.zeros(n, bool); gm = next(k for k, m in enumerate(me.materials) if 'leaves' not in m.name and 'branches' not in m.name); go[lv[np.repeat(mi == gm, np.diff(np.append(lt, len(lv))))]] = True; sil |= go; S.cycles.samples = 24
    # bir yüzün tek köşesi bile dışarıdaysa yaprak yarım kalmasın: yaprak öbeği küçük olduğundan yüz merkezine bakılır
    import bmesh; bm = bmesh.new(); bm.from_mesh(me); bm.verts.ensure_lookup_table(); bmesh.ops.delete(bm, geom=[v for v in bm.verts if sil[v.index]], context='VERTS'); bm.to_mesh(me); bm.free(); cek(f'agac{i}', [o], 512, 512, False)
elif IS == 'cali':
    O = yukle('shrub_02', {'shrub_02': 'alpha_Alpha.png'}); [cek(f'cali{i}', [O['shrub_02_' + q]], 512, 384) for i, q in enumerate('abc')]
    O = yukle('fern_02', {'fern_02': 'alpha_Alpha.png'}); [cek(f'egrelti{i}', [O['fern_02_' + q]], 512, 256) for i, q in enumerate('bc')]
elif IS == 'ot':
    A = yukle('grass_medium_01', {'grass_medium_01': 'alpha_Alpha.png'}); B = yukle('grass_medium_02', {'grass_medium_02': 'alpha_Alpha.png'}); rn = random.Random(4)
    KUR = [([k for k in A if 'large' in k or 'mid' in k], 20, .85), ([k for k in A if 'mid' in k or 'tall' in k], 26, .85), ([k for k in B], 12, .9), ([k for k in A if 'large' in k or 'tall' in k] + [k for k in B if k[-1] in 'cd'], 22, .85), ([k for k in A if 'tall' in k], 34, .8)]
    for i, (ad, n, g) in enumerate(KUR):
        L = []
        for j in range(n):
            s = (A | B)[rn.choice(ad)]; o = bpy.data.objects.new(f'k{i}_{j}', s.data); S.collection.objects.link(o); x = (j + .5) / n * 2 - 1; o.location = (x * g * .5, rn.uniform(-.12, .12), -.012); q = (1.25 - .55 * abs(x) ** 2) * rn.uniform(.75, 1.25); o.scale = (q, q, q); o.rotation_euler = (0, 0, rn.uniform(0, 6.28)); L.append(o)
        cek(f'ot{i}', L, 512, 256, True, gunes=1.2)
elif IS.startswith('kaya'):
    i = int(IS[4:]); n, ad = [('boulder_01', 'boulder_01'), ('namaqualand_boulder_02', 'boulder_02'), ('namaqualand_boulder_05', 'namaqualand_boulder_05')][i] if i < 3 else ('rock_moss_set_01', 'rock_moss_set_01_rock0%d' % (1, 2, 4, 5, 6)[i - 3])
    O = yukle(n); hi = O[ad]; goster([hi]); hi.location = (0, 0, 0); bpy.ops.object.select_all(action='DESELECT')
    for q in O.values():
        if q is not hi: bpy.data.objects.remove(q)
    hi.select_set(True); bpy.context.view_layer.objects.active = hi; bpy.ops.object.transform_apply(location=True, rotation=True, scale=True); a, b = sinir([hi]); hi.data.transform(__import__('mathutils').Matrix.Translation((-(a[0] + b[0]) / 2, -(a[1] + b[1]) / 2, -a[2])))
    lo = hi.copy(); lo.data = hi.data.copy(); S.collection.objects.link(lo); bpy.ops.object.select_all(action='DESELECT'); lo.select_set(True); bpy.context.view_layer.objects.active = lo
    r = lo.modifiers.new('r', 'REMESH'); r.mode = 'VOXEL'; r.voxel_size = max(b - a) / 60; bpy.ops.object.modifier_apply(modifier='r')
    def az(o, k): m = o.modifiers.new('d', 'DECIMATE'); m.ratio = k / max(1, sum(len(p.vertices) - 2 for p in o.data.polygons)); bpy.ops.object.modifier_apply(modifier='d')
    az(lo, 420); lo.data.materials.clear(); bpy.ops.object.shade_smooth(); [lo.data.uv_layers.remove(u) for u in list(lo.data.uv_layers)]; lo.data.uv_layers.new(name='u'); bpy.ops.object.mode_set(mode='EDIT'); bpy.ops.mesh.select_all(action='SELECT'); bpy.ops.uv.smart_project(angle_limit=1.25, island_margin=.012); bpy.ops.object.mode_set(mode='OBJECT')
    im = bpy.data.images.new('b', 512, 512); m = bpy.data.materials.new('m'); m.use_nodes = True; t = m.node_tree.nodes.new('ShaderNodeTexImage'); t.image = im; m.node_tree.nodes.active = t; lo.data.materials.append(m); hi.select_set(True); lo.select_set(True); bpy.context.view_layer.objects.active = lo
    s = bpy.data.lights.new('s', 'SUN'); s.energy = 1.; s.angle = 1.2; so = bpy.data.objects.new('s', s); S.collection.objects.link(so); so.rotation_euler = (.5, .2, 0)   # tepeden yumuşak ışık: çatlaklar koyu kalır
    S.cycles.samples = 24; e = float(max(b - a)); S.render.bake.use_pass_direct = S.render.bake.use_pass_indirect = True; lo.hide_render = False; bpy.ops.object.bake(type='COMBINED', use_selected_to_active=True, cage_extrusion=e * .04, max_ray_distance=e * .10, margin=8); im.filepath_raw = f'{OUT}/{IS}.png'; im.file_format = 'PNG'; im.save(); hi.select_set(False); R = {}
    for k in range(3):
        if k: az(lo, (150, 56)[k - 1])
        me = lo.data; me.calc_loop_triangles(); V = np.array([v.co for v in me.vertices]); N = np.array([v.normal for v in me.vertices]); L = np.array([t.loops for t in me.loop_triangles]).ravel(); vi = np.array([l.vertex_index for l in me.loops]); uv = np.array([u.uv for u in me.uv_layers[0].data]); R[f'v{k}'] = np.hstack([V[vi[L]], N[vi[L]], uv[L]]); print('##', IS, k, len(L) // 3)
    np.savez(f'{OUT}/{IS}.npz', **R)
