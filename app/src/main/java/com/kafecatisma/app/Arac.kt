package com.kafecatisma.app

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Sürülebilen araç: 0 sedan, 1 arazi aracı, 2 küçük araba, 3 minibüs, 4 motosiklet, 5 buggy, 6 askeri cip.
 * yaw oyuncularınkiyle aynıdır: ileri = (sin yaw, -cos yaw); modelin önü +z'dir.
 */
class Arac(val kind: Int, var x: Float, var z: Float, var yaw: Float) {
    val moto get() = kind == 4
    /** Savaş araçlarının boyası (Renderer.PAINT); 10 ve üstü: üstü açık cip. */
    var paint = 0
    var y = 0f
    var vy = 0f
    var vx = 0f
    var vz = 0f
    /** İleri hız (m/sn, geri giderken eksi) ve yana kayma. */
    @Volatile var speed = 0f
    var slip = 0f
    /** Ön tekerin açısı (radyan), tekerlerin dönüşü, gövdenin yatması ve burnunun inip kalkması. */
    var steer = 0f
    /** Direksiyonun (motosiklette gidonun) dönüşü, derece, sağ artı: tekerleri yumuşakça izler. */
    var turnA = 0f
    /** Hız ve devir ibreleri, 0..1. */
    var dial = 0f
    var dialR = 0f
    val open get() = paint >= 10
    var wheel = 0f
    var roll = 0f
    var rollV = 0f
    var tilt = 0f
    var tiltV = 0f
    /** Motor devri (0 rölanti .. 1), gaz ve kaçıncı vites. */
    var rpm = 0f
    var gas = 0f
    @Volatile var gear = 0
    private var shiftT = 0f
    @Volatile var driver: Fighter? = null
    /** Bu karede çarptığı hız (0: çarpmadı) ve lastiğin kayması (0..1). */
    var hit = 0f
    var skid = 0f
    // ---- Hasar ----
    val tough get() = TOUGH[kind]
    @Volatile var hp = TOUGH[kind]
    /** Sağlığın kalanı, 0..1. */
    val health get() = (hp / tough).coerceIn(0f, 1f)
    /** Patlamış, yanmış enkaz: binilmez. */
    @Volatile var wreck = false
    /** Enkazın alev alacağı süre (sn) ve patlamadan beri geçen zaman. */
    var burnT = 0f
    var deadT = 0f
    var fxT = 0f
    var hurtT = 0f
    /** Son vuran: patlarsa öldürme onundur. */
    var lastBy: Fighter? = null
    /** Lastikler: 0 sağ arka, 1 sol arka, 2 sağ ön, 3 sol ön (motosiklette 0 arka, 2 ön). Dayanıklılığı ve inmişliği (0 sağlam .. 1 yere yapışık). */
    val tyre = FloatArray(4) { TYRE }
    val flat = FloatArray(4)
    /** Patlamada yerinden fırlayan tekerler (bit). */
    @Volatile var lost = 0
    /** İnmiş lastik sayısı (motosiklette her biri iki sayılır). */
    val limp get() = if (moto) (flat[0] + flat[2]) * 2f else flat[0] + flat[1] + flat[2] + flat[3]
    private var wob = 0f

    /** i numaralı tekerin ortası: ileri ve sağa uzaklık. */
    fun ahead(i: Int) = if (i >= 2) FRONT[kind] else REAR[kind]
    fun aside(i: Int) = if (moto) 0f else if (i % 2 == 0) TRACK[kind] else -TRACK[kind]
    fun rad(i: Int) = if (kind == 5) (if (i >= 2) 0.33f else 0.36f) else WHEEL[kind]

    /** Lastiğe mermi: patladıysa true. */
    fun hitTyre(i: Int, dmg: Float): Boolean {
        if (tyre[i] <= 0f) return false
        tyre[i] -= dmg
        return tyre[i] <= 0f
    }

    /** Patlayan lastik yarım saniyede iner. */
    fun deflate(dt: Float) { for (i in 0..3) if (tyre[i] <= 0f && flat[i] < 1f) flat[i] = min(1f, flat[i] + dt * 2.4f) }

