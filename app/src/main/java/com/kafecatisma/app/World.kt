package com.kafecatisma.app

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt
import kotlin.random.Random

/** Malzemeler: gölgelendiricide her birinin kendi deseni var. */
object Mat {
    const val PLAIN = 0f
    const val TILE = 1f
    const val WALL = 2f
    const val WOOD = 3f
    const val SCREEN = 4f
    const val CARPET = 5f
    const val CEILING = 6f
    const val LAMP = 7f
    const val GLASS = 8f
    const val METAL = 9f
}

/**
 * Eksene hizalı kutu (metre). solid: içinden geçilmez ve mermiyi durdurur.
 * Haritadaki her şey bu kutulardan oluşur.
 */
class Box(
    val x0: Float, val y0: Float, val z0: Float,
    val x1: Float, val y1: Float, val z1: Float,
    val color: Int, val mat: Float, val solid: Boolean = true
)

/** Işın çarpışma sonucu. nx/ny/nz: yüzeyin normali. */
class RayHit {
    var t = Float.MAX_VALUE
    var nx = 0f
    var ny = 0f
    var nz = 0f
    var hit = false
}

/**
 * İnternet kafe haritası: lobi ve kasa, üç sıra bilgisayarlı ana salon, VIP oyun odası,
 * koridor, depo ve tuvalet. Ölçüler metre; x doğu, z güney, y yukarı.
 */
class World {
    val boxes = ArrayList<Box>()
    val solids = ArrayList<Box>()
    val lights = ArrayList<FloatArray>()
    val W = 24f
    val D = 16f
    val H = 3f

    /** Botun yürüyebileceği noktalar; görüş çizgisi açık olanlar otomatik bağlanır. */
    val nodes = ArrayList<FloatArray>()
    lateinit var links: Array<IntArray>

    val playerSpawn = floatArrayOf(3.8f, 12.5f)
    val playerSpawnYaw = 1.57f
    val botSpawns = arrayOf(floatArrayOf(21.5f, 6.5f), floatArrayOf(20.5f, 2.5f), floatArrayOf(19.5f, 11.5f))

    private val rnd = Random(42)

    private fun c(r: Int, g: Int, b: Int) = (r shl 16) or (g shl 8) or b

    fun box(x0: Float, y0: Float, z0: Float, x1: Float, y1: Float, z1: Float, color: Int, mat: Float, solid: Boolean = true) {
        val b = Box(min(x0, x1), min(y0, y1), min(z0, z1), max(x0, x1), max(y0, y1), max(z0, z1), color, mat, solid)
        boxes.add(b)
        if (solid) solids.add(b)
    }

    // ---------------- Harita ----------------

    private val wallC = c(196, 188, 172)
    private val wallBlue = c(92, 110, 140)
    private val deskC = c(38, 38, 42)
    private val woodC = c(122, 84, 52)

    /** z sabit, x boyunca duvar; gaps: (başlangıç, bitiş) kapı aralıkları. */
    private fun wallX(z: Float, xa: Float, xb: Float, color: Int, vararg gaps: Float) {
        var x = xa
        var i = 0
        while (i <= gaps.size) {
            val end = if (i < gaps.size) gaps[i] else xb
            if (end > x) box(x, 0f, z - 0.1f, end, H, z + 0.1f, color, Mat.WALL)
            if (i < gaps.size) {
                // kapı üstü lento
                box(gaps[i], 2.2f, z - 0.1f, gaps[i + 1], H, z + 0.1f, color, Mat.WALL)
                x = gaps[i + 1]
            }
            i += 2
        }
    }

    private fun wallZ(x: Float, za: Float, zb: Float, color: Int, vararg gaps: Float) {
        var z = za
        var i = 0
        while (i <= gaps.size) {
            val end = if (i < gaps.size) gaps[i] else zb
            if (end > z) box(x - 0.1f, 0f, z, x + 0.1f, H, end, color, Mat.WALL)
            if (i < gaps.size) {
                box(x - 0.1f, 2.2f, gaps[i], x + 0.1f, H, gaps[i + 1], color, Mat.WALL)
                z = gaps[i + 1]
            }
            i += 2
        }
    }

