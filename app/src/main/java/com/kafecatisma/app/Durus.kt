package com.kafecatisma.app

import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** Dışarıdan görünen askerin elleri ve gövdesi: hareket kliplerinin üstüne o anki işi ekler. */
class Durus(private val soldier: SkinModel, private val game: Game) {
    /** Oyuncunun kendi askerinde ellerin yumuşakça izlediği hedefler. */
    private val handL = FloatArray(4)
    private val handR = FloatArray(4)
    private var shootT = 0f
    /** Kurma kolunu tutan avucun yeri, kabzaya göre (model ölçüleri; x artıysa sağ el). */
    private val KOL = mapOf(
        0 to floatArrayOf(-0.02f, 0.095f, 0.03f), 1 to floatArrayOf(-0.045f, 0.135f, -0.30f), 2 to floatArrayOf(0.055f, 0.115f, -0.20f),
        4 to floatArrayOf(0.050f, 0.035f, -0.085f), 6 to floatArrayOf(-0.035f, 0.09f, -0.10f), 7 to floatArrayOf(-0.02f, 0.11f, 0f),
        8 to floatArrayOf(-0.025f, 0.135f, -0.10f), 9 to floatArrayOf(0.060f, 0.078f, -0.18f)
    )
    private var raise = 0f
    /** Dışarıdan görünen silahın parçaları: sürgünün/kundağın geriye gelişi (metre), şarjörün göğse göre elle gittiği yol (0 yerinde, 1 cepte). */
    var boltZ = 0f
    var magC = 0f
    /** Şarjörlü elin indiği derinlik: yerde yatarken cep yandadır. */
    var magY = 0.26f
    private fun aimAt(o: FloatArray, x: Float, y: Float, z: Float, k: Float) { o[0] = x; o[1] = y; o[2] = z; o[3] = k }

