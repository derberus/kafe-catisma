# İlk haritanın (64 x 48 m, kafe mahallesi) görüntüsü; build_map2.py ... ilk ile çalışır. Çarpışma kutuları World.kt'dedir: bir eşyanın yeri değişirse ikisi de değişmeli.
PR = {'neon': (0, 0, 1024, 256), 'rogar': (320, 256, 232, 232), 'afis1': (552, 256, 236, 340), 'afis2': (788, 256, 236, 340), 'afis3': (552, 596, 236, 340), 'levha': (788, 596, 236, 120), 'durak': (788, 716, 236, 236), 'dolap': (554, 956, 230, 66), 'raf': (788, 956, 234, 66)}
PR = {k: ((x + 1) / 1024, (y + 1) / 1024, (x + w - 1) / 1024, (y + h - 1) / 1024) for k, (x, y, w, h) in PR.items()}
def led(c, x0, y0, z0, x1, y1, z1, k=1.): vbox('esya2', x0, y0, z0, x1, y1, z1, col=(k, k, k), uv=[S2U[c]] * 4, skip='', flag=2)

# ================= Kafe içi (yerel ölçü + 20, 16) =================
OX, OZ = 20., 16.
def koltuk(x, z, yaw, c):
    """Oyuncu koltuğu; sırtlık yerel +z tarafında."""
    F = (x + OX, z + OZ, yaw + float(r2.uniform(-16, 16)))
    for t in range(5): a = t * 1.2566 + .3; p = (.29 * math.cos(a), .075, .29 * math.sin(a)); boru('siyah', [(0, .12, 0), p], .022, 5, F); torna('siyah', p[0], p[2], [(0, .028), (.055, .028), (.056, 0)], 6, F)
    boru('krom', [(0, .10, 0), (0, .42, 0)], .028, 7, F); rbox('siyah', -.14, .39, -.14, .14, .43, .14, F=F)
    rbox('deri', -.21, .42, -.27, .21, .52, .20, .035, F=F)
    for s in (-1, 1): rbox(c, s * .20, .43, -.26, s * .275, .565, .20, .03, F=F); rbox('siyah', s * .285, .66, -.16, s * .355, .695, .12, .012, F=F); boru('siyah', [(s * .24, .44, .0), (s * .32, .47, .0), (s * .32, .67, .0)], .016, 5, F)
    # sırtlık: yukarı doğru omuzda genişleyip başta daralan tek parça; kenar yastıkları renkli
    T_ = [(.50, .195, .20), (.66, .185, .205), (.86, .205, .22), (1.02, .225, .235), (1.10, .19, .245), (1.22, .135, .26), (1.31, .12, .27), (1.345, .07, .275)]
    def serit(cc, X0, X1, zf, zb):   # iki kenar eğrisi arasında ön, arka ve yan yüzler
        n = len(T_); ys = [t[0] for t in T_]
        for (a, b, s) in ((X0, X1, -1), (X1, X0, 1)):
            P = [fr(F, (q[i], ys[i], T_[i][2] + (zf if s < 0 else zb)[j])) for i in range(n) for j, q in enumerate((a, b))] if False else [fr(F, (q[i], ys[i], T_[i][2] + (zf if s < 0 else zb))) for i in range(n) for q in (a, b)]
            nn = f3(fr(F, (0, 0, s))) - f3(fr(F, (0, 0, 0))); I = np.concatenate([[2 * i, 2 * i + 1, 2 * i + 3, 2 * i, 2 * i + 3, 2 * i + 2] for i in range(n - 1)]); add('esya2', 0, P, nn, [S2U.get(cc) or SWU[cc]] * len(P), 1, I)
        for q, s in ((X0, -1), (X1, 1)):
            P = [fr(F, (q[i], ys[i], T_[i][2] + z)) for i in range(n) for z in (zf, zb)]; nn = f3(fr(F, (s, 0, 0))) - f3(fr(F, (0, 0, 0))); I = np.concatenate([[2 * i, 2 * i + 1, 2 * i + 3, 2 * i, 2 * i + 3, 2 * i + 2] for i in range(n - 1)]); add('esya2', 0, P, nn, [S2U.get(cc) or SWU[cc]] * len(P), (.8,) * 3, I)
        quad('esya2', *(fr(F, (q[-1], ys[-1], T_[-1][2] + z)) for q, z in ((X0, zf), (X1, zf), (X1, zb), (X0, zb))), uv=[S2U.get(cc) or SWU[cc]] * 4)
    w = np.array([t[1] for t in T_]); serit('deri', -w, w, 0, .075)
    for s in (-1, 1): a, b = s * (w - .012), s * (w + np.array([.045, .05, .055, .05, .035, .025, .02, .015])); serit(c, np.minimum(a, b), np.maximum(a, b), -.045, .062)
    for y, zz in ((.60, .195), (.72, .2), (.84, .21), (.96, .222)): rbox('deri', -.17, y - .052, zz - .012, .17, y + .052, zz + .03, .02, F=F)
    rbox(c, -.10, 1.15, .215, .10, 1.24, .28, .03, F=F); rbox('siyah', -.14, .58, .165, .14, .70, .215, .025, F=F)
def ekran(F, w, y0, h, z, buyuk=False):
    rbox('siyah', -w, y0, z - .02, w, y0 + h, z + .018, .01, F=F); e = .014; yuz('ekran', EKU[int(r2.integers(8))], F, (-w + e, y0 + e * 1.4, z + .027), (w - e, y0 + e * 1.4, z + .027), (w - e, y0 + h - e, z + .027), (-w + e, y0 + h - e, z + .027), flag=2)
def klavyeli(F, y, z, dx=-.06, headset=False):
    yuz('esya2', A3['klavye'], F, (dx - .215, y + .03, z + .075), (dx + .215, y + .03, z + .075), (dx + .215, y + .035, z - .075), (dx - .215, y + .035, z - .075), col=(1.15,) * 3); rbox('siyah', dx - .22, y, z - .08, dx + .22, y + .022, z + .08, .006, F=F)
    yuz('esya2', A3['altlik'], F, (dx + .24, y + .01, z + .10), (dx + .50, y + .01, z + .10), (dx + .50, y + .01, z - .10), (dx + .24, y + .01, z - .10)); rbox('siyah', dx + .34, y + .004, z - .055, dx + .40, y + .038, z + .05, .017, F=F)
def kasa(F, x, y, z):
    x0, x1, y1, z0, z1 = x - .1, x + .1, y + .43, z - .21, z + .21; rbox('siyah', x0, y, z0, x1, y1, z1, .008, F=F); e = .009; yuz('esya2', A3['kasaon'], F, (x0, y, z1 + e), (x1, y, z1 + e), (x1, y1, z1 + e), (x0, y1, z1 + e), (1.2,) * 3, 2); yuz('esya2', A3['kasayan'], F, (x0 - e, y, z0), (x0 - e, y, z1), (x0 - e, y1, z1), (x0 - e, y1, z0), (1.1,) * 3, 2)
KR = ['kirmizi', 'gri', 'kirmizi', 'mavi', 'kirmizi', 'gri']; kn = 0
def istasyon(x, za, zb, face):
    global kn
    F = (x + OX, (za + zb) / 2 + OZ, 0 if face > 0 else 180); ekran(F, .28, .86, .33, -.2); rbox('siyah', -.1, .76, -.27, .1, .772, -.13, .005, F=F); rbox('siyah', -.022, .77, -.235, .022, .92, -.205, .006, F=F); klavyeli(F, .76, .12); kasa(F, .33, .04, -.05)
    if r2.random() < .45: boru('siyah', [(-.40, .77 + .1 * math.sin(a), -.02 + .085 * math.cos(a)) for a in np.linspace(.2, 2.94, 7)], .009, 5, F); [rbox('deri', -.44, .762, s * .085 - .022, -.36, .835, s * .085 + .018, .02, F=F) for s in (-1, 1)]
    elif r2.random() < .5: torna(('kirmizi', 'mavi', 'krom')[kn % 3], -.40, .05, [(.76, .031), (.765, .033), (.87, .033), (.88, .027), (.881, 0)], 10, F)
    koltuk(x, (zb + .45) if face > 0 else (za - .45), 0 if face > 0 else 180, KR[kn % 6]); kn += 1
