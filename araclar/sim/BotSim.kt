package com.kafecatisma.app

import kotlin.math.hypot

/** Sessiz ses sınıfı: oyunu bulutta ekransız çalıştırmak için. */
class Sounds {
    fun click(volume: Float = 1f) {}
    fun magOut(rate: Float) {}
    fun magIn(rate: Float) {}
    fun rackBack(rate: Float) {}
    fun slideForward(rate: Float) {}
    fun weapon(kind: Int, volume: Float) {}
    fun step(volume: Float) {}
    fun hitTick() {}
    fun headDing() {}
    fun enemyPain(volume: Float, death: Boolean, voice: Boolean, flesh: Boolean) {}
    fun explosion(volume: Float) {}
    fun grenadeBounce(volume: Float) {}
    fun casing(volume: Float, rate: Float) {}
    fun hurt() {}
    fun say(what: Int, volume: Float, rate: Float) { said.merge(what, 1, Int::plus) }
    fun announce(winner: Int) { said.merge(10 + winner, 1, Int::plus) }
    val said = java.util.TreeMap<Int, Int>()
}

/** Botları hızlandırılmış oynatır: temas süresi, takılma, yığılma ve kazanma oranı. Oyuncu yerinde durur. */
private var dbg = 0
fun main() {
    izgara()
    bomba()
    kontrol()
    val dt = 1f / 30f
    (0 until 12).toList().parallelStream().forEach { job ->
        val size = job / 3 + 1
        val diff = job % 3
        val g = Game(Sounds())
        g.teamSize = size
        val contact = ArrayList<Float>()
        val length = ArrayList<Float>()
        val still = HashMap<String, Int>()
        var stuck = 0; var samples = 0; var piles = 0; var deaths = 0; var wins = 0; var losses = 0; var timeouts = 0
        repeat(6) {
            g.input.commands.add(Input.START_EASY + diff)
            g.update(dt)
            var guard = 0
            var t = 0f; var seen = -1f; var last = g.phase
            val pos = HashMap<Fighter, FloatArray>()
            while (g.phase != Game.MATCH_END && guard++ < 60000) {
                g.update(dt)
                if (g.phase == Game.LIVE) {
                    if (last != Game.LIVE) { t = 0f; seen = -1f; pos.clear() }
                    t += dt
                    val p = g.player
                    if (seen < 0f) for (f in g.fighters) if (f.team == 1 && f.alive &&
                        g.world.clear(f.x, f.eyeY, f.z, p.x, p.eyeY, p.z) && hypot(f.x - p.x, f.z - p.z) < 45f) { seen = t; contact.add(t); break }
                    if ((t / dt).toInt() % 180 == 0) for (f in g.fighters) {
                        val s = f.ai ?: continue
                        if (!f.alive) continue
                        val o = pos[f]
                        if (o != null) {
                            samples++
                            if (hypot(f.x - o[0], f.z - o[1]) < 0.4f && s.state != Game.B_FIGHT) {
                                stuck++
                                val k = "${(f.x / 2).toInt() * 2},${(f.z / 2).toInt() * 2}"
                                still[k] = (still[k] ?: 0) + 1
                                if (false) {
                                    val n = if (s.pathI < s.path.size) g.world.nodes[s.path[s.pathI]] else null
                                    println("DBG %.2f,%.2f y=%.2f durum=%d hedef %.1f,%.1f yol=%d/%d sonraki=%s tutma=${s.holdT} hiz=%.2f takil=%.1f zemin=%.2f".format(f.x, f.z, f.y, s.state, s.goalX, s.goalZ, s.pathI, s.path.size, n?.let { "%.2f,%.2f".format(it[0], it[1]) }, f.speedNow, s.stuckT, g.world.groundAt(f.x, f.z, 0.27f, f.y)))
                                }
                            }
                        }
                        pos[f] = floatArrayOf(f.x, f.z)
                    }
                } else if (last == Game.LIVE) {
                    length.add(t)
                    if (t > 104f) timeouts++
                    when (g.lastWinner) { 1 -> wins++; 2 -> losses++ }
                    val d = g.fighters.filter { !it.alive && it !== g.player }
                    deaths += d.size
                    for (i in d.indices) if ((0 until i).any { hypot(d[i].x - d[it].x, d[i].z - d[it].z) < 0.9f }) piles++
                }
                last = g.phase
            }
        }
        contact.sort()
        fun q(a: List<Float>, k: Float) = if (a.isEmpty()) -1f else a[((a.size - 1) * k).toInt()]
        println("%dv%d zor=%d round=%d ilkGorus min/orta %.1f/%.1f sure orta %.0f sureDoldu=%d kazan=%d kaybet=%d durgun=%d/%d yigilma=%d/%d enCok=%s".format(
            size, size, diff, length.size, q(contact, 0f), q(contact, .5f), q(length.sorted(), .5f), timeouts, wins, losses, stuck, samples, piles, deaths,
            still.entries.sortedByDescending { it.value }.take(4).joinToString { it.key + "x" + it.value }))
    }
}