    /** Dışarıdan görünen iş: nişan yüksekliği, şarjör değiştirme, bomba, yumruk, sargı. Yerler göğse göre (sağ +x, ileri -z). */
    fun pose(f: Fighter, dt: Float, gunUp: Float) {
        val own = f === game.player
        val l = soldier.reachL
        val r = soldier.reachR
        val lx = l[0]; val ly = l[1]; val lz = l[2]
        soldier.relax()
        boltZ = 0f
        magC = 0f
        if (own && game.phase != Game.MENU) {
            // Silah koşarken aşağıda taşınır; ateş edilince namlu hedefe kalkar, bir süre orada kalır
            if (f.flash > 0f || game.input.fire && !game.nadeOut) shootT = 1.4f else shootT -= dt
            val up = shootT > 0f && !f.melee && !game.nadeOut && f.healT <= 0f && f.reloadT <= 0f
            raise += ((if (up) 1f else 0f) - raise) * min(1f, dt * (if (up) 20f else 6f))
            soldier.aimA = ((if (game.tpOut) game.tpPitch else f.pitch) - gunUp.coerceIn(-0.7f, 0.3f) * raise).coerceIn(-0.95f, 0.95f) * (1f - f.carry)
        }
        // Yerde yatarken göğüs yalnız biraz kalkar; sürünürken silah eldedir, bakışı izlemez
        if (f.prone > 0.03f) soldier.aimA = soldier.aimA.coerceIn(-0.08f, 0.55f) * (if (f.clip.startsWith("crawl")) 0.25f else 1f)
        val shown = gun(f)
        // Geri tepme omuzdan gövdeye geçer: her atışta gövde geriye itilir, namlu kalkar
        val jolt = f.jolt * f.jolt * (0.55f + 0.17f * shown.kick) * (1f - 0.5f * f.prone)
        soldier.aimA += 0.045f * jolt
        soldier.bendE = f.bendE - 0.060f * jolt
        soldier.bendD = f.bendD + f.sway + f.flT + 0.035f * jolt
        // Köşeden eğilme: bel yana kırılır (kalçanın kayması çizicide)
        soldier.bendY = f.bank + 0.46f * f.peek
        // Yaralı bacağa basınca gövde o yana çöker
        if (f.limp > 0.02f && f.speedNow > 0.4f && f.prone <= 0.03f) {
            val a = sin(f.animT / (soldier.clips[f.clip]?.duration ?: 1f) * 6.2832f) * f.limpSide
            soldier.bendE += f.limp * (0.10f + 0.12f * max(0f, a))
            soldier.bendY += f.limp * f.limpSide * 0.13f * max(0f, a)
        }
        soldier.bendHead = 0.75f
        soldier.bendLook = 0.8f
        // Omuz ve kalça klipten ayrı çalışır: silah adımın biraz ardından salınır
        val st = f.animT / (soldier.clips[f.clip]?.duration ?: 1f) * 6.2832f
        val sw = f.drawT >= 0f && f.drawT < f.inT && f.healT <= 0f
        if (sw) twist(f)
        var loose = 0f
        if (f.carry > 0.002f) {
            val short = shown.like == 0 || shown.id == 6 || shown.id == 7
            val u = smooth(((f.runK - 0.35f) / 0.65f).coerceIn(0f, 1f))
            put(if (short) LOW else PORT)
            // Koşarken silah karın hizasına kalkar; gövde öne yattıkça namlu yere sarkmaz, yatay kalır
            val lean = Math.toDegrees(f.bendE.toDouble()).toFloat()
            if (short) {
                // Dururken ve yürürken iki elle önde, namlu yere; koşarken sağ elde kalır, sol kol adımla savrulur
                for (i in 0..2) soldier.carryP[i] += (LOW_RUN[i] - LOW[i]) * u
                soldier.carryX += (LOW_RUN[3] - LOW[3] + lean * 0.6f) * u
                soldier.carryY += (LOW_RUN[4] - LOW[4]) * u
            } else {
                for (i in 0..2) soldier.carryP[i] += (PORT_RUN[i] - PORT[i]) * u
                soldier.carryX = PORT[3] * (1f - u) + (lean - 20f) * u
                soldier.carryY += (PORT_RUN[4] - PORT[4]) * u
                soldier.carryZ += (PORT_RUN[5] - PORT[5]) * u
            }
            soldier.carryP[0] += f.runK * 0.022f * sin(st - 0.7f)
            soldier.carryP[1] += f.runK * 0.020f * sin(st * 2f - 0.9f)
            soldier.carryZ += f.runK * 5f * sin(st - 0.7f)
            soldier.carryX += f.runK * 3f * sin(st * 2f - 0.9f)
            soldier.carryK = smooth(f.carry)
            soldier.carryL = if (short) 1f - u else 1f
            if (short) loose = u * soldier.carryK
        }
        l[0] = lx; l[1] = ly; l[2] = lz
        var fast = 15f
        if (loose > 0.002f) {
            // Gerçek koşu kaydındaki sol elin göğse göre yolu
            val c = cos(st)
            val s = sin(st)
            aimAt(l, -0.182f - 0.031f * c + 0.016f * s, -0.083f + 0.005f * c - 0.047f * s, 0.092f - 0.140f * c + 0.051f * s, loose)
            fast = 40f
        }
        if (sw) { who = f; soldier.act = swapAct }
        else if (f.drawT > f.inT && f.rack) {
            // Kurma kolu: el uzanır, çeker, bırakır
            val w = f.weapon
            val q = (f.drawT - f.inT) / Game.rackLen(w)
            val ev = Game.rackEv(w)
            val k = smooth((q / 0.18f).coerceIn(0f, 1f)) * (1f - smooth(((q - 0.72f) / 0.28f).coerceIn(0f, 1f)))
            val pull = 0.13f * (ramp(q, ev[0] - 0.13f, ev[0]) - ramp(q, ev[1], ev[1] + 0.05f))
            boltZ = min(pull, 0.09f)
            if (w.like == 3) soldier.slideL = boltZ
            else { val h = KOL[w.like]; if (h != null) aimAt(if (h[0] > 0f) soldier.grabR else soldier.grabL, h[0], h[1], h[2] + boltZ, k) }
            fast = 30f
        } else if (f.pumping && f.reloadT <= 0f && f.slot < 2) {
            // Atıştan sonra kurma: pompada sol el kundağı çeker, Kartal'da sağ el kolu geri alıp iter (anlar: Game.tickWeapon)
            val w = f.weapon
            val t = w.interval - f.cooldown
            if (w.scope) {
                val k = ramp(t, 0.16f, 0.36f) * (1f - ramp(t, 0.88f, 1.12f))
                val pull = ramp(t, 0.38f, 0.52f) - ramp(t, 0.64f, 0.79f)
                boltZ = 0.075f * pull
                val h = KOL[4]!!
                aimAt(soldier.grabR, h[0], h[1], h[2] + boltZ, k)
                soldier.bendD -= 0.05f * k
            } else {
                boltZ = 0.085f * (ramp(t, 0.15f, 0.27f) - ramp(t, 0.36f, 0.47f))
                soldier.slideL = boltZ
                soldier.aimA += 0.5f * boltZ
            }
        } else if (f.healT > 0f) {
            who = f
            soldier.act = medAct
            soldier.aimA = 0f
        } else if (own && game.nadeOut) {
            aimAt(l, -0.20f, -0.16f, -0.24f, 1f)
            if (game.windT >= 0f) { aimAt(r, 0.14f, 0.30f, -0.48f, 1f); fast = 26f }
            else if (game.cookT >= 0f) aimAt(r, 0.32f, 0.34f, 0.10f, 1f)
            else aimAt(r, 0.18f, 0.02f, -0.34f, 1f)
        } else if (own && game.throwT > 0f) {
            aimAt(l, -0.20f, -0.16f, -0.24f, 1f)
            aimAt(r, 0.04f, -0.04f, -0.50f, 1f)
        } else if (shown.slot == 2) {
            // Bıçakta boş el göğsün önünde korunur
            aimAt(l, -0.20f, -0.16f, -0.24f, 1f)
        } else if (f.slot == 3) {
            // Kavga yokken kollar koşu kaydındaki gibi savrulur; yumruk atınca bir süre gardda kalır
            val q = Game.PUNCH - f.punchT
            f.guardK += ((if (f.guardT > 0f) 1f else 0f) - f.guardK) * min(1f, dt * (if (f.guardT > 0f) 16f else 5f))
            if (f.guardK < 0.01f) f.guardK = 0f
            val g = f.guardK
            soldier.aimA *= g
            if (g > 0f) {
                aimAt(r, 0.14f, 0.03f, -0.29f, g)
                aimAt(l, -0.13f, 0.05f, -0.34f, g)
                if (f.punchT > 0f && q < Game.PUNCH_HIT + 0.09f) {
                    // Omuz ve bel yumruğun arkasından döner
                    aimAt(if (f.punchR) r else l, 0.02f, 0.14f, -0.60f, 1f); fast = 28f
                    soldier.bendD += (if (f.punchR) -0.34f else 0.30f) * sin(3.1416f * (q / (Game.PUNCH_HIT + 0.09f)).coerceIn(0f, 1f))
                    soldier.bendE += 0.08f
                }
            }
        } else if (f.reloadT > 0f) {
            // Sol el şarjöre, beldeki cebe, yeniden şarjöre ve tutamağa gider
            val w = f.weapon
            val q = (1f - f.reloadT / w.reload).coerceIn(0f, 1f)
            val k = if (q < 0.10f) smooth(q / 0.10f) else if (q > 0.74f) 1f - smooth(min(1f, (q - 0.74f) / 0.16f)) else 1f
            val c = if (w.pellets > 1) 0.5f - 0.5f * cos((q - 0.10f).coerceIn(0f, 0.64f) / 0.16f * 6.2832f)
                else ramp(q, 0.12f, 0.28f) * (1f - ramp(q, 0.40f, 0.58f))
            magY = 0.26f - 0.19f * f.prone
            aimAt(l, 0.06f - 0.24f * c, -0.06f - magY * c, -0.33f + 0.18f * c, k)
            if (w.pellets <= 1) magC = c
            // Şarjör değişirken silah hafifçe yana yatar, baş şarjöre bakar; sonda kurma kolu çekilir
            soldier.bendY += 0.05f * k
            soldier.bendE += 0.07f * k
            if (w.pellets <= 1) boltZ = 0.07f * (ramp(q, 0.66f, 0.73f) - ramp(q, 0.79f, 0.83f))
        }
        if (!own) return
        // Duruştan duruşa el sıçramaz
        val e = min(1f, dt * fast)
        for (s in 0..1) {
            val h = if (s == 0) handL else handR
            val o = if (s == 0) l else r
            if (h[3] < 0.02f || o[3] <= 0f) for (i in 0..2) if (o[3] > 0f) h[i] = o[i]
            if (o[3] > 0f) for (i in 0..2) h[i] += (o[i] - h[i]) * e
            h[3] += (o[3] - h[3]) * e
            if (h[3] < 0.004f) h[3] = 0f
            for (i in 0..3) o[i] = h[i]
        }
    }

