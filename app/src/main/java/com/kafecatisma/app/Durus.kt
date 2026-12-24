package com.kafecatisma.app

import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Dışarıdan görünen askerin elleri ve gövdesi: hareket kliplerinin üstüne o anki işi ekler. */
class Durus(private val soldier: SkinModel, private val game: Game) {
    /** Oyuncunun kendi askerinde ellerin yumuşakça izlediği hedefler. */
    private val handL = FloatArray(4)
    private val handR = FloatArray(4)
    private var shootT = 0f
    private var raise = 0f
    private fun aimAt(o: FloatArray, x: Float, y: Float, z: Float, k: Float) { o[0] = x; o[1] = y; o[2] = z; o[3] = k }

    /** Dışarıdan görünen iş: nişan yüksekliği, şarjör değiştirme, bomba, yumruk, sargı. Yerler göğse göre (sağ +x, ileri -z). */
    fun pose(f: Fighter, dt: Float, gunUp: Float) {
        val own = f === game.player
        val l = soldier.reachL
        val r = soldier.reachR
        val lx = l[0]; val ly = l[1]; val lz = l[2]
        soldier.relax()
        if (own && game.phase != Game.MENU) {
            // Silah koşarken aşağıda taşınır; ateş edilince namlu hedefe kalkar, bir süre orada kalır
            if (f.flash > 0f || game.input.fire && !game.nadeOut) shootT = 1.4f else shootT -= dt
            val up = shootT > 0f && !f.melee && !game.nadeOut && f.healT <= 0f && f.reloadT <= 0f
            raise += ((if (up) 1f else 0f) - raise) * min(1f, dt * (if (up) 20f else 6f))
            soldier.aimA = ((if (game.tpOut) game.tpPitch else f.pitch) - gunUp.coerceIn(-0.7f, 0.3f) * raise).coerceIn(-0.95f, 0.95f) * (1f - f.carry)
        }
        val shown = gun(f)
        val sw = stow(f)
        if (sw > 0f) {
            // Silah değiştirme: sağ el eskisini sırta (tabancayı kılıfa) koyar, yenisini oradan alır
            put(if (shown.slot == 0 && shown.id != 1 || shown.slot >= 2) HOLSTER else BACK)
            soldier.carryK = sw
            soldier.carryL = 0f
        } else if (f.carry > 0.002f) {
            put(if (shown.id == 0 || shown.id == 6) LOW else PORT)
            soldier.carryK = smooth(f.carry)
            soldier.carryL = if (shown.id == 0 || shown.id == 6) 0f else 1f
        }
        l[0] = lx; l[1] = ly; l[2] = lz
        var fast = 15f
        if (sw > 0f) aimAt(l, -0.17f, -0.20f, -0.26f, sw)
        else if (f.drawT > Game.DRAW_IN && f.rack) {
            // Kurma kolu: el uzanır, çeker, bırakır
            val w = f.weapon
            val q = (f.drawT - Game.DRAW_IN) / Game.rackLen(w)
            val ev = Game.rackEv(w)
            val k = smooth((q / 0.18f).coerceIn(0f, 1f)) * (1f - smooth(((q - 0.72f) / 0.28f).coerceIn(0f, 1f)))
            val pull = 0.13f * (ramp(q, ev[0] - 0.13f, ev[0]) - ramp(q, ev[1], ev[1] + 0.05f))
            if (w.id == 2 || w.id == 9 || w.scope) aimAt(r, 0.13f, 0.02f, -0.32f + pull, k) else aimAt(l, 0.03f, 0.03f, -0.36f + pull, k)
            fast = 30f
        } else if (f.healT > 0f) {
            med.set(f.healKind, 1f - f.healT / Hava.MED_TIME[f.healKind.coerceIn(0, 2)])
            aimAt(r, med.hr[0], med.hr[1], med.hr[2], med.k)
            aimAt(l, med.hl[0], med.hl[1], med.hl[2], med.k)
            soldier.nod = med.nod
            fast = 45f
        } else if (own && game.nadeOut) {
            aimAt(l, -0.20f, -0.16f, -0.24f, 1f)
            if (game.windT >= 0f) { aimAt(r, 0.14f, 0.30f, -0.48f, 1f); fast = 26f }
            else if (game.cookT >= 0f) aimAt(r, 0.32f, 0.34f, 0.10f, 1f)
            else aimAt(r, 0.18f, 0.02f, -0.34f, 1f)
        } else if (own && game.throwT > 0f) {
            aimAt(l, -0.20f, -0.16f, -0.24f, 1f)
            aimAt(r, 0.04f, -0.04f, -0.50f, 1f)
        } else if (f.slot == 3) {
            val q = Game.PUNCH - game.stabT
            val hit = own && game.stabT > 0f && q < Game.PUNCH_HIT + 0.09f
            aimAt(r, 0.14f, 0.03f, -0.29f, 1f)
            aimAt(l, -0.13f, 0.05f, -0.34f, 1f)
            if (hit) { aimAt(if (game.punchRight) r else l, 0.02f, 0.14f, -0.60f, 1f); fast = 28f }
        } else if (f.reloadT > 0f) {
            // Sol el şarjöre, beldeki cebe, yeniden şarjöre ve tutamağa gider
            val w = f.weapon
            val q = (1f - f.reloadT / w.reload).coerceIn(0f, 1f)
            val k = if (q < 0.10f) smooth(q / 0.10f) else if (q > 0.74f) 1f - smooth(min(1f, (q - 0.74f) / 0.16f)) else 1f
            val c = if (w.pellets > 1) 0.5f - 0.5f * cos((q - 0.10f).coerceIn(0f, 0.64f) / 0.16f * 6.2832f)
                else ramp(q, 0.12f, 0.28f) * (1f - ramp(q, 0.40f, 0.58f))
            aimAt(l, 0.06f - 0.24f * c, -0.06f - 0.26f * c, -0.33f + 0.18f * c, k)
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
            val u = 0.40f - 0.30f * max(0f, turn * sg) - 0.32f * f.brake
            aimAt(if (side == 0) soldier.reachL else soldier.reachR, sg * 0.25f, 0.08f + u * c + 0.08f * s, u * s - 0.08f * c, k)
        }
    }

