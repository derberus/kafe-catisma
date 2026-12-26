package com.kafecatisma.app

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Parçacık efektleri: patlama, namlu ateşi ve duman, bombanın yol çizgisi. Android'e bağlı değildir;
 * dokulu dörtgenleri [out] dizisine yazar (köşe başına 10 sayı: konum 3, doku 2, renk 4, parlaklık 1),
 * Renderer bunu tek seferde çizer. Doku kareleri: araclar/build_fx.py
 */
class Fx {
    companion object {
        const val SMOKE = 0
        const val SMOKE2 = 1
        const val FIRE = 2
        const val STAR = 3
        const val SIDE = 4
        const val GLOW = 5
        const val RING = 6
        const val CHUNK = 7
        /** Kan (araclar/build_kan.py): iki sıçrama, birikinti, damla, pus. */
        const val SPLAT = 8
        const val SPRAY = 9
        const val POOL = 10
        const val DROP = 11
        const val MIST = 12
        const val MAX_QUADS = 700
        private const val MAX_PARTS = 260
    }

    private class P {
        var x = 0f; var y = 0f; var z = 0f
        var vx = 0f; var vy = 0f; var vz = 0f
        var life = 0f; var max = 1f; var wait = 0f
        var s0 = 0f; var s1 = 0f
        var rot = 0f; var spin = 0f
        var r = 1f; var g = 1f; var b = 1f; var a = 1f
        var add = 0f; var drag = 0f; var grav = 0f; var floor = 0f
        var tile = 0; var streak = false
        /** Sis perdesi: hemen büyür, süresi dolana kadar yoğun kalır. */
        var curtain = false
        var d2 = 0f
    }
    private val parts = ArrayList<P>()
    val alive get() = parts.size
    private fun rn(a: Float, b: Float) = a + Random.nextFloat() * (b - a)

    fun clear() = parts.clear()

    private fun add(): P {
        val p = P()
        if (parts.size >= MAX_PARTS) parts.removeAt(max(0, parts.indexOfFirst { !it.curtain }))
        parts.add(p)
        return p
    }

    /** El bombası: ateş topu, kıvılcımlar, savrulan parçalar, yerden kalkan toz ve yükselen kara duman. */
    fun explosion(x: Float, y: Float, z: Float, floor: Float) {
        fun dir(p: P, up: Float, sp: Float) {
            val a = rn(0f, 6.283f)
            val e = rn(up, 1f)
            val c = sqrt(max(0f, 1f - e * e))
            p.vx = cos(a) * c * sp; p.vy = e * sp; p.vz = sin(a) * c * sp
        }
        // Yerden dışa yayılan toz halkası
        for (i in 0 until 10) add().let {
            val a = i * 0.6283f + rn(-0.2f, 0.2f)
            val sp = rn(5f, 9f)
            it.x = x + cos(a) * 0.3f; it.y = floor + 0.25f; it.z = z + sin(a) * 0.3f
            it.vx = cos(a) * sp; it.vy = rn(0.2f, 0.9f); it.vz = sin(a) * sp
            it.drag = 4f; it.max = rn(1.1f, 1.9f); it.s0 = 0.45f; it.s1 = rn(1.5f, 2.2f)
            it.tile = i and 1; it.rot = rn(0f, 6.28f); it.spin = rn(-0.5f, 0.5f)
            val k = rn(0.50f, 0.62f); it.r = k; it.g = k * 0.93f; it.b = k * 0.82f; it.a = 0.55f
        }
        // Kara duman sütunu
        for (i in 0 until 10) add().let {
            dir(it, 0.1f, rn(0.8f, 2.6f))
            it.x = x + rn(-0.4f, 0.4f); it.y = floor + rn(0.3f, 1.1f); it.z = z + rn(-0.4f, 0.4f)
            it.vy += rn(0.6f, 1.6f); it.drag = 1.6f; it.grav = -0.55f
            it.wait = rn(0.02f, 0.10f); it.max = rn(1.8f, 3.2f); it.s0 = rn(0.6f, 0.9f); it.s1 = rn(1.9f, 2.9f)
            it.tile = i and 1; it.rot = rn(0f, 6.28f); it.spin = rn(-0.4f, 0.4f)
            val k = rn(0.16f, 0.30f); it.r = k; it.g = k * 0.97f; it.b = k * 0.94f; it.a = 0.88f
        }
        // Ateş topu
        for (i in 0 until 13) add().let {
            dir(it, -0.1f, rn(1.5f, 5.5f))
            it.x = x + rn(-0.15f, 0.15f); it.y = max(floor + 0.3f, y + rn(0f, 0.4f)); it.z = z + rn(-0.15f, 0.15f)
            it.drag = 5f; it.grav = -1.5f; it.max = rn(0.28f, 0.60f); it.s0 = rn(0.5f, 0.8f); it.s1 = rn(1.3f, 2.0f)
            it.tile = FIRE; it.rot = rn(0f, 6.28f); it.spin = rn(-1.5f, 1.5f); it.add = 0.75f
        }
        // Savrulan taş ve toprak
        for (i in 0 until 12) add().let {
            dir(it, 0.35f, rn(4f, 10f))
            it.x = x; it.y = floor + 0.15f; it.z = z
            it.grav = 9.8f; it.drag = 0.4f; it.max = rn(0.7f, 1.3f); it.s0 = rn(0.04f, 0.10f); it.s1 = it.s0
            it.tile = CHUNK; it.rot = rn(0f, 6.28f); it.spin = rn(-9f, 9f)
            val k = rn(0.10f, 0.28f); it.r = k; it.g = k * 0.9f; it.b = k * 0.8f
        }
        // Kıvılcımlar
        for (i in 0 until 26) add().let {
            dir(it, 0.02f, rn(6f, 17f))
            it.x = x; it.y = floor + 0.25f; it.z = z
            it.grav = 9.8f; it.drag = 1.2f; it.max = rn(0.25f, 0.85f); it.s0 = rn(0.018f, 0.034f); it.s1 = 0.008f
            it.tile = GLOW; it.streak = true; it.r = 1f; it.g = 0.72f; it.b = 0.32f; it.a = 1.6f; it.add = 1f
        }
        // İlk parlama
        for (k in 0..1) add().let {
            it.x = x; it.y = y + 0.4f; it.z = z
            it.max = if (k == 0) 0.16f else 0.32f; it.s0 = if (k == 0) 3.6f else 2.2f; it.s1 = 5f
            it.tile = GLOW; it.r = 1f; it.g = 0.86f; it.b = 0.6f; it.a = if (k == 0) 1.3f else 0.55f; it.add = 1f
        }
    }

