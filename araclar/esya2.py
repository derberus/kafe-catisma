# İkinci eşya atlası (tex/esya2.jpg, 2048x2048) ve ekran görüntüleri (tex/ekran.jpg). build_map2.py içinden çalışır; m3_props.py çıktılarını kullanır.
# put(): önce buradaki modellere bakar. kut(): üç yönden pişmiş kutu (koli, kasa, plastik kap). S2: düz boya kareleri.
PH3 = os.path.join(PH, '..', 'ph3'); r2 = np.random.default_rng(5); MOD2 = {}; S2U = {}; K2 = {}; A2 = Image.new('RGB', (2048, 2048), (90, 90, 90)); A2D = ImageDraw.Draw(A2)
def tex3(a, suf, sz, lum=None, sat=1.):
    d = Image.open(f'{PH3}/{a}/textures/{a}{suf}_diff_1k.jpg').convert('RGB'); ao = np.asarray(Image.open(f'{PH3}/{a}/textures/{a}{suf}_arm_1k.jpg').convert('RGB').resize(d.size))[..., :1] / 255. if os.path.isfile(f'{PH3}/{a}/textures/{a}{suf}_arm_1k.jpg') else 1.
    v = np.asarray(d) * (.4 + .6 * ao); g = v.mean(2, keepdims=True); v = g + (v - g) * sat; v = v * (lum * 255 / v.mean()) if lum else v
    return Image.fromarray(v.clip(0, 255).astype('u1')).resize((sz, sz), Image.LANCZOS)
