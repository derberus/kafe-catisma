package com.kafecatisma.app

/**
 * Silah özellikleri. sound: 0 tabanca, 1 makineli, 2 piyade tüfeği, 3 pompalı, 4 keskin nişancı, 5 TK-9, 6 MK-10, 7 KT-21, 8 MD-14, 9-13 yeni silahlar.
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
    val range: Float,
    /** Yardım sandığından çıkan altın silah. */
    val gold: Boolean = false,
    /** Elleri, kurması, doldurması ve sırttaki yeri bu silahınkiyle aynıdır. */
    val like: Int = id
) {
    /** Yalnız paraşüt ve hayatta kalma türlerinde bulunur, satılmaz. */
    val wild get() = id >= Weapons.WILD
    /** Modeli ve ölçüleri tabloda kaçıncı sırada (Renderer). */
    val row get() = if (wild) id - Weapons.WILD + 11 else id
}

object Weapons {
    /** Yeni silahların ilk numarası (araclar/build_yenisilah.py). */
    const val WILD = 20
    // Dürbünler: 0 kırmızı nokta (1x), 1: 2x, 2: 3x, 3: 4x, 4: 6x, 5: 8x; -1: yok
    val ZOOM = intArrayOf(1, 2, 3, 4, 6, 8)
    /** Dürbünde camın çapı, ekranın yüksekliğine oranla: çevresinde dürbünün kendisi ve ortalık görünür. */
    val LENS = floatArrayOf(0f, 0.47f, 0.48f, 0.62f, 0.65f, 0.67f)
    /** Silaha takılabilen en güçlü dürbün: tabancaya yalnız 1x, makinelilere en çok 6x, tek tek atan uzun tüfeklere hepsi. */
    fun maxOptic(w: Weapon) = if (w.slot == 0) 0 else if (w.slot > 1) -1 else if (w.like == 4 || w.id == 9) 5 else 4
    /** Silahla birlikte gelen dürbün. */
    fun stockOptic(w: Weapon) = if (w.like == 4) 3 else if (w.id == 8) 0 else -1
    val all = arrayOf(
        Weapon(0, "P-9", "Tabanca. Her roundda bedava.", 0, 0, 27f, 3.8f, 12, 36, 0.16f, false,
            0.7f, 2.2f, 1.8f, 1.7f, 1, 55f, false, 1f, 0, 40f),
        Weapon(1, "HM-9", "Hafif makineli. Yakında güçlü.", 1, 1250, 22f, 3.4f, 30, 90, 0.075f, true,
            1.4f, 2.4f, 0.7f, 2.1f, 1, 50f, false, 0.97f, 1, 30f),
        Weapon(2, "OT-556", "Piyade tüfeği. Her mesafede güçlü.", 2, 2700, 33f, 4f, 30, 90, 0.1f, true,
            0.45f, 3.8f, 1.05f, 2.4f, 1, 45f, false, 0.92f, 1, 80f),
        Weapon(3, "PM-12", "Pompalı. Yakında tek atışta öldürür.", 3, 1800, 18f, 1.8f, 7, 28, 0.85f, false,
            4.5f, 1.5f, 4f, 3f, 8, 55f, false, 0.94f, 1, 14f),
        Weapon(4, "Kartal", "Dürbünlü keskin nişancı. Tek atış.", 4, 4700, 115f, 2.5f, 5, 20, 1.4f, false,
            7f, 6f, 5f, 3.1f, 1, 18f, true, 0.85f, 1, 120f),
        Weapon(6, "TK-9", "Otomatik tabanca, P-9'un yerine geçer.", 5, 500, 21f, 3f, 24, 72, 0.105f, true,
            1.5f, 2.2f, 0.95f, 2f, 1, 55f, false, 1f, 0, 28f),
        Weapon(7, "MK-10", "Ucuz makineli. Çok hızlı, kısa menzilli.", 6, 900, 17f, 3f, 32, 96, 0.06f, true,
            2f, 2.2f, 0.75f, 2f, 1, 52f, false, 0.99f, 1, 24f),
        Weapon(8, "KT-21", "Kısa tüfek. Kırmızı nokta nişangâhlı.", 7, 2400, 29f, 3.8f, 30, 90, 0.092f, true,
            0.65f, 2.8f, 0.9f, 2.5f, 1, 40f, false, 0.94f, 1, 65f),
        Weapon(9, "MD-14", "Tek tek atar. Uzakta çok isabetli.", 8, 3300, 52f, 2.6f, 20, 60, 0.21f, false,
            0.4f, 4.5f, 2.3f, 2.7f, 1, 34f, false, 0.9f, 1, 110f),
        Weapon(10, "Bıçak", "Sessiz ve hızlı. Arkadan tek vuruş.", 0, 0, 55f, 1f, 1, 0, 0.5f, true,
            0f, 0f, 0f, 1f, 1, 72f, false, 1.1f, 2, 2f),
        Weapon(20, "ZK-17", "Yeni tabanca. 17 mermi, çabuk ve isabetli.", 9, 0, 31f, 3.6f, 17, 51, 0.135f, false,
            0.55f, 1.9f, 1.5f, 1.55f, 1, 52f, false, 1f, 0, 45f, like = 0),
        Weapon(21, "SM-12", "Yeni hafif makineli. Sert vurur, az sallanır.", 10, 0, 26f, 3.3f, 35, 105, 0.088f, true,
            1.1f, 2.0f, 0.72f, 2.2f, 1, 48f, false, 0.97f, 1, 38f, like = 1),
        Weapon(22, "KR-7", "Yeni piyade tüfeği. Ağır atar, güçlü vurur.", 11, 0, 38f, 3.8f, 30, 90, 0.118f, true,
            0.38f, 3.4f, 1.1f, 2.45f, 1, 42f, false, 0.92f, 1, 90f, like = 2),
        Weapon(23, "SP-8", "Yeni pompalı. 8 fişek, saçması daha toplu.", 12, 0, 17f, 1.8f, 8, 32, 0.76f, false,
            3.5f, 1.4f, 4.4f, 3.1f, 9, 52f, false, 0.94f, 1, 18f, like = 3),
        Weapon(24, "Kuzgun", "Yeni ağır keskin nişancı. Zırhı deler geçer.", 13, 0, 140f, 2.5f, 5, 20, 1.55f, false,
            7f, 6.5f, 6.2f, 3.3f, 1, 18f, true, 0.82f, 1, 150f, like = 4)
    )
    /** Yardım sandığının silahları: aynı modelin altın kaplama ve daha güçlü hâli. */
    val gold = arrayOf(
        Weapon(2, "Altın OT-556", "Yardım sandığından çıkar.", 2, 0, 39f, 4f, 45, 90, 0.092f, true,
            0.35f, 3f, 0.85f, 2.2f, 1, 45f, false, 0.96f, 1, 80f, true),
        Weapon(8, "Altın KT-21", "Yardım sandığından çıkar.", 7, 0, 34f, 3.8f, 45, 90, 0.08f, true,
            0.55f, 2.2f, 0.75f, 2.2f, 1, 40f, false, 0.98f, 1, 65f, true),
        Weapon(9, "Altın MD-14", "Yardım sandığından çıkar.", 8, 0, 68f, 2.6f, 25, 50, 0.19f, false,
            0.3f, 3.8f, 1.9f, 2.4f, 1, 34f, false, 0.95f, 1, 110f, true),
        Weapon(3, "Altın PM-12", "Yardım sandığından çıkar.", 3, 0, 24f, 1.8f, 10, 30, 0.72f, false,
            4f, 1.2f, 3.4f, 2.8f, 8, 55f, false, 0.98f, 1, 18f, true)
    )
    /** Merminin hızı (m/sn), silah numarasına göre: tabanca ve makineli yavaş, tüfekler hızlı. */
    private val SPEED = floatArrayOf(208f, 240f, 400f, 208f, 512f, 208f, 208f, 216f, 376f, 448f, 208f, 215f, 235f, 410f, 208f, 560f)
    /** Yerçekimi, yavaşlayan mermi eskisi kadar düşsün diye azaltılmıştır: uzakta yalnız önüne nişan almak gerekir. */
    const val DROP_G = 6.3f
    fun muzzle(w: Weapon) = SPEED[w.row.coerceIn(0, 15)]
    /** Nişangâhın ayarlandığı uzaklık: mermi buradan geçerken tam ortadadır, ötesinde aşağı iner. */
    fun zero(w: Weapon) = if (w.like == 2 || w.like == 4 || w.id == 8 || w.id == 9) 100f else 50f
    /** Namlunun nişan çizgisinden yukarı bakması (radyan). */
    fun rise(w: Weapon): Float { val v = muzzle(w); return DROP_G * zero(w) / (2f * v * v) }
    /** d metrede merminin nişan noktasının kaç radyan altında kaldığı (eksiyse üstünde). */
    fun dropAngle(w: Weapon, d: Float): Float { val v = muzzle(w); return DROP_G * d / (2f * v * v) - rise(w) }
    fun byId(id: Int) = all.firstOrNull { it.id == id }
    /** Boş el: silahın kutusuna yeniden dokununca silah bırakılır, ateş düğmesi yumruk atar. 17: ölüm mesajındaki simge. */
    val fist = Weapon(17, "Yumruk", "Silahsız.", 0, 0, 34f, 1f, 1, 0, 0.44f, true,
        0f, 0f, 0f, 1f, 1, 72f, false, 1.12f, 3, 1.75f)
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
