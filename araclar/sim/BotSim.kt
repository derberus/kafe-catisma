package com.kafecatisma.app

import kotlin.math.hypot

/** Kurma kolu sesleri: a aç, k kapat. */
var kurma = ""

/** Sessiz ses sınıfı: oyunu bulutta ekransız çalıştırmak için. */
class Sounds {
    fun click(volume: Float = 1f) {}
    fun magOut(rate: Float, volume: Float = 1f) { mek.add(volume) }
    fun magIn(rate: Float, volume: Float = 1f) { mek.add(volume) }
    fun rackBack(rate: Float, volume: Float = 1f) { mek.add(volume) }

    fun boltOpen(volume: Float) { kurma += "a" }
    fun boltClose(volume: Float) { kurma += "k" }
    fun slideForward(rate: Float, volume: Float = 1f) { mek.add(volume) }
    fun weapon(kind: Int, volume: Float, own: Boolean = false, pan: Float = 0f) { if (!own) said.merge(100, 1, Int::plus) }
    fun echo(kind: Int, volume: Float, pan: Float) { said.merge(101, 1, Int::plus) }
    fun water(volume: Float, pan: Float) { said.merge(102, 1, Int::plus) }
    val mek = ArrayList<Float>()
    fun step(volume: Float, ground: Int = 0) { if (ground > 0) said.merge(110 + ground, 1, Int::plus) }
    fun tail(kind: Int, indoor: Float, volume: Float) { said.merge(if (indoor > 0.5f) 51 else 50, 1, Int::plus) }
    fun medal(level: Int) { said.merge(60 + level, 1, Int::plus) }
    fun hitTick() {}
    fun headDing() {}
    fun enemyPain(volume: Float, death: Boolean, voice: Boolean, flesh: Boolean) {}
    fun explosion(volume: Float) {}
    fun knife(hit: Boolean) { said.merge(if (hit) 41 else 40, 1, Int::plus) }
    fun smokeHiss(volume: Float) { said.merge(42, 1, Int::plus) }
    fun flashBang(volume: Float) { said.merge(43, 1, Int::plus) }
    fun earRing(volume: Float) { said.merge(44, 1, Int::plus) }
    fun grenadeBounce(volume: Float) {}
    fun casing(volume: Float, rate: Float) {}
    fun hurt() {}
    fun heart(volume: Float) {}
    fun canopy(volume: Float) {}
    fun crawl(volume: Float) {}
    fun say(what: Int, volume: Float, rate: Float) { said.merge(what, 1, Int::plus) }
    fun plane(volume: Float) { said.merge(70, 1, Int::plus) }
    fun wind(volume: Float) { said.merge(71, 1, Int::plus) }
    fun chute(volume: Float) { said.merge(72, 1, Int::plus) }
    fun punch(hit: Boolean, volume: Float = 1f) { said.merge(if (hit) 78 else 77, 1, Int::plus) }
    fun kill() { said.merge(79, 1, Int::plus) }
    fun thud(volume: Float) { said.merge(80, 1, Int::plus) }
    var motor = 0f
    fun door(open: Boolean, volume: Float) { said.merge(if (open) 90 else 91, 1, Int::plus) }
    fun pickup(kind: Int, volume: Float) { said.merge(92 + kind, 1, Int::plus) }
    fun carHit(volume: Float) { said.merge(89, 1, Int::plus) }
    fun tyre(volume: Float) { said.merge(100, 1, Int::plus) }
    fun ignite(volume: Float) { said.merge(101, 1, Int::plus) }
    fun carBlast(volume: Float) { said.merge(102, 1, Int::plus) }
    fun fire(volume: Float) {}
    fun carDoor(volume: Float) { said.merge(97, 1, Int::plus) }
    fun starter(moto: Boolean) { said.merge(98, 1, Int::plus) }
    fun crash(volume: Float, hard: Boolean) { said.merge(99, 1, Int::plus) }
    fun engine(on: Boolean, moto: Boolean, rpm: Float, gas: Float, speed: Float, skid: Float, limp: Float = 0f) { motor = if (on) rpm else -1f }
    fun bulletPass(volume: Float) { said.merge(81, 1, Int::plus) }
    fun bulletHit(volume: Float) { said.merge(82, 1, Int::plus) }
    fun crate(volume: Float) { said.merge(73, 1, Int::plus) }
    fun heal(kind: Int, step: Int, volume: Float) { said.merge(74 + kind, 1, Int::plus) }
    fun mission(what: Int) { said.merge(20 + what, 1, Int::plus) }
    fun beep(volume: Float, rate: Float) { said.merge(30, 1, Int::plus) }
    fun announce(winner: Int) { said.merge(10 + winner, 1, Int::plus) }
    val said = java.util.TreeMap<Int, Int>()
}

/** Botları hızlandırılmış oynatır: temas süresi, takılma, yığılma ve kazanma oranı. Oyuncu yerinde durur. */
private var dbg = 0
fun main(args: Array<String>) {
    // Bulut işlerinde aynı anda koşar: sayı verilirse o büyük harita (bomba modu + takım savaşı), boş çağrı ilk harita
    if (args.isNotEmpty() && args[0] == "mod") { kariyer(); modKurallari(); modMaclari(); return }
    if (args.isNotEmpty() && args[0] == "hayat") { harita = World.KARAYEL; izgara(World(harita)); mermiVeEgilme(); hayatKurallari(); println("DBG hayat ${aractaOlum()}"); toplanma(); hayatMaclari(); return }
    if (args.isNotEmpty() && args[0] == "ag") { agOyunu(); return }
    if (args.isNotEmpty() && args[0] == "hava") { harita = World.ADA; izgara(World(harita)); parasutYenilik(); havaKurallari(); ucuncuSahis(); (0 until 8).toList().parallelStream().forEach { havaKurallari() }; kitler(); inisler(); havaMaclari(); return }
    if (args.isNotEmpty()) { harita = args[0].toInt(); izgara(World(harita)); haritaDenetimi(); bombaKurallari(); bombaMaclari(); takim(); return }
    izgara(World())
    bomba()
    yeniler()
    his()
    yerden()
    sesler()
    kontrol()
    takim()
}

/** Puan, seviye, günlük görev, ödül ve kaydın geri okunması. */
private fun kariyer() {
    fun ok(b: Boolean, n: String) = println("DBG kariyer ${if (b) "tamam" else "HATA"}: $n")
    val m = HashMap<String, Float>()
    val st = object : Career.Store { override fun get(key: String, def: Float) = m[key] ?: def; override fun put(values: Map<String, Float>) { m.putAll(values) } }
    var gun = 20000
    var k = Career(st) { gun }
    ok(k.level == 1 && Career.rankOf(1) == 0 && Career.levelOf(299) == 1 && Career.levelOf(300) == 2, "bas")
    for (l in 1 until Career.MAX_LEVEL) if (Career.start(l + 1) - Career.start(l) != Career.need(l) || Career.levelOf(Career.start(l + 1)) != l + 1 || Career.levelOf(Career.start(l + 1) - 1) != l) ok(false, "seviye $l")
    ok(Career.levelOf(9_000_000) == Career.MAX_LEVEL && Career.part(9_000_000) == 1f && Career.rankOf(40) == Career.RANKS.lastIndex, "en ust seviye, toplam ${Career.start(40)} puan")
    ok((0 until 60).all { val a = Career.pick(it); val b = Career.pick(it + 1); a.size == 3 && a[0] !== b[0] && a[1] !== b[1] && a[2] !== b[2] }, "gorevler her gun degisir")
    ok(!k.wear(Career.SKINS[1]) && k.skin == 0, "kilitli kaplama takilmaz")
    val t = Career.Tally(); repeat(15) { t.kill(Weapons.all[2], it < 5, false) }; t.rounds = 5
    val g = k.finish(t, true, true, 1)
    ok(g.lines.take(5).sumOf { it.second } == 300 + 50 + 75 + 60 + 120 && g.total == g.lines.sumOf { it.second } && k.xp == g.total && g.toLevel >= 2, "mac puani ${g.lines} = ${g.total}")
    ok(k.progress(0) > 0 && k.fresh && g.unlocked.isNotEmpty() && k.wear(Career.SKINS[1]) && k.skin == 1, "odul acildi ve takildi")
    k = Career(st) { gun }; ok(k.xp == g.total && k.skin == 1 && k.matches == 1 && k.wins == 1 && k.kills == 15 && k.progress(0) > 0, "kayit geri okundu")
    // Biten görev ikinci kez puan vermez; ertesi gün yenisi gelir
    val z = Career.Tally(); repeat(15) { z.kill(Weapons.all[2], false, false) }; repeat(4) { k.finish(z, true, true, 1) }
    val a = k.progress(0); val r = k.finish(z, true, true, 1); ok(a == k.tasks()[0].goal && r.lines.none { it.first.contains(k.tasks()[0].text) }, "gorev bir kez odenir")
    gun++; ok((0..2).all { k.progress(it) == 0 }, "yeni gun yeni gorev")
    val q = k.finish(Career.Tally().also { it.kill(Weapons.all[0], false, false) }, false, false, 0); ok(q.lines[0].second == 20 && q.lines[1].second == -4 && k.matches == 6, "yarida birakilan mac ${q.lines}")
    // Gerçek maç: puan bir kez yazılır, öldürme sayısı tutar
    for ((mode, size) in listOf(Game.NORMAL to 2, Game.FFA to 4, Game.BOMB to 2)) {
        val s = Career(object : Career.Store { val x = HashMap<String, Float>(); override fun get(key: String, def: Float) = x[key] ?: def; override fun put(values: Map<String, Float>) { x.putAll(values) } }) { gun }
        val o = Game(Sounds()); o.career = s; o.wantMode = mode; o.wantMap = World.MEYDAN; o.teamSize = size; o.startMatch(0); o.player.ai = Brain()
        var n = 0; while (o.phase != Game.MATCH_END && n++ < 60000) o.update(1f / 30f)
        val e = s.last; val x = s.xp; repeat(30) { o.update(1f / 30f) }
        ok(o.phase == Game.MATCH_END && e != null && e.total > 0 && s.xp == x && s.matches == 1 && s.kills == o.player.kills && o.tally.kills == o.player.kills && (o.ffa || o.tally.rounds == o.pScore), "mac turu $mode: ${e?.lines} oldurme=${o.player.kills}")
        o.input.commands.add(Input.TO_MENU); o.update(1f / 30f); ok(s.xp == x && s.last == null, "menuye donunce iki kez yazilmaz")
    }
}

/** Denenen harita. */
private var harita = World.CARSI

