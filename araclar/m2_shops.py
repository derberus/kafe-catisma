# Blender: dükkân vitrinleri (6 x 3 m). Raflar, ürünler, tabela ve cam yansıması üç boyutlu kurulup tek resme pişirilir. Kendi tasarımımız.
# Kullanım: blender -b --factory-startup --python m2_shops.py -- <çıkış> <no>
import bpy, sys, math, random, mathutils
OUT, K = sys.argv[sys.argv.index('--') + 1:][0], int(sys.argv[-1]); R = random.Random(20 + K)
bpy.ops.wm.read_factory_settings(use_empty=True); sc = bpy.context.scene
def mat(n, c, r=.5, m=0., e=0.):
    x = bpy.data.materials.new(n); x.use_nodes = True; b = x.node_tree.nodes['Principled BSDF']; b.inputs['Base Color'].default_value = (*[v ** 2.2 for v in c], 1); b.inputs['Roughness'].default_value = r; b.inputs['Metallic'].default_value = m
    if e: b.inputs['Emission Color'].default_value = (*[v ** 2.2 for v in c], 1); b.inputs['Emission Strength'].default_value = e
    return x
def box(x0, y0, z0, x1, y1, z1, m, bev=0.):
    """x sağ, y içeri, z yukarı"""
    bpy.ops.mesh.primitive_cube_add(size=1, location=((x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2)); o = bpy.context.object; o.scale = (x1 - x0, y1 - y0, z1 - z0); o.data.materials.append(m)
    if bev: bpy.ops.object.transform_apply(scale=True); b = o.modifiers.new('b', 'BEVEL'); b.width = bev; b.segments = 2
    return o
NAME, SUB, BG, FG, KIND, FR = [('BEREKET MARKET', 'MEYVE  •  SEBZE  •  ŞARKÜTERİ', (.62, .09, .08), (.96, .94, .88), 'market', (.72, .73, .74)), ('MEYDAN KAHVESİ', 'ÇAY  •  KAHVE  •  TAVLA', (.16, .11, .08), (.90, .76, .50), 'kahve', (.24, .15, .09)),
    ('ÇINAR ECZANESİ', 'NÖBETÇİ ECZANE', (.93, .94, .94), (.72, .06, .08), 'eczane', (.86, .87, .88)), ('USTA OTO YEDEK PARÇA', 'LASTİK  •  AKÜ  •  BALANS', (.10, .20, .42), (.97, .82, .18), 'oto', (.20, .21, .23))][K]
wall, fr, dark, wood = mat('w', (.66, .63, .58), .9), mat('f', FR, .35, .3), mat('d', (.09, .09, .10), .6), mat('o', (.45, .30, .18), .6)
D = 2.2; box(-3, .35, 0, 3, D, .02, mat('zemin', (.62, .60, .56), .4)); box(-3, D, 0, 3, D + .1, 3, mat('arka', (.80, .77, .70), .8)); box(-3.1, .1, 0, -3, D, 3, wall); box(3, .1, 0, 3.1, D, 3, wall); box(-3, .3, 2.45, 3, D, 2.55, mat('tavan', (.85, .85, .83)))
for x in (-1.8, 0, 1.8): box(x - .5, .9, 2.40, x + .5, 1.2, 2.44, mat('isik', (1, .93, .80), e=9.))
box(-3, 0, 0, -2.8, .3, 3, wall, .01); box(2.8, 0, 0, 3, .3, 3, wall, .01); box(-2.8, .05, 0, 2.8, .3, .42 if KIND != 'oto' else .3, wall if KIND != 'kahve' else wood, .01)
DX = 1.35 if K % 2 == 0 else -2.55   # kapı
# doğrama
for x in sorted({-2.8, DX, DX + 1.15, 2.74, -.72 if DX > 0 else .75}): box(x, .06, .3, x + .06, .16, 2.42, fr, .006)
box(-2.8, .06, 2.32, 2.8, .16, 2.42, fr, .006); box(-2.8, .06, .42, 2.8, .16, .48, fr, .006); box(DX, .02, 0, DX + 1.2, .3, .5, dark); box(DX, .04, .02, DX + 1.21, .12, .16, fr, .006); box(DX, .04, 1.98, DX + 1.21, .12, 2.05, fr, .006)
box(DX + 1.02, -.02, .95, DX + 1.05, .04, 1.45, mat('kol', (.8, .8, .8), .25, 1.), .008)
# tabela
box(-2.95, -.10, 2.42, 2.95, .1, 2.98, mat('t', BG, .45), .015); box(-2.97, -.12, 2.40, 2.97, .1, 2.43, fr); box(-2.97, -.12, 2.97, 2.97, .1, 3.0, fr)
font = bpy.data.fonts.load('C:/Windows/Fonts/' + ('georgiab.ttf' if KIND == 'kahve' else 'arialbd.ttf'))
def text(t, x, z, h, m, wmax, ex=.02):
    c = bpy.data.curves.new('t', 'FONT'); c.body = t; c.font = font; c.size = h; c.extrude = ex; c.align_x = 'CENTER'; c.align_y = 'CENTER'; o = bpy.data.objects.new('t', c); sc.collection.objects.link(o); o.rotation_euler = (math.pi / 2, 0, 0); o.location = (x, -.12, z); c.materials.append(m)
    bpy.context.view_layer.update(); 
    if o.dimensions.x > wmax: c.size *= wmax / o.dimensions.x
fg = mat('fg', FG, .4); text(NAME, 0 if KIND != 'eczane' else .3, 2.75, .34, fg, 4.9); text(SUB, 0 if KIND != 'eczane' else .3, 2.51, .12, fg, 4.5, .008)
if KIND == 'eczane':
    for a, b in ((.22, .07), (.07, .22)): box(-2.5 - a, -.16, 2.7 - b, -2.5 + a, -.1, 2.7 + b, mat('hac', (.85, .05, .08), .4, e=.6), .01)
PAL = [(.80, .15, .10), (.90, .70, .12), (.15, .40, .20), (.12, .28, .60), (.88, .86, .80), (.55, .25, .12), (.90, .45, .10), (.40, .12, .35)]
PM = [mat(f'p{i}', c, .4) for i, c in enumerate(PAL)]; WM = [mat(f'q{i}', c, .4) for i, c in enumerate([(.92, .93, .93), (.80, .88, .90), (.62, .80, .74), (.88, .80, .70), (.70, .74, .85)])]
def cyl(x, y, z, r, h, m, rot=None):
    bpy.ops.mesh.primitive_cylinder_add(radius=r, depth=h, location=(x, y, z + (h / 2 if rot is None else 0)), vertices=20); o = bpy.context.object; o.data.materials.append(m); bpy.ops.object.shade_smooth_by_angle() if hasattr(bpy.ops.object, 'shade_smooth_by_angle') else None
    if rot: o.rotation_euler = rot
    return o
def sph(x, y, z, r, m): bpy.ops.mesh.primitive_uv_sphere_add(radius=r, location=(x, y, z), segments=12, ring_count=8); bpy.context.object.data.materials.append(m); bpy.ops.object.shade_smooth()
def shelf(x0, x1, y, zs, pal, dep=.32, hmax=.3):
    box(x0 - .03, y, 0, x0, y + dep, zs[-1] + .35, fr); box(x1, y, 0, x1 + .03, y + dep, zs[-1] + .35, fr)
    for z in zs:
        box(x0, y, z - .025, x1, y + dep, z, fr); x = x0 + .02
        while x < x1 - .12:
            w = R.uniform(.06, .17); h = R.uniform(.12, hmax); m = R.choice(pal)
            for _ in range(R.randint(1, 3)):
                if x + w > x1: break
                (cyl(x + w / 2, y + .1, z, w / 2.3, h, m) if R.random() < .4 and w < .12 else box(x, y + .03, z, x + w, y + dep - .04, z + h, m, .004)); x += w + .008
if KIND == 'market':
    shelf(-2.7, -.8, D - .4, [.4, .8, 1.2, 1.6, 2.0], PM); shelf(-.7, 1.2, D - .4, [.4, .8, 1.2, 1.6, 2.0], PM); shelf(1.3, 2.7, D - .4, [.4, .8, 1.2, 1.6, 2.0], PM)
    for i in range(5):   # meyve kasaları
        x = -2.6 + i * .76; y = .42; c = [(.85, .30, .08), (.75, .08, .06), (.45, .62, .12), (.92, .78, .15), (.40, .10, .28)][i]; m = mat(f'mv{i}', c, .35)
        box(x, y, .45, x + .7, y + .5, .60, wood)
        for a in range(8):
            for b in range(5): sph(x + .06 + a * .083 + R.uniform(-.01, .01), y + .06 + b * .09, .63 + R.uniform(0, .025) + b * .025, .046, m)
elif KIND == 'kahve':
    box(-3, D - .02, .0, 3, D, 1.2, wood); br = mat('br', (.80, .62, .35), .3, .8)
    for i, x in enumerate((-.2, 1.0, 2.2)):
        cyl(x, 1.05, .74, .42, .04, wood); cyl(x, 1.05, 0, .04, .74, dark)
        for s in (-1, 1): box(x + s * .55 - .2, .85, .43, x + s * .55 + .2, 1.25, .47, wood); box(x + s * .75 - .02, .85, .43, x + s * .75 + .02, 1.25, .95, wood)
        for q in range(3): cyl(x - .2 + q * .18, 1.0 + .06 * (q % 2), .78, .035, .10, mat('cay', (.55, .12, .04), .1)); cyl(x - .2 + q * .18, 1.0 + .06 * (q % 2), .775, .06, .008, PM[4])
        cyl(x, 1.0, 1.95, .14, .16, br); sph(x, 1.0, 1.95, .06, mat('amp', (1, .8, .5), e=14.))
    shelf(-2.6, -1.2, D - .3, [1.3, 1.65, 2.0], [PM[4], PM[5], br, dark], .25, .2)
    for i in range(3): box(-.3 + i * 1.05, D - .06, 1.45, .3 + i * 1.05, D - .02, 1.95, [PM[1], PM[3], PM[2]][i])
elif KIND == 'eczane':
    for a in range(3): shelf(-2.7 + a * 1.85, -.95 + a * 1.85, D - .35, [.45, .75, 1.05, 1.35, 1.65, 1.95], WM, .26, .2)
    box(-1.2, 1.0, 0, 1.1, 1.4, 1.0, mat('tz', (.92, .93, .92), .3), .01)
    for i in range(4): box(-2.6 + i * .5, .4, .5, -2.25 + i * .5, .44, 1.15, [WM[2], PM[4], WM[1], PM[2]][i]); 
else:
    tyre = mat('ty', (.10, .10, .105), .75); rim = mat('rm', (.70, .71, .73), .3, .9)
    for x in (-1.0, -.35, .3, .95, 1.6, 2.25):
        for z in (.36, 1.02, 1.68):
            bpy.ops.mesh.primitive_torus_add(location=(x, .75, z + .02), major_radius=.215, minor_radius=.095, rotation=(math.pi / 2, 0, 0)); bpy.context.object.data.materials.append(tyre); bpy.ops.object.shade_smooth()
            if z > 1: cyl(x, .75, z + .02, .15, .1, rim, (math.pi / 2, 0, 0))
    shelf(-2.7, 2.7, D - .4, [.5, 1.0, 1.5, 2.0], [PM[0], PM[3], dark, PM[1], WM[0]])
# cam: hafif yansıma
g = bpy.data.materials.new('cam'); g.use_nodes = True; nt = g.node_tree; nt.nodes.clear(); o = nt.nodes.new('ShaderNodeOutputMaterial'); mx = nt.nodes.new('ShaderNodeMixShader'); tr = nt.nodes.new('ShaderNodeBsdfTransparent'); em = nt.nodes.new('ShaderNodeEmission'); ge = nt.nodes.new('ShaderNodeNewGeometry'); no = nt.nodes.new('ShaderNodeTexNoise'); no.inputs['Scale'].default_value = .5; no.inputs['Detail'].default_value = 4
ra = nt.nodes.new('ShaderNodeMapRange'); ra.inputs[1].default_value = .35; ra.inputs[2].default_value = .75; ra.inputs[3].default_value = .05; ra.inputs[4].default_value = .42; nt.links.new(ge.outputs['Position'], no.inputs['Vector']); nt.links.new(no.outputs[0], ra.inputs[0]); nt.links.new(ra.outputs[0], mx.inputs[0]); em.inputs[0].default_value = (.42, .52, .63, 1); nt.links.new(tr.outputs[0], mx.inputs[1]); nt.links.new(em.outputs[0], mx.inputs[2]); nt.links.new(mx.outputs[0], o.inputs[0])
bpy.ops.mesh.primitive_plane_add(size=1, location=(0, .12, 1.25), rotation=(math.pi / 2, 0, 0)); p = bpy.context.object; p.scale = (5.7, 2.4, 1); p.data.materials.append(g); p.visible_shadow = False
w = bpy.data.worlds.new('w'); sc.world = w; w.use_nodes = True; w.node_tree.nodes['Background'].inputs[1].default_value = .75; w.node_tree.nodes['Background'].inputs[0].default_value = (.95, .97, 1, 1)
l = bpy.data.lights.new('s', 'SUN'); l.energy = 1.3; l.angle = .4; lo = bpy.data.objects.new('s', l); sc.collection.objects.link(lo); lo.rotation_euler = mathutils.Vector((.4, .8, -1.1)).to_track_quat('-Z', 'Y').to_euler()
sc.render.engine = 'CYCLES'; sc.cycles.samples = 40; sc.cycles.use_denoising = True; sc.cycles.max_bounces = 4; sc.view_settings.view_transform = 'Standard'
c = bpy.data.cameras.new('c'); cam = bpy.data.objects.new('c', c); sc.collection.objects.link(cam); sc.camera = cam; c.type = 'ORTHO'; c.ortho_scale = 6; cam.location = (0, -10, 1.5); cam.rotation_euler = (math.pi / 2, 0, 0); sc.render.resolution_x = 1024; sc.render.resolution_y = 512; sc.render.filepath = f'{OUT}/dukkan_{K}.png'; bpy.ops.render.render(write_still=True); print('SHOP', K)
