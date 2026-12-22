package com.kafecatisma.app

import android.content.Context
import android.graphics.Canvas
import android.view.MotionEvent
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

/** Gerçek HudView'ı sahte Android üstünde çalıştırır: dokunur, düğme sürükler, ekranları PNG'ye çizer. */
object HudSim {
    private const val W = 2000
    private const val H = 900
    private val dt = 1f / 30f
    fun run() {
        val ctx = Context()
        val g = Game(Sounds())
        val hud = HudView(ctx, g).also { it.size(W, H) }
        fun shot(n: String, v: HudView = hud, w: Int = W, h: Int = H) {
            val im = BufferedImage(w, h, BufferedImage.TYPE_INT_RGB)
            val gr = im.createGraphics()
            gr.color = java.awt.Color(92, 104, 112); gr.fillRect(0, 0, w, h)
            v.paint(Canvas(gr, w, h))
            File("hud").mkdirs(); ImageIO.write(im, "png", File("hud/$n.png"))
        }
        fun down(x: Float, y: Float) = hud.onTouchEvent(MotionEvent(MotionEvent.ACTION_DOWN, 0, x, y))
        fun moveTo(x: Float, y: Float) = hud.onTouchEvent(MotionEvent(MotionEvent.ACTION_MOVE, 0, x, y))
        fun up() = hud.onTouchEvent(MotionEvent(MotionEvent.ACTION_UP, 0, 0f, 0f))
        fun tap(x: Float, y: Float) { down(x, y); up() }
        fun ok(b: Boolean, n: String) = println("DBG hud ${if (b) "tamam" else "HATA"}: $n")

        // Ayarlardan düğme taşıma: ateşi yukarı, zıplamayı sola
        tap(1000f, 820f); shot("1_ayarlar")
        tap(1000f, 580f)
        shot("2_duzenle")
        down(1795f, 615f); moveTo(1700f, 480f); moveTo(1600f, 420f); shot("3_suruklerken"); up()
        down(1908f, 815f); moveTo(1500f, 800f); up()
        down(1900f, 400f); moveTo(1000f, 20f); up() // üst skor alanına konamaz
        down(1000f, 134f + 36f); moveTo(1900f, 400f); up()
        tap(850f, 50f)
        ok(ctx.getSharedPreferences("", 0).m["yer_ates_x"] == 0.8f, "yer kaydedildi ${ctx.getSharedPreferences("", 0).m}")
        tap(1200f, 725f)

        g.teamSize = 4
        g.input.commands.add(Input.START_MED); g.update(dt)
        g.buyOpen = false; shot("4_satinalma")
        g.input.commands.add(Input.READY); g.update(dt)
        down(1600f, 420f); ok(g.input.fire, "yeni yerden ates"); up(); ok(!g.input.fire, "ates birakildi")
        down(1908f, 700f); ok(!g.input.fire, "eski yer bos"); up()
        tap(1500f, 800f); g.update(dt); ok(g.player.vy > 0f, "yeni yerden ziplama")
        repeat(100) { g.update(dt) }
        for (f in g.fighters) if (f.ai != null && f.team == 0) { f.tagOn = true; f.tagX = 700f + 130f * g.fighters.indexOf(f); f.tagY = 400f }
        // Ölüm mesajlarının hepsi: beş silah, bomba, kafadan vuruş
        g.feed.clear()
        for (i in 0..5) g.feed.add(Feed("Murat", i % 2, "", "Kurt", 1 - i % 2, i, i == 0 || i == 2 || i == 4))
        shot("12_olum_mesajlari"); g.feed.clear()
        g.aimName = "Pençe"; shot("5_oyun")
        // Kayıt kalıcı mı: yeni ekran aynı yerleri okur; dar ekranda da taşmaz
        HudView(ctx, g).also { it.size(1600, 900) }.let { shot("6_dar_ekran", it, 1600, 900) }

        var n = 0
        // Oyuncunun, takım arkadaşları hayattayken öldüğü bir round bul
        while ((g.phase != Game.LIVE || g.player.alive || g.aliveCount(0) < 3) && n++ < 200000) {
            if (g.phase == Game.MATCH_END) g.input.commands.add(Input.START_MED)
            g.input.aim = true
            g.update(dt)
        }
        for (f in g.fighters) f.tagOn = false
        repeat(20) { g.update(dt) }; shot("7_olduren")
        n = 0
        while (g.killT > 0f && n++ < 400) g.update(dt)
        shot("8_izleme")
        if (g.phase == Game.LIVE && g.aliveCount(0) > 1) { val a = g.spec; tap(1170f, 828f); g.update(dt); g.update(dt); ok(g.spec !== a, "sonraki arkadas") }
        tap(300f, 50f); shot("9_tablo"); tap(1000f, 300f)
        n = 0
        while (g.phase != Game.ROUND_END && n++ < 40000) g.update(dt)
        repeat(8) { g.update(dt) }; shot("10_round_sonu")
        n = 0
        while (g.phase != Game.MATCH_END && n++ < 90000) g.update(dt)
        shot("11_mac_sonu")
        // Eski hâline döndür
        g.input.commands.add(Input.TO_MENU); g.update(dt)
        tap(1000f, 820f); tap(1000f, 580f); tap(1160f, 50f); tap(850f, 50f); tap(1200f, 725f)
        ok(ctx.getSharedPreferences("", 0).m["yer_ates_x"] == (W - 205f) / W, "eski haline dondu")
    }
}
fun main() = HudSim.run()
