package com.kafecatisma.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

/**
 * Dokulu, durağan model (silahlar). Dosya biçimi araclar/export_weapon.py içinde anlatılıyor.
 * Köşe başına 8 float: konum, normal, doku koordinatı.
 */
class TexModel(val parts: List<Part>, val bitmap: Bitmap) {
    /** index varsa üçgen listesi uzaklığa göre üç hâldedir (yakın, orta, uzak): lod[k]..lod[k+1] arası çizilir. */
    class Part(val mat: Int, val data: FloatBuffer, val count: Int, val index: java.nio.ShortBuffer? = null, val lod: IntArray? = null) {
        var vbo = 0
        var ibo = 0
    }
    var tex = 0
    /** En uzun eksendeki boy (namlu ucu z = -length/2). */
    var length = 0f
    var minY = 0f
    var maxY = 0f
}

/** Sokak parçası. flag: 0 düz, 1 yaprak (delikli), 2 ışıklı. */
class CityPart(val tex: String, val flag: Int, var data: java.nio.Buffer?, val count: Int, var index: java.nio.Buffer? = null, val box: FloatArray? = null, val ox: Float = 0f, val oz: Float = 0f) {
    /** Aynı biçimin başka yerdeki kopyası: verisi asıl parçanındır. */
    var twin: CityPart? = null
    var vbo = 0
    /** Sıralı üçgen listesi (büyük harita); yoksa 0. */
    var ibo = 0
    var texId = 0
    /** Kameraya uzaklık: yakındakiler önce çizilir. */
    var key = 0f
}

/**
 * İskeletli asker modeli. Kemik matrisleri her animasyon karesi için hazır (export_soldier.py);
 * oyunda iki kare arası karıştırılıp köşeler işlemcide eğilir.
 */