    /** Patlayan araç: bombanınkinin üstüne büyük benzin alevi, uzun kara duman ve savrulan saclar. */
    fun carBlast(x: Float, y: Float, z: Float, floor: Float) {
        for (i in 0 until 16) add().let {
            val a = rn(0f, 6.283f); val s = rn(0.8f, 4.2f)
            it.x = x + cos(a) * rn(0f, 1.3f); it.y = y + rn(-0.3f, 0.7f); it.z = z + sin(a) * rn(0f, 1.3f)
            it.vx = cos(a) * s; it.vy = rn(1.5f, 6.5f); it.vz = sin(a) * s
            it.drag = 2.6f; it.grav = -2.2f; it.wait = rn(0f, 0.12f); it.max = rn(0.6f, 1.25f); it.s0 = rn(0.8f, 1.2f); it.s1 = rn(2.0f, 3.1f)
            it.tile = FIRE; it.rot = rn(0f, 6.28f); it.spin = rn(-1.2f, 1.2f); it.add = 0.7f
        }
        for (i in 0 until 12) add().let {
            it.x = x + rn(-1f, 1f); it.y = y + rn(0f, 1.2f); it.z = z + rn(-1f, 1f)
            it.vx = rn(-1.4f, 1.4f); it.vy = rn(2.4f, 5.4f); it.vz = rn(-1.4f, 1.4f)
            it.drag = 0.9f; it.grav = -0.4f; it.wait = rn(0.12f, 0.45f); it.max = rn(3f, 5.2f); it.s0 = rn(0.9f, 1.3f); it.s1 = rn(3f, 4.4f)
            it.tile = i and 1; it.rot = rn(0f, 6.28f); it.spin = rn(-0.35f, 0.35f)
            val k = rn(0.07f, 0.15f); it.r = k; it.g = k; it.b = k; it.a = 0.9f
        }
        // Sac ve cam parçaları
        for (i in 0 until 16) add().let {
            val a = rn(0f, 6.283f); val s = rn(3f, 11f)
            it.x = x; it.y = y; it.z = z; it.vx = cos(a) * s; it.vy = rn(4f, 11f); it.vz = sin(a) * s
            it.grav = 9.8f; it.drag = 0.35f; it.max = rn(1.2f, 2.2f); it.s0 = rn(0.07f, 0.20f); it.s1 = it.s0; it.floor = floor
            it.tile = CHUNK; it.rot = rn(0f, 6.28f); it.spin = rn(-11f, 11f)
            val k = rn(0.05f, 0.16f); it.r = k; it.g = k; it.b = k
        }
    }