    /** Paraşütte eller askı iplerini tutar: gövde yatsa da yukarı uzanır; dönülen yanın ipi ve frende ikisi birden aşağı çekilir. */
    fun hang(f: Fighter) {
        soldier.relax()
        val a = f.tilt * 0.0174533f
        val c = cos(a)
        val s = sin(a)
        val k = ((f.open - 0.12f) / 0.25f).coerceIn(0f, 1f)
        val turn = (f.leanR / 30f).coerceIn(-1f, 1f)
        for (side in 0..1) {
            val sg = if (side == 0) -1f else 1f
            // Dönülen yanın kolu kalçaya dek iner, öbürü askıya uzanır
            val u = 0.40f - 0.46f * max(0f, turn * sg) + 0.05f * max(0f, -turn * sg) - 0.32f * f.brake
            val out = 0.25f + 0.08f * max(0f, turn * sg)
            aimAt(if (side == 0) soldier.reachL else soldier.reachR, sg * out, 0.08f + u * c + 0.08f * s, u * s - 0.08f * c, k)
        }
        // Omuzlar dönüşe girer, bakış döndüğü yanı arar, bacaklar dışa savrulur
        soldier.bendY = 0.16f * turn * k
        soldier.bendD = 0.30f * turn * k
        soldier.bendHead = 0.4f
        soldier.bendLook = -1.6f
    }

    val med = Tedavi()
    private var who: Fighter? = null
    private val swapAct = SkinModel.Act { swap(it) }
    private val medAct = SkinModel.Act { heal(it) }

    // ---- Silahın sırta gidip gelmesi ----

    private val g0 = FloatArray(16)
    private val gi = FloatArray(16)
    private val bone = FloatArray(16)
    private val rest = FloatArray(16)
    private val ka = FloatArray(16)
    private val kb = FloatArray(16)
    private val at = FloatArray(16)
    private val dg = FloatArray(16)
    private val dp = FloatArray(16)
    private val by = FloatArray(16)
    private val hl = FloatArray(3)
    private val hr = FloatArray(3)
    private val v = FloatArray(3)
    private val qa = FloatArray(4)
    private val qb = FloatArray(4)

    private fun boneOf(m: FloatArray, j: Int, o: FloatArray) {
        val q = j * 12
        for (r in 0..2) for (c in 0..3) o[c * 4 + r] = m[q + r * 4 + c]
        o[3] = 0f; o[7] = 0f; o[11] = 0f; o[15] = 1f
    }

    /** Silahın sırttaki ya da kılıftaki yeri, model uzayında. */
    private fun placeAt(m: FloatArray, side: Int, bag: Int, o: FloatArray) {
        boneOf(m, if (side == HIP) 18 else 3, bone)
        place(side, bag, rest)
        soldier.mul(o, bone, rest)
    }

