# Blender yardımcı modülü: .skn / .mdl dosyalarını oyunun ekseninde (x sağ, y yukarı, -z ileri) yükler ve çizer.
# Kullanım: blender -b --factory-startup --python gscene.py -- <sahne.json>
# sahne: {"dir": models, "shots": [{"out","w","h","eye":[3],"look":[3],"fov" | "ortho", "cam":4x4?, "items":[{"mdl","M","roles"?}|{"skn","clip","frame","M","arms"?,"tint"?}]}]}
import bpy, json, os, struct, sys, math
import numpy as np
from mathutils import Matrix, Vector

ARM = [8, 9, 12, 13]

def load_skn(path):
    b = open(path, 'rb').read()
    # SKN2: doku koordinatlı, üç ayrıntı kademeli asker (ilk kademe çizilir)
    nv, nb, ni, nc = struct.unpack_from('<iiii', b, 4); iki = b[:4] == b'SKN2'; off = 32 if iki else 20; w = 19 if iki else 17
    V = np.frombuffer(b, '<f4', nv * w, off).reshape(nv, w).astype(float); off += nv * w * 4
    I = np.frombuffer(b, '<u2', ni, off).astype(int); I = (I[:struct.unpack_from('<i', b, 20)[0]] if iki else I).reshape(-1, 3); off += ni * 2
    clips = {}
    for _ in range(nc):
        L = struct.unpack_from('<i', b, off)[0]; off += 4
        n = b[off:off + L].decode(); off += L
        nf, fps = struct.unpack_from('<if', b, off); off += 8
        M = np.frombuffer(b, '<f4', nf * nb * 12, off).reshape(nf, nb, 3, 4).astype(float); off += nf * nb * 48
        G = np.frombuffer(b, '<f4', nf * 12, off).reshape(nf, 3, 4).astype(float); off += nf * 48
        clips[n] = (M, np.concatenate([G, np.tile([[[0, 0, 0, 1.]]], (nf, 1, 1))], 1))
    return dict(V=V, I=I, clips=clips)

def skin(s, M):
    V = s['V']; J = V[:, 9:13].astype(int); W = V[:, 13:17]
    ph = np.hstack([V[:, :3], np.ones((len(V), 1))]); o = np.zeros((len(V), 3))
    for k in range(4): o += W[:, k:k + 1] * np.einsum('nij,nj->ni', M[J[:, k]], ph)
    return o

def load_mdl(path):
    b = open(path, 'rb').read(); n = struct.unpack_from('<i', b, 4)[0]; o = 8; P = []
    for _ in range(n):
        m, c = struct.unpack_from('<ii', b, o); o += 8
        P.append((m, np.frombuffer(b, '<f4', c * 8, o).reshape(-1, 8).astype(float))); o += c * 32
    return P

def add_mesh(pos, tris, uv, img, M):
    me = bpy.data.meshes.new('m')
    me.from_pydata([tuple(p) for p in pos], [], [tuple(map(int, t)) for t in tris])
    ul = me.uv_layers.new(); ul.data.foreach_set('uv', np.asarray(uv, float).ravel())
    ob = bpy.data.objects.new('o', me); bpy.context.scene.collection.objects.link(ob)
    mat = bpy.data.materials.new('m'); mat.use_nodes = True
    nd = mat.node_tree.nodes.new('ShaderNodeTexImage'); nd.image = img
    mat.node_tree.nodes.active = nd
    me.materials.append(mat); ob.matrix_world = Matrix([list(map(float, r)) for r in M])
    return ob

def color_img(cols):
    n = len(cols); w = 256; h = (n + w - 1) // w
    px = np.ones((h * 2, w * 2, 4), 'f4')
    for i, c in enumerate(cols):
        y, x = divmod(i, w); px[y * 2:y * 2 + 2, x * 2:x * 2 + 2, :3] = np.clip(c, 0, 1)
    im = bpy.data.images.new('c', w * 2, h * 2); im.pixels.foreach_set(px.ravel()); im.update()
    i = np.arange(n); uv = np.stack([(i % w + .5) / w, (i // w + .5) / h], 1)
    return im, np.repeat(uv, 3, 0)

def render(scene):
    D = scene['dir']; skn0 = load_skn(scene.get('skn', D + '/soldier.skn')); cache = {}
    for sh in scene['shots']:
        bpy.ops.wm.read_factory_settings(use_empty=True)
        sc = bpy.context.scene
        for it in sh['items']:
            M = np.array(it.get('M', np.eye(4)), float)
            if 'mdl' in it:
                n = it['mdl']; P = load_mdl(D + '/' + n + '.mdl')
                img = bpy.data.images.load(os.path.abspath(D + '/' + n + '.jpg'))
                for m, A in P:
                    if 'roles' in it and m // 10 not in it['roles']: continue
                    uv = A[:, 6:8].copy(); uv[:, 1] = 1 - uv[:, 1]
                    add_mesh(A[:, :3], np.arange(len(A)).reshape(-1, 3), uv, img, M)
            else:
                if 'skn' in it: skn = cache.setdefault(it['skn'], None) or load_skn(it['skn']); cache[it['skn']] = skn
                else: skn = skn0
                C, G = skn['clips'][it['clip']]; f = it.get('frame', 0) % len(C)
                pos = skin(skn, C[f]); I = skn['I']; V = skn['V']
                if it.get('arms'):
                    J = V[:, 9:13].astype(int); aw = (np.isin(J, ARM) * V[:, 13:17]).sum(1); I = I[(aw[I] > .5).all(1)]
                im, uv = color_img(V[:, 6:9][I].mean(1) * 1.3)
                add_mesh(pos, I, uv, im, M)
        cam = bpy.data.cameras.new('c'); co = bpy.data.objects.new('c', cam); sc.collection.objects.link(co); sc.camera = co
        e = Vector(sh['eye']); d = Vector(sh['look']) - e
        z = -d.normalized(); u = Vector(sh.get('up', (0, 1, 0))); x = u.cross(z).normalized(); y = z.cross(x)
        co.matrix_world = Matrix(((x.x, y.x, z.x, e.x), (x.y, y.y, z.y, e.y), (x.z, y.z, z.z, e.z), (0, 0, 0, 1)))
        cam.clip_start = 0.005; cam.clip_end = 100
        if 'ortho' in sh: cam.type = 'ORTHO'; cam.ortho_scale = sh['ortho']
        else: cam.sensor_fit = 'VERTICAL'; cam.angle = math.radians(sh['fov'])
        sc.render.engine = 'BLENDER_WORKBENCH'; sc.display.shading.color_type = 'TEXTURE'; sc.display.shading.light = 'STUDIO'
        sc.render.resolution_x = sh.get('w', 640); sc.render.resolution_y = sh.get('h', 400)
        sc.render.film_transparent = False
        sc.world = bpy.data.worlds.new('w'); sc.world.color = (0.35, 0.42, 0.5)
        sc.render.filepath = os.path.abspath(sh['out']); bpy.ops.render.render(write_still=True)

if __name__ == '__main__' and '--' in sys.argv and sys.argv[-1].endswith('.json'):
    render(json.load(open(sys.argv[-1])))
