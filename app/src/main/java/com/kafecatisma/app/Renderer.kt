package com.kafecatisma.app

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * OpenGL ES 2.0 ile çizim. Harita tek bir köşe tamponunda; bot, eldeki silah, mermi izleri ve
 * duvardaki delikler birim küpün ölçeklenip döndürülmesiyle çizilir.
 */
class Renderer(private val game: Game) : GLSurfaceView.Renderer {

    private val VS = """
        uniform mat4 uMVP;
        uniform mat4 uModel;
        uniform float uMat;
        attribute vec3 aPos;
        attribute vec3 aNrm;
        attribute vec3 aCol;
        attribute float aMat;
        varying vec3 vW;
        varying vec3 vN;
        varying vec3 vC;
        varying float vM;
        void main() {
            vec4 w = uModel * vec4(aPos, 1.0);
            vW = w.xyz;
            vN = normalize((uModel * vec4(aNrm, 0.0)).xyz);
            vC = aCol;
            vM = aMat < -0.5 ? uMat : aMat;
            gl_Position = uMVP * vec4(aPos, 1.0);
        }
    """

    private val FS = """
        #ifdef GL_FRAGMENT_PRECISION_HIGH
        precision highp float;
        #else
        precision mediump float;
        #endif
        uniform vec4 uTint;
        uniform vec3 uCam;
        uniform vec3 uL[8];
        varying vec3 vW;
        varying vec3 vN;
        varying vec3 vC;
        varying float vM;
        float hash(vec2 p) { return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453); }
        float hash3(vec3 p) { return fract(sin(dot(p, vec3(127.1, 311.7, 74.7))) * 43758.5453); }
        void main() {
            vec3 base = vC * uTint.rgb;
            vec3 n = normalize(vN);
            float m = floor(vM + 0.5);
            float spec = 0.0;
            if (m == 4.0) {
                // Ekran: kendi ışığı, üstünde pencere ve satır deseni
                vec3 q = floor(vW * 9.0);
                float blk = 0.75 + 0.35 * hash3(q);
                float scan = 0.92 + 0.08 * sin(vW.y * 260.0);
                gl_FragColor = vec4(base * blk * scan * 1.25, 1.0);
                return;
            }
            if (m == 7.0) { gl_FragColor = vec4(base * 1.15, 1.0); return; }
            if (m == 10.0) { gl_FragColor = vec4(base, 1.0); return; }
            if (m == 1.0) {
                vec2 uv = vW.xz / 0.6;
                vec2 f = fract(uv);
                float grout = step(0.035, min(f.x, f.y));
                base *= mix(0.55, 0.9 + 0.12 * hash(floor(uv)), grout);
                spec = 0.25 * grout;
            } else if (m == 2.0) {
                base *= 0.94 + 0.06 * hash(floor(vW.xy * 30.0) + floor(vW.zy * 30.0));
                if (vW.y < 0.12) base = vec3(0.25, 0.24, 0.23);
                else if (vW.y > 1.0 && vW.y < 1.04) base *= 0.8;
            } else if (m == 3.0) {
                float g = sin((vW.x + vW.z) * 34.0 + 3.0 * sin(vW.y * 9.0 + vW.x * 3.0));
                base *= 0.88 + 0.12 * g;
                spec = 0.15;
            } else if (m == 5.0) {
                base *= 0.8 + 0.3 * hash(floor(vW.xz * 45.0));
            } else if (m == 6.0) {
                vec2 f = fract(vW.xz / 0.6);
                base *= mix(0.7, 1.0, step(0.03, min(f.x, f.y)));
            } else if (m == 8.0) {
                spec = 0.9;
            } else if (m == 9.0) {
                spec = 0.6;
            }
            // Işık: ortam + tavan lambaları + yukarıdan gelen yumuşak ışık
            vec3 V = normalize(uCam - vW);
            float lit = 0.3 + 0.14 * (n.y * 0.5 + 0.5);
            float sp = 0.0;
            for (int i = 0; i < 8; i++) {
                vec3 L = uL[i] - vW;
                float d2 = dot(L, L);
                vec3 l = L * inversesqrt(d2);
                float att = 1.0 / (1.0 + 0.09 * d2);
                lit += max(dot(n, l), 0.0) * att * 1.5;
                vec3 h = normalize(l + V);
                sp += pow(max(dot(n, h), 0.0), 40.0) * att;
            }
            vec3 col = base * lit + vec3(1.0, 0.97, 0.9) * sp * spec;
            float fog = smoothstep(14.0, 40.0, length(uCam - vW));
            col = mix(col, vec3(0.08, 0.08, 0.1), fog);
            gl_FragColor = vec4(col, 1.0);
        }
    """