    /** Tüten ya da yanan araç, her çağrıda birkaç parça. fire: alevin gücü (0 yalnız duman), dark: dumanın karalığı. */
    fun carFire(x: Float, y: Float, z: Float, fire: Float, dark: Float, small: Boolean) {
        val q = if (small) 0.65f else 1f
        if (fire > 0f) for (i in 0..1) add().let {
            it.x = x + rn(-0.22f, 0.22f) * q; it.y = y + rn(-0.05f, 0.15f); it.z = z + rn(-0.22f, 0.22f) * q
            it.vx = rn(-0.2f, 0.4f); it.vy = rn(1.1f, 2.3f) * (0.6f + 0.4f * fire); it.vz = rn(-0.2f, 0.2f)
            it.drag = 0.8f; it.max = rn(0.35f, 0.7f); it.s0 = rn(0.24f, 0.42f) * q * (0.5f + 0.5f * fire); it.s1 = rn(0.10f, 0.45f) * q
            it.tile = FIRE; it.rot = rn(0f, 6.28f); it.spin = rn(-1.6f, 1.6f); it.add = 0.8f
        }
        if (fire <= 0f || Random.nextFloat() < 0.5f) add().let {
            it.x = x + rn(-0.15f, 0.15f); it.y = y + (if (fire > 0f) 0.65f else 0.1f); it.z = z + rn(-0.15f, 0.15f)
            it.vx = rn(0.2f, 0.6f); it.vy = rn(1.0f, 1.9f) + fire * 0.9f; it.vz = rn(-0.2f, 0.2f)
            it.drag = 0.25f; it.max = rn(1.5f, 2.3f) + fire * 0.9f; it.s0 = 0.18f + 0.22f * fire; it.s1 = (rn(0.7f, 1.0f) + fire * 0.9f) * q
            it.tile = Random.nextInt(2); it.rot = rn(0f, 6.28f); it.spin = rn(-0.5f, 0.5f)
            val k = 0.80f - 0.70f * dark; it.r = k; it.g = k; it.b = k * 1.02f; it.a = 0.30f + 0.36f * dark
        }
        if (fire > 0.3f && Random.nextFloat() < 0.18f) add().let {
            it.x = x; it.y = y + 0.4f; it.z = z; it.vx = rn(-0.8f, 1.2f); it.vy = rn(2f, 4.5f); it.vz = rn(-0.8f, 0.8f)
            it.drag = 0.6f; it.grav = 0.5f; it.max = rn(0.6f, 1.2f); it.s0 = 0.014f; it.s1 = 0.005f
            it.tile = GLOW; it.streak = true; it.r = 1f; it.g = 0.55f; it.b = 0.18f; it.a = 1.4f; it.add = 1f
        }
    }

    /** Lastik patlaması: yana püsküren hava ve toz, lastik parçaları. */
    fun tyrePop(x: Float, y: Float, z: Float, nx: Float, nz: Float) {
        for (i in 0 until 7) add().let {
            val s = rn(1.5f, 5f)
            it.x = x + nx * 0.15f; it.y = y; it.z = z + nz * 0.15f
            it.vx = nx * s + rn(-0.8f, 0.8f); it.vy = rn(0.1f, 1.2f); it.vz = nz * s + rn(-0.8f, 0.8f)
            it.drag = 5f; it.max = rn(0.4f, 0.9f); it.s0 = 0.08f; it.s1 = rn(0.35f, 0.6f)
            it.tile = i and 1; it.rot = rn(0f, 6.28f); it.spin = rn(-1f, 1f)
            it.r = 0.70f; it.g = 0.67f; it.b = 0.62f; it.a = 0.45f
        }
        for (i in 0 until 7) add().let {
            it.x = x + nx * 0.12f; it.y = y; it.z = z + nz * 0.12f
            it.vx = nx * rn(1f, 5f) + rn(-1.5f, 1.5f); it.vy = rn(1f, 4f); it.vz = nz * rn(1f, 5f) + rn(-1.5f, 1.5f)
            it.grav = 9.8f; it.drag = 0.5f; it.max = rn(0.5f, 0.9f); it.s0 = rn(0.02f, 0.05f); it.s1 = it.s0
            it.tile = CHUNK; it.rot = rn(0f, 6.28f); it.spin = rn(-10f, 10f); it.r = 0.06f; it.g = 0.06f; it.b = 0.065f
        }
    }

