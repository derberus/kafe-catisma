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
        ModelLoader.loadMdl(ctx, "pm12"), // kendi modelimiz (araclar/build_shotgun.py)
        ModelLoader.loadMdl(ctx, "m700"),
        null,
        ModelLoader.loadMdl(ctx, "tec9"),
        ModelLoader.loadMdl(ctx, "mac10"),
        ModelLoader.loadMdl(ctx, "bullpup"),
        ModelLoader.loadMdl(ctx, "m14"),
        ModelLoader.loadMdl(ctx, "bicak") // bıçak, sis ve flaş kendi modelimiz (araclar/build_bicak.py)
    )
    /** El bombası (kendi modelimiz: araclar/build_grenade.py); pim halkası ayrı parça. */
    private val nadeModels: Array<TexModel> = arrayOf(ModelLoader.loadMdl(ctx, "grenade"), ModelLoader.loadMdl(ctx, "sis"), ModelLoader.loadMdl(ctx, "flas"))
    /** Kurulan bomba (kendi modelimiz: araclar/build_bomb.py): gövde, kablolar, lamba ve ekran rakamları ayrı parçalar. */
    private val bombModel: TexModel = ModelLoader.loadMdl(ctx, "bomb")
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
        ModelLoader.loadMdl(ctx, "car_city"), ModelLoader.loadMdl(ctx, "car_van")
    )
    private val surfaces = Surfaces(propModels)
    private val app: Context = ctx.applicationContext
    private var cityParts: Array<CityPart> = emptyArray()
    /** Ekran kartında şu an hangi harita var ve ona ait kaynaklar (harita değişince silinir). */
    private var mapWorld: World? = null
    private val mapTex = ArrayList<Int>()
    private val mapBuf = ArrayList<Int>()
    private val small200 = FloatArray(16).also { Matrix.setIdentityM(it, 0); Matrix.scaleM(it, 0, 0.005f, 0.005f, 0.005f) }

    private fun picture(path: String): Bitmap {
        val o = BitmapFactory.Options()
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
    private fun gripY(id: Int) = when (id) { 0 -> -0.01f; 1 -> -0.045f; 2 -> -0.02f; 3 -> -0.03f; 6 -> 0.015f; 7 -> 0.03f; 8, 9 -> -0.01f; else -> 0f }
    private fun gripZ(id: Int) = when (id) { 0 -> 0.075f; 1 -> 0.055f; 2 -> 0.2f; 3 -> 0.195f; 4 -> 0.265f; 6 -> 0.1f; 7 -> 0.015f; 8 -> 0.035f; 9 -> 0.305f; else -> 0f }
    /** Namlunun ucu (x, y): bazı modellerde namlu tam ortada değil. */
    private fun muzzleX(id: Int) = when (id) { 2 -> -0.011f; 4 -> -0.009f; else -> 0f }
    private fun muzzleY(id: Int) = when (id) { 0 -> 0.05f; 1 -> 0.07f; 2 -> 0.078f; 3 -> 0.05f; 6 -> 0.1f; 7 -> 0.096f; 8, 9 -> 0.067f; else -> 0.075f }
    /** Namlu ucunun z yeri. */
    private fun muzzleZ(id: Int, m: TexModel) = if (id == 3) -0.549f else -m.length / 2f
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

    // Asker: köşeler ekran kartında kemiklere göre eğilir (işlemci yalnızca 22 kemiği hesaplar)
    private val SKIN_VS = """
        uniform mat4 uMVP;
        uniform mat4 uModel;
        uniform float uMat;
        uniform vec4 uB[66];
        attribute vec3 aPos;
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
            vC = aCol;
            vM = uMat;
            gl_Position = uMVP * q;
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
            float z = q.z - 0.0007;
            vec2 t = q.xy * uShN - 0.5;
            vec2 f = fract(t);
            vec2 b = (floor(t) + 0.5) / uShN;
            float e = 1.0 / uShN;
            float a = mix(step(z, depthAt(b)), step(z, depthAt(b + vec2(e, 0.0))), f.x);
            float c = mix(step(z, depthAt(b + vec2(0.0, e))), step(z, depthAt(b + vec2(e, e))), f.x);
            return max(mix(a, c, f.y), 1.0 - uShOn);
        }
        vec3 skyCol(float h) {
            return mix(vec3(0.30, 0.29, 0.28), mix(vec3(0.84, 0.89, 0.95), vec3(0.30, 0.50, 0.80), sqrt(clamp(h, 0.0, 1.0))), smoothstep(-0.06, 0.10, h));
        }
        void main() {
            vec3 base = vC * uTint.rgb;
            vec3 n = normalize(vN);
            float m = floor(vM + 0.5);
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
                base = texture2D(uTex, vUV).rgb * uTint.rgb * 1.25;
                spec = 0.35;
                if (m == 18.0) refl = 0.10;
            } else if (m == 14.0) {
                base = texture2D(uTex, vUV).rgb * vC * uTint.rgb * 1.3;
                spec = 0.06;
            } else if (m == 15.0) {
                vec4 t = texture2D(uTex, vUV);
                if (t.a < 0.4) discard;
                base = t.rgb * vC * uTint.rgb * 1.25;
                leaf = 1.0;
            } else if (m == 13.0) {
                // Harita dokusu: yüzeyin yönüne göre dünya koordinatından doku koordinatı
                vec3 an = abs(n);
                vec2 uv = an.y > 0.5 ? vW.xz : (an.x > 0.5 ? vec2(vW.z, -vW.y) : vec2(vW.x, -vW.y));
                uv /= uTS;
                base = texture2D(uTex, uv).rgb;
                if (uTS < 10.0) {
                    // Kabartma (ışık yönünde ikinci örnek) ve büyük ölçekli leke: döşeme tekrarı belli olmasın
                    float e = dot(base - texture2D(uTex, uv + vec2(0.004, -0.003)).rgb, vec3(0.6));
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
            vec3 V = normalize(uCam - vW);
            // Kafenin içi tavan lambalarıyla, dışarısı güneş ve gökyüzüyle aydınlanır
            float inside = step(uIn.x, vW.x) * step(vW.x, uIn.z) * step(uIn.y, vW.z) * step(vW.z, uIn.w) * step(vW.y, uInH);
            float ndl = max(dot(n, uSun), 0.0);
            if (leaf > 0.5) ndl = clamp((dot(n, uSun) + 0.6) / 1.6, 0.0, 1.0);
            float sh = ndl > 0.0 ? ((m == 19.0 && (vW.z < -10.0 || vW.x < 0.0 || vW.x > uMapS.x)) ? 1.0 : shadow(vW + n * 0.05)) : 0.0;
            vec3 sunL = vec3(1.12, 1.0, 0.83) * ndl * sh;
            vec3 col;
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
                col = base * (vec3(1.0, 0.97, 0.92) * lit + sunL * 0.7) + vec3(1.0, 0.97, 0.9) * sp * spec;
            } else {
                float ao = texture2D(uAo, (vW.xz + n.xz * 0.45) / uMapS).r;
                ao = mix(ao, 1.0, clamp(vW.y / 5.0, 0.0, 1.0));
                vec3 amb = mix(vec3(0.52, 0.48, 0.44), vec3(0.60, 0.65, 0.74), n.y * 0.5 + 0.5) * (0.48 + 0.52 * ao);
                col = base * (amb + sunL);
                if (refl > 0.0) {
                    float fr = refl + (1.0 - refl) * pow(1.0 - max(dot(n, V), 0.0), 5.0) * 0.8;
                    col = mix(col, skyCol(reflect(-V, n).y) * (0.35 + 0.65 * ao), fr);
                }
                float sp = pow(max(dot(n, normalize(uSun + V)), 0.0), 48.0);
                col += vec3(1.0, 0.95, 0.85) * sp * spec * sh;
                float fog = smoothstep(20.0, 130.0, length(uCam - vW));
                col = mix(col, vec3(0.74, 0.81, 0.90), fog * 0.75);
            }
            // Namlu ateşi ve patlamanın çevreyi aydınlatması
            vec3 fl = uFl.xyz - vW;
            float fd = dot(fl, fl) + 0.0001;
            col += base * uFlC * (0.3 + 0.7 * max(dot(n, fl * inversesqrt(fd)), 0.0)) / (1.0 + fd * uFl.w);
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
    private var sMat = 0
    private val soldierTex = IntArray(2)
    private var sB = 0
    private val frameLoc = Array(2) { IntArray(5) }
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
    private var uTint = 0
    private var uTSU = 0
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
        uMVP = GLES20.glGetUniformLocation(prog, "uMVP")
        uModel = GLES20.glGetUniformLocation(prog, "uModel")
        uMatU = GLES20.glGetUniformLocation(prog, "uMat")
        uTint = GLES20.glGetUniformLocation(prog, "uTint")
        uTSU = GLES20.glGetUniformLocation(prog, "uTS")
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
        smallVbo = fid[1]
        // Boş kovan: çap ve boy 1 birim, ağzı açık ve içi koyu
        val sm = MeshBuilder()
        sm.lathe(floatArrayOf(0.4f, 0.5f, 0.5f, 0.42f, 0.5f, 0.5f, 0.44f, 0.44f), floatArrayOf(0.5f, 0.48f, 0.44f, 0.40f, 0.35f, -0.2f, -0.32f, -0.5f), 8, 0xFFFFFF, -1f)
        sm.lathe(floatArrayOf(0f, 0.4f), floatArrayOf(0.495f, 0.5f), 8, 0xD0D0D0, -1f)
        sm.lathe(floatArrayOf(0.42f, 0f), floatArrayOf(-0.5f, -0.2f), 8, 0x181410, -1f)
        shellCount = sm.count
        shellVbo = upload(sm.buffer())
        fxMvp = GLES20.glGetUniformLocation(fxProg, "uMVP")
        skinProg = link(SKIN_VS, FS)
        sMVP = GLES20.glGetUniformLocation(skinProg, "uMVP")
        sModel = GLES20.glGetUniformLocation(skinProg, "uModel")
        sTint = GLES20.glGetUniformLocation(skinProg, "uTint")
        sMat = GLES20.glGetUniformLocation(skinProg, "uMat")
        sB = GLES20.glGetUniformLocation(skinProg, "uB")
        armKey = null
        val fn = arrayOf("uL", "uIn", "uCam", "uFl", "uFlC")
        for ((k, pr) in intArrayOf(prog, skinProg).withIndex()) for (i in fn.indices) frameLoc[k][i] = GLES20.glGetUniformLocation(pr, fn[i])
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
        for (m in gunModels.toList() + propModels.toList() + nadeModels + bombModel) {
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
            val sv = ByteBuffer.allocateDirect(s.nv * 19 * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
            sv.put(s.base, 0, s.nv * 19)
            sv.position(0)
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, skinVbo[k])
            GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, s.nv * 19 * 4, sv, GLES20.GL_STATIC_DRAW)
            val sb = ByteBuffer.allocateDirect(s.indices.size * 2).order(ByteOrder.nativeOrder()).asShortBuffer()
            sb.put(s.indices)
            sb.position(0)
            GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, skinIbo[k])
            GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, s.indices.size * 2, sb, GLES20.GL_STATIC_DRAW)
        }
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
        for (pr in intArrayOf(prog, skinProg)) {
            GLES20.glUseProgram(pr)
            GLES20.glUniform1i(GLES20.glGetUniformLocation(pr, "uTex"), 0)
            GLES20.glUniform1i(GLES20.glGetUniformLocation(pr, "uSh"), 1)
            GLES20.glUniform1i(GLES20.glGetUniformLocation(pr, "uAo"), 2)
            GLES20.glUniform3f(GLES20.glGetUniformLocation(pr, "uSun"), SUN[0], SUN[1], SUN[2])
        }
        // Bağlam yeni: eski harita kaynakları zaten yok oldu
        mapTex.clear()
        mapBuf.clear()
        shTex = 0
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
            val b = picture("tex/$file")
            val id = texture(b, mip)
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
        fun give(c: CityPart) {
            val d = c.data!!
            if (Surfaces.wants(c.flag) && c.index != null) surfaces.city.add(HitMesh.of(c))
            c.vbo = if (d is FloatBuffer) upload(d) else buffer(GLES20.GL_ARRAY_BUFFER, d as ByteBuffer)
            mapBuf.add(c.vbo)
            c.index?.let { c.ibo = buffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, it as ByteBuffer); mapBuf.add(c.ibo) }
            c.texId = own[c.tex] ?: load(c.tex, c.tex + if (c.tex == "yaprak" || c.tex.startsWith("isaret")) ".png" else ".jpg")
        }
        skyTex = load("sky", "sky2.jpg", false)
        cityParts = ModelLoader.loadCity(app, CITY[world.id]) { give(it) }.toTypedArray()
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
        aoTex = makeAo(world)
        mapTex.add(aoTex)
        val shN = makeShadow(world)
        mapTex.add(shTex)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, shTex)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE2)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, aoTex)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        for (pr in intArrayOf(prog, skinProg)) {
            GLES20.glUseProgram(pr)
            GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(pr, "uShM"), 1, false, shMat, 0)
            GLES20.glUniform1f(GLES20.glGetUniformLocation(pr, "uShOn"), shOn)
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

    private fun texture(b: Bitmap, mip: Boolean): Int {
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, ids[0])
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, if (mip) GLES20.GL_LINEAR_MIPMAP_LINEAR else GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_REPEAT)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, if (mip) GLES20.GL_REPEAT else GLES20.GL_CLAMP_TO_EDGE)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, b, 0)
        if (mip) GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
        return ids[0]
    }

    /** Kuş bakışı köşe karartması: her noktadan çevredeki duvarların göğü ne kadar kapattığı (25 cm aralık). */
    private fun makeAo(world: World): Int {
        val w = (world.W * 4f).toInt()
        val h = (world.D * 4f).toInt()
        val hg = FloatArray(w * h)
        for (b in world.solids) {
            if (b.y0 > 1.5f || b.y1 < 0.3f) continue
            val i0 = (b.x0 * 4f).toInt().coerceIn(0, w - 1)
            val i1 = (b.x1 * 4f - 0.01f).toInt().coerceIn(0, w - 1)
            val j0 = (b.z0 * 4f).toInt().coerceIn(0, h - 1)
            val j1 = (b.z1 * 4f - 0.01f).toInt().coerceIn(0, h - 1)
            for (j in j0..j1) for (i in i0..i1) hg[j * w + i] = max(hg[j * w + i], b.y1)
        }
        val dist = floatArrayOf(0.3f, 0.7f, 1.4f, 2.8f, 5.5f)
        val px = ByteBuffer.allocateDirect(w * h).order(ByteOrder.nativeOrder())
        for (j in 0 until h) for (i in 0 until w) {
            var open = 0f
            for (k in 0 until 12) {
                val a = k * 0.5236f + 0.2f
                val ca = cos(a)
                val sa = sin(a)
                var hor = 0f
                for (r in dist) {
                    val x = (i + ca * r * 4f + 0.5f).toInt()
                    val z = (j + sa * r * 4f + 0.5f).toInt()
                    if (x < 0 || z < 0 || x >= w || z >= h) continue
                    val y = hg[z * w + x]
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

    /** Harita ve güneş sabit olduğu için gölge resmi yalnız bir kez çizilir; oyun sırasında bedava. */
    private fun makeShadow(world: World): Int {
        val lim = IntArray(1)
        GLES20.glGetIntegerv(GLES20.GL_MAX_TEXTURE_SIZE, lim, 0)
        val texLim = lim[0]
        GLES20.glGetIntegerv(GLES20.GL_MAX_RENDERBUFFER_SIZE, lim, 0)
        val n = if (world.big && min(texLim, lim[0]) >= 3072) 3072 else 2048
        val mx = world.W / 2f
        val mz = world.D / 2f
        val far = if (world.big) 110f else 60f
        val top = if (world.big) 13f else 14.5f
        val lv = FloatArray(16)
        val lp = FloatArray(16)
        Matrix.setLookAtM(lv, 0, mx + SUN[0] * far, SUN[1] * far, mz + SUN[2] * far, mx, 0f, mz, 0f, 1f, 0f)
        // Haritanın sekiz köşesini ışığın gözünden kutuya sığdır
        val lo = floatArrayOf(1e9f, 1e9f, 1e9f)
        val hi = floatArrayOf(-1e9f, -1e9f, -1e9f)
        val q = FloatArray(4)
        for (k in 0 until 8) {
            Matrix.multiplyMV(q, 0, lv, 0, floatArrayOf(if (k and 1 == 0) 0f else world.W, if (k and 2 == 0) -0.2f else top, if (k and 4 == 0) 0f else world.D, 1f), 0)
            for (a in 0 until 3) { lo[a] = min(lo[a], q[a]); hi[a] = max(hi[a], q[a]) }
        }
        Matrix.orthoM(lp, 0, lo[0], hi[0], lo[1], hi[1], -hi[2] - (if (world.id == World.LIMAN) 30f else 1f), -lo[2] + 1f)
        Matrix.multiplyMM(shMat, 0, lp, 0, lv, 0)

        val ids = IntArray(3)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glGenTextures(1, ids, 0)
        shTex = ids[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, shTex)
        texParams(GLES20.GL_NEAREST)
        GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA, n, n, 0, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, null)
        GLES20.glGenRenderbuffers(1, ids, 1)
        GLES20.glBindRenderbuffer(GLES20.GL_RENDERBUFFER, ids[1])
        GLES20.glRenderbufferStorage(GLES20.GL_RENDERBUFFER, GLES20.GL_DEPTH_COMPONENT16, n, n)
        GLES20.glGenFramebuffers(1, ids, 2)
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, ids[2])
        GLES20.glFramebufferTexture2D(GLES20.GL_FRAMEBUFFER, GLES20.GL_COLOR_ATTACHMENT0, GLES20.GL_TEXTURE_2D, shTex, 0)
        GLES20.glFramebufferRenderbuffer(GLES20.GL_FRAMEBUFFER, GLES20.GL_DEPTH_ATTACHMENT, GLES20.GL_RENDERBUFFER, ids[1])
        shOn = 0f
        if (GLES20.glCheckFramebufferStatus(GLES20.GL_FRAMEBUFFER) == GLES20.GL_FRAMEBUFFER_COMPLETE) {
            shOn = 1f
            val pr = link(SH_VS, SH_FS)
            GLES20.glUseProgram(pr)
            // Gölge dokusu, içine çizilirken okunur durumda kalmasın
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, worldTex[0])
            GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            val ap = GLES20.glGetAttribLocation(pr, "aPos")
            val au = GLES20.glGetAttribLocation(pr, "aUV")
            val um = GLES20.glGetUniformLocation(pr, "uMVP")
            val ul = GLES20.glGetUniformLocation(pr, "uLeaf")
            for (a in 0 until 8) GLES20.glDisableVertexAttribArray(a)
            GLES20.glViewport(0, 0, n, n)
            GLES20.glClearColor(1f, 1f, 1f, 1f)
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
            GLES20.glEnableVertexAttribArray(ap)
            GLES20.glVertexAttrib2f(au, 0f, 0f)
            GLES20.glUniformMatrix4fv(um, 1, false, shMat, 0)
            GLES20.glUniform1f(ul, 0f)
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, worldVbo)
            GLES20.glVertexAttribPointer(ap, 3, GLES20.GL_FLOAT, false, 40, 0)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, worldCount)
            Matrix.multiplyMM(mvp, 0, shMat, 0, small200, 0)
            GLES20.glUniformMatrix4fv(um, 1, false, mvp, 0)
            for (c in cityParts) {
                if (c.flag == 3 || c.flag == 4 || c.flag == 11 || c.flag == 20 || c.flag == 22) continue // ince teller ve uzak cepheler
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, c.vbo)
                GLES20.glVertexAttribPointer(ap, 3, GLES20.GL_SHORT, false, 24, 0)
                if (c.flag == 1) {
                    GLES20.glEnableVertexAttribArray(au)
                    GLES20.glVertexAttribPointer(au, 2, GLES20.GL_FLOAT, false, 24, 12)
                    GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, c.texId)
                    GLES20.glUniform1f(ul, 1f)
                }
                drawPart(c)
                if (c.flag == 1) {
                    GLES20.glDisableVertexAttribArray(au)
                    GLES20.glUniform1f(ul, 0f)
                }
            }
            GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
            for (pp in world.props) {
                Matrix.setIdentityM(model, 0)
                Matrix.translateM(model, 0, pp.x, 0f, pp.z)
                Matrix.rotateM(model, 0, pp.yaw, 0f, 1f, 0f)
                Matrix.multiplyMM(mvp, 0, shMat, 0, model, 0)
                GLES20.glUniformMatrix4fv(um, 1, false, mvp, 0)
                for (part in propModels[pp.model].parts) {
                    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, part.vbo)
                    GLES20.glVertexAttribPointer(ap, 3, GLES20.GL_FLOAT, false, 32, 0)
                    drawModelPart(part, 1)
                }
            }
            GLES20.glDisableVertexAttribArray(ap)
            GLES20.glDeleteProgram(pr)
            GLES20.glClearColor(0.74f, 0.81f, 0.9f, 1f)
        }
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
        GLES20.glDeleteFramebuffers(1, ids, 2)
        GLES20.glDeleteRenderbuffers(1, ids, 1)
        GLES20.glViewport(0, 0, scrW, scrH)
        return n
    }
    private var scrW = 1
    private var scrH = 1

    private fun drawPart(c: CityPart) {
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, c.ibo)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, c.count, GLES20.GL_UNSIGNED_SHORT, 0)
    }

    /** Sokak ve eşyalar: yalnız ekrana giren bölgeler, yakından uzağa (arkada kalan pikseller boşuna boyanmaz). */
    private fun drawCity() {
        bindVbo(worldVbo)
        setModel(small200, vp)
        // Deniz dokusunun kayması (bayrak 4)
        seaT = (seaT + lastDt * 0.02f) % 10f
        GLES20.glUniform4f(uBlobU, seaT, seaT * 0.7f, 0f, 0f)
        GLES20.glUniform4f(uTint, 1.3f, 1.3f, 1.3f, 1f)
        GLES20.glDisableVertexAttribArray(aMat)
        GLES20.glVertexAttrib1f(aMat, -1f)
        GLES20.glEnableVertexAttribArray(aUV)
        val a = cityParts
        for (c in a) {
            val b = c.box!!
            val dx = max(0f, max(b[0] - eye[0], eye[0] - b[3]))
            val dz = max(0f, max(b[2] - eye[2], eye[2] - b[5]))
            val d2 = dx * dx + dz * dz
            // Uzaktaki cephelerin kabartması yerine tek düz resim çizilir (üçgen sayısı yarıya iner)
            // Eşyalar üç kademe: yakın, orta, uzak. Dürbünle bakınca kademeler uzağa kayar.
            val skip = when (c.flag) {
                10 -> d2 >= NEAR2
                11 -> d2 < NEAR2
                20 -> d2 * lodK >= ITEM_NEAR2
                21 -> d2 * lodK < ITEM_NEAR2 || d2 * lodK >= ITEM_FAR2
                22 -> d2 * lodK < ITEM_FAR2
                else -> false
            }
            c.key = if (skip || !boxInView(b)) 1e9f else d2 + (if (c.flag == 1) 1e6f else 0f)
        }
        // Sıra kareden kareye az değiştiği için araya sokmalı sıralama yeter
        for (i in 1 until a.size) {
            val c = a[i]
            var j = i - 1
            while (j >= 0 && a[j].key > c.key) { a[j + 1] = a[j]; j-- }
            a[j + 1] = c
        }
        for (c in a) {
            if (c.key >= 1e9f) break
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, c.texId)
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, c.vbo)
            GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_SHORT, false, 24, 0)
            GLES20.glVertexAttribPointer(aNrm, 3, GLES20.GL_BYTE, true, 24, 8)
            GLES20.glVertexAttribPointer(aUV, 2, GLES20.GL_FLOAT, false, 24, 12)
            GLES20.glVertexAttribPointer(aCol, 3, GLES20.GL_UNSIGNED_BYTE, true, 24, 20)
            GLES20.glUniform1f(uMatU, when (c.flag) { 1 -> 15f; 2 -> 16f; 4 -> 19f; else -> 14f })
            drawPart(c)
        }
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
        bindVbo(cubeVbo)
    }

    private val CITY = arrayOf("city", "city2", "city3")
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
        val gy = game.world.groundAt(f.x, f.z, 0.15f, f.y)
        val k = (1f - (f.y - gy) / 2f).coerceIn(0.2f, 1f)
        val r = if (f.alive) 0.55f else 0.85f
        drawDisc(f.x, max(gy, 0f) + 0.012f, f.z, r, 0.55f * k)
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

    /** Oyun uzun süre yavaş kalırsa çağrılır (MainActivity çözünürlüğü düşürür). */
    var onSlow: ((Float) -> Unit)? = null
    private var slowT = 0f
    private var slowN = 0
    private var slowRow = 0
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
            // Art arda iki yavaş ölçüm: çözünürlük bir kademe düşer
            slowRow = if (fps < 50f) slowRow + 1 else 0
            if (slowRow >= 2) { slowRow = 0; onSlow?.invoke(fps) }
            slowT = 0f
            slowN = 0
        }
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = if (lastNanos == 0L) 0f else ((now - lastNanos) / 1e9f)
        lastNanos = now
        if (dt > 0f) lastDt = dt
        watchSpeed(dt)
        synchronized(game) { game.update(dt) }
        if (game.world !== mapWorld) { loadMap(game.world); lastNanos = System.nanoTime() }

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        val wd = game.world

        val p = game.player
        val w = p.weapon
        val fov = if (game.aiming) w.zoomFov else 72f
        Matrix.perspectiveM(proj, 0, fov / aspect.coerceAtLeast(1f) * 1.25f, aspect, 0.08f, if (game.world.id == World.LIMAN) 320f else 150f)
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
        aimFrustum(ex, eyeY, ez)

        flashLight()
        for (k in 1 downTo 0) {
            GLES20.glUseProgram(if (k == 0) prog else skinProg)
            val l = frameLoc[k]
            GLES20.glUniform3fv(l[0], 8, lightArr, 0)
            GLES20.glUniform4f(l[1], wd.indoor[0], wd.indoor[1], wd.indoor[2], wd.indoor[3])
            GLES20.glUniform3f(l[2], ex, eyeY, ez)
            GLES20.glUniform4f(l[3], fl[0], fl[1], fl[2], fl[3])
            GLES20.glUniform3f(l[4], fl[4], fl[4] * 0.68f, fl[4] * 0.36f)
        }

        // Harita (büyük haritada binalar önce: arkalarındaki yer boyanmaz)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        drawCity()
        bindVbo(worldVbo)
        setModel(identity, vp)
        GLES20.glUniform4f(uTint, 1f, 1f, 1f, 1f)
        GLES20.glUniform1f(uMatU, 0f)
        // Kutuların arka yüzleri hiç görünmez
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, worldPlain)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        for (t in texFiles.indices) {
            if (texCount[t] == 0) continue
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, worldTex[t])
            GLES20.glUniform1f(uTSU, texScale[t])
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, texStart[t], texCount[t])
        }
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        // Araçlar
        for (pr in wd.props) {
            if (!inView(pr.x, 0.9f, pr.z, 3f)) continue
            Matrix.setIdentityM(model, 0)
            Matrix.translateM(model, 0, pr.x, 0f, pr.z)
            Matrix.rotateM(model, 0, pr.yaw, 0f, 1f, 0f)
            drawGun(propModels[pr.model], vp, 0.9f, bodyMat = 18f, lod = lodAt(pr.x, pr.z, 9f, 24f))
        }
        drawSky()

        bindVbo(cubeVbo)
        if (game.phase == Game.MENU) {
            // Ana menüde kameranın önünde duran asker
            drawBlob(game.menuMan)
            drawFighter(game.menuMan, dt)
        }
        if (game.phase != Game.MENU) {
            // Herkes (oyuncu hariç); kameranın arkasında kalanlar çizilmez
            for (f in game.fighters) {
                // Kendi bedenin yalnızca dışarıdan bakarken görünür
                if (f === p && spec == null) continue
                if (f === spec && game.specInside) continue
                if (!inView(f.x, f.y + 0.9f, f.z, 1.5f)) continue
                drawBlob(f)
                drawFighter(f, dt)
            }
            drawScorches()
            drawHoles()
            drawSmall()
            drawTracers()
            drawCasings()
            drawGrenades()
            drawBomb()
            fxBegin(ex, eyeY, ez)
            game.fx.writeParts()
            for (k in 0 until flashN) {
                val o = k * 9
                game.fx.muzzle(flashes[o], flashes[o + 1], flashes[o + 2], flashes[o + 3], flashes[o + 4], flashes[o + 5], flashes[o + 6], flashes[o + 7], flashes[o + 8])
            }
            if (game.arcN > 1 && game.cookT >= 0f) game.fx.path(game.arc, game.arcN, if (game.nadeKind == Weapons.HE) (1f - game.cookT / 3f).coerceIn(0f, 1f) else 0f, Game.FUSE - game.cookT)
            drawFx(vp)
            projectDamageTexts()
            projectTags()
            projectMarks()
        }

        // Eldeki silah: kendi derinliğiyle, duvara girmesin
        if (game.phase != Game.MENU && p.alive && !(game.aiming && w.scope) && game.useFrac <= 0f) {
            GLES20.glClear(GLES20.GL_DEPTH_BUFFER_BIT)
            Matrix.invertM(camWorld, 0, view, 0)
            if (game.nadeOut || game.throwT > 0f) { game.gunDrawn = false; drawNadeView() }
            else if (w.slot == 2) { game.gunDrawn = false; drawKnifeView() }
            else {
                fxBegin(ex, eyeY, ez)
                drawViewModel(w)
                game.gunDrawn = true
                drawFx(vpVm)
            }
        } else {
            game.gunDrawn = false
            if (game.phase != Game.MENU && p.alive && spec == null && game.bomb.user === p) {
                GLES20.glClear(GLES20.GL_DEPTH_BUFFER_BIT)
                Matrix.invertM(camWorld, 0, view, 0)
                drawBombView()
            }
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
    private fun drawGun(m: TexModel, viewProj: FloatArray, bright: Float = 1f, magOff: FloatArray? = null, boltZ: Float = 0f, hideMag: Boolean = false, bodyMat: Float = 12f, lod: Int = 0, boltRot: Float = 0f) {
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
            } else if (role == 2 && (boltZ != 0f || boltRot != 0f)) {
                System.arraycopy(model, 0, tmp, 0, 16)
                Matrix.translateM(tmp, 0, 0f, 0f, boltZ)
                if (boltRot != 0f) {
                    // Kurma kolu kendi ekseninde kalkar (araclar/handpose.py BOLT_AXIS)
                    Matrix.translateM(tmp, 0, -0.009f, 0.075f, 0f)
                    Matrix.rotateM(tmp, 0, boltRot, 0f, 0f, 1f)
                    Matrix.translateM(tmp, 0, 0.009f, -0.075f, 0f)
                }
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
                GLES20.glUniform4f(uTint, bright, bright, bright, 1f)
            }
            drawModelPart(p, lod)
        }
        bindVbo(cubeVbo)
    }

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
        val d2 = (dx * dx + dz * dz) * lodK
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
    /** Adım animasyonlarının tasarım hızı, m/sn (araclar/export_soldier.py GAIT ile aynı). */
    private val GAIT_V = mapOf("walk" to 1.5f, "jog" to 2.7f, "run" to 4.2f, "crouchwalk" to 1.3f)

    /** İskeletli asker: hıza göre yürür/koşar, eğilir, ölünce yere yığılır; elinde gerçek silah modeli. */
    private fun drawFighter(f: Fighter, dt: Float) {
        val using = f.alive && game.bomb.user === f
        val moving = f.speedNow > 0.4f && !using
        val hold = when (f.weapon.id) { 1, 8 -> "_m"; 2, 9 -> "_r"; 3 -> "_g"; 4 -> "_s"; else -> "" }
        val clipName = when {
            !f.alive -> "death"
            f.crouch > 0.5f -> (if (moving) "crouchwalk" else "crouch") + hold
            f.speedNow > 3.4f -> "run$hold"
            f.speedNow > 2.0f -> "jog$hold"
            moving -> "walk$hold"
            else -> "idle$hold"
        }.let { if (using) (if (game.bomb.state == Bomb.CARRIED) "use_plant" else "use_defuse") else it }
        if (clipName != f.clip) {
            val gaitOld = GAIT_V[f.clip.substringBefore('_')] != null
            val old = soldier.clips[f.clip]
            f.prevClip = if (clipName == "death") "" else f.clip
            f.prevT = f.animT
            f.fadeT = FADE
            val nc = soldier.clips[clipName]
            // Adımın ortasında tempo değişirse aynı ayakla devam et
            f.animT = if (gaitOld && old != null && nc != null && GAIT_V[clipName.substringBefore('_')] != null) f.animT / old.duration * nc.duration else 0f
            f.clip = clipName
        }
        if (f.fadeT > 0f) f.fadeT -= dt
        // Gidilen yön gövdeye göre: bacaklar o yana döner, geriye giderken adımlar tersine oynar
        var legTarget = 0f
        if (moving && f.alive) {
            val fw = f.vx * sin(f.yaw) - f.vz * cos(f.yaw)
            val rt = f.vx * cos(f.yaw) + f.vz * sin(f.yaw)
            var a = atan2(rt, fw)
            val pi = Math.PI.toFloat()
            f.backward = abs(a) > if (f.backward) 1.6f else 1.95f
            if (f.backward) a -= if (a > 0f) pi else -pi
            legTarget = a.coerceIn(-1.35f, 1.35f)
        }
        f.legYaw += (legTarget - f.legYaw) * min(1f, dt * 9f)
        if (!f.alive) f.legYaw = 0f
        val rate = when (clipName.substringBefore('_')) {
            // Ayak kaymasın: animasyon hızı gerçek hızla birebir
            "walk", "jog", "run", "crouchwalk" -> f.speedNow / GAIT_V[clipName.substringBefore('_')]!! * (if (f.backward) -1f else 1f)
            else -> 1f
        }
        f.animT = if (using) game.bomb.useT else f.animT + dt * rate
        val clip = soldier.clips[clipName] ?: return
        val loop = clipName != "death"
        soldier.fadeClip = soldier.clips[f.prevClip]
        soldier.fadeT = f.prevT
        soldier.fadeK = if (f.fadeT > 0f && f.prevClip.isNotEmpty()) smooth(f.fadeT / FADE) else 0f
        soldier.legYaw = f.legYaw
        val bones = soldier.bones(clip, f.animT, loop)

        Matrix.setIdentityM(model, 0)
        Matrix.translateM(model, 0, f.x, f.y, f.z)
        Matrix.rotateM(model, 0, -Math.toDegrees(f.yaw.toDouble()).toFloat(), 0f, 1f, 0f)
        Matrix.scaleM(model, 0, 0.96f, 0.96f, 0.96f)
        val ally = f.team == game.player.team
        val kit = f.team and 1
        val body = if (kit == 0) soldier else soldier2
        GLES20.glUseProgram(skinProg)
        GLES20.glDisableVertexAttribArray(aMat)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, skinVbo[kit])
        GLES20.glEnableVertexAttribArray(aUV)
        GLES20.glVertexAttribPointer(aUV, 2, GLES20.GL_FLOAT, false, 76, 68)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, soldierTex[kit])
        GLES20.glUniform1f(sMat, 14f)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, 76, 0)
        GLES20.glVertexAttribPointer(aNrm, 3, GLES20.GL_FLOAT, false, 76, 12)
        GLES20.glVertexAttribPointer(aCol, 3, GLES20.GL_FLOAT, false, 76, 24)
        GLES20.glEnableVertexAttribArray(A_BONE)
        GLES20.glVertexAttribPointer(A_BONE, 4, GLES20.GL_FLOAT, false, 76, 36)
        GLES20.glEnableVertexAttribArray(A_WEIGHT)
        GLES20.glVertexAttribPointer(A_WEIGHT, 4, GLES20.GL_FLOAT, false, 76, 52)
        GLES20.glUniform4fv(sB, soldier.nb * 3, bones, 0)
        Matrix.multiplyMM(mvp, 0, vp, 0, model, 0)
        GLES20.glUniformMatrix4fv(sMVP, 1, false, mvp, 0)
        GLES20.glUniformMatrix4fv(sModel, 1, false, model, 0)
        // Takımlar kıyafetten ayrılır
        GLES20.glUniform4f(sTint, 1f, 1f, 1f, 1f)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, skinIbo[kit])
        // Uzaktaki asker daha az üçgenle çizilir (araclar/hafiflet.py)
        val lod = lodAt(f.x, f.z, 7f, 18f)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, body.lod[lod + 1] - body.lod[lod], GLES20.GL_UNSIGNED_SHORT, body.lod[lod] * 2)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
        GLES20.glDisableVertexAttribArray(A_BONE)
        GLES20.glDisableVertexAttribArray(A_WEIGHT)
        GLES20.glDisableVertexAttribArray(aUV)
        GLES20.glUseProgram(prog)
        bindVbo(cubeVbo)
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

        // Elindeki silah
        if (f.alive || f.deadT < 0.4f) {
            soldier.gun(clip, f.animT, loop, gunMat)
            val fc = soldier.fadeClip
            if (fc != null && soldier.fadeK > 0f && f.prevClip.substringAfter('_', "") == clipName.substringAfter('_', "")) {
                System.arraycopy(gunMat, 0, tmp2, 0, 16)
                soldier.gun(fc, f.prevT, true, gunMat)
                for (i in 0 until 16) gunMat[i] = gunMat[i] * soldier.fadeK + tmp2[i] * (1f - soldier.fadeK)
            }
            System.arraycopy(model, 0, tmp2, 0, 16)
            Matrix.multiplyMM(model, 0, tmp2, 0, gunMat, 0)
            val w = f.weapon
            val gm = gunModels[w.id]
            if (using) drawBombModel(vp, 1f)
            else if (gm != null) {
                // kabza elin içinde
                Matrix.translateM(model, 0, 0f, -gripY(w.id), -gripZ(w.id))
                drawGun(gm, vp, lod = lodAt(f.x, f.z, 3.5f, 14f))
                if (f.flash > 0f) {
                    addFlash(w, gm, f)
                }
            }
        }
    }

    private fun smooth(t: Float) = t * t * (3f - 2f * t)

    // ---------------- Efektler ----------------

    private val small = MeshBuilder()
    private var smallVbo = 0
    private var smallBuf: FloatBuffer = ByteBuffer.allocateDirect(36 * 40 * 170).order(ByteOrder.nativeOrder()).asFloatBuffer()

    /** Mermi izleri: yeni iz önce gerçek yüzeye oturtulur, sonra hepsi en çok iki çizimde yüzeyin üstüne işlenir. */
    private fun drawHoles() {
        val list = game.impacts
        for (k in list.indices.reversed()) {
            val i = list[k]
            if (i.ready) continue
            i.ready = true
            if (!surfaces.settle(i, game.world, texFiles)) { list.removeAt(k); continue }
            if (inView(i.x, i.y, i.z, 0.5f)) game.fx.chip(i.x, i.y, i.z, i.nx, i.ny, i.nz, i.kind)
        }
        var n = 0
        var solid = 0
        for (pass in 0..1) {
            for (i in list) {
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

    /** Kan: hepsi tek tampona yazılıp tek seferde çizilir. */
    private fun drawSmall() {
        small.clear()
        for (b in game.bloods) {
            if (!inView(b.x, b.y, b.z, 0.15f)) continue
            val a = (b.life / 3f).coerceIn(0.3f, 1f)
            val h = b.size * 0.5f
            if (b.stuck) {
                val col = rgb((120 * a).toInt() + 20, 8, 8)
                if (b.y < 0.05f) small.face(b.x, b.y + 0.002f, b.z, 1, h, h * 0.8f, col, 0f)
                else small.box(b.x - h * 0.7f, b.y - h * 0.7f, b.z - h * 0.7f, b.x + h * 0.7f, b.y + h * 0.7f, b.z + h * 0.7f, col, 0f)
            } else small.box(b.x - h, b.y - h, b.z - h, b.x + h, b.y + h, b.z + h, rgb(170, 10, 10), 10f)
        }
        val n = small.count
        if (n == 0) return
        if (n * 10 > smallBuf.capacity()) smallBuf = ByteBuffer.allocateDirect(n * 80).order(ByteOrder.nativeOrder()).asFloatBuffer()
        small.write(smallBuf)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, smallVbo)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, n * 40, smallBuf, GLES20.GL_DYNAMIC_DRAW)
        bindVbo(smallVbo)
        setModel(identity, vp)
        GLES20.glUniform4f(uTint, 1f, 1f, 1f, 1f)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, n)
        bindVbo(cubeVbo)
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
            Matrix.scaleM(model, 0, 1.3f, 1.3f, 1.3f)
            drawGun(nadeModels[g.kind], vp, 1.2f, hideMag = true)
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
    private fun flashSize(w: Weapon) = when (w.id) { 0, 6 -> 0.085f; 1, 7 -> 0.10f; 2 -> 0.15f; 8 -> 0.14f; 9 -> 0.18f; 3 -> 0.20f; else -> 0.22f }

    /** Geçerli model matrisindeki silahın namlu alevini listeye ekler (saydamlar en son çizilir). */
    private fun addFlash(w: Weapon, gm: TexModel, f: Fighter) {
        if (flashN >= 8) return
        ptIn[0] = muzzleX(w.id); ptIn[1] = muzzleY(w.id); ptIn[2] = muzzleZ(w.id, gm); ptIn[3] = 1f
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
            }
        }
        fl[0] = x; fl[1] = y; fl[2] = z; fl[3] = fall; fl[4] = k
    }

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
            Matrix.multiplyMV(projOut, 0, vp, 0, projIn, 0)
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
            Matrix.multiplyMV(projOut, 0, vp, 0, projIn, 0)
            val dst = sqrt((m.x - eye[0]) * (m.x - eye[0]) + (m.z - eye[2]) * (m.z - eye[2]))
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
    private val handRest = Array(11) { FloatArray(3) }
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
    /** KT-21'in kırmızı noktası: camın ortası (araclar/silah_son.py). */
    private val DOT_Y = 0.169f
    private val DOT_Z = 0.055f
    private val SIGHTS = arrayOf(
        floatArrayOf(0.0014f, 0.0768f, 0.0706f, 0.0782f, -0.1025f, 0.46f),
        floatArrayOf(0f, 0.1335f, 0.05f, 0.1365f, -0.30f, 0.30f),
        floatArrayOf(-0.0109f, 0.1385f, -0.0125f, 0.1370f, -0.465f, 0.34f),
        floatArrayOf(0f, 0.1035f, 0.110f, 0.1035f, -0.517f, 0.27f),
        floatArrayOf(-0.009f, 0.11f, 0.10f, 0.11f, -0.30f, 0.22f),
        floatArrayOf(0f, 0f, 0f, 0f, -0.1f, 0.3f),
        floatArrayOf(0f, 0.1275f, 0.135f, 0.1275f, -0.135f, 0.42f),
        floatArrayOf(0f, 0.1262f, 0.12f, 0.1240f, -0.10f, 0.40f),
        floatArrayOf(0f, DOT_Y, DOT_Z, DOT_Y, -0.30f, 0.26f),
        floatArrayOf(0f, 0.1035f, 0.207f, 0.0935f, -0.46f, 0.17f),
        floatArrayOf(0f, 0f, 0f, 0f, -0.1f, 0.3f)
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

    /** Şarjörü tutma ve kurma kolu noktaları (avuç uzayında) ve kolun geri gitme mesafesi. */
    private fun magPt(id: Int) = when (id) {
        0 -> floatArrayOf(0f, -0.11f, -0.005f)
        1 -> floatArrayOf(0f, -0.06f, -0.205f)
        2 -> floatArrayOf(-0.01f, -0.085f, -0.235f)
        6 -> floatArrayOf(0f, -0.075f, -0.105f)
        7 -> floatArrayOf(0f, -0.10f, -0.007f)
        8 -> floatArrayOf(0f, -0.07f, 0.155f)
        9 -> floatArrayOf(0f, -0.045f, -0.195f)
        else -> floatArrayOf(0f, -0.09f, -0.195f)
    }
    private fun boltPt(id: Int) = when (id) {
        0 -> floatArrayOf(0f, 0.075f, 0.025f)
        1 -> floatArrayOf(-0.03f, 0.145f, -0.285f)
        2 -> floatArrayOf(0.07f, 0.10f, -0.17f)
        6 -> floatArrayOf(-0.035f, 0.10f, -0.10f)
        7 -> floatArrayOf(0f, 0.11f, -0.016f)
        8 -> floatArrayOf(0f, 0.13f, -0.115f)
        9 -> floatArrayOf(0.055f, 0.08f, -0.20f)
        else -> floatArrayOf(0.05f, 0.07f, -0.095f)
    }
    private fun boltTravel(id: Int) = when (id) { 0 -> 0.045f; 1 -> 0.085f; 6 -> 0.06f; 7 -> 0.03f; 8, 9 -> 0.07f; else -> 0.1f }

    private fun mix3(a: FloatArray, b: FloatArray, t: Float, out: FloatArray) {
        val k = smooth(t.coerceIn(0f, 1f))
        for (i in 0..2) out[i] = a[i] + (b[i] - a[i]) * k
    }

    private fun reloadPose(id: Int, f: Float, rest: FloatArray) {
        magOff[0] = 0f; magOff[1] = 0f; magOff[2] = 0f
        boltZ = 0f
        magHidden = false
        System.arraycopy(rest, 0, handPos, 0, 3)
        boltRot = 0f
        if (id == 4 && boltT >= 0f) { boltRot = boltTurn(boltT); boltZ = boltBack(boltT) }
        if (id == 3) { shotgunPose(f, rest); return }
        if (f < 0f) return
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
            // Kartal: sol el tutuşuna döner, kurma kolunu sağ el çeker (fp_bolt)
            id == 4 -> if (f < 0.72f) mix3(mp, rest, (f - 0.60f) / 0.12f, handPos)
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

    // ---- Pompalı: her atıştan sonra kundak çekilir; doldururken fişekler tek tek sürülür ----
    private var pumpClock = 9f
    private var lastFlash = 0f
    private var shellInHand = false
    private val PORT = floatArrayOf(0f, -0.035f, -0.165f)
    private val POUCH = floatArrayOf(-0.10f, -0.42f, -0.02f)

    private fun shotgunPose(f: Float, rest: FloatArray) {
        shellInHand = false
        if (f < 0f) {
            // Atıştan sonra: geri çek, ileri it
            val t = (pumpClock - 0.20f) / 0.42f
            if (t in 0f..1f) boltZ = 0.085f * sin(t * Math.PI.toFloat())
            handPos[2] += boltZ
            return
        }
        when {
            f < 0.06f -> mix3(rest, POUCH, f / 0.06f, handPos)
            f < 0.74f -> {
                val c = (f - 0.06f) / 0.17f
                val u = c - c.toInt()
                shellInHand = u < 0.62f
                when {
                    u < 0.45f -> mix3(POUCH, PORT, u / 0.45f, handPos)
                    u < 0.62f -> { System.arraycopy(PORT, 0, handPos, 0, 3); handPos[2] -= 0.045f * (u - 0.45f) / 0.17f; handPos[1] += 0.012f }
                    else -> mix3(PORT, POUCH, (u - 0.62f) / 0.38f, handPos)
                }
            }
            f < 0.80f -> mix3(POUCH, rest, (f - 0.74f) / 0.06f, handPos)
            f < 0.92f -> { boltZ = 0.085f * sin((f - 0.80f) / 0.12f * Math.PI.toFloat()); handPos[2] += boltZ }
        }
    }

    // ---- Kartal: her atıştan sonra sağ el kurma kolunu kaldırır, çeker, iter, indirir (araclar/handpose.py bolt_hands) ----
    private var boltT = -1f
    private var boltRot = 0f
    private var lastGun = -1
    private fun ramp(t: Float, a: Float, b: Float) = smooth(((t - a) / (b - a)).coerceIn(0f, 1f))
    private fun boltTurn(t: Float) = 68f * (ramp(t, 0.42f, 0.53f) - ramp(t, 0.95f, 1.05f))
    private fun boltBack(t: Float) = 0.088f * (ramp(t, 0.55f, 0.70f) - ramp(t, 0.79f, 0.92f))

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
        if (p.flash > lastFlash) pumpClock = 0f else pumpClock += lastDt
        lastFlash = p.flash
        if (w.id != lastGun) { lastGun = w.id; if (p.flash <= 0f) pumpClock = 9f }
        boltT = -1f
        if (w.id == 4) {
            if (relF >= 0f) { pumpClock = 9f; boltT = 0.14f + (relF - 0.605f) * w.reload } else if (pumpClock < 1.36f) boltT = pumpClock
            if (boltT > 1.36f) boltT = -1f
        }
        // Kurarken silah ortaya kalkar ve sağa yatar: kol ve el görünür
        val bk = if (relF < 0f && boltT >= 0f) ramp(boltT, 0.14f, 0.40f) - ramp(boltT, 1.05f, 1.34f) else 0f
        val bz = if (boltT >= 0f) boltBack(boltT) else 0f

        Matrix.setIdentityM(model, 0)
        System.arraycopy(camWorld, 0, model, 0, 16)
        Matrix.multiplyMM(vpVm, 0, projVm, 0, view, 0)
        // Avuç noktasının kameraya göre yeri: belde ve nişanda (arpacık ekran ortasında)
        val pistol = w.slot == 0 || w.id == 7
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
        val roll = if (w.id == 3) -42f else if (w.id == 0) -40f * (1f - w2) else -50f * (1f - w2) + 30f * w2
        Matrix.translateM(model, 0, gx + bobX - tilt * 0.05f - bk * 0.035f, gy - bobY - swapDip * 0.3f + tilt * 0.08f + bk * 0.035f, gz + kick * (0.05f - adsK * 0.03f) + tilt * 0.05f - bk * 0.01f + bz * 0.12f)
        Matrix.rotateM(model, 0, kick * (6f - adsK * 4f) + tilt * 20f + adsTmp[3] * adsK + (1f - adsK) * 1.7f + bk * 5f - bz * 20f, 1f, 0f, 0f)
        Matrix.rotateM(model, 0, tilt * 10f + (1f - adsK) * (if (pistol) 5f else 3f) + bk * 7f, 0f, 1f, 0f)
        Matrix.rotateM(model, 0, tilt * roll + bk * 24f, 0f, 0f, 1f)
        // Kurma kolu çekilirken silah ele doğru çekilir, bırakılınca sarsılır
        if (relF >= 0f && w.id != 3 && w.id != 4) {
            val pull = if (w.id != 0 && relF in 0.70f..0.81f) smooth(((relF - 0.70f) / 0.10f).coerceIn(0f, 1f)) else 0f
            val snapT = (relF - 0.81f) / 0.07f
            val snap = if (snapT in 0f..1f) sin(snapT * Math.PI.toFloat()) * (1f - snapT) else 0f
            Matrix.translateM(model, 0, 0f, 0f, pull * 0.025f - snap * 0.03f)
            Matrix.rotateM(model, 0, -pull * 4f + snap * 9f, 1f, 0f, 0f)
            Matrix.rotateM(model, 0, snap * 4f, 0f, 1f, 0f)
        }

        val vv = vpVm
        // Kollar silah uzayında hazırlandı; klibin "gun" matrisi avuç noktasını verir
        val clip = if (boltT >= 0f) arms.clips["fp_bolt"] else arms.clips["fp_${w.id}"]
        if (clip != null) {
            if (!handRestDone) {
                for (k in handRest.indices) {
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
            drawArms(clip, if (relF >= 0f || (boltZ != 0f && w.id != 4)) armOff else null, boltT.coerceAtLeast(0f))
        }
        // Silah
        val gm = gunModels[w.id]
        if (gm != null) {
            Matrix.translateM(model, 0, 0f, -gripY(w.id), -gripZ(w.id))
            drawGun(gm, vv, 1.1f, if (relF >= 0f) magOff else null, boltZ, magHidden, boltRot = boltRot)
            // Kırmızı nokta yalnızca göz nişangâhın arkasındayken görünür
            if (w.id == 8 && adsK > 0.75f) part(0f, DOT_Y, DOT_Z, 0.0017f, 0.0017f, 0.0004f, rgb(255, 36, 24), 10f, vv)
            if (w.id == 3 && shellInHand && relF >= 0f) {
                // Eldeki fişek (silah uzayında: avuç + kabza noktası)
                val sx = handPos[0]
                val sy = handPos[1] + gripY(3) + 0.022f
                val sz = handPos[2] + gripZ(3)
                part(sx, sy, sz - 0.012f, 0.019f, 0.019f, 0.046f, rgb(170, 28, 24), 9f, vv)
                part(sx, sy, sz + 0.018f, 0.020f, 0.020f, 0.014f, rgb(214, 170, 80), 9f, vv)
            }
            // Tabancanın şarjörü kabzanın içinde: sadece doldururken dışarıda görünür
            if (w.id == 0 && relF in 0.12f..0.6f && !magHidden) {
                part(magOff[0], -0.05f + magOff[1], 0.075f + magOff[2], 0.024f, 0.11f, 0.034f, rgb(40, 40, 44), 9f, vv)
                part(magOff[0], 0.008f + magOff[1], 0.072f + magOff[2], 0.012f, 0.008f, 0.02f, rgb(200, 160, 70), 9f, vv)
            }
            // Duman ve kovan dünya görüşünde çizilir: ekranda silahın ucundan ve yuvasından çıkmalı
            val pt = EJECT[w.id]
            toWorldView(pt[0], pt[1], pt[2], game.portPos)
            toWorldView(muzzleX(w.id), muzzleY(w.id), muzzleZ(w.id, gm), game.muzzlePos)
            if (p.flash > 0f) {
                val k = (p.flash / 0.06f).coerceIn(0f, 1f)
                Matrix.multiplyMV(ptOut, 0, model, 0, floatArrayOf(muzzleX(w.id), muzzleY(w.id), muzzleZ(w.id, gm), 1f), 0)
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
        val dip = (p.cooldown - Weapons.knife.interval).coerceAtLeast(0f) * 1.6f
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
    private val armAt = FloatArray(3)
    private var armT = 0f

    private fun drawArms(clip: SkinModel.Clip, off: FloatArray?, t: Float = 0f) {
        val ox = off?.get(0) ?: 0f
        val oy = off?.get(1) ?: 0f
        val oz = off?.get(2) ?: 0f
        if (armKey !== clip || t != armT || ox != armAt[0] || oy != armAt[1] || oz != armAt[2]) {
            armKey = clip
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
