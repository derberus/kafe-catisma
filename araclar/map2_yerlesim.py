# Büyük haritanın yerleşimi (build_map2.py içinden çalışır). x doğu, z güney. Bombayı kuran takım batıdan, imha eden doğudan başlar.
# ---- zeminler ----
G = (170, 170, 170)
ground(AS, 0, 0, W, D, -.02, (150, 150, 150))
for a in ((6, 6, 122, 8.6), (22, 14.4, 84, 17), (6, 8.6, 8.6, 87.4), (19.4, 17, 22, 80), (6, 87.4, 122, 90), (22, 80, 76, 82), (119.4, 8.6, 122, 87.4), (112, 17, 114.6, 82), (82, 82, 112, 84)): ground(KA, *a, .13, G)
ground(PK, 22, 17, 84, 58, .03, G); ground(TA, 26, 40, 41, 54, .05, G); ground(PK, 22, 58, 82, 80, .03, (150, 148, 145)); ground(PC, 84, 14.4, 112, 38, .03, (255, 250, 240)); ground(AS, 84, 38, 112, 58, .02, (165, 165, 165)); ground(BE, 82, 58, 110, 82, .06, (175, 172, 168)); ground(BE, 46, 43, 70, 55, .06, (180, 176, 170))
# yol çizgileri
for x in np.arange(12, 116, 5.): mark('serit', x, 11.4, x + 2.2, 11.55, .0)
for x in np.arange(12, 116, 5.): mark('serit', x, 84.6, x + 2.2, 84.75, .0)
for z in np.arange(20, 78, 5.): mark('serit', 13.9, z, 14.05, z + 2.2, .0); mark('serit', 116.9, z, 117.05, z + 2.2, .0)
for k in range(7): mark('serit', 9.2 + k * 1.4, 34, 9.9 + k * 1.4, 37.5, .0); mark('serit', 47.2, 8.9 + k * .8, 50.6, 9.3 + k * .8, .0); mark('serit', 77, 84.2 + k * .47, 80.2, 84.45 + k * .47, .0)
mark('ok', 11, 26, 13, 30, .0); mark('ok', 118, 66, 120, 70, .0, 2)
# ---- çevre binaları (harita sınırı) ----
N_ = [(0, 15, 'gri', 4, 'D1D'), (15, 33, 'sari', 3, '0PKPD'), (33, 51, 'kiremit', 4, 'K2PD'), (51, 72, 'fabrika', 3, 'GKDP'), (72, 90, 'sari', 4, 'P3KD'), (90, 108, 'tugla', 3, 'DKPDPD'), (108, 128, 'gri', 4, 'PKPDD')]
S_ = [(0, 18, 'tugla', 3, 'DDKPDD'), (18, 36, 'kiremit', 4, 'Z1PD'), (36, 57, 'gri', 3, 'PKD0PD'), (57, 78, 'sari', 4, 'DPKPPD'), (78, 102, 'fabrika', 3, 'GDKGDP'), (102, 128, 'kiremit', 3, 'DPKPDDD')]
for x0, x1, s, f, g in N_: block(x0, 0, x1, 6, s, f, 's', dict(s=g)); pipe(x1, 6, f * 3, 's')
for x0, x1, s, f, g in S_: block(x0, 90, x1, 96, s, f, 'n', dict(n=g)); pipe(x1, 90, f * 3, 'n')
for z0, z1, s, f, g in ((6, 27, 'kiremit', 3, 'DPKPDPD'), (27, 48, 'gri', 4, 'P1KPD2'), (48, 69, 'sari', 3, 'DKP3PD'), (69, 90, 'fabrika', 3, 'PGKDDP')): block(0, z0, 6, z1, s, f, 'e', dict(e=g)); pipe(6, z1, f * 3, 'e')
for z0, z1, s, f, g in ((6, 27, 'fabrika', 4, 'DKGPD'), (27, 45, 'sari', 3, 'P0KD'), (45, 66, 'tugla', 4, 'DKPZPD'), (66, 90, 'gri', 3, 'D3PKPDD')): block(122, z0, 128, z1, s, f, 'w', dict(w=g)); pipe(122, z1, f * 3, 'w')
for L_, k0, k1, f_ in ((N_, 'w', 'e', lambda a, b: (a, 0, b, 6)), (S_, 'w', 'e', lambda a, b: (a, 90, b, 96))):   # komşusundan yüksek binaların yan yüzleri
    for p, q in zip(L_, L_[1:]):
        if p[3] > q[3]: yanduvar(*f_(p[0], p[1]), p[2], q[3] * 3, p[3] * 3, k1)
        if q[3] > p[3]: yanduvar(*f_(q[0], q[1]), q[2], p[3] * 3, q[3] * 3, k0)
