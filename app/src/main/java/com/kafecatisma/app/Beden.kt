package com.kafecatisma.app

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Vurulan askerin fizikle yığılması: 14 eklem noktası, boyu değişmeyen kemikler, eklem sınırları, sönen kas gücü, yer ve duvar.
 * Noktalar askerin öldüğü yere göredir (dünya eksenleri, model ölçüsü: 1 birim = 0,96 m). Son yaşadığı duruştan kesintisiz başlar.
 */
class Beden(private val world: World, val bx: Float, val by: Float, val bz: Float, private val bag: Float) {
    private val p = FloatArray(N * 3)
    private val q = FloatArray(N * 3)
    private val r0 = FloatArray(22 * 9)
    private val len = FloatArray(LINK.size / 2)
    private val lo = FloatArray(LIM.size / 4)
    private val hi = FloatArray(LIM.size / 4)
    private val keepL = FloatArray(KEEP.size / 3)
    private val keepT = FloatArray(KEEP.size / 3)
    private val rad = FloatArray(N)
    private val gy = FloatArray(N)
    private val pf0 = FloatArray(9)
    private val cf0 = FloatArray(9)
    private val pf = FloatArray(9)
    private val cf = FloatArray(9)
    private val neck = FloatArray(3)
    private var acc = 0f
    private var still = 0f
    /** Düşeli geçen süre ve yerde kımıldamadan yatıyor mu. */
    var t = 0f
        private set
    var rest = false
        private set
    /** Altında biriken kanın büyümesi (saniye). */
    var pool = 0f

    /** Kemik matrisleri (kemik başına 3 satır x 4). */
    val mats = FloatArray(22 * 12)

    /** Gövdenin dünyadaki yeri. */
    val x get() = bx + p[WA * 3] * S
    val y get() = by + p[WA * 3 + 1] * S
    val z get() = bz + p[WA * 3 + 2] * S
    fun px(i: Int) = bx + p[i * 3] * S
    fun py(i: Int) = by + p[i * 3 + 1] * S
    fun pz(i: Int) = bz + p[i * 3 + 2] * S

    /**
     * m: son duruş (model uzayı), yaw: modelin dönüşü. (vx,vz): koşu hızı, (dx,dz): darbenin yönü, force: hızı (m/sn), up: yukarı itme,
     * part: 1 bacak, 2 gövde, 3 kafa; tone: kasların çözülme süresi (kafadan vurulan bir anda yığılır).
     */
    fun start(m: FloatArray, yaw: Float, vx: Float, vz: Float, dx: Float, dz: Float, force: Float, up: Float, part: Int, tone: Float) {
        val c = cos(yaw); val s = sin(yaw)
        for (j in 0 until 22) for (k in 0..2) {
            val a = m[j * 12 + k]; val e = m[j * 12 + 8 + k]
            r0[j * 9 + k] = c * a - s * e
            r0[j * 9 + 3 + k] = m[j * 12 + 4 + k]
            r0[j * 9 + 6 + k] = s * a + c * e
        }
        for (i in 0 until N) {
            val j = JO[i] * 12
            val a = m[j] * RP[i * 3] + m[j + 1] * RP[i * 3 + 1] + m[j + 2] * RP[i * 3 + 2] + m[j + 3]
            val b = m[j + 4] * RP[i * 3] + m[j + 5] * RP[i * 3 + 1] + m[j + 6] * RP[i * 3 + 2] + m[j + 7]
            val e = m[j + 8] * RP[i * 3] + m[j + 9] * RP[i * 3 + 1] + m[j + 10] * RP[i * 3 + 2] + m[j + 11]
            p[i * 3] = c * a - s * e; p[i * 3 + 1] = b; p[i * 3 + 2] = s * a + c * e
        }
        val side = Random.nextFloat() * 2f - 1f
        for (i in 0 until N) {
            var w = 0.35f
            when (part) {
                3 -> if (i == HD) w = 2.2f else if (i == SL || i == SR) w = 0.8f
                1 -> if (i == KL) w = 1.3f else if (i == AL) w = 1f else if (i == HL) w = 0.5f
                else -> if (i == SL) w = 1.2f + 0.5f * side else if (i == SR) w = 1.2f - 0.5f * side else if (i == WA) w = 1f else if (i == HD) w = 0.7f
            }
            q[i * 3] = p[i * 3] - (vx + dx * force * w) / S * H
            q[i * 3 + 1] = p[i * 3 + 1] - up * (0.6f + 0.4f * w) / S * H
            q[i * 3 + 2] = p[i * 3 + 2] - (vz + dz * force * w) / S * H
        }
        for (k in len.indices) len[k] = gap(LINK[k * 2], LINK[k * 2 + 1])
        for (k in lo.indices) { val l = gap(LIM[k * 4].toInt(), LIM[k * 4 + 1].toInt()); lo[k] = min(LIM[k * 4 + 2], l); hi[k] = max(LIM[k * 4 + 3], l) }
        for (k in keepL.indices) { keepL[k] = gap(KEEP[k * 3].toInt(), KEEP[k * 3 + 1].toInt()); keepT[k] = tone * KEEP[k * 3 + 2] * (if (k < 2) 0.5f + 0.8f * Random.nextFloat() else 1f) }
        frames()
        System.arraycopy(pf, 0, pf0, 0, 9)
        System.arraycopy(cf, 0, cf0, 0, 9)
        radii()
        build()
    }

