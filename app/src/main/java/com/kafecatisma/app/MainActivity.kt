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
import kotlin.math.max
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
        // Görüntü ekranın kendi çözünürlüğünde; telefon zorlanırsa kademeli iner, rahatlayınca geri çıkar
        var net: Netlik? = null
        fun fit() {
            val w = glView.width
            val h = glView.height
            if (w <= 0 || h <= 0) return
            val q = net ?: Netlik(max(w, h), prefs.getFloat("netlik", 0f).toInt()).also { net = it }
            val k = min(1f, q.width / max(w, h).toFloat())
            glView.holder.setFixedSize((w * k).toInt(), (h * k).toInt())
        }
        renderer.onSpeed = { fps ->
            glView.post {
                val q = net
                if (q != null && q.measure(fps)) {
                    prefs.edit().putFloat("netlik", q.level.toFloat()).apply()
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
        hud.menu.introClock = sounds::introAt
        hud.onMusic = sounds::music
        hud.menu.lobby.onAsk = ::ask
        // Oda kurulunca telefon ağdaki aramaları duyabilsin
        @Suppress("DEPRECATION")
        val wifi = applicationContext.getSystemService(Context.WIFI_SERVICE) as? android.net.wifi.WifiManager
        val multi = wifi?.createMulticastLock("oda")?.apply { setReferenceCounted(false) }
        game.net.onLock = { on -> try { if (on) multi?.acquire() else multi?.release() } catch (e: RuntimeException) {} }

        val root = FrameLayout(this)
        root.addView(glView, FrameLayout.LayoutParams(-1, -1))
        root.addView(hud, FrameLayout.LayoutParams(-1, -1))
        setContentView(root)
        glView.post { fit() }
        hideSystemBars()
    }

    /** Yazı kutusu: oyuncu adı ve oda kodu için. */
    private fun ask(title: String, now: String, done: (String) -> Unit) {
        val e = android.widget.EditText(this)
        e.setSingleLine()
        e.filters = arrayOf(android.text.InputFilter.LengthFilter(12))
        e.inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        e.imeOptions = android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI or android.view.inputmethod.EditorInfo.IME_ACTION_DONE
        e.setText(now)
        e.selectAll()
        val d = android.app.AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert).setTitle(title).setView(e)
            .setPositiveButton("TAMAM") { _, _ -> if (e.text.isNotBlank()) done(e.text.toString()) }
            .setNegativeButton("VAZGEÇ", null)
            .setOnDismissListener { hideSystemBars() }
            .create()
        e.setOnEditorActionListener { _, _, _ -> if (e.text.isNotBlank()) done(e.text.toString()); d.dismiss(); true }
        d.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE)
        d.show()
        e.requestFocus()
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
        sounds.musicHold(true)
        game.input.fire = false
    }

    override fun onResume() {
        super.onResume()
        glView.onResume()
        sounds.musicHold(false)
    }

    override fun onDestroy() {
        super.onDestroy()
        game.net.leave()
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
