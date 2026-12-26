# Oyundaki askerin duruşunu bilgisayarda çizer: SkinModel (Models.kt) ve Durus.pose'un el/gövde hesabının aynısı, üstüne silah.
# Kullanım: blender -b --factory-startup -P onizle_asker.py -- <assets/models> <çıktı.jpg> <sahne listesi.json>
# Sahne: {"klip","t","silah","bendE","bendD","aim","carry"(0..1),"run"(0..1),"sol"(düzeltme payı),"kam":[yaw,pitch,uzaklık],"bak":[x,y,z]}
import sys, struct, json, math, numpy as np
from math import sin, cos, radians
SILAH = {0: 'm1911', 1: 'mp5', 2: 'ak47', 3: 'pm12', 4: 'm700', 6: 'tec9', 7: 'mac10', 8: 'bullpup', 9: 'm14', 20: 'zk17', 21: 'sm12', 22: 'kr7', 23: 'sp8', 24: 'kuzgun'}
GY = {0: -.01, 1: -.045, 2: -.02, 3: -.03, 6: .015, 7: .03, 8: -.01, 9: -.01}; GZ = {0: .075, 1: .055, 2: .2, 3: .195, 4: .265, 6: .1, 7: .015, 8: .035, 9: .305}
for _k in range(5): GY[20 + _k] = GY.get(_k, 0); GZ[20 + _k] = GZ[_k]
HOLD = {21: '_m', 22: '_r', 23: '_g', 24: '_s', 1: '_m', 8: '_m', 2: '_r', 9: '_r', 3: '_g', 4: '_s'}
def oku_skn(p):
    b = open(p, 'rb').read(); nv, nb, ni, nc = struct.unpack_from('<4i', b, 4); lod = struct.unpack_from('<3i', b, 20); gr = struct.unpack_from('<36i', b, 32); o = 176
    V = np.frombuffer(b, '<f4', nv * 19, o).reshape(nv, 19).astype(float); o += nv * 76; I = np.frombuffer(b, '<u2', ni, o).astype(int); o += ni * 2; K = {}
    for _ in range(nc):
        L = struct.unpack_from('<i', b, o)[0]; n = b[o + 4:o + 4 + L].decode(); o += 4 + L; nf, fps = struct.unpack_from('<if', b, o); o += 8
        M = np.frombuffer(b, '<f4', nf * nb * 12, o).reshape(nf, nb, 3, 4); o += nf * nb * 48; G = np.frombuffer(b, '<f4', nf * 12, o).reshape(nf, 3, 4); o += nf * 48; K[n] = (M, G, fps)
    return V, I, gr, K
def oku_mdl(p):
    b = open(p, 'rb').read(); n = struct.unpack_from('<i', b, 4)[0]; o = 8; P = []
    for _ in range(n):
        m, c = struct.unpack_from('<ii', b, o); o += 8; l = None
        if b[3:4] == b'2': l = struct.unpack_from('<3i', b, o); o += 12
        v = np.frombuffer(b, '<f4', c * 8, o).reshape(c, 8).astype(float); o += c * 32
        ix = np.frombuffer(b, '<u2', sum(l), o).astype(int)[:l[0]] if l else np.arange(c)
        if l: o += sum(l) * 2
        P.append((m, v, ix.reshape(-1, 3)))
    return P
