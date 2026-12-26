package com.kafecatisma.app

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Merminin değdiği gerçek yüzey. Oyunun çarpışması kaba kutularla yapılır; mermi izi ise çizilen modelin üstüne
 * oturmalıdır (arabanın camı, varilin yuvarlağı). Bunun için çizilen üçgenlerin bir kopyası tutulur.
 */
class HitMesh(private val pos: ShortArray, private val scale: Float, private val idx: ShortArray, val tex: String, val flag: Int, private val gx: Float = 0f, private val gz: Float = 0f) {
    /** 32'şer üçgenlik öbeklerin kutuları: ışın önce bunlara denenir. */
    private val n = (idx.size / 3 + G - 1) / G
    private val bb = FloatArray(n * 6)
    val box = floatArrayOf(1e9f, 1e9f, 1e9f, -1e9f, -1e9f, -1e9f)
    var tri = 0
        private set
    var bu = 0f
        private set
    var bv = 0f
        private set
    val normal = FloatArray(3)

    init {
        for (g in 0 until n) for (a in 0..2) {
            var lo = 1e9f
            var hi = -1e9f
            for (i in g * G * 3 until min(idx.size, (g + 1) * G * 3)) {
                val v = p(i, a)
                lo = min(lo, v)
                hi = max(hi, v)
            }
            bb[g * 6 + a] = lo - 0.003f
            bb[g * 6 + a + 3] = hi + 0.003f
            box[a] = min(box[a], lo - 0.003f)
            box[a + 3] = max(box[a + 3], hi + 0.003f)
        }
    }

    private fun p(i: Int, a: Int) = pos[(idx[i].toInt() and 0xFFFF) * 3 + a] * scale + (if (a == 0) gx else if (a == 2) gz else 0f)
    /** Aynı biçim başka yerde: köşeler paylaşılır. */
    fun at(x: Float, z: Float) = HitMesh(pos, scale, idx, tex, flag, x, z)

    /** t0..t1 arasında değdiği en yakın üçgenin uzaklığı; yoksa -1. */
    fun ray(ox: Float, oy: Float, oz: Float, dx: Float, dy: Float, dz: Float, t0: Float, t1: Float): Float {
        if (!cross(box, 0, ox, oy, oz, dx, dy, dz, t0, t1)) return -1f
        var best = t1
        var found = false
        for (g in 0 until n) {
            if (!cross(bb, g * 6, ox, oy, oz, dx, dy, dz, t0, best)) continue
            var i = g * G * 3
            val end = min(idx.size, i + G * 3)
            while (i < end) {
                val ax = p(i, 0); val ay = p(i, 1); val az = p(i, 2)
                val ex = p(i + 1, 0) - ax; val ey = p(i + 1, 1) - ay; val ez = p(i + 1, 2) - az
                val fx = p(i + 2, 0) - ax; val fy = p(i + 2, 1) - ay; val fz = p(i + 2, 2) - az
                val hx = dy * fz - dz * fy; val hy = dz * fx - dx * fz; val hz = dx * fy - dy * fx
                val det = ex * hx + ey * hy + ez * hz
                if (abs(det) > 1e-10f) {
                    val inv = 1f / det
                    val sx = ox - ax; val sy = oy - ay; val sz = oz - az
                    val u = (sx * hx + sy * hy + sz * hz) * inv
                    if (u >= -0.001f && u <= 1.001f) {
                        val qx = sy * ez - sz * ey; val qy = sz * ex - sx * ez; val qz = sx * ey - sy * ex
                        val v = (dx * qx + dy * qy + dz * qz) * inv
                        if (v >= -0.001f && u + v <= 1.001f) {
                            val t = (fx * qx + fy * qy + fz * qz) * inv
                            if (t > t0 && t < best) {
                                best = t
                                found = true
                                tri = i / 3
                                bu = u
                                bv = v
                                normal[0] = ey * fz - ez * fy; normal[1] = ez * fx - ex * fz; normal[2] = ex * fy - ey * fx
                            }
                        }
                    }
                }
                i += 3
            }
        }
        if (!found) return -1f
        var l = sqrt(normal[0] * normal[0] + normal[1] * normal[1] + normal[2] * normal[2])
        if (l < 1e-12f) return -1f
        // Yüzey hep atıcıya bakar
        if (normal[0] * dx + normal[1] * dy + normal[2] * dz > 0f) l = -l
        for (a in 0..2) normal[a] /= l
        return best
    }

