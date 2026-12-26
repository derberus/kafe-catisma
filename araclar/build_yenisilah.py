# Blender: beş yeni silahı baştan modeller (kendi tasarımımız) ve dokusunu pişirir; oyunun .mdl biçiminde (MDL1) yazar. Sonra hafiflet.py ile uzak hâlleri eklenir.
# Kullanım: blender -b --factory-startup --python build_yenisilah.py -- <çıktı klasörü> <zk17|sm12|kr7|sp8|kuzgun>
# Kabza, kundak, şarjör ve kurma kolu yerleri el duruşunu paylaştığı eski silahla aynıdır (Weapon.like): zk17 P-9, sm12 HM-9, kr7 OT-556, sp8 PM-12, kuzgun Kartal.
import os, sys
AD = sys.argv[sys.argv.index('--') + 2]
s_ = open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'build_shotgun.py'), encoding='utf8').read(); exec(s_[:s_.index('# Namlu, şarjör borusu')])
def polimer(ad, c): return material(ad, c, .7, 0, tuple(min(1, v * 1.9 + .03) for v in c))
SIYAH = polimer('siyah', (.026, .027, .029)); KUM = polimer('kum', (.265, .195, .118)); HAKI = polimer('haki', (.088, .098, .058)); GRI = polimer('gri', (.085, .090, .098))
KOYU = material('koyu', (.012, .012, .013), .8, 0, (.05, .05, .05)); CEL2 = material('celik2', (.17, .175, .185), .35, 1, (.55, .56, .58))
def tas(o, dx=0, dy=0, dz=0): o.data.transform(Matrix.Translation((dx, dy, dz))); return o
def ray(y, z0, z1, w=.0105, role=0, x=0):
    tas(box('ray', -w * .8, y, z0, w * .8, y + .0045, z1, RAIL, role, .0008, 1), x); n = int((z1 - z0) / .0105)
    for k in range(n): tas(box('dis', -w, y + .0042, z0 + .001 + k * .0105, w, y + .0085, z0 + .0065 + k * .0105, RAIL, role, .0007, 1), x)
def kabza(L, mat, n=20, p=2.6, kay=.18):   # (y, z merkez, yarım en, yarım derinlik)
    bm = bmesh.new(); R = []
    for y, zc, hw, hz in L:
        r = []
        for t in np.linspace(0, 2 * math.pi, n, False) + math.pi / n: c, d = math.cos(t), math.sin(t); k = (abs(c) ** p + abs(d) ** p) ** (-1 / p); r.append(bm.verts.new((hw * k * c, y - kay * hz * k * d, zc + hz * k * d)))
        R.append(r)
    for a, b in zip(R, R[1:]):
        for i in range(n): bm.faces.new((a[i], a[(i + 1) % n], b[(i + 1) % n], b[i]))
    bm.faces.new(R[0]); bm.faces.new(R[-1]); return finish(new(bm, 'kabza'), mat, 0, smooth=45)
def yiv(y0, y1, n, zf, zb, en, mat, kal=.0012):   # kabzanın iki yanında kaymaz çizgiler
    for k in range(n):
        y = y0 + (y1 - y0) * k / max(1, n - 1)
        for s in (-1, 1): box('yiv', s * en - kal, y - .0016, zf(y), s * en + kal, y + .0016, zb(y), mat, 0, .0006, 1)
def korkuluk(z0, z1, y0, y1, mat, w=.010, k=.0034):   # tetik korkuluğu: z0 önde
    a = z1 - z0; side('korkuluk', [(z0, y1), (z0, y0 + .010), (z0 + a * .16, y0), (z0 + a * .74, y0), (z1, y0 + .012), (z1, y1), (z1 - k, y1), (z1 - k, y0 + .013), (z0 + a * .72, y0 + k), (z0 + a * .18, y0 + k), (z0 + k, y0 + .012), (z0 + k, y1)], w, mat, bevel=.0011, seg=1)