for x0, L_ in ((0, (('kiremit', 3, 6, 27), ('gri', 4, 27, 48), ('sari', 3, 48, 69), ('fabrika', 3, 69, 90))), (122, (('fabrika', 4, 6, 27), ('sari', 3, 27, 45), ('tugla', 4, 45, 66), ('gri', 3, 66, 90)))):
    for p, q in zip(L_, L_[1:]):
        if p[1] > q[1]: yanduvar(x0, p[2], x0 + 6, p[3], p[0], q[1] * 3, p[1] * 3, 's')
        if q[1] > p[1]: yanduvar(x0, q[2], x0 + 6, q[3], q[0], p[1] * 3, q[1] * 3, 'n')
# ---- iç adalar ----
block(22, 17, 43, 35, 'sari', 3, g=dict(n='3PKDPP', s='1Z2PD', e='DPKDPD', w='DPDKPD'))
block(52, 17, 61, 32, 'kiremit', 3, g=dict(n='PKD', s='DZP', e='DDDDD', w='P0DP')); block(64, 17, 76, 32, 'tugla', 4, g=dict(n='K3P', s='P1K', e='DPKPD', w='DDDDD'))
block(22, 62, 40, 80, 'gri', 3, g=dict(n='3KPPD', s='DPKPDP', e='DDPKDD', w='P2DKP')); block(49, 62, 73, 80, 'fabrika', 3, g=dict(n='GPKDGD', s='DGPKPDD', e='DGKDD', w='DPKGD'))
block(90, 44, 102, 53, 'tugla', 2, g=dict(n='PKDP', s='DPKD', e='DPD', w='PKD'))
# ---- hal binası (orta, içi açık) x 46-70, z 43-55 ----
HH = 6.
def hall(k, o, L, seq):
    """seq: pencereli duvar 'u', kapı boşluğu '.'"""
    _, e, nn = AX[k]; o, e_, n_ = f3(o), f3(e), f3(nn)
    for i, c in enumerate(seq):
        p = o + e_ * i * 3
        for y in (0, 3):
            if c == '.' and y == 0: continue
            n = 'duvar' if c == '.' or c == 'd' or (c == 'k' and y) else ('uzun' if y == 0 else 'kemer') if c == 'u' else 'kapi'; put_panel('fabrika', n, p, e, nn, y)
            q = p + e_ * 3 - n_ * .5; quad(BR, q + (0, y, 0), p - n_ * .5 + (0, y, 0), p - n_ * .5 + (0, y + 3, 0), q + (0, y + 3, 0), col=(1.05, 1., .95)) if n != 'uzun' and n != 'kemer' else put_panel('fabrika', n, q, -e_, -n_, y, col=(.95, .95, .95))
        a, b = p - n_ * .5, p + e_ * 3
        if c != '.': solid(a[0], 0, a[2], b[0], 3, b[2])
        solid(a[0], 3, a[2], b[0], HH, b[2])
        if c == '.': cbox('gri', min(a[0], b[0]), 2.86, min(a[2], b[2]), max(a[0], b[0]), 3.02, max(a[2], b[2]), skip='')
        for s, on in ((0, c == '.' and (i == 0 or seq[i - 1] != '.')), (3, c == '.' and (i + 1 == len(seq) or seq[i + 1] != '.'))):
            if on: u = p + e_ * s; d = -e_ if s else e_; quad(BR, u, u - n_ * .5, u - n_ * .5 + (0, 3, 0), u + (0, 3, 0), n=d) 
    strip('fabrika', 'cornice', o, e, nn, L, 2.95, .15, .05, .09); strip('fabrika', 'crown', o, e, nn, L, HH - .02, .32, .06, .13)
