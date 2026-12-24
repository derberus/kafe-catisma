# Sağlık malzemesi kullanırken eldeki eşyalar (kendi modellerimiz): igne (gövde + piston), sise (hap şişesi), kapak, rulo (sargı), sarim (kola dolanmış sargı, boyu 1 birim).
# Eşya ekseni +y; (0,0,0) avucun içi.  Kullanım: python -P build_tedavi.py <assets>
import sys, os, math, struct, numpy as np
from PIL import Image
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__))); import build_durbun as bd
bd.RENK[:] = [(238, 238, 234), (205, 205, 200), (150, 156, 164), (205, 226, 236), (232, 120, 40), (190, 30, 30), (40, 90, 170), (226, 220, 204)]
BEYAZ, GRI, METAL, CAM, SIVI, KIRMIZI, MAVI, BEZ = range(8); A = sys.argv[1]
im = Image.new('RGB', (128, 64)); a = np.zeros((64, 128, 3)); g = np.random.default_rng(1)
for i, c in enumerate(bd.RENK): a[i // 4 * 32:i // 4 * 32 + 32, i % 4 * 32:i % 4 * 32 + 32] = c
im = Image.fromarray((a + g.normal(0, 2.5, a.shape[:2])[..., None]).clip(0, 255).astype('u1'))
def yaz(n, P):
    b = b''.join(struct.pack('<ii', m, len(o.T)) + np.array(o.T, '<f4').tobytes() for m, o in P); open(f'{A}/models/{n}.mdl', 'wb').write(b'MDL1' + struct.pack('<i', len(P)) + b); im.save(f'{A}/models/{n}.jpg', quality=95, subsampling=0); print(n, [len(o.T) // 3 for _, o in P])
o = bd.M(); o.torna([(-.034, .0001), (-.034, .0165, BEYAZ), (-.031, .0165, BEYAZ), (-.031, .0098), (.030, .0098, CAM), (.030, .0104, BEYAZ), (.040, .0104, BEYAZ), (.046, .0040, BEYAZ), (.054, .0036, MAVI), (.054, .0011, METAL), (.098, .0008, METAL), (.102, .0001, METAL)], CAM, yon='y', n=12); o.torna([(-.008, .0100), (.028, .0100, SIVI)], SIVI, yon='y', n=12)
p = bd.M(); p.torna([(-.078, .0001), (-.078, .0120, BEYAZ), (-.074, .0120, BEYAZ), (-.074, .0042, BEYAZ), (-.030, .0042, BEYAZ)], BEYAZ, yon='y', n=12); yaz('igne', [(0, o), (20, p)])
o = bd.M(); o.torna([(-.046, .0001), (-.046, .0200, BEYAZ), (-.022, .0200, BEYAZ), (-.022, .0203, KIRMIZI), (.004, .0203, KIRMIZI), (.004, .0200, BEYAZ), (.026, .0200, BEYAZ), (.031, .0150, BEYAZ), (.040, .0150, BEYAZ), (.040, .0001, GRI)], BEYAZ, yon='y', n=16); yaz('sise', [(0, o)])
o = bd.M(); o.torna([(-.010, .0001), (-.010, .0178, MAVI), (.010, .0178, MAVI), (.010, .0001, MAVI)], MAVI, yon='y', n=16); yaz('kapak', [(0, o)])
o = bd.M(); o.torna([(-.030, .0070, GRI), (-.030, .0250, BEZ), (.030, .0250, BEYAZ), (.030, .0070, BEZ)], BEYAZ, yon='y', n=16); yaz('rulo', [(0, o)])
# sarım: üst üste binen turlar (dişli kesit), renk hafifçe değişir
o = bd.M(); L = [(0, .85, BEZ), (0, 1.0, BEZ)]
for i in range(7): L += [((i + .92) / 7, 1.03, BEYAZ if i % 2 else BEZ), ((i + 1) / 7, .985 if i < 6 else .85, GRI)]
o.torna(L, BEYAZ, yon='y', n=16); yaz('sarim', [(0, o)])