class SkinModel(
    val nv: Int,
    val nb: Int,
    val base: FloatArray,
    val indices: ShortArray,
    val clips: Map<String, Clip>,
    /** Yakın, orta ve uzak üçgen listelerinin başladığı yerler (indices içinde). */
    val lod: IntArray = intArrayOf(0, indices.size),
    /** Uzaklık * 12 + öbek: indekslerin başladığı yer (yoksa null). */
    val groups: IntArray? = null
) {
    class Clip(val frames: Int, val fps: Float, val mats: FloatArray, val gun: FloatArray) {
        val duration get() = frames / fps
    }

    private val blend = FloatArray(nb * 12)
    private val blend2 = FloatArray(nb * 12)

    /** İki duruş arasında yumuşak geçiş: skin çağrısından önce ayarlanır, k=0 ise kapalı. */
    var fadeClip: Clip? = null
    var fadeT = 0f
    var fadeK = 0f
    /** Belden aşağının dönüşü (radyan, sağa artı): yana yürürken bacaklar gidilen yöne bakar. */
    var legYaw = 0f

    /** Vurulma sarsıntısı: gövde merminin gittiği yöne (modelin yatay ekseninde birim yön) devrilir, kafa ayrıca savrulur. Açılar radyan, 0 kapalı. */
    var flinchX = 0f
    var flinchZ = 0f
    var flinchA = 0f
    var flinchHead = 0f
    /** Gövdeye uygulanan dönüş; eldeki silah da bununla döner (sütun öncelikli 4x4). */
    val flinchMat = FloatArray(16)

    private fun flinch(m: FloatArray) {
        val px = m[1] * 0.98f + m[3]
        val py = m[5] * 0.98f + m[7]
        val pz = m[9] * 0.98f + m[11]
        tip(flinchA, px, py, pz, flinchMat)
        for (j in 1..13) turn(m, j, flinchMat)
        if (flinchHead != 0f) {
            val o = 4 * 12
            tip(flinchHead, m[o + 1] * 1.53f + m[o + 3], m[o + 5] * 1.53f + m[o + 7], m[o + 9] * 1.53f + m[o + 11], headMat)
            turn(m, 4, headMat)
            turn(m, 5, headMat)
        }
    }
    private val headMat = FloatArray(16)

    /** Silahın eldeki matrisi (model uzayı): bones() çağrılmadan klipten yazılır, gövdenin ve ellerin her hareketiyle birlikte döner. */
    val grip = FloatArray(16)
    /** Kemikler hazırlanırken gövde eğildikten sonra araya giren hareket (silah değiştirme, ilk yardım). */
    fun interface Act { fun move(m: FloatArray) }
    var act: Act? = null

    /** Gövdenin öne eğilmesi, sağa dönmesi, sağa yatması (radyan; üç omurda paylaşılır); başın ileri ve öne bakmayı sürdürme payı (0..1). */
    var bendE = 0f
    var bendD = 0f
    var bendY = 0f
    var bendHead = 0f
    var bendLook = 0f
    private val bendMat = FloatArray(16)
    private val BEND_J = floatArrayOf(1.02f, 0f, 1.187f, -0.004f, 1.32f, -0.007f)
    private val BEND_K = floatArrayOf(0.40f, 0.32f, 0.28f)

    /** Ry(b) * Rx(a) * Rz(c), p çevresinde. */
    private fun euler(a: Float, b: Float, c: Float, p: FloatArray, o: FloatArray) {
        val cx = kotlin.math.cos(a); val sx = kotlin.math.sin(a)
        val cy = kotlin.math.cos(b); val sy = kotlin.math.sin(b)
        val cz = kotlin.math.cos(c); val sz = kotlin.math.sin(c)
        o[0] = cy * cz + sy * sx * sz; o[4] = -cy * sz + sy * sx * cz; o[8] = sy * cx
        o[1] = cx * sz; o[5] = cx * cz; o[9] = -sx
        o[2] = -sy * cz + cy * sx * sz; o[6] = sy * sz + cy * sx * cz; o[10] = cy * cx
        o[12] = p[0] - (o[0] * p[0] + o[4] * p[1] + o[8] * p[2])
        o[13] = p[1] - (o[1] * p[0] + o[5] * p[1] + o[9] * p[2])
        o[14] = p[2] - (o[2] * p[0] + o[6] * p[1] + o[10] * p[2])
        o[3] = 0f; o[7] = 0f; o[11] = 0f; o[15] = 1f
    }

    fun bend(m: FloatArray, e: Float, d: Float, y: Float, head: Float, look: Float) {
        for (i in 0..2) {
            joint(m, i + 1, 0f, BEND_J[i * 2], BEND_J[i * 2 + 1], jC)
            val k = BEND_K[i]
            euler(-e * k, -d * k, -y * k, jC, bendMat)
            for (j in i + 1..13) turn(m, j, bendMat)
            mul(rot, bendMat, grip)
            System.arraycopy(rot, 0, grip, 0, 16)
        }
        if (head == 0f && look == 0f) return
        joint(m, 4, 0f, 1.52f, 0f, jC)
        euler(e * head * 0.4f, d * look * 0.4f, 0f, jC, bendMat)
        turn(m, 4, bendMat)
        turn(m, 5, bendMat)
        joint(m, 5, 0f, 1.60f, 0f, jC)
        euler(e * head * 0.8f, d * look * 0.5f, 0f, jC, bendMat)
        turn(m, 5, bendMat)
    }

    /** Başı geriye yatırır (radyan). */
    fun tipHead(m: FloatArray, a: Float) { joint(m, 5, 0f, 1.60f, 0f, jC); tiltX(a, jC[0], jC[1], jC[2], rot); turn(m, 5, rot) }

    /** o = a * b (sütun öncelikli 4x4). */
    fun mul(o: FloatArray, a: FloatArray, b: FloatArray) {
        for (c in 0..3) for (r in 0..3) o[c * 4 + r] = a[r] * b[c * 4] + a[4 + r] * b[c * 4 + 1] + a[8 + r] * b[c * 4 + 2] + a[12 + r] * b[c * 4 + 3]
    }

    // ---- Dışarıdan görünen el hareketleri (doldurma, bomba, yumruk, sargı) ----

    /** Yukarı/aşağı nişan: göğüsten yukarısı bu kadar kalkar (radyan). Silah da aimMat ile döner. */
    var aimA = 0f
    val aimMat = FloatArray(16)
    /** Ellerin gideceği yer: göğse göre x, y, z ve ağırlık (0 kapalı). */
    val reachL = FloatArray(4)
    val reachR = FloatArray(4)
    /** Son duruşta ellerin (avuç) yeri, model uzayında. */
    val palmL = FloatArray(3)
    val palmR = FloatArray(3)
    private val jS = FloatArray(3)
    private val jE = FloatArray(3)
    private val jH = FloatArray(3)
    private val jC = FloatArray(3)
    private val rot = FloatArray(16)

    fun joint(m: FloatArray, j: Int, x: Float, y: Float, z: Float, o: FloatArray) {
        val q = j * 12
        for (r in 0..2) o[r] = m[q + r * 4] * x + m[q + r * 4 + 1] * y + m[q + r * 4 + 2] * z + m[q + r * 4 + 3]
    }

    private fun tiltX(a: Float, px: Float, py: Float, pz: Float, o: FloatArray) {
        val c = kotlin.math.cos(a)
        val s = kotlin.math.sin(a)
        o.fill(0f)
        o[0] = 1f; o[5] = c; o[6] = s; o[9] = -s; o[10] = c; o[15] = 1f
        o[13] = py - (c * py - s * pz)
        o[14] = pz - (s * py + c * pz)
    }

    private fun aimUp(m: FloatArray) {
        joint(m, 2, 0f, 1.187f, -0.004f, jC)
        tiltX(aimA, jC[0], jC[1], jC[2], aimMat)
        for (j in 3..13) turn(m, j, aimMat)
        tiltX(aimA * 0.5f, jC[0], jC[1], jC[2], rot)
        turn(m, 2, rot)
        mul(rot, aimMat, grip)
        System.arraycopy(rot, 0, grip, 0, 16)
    }

    /** p çevresinde a yönünü b yönüne çeviren dönüş (rot'a yazılır). */
    private fun swing(ax: Float, ay: Float, az: Float, bx: Float, by: Float, bz: Float, p: FloatArray) {
        val la = kotlin.math.sqrt(ax * ax + ay * ay + az * az).coerceAtLeast(1e-5f)
        val lb = kotlin.math.sqrt(bx * bx + by * by + bz * bz).coerceAtLeast(1e-5f)
        val x = (ay * bz - az * by) / la / lb
        val y = (az * bx - ax * bz) / la / lb
        val z = (ax * by - ay * bx) / la / lb
        val c = (ax * bx + ay * by + az * bz) / la / lb
        val k = 1f / (1f + c).coerceAtLeast(0.02f)
        val o = rot
        o[0] = 1f - (y * y + z * z) * k; o[4] = -z + x * y * k; o[8] = y + x * z * k
        o[1] = z + x * y * k; o[5] = 1f - (x * x + z * z) * k; o[9] = -x + y * z * k
        o[2] = -y + x * z * k; o[6] = x + y * z * k; o[10] = 1f - (x * x + y * y) * k
        o[12] = p[0] - (o[0] * p[0] + o[4] * p[1] + o[8] * p[2])
        o[13] = p[1] - (o[1] * p[0] + o[5] * p[1] + o[9] * p[2])
        o[14] = p[2] - (o[2] * p[0] + o[6] * p[1] + o[10] * p[2])
        o[3] = 0f; o[7] = 0f; o[11] = 0f; o[15] = 1f
    }

    /** Silahın ellerle birlikte taşınması (koşarken çapraz tutuş, sırta koyma): sağ bileğin göğse göre yeri, dönüşler (derece), ağırlık; sol elin ağırlığı. */
    val carryP = FloatArray(3)
    var carryX = 0f
    var carryY = 0f
    var carryZ = 0f
    var carryK = 0f
    var carryL = 1f
    /** Silaha uygulanan hareket (sütun öncelikli 4x4). */
    val carryMat = FloatArray(16)
    private val hand = FloatArray(12)
    private val hand1 = FloatArray(12)
    private val arm0 = FloatArray(36)
    private val ELBOW = 2.5f

    private fun carry(m: FloatArray) {
        val k = carryK
        val d = 0.0174533f * k
        joint(m, 3, 0f, 1.32f, -0.007f, jC)
        joint(m, 13, 0.706f, 1.465f, 0.065f, jH)
        var tx = jH[0] + (jC[0] + carryP[0] - jH[0]) * k
        var ty = jH[1] + (jC[1] + carryP[1] - jH[1]) * k
        var tz = jH[2] + (jC[2] + carryP[2] - jH[2]) * k
        // Kol buraya yetişmiyorsa silah omza yaklaşır: eldeki silah havada kalmaz
        joint(m, 11, 0.212f, 1.465f, 0.065f, jP)
        val far = kotlin.math.sqrt((tx - jP[0]) * (tx - jP[0]) + (ty - jP[1]) * (ty - jP[1]) + (tz - jP[2]) * (tz - jP[2]))
        if (far > 0.47f) { val q = 0.47f / far; tx = jP[0] + (tx - jP[0]) * q; ty = jP[1] + (ty - jP[1]) * q; tz = jP[2] + (tz - jP[2]) * q }
        val cx = kotlin.math.cos(carryX * d); val sx = kotlin.math.sin(carryX * d)
        val cy = kotlin.math.cos(carryY * d); val sy = kotlin.math.sin(carryY * d)
        val cz = kotlin.math.cos(carryZ * d); val sz = kotlin.math.sin(carryZ * d)
        // Ry * Rx * Rz
        val o = carryMat
        o[0] = cy * cz + sy * sx * sz; o[4] = -cy * sz + sy * sx * cz; o[8] = sy * cx
        o[1] = cx * sz; o[5] = cx * cz; o[9] = -sx
        o[2] = -sy * cz + cy * sx * sz; o[6] = sy * sz + cy * sx * cz; o[10] = cy * cx
        o[12] = tx - (o[0] * jH[0] + o[4] * jH[1] + o[8] * jH[2])
        o[13] = ty - (o[1] * jH[0] + o[5] * jH[1] + o[9] * jH[2])
        o[14] = tz - (o[2] * jH[0] + o[6] * jH[1] + o[10] * jH[2])
        o[3] = 0f; o[7] = 0f; o[11] = 0f; o[15] = 1f
        joint(m, 9, -0.706f, 1.465f, 0.065f, jS)
        val lx = jS[0]; val ly = jS[1]; val lz = jS[2]
        ik(m, false, tx, ty, tz, true)
        mul(rot, carryMat, grip)
        System.arraycopy(rot, 0, grip, 0, 16)
        if (carryL > 0.01f) {
            var gx = o[0] * lx + o[4] * ly + o[8] * lz + o[12]
            var gy = o[1] * lx + o[5] * ly + o[9] * lz + o[13]
            var gz = o[2] * lx + o[6] * ly + o[10] * lz + o[14]
            // Sol kol yetişmiyorsa el kundağın üstünde geriye kayar; dirsek aşağıda kalır
            joint(m, 7, -0.212f, 1.465f, 0.065f, jP)
            var n = 0
            while (n++ < 9 && (gx - jP[0]) * (gx - jP[0]) + (gy - jP[1]) * (gy - jP[1]) + (gz - jP[2]) * (gz - jP[2]) > 0.216f) { gx += grip[8] * 0.025f; gy += grip[9] * 0.025f; gz += grip[10] * 0.025f }
            val hx = lx + (gx - lx) * carryL
            val hy = ly + (gy - ly) * carryL
            val hz = lz + (gz - lz) * carryL
            val part = carryL < 0.99f
            if (part) {
                // El silahtan ayrılırken bileğin dönüşü de yumuşakça bırakılır
                System.arraycopy(m, 84, arm0, 0, 36)
                ik(m, true, hx, hy, hz, false, ELBOW)
                System.arraycopy(m, 108, hand1, 0, 12)
                System.arraycopy(arm0, 0, m, 84, 36)
            }
            ik(m, true, hx, hy, hz, true, ELBOW)
            if (part) for (i in 0..11) m[108 + i] = m[108 + i] * carryL + hand1[i] * (1f - carryL)
        }
    }

    /** El hedefe (göğse göre) gider. */
    private fun reach(m: FloatArray, left: Boolean) {
        val r = if (left) reachL else reachR
        val k = r[3]
        if (k <= 0.001f) return
        joint(m, 3, 0f, 1.32f, -0.007f, jC)
        joint(m, if (left) 9 else 13, if (left) -0.706f else 0.706f, 1.465f, 0.065f, jH)
        ik(m, left, jH[0] + (jC[0] + r[0] - jH[0]) * k, jH[1] + (jC[1] + r[1] - jH[1]) * k, jH[2] + (jC[2] + r[2] - jH[2]) * k, false, k)
    }

    /** Sürücünün elleri direksiyonla döner: (py, pz) direksiyonun ortası, (ay, az) ekseni, a radyan (askerin kendi ekseninde); up: ellerin simitte yukarı kayması (saat 10 ile 2). */
    fun steer(m: FloatArray, a: Float, py: Float, pz: Float, ay: Float, az: Float, up: Float) {
        steerHand(m, true, a - up, py, pz, ay, az)
        steerHand(m, false, a + up, py, pz, ay, az)
    }

    private fun steerHand(m: FloatArray, left: Boolean, a: Float, py: Float, pz: Float, ay: Float, az: Float) {
        val c = kotlin.math.cos(a)
        val s = kotlin.math.sin(a)
        val t = 1f - c
        val o = rim
        o.fill(0f)
        o[0] = c; o[4] = -s * az; o[8] = s * ay
        o[1] = s * az; o[5] = c + t * ay * ay; o[9] = t * ay * az
        o[2] = -s * ay; o[6] = t * ay * az; o[10] = c + t * az * az
        o[12] = -(o[4] * py + o[8] * pz)
        o[13] = py - (o[5] * py + o[9] * pz)
        o[14] = pz - (o[6] * py + o[10] * pz)
        o[15] = 1f
        joint(m, if (left) 9 else 13, if (left) -0.706f else 0.706f, 1.465f, 0.065f, jP)
        val x = jP[0]; val y = jP[1]; val z = jP[2]
        ik(m, left, o[0] * x + o[4] * y + o[8] * z + o[12], o[1] * x + o[5] * y + o[9] * z + o[13], o[2] * x + o[6] * y + o[10] * z + o[14], true, 0.6f, o)
    }
    private val rim = FloatArray(16)

    /** Kendi gözünden bakarken baş ve boyun görünmez: boynun dibinde toplanır. */
    fun headless(m: FloatArray) {
        joint(m, 4, 0f, 1.50f, 0.02f, jP)
        for (j in 4..5) for (r in 0..2) { val q = j * 12 + r * 4; m[q] = 0f; m[q + 1] = 0f; m[q + 2] = 0f; m[q + 3] = jP[r] }
    }

    /** İki kemikli kol: bilek hedefe gider, dirsek kendi yanında (biraz aşağıda) kalır. keep: el, silahla (by) birlikte döner. */
    fun ik(m: FloatArray, left: Boolean, gx: Float, gy: Float, gz: Float, keep: Boolean, k: Float = 1f, by: FloatArray = carryMat) {
        val s = if (left) 7 else 11
        val sg = if (left) -1f else 1f
        if (keep) System.arraycopy(m, (s + 2) * 12, hand, 0, 12)
        joint(m, s, sg * 0.212f, 1.465f, 0.065f, jS)
        joint(m, s + 1, sg * 0.463f, 1.465f, 0.073f, jE)
        joint(m, s + 2, sg * 0.706f, 1.465f, 0.065f, jH)
        val a = dist(jS, jE)
        val b = dist(jE, jH)
        var tx = gx - jS[0]
        var ty = gy - jS[1]
        var tz = gz - jS[2]
        val l = kotlin.math.sqrt(tx * tx + ty * ty + tz * tz).coerceAtLeast(1e-4f)
        val d = l.coerceIn(kotlin.math.abs(a - b) + 0.02f, a + b - 0.004f)
        tx /= l; ty /= l; tz /= l
        // Dirseğin baktığı yan: şimdiki yeri, elin yolu uzadıkça aşağı ve dışa
        var nx = jE[0] - jS[0] + sg * 0.10f * k
        var ny = jE[1] - jS[1] - 0.22f * k
        var nz = jE[2] - jS[2]
        val on = nx * tx + ny * ty + nz * tz
        nx -= on * tx; ny -= on * ty; nz -= on * tz
        val nl = kotlin.math.sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-4f)
        val x = (a * a - b * b + d * d) / (2f * d)
        val h = kotlin.math.sqrt((a * a - x * x).coerceAtLeast(0f)) / nl
        val ex = tx * x + nx * h
        val ey = ty * x + ny * h
        val ez = tz * x + nz * h
        swing(jE[0] - jS[0], jE[1] - jS[1], jE[2] - jS[2], ex, ey, ez, jS)
        for (j in s..s + 2) turn(m, j, rot)
        joint(m, s + 1, sg * 0.463f, 1.465f, 0.073f, jE)
        joint(m, s + 2, sg * 0.706f, 1.465f, 0.065f, jH)
        swing(jH[0] - jE[0], jH[1] - jE[1], jH[2] - jE[2], jS[0] + tx * d - jE[0], jS[1] + ty * d - jE[1], jS[2] + tz * d - jE[2], jE)
        turn(m, s + 1, rot)
        turn(m, s + 2, rot)
        if (keep) {
            System.arraycopy(hand, 0, m, (s + 2) * 12, 12)
            turn(m, s + 2, by)
            joint(m, s + 2, sg * 0.706f, 1.465f, 0.065f, jH)
            m[(s + 2) * 12 + 3] += jS[0] + tx * d - jH[0]
            m[(s + 2) * 12 + 7] += jS[1] + ty * d - jH[1]
            m[(s + 2) * 12 + 11] += jS[2] + tz * d - jH[2]
        }
    }

    /** Bir kemiğin son duruştaki matrisi (sütun öncelikli 4x4): sırttaki silahlar gövdeyle birlikte gider. */
    fun boneMat(j: Int, out: FloatArray) {
        val q = j * 12
        for (r in 0..2) for (c in 0..3) out[c * 4 + r] = blend[q + r * 4 + c]
        out[3] = 0f; out[7] = 0f; out[11] = 0f; out[15] = 1f
    }

    private fun dist(a: FloatArray, b: FloatArray): Float {
        val x = a[0] - b[0]
        val y = a[1] - b[1]
        val z = a[2] - b[2]
        return kotlin.math.sqrt(x * x + y * y + z * z)
    }

    /** Pompa kundağını ya da kurma kolunu çeken el: silahın boyunca geriye kayma (metre). */
    var slideL = 0f
    var slideR = 0f
    /** Elin silah üstünde tuttuğu yer (silahın kendi eksenlerinde x, y, z ve ağırlık): kurma kolu. */
    val grabL = FloatArray(4)
    val grabR = FloatArray(4)
    private fun grab(m: FloatArray, left: Boolean) {
        val g = if (left) grabL else grabR
        val k = g[3]
        if (k <= 0.001f) return
        joint(m, if (left) 9 else 13, if (left) -0.706f else 0.706f, 1.465f, 0.065f, jH)
        val x = grip[0] * g[0] + grip[4] * g[1] + grip[8] * g[2] + grip[12]
        val y = grip[1] * g[0] + grip[5] * g[1] + grip[9] * g[2] + grip[13]
        val z = grip[2] * g[0] + grip[6] * g[1] + grip[10] * g[2] + grip[14]
        // Hedefe bilek değil avuç gider: önce uzanır, sonra kalan fark kadar düzeltir
        val sg = if (left) -1f else 1f
        joint(m, if (left) 9 else 13, sg * 0.805f, 1.424f, 0.054f, jP)
        val tx = jP[0] + (x - jP[0]) * k; val ty = jP[1] + (y - jP[1]) * k; val tz = jP[2] + (z - jP[2]) * k
        for (i in 0..2) {
            joint(m, if (left) 9 else 13, sg * 0.805f, 1.424f, 0.054f, jP)
            joint(m, if (left) 9 else 13, sg * 0.706f, 1.465f, 0.065f, jH)
            ik(m, left, jH[0] + tx - jP[0], jH[1] + ty - jP[1], jH[2] + tz - jP[2], false, if (i == 0) 0.3f * k else 0f)
        }
    }
    private val jP = FloatArray(3)
    private val still = FloatArray(16).also { for (i in 0..3) it[i * 5] = 1f }
    private fun slide(m: FloatArray, left: Boolean, d: Float) {
        joint(m, if (left) 9 else 13, if (left) -0.706f else 0.706f, 1.465f, 0.065f, jH)
        ik(m, left, jH[0] + grip[8] * d, jH[1] + grip[9] * d, jH[2] + grip[10] * d, true, 0.2f, still)
    }

    /** Son hazırlanan kemikler. */
    val pose get() = blend

    /** Fizikle yığılan bedenin kemikleri: sırttaki silahlar da bunlara göre çizilir. */
    fun load(m: FloatArray): FloatArray { System.arraycopy(m, 0, blend, 0, blend.size); return blend }

    /** Dışarıdan bakılan askerin el ve gövde ayarlarını kapatır. */
    fun relax() { aimA = 0f; carryK = 0f; reachL[3] = 0f; reachR[3] = 0f; nod = 0f; act = null; bendE = 0f; bendD = 0f; bendY = 0f; slideL = 0f; slideR = 0f; grabL[3] = 0f; grabR[3] = 0f }

    /** Başın geriye yatması (radyan; ilaç içerken). */
    var nod = 0f

    /** Bir noktanın son duruştaki yeri (kemik j, dinlenme konumu). */
    fun point(j: Int, x: Float, y: Float, z: Float, o: FloatArray) = joint(blend, j, x, y, z, o)

    /** (px,py,pz) çevresinde, tepeyi flinch yönüne deviren dönüş. */
    private fun tip(a: Float, px: Float, py: Float, pz: Float, o: FloatArray) {
        // Eksen = yukarı × yön
        val ax = flinchZ
        val az = -flinchX
        val c = kotlin.math.cos(a)
        val s = kotlin.math.sin(a)
        val d = 1f - c
        o[0] = c + ax * ax * d; o[4] = -az * s; o[8] = ax * az * d
        o[1] = az * s; o[5] = c; o[9] = -ax * s
        o[2] = ax * az * d; o[6] = ax * s; o[10] = c + az * az * d
        o[12] = px - (o[0] * px + o[4] * py + o[8] * pz)
        o[13] = py - (o[1] * px + o[5] * py + o[9] * pz)
        o[14] = pz - (o[2] * px + o[6] * py + o[10] * pz)
        o[3] = 0f; o[7] = 0f; o[11] = 0f; o[15] = 1f
    }

    private fun turn(m: FloatArray, j: Int, r: FloatArray) {
        val o = j * 12
        for (k in 0 until 4) {
            val x = m[o + k]
            val y = m[o + 4 + k]
            val z = m[o + 8 + k]
            val w = if (k == 3) 1f else 0f
            m[o + k] = r[0] * x + r[4] * y + r[8] * z + r[12] * w
            m[o + 4 + k] = r[1] * x + r[5] * y + r[9] * z + r[13] * w
            m[o + 8 + k] = r[2] * x + r[6] * y + r[10] * z + r[14] * w
        }
    }

    private fun turnLegs(m: FloatArray) {
        // Kemikler: 0 kalça, 1 bel, 14.. bacaklar. Eksen kalçanın ortasından geçer.
        val px = m[1] * 0.95f + m[3]
        val pz = m[9] * 0.95f + m[11]
        for (j in 0 until nb) {
            val a = if (j == 0 || j >= 14) legYaw else if (j == 1) legYaw * 0.5f else continue
            val c = kotlin.math.cos(a)
            val s = kotlin.math.sin(a)
            val o = j * 12
            m[o + 3] -= px
            m[o + 11] -= pz
            for (k in 0 until 4) {
                val x = m[o + k]
                val z = m[o + 8 + k]
                m[o + k] = c * x - s * z
                m[o + 8 + k] = s * x + c * z
            }
            m[o + 3] += px
            m[o + 11] += pz
        }
    }

    /** Belirli zamandaki kemik matrislerini (iki kare arası) hazırlar. */
    private fun pose(c: Clip, t: Float, loop: Boolean): FloatArray {
        var f = t * c.fps
        if (loop) {
            f %= c.frames.toFloat()
            if (f < 0f) f += c.frames
        } else {
            f = f.coerceIn(0f, (c.frames - 1).toFloat())
        }
        val f0 = f.toInt().coerceIn(0, c.frames - 1)
        val f1 = if (loop) (f0 + 1) % c.frames else (f0 + 1).coerceAtMost(c.frames - 1)
        val k = f - f0
        val o0 = f0 * nb * 12
        val o1 = f1 * nb * 12
        for (i in 0 until nb * 12) blend[i] = c.mats[o0 + i] * (1f - k) + c.mats[o1 + i] * k
        return blend
    }

    /** Kemik matrisleri (kemik başına 3 satır x 4): geçiş ve bacak dönüşü uygulanmış. Askerler ekran kartında bununla eğilir. */
    fun bones(c: Clip, t: Float, loop: Boolean): FloatArray {
        val m = pose(c, t, loop)
        val fc = fadeClip
        if (fc != null && fadeK > 0f) {
            System.arraycopy(m, 0, blend2, 0, m.size)
            pose(fc, fadeT, true)
            for (i in m.indices) m[i] = m[i] * fadeK + blend2[i] * (1f - fadeK)
        }
        if (legYaw != 0f) turnLegs(m)
        if (bendE != 0f || bendD != 0f || bendY != 0f) bend(m, bendE, bendD, bendY, bendHead, bendLook)
        if (aimA != 0f) aimUp(m)
        if (carryK > 0.001f) carry(m)
        if (slideL > 0.001f) slide(m, true, slideL)
        if (slideR > 0.001f) slide(m, false, slideR)
        grab(m, true)
        grab(m, false)
        if (reachL[3] > 0f || reachR[3] > 0f) { reach(m, true); reach(m, false) }
        act?.move(m)
        if (nod != 0f) tipHead(m, nod)
        if (flinchA != 0f) flinch(m)
        if (reachL[3] > 0f || reachR[3] > 0f) {
            joint(m, 9, -0.775f, 1.445f, 0.05f, palmL)
            joint(m, 13, 0.775f, 1.445f, 0.05f, palmR)
        }
        return m
    }

    /** Eğilmiş köşeleri 10'luk biçimde yazar: konum, normal, renk, malzeme. */
    fun skin(c: Clip, t: Float, loop: Boolean, out: FloatArray, leftArmOff: FloatArray? = null) {
        val m = bones(c, t, loop)
        if (leftArmOff != null) {
            // Kol modelinde sol taraf kemiklerin ilk yarısıdır: önkol, el ve parmaklar bütün olarak kayar
            for (j in 0 until (nb - 3) / 2) {
                m[j * 12 + 3] += leftArmOff[0]
                m[j * 12 + 7] += leftArmOff[1]
                m[j * 12 + 11] += leftArmOff[2]
            }
        }
        var o = 0
        for (v in 0 until nv) {
            val b = v * 17
            val px = base[b]; val py = base[b + 1]; val pz = base[b + 2]
            val nx = base[b + 3]; val ny = base[b + 4]; val nz = base[b + 5]
            var rx = 0f; var ry = 0f; var rz = 0f
            var qx = 0f; var qy = 0f; var qz = 0f
            for (k in 0 until 4) {
                val w = base[b + 13 + k]
                if (w <= 0f) continue
                val j = base[b + 9 + k].toInt() * 12
                rx += w * (m[j] * px + m[j + 1] * py + m[j + 2] * pz + m[j + 3])
                ry += w * (m[j + 4] * px + m[j + 5] * py + m[j + 6] * pz + m[j + 7])
                rz += w * (m[j + 8] * px + m[j + 9] * py + m[j + 10] * pz + m[j + 11])
                qx += w * (m[j] * nx + m[j + 1] * ny + m[j + 2] * nz)
                qy += w * (m[j + 4] * nx + m[j + 5] * ny + m[j + 6] * nz)
                qz += w * (m[j + 8] * nx + m[j + 9] * ny + m[j + 10] * nz)
            }
            out[o] = rx; out[o + 1] = ry; out[o + 2] = rz
            out[o + 3] = qx; out[o + 4] = qy; out[o + 5] = qz
            out[o + 6] = base[b + 6]; out[o + 7] = base[b + 7]; out[o + 8] = base[b + 8]
            out[o + 9] = 0f
            o += 10
        }
    }

    /** Kol modelinin silah parçaları (son üç kemik): 0 şarjör, 1 sürgü (silah uzayında), 2 silahın eldeki hareketi (avuç uzayında). */
    fun gunPart(c: Clip, t: Float, k: Int, out: FloatArray) {
        val m = pose(c, t, false)
        val o = (nb - 3 + k) * 12
        for (r in 0 until 3) for (col in 0 until 4) out[col * 4 + r] = m[o + r * 4 + col]
        out[3] = 0f; out[7] = 0f; out[11] = 0f; out[15] = 1f
    }

    /** Silahın eldeki duruşu (4x4, sütun öncelikli, OpenGL Matrix biçiminde). */
    fun gun(c: Clip, t: Float, loop: Boolean, out: FloatArray) {
        var f = t * c.fps
        f = if (loop) ((f % c.frames) + c.frames) % c.frames else f.coerceIn(0f, (c.frames - 1).toFloat())
        val f0 = f.toInt().coerceIn(0, c.frames - 1)
        val f1 = if (loop) (f0 + 1) % c.frames else (f0 + 1).coerceAtMost(c.frames - 1)
        val k = f - f0
        for (r in 0 until 3) for (col in 0 until 4) {
            val a = c.gun[f0 * 12 + r * 4 + col]
            val b = c.gun[f1 * 12 + r * 4 + col]
            out[col * 4 + r] = a * (1f - k) + b * k
        }
        out[3] = 0f; out[7] = 0f; out[11] = 0f; out[15] = 1f
    }
}

