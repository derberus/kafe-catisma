package com.kafecatisma.app

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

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
    // Gerçek fotoğraf dokuları (Poly Haven, CC0); sıra Renderer.TEX_FILES ile aynı
    const val T_BRICK = 20f
    const val T_PLASTER = 21f
    const val T_PCONC = 22f
    const val T_CONC = 23f
    const val T_ASPHALT = 24f
    const val T_COBBLE = 25f
    const val T_PLANK = 26f
    const val T_RUST = 27f
    const val T_IRON = 28f
    const val T_PAVE = 29f
}

/** Büyük harita verisi: araclar/build_map2.py üretir. */
interface MapData {
    val W: Float
    val D: Float
    val TEX: Array<String>
    val TEX_SCALE: FloatArray
    val BOXES: String
    val SOLIDS: String
    val ROOFS: String get() = ""
    val PROPS: String
    val ATTACK: String
    val DEFEND: String
    val SITES: String
    val LIGHTS: String
    val INDOOR: FloatArray
    val YER: Array<String> get() = emptyArray()
    /** Kapı ağızlarındaki ek yürüme noktaları (x z). */
    val NODES: String get() = ""
    /** Açılır kapılar (x z eksen genişlik yükseklik renk; eksen 1: duvar z boyunca), eşya yerleri (x y z tür) ve araçlar (tür x z yön). */
    val DOORS: String get() = ""
    val LOOT: String get() = ""
    val CARS: String get() = ""
    /** İçinden girilen pencereler (x z eksen genişlik alt kenar). */
    val WINDOWS: String get() = ""
}

/** Camsız pencere: önünde zıplayan içeri ya da dışarı atlar. y: alt kenarın yüksekliği. */
class Gap(val x: Float, val z: Float, val alongZ: Boolean, val w: Float, val y: Float)

/** Kendiliğinden açılan kapı: yaklaşınca menteşesinde döner, uzaklaşınca kapanır. */
class Door(val x: Float, val z: Float, val alongZ: Boolean, val w: Float, val h: Float, val col: Int) {
    /** Açıklık 0..1 ve açıldığı yan (yaklaşanın karşısına doğru). */
    @Volatile var k = 0f
    var side = 1f
    var want = false
    /** Oyuncu düğmeyle kapattı: o uzaklaşana kadar kendiliğinden açılmaz. */
    var held = false
    /** Kapalıyken geçit vermeyen kanat. */
    val leaf = if (alongZ) Box(x - 0.04f, 0.05f, z - w / 2f, x + 0.04f, h, z + w / 2f, 0x8a6a48, Mat.WOOD) else Box(x - w / 2f, 0.05f, z - 0.04f, x + w / 2f, h, z + 0.04f, 0x8a6a48, Mat.WOOD)
    var solid = false
}

/** Haritaya yerleşik 3B model (araba vb.): model sırası Renderer.propModels ile aynı. yaw derece. */
class Prop(val model: Int, val x: Float, val z: Float, val yaw: Float)

/**
 * Eksene hizalı kutu (metre). solid: içinden geçilmez ve mermiyi durdurur.
 * Haritadaki her şey bu kutulardan oluşur.
 */
class Box(
    val x0: Float, val y0: Float, val z0: Float,
    val x1: Float, val y1: Float, val z1: Float,
    val color: Int, val mat: Float, val solid: Boolean = true, val roof: Roof? = null
) {
    /** Park etmiş aracın kutusuysa o araç. */
    var car: Arac? = null
}

/** Beşik çatı: uzunluğu a0..a1, genişliği b0..b1 (alongZ: uzunluk z boyunca), saçak h, mahya t. Üstünde eğimli yüzey boyunca yürünür. */
class Roof(val a0: Float, val b0: Float, val a1: Float, val b1: Float, val h: Float, val t: Float, val alongZ: Boolean) {
    /** Yüzeyin bu noktadaki yüksekliği (kaplama 9 cm kalın). */
    fun at(x: Float, z: Float): Float {
        val half = (b1 - b0) / 2f
        val d = abs((if (alongZ) x else z) - (b0 + b1) / 2f)
        return h + 0.09f + (t - h) * (1f - min(1f, d / half))
    }
}

/** Işın çarpışma sonucu. nx/ny/nz: yüzeyin normali. */
class RayHit {
    var t = Float.MAX_VALUE
    var nx = 0f
    var ny = 0f
    var nz = 0f
    var hit = false
    /** Değilen kutu. */
    var box: Box? = null
}

/**
 * Mahalle haritası (64 x 48 m): ortada internet kafe (lobi, salon, VIP, koridor, tuvalet),
 * çevresinde caddeler, park etmiş arabalar, arka sokak, inşaat alanı, konteyner sahası ve
 * büyük bir depo. Ölçüler metre; x doğu, z güney, y yukarı.
 */
class World(val id: Int = 0) {
    companion object {
        // Harita numaraları; adları menüde ve yükleme ekranında görünür
        const val CARSI = 0
        const val MEYDAN = 1
        const val LIMAN = 2
        const val KARLI = 3
        /** Yalnız paraşüt türünde oynanır. */
        const val ADA = 4
        /** Yalnız hayatta kalma türünde oynanır. */
        /** KARAYEL'deki akan şelaleler. */
        val FALLS = arrayOf(floatArrayOf(436f, 822f), floatArrayOf(752f, 168f))
        const val KARAYEL = 5
        const val COUNT = 6
        val NAMES = arrayOf("ESKİ ÇARŞI", "TAŞ MEYDAN", "DEMİR LİMAN", "KARLI ÜS", "ZEHİRLİ ADA", "KARAYEL ADASI")
        /** Menüdeki köşe etiketi. */
        val SIZES = arrayOf("KÜÇÜK", "BÜYÜK", "BÜYÜK", "ORTA", "ÇOK BÜYÜK", "DEV")
        val NOTES = arrayOf("Dar sokaklar, internet kafe, depo", "Çeşmeli meydan, şantiye, antrepo", "Konteyner sahası, rıhtım, yük gemisi", "Dağ başında kışla, hangar, radar", "Köy, orman, karakol; çevresi zehirli gaz", "Kar, çöl, şelale, şehir, liman; küçülen alan")
    }
    /** Büyük haritaların verisi (Map2.kt, Map3.kt); ilk harita kodla kurulur. */
    val data: MapData? = when (id) { MEYDAN -> Map2; LIMAN -> Map3; KARLI -> Map4; ADA -> Map5; KARAYEL -> Map6; else -> null }
    val big = data != null
    val boxes = ArrayList<Box>()
    val solids = ArrayList<Box>()
    val lights = ArrayList<FloatArray>()
    val props = ArrayList<Prop>()
    val W = data?.W ?: 64f
    val D = data?.D ?: 48f
    val H = 3f
    /** Paraşütle inilen adalar: ortası, gazın başladığı ve uçaktan atlanabilen yarıçaplar, uçağın hızı. */
    val isle = id == ADA || id == KARAYEL
    val cx = W / 2f
    val cz = D / 2f
    val edge = if (id == KARAYEL) 604f else Hava.GAS_R
    val jumpR = if (id == KARAYEL) 596f else Hava.JUMP_R
    val ejectR = if (id == KARAYEL) 574f else Hava.EJECT_R
    val planeV = if (id == KARAYEL) 46f else Hava.PLANE_V
    val planeY = if (id == KARAYEL) 450f else Hava.PLANE_Y
    val doors = ArrayList<Door>()
    val gaps: Array<Gap> by lazy { data?.WINDOWS.let { if (it.isNullOrEmpty()) emptyArray() else rows(it).map { r -> Gap(r[0], r[1], r[2] > 0.5f, r[3], r[4]) }.toTypedArray() } }
    val loot: Array<FloatArray> by lazy { data?.LOOT.let { if (it.isNullOrEmpty()) emptyArray() else rows(it) } }
    val cars: Array<FloatArray> by lazy { data?.CARS.let { if (it.isNullOrEmpty()) emptyArray() else rows(it) } }