    private fun gap(a: Int, b: Int): Float {
        val x = p[b * 3] - p[a * 3]; val y = p[b * 3 + 1] - p[a * 3 + 1]; val z = p[b * 3 + 2] - p[a * 3 + 2]
        return sqrt(x * x + y * y + z * z)
    }

    /** Leğen ve göğsün eksenleri (satır öncelikli 3x3; sütunlar sağ, yukarı, arka). */
    private fun frames() {
        for (k in 0..2) { v[k] = p[HR * 3 + k] - p[HL * 3 + k]; u[k] = p[WA * 3 + k] - (p[HL * 3 + k] + p[HR * 3 + k]) * 0.5f }
        axes(pf)
        for (k in 0..2) { v[k] = p[SR * 3 + k] - p[SL * 3 + k]; u[k] = (p[SL * 3 + k] + p[SR * 3 + k]) * 0.5f - p[WA * 3 + k] }
        axes(cf)
    }
    private val v = FloatArray(3)
    private val u = FloatArray(3)
    private fun axes(o: FloatArray) {
        val l = 1f / max(1e-6f, sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]))
        val ax = v[0] * l; val ay = v[1] * l; val az = v[2] * l
        var cx = ay * u[2] - az * u[1]; var cy = az * u[0] - ax * u[2]; var cz = ax * u[1] - ay * u[0]
        val m = 1f / max(1e-6f, sqrt(cx * cx + cy * cy + cz * cz))
        cx *= m; cy *= m; cz *= m
        o[0] = ax; o[3] = ay; o[6] = az
        o[2] = cx; o[5] = cy; o[8] = cz
        o[1] = cy * az - cz * ay; o[4] = cz * ax - cx * az; o[7] = cx * ay - cy * ax
    }

    /** Çanta ve yelek: yere bakan yana göre gövdenin kalınlığı. */
    private fun radii() {
        for (i in 0 until N) {
            val b = if (i < 2) pf[5] else cf[5]
            rad[i] = RAD[i] + if (i < 5) max(0f, -b) * bag + max(0f, b) * 0.06f else 0f
        }
    }

    /** others: yakında yatan öbür bedenler (iç içe girmesin). */
    fun update(dt: Float, others: List<Beden>) {
        pool += dt
        if (rest) return
        acc = min(acc + dt, H * 4f)
        var moved = false
        while (acc >= H && !rest) { acc -= H; step(others); moved = true }
        if (moved) build()
    }

    private fun step(others: List<Beden>) {
        t += H
        var down = 0
        for (i in 0 until 6) if (p[i * 3 + 1] - gy[i] < rad[i] + 0.03f) down++
        val damp = if (down == 0) 0.99f else if (down < 3) 0.955f else 0.90f
        var fast = 0f
        for (i in 0 until N) {
            val o = i * 3
            var x = (p[o] - q[o]) * damp; var y = (p[o + 1] - q[o + 1]) * damp; var z = (p[o + 2] - q[o + 2]) * damp
            val l = sqrt(x * x + y * y + z * z)
            if (l > 6f * H) { val k = 6f * H / l; x *= k; y *= k; z *= k }
            q[o] = p[o]; q[o + 1] = p[o + 1]; q[o + 2] = p[o + 2]
            p[o] += x; p[o + 1] += y - 9.8f * H * H; p[o + 2] += z
            walls(i)
        }
        for (b in others) if (b !== this) push(b)
        for (it in 0 until 10) solve()
        for (i in 0 until N * 3) fast = max(fast, abs(p[i] - q[i]))
        still = if (fast < 0.12f * H && down > 0) still + H else 0f
        if (still > 0.3f || t > 5f) rest = true
    }

    /** Duvara giren nokta yatayda geri alınır; altındaki zeminin yüksekliği bulunur. */
    private fun walls(i: Int) {
        val o = i * 3
        val y = by + p[o + 1] * S
        for (a in 0..2 step 2) {
            val x = bx + (if (a == 0) p[o] else q[o]) * S
            val z = bz + (if (a == 0) q[o + 2] else p[o + 2]) * S
            if (inside(x, y, z)) p[o + a] = q[o + a]
        }
        gy[i] = (world.groundAt(px(i), pz(i), 0.02f, y - 0.30f) - by) / S
    }

    private fun inside(x: Float, y: Float, z: Float): Boolean {
        if (x < 0.1f || z < 0.1f || x > world.W - 0.1f || z > world.D - 0.1f) return true
        for (b in world.near(x, z)) if (x > b.x0 - 0.06f && x < b.x1 + 0.06f && z > b.z0 - 0.06f && z < b.z1 + 0.06f && y > b.y0 && y < b.y1 - 0.15f) return true
        return false
    }

    private fun push(b: Beden) {
        if (abs(b.x - x) > 2f || abs(b.z - z) > 2f) return
        for (i in 0 until 6) for (j in 0 until 6) {
            val x = px(i) - b.px(j); val y = py(i) - b.py(j); val z = pz(i) - b.pz(j)
            val d = sqrt(x * x + y * y + z * z)
            if (d > 0.28f || d < 1e-4f) continue
            val k = (0.28f - d) / d * 0.35f
            p[i * 3] += x * k; p[i * 3 + 1] += y * k; p[i * 3 + 2] += z * k
        }
    }

    /** i noktası o'dan arkaya (z ekseni f'nin üçüncü sütunu) en çok mx oranında gidebilir. */
    private fun back(i: Int, o: Int, f: FloatArray, mx: Float) {
        val x = p[i * 3] - p[o * 3]; val y = p[i * 3 + 1] - p[o * 3 + 1]; val z = p[i * 3 + 2] - p[o * 3 + 2]
        val e = x * f[2] + y * f[5] + z * f[8] - mx * sqrt(x * x + y * y + z * z)
        if (e <= 0f) return
        for (k in 0..2) { p[i * 3 + k] -= f[2 + k * 3] * e * 0.5f; p[o * 3 + k] += f[2 + k * 3] * e * 0.25f }
    }

    private fun pull(a: Int, b: Int, l: Float, k: Float) {
        val x = p[b * 3] - p[a * 3]; val y = p[b * 3 + 1] - p[a * 3 + 1]; val z = p[b * 3 + 2] - p[a * 3 + 2]
        val n = max(1e-5f, sqrt(x * x + y * y + z * z))
        val e = (n - l) / n * k
        p[a * 3] += x * e; p[a * 3 + 1] += y * e; p[a * 3 + 2] += z * e
        p[b * 3] -= x * e; p[b * 3 + 1] -= y * e; p[b * 3 + 2] -= z * e
    }

    /** Diz yalnız öne kırılır: bilek uyluğun önüne geçemez. */
    private fun knee(h: Int, k: Int, a: Int) {
        val tx = p[k * 3] - p[h * 3]; val ty = p[k * 3 + 1] - p[h * 3 + 1]; val tz = p[k * 3 + 2] - p[h * 3 + 2]
        var x = pf[3] * tz - pf[6] * ty; var y = pf[6] * tx - pf[0] * tz; var z = pf[0] * ty - pf[3] * tx
        val l = 1f / max(1e-5f, sqrt(x * x + y * y + z * z))
        x *= l; y *= l; z *= l
        if (x * pf[2] + y * pf[5] + z * pf[8] > 0f && abs(tx * pf[1] + ty * pf[4] + tz * pf[7]) > abs(tx * pf[2] + ty * pf[5] + tz * pf[8])) { x = -x; y = -y; z = -z }
        val e = (p[a * 3] - p[k * 3]) * x + (p[a * 3 + 1] - p[k * 3 + 1]) * y + (p[a * 3 + 2] - p[k * 3 + 2]) * z
        if (e <= 0f) return
        p[a * 3] -= x * e * 0.6f; p[a * 3 + 1] -= y * e * 0.6f; p[a * 3 + 2] -= z * e * 0.6f
        p[k * 3] += x * e * 0.3f; p[k * 3 + 1] += y * e * 0.3f; p[k * 3 + 2] += z * e * 0.3f
    }

    private fun solve() {
        frames()
        back(KL, HL, pf, 0.30f); back(KR, HR, pf, 0.30f)
        back(SL, WA, pf, 0.38f); back(SR, WA, pf, 0.38f)
        back(HD, SL, cf, 0.55f); back(HD, SR, cf, 0.55f)
        for (k in len.indices) pull(LINK[k * 2], LINK[k * 2 + 1], len[k], 0.5f)
        for (k in lo.indices) {
            val a = LIM[k * 4].toInt(); val b = LIM[k * 4 + 1].toInt()
            val n = gap(a, b)
            if (n < lo[k]) pull(a, b, lo[k], 0.4f) else if (n > hi[k]) pull(a, b, hi[k], 0.4f)
        }
        for (k in keepL.indices) if (t < keepT[k]) pull(KEEP[k * 3].toInt(), KEEP[k * 3 + 1].toInt(), keepL[k], 0.15f * (1f - t / keepT[k]))
        knee(HL, KL, AL); knee(HR, KR, AR)
        frames()
        radii()
        for (i in 0 until N) {
            val o = i * 3
            val g = gy[i] + rad[i]
            if (p[o + 1] >= g) continue
            p[o + 1] = g
            q[o] += (p[o] - q[o]) * 0.06f; q[o + 2] += (p[o + 2] - q[o + 2]) * 0.06f
            if (q[o + 1] > g) q[o + 1] = g + (q[o + 1] - g) * 0.2f
        }
    }

    // ---- Noktalardan kemik matrisleri ----

    private val rp = FloatArray(9)
    private val rc = FloatArray(9)
    private val sw = FloatArray(9)
    private val ra = FloatArray(9)
    private val rb = FloatArray(9)
    private val rj = FloatArray(9)
    private val w1 = FloatArray(9)
    private val at = FloatArray(3)
    private val da = FloatArray(3)
    private val db = FloatArray(3)

    private fun mul(o: FloatArray, a: FloatArray, b: FloatArray, bo: Int = 0) {
        for (r in 0..2) for (c in 0..2) w1[r * 3 + c] = a[r * 3] * b[bo + c] + a[r * 3 + 1] * b[bo + 3 + c] + a[r * 3 + 2] * b[bo + 6 + c]
        System.arraycopy(w1, 0, o, 0, 9)
    }
    /** o = a * b' */
    private fun mulT(o: FloatArray, a: FloatArray, b: FloatArray) {
        for (r in 0..2) for (c in 0..2) o[r * 3 + c] = a[r * 3] * b[c * 3] + a[r * 3 + 1] * b[c * 3 + 1] + a[r * 3 + 2] * b[c * 3 + 2]
    }
    /** da yönünü db yönüne çeviren dönüş (sw). */
    private fun swing() {
        val la = 1f / max(1e-6f, sqrt(da[0] * da[0] + da[1] * da[1] + da[2] * da[2]))
        val lb = 1f / max(1e-6f, sqrt(db[0] * db[0] + db[1] * db[1] + db[2] * db[2]))
        val x = (da[1] * db[2] - da[2] * db[1]) * la * lb
        val y = (da[2] * db[0] - da[0] * db[2]) * la * lb
        val z = (da[0] * db[1] - da[1] * db[0]) * la * lb
        val k = 1f / max(0.02f, 1f + (da[0] * db[0] + da[1] * db[1] + da[2] * db[2]) * la * lb)
        sw[0] = 1f - (y * y + z * z) * k; sw[1] = -z + x * y * k; sw[2] = y + x * z * k
        sw[3] = z + x * y * k; sw[4] = 1f - (x * x + z * z) * k; sw[5] = -x + y * z * k
        sw[6] = -y + x * z * k; sw[7] = x + y * z * k; sw[8] = 1f - (x * x + y * y) * k
    }
    /** j kemiği: dönüşü r, eklemi (x,y,z)'de. */
    private fun put(j: Int, r: FloatArray, x: Float, y: Float, z: Float) {
        val o = j * 12
        for (k in 0..2) {
            for (c in 0..2) mats[o + k * 4 + c] = r[k * 3 + c]
            mats[o + k * 4 + 3] = (if (k == 0) x else if (k == 1) y else z) - (r[k * 3] * REST[j * 3] + r[k * 3 + 1] * REST[j * 3 + 1] + r[k * 3 + 2] * REST[j * 3 + 2])
        }
    }
    /** c ekleminin, j kemiğiyle taşınan yeri. */
    private fun joint(j: Int, c: Int) {
        val o = j * 12
        for (k in 0..2) at[k] = mats[o + k * 4] * REST[c * 3] + mats[o + k * 4 + 1] * REST[c * 3 + 1] + mats[o + k * 4 + 2] * REST[c * 3 + 2] + mats[o + k * 4 + 3]
    }
    /** base ile taşınan a kemiğini (a'dan b'ye) pa->pb yönüne çevirir: o, base'in yerine geçen dönüştür. */
    private fun limb(o: FloatArray, base: FloatArray, a: Int, b: Int, pa: Int, pb: Int) {
        mul(rj, base, r0, a * 9)
        for (k in 0..2) {
            da[k] = rj[k * 3] * (REST[b * 3] - REST[a * 3]) + rj[k * 3 + 1] * (REST[b * 3 + 1] - REST[a * 3 + 1]) + rj[k * 3 + 2] * (REST[b * 3 + 2] - REST[a * 3 + 2])
            db[k] = p[pb * 3 + k] - p[pa * 3 + k]
        }
        swing()
        mul(o, sw, base)
        mul(rj, o, r0, a * 9)
        put(a, rj, p[pa * 3], p[pa * 3 + 1], p[pa * 3 + 2])
    }
    /** Dönüşün sütunlarını birim boya getirir (karıştırılmış duruşlar için). */
    private fun unit(m: FloatArray) {
        for (c in 0..2) { val l = 1f / max(1e-6f, sqrt(m[c] * m[c] + m[c + 3] * m[c + 3] + m[c + 6] * m[c + 6])); m[c] *= l; m[c + 3] *= l; m[c + 6] *= l }
    }

    private fun build() {
        frames()
        mulT(rp, pf, pf0)
        mulT(rc, cf, cf0)
        mul(rj, rp, r0, 0)
        for (k in 0..2) at[k] = (p[HL * 3 + k] + p[HR * 3 + k]) * 0.5f + rj[k * 3 + 1] * (REST[1] - REST[14 * 3 + 1]) + rj[k * 3 + 2] * (REST[2] - REST[14 * 3 + 2])
        put(0, rj, at[0], at[1], at[2])
        joint(0, 1)
        mul(rj, rp, r0, 9)
        mul(ra, rc, r0, 9)
        for (i in 0..8) rj[i] = (rj[i] + ra[i]) * 0.5f
        put(1, rj, at[0], at[1], at[2])
        mul(rj, rc, r0, 18)
        put(2, rj, p[WA * 3], p[WA * 3 + 1], p[WA * 3 + 2])
        joint(2, 3); mul(rj, rc, r0, 27); put(3, rj, at[0], at[1], at[2])
        // Boyun ve baş
        joint(3, 4)
        for (k in 0..2) db[k] = p[HD * 3 + k] - at[k]
        if (t == 0f) for (k in 0..2) neck[k] = cf[k] * db[0] + cf[3 + k] * db[1] + cf[6 + k] * db[2]
        for (k in 0..2) da[k] = cf[k * 3] * neck[0] + cf[k * 3 + 1] * neck[1] + cf[k * 3 + 2] * neck[2]
        swing()
        mul(ra, sw, rc)
        mul(rj, ra, r0, 36); put(4, rj, at[0], at[1], at[2])
        joint(4, 5); mul(rj, ra, r0, 45); put(5, rj, at[0], at[1], at[2])
        var k = min(1f, t / 0.45f)
        k = k * k * (3f - 2f * k)
        for (s in 0..1) {
            val j = 6 + s * 4
            val ps = SL + s; val pe = EL + s * 2; val pw = WL + s * 2
            joint(3, j); mul(rj, rc, r0, j * 9); put(j, rj, at[0], at[1], at[2])
            limb(ra, rc, j + 1, j + 2, ps, pe)
            limb(rb, ra, j + 2, j + 3, pe, pw)
            for (i in 0..8) rj[i] = r0[(j + 3) * 9 + i] * (1f - k) + r0[(j + 2) * 9 + i] * k
            mul(rj, rb, rj); unit(rj)
            put(j + 3, rj, p[pw * 3], p[pw * 3 + 1], p[pw * 3 + 2])
        }
        for (s in 0..1) {
            val j = 14 + s * 4
            val ph = HL + s; val pk = KL + s * 2; val pa = AL + s * 2
            limb(ra, rp, j, j + 1, ph, pk)
            limb(rb, ra, j + 1, j + 2, pk, pa)
            // Ayak gevşer: parmak ucu uzar
            val o = (j + 1) * 9
            for (r in 0..2) {
                val y = r0[o + r * 3 + 1]; val z = r0[o + r * 3 + 2]
                rj[r * 3] = r0[(j + 2) * 9 + r * 3] * (1f - k) + r0[o + r * 3] * k
                rj[r * 3 + 1] = r0[(j + 2) * 9 + r * 3 + 1] * (1f - k) + (y * 0.8253f - z * 0.5646f) * k
                rj[r * 3 + 2] = r0[(j + 2) * 9 + r * 3 + 2] * (1f - k) + (y * 0.5646f + z * 0.8253f) * k
            }
            mul(rj, rb, rj); unit(rj)
            // Yere giren burun yana ya da yukarı kıvrılır
            val c = (j + 2) * 3
            for (r in 0..2) da[r] = rj[r * 3] * (REST[c + 3] - REST[c]) + rj[r * 3 + 1] * (REST[c + 4] - REST[c + 1]) + rj[r * 3 + 2] * (REST[c + 5] - REST[c + 2] - 0.08f)
            val low = gy[pa] + 0.03f
            if (p[pa * 3 + 1] + da[1] < low) {
                val l = sqrt(da[0] * da[0] + da[1] * da[1] + da[2] * da[2])
                val dy = (low - p[pa * 3 + 1]).coerceIn(-l * 0.98f, l * 0.98f)
                val h = sqrt(l * l - dy * dy)
                var x = da[0]; var z = da[2]
                var n = sqrt(x * x + z * z)
                if (n < 0.02f) { x = -pf[2]; z = -pf[8]; n = max(1e-4f, sqrt(x * x + z * z)) }
                db[0] = x / n * h; db[1] = dy; db[2] = z / n * h
                swing()
                mul(rj, sw, rj)
            }
            put(j + 2, rj, p[pa * 3], p[pa * 3 + 1], p[pa * 3 + 2])
            joint(j + 2, j + 3)
            put(j + 3, rj, at[0], at[1], at[2])
        }
    }

    companion object {
        const val S = 0.96f
        private const val H = 1f / 60f
        private const val N = 14
        const val HL = 0
        const val HR = 1
        const val WA = 2
        const val SL = 3
        const val SR = 4
        const val HD = 5
        private const val EL = 6
        private const val WL = 7
        private const val ER = 8
        private const val WR = 9
        private const val KL = 10
        private const val AL = 11
        private const val KR = 12
        private const val AR = 13
        /** Eklemlerin dinlenme yerleri (araclar/olum_klipleri.py REST). */
        private val REST = floatArrayOf(
            0f, 0.959f, 0.043f, 0f, 1.082f, 0.007f, 0f, 1.187f, -0.004f, 0f, 1.32f, -0.007f, 0f, 1.53f, 0.041f, 0f, 1.609f, 0.017f,
            -0.031f, 1.505f, -0.033f, -0.212f, 1.465f, 0.065f, -0.463f, 1.465f, 0.073f, -0.706f, 1.465f, 0.065f,
            0.031f, 1.505f, -0.033f, 0.212f, 1.465f, 0.065f, 0.463f, 1.465f, 0.073f, 0.706f, 1.465f, 0.065f,
            -0.114f, 0.981f, 0.036f, -0.114f, 0.552f, 0.036f, -0.114f, 0.096f, 0.088f, -0.114f, 0.025f, -0.055f,
            0.114f, 0.981f, 0.036f, 0.114f, 0.552f, 0.036f, 0.114f, 0.096f, 0.088f, 0.114f, 0.025f, -0.055f
        )
        private val JO = intArrayOf(14, 18, 2, 7, 11, 5, 8, 9, 12, 13, 15, 16, 19, 20)
        private val RP = FloatArray(N * 3) { REST[JO[it / 3] * 3 + it % 3] }.also { it[HD * 3] = 0f; it[HD * 3 + 1] = 1.70f; it[HD * 3 + 2] = 0.01f }
        private val RAD = floatArrayOf(0.11f, 0.11f, 0.11f, 0.10f, 0.10f, 0.13f, 0.055f, 0.05f, 0.055f, 0.05f, 0.07f, 0.07f, 0.07f, 0.07f)
        private val LINK = intArrayOf(HL, HR, HL, WA, HR, WA, SL, SR, SL, WA, SR, WA, SL, HD, SR, HD, SL, EL, EL, WL, SR, ER, ER, WR, HL, KL, KL, AL, HR, KR, KR, AR)
        /** İki nokta arasındaki en kısa ve en uzun uzaklık. */
        private val LIM = arrayOf(
            l(HL, SL, 0.45f, 0.58f), l(HR, SR, 0.45f, 0.58f), l(HL, SR, 0.50f, 0.66f), l(HR, SL, 0.50f, 0.66f), l(HD, WA, 0.44f, 0.60f),
            l(HL, AL, 0.40f, 9f), l(HR, AR, 0.40f, 9f), l(SL, WL, 0.20f, 9f), l(SR, WR, 0.20f, 9f), l(KL, KR, 0.15f, 0.75f), l(AL, AR, 0.12f, 1f),
            l(WL, WA, 0.18f, 9f), l(WR, WA, 0.18f, 9f), l(EL, WA, 0.24f, 9f), l(ER, WA, 0.24f, 9f), l(WL, HD, 0.20f, 9f), l(WR, HD, 0.20f, 9f),
            l(KL, SL, 0.52f, 9f), l(KR, SR, 0.52f, 9f), l(KL, HR, 0.36f, 0.62f), l(KR, HL, 0.36f, 0.62f), l(KL, WA, 0.42f, 9f), l(KR, WA, 0.42f, 9f)
        ).flatMap { it.asList() }.toFloatArray()
        private fun l(a: Int, b: Int, lo: Float, hi: Float) = floatArrayOf(a.toFloat(), b.toFloat(), lo, hi)
        /** Kas gücü: bu aralıklar tone süresi boyunca korunmaya çalışılır (süre çarpanı). */
        private val KEEP = arrayOf(
            floatArrayOf(HL.toFloat(), AL.toFloat(), 1f), floatArrayOf(HR.toFloat(), AR.toFloat(), 1f),
            floatArrayOf(SL.toFloat(), WL.toFloat(), 1.5f), floatArrayOf(SR.toFloat(), WR.toFloat(), 1.5f), floatArrayOf(HD.toFloat(), WA.toFloat(), 0.7f),
            floatArrayOf(HL.toFloat(), SL.toFloat(), 1.2f), floatArrayOf(HR.toFloat(), SR.toFloat(), 1.2f),
            floatArrayOf(WL.toFloat(), WA.toFloat(), 1.2f), floatArrayOf(WR.toFloat(), WA.toFloat(), 1.2f)
        ).flatMap { it.asList() }.toFloatArray()
    }
}