hall('n', (70, 0, 43), 24, 'uuk..kuu'); hall('s', (46, 0, 55), 24, 'ukd..uuu'); hall('w', (46, 0, 43), 12, 'u..u'); hall('e', (70, 0, 55), 12, 'u..u')
# çatı: ortasında ışıklık boşluğu
for z0, z1 in ((43, 47.2), (50.8, 55)): B(PC, 46, HH, z0, 70, HH + .25, z1, (255, 250, 240))
for x in np.arange(46.5, 70, 3.83): cbox('koyu', x, HH - .35, 43.4, x + .18, HH, 54.6, skip='')
for x0, x1 in ((46, 47.2), (56.5, 59.5), (68.8, 70)): B(PC, x0, HH, 47.2, x1, HH + .25, 50.8, (255, 250, 240))
for x in (52, 64):
    for z in (46.6, 51.4): B(PC, x - .22, 0, z - .22, x + .22, HH, z + .22, (255, 250, 240)); cbox('sari', x - .24, .06, z - .24, x + .24, 1.1, z + .24, skip='bt')
# tezgâhlar ve sandıklar
for x, z in ((49.2, 45.2), (60.8, 45.4), (49.6, 52.8), (61.5, 52.6)):
    vbox(TH, x, .72, z - .5, x + 2.4, .80, z + .5, skip='')
    for a in (x + .06, x + 2.26): vbox(TH, a, .06, z - .45, a + .08, .72, z + .45, (.8, .8, .8))
    vbox(TH, x + .1, .25, z - .42, x + 2.3, .30, z + .42, (.8, .8, .8), skip=''); solid(x, 0, z - .5, x + 2.4, .82, z + .5)
    for k in range(3): put('asker', x + .45 + k * .75, .8, z + float(rng.uniform(-.1, .1)), float(rng.uniform(-8, 8)), .85) if k != 1 else kut(('kap', 'kasa2', 'koli', 'kasa1')[int(x + z) % 4], x + 1.2, .8, z, float(rng.uniform(-6, 6)))