/** Yeni özelliklerin denetimi: sıfırlama, isimler, tablo sayıları, ölüm kamerası, konuşmalar. */
private fun kontrol() {
    val dt = 1f / 30f
    for (size in 1..4) {
        val snd = Sounds()
        val g = Game(snd)
        g.teamSize = size
        val bad = java.util.TreeMap<String, Int>()
        fun check(ok: Boolean, what: String) { if (!ok) bad.merge(what, 1, Int::plus) }
        var deadLive = 0f; var killSec = 0f; val killLens = ArrayList<Float>(); var mateSec = 0f; var steps = 0; var minCam = 99f
        repeat(4) {
            g.input.commands.add(Input.START_EASY + 1)
            var last = -1; var guard = 0
            do {
                g.update(dt)
                val p = g.player
                if (g.phase == Game.BUY && last != Game.BUY) {
                    check(!g.aiming && !g.input.aim && !g.input.crouch && !g.input.fire, "sifirlama")
                    check(p.hp == 100f && p.reloadT == 0f && g.spec == null, "can/kamera")
                    for (s in 0..1) { val w = if (s == 0) Weapons.pistol else p.primary; if (w != null) check(p.mag[s] == w.mag && p.reserve[s] == w.reserve, "mermi") }
                    check(g.fighters.map { it.name }.toSet().size == size * 2, "isim")
                    g.input.aim = true
                }
                if (g.phase == Game.LIVE) {
                    if (last == Game.BUY) check(!g.input.aim, "baslangic durbun")
                    if (p.alive) { g.input.aim = true; g.input.crouch = true; g.input.fire = (guard / 40) % 3 == 0; killSec = 0f }
                }
                if (!p.alive && g.phase != Game.MATCH_END) {
                    val s = g.spec
                    if (g.killT > 0f) { check(s === g.killer && s!!.team == 1, "olduren"); killSec += dt }
                    else {
                        if (killSec > 0f) { killLens.add(killSec); killSec = 0f }
                        if (g.phase == Game.LIVE) {
                            deadLive += dt
                            val mates = g.fighters.count { it !== p && it.team == 0 && it.alive }
                            if (mates > 0) { check(s != null && s !== p && s.team == 0, "arkadas izleme"); mateSec += dt }
                            if (guard % 60 == 0) { g.input.commands.add(Input.SPEC_NEXT); steps++ }
                        }
                    }
                    check(!g.world.blocked(g.camX, g.camZ, 0.005f, g.camY - 0.405f, g.camY + 0.005f), "kamera duvarda")
                    if (s != null) minCam = minOf(minCam, hypot(g.camX - s.x, g.camZ - s.z))
                }
                last = g.phase
            } while (g.phase != Game.MATCH_END && guard++ < 60000)
            val f = g.fighters
            check(f.filter { it.team == 0 }.sumOf { it.kills } <= f.filter { it.team == 1 }.sumOf { it.deaths }, "tablo")
            check(f.filter { it.team == 1 }.sumOf { it.kills } <= f.filter { it.team == 0 }.sumOf { it.deaths }, "tablo")
            check(f.sumOf { it.deaths } > 0, "olum sayisi")
        }
        println("DBG kontrol ${size}v$size hatalar=$bad oldurenSn=${killLens.map { "%.1f".format(it) }.distinct()} arkadasSn=%.0f gecis=$steps enYakinKamera=%.2f konusma=${snd.said}".format(mateSec, minCam))
    }
}