object ModelLoader {

    private fun read(ctx: Context, path: String): ByteBuffer {
        val bytes = ctx.assets.open(path).use { it.readBytes() }
        return ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
    }

    /**
     * Haritaların görüntüsü (araclar/build_map2.py; city = ilk harita, city2 = büyük harita): bölgelere ayrılmış, köşesi 24 bayt parçalar.
     * Her parça okunur okunmaz ekran kartına verilir; bellekte birikmez.
     */
    fun loadCity(ctx: Context, file: String, up: (CityPart) -> Unit): List<CityPart> {
        java.io.DataInputStream(java.io.BufferedInputStream(ctx.assets.open("models/$file.bin"), 1 shl 16)).use { s ->
            fun i32() = Integer.reverseBytes(s.readInt())
            fun f32() = java.lang.Float.intBitsToFloat(i32())
            fun direct(n: Int): ByteBuffer {
                val a = ByteArray(n)
                s.readFully(a)
                val b = ByteBuffer.allocateDirect(n).order(ByteOrder.nativeOrder())
                b.put(a)
                b.position(0)
                return b
            }
            // CTY4: her parçanın kendi başlangıç noktası vardır; kopyalar yalnız yerini ve asıl parçanın numarasını taşır
            val far = i32() == 0x34595443
            val n = i32()
            val out = ArrayList<CityPart>(n)
            repeat(n) {
                val name = ByteArray(i32())
                s.readFully(name)
                val flag = i32()
                val bounds = FloatArray(6) { f32() }
                val ox = if (far) f32() else 0f
                val oz = if (far) f32() else 0f
                val twin = if (far) i32() else -1
                if (twin >= 0) {
                    val a = out[twin]
                    out.add(CityPart(a.tex, flag, null, a.count, null, bounds, ox, oz).also { it.twin = a; up(it) })
                } else {
                    val nv = i32()
                    val ni = i32()
                    val v = direct(nv * 24)
                    val x = direct((ni + ni % 2) * 2)
                    out.add(CityPart(String(name), flag, v, ni, x, bounds, ox, oz).also { up(it); it.data = null; it.index = null })
                }
            }
            return out
        }
    }