    private val screenCols = intArrayOf(
        c(60, 140, 230), c(40, 190, 120), c(220, 120, 40), c(150, 70, 210), c(200, 200, 230), c(230, 60, 70)
    )

    /** Monitör: ayak, kasa ve parlayan ekran. face: ekranın baktığı yön (+1 / -1, z ekseninde). */
    private fun monitorZ(x: Float, deskTop: Float, z: Float, face: Float, big: Boolean = false) {
        val w = if (big) 0.42f else 0.28f
        val h = if (big) 0.34f else 0.22f
        box(x - 0.04f, deskTop, z - 0.04f, x + 0.04f, deskTop + 0.12f, z + 0.04f, c(25, 25, 28), Mat.PLAIN, false)
        box(x - w, deskTop + 0.12f, z - 0.025f, x + w, deskTop + 0.12f + h * 2, z + 0.025f, c(20, 20, 22), Mat.PLAIN)
        box(x - w + 0.02f, deskTop + 0.14f, z + face * 0.026f, x + w - 0.02f, deskTop + 0.1f + h * 2, z + face * 0.03f,
            screenCols[rnd.nextInt(screenCols.size)], Mat.SCREEN, false)
        // klavye
        box(x - 0.22f, deskTop, z + face * 0.18f, x + 0.22f, deskTop + 0.02f, z + face * 0.32f, c(30, 30, 32), Mat.PLAIN, false)
    }

    private fun monitorX(x: Float, deskTop: Float, z: Float, face: Float, big: Boolean = false) {
        val w = if (big) 0.42f else 0.28f
        val h = if (big) 0.34f else 0.22f
        box(x - 0.04f, deskTop, z - 0.04f, x + 0.04f, deskTop + 0.12f, z + 0.04f, c(25, 25, 28), Mat.PLAIN, false)
        box(x - 0.025f, deskTop + 0.12f, z - w, x + 0.025f, deskTop + 0.12f + h * 2, z + w, c(20, 20, 22), Mat.PLAIN)
        box(x + face * 0.026f, deskTop + 0.14f, z - w + 0.02f, x + face * 0.03f, deskTop + 0.1f + h * 2, z + w - 0.02f,
            screenCols[rnd.nextInt(screenCols.size)], Mat.SCREEN, false)
        box(x + face * 0.18f, deskTop, z - 0.22f, x + face * 0.32f, deskTop + 0.02f, z + 0.22f, c(30, 30, 32), Mat.PLAIN, false)
    }

    /** Oyuncu sandalyesi (z yönüne bakan). */
    private fun chair(x: Float, z: Float, face: Float, col: Int) {
        box(x - 0.05f, 0f, z - 0.05f, x + 0.05f, 0.42f, z + 0.05f, c(30, 30, 30), Mat.METAL, false)
        box(x - 0.26f, 0.42f, z - 0.26f, x + 0.26f, 0.5f, z + 0.26f, col, Mat.PLAIN)
        val bz = z + face * 0.26f
        box(x - 0.25f, 0.5f, bz - 0.04f, x + 0.25f, 1.2f, bz + 0.04f, col, Mat.PLAIN)
        // sandalyeye çarpılır ama altından/üstünden mermi geçebilir
        solids.add(Box(x - 0.28f, 0f, z - 0.28f, x + 0.28f, 0.5f, z + 0.28f, 0, Mat.PLAIN, true))
    }

    private fun chairX(x: Float, z: Float, face: Float, col: Int) {
        box(x - 0.05f, 0f, z - 0.05f, x + 0.05f, 0.42f, z + 0.05f, c(30, 30, 30), Mat.METAL, false)
        box(x - 0.26f, 0.42f, z - 0.26f, x + 0.26f, 0.5f, z + 0.26f, col, Mat.PLAIN)
        val bx = x + face * 0.26f
        box(bx - 0.04f, 0.5f, z - 0.25f, bx + 0.04f, 1.2f, z + 0.25f, col, Mat.PLAIN)
        solids.add(Box(x - 0.28f, 0f, z - 0.28f, x + 0.28f, 0.5f, z + 0.28f, 0, Mat.PLAIN, true))
    }

