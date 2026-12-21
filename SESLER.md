# Ses kaynakları

Silah sesi, tetik "tık" sesi ve şarjörün yere düşme sesi kodla üretilir (`Sounds.kt`).

`app/src/main/res/raw/` içindeki gerçek kayıtlar CC0 (kamu malı) lisanslıdır:

| Dosyalar | Kaynak |
|---|---|
| `mag_out`, `mag_in`, `rack_back`, `slide_forward` | "Handgun Reload Sound Effect", zer0_sol — https://opengameart.org/content/handgun-reload-sound-effect |
| `casing_1` … `casing_5` | "Bouncing Shell Casings (Various Sizes)", GryffDavid — https://freesound.org/s/318964/ |

## Görseller

## Modeller ve gerçek silah sesleri (hepsi CC0 / kamu malı)

- Silah modelleri (1911, MP5, AK47, M700): "Classic Weapons Pack" — Stein Games (itch.io), CC0.
  `app/src/main/assets/models/*.mdl/.jpg` dosyalarına `araclar/export_weapon.py` ile dönüştürüldü (küçültüldü).
- Asker gövdesi: "Universal Base Characters" — Quaternius, CC0. Kask, yelek, kamuflaj ve eldiven
  `araclar/export_soldier.py` içinde eklendi.
- Animasyonlar: "Universal Animation Library" — Quaternius, CC0.
- Atış sesleri (`res/raw/s_*.ogg`): "audio.zip" silah ses paketi (itch.io), CC0.
