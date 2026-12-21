import bpy, sys
a = sys.argv[sys.argv.index("--") + 1:]
bpy.ops.wm.read_factory_settings(use_empty=True)
bpy.ops.import_scene.fbx(filepath=a[0])
for o in bpy.data.objects:
    if o.type == 'MESH':
        cnt = {}
        for v in o.data.vertices:
            for g in v.groups:
                if g.weight > 0.5:
                    n = o.vertex_groups[g.group].name
                    cnt[n] = cnt.get(n, 0) + 1
        print("MESH", o.name, len(o.data.vertices), cnt)
    if o.type == 'ARMATURE':
        print("BONES", [b.name for b in o.data.bones])