def masasira(xa, xb, za, zb, face):
    a, b, c, d = xa + OX, xb + OX, za + OZ, zb + OZ; rbox('masa', a - .02, .725, c - .01, b + .02, .76, d + .01, .008); arka = c if face > 0 else d
    rbox('masa', a, .18, arka + (.01 if face > 0 else -.03), b, .72, arka + (.03 if face > 0 else -.01), .004); n = int(round((xb - xa) + .3)); q = d if face > 0 else c; led('cyan' if za < 8 else 'pembe', a, .712, q - .012 * face - .006, b, .722, q - .012 * face + .006)
    x = xa + .5; xs = []
    while x < xb - .3: xs.append(x); x += 1.
    for e in [a + .02] + [v + .5 + OX for v in xs[:-1]] + [b - .02]: rbox('masa', e - .018, 0, c + .02, e + .018, .725, d - .02, .004)
    for x in xs: istasyon(x, za, zb, face)
for q in ((7., 11.2, .15, .85, 1), (12.4, 16.8, .15, .85, 1), (7.6, 11., 6.3, 7., -1), (7.6, 11., 7., 7.7, 1), (12.6, 16., 6.3, 7., -1), (12.6, 16., 7., 7.7, 1), (7., 11.2, 15.15, 15.85, -1), (12.4, 16.8, 15.15, 15.85, -1)): masasira(*q)
for a, b in ((7.6, 11.), (12.6, 16.)): rbox('lacivert', a + OX, .76, 6.975 + OZ, b + OX, 1.33, 7.025 + OZ, .01); rbox('krom', a + OX, 1.33, 6.965 + OZ, b + OX, 1.352, 7.035 + OZ, .006)
# VIP: tek kişilik geniş masalar (oyuncular batıda, ekranlar doğu duvarında)
for za, zb in ((1., 4.), (5., 8.)):
    a, b, c, d = 23.1 + OX, 23.85 + OX, za + OZ, zb + OZ; rbox('masa', a - .02, .725, c, b, .76, d, .008); led('eflatun', a - .012, .712, c, a, .722, d); rbox('masa', b - .03, .1, c, b - .01, .72, d, .004)
    for e in (c + .02, (c + d) / 2, d - .02): rbox('masa', a + .02, 0, e - .018, b - .02, .725, e + .018, .004)
for i, z in enumerate((1.8, 3.2, 5.8, 7.2)):
    F = (23.475 + OX, z + OZ, -90); ekran(F, .41, .87, .50, -.13); rbox('siyah', -.15, .76, -.22, .15, .772, -.04, .005, F=F); rbox('siyah', -.03, .77, -.17, .03, 1., -.13, .006, F=F); klavyeli(F, .76, .17); kasa(F, .48, .04, -.05); koltuk(22.4, z, -90, ('mor', 'mavi', 'kirmizi', 'mor')[i])
# --- lobi ---
def panelli(x0, z0, x1, z1, k):   # ahşap kaplı tezgâh gövdesi; k: çıtalı yüz yönü
    al = k in 'ew'; rbox('ahsap', x0, 0, z0, x1, 1.1, z1, .01, (.7, .7, .7)); a, b = (z0, z1) if al else (x0, x1); n = int((b - a) / .11); w = (b - a) / n; f = dict(e=x1, w=x0, s=z1, n=z0)[k]; o = .022 * (1 if k in 'es' else -1)
    for i in range(n): p, q = a + i * w + .012, a + (i + 1) * w - .012; cita(min(f, f + o), .1, p, max(f, f + o), 1.08, q, 'damar', (1.15,) * 3) if al else cita(p, .1, min(f, f + o), q, 1.08, max(f, f + o), 'damar', (1.15,) * 3)
panelli(22.5, 21., 23.2, 25.5, 'e'); panelli(20.2, 20.4, 23.2, 21., 'n'); rbox('masa', 22.44, 1.1, 20.34, 23.3, 1.15, 25.56, .012); rbox('masa', 20.2, 1.1, 20.34, 22.45, 1.15, 21.02, .012); led('turuncu', 23.225, .06, 20.4, 23.235, .085, 25.5, 1.3); led('turuncu', 20.2, .06, 20.365, 23.2, .085, 20.375, 1.3)
F = (22.85, 22.2, -90); ekran(F, .27, 1.25, .32, .02); rbox('siyah', -.1, 1.15, -.05, .1, 1.162, .09, .005, F=F); rbox('siyah', -.02, 1.16, -.03, .02, 1.3, 0, .005, F=F); klavyeli(F, 1.15, .24)
rbox('gri', 22.55, 1.15, 23.2, 23.0, 1.27, 23.6, .012); rbox('siyah', 22.62, 1.27, 23.28, 22.9, 1.36, 23.52, .02)   # para çekmecesi ve POS
yuz('esya2', A3['urun'], (0, 0, 0), (23.2, 1.15, 25.3), (23.2, 1.15, 24.4), (23.2, 1.38, 24.4), (23.2, 1.38, 25.3)); rbox('krom', 22.85, 1.15, 24.38, 23.19, 1.38, 25.32, .01)
for q in ((22.7, 1.15, 21.3, 'kirmizi'), (22.95, 1.15, 21.42, 'seramik')): torna(q[3], q[0], q[2], [(1.15, .03), (1.16, .038), (1.24, .04), (1.24, .034), (1.18, .03), (1.181, 0)], 12)
# içecek dolabı: cam kapılı, içi ışıklı
rbox('kirmizi', 20.15, 0, 17., 20.93, 2., 18.2, .025); U = PR['dolap']; quad('props', (20.94, .22, 18.1), (20.94, .22, 17.1), (20.94, 1.68, 17.1), (20.94, 1.68, 18.1), uv=[(U[0], U[1]), (U[0], U[3]), (U[2], U[3]), (U[2], U[1])], col=(.95,) * 3, flag=2); led('beyaz', 20.935, 1.74, 17.08, 20.945, 1.94, 18.12, .95)
for z in (17.05, 17.6, 18.1): rbox('siyah', 20.93, .16, z, 20.965, 1.72, z + .05, .008)
for z in (17.56, 17.68): rbox('krom', 20.965, .75, z, 20.99, 1.25, z + .02, .006)
rbox('siyah', 20.92, .02, 17.02, 20.95, .15, 18.18, .005); quad('esya2', (20.948, 1.76, 17.95), (20.948, 1.76, 17.25), (20.948, 1.92, 17.25), (20.948, 1.92, 17.95), uv=uvq(A3['altlik']), col=(1.2,) * 3, flag=2)
# arka raf: dört katta ürünler
rbox('ahsap', 20.13, 0, 22., 20.17, 2.1, 25., .006); [rbox('ahsap', 20.15, 0, z, 20.6, 2.1, z + .035, .006) for z in (22., 23.48, 24.965)]
for k in range(5): y = .05 + k * .5; rbox('ahsap', 20.15, y - .03, 22.02, 20.6, y, 24.98, .006)
for k in range(4):
    y = .05 + k * .5; led('sicak', 20.56, y + .455, 22.05, 20.575, y + .465, 24.95, 1.1)
    for z in np.arange(22.06, 24.9, .72):
        if z + .7 > 24.97: continue
        for d in (.40, .28): quad('esya2', (20.15 + d, y, z + .68), (20.15 + d, y, z), (20.15 + d, y + .20 + .05 * (d < .3), z), (20.15 + d, y + .20 + .05 * (d < .3), z + .68), uv=uvq(A3['urun']))