    /** Kamera sisin tam içinde: perde ekranı zaten kapatır, sis parçaları çizilmez. */
    var inSmoke = false

    /** Sis bombası: yerden yükselip birkaç metreyi kaplayan yoğun perde. Az sayıda büyük parça: ekran kartını yormaz. */
    fun smokeCloud(x: Float, y: Float, z: Float, life: Float) {
        for (i in 0 until 11) add().let {
            val up = i in 7..9
            val a = if (up) i * 2.094f + 0.5f else i * 1.0472f
            val d = if (i == 6 || i == 10) 0f else if (up) 1.0f else 1.75f
            it.x = x + cos(a) * d; it.z = z + sin(a) * d
            it.y = y + if (i == 10) 2.5f else if (up) 2.05f else 0.95f + (i and 1) * 0.2f
            it.curtain = true; it.max = life; it.s0 = 0.25f; it.s1 = if (up || i == 10) 1.65f else 1.95f
            it.tile = i and 1; it.rot = i * 1.7f; it.spin = if (i % 2 == 0) 0.10f else -0.08f
            val k = 1.0f + 0.05f * (i % 4); it.r = k; it.g = k * 1.01f; it.b = k * 1.02f; it.a = 0.97f
        }
    }

    /** Yardım sandığının uzaktan görünen kızıl işaret dumanı. */
    fun signal(x: Float, y: Float, z: Float, ground: Boolean) {
        add().let {
            it.x = x + rn(-0.15f, 0.15f); it.y = y + 0.15f; it.z = z + rn(-0.15f, 0.15f)
            it.vx = rn(0.25f, 0.55f); it.vy = if (ground) rn(1.9f, 2.5f) else 0.4f; it.vz = rn(-0.15f, 0.15f)
            it.drag = 0.10f; it.max = if (ground) rn(3.6f, 4.6f) else 2.2f; it.s0 = 0.28f; it.s1 = if (ground) 1.5f else 0.9f
            it.tile = Random.nextInt(2); it.rot = rn(0f, 6.28f); it.spin = rn(-0.4f, 0.4f)
            it.r = 0.95f; it.g = 0.30f; it.b = 0.16f; it.a = 0.62f
        }
    }

    /** Flaş bombası: bembeyaz parlama, birkaç kıvılcım ve ince duman. */
    fun flashPop(x: Float, y: Float, z: Float) {
        for (k in 0..1) add().let {
            it.x = x; it.y = y + 0.2f; it.z = z
            it.max = if (k == 0) 0.14f else 0.30f; it.s0 = if (k == 0) 3.2f else 1.6f; it.s1 = 4.2f
            it.tile = GLOW; it.a = if (k == 0) 1.6f else 0.8f; it.add = 1f
        }
        for (i in 0 until 14) add().let {
            val a = rn(0f, 6.283f); val s = rn(3f, 9f)
            it.x = x; it.y = y + 0.1f; it.z = z
            it.vx = cos(a) * s; it.vy = rn(1f, 6f); it.vz = sin(a) * s
            it.grav = 9.8f; it.drag = 1.5f; it.max = rn(0.2f, 0.5f); it.s0 = 0.022f; it.s1 = 0.006f
            it.tile = GLOW; it.streak = true; it.a = 1.6f; it.add = 1f
        }
        for (i in 0 until 4) add().let {
            it.x = x + rn(-0.2f, 0.2f); it.y = y + 0.2f; it.z = z + rn(-0.2f, 0.2f)
            it.vy = rn(0.3f, 0.8f); it.drag = 1.5f; it.max = rn(1f, 1.8f); it.s0 = 0.3f; it.s1 = 1.1f
            it.tile = i and 1; it.rot = rn(0f, 6.28f); it.r = 0.8f; it.g = 0.8f; it.b = 0.82f; it.a = 0.35f
        }
    }

    /** Atıştan sonra namlunun ucunda dağılan ince duman. */
    fun gunSmoke(x: Float, y: Float, z: Float, dx: Float, dy: Float, dz: Float, k: Float) {
        add().let {
            it.x = x + dx * 0.08f; it.y = y + dy * 0.08f; it.z = z + dz * 0.08f
            val s = rn(0.7f, 1.4f)
            it.vx = dx * s; it.vy = dy * s + 0.25f; it.vz = dz * s
            it.drag = 3.5f; it.grav = -0.3f; it.max = rn(0.35f, 0.65f); it.s0 = 0.05f * k; it.s1 = 0.26f * k
            it.tile = Random.nextInt(2); it.rot = rn(0f, 6.28f); it.spin = rn(-1f, 1f)
            it.r = 0.78f; it.g = 0.78f; it.b = 0.80f; it.a = 0.16f
        }
    }

