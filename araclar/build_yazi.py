# Oyunun yazı tipi: Barlow Condensed (SIL Open Font License 1.1, assets/yazi/OFL.txt). Yalnız gereken harfler alınır, boyu oyundaki ölçülere göre büyütülür.
# Kullanım: python -P araclar/build_yazi.py <indirilen klasör>
import os, sys, shutil
from fontTools import subset
from fontTools.ttLib import TTFont
SRC = sys.argv[1]; OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'app', 'src', 'main', 'assets', 'yazi'); os.makedirs(OUT, exist_ok=True)
for a, b in (('Bold', 'kalin'), ('SemiBold', 'ince')):
    f = TTFont(f'{SRC}/BarlowCondensed-{a}.ttf'); o = subset.Options(); o.layout_features = ['kern', 'mark', 'ccmp', 'locl']; o.name_IDs = ['*']
    s = subset.Subsetter(o); s.populate(unicodes=list(range(32, 0x180)) + [0x2013, 0x2014, 0x2018, 0x2019, 0x201C, 0x201D, 0x2022, 0x2026, 0x203A, 0x221E, 0x20BA, 0x2212]); s.subset(f)
    f['head'].unitsPerEm = 925; f.save(f'{OUT}/{b}.ttf'); print(b, os.path.getsize(f'{OUT}/{b}.ttf'))
shutil.copy(f'{SRC}/OFL.txt', OUT)
