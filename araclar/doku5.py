# Zehirli Ada'nın fotoğraf dokuları (map5_yerlesim.py içinden çalışır). Girdi: kaynaklar/ph5 (Poly Haven, CC0) ve build_doga.py çıktısı kaynaklar/out5.
import json
KOK_ = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'kaynaklar'); P5, O5 = KOK_ + '/ph5', KOK_ + '/out5'
SUN5 = f3((.5145, .7409, .4322)); SUN5 /= np.linalg.norm(SUN5)
ac = lambda f, n=None: np.asarray((lambda i: i.resize((n, n), Image.LANCZOS) if n else i)(Image.open(f).convert('RGB'))).astype(float) / 255
yaz5 = lambda a, ad, q=88: Image.fromarray((np.clip(a, 0, 1) * 255).astype('u1')).save(f'{A}/tex/{ad}.jpg', quality=q)
def foto(ad, n, isik=.55, yatay=True):
    """Fotoğraf dokusu; kabartması (normal haritası) güneşe göre resme işlenir, telefonda bedava olur. yatay: yerde duran doku."""
    c = ac(f'{P5}/{ad}/{ad}_Diffuse.jpg', n); m = ac(f'{P5}/{ad}/{ad}_nor_gl.jpg', n) * 2 - 1; d = ac(f'{P5}/{ad}/{ad}_Displacement.jpg', n)[..., 0]
    L = m[..., 0] * SUN5[0] + m[..., 2] * SUN5[1] - m[..., 1] * SUN5[2] if yatay else m[..., 0] * .35 + m[..., 1] * .55 + m[..., 2] * .75
    L = L / L.mean(); bl = lambda a, s: np.real(np.fft.ifft2(np.fft.fft2(a) * np.exp(-2 * (np.pi * s) ** 2 * (np.fft.fftfreq(n)[:, None] ** 2 + np.fft.fftfreq(n)[None] ** 2)))); cuk = np.clip((d - bl(d, n / 60)) / (d.std() + 1e-6), -2, 1.5)
    return c * (1 + isik * (L - 1))[..., None] * (1 + .10 * cuk)[..., None]
def ton(a, orta, doy=1.):   # ortalama renge çeker, fotoğraftaki değişim kalır
    g = a.mean(2, keepdims=True); a = g + (a - g) * doy; return a * (f3(orta) / a.reshape(-1, 3).mean(0))
def yama(n, a, b, tohum, e=.35): v = gurultu(n, a, b, tohum); return np.clip(v / e * .5 + .5, 0, 1)[..., None]
cg, sg = ton(foto('leafy_grass', 1024), (.315, .335, .195), .75), ton(foto('sparse_grass', 1024, .7), (.255, .285, .150), .8); m_ = yama(1024, 60, 260, 401); yaz5(cg * m_ + sg * (1 - m_), 'zemin5', 86)
tp1, tp2 = ton(foto('stony_dirt_path', 1024, .5), (.395, .335, .265), .55), ton(foto('farm_soil', 1024, .6), (.42, .345, .265), .7); m_ = yama(1024, 50, 240, 402); yaz5(tp1 * m_ + tp2 * (1 - m_), 'toprak5', 86)
yaz5(ton(foto('coast_sand_01', 1024, .6), (.66, .585, .455), .8), 'kum5', 86)
yaz5(ton(foto('bark_brown_02', 1024, .5, False), (.40, .355, .30), .55), 'kabuk5'); yaz5(ton(foto('pine_bark', 1024, .5, False), (.385, .30, .235), .75), 'camkabuk5')
KR = 'kiremit5'; yaz5(ton(foto('clay_roof_tiles_02', 1024, .5, False), (.49, .315, .235), .68), KR)
sm5 = ton(foto('sparse_grass', 1024, .9), (.40, .40, .40), 0.); sm5 = np.clip((sm5 - .40) * 1.7 + .46, .08, 1); yaz5(sm5 * f3((1.30, 1.03, .58)), 'saman5')
for k_, v_ in ((KR, 2.7), ('kabuk5', 1.3), ('camkabuk5', 1.3), ('saman5', 1.2)): TS[k_] = v_
# yaprak5: saydam kartların atlası (2048 x 2048)
AT5 = {}; at5 = Image.new('RGBA', (2048, 2048), (0, 0, 0, 0))
for ad, x, y, w, h in [('cam0', 0, 0, 512, 768), ('cam1', 512, 0, 512, 768), ('agac0', 1024, 0, 512, 512), ('agac1', 1536, 0, 512, 512), ('camdal0', 1024, 512, 512, 384), ('camdal1', 1536, 512, 512, 384), ('agac2', 1024, 896, 512, 512), ('agac3', 1536, 896, 512, 512), ('cali0', 0, 768, 512, 384), ('cali1', 512, 768, 512, 384), ('cali2', 0, 1152, 512, 384), ('egrelti0', 512, 1152, 512, 256), ('egrelti1', 512, 1408, 512, 256), ('ot0', 0, 1536, 512, 256), ('ot1', 0, 1792, 512, 256), ('ot2', 512, 1792, 512, 256), ('ot3', 1024, 1792, 512, 256), ('ot4', 1536, 1792, 512, 256)]:
    im = Image.open(f'{O5}/{ad}.png').convert('RGBA'); assert im.size == (w, h), ad; at5.paste(im, (x, y)); mw, mh = json.load(open(f'{O5}/{ad}.json')); al = np.asarray(im)[..., 3] > 60; ys, xs = np.where(al); AT5[ad] = dict(uv=((x + 3) / 2048, (y + 3) / 2048, (x + w - 3) / 2048, (y + h - 3) / 2048), w=mw, h=mh, dolu=(xs.min() / w, ys.min() / h, (xs.max() + 1) / w, (ys.max() + 1) / h))