    fun loadMdl(ctx: Context, name: String): TexModel {
        val bb = read(ctx, "models/$name.mdl")
        val magic = ByteArray(4)
        bb.get(magic)
        val n = bb.int
        val parts = ArrayList<TexModel.Part>()
        var minZ = Float.MAX_VALUE
        var maxZ = -Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        repeat(n) {
            val mat = bb.int
            val count = bb.int
            val lod = if (magic[3] == '2'.code.toByte()) { val a = bb.int; val b = bb.int; val c = bb.int; intArrayOf(0, a, a + b, a + b + c) } else null
            val fb = ByteBuffer.allocateDirect(count * 8 * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
            for (i in 0 until count) {
                for (k in 0 until 8) {
                    val v = bb.float
                    fb.put(v)
                    if (k == 2) { minZ = minOf(minZ, v); maxZ = maxOf(maxZ, v) }
                    if (k == 1) { minY = minOf(minY, v); maxY = maxOf(maxY, v) }
                }
            }
            fb.position(0)
            val index = lod?.let {
                val ib = ByteBuffer.allocateDirect(it[3] * 2).order(ByteOrder.nativeOrder()).asShortBuffer()
                for (i in 0 until it[3]) ib.put(bb.short)
                ib.position(0)
                ib
            }
            parts.add(TexModel.Part(mat, fb, count, index, lod))
        }
        val bmp = ctx.assets.open("models/$name.jpg").use { BitmapFactory.decodeStream(it) }
        return TexModel(parts, bmp).also {
            it.length = maxZ - minZ
            it.minY = minY
            it.maxY = maxY
        }
    }

    fun loadSkn(ctx: Context, name: String): SkinModel {
        val bb = read(ctx, "models/$name.skn")
        val magic = ByteArray(4)
        bb.get(magic)
        val nv = bb.int
        val nb = bb.int
        val ni = bb.int
        val nc = bb.int
        // SKN2 (dokulu asker): köşede ek u v, başlıkta yakın/orta/uzak indeks sayıları
        val tex = magic[3] >= '2'.code.toByte()
        val lod = if (tex) { val a = bb.int; val b = bb.int; bb.int; intArrayOf(0, a, a + b, ni) } else intArrayOf(0, ni)
        // SKN3: her uzaklıkta 12 öbek (araclar/asker_giysi.py OB): kask, yelek ve çanta seviyeye göre çizilir
        val groups = if (magic[3] == '3'.code.toByte()) IntArray(37).also { for (i in 0 until 36) it[i + 1] = it[i] + bb.int } else null
        val base = FloatArray(nv * if (tex) 19 else 17)
        for (i in base.indices) base[i] = bb.float
        val idx = ShortArray(ni)
        for (i in 0 until ni) idx[i] = bb.short
        val clips = HashMap<String, SkinModel.Clip>()
        repeat(nc) {
            val len = bb.int
            val nameBytes = ByteArray(len)
            bb.get(nameBytes)
            val frames = bb.int
            val fps = bb.float
            val mats = FloatArray(frames * nb * 12)
            for (i in mats.indices) mats[i] = bb.float
            val gun = FloatArray(frames * 12)
            for (i in gun.indices) gun[i] = bb.float
            clips[String(nameBytes)] = SkinModel.Clip(frames, fps, mats, gun)
        }
        return SkinModel(nv, nb, base, idx, clips, lod, groups)
    }
}