/** El bombası: yol çizgisi gerçek atışla aynı mı, sokakta görünmez engele takılıyor mu, 6 saniye ve iptal çalışıyor mu. */
private fun bomba() {
    val dt = 1f / 60f
    val g = Game(Sounds())
    val p = g.player
    fun start() {
        g.teamSize = 1
        g.input.commands.add(Input.START_EASY); g.update(dt)
        g.input.commands.add(Input.READY); g.update(dt)
        // Rakip uzak köşede kalsın
        for (f in g.fighters) if (f !== p) { f.x = 62f; f.z = 46f; f.grenades = 0 }
    }
    fun step() { for (f in g.fighters) if (f !== p) { f.x = 62f; f.z = 46f; f.hp = 100f }; g.update(dt) }
    fun ok(b: Boolean, n: String) = println("DBG bomba ${if (b) "tamam" else "HATA"}: $n")
    val r = java.util.Random(3)
    var worst = 0f; var open = 0; var short = 0; var minFar = 99f; var maxFar = 0f; var n = 0; var maxH = 0f; var sameFuse = 0f
    repeat(160) { k ->
        start()
        val nd = g.world.nodes[r.nextInt(g.world.nodes.size)]
        p.x = nd[0]; p.z = nd[1]; p.y = 0f; p.hp = 100f; p.grenades = 1
        val yaw = r.nextFloat() * 6.28f; val pitch = -0.1f + 0.15f * (k % 5)
        g.input.commands.add(Input.GRENADE)
        repeat(30) { step() }
        g.input.fire = true
        repeat(20 + r.nextInt(60)) { p.yaw = yaw; p.pitch = pitch; step() }
        if (g.arcN < 2) { println("DBG bomba HATA: cizgi yok (${p.alive} ${g.phase} ${g.nadeOut} ${g.cookT})"); return@repeat }
        val left = g.cookT
        val arc = g.arc.copyOf(); val an = g.arcN
        g.input.fire = false; p.yaw = yaw; p.pitch = pitch; step()
        val b = g.grenades.lastOrNull() ?: return@repeat
        sameFuse = maxOf(sameFuse, kotlin.math.abs(b.fuse - left))
        val sx = b.x; val sz = b.z
        // Çizginin sonuna en yakın geçiş
        var near = 99f; var steps = 0; var far = 0f
        while (g.grenades.contains(b) && steps++ < 600) {
            val e = an * 3 - 3
            near = minOf(near, kotlin.math.sqrt((b.x - arc[e]) * (b.x - arc[e]) + (b.y - arc[e + 1]) * (b.y - arc[e + 1]) + (b.z - arc[e + 2]) * (b.z - arc[e + 2])))
            far = maxOf(far, hypot(b.x - sx, b.z - sz)); maxH = maxOf(maxH, b.y)
            step(); p.hp = 100f
        }
        worst = maxOf(worst, near); n++
        // Önü 14 m açık olan sokak atışları uzağa gitmeli
        val dx = kotlin.math.sin(yaw); val dz = -kotlin.math.cos(yaw); val h = RayHit()
        val inCafe = nd[0] in g.world.cafeX..g.world.cafeX + 24f && nd[1] in g.world.cafeZ..g.world.cafeZ + 16f
        if (!inCafe && pitch >= 0.1f && listOf(0.1f, 0.7f, 1.5f, 3f, 5f).all { !g.world.raycast(nd[0], it, nd[1], dx, 0f, dz, 14f, h) }) {
            open++; if (far < 9f) short++; minFar = minOf(minFar, far); maxFar = maxOf(maxFar, far)
        }
    }
    println("DBG bomba atis=$n cizgiSapmasi=%.2f m acikSokak=$open kisa=$short menzil=%.1f-%.1f m tepe=%.1f m fitilFarki=%.3f".format(worst, minFar, maxFar, maxH, sameFuse))
    ok(worst < 0.35f && n > 150, "cizgi gercek atisla ayni"); ok(open > 3 && short == 0, "acik alanda onune dusmuyor")
    // 6 saniye elde tutunca patlar
    start(); p.hp = 100f; p.grenades = 1; g.input.commands.add(Input.GRENADE); repeat(30) { step() }
    g.input.fire = true; var t = 0
    while (p.alive && t < 1000) { step(); t++ }
    ok(t * dt in 5.9f..6.2f && !p.alive && p.grenades == 0, "elde patladi %.2f sn".format(t * dt)); g.input.fire = false
    // İptal: bomba cepte kalır, basılı parmak ateş etmez, bırakıp basınca silah çalışır
    start(); p.hp = 100f; p.grenades = 1; g.input.commands.add(Input.GRENADE); repeat(30) { step() }
    val mag = p.mag[p.slot]
    g.input.fire = true; repeat(60) { step() }; ok(g.cookT > 0f, "pim cekildi")
    g.input.commands.add(Input.CANCEL_NADE); repeat(90) { step() }
    ok(!g.nadeOut && p.grenades == 1 && g.grenades.isEmpty() && p.mag[p.slot] == mag, "iptal")
    g.input.fire = false; repeat(5) { step() }; g.input.fire = true; repeat(5) { step() }
    ok(p.mag[p.slot] == mag - 1 && g.casings.size == 1, "iptalden sonra silah ve kovan")
    g.input.fire = false; repeat(120) { step() }
    ok(g.casings.all { it.rest && it.y < 1.2f }, "kovan yerde durdu")
}

