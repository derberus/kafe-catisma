package com.kafecatisma.app

import kotlin.math.cos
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
            val t = f.healT * 7f
            aimAt(r, 0.08f, -0.10f + 0.02f * sin(t * 0.7f), -0.30f, 1f)
            aimAt(l, -0.06f + 0.05f * sin(t), -0.10f + 0.05f * cos(t), -0.31f, 1f)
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
