# Blender: büyük haritanın bina cephelerini pişirir. Poly Haven (CC0) cephe takımındaki her 3 m'lik panel önden resimlenir
# (kabartma, köşe karartması ve cam yansıması resme işlenir) ve derinliği ölçülür; build_map2.py bunlardan hafif kabartmalı duvar yapar.
# Kullanım: blender -b --factory-startup --python m2_bake.py -- <ph2 klasörü> <çıkış> <stil>
import bpy, sys, os, math, mathutils, numpy as np
R, OUT, ST = sys.argv[sys.argv.index('--') + 1:][:3]
APT, FAC = 'modular_urban_apartments_facade', 'modular_factory_facade'
# stil: takım, sıva resmi (yoksa takımın kendisi), sıva rengi, süsleme rengi, doğrama rengi
STYLES = dict(sari=(APT, 'yellow_plaster', (.80, .69, .47), (.70, .67, .61), (.66, .63, .58)),
              gri=(APT, 'grey_plaster_03', (.70, .67, .61), (.44, .43, .42), (.16, .20, .19)),
              kiremit=(APT, None, (.62, .38, .28), (.68, .64, .57), (.70, .68, .62)),
              tugla=(APT, 'brick_wall_09', (.52, .37, .31), (.68, .65, .58), (.22, .15, .10)),
              fabrika=(FAC, None, (.50, .36, .29), (.44, .43, .41), (.34, .37, .38)))
kit, plaster, cw, ct, co = STYLES[ST]
A_PAN = [('kapi', ['wall_door_centered_large_01', 'door_centered_large_01', 'dado_door_centered_large_01']), ('duvar', ['wall_standard_standard_01', 'dado_standard_standard_01']),
         ('genis', ['wall_window_centered_large_01', 'window_centered_large_01']), ('cift', ['wall_window_centered_double_02', 'window_centered_double_02']),
         ('dar', ['wall_window_centered_small_01', 'window_centered_small_01']), ('ust', ['wall_window_centered_large_03', 'window_centered_large_03']),
         ('kapi2', ['wall_door_window_small_01', 'door_window_small_01', 'dado_door_window_small_01']), ('serit', None)]
F_PAN = [('garajL', ['wall_door_garage_centered_01', 'door_garage_centered_01', 'dado_garage_centered_01']), ('garajR', None),
         ('duvar', ['wall_standard_standard_01', 'dado_standard_standard_01']), ('genis', ['wall_window_centered_large_01', 'window_centered_large_01']),
         ('uzun', ['wall_window_tall_large_02', 'window_tall_large_02']), ('kemer', ['wall_window_tall_large_04', 'window_tall_large_04']),
         ('kapi', ['wall_door_centered_large_01', 'door_centered_large_01', 'dado_door_centered_large_01']), ('serit', None)]
bpy.ops.wm.read_factory_settings(use_empty=True)
bpy.ops.import_scene.gltf(filepath=f'{R}/{kit}/{kit}.gltf')
sc = bpy.context.scene; OB = {o.name.replace(kit + '_', ''): o for o in sc.objects if o.type == 'MESH'}
if len(OB) < 20: OB = {o.name: o for o in sc.objects if o.type == 'MESH'}
def mean(im):
    a = np.empty(len(im.pixels), 'f4'); im.pixels.foreach_get(a); a = a.reshape(-1, 4)[:, :3]
    if im.colorspace_settings.name == 'sRGB': a = np.where(a < .04, a / 12.92, ((a + .055) / 1.055) ** 2.4)
    return a.mean(0)
