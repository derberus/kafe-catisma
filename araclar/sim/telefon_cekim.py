# Yalnız bulut denemesi: Game.kt'ye bir çekim senaryosu ekler (sanal telefonda resim almak için). Depodaki oyuna girmez.
p = 'app/src/main/java/com/kafecatisma/app/Game.kt'; t = open(p, encoding='utf8', newline='').read().replace('\r\n', '\n')
a = '    private fun step(dt: Float) {\n'; assert t.count(a) == 1
t = t.replace(a, '''    private var cek = -1
    private var cekT = 0f
    private var cekB = 0L
    private var cekA: Arac? = null
    /** [araç, durum, 3. şahıs] durum: 0 sağlam, 1 ateş edilen, 2 yanan, 3 patlama anı, 4 enkaz, 5 inik lastikle sürüş, 6 ve 7 içeriden (düz, sağa kırık), 8 üstü açık cip dışarıdan, 9 silahlı askerler */
    private val cekL = arrayOf(floatArrayOf(6f, 9f), floatArrayOf(6f, 9f), floatArrayOf(6f, 10f))
    /** Lobi: [kıyafet, hareket, saniye]. */
    private val cekN = arrayOf(floatArrayOf(12f, -1f, 2f), floatArrayOf(14f, 6f, 1.3f), floatArrayOf(9f, 9f, 0.95f), floatArrayOf(10f, 0f, 1.1f), floatArrayOf(13f, 8f, 0.72f))
    private var cekM = 0
    private var cekS = false
    private var cekW = 0L
    private var cekKit = -1
    private fun cekim(dt: Float): Float {
        val p = player
        if (phase == MENU && cek < 0 && cekM < cekN.size) {
            if (!mapReady) return dt
            if (cekW == 0L) cekW = System.nanoTime()
            if (System.nanoTime() - cekW < 40_000_000_000L) return dt
            if (cekB != 0L) { if (System.nanoTime() - cekB > 14_000_000_000L) { cekB = 0L; cekM++; cekT = 0f; cekS = false; menuMan.emote = -1 }; return 1e-5f }
            val n = cekN[cekM]; cekKit = n[0].toInt()
            if (!cekS) { cekS = true; cekT = 0f; if (n[1] >= 0f) showMove(n[1].toInt()) }
            cekT += min(dt, 0.04f); if (cekT > n[2]) { cekB = System.nanoTime(); android.util.Log.i("CEKIM", "$cekM lobi") }
            return min(dt, 0.04f)
        }
        if (phase == MENU) { if (cekT == 0f) { cekT = 1f; input.commands.add(Input.MODE + SURVIVE); input.commands.add(Input.START_MED) }; return dt }
        if (cek < 0) { if (p.air != Hava.IN_PLANE) return dt; cek = 0; cekT = 0f }
        if (cek >= cekL.size) return 1e-5f
        val q = cekL[cek]
        phaseT = 600f; p.hp = 100f; p.protT = 5f
        if (cekB != 0L) { if (System.nanoTime() - cekB > 14_000_000_000L) { cekB = 0L; cek++; cekT = 0f; vaultT = 0f; input.moveY = 0f; input.moveX = 0f }; return 1e-5f }
        if (cekT == 0f) {
            for (f in fighters) if (f !== p) { f.x = 40f; f.z = 640f }
            p.car?.driver = null; p.car = null; cars.clear(); shards.clear(); p.air = 0; p.landT = 0f; p.open = 0f; p.vx = 0f; p.vz = 0f; p.vy = 0f; input.moveY = 0f; input.aim = false; input.fire = false
            val r = java.util.Random(7); var bx = 330f; var bz = 860f
            for (m in 0 until 60000) {
                val a = world.nodes[r.nextInt(world.nodes.size)]; if (dist(a[0], a[1], 330f, 860f) > 260f || !world.openSky(a[0], a[1], 3f) || world.groundAt(a[0], a[1], 0.3f, 0.5f) > 0.05f) continue
                if ((0..11).all { k -> val w = k * 0.5236f; world.clear(a[0], 0.5f, a[1], a[0] + cos(w) * 13f, 0.5f, a[1] + sin(w) * 13f) }) { bx = a[0]; bz = a[1]; break }
            }
            val c = Arac(q[0].toInt(), bx, bz, 0f); cars.add(c); cekA = c; thirdPerson = q[1] == 5f || q[1] == 8f || q[1] == 10f; cekKit = 12; p.emote = -1
            c.paint = if (q[1] == 8f) 11 else if (q[0] == 5f) 3 else 0
            p.give(Weapons.byId(2)!!); p.y = 0f
            if (q[1] in 6f..8f) { c.driver = p; p.car = c; p.yaw = c.yaw }
            else if (q[1] == 5f) { c.driver = p; p.car = c; c.tyre[3] = 0f; c.tyre[1] = 0f; c.hp = c.tough * 0.55f }
            else { c.park(world, true); val u = if (q[1] == 3f) 11f else 5.2f; p.x = bx + 0.72f * u; p.z = bz + 0.69f * u; p.yaw = kotlin.math.atan2(bx - p.x, -(bz - p.z)); p.pitch = -0.13f }
        }
        val c = cekA!!; cekT += dt; protT0(p)
        when (q[1].toInt()) {
            1 -> { input.fire = cekT in 0.8f..2.2f; if (cekT > 0.8f) p.yaw += (if (((cekT * 8f).toInt() and 1) == 0) 0.004f else -0.004f) }
            2 -> if (cekT < 1f) c.hp = c.tough * 0.24f
            3 -> if (cekT >= 2f && !c.wreck) harm(c, 99999f, null)
            4 -> if (cekT >= 0.5f && !c.wreck) harm(c, 99999f, null)
            5 -> input.moveY = -1f
            6 -> { input.moveY = -1f; input.moveX = 0f }
            7 -> { input.moveY = -0.7f; input.moveX = if (cekT > 1.7f) 0.6f else 0f }
            8 -> { input.moveY = 0f; p.yaw = c.yaw + 2.4f; camLook = 1f }
            10 -> if (cekT > 0.8f && p.emote < 0) { p.emote = 6; p.emoteT = 0f; p.emoteYaw = p.yaw + 2.7f; emoteHp = p.hp }
            9 -> { val ids = intArrayOf(20, 21, 22, 23, 24, 2); var n = 0; for (f in fighters) if (f !== p && n < 6) {
                f.air = 0; f.landT = 0f; f.open = 0f; f.hp = 100f; f.ai?.let { it.aimYaw = p.yaw + 2.4f; it.aimPitch = 0f }; f.blindT = 1f; f.cooldown = 1f; val w = Weapons.byId(ids[n])!!
                if (w.slot == 1) { f.primary = w; f.slot = 1 } else { f.sidearm = w; f.slot = 0 }; f.held = w; f.drawT = -1f; val s = (n - 2.5f) * 0.95f
                f.x = p.x + sin(p.yaw) * 3.6f + cos(p.yaw) * s; f.z = p.z - cos(p.yaw) * 3.6f + sin(p.yaw) * s; f.y = 0f; f.vx = 0f; f.vz = 0f; f.yaw = p.yaw + (if (n % 2 == 0) 2.5f else 3.9f); f.crouch = 0f; f.prone = 0f; n++ } }
        }
        val bit = when (q[1].toInt()) { 1 -> 2.15f; 2 -> 3.5f; 3 -> 2.22f; 4 -> 6.5f; 5 -> 2.6f; 6 -> 3.2f; 7 -> 2.25f; else -> 2.4f }
        if (cekT > bit) { cekB = System.nanoTime(); input.fire = false; android.util.Log.i("CEKIM", "${cek + cekN.size} saglik=${c.health} enkaz=${c.wreck} hiz=${c.speed} sapma=${c.yaw} (${p.x}, ${p.z})") }
        return min(dt, 0.04f)
    }
    private fun protT0(p: Fighter) { p.protT = 5f; p.hp = 100f }

    private fun step(dtA: Float) {
        val dt = cekim(dtA)
'''); 
a = 'val lookKit: Int get() = '; assert t.count(a) == 1; t = t.replace(a, a + 'if (cekKit >= 0) cekKit else ')
if 'var glide' not in t: t = t.replace('p.glide = 0f; ', '')   # eski sürümle karşılaştırma
open(p, 'w', encoding='utf8', newline='').write(t)
# Haritanın yüklenme süresi günlüğe
p = 'app/src/main/java/com/kafecatisma/app/Renderer.kt'; t = open(p, encoding='utf8', newline='').read(); a = 'if (game.world !== mapWorld) { loadMap(game.world);'; assert t.count(a) == 1
t = t.replace(a, 'if (game.world !== mapWorld) { val t0 = System.nanoTime(); loadMap(game.world); android.util.Log.i("CEKIMYUK", "harita ${game.world.id} ${(System.nanoTime() - t0) / 1000000} ms");'); open(p, 'w', encoding='utf8', newline='').write(t)