def tetik(z, y): side('tetik', [(z - .002, y), (z - .004, y - .011), (z + .000, y - .022), (z + .004, y - .022), (z + .0035, y - .011), (z + .008, y)], .006, CEL2, bevel=.001, seg=1)
def vida(z, y, w, r=.0032): cyl('vida', z, y, -w, w, r, CEL2, axis='x', n=10)
def gezli(z0, z1, y, h=.026, role=0):   # açılmış gez (halka) ve arpacık; y rayın üstü
    box('gezayak', -.0095, y, z0 - .012, .0095, y + .006, z0 + .012, RAIL, role, .001)
    for s in (-1, 1): box('gezkulak', s * .0085 - .0014, y + .004, z0 - .006, s * .0085 + .0014, y + h - .004, z0 + .006, RAIL, role, .0008, 1)
    box('geztaban', -.0085, y + .006, z0 - .0025, .0085, y + h - .0115, z0 + .0025, RAIL, role, .0006, 1)
    for s in (-1, 1): box('geztepe', s * .0058 - .0032, y + h - .012, z0 - .0025, s * .0058 + .0032, y + h - .002, z0 + .0025, RAIL, role, .0006, 1)
    box('arpayak', -.0095, y, z1 - .012, .0095, y + .006, z1 + .012, RAIL, role, .001)
    for s in (-1, 1): side('arpakulak', [(z1 - .008, y + .004), (z1 - .004, y + h + .004), (z1 + .003, y + h + .004), (z1 + .008, y + .004)], .0022, RAIL, role, bevel=.0006, seg=1).data.transform(Matrix.Translation((s * .0088, 0, 0)))
    box('arpacik', -.0011, y + .004, z1 - .0018, .0011, y + h - .0045, z1 + .0018, RAIL, role, .0003, 1)
def fatura(z0, z1, y0, y1, x, mat, n):   # yan yüzde eğik tutma çizgileri
    for k in range(n):
        z = z0 + (z1 - z0) * k / (n - 1)
        for s in (-1, 1): tas(side('fat', [(z, y0), (z + .0022, y0), (z + .0052, y1), (z + .003, y1)], .0014, mat[0], mat[1], bevel=.0003, seg=1), s * x)
XK = 0.