    /** Yolun u anındaki yeri (0 elde, 1 sırtta): namlu omuzda dikilir, omzun üstünden arkaya devrilir; soldaki yandan dolanır. */
    private fun path(m: FloatArray, side: Int, bag: Int, u: Float, o: FloatArray) {
        val w = WAY[side]
        val n = w.size / 7
        var i = 0
        while (i < n && u > w[i * 7]) i++
        val a = if (i == 0) 0f else w[(i - 1) * 7]
        val b = if (i == n) 1f else w[i * 7]
        knot(m, side, bag, i, g0, ka)
        knot(m, side, bag, i + 1, g0, kb)
        val k = ((u - a) / (b - a)).coerceIn(0f, 1f)
        // Yalnız başta ve sonda yavaşlar; ara duruşlarda durmadan, kıvrılarak geçer
        val e = if (i == 0 && n > 0) k * k * (1.6f - 0.6f * k) else if (i == n) 1f - (1f - k) * (1f - k) * (1f + 0.6f * k) else k
        blend(ka, kb, e, o)
        if (n == 0) return
        // Yer: komşu duruşlardan geçen yumuşak eğri (Catmull-Rom)
        for (r in 0..2) { q1[r] = ka[12 + r]; q2[r] = kb[12 + r] }
        if (i > 0) { knot(m, side, bag, i - 1, g0, ka); for (r in 0..2) q0[r] = ka[12 + r] } else for (r in 0..2) q0[r] = q1[r]
        if (i < n) { knot(m, side, bag, i + 2, g0, kb); for (r in 0..2) q3[r] = kb[12 + r] } else for (r in 0..2) q3[r] = q2[r]
        for (r in 0..2) {
            val t1 = (q2[r] - q0[r]) * 0.5f
            val t2 = (q3[r] - q1[r]) * 0.5f
            val d = q2[r] - q1[r]
            o[12 + r] = q1[r] + e * (t1 + e * (3f * d - 2f * t1 - t2 + e * (t1 + t2 - 2f * d)))
        }
    }
    private val q0 = FloatArray(3)
    private val q1 = FloatArray(3)
    private val q2 = FloatArray(3)
    private val q3 = FloatArray(3)

    /** Silah değiştirirken gövde de çalışır: çalışan omuz geri döner, öbürü öne gelir, sırt hafif eğilir, baş omza bakar. */
    private fun twist(f: Fighter) {
        val old = f.oldGun
        val out = old != null && f.drawT <= f.outT
        val u = if (out) f.drawT / f.outT else ((f.drawT - f.outT) / (f.inT - f.outT)).coerceIn(0f, 1f)
        val side = sideOf(f, if (out) old!! else f.weapon)
        val k = sin(3.1416f * (if (out) u.coerceIn(0f, 1f) else 1f - u * u)).coerceAtLeast(0f)
        val sg = if (side == LEFT) -1f else 1f
        soldier.bendD += sg * k * (if (side == HIP) 0.14f else 0.34f)
        soldier.bendE += k * (if (side == HIP) 0.05f else 0.10f)
        soldier.bendY -= sg * k * 0.09f
        soldier.bendLook = 0.8f - 0.5f * k
    }

    private fun knot(m: FloatArray, side: Int, bag: Int, i: Int, g: FloatArray, o: FloatArray) {
        val w = WAY[side]
        if (i == 0) System.arraycopy(g, 0, o, 0, 16)
        else if (i > w.size / 7) placeAt(m, side, bag, o)
        else {
            val q = (i - 1) * 7
            boneOf(m, 3, bone)
            turned(w[q + 1], w[q + 2], w[q + 3], w[q + 4], w[q + 5], w[q + 6], rest)
            soldier.mul(o, bone, rest)
        }
    }

    private fun quat(m: FloatArray, q: FloatArray) {
        val t = m[0] + m[5] + m[10]
        if (t > 0f) {
            val s = sqrt(t + 1f) * 2f
            q[0] = (m[6] - m[9]) / s; q[1] = (m[8] - m[2]) / s; q[2] = (m[1] - m[4]) / s; q[3] = s / 4f
        } else if (m[0] > m[5] && m[0] > m[10]) {
            val s = sqrt(max(1e-6f, 1f + m[0] - m[5] - m[10])) * 2f
            q[0] = s / 4f; q[1] = (m[4] + m[1]) / s; q[2] = (m[8] + m[2]) / s; q[3] = (m[6] - m[9]) / s
        } else if (m[5] > m[10]) {
            val s = sqrt(max(1e-6f, 1f + m[5] - m[0] - m[10])) * 2f
            q[0] = (m[4] + m[1]) / s; q[1] = s / 4f; q[2] = (m[9] + m[6]) / s; q[3] = (m[8] - m[2]) / s
        } else {
            val s = sqrt(max(1e-6f, 1f + m[10] - m[0] - m[5])) * 2f
            q[0] = (m[8] + m[2]) / s; q[1] = (m[9] + m[6]) / s; q[2] = s / 4f; q[3] = (m[1] - m[4]) / s
        }
    }