quad('esya2', (20.125, 2.25, 24.6), (20.125, 2.25, 22.6), (20.125, 2.95, 22.6), (20.125, 2.95, 24.6), uv=uvq(A3['menu']), col=(1.25,) * 3, flag=2) if False else None
F = (20.12, 21.2, 90); rbox('siyah', -.62, 1.55, 0, .62, 2.55, .03, .01, F=F); yuz('esya2', A3['menu'], F, (-.6, 1.57, .04), (.6, 1.57, .04), (.6, 2.53, .04), (-.6, 2.53, .04), (1.2,) * 3, 2)
put('kanepe', 22.03, 0, 31.3, 180, 1.12); put('berjer', 23.72, 0, 31.3, 180, .97); put('sehpa', 22.03, 0, 29.65, 90, 1.1); put('bitki', 25.25, 0, 16.75, 40, 1.45); rbox('siyah', 25.86, 1.42, 29., 25.9, 2.36, 30.7, .01) ; quad('ekran', (25.855, 1.45, 29.03), (25.855, 1.45, 30.67), (25.855, 2.33, 30.67), (25.855, 2.33, 29.03), uv=EKU[2], flag=2)
for a, n in ((21.75, 'afis1'), (22.12, 'afis3')): quad('props', (a, .478, 29.76), (a + .19, .478, 29.74), (a + .17, .478, 29.48), (a - .02, .478, 29.5), uvq(PR[n]))   # dergiler
rbox('damar' if False else 'ahsap', 24.4, 0, 31.35, 24.95, .5, 31.85, .01); torna('seramik', 24.67, 31.6, [(.5, .07), (.52, .09), (.62, .06), (.7, .03), (.72, .035)], 12)
# --- salon ---
for y in (0, .53): kut('koli', 33.9, y, 26.6, 4 if y == 0 else -9, size=(.78 - y * .12, .52, .76 - y * .1))
for x0 in (28.2, 28.8): rbox('gri', x0 + .005, .05, 19.2, x0 + .595, .8, 19.9, .01, (1.25,) * 3); rbox('krom', x0 + (.52 if x0 < 28.5 else .05), .38, 19.9, x0 + (.545 if x0 < 28.5 else .075), .5, 19.925, .005)
rbox('beyaz', 28.45, .8, 19.3, 29.1, 1.12, 19.8, .02); rbox('gri', 28.5, 1.12, 19.33, 29.05, 1.19, 19.77, .015); quad('esya2', (28.47, .82, 19.81), (29.08, .82, 19.81), (29.08, 1.1, 19.81), (28.47, 1.1, 19.81), uv=uvq(A3['yazici'])); rbox('beyaz', 28.55, .9, 19.8, 29.0, .915, 20.02, .003)
def tupcu(x, z, dx, dz, y=.55):   # yangın söndürücü: duvarda asılı
    cx, cz = x + dx * .11, z + dz * .11; torna('kirmizi', cx, cz, [(y, .06), (y + .01, .075), (y + .40, .075), (y + .47, .05), (y + .50, .025), (y + .54, .025)], 14); rbox('siyah', cx - .02, y + .54, cz - .02, cx + .02, y + .60, cz + .02, .006); boru('siyah', [(cx + dz * .02, y + .56, cz + dx * .02), (cx + dz * .10, y + .52, cz + dx * .10), (cx + dz * .10, y + .2, cz + dx * .10)], .011, 5)
    e = (dz, 0, -dx); p = f3((cx, 0, cz)) + f3((dx, 0, dz)) * .077; q = f3(e) * .06; quad('esya2', p - q + (0, y + .14, 0), p + q + (0, y + .14, 0), p + q + (0, y + .30, 0), p - q + (0, y + .30, 0), uv=uvq(A3['tupet'])); p2 = f3((x, 0, z)) + f3((dx, 0, dz)) * .006; q = f3(e) * .13; quad('esya2', p2 - q + (0, y + .75, 0), p2 + q + (0, y + .75, 0), p2 + q + (0, y + .93, 0), p2 - q + (0, y + .93, 0), uv=uvq(A3['tupet']))
tupcu(31.8, 20.1, 0, 1); tupcu(31.8, 27.6, 0, 1); tupcu(37.1, 29.2, 1, 0); tupcu(26.1, 26.6, 1, 0)
def pano(x, y, z, k, s=1., boy=1.3):   # kapaklı elektrik panosu; boy: tepedeki borunun uzunluğu
    F = (x, z, dict(s=0, n=180, e=90, w=-90)[k]); w, h = .21 * s, .30 * s; rbox('gri', -w, y - h, 0, w, y + h, .15, .012, (1.5, 1.52, 1.5), F=F); rbox('gri', -w + .02, y - h + .02, .145, w - .02, y + h - .02, .165, .008, (1.7, 1.72, 1.7), F=F); rbox('siyah', w - .07, y - .04, .16, w - .045, y + .04, .185, .006, F=F)
    boru('krom', [(-w * .4, y + h, .06), (-w * .4, y + h + boy, .06)], .016, 6, F); U = A3['santiye']; du, dv = U[2] - U[0], U[3] - U[1]; e = .07 * s; yuz('esya2', (U[0] + du * .3, U[1] + dv * .07, U[0] + du * .7, U[1] + dv * .49), F, (-e, y + .04, .175), (e, y + .04, .175), (e, y + .04 + e * 1.8, .175), (-e, y + .04 + e * 1.8, .175))
def asili(n, x, y, z, k, s=1.): pano(x, y, z, k, s) if n == 'sigorta' else put(n, x, y, z, dict(s=0, n=180, e=90, w=-90)[k], s)
def resim(tx, U, x, y, z, k, w, h, cer='siyah'):   # çerçeveli resim; k: baktığı yön
    F = (x, z, dict(s=0, n=180, e=90, w=-90)[k]); rbox(cer, -w / 2 - .025, y - .025, 0, w / 2 + .025, y + h + .025, .020, .006, F=F); yuz(tx, U, F, (-w / 2, y, .03), (w / 2, y, .03), (w / 2, y + h, .03), (-w / 2, y + h, .03))
def klimaic(x, y, z, k): F = (x, z, dict(s=0, n=180, e=90, w=-90)[k]); rbox('beyaz', -.45, y, 0, .45, y + .29, .21, .03, F=F); yuz('esya2', A3['split'], F, (-.44, y + .02, .22), (.44, y + .02, .22), (.44, y + .28, .22), (-.44, y + .28, .22))
asili('saat', 31.9, 2.2, 16.115, 's', 1.5); asili('dart', 37.115, 1.75, 17.6, 'e', 1.); klimaic(28.6, 2.35, 16.1, 's'); klimaic(35.2, 2.35, 31.9, 'n'); klimaic(41., 2.35, 16.1, 's'); klimaic(23.5, 2.35, 16.1, 's')
for q in ((26.115, 1.35, 22.5, 'e'), (36.885, 1.35, 19., 'w'), (36.885, 1.35, 26.2, 'w')): resim('props', PR['afis2'], *q, .7, 1.)
for q in ((36.885, 1.45, 30.9, 'w'), (39.2, 1.45, 24.89, 'n'), (37.115, 1.45, 19.8, 'e'), (22.2, 1.5, 31.89, 'n')): resim('esya2', A3['tablo'], *q, .8, .88)
resim('props', PR['afis1'], 23.8, 1.35, 31.89, 'n', .6, .86); resim('props', PR['afis3'], 25.89, 1.35, 21., 'w', .6, .86); resim('props', PR['afis3'], 38.6, 1.3, 25.11, 's', .6, .86)
for x, z, a in ((26.2, 16.3, 140), (36.8, 31.7, -40), (43.7, 16.3, -140), (20.3, 31.7, 40)): put('kamera', x, 2.72, z, a, .8)
# led şeritler
for c, x, z0, z1 in (('cyan', 26.115, 16.15, 31.85), ('pembe', 36.878, 16.15, 31.85), ('eflatun', 43.89, 16.15, 24.85)): led(c, x, 2.84, z0, x + .012, 2.865, z1, 1.15); rbox('siyah', x - .01, 2.82, z0, x + .022, 2.84, z1, .004)
led('eflatun', 37.15, 2.84, 16.105, 43.85, 2.865, 16.117, 1.15); led('cyan', 37.15, 2.84, 24.883, 43.85, 2.865, 24.895, 1.15)
# tavan: havalandırma ızgaraları, lamba çerçeveleri
for x, z in ((3., 7.5), (11.8, 3.5), (9., 7.5), (14.5, 7.5), (20.5, 2.), (20.5, 7.4), (18.5, 10.8)): x += OX; z += OZ; quad('esya2', (x - .3, 2.985, z - .3), (x + .3, 2.985, z - .3), (x + .3, 2.985, z + .3), (x - .3, 2.985, z + .3), uv=uvq(A3['izgara']))
for x, z in ((3, 3), (3, 12), (9, 3.5), (14.5, 3.5), (9, 11.5), (14.5, 11.5), (20.5, 4.5), (19.5, 12.5)):
    x += OX; z += OZ
    for q in ((-.63, -.33, .63, -.3), (-.63, .3, .63, .33), (-.63, -.3, -.6, .3), (.6, -.3, .63, .3), (-.01, -.3, .01, .3)): rbox('beyaz', x + q[0], 2.945, z + q[1], x + q[2], 3., z + q[3], .004)
