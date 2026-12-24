# Askerin havadaki duruşları: "fall" (yüzükoyun serbest düşüş), "chute" (paraşütte dik asılı), "dalis" (baş aşağı dik düşüş: kollar gövdeye yapışık, bacaklar düz; gövdeyi Renderer başaşağı çevirir), "glide" (paraşütte yatay süzülme; gövdeyi Renderer yatırır) ve "land" (yere değince çöküp doğrulma). Tekrar çalıştırılabilir.
# Kullanım: python -P hava_klipleri.py <soldier.skn>      olum_klipleri.py'den SONRA çalıştırılmalı.
import os
src = open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'olum_klipleri.py'), encoding='utf8').read().split('# Sırt çantası')[0]
a = "K = [k for k in K if not (k[0].startswith('death') and k[0] != 'death')]"; assert src.count(a) == 1
exec(src.replace(a, "K = [k for k in K if k[0] not in ('fall', 'chute', 'land', 'glide', 'dalis')]"))
DUS = {'kalca': (-78, 0, 0), 'bel': (12, 0, 0), 'gogus': (12, 0, 0), 'kafa': (34, 0, 0), 'kolL': (0, -14, -24), 'dirL': (0, -52, -30), 'kolR': (0, 14, 24), 'dirR': (0, 52, 30), 'butL': (-6, 0, -16), 'butR': (-6, 0, 16), 'dizL': (-46, 0, 0), 'dizR': (-46, 0, 0), 'ayakL': (-30, 0, 0), 'ayakR': (-30, 0, 0)}
klip('fall', [(0, DUS, (0, 0)), (.5, {'kalca': (-80, 0, 5), 'kolL': (0, -10, -32), 'dizR': (-54, 0, 0)}, (0, 0)), (1., {'kalca': (-76, 0, -4), 'kolL': (0, -14, -22), 'kolR': (0, 10, 32), 'dizR': (-42, 0, 0), 'dizL': (-54, 0, 0)}, (0, 0)), (1.5, DUS, (0, 0))], 1.5)
DA = {'kalca': (-86, 0, 0), 'bel': (2, 0, 0), 'gogus': (2, 0, 0), 'kafa': (16, 0, 0), 'kolL': (10, -10, 62), 'dirL': (0, -10, 6), 'kolR': (10, 10, -62), 'dirR': (0, 10, -6), 'butL': (0, 0, -4), 'butR': (0, 0, 4), 'dizL': (-10, 0, 0), 'dizR': (-14, 0, 0), 'ayakL': (-44, 0, 0), 'ayakR': (-44, 0, 0)}
klip('dalis', [(0, DA, (0, 0)), (.35, {'kolL': (12, -8, 58), 'dizR': (-8, 0, 0), 'butL': (2, 0, -6)}, (0, 0)), (.8, {'kolR': (12, 8, -58), 'dizL': (-16, 0, 0), 'kafa': (18, 4, 0)}, (0, 0)), (1.2, DA, (0, 0))], 1.2)
AS = {'kafa': (4, 0, 0), 'gogus': (-4, 0, 0), 'kolL': (0, -12, -52), 'dirL': (0, -10, -34), 'kolR': (0, 12, 52), 'dirR': (0, 10, 34), 'butL': (5, 0, 1), 'butR': (2, 0, -1), 'dizL': (-9, 0, 0), 'dizR': (-5, 0, 0), 'ayakL': (-36, 0, 0), 'ayakR': (-36, 0, 0)}
klip('chute', [(0, AS, (0, 0)), (1.2, {'butL': (2, 0, 1), 'butR': (6, 0, -1), 'dizL': (-5, 0, 0), 'dizR': (-10, 0, 0), 'kafa': (2, 8, 0)}, (0, 0)), (2.4, AS, (0, 0))], 2.4)
SU = {**AS, 'kafa': (34, 0, 0), 'bel': (6, 0, 0), 'gogus': (8, 0, 0), 'butL': (4, 0, -7), 'butR': (10, 0, 7), 'dizL': (-34, 0, 0), 'dizR': (-22, 0, 0), 'ayakL': (-34, 0, 0), 'ayakR': (-34, 0, 0)}
klip('glide', [(0, SU, (0, 0)), (1.3, {'butL': (10, 0, -8), 'butR': (3, 0, 6), 'dizL': (-24, 0, 0), 'dizR': (-36, 0, 0), 'kafa': (30, 8, 0)}, (0, 0)), (2.6, SU, (0, 0))], 2.6)
klip('land', [
    (0, {**AS, 'butL': (22, 0, -5), 'butR': (18, 0, 5), 'dizL': (-30, 0, 0), 'dizR': (-26, 0, 0), 'ayakL': (6, 0, 0), 'ayakR': (6, 0, 0)}, (0, 0)),
    (.16, {'kalca': (-20, 0, 0), 'bel': (-14, 0, 0), 'gogus': (-14, 0, 0), 'kafa': (16, 0, 0), 'butL': (92, 0, -10), 'butR': (74, 0, 12), 'dizL': (-112, 0, 0), 'dizR': (-104, 0, 0), 'ayakL': (32, 0, 0), 'ayakR': (22, 0, 0), 'kolL': (0, -34, 26), 'dirL': (0, -46, 0), 'kolR': (0, 40, -30), 'dirR': (0, 40, 0)}, (0, -.05)),
    (.36, {'kalca': (-26, 0, 0), 'bel': (-16, 0, 0), 'butL': (100, 0, -10), 'butR': (80, 0, 12), 'dizL': (-122, 0, 0), 'dizR': (-114, 0, 0), 'kolL': (0, -40, 46), 'kolR': (0, 46, -48)}, (0, -.08)),
    (.62, {'kalca': (-16, 0, 0), 'bel': (-9, 0, 0), 'gogus': (-8, 0, 0), 'kafa': (8, 0, 0), 'butL': (58, 0, -8), 'butR': (44, 0, 9), 'dizL': (-74, 0, 0), 'dizR': (-66, 0, 0), 'ayakL': (26, 0, 0), 'ayakR': (22, 0, 0), 'kolL': (0, -30, 58), 'dirL': (0, -60, 0), 'kolR': (0, 34, -60), 'dirR': (0, 60, 0)}, (0, -.06)),
    (.95, {'kalca': (-3, 0, 0), 'bel': (-2, 0, 0), 'gogus': (-2, 0, 0), 'kafa': (0, 0, 0), 'butL': (10, 0, -4), 'butR': (4, 0, 5), 'dizL': (-14, 0, 0), 'dizR': (-10, 0, 0), 'ayakL': (5, 0, 0), 'ayakR': (5, 0, 0), 'kolL': (0, -30, 62), 'dirL': (0, -70, 0), 'kolR': (0, 34, -62), 'dirR': (0, 70, 0)}, (0, 0)),
    (1.2, {}, (0, 0))], 1.2)
with open(sys.argv[1], 'wb') as f:
    f.write(bas[:16] + struct.pack('<i', len(K)) + bas[20:])
    for n, M, G, fps in K: f.write(struct.pack('<i', len(n)) + n.encode() + struct.pack('<if', len(M), fps) + M.astype('<f4').tobytes() + G.astype('<f4').tobytes())
print('klip', len(K))