crates(55.5, 48.4, 1, 2, 2); crates(66.3, 44, 1, 1, 1); barrel((53.2, 54), (53.9, 53.8), (66.9, 53.9)); tyres(47.2, 51.6, 4)
# ---- batı meydanı ----
lathe(TA, 33.5, 47, [(.05, 3.1), (.55, 3.1), (.62, 3.05), (.62, 2.7), (.3, 2.65)], n=28); lathe(TA, 33.5, 47, [(.05, .9), (.9, .75), (1.0, 1.35), (1.12, 1.4), (1.12, .2), (2.1, .22), (2.2, .55), (2.3, .5), (2.32, 0)], n=20); lathe('esya', 33.5, 47, [(.42, 2.72), (.421, 0)], n=24, uv=SWU['su'])
for a in ((-3, -1.3, 3, 1.3), (-1.3, -3, 1.3, 3), (-2.3, -2.3, 2.3, 2.3)): solid(33.5 + a[0], 0, 47 + a[1], 33.5 + a[2], .62, 47 + a[3])
solid(32.7, 0, 46.2, 34.3, 2.3, 47.8)
for x, z in ((25, 39.5), (25, 55), (43, 39.2), (42.8, 57), (32, 57.2)): tree(x, z, float(rng.uniform(6.2, 7.4)), float(rng.uniform(1.9, 2.3)), y=.03); vbox(PC, x - .8, .0, z - .8, x + .8, .26, z + .8, (1, .98, .94)); solid(x - .8, 0, z - .8, x + .8, .26, z + .8)
for x, z, a in ((29, 40.3, 0), (38, 40.3, 0), (29, 53.8, 0), (38.5, 53.8, 0), (40.8, 47, 1)): planter(x, z, a)
bench(33.5, 41.5); bench(33.5, 52.6); bench(26.6, 47, True); wall(22.4, 58.6, 30, 58.6, 1.05, TA, (178, 172, 165), .2); crates(23, 36.6, 1, 2, 1); covered(39.5, 37.2, 90)
# ---- doğu meydanı ----
car(3, 77.2, 40.5, True); barrier(72.6, 52.8, 3); car(1, 80.5, 53.5, True, True); crates(71.2, 38, 2, 1, 1); crates(71.5, 38.1, 1, 1, 1, y=.74); planter(74.4, 35.3); lamp(77.5, 47.5); tree(79.6, 35.6, 6.6, 2., y=.03)
container(72, 56.4, (.36, .50, .62), y=0.) if False else None
# ---- dar sokaklar ----
crates(61.2, 21.5, 1, 1, 1, 1.3); trash(63.6, 26.4); trash(63.6, 27.1); put('merdiven_platform_bottom', 61.45, 3.6, 28, 90); put('merdiven_railing_bottom', 61.65, 4.6, 28, 90)
container(41.2, 63.2, (.72, .30, .16), True); crates(46.6, 71.5, 1, 2, 2); barrel((41, 74.6), (41.7, 75.2), (40.9, 75.7)); covered(47.6, 78, 0); tyres(48.4, 66, 5); tyres(48.3, 66.8, 3)
container(75.4, 63.8, (.20, .42, .30), True); crates(79.4, 74.8, 1, 2, 1); ammo(74.2, 76.6, 2); barrier(79, 60.2, 2)
# ---- A bölgesi: şantiye avlusu x 84-112, z 14.4-38 ----
wall(84, 17, 84, 23.4); wall(84, 28.6, 84, 38); wall(84, 38, 93.4, 38); wall(98.6, 38, 112, 38); wall(112, 17, 112, 22); wall(112, 27, 112, 38); wall(84, 14.6, 90, 14.6); wall(106, 14.6, 112, 14.6)
container(86, 18.2, (.70, .56, .20)); container(86.4, 18.2, (.24, .40, .58), y=2.6); container(104.8, 28.2, (.62, .22, .16), True); container(101.2, 16.4, (.30, .46, .34)) 
crates(93.4, 22.4, 1, 2, 1); crates(99.6, 29.6, 2, 1, 1); crates(99.8, 29.7, 1, 1, 1, y=.74); barrier(92.2, 31.4, 2); ammo(101.8, 23.8, 3, True); barrel((91.4, 27.6), (91.9, 28.3), (103.6, 34.8), (104.3, 35.2)); tyres(88, 34, 5); tyres(88.8, 34.3, 3)
for k in range(3):   # beton boru yığını
    x = 87.4 + (k % 2) * 1.0 + (.5 if k == 2 else 0); y = .53 + (.88 if k == 2 else 0); tube(PC, [(x, y, 25.6), (x, y, 28.4)], .5, n=14); tube('esya', [(x, y, 28.35), (x, y, 28.42)], .40, uv=SWU['siyah'], n=14)
    for z, s in ((28.405, 1), (25.595, -1)): t = np.linspace(0, 2 * np.pi, 15); P = [(x + math.cos(a) * r, y + math.sin(a) * r, z) for r in (.5, .38) for a in t]; i = np.arange(14); add(PC, 0, P, (0, 0, s), [(p[0] / 3, p[1] / 3) for p in P], 1, np.stack([i, i + 1, i + 16, i, i + 16, i + 15], 1)); P = [(x, y, z - .02 * s)] + [(x + math.cos(a) * .39, y + math.sin(a) * .39, z - .02 * s) for a in t]; add('esya', 0, P, (0, 0, s), [SWU['siyah']] * 16, 1, np.stack([0 * i, i + 1, i + 2], 1))