C2 = {}   # (model, malzeme) -> (x, y, boy)
for i, (a, sz) in enumerate((('sofa_02', 512), ('cardboard_box_01', 512), ('cement_bag', 512), ('portable_generator', 512), ('metal_tool_chest', 512), ('modern_wooden_cabinet', 512), ('drawer_cabinet', 512), ('tool_cart', 512))): C2[a, 0] = (i % 4 * 512, i // 4 * 512, 512); A2.paste(tex3(a, '', 512, .17 if a == 'sofa_02' else None, .45 if a == 'sofa_02' else 1.), C2[a, 0][:2])
for i, (a, m, suf) in enumerate((('modern_arm_chair_01', 0, '_legs'), ('modern_arm_chair_01', 1, '_pillow'), ('modern_coffee_table_01', 0, ''), ('potted_plant_02', 0, '_pot'), ('potted_plant_02', 1, '_leaves'), ('hand_truck', 0, ''), ('wall_clock', 0, ''), ('trashbag', 0, ''), ('WetFloorSign_01', 0, ''), ('propane_tank', 0, ''), ('security_camera_01', 0, ''), ('power_box_01', 0, ''),
                                 ('worn_metal_rack', 0, ''), ('bar_chair_round_01', 0, ''), ('wooden_ladder', 0, ''), ('dartboard', 0, ''), ('outdoor_table_chair_set_01', 0, '_chair'), ('outdoor_table_chair_set_01', 1, '_table'), ('caged_hanging_light', 0, ''))):
    C2[a, m] = (i % 8 * 256, 1024 + i // 8 * 256, 256); A2.paste(tex3(a, suf, 256), C2[a, m][:2])
NM = dict(kanepe='sofa_02', berjer='modern_arm_chair_01', sehpa='modern_coffee_table_01', bitki='potted_plant_02', koli='cardboard_box_01', cimento='cement_bag', elarabasi='hand_truck', jenerator='portable_generator', saat='wall_clock', torba='trashbag', kaygan='WetFloorSign_01', tup='propane_tank', alet='metal_tool_chest', kamera='security_camera_01', sigorta='power_box_01', raf3='worn_metal_rack',
          konsol='modern_wooden_cabinet', tabure='bar_chair_round_01', merdiven3='wooden_ladder', dart='dartboard', bahce='outdoor_table_chair_set_01', cekmece='drawer_cabinet', sarkit='caged_hanging_light', tezgah='tool_cart')
for n, a in NM.items():
    z = np.load(f'{IN}/q_{n}.npz'); v = z['v'].astype(float); m = np.repeat(z['m'], 3); uv = np.clip(v[:, 6:8], .004, .996)
    for k in range(len(z['mats'])):
        x, y, s = C2.get((a, k), C2[a, 0]); v[m == k, 6:8] = (uv[m == k] * s + (x, y)) / 2048
    c = (v[:, :3].min(0) + v[:, :3].max(0)) / 2; v[:, 0] -= c[0]; v[:, 2] -= c[2]
    if n not in ('saat', 'dart', 'sigorta', 'kamera', 'sarkit'): v[:, 1] -= v[:, 1].min()
    if n in ('saat', 'dart', 'sigorta', 'kamera'): v[:, 1] -= c[1]
    u, ix = np.unique(v.round(4), axis=0, return_inverse=True); MOD2[n] = (u, ix.ravel())
# pişmiş kutular: her biri 256'lık karede ön / yan / üst (şeffaf delikler koyu)
for i, n in enumerate(('koli', 'kasa1', 'kasa2', 'kap')):
    x, y = 768 + i * 256, 1536; l, h, s = np.load(f'{IN}/k_{n}.npy'); U = {}; cr = dict(koli=((.03, .05, .97, .95),) * 3, kap=((.16, .06, .84, .97), (.16, .02, .84, .98), (.03, .02, .97, .97))).get(n, ((.01, .01, .99, .99),) * 3)
    for (v, a, b, w, q), c in zip((('on', 0, 0, 128, 104), ('ust', 0, 108, 256, 148), ('yan', 128, 0, 128, 104)), cr):
        im = Image.open(f'{IN}/k_{n}_{v}.png').convert('RGBA'); im = im.crop(tuple(int(t * e) for t, e in zip(c, im.size * 2))).resize((w, q), Image.LANCZOS); bg = Image.new('RGB', (w, q), (26, 20, 18)); bg.paste(im, (0, 0), im); a_ = np.asarray(bg).astype(float); A2.paste(Image.fromarray((a_ * (1.45 if n == 'kasa1' else 1.05)).clip(0, 255).astype('u1')), (x + a, y + b)); U[v] = ((x + a + 1) / 2048, (y + b + 1) / 2048, (x + a + w - 1) / 2048, (y + b + q - 1) / 2048)
    K2[n] = (l, h, s, U)
def kut(n, x, y, z, yaw=0., sc=(1, 1, 1), col=(1, 1, 1), size=None):
    """Taban ortası (x,y,z); size verilirse tam ölçü (en, boy, derinlik)."""
    l, h, s, U = K2[n]; l, h, s = size or (l * sc[0], h * sc[1], s * sc[2]); a = math.radians(yaw); R = np.array([[math.cos(a), 0, math.sin(a)], [0, 1, 0], [-math.sin(a), 0, math.cos(a)]]); X, Z = l / 2, s / 2
    for o, e, up, nn, t in (((-X, 0, Z), (l, 0, 0), (0, h, 0), (0, 0, 1), 'on'), ((X, 0, -Z), (-l, 0, 0), (0, h, 0), (0, 0, -1), 'on'), ((X, 0, Z), (0, 0, -s), (0, h, 0), (1, 0, 0), 'yan'), ((-X, 0, -Z), (0, 0, s), (0, h, 0), (-1, 0, 0), 'yan'), ((-X, h, Z), (l, 0, 0), (0, 0, -s), (0, 1, 0), 'ust')):
        u0, v0, u1, v1 = U[t]; P = [f3(o) + f3(e) * p + f3(up) * q for p, q in ((0, 0), (1, 0), (1, 1), (0, 1))]; add('esya2', 0, f3(P) @ R.T + (x, y, z), R @ f3(nn), [(u0, v1), (u1, v1), (u1, v0), (u0, v0)], col, [0, 1, 2, 0, 2, 3])
# elle çizilenler: klavye, kasa önü, kasa camı, fare altlığı, yazıcı, etiketler (x 768..1792, y 1280 satırındaki boş kareler) ve boyalar
A3 = {}
def pic(n, x, y, w, h, fn):
    y += 512; k = 4; im = Image.new('RGB', (w * k, h * k)); fn(ImageDraw.Draw(im), w * k, h * k, k); A2.paste(im.resize((w, h), Image.LANCZOS), (x, y)); A3[n] = ((x + .6) / 2048, (y + .6) / 2048, (x + w - .6) / 2048, (y + h - .6) / 2048)
fB = lambda s: ImageFont.truetype('C:/Windows/Fonts/arialbd.ttf', int(s))
def klavye(d, W_, H_, k):
    d.rectangle((0, 0, W_, H_), fill=(20, 20, 23)); m = 3 * k; g = (W_ - 2 * m) / 22.; hh = (H_ - 2 * m) / 6
    for r, row in enumerate(([1] * 13 + [0, 1, 1, 1], [1] * 13 + [2, .4, 1, 1, 1, .4, 1, 1, 1, 1], [1.5] + [1] * 12 + [1.5, .4, 1, 1, 1, .4, 1, 1, 1, 1], [1.8] + [1] * 11 + [2.2, 3.8, 1, 1, 1, 1], [2.3] + [1] * 10 + [2.7, 1.4, 1, 1.4, 1, 1, 1, 1], [1.3, 1.3, 1.3, 6.2, 1.3, 1.3, 1.3, 1, .4, 1, 1, 1, .4, 2, 1, 1])):
        x = m
        for w in row:
            if w >= 1:
                q = (x + .06 * g, m + r * hh + .08 * hh, x + (w - .1) * g, m + (r + .9) * hh); h_ = x / W_; c = [int(127 + 120 * math.sin(6.28 * (h_ + t))) for t in (0, .33, .66)]; d.rectangle((q[0] - k * .6, q[1] - k * .6, q[2] + k * .6, q[3] + k * .6), fill=tuple(v // 2 for v in c)); d.rectangle(q, fill=(44, 45, 50)); d.line((q[0] + g * .3, q[1] + hh * .3, q[0] + g * .5, q[1] + hh * .3), fill=tuple(c), width=max(1, k))
            x += w * g
pic('klavye', 768, 1280, 256, 96, klavye)
def onpanel(d, W_, H_, k):
    d.rectangle((0, 0, W_, H_), fill=(24, 25, 28)); d.rectangle((W_ * .06, H_ * .1, W_ * .94, H_ * .97), fill=(15, 15, 17))
    for i in range(3):
        c = (W_ * .5, H_ * (.24 + i * .28)); r = W_ * .36; q = ((60, 190, 255), (170, 80, 255), (255, 60, 150))[i]
        d.ellipse((c[0] - r, c[1] - r, c[0] + r, c[1] + r), outline=q, width=3 * k); d.ellipse((c[0] - r * .82, c[1] - r * .82, c[0] + r * .82, c[1] + r * .82), fill=tuple(v // 6 for v in q))
        for t in range(9): a = t * .698; d.line((*c, c[0] + math.cos(a) * r * .78, c[1] + math.sin(a) * r * .78), fill=tuple(v // 3 for v in q), width=3 * k)
        d.ellipse((c[0] - r * .25, c[1] - r * .25, c[0] + r * .25, c[1] + r * .25), fill=(30, 30, 34))
    d.ellipse((W_ * .12, H_ * .03, W_ * .24, H_ * .075), fill=(80, 200, 255)); d.rectangle((W_ * .4, H_ * .04, W_ * .55, H_ * .065), fill=(5, 5, 6)); d.rectangle((W_ * .62, H_ * .04, W_ * .77, H_ * .065), fill=(5, 5, 6))
pic('kasaon', 768, 1376, 80, 160, onpanel)
def cam(d, W_, H_, k):
    d.rectangle((0, 0, W_, H_), fill=(18, 18, 21)); d.rectangle((W_ * .04, H_ * .05, W_ * .96, H_ * .95), fill=(26, 22, 38)); d.rectangle((W_ * .12, H_ * .12, W_ * .72, H_ * .80), fill=(30, 34, 40)); d.rectangle((W_ * .30, H_ * .18, W_ * .52, H_ * .36), fill=(60, 62, 70)); d.ellipse((W_ * .32, H_ * .19, W_ * .50, H_ * .35), outline=(80, 210, 255), width=3 * k)
    for i in range(4): d.rectangle((W_ * (.56 + i * .035), H_ * .16, W_ * (.578 + i * .035), H_ * .42), fill=((255, 70, 160), (170, 80, 255))[i % 2])
    d.rectangle((W_ * .10, H_ * .50, W_ * .80, H_ * .62), fill=(48, 48, 54)); d.rectangle((W_ * .12, H_ * .52, W_ * .60, H_ * .54), fill=(90, 220, 255))
    for i in range(2): c = (W_ * (.26 + i * .26), H_ * .59); d.ellipse((c[0] - 14 * k, c[1] - 6 * k, c[0] + 14 * k, c[1] + 6 * k), outline=(20, 20, 24), width=2 * k)
    d.rectangle((W_ * .04, H_ * .82, W_ * .96, H_ * .95), fill=(14, 14, 16)); d.line((W_ * .1, H_ * .02, W_ * .5, H_ * .98), fill=(52, 48, 66), width=5 * k)
pic('kasayan', 848, 1376, 160, 160, cam)
def altlik(d, W_, H_, k):
    for i in range(int(W_)): t = i / W_; d.line((i, 0, i, H_), fill=(int(14 + 22 * t), int(16 + 6 * t), int(30 + 34 * t)))
    d.polygon([(W_ * .55, 0), (W_ * .75, 0), (W_ * .45, H_), (W_ * .25, H_)], fill=(30, 70, 110)); d.polygon([(W_ * .8, 0), (W_ * .84, 0), (W_ * .54, H_), (W_ * .5, H_)], fill=(200, 40, 110)); d.text((W_ * .84, H_ * .84), 'KAFE', font=fB(H_ * .16), fill=(230, 230, 240), anchor='mm')
pic('altlik', 1024, 1280, 160, 96, altlik)
def yazici(d, W_, H_, k): d.rectangle((0, 0, W_, H_), fill=(206, 206, 202)); d.rectangle((W_ * .06, H_ * .55, W_ * .94, H_ * .9), fill=(40, 42, 46)); d.rectangle((W_ * .15, H_ * .62, W_ * .85, H_ * .7), fill=(240, 240, 236)); d.rectangle((W_ * .62, H_ * .12, W_ * .94, H_ * .42), fill=(30, 34, 42)); d.rectangle((W_ * .65, H_ * .16, W_ * .82, H_ * .38), fill=(90, 160, 210)); [d.ellipse((W_ * .85, H_ * (.15 + .09 * i), W_ * .90, H_ * (.21 + .09 * i)), fill=c) for i, c in enumerate(((70, 200, 90), (230, 180, 50), (210, 60, 50)))]
pic('yazici', 1024, 1376, 128, 80, yazici)
def liste(d, W_, H_, k):
    d.rectangle((0, 0, W_, H_), fill=(24, 26, 30)); d.rectangle((3 * k, 3 * k, W_ - 3 * k, H_ - 3 * k), outline=(190, 140, 80), width=2 * k); d.text((W_ / 2, H_ * .13), 'KAFE MENÜ', font=fB(H_ * .13), fill=(255, 190, 90), anchor='mm')
    for i, (a, b) in enumerate((('Çay', '15 ₺'), ('Kahve', '45 ₺'), ('Tost', '80 ₺'), ('Ayran', '25 ₺'), ('Saatlik PC', '40 ₺'))): y = H_ * (.30 + i * .135); d.text((W_ * .09, y), a, font=fB(H_ * .09), fill=(240, 240, 235), anchor='lm'); d.text((W_ * .91, y), b, font=fB(H_ * .09), fill=(120, 220, 150), anchor='rm')
pic('menu', 1184, 1280, 224, 176, liste)
def tupet(d, W_, H_, k): d.rectangle((0, 0, W_, H_), fill=(178, 24, 20)); d.rectangle((0, H_ * .25, W_, H_ * .75), fill=(238, 236, 228)); d.text((W_ / 2, H_ * .38), 'YANGIN', font=fB(H_ * .15), fill=(170, 20, 20), anchor='mm'); d.text((W_ / 2, H_ * .55), 'SÖNDÜRÜCÜ', font=fB(H_ * .12), fill=(170, 20, 20), anchor='mm'); d.text((W_ / 2, H_ * .68), '6 KG  ABC TOZ', font=fB(H_ * .08), fill=(30, 30, 30), anchor='mm')
pic('tupet', 1408, 1280, 128, 96, tupet)
def sable(d, W_, H_, k): d.rectangle((0, 0, W_, H_), fill=(196, 160, 112)); [d.line((0, y, W_, y + k * r2.integers(-2, 3)), fill=(int(186 + r2.integers(-14, 10)), 148, 100), width=k) for y in range(0, int(H_), 3 * k)]; d.text((W_ * .5, H_ * .30), 'DİKKAT', font=fB(H_ * .26), fill=(50, 36, 26), anchor='mm'); d.text((W_ * .5, H_ * .56), 'KIRILACAK EŞYA', font=fB(H_ * .14), fill=(50, 36, 26), anchor='mm'); [d.polygon([(W_ * c, H_ * .70), (W_ * (c + .06), H_ * .80), (W_ * (c + .025), H_ * .80), (W_ * (c + .025), H_ * .93), (W_ * (c - .025), H_ * .93), (W_ * (c - .025), H_ * .80), (W_ * (c - .06), H_ * .80)], fill=(50, 36, 26)) for c in (.42, .58)]
pic('sablon', 1408, 1376, 128, 96, sable)
def tablo(d, W_, H_, k):
    for y in range(int(H_)): t = y / H_; d.line((0, y, W_, y), fill=(int(30 + 200 * t), int(20 + 70 * t), int(80 + 40 * (1 - t))))
    d.ellipse((W_ * .3, H_ * .25, W_ * .7, H_ * .8), fill=(255, 190, 90)); [d.rectangle((W_ * a, H_ * (1 - h), W_ * (a + .11), H_), fill=(16, 12, 34)) for a, h in ((0, .35), (.11, .5), (.24, .3), (.36, .62), (.49, .4), (.6, .55), (.73, .33), (.86, .47))]
pic('tablo', 1536, 1280, 160, 176, tablo)
def izgara(d, W_, H_, k): d.rectangle((0, 0, W_, H_), fill=(214, 214, 210)); [d.rectangle((W_ * .08, H_ * (.08 + i * .105), W_ * .92, H_ * (.14 + i * .105)), fill=(70, 72, 74)) for i in range(8)]
pic('izgara', 1696, 1280, 96, 96, izgara)
def split(d, W_, H_, k): d.rectangle((0, 0, W_, H_), fill=(232, 232, 228)); d.rectangle((0, H_ * .72, W_, H_ * .92), fill=(90, 92, 94)); [d.line((0, H_ * (.75 + i * .05), W_, H_ * (.75 + i * .05)), fill=(190, 190, 188), width=k) for i in range(4)]; d.text((W_ * .88, H_ * .5), '22°', font=fB(H_ * .22), fill=(90, 200, 230), anchor='mm'); d.line((0, H_ * .3, W_, H_ * .3), fill=(200, 200, 198), width=k)
pic('split', 1536, 1456, 256, 80, split)
def santiye(d, W_, H_, k): d.rectangle((0, 0, W_, H_), fill=(240, 190, 30)); d.rectangle((3 * k, 3 * k, W_ - 3 * k, H_ - 3 * k), outline=(20, 20, 20), width=2 * k); d.polygon([(W_ * .5, H_ * .1), (W_ * .68, H_ * .46), (W_ * .32, H_ * .46)], fill=(20, 20, 20)); d.text((W_ * .5, H_ * .345), '!', font=fB(H_ * .28), fill=(240, 190, 30), anchor='mm'); d.text((W_ * .5, H_ * .61), 'ŞANTİYE', font=fB(H_ * .2), fill=(20, 20, 20), anchor='mm'); d.text((W_ * .5, H_ * .81), 'GİRİLMEZ', font=fB(H_ * .17), fill=(170, 20, 20), anchor='mm')
pic('santiye', 1696, 1376, 96, 80, santiye)
def urun(d, W_, H_, k):   # raf ürünleri
    d.rectangle((0, 0, W_, H_), fill=(24, 20, 18)); x = 2 * k
    while x < W_ - 6 * k:
        w = int(r2.integers(7, 15)) * k; h = H_ * r2.uniform(.6, .95); c = tuple(int(v) for v in f3([(200, 40, 35), (235, 180, 40), (40, 110, 190), (60, 150, 70), (235, 235, 230), (220, 100, 30), (110, 50, 130)][r2.integers(7)]) * r2.uniform(.8, 1.05)); d.rounded_rectangle((x, H_ - h, x + w, H_), 2 * k, fill=c); d.rectangle((x, H_ - h * .62, x + w, H_ - h * .36), fill=tuple(min(255, v + 70) for v in c)); d.line((x + w * .25, H_ - h * .5, x + w * .75, H_ - h * .5), fill=(30, 30, 30), width=k); x += w + k
pic('urun', 1152, 1376, 256, 64, urun)
S2 = dict(deri=(24, 24, 26), kirmizi=(150, 22, 26), mor=(92, 36, 130), mavi=(24, 74, 140), seramik=(226, 228, 226), krom=(150, 154, 158), masa=(34, 35, 39), masaust=(58, 48, 42), cyan=(70, 215, 255), pembe=(255, 70, 180), eflatun=(170, 80, 255), turuncu=(214, 96, 26), cam=(120, 170, 184), kumas=(26, 104, 58), ahsap=(118, 80, 50), beyaz=(222, 222, 218), lacivert=(28, 40, 66), pasli=(112, 74, 52), sari=(218, 162, 34), gri=(98, 100, 104), sicak=(255, 236, 200))
for i, (n, c) in enumerate(S2.items()):
    x, y = 1792 + i % 4 * 64, 1536 + i // 4 * 64
    if y >= 1792: x, y = (i - 16) * 64, 1792
    g = np.asarray(Image.fromarray((r2.random((12, 12)) * 255).astype('u1')).resize((64, 64), Image.BICUBIC), float)[..., None] / 255; A2.paste(Image.fromarray((f3(c) * (.92 + .13 * g)).clip(0, 255).astype('u1')), (x, y)); S2U[n] = ((x + 32) / 2048, (y + 32) / 2048)
def agac(n, x, y, c, budak):   # ince damarlı tahta (sandık çıtası, tezgâh)
    g = sum(np.asarray(Image.fromarray((r2.random((a, b)) * 255).astype('u1')).resize((512, 128), Image.BICUBIC), float) / 255 * w for a, b, w in ((64, 5, .5), (128, 9, .3), (10, 3, .2))); yy, xx = np.mgrid[0:128, 0:512]
    for _ in range(budak): a, b = r2.uniform(0, 512), r2.uniform(0, 128); d = np.hypot((xx - a) / 2.2, yy - b); g -= .55 * np.exp(-(d / 5.) ** 2); g += .12 * np.sin(d * .9) * np.exp(-d / 22)
    A2.paste(Image.fromarray((f3(c) * (.62 + .66 * g)[..., None]).clip(0, 255).astype('u1')), (x, y)); A3[n] = ((x + 1) / 2048, (y + 1) / 2048, (x + 511) / 2048, (y + 127) / 2048)
agac('cita', 256, 1792, (196, 158, 108), 9); agac('damar', 256, 1920, (116, 76, 48), 3)
A2.save(A + '/tex/esya2.jpg', quality=90)
# ekranlar: 4 x 4 kare, 256x128 (oyun sahneleri, masaüstü, sohbet, skor, video)
EK = Image.new('RGB', (1024, 1024)); SC = sorted(f for f in os.listdir(IN) if f.startswith('oyunici_')); EKU = []
def hud(d, x, y, k):
    cx, cy = x + 256, y + 128; [d.line((cx + a, cy + b, cx + c, cy + e), fill=(130, 255, 130), width=2) for a, b, c, e in ((-14, 0, -5, 0), (5, 0, 14, 0), (0, -14, 0, -5), (0, 5, 0, 14))]; d.rectangle((x + 14, y + 226, x + 120, y + 240), fill=(20, 40, 26)); d.rectangle((x + 14, y + 226, x + 40 + k * 17 % 80, y + 240), fill=(70, 210, 100)); d.text((x + 496, y + 244), str((30, 12, 7, 24)[k % 4]), font=fB(34), fill=(255, 255, 255), anchor='rs'); d.rectangle((x + 440, y + 10, x + 500, y + 60), fill=(18, 34, 28)); d.ellipse((x + 466, y + 30, x + 474, y + 38), fill=(255, 220, 80)); d.text((cx, y + 22), f'{k + 3} : {k + 1}', font=fB(24), fill=(255, 255, 255), anchor='mm')
for i in range(8):
    im = Image.new('RGB', (512, 256)); d = ImageDraw.Draw(im)
    if i < 5 and SC: im.paste(Image.open(f'{IN}/{SC[i % len(SC)]}').convert('RGB').resize((512, 256), Image.LANCZOS)); hud(d, 0, 0, i)
    elif i == 5:
        for y in range(256): d.line((0, y, 512, y), fill=(20 + y // 8, 40 + y // 5, 90 + y // 3))
        d.polygon([(0, 256), (150, 130), (260, 210), (370, 110), (512, 230), (512, 256)], fill=(18, 40, 60)); d.rectangle((0, 238, 512, 256), fill=(16, 18, 24)); [d.rounded_rectangle((14 + (k // 4) * 44, 14 + (k % 4) * 50, 42 + (k // 4) * 44, 42 + (k % 4) * 50), 5, fill=c) for k, c in enumerate(((230, 80, 60), (60, 150, 230), (250, 190, 60), (90, 200, 120), (160, 90, 220), (240, 240, 240)))]; d.rounded_rectangle((190, 40, 470, 190), 6, fill=(240, 242, 246)); d.rectangle((190, 40, 470, 60), fill=(60, 90, 150)); [d.rectangle((204, 74 + k * 18, 440 - k * 23 % 90, 82 + k * 18), fill=(150, 156, 170)) for k in range(6)]
    elif i == 6:
        d.rectangle((0, 0, 512, 256), fill=(16, 18, 26)); d.text((256, 26), 'SKOR TABLOSU', font=fB(26), fill=(255, 200, 80), anchor='mm')
        for q in range(8): c = (36, 60, 110) if q < 4 else (110, 42, 46); d.rectangle((50, 48 + q * 24 + (q > 3) * 6, 462, 68 + q * 24 + (q > 3) * 6), fill=c); d.text((62, 58 + q * 24 + (q > 3) * 6), ('Kaan', 'Efe', 'Mert', 'Deniz', 'Baran', 'Ozan', 'Tuna', 'Arda')[q], font=fB(15), fill=(255, 255, 255), anchor='lm'); d.text((440, 58 + q * 24 + (q > 3) * 6), f'{19 - q * 2}   {5 + q}', font=fB(15), fill=(255, 255, 255), anchor='rm')
    else:
        d.rectangle((0, 0, 512, 256), fill=(28, 30, 38)); d.rectangle((0, 0, 110, 256), fill=(20, 21, 27)); [d.ellipse((12, 14 + k * 38, 38, 40 + k * 38), fill=c) for k, c in enumerate(((240, 120, 80), (90, 160, 240), (120, 210, 130), (220, 190, 90), (190, 110, 220), (120, 130, 150)))]; [d.rounded_rectangle((130 + (k % 2) * 90, 18 + k * 38, 300 + (k % 2) * 90, 46 + k * 38), 8, fill=(50, 90, 170) if k % 2 else (52, 55, 66)) for k in range(6)]
    a = np.asarray(im).astype(float); a = np.where(a < 0, 0, a) * 1.05 + 6; EK.paste(Image.fromarray(a.clip(0, 255).astype('u1')), (i % 2 * 512, i // 2 * 256)); u, v = i % 2 / 2, i // 2 / 4; EKU.append([(u + .002, v + .248), (u + .498, v + .248), (u + .498, v + .002), (u + .002, v + .002)])
EK.save(A + '/tex/ekran.jpg', quality=88)
put1 = put
def put(n, x, y, z, yaw=0., s=1., col=(1, 1, 1), sc=None, rx=0., rz=0.):
    if n not in MOD2: return put1(n, x, y, z, yaw, s, col, sc, rx)
    v, I = MOD2[n]; P = v[:, :3] * (f3(sc) if sc is not None else s); N = v[:, 3:6]
    for t, (i, j) in ((rx, (1, 2)), (rz, (0, 1))):
        if t: a = math.radians(t); R = np.eye(3); R[i, i] = R[j, j] = math.cos(a); R[i, j] = -math.sin(a); R[j, i] = math.sin(a); P = P @ R.T; N = N @ R.T
    a = math.radians(yaw); R = np.array([[math.cos(a), 0, math.sin(a)], [0, 1, 0], [-math.sin(a), 0, math.cos(a)]]); add('esya2', 0, P @ R.T + (x, y, z), N @ R.T, v[:, 6:8], col, I)
def rbox(c, x0, y0, z0, x1, y1, z1, r=.015, col=(1, 1, 1), F=None):
    """Kenarları pahlı kutu; c: S2 boyası. F: (merkez x, z, yaw) verilirse o noktaya göre yerel ölçüdür."""
    u = S2U[c] if c in S2U else SWU[c]; tx = 'esya2' if c in S2U else 'esya'; x0, x1 = sorted((x0, x1)); y0, y1 = sorted((y0, y1)); z0, z1 = sorted((z0, z1)); r = min(r, (x1 - x0) * .45, (y1 - y0) * .45, (z1 - z0) * .45); lo, hi = f3((x0, y0, z0)), f3((x1, y1, z1)); P, N, I = [], [], []
    for ax in range(3):
        a, b = (ax + 1) % 3, (ax + 2) % 3
        for s in (0, 1):
            n = np.zeros(3); n[ax] = s * 2 - 1; q = []
            for i, j in ((0, 0), (1, 0), (1, 1), (0, 1)): p = np.zeros(3); p[ax] = (lo, hi)[s][ax]; p[a] = hi[a] - r if i else lo[a] + r; p[b] = hi[b] - r if j else lo[b] + r; q.append(p)
            k = len(P); P += q; N += [n] * 4; I += [k, k + 1, k + 2, k, k + 2, k + 3] if s else [k, k + 2, k + 1, k, k + 3, k + 2]
        for sa in (0, 1):
            for sb in (0, 1):   # ax boyunca giden kenarın pahı
                na, nb = np.zeros(3), np.zeros(3); na[a] = sa * 2 - 1; nb[b] = sb * 2 - 1; k = len(P)
                for t in (0, 1):
                    p = np.zeros(3); p[ax] = hi[ax] - r if t else lo[ax] + r; p1, p2 = p.copy(), p.copy(); p1[a] = (lo, hi)[sa][a]; p1[b] = hi[b] - r if sb else lo[b] + r; p2[b] = (lo, hi)[sb][b]; p2[a] = hi[a] - r if sa else lo[a] + r; P += [p1, p2]; N += [na, nb]
                I += [k, k + 1, k + 3, k, k + 3, k + 2]
    for sx in (0, 1):   # sekiz köşe
        for sy in (0, 1):
            for sz_ in (0, 1):
                s = np.array([sx, sy, sz_]); c_ = np.where(s, hi, lo); g = 1 - 2 * s; k = len(P)
                for ax in range(3): p = c_ + g * r; p[ax] = c_[ax]; n = np.zeros(3); n[ax] = -g[ax]; P.append(p); N.append(n)
                I += [k, k + 1, k + 2] if s.sum() % 2 else [k, k + 2, k + 1]
    P, N = f3(P), f3(N)
    if F: a = math.radians(F[2]); R = np.array([[math.cos(a), 0, math.sin(a)], [0, 1, 0], [-math.sin(a), 0, math.cos(a)]]); P = P @ R.T + (F[0], 0, F[1]); N = N @ R.T
    add(tx, 0, P, N, [u] * len(P), col, I)
def fr(F, p):   # yerel -> dünya
    a = math.radians(F[2]); return (F[0] + p[0] * math.cos(a) + p[2] * math.sin(a), p[1], F[1] - p[0] * math.sin(a) + p[2] * math.cos(a))
def yuz(tx, U, F, a, b, c, d, col=(1, 1, 1), flag=0):
    u0, v0, u1, v1 = U if len(U) == 4 and np.ndim(U) == 1 else (None,) * 4; quad(tx, *(fr(F, p) for p in (a, b, c, d)), uv=U if u0 is None else [(u0, v1), (u1, v1), (u1, v0), (u0, v0)], col=col, flag=flag)
def boru(c, pts, r, n=6, F=None, flag=0): tube('esya2' if c in S2U else 'esya', [fr(F, p) for p in pts] if F else pts, r, n=n, flag=flag, uv=S2U.get(c) or SWU[c])
def torna(c, x, z, prof, n=12, F=None):
    if F: x, _, z = fr(F, (x, 0, z))
    lathe('esya2' if c in S2U else 'esya', x, z, prof, n=n, uv=S2U.get(c) or SWU[c])
uvq = lambda U: [(U[0], U[3]), (U[2], U[3]), (U[2], U[1]), (U[0], U[1])]
def cita(x0, y0, z0, x1, y1, z1, n='cita', col=(1, 1, 1), skip=''):
    """Tahta çubuk: damar uzun kenar boyunca."""
    U = A3[n]; L = max(x1 - x0, y1 - y0, z1 - z0); a = U[0] + (U[2] - U[0]) * float(r2.uniform(0, max(.001, 1 - min(1, L / 1.6)))); b = min(U[2], a + (U[2] - U[0]) * min(1, L / 1.6)); q = U[1] + (U[3] - U[1]) * float(r2.uniform(0, .7)); w = q + (U[3] - U[1]) * .28; u = [(a, w), (b, w), (b, q), (a, q)]; v = u[1:] + u[:1]; k = float(r2.uniform(.86, 1.1)); c = f3(col) * k; dx, dy, dz = x1 - x0, y1 - y0, z1 - z0
    for f, uv in (('ns', u if dx >= dy else v), ('ew', u if dz >= dy else v), ('tb', u if dx >= dz else v)): vbox('esya2', x0, y0, z0, x1, y1, z1, col=c, uv=uv, skip=''.join(t for t in 'nsewtb' if t not in f) + skip)
def sandik(x, y, z, s, yazi=True):
    """Çıtalı nakliye sandığı (kenar s)."""
    e = .025; vbox('esya2', x + e, y + .02, z + e, x + s - e, y + s - .02, z + s - e, uv=[S2U['ahsap']] * 4, col=(.45, .42, .4)); n = 5; h = (s - .02) / n
    for i in range(n):
        a, b = y + .01 + i * h + .006, y + .01 + (i + 1) * h - .006; cita(x + .02, a, z + .012, x + s - .02, b, z + s - .012, skip='ewtb'); cita(x + .012, a, z + .02, x + s - .012, b, z + s - .02, skip='nstb'); q = z + .01 + i * h; cita(x + .01, y + s - .03, q + .006, x + s - .01, y + s - .012, q + h - .006, skip='nsewb')
    w = .085 * s + .02
    for a, b in ((y, y + w), (y + s - w, y + s)):
        for q in (z, z + s - .02): cita(x, a, q, x + s, b, q + .02)
        for q in (x, x + s - .02): cita(q, a, z + .02, q + .02, b, z + s - .02)
    for a in (x, x + s - w):
        for q in (z, z + s - .02): cita(a, y + w, q, a + w, y + s - w, q + .02)
    for a in (z + .02, z + s - w - .02):
        for q in (x, x + s - .02): cita(q, y + w, a, q + .02, y + s - w, a + w)
    U = A3['cita']; uv = [(U[0], U[3] * .5 + U[1] * .5), (U[2], U[3] * .5 + U[1] * .5), (U[2], U[1]), (U[0], U[1])]; t = w * .7
    for q, d in ((z + s - .004, 1), (z + .004, -1)): a, b = (x + w, x + s - w) if d > 0 else (x + s - w, x + w); quad('esya2', (a, y + w, q), (a + d * t, y + w, q), (b, y + s - w, q), (b - d * t, y + s - w, q), uv=uv)
    if yazi:
        for q, d in ((x + s - .006, 1), (x + .006, -1)): c, k = z + s / 2, s * .3; quad('esya2', (q, y + s * .28, c + d * k), (q, y + s * .28, c - d * k), (q, y + s * .73, c - d * k), (q, y + s * .73, c + d * k), uv=uvq(A3['sablon']))
def sandik3(x, y, z, dx, dy, dz, k=1.):
    """Farklı en, boy ve derinlikte çıtalı sandık."""
    global add
    eski, m = add, f3((dx, dy, dz))
    def olc(tx, fl, P, N, U, C, I, **kw): return eski(tx, fl, f3(P) * m + (x, y, z), N, U, f3(C) * k, I, **kw)
    add = olc
    try: sandik(0, 0, 0, 1.)
    finally: add = eski
def palet(x0, z0, x1, z1, y=0.):
    n = 6; w = (z1 - z0) / n
    for i in range(n): cita(x0, y + .10, z0 + i * w + .012, x1, y + .125, z0 + (i + 1) * w - .012)
    for i in range(3): a = x0 + (x1 - x0 - .1) * i / 2; cita(a, y, z0, a + .1, y + .10, z1)
def yigin(n, x0, y0, z0, x1, y1, z1, bos=0., don=2.5):
    """Hacmi pişmiş kutularla (koli/kasa/kap) doldurur; bos: üst sırada eksik kutu oranı."""
    l, h, s, _ = K2[n]; k = 1.35 if n == 'koli' else 1.25 if n.startswith('kasa') else 1.; a, b, c = [max(1, round(float(t))) for t in ((x1 - x0) / (l * k), (y1 - y0) / (h * k), (z1 - z0) / (s * k))]; dx, dy, dz = (x1 - x0) / a, (y1 - y0) / b, (z1 - z0) / c
    for j in range(b):
        for i in range(a):
            for m in range(c):
                if j == b - 1 and b > 1 and r2.random() < bos: continue
                g = float(r2.uniform(.88, 1.08)); kut(n, x0 + (i + .5) * dx, y0 + j * dy, z0 + (m + .5) * dz, float(r2.uniform(-don, don)) + (180 if r2.random() < .5 else 0), size=(dx * .965, dy * (.998 if n == 'koli' else .985), dz * .965), col=(g, g, g))
def cimentolar(x0, y0, z0, x1, z1, kat):
    nx, nz = max(1, round((x1 - x0) / .5)), max(1, round((z1 - z0) / .74))
    for j in range(kat):
        for i in range(nx):
            for m in range(nz): put('cimento', x0 + (i + .5) * (x1 - x0) / nx + float(r2.uniform(-.015, .015)), y0 + j * .165, z0 + (m + .5) * (z1 - z0) / nz + float(r2.uniform(-.015, .015)), (180 if (i + j) % 2 else 0) + float(r2.uniform(-3, 3)), sc=((x1 - x0) / nx / .47, .93, (z1 - z0) / nz / .71))
def yanduvar(x0, z0, x1, z1, st, y0, y1, k):   # komşusundan yüksek kalan yan yüz
    _, e, nn = AX[k]; L = (x1 - x0) if k in 'ns' else (z1 - z0); o = f3(dict(s=(x0, 0, z1), n=(x1, 0, z0), e=(x1, 0, z1), w=(x0, 0, z0))[k])
    for y in np.arange(y0, y1 - .1, 3.):
        for i in range(math.ceil(L / 3 - .01)): put_panel(st, 'duvar', o + f3(e) * i * 3, e, nn, float(y), min(3., L - i * 3))
    strip(st, 'crown', o, e, nn, L, y1 - .02, .75 if st != 'fabrika' else .32, .06, .3)
