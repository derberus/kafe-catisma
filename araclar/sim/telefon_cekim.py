# Yalnız bulut denemesi: Game.kt'ye bir çekim senaryosu ekler (sanal telefonda resim almak için). Depodaki oyuna girmez.
p = 'app/src/main/java/com/kafecatisma/app/Game.kt'; t = open(p, encoding='utf8', newline='').read().replace('\r\n', '\n')
a = '    private fun step(dt: Float) {\n'; assert t.count(a) == 1
t = t.replace(a, '''    private var cek = -1
    private var cekT = 0f
    private var cekB = 0L
    private var cekG: Gap? = null
    /** [tür, bakış ya da an, 3. şahıs] */
    private val cekL = arrayOf(floatArrayOf(0f, 0.3f, 0f), floatArrayOf(0f, -0.6f, 0f), floatArrayOf(0f, -1.35f, 0f), floatArrayOf(1f, 0.20f, 0f), floatArrayOf(1f, 0.40f, 0f), floatArrayOf(1f, 0.58f, 0f), floatArrayOf(1f, 0.80f, 0f), floatArrayOf(1f, 0.24f, 1f), floatArrayOf(1f, 0.44f, 1f), floatArrayOf(1f, 0.60f, 1f), floatArrayOf(1f, 0.80f, 1f))
    private fun cekim(dt: Float): Float {
        val p = player
        if (phase == MENU) { if (cekT == 0f) { cekT = 1f; input.commands.add(Input.MODE + SURVIVE); input.commands.add(Input.START_MED) }; return dt }
        if (cek < 0) { if (p.air != Hava.IN_PLANE) return dt; cek = 0; cekT = 0f }
        if (cek >= cekL.size) return 1e-5f
        val q = cekL[cek]
        phaseT = 600f; p.hp = 100f; p.protT = 5f
        if (cekB != 0L) { if (System.nanoTime() - cekB > 14_000_000_000L) { cekB = 0L; cek++; cekT = 0f; vaultT = 0f; input.moveY = 0f }; return 1e-5f }
        if (q[0] == 0f) {
            if (cekT == 0f) { p.x = 640f; p.z = 760f; p.y = 330f; p.vx = 0f; p.vz = 0f; p.vy = 0f; p.dive = 0f; p.glide = 0f; p.air = Hava.FALLING; p.yaw = -0.8f }
            p.pitch = q[1]; p.yaw = -0.8f; input.moveY = -1f; cekT += dt
            if (cekT > 2.4f) { cekB = System.nanoTime(); android.util.Log.i("CEKIM", "$cek") }
            return dt
        }
        val g = cekG ?: world.gaps.filter { it.y in 0.8f..1.1f && dist(it.x, it.z, 330f, 860f) < 260f && !world.blocked(it.x + (if (it.alongZ) 0.62f else 0f), it.z + (if (it.alongZ) 0f else 0.62f), 0.28f, 0.1f, 1.8f) && world.openSky(it.x + (if (it.alongZ) 1.6f else 0f), it.z + (if (it.alongZ) 0f else 1.6f), 0.5f) }.first().also { cekG = it }
        if (cekT < 1f) {
            thirdPerson = q[2] > 0f
            p.air = 0; p.landT = 0f; p.open = 0f; p.vx = 0f; p.vz = 0f; p.vy = 0f; p.x = g.x + (if (g.alongZ) 0.62f else 0f); p.z = g.z + (if (g.alongZ) 0f else 0.62f); p.y = world.groundAt(p.x, p.z, 0.28f, g.y); p.yaw = if (g.alongZ) -1.5708f else 0f; p.pitch = -0.1f; spec = null
            for (f in fighters) if (f !== p) { f.x = 40f; f.z = 640f }
            cekT += dt
            if (cekT >= 1f) input.commands.add(Input.JUMP)
            return dt
        }
        cekT += dt
        if (vaultT > 0f && vaultQ >= q[1] || cekT > 4f) { cekB = System.nanoTime(); android.util.Log.i("CEKIM", "$cek q=$vaultQ") }
        return min(dt, 0.02f)
    }

    private fun step(dtA: Float) {
        val dt = cekim(dtA)
'''); 
if 'var glide' not in t: t = t.replace('p.glide = 0f; ', '')   # eski sürümle karşılaştırma
open(p, 'w', encoding='utf8', newline='').write(t)
# Haritanın yüklenme süresi günlüğe
p = 'app/src/main/java/com/kafecatisma/app/Renderer.kt'; t = open(p, encoding='utf8', newline='').read(); a = 'if (game.world !== mapWorld) { loadMap(game.world);'; assert t.count(a) == 1
t = t.replace(a, 'if (game.world !== mapWorld) { val t0 = System.nanoTime(); loadMap(game.world); android.util.Log.i("CEKIMYUK", "harita ${game.world.id} ${(System.nanoTime() - t0) / 1000000} ms");'); open(p, 'w', encoding='utf8', newline='').write(t)