    /** Işının (birim yön) değdiği teker (hitWheel) ve uzaklığı; yoksa -1. */
    var hitWheel = -1
    fun tyreRay(ox: Float, oy: Float, oz: Float, dx: Float, dy: Float, dz: Float): Float {
        val px = -(ox - x) * fz + (oz - z) * fx
        val pz = (ox - x) * fx + (oz - z) * fz
        val qx = -dx * fz + dz * fx
        val qz = dx * fx + dz * fz
        var best = -1f
        hitWheel = -1
        val w = if (moto) 0.075f else 0.13f
        for (i in 0..3) {
            if (moto && i % 2 == 1 || lost shr i and 1 == 1) continue
            val r = rad(i)
            val cx = aside(i)
            val cz = ahead(i)
            val t = slab(px, oy - y, pz, qx, dy, qz, cx - w, 0f, cz - r, cx + w, r * 2f, cz + r)
            if (t <= 0f || best > 0f && t >= best) continue
            // Köşeler tekerin dışında kalır
            val hy = oy - y + dy * (t + 0.05f) - r
            val hz = pz + qz * (t + 0.05f) - cz
            if (hy * hy + hz * hz > r * r) continue
            best = t
            hitWheel = i
        }
        return best
    }

    /** Dururken yolu kapatan kutular. */
    private val boxes = ArrayList<Box>()
    var parked = false
        private set

    val len get() = LEN[kind]
    val half get() = HALF[kind]
    val fx get() = sin(yaw)
    val fz get() = -cos(yaw)

    /** Dönük gövdeyi küçük kutularla kaplar; üstüne çıkılabilir, mermi durdurur. */
    fun park(w: World, on: Boolean) {
        if (parked == on) return
        parked = on
        if (!on) { for (b in boxes) w.put(b, false); boxes.clear(); return }
        val s = if (moto) 0.16f else 0.36f
        val nl = max(2, Math.round((len - 2 * s) / (s * 1.7f)))
        val nw = if (moto) 0 else 2
        for (i in 0..nl) for (j in 0..nw) {
            val a = -(len / 2 - s) + (len - 2 * s) * i / nl
            val b = if (nw == 0) 0f else -(half - s) + 2 * (half - s) * j / nw
            val px = x + fx * a - fz * b
            val pz = z + fz * a + fx * b
            val low = Box(px - s, y + (if (moto) 0.1f else 0.24f), pz - s, px + s, y + BODY[kind], pz + s, 0, Mat.PLAIN)
            boxes.add(low)
            // Kabin: önden bir buçuk metre kaput, arkada bagaj
            if (!moto && a > -len / 2 + CAB[kind] && a < len / 2 - HOOD[kind]) boxes.add(Box(px - s, y + BODY[kind], pz - s, px + s, y + ROOF[kind], pz + s, 0, Mat.PLAIN))
        }
        for (b in boxes) { b.car = this; w.put(b, true) }
    }

    /** Gövdenin çemberleri bu duruşta bir şeye değiyor mu? */
    private fun stuck(w: World, px: Float, pz: Float, a: Float): Boolean {
        val r = if (moto) 0.30f else half - 0.06f
        val sx = sin(a)
        val sz = -cos(a)
        val e = len / 2 - r
        val n = if (moto) 1 else 2
        for (i in -n..n) {
            val d = e * i / n
            val qx = px + sx * d
            val qz = pz + sz * d
            if (qx < 1f || qz < 1f || qx > w.W - 1f || qz > w.D - 1f) return true
            if (w.blocked(qx, qz, r, y + 0.05f, y + 1.25f)) return true
            // Denize girilmez
            if (w.isle) { val ex = qx - w.cx; val ez = qz - w.cz; if (sqrt(ex * ex + ez * ez) > w.shoreR(ex, ez) - 0.5f) return true }
        }
        return false
    }

    fun free(w: World) = !stuck(w, x, z, yaw)

