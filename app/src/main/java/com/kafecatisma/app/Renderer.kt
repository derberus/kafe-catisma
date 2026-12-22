package com.kafecatisma.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import android.opengl.Matrix
import java.nio.ShortBuffer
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
class Renderer(private val game: Game, ctx: Context) : GLSurfaceView.Renderer {

    // Gerçek modeller (CC0): silahlar Stein Games, asker gövdesi ve animasyonları Quaternius
    private val gunModels: Array<TexModel?> = arrayOf(
        ModelLoader.loadMdl(ctx, "m1911"),
        ModelLoader.loadMdl(ctx, "mp5"),
        ModelLoader.loadMdl(ctx, "ak47"),
        null, // pompalı: kendi çizimimiz
        ModelLoader.loadMdl(ctx, "m700")
    )
    private val soldier: SkinModel = ModelLoader.loadSkn(ctx, "soldier")
    /** Birinci şahıs kolları: parmaklı eller, her silah için ayrı tutuş (araclar/export_arms.py). */
    private val arms: SkinModel = ModelLoader.loadSkn(ctx, "arms")

    // Harita dokuları (Poly Haven, CC0): sıra Mat.T_* ile aynı; ölçek = bir tekrarın metre boyu
    private val TEX_FILES = arrayOf(
        "brick_wall_001", "plastered_wall_02", "painted_concrete_02", "concrete_floor_worn_001",
        "asphalt_02", "cobblestone_floor_001", "worn_planks", "rusty_metal_02", "corrugated_iron_02",
        "facade018a", "facade006", "facade020a", "facade019a"
    )
    private val TEX_SCALE = floatArrayOf(2.2f, 3f, 3f, 4f, 5f, 2.5f, 2f, 2f, 2.5f, 17f, 21f, 15f, 15f)