    /** a ile b arasındaki duruş: dönüş en kısa yoldan, yer düz çizgide. */
    private fun blend(a: FloatArray, b: FloatArray, k: Float, o: FloatArray) {
        quat(a, qa)
        quat(b, qb)
        var d = qa[0] * qb[0] + qa[1] * qb[1] + qa[2] * qb[2] + qa[3] * qb[3]
        val sg = if (d < 0f) -1f else 1f
        d *= sg
        var p = 1f - k
        var q = k
        if (d < 0.9995f) { val h = acos(d); val s = sin(h); p = sin((1f - k) * h) / s; q = sin(k * h) / s }
        q *= sg
        var x = qa[0] * p + qb[0] * q
        var y = qa[1] * p + qb[1] * q
        var z = qa[2] * p + qb[2] * q
        var w = qa[3] * p + qb[3] * q
        val l = sqrt(x * x + y * y + z * z + w * w).coerceAtLeast(1e-5f)
        x /= l; y /= l; z /= l; w /= l
        val px = a[12] + (b[12] - a[12]) * k
        val py = a[13] + (b[13] - a[13]) * k
        val pz = a[14] + (b[14] - a[14]) * k
        o[0] = 1f - 2f * (y * y + z * z); o[1] = 2f * (x * y + z * w); o[2] = 2f * (x * z - y * w); o[3] = 0f
        o[4] = 2f * (x * y - z * w); o[5] = 1f - 2f * (x * x + z * z); o[6] = 2f * (y * z + x * w); o[7] = 0f
        o[8] = 2f * (x * z + y * w); o[9] = 2f * (y * z - x * w); o[10] = 1f - 2f * (x * x + y * y); o[11] = 0f
        o[12] = px; o[13] = py; o[14] = pz; o[15] = 1f
    }

    /** Silahın ele göre başlangıç yeri ve ellerin yerleri saklanır. */
    private fun begin(m: FloatArray) {
        val g = soldier.grip
        System.arraycopy(g, 0, g0, 0, 16)
        for (r in 0..2) for (c in 0..2) gi[c * 4 + r] = g[r * 4 + c]
        for (r in 0..2) gi[12 + r] = -(gi[r] * g[12] + gi[4 + r] * g[13] + gi[8 + r] * g[14])
        gi[3] = 0f; gi[7] = 0f; gi[11] = 0f; gi[15] = 1f
        soldier.joint(m, 9, -0.706f, 1.465f, 0.065f, hl)
        soldier.joint(m, 13, 0.706f, 1.465f, 0.065f, hr)
    }

    private fun apply(d: FloatArray, h: FloatArray, i: Int) = d[i] * h[0] + d[4 + i] * h[1] + d[8 + i] * h[2] + d[12 + i]

    /** Eli silahla (dg, ağırlığı wg) ve sırttaki yerle (dp, ağırlığı wp) birlikte götürür; el de onlarla döner. */
    private fun hand(m: FloatArray, left: Boolean, wg: Float, wp: Float) {
        if (wg < 0.001f && wp < 0.001f) return
        val h = if (left) hl else hr
        for (i in 0..2) {
            val a = h[i] + (apply(dp, h, i) - h[i]) * wp
            v[i] = a + (apply(dg, h, i) - a) * wg
        }
        blend(ID, dp, wp, ka)
        blend(ka, dg, wg, by)
        soldier.ik(m, left, v[0], v[1], v[2], true, max(wg, wp), by)
    }

    /** Eskisi elde: omuzdan sırta. next: ardından alınacak silahın yeri (-1 yok). */
    private fun putAway(m: FloatArray, side: Int, next: Int, bag: Int, long: Boolean, u: Float) {
        path(m, side, bag, u, at)
        soldier.mul(dg, at, gi)
        if (next >= 0) { placeAt(m, next, bag, kb); soldier.mul(dp, kb, gi) } else System.arraycopy(ID, 0, dp, 0, 16)
        val main = side == LEFT
        hand(m, main, 1f, 0f)
        hand(m, !main, if (long) 1f - ramp(u, 0f, 0.25f) else 0f, if (next >= 0 && (next == LEFT) != main) ramp(u, 0.4f, 1f) else 0f)
        System.arraycopy(at, 0, soldier.grip, 0, 16)
    }

    private fun swap(m: FloatArray) {
        val f = who ?: return
        begin(m)
        val old = f.oldGun
        val b = sideOf(f, f.weapon)
        val a = if (old == null) -1 else sideOf(f, old)
        if (old != null && f.drawT <= f.outT) { putAway(m, a, b, f.bagSeen, isLong(old), (f.drawT / f.outT).coerceIn(0f, 1f)); return }
        val q = ((f.drawT - f.outT) / (f.inT - f.outT)).coerceIn(0f, 1f)
        val main = b == LEFT
        // Alacak el önce silahın yanına varır
        val same = a >= 0 && (a == LEFT) == main
        val get = if (a >= 0 && !same) 1f else ramp(q, 0f, 0.20f)
        path(m, b, f.bagSeen, if (same || a < 0) 1f - ((q - 0.16f) / 0.84f).coerceIn(0f, 1f) else 1f - q, at)
        soldier.mul(dg, at, gi)
        if (a >= 0) { placeAt(m, a, f.bagSeen, kb); soldier.mul(dp, kb, gi) } else System.arraycopy(ID, 0, dp, 0, 16)
        hand(m, main, get, if (same) 1f else 0f)
        hand(m, !main, if (!isLong(f.weapon)) 0f else if (main) ramp(q, 0.45f, 0.85f) else ramp(q, 0.60f, 0.95f), if (a >= 0 && !same) 1f - ramp(q, 0f, 0.35f) else 0f)
        System.arraycopy(at, 0, soldier.grip, 0, 16)
    }

    // ---- İlk yardım ----

    /** Eşyaların yeri ve ekseni, model uzayında: eldeki eşya, kapak, sarılan bölüm, açılan şerit. */
    val item = FloatArray(6)
    val cap = FloatArray(3)
    val wrap = FloatArray(7)
    val strip = FloatArray(6)
    private val p1 = FloatArray(3)
    private val p2 = FloatArray(3)
    private val d1 = FloatArray(3)