    private fun cross(b: FloatArray, o: Int, ox: Float, oy: Float, oz: Float, dx: Float, dy: Float, dz: Float, t0: Float, t1: Float): Boolean {
        var lo = t0
        var hi = t1
        for (a in 0..2) {
            val s = if (a == 0) ox else if (a == 1) oy else oz
            val d = if (a == 0) dx else if (a == 1) dy else dz
            if (abs(d) < 1e-7f) {
                if (s < b[o + a] || s > b[o + a + 3]) return false
            } else {
                val p = (b[o + a] - s) / d
                val q = (b[o + a + 3] - s) / d
                lo = max(lo, min(p, q))
                hi = min(hi, max(p, q))
                if (lo > hi) return false
            }
        }
        return true
    }

    companion object {
        private const val G = 32

        /** Harita parçası (köşesi 24 bayt, konum 1/200 m). */
        fun of(c: CityPart): HitMesh {
            val d = (c.data as ByteBuffer).duplicate().order(ByteOrder.nativeOrder())
            val x = (c.index as ByteBuffer).duplicate().order(ByteOrder.nativeOrder())
            val nv = d.capacity() / 24
            val pos = ShortArray(nv * 3) { d.getShort(it / 3 * 24 + it % 3 * 2) }
            return HitMesh(pos, 0.005f, ShortArray(c.count) { x.getShort(it * 2) }, c.tex, c.flag, c.ox, c.oz)
        }

        /** Araç modelinin yakın hâli; köşe başına 8 sayı. */
        fun of(p: TexModel.Part): HitMesh? {
            val ib = p.index ?: return null
            val end = p.lod!![1]
            val nv = p.data.capacity() / 8
            return HitMesh(ShortArray(nv * 3) { (p.data.get(it / 3 * 8 + it % 3) * 4000f).toInt().toShort() }, 1f / 4000f, ShortArray(end) { ib.get(it) }, "arac", 0)
        }
    }
}