E = lambda m: np.vstack([m, [0, 0, 0, 1.]])
def don(R, p): M = np.eye(4); M[:3, :3] = R; p = np.asarray(p, float); M[:3, 3] = p - R @ p; return M
def Rx(a): c, s = cos(a), sin(a); return np.array([[1, 0, 0], [0, c, -s], [0, s, c]])
def Ry(a): c, s = cos(a), sin(a); return np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]])
def Rz(a): c, s = cos(a), sin(a); return np.array([[c, -s, 0], [s, c, 0], [0, 0, 1]])
class Isk:   # SkinModel
    def __init__(s, M, G): s.m = [E(q) for q in M]; s.g = E(G)
    def j(s, j, x, y, z): return (s.m[j] @ (x, y, z, 1))[:3]
    def bend(s, e, d, y, head=.75, look=.8):
        for i, (jy, jz, k) in enumerate(((1.02, 0, .40), (1.187, -.004, .32), (1.32, -.007, .28))):
            r = don(Ry(-d * k) @ Rx(-e * k) @ Rz(-y * k), s.j(i + 1, 0, jy, jz)); s.m[i + 1:14] = [r @ q for q in s.m[i + 1:14]]; s.g = r @ s.g
        r = don(Ry(d * look * .4) @ Rx(e * head * .4), s.j(4, 0, 1.52, 0)); s.m[4] = r @ s.m[4]; s.m[5] = r @ s.m[5]
        r = don(Ry(d * look * .5) @ Rx(e * head * .8), s.j(5, 0, 1.60, 0)); s.m[5] = r @ s.m[5]
    def aim(s, a):
        p = s.j(2, 0, 1.187, -.004); r = don(Rx(a), p); s.m[3:14] = [r @ q for q in s.m[3:14]]; s.m[2] = don(Rx(a / 2), p) @ s.m[2]; s.g = r @ s.g
    def ik(s, sol, h, keep, k=1., by=None):
        c, sg = (7, -1) if sol else (11, 1); el = s.m[c + 2].copy(); S = s.j(c, sg * .212, 1.465, .065); D = s.j(c + 1, sg * .463, 1.465, .073); H = s.j(c + 2, sg * .706, 1.465, .065)
        a, b = np.linalg.norm(S - D), np.linalg.norm(D - H); t = np.asarray(h, float) - S; l = np.linalg.norm(t); d = min(max(l, abs(a - b) + .02), a + b - .004); t = t / l
        n = D - S + np.array([sg * .10 * k, -.22 * k, 0]); n = n - t * (n @ t); n /= np.linalg.norm(n); x = (a * a - b * b + d * d) / 2 / d; e = t * x + n * math.sqrt(max(0, a * a - x * x))
        r = don(sw(D - S, e), S); s.m[c:c + 3] = [r @ q for q in s.m[c:c + 3]]; D = s.j(c + 1, sg * .463, 1.465, .073); H = s.j(c + 2, sg * .706, 1.465, .065)
        r = don(sw(H - D, S + t * d - D), D); s.m[c + 1:c + 3] = [r @ q for q in s.m[c + 1:c + 3]]
        if keep: s.m[c + 2] = (by if by is not None else np.eye(4)) @ el; s.m[c + 2][:3, 3] += S + t * d - s.j(c + 2, sg * .706, 1.465, .065)
        return l / (a + b)
    def carry(s, P, X, Y, Z, k=1., L=1.):
        C = s.j(3, 0, 1.32, -.007); H = s.j(13, .706, 1.465, .065); t = H + (C + P - H) * k; S = s.j(11, .212, 1.465, .065); t = S + (t - S) * min(1, .47 / np.linalg.norm(t - S)); R = Ry(radians(Y * k)) @ Rx(radians(X * k)) @ Rz(radians(Z * k)); o = np.eye(4); o[:3, :3] = R; o[:3, 3] = t - R @ H
        l = s.j(9, -.706, 1.465, .065); s.ik(False, t, True, 1., o); u = 0; s.g = o @ s.g
        if L > 0:
            g = (o @ np.r_[l, 1])[:3]; S = s.j(7, -.212, 1.465, .065); n = 0; b = s.g[:3, 2]
            while np.linalg.norm(g - S) > .465 and n < 9: g = g + b * .025; n += 1   # kol yetişmiyorsa el kundakta geriye kayar
            u = s.ik(True, l + (g - l) * L, True, 2.5, o if L > .99 else don(o[:3, :3], g)) if L > .01 else 0; u = (round(u, 2), n)
        return u
