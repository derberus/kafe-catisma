# Blender Cycles: 8 dükkân cephesini (içi görünen vitrin + tabela) önden çizer. Kendi tasarımımız, dışarıdan görsel yok.
# Kullanım: blender -b --factory-startup --python build_shops.py -- <geçici klasör> <ilk> <son>
import bpy, sys, math, random
from mathutils import Vector
OUT, I0, I1 = sys.argv[sys.argv.index('--') + 1:][:3]
F = 'C:/Windows/Fonts/'
SHOPS = [  # isim, alt yazı, tabela zemini, yazı rengi, çerçeve, alt panel, tür, yazı tipi
    ('BEREKET MARKET', 'GIDA  •  SEBZE  •  MEYVE', (.55, .035, .025), (1, .93, .75), (.35, .35, .36), (.30, .30, .30), 'market', 'arialbd.ttf'),
    ('MERKEZ ECZANE', 'NÖBETÇİ ECZANE', (.80, .80, .78), (.60, .02, .02), (.75, .75, .75), (.70, .70, .68), 'eczane', 'arialbd.ttf'),
    ('KUAFÖR YILDIZ', 'BAY  •  BAYAN', (.03, .03, .035), (.85, .62, .22), (.05, .05, .055), (.06, .06, .06), 'kuafor', 'georgiab.ttf'),
    ('LEZZET LOKANTASI', 'ÇORBA  •  KEBAP  •  PİDE', (.20, .075, .025), (1, .80, .40), (.18, .08, .035), (.22, .10, .05), 'lokanta', 'georgiab.ttf'),
    ('GÜVEN ELEKTRİK', 'AYDINLATMA  •  TESİSAT', (.03, .10, .34), (1, .95, .85), (.42, .42, .44), (.25, .25, .27), 'elektrik', 'arialbd.ttf'),
    ('ŞİRİN PASTANESİ', 'PASTA  •  BÖREK  •  ÇAY', (.62, .30, .30), (1, .96, .90), (.70, .62, .50), (.55, .42, .32), 'pastane', 'georgiab.ttf'),
    ('KARDEŞLER MANAV', 'GÜNLÜK TAZE', (.05, .22, .06), (1, .95, .60), (.10, .20, .10), (.28, .28, .25), 'manav', 'arialbd.ttf'),
    ('USTA TAMİRCİ', 'KAPALI', (.33, .30, .24), (.05, .05, .05), (.25, .24, .22), (.30, .29, .27), 'kapali', 'arialbd.ttf')]

def mat(n, c, rough=.6, metal=0., emit=0., noise=0., img=None):
    m = bpy.data.materials.new(n); m.use_nodes = True; N = m.node_tree.nodes; L = m.node_tree.links
    b = next(x for x in N if x.type == 'BSDF_PRINCIPLED'); b.inputs['Base Color'].default_value = (*c, 1); b.inputs['Roughness'].default_value = rough; b.inputs['Metallic'].default_value = metal
    if emit: b.inputs['Emission Color'].default_value = (*c, 1); b.inputs['Emission Strength'].default_value = emit
    if noise:
        t = N.new('ShaderNodeTexNoise'); t.inputs['Scale'].default_value = 7; t.inputs['Detail'].default_value = 9; r = N.new('ShaderNodeMixRGB')
        co = N.new('ShaderNodeTexCoord'); L.new(co.outputs['Object'], t.inputs['Vector'])
        r.inputs[1].default_value = (*[x * (1 - noise) for x in c], 1); r.inputs[2].default_value = (*[min(1, x * (1 + noise)) for x in c], 1); L.new(t.outputs['Fac'], r.inputs[0]); L.new(r.outputs[0], b.inputs['Base Color'])
    return m