if AD == 'zk17':   # modern tabanca: kum rengi polimer gövde, siyah sürgü, çerçevede ray
    sl = side('surgu', [(-.117, .046), (-.113, .0765), (.103, .0765), (.110, .070), (.110, .046)], .0262, STEEL, 20, bevel=.0032, seg=3)
    cut(sl, .004, .056, -.030, .016, .082, .020)                    # kovan yuvası
    for z in (-.098, -.090, -.082): 
        for s in (-1, 1): cut(sl, s * .0131 - .0011, .049, z, s * .0131 + .0011, .073, z + .0035)
    for k in range(6):
        for s in (-1, 1): cut(sl, s * .0131 - .0011, .049, .062 + k * .0068, s * .0131 + .0011, .073, .0652 + k * .0068)
    box('yatak', -.0098, .060, -.028, .0112, .0748, .018, CEL2, 20, .0012); cyl('namlu', 0, .0615, -.1185, -.040, .0072, CEL2, 0, hole=.0052, bevel=.0006); cyl('yay', 0, .0500, -.1165, -.100, .0040, KOYU, 0, n=14)
    box('gezg', -.0098, .0762, .084, .0098, .0822, .096, RAIL, 20, .0010); [box('gezc', s * .0058 - .0036, .0815, .085, s * .0058 + .0036, .0850, .095, RAIL, 20, .0006, 1) for s in (-1, 1)]
    box('arp', -.0016, .0762, -.106, .0016, .0838, -.099, RAIL, 20, .0005, 1); cyl('nokta', 0, .0815, -.0992, -.0986, .0010, BRASS, 20, n=8)
    side('govde', [(-.100, .030), (-.100, .046), (.106, .046), (.112, .040), (.104, .026), (.094, .010), (.046, .008), (.040, .022), (-.004, .026)], .0256, KUM, bevel=.0030, seg=3)
    for k in range(4): box('altray', -.0098, .0245, -.090 + k * .0135, .0098, .0305, -.0820 + k * .0135, KUM, 0, .0008, 1)
    kabza(((.022, .071, .0132, .030), (.008, .073, .0140, .0265), (-.010, .078, .0148, .0245), (-.030, .084, .0152, .0245), (-.050, .090, .0152, .0250), (-.064, .095, .0156, .0262), (-.069, .096, .0148, .0250)), KUM, kay=.26)
    yiv(-.056, .000, 11, lambda y: .064 - y * .30 - .004, lambda y: .086 - y * .30 + .002, .0146, KUM)
    side('kuyruk', [(.092, .030), (.120, .034), (.123, .028), (.100, .012), (.090, .010)], .018, KUM, bevel=.003, seg=2)
    side('korkuluk', [(-.004, .028), (-.006, .004), (.002, -.004), (.034, -.004), (.050, .006), (.050, .012), (.034, .0005), (.004, .0005), (-.0015, .006), (.000, .028)], .0112, KUM, bevel=.0012, seg=1); tetik(.026, .026)
    box('emn', .0128, .034, -.012, .0148, .041, .026, STEEL, 0, .0008, 1); box('emn2', -.0148, .034, .020, -.0128, .042, .050, STEEL, 0, .0008, 1); vida(.060, .030, .0136, .0022); vida(.030, .033, .0136, .0022)
    loft('sarjortaban', [(.068, -.0655, .0150, .0055), (.071, -.0660, .0166, .0070), (.120, -.0765, .0166, .0070), (.123, -.0770, .0150, .0055)], SIYAH, 10, n=16, p=3)