    /** x boyunca bilgisayar masası sırası. face: oyuncuların baktığı yön. */
    private fun deskRow(xa: Float, xb: Float, za: Float, zb: Float, face: Float, seats: Boolean = true) {
        box(xa, 0f, za, xb, 0.72f, zb, deskC, Mat.PLAIN)
        box(xa - 0.02f, 0.72f, za - 0.02f, xb + 0.02f, 0.76f, zb + 0.02f, c(70, 70, 76), Mat.WOOD)
        val zMon = if (face > 0) za + 0.15f else zb - 0.15f
        var x = xa + 0.5f
        while (x < xb - 0.3f) {
            monitorZ(x, 0.76f, zMon, face)
            if (seats) {
                val cz = if (face > 0) zb + 0.45f else za - 0.45f
                chair(x + (rnd.nextFloat() - 0.5f) * 0.15f, cz, face, if (rnd.nextBoolean()) c(150, 25, 30) else c(28, 28, 30))
            }
            x += 1.0f
        }
    }

    private fun build() {
        // Zemin ve tavan
        box(0f, -0.1f, 0f, 17f, 0f, D, c(150, 150, 150), Mat.TILE)
        box(17f, -0.1f, 0f, W, 0f, 9f, c(70, 40, 90), Mat.CARPET)
        box(17f, -0.1f, 9f, W, 0f, D, c(170, 175, 180), Mat.TILE)
        box(0f, H, 0f, W, H + 0.1f, D, c(220, 220, 215), Mat.CEILING)

        // Dış duvarlar
        wallX(0f, 0f, W, wallC)
        wallX(D, 0f, W, wallC)
        wallZ(0f, 0f, D, wallC)
        wallZ(W, 0f, D, wallC)
        // Giriş kapısı (dış duvardaki cam kapı; dekor)
        box(0.1f, 0f, 9.4f, 0.14f, 2.2f, 11.2f, c(70, 110, 140), Mat.GLASS, false)
        box(0.1f, 2.2f, 9.3f, 0.16f, 2.3f, 11.3f, c(60, 60, 64), Mat.METAL, false)

        // Lobi ile salon arası duvar (iki geçit)
        wallZ(6f, 0f, D, wallBlue, 1.5f, 4f, 9f, 12f)
        // Salon ile VIP / koridor arası
        wallZ(17f, 0f, D, wallBlue, 5f, 8f, 12f, 14f)
        // VIP ile koridor arası
        wallX(9f, 17f, W, wallC, 20f, 21.5f)
        // Tuvalet
        wallZ(21.5f, 11f, D, wallC, 12.5f, 14f)
        wallX(11f, 21.5f, W, wallC)

        // ---- Lobi ----
        // Kasa tezgâhı (L biçimli, ahşap)
        box(2.5f, 0f, 5f, 3.2f, 1.1f, 9.5f, woodC, Mat.WOOD)
        box(0.2f, 0f, 4.4f, 3.2f, 1.1f, 5f, woodC, Mat.WOOD)
        box(2.45f, 1.1f, 4.35f, 3.3f, 1.15f, 9.55f, c(60, 50, 40), Mat.WOOD)
        monitorX(2.85f, 1.15f, 6.2f, -1f)
        // Arka raf (içecekler)
        box(0.15f, 0f, 6f, 0.6f, 2.1f, 9f, c(90, 70, 50), Mat.WOOD)
        for (k in 0..3) box(0.6f, 0.4f + k * 0.45f, 6.05f, 0.62f, 0.75f + k * 0.45f, 8.95f, c(160 - k * 20, 40 + k * 30, 40), Mat.SCREEN, false)
        // Buzdolabı
        box(0.15f, 0f, 1f, 0.95f, 2f, 2.2f, c(200, 30, 30), Mat.METAL)
        box(0.95f, 0.2f, 1.1f, 0.97f, 1.9f, 2.1f, c(170, 210, 230), Mat.SCREEN, false)
        // Bekleme koltuğu ve sehpa
        box(1f, 0f, 14.6f, 4f, 0.45f, 15.8f, c(60, 60, 70), Mat.PLAIN)
        box(1f, 0.45f, 15.5f, 4f, 0.95f, 15.85f, c(60, 60, 70), Mat.PLAIN)
        box(1.8f, 0f, 13.3f, 3.2f, 0.42f, 14f, woodC, Mat.WOOD)
        // Duvarda dev ekran
        box(5.85f, 1.4f, 13f, 5.9f, 2.4f, 15f, c(60, 170, 230), Mat.SCREEN, false)
        // Lobi saksısı
        box(4.9f, 0f, 0.4f, 5.6f, 0.6f, 1.1f, c(120, 70, 40), Mat.PLAIN)
        box(4.95f, 0.6f, 0.45f, 5.55f, 1.4f, 1.05f, c(40, 110, 50), Mat.PLAIN, false)

        // ---- Ana salon ----
        deskRow(7f, 11.2f, 0.15f, 0.85f, 1f)
        deskRow(12.4f, 16.8f, 0.15f, 0.85f, 1f)
        // Orta çift sıra ve arasındaki bölme
        deskRow(7.6f, 11f, 6.3f, 7f, -1f)
        deskRow(7.6f, 11f, 7f, 7.7f, 1f)
        deskRow(12.6f, 16f, 6.3f, 7f, -1f)
        deskRow(12.6f, 16f, 7f, 7.7f, 1f)
        box(7.6f, 0.76f, 6.97f, 11f, 1.35f, 7.03f, c(80, 90, 110), Mat.PLAIN)
        box(12.6f, 0.76f, 6.97f, 16f, 1.35f, 7.03f, c(80, 90, 110), Mat.PLAIN)
        deskRow(7f, 11.2f, 15.15f, 15.85f, -1f)
        deskRow(12.4f, 16.8f, 15.15f, 15.85f, -1f)
        // Kolonlar
        box(11.5f, 0f, 3.5f, 12.1f, H, 4.1f, c(170, 165, 160), Mat.WALL)
        box(11.5f, 0f, 11f, 12.1f, H, 11.6f, c(170, 165, 160), Mat.WALL)
        // Ana salonda karton kutular ve yazıcı masası
        box(13.5f, 0f, 10.2f, 14.3f, 0.6f, 11f, c(170, 130, 80), Mat.WOOD)
        box(13.6f, 0.6f, 10.3f, 14.2f, 1.1f, 10.9f, c(160, 125, 75), Mat.WOOD)
        box(8.2f, 0f, 3.2f, 9.4f, 0.9f, 3.9f, c(90, 90, 95), Mat.METAL)
        box(8.4f, 0.9f, 3.3f, 9.1f, 1.15f, 3.8f, c(210, 210, 210), Mat.PLAIN)
        // Duvar şeridi (neon)
        box(6.12f, 2.6f, 0.2f, 6.16f, 2.66f, 15.8f, c(40, 200, 255), Mat.SCREEN, false)
        box(16.84f, 2.6f, 0.2f, 16.88f, 2.66f, 15.8f, c(255, 60, 180), Mat.SCREEN, false)

        // ---- VIP oyun odası ----
        box(23.1f, 0f, 1f, 23.85f, 0.74f, 4f, deskC, Mat.PLAIN)
        box(23.1f, 0f, 5f, 23.85f, 0.74f, 8f, deskC, Mat.PLAIN)
        monitorX(23.6f, 0.74f, 1.8f, -1f, true)
        monitorX(23.6f, 0.74f, 3.2f, -1f, true)
        monitorX(23.6f, 0.74f, 5.8f, -1f, true)
        monitorX(23.6f, 0.74f, 7.2f, -1f, true)
        chairX(22.4f, 1.8f, -1f, c(30, 30, 30))
        chairX(22.4f, 3.2f, -1f, c(160, 30, 160))
        chairX(22.4f, 5.8f, -1f, c(30, 30, 30))
        chairX(22.4f, 7.2f, -1f, c(30, 140, 200))
        // Kanepe ve sehpa
        box(17.6f, 0f, 0.2f, 21f, 0.45f, 1.1f, c(40, 40, 46), Mat.PLAIN)
        box(17.6f, 0.45f, 0.15f, 21f, 1f, 0.45f, c(40, 40, 46), Mat.PLAIN)
        box(18.6f, 0f, 2.6f, 19.9f, 0.45f, 3.6f, c(30, 30, 34), Mat.METAL)
        // Bilardo / oyun konsolu masası
        box(18.3f, 0f, 5.2f, 20.5f, 0.85f, 6.6f, c(25, 90, 50), Mat.CARPET)
        // Mor led
        box(17.2f, 2.85f, 0.15f, W - 0.15f, 2.9f, 0.2f, c(170, 60, 255), Mat.SCREEN, false)
        box(W - 0.2f, 2.85f, 0.15f, W - 0.15f, 2.9f, 8.85f, c(170, 60, 255), Mat.SCREEN, false)

        // ---- Koridor, depo, tuvalet ----
        box(17.3f, 0f, 14.6f, 18.5f, 1.2f, 15.8f, c(160, 120, 70), Mat.WOOD)
        box(17.4f, 1.2f, 14.9f, 18.2f, 1.8f, 15.7f, c(150, 115, 70), Mat.WOOD)
        box(19.6f, 0f, 15.2f, 20.6f, 0.9f, 15.85f, c(150, 115, 70), Mat.WOOD)
        box(17.3f, 0f, 9.3f, 17.8f, 1.3f, 9.8f, c(220, 230, 240), Mat.METAL)
        box(17.35f, 1.3f, 9.35f, 17.75f, 1.7f, 9.75f, c(120, 180, 230), Mat.GLASS, false)
        // Tuvalet: lavabo ve kabin bölmeleri
        box(23.3f, 0.75f, 11.3f, 23.85f, 0.9f, 12.6f, c(235, 235, 235), Mat.PLAIN)
        box(23.85f, 1.1f, 11.4f, 23.88f, 1.9f, 12.5f, c(150, 190, 210), Mat.GLASS, false)
        box(21.6f, 0f, 14.3f, 23.9f, 2.1f, 14.35f, c(120, 140, 160), Mat.PLAIN)
        box(22.6f, 0f, 14.35f, 22.65f, 2.1f, 15.9f, c(120, 140, 160), Mat.PLAIN)
        box(23.2f, 0f, 15.2f, 23.8f, 0.45f, 15.85f, c(240, 240, 240), Mat.PLAIN)

        // Tavan lambaları
        val lampPos = arrayOf(
            floatArrayOf(3f, 3f), floatArrayOf(3f, 12f),
            floatArrayOf(9f, 3.5f), floatArrayOf(14.5f, 3.5f), floatArrayOf(9f, 11.5f), floatArrayOf(14.5f, 11.5f),
            floatArrayOf(20.5f, 4.5f), floatArrayOf(19.5f, 12.5f)
        )
        for (p in lampPos) {
            box(p[0] - 0.6f, H - 0.04f, p[1] - 0.3f, p[0] + 0.6f, H, p[1] + 0.3f, c(255, 250, 235), Mat.LAMP, false)
            lights.add(floatArrayOf(p[0], H - 0.3f, p[1]))
        }
    }