/** Mermi izini gerçek yüzeye oturtur ve yüzeyin türünü bulur. */
class Surfaces(private val cars: Array<TexModel>) {
    companion object {
        const val STONE = 0
        const val METAL = 1
        const val WOOD = 2
        const val GLASS = 3
        private val METALS = setOf("container_side", "rusty_metal_02", "corrugated_iron_02", "factory_wall", "box_profile_metal_sheet")
        private val WOODS = setOf("worn_planks")
        /** Yarım kenar (metre): taş, sac, tahta, cam. */
        private val HALF = floatArrayOf(0.075f, 0.058f, 0.075f, 0.17f)
        const val QUAD = 36

        /** İzin dörtgeni: köşe başına konum 3, doku 2, belirginlik 1. */
        fun quad(i: Impact, out: FloatArray, at: Int) {
            val h = HALF[i.kind] * i.size * (if (i.item) 0.6f else 1f)
            // Yüzeye yatık iki eksen; tahtada damar yatay kalır, ötekiler rastgele döner
            var ax = i.nz
            var ay = 0f
            var az = -i.nx
            var l = sqrt(ax * ax + az * az)
            if (l < 0.2f) { ax = 1f - i.nx * i.nx; ay = -i.nx * i.ny; az = -i.nx * i.nz; l = sqrt(ax * ax + ay * ay + az * az) }
            ax /= l; ay /= l; az /= l
            val bx = i.ny * az - i.nz * ay
            val by = i.nz * ax - i.nx * az
            val bz = i.nx * ay - i.ny * ax
            val r = if (i.kind == WOOD) (i.roll - 3.14f) * 0.03f else i.roll
            val c = cos(r) * h
            val s = sin(r) * h
            val k = (i.life / 3f).coerceIn(0f, 1f)
            val u0 = (i.kind and 1) * 0.5f + 0.004f
            val v0 = (i.kind shr 1) * 0.5f + 0.004f
            for (q in 0 until 6) {
                val p = if (q == 0 || q == 3 || q == 5) -1f else 1f
                val w = if (q == 0 || q == 1 || q == 3) -1f else 1f
                val e = p * c - w * s
                val f = p * s + w * c
                val o = at + q * 6
                out[o] = i.x + i.nx * 0.006f + ax * e + bx * f
                out[o + 1] = i.y + i.ny * 0.006f + ay * e + by * f
                out[o + 2] = i.z + i.nz * 0.006f + az * e + bz * f
                out[o + 3] = u0 + (p * 0.5f + 0.5f) * 0.492f
                out[o + 4] = v0 + (0.5f - w * 0.5f) * 0.492f
                out[o + 5] = k
            }
        }
        /** Araçtaki iz araçla birlikte gider. */
        fun follow(i: Impact, a: Arac) {
            val c = cos(Math.PI.toFloat() - a.yaw)
            val s = sin(Math.PI.toFloat() - a.yaw)
            i.x = a.x + i.at[0] * c + i.at[2] * s; i.y = a.y + i.at[1]; i.z = a.z - i.at[0] * s + i.at[2] * c
            i.nx = i.at[3] * c + i.at[5] * s; i.ny = i.at[4]; i.nz = -i.at[3] * s + i.at[5] * c
        }
        fun wants(flag: Int) = flag == 0 || flag == 2 || flag == 10 || flag == 20 || flag == 23 || flag == 24
    }
    private val carMesh = cars.map { m -> m.parts.map { HitMesh.of(it) } }
    val city = ArrayList<HitMesh>()

    private fun kindOf(tex: String) = when (tex) { in METALS -> METAL; in WOODS -> WOOD; else -> STONE }

    /** false: mermi eşyanın boşluğundan geçmiş, iz bırakma. boxTex: düz kutuların doku adları (Mat.T_* sırası). */
    fun settle(i: Impact, w: World, boxTex: Array<String>): Boolean {
        val ox = i.x - i.dx * i.t
        val oy = i.y - i.dy * i.t
        val oz = i.z - i.dz * i.t
        var best = i.t + if (i.ghost) 1.6f else 0.02f
        val from = max(0.02f, i.t - 0.35f)
        var hit = false
        for (m in city) {
            // İzin çevresine değmeyen parçalar hemen geçilir
            val q = m.box
            if (i.x < q[0] - 2f || i.x > q[3] + 2f || i.z < q[2] - 2f || i.z > q[5] + 2f) continue
            val t = m.ray(ox, oy, oz, i.dx, i.dy, i.dz, from, best)
            if (t < 0f) continue
            best = t
            hit = true
            i.nx = m.normal[0]; i.ny = m.normal[1]; i.nz = m.normal[2]
            i.kind = if (m.flag == 2) GLASS else kindOf(m.tex)
            i.item = m.tex == "esya" || m.tex == "esya2"
        }
        for (p in w.props) {
            if (abs(p.x - i.x) > 4.5f || abs(p.z - i.z) > 4.5f) continue
            val t = onCar(i, p.model, p.x, 0f, p.z, Math.toRadians(p.yaw.toDouble()).toFloat(), from, best)
            if (t < 0f) continue
            best = t
            hit = true
        }
        if (hit) {
            i.x = ox + i.dx * best
            i.y = oy + i.dy * best
            i.z = oz + i.dz * best
            return true
        }
        if (i.ghost) return false
        i.kind = when (i.mat) {
            Mat.WOOD -> WOOD
            Mat.METAL -> METAL
            Mat.GLASS, Mat.SCREEN, Mat.LAMP -> GLASS
            else -> kindOf(boxTex.getOrNull(i.mat.toInt() - 20) ?: "")
        }
        return true
    }

