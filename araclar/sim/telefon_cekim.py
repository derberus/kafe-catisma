# Yalnız bulut denemesi: Game.kt'ye bir çekim senaryosu ekler (sanal telefonda resim almak için). Depodaki oyuna girmez.
p = 'app/src/main/java/com/kafecatisma/app/Game.kt'; t = open(p, encoding='utf8', newline='').read().replace('\r\n', '\n')
a = '    private fun step(dt: Float) {\n'; assert t.count(a) == 1
t = t.replace(a, '''    private var cek = -1
    private var cekT = 0f
    private var cekB = 0L
    private var cekG: Gap? = null
    /** [tür, bakış ya da an, 3. şahıs] */
    private val cekL = arrayOf(floatArrayOf(2f, 1f, 1f), floatArrayOf(2f, -1f, 1f), floatArrayOf(2f, 1f, 0f), floatArrayOf(2f, -1f, 2f), floatArrayOf(3f, 4f, 0f), floatArrayOf(3f, 9f, 0f), floatArrayOf(3f, 2f, 0f), floatArrayOf(0f, 0.3f, 1f))
    private fun cekim(dt: Float): Float {
        val p = player
        if (phase == MENU) { if (cekT == 0f) { cekT = 1f; input.commands.add(Input.MODE + SURVIVE); input.commands.add(Input.START_MED) }; return dt }
        if (cek < 0) { if (p.air != Hava.IN_PLANE) return dt; cek = 0; cekT = 0f }
        if (cek >= cekL.size) return 1e-5f
        val q = cekL[cek]
        phaseT = 600f; p.hp = 100f; p.protT = 5f
        if (cekB != 0L) { if (System.nanoTime() - cekB > 14_000_000_000L) { cekB = 0L; cek++; cekT = 0f; vaultT = 0f; input.moveY = 0f }; return 1e-5f }
        if (q[0] == 0f) {
            if (cekT == 0f) { input.aim = false; thirdPerson = true; p.x = 640f; p.z = 760f; p.y = 330f; p.vx = 0f; p.vz = 0f; p.vy = 0f; p.dive = 0f; p.glide = 0f; p.air = Hava.FALLING; p.yaw = -0.8f }
            p.pitch = q[1]; p.yaw = -0.8f; input.moveY = -1f; cekT += dt
            if (cekT > 2.4f) { cekB = System.nanoTime(); android.util.Log.i("CEKIM", "$cek") }
            return dt
        }
        val g = cekG ?: world.gaps.filter { it.y in 0.8f..1.1f && dist(it.x, it.z, 330f, 860f) < 260f && !world.blocked(it.x + (if (it.alongZ) 0.62f else 0f), it.z + (if (it.alongZ) 0f else 0.62f), 0.28f, 0.1f, 1.8f) && world.openSky(it.x + (if (it.alongZ) 1.6f else 0f), it.z + (if (it.alongZ) 0f else 1.6f), 0.5f) }.first().also { cekG = it }
        if (q[0] >= 2f) {
            // 2: köşeden eğilme (yön, 1: dışarıdan, 2: dışarıdan çömelik), 3: dürbünde uzak atış (silah)
            if (cekT == 0f) {
                thirdPerson = q[2] > 0f
                for (f in fighters) if (f !== p) { f.x = 40f; f.z = 640f }
                p.air = 0; p.landT = 0f; p.open = 0f; p.vx = 0f; p.vz = 0f; p.vy = 0f; input.moveY = 0f; input.aim = false; input.peek = 0
                val n = world.nodes.filter { a -> dist(a[0], a[1], 330f, 860f) < 260f && world.groundAt(a[0], a[1], 0.3f, 0.5f) < 0.3f }
                var bx = g.x + (if (g.alongZ) 1.6f else 0f); var bz = g.z + (if (g.alongZ) 0f else 1.6f); var by = if (g.alongZ) 0f else 1.5708f
                if (q[0] == 2f) {
                    // Önü duvar, sağı ya da solu açık bir köşe
                    val r = java.util.Random(7)
                    for (m in 0 until 60000) {
                        val a = n[r.nextInt(n.size)]; val x = a[0] + (r.nextFloat() - 0.5f) * 3f; val z = a[1] + (r.nextFloat() - 0.5f) * 3f; val w = r.nextInt(4) * 1.5708f
                        val sx = cos(w) * q[1]; val sz = sin(w) * q[1]; val fx = sin(w); val fz = -cos(w)
                        if (world.blocked(x, z, 0.3f, 0.3f, 2f) || !world.openSky(x, z, 0.5f) || world.groundAt(x, z, 0.3f, 0.5f) > 0.3f) continue
                        if (world.clear(x, 1.6f, z, x + fx * 0.8f, 1.6f, z + fz * 0.8f) || world.clear(x - sx * 0.4f, 1f, z - sz * 0.4f, x - sx * 0.4f + fx * 0.8f, 1f, z - sz * 0.4f + fz * 0.8f)) continue
                        if (!world.clear(x + sx * 0.44f, 1.5f, z + sz * 0.44f, x + sx * 0.44f + fx * 25f, 1.5f, z + sz * 0.44f + fz * 25f) || !world.clear(x, 1.6f, z, x - fx * 4.5f, 1.6f, z - fz * 4.5f)) continue
                        bx = x; bz = z; by = w; break
                    }
                } else { bx = 330f; bz = 860f; by = 0.6f }
                p.x = bx; p.z = bz; p.yaw = by; p.y = world.groundAt(bx, bz, 0.28f, if (q[0] == 3f) 30f else 0.5f); p.pitch = if (q[0] == 3f) -0.01f else 0f
                p.give(Weapons.byId(if (q[0] == 3f) q[1].toInt() else 2)!!); p.fit[p.slot] = if (q[0] == 3f) (if (q[1] == 2f) 3 else 5) else 3
            }
            input.crouch = q[2] == 2f
            cekT += dt
            if (cekT > 1.2f) { if (q[0] == 2f) input.peek = q[1].toInt() else input.aim = true }
            if (cekT > 2.4f) { cekB = System.nanoTime(); android.util.Log.i("CEKIM", "$cek egil=${p.peek} menzil=$ranged (${p.x}, ${p.z})") }
            return min(dt, 0.05f)
        }
        if (cekT < 1f) {
            thirdPerson = q[2] > 0f; input.peek = 0; input.aim = false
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