    /** throttle: 1 gaz .. -1 fren/geri; wheelIn: -1 sol .. 1 sağ. */
    fun update(w: World, dt: Float, throttle: Float, wheelIn: Float, brakeHard: Boolean) {
        hit = 0f
        // İnik lastik: yavaşlar, o yana çeker, az tutunur, titrer. Motoru ölmek üzere olan araç da çekmez
        val bad = limp
        val lame = 1f / (1f + 0.34f * bad)
        val top = TOP[kind] * lame * (if (health < BURN) 0.8f else 1f)
        val pull0 = PULL[kind] * (0.35f + 0.65f * lame)
        var vf = vx * fx + vz * fz
        var vl = -vx * fz + vz * fx
        val old = vf
        gas = max(0f, throttle)
        var braking = brakeHard
        var acc = 0f
        if (throttle > 0.05f) {
            if (vf < -0.4f) { acc = BRAKE; braking = true }
            else acc = pull0 * throttle * (1f - (vf / (top * (0.35f + 0.65f * throttle))).coerceIn(0f, 1.2f).let { it * it }) * (if (shiftT > 0f) 0.35f else 1f)
        } else if (throttle < -0.05f) {
            if (vf > 0.6f) { acc = BRAKE * throttle; braking = true }
            else { gas = -throttle * 0.7f; acc = pull0 * 0.8f * throttle * (1f - (-vf / 8f).coerceIn(0f, 1f)) }
        }
        if (brakeHard) acc = -sign(vf) * BRAKE * 0.8f
        val was = vf
        vf += acc * dt
        if (brakeHard && was * vf < 0f) vf = 0f
        // Motor freni, yuvarlanma ve hava direnci
        val drag = (if (abs(throttle) < 0.05f) 2.4f else 0.12f) + 0.0022f * vf * vf + 0.35f * bad
        vf = if (abs(vf) < drag * dt) 0f else vf - sign(vf) * drag * dt
        // Direksiyon parmağı hemen izler; hız arttıkça yalnız biraz daha az kırılır
        val most = (if (moto) 0.66f else 0.64f) / (1f + Math.pow((abs(vf) / 13.0), 1.3).toFloat())
        steer += (wheelIn * most - steer) * min(1f, dt * (if (abs(wheelIn) < 0.05f) 14f else 10f))
        turnA += (steer * (if (moto) 28.6f else 150f) - turnA) * min(1f, dt * 8f)
        dial += (abs(vf) * 3.6f / 120f - dial) * min(1f, dt * 9f)
        dialR += (0.13f + 0.74f * rpm + 0.006f * sin(wob * 9f) - dialR) * min(1f, dt * 12f)
        wob += dt * (3f + abs(vf) * 0.9f)
        val pullTo = if (moto) (flat[0] + flat[2]) * 0.05f * sin(wob * 1.3f) else (flat[2] - flat[3]) * 0.045f + (flat[0] - flat[1]) * 0.022f + min(bad, 2f) * 0.012f * sin(wob * 2.1f)
        var turn = vf * tan(steer * (1f - 0.12f * min(bad, 3f)) + pullTo) / BASE[kind]
        val grip = (if (moto) 13f else 12f) * (1f - 0.13f * min(bad, 3f))
        val side = abs(vf * turn)
        var slide = 0f
        // Lastik tutunur, araç savrulmaz; yalnız el freniyle kıçını kaydırarak daha keskin döner
        if (side > grip) turn *= grip / side
        if (brakeHard && abs(vf) > 4f) { slide = min(1f, abs(steer) * 3f); turn *= 1f + 0.55f * slide }
        // Dönerken araç bir süre eski yönünde kaymayı sürdürür
        val na = yaw + turn * dt
        var room = !stuck(w, x, z, na)
        // Duvara sürtünürken de dönebilsin: gövde yana doğru birkaç santim itilir
        if (!room && turn != 0f) for (o in NUDGE) {
            val qx = x - fz * o
            val qz = z + fx * o
            if (stuck(w, qx, qz, na)) continue
            x = qx; z = qz; room = true
            break
        }
        if (room) yaw = wrap(na) else { vf *= max(0f, 1f - 5f * dt); if (abs(vf) > 5f) hit = max(hit, abs(vf) * 0.4f) }
        val gx = vx; val gz = vz
        vl = (-gx * fz + gz * fx) * exp(-dt * (if (brakeHard) 3f else 16f))
        slip = vl
        vx = fx * vf - fz * vl
        vz = fz * vf + fx * vl
        skid = max(((abs(vl) - 0.9f) / 3f).coerceIn(0f, 1f), if (brakeHard && abs(vf) > 5f || braking && abs(vf) > 12f) 0.7f else slide * 0.5f)
        if (gas > 0.8f && vf in 0f..3.5f && !moto) skid = max(skid, 0.3f)
        // Bir şeyin içinde kalmışsa ağır ağır çıkabilsin
        val trapped = stuck(w, x, z, yaw)
        if (trapped) { vx = vx.coerceIn(-2f, 2f); vz = vz.coerceIn(-2f, 2f); x += vx * dt; z += vz * dt }
        // Küçük adımlarla ilerler: duvarın içinden geçmez
        val go = sqrt(vx * vx + vz * vz) * dt
        val n = max(1, (go / 0.3f).toInt() + 1)
        if (!trapped) for (i in 0 until n) {
            val dx = vx * dt / n
            val dz = vz * dt / n
            if (!stuck(w, x + dx, z + dz, yaw)) { x += dx; z += dz; continue }
            val sp = sqrt(vx * vx + vz * vz)
            val okX = abs(vx) > 0.3f && !stuck(w, x + dx, z, yaw)
            val okZ = abs(vz) > 0.3f && !stuck(w, x, z + dz, yaw)
            if (okX && (!okZ || abs(vx) > abs(vz))) { hit = max(hit, abs(vz)); vz *= -0.12f; vx *= 0.90f }
            else if (okZ) { hit = max(hit, abs(vx)); vx *= -0.12f; vz *= 0.90f }
            else { hit = max(hit, sp); vx *= -0.22f; vz *= -0.22f }
            break
        }
        vf = vx * fx + vz * fz
        speed = vf
        // Zemin: kaldırıma çıkar, yüksekten düşer
        val g = w.groundAt(x, z, 0.5f, y + 0.1f)
        if (g > y) y += (g - y) * min(1f, dt * 14f)
        else { vy -= 12f * dt; y += vy * dt; if (y <= g) { if (vy < -3f) tiltV += 2f; y = g; vy = 0f } }
        wheel += vf * dt / WHEEL[kind]
        // Yaylanma: kalkışta burnu kalkar, frende iner; virajda dışa yatar (motor içe yatar)
        val pull = ((vf - old) / max(dt, 1e-3f)).coerceIn(-14f, 9f)
        val h = min(dt, 0.04f)
        if (moto) {
            // Enkaz yana devrilir
            val want = if (wreck) LIE else -atan(vf * turn / 9.8f).coerceIn(-0.75f, 0.75f)
            roll += (want - roll) * min(1f, dt * 7f)
            tiltV += ((-pull * 0.010f - tilt) * 90f - 9f * tiltV) * h
        } else {
            rollV += ((vf * turn * 0.0060f - roll) * 85f - 8f * rollV) * h
            roll += rollV * h
            tiltV += ((-pull * 0.0062f - tilt) * 80f - 7.5f * tiltV) * h
        }
        tilt = (tilt + tiltV * h).coerceIn(-0.12f, 0.12f)
        engine(dt, abs(vf), top)
    }