    val med = Tedavi()

    companion object {
        // Sağ bileğin göğse göre yeri (x, y, z) ve silahın dönüşü (x, y, z derece)
        private val PORT = floatArrayOf(0.17f, -0.20f, -0.22f, 30f, 62f, -10f)
        private val LOW = floatArrayOf(0.20f, -0.36f, -0.16f, -50f, 15f, 0f)
        private val BACK = floatArrayOf(0.20f, 0.28f, 0.10f, 120f, 0f, 10f)
        private val HOLSTER = floatArrayOf(0.25f, -0.44f, 0.05f, -95f, 0f, 0f)

        /** Elde görünen silah: değiştirirken ilk anda hâlâ eskisidir. */
        fun gun(f: Fighter): Weapon = f.oldGun?.takeIf { f.drawT in 0f..Game.DRAW_OUT } ?: f.weapon
        /** Elin sırta uzanması: 0 silah önde, 1 el sırtta. */
        fun stow(f: Fighter): Float {
            val t = f.drawT
            if (t < 0f || t >= Game.DRAW_IN) return 0f
            val k = if (t < Game.DRAW_OUT) (if (f.oldGun == null) 1f else t / Game.DRAW_OUT) else 1f - (t - Game.DRAW_OUT) / (Game.DRAW_IN - Game.DRAW_OUT)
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
 * Sağlık malzemesi kullanma hareketi, dışarıdan (süreye oranlı 0..1): 0 hap şişesini açıp içer, 1 sargıyı sol ön koluna dolar, 2 iğneyi koluna batırıp basar.
 * Birinci şahıstaki eşi: araclar/handpose.py tedavi_frame (arms.skn fp_h0..2).
 */
class Tedavi {
    /** Bileklerin göğse göre yeri ve ağırlığı. */
    val hr = FloatArray(3)
    val hl = FloatArray(3)
    var k = 0f
    /** Eşyanın ekseni (gövde uzayında), kolun yönü. */
    val dir = FloatArray(3)
    private val e = FloatArray(3)
    /** İğnenin pistonu, sargının kapladığı pay, başın geri yatması, kapağın açılması (hepsi 0..1; nod radyan). */
    var press = 0f
    var wrap = 0f
    var nod = 0f
    var cap = 0f

    private fun ramp(t: Float, a: Float, b: Float): Float { val u = ((t - a) / (b - a)).coerceIn(0f, 1f); return u * u * (3f - 2f * u) }
    private fun mix(a: Float, b: Float, k: Float) = a + (b - a) * k
    private fun unit(o: FloatArray, x: Float, y: Float, z: Float) { val l = kotlin.math.sqrt(x * x + y * y + z * z).coerceAtLeast(1e-5f); o[0] = x / l; o[1] = y / l; o[2] = z / l }

    fun set(kind: Int, q: Float) {
        k = ramp(q, 0f, 0.10f) * (1f - ramp(q, 0.90f, 1f))
        press = 0f; wrap = 0f; nod = 0f; cap = 1f
        var rx: Float; var ry: Float; var rz: Float
        var lx: Float; var ly: Float; var lz: Float
        when (kind) {
            2 -> {
                lx = -0.02f; ly = -0.10f; lz = -0.40f
                unit(e, -0.80f, -0.36f, 0.46f)
                val a = ramp(q, 0.20f, 0.32f)
                val j = ramp(q, 0.34f, 0.375f) - ramp(q, 0.74f, 0.79f)
                val c = ramp(q, 0.82f, 0.90f)
                unit(dir, -0.50f, -0.82f, -0.20f)
                val bx = lx + e[0] * 0.13f + dir[0] * (0.085f * j - 0.215f)
                val by = ly + e[1] * 0.13f + dir[1] * (0.085f * j - 0.215f)
                val bz = lz + e[2] * 0.13f + dir[2] * (0.085f * j - 0.215f)
                rx = mix(mix(0.13f, bx, a), 0.20f, c)
                ry = mix(mix(-0.055f, by, a), -0.12f, c)
                rz = mix(mix(-0.36f, bz, a), -0.34f, c)
                unit(dir, mix(0.12f, dir[0], a), mix(1f, dir[1], a), mix(-0.12f, dir[2], a))
                press = ramp(q, 0.42f, 0.70f)
            }
            0 -> {
                val m = ramp(q, 0.36f, 0.52f) - ramp(q, 0.76f, 0.92f)
                val shake = 0.016f * sin(q * 70f) * ramp(q, 0.20f, 0.24f) * (1f - ramp(q, 0.30f, 0.34f))
                rx = mix(0.05f, 0.025f, m); ry = mix(-0.10f + shake, 0.105f, m); rz = mix(-0.36f, -0.175f, m)
                unit(dir, mix(0.05f, -0.15f, m), mix(1f, -0.25f, m), mix(-0.1f, 1f, m))
                nod = 0.30f * m
                cap = ramp(q, 0.10f, 0.24f)
                lx = mix(0.025f, -0.20f, cap); ly = mix(-0.035f, -0.13f, cap); lz = -0.36f
            }
            else -> {
                wrap = ((q - 0.12f) / 0.74f).coerceIn(0f, 1f)
                lx = 0.045f; ly = -0.105f; lz = -0.40f
                unit(e, -0.84f, -0.26f, 0.46f)
                // El, kolun çevresinde beş tur döner
                val s = 0.055f + 0.15f * wrap
                val n = kotlin.math.sqrt(e[0] * e[0] + e[1] * e[1])
                val px = e[1] / n; val py = -e[0] / n
                val ux = -e[2] * py; val uy = e[2] * px; val uz = e[0] * py - e[1] * px
                val a = wrap * 31.416f + 0.6f
                val t = ramp(q, 0.86f, 0.90f)
                val c = cos(a) * 0.092f; val d = sin(a) * 0.092f
                rx = lx + e[0] * s + px * c + ux * d + 0.10f * t
                ry = ly + e[1] * s + py * c + uy * d + 0.03f * t
                rz = lz + e[2] * s + uz * d + 0.05f * t
                dir[0] = e[0]; dir[1] = e[1]; dir[2] = e[2]
            }
        }
        // Gövdenin ölçüsüne: hedef avuçtur, bilek biraz geride
        if (kind == 0) { hr[0] = rx + 0.05f; hr[1] = ry + 0.11f; hr[2] = rz * 0.95f + 0.05f }
        else { hr[0] = rx * 1.10f + 0.05f; hr[1] = ry + 0.11f; hr[2] = rz * 0.80f + 0.05f }
        hl[0] = lx * 1.10f; hl[1] = ly + 0.14f; hl[2] = lz * 0.80f
    }
}