    /** Merminin değdiği yerden sıçrayanlar: taşta toz ve kırıntı, sacda kıvılcım, tahtada kıymık, camda parıltılı kırık. */
    fun chip(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, kind: Int) {
        val dust = if (kind == 0) 2 else if (kind == 2) 1 else 0
        for (i in 0 until dust) add().let {
            val s = rn(0.5f, 1.3f)
            it.x = x + nx * 0.04f; it.y = y + ny * 0.04f; it.z = z + nz * 0.04f
            it.vx = nx * s + rn(-0.2f, 0.2f); it.vy = ny * s + rn(0f, 0.3f); it.vz = nz * s + rn(-0.2f, 0.2f)
            it.drag = 4f; it.max = rn(0.35f, 0.7f); it.s0 = 0.04f; it.s1 = rn(0.14f, 0.24f)
            it.tile = i and 1; it.rot = rn(0f, 6.28f); it.spin = rn(-1f, 1f)
            it.r = 0.66f; it.g = 0.62f; it.b = 0.55f; it.a = 0.34f
        }
        for (i in 0 until 4) add().let {
            val s = rn(1.2f, 3.4f)
            it.x = x + nx * 0.02f; it.y = y + ny * 0.02f; it.z = z + nz * 0.02f
            it.vx = nx * s + rn(-1.2f, 1.2f); it.vy = ny * s + rn(-0.3f, 1.6f); it.vz = nz * s + rn(-1.2f, 1.2f)
            it.grav = 9.8f; it.drag = 0.8f
            if (kind == 1) {
                it.max = rn(0.10f, 0.26f); it.s0 = rn(0.006f, 0.011f); it.s1 = 0.003f
                it.tile = GLOW; it.streak = true; it.r = 1f; it.g = 0.78f; it.b = 0.40f; it.a = 1.5f; it.add = 1f
            } else {
                it.max = rn(0.30f, 0.55f); it.s0 = rn(0.006f, 0.014f); it.s1 = it.s0
                it.tile = CHUNK; it.rot = rn(0f, 6.28f); it.spin = rn(-9f, 9f)
                if (kind == 3) { it.r = 0.80f; it.g = 0.90f; it.b = 0.95f } else if (kind == 2) { it.r = 0.62f; it.g = 0.45f; it.b = 0.27f } else { it.r = 0.46f; it.g = 0.43f; it.b = 0.38f }
            }
        }
    }

    /** Koşan ayağın kaldırdığı kar ya da kum; kind World.under ile aynı. */
    fun kick(x: Float, y: Float, z: Float, dx: Float, dz: Float, kind: Int) {
        if (kind != 1 && kind != 2) return
        for (i in 0 until 3) add().let {
            it.x = x + rn(-0.08f, 0.08f); it.y = y + 0.05f; it.z = z + rn(-0.08f, 0.08f)
            it.vx = -dx * rn(0.1f, 0.7f) + rn(-0.3f, 0.3f); it.vy = rn(0.3f, 0.9f); it.vz = -dz * rn(0.1f, 0.7f) + rn(-0.3f, 0.3f)
            it.drag = 3.5f; it.grav = 1.6f; it.max = rn(0.35f, 0.65f); it.s0 = 0.05f; it.s1 = rn(0.16f, 0.28f)
            it.tile = i and 1; it.rot = rn(0f, 6.28f); it.spin = rn(-1f, 1f)
            if (kind == 1) { it.r = 0.90f; it.g = 0.93f; it.b = 0.98f; it.a = 0.38f } else { it.r = 0.78f; it.g = 0.64f; it.b = 0.44f; it.a = 0.34f }
        }
    }

    /** Soğukta ağızdan çıkan buhar. */
    fun vapor(x: Float, y: Float, z: Float, dx: Float, dz: Float) {
        for (i in 0 until 2) add().let {
            it.x = x; it.y = y; it.z = z
            it.vx = dx * rn(0.35f, 0.6f); it.vy = rn(0.05f, 0.16f); it.vz = dz * rn(0.35f, 0.6f)
            it.drag = 1.8f; it.max = rn(0.7f, 1.1f); it.s0 = 0.03f; it.s1 = rn(0.14f, 0.22f)
            it.tile = i and 1; it.rot = rn(0f, 6.28f); it.spin = rn(-0.6f, 0.6f)
            it.r = 0.92f; it.g = 0.95f; it.b = 1f; it.a = 0.13f
        }
    }