# kapı pervazları ve eşikler
def pervaz(ax, c, a, b, dis=0.):   # ax: duvarın uzandığı eksen
    for q in (a, b):
        s = 1 if q == a else -1; p0, p1 = q - .06 * (s > 0) - .0, q + .06 * (s < 0) + .0; p0, p1 = (q - .055, q + .012) if s > 0 else (q - .012, q + .055); (rbox('siyah', p0, 0, c - .125 - dis, p1, 2.24, c + .125 + dis, .008) if ax == 'x' else rbox('siyah', c - .125 - dis, 0, p0, c + .125 + dis, 2.24, p1, .008))
    rbox('siyah', a - .055, 2.188, c - .125 - dis, b + .055, 2.25, c + .125 + dis, .008) if ax == 'x' else rbox('siyah', c - .125 - dis, 2.188, a - .055, c + .125 + dis, 2.25, b + .055, .008)
    rbox('krom', a, 0, c - .11 - dis, b, .012, c + .11 + dis, .004) if ax == 'x' else rbox('krom', c - .11 - dis, 0, a, c + .11 + dis, .012, b, .004)
for q in (('x', 16., 21.3, 22.5, .04), ('x', 32., 39., 40.6, .04), ('z', 20., 25.4, 27.2, .04), ('z', 26., 17.5, 20.), ('z', 26., 25., 28.), ('z', 37., 21., 24.), ('z', 37., 28., 30.), ('x', 25., 40., 41.5), ('z', 41.5, 28.5, 30.)): pervaz(*q)
# --- VIP: kanepe, sehpa, bilardo ---
put('kanepe', 39.25, 0, 16.65, 0, 1.25); put('sehpa', 39.25, 0, 18.98, 90, 1.12); put('bitki', 37.55, 0, 16.65, 200, 1.1); put('tabure', 37.5, 0, 20.4, 20, 1.); put('konsol', 38.35, 0, 24.62, 180, sc=(.72, 1., .95)); boru('ahsap', [(43.8, .02, 24.6), (43.86, 1.42, 24.82)], .012, 6); boru('ahsap', [(43.6, .02, 24.62), (43.66, 1.42, 24.85)], .012, 6)
x0, z0, x1, z1 = 38.22, 21.12, 40.58, 22.68
rbox('kumas', x0 + .1, .80, z0 + .1, x1 - .1, .845, z1 - .1, .004); rbox('ahsap', x0 + .08, .52, z0 + .08, x1 - .08, .80, z1 - .08, .02)
for q in ((x0, z0, x1, z0 + .13), (x0, z1 - .13, x1, z1), (x0, z0 + .13, x0 + .13, z1 - .13), (x1 - .13, z0 + .13, x1, z1 - .13)): cita(q[0], .76, q[1], q[2], .90, q[3], 'damar', (1.1,) * 3)
for q in ((x0 + .13, z0 + .12, x1 - .13, z0 + .165), (x0 + .13, z1 - .165, x1 - .13, z1 - .12), (x0 + .12, z0 + .13, x0 + .165, z1 - .13), (x1 - .165, z0 + .13, x1 - .12, z1 - .13)): rbox('kumas', q[0], .845, q[1], q[2], .885, q[3], .008)
for x in (x0 + .22, x1 - .22):
    for z in (z0 + .22, z1 - .22): torna('ahsap', x, z, [(0, .05), (.05, .065), (.12, .05), (.4, .075), (.52, .09)], 12)
for x in (x0 + .16, (x0 + x1) / 2, x1 - .16):
    for z in (z0 + .155, z1 - .155): torna('siyah', x, z, [(.890, .058), (.892, 0)], 12)
RK = ['kirmizi', 'sari', 'mavi', 'mor', 'turuncu', 'kumas', 'siyah']
for i, (x, z) in enumerate([(39.95 + r * .055, 21.9 + (c - r / 2) * .062) for r in range(4) for c in range(r + 1)] + [(38.8, 21.95)]): torna('seramik' if i == 10 else RK[i % 7], x, z, [(.846, .008), (.855, .022), (.874, .029), (.893, .022), (.902, .006)], 9)
for i in range(3): x = 38.8 + i * .6; boru('siyah', [(x, 3., 21.9), (x, 2.3, 21.9)], .006, 4); torna('kumas', x, 21.9, [(2.12, .17), (2.28, .05), (2.32, .03)], 14); torna('sicak', x, 21.9, [(2.125, 0), (2.13, .13)], 12)
# --- koridor, depo, tuvalet ---
yigin('kasa1', 37.32, 0, 30.62, 37.95, 1.2, 31.78, 0, 1.5); yigin('koli', 37.98, 0, 30.62, 38.5, 1.18, 31.78, .3); yigin('koli', 37.38, 1.2, 31.12, 38.15, 1.74, 31.74, 0); yigin('kap', 40.77, 0, 31.22, 41.33, .85, 31.83, 0, 2)
put('kaygan', 39.6, 0, 27.6, 30, 1.); put('sigorta', 36.9, 1.5, 24.6, -90, 1.2) if False else None; pano(41.4, 1.6, 27.7, 'w', 1.2, 1.0)
rbox('beyaz', 37.32, .02, 25.33, 37.68, 1., 25.68, .025); torna('cam', 37.5, 25.5, [(1., .06), (1.03, .13), (1.09, .145), (1.3, .145), (1.36, .12), (1.38, 0)], 16); [rbox(c, 37.68, .80, z, 37.715, .84, z + .035, .008) for c, z in (('mavi', 25.42), ('kirmizi', 25.54))]; rbox('gri', 37.68, .56, 25.38, 37.74, .59, 25.62, .006)
rbox('masa', 43.32, .80, 27.3, 43.88, .86, 28.6, .01); rbox('ahsap', 43.4, .25, 27.36, 43.87, .80, 28.54, .01)
for z in (27.62, 28.28): torna('seramik', 43.6, z, [(.86, .10), (.875, .16), (.95, .20), (.96, .19), (.89, .12), (.885, 0)], 18); boru('krom', [(43.82, .86, z), (43.82, 1.08, z), (43.72, 1.12, z), (43.67, 1.07, z)], .014, 7)
rbox('krom', 43.87, 1.18, 27.4, 43.895, 1.98, 28.5, .006); quad('esya2', (43.868, 1.2, 27.42), (43.868, 1.2, 28.48), (43.868, 1.96, 28.48), (43.868, 1.96, 27.42), uv=[S2U['cam']] * 4, col=(1.25, 1.25, 1.25)); led('sicak', 43.84, 2.04, 27.5, 43.88, 2.08, 28.4, 1.2)
rbox('lacivert', 41.6, .14, 30.3, 42.62, 2.1, 30.35, .006, (2.0,) * 3); rbox('lacivert', 42.6, .14, 30.35, 42.65, 2.1, 31.88, .006, (2.,) * 3); rbox('lacivert', 43.3, .14, 30.3, 43.9, 2.1, 30.35, .006, (2.,) * 3); rbox('krom', 41.6, 2.1, 30.29, 43.9, 2.14, 30.36, .006)
F = (42.66, 30.33, -78); rbox('lacivert', .0, .16, -.02, .62, 2.08, .02, .006, (2.2,) * 3, F=F)   # açık kabin kapısı
for x in (41.66, 42.6, 43.34, 43.85): boru('krom', [(x, 0, 30.325), (x, .15, 30.325)], .02, 6)
def klozet(x, z):   # yüzü kuzeye
    for (y0, a0, b0), (y1, a1, b1) in zip([(0, .13, .20), (.1, .12, .18), (.26, .15, .22), (.38, .19, .27), (.40, .19, .27)], [(.1, .12, .18), (.26, .15, .22), (.38, .19, .27), (.40, .19, .27), (.405, .12, .19)]):
        t = np.linspace(0, 2 * np.pi, 17); c, q = np.cos(t), np.sin(t); P = np.vstack([np.stack([x + a0 * c, 0 * c + y0, z + b0 * q], 1), np.stack([x + a1 * c, 0 * c + y1, z + b1 * q], 1)]); N = np.stack([c, 0 * c + (.2 if y1 < .4 else 1.5), q], 1); N /= np.linalg.norm(N, axis=1, keepdims=True); i = np.arange(16); add('esya2', 0, P, np.vstack([N, N]), [S2U['seramik']] * 34, 1, np.stack([i, i + 1, i + 18, i, i + 18, i + 17], 1))
    rbox('seramik', x - .19, .40, z + .02, x + .19, .43, z + .27, .012); rbox('seramik', x - .20, .40, z + .27, x + .20, .80, z + .45, .03); rbox('krom', x - .03, .80, z + .33, x + .03, .815, z + .39, .006)