    /** Devir hızla yükselir, vites geçince düşer. */
    private fun engine(dt: Float, v: Float, top: Float) {
        val k = v / top
        if (shiftT > 0f) shiftT -= dt
        val g0 = gear
        while (gear < 4 && k > GEARS[gear + 1] * (0.8f + 0.2f * gas)) gear++
        while (gear > 0 && k < GEARS[gear] * 0.72f) gear--
        if (gear > g0) shiftT = 0.22f
        val hi = GEARS[gear + 1]
        val want = if (v < 0.5f) gas * 0.42f else (0.16f + 0.84f * k / hi).coerceIn(0f, 1f).let { if (gear == 0) max(it, gas * 0.42f) else it }
        rpm += (want * (if (shiftT > 0f) 0.82f else 1f) - rpm) * min(1f, dt * (if (want > rpm) 5.5f else 4f))
    }

    /** Sürücüsüz araç yavaşlayıp durur. */
    fun coast(w: World, dt: Float) {
        if (parked) return
        update(w, dt, 0f, 0f, true)
        gas = 0f
        if (abs(speed) < 0.15f && abs(slip) < 0.15f && vy == 0f && (!wreck || (if (moto) abs(roll - LIE) < 0.02f else abs(roll) < 0.012f && abs(rollV) < 0.1f))) { vx = 0f; vz = 0f; speed = 0f; steer *= 0.5f; tilt = 0f; tiltV = 0f; roll = if (wreck && moto) LIE else 0f; rollV = 0f; park(w, true) }
    }