    /** Vurulan yerde bir an beliren ince kan pusu; merminin gittiği yöne savrulur. */
    fun mist(x: Float, y: Float, z: Float, dx: Float, dy: Float, dz: Float, k: Float) {
        for (i in 0 until 3) add().let {
            val s = rn(0.4f, 2.4f)
            it.x = x + dx * 0.05f; it.y = y; it.z = z + dz * 0.05f
            it.vx = dx * s + rn(-0.35f, 0.35f); it.vy = dy * s + rn(-0.1f, 0.5f); it.vz = dz * s + rn(-0.35f, 0.35f)
            it.drag = 6f; it.grav = 1.2f; it.max = rn(0.18f, 0.38f); it.s0 = 0.035f * k; it.s1 = rn(0.12f, 0.22f) * k
            it.tile = MIST; it.rot = rn(0f, 6.28f); it.spin = rn(-1f, 1f)
            it.r = 0.42f; it.g = 0.02f; it.b = 0.02f; it.a = 0.62f
        }
    }

    /** Yüzeye yapışan kan: (nx,ny,nz) yüzeyin baktığı yön, rot desenin dönüşü. */
    fun stain(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, size: Float, rot: Float, tile: Int, a: Float) {
        // Uzakta yüzeyle titreşmesin diye biraz öne alınır
        val ex = cam[6] - x; val ey = cam[7] - y; val ez = cam[8] - z
        val o = 0.012f + 0.0010f * sqrt(ex * ex + ey * ey + ez * ez)
        val c = cos(rot) * size; val s = sin(rot) * size
        // Yüzeyin iki kenar yönü
        val ax: Float; val ay: Float; val az: Float
        if (abs(ny) > 0.7f) { ax = 1f; ay = 0f; az = 0f } else { ax = nz; ay = 0f; az = -nx }
        val bx = ny * az - nz * ay; val by = nz * ax - nx * az; val bz = nx * ay - ny * ax
        quad(x + nx * o, y + ny * o, z + nz * o, ax * c + bx * s, ay * c + by * s, az * c + bz * s, bx * c - ax * s, by * c - ay * s, bz * c - az * s, tile, 0.27f, 0.012f, 0.012f, a, 0f)
    }

    /** Uçan kan damlası. */
    fun drop(x: Float, y: Float, z: Float, vx: Float, vy: Float, vz: Float, size: Float) {
        val v = sqrt(vx * vx + vy * vy + vz * vz)
        if (v < 0.2f) return
        beam(x, y, z, -vx / v, -vy / v, -vz / v, size * 2f + v * 0.014f, size, DROP, 0.34f, 0.014f, 0.014f, 0.95f, 0f)
    }

    fun update(dt: Float) {
        val it = parts.iterator()
        while (it.hasNext()) {
            val p = it.next()
            if (p.wait > 0f) { p.wait -= dt; continue }
            p.life += dt
            if (p.life >= p.max) { it.remove(); continue }
            val k = max(0f, 1f - p.drag * dt)
            p.vx *= k; p.vz *= k
            p.vy = p.vy * k - p.grav * dt
            p.x += p.vx * dt; p.y += p.vy * dt; p.z += p.vz * dt
            p.rot += p.spin * dt
        }
    }

    // ---------------- Dörtgen yazma ----------------

    val out = FloatArray(MAX_QUADS * 60)
    var n = 0
        private set
    private val cam = FloatArray(9) // sağ, yukarı, göz

    fun begin(rx: Float, ry: Float, rz: Float, ux: Float, uy: Float, uz: Float, ex: Float, ey: Float, ez: Float) {
        n = 0
        cam[0] = rx; cam[1] = ry; cam[2] = rz; cam[3] = ux; cam[4] = uy; cam[5] = uz; cam[6] = ex; cam[7] = ey; cam[8] = ez
    }

    private fun vert(x: Float, y: Float, z: Float, u: Float, v: Float, r: Float, g: Float, b: Float, a: Float, add: Float) {
        out[n] = x; out[n + 1] = y; out[n + 2] = z; out[n + 3] = u; out[n + 4] = v
        out[n + 5] = r; out[n + 6] = g; out[n + 7] = b; out[n + 8] = a; out[n + 9] = add
        n += 10
    }

