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
        /** Ateş basılıyken ikinci parmakla iptale dokunur. */
        fun up0() { hud.onTouchEvent(MotionEvent(MotionEvent.ACTION_DOWN, 1, 290f, 432f)); g.update(dt); up(); g.update(dt) }
        fun ok(b: Boolean, n: String) = println("DBG hud ${if (b) "tamam" else "HATA"}: $n")

        // Açılış: harita hazır değilken bekler, sonra menüye geçer
        for (t in floatArrayOf(0.45f, 0.99f, 1.5f, 2.02f, 2.45f, 2.74f, 2.95f, 3.7f, 4.35f, 4.7f)) { g.mapReady = t > 3f; hud.menu.seek(t); shot("0_acilis_%.2f".format(java.util.Locale.US, t)) }
        g.mapReady = false; hud.menu.seek(4.09f); repeat(4) { Thread.sleep(20); shot("0_acilis_bekler") }; ok(hud.menu.introT in 4f..4.1f, "acilis haritayi bekler ${hud.menu.introT}")
        g.mapReady = true; hud.menu.seek(1f); tap(500f, 500f); ok(hud.menu.introT > 4f, "dokununca gecer")
        hud.menu.seek(4.99f); repeat(3) { Thread.sleep(20); shot("0_menu") }; ok(hud.menu.introT < 0f, "acilis bitti")
        hud.menu.settle(); shot("0_menu")
        tap(240f, 335f); hud.menu.settle(); shot("0_silahlar"); tap(150f, 60f); ok(hud.menu.page == Menu.HOME, "geri")
        tap(W - 191f, 75f); hud.menu.settle(); shot("0_nasil"); ok(hud.back() && hud.menu.page == Menu.HOME, "geri tusu")
        // Kariyer: kart, kilitli ve açık ödül, geri
        val kr = g.career!!; shot("35_kart"); tap(300f, 97f); hud.menu.settle(); ok(hud.menu.page == Menu.CAREER, "kariyer sayfasi"); shot("35_kariyer_bas")
        tap(230f, 575f); ok(g.lookGun == 1 && kr.skin == 0, "kilitli kaplama yalniz denenir"); shot("35_kariyer_kilitli"); hud.back(); ok(g.lookGun == 0 && hud.menu.page == Menu.HOME, "geri donunce takili olan")
        val tl = Career.Tally(); repeat(16) { tl.kill(Weapons.all[2], it < 6, false) }; tl.rounds = 5; repeat(14) { kr.finish(tl, true, true, 2) }; ok(kr.level > 12, "seviye ${kr.level}")
        shot("35_kart_yeni"); tap(300f, 97f); tap(230f, 575f); ok(kr.skin == 1, "acik kaplama takilir"); shot("35_kariyer"); hud.back(); hud.menu.settle()
        tap(W - 230f, 817f); hud.menu.settle(); ok(hud.menu.page == Menu.WEAR && !g.menuMid, "kiyafet sayfasi"); tap(380f, 220f); ok(kr.kit == 7 && g.lookKit == 7, "sokak giyildi ${kr.kit}"); shot("36_kiyafet"); tap(900f, 700f); ok(kr.kit == 7 && g.lookKit != 7, "kilitli kiyafet yalniz denenir"); shot("36_kiyafet_kilitli"); hud.back(); hud.menu.settle(); ok(g.lookKit == 7 && g.menuMid, "geri donunce giyilen")
        tap(W - 230f, 690f); hud.menu.settle(); ok(hud.menu.page == Menu.MOVES, "hareket sayfasi"); tap(380f, 540f); ok(g.menuMan.emote == 6, "dans gosterilir ${g.menuMan.emote}"); shot("37_hareket"); hud.back(); hud.menu.settle(); g.menuMan.emote = -1; tap(W / 2f, 450f); ok(g.menuMan.emote >= 0, "askere dokununca hareket"); down(1000f, 450f); moveTo(1100f, 450f); up(); ok(g.menuTurn < -0.5f, "asker doner ${g.menuTurn}")
        for ((n, pg) in listOf("kiyafet" to 817f, "hareket" to 690f)) HudView(ctx, g).also { it.size(1600, 900); it.menu.seek(6f); shot("36_x", it, 1600, 900); it.onTouchEvent(MotionEvent(MotionEvent.ACTION_DOWN, 0, 1370f, pg)); it.menu.settle(); shot("36_${n}_dar", it, 1600, 900) }
        shot("35_lobi")
        HudView(ctx, g).also { it.size(1600, 900); it.menu.seek(6f); shot("35_x", it, 1600, 900); it.menu.settle(); shot("35_kart_dar", it, 1600, 900); it.onTouchEvent(MotionEvent(MotionEvent.ACTION_DOWN, 0, 300f, 97f)); shot("35_kariyer_dar", it, 1600, 900) }
        g.career = kr; g.tryGun = -1; g.tryKit = -1; hud.back()
        var bye = false; hud.menu.onExit = { bye = true }
        tap(W - 297f, 75f); shot("0_cikis"); tap(1150f, 545f); ok(!bye && hud.menu.page == Menu.HOME, "vazgec"); hud.back(); tap(850f, 545f); ok(bye, "cikis"); tap(1150f, 545f)

        // Ayarlardan düğme taşıma: ateşi yukarı, zıplamayı sola
        var mk = 0f; hud.onMusic = { mk = it }
        repeat(40) { Thread.sleep(80); shot("0_menu") }; ok(mk > 0.95f, "lobi muzigi acildi $mk")
        tap(W - 85f, 75f); shot("1_ayarlar")
        tap(677f, 183f); repeat(14) { Thread.sleep(80); shot("1_ayarlar_muzik") }; ok(mk == 0f, "muzik kapandi $mk"); tap(677f, 183f)
        tap(780f, 580f)
        shot("2_duzenle")
        down(1795f, 615f); moveTo(1700f, 480f); moveTo(1600f, 420f); shot("3_suruklerken"); up()
        down(1930f, 700f); moveTo(1500f, 800f); up()
        down(1900f, 400f); moveTo(1000f, 20f); up() // üst skor alanına konamaz
        down(1000f, 134f + 36f); moveTo(1900f, 400f); up()
        tap(850f, 50f)
        ok(ctx.getSharedPreferences("", 0).m["yer_ates_x"] == 0.8f, "yer kaydedildi ${ctx.getSharedPreferences("", 0).m}")
        tap(1200f, 725f)

        // Arama sürerken, komşu taramasının ortasında kurulan oda da hemen bulunmalı
        run {
            val a = Net(); a.search(); Thread.sleep(1150)
            val o = Net(); o.name = "Gec"; o.host(World.LIMAN, Game.BOMB, 3, 1); val t0 = System.nanoTime()
            while (a.found.isEmpty() && System.nanoTime() - t0 < 6_000_000_000L) Thread.sleep(20)
            val ms = (System.nanoTime() - t0) / 1_000_000L; Thread.sleep(3500)
            ok(ms < 1500, "gec kurulan oda $ms ms (tarama ${a.sweepMs} ms)"); a.leave(); o.leave(); Thread.sleep(200)
        }
        // Arkadaşla oyna: arama, oda, lobi
        run {
            tap(240f, 230f); hud.menu.settle(); ok(hud.menu.page == Menu.FRIENDS, "arkadasla sayfasi"); shot("50_ara_bos")
            hud.menu.lobby.onAsk = { _, _, done -> done("Şahin<>|34") }; tap(300f, 178f); ok(g.net.name == "Şahin34", "ad ${g.net.name}")
            val o = Net(); o.name = "Ahmet"; o.host(World.LIMAN, Game.BOMB, 3, 1)
            var w = 0; while (g.net.found.isEmpty() && w++ < 60) Thread.sleep(50); ok(g.net.found.size == 1, "oda bulundu ${g.net.found.size} ${g.net.error} / kuran: ${o.role} ${o.error}"); shot("50_ara")
            tap(1200f, 228f); w = 0; while (g.net.role != Net.GUEST && w++ < 60) Thread.sleep(50); Thread.sleep(100); ok(g.net.role == Net.GUEST && g.net.lobby?.seats?.size == 2, "odaya girildi ${g.net.error}"); shot("51_lobi_konuk")
            hud.back(); ok(g.net.role == Net.OFF && hud.menu.page == Menu.FRIENDS, "odadan cikildi"); o.leave(); Thread.sleep(200)
            tap(300f, 320f); ok(g.net.role == Net.HOST, "oda kuruldu ${g.net.error}"); shot("52_lobi_tek"); tap(1754f, 800f); ok(!g.net.playing, "tek basina baslamaz")
            val gs = listOf("Mehmet", "Zeynep", "Ali").map { n -> Net().also { it.name = n; it.search() } }
            for (q in gs) { w = 0; while (q.found.isEmpty() && w++ < 60) Thread.sleep(50); q.found.values.firstOrNull()?.let { q.join(it) }; Thread.sleep(150) }
            ok(g.net.lobby?.seats?.size == 4, "dort kisi ${g.net.lobby?.seats?.size}"); shot("53_lobi")
            tap(600f, 200f); tap(200f, 390f); shot("53_lobi_b"); tap(1000f, 473f); ok(g.net.lobby!!.mode == Game.DROP && g.net.lobby!!.map == World.ADA, "parasut adada"); shot("53_lobi_parasut")
            tap(200f, 390f); ok(g.net.lobby!!.map == World.MEYDAN, "takim savasi meydanda")
            val t0 = g.net.lobby!!.seats[1].team; tap(1400f, 256f); ok(g.net.lobby!!.seats[1].team != t0, "takim degisti")
            tap(1897f, 256f); Thread.sleep(200); ok(g.net.lobby!!.seats.size == 3, "oyuncu cikarildi")
            HudView(Context(), g).also { it.size(1600, 900); it.menu.seek(6f); shot("53_x", it, 1600, 900); it.onTouchEvent(MotionEvent(MotionEvent.ACTION_DOWN, 0, 240f, 230f)); it.menu.settle(); shot("53_lobi_dar", it, 1600, 900) }
            for (q in gs) q.leave(); hud.back(); hud.back(); Thread.sleep(100); ok(hud.menu.page == Menu.HOME && g.net.role == Net.OFF && !g.net.searching, "ana sayfaya donuldu"); hud.menu.settle()
            g.teamSize = 1; g.wantMode = Game.NORMAL; g.wantMap = World.CARSI
        }

        // Bomba modu ekranları
        tap(300f, 814f); hud.menu.settle(); shot("20_oyun_kur"); ok(hud.menu.page == Menu.PLAY, "oyun kur sayfasi")
        tap(464f, 514f); ok(g.wantMode == Game.BOMB && g.nextMap == World.MEYDAN, "bomba modu buyuk haritaya gecer"); shot("20_menu_bomba")
        tap(513f, 650f); tap(843f, 200f); ok(g.teamSize == 4 && g.nextMap == World.LIMAN && g.wantMode == Game.BOMB, "liman secildi"); shot("20_menu_liman")
        for ((i, n) in listOf("takim", "bomba", "tek", "tabanca", "yaris", "parasut").withIndex()) { tap(196f + i * 268f, 514f); ok(g.wantMode == i, "tur $n"); shot("30_menu_$n") }
        ok(g.nextMap == World.ADA, "parasut adada"); tap(732f, 514f); ok(g.nextMap == World.MEYDAN, "baska turde ada yok"); tap(1157f, 200f); ok(g.wantMap == World.KARLI && g.wantMode == Game.FFA, "karli us secildi"); shot("30_menu_karli")
        HudView(Context(), g).also { it.size(1600, 900); it.menu.seek(6f); shot("20_y", it, 1600, 900); it.onTouchEvent(MotionEvent(MotionEvent.ACTION_DOWN, 0, 300f, 814f)); it.menu.settle(); shot("30_menu_dar", it, 1600, 900) }
        modlar(g, hud, ::shot, ::tap)
        tap(300f, 814f); hud.menu.settle(); tap(464f, 514f); tap(843f, 200f); ok(g.wantMode == Game.BOMB && g.wantMap == World.LIMAN && g.phase == Game.MENU, "bombaya geri donuldu")
        HudView(Context(), g).also { it.size(1600, 900); it.menu.seek(6f); shot("20_x", it, 1600, 900); it.onTouchEvent(MotionEvent(MotionEvent.ACTION_DOWN, 0, 300f, 814f)); it.menu.settle(); g.wantMap = World.LIMAN; g.wantMode = Game.BOMB; g.teamSize = 4; shot("20_dar", it, 1600, 900) }
        tap(1750f, 750f); g.update(dt); shot("21_yukleniyor"); repeat(6) { g.update(dt) }; g.mapReady = true
        shot("22_bomba_satinal"); g.buyOpen = false; g.taskT = 4f; shot("23_gorev")
        g.input.commands.add(Input.READY); g.update(dt); g.taskT = 0f; g.messageT = 0f
        run {
            val s = g.world.sites[0]; val q = g.world.nodes.first { it[0] > s[0] + 1f && it[1] > s[1] + 1f && it[0] < s[2] - 1f && it[1] < s[3] - 1f }
            g.player.x = q[0]; g.player.z = q[1]
            g.marks[0].let { it.on = true; it.sx = 900f; it.sy = 380f; it.dist = 3f }; g.marks[1].let { it.on = true; it.sx = 1860f; it.sy = 420f; it.dist = 44f }
            g.update(dt); shot("24_kur_dugmesi"); down(1575f, 420f); ok(g.input.use, "kur dugmesi basili")
            repeat(60) { g.player.hp = 100f; g.update(dt) }; shot("25_kuruluyor")
            repeat(90) { g.player.hp = 100f; g.update(dt) }; up(); ok(!g.input.use && g.bomb.state == Bomb.PLANTED, "dokunarak kuruldu")
            g.marks[2].let { it.on = true; it.sx = 1000f; it.sy = 480f; it.dist = 1f }; g.messageT = 0f; g.useHint = "Emre bombayı imha ediyor"; shot("26_kuruldu"); g.useHint = ""
            g.input.commands.add(Input.TO_MENU); g.input.commands.add(Input.MODE); g.input.commands.add(Input.MAP); g.update(dt); for (m in g.marks) m.on = false
        }
        g.fpsAvg = 58; g.fpsLow = 47; g.viewW = 1280
        g.teamSize = 4
        g.input.commands.add(Input.START_MED); repeat(6) { g.update(dt) }; g.mapReady = true
        g.player.money = 2600; g.input.commands.add(Input.BUY + 6); g.input.commands.add(Input.BUY_NADE + 1); g.update(dt); g.buyOpen = true; g.messageT = 0f; shot("3_satin_al")
        g.player.nades[1] = 0; g.player.sidearm = null; g.player.mag[0] = 12; g.player.reserve[0] = 36; g.buyOpen = false; shot("4_satinalma")
        g.input.commands.add(Input.READY); g.update(dt)
        down(1600f, 420f); ok(g.input.fire, "yeni yerden ates"); up(); ok(!g.input.fire, "ates birakildi")
        down(1908f, 700f); ok(!g.input.fire, "eski yer bos"); up()
        tap(1926f, 830f); ok(g.input.prone, "yatma dugmesi kosede"); tap(1794f, 830f); ok(!g.input.prone && g.input.crouch, "yatarken comelme"); tap(1794f, 830f)
        tap(1500f, 800f); g.update(dt); ok(g.player.vy > 0f, "yeni yerden ziplama")
        repeat(100) { g.update(dt) }
        for (f in g.fighters) if (f.ai != null && f.team == 0) { f.tagOn = true; f.tagX = 700f + 130f * g.fighters.indexOf(f); f.tagY = 400f }
        // Ölüm mesajlarının hepsi: beş silah, bomba, kafadan vuruş
        g.feed.clear()
        for (i in 4..12) g.feed.add(Feed("Murat", i % 2, "", "Kurt", 1 - i % 2, i, i == 6 || i == 9))
        shot("12_olum_mesajlari"); g.feed.clear()
        g.aimName = "Pençe"; shot("5_oyun")
        // Bomba elde: önce bekler, basılı tutunca süre ve çizgi; sonra iptal düğmesi
        for (f in g.fighters) if (f.team == 1) { f.x = 62f; f.z = 46f }
        g.player.hp = 100f; g.player.grenades = 1
        g.input.commands.add(Input.GRENADE); repeat(14) { g.update(dt); g.player.hp = 100f }; shot("13_bomba_elde")
        down(1600f, 420f); repeat(75) { g.update(dt); g.player.hp = 100f }; shot("14_bomba_sure"); ok(g.cookT > 0f && g.arcN > 2, "bomba suresi")
        repeat(60) { g.update(dt); g.player.hp = 100f }; shot("15_bomba_son"); up0()
        ok(!g.nadeOut && g.player.grenades == 1, "bomba iptal")
        fxDump(); durusDump()
        g.player.nades[1] = 1; g.player.nades[2] = 2; g.input.commands.add(Input.GRENADE); g.update(dt); g.input.commands.add(Input.GRENADE); repeat(20) { g.update(dt); g.player.hp = 100f }; shot("16_sis_elde")
        g.award = "ÜÇLÜ!"; g.awardSub = "3 öldürme  •  kafadan"; g.awardT = 1.5f; g.hitMark = 0.2f; g.hitKill = true; shot("19_odul"); g.awardT = 0f; g.hitMark = 0f
        g.pick = Drop(Weapons.byId(2)!!, 0f, 0f, 0f, 0f); shot("20_yerden_al"); g.pick = null
        g.flashT = 0.8f; shot("17_flas_etkisi"); g.flashT = 0f; g.player.nades[1] = 0; g.player.nades[2] = 0
        g.input.commands.add(Input.SLOT_KNIFE); repeat(4) { g.update(dt); g.player.hp = 100f }; shot("18_bicak"); g.input.commands.add(Input.SLOT_PISTOL); repeat(40) { g.update(dt); g.player.hp = 100f }
        // Kayıt kalıcı mı: yeni ekran aynı yerleri okur; dar ekranda da taşmaz
        HudView(ctx, g).also { it.size(1600, 900) }.let { shot("6_dar_ekran", it, 1600, 900) }
        g.wantMap = World.CARSI; g.wantMode = Game.NORMAL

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
        val gk = g.career!!.last; ok(gk != null, "kazanc ekrani"); shot("11_kazanc_ilk"); hud.careerView.skipAnim = true; shot("11_kazanc"); g.career!!.last = Career.Gain(gk!!.lines + listOf("Kafadan  ×6" to 60, "Galibiyet" to 120, "Zor rakip" to 90, "Görev: Bombayı 1 kez kur ya da imha et" to 220, "Görev: 15 rakip vur" to 150), 900, 0, 1500, listOf(Career.SKINS[1], Career.KITS[1])); shot("11_kazanc_seviye")
        tap(1000f, 823f); ok(g.career!!.last == null && g.phase == Game.MATCH_END, "DEVAM"); shot("11_mac_sonu")
        // Eski hâline döndür
        g.input.commands.add(Input.TO_MENU); g.update(dt)
        tap(W - 85f, 75f); tap(780f, 580f); tap(1160f, 50f); tap(850f, 50f); tap(1200f, 725f)
        ok(ctx.getSharedPreferences("", 0).m["yer_ates_x"] == (W - 205f) / W, "eski haline dondu")
    }

    private fun calmBots(g: Game) {
        // Botlar yardım sandığını oyuncudan önce açmasın: yaklaşan uzağa alınır
        g.crate?.let { c -> for (f in g.fighters) if (f.ai != null && f.air == 0 && kotlin.math.hypot(f.x - c.x, f.z - c.z) < 6f) g.world.nodes.maxByOrNull { kotlin.math.hypot(it[0] - c.x, it[1] - c.z) }!!.let { f.x = it[0]; f.z = it[1]; f.y = g.world.groundAt(it[0], it[1], 0.3f, 0.2f) } }
        for (f in g.fighters) if (f.ai != null) { f.blindT = 1f; f.cooldown = 1f; if (f.alive) f.hp = 100f } }

    /** Hayatta kalma türünün ekranları. */
    private fun hayatEkran(g: Game, hud: HudView, s: (String) -> Unit, tap: (Float, Float) -> Unit) {
        fun ok(b: Boolean, n: String) = println("DBG hud ${if (b) "tamam" else "HATA"}: hayat $n")
        fun calm(n: Int) = repeat(n) { for (f in g.fighters) if (f.ai != null) { f.blindT = 1f; f.cooldown = 1f; if (f.alive) f.hp = 100f }; g.player.hp = maxOf(g.player.hp, 60f); g.update(dt) }
        fun alan(n: String) = HudView::class.java.getDeclaredField(n).also { it.isAccessible = true }
        tap(300f, 814f); hud.menu.settle(); tap(1785f, 200f); ok(g.wantMode == Game.SURVIVE && g.nextMap == World.KARAYEL, "harita karti turu secer"); s("40_menu")
        g.input.commands.add(Input.MODE + Game.SURVIVE); g.input.commands.add(Input.START_MED); repeat(6) { g.update(dt) }; g.mapReady = true
        repeat(300) { calm(1) }; s("40_ucak"); tap(150f, 200f); s("40_buyuk_harita_ucak"); ok(alan("mapOpen").getBoolean(hud), "harita acilir"); tap(900f, 500f); val mk = g.marks[4]; g.update(dt); ok(mk.show, "yer isaretlenir"); tap(150f, 200f)
        g.autoTake = false; val p = g.player; val d = g.drops.first { it.w.id == 2 }; p.air = 0; p.landT = 0f; p.y = d.y; p.x = d.x; p.z = d.z; p.vy = 0f; g.messageT = 0f; calm(20); g.messageT = 0f; s("41_liste")
        ok(g.around.isNotEmpty(), "yerde esya var"); val n0 = g.around.size; tap(1350f, 260f); calm(45); ok(p.primary != null || p.meds.sum() + p.ammo.sum() + p.bag > 0, "listeden alindi"); g.messageT = 0f; s("41_alindi $n0".substringBefore(' '))
        p.primary = Weapons.byId(2); p.mag[1] = 24; p.sidearm = Weapons.byId(1); p.mag[0] = 11; p.ammo[0] = 74; p.ammo[1] = 118; p.ammo[2] = 20; p.sync(); p.slot = 1; p.held = p.primary!!; p.helmet = 2; p.helmetHp = 60f; p.vest = 3; p.vestHp = 150f; p.bag = 2; p.meds[0] = 2; p.meds[1] = 4; p.meds[2] = 1; p.nades[0] = 2; p.nades[1] = 1; p.fit[1] = -1; p.fit[0] = -1; g.optics.fill(0); g.optics[0] = 1; g.optics[2] = 2; g.optics[5] = 1; calm(2)
        tap(74f, 836f); calm(1); s("42_canta"); ok(alan("bagOpen").getBoolean(hud), "canta acildi")
        fun el(a: Int, x: Float, y: Float) = hud.onTouchEvent(MotionEvent(a, 0, x, y))
        // 3x dürbünü birinci silaha sürükle
        el(MotionEvent.ACTION_DOWN, 1610f, 420f); el(MotionEvent.ACTION_MOVE, 1700f, 300f); s("42_canta_surukle"); el(MotionEvent.ACTION_MOVE, 1800f, 150f); el(MotionEvent.ACTION_UP, 1800f, 150f); g.update(dt); ok(g.optic(p, 1) == 2 && g.optics[2] == 1, "durbun surukleyerek takildi")
        el(MotionEvent.ACTION_DOWN, 1922f, 150f); el(MotionEvent.ACTION_MOVE, 1700f, 700f); el(MotionEvent.ACTION_UP, 1700f, 700f); g.update(dt); ok(g.optic(p, 1) == -1 && g.optics[2] == 2, "disari surukleyince sokuldu")
        el(MotionEvent.ACTION_DOWN, 1922f, 420f); el(MotionEvent.ACTION_MOVE, 1800f, 270f); el(MotionEvent.ACTION_UP, 1800f, 270f); g.update(dt); ok(g.optic(p, 0) == -1 && g.optics[5] == 1, "8x tabancaya takilmaz"); s("42_canta_uyari")
        // Mermi ve bomba dışarı sürüklenince yere düşer, kendiliğinden geri alınmaz; ilaca dokununca atılmaz
        g.meds.removeAll { kotlin.math.hypot(it.x - p.x, it.z - p.z) < 6f }; g.drops.removeAll { kotlin.math.hypot(it.x - p.x, it.z - p.z) < 6f }; val m0 = g.meds.size; g.autoTake = true; el(MotionEvent.ACTION_DOWN, 1580f, 560f); el(MotionEvent.ACTION_MOVE, 1300f, 500f); el(MotionEvent.ACTION_MOVE, 1120f, 450f); s("42_canta_mermi_at"); el(MotionEvent.ACTION_UP, 1120f, 450f); g.update(dt)
        ok(p.ammo[1] == 0 && p.reserve[1] == 0 && g.meds.size == m0 + 1 && g.meds.last().let { it.kind == Hayatta.AMMO + 1 && it.n == 118 && it.shed }, "mermi yere atildi ${p.ammo.toList()} ${g.meds.size - m0}"); calm(90); ok(p.ammo[1] == 0, "atilan mermi geri toplanmaz"); s("42_canta_atildi")
        el(MotionEvent.ACTION_DOWN, 1700f, 820f); el(MotionEvent.ACTION_MOVE, 1100f, 600f); el(MotionEvent.ACTION_UP, 1100f, 600f); g.update(dt); ok(p.nades[0] == 0 && g.meds.size == m0 + 3, "bomba yere atildi ${p.nades.toList()} ${g.meds.size - m0}")
        val a0 = p.ammo[0]; el(MotionEvent.ACTION_DOWN, 1430f, 560f); el(MotionEvent.ACTION_MOVE, 1500f, 700f); el(MotionEvent.ACTION_UP, 1500f, 700f); g.update(dt); ok(p.ammo[0] == a0 && a0 > 0, "canta icinde birakilan mermi atilmaz")
        val i0 = p.meds[1]; p.hp = 50f; tap(1660f, 690f); g.update(dt); ok(p.meds[1] >= i0 - 1 && p.healT > 0f, "ilaca dokununca kullanilir healT=${p.healT}"); calm(400)
        g.meds.lastOrNull { it.shed && it.kind == Hayatta.AMMO + 1 }?.let { g.input.item = it; g.input.commands.add(Input.TAKE) }; calm(60); ok(p.ammo[1] == 118, "atilan mermi listeden geri alinir ${p.ammo[1]}"); g.autoTake = false
        tap(1948f, 48f); ok(!alan("bagOpen").getBoolean(hud), "canta kapandi"); g.messageT = 0f; s("43_oyun")
        // Araçta 1. / 3. şahıs düğmesi
        ok(g.cars.size >= 24 && g.cars.none { it.kind < 4 }, "yalniz savas araclari ${g.cars.groupingBy { it.kind }.eachCount()}")
        for (kind in 4..6) {
            val c = g.cars.first { it.kind == kind }; val px = p.x; val pz = p.z; val py = p.y; p.x = c.x; p.z = c.z; p.y = c.y; c.park(g.world, false); c.driver = p; p.car = c; g.thirdPerson = true; calm(5); val uzak = kotlin.math.hypot(g.camX - c.x, g.camZ - c.z)
            tap(388f, 50f); calm(60); val yakin = kotlin.math.hypot(g.camX - c.x, g.camZ - c.z); ok(!g.thirdPerson && g.inCab && uzak > 1.5f && yakin < 0.7f, "aracta 1. sahis $kind uzak=$uzak yakin=$yakin"); if (kind == 6) { g.messageT = 0f; s("43_arac_1sahis") }
            g.input.moveX = 0.9f; g.input.moveY = -0.5f; calm(40); ok(c.turnA > (if (kind == 4) 6f else 25f) && c.dialR > 0.12f, "direksiyon saga doner $kind ${c.turnA} devir=${c.dialR} hiz=${c.dial}"); g.input.moveX = 0f; g.input.moveY = 0f
            tap(388f, 50f); calm(3); ok(g.thirdPerson && !g.inCab, "3. sahsa doner"); p.car = null; c.driver = null; p.x = px; p.z = pz; p.y = py; calm(2)
        }
        g.zone.t = 0.01f; calm(200); g.messageT = 0f; s("43_alan"); p.x = 320f; p.z = 60f; p.y = g.world.groundAt(p.x, p.z, 0.3f, 3f); calm(40); g.messageT = 0f; tap(150f, 200f); s("43_buyuk_harita"); tap(150f, 200f)
        // Kapı kendiliğinden açılır, açık kalır; küçük KAPAT düğmesi kapatır
        run { val d = g.world.doors.first { q -> !q.alongZ && !g.world.blocked(q.x, q.z - 1.2f, 0.3f, 0.2f, 1.7f) && !g.world.blocked(q.x, q.z + 1.2f, 0.3f, 0.2f, 1.7f) }; p.x = d.x; p.z = d.z + 1.2f; p.y = g.world.groundAt(p.x, p.z, 0.3f, 0.5f); calm(40); g.messageT = 0f; s("43_kapi"); ok(g.nearDoor != null, "KAPAT dugmesi gorunur"); val n = g.nearDoor; tap(W - 545f, 640f); calm(30); ok(n != null && g.nearDoor == null, "KAPAT dugmesi kapatir") }
        val a = g.cars.first { it.kind == 6 }; p.x = a.x + kotlin.math.cos(a.yaw) * (a.half + 0.7f); p.z = a.z + kotlin.math.sin(a.yaw) * (a.half + 0.7f); p.y = a.y; calm(6); g.messageT = 0f; s("44_araba_yani"); g.shotCar = a; g.shotCarT = 1f; a.hp = a.tough * 0.45f; s("44_araba_vuruldu"); a.hp = a.tough; g.shotCarT = 0f; ok(g.nearCar != null, "araba yaninda")
        tap(1580f, 726f); calm(12); s("44_kapi"); calm(33); ok(p.car != null, "BIN dugmesi"); g.input.moveY = -1f; calm(260); g.messageT = 0f; s("44_araba"); p.car!!.let { q -> val o = q.hp; q.hp = q.tough * 0.2f; q.tyre[3] = 0f; calm(20); g.messageT = 0f; s("44_araba_yanik"); q.hp = o; q.tyre[3] = Arac.TYRE; q.flat[3] = 0f }; el(MotionEvent.ACTION_DOWN, 1600f, 420f); ok(g.input.use && !g.input.fire, "el freni"); el(MotionEvent.ACTION_UP, 1600f, 420f); g.input.moveY = 0f; calm(200); tap(1580f, 726f); calm(4); ok(p.car == null, "IN dugmesi"); val gp = g.world.gaps.first { it.y < 1f }; p.x = gp.x + (if (gp.alongZ) 0.62f else 0f); p.z = gp.z + (if (gp.alongZ) 0f else 0.62f); p.y = g.world.groundAt(p.x, p.z, 0.28f, 0.5f); p.yaw = if (gp.alongZ) -1.5708f else 0f; calm(20); g.messageT = 0f; s("44_pencere"); ok(g.nearGap != null, "pencere yazisi"); val st = alan("settingsOpen"); st.setBoolean(hud, true); s("46_ayarlar"); tap(1220f, 583f); s("46_toplama"); val l0 = g.limits[0]; tap(947f, 237f); ok(g.limits[0] == l0 + 30, "sinir artti ${g.limits[0]}"); tap(770f, 237f); ok(g.limits[0] == l0, "sinir azaldi"); tap(1000f, 812f); st.setBoolean(hud, false)
        val kill = Game::class.java.declaredMethods.first { it.name == "damage" }.also { it.isAccessible = true }
        for (i in 5..14) kill.invoke(g, g.fighters[i], 500f, g.fighters[1 + i % 3], false, false, 1f, 0f, 2, false); g.feed.add(Feed("Oyuncu", 0, "", "Kurt", 2, Game.I_CAR, false)); calm(2); g.messageT = 0f; tap(300f, 50f); s("45_tablo"); tap(1000f, 300f)
        g.phaseT = 300f; kill.invoke(g, p, 500f, g.fighters[2], false, false, 1f, 0f, 2, false); repeat(20) { g.update(dt) }; s("45_oldun"); var n = 0; while (g.phase != Game.MATCH_END && n++ < 3000) g.update(dt); s("45_kazanc"); g.career!!.last = null; s("45_mac_sonu")
        ok(g.phase == Game.MATCH_END && g.ranking().indexOf(p) + 1 == p.rank, "sira ${p.rank}"); g.input.commands.add(Input.TO_MENU); g.update(dt); ok(g.phase == Game.MENU && g.cars.isEmpty(), "menuye donus")
    }

    /** Herkes tek, tabanca ve yarış ekranları: üst kutu, mağaza, ölüm, tablo, maç sonu. */
    private fun modlar(g: Game, hud: HudView, shot: (String, HudView, Int, Int) -> Unit, tap: (Float, Float) -> Unit) {
        fun ok(b: Boolean, n: String) = println("DBG hud ${if (b) "tamam" else "HATA"}: $n")
        fun s(n: String) = shot(n, hud, W, H)
        val kill = Game::class.java.declaredMethods.first { it.name == "damage" }.also { it.isAccessible = true }
        fun calm(n: Int) = repeat(n) { for (f in g.fighters) { if (f.ai != null) { f.blindT = 1f; f.cooldown = 1f }; if (f.alive) f.hp = 100f }; g.update(dt) }
        fun start(m: Int) { g.teamSize = 4; g.input.commands.add(Input.MODE + m); g.input.commands.add(Input.START_MED); repeat(6) { g.update(dt) }; g.mapReady = true }
        start(Game.FFA); g.messageT = 0f; s("31_tek_magaza"); g.buyOpen = false; g.input.commands.add(Input.READY); calm(3)
        for ((i, f) in g.fighters.withIndex()) { f.kills = (i * 5) % 13; f.deaths = i }
        g.messageT = 0f; s("31_tek_oyun"); g.player.protT = 2.4f; s("31_tek_koruma"); g.player.protT = 0f
        kill.invoke(g, g.player, 500f, g.fighters[2], false, false, 1f, 0f, 2, false); calm(15); s("31_tek_oldun"); tap(1000f, 828f); ok(g.buyOpen, "olunce magaza acilir"); s("31_tek_olu_magaza"); g.buyOpen = false
        calm(100); ok(g.player.alive, "yeniden dogdu"); tap(300f, 50f); s("31_tek_tablo"); tap(1000f, 300f)
        g.fighters[3].kills = 24; for (f in g.fighters) f.protT = 0f; kill.invoke(g, g.fighters[4], 500f, g.fighters[3], false, false, 1f, 0f, 2, false); calm(8); s("31_tek_bitti"); calm(140); ok(g.phase == Game.MATCH_END, "tek mac sonu"); s("31_tek_macsonu")
        g.input.commands.add(Input.TO_MENU); g.update(dt)
        start(Game.RACE); s("32_yaris_hazirlik"); g.input.commands.add(Input.READY); calm(3); g.messageT = 0f; s("32_yaris_oyun")
        for (f in g.fighters) f.protT = 0f; kill.invoke(g, g.fighters[1], 500f, g.player, true, false, 1f, 0f, 2, false); calm(3); s("32_yaris_yeni_silah"); g.messageT = 0f; g.awardT = 0f
        g.player.level = 8; for (f in g.fighters) f.protT = 0f; kill.invoke(g, g.fighters[2], 500f, g.player, false, false, 1f, 0f, 2, false); calm(20); s("32_yaris_bicak"); tap(300f, 50f); s("32_yaris_tablo"); tap(1000f, 300f)
        for (f in g.fighters) f.protT = 0f; kill.invoke(g, g.fighters[3], 500f, g.player, false, false, 1f, 0f, 2, false); calm(8); s("32_yaris_bitti"); calm(140); s("32_yaris_macsonu")
        g.input.commands.add(Input.TO_MENU); g.update(dt)
        start(Game.PISTOL); g.player.money = 3000; g.messageT = 0f; g.buyOpen = true; s("33_tabanca_magaza"); g.buyOpen = false
        g.input.commands.add(Input.TO_MENU); g.update(dt); ok(g.phase == Game.MENU, "menuye donus")
        // Paraşüt türü
        tap(300f, 814f); hud.menu.settle(); g.teamSize = 1; tap(1471f, 200f); ok(g.wantMode == Game.DROP && g.wantMap == World.ADA && g.teamSize == 4, "ada karti parasut turunu secer"); s("34_menu"); g.teamSize = 1; tap(843f, 200f); ok(g.wantMode == Game.NORMAL && g.wantMap == World.LIMAN, "baska harita normale doner"); hud.back(); s("34_ana")
        hayatEkran(g, hud, { s(it) }, tap)
        start(Game.DROP); ok(g.player.air == Hava.IN_PLANE, "ucakta"); s("34_ucak"); tap(150f, 200f); s("34_harita"); tap(1100f, 330f); g.update(dt); val mk = g.marks[4]; ok(mk.show && mk.x in 95f..110f && mk.z in 45f..55f, "haritada yer isaretlendi %.0f,%.0f".format(mk.x, mk.z)); s("34_harita_isaret"); tap(1100f, 312f); g.update(dt); ok(!mk.show, "isarete dokununca kalkar"); tap(900f, 500f); g.update(dt); ok(mk.show, "yeniden isaret"); tap(1404f, 142f); mk.on = true; mk.sx = 830f; mk.sy = 420f; mk.dist = 74f; repeat(290) { g.update(dt) }; g.messageT = 0f; s("34_ucak2")
        val y0 = g.player.air; tap(1600f, 420f); g.update(dt); ok(y0 == 1 && g.player.air == Hava.FALLING, "ATLA dugmesi"); repeat(50) { g.update(dt) }; s("34_dusus"); tap(1600f, 420f); g.update(dt); ok(g.player.air == Hava.CHUTE, "PARASUT dugmesi"); g.messageT = 0f; s("34_parasut")
        var n = 0; while (g.player.air > 0 && n++ < 3000) g.update(dt); mk.on = false; val p = g.player; ok(p.landT > 0f && g.spec === p, "inis ani"); g.messageT = 0f; s("34_inis"); repeat(45) { calmBots(g); g.update(dt) }; ok(p.landT <= 0f && g.spec === p, "omuz kamerasi"); g.messageT = 0f; p.hp = 45f; calmBots(g); s("34_yerde")
        // Sol ateş düğmesi haritaya değse de, üstüne taşınsa da harita açılmaz; haritanın boş yeri açar
        fun alan(n: String) = HudView::class.java.getDeclaredField(n).also { it.isAccessible = true }
        val f2 = alan("bFire2").get(hud); val fy = f2.javaClass.getDeclaredField("y").also { it.isAccessible = true }; val ilk = fy.getFloat(f2); fun parmak(a: Int, x: Float, y: Float) = hud.onTouchEvent(MotionEvent(a, 0, x, y))
        for ((yer, dy) in listOf(ilk to ilk - 60f, ilk to ilk - 85f, 390f to 330f, 300f to 300f)) { fy.setFloat(f2, yer); parmak(MotionEvent.ACTION_DOWN, 120f, dy); ok(g.input.fire && !alan("mapOpen").getBoolean(hud), "ates dugmesi haritayi acmaz (dugme %.0f, parmak %.0f)".format(yer, dy)); parmak(MotionEvent.ACTION_UP, 0f, 0f); ok(!g.input.fire, "parmak kalkinca ates durur") }
        fy.setFloat(f2, ilk); tap(250f, 170f); ok(alan("mapOpen").getBoolean(hud), "haritaya dokununca acilir"); tap(250f, 170f); ok(!alan("mapOpen").getBoolean(hud), "yeniden dokununca kapanir")
        val sl = p.slot; val sx = if (sl == 1) 837f else 1163f; tap(sx, 791f); repeat(12) { calmBots(g); g.update(dt) }; ok(p.slot == 3 && p.weapon === Weapons.fist, "ayni kutuya basinca bos el"); s("34_bos_el"); tap(1600f, 296f); g.update(dt); ok(p.slot == 3, "parasutte bicak yok"); tap(sx, 791f); repeat(12) { calmBots(g); g.update(dt) }; ok(p.slot == sl, "silah geri geldi")
        fun cubuk(a: Int, y: Float) = hud.onTouchEvent(MotionEvent(a, 0, 220f, y))
        cubuk(MotionEvent.ACTION_DOWN, 600f); ok(!g.input.run && g.input.moveY == -1f, "az itince yurur"); cubuk(MotionEvent.ACTION_MOVE, 530f); ok(g.input.run && g.input.moveY == -1f, "surukleyince kosar"); s("34_kosu"); cubuk(MotionEvent.ACTION_MOVE, 560f); ok(g.input.run, "kosu titremez"); cubuk(MotionEvent.ACTION_MOVE, 600f); ok(!g.input.run, "geri cekince yurur"); cubuk(MotionEvent.ACTION_UP, 600f); ok(!g.input.run && g.input.moveY == 0f, "birakinca durur")
        p.hp = 45f; tap(608f, 682f); calmBots(g); g.update(dt); g.messageT = 0f; s("34_saglik_liste"); ok(alan("medOpen").getBoolean(hud) && p.healT <= 0f, "ok listeyi acar"); tap(608f, 396f); g.update(dt); ok(p.healT > 0f && p.healKind == 2 && !alan("medOpen").getBoolean(hud), "listeden kit"); g.input.fire = true; repeat(2) { g.update(dt) }; g.input.fire = false; g.update(dt); ok(p.healT <= 0f, "iptal")
        tap(74f, 836f); p.vest = 2; p.vestHp = 90f; calmBots(g); g.update(dt); s("34_canta"); ok(alan("bagOpen").getBoolean(hud), "canta acildi"); tap(300f, 680f); g.update(dt); ok(p.slot == 0 && !alan("bagOpen").getBoolean(hud), "cantadan silah"); tap(74f, 836f); p.primary = null; p.helmet = 0; p.meds[0] = 0; p.nades.fill(0); s("34_canta_bos"); p.primary = Weapons.byId(4); p.helmet = 1; p.meds[0] = 2; p.nades[0] = 1; tap(140f, 420f)
        repeat(12) { calmBots(g); g.update(dt) }; ok(p.healKind == 0 || p.regen > 0f || p.healT > 0f, "cantadan agri kesici"); g.input.fire = true; repeat(2) { g.update(dt) }; g.input.fire = false; g.update(dt); tap(608f, 682f); tap(608f, 600f); g.update(dt); ok(p.healKind == 1, "listeden sargi"); g.input.fire = true; repeat(2) { g.update(dt) }; g.input.fire = false; g.update(dt)
        tap(388f, 50f); repeat(12) { calmBots(g); g.update(dt) }; ok(!g.thirdPerson && g.spec == null, "1. sahis dugmesi"); s("34_sahis1"); tap(388f, 50f); repeat(12) { calmBots(g); g.update(dt) }; ok(g.thirdPerson && g.spec === p, "3. sahis dugmesi")
        // Dürbünler: çevre açık, göstergeler camın içinde
        run { val w0 = p.primary; val s0 = p.slot; val f0 = p.fit[1]; p.primary = Weapons.all[4]; p.slot = 1; p.mag[1] = 5
            for (k in 1..5) { p.fit[1] = k; g.input.aim = true; var q = 0; while (!g.scoped && q++ < 200) { calmBots(g); p.hp = 100f; g.update(dt) }; ok(g.scoped, "durbun $k acildi"); g.messageT = 0f; s("36_durbun_$k") }
            g.input.aim = false; repeat(60) { calmBots(g); p.hp = 100f; g.update(dt) }; p.primary = w0; p.slot = s0; p.fit[1] = f0; repeat(12) { calmBots(g); g.update(dt) } }
        p.hp = 45f; p.regen = 0f; tap(608f, 762f); g.update(dt); ok(p.healT > 0f && p.healKind == 1, "tek dugme son malzemeyi kullanir"); repeat(80) { calmBots(g); g.update(dt) }; g.messageT = 0f; s("34_sarma"); repeat(140) { calmBots(g); p.hp = maxOf(p.hp, 50f); g.update(dt) }; ok(p.meds[1] == 2, "sargi bitti"); s("34_sardi")
        p.x = 80f; p.z = 147f; p.y = 0f; repeat(90) { p.x = 80f; p.z = 147f; calmBots(g); p.hp = 60f; g.update(dt) }; g.messageT = 0f; s("34_gaz")
        p.x = 80f; p.z = 98f; n = 0; while (g.crate == null && n++ < 9000) { calmBots(g); p.hp = 100f; g.update(dt) }; repeat(120) { calmBots(g); p.hp = 100f; g.update(dt) }; val m = g.marks[3]; m.on = true; m.sx = 1200f; m.sy = 260f; m.dist = 41f; s("34_sandik")
        n = 0; while (g.crate?.landed == false && n++ < 3000) { calmBots(g); p.hp = 100f; g.update(dt) }; g.crate?.let { c -> val q = listOf(0f to 1.3f, 1.3f to 0f, 0f to -1.3f, -1.3f to 0f).first { !g.world.blocked(c.x + it.first, c.z + it.second, 0.34f, 0f, 1.75f) }; p.x = c.x + q.first; p.z = c.z + q.second; calmBots(g); g.update(dt); m.on = false; g.messageT = 0f; s("34_ac"); tap(1440f, 505f); g.update(dt); ok(c.opened && (p.side.gold || p.primary?.gold == true), "AC dugmesi"); g.messageT = 0f; s("34_altin") }
        repeat(40) { calmBots(g); p.hp = 100f; g.update(dt) }; for (f in g.fighters) f.protT = 0f; g.fighters[1].let { it.air = 0; it.y = 0f }; kill.invoke(g, g.fighters[1], 500f, p, true, false, 1f, 0f, 2, false); repeat(8) { calmBots(g); g.update(dt) }; ok(g.killPopT > 0f && g.killPopHead, "oldurme simgesi"); s("34_oldurme"); g.killPopN = 3; g.killPopHead = false; g.awardT = 0f; s("34_oldurme_seri")
        for (f in g.fighters) f.protT = 0f; p.x = 80f; p.z = 150f; p.hp = 1f; repeat(130) { calmBots(g); if (p.alive) { p.x = 80f; p.z = 150f; p.hp = minOf(p.hp, 1f) }; if (p.alive || g.feed.none { it.icon == Game.I_GAS }) g.update(dt) }; g.awardT = 0f; g.messageT = 0f; ok(!p.alive && g.diedInGas, "gazda oldu"); s("34_gaz_olum")
        g.input.commands.add(Input.TO_MENU); g.update(dt)
    }
}
/** Askerin dışarıdan görünen duruşları: köşeler dosyaya yazılır, bilgisayarda resme çevrilir. */
/** Yere yatma: tuşlar, hız, sekme, duvar dibi, alçak yer ve vurulma. */
private fun yerDene() {
    val g = Game(Sounds()); g.input.commands.add(Input.MODE + Game.DROP); g.input.commands.add(Input.START_EASY); repeat(4) { g.update(0.016f) }
    val p = g.player; val w = g.world; p.air = 0; p.landT = 0f; p.protT = 0f
    val acik = w.nodes.first { n -> (0 until 16).all { a -> !w.blocked(n[0] + kotlin.math.cos(a * 0.393f) * 2.2f, n[1] + kotlin.math.sin(a * 0.393f) * 2.2f, 0.3f, 0f, 1.8f) } }
    p.x = acik[0]; p.z = acik[1]; p.y = w.groundAt(p.x, p.z, 0.2f, 0.5f); p.yaw = 0f
    val gid = mutableListOf<String>(); fun ok(b: Boolean, s: String) { if (!b) gid.add(s) }
    fun git(n: Int) { repeat(n) { for (f in g.fighters) if (f !== p) { f.x = 3f; f.z = 3f; f.air = 1 }; p.hp = 100f; g.update(0.016f) } }
    git(10); ok(p.height > 1.7f, "ayakta boy ${p.height}")
    g.input.prone = true; git(60); ok(p.prone == 1f && p.height < 0.56f, "yatmadi ${p.prone} ${p.height}")
    val z0 = p.z; g.input.moveY = -1f; g.input.run = true; git(63); val yol = z0 - p.z; ok(yol in 0.7f..1.05f, "surunme yolu $yol")
    g.input.moveY = 0f; g.input.run = false; g.input.commands.add(Input.JUMP); git(80); ok(p.prone == 0f && p.height > 1.7f && p.onGround, "kalkmadi ${p.prone} ${p.height}")
    // Sekme: aynı atış sayısında ayakta ve yatarken namlunun tırmanışı
    fun tara(yat: Boolean): Float { g.input.prone = yat; p.primary = Weapons.byId(2); p.slot = 1; p.held = p.weapon; p.drawT = -1f; p.mag[1] = 30; p.reserve[1] = 90; git(70); p.pitch = 0f; p.drawT = -1f; g.input.fire = true; git(60); g.input.fire = false; val r = p.pitch; git(60); return r }
    val a = tara(false); val b = tara(true); ok(a > 0.05f && b in a * 0.2f..a * 0.6f, "sekme ayakta=$a yatarken=$b")
    // Duvar dibinde yatınca bacaklar duvarda kalmaz
    var deneme = 0; var kotu = 0
    for (n in w.nodes) { for (q in 0 until 4) { val yw = q * 1.5708f; val bx = -kotlin.math.sin(yw); val bz = kotlin.math.cos(yw)
        if (deneme >= 25 || !w.blocked(n[0] + bx * 0.8f, n[1] + bz * 0.8f, 0.13f, 0.3f, 0.45f) || w.blocked(n[0] - bx * 1.2f, n[1] - bz * 1.2f, 0.32f, 0.1f, 1.7f) || w.blocked(n[0], n[1], 0.32f, 0.1f, 1.7f)) continue
        deneme++; g.input.prone = false; p.prone = 0f; p.x = n[0]; p.z = n[1]; p.y = w.groundAt(p.x, p.z, 0.2f, 0.5f); p.yaw = yw; git(3); g.input.prone = true; git(90)
        if ((1..3).any { k -> w.blocked(p.x + bx * 1.3f * k / 3f, p.z + bz * 1.3f * k / 3f, 0.13f, p.y - 0.2f, p.y + 0.4f) }) kotu++ } }
    ok(deneme > 3 && kotu <= deneme / 8, "duvar dibi $kotu/$deneme")
    println("DBG yerde ${if (gid.isEmpty()) "tamam" else "HATA " + gid} yol=%.2f sekme %.3f -> %.3f duvar %d/%d".format(yol, a, b, kotu, deneme))
}
/** Çatılarda her yöne koşulur: takılma, yerden kesilme ve ani yükselme olmamalı. */
private fun catiDene() {
    val g = Game(Sounds()); g.input.commands.add(Input.MODE + Game.DROP); g.input.commands.add(Input.START_EASY); repeat(4) { g.update(0.016f) }
    val p = g.player; val w = g.world; var yol = 0; var takil = 0; var hava = 0; var kare = 0; var enDik = 0f; val yer = ArrayList<String>()
    for (r in w.roofs) for (q in 0 until 5) for (y in 0 until 8) {
        val a = r.a0 + (r.a1 - r.a0) * (0.15f + 0.7f * ((q * 37 + y * 11) % 50) / 50f); val b = r.b0 + (r.b1 - r.b0) * (0.12f + 0.19f * q)
        val x = if (r.alongZ) b else a; val z = if (r.alongZ) a else b
        if (w.blocked(x, z, 0.4f, r.at(x, z), r.at(x, z) + 1.8f)) continue
        p.x = x; p.z = z; p.y = r.at(x, z); p.vx = 0f; p.vz = 0f; p.vy = 0f; p.yaw = y * 0.7854f; p.air = 0; p.landT = 0f; p.onGround = true; p.hp = 100f
        g.input.moveY = -1f; g.input.run = true; yol++; var dur = 0
        for (i in 0 until 90) {
            for (f in g.fighters) if (f !== p) { f.x = 3f; f.z = 3f; f.air = 1 }
            val y0 = p.y; g.update(0.016f)
            val aa = if (r.alongZ) p.z else p.x; val bb = if (r.alongZ) p.x else p.z
            if (aa < r.a0 + 0.1f || aa > r.a1 - 0.1f || bb < r.b0 + 0.1f || bb > r.b1 - 0.1f) break
            kare++; if (!p.onGround) hava++; enDik = maxOf(enDik, kotlin.math.abs(p.y - y0)); if (i > 15 && p.speedNow < 0.5f) dur++
            // Bacaya yaslanmak takılma sayılmaz
            if (dur > 12) { val sx = kotlin.math.sin(p.yaw); val sz = -kotlin.math.cos(p.yaw); if (!w.blocked(p.x + sx * 0.12f, p.z + sz * 0.12f, 0.33f, p.y + 0.2f, p.y + 1.7f)) { takil++; if (yer.size < 6) yer.add("%.1f,%.1f,%.1f y%d".format(p.x, p.y, p.z, y)) }; break }
        }
    }
    g.input.moveY = 0f; g.input.run = false
    println("DBG cati ${if (w.roofs.size > 8 && takil == 0 && hava == 0 && enDik < 0.12f) "tamam" else "HATA"} cati=${w.roofs.size} yuruyus=$yol takilma=$takil havada=$hava/$kare enDik=%.3f $yer".format(enDik))
    val alcak = g.meds.count { kotlin.math.abs(it.y - w.groundAt(it.x, it.z, 0.1f, it.y + 0.05f)) > 0.03f }
    println("DBG esya ${if (alcak == 0) "tamam" else "HATA"} yerde=${g.meds.size - alcak}/${g.meds.size}")
}
private fun durusDump() {
    val sk = ModelLoader.loadSkn(Context(), "soldier"); val g = Game(Sounds()); val p = g.player; val d = Durus(sk, g)
    g.input.commands.add(Input.MODE + Game.DROP); g.input.commands.add(Input.START_EASY); g.thirdPerson = false; repeat(4) { g.update(0.016f) }; p.air = 0; p.landT = 0f
    fun save(n: String, clip: String, at: Float = 0.2f, fall: Beden? = null) {
        val c = sk.clips[clip]!!; val g0 = FloatArray(16); sk.gun(c, at, true, g0); val up = kotlin.math.atan2(-g0[9], kotlin.math.sqrt(g0[8] * g0[8] + g0[10] * g0[10])); repeat(90) { d.pose(p, 0.016f, up) }; System.arraycopy(g0, 0, sk.grip, 0, 16); val m = if (fall != null) sk.load(fall.mats) else sk.bones(c, at, true)
        val b = java.nio.ByteBuffer.allocate(sk.nv * 32 + 16 * 4 + 24).order(java.nio.ByteOrder.LITTLE_ENDIAN); val gm = sk.grip.copyOf(); if (p.healT > 0f) { sk.palmR[0] = d.item[0]; sk.palmR[1] = d.item[1]; sk.palmR[2] = d.item[2] }
        for (v in gm) b.putFloat(v); for (v in sk.palmL) b.putFloat(v); for (v in sk.palmR) b.putFloat(v)
        for (v in 0 until sk.nv) { val q = v * 19; val r = FloatArray(6); for (k in 0..3) { val w = sk.base[q + 13 + k]; if (w <= 0f) continue; val j = sk.base[q + 9 + k].toInt() * 12; for (a in 0..2) { r[a] += w * (m[j + a * 4] * sk.base[q] + m[j + a * 4 + 1] * sk.base[q + 1] + m[j + a * 4 + 2] * sk.base[q + 2] + m[j + a * 4 + 3]); r[a + 3] += w * (m[j + a * 4] * sk.base[q + 3] + m[j + a * 4 + 1] * sk.base[q + 4] + m[j + a * 4 + 2] * sk.base[q + 5]) } }; for (a in r) b.putFloat(a); b.putFloat(sk.base[q + 17]); b.putFloat(sk.base[q + 18]) }
        File("hud/durus_$n.bin").writeBytes(b.array())
        val uz = kotlin.math.sqrt((sk.palmR[0] - gm[12]) * (sk.palmR[0] - gm[12]) + (sk.palmR[1] - gm[13]) * (sk.palmR[1] - gm[13]) + (sk.palmR[2] - gm[14]) * (sk.palmR[2] - gm[14])); println("DBG durus $n sag el-silah=%.2f nan=${m.any { it.isNaN() }} namlu=%.0f yana=%.0f".format(uz, Math.toDegrees(up.toDouble()), Math.toDegrees(kotlin.math.atan2(-g0[8], g0[10]).toDouble())))
    }
    p.primary = Weapons.byId(2); p.slot = 1; save("tut", "idle_r"); p.pitch = 0.5f; g.thirdPerson = false; save("yukari", "idle_r"); p.pitch = -0.6f; save("asagi", "idle_r"); p.pitch = 0f; g.input.fire = true; save("ates", "idle_r"); save("ates_kos", "run_r"); p.slot = 0; save("ates_hm", "idle_m"); p.primary = Weapons.byId(4); p.slot = 1; save("ates_kartal", "idle_s"); g.input.fire = false; p.primary = Weapons.byId(2)
    for ((n, q) in listOf("dolum1" to 0.11f, "dolum2" to 0.34f, "dolum3" to 0.62f)) { p.reloadT = p.weapon.reload * (1f - q); save(n, "idle_r") }; p.reloadT = 0f
    g.nadeOut = true; g.cookT = -1f; g.windT = -1f; save("bomba", "idle_r"); g.cookT = 5f; save("bomba_cek", "idle_r"); g.windT = 0.1f; save("bomba_at", "run_r"); g.nadeOut = false; g.cookT = -1f; g.windT = -1f
    p.slot = 3; save("yumruk", "idle"); g.stabT = Game.PUNCH - 0.1f; save("yumruk_at", "idle"); g.stabT = 0f; p.slot = 1; p.healKind = 1; p.healT = 1f; save("sargi", "crouch_r"); p.healT = 0f; save("zipla", "crouch_r")
    p.outT = Game.DROP_OUT; p.inT = Game.DROP_IN; p.sidearm = Weapons.byId(1); p.carry = 1f; val uz = Weapons.byId(2)!!; val hm = Weapons.byId(1)!!
    p.oldGun = uz; p.slot = 0; for ((i, t) in listOf(0.12f, 0.27f, 0.41f, 0.58f).withIndex()) { p.drawT = t; save("koy$i", "idle_r") }; for ((i, t) in listOf(0.68f, 0.84f, 1.00f, 1.18f).withIndex()) { p.drawT = t; save("al$i", "idle_m") }
    p.oldGun = hm; p.slot = 1; p.drawT = 0.34f; save("solkoy", "idle_m"); p.drawT = 0.93f; save("sagal", "idle_r"); p.sidearm = null; p.slot = 0; p.drawT = 0.93f; p.oldGun = uz; save("tabal", "idle"); p.drawT = -1f; p.oldGun = null; p.slot = 1
    p.bendE = 0.42f; save("kosu", "run_r"); p.bendE = 0.10f; p.bendD = 0.42f; save("bekle", "idle_r"); p.bendE = 0.18f; p.bendD = 0.20f; save("comel", "crouch_r"); p.bendD = 0f
    // Kaydedilmiş adımların bütün döngüsü, silah göğüste
    for ((n, cl, e) in listOf(Triple("kosu", "sprint_r", 0.64f), Triple("yuru", "walk_r", 0.08f), Triple("yan", "jogr_r", 0.08f), Triple("cyuru", "crouchwalk_r", 0.18f))) for (i in 0 until 7) {
        val t = sk.clips[cl]!!.duration * i / 7f; p.bendE = e; p.clip = cl; p.animT = t; p.runK = if (n == "kosu") 1f else 0f; p.bendD = if (n == "kosu") -0.36f else if (n == "yuru") -0.15f else 0f; save("$n$i", cl, t)
    }
    p.clip = ""; p.animT = 0f; p.runK = 0f; p.bendE = 0f; p.bendD = 0f; p.carry = 0f
    // Atıştan sonra kurma (pompalı, Kartal), geri tepme ve yaralı yürüyüş
    p.pumping = true
    for ((id, k, ts) in listOf(Triple(3, "idle_g", listOf(0.10f, 0.28f, 0.42f)), Triple(4, "idle_s", listOf(0.30f, 0.56f, 0.75f, 1.0f)))) { p.primary = Weapons.byId(id); for ((i, t) in ts.withIndex()) { p.cooldown = p.weapon.interval - t; save("kur$id$i", k) } }
    p.pumping = false; p.rack = true; p.primary = Weapons.byId(2); p.drawT = p.inT + 0.40f * Game.rackLen(p.weapon); save("kurma2", "idle_r"); for ((id, k) in listOf(1 to "idle_m", 8 to "idle_m", 9 to "idle_r")) { p.primary = Weapons.byId(id); p.drawT = p.inT + 0.40f * Game.rackLen(p.weapon); save("kurma$id", k) }; p.drawT = -1f; p.rack = false
    p.cooldown = 0f; p.primary = Weapons.byId(2); p.jolt = 1f; save("tepme", "idle_r"); p.jolt = 0f
    p.limp = 1f; p.vx = 1.4f; p.clip = "walk_r"; for (i in 0..3) { p.animT = sk.clips["walk_r"]!!.duration * i / 4f; save("topal$i", "walk_r", p.animT) }; p.limp = 0f; p.vx = 0f; p.clip = ""; p.animT = 0f
    // Yere yatma, sürünme; yatarken şarjör, kurma, bomba
    p.crouch = 1f; p.prone = 1f; p.primary = Weapons.byId(2)
    save("yer", "prone_r"); for (i in 0..3) { p.clip = "crawl_r"; save("surun$i", "crawl_r", sk.clips["crawl_r"]!!.duration * i / 4f) }; p.clip = ""
    p.reloadT = p.weapon.reload * 0.66f; save("yerdol", "prone_r"); p.reloadT = 0f; p.rack = true; p.drawT = p.inT + 0.40f * Game.rackLen(p.weapon); save("yerkur", "prone_r"); p.drawT = -1f; p.rack = false
    g.nadeOut = true; g.cookT = 5f; save("yerbomba", "prone_r"); g.nadeOut = false; g.cookT = -1f
    p.prone = 0f; p.crouch = 0f
    // Fizikle yığılma: her yönden, değişik duruşlardan; açık yerde
    val w = g.world; val o = w.nodes.first { n -> (0 until 16).all { a -> !w.blocked(n[0] + kotlin.math.cos(a * 0.393f) * 2.2f, n[1] + kotlin.math.sin(a * 0.393f) * 2.2f, 0.3f, 0f, 1.8f) } }; val yer = w.groundAt(o[0], o[1], 0.2f, 0.5f)
    var ms = 0L; var adim = 0; var kotu = 0; var enUst = 0f; var gec = 0f; val r = java.util.Random(3)
    fun dus(n: String, k: String, vz: Float, dx: Float, dz: Float, f: Float, up: Float, part: Int, tone: Float) {
        p.x = o[0]; p.y = yer; p.z = o[1]; sk.relax(); sk.fadeK = 0f; val b = Beden(w, o[0], yer, o[1], 0.2f); b.start(sk.bones(sk.clips[k]!!, 0.2f, true), 0f, 0f, vz, dx, dz, f, up, part, tone)
        val at = listOf(0.15f, 0.35f, 0.6f, 3f); var i = 0; var gone = 0f
        while (gone < 5.2f) { val a = System.nanoTime(); b.update(0.0167f, emptyList()); ms += System.nanoTime() - a; adim++; gone += 0.0167f; if (n != "" && i < 4 && gone >= at[i]) save("olu_$n${i++}", k, 0.2f, b); if (!b.rest) gec = maxOf(gec, gone) }
        val top = (0 until 14).maxOf { b.py(it) } - yer; val low = (0 until 14).minOf { b.py(it) } - yer; enUst = maxOf(enUst, top)
        if (b.mats.any { it.isNaN() } || !b.rest || top > 0.75f || low < -0.02f || kotlin.math.abs(b.x - o[0]) > 4f) { kotu++; println("DBG beden sorun $n $k top=$top low=$low rest=${b.rest}") }
    }
    dus("on", "idle_r", 0f, 0f, 1f, 1.8f, 0f, 2, 0.3f); dus("kos", "run_r", -4.6f, 0.2f, 1f, 1.8f, 0f, 2, 0.3f); dus("kafa", "idle_r", 0f, 0f, 1f, 1.8f, 0f, 3, 0.05f); dus("yan", "idle_s", 0f, 1f, 0f, 3f, 0.35f, 2, 0.3f); dus("yatan", "prone_r", 0f, 0f, 1f, 1.8f, 0f, 2, 0.3f); dus("bomba", "idle_r", 0f, 0.8f, 0.6f, 3.4f, 2.6f, 2, 0.05f)
    for (i in 0 until 60) { val a = r.nextFloat() * 6.283f; dus("", listOf("idle_r", "run_r", "crouch_r", "jog_s", "idle", "walk_g")[i % 6], if (i % 6 == 1) -4.6f else 0f, kotlin.math.sin(a), kotlin.math.cos(a), 1.5f + r.nextFloat() * 2f, if (i % 5 == 0) 2.6f else 0f, 1 + i % 3, 0.05f + r.nextFloat() * 0.4f) }
    for (i in 0 until 12) { val a = i * 0.5236f; dus("", if (i % 2 == 0) "prone_r" else "crawl_s", 0f, kotlin.math.sin(a), kotlin.math.cos(a), if (i % 3 == 0) 3.4f else 1.8f, if (i % 3 == 0) 2.6f else 0f, 1 + i % 3, 0.2f) }
    yerDene()
    catiDene()
    println("DBG beden ${if (kotu == 0) "tamam" else "HATA $kotu"} 78 dusus, en yuksek nokta %.2f, en gec duran %.1f sn, kare basina %.3f ms".format(enUst, gec, ms / 1e6 / adim))
    for (k in 0..2) for ((i, q) in listOf(0.15f, 0.30f, 0.50f, 0.66f, 0.85f).withIndex()) { p.healKind = k; p.healT = Hava.MED_TIME[k] * (1f - q); save("ilk$k$i", "idle_r") }; p.healT = 0f; p.healKind = -1
}
/** Efektlerin köşe dökümü: gerçek gölgelendiriciyle bilgisayarda resme çevrilir. */
private fun fxDump() {
    fun cam(fx: Fx, e: FloatArray, yaw: Float, pitch: Float) {
        val s = kotlin.math.sin(yaw); val c = kotlin.math.cos(yaw); val sp = kotlin.math.sin(pitch); val cp = kotlin.math.cos(pitch)
        fx.begin(c, 0f, s, -s * sp, cp, c * sp, e[0], e[1], e[2])
    }
    fun save(fx: Fx, n: String) {
        val b = java.nio.ByteBuffer.allocate(fx.n * 4).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until fx.n) b.putFloat(fx.out[i])
        File("hud/fx_$n.bin").writeBytes(b.array())
    }
    // Batı caddesi: kamera (12.5, 1.6, 42) kuzeye bakar, patlama 8 m önde
    val e = floatArrayOf(12.5f, 1.6f, 42f)
    val fx = Fx()
    fx.explosion(12.5f, 0.16f, 34f, 0f)
    var t = 0f; val at = listOf(0.05f, 0.12f, 0.25f, 0.45f, 0.9f, 1.8f); var k = 0
    while (k < at.size) { fx.update(1f / 60f); t += 1f / 60f; if (t >= at[k]) { cam(fx, e, 0f, 0f); fx.writeParts(); save(fx, "patlama$k"); println("DBG fx patlama$k parca=${fx.alive} kose=${fx.n / 10}"); k++ } }
    val sm = Fx(); sm.smokeCloud(12.5f, 0f, 35f, Cloud.LIFE); repeat(120) { sm.update(1f / 60f) }; cam(sm, e, 0f, 0f); sm.writeParts(); save(sm, "sis")
    val fb = Fx(); fb.flashPop(12.5f, 0.2f, 34f); repeat(4) { fb.update(1f / 60f) }; cam(fb, e, 0f, 0f); fb.writeParts(); save(fb, "flas")
    val m = Fx(); cam(m, e, 0f, 0f)
    m.muzzle(11.7f, 1.45f, 39.5f, 0.35f, 0f, 0.937f, 0.19f, 0.7f, 1f); m.muzzle(13.3f, 1.45f, 39.5f, 1f, 0f, 0f, 0.19f, 2.1f, 0.7f); m.muzzle(12.5f, 1.45f, 39.5f, 0f, 0f, -1f, 0.13f, 4f, 1f)
    save(m, "namlu")
    val g = Game(Sounds()); g.teamSize = 1
    g.input.commands.add(Input.START_EASY); g.update(0.016f); g.input.commands.add(Input.READY); g.update(0.016f)
    val p = g.player
    fun hold() { p.x = e[0]; p.z = e[2]; p.y = 0f; p.vx = 0f; p.vz = 0f; p.yaw = 0f; p.pitch = 0.12f; p.hp = 100f }
    p.grenades = 1; g.input.commands.add(Input.GRENADE)
    repeat(40) { hold(); g.update(0.016f) }; g.input.fire = true; repeat(50) { hold(); g.update(0.016f) }
    cam(g.fx, e, 0f, 0.12f); g.fx.path(g.arc, g.arcN, 0f, 0.8f); save(g.fx, "cizgi")
    println("DBG fx cizgi nokta=${g.arcN} son=${g.arc[g.arcN * 3 - 3]} ${g.arc[g.arcN * 3 - 2]} ${g.arc[g.arcN * 3 - 1]}")
}