/** Hızlı ışın hesabı, bütün kutuları deneyen yavaş hesapla aynı sonucu veriyor mu? */
private fun izgara() {
    val w = World(); val r = java.util.Random(9); val a = RayHit(); val b = RayHit(); var bad = 0; var hits = 0
    repeat(200000) {
        val ox = r.nextFloat() * w.W; val oy = r.nextFloat() * 4f; val oz = r.nextFloat() * w.D
        val yaw = r.nextFloat() * 6.2832f; val p = if (it % 3 == 0) 0f else (r.nextFloat() - 0.5f) * 3f
        val c = kotlin.math.cos(p); val dx = if (it % 50 == 0) 0f else kotlin.math.sin(yaw) * c; val dz = -kotlin.math.cos(yaw) * c; val dy = kotlin.math.sin(p)
        val m = if (it % 2 == 0) 80f else r.nextFloat() * 12f
        w.raycast(ox, oy, oz, dx, dy, dz, m, a); w.raycastAll(ox, oy, oz, dx, dy, dz, m, b)
        if (b.hit) hits++
        if (a.hit != b.hit || kotlin.math.abs(a.t - b.t) > 1e-4f) bad++
        // Zemin ve gövde sorguları
        val y = r.nextFloat() * 2f; var g = 0f; var bl = false; val rr = 0.05f + r.nextFloat() * 0.6f
        for (s in w.solids) {
            if (s.y1 <= y + 0.45f && ox + rr > s.x0 && ox - rr < s.x1 && oz + rr > s.z0 && oz - rr < s.z1) g = maxOf(g, s.y1)
            if (s.y1 > y + 0.4f && s.y0 < y + 1.7f) { val ex = ox - ox.coerceIn(s.x0, s.x1); val ez = oz - oz.coerceIn(s.z0, s.z1); if (ex * ex + ez * ez < rr * rr) bl = true }
        }
        if (g != w.groundAt(ox, oz, rr, y) || bl != w.blocked(ox, oz, rr, y, y + 1.7f)) bad++
    }
    println("DBG izgara ${if (bad == 0) "tamam" else "HATA"}: farkli=$bad / 200000, carpan=$hits")
}