if AD == 'sm12':   # köşeli modern hafif makineli: siyah gövde, gri kundak, düz şarjör
    ust = side('ust', [(-.262, .066), (-.262, .108), (-.250, .118), (.108, .118), (.122, .108), (.122, .066)], .040, GRI, bevel=.004, seg=3)
    cut(ust, .012, .078, -.118, .030, .104, -.050); box('mek', .008, .080, -.116, .0182, .102, -.052, CEL2, 0, .001)
    side('alt', [(-.206, .034), (-.200, .068), (.122, .068), (.122, .044), (.108, .030), (.044, .026), (-.068, .026), (-.074, .010), (-.190, .010), (-.196, .034)], .034, SIYAH, bevel=.003, seg=2)
    side('yuva', [(-.194, -.006), (-.194, .036), (-.070, .036), (-.070, -.006), (-.076, -.012), (-.188, -.012)], .0375, SIYAH, bevel=.003, seg=2)
    h = side('kundak', [(-.330, .050), (-.330, .108), (-.262, .110), (-.200, .110), (-.200, .046), (-.262, .046)], .043, SIYAH, bevel=.006, seg=3)
    for k in range(3): cut(h, -.05, .074, -.322 + k * .021, .05, .092, -.309 + k * .021)
    for k in range(5): box('kaburga', -.0205, .0425, -.318 + k * .022, .0205, .0475, -.309 + k * .022, SIYAH, 0, .001, 1)
    cyl('namlu', 0, .084, -.345, -.10, .0095, STEEL); cyl('alev', 0, .084, -.372, -.336, .0135, RAIL, hole=.0062, bevel=.0012, n=18)
    for k in range(3):
        for s in (-1, 1): box('delik', s * .0136 - .0010, .0805, -.366 + k * .0095, s * .0136 + .0010, .0875, -.361 + k * .0095, KOYU, 0, .0003, 1)
    ray(.117, -.252, .106); gezli(.078, -.236, .1255)
    kabza(((.034, .050, .0150, .030), (.014, .055, .0150, .0235), (-.010, .063, .0158, .0225), (-.040, .073, .0162, .0225), (-.070, .083, .0162, .0228), (-.090, .090, .0168, .0240), (-.096, .092, .0155, .0220)), SIYAH, kay=.30)
    yiv(-.080, -.004, 12, lambda y: .044 - y * .33, lambda y: .074 - y * .33, .0154, SIYAH); korkuluk(-.040, .042, -.006, .028, SIYAH); tetik(.012, .027)
    sa = side('sarjor', [(-.164, .020), (-.120, .020), (-.112, -.122), (-.156, -.130)], .0240, STEEL, 10, bevel=.003, seg=2)   # hafif geriye yatık düz şarjör
    for k in range(5): 
        for s in (-1, 1): box('kabart', s * .0120 - .0008, -.108 + k * .024, -.150 + k * -.0010, s * .0120 + .0008, -.104 + k * .024, -.124 - k * .0010, STEEL, 10, .0004, 1)
    side('sartaban', [(-.160, -.128), (-.108, -.119), (-.106, -.127), (-.159, -.137)], .0285, SIYAH, 10, bevel=.002, seg=2)
    box('kol', -.0330, .0955, -.262, -.0190, .1045, -.250, RAIL, 20, .0018); box('kol2', -.0215, .097, -.262, -.0185, .103, -.236, RAIL, 20, .0006, 1); box('kolyol', -.0206, .098, -.238, -.0196, .102, -.150, KOYU, 0, .0003, 1)
    for z, y in ((.090, .052), (-.050, .050), (.104, .096), (-.185, .054)): vida(z, y, .0208 if y > .068 else .0176)
    fatura(-.186, -.080, -.004, .026, .0190, (SIYAH, 0), 9); box('emn', -.0195, .040, .030, -.0170, .047, .060, CEL2, 0, .0008, 1); cyl('emd', .034, .044, -.0205, -.0170, .0060, CEL2, axis='x', n=12)
    # iki çubuklu katlanır dipçik
    for s in (-1, 1): cyl('cubuk', s * .0125, .098, .115, .318, .0052, STEEL, n=14); cyl('cubuk2', s * .0125, .070, .115, .318, .0044, STEEL, n=14)
    box('dipbas', -.020, .056, .118, .020, .114, .136, SIYAH, 0, .003); side('dipcik', [(.300, .060), (.300, .112), (.330, .116), (.340, .108), (.344, .010), (.330, -.030), (.316, -.030), (.314, .020)], .030, SIYAH, bevel=.005, seg=3); side('dipten', [(.338, .110), (.350, .108), (.354, .006), (.340, -.028), (.330, -.030)], .032, RUBB, bevel=.004, seg=2)