def recolor(m, col, img=None, grey=False):
    nt = m.node_tree; b = next(n for n in nt.nodes if n.type == 'BSDF_PRINCIPLED'); l = b.inputs['Base Color'].links
    if not l: b.inputs['Base Color'].default_value = (*col, 1); return
    src = l[0].from_socket; t = next(n for n in nt.nodes if n.type == 'TEX_IMAGE' and n.image and 'diff' in n.image.name.lower())
    if img: t.image = bpy.data.images.load(f'{R}/tex/{img}.jpg'); src = t.outputs['Color']
    mu = mean(t.image); x = nt.nodes.new('ShaderNodeVectorMath'); x.operation = 'MULTIPLY'; x.inputs[1].default_value = [c / max(v, .004) for c, v in zip(col, [mu.mean()] * 3 if grey else mu)]
    # tek renge fazla boğma: resmin lekeleri kalsın
    if grey: q = nt.nodes.new('ShaderNodeRGBToBW'); nt.links.new(src, q.inputs[0]); src = q.outputs[0]
    nt.links.new(src, x.inputs[0]); nt.links.new(x.outputs[0], b.inputs['Base Color'])
lin = lambda c: tuple(v ** 2.2 for v in c)
def glass(m):
    nt = m.node_tree; nt.nodes.clear(); o = nt.nodes.new('ShaderNodeOutputMaterial'); g = nt.nodes.new('ShaderNodeNewGeometry'); s = nt.nodes.new('ShaderNodeSeparateXYZ'); nt.links.new(g.outputs['Position'], s.inputs[0])
    # perde kıvrımları + gök yansıması
    w = nt.nodes.new('ShaderNodeTexWave'); w.inputs['Scale'].default_value = 5.; w.inputs['Distortion'].default_value = 1.5; w.bands_direction = 'X'; nt.links.new(g.outputs['Position'], w.inputs['Vector'])
    n = nt.nodes.new('ShaderNodeTexNoise'); n.inputs['Scale'].default_value = .55; n.inputs['Detail'].default_value = 5.; nt.links.new(g.outputs['Position'], n.inputs['Vector'])
    k = nt.nodes.new('ShaderNodeTexNoise'); k.inputs['Scale'].default_value = 2.3; k.inputs['Detail'].default_value = 0.; sx = nt.nodes.new('ShaderNodeCombineXYZ'); nt.links.new(s.outputs[0], sx.inputs[0]); nt.links.new(sx.outputs[0], k.inputs['Vector'])
    if kit == FAC:   # her cam karesi biraz farklı eğik: yansıma kare kare değişir
        sn = nt.nodes.new('ShaderNodeVectorMath'); sn.operation = 'SNAP'; sn.inputs[1].default_value = (.222, 9., .30); nt.links.new(g.outputs['Position'], sn.inputs[0]); wn = nt.nodes.new('ShaderNodeTexWhiteNoise'); nt.links.new(sn.outputs[0], wn.inputs['Vector'])
    mt = lambda op, a, b: (lambda q: ([nt.links.new(v, q.inputs[i]) if hasattr(v, 'links') else setattr(q.inputs[i], 'default_value', v) for i, v in enumerate((a, b))], q.outputs[0])[1])((lambda q: (setattr(q, 'operation', op), setattr(q, 'use_clamp', op != 'SUBTRACT'), q)[2])(nt.nodes.new('ShaderNodeMath')))
    cur = mt('MULTIPLY', mt('GREATER_THAN', k.outputs[0], .47 if kit == APT else 2.), mt('ADD', mt('MULTIPLY', w.outputs[1], .16), .10)); refl = mt('ADD', mt('MULTIPLY', mt('SUBTRACT', n.outputs[0], .30), .55), 0.) if kit == APT else mt('ADD', mt('MULTIPLY', wn.outputs[0], .13), mt('MULTIPLY', mt('SUBTRACT', n.outputs[0], .35), .4))
    c = nt.nodes.new('ShaderNodeCombineXYZ'); tot = lambda a, b, base: mt('ADD', mt('ADD', mt('MULTIPLY', cur, a), mt('MULTIPLY', refl, b)), base)
    for i, (a, b, z) in enumerate(((1., .62, .020), (.93, .78, .026), (.80, 1., .034))): nt.links.new(tot(a, b, z), c.inputs[i])
    e = nt.nodes.new('ShaderNodeEmission'); nt.links.new(c.outputs[0], e.inputs[0]); nt.links.new(e.outputs[0], o.inputs[0])