klozet(43.3, 31.4); torna('beyaz', 42.75, 31.7, [(.0, .09), (.32, .10), (.321, 0)], 12)
# --- depo köşesi ---
put('raf3', 41.05, 0, 25.45, 0, 1.) if False else None

# ================= Mahalle =================
# binalar: yer ve yükseklik World.building ile aynı (kat = yükseklik / 3)
N1 = [(5, 14, 'sari', 3, '1P'), (14, 27, 'kiremit', 4, 'D0KD'), (27, 38, 'gri', 3, '2KD'), (38, 50, 'tugla', 3, 'P3D'), (50, 62, 'fabrika', 2, 'GKD')]
for x0, x1, s, f, g in N1: block(x0, 0, x1, 5, s, f, 's', dict(s=g)); pipe(x1 - .15, 5, f * 3, 's')
for z0, z1, s, f, g in ((5, 18, 'tugla', 3, 'D1KD'), (18, 30, 'gri', 3, '0KP'), (30, 44, 'sari', 4, 'P3KD')): block(0, z0, 5, z1, s, f, 'e', dict(e=g)); pipe(5, z1 - .15, f * 3, 'e')
for x0, x1, s, f, g in ((5, 22, 'fabrika', 3, 'KDGDD'), (22, 40, 'kiremit', 3, 'P2D1'), (40, 47, 'gri', 2, 'KD')): block(x0, 44, x1, 48, s, f, 'n', dict(n=g)); pipe(x1 - .15, 44, f * 3, 'n')
yanduvar(14, 0, 27, 5, 'kiremit', 9, 12, 'w'); yanduvar(14, 0, 27, 5, 'kiremit', 9, 12, 'e'); yanduvar(38, 0, 50, 5, 'tugla', 6, 9, 'e'); yanduvar(0, 30, 5, 44, 'sari', 9, 12, 'n'); yanduvar(22, 44, 40, 48, 'kiremit', 6, 9, 'e')
# kafe dışı: ışıklı tabelalar, afişler, borular, saçak
quad('props', (19.78, 2.42, 24.4), (19.78, 2.42, 28.4), (19.78, 3.42, 28.4), (19.78, 3.42, 24.4), uvq(PR['neon']), (1.15,) * 3, 2); quad('props', (23.9, 2.42, 15.78), (20., 2.42, 15.78), (20., 3.42, 15.78), (23.9, 3.42, 15.78), uvq(PR['neon']), (1.15,) * 3, 2)
rbox('siyah', 19.79, 2.38, 24.36, 19.86, 3.46, 28.44, .01); rbox('siyah', 19.96, 2.38, 15.79, 23.94, 3.46, 15.86, .01)
for n, z in (('afis2', 21.2), ('afis1', 22.4), ('afis3', 30.2)): resim('props', PR[n], 19.848, 1., z + .35, 'w', .7, 1., 'krom')
for n, x in (('afis1', 27.), ('afis2', 28.2), ('afis3', 35.)): resim('props', PR[n], x + .35, 1., 15.848, 'n', .7, 1., 'krom')
for q in ((19.8, 15.8, 44.2, 15.86), (19.8, 32.14, 44.2, 32.2), (19.8, 15.86, 19.86, 32.14), (44.14, 15.86, 44.2, 32.14)): vbox(PC, q[0] - .06, 3.78, q[1] - .06, q[2] + .06, 3.92, q[3] + .06, (1.25, 1.22, 1.18), '')
for z in (18.2, 30.9): tube('esya', [(19.77, .15, z), (19.77, 3.8, z)], .05, uv=SWU['gri'], n=8)
for x, z, k in ((30.5, 32.16, 's'), (36.2, 32.16, 's'), (44.17, 19.5, 'e'), (44.17, 26., 'e')): put('klima', x + (.2 if k == 'e' else 0), 2.6, z + (.2 if k == 's' else 0), dict(s=0, e=90)[k], .9)
pano(44.15, 1.5, 23.4, 'e', 1.3, 1.85)
# yol çizgileri, yaya geçidi, rögar, bordür
for x in np.arange(8., 45, 3.5):
    if not 16 < x < 22: mark('serit', x, 9.65, x + 1.8, 9.8, -.012)
for z in np.arange(14., 35, 3.5): mark('serit', 11.92, z, 12.07, z + 1.8, -.012)
for k in range(6): mark('serit', 17.2 + k * .75, 7.3, 17.65 + k * .75, 12.2, -.012)
mark('ok', 9.4, 12.2, 10.6, 15.4, -.012, 2); mark('P', 24.6, 7.5, 26.2, 9.1, -.012)
for x, z in ((13.4, 24.6), (22.6, 10.8), (40.5, 9.9), (9.6, 12.4), (31., 34.6), (45.4, 35.2)): y = -.01 if z < 32 else .04; quad('props', (x - .36, y, z + .36), (x + .36, y, z + .36), (x + .36, y, z - .36), (x - .36, y, z - .36), uvq(PR['rogar']))
for a in ((5, 7., 62, 7.14), (17, 12.36, 46, 12.5), (16.86, 16, 17., 32), (7., 7.14, 7.14, 44)):
    x0, z0, x1, z1 = a; n = int(max(x1 - x0, z1 - z0) / 1.0)
    for k in range(n): q = (x0 + k * (x1 - x0) / n + .008, z0, x0 + (k + 1) * (x1 - x0) / n - .008, z1) if x1 - x0 > z1 - z0 else (x0, z0 + k * (z1 - z0) / n + .008, x1, z0 + (k + 1) * (z1 - z0) / n - .008); c = float(rng.uniform(.95, 1.18)); vbox(PC, q[0], -.1, q[1], q[2], .165, q[3], (c, c * .98, c * .94))
# bariyerler (World.barrier ile aynı yerler)
for x, z, n, a in ((12., 20.75, 2, 1), (12., 30.75, 2, 1), (18.75, 9.8, 2, 0), (43.75, 8.7, 2, 0), (33.75, 41.3, 2, 0)):
    for i in range(n): put('bariyer', x + (0 if a else i * 1.5), -.02, z + (i * 1.5 if a else 0), (90 if a else 0) + float(r2.uniform(-1.5, 1.5)), .96)