/** Mermi izleri gerçek yüzeye oturuyor mu: ilk haritada her aracın çevresinden ve sokaktan atışlar. Dosya önizlemede çizilir. */
private fun izDump() {
    val w = World(); val c = Context()
    val s = Surfaces(arrayOf("car_sedan", "car_suv", "car_city", "car_van").map { ModelLoader.loadMdl(c, it) }.toTypedArray())
    ModelLoader.loadCity(c, "city") { if (Surfaces.wants(it.flag) && it.index != null) s.city.add(HitMesh.of(it)) }
    val tex = arrayOf("brick_wall_09", "ic_duvar", "painted_concrete_02", "hangar_concrete_floor", "asphalt_02", "cobblestone_square", "worn_planks", "rusty_metal_02", "factory_wall", "concrete_pavers_02")
    val r = java.util.Random(5); val h = RayHit(); val out = java.io.ByteArrayOutputStream(); val n = IntArray(5); val ms = ArrayList<Long>(); val q = FloatArray(Surfaces.QUAD)
    fun shot(ox: Float, oy: Float, oz: Float, tx: Float, ty: Float, tz: Float) {
        var dx = tx - ox; var dy = ty - oy; var dz = tz - oz; val l = kotlin.math.sqrt(dx * dx + dy * dy + dz * dz); dx /= l; dy /= l; dz /= l
        if (!w.raycast(ox, oy, oz, dx, dy, dz, 80f, h)) return
        val b = h.box!!
        val i = Impact(ox + dx * h.t, oy + dy * h.t, oz + dz * h.t, h.nx, h.ny, h.nz, dx, dy, dz, h.t, b.color == 0 && b.mat == Mat.PLAIN, b.mat)
        val t0 = System.nanoTime(); val ok = s.settle(i, w, tex); ms.add(System.nanoTime() - t0)
        if (!ok) { n[4]++; return }
        n[i.kind]++; Surfaces.quad(i, q, 0)
        val bb = java.nio.ByteBuffer.allocate(q.size * 4 + 4).order(java.nio.ByteOrder.LITTLE_ENDIAN); bb.putFloat(i.kind.toFloat()); for (v in q) bb.putFloat(v); out.write(bb.array())
    }
    for (p in w.props) for (k in 0 until 40) { val a = r.nextFloat() * 6.2832f; shot(p.x + kotlin.math.cos(a) * 4.5f, 1.55f, p.z + kotlin.math.sin(a) * 4.5f, p.x + r.nextFloat() * 1.6f - 0.8f, 0.4f + r.nextFloat() * 1.1f, p.z + r.nextFloat() * 1.6f - 0.8f) }
    for (k in 0 until 1500) { val x = 9f + r.nextFloat() * 8f; val z = 3f + r.nextFloat() * 42f; val a = r.nextFloat() * 6.2832f; shot(x, 1.55f, z, x + kotlin.math.cos(a) * 5f, 1.55f + r.nextFloat() * 1.6f - 0.9f, z + kotlin.math.sin(a) * 5f) }
    File("hud/iz.bin").writeBytes(out.toByteArray()); ms.sort()
    println("DBG iz tas=${n[0]} sac=${n[1]} tahta=${n[2]} cam=${n[3]} bosluk=${n[4]} sure ort=%.3f p99=%.3f ms".format(ms.average() / 1e6, ms[ms.size * 99 / 100] / 1e6))
    println(if (n[3] > 10 && n[1] > 50 && n[0] > 300) "DBG iz tamam" else "DBG iz HATA")
}
fun main() { HudSim.run(); izDump(); hizOlc() }