def sw(a, b):
    a, b = a / np.linalg.norm(a), b / np.linalg.norm(b); v = np.cross(a, b); c = a @ b; K = np.array([[0, -v[2], v[1]], [v[2], 0, -v[0]], [-v[1], v[0], 0]]); return np.eye(3) + K + K @ K / max(.02, 1 + c)
def derile(V, m):
    J, W = V[:, 9:13].astype(int), V[:, 13:17]; A = np.array(m)[:, :3]; P = np.c_[V[:, :3], np.ones(len(V))]; o = np.zeros((len(V), 3)); n = np.zeros((len(V), 3))
    for k in range(4): B = A[J[:, k]]; o += W[:, k:k + 1] * np.einsum('nij,nj->ni', B, P); n += W[:, k:k + 1] * np.einsum('nij,nj->ni', B[:, :, :3], V[:, 3:6])
    return o, n
PORT = np.array([.13, -.20, -.23, 4, 70, -8]); PRUN = np.array([.15, -.17, -.24, 0, 64, -8]); LOW = np.array([.04, -.15, -.23, -38, 6, 0]); LRUN = np.array([.22, -.26, -.10, -50, 15, 0])
SOLK = np.array([[-.182, -.083, .092], [-.031, .005, -.14], [.016, -.047, .051]])
def durus(K, q):
    w = q['silah']; ad = q['klip'] + HOLD.get(w, ''); M, G, fps = K[ad]; f = int(q.get('t', 0) * len(M)) % len(M); s = Isk(M[f], G[f]); u = 0
    be, bd, by = q.get('bendE', 0), q.get('bendD', 0), q.get('bendY', 0)
    if be or bd or by: s.bend(be, bd, by)
    if q.get('aim'): s.aim(q['aim'])
    if q.get('carry'):
        kisa = w in (0, 6, 7, 20); r = q.get('run', 0.)
        e = max(0, min(1, (r - .35) / .65)); e = e * e * (3 - 2 * e); lean = math.degrees(be)
        if kisa: c = LOW + (LRUN - LOW) * e; c[3] += lean * .6 * e
        else: c = PORT + (PRUN - PORT) * e; c[3] = 4 * (1 - e) + (-20 + lean) * e
        u = s.carry(c[:3], *c[3:], q['carry'], 1. - e if kisa else 1.)
        if kisa and e > 0:
            a = q.get('t', 0) * 2 * math.pi; h = s.j(3, 0, 1.32, -.007) + SOLK.T @ (1, cos(a), sin(a)); H = s.j(9, -.706, 1.465, .065); s.ik(True, H + (h - H) * e, False, e)
    return s, u