# lambalar ve teller
LP = [(x, 6.3) for x in (10, 22, 34, 46, 58)] + [(x, 15.6) for x in (24, 40)] + [(5.7, z) for z in (14, 26, 38)] + [(17.7, 28)]
for x, z in LP: put('lamba', x, .15, z, 0 if z in (6.3, 15.6) else 90, 1.15)
for a, b in (((14, 8.2, 5), (24, 3.9, 16)), ((30, 7.6, 5), (33, 3.9, 16)), ((44, 7.8, 5), (42, 3.9, 16)), ((5, 7.6, 22), (20, 3.9, 24)), ((5, 8.4, 34), (20, 3.9, 31.6)), ((30, 3.9, 32), (28, 7.4, 44)), ((44, 3.9, 30), (47, 6.4, 33))): wire(a, b, .45); wire((a[0] + .3, a[1] - .3, a[2]), (b[0] + .3, b[1], b[2]), .6)
# durak
for x in (27.05, 30.45): tube('esya', [(x, .15, 15.55), (x, 2.45, 15.55)], .045, uv=SWU['koyu'], n=8)
arc = [(15.72, 2.36), (15.5, 2.46), (15.1, 2.53), (14.6, 2.54), (14.2, 2.50)]
for (z0, y0), (z1, y1) in zip(arc, arc[1:]): quad('esya', (26.85, y0, z0), (30.65, y0, z0), (30.65, y1, z1), (26.85, y1, z1), uv=[SWU['koyu']] * 4); quad('esya', (26.85, y1 - .05, z1), (30.65, y1 - .05, z1), (30.65, y0 - .05, z0), (26.85, y0 - .05, z0), uv=[SWU['acik']] * 4)
rbox('kirmizi', 26.85, 2.42, 14.16, 30.65, 2.57, 14.22, .01); quad('esya2', (30.4, .6, 15.6), (27.1, .6, 15.6), (27.1, 2.3, 15.6), (30.4, 2.3, 15.6), uv=[S2U['cam']] * 4) if False else None
for k in range(4): cita(27.5, .56, 15.08 + k * .1, 30., .60, 15.16 + k * .1, 'damar', (1.25,) * 3)
for x in (27.7, 28.75, 29.8): rbox('siyah', x - .03, .15, 15.12, x + .03, .56, 15.42, .006)
rbox('siyah', 30.43, .42, 14.34, 30.51, 2.18, 15.36, .01); quad('props', (30.52, .5, 15.3), (30.52, .5, 14.4), (30.52, 2.1, 14.4), (30.52, 2.1, 15.3), uvq(PR['afis2'])); quad('props', (30.42, .5, 14.4), (30.42, .5, 15.3), (30.42, 2.1, 15.3), (30.42, 2.1, 14.4), uvq(PR['afis3']))
tube('esya', [(26.3, .15, 14.), (26.3, 2.9, 14.)], .035, uv=SWU['gri'], n=8)
for s in (-1, 1): quad('props', (26.3 - s * .25, 2.35, 14 + s * .04), (26.3 + s * .25, 2.35, 14 + s * .04), (26.3 + s * .25, 2.85, 14 + s * .04), (26.3 - s * .25, 2.85, 14 + s * .04), uvq(PR['durak']))
for x, z in ((16.6, 6.6), (6.4, 33.8)):
    tube('esya', [(x, .15, z), (x, 2.8, z)], .03, uv=SWU['gri'], n=8)
    for s in (-1, 1): quad('props', (x - s * .42, 2.4, z + s * .035), (x + s * .42, 2.4, z + s * .035), (x + s * .42, 2.83, z + s * .035), (x - s * .42, 2.83, z + s * .035), uvq(PR['levha']))
# ağaçlar, saksılar, çöp kovaları, kaldırım kahvesi
for x, z in ((16., 6.05), (28., 6.05), (40., 6.05), (52., 6.05), (6., 20.), (6., 32.)):
    tree(x, z, float(rng.uniform(5.4, 6.2)), 1.7, 95)
    for q in ((-.5, -.5, .5, -.42), (-.5, .42, .5, .5), (-.5, -.42, -.42, .42), (.42, -.42, .5, .42)): vbox(PC, x + q[0], .13, z + q[1], x + q[2], .20, z + q[3], (1.1, 1.08, 1.02))
    quad('yaprak', (x - .42, .17, z + .42), (x + .42, .17, z + .42), (x + .42, .17, z - .42), (x - .42, .17, z - .42), uv=[(.3, .7), (.7, .7), (.7, .3), (.3, .3)], col=(.55, .42, .3), flag=0)
for x in (33.6, 37.1): put('saksi', x, .15, 13.45, 0, sc=(.98, 1.15, 1.6)); leafs((x, .98, 13.45), (.55, .32, .38), 16, .62)
for x, z in ((12.6, 6.2), (31.2, 15.4), (43.4, 15.4), (5.8, 24.), (19.4, 22.)): put('cop', x, .15, z, float(r2.uniform(0, 360)))
put('bahce', 38.9, .15, 14.6, 90, 1.) if False else None
# --- geçit ve arka sokak ---
def copkutu(x, z, alongZ):   # büyük çöp konteyneri
    Q_ = (lambda l, w, y: (x + w, y, z - l)) if alongZ else (lambda l, w, y: (x + l, y, z + w)); g = f3((.42, .74, .50))
    def pr_(l0, l1, wb, wt, y0, y1, c):
        for a, b, cc, d in (((l0, wb), (l1, wb), (l1, wt), (l0, wt)), ((l1, -wb), (l0, -wb), (l0, -wt), (l1, -wt)), ((l1, wb), (l1, -wb), (l1, -wt), (l1, wt)), ((l0, -wb), (l0, wb), (l0, wt), (l0, -wt))): quad(PA, Q_(a[0], a[1], y0), Q_(b[0], b[1], y0), Q_(cc[0], cc[1], y1), Q_(d[0], d[1], y1), col=c)
    pr_(-.96, .96, .56, .68, .16, 1.14, g); pr_(-1., 1., .72, .72, 1.12, 1.20, g * .8)
    for l in (-.7, -.25, .25, .7): pr_(l - .035, l + .035, .60, .72, .20, 1.12, g * .9)
    u = [SWU['yesil']] * 4
    for s in (-1, 1):
        a, b = s * .5 - .48, s * .5 + .48; quad('esya', Q_(a, .72, 1.21), Q_(b, .72, 1.21), Q_(b, 0, 1.36), Q_(a, 0, 1.36), uv=u); quad('esya', Q_(b, -.72, 1.21), Q_(a, -.72, 1.21), Q_(a, 0, 1.36), Q_(b, 0, 1.36), uv=u)
        c, n = s, f3(Q_(s, 0, 0)) - f3(Q_(0, 0, 0)); p = [Q_(c * .98, -.72, 1.2), Q_(c * .98, .72, 1.2), Q_(c * .98, 0, 1.36)]; add('esya', 0, p, n / np.linalg.norm(n), [SWU['yesil']] * 3, (.9,) * 3, [0, 1, 2])
        for w in (-.42, .42): tube('esya', [Q_(s * .8, w - .03, .09), Q_(s * .8, w + .03, .09)], .085, uv=SWU['siyah'], n=9)
    for w in (-.735, .735): tube('esya', [Q_(-.8, w, 1.0), Q_(.8, w, 1.0)], .018, uv=SWU['koyu'], n=5)
for q in ((45.5, 21, True), (45.5, 27.5, True), (42.2, 33.6, False)): copkutu(*q)
for x, z, s in ((44.45, 22.4, 1.05), (44.5, 23.05, .9), (44.6, 26.1, 1.), (41., 32.7, 1.05), (40.4, 32.65, .9), (43.7, 32.7, .95)): put('torba', x, .03, z, float(r2.uniform(0, 360)), s)
palet(44.3, 30.2, 45.2, 31.1); yigin('kasa2', 44.33, .13, 30.23, 45.17, 1.8, 31.07, 0, 2.)
sandik(36., 0.03, 33.2, 1.); sandik(36.08, 1.02, 33.12, .98); yigin('koli', 37.1, .03, 33.3, 37.9, .8, 34.1); sandik(20., .03, 41.5, 1.1); sandik(20.08, 1.12, 41.42, 1.08); yigin('koli', 21.3, .03, 42.2, 22.2, .9, 43.1, .4)
for x, z in ((44, 42.5), (44.7, 43.1), (43.4, 43.2)): put('varil', x, .03, z, float(r2.uniform(0, 360)))
put('tup', 38.4, .03, 32.5, 20); put('tup', 38.75, .03, 32.48, 120); put('lastik', 23.2, .1, 43.3, 0, 1.05, rx=90); put('lastik', 23.22, .28, 43.28, 0, 1.05, rx=90)
# --- şantiye ---
palet(8.02, 38.02, 9., 38.98); palet(9.02, 38.02, 9.98, 38.98); cimentolar(8.03, .125, 38.03, 9., 38.97, 5); cimentolar(9.02, .125, 38.03, 9.98, 38.97, 5); palet(8.22, 38.1, 9.78, 38.9, .95) ; cimentolar(8.22, 1.075, 38.1, 9.78, 38.9, 5)
tube(PC, [(12.5, .5, 40.5), (12.5, .5, 42.5)], .5, (1.1, 1.08, 1.04), n=18); t = np.linspace(0, 2 * np.pi, 19)
for z, s in ((42.503, 1), (40.497, -1)):
    P = [(12.5 + math.cos(a) * r, .5 + math.sin(a) * r, z) for r in (.5, .40) for a in t]; i = np.arange(18); add(PC, 0, P, (0, 0, s), [(p[0] / 3, p[1] / 3) for p in P], 1.1, np.stack([i, i + 1, i + 20, i, i + 20, i + 19], 1)); add('esya', 0, [(12.5, .5, z - .01 * s)] + [(12.5 + math.cos(a) * .405, .5 + math.sin(a) * .405, z - .01 * s) for a in t], (0, 0, s), [SWU['siyah']] * 20, 1, np.stack([0 * i, i + 1, i + 2], 1))