    private var prog = 0
    private var aPos = 0
    private var aNrm = 0
    private var aCol = 0
    private var aMat = 0
    private var uMVP = 0
    private var uModel = 0
    private var uMatU = 0
    private var uTint = 0
    private var uCam = 0
    private var uL = 0
    private var worldVbo = 0
    private var worldCount = 0
    private var cubeVbo = 0

    private val proj = FloatArray(16)
    private val projVm = FloatArray(16)
    private val view = FloatArray(16)
    private val vp = FloatArray(16)
    private val camWorld = FloatArray(16)
    private val model = FloatArray(16)
    private val mvp = FloatArray(16)
    private val identity = FloatArray(16).also { Matrix.setIdentityM(it, 0) }
    private val stack = Array(8) { FloatArray(16) }
    private var sp = 0
    private val tmp = FloatArray(16)
    private val lightArr = FloatArray(24)
    private var aspect = 1f
    private var lastNanos = 0L

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.05f, 0.05f, 0.07f, 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        prog = link(VS, FS)
        aPos = GLES20.glGetAttribLocation(prog, "aPos")
        aNrm = GLES20.glGetAttribLocation(prog, "aNrm")
        aCol = GLES20.glGetAttribLocation(prog, "aCol")
        aMat = GLES20.glGetAttribLocation(prog, "aMat")
        uMVP = GLES20.glGetUniformLocation(prog, "uMVP")
        uModel = GLES20.glGetUniformLocation(prog, "uModel")
        uMatU = GLES20.glGetUniformLocation(prog, "uMat")
        uTint = GLES20.glGetUniformLocation(prog, "uTint")
        uCam = GLES20.glGetUniformLocation(prog, "uCam")
        uL = GLES20.glGetUniformLocation(prog, "uL")