if __name__ == '__main__' and 'onizle_asker' in ' '.join(sys.argv):
    import bpy; from mathutils import Matrix, Vector
    A, out, js = sys.argv[sys.argv.index('--') + 1:][:3]; Q = json.load(open(js)); T = q0 = Q[0].get('takim', 1); V, I, gr, K = oku_skn(f'{A}/soldier.skn'); V1, I1, gr1, _ = oku_skn(f'{A}/soldier2.skn'); bpy.ops.wm.read_factory_settings(use_empty=True); sc = bpy.context.scene
    sc.render.engine = 'BLENDER_EEVEE' if 'BLENDER_EEVEE' in [e.identifier for e in type(sc.render).bl_rna.properties['engine'].enum_items] else 'BLENDER_EEVEE_NEXT'
    W = Q[0].get('boy', 480); sc.render.resolution_x = sc.render.resolution_y = W; sc.view_settings.view_transform = 'Standard'; sc.render.image_settings.file_format = 'PNG'
    wo = bpy.data.worlds.new('w'); sc.world = wo; wo.use_nodes = True; wo.node_tree.nodes['Background'].inputs[0].default_value = (.55, .6, .68, 1); g = bpy.data.lights.new('g', 'SUN'); g.energy = 2.6; go = bpy.data.objects.new('g', g); sc.collection.objects.link(go); go.rotation_euler = (radians(42), radians(18), radians(150))
    cam = bpy.data.cameras.new('c'); co = bpy.data.objects.new('c', cam); sc.collection.objects.link(co); sc.camera = co; cam.clip_start = .03; MAT = {}
    def malz(im, yol=None):
        if im not in MAT: m = bpy.data.materials.new(im); m.use_nodes = True; n = m.node_tree; b = next(x for x in n.nodes if x.type == 'BSDF_PRINCIPLED'); t = n.nodes.new('ShaderNodeTexImage'); t.image = bpy.data.images.load(yol or f'{A}/{im}.jpg'); n.links.new(t.outputs[0], b.inputs['Base Color']); b.inputs['Roughness'].default_value = .8; MAT[im] = m
        return MAT[im]
    B = np.array([[1, 0, 0], [0, 0, -1], [0, 1, 0]])   # oyun y yukarı -> blender z yukarı
    def ag(P, F, U, im, yol=None):
        me = bpy.data.meshes.new('m'); me.from_pydata((P @ B.T).tolist(), [], F.tolist()); u = me.uv_layers.new(); u.data.foreach_set('uv', np.c_[U[:, 0], 1 - U[:, 1]][F.ravel()].ravel()); me.polygons.foreach_set('use_smooth', [True] * len(F)); me.materials.append(malz(im, yol)); me.validate(); o = bpy.data.objects.new('m', me); sc.collection.objects.link(o); return o
    R = []
    for n, q in enumerate(Q):
        s, u = durus(K, q); O = []; VV, II, g_ = (V, I, gr) if q.get('takim', 1) == 0 else (V1, I1, gr1); gv = q.get('govde'); VV, II, g_ = oku_skn(gv + '.skn')[:3] if gv else (VV, II, g_); p, _ = derile(VV, s.m); st = np.r_[0, np.cumsum(g_)]; kit = q.get('takim', 1)
        for a, b in q['obek'] if gv else ((0, 3), (6, 7) if kit == 0 else (4, 5), (10, 11) if kit == 0 else (8, 9)): O.append(ag(p, II[st[a]:st[b]].reshape(-1, 3), VV[:, 17:19], gv or ('asker' if kit == 0 else 'asker2'), gv and gv + '.jpg'))
        w = q['silah']; gm = oku_mdl(f'{A}/{SILAH[w]}.mdl') if w in SILAH else []; L = s.g.copy(); L[:3, 3] += L[:3, :3] @ (0, -GY.get(w, 0), -GZ.get(w, 0))
        for m, v, F in gm: O.append(ag(v[:, :3] @ L[:3, :3].T + L[:3, 3], F, v[:, 6:8], SILAH[w]))
        if u: print('uzanma', q['klip'], w, u)
        for kam in q['kam']:
            y, pt, d = kam[:3]; c = np.array(kam[3:6] if len(kam) > 3 else q.get('bak', [0, 1.25, -.2]), float); e = c + d * np.array([sin(radians(y)) * cos(radians(pt)), sin(radians(pt)), -cos(radians(y)) * cos(radians(pt))]); f = Vector((B @ (c - e)).tolist()); co.location = Vector((B @ e).tolist()); co.rotation_euler = f.to_track_quat('-Z', 'Y').to_euler(); cam.angle = radians(38)
            p_ = f'{out}.{len(R)}.png'; sc.render.filepath = p_; bpy.ops.render.render(write_still=True); R.append(p_)
        for o in O: bpy.data.objects.remove(o)
    ims = []
    for p_ in R: i = bpy.data.images.load(p_); a = np.empty(W * W * 4, 'f'); i.pixels.foreach_get(a); ims.append(a.reshape(W, W, 4)[::-1])
    k = Q[0].get('sutun', 4); ims += [np.ones((W, W, 4), 'f')] * (-len(ims) % k); a = np.vstack([np.hstack(ims[i:i + k]) for i in range(0, len(ims), k)])[::-1]; i = bpy.data.images.new('o', a.shape[1], a.shape[0]); i.pixels.foreach_set(a.ravel()); i.filepath_raw = out; i.file_format = 'JPEG'; i.save()
