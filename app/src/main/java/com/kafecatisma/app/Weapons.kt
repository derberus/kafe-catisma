package com.kafecatisma.app

/**
 * Silah özellikleri. sound: 0 tabanca, 1 makineli, 2 piyade tüfeği, 3 pompalı, 4 keskin nişancı, 5 TK-9, 6 MK-10, 7 KT-21, 8 MD-14.
 * id: el tutuşunun ve simgenin numarası (araclar/handpose.py); 5 el bombasına ayrılmıştır.
 * spread/moveSpread: derece cinsinden sapma (durunca / koşunca eklenen). kick: her atışta namlunun kalkması (derece).
 * slot: 0 tabanca (yedek), 1 ana silah, 2 bıçak. zoomFov: nişan alınca görüş açısı.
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
            7f, 6f, 5f, 3.1f, 1, 18f, true, 0.85f, 1, 120f),
        Weapon(6, "TK-9", "Otomatik tabanca. Yedek silahının yerine geçer.", 5, 500, 21f, 3f, 24, 72, 0.105f, true,
            1.5f, 2.2f, 0.95f, 2f, 1, 55f, false, 1f, 0, 28f),
        Weapon(7, "MK-10", "Ucuz makineli. Mermiyi yağmur gibi yağdırır.", 6, 900, 17f, 3f, 32, 96, 0.06f, true,
            2f, 2.2f, 0.75f, 2f, 1, 52f, false, 0.99f, 1, 24f),
        Weapon(8, "KT-21", "Kısa piyade tüfeği. Kırmızı nokta nişangâhlı.", 7, 2400, 29f, 3.8f, 30, 90, 0.092f, true,
            0.65f, 2.8f, 0.9f, 2.5f, 1, 40f, false, 0.94f, 1, 65f),
        Weapon(9, "MD-14", "Tek tek atan güçlü tüfek. Uzakta çok isabetli.", 8, 3300, 52f, 2.6f, 20, 60, 0.21f, false,
            0.4f, 4.5f, 2.3f, 2.7f, 1, 34f, false, 0.9f, 1, 110f),
        Weapon(10, "Bıçak", "Sessiz ve hızlı. Arkadan tek vuruşta öldürür.", 0, 0, 55f, 1f, 1, 0, 0.5f, true,
            0f, 0f, 0f, 1f, 1, 72f, false, 1.1f, 2, 2f)
    )
    fun byId(id: Int) = all.firstOrNull { it.id == id }
    val pistol = all[0]
    val knife = byId(10)!!
    /** Satın alma ekranındaki sıra: ucuzdan pahalıya. */
    val shop = all.filter { it.price > 0 }.sortedBy { it.price }

    // Bombalar: 0 el bombası, 1 sis, 2 flaş
    const val HE = 0
    const val SMOKE = 1
    const val FLASH = 2
    val NADE_NAMES = arrayOf("El bombası", "Sis bombası", "Flaş bombası")
    val NADE_NOTES = arrayOf("5 metreye kadar hasar verir", "Kimse arkasını göremez", "Bakanı kör eder")
    val NADE_PRICE = intArrayOf(300, 200, 200)
    val NADE_MAX = intArrayOf(2, 1, 2)
    /** Atıldıktan sonra açılma süresi (el bombasınınki elde işler: Game.FUSE). */
    val NADE_FUSE = floatArrayOf(6f, 2f, 1.7f)
}