for m in bpy.data.materials:
    n = m.name.lower()
    if 'glass' in n: glass(m)
    elif n.endswith('_plaster') or n.endswith('_brick'): recolor(m, lin(cw), plaster)
    elif 'trim' in n: recolor(m, lin(ct), grey=True)
    elif 'objects' in n or 'windows' in n or 'doors' in n: recolor(m, lin(co if 'doors' not in n else (.50, .47, .38)), grey=True)
    elif 'garage' in n: recolor(m, lin((.46, .49, .52)))
# ışık: düz gök + sol üstten yumuşak güneş (kabartma resme işlensin)
w = bpy.data.worlds.new('w'); sc.world = w; w.use_nodes = True; w.node_tree.nodes['Background'].inputs[0].default_value = (1, 1, 1, 1); w.node_tree.nodes['Background'].inputs[1].default_value = .62
l = bpy.data.lights.new('s', 'SUN'); l.energy = 1.7; l.angle = .5; lo = bpy.data.objects.new('s', l); sc.collection.objects.link(lo); lo.rotation_euler = mathutils.Vector((.45, .75, -.9)).to_track_quat('-Z', 'Y').to_euler()
sc.render.engine = 'CYCLES'; sc.cycles.samples = 28; sc.cycles.use_denoising = True; sc.cycles.max_bounces = 3; sc.view_settings.view_transform = 'Standard'; sc.render.image_settings.file_format = 'PNG'
sc.cycles.pixel_filter_type = 'BLACKMAN_HARRIS'
c = bpy.data.cameras.new('c'); cam = bpy.data.objects.new('c', c); sc.collection.objects.link(cam); sc.camera = cam; c.type = 'ORTHO'; cam.rotation_euler = (math.pi / 2, 0, 0); c.clip_end = 60
def show(names):
    for k, o in OB.items(): h = k not in names; o.hide_render = h; o.hide_viewport = h
def shoot(x0, z0, y, wm, hm, W, H, name, grid=None):
    cam.location = (x0 + wm / 2, y - 20, z0 + hm / 2); c.ortho_scale = max(wm, hm); sc.render.resolution_x = W; sc.render.resolution_y = H; sc.render.filepath = f'{OUT}/{name}.png'; bpy.ops.render.render(write_still=True)
    if grid:
        dg = bpy.context.evaluated_depsgraph_get(); d = np.zeros((grid, round(grid * wm / hm)))
        for j in range(d.shape[0]):
            for i in range(d.shape[1]):
                h, p, *_ = sc.ray_cast(dg, (x0 + (i + .5) / d.shape[1] * wm, y - 5, z0 + hm - (j + .5) / grid * hm), (0, 1, 0)); d[j, i] = (y - p.y) if h else -.2
        np.save(f'{OUT}/{name}.npy', d)
for nm, parts in (A_PAN if kit == APT else F_PAN):
    if parts:
        base = OB[parts[0]].matrix_world.translation.copy()
        for p in parts[2:]: OB[p].matrix_world.translation = base
        show(parts); bpy.context.view_layer.update(); W = 6. if nm == 'garajL' else 3.
        shoot(base.x - W, base.z, base.y, W, 3., round(512 * W / 3), 512, f'{ST}_{nm}', 60)
    elif nm == 'serit':   # taç, kat silmesi ve taban: tek karede alt alta
        crown, corn, bas = ('crown_standard_standard_01', 'cornice_standard_standard_01', 'base_standard_01') if kit == APT else ('crown_standard_standard_01', 'cornice01_standard_standard_01', 'base_standard_standard_01')
        for p, h in ((crown, .75 if kit == APT else .32), (corn, .2 if kit == APT else .15), (bas, .75)):
            show([p]); bpy.context.view_layer.update(); b = OB[p].matrix_world.translation; shoot(b.x - 3, b.z, b.y, 3., h, 512, round(512 * h / 3), f'{ST}_serit_{p.split("_")[0].rstrip("01")}')
print('BAKE', ST)