    // ---------------- Fizik ----------------

    /**
     * Işını kutulara karşı dener (slab yöntemi). En yakın çarpışmayı döndürür; maxT metreden uzaksa çarpmaz.
     */
    fun raycast(ox: Float, oy: Float, oz: Float, dx: Float, dy: Float, dz: Float, maxT: Float, out: RayHit): Boolean {
        out.hit = false
        out.t = maxT
        for (b in solids) {
            var tmin = 0f
            var tmax = out.t
            var nAxis = -1
            var nSign = 0f
            // x
            if (abs(dx) < 1e-7f) {
                if (ox < b.x0 || ox > b.x1) continue
            } else {
                val inv = 1f / dx
                var t1 = (b.x0 - ox) * inv
                var t2 = (b.x1 - ox) * inv
                var s = -1f
                if (t1 > t2) { val tt = t1; t1 = t2; t2 = tt; s = 1f }
                if (t1 > tmin) { tmin = t1; nAxis = 0; nSign = s }
                tmax = min(tmax, t2)
                if (tmin > tmax) continue
            }
            if (abs(dy) < 1e-7f) {
                if (oy < b.y0 || oy > b.y1) continue
            } else {
                val inv = 1f / dy
                var t1 = (b.y0 - oy) * inv
                var t2 = (b.y1 - oy) * inv
                var s = -1f
                if (t1 > t2) { val tt = t1; t1 = t2; t2 = tt; s = 1f }
                if (t1 > tmin) { tmin = t1; nAxis = 1; nSign = s }
                tmax = min(tmax, t2)
                if (tmin > tmax) continue
            }
            if (abs(dz) < 1e-7f) {
                if (oz < b.z0 || oz > b.z1) continue
            } else {
                val inv = 1f / dz
                var t1 = (b.z0 - oz) * inv
                var t2 = (b.z1 - oz) * inv
                var s = -1f
                if (t1 > t2) { val tt = t1; t1 = t2; t2 = tt; s = 1f }
                if (t1 > tmin) { tmin = t1; nAxis = 2; nSign = s }
                tmax = min(tmax, t2)
                if (tmin > tmax) continue
            }
            if (nAxis < 0) continue // ışın kutunun içinden başlıyor
            if (tmin < out.t) {
                out.t = tmin
                out.hit = true
                out.nx = if (nAxis == 0) nSign else 0f
                out.ny = if (nAxis == 1) nSign else 0f
                out.nz = if (nAxis == 2) nSign else 0f
            }
        }
        return out.hit
    }

