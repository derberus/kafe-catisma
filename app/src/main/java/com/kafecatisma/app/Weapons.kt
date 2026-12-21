package com.kafecatisma.app

/**
 * Silah özellikleri. sound: 0 tabanca, 1 makineli, 2 piyade tüfeği, 3 pompalı, 4 keskin nişancı.
 * spread/moveSpread: derece cinsinden sapma (durunca / koşunca eklenen). kick: her atışta namlunun kalkması (derece).
 * slot: 0 tabanca (yedek), 1 ana silah. zoomFov: nişan alınca görüş açısı.
 */
class Weapon(
    val id: Int,
    val name: String,
    val desc: String,
    val sound: Int,
    val price: Int,
    val damage: Float,
    val headMul: Float,
    val mag: Int,
    val reserve: Int,
    val interval: Float,
    val auto: Boolean,
    val spread: Float,
    val moveSpread: Float,
    val kick: Float,
    val reload: Float,
    val pellets: Int,
    val zoomFov: Float,
    val scope: Boolean,
    val speed: Float,
    val slot: Int,
    val range: Float
)

object Weapons {
    val all = arrayOf(
        Weapon(0, "P-9", "Tabanca. Her roundda bedava.", 0, 0, 27f, 3.8f, 12, 36, 0.16f, false,
            0.7f, 2.2f, 1.8f, 1.7f, 1, 55f, false, 1f, 0, 40f),
        Weapon(1, "HM-9", "Hafif makineli. Çok hızlı ateş, yakında güçlü.", 1, 1250, 22f, 3.4f, 30, 90, 0.075f, true,
            1.4f, 2.4f, 0.7f, 2.1f, 1, 50f, false, 0.97f, 1, 30f),
        Weapon(2, "OT-556", "Piyade tüfeği. Her mesafede güçlü ve isabetli.", 2, 2700, 33f, 4f, 30, 90, 0.1f, true,
            0.45f, 3.8f, 1.05f, 2.4f, 1, 45f, false, 0.92f, 1, 80f),
        Weapon(3, "PM-12", "Pompalı. Yakında tek atışta öldürür.", 3, 1800, 18f, 1.8f, 7, 28, 0.85f, false,
            4.5f, 1.5f, 4f, 3f, 8, 55f, false, 0.94f, 1, 14f),
        Weapon(4, "Kartal", "Keskin nişancı tüfeği. Dürbünle tek atış.", 4, 4700, 115f, 2.5f, 5, 20, 1.4f, false,
            7f, 6f, 5f, 3.1f, 1, 18f, true, 0.85f, 1, 120f)
    )
    val pistol get() = all[0]
}