a5 = np.asarray(at5).astype(float); al = np.clip(a5[..., 3:] / 255 * 1.45, 0, 1); c5 = a5[..., :3] / 255
def bulan(x, r):   # kutu bulanıklığı, saydam yerlerin rengini komşu yapraktan doldurmak için
    for ax in (0, 1): k = np.cumsum(np.pad(x, [(r + 1, r) if q == ax else (0, 0) for q in range(3)]), ax); x = (np.take(k, range(2 * r + 1, k.shape[ax]), ax) - np.take(k, range(0, k.shape[ax] - 2 * r - 1), ax)) / (2 * r + 1)
    return x
dl = c5 * (al > .5); mk = (al > .5) * 1.; dolgu = c5.copy(); bosluk = ~(al > .5)[..., 0]
for r in (60, 14, 3): p_, q_ = bulan(dl, r), bulan(mk, r); ok = (q_[..., 0] > 1e-3) & bosluk; dolgu[ok] = (p_ / np.maximum(q_, 1e-9))[ok]
dolgu = np.clip(dolgu * np.where((np.arange(2048)[:, None, None] >= 1792) & (np.arange(2048)[None, :, None] >= 512) & (np.arange(2048)[None, :, None] < 1024), .82, 1.10), 0, 1); g_ = dolgu.mean(2, keepdims=True); dolgu = np.clip(g_ + (dolgu - g_) * .92, 0, 1)
Image.fromarray((np.concatenate([dolgu, al], 2) * 255).astype('u1')).save(A + '/tex/yaprak5.png', optimize=True)
# kaya5: 4 x 2 kare, yedi kaya
KAYA5 = []; at6 = np.full((1024, 2048, 3), .4)
for i, k in enumerate((0, 2, 3, 4, 5, 6, 7)):
    im = ac(f'{O5}/kaya{k}.png'); dol = im.max(2) > .02; o = im[dol].mean(0); im[~dol] = o; g_ = im.mean(2, keepdims=True); im = g_ + (im - g_) * .55; im = im * (f3((.445, .425, .385)) / im[dol].mean(0)); x, y = i % 4 * 512, i // 4 * 512; at6[y:y + 512, x:x + 512] = im; z_ = np.load(f'{O5}/kaya{k}.npz'); L = []
    for q in range(2): v = z_[f'v{q}'].copy(); v = np.stack([v[:, 0], v[:, 2], -v[:, 1], v[:, 3], v[:, 5], -v[:, 4], (x + v[:, 6] * 512) / 2048, (y + (1 - v[:, 7]) * 512) / 1024], 1); L.append(v)
    KAYA5.append(L)
yaz5(at6, 'kaya5', 88)
