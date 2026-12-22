package com.kafecatisma.app

import android.app.Activity
import android.content.Context
import android.media.AudioManager
import android.opengl.GLSurfaceView
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.widget.FrameLayout
import javax.microedition.khronos.egl.EGL10
import kotlin.math.min

class MainActivity : Activity() {

    private lateinit var sounds: Sounds
    private lateinit var game: Game
    private lateinit var glView: GLSurfaceView
    private lateinit var hud: HudView
    private val buzzer by lazy { Buzzer(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        volumeControlStream = AudioManager.STREAM_MUSIC
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (Build.VERSION.SDK_INT >= 28) {
            window.attributes.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        sounds = Sounds(this)
        // Son oynanan haritayla açılır; ilk açılışta liman
        val prefs = getSharedPreferences("ayarlar", MODE_PRIVATE)
        game = Game(sounds, prefs.getFloat("harita", World.LIMAN.toFloat()).toInt().coerceIn(0, World.COUNT - 1))

        glView = GLSurfaceView(this)
        glView.setEGLContextClientVersion(2)
        // Oyundan kısa süre çıkıp dönünce harita baştan yüklenmesin
        glView.preserveEGLContextOnPause = true
        // Büyük haritada uzak yüzeyler titremesin diye 24 bit derinlik; yoksa 16 bit
        glView.setEGLConfigChooser { egl, display ->
            fun pick(depth: Int, samples: Int): javax.microedition.khronos.egl.EGLConfig? {
                val attrs = intArrayOf(
                    EGL10.EGL_RED_SIZE, 8, EGL10.EGL_GREEN_SIZE, 8, EGL10.EGL_BLUE_SIZE, 8,
                    EGL10.EGL_DEPTH_SIZE, depth, EGL10.EGL_RENDERABLE_TYPE, 4,
                    EGL10.EGL_SAMPLE_BUFFERS, if (samples > 0) 1 else 0, EGL10.EGL_SAMPLES, samples, EGL10.EGL_NONE
                )
                val out = arrayOfNulls<javax.microedition.khronos.egl.EGLConfig>(1)
                val n = IntArray(1)
                return if (egl.eglChooseConfig(display, attrs, out, 1, n) && n[0] > 0) out[0] else null
            }
            // Kenarlar tırtıklı olmasın: 4 örnekli yumuşatma; telefon desteklemiyorsa sırayla azalt
            pick(24, 4) ?: pick(24, 2) ?: pick(24, 0) ?: pick(16, 4) ?: pick(16, 0) ?: throw RuntimeException("Uygun ekran ayarı bulunamadı")
        }
        val renderer = Renderer(game, this)
        // Telefon zorlanırsa 3B görüntünün genişliği kademeli azalır: 1280 -> 1120 -> 960 -> 800, çok yavaşsa 640 (seçim hatırlanır)
        var maxW = prefs.getFloat("genislik2", 1120f)
        fun fit() {
            val w = glView.width
            val h = glView.height
            if (w > 0 && h > 0) {
                val k = min(1f, maxW / w)
                if (k < 1f) glView.holder.setFixedSize((w * k).toInt(), (h * k).toInt())
            }
        }
        renderer.onSlow = { fps ->
            glView.post {
                if (maxW > 810f || (maxW > 650f && fps < 35f)) {
                    maxW -= 160f
                    prefs.edit().putFloat("genislik2", maxW).apply()
                    fit()
                }
            }
        }
        glView.setRenderer(renderer)
        glView.renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
        hud = HudView(this, game)
        game.onBuzz = buzzer::buzz
        hud.menu.onExit = { finishAndRemoveTask() }
        hud.menu.onIntro = { on -> if (on) sounds.introStart() else sounds.introStop() }

        val root = FrameLayout(this)
        root.addView(glView, FrameLayout.LayoutParams(-1, -1))
        root.addView(hud, FrameLayout.LayoutParams(-1, -1))
        setContentView(root)
        // Çok yüksek çözünürlüklü ekranlarda daha akıcı olsun diye 3B görüntü biraz düşük çözünürlükte çizilir
        glView.post { fit() }
        hideSystemBars()
    }

    @Deprecated("Geri tuşu: açık sayfayı kapatır, maçtan menüye döner, ana menüde çıkışı sorar")
    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        if (!hud.back()) game.input.commands.add(Input.TO_MENU)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    override fun onPause() {
        super.onPause()
        glView.onPause()
        sounds.introStop()
        game.input.fire = false
    }

    override fun onResume() {
        super.onResume()
        glView.onResume()
    }

    override fun onDestroy() {
        super.onDestroy()
        sounds.release()
        buzzer.release()
    }

    @Suppress("DEPRECATION")
    private fun hideSystemBars() {
        if (Build.VERSION.SDK_INT >= 30) {
            window.insetsController?.let {
                it.hide(WindowInsets.Type.systemBars())
                it.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_STABLE)
        }
    }
}

/** Telefonun titreşimi: oyun döngüsünü bekletmemek için ayrı iş parçacığında çalışır. */
private class Buzzer(context: Context) {
    @Suppress("DEPRECATION")
    private val vib = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    private val on = vib?.hasVibrator() == true
    private val thread = HandlerThread("titresim").also { it.start() }
    private val handler = Handler(thread.looper)
    private var until = 0L
    private var power = 0

    @Suppress("DEPRECATION")
    fun buzz(ms: Int, amp: Int) {
        if (!on) return
        handler.post {
            // Güçlü titreşim sürerken zayıf olan onu kesmesin
            val now = SystemClock.uptimeMillis()
            if (now < until && amp < power) return@post
            until = now + ms
            power = amp
            try {
                if (Build.VERSION.SDK_INT >= 26) vib?.vibrate(VibrationEffect.createOneShot(ms.toLong(), if (vib.hasAmplitudeControl()) amp else VibrationEffect.DEFAULT_AMPLITUDE))
                else vib?.vibrate(ms.toLong())
            } catch (_: Exception) {}
        }
    }

    fun release() { thread.quitSafely() }
}
