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
    fun hurt() {}
}

/** Botları hızlandırılmış oynatır: temas süresi, takılma, yığılma ve kazanma oranı. Oyuncu yerinde durur. */
private var dbg = 0
fun main() {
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
                                if (size >= 3 && s.holdT <= 0f && dbg++ < 14) {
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