        val world = game.world
        val data = MeshBuilder()
        for (b in world.boxes) data.box(b.x0, b.y0, b.z0, b.x1, b.y1, b.z1, b.color, b.mat)
        worldCount = data.count
        worldVbo = upload(data.buffer())
        val cube = MeshBuilder()
        cube.box(-0.5f, -0.5f, -0.5f, 0.5f, 0.5f, 0.5f, 0xFFFFFF, -1f)
        cubeVbo = upload(cube.buffer())
        for (i in 0 until min(8, world.lights.size)) {
            lightArr[i * 3] = world.lights[i][0]
            lightArr[i * 3 + 1] = world.lights[i][1]
            lightArr[i * 3 + 2] = world.lights[i][2]
        }
        lastNanos = 0L
    }

    override fun onSurfaceChanged(gl: GL10?, w: Int, h: Int) {
        GLES20.glViewport(0, 0, w, h)
        aspect = w.toFloat() / max(1, h)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = if (lastNanos == 0L) 0f else ((now - lastNanos) / 1e9f)
        lastNanos = now
        synchronized(game) { game.update(dt) }

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        GLES20.glUseProgram(prog)
        GLES20.glUniform3fv(uL, 8, lightArr, 0)

        val p = game.player
        val w = p.weapon
        val fov = if (game.aiming) w.zoomFov else 72f
        Matrix.perspectiveM(proj, 0, fov / aspect.coerceAtLeast(1f) * 1.25f, aspect, 0.05f, 80f)
        Matrix.perspectiveM(projVm, 0, 52f, aspect, 0.01f, 10f)

        // Kamera: ölünce yere çöker
        var eyeY = p.eyeY
        if (!p.alive) eyeY = p.y + 0.35f + (1f - p.deadT) * (p.height - 0.5f)
        if (game.phase != Game.MENU && p.alive && p.onGround) eyeY += sin(game.bob * 2f) * 0.025f * min(1f, p.speedNow / 3f)
        val cp = cos(p.pitch)
        val fx = sin(p.yaw) * cp
        val fy = sin(p.pitch)
        val fz = -cos(p.yaw) * cp
        Matrix.setLookAtM(view, 0, p.x, eyeY, p.z, p.x + fx, eyeY + fy, p.z + fz, 0f, 1f, 0f)
        Matrix.multiplyMM(vp, 0, proj, 0, view, 0)
        GLES20.glUniform3f(uCam, p.x, eyeY, p.z)

        // Harita
        bindVbo(worldVbo)
        setModel(identity, vp)
        GLES20.glUniform4f(uTint, 1f, 1f, 1f, 1f)
        GLES20.glUniform1f(uMatU, 0f)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, worldCount)

        bindVbo(cubeVbo)
        if (game.phase != Game.MENU) {
            drawFighter(game.bot)
            drawImpacts()
            drawTracers()
        }

        // Eldeki silah: kendi derinliğiyle, duvara girmesin
        if (game.phase != Game.MENU && p.alive && !(game.aiming && w.scope)) {
            GLES20.glClear(GLES20.GL_DEPTH_BUFFER_BIT)
            Matrix.invertM(camWorld, 0, view, 0)
            drawViewModel(w)
        }
    }

    // ---------------- Yardımcılar ----------------

    private fun bindVbo(vbo: Int) {
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo)
        val stride = 10 * 4
        GLES20.glEnableVertexAttribArray(aPos)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, stride, 0)
        GLES20.glEnableVertexAttribArray(aNrm)
        GLES20.glVertexAttribPointer(aNrm, 3, GLES20.GL_FLOAT, false, stride, 12)
        GLES20.glEnableVertexAttribArray(aCol)
        GLES20.glVertexAttribPointer(aCol, 3, GLES20.GL_FLOAT, false, stride, 24)
        GLES20.glEnableVertexAttribArray(aMat)
        GLES20.glVertexAttribPointer(aMat, 1, GLES20.GL_FLOAT, false, stride, 36)
    }

    private fun setModel(m: FloatArray, viewProj: FloatArray) {
        Matrix.multiplyMM(mvp, 0, viewProj, 0, m, 0)
        GLES20.glUniformMatrix4fv(uMVP, 1, false, mvp, 0)
        GLES20.glUniformMatrix4fv(uModel, 1, false, m, 0)
    }

    private fun push() {
        System.arraycopy(model, 0, stack[sp], 0, 16)
        sp++
    }

    private fun pop() {
        sp--
        System.arraycopy(stack[sp], 0, model, 0, 16)
    }

    /** Geçerli model matrisinde (cx,cy,cz) merkezli, (sx,sy,sz) boyutlu bir kutu çizer. */
    private fun part(cx: Float, cy: Float, cz: Float, sx: Float, sy: Float, sz: Float, color: Int, mat: Float = 0f, viewProj: FloatArray = vp) {
        System.arraycopy(model, 0, tmp, 0, 16)
        Matrix.translateM(tmp, 0, cx, cy, cz)
        Matrix.scaleM(tmp, 0, sx, sy, sz)
        setModel(tmp, viewProj)
        GLES20.glUniform4f(uTint, ((color shr 16) and 255) / 255f, ((color shr 8) and 255) / 255f, (color and 255) / 255f, 1f)
        GLES20.glUniform1f(uMatU, mat)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 36)
    }

    private fun rgb(r: Int, g: Int, b: Int) = (r shl 16) or (g shl 8) or b

    // ---------------- Rakip ----------------

    /** Kutulardan insan: bacaklar yürürken sallanır, ölünce yere devrilir. */
    private fun drawFighter(f: Fighter) {
        val h = f.height
        val k = h / 1.78f
        Matrix.setIdentityM(model, 0)
        Matrix.translateM(model, 0, f.x, f.y, f.z)
        Matrix.rotateM(model, 0, -Math.toDegrees(f.yaw.toDouble()).toFloat(), 0f, 1f, 0f)
        if (!f.alive) Matrix.rotateM(model, 0, -88f * smooth(f.deadT), 1f, 0f, 0f)

        val jacket = rgb(70, 78, 52)
        val pants = rgb(38, 40, 44)
        val boots = rgb(70, 55, 40)
        val skin = rgb(196, 150, 112)
        val mask = rgb(30, 30, 32)
        val swing = if (f.alive) sin(f.walkPhase) * min(1f, f.speedNow / 3f) * 32f else 0f
        val legH = 0.86f * k
        // Bacaklar (kalçadan döner)
        for (side in intArrayOf(-1, 1)) {
            push()
            Matrix.translateM(model, 0, side * 0.11f, legH, 0f)
            Matrix.rotateM(model, 0, swing * side, 1f, 0f, 0f)
            if (f.crouch > 0.01f) Matrix.rotateM(model, 0, -40f * f.crouch, 1f, 0f, 0f)
            part(0f, -legH * 0.5f, 0f, 0.15f, legH, 0.17f, pants)
            part(0f, -legH + 0.05f, -0.04f, 0.15f, 0.1f, 0.26f, boots)
            pop()
        }
        // Gövde
        val torsoH = 0.62f
        val ty = legH + torsoH * 0.5f
        part(0f, legH + 0.04f, 0f, 0.36f, 0.12f, 0.2f, rgb(25, 25, 28)) // kemer
        part(0f, ty, 0f, 0.44f, torsoH, 0.25f, jacket)
        part(0f, ty + 0.04f, -0.13f, 0.36f, 0.38f, 0.04f, rgb(52, 58, 40)) // yelek cepleri
        part(0.235f, ty + 0.12f, 0f, 0.02f, 0.1f, 0.12f, rgb(200, 40, 40)) // kol bandı
        // Kafa
        val hy = legH + torsoH + 0.16f
        part(0f, legH + torsoH + 0.03f, 0f, 0.13f, 0.08f, 0.13f, skin)
        part(0f, hy, 0f, 0.22f, 0.25f, 0.24f, mask)
        part(0f, hy + 0.02f, -0.122f, 0.15f, 0.06f, 0.01f, skin) // göz aralığı
        part(-0.04f, hy + 0.02f, -0.128f, 0.03f, 0.02f, 0.01f, rgb(20, 20, 20))
        part(0.04f, hy + 0.02f, -0.128f, 0.03f, 0.02f, 0.01f, rgb(20, 20, 20))
        // Kollar ve silah: omuzdan ileri uzanır
        val shY = legH + torsoH - 0.08f
        push()
        Matrix.translateM(model, 0, 0f, shY - 0.12f, 0f)
        part(0.2f, 0f, -0.2f, 0.11f, 0.11f, 0.42f, jacket)       // sağ kol
        part(-0.12f, -0.02f, -0.3f, 0.11f, 0.11f, 0.42f, jacket)  // sol kol
        part(0.08f, -0.02f, -0.46f, 0.09f, 0.09f, 0.09f, skin)
        val gl = if (f.weapon.slot == 0) 0.3f else 0.7f
        part(0.08f, 0.04f, -0.25f - gl * 0.5f, 0.07f, 0.1f, gl, rgb(30, 30, 32), 9f)
        if (f.flash > 0f) part(0.08f, 0.05f, -0.3f - gl, 0.16f, 0.16f, 0.2f, rgb(255, 210, 120), 10f)
        pop()
    }

    private fun smooth(t: Float) = t * t * (3f - 2f * t)

    // ---------------- Efektler ----------------

    private fun drawImpacts() {
        for (i in game.impacts) {
            Matrix.setIdentityM(model, 0)
            Matrix.translateM(model, 0, i.x + i.nx * 0.004f, i.y + i.ny * 0.004f, i.z + i.nz * 0.004f)
            val sx = if (abs(i.nx) > 0.5f) 0.006f else 0.07f
            val sy = if (abs(i.ny) > 0.5f) 0.006f else 0.07f
            val sz = if (abs(i.nz) > 0.5f) 0.006f else 0.07f
            part(0f, 0f, 0f, sx, sy, sz, rgb(18, 16, 14), 10f)
        }
    }

    private fun drawTracers() {
        for (t in game.tracers) {
            val dx = t.x1 - t.x0
            val dy = t.y1 - t.y0
            val dz = t.z1 - t.z0
            val len = sqrt(dx * dx + dy * dy + dz * dz)
            if (len < 0.5f) continue
            Matrix.setIdentityM(model, 0)
            Matrix.translateM(model, 0, (t.x0 + t.x1) / 2f, (t.y0 + t.y1) / 2f, (t.z0 + t.z1) / 2f)
            Matrix.rotateM(model, 0, Math.toDegrees(atan2(dx, dz).toDouble()).toFloat(), 0f, 1f, 0f)
            Matrix.rotateM(model, 0, -Math.toDegrees(atan2(dy, sqrt(dx * dx + dz * dz)).toDouble()).toFloat(), 1f, 0f, 0f)
            part(0f, 0f, 0f, 0.012f, 0.012f, len * 0.8f, rgb(255, 225, 150), 10f)
        }
    }

    // ---------------- Eldeki silah ----------------

    private fun drawViewModel(w: Weapon) {
        val p = game.player
        val reload = if (p.reloadT > 0f) {
            val f = 1f - p.reloadT / w.reload
            sin(f * Math.PI.toFloat()).coerceAtLeast(0f)
        } else 0f
        val swapDip = (p.cooldown - w.interval).coerceAtLeast(0f) * 2f
        val mv = min(1f, p.speedNow / 3.5f)
        val bobX = sin(game.bob) * 0.012f * mv
        val bobY = abs(cos(game.bob)) * 0.012f * mv
        val ads = game.aiming
        val kick = game.gunKick

        Matrix.setIdentityM(model, 0)
        System.arraycopy(camWorld, 0, model, 0, 16)
        val vpVm = FloatArray(16)
        Matrix.multiplyMM(vpVm, 0, projVm, 0, view, 0)
        val gx = if (ads) 0f else 0.15f
        val gy = if (ads) -0.105f else -0.16f
        Matrix.translateM(model, 0, gx + bobX, gy - bobY - reload * 0.12f - swapDip * 0.3f, -0.36f + kick * 0.05f)
        Matrix.rotateM(model, 0, kick * 6f + reload * -25f, 1f, 0f, 0f)
        Matrix.rotateM(model, 0, reload * 30f, 0f, 0f, 1f)
        if (!ads) Matrix.rotateM(model, 0, 3f, 0f, 1f, 0f)

        val dark = rgb(32, 32, 35)
        val mid = rgb(58, 58, 62)
        val skin = rgb(205, 160, 125)
        val glove = rgb(40, 38, 36)
        val sleeve = rgb(60, 70, 90)
        val vv = vpVm
        when (w.id) {
            0 -> { // tabanca
                part(0f, 0.02f, -0.05f, 0.032f, 0.04f, 0.19f, dark, 9f, vv)
                part(0f, -0.04f, 0.02f, 0.03f, 0.1f, 0.045f, mid, 0f, vv)
                part(0f, -0.045f, 0.03f, 0.05f, 0.06f, 0.06f, glove, 0f, vv)
            }
            1 -> { // hafif makineli
                part(0f, 0.01f, -0.06f, 0.045f, 0.06f, 0.3f, dark, 9f, vv)
                part(0f, 0.015f, -0.26f, 0.02f, 0.02f, 0.12f, mid, 9f, vv)
                part(0f, -0.07f, -0.04f, 0.03f, 0.13f, 0.04f, mid, 9f, vv)
                part(0f, -0.04f, 0.07f, 0.03f, 0.08f, 0.04f, dark, 0f, vv)
                part(0f, 0f, 0.15f, 0.03f, 0.04f, 0.14f, mid, 0f, vv)
            }
            2 -> { // piyade tüfeği
                part(0f, 0.01f, -0.1f, 0.05f, 0.065f, 0.42f, rgb(45, 48, 40), 9f, vv)
                part(0f, 0.012f, -0.38f, 0.022f, 0.022f, 0.18f, dark, 9f, vv)
                part(0f, 0.055f, -0.05f, 0.03f, 0.03f, 0.14f, dark, 9f, vv)
                part(0f, -0.08f, -0.08f, 0.035f, 0.13f, 0.06f, dark, 9f, vv)
                part(0f, -0.05f, 0.06f, 0.03f, 0.09f, 0.04f, dark, 0f, vv)
                part(0f, -0.01f, 0.17f, 0.04f, 0.07f, 0.16f, rgb(45, 48, 40), 0f, vv)
            }
            3 -> { // pompalı
                part(0f, 0.015f, -0.15f, 0.04f, 0.04f, 0.55f, dark, 9f, vv)
                part(0f, -0.03f, -0.2f, 0.035f, 0.035f, 0.42f, mid, 9f, vv)
                part(0f, -0.032f, -0.25f + kick * 0.04f, 0.055f, 0.055f, 0.16f, rgb(95, 65, 40), 3f, vv)
                part(0f, -0.01f, 0.08f, 0.045f, 0.07f, 0.14f, dark, 9f, vv)
                part(0f, -0.04f, 0.2f, 0.04f, 0.08f, 0.16f, rgb(95, 65, 40), 3f, vv)
            }
            else -> { // keskin nişancı
                part(0f, 0.01f, -0.18f, 0.045f, 0.06f, 0.62f, rgb(52, 60, 45), 0f, vv)
                part(0f, 0.015f, -0.55f, 0.025f, 0.025f, 0.2f, dark, 9f, vv)
                part(0f, 0.085f, -0.06f, 0.05f, 0.05f, 0.3f, dark, 9f, vv)
                part(0f, 0.085f, -0.21f, 0.065f, 0.065f, 0.04f, dark, 9f, vv)
                part(0f, -0.02f, 0.18f, 0.045f, 0.09f, 0.2f, rgb(52, 60, 45), 0f, vv)
            }
        }
        // Eller ve kollar
        part(0.01f, -0.06f, 0.06f, 0.06f, 0.06f, 0.07f, glove, 0f, vv)
        part(0.04f, -0.1f, 0.2f, 0.075f, 0.075f, 0.26f, sleeve, 0f, vv)
        if (w.id != 0) {
            val fz = when (w.id) { 1 -> -0.2f; 2 -> -0.26f; 3 -> -0.25f + kick * 0.04f; else -> -0.3f }
            part(-0.02f, -0.035f, fz, 0.06f, 0.05f, 0.08f, glove, 0f, vv)
            part(-0.1f, -0.1f, fz + 0.14f, 0.075f, 0.075f, 0.3f, sleeve, 0f, vv)
        } else {
            part(-0.03f, -0.05f, 0.03f, 0.05f, 0.06f, 0.06f, skin, 0f, vv)
            part(-0.09f, -0.1f, 0.17f, 0.075f, 0.075f, 0.26f, sleeve, 0f, vv)
        }
        if (p.flash > 0f) {
            val mz = when (w.id) { 0 -> -0.16f; 1 -> -0.34f; 2 -> -0.5f; 3 -> -0.45f; else -> -0.68f }
            part(0f, 0.015f, mz, 0.09f, 0.09f, 0.1f, rgb(255, 220, 140), 10f, vv)
            part(0f, 0.015f, mz - 0.04f, 0.05f, 0.05f, 0.12f, rgb(255, 250, 220), 10f, vv)
        }
    }

    // ---------------- GL kurulum ----------------

    private fun upload(buf: FloatBuffer): Int {
        val ids = IntArray(1)
        GLES20.glGenBuffers(1, ids, 0)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, ids[0])
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, buf.capacity() * 4, buf, GLES20.GL_STATIC_DRAW)
        return ids[0]
    }

    private fun compile(type: Int, src: String): Int {
        val s = GLES20.glCreateShader(type)
        GLES20.glShaderSource(s, src)
        GLES20.glCompileShader(s)
        val ok = IntArray(1)
        GLES20.glGetShaderiv(s, GLES20.GL_COMPILE_STATUS, ok, 0)
        if (ok[0] == 0) throw RuntimeException("Gölgelendirici hatası: " + GLES20.glGetShaderInfoLog(s))
        return s
    }

    private fun link(vs: String, fs: String): Int {
        val p = GLES20.glCreateProgram()
        GLES20.glAttachShader(p, compile(GLES20.GL_VERTEX_SHADER, vs))
        GLES20.glAttachShader(p, compile(GLES20.GL_FRAGMENT_SHADER, fs))
        GLES20.glLinkProgram(p)
        val ok = IntArray(1)
        GLES20.glGetProgramiv(p, GLES20.GL_LINK_STATUS, ok, 0)
        if (ok[0] == 0) throw RuntimeException("Program hatası: " + GLES20.glGetProgramInfoLog(p))
        return p
    }
}