if AD == 'kr7':   # modern piyade tüfeği: kum rengi kundak ve dipçik, siyah gövde, boydan boya ray
    XK = -.011
    ust = side('ust', [(-.072, .072), (-.072, .118), (.196, .118), (.206, .110), (.206, .072)], .038, STEEL, bevel=.004, seg=3); cut(ust, .012, .084, -.014, .030, .108, .060); box('mek', .008, .086, -.012, .0172, .106, .058, CEL2, 0, .001)
    side('kovansek', [(.064, .080), (.064, .108), (.088, .092), (.088, .080)], .043, STEEL, bevel=.003, seg=2)
    side('alt', [(-.066, .020), (-.066, .074), (.206, .074), (.206, .046), (.176, .036), (.080, .036), (.032, .030), (.030, .016), (-.060, .012)], .034, STEEL, bevel=.003, seg=2)
    h = loft('kundak', [(-.345, .082, .0225, .0270), (-.342, .082, .0245, .0290), (-.080, .082, .0245, .0290), (-.070, .082, .0235, .0280)], KUM, n=24, p=3.2)
    for k in range(6):
        for s in (-1, 1): cut(h, s * .0245 - .006, .076, -.330 + k * .042, s * .0245 + .006, .088, -.304 + k * .042)
        cut(h, -.007, .045, -.330 + k * .042, .007, .060, -.304 + k * .042)
    cyl('ic', 0, .082, -.340, -.075, .0165, KOYU, n=16)
    cyl('namlu', 0, .084, -.480, -.06, .0092, STEEL); cyl('gazb', 0, .084, -.385, -.352, .0135, RAIL, bevel=.0015); box('gazu', -.006, .092, -.383, .006, .108, -.354, RAIL, 0, .002)
    al = cyl('alev', 0, .084, -.518, -.468, .0125, RAIL, hole=.0068, bevel=.0012, n=20)
    for q in range(3): a = q * math.pi / 3; [box('yarik', s * math.cos(a) * .0122 - .0018, .084 + s * math.sin(a) * .0122 - .0018, -.511, s * math.cos(a) * .0122 + .0018, .084 + s * math.sin(a) * .0122 + .0018, -.488, KOYU, 0, .0004, 1) for s in (-1, 1)]
    ray(.1175, -.340, .198); gezli(.165, -.318, .126)
    kabza(((.040, .204, .0145, .030), (.022, .207, .0150, .0245), (.000, .214, .0155, .0225), (-.028, .224, .0160, .0225), (-.054, .234, .0162, .0230), (-.074, .241, .0168, .0240), (-.080, .243, .0155, .0220)), KUM, kay=.32)
    yiv(-.064, .010, 11, lambda y: .196 - y * .35, lambda y: .226 - y * .35, .0152, KUM); korkuluk(.112, .194, .002, .038, STEEL); tetik(.160, .037)
    # kavisli şarjör
    M_ = [(-.004, .046, .0300), (-.007, .010, .0300), (-.014, -.030, .0295), (-.026, -.070, .0290), (-.043, -.110, .0285), (-.050, -.124, .0285)]; onP = [(z - b, y) for z, y, b in M_]; arP = [(z + b, y - .10 * b) for z, y, b in M_][::-1]
    side('sarjor', onP + arP, .0225, KUM, 10, bevel=.0028, seg=2); side('sartaban', [(-.083, -.120), (-.018, -.128), (-.021, -.140), (-.087, -.131)], .0265, SIYAH, 10, bevel=.002, seg=2)
    for k in range(5): y = -.100 + k * .021; z = -.004 - ((.046 - y) ** 2) * 1.62; [tas(side('kab', [(z - .022, y + .001), (z + .022, y - .004), (z + .022, y - .0075), (z - .022, y - .0025)], .0012, KUM, 10, bevel=.0004, seg=1), s * .0116) for s in (-1, 1)]
    box('kol', .0185, .092, -.022, .0445, .101, -.012, RAIL, 20, .0022); box('kol2', .0180, .0935, -.022, .0205, .0995, .012, RAIL, 20, .0006, 1)
    for z, y in ((-.052, .052), (.190, .060), (.100, .052), (.140, .052)): vida(z, y, .0176, .0036)
    cyl('emd', .176, .058, -.0205, -.0168, .0062, CEL2, axis='x', n=12); box('eml', -.0208, .0555, .160, -.0190, .0600, .178, CEL2, 0, .0006, 1); box('sbk', .0165, .040, .046, .0192, .052, .058, CEL2, 0, .0008, 1)
    # ayarlı dipçik
    cyl('boru', 0, .082, .200, .400, .0145, STEEL, n=22); cyl('somun', 0, .082, .204, .220, .0190, RAIL, bevel=.0015, n=14)
    dp = side('dipcik', [(.300, .064), (.296, .104), (.330, .110), (.468, .110), (.472, .100), (.476, -.024), (.462, -.036), (.440, -.030), (.352, .044)], .036, KUM, bevel=.006, seg=3)
    cut(dp, -.03, .012, .405, .03, .050, .452); side('dipten', [(.466, .110), (.482, .106), (.486, -.028), (.470, -.038), (.462, -.036)], .037, RUBB, bevel=.004, seg=2); fatura(.330, .392, .074, .100, .0182, (KUM, 0), 6)