for a, b in ((11.3, 37.55), (13.6, 37.55)): cita(a, 0.03, b, a + .1, .10, 38.45)
for j in range(5):   # kereste istifi
    y = .10 + j * .083; n = 6
    for i in range(n): w = .98 / n; o = float(r2.uniform(-.06, .06)); cita(11.05 + o, y, 37.51 + i * w + .006, 13.95 + o, y + .075, 37.51 + (i + 1) * w - .006)
for j in range(3):
    y = .53 + j * .09
    for i in range(4): w = .19; o = float(r2.uniform(-.05, .05)); cita(11.25 + o, y, 37.62 + i * w, 13.75 + o, y + .08, 37.62 + (i + 1) * w - .012)
for x in (7.5, 10.5, 13.5, 16.5):   # iskele
    for z in (42.85, 43.85): tube('esya', [(x, .03, z), (x, 7., z)], .026, uv=SWU['gri'], n=6); vbox('esya', x - .08, .03, z - .08, x + .08, .05, z + .08, uv=[SWU['koyu']] * 4)
    for y in (1.9, 2.88, 4., 5.88, 6.9): tube('esya', [(x, y, 42.85), (x, y, 43.85)], .022, uv=SWU['gri'], n=5)
for y in (3.9, 6.9, 3.4, 6.4): tube('esya', [(7.4, y, 42.85), (16.6, y, 42.85)], .022, uv=SWU['gri'], n=5)
for x in (7.5, 13.5): tube('esya', [(x, .2, 42.83), (x + 3, 2.9, 42.83)], .02, uv=SWU['gri'], n=5); tube('esya', [(x + 3, 3., 42.83), (x, 5.9, 42.83)], .02, uv=SWU['gri'], n=5)
for y in (2.9, 5.9):
    for i in range(5): cita(7.4, y, 42.7 + i * .24, 12., y + .045, 42.93 + i * .24); cita(12.02, y, 42.7 + i * .24, 16.6, y + .045, 42.93 + i * .24)
put('jenerator', 15.5, .03, 41., 0, 1.2); put('kap', 14.4, .03, 43.2, 30) if 'kap' in MOD2 else None; put('elarabasi', 7.75, .03, 40.6, 90, .95); put('merdiven3', 9.3, .03, 41.4, 25, 1.25)
for x0, x1 in ((7.05, 12.5), (14.5, 16.95)):   # sac perde direkleri
    n = max(1, round((x1 - x0) / 1.8))
    for i in range(n + 1): x = x0 + (x1 - x0) * i / n; vbox('esya', x - .035, 0, 35.82, x + .035, 2.2, 35.9, uv=[SWU['sari']] * 4)
    vbox('esya', x0, 2.08, 35.86, x1, 2.16, 36.14, uv=[SWU['sari']] * 4)
for z in (36.2, 38., 39.9): vbox('esya', 17.1, 0, z - .035, 17.17, 2.2, z + .035, uv=[SWU['sari']] * 4)
vbox('esya', 16.86, 2.08, 36.1, 17.14, 2.16, 40., uv=[SWU['sari']] * 4); [quad('esya2', (x + .45, .95, 35.85), (x - .45, .95, 35.85), (x - .45, 1.7, 35.85), (x + .45, 1.7, 35.85), uv=uvq(A3['santiye'])) for x in (9.8, 15.7)]
# --- konteyner sahası ---
container(48.5, 7.6, (.66, .26, .18)); container(48.5, 7.6, (.22, .38, .56), y=2.6); container(57.5, 7.5, (.24, .46, .33), True); container(50., 11.5, (.72, .56, .20), L=3., wd=1.9); sandik(55.5, .03, 11.8, 1.); sandik(55.58, 1.02, 11.72, .98); put('lastik', 60.8, .1, 12., 0, 1.05, rx=90); put('lastik', 60.82, .28, 12.02, 0, 1.05, rx=90); put('lastik', 60.79, .46, 11.99, 0, 1.05, rx=90)
for x, z in ((60.7, 8.1), (61.3, 8.6)): put('varil', x, .03, z, 40 * x)
# --- depo ---
for z in np.arange(14.6, 40, 3.0):
    if not 23.7 < z < 29.8: vbox('esya', 46.9, 0, z - .07, 47., 7, z + .07, uv=[SWU['gri']] * 4)
vbox('esya', 46.75, 6.9, 13.7, 62.1, 7.34, 13.82, uv=[SWU['koyu']] * 4, skip=''); vbox('esya', 46.72, 6.9, 13.7, 46.82, 7.34, 40.3, uv=[SWU['koyu']] * 4, skip=''); tube('esya', [(46.68, 6.95, 13.8), (46.68, 6.95, 40.2)], .07, uv=SWU['gri'], n=7); tube('esya', [(46.75, .1, 23.2), (46.75, 6.9, 23.2)], .05, uv=SWU['gri'], n=7)
for z in np.arange(15.5, 39.5, 3.0):   # makaslar
    vbox('esya', 47.3, 6.80, z - .05, 62, 6.92, z + .05, uv=[SWU['gri']] * 4, skip=''); vbox('esya', 47.3, 6.22, z - .04, 62, 6.30, z + .04, uv=[SWU['gri']] * 4, skip='')
    for x in np.arange(47.6, 61.8, 1.2): tube('esya', [(x, 6.26, z), (x + .6, 6.84, z)], .022, uv=SWU['gri'], n=4); tube('esya', [(x + .6, 6.84, z), (x + 1.2, 6.26, z)], .022, uv=SWU['gri'], n=4)
def kapicer(k, c, a, b, h):   # sarı kapı çerçevesi
    for q in (a, b): (vbox('esya', c - .08, 0, q - .1, c + .38, h + .1, q + .1, uv=[SWU['sari']] * 4) if k == 'z' else vbox('esya', q - .1, 0, c - .08, q + .1, h + .1, c + .38, uv=[SWU['sari']] * 4))
    vbox('esya', c - .08, h - .1, a, c + .38, h + .1, b, uv=[SWU['sari']] * 4, skip='') if k == 'z' else vbox('esya', a, h - .1, c - .08, b, h + .1, c + .38, uv=[SWU['sari']] * 4, skip='')
kapicer('z', 47., 24., 29.5, 4.5); kapicer('x', 14., 52., 56., 4.5); kapicer('x', 39.68, 54., 56., 2.6)
for y0, y1 in ((4., 4.7), (6.3, 7.)): vbox(FW, 61.92, y0, 14.2, 62.06, y1, 39.8, (1.05, 1.07, 1.1))
for z in np.arange(14.3, 39.9, 1.7): vbox('esya', 61.95, 4.7, z - .04, 62.03, 6.3, z + .04, uv=[SWU['koyu']] * 4)
vbox('esya', 61.95, 5.47, 14.2, 62.03, 5.53, 39.8, uv=[SWU['koyu']] * 4)
for x in (51.2, 54.6, 58.):
    for z in (19.8, 26.4, 33.4): put('sarkit', x, 6.2, z, 90, 1.) if x != 54.6 else None
