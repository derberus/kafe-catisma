# Askerin havadaki duruşları: "fall" (yüzükoyun serbest düşüş) ve "chute" (paraşütte asılı). Tekrar çalıştırılabilir.
# Kullanım: python -P hava_klipleri.py <soldier.skn>      olum_klipleri.py'den SONRA çalıştırılmalı.
import os
src = open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'olum_klipleri.py'), encoding='utf8').read().split('# Sırt çantası')[0]
a = "K = [k for k in K if not (k[0].startswith('death') and k[0] != 'death')]"; assert src.count(a) == 1
exec(src.replace(a, "K = [k for k in K if k[0] not in ('fall', 'chute')]"))
DUS = {'kalca': (-78, 0, 0), 'bel': (12, 0, 0), 'gogus': (12, 0, 0), 'kafa': (34, 0, 0), 'kolL': (0, -14, -24), 'dirL': (0, -52, -30), 'kolR': (0, 14, 24), 'dirR': (0, 52, 30), 'butL': (-6, 0, -16), 'butR': (-6, 0, 16), 'dizL': (-46, 0, 0), 'dizR': (-46, 0, 0), 'ayakL': (-30, 0, 0), 'ayakR': (-30, 0, 0)}
klip('fall', [(0, DUS, (0, 0)), (.5, {'kalca': (-80, 0, 5), 'kolL': (0, -10, -32), 'dizR': (-54, 0, 0)}, (0, 0)), (1., {'kalca': (-76, 0, -4), 'kolL': (0, -14, -22), 'kolR': (0, 10, 32), 'dizR': (-42, 0, 0), 'dizL': (-54, 0, 0)}, (0, 0)), (1.5, DUS, (0, 0))], 1.5)
AS = {'kafa': (8, 0, 0), 'gogus': (-4, 0, 0), 'kolL': (0, -12, -52), 'dirL': (0, -10, -34), 'kolR': (0, 12, 52), 'dirR': (0, 10, 34), 'butL': (16, 0, -4), 'butR': (8, 0, 4), 'dizL': (-28, 0, 0), 'dizR': (-20, 0, 0), 'ayakL': (-24, 0, 0), 'ayakR': (-24, 0, 0)}
klip('chute', [(0, AS, (0, 0)), (1.2, {'butL': (9, 0, -4), 'butR': (17, 0, 4), 'dizL': (-20, 0, 0), 'dizR': (-30, 0, 0), 'kafa': (4, 10, 0)}, (0, 0)), (2.4, AS, (0, 0))], 2.4)
with open(sys.argv[1], 'wb') as f:
    f.write(bas[:16] + struct.pack('<i', len(K)) + bas[20:])
    for n, M, G, fps in K: f.write(struct.pack('<i', len(n)) + n.encode() + struct.pack('<if', len(M), fps) + M.astype('<f4').tobytes() + G.astype('<f4').tobytes())
print('klip', len(K))
