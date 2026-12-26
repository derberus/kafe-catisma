# Yalnız bulut denemesi: Game.kt'ye bir çekim senaryosu ekler (sanal telefonda resim almak için). Depodaki oyuna girmez.
p = 'app/src/main/java/com/kafecatisma/app/Game.kt'; t = open(p, encoding='utf8', newline='').read().replace('\r\n', '\n')
a = '    private fun step(dt: Float) {\n'; assert t.count(a) == 1
t = t.replace(a, '''    private var cek = -1
    private var cekT = 0f
    private var cekB = 0L
    private var cekA: Arac? = null
    /** [araç, durum, 3. şahıs] durum: 0 sağlam, 1 ateş edilen, 2 yanan, 3 patlama anı, 4 enkaz, 5 inik lastikle sürüş */
    private val cekL = arrayOf(floatArrayOf(5f, 0f), floatArrayOf(6f, 0f), floatArrayOf(4f, 0f), floatArrayOf(6f, 1f), floatArrayOf(4f, 4f), floatArrayOf(6f, 3f), floatArrayOf(6f, 4f), floatArrayOf(6f, 5f))
    private fun cekim(dt: Float): Float {
        val p = player
        if (phase == MENU) { if (cekT == 0f) { cekT = 1f; input.commands.add(Input.MODE + SURVIVE); input.commands.add(Input.START_MED) }; return dt }
        if (cek < 0) { if (p.air != Hava.IN_PLANE) return dt; cek = 0; cekT = 0f }
        if (cek >= cekL.size) return 1e-5f
        val q = cekL[cek]
        phaseT = 600f; p.hp = 100f; p.protT = 5f
        if (cekB != 0L) { if (System.nanoTime() - cekB > 14_000_000_000L) { cekB = 0L; cek++; cekT = 0f; vaultT = 0f; input.moveY = 0f }; return 1e-5f }
        if (cekT == 0f) {
            for (f in fighters) if (f !== p) { f.x = 40f; f.z = 640f }
            p.car?.driver = null; p.car = null; cars.clear(); shards.clear(); p.air = 0; p.landT = 0f; p.open = 0f; p.vx = 0f; p.vz = 0f; p.vy = 0f; input.moveY = 0f; input.aim = false; input.fire = false
            val r = java.util.Random(7); var bx = 330f; var bz = 860f
            for (m in 0 until 60000) {
                val a = world.nodes[r.nextInt(world.nodes.size)]; if (dist(a[0], a[1], 330f, 860f) > 260f || !world.openSky(a[0], a[1], 3f) || world.groundAt(a[0], a[1], 0.3f, 0.5f) > 0.05f) continue
                if ((0..11).all { k -> val w = k * 0.5236f; world.clear(a[0], 0.5f, a[1], a[0] + cos(w) * 13f, 0.5f, a[1] + sin(w) * 13f) }) { bx = a[0]; bz = a[1]; break }
            }
            val c = Arac(q[0].toInt(), bx, bz, 0f); cars.add(c); cekA = c; thirdPerson = q[1] == 5f
            p.give(Weapons.byId(2)!!); p.y = 0f
            if (q[1] == 5f) { c.driver = p; p.car = c; c.tyre[3] = 0f; c.tyre[1] = 0f; c.hp = c.tough * 0.55f }
            else { c.park(world, true); val u = if (q[1] == 3f) 11f else 5.2f; p.x = bx + 0.72f * u; p.z = bz + 0.69f * u; p.yaw = kotlin.math.atan2(bx - p.x, -(bz - p.z)); p.pitch = -0.13f }
        }
        val c = cekA!!; cekT += dt; protT0(p)
        when (q[1].toInt()) {
            1 -> { input.fire = cekT in 0.8f..2.2f; if (cekT > 0.8f) p.yaw += (if (((cekT * 8f).toInt() and 1) == 0) 0.004f else -0.004f) }
            2 -> if (cekT < 1f) c.hp = c.tough * 0.24f
            3 -> if (cekT >= 2f && !c.wreck) harm(c, 99999f, null)
            4 -> if (cekT >= 0.5f && !c.wreck) harm(c, 99999f, null)
            5 -> input.moveY = -1f
        }
        val bit = when (q[1].toInt()) { 1 -> 2.15f; 2 -> 3.5f; 3 -> 2.22f; 4 -> 6.5f; 5 -> 2.6f; else -> 2.4f }
        if (cekT > bit) { cekB = System.nanoTime(); input.fire = false; android.util.Log.i("CEKIM", "$cek saglik=${c.health} enkaz=${c.wreck} hiz=${c.speed} sapma=${c.yaw} (${p.x}, ${p.z})") }
        return min(dt, 0.04f)
    }
    private fun protT0(p: Fighter) { p.protT = 5f; p.hp = 100f }

    private fun step(dtA: Float) {
        val dt = cekim(dtA)
'''); 
if 'var glide' not in t: t = t.replace('p.glide = 0f; ', '')   # eski sürümle karşılaştırma
open(p, 'w', encoding='utf8', newline='').write(t)
# Haritanın yüklenme süresi günlüğe
p = 'app/src/main/java/com/kafecatisma/app/Renderer.kt'; t = open(p, encoding='utf8', newline='').read(); a = 'if (game.world !== mapWorld) { loadMap(game.world);'; assert t.count(a) == 1
t = t.replace(a, 'if (game.world !== mapWorld) { val t0 = System.nanoTime(); loadMap(game.world); android.util.Log.i("CEKIMYUK", "harita ${game.world.id} ${(System.nanoTime() - t0) / 1000000} ms");'); open(p, 'w', encoding='utf8', newline='').write(t)