/** Kutulardan köşe listesi üretir: konum, normal, renk, malzeme (10 sayı). */
class MeshBuilder {
    private var data = FloatArray(36 * 10 * 64)
    private var n = 0
    val count get() = n / 10

    private fun v(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, r: Float, g: Float, b: Float, m: Float) {
        if (n + 10 > data.size) data = data.copyOf(data.size * 2)
        data[n++] = x; data[n++] = y; data[n++] = z
        data[n++] = nx; data[n++] = ny; data[n++] = nz
        data[n++] = r; data[n++] = g; data[n++] = b
        data[n++] = m
    }

    private fun quad(
        ax: Float, ay: Float, az: Float, bx: Float, by: Float, bz: Float,
        cx: Float, cy: Float, cz: Float, dx: Float, dy: Float, dz: Float,
        nx: Float, ny: Float, nz: Float, r: Float, g: Float, b: Float, m: Float
    ) {
        v(ax, ay, az, nx, ny, nz, r, g, b, m); v(bx, by, bz, nx, ny, nz, r, g, b, m); v(cx, cy, cz, nx, ny, nz, r, g, b, m)
        v(ax, ay, az, nx, ny, nz, r, g, b, m); v(cx, cy, cz, nx, ny, nz, r, g, b, m); v(dx, dy, dz, nx, ny, nz, r, g, b, m)
    }

    fun box(x0: Float, y0: Float, z0: Float, x1: Float, y1: Float, z1: Float, color: Int, m: Float) {
        val r = ((color shr 16) and 255) / 255f
        val g = ((color shr 8) and 255) / 255f
        val b = (color and 255) / 255f
        quad(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0f, 0f, 1f, r, g, b, m)
        quad(x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0f, 0f, -1f, r, g, b, m)
        quad(x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, 1f, 0f, 0f, r, g, b, m)
        quad(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, -1f, 0f, 0f, r, g, b, m)
        quad(x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, 0f, 1f, 0f, r, g, b, m)
        quad(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0f, -1f, 0f, r, g, b, m)
    }

    fun buffer(): FloatBuffer {
        val bb = ByteBuffer.allocateDirect(n * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        bb.put(data, 0, n)
        bb.position(0)
        return bb
    }
}