    /** Merkezden bu yöne kıyının uzaklığı: Karayel yuvarlatılmış karedir (araclar/map6_yerlesim.py kiyi). */
    fun shoreR(dx: Float, dz: Float): Float {
        if (id != KARAYEL) return Hava.SHORE
        val r = sqrt(dx * dx + dz * dz)
        // Kıyıya en yakın yer bile 610 metreden uzakta: içeride hesap yapılmaz
        if (r < 604f) return 618f
        val c = abs(dx) / r
        val s = abs(dz) / r
        val kare = 620f / Math.pow((c * c * c * c * c + s * s * s * s * s).toDouble(), 0.2).toFloat()
        // Kumsalın dalgalı kenarı, su çizgisinin iki metre içi
        val a = kotlin.math.atan2(dz, dx)
        fun w(n: Float, f: Float, k: Float) = k * kotlin.math.sin(n * a + f)
        val e = Math.exp(-((a + 0.47) / 0.09) * ((a + 0.47) / 0.09)).toFloat()
        val k = kare + 9.5f + w(4f, 0.7f, 4f) + w(7f, 2.3f, 3.4f) + w(11f, 0.4f, 2.4f) + w(19f, 1.3f, 1.6f) + w(37f, 2f, 0.9f)
        return max(k * (1f - e) + (kare + 2.2f) * e, kare + 2.2f) - 2.2f
    }
    // Kafenin haritadaki yeri ve iç ölçüleri
    val cafeX = 20f
    val cafeZ = 16f
    private val CW = 24f
    private val CD = 16f
    private var ox = 0f
    private var oz = 0f

    /** Botun yürüyebileceği noktalar; görüş çizgisi açık olanlar otomatik bağlanır. */
    val nodes = ArrayList<FloatArray>()
    lateinit var links: Array<IntArray>

    val playerSpawnYaw = 1.57f
    val botSpawns = arrayOf(floatArrayOf(50f, 27f), floatArrayOf(55f, 10.5f), floatArrayOf(34f, 37.5f))
    /** Oyuncunun takımı: batı caddesi (ilki oyuncunun yeri). */
    val allySpawns: Array<FloatArray> = data?.let { rows(it.ATTACK) } ?: arrayOf(floatArrayOf(10f, 26f), floatArrayOf(10f, 24.2f), floatArrayOf(13.8f, 26.2f), floatArrayOf(10f, 27.8f))
    /** Rakip takım: her round depo ya da arka sokak. */
    val enemySpawns: Array<Array<FloatArray>> = data?.let { arrayOf(rows(it.DEFEND)) } ?: arrayOf(
        // depo arkası, konteyner sahası (kuzeydoğu), güneydoğu köşesi: hepsi oyuncudan 45+ m uzakta
        arrayOf(floatArrayOf(60.4f, 22.2f), floatArrayOf(57.2f, 25.4f), floatArrayOf(57.2f, 28.6f), floatArrayOf(60.4f, 15.8f)),
        arrayOf(floatArrayOf(57.2f, 6.2f), floatArrayOf(50.8f, 6.2f), floatArrayOf(54f, 6.2f), floatArrayOf(54f, 12.6f)),
        arrayOf(floatArrayOf(60.4f, 41.4f), floatArrayOf(57.2f, 41.4f), floatArrayOf(60.4f, 38.2f), floatArrayOf(57.2f, 38.2f))
    )

    /** Lambayla aydınlanan kapalı alan: x0 z0 x1 z1 yükseklik. */
    val indoor: FloatArray = data?.INDOOR ?: floatArrayOf(cafeX, cafeZ, cafeX + CW, cafeZ + CD, 3.2f)
    // Bomba modu (büyük harita): kuran takım batıdan, imha eden doğudan başlar; bölgeler x0 z0 x1 z1
    val attackSpawns: Array<FloatArray> = data?.let { rows(it.ATTACK) } ?: emptyArray()
    val defendSpawns: Array<FloatArray> = data?.let { rows(it.DEFEND) } ?: emptyArray()
    val sites: Array<FloatArray> = data?.let { rows(it.SITES) } ?: emptyArray()

    /** "a b c;d e f" biçimli sayı listesi. Dev haritada yüz binlerce sayı var: metin parçalanmadan, tek geçişte okunur. */
    private fun rows(s: String): Array<FloatArray> {
        if (s.isBlank()) return emptyArray()
        val out = ArrayList<FloatArray>(s.length / 24 + 1)
        val row = FloatArray(64)
        var n = 0
        var i = 0
        while (i < s.length) {
            var c = s[i]
            if (c == ' ') { i++; continue }
            if (c == ';') { out.add(row.copyOf(n)); n = 0; i++; continue }
            val from = i
            val neg = c == '-'
            if (neg) i++
            var v = 0L
            var ten = 0
            var odd = false
            while (i < s.length) {
                c = s[i]
                if (c in '0'..'9') { v = v * 10 + (c - '0'); if (ten > 0) ten *= 10 } else if (c == '.') ten = 1 else if (c == ' ' || c == ';') break else odd = true
                i++
            }
            row[n++] = if (odd) s.substring(from, i).toFloat() else ((if (neg) -v else v).toDouble() / max(1, ten)).toFloat()
        }
        out.add(row.copyOf(n))
        return out.toTypedArray()
    }

    private fun c(r: Int, g: Int, b: Int) = (r shl 16) or (g shl 8) or b

    fun box(x0: Float, y0: Float, z0: Float, x1: Float, y1: Float, z1: Float, color: Int, mat: Float, solid: Boolean = true) {
        val b = Box(min(x0, x1) + ox, min(y0, y1), min(z0, z1) + oz, max(x0, x1) + ox, max(y0, y1), max(z0, z1) + oz, color, mat, solid)
        boxes.add(b)
        if (solid) solids.add(b)
    }

    /** Yalnız çarpışma: görüntüsü araclar/map1_yerlesim.py ile üretilen city.bin içinde. */
    private fun ghost(x0: Float, y0: Float, z0: Float, x1: Float, y1: Float, z1: Float) {
        solids.add(Box(x0 + ox, y0, z0 + oz, x1 + ox, y1, z1 + oz, 0, Mat.PLAIN, true))
    }

    // ---------------- Harita ----------------

    private val wallC = c(188, 186, 180)
    private val wallBlue = c(70, 84, 104)