if AD == 'sp8':   # siyah polimer kundaklı pompalı: boydan boya şarjör borusu, yanda yedek fişekler, ayarlı dipçik
    cyl('namlu', 0, .050, -.530, .0, .0118, STEEL); cyl('boru', 0, .018, -.505, .0, .0128, STEEL); cyl('kapak', 0, .018, -.520, -.496, .0148, RAIL, bevel=.002, n=12)
    cyl('agiz', 0, .050, -.549, -.500, .0158, RAIL, hole=.0096, bevel=.0012, n=20)
    for q in range(8): a = q * math.pi / 4; [box('dis', math.cos(a) * .0140 - .0020, .050 + math.sin(a) * .0140 - .0020, -.553, math.cos(a) * .0140 + .0020, .050 + math.sin(a) * .0140 + .0020, -.547, RAIL, 0, .0005, 1)]
    for k in range(3): [box('delik', s * .0158 - .0009, .046, -.536 + k * .011, s * .0158 + .0009, .054, -.530 + k * .011, KOYU, 0, .0003, 1) for s in (-1, 1)]
    box('kelepce', -.0080, .010, -.478, .0080, .058, -.462, RAIL, bevel=.002); cyl('kelepce2', 0, .050, -.479, -.461, .0155, RAIL, bevel=.001); cyl('kelepce3', 0, .018, -.479, -.461, .0162, RAIL, bevel=.001)
    gv = side('govde', [(-.024, .002), (-.032, .026), (-.032, .066), (-.020, .080), (.140, .080), (.178, .064), (.178, .014), (.160, .000), (.0, .000)], .041, GRI, bevel=.005, seg=3)
    cut(gv, .012, .036, .010, .030, .064, .088); cut(gv, -.012, -.010, -.005, .012, .008, .070); box('mekanizma', .006, .037, .012, .0170, .062, .088, CEL2, 0, .001); cyl('fisek', .010, .049, .030, .086, .0095, RED, n=14); cyl('fisekdip', .010, .049, .018, .030, .0100, BRASS, n=14); box('kaldirac', -.010, .003, .0, .010, .006, .066, RAIL, 0, .001)
    ray(.079, -.022, .142); gezli(.118, -.004, .0875, .022)   # kısa nişan hattı gövdenin üstünde
    side('ucarpacik', [(-.500, .060), (-.496, .084), (-.488, .084), (-.480, .060)], .006, RAIL, bevel=.001); cyl('boncuk', 0, .0845, -.4940, -.4900, .0022, RED, n=10)
    # sol yanda altı yedek fişek
    box('yatak', -.0245, .016, .004, -.0200, .062, .142, SIYAH, 0, .002)
    for k in range(6): cyl('yf', -.0315, .0, -.026, .010, .0094, RED, n=14).data.transform(Matrix.Translation((0, .044, .020 + k * .0215)) @ Matrix.Rotation(math.pi / 2, 4, 'X')); cyl('yfd', -.0315, .0, .010, .019, .0099, BRASS, n=14).data.transform(Matrix.Translation((0, .044, .020 + k * .0215)) @ Matrix.Rotation(math.pi / 2, 4, 'X'))
    secs = [(-.318, .017, .0195, .0195)]; z = -.313   # pompa: köşeli, kalın yivli
    while z < -.135: secs += [(z, .016, .0250, .0245), (z + .0150, .016, .0250, .0245), (z + .0170, .016, .0215, .0215), (z + .0225, .016, .0215, .0215)]; z += .0245
    secs += [(-.128, .016, .0250, .0245), (-.112, .018, .0190, .0190)]; loft('pompa', secs, SIYAH, 20, n=24, p=4.2)
    for s in (-1, 1): box('kol', s * .0170 - .0018, .012, -.120, s * .0170 + .0018, .022, .0, STEEL, 20, .0008, 1)
    korkuluk(.070, .150, -.031, .003, SIYAH); tetik(.104, .003)
    kabza(((.016, .182, .0165, .031), (-.004, .184, .0160, .0255), (-.022, .190, .0162, .0225), (-.050, .199, .0168, .0220), (-.078, .209, .0166, .0215), (-.100, .217, .0172, .0230), (-.107, .220, .0155, .0205)), SIYAH, kay=.30); yiv(-.092, -.018, 11, lambda y: .172 - y * .33, lambda y: .202 - y * .33, .0160, SIYAH)
    cyl('dboru', 0, .040, .172, .372, .0145, STEEL, n=22); cyl('somun', 0, .040, .176, .194, .0190, RAIL, bevel=.0015, n=14)
    dp = side('dipcik', [(.278, .022), (.276, .060), (.300, .068), (.446, .068), (.452, .058), (.456, -.058), (.440, -.068), (.420, -.062), (.330, .004)], .037, SIYAH, bevel=.006, seg=3); cut(dp, -.03, -.030, .385, .03, .008, .430); side('dipten', [(.446, .068), (.466, .062), (.474, -.056), (.452, -.070), (.440, -.068)], .038, RUBB, bevel=.004, seg=2); fatura(.306, .370, .030, .056, .0188, (SIYAH, 0), 6)