    private val tmpHit = RayHit()

    /** İki nokta arası açık mı? */
    fun clear(ax: Float, ay: Float, az: Float, bx: Float, by: Float, bz: Float): Boolean {
        val dx = bx - ax
        val dy = by - ay
        val dz = bz - az
        val len = sqrt(dx * dx + dy * dy + dz * dz)
        if (len < 1e-4f) return true
        return !raycast(ax, ay, az, dx / len, dy / len, dz / len, len, tmpHit)
    }

    /** Ayakların altındaki zemin yüksekliği (masanın üstüne çıkılabilir). */
    fun groundAt(x: Float, z: Float, r: Float, feetY: Float): Float {
        var g = 0f
        for (b in solids) {
            if (b.y1 > feetY + 0.45f) continue
            if (x + r <= b.x0 || x - r >= b.x1 || z + r <= b.z0 || z - r >= b.z1) continue
            g = max(g, b.y1)
        }
        return g
    }

    /** Daire (yarıçap r) bu yükseklik aralığında bir kutuyla çakışıyor mu? */
    fun blocked(x: Float, z: Float, r: Float, feetY: Float, headY: Float): Boolean {
        for (b in solids) {
            if (b.y1 <= feetY + 0.4f || b.y0 >= headY) continue
            val cx = x.coerceIn(b.x0, b.x1)
            val cz = z.coerceIn(b.z0, b.z1)
            val ddx = x - cx
            val ddz = z - cz
            if (ddx * ddx + ddz * ddz < r * r) return true
        }
        return false
    }