    /** Merminin geldiği ışının araç modeline değdiği uzaklık (yoksa -1); iz varsa yönünü ve türünü yazar. a: modelin dönüşü. */
    private fun onCar(i: Impact, model: Int, px: Float, py: Float, pz: Float, a: Float, from: Float, most: Float): Float {
        val c = cos(a)
        val s = sin(a)
        val oy = i.y - i.dy * i.t - py
        val rx = i.x - i.dx * i.t - px
        val rz = i.z - i.dz * i.t - pz
        val list = carMesh[model]
        var best = -1f
        for (k in list.indices) {
            val m = list[k] ?: continue
            val role = cars[model].parts[k].mat / 10
            // Işın aracın kendi eksenine çevrilir
            val t = m.ray(rx * c - rz * s, oy, rx * s + rz * c, i.dx * c - i.dz * s, i.dy, i.dx * s + i.dz * c, from, if (best > 0f) best else most)
            if (t < 0f) continue
            best = t
            val nx = m.normal[0]
            val nz = m.normal[2]
            i.nx = nx * c + nz * s; i.ny = m.normal[1]; i.nz = -nx * s + nz * c
            i.item = false
            i.kind = if (model > 3) (if (role == 2) GLASS else if (role == 7) STONE else METAL)
                else if (oy + i.dy * t > cars[model].maxY * 0.65f && i.ny < 0.86f && glass(cars[model], k, m)) GLASS else METAL
        }
        return best
    }

    /** Sürülebilen araçtaki iz: gerçek saca oturur, aracın ekseninde saklanır. */
    fun settleCar(i: Impact, a: Arac): Boolean {
        val turn = Math.PI.toFloat() - a.yaw
        val t = onCar(i, if (a.kind > 4) a.kind - 1 else a.kind, a.x, a.y, a.z, turn, max(0.02f, i.t - 0.5f), i.t + 1.4f)
        if (t < 0f) return false
        val c = cos(turn)
        val s = sin(turn)
        val x = i.x + i.dx * (t - i.t) - a.x
        val z = i.z + i.dz * (t - i.t) - a.z
        i.at[0] = x * c - z * s; i.at[1] = i.y + i.dy * (t - i.t) - a.y; i.at[2] = x * s + z * c
        i.at[3] = i.nx * c - i.nz * s; i.at[4] = i.ny; i.at[5] = i.nx * s + i.nz * c
        follow(i, a)
        return true
    }

    /** Araç dokusunda renksiz ve koyu yer: cam (siyah kapılar için yalnız pencere hizasının üstünde sorulur). */
    private fun glass(m: TexModel, part: Int, h: HitMesh): Boolean {
        val p = m.parts[part]
        val ib = p.index!!
        val w = 1f - h.bu - h.bv
        fun at(k: Int) = p.data.get((ib.get(h.tri * 3).toInt() and 0xFFFF) * 8 + k) * w +
            p.data.get((ib.get(h.tri * 3 + 1).toInt() and 0xFFFF) * 8 + k) * h.bu + p.data.get((ib.get(h.tri * 3 + 2).toInt() and 0xFFFF) * 8 + k) * h.bv
        val x = (at(6) * m.bitmap.width).toInt().coerceIn(0, m.bitmap.width - 1)
        val y = (at(7) * m.bitmap.height).toInt().coerceIn(0, m.bitmap.height - 1)
        val c = m.bitmap.getPixel(x, y)
        val r = c shr 16 and 255
        val g = c shr 8 and 255
        val b = c and 255
        return max(r, max(g, b)) < 125 && max(r, max(g, b)) - min(r, min(g, b)) < 26
    }
}
