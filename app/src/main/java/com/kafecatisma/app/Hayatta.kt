package com.kafecatisma.app

import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt
import kotlin.random.Random

/** Zehirli gazın sınırı: paraşüt türünde sabittir, hayatta kalma türünde aşama aşama daralıp rastgele bir noktada kapanır. */
class Zone {
    @Volatile var x = 80f
    @Volatile var z = 80f
    @Volatile var r = 62f
    /** Bir sonraki alan (haritada beyaz daire). */
    @Volatile var nx = 80f
    @Volatile var nz = 80f
    @Volatile var nr = 62f
    /** Kaçıncı alan (0: hiç daralmadı), şu an daralıyor mu, bekleme ya da daralmanın bitmesine kalan süre. */
    @Volatile var stage = 0
    @Volatile var closing = false
    @Volatile var t = 0f
    /** Oyun boyunca daralan alan mı? */
    @Volatile var live = false
    /** Son alanın kapanacağı yer. */
    var endX = 0f
    var endZ = 0f
    private var ox = 0f
    private var oz = 0f
    private var orr = 0f

    /** Alan dışında saniyede giden can. */
    val hurt get() = HURT[min(stage, HURT.size - 1)]
    val done get() = stage >= RADII.size

    fun fixed(cx: Float, cz: Float, rad: Float) {
        x = cx; z = cz; r = rad; nx = cx; nz = cz; nr = rad
        stage = 0; closing = false; t = 0f; live = false
    }

    fun start(cx: Float, cz: Float, ex: Float, ez: Float) {
        fixed(cx, cz, START)
        endX = ex
        endZ = ez
        live = true
        t = WAIT[0]
        pickNext()
    }

    /** Sıradaki daire: öncekinin içinde kalır ve son noktayı içine alır. */
    private fun pickNext() {
        if (done) return
        val r2 = RADII[stage]
        // İlk alanın çevresi haritadan büyüktür: daire adanın içinde kalsın diye merkeze yakın seçilir
        val room = min(max(0f, r - r2), if (stage == 0) 215f else 1e9f)
        nr = r2
        for (i in 0 until 60) {
            val a = Random.nextFloat() * 6.2832f
            val d = room * sqrt(Random.nextFloat())
            val px = x + kotlin.math.sin(a) * d
            val pz = z + kotlin.math.cos(a) * d
            if (len(px - endX, pz - endZ) <= r2 * 0.8f) { nx = px; nz = pz; return }
        }
        val d = len(endX - x, endZ - z)
        val go = min(room, max(0f, d - r2 * 0.75f))
        nx = if (d < 0.01f) x else x + (endX - x) / d * go
        nz = if (d < 0.01f) z else z + (endZ - z) / d * go
    }

    /** 0: olağan, 1: daralma başladı, 2: yeni alan belli oldu. */
    fun update(dt: Float): Int {
        if (!live || done) return 0
        t -= dt
        if (!closing) {
            if (t > 0f) return 0
            closing = true
            t = SHRINK[stage]
            ox = x; oz = z; orr = r
            return 1
        }
        val k = (1f - t / SHRINK[stage]).coerceIn(0f, 1f)
        x = ox + (nx - ox) * k
        z = oz + (nz - oz) * k
        r = orr + (nr - orr) * k
        if (t > 0f) return 0
        x = nx; z = nz; r = nr
        closing = false
        stage++
        if (done) { t = 0f; return 0 }
        t = WAIT[stage]
        pickNext()
        return 2
    }

    private fun len(a: Float, b: Float) = sqrt(a * a + b * b)

    companion object {
        const val START = 940f
        val RADII = floatArrayOf(410f, 220f, 112f, 52f, 20f, 0f)
        val WAIT = floatArrayOf(165f, 115f, 85f, 60f, 45f, 30f)
        val SHRINK = floatArrayOf(125f, 85f, 60f, 42f, 30f, 25f)
        /** Aşamaya göre saniyede giden can: başta hafif, sonda acımasız. */
        val HURT = floatArrayOf(1f, 1.6f, 3f, 5f, 8f, 12f, 16f)
        /** Bütün aşamaların toplam süresi. */
        val TOTAL = WAIT.sum() + SHRINK.sum()
    }
}

/** Hayatta kalma türünün mermi çeşitleri, eşya dağılımı ve isimleri. */
object Hayatta {
    const val PEOPLE = 50
    // Mermi çapları
    const val MM9 = 0
    const val MM556 = 1
    const val MM762 = 2
    const val CAL12 = 3
    val CAL_NAMES = arrayOf("9 mm", "5.56 mm", "7.62 mm", "12 kalibre")
    /** Silahın yaktığı mermi; -1: bıçak, yumruk. */
    fun cal(w: Weapon) = when (w.like) { 0, 1, 6, 7 -> MM9; 2, 8 -> MM556; 4, 9 -> MM762; 3 -> CAL12; else -> -1 }
    /** Yerdeki mermi yığını kaç mermi, çantanın seviyesine göre bir çeşitten en çok kaç mermi taşınır. */
    val PILE = intArrayOf(30, 30, 20, 10)
    private val ROOM = arrayOf(intArrayOf(180, 240, 300, 360), intArrayOf(180, 240, 300, 360), intArrayOf(150, 200, 250, 300), intArrayOf(50, 70, 90, 120))
    fun room(cal: Int, bag: Int) = ROOM[cal][bag.coerceIn(0, 3)]