    /** Göğsün dinlenme uzayındaki nokta ya da yön (w = 0). */
    private fun chest(x: Float, y: Float, z: Float, w: Float, o: FloatArray) { for (i in 0..2) o[i] = bone[i] * x + bone[4 + i] * y + bone[8 + i] * z + bone[12 + i] * w }
    private fun unit(o: FloatArray) { val l = sqrt(o[0] * o[0] + o[1] * o[1] + o[2] * o[2]).coerceAtLeast(1e-5f); for (i in 0..2) o[i] /= l }
    private fun mix(a: Float, b: Float, k: Float) = a + (b - a) * k

    private fun heal(m: FloatArray) {
        val f = who ?: return
        val kind = f.healKind.coerceIn(0, 2)
        val len = Hava.MED_TIME[kind]
        val t = len - f.healT
        begin(m)
        val side = sideOf(f, f.weapon)
        if (t < PUT) { putAway(m, side, -1, f.bagSeen, isLong(f.weapon), t / PUT); return }
        // Silahı bırakan el oradan döner
        val back = if (f.slot == 3) 0f else 1f - ramp(t, PUT, PUT + 0.28f)
        if (back > 0f) {
            placeAt(m, side, f.bagSeen, kb)
            soldier.mul(dp, kb, gi)
            val h = if (side == LEFT) hl else hr
            for (i in 0..2) v[i] = h[i] + (apply(dp, h, i) - h[i]) * back
            System.arraycopy(v, 0, h, 0, 3)
        }
        val q = ((t - PUT) / (len - PUT)).coerceIn(0f, 1f)
        med.set(kind, q)
        val o = med
        val k = o.k
        soldier.bend(m, o.e * k, o.d * k, 0f, 0f, 0f)
        boneOf(m, 3, bone)
        chest(o.hl[0], o.hl[1], o.hl[2], 1f, p1)
        soldier.ik(m, true, mix(hl[0], p1[0], k), mix(hl[1], p1[1], k), mix(hl[2], p1[2], k), false)
        chest(o.dir[0], o.dir[1], o.dir[2], 0f, d1)
        if (kind == 1) {
            // Sol ön kol boyunca bilekten dirseğe: el kolun çevresinde döner, rulodan şerit açılır
            soldier.joint(m, 8, -0.463f, 1.465f, 0.073f, p1)
            soldier.joint(m, 9, -0.706f, 1.465f, 0.065f, p2)
            var x = p1[0] - p2[0]; var y = p1[1] - p2[1]; var z = p1[2] - p2[2]
            val l = sqrt(x * x + y * y + z * z).coerceAtLeast(1e-4f)
            x /= l; y /= l; z /= l
            val n = sqrt(x * x + y * y).coerceAtLeast(1e-4f)
            val ax = y / n; val ay = -x / n
            val bx = -z * ay; val by = z * ax; val bz = x * ay - y * ax
            val a = o.wrap * 25.133f + 0.4f
            val c = cos(a); val s = sin(a)
            val yx = ax * c + bx * s; val yy = ay * c + by * s; val yz = bz * s
            val ux = bx * c - ax * s; val uy = by * c - ay * s; val uz = bz * c
            val r = 0.02f + 0.62f * l * o.wrap
            val cx = p2[0] + x * r; val cy = p2[1] + y * r; val cz = p2[2] + z * r
            chest(0.16f * o.pull, 0.02f * o.pull, 0.02f * o.pull, 0f, d1)
            item[0] = cx + yx * 0.13f + ux * 0.03f + d1[0]; item[1] = cy + yy * 0.13f + uy * 0.03f + d1[1]; item[2] = cz + yz * 0.13f + uz * 0.03f + d1[2]
            item[3] = x; item[4] = y; item[5] = z
            strip[0] = cx - ux * 0.045f; strip[1] = cy - uy * 0.045f; strip[2] = cz - uz * 0.045f
            for (i in 0..2) strip[3 + i] = item[i] - strip[i]
            wrap[0] = p2[0] + x * 0.015f; wrap[1] = p2[1] + y * 0.015f; wrap[2] = p2[2] + z * 0.015f
            wrap[3] = x; wrap[4] = y; wrap[5] = z; wrap[6] = 0.02f + 0.66f * l * o.wrap
            p1[0] = item[0] + yx * 0.055f; p1[1] = item[1] + yy * 0.055f; p1[2] = item[2] + yz * 0.055f
        } else {
            chest(o.hr[0], o.hr[1], o.hr[2], 1f, p1)
            if (o.thigh > 0f) {
                // Uyluğun önü: önce yaklaşır, sonra saplanır
                soldier.joint(m, 18, 0.17f, 0.70f, -0.10f, p2)
                p2[0] += 0.035f; p2[1] += 0.185f + 0.10f * (1f - o.stab); p2[2] -= 0.085f
                for (i in 0..2) p1[i] = mix(p1[i], p2[i], o.thigh)
                d1[0] = mix(d1[0], -0.12f, o.thigh); d1[1] = mix(d1[1], -1f, o.thigh); d1[2] = mix(d1[2], 0.32f, o.thigh)
                unit(d1)
            }
            for (i in 0..2) item[3 + i] = d1[i]
        }
        soldier.ik(m, false, mix(hr[0], p1[0], k), mix(hr[1], p1[1], k), mix(hr[2], p1[2], k), false)
        if (kind != 1) { soldier.joint(m, 13, 0.79f, 1.445f, 0.05f, p1); System.arraycopy(p1, 0, item, 0, 3) }
        soldier.joint(m, 9, -0.79f, 1.445f, 0.05f, cap)
        if (o.nod != 0f) soldier.tipHead(m, o.nod * k)
    }