solid(86.9, 0, 25.6, 88.9, 1.03, 28.4); solid(87.4, 1.0, 25.6, 88.4, 1.9, 28.4)
mark('A', 95.5, 23.5, 100.5, 28.5, .045); [mark('tara', *a, .042) for a in ((94, 22.2, 102, 22.7), (94, 29, 99.4, 29.4))]
# ---- B bölgesi: depo x 82-110, z 58-82 ----
WH = 7.; IR = (176, 180, 178); th = .3
def ww(x0, z0, x1, z1, gaps):   # sac duvar; gaps: (başlangıç, bitiş)
    al = z1 - z0 > x1 - x0; a = z0 if al else x0; e = z1 if al else x1
    for g0, g1 in list(gaps) + [(e, e)]:
        bx = lambda p, q, y0, y1, t=FW, c=IR: B(t, *((x0, y0, p, x1, y1, q) if al else (p, y0, z0, q, y1, z1)), c)
        if g0 > a: bx(a, g0, 1.1, WH); bx(a, g0, 0, 1.1, PC, (255, 250, 240))
        if g1 > g0:
            bx(g0, g1, 3.6, WH)
            for q in (g0, g1): (cbox('sari', x0 - .06, 0, q - .08, x1 + .06, 3.6, q + .08) if al else cbox('sari', q - .08, 0, z0 - .06, q + .08, 3.6, z1 + .06))
        a = g1
ww(82, 58, 82.3, 82, [(67.4, 72.6)]); ww(109.7, 58, 110, 82, [(65, 70)]); ww(82, 58, 110, 58.3, [(89.4, 94.2)]); ww(82, 81.7, 110, 82, [(98, 101.6)])
for x0, x1 in ((82, 88), (90.5, 101.5), (104, 110)): B(SA, x0 - .25 * (x0 == 82), WH, 57.7, x1 + .25 * (x1 == 110), WH + .2, 82.3, (170, 165, 160))
for z0, z1 in ((57.7, 61), (68.5, 71.5), (79, 82.3)):
    for x0, x1 in ((88, 90.5), (101.5, 104)): B(SA, x0, WH, z0, x1, WH + .2, z1, (170, 165, 160))
for z in np.arange(60.5, 82, 4.7):   # makaslar
    cbox('gri', 82.3, WH - .28, z - .07, 109.7, WH - .14, z + .07, skip='')
    for x in np.arange(83, 109, 2.6): tube('esya', [(x, WH - .2, z), (x + 1.3, WH, z)], .03, uv=SWU['gri'], n=4)
