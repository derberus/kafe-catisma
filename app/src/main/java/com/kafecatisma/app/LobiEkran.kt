package com.kafecatisma.app

import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Arkadaşla oyna: ad, oda kurma, yakındaki odalar ve lobi. Ölçüler HudView ile aynı (yükseklik 900). */
class LobbyView(private val game: Game, private val prefs: SharedPreferences, private val mapPic: (Int) -> Bitmap) {
    private val net = game.net
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val pic = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val bold = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Yazi.bold }
    private val thin = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Yazi.thin }

    private val ORANGE = Color.rgb(255, 132, 24)
    private val DARK = Color.argb(205, 16, 19, 26)
    private val GREY = Color.argb(215, 205, 212, 222)
    private val BLUE = Color.rgb(70, 150, 235)
    private val RED = Color.rgb(225, 80, 66)
    private val TR = java.util.Locale("tr")

    /** Telefonun yazı kutusunu açar: başlık, içindeki yazı, bitince çağrılacak. */
    var onAsk: (String, String, (String) -> Unit) -> Unit = { _, _, _ -> }

    private var vw = 1600f
    private val bName = RectF()
    private val bHost = RectF()
    private val bCode = RectF()
    private val rows = Array(5) { RectF() }
    private var rooms: List<Room> = emptyList()
    // Hayatta kalma türü ve haritası (listelerin sonuncuları) 50 kişiliktir: Wi-Fi odasında yoktur
    private val cards = Array(World.KARAYEL) { RectF() }
    private val modes = Array(Game.SURVIVE) { RectF() }
    private val sizes = Array(4) { RectF() }
    private val diffs = Array(3) { RectF() }
    private val seats = Array(Net.MAX) { RectF() }
    private val kicks = Array(Net.MAX) { RectF() }
    private val bStart = RectF()

    init {
        val s = prefs.getString("ad", "") ?: ""
        net.name = if (s.isEmpty()) "Oyuncu " + (100 + kotlin.random.Random.nextInt(900)) else Net.clean(s)
        if (s.isEmpty()) prefs.edit().putString("ad", net.name).apply()
    }

    fun layout(w: Float) {
        vw = w
        val lw = min(620f, vw * 0.36f)
        bName.set(70f, 130f, 70f + lw, 226f)
        bHost.set(70f, 256f, 70f + lw, 382f)
        bCode.set(70f, 408f, 70f + lw, 504f)
        for (i in rows.indices) rows[i].set(110f + lw, 176f + i * 116f, vw - 70f, 280f + i * 116f)
        // Lobi: solda seçimler, sağda oyuncular
        val r = vw * 0.6f
        val cw = (r - 70f - 14f * 4) / 5f
        for (i in cards.indices) cards[i].set(70f + i * (cw + 14f), 116f, 70f + i * (cw + 14f) + cw, 296f)
        val mw = (r - 70f - 14f * 2) / 3f
        for (i in modes.indices) modes[i].set(70f + (i % 3) * (mw + 14f), 356f + (i / 3) * 82f, 70f + (i % 3) * (mw + 14f) + mw, 426f + (i / 3) * 82f)
        for (i in 0..3) sizes[i].set(70f + i * 114f, 576f, 174f + i * 114f, 646f)
        val dx = 70f + 4 * 114f + 30f
        val dw = (r - dx - 24f) / 3f
        for (i in 0..2) diffs[i].set(dx + i * (dw + 12f), 576f, dx + i * (dw + 12f) + dw, 646f)
        for (i in seats.indices) { seats[i].set(r + 40f, 158f + i * 68f, vw - 70f, 218f + i * 68f); kicks[i].set(vw - 136f, 158f + i * 68f, vw - 70f, 218f + i * 68f) }
        bStart.set(vw - 420f, 752f, vw - 70f, 852f)
    }

    fun enter() { net.error = ""; net.search() }
    fun leave() { net.leave() }

    private fun click() = game.uiClick()

    fun tap(x: Float, y: Float) {
        val b = net.lobby
        if (net.role == Net.OFF || b == null) { tapFind(x, y); return }
        if (net.role == Net.HOST) {
            for (i in cards.indices) if (cards[i].contains(x, y)) pickMap(b, i)
            for (i in modes.indices) if (modes[i].contains(x, y)) pickMode(b, i)
            for (i in 0..3) if (sizes[i].contains(x, y)) { click(); net.choose(b.map, b.mode, i + 1, b.diff) }
            for (i in 0..2) if (diffs[i].contains(x, y)) { click(); net.choose(b.map, b.mode, b.size, i) }
            if (bStart.contains(x, y) && b.problem().isEmpty()) { click(); net.start() }
        }
        for ((i, s) in b.seats.withIndex()) {
            if (net.role == Net.HOST && s.owner > 0 && kicks[i].contains(x, y)) { click(); net.kick(s.owner); return }
            if (seats[i].contains(x, y) && !b.solo && (net.role == Net.HOST || s.owner == net.myId)) { click(); net.swapTeam(s.owner); return }
        }
    }

    private fun tapFind(x: Float, y: Float) {
        if (bName.contains(x, y)) {
            click()
            onAsk("Adın (arkadaşların bunu görür)", net.name) { t -> net.name = Net.clean(t); prefs.edit().putString("ad", net.name).apply() }
        }
        if (bHost.contains(x, y)) {
            click()
            val m = game.wantMode
            net.host(game.nextMap, m, max(1, game.teamSize), 1)
        }
        if (bCode.contains(x, y)) { click(); onAsk("Oda kodu ya da odayı kuranın adı", "") { t -> net.joinBy(t) } }
        for ((i, r) in rooms.withIndex()) if (i < rows.size && rows[i].contains(x, y) && !r.playing && !net.joining) { click(); net.join(r) }
    }

    /** Zehirli Ada yalnız paraşütle, bomba modu yalnız büyük haritada oynanır. */
    private fun pickMap(b: Lobby, i: Int) {
        click()
        val m = if (i == World.ADA) Game.DROP else if (b.mode == Game.DROP || i == World.CARSI && b.mode == Game.BOMB) Game.NORMAL else b.mode
        net.choose(i, m, if (m == Game.DROP && b.mode != Game.DROP) 4 else b.size, b.diff)
    }

    private fun pickMode(b: Lobby, m: Int) {
        click()
        val map = if (m == Game.DROP) World.ADA else if (b.map == World.ADA || m == Game.BOMB && b.map == World.CARSI) World.MEYDAN else b.map
        net.choose(map, m, if (m == Game.DROP && b.mode != Game.DROP) 4 else b.size, b.diff)
    }

    // ================= Çizim =================

    private fun say(c: Canvas, s: String, x: Float, y: Float, size: Float, color: Int = Color.WHITE, align: Paint.Align = Paint.Align.LEFT, w: Float = 0f, p: Paint = bold) {
        p.textSize = size
        if (w > 0f) { val m = p.measureText(s); if (m > w) p.textSize = size * w / m }
        p.color = color
        p.textAlign = align
        c.drawText(s, x, y, p)
    }

    private fun box(c: Canvas, q: RectF, color: Int, edge: Int = 0) {
        fill.color = color
        c.drawRect(q.left, q.top, q.right, q.bottom, fill)
        if (edge != 0) { fill.color = edge; c.drawRect(q.left, q.top, q.left + 7f, q.bottom, fill) }
    }

    private fun choice(c: Canvas, q: RectF, s: String, on: Boolean, size: Float) {
        box(c, q, if (on) Color.rgb(222, 100, 14) else DARK)
        line.strokeWidth = if (on) 4f else 2f
        line.color = if (on) Color.rgb(255, 214, 150) else Color.argb(90, 255, 255, 255)
        c.drawRect(q.left, q.top, q.right, q.bottom, line)
        say(c, s, q.centerX(), q.centerY() + size * 0.36f, size, if (on) Color.WHITE else GREY, Paint.Align.CENTER, q.width() - 18f)
    }

    fun title() = if (net.role == Net.OFF) "ARKADAŞLA OYNA" else "LOBİ"

    fun draw(c: Canvas, clock: Float) {
        val b = net.lobby
        if (net.role == Net.OFF || b == null) drawFind(c, clock) else drawLobby(c, b, clock)
    }

    private fun drawFind(c: Canvas, clock: Float) {
        if (!net.searching && net.role == Net.OFF) net.search()
        box(c, bName, DARK, BLUE)
        say(c, "ADIN", bName.left + 30f, bName.top + 34f, 21f, GREY)
        say(c, net.name, bName.left + 30f, bName.top + 76f, 38f, w = bName.width() - 210f)
        say(c, "DEĞİŞTİR", bName.right - 24f, bName.centerY() + 9f, 24f, ORANGE, Paint.Align.RIGHT)
        box(c, bHost, Color.rgb(36, 140, 62), Color.rgb(190, 255, 200))
        say(c, "ODA KUR", bHost.left + 30f, bHost.top + 62f, 46f)
        say(c, "Haritayı, türü ve kişi sayısını sen seçersin", bHost.left + 30f, bHost.top + 100f, 24f, Color.argb(235, 230, 255, 235), w = bHost.width() - 60f, p = thin)
        box(c, bCode, Color.rgb(206, 92, 14), Color.rgb(255, 226, 170))
        say(c, "KODLA YA DA ADLA KATIL", bCode.left + 30f, bCode.centerY() + 12f, 34f, w = bCode.width() - 60f)
        val tips = arrayOf("Herkes aynı Wi-Fi'ye bağlı olmalı.", "Wi-Fi yoksa biriniz telefonundan internet", "paylaşımını açsın, ötekiler ona bağlansın.", "İnternet harcamaz.")
        for ((i, t) in tips.withIndex()) say(c, t, 74f, 562f + i * 36f, 26f, GREY, w = bCode.width(), p = thin)

        val x = rows[0].left
        rooms = net.found.values.sortedBy { it.code }.take(rows.size)
        say(c, "YAKINDAKİ ODALAR", x, 152f, 26f, GREY)
        if (rooms.isEmpty()) {
            box(c, rows[0], DARK)
            say(c, "Aranıyor" + ".".repeat(1 + (clock * 2f).toInt() % 3), x + 30f, rows[0].centerY() + 11f, 32f, GREY)
        }
        for ((i, r) in rooms.withIndex()) {
            val q = rows[i]
            box(c, q, DARK, if (r.playing) Color.rgb(130, 136, 146) else ORANGE)
            say(c, r.name, q.left + 30f, q.top + 46f, 38f, w = q.width() - 330f)
            say(c, World.NAMES[r.map] + "  •  " + Game.MODE_NAMES[r.mode] + "  •  " + r.count + " / " + Net.MAX + " kişi", q.left + 30f, q.top + 84f, 25f, GREY, w = q.width() - 330f, p = thin)
            say(c, if (r.playing) "MAÇTA" else "KATIL", q.right - 30f, q.centerY() + 14f, 38f, if (r.playing) GREY else Color.rgb(140, 230, 150), Paint.Align.RIGHT)
        }
        val s = if (net.joining) "Odaya giriliyor..." else net.error
        if (s.isNotEmpty()) say(c, s, x, 850f, 30f, if (net.joining) Color.WHITE else Color.rgb(255, 170, 140), w = vw - 70f - x)
    }

    private fun drawLobby(c: Canvas, b: Lobby, clock: Float) {
        val host = net.role == Net.HOST
        val r = vw * 0.6f
        for (i in cards.indices) {
            val q = cards[i]
            val on = b.map == i
            pic.alpha = if (on) 255 else 130
            c.drawBitmap(mapPic(i), null, RectF(q.left, q.top, q.right, q.bottom - 50f), pic)
            box(c, RectF(q.left, q.bottom - 50f, q.right, q.bottom), if (on) Color.rgb(222, 100, 14) else DARK)
            say(c, World.NAMES[i], q.centerX(), q.bottom - 16f, 26f, if (on) Color.WHITE else GREY, Paint.Align.CENTER, q.width() - 14f)
            line.strokeWidth = if (on) 5f else 2f
            line.color = if (on) ORANGE else Color.argb(90, 255, 255, 255)
            c.drawRect(q.left, q.top, q.right, q.bottom, line)
        }
        say(c, "OYUN TÜRÜ", 70f, 342f, 23f, GREY)
        for (i in modes.indices) choice(c, modes[i], Game.MODE_NAMES[i].uppercase(TR), b.mode == i, 29f)
        say(c, if (b.solo) "KAÇ KİŞİ" else "TAKIM", 70f, 562f, 23f, GREY)
        for (i in 0..3) choice(c, sizes[i], if (b.solo) "${i * 2 + 2}" else "${i + 1}v${i + 1}", b.size == i + 1, 32f)
        say(c, "BOT ZORLUĞU", diffs[0].left, 562f, 23f, GREY)
        for (i in 0..2) choice(c, diffs[i], arrayOf("KOLAY", "ORTA", "ZOR")[i], b.diff == i, 28f)
        val free = b.size * 2 - b.seats.size
        say(c, if (free > 0) "Boş kalan $free yere bot girer." else "Herkes gerçek oyuncu, bot yok.", 70f, 696f, 27f, GREY, p = thin)
        say(c, if (!b.solo) "Bir oyuncuya dokununca takımı değişir." else "Bu türde takım yok, herkes birbirine rakip.", 70f, 732f, 27f, GREY, p = thin)

        // Oda kodu: arkadaş listede göremezse bunu yazar
        if (host) {
            say(c, "ODA KODU", 70f, 802f, 25f, GREY)
            say(c, net.code.ifEmpty { "Wi-Fi kapalı" }, 70f, 860f, 58f, Color.rgb(255, 200, 84))
            say(c, "Arkadaşın “Arkadaşla oyna” sayfasında", 330f, 818f, 25f, GREY, w = r - 340f, p = thin)
            say(c, "odanı görür; göremezse bu kodu yazar.", 330f, 852f, 25f, GREY, w = r - 340f, p = thin)
        }
        val x = r + 40f
        say(c, "OYUNCULAR  ${b.seats.size} / ${b.size * 2}", x, 142f, 25f, GREY)
        for (i in seats.indices) {
            val q = seats[i]
            val s = b.seats.getOrNull(i)
            if (s == null) { if (i < b.size * 2) { box(c, q, Color.argb(90, 16, 19, 26)); say(c, "bot", q.left + 30f, q.centerY() + 9f, 25f, Color.argb(120, 205, 212, 222), p = thin) }; continue }
            val col = if (b.solo) ORANGE else if (s.team == 0) BLUE else RED
            box(c, q, if (s.owner == net.myId) Color.argb(235, 44, 52, 66) else DARK, col)
            say(c, s.name, q.left + 30f, q.centerY() + 11f, 32f, w = q.width() - 300f)
            val kick = host && s.owner > 0
            val tag = (if (s.owner == 0) "KURAN" else "") + (if (b.solo) "" else (if (s.owner == 0) "  •  " else "") + "${s.team + 1}. TAKIM")
            say(c, tag, q.right - (if (kick) 84f else 20f), q.centerY() + 8f, 23f, if (b.solo) GREY else col, Paint.Align.RIGHT)
            if (kick) {
                val k = kicks[i]
                line.strokeWidth = 5f
                line.color = Color.rgb(255, 150, 130)
                c.drawLine(k.centerX() - 10f, k.centerY() - 10f, k.centerX() + 10f, k.centerY() + 10f, line)
                c.drawLine(k.centerX() + 10f, k.centerY() - 10f, k.centerX() - 10f, k.centerY() + 10f, line)
            }
        }
        val no = b.problem()
        if (host) {
            val on = no.isEmpty()
            val glow = 0.5f + 0.5f * sin(clock * 2.6f)
            box(c, bStart, if (on) Color.rgb(36, 132 + (26 * glow).toInt(), 62) else Color.argb(200, 60, 66, 76), if (on) Color.rgb(190, 255, 200) else 0)
            say(c, "BAŞLAT", bStart.centerX(), bStart.centerY() + 18f, 50f, if (on) Color.WHITE else GREY, Paint.Align.CENTER)
            if (!on) say(c, no, vw - 70f, 736f, 25f, Color.rgb(255, 200, 140), Paint.Align.RIGHT, vw - 70f - x, thin)
        } else say(c, "Odayı kuran başlatınca maç açılır", vw - 70f, 812f, 30f, Color.rgb(255, 200, 140), Paint.Align.RIGHT, vw - 70f - x)
    }
}