def box(x0, y0, z0, x1, y1, z1, m, bev=0.):   # x sağ, y içeri (derinlik), z yukarı
    bpy.ops.mesh.primitive_cube_add(size=1, location=((x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2)); o = bpy.context.object
    o.scale = (abs(x1 - x0), abs(y1 - y0), abs(z1 - z0)); bpy.ops.object.transform_apply(scale=True); o.data.materials.append(m)
    if bev: b = o.modifiers.new('b', 'BEVEL'); b.width = bev; b.segments = 2
    return o
def cyl(x, y, z0, z1, r, m, n=16):
    bpy.ops.mesh.primitive_cylinder_add(vertices=n, radius=r, depth=z1 - z0, location=(x, y, (z0 + z1) / 2)); bpy.context.object.data.materials.append(m); return bpy.context.object
def ball(x, y, z, r, m):
    bpy.ops.mesh.primitive_uv_sphere_add(segments=12, ring_count=8, radius=r, location=(x, y, z)); o = bpy.context.object; o.data.materials.append(m); bpy.ops.object.shade_smooth()
def text(s, x, y, z, size, m, font, ext=.012, width=None):
    bpy.ops.object.text_add(location=(x, y, z), rotation=(math.pi / 2, 0, 0)); o = bpy.context.object; o.data.body = s; o.data.font = bpy.data.fonts.load(F + font)
    o.data.size = size; o.data.align_x = 'CENTER'; o.data.align_y = 'CENTER'; o.data.extrude = ext; o.data.materials.append(m); bpy.context.view_layer.update()
    if width and o.dimensions.x > width: o.data.size *= width / o.dimensions.x

def shelf(x0, x1, y, zs, cols, rnd, kind):
    w = mat('raf', (.62, .60, .56), .5)
    box(x0, y, .0, x1, y + .04, 2.3, mat('arka', (.70, .68, .63), .7))
    for z in zs:
        box(x0, y - .34, z, x1, y, z + .03, w); box(x0, y - .345, z - .02, x1, y - .34, z + .05, mat('etiket', (.85, .80, .30), .5))
        x = x0 + .04
        while x < x1 - .08:
            m = rnd.choice(cols); k = rnd.randint(2, 5); bw = rnd.uniform(.055, .13); h = rnd.uniform(.14, .29); r = rnd.random()
            for _ in range(k):
                if x + bw > x1: break
                if kind == 'sise' or r < .35: cyl(x + bw / 2, y - .2, z + .03, z + .03 + h, bw * .42, m, 10); cyl(x + bw / 2, y - .2, z + .03 + h, z + .07 + h, bw * .16, m, 8)
                else: box(x + .004, y - .30, z + .03, x + bw - .004, y - .05, z + .03 + h, m)
                x += bw
            x += rnd.uniform(0, .05)

def shop(i):
    bpy.ops.wm.read_factory_settings(use_empty=True); sc = bpy.context.scene; rnd = random.Random(100 + i)
    name, sub, sbg, sfg, fr, low, kind, font = SHOPS[i]
    W = 3.5; frame = mat('cerceve', fr, .35, .6); lowm = mat('alt', low, .5, 0, 0, .25); wall = mat('duvar', (.45, .43, .40), .9, 0, 0, .3)
    cols = [mat(f'u{k}', c, .4) for k, c in enumerate([(.65, .05, .04), (.05, .15, .5), (.75, .55, .08), (.08, .35, .12), (.75, .72, .68), (.55, .22, .05), (.35, .06, .25), (.1, .1, .1), (.8, .35, .4)])]
    # duvar yüzü: kenar sütunlar
    for s in (-1, 1): box(s * W, -.02, 0, s * (W - .18), .3, 3.2, wall, .01)
    box(-W, -.01, 0, W, .3, .10, wall)
    # tabela
    box(-W + .04, -.16, 2.60, W - .04, .2, 3.17, mat('tabela', sbg, .45, 0, 0, .12), .012)
    box(-W + .02, -.175, 2.57, W - .02, .2, 2.605, frame); box(-W + .02, -.175, 3.165, W - .02, .2, 3.20, frame)
    tm = mat('yazi', sfg, .4, 0, .25); text(name, 0, -.17, 2.94, .36, tm, font, .015, 5.4); text(sub, 0, -.165, 2.685, .115, tm, 'arial.ttf', .004, 5)
    if kind == 'eczane':
        for s in (-1, 1): box(s * 3.05 - .05, -.19, 2.75, s * 3.05 + .05, -.15, 3.07, mat('k', (.7, .02, .02), .4, 0, .6)); box(s * 3.05 - .16, -.19, 2.86, s * 3.05 + .16, -.15, 2.96, mat('k', (.7, .02, .02), .4, 0, .6))
    if kind == 'kapali':   # kepenk
        z = .10; sm = mat('kepenk', (.30, .31, .32), .45, .7, 0, .35)
        while z < 2.55:
            o = cyl(0, .05, -3.3, 3.3, .034, sm, 10); o.rotation_euler = (0, math.pi / 2, 0); o.location = (0, .05, z + .03); z += .062
        for s in (-1, 1): box(s * 3.32, -.03, .1, s * 3.24, .06, 2.57, frame)
        box(-.25, -.02, .12, .25, .03, .2, frame)
        p = mat('kagit', (.85, .84, .78), .8); box(-1.2, -.005, 1.25, -.55, .0, 1.72, p); text('KİRALIK', -.875, -.012, 1.55, .15, mat('kr', (.6, .02, .02), .6), font, .002, .55); text('Sahibinden', -.875, -.012, 1.38, .075, mat('ks', (.05, .05, .05), .6), 'arial.ttf', .002)
        for q in range(3): x = rnd.uniform(.5, 2.7); box(x, -.004, 1.1 + q * .1, x + .3, 0, 1.55 + q * .1, cols[rnd.randrange(9)])
    else:
        # iç mekân
        box(-W, 3.2, 0, W, 3.3, 2.9, mat('ic', (.72, .69, .62), .9)); box(-W - .1, .1, 0, -W, 3.3, 2.9, mat('ic2', (.68, .66, .60), .9)); box(W, .1, 0, W + .1, 3.3, 2.9, mat('ic2', (.68, .66, .60), .9))
        box(-W, .1, 2.6, W, 3.3, 2.7, mat('tavan', (.8, .8, .78), .9)); box(-W, .08, -.1, W, 3.3, .10, mat('zemin', (.42, .36, .30), .25, 0, 0, .2))
        for x in (-2.1, 0, 2.1): box(x - .55, 1.2, 2.56, x + .55, 1.45, 2.6, mat('lamba', (1, .93, .80), .5, 0, 14))
        warm = mat('ahsap', (.33, .17, .07), .45, 0, 0, .3); wh = mat('beyaz', (.80, .79, .76), .4); st = mat('celik', (.5, .5, .52), .3, .9)
        door = -2.25 if i % 2 else 2.25
        if kind in ('market', 'eczane', 'elektrik'):
            shelf(-3.3, 3.3, 3.15, (.25, .68, 1.11, 1.54, 1.97), cols if kind != 'eczane' else [wh, wh, cols[1], cols[3], wh, cols[4]], rnd, 'kutu')
            for x in (-1.6, .9): shelf(x - .8, x + .8, 1.8, (.2, .58, .96), cols if kind != 'eczane' else [wh, cols[4], cols[8], cols[1]], rnd, 'kutu')
            box(-1.0 + (door > 0) * -1.2, .7, .1, .3 + (door > 0) * -1.2, 1.2, 1.05, warm, .01)
        if kind == 'elektrik':
            for k in range(7): x = -2.9 + k * .95; cyl(x, .6, 2.05, 2.6, .006, st); ball(x, .6, 1.95 - .1 * (k % 2), .11, mat('ampul', (1, .80, .50), .4, 0, 5))
        if kind == 'kuafor':
            for x in (-2.6, -.9, .8, 2.5):
                box(x - .42, 3.1, .95, x + .42, 3.19, 2.15, mat('ayna', (.8, .85, .9), .05, 1)); box(x - .5, 3.08, .9, x + .5, 3.19, .96, st); box(x - .46, 2.8, .78, x + .46, 3.2, .84, wh)
                cyl(x, 1.9, .1, .5, .05, st); cyl(x, 1.9, .1, .14, .25, st); box(x - .27, 1.65, .5, x + .27, 2.2, .64, cols[7], .03); box(x - .25, 1.6, .64, x + .25, 1.72, 1.35, cols[7], .03)
            box(-3.3, .5, .1, -1.8 if door > 0 else -3.2, .95, .55, cols[0], .04)
        if kind in ('lokanta', 'pastane'):
            for x in (-2.6, -1.1, .4, 1.9):
                if abs(x + .3 - door) < .8: continue
                cyl(x, .95, .1, .82, .035, st); box(x - .38, .6, .82, x + .38, 1.3, .86, warm, .01); cyl(x - .1, .85, .86, .97, .035, mat('bardak', (.6, .16, .04), .1)); cyl(x + .15, 1., .86, .94, .06, wh)
                for s in (-1, 1): box(x + s * .62 - .19, .72, .5, x + s * .62 + .19, 1.12, .55, warm); box(x + s * .62 + s * .17 - .02, .72, .55, x + s * .62 + s * .17 + .02, 1.12, 1.02, warm); cyl(x + s * .62, .92, .1, .5, .03, st)
            box(-2.6, 2.2, .1, 2.8, 2.7, 1.02, warm if kind == 'lokanta' else wh, .01); box(-2.6, 2.15, 1.02, 2.8, 2.72, 1.07, mat('mermer', (.75, .73, .70), .15))
            for k in range(20): x = -2.45 + k * .26; (ball if rnd.random() < .5 else lambda a, b, c, r, m: box(a - r, b - r, c - r * .6, a + r, b + r, c + r * .4, m))(x, 2.4, 1.14, .08, mat(f'yemek{k}', rnd.choice([(.65, .35, .10), (.45, .16, .05), (.75, .60, .35), (.55, .05, .05), (.8, .7, .6)]), .4))
            for k in range(3): x = -2 + k * 1.6; box(x, 3.17, 1.45, x + 1.2, 3.2, 2.2, mat(f'menu{k}', (.06, .05, .05), .5)); [box(x + .1, 3.16, 1.55 + q * .11, x + rnd.uniform(.5, 1.1), 3.17, 1.585 + q * .11, wh) for q in range(5)]
        if kind == 'manav':
            shelf(-3.3, 3.3, 3.15, (1.11, 1.54, 1.97), cols, rnd, 'sise')
            fr_ = [(.75, .05, .03), (.85, .35, .03), (.75, .62, .08), (.12, .35, .05), (.40, .03, .12), (.70, .45, .12), (.20, .42, .08)]
            for row in range(3):
                for k in range(8):
                    x = -3.2 + k * .72
                    if abs(x + .33 - door) < .75: continue
                    y = .45 + row * .5; z = .42 + row * .26; box(x, y, z - .16, x + .66, y + .46, z, warm); m = mat(f'mv{row}{k}', rnd.choice(fr_), .4)
                    for a in range(6):
                        for b in range(4): ball(x + .06 + a * .108, y + .06 + b * .11, z + .02 + rnd.uniform(0, .04), .056, m)
        # doğrama ve cam
        g = bpy.data.materials.new('cam'); g.use_nodes = True; N = g.node_tree.nodes; L = g.node_tree.links; N.clear(); o = N.new('ShaderNodeOutputMaterial'); mx = N.new('ShaderNodeMixShader'); tr = N.new('ShaderNodeBsdfTransparent'); gl = N.new('ShaderNodeBsdfGlossy')
        tr.inputs[0].default_value = (.86, .90, .90, 1); gl.inputs['Roughness'].default_value = .03; mx.inputs[0].default_value = .045; L.new(tr.outputs[0], mx.inputs[1]); L.new(gl.outputs[0], mx.inputs[2]); L.new(mx.outputs[0], o.inputs[0])
        box(-3.32, .06, .10, 3.32, .07, 2.57, g)
        box(-3.32, .0, .10, door - .48 if door > 0 else door + .48, .10, .42, lowm) if door > 0 else box(door + .48, .0, .10, 3.32, .10, .42, lowm)
        if door > 0: box(door + .48, .0, .10, 3.32, .10, .42, lowm)
        else: box(-3.32, .0, .10, door - .48, .10, .42, lowm)
        xs = [-3.32, door - .5, door + .44, 3.26] + ([-1.4, .2] if door > 0 else [-.2, 1.4])
        for x in xs: box(x, -.028, .1, x + .06, .115, 2.565, frame, .004)
        box(-3.32, -.02, 2.10, 3.32, .11, 2.15, frame, .004); box(-3.32, -.02, 2.52, 3.32, .11, 2.58, frame, .004); box(-3.32, -.02, .40, 3.32, .11, .45, frame, .004)
        box(door - .44, -.02, .10, door + .44, .11, .30, frame, .004); box(door + .26 * (-1 if door > 0 else 1), -.09, .95, door + .29 * (-1 if door > 0 else 1), -.02, 1.35, st)
        # camda afiş ve "AÇIK" yazısı
        box(door - .2, .045, 1.55, door + .2, .055, 1.75, cols[0]); text('AÇIK', door, .035, 1.65, .13, wh, 'arialbd.ttf', .002)
        for k in range(3):
            x = rnd.choice([-2.9, -1.2, .4, 1.3, 2.4]);
            if abs(x + .15 - door) > .7: x += k * .11; z = rnd.uniform(.6, 1.5); e_ = k * .012; box(x, .045 - e_, z, x + .32, .055 - e_, z + .44, rnd.choice(cols)); box(x + .04, .04 - e_, z + .25, x + .28, .045 - e_, z + .38, wh)
    # ışık: karşıdan yumuşak gündüz + camda yansıyan cadde
    wd = bpy.data.worlds.new('w'); sc.world = wd; wd.use_nodes = True; nt = wd.node_tree; bg = next(n for n in nt.nodes if n.type == 'BACKGROUND')
    tc = nt.nodes.new('ShaderNodeTexCoord'); sp = nt.nodes.new('ShaderNodeSeparateXYZ'); rp = nt.nodes.new('ShaderNodeValToRGB'); nt.links.new(tc.outputs['Generated'], sp.inputs[0]); nt.links.new(sp.outputs[2], rp.inputs[0])
    e = rp.color_ramp.elements; e[0].position = 0; e[0].color = (.14, .13, .12, 1); e[1].position = .42; e[1].color = (.75, .85, 1, 1); q = e.new(.28); q.color = (.22, .19, .17, 1); nt.links.new(rp.outputs[0], bg.inputs[0]); bg.inputs[1].default_value = 1.0
    bpy.ops.object.light_add(type='AREA', location=(0, -6, 4.5), rotation=(math.radians(55), 0, 0)); l = bpy.context.object.data; l.size = 8; l.energy = 420; bpy.context.object.visible_glossy = False
    bpy.ops.object.camera_add(location=(0, -10, 1.6), rotation=(math.pi / 2, 0, 0)); c = bpy.context.object; c.data.type = 'ORTHO'; c.data.ortho_scale = 7.0; sc.camera = c
    sc.render.engine = 'CYCLES'; sc.cycles.samples = 40; sc.cycles.use_denoising = True; sc.cycles.max_bounces = 5; sc.view_settings.view_transform = 'Standard'; sc.view_settings.exposure = -.55; sc.view_settings.look = 'Medium High Contrast'
    sc.render.resolution_x = 1024; sc.render.resolution_y = 468; sc.render.filepath = f'{OUT}/shop_{i}.png'; bpy.ops.render.render(write_still=True); print('SHOP', i)
for i in range(int(I0), int(I1)): shop(i)