    /** Merkez (x,y,z), yarım kenar vektörleri a ve b. */
    private fun quad(x: Float, y: Float, z: Float, ax: Float, ay: Float, az: Float, bx: Float, by: Float, bz: Float,
                     tile: Int, r: Float, g: Float, b: Float, a: Float, add: Float) {
        if (n + 60 > out.size) return
        val u0 = (tile and 3) * 0.25f + 0.002f
        val u1 = u0 + 0.246f
        val v0 = (tile shr 2) * 0.25f + 0.002f
        val v1 = v0 + 0.246f
        for (k in 0 until 6) {
            val i = if (k == 0 || k == 3 || k == 5) -1f else 1f   // sol/sağ
            val j = if (k == 0 || k == 1 || k == 3) -1f else 1f   // alt/üst
            vert(x + ax * i + bx * j, y + ay * i + by * j, z + az * i + bz * j, if (i < 0f) u0 else u1, if (j < 0f) v1 else v0, r, g, b, a, add)
        }
    }

    /** Kameraya bakan kare; size yarım kenar. */
    fun board(x: Float, y: Float, z: Float, size: Float, rot: Float, tile: Int, r: Float, g: Float, b: Float, a: Float, add: Float) {
        val c = cos(rot) * size
        val s = sin(rot) * size
        quad(x, y, z, cam[0] * c + cam[3] * s, cam[1] * c + cam[4] * s, cam[2] * c + cam[5] * s,
            cam[3] * c - cam[0] * s, cam[4] * c - cam[1] * s, cam[5] * c - cam[2] * s, tile, r, g, b, a, add)
    }

    /** (x,y,z)'den d yönünde uzanan, kameraya dönük şerit. */
    fun beam(x: Float, y: Float, z: Float, dx: Float, dy: Float, dz: Float, len: Float, half: Float, tile: Int, r: Float, g: Float, b: Float, a: Float, add: Float) {
        val ex = cam[6] - x
        val ey = cam[7] - y
        val ez = cam[8] - z
        var sx = dy * ez - dz * ey
        var sy = dz * ex - dx * ez
        var sz = dx * ey - dy * ex
        val l = sqrt(sx * sx + sy * sy + sz * sz)
        if (l < 1e-5f) return
        sx *= half / l; sy *= half / l; sz *= half / l
        val h = len * 0.5f
        quad(x + dx * h, y + dy * h, z + dz * h, dx * h, dy * h, dz * h, sx, sy, sz, tile, r, g, b, a, add)
    }

    /** Yere yatık kare (iniş işareti). */
    fun flat(x: Float, y: Float, z: Float, size: Float, tile: Int, r: Float, g: Float, b: Float, a: Float, add: Float) =
        quad(x, y, z, size, 0f, 0f, 0f, 0f, size, tile, r, g, b, a, add)

    private fun before(a: P, b: P): Boolean {
        val ga = a.add > 0f
        val gb = b.add > 0f
        return if (ga != gb) !ga else a.d2 > b.d2
    }

    /** Yaşayan parçacıkları uzaktan yakına yazar. */
    fun writeParts() {
        for (p in parts) {
            val dx = p.x - cam[6]
            val dy = p.y - cam[7]
            val dz = p.z - cam[8]
            p.d2 = dx * dx + dy * dy + dz * dz
        }
        // Önce duman ve parçalar, sonra ateş ve parıltı (ışık dumanın önünde görünür)
        // Liste kareden kareye hemen hemen sıralı kalır: yerinde ekleme sıralaması çöp üretmez
        for (i in 1 until parts.size) {
            val p = parts[i]
            var j = i - 1
            while (j >= 0 && before(p, parts[j])) { parts[j + 1] = parts[j]; j-- }
            parts[j + 1] = p
        }
        for (i in parts.indices) {
            val p = parts[i]
            if (p.wait > 0f) continue
            if (p.curtain) {
                if (inSmoke) continue
                val g = min(1f, p.life / 0.9f).let { it * (2f - it) }
                val left = p.max - p.life
                // Çok yakındaki parça ekranı kaplamadan söner; içerideyken ekran perdesi devreye girer
                val near = ((sqrt(p.d2) - 0.5f) / 1.1f).coerceIn(0f, 1f)
                val ca = p.a * min(1f, p.life * 4f) * min(1f, left / 2.5f) * near
                if (ca > 0.01f) board(p.x, p.y, p.z, p.s0 + (p.s1 - p.s0) * g, p.rot, p.tile, p.r, p.g, p.b, ca, 0f)
                continue
            }
            val t = p.life / p.max
            val e = 1f - (1f - t) * (1f - t)
            val s = p.s0 + (p.s1 - p.s0) * e
            // Belirme ve sönme; kamera içine girince ekranı kaplamasın
            var a = p.a * min(1f, t * 12f + 0.35f) * min(1f, (1f - t) * (if (p.tile == CHUNK) 8f else 1.7f))
            if (p.tile != CHUNK && p.tile != MIST && !p.streak) a *= ((sqrt(p.d2) - 0.3f) / (if (p.s1 > 1f) 1.8f else 0.9f)).coerceIn(if (p.s1 < 0.5f) 1f else 0f, 1f)
            if (a <= 0.004f) continue
            if (p.streak) {
                val v = sqrt(p.vx * p.vx + p.vy * p.vy + p.vz * p.vz)
                if (v < 0.1f || p.y < p.floor) continue
                beam(p.x, p.y, p.z, -p.vx / v, -p.vy / v, -p.vz / v, min(0.9f, v * 0.045f) + 0.03f, s, p.tile, p.r, p.g, p.b, min(1.5f, a), p.add)
            } else if (p.tile == FIRE) {
                // Soğudukça sarıdan kızıla döner
                board(p.x, p.y, p.z, s, p.rot, FIRE, 1.15f - 0.35f * t, 1.1f - 0.75f * t, 1f - 0.9f * t, min(1f, a), p.add * (1f - 0.5f * t))
            } else board(p.x, p.y, p.z, s, p.rot, p.tile, p.r, p.g, p.b, a, p.add)
        }
    }

