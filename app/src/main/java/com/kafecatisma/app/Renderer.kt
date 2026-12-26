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
import kotlin.math.floor
import kotlin.math.hypot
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
        ModelLoader.loadMdl(ctx, "pm12"), // kendi modelimiz (araclar/build_shotgun.py)
        ModelLoader.loadMdl(ctx, "m700"),
        null,
        ModelLoader.loadMdl(ctx, "tec9"),
        ModelLoader.loadMdl(ctx, "mac10"),
        ModelLoader.loadMdl(ctx, "bullpup"),
        ModelLoader.loadMdl(ctx, "m14"),
        ModelLoader.loadMdl(ctx, "bicak"),
        // Yeni silahlar 20-24, kendi modellerimiz (araclar/build_yenisilah.py)
        ModelLoader.loadMdl(ctx, "zk17"), ModelLoader.loadMdl(ctx, "sm12"), ModelLoader.loadMdl(ctx, "kr7"), ModelLoader.loadMdl(ctx, "sp8"), ModelLoader.loadMdl(ctx, "kuzgun") // bıçak, sis ve flaş kendi modelimiz (araclar/build_bicak.py)
    )
    /** El bombası (kendi modelimiz: araclar/build_grenade.py); pim halkası ayrı parça. */
    private val nadeModels: Array<TexModel> = arrayOf(ModelLoader.loadMdl(ctx, "grenade"), ModelLoader.loadMdl(ctx, "sis"), ModelLoader.loadMdl(ctx, "flas"))
    /** Kurulan bomba (kendi modelimiz: araclar/build_bomb.py): gövde, kablolar, lamba ve ekran rakamları ayrı parçalar. */
    private val bombModel: TexModel = ModelLoader.loadMdl(ctx, "bomb")
    // Paraşüt türü (kendi modellerimiz: araclar/build_hava.py)
    private val planeModel = ModelLoader.loadMdl(ctx, "ucak")
    private val propeller = ModelLoader.loadMdl(ctx, "pervane")
    private val chuteModel = ModelLoader.loadMdl(ctx, "parasut")
    private val crateChute = ModelLoader.loadMdl(ctx, "parasut2")
    private val crateModel = ModelLoader.loadMdl(ctx, "yardim")
    private val opticModels = Array(6) { ModelLoader.loadMdl(ctx, "durbun$it") }
    /** Göz dayayınca görünen hâlleri (araclar/build_goz.py): 2x 3x 4x 6x 8x. */
    private val gozModels = Array(5) { ModelLoader.loadMdl(ctx, "goz${it + 1}") }
    /** 0-2 sağlık malzemesi, 3-4 kask, 5-6 yelek, 7-8 çanta (Hava.GEAR). */
    /** Yerdeki malzemenin duruşu: x çevresinde dönüş, sonra dibi ve ortası (kalıbın kendi ölçüsünde y, z). */
    private val medRest = arrayOf(floatArrayOf(0f, 0f, 0f), floatArrayOf(0f, 0f, 0f), floatArrayOf(0f, 0.03f, 0f),
        floatArrayOf(0f, 1.583f, 0f), floatArrayOf(0f, 1.578f, 0f), floatArrayOf(90f, 1.41f, 0.229f), floatArrayOf(90f, 1.41f, 0.229f), floatArrayOf(-90f, 1.35f, 0.178f), floatArrayOf(-90f, 1.32f, 0.178f))
    private val medModels = arrayOf("saglik0", "saglik1", "saglik2", "kask2", "kask3", "yelek2", "yelek3", "canta2", "canta3").map { ModelLoader.loadMdl(ctx, it) }
    /** Kullanırken eldeki sağlık eşyaları (araclar/build_tedavi.py). */
    private val pillTool = ModelLoader.loadMdl(ctx, "sise")
    private val rollTool = ModelLoader.loadMdl(ctx, "rulo")
    private val needleTool = ModelLoader.loadMdl(ctx, "igne")
    private val capTool = ModelLoader.loadMdl(ctx, "kapak")
    private val wrapTool = ModelLoader.loadMdl(ctx, "sarim")
    // Hayatta kalma türü (kendi modellerimiz: araclar/build_mermi.py, build_motor.py)
    private val ammoModels = Array(4) { ModelLoader.loadMdl(ctx, "mermi$it") }
    private val motorModel = ModelLoader.loadMdl(ctx, "motor")
    /** Şehir arabalarının tekerleri (araclar/build_teker.py): 0 binek, 10 arazi, 20 küçük, 30 minibüs; ortası sıfırda, dış yüzü +x. */
    private val wheelModel = ModelLoader.loadMdl(ctx, "teker")
    private val doorModel = ModelLoader.loadMdl(ctx, "kapi")
    private val airModels: List<TexModel> = listOf(motorModel, wheelModel, doorModel) + ammoModels + listOf(planeModel, propeller, chuteModel, crateChute, crateModel, pillTool, rollTool, needleTool, capTool, wrapTool) + medModels
    private val bombDigits = Array(10) { n -> bombModel.parts.firstOrNull { it.mat == 100 + n } }
    private val fxBmp: Bitmap = ctx.assets.open("tex/fx.png").use {
        BitmapFactory.decodeStream(it, null, BitmapFactory.Options().also { o -> o.inPremultiplied = false })!!
    }
    private val soldier: SkinModel = ModelLoader.loadSkn(ctx, "soldier")
    /** Kırmızı takımın askeri: ayrı kıyafet, aynı iskelet; hareketleri [soldier] içindedir. */
    private val soldier2: SkinModel = ModelLoader.loadSkn(ctx, "soldier2")
    /** Birinci şahıs kolları: parmaklı eller, her silah için ayrı tutuş (araclar/export_arms.py). */
    private val arms: SkinModel = ModelLoader.loadSkn(ctx, "arms")

    // Harita dokuları (Poly Haven, CC0): sıra Mat.T_* ile aynı; ölçek = bir tekrarın metre boyu
    private var texFiles = emptyArray<String>()
    private var texScale = FloatArray(0)
    private val TEX_FILES = arrayOf(
        "brick_wall_09", "ic_duvar", "painted_concrete_02", "hangar_concrete_floor",
        "asphalt_02", "cobblestone_square", "worn_planks", "rusty_metal_02", "factory_wall", "concrete_pavers_02"
    )
    private val TEX_SCALE = floatArrayOf(2.2f, 3f, 3f, 5f, 5f, 2.6f, 2f, 2f, 2.6f, 2.4f)

    // Haritadaki araçlar (CC0, mint.gg): sıra World.car kind ile aynı
    private val propModels: Array<TexModel> = arrayOf(
        ModelLoader.loadMdl(ctx, "car_sedan"), ModelLoader.loadMdl(ctx, "car_suv"),
        ModelLoader.loadMdl(ctx, "car_city"), ModelLoader.loadMdl(ctx, "car_van"),
        ModelLoader.loadMdl(ctx, "car_buggy"), ModelLoader.loadMdl(ctx, "car_cip")
    )
    private fun carModel(a: Arac) = if (a.moto) motorModel else propModels[if (a.kind > 4) a.kind - 1 else a.kind]
    /** Savaş araçlarının boyası (Arac.paint): haki, çöl kumu, kar beyazı, koyu gri, pas turuncusu. */
    private val PAINT = arrayOf(floatArrayOf(0.44f, 0.50f, 0.32f), floatArrayOf(0.98f, 0.80f, 0.54f), floatArrayOf(1.06f, 1.10f, 1.14f), floatArrayOf(0.30f, 0.32f, 0.33f), floatArrayOf(0.92f, 0.42f, 0.16f))
    private val surfaces = Surfaces(propModels)
    private val app: Context = ctx.applicationContext
    private var cityParts: Array<CityPart> = emptyArray()
    /** Ekran kartında şu an hangi harita var ve ona ait kaynaklar (harita değişince silinir). */
    private var mapWorld: World? = null
    private val mapTex = ArrayList<Int>()
    private val mapBuf = ArrayList<Int>()
    private val small20 = FloatArray(16).also { Matrix.setIdentityM(it, 0); Matrix.scaleM(it, 0, 0.05f, 0.05f, 0.05f) }
    private val small200 = FloatArray(16).also { Matrix.setIdentityM(it, 0); Matrix.scaleM(it, 0, 0.005f, 0.005f, 0.005f) }

    /** lite: harita fotoğrafları yarı bellekle (16 bit) açılır; ekran kartı daha az veri okur. */
    private fun picture(path: String, lite: Boolean = false): Bitmap {
        val o = BitmapFactory.Options()
        if (lite) { o.inPreferredConfig = Bitmap.Config.RGB_565; o.inDither = true }
        o.inPremultiplied = false
        return app.assets.open(path).use { BitmapFactory.decodeStream(it, null, o)!! }
    }
    private var skyTex = 0
    private var aoTex = 0
    private var shTex = 0
    private var shOn = 0f
    private val shMat = FloatArray(16)
    /** Güneşin yönü (gökyüzü resmindeki güneşle aynı: araclar/build_sky.py). */
    private val SUN = floatArrayOf(0.5145f, 0.7409f, 0.4322f)
    private var worldTex = IntArray(0)
    private var texStart = IntArray(0)
    private var texCount = IntArray(0)
    private var worldPlain = 0
    private val armOut = FloatArray(arms.nv * 10)
    private val armBuf: FloatBuffer = ByteBuffer.allocateDirect(arms.nv * 10 * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
    private var armVbo = 0
    private val skinVbo = IntArray(2)
    private val skinIbo = IntArray(2)
    private var armIbo = 0
    private val gunInv = FloatArray(16)
    private val armModel = FloatArray(16)

    /** Silah modelinde kabzanın yeri (y, z): el bu noktayı kavrar. */
    /** Tablo sırası 11-15: el duruşunu paylaştığı eski silahın sırası. */
    private fun old(row: Int) = if (row > 10) row - 11 else row
    private fun gripY(id: Int) = when (old(id)) { 0 -> -0.01f; 1 -> -0.045f; 2 -> -0.02f; 3 -> -0.03f; 6 -> 0.015f; 7 -> 0.03f; 8, 9 -> -0.01f; else -> 0f }
    private fun gripZ(id: Int) = when (old(id)) { 0 -> 0.075f; 1 -> 0.055f; 2 -> 0.2f; 3 -> 0.195f; 4 -> 0.265f; 6 -> 0.1f; 7 -> 0.015f; 8 -> 0.035f; 9 -> 0.305f; else -> 0f }
    /** Namlunun ucu (x, y): bazı modellerde namlu tam ortada değil. */
    private fun muzzleX(id: Int) = when (id) { 2, 13 -> -0.011f; 4, 15 -> -0.009f; else -> 0f }
    private fun muzzleY(id: Int) = when (id) { 0 -> 0.05f; 1 -> 0.07f; 2 -> 0.078f; 3 -> 0.05f; 6 -> 0.1f; 7 -> 0.096f; 8, 9 -> 0.067f; 11 -> 0.0615f; 12, 13 -> 0.084f; 14 -> 0.05f; 15 -> 0.076f; else -> 0.075f }
    /** Namlu ucunun z yeri. */
    private fun muzzleZ(id: Int, m: TexModel) = when (id) { 3 -> -0.549f; 11 -> -0.119f; 12 -> -0.372f; 13 -> -0.518f; 14 -> -0.552f; 15 -> -0.561f; else -> -m.length / 2f }
    private val gunMat = FloatArray(16)
    private val tmp2 = FloatArray(16)

    private val VS = """
        uniform mat4 uMVP;
        uniform mat4 uModel;
        uniform float uMat;
        // Tekerin altındaki yer (kendi ekseninde düzlem): inik lastiğin altı yere yapışır, yanağı dışarı taşar
        uniform vec4 uEz;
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
            vec3 q = aPos;
            float ez = min(dot(uEz.xyz, q) + uEz.w, 0.0);
            q -= uEz.xyz * ez;
            q.x -= sign(aPos.x) * ez * 0.7;
            vec4 w = uModel * vec4(q, 1.0);
            vW = w.xyz;
            vN = normalize((uModel * vec4(aNrm, 0.0)).xyz);
            // Araçlarda normalin boyu köşenin ne kadar kuytuda kaldığını taşır (araclar/arac_golge.py)
            vC = aCol * (uMat > 17.5 && uMat < 18.5 ? length(aNrm) : 1.0);
            vM = aMat < -0.5 ? uMat : aMat;
            gl_Position = uMVP * vec4(q, 1.0);
        }
    """

    // Asker: köşeler ekran kartında kemiklere göre eğilir (işlemci yalnızca 22 kemiği hesaplar)
    private val SKIN_VS = """
        uniform mat4 uMVP;
        uniform mat4 uModel;
        uniform float uMat;
        uniform vec4 uB[66];
        attribute vec3 aPos;
        // Kan lekeleri: dinlenme duruşunda yeri ve yarıçapı (0: yok)
        uniform vec4 uKan[3];
        float kan(vec4 k) { return k.w > 0.0 ? 1.0 - smoothstep(k.w * 0.45, k.w, length((aPos - k.xyz) * vec3(1.0, 0.8, 0.5)) + 0.02 * sin(aPos.x * 71.0) * sin(aPos.y * 59.0)) : 0.0; }
        attribute vec3 aNrm;
        attribute vec3 aCol;
        attribute vec4 aBone;
        attribute vec4 aW;
        attribute vec2 aUV;
        varying vec3 vW;
        varying vec3 vN;
        varying vec3 vC;
        varying float vM;
        varying vec2 vUV;
        void main() {
            ivec4 j = ivec4(aBone * 3.0 + 0.5);
            vec4 r0 = uB[j.x] * aW.x + uB[j.y] * aW.y + uB[j.z] * aW.z + uB[j.w] * aW.w;
            vec4 r1 = uB[j.x + 1] * aW.x + uB[j.y + 1] * aW.y + uB[j.z + 1] * aW.z + uB[j.w + 1] * aW.w;
            vec4 r2 = uB[j.x + 2] * aW.x + uB[j.y + 2] * aW.y + uB[j.z + 2] * aW.z + uB[j.w + 2] * aW.w;
            vec4 p = vec4(aPos, 1.0);
            vec4 q = vec4(dot(r0, p), dot(r1, p), dot(r2, p), 1.0);
            vec3 n = vec3(dot(r0.xyz, aNrm), dot(r1.xyz, aNrm), dot(r2.xyz, aNrm));
            vUV = aUV;
            vW = (uModel * q).xyz;
            vN = normalize((uModel * vec4(n, 0.0)).xyz);
            vC = mix(aCol, vec3(1.25, 0.10, 0.09), min(0.92, kan(uKan[0]) + kan(uKan[1]) + kan(uKan[2])));
            vM = uMat;
            gl_Position = uMVP * q;
        }
    """

    private val FRAME = arrayOf("uL", "uIn", "uCam", "uFl", "uFlC", "uFog", "uFogC", "uGaz", "uBul")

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
        uniform sampler2D uSh;
        uniform sampler2D uAo;
        uniform mat4 uShM;
        uniform float uShOn;
        uniform float uShN;
        uniform vec2 uMapS;
        uniform float uInH;
        uniform vec3 uSun;
        uniform vec4 uBlob;
        uniform vec4 uFl;
        uniform vec3 uFlC;
        // Sis: başlangıç, bitiş, en çok; rengi; zehirli gazın ortası, yarıçapı ve koyuluğu
        uniform vec3 uFog;
        uniform vec3 uFogC;
        uniform vec4 uGaz;
        // Yerde gezen bulut gölgesi: kayma ve koyuluk
        uniform vec3 uBul;
        // Fotoğraf gibi ışık (doğrusal renk, film eğrisi): 1 açık; toprak ve kum dokuları
        #ifndef GER
        uniform float uGer;
        #endif
        uniform sampler2D uTop;
        uniform sampler2D uKum;
        #ifndef KIND
        // Silah kaplaması: desen ve sıklığı (0: kapalı)
        uniform sampler2D uDesen;
        uniform float uKap;
        #endif
        varying vec3 vW;
        varying vec3 vN;
        varying vec3 vC;
        varying float vM;
        varying vec2 vUV;
        float hash(vec2 p) { return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453); }
        float hash3(vec3 p) { return fract(sin(dot(p, vec3(127.1, 311.7, 74.7))) * 43758.5453); }
        float vnoise(vec2 p) {
            vec2 i = floor(p);
            vec2 f = fract(p);
            f = f * f * (3.0 - 2.0 * f);
            return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), f.x), mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), f.x), f.y);
        }
        float depthAt(vec2 p) { return dot(texture2D(uSh, p).rgb, vec3(1.0, 1.0 / 255.0, 1.0 / 65025.0)); }
        // Güneş gölgesi: bir kez çizilen derinlik resminden, kenarı yumuşatılmış
        float shadow(vec3 p) {
            vec3 q = (uShM * vec4(p, 1.0)).xyz * 0.5 + 0.5;
            // Haritanın dışı (dağlar) gölge resminde yok: güneşli sayılır
            vec2 o = abs(q.xy - 0.5);
            float rim = max(o.x, o.y);
            if (rim > 0.499 || q.z > 0.9999) return 1.0;
            float z = q.z - 0.0007;
            vec2 t = q.xy * uShN - 0.5;
            vec2 f = fract(t);
            vec2 b = (floor(t) + 0.5) / uShN;
            float e = 1.0 / uShN;
            float a = mix(step(z, depthAt(b)), step(z, depthAt(b + vec2(e, 0.0))), f.x);
            float c = mix(step(z, depthAt(b + vec2(0.0, e))), step(z, depthAt(b + vec2(e, e))), f.x);
            return max(mix(max(mix(a, c, f.y), 1.0 - uShOn), 1.0, smoothstep(0.46, 0.499, rim)), 0.0);
        }
        vec3 skyCol(float h) {
            return mix(vec3(0.30, 0.29, 0.28), mix(vec3(0.84, 0.89, 0.95), vec3(0.30, 0.50, 0.80), sqrt(clamp(h, 0.0, 1.0))), smoothstep(-0.06, 0.10, h));
        }
        void main() {
            vec3 base = vC * uTint.rgb;
            vec3 n = normalize(vN);
            #ifdef KIND
            float m = KIND;
            #else
            float m = floor(vM + 0.5);
            #endif
            float spec = 0.0;
            float refl = 0.0;
            float leaf = 0.0;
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
            if (m == 16.0) { gl_FragColor = vec4(texture2D(uTex, vUV).rgb * vC * uTint.rgb, 1.0); return; }
            if (m == 17.0) {
                float r = length((vW.xz - uBlob.xy) / uBlob.z);
                gl_FragColor = vec4(0.0, 0.0, 0.0, uBlob.w * (1.0 - smoothstep(0.15, 1.0, r)));
                return;
            }
            if (m == 12.0 || m == 18.0) {
                base = texture2D(uTex, vUV, -0.5).rgb;
                #ifndef KIND
                // Desenin üstünde silahın kendi çizgileri, yivleri ve gölgesi kalır
                if (uKap > 0.0) base = texture2D(uDesen, vUV * uKap, -0.5).rgb * (0.18 + 1.1 * sqrt(dot(base, vec3(0.30, 0.59, 0.11))));
                #endif
                base *= uTint.rgb * 1.25;
                spec = 0.35;
                // Boyalı yüzey; koyu mavi cam göğü daha çok yansıtır
                if (m == 18.0) {
                    // uTint.a: yüzeyin parlaklığı (boya 1, bez ve lastik 0'a yakın, cam 3); eksi: yanmış enkaz
                    float pk = uTint.a;
                    if (pk < 0.0) {
                        float yn = vnoise(vUV * 21.0) * 0.40 + vnoise(vUV * 58.0 + 3.7) * 0.27 + vnoise(vUV * 151.0 + 8.1) * 0.19 + vnoise(vUV * 390.0) * 0.14;
                        float is = dot(base, vec3(0.333));
                        base = mix(vec3(0.045, 0.042, 0.040), mix(vec3(0.27, 0.140, 0.075), vec3(0.36, 0.34, 0.32), smoothstep(0.58, 0.82, yn)), smoothstep(0.34, 0.68, yn) * 0.8) * (0.55 + 0.9 * is);
                        spec = 0.04;
                    } else {
                        spec = 0.35 * pk;
                        refl = min(0.45, 0.10 * pk + 0.30 * pk * smoothstep(1.25, 1.6, base.b / max(base.r, 0.01)) * (1.0 - step(0.26, base.b)));
                        // Yakından bakınca boyada toz ve ince pürüz
                        if (uGer > 0.5 && pk < 2.0) base *= mix(0.80 + 0.342 * texture2D(uKum, vUV * 6.0).g, 1.0, min(pk, 1.0) * 0.5);
                    }
                    base *= vC.r;
                    // Bez ve lastik mat: gökyüzünü yansıtmaz
                    refl *= vC.r * step(0.15, pk);
                }
            } else if (m == 14.0 || m == 22.0) {
                base = texture2D(uTex, vUV, -0.5).rgb * vC * uTint.rgb * (uGer > 0.5 ? 1.08 : 1.3);
                spec = 0.06;
                if (m == 22.0 && uGer > 0.5) {
                    // Yalnız yerinde duran parçalar (22). Düz boyalı yüzeylerde kir, pürüz ve leke: iki boyda fotoğraf ayrıntısı
                    vec3 an = abs(n);
                    vec2 uv = an.y > 0.6 ? vW.xz : (an.x > an.z ? vW.zy : vW.xy);
                    float d1 = texture2D(uKum, uv * 0.83).g;
                    float d2 = texture2D(uTop, uv * 0.19 + 0.3).g;
                    base *= mix(1.0, (0.76 + 0.41 * d1) * (0.80 + 0.59 * d2), uGer > 1.5 ? 0.30 : 1.0);
                }
            }
            #ifndef DOLU
            // Yaprak: delikli olduğu için ayrı programda
            else if (m == 15.0) {
                vec4 t = texture2D(uTex, vUV, -0.5);
                if (t.a < 0.4) discard;
                base = t.rgb * vC * uTint.rgb * (uGer > 0.5 ? 1.0 : 1.25);
                leaf = 1.0;
            }
            // Şelale: aşağı akan köpüklü su telleri; kenarları parça parça
            else if (m == 23.0) {
                vec2 q = vC.rg * uTint.rg;
                float a1 = texture2D(uTex, vec2(vUV.x * 1.3, vUV.y - uBlob.x * 60.0)).r;
                float a2 = texture2D(uTex, vec2(vUV.x * 3.1 + 0.4, vUV.y * 1.7 - uBlob.x * 90.0)).g;
                float tel = a1 * 0.6 + a2 * 0.55 - 0.575;
                if (q.g + tel * 2.2 < 0.22) discard;
                base = mix(vec3(0.16, 0.30, 0.36), vec3(0.74, 0.80, 0.83), clamp(q.r * 0.75 + tel * 2.6, 0.0, 1.0));
                spec = 0.25;
            }
            #endif
            else if (m == 20.0) {
                // Ada zemini: çimen, toprak ve kum fotoğrafları; köşe rengi (toprak, kum, parlaklık). İkinci büyük örnek tekrarı gizler
                // Bölgeli adada uv kar (1..2: buz) ve çöl ağırlığını 1000 fazlasıyla taşır; doku yeri dünya konumundandır
                vec3 q = vC * uTint.rgb;
                vec2 zu = vUV;
                float kar = 0.0;
                float col6 = 0.0;
                if (vUV.x > 500.0) { zu = vW.xz * 0.25; kar = vUV.x - 1000.0; col6 = vUV.y - 1000.0; }
                vec3 c1 = texture2D(uTex, zu * 1.37, -0.4).rgb;
                vec3 c2 = texture2D(uTex, zu * 0.173 + 0.37).rgb;
                float buyuk = c2.g * 1.9 + 0.36;
                float cl = c1.g;
                float kuru = smoothstep(0.30, 0.42, c2.r);
                vec3 cim = mix(c1, c1 * vec3(1.14, 1.00, 0.92), kuru) * buyuk * 0.90;
                // Bölge kenarında çimen önce sararır, karlı yana doğru kırağı tutar
                cim = mix(cim, vec3(dot(cim, vec3(0.42, 0.46, 0.12))) * vec3(1.42, 1.16, 0.66), smoothstep(0.02, 0.45, col6 + (c2.g - 0.33) * 0.5) * 0.85);
                cim = mix(cim, vec3(dot(cim, vec3(0.33))) * vec3(1.02, 1.06, 1.10) + 0.05, smoothstep(0.02, 0.45, kar + (c2.g - 0.33) * 0.5) * 0.70);
                base = cim;
                if (col6 > 0.03) {
                    vec3 k1 = texture2D(uKum, zu * 0.71, -0.4).rgb;
                    float k2 = texture2D(uKum, zu * 0.093 + 0.21).g;
                    float dalga = sin((vW.x * 0.8 + vW.z * 0.45) * 5.0 + k2 * 60.0 + k1.g * 3.0) * 0.045;
                    base = mix(base, k1 * vec3(0.98, 0.80, 0.56) * (0.42 + 1.02 * k2 + dalga), smoothstep(0.36, 0.64, col6 + (k1.g - 0.585) * 0.9 + (k2 - 0.585) * 1.6 * (1.15 - col6)));
                }
                // Toprak ve kum yalnız bulundukları yerde okunur
                if (q.r > 0.06) {
                    vec3 t1 = texture2D(uTop, zu * 1.21, -0.4).rgb;
                    base = mix(base, t1 * (0.62 + 1.05 * c2.g), smoothstep(0.38, 0.62, q.r + (t1.g - cl) * 0.8));
                }
                if (q.g > 0.06) {
                    vec3 k1 = texture2D(uKum, zu * 1.13).rgb;
                    base = mix(base, k1 * (0.80 + 0.55 * c2.g), smoothstep(0.36, 0.64, q.g + (k1.g - cl - 0.2) * 0.7));
                }
                if (kar > 0.03) {
                    float k1 = texture2D(uKum, zu * 0.83).g;
                    float k2 = texture2D(uKum, zu * 0.107 + 0.4).g;
                    vec3 ak = vec3(0.780, 0.825, 0.890) * (0.46 + 0.50 * k1 + 0.42 * k2);
                    base = mix(base, ak, smoothstep(0.34, 0.66, min(kar, 1.0) + (k1 - 0.585) * 0.8 + (k2 - 0.585) * 1.9 * (1.15 - min(kar, 1.0)) - q.r * 0.42 - q.g * 0.5));
                    // Donmuş göl: koyu mavi buz, beyaz çatlaklar, üstünde savrulmuş kar
                    float bz = smoothstep(0.35, 0.65, kar - 1.0 + (k2 - 0.585) * 1.4);
                    if (bz > 0.0) {
                        float ct = texture2D(uTop, zu * 0.052, -1.0).g;
                        float ince = 1.0 - smoothstep(0.0, 0.016, abs(ct - 0.335));
                        vec3 buz = mix(vec3(0.115, 0.240, 0.320) * (0.55 + 0.8 * k2), vec3(0.50, 0.60, 0.68), ince * 0.55);
                        base = mix(base, buz, bz);
                        spec = 0.7 * bz;
                        refl = 0.10 * bz;
                    }
                }
                base *= q.b;
                // Suyun kıyıda bıraktığı ıslak kum
                float islak = 1.0 - smoothstep(-1.05, -0.55, vW.y);
                base *= mix(1.0, 0.62, islak);
                spec = max(spec, 0.25 * islak);
            } else if (m == 13.0) {
                // Harita dokusu: yüzeyin yönüne göre dünya koordinatından doku koordinatı
                vec3 an = abs(n);
                vec2 uv = an.y > 0.5 ? vW.xz : (an.x > 0.5 ? vec2(vW.z, -vW.y) : vec2(vW.x, -vW.y));
                uv /= uTS;
                base = texture2D(uTex, uv, -0.4).rgb;
                if (uTS < 10.0) {
                    // Kabartma (ışık yönünde ikinci örnek) ve büyük ölçekli leke: döşeme tekrarı belli olmasın
                    float e = dot(base - texture2D(uTex, uv + vec2(0.004, -0.003), -0.4).rgb, vec3(0.6));
                    float mac = dot(texture2D(uTex, uv * 0.137 + 0.31).rgb, vec3(0.333));
                    base *= (1.0 + 1.6 * e) * (0.72 + 0.62 * mac);
                }
                base *= vC * 1.55;
                spec = 0.08;
            } else if (m == 19.0) {
                // Deniz: iki yönde kayan dalga eğimi, gökyüzü yansıması
                vec2 w = texture2D(uTex, vUV + uBlob.xy).rg + texture2D(uTex, vUV * 2.3 - uBlob.yx * 1.6).rg * 0.6 - 0.8;
                n = normalize(vec3(-w.x * 0.42, 1.0, -w.y * 0.42));
                base = vec3(0.045, 0.125, 0.150);
                spec = 0.9;
                refl = 0.04;
            } else if (m == 21.0) {
                // Ada çevresindeki deniz: köşe rengi (sığlık, köpük); kıyıda turkuaz, açıkta lacivert, kumsalda kayan köpük
                vec2 q = vC.rg * uTint.rg;
                vec2 w1 = texture2D(uTex, vUV + uBlob.xy).rg;
                vec2 w = w1 + texture2D(uTex, vUV * 2.3 - uBlob.yx * 1.6).rg * 0.6 - 0.8;
                vec2 w3 = texture2D(uTex, vUV * 0.13 + uBlob.yx * 0.2).rg;
                float dl = clamp(length(uCam - vW) / 260.0, 0.0, 1.0);
                n = normalize(vec3(-w.x * mix(0.42, 0.16, dl), 1.0, -w.y * mix(0.42, 0.16, dl)));
                base = mix(vec3(0.016, 0.088, 0.170), vec3(0.030, 0.225, 0.270), smoothstep(0.02, 0.45, q.r + (w3.x - 0.5) * 0.06));
                base = mix(base, vec3(0.200, 0.400, 0.340), smoothstep(0.45, 1.0, q.r));
                float kop = smoothstep(0.62, 0.95, q.g * 0.95 + (w1.x - 0.5) * 0.9 + (w3.y - 0.5) * 0.5);
                base = mix(base, vec3(0.62, 0.66, 0.66), kop * 0.85);
                spec = 0.8 * (1.0 - kop);
                refl = 0.03 * (1.0 - kop);
            } else if (m == 1.0) {
                vec2 uv = vW.xz / 0.6;
                vec2 f = fract(uv);
                float grout = step(0.035, min(f.x, f.y));
                base *= mix(0.55, 0.86 + 0.10 * hash(floor(uv)), grout) * (0.90 + 0.14 * vnoise(vW.xz * 5.0));
                spec = 0.25 * grout;
            } else if (m == 2.0) {
                base *= 0.94 + 0.06 * hash(floor(vW.xy * 30.0) + floor(vW.zy * 30.0));
                if (vW.y < 0.12) base = vec3(0.25, 0.24, 0.23);
                else if (vW.y > 1.0 && vW.y < 1.04) base *= 0.8;
            } else if (m == 3.0) {
                // Ahşap: uzun eksen boyunca ince damar
                vec3 a3 = abs(n);
                vec2 w = a3.y > 0.5 ? vW.xz : (a3.x > 0.5 ? vW.zy : vW.xy);
                float g = vnoise(vec2(w.x * 2.2, w.y * 46.0)) * 0.6 + vnoise(vec2(w.x * 7.0, w.y * 150.0)) * 0.4;
                base *= 0.66 + 0.55 * g;
                spec = 0.15;
            } else if (m == 5.0) {
                base *= 0.8 + 0.3 * hash(floor(vW.xz * 45.0));
            } else if (m == 6.0) {
                vec2 f = fract(vW.xz / 0.6);
                base *= mix(0.7, 1.0, step(0.03, min(f.x, f.y)));
            } else if (m == 8.0) {
                spec = 0.9;
                refl = 0.35;
            } else if (m == 9.0) {
                spec = 0.6;
            }
            // Yakından bakınca yüzeyde ince pürüz görünsün: doku büyüdükçe bulanıklaşmaz (yalnız yerinde duran parçalar)
            float us = length(uCam - vW);
            if (us < 9.0 && (m == 13.0 || m == 20.0 || m == 22.0)) {
                vec3 ad = abs(n);
                vec2 du = ad.y > 0.6 ? vW.xz : (ad.x > ad.z ? vW.zy : vW.xy);
                base *= 1.0 + (texture2D(uKum, du * 1.9).g * 1.715 - 1.0) * (uGer > 1.5 ? 0.28 : 0.5) * (1.0 - smoothstep(2.0, 9.0, us));
            }
            if (uGer > 1.5) base = base * base * 0.70;
            else if (uGer > 0.5) base = min(base * base, vec3(1.0));
            vec3 V = normalize(uCam - vW);
            // Kafenin içi tavan lambalarıyla, dışarısı güneş ve gökyüzüyle aydınlanır
            #ifdef ACIK
            float inside = 0.0;
            #else
            float inside = step(uIn.x, vW.x) * step(vW.x, uIn.z) * step(uIn.y, vW.z) * step(vW.z, uIn.w) * step(vW.y, uInH);
            #endif
            float ndl = max(dot(n, uSun), 0.0);
            if (leaf > 0.5) ndl = clamp((dot(n, uSun) + 0.6) / 1.6, 0.0, 1.0);
            float sh = ndl > 0.0 ? ((m == 21.0 || m == 19.0 && (vW.z < -10.0 || vW.x < 0.0 || vW.x > uMapS.x)) ? 1.0 : shadow(vW + n * 0.05)) : 0.0;
            if (uBul.z > 0.0 && sh > 0.0) {
                vec2 q = vW.xz * 0.0135 + uBul.xy;
                q += 0.9 * sin(q.yx * 1.3);
                float bl = sin(q.x) * sin(q.y) + 0.35 * sin(q.x * 2.7 + q.y * 1.9);
                sh *= 1.0 - uBul.z * smoothstep(0.15, 0.75, bl);
            }
            vec3 sunL = vec3(1.12, 1.0, 0.83) * ndl * sh;
            vec3 col;
            #ifndef ACIK
            if (inside > 0.5) {
                float lit = 0.3 + 0.14 * (n.y * 0.5 + 0.5) + 0.55 * max(-n.y, 0.0);
                float sp = 0.0;
                for (int i = 0; i < 8; i++) {
                    vec3 L = uL[i] - vW;
                    float d2 = dot(L, L);
                    vec3 l = L * inversesqrt(d2);
                    float att = 1.0 / (1.0 + 0.09 * d2);
                    lit += max(dot(n, l), 0.0) * att * 1.5;
                    if (spec > 0.0) sp += pow(max(dot(n, normalize(l + V)), 0.0), 40.0) * att;
                }
                // Gözün alışması: çok lambalı yerler bembeyaz patlamasın
                lit = 1.22 * (1.0 - exp(-lit * 0.62));
                // Eşyaların dibi ve duvar kenarları hafif karanlık kalır: hiçbir şey havada durmaz
                float ai = texture2D(uAo, (vW.xz + n.xz * 0.3) / uMapS).r;
                lit *= mix(0.52 + 0.55 * ai, 1.0, clamp(vW.y / 1.6, 0.0, 1.0));
                if (m == 13.0 && abs(n.y) < 0.5) {
                    if (vW.y < 0.11) base = vec3(0.13, 0.12, 0.11);
                    else if (uInH < 4.0 && vW.y < 1.0) base *= vec3(0.40, 0.42, 0.46);
                    else if (uInH < 4.0 && vW.y < 1.05) base = vec3(0.20, 0.20, 0.21);
                }
                if (uGer > 0.5) {
                    // Lamba altı: sıcak ışık, köşeler derin; pencereden giren güneş çok daha parlak
                    lit = lit * (0.55 + 0.75 * lit) * 1.75;
                    sunL *= 2.6;
                }
                col = base * (vec3(1.0, 0.97, 0.92) * lit + sunL * 0.7) + vec3(1.0, 0.97, 0.9) * sp * spec;
            } else
            #endif
            {
                float ao = texture2D(uAo, (vW.xz + n.xz * 0.45) / uMapS).r;
                ao = mix(ao, 1.0, clamp(vW.y / 5.0, 0.0, 1.0));
                vec3 amb = mix(vec3(0.52, 0.48, 0.44), vec3(0.60, 0.65, 0.74), n.y * 0.5 + 0.5) * (0.48 + 0.52 * ao);
                if (uGer > 0.5) {
                    // Gölgeler gökyüzünden mavi, yerden sıcak ışık alır; güneş gölgeden kat kat parlaktır
                    amb = mix(vec3(0.50, 0.43, 0.33), vec3(0.74, 0.88, 1.12), n.y * 0.5 + 0.5) * (0.25 + 0.75 * ao) * (uGer > 1.5 ? 1.2 : 1.0);
                    sunL = (uGer > 1.5 ? vec3(3.75, 3.12, 2.30) : vec3(3.35, 3.02, 2.50)) * ndl * sh * (leaf > 0.5 ? 0.62 : 1.0);
                    // Işığın yaprağın içinden geçmesi
                    if (leaf > 0.5) sunL += vec3(0.75, 0.80, 0.30) * sh * pow(max(dot(-V, uSun), 0.0), 3.0);
                }
                col = base * (amb + sunL);
                if (refl > 0.0) {
                    float fr = refl + (1.0 - refl) * pow(1.0 - max(dot(n, V), 0.0), 5.0) * 0.8;
                    vec3 gok = skyCol(reflect(-V, n).y);
                    if (uGer > 0.5) gok *= gok * 1.25;
                    col = mix(col, gok * (0.35 + 0.65 * ao), fr);
                }
                float sp = pow(max(dot(n, normalize(uSun + V)), 0.0), 48.0);
                col += vec3(1.0, 0.95, 0.85) * sp * spec * sh * (1.0 + uGer);
                float gd = length(vW.xz - uGaz.xy) - uGaz.z;
                col = mix(col, vec3(0.36, 0.44, 0.14) * (0.6 + 0.6 * dot(col, vec3(0.333))), smoothstep(-0.5, 7.0, gd) * uGaz.w * (1.0 - smoothstep(90.0, 400.0, gd)));
                if (uGer < 0.5) col = mix(col, uFogC, smoothstep(uFog.x, uFog.y, length(uCam - vW)) * uFog.z);
                else {
                    // Film eğrisi: parlak yerler yumuşakça söner, koyular derin kalır; hava uzaklaştıkça mavileşir
                    vec3 fg = uFogC * uFogC;
                    col = mix(col, fg, (1.0 - exp(-max(us - uFog.x, 0.0) * vec3(1.0, 1.15, 1.35) * 0.95 / uFog.y)) * uFog.z);
                }
            }
            // Namlu ateşi ve patlamanın çevreyi aydınlatması
            vec3 fl = uFl.xyz - vW;
            float fd = dot(fl, fl) + 0.0001;
            col += base * uFlC * (0.3 + 0.7 * max(dot(n, fl * inversesqrt(fd)), 0.0)) / (1.0 + fd * uFl.w);
            if (uGer > 0.5) {
                col = max(mix(vec3(dot(col, vec3(0.30, 0.59, 0.11))), col, uGer > 1.5 ? 1.10 : 0.80), 0.0) * (uGer > 1.5 ? 0.66 : 0.56);
                col = sqrt(clamp(col * (2.51 * col + 0.03) / (col * (2.43 * col + 0.59) + 0.14), 0.0, 1.0));
            }
            gl_FragColor = vec4(col, 1.0);
        }
    """

    // Gölge resmi: güneşten bakan derinlik (renge paketlenir)
    private val SH_VS = """
        uniform mat4 uMVP;
        attribute vec3 aPos;
        attribute vec2 aUV;
        varying vec2 vUV;
        void main() { vUV = aUV; gl_Position = uMVP * vec4(aPos, 1.0); }
    """
    private val SH_FS = """
        #ifdef GL_FRAGMENT_PRECISION_HIGH
        precision highp float;
        #else
        precision mediump float;
        #endif
        uniform sampler2D uTex;
        uniform float uLeaf;
        varying vec2 vUV;
        void main() {
            if (uLeaf > 0.5 && texture2D(uTex, vUV).a < 0.4) discard;
            vec3 e = fract(gl_FragCoord.z * vec3(1.0, 255.0, 65025.0));
            e -= e.yzz * vec3(1.0 / 255.0, 1.0 / 255.0, 0.0);
            gl_FragColor = vec4(e, 1.0);
        }
    """
    private val SKY_VS = """
        attribute vec2 aPos;
        uniform vec3 uF;
        uniform vec3 uR;
        uniform vec3 uU;
        varying vec3 vD;
        void main() { vD = uF + uR * aPos.x + uU * aPos.y; gl_Position = vec4(aPos, 1.0, 1.0); }
    """
    private val SKY_FS = """
        #ifdef GL_FRAGMENT_PRECISION_HIGH
        precision highp float;
        #else
        precision mediump float;
        #endif
        uniform sampler2D uTex;
        varying vec3 vD;
        void main() {
            vec3 d = normalize(vD);
            float u = atan(d.x, -d.z) / 6.2831853;
            float v = 1.0 - asin(clamp(d.y, 0.0, 1.0)) / 1.5707963;
            gl_FragColor = vec4(texture2D(uTex, vec2(fract(u), clamp(v, 0.002, 0.996))).rgb, 1.0);
        }
    """
    private val FX_VS = """
        uniform mat4 uMVP;
        attribute vec3 aPos;
        attribute vec2 aUV;
        attribute vec4 aCol;
        attribute float aAdd;
        varying vec2 vUV;
        varying vec4 vC;
        varying float vA;
        void main() { vUV = aUV; vC = aCol; vA = aAdd; gl_Position = uMVP * vec4(aPos, 1.0); }
    """
    private val FX_FS = """
        precision mediump float;
        uniform sampler2D uTex;
        varying vec2 vUV;
        varying vec4 vC;
        varying float vA;
        void main() {
            vec4 t = texture2D(uTex, vUV);
            float a = t.a * vC.a;
            gl_FragColor = vec4(t.rgb * vC.rgb * a, clamp(a, 0.0, 1.0) * (1.0 - vA));
        }
    """
    /** Mermi izleri: yüzeyin rengiyle çarpılır (orta gri = değişme yok); camda beyaz çatlaklar üste sürülür. */
    private val IZ_VS = """
        uniform mat4 uMVP;
        attribute vec3 aPos;
        attribute vec2 aUV;
        attribute float aK;
        varying vec3 vT;
        void main() { vT = vec3(aUV, aK); gl_Position = uMVP * vec4(aPos, 1.0); }
    """
    private val IZ_FS = """
        precision mediump float;
        uniform sampler2D uTex;
        uniform float uCam;
        varying vec3 vT;
        void main() {
            float t = texture2D(uTex, vT.xy).r;
            float w = clamp(t * 2.0 - 1.0, 0.0, 1.0) * 0.8;
            float b = clamp(1.0 - t * 2.0, 0.0, 1.0);
            gl_FragColor = uCam > 0.5 ? vec4(vec3(w * 0.92, w * 0.97, w) * vT.z, max(w, b) * vT.z) : vec4(vec3(mix(0.5, t, vT.z)), 1.0);
        }
    """
    private var izProg = 0
    private var izMvp = 0
    private var izCam = 0
    private var izTex = 0
    private var izVbo = 0
    private val izAt = IntArray(3)
    private val izOut = FloatArray(100 * Surfaces.QUAD)
    private val izBuf: FloatBuffer = ByteBuffer.allocateDirect(izOut.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
    private var fxProg = 0
    private var fxTex = 0
    private var fxVbo = 0
    private val fxBuf: FloatBuffer = ByteBuffer.allocateDirect(Fx.MAX_QUADS * 60 * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
    private var shellVbo = 0
    private var shellCount = 0

    private var skinProg = 0
    private var sMVP = 0
    private var sModel = 0
    private var sTint = 0
    private var sKan = 0
    private val noKan = FloatArray(12)
    private var sMat = 0
    private val soldierTex = IntArray(2)
    private var sB = 0
    private var skyProg = 0
    private var skyR = 0
    private var skyU = 0
    private var skyF = 0
    private var fxMvp = 0
    private var skyVbo = 0
    private var uBlobU = 0

    private var prog = 0
    private var aPos = 0
    private var aNrm = 0
    private var aCol = 0
    private var aMat = 0
    private var aUV = 0
    private var uMVP = 0
    private var uModel = 0
    private var uMatU = 0
    private var uKap = 0
    private var uTint = 0
    private var uEz = 0
    private var worldVbo = 0
    private var worldCount = 0
    private var cubeVbo = 0

    private val durus by lazy { Durus(soldier, game) }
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
        lensVbo = 0
        GLES20.glClearColor(0.62f, 0.72f, 0.86f, 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        aniso = if ((GLES20.glGetString(GLES20.GL_EXTENSIONS) ?: "").contains("texture_filter_anisotropic")) FloatArray(1).also { GLES20.glGetFloatv(0x84FF, it, 0) }[0].coerceIn(1f, 2f) else 1f
        // Genel program: silah, araç, düz renkli kutu; harita yüzeylerinin kendi programları var (makeShades)
        prog = link(VS, "#define DOLU\n$FS")
        shades.clear()
        plain = Shade(prog)
        aPos = GLES20.glGetAttribLocation(prog, "aPos")
        aNrm = GLES20.glGetAttribLocation(prog, "aNrm")
        aCol = GLES20.glGetAttribLocation(prog, "aCol")
        aMat = GLES20.glGetAttribLocation(prog, "aMat")
        aUV = GLES20.glGetAttribLocation(prog, "aUV")
        uMVP = GLES20.glGetUniformLocation(prog, "uMVP")
        uModel = GLES20.glGetUniformLocation(prog, "uModel")
        uMatU = GLES20.glGetUniformLocation(prog, "uMat")
        uKap = GLES20.glGetUniformLocation(prog, "uKap")
        uTint = GLES20.glGetUniformLocation(prog, "uTint")
        uEz = GLES20.glGetUniformLocation(prog, "uEz")
        uBlobU = GLES20.glGetUniformLocation(prog, "uBlob")
        fxProg = link(FX_VS, FX_FS)
        fxTex = texture(fxBmp, false)
        izProg = link(IZ_VS, IZ_FS)
        izMvp = GLES20.glGetUniformLocation(izProg, "uMVP")
        izCam = GLES20.glGetUniformLocation(izProg, "uCam")
        izAt[0] = GLES20.glGetAttribLocation(izProg, "aPos")
        izAt[1] = GLES20.glGetAttribLocation(izProg, "aUV")
        izAt[2] = GLES20.glGetAttribLocation(izProg, "aK")
        picture("tex/iz.png").let { izTex = texture(it, true); it.recycle() }
        val fid = IntArray(3)
        GLES20.glGenBuffers(3, fid, 0)
        izVbo = fid[2]
        fxVbo = fid[0]
        // Boş kovan: çap ve boy 1 birim, ağzı açık ve içi koyu
        val sm = MeshBuilder()
        sm.lathe(floatArrayOf(0.4f, 0.5f, 0.5f, 0.42f, 0.5f, 0.5f, 0.44f, 0.44f), floatArrayOf(0.5f, 0.48f, 0.44f, 0.40f, 0.35f, -0.2f, -0.32f, -0.5f), 8, 0xFFFFFF, -1f)
        sm.lathe(floatArrayOf(0f, 0.4f), floatArrayOf(0.495f, 0.5f), 8, 0xD0D0D0, -1f)
        sm.lathe(floatArrayOf(0.42f, 0f), floatArrayOf(-0.5f, -0.2f), 8, 0x181410, -1f)
        shellCount = sm.count
        shellVbo = upload(sm.buffer())
        fxMvp = GLES20.glGetUniformLocation(fxProg, "uMVP")
        skinProg = link(SKIN_VS, "#define DOLU\n#define KIND 14.0\n$FS")
        skinShade = Shade(skinProg)
        sMVP = GLES20.glGetUniformLocation(skinProg, "uMVP")
        sModel = GLES20.glGetUniformLocation(skinProg, "uModel")
        sTint = GLES20.glGetUniformLocation(skinProg, "uTint")
        sMat = GLES20.glGetUniformLocation(skinProg, "uMat")
        sB = GLES20.glGetUniformLocation(skinProg, "uB")
        sKan = GLES20.glGetUniformLocation(skinProg, "uKan")
        armKey = null
        skyProg = link(SKY_VS, SKY_FS)
        skyR = GLES20.glGetUniformLocation(skyProg, "uR")
        skyU = GLES20.glGetUniformLocation(skyProg, "uU")
        skyF = GLES20.glGetUniformLocation(skyProg, "uF")
        val sq = ByteBuffer.allocateDirect(6 * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        sq.put(floatArrayOf(-1f, -1f, 3f, -1f, -1f, 3f))
        sq.position(0)
        skyVbo = upload(sq)

        val cube = MeshBuilder()
        cube.box(-0.5f, -0.5f, -0.5f, 0.5f, 0.5f, 0.5f, 0xFFFFFF, -1f)
        cubeVbo = upload(cube.buffer())
        // Silah modelleri ve dokuları
        for (m in gunModels.toList() + propModels.toList() + nadeModels + opticModels + gozModels + bombModel + airModels) {
            if (m == null) continue
            for (part in m.parts) {
                part.vbo = upload(part.data)
                part.index?.let {
                    val id = IntArray(1)
                    GLES20.glGenBuffers(1, id, 0)
                    part.ibo = id[0]
                    GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, part.ibo)
                    GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, it.capacity() * 2, it, GLES20.GL_STATIC_DRAW)
                    GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
                }
            }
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
        // Askerlerin kumaş ve teçhizat dokusu (araclar/asker_giysi.py): mavi takım, kırmızı takım
        for (k in 0..1) picture(if (k == 0) "models/asker.jpg" else "models/asker2.jpg").let { soldierTex[k] = texture(it, true); it.recycle() }
        // Ekran kartı baştan kurulunca seçili kaplama ve kıyafet yeniden yüklenir
        skinTex = 0; skinNow = 0; kits.clear(); kitNow = 0
        // Asker: köşeler ve üçgen listesi sabit, kemikler ekran kartında uygulanır
        val ids = IntArray(6)
        GLES20.glGenBuffers(6, ids, 0)
        armVbo = ids[3]
        skinVbo[0] = ids[0]
        skinIbo[0] = ids[1]
        armIbo = ids[2]
        skinVbo[1] = ids[4]
        skinIbo[1] = ids[5]
        val ab = ByteBuffer.allocateDirect(arms.indices.size * 2).order(ByteOrder.nativeOrder()).asShortBuffer()
        ab.put(arms.indices)
        ab.position(0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, armIbo)
        GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, arms.indices.size * 2, ab, GLES20.GL_STATIC_DRAW)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, armVbo)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, arms.nv * 10 * 4, null, GLES20.GL_DYNAMIC_DRAW)
        for (k in 0..1) {
            val s = if (k == 0) soldier else soldier2
            upload(s, skinVbo[k], skinIbo[k])
        }
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
        // Bağlam yeni: eski harita kaynakları zaten yok oldu
        mapTex.clear()
        mapBuf.clear()
        shTex = 0
        shIds.fill(0)
        loadMap(game.world)
        lastNanos = 0L
    }

    /** Haritanın dokularını, köşelerini, gölgesini ekran kartına yükler; önceki haritanınkileri siler. */
    private fun loadMap(world: World) {
        if (mapTex.isNotEmpty()) GLES20.glDeleteTextures(mapTex.size, mapTex.toIntArray(), 0)
        if (mapBuf.isNotEmpty()) GLES20.glDeleteBuffers(mapBuf.size, mapBuf.toIntArray(), 0)
        mapTex.clear()
        mapBuf.clear()
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        texFiles = world.data?.TEX ?: TEX_FILES
        texScale = world.data?.TEX_SCALE ?: TEX_SCALE
        texStart = IntArray(texFiles.size)
        texCount = IntArray(texFiles.size)
        val data = MeshBuilder()
        // Önce düz renkli kutular, sonra her doku için ayrı bir parça (tek tamponda)
        for (b in world.boxes) if (b.mat < 19.5f) data.box(b.x0, b.y0, b.z0, b.x1, b.y1, b.z1, b.color, b.mat)
        worldPlain = data.count
        for (t in texFiles.indices) {
            texStart[t] = data.count
            for (b in world.boxes) if (b.mat > 19.5f && (b.mat - 20f + 0.5f).toInt() == t) data.box(b.x0, b.y0, b.z0, b.x1, b.y1, b.z1, b.color, 13f)
            texCount[t] = data.count - texStart[t]
        }
        worldCount = data.count
        val own = HashMap<String, Int>()
        fun load(name: String, file: String, mip: Boolean = true): Int {
            val b = picture("tex/$file", mip && file.endsWith(".jpg"))
            val id = texture(b, mip, mip)
            b.recycle()
            own[name] = id
            mapTex.add(id)
            return id
        }
        worldTex = IntArray(texFiles.size) { load(texFiles[it], texFiles[it] + ".jpg") }
        worldVbo = upload(data.buffer())
        mapBuf.add(worldVbo)
        lightArr.fill(0f)
        for (i in 0 until min(8, world.lights.size)) {
            lightArr[i * 3] = world.lights[i][0]
            lightArr[i * 3 + 1] = world.lights[i][1]
            lightArr[i * 3 + 2] = world.lights[i][2]
        }
        // Sokak parçaları, gökyüzü, köşe karartması ve güneş gölgesi
        surfaces.city.clear()
        val meshOf = HashMap<CityPart, HitMesh>()
        fun give(c: CityPart) {
            val twin = c.twin
            if (twin != null) {
                c.vbo = twin.vbo; c.ibo = twin.ibo; c.texId = twin.texId
                if (Surfaces.wants(c.flag)) meshOf[twin]?.let { surfaces.city.add(it.at(c.ox, c.oz)) }
                return
            }
            val d = c.data!!
            if (Surfaces.wants(c.flag) && c.index != null) surfaces.city.add(HitMesh.of(c).also { meshOf[c] = it })
            c.vbo = if (d is FloatBuffer) upload(d) else buffer(GLES20.GL_ARRAY_BUFFER, d as ByteBuffer)
            mapBuf.add(c.vbo)
            c.index?.let { c.ibo = buffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, it as ByteBuffer); mapBuf.add(c.ibo) }
            c.texId = own[c.tex] ?: load(c.tex, c.tex + if (c.tex.startsWith("yaprak") || c.tex.startsWith("isaret")) ".png" else ".jpg")
        }
        skyTex = load("sky", "sky2.jpg", false)
        // Zehirli Ada fotoğraf gibi ışıklanır: toprak ve kum dokuları 3. ve 4. birimde durur
        val real = world.isle
        val topTex = load("toprak5", "toprak5.jpg")
        val kumTex = load("kum5", "kum5.jpg")
        cityParts = ModelLoader.loadCity(app, CITY[world.id]) { give(it) }.toTypedArray()
        cityOrder = arrayOfNulls(cityParts.size)
        cityN = 0
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
        aoTex = makeAo(world)
        mapTex.add(aoTex)
        val shN = shadowStart(world)
        mapTex.add(shTex)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, shTex)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE2)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, aoTex)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE3)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, topTex)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE4)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, kumTex)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        makeShades(world)
        for (sh in shadeList) {
            val pr = sh.prog
            GLES20.glUseProgram(pr)
            GLES20.glUniform1i(GLES20.glGetUniformLocation(pr, "uTex"), 0)
            GLES20.glUniform1i(GLES20.glGetUniformLocation(pr, "uSh"), 1)
            GLES20.glUniform1i(GLES20.glGetUniformLocation(pr, "uAo"), 2)
            GLES20.glUniform3f(GLES20.glGetUniformLocation(pr, "uSun"), SUN[0], SUN[1], SUN[2])
            GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(pr, "uShM"), 1, false, shMat, 0)
            GLES20.glUniform1f(GLES20.glGetUniformLocation(pr, "uShOn"), shOn)
            GLES20.glUniform1f(GLES20.glGetUniformLocation(pr, "uGer"), if (real) 1f else 2f)
            GLES20.glUniform1i(GLES20.glGetUniformLocation(pr, "uTop"), 3)
            GLES20.glUniform1i(GLES20.glGetUniformLocation(pr, "uDesen"), 5)
            GLES20.glUniform1i(GLES20.glGetUniformLocation(pr, "uKum"), 4)
            GLES20.glUniform1f(GLES20.glGetUniformLocation(pr, "uShN"), shN.toFloat())
            GLES20.glUniform2f(GLES20.glGetUniformLocation(pr, "uMapS"), world.W, world.D)
            GLES20.glUniform1f(GLES20.glGetUniformLocation(pr, "uInH"), world.indoor[4])
        }
        GLES20.glUseProgram(prog)
        mapWorld = world
        game.mapReady = true
    }

    private fun buffer(target: Int, b: ByteBuffer): Int {
        val ids = IntArray(1)
        GLES20.glGenBuffers(1, ids, 0)
        GLES20.glBindBuffer(target, ids[0])
        GLES20.glBufferData(target, b.capacity(), b, GLES20.GL_STATIC_DRAW)
        return ids[0]
    }

    /** Kurulmuş, yere düşmüş ya da sırtta taşınan bomba; kullanan varsa onun elinde çizilir. */
    private fun drawBomb() {
        val b = game.bomb
        if (b.user?.alive == true) return
        Matrix.setIdentityM(model, 0)
        when (b.state) {
            Bomb.PLANTED, Bomb.DROPPED, Bomb.DEFUSED -> {
                drawDisc(b.x, b.y + 0.011f, b.z, 0.34f, 0.5f)
                val k = if (b.state == Bomb.PLANTED) b.settle * b.settle else 0f
                Matrix.setIdentityM(model, 0)
                Matrix.translateM(model, 0, b.x - sin(b.yaw) * 0.08f * k, b.y + 0.004f + 0.17f * k, b.z + cos(b.yaw) * 0.08f * k)
                Matrix.rotateM(model, 0, -Math.toDegrees(b.yaw.toDouble()).toFloat(), 0f, 1f, 0f)
                Matrix.scaleM(model, 0, 1.1f, 1.1f, 1.1f)
            }
            Bomb.CARRIED -> {
                val f = b.carrier ?: return
                if (!f.alive || f === game.player && game.spec == null || f === game.spec && game.specInside) return
                if (!inView(f.x, f.y + 1.2f, f.z, 0.6f)) return
                // Taşıyanın sırtında
                Matrix.translateM(model, 0, f.x - sin(f.yaw) * 0.17f, f.y + f.height * 0.70f, f.z + cos(f.yaw) * 0.17f)
                Matrix.rotateM(model, 0, -Math.toDegrees(f.yaw.toDouble()).toFloat(), 0f, 1f, 0f)
                Matrix.rotateM(model, 0, 90f, 1f, 0f, 0f)
            }
            else -> return
        }
        drawBombModel(vp, 1f)
    }

    private val PLANT_CODE = intArrayOf(7, 3, 5, 1, 9, 0)
    private val DEFUSE_CODE = intArrayOf(0, 9, 1, 5, 3, 7)
    private val shown = IntArray(6)

    /** Bombayı geçerli model matrisinde çizer: kopan kablolar, lamba ve ekrandaki rakamlar oyunun durumundan gelir. */
    private fun drawBombModel(viewProj: FloatArray, bright: Float) {
        val b = game.bomb
        val using = b.user != null
        val planting = using && b.state == Bomb.CARRIED
        val t = b.useT
        var cut = if (b.state == Bomb.DEFUSED) 4 else 0
        var typed = 0
        var press = false
        if (using) {
            for (k in if (planting) Game.PLANT_KEYS else Game.DEFUSE_KEYS) if (t >= k) { typed++; press = t - k < 0.12f }
            if (!planting) for (k in Game.WIRE_CUTS) if (t >= k) cut++
        }
        // Ekran: tuşlanan şifre, kuruluyken kalan saniye
        var n = 0
        if (using && typed > 0 && (planting || t < Game.DEFUSE_KEYS.last() + 0.5f)) {
            val code = if (planting) PLANT_CODE else DEFUSE_CODE
            n = min(typed, 6)
            for (i in 0 until n) shown[i] = code[i]
        } else if (b.state == Bomb.PLANTED || b.state == Bomb.DEFUSED) {
            val s = kotlin.math.ceil(b.fuse).toInt().coerceIn(0, 99)
            n = 2
            shown[0] = s / 10
            shown[1] = s % 10
        }
        val green = b.state == Bomb.DEFUSED || press
        val lit = green || b.state == Bomb.PLANTED && b.blink > 0f
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, bombModel.tex)
        setModel(model, viewProj)
        for (p in bombModel.parts) {
            val m = p.mat
            if (m >= 100 || m in 30..33 && m - 30 < cut || m in 40..43 && m - 40 >= cut) continue
            bindTexVbo(p.vbo)
            if (m == 50 && lit) {
                GLES20.glUniform1f(uMatU, 10f)
                if (green) GLES20.glUniform4f(uTint, 0.25f, 0.95f, 0.35f, 1f) else GLES20.glUniform4f(uTint, 1f, 0.16f, 0.1f, 1f)
            } else {
                GLES20.glUniform1f(uMatU, 12f)
                val k = if (m == 50) bright * 0.35f else bright
                GLES20.glUniform4f(uTint, k, k, k, 1f)
            }
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, p.count)
        }
        GLES20.glUniform1f(uMatU, 10f)
        GLES20.glUniform4f(uTint, 1f, 0.2f, 0.12f, 1f)
        for (i in 0 until n) {
            val p = bombDigits[shown[i]] ?: continue
            System.arraycopy(model, 0, tmp, 0, 16)
            // Ekranın ortası: araclar/handpose.py BOX
            Matrix.translateM(tmp, 0, -0.038f + (i - (n - 1) * 0.5f) * 0.0142f, 0.0682f, -0.034f)
            setModel(tmp, viewProj)
            bindTexVbo(p.vbo)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, p.count)
        }
        bindVbo(cubeVbo)
    }

    /** Kendi elinde bomba: sol el tutar, sağ el tuşlara basar ya da kabloları koparır (araclar/handpose.py). */
    private fun drawBombView() {
        val b = game.bomb
        val planting = b.state == Bomb.CARRIED
        val t = b.useT
        val end = if (planting) Game.PLANT_TIME else Game.DEFUSE_TIME
        val clip = arms.clips[if (planting) "fp_plant" else "fp_defuse"] ?: return
        // Başta aşağıdan ele gelir, sonunda yere bırakılır
        val low = max(1f - smooth((t / 0.35f).coerceIn(0f, 1f)), smooth(((t - end + 0.4f) / 0.4f).coerceIn(0f, 1f)))
        Matrix.multiplyMM(vpVm, 0, projVm, 0, view, 0)
        System.arraycopy(camWorld, 0, model, 0, 16)
        Matrix.translateM(model, 0, -0.01f + sin(t * 1.7f) * 0.0015f, -0.055f + sin(t * 2.3f) * 0.0015f - 0.30f * low, -0.37f - 0.05f * low)
        Matrix.rotateM(model, 0, 50f - 25f * low, 1f, 0f, 0f)
        System.arraycopy(model, 0, armModel, 0, 16)
        drawArms(clip, null, t)
        drawBombModel(vpVm, 1.15f)
    }

    /** Eğik bakışta netlik: 2 kat yeter (4 kat zayıf telefonu yavaşlatıyor), yoksa 1. */
    private var aniso = 1f

    private fun texture(b: Bitmap, mip: Boolean, sharp: Boolean = false): Int {
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, ids[0])
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, if (mip) GLES20.GL_LINEAR_MIPMAP_LINEAR else GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_REPEAT)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, if (mip) GLES20.GL_REPEAT else GLES20.GL_CLAMP_TO_EDGE)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, b, 0)
        if (mip) GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
        // Yere yatık bakılan dokular uzakta bulanıklaşmasın (destekleyen telefonlarda)
        if (sharp && aniso > 1f) GLES20.glTexParameterf(GLES20.GL_TEXTURE_2D, 0x84FE, aniso)
        return ids[0]
    }

    /** Kuş bakışı köşe karartması: her noktadan çevredeki duvarların göğü ne kadar kapattığı (25 cm aralık). */
    private fun makeAo(world: World): Int {
        // Dev haritada yarım metre aralık
        val s = if (world.W > 1000f) 1.6f else if (world.W > 200f) 2f else 4f
        val w = (world.W * s).toInt()
        val h = (world.D * s).toInt()
        val hg = FloatArray(w * h)
        for (b in world.solids) {
            if (b.y0 > 1.5f || b.y1 < 0.3f) continue
            val i0 = (b.x0 * s).toInt().coerceIn(0, w - 1)
            val i1 = (b.x1 * s - 0.01f).toInt().coerceIn(0, w - 1)
            val j0 = (b.z0 * s).toInt().coerceIn(0, h - 1)
            val j1 = (b.z1 * s - 0.01f).toInt().coerceIn(0, h - 1)
            for (j in j0..j1) for (i in i0..i1) hg[j * w + i] = max(hg[j * w + i], b.y1)
        }
        val dist = floatArrayOf(0.3f, 0.7f, 1.4f, 2.8f, 5.5f)
        val px = ByteBuffer.allocateDirect(w * h).order(ByteOrder.nativeOrder())
        // Bakılan yerler baştan hesaplanır; çevresi boş nokta hemen geçilir
        val ox = IntArray(60)
        val oz = IntArray(60)
        for (k in 0 until 60) {
            val a = k / 5 * 0.5236f + 0.2f
            ox[k] = kotlin.math.floor(cos(a) * dist[k % 5] * s + 0.5f).toInt()
            oz[k] = kotlin.math.floor(sin(a) * dist[k % 5] * s + 0.5f).toInt()
        }
        // 8 x 8 noktalık öbeklerden çevresinde hiç duvar olmayanlar hesaplanmadan açık sayılır
        val bw = w / 8 + 1
        val busy = BooleanArray(bw * (h / 8 + 1))
        val rim = (5.5f * s).toInt() + 1
        for (b in world.solids) {
            if (b.y0 > 1.5f || b.y1 < 0.3f) continue
            for (j in (((b.z0 * s).toInt() - rim) / 8).coerceIn(0, h / 8)..(((b.z1 * s).toInt() + rim) / 8).coerceIn(0, h / 8))
                for (i in (((b.x0 * s).toInt() - rim) / 8).coerceIn(0, w / 8)..(((b.x1 * s).toInt() + rim) / 8).coerceIn(0, w / 8)) busy[j * bw + i] = true
        }
        for (j in 0 until h) for (i in 0 until w) {
            if (!busy[j / 8 * bw + i / 8]) { px.put(-1); continue }
            var open = 0f
            for (k in 0 until 12) {
                var hor = 0f
                for (d in 0 until 5) {
                    val x = i + ox[k * 5 + d]
                    val z = j + oz[k * 5 + d]
                    if (x < 0 || z < 0 || x >= w || z >= h) continue
                    val y = hg[z * w + x]
                    if (y <= 0f) continue
                    val r = dist[d]
                    hor = max(hor, y / sqrt(y * y + r * r))
                }
                open += 1f - hor * 0.92f
            }
            px.put((open / 12f * 255f).toInt().toByte())
        }
        px.position(0)
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, ids[0])
        GLES20.glPixelStorei(GLES20.GL_UNPACK_ALIGNMENT, 1)
        texParams(GLES20.GL_LINEAR)
        GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES20.GL_LUMINANCE, w, h, 0, GLES20.GL_LUMINANCE, GLES20.GL_UNSIGNED_BYTE, px)
        GLES20.glPixelStorei(GLES20.GL_UNPACK_ALIGNMENT, 4)
        return ids[0]
    }

    private fun texParams(filter: Int) {
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, filter)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, filter)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
    }

    // ---- Güneş gölgesi ----
    // Küçük haritalarda gölge resmi bir kez çizilir, oyun sırasında bedavadır. Dev haritada resim oyuncunun çevresini
    // kaplar (her yerde aynı keskinlik): uzaklaşınca yenisi birkaç kareye bölünerek arkada çizilir, bitince değiştirilir.
    private val shIds = IntArray(3)
    private var shN = 1
    private var shBack = 0
    private var shRoll = false
    private var shProg = 0
    private var shAt = -1
    private val shNext = FloatArray(16)
    private val shHere = floatArrayOf(-1e9f, 0f, 0f)
    private val shGoal = FloatArray(3)
    private val shList = ArrayList<CityPart>()

    private fun shTexture(n: Int): Int {
        val id = IntArray(1)
        GLES20.glGenTextures(1, id, 0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, id[0])
        texParams(GLES20.GL_NEAREST)
        GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA, n, n, 0, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, null)
        return id[0]
    }

    private fun shadowStart(world: World): Int {
        if (shIds[1] != 0 && shRoll) { GLES20.glDeleteFramebuffers(1, shIds, 2); GLES20.glDeleteRenderbuffers(1, shIds, 1); GLES20.glDeleteProgram(shProg) }
        val lim = IntArray(1)
        GLES20.glGetIntegerv(GLES20.GL_MAX_TEXTURE_SIZE, lim, 0)
        val texLim = lim[0]
        GLES20.glGetIntegerv(GLES20.GL_MAX_RENDERBUFFER_SIZE, lim, 0)
        shRoll = world.W > 200f
        val n = if (shRoll) (if (min(texLim, lim[0]) >= 2560) 2560 else 2048) else if (world.big && min(texLim, lim[0]) >= 3072) 3072 else 2048
        shN = n
        shAt = -1
        shList.clear()
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        shTex = shTexture(n)
        shBack = if (shRoll) shTexture(n) else 0
        if (shBack != 0) mapTex.add(shBack)
        GLES20.glGenRenderbuffers(1, shIds, 1)
        GLES20.glBindRenderbuffer(GLES20.GL_RENDERBUFFER, shIds[1])
        GLES20.glRenderbufferStorage(GLES20.GL_RENDERBUFFER, GLES20.GL_DEPTH_COMPONENT16, n, n)
        GLES20.glGenFramebuffers(1, shIds, 2)
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, shIds[2])
        GLES20.glFramebufferTexture2D(GLES20.GL_FRAMEBUFFER, GLES20.GL_COLOR_ATTACHMENT0, GLES20.GL_TEXTURE_2D, shTex, 0)
        GLES20.glFramebufferRenderbuffer(GLES20.GL_FRAMEBUFFER, GLES20.GL_DEPTH_ATTACHMENT, GLES20.GL_RENDERBUFFER, shIds[1])
        shOn = if (GLES20.glCheckFramebufferStatus(GLES20.GL_FRAMEBUFFER) == GLES20.GL_FRAMEBUFFER_COMPLETE) 1f else 0f
        if (shOn > 0f) {
            shProg = link(SH_VS, SH_FS)
            // Dev haritada başta bütün ada çizilir (uçaktan bakılır)
            shAim(world, world.W / 2f, world.D / 2f, max(world.W, world.D) / 2f, shMat)
            shHere[0] = world.W / 2f; shHere[1] = world.D / 2f; shHere[2] = max(world.W, world.D) / 2f
            shDraw(world, shTex, shMat, cityParts.filter { casts(it) }, 0, Int.MAX_VALUE)
        }
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
        if (!shRoll) {
            GLES20.glDeleteFramebuffers(1, shIds, 2)
            GLES20.glDeleteRenderbuffers(1, shIds, 1)
            if (shOn > 0f) GLES20.glDeleteProgram(shProg)
            shIds.fill(0)
        }
        GLES20.glViewport(0, 0, scrW, scrH)
        return n
    }

    /** (mx, mz) çevresindeki r yarıçaplı kareyi güneşin gözünden gören matris. */
    private fun shAim(world: World, mx: Float, mz: Float, r: Float, out: FloatArray) {
        val hx = min(r, world.W / 2f)
        val hz = min(r, world.D / 2f)
        val far = if (r > 500f) 860f else if (r > 200f) 430f else if (world.W > 200f) 170f else if (world.big) 110f else 60f
        val top = if (world.big) 13f else 14.5f
        val lv = FloatArray(16)
        val lp = FloatArray(16)
        Matrix.setLookAtM(lv, 0, mx + SUN[0] * far, SUN[1] * far, mz + SUN[2] * far, mx, 0f, mz, 0f, 1f, 0f)
        // Alanın sekiz köşesini ışığın gözünden kutuya sığdır
        val lo = floatArrayOf(1e9f, 1e9f, 1e9f)
        val hi = floatArrayOf(-1e9f, -1e9f, -1e9f)
        val q = FloatArray(4)
        for (k in 0 until 8) {
            Matrix.multiplyMV(q, 0, lv, 0, floatArrayOf(if (k and 1 == 0) mx - hx else mx + hx, if (k and 2 == 0) -0.2f else top, if (k and 4 == 0) mz - hz else mz + hz, 1f), 0)
            for (a in 0 until 3) { lo[a] = min(lo[a], q[a]); hi[a] = max(hi[a], q[a]) }
        }
        Matrix.orthoM(lp, 0, lo[0], hi[0], lo[1], hi[1], -hi[2] - (if (world.id >= World.LIMAN) 30f else 1f), -lo[2] + 1f)
        Matrix.multiplyMM(out, 0, lp, 0, lv, 0)
    }

    /** Gölge düşürmeyenler: ince teller, uzak cepheler, eşyaların yakın ve uzak hâli, zemin ve deniz. */
    private fun casts(c: CityPart) = !(c.flag == 3 || c.flag == 4 || c.flag == 11 || c.flag == 20 || c.flag == 22 || c.flag == 12 || c.flag == 24 || c.flag == 25 || c.flag in 5..9)

    /** list[from..] parçalarını en çok most üçgen çizerek gölge resmine işler; sıradaki parçayı döndürür. */
    private fun shDraw(world: World, tex: Int, mat: FloatArray, list: List<CityPart>, from: Int, most: Int): Int {
        val pr = shProg
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, shIds[2])
        GLES20.glUseProgram(pr)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        // Gölge dokusu, içine çizilirken okunur durumda kalmasın
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, worldTex[0])
        if (tex == shTex) { GLES20.glActiveTexture(GLES20.GL_TEXTURE1); GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0); GLES20.glActiveTexture(GLES20.GL_TEXTURE0) }
        GLES20.glFramebufferTexture2D(GLES20.GL_FRAMEBUFFER, GLES20.GL_COLOR_ATTACHMENT0, GLES20.GL_TEXTURE_2D, tex, 0)
        val ap = GLES20.glGetAttribLocation(pr, "aPos")
        val au = GLES20.glGetAttribLocation(pr, "aUV")
        val um = GLES20.glGetUniformLocation(pr, "uMVP")
        val ul = GLES20.glGetUniformLocation(pr, "uLeaf")
        for (a in 0 until 8) GLES20.glDisableVertexAttribArray(a)
        GLES20.glViewport(0, 0, shN, shN)
        GLES20.glEnableVertexAttribArray(ap)
        GLES20.glVertexAttrib2f(au, 0f, 0f)
        GLES20.glUniform1f(ul, 0f)
        if (from == 0) {
            GLES20.glClearColor(1f, 1f, 1f, 1f)
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
            GLES20.glClearColor(0.74f, 0.81f, 0.9f, 1f)
            GLES20.glUniformMatrix4fv(um, 1, false, mat, 0)
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, worldVbo)
            GLES20.glVertexAttribPointer(ap, 3, GLES20.GL_FLOAT, false, 40, 0)
            if (worldCount > 0) GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, worldCount)
            for (pp in world.props) {
                Matrix.setIdentityM(model, 0)
                Matrix.translateM(model, 0, pp.x, 0f, pp.z)
                Matrix.rotateM(model, 0, pp.yaw, 0f, 1f, 0f)
                Matrix.multiplyMM(mvp, 0, mat, 0, model, 0)
                GLES20.glUniformMatrix4fv(um, 1, false, mvp, 0)
                for (part in propModels[pp.model].parts) {
                    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, part.vbo)
                    GLES20.glVertexAttribPointer(ap, 3, GLES20.GL_FLOAT, false, 32, 0)
                    drawModelPart(part, 1)
                }
            }
        }
        var i = from
        var n = 0
        while (i < list.size && n < most) {
            val c = list[i++]
            n += c.count / 3 + 300
            small200[12] = c.ox
            small200[14] = c.oz
            Matrix.multiplyMM(mvp, 0, mat, 0, small200, 0)
            GLES20.glUniformMatrix4fv(um, 1, false, mvp, 0)
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, c.vbo)
            GLES20.glVertexAttribPointer(ap, 3, GLES20.GL_SHORT, false, 24, 0)
            val leaf = c.flag == 1 || c.flag == 13
            if (leaf) {
                GLES20.glEnableVertexAttribArray(au)
                GLES20.glVertexAttribPointer(au, 2, GLES20.GL_FLOAT, false, 24, 12)
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, c.texId)
                GLES20.glUniform1f(ul, 1f)
            }
            drawPart(c)
            if (leaf) { GLES20.glDisableVertexAttribArray(au); GLES20.glUniform1f(ul, 0f) }
        }
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
        GLES20.glDisableVertexAttribArray(ap)
        return i
    }

    /** Dev haritada gölge penceresini kameranın çevresinde tutar. */
    private fun shadowRoll(world: World) {
        if (!shRoll || shOn <= 0f) return
        if (shAt < 0) {
            val all = eye[1] > 45f
            val r = if (all) max(world.W, world.D) / 2f else 100f
            val x = if (all) world.W / 2f else eye[0]
            val z = if (all) world.D / 2f else eye[2]
            if (r == shHere[2] && abs(x - shHere[0]) < 26f && abs(z - shHere[1]) < 26f) return
            shGoal[0] = x; shGoal[1] = z; shGoal[2] = r
            shAim(world, x, z, r, shNext)
            shList.clear()
            val m = r + 14f
            for (c in cityParts) { val b = c.box!!; if (casts(c) && b[3] > x - m && b[0] < x + m && b[5] > z - m && b[2] < z + m) shList.add(c) }
            shAt = 0
        }
        shAt = shDraw(world, shBack, shNext, shList, shAt, 60000)
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
        GLES20.glViewport(0, 0, scrW, scrH)
        if (shAt < shList.size) { GLES20.glUseProgram(prog); return }
        // Bitti: yeni resim öne geçer
        val t = shTex; shTex = shBack; shBack = t
        System.arraycopy(shNext, 0, shMat, 0, 16)
        System.arraycopy(shGoal, 0, shHere, 0, 3)
        shAt = -1
        GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, shTex)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        for (s in shadeList) { GLES20.glUseProgram(s.prog); GLES20.glUniformMatrix4fv(s.shm, 1, false, shMat, 0) }
        GLES20.glUseProgram(prog)
    }
    private var scrW = 1
    private var scrH = 1

    private fun drawPart(c: CityPart) {
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, c.ibo)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, c.count, GLES20.GL_UNSIGNED_SHORT, 0)
    }

    /**
     * Tek tür yüzeyi boyayan kısa program. Büyük programdan (FS) yalnız o türün satırları kalır; ekran kartı hem her pikselde
     * az iş yapar hem de önde duvar olan yeri hiç boyamaz (yaprak dışındakilerde delik yoktur).
     */
    private inner class Shade(val prog: Int) {
        val mvp = GLES20.glGetUniformLocation(prog, "uMVP")
        val model = GLES20.glGetUniformLocation(prog, "uModel")
        val mat = GLES20.glGetUniformLocation(prog, "uMat")
        val tint = GLES20.glGetUniformLocation(prog, "uTint")
        val ts = GLES20.glGetUniformLocation(prog, "uTS")
        val shm = GLES20.glGetUniformLocation(prog, "uShM")
        val blob = GLES20.glGetUniformLocation(prog, "uBlob")
        val frame = IntArray(FRAME.size) { GLES20.glGetUniformLocation(prog, FRAME[it]) }
    }

    private val shades = HashMap<Int, Shade>()
    private var plain: Shade? = null
    private var skinShade: Shade? = null
    private var shadeList: Array<Shade> = emptyArray()

    /** Parça bayrağının yüzey türü. */
    private fun kindOf(flag: Int) = when (flag) { 1, 8, 12, 13 -> 15; 2 -> 16; 4 -> 19; 6 -> 21; 9 -> 23; 7, 25 -> 20; else -> 22 }

    private fun makeShades(world: World) {
        for (s in shades.values) GLES20.glDeleteProgram(s.prog)
        shades.clear()
        var head = if (world.isle) "#define uGer 1.0\n#define GER\n" else "#define uGer 2.0\n#define GER\n"
        if (world.indoor[2] <= 0f) head += "#define ACIK\n"
        val kinds = java.util.TreeSet<Int>()
        kinds.add(13)
        for (c in cityParts) kinds.add(kindOf(c.flag))
        for (k in kinds) shades[k] = Shade(link(VS, "$head#define KIND $k.0\n${if (k == 15 || k == 23) "" else "#define DOLU\n"}$FS"))
        shadeList = (listOf(plain!!, skinShade!!) + shades.values).toTypedArray()
    }

    /** Sokak ve eşyalar: yalnız ekrana giren bölgeler, yakından uzağa (arkada kalan pikseller boşuna boyanmaz). */
    private fun sortCity() {
        // Deniz dokusunun kayması (bayrak 4)
        seaT = (seaT + lastDt * 0.02f) % 10f
        val a = cityOrder
        var n = 0
        val wideMap = game.world.W > 200f
        val far22 = if (wideMap) 130f * 130f else 1e9f
        // Dev haritada sisin içinde seçilmeyen yapılar çizilmez; havadayken daha uzağı görünür
        val see = if (wideMap) (300f + 5f * max(0f, eye[1] - 6f)).coerceAtMost(470f) else 1e4f
        val see2 = see * see
        val tall = if (wideMap && eye[1] > 60f) min(1f, 324f / eye[1]) else 1f
        val tree2 = if (wideMap) see2 * 0.62f else 1e9f
        for (c in cityParts) {
            val b = c.box!!
            val dx = max(0f, max(b[0] - eye[0], eye[0] - b[3]))
            val dz = max(0f, max(b[2] - eye[2], eye[2] - b[5]))
            // Yükseklik daha az sayılır: uçaktan bakınca altındaki yapılar silinmez
            val dy = max(0f, eye[1] - b[4]) * tall
            val d2 = dx * dx + dz * dz + dy * dy
            // Uzaktaki cephelerin kabartması yerine tek düz resim çizilir (üçgen sayısı yarıya iner)
            // Eşyalar üç kademe: yakın, orta, uzak. Dürbünle bakınca kademeler uzağa kayar.
            val skip = when (c.flag) {
                8, 10 -> d2 >= NEAR2
                11 -> d2 < NEAR2
                20 -> d2 * lodK >= ITEM_NEAR2
                21 -> d2 * lodK < ITEM_NEAR2 || d2 * lodK >= ITEM_FAR2
                22 -> d2 * lodK < ITEM_FAR2 || d2 * lodK > far22
                3, 23 -> d2 * lodK > far22
                24 -> d2 * lodK >= ITEM_FAR2
                // Ağaçlar: yakında tam, uzakta iki yüzlü hâli
                12 -> d2 * lodK < TREE2 || d2 * lodK > tree2
                13 -> d2 * lodK >= TREE2
                // Küçük kıyı kayaları uzakta çizilmez, dağlar hep görünür
                5 -> wideMap && b[4] - b[1] < 12f && d2 * lodK > 170f * 170f
                6 -> false
                // Zemin: yakındaki 128 m'lik kareler ince, ötekiler tek parça sade
                7 -> if (wideMap) blockFar(b) else false
                25 -> d2 > (if (eye[1] > 25f) 1e9f else 640f * 640f) || !blockFar(b)
                0 -> d2 * lodK > (if (c.tex == "camkabuk5") see2 * 0.35f else see2)
                else -> d2 * lodK > see2
            }
            // Önce duvar ve eşya, sonra yer, deniz ve dağlar, en son yapraklar
            val late = when (c.flag) { 1, 8, 12, 13 -> LEAVES; 4, 5, 6, 7, 9, 25 -> GROUND; else -> 0f }
            if (skip || !boxInView(b)) continue
            c.key = d2 + late
            a[n++] = c
        }
        for (i in n until cityN) a[i] = null
        cityN = n
        java.util.Arrays.sort(a, 0, n, NEARER)
    }

    /** Bu zemin parçasının 128 m'lik karesi 70 metreden uzak mı? */
    private fun blockFar(b: FloatArray): Boolean {
        val x0 = floor(((b[0] + b[3]) / 2f + 32f) / 128f) * 128f - 32f
        val z0 = floor(((b[2] + b[5]) / 2f + 32f) / 128f) * 128f - 32f
        val dx = max(0f, max(x0 - eye[0], eye[0] - x0 - 128f))
        val dz = max(0f, max(z0 - eye[2], eye[2] - z0 - 128f))
        return (dx * dx + dz * dz + eye[1] * eye[1]) * lodK > 70f * 70f
    }

    private fun drawCity(from: Float, to: Float) {
        bindVbo(worldVbo)
        GLES20.glDisableVertexAttribArray(aMat)
        GLES20.glVertexAttrib1f(aMat, -1f)
        GLES20.glEnableVertexAttribArray(aUV)
        var wide = false
        var cur: Shade? = null
        var tex = -1
        var atX = 0f
        var atZ = 0f
        for (i in 0 until cityN) {
            val c = cityOrder[i]!!
            if (c.key < from) continue
            if (c.key >= to) break
            // Uzak dağlar ve açık deniz 1/20 m ölçüsünde saklanır
            val far = c.flag in 5..7 || c.flag == 25
            val kind = kindOf(c.flag)
            val sh = shades[kind]!!
            if (sh !== cur || far != wide || c.ox != atX || c.oz != atZ) {
                if (sh !== cur) {
                    GLES20.glUseProgram(sh.prog)
                    GLES20.glUniform4f(sh.tint, 1.3f, 1.3f, 1.3f, 1f)
                    GLES20.glUniform4f(sh.blob, seaT, seaT * 0.7f, 0f, 0f)
                }
                cur = sh
                wide = far
                atX = c.ox
                atZ = c.oz
                small200[12] = atX
                small200[14] = atZ
                small20[12] = atX
                small20[14] = atZ
                val m = if (far) small20 else small200
                Matrix.multiplyMM(mvp, 0, vp, 0, m, 0)
                GLES20.glUniformMatrix4fv(sh.mvp, 1, false, mvp, 0)
                GLES20.glUniformMatrix4fv(sh.model, 1, false, m, 0)
            }
            if (c.texId != tex) { tex = c.texId; GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex) }
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, c.vbo)
            GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_SHORT, false, 24, 0)
            GLES20.glVertexAttribPointer(aNrm, 3, GLES20.GL_BYTE, true, 24, 8)
            GLES20.glVertexAttribPointer(aUV, 2, GLES20.GL_FLOAT, false, 24, 12)
            GLES20.glVertexAttribPointer(aCol, 3, GLES20.GL_UNSIGNED_BYTE, true, 24, 20)
            drawPart(c)
        }
        GLES20.glUseProgram(prog)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
        bindVbo(cubeVbo)
    }

    private val GROUND = 1e7f
    /** Bu karede görünen parçalar, yakından uzağa. */
    private var cityOrder: Array<CityPart?> = emptyArray()
    private var cityN = 0
    private val NEARER = java.util.Comparator<CityPart?> { x, y -> x!!.key.compareTo(y!!.key) }
    private val TREE2 = 55f * 55f
    private val LEAVES = 2e7f
    private val CITY = arrayOf("city", "city2", "city3", "city4", "city5", "city6")
    private var seaT = 0f
    private val NEAR2 = 24f * 24f
    private val ITEM_NEAR2 = 7f * 7f
    private val ITEM_FAR2 = 20f * 20f
    /** Dürbün büyütmesinin uzaklığa etkisi: normal bakışta 1. */
    private var lodK = 1f

    private fun boxInView(b: FloatArray): Boolean {
        val hx = (b[3] - b[0]) / 2f
        val hy = (b[4] - b[1]) / 2f
        val hz = (b[5] - b[2]) / 2f
        val dx = b[0] + hx - eye[0]
        val dy = b[1] + hy - eye[1]
        val dz = b[2] + hz - eye[2]
        val d = -(view[2] * dx + view[6] * dy + view[10] * dz)
        val rd = abs(view[2]) * hx + abs(view[6]) * hy + abs(view[10]) * hz
        if (d < -rd) return false
        val rx = abs(view[0]) * hx + abs(view[4]) * hy + abs(view[8]) * hz
        if (abs(view[0] * dx + view[4] * dy + view[8] * dz) > d * tanX + rx + rd * tanX) return false
        val ry = abs(view[1]) * hx + abs(view[5]) * hy + abs(view[9]) * hz
        return abs(view[1] * dx + view[5] * dy + view[9] * dz) <= d * tanY + ry + rd * tanY
    }

    /** Bulutlu gökyüzü: en uzak derinlikte, yalnız boş kalan yerlere çizilir. */
    private fun drawSky() {
        GLES20.glUseProgram(skyProg)
        val th = 1f / proj[5]
        val tw = 1f / proj[0]
        GLES20.glUniform3f(skyR, view[0] * tw, view[4] * tw, view[8] * tw)
        GLES20.glUniform3f(skyU, view[1] * th, view[5] * th, view[9] * th)
        GLES20.glUniform3f(skyF, -view[2], -view[6], -view[10])
        for (a in WORLD_AT) GLES20.glDisableVertexAttribArray(a)
        val ap = 0
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, skyVbo)
        GLES20.glEnableVertexAttribArray(ap)
        GLES20.glVertexAttribPointer(ap, 2, GLES20.GL_FLOAT, false, 8, 0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, skyTex)
        GLES20.glDepthFunc(GLES20.GL_LEQUAL)
        GLES20.glDepthMask(false)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 3)
        GLES20.glDepthMask(true)
        GLES20.glDepthFunc(GLES20.GL_LESS)
        GLES20.glDisableVertexAttribArray(ap)
        GLES20.glUseProgram(prog)
        bindVbo(cubeVbo)
    }

    /** Ayak altındaki yumuşak gölge. */
    private fun drawBlob(f: Fighter) {
        val b = f.doll
        if (b != null) { drawDisc(b.x, game.world.groundAt(b.x, b.z, 0.1f, b.y - 0.2f) + 0.012f, b.z, 0.62f + 0.22f * min(1f, b.t), 0.5f); return }
        val gy = game.world.groundAt(f.x, f.z, 0.15f, f.y)
        val k = (1f - (f.y - gy) / 2f).coerceIn(0.2f, 1f)
        val r = if (f.alive) 0.55f + 0.30f * f.prone else 0.85f
        drawDisc(f.x - sin(f.yaw) * 0.45f * f.prone, max(gy, 0f) + 0.012f, f.z + cos(f.yaw) * 0.45f * f.prone, r, 0.55f * k)
    }

    /** Yerde kenarı yumuşak koyu daire. */
    private fun drawDisc(x: Float, y: Float, z: Float, r: Float, a: Float) {
        GLES20.glUniform4f(uBlobU, x, z, r, a)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDepthMask(false)
        Matrix.setIdentityM(model, 0)
        Matrix.translateM(model, 0, x, y, z)
        System.arraycopy(model, 0, tmp, 0, 16)
        Matrix.scaleM(tmp, 0, r * 2f, 0.004f, r * 2f)
        setModel(tmp, vp)
        GLES20.glUniform1f(uMatU, 17f)
        // yalnız üst yüz (küpün 5. yüzü)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 24, 6)
        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    override fun onSurfaceChanged(gl: GL10?, w: Int, h: Int) {
        GLES20.glViewport(0, 0, w, h)
        scrW = w
        scrH = h
        aspect = w.toFloat() / max(1, h)
        game.viewW = w
    }

    // Ekrana giren hacim: dışında kalan araç, asker ve kovan çizilmez
    private val eye = FloatArray(3)
    private var tanX = 1f
    private var tanY = 1f
    private var secX = 1f
    private var secY = 1f

    private fun aimFrustum(ex: Float, ey: Float, ez: Float) {
        eye[0] = ex; eye[1] = ey; eye[2] = ez
        tanX = 1f / proj[0]
        lodK = (tanX / 0.82f).let { min(1f, it * it) }
        tanY = 1f / proj[5]
        secX = sqrt(1f + tanX * tanX)
        secY = sqrt(1f + tanY * tanY)
    }

    private fun inView(x: Float, y: Float, z: Float, r: Float): Boolean {
        val dx = x - eye[0]
        val dy = y - eye[1]
        val dz = z - eye[2]
        val d = -(view[2] * dx + view[6] * dy + view[10] * dz)
        if (d < -r) return false
        if (abs(view[0] * dx + view[4] * dy + view[8] * dz) > d * tanX + r * secX) return false
        return abs(view[1] * dx + view[5] * dy + view[9] * dz) <= d * tanY + r * secY
    }

    /** Çatışmada her iki saniyede bir ölçülen hız (MainActivity çözünürlüğü buna göre ayarlar). */
    var onSpeed: ((Float) -> Unit)? = null
    private var slowT = 0f
    private var slowN = 0
    private var fightT = 0f
    private var fightN = 0
    private var worst = 0f

    private fun watchSpeed(dt: Float) {
        // Yalnızca çatışma sırasında ölçülür; duraklama ve round arası sayılmaz
        if (dt <= 0f || dt > 0.25f || game.phase != Game.LIVE || game.paused) {
            if (game.phase == Game.BUY) { fightT = 0f; fightN = 0; worst = 0f }
            slowT = 0f
            slowN = 0
            return
        }
        fightT += dt
        fightN++
        slowT += dt
        slowN++
        if (slowT >= 2f) {
            val fps = slowN / slowT
            worst = if (worst == 0f) fps else min(worst, fps)
            game.fpsAvg = (fightN / fightT + 0.5f).toInt()
            game.fpsLow = (worst + 0.5f).toInt()
            onSpeed?.invoke(fps)
            slowT = 0f
            slowN = 0
        }
    }

    private var fovNow = 72f
    private var dotK = 0f
    private var lensOn = false

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = if (lastNanos == 0L) 0f else ((now - lastNanos) / 1e9f)
        lastNanos = now
        if (dt > 0f) lastDt = dt
        watchSpeed(dt)
        synchronized(game) { game.update(dt) }
        if (game.world !== mapWorld) { loadMap(game.world); lastNanos = System.nanoTime() }

        shadowRoll(game.world)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        val wd = game.world

        val p = game.player
        val w = p.weapon
        // Omuz kamerası biraz daha geniş görür
        val tk = if (p.alive && p.air == 0 && p.landT <= 0f && game.phase != Game.MENU) game.tpK else 0f
        val scope = game.scoped && p.alive && game.spec == null
        // Omuzdan göze inerken görüş yavaşça daralır; dürbün ancak kamera göze varınca açılır
        val cab = if (game.phase != Game.MENU && p.alive && game.inCab) p.car else null
        val want = if (cab != null) max(72f, (if (cab.moto) 59f else 56f) * aspect.coerceAtLeast(1f) / 1.25f) else if (scope) game.aimFov() else if (game.aiming) (if (game.optic(p) >= 1) 60f else game.aimFov()) * (1f - tk) + 82f * tk else 72f + 10f * tk + (if (game.running) ((p.speedNow - 4.4f) * 4f).coerceIn(0f, 5f) else 0f) // tam koşuda görüş hafifçe açılır
        fovNow = if (game.phase == Game.MENU) want else fovNow + (want - fovNow) * min(1f, dt * 20f)
        val fov = fovNow
        val farZ = if (wd.W > 500f) 2000f else if (wd.isle) 1400f else if (wd.id >= World.LIMAN) 320f else 150f
        // Dürbünde bütün görüntü birlikte yakınlaşır: camın içi ile çevresi kesintisiz sürer, büyüteç gibi durmaz
        Matrix.perspectiveM(proj, 0, fov / aspect.coerceAtLeast(1f) * 1.25f, aspect, if (p.air > 0) 0.3f else 0.08f, farZ)
        // 1x takılıyken göz cama yaklaşır
        dotK += ((if (game.aiming && game.optic(p) == 0) 1f else 0f) - dotK) * min(1f, dt * 14f)
        Matrix.perspectiveM(projVm, 0, 52f - 17f * dotK, aspect, 0.01f, 10f)

        // Kamera: ölünce yere çöker
        var eyeY = p.eyeY
        if (!p.alive) eyeY = p.y + 0.35f + (1f - p.deadT) * (p.height - 0.5f)
        if (game.phase != Game.MENU && p.alive) eyeY += game.stepLag
        if (game.phase != Game.MENU && p.alive && p.onGround) eyeY += sin(game.bob * 2f) * 0.025f * min(1f, p.speedNow / 3f)
        val cp = cos(p.pitch)
        var fx = sin(p.yaw) * cp
        var fy = sin(p.pitch)
        var fz = -cos(p.yaw) * cp
        var ex = p.eyeX
        var ez = p.eyeZ
        // Pencereden geçerken göz başın gerçek yolunu izler, eller görünsün diye aşağı bakar
        if (game.vaultT > 0f && p.alive && game.phase != Game.MENU) {
            val q = game.vaultQ
            val k = smooth((q / 0.14f).coerceIn(0f, 1f)) * (1f - smooth(((q - 0.86f) / 0.14f).coerceIn(0f, 1f)))
            val go = Game.along(Game.VAULT_F, q) * k
            ex += sin(p.yaw) * go
            ez -= cos(p.yaw) * go
            eyeY += (p.y + Game.along(Game.VAULT_H, q) - eyeY) * k
            val a = p.pitch + (Game.along(Game.VAULT_P, q) - p.pitch) * k
            fx = sin(p.yaw) * cos(a); fy = sin(a); fz = -cos(p.yaw) * cos(a)
        }
        // Ölüm kamerası: öldüreni ya da izlenen takım arkadaşını dışarıdan gösterir
        val spec = if (game.phase == Game.MENU) null else game.spec
        if (spec != null) {
            // Göze varınca silah belden kalkmaz, nişana hazır gelir
            if (spec === p) adsK = if (game.aiming) 0.7f else 0f
            ex = game.camX
            eyeY = game.camY
            ez = game.camZ
            fx = game.camDX
            fy = game.camDY
            fz = game.camDZ
        }
        var ux = 0f
        var uy = 1f
        var uz = 0f
        if (cab != null) {
            // Aracın içinden: göz koltuğa bağlıdır, gövdeyle birlikte yatar ve sallanır
            carPose(cab)
            val b = carBody
            val e = Arac.EYE[cab.kind - 4]
            ex = b[0] * e[0] + b[4] * e[1] + b[8] * e[2] + b[12]
            eyeY = b[1] * e[0] + b[5] * e[1] + b[9] * e[2] + b[13]
            ez = b[2] * e[0] + b[6] * e[1] + b[10] * e[2] + b[14]
            val r = p.yaw - cab.yaw
            val lx = -sin(r) * cp
            val ly = sin(p.pitch)
            val lz = cos(r) * cp
            fx = b[0] * lx + b[4] * ly + b[8] * lz
            fy = b[1] * lx + b[5] * ly + b[9] * lz
            fz = b[2] * lx + b[6] * ly + b[10] * lz
            // Motosiklette baş ufka göre daha dik durur
            val q = if (cab.moto) 0.3f else 1f
            ux = b[4] * q; uy = b[5] * q + 1f - q; uz = b[6] * q
        }
        // Patlama sarsıntısı
        val sh = game.shake * game.shake * 0.06f
        val shx = if (sh > 0f) (Math.random().toFloat() - 0.5f) * sh else 0f
        val shy = if (sh > 0f) (Math.random().toFloat() - 0.5f) * sh else 0f
        // Vurulunca baş merminin gittiği yana savrulur
        val roll = if (cab == null && (spec == null || spec === p) && p.alive) game.viewRoll + 0.16f * p.peek * (1f - game.tpK) else 0f
        Matrix.setLookAtM(view, 0, ex, eyeY, ez, ex + fx + shx, eyeY + fy + shy, ez + fz, ux + cos(p.yaw) * roll, uy, uz + sin(p.yaw) * roll)
        Matrix.multiplyMM(vp, 0, proj, 0, view, 0)
        aimFrustum(ex, eyeY, ez)
        dress()

        flashLight()
        for (sh in shadeList) {
            GLES20.glUseProgram(sh.prog)
            val l = sh.frame
            GLES20.glUniform3fv(l[0], 8, lightArr, 0)
            GLES20.glUniform4f(l[1], wd.indoor[0], wd.indoor[1], wd.indoor[2], wd.indoor[3])
            GLES20.glUniform3f(l[2], ex, eyeY, ez)
            GLES20.glUniform4f(l[3], fl[0], fl[1], fl[2], fl[3])
            GLES20.glUniform3f(l[4], fl[4], fl[4] * 0.68f, fl[4] * 0.36f)
            // Yükseldikçe sis seyrelir: uçaktan adanın tamamı görünür
            val hy = if (wd.isle) ((eyeY - 8f) / 40f).coerceIn(0f, 1f) else 0f
            if (wd.isle) GLES20.glUniform3f(l[5], 20f + 60f * hy + max(0f, eyeY - 60f), 150f + 650f * hy, 0.75f) else GLES20.glUniform3f(l[5], 20f, 300f, 0.75f)
            GLES20.glUniform3f(l[6], 0.74f, 0.81f, 0.90f)
            if (wd.isle) GLES20.glUniform4f(l[7], game.zone.x, game.zone.z, game.zone.r, 0.55f - 0.30f * hy) else GLES20.glUniform4f(l[7], 0f, 0f, 1e4f, 0f)
            val bt = System.nanoTime() / 1000000L % 6283185L * 0.00004f
            GLES20.glUniform3f(l[8], bt, bt * 0.5f, if (wd.id == World.KARAYEL) 0.42f else 0f)
        }

        GLES20.glUseProgram(prog)
        lensOn = scope
        scene(ex, eyeY, ez, dt, spec)
        if (game.phase != Game.MENU) {
            projectDamageTexts()
            projectTags()
            projectMarks()
        }

        // Eldeki silah: kendi derinliğiyle, duvara girmesin
        if (game.phase != Game.MENU && p.alive && spec == null && p.air == 0 && !game.scoped && game.useFrac <= 0f) {
            GLES20.glClear(GLES20.GL_DEPTH_BUFFER_BIT)
            Matrix.invertM(camWorld, 0, view, 0)
            if (p.healT > 0f) { game.gunDrawn = false; drawHealView() }
            else if (game.vaultT > 0f) { game.gunDrawn = false; drawVaultHands() }
            else if (game.nadeOut || game.throwT > 0f) { game.gunDrawn = false; drawNadeView() }
            else if (Durus.gun(p).slot == 2) { game.gunDrawn = false; drawKnifeView() }
            else if (Durus.gun(p).slot == 3) { game.gunDrawn = false; drawFists() }
            else {
                fxBegin(ex, eyeY, ez)
                drawViewModel(Durus.gun(p))
                game.gunDrawn = true
                drawFx(vpVm)
            }
        } else {
            game.gunDrawn = false
            if (lensOn) drawScopeView(w)
            if (game.phase != Game.MENU && p.alive && spec == null && game.bomb.user === p) {
                GLES20.glClear(GLES20.GL_DEPTH_BUFFER_BIT)
                Matrix.invertM(camWorld, 0, view, 0)
                drawBombView()
            }
        }
    }

    /** Dünyanın bir görüşle çizimi (vp, view ve görüş kesiti hazır). */
    private fun scene(ex: Float, eyeY: Float, ez: Float, dt: Float, spec: Fighter?) {
        val wd = game.world
        val p = game.player
        // Harita: önce binalar ve eşyalar, sonra yer, en son yapraklar (arkada kalan boyanmaz)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        sortCity()
        drawCity(0f, GROUND)
        bindVbo(worldVbo)
        setModel(identity, vp)
        GLES20.glUniform4f(uTint, 1f, 1f, 1f, 1f)
        GLES20.glUniform1f(uMatU, 0f)
        // Kutuların arka yüzleri hiç görünmez
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, worldPlain)
        val wall = shades[13]!!
        GLES20.glUseProgram(wall.prog)
        GLES20.glUniformMatrix4fv(wall.mvp, 1, false, mvp, 0)
        GLES20.glUniformMatrix4fv(wall.model, 1, false, identity, 0)
        GLES20.glUniform4f(wall.tint, 1f, 1f, 1f, 1f)
        for (t in texFiles.indices) {
            if (texCount[t] == 0) continue
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, worldTex[t])
            GLES20.glUniform1f(wall.ts, texScale[t])
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, texStart[t], texCount[t])
        }
        GLES20.glUseProgram(prog)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        // Araçlar
        for (pr in wd.props) {
            if (!inView(pr.x, 0.9f, pr.z, 3f)) continue
            Matrix.setIdentityM(model, 0)
            Matrix.translateM(model, 0, pr.x, 0f, pr.z)
            Matrix.rotateM(model, 0, pr.yaw, 0f, 1f, 0f)
            val lod = lodAt(pr.x, pr.z, 9f, 24f)
            drawGun(propModels[pr.model], vp, 0.9f, bodyMat = 18f, lod = lod)
            if (pr.model < 4) {
                System.arraycopy(model, 0, carBase, 0, 16)
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, wheelModel.tex)
                for (i in 0..3) drawWheel(pr.model, i, 0f, 0f, 0f, 0.05f, lod)
                bindVbo(cubeVbo)
            }
        }
        if (wd.doors.isNotEmpty()) drawDoors(wd)
        for (a in game.cars) drawCar(a)
        if (game.shards.isNotEmpty()) drawShards()
        drawCity(GROUND, 1e9f)
        drawSky()

        bindVbo(cubeVbo)
        if (game.phase == Game.MENU) {
            // Ana menüde kameranın önünde duran asker
            drawBlob(game.menuMan)
            drawFighter(game.menuMan, dt)
        }
        if (game.phase != Game.MENU) {
            // Herkes (oyuncu hariç); kameranın arkasında kalanlar çizilmez
            tickDolls(dt)
            for (f in game.fighters) {
                // Kapalı arabadaki dışarıdan görünmez; motosiklette, buggyde ve üstü açık cipte oturur
                val seat = f.car
                if (seat != null) { if ((seat.moto || seat.kind == 5 || seat.open || f === p && game.inCab) && inView(f.x, f.y + 0.9f, f.z, 1.5f)) drawRider(f, seat, dt); continue }
                if (f.goneT > 22f || game.mode == Game.SURVIVE && f !== p && tooFar(f.x, f.z, 170f)) continue
                // Kendi bedenin yalnızca dışarıdan bakarken görünür
                if (f.open > 0f && f.air != Hava.IN_PLANE && inView(f.x, f.y + 3f, f.z, 6f)) drawChute(f)
                if (f === p && spec == null) continue
                if (f === spec && game.specInside) continue
                if (f.air == Hava.IN_PLANE) continue
                val b = f.doll
                if (if (b != null) !inView(b.x, b.y, b.z, 1.3f) else !inView(f.x, f.y + 0.9f, f.z, 1.5f)) continue
                drawBlob(f)
                drawFighter(f, dt)
            }
            drawScorches()
            drawHoles()
            drawTracers()
            drawCasings()
            drawGrenades()
            if (game.hava) drawHava()
            drawBomb()
            fxBegin(ex, eyeY, ez)
            if (game.world.isle && eyeY < 30f) gasPuffs(ex, ez)
            drawBlood()
            game.fx.writeParts()
            if (game.world.id == World.KARLI) snow(ex, eyeY, ez)
            for (k in 0 until flashN) {
                val o = k * 9
                game.fx.muzzle(flashes[o], flashes[o + 1], flashes[o + 2], flashes[o + 3], flashes[o + 4], flashes[o + 5], flashes[o + 6], flashes[o + 7], flashes[o + 8])
            }
            if (game.arcN > 1 && game.cookT >= 0f) game.fx.path(game.arc, game.arcN, if (game.nadeKind == Weapons.HE) (1f - game.cookT / 3f).coerceIn(0f, 1f) else 0f, Game.FUSE - game.cookT)
            drawFx(vp)
        }
    }

    /** Camın yerini en yakın derinlikle doldurur (renk yazılmaz): sonraki çizimler oraya giremez. */
    private fun lensMask() {
        val r = Weapons.LENS[game.optic(game.player).coerceIn(1, 5)] * 1.012f
        if (lensVbo == 0) {
            val v = FloatArray(LENS_N * 3 * 10)
            for (i in 0 until LENS_N) for (k in 1..2) {
                val a = (i + k - 1) * 6.2831853f / LENS_N
                v[(i * 3 + k) * 10] = cos(a); v[(i * 3 + k) * 10 + 1] = sin(a)
            }
            val q = ByteBuffer.allocateDirect(v.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
            q.put(v).position(0)
            val id = IntArray(1)
            GLES20.glGenBuffers(1, id, 0)
            lensVbo = id[0]
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, lensVbo)
            GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, v.size * 4, q, GLES20.GL_STATIC_DRAW)
        }
        bindVbo(lensVbo)
        Matrix.setIdentityM(mvp, 0)
        mvp[0] = r / aspect; mvp[5] = r; mvp[10] = 0f; mvp[14] = -0.9999f
        GLES20.glUniformMatrix4fv(uMVP, 1, false, mvp, 0)
        GLES20.glUniformMatrix4fv(uModel, 1, false, identity, 0)
        GLES20.glColorMask(false, false, false, false)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, LENS_N * 3)
        GLES20.glColorMask(true, true, true, true)
        bindVbo(cubeVbo)
    }
    private val LENS_N = 72
    private var lensVbo = 0
    private val projLens = FloatArray(16)
    /** Göz modellerinde camın yarıçapı, yüksekliği ve göz yüzünün yeri (araclar/build_goz.py OLCU); göze uzaklık. */
    private val GOZ = arrayOf(floatArrayOf(0.0150f, 0.032f, 0.044f), floatArrayOf(0.0145f, 0.034f, 0.066f), floatArrayOf(0.0165f, 0.036f, 0.098f), floatArrayOf(0.0172f, 0.040f, 0.120f), floatArrayOf(0.0180f, 0.047f, 0.140f))
    private val GOZ_D = 0.30f

    /** Göz dürbündeyken: göz halkası, kuleler ve silahın üstü. Camın içi boş kalır. */
    private fun drawScopeView(w: Weapon) {
        val k = game.optic(game.player).coerceIn(1, 5)
        val a = GOZ[k - 1]
        GLES20.glClear(GLES20.GL_DEPTH_BUFFER_BIT)
        lensMask()
        Matrix.invertM(camWorld, 0, view, 0)
        // Cam, HudView'daki daireyle aynı boyda: yarı yükseklik = yarıçap / pay
        Matrix.perspectiveM(projLens, 0, Math.toDegrees(2.0 * kotlin.math.atan((a[0] / Weapons.LENS[k] / GOZ_D).toDouble())).toFloat(), aspect, 0.06f, 4f)
        Matrix.multiplyMM(vpVm, 0, projLens, 0, view, 0)
        System.arraycopy(camWorld, 0, model, 0, 16)
        Matrix.translateM(model, 0, 0f, -a[1], -a[2] - GOZ_D)
        drawGun(gozModels[k - 1], vpVm, 1.15f)
        val gm = gunModels[w.row] ?: return
        val m = MOUNT[w.row]
        Matrix.translateM(model, 0, -m[0], -m[1], -m[2])
        drawGun(gm, vpVm, 1.1f, gold = w.gold, own = true)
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
    private fun drawGun(m: TexModel, viewProj: FloatArray, bright: Float = 1f, mag: FloatArray? = null, bolt: FloatArray? = null, hideMag: Boolean = false, bodyMat: Float = 12f, lod: Int = 0, gold: Boolean = false, own: Boolean = false, tint: FloatArray? = null) {
        val coat = own && !gold && skinTex != 0
        if (coat) {
            GLES20.glActiveTexture(GLES20.GL_TEXTURE5)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, skinTex)
            GLES20.glUniform1f(uKap, 2.2f)
        }
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, m.tex)
        for (p in m.parts) {
            val role = p.mat / 10
            if (role == 1 && hideMag) continue
            val move = if (role == 1) mag else if (role == 2) bolt else null
            if (move != null) {
                Matrix.multiplyMM(tmp, 0, model, 0, move, 0)
                setModel(tmp, viewProj)
            } else {
                setModel(model, viewProj)
            }
            bindTexVbo(p.vbo)
            if (p.mat % 10 == 1) {
                GLES20.glUniform1f(uMatU, 9f)
                GLES20.glUniform4f(uTint, 0.8f * bright, 0.6f * bright, 0.25f * bright, 1f)
            } else {
                GLES20.glUniform1f(uMatU, bodyMat)
                if (tint != null) GLES20.glUniform4f(uTint, tint[0] * bright, tint[1] * bright, tint[2] * bright, 1f)
                else if (gold) GLES20.glUniform4f(uTint, 2.3f * bright, 1.55f * bright, 0.48f * bright, 1f)
                else GLES20.glUniform4f(uTint, bright, bright, bright, 1f)
            }
            drawModelPart(p, lod)
        }
        if (coat) GLES20.glUniform1f(uKap, 0f)
        bindVbo(cubeVbo)
    }

    /** Dürbünün oturduğu yer (silah modelinin ölçüsünde x, y, z). */
    private val MOUNT = arrayOf(
        floatArrayOf(0.0014f, 0.074f, 0.035f), floatArrayOf(0f, 0.137f, -0.07f), floatArrayOf(-0.0109f, 0.134f, 0.05f),
        floatArrayOf(0f, 0.090f, 0.045f), floatArrayOf(-0.009f, 0.096f, 0.065f), floatArrayOf(0f, 0f, 0f),
        floatArrayOf(0f, 0.122f, 0.03f), floatArrayOf(0f, 0.128f, 0.045f), floatArrayOf(0f, 0.144f, 0.055f),
        floatArrayOf(0f, 0.087f, 0.055f), floatArrayOf(0f, 0f, 0f),
        // Yeni silahlar: 20-24
        floatArrayOf(0f, 0.0765f, 0.035f), floatArrayOf(0f, 0.1255f, -0.03f), floatArrayOf(-0.011f, 0.126f, 0.06f), floatArrayOf(0f, 0.0875f, 0.045f), floatArrayOf(-0.009f, 0.099f, 0.075f)
    )
    private val opticMat = FloatArray(16)

    /** Geçerli model matrisi silahtayken üstündeki dürbünü çizer. P-9'da sürgüyle birlikte gider. */
    private fun drawOptic(id: Int, kind: Int, viewProj: FloatArray, bright: Float = 1f, bolt: FloatArray? = null) {
        if (kind < 0) return
        System.arraycopy(model, 0, opticMat, 0, 16)
        if (old(id) == 0 && bolt != null) { Matrix.multiplyMM(tmp, 0, opticMat, 0, bolt, 0); System.arraycopy(tmp, 0, model, 0, 16) }
        val a = MOUNT[id]
        Matrix.translateM(model, 0, a[0], a[1], a[2])
        drawGun(opticModels[kind], viewProj, bright * 1.15f)
        System.arraycopy(opticMat, 0, model, 0, 16)
    }

    /** Oyuncunun seçtiği kaplama ve kıyafet değiştiyse dokularını yükler. */
    private fun dress() {
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        val s = game.lookGun
        if (s != skinNow) {
            skinNow = s
            if (skinTex != 0) GLES20.glDeleteTextures(1, intArrayOf(skinTex), 0)
            skinTex = if (s == 0) 0 else picture("desen/s$s.jpg").let { b -> texture(b, true, true).also { b.recycle() } }
        }
        val k = game.lookKit
        if (k != kitNow) {
            kitNow = k
            // Birinci kişi kolları: yalnız kumaş (mavi köşeler) boyanır, eldiven kalır
            val c = armColors ?: FloatArray(arms.nv * 3) { arms.base[it / 3 * 17 + 6 + it % 3] }.also { armColors = it }
            for (i in 0 until arms.nv) {
                val cloth = c[i * 3 + 2] - c[i * 3] > 0.055f
                val l = (c[i * 3] + c[i * 3 + 1] + c[i * 3 + 2]) / 3f
                for (j in 0..2) arms.base[i * 17 + 6 + j] = if (k == 0 || !cloth) c[i * 3 + j] else min(0.95f, l * SLEEVE[k][j])
            }
            armKey = null
        }
        // Lobide denenip bırakılan kıyafetler bellekte kalmaz
        if (game.phase == Game.MENU && kits.any { it.key != k }) kits.entries.removeAll { (n, s) ->
            if (n == k) return@removeAll false
            GLES20.glDeleteTextures(1, intArrayOf(s.tex), 0)
            if (s.body != null) GLES20.glDeleteBuffers(2, intArrayOf(s.vbo, s.ibo), 0)
            true
        }
    }

    /** Ekran kartına yüklü kıyafet: asker kıyafetlerinde yalnız doku, sivillerde kendi gövdesi de var. */
    private class Kit(val tex: Int, val body: SkinModel?, val vbo: Int, val ibo: Int)
    private val kits = HashMap<Int, Kit>()
    private fun kitOf(k: Int): Kit = kits.getOrPut(k) {
        val n = if (k >= Career.FIRST_CIVIL) "sivil_" + Career.CIVIL[k - Career.FIRST_CIVIL] else "kit$k"
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        val tex = picture("models/$n.jpg").let { b -> texture(b, true).also { b.recycle() } }
        if (k < Career.FIRST_CIVIL) Kit(tex, null, 0, 0)
        else {
            val s = ModelLoader.loadSkn(ctx, n)
            val ids = IntArray(2)
            GLES20.glGenBuffers(2, ids, 0)
            upload(s, ids[0], ids[1])
            Kit(tex, s, ids[0], ids[1])
        }
    }

    private fun upload(s: SkinModel, vbo: Int, ibo: Int) {
        val sv = ByteBuffer.allocateDirect(s.nv * 19 * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        sv.put(s.base, 0, s.nv * 19)
        sv.position(0)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, s.nv * 19 * 4, sv, GLES20.GL_STATIC_DRAW)
        val sb = ByteBuffer.allocateDirect(s.indices.size * 2).order(ByteOrder.nativeOrder()).asShortBuffer()
        sb.put(s.indices)
        sb.position(0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, ibo)
        GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, s.indices.size * 2, sb, GLES20.GL_STATIC_DRAW)
    }
    private var skinTex = 0
    private var skinNow = 0
    private var kitNow = 0
    private var armColors: FloatArray? = null
    /** Kıyafetlerin kol rengi (köşe parlaklığıyla çarpılır). */
    private val SLEEVE = arrayOf(floatArrayOf(1f, 1f, 1f), floatArrayOf(1.0f, 1.2f, 0.65f), floatArrayOf(2.3f, 1.9f, 1.25f), floatArrayOf(2.9f, 3.0f, 3.1f),
        floatArrayOf(0.42f, 0.44f, 0.5f), floatArrayOf(1.5f, 1.6f, 1.72f), floatArrayOf(1.9f, 1.4f, 0.5f),
        // Siviller: Sokak .. Altın Smokin
        floatArrayOf(2.0f, 2.05f, 2.1f), floatArrayOf(0.42f, 0.62f, 1.4f), floatArrayOf(2.9f, 2.05f, 1.6f), floatArrayOf(0.56f, 0.50f, 0.48f),
        floatArrayOf(2.1f, 0.5f, 0.48f), floatArrayOf(0.45f, 0.48f, 0.58f), floatArrayOf(3.1f, 1.7f, 0.42f), floatArrayOf(2.7f, 2.1f, 0.85f))

    /** lod: 0 yakın, 1 orta, 2 uzak (hafif) hâl. */
    private fun drawModelPart(p: TexModel.Part, lod: Int) {
        val l = p.lod
        if (p.ibo == 0 || l == null) { GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, p.count); return }
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, p.ibo)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, l[lod + 1] - l[lod], GLES20.GL_UNSIGNED_SHORT, l[lod] * 2)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
    }

    /** Ekranda göründüğü boya göre ayrıntı kademesi (dürbün büyütmesi hesaba katılır). */
    private fun lodAt(x: Float, z: Float, near: Float, mid: Float): Int {
        val dx = x - eye[0]
        val dz = z - eye[2]
        // Havadan bakınca yükseklik de sayılır
        val h = if (eye[1] > 12f) eye[1] - 2f else 0f
        val d2 = (dx * dx + dz * dz + h * h) * lodK
        return if (d2 < near * near) 0 else if (d2 < mid * mid) 1 else 2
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

    private val A_BONE = 5
    private val A_WEIGHT = 6
    private val FADE = 0.18f
    /** Kaydedilmiş adımların hızı, m/sn; koşu ve tempo yüzde yedi küçük yazılıdır: adımlar biraz daha sık atılır (araclar/hareket_uydur.py yazar). Sondaki harf: r sağa, b geri, l sola. */
    private val GAIT_V = mapOf(
        "walk" to 1.5f, "walkb" to 1.15f, "walkr" to 0.88f, "walkl" to 0.88f,
        "jog" to 2.68f, "jogb" to 1.95f, "jogr" to 1.65f, "jogl" to 1.65f, "run" to 4.10f,
        "crouchwalk" to 1.8f, "crouchwalkb" to 1.6f, "crouchwalkr" to 1.4f, "crouchwalkl" to 1.4f, "crawl" to Game.CRAWL
    )
    private val SIDE4 = arrayOf("", "r", "b", "l")

    /** Vurulan gövdenin yaylı savrulması; art arda gelen mermiler üst üste biner. */
    private fun spring(f: Fighter, dt: Float) {
        if (f.flX == 0f && f.flVX == 0f && f.flZ == 0f && f.flVZ == 0f) return
        val n = if (dt > 0.02f) 2 else 1
        val h = min(dt, 0.05f) / n
        for (i in 0 until n) {
            f.flVX += (-190f * f.flX - 15f * f.flVX) * h; f.flX += f.flVX * h
            f.flVZ += (-190f * f.flZ - 15f * f.flVZ) * h; f.flZ += f.flVZ * h
            f.flVT += (-190f * f.flT - 15f * f.flVT) * h; f.flT = (f.flT + f.flVT * h).coerceIn(-0.4f, 0.4f)
        }
        if (abs(f.flX) + abs(f.flZ) + abs(f.flT) < 0.002f && abs(f.flVX) + abs(f.flVZ) + abs(f.flVT) < 0.03f) { f.flX = 0f; f.flZ = 0f; f.flT = 0f; f.flVX = 0f; f.flVZ = 0f; f.flVT = 0f }
    }

    private fun wrap(a: Float): Float {
        val pi = Math.PI.toFloat()
        return if (a > pi) a - 2f * pi else if (a < -pi) a + 2f * pi else a
    }

    private val dolls = ArrayList<Beden>()

    /** Ölenlerin bedenini başlatır ve yürütür: son yaşadığı duruştan, koşu hızıyla ve merminin itmesiyle yığılır. */
    private fun tickDolls(dt: Float) {
        dolls.clear()
        for (f in game.fighters) { if (f.alive || f.goneT > 22f) f.doll = null; f.doll?.let { dolls.add(it) }; f.lastAge += dt }
        for (f in game.fighters) {
            if (f.alive || f.goneT > 20f || f.doll == null && game.mode == Game.SURVIVE && tooFar(f.x, f.z, 90f)) continue
            var b = f.doll
            if (b == null) {
                if (dolls.size > 9) continue
                val old = f.lastM
                val fresh = old != null && f.lastAge < 0.25f
                if (!fresh) {
                    // Hiç çizilmediyse (kendi bedenin, arkada kalan) hazır duruştan
                    soldier.relax(); soldier.fadeK = 0f; soldier.legYaw = 0f; soldier.flinchA = 0f; soldier.flinchHead = 0f
                    val hold = when (Durus.gun(f).like) { 1, 8 -> "_m"; 2, 9 -> "_r"; 3 -> "_g"; 4 -> "_s"; Weapons.fist.id -> "_b"; else -> "" }
                    soldier.bones(soldier.clips[(if (f.crouch > 0.5f) "crouch" else "idle") + hold] ?: continue, 0.2f, true)
                }
                b = Beden(game.world, f.x, f.y, f.z, if (f.bagSeen > 0) 0.20f else 0.05f)
                val k = f.fallBy
                b.start(if (fresh) old!! else soldier.pose, if (fresh) f.lastYaw else f.yaw, k[5], k[6], k[0], k[1], k[2], k[3], f.hitPart, k[4])
                f.doll = b
                dolls.add(b)
            }
            b.update(min(dt, 0.066f), dolls)
        }
    }

    /** Fizikle yığılan ya da yerde yatan asker. */
    private fun drawFallen(f: Fighter, b: Beden) {
        val bones = soldier.load(b.mats)
        Matrix.setIdentityM(model, 0)
        Matrix.translateM(model, 0, b.bx, b.by, b.bz)
        Matrix.scaleM(model, 0, Beden.S, Beden.S, Beden.S)
        f.runK = 0f
        f.clip = ""
        drawBody(f, bones)
        drawSlung(f, Durus.gun(f), false)
    }

    /** İskeletli asker: hıza göre yürür/koşar, eğilir, ölünce yere yığılır; elinde gerçek silah modeli. */
    private fun drawFighter(f: Fighter, dt: Float) {
        val fallen = f.doll
        if (!f.alive) { if (fallen != null) drawFallen(f, fallen); return }
        val using = f.alive && game.bomb.user === f
        val emo = f.emote >= 0 && f.alive && f.car == null && f.air == 0 && f.landT <= 0f
        val over = emo || f === game.player && game.vaultT > 0f
        val moving = f.speedNow > 0.4f && !using && f.air == 0 && f.landT <= 0f && !over
        val aloft = f.alive && (f.air > 0 || f.landT > 0f)
        val gun = if (over) Weapons.fist else Durus.gun(f)
        val hold = when (gun.like) { 1, 8 -> "_m"; 2, 9 -> "_r"; 3 -> "_g"; 4 -> "_s"; Weapons.fist.id -> if (f.prone > 0.03f) "" else "_b"; else -> "" }
        val way = if (moving) atan2(f.vx * cos(f.yaw) + f.vz * sin(f.yaw), f.vx * sin(f.yaw) - f.vz * cos(f.yaw)) else 0f
        // Yana ve geriye giderken kendi adımları; çok hızlıysa (ateş ederek koşma) bacaklar döner
        val lying = f.prone > 0.03f
        if (!moving || lying || f.speedNow > (if (f.side4 != 0) 3.0f else 2.7f)) f.side4 = 0
        else {
            val a = wrap(wrap(way) - wrap(f.bodyOff))
            if (abs(wrap(a - wrap(f.side4 * 1.5708f))) > 0.96f) f.side4 = if (abs(a) < 0.7854f) 0 else if (abs(a) > 2.3562f) 2 else if (a > 0f) 1 else 3
        }
        val sd = SIDE4[f.side4]
        val clipName = when {
            !f.alive -> f.deathClip
            emo -> "h_${f.emote}"
            over -> "atla"
            f.air == Hava.FALLING -> if (f.dive > 0.45f || f.glide > 0.5f) "dalis" else "fall"
            f.air == Hava.CHUTE -> if (f.low < 7f) "chute" else "glide"
            f.landT > 0f -> "land"
            f.prone > 0.97f -> (if (moving) "crawl" else "prone") + hold
            lying -> "yat$hold"
            f.crouch > 0.5f -> (if (moving) "crouchwalk$sd" else "crouch") + hold
            f.side4 != 0 -> (if (f.speedNow > 1.4f) "jog" else "walk") + sd + hold
            f.speedNow > 3.4f || f === game.player && game.running && f.speedNow > 2.6f -> "run$hold"
            f.speedNow > 2.0f -> "jog$hold"
            moving -> "walk$hold"
            else -> "idle$hold"
        }.let { if (f.hop && !over && f.alive && !aloft) "crouch$hold" else it }.let { if (using) (if (game.bomb.state == Bomb.CARRIED) "use_plant" else "use_defuse") else it }
        if (clipName != f.clip) {
            val gaitOld = GAIT_V[f.clip.substringBefore('_')] != null
            val old = soldier.clips[f.clip]
            f.prevClip = f.clip
            f.prevT = f.animT
            f.fadeLen = if (f.air == Hava.CHUTE) (if (f.prevClip == "fall") 0.10f else 0.6f) else if (f.landT > 0f) 0.09f else FADE
            f.fadeT = f.fadeLen
            val nc = soldier.clips[clipName]
            // Adımın ortasında tempo değişirse aynı ayakla devam et
            f.animT = if (gaitOld && old != null && nc != null && GAIT_V[clipName.substringBefore('_')] != null) f.animT / old.duration * nc.duration else 0f
            f.clip = clipName
        }
        if (f.fadeT > 0f) f.fadeT -= dt
        // Gidilen yön gövdeye göre: bacaklar o yana döner, geriye giderken adımlar tersine oynar
        var legTarget = 0f
        val own = f === game.player
        // Koşan asker bütün gövdesiyle gittiği yöne döner ve silahını çapraz taşır; ateş ederken gösterilen yere döner
        val aimed = f.fireT > 0f || f.flash > 0f || own && (game.aiming || game.input.fire) || f.ai?.state == Game.B_FIGHT
        val menu = f === game.menuMan || game.phase == Game.MENU
        // Tam hızda adım uzamaz, sıklaşır
        val full = clipName.startsWith("run") && f.speedNow > (if (f.fullRun) 4.3f else 4.5f)
        f.fullRun = full
        val sprint = moving && f.alive && !aimed && clipName.startsWith("run")
        // Kendi ilk yardımını arkadan izlerken yana döner: elleri ve malzeme görünür
        val show = own && game.tpOut && f.healT > 0f && !moving
        val turnTo = if (sprint && abs(way) < 2.45f) way else if (show) (if (f.healKind == 1) 0.95f else 1.15f) else 0f
        // Gövde koşarken yaylanarak döner: önce ağır girer, sonra hızlanır, hafifçe taşıp oturur
        if (aimed || show || !moving) { f.bodyOff += (turnTo - f.bodyOff) * min(1f, dt * (if (aimed) 18f else if (show) 6f else 7f)); f.bodyV = 0f }
        else {
            val h = min(dt, 0.033f)
            f.bodyV += ((turnTo - f.bodyOff) * 130f - 17f * f.bodyV) * h
            f.bodyOff += f.bodyV * h
        }
        // Kalkışta öne atılır, dururken geriye yaslanır
        val push = if (own || f.ai != null || f.net) ((f.speedNow - f.speedWas) / max(dt, 0.004f) * 0.03f).coerceIn(-0.16f, 0.16f) else 0f
        f.speedWas = f.speedNow
        f.pushK += ((if (aimed || aloft) 0f else push) - f.pushK) * min(1f, dt * 6f)
        f.runK += ((if (sprint) 1f else if (moving && !aimed && f.crouch < 0.5f) 0.35f else 0f) - f.runK) * min(1f, dt * 7f)
        // Ateş etmiyor, nişan almıyorsa silah göğsün önünde, namlu yana ve aşağı
        val slung = !emo && !aimed && !menu && !using && f.reloadT <= 0f && !(f.rack && f.drawT > f.inT) && f.slot < 2 && !lying && !Durus.healing(f) && !(own && (game.nadeOut || game.throwT > 0f))
        // Koşarken gövde öne yatar, omuzlar adımla döner, dönüşte içe yatar; dururken yan durur
        val low = f.crouch > 0.5f
        val still = emo || f.healT > 0f || menu || using
        val be = if (lying) 0f else f.pushK + if (still) 0f else if (sprint && gun.slot == 3) (if (full) 0.30f else 0.24f) else if (sprint) (if (full) 0.64f else 0.52f) else if (aimed) (if (low) 0.06f else 0.04f) else if (low) 0.18f else if (clipName.startsWith("jog")) 0.20f else if (moving) 0.08f else if (slung) 0.10f else 0f
        val bd = if (still || !slung) 0f else if (sprint) -0.36f else if (moving) (if (low) 0f else -0.15f) else if (low) 0.20f else 0.30f
        f.bendE += (be - f.bendE) * min(1f, dt * (if (aimed) 16f else 8f))
        f.bendD += (bd - f.bendD) * min(1f, dt * (if (aimed) 16f else 6f))
        val head = f.yaw + f.bodyOff
        var hv = head - f.lastWay
        f.lastWay = head
        if (hv > 3.1416f) hv -= 6.2832f else if (hv < -3.1416f) hv += 6.2832f
        val bk = if (sprint) (hv / max(dt, 0.004f) * 0.09f).coerceIn(-0.28f, 0.28f) else 0f
        f.bank += (bk - f.bank) * min(1f, dt * 7f)
        f.carry += ((if (slung) 1f else 0f) - f.carry) * min(1f, dt * (if (aimed) 20f else 8f))
        if (f.carry < 0.004f) f.carry = 0f
        if (!f.alive || f.air > 0) { f.bodyOff = 0f; f.carry = 0f; f.bendE = 0f; f.bendD = 0f; f.bank = 0f }
        // Takım kıyafetinde çanta yoksa silahlar sırta yakın durur
        f.bagSeen = if (game.hava && !menu) f.bag else if (own && kitNow >= Career.FIRST_CIVIL || f === game.menuMan && kitNow >= Career.FIRST_CIVIL) 0 else if (min(f.team, 1) == 0) 2 else 0
        if (moving && f.alive) {
            var a = way - f.bodyOff
            val pi = Math.PI.toFloat()
            if (a > pi) a -= 2f * pi else if (a < -pi) a += 2f * pi
            if (f.side4 != 0) {
                f.backward = false
                legTarget = wrap(a - wrap(f.side4 * 1.5708f)).coerceIn(-0.96f, 0.96f)
            } else {
                f.backward = abs(a) > if (f.backward) 1.6f else 1.95f
                if (f.backward) a -= if (a > 0f) pi else -pi
                legTarget = if (lying) 0f else a.coerceIn(-1.35f, 1.35f)
            }
        }
        f.legYaw += (legTarget - f.legYaw) * min(1f, dt * 9f)
        if (!f.alive) f.legYaw = 0f
        // Ayak kaymasın: animasyon hızı gerçek hızla birebir
        val gv = GAIT_V[clipName.substringBefore('_')]
        var rate = if (gv != null) f.speedNow / gv * (if (f.backward) -1f else 1f) else 1f
        if (gv != null && f.limp > 0.02f) {
            // Yaralı bacağın üstünde az durur, sağlam bacağa çabuk geçer
            val a = 0.5f * f.limp
            rate *= (1f + a * f.limpSide * sin(f.animT / (soldier.clips[clipName]?.duration ?: 1f) * 6.2832f)) / sqrt(1f - a * a)
        }
        f.animT = if (emo) f.emoteT else if (over) game.vaultQ else if (using) game.bomb.useT else if (clipName.startsWith("yat")) f.prone else if (f.air == 0 && f.landT > 0f) Hava.LAND_T - f.landT else f.animT + dt * rate
        val clip = soldier.clips[clipName] ?: return
        val loop = f.alive && !over
        soldier.fadeClip = soldier.clips[f.prevClip]
        soldier.fadeT = f.prevT
        soldier.fadeK = if (f.fadeT > 0f && f.prevClip.isNotEmpty()) smooth(min(1f, f.fadeT / f.fadeLen)) else 0f
        soldier.legYaw = f.legYaw
        // Vurulunca gövde merminin gittiği yöne sarsılır: hızlı savrulma, yavaş toparlanma
        val hk = if (f.hitT > 0f && f.alive) { val q = 1f - f.hitT / Game.HIT_T; if (q < 0.18f) smooth(q / 0.18f) else 1f - smooth((q - 0.18f) / 0.82f) } else 0f
        spring(f, dt)
        val fl = sqrt(f.flX * f.flX + f.flZ * f.flZ)
        soldier.flinchX = if (fl > 1e-4f) f.flX / fl else 0f
        soldier.flinchZ = if (fl > 1e-4f) f.flZ / fl else 1f
        soldier.flinchA = if (fl < 0.002f) 0f else min(0.42f, fl)
        soldier.flinchHead = if (f.hitPart == 3) hk * 0.45f else -0.45f * soldier.flinchA
        if (f.flash > f.flashWas) f.jolt = 1f else f.jolt = max(0f, f.jolt - dt * 7f)
        f.flashWas = f.flash
        val busy = f.alive && !aloft && !using
        // Omuz salınımı kayıttan geliyor; koşarken silahın ağırlığı biraz daha ekler
        f.sway = if (busy && sprint) 0.07f * cos(f.animT / clip.duration * 6.2832f) else 0f
        // Silahın klipteki yeri; gövdenin bütün hareketleri SkinModel.bones içinde buna da işlenir
        soldier.gun(clip, f.animT, loop, soldier.grip)
        val fc0 = soldier.fadeClip
        if (fc0 != null && soldier.fadeK > 0f && f.prevClip.substringAfter('_', "") == clipName.substringAfter('_', "")) {
            soldier.gun(fc0, f.prevT, true, gunMat)
            val o = soldier.grip
            for (i in 0 until 16) o[i] = gunMat[i] * soldier.fadeK + o[i] * (1f - soldier.fadeK)
        }
        System.arraycopy(soldier.grip, 0, gunMat, 0, 16)
        if (busy && !over) {
            // Namlunun bu duruştaki yüksekliği (radyan; aşağı eksi)
            durus.pose(f, dt, if (f === game.player) atan2(-gunMat[9], sqrt(gunMat[8] * gunMat[8] + gunMat[10] * gunMat[10])) else 0f)
        } else if (f.alive && f.air == Hava.CHUTE) durus.hang(f)
        else soldier.relax()
        val bones = soldier.bones(clip, f.animT, loop)
        soldier.reachL[3] = 0f
        soldier.reachR[3] = 0f
        // Ölürse beden bu duruştan yığılır
        val keep = f.lastM ?: FloatArray(bones.size).also { f.lastM = it }
        System.arraycopy(bones, 0, keep, 0, bones.size)
        val turned = if (emo) f.emoteYaw else f.yaw + f.bodyOff
        f.lastYaw = turned
        f.lastAge = 0f
        // Zıplarken bacaklar toplanır: çömelme duruşunda gövde yerinde kalır
        f.tuck += ((if (f.hop && busy && !over) 1f else 0f) - f.tuck) * min(1f, dt * 11f)

        Matrix.setIdentityM(model, 0)
        // Bacağından vurulan biraz çöker
        if (aloft && f.air > 0) {
            val h = if (f.air == Hava.CHUTE) 1.40f else 0.95f
            rig(f, h)
            // Dik dalış: yüzükoyun gövde baş aşağı döner
            if (f.air == Hava.FALLING) Matrix.rotateM(model, 0, -84f * smooth(f.dive.coerceIn(0f, 1f)) - 9f * f.glide, 1f, 0f, 0f)
            if (f.air == Hava.CHUTE) {
                Matrix.rotateM(model, 0, -f.tilt, 1f, 0f, 0f)
                // Bez çekilince gövde aşağıda kalır, ipler gerilince yerine oturur
                Matrix.translateM(model, 0, 0f, 0f, 0.55f * (1f - smooth((f.open / 0.3f).coerceIn(0f, 1f))))
            }
            Matrix.translateM(model, 0, 0f, -h, 0f)
        } else {
            // Gövdenin inip kalkması adım kaydının içinde; koşarken ağırlık basan ayağa biraz daha kayar
            val st = f.animT / clip.duration * 6.2832f
            val run = f.runK
            Matrix.translateM(model, 0, f.x + cos(f.yaw) * 0.10f * f.peek, f.y - (if (f.hitPart == 1) hk * 0.07f else 0f) + 0.42f * f.tuck, f.z + sin(f.yaw) * 0.10f * f.peek)
            Matrix.rotateM(model, 0, -Math.toDegrees((if (aloft) f.airYaw else turned).toDouble()).toFloat(), 0f, 1f, 0f)
            if (lying) {
                // Yatan beden zeminin eğimine uyar (baş ile ayakların altındaki yükseklik farkı)
                val s = sin(f.yaw); val c = cos(f.yaw)
                val hi = game.world.groundAt(f.x + s * 0.2f, f.z - c * 0.2f, 0.1f, f.y)
                val lo = game.world.groundAt(f.x - s * 1.15f, f.z + c * 1.15f, 0.1f, f.y)
                val d = lo - hi
                f.lieTilt += ((if (abs(d) < 0.55f) atan2(d, 1.35f) else 0f) - f.lieTilt) * min(1f, dt * 8f)
                Matrix.rotateM(model, 0, -Math.toDegrees((f.lieTilt * f.prone).toDouble()).toFloat(), 1f, 0f, 0f)
            } else f.lieTilt = 0f
            if (run > 0.01f) Matrix.rotateM(model, 0, run * 0.8f * sin(st), 0f, 0f, 1f)
        }
        Matrix.scaleM(model, 0, 0.96f, 0.96f, 0.96f)
        drawBody(f, bones)
        val ally = f.team == game.player.team
        // Takım arkadaşının başında küçük mavi işaret (yanlışlıkla nişan alma)
        if (ally && f.alive && f !== game.spec && game.phase != Game.MENU) {
            push()
            Matrix.setIdentityM(model, 0)
            Matrix.translateM(model, 0, f.x, f.y + f.height + 0.45f, f.z)
            Matrix.rotateM(model, 0, 45f, 0f, 1f, 0f)
            Matrix.rotateM(model, 0, 45f, 1f, 0f, 0f)
            part(0f, 0f, 0f, 0.14f, 0.14f, 0.14f, rgb(90, 180, 255), 10f)
            pop()
        }

        val healing = Durus.healing(f)
        drawSlung(f, if (healing || over) null else gun, aloft)
        // Elindeki silah (ölünce yere düşer: Game.drops)
        val nadeHand = f === game.player && (game.nadeOut || game.throwT > 0f)
        if (busy && (nadeHand && game.nadeOut || healing)) {
            // Elindeki bomba ya da sağlık malzemesi
            if (healing) drawHealTools(f.healKind)
            else {
                val a = soldier.palmR
                Matrix.translateM(model, 0, a[0], a[1] - 0.02f, a[2] - 0.02f)
                Matrix.scaleM(model, 0, 1.1f, 1.1f, 1.1f)
                drawGun(nadeModels[game.nadeKind], vp, 1.1f)
            }
        }
        if (f.alive && !aloft && gun.slot != 3 && !nadeHand && !healing) {
            System.arraycopy(model, 0, tmp2, 0, 16)
            if (soldier.flinchA != 0f) { Matrix.multiplyMM(tmp, 0, tmp2, 0, soldier.flinchMat, 0); System.arraycopy(tmp, 0, tmp2, 0, 16) }
            Matrix.multiplyMM(model, 0, tmp2, 0, soldier.grip, 0)
            val w = gun
            val gm = gunModels[w.row]
            if (using) drawBombModel(vp, 1f)
            else if (gm != null) {
                // kabza elin içinde
                if (w.like == 10) Matrix.rotateM(model, 0, -62f, 1f, 0f, 0f) // bıçağın ucu ileri bakar
                Matrix.translateM(model, 0, 0f, -gripY(w.row), -gripZ(w.row))
                // Sürgü her atışta gidip gelir, kurarken elle çekilir; şarjör değişirken elin içindedir
                val tr = if (f.flash > 0f) boltTravel(w.row) * min(1f, f.flash / 0.04f) else 0f
                val bz = max(tr, durus.boltZ)
                Matrix.setIdentityM(boltMat, 0); boltMat[14] = bz
                val mc = if (busy) durus.magC else 0f
                Matrix.setIdentityM(magMat, 0)
                if (mc > 0.01f) {
                    // El göğse göre bu kadar gitti; silahın eksenlerine çevrilir
                    val g = soldier.grip
                    val x = -0.24f * mc; val y = -durus.magY * mc; val z = 0.18f * mc
                    for (i in 0..2) magMat[12 + i] = g[i * 4] * x + g[i * 4 + 1] * y + g[i * 4 + 2] * z
                }
                drawGun(gm, vp, mag = if (mc > 0.01f) magMat else null, bolt = if (bz > 0.001f) boltMat else null, hideMag = mc > 0.94f, lod = lodAt(f.x, f.z, 3.5f, 14f), gold = w.gold, own = f === game.player || f === game.menuMan)
                if (w.slot < 2 && near(f.x, f.z)) drawOptic(w.row, game.optic(f, if (w === f.primary) 1 else 0), vp)
                if (f.flash > 0f) {
                    addFlash(w, gm, f)
                }
            }
        }
    }

    /** Askerin gövdesi: kemikler ve model matrisi hazır. */
    /** bare: kendi gözünden (araçta) bakarken kask, yelek katları ve çanta çizilmez. */
    private fun drawBody(f: Fighter, bones: FloatArray, bare: Boolean = false) {
        val kit = min(f.team, 1)
        val own = f === game.player || f === game.menuMan
        val look = if (kit != 0) 0 else if (own) kitNow else if (f.net && game.hava) f.look else 0
        val worn = if (look > 0) kitOf(look) else null
        val civil = worn?.body != null
        val body = worn?.body ?: if (kit == 0) soldier else soldier2
        GLES20.glUseProgram(skinProg)
        GLES20.glDisableVertexAttribArray(aMat)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, if (civil) worn!!.vbo else skinVbo[kit])
        GLES20.glEnableVertexAttribArray(aUV)
        GLES20.glVertexAttribPointer(aUV, 2, GLES20.GL_FLOAT, false, 76, 68)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, worn?.tex ?: soldierTex[kit])
        GLES20.glUniform1f(sMat, 14f)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, 76, 0)
        GLES20.glVertexAttribPointer(aNrm, 3, GLES20.GL_FLOAT, false, 76, 12)
        GLES20.glVertexAttribPointer(aCol, 3, GLES20.GL_FLOAT, false, 76, 24)
        GLES20.glEnableVertexAttribArray(A_BONE)
        GLES20.glVertexAttribPointer(A_BONE, 4, GLES20.GL_FLOAT, false, 76, 36)
        GLES20.glEnableVertexAttribArray(A_WEIGHT)
        GLES20.glVertexAttribPointer(A_WEIGHT, 4, GLES20.GL_FLOAT, false, 76, 52)
        GLES20.glUniform4fv(sB, soldier.nb * 3, bones, 0)
        GLES20.glUniform4fv(sKan, 3, if (game.phase == Game.MENU) noKan else f.blots.also { for (i in f.blotN until 3) it[i * 4 + 3] = 0f }, 0)
        Matrix.multiplyMM(mvp, 0, vp, 0, model, 0)
        GLES20.glUniformMatrix4fv(sMVP, 1, false, mvp, 0)
        GLES20.glUniformMatrix4fv(sModel, 1, false, model, 0)
        // Takımlar kıyafetten ayrılır
        GLES20.glUniform4f(sTint, 1f, 1f, 1f, 1f)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, if (civil) worn!!.ibo else skinIbo[kit])
        // Uzaktaki asker daha az üçgenle çizilir (araclar/hafiflet.py)
        val lod = lodAt(f.x, f.z, 7f, 18f)
        val gr = body.groups
        if (gr == null) GLES20.glDrawElements(GLES20.GL_TRIANGLES, body.lod[lod + 1] - body.lod[lod], GLES20.GL_UNSIGNED_SHORT, body.lod[lod] * 2)
        else if (bare) groups(gr, lod, 0, if (civil) 1 else 2)
        else {
            // Paraşüt türünde kask, yelek ve çanta seviyesine göre; öbür türlerde takımın kendi kıyafeti
            val live = game.hava && game.phase != Game.MENU && f !== game.menuMan
            val vest = if (live) f.vest else if (civil) 0 else 2
            val hat = if (live) f.helmet else if (kit == 0 && !civil) 2 else 0
            val bag = if (live) f.bag else if (kit == 0 && !civil) 2 else 0
            groups(gr, lod, 0, if (vest >= 3) 4 else if (vest == 2) 3 else if (civil && vest == 0) 1 else 2)
            groups(gr, lod, if (hat == 3) 6 else 4 + hat, 5 + hat)
            groups(gr, lod, 8 + bag, 9 + bag)
        }
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
        GLES20.glDisableVertexAttribArray(A_BONE)
        GLES20.glDisableVertexAttribArray(A_WEIGHT)
        GLES20.glDisableVertexAttribArray(aUV)
        GLES20.glUseProgram(prog)
        bindVbo(cubeVbo)
    }

    private fun groups(g: IntArray, lod: Int, a: Int, b: Int) {
        val s = g[lod * 12 + a]
        val n = g[lod * 12 + b] - s
        if (n > 0) GLES20.glDrawElements(GLES20.GL_TRIANGLES, n, GLES20.GL_UNSIGNED_SHORT, s * 2)
    }

    /** Dürbün yalnız yakından seçilir. */
    private fun near(x: Float, z: Float): Boolean { val dx = x - eye[0]; val dz = z - eye[2]; return (dx * dx + dz * dz) * lodK < 28f * 28f }
    private val slungBody = FloatArray(16)
    private val slungBone = FloatArray(16)
    private val slungRest = FloatArray(16)

    /** Elde olmayan silahlar çantaya asılı durur, tabanca kalçadaki kılıftadır. inHand: şu an eldeki. */
    private fun drawSlung(f: Fighter, inHand: Weapon?, aloft: Boolean) {
        if (f.held == null && !aloft && f !== game.menuMan) return
        val dx = f.x - eye[0]
        val dz = f.z - eye[2]
        if ((dx * dx + dz * dz) * lodK > 45f * 45f) return
        System.arraycopy(model, 0, slungBody, 0, 16)
        for (k in 0..1) {
            val w = (if (k == 0) f.primary else f.side) ?: continue
            if (w.slot >= 2) continue
            if (!f.alive && f.slot == 1 - k) continue
            if (!aloft && f.alive && w === inHand) continue
            val gm = gunModels[w.row] ?: continue
            val side = Durus.sideOf(f, w)
            soldier.boneMat(if (side == Durus.HIP) 18 else 3, slungBone)
            Durus.place(side, f.bagSeen, slungRest, if (f.alive) f.prone else 0f)
            Matrix.multiplyMM(tmp2, 0, slungBody, 0, slungBone, 0)
            Matrix.multiplyMM(model, 0, tmp2, 0, slungRest, 0)
            // Sırttaki silah adımla hafifçe sallanır
            if (f.runK > 0.01f && side != Durus.HIP) {
                val a = f.animT / (soldier.clips[f.clip]?.duration ?: 1f) * 6.2832f + k
                Matrix.rotateM(model, 0, f.runK * 2.4f * sin(a * 2f), 1f, 0f, 0f)
                Matrix.rotateM(model, 0, f.runK * 2.0f * sin(a), 0f, 0f, 1f)
            }
            Matrix.translateM(model, 0, 0f, -gripY(w.row), -gripZ(w.row))
            drawGun(gm, vp, lod = max(1, lodAt(f.x, f.z, 3.5f, 14f)), gold = w.gold, own = f === game.player || f === game.menuMan)
            if (near(f.x, f.z)) drawOptic(w.row, game.optic(f, if (k == 0) 1 else 0), vp)
        }
        System.arraycopy(slungBody, 0, model, 0, 16)
    }

    private fun smooth(t: Float) = t * t * (3f - 2f * t)

    // ---------------- Efektler ----------------


    /** Mermi izleri: yeni iz önce gerçek yüzeye oturtulur, sonra hepsi en çok iki çizimde yüzeyin üstüne işlenir. */
    private fun drawHoles() {
        val list = game.impacts
        for (k in list.indices.reversed()) {
            val i = list[k]
            if (i.ready) continue
            i.ready = true
            val on = i.car
            if (on != null) { if (on.wreck || !surfaces.settleCar(i, on)) list.removeAt(k); continue }
            if (!surfaces.settle(i, game.world, texFiles)) { list.removeAt(k); continue }
            if (inView(i.x, i.y, i.z, 0.5f)) game.fx.chip(i.x, i.y, i.z, i.nx, i.ny, i.nz, i.kind)
        }
        var n = 0
        var solid = 0
        for (pass in 0..1) {
            for (i in list) {
                if (pass == 0) i.car?.let { Surfaces.follow(i, it) }
                if ((i.kind == Surfaces.GLASS) != (pass == 1) || n + Surfaces.QUAD > izOut.size || !inView(i.x, i.y, i.z, 0.2f)) continue
                Surfaces.quad(i, izOut, n)
                n += Surfaces.QUAD
            }
            if (pass == 0) solid = n / 6
        }
        if (n == 0) return
        GLES20.glUseProgram(izProg)
        for (a in WORLD_AT) GLES20.glDisableVertexAttribArray(a)
        izBuf.position(0)
        izBuf.put(izOut, 0, n)
        izBuf.position(0)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, izVbo)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, n * 4, izBuf, GLES20.GL_DYNAMIC_DRAW)
        for (a in 0..2) {
            GLES20.glEnableVertexAttribArray(izAt[a])
            GLES20.glVertexAttribPointer(izAt[a], 3 - a, GLES20.GL_FLOAT, false, 24, if (a == 0) 0 else if (a == 1) 12 else 20)
        }
        GLES20.glUniformMatrix4fv(izMvp, 1, false, vp, 0)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, izTex)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glDepthMask(false)
        GLES20.glEnable(GLES20.GL_POLYGON_OFFSET_FILL)
        GLES20.glPolygonOffset(-2f, -4f)
        if (solid > 0) {
            GLES20.glUniform1f(izCam, 0f)
            GLES20.glBlendFunc(GLES20.GL_DST_COLOR, GLES20.GL_SRC_COLOR)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, solid)
        }
        if (n / 6 > solid) {
            GLES20.glUniform1f(izCam, 1f)
            GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_ALPHA)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, solid, n / 6 - solid)
        }
        GLES20.glDisable(GLES20.GL_POLYGON_OFFSET_FILL)
        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
        for (a in izAt) GLES20.glDisableVertexAttribArray(a)
        GLES20.glUseProgram(prog)
        bindVbo(cubeVbo)
    }

    /** Kan: uçan damlalar, yüzeydeki lekeler ve yatanın altında büyüyen birikinti; efektlerle birlikte tek seferde çizilir. */
    private fun drawBlood() {
        for (f in game.fighters) {
            val b = f.doll ?: continue
            if (f.fallBy[2] == 0f || b.pool < 0.9f) continue
            val head = f.hitPart == 3
            val x = b.px(if (head) Beden.HD else Beden.WA); val y = b.py(if (head) Beden.HD else Beden.WA); val z = b.pz(if (head) Beden.HD else Beden.WA)
            if (!inView(x, y, z, 1f)) continue
            val k = smooth(((b.pool - 0.9f) / 7f).coerceIn(0f, 1f))
            game.fx.stain(x, game.world.groundAt(x, z, 0.05f, y - 0.2f), z, 0f, 1f, 0f, 0.10f + (if (head) 0.36f else 0.50f) * k, f.nid + b.bx * 7f, Fx.POOL, 0.93f)
        }
        for (b in game.bloods) {
            if (!inView(b.x, b.y, b.z, 0.3f)) continue
            if (b.stuck) game.fx.stain(b.x, b.y, b.z, b.nx, b.ny, b.nz, b.size, b.rot, b.tile, 0.9f * min(1f, b.life / 3f))
            else game.fx.drop(b.x, b.y, b.z, b.vx, b.vy, b.vz, b.size)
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

    private val toolBase = FloatArray(16)
    private val toolBolt = FloatArray(16)
    private val pA = FloatArray(3)
    private val pB = FloatArray(3)

    /** toolBase uzayında, y ekseni (dx, dy, dz) yönüne bakan eşyanın yeri: model matrisine yazılır. s: kalınlık, sy: boy ölçeği. */
    private fun along(x: Float, y: Float, z: Float, dx: Float, dy: Float, dz: Float, s: Float, sy: Float) {
        val l = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(1e-5f)
        val ux = dx / l; val uy = dy / l; val uz = dz / l
        // Yan eksen: yön × (yukarı ya da sağ)
        val side = abs(uy) > 0.95f
        var ax = if (side) 0f else -uz
        var ay = if (side) uz else 0f
        var az = if (side) -uy else ux
        val n = sqrt(ax * ax + ay * ay + az * az).coerceAtLeast(1e-5f)
        ax /= n; ay /= n; az /= n
        val o = toolMat
        o[0] = ax * s; o[1] = ay * s; o[2] = az * s; o[3] = 0f
        o[4] = ux * sy; o[5] = uy * sy; o[6] = uz * sy; o[7] = 0f
        o[8] = (ay * uz - az * uy) * s; o[9] = (az * ux - ax * uz) * s; o[10] = (ax * uy - ay * ux) * s; o[11] = 0f
        o[12] = x; o[13] = y; o[14] = z; o[15] = 1f
        Matrix.multiplyMM(model, 0, toolBase, 0, o, 0)
    }
    private val toolMat = FloatArray(16)

    private fun plunger(press: Float): FloatArray {
        Matrix.setIdentityM(toolBolt, 0)
        toolBolt[13] = 0.036f * press
        return toolBolt
    }

    /** Dışarıdan görünen askerin elindeki iğne, hap şişesi ya da sargı (geçerli model matrisi askerin gövdesi). */
    private fun drawHealTools(kind: Int) {
        val t = durus.med
        System.arraycopy(model, 0, toolBase, 0, 16)
        val a = durus.item
        along(a[0], a[1], a[2], a[3], a[4], a[5], if (kind == 2) 1.7f else 1.55f, if (kind == 2) 1.7f else 1.55f)
        when (kind) {
            2 -> drawGun(needleTool, vp, 1.1f, bolt = plunger(t.press), bodyMat = 14f)
            0 -> {
                drawGun(pillTool, vp, 1.1f, bodyMat = 14f)
                val b = durus.cap
                if (t.cap < 0.98f) { along(b[0], b[1], b[2], 0f, 1f, 0f, 1.55f, 1.55f); drawGun(capTool, vp, 1.1f, bodyMat = 14f) }
            }
            else -> {
                drawGun(rollTool, vp, 1.1f, bodyMat = 14f)
                val s = durus.strip
                along(s[0], s[1], s[2], s[3], s[4], s[5], 0.012f, sqrt(s[3] * s[3] + s[4] * s[4] + s[5] * s[5]))
                drawGun(wrapTool, vp, 1.1f, bodyMat = 14f)
                val w = durus.wrap
                if (t.wrap > 0f) { along(w[0], w[1], w[2], w[3], w[4], w[5], 0.062f, w[6]); drawGun(wrapTool, vp, 1.1f, bodyMat = 14f) }
            }
        }
        System.arraycopy(toolBase, 0, model, 0, 16)
    }

    /** Birinci şahısta sağlık malzemesi kullanma: eller fp_h klibinden, eşyalar klipteki yerinde. */
    private fun drawHealView() {
        val p = game.player
        val kind = p.healKind.coerceIn(0, 2)
        val clip = arms.clips["fp_h$kind"] ?: return
        arms.fadeK = 0f
        lastGun = -1
        adsK = 0f
        val q = (1f - p.healT / Hava.MED_TIME[kind]).coerceIn(0f, 1f)
        val mv = min(1f, p.speedNow / 3.5f)
        Matrix.multiplyMM(vpVm, 0, projVm, 0, view, 0)
        System.arraycopy(camWorld, 0, armModel, 0, 16)
        Matrix.translateM(armModel, 0, sin(game.bob) * 0.012f * mv, -abs(cos(game.bob)) * 0.012f * mv, 0f)
        drawArms(clip, null, q)
        durus.med.set(kind, q)
        arms.gun(clip, q, false, gunMat)
        Matrix.multiplyMM(model, 0, armModel, 0, gunMat, 0)
        when (kind) {
            2 -> drawGun(needleTool, vpVm, 1.15f, bolt = plunger(durus.med.press), bodyMat = 14f)
            0 -> {
                drawGun(pillTool, vpVm, 1.15f, bodyMat = 14f)
                arms.gunPart(clip, q, 0, gunMat)
                Matrix.multiplyMM(model, 0, armModel, 0, gunMat, 0)
                drawGun(capTool, vpVm, 1.15f, bodyMat = 14f)
                // Avuca dökülen iki hap
                if (q in 0.45f..0.76f) {
                    arms.bones(clip, q, false)
                    arms.point(1, -0.790f, 1.428f, 0.052f, pA)
                    arms.point(1, -0.812f, 1.430f, 0.040f, pB)
                    System.arraycopy(armModel, 0, toolBase, 0, 16)
                    for (n in 0..1) {
                        val a = if (n == 0) pA else pB
                        val fall = 1f - ((q - 0.45f - n * 0.03f) / 0.04f).coerceIn(0f, 1f)
                        if (fall >= 1f) continue
                        along(a[0], a[1] + 0.05f * fall, a[2], 0.8f - n, 0.1f, 0.5f, 0.42f, 0.62f)
                        drawGun(capTool, vpVm, 1.9f, bodyMat = 14f)
                    }
                }
            }
            else -> {
                drawGun(rollTool, vpVm, 1.15f, bodyMat = 14f)
                val w = durus.med.wrap
                arms.bones(clip, q, false)
                arms.point(0, -0.463f, 1.465f, 0.073f, pA)
                arms.point(1, -0.706f, 1.465f, 0.065f, pB)
                var dx = pA[0] - pB[0]; var dy = pA[1] - pB[1]; var dz = pA[2] - pB[2]
                val l = sqrt(dx * dx + dy * dy + dz * dz)
                dx /= l; dy /= l; dz /= l
                System.arraycopy(armModel, 0, toolBase, 0, 16)
                if (w > 0f) {
                    along(pB[0] + dx * 0.012f, pB[1] + dy * 0.012f, pB[2] + dz * 0.012f, dx, dy, dz, 0.047f, 0.022f + 0.155f * w)
                    drawGun(wrapTool, vpVm, 1.15f, bodyMat = 14f)
                }
                // Kolla rulo arasındaki açılmış şerit
                val n = sqrt(dx * dx + dy * dy).coerceAtLeast(1e-4f)
                val ax = dy / n; val ay = -dx / n
                val bx = -dz * ay; val by = dz * ax; val bz = dx * ay - dy * ax
                val a = w * 25.133f + 0.4f
                val s = 0.02f + 0.150f * w
                val ux = bx * cos(a) - ax * sin(a); val uy = by * cos(a) - ay * sin(a); val uz = bz * cos(a)
                val x = pB[0] + dx * s - ux * 0.040f; val y = pB[1] + dy * s - uy * 0.040f; val z = pB[2] + dz * s - uz * 0.040f
                val ex = gunMat[12] - x; val ey = gunMat[13] - y; val ez = gunMat[14] - z
                along(x, y, z, ex, ey, ez, 0.010f, sqrt(ex * ex + ey * ey + ez * ez))
                drawGun(wrapTool, vpVm, 1.15f, bodyMat = 14f)
            }
        }
    }

    /** Havadaki gövde ve paraşütün ortak duruşu: omuz hizası (h) çevresinde gidilen yöne yatar. */
    private fun rig(f: Fighter, h: Float) {
        val sway = if (f.air == Hava.CHUTE) 2.2f * sin(System.nanoTime() / 1000000L % 100000L * 0.0015f + f.team) else 0f
        Matrix.translateM(model, 0, f.x, f.y + h, f.z)
        Matrix.rotateM(model, 0, -Math.toDegrees(f.airYaw.toDouble()).toFloat(), 0f, 1f, 0f)
        Matrix.rotateM(model, 0, -f.leanF, 1f, 0f, 0f)
        Matrix.rotateM(model, 0, -f.leanR + sway, 0f, 0f, 1f)
    }

    /** Oyuncu paraşütü: önce ince bir şerit gibi çekilir, sonra dolup hafif taşarak açılır; yere inince arkaya yığılır. */
    private fun drawChute(f: Fighter) {
        val o = f.open
        Matrix.setIdentityM(model, 0)
        if (f.air == 0) {
            val q = 1f - o
            Matrix.translateM(model, 0, f.x, f.y + 1.40f * o * o, f.z)
            Matrix.rotateM(model, 0, -Math.toDegrees(f.airYaw.toDouble()).toFloat(), 0f, 1f, 0f)
            // Kubbe geriye devrilir, havası kaçtıkça yassılır ve büzülür
            Matrix.rotateM(model, 0, 84f * smooth(min(1f, q * 1.35f)), 1f, 0f, 0f)
            Matrix.scaleM(model, 0, 1f - 0.30f * q, 1f - 0.15f * q, max(0.05f, 1f - 1.25f * q))
        } else {
            rig(f, 1.40f)
            val q = ((o - 0.28f) / 0.72f).coerceIn(0f, 1f)
            val s = smooth(q)
            val k = 0.10f + 0.90f * s + 0.10f * sin(3.1416f * ((q - 0.55f) / 0.45f).coerceIn(0f, 1f))
            // Dolana dek arkadan sürüklenip çırpınır; dolunca hafifçe nefes alır
            val ms = System.nanoTime() / 1000000L % 100000L
            // Dönüşte kubbe gövdeden önce yatar ve içe döner; çekilen yan aşağı bükülür
            Matrix.rotateM(model, 0, -f.leanR * 0.28f * s, 0f, 0f, 1f)
            Matrix.rotateM(model, 0, -f.leanR * 0.30f * s, 0f, 1f, 0f)
            Matrix.rotateM(model, 0, 34f * (1f - s) + 3f * sin(ms * 0.031f) * (1f - s), 1f, 0f, 0f)
            Matrix.rotateM(model, 0, 5f * sin(ms * 0.043f) * (1f - s), 0f, 0f, 1f)
            val b = 1f + (0.012f + 0.05f * (1f - s)) * sin(ms * 0.006f + f.team)
            Matrix.scaleM(model, 0, k * b, 1.30f - 0.30f * s, k / b)
        }
        drawGun(chuteModel, vp, 1f, bodyMat = 14f)
    }

    /** Yardım sandığının paraşütü. o: açıklık. */
    private fun canopy(m: TexModel, x: Float, y: Float, z: Float, yaw: Float, lean: Float, o: Float, down: Boolean, s: Float) {
        Matrix.setIdentityM(model, 0)
        if (down) {
            // Sönerken arkaya yığılır
            Matrix.translateM(model, 0, x, y * o - 0.4f * (1f - o), z)
            Matrix.rotateM(model, 0, yaw, 0f, 1f, 0f)
            Matrix.translateM(model, 0, 0f, 0f, 2.6f * (1f - o))
            Matrix.scaleM(model, 0, s, s * (0.06f + 0.94f * o * o), s)
        } else {
            Matrix.translateM(model, 0, x, y, z)
            Matrix.rotateM(model, 0, yaw, 0f, 1f, 0f)
            Matrix.rotateM(model, 0, lean, 0f, 0f, 1f)
            val k = 0.18f + 0.82f * smooth(o)
            Matrix.scaleM(model, 0, s * k, s * (0.7f + 0.3f * o), s * k)
        }
        drawGun(m, vp, 1f, bodyMat = 14f)
    }

    private fun drawPlane(a: Plane) {
        if (!a.on || !inView(a.x, a.y, a.z, 14f)) return
        val yaw = -Math.toDegrees(a.yaw.toDouble()).toFloat()
        Matrix.setIdentityM(model, 0)
        Matrix.translateM(model, 0, a.x, a.y, a.z)
        Matrix.rotateM(model, 0, yaw, 0f, 1f, 0f)
        drawGun(planeModel, vp, 1f, bodyMat = 18f)
        for (k in -1..1 step 2) {
            Matrix.setIdentityM(model, 0)
            Matrix.translateM(model, 0, a.x, a.y, a.z)
            Matrix.rotateM(model, 0, yaw, 0f, 1f, 0f)
            Matrix.translateM(model, 0, 3.6f * k, 1.35f, -4.3f)
            Matrix.rotateM(model, 0, a.spin * k, 0f, 0f, 1f)
            drawGun(propeller, vp, 1f, bodyMat = 14f)
        }
    }

    /** Uçaklar, yardım sandığı ve yerdeki sağlık malzemeleri. */
    private fun drawHava() {
        drawPlane(game.lift)
        drawPlane(game.cargo)
        val c = game.crate
        if (c != null && inView(c.x, c.y + 2.5f, c.z, 5f)) {
            if (c.landed || c.y < 25f) drawDisc(c.x, c.floor + 0.012f, c.z, if (c.landed) 1.15f else 0.9f, if (c.landed) 0.55f else 0.4f)
            val lean = if (c.landed) 0f else 5f * sin(c.sway * 1.3f)
            Matrix.setIdentityM(model, 0)
            Matrix.translateM(model, 0, c.x, c.y, c.z)
            Matrix.rotateM(model, 0, lean, 0f, 0f, 1f)
            // Açılan sandık boşalır, son saniyede yere gömülür
            if (c.opened && c.life < 1f) Matrix.scaleM(model, 0, 1f, max(0.02f, c.life), 1f)
            drawGun(crateModel, vp, if (c.opened) 0.6f else 1.05f, bodyMat = 14f)
            if (c.chute > 0f) canopy(crateChute, c.x, c.y + Crate.TALL, c.z, 0f, lean, c.chute, c.landed, 0.85f)
        }
        val t = System.nanoTime() / 1000000L % 100000L * 0.001f
        for (m in game.meds) {
            if (m.wait > 0f || !inView(m.x, m.y + 0.2f, m.z, 0.5f)) continue
            val dx = m.x - eye[0]
            val dz = m.z - eye[2]
            if (dx * dx + dz * dz > (if (game.mode == Game.SURVIVE) 26f * 26f else 45f * 45f) || eye[1] > 25f) continue
            // Yerde durur: yelek ve çanta sırtüstü yatar, kask, kutu ve dürbün dibinin üstüne oturur (kalıplar asker üstündeki yüksekliğinde)
            if (m.kind >= Hayatta.AMMO) { drawSmall(m); continue }
            val gear = m.kind >= Hava.GEAR && m.kind < Hava.OPTIC
            val s = if (m.kind >= Hava.OPTIC) 2.2f else if (gear) 1.1f else 1.15f
            drawDisc(m.x, m.y + 0.012f, m.z, if (gear) 0.34f else 0.24f, 0.55f)
            Matrix.setIdentityM(model, 0)
            Matrix.translateM(model, 0, m.x, m.y + 0.005f, m.z)
            Matrix.rotateM(model, 0, m.x * 70f + m.z * 40f, 0f, 1f, 0f)
            Matrix.scaleM(model, 0, s, s, s)
            val o = medRest[if (m.kind >= Hava.OPTIC) 0 else m.kind]
            if (o[0] != 0f) Matrix.rotateM(model, 0, o[0], 1f, 0f, 0f)
            Matrix.translateM(model, 0, 0f, -o[1], -o[2])
            drawGun(if (m.kind >= Hava.OPTIC) opticModels[m.kind - Hava.OPTIC] else medModels[m.kind], vp, 0.92f + 0.12f * sin(t * 3f), bodyMat = 14f)
        }
    }

    /** Kameradan bu kadar uzakta mı (dürbün büyütmesi sayılır)? */
    private fun tooFar(x: Float, z: Float, r: Float): Boolean { val dx = x - eye[0]; val dz = z - eye[2]; return (dx * dx + dz * dz) * lodK > r * r }

    /** Mermi kutusu ve yerdeki bombalar. */
    private fun drawSmall(m: Med) {
        val nade = m.kind >= Hayatta.NADE
        drawDisc(m.x, m.y + 0.012f, m.z, 0.17f, 0.55f)
        Matrix.setIdentityM(model, 0)
        Matrix.translateM(model, 0, m.x, m.y + (if (nade) 0.045f else 0.004f), m.z)
        Matrix.rotateM(model, 0, m.x * 70f + m.z * 40f, 0f, 1f, 0f)
        if (nade) { Matrix.rotateM(model, 0, 90f, 1f, 0f, 0f); Matrix.scaleM(model, 0, 1.4f, 1.4f, 1.4f); drawGun(nadeModels[m.kind - Hayatta.NADE], vp, 1.2f, lod = 1) }
        else { Matrix.scaleM(model, 0, 1.25f, 1.25f, 1.25f); drawGun(ammoModels[m.kind - Hayatta.AMMO], vp, 1.1f, bodyMat = 14f, lod = lodAt(m.x, m.z, 3f, 8f)) }
    }

    /** Kapı renkleri (ahşap dokunun çarpanı): beyaz, ceviz, yeşil, mavi, bordo. */
    private val DOOR_TINT = arrayOf(floatArrayOf(1.35f, 1.35f, 1.32f), floatArrayOf(0.62f, 0.46f, 0.34f), floatArrayOf(0.42f, 0.62f, 0.46f), floatArrayOf(0.42f, 0.56f, 0.78f), floatArrayOf(0.66f, 0.28f, 0.24f))

    private fun drawDoors(wd: World) {
        for (d in wd.doors) {
            if (!inView(d.x, 1.1f, d.z, 1.4f) || tooFar(d.x, d.z, 110f)) continue
            val s = smooth(d.k.coerceIn(0f, 1f)) * 102f * d.side
            Matrix.setIdentityM(model, 0)
            if (d.alongZ) { Matrix.translateM(model, 0, d.x, 0.02f, d.z - d.w / 2f); Matrix.rotateM(model, 0, s - 90f, 0f, 1f, 0f) }
            else { Matrix.translateM(model, 0, d.x - d.w / 2f, 0.02f, d.z); Matrix.rotateM(model, 0, -s, 0f, 1f, 0f) }
            Matrix.scaleM(model, 0, d.w, d.h, 1f)
            drawGun(doorModel, vp, 0.95f, bodyMat = 14f, tint = DOOR_TINT[d.col.coerceIn(0, 4)])
        }
    }

    private val carBase = FloatArray(16)
    private val carBody = FloatArray(16)
    private val carPart = FloatArray(16)

    /** İ numaralı tekerin inmesi (metre): inik lastikte jant yere yaklaşır, teker kopmuşsa araç dingilinin üstüne oturur. */
    private fun sag(a: Arac, i: Int) = if (a.lost shr i and 1 == 1) a.rad(i) * 0.62f else a.flat[i] * a.rad(i) * (if (a.moto) 0.17f else 0.25f)

    /** Aracın yerdeki duruşu (carBase) ve yatmış gövdesi (carBody). */
    private fun carPose(a: Arac) {
        Matrix.setIdentityM(carBase, 0)
        Matrix.translateM(carBase, 0, a.x, a.y, a.z)
        Matrix.rotateM(carBase, 0, 180f - Math.toDegrees(a.yaw.toDouble()).toFloat(), 0f, 1f, 0f)
        System.arraycopy(carBase, 0, carBody, 0, 16)
        val h = if (a.moto) 0f else 0.42f
        // İnik lastiğin köşesi çöker
        val d0 = sag(a, 0); val d1 = if (a.moto) d0 else sag(a, 1)
        val d2 = sag(a, 2); val d3 = if (a.moto) d2 else sag(a, 3)
        val side = if (a.moto) 0f else (d0 + d2 - d1 - d3) / (4f * a.aside(0))
        val nose = (d2 + d3 - d0 - d1) / (2f * (a.ahead(2) - a.ahead(0)))
        Matrix.translateM(carBody, 0, 0f, h - (d0 + d1 + d2 + d3) / 4f + (if (a.moto && a.wreck) 0.2f * sin(abs(a.roll)) + (d0 + d2) / 2f else 0f), 0f)
        Matrix.rotateM(carBody, 0, (side - a.roll) * 57.3f, 0f, 0f, 1f)
        Matrix.rotateM(carBody, 0, (nose + a.tilt) * 57.3f, 1f, 0f, 0f)
        Matrix.translateM(carBody, 0, 0f, -h, 0f)
    }

    /** carPart'taki tekerin altı yerin (dünyada ground) altına inmez. */
    private fun flatten(ground: Float) = GLES20.glUniform4f(uEz, carPart[1], carPart[5], carPart[9], carPart[13] - ground)

    /** Şehir arabasının tekeri (dokusu bağlı olmalı); carBase'e göre. a: parlaklık. */
    private fun drawWheel(kind: Int, i: Int, turn: Float, spin: Float, drop: Float, a: Float, lod: Int, k: Float = 0.95f) {
        val p = wheelModel.parts[kind]
        System.arraycopy(carBase, 0, carPart, 0, 16)
        Matrix.translateM(carPart, 0, if (i % 2 == 0) -Arac.TRACK[kind] else Arac.TRACK[kind], Arac.WHEEL[kind] - drop, if (i >= 2) Arac.FRONT[kind] else Arac.REAR[kind])
        if (i >= 2) Matrix.rotateM(carPart, 0, turn, 0f, 1f, 0f)
        Matrix.rotateM(carPart, 0, spin, 1f, 0f, 0f)
        if (i % 2 == 0) Matrix.rotateM(carPart, 0, 180f, 0f, 1f, 0f)
        setModel(carPart, vp)
        bindTexVbo(p.vbo)
        GLES20.glUniform1f(uMatU, 18f)
        GLES20.glUniform4f(uTint, k, k, k, a)
        if (drop > 0f) flatten(carBase[13])
        drawModelPart(p, lod)
        if (drop > 0f) GLES20.glUniform4f(uEz, 0f, 0f, 0f, 0f)
    }

    /** Parçaların parlaklığı: sabit parça, boya, cam, tekerler, bez. */
    private fun gloss(a: Arac, role: Int) = if (a.wreck) -1f else if (role == 9) 0.04f else if (a.kind < 4) 1f else if (role == 2) 2.6f else if (role == 1) (if (a.kind == 6) 0.32f else 0.75f) else if (a.moto) (if (role in 3..6) 0.12f else 0.7f) else 0.08f

    private fun drawCar(a: Arac) {
        if (!inView(a.x, a.y + 1f, a.z, 3.2f) || tooFar(a.x, a.z, if (a.moto) 95f else 135f)) return
        val m = carModel(a)
        val mine = game.inCab && a === game.player.car
        val lod = if (a.moto) lodAt(a.x, a.z, 6f, 16f) else lodAt(a.x, a.z, 9f, 24f)
        // Altındaki gölge
        if (!tooFar(a.x, a.z, 70f)) {
            for (i in -1..1) drawDisc(a.x + a.fx * a.len * 0.27f * i, a.y + 0.014f + 0.001f * i, a.z + a.fz * a.len * 0.27f * i, if (a.moto) 0.5f else a.half * 1.35f, if (a.moto) 0.45f else 0.5f)
            // Tekerin yere değdiği yer koyudur
            if (!a.moto && lod == 0) for (i in 0..3) if (a.lost shr i and 1 == 0) drawDisc(a.x + a.fx * a.ahead(i) - a.fz * a.aside(i), a.y + 0.018f + 0.0006f * i, a.z + a.fz * a.ahead(i) + a.fx * a.aside(i), 0.30f, 0.6f)
        }
        carPose(a)
        val spin = (a.wheel * 57.29578f) % 360f
        val turn = -a.steer * 57.3f
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, m.tex)
        for (p in m.parts) {
            val role = p.mat / 10
            // Yanan aracın camı patlamış, bezi kül olmuştur
            if (a.wreck && !a.moto && (role == 2 || role == 7)) continue
            if (a.open && (role == 7 || p.mat == 21) || role == 2 && mine) continue
            var soft = false
            if (role < 3 || role == 7 && !a.moto) setModel(carBody, vp)
            else {
                // Arabanın tekerleri yerde kalır, motosikletinkiler gövdeyle yatar
                System.arraycopy(if (a.moto || role >= 8) carBody else carBase, 0, carPart, 0, 16)
                if (role >= 8 && lod > 1) continue
                if (role == 8) {
                    // Direksiyon kendi ekseninde döner
                    val o = Arac.RIM[a.kind - 4]
                    Matrix.translateM(carPart, 0, o[0], o[1], o[2])
                    Matrix.rotateM(carPart, 0, -a.turnA, 0f, o[3], o[4])
                    Matrix.translateM(carPart, 0, -o[0], -o[1], -o[2])
                }
                if (a.moto && role >= 5) {
                    // Çatalın geriye yatık ekseni çevresinde döner
                    Matrix.translateM(carPart, 0, 0f, 1.0f, 0.415f)
                    Matrix.rotateM(carPart, 0, -a.turnA, 0f, 0.916f, -0.401f)
                    Matrix.translateM(carPart, 0, 0f, -1.0f, -0.415f)
                }
                if (role == 9 && p.mat < 92) {
                    // Hız (90) ve devir (91) ibresi: 270 derecelik kadran
                    val o = Arac.DIAL[a.kind - 4]
                    val on = a.driver != null && !a.wreck
                    val x = o[0] + (if (p.mat == 90) o[5] else -o[5])
                    Matrix.translateM(carPart, 0, x, o[1], o[2])
                    Matrix.rotateM(carPart, 0, 135f - 270f * (if (!on) 0f else if (p.mat == 90) a.dial else a.dialR).coerceIn(0f, 1f), 0f, o[3], o[4])
                    Matrix.translateM(carPart, 0, -x, -o[1], -o[2])
                }
                if (role < 7) {
                    val i = role - 3
                    if (a.lost shr i and 1 == 1) continue
                    val front = i >= 2
                    val cx = -a.aside(i)
                    val cy = a.rad(i)
                    val cz = a.ahead(i)
                    val d = sag(a, i)
                    soft = d > 0f
                    Matrix.translateM(carPart, 0, cx, if (a.moto) cy else cy - d, cz)
                    if (front && !a.moto) Matrix.rotateM(carPart, 0, turn, 0f, 1f, 0f)
                    Matrix.rotateM(carPart, 0, spin, 1f, 0f, 0f)
                    Matrix.translateM(carPart, 0, -cx, -cy, -cz)
                    if (soft) flatten(a.y)
                }
                setModel(carPart, vp)
            }
            bindTexVbo(p.vbo)
            GLES20.glUniform1f(uMatU, 18f)
            val g = gloss(a, role)
            if (role == 1 && a.kind > 4 && !a.wreck) { val q = PAINT[(a.paint % 10).coerceIn(0, 4)]; GLES20.glUniform4f(uTint, q[0], q[1], q[2], g) } else GLES20.glUniform4f(uTint, 0.95f, 0.95f, 0.95f, g)
            drawModelPart(p, lod)
            if (soft) GLES20.glUniform4f(uEz, 0f, 0f, 0f, 0f)
        }
        if (a.kind < 4) {
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, wheelModel.tex)
            for (i in 0..3) if (a.lost shr i and 1 == 0) drawWheel(a.kind, i, turn, spin, sag(a, i), if (a.wreck) -1f else 0.05f, lod)
        }
        bindVbo(cubeVbo)
    }

    /** Patlayan araçtan kopan tekerler. */
    private fun drawShards() {
        for (s in game.shards) {
            if (!inView(s.x, s.y + 0.3f, s.z, 0.6f) || tooFar(s.x, s.z, 80f)) continue
            val own = s.kind > 3
            val m = if (s.kind == 4) motorModel else if (own) propModels[s.kind - 1] else wheelModel
            val p = (if (own) m.parts.firstOrNull { it.mat / 10 == s.wheel + 3 } else m.parts[s.kind]) ?: continue
            Matrix.setIdentityM(carPart, 0)
            val e = smooth(s.lie)
            Matrix.translateM(carPart, 0, s.x, s.y + s.r * (1f - e) + 0.11f * e, s.z)
            Matrix.rotateM(carPart, 0, 180f - s.yaw * 57.3f, 0f, 1f, 0f)
            Matrix.rotateM(carPart, 0, e * 88f, 0f, 0f, 1f)
            Matrix.rotateM(carPart, 0, (s.spin * 57.3f) % 360f, 1f, 0f, 0f)
            if (own) Matrix.translateM(carPart, 0, if (s.kind == 4) 0f else if (s.wheel % 2 == 0) Arac.TRACK[s.kind] else -Arac.TRACK[s.kind], -s.r, if (s.wheel >= 2) -Arac.FRONT[s.kind] else -Arac.REAR[s.kind])
            setModel(carPart, vp)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, m.tex)
            bindTexVbo(p.vbo)
            GLES20.glUniform1f(uMatU, 18f)
            GLES20.glUniform4f(uTint, 0.95f, 0.95f, 0.95f, -1f)
            drawModelPart(p, 1)
        }
        bindVbo(cubeVbo)
    }

    /** Motosiklet sürücüsü: oturur, elleri gidonda; gövdesi motorla birlikte yatar (araclar/surus.py). */
    private fun drawRider(f: Fighter, a: Arac, dt: Float) {
        val clip = soldier.clips[if (a.moto) "surus" else "surus2"] ?: return
        soldier.relax()
        soldier.fadeK = 0f
        soldier.legYaw = 0f
        soldier.flinchA = 0f
        soldier.flinchHead = 0f
        f.animT += dt
        val bones = soldier.bones(clip, f.animT, true)
        carPose(a)
        System.arraycopy(carBody, 0, model, 0, 16)
        // Arabalarda sürücü koltuğu soldadır
        val seat = Arac.SEAT[a.kind - 4]
        Matrix.translateM(model, 0, seat[0], seat[1], seat[2])
        // Eller direksiyonla döner; çok çevrilince simit avucun içinde kayar
        val o = Arac.RIM[a.kind - 4]
        val turn = if (a.moto) a.turnA else 58f * kotlin.math.tanh(a.turnA / 58f)
        soldier.steer(bones, -turn / 57.3f, (o[1] - seat[1]) / 0.96f, -(o[2] - seat[2]) / 0.96f, o[3], -o[4], if (a.moto) 0f else 0.56f)
        val own = f === game.player && game.inCab
        if (own) soldier.headless(bones)
        Matrix.rotateM(model, 0, 180f, 0f, 1f, 0f)
        Matrix.scaleM(model, 0, 0.96f, 0.96f, 0.96f)
        f.runK = 0f
        f.bagSeen = f.bag
        f.clip = ""
        drawBody(f, bones, own)
        if (!own) drawSlung(f, null, false)
    }

    private fun drawGrenades() {
        for (g in game.grenades) {
            Matrix.setIdentityM(model, 0)
            Matrix.translateM(model, 0, g.x, g.y, g.z)
            Matrix.rotateM(model, 0, Math.toDegrees(g.spin.toDouble()).toFloat(), 1f, 0f, 0.3f)
            Matrix.scaleM(model, 0, 1.3f, 1.3f, 1.3f)
            drawGun(nadeModels[g.kind], vp, 1.2f, hideMag = true)
        }
        // Ölenlerin yere düşen silahları: havada döner, yerde yan yatar
        for (g in game.drops) {
            if (!inView(g.x, g.y, g.z, 0.6f) || game.mode == Game.SURVIVE && tooFar(g.x, g.z, 45f)) continue
            val gm = gunModels[g.w.row] ?: continue
            Matrix.setIdentityM(model, 0)
            Matrix.translateM(model, 0, g.x, g.y + 0.03f, g.z)
            Matrix.rotateM(model, 0, g.yaw, 0f, 1f, 0f)
            Matrix.rotateM(model, 0, g.pitch, 1f, 0f, 0f)
            Matrix.rotateM(model, 0, g.roll, 0f, 0f, 1f)
            Matrix.translateM(model, 0, 0f, -gripY(g.w.row) - 0.04f, -gripZ(g.w.row) * 0.5f)
            // Alınabilecek silah hafifçe parlar
            drawGun(gm, vp, if (g === game.pick) 1.7f + 0.5f * sin(System.nanoTime() / 1000000L % 100000L * 0.007f) else 1f, lod = lodAt(g.x, g.z, 3f, 9f), gold = g.w.gold)
            if (near(g.x, g.z)) drawOptic(g.w.row, g.optic, vp)
        }
        // Tüten sis kutusu yerde yatar
        for (g in game.clouds) {
            if (!inView(g.x, g.y, g.z, 0.3f)) continue
            Matrix.setIdentityM(model, 0)
            Matrix.translateM(model, 0, g.x, g.y + 0.035f, g.z)
            Matrix.rotateM(model, 0, 90f, 1f, 0f, 0.4f)
            Matrix.scaleM(model, 0, 1.2f, 1.2f, 1.2f)
            drawGun(nadeModels[1], vp, 1.1f, hideMag = true, lod = 1)
        }
    }

    /** Patlamanın yerde bıraktığı is lekesi. */
    private fun drawScorches() {
        for (s in game.scorches) drawDisc(s.x, s.y + 0.010f, s.z, 1.5f, 0.8f * min(1f, s.life / 4f))
    }

    /** Boş kovanlar: pirinç; pompalınınki kırmızı gövdeli. */
    private fun drawCasings() {
        if (game.casings.isEmpty()) return
        bindVbo(shellVbo)
        GLES20.glUniform1f(uMatU, 9f)
        for (c in game.casings) {
            val ddx = c.x - eye[0]
            val ddz = c.z - eye[2]
            if (ddx * ddx + ddz * ddz > 100f || !inView(c.x, c.y, c.z, 0.1f)) continue
            Matrix.setIdentityM(model, 0)
            Matrix.translateM(model, 0, c.x, c.y, c.z)
            Matrix.rotateM(model, 0, Math.toDegrees(c.yaw.toDouble()).toFloat(), 0f, 1f, 0f)
            Matrix.rotateM(model, 0, Math.toDegrees(c.pitch.toDouble()).toFloat(), 1f, 0f, 0f)
            val d = CASE_SIZE[c.kind * 2]
            val l = CASE_SIZE[c.kind * 2 + 1]
            if (c.kind == 2) {
                casing(0f, d * 0.94f, l, 0.62f, 0.07f, 0.06f)
                casing(l * 0.36f, d * 1.04f, l * 0.32f, 1.05f, 0.80f, 0.36f)
            } else casing(0f, d, l, 1.05f, 0.78f, 0.34f)
        }
        bindVbo(cubeVbo)
    }
    private val CASE_SIZE = floatArrayOf(0.014f, 0.028f, 0.015f, 0.050f, 0.026f, 0.078f, 0.017f, 0.066f)

    private fun casing(z: Float, d: Float, l: Float, r: Float, g: Float, b: Float) {
        System.arraycopy(model, 0, tmp, 0, 16)
        Matrix.translateM(tmp, 0, 0f, 0f, z)
        Matrix.scaleM(tmp, 0, d, d, l)
        setModel(tmp, vp)
        GLES20.glUniform4f(uTint, r, g, b, 1f)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, shellCount)
    }

    // ---- Namlu ateşi, patlama ve yol çizgisi ----

    private val flashes = FloatArray(9 * 8)
    private var flashN = 0
    private val fl = FloatArray(5)
    private fun flashSize(w: Weapon) = when (w.like) { 0, 6 -> 0.085f; 1, 7 -> 0.10f; 2 -> 0.15f; 8 -> 0.14f; 9 -> 0.18f; 3 -> 0.20f; else -> 0.22f }

    /** Geçerli model matrisindeki silahın namlu alevini listeye ekler (saydamlar en son çizilir). */
    private fun addFlash(w: Weapon, gm: TexModel, f: Fighter) {
        if (flashN >= 8) return
        ptIn[0] = muzzleX(w.row); ptIn[1] = muzzleY(w.row); ptIn[2] = muzzleZ(w.row, gm); ptIn[3] = 1f
        Matrix.multiplyMV(ptOut, 0, model, 0, ptIn, 0)
        val l = max(1e-4f, sqrt(model[8] * model[8] + model[9] * model[9] + model[10] * model[10]))
        val o = flashN++ * 9
        flashes[o] = ptOut[0]; flashes[o + 1] = ptOut[1]; flashes[o + 2] = ptOut[2]
        flashes[o + 3] = -model[8] / l; flashes[o + 4] = -model[9] / l; flashes[o + 5] = -model[10] / l
        flashes[o + 6] = flashSize(w) * 1.25f; flashes[o + 7] = f.flashRot; flashes[o + 8] = (f.flash / 0.06f).coerceIn(0f, 1f)
    }

    /** Karenin tek ışığı: taze patlama varsa o, yoksa en yakın ateş eden silah. */
    private fun flashLight() {
        flashN = 0
        var x = 0f; var y = 0f; var z = 0f; var k = 0f; var fall = 1f
        if (game.phase != Game.MENU) {
            val b = game.blasts.lastOrNull()
            if (b != null && b.life < 0.5f) {
                val t = 1f - b.life / 0.5f
                x = b.x; y = b.y + 0.7f; z = b.z; k = 5.5f * t * t; fall = 0.10f
            } else {
                var best = 14f * 14f
                for (f in game.fighters) {
                    if (f.flash <= 0f || !f.alive) continue
                    val dx = f.x - game.player.x
                    val dz = f.z - game.player.z
                    val d = dx * dx + dz * dz
                    if (d >= best) continue
                    best = d
                    x = f.x + sin(f.yaw) * 0.8f; y = f.eyeY - 0.05f; z = f.z - cos(f.yaw) * 0.8f
                    k = 1.3f * (f.flash / 0.06f).coerceIn(0f, 1f); fall = 0.55f
                }
                // Yanan araç çevresini titrek turuncu aydınlatır
                if (k == 0f) for (a in game.cars) {
                    if (!(a.wreck && a.burnT > 0f || !a.wreck && a.health < Arac.BURN)) continue
                    val dx = a.x - eye[0]
                    val dz = a.z - eye[2]
                    val d = dx * dx + dz * dz
                    if (d >= best * 4f) continue
                    best = d / 4f
                    val t = System.nanoTime() / 1000000L % 100000L * 0.001f
                    x = a.x; y = a.y + 1.5f; z = a.z
                    k = (1.15f + 0.22f * sin(t * 13f) + 0.16f * sin(t * 29f + 1f)) * (if (a.wreck) min(1f, a.burnT / 8f) else 0.6f); fall = 0.14f
                }
            }
        }
        fl[0] = x; fl[1] = y; fl[2] = z; fl[3] = fall; fl[4] = k
    }

    /** Yağan kar: kameranın çevresindeki 14 m'lik küpte sonsuz tekrarlanan taneler; hangarın içine yağmaz. */
    private val flakes = FloatArray(110 * 4) { kotlin.random.Random.nextFloat() }
    private fun snow(ex: Float, ey: Float, ez: Float) {
        val t = System.nanoTime() / 1000000 % 1000000 / 1000f
        val r = game.world.indoor
        val c = 14f
        for (i in 0 until flakes.size / 4) {
            val o = i * 4
            val k = flakes[o + 3]
            val sway = sin(t * (0.6f + k) + k * 40f) * 0.35f
            val x = ex + wrap(flakes[o] * c + t * 0.35f + sway - ex, c)
            val y = ey + 1f + wrap(flakes[o + 1] * c - t * (0.75f + 0.5f * k) - ey - 1f, c)
            val z = ez + wrap(flakes[o + 2] * c + t * 0.2f - ez, c)
            if (y < 0f || x > r[0] && x < r[2] && z > r[1] && z < r[3]) continue
            val d = abs(x - ex) + abs(y - ey) + abs(z - ez)
            if (d < 1.2f) continue
            game.fx.board(x, y, z, 0.028f + 0.022f * k, 0f, Fx.GLOW, 1f, 1f, 1f, min(0.9f, (10f - d) * 0.3f).coerceAtLeast(0f), 0f)
        }
    }

    /** Adanın çevresinde yerde sürünen zehirli gaz: yalnız yakındaki kümeler çizilir. */
    private fun gasPuffs(ex: Float, ez: Float) {
        val q = game.zone
        if (q.r < 1f) return
        val rx = ex - q.x
        val rz = ez - q.z
        val rd = sqrt(rx * rx + rz * rz)
        if (rd < q.r - 42f || rd > q.r + 54f) return
        val t = System.nanoTime() / 1000000 % 1000000 / 1000f
        // Kümeler çemberin çevresinde sabit aralıkla dizilir; yalnız oyuncuya yakın yaydakiler
        val step = 4.87f / q.r
        val count = min((6.2832f / step).toInt(), 24)
        val mid = (atan2(rz, rx) / step).toInt()
        for (j in mid - count / 2..mid + count / 2) for (row in 0..2) {
            val i = (j + 4000) * 3 + row
            val h = (i * 7919 % 100) / 100f
            val a = (j + h * 0.8f) * step + 1.6f / q.r * sin(t * 0.17f + i)
            val r = q.r + 2.2f + row * 3.6f + 0.9f * sin(t * 0.35f + i)
            val x = q.x + cos(a) * r
            val z = q.z + sin(a) * r
            val dx = x - ex
            val dz = z - ez
            val d = sqrt(dx * dx + dz * dz)
            if (d > 44f || d < 1.6f) continue
            val k = min(1f, (44f - d) / 14f) * min(1f, (d - 1.6f) / 3f)
            game.fx.board(x, 1.15f + 0.6f * h + 0.25f * sin(t * 0.5f + i * 2f), z, 2.6f + 1.3f * h, t * (0.06f + 0.05f * h) * (if (i % 2 == 0) 1f else -1f) + i, if (i % 2 == 0) Fx.SMOKE else Fx.SMOKE2, 0.72f, 0.86f, 0.20f, 0.46f * k, 0f)
        }
    }

    /** v'yi -c/2..c/2 aralığına sarar. */
    private fun wrap(v: Float, c: Float): Float { val m = (v + c / 2f) % c; return (if (m < 0f) m + c else m) - c / 2f }

    private fun fxBegin(ex: Float, ey: Float, ez: Float) =
        game.fx.begin(view[0], view[4], view[8], view[1], view[5], view[9], ex, ey, ez)

    private val FX_AT = intArrayOf(0, 4, 2, 7)
    private val FX_SIZE = intArrayOf(3, 2, 4, 1)
    private val FX_OFF = intArrayOf(0, 12, 20, 36)
    private val WORLD_AT = intArrayOf(0, 1, 2, 3, 4)

    private fun drawFx(viewProj: FloatArray) {
        val cnt = game.fx.n / 10
        if (cnt == 0) return
        GLES20.glUseProgram(fxProg)
        for (a in WORLD_AT) GLES20.glDisableVertexAttribArray(a)
        fxBuf.position(0)
        fxBuf.put(game.fx.out, 0, cnt * 10)
        fxBuf.position(0)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, fxVbo)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, cnt * 40, fxBuf, GLES20.GL_DYNAMIC_DRAW)
        for (i in 0..3) {
            GLES20.glEnableVertexAttribArray(FX_AT[i])
            GLES20.glVertexAttribPointer(FX_AT[i], FX_SIZE[i], GLES20.GL_FLOAT, false, 40, FX_OFF[i])
        }
        GLES20.glUniformMatrix4fv(fxMvp, 1, false, viewProj, 0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, fxTex)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDepthMask(false)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, cnt)
        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
        for (a in FX_AT) GLES20.glDisableVertexAttribArray(a)
        GLES20.glUseProgram(prog)
        bindVbo(cubeVbo)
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
            toScreen()
            if (projOut[3] <= 0.05f) { d.visible = false; continue }
            val nx = projOut[0] / projOut[3]
            val ny = projOut[1] / projOut[3]
            d.sx = (nx * 0.5f + 0.5f) * 900f * aspect
            d.sy = (0.5f - ny * 0.5f) * 900f
            d.visible = nx in -1.2f..1.2f && ny in -1.2f..1.2f
        }
    }

    /** Bomba bölgeleri ve bomba: ekran dışındaysa işaret kenara yapışır. */
    private fun projectMarks() {
        for (m in game.marks) {
            if (!m.show) { m.on = false; continue }
            projIn[0] = m.x
            projIn[1] = m.y
            projIn[2] = m.z
            projIn[3] = 1f
            toScreen()
            val mine = m === game.marks[4]
            // Oyuncunun işareti kameradan değil, kendisinden ölçülür
            val fromX = if (mine) game.player.x else eye[0]
            val fromZ = if (mine) game.player.z else eye[2]
            val dst = sqrt((m.x - fromX) * (m.x - fromX) + (m.z - fromZ) * (m.z - fromZ))
            val w = max(0.05f, abs(projOut[3]))
            var nx = projOut[0] / w
            var ny = projOut[1] / w
            // Birkaç adım ötedeki bombanın kendisi görünür, simgeye gerek yok
            if (m === game.marks[2] && dst < 2.5f) { m.on = false; continue }
            // Ekran dışındaysa düğmelerin altında kalmayacak bir kenarda bekler
            val off = projOut[3] < 0.05f || abs(nx) > 0.95f
            if (off) { nx = if (nx < 0f) -0.6f else 0.55f; ny = 0.1f }
            m.sx = (nx * 0.5f + 0.5f) * 900f * aspect
            // Simge ve altındaki metre yazısı noktanın üstünde durur
            m.sy = (0.5f - ny.coerceIn(-0.55f, 0.46f) * 0.5f) * 900f - 48f
            m.dist = dst
            m.on = true
        }
    }

    /** Takım arkadaşlarının başındaki isimlerin ekrandaki yeri. */
    /** projIn'in ekrandaki yeri; dürbünün gövdesinin arkasında kalan nokta gösterilmez. */
    private fun toScreen() {
        Matrix.multiplyMV(projOut, 0, vp, 0, projIn, 0)
        if (!lensOn || projOut[3] <= 0.05f) return
        val r = Weapons.LENS[game.optic(game.player).coerceIn(1, 5)]
        if (hypot(projOut[0] / projOut[3] * aspect, projOut[1] / projOut[3]) in r * 0.96f..r * 1.35f) projOut[3] = 0f
    }

    private fun projectTags() {
        for (f in game.fighters) {
            if (f === game.player || f.team != game.player.team || !f.alive || f === game.spec) { f.tagOn = false; continue }
            projIn[0] = f.x
            projIn[1] = f.y + f.height + 0.62f
            projIn[2] = f.z
            projIn[3] = 1f
            toScreen()
            if (projOut[3] <= 0.05f) { f.tagOn = false; continue }
            val nx = projOut[0] / projOut[3]
            val ny = projOut[1] / projOut[3]
            f.tagX = (nx * 0.5f + 0.5f) * 900f * aspect
            f.tagY = (0.5f - ny * 0.5f) * 900f
            f.tagOn = nx in -1.1f..1.1f && ny in -1.1f..1.1f
        }
    }

    // ---------------- Eldeki silah ----------------

    // ---- Doldurma ve kurma: eller, şarjör, sürgü ve silahın hareketi araclar/handpose.py'de, "fp_r<silah>" kliplerinde ----
    private var adsK = 0f
    private var lastDt = 0.016f
    private val magMat = FloatArray(16)
    private val boltMat = FloatArray(16)
    private val holdMat = FloatArray(16)

    /**
     * Göz hattı, silah modelinin kendi ölçüsünde: gez (x, y, z), arpacık (y, z) ve gözün geze uzaklığı.
     * Nişanda silah öyle durur ki gez ile arpacık tam ekranın ortasında üst üste gelir.
     */
    private fun sight(id: Int): FloatArray {
        if (game.optic(game.player) != 0) return SIGHTS[id]
        val a = MOUNT[id]
        dotSight[0] = a[0]; dotSight[1] = a[1] + DOT_H; dotSight[2] = a[2]
        dotSight[3] = a[1] + DOT_H; dotSight[4] = a[2] - 0.3f
        dotSight[5] = if (old(id) == 0 || id == 6 || id == 7) 0.36f else 0.24f
        return dotSight
    }
    private val dotSight = FloatArray(6)
    /** Kırmızı noktalı (1x) dürbünde camın ortasının raydan yüksekliği (araclar/build_durbun.py). */
    private val DOT_H = 0.025f
    private val SIGHTS = arrayOf(
        floatArrayOf(0.0014f, 0.0768f, 0.0706f, 0.0782f, -0.1025f, 0.46f),
        floatArrayOf(0f, 0.1335f, 0.05f, 0.1365f, -0.30f, 0.30f),
        floatArrayOf(-0.0109f, 0.1385f, -0.0125f, 0.1370f, -0.465f, 0.34f),
        floatArrayOf(0f, 0.1035f, 0.110f, 0.1035f, -0.517f, 0.27f),
        floatArrayOf(-0.009f, 0.11f, 0.10f, 0.11f, -0.30f, 0.22f),
        floatArrayOf(0f, 0f, 0f, 0f, -0.1f, 0.3f),
        floatArrayOf(0f, 0.1275f, 0.135f, 0.1275f, -0.135f, 0.42f),
        floatArrayOf(0f, 0.1262f, 0.12f, 0.1240f, -0.10f, 0.40f),
        floatArrayOf(0f, 0.150f, 0.15f, 0.150f, -0.20f, 0.24f),
        floatArrayOf(0f, 0.1035f, 0.207f, 0.0935f, -0.46f, 0.17f),
        floatArrayOf(0f, 0f, 0f, 0f, -0.1f, 0.3f),
        floatArrayOf(0f, 0.0838f, 0.090f, 0.0838f, -0.1025f, 0.44f),
        floatArrayOf(0f, 0.1470f, 0.078f, 0.1470f, -0.236f, 0.30f),
        floatArrayOf(-0.011f, 0.1475f, 0.165f, 0.1475f, -0.318f, 0.22f),
        floatArrayOf(0f, 0.1050f, 0.118f, 0.1050f, -0.004f, 0.27f),
        floatArrayOf(-0.009f, 0.112f, 0.10f, 0.112f, -0.30f, 0.22f)
    )
    /** Belde avucun kameraya göre yeri (x, y, z). */
    private val HIP = arrayOf(
        floatArrayOf(0.10f, -0.135f, -0.44f), floatArrayOf(0.13f, -0.185f, -0.36f), floatArrayOf(0.13f, -0.19f, -0.33f),
        floatArrayOf(0.13f, -0.19f, -0.33f), floatArrayOf(0.12f, -0.17f, -0.38f), floatArrayOf(0.13f, -0.135f, -0.40f),
        floatArrayOf(0.10f, -0.135f, -0.42f), floatArrayOf(0.10f, -0.145f, -0.42f), floatArrayOf(0.13f, -0.175f, -0.36f),
        floatArrayOf(0.125f, -0.18f, -0.34f), floatArrayOf(0.15f, -0.17f, -0.40f)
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

    /** Ateş edince geri gelen sürgünün yolu; kurma kolu hareketsiz silahlarda (HM-9, KT-21) 0. */
    private fun boltTravel(id: Int) = when (old(id)) { 0 -> 0.040f; 6 -> 0.055f; 7 -> 0.042f; 2 -> 0.078f; 9 -> 0.066f; else -> 0f }

    /** Son atıştan beri geçen süre. */
    private var pumpClock = 9f
    private var runK = 0f
    private var lastFlash = 0f
    private var lastGun = -1
    private fun ramp(t: Float, a: Float, b: Float) = smooth(((t - a) / (b - a)).coerceIn(0f, 1f))

    // Eldeki silahın hareketi: geri tepme yayı, bakışın gerisinde kalma, nefes, yere inme, yana yatma
    private var recX = 0f
    private var recV = 0f
    private var recRoll = 0f
    private var rollTo = 0f
    private var lagX = 0f
    private var lagY = 0f
    private var wasYaw = 0f
    private var wasPitch = 0f
    private var dipX = 0f
    private var dipV = 0f
    private var fallV = 0f
    private var tilt = 0f
    private var layK = 0f
    private var airTime = 0f
    private var tired = 0f
    private var breathT = 0f
    private var breath = 0f

    private fun feel(p: Fighter, h: Float) {
        if (h <= 0f) return
        val dy = wrap(p.yaw - wasYaw)
        val dp = p.pitch - wasPitch
        wasYaw = p.yaw; wasPitch = p.pitch
        val far = abs(dy) > 0.6f
        val k = min(1f, h * 11f)
        lagX += ((if (far) 0f else (-dy / h * 0.011f).coerceIn(-0.045f, 0.045f)) - lagX) * k
        lagY += ((if (p.flash > 0f) 0f else (-dp / h * 0.011f).coerceIn(-0.040f, 0.040f)) - lagY) * k
        // Yere inince dizler gibi kollar da çöker
        if (!p.onGround) { fallV = min(fallV, p.vy); airTime += h } else { if (airTime > 0.12f) dipV += (-fallV).coerceIn(0f, 9f) * 2.4f; airTime = 0f; fallV = 0f }
        dipV += (-150f * dipX - 17f * dipV) * h
        dipX = (dipX + dipV * h).coerceIn(-0.5f, 1.4f)
        layK += ((if (p.prone > 0.05f && (p.prone < 0.95f || p.speedNow > 0.35f) && !game.aiming && p.fireT <= 0f && p.reloadT <= 0f) 1f else 0f) - layK) * min(1f, h * 7f)
        val side = (p.vx * cos(p.yaw) + p.vz * sin(p.yaw)) / 4.3f
        tilt += (side.coerceIn(-1f, 1f) - tilt) * min(1f, h * 7f)
        // Koşunca ve yaralanınca nefes sıklaşır
        tired += ((if (p.speedNow > 4.2f) 1f else if (p.hp < 40f) 0.6f else 0f) - tired) * min(1f, h * 0.45f)
        breathT += h * (1.5f + 2.6f * tired)
        breath = sin(breathT) * (1f + 1.6f * tired) + 0.35f * sin(breathT * 0.47f + 1f)
    }

    private fun drawViewModel(w: Weapon) {
        val p = game.player
        val relF = if (p.reloadT > 0f) 1f - p.reloadT / w.reload else -1f
        val swapDip = Durus.stow(p)
        val mv = min(1f, p.speedNow / 3.5f)
        val ads = game.aiming
        adsK += ((if (ads) 1f else 0f) - adsK) * min(1f, lastDt * 14f)
        val bobK = 1f - adsK * 0.8f
        val bobX = sin(game.bob) * 0.012f * mv * bobK
        val bobY = abs(cos(game.bob)) * 0.012f * mv * bobK
        // Geri tepme yay gibidir: silah omza çarpar, geçip geri gelir, titreyerek oturur
        val fired = p.flash > lastFlash
        val sh = min(lastDt, 0.033f)
        if (fired) { recV += 42f * (0.62f + 0.15f * w.kick) * (1f - 0.4f * p.prone); rollTo = game.kickSide }
        recV += (-420f * recX - 26f * recV) * sh
        recX = (recX + recV * sh).coerceIn(-0.4f, 1.9f)
        recRoll += (rollTo * max(0f, recX) - recRoll) * min(1f, sh * 30f)
        val kick = recX
        feel(p, sh)
        if (fired) pumpClock = 0f else pumpClock += lastDt
        lastFlash = p.flash
        if (w.row != lastGun) { lastGun = w.row; if (p.flash <= 0f) pumpClock = 9f }
        // Oynayan hareket: doldurma (0..1), Kartal'ın kurma kolu, PM-12'nin kundağı (sn) ya da sabit duruş
        var clip = arms.clips["fp_${w.like}"]
        var clipT = 0f
        val rackQ = if (p.rack && p.drawT > p.inT && w === p.weapon) (p.drawT - p.inT) / Game.rackLen(w) else -1f
        arms.fadeK = 0f
        if (rackQ >= 0f) {
            pumpClock = 9f
            // Kurma: doldurma hareketinin yalnız kol çekip bırakan bölümü; başta eller yumuşakça geçer (anlar: Game.rackEv)
            if (w.like == 4) { clip = arms.clips["fp_bolt"]; clipT = 0.10f + 1.26f * rackQ }
            else if (w.like == 3) { clip = arms.clips["fp_pump"]; clipT = 0.62f * rackQ }
            else {
                clip = arms.clips["fp_r${w.like}"]
                clipT = if (w.like != 1) 0.64f + 0.36f * rackQ else if (rackQ < 0.40f) 0.02f + 0.15f * rackQ / 0.40f else 0.755f + 0.245f * ((rackQ - 0.55f) / 0.45f).coerceIn(0f, 1f)
                if (w.like == 1 && rackQ in 0.40f..0.55f) { arms.fadeClip = clip; arms.fadeT = 0.17f; arms.fadeK = 1f - smooth((rackQ - 0.40f) / 0.15f) }
                else if (w.like != 1 && rackQ < 0.20f) { arms.fadeClip = arms.clips["fp_${w.like}"]; arms.fadeT = 0f; arms.fadeK = 1f - smooth(rackQ / 0.20f) }
            }
        }
        else if (relF >= 0f) { pumpClock = 9f; clip = arms.clips["fp_r${w.like}"]; clipT = relF }
        else if (w.like == 4 && pumpClock < 1.36f) { clip = arms.clips["fp_bolt"]; clipT = pumpClock }
        else if (w.like == 3 && pumpClock < 0.62f) { clip = arms.clips["fp_pump"]; clipT = pumpClock }
        if (clip == null) return
        arms.gunPart(clip, clipT, 0, magMat)
        arms.gunPart(clip, clipT, 1, boltMat)
        arms.gunPart(clip, clipT, 2, holdMat)
        if (arms.fadeK > 0f) {
            val fc = arms.fadeClip!!
            for (k in 0..2) {
                val o = if (k == 0) magMat else if (k == 1) boltMat else holdMat
                arms.gunPart(fc, arms.fadeT, k, tmp)
                for (i in 0..15) o[i] = o[i] * (1f - arms.fadeK) + tmp[i] * arms.fadeK
            }
        }
        // Nişan alırken kundak çekilince silah gözün önünden kaçmasın
        if (relF < 0f && adsK > 0.01f) for (i in 0..14) holdMat[i] += ((if (i % 5 == 0) 1f else 0f) - holdMat[i]) * adsK * 0.75f
        // Ateş edince sürgü geri gelir; P-9'un mermisi bitince geride kalır
        val tr = boltTravel(w.row)
        if (tr > 0f && relF < 0f && rackQ < 0f) {
            val empty = w.like == 0 && p.mag[0] == 0
            boltMat[14] = tr * (ramp(pumpClock, -0.004f, 0.022f) - (if (empty) 0f else ramp(pumpClock, 0.028f, 0.075f)))
        } else if (w.like == 0 && relF in 0f..0.80f && p.mag[0] == 0) boltMat[14] = tr

        Matrix.setIdentityM(model, 0)
        System.arraycopy(camWorld, 0, model, 0, 16)
        Matrix.multiplyMM(vpVm, 0, projVm, 0, view, 0)
        // Avuç noktasının kameraya göre yeri: belde ve nişanda (arpacık ekran ortasında)
        val pistol = w.slot == 0 || w.like == 7
        adsPos(w.row, adsTmp)
        val hx = HIP[w.like][0]
        val hy = HIP[w.like][1]
        val hz = HIP[w.like][2]
        val gx = hx + (adsTmp[0] - hx) * adsK
        val gy = hy + (adsTmp[1] - hy) * adsK
        val gz = hz + (adsTmp[2] - hz) * adsK
        // Koşarken silah öne doğrultulmaz: namlu yana ve aşağı iner
        val still = p.fireT > 0f || p.reloadT > 0f || p.drawT >= 0f || ads || p.flash > 0f
        runK += ((if (game.running && p.speedNow > 2.6f && !still) 1f else 0f) - runK) * min(1f, lastDt * (if (still) 18f else 7f))
        val rk = smooth(runK.coerceIn(0f, 1f))
        // Silahın ağırlığı: bakış dönünce geride kalır, nefesle oynar, yere inince çöker, yana giderken yatar
        val fk = 1f - 0.88f * adsK
        Matrix.translateM(model, 0, gx + bobX * (1f + rk) - 0.02f * rk + lagX * 0.55f * fk, gy - bobY * (1f + rk) - swapDip * 0.3f - 0.035f * rk + (lagY * 0.5f + breath * 0.0030f - dipX * 0.055f) * fk - 0.085f * layK, gz + kick * (0.05f - adsK * 0.03f))
        Matrix.rotateM(model, 0, (lagY * 42f + breath * 0.32f - dipX * 5f) * fk, 1f, 0f, 0f)
        // Sürünürken silah iki elde yana yatık taşınır, her çekişte bir yana döner
        if (layK > 0.003f) { Matrix.rotateM(model, 0, layK * (16f + 7f * sin(game.bob)), 0f, 1f, 0f); Matrix.rotateM(model, 0, layK * (20f + 8f * sin(game.bob)), 0f, 0f, 1f) }
        Matrix.rotateM(model, 0, -lagX * 48f * fk, 0f, 1f, 0f)
        Matrix.rotateM(model, 0, (lagX * 60f - tilt * 3.2f) * fk, 0f, 0f, 1f)
        Matrix.rotateM(model, 0, kick * (6f - adsK * 4f) + adsTmp[3] * adsK + (1f - adsK) * 1.7f - swapDip * 26f, 1f, 0f, 0f)
        Matrix.rotateM(model, 0, (1f - adsK) * (if (pistol) 5f else 3f), 0f, 1f, 0f)
        Matrix.rotateM(model, 0, recRoll * (3.5f - adsK * 2.5f) + swapDip * 22f, 0f, 0f, 1f)
        if (rk > 0f) { Matrix.rotateM(model, 0, 30f * rk, 0f, 1f, 0f); Matrix.rotateM(model, 0, -13f * rk, 1f, 0f, 0f); Matrix.rotateM(model, 0, 12f * rk, 0f, 0f, 1f) }
        System.arraycopy(model, 0, tmp2, 0, 16)
        Matrix.multiplyMM(model, 0, tmp2, 0, holdMat, 0)

        val vv = vpVm
        // Kollar silah uzayında hazırlandı; klibin "gun" matrisi avuç noktasını verir
        arms.gun(clip, 0f, false, gunMat)
        Matrix.invertM(gunInv, 0, gunMat, 0)
        Matrix.multiplyMM(armModel, 0, model, 0, gunInv, 0)
        drawArms(clip, null, clipT)
        // Silah
        val gm = gunModels[w.row]
        if (gm != null) {
            Matrix.translateM(model, 0, 0f, -gripY(w.row), -gripZ(w.row))
            drawGun(gm, vv, 1.1f, magMat, boltMat, gold = w.gold, own = true)
            val ok = if (w === p.weapon) game.optic(p) else game.optic(p, if (w === p.primary) 1 else 0)
            drawOptic(w.row, ok, vv, 1.1f, boltMat)
            // Kırmızı nokta yalnızca göz nişangâhın arkasındayken görünür
            if (ok == 0 && adsK > 0.75f) part(MOUNT[w.row][0], MOUNT[w.row][1] + DOT_H, MOUNT[w.row][2], 0.0013f, 0.0013f, 0.0004f, rgb(255, 36, 24), 10f, vv)
            if (ok == 0 && adsK > 0.75f) for (q in 0..3) {
                // Artının kolları
                val s = if (q < 2) 1f else -1f
                val side = q % 2 == 0
                part(MOUNT[w.row][0] + (if (side) s * 0.0052f else 0f), MOUNT[w.row][1] + DOT_H + (if (side) 0f else s * 0.0052f), MOUNT[w.row][2], if (side) 0.0050f else 0.0007f, if (side) 0.0007f else 0.0050f, 0.0004f, rgb(255, 36, 24), 10f, vv)
            }
            if (relF >= 0f && (w.like == 3 || w.like == 0)) {
                push()
                System.arraycopy(model, 0, tmp2, 0, 16)
                Matrix.multiplyMM(model, 0, tmp2, 0, magMat, 0)
                if (w.like == 3) {
                    // Eldeki fişek; elde değilken ekranın çok altındadır
                    if (magMat[13] > -2f) {
                        part(0f, 0f, -0.012f, 0.019f, 0.019f, 0.046f, rgb(170, 28, 24), 9f, vv)
                        part(0f, 0f, 0.018f, 0.020f, 0.020f, 0.014f, rgb(214, 170, 80), 9f, vv)
                    }
                } else if (relF in 0.09f..0.585f) {
                    // P-9'un şarjörü kabzanın içindedir: tabanı modelde, gövdesi yalnızca dışarıdayken çizilir
                    Matrix.translateM(model, 0, 0f, -0.012f, 0.070f)
                    Matrix.rotateM(model, 0, -15f, 1f, 0f, 0f)
                    part(0f, 0f, 0f, 0.021f, 0.105f, 0.032f, rgb(46, 46, 50), 9f, vv)
                    part(0f, 0.055f, -0.002f, 0.011f, 0.009f, 0.026f, rgb(200, 160, 70), 9f, vv)
                }
                pop()
            }
            // Duman ve kovan dünya görüşünde çizilir: ekranda silahın ucundan ve yuvasından çıkmalı
            val pt = EJECT[w.like]
            toWorldView(pt[0], pt[1], pt[2], game.portPos)
            toWorldView(muzzleX(w.row), muzzleY(w.row), muzzleZ(w.row, gm), game.muzzlePos)
            if (p.flash > 0f) {
                val k = (p.flash / 0.06f).coerceIn(0f, 1f)
                Matrix.multiplyMV(ptOut, 0, model, 0, floatArrayOf(muzzleX(w.row), muzzleY(w.row), muzzleZ(w.row, gm), 1f), 0)
                // Nişanda alev küçülür: hedefi kapatmasın
                game.fx.muzzle(ptOut[0], ptOut[1], ptOut[2], -model[8], -model[9], -model[10], flashSize(w) * (0.8f - 0.35f * adsK), p.flashRot, k)
            }
        }
    }

    /** Kovanın çıktığı yer (silah modelinin ölçüsünde). */
    private val EJECT = arrayOf(
        floatArrayOf(0.014f, 0.064f, 0.01f), floatArrayOf(0.022f, 0.08f, -0.09f), floatArrayOf(0.022f, 0.08f, 0.02f),
        floatArrayOf(0.028f, 0.045f, -0.01f), floatArrayOf(0.025f, 0.075f, 0.12f), floatArrayOf(0f, 0f, 0f),
        floatArrayOf(0.022f, 0.108f, 0.01f), floatArrayOf(0.022f, 0.10f, 0f), floatArrayOf(0.035f, 0.075f, 0.20f),
        floatArrayOf(0.022f, 0.08f, 0.12f), floatArrayOf(0f, 0f, 0f)
    )
    private val ptIn = FloatArray(4)
    private val ptOut = FloatArray(4)

    /** Eldeki silahın üstündeki noktanın, dünya kamerasıyla aynı ekran yerine düşen dünya konumu. */
    private fun toWorldView(x: Float, y: Float, z: Float, out: FloatArray) {
        ptIn[0] = x; ptIn[1] = y; ptIn[2] = z; ptIn[3] = 1f
        Matrix.multiplyMV(ptOut, 0, model, 0, ptIn, 0)
        Matrix.multiplyMV(ptIn, 0, view, 0, ptOut, 0)
        ptIn[0] *= projVm[0] / proj[0]
        ptIn[1] *= projVm[5] / proj[5]
        Matrix.multiplyMV(ptOut, 0, camWorld, 0, ptIn, 0)
        for (i in 0..2) out[i] = ptOut[i]
    }

    // ---- Bıçak: geri al, yandan kes, aşağıdan yerine dön ----
    private val KNIFE = floatArrayOf(0.9427f, 0.3306f, -0.0454f, 0f, -0.2999f, 0.7796f, -0.5498f, 0f, -0.1464f, 0.5318f, 0.8341f, 0f, 0f, 0f, 0f, 1f)
    /** Aşamalar: bitiş anı (sn); kayma x, y, z; dönüş y, x, z (derece). Kol ucu ekrana girmesin diye bıçak aşağıdan döner. */
    private val SLASH = arrayOf(
        floatArrayOf(0f, 0f, 0f, 0f, 0f, 0f, 0f), floatArrayOf(0.07f, 0.05f, 0.04f, 0.03f, -28f, 8f, -12f),
        floatArrayOf(0.17f, -0.06f, 0f, -0.05f, 14f, -6f, 18f), floatArrayOf(0.26f, -0.10f, -0.24f, -0.02f, 24f, -10f, 26f),
        floatArrayOf(0.31f, 0.02f, -0.26f, 0.02f, 0f, 0f, 0f), floatArrayOf(0.48f, 0f, 0f, 0f, 0f, 0f, 0f)
    )
    private val slashAt = FloatArray(6)

    private fun drawKnifeView() {
        val p = game.player
        arms.fadeK = 0f
        val clip = arms.clips["fp_10"] ?: return
        lastGun = -1
        adsK = 0f
        slashAt.fill(0f)
        if (game.stabT > 0f) {
            val q = Game.STAB - game.stabT
            for (i in 1 until SLASH.size) if (q < SLASH[i][0]) {
                val k = smooth(((q - SLASH[i - 1][0]) / (SLASH[i][0] - SLASH[i - 1][0])).coerceIn(0f, 1f))
                for (j in 0..5) slashAt[j] = SLASH[i - 1][j + 1] + (SLASH[i][j + 1] - SLASH[i - 1][j + 1]) * k
                break
            }
        }
        val dip = Durus.stow(p) * 0.36f
        val mv = min(1f, p.speedNow / 3.5f)
        Matrix.multiplyMM(vpVm, 0, projVm, 0, view, 0)
        System.arraycopy(camWorld, 0, tmp2, 0, 16)
        Matrix.translateM(tmp2, 0, HIP[10][0] + slashAt[0] + sin(game.bob) * 0.014f * mv, HIP[10][1] + slashAt[1] - abs(cos(game.bob)) * 0.014f * mv - dip, HIP[10][2] + slashAt[2])
        Matrix.rotateM(tmp2, 0, slashAt[3], 0f, 1f, 0f)
        Matrix.rotateM(tmp2, 0, slashAt[4], 1f, 0f, 0f)
        Matrix.rotateM(tmp2, 0, slashAt[5], 0f, 0f, 1f)
        Matrix.multiplyMM(model, 0, tmp2, 0, KNIFE, 0)
        arms.gun(clip, 0f, false, gunMat)
        Matrix.invertM(gunInv, 0, gunMat, 0)
        Matrix.multiplyMM(armModel, 0, model, 0, gunInv, 0)
        nadeOff[0] = -0.1f; nadeOff[1] = -0.5f; nadeOff[2] = 0.1f
        drawArms(clip, nadeOff)
        drawGun(gunModels[10]!!, vpVm, 1.25f)
    }

    /** Boş el: iki yumruk gardda durur, ateşe basınca sırayla sağ ve sol yumruk (araclar/handpose.py punch_frame). */
    private fun drawFists() {
        val p = game.player
        arms.fadeK = 0f
        val clip = arms.clips[if (game.punchRight) "fp_fistr" else "fp_fistl"] ?: return
        lastGun = -1
        adsK = 0f
        val mv = min(1f, p.speedNow / 3.5f)
        // Silah bırakılınca eller aşağıdan kalkar
        val dip = if (game.stabT > 0f) 0f else Durus.stow(p) * 0.33f
        Matrix.multiplyMM(vpVm, 0, projVm, 0, view, 0)
        System.arraycopy(camWorld, 0, armModel, 0, 16)
        Matrix.translateM(armModel, 0, sin(game.bob) * 0.016f * mv, -abs(cos(game.bob)) * 0.016f * mv - dip + 0.003f * sin(System.nanoTime() / 1000000L % 100000L * 0.002f), 0f)
        drawArms(clip, null, if (game.stabT > 0f) Game.PUNCH - game.stabT else 0f)
    }

    /** Pencereden geçerken iki el pervaza dayanır: gövde ellerin üstünden aşar, eller geride kalır. */
    private fun drawVaultHands() {
        arms.fadeK = 0f
        val clip = arms.clips["fp_fistr"] ?: return
        lastGun = -1
        adsK = 0f
        val s = game.vaultSill
        ptIn[0] = s[0]; ptIn[1] = s[1]; ptIn[2] = s[2]; ptIn[3] = 1f
        Matrix.multiplyMV(ptOut, 0, view, 0, ptIn, 0)
        // Eller önce aşağıdan pervaza uzanır; gövde geçince görüşten çıkar
        val q = game.vaultQ
        val up = 1f - smooth((q / 0.20f).coerceIn(0f, 1f))
        val z = min(-0.30f, ptOut[2])
        if (ptOut[2] > 0.25f) return
        val gone = ((ptOut[2] + 0.30f) / 0.5f).coerceIn(0f, 1f)
        Matrix.multiplyMM(vpVm, 0, projVm, 0, view, 0)
        System.arraycopy(camWorld, 0, armModel, 0, 16)
        Matrix.translateM(armModel, 0, ptOut[0].coerceIn(-0.2f, 0.2f), max(-0.75f, ptOut[1]) + 0.131f - 0.25f * up - 0.5f * gone, max(z, -0.72f) + 0.367f)
        drawArms(clip, null, 0f)
    }

    private var cookK = 0f
    private val nadeOff = FloatArray(3)

    /** Eldeki bomba: kaldırma, pimi çekilince geriye alma; bırakınca drawThrow. */
    private fun drawNadeView() {
        val p = game.player
        val throwT = if (game.windT >= 0f) Game.THROW_OUT - game.windT else if (!game.nadeOut) Game.THROW_OUT + Game.THROW_END - game.throwT else -1f
        if (throwT >= 0f) { drawThrow(throwT); return }
        val cooking = game.cookT >= 0f
        cookK += ((if (cooking) 1f else 0f) - cookK) * min(1f, lastDt * 11f)
        val low = smooth((game.nadeRaise / 0.35f).coerceIn(0f, 1f))
        val mv = min(1f, p.speedNow / 3.5f)
        val bx = sin(game.bob) * 0.012f * mv
        val by = abs(cos(game.bob)) * 0.012f * mv
        var x = 0.13f + 0.045f * cookK + bx
        var y = -0.135f + 0.055f * cookK - 0.32f * low - by
        var z = -0.40f + 0.06f * cookK
        var tilt = 4f + 24f * cookK
        if (cooking && game.nadeKind == Weapons.HE && game.cookT < 2f) {
            x += sin(game.cookT * 70f) * 0.0016f
        }
        Matrix.multiplyMM(vpVm, 0, projVm, 0, view, 0)
        System.arraycopy(camWorld, 0, model, 0, 16)
        Matrix.translateM(model, 0, x, y, z)
        Matrix.rotateM(model, 0, tilt, 1f, 0f, 0f)
        Matrix.rotateM(model, 0, 14f, 0f, 1f, 0f)
        val clip = arms.clips["fp_5"] ?: return
        arms.gun(clip, 0f, false, gunMat)
        Matrix.invertM(gunInv, 0, gunMat, 0)
        Matrix.multiplyMM(armModel, 0, model, 0, gunInv, 0)
        // Sol el ekranın dışında kalır
        nadeOff[0] = -0.1f; nadeOff[1] = -0.5f; nadeOff[2] = 0.1f
        drawArms(clip, nadeOff)
        drawGun(nadeModels[game.nadeKind], vpVm, 1.15f, hideMag = cooking)
    }

    /** Fırlatma: kol geriye ve yukarı alınır, kulağın yanından kavis çizip öne savrulur; bomba kavisin tepesinde elden çıkar (fp_throw). */
    private fun drawThrow(t: Float) {
        val clip = arms.clips["fp_throw"] ?: return
        Matrix.multiplyMM(vpVm, 0, projVm, 0, view, 0)
        // Bomba tam kaldırılmadan bırakıldıysa hareket o yerden başlar
        val k = (1f - cookK) * (1f - ramp(t, 0f, 0.09f))
        System.arraycopy(camWorld, 0, armModel, 0, 16)
        Matrix.translateM(armModel, 0, -0.045f * k, -0.055f * k, -0.06f * k)
        drawArms(clip, null, t)
        if (game.windT >= 0f) {
            arms.gun(clip, t, false, gunMat)
            Matrix.multiplyMM(model, 0, armModel, 0, gunMat, 0)
            drawGun(nadeModels[game.nadeKind], vpVm, 1.15f, hideMag = true)
        } else cookK = 0f
    }

    /** Kollar aynı duruştaysa köşeler yeniden hesaplanmaz. */
    private var armKey: SkinModel.Clip? = null
    private var armFade = false
    private val armAt = FloatArray(3)
    private var armT = 0f

    private fun drawArms(clip: SkinModel.Clip, off: FloatArray?, t: Float = 0f) {
        val ox = off?.get(0) ?: 0f
        val oy = off?.get(1) ?: 0f
        val oz = off?.get(2) ?: 0f
        if (arms.fadeK > 0f || armFade || armKey !== clip || t != armT || ox != armAt[0] || oy != armAt[1] || oz != armAt[2]) {
            armKey = clip
            armFade = arms.fadeK > 0f
            armT = t
            armAt[0] = ox; armAt[1] = oy; armAt[2] = oz
            arms.skin(clip, t, false, armOut, off)
            armBuf.position(0)
            armBuf.put(armOut)
            armBuf.position(0)
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, armVbo)
            GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, arms.nv * 10 * 4, armBuf, GLES20.GL_DYNAMIC_DRAW)
        }
        bindVbo(armVbo)
        setModel(armModel, vpVm)
        GLES20.glUniform4f(uTint, 1.2f, 1.2f, 1.2f, 1f)
        GLES20.glUniform1f(uMatU, 0f)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, armIbo)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, arms.indices.size, GLES20.GL_UNSIGNED_SHORT, 0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
        bindVbo(cubeVbo)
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
        // Köşe alanları her programda aynı numarada: program değişince yeniden ayarlamak gerekmez
        for ((i, n) in arrayOf("aPos", "aNrm", "aCol", "aMat", "aUV", "aBone", "aW", "aAdd").withIndex()) GLES20.glBindAttribLocation(p, i, n)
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
    fun clear() { n = 0 }
    fun write(b: FloatBuffer) {
        b.position(0)
        b.put(data, 0, n)
        b.position(0)
    }

    /** Tek yüz: axis yüzeyin baktığı eksen (0 x, 1 y, 2 z), a ve b yarım boylar. */
    fun face(x: Float, y: Float, z: Float, axis: Int, a: Float, b: Float, color: Int, m: Float) {
        val r = ((color shr 16) and 255) / 255f
        val g = ((color shr 8) and 255) / 255f
        val bl = (color and 255) / 255f
        when (axis) {
            0 -> quad(x, y - b, z + a, x, y - b, z - a, x, y + b, z - a, x, y + b, z + a, 1f, 0f, 0f, r, g, bl, m)
            1 -> quad(x - a, y, z + b, x + a, y, z + b, x + a, y, z - b, x - a, y, z - b, 0f, 1f, 0f, r, g, bl, m)
            else -> quad(x - a, y - b, z, x + a, y - b, z, x + a, y + b, z, x - a, y + b, z, 0f, 0f, 1f, r, g, bl, m)
        }
    }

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

    /** z ekseni çevresinde döndürülmüş profil: r[i] yarıçap, z[i] konum. */
    fun lathe(r: FloatArray, z: FloatArray, seg: Int, color: Int, m: Float) {
        val cr = ((color shr 16) and 255) / 255f
        val cg = ((color shr 8) and 255) / 255f
        val cb = (color and 255) / 255f
        for (i in 0 until r.size - 1) {
            val dr = r[i + 1] - r[i]
            val dz = z[i + 1] - z[i]
            val l = max(1e-6f, sqrt(dr * dr + dz * dz))
            val nr = -dz / l
            val nz = dr / l
            for (k in 0 until seg) {
                fun p(j: Int, q: Int) {
                    val a = 6.2831853f * q / seg
                    v(cos(a) * r[j], sin(a) * r[j], z[j], cos(a) * nr, sin(a) * nr, nz, cr, cg, cb, m)
                }
                p(i, k); p(i, k + 1); p(i + 1, k + 1)
                p(i, k); p(i + 1, k + 1); p(i + 1, k)
            }
        }
    }

    fun buffer(): FloatBuffer {
        val bb = ByteBuffer.allocateDirect(n * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        bb.put(data, 0, n)
        bb.position(0)
        return bb
    }
}