def rack(x, z0, z1):   # depo rafı
    n = round((z1 - z0) / 2.5)
    for i in range(n + 1):
        z = z0 + i * (z1 - z0) / n
        for a in (x, x + 1.0): cbox('mavi', a, .06, z - .05, a + .09, 3.7, z + .05)
    for y in (.2, 1.45, 2.7):
        for a in (x, x + 1.03): cbox('sari' if y > 1 else 'mavi', a, y - .1, z0, a + .06, y, z1, skip='')
        vbox(TH, x + .06, y - .02, z0, x + 1.03, y + .02, z1, (.95, .9, .85), skip='')
        for i in range(n):
            z = z0 + (i + .5) * (z1 - z0) / n; q = rng.random()
            if q < .55: yigin('koli' if q < .3 else 'kap', x + .1, y + .02, z - 1.05, x + .98, y + .9, z + .02, .2); yigin(('kasa2', 'koli', 'kasa1')[int(q * 97) % 3], x + .1, y + .02, z + .12, x + .98, y + (.9 if q < .4 else .6), z + 1.05, .2)
            elif q < .8: [put('asker', x + .55, y + .02 + (j // 2) * .36, z - .45 + (j % 2) * .9, 90 + float(rng.uniform(-5, 5)), 1.1) for j in range(3 if y < 2 else 2)]
            else: put('varil', x + .5, y + .02, z - .5, 30); put('varil', x + .5, y + .02, z + .3, 80)
    solid(x, 0, z0 - .05, x + 1.09, 3.7, z1 + .05)
rack(85.4, 60.2, 65.2); rack(105.6, 73.2, 80.7); rack(97.8, 59.6, 64.6)
container(84.6, 75.6, (.66, .26, .16)); crates(91.4, 70.8, 1, 2, 1); crates(100, 72.2, 1, 1, 2); crates(100.1, 72.3, 1, 1, 1, y=.74); barrier(95.4, 64.6, 1) if False else None; ammo(93.2, 65.8, 3); ammo(94.6, 65.6, 2); crates(106.6, 61, 1, 2, 1); barrel((103.2, 66.4), (103.9, 66.1), (95.2, 79.6), (94.5, 79.9)); crates(94.4, 75, 1, 1, 1); crates(83.2, 62.4, 1, 1, 1, alongZ=True)
mark('B', 93.5, 67.5, 98.5, 72.5, .075); [mark('tara', *a, .072) for a in ((92.6, 66.6, 99.4, 67.1), (93.4, 73.1, 99.4, 73.6))]
for z in (63, 77):
    for x in (89, 96, 103): B(7, x - .7, WH - .5, z - .15, x + .7, WH - .4, z + .15, (255, 246, 226), 0); wire((x, WH, z), (x, WH - .4, z), 0)
LIGHTS = [(x, 6.2, z) for x in (86, 93, 100, 106.5) for z in (64, 76)]; INDOOR = [82., 58., 110., 82., 7.1]
# ---- ana ara: A avlusu ile depo arası ----
barrier(86.4, 41.2, 2); covered(106.6, 41.6, 90); crates(103.6, 49.6, 1, 2, 1, alongZ=True); container(105.2, 54.6, (.55, .52, .46)); barrier(86.8, 47.5, 3, True); car(2, 88.4, 55.4, False); lamp(96, 41.2, 90); trash(89.6, 45.5, .02); trash(89.6, 46.2, .02)
# ---- kuzey caddesi ----
car(0, 27, 13.1, False); container(36.2, 8.9, (.16, .34, .52)); car(2, 49.5, 10., False, True); barrier(56, 12.4, 3); car(1, 68, 9.8, False); crates(76.8, 12.2, 1, 2, 1); barrier(83, 9.4, 2); car(0, 97.5, 9.9, False, True); barrier(108.4, 12.6, 2); planter(58.5, 15.7); planter(47.6, 15.8)
for x, z in ((20.8, 11.5), (24, 7.3), (44, 7.3), (62, 7.3), (80, 7.3), (102, 7.3)): lamp(x, z) if z < 9 else None
for x in (32.5, 53, 71, 91.5): tree(x, 7.3, float(rng.uniform(5.8, 6.8)), 1.8)
# ---- güney caddesi ----
car(1, 24, 86.2, False, True); barrier(33, 83.4, 3); car(0, 44.5, 83.6, False); container(52.5, 84.9, (.60, .24, .15)); crates(64.4, 83, 1, 2, 1); car(3, 71.5, 85.9, False, True); barrier(79.6, 83.2, 1, True); barrier(88, 86.2, 3); car(2, 98.5, 85.8, False); crates(106.4, 83, 1, 2, 1)
for x in (18, 38, 58, 78, 98): lamp(x, 88.7, 180)
for x in (28.5, 49, 68, 88, 110): tree(x, 88.7, float(rng.uniform(5.8, 6.8)), 1.8)
# ---- batı (saldıran) ve doğu (savunan) caddeleri ----
car(0, 17.4, 24, True); barrier(12.6, 30.6, 2); car(1, 10.4, 20, True, True); barrier(16.8, 40.6, 1, True); barrier(16.8, 53, 1, True); covered(10.4, 66, 0); barrier(14.4, 60.4, 3); car(2, 17.6, 72.4, True, True); crates(10, 76.6, 1, 2, 1)
barrier(115.6, 34.8, 2); covered(116, 22, 0); crates(117.4, 14.6, 1, 2, 1); barrier(114.4, 60.4, 2); car(0, 116.4, 74.5, True); crates(115.4, 79.4, 1, 1, 1); planter(113.3, 46, True); planter(113.3, 52, True)
for z in (18, 36, 60, 78): lamp(7.3, z, 90); lamp(120.7, z, 90)
for z in (28, 50, 70): tree(7.3, z, 6.2, 1.8); tree(120.7, z + 3, 6.3, 1.8)
for x, z, f in ((6.05, 45.6, 'e'), (121.95, 40.2, 'w'), (43.05, 25, 'e'), (75, 61.95, 'n')): put('pano', x + (.22 if f == 'e' else -.22 if f == 'w' else 0), .13, z - (.22 if f == 'n' else 0), dict(e=90, w=-90, n=180)[f]); solid(x - .44, 0, z - .46, x + .44, 1.2, z + .46)
# yön yazıları
for a in (('A>', 6.0, 1.5, 24.5, 'e'), ('A>', 40, 1.6, 17, 'n'), ('B>', 25.2, 1.6, 80, 's'), ('B>', 70.2, 1.5, 80, 's'), ('A>', 84, .75, 31, 'w'), ('B>', 82, 4.6, 64.5, 'w'), ('B', 96.6, 4.2, 58, 'n'), ('A', 90.4, .7, 38.12, 's'), ('B', 82.0, 4.3, 75.5, 'w'), ('A', 112.1, .7, 30, 'e'), ('B', 110, 4.3, 73, 'e')): (sign(*a) if a[4] not in 'nw' or '>' not in a[0] else sign(a[0], *a[1:]))
# küçük eşyalar
palet(110.3, 34.4, 111.6, 35.7, .03); cimentolar(110.32, .155, 34.42, 111.58, 35.68, 6); solid(110.3, 0, 34.4, 111.6, 1.12, 35.7); put('jenerator', 111., .03, 33.2, 90, 1.15); solid(110.65, 0, 32.75, 111.35, .7, 33.65); put('elarabasi', 84.5, .03, 32.4, 90, 1.); put('merdiven3', 84.6, .03, 36.8, 60, 1.2)
put('elarabasi', 109.4, .06, 71.2, -90, 1.); put('tup', 82.6, .06, 74.6, 20); put('tup', 82.65, .06, 74.2, 130)
for x, z, s in ((63.65, 25.75, 1.), (63.55, 27.75, .9), (89.55, 46.85, 1.), (89.7, 44.85, .9), (48.7, 79.7, 1.)): put('torba', x, .03, z, float(r2.uniform(0, 360)), s)
# elektrik telleri
for a, b in (((6, 8.2, 20), (22, 7.8, 21)), ((6, 8, 52), (22, 7.4, 64)), ((43, 8, 20), (52, 8.2, 22)), ((61, 8, 24), (64, 8, 25)), ((40, 8, 70), (49, 8.2, 71)), ((73, 8, 66), (82, 6.8, 66)), ((44, 8, 6), (43, 8.2, 17)), ((68, 8.2, 6), (68, 8.4, 17)), ((56, 8.2, 80), (56, 8.4, 90)), ((112, 5, 0), (112, 5, 0)), ((102, 5.8, 48), (122, 8, 47))):
    if a != b: wire(a, b, .6); wire((a[0], a[1] - .35, a[2] + .3), (b[0], b[1] - .3, b[2] + .3), .7)
# ---- doğuş ve bomba noktaları ----
ATT = [(9.8, 47.), (9.8, 44.6), (12.4, 45.6), (12.4, 48.6), (9.8, 49.6)]; DEF = [(118.4, 47.), (118.4, 44.4), (116., 45.4), (116., 48.8), (118.4, 49.6)]
SITES = [(93.2, 21.8, 102.4, 30.2), (92., 66., 100.4, 74.4)]