    /** Namlu ateşi: k 1→0 söner. dir namlunun yönü, size silahın gücü. */
    fun muzzle(x: Float, y: Float, z: Float, dx: Float, dy: Float, dz: Float, size: Float, rot: Float, k: Float) {
        val s = size * (0.75f + 0.25f * k)
        val a = min(1f, k * 1.6f)
        board(x + dx * s * 0.25f, y + dy * s * 0.25f, z + dz * s * 0.25f, s * 1.9f, rot, GLOW, 1f, 0.62f, 0.25f, 0.30f * a, 1f)
        board(x + dx * s * 0.15f, y + dy * s * 0.15f, z + dz * s * 0.15f, s * (0.85f + 0.3f * abs(sin(rot * 7f))), rot, STAR, 1f, 0.95f, 0.85f, a, 0.9f)
        beam(x, y, z, dx, dy, dz, s * 2.3f, s * 0.42f, SIDE, 1f, 0.95f, 0.85f, a, 0.8f)
        board(x + dx * s * 0.1f, y + dy * s * 0.1f, z + dz * s * 0.1f, s * 0.34f, 0f, GLOW, 1f, 0.97f, 0.85f, a, 1f)
    }

    /** Bombanın izleyeceği yol: noktalı çizgi ve düşeceği yerde halka. danger 0→1 kızarır. */
    fun path(p: FloatArray, cnt: Int, danger: Float, clock: Float) {
        if (cnt < 2) return
        val r = 1f
        val g = 0.92f - 0.62f * danger
        val b = 0.55f - 0.40f * danger
        val gap = 0.42f
        // Noktalar atış yönünde akar
        var need = 1.0f + gap * (clock * 2.2f % 1f)
        var run = 0f
        var total = 0f
        for (i in 1 until cnt) {
            val ax = p[i * 3 - 3]
            val ay = p[i * 3 - 2]
            val az = p[i * 3 - 1]
            val dx = p[i * 3] - ax
            val dy = p[i * 3 + 1] - ay
            val dz = p[i * 3 + 2] - az
            val l = sqrt(dx * dx + dy * dy + dz * dz)
            while (l > 1e-5f && need <= run + l) {
                val k = (need - run) / l
                val x = ax + dx * k
                val y = ay + dy * k
                val z = az + dz * k
                val d = sqrt((x - cam[6]) * (x - cam[6]) + (y - cam[7]) * (y - cam[7]) + (z - cam[8]) * (z - cam[8]))
                total += gap
                board(x, y, z, 0.030f + 0.0075f * d, 0f, GLOW, r, g, b, 0.95f, 0.35f)
                need += gap
            }
            run += l
        }
        val e = cnt * 3 - 3
        // İniş yeri: uzakta da seçilsin diye mesafeyle büyür
        val ex = p[e] - cam[6]
        val ey = p[e + 1] - cam[7]
        val ez = p[e + 2] - cam[8]
        val d = sqrt(ex * ex + ey * ey + ez * ez)
        flat(p[e], p[e + 1] - 0.02f, p[e + 2], 0.5f + 0.035f * d, RING, r, g, b, 1f, 0.2f)
        board(p[e], p[e + 1] + 0.05f, p[e + 2], 0.12f + 0.012f * d, 0f, GLOW, r, g, b, 1f, 0.4f)
    }
}