    /** (px, pz) noktasının araca uzaklığı (gövdenin kenarından). */
    fun gap(px: Float, pz: Float): Float {
        val a = (px - x) * fx + (pz - z) * fz
        val b = -(px - x) * fz + (pz - z) * fx
        val p = max(0f, abs(a) - len / 2)
        val q = max(0f, abs(b) - half)
        return sqrt(p * p + q * q)
    }

    /** Son ışın camdan mı girdi? */
    var rayGlass = false

    /** Işının (birim yön) dönük gövdeye uzaklığı; değmiyorsa -1. Cam ya da açık yerden giriyorsa rayGlass doğru olur. */
    fun ray(ox: Float, oy: Float, oz: Float, dx: Float, dy: Float, dz: Float): Float {
        rayGlass = false
        val px = -(ox - x) * fz + (oz - z) * fx
        val pz = (ox - x) * fx + (oz - z) * fz
        val qx = -dx * fz + dz * fx
        val qz = dx * fx + dz * fz
        // Motosikletin yalnız motoru ve deposu mermi tutar, sürücü açıktadır
        if (moto) return slab(px, oy - y, pz, qx, dy, qz, -0.15f, 0.22f, -0.75f, 0.15f, 0.72f, 0.75f)
        val low = slab(px, oy - y, pz, qx, dy, qz, -half, 0.18f, -len / 2, half, BODY[kind], len / 2)
        val top = slab(px, oy - y, pz, qx, dy, qz, -half + 0.08f, BODY[kind], -len / 2 + CAB[kind], half - 0.08f, ROOF[kind], len / 2 - HOOD[kind])
        if (top > 0f && (low <= 0f || top < low)) { rayGlass = true; return top }
        return low
    }

    private fun slab(ox: Float, oy: Float, oz: Float, dx: Float, dy: Float, dz: Float, x0: Float, y0: Float, z0: Float, x1: Float, y1: Float, z1: Float): Float {
        var a = -1e9f
        var b = 1e9f
        fun cut(o: Float, d: Float, lo: Float, hi: Float): Boolean {
            if (abs(d) < 1e-6f) return o in lo..hi
            val p = (lo - o) / d
            val q = (hi - o) / d
            a = max(a, min(p, q)); b = min(b, max(p, q))
            return a <= b
        }
        return if (cut(ox, dx, x0, x1) && cut(oy, dy, y0, y1) && cut(oz, dz, z0, z1) && b > 0f) max(a, 0.01f) else -1f
    }

    private fun wrap(a: Float): Float { val t = (2 * PI).toFloat(); var v = a; while (v > PI) v -= t; while (v < -PI) v += t; return v }