    // ---------------- Bot yolları ----------------

    private fun buildNodes() {
        val pts = floatArrayOf(
            // lobi
            1.5f, 3f, 4.5f, 2.8f, 4.3f, 7f, 1.6f, 10.5f, 4.3f, 11f, 4.5f, 14.5f, 1.2f, 12.8f,
            // geçitler
            6f, 2.75f, 6f, 10.5f,
            // salon
            7.5f, 2.2f, 10f, 2f, 12.2f, 2.2f, 15.5f, 2.2f,
            7f, 5f, 11.8f, 5.3f, 16.4f, 5f,
            7f, 9.2f, 11.8f, 8.6f, 16.4f, 9.2f,
            7.5f, 13f, 10f, 13.5f, 12.8f, 13.8f, 15.8f, 12.5f,
            // VIP girişi ve oda
            17f, 6.5f, 18.4f, 7.8f, 21.5f, 6.5f, 21.5f, 2.5f, 18.2f, 4.2f, 20.7f, 4.5f,
            // koridor
            17f, 13f, 18.8f, 12.5f, 20.75f, 9.2f, 20f, 10.5f, 19.5f, 14f, 22.8f, 13.25f, 22.6f, 12f
        )
        nodes.clear()
        var i = 0
        while (i < pts.size) {
            nodes.add(floatArrayOf(pts[i], pts[i + 1]))
            i += 2
        }
        links = Array(nodes.size) { a ->
            val l = ArrayList<Int>()
            for (b in nodes.indices) {
                if (a == b) continue
                if (walkable(nodes[a][0], nodes[a][1], nodes[b][0], nodes[b][1])) l.add(b)
            }
            l.toIntArray()
        }
    }

