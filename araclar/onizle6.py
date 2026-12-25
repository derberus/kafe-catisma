# Blender: haritanın (cityN.bin + mapN.json) göz hizasından resmi. blender -b --factory-startup --python onizle6.py -- <assets> <bin> <json> <çıkış önek> <gen> <yük> "x,y,z,yaw,pitch[,fov]" ...
# İndirilmiş dosya okumaz; yalnız denetim ve menü resmi içindir.
import bpy, sys, struct, json, math, numpy as np
A, BIN, JS, OUT, GW, GH = sys.argv[sys.argv.index('--') + 1:][:6]; KAM = sys.argv[sys.argv.index('--') + 7:]
bpy.ops.wm.read_factory_settings(use_empty=True); sc = bpy.context.scene; K = [tuple(map(float, k.split(','))) for k in KAM]; M = {}
def mat(t, yer=False):
    if (t, yer) in M: return M[t, yer]
    m = bpy.data.materials.new(t); m.use_nodes = True; N = m.node_tree.nodes; L = m.node_tree.links; N.clear(); o = N.new('ShaderNodeOutputMaterial'); b = N.new('ShaderNodeBsdfDiffuse'); vc = N.new('ShaderNodeVertexColor'); vc.layer_name = 'c'
    def im(n):
        i = N.new('ShaderNodeTexImage'); e = '.png' if n.startswith(('yaprak', 'isaret')) else '.jpg'; i.image = bpy.data.images.load(f'{A}/tex/{n}{e}', check_existing=True); return i
    def mix(tp, a, b_, f=None):
        x = N.new('ShaderNodeMix'); x.data_type = 'RGBA'; x.blend_type = tp; L.new(a, x.inputs['A']) if not isinstance(a, tuple) else setattr(x.inputs['A'], 'default_value', a); L.new(b_, x.inputs['B']); x.inputs['Factor'].default_value = 1.
        if f: L.new(f, x.inputs['Factor'])
        return x.outputs['Result']
    if t == 'su': b.inputs[0].default_value = (.05, .16, .2, 1); L.new(b.outputs[0], o.inputs[0]); M[t, yer] = m; return m
    i = im(t)
    if yer: s = N.new('ShaderNodeSeparateColor'); L.new(vc.outputs[0], s.inputs[0]); vb = N.new('ShaderNodeVertexColor'); vb.layer_name = 'b'; s2 = N.new('ShaderNodeSeparateColor'); L.new(vb.outputs[0], s2.inputs[0]); bz = N.new('ShaderNodeMath'); bz.operation = 'SUBTRACT'; L.new(s2.outputs[0], bz.inputs[0]); bz.inputs[1].default_value = 1.; rn = lambda q: (lambda x: (setattr(x.outputs[0], 'default_value', (*q, 1)), x.outputs[0])[1])(N.new('ShaderNodeRGB')); c = mix('MIX', mix('MIX', i.outputs[0], rn((.62, .42, .2)), s2.outputs[1]), im('toprak5').outputs[0], s.outputs[0]); c = mix('MIX', mix('MIX', c, rn((.75, .8, .88)), s2.outputs[0]), rn((.25, .5, .62)), bz.outputs[0]); c = mix('MIX', c, im('kum5').outputs[0], s.outputs[1])
    else: c = mix('MULTIPLY', i.outputs[0], vc.outputs[0])
    L.new(c, b.inputs[0])
    if t.startswith(('yaprak', 'isaret')):
        tr = N.new('ShaderNodeBsdfTransparent'); x = N.new('ShaderNodeMixShader'); g = N.new('ShaderNodeMath'); g.operation = 'GREATER_THAN'; g.inputs[1].default_value = .45; L.new(i.outputs[1], g.inputs[0]); L.new(g.outputs[0], x.inputs[0]); L.new(tr.outputs[0], x.inputs[1]); L.new(b.outputs[0], x.inputs[2]); L.new(x.outputs[0], o.inputs[0])
    else: L.new(b.outputs[0], o.inputs[0])
    M[t, yer] = m; return m
def ag(ad, P, I, U, C, m, Nn=None, BOL=None):
    me = bpy.data.meshes.new(ad); P = np.stack([P[:, 0], -P[:, 2], P[:, 1]], 1).astype('f4'); I = I.reshape(-1, 3); me.vertices.add(len(P)); me.vertices.foreach_set('co', P.ravel()); me.loops.add(I.size); me.loops.foreach_set('vertex_index', I.ravel().astype('i4')); me.polygons.add(len(I)); me.polygons.foreach_set('loop_start', np.arange(0, I.size, 3, dtype='i4')); me.update(calc_edges=True)
    u = me.uv_layers.new(name='u'); q = U[I.ravel()].astype('f4').copy(); q[:, 1] = 1 - q[:, 1]; u.data.foreach_set('uv', q.ravel()); c = me.color_attributes.new('c', 'FLOAT_COLOR', 'POINT'); c.data.foreach_set('color', np.c_[C, np.ones(len(C))].astype('f4').ravel())
    if BOL is not None: c = me.color_attributes.new('b', 'FLOAT_COLOR', 'POINT'); c.data.foreach_set('color', np.c_[BOL, np.ones((len(C), 2))].astype('f4').ravel())
    if Nn is not None: me.normals_split_custom_set_from_vertices(np.stack([Nn[:, 0], -Nn[:, 2], Nn[:, 1]], 1).astype('f4'))
    me.materials.append(m); ob = bpy.data.objects.new(ad, me); sc.collection.objects.link(ob); return ob
