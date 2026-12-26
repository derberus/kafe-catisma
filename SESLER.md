# Ses kaynakları

Silah sesi, tetik "tık" sesi ve şarjörün yere düşme sesi kodla üretilir (`Sounds.kt`).

`app/src/main/res/raw/` içindeki gerçek kayıtlar CC0 (kamu malı) lisanslıdır:

| Dosyalar | Kaynak |
|---|---|
| `mag_out`, `mag_in`, `rack_back`, `slide_forward` | "Handgun Reload Sound Effect", zer0_sol — https://opengameart.org/content/handgun-reload-sound-effect |
| `casing_1` … `casing_5` | "Bouncing Shell Casings (Various Sizes)", GryffDavid — https://freesound.org/s/318964/ |

## Görseller

## Modeller ve gerçek silah sesleri (hepsi CC0 / kamu malı)

- Silah modelleri (1911, MP5, AK47, M700, TEC-9, MAC-10, bullpup tüfek, M14): "Classic Weapons Pack" — Stein Games (itch.io), CC0.
  `app/src/main/assets/models/*.mdl/.jpg` dosyalarına `araclar/export_weapon.py` ile dönüştürüldü (küçültüldü).
- Asker gövdesi: "Universal Base Characters" — Quaternius, CC0. Kask, yelek, kamuflaj ve eldiven
  `araclar/export_soldier.py` içinde eklendi.
- Animasyonlar: "Universal Animation Library" — Quaternius, CC0.
- Atış sesleri (`res/raw/s_*.ogg`): "audio.zip" silah ses paketi (itch.io), CC0.

## Harita dokuları
Poly Haven (polyhaven.com), CC0: brick_wall_001, plastered_wall_02, painted_concrete_02,
concrete_floor_worn_001, asphalt_02, cobblestone_floor_001, worn_planks, rusty_metal_02,
corrugated_iron_02 (1K JPG, oyunda 512 px'e küçültüldü).

## Kartal atış sesi
s_sniper_1/2: audio.zip içindeki M14 atışı (pesleştirilmiş), 7.62 yakın çatırtı ve 7.62 uzak yankı
katmanlarının karışımı (CC0 kayıtlardan üretildi).

## Bina cepheleri
ambientCG (ambientcg.com), CC0: Facade018A, Facade006, Facade020A, Facade019A (renk dokuları, 512 px).

## Araçlar
mint.gg ücretsiz modeller, CC0 1.0 (sitenin yapay zekâ aracıyla üretilmiş): black-sedan-car, black-suv,
blue-city-car, refrigerated-delivery-van. araclar/export_car.py ile sadeleştirildi (8000 üçgen).

## Silah ve adım sesleri (v0.1.10+)
araclar/build_sounds.py: audio.zip (CC0) içindeki M9, MP5, HK416, M14 atışları + 9mm/5.56/7.62 çatırtı ve
dış yankı katmanları. Pompalı sesi M14'ün kalın perdeye çekilmesiyle üretildi.
Adımlar: OpenGameArt, TinyWorlds "Different steps on wood, stone, leaves, gravel and mud" (CC0).

## Konuşmalar (e_*.ogg)
Kenney (www.kenney.nl) "Voiceover Pack" ve "Voiceover Pack: Fighter", CC0. Gerçek seslendirme kayıtları; araclar/kenney_ses.py kırpar ve düzeyi eşitler.
Türkçe kayıtlar gelince yerlerine konacak (SESLENDIRME.md, araclar/kayit_sunucu.py).

## Kendi ürettiğimiz görseller
- PM-12 pompalı: araclar/build_shotgun.py (Blender, kendi tasarımımız).
- Dükkân cepheleri: araclar/build_shops.py; gökyüzü: araclar/build_sky.py; ağaç, lamba, bariyer, durak, tabela,
  koltuk, forklift vb.: araclar/build_city.py. Dükkân ve etkinlik adları uydurmadır.
- Kullanım: `blender -b --factory-startup --python araclar/build_shops.py -- <geçici> 0 8`, sonra
  `python -P araclar/build_city.py <geçici> app/src/main/assets` (geçici klasörde monitörler için oyun.jpg de gerekir).
- Silah simgeleri: araclar/build_icons.py (oyundaki modellerden). Yürüyüş: export_soldier.py içindeki GAIT (kendi hesabımız).
- Efektler: Effects.kt (patlama, namlu ateşi, duman, yol çizgisi); doku araclar/build_fx.py, bomba modeli araclar/build_grenade.py. Hepsi kendi yapımımız.

## Çatışma hissi

- `s_yanki_*` (kapalı ve açık alan yankısı) ve `s_madalya_*`: `araclar/build_hissi.py` ile tamamen hesapla üretildi.
- Düşüş hareketleri (`death2`..`death7`): `araclar/olum_klipleri.py` ile üretildi; `asker_giysi.py` çalışınca yeniden çalıştırılmalı.

## Araç hasarı

- `s_lastik_pat`, `s_alev`, `s_arac_patla`, `d_ates`, `d_jant`: `araclar/build_arachasar.py`. Patlamanın gövdesi audio.zip (CC0) kayıtlarından, kalanı hesapla üretildi.
- Buggy, askeri cip ve bütün arabaların tekerleri: `araclar/build_savasarac.py` (kendi tasarımımız), ardından `araclar/arac_golge.py`.