for rx in (51.5, 57.):
    for z0, z1 in ((17., 24.5), (30., 37.5)):
        n = 3
        for i in range(n + 1):
            z = z0 + i * 2.5
            for a in (rx + .01, rx + 1.09): cbox('mavi', a, 0, z - .05, a + .10, 3.6, z + .05); cbox('koyu', a - .03, 0, z - .08, a + .13, .015, z + .08)
            for y in (.5, 1.7, 2.9): tube('esya', [(rx + .06, y, z), (rx + 1.14, y + .55, z)], .014, uv=SWU['mavi'], n=4)
        for y in (.15, 1.35, 2.55):
            for a in (rx + .02, rx + 1.12): vbox('esya2', a, y - .03, z0, a + .06, y + .08, z1, uv=[S2U['turuncu']] * 4, skip='')
            for i in range(15): cita(rx + .08, y + .055, z0 + i * .5 + .01, rx + 1.12, y + .08, z0 + (i + 1) * .5 - .01, col=(.9,) * 3)
        k = int(rx * 2 + z0) % 4; T3 = ['koli', 'kap', 'koli', 'kasa2']
        palet(rx + .1, z0 + .3, rx + 1.1, z0 + 1.62, .23); palet(rx + .1, z0 + 1.68, rx + 1.1, z0 + 3., .23); yigin(T3[k], rx + .12, .355, z0 + .32, rx + 1.08, 1.1, z0 + 1.6, .2); yigin('koli', rx + .12, .355, z0 + 1.7, rx + 1.08, 1.1, z0 + 2.98, .2)
        yigin(T3[(k + 1) % 4], rx + .17, 1.43, z0 + 4.02, rx + 1.03, 2.2, z0 + 5.5, .15); yigin('koli', rx + .17, 1.43, z0 + 5.55, rx + 1.03, 2.2, z1 - .42, .15); yigin(T3[(k + 2) % 4], rx + .12, 2.63, z0 + .52, rx + 1.08, 3.28, z0 + 2.48, .25)
        for j in range(2): put('varil', rx + .6, .23, z0 + 4.5 + j * .75, 60 * j + rx, .95)
        for j in range(3): put('asker', rx + .6, 1.43, z0 + .55 + j * .62, 90, 1.05)
        kut('kasa2', rx + .6, 2.63, z0 + 5.2, 90, (1.3,) * 3); kut('kap', rx + .6, 2.63, z0 + 6.4, 0, (1.2,) * 3)
def paletkoli(x, y, z, s, n='koli'): palet(x, z, x + s, z + s, y); yigin(n, x + .02, y + .125, z + .02, x + s - .02, y + s, z + s - .02, 0, 1.5)
paletkoli(48.5, .03, 16., 1.2); paletkoli(48.58, 1.2, 15.92, 1.18); sandik(49.8, .03, 16.2, 1.); sandik(48.3, .03, 36.5, 1.2); sandik(48.38, 1.22, 36.42, 1.17); [paletkoli(60. + .08 * (k % 2), .03 + k * 1.19, 26. - .08 * (k % 2), 1.18) for k in range(3)]; paletkoli(59.6, .03, 28.5, 1., 'kap'); paletkoli(59.68, 1., 28.42, .98, 'kasa2')
for x, z in ((55, 33.5), (55.7, 34.1), (60.5, 18.5), (61, 19.3)): put('varil', x, .03, z, 70 * x)
put('tezgah', 47.82, .03, 22.25, 90, .98); put('alet', 47.8, .97, 22.1, 90, .85) if False else None; put('elarabasi', 61.55, .03, 35.8, -90, 1.)
mark('tara', 52.6, 22.6, 56.3, 23.05, .045); mark('tara', 52.6, 30.2, 56.3, 30.65, .045); tupcu(61.98, 22., -1, 0, .9); tupcu(47.32, 31.4, 1, 0, .9); asili('sigorta', 47.32, 1.6, 33., 'e', 1.4)
# forklift (çatallar kuzeye bakar)
def teker(x, z, r, w):
    t = np.linspace(0, 2 * np.pi, 19); p = lambda a, q, s: (x + s * w / 2, r + q * np.sin(a) + .03, z + q * np.cos(a)); i = np.arange(18)
    P = [p(a, r, s) for s in (-1, 1) for a in t]; add('esya', 0, P, [(0, math.sin(a), math.cos(a)) for s in (0, 1) for a in t], [SWU['siyah']] * 38, 1, np.stack([i, i + 1, i + 20, i, i + 20, i + 19], 1))
    for s in (-1, 1):
        for q, d, c in ((r, 1., 'siyah'), (r * .58, 1.04, 'sari'), (r * .2, 1.08, 'koyu')): add('esya', 0, [p(0, 0, s * d)] + [p(a, q, s * d) for a in t], (s, 0, 0), [SWU[c]] * 20, 1, np.stack([0 * i, i + 1, i + 2], 1))
rbox('sari', 53.62, .28, 25.55, 55.18, .60, 27.2, .05); rbox('sari', 53.56, .30, 27.05, 55.24, 1.14, 28., .10); rbox('siyah', 53.7, 1.12, 27.1, 55.1, 1.26, 27.85, .05); rbox('sari', 53.7, .58, 25.6, 55.1, 1.0, 25.82, .04); rbox('siyah', 53.62, .24, 25.6, 55.18, .30, 27.9, .02); rbox('gri', 53.95, .58, 26.3, 54.85, .92, 27.08, .04)
rbox('siyah', 54.1, .92, 26.36, 54.7, 1.05, 26.92, .05); rbox('siyah', 54.1, 1.02, 26.82, 54.7, 1.58, 26.98, .05); boru('siyah', [(54.4, .95, 25.8), (54.4, 1.26, 26.02)], .025, 6); boru('siyah', [(54.4 + .17 * math.cos(a), 1.28 + .07 * math.sin(a), 26.04 + .155 * math.sin(a)) for a in np.linspace(0, 2 * math.pi, 13)], .014, 5)
for x in (53.72, 55.08): boru('siyah', [(x, .95, 25.72), (x, 2.22, 26.0)], .035, 7); boru('siyah', [(x, 1.2, 27.75), (x, 2.22, 27.5)], .035, 7); rbox('siyah', x - .035, 2.2, 25.93, x + .035, 2.28, 27.57, .012)
for q in range(8): z = 26. + q * .21; rbox('siyah', 53.7, 2.22, z - .02, 55.1, 2.26, z + .02, .006)
torna('turuncu', 54.95, 27.45, [(2.28, .05), (2.34, .055), (2.38, .03), (2.381, 0)], 10)
for x in (53.72, 55.05): teker(x, 25.95, .28, .22); teker(x, 27.5, .24, .19)
for x in (53.95, 54.73): rbox('siyah', x, .05, 25.33, x + .12, 2.6, 25.47, .012); rbox('gri', x + .03, .08, 25.29, x + .09, 2.4, 25.34, .008)
for y in (.5, 1.5, 2.5): rbox('siyah', 53.95, y, 25.36, 54.85, y + .08, 25.44, .01)
rbox('siyah', 53.75, .12, 25.22, 55.05, .24, 25.30, .01); rbox('siyah', 53.75, .44, 25.22, 55.05, .54, 25.30, .01); boru('krom', [(54.4, .1, 25.4), (54.4, 1.9, 25.4)], .03, 8)
for x in (53.85, 54.8): rbox('gri', x, .10, 24.25, x + .13, .14, 25.26, .008); rbox('gri', x, .1, 25.2, x + .13, .62, 25.25, .008)
# sınır duvarı: harpuşta, tel
for a, b in (((62.1, 5), (62.1, 44)), ((47, 44.1), (62, 44.1))):
    n = int(max(abs(b[0] - a[0]), abs(b[1] - a[1])) / 3); vbox(PC, a[0] - .16, 4., a[1] - .16, b[0] + .16, 4.12, b[1] + .16, (1.2, 1.18, 1.14), '')
    for k in range(n + 1): x, z = a[0] + (b[0] - a[0]) * k / n, a[1] + (b[1] - a[1]) * k / n; tube('esya', [(x, 4.1, z), (x, 4.8, z)], .02, uv=SWU['koyu'], n=4)
    for y in (4.3, 4.5, 4.7): tube('esya', [(a[0], y, a[1]), (b[0], y, b[1])], .008, n=3, flag=3, uv=SWU['koyu'])