/** Takım savaşı: her takım boyu ve zorlukta tam maçlar. */
private fun takim() {
    val dt = 1f / 30f
    (0 until 12).toList().parallelStream().forEach { job ->
        val size = job / 3 + 1
        val diff = job % 3
        val g = Game(Sounds())
        g.teamSize = size
        g.wantMap = harita
        val contact = ArrayList<Float>()
        val length = ArrayList<Float>()
        val still = HashMap<String, Int>()
        var stuck = 0; var samples = 0; var piles = 0; var deaths = 0; var wins = 0; var losses = 0; var timeouts = 0
        repeat(if (harita == World.CARSI) 6 else 2) {
            g.input.commands.add(Input.START_EASY + diff)
            repeat(6) { g.update(dt) }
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
                                if ((still[k] ?: 0) in 4..7 && (f.x - o[0]) * (f.x - o[0]) + (f.z - o[1]) * (f.z - o[1]) < 0.0004f) {
                                    val n = if (s.pathI < s.path.size) g.world.nodes[s.path[s.pathI]] else null
                                    println("DBG %.2f,%.2f y=%.2f durum=%d hedef %.1f,%.1f yol=%d/%d sonraki=%s tutma=${s.holdT} kay=${s.slideT} takim=${f.team} aglar=${g.world.links[g.world.nearestNode(f.x, f.z, true)].size} hiz=%.2f takil=%.1f zemin=%.2f".format(f.x, f.z, f.y, s.state, s.goalX, s.goalZ, s.pathI, s.path.size, n?.let { "%.2f,%.2f".format(it[0], it[1]) }, f.speedNow, s.stuckT, g.world.groundAt(f.x, f.z, 0.27f, f.y)))
                                }
                            }
                        }
                        pos[f] = floatArrayOf(f.x, f.z)
                    }
                } else if (last == Game.LIVE) {
                    length.add(t)
                    if (t > g.roundTime - 1f) timeouts++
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

/** Büyük harita: doğuş yerleri açık mı, her yere yol var mı, bölgelerde bomba kurulacak yer var mı, hesap süreleri. */
private fun haritaDenetimi() {
    var t0 = System.nanoTime()
    val w = World(harita)
    val ms = (System.nanoTime() - t0) / 1e6
    val bad = ArrayList<String>()
    for (s in w.attackSpawns.toList() + w.defendSpawns.toList()) if (w.blocked(s[0], s[1], 0.35f, 0f, 1.7f)) bad.add("dogus ${s[0]},${s[1]}")
    for ((i, s) in w.sites.withIndex()) { val n = w.nodes.count { it[0] > s[0] + 0.5f && it[1] > s[1] + 0.5f && it[0] < s[2] - 0.5f && it[1] < s[3] - 0.5f }; if (n < 3) bad.add("bolge $i nokta $n") }
    val r = java.util.Random(5); var none = 0; var len = 0; t0 = System.nanoTime()
    repeat(400) { val p = w.path(r.nextInt(w.nodes.size), r.nextInt(w.nodes.size), 1.1f, it); if (p.isEmpty()) none++; len += p.size }
    val us = (System.nanoTime() - t0) / 1e3 / 400
    fun walk(a: FloatArray, s: FloatArray): Float { val p = w.path(w.nearestNode(a[0], a[1], true), w.nearestNode((s[0] + s[2]) / 2, (s[1] + s[3]) / 2, true)); var d = 0f; for (i in 1 until p.size) d += hypot(w.nodes[p[i]][0] - w.nodes[p[i - 1]][0], w.nodes[p[i]][1] - w.nodes[p[i - 1]][1]); return d }
    println("DBG harita$harita ${if (bad.isEmpty() && none == 0) "tamam" else "HATA $bad"} kurulum=%.0f ms nokta=${w.nodes.size} yolsuz=$none yol=%.0f us uzaklik kuran A %.0f B %.0f savunan A %.0f B %.0f m".format(ms, us, walk(w.attackSpawns[0], w.sites[0]), walk(w.attackSpawns[0], w.sites[1]), walk(w.defendSpawns[0], w.sites[0]), walk(w.defendSpawns[0], w.sites[1])))
}

private fun bombaMaci(size: Int, diff: Int): Game {
    val g = Game(Sounds()); g.teamSize = size
    g.input.commands.add(Input.MAP + harita); g.input.commands.add(Input.MODE + 1); g.input.commands.add(Input.START_EASY + diff)
    repeat(6) { g.update(1f / 60f) }
    return g
}

/** Kurallar tek tek: kurma, imha, patlama, ölenler, süre, round sayısı. */
private fun bombaKurallari() {
    val dt = 1f / 60f
    fun ok(b: Boolean, n: String) = println("DBG kural ${if (b) "tamam" else "HATA"}: $n")
    fun fresh(round: Int): Game {
        val g = bombaMaci(2, 0)
        if (round > 1) { g.round = round - 1; val m = Game::class.java.getDeclaredMethod("startRound"); m.isAccessible = true; m.invoke(g) }
        g.input.commands.add(Input.READY); g.update(dt)
        return g
    }
    fun freeze(g: Game, sec: Float, keep: Boolean = true) {
        // Botlar kendi köşelerinde donar: yalnız kurallar denenir
        var t = 0f
        while (t < sec && g.phase == Game.LIVE) {
            for (f in g.fighters) if (f !== g.player && f.alive) { val a = if (f.team == g.atkTeam) g.world.attackSpawns else g.world.defendSpawns; f.x = a[2][0]; f.z = a[2][1]; f.vx = 0f; f.vz = 0f; if (keep) f.hp = 100f }
            // Kıpırdamadan bekleyen oyuncu vurulup denemeyi bozmasın
            if (keep) g.player.protT = 1f
            g.update(dt); t += dt
        }
        if (keep) g.player.protT = 0f
    }
    fun kill(g: Game, f: Fighter, by: Fighter) { val m = Game::class.java.declaredMethods.first { it.name == "damage" }; m.isAccessible = true; m.invoke(g, f, 500f, by, false, false, 1f, 0f, 2, false) }
    fun go(g: Game, s: Int) { val a = g.world.sites[s]; val n = g.world.nodes.first { it[0] > a[0] + 0.5f && it[1] > a[1] + 0.5f && it[0] < a[2] - 0.5f && it[1] < a[3] - 0.5f }; g.player.x = n[0]; g.player.z = n[1]; g.player.y = 0f }
    fun plant(g: Game, s: Int) { go(g, s); freeze(g, 0.1f); g.input.use = true; freeze(g, 3.8f); g.input.use = false }
    var g = fresh(1)
    ok(g.world.id == harita && g.attacking && g.bomb.carrier === g.player, "ilk yarida oyuncu kurar, bomba onda")
    g.input.use = true; freeze(g, 5f); ok(g.bomb.state == Bomb.CARRIED && g.canUse == 0, "bolge disinda kurulmaz"); g.input.use = false
    go(g, 0); freeze(g, 0.1f); ok(g.canUse == 1, "bolgede KUR dugmesi"); g.input.use = true; freeze(g, 2f); g.input.use = false; freeze(g, 0.2f)
    ok(g.bomb.state == Bomb.CARRIED && g.useFrac == 0f, "yarida birakinca sifirlanir")
    plant(g, 0); ok(g.bomb.state == Bomb.PLANTED && g.bomb.site == 0, "kuruldu (can ${g.player.hp.toInt()}, durum ${g.bomb.state}, evre ${g.phase}, kullanan ${g.bomb.user?.name}, pay ${g.useFrac})")
    g.player.x = 10f; g.player.z = 47f; g.player.y = 0f
    val e = g.fighters.first { it.team == 1 }
    for (f in g.fighters.filter { it.team == 0 }) kill(g, f, e)
    ok(g.phase == Game.LIVE, "kuranlar olunce round surer"); freeze(g, 45f)
    ok(g.phase == Game.ROUND_END && g.lastWinner == 1 && g.bomb.state == Bomb.EXPLODED && g.pScore == 1, "patlayinca kuranlar kazanir")
    g = fresh(1); for (f in g.fighters.filter { it.team == 0 }) kill(g, f, g.fighters.first { it.team == 1 })
    ok(g.phase == Game.ROUND_END && g.lastWinner == 2, "kurmadan olurlerse savunan kazanir")
    g = fresh(1); for (f in g.fighters.filter { it.team == 1 }) kill(g, f, g.player); ok(g.lastWinner == 1 && g.phase == Game.ROUND_END, "rakip bitince round biter")
    g = fresh(1); plant(g, 1); for (f in g.fighters.filter { it.team == 1 }) kill(g, f, g.player); ok(g.lastWinner == 1 && g.phase == Game.ROUND_END, "kuruluyken savunan biterse kuran kazanir")
    g = fresh(1); freeze(g, 125f); ok(g.lastWinner == 2 && g.phase == Game.ROUND_END, "sure dolarsa savunan kazanir")
    // İkinci yarı: rakip kurar
    g = fresh(6); ok(!g.attacking && g.bomb.carrier?.team == 1 && g.player.x > g.world.W / 2f, "ikinci yarida rakip kurar")
    val c = g.bomb.carrier!!; val pl = Game::class.java.getDeclaredMethod("plantBomb", Fighter::class.java); pl.isAccessible = true
    val s = g.world.sites[1]; c.x = (s[0] + s[2]) / 2; c.z = (s[1] + s[3]) / 2; c.y = 0f; pl.invoke(g, c)
    for (f in g.fighters.filter { it.team == 1 }) kill(g, f, g.player); ok(g.phase == Game.LIVE, "rakip kurup oldu, round surer")
    // Yeri söylenmez: uzaktayken işaret yok, iki bölge de aranır
    g.player.x = g.world.defendSpawns[0][0]; g.player.z = g.world.defendSpawns[0][1]; g.player.y = 0f; g.player.yaw = kotlin.math.atan2(g.bomb.x - g.player.x, -(g.bomb.z - g.player.z)); freeze(g, 0.1f)
    ok(!g.bomb.seen && !g.marks[2].show && g.marks[0].show && g.marks[1].show, "bombanin yeri belli edilmez")
    ok(!Regex("[^a-zA-ZçğıöşüÇĞİÖŞÜ][AB] bölge").containsMatchIn(" " + g.message), "mesajda bolge yok")
    // Arkadaş imha ederken oyuncuda düğme çıkmaz; arkadaş ölünce çıkar
    run {
        val m = g.fighters.first { it.team == 0 && it !== g.player && it.alive }
        fun near(n: Int) = repeat(n) { m.x = g.bomb.x + 0.8f; m.z = g.bomb.z; m.y = g.bomb.y; m.hp = 100f; g.player.x = g.bomb.x - 0.7f; g.player.z = g.bomb.z; g.player.y = g.bomb.y
            for (o in g.fighters) if (o !== m && o !== g.player && o.alive) { o.x = g.world.defendSpawns[2][0]; o.z = g.world.defendSpawns[2][1] }; g.update(dt) }
        near(30); ok(g.bomb.user === m && g.canUse == 0 && g.useHint.isNotEmpty(), "arkadas imha ederken IMHA dugmesi yok (${g.useHint})")
        g.input.use = true; near(5); ok(g.bomb.user === m, "oyuncu araya giremez"); g.input.use = false
        kill(g, m, g.fighters.first { it.team == 1 }); g.player.x = g.bomb.x - 0.7f; g.player.z = g.bomb.z; g.update(dt); g.player.x = g.bomb.x - 0.7f; g.update(dt); ok(g.canUse == 2 && g.useHint.isEmpty(), "arkadas olunce IMHA dugmesi")
    }
    g.player.x = g.bomb.x + 0.7f; g.player.z = g.bomb.z; g.player.y = 0f; freeze(g, 0.1f); ok(g.canUse == 2 && g.bomb.seen, "IMHA dugmesi"); g.input.use = true; freeze(g, 6.5f)
    ok(g.phase == Game.ROUND_END && g.lastWinner == 1 && g.bomb.state == Bomb.DEFUSED, "oyuncu imha etti")
    g = fresh(1); kill(g, g.player, g.fighters.first { it.team == 1 }); ok(g.bomb.state == Bomb.DROPPED && g.phase == Game.LIVE, "tasiyan olunce bomba duser")
    val m = g.fighters.first { it.team == 0 && it.alive }; freeze(g, 0.05f); g.bomb.x = m.x; g.bomb.z = m.z; freeze(g, 0.1f); ok(g.bomb.carrier === m, "arkadas bombayi alir")
}

/** Botlar bomba modunu gerçekten oynuyor mu? Oyuncu da (kaba) bot gibi yönetilir ya da yerinde durur. */
private fun bombaMaclari() {
    val dt = 1f / 30f
    (0 until 8).toList().parallelStream().forEach { job ->
        val size = job / 2 + 1; val diff = 1 + job % 2
        var planted = 0; var defused = 0; var boom = 0; var kills = 0; var time = 0; var rounds = 0; var stuck = 0; var samples = 0; val lens = ArrayList<Float>(); val pt = ArrayList<Float>()
        val still = HashMap<String, Int>(); val a = IntArray(2); val aw = IntArray(2); var matches = 0; val sites = IntArray(2); var worst = 0L; var total = 0L; var ticks = 0L; val scores = ArrayList<String>()
        repeat(3) {
            val g = bombaMaci(size, diff); var last = g.phase; var t = 0f; var guard = 0; val pos = HashMap<Fighter, FloatArray>(); var wasPlanted = false
            while (g.phase != Game.MATCH_END && guard++ < 120000) {
                val n0 = System.nanoTime(); g.update(dt); val n = System.nanoTime() - n0; total += n; ticks++; if (guard > 3000 && n > worst) worst = n
                // Oyuncu taşıyorsa bölgeye ışınlanıp kurmayı dener (6. saniyeden sonra)
                val p = g.player
                if (g.phase == Game.LIVE) {
                    if (last != Game.LIVE) { t = 0f; pos.clear(); wasPlanted = false; a[g.atkTeam]++ }
                    t += dt
                    if (p.alive && g.bomb.carrier === p && t > 30f) { val s = g.world.sites[g.round % 2]; if (g.siteAt(p.x, p.z) < 0) { val q = g.world.nodes.first { it[0] > s[0] + 1f && it[1] > s[1] + 1f && it[0] < s[2] - 1f && it[1] < s[3] - 1f }; p.x = q[0]; p.z = q[1] }; g.input.use = true }
                    if (g.bomb.state == Bomb.PLANTED && !wasPlanted) { wasPlanted = true; planted++; pt.add(t); sites[g.bomb.site]++; g.input.use = false }
                    if ((t / dt).toInt() % 180 == 0) for (f in g.fighters) {
                        val s = f.ai ?: continue; if (!f.alive) continue
                        val o = pos[f]
                        if (o != null) { samples++; if (hypot(f.x - o[0], f.z - o[1]) < 0.4f && s.state != Game.B_FIGHT && s.holdT <= 0f && g.bomb.user !== f) { stuck++; val k = "${(f.x / 2).toInt() * 2},${(f.z / 2).toInt() * 2}"; still[k] = (still[k] ?: 0) + 1 } }
                        pos[f] = floatArrayOf(f.x, f.z)
                    }
                } else if (last == Game.LIVE) {
                    rounds++; lens.add(t); g.input.use = false
                    val atkWon = (g.lastWinner == 1) == (g.atkTeam == 0); if (atkWon) aw[g.atkTeam]++
                    when { g.bomb.state == Bomb.DEFUSED -> defused++; g.bomb.state == Bomb.EXPLODED -> boom++; g.fighters.filter { it.team == 0 }.none { it.alive } || g.fighters.filter { it.team == 1 }.none { it.alive } -> kills++; else -> time++ }
                }
                last = g.phase
            }
            matches++; scores.add("${g.pScore}-${g.bScore}/${g.round}")
        }
        lens.sort(); pt.sort()
        println("DBG bmac %dv%d zor=%d round=$rounds kuruldu=$planted (A${sites[0]} B${sites[1]}) patladi=$boom imha=$defused olum=$kills sure=$time kuranKazandi biz ${aw[0]}/${a[0]} onlar ${aw[1]}/${a[1]} sureOrta=%.0f kurmaOrta=%.0f takili=$stuck/$samples skor=$scores adim=%.0f us enUzun=%.1f ms %s".format(size, size, diff, lens[lens.size / 2], if (pt.isEmpty()) -1f else pt[pt.size / 2], total / 1e3 / ticks, worst / 1e6, still.entries.sortedByDescending { it.value }.take(4).joinToString { it.key + "x" + it.value }))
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

/** Bıçak, sis ve flaş: arkadan tek vuruş, sis görüşü keser, flaş kör eder; satın alma ve silah değiştirme. */
private fun yeniler() {
    val dt = 1f / 60f
    val snd = Sounds()
    val g = Game(snd)
    val p = g.player
    fun ok(b: Boolean, n: String) = println("DBG yeni ${if (b) "tamam" else "HATA"}: $n")
    fun start(live: Boolean = true): Fighter {
        g.teamSize = 1
        g.input.commands.add(Input.START_MED); g.update(dt)
        if (live) { g.input.commands.add(Input.READY); g.update(dt) }
        return g.fighters.first { it !== p }
    }
    // Satın alma: numarayla doğru silah, yedek silah, bomba sınırları
    start(false); p.money = 16000
    for (w in Weapons.shop) { p.money = 16000; g.input.commands.add(Input.BUY + w.id); g.update(dt); ok(p.weapon === w && p.mag[w.slot] == w.mag, "satin al ${w.name}") }
    repeat(3) { for (k in 0..2) g.input.commands.add(Input.BUY_NADE + k) }; g.update(dt)
    ok(p.nades.toList() == Weapons.NADE_MAX.toList(), "bomba sinirlari ${p.nades.toList()}")
    g.input.commands.add(Input.READY); g.update(dt)
    g.input.commands.add(Input.SLOT_KNIFE); g.update(dt); ok(p.weapon === Weapons.knife, "bicak elde")
    g.input.commands.add(Input.SLOT_PISTOL); g.update(dt); ok(p.weapon.name == "TK-9", "yedek silah")
    // Açık bir çizgi bul
    val w0 = g.world
    fun line(lo: Float, hi: Float): Pair<FloatArray, FloatArray> {
        for (a in w0.nodes) for (b in w0.nodes) {
            val d = hypot(a[0] - b[0], a[1] - b[1])
            if (d in lo..hi && w0.clear(a[0], 0.3f, a[1], b[0], 0.3f, b[1]) && w0.clear(a[0], 1.6f, a[1], b[0], 1.6f, b[1])) return a to b
        }
        error("yer yok")
    }
    fun put(f: Fighter, n: FloatArray) { f.x = n[0]; f.z = n[1]; f.y = 0f; f.vx = 0f; f.vz = 0f; f.hp = 100f }
    fun yaw(a: Fighter, b: Fighter) = kotlin.math.atan2(b.x - a.x, -(b.z - a.z))
    // Bıçak: önden 55, arkadan ölüm, uzaktan boş
    for ((far, back) in listOf(false to false, false to true, true to false)) {
        val e = start(); val (a, b) = line(3f, 4f); g.input.commands.add(Input.SLOT_KNIFE)
        val k = if (far) 1f else 1.3f / hypot(a[0] - b[0], a[1] - b[1])
        fun hold() { put(p, a); e.x = a[0] + (b[0] - a[0]) * k; e.z = a[1] + (b[1] - a[1]) * k; e.y = 0f; e.vx = 0f; e.vz = 0f; p.yaw = yaw(p, e); p.pitch = 0f; e.yaw = p.yaw + (if (back) 0f else 3.14f); e.blindT = 2f; p.hp = 100f }
        repeat(50) { hold(); g.update(dt) }; e.hp = 100f; g.input.fire = true
        repeat(14) { hold(); g.update(dt) }; g.input.fire = false
        ok(if (far) e.hp == 100f else if (back) !e.alive else e.hp == 45f, "bicak uzak=$far arkadan=$back can=${e.hp}")
    }
    // Yumruk: 34 can, arkadan da aynı; uzaktan boş. Öldürünce simge ve ses gelir
    for (far in listOf(false, true)) {
        val e = start(); val (a, b) = line(3f, 4f); g.input.commands.add(Input.SLOT_HANDS); g.update(dt); ok(p.slot == 3 && p.weapon === Weapons.fist, "bos el")
        val k = if (far) 1f else 1.3f / hypot(a[0] - b[0], a[1] - b[1])
        fun hold() { put(p, a); e.x = a[0] + (b[0] - a[0]) * k; e.z = a[1] + (b[1] - a[1]) * k; e.y = 0f; e.vx = 0f; e.vz = 0f; p.yaw = yaw(p, e); p.pitch = 0f; e.yaw = p.yaw; e.blindT = 2f; p.hp = 100f }
        repeat(50) { hold(); g.update(dt) }; e.hp = 100f; g.input.fire = true; var t = 0f; while (t < 0.3f) { hold(); g.update(dt); t += dt }
        ok(e.hp == if (far) 100f else 66f, "yumruk uzak=$far can=${e.hp}"); if (!far) { while (t < 1.6f && e.alive) { hold(); g.update(dt); t += dt }; ok(!e.alive && g.killPopT > 0f && g.killPopName == e.name && g.feed.any { it.icon == 17 }, "yumrukla oldu (%.1f sn), oldurme simgesi".format(t)) }; g.input.fire = false
    }
    // Sis görüşü keser
    for (sis in listOf(false, true)) {
        val e = start(); val (a, b) = line(9f, 12f); var saw = false
        if (sis) g.clouds.add(Cloud((a[0] + b[0]) / 2f, 0f, (a[1] + b[1]) / 2f).also { it.life = 1f })
        repeat(90) { put(p, a); put(e, b); e.cooldown = 1f; e.yaw = yaw(e, p); p.yaw = yaw(p, e); p.pitch = 0f; g.update(dt); if (e.ai!!.seenY >= 0f) saw = true }
        ok(saw != sis, "sis=$sis rakip gordu=$saw"); ok(g.aimName.isEmpty() == sis, "sis=$sis isim=${g.aimName}")
    }
    // Atılan sis açılır, sonra dağılır; içindeyken ekran kapanır
    run {
        val e = start(); p.nades[0] = 0; p.nades[1] = 1; p.pitch = -1f
        fun step() { e.x = 62f; e.z = 46f; p.hp = 100f; g.update(dt) }
        g.input.commands.add(Input.GRENADE); repeat(30) { step() }; ok(g.nadeOut && g.nadeKind == Weapons.SMOKE, "sis elde")
        g.input.fire = true; repeat(400) { step() }; ok(g.cookT > 0f && g.arcN > 2, "sis elde acilmaz"); g.input.fire = false
        repeat(260) { step() }; ok(g.clouds.size == 1 && p.nades[1] == 0 && g.grenades.isEmpty(), "sis acildi")
        g.clouds.firstOrNull()?.let { p.x = it.x; p.z = it.z; p.y = 0f; step(); ok(g.smokeIn > 0.9f, "sisin ici %.2f".format(g.smokeIn)) }
        repeat(15 * 60) { step() }; ok(g.clouds.isEmpty() && g.smokeIn == 0f && g.fx.alive < 5, "sis dagildi")
    }
    // Flaş: bakan kör olur, bakmayan az etkilenir
    for (look in listOf(true, false)) {
        val e = start(); val (a, b) = line(9f, 12f); p.nades[0] = 0; p.nades[2] = 1
        // Atış yolu bomba() ile denenir; burada flaş iki kişinin tam ortasında açılır
        var bl = 0f; var fl = 0f; g.grenades.add(Grenade((a[0] + b[0]) / 2f, 0.1f, (a[1] + b[1]) / 2f, 0f, 0f, 0f, p, Weapons.FLASH).also { it.fuse = 0.3f })
        for (q in 0 until 60) {
            put(p, a); put(e, b); p.yaw = yaw(p, e) + (if (look) 0f else 3.14f); p.pitch = 0f; e.cooldown = 1f; e.reloadT = 0f; e.yaw = yaw(e, p) + (if (look) 0f else 3.14f)
            g.update(dt); bl = maxOf(bl, e.blindT); fl = maxOf(fl, g.flashT)
        }
        ok(if (look) bl > 1.2f && fl > 1.2f else bl < 0.7f && fl < 0.8f, "flas bakiyor=$look rakip=%.1f sen=%.1f".format(bl, fl))
    }
    // Sırayla değiştirme: el → sis → flaş → silah
    start(); p.nades[0] = 1; p.nades[1] = 1; p.nades[2] = 1; val seq = ArrayList<Int>()
    repeat(4) { g.input.commands.add(Input.GRENADE); g.update(dt); seq.add(if (g.nadeOut) g.nadeKind else -1) }
    ok(seq == listOf(0, 1, 2, -1), "bomba sirasi $seq")
    println("DBG yeni sesler=${snd.said}")
}

/** Çatışma hissi: vurulma yönü, düşüş çeşitleri, düşen silah, seri öldürme yazısı, titreşim ve kapalı alan yankısı. */
private fun his() {
    val dt = 1f / 60f
    fun ok(b: Boolean, n: String) = println("DBG his ${if (b) "tamam" else "HATA"}: $n")
    val snd = Sounds(); val g = Game(snd); val p = g.player; var buzz = 0; g.onBuzz = { ms, a -> buzz++; if (ms !in 1..400 || a !in 1..255) ok(false, "titresim $ms $a") }
    g.teamSize = 4; g.input.commands.add(Input.START_MED); g.update(dt); g.input.commands.add(Input.READY); g.update(dt)
    val w0 = g.world
    val (a, b) = run { for (a in w0.nodes) for (b in w0.nodes) { val d = hypot(a[0] - b[0], a[1] - b[1]); if (d in 4f..6f && w0.clear(a[0], 0.3f, a[1], b[0], 0.3f, b[1]) && w0.clear(a[0], 1.6f, a[1], b[0], 1.6f, b[1])) return@run a to b }; error("yer yok") }
    p.give(Weapons.byId(4)!!); p.held = null; val clips = java.util.TreeSet<String>(); val awards = ArrayList<String>(); var fell = 0
    val foes = g.fighters.filter { it.team == 1 }
    for ((n, e) in foes.withIndex()) {
        val turn = floatArrayOf(3.14f, 0f, 1.57f, -1.57f)[n]
        g.input.fire = false; p.cooldown = 0f; p.pumping = false; p.mag[1] = 5
        fun hold() { for (o in g.fighters) if (o !== p && o !== e && o.alive) { o.x = 1.5f; o.z = 1.5f; o.blindT = 1f }; p.hp = 100f; p.x = a[0]; p.z = a[1]; p.y = 0f; p.vx = 0f; p.vz = 0f
            if (e.alive) { e.x = b[0]; e.z = b[1]; e.y = 0f; e.vx = 0f; e.vz = 0f; e.blindT = 1f; e.cooldown = 1f }; p.yaw = kotlin.math.atan2(b[0] - a[0], -(b[1] - a[1])); if (e.alive) e.yaw = p.yaw + turn; p.pitch = -0.09f }
        repeat(3) { hold(); g.update(dt) }; g.input.aim = true; repeat(8) { hold(); g.update(dt) }; g.input.fire = true
        val was = g.awardT; repeat(6) { hold(); g.update(dt) }; g.input.fire = false
        if (!e.alive) { clips.add(e.deathClip); awards.add(if (g.awardT > was) g.award else "-") }
        ok(!e.alive && e.hitT > 0f, "vuruldu $n ${e.deathClip} yon=%.2f,%.2f".format(e.hitX, e.hitZ))
        repeat(60) { hold(); g.update(dt) }
    }
    ok(clips.size >= 3, "dusus cesitleri $clips"); ok(awards.drop(1) == listOf("İKİLİ!", "ÜÇLÜ!", "DÖRTLÜ!"), "seri $awards"); ok(buzz >= 6, "titresim $buzz")
    fell = g.drops.count { it.rest && it.y < 1.2f }; ok(g.drops.size == 4 && fell == 4, "dusen silah ${g.drops.size}/$fell")
    println("DBG his sesler=${snd.said}")
    // Kapalı alan: her haritada çatı altında ve açıkta örnek
    for (h in 0 until World.ADA) { val q = Game(Sounds(), h); val r = q.world.indoor; q.input.commands.add(Input.START_MED); q.wantMap = h; if (h != 0) q.wantMode = Game.BOMB; q.update(dt); q.input.commands.add(Input.READY); q.update(dt)
        var ic = 0; var dis = 0; for (n in q.world.nodes) { q.player.x = n[0]; q.player.z = n[1]; q.player.y = 0f; val m = Game::class.java.getDeclaredMethod("feelRoom"); m.isAccessible = true; m.invoke(q); if (q.indoorK > 0.5f) ic++ else dis++ }; println("DBG his harita $h kapali=$ic acik=$dis alan=${r.toList()}") }
}

/** Tarama sırasında ses gecikmesi (yavaş telefon: her çalma 12 ms) ve uzaktaki botun kurma sesi. */
private fun sesler() {
    fun ok(b: Boolean, n: String) = println("DBG ses ${if (b) "tamam" else "HATA"}: $n")
    class E(val at: Long, val prio: Int, val own: Boolean)
    val rnd = java.util.Random(4); val ev = ArrayList<E>()
    for (k in 0 until 75) { val t = k * 75L; ev.add(E(t, 4, true)); ev.add(E(t + 1, 2, false)); ev.add(E(t + 1, 2, false)); if (k % 3 == 0) ev.add(E(t, 1, false)); ev.add(E(t + 25, 0, false)) }
    for (b in 0 until 4) for (k in 0 until 45) ev.add(E(k * 110L + rnd.nextInt(60), 3, false))
    ev.sortBy { it.at }
    // Eski yol: gelen sırayla, 24 kişilik kuyruk
    var free = 0L; var oldMax = 0L; var oldLost = 0; val q0 = java.util.ArrayDeque<Long>()
    for (e in ev) { while (q0.isNotEmpty() && q0.peek() <= e.at) q0.poll(); if (q0.size >= 24) { if (e.own) oldLost++; continue }; free = maxOf(free, e.at); if (e.own) oldMax = maxOf(oldMax, free - e.at); q0.add(free); free += 12 }
    val q = SoundQueue(); var t = 0L; var i = 0; var played = 0; var worst = 0L; var other = 0
    while (t < 7000) { while (i < ev.size && ev[i].at <= t) { val e = ev[i++]; q.offer(SoundCmd(if (e.own) 1 else 2, 1f, e.prio, 1f, false, e.at)) }
        val c = q.take(t); if (c == null) t++ else { if (c.id == 1) { played++; worst = maxOf(worst, t - c.at) } else other++; t += 12 } }
    ok(played == 75 && worst <= 24, "tarama: 75 atistan $played calindi, en cok $worst ms bekledi (eski: $oldMax ms, $oldLost kayip), diger $other")
    // Uzaktaki botun şarjör sesi
    val snd = Sounds(); val g = Game(snd); g.teamSize = 1; g.input.commands.add(Input.START_MED); g.update(1f / 60f); g.input.commands.add(Input.READY); g.update(1f / 60f)
    val e = g.fighters.first { it.team == 1 }; val rl = Game::class.java.declaredMethods.first { it.name == "startReload" }; rl.isAccessible = true
    fun duy(d: Float): List<Float> { snd.mek.clear(); e.mag[e.slot] = 0; e.reserve[e.slot] = 60; e.reloadT = 0f; rl.invoke(g, e); repeat(260) { e.x = g.player.x + d; e.z = g.player.z; e.blindT = 1f; e.cooldown = 1f; g.player.hp = 100f; g.update(1f / 60f) }; return snd.mek.toList() }
    val uzak = duy(15f); val yakin = duy(2f); ok(uzak.isEmpty() && yakin.isNotEmpty() && yakin.all { it < 0.75f }, "bot kurma sesi: 15 m ${uzak.size}, 2 m $yakin")
}

/** Yerdeki silahı alma: değiştirme, mermi, uzaklık, duvar, bomba elde, bıçakla ölen. */
private fun yerden() {
    val dt = 1f / 60f
    fun ok(b: Boolean, n: String) = println("DBG al ${if (b) "tamam" else "HATA"}: $n")
    val g = Game(Sounds()); val p = g.player
    g.teamSize = 2; g.input.commands.add(Input.START_MED); g.update(dt); g.input.commands.add(Input.READY); g.update(dt)
    val w = g.world
    val (a, b) = run { for (a in w.nodes) for (b in w.nodes) { val d = hypot(a[0] - b[0], a[1] - b[1]); if (d in 3f..5f && w.clear(a[0], 0.2f, a[1], b[0], 0.2f, b[1])) return@run a to b }; error("yer yok") }
    val ux = (b[0] - a[0]) / hypot(b[0] - a[0], b[1] - a[1]); val uz = (b[1] - a[1]) / hypot(b[0] - a[0], b[1] - a[1])
    fun step(n: Int) = repeat(n) { for (o in g.fighters) if (o !== p) { o.x = 1.5f; o.z = 1.5f; o.blindT = 1f; o.cooldown = 1f }; p.hp = 100f; p.x = a[0]; p.z = a[1]; p.y = 0f; p.vx = 0f; p.vz = 0f; p.yaw = kotlin.math.atan2(ux, -uz); g.update(dt) }
    fun lay(id: Int, l: Float, m: Int, r: Int) = Drop(Weapons.byId(id)!!, a[0] + ux * l, 0.1f, a[1] + uz * l, 0f, m, r).also { g.drops.add(it) }
    fun take() { g.input.commands.add(Input.PICK); step(1) }
    step(5); ok(g.pick == null, "yerde silah yokken dugme yok"); take(); ok(p.primary == null, "bos komut etkisiz")
    val far = lay(2, 2.6f, 12, 40); step(40); ok(far.rest && g.pick == null, "uzaktaki alinmaz"); g.drops.clear()
    val d = lay(2, 0.9f, 12, 40); step(40); ok(g.pick === d && !g.pickAmmo, "yakindaki alinir"); take()
    ok(p.weapon.id == 2 && p.mag[1] == 12 && p.reserve[1] == 40 && g.drops.isEmpty(), "bos ele OT-556, kalan mermisiyle")
    lay(4, 0.9f, 3, 7); step(40); take(); ok(p.weapon.id == 4 && p.mag[1] == 3 && g.drops.size == 1 && g.drops[0].w.id == 2 && g.drops[0].mag == 12, "degistirince eskisi yere duser")
    step(80); ok(g.pick?.w?.id == 2, "birakilan geri alinabilir (${g.drops[0].rest})"); g.drops.clear()
    lay(4, 0.9f, 5, 20); step(40); ok(g.pickAmmo, "ayni silahta mermi"); take(); ok(p.reserve[1] == 20 && g.drops[0].mag + g.drops[0].reserve == 12, "mermi eklendi ${p.reserve[1]}"); step(3); ok(g.pick == null, "mermi doluyken dugme yok"); g.drops.clear()
    lay(6, 0.9f, 9, 30); step(40); g.input.commands.add(Input.GRENADE); step(5); ok(g.nadeOut && g.pick == null, "bomba eldeyken dugme yok"); g.input.commands.add(Input.CANCEL_NADE); step(5)
    take(); ok(p.side.id == 6 && p.primary?.id == 4 && p.weapon.id == 6 && p.mag[0] == 9 && g.drops.any { it.w.id == 0 }, "tabanca yerine TK-9")
    g.drops.clear(); val e = g.fighters.first { it.team == 1 }; e.give(Weapons.byId(8)!!); e.mag[1] = 4; e.slot = 2
    val m = Game::class.java.declaredMethods.first { it.name == "damage" }; m.isAccessible = true; m.invoke(g, e, 500f, p, false, false, 1f, 0f, 2, false)
    ok(g.drops.size == 1 && g.drops[0].w.id == 8 && g.drops[0].mag == 4, "bicakla olenin tufegi duser")
    // Duvarın arkasındaki alınmaz
    var walls = 0; var bad = 0
    for (n in w.nodes) for (k in 0 until 8) {
        val q = floatArrayOf(n[0] + 1.5f * kotlin.math.sin(k * 0.785f), n[1] + 1.5f * kotlin.math.cos(k * 0.785f))
        if (walls >= 25 || w.blocked(q[0], q[1], 0.12f, 0.02f, 0.4f)) continue
        // Gerçek duvar: ayaktan göze kadar her yükseklikte kapalı
        if (floatArrayOf(0.15f, 0.6f, 1.1f, 1.66f).any { w.clear(n[0], it, n[1], q[0], it, q[1]) }) continue
        a[0] = n[0]; a[1] = n[1]; g.drops.clear(); val x = Drop(Weapons.byId(1)!!, q[0], 0.05f, q[1], 0f); g.drops.add(x); step(20); walls++
        if (x.y > 0.3f) continue
        if (g.pick != null) { bad++; println("DBG al duvar n=${n.toList()} q=${q.toList()} silah=${x.x},${x.y},${x.z} goz=${p.x},${p.eyeY},${p.z} acik=${w.clear(p.x, p.eyeY, p.z, x.x, x.y + 0.12f, x.z)}") }
    }
    ok(bad == 0 && walls > 0, "duvar arkasi alinmaz ($walls yer, $bad hatali)")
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
    repeat(320) { k ->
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
        g.input.fire = false; var w8 = 0
        // Bomba, kol öne savrulunca (0,2 sn sonra) elden çıkar
        while (g.grenades.isEmpty() && w8++ < 30) { p.yaw = yaw; p.pitch = pitch; p.hp = 100f; step() }
        val b = g.grenades.lastOrNull() ?: return@repeat
        sameFuse = maxOf(sameFuse, kotlin.math.abs(b.fuse - (left - w8 * dt)))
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
    // Kartal: her atıştan sonra kurma kolu bir kez çekilip itilir, bu sırada dürbün kapalı kalır, sonra açılabilir
    start(); p.hp = 100f; p.primary = Weapons.all[4]; p.slot = 1; p.mag[1] = 5; p.reserve[1] = 10; p.cooldown = 0f; p.reloadT = 0f; p.held = null; kurma = ""
    var early = false
    repeat(3) {
        g.input.fire = true; step(); g.input.fire = false; g.input.aim = true
        for (q in 0 until 95) { p.hp = 100f; step(); if (q * dt < 1.0f && g.aiming) early = true }
        if (!g.aiming) early = true
    }
    ok(kurma == "akakak" && !early && p.mag[1] == 2, "kurma kolu ${kurma} erken=$early mermi=${p.mag[1]}")
    // Mermi bitince her silah kendiliğinden dolar (parmak ateşte kalsa da, kalkmış olsa da); yedek yoksa dolmaz
    for (w in Weapons.all) for (hold in listOf(false, true)) {
        if (w.mag <= 0) continue
        start(); val sl = w.slot.coerceIn(0, 1); p.give(w, sl)
        p.hp = 100f; p.slot = sl; p.mag[sl] = 1; p.reserve[sl] = w.mag * 2; p.cooldown = 0f; p.reloadT = 0f; p.held = null; g.input.aim = false; g.input.fire = false; step()
        g.input.fire = true; step(); val bos = p.mag[sl]; if (!hold) g.input.fire = false
        var t = 0f; while (p.reloadT <= 0f && t < 3f) { p.hp = 100f; step(); t += dt }
        g.input.fire = false; var d = 0f; while (p.reloadT > 0f && d < 8f) { p.hp = 100f; step(); d += dt }
        ok(bos == 0 && t < 1.1f && p.mag[sl] == w.mag, "kendi doldu: ${w.name} parmak=$hold bekleme=%.2f sn mermi=${p.mag[sl]}/${w.mag}".format(t))
    }
    start(); p.primary = Weapons.all[2]; p.slot = 1; p.mag[1] = 0; p.reserve[1] = 0; p.reloadT = 0f; p.cooldown = 0f; repeat(60) { p.hp = 100f; step() }; ok(p.reloadT <= 0f && p.mag[1] == 0, "yedek yoksa dolmaz")
}

/** Hızlı ışın hesabı, bütün kutuları deneyen yavaş hesapla aynı sonucu veriyor mu? */
/** Herkes tek, sadece tabanca ve silah yarışının kuralları. */
private fun modKurallari() {
    val dt = 1f / 60f
    fun ok(b: Boolean, n: String) = println("DBG mod ${if (b) "tamam" else "HATA"}: $n")
    fun start(m: Int, size: Int, map: Int = World.KARLI, live: Boolean = true): Game {
        val g = Game(Sounds()); g.teamSize = size
        g.input.commands.add(Input.MAP + map); g.input.commands.add(Input.MODE + m); g.input.commands.add(Input.START_MED); repeat(6) { g.update(dt) }
        if (live) { g.input.commands.add(Input.READY); g.update(dt) }
        return g
    }
    fun kill(g: Game, f: Fighter, by: Fighter) { val m = Game::class.java.declaredMethods.first { it.name == "damage" }; m.isAccessible = true; m.invoke(g, f, 500f, by, false, false, 1f, 0f, 2, false) }
    /** Botlar kör ve uzakta bekler. */
    fun calm(g: Game, sec: Float) { var t = 0f; while (t < sec) { for (f in g.fighters) { if (f.ai != null) { f.blindT = 1f; f.cooldown = 1f }; if (f.alive) f.hp = 100f }; g.update(dt); t += dt } }

    // ---- Görüntü çözünürlüğü ----
    run {
        // hiz(genişlik) = o çözünürlükte telefonun verdiği FPS
        fun dene(start: Int, sec: Int, hiz: (Int, Int) -> Float): Pair<Netlik, Int> { val q = Netlik(1600, start); var ch = 0; for (i in 0 until sec / 2) if (q.measure(hiz(q.width, i))) ch++; return q to ch }
        dene(0, 600) { _, _ -> 60f }.let { ok(it.first.width == 1600 && it.second == 0, "hizli telefonda tam netlik") }
        dene(3, 600) { _, _ -> 60f }.let { ok(it.first.width == 1600, "dusuk kalmis netlik geri cikar (${it.first.width}, ${it.second} degisim)") }
        dene(0, 600) { w, _ -> minOf(60f, 60f * 1200f * 1200f / (w * w)) }.let { ok(it.first.width in 1100..1400 && it.second <= 6, "zorlanan telefon uygun netlikte durur (${it.first.width}, ${it.second} degisim)") }
        dene(0, 600) { _, _ -> 40f }.let { ok(it.first.width >= 1360 && it.second <= 12, "ise yaramayan dusurme geri alinir (${it.first.width}, ${it.second} degisim)") }
        dene(0, 200) { w, _ -> 24f * 1600f * 1600f / (w * w) }.let { ok(it.first.width == 960, "cok yavas telefonda en alt kademe (${it.first.width})") }
    }
    // ---- Herkes tek ----
    var g = start(Game.FFA, 4, live = false); var p = g.player
    ok(g.fighters.size == 8 && g.fighters.map { it.team }.toSet().size == 8 && p.team == 0, "8 kisi, herkes ayri takim")
    ok(g.fighters.map { it.name }.toSet().size == 8, "isimler farkli ${g.fighters.map { it.name }}")
    var near = 99f; for (a in g.fighters) for (b in g.fighters) if (a !== b) near = minOf(near, hypot(a.x - b.x, a.z - b.z)); ok(near > 7f, "dogus arasi en az %.1f m".format(near))
    g.input.commands.add(Input.BUY + 4); g.update(dt); ok(p.primary?.id == 4 && p.money == Game.FFA_MONEY, "silah bedava")
    g.input.commands.add(Input.READY); g.update(dt); ok(g.phase == Game.LIVE && g.goal == 25, "basladi, hedef ${g.goal}")
    g.input.commands.add(Input.BUY + 2); g.update(dt); ok(p.primary?.id == 4, "oynarken satin alinmaz")
    val e = g.fighters[1]; val e2 = g.fighters[2]
    kill(g, e, p); ok(!e.alive && p.kills == 1 && g.phase == Game.LIVE, "vurunca mac surer"); calm(g, Game.RESPAWN + 0.1f); ok(e.alive && e.hp == 100f && e.protT > 0f, "rakip yeniden dogdu")
    kill(g, e, p); ok(e.alive, "korunurken vurulmaz"); calm(g, Game.PROTECT); kill(g, e, p); ok(!e.alive, "koruma bitince vurulur")
    calm(g, 0.5f); kill(g, p, e2); ok(!p.alive && g.canBuy && g.phase == Game.LIVE, "olunce silah secilebilir"); calm(g, 0.5f); ok(g.spec === e2, "olduren gosterilir")
    g.input.commands.add(Input.BUY + 2); calm(g, 0.1f); calm(g, Game.RESPAWN); ok(p.alive && p.primary?.id == 2 && p.hp == 100f && g.spec == null, "yeni silahla dogdu")
    ok(p.protT > 0f && g.canBuy, "dogunca koruma"); p.cooldown = 0f; g.input.fire = true; g.update(dt); g.update(dt); g.input.fire = false; ok(p.protT <= 0f, "ates edince koruma biter")
    val r0 = p.reserve[1]; p.mag[1] = 1; g.input.commands.add(Input.RELOAD); calm(g, 4f); ok(p.mag[1] > 1 && p.reserve[1] == r0, "yedek mermi bitmez")
    p.kills = g.goal - 1; for (f in g.fighters) f.protT = 0f; val v = g.fighters.first { it !== p && it.alive }; kill(g, v, p)
    ok(g.phase == Game.ROUND_END && g.champion === p && g.lastWinner == 1, "hedefe ulasan kazanir"); calm(g, 5f); ok(g.phase == Game.MATCH_END, "mac sonu ekrani")
    g = start(Game.FFA, 1); g.fighters[1].kills = 3; run { var t = 0f; while (t < Game.FFA_TIME + 1f && g.phase == Game.LIVE) { calm(g, 0.5f); t += 0.5f } }; ok(g.champion === g.fighters[1], "sure dolunca en cok vuran kazanir")

    // ---- Silah yarışı ----
    g = start(Game.RACE, 3); p = g.player
    ok(p.weapon.id == Game.LADDER[0] && p.nades.sum() == 0 && !g.canBuy, "ilk silah ${p.weapon.name}, bomba ve magaza yok")
    g.input.commands.add(Input.BUY + 4); g.input.commands.add(Input.SLOT_PRIMARY); g.update(dt); ok(p.weapon.id == Game.LADDER[0], "baska silaha gecilmez")
    g.input.commands.add(Input.SLOT_KNIFE); g.update(dt); ok(p.weapon.id == 10, "bicak hep var")
    val seen = ArrayList<Int>()
    for (i in 1 until Game.LADDER.size) {
        val f = g.fighters.first { it !== p && it.alive }; f.protT = 0f; kill(g, f, p); g.update(dt); seen.add(p.weapon.id)
        if (i == 3) { calm(g, 0.3f); p.protT = 0f; kill(g, p, g.fighters.first { it !== p && it.alive }); calm(g, Game.RESPAWN + 0.2f); ok(p.alive && p.level == 3 && p.weapon.id == Game.LADDER[3], "olunce basamak kalir") }
        calm(g, Game.RESPAWN + Game.PROTECT + 0.3f)
    }
    ok(seen == Game.LADDER.drop(1), "sira $seen"); ok(g.drops.isEmpty(), "yere silah dusmez"); ok(p.weapon.id == 10 && g.phase == Game.LIVE, "son silah bicak")
    val f = g.fighters.first { it !== p && it.alive }; f.protT = 0f; kill(g, f, p); ok(g.champion === p && g.phase == Game.ROUND_END, "bicakla vuran kazanir")

    // ---- Sadece tabanca ----
    g = start(Game.PISTOL, 4, live = false); p = g.player; p.money = 9000
    g.input.commands.add(Input.BUY + 2); g.update(dt); ok(p.primary == null && p.money == 9000, "tufek kapali")
    g.input.commands.add(Input.BUY + 6); g.input.commands.add(Input.BUY_NADE + 1); g.update(dt); ok(p.weapon.id == 6 && p.nades[1] == 1, "TK-9 ve bomba acik")
    ok(g.fighters.count { it.team == 0 } == 4 && g.fighters.count { it.team == 1 } == 4 && g.fighters.none { it.primary != null }, "takimli, kimsede tufek yok")
    for (x in g.fighters) x.money = 9000; g.input.commands.add(Input.READY); g.update(dt); for (x in g.fighters.filter { it.team == 1 }) kill(g, x, p); ok(g.phase == Game.ROUND_END && g.pScore == 1, "round mantigi ayni")
    calm(g, 9f); ok(g.round == 2 && g.fighters.none { it.primary != null }, "ikinci roundda da yalniz tabanca")
}

/** Paraşüt türünün kuralları: uçak, atlayış, iniş, gaz, sağlık, sandık, kazanma. */
private fun havaKurallari() {
    val dt = 1f / 60f
    fun ok(b: Boolean, n: String) = println("DBG hava ${if (b) "tamam" else "HATA"}: $n")
    fun start(size: Int, seed: Int = 0): Game {
        val g = Game(Sounds()); g.teamSize = size
        g.sameKit = true; g.input.commands.add(Input.MODE + Game.DROP); g.input.commands.add(Input.START_MED); repeat(4) { g.update(dt) }
        return g
    }
    fun hurt(g: Game, f: Fighter, d: Float, by: Fighter) { val m = Game::class.java.declaredMethods.first { it.name == "damage" }; m.isAccessible = true; m.invoke(g, f, d, by, false, false, 1f, 0f, 2, false) }
    fun rad(f: Fighter) = hypot(f.x - Hava.CX, f.z - Hava.CZ)
    fun calm(g: Game, sec: Float, each: () -> Unit = {}) { var t = 0f; while (t < sec) { for (f in g.fighters) { if (f.ai != null) { f.nades.fill(0); f.blindT = 1f; f.cooldown = 1f; if (f.alive) f.hp = 100f } }; g.update(dt); each(); t += dt } }
    // Oyuncu hiç atlamaz: alanın sonunda atılır, kendi paraşütüyle iner
    var g = start(4); var p = g.player
    ok(g.world.id == World.ADA && g.phase == Game.LIVE && g.fighters.size == 8 && g.fighters.all { it.air == Hava.IN_PLANE }, "herkes ucakta basladi")
    ok(g.fighters.all { it.side.id == 1 && it.primary?.id == 4 && it.meds.sum() == 6 && it.nades[0] == 1 }, "herkeste ayni silah ve saglik")
    ok(!g.canBuy && g.goal == 20 && g.spec === p, "magaza yok, hedef 20, kamera disarida")
    val r0 = hypot(g.lift.x - Hava.CX, g.lift.z - Hava.CZ); ok(r0 > Hava.GAS_R, "ucak alanin disindan girer %.0f m".format(r0))
    g.input.commands.add(Input.LEAP); g.update(dt); ok(p.air == Hava.IN_PLANE, "alan disinda atlanmaz")
    var inPlane = 0f; val seen = java.util.TreeSet<Int>(); calm(g, 18f) { if (p.air == Hava.IN_PLANE) inPlane += dt; seen.add(p.air) }
    ok(p.air > Hava.IN_PLANE && rad(p) < Hava.GAS_R, "atlamayan alanin icinde atildi (%.1f sn, r=%.0f)".format(inPlane, rad(p)))
    var fall = 0f; calm(g, 25f) { if (p.air > 0) fall += dt; seen.add(p.air) }
    ok(p.air == 0 && !g.world.blocked(p.x, p.z, 0.299f, p.y, p.y + 1.7f) && p.alive && p.hp == 100f && seen.toList() == listOf(0, 1, 2, 3), "yere sag salim indi (%.1f sn) $seen y=%.1f can=%.0f hava=%d".format(fall + 18f - inPlane, p.y, p.hp, p.air)); ok(p.landT == 0f && (p.weapon.id == 4 || p.weapon.id == 1), "inince silah elde")
    ok(g.fighters.all { it.air == 0 && rad(it) < Hava.GAS_R && !g.world.blocked(it.x, it.z, 0.3f, it.y, it.y + 1.7f) }, "botlar da alanin icine indi " + g.fighters.filter { it.air != 0 || rad(it) >= Hava.GAS_R || g.world.blocked(it.x, it.z, 0.3f, it.y, it.y + 1.7f) }.map { "%s hava=%d canli=%s olum=%d r=%.0f (%.1f, %.1f, %.1f)".format(it.name, it.air, it.alive, it.deaths, rad(it), it.x, it.y, it.z) }); ok(g.spec === p && g.tpOut && g.tpK == 1f && p.open == 0f, "kamera omuzda")
    // Alçak çıkıntının kenarından inince gövde kenara gömülmez, yürüyebilir
    for (off in listOf(0.272f, 0.28f, 0.29f, 0.298f)) {
        calm(g, 1f); p.x = 41.25f + off; p.z = 117.3f; p.y = 0.74f; p.vx = 0f; p.vz = 0f; p.vy = 0f; p.onGround = false; calm(g, 0.8f)
        val bos = !g.world.blocked(p.x, p.z, 0.299f, p.y, p.y + 1.7f); val x0 = p.x; val z0 = p.z; p.yaw = 0f; g.input.moveY = -1f; g.input.run = true; calm(g, 0.3f); g.input.moveY = 0f; g.input.run = false
        ok(p.y < 0.1f && bos && hypot(p.x - x0, p.z - z0) > 0.5f, "kenardan inen takilmaz ($off) y=%.2f bos=$bos yol=%.2f".format(p.y, hypot(p.x - x0, p.z - z0)))
    }
    var near = 99f; for (a in g.fighters) for (b in g.fighters) if (a !== b) near = minOf(near, hypot(a.x - b.x, a.z - b.z)); println("DBG hava en yakin iki kisi %.0f m".format(near))
    // İstediği yerde atlar ve yön verir: her çatının, ağacın üstüne inmeyi dene
    var bad = 0; var worst = ""; val tops = ArrayList<Float>(); val rnd = java.util.Random(5)
    (0 until 220).forEach { _ ->
        p.x = 20f + rnd.nextFloat() * 120f; p.z = 20f + rnd.nextFloat() * 120f; p.y = 16f; p.vx = 0f; p.vz = 0f; p.vy = -5f; p.air = Hava.CHUTE; p.open = 1f
        g.phaseT = 500f
        if (rad(p) > Hava.SHORE) return@forEach
        val x0 = p.x; val z0 = p.z; var n = 0; while (p.air > 0 && n++ < 600) { g.fighters.forEach { it.blindT = 1f }; p.hp = 100f; g.update(dt) }
        tops.add(p.y); if (p.air > 0 || g.world.blocked(p.x, p.z, 0.299f, p.y, p.y + 1.75f)) { bad++; worst = "%.1f,%.1f -> %.1f,%.1f,%.1f".format(x0, z0, p.x, p.y, p.z) }
    }
    ok(bad == 0, "her yere inilir (${tops.size} deneme, cati ${tops.count { it > 1f }}, sikisan $bad $worst)")
    // Çatıdan düşünce ölünmez, gaz can alır
    fun put(x: Float, z: Float) { g.phaseT = 500f; p.x = x; p.z = z; p.y = 0f; p.vx = 0f; p.vz = 0f; p.hp = 100f; p.protT = 0f; p.gasT = 0f }
    put(80f, 80f + 66f); calm(g, 5.05f) { p.z = 146f; p.x = 80f }; val h5 = p.hp; ok(h5 in 50f..90f && g.gasIn > 3f, "gaz 5 saniyede can %.0f".format(h5))
    var td = 5f; calm(g, 25f) { if (p.alive) { p.z = 146f; p.x = 80f; td += dt } }; ok(p.deaths == 1 && td in 8f..32f && g.fighters.none { it.kills > 0 }, "gazda %.0f sn sonra oldu, kimseye yazilmadi".format(td)); ok(g.feed.any { it.icon == Game.I_GAS } || g.diedInGas, "gaz mesaji")
    calm(g, 1f); ok(p.alive, "yeniden dogdu"); calm(g, 21f); ok(p.air == 0 && rad(p) < Hava.GAS_R && p.hp == 100f, "parasutle geri indi (hava ${p.air}, r=${rad(p).toInt()}, can ${p.hp.toInt()})")
    // Sağlık malzemeleri
    p.protT = 0f; g.meds.forEach { it.wait = 999f }; put(80f, 98f); p.meds[1] = 3; p.hp = 40f; g.input.commands.add(Input.HEAL + 1); calm(g, Hava.MED_TIME[1] + 0.1f); ok(p.hp == 70f && p.meds[1] == 2, "sargi +30 (${p.hp})")
    g.input.commands.add(Input.HEAL); calm(g, Hava.MED_TIME[0] + 0.1f); val h1 = p.hp; calm(g, 4f); ok(h1 < 73f && p.hp > h1 + 12f && p.meds[0] == 1, "agri kesici yavas yavas (${h1.toInt()} -> ${p.hp.toInt()})")
    p.regen = 0f; p.hp = 20f; g.input.commands.add(Input.HEAL + 2); calm(g, 1f); ok(p.healT > 0f && p.hp == 20f, "kit zaman alir"); g.input.fire = true; calm(g, 0.1f); g.input.fire = false; calm(g, 0.1f); ok(p.healT <= 0f && p.meds[2] == 1, "atese basinca iptal, malzeme durur")
    g.input.commands.add(Input.HEAL + 2); calm(g, Hava.MED_TIME[2] + 0.1f); ok(p.hp == 100f && p.meds[2] == 0, "kit cani doldurur (can=%.0f kit=%d hava=%d olum=%d simge=%s)".format(p.hp, p.meds[2], p.air, p.deaths, g.feed.lastOrNull()?.icon)); g.input.commands.add(Input.HEAL + 1); calm(g, 0.1f); ok(p.healT <= 0f && g.medNote == "Canın dolu", "dolu canda kullanilmaz")
    val md = g.meds.first(); md.wait = 0f; md.x = p.x; md.z = p.z; md.y = p.y; val k0 = p.meds[md.kind]; calm(g, 0.1f); ok(p.meds[md.kind] == k0 + 1 && md.wait > 0f, "yerden malzeme alindi")
    // Yardım sandığı
    var wait = 0f; var hi = 0f; var eski = 0f; while (g.crate != null && eski < 200f) { calm(g, 0.5f) { p.hp = 100f }; eski += 0.5f }; while (g.crate == null && wait < 120f) { calm(g, 0.5f) { p.hp = 100f }; wait += 0.5f }; val c = g.crate!!; ok(c.y > 40f && g.marks[3].dist >= 0f, "sandik ucaktan atildi (%.0f sn bekledi)".format(wait))
    var ft = 0f; while (!c.landed && ft < 30f) { calm(g, 0.1f) { p.hp = 100f }; hi = maxOf(hi, c.y); ft += 0.1f }; ok(c.landed && c.y < 0.3f && g.world.blocked(c.x, c.z, 0.3f, 0f, 1f), "sandik indi (%.0f sn), icinden gecilmez".format(ft))
    val side = listOf(0f to 1.3f, 1.3f to 0f, 0f to -1.3f, -1.3f to 0f).first { !g.world.blocked(c.x + it.first, c.z + it.second, 0.34f, 0f, 1.75f) }
    if (!c.opened) { g.fighters.forEach { if (it.ai != null && it.air == 0 && hypot(it.x - c.x, it.z - c.z) < 8f) { it.x = 80f; it.z = if (c.z > 80f) 60f else 98f; it.y = 0f } }; put(c.x + side.first, c.z + side.second); g.input.commands.add(Input.SLOT_PISTOL); calm(g, 0.05f); ok(g.nearCrate, "yaninda AC dugmesi (acik=${c.opened} canli=${p.alive} hava=${p.air} uzak=%.1f y=%.1f/%.1f)".format(hypot(p.x - c.x, p.z - c.z), p.y, c.y)); g.input.commands.add(Input.PICK); calm(g, 0.05f)
        ok(c.opened && p.side.gold && p.slot == 0 && p.mag[0] == p.side.mag && p.primary?.id == 4, "altin silah: ${p.side.name}"); ok(p.meds.sum() >= 4 && p.nades[0] == 2 && g.drops.any { it.w.id == 1 }, "malzeme verildi, eski silah yere dustu") }
    p.protT = 0f; val gw = p.side; calm(g, 11f) { p.hp = 100f }; ok(g.crate == null && !g.world.blocked(c.x, c.z, 0.3f, 0f, 1f) && g.world.shut == -1, "sandik kayboldu, yer acildi"); ok(p.side === gw, "altin silah kalir")
    // Yere düşen silahı alma: makineli yedek yuvaya
    g.drops.clear(); p.protT = 0f; g.input.fire = true; val m0 = p.mag[0]; calm(g, 0.6f) { p.hp = 100f }; g.input.fire = false; ok(p.mag[0] < m0, "altin silah ates eder")
    // Kazanma
    p.kills = 19; val v = g.fighters.first { it !== p && it.alive && it.air == 0 }; v.protT = 0f; hurt(g, v, 500f, p); ok(p.kills == 20 && g.champion === p && g.phase == Game.ROUND_END, "20 oldurme kazandirir")
    calm(g, 6f); ok(g.phase == Game.MATCH_END, "mac sonu"); g.input.commands.add(Input.TO_MENU); g.update(dt); ok(g.phase == Game.MENU && p.air == 0 && !g.lift.on && g.crate == null, "menude temiz")
    g = start(1); g.fighters[1].kills = 3; g.phaseT = 1f; calm(g, 1.2f); ok(g.champion === g.fighters[1] && g.phase == Game.ROUND_END, "sure dolunca en cok vuran kazanir")
    g = start(2); p = g.player; val a0 = p.y; calm(g, 5f); g.input.commands.add(Input.LEAP); calm(g, 0.3f); ok(p.air == Hava.FALLING, "ATLA ile atlandi"); calm(g, 1.2f); g.input.commands.add(Input.LEAP); calm(g, 0.1f); ok(p.air == Hava.CHUTE && p.y > 200f, "parasut elle acildi (%.0f m)".format(p.y)); p.yaw = 0f; g.input.moveY = -1f; calm(g, 2.5f); val z0 = p.z; val yy = p.y; calm(g, 3f); ok(yy - p.y in 14f..29f && z0 - p.z > 22f && p.tilt > 40f, "acik parasutte ileri: 3 sn'de %.0f m asagi, %.0f m ileri, %.0f derece".format(yy - p.y, z0 - p.z, p.tilt)); val lf = p.leanF; g.input.moveY = 0f; p.yaw = 3.1416f; calm(g, 2.5f); val z1 = p.z; val y1 = p.y; calm(g, 3.5f); ok(p.z - z1 > 14f && y1 - p.y < 27f && p.tilt > 48f, "birakinca suzulur: %.0f m ileri, %.0f m asagi, %.0f derece".format(p.z - z1, y1 - p.y, p.tilt)); val aw = p.airYaw; g.input.moveX = 1f; calm(g, 1.6f); ok(p.airYaw - aw > 0.7f && p.leanR > 10f, "saga doner: %.2f radyan, yatma %.0f".format(p.airYaw - aw, p.leanR)); g.input.moveX = -1f; calm(g, 2.4f); ok(p.airYaw - aw < -0.5f && p.leanR < -10f, "sola doner: %.2f radyan, yatma %.0f".format(p.airYaw - aw, p.leanR)); g.input.moveX = 0f; calm(g, 2f)
    g.input.moveY = 1f; calm(g, 2.5f); ok(kotlin.math.hypot(p.vx, p.vz) < 2f, "geri cekince durur"); g.input.moveY = 0f; calm(g, 1f); g.input.moveX = 1f; calm(g, 4.5f); val lr = p.leanR; g.input.moveX = 0f; calm(g, 6f); ok(kotlin.math.abs(lf) < 20f && lr > 4f && kotlin.math.abs(p.leanF) < 8f && kotlin.math.abs(p.leanR) < 7f, "yatma: one %.0f, saga %.0f, birakinca %.0f/%.0f".format(lf, lr, p.leanF, p.leanR)); g.input.markX = 90f; g.input.markZ = 70f; g.input.commands.add(Input.MARK); calm(g, 0.1f); ok(g.marks[4].show, "yer isareti"); g.input.commands.add(Input.SLOT_KNIFE); calm(g, 0.1f); ok(p.slot != 2, "parasutte bicak yok"); println("DBG hava sesler=${g.sounds()} y0=$a0")
    // Serbest düşüş: tam aşağı bakıp ileri basınca dimdik dalar; karşıya bakarken ileri süzülür
    fun fallTest(pitch: Float): FloatArray { val q = start(1); val m = q.player; calm(q, 5f); q.input.commands.add(Input.LEAP); calm(q, 0.3f); m.yaw = 0f; m.pitch = pitch; q.input.moveY = -1f; calm(q, 3.5f); m.x = q.world.cx; m.z = q.world.cz + 20f; val x = m.x; val y = m.y; val z = m.z; calm(q, 1.5f); return floatArrayOf(kotlin.math.hypot(m.x - x, m.z - z), y - m.y, m.dive, m.air.toFloat()) }
    val d1 = fallTest(-1.4f); val d2 = fallTest(0f)
    ok(d1[3] == Hava.FALLING.toFloat() && d1[0] < 2f && d1[1] > 50f && d1[2] > 0.95f, "tam asagi + ileri: 1.5 sn'de %.0f m asagi, %.1f m yana, dalis %.2f".format(d1[1], d1[0], d1[2]))
    ok(d2[0] > 12f && d2[1] < 40f && d2[2] < 0.05f, "karsiya bakip ileri: %.0f m asagi, %.0f m ileri".format(d2[1], d2[0]))
    var out = 0; val rd = Game::class.java.getDeclaredMethod("redrop", Fighter::class.java); rd.isAccessible = true; repeat(300) { rd.invoke(g, p); if (rad(p) > Hava.EJECT_R + 0.1f) out++ }; ok(out == 0, "300 yeniden dogus gazin disinda ($out)")
}
/** Paraşüt adası: pencereden geçme, evlerdeki silahlar, yeni silahların rastgele takımı ve uzakta öne nişan. */
private fun parasutYenilik() {
    val dt = 1f / 60f
    fun ok(b: Boolean, n: String) = println("DBG yeni ${if (b) "tamam" else "HATA"}: $n")
    val g = Game(Sounds()); g.teamSize = 4; g.input.commands.add(Input.MODE + Game.DROP); g.input.commands.add(Input.START_MED); repeat(4) { g.update(dt) }
    val p = g.player; val w = g.world
    val ev = g.drops.count { it.house }; ok(ev >= 12 && g.drops.all { !it.house || !w.openSky(it.x, it.z, 0.05f) && it.y < 0.4f }, "evlerde $ev silah: ${g.drops.groupingBy { it.w.name }.eachCount()}")
    ok(g.fighters.all { it.side.slot == 1 && it.primary!!.scope && it.mag[0] == it.side.mag }, "takimlar ${g.fighters.map { it.side.name + "+" + it.primary!!.name }}")
    fun hold(n: Int) = repeat(n) { for (f in g.fighters) if (f !== p) { f.x = 6f; f.z = 6f; f.y = 200f; f.air = 1; f.hp = 100f; f.vy = 0f }; p.hp = 100f; p.air = 0; p.landT = 0f; g.phaseT = 600f; g.update(dt) }
    var gecen = 0; var deneme = 0; val takilan = ArrayList<String>(); var gordu = 0
    for ((i, q) in w.gaps.withIndex()) for (yon in intArrayOf(-1, 1)) {
        p.x = q.x + (if (q.alongZ) yon * 0.7f else 0f); p.z = q.z + (if (q.alongZ) 0f else yon * 0.7f); p.y = w.groundAt(p.x, p.z, 0.25f, 0.6f); p.vx = 0f; p.vz = 0f; p.vy = 0f; p.crouch = 0f; g.input.crouch = false; g.input.prone = false
        if (w.blocked(p.x, p.z, 0.3f, p.y + 0.4f, p.y + 1.7f)) { takilan.add("$i:$yon dolu"); continue }
        deneme++; p.yaw = if (q.alongZ) (if (yon < 0) 1.5708f else -1.5708f) else (if (yon < 0) 3.1416f else 0f); hold(10); if (g.nearGap != null) gordu++
        g.input.commands.add(Input.JUMP); hold(130)
        val o = if (q.alongZ) p.x - q.x else p.z - q.z
        if (o * yon < -0.4f && p.y < 0.4f) gecen++ else takilan.add("$i:$yon (%.1f,%.1f) %.2f y=%.1f".format(q.x, q.z, o * yon, p.y))
    }
    ok(gecen > deneme * 0.9f && gordu > deneme * 0.9f, "pencere $gecen/$deneme gordu=$gordu ${takilan.take(8)}")
    // Uzakta koşan hedefe ne kadar öne sıkılır
    for ((id, d) in listOf(22 to 60f, 22 to 100f, 22 to 200f, 24 to 200f, 21 to 80f)) { val a = Weapons.byId(id)!!; val t = maxOf(0f, d - 32f) / Weapons.muzzle(a); ok(t * 4.8f in 0.2f..3.2f, "${a.name} %.0f m: mermi %.2f sn gec varir, kosan adamin %.1f m onune".format(d, t, t * 4.8f)) }
    // Hareketler: her biri klibi kadar sürer, yürüyünce ve vurulunca yarıda kalır
    g.thirdPerson = false; p.x = 80f; p.z = 98f; p.y = 0f; g.input.moveY = 0f; hold(40); var tam = 0
    for (i in Career.MOVES.indices) { g.input.commands.add(Input.EMOTE + i); hold(3); val b = p.emote == i && g.tpOut; var n = 3; while (p.emote >= 0 && n < 900) { hold(1); n++ }; if (b && kotlin.math.abs(n * dt - Game.MOVE_T[i]) < 0.1f) tam++ }
    hold(30); ok(tam == 10 && !g.tpOut, "hareketler $tam/10, sonra goze doner"); g.thirdPerson = true; hold(30)
    g.input.commands.add(Input.EMOTE + 5); hold(20); g.input.moveY = -1f; hold(3); ok(p.emote < 0, "yuruyunce hareket biter"); g.input.moveY = 0f; hold(20)
    g.input.commands.add(Input.EMOTE + 6); hold(20); p.hp = 60f; g.update(dt); ok(p.emote < 0, "vurulunca hareket biter"); hold(5)
    // Alınan silahın yerine yenisi gelir
    p.x = 6f; p.z = 6f; g.drops.removeAll { it.house }; repeat(3200) { hold(1); p.x = 80f; p.z = 20f }; ok(g.drops.count { it.house } >= 10, "evlere yeniden silah kondu ${g.drops.count { it.house }}")
}
/** 3. şahıs: mermi ekranın ortasındaki rakibe gider, duvar arkasından görülür, nişanda göze inilir, kamera duvara girmez; kask ve yelek. */
private fun ucuncuSahis() {
    val dt = 1f / 60f
    fun ok(b: Boolean, n: String) = println("DBG sahis ${if (b) "tamam" else "HATA"}: $n")
    val g = Game(Sounds()); g.teamSize = 1; g.sameKit = true; g.input.commands.add(Input.MODE + Game.DROP); g.input.commands.add(Input.START_MED); repeat(4) { g.update(dt) }
    val p = g.player; val e = g.fighters[1]; val w = g.world; var px = 80f; var pz = 98f; var ex = 80f; var ez = 80f
    fun ang(a: Float, b: Float): Float { var d = a - b; while (d > 3.1416f) d -= 6.2832f; while (d < -3.1416f) d += 6.2832f; return d }
    fun step(sec: Float, hp: Boolean = true) { var t = 0f; while (t < sec) { g.phaseT = 500f; e.x = ex; e.z = ez; e.y = 0f; e.vx = 0f; e.vz = 0f; e.crouch = 0f; e.blindT = 1f; e.cooldown = 1f; e.nades.fill(0); e.protT = 0f; if (hp) { e.hp = 100f; e.vest = 0; e.helmet = 0; p.hp = 100f }; p.x = px; p.z = pz; p.vx = 0f; p.vz = 0f; p.regen = 0f; g.update(dt); t += dt } }
    var n = 0; while ((p.air > 0 || p.landT > 0f || e.air > 0 || e.landT > 0f) && n++ < 6000) { g.phaseT = 500f; p.hp = 100f; e.hp = 100f; e.blindT = 1f; e.cooldown = 1f; g.update(dt) }
    // Birbirini gören düz yerler
    val r = java.util.Random(4); var shots = 0; var hits = 0; var back = 0; var far = 0f; var tries = 0; var kayma = 0f
    fun face(yaw0: Float) { p.yaw = yaw0; p.pitch = 0f; repeat(14) { step(dt); val h = hypot(ex - p.x, ez - p.z); val ty = kotlin.math.atan2(ex - p.x, -(ez - p.z)); val tp = kotlin.math.atan2(1.05f - p.eyeY, h); p.yaw += ang(ty, g.tpYaw); p.pitch += (tp - g.tpPitch) } }
    g.input.commands.add(Input.SLOT_PISTOL); step(0.6f)
    while (shots < 40 && tries++ < 2000) {
        val a = w.nodes[r.nextInt(w.nodes.size)]; val b = w.nodes[r.nextInt(w.nodes.size)]; val d = hypot(a[0] - b[0], a[1] - b[1])
        if (d !in 3f..45f || !w.clear(a[0], 1.66f, a[1], b[0], 1.05f, b[1]) || !w.clear(a[0], 1f, a[1], b[0], 1f, b[1])) continue
        px = a[0]; pz = a[1]; ex = b[0]; ez = b[1]; p.y = 0f; p.vy = 0f; step(0.1f); if (w.groundAt(px, pz, 0.3f, 0.2f) > 0.1f || w.groundAt(ex, ez, 0.3f, 0.2f) > 0.1f) continue
        face(kotlin.math.atan2(ex - px, -(ez - pz))); if (kotlin.math.abs(ang(kotlin.math.atan2(ex - px, -(ez - pz)), g.tpYaw)) * d > 0.12f || !w.clear(g.camX, g.camY, g.camZ, ex, 1.05f, ez)) continue; val y0 = p.yaw; val q0 = p.pitch
        // Nişana geçince göz de aynı yere bakar; bırakınca omuz bakışı eski yerine döner
        // Geçişin her karesinde ekranın ortası hedefte kalır, dürbün göze varmadan açılmaz
        fun kay(): Float { val tx = ex - g.camX; val ty = 1.05f - g.camY; val tz = ez - g.camZ; val l = kotlin.math.sqrt(tx * tx + ty * ty + tz * tz); return kotlin.math.acos(((tx * g.camDX + ty * g.camDY + tz * g.camDZ) / l).coerceIn(-1f, 1f)) }
        val k0 = kay(); g.input.aim = true; repeat(18) { step(dt); if (g.spec === p) kayma = maxOf(kayma, kay() - k0) }; val ay = kotlin.math.abs(ang(kotlin.math.atan2(ex - px, -(ez - pz)), p.yaw)) * d; far = maxOf(far, ay); val goz = g.spec == null
        p.mag[0] = 30; g.input.fire = true; step(dt); g.input.fire = false; if (e.hp >= 100f) { /* can her adımda dolar; isabet işaretine bakılır */ }; if (d > 30f) step(0.06f); val hit = g.hitMark > 0f
        shots++; if (hit && goz) hits++ else println("DBG sahis iska d=%.1f goz=$goz sapma=%.2f duvar=${g.tpWall} (%.1f,%.1f)".format(d, ay, px, pz)); step(0.4f); g.hitMark = 0f
        p.pitch = q0 - (q0 - p.pitch); g.input.aim = false; repeat(24) { step(dt); if (g.spec === p) kayma = maxOf(kayma, kay() - k0) }; if (g.spec === p && kotlin.math.abs(ang(p.yaw, y0)) < 0.05f) back++ else println("DBG sahis donus d=%.1f fark=%.3f".format(d, ang(p.yaw, y0)))
    }
    ok(kayma < 0.03f, "gecis boyunca hedef ortada (en cok %.3f radyan)".format(kayma)); ok(hits == shots && shots == 40, "nisanda isabet $hits/$shots, en cok sapma %.2f m".format(far)); ok(back >= shots - 2, "birakinca omza ayni bakisla doner $back/$shots")
    // Omuzdan (nişansız) atış: ortadaki rakibe gider
    shots = 0; hits = 0; tries = 0
    while (shots < 30 && tries++ < 9000) {
        val a = w.nodes[r.nextInt(w.nodes.size)]; val b = w.nodes[r.nextInt(w.nodes.size)]; val d = hypot(a[0] - b[0], a[1] - b[1])
        if (d !in 2.5f..9f || !w.clear(a[0], 1.66f, a[1], b[0], 1.05f, b[1]) || !w.clear(a[0], 1f, a[1], b[0], 1f, b[1])) continue
        px = a[0]; pz = a[1]; ex = b[0]; ez = b[1]; p.y = 0f; step(0.1f); if (w.groundAt(px, pz, 0.3f, 0.2f) > 0.1f || w.groundAt(ex, ez, 0.3f, 0.2f) > 0.1f) continue
        face(kotlin.math.atan2(ex - px, -(ez - pz))); g.hitMark = 0f; if (kotlin.math.abs(ang(kotlin.math.atan2(ex - px, -(ez - pz)), g.tpYaw)) * d > 0.12f) continue
        p.spreadHeat = 0f; p.mag[0] = 30; g.input.fire = true; step(dt); g.input.fire = false; shots++; if (g.hitMark > 0f) hits++; step(0.4f)
    }
    ok(shots == 30 && hits >= 28, "omuzdan isabet $hits/$shots")
    // Duvar arkası: gözü duvarı görür, kamera üstünden rakibi görür
    px = 80f; pz = 98f; ex = 80f; ez = 84f; step(0.2f); val box = Box(78f, 0f, 96.6f, 82f, 1.86f, 96.9f, 0, 0f); w.put(box, true); p.yaw = 0f; p.pitch = -0.02f; step(0.8f)
    ok(!w.clear(p.x, p.eyeY, p.z, ex, 1.5f, ez) && w.clear(g.camX, g.camY, g.camZ, ex, 1.6f, ez), "duvar arkasindan rakip gorunur (kamera y=%.2f)".format(g.camY)); face(0f); ok(g.tpWall, "mermi yolu kapali"); run { val bx = ex - (px + Game.TP_SIDE); val bz = pz - ez; p.yaw = kotlin.math.atan2(bx, bz); p.pitch = kotlin.math.atan2(1.55f - (p.eyeY + Game.TP_UP), hypot(bx, bz)) }; step(0.1f); ok(g.tpWall && g.blocked, "rakibin onunde duvar yazisi"); p.yaw = 0.5f; step(0.1f); ok(!g.blocked, "rakip ortada degilken yazi yok"); w.put(box, false)
    // Kamera hiçbir yerde duvarın içine girmez
    var bad = 0; var close = 0; var worst = ""; var cn = 0
    repeat(500) {
        val a = w.nodes[r.nextInt(w.nodes.size)]; px = a[0]; pz = a[1]; p.y = w.groundAt(px, pz, 0.27f, 0.2f); p.vy = 0f; p.yaw = r.nextFloat() * 6.28f; p.pitch = (r.nextFloat() - 0.5f) * 1.6f
        if (w.blocked(px, pz, 0.3f, p.y, p.y + 1.78f)) return@repeat
        step(0.9f); cn++; if (hypot(hypot(g.camX - p.x, g.camZ - p.z), g.camY - p.eyeY) < 1f) close++
        if (g.spec !== p || w.blocked(g.camX, g.camZ, 0.05f, g.camY - 0.4f, g.camY)) { bad++; worst += " (%.1f,%.1f yaw %.2f kam %.1f,%.1f,%.1f)".format(px, pz, p.yaw, g.camX, g.camY, g.camZ) }
    }
    ok(bad == 0 && close < cn / 5, "kamera duvara girmez: $cn yer, icinde $bad, cok yakin $close$worst")
    // Kartal: dürbün kamera göze varınca açılır; kurma kolu çekilirken kamera omuza çıkmaz
    px = 80f; pz = 98f; ex = 60f; ez = 120f; p.y = 0f; p.yaw = 0f; p.pitch = 0f; p.primary = Weapons.byId(4); p.mag[1] = 5; p.mag[0] = 30; g.input.commands.add(Input.SLOT_PRIMARY); step(1.2f); val ks = p.slot; p.mag[ks] = 5
    var erken = false; var acildi = false; g.input.aim = true; repeat(20) { step(dt); if (g.scoped && g.spec != null) erken = true; if (g.scoped) acildi = true }; ok(!erken && acildi && p.weapon.scope, "durbun gozde acilir")
    g.input.fire = true; step(dt); g.input.fire = false; var cikti = false; var kurma = false; repeat(110) { step(dt); if (g.spec != null) cikti = true; if (p.pumping) kurma = true }; ok(!cikti && kurma && g.scoped, "kurarken kamera gozde kalir (cikti=$cikti kurma=$kurma acik=${g.scoped} nisan=${g.input.aim} mermi=${p.mag[ks]} yuva=${p.slot} can=${p.alive} sure=${p.cooldown} dolum=${p.reloadT})"); g.input.aim = false; step(0.5f); ok(g.spec === p && !g.scoped, "durbun kapandi")
    // Az itince yürür, sürükleyince koşar
    fun hiz(run: Boolean, my: Float): Float { p.x = 80f; p.z = 98f; g.input.run = run; g.input.moveY = my; var v = 0f; repeat(40) { g.phaseT = 500f; p.hp = 100f; e.blindT = 1f; e.cooldown = 1f; g.update(dt); v = maxOf(v, p.speedNow) }; g.input.moveY = 0f; g.input.run = false; return v }
    g.input.commands.add(Input.SLOT_PISTOL); step(0.5f); val yv = hiz(false, -1f); val kv = hiz(true, -1f); ok(yv in 1.2f..2.1f && kv > 3.4f, "yurume %.1f, kosu %.1f m/sn".format(yv, kv))
    // Seçim
    px = 80f; pz = 98f; p.y = 0f; g.thirdPerson = false; step(0.4f); ok(g.spec == null && !g.tpOut, "1. sahis secilir"); g.thirdPerson = true; step(0.4f); ok(g.spec === p && g.tpK == 1f, "3. sahsa doner")
    g.input.commands.add(Input.JUMP); step(0.1f); ok(p.hop, "ziplama"); step(1.2f); ok(!p.hop, "yere degdi")
    // Kask ve yelek
    val m = Game::class.java.declaredMethods.first { it.name == "damage" }; m.isAccessible = true
    fun hurt(d: Float, head: Boolean, part: Int) { p.protT = 0f; m.invoke(g, p, d, e, head, false, 1f, 0f, part, false) }
    p.hp = 100f; p.helmet = 1; p.helmetHp = 120f; p.vest = 2; p.vestHp = 160f; hurt(40f, false, 2); ok(kotlin.math.abs(p.hp - 72f) < 0.1f && p.vestHp == 120f, "2. seviye yelek %30 keser (${p.hp})")
    p.hp = 100f; hurt(40f, false, 1); ok(p.hp == 60f, "bacagi korumaz"); p.hp = 100f; hurt(50f, true, 3); ok(kotlin.math.abs(p.hp - 60f) < 0.1f, "kask %20 keser (${p.hp})")
    p.hp = 100f; repeat(4) { p.hp = 100f; hurt(40f, false, 2) }; ok(p.vest == 0 && g.medNote.startsWith("Yele"), "yelek kirildi"); p.hp = 100f
    val md = g.meds.first { it.kind == 6 }; md.wait = 0f; md.x = p.x; md.z = p.z; md.y = p.y; step(0.1f, false); ok(p.vest == 3 && md.wait > 0f, "yerden 3. seviye yelek"); val m2 = g.meds.first { it.kind == 5 }; m2.wait = 0f; m2.x = p.x; m2.z = p.z; m2.y = p.y; step(0.1f, false); ok(p.vest == 3 && m2.wait <= 0f, "kotusu alinmaz")
}
/** Sağlık çantası 60 ayrı oyunda: dolmadıysa sebebi (kim vurdu, nerede, ne oldu) yazılır. */
private fun kitler() {
    val dt = 1f / 60f; val bad = java.util.Collections.synchronizedList(ArrayList<String>()); val died = java.util.concurrent.atomic.AtomicInteger()
    (0 until 60).toList().parallelStream().forEach { _ ->
        val g = Game(Sounds()); g.teamSize = 4; g.sameKit = true; g.input.commands.add(Input.MODE + Game.DROP); g.input.commands.add(Input.START_MED); repeat(4) { g.update(dt) }
        fun calm(sec: Float) { var t = 0f; while (t < sec) { for (f in g.fighters) if (f.ai != null) { f.blindT = 1f; f.cooldown = 1f; if (f.alive) f.hp = 100f }; g.update(dt); t += dt } }
        val p = g.player; var w = 0; while (p.air > 0 && w++ < 60) calm(1f); calm(2f)
        for (k in 0 until 4) {
            if (!p.alive || p.air > 0) { calm(20f) }
            p.x = 80f; p.z = 98f; p.y = 0f; p.vx = 0f; p.vz = 0f; p.protT = 0f; p.hp = 20f; p.regen = 0f; p.meds[2] = 1; val d0 = p.deaths; g.phaseT = 500f
            g.input.commands.add(Input.HEAL + 2); var t = 0f; var low = 20f; var stop = -1f
            while (t < Hava.MED_TIME[2] + 0.1f) { calm(dt * 0.5f); t += dt; low = minOf(low, p.hp); if (p.healT <= 0f && stop < 0f) stop = t }
            if (p.deaths > d0) died.incrementAndGet()
            if (p.hp != 100f || p.meds[2] != 0) bad.add("olum=%d hava=%d can=%.0f enaz=%.0f kesildi=%.2f kit=%d not=%s faz=%d vuran=%s sandik=%s".format(p.deaths - d0, p.air, p.hp, low, stop, p.meds[2], g.medNote, g.phase, g.feed.lastOrNull()?.let { "${it.icon}" }, g.crate?.let { "%.0f,%.0f,%.0f".format(it.x, it.y, it.z) }))
        }
    }
    println("DBG kit ${if (bad.size == died.get()) "tamam" else "HATA"}: 240 deneme, dolmayan ${bad.size}, olen ${died.get()} ${bad.take(8)}")
}
/** 40 ayrı başlangıçta her botun inişi: gazın dışında mı, bir şeyin içinde mi, sonra yürüyebiliyor mu? */
private fun inisler() {
    val dt = 1f / 30f; val bad = java.util.Collections.synchronizedList(ArrayList<String>()); val n = java.util.concurrent.atomic.AtomicInteger(); val roof = java.util.concurrent.atomic.AtomicInteger(); val stay = java.util.concurrent.atomic.AtomicInteger()
    (0 until 40).toList().parallelStream().forEach { _ ->
        val g = Game(Sounds()); g.teamSize = 4; g.sameKit = true; g.input.commands.add(Input.MODE + Game.DROP); g.input.commands.add(Input.START_MED); repeat(3) { g.update(dt) }
        val was = HashMap<Fighter, Int>(); val at = HashMap<Fighter, FloatArray>(); val far = HashMap<Fighter, Float>(); val dead = HashMap<Fighter, Int>()
        repeat(1500) {
            for (f in g.fighters) { f.blindT = 1f; f.cooldown = 1f; if (f.alive) f.hp = 100f }; g.update(dt)
            for (f in g.fighters) {
                if (was[f] == Hava.CHUTE && f.air == 0 && f.ai != null) {
                    n.incrementAndGet(); if (f.y > 1.5f) roof.incrementAndGet(); at[f] = floatArrayOf(f.x, f.y, f.z); far[f] = 0f; dead[f] = f.deaths
                    val r = hypot(f.x - Hava.CX, f.z - Hava.CZ)
                    if (r > Hava.GAS_R || g.world.blocked(f.x, f.z, 0.33f, f.y, f.y + 1.75f)) bad.add("inis r=%.0f (%.1f, %.1f, %.1f)".format(r, f.x, f.y, f.z))
                }
                was[f] = f.air
                val a = at[f]; if (a != null) far[f] = maxOf(far[f]!!, hypot(f.x - a[0], f.z - a[2]))
            }
        }
        for ((f, a) in at) if (far[f]!! < 2f && f.deaths == dead[f]) { stay.incrementAndGet(); bad.add("yerinde kaldi (%.1f, %.1f, %.1f)".format(a[0], a[1], a[2])) }
    }
    println("DBG inis ${if (bad.isEmpty()) "tamam" else "HATA"}: ${n.get()} inis, catiya ${roof.get()}, yerinde kalan ${stay.get()} ${bad.take(12)}")
}
private fun Game.sounds(): Any { val f = Game::class.java.getDeclaredField("sounds"); f.isAccessible = true; return (f.get(this) as Sounds).said }

/** Botlar paraşüt türünü kendi başına oynar: süre, kazanan, gaz, malzeme, sandık, takılma. */
private fun havaMaclari() {
    val dt = 1f / 30f
    val jobs = ArrayList<IntArray>(); for (s in 1..4) for (d in 0..2) jobs.add(intArrayOf(s, d))
    jobs.parallelStream().forEach { (size, diff) ->
        val g = Game(Sounds()); g.teamSize = size
        g.sameKit = true; g.input.commands.add(Input.MODE + Game.DROP); g.input.commands.add(Input.START_EASY + diff); repeat(4) { g.update(dt) }
        var t = 0f; var guard = 0; var stuck = 0; var samples = 0; var gas = 0f; var gasDead = 0; var heals = 0; var opened = 0; var crates = 0; var goldT = 0f; var far = 0f; var all = 0f; var roof = 0f; var first = -1f; var last: Crate? = null; var wasOpen = false; val heal = HashMap<Fighter, Boolean>(); val dead = HashMap<Fighter, Boolean>()
        val pos = HashMap<Fighter, FloatArray>(); val still = HashMap<String, Int>(); var contact = 0f; var maxQuiet = 0f; var quiet = 0f
        while (g.phase != Game.MATCH_END && guard++ < 30000) {
            g.update(dt); if (g.phase != Game.LIVE) continue
            t += dt
            val c = g.crate; if (c !== last) { if (c != null) crates++; last = c; wasOpen = false }; if (c != null && c.opened && !wasOpen) { opened++; wasOpen = true }
            if (g.fighters.any { it.ai?.state == Game.B_FIGHT }) { contact += dt; quiet = 0f } else { quiet += dt; maxQuiet = maxOf(maxQuiet, quiet) }
            if (first < 0f && g.fighters.any { it.deaths > 0 }) first = t
            for (f in g.fighters) {
                if (heal[f] != true && f.healT > 0f) heals++; heal[f] = f.healT > 0f
                if (dead[f] != true && !f.alive && f.gasT > 0f) gasDead++; dead[f] = !f.alive
                if (!f.alive || f.air > 0 || f.ai == null) continue
                all += dt; if (f.gasT > 0f) gas += dt; if (f.weapon.gold) goldT += dt; if (f.weapon.scope) far += dt; if (f.y > 1.9f) roof += dt
            }
            if (guard % 180 == 0) for (f in g.fighters) {
                val s = f.ai ?: continue; if (!f.alive || f.air > 0) { pos.remove(f); continue }
                val o = pos[f]; if (o != null) { samples++; if (hypot(f.x - o[0], f.z - o[1]) < 0.4f && s.state != Game.B_FIGHT && s.holdT <= 0f && f.healT <= 0f) { stuck++; still.merge("${(f.x / 2).toInt() * 2},${(f.z / 2).toInt() * 2}", 1, Int::plus) } }
                pos[f] = floatArrayOf(f.x, f.z)
            }
        }
        val rank = g.ranking()
        println("DBG havamac kisi=${size * 2} zorluk=$diff sure=%.0f ilk olum=%.0f birinci=${rank[0].name}:${rank[0].kills} toplam=${g.fighters.sumOf { it.kills }} temas=%%%.0f sessiz=%.0f takilma=$stuck/$samples gaz=%%%.1f gazolum=$gasDead sarma=$heals sandik=$opened/$crates altin=%%%.0f durbun=%%%.0f cati=%%%.1f yer=${still.entries.sortedByDescending { it.value }.take(3)}".format(t, first, contact / t * 100, maxQuiet, gas / all * 100, goldT / all * 100, far / all * 100, roof / all * 100))
        if (t < 60f || rank[0].kills == 0 && size > 1 || stuck > samples / 12 + 3 || gas / all > 0.05f) println("DBG havamac HATA kisi=${size * 2} zorluk=$diff")
    }
}

/** Botlar takımsız türleri kendi başına oynar: süre, kazanan, takılma, doğar doğmaz görülme. Oyuncu yerinde durur. */
private fun modMaclari() {
    val dt = 1f / 30f
    val jobs = ArrayList<IntArray>(); for (m in intArrayOf(Game.FFA, Game.RACE)) for (map in 0 until World.ADA) for (s in intArrayOf(2, 4)) jobs.add(intArrayOf(m, map, s)); jobs.add(intArrayOf(Game.PISTOL, World.KARLI, 3))
    jobs.parallelStream().forEach { (m, map, size) ->
        val g = Game(Sounds()); g.teamSize = size
        g.input.commands.add(Input.MAP + map); g.input.commands.add(Input.MODE + m); g.input.commands.add(Input.START_MED); repeat(6) { g.update(dt) }
        var t = 0f; var guard = 0; var stuck = 0; var samples = 0; var spawns = 0; var hot = 0; var near = 99f; var knife = 0; var fd = g.fighters.sumOf { it.deaths }; val pos = HashMap<Fighter, FloatArray>(); val was = HashMap<Fighter, Boolean>(); val still = HashMap<String, Int>()
        while (g.phase != Game.MATCH_END && guard++ < 60000) {
            val lv = g.fighters.map { it.level }
            g.update(dt)
            if (m == Game.RACE) g.fighters.forEachIndexed { i, f -> if (f.level > lv[i] && lv[i] == Game.LADDER.size - 1) knife++ }
            if (g.phase != Game.LIVE) continue
            t += dt
            for (f in g.fighters) {
                if (f.alive && was[f] == false) {
                    spawns++; pos.remove(f)
                    for (o in g.fighters) if (o !== f && o.alive) { val d = hypot(o.x - f.x, o.z - f.z); near = minOf(near, d); if (d < 40f && g.world.clear(o.x, o.eyeY, o.z, f.x, f.eyeY, f.z)) { hot++; break } }
                }
                was[f] = f.alive
            }
            if (guard % 180 == 0) for (f in g.fighters) {
                val s = f.ai ?: continue; if (!f.alive) { pos.remove(f); continue }
                val o = pos[f]; if (o != null) { samples++; if (hypot(f.x - o[0], f.z - o[1]) < 0.4f && s.state != Game.B_FIGHT && s.holdT <= 0f) { stuck++; still.merge("${(f.x / 2).toInt() * 2},${(f.z / 2).toInt() * 2}", 1, Int::plus) } }
                pos[f] = floatArrayOf(f.x, f.z)
            }
        }
        val ds = g.fighters.sumOf { it.deaths } - fd
        val top = if (m == Game.PISTOL) "${g.pScore}-${g.bScore}" else "${g.champion?.name} " + g.ranking().map { if (m == Game.RACE) it.level else it.kills }
        println("DBG modmac ${Game.MODE_NAMES[m]} harita=$map kisi=${size * 2} sure=%.0f olum=$ds kazanan=$top dogus=$spawns gorunen=$hot enYakin=%.1f takilma=%.1f%% ${still.entries.sortedByDescending { it.value }.take(3)} bicak=$knife".format(t, near, 100f * stuck / maxOf(1, samples)))
        if (g.phase != Game.MATCH_END) println("DBG modmac HATA bitmedi")
    }
}

private fun izgara(w: World) {
    // Kapi kanatlari yalniz izgaradadir, solids listesinde yoktur: karsilastirmadan once acilir
    for (d in w.doors) w.shut(d, false)
    val r = java.util.Random(9); val a = RayHit(); val b = RayHit(); var bad = 0; var hits = 0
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
            if (s.y1 <= y + 0.45f && ox + rr > s.x0 && ox - rr < s.x1 && oz + rr > s.z0 && oz - rr < s.z1) g = maxOf(g, s.roof?.at(ox, oz) ?: s.y1)
            if (s.y1 > y + 0.4f && s.y0 < y + 1.7f) { val ex = ox - ox.coerceIn(s.x0, s.x1); val ez = oz - oz.coerceIn(s.z0, s.z1); if (ex * ex + ez * ez < rr * rr) bl = true }
        }
        if (g != w.groundAt(ox, oz, rr, y) || bl != w.blocked(ox, oz, rr, y, y + 1.7f)) bad++
    }
    println("DBG izgara ${if (bad == 0) "tamam" else "HATA"}: farkli=$bad / 200000, carpan=$hits")
}

/** Aynı Wi-Fi'de oyun: üç telefon yerine üç oyun, gerçek bağlantıyla. Oyuncuları da bot oynatır; üç ekranda aynı maç görünmeli. */
private fun agOyunu() {
    val dt = 1f / 60f
    fun ok(b: Boolean, n: String) = println("DBG ag ${if (b) "tamam" else "HATA"}: $n")
    val gs = List(3) { Game(Sounds()) }
    val (h, a, b) = gs
    h.net.name = "Kemal"; a.net.name = "Ayşe"; b.net.name = "Kemal"
    fun frame(d: Float = dt) { for (g in gs) { g.mapReady = true; g.update(d) } }
    fun until(sec: Float, f: () -> Boolean): Boolean { val t = System.nanoTime(); while (!f()) { if ((System.nanoTime() - t) / 1e9f > sec) return false; frame(0f); Thread.sleep(5) }; return true }
    println("DBG ag adresler ${Net.addresses()}")
    h.net.host(World.MEYDAN, Game.NORMAL, 2, 1)
    ok(h.net.role == Net.HOST, "oda acildi kod=${h.net.code} ${h.net.error}")
    a.net.search(); ok(until(5f) { a.net.found.isNotEmpty() }, "oda listede gorundu"); a.net.found.values.firstOrNull()?.let { a.net.join(it) }
    ok(until(5f) { a.net.role == Net.GUEST && h.net.lobby!!.seats.size == 2 }, "listeden girildi")
    if (h.net.code.length == 5) { b.net.joinBy(h.net.code); ok(until(6f) { b.net.role == Net.GUEST }, "kodla girildi ${b.net.error}"); b.net.leave(); until(3f) { h.net.lobby!!.seats.size == 2 } }
    b.net.joinBy("yokboyle"); ok(until(10f) { b.net.error.isNotEmpty() }, "olmayan oda: ${b.net.error}")
    b.net.joinBy("kemal"); ok(until(6f) { b.net.role == Net.GUEST && b.net.lobby?.seats?.size == 3 }, "adla girildi")
    println("DBG ag lobi ${b.net.lobby!!.seats.map { it.name + ":" + it.team }}")
    fun score(g: Game): String {
        val mine = g.player.team
        // Kuranın gözünden: sıra numarasına göre öldürme, ölüm, canlı mı; skor kuranın takımı önce
        val f = g.fighters.sortedBy { it.nid }.joinToString(" ") { "${it.kills}/${it.deaths}${if (it.alive) "+" else "-"}" }
        val same = g.fighters.first { it.nid == 0 }.team == mine || g.ffa
        return "$f skor=${if (same) g.pScore else g.bScore}-${if (same) g.bScore else g.pScore} evre=${g.phase} round=${g.round} bomba=${if (g.mode == Game.BOMB) g.bomb.state else 0} yer=${g.drops.size} malzeme=${g.meds.size}"
    }
    for ((mode, size, limit) in listOf(Triple(Game.NORMAL, 2, 300f), Triple(Game.BOMB, 3, 420f), Triple(Game.RACE, 2, 150f), Triple(Game.FFA, 4, 150f), Triple(Game.DROP, 4, 260f))) {
        val nm = Game.MODE_NAMES[mode]
        val t0 = System.nanoTime()
        h.net.choose(if (mode == Game.DROP) World.ADA else World.MEYDAN, mode, size, 1); until(2f) { a.net.lobby!!.mode == mode && b.net.lobby!!.mode == mode }
        h.net.start(); ok(until(20f) { gs.all { it.nm != 0 && !it.netWait && it.phase != Game.MENU } }, "$nm basladi, ${h.fighters.size} kisi")
        for (g in gs) { g.player.ai = Brain(); g.player.ai!!.dropX = 60f + 20f * g.player.nid; g.player.ai!!.dropZ = 80f; g.input.commands.add(Input.READY) }
        ok(gs.map { g -> g.fighters.first { it.nid == 1 }.let { if (it === g.player) "Ayşe" else it.name } }.toSet() == setOf("Ayşe"), "$nm adlar ayni")
        var t = 0f; var n = 0; var bad = 0; var firstBad = ""; var err = 0f; var errN = 0; var far = 0f; var plants = 0; var lastBomb = 0; var minHp = 0; var readyRound = 1; val seen = java.util.TreeSet<Int>(); var tilt = 0f
        while (t < limit && h.phase != Game.MATCH_END) {
            frame(); t += dt; n++; Thread.sleep(1)
            if (h.phase == Game.BUY && h.round != readyRound) { readyRound = h.round; for (g in gs) g.input.commands.add(Input.READY) }
            if (mode == Game.BOMB && h.bomb.state != lastBomb) { lastBomb = h.bomb.state; seen.add(lastBomb) }
            if (n % 10 == 0 && h.phase == Game.LIVE) for (g in gs) for (o in gs) if (g !== o) {
                val me = o.player; val him = g.fighters.firstOrNull { it.nid == me.nid } ?: continue
                if (!me.alive || !him.alive || me.air > 0 || him.air > 0) continue
                val e = hypot(me.x - him.x, me.z - him.z); err += e; errN++; far = maxOf(far, e)
            }
            if (n % 240 == 0) {
                repeat(3) { Thread.sleep(25); frame(0f) }
                val s = gs.map { score(it) }
                if (s.toSet().size != 1) { bad++; if (firstBad.isEmpty()) firstBad = "\nDBG ag   " + s.joinToString("\nDBG ag   ") }
                if (h.fighters.any { f -> f.alive && gs.any { g -> kotlin.math.abs(g.fighters.first { it.nid == f.nid }.hp - f.hp) > 12f } }) minHp++
            }
        }
        repeat(4) { Thread.sleep(30); frame(0f) }
        ok(bad <= n / 240 / 12, "$nm uc ekranda ayni ($bad/${n / 240} farkli)$firstBad"); ok(minHp <= 1 + n / 240 / 10, "$nm can ayni ($minHp farkli)")
        ok(errN > 0 && err / errN < 0.6f, "$nm yer farki ort %.2f m, en cok %.1f m".format(err / maxOf(1, errN), far))
        println("DBG ag $nm %.0f sn oynandi (%.0f sn surdu) ${score(h)} konuk oldurme=${a.player.kills}+${b.player.kills} bomba=$seen birinci=${gs.map { it.champion?.nid }} kazanan=${gs.map { it.lastWinner }} yazi=${gs.map { it.message }}".format(t, (System.nanoTime() - t0) / 1e9f))
        ok(a.player.kills + b.player.kills + a.player.deaths + b.player.deaths > 0, "$nm konuklar savasti")
        if (mode == Game.DROP) {
            // Kuranla katılanın eşyası: yerden dürbün, ilaç, sandık; ayrılanın yerine bot
            val p = a.player; if (h.phase == Game.LIVE) {
                until(1f) { p.alive }; val nid = p.nid; a.input.commands.add(Input.TO_MENU); frame(); ok(a.net.role == Net.OFF && a.phase == Game.MENU, "konuk ayrildi")
                ok(until(3f) { h.fighters.first { it.nid == nid }.let { !it.net && it.ai != null } }, "yerine bot gecti"); repeat(300) { frame(); Thread.sleep(1) }; ok(h.phase == Game.LIVE || h.phase == Game.ROUND_END, "mac suruyor")
            }
        }
        h.input.commands.add(Input.TO_MENU); frame(); ok(until(3f) { b.phase == Game.MENU || b.phase == Game.MATCH_END }, "$nm lobiye donuldu")
        for (g in gs) if (g.phase == Game.MATCH_END) g.input.commands.add(Input.TO_MENU); until(1f) { gs.all { it.phase == Game.MENU } }
        for (g in gs) g.player.ai = null
        ok(h.net.role == Net.HOST && b.net.role == Net.GUEST && !h.net.playing, "$nm oda acik kaldi")
    }
    // Kuran kapanınca katılan menüye döner
    h.net.start(); until(10f) { b.phase != Game.MENU }; h.net.leave(); ok(until(4f) { b.phase == Game.MENU && b.net.role == Net.OFF }, "kuran gidince menu: ${b.net.error}")
}

/** Hayatta kalma türü: kapılar, eşya alma, araç sürme. */
/** Mermi düşüşü ve uçuş süresi; köşeden eğilme: kamera, isabet yeri, duvar, koşunca doğrulma, ağ. */
private fun mermiVeEgilme() {
    val dt = 1f / 60f
    fun ok(b: Boolean, n: String) = println("DBG hayat ${if (b) "tamam" else "HATA"}: $n")
    val g = Game(Sounds()); g.input.commands.add(Input.MODE + Game.SURVIVE); g.input.commands.add(Input.START_MED); repeat(4) { g.update(dt) }
    val p = g.player; val e = g.fighters[1]; val w = g.world
    val shoot = Game::class.java.declaredMethods.first { it.name == "shoot" }; shoot.isAccessible = true
    val fly = Game::class.java.declaredMethods.first { it.name == "flyBullets" }; fly.isAccessible = true
    val aim = Game::class.java.getDeclaredField("aiming"); aim.isAccessible = true
    fun park() { for (f in g.fighters) if (f !== p) { f.x = 6f; f.z = 6f; f.y = 200f; f.air = 1; f.vy = 0f; f.hp = 100f }; p.air = 0; p.landT = 0f; p.hp = 100f; g.phaseT = 600f }
    g.thirdPerson = false; park(); repeat(30) { park(); g.update(dt) }
    // Göğün ortasında, arada hiçbir şey yokken: hedef merminin ineceği yerde mi vurulur?
    val hy = Game::class.java.getDeclaredField("hitPY"); hy.isAccessible = true
    fun shot(id: Int, d: Float, low: Float): FloatArray {
        park(); p.give(Weapons.byId(id)!!); p.fit[p.slot] = if (id == 0) 0 else 4; p.spreadHeat = 0f; aim.setBoolean(g, true)
        p.x = 300f; p.z = 640f; p.y = 80f; p.vx = 0f; p.vz = 0f; p.onGround = true; p.crouch = 0f; p.prone = 0f; p.yaw = 1.5708f; p.pitch = 0f; p.peek = 0f
        e.air = 0; e.x = 300f + d; e.z = 640f; e.y = p.eyeY - low - e.height * 0.62f; e.protT = 0f; e.hp = 100f; e.car = null; e.vest = 0; e.helmet = 0
        val t = Game::class.java.getDeclaredField("tpPitch"); t.isAccessible = true; t.setFloat(g, 0f); val ty = Game::class.java.getDeclaredField("tpYaw"); ty.isAccessible = true; ty.setFloat(g, p.yaw)
        shoot.invoke(g, p, true); var s = 0f; while (g.flying > 0 && s < 3f) { fly.invoke(g, dt); s += dt }
        return floatArrayOf(if (e.hp < 100f) p.eyeY - hy.getFloat(g) else 99f, s)
    }
    for ((id, d) in listOf(2 to 40f, 2 to 100f, 2 to 200f, 2 to 300f, 4 to 300f, 4 to 400f, 1 to 150f, 0 to 50f)) {
        val low = Weapons.dropAngle(Weapons.byId(id)!!, d) * d
        val a = Array(12) { shot(id, d, low) }; val hit = a.filter { it[0] < 90f }; val avg = hit.map { it[0] }.average().toFloat()
        ok(hit.size == 12 && kotlin.math.abs(avg - low) < 0.10f, "mermi ${Weapons.byId(id)!!.name} %.0f m: isabet ${hit.size}/12, beklenen dusus %.2f m, olculen %.2f m, 60 m'den sonra %.2f sn ucar".format(d, low, avg, a[0][1]))
    }
    // Eğilme: açık yerde baş yana çıkar
    aim.setBoolean(g, false); g.input.moveX = 0f; g.input.moveY = 0f
    val n = w.nodes.first { a -> (0..7).all { !w.blocked(a[0] + kotlin.math.sin(it * 0.785f) * 1.4f, a[1] + kotlin.math.cos(it * 0.785f) * 1.4f, 0.3f, 0.3f, 2f) } && w.groundAt(a[0], a[1], 0.3f, 0.5f) < 0.3f }
    fun stand(x: Float, z: Float, yaw: Float) { p.x = x; p.z = z; p.y = w.groundAt(x, z, 0.3f, 0.5f); p.vx = 0f; p.vz = 0f; p.vy = 0f; p.yaw = yaw; p.pitch = 0f; p.crouch = 0f; p.prone = 0f; g.input.crouch = false; g.input.prone = false; g.input.run = false; g.input.peek = 0; p.peek = 0f }
    fun run(k: Int) = repeat(k) { park(); g.update(dt) }
    stand(n[0], n[1], 0f); run(3); g.input.peek = 1; run(40)
    ok(p.eyeX - p.x in 0.40f..0.46f && kotlin.math.abs(p.eyeZ - p.z) < 0.02f, "saga egilince goz %.2f m sagda".format(p.eyeX - p.x))
    g.input.peek = -1; run(40); ok(p.eyeX - p.x in -0.46f..-0.40f, "sola egilince goz %.2f m".format(p.eyeX - p.x))
    val hit = Game::class.java.declaredMethods.first { it.name == "hitBody" }; hit.isAccessible = true
    fun part(off: Float, h: Float) = hit.invoke(g, p, p.x + off, p.y + h, p.z - 5f, 0f, 0f, 1f, 20f) as Int
    ok(part(p.eyeX - p.x, 1.58f) == 3 && part(0f, 1.62f) == 0 && part(0f, 0.4f) == 1, "egilenin basi yandadir, bacagi yerinde: ${part(p.eyeX - p.x, 1.58f)} ${part(0f, 1.62f)} ${part(0f, 0.4f)}")
    g.input.run = true; g.input.moveY = -1f; run(40); ok(g.input.peek == 0 && kotlin.math.abs(p.peek) < 0.05f, "kosunca dogrulur (%.2f)".format(p.peek)); g.input.moveY = 0f; g.input.run = false
    stand(n[0], n[1], 0f); run(3); g.input.peek = 1; run(20); g.input.prone = true; run(40); ok(g.input.peek == 0 && p.peek == 0f, "yatinca dogrulur"); g.input.prone = false; run(60)
    // Yanı duvarken baş duvara girmez
    var gir = 0; var dene = 0; val r = java.util.Random(3)
    while (dene < 300) {
        val a = w.nodes[r.nextInt(w.nodes.size)]; val yaw = r.nextFloat() * 6.28f; val x = a[0] + (r.nextFloat() - 0.5f) * 3f; val z = a[1] + (r.nextFloat() - 0.5f) * 3f
        if (w.blocked(x, z, 0.3f, 0.3f, 2f) || w.groundAt(x, z, 0.3f, 0.5f) > 0.3f) continue
        dene++; stand(x, z, yaw); g.input.peek = if (dene % 2 == 0) 1 else -1; run(16)
        if (p.peek != 0f && !w.clear(p.x, p.eyeY, p.z, p.eyeX, p.eyeY, p.eyeZ) || w.blocked(p.eyeX, p.eyeZ, 0.04f, p.eyeY - 0.03f, p.eyeY + 0.03f)) gir++
    }
    ok(gir == 0, "egilen bas duvara girmez ($dene deneme, $gir)")
    // Köşe: gövde duvarın arkasında, baş dışarıda
    var kose = 0; dene = 0; var say = 0
    while (say < 60 && dene++ < 60000) {
        val a = w.nodes[r.nextInt(w.nodes.size)]; val yaw = r.nextInt(4) * 1.5708f; val x = a[0] + (r.nextFloat() - 0.5f) * 3f; val z = a[1] + (r.nextFloat() - 0.5f) * 3f
        if (w.blocked(x, z, 0.3f, 0.3f, 2f) || w.groundAt(x, z, 0.3f, 0.5f) > 0.3f) continue
        val fx = kotlin.math.sin(yaw); val fz = -kotlin.math.cos(yaw); val rx = kotlin.math.cos(yaw); val rz = kotlin.math.sin(yaw)
        if (w.clear(x, 1.6f, z, x + fx * 1.2f, 1.6f, z + fz * 1.2f) || !w.clear(x + rx * 0.44f, 1.6f, z + rz * 0.44f, x + rx * 0.44f + fx * 12f, 1.6f, z + rz * 0.44f + fz * 12f) || !w.clear(x, 1.6f, z, x + rx * 0.7f, 1.6f, z + rz * 0.7f)) continue
        say++; stand(x, z, yaw); run(3); g.input.peek = 1; run(40)
        val y = p.eyeY; if (!w.clear(p.x, y, p.z, p.x + fx * 10f, y, p.z + fz * 10f) && w.clear(p.eyeX, y, p.eyeZ, p.eyeX + fx * 10f, y, p.eyeZ + fz * 10f)) kose++
    }
    ok(say == 60 && kose >= 57, "koseden egilince karsi gorunur $kose/$say")
    // Ağ: eğilme öteki telefona gider
    val s = NetState(); p.peekWant = -1f; p.air = 0; s.of(p, false); val o = java.io.ByteArrayOutputStream(); s.write(java.io.DataOutputStream(o)); val q = NetState(); q.read(java.io.DataInputStream(java.io.ByteArrayInputStream(o.toByteArray())))
    ok(q.peek == -1 && q.air == 0, "ag: egilme ${q.peek} hava ${q.air}")
}

private fun hayatKurallari() {
    val dt = 1f / 60f
    fun ok(b: Boolean, n: String) = println("DBG hayat ${if (b) "tamam" else "HATA"}: $n")
    val snd = Sounds(); val g = Game(snd)
    g.input.commands.add(Input.MODE + Game.SURVIVE); g.input.commands.add(Input.START_MED); repeat(4) { g.update(dt) }
    val p = g.player; val w = g.world
    ok(w.id == World.KARAYEL && g.fighters.size == 50 && g.phase == Game.LIVE && p.air == Hava.IN_PLANE, "50 kisi ucakta")
    ok(g.fighters.all { it.primary == null && it.side === Weapons.fist && it.ammo.sum() == 0 && it.meds.sum() == 0 && it.helmet == 0 && it.vest == 0 && it.bag == 0 && it.nades.sum() == 0 }, "herkes yalniz kiyafetli")
    println("DBG hayat yerde silah=${g.drops.size} malzeme=${g.meds.size} " + (0 until Hayatta.KINDS).joinToString(" ") { k -> "$k:${g.meds.count { it.kind == k }}" } + " | " + g.drops.groupingBy { it.w.name }.eachCount())
    fun hold(n: Int, each: () -> Unit = {}) = repeat(n) { for (f in g.fighters) if (f !== p) { f.x = 6f; f.z = 6f; f.y = 200f; f.air = 1; f.hp = 100f; f.vy = 0f }; p.hp = 100f; p.air = 0; g.phaseT = 600f; g.update(dt); each() }
    p.air = 0; p.landT = 0f; g.input.moveY = 0f
    // Her kapidan iki yone gecilir
    var gecti = 0; val kaldi = ArrayList<String>(); var acan = 0
    for ((i, d) in w.doors.withIndex()) for (yon in intArrayOf(-1, 1)) {
        p.x = d.x + (if (d.alongZ) yon * 1.75f else 0f); p.z = d.z + (if (d.alongZ) 0f else yon * 1.75f); p.y = w.groundAt(p.x, p.z, 0.3f, 1f); p.vx = 0f; p.vz = 0f; p.vy = 0f
        if (w.blocked(p.x, p.z, 0.3f, p.y + 0.4f, p.y + 1.7f)) { kaldi.add("$i:$yon dolu"); continue }
        p.yaw = if (d.alongZ) (if (yon < 0) 1.5708f else -1.5708f) else (if (yon < 0) 3.1416f else 0f)
        g.input.moveY = 0f; hold(2); g.input.moveY = -1f; g.input.run = true; var ac = false
        hold(75) { if (d.k > 0.5f) ac = true }
        if (ac) acan++
        val o = if (d.alongZ) p.x - d.x else p.z - d.z
        if (o * yon < -0.5f) gecti++ else kaldi.add("$i:$yon (%.1f,%.1f) %.2f".format(d.x, d.z, o * yon))
        g.input.moveY = 0f; p.x = w.cx; p.z = w.cz; hold(1)
    }
    g.input.run = false; hold(60)
    ok(kaldi.size <= 2 && acan >= gecti - 2, "kapi gecisi $gecti/${w.doors.size * 2} acilan=$acan ses=${snd.said[90]}/${snd.said[91]} kalan=$kaldi")
    ok(w.doors.count { it.k == 1f } >= w.doors.size - 2, "kapilar acik kaldi: ${w.doors.count { it.k == 1f }}/${w.doors.size}")
    run {
        val d = w.doors.first { it.k == 1f }
        fun git(m: Float) { p.x = d.x + (if (d.alongZ) m else 0f); p.z = d.z + (if (d.alongZ) 0f else m); p.y = w.groundAt(p.x, p.z, 0.3f, 1f); p.vx = 0f; p.vz = 0f }
        git(1.2f); hold(3); val gor = g.nearDoor === d; g.input.commands.add(Input.DOOR); hold(60); val kapali = d.k == 0f && d.solid && g.nearDoor == null
        git(8f); hold(5); git(1.2f); hold(60); ok(gor && kapali && d.k == 1f, "kapi dugmesi: gorunur=$gor kapandi=$kapali yeniden=${d.k}")
        git(0f); hold(3); g.input.commands.add(Input.DOOR); hold(40); ok(d.k == 1f, "icinde durulan kapi kapanmaz")
        p.x = w.cx; p.z = w.cz; hold(2)
    }
    // Serbest dusus: goge bakinca uzaga suzulur, yere bakinca dik iner
    run {
        fun dus(bakis: Float): FloatArray {
            p.x = w.cx; p.z = w.cz; p.y = 420f; p.vx = 0f; p.vz = 0f; p.vy = 0f; p.dive = 0f; p.glide = 0f; p.air = Hava.FALLING; p.yaw = 0.8f; p.pitch = bakis; g.input.moveX = 0f; g.input.moveY = -1f
            val y0 = p.y; val dt = 1f / 60f
            repeat(480) { p.hp = 100f; p.pitch = bakis; p.yaw = 0.8f; g.update(dt) }
            val o = floatArrayOf(kotlin.math.hypot(p.x - w.cx, p.z - w.cz), y0 - p.y, kotlin.math.hypot(p.vx, p.vz), -p.vy)
            g.input.moveY = 0f; p.air = Hava.GROUND; p.x = w.cx; p.z = w.cz; p.y = w.groundAt(w.cx, w.cz, 0.28f, 0.5f); p.vx = 0f; p.vz = 0f; p.vy = 0f; p.pitch = 0f
            return o
        }
        val a = dus(0.35f); val b = dus(-0.6f); val c = dus(-1.35f)
        println("dusus 8 sn (yol, alcalma, yatay hiz, dusme hizi): goge ${a.toList()} egik ${b.toList()} yere ${c.toList()}")
        ok(a[0] > 200f && a[0] > b[0] * 1.6f && a[1] < b[1] && c[0] < 6f && c[1] > a[1] * 1.6f, "suzulme")
    }
    // Pencereler: disaridan iceri, iceriden disari
    run {
        var gecen = 0; var deneme = 0; val takilan = ArrayList<String>()
        for ((i, q) in w.gaps.withIndex()) for (yon in intArrayOf(-1, 1)) {
            if (i % 3 != 0) continue
            p.x = q.x + (if (q.alongZ) yon * 0.62f else 0f); p.z = q.z + (if (q.alongZ) 0f else yon * 0.62f); p.y = w.groundAt(p.x, p.z, 0.28f, q.y); p.vx = 0f; p.vz = 0f; p.vy = 0f; p.crouch = 0f; g.input.crouch = false; g.input.moveY = 0f
            // Ust katin disinda durulmaz; onunde esya olan yerden de baslanmaz
            if (q.y - p.y > 1.3f || q.y - p.y < 0.3f || w.blocked(p.x, p.z, 0.28f, p.y, p.y + 1.76f)) continue
            deneme++; p.yaw = if (q.alongZ) (if (yon < 0) 1.5708f else -1.5708f) else (if (yon < 0) 3.1416f else 0f)
            hold(8); g.input.commands.add(Input.JUMP); hold(80)
            val o = (if (q.alongZ) p.x - q.x else p.z - q.z) * yon
            if (o < -0.4f && !w.blocked(p.x, p.z, 0.25f, p.y + 0.02f, p.y + 1.25f)) gecen++ else takilan.add("$i:$yon (%.1f,%.1f,%.1f) %.2f".format(q.x, q.y, q.z, o))
        }
        g.input.crouch = false
        ok(gecen > deneme * 0.93f, "pencere $gecen/$deneme (toplam ${w.gaps.size}) takilan=${takilan.size} ${takilan.take(12)}")
    }
    // Merdivenler: cik ve in
    run {
        val ust = w.solids.filter { kotlin.math.abs(it.y1 - 3.65f) < 0.02f && it.y0 < 0.1f && minOf(it.x1 - it.x0, it.z1 - it.z0) < 0.2f }
        val alt = w.solids.filter { it.y1 in 0.09f..0.2f && it.y0 in -0.1f..0.1f && minOf(it.x1 - it.x0, it.z1 - it.z0) < 0.2f }
        var cikan = 0; var inen = 0; val kalan = ArrayList<String>(); var ensure = 0f
        for (u in ust) {
            val ux = (u.x0 + u.x1) / 2; val uz = (u.z0 + u.z1) / 2
            val a = alt.minByOrNull { hypot((it.x0 + it.x1) / 2 - ux, (it.z0 + it.z1) / 2 - uz) } ?: continue
            val ax = (a.x0 + a.x1) / 2; val az = (a.z0 + a.z1) / 2; val l = hypot(ux - ax, uz - az); val dx = (ux - ax) / l; val dz = (uz - az) / l
            for (o in floatArrayOf(-0.25f, 0f, 0.25f)) {
                p.x = ax - dx * 0.6f - dz * o; p.z = az - dz * 0.6f + dx * o; p.y = 0.05f; p.vx = 0f; p.vz = 0f; p.vy = 0f; p.crouch = 0f; p.yaw = kotlin.math.atan2(dx, -dz); g.input.run = true; g.input.moveY = -1f; var t = 0f
                while (t < 5f && p.y < 3.6f) { hold(1); t += dt }
                if (p.y >= 3.6f) cikan++ else kalan.add("cik (%.1f,%.1f) o=%.2f y=%.2f".format(ux, uz, o, p.y)); ensure = maxOf(ensure, t)
                p.x = ux + dx * 0.25f - dz * o; p.z = uz + dz * 0.25f + dx * o; p.y = 3.65f; p.vx = 0f; p.vz = 0f; p.vy = 0f; p.yaw = kotlin.math.atan2(-dx, dz); t = 0f
                while (t < 5f && p.y > 0.3f) { hold(1); t += dt }
                if (p.y <= 0.3f) inen++ else kalan.add("in (%.1f,%.1f) o=%.2f y=%.2f".format(ux, uz, o, p.y))
            }
        }
        g.input.moveY = 0f; g.input.run = false; p.x = w.cx; p.z = w.cz; p.y = 0f; hold(5)
        ok(ust.isNotEmpty() && cikan == ust.size * 3 && inen == ust.size * 3, "merdiven ${ust.size}: cikan=$cikan inen=$inen enuzun=%.1fsn kalan=${kalan.size} ${kalan.take(8)}".format(ensure))
    }
    // Kendiliginden toplama: once kapali, elle alma denenir
    g.autoTake = false
    p.primary = null; p.sidearm = null; p.ammo.fill(0); p.meds.fill(0); p.nades.fill(0); p.helmet = 0; p.vest = 0; p.bag = 0; g.optics.fill(0); p.sync(); p.slot = 3; hold(2)
    fun al(o: Any): Boolean { g.input.item = o; g.input.commands.add(Input.TAKE); hold(45); return true }
    val d = g.drops.first { it.w.id == 2 || it.w.id == 8 || it.w.id == 4 }
    fun yanina(x: Float, y: Float, z: Float) { p.x = x; p.z = z; p.y = y; p.vx = 0f; p.vz = 0f; p.vy = 0f; hold(20) }
    yanina(d.x, d.y + 0.05f, d.z)
    ok(g.around.any { it.item === d }, "yerdeki silah listede: ${g.around.map { it.name }}")
    al(d); ok(p.primary === d.w && p.slot == 1 && d !in g.drops, "silah alindi: ${p.weapon.name} ${p.mag[1]}/${p.reserve[1]}")
    val cal = Hayatta.cal(d.w); val m0 = p.ammo[cal]
    val mm = g.meds.first { it.kind == Hayatta.AMMO + cal && it.wait <= 0f }; val nn = mm.n
    yanina(mm.x, mm.y, mm.z); al(mm); ok(p.ammo[cal] == m0 + nn || p.ammo[cal] == Hayatta.room(cal, p.bag), "mermi alindi: $m0 + $nn = ${p.ammo[cal]}")
    p.mag[1] = 1; p.sync(); g.input.commands.add(Input.RELOAD); hold(260); ok(p.mag[1] > 1 && p.ammo[cal] < m0 + nn, "doldurunca ortak mermi azaldi: ${p.mag[1]} / ${p.ammo[cal]}")
    for (k in intArrayOf(0, 1, 2, 3, 5, 7, 9, 10, Hayatta.NADE)) {
        val q = g.meds.firstOrNull { it.kind == k } ?: continue
        val say = { p.meds.sum() + p.helmet * 10 + p.vest * 10 + p.bag * 10 + g.optics.sum() + p.nades.sum() }
        val o = say(); yanina(q.x, q.y, q.z); al(q); ok(say() > o, "alindi: ${Hayatta.label(k, 1)} ($o -> ${say()})")
    }
    // Kendiliginden toplama
    run {
        fun koy(k: Int, n: Int) { g.meds.add(Med(k, p.x + 0.4f, p.y, p.z).also { it.n = n }) }
        fun bos() { p.primary = null; p.sidearm = null; p.ammo.fill(0); p.meds.fill(0); p.nades.fill(0); p.sync(); p.slot = 3; g.optics.fill(0); p.bag = 1 }
        p.x = w.cx; p.z = w.cz + 0.5f; p.y = w.groundAt(p.x, p.z, 0.3f, 0.5f); hold(5); g.meds.removeAll { hypot(it.x - p.x, it.z - p.z) < 4f }; g.drops.removeAll { hypot(it.x - p.x, it.z - p.z) < 4f }
        bos(); g.autoTake = true; hold(5)
        koy(Hayatta.AMMO + 1, 30); hold(30); ok(p.ammo[1] == 0, "silahsizken mermi toplanmadi")
        val yer = Drop(Weapons.byId(2)!!, p.x + 0.3f, p.y, p.z + 0.3f, 0f, 12, 0).also { it.rest = true }; g.drops.add(yer); hold(40)
        ok(p.primary?.id == 2 && p.ammo[1] == 30, "ilk silah ve mermisi alindi: ${p.primary?.name} ${p.ammo[1]}")
        g.limits[1] = 90; repeat(4) { koy(Hayatta.AMMO + 1, 30) }; hold(60); ok(p.ammo[1] == 90, "mermi sinirda durdu: ${p.ammo[1]}")
        koy(Hayatta.AMMO + 2, 20); hold(30); ok(p.ammo[2] == 0, "baska silahin mermisi alinmadi")
        repeat(4) { koy(Hayatta.NADE + 1, 1); koy(Hayatta.NADE, 1); koy(Hava.KIT, 1) }; hold(150); ok(p.nades[1] == 3 && p.nades[0] == 2 && p.meds[Hava.KIT] == 2, "sis=${p.nades[1]} el=${p.nades[0]} kit=${p.meds[Hava.KIT]}")
        g.input.commands.add(Input.THROW + 1); hold(60); ok(p.primary == null && p.ammo[1] == 90 && g.drops.any { it.shed }, "silah atildi, mermisi kaldi: ${p.ammo[1]}")
        g.limits[1] = 180; hold(30); ok(p.ammo[1] == 90 && p.primary == null, "atilan silah ve mermisi geri alinmadi"); g.autoTake = false
        g.meds.removeAll { hypot(it.x - p.x, it.z - p.z) < 4f }
    }
    // Mermi araca carpar: ayni atislar yayaya ve suruculere
    run {
        val e = g.fighters.first { it !== p }; val m = Game::class.java.getDeclaredMethod("shoot", Fighter::class.java, Boolean::class.javaPrimitiveType); m.isAccessible = true
        val a = g.cars.first { !it.moto }; val ex = a.x; val ez = a.z; val yer = w.nodes.filter { n -> w.clear(n[0], 1f, n[1], n[0] + 14f, 1f, n[1]) && w.clear(n[0], 1.6f, n[1], n[0] + 14f, 1.6f, n[1]) && !w.blocked(n[0], n[1], 2.6f, 0.2f, 1.8f) }.first()
        fun olc(araba: Boolean, k: Int): Float {
            val c = Arac(k, yer[0], yer[1], 0f); if (araba) { g.cars.add(c); c.driver = p; p.car = c }; p.x = yer[0] + (if (araba) (if (k == 5) -0.27f else if (k == 4) 0f else -0.36f) else 0f); p.z = yer[1]; p.y = 0f; p.crouch = if (araba) 0.9f else 0f; p.vx = 0f; p.vz = 0f; p.air = 0; p.helmet = 0; p.vest = 0
            e.x = yer[0] + 13f; e.z = yer[1]; e.y = 0f; e.air = 0; e.primary = Weapons.byId(2); e.slot = 1; var top = 0f; val s = e.ai!!
            for (i in 0 until 400) { e.mag[1] = 30; e.spreadHeat = 0f; p.hp = 5000f; p.protT = 0f; c.hp = c.tough; s.aimYaw = kotlin.math.atan2(p.x - e.x, -(p.z - e.z)) + (kotlin.random.Random.nextFloat() - 0.5f) * 0.05f; s.aimPitch = kotlin.math.atan2(p.y + p.height * 0.7f - e.eyeY, 13f) + (kotlin.random.Random.nextFloat() - 0.5f) * 0.05f; m.invoke(g, e, false); top += 5000f - p.hp; if (!p.alive) break }
            p.car = null; g.cars.remove(c); p.hp = 100f; return top / 400f
        }
        val yaya = olc(false, 0); val s = (0..6).map { olc(true, it) }
        ok(yaya > 5f && s.withIndex().all { (k, v) -> k == 4 || v < yaya * (if (k == 5) 0.45f else 0.25f) }, "mermi basina hasar: yaya=%.1f araclar=${s.map { "%.1f".format(it) }} saca=${snd.said[89]}".format(yaya)); e.air = 1; e.y = 200f
    }
    aracHasari(g, snd, ::ok)
    // Araclar
    g.zone.fixed(w.cx, w.cz, 400f)
    for (a in g.cars) {
        val kind = Arac.NAMES[a.kind]
        p.x = a.x + kotlin.math.cos(a.yaw) * (a.half + 0.75f); p.z = a.z + kotlin.math.sin(a.yaw) * (a.half + 0.75f); p.y = w.groundAt(p.x, p.z, 0.3f, a.y + 0.5f); hold(4)
        if (g.nearCar !== a) { p.x = a.x - kotlin.math.cos(a.yaw) * (a.half + 0.75f); p.z = a.z - kotlin.math.sin(a.yaw) * (a.half + 0.75f); hold(4) }
        if (g.nearCar == null) { ok(false, "${p.car != null} " + "araca yaklasildi $kind (%.0f,%.0f)".format(a.x, a.z)); continue }
        g.input.commands.add(Input.CAR); hold(1); val bindi = p.car != null; hold(30); val c = p.car ?: a
        val x0 = c.x; val z0 = c.z; var hiz = 0f; var yol = 0f; var lx = c.x; var lz = c.z; var dur = 0; var geri = 0
        // Takilinca geri alip donen acemi bir surucu
        hold(60 * 24) {
            c.hp = c.tough
            // Onune bakar: bes yonden en uzaga acik olani secer
            var iyi = 0f; var ui = -1f
            for (q in intArrayOf(0, -1, 1, -2, 2)) { val e = c.yaw + q * 0.32f; var m = 1f; while (m < 16f && !w.blocked(c.x + kotlin.math.sin(e) * (m + c.len / 2 - 1f), c.z - kotlin.math.cos(e) * (m + c.len / 2 - 1f), c.half + 0.25f, c.y + 0.3f, c.y + 1.2f) && hypot(c.x + kotlin.math.sin(e) * (m + 4f) - w.cx, c.z - kotlin.math.cos(e) * (m + 4f) - w.cz) < w.shoreR(c.x + kotlin.math.sin(e) * (m + 4f) - w.cx, c.z - kotlin.math.cos(e) * (m + 4f) - w.cz) - 6f) m += 0.7f; if (m > ui + 0.8f) { ui = m; iyi = q.toFloat() } }
            if (geri > 0) { geri--; g.input.moveY = 0.9f; g.input.moveX = if (geri > 0 && dur == 0) -0.8f else 0f } else { g.input.moveY = if (kotlin.math.abs(c.speed) > ui * 0.9f + 2f) 0.6f else -0.95f; g.input.moveX = iyi * 0.45f }
            hiz = maxOf(hiz, kotlin.math.abs(c.speed)); val s = hypot(c.x - lx, c.z - lz); yol += s; lx = c.x; lz = c.z
            if (kotlin.math.abs(c.speed) < 0.3f) dur++ else if (dur > 0) dur--; if (dur > 50) { geri = 80; dur = 0 }
        }
        g.input.moveX = 0f; g.input.moveY = 0f; g.input.use = true; hold(240); g.input.use = false; val son = kotlin.math.abs(c.speed)
        g.input.commands.add(Input.CAR); hold(20); val indi = p.car == null && !w.blocked(p.x, p.z, 0.28f, p.y + 0.4f, p.y + 1.6f)
        ok(bindi && indi && hiz > 6f && yol > 50f && son < 1.5f, "$kind bindi=$bindi indi=$indi enhizli=%.0f km/sa yol=%.0f m durunca=%.1f (%.0f,%.0f)->(%.0f,%.0f) carpma=${snd.said[99]} oyuncu=${p.x},${p.y},${p.z} arabada=${p.car != null}".format(hiz * 3.6f, yol, son, x0, z0, c.x, c.z))
    }
}

/** Araç sağlığı: mermiyle azalma, yanma, patlama, lastik ve sürüşe etkisi. */
private fun aracHasari(g: Game, snd: Sounds, ok: (Boolean, String) -> Unit) {
    val p = g.player; val w = g.world; val dt = 1f / 60f; val e = g.fighters.first { it !== p }; val s = e.ai!!
    val m = Game::class.java.getDeclaredMethod("shoot", Fighter::class.java, Boolean::class.javaPrimitiveType); m.isAccessible = true
    val r = java.util.Random(3)
    fun bos(q: FloatArray, n: Float) = (0..15).all { k -> val a = k * 0.3927f; w.clear(q[0], 0.5f, q[1], q[0] + kotlin.math.cos(a) * n, 0.5f, q[1] + kotlin.math.sin(a) * n) } && w.openSky(q[0], q[1], 2f)
    val yer = w.nodes.filter { hypot(it[0] - w.cx, it[1] - w.cz) < 450f && w.groundAt(it[0], it[1], 0.5f, 0.5f) < 0.05f }.let { l -> (0 until 4000).asSequence().map { l[r.nextInt(l.size)] }.first { bos(it, 26f) } }
    g.zone.fixed(w.cx, w.cz, 640f)
    fun kare(n: Int, each: () -> Unit = {}) = repeat(n) { p.hp = 100f; for (f in g.fighters) if (f !== p && f !== e) { f.x = 6f; f.z = 6f; f.y = 200f; f.air = 1; f.hp = 100f }; e.hp = 100f; e.air = 1; e.y = 200f; e.x = 6f; e.z = 6f; g.phaseT = 600f; g.update(dt); each() }
    fun ates(tx: Float, ty: Float, tz: Float, x: Float, z: Float) { p.x = yer[0]; p.z = yer[1] - 22f; p.hp = 100f; p.protT = 9f; e.air = 0; e.x = x; e.z = z; e.y = 0f; e.crouch = 0f; e.primary = Weapons.byId(2); e.slot = 1; e.mag[1] = 30; e.spreadHeat = 0f; s.aimYaw = kotlin.math.atan2(tx - x, -(tz - z)); s.aimPitch = kotlin.math.atan2(ty - e.eyeY, hypot(tx - x, tz - z)); m.invoke(g, e, false) }
    g.cars.removeAll { c -> (hypot(c.x - yer[0], c.z - yer[1]) < 40f).also { if (it) c.park(w, false) } }
    for (kind in 0..6) {
        // Park hâlinde yandan taranır: sağlık her mermide düşer, sonda yanar ve kendiliğinden patlar
        val c = Arac(kind, yer[0], yer[1], 0f); g.cars.add(c); c.park(w, true); p.x = yer[0] - 18f; p.z = yer[1] + 12f; p.y = 0f; p.air = 0; p.landT = 0f
        val y = if (kind == 4) 0.5f else 0.7f; var n = 0; var iyi = true
        while (c.health > Arac.BURN && n < 200) { val o = c.hp; ates(c.x, y, c.z + 0.1f, c.x + 12f, c.z); n++; if (c.hp >= o) iyi = false }
        val once = snd.said[102] ?: 0; var t = 0; kare(1); while (!c.wreck && t < 1200) { kare(1); t++ }
        val zip = c.vy; kare(260); ok(iyi && c.wreck && n in 8..90 && t in 200..700 && (snd.said[102] ?: 0) > once && (kind == 4 || c.lost != 0) && c.parked && zip > 1f, "${Arac.NAMES[kind]} mermi=$n yanma=%.1f sn enkaz=${c.wreck} durdu=${c.parked} kopan=${c.lost} teker=${g.shards.size} yan=${c.roll}/${c.rollV} hiz=${c.speed}/${c.vy} faz=${g.phase}".format(t / 60f))
        p.x = c.x + c.half + 0.5f; p.z = c.z; p.protT = 0f; kare(3); ok(g.nearCar !== c, "enkaza binilmez")
        c.park(w, false); g.cars.remove(c)
    }
    // Lastik: her tekere atılan mermi yalnız onu indirir, iki mermide patlar
    for (kind in 0..6) for (i in 0..3) {
        if (kind == 4 && i % 2 == 1) continue
        val c = Arac(kind, yer[0], yer[1], 0.7f); g.cars.add(c); val tx = c.x + c.fx * c.ahead(i) - c.fz * c.aside(i); val tz = c.z + c.fz * c.ahead(i) + c.fx * c.aside(i); val yon = if (i % 2 == 0) 1f else -1f
        for (park in listOf(true, false)) {
            c.park(w, park); c.tyre.fill(Arac.TYRE); c.hp = c.tough; var n = 0; while (c.tyre[i] > 0f && n < 12) { ates(tx, c.rad(i) * 0.75f, tz, tx - c.fz * yon * 4f, tz + c.fx * yon * 4f); n++ }
            if (c.tyre[i] > 0f || n > 4 || (0..3).any { it != i && c.tyre[it] < Arac.TYRE } || c.health < 0.9f) ok(false, "lastik ${Arac.NAMES[kind]} teker=$i park=$park mermi=$n kalan=${c.tyre.toList()} saglik=${c.health}")
        }
        c.park(w, false); g.cars.remove(c)
    }
    ok((snd.said[100] ?: 0) >= 50, "lastik patlama sesi=${snd.said[100]}")
    // Düz pistte sürüş: inik lastikle yavaş ve yana çeker (dünya boş sayılır: yalnız aracın kendi hesabı)
    val bosDunya = w; val kos = StringBuilder(); var hata = false
    for (kind in 0..6) {
        fun sur(pat: IntArray): FloatArray { val c = Arac(kind, bosDunya.cx, bosDunya.cz, 0f); for (i in pat) { c.tyre[i] = 0f }; var enh = 0f; var don = 0f; val x0 = yer[0]; val z0 = yer[1]
            for (n in 0 until 60 * 14) { c.x = x0; c.z = z0; c.deflate(dt); val a = c.yaw; c.update(bosDunya, dt, 1f, 0f, false); var q = c.yaw - a; if (q > 3f) q -= 6.2832f; if (q < -3f) q += 6.2832f; don += q; enh = maxOf(enh, c.speed) }; return floatArrayOf(enh * 3.6f, don) }
        val sag = sur(intArrayOf()); val bir = sur(intArrayOf(2)); val sol = sur(intArrayOf(3)); val dort = sur(intArrayOf(0, 1, 2, 3))
        kos.append(" ${Arac.NAMES[kind]}: %.0f>%.0f>%.0f km/sa cekme %.2f/%.2f |".format(sag[0], bir[0], dort[0], bir[1], sol[1]))
        if (!(bir[0] < sag[0] * 0.85f && dort[0] < bir[0] && dort[0] > 12f && kotlin.math.abs(sag[1]) < 0.05f && (kind == 4 || bir[1] > 0.4f && sol[1] < -0.4f))) hata = true
    }
    ok(!hata, "inik lastikle surus$kos")
    // İçinde oyuncu varken patlarsa ölür; yandaki araç da zarar görür, uzaktaki görmez
    val a = Arac(6, yer[0], yer[1], 0f); val y1 = Arac(5, yer[0] + 4.2f, yer[1], 0f); val y2 = Arac(5, yer[0] + 16f, yer[1], 0f); g.cars.addAll(listOf(a, y1, y2)); y1.park(w, true); y2.park(w, true)
    p.x = yer[0] - 9f; p.z = yer[1]; p.hp = 100f; p.protT = 0f; p.air = 0
    val hr = Game::class.java.getDeclaredMethod("harm", Arac::class.java, Float::class.javaPrimitiveType, Fighter::class.java); hr.isAccessible = true
    hr.invoke(g, a, 9999f, null); ok(p.hp >= 100f && y1.health < 0.8f && y2.health >= 1f, "9 m uzakta can=${p.hp} yandaki=${y1.health} uzaktaki=${y2.health}")
    kare(200); p.x = yer[0] + 20.2f; p.hp = 100f; p.protT = 0f; hr.invoke(g, y2, 9999f, null); ok(p.hp in 5f..70f, "3 m yaninda patladi can=${p.hp} faz=${g.phase} sag=${p.alive} hava=${p.air} inis=${p.landT} pt=${p.protT} enkaz=${y2.wreck} uzak=${y2.gap(p.x, p.z)} canli=${g.fighters.count { it.alive }}")
    for (c in listOf(a, y1, y2)) { c.park(w, false); g.cars.remove(c) }; g.shards.clear(); p.hp = 100f
    // Dokunulmaz oyuncu: araç patlayınca dışarı atılır, takılı kalmaz (ölüm ayrıca surviveDeath'ten geçer)
    val z = Arac(6, yer[0], yer[1], 0f); g.cars.add(z); z.driver = p; p.car = z; p.protT = 5f; hr.invoke(g, z, 9999f, null); ok(p.alive && p.car == null && z.driver == null, "dokunulmazken disari atildi"); p.protT = 0f; kare(200); z.park(w, false); g.cars.remove(z); g.shards.clear()
    e.air = 1; e.y = 200f; p.hp = 100f
}

/** İçindeyken araç patlarsa oyuncu ölür ve tur biter. */
private fun aractaOlum(): String {
    val g = Game(Sounds()); g.input.commands.add(Input.MODE + Game.SURVIVE); g.input.commands.add(Input.START_MED); repeat(4) { g.update(1f / 60f) }
    val p = g.player; p.air = 0; p.landT = 0f; val c = g.cars.first { it.kind == 6 }; p.x = c.x; p.z = c.z; p.y = 0f; c.park(g.world, false); c.driver = p; p.car = c; p.hp = 100f; p.protT = 0f
    c.hp = c.tough * 0.2f; var n = 0; while (p.alive && n++ < 900) g.update(1f / 60f)
    return if (!p.alive && p.car == null && c.wreck && n > 120 && g.phase == Game.ROUND_END) "tamam: aracta yanarak oldu %.1f sn, yazi=${g.feed.lastOrNull()?.how}".format(n / 60f) else "HATA: aracta olum can=${p.hp} n=$n enkaz=${c.wreck} faz=${g.phase}"
}

/** Botlar oyuncunun indiği ve ateş ettiği yere üşüşüyor mu? */
private fun toplanma() {
    listOf(floatArrayOf(640f, 690f), floatArrayOf(300f, 700f), floatArrayOf(1000f, 700f)).parallelStream().forEach { q ->
        val dt = 1f / 30f; val g = Game(Sounds()); g.input.commands.add(Input.MODE + Game.SURVIVE); g.input.commands.add(Input.START_EASY + 1); repeat(4) { g.update(dt) }
        val p = g.player; val n = g.world.nodes.minByOrNull { hypot(it[0] - q[0], it[1] - q[1]) }!!; var top = 0; var say = 0; var enCok = 0; var kere = 0
        val m = Game::class.java.getDeclaredMethod("shoot", Fighter::class.java, Boolean::class.javaPrimitiveType); m.isAccessible = true
        for (i in 0 until 30 * 260) {
            if (g.phase != Game.LIVE) break
            p.hp = 5000f; p.air = 0; p.landT = 0f; p.x = n[0]; p.z = n[1]; p.y = 0f; p.vx = 0f; p.vz = 0f; p.vy = 0f; p.primary = Weapons.byId(2); p.slot = 1; p.mag[1] = 30
            if (i > 1800 && i % 60 == 0) { p.pitch = 0.6f; m.invoke(g, p, true) }
            g.update(dt)
            if (i > 2400 && i % 30 == 0) { val k = g.fighters.count { it !== p && it.alive && it.air == 0 && hypot(it.x - p.x, it.z - p.z) < 60f }; top += k; say++; if (k > enCok) enCok = k; if (k >= 8) kere++ }
        }
        println("DBG hayat ${if (top > say * 5 || enCok >= 10) "HATA" else "OK"}: 60 m icinde ortalama bot=%.1f en cok=$enCok (8+: $kere/$say) yer=${q[0].toInt()},${q[1].toInt()} kalan=${g.fighters.count { it.alive }}".format(top / maxOf(1f, say.toFloat())))
    }
}

/** 50 kişilik turlar: elenme eğrisi, alan, silahlanma ve hız. */
private fun hayatMaclari() {
    (0..3).toList().parallelStream().forEach { no ->
        val dt = 1f / 30f; val snd = Sounds(); val g = Game(snd)
        g.input.commands.add(Input.MODE + Game.SURVIVE); g.input.commands.add(Input.START_EASY + no % 3); repeat(4) { g.update(dt) }
        val p = g.player; var t = 0f; var next = 60f; val egri = ArrayList<String>(); var guard = 0; val dead = HashSet<Fighter>(); var gaz = 0; var araba = 0; var stuck = 0; var samples = 0; val pos = HashMap<Fighter, FloatArray>(); val still = HashMap<String, Int>(); var ns = 0L; var ilk = -1f; var enUzun = 0L; var dis = 0f; var top = 0f
        while (g.phase == Game.LIVE && guard++ < 40000) {
            // Oyuncu olmesin: alanin ortasinda, havada asili durur
            p.hp = 100f; p.protT = 5f; p.air = 0; p.x = 8f; p.z = 8f; p.y = 60f; p.vy = 0f; p.vx = 0f; p.vz = 0f; p.landT = 0f
            val s0 = System.nanoTime(); g.update(dt); val s1 = System.nanoTime() - s0; ns += s1; enUzun = maxOf(enUzun, s1); t += dt
            for (f in g.fighters) { if (f.ai == null) continue; if (!f.alive) { if (dead.add(f)) { if (ilk < 0f) ilk = t; if (f.gasT > 0f) gaz++ }; continue }; if (f.air == 0) { top += dt; if (f.gasT > 0f) dis += dt } }
            if (guard % 150 == 0) for (f in g.fighters) { val s = f.ai ?: continue; if (!f.alive || f.air > 0) { pos.remove(f); continue }; val o = pos[f]; if (o != null) { samples++; if (hypot(f.x - o[0], f.z - o[1]) < 0.4f && s.state != Game.B_FIGHT && s.holdT <= 0f && f.healT <= 0f && f.takeT <= 0f) { stuck++; still.merge("${f.x.toInt()},${f.z.toInt()} y%.1f s${s.state} yol${s.path.size}".format(f.y), 1, Int::plus) } }; pos[f] = floatArrayOf(f.x, f.z) }
            if (t >= next) { val a = g.fighters.filter { it.alive && it.ai != null }; egri.add("${(t / 60).toInt()}dk:${a.size} silahli=${a.count { it.primary != null || it.sidearm != null }} uzun=${a.count { it.primary?.slot == 1 }} zirh=${a.count { it.helmet > 0 || it.vest > 0 }} r=${g.zone.r.toInt()}"); next += 60f }
        }
        println("DBG hayatmac no=$no zorluk=${no % 3} sure=%.0f ilkolum=%.0f kalan=${g.fighters.count { it.alive }} kazanan=${g.champion?.name} enCok=${g.fighters.maxOf { it.kills }} gazolum=$gaz disarida=%%%.1f takilma=$stuck/$samples kapi=${snd.said[90]} kare=%.2fms enuzun=%.0fms".format(t, ilk, dis / maxOf(1f, top) * 100, ns / 1e6 / guard, enUzun / 1e6) + " | " + egri.joinToString(" | ") + " | " + still.entries.sortedByDescending { it.value }.take(8).map { "${it.key}=${it.value}" })
        if (t < 300f || t > 1120f || egri.getOrNull(3)?.contains(":[0-9] ".toRegex()) == true || g.fighters.count { it.alive } > 1 || stuck > samples / 10) println("DBG hayatmac HATA no=$no")
    }
}