    // Haritadaki araçlar (CC0, mint.gg): sıra World.car kind ile aynı
    private val propModels: Array<TexModel> = arrayOf(
        ModelLoader.loadMdl(ctx, "car_sedan"), ModelLoader.loadMdl(ctx, "car_suv"),
        ModelLoader.loadMdl(ctx, "car_city"), ModelLoader.loadMdl(ctx, "car_van")
    )
    private val texBmp: Array<Bitmap> = Array(TEX_FILES.size) { i ->
        ctx.assets.open("tex/${TEX_FILES[i]}.jpg").use { BitmapFactory.decodeStream(it) }
    }
    private val worldTex = IntArray(TEX_FILES.size)
    private val texStart = IntArray(TEX_FILES.size)
    private val texCount = IntArray(TEX_FILES.size)
    private var worldPlain = 0
    private val skinOut = FloatArray(soldier.nv * 10)
    private var skinBuf: FloatBuffer = ByteBuffer.allocateDirect(soldier.nv * 10 * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
    private val armOut = FloatArray(arms.nv * 10)
    private val armBuf: FloatBuffer = ByteBuffer.allocateDirect(arms.nv * 10 * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
    private var armVbo = 0
    private var skinVbo = 0
    private var skinIbo = 0
    private var armIbo = 0
    private val gunInv = FloatArray(16)
    private val armModel = FloatArray(16)

    /** Silah modelinde kabzanın yeri (y, z): el bu noktayı kavrar. */
    private fun gripY(id: Int) = when (id) { 0 -> -0.01f; 1 -> -0.045f; 2 -> -0.02f; 3 -> -0.03f; else -> 0f }
    private fun gripZ(id: Int) = when (id) { 0 -> 0.075f; 1 -> 0.055f; 2 -> 0.2f; 3 -> 0.11f; else -> 0.265f }
    /** Namlunun ucu (x, y): bazı modellerde namlu tam ortada değil. */
    private fun muzzleX(id: Int) = when (id) { 2 -> -0.011f; 4 -> -0.009f; else -> 0f }
    private fun muzzleY(id: Int) = when (id) { 0 -> 0.05f; 1 -> 0.07f; 2 -> 0.078f; else -> 0.075f }
    private val gunMat = FloatArray(16)
    private val tmp2 = FloatArray(16)

    private val VS = """
        uniform mat4 uMVP;
        uniform mat4 uModel;
        uniform float uMat;
        attribute vec3 aPos;
        attribute vec3 aNrm;
        attribute vec3 aCol;
        attribute float aMat;
        attribute vec2 aUV;
        varying vec3 vW;
        varying vec3 vN;
        varying vec3 vC;
        varying float vM;
        varying vec2 vUV;
        void main() {
            vUV = aUV;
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
        uniform sampler2D uTex;
        uniform float uTS;
        uniform vec4 uIn;
        varying vec3 vW;
        varying vec3 vN;
        varying vec3 vC;
        varying float vM;
        varying vec2 vUV;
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
            if (m == 12.0) {
                base = texture2D(uTex, vUV).rgb * uTint.rgb * 1.25;
                spec = 0.35;
            } else if (m == 13.0) {
                // Harita dokusu: yüzeyin yönüne göre dünya koordinatından doku koordinatı
                vec3 an = abs(n);
                vec2 uv = an.y > 0.5 ? vW.xz : (an.x > 0.5 ? vec2(vW.z, -vW.y) : vec2(vW.x, -vW.y));
                base = texture2D(uTex, uv / uTS).rgb * vC * 1.55;
                spec = 0.08;
            } else if (m == 1.0) {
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
            // Dışarıda güneş ve gökyüzü ışığı; kafenin içinde lambalar
            float inside = step(uIn.x, vW.x) * step(vW.x, uIn.z) * step(uIn.y, vW.z) * step(vW.z, uIn.w) * step(vW.y, 3.2);
            vec3 sunD = vec3(0.42, 0.82, 0.38);
            float sun = 0.46 + 0.16 * (n.y * 0.5 + 0.5) + max(dot(n, sunD), 0.0) * 0.75;
            vec3 outLit = vec3(1.02, 0.99, 0.93) * sun + vec3(0.1) * min(lit - 0.3, 1.0);
            vec3 L3 = mix(outLit, vec3(lit), inside);
            vec3 col = base * L3 + vec3(1.0, 0.97, 0.9) * sp * spec * (0.3 + 0.7 * inside);
            float fog = smoothstep(28.0, 110.0, length(uCam - vW));
            col = mix(col, vec3(0.66, 0.73, 0.82), fog * (1.0 - inside));
            gl_FragColor = vec4(col, 1.0);
        }
    """

    private var prog = 0
    private var aPos = 0
    private var aNrm = 0
    private var aCol = 0
    private var aMat = 0
    private var aUV = 0
    private var uTexU = 0
    private var uMVP = 0
    private var uModel = 0
    private var uMatU = 0
    private var uTint = 0
    private var uCam = 0
    private var uL = 0
    private var uTSU = 0
    private var uInU = 0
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
        GLES20.glClearColor(0.62f, 0.72f, 0.86f, 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        prog = link(VS, FS)
        aPos = GLES20.glGetAttribLocation(prog, "aPos")
        aNrm = GLES20.glGetAttribLocation(prog, "aNrm")
        aCol = GLES20.glGetAttribLocation(prog, "aCol")
        aMat = GLES20.glGetAttribLocation(prog, "aMat")
        aUV = GLES20.glGetAttribLocation(prog, "aUV")
        uTexU = GLES20.glGetUniformLocation(prog, "uTex")
        uMVP = GLES20.glGetUniformLocation(prog, "uMVP")
        uModel = GLES20.glGetUniformLocation(prog, "uModel")
        uMatU = GLES20.glGetUniformLocation(prog, "uMat")
        uTint = GLES20.glGetUniformLocation(prog, "uTint")
        uCam = GLES20.glGetUniformLocation(prog, "uCam")
        uL = GLES20.glGetUniformLocation(prog, "uL")
        uTSU = GLES20.glGetUniformLocation(prog, "uTS")
        uInU = GLES20.glGetUniformLocation(prog, "uIn")

        val world = game.world
        val data = MeshBuilder()
        // Önce düz renkli kutular, sonra her doku için ayrı bir parça (tek tamponda)
        for (b in world.boxes) if (b.mat < 19.5f) data.box(b.x0, b.y0, b.z0, b.x1, b.y1, b.z1, b.color, b.mat)
        worldPlain = data.count
        for (t in TEX_FILES.indices) {
            texStart[t] = data.count
            for (b in world.boxes) if (b.mat > 19.5f && (b.mat - 20f + 0.5f).toInt() == t) data.box(b.x0, b.y0, b.z0, b.x1, b.y1, b.z1, b.color, 13f)
            texCount[t] = data.count - texStart[t]
        }
        worldCount = data.count
        GLES20.glGenTextures(TEX_FILES.size, worldTex, 0)
        for (t in TEX_FILES.indices) {
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, worldTex[t])
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_REPEAT)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_REPEAT)
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, texBmp[t], 0)
            GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
        }
        worldVbo = upload(data.buffer())
        val cube = MeshBuilder()
        cube.box(-0.5f, -0.5f, -0.5f, 0.5f, 0.5f, 0.5f, 0xFFFFFF, -1f)
        cubeVbo = upload(cube.buffer())
        for (i in 0 until min(8, world.lights.size)) {
            lightArr[i * 3] = world.lights[i][0]
            lightArr[i * 3 + 1] = world.lights[i][1]
            lightArr[i * 3 + 2] = world.lights[i][2]
        }
        // Silah modelleri ve dokuları
        for (m in gunModels.toList() + propModels.toList()) {
            if (m == null) continue
            for (part in m.parts) part.vbo = upload(part.data)
            val ids = IntArray(1)
            GLES20.glGenTextures(1, ids, 0)
            m.tex = ids[0]
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, m.tex)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_REPEAT)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_REPEAT)
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, m.bitmap, 0)
            GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
        }
        // Asker: köşeler her karede yeniden yazılır, üçgen listesi sabit
        val ids = IntArray(4)
        GLES20.glGenBuffers(4, ids, 0)
        armVbo = ids[3]
        skinVbo = ids[0]
        skinIbo = ids[1]
        armIbo = ids[2]
        val ab = ByteBuffer.allocateDirect(arms.indices.size * 2).order(ByteOrder.nativeOrder()).asShortBuffer()
        ab.put(arms.indices)
        ab.position(0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, armIbo)
        GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, arms.indices.size * 2, ab, GLES20.GL_STATIC_DRAW)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, skinVbo)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, soldier.nv * 10 * 4, null, GLES20.GL_DYNAMIC_DRAW)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, armVbo)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, arms.nv * 10 * 4, null, GLES20.GL_DYNAMIC_DRAW)
        val sb = ByteBuffer.allocateDirect(soldier.indices.size * 2).order(ByteOrder.nativeOrder()).asShortBuffer()
        sb.put(soldier.indices)
        sb.position(0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, skinIbo)
        GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, soldier.indices.size * 2, sb, GLES20.GL_STATIC_DRAW)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
        GLES20.glUseProgram(prog)
        GLES20.glUniform1i(uTexU, 0)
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
        if (dt > 0f) lastDt = dt
        synchronized(game) { game.update(dt) }

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        GLES20.glUseProgram(prog)
        GLES20.glUniform3fv(uL, 8, lightArr, 0)
        val wd = game.world
        GLES20.glUniform4f(uInU, wd.cafeX, wd.cafeZ, wd.cafeX + 24f, wd.cafeZ + 16f)

        val p = game.player
        val w = p.weapon
        val fov = if (game.aiming) w.zoomFov else 72f
        Matrix.perspectiveM(proj, 0, fov / aspect.coerceAtLeast(1f) * 1.25f, aspect, 0.08f, 150f)
        Matrix.perspectiveM(projVm, 0, 52f, aspect, 0.01f, 10f)

        // Kamera: ölünce yere çöker
        var eyeY = p.eyeY
        if (!p.alive) eyeY = p.y + 0.35f + (1f - p.deadT) * (p.height - 0.5f)
        if (game.phase != Game.MENU && p.alive && p.onGround) eyeY += sin(game.bob * 2f) * 0.025f * min(1f, p.speedNow / 3f)
        val cp = cos(p.pitch)
        var fx = sin(p.yaw) * cp
        var fy = sin(p.pitch)
        var fz = -cos(p.yaw) * cp
        var ex = p.x
        var ez = p.z
        // Ölüm kamerası: öldüreni ya da izlenen takım arkadaşını dışarıdan gösterir
        val spec = if (game.phase == Game.MENU) null else game.spec
        if (spec != null) {
            ex = game.camX
            eyeY = game.camY
            ez = game.camZ
            fx = game.camDX
            fy = game.camDY
            fz = game.camDZ
        }
        // Patlama sarsıntısı
        val sh = game.shake * game.shake * 0.06f
        val shx = if (sh > 0f) (Math.random().toFloat() - 0.5f) * sh else 0f
        val shy = if (sh > 0f) (Math.random().toFloat() - 0.5f) * sh else 0f
        Matrix.setLookAtM(view, 0, ex, eyeY, ez, ex + fx + shx, eyeY + fy + shy, ez + fz, 0f, 1f, 0f)
        Matrix.multiplyMM(vp, 0, proj, 0, view, 0)
        GLES20.glUniform3f(uCam, ex, eyeY, ez)

        // Harita
        bindVbo(worldVbo)
        setModel(identity, vp)
        GLES20.glUniform4f(uTint, 1f, 1f, 1f, 1f)
        GLES20.glUniform1f(uMatU, 0f)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, worldPlain)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        for (t in TEX_FILES.indices) {
            if (texCount[t] == 0) continue
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, worldTex[t])
            GLES20.glUniform1f(uTSU, TEX_SCALE[t])
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, texStart[t], texCount[t])
        }
        // Araçlar
        for (pr in wd.props) {
            Matrix.setIdentityM(model, 0)
            Matrix.translateM(model, 0, pr.x, 0f, pr.z)
            Matrix.rotateM(model, 0, pr.yaw, 0f, 1f, 0f)
            drawGun(propModels[pr.model], vp, 0.9f)
        }

        bindVbo(cubeVbo)
        if (game.phase != Game.MENU) {
            // Herkes (oyuncu hariç); kameranın arkasında kalanlar çizilmez
            for (f in game.fighters) {
                // Kendi bedenin yalnızca dışarıdan bakarken görünür
                if (f === p && spec == null) continue
                if (f === spec && game.specInside) continue
                val dx = f.x - ex
                val dz = f.z - ez
                if (dx * fx + dz * fz < -1.5f && dx * dx + dz * dz > 4f) continue
                drawFighter(f, dt)
            }
            drawImpacts()
            drawTracers()
            drawGrenades()
            drawBlood()
            drawBlasts()
            projectDamageTexts()
            projectTags()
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
        if (aUV >= 0) {
            GLES20.glDisableVertexAttribArray(aUV)
            GLES20.glVertexAttrib2f(aUV, 0f, 0f)
        }
    }

    /** Dokulu model düzeni: konum, normal, doku koordinatı (renk ve malzeme sabit). */
    private fun bindTexVbo(vbo: Int) {
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo)
        val stride = 8 * 4
        GLES20.glEnableVertexAttribArray(aPos)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, stride, 0)
        GLES20.glEnableVertexAttribArray(aNrm)
        GLES20.glVertexAttribPointer(aNrm, 3, GLES20.GL_FLOAT, false, stride, 12)
        if (aUV >= 0) {
            GLES20.glEnableVertexAttribArray(aUV)
            GLES20.glVertexAttribPointer(aUV, 2, GLES20.GL_FLOAT, false, stride, 24)
        }
        GLES20.glDisableVertexAttribArray(aCol)
        GLES20.glVertexAttrib3f(aCol, 1f, 1f, 1f)
        GLES20.glDisableVertexAttribArray(aMat)
        GLES20.glVertexAttrib1f(aMat, -1f)
    }

    /** Geçerli model matrisinde dokulu silahı çizer; sonra küp tamponuna döner. */
    private fun drawGun(m: TexModel, viewProj: FloatArray, bright: Float = 1f, magOff: FloatArray? = null, boltZ: Float = 0f, hideMag: Boolean = false) {
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, m.tex)
        for (p in m.parts) {
            val role = p.mat / 10
            if (role == 1 && hideMag) continue
            if (role == 1 && magOff != null) {
                System.arraycopy(model, 0, tmp, 0, 16)
                Matrix.translateM(tmp, 0, magOff[0], magOff[1], magOff[2])
                // çıkarılan şarjör biraz döner
                Matrix.rotateM(tmp, 0, -magOff[1] * 60f, 1f, 0f, 0f)
                setModel(tmp, viewProj)
            } else if (role == 2 && boltZ != 0f) {
                System.arraycopy(model, 0, tmp, 0, 16)
                Matrix.translateM(tmp, 0, 0f, 0f, boltZ)
                setModel(tmp, viewProj)
            } else {
                setModel(model, viewProj)
            }
            bindTexVbo(p.vbo)
            if (p.mat % 10 == 1) {
                GLES20.glUniform1f(uMatU, 9f)
                GLES20.glUniform4f(uTint, 0.8f * bright, 0.6f * bright, 0.25f * bright, 1f)
            } else {
                GLES20.glUniform1f(uMatU, 12f)
                GLES20.glUniform4f(uTint, bright, bright, bright, 1f)
            }
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, p.count)
        }
        bindVbo(cubeVbo)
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

    /** İskeletli asker: hıza göre yürür/koşar, eğilir, ölünce yere yığılır; elinde gerçek silah modeli. */
    private fun drawFighter(f: Fighter, dt: Float) {
        val moving = f.speedNow > 0.4f
        val hold = when (f.weapon.id) { 0 -> ""; 1 -> "_m"; 2 -> "_r"; 3 -> "_g"; else -> "_s" }
        val clipName = when {
            !f.alive -> "death"
            f.crouch > 0.5f -> (if (moving) "crouchwalk" else "crouch") + hold
            f.speedNow > 3.0f -> "run$hold"
            moving -> "walk$hold"
            else -> "idle$hold"
        }
        if (clipName != f.clip) {
            f.clip = clipName
            f.animT = 0f
        }
        val rate = when (clipName.substringBefore('_')) {
            "walk" -> (f.speedNow / 1.5f).coerceIn(0.6f, 1.8f)
            "run" -> (f.speedNow / 3.8f).coerceIn(0.7f, 1.4f)
            "crouchwalk" -> (f.speedNow / 1.2f).coerceIn(0.6f, 1.8f)
            else -> 1f
        }
        f.animT += dt * rate
        val clip = soldier.clips[clipName] ?: return
        val loop = clipName != "death"
        soldier.skin(clip, f.animT, loop, skinOut)
        skinBuf.position(0)
        skinBuf.put(skinOut)
        skinBuf.position(0)

        Matrix.setIdentityM(model, 0)
        Matrix.translateM(model, 0, f.x, f.y, f.z)
        Matrix.rotateM(model, 0, -Math.toDegrees(f.yaw.toDouble()).toFloat(), 0f, 1f, 0f)
        Matrix.scaleM(model, 0, 0.96f, 0.96f, 0.96f)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, skinVbo)
        GLES20.glBufferSubData(GLES20.GL_ARRAY_BUFFER, 0, soldier.nv * 10 * 4, skinBuf)
        bindVbo(skinVbo)
        setModel(model, vp)
        // Takım arkadaşı biraz mavimsi, rakip biraz kırmızımsı görünür
        val ally = f.team == game.player.team
        if (ally) GLES20.glUniform4f(uTint, 1.0f, 1.12f, 1.3f, 1f) else GLES20.glUniform4f(uTint, 1.22f, 1.1f, 0.98f, 1f)
        GLES20.glUniform1f(uMatU, 0f)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, skinIbo)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, soldier.indices.size, GLES20.GL_UNSIGNED_SHORT, 0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
        bindVbo(cubeVbo)
        // Takım arkadaşının başında küçük mavi işaret (yanlışlıkla nişan alma)
        if (ally && f.alive) {
            push()
            Matrix.setIdentityM(model, 0)
            Matrix.translateM(model, 0, f.x, f.y + f.height + 0.45f, f.z)
            Matrix.rotateM(model, 0, 45f, 0f, 1f, 0f)
            Matrix.rotateM(model, 0, 45f, 1f, 0f, 0f)
            part(0f, 0f, 0f, 0.14f, 0.14f, 0.14f, rgb(90, 180, 255), 10f)
            pop()
        }

        // Elindeki silah
        if (f.alive || f.deadT < 0.4f) {
            soldier.gun(clip, f.animT, loop, gunMat)
            System.arraycopy(model, 0, tmp2, 0, 16)
            Matrix.multiplyMM(model, 0, tmp2, 0, gunMat, 0)
            val w = f.weapon
            val gm = gunModels[w.id]
            if (gm != null) {
                // kabza elin içinde
                Matrix.translateM(model, 0, 0f, -gripY(w.id), -gripZ(w.id))
                drawGun(gm, vp)
                if (f.flash > 0f) {
                    part(muzzleX(w.id), muzzleY(w.id), -gm.length / 2f - 0.07f, 0.14f, 0.14f, 0.18f, rgb(255, 210, 120), 10f)
                }
            } else {
                Matrix.translateM(model, 0, 0f, -gripY(w.id), -gripZ(w.id))
                shotgunParts(vp, 0f)
                if (f.flash > 0f) part(0f, 0.015f, -0.5f, 0.14f, 0.14f, 0.18f, rgb(255, 210, 120), 10f)
            }
        }
    }

    /** Pompalı (pakette olmadığı için kutulardan). */
    private fun shotgunParts(vv: FloatArray, kick: Float) {
        val dark = rgb(32, 32, 35)
        val mid = rgb(58, 58, 62)
        part(0f, 0.015f, -0.15f, 0.04f, 0.04f, 0.55f, dark, 9f, vv)
        part(0f, -0.03f, -0.2f, 0.035f, 0.035f, 0.42f, mid, 9f, vv)
        part(0f, -0.032f, -0.25f + kick * 0.04f, 0.055f, 0.055f, 0.16f, rgb(95, 65, 40), 3f, vv)
        part(0f, -0.01f, 0.08f, 0.045f, 0.07f, 0.14f, dark, 9f, vv)
        part(0f, -0.04f, 0.2f, 0.04f, 0.08f, 0.16f, rgb(95, 65, 40), 3f, vv)
        part(0f, 0.04f, -0.41f, 0.006f, 0.012f, 0.006f, rgb(210, 200, 170), 9f, vv) // arpacık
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

    private fun drawGrenades() {
        for (g in game.grenades) {
            Matrix.setIdentityM(model, 0)
            Matrix.translateM(model, 0, g.x, g.y, g.z)
            Matrix.rotateM(model, 0, Math.toDegrees(g.spin.toDouble()).toFloat(), 1f, 0f, 0.3f)
            part(0f, 0f, 0f, 0.075f, 0.1f, 0.075f, rgb(70, 82, 50), 0f)
            part(0f, 0f, 0f, 0.085f, 0.06f, 0.085f, rgb(60, 70, 42), 0f)
            part(0f, 0.065f, 0f, 0.035f, 0.04f, 0.035f, rgb(120, 120, 125), 9f)
            part(0.025f, 0.06f, 0f, 0.012f, 0.08f, 0.02f, rgb(150, 150, 155), 9f)
        }
    }

    private fun drawBlood() {
        for (b in game.bloods) {
            Matrix.setIdentityM(model, 0)
            Matrix.translateM(model, 0, b.x, b.y, b.z)
            val a = (b.life / 3f).coerceIn(0.3f, 1f)
            val col = rgb((120 * a).toInt() + 20, 8, 8)
            if (b.stuck) {
                // leke: yerde yassı, duvarda ince
                if (b.y < 0.05f) part(0f, 0f, 0f, b.size, 0.004f, b.size * 0.8f, col, 0f)
                else part(0f, 0f, 0f, b.size * 0.7f, b.size * 0.7f, b.size * 0.7f, col, 0f)
            } else {
                part(0f, 0f, 0f, b.size, b.size, b.size, rgb(170, 10, 10), 10f)
            }
        }
    }

    private fun drawBlasts() {
        for (b in game.blasts) {
            val t = b.life
            // ateş topu büyür ve söner, ardından duman kalır
            if (t < 0.35f) {
                val r = 0.4f + t * 9f
                val k = 1f - t / 0.35f
                Matrix.setIdentityM(model, 0)
                Matrix.translateM(model, 0, b.x, b.y + r * 0.3f, b.z)
                for (a in 0 until 3) {
                    push()
                    Matrix.rotateM(model, 0, a * 30f + t * 200f, 0.3f, 1f, 0.2f)
                    part(0f, 0f, 0f, r, r * 0.8f, r, rgb(255, (150 + 90 * k).toInt(), (40 + 120 * k).toInt()), 10f)
                    pop()
                }
            }
            val sr = 0.6f + t * 2.2f
            val gray = (90 - t * 40).toInt().coerceAtLeast(30)
            Matrix.setIdentityM(model, 0)
            Matrix.translateM(model, 0, b.x, b.y + 0.4f + t * 1.1f, b.z)
            Matrix.rotateM(model, 0, t * 40f, 0f, 1f, 0f)
            if (t > 0.1f) part(0f, 0f, 0f, sr, sr * 0.7f, sr, rgb(gray, gray, gray), 0f)
        }
    }

    private val projIn = FloatArray(4)
    private val projOut = FloatArray(4)

    /** Hasar sayılarının ekran konumu (arayüzün 900 birimlik ölçüsünde). */
    private fun projectDamageTexts() {
        for (d in game.dmgTexts) {
            projIn[0] = d.x
            projIn[1] = d.y + (1.1f - d.life) * 0.5f
            projIn[2] = d.z
            projIn[3] = 1f
            Matrix.multiplyMV(projOut, 0, vp, 0, projIn, 0)
            if (projOut[3] <= 0.05f) { d.visible = false; continue }
            val nx = projOut[0] / projOut[3]
            val ny = projOut[1] / projOut[3]
            d.sx = (nx * 0.5f + 0.5f) * 900f * aspect
            d.sy = (0.5f - ny * 0.5f) * 900f
            d.visible = nx in -1.2f..1.2f && ny in -1.2f..1.2f
        }
    }

    /** Takım arkadaşlarının başındaki isimlerin ekrandaki yeri. */
    private fun projectTags() {
        for (f in game.fighters) {
            if (f === game.player || f.team != game.player.team || !f.alive || f === game.spec) { f.tagOn = false; continue }
            projIn[0] = f.x
            projIn[1] = f.y + f.height + 0.62f
            projIn[2] = f.z
            projIn[3] = 1f
            Matrix.multiplyMV(projOut, 0, vp, 0, projIn, 0)
            if (projOut[3] <= 0.05f) { f.tagOn = false; continue }
            val nx = projOut[0] / projOut[3]
            val ny = projOut[1] / projOut[3]
            f.tagX = (nx * 0.5f + 0.5f) * 900f * aspect
            f.tagY = (0.5f - ny * 0.5f) * 900f
            f.tagOn = nx in -1.1f..1.1f && ny in -1.1f..1.1f
        }
    }

    // ---------------- Eldeki silah ----------------

    // ---- Doldurma animasyonu: sol el şarjörü çıkarır, yenisini takar, kurma kolunu çekip bırakır ----
    private var adsK = 0f
    private var lastDt = 0.016f
    private val handRest = Array(5) { FloatArray(3) }
    private var handRestDone = false
    private val handPos = FloatArray(3)
    private val magOff = FloatArray(3)
    private val armOff = FloatArray(3)
    private var boltZ = 0f
    private var magHidden = false

    /**
     * Göz hattı, silah modelinin kendi ölçüsünde: gez (x, y, z), arpacık (y, z) ve gözün geze uzaklığı.
     * Nişanda silah öyle durur ki gez ile arpacık tam ekranın ortasında üst üste gelir.
     */
    private fun sight(id: Int) = SIGHTS[id]
    private val SIGHTS = arrayOf(
        floatArrayOf(0.0014f, 0.0768f, 0.0706f, 0.0782f, -0.1025f, 0.46f),
        floatArrayOf(0f, 0.1335f, 0.05f, 0.1365f, -0.30f, 0.30f),
        floatArrayOf(-0.0109f, 0.1385f, -0.0125f, 0.1370f, -0.465f, 0.34f),
        floatArrayOf(0f, 0.046f, 0f, 0.046f, -0.41f, 0.36f),
        floatArrayOf(-0.009f, 0.11f, 0.10f, 0.11f, -0.30f, 0.22f)
    )
    /** Belde avucun kameraya göre yeri (x, y, z). */
    private val HIP = arrayOf(
        floatArrayOf(0.10f, -0.135f, -0.44f), floatArrayOf(0.13f, -0.185f, -0.36f), floatArrayOf(0.13f, -0.19f, -0.33f),
        floatArrayOf(0.13f, -0.17f, -0.36f), floatArrayOf(0.12f, -0.17f, -0.38f)
    )
    /** Nişanda avucun yeri ve silahın eğimi (derece, out[3]). */
    private fun adsPos(id: Int, out: FloatArray) {
        val s = sight(id)
        val pit = -atan2(s[3] - s[1], s[2] - s[4])
        val y = gripY(id) - s[1]
        val z = gripZ(id) - s[2]
        out[0] = -s[0]
        out[1] = y * cos(pit) - z * sin(pit)
        out[2] = -s[5] + y * sin(pit) + z * cos(pit)
        out[3] = Math.toDegrees(pit.toDouble()).toFloat()
    }
    private val adsTmp = FloatArray(4)
    private val vpVm = FloatArray(16)

    /** Şarjörü tutma ve kurma kolu noktaları (avuç uzayında) ve kolun geri gitme mesafesi. */
    private fun magPt(id: Int) = when (id) {
        0 -> floatArrayOf(0f, -0.11f, -0.005f)
        1 -> floatArrayOf(0f, -0.06f, -0.205f)
        2 -> floatArrayOf(-0.01f, -0.085f, -0.235f)
        else -> floatArrayOf(0f, -0.09f, -0.195f)
    }
    private fun boltPt(id: Int) = when (id) {
        0 -> floatArrayOf(0f, 0.075f, 0.025f)
        1 -> floatArrayOf(-0.03f, 0.145f, -0.285f)
        2 -> floatArrayOf(0.07f, 0.10f, -0.17f)
        else -> floatArrayOf(0.05f, 0.07f, -0.095f)
    }
    private fun boltTravel(id: Int) = when (id) { 0 -> 0.045f; 1 -> 0.085f; 2 -> 0.1f; else -> 0.1f }

    private fun mix3(a: FloatArray, b: FloatArray, t: Float, out: FloatArray) {
        val k = smooth(t.coerceIn(0f, 1f))
        for (i in 0..2) out[i] = a[i] + (b[i] - a[i]) * k
    }

    private fun reloadPose(id: Int, f: Float, rest: FloatArray) {
        magOff[0] = 0f; magOff[1] = 0f; magOff[2] = 0f
        boltZ = 0f
        magHidden = false
        System.arraycopy(rest, 0, handPos, 0, 3)
        if (f < 0f || id == 3) return
        val mp = magPt(id)
        val bp = boltPt(id)
        val tr = boltTravel(id)
        val down = floatArrayOf(mp[0] + 0.03f, mp[1] - 0.42f, mp[2] + 0.1f)
        val near = floatArrayOf(mp[0], mp[1] - 0.05f, mp[2])
        val back = floatArrayOf(bp[0], bp[1], bp[2] + tr)
        var held = false
        when {
            f < 0.12f -> mix3(rest, mp, f / 0.12f, handPos)
            f < 0.30f -> { mix3(mp, down, (f - 0.12f) / 0.18f, handPos); held = true }
            f < 0.40f -> { System.arraycopy(down, 0, handPos, 0, 3); held = true; magHidden = true }
            f < 0.52f -> { mix3(down, near, (f - 0.40f) / 0.12f, handPos); held = true }
            f < 0.60f -> { mix3(near, mp, (f - 0.52f) / 0.08f, handPos); held = true }
            id == 0 -> {
                // Tabanca: el kabzaya döner; geride kilitli sürgü şarjör girince öne fırlar
                if (f < 0.75f) mix3(mp, rest, (f - 0.60f) / 0.15f, handPos)
            }
            f < 0.67f -> mix3(mp, bp, (f - 0.60f) / 0.07f, handPos)
            f < 0.70f -> System.arraycopy(bp, 0, handPos, 0, 3)
            f < 0.80f -> { mix3(bp, back, (f - 0.70f) / 0.10f, handPos); boltZ = handPos[2] - bp[2] }
            f < 0.84f -> {
                System.arraycopy(back, 0, handPos, 0, 3)
                boltZ = tr * (1f - ((f - 0.81f) / 0.015f).coerceIn(0f, 1f))
            }
            f < 0.95f -> mix3(back, rest, (f - 0.84f) / 0.11f, handPos)
        }
        if (id == 0) boltZ = if (f in 0.04f..0.81f) tr * ((f - 0.04f) / 0.02f).coerceIn(0f, 1f) else 0f
        if (held) for (i in 0..2) magOff[i] = handPos[i] - mp[i]
    }

    private fun drawViewModel(w: Weapon) {
        val p = game.player
        val relF = if (p.reloadT > 0f) 1f - p.reloadT / w.reload else -1f
        // Doldururken silah içe doğru yatar
        val tilt = if (relF >= 0f) smooth((relF / 0.12f).coerceIn(0f, 1f)) * smooth(((1f - relF) / 0.1f).coerceIn(0f, 1f)) else 0f
        val swapDip = (p.cooldown - w.interval).coerceAtLeast(0f) * 2f
        val mv = min(1f, p.speedNow / 3.5f)
        val ads = game.aiming
        adsK += ((if (ads) 1f else 0f) - adsK) * min(1f, lastDt * 14f)
        val bobK = 1f - adsK * 0.8f
        val bobX = sin(game.bob) * 0.012f * mv * bobK
        val bobY = abs(cos(game.bob)) * 0.012f * mv * bobK
        val kick = game.gunKick

        Matrix.setIdentityM(model, 0)
        System.arraycopy(camWorld, 0, model, 0, 16)
        Matrix.multiplyMM(vpVm, 0, projVm, 0, view, 0)
        // Avuç noktasının kameraya göre yeri: belde ve nişanda (arpacık ekran ortasında)
        val pistol = w.id == 0
        adsPos(w.id, adsTmp)
        val hx = HIP[w.id][0]
        val hy = HIP[w.id][1]
        val hz = HIP[w.id][2]
        val gx = hx + (adsTmp[0] - hx) * adsK
        val gy = hy + (adsTmp[1] - hy) * adsK
        val gz = hz + (adsTmp[2] - hz) * adsK
        // Doldururken silah yukarı ve ortaya gelir, sola yatar (şarjör görünür);
        // kurma kolu aşamasında sağa yatar (kol ve el yandan gelir)
        val w2 = if (relF >= 0f) smooth(((relF - 0.6f) / 0.08f).coerceIn(0f, 1f)) * smooth(((0.95f - relF) / 0.08f).coerceIn(0f, 1f)) else 0f
        val roll = if (w.id == 0) -40f * (1f - w2) else -50f * (1f - w2) + 30f * w2
        Matrix.translateM(model, 0, gx + bobX - tilt * 0.05f, gy - bobY - swapDip * 0.3f + tilt * 0.08f, gz + kick * (0.05f - adsK * 0.03f) + tilt * 0.05f)
        Matrix.rotateM(model, 0, kick * (6f - adsK * 4f) + tilt * 20f + adsTmp[3] * adsK + (1f - adsK) * 1.7f, 1f, 0f, 0f)
        Matrix.rotateM(model, 0, tilt * 10f + (1f - adsK) * (if (pistol) 5f else 3f), 0f, 1f, 0f)
        Matrix.rotateM(model, 0, tilt * roll, 0f, 0f, 1f)
        // Kurma kolu çekilirken silah ele doğru çekilir, bırakılınca sarsılır
        if (relF >= 0f && w.id != 3) {
            val pull = if (w.id != 0 && relF in 0.70f..0.81f) smooth(((relF - 0.70f) / 0.10f).coerceIn(0f, 1f)) else 0f
            val snapT = (relF - 0.81f) / 0.07f
            val snap = if (snapT in 0f..1f) sin(snapT * Math.PI.toFloat()) * (1f - snapT) else 0f
            Matrix.translateM(model, 0, 0f, 0f, pull * 0.025f - snap * 0.03f)
            Matrix.rotateM(model, 0, -pull * 4f + snap * 9f, 1f, 0f, 0f)
            Matrix.rotateM(model, 0, snap * 4f, 0f, 1f, 0f)
        }

        val vv = vpVm
        // Kollar silah uzayında hazırlandı; klibin "gun" matrisi avuç noktasını verir
        val clip = arms.clips["fp_${w.id}"]
        if (clip != null) {
            if (!handRestDone) {
                for (k in 0..4) {
                    val name = "fp_$k"
                    arms.clips[name]?.let { arms.handCenter(it, gunInvFor(name), handRest[k]) }
                }
                handRestDone = true
            }
            arms.gun(clip, 0f, false, gunMat)
            Matrix.invertM(gunInv, 0, gunMat, 0)
            Matrix.multiplyMM(armModel, 0, model, 0, gunInv, 0)
            val rest = handRest[w.id]
            reloadPose(w.id, relF, rest)
            // Sol elin kayması: avuç uzayından askerin model uzayına
            val dx = handPos[0] - rest[0]
            val dy = handPos[1] - rest[1]
            val dz = handPos[2] - rest[2]
            armOff[0] = gunMat[0] * dx + gunMat[4] * dy + gunMat[8] * dz
            armOff[1] = gunMat[1] * dx + gunMat[5] * dy + gunMat[9] * dz
            armOff[2] = gunMat[2] * dx + gunMat[6] * dy + gunMat[10] * dz
            arms.skin(clip, 0f, false, armOut, if (relF >= 0f) armOff else null)
            armBuf.position(0)
            armBuf.put(armOut)
            armBuf.position(0)
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, armVbo)
            GLES20.glBufferSubData(GLES20.GL_ARRAY_BUFFER, 0, arms.nv * 10 * 4, armBuf)
            bindVbo(armVbo)
            setModel(armModel, vv)
            GLES20.glUniform4f(uTint, 1.2f, 1.2f, 1.2f, 1f)
            GLES20.glUniform1f(uMatU, 0f)
            GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, armIbo)
            GLES20.glDrawElements(GLES20.GL_TRIANGLES, arms.indices.size, GLES20.GL_UNSIGNED_SHORT, 0)
            GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
            bindVbo(cubeVbo)
        }
        // Silah
        val gm = gunModels[w.id]
        if (gm != null) {
            Matrix.translateM(model, 0, 0f, -gripY(w.id), -gripZ(w.id))
            drawGun(gm, vv, 1.1f, if (relF >= 0f) magOff else null, boltZ, magHidden)
            // Tabancanın şarjörü kabzanın içinde: sadece doldururken dışarıda görünür
            if (pistol && relF in 0.12f..0.6f && !magHidden) {
                part(magOff[0], -0.05f + magOff[1], 0.075f + magOff[2], 0.024f, 0.11f, 0.034f, rgb(40, 40, 44), 9f, vv)
                part(magOff[0], 0.008f + magOff[1], 0.072f + magOff[2], 0.012f, 0.008f, 0.02f, rgb(200, 160, 70), 9f, vv)
            }
            if (p.flash > 0f) {
                val mz = -gm.length / 2f - 0.04f
                val my = muzzleY(w.id)
                val mx = muzzleX(w.id)
                part(mx, my, mz, 0.09f, 0.09f, 0.1f, rgb(255, 220, 140), 10f, vv)
                part(mx, my, mz - 0.05f, 0.05f, 0.05f, 0.14f, rgb(255, 250, 220), 10f, vv)
            }
        } else {
            Matrix.translateM(model, 0, 0f, -gripY(w.id), -gripZ(w.id))
            shotgunParts(vv, kick + (if (relF > 0.7f && relF < 0.9f) sin((relF - 0.7f) / 0.2f * Math.PI.toFloat()) * 2f else 0f))
            if (p.flash > 0f) {
                part(0f, 0.015f, -0.47f, 0.09f, 0.09f, 0.1f, rgb(255, 220, 140), 10f, vv)
                part(0f, 0.015f, -0.51f, 0.05f, 0.05f, 0.12f, rgb(255, 250, 220), 10f, vv)
            }
        }
    }

    private val gunInvTmp = FloatArray(16)
    private val gunMatTmp = FloatArray(16)
    private fun gunInvFor(name: String): FloatArray {
        arms.gun(arms.clips[name]!!, 0f, false, gunMatTmp)
        Matrix.invertM(gunInvTmp, 0, gunMatTmp, 0)
        return gunInvTmp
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