    companion object {
        // Sağ bileğin göğse göre yeri (x, y, z) ve silahın dönüşü (x, y, z derece)
        private val PORT = floatArrayOf(0.13f, -0.20f, -0.23f, 4f, 70f, -8f)
        private val PORT_RUN = floatArrayOf(0.15f, -0.17f, -0.24f, 0f, 64f, -8f)
        private val LOW = floatArrayOf(0.04f, -0.15f, -0.23f, -38f, 6f, 0f)
        private val LOW_RUN = floatArrayOf(0.22f, -0.26f, -0.10f, -50f, 15f, 0f)
        private val ID = FloatArray(16).also { it[0] = 1f; it[5] = 1f; it[10] = 1f; it[15] = 1f }

        /** İlk yardımdan önce silahın sırta konma süresi. */
        const val PUT = Hava.HEAL_PUT
        const val RIGHT = 0
        const val LEFT = 1
        const val HIP = 2
        /** Sırttaki yerler (kemiğin dinlenme uzayı): birinci silah çantanın sağında, ikincisi solunda, namlular aşağı; tabanca kılıfta. x, y, z, dönüş x, y, z. */
        private val PLACE = arrayOf(floatArrayOf(0.205f, 1.46f, 0.185f, -90f, 180f, 4f), floatArrayOf(-0.215f, 1.44f, 0.185f, -90f, 180f, -6f), floatArrayOf(0.245f, 0.925f, 0.045f, -90f, 0f, 0f))
        /** Yoldaki ara duruşlar: an, göğsün dinlenme uzayında yer, dönüş. */
        private val WAY = arrayOf(
            floatArrayOf(0.34f, 0.30f, 1.36f, -0.24f, 78f, 0f, -6f, 0.68f, 0.23f, 1.72f, 0.02f, 0f, 78f, 0f),
            floatArrayOf(0.45f, -0.36f, 1.24f, -0.06f, -52f, 58f, 0f),
            floatArrayOf(0.50f, 0.32f, 1.12f, -0.12f, -60f, 0f, 0f))

        fun isLong(w: Weapon) = w.slot < 2 && w.like != 0 && w.id != 6
        fun sideOf(f: Fighter, w: Weapon) = if (!isLong(w)) HIP else if (w === f.primary || w !== f.side && f.slot == 0) RIGHT else LEFT

        /** Yer * Rz * Ry * Rx (derece). */
        private fun turned(x: Float, y: Float, z: Float, rx: Float, ry: Float, rz: Float, o: FloatArray) {
            val d = 0.0174533f
            val ca = cos(rx * d); val sa = sin(rx * d)
            val cb = cos(ry * d); val sb = sin(ry * d)
            val cc = cos(rz * d); val sc = sin(rz * d)
            o[0] = cc * cb; o[4] = cc * sb * sa - sc * ca; o[8] = cc * sb * ca + sc * sa
            o[1] = sc * cb; o[5] = sc * sb * sa + cc * ca; o[9] = sc * sb * ca - cc * sa
            o[2] = -sb; o[6] = cb * sa; o[10] = cb * ca
            o[12] = x; o[13] = y; o[14] = z
            o[3] = 0f; o[7] = 0f; o[11] = 0f; o[15] = 1f
        }

        /** Elde olmayan silahın yeri; çanta büyüdükçe silahlar yanlara açılır. bag 0: çanta yok. */
        fun place(side: Int, bag: Int, o: FloatArray, lie: Float = 0f) {
            val a = PLACE[side]
            val sg = if (side == RIGHT) 1f else if (side == LEFT) -1f else 0f
            val out = if (side == HIP) 0f else if (bag >= 3) 0.045f else if (bag == 2) 0f else -0.03f
            val z = if (side == HIP) 0f else if (bag >= 2) 0f else if (bag == 1) -0.015f else -0.03f
            // Yatarken silah sırta yapışık ve gövdeyle aynı doğrultuda durur
            turned(a[0] + sg * out, a[1], a[2] + z - (if (side == HIP) 0f else 0.045f * lie), a[3], a[4], a[5] * (1f - lie), o)
        }

        /** Elde görünen silah: değiştirirken ilk anda hâlâ eskisidir. */
        fun gun(f: Fighter): Weapon = f.oldGun?.takeIf { f.drawT in 0f..f.outT } ?: f.weapon
        /** Silah sırtta mı: ilk yardımda (kısa bir konma süresinden sonra) elde silah yoktur. */
        fun healing(f: Fighter) = f.healT > 0f && Hava.MED_TIME[f.healKind.coerceIn(0, 2)] - f.healT >= PUT
        /** Birinci şahısta silahın aşağı inmesi: 0 önde, 1 görünmez. */
        fun stow(f: Fighter): Float {
            val t = f.drawT
            if (t < 0f || t >= f.inT) return 0f
            val k = if (t < f.outT) (if (f.oldGun == null) 1f else t / f.outT) else 1f - (t - f.outT) / (f.inT - f.outT)
            return k * k * (3f - 2f * k)
        }
    }
    private fun put(a: FloatArray) {
        for (i in 0..2) soldier.carryP[i] = a[i]
        soldier.carryX = a[3]; soldier.carryY = a[4]; soldier.carryZ = a[5]
    }