    /** Kendiliğinden toplamanın en çokları: dört mermi çeşidi, üç sağlık malzemesi, üç bomba (Ayarlar'dan değişir). */
    val LIMIT_NAMES get() = CAL_NAMES.map { "$it mermi" } + Hava.MED_NAMES + Weapons.NADE_NAMES
    val LIMIT_KEYS = arrayOf("top_9mm", "top_556", "top_762", "top_12", "top_agri", "top_sargi", "top_kit", "top_el", "top_sis", "top_flas")
    val LIMIT_START = intArrayOf(180, 180, 150, 50, 4, 6, 2, 2, 3, 2)
    val LIMIT_TOP = intArrayOf(360, 360, 300, 120, 8, 12, 4, NADE_ROOM, NADE_ROOM, NADE_ROOM)
    val LIMIT_STEP = intArrayOf(30, 30, 30, 10, 1, 1, 1, 1, 1, 1)
    /** Oyuncunun bir bomba çeşidinden taşıyabildiği. */
    const val NADE_ROOM = 5

    // Yerdeki malzeme numaraları (Med.kind) Hava'dakilerin devamıdır
    const val AMMO = 15
    const val NADE = 19
    const val KINDS = 22
    fun isAmmo(k: Int) = k in AMMO until NADE
    fun isNade(k: Int) = k in NADE until KINDS

    fun label(k: Int, n: Int): String = when {
        isNade(k) -> Weapons.NADE_NAMES[k - NADE]
        isAmmo(k) -> CAL_NAMES[k - AMMO] + " mermi  ×$n"
        k >= Hava.OPTIC -> if (k == Hava.OPTIC) "Kırmızı nokta" else "${Weapons.ZOOM[k - Hava.OPTIC]}x dürbün"
        Hava.bagKind(k) -> "Çanta  •  ${Hava.gearLevel(k)}. seviye"
        k >= Hava.GEAR -> (if (Hava.helmetKind(k)) "Kask" else "Yelek") + "  •  ${Hava.gearLevel(k)}. seviye"
        else -> Hava.MED_NAMES[k]
    }

    /** Silahların çıkma ağırlığı: güçlüler seyrek. */
    private val GUNS = intArrayOf(0, 11, 20, 9, 6, 9, 7, 12, 1, 11, 21, 10, 3, 8, 23, 7, 8, 11, 2, 10, 22, 8, 9, 6, 4, 4, 24, 3)
    fun gun(military: Boolean): Weapon {
        while (true) {
            var s = Random.nextInt((1 until GUNS.size step 2).sumOf { GUNS[it] })
            for (i in GUNS.indices step 2) {
                s -= GUNS[i + 1]
                if (s >= 0) continue
                // Kışlada tabanca yerine çoğunlukla tüfek çıkar
                if (military && GUNS[i] in intArrayOf(0, 6, 7, 20) && Random.nextFloat() < 0.75f) break
                return Weapons.byId(GUNS[i])!!
            }
        }
    }

    fun ammo(): Int { val r = Random.nextFloat(); return if (r < 0.36f) MM9 else if (r < 0.68f) MM556 else if (r < 0.87f) MM762 else CAL12 }

    /** Bu yerde ne var: -1 boş, 100 silah, öbürleri malzeme numarası. tur: 0 ev, 1 ambar/market, 2 askeri. */
    fun pick(tur: Int): Int {
        var r = Random.nextFloat()
        fun p(v: Float): Boolean { r -= v; return r < 0f }
        if (p(if (tur == 2) 0.10f else 0.22f)) return -1
        if (p(if (tur == 2) 0.30f else if (tur == 1) 0.20f else 0.17f)) return 100
        if (p(0.18f)) return AMMO + ammo()
        if (p(0.09f)) return Hava.BANDAGE
        if (p(0.05f)) return Hava.PAIN
        if (p(0.025f)) return Hava.KIT
        if (p(0.055f)) return Hava.GEAR + (if (Random.nextFloat() < 0.22f) 1 else 0)
        if (p(0.055f)) return Hava.GEAR + 2 + (if (Random.nextFloat() < 0.22f) 1 else 0)
        if (p(0.045f)) return Hava.GEAR + 4 + (if (Random.nextFloat() < 0.25f) 1 else 0)
        if (p(0.05f)) return Hava.OPTIC + intArrayOf(0, 0, 1, 1, 2, 2, 3, 3, 4, 5).random()
        if (p(0.035f)) return NADE + intArrayOf(0, 0, 1, 2).random()
        return AMMO + ammo()
    }

    val NAMES = listOf("Kurt", "Çakal", "Duman", "Pençe", "Barut", "Poyraz", "Gölge", "Bozkır", "Şahin", "Atmaca", "Yıldırım", "Fırtına", "Kaplan", "Akrep", "Kobra",
        "Tufan", "Volkan", "Çelik", "Demir", "Kaya", "Boran", "Tayfun", "Karaca", "Doğan", "Aslan", "Pusat", "Cengiz", "Alparslan", "Timur", "Batu", "Kara", "Sancak",
        "Mert34", "Emre_06", "Kaan", "Serkan35", "Barış", "Onur_01", "Tuna", "Yiğit", "Efe55", "Baran", "Deniz", "Ozan", "Kerem_16", "Umut", "Arda", "Selim", "Tolga27", "Rüzgar", "Ateş", "Dağhan", "Korkut")
}