b = open(BIN, 'rb').read(); cty = b[:4] == b'CTY4'; o = 4; PR = []; n = struct.unpack_from('<i', b, o)[0]; o += 4; dt = np.dtype([('p', '<i2', 4), ('n', 'i1', 4), ('u', '<f4', 2), ('c', 'u1', 4)])
for _ in range(n):
    l = struct.unpack_from('<i', b, o)[0]; t = b[o + 4:o + 4 + l].decode(); o += 4 + l; f = struct.unpack_from('<i', b, o)[0]; bb = struct.unpack_from('<6f', b, o + 4); o += 28; ox = oz = 0.; as_ = -1
    if cty: ox, oz, as_ = struct.unpack_from('<2fi', b, o); o += 12
    if as_ >= 0: v, I = PR[as_]
    else: nv, ni = struct.unpack_from('<2i', b, o); o += 8; v = np.frombuffer(b, dt, nv, o); o += nv * 24; I = np.frombuffer(b, '<u2', ni, o); o += (ni + ni % 2) * 2
    PR.append((v, I))
    d = min(math.hypot(max(0, bb[0] - k[0], k[0] - bb[3]), max(0, bb[2] - k[2], k[2] - bb[5])) for k in K); hy = min(k[1] for k in K) > 20
    if f == (7 if hy else 25): continue
    if f in (11, 21, 22) and not (f == 22 and hy) or f == 12 and not hy or f == 13 and hy or f in (8, 10, 20, 24) and (d > 45 or hy): continue
    P = v['p'][:, :3] / (20. if f in (5, 6, 7, 25) else 200.) + (ox, 0, oz)
    if f in (7, 25) and v['u'][0, 0] > 500: BOL = v['u'] - 1000.; v = dict(p=v['p'], n=v['n'], u=P[:, [0, 2]] / 4., c=v['c'])
    else: BOL = None
    ag(t, P, I, v['u'], v['c'][:, :3] / 255. * (1.3 if f not in (7, 25) else 1.), mat(t, f in (7, 25)), v['n'][:, :3] / 127. if f in (1, 7, 8, 12, 13, 25) else None, BOL)
J = json.load(open(JS)); T = {}
for q in J['boxes']:
    x0, y0, z0, x1, y1, z1, c, m = q[:8]
    if q[8] == 2: continue
    i = int(m - 20 + .5); nm, s = J['tex'][i]; col = [((int(c) >> k) & 255) / 200. for k in (16, 8, 0)]; L = T.setdefault(nm, ([], [], [], []))
    for a, e in (((x0, y0, z1), (x1, y1, z1)), ((x1, y0, z0), (x0, y1, z0)), ((x1, y0, z1), (x1, y1, z0)), ((x0, y0, z0), (x0, y1, z1))): k = sum(map(len, L[0])); w = abs(e[0] - a[0]) + abs(e[2] - a[2]); L[0].append([(a[0], y0, a[2]), (e[0], y0, e[2]), (e[0], y1, e[2]), (a[0], y1, a[2])]); L[1].append(np.array([0, 1, 2, 0, 2, 3]) + k); L[2].append([(0, -y0 / s), (w / s, -y0 / s), (w / s, -y1 / s), (0, -y1 / s)]); L[3].append([col] * 4)
    for y in (y0, y1): k = sum(map(len, L[0])); L[0].append([(x0, y, z0), (x1, y, z0), (x1, y, z1), (x0, y, z1)]); L[1].append(np.array([0, 1, 2, 0, 2, 3]) + k); L[2].append([(x0 / s, z0 / s), (x1 / s, z0 / s), (x1 / s, z1 / s), (x0 / s, z1 / s)]); L[3].append([col] * 4)
for nm, L in T.items(): ag(nm, np.vstack(L[0]).astype(float), np.concatenate(L[1]), np.vstack(L[2]), np.vstack(L[3]), mat(nm))
w = bpy.data.worlds.new('w'); sc.world = w; w.use_nodes = True; w.node_tree.nodes['Background'].inputs[0].default_value = (.55, .68, .85, 1); w.node_tree.nodes['Background'].inputs[1].default_value = .9
s = bpy.data.lights.new('g', 'SUN'); s.energy = 3.6; s.color = (1, .95, .86); s.angle = .01; so = bpy.data.objects.new('g', s); sc.collection.objects.link(so); import mathutils; so.rotation_euler = mathutils.Vector((-.5145, .4322, -.7409)).to_track_quat('-Z', 'Y').to_euler()
sc.render.engine = 'BLENDER_EEVEE'; sc.eevee.taa_render_samples = 24; sc.view_settings.view_transform = 'Standard'; sc.render.resolution_x = int(GW); sc.render.resolution_y = int(GH); sc.render.image_settings.file_format = 'JPEG'
for i, k in enumerate(K):
    c = bpy.data.cameras.new('k'); c.angle = math.radians(k[5] if len(k) > 5 else 85); c.clip_end = 2500; c.clip_start = .05; o = bpy.data.objects.new('k', c); sc.collection.objects.link(o); o.location = (k[0], -k[2], k[1]); a, e = math.radians(k[3]), math.radians(k[4]); o.rotation_euler = mathutils.Vector((math.sin(a) * math.cos(e), math.cos(a) * math.cos(e), math.sin(e))).to_track_quat('-Z', 'Y').to_euler(); sc.camera = o; sc.render.filepath = f'{OUT}{i}.jpg'; bpy.ops.render.render(write_still=True)