    private fun smooth(t: Float) = t * t * (3f - 2f * t)
    private fun ramp(t: Float, a: Float, b: Float) = smooth(((t - a) / (b - a)).coerceIn(0f, 1f))
}

/**
 * Sağlık malzemesi kullanma hareketi (süreye oranlı 0..1): 0 hap şişesini açıp çalkalar ve kafasına diker, 1 sargıyı sol ön koluna dolar,
 * 2 iğneye hafifçe vurup uyluğuna saplar ve basar. Yerler göğsün dinlenme uzayında (x sağ, y yukarı, z arka).
 * Birinci şahıstaki eşi: araclar/handpose.py tedavi_frame (arms.skn fp_h0..2); press, wrap ve cap ikisinde ortaktır.
 */
class Tedavi {
    /** Bileklerin yeri ve hareketin ağırlığı. */
    val hr = FloatArray(3)
    val hl = FloatArray(3)
    var k = 0f
    /** Eşyanın ekseni. */
    val dir = FloatArray(3)
    /** İğnenin pistonu, sargının kapladığı pay, kapağın açılması, bitince ruloyu çekip koparma (0..1). */
    var press = 0f
    var wrap = 0f
    var cap = 0f
    var pull = 0f
    /** Gövdenin eğilmesi ve dönmesi, başın geri yatması (radyan); elin uyluğa gitmesi ve iğnenin batması (0..1). */
    var e = 0f
    var d = 0f
    var nod = 0f
    var thigh = 0f
    var stab = 0f

    private fun ramp(t: Float, a: Float, b: Float): Float { val u = ((t - a) / (b - a)).coerceIn(0f, 1f); return u * u * (3f - 2f * u) }
    private fun mix(a: Float, b: Float, k: Float) = a + (b - a) * k
    private fun at(o: FloatArray, x0: Float, y0: Float, z0: Float, x1: Float, y1: Float, z1: Float, k: Float) { o[0] = mix(x0, x1, k); o[1] = mix(y0, y1, k); o[2] = mix(z0, z1, k) }
    private fun unit() { val l = sqrt(dir[0] * dir[0] + dir[1] * dir[1] + dir[2] * dir[2]).coerceAtLeast(1e-5f); for (i in 0..2) dir[i] /= l }

    fun set(kind: Int, q: Float) {
        k = ramp(q, 0f, 0.09f) * (1f - ramp(q, 0.92f, 1f))
        press = 0f; wrap = 0f; cap = 1f; pull = 0f; e = 0f; d = 0f; nod = 0f; thigh = 0f; stab = 0f
        when (kind) {
            2 -> {
                val up = ramp(q, 0.18f, 0.27f)
                val st = ramp(q, 0.28f, 0.34f)
                val out = ramp(q, 0.74f, 0.82f)
                val tap = if (q > 0.10f && q < 0.22f) 0.012f * sin(q * 230f) else 0f
                e = 0.12f + 0.30f * ramp(q, 0.24f, 0.36f) * (1f - ramp(q, 0.80f, 0.92f))
                d = 0.12f * st * (1f - out)
                stab = ramp(q, 0.325f, 0.35f) * (1f - ramp(q, 0.71f, 0.74f))
                thigh = st * (1f - out)
                at(hr, 0.14f, 1.24f + tap, -0.34f, 0.27f, 1.50f, -0.24f, up)
                at(hr, hr[0], hr[1], hr[2], 0.22f, 1.10f, -0.34f, out)
                at(dir, 0.1f, 1f, -0.15f, -0.1f, -1f, 0.15f, up)
                at(hl, -0.05f, 1.20f, -0.36f, -0.13f, 1.04f, -0.27f, ramp(q, 0.12f, 0.26f))
                press = ramp(q, 0.40f, 0.66f)
                nod = -0.18f * ramp(q, 0.12f, 0.20f) * (1f - ramp(q, 0.80f, 0.90f))
            }
            0 -> {
                cap = ramp(q, 0.12f, 0.22f)
                val m = ramp(q, 0.34f, 0.46f) - ramp(q, 0.78f, 0.90f)
                val shake = 0.03f * sin(q * 75f) * ramp(q, 0.20f, 0.23f) * (1f - ramp(q, 0.31f, 0.34f))
                at(hr, 0.10f, 1.26f + shake, -0.34f, 0.065f, 1.60f, -0.115f, m)
                at(dir, 0.05f, 1f, -0.1f, -0.25f, -0.35f, 1f, m)
                at(hl, 0.055f, 1.36f, -0.33f, -0.30f, 1.10f, -0.18f, cap)
                nod = 0.42f * m
                e = 0.10f - 0.22f * m
            }
            else -> {
                wrap = ((q - 0.13f) / 0.72f).coerceIn(0f, 1f)
                pull = ramp(q, 0.86f, 0.90f)
                e = 0.14f; d = 0.10f
                at(hl, -0.17f, 1.36f, -0.40f, 0f, 0f, 0f, 0f)
                at(dir, 0f, 1f, 0f, 0f, 0f, 0f, 0f)
            }
        }
        unit()
    }
}
