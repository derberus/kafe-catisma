package com.kafecatisma.app

/** Uçak: düz bir çizgide uçar. Oyuncuları taşıyan ve sandığı atan aynı sınıftır. */
class Plane(var y: Float, var speed: Float) {
    @Volatile var on = false
    @Volatile var x = 0f
    @Volatile var z = 0f
    var dx = 0f
    var dz = -1f
    /** Merkezin üstünden geçen çizgide gidilen yol; end: uçağın kaybolduğu yer. */
    var run = 0f
    var end = 0f
    var spin = 0f
    var soundT = 0f
    val yaw get() = kotlin.math.atan2(dx, -dz)

    /** (tx, tz) noktasının üstünden geçecek biçimde yola çıkar. */
    fun launch(tx: Float, tz: Float, angle: Float, before: Float, after: Float) {
        dx = kotlin.math.sin(angle)
        dz = -kotlin.math.cos(angle)
        run = -before
        end = after
        x = tx + dx * run
        z = tz + dz * run
        soundT = 0f
        on = true
    }

    fun update(dt: Float) {
        if (!on) return
        run += speed * dt
        x += dx * speed * dt
        z += dz * speed * dt
        spin = (spin + dt * 1500f) % 360f
        if (run > end) on = false
    }
}

/** Uçaktan paraşütle inen yardım sandığı. */
class Crate(val x: Float, val z: Float, val floor: Float, var y: Float, val node: Int) {
    var landed = false
    var opened = false
    /** İndikten sonra kalan ömrü. */
    var life = 75f
    var puffT = 0f
    /** İndikten sonra paraşütün sönmesi (1 → 0). */
    var chute = 1f
    var box: Box? = null
    var sway = 0f

    companion object {
        const val HALF = 0.74f
        const val TALL = 1.27f
        const val FALL = 6.5f
    }
}

/** Yerde duran malzeme: 0 ağrı kesici, 1 sargı bezi, 2 sağlık kiti; 3-4 kask, 5-6 yelek, 7-8 çanta (2. ve 3. seviye), 9-14 dürbün. once: ölenin düşürdüğü, bir kez alınır. */
class Med(val kind: Int, var x: Float, var y: Float, var z: Float, val once: Boolean = false) {
    /** Alındıktan sonra başka yerde yeniden çıkana kadar geçecek süre. */
    @Volatile var wait = 0f
    var life = 45f
    /** Mermi yığınında kaç mermi var. */
    @Volatile var n = 1
    /** Oyuncunun kendi attığı: kendiliğinden geri toplanmaz. */
    var shed = false
}

/** Paraşüt türünün sabitleri. */
object Hava {
    /** Adanın ortası ve gazın başladığı yarıçap (araclar/map5_yerlesim.py CX, CZ, RG). */
    const val CX = 80f
    const val CZ = 80f
    const val GAS_R = 62f
    /** Suya girilmesin: kıyı. */
    const val SHORE = 73f
    /** Uçaktan bu yarıçapın içinde atlanır; öbür kenarına gelen atılır. */
    const val JUMP_R = 57f
    const val EJECT_R = 50f
    const val PLANE_Y = 400f
    /** Paraşütün kendiliğinden açıldığı yükseklik. */
    const val OPEN_AT = 62f
    /** Serbest düşüşün ve açık paraşütün en yüksek iniş hızı; paraşütün dolma süresi; yere inince toparlanma. */
    const val FALL_V = 25f
    const val SINK_V = 5.4f
    /** Serbest düşüşte tam aşağı bakıp ileri basınca (baş aşağı dalış) eklenen hız. */
    const val DIVE_V = 15f
    /** Göğe bakıp ileri basınca: düz uzanıp süzülür; yatay hızı ve düşüşünün yavaşlaması. */
    const val GLIDE_V = 9f
    const val GLIDE_FAR = 21f
    const val GLIDE_UP = 7f
    /** Açık paraşütte ileri basmanın ve keskin dönüşün iniş hızına eklediği. */
    const val PUSH_V = 2.2f
    const val TURN_V = 2.0f
    const val FILL_T = 1.5f
    const val LAND_T = 1.05f
    const val PLANE_V = 11f
    const val GOAL = 20
    const val TIME = 600f
    const val RESPAWN = 4f
    /** Yere indikten sonraki koruma. */
    const val LAND_PROTECT = 2f

    // Fighter.air
    const val GROUND = 0
    const val IN_PLANE = 1
    const val FALLING = 2
    const val CHUTE = 3

    const val PAIN = 0
    const val BANDAGE = 1
    const val KIT = 2
    val MED_NAMES = arrayOf("Ağrı kesici", "Sargı bezi", "Sağlık kiti")
    val MED_START = intArrayOf(2, 3, 1)
    val MED_MAX = intArrayOf(4, 6, 2)
    /** İlk yardımdan önce silahın sırta konma süresi. */
    const val HEAL_PUT = 0.36f
    val MED_TIME = floatArrayOf(1.8f, 2.8f, 5f)
    /** Ağrı kesicinin zamanla geri verdiği can ve saniyedeki hızı. */
    const val REGEN = 45f
    const val REGEN_V = 4f
    const val BANDAGE_HP = 30f
    /** Yerdeki kask ve yelekler: malzeme numarası 3'ten başlar. */
    const val GEAR = 3
    fun helmetKind(k: Int) = k == GEAR || k == GEAR + 1
    fun gearLevel(k: Int) = 2 + (k - GEAR) % 2
    fun bagKind(k: Int) = k == GEAR + 4 || k == GEAR + 5
    /** Yerdeki dürbünler: 9 kırmızı nokta ... 14 8x. */
    const val OPTIC = 9
    val OPTIC_SPOTS = intArrayOf(9, 10, 10, 11, 11, 11, 12, 12, 13, 13, 14)
    /** Çantanın seviyesine göre taşınan malzeme çarpanı. */
    val BAG_MUL = floatArrayOf(1f, 1f, 1.5f, 2f)
    fun medMax(k: Int, bag: Int) = (MED_MAX[k] * BAG_MUL[bag] + 0.01f).toInt()
    /** Kask ve yeleğin seviyeye göre (0 yok) kestiği hasar oranı ve dayanıklılığı. */
    val ARMOR_CUT = floatArrayOf(0f, 0.20f, 0.30f, 0.45f)
    val ARMOR_HP = floatArrayOf(0f, 120f, 160f, 220f)
    /** Haritada duran kask ve yelekler. */
    val GEAR_SPOTS = intArrayOf(3, 5, 7, 3, 5, 7, 3, 5, 7, 4, 6, 8, 4, 6, 8)
    const val MED_R = 1.15f
    const val MED_SPOTS = 16
    const val MED_WAIT = 35f
    const val OPEN_R = 2.3f
}