    companion object {
        val NAMES = arrayOf("Sedan", "Arazi aracı", "Küçük araba", "Minibüs", "Motosiklet", "Buggy", "Askeri cip")
        val LEN = floatArrayOf(4.7f, 4.5f, 3.6f, 5.1f, 2.05f, 3.5f, 4.1f)
        val HALF = floatArrayOf(0.95f, 1.0f, 0.88f, 1.08f, 0.32f, 0.92f, 0.94f)
        val BODY = floatArrayOf(0.95f, 1.15f, 0.98f, 1.25f, 0.85f, 0.80f, 1.16f)
        val ROOF = floatArrayOf(1.46f, 1.95f, 1.6f, 3.1f, 1.0f, 1.72f, 1.98f)
        val HOOD = floatArrayOf(1.45f, 1.35f, 1.0f, 1.0f, 0f, 0.95f, 1.35f)
        val CAB = floatArrayOf(0.8f, 0.1f, 0.2f, 0.1f, 0f, 0.75f, 0.1f)
        /** Teker yarıçapı, dingil arası, en yüksek hız (m/sn), çekiş. */
        val WHEEL = floatArrayOf(0.367f, 0.446f, 0.307f, 0.37f, 0.315f, 0.36f, 0.385f)
        val BASE = floatArrayOf(2.8f, 2.72f, 2.43f, 3.16f, 1.43f, 2.35f, 2.38f)
        val TOP = floatArrayOf(24f, 21f, 20f, 18f, 27f, 26f, 22f)
        /** Tekerlerin yeri (araclar/build_arac.py ile aynı): yana, arkaya, öne. */
        val TRACK = floatArrayOf(0.787f, 0.834f, 0.70f, 0.85f, 0f, 0.77f, 0.755f)
        val REAR = floatArrayOf(-1.348f, -1.292f, -1.299f, -1.432f, -0.70f, -1.10f, -1.18f)
        val FRONT = floatArrayOf(1.459f, 1.432f, 1.131f, 1.727f, 0.735f, 1.25f, 1.20f)
        /** Dayanıklılık: piyade tüfeğiyle kabaca 25-42 mermi, motosiklete 13. */
        val TOUGH = floatArrayOf(1000f, 1250f, 850f, 1200f, 420f, 900f, 1400f)
        const val TYRE = 55f
        // Savaş araçlarının içi (sıra: motosiklet, buggy, cip; modelin ekseninde sol +x, ön +z). araclar/build_savasarac.py, build_motor.py ve onizle_surucu.py ile aynı
        /** Oturanın yeri. */
        val SEAT = arrayOf(floatArrayOf(0f, 0f, 0f), floatArrayOf(0.27f, 0f, 0f), floatArrayOf(0.36f, 0.20f, -0.10f))
        /** 1. şahısta göz ve düz bakış açısı (radyan). */
        val EYE = arrayOf(floatArrayOf(0f, 1.52f, -0.10f, -0.36f), floatArrayOf(0.27f, 1.40f, -0.17f, -0.33f), floatArrayOf(0.36f, 1.60f, -0.27f, -0.33f))
        /** Direksiyonun ortası ve ekseni. */
        val RIM = arrayOf(floatArrayOf(0f, 1.0f, 0.415f, 0.916f, -0.401f), floatArrayOf(0.27f, 1.0f, 0.20f, 0.4104f, -0.9119f), floatArrayOf(0.36f, 1.20f, 0.10f, 0.4104f, -0.9119f))
        /** Göstergenin ortası, baktığı yön (y, z) ve ibrelerin yana uzaklığı. */
        val DIAL = arrayOf(floatArrayOf(0f, 1.085f, 0.425f, cos(0.62f), -sin(0.62f), 0.045f), floatArrayOf(0.27f, 1.02f, 0.53f, sin(0.40f), -cos(0.40f), 0.075f), floatArrayOf(0.36f, 1.235f, 0.47f, sin(0.35f), -cos(0.35f), 0.075f))
        /** Devrilmiş motosikletin yatıklığı. */
        const val LIE = 1.2f
        /** Bu kalanın altında motor alev alır ve sağlık kendiliğinden biter. */
        const val BURN = 0.25f
        const val SMOKE = 0.55f
        val PULL = floatArrayOf(6.6f, 6.0f, 5.8f, 4.8f, 8.2f, 7.8f, 6.2f)
        const val BRAKE = 15f
        /** Cama ya da açık yana gelen merminin içeri girme olasılığı. */
        val OPEN = floatArrayOf(0.45f, 0.4f, 0.45f, 0.4f, 1f, 0.75f, 0.45f)
        private val NUDGE = floatArrayOf(0.1f, -0.1f, 0.22f, -0.22f)
        private val GEARS = floatArrayOf(0f, 0.20f, 0.38f, 0.58f, 0.79f, 1.02f)
    }
}
