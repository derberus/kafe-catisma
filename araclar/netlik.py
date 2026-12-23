# 512'lik harita dokularını, elimizdeki 1024'lük asıl fotoğraftan yeniden yapar. Renk ve parlaklık eskisiyle aynı kalır,
# yalnız ayrıntı artar. Kullanım: python araclar/netlik.py  (harita yeniden yapılırsa bundan sonra çalıştırılır)
import glob, os, sys
import numpy as np
from PIL import Image, ImageFilter
K = 'kaynaklar'; T = 'app/src/main/assets/tex'
RAW = {os.path.basename(f)[:-4]: f for d in ('polyhaven', 'ph2/tex') for f in glob.glob(f'{K}/{d}/*.jpg')}
for n, f in sorted(RAW.items()):
    p = f'{T}/{n}.jpg'
    if not os.path.exists(p): continue
    im = Image.open(p).convert('RGB')
    if im.size != (512, 512): continue
    raw = Image.open(f).convert('RGB').resize((1024, 1024), Image.LANCZOS)
    a = np.asarray(im).astype(float).reshape(-1, 3); b = np.asarray(raw.resize((512, 512), Image.LANCZOS)).astype(float).reshape(-1, 3)
    M = np.c_[b, np.ones(len(b))]; X, *_ = np.linalg.lstsq(M, a, rcond=None); err = np.abs(M @ X - a).mean()
    r = np.corrcoef((M @ X).mean(1), a.mean(1))[0, 1]
    q = np.asarray(raw).astype(float).reshape(-1, 3); o = (np.c_[q, np.ones(len(q))] @ X).reshape(1024, 1024, 3).clip(0, 255).astype('u1')
    if r < .9:   # çok düz dokular: eski rengin üstüne yalnız ince ayrıntı
        g = np.asarray(raw.convert('L')).astype(float); g -= np.asarray(raw.convert('L').filter(ImageFilter.GaussianBlur(3))); o = (np.asarray(im.resize((1024, 1024), Image.BICUBIC)).astype(float) + g[..., None] * .8).clip(0, 255).astype('u1')
    o = Image.fromarray(o).filter(ImageFilter.UnsharpMask(1.2, 45, 0)); o.save(p, quality=84)
    print('%-26s uyum %.3f fark %.1f  %d KB' % (n, r, err, os.path.getsize(p) // 1024))
