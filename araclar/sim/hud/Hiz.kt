package com.kafecatisma.app

import android.content.Context

/** 4v4 çatışmada bir karenin işlemci yükü: oyun hesabı ve asker iskeletleri. Sürümler arası karşılaştırma için. */
fun hizOlc() {
    val mx = java.lang.management.ManagementFactory.getThreadMXBean() as com.sun.management.ThreadMXBean
    val id = Thread.currentThread().id
    val g = Game(Sounds()); g.teamSize = 4
    val p = g.player
    val t = ArrayList<Long>(); var bytes = 0L; var ops = 0L
    val dt = 1f / 60f
    var frame = 0
    while (t.size < 9000 && frame++ < 400000) {
        if (g.phase == Game.MENU || g.phase == Game.MATCH_END) g.input.commands.add(Input.START_HARD)
        if (g.phase == Game.BUY) g.input.commands.add(Input.READY)
        val live = g.phase == Game.LIVE && p.alive
        if (live) {
            // Oyuncu kafenin önünde sürekli ateş eder
            p.hp = 100f; p.primary = Weapons.all[2]; p.slot = 1; p.mag[1] = 30; p.reloadT = 0f
            g.input.fire = true; p.yaw += 0.01f
        }
        val a0 = mx.getThreadAllocatedBytes(id); val n0 = System.nanoTime()
        g.update(dt)
        val n1 = System.nanoTime(); val a1 = mx.getThreadAllocatedBytes(id)
        if (live && frame > 3000) { t.add(n1 - n0); bytes += a1 - a0; ops += g.bloods.size + g.impacts.size + g.casings.size }
    }
    t.sort()
    println("DBG hiz oyun ort=%.3f ms p99=%.3f ms enKotu=%.2f ms cop=%d B/kare parca=%d kutu=%d".format(t.sum() / 1e6 / t.size, t[t.size * 99 / 100] / 1e6, t.last() / 1e6, bytes / t.size, ops / t.size, g.world.solids.size))
    val sk = ModelLoader.loadSkn(Context(), "soldier"); val out = FloatArray(sk.nv * 10); val c = sk.clips["run_r"]!!
    var n0 = 0L
    for (k in 0 until 6000) { if (k == 2000) n0 = System.nanoTime(); sk.skin(c, k * 0.013f, true, out) }
    println("DBG hiz iskelet 7 asker=%.3f ms/kare (%d kose)".format((System.nanoTime() - n0) / 1e6 / 4000 * 7, sk.nv))
}
