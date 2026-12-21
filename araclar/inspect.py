import bpy, sys
argv = sys.argv[sys.argv.index("--")+1:]
bpy.ops.wm.read_factory_settings(use_empty=True)
p = argv[0]
if p.lower().endswith(('.gltf','.glb')): bpy.ops.import_scene.gltf(filepath=p)
else: bpy.ops.import_scene.fbx(filepath=p)
for o in bpy.data.objects:
    extra=''
    if o.type=='MESH': extra=f' tris={sum(len(p.vertices)-2 for p in o.data.polygons)} verts={len(o.data.vertices)} mats={[m.name for m in o.data.materials]} dims={tuple(round(d,3) for d in o.dimensions)}'
    if o.type=='ARMATURE': extra=f' bones={len(o.data.bones)}'
    print('OBJ', o.type, o.name, extra)
arm=[o for o in bpy.data.objects if o.type=='ARMATURE']
if arm and len(argv)>1: print('BONES', [b.name for b in arm[0].data.bones])
print('ACTIONS', len(bpy.data.actions), [ (a.name, int(a.frame_range[1]-a.frame_range[0])) for a in bpy.data.actions][:200])