    /** Bot iki nokta arasında takılmadan yürüyebilir mi? (yarıçap kadar sağdan ve soldan da bakar) */
    fun walkable(ax: Float, az: Float, bx: Float, bz: Float): Boolean {
        val dx = bx - ax
        val dz = bz - az
        val len = sqrt(dx * dx + dz * dz)
        if (len > 10f) return false
        if (len < 1e-3f) return true
        val px = -dz / len * 0.32f
        val pz = dx / len * 0.32f
        for (h in floatArrayOf(0.3f, 0.9f)) {
            if (!clear(ax, h, az, bx, h, bz)) return false
            if (!clear(ax + px, h, az + pz, bx + px, h, bz + pz)) return false
            if (!clear(ax - px, h, az - pz, bx - px, h, bz - pz)) return false
        }
        return true
    }

    fun nearestNode(x: Float, z: Float, needClear: Boolean): Int {
        var best = -1
        var bd = Float.MAX_VALUE
        for (k in nodes.indices) {
            val dx = nodes[k][0] - x
            val dz = nodes[k][1] - z
            val d = dx * dx + dz * dz
            if (d < bd && (!needClear || walkable(x, z, nodes[k][0], nodes[k][1]))) {
                bd = d
                best = k
            }
        }
        if (best < 0 && needClear) return nearestNode(x, z, false)
        return best
    }

    /** Dijkstra ile en kısa düğüm yolu. */
    fun path(from: Int, to: Int): IntArray {
        val n = nodes.size
        val dist = FloatArray(n) { Float.MAX_VALUE }
        val prev = IntArray(n) { -1 }
        val done = BooleanArray(n)
        dist[from] = 0f
        while (true) {
            var u = -1
            var best = Float.MAX_VALUE
            for (k in 0 until n) if (!done[k] && dist[k] < best) { best = dist[k]; u = k }
            if (u < 0 || u == to) break
            done[u] = true
            for (v in links[u]) {
                val dx = nodes[u][0] - nodes[v][0]
                val dz = nodes[u][1] - nodes[v][1]
                val nd = dist[u] + sqrt(dx * dx + dz * dz)
                if (nd < dist[v]) { dist[v] = nd; prev[v] = u }
            }
        }
        if (dist[to] == Float.MAX_VALUE) return intArrayOf()
        val out = ArrayList<Int>()
        var k = to
        while (k != -1) { out.add(k); k = prev[k] }
        out.reverse()
        return out.toIntArray()
    }

    // Bütün alanlar tanımlandıktan sonra kurulur
    init {
        build()
        buildNodes()
    }
}
