# Blender: GLB'yi yükleyip ölçülerini yazar ve dokulu önizleme çizer. Kullanım: -- <glb> <out.png>
import bpy, sys, math, mathutils
a = sys.argv[sys.argv.index('--') + 1:]
bpy.ops.wm.read_factory_settings(use_empty=True)
bpy.ops.import_scene.gltf(filepath=a[0])
objs = [o for o in bpy.context.scene.objects if o.type == 'MESH']
mn = mathutils.Vector((1e9,) * 3); mx = -mn
tris = 0
for o in objs:
    for v in o.bound_box:
        w = o.matrix_world @ mathutils.Vector(v); mn = mathutils.Vector(map(min, mn, w)); mx = mathutils.Vector(map(max, mx, w))
    tris += sum(len(p.vertices) - 2 for p in o.data.polygons)
print('DIM', tuple(round(x, 3) for x in (mx - mn)), 'MIN', tuple(round(x, 3) for x in mn), 'TRIS', tris, 'MATS', [s.material.name for o in objs for s in o.material_slots if s.material])
sc = bpy.context.scene
sc.render.engine = 'BLENDER_WORKBENCH'
sc.display.shading.color_type = 'TEXTURE'
sc.display.shading.light = 'STUDIO'
sc.render.resolution_x = 900; sc.render.resolution_y = 300
c = (mn + mx) / 2; r = (mx - mn).length
cam = bpy.data.objects.new('c', bpy.data.cameras.new('c')); sc.collection.objects.link(cam); sc.camera = cam
cam.data.type = 'ORTHO'; cam.data.ortho_scale = r * 1.1
sc.world = bpy.data.worlds.new('w')
out = a[1]
for i, (az, el) in enumerate([(35, 20), (90, 0), (215, 25)]):
    d = mathutils.Vector((math.cos(math.radians(el)) * math.cos(math.radians(az)), math.cos(math.radians(el)) * math.sin(math.radians(az)), math.sin(math.radians(el))))
    cam.location = c + d * r * 2
    cam.rotation_euler = (-d).to_track_quat('-Z', 'Y').to_euler()
    sc.render.resolution_x = 400; sc.render.resolution_y = 300
    sc.render.filepath = out.replace('.png', f'_{i}.png')
    bpy.ops.render.render(write_still=True)