    /** z sabit, x boyunca duvar; gaps: (başlangıç, bitiş) kapı aralıkları. */
    private fun wallX(z: Float, xa: Float, xb: Float, color: Int, vararg gaps: Float) {
        var x = xa
        var i = 0
        while (i <= gaps.size) {
            val end = if (i < gaps.size) gaps[i] else xb
            if (end > x) box(x, 0f, z - 0.1f, end, H, z + 0.1f, color, Mat.T_PLASTER)
            if (i < gaps.size) {
                // kapı üstü lento
                box(gaps[i], 2.2f, z - 0.1f, gaps[i + 1], H, z + 0.1f, color, Mat.T_PLASTER)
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
            if (end > z) box(x - 0.1f, 0f, z, x + 0.1f, H, end, color, Mat.T_PLASTER)
            if (i < gaps.size) {
                box(x - 0.1f, 2.2f, gaps[i], x + 0.1f, H, gaps[i + 1], color, Mat.T_PLASTER)
                z = gaps[i + 1]
            }
            i += 2
        }
    }

    /** Monitör: yalnız çarpışma. face: ekranın baktığı yön (görüntüyü ilgilendirir). */
    private fun monitorZ(x: Float, deskTop: Float, z: Float, big: Boolean = false) {
        val w = if (big) 0.42f else 0.28f
        val h = if (big) 0.34f else 0.22f
        ghost(x - w, deskTop + 0.12f, z - 0.025f, x + w, deskTop + 0.12f + h * 2, z + 0.025f)
    }

    private fun monitorX(x: Float, deskTop: Float, z: Float, big: Boolean = false) {
        val w = if (big) 0.42f else 0.28f
        val h = if (big) 0.34f else 0.22f
        ghost(x - 0.025f, deskTop + 0.12f, z - w, x + 0.025f, deskTop + 0.12f + h * 2, z + w)
    }

    /** Oyuncu koltuğu: oturak ve sırtlık çarpışması. face: sırtlığın olduğu yön. */
    private fun chair(x: Float, z: Float, face: Float) {
        ghost(x - 0.28f, 0f, z - 0.28f, x + 0.28f, 0.5f, z + 0.28f)
        val bz = z + face * 0.26f
        ghost(x - 0.25f, 0.5f, bz - 0.05f, x + 0.25f, 1.25f, bz + 0.05f)
    }

    private fun chairX(x: Float, z: Float, face: Float) {
        ghost(x - 0.28f, 0f, z - 0.28f, x + 0.28f, 0.5f, z + 0.28f)
        val bx = x + face * 0.26f
        ghost(bx - 0.05f, 0.5f, z - 0.25f, bx + 0.05f, 1.25f, z + 0.25f)
    }

    /** x boyunca bilgisayar masası sırası. face: oyuncuların baktığı yön. */
    private fun deskRow(xa: Float, xb: Float, za: Float, zb: Float, face: Float) {
        ghost(xa, 0f, za, xb, 0.76f, zb)
        val zMon = if (face > 0) za + 0.15f else zb - 0.15f
        var x = xa + 0.5f
        while (x < xb - 0.3f) {
            monitorZ(x, 0.76f, zMon)
            chair(x, if (face > 0) zb + 0.45f else za - 0.45f, face)
            x += 1.0f
        }
    }

    private fun buildCafe() {
        ox = cafeX
        oz = cafeZ
        // Zemin ve tavan
        box(0f, -0.1f, 0f, 17f, 0f, CD, c(150, 150, 150), Mat.TILE)
        box(17f, -0.1f, 0f, CW, 0f, 9f, c(70, 40, 90), Mat.CARPET)
        box(17f, -0.1f, 9f, CW, 0f, CD, c(170, 175, 180), Mat.TILE)
        box(0f, H, 0f, CW, H + 0.1f, CD, c(220, 220, 215), Mat.CEILING)

        // Dış duvarlar
        // Üç kapı: batı (ana giriş), kuzey (yan kapı), güney (arka kapı, koridordan)
        wallX(0f, 0f, CW, wallC, 1.3f, 2.5f)
        wallX(CD, 0f, CW, wallC, 19.0f, 20.6f)
        wallZ(0f, 0f, CD, wallC, 9.4f, 11.2f)
        wallZ(CW, 0f, CD, wallC)
        // Dış cephe: tuğla kaplama ve çatı korkuluğu (sadece görüntü)
        skinX(0f, -1f, 0f, CW, 1.3f, 2.5f)
        skinX(CD, 1f, 0f, CW, 19.0f, 20.6f)
        skinZ(0f, -1f, 0f, CD, 9.4f, 11.2f)
        skinZ(CW, 1f, 0f, CD)
        box(-0.05f, H + 0.1f, -0.05f, CW + 0.05f, H + 0.35f, CD + 0.05f, c(150, 150, 150), Mat.T_PCONC)

        // Lobi ile salon arası duvar (iki geçit)
        wallZ(6f, 0f, CD, wallBlue, 1.5f, 4f, 9f, 12f)
        // Salon ile VIP / koridor arası
        wallZ(17f, 0f, CD, wallBlue, 5f, 8f, 12f, 14f)
        // VIP ile koridor arası
        wallX(9f, 17f, CW, wallC, 20f, 21.5f)
        // Tuvalet
        wallZ(21.5f, 11f, CD, wallC, 12.5f, 14f)
        wallX(11f, 21.5f, CW, wallC)

        // Mobilyanın görüntüsü araclar/map1_yerlesim.py ile üretilir; burada yalnız çarpışma kutuları var
        // ---- Lobi ----
        ghost(2.45f, 0f, 5f, 3.3f, 1.15f, 9.55f)          // kasa tezgâhı
        ghost(0.2f, 0f, 4.35f, 3.3f, 1.15f, 5f)
        monitorX(2.85f, 1.15f, 6.2f)
        ghost(0.15f, 0f, 6f, 0.62f, 2.1f, 9f)             // arka raf
        ghost(0.15f, 0f, 1f, 0.97f, 2f, 2.2f)             // buzdolabı
        ghost(1f, 0f, 14.75f, 3.05f, 0.5f, 15.85f)        // kanepe
        ghost(1f, 0.5f, 15.4f, 3.05f, 0.8f, 15.85f)
        ghost(3.3f, 0f, 14.85f, 4.15f, 0.5f, 15.8f)       // berjer
        ghost(3.3f, 0.5f, 15.4f, 4.15f, 1f, 15.8f)
        ghost(1.35f, 0f, 13.3f, 2.7f, 0.45f, 14f)         // sehpa
        ghost(4.9f, 0f, 0.4f, 5.6f, 0.7f, 1.1f)           // saksı

        // ---- Ana salon ----
        deskRow(7f, 11.2f, 0.15f, 0.85f, 1f)
        deskRow(12.4f, 16.8f, 0.15f, 0.85f, 1f)
        // Orta çift sıra ve arasındaki bölme
        deskRow(7.6f, 11f, 6.3f, 7f, -1f)
        deskRow(7.6f, 11f, 7f, 7.7f, 1f)
        deskRow(12.6f, 16f, 6.3f, 7f, -1f)
        deskRow(12.6f, 16f, 7f, 7.7f, 1f)
        ghost(7.6f, 0.76f, 6.97f, 11f, 1.35f, 7.03f)
        ghost(12.6f, 0.76f, 6.97f, 16f, 1.35f, 7.03f)
        deskRow(7f, 11.2f, 15.15f, 15.85f, -1f)
        deskRow(12.4f, 16.8f, 15.15f, 15.85f, -1f)
        // Kolonlar
        box(11.5f, 0f, 3.5f, 12.1f, H, 4.1f, wallC, Mat.T_PLASTER)
        box(11.5f, 0f, 11f, 12.1f, H, 11.6f, wallC, Mat.T_PLASTER)
        ghost(13.5f, 0f, 10.2f, 14.3f, 1.05f, 11f)        // koliler
        ghost(8.2f, 0f, 3.2f, 9.4f, 0.8f, 3.9f)           // yazıcı dolabı
        ghost(8.45f, 0.8f, 3.3f, 9.1f, 1.2f, 3.8f)

        // ---- VIP oyun odası ----
        ghost(23.1f, 0f, 1f, 23.85f, 0.76f, 4f)
        ghost(23.1f, 0f, 5f, 23.85f, 0.76f, 8f)
        for (z in floatArrayOf(1.8f, 3.2f, 5.8f, 7.2f)) {
            monitorX(23.6f, 0.76f, z, true)
            chairX(22.4f, z, -1f)
        }
        ghost(18.1f, 0f, 0.15f, 20.4f, 0.5f, 1.15f)       // kanepe ve sehpa
        ghost(18.1f, 0.5f, 0.15f, 20.4f, 0.85f, 0.6f)
        ghost(18.55f, 0f, 2.6f, 19.95f, 0.45f, 3.35f)
        ghost(18.22f, 0f, 5.12f, 20.58f, 0.9f, 6.68f)     // bilardo

        // ---- Koridor, depo, tuvalet ----
        ghost(17.3f, 0f, 14.6f, 18.5f, 1.2f, 15.8f)       // kasalar ve koliler
        ghost(17.35f, 1.2f, 15.1f, 18.2f, 1.75f, 15.75f)
        ghost(20.75f, 0f, 15.2f, 21.35f, 0.85f, 15.85f)   // plastik kutular
        ghost(17.3f, 0f, 9.3f, 17.7f, 1.45f, 9.7f)        // su sebili
        ghost(23.3f, 0f, 11.3f, 23.88f, 0.88f, 12.6f)     // lavabo
        ghost(21.6f, 0.12f, 14.3f, 23.9f, 2.1f, 14.35f)   // kabin
        ghost(22.6f, 0.12f, 14.35f, 22.65f, 2.1f, 15.9f)
        ghost(23.0f, 0f, 15.1f, 23.6f, 0.8f, 15.88f)      // klozet

        // Tavan lambaları
        val lampPos = arrayOf(
            floatArrayOf(3f, 3f), floatArrayOf(3f, 12f),
            floatArrayOf(9f, 3.5f), floatArrayOf(14.5f, 3.5f), floatArrayOf(9f, 11.5f), floatArrayOf(14.5f, 11.5f),
            floatArrayOf(20.5f, 4.5f), floatArrayOf(19.5f, 12.5f)
        )
        for (p in lampPos) {
            box(p[0] - 0.6f, H - 0.04f, p[1] - 0.3f, p[0] + 0.6f, H, p[1] + 0.3f, c(255, 250, 235), Mat.LAMP, false)
            lights.add(floatArrayOf(p[0] + ox, H - 0.3f, p[1] + oz))
        }
        ox = 0f
        oz = 0f
    }

    // ---------------- Mahalle ----------------

    /** Kafe dış cephesi (z sabit duvar): side yönünde ince tuğla kaplama, kapı boşluklu. */
    private fun skinX(z: Float, side: Float, xa: Float, xb: Float, vararg gaps: Float) {
        val za = z + side * 0.1f
        val zb = z + side * 0.15f
        val top = H + 0.8f
        var x = xa - 0.15f
        var i = 0
        while (i <= gaps.size) {
            val end = if (i < gaps.size) gaps[i] else xb + 0.15f
            if (end > x) box(x, 0f, za, end, top, zb, BRICK_C, Mat.T_BRICK, false)
            if (i < gaps.size) {
                box(gaps[i], 2.2f, za, gaps[i + 1], top, zb, BRICK_C, Mat.T_BRICK, false)
                x = gaps[i + 1]
            }
            i += 2
        }
    }

    private fun skinZ(x: Float, side: Float, za: Float, zb: Float, vararg gaps: Float) {
        val xa = x + side * 0.1f
        val xb = x + side * 0.15f
        val top = H + 0.8f
        var z = za
        var i = 0
        while (i <= gaps.size) {
            val end = if (i < gaps.size) gaps[i] else zb
            if (end > z) box(xa, 0f, z, xb, top, end, BRICK_C, Mat.T_BRICK, false)
            if (i < gaps.size) {
                box(xa, 2.2f, gaps[i], xb, top, gaps[i + 1], BRICK_C, Mat.T_BRICK, false)
                z = gaps[i + 1]
            }
            i += 2
        }
    }

    private val BRICK_C = c(235, 218, 205)
    private val TC = c(170, 170, 170)

    /** Zemin parçası (üstü top). */
    private fun ground(x0: Float, z0: Float, x1: Float, z1: Float, top: Float, mat: Float, col: Int = TC) =
        box(x0, -0.15f, z0, x1, top, z1, col, mat)

    /** Kenardaki bina bloğu (çarpışma); cephesi araclar/map1_yerlesim.py içinde. */
    private fun building(x0: Float, z0: Float, x1: Float, z1: Float, h: Float) {
        ghost(x0, 0f, z0, x1, h, z1)
    }

    /** Gerçek araba modeli (CC0, mint.gg): kind 0 sedan, 1 SUV, 2 şehir arabası, 3 kamyonet.
     *  alongZ: araç z yönünde; flip: ön tarafı ters. Görünmez çarpışma kutuları eklenir. */
    private fun car(kind: Int, cx: Float, cz: Float, alongZ: Boolean, flip: Boolean) {
        val wl = CAR_SIZE[kind]
        val hw = wl[0] / 2f - 0.05f
        val hl = wl[1] / 2f - 0.15f
        val h = wl[2]
        val yaw = (if (alongZ) 0f else 90f) + (if (flip) 180f else 0f)
        props.add(Prop(kind, cx, cz, yaw))
        val lx = if (alongZ) hw else hl
        val lz = if (alongZ) hl else hw
        // gövde (altından mermi geçer) ve kabin
        solids.add(Box(cx - lx, 0.25f, cz - lz, cx + lx, h * 0.6f, cz + lz, 0, Mat.PLAIN, true))
        val cl = if (alongZ) hw - 0.1f else hl * 0.55f
        val cw = if (alongZ) hl * 0.55f else hw - 0.1f
        solids.add(Box(cx - cl, h * 0.6f, cz - cw, cx + cl, h - 0.05f, cz + cw, 0, Mat.PLAIN, true))
    }

    private val CAR_SIZE = arrayOf(floatArrayOf(2.02f, 4.8f, 1.53f), floatArrayOf(2.15f, 4.6f, 2.04f), floatArrayOf(1.91f, 3.7f, 1.68f), floatArrayOf(2.4f, 5.2f, 3.28f))

    /** Ahşap sandık (kenar s) ve isteğe bağlı üstüne bir tane daha. */
    private fun crate(x: Float, z: Float, s: Float, stack: Int = 1) {
        for (k in 0 until stack) {
            val o = if (k % 2 == 1) 0.08f else 0f
            ghost(x + o, k * s, z - o, x + s + o, (k + 1) * s, z + s - o)
        }
    }

    private fun barrier(x0: Float, z0: Float, x1: Float, z1: Float) =
        ghost(x0, 0f, z0, x1, 0.95f, z1)

    private fun dumpster(x: Float, z: Float, alongZ: Boolean) {
        val lx = if (alongZ) 0.7f else 1.0f
        val lz = if (alongZ) 1.0f else 0.7f
        ghost(x - lx, 0.1f, z - lz, x + lx, 1.3f, z + lz)
    }

    private fun container(x0: Float, z0: Float, x1: Float, z1: Float, y0: Float) {
        ghost(x0, y0, z0, x1, y0 + 2.6f, z1)
    }

    private fun lampPost(x: Float, z: Float) {
        ghost(x - 0.08f, 0f, z - 0.08f, x + 0.08f, 4.6f, z + 0.08f)
    }

    private fun barrel(x: Float, z: Float) =
        ghost(x - 0.3f, 0f, z - 0.3f, x + 0.3f, 0.9f, z + 0.3f)

    private fun buildCity() {
        // ---- Zeminler ----
        ground(0f, 0f, W, D, -0.02f, Mat.T_ASPHALT, c(150, 150, 150))
        // Kaldırımlar (15 cm yüksek, parke taşı)
        ground(5f, 5f, 62f, 7f, 0.15f, Mat.T_PAVE)
        ground(17f, 12.5f, 46f, 16f, 0.15f, Mat.T_PAVE)
        ground(17f, 16f, 20f, 32f, 0.15f, Mat.T_PAVE)
        ground(5f, 7f, 7f, 44f, 0.15f, Mat.T_PAVE)
        // Arka sokak, yan geçit, inşaat alanı, depo zemini ve konteyner sahası
        ground(17f, 32f, 47f, 44f, 0.03f, Mat.T_COBBLE, c(150, 145, 140))
        ground(44f, 16f, 47f, 32f, 0.03f, Mat.T_COBBLE, c(150, 145, 140))
        ground(46f, 12.5f, 47f, 16f, 0.03f, Mat.T_COBBLE, c(150, 145, 140))
        ground(7f, 36f, 17f, 44f, 0.03f, Mat.T_CONC, c(165, 160, 150))
        ground(47f, 7f, 62f, 44f, 0.03f, Mat.T_CONC)
        // Yol çizgileri ve yaya geçidi map1_yerlesim.py içinde

        // ---- Kenardaki binalar (harita sınırı) ----
        building(0f, 0f, 14f, 5f, 9f)
        building(14f, 0f, 27f, 5f, 12f)
        building(27f, 0f, 38f, 5f, 8f)
        building(38f, 0f, 50f, 5f, 10f)
        building(50f, 0f, 64f, 5f, 7f)
        building(0f, 5f, 5f, 18f, 10f)
        building(0f, 18f, 5f, 30f, 8f)
        building(0f, 30f, 5f, 48f, 11f)
        building(5f, 44f, 22f, 48f, 9f)
        building(22f, 44f, 40f, 48f, 7f)
        building(40f, 44f, 47f, 48f, 6f)
        // Doğu ve güneydoğu: konteyner sahası beton duvarı
        box(62f, 0f, 5f, W, 4f, 44f, c(176, 172, 164), Mat.T_PLASTER)
        box(47f, 0f, 44f, W, 4f, D, c(176, 172, 164), Mat.T_PLASTER)

        // ---- Caddeler: arabalar, bariyerler, direkler, durak ----
        car(0, 16f, 21f, true, false)
        car(2, 16f, 31.5f, true, true)
        car(1, 8.3f, 16f, true, true)
        car(0, 8.3f, 29f, true, false)
        car(2, 26f, 8.3f, false, true)
        car(1, 38f, 8.3f, false, false)
        car(0, 32f, 11.4f, false, true)
        barrier(11.7f, 20f, 12.3f, 23f)
        barrier(11.7f, 30f, 12.3f, 33f)
        barrier(18f, 9.5f, 21f, 10.1f)
        barrier(43f, 8.4f, 46f, 9f)
        for (x in floatArrayOf(10f, 22f, 34f, 46f, 58f)) lampPost(x, 6.3f)
        for (x in floatArrayOf(24f, 40f)) lampPost(x, 15.6f)
        for (z in floatArrayOf(14f, 26f, 38f)) lampPost(5.7f, z)
        lampPost(17.7f, 28f)
        // Otobüs durağı
        ghost(26.9f, 2.4f, 14.2f, 30.6f, 2.5f, 15.7f)
        ghost(27f, 0.15f, 15.5f, 27.1f, 2.4f, 15.6f)
        ghost(30.4f, 0.15f, 15.5f, 30.5f, 2.4f, 15.6f)
        ghost(27.5f, 0.15f, 15.1f, 30f, 0.6f, 15.45f)
        // Saksılar
        for (x in floatArrayOf(33f, 36.5f)) {
            ghost(x, 0.15f, 13f, x + 1.2f, 0.75f, 13.9f)
        }

        // ---- Kafe ile depo arası geçit ----
        dumpster(45.5f, 21f, true)
        dumpster(45.5f, 27.5f, true)
        crate(44.3f, 30.2f, 0.9f, 2)

        // ---- Arka sokak ----
        dumpster(42.2f, 33.6f, false)
        crate(36f, 33.2f, 1f, 2)
        crate(37.1f, 33.3f, 0.8f)
        car(3, 27.6f, 38.1f, false, false)   // kamyonet
        crate(20f, 41.5f, 1.1f, 2)
        crate(21.3f, 42.2f, 0.9f)
        barrier(33f, 41f, 36f, 41.6f)
        barrel(44f, 42.5f)
        barrel(44.7f, 43.1f)
        barrel(43.4f, 43.2f)

        // ---- İnşaat alanı (güneybatı) ----
        box(7f, 0f, 35.9f, 12.5f, 2.1f, 36.1f, c(225, 228, 230), Mat.T_IRON)
        box(14.5f, 0f, 35.9f, 17f, 2.1f, 36.1f, c(225, 228, 230), Mat.T_IRON)
        box(16.9f, 0f, 36.1f, 17.1f, 2.1f, 40f, c(225, 228, 230), Mat.T_IRON)
        ghost(8f, 0f, 38f, 10f, 1f, 39f)                  // çimento paletleri
        ghost(8.2f, 1f, 38.1f, 9.8f, 2f, 38.9f)
        ghost(12f, 0f, 40.5f, 13f, 1f, 42.5f)             // beton boru
        ghost(11f, 0f, 37.5f, 14f, 0.5f, 38.5f)           // kereste
        ghost(11.2f, 0.5f, 37.6f, 13.8f, 0.8f, 38.4f)
        // İskele (bina cephesinde)
        for (x in floatArrayOf(7.5f, 10.5f, 13.5f, 16.5f)) ghost(x - 0.05f, 0f, 42.8f, x + 0.05f, 6.5f, 42.9f)
        ghost(15f, 0f, 40.6f, 16f, 0.72f, 41.4f)          // jeneratör

        // ---- Konteyner sahası (kuzeydoğu) ----
        container(48.5f, 7.6f, 54.6f, 10f, 0f)
        container(48.5f, 7.6f, 54.6f, 10f, 2.6f)
        container(57.5f, 7.5f, 59.9f, 13.6f, 0f)
        container(50f, 11.5f, 53f, 13.4f, 0f)
        crate(55.5f, 11.8f, 1f, 2)

        // ---- Depo (doğu): oluklu sac duvarlar, iki büyük, bir küçük kapı ----
        val ir = c(175, 180, 185)
        val wh = 7f
        // batı duvarı (büyük kapı z 24..29.5)
        box(47f, 0f, 14f, 47.3f, wh, 24f, ir, Mat.T_IRON)
        box(47f, 0f, 29.5f, 47.3f, wh, 40f, ir, Mat.T_IRON)
        box(47f, 4.5f, 24f, 47.3f, wh, 29.5f, ir, Mat.T_IRON)
        // kuzey duvarı (kapı x 52..56)
        box(47f, 0f, 14f, 52f, wh, 14.3f, ir, Mat.T_IRON)
        box(56f, 0f, 14f, 62f, wh, 14.3f, ir, Mat.T_IRON)
        box(52f, 4.5f, 14f, 56f, wh, 14.3f, ir, Mat.T_IRON)
        // güney duvarı (küçük kapı x 54..56)
        box(47f, 0f, 39.7f, 54f, wh, 40f, ir, Mat.T_IRON)
        box(56f, 0f, 39.7f, 62f, wh, 40f, ir, Mat.T_IRON)
        box(54f, 2.6f, 39.7f, 56f, wh, 40f, ir, Mat.T_IRON)
        // çatı
        box(46.8f, wh, 13.8f, 62f, wh + 0.3f, 40.2f, c(165, 165, 165), Mat.T_IRON)
        // tavan lambaları (görüntü)
        for (z in floatArrayOf(18f, 27f, 36f)) box(53.5f, wh - 0.1f, z - 0.4f, 55.5f, wh, z + 0.4f, c(255, 250, 235), Mat.LAMP, false)
        // Raflar: dikmeler ve raf tahtaları, üstlerinde sandıklar
        for (rx in floatArrayOf(51.5f, 57f)) for (seg in arrayOf(floatArrayOf(17f, 24.5f), floatArrayOf(30f, 37.5f))) {
            val z0 = seg[0]
            val z1 = seg[1]
            var z = z0
            while (z <= z1 + 0.01f) {
                ghost(rx, 0f, z - 0.06f, rx + 0.12f, 3.6f, z + 0.06f)
                ghost(rx + 1.08f, 0f, z - 0.06f, rx + 1.2f, 3.6f, z + 0.06f)
                z += 2.5f
            }
            for (y in floatArrayOf(0.15f, 1.35f, 2.55f)) ghost(rx, y, z0, rx + 1.2f, y + 0.08f, z1)
            ghost(rx + 0.1f, 0.23f, z0 + 0.3f, rx + 1.1f, 1.1f, z0 + 3f)
            ghost(rx + 0.15f, 1.43f, z0 + 4f, rx + 1.05f, 2.2f, z1 - 0.4f)
            ghost(rx + 0.1f, 2.63f, z0 + 0.5f, rx + 1.1f, 3.3f, z0 + 2.5f)
            ghost(rx + 0.3f, 0.23f, z0 + 4.2f, rx + 0.9f, 1.1f, z0 + 5.55f)       // variller
        }
        // Sokaktaki küçük eşyalar: çöp kovası, varil, lastik, tüp, merdiven, el arabası, durak panosu
        for (q in arrayOf(
            floatArrayOf(12.6f, 6.2f, 0.27f, 1.05f), floatArrayOf(31.2f, 15.4f, 0.27f, 1.05f), floatArrayOf(43.4f, 15.4f, 0.27f, 1.05f),
            floatArrayOf(5.8f, 24f, 0.27f, 1.05f), floatArrayOf(19.4f, 22f, 0.27f, 1.05f), floatArrayOf(60.7f, 8.1f, 0.3f, 0.92f),
            floatArrayOf(61.3f, 8.6f, 0.3f, 0.92f), floatArrayOf(60.8f, 12f, 0.33f, 0.56f), floatArrayOf(23.2f, 43.3f, 0.33f, 0.38f),
            floatArrayOf(38.4f, 32.5f, 0.15f, 0.6f), floatArrayOf(38.75f, 32.48f, 0.15f, 0.6f), floatArrayOf(9.3f, 41.4f, 0.3f, 1.4f),
            floatArrayOf(7.75f, 40.6f, 0.25f, 1.3f), floatArrayOf(37.55f, 16.65f, 0.25f, 0.6f), floatArrayOf(37.5f, 20.4f, 0.22f, 0.75f),
            floatArrayOf(24.67f, 31.6f, 0.26f, 0.5f)
        )) ghost(q[0] - q[2], 0f, q[1] - q[2], q[0] + q[2], q[3], q[1] + q[2])
        ghost(30.42f, 0.42f, 14.34f, 30.52f, 2.18f, 15.36f)

        // Yükleme alanı: sandık yığınları, varil, forklift
        crate(48.5f, 16f, 1.2f, 2)
        crate(49.8f, 16.2f, 1f)
        crate(48.3f, 36.5f, 1.2f, 2)
        crate(60f, 26f, 1.2f, 3)
        crate(59.6f, 28.5f, 1f, 2)
        barrel(55f, 33.5f)
        barrel(55.7f, 34.1f)
        barrel(60.5f, 18.5f)
        barrel(61f, 19.3f)
        ghost(53.5f, 0.2f, 25.5f, 55.3f, 1.4f, 28f)         // forklift (görüntüsü city.bin içinde)
        ghost(47.5f, 0f, 21.6f, 48.1f, 1f, 22.9f)           // alet tezgâhı ve sandığı
        ghost(61.2f, 0f, 35.4f, 61.9f, 1.4f, 36.2f)         // el arabası
        ghost(53.7f, 0f, 24.3f, 53.85f, 2.6f, 25.5f)
        ghost(55f, 0f, 24.3f, 55.15f, 2.6f, 25.5f)
    }

    // ---------------- Fizik ----------------

    // ---------------- Çarpışma ızgarası ----------------
    // Kutular 1 metrelik karelere dağıtılır: ışın yalnızca geçtiği karelerdeki kutulara bakar.

    private val gw = W.toInt()
    private val gd = D.toInt()
    private var cells: Array<Array<Box>> = emptyArray()
    private var dense = BooleanArray(0)
    private fun open(x: Float, z: Float) = dense.isNotEmpty() && !dense[cellZ(z) * gw + cellX(x)]
    /** İki nokta arasındaki dikdörtgende hiçbir engel yok mu? */
    private fun openBetween(ax: Float, az: Float, bx: Float, bz: Float): Boolean {
        if (dense.isEmpty()) return false
        for (j in cellZ(min(az, bz))..cellZ(max(az, bz))) for (i in cellX(min(ax, bx))..cellX(max(ax, bx))) if (dense[j * gw + i]) return false
        return true
    }
    /** Haritanın dışına taşan kutular (ışın haritadan çıkarsa denenir). */
    private var outer: Array<Box> = emptyArray()

    private fun cellX(x: Float) = x.toInt().coerceIn(0, gw - 1)
    private fun cellZ(z: Float) = z.toInt().coerceIn(0, gd - 1)

    private fun buildGrid() {
        // Dev haritada karelerin çoğu boştur: hepsi aynı boş diziyi kullanır
        // Bütün haritayı kaplayan zemin kutusu her karede vardır: tek tek değil, ortak dizide durur
        val wide = solids.filter { (it.x1 - it.x0) * (it.z1 - it.z0) > W * D * 0.5f }
        val none = wide.toTypedArray()
        val l = arrayOfNulls<ArrayList<Box>>(gw * gd)
        for (b in solids) {
            if (b in wide) continue
            for (j in cellZ(b.z0 - 0.06f)..cellZ(b.z1 + 0.06f)) for (i in cellX(b.x0 - 0.06f)..cellX(b.x1 + 0.06f)) (l[j * gw + i] ?: ArrayList<Box>(4).also { l[j * gw + i] = it }).add(b)
        }
        cells = Array(l.size) { k -> l[k]?.let { (wide + it).toTypedArray() } ?: none }
        if (W > 1000f) {
            // Çevresinde gövdeye değecek bir şey olan kareler (3 metre payla)
            dense = BooleanArray(gw * gd)
            for (b in solids) if (b !in wide && b.y1 > 0.1f && b.y0 < 1.8f) for (j in cellZ(b.z0 - 3f)..cellZ(b.z1 + 3f)) java.util.Arrays.fill(dense, j * gw + cellX(b.x0 - 3f), j * gw + cellX(b.x1 + 3f) + 1, true)
        }
        outer = solids.filter { it.x0 < 0f || it.z0 < 0f || it.x1 > W || it.z1 > D }.toTypedArray()
    }

    /** Oyun sırasında konan ya da kaldırılan kutu (yardım sandığı). */
    fun put(b: Box, on: Boolean) {
        for (j in cellZ(b.z0 - 0.06f)..cellZ(b.z1 + 0.06f)) for (i in cellX(b.x0 - 0.06f)..cellX(b.x1 + 0.06f)) {
            val k = j * gw + i
            cells[k] = if (on) cells[k] + b else cells[k].filter { it !== b }.toTypedArray()
        }
    }

    /** Sandığın altında kalan yürüme noktası: yol oradan geçirilmez. */
    var shut = -1

    /** Havadan inenin değeceği yükseklik: direk ve ağaç gövdesi gibi ince şeylerin tepesine konulmaz. */
    fun landAt(x: Float, z: Float, r: Float, feetY: Float): Float {
        var g = 0f
        for (j in cellZ(z - r)..cellZ(z + r)) for (i in cellX(x - r)..cellX(x + r)) for (b in cells[j * gw + i]) {
            if (b.y1 > feetY + 0.45f || b.x1 - b.x0 < 0.9f && b.z1 - b.z0 < 0.9f) continue
            if (x + r <= b.x0 || x - r >= b.x1 || z + r <= b.z0 || z - r >= b.z1) continue
            g = max(g, b.roof?.at(x, z) ?: b.y1)
        }
        return g
    }

    /** Bu noktanın üstü göğe kadar açık mı? */
    fun openSky(x: Float, z: Float, r: Float): Boolean {
        for (j in cellZ(z - r)..cellZ(z + r)) for (i in cellX(x - r)..cellX(x + r)) for (b in cells[j * gw + i]) {
            if (b.y1 > 0.3f && x + r > b.x0 && x - r < b.x1 && z + r > b.z0 && z - r < b.z1) return false
        }
        return true
    }

    /** Bu noktanın karesindeki kutular (6 cm payla). */
    fun near(x: Float, z: Float) = cells[cellZ(z) * gw + cellX(x)]

    /** Işını kutulara karşı dener. En yakın çarpışmayı döndürür; maxT metreden uzaksa çarpmaz. */
    fun raycast(ox: Float, oy: Float, oz: Float, dx: Float, dy: Float, dz: Float, maxT: Float, out: RayHit): Boolean {
        if (ox < 0f || oz < 0f || ox >= W || oz >= D) return raycastAll(ox, oy, oz, dx, dy, dz, maxT, out)
        out.hit = false
        out.t = maxT
        var i = ox.toInt()
        var j = oz.toInt()
        val si = if (dx > 0f) 1 else -1
        val sj = if (dz > 0f) 1 else -1
        val stepX = if (abs(dx) < 1e-7f) Float.MAX_VALUE else abs(1f / dx)
        val stepZ = if (abs(dz) < 1e-7f) Float.MAX_VALUE else abs(1f / dz)
        var nextX = if (stepX == Float.MAX_VALUE) Float.MAX_VALUE else (if (dx > 0f) i + 1 - ox else ox - i) * stepX
        var nextZ = if (stepZ == Float.MAX_VALUE) Float.MAX_VALUE else (if (dz > 0f) j + 1 - oz else oz - j) * stepZ
        while (true) {
            for (b in cells[j * gw + i]) hitBox(b, ox, oy, oz, dx, dy, dz, out)
            // Sonraki kareye giriş mesafesi; bulunan çarpışmadan uzaksa bitti
            val t: Float
            if (nextX < nextZ) { t = nextX; i += si; nextX += stepX } else { t = nextZ; j += sj; nextZ += stepZ }
            if (t >= out.t) break
            if (i < 0 || j < 0 || i >= gw || j >= gd) {
                for (b in outer) hitBox(b, ox, oy, oz, dx, dy, dz, out)
                break
            }
        }
        return out.hit
    }

    /** Bütün kutuları tek tek dener (ızgaranın denetimi ve harita dışından başlayan ışınlar için). */
    fun raycastAll(ox: Float, oy: Float, oz: Float, dx: Float, dy: Float, dz: Float, maxT: Float, out: RayHit): Boolean {
        out.hit = false
        out.t = maxT
        for (b in solids) hitBox(b, ox, oy, oz, dx, dy, dz, out)
        return out.hit
    }

    /** Slab yöntemi: kutu şimdiki çarpışmadan yakınsa out güncellenir. */
    private fun hitBox(b: Box, ox: Float, oy: Float, oz: Float, dx: Float, dy: Float, dz: Float, out: RayHit) {
        var tmin = 0f
        var tmax = out.t
        var nAxis = -1
        var nSign = 0f
        // x
        if (abs(dx) < 1e-7f) {
            if (ox < b.x0 || ox > b.x1) return
        } else {
            val inv = 1f / dx
            var t1 = (b.x0 - ox) * inv
            var t2 = (b.x1 - ox) * inv
            var s = -1f
            if (t1 > t2) { val tt = t1; t1 = t2; t2 = tt; s = 1f }
            if (t1 > tmin) { tmin = t1; nAxis = 0; nSign = s }
            tmax = min(tmax, t2)
            if (tmin > tmax) return
        }
        if (abs(dy) < 1e-7f) {
            if (oy < b.y0 || oy > b.y1) return
        } else {
            val inv = 1f / dy
            var t1 = (b.y0 - oy) * inv
            var t2 = (b.y1 - oy) * inv
            var s = -1f
            if (t1 > t2) { val tt = t1; t1 = t2; t2 = tt; s = 1f }
            if (t1 > tmin) { tmin = t1; nAxis = 1; nSign = s }
            tmax = min(tmax, t2)
            if (tmin > tmax) return
        }
        if (abs(dz) < 1e-7f) {
            if (oz < b.z0 || oz > b.z1) return
        } else {
            val inv = 1f / dz
            var t1 = (b.z0 - oz) * inv
            var t2 = (b.z1 - oz) * inv
            var s = -1f
            if (t1 > t2) { val tt = t1; t1 = t2; t2 = tt; s = 1f }
            if (t1 > tmin) { tmin = t1; nAxis = 2; nSign = s }
            tmax = min(tmax, t2)
            if (tmin > tmax) return
        }
        if (nAxis < 0) return // ışın kutunun içinden başlıyor
        if (tmin < out.t) {
            out.t = tmin
            out.hit = true
            out.box = b
            out.nx = if (nAxis == 0) nSign else 0f
            out.ny = if (nAxis == 1) nSign else 0f
            out.nz = if (nAxis == 2) nSign else 0f
        }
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

    /** Ayağın altındaki yer: 0 sert, 1 kar, 2 kum, 3 çimen ve toprak. */
    fun under(x: Float, z: Float, y: Float): Int {
        val t = data?.YER ?: return 0
        if (t.isEmpty() || y > 0.25f) return 0
        val r = t.getOrNull((z / 5f).toInt()) ?: return 0
        return when (r.getOrNull((x / 5f).toInt())) { 'k' -> 1; 'c' -> 2; 'o' -> 3; else -> 0 }
    }

    /** Ayakların altındaki zemin yüksekliği (masanın üstüne çıkılabilir). */
    fun groundAt(x: Float, z: Float, r: Float, feetY: Float): Float {
        var g = 0f
        for (j in cellZ(z - r)..cellZ(z + r)) for (i in cellX(x - r)..cellX(x + r)) for (b in cells[j * gw + i]) {
            if (b.y1 > feetY + 0.45f) continue
            if (x + r <= b.x0 || x - r >= b.x1 || z + r <= b.z0 || z - r >= b.z1) continue
            g = max(g, b.roof?.at(x, z) ?: b.y1)
        }
        return g
    }

    /** Daire (yarıçap r) bu yükseklik aralığında bir kutuyla çakışıyor mu? */
    fun blocked(x: Float, z: Float, r: Float, feetY: Float, headY: Float): Boolean {
        for (j in cellZ(z - r)..cellZ(z + r)) for (i in cellX(x - r)..cellX(x + r)) for (b in cells[j * gw + i]) {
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

    val roofs = ArrayList<Roof>()

    /** Çatının çarpışması: eğim boyunca 10 cm'lik ince şeritler. Yürürken yükseklik şeritten değil Roof.at'ten alınır. */
    private fun roof(r: Roof) {
        roofs.add(r)
        val n = max(1, ceil((r.t - r.h) / 0.1f).toInt())
        val m = (r.b0 + r.b1) / 2f
        val half = (r.b1 - r.b0) / 2f
        fun strip(p: Float, q: Float, y: Float) {
            solids.add(if (r.alongZ) Box(p, r.h, r.a0, q, y, r.a1, 0, Mat.PLAIN, true, r) else Box(r.a0, r.h, p, r.a1, y, q, 0, Mat.PLAIN, true, r))
        }
        for (i in 0 until n) {
            val w0 = half * (1f - i / n.toFloat())
            val w1 = half * (1f - (i + 1) / n.toFloat())
            val y = r.h + 0.09f + (r.t - r.h) * (i + 0.5f) / n
            if (i == n - 1) strip(m - w0, m + w0, y) else { strip(m - w0, m - w1, y); strip(m + w1, m + w0, y) }
        }
    }

    private fun loadBig() {
        val m = data!!
        for (r in m.BOXES.split(';')) {
            val v = r.split(' ')
            // 2: görüntüsü harita dosyasındadır, burada yalnız çarpar
            if (v[8] == "2") solids.add(Box(v[0].toFloat(), v[1].toFloat(), v[2].toFloat(), v[3].toFloat(), v[4].toFloat(), v[5].toFloat(), v[6].toInt(), v[7].toFloat(), true))
            else box(v[0].toFloat(), v[1].toFloat(), v[2].toFloat(), v[3].toFloat(), v[4].toFloat(), v[5].toFloat(), v[6].toInt(), v[7].toFloat(), v[8] == "1")
        }
        for (r in rows(m.SOLIDS)) ghost(r[0], r[1], r[2], r[3], r[4], r[5])
        if (m.ROOFS.isNotEmpty()) for (r in rows(m.ROOFS)) roof(Roof(r[0], r[1], r[2], r[3], r[4], r[5], r[6] > 0.5f))
        for (r in rows(m.PROPS)) props.add(Prop(r[0].toInt(), r[1], r[2], r[3]))
        for (r in rows(m.LIGHTS)) lights.add(r)
    }

    private fun buildNodes() {
        if (big) { buildBigNodes(); return }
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
            nodes.add(floatArrayOf(pts[i] + cafeX, pts[i + 1] + cafeZ))
            i += 2
        }
        // Kapıların iki yanı
        val doors = floatArrayOf(
            18.6f, 26.3f, 21.2f, 26.3f,
            21.9f, 14.8f, 21.9f, 17.3f,
            39.8f, 33.3f, 39.8f, 30.6f,
            // deponun güney kapısı
            55f, 38.3f, 55f, 41.3f
        )
        i = 0
        while (i < doors.size) {
            nodes.add(floatArrayOf(doors[i], doors[i + 1]))
            i += 2
        }
        // Dışarısı: 3,2 m aralıklı ızgara; engelin üstüne düşenler atlanır
        var gz = 6.2f
        while (gz < D - 4f) {
            var gx = 6f
            while (gx < W - 2f) {
                val inCafe = gx > cafeX - 0.6f && gx < cafeX + CW + 0.6f && gz > cafeZ - 0.6f && gz < cafeZ + CD + 0.6f
                if (!inCafe && !blocked(gx, gz, 0.6f, 0f, 1.7f) && !blocked(gx, gz, 0.6f, 0.15f, 1.7f)) nodes.add(floatArrayOf(gx, gz))
                gx += 3.2f
            }
            gz += 3.2f
        }
        prune()
    }

    /** Büyük harita: 2,4 m aralıklı ızgara; kapalı ceplerde kalanlar atılır. */
    private fun buildBigNodes() {
        nodes.clear()
        nodes.add(floatArrayOf(attackSpawns[0][0], attackSpawns[0][1]))
        val doors = data!!.NODES
        if (doors.isNotEmpty()) for (d in rows(doors)) if (!blocked(d[0], d[1], 0.34f, 0f, 1.7f)) nodes.add(d)
        // Dev haritada ızgara biraz seyrek
        // Kırın ortasında, çevresi bomboş yerde her ikinci nokta yeter
        var row = 0
        val step = if (W > 500f) 3.6f else if (W > 200f) 3f else 2.4f
        var gz = 7.4f
        while (gz < D - 6.4f) {
            var gx = 7.4f
            var col = 0
            while (gx < W - 6.4f) {
                val bare = open(gx, gz)
                if (bare && (row % 2 != 0 || col % 2 != 0)) { gx += step; col++; continue }
                // Adada botlar gazın içinde dolaşmaz
                val far = if (!isle) 0f else sqrt((gx - cx) * (gx - cx) + (gz - cz) * (gz - cz))
                val safe = !isle || far < (if (id == ADA) Hava.GAS_R - 3f else shoreR(gx - cx, gz - cz) - 6f)
                if (safe && bare) nodes.add(floatArrayOf(gx, gz))
                else if (safe && !blocked(gx, gz, 0.55f, 0f, 1.7f) && !blocked(gx, gz, 0.55f, 0.15f, 1.7f) && groundAt(gx, gz, 0.3f, 0.2f) < 0.3f) nodes.add(floatArrayOf(gx, gz))
                gx += step
                col++
            }
            gz += step
            row++
        }
        prune()
    }

    private fun prune() {
        linkNodes()
        // Ana ağa bağlı olmayan (kapalı cepte kalan) noktaları at: botlar oraya gitmeye çalışmasın
        val seen = BooleanArray(nodes.size)
        val todo = ArrayDeque<Int>()
        todo.add(0)
        seen[0] = true
        while (todo.isNotEmpty()) for (v in links[todo.removeFirst()]) if (!seen[v]) { seen[v] = true; todo.add(v) }
        if (seen.any { !it }) {
            // Bağlar yeniden aranmaz, yalnız numaraları kayar
            val to = IntArray(nodes.size)
            var n = 0
            for (k in to.indices) to[k] = if (seen[k]) n++ else -1
            val keep = nodes.filterIndexed { k, _ -> seen[k] }
            val old = links
            links = old.indices.filter { seen[it] }.map { k -> IntArray(old[k].size) { to[old[k][it]] } }.toTypedArray()
            nodes.clear()
            nodes.addAll(keep)
            hashNodes()
        }
    }

    private fun linkNodes() {
        val l = Array(nodes.size) { ArrayList<Int>() }
        val far = if (W > 200f) 4.4f else if (big) 3.6f else 8f
        hashNodes()
        val bare = BooleanArray(nodes.size) { open(nodes[it][0], nodes[it][1]) }
        for (a in nodes.indices) {
            val p = nodes[a]
            nodesIn(p[0], p[1], if (bare[a]) 7.4f else far) { b ->
                val q = nodes[b]
                // Seyrek nokta kendinden sık bölgedekilere de bağlanır; her çift bir kez denenir
                val r = if (bare[a]) 7.4f else far
                if ((b > a || bare[a] && !bare[b]) && (bare[a] || !bare[b]) && abs(p[0] - q[0]) <= r && abs(p[1] - q[1]) <= r && (openBetween(p[0], p[1], q[0], q[1]) || walkable(p[0], p[1], q[0], q[1]))) { l[a].add(b); l[b].add(a) }
            }
        }
        links = Array(nodes.size) { l[it].toIntArray() }
    }

    // Yürüme noktaları 4 metrelik karelere dağıtılır: yakındakiler hepsine bakmadan bulunur
    private val nw = (W / 4f).toInt() + 1
    private val nd = (D / 4f).toInt() + 1
    private var nodeCell: Array<IntArray> = emptyArray()
    private fun hashNodes() {
        val l = Array(nw * nd) { ArrayList<Int>(4) }
        for (i in nodes.indices) l[(nodes[i][1] / 4f).toInt().coerceIn(0, nd - 1) * nw + (nodes[i][0] / 4f).toInt().coerceIn(0, nw - 1)].add(i)
        nodeCell = Array(l.size) { l[it].toIntArray() }
    }

    /** Çevresi r olan karenin değdiği yürüme noktaları (biraz fazlası da gelebilir). */
    inline fun nodesIn(x: Float, z: Float, r: Float, f: (Int) -> Unit) {
        for (j in nodeRow(z - r)..nodeRow(z + r)) for (i in nodeCol(x - r)..nodeCol(x + r)) for (n in nodesAt(i, j)) f(n)
    }
    fun nodeCol(x: Float) = (x / 4f).toInt().coerceIn(0, nw - 1)
    fun nodeRow(z: Float) = (z / 4f).toInt().coerceIn(0, nd - 1)
    fun nodesAt(i: Int, j: Int) = nodeCell[j * nw + i]

    /** Arası bomboşsa ya da yürünebiliyorsa: dümdüz gidilir. */
    fun straight(ax: Float, az: Float, bx: Float, bz: Float) = abs(ax - bx) < 12f && abs(az - bz) < 12f && openBetween(ax, az, bx, bz) || walkable(ax, az, bx, bz)

    /** Bot iki nokta arasında takılmadan yürüyebilir mi? (yarıçap kadar sağdan ve soldan da bakar) */
    fun walkable(ax: Float, az: Float, bx: Float, bz: Float): Boolean {
        val dx = bx - ax
        val dz = bz - az
        val len = sqrt(dx * dx + dz * dz)
        if (len > 8f) return false
        if (len < 1e-3f) return true
        val px = -dz / len * 0.32f
        val pz = dx / len * 0.32f
        for (h in floatArrayOf(0.45f, 0.95f)) {
            if (!clear(ax, h, az, bx, h, bz)) return false
            if (!clear(ax + px, h, az + pz, bx + px, h, bz + pz)) return false
            if (!clear(ax - px, h, az - pz, bx - px, h, bz - pz)) return false
        }
        // İnce direk ve baş hizasındaki raflar ışınların arasından kaçar: yol boyunca gövdeyi de dene
        val n = (len / 0.35f).toInt() + 1
        for (i in 1..n) {
            val k = i.toFloat() / n
            if (blocked(ax + dx * k, az + dz * k, 0.33f, 0f, 1.75f)) return false
        }
        return true
    }

    fun nearestNode(x: Float, z: Float, needClear: Boolean): Int {
        var best = -1
        var bd = Float.MAX_VALUE
        if (needClear) {
            nodesIn(x, z, 8f) { k ->
                val dx = nodes[k][0] - x
                val dz = nodes[k][1] - z
                val d = dx * dx + dz * dz
                if (d < bd && d <= 64f && walkable(x, z, nodes[k][0], nodes[k][1])) { bd = d; best = k }
            }
            return if (best >= 0) best else nearestNode(x, z, false)
        }
        for (k in nodes.indices) {
            val dx = nodes[k][0] - x
            val dz = nodes[k][1] - z
            val d = dx * dx + dz * dz
            if (d < bd) {
                bd = d
                best = k
            }
        }
        return best
    }

    // Yol arama için yeniden kullanılan alanlar (oyun döngüsü tek iş parçacığıdır)
    private var pDist = FloatArray(0)
    private var pPrev = IntArray(0)
    private var pDone = BooleanArray(0)
    private var hKey = FloatArray(256)
    private var hNode = IntArray(256)
    private var hN = 0

    private fun hPush(k: Float, v: Int) {
        if (hN == hKey.size) { hKey = hKey.copyOf(hN * 2); hNode = hNode.copyOf(hN * 2) }
        var i = hN++
        while (i > 0) {
            val p = (i - 1) / 2
            if (hKey[p] <= k) break
            hKey[i] = hKey[p]; hNode[i] = hNode[p]
            i = p
        }
        hKey[i] = k; hNode[i] = v
    }

    private fun hPop(): Int {
        val r = hNode[0]
        hN--
        val k = hKey[hN]
        val v = hNode[hN]
        var i = 0
        while (true) {
            var c = i * 2 + 1
            if (c >= hN) break
            if (c + 1 < hN && hKey[c + 1] < hKey[c]) c++
            if (hKey[c] >= k) break
            hKey[i] = hKey[c]; hNode[i] = hNode[c]
            i = c
        }
        hKey[i] = k; hNode[i] = v
        return r
    }

    /** En kısa düğüm yolu (A*). wander > 0 ise bazı sokaklar "pahalı" sayılır: seed değiştikçe başka güzergâh seçilir. */
    fun path(from: Int, to: Int, wander: Float = 0f, seed: Int = 0): IntArray {
        val n = nodes.size
        if (pDist.size != n) { pDist = FloatArray(n); pPrev = IntArray(n); pDone = BooleanArray(n) }
        pDist.fill(Float.MAX_VALUE)
        pPrev.fill(-1)
        pDone.fill(false)
        pDist[from] = 0f
        hN = 0
        hPush(0f, from)
        val tx = nodes[to][0]
        val tz = nodes[to][1]
        while (hN > 0) {
            val u = hPop()
            if (pDone[u]) continue
            pDone[u] = true
            if (u == to) break
            val ux = nodes[u][0]
            val uz = nodes[u][1]
            for (v in links[u]) {
                if (pDone[v] || v == shut && v != to) continue
                val vx = nodes[v][0]
                val vz = nodes[v][1]
                var c = sqrt((ux - vx) * (ux - vx) + (uz - vz) * (uz - vz))
                if (wander > 0f) {
                    // 16 m'lik karelere rastgele ek bedel
                    val h = ((vx / 16f).toInt() * 73856093) xor ((vz / 16f).toInt() * 19349663) xor (seed * 83492791)
                    c *= 1f + wander * (((h ushr 7) and 255) / 255f)
                }
                val nd = pDist[u] + c
                if (nd < pDist[v]) {
                    pDist[v] = nd
                    pPrev[v] = u
                    hPush(nd + sqrt((vx - tx) * (vx - tx) + (vz - tz) * (vz - tz)), v)
                }
            }
        }
        if (pDist[to] == Float.MAX_VALUE) return intArrayOf()
        var len = 0
        var k = to
        while (k != -1) { len++; k = pPrev[k] }
        val out = IntArray(len)
        k = to
        while (k != -1) { out[--len] = k; k = pPrev[k] }
        return out
    }

    // Bütün alanlar tanımlandıktan sonra kurulur
    init {
        if (big) loadBig() else { buildCafe(); buildCity() }
        buildGrid()
        buildNodes()
        // Kapılar yollar bulunduktan sonra kapanır: bot kapının açılacağını bilir
        data?.DOORS?.let { if (it.isNotEmpty()) for (r in rows(it)) doors.add(Door(r[0], r[1], r[2] > 0.5f, r[3], r[4], r[5].toInt())) }
        for (d in doors) shut(d, true)
    }

    fun shut(d: Door, on: Boolean) {
        if (d.solid == on) return
        d.solid = on
        put(d.leaf, on)
    }
}