if AD == 'kuzgun':   # ağır keskin nişancı: haki iskelet gövde, kalın yivli namlu, üç delikli namlu freni, kutu şarjör, katlı çatal ayak
    XK = -.009
    cyl('namlu1', 0, .076, -.500, -.02, .0112, STEEL, r2=.0150, n=28)
    for q in range(8): a = q * math.pi / 4 + math.pi / 8; box('yiv', math.cos(a) * .0132 - .0011, .076 + math.sin(a) * .0132 - .0011, -.440, math.cos(a) * .0132 + .0011, .076 + math.sin(a) * .0132 + .0011, -.170, KOYU, 0, .0004, 1)
    fr = side('fren', [(-.560, .063), (-.560, .089), (-.488, .092), (-.482, .086), (-.482, .066), (-.488, .060)], .036, RAIL, bevel=.004, seg=2); cyl('frend', 0, .076, -.5615, -.530, .0082, KOYU, hole=.0066, n=16)
    for k in range(3): cut(fr, -.05, .066, -.552 + k * .021, .05, .086, -.541 + k * .021)
    cyl('govde', 0, .076, -.030, .205, .0178, STEEL, n=28, bevel=.002); box('govdealt', -.0150, .050, -.028, .0150, .072, .205, STEEL, 0, .003); box('kovan', .0125, .068, .045, .0188, .088, .118, KOYU, 0, .001); ray(.0905, -.024, .190)
    sasi = side('sasi', [(-.300, .040), (-.300, .068), (-.030, .070), (-.028, .058), (.206, .058), (.246, .052), (.246, .012), (.206, .006), (.128, .006), (.112, .022), (.022, .022), (.006, .026), (-.285, .030)], .040, HAKI, bevel=.005, seg=3)
    for k in range(5): cut(sasi, -.05, .044, -.282 + k * .046, .05, .058, -.254 + k * .046)
    side('ust', [(-.300, .060), (-.294, .082), (-.040, .084), (-.034, .060)], .044, HAKI, bevel=.006, seg=3); [cut(objs[-1], -.05, .066, -.278 + k * .046, .05, .077, -.250 + k * .046) for k in range(5)]
    side('sarjor', [(.026, .030), (.104, .030), (.106, -.030), (.030, -.034)], .0250, STEEL, 10, bevel=.003, seg=2); side('sartaban', [(.026, -.032), (.109, -.028), (.110, -.036), (.027, -.041)], .0290, SIYAH, 10, bevel=.002, seg=2)
    # kurma kolu: gövde içinde kayan sürgü, sağda topuzlu kol
    cyl('surgu', 0, .076, .030, .200, .0118, CEL2, 20, n=20); cyl('surguarka', 0, .076, .186, .224, .0150, STEEL, 20, bevel=.002, n=20); bm = bmesh.new(); bmesh.ops.create_cone(bm, cap_ends=True, segments=14, radius1=.0048, radius2=.0042, depth=.034); o = new(bm, 'kol'); o.data.transform(Matrix.Translation((.0265, .0600, .184)) @ Matrix.Rotation(math.radians(58), 4, 'Z') @ Matrix.Rotation(math.pi / 2, 4, 'X')); finish(o, STEEL, 20)
    bm = bmesh.new(); bmesh.ops.create_uvsphere(bm, u_segments=16, v_segments=10, radius=.0092); o = new(bm, 'topuz'); o.data.transform(Matrix.Translation((.0410, .0505, .184))); finish(o, SIYAH, 20)
    korkuluk(.176, .252, -.022, .012, HAKI); tetik(.212, .010)
    kabza(((.036, .262, .0172, .040), (.014, .268, .0168, .0345), (-.008, .280, .0170, .0315), (-.030, .294, .0172, .0305), (-.050, .307, .0174, .0310), (-.066, .317, .0180, .0325), (-.073, .321, .0162, .0295)), SIYAH, kay=.45); yiv(-.050, -.004, 8, lambda y: .266 - y * .62, lambda y: .286 - y * .62, .0164, SIYAH)
    side('koprü', [(.236, .012), (.236, .054), (.330, .054), (.330, .026), (.300, .012)], .034, HAKI, bevel=.005, seg=3)
    dp = side('dipcik', [(.318, .018), (.318, .056), (.360, .062), (.500, .062), (.508, .054), (.512, -.082), (.500, -.094), (.470, -.090), (.420, -.030), (.360, .006)], .038, HAKI, bevel=.006, seg=3); cut(dp, -.03, -.030, .440, .03, .020, .486)
    side('yanaklik', [(.352, .060), (.356, .084), (.366, .090), (.466, .090), (.474, .084), (.476, .060)], .034, SIYAH, bevel=.006, seg=3); [cyl('yd', .0, .064, z - .005, z + .005, .0070, CEL2, n=10) for z in (.380, .450)]
    side('dipten', [(.502, .064), (.520, .058), (.526, -.084), (.508, -.098), (.500, -.094)], .039, RUBB, bevel=.004, seg=2)
    box('ayakbas', -.016, .020, -.296, .016, .034, -.262, RAIL, 0, .003)
    for s in (-1, 1): cyl('ayak', s * .0170, .020, -.280, -.118, .0062, STEEL, n=14); cyl('ayak2', s * .0170, .020, -.150, -.092, .0048, CEL2, n=12); cyl('ayaklastik', s * .0170, .020, -.094, -.080, .0078, RUBB, n=12, bevel=.001)
    for z, y in ((-.016, .046), (.150, .040), (.225, .034), (.335, .040)): vida(z, y, .0212 if z < .3 else .0200, .0040)
    cyl('emd', .222, .070, -.0200, -.0150, .0055, CEL2, axis='x', n=12)
s_ = s_[s_.index('# UV + pişirme'):].replace("'pm12", "AD + '").replace("'PM12'", 'AD').replace('*me.vertices[me.loops[li].vertex_index].co', '*(me.vertices[me.loops[li].vertex_index].co + Vector((XK, 0, 0)))')
assert "'pm12" not in s_ and 'XK' in s_; exec(s_)
