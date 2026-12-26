# Araçta birinci şahıs görüntüsü ve sürücünün elleri (Arac.kt'deki yerlerle): blender -b --factory-startup -P onizle_surucu.py -- <assets/models> <çıktı.jpg> <sahneler.json>
# Sahne: {"arac":"car_cip","don":direksiyon derecesi (sağ artı),"hiz":0..1,"devir":0..1,"goz":[x,y,z] (araç uzayı),"egim":derece,"acik":0/1,"dis":[yaw,pitch,uzaklık] (dışarıdan)}
import sys, os, json, math, numpy as np
sys.path.append(os.path.dirname(os.path.abspath(__file__))); from onizle_asker import *
import bpy; from mathutils import Matrix, Vector
A, out, js = sys.argv[sys.argv.index('--') + 1:][:3]; Q = json.load(open(js)); V, I, gr, K = oku_skn(f'{A}/soldier.skn')
OT = dict(car_cip=(.36, .20, -.10), car_buggy=(.27, 0, 0), motor=(0, 0, 0)); PAN = dict(car_cip=((.36, 1.235, .47), .35, .075), car_buggy=((.27, 1.02, .53), .40, .075), motor=((0, 1.085, .425), .62, .045)); DIR = dict(car_cip=(.36, 1.20, .10), car_buggy=(.27, 1.0, .20))
bpy.ops.wm.read_factory_settings(use_empty=True); sc = bpy.context.scene; sc.render.engine = 'BLENDER_EEVEE'; W, H = 960, 470; sc.render.resolution_x, sc.render.resolution_y = W, H; sc.view_settings.view_transform = 'Standard'
wo = bpy.data.worlds.new('w'); sc.world = wo; wo.use_nodes = True; wo.node_tree.nodes['Background'].inputs[0].default_value = (.6, .66, .75, 1); g = bpy.data.lights.new('g', 'SUN'); g.energy = 2.4; go = bpy.data.objects.new('g', g); sc.collection.objects.link(go); go.rotation_euler = (radians(40), radians(20), radians(30))
cam = bpy.data.cameras.new('c'); co = bpy.data.objects.new('c', cam); sc.collection.objects.link(co); sc.camera = co; cam.clip_start = .08; MAT = {}; B = np.array([[1, 0, 0], [0, 0, -1], [0, 1, 0]])
def malz(im):
    if im not in MAT: m = bpy.data.materials.new(im); m.use_nodes = True; n = m.node_tree; b = next(x for x in n.nodes if x.type == 'BSDF_PRINCIPLED'); t = n.nodes.new('ShaderNodeTexImage'); t.image = bpy.data.images.load(f'{A}/{im}.jpg'); n.links.new(t.outputs[0], b.inputs['Base Color']); b.inputs['Roughness'].default_value = .8; MAT[im] = m
    return MAT[im]
def ag(P, F, U, im):
    me = bpy.data.meshes.new('m'); me.from_pydata((P @ B.T).tolist(), [], F.tolist()); u = me.uv_layers.new(); u.data.foreach_set('uv', np.c_[U[:, 0], 1 - U[:, 1]][F.ravel()].ravel()); me.polygons.foreach_set('use_smooth', [True] * len(F)); me.materials.append(malz(im)); o = bpy.data.objects.new('m', me); sc.collection.objects.link(o); return o
def eks(n, a, p): n = np.asarray(n, float) / np.linalg.norm(n); x, y, z = n; C = np.array([[0, -z, y], [z, 0, -x], [-y, x, 0]]); return don(np.eye(3) + math.sin(a) * C + (1 - math.cos(a)) * C @ C, p)
R = []
for q in Q:
    ad = q['arac']; O = []; s_ = radians(q.get('don', 0)); mo = ad == 'motor'; pan, eg, dx = PAN[ad]; n = np.array([0, sin(eg), -cos(eg)]) if not mo else np.array([0, cos(eg), -sin(eg)]); X = eks((0, .916, -.401), -s_, (0, 1.0, .415)) if mo else eks((0, .45, -1), -s_, DIR[ad])
    for m, v, F in oku_mdl(f'{A}/{ad}.mdl'):
        r = m // 10
        if (r == 2 and not q.get('dis')) or (q.get('acik') and (r == 7 or m == 21)): continue
        T = np.eye(4)
        if r == 8 or mo and r in (5, 7): T = X
        if m == 92: T = X
        elif r == 9: k = q.get('hiz', 0) if m == 90 else q.get('devir', 0); T = (X if mo else T) @ eks(n, radians(135 - 270 * k), np.array(pan) + [dx if m == 90 else -dx, 0, 0])
        O.append(ag((np.c_[v[:, :3], np.ones(len(v))] @ T.T)[:, :3], F, v[:, 6:8], ad))
    M, G, _ = K['surus' if mo else 'surus2']; s = Isk(M[0], G[0]); el = max(-55, min(55, q.get('don', 0))) if not mo else q.get('don', 0); a = -radians(el)
    D = eks((0, .916, .401), a, (0, 1.0 / .96, -.415 / .96)) if mo else eks((0, .45, 1), a, (0, 1.0 / .96, -.20 / .96))
    for sol in (True, False): h = s.j(9 if sol else 13, -.706 if sol else .706, 1.465, .065); print(ad, q.get('don'), 'uzanma', round(s.ik(sol, ((E := D if mo else eks((0, .45, 1), a + (-.56 if sol else .56), (0, 1.0 / .96, -.20 / .96))) @ np.r_[h, 1])[:3], True, .6, E), 2))
    if not q.get('dis'):
        b = s.j(4, 0, 1.50, .02); s.m[5] = np.zeros((4, 4)); s.m[5][:3, 3] = b; s.m[4] = s.m[5].copy()
    p, _ = derile(V, s.m); p = p * [-.96, .96, -.96] + OT[ad]; st = np.r_[0, np.cumsum(gr)]
    for a_, b_ in ((0, 2),) if not q.get('dis') else ((0, 3), (6, 7)): O.append(ag(p, I[st[a_]:st[b_]].reshape(-1, 3), V[:, 17:19], 'asker'))
    if q.get('dis'):
        y, pt, d = q['dis']; c = np.array(OT[ad]) + [0, 1.1, .1]; e = c + d * np.array([sin(radians(y)) * cos(radians(pt)), sin(radians(pt)), cos(radians(y)) * cos(radians(pt))]); f = c - e; cam.angle_y = radians(40)
    else: e = np.array(q['goz'], float); t = radians(q['egim']); f = np.array([0, sin(t), cos(t)]); cam.sensor_fit = 'VERTICAL'; cam.angle_y = radians(q.get('fov', 56))
    co.location = Vector((B @ e).tolist()); co.rotation_euler = Vector((B @ f).tolist()).to_track_quat('-Z', 'Y').to_euler(); p_ = f'{out}.{len(R)}.png'; sc.render.filepath = p_; bpy.ops.render.render(write_still=True); R.append(p_)
    for o in O: bpy.data.objects.remove(o)
ims = []
for p_ in R: i = bpy.data.images.load(p_); a = np.empty(W * H * 4, 'f'); i.pixels.foreach_get(a); ims.append(a.reshape(H, W, 4)[::-1])
ims += [np.ones((H, W, 4), 'f')] * (-len(ims) % 2); a = np.vstack([np.hstack(ims[i:i + 2]) for i in range(0, len(ims), 2)])[::-1]; i = bpy.data.images.new('o', a.shape[1], a.shape[0]); i.pixels.foreach_set(a.ravel()); i.filepath_raw = out; i.file_format = 'JPEG'; i.save()
