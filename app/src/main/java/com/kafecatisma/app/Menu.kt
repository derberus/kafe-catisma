package com.kafecatisma.app

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Oyunun yazı tipi (araclar/build_yazi.py): dar ve sert, savaş oyunlarına uygun. Açılamazsa telefonunki kullanılır. */
object Yazi {
    var bold: Typeface = Typeface.DEFAULT_BOLD
        private set
    var thin: Typeface = Typeface.DEFAULT
        private set
    fun load(c: Context): Boolean = try {
        bold = Typeface.createFromAsset(c.assets, "yazi/kalin.ttf")
        thin = Typeface.createFromAsset(c.assets, "yazi/ince.ttf")
        true
    } catch (_: RuntimeException) { false }
}

/**
 * Açılış animasyonu, ana menü, oyun kurma sayfası ve yükleme ekranı. Ölçüler HudView ile aynı: yükseklik 900, genişlik vw.
 * Yazı ve harf resimleri: araclar/build_logo.py; açılışın sesi: araclar/build_intro.py.
 */
class Menu(private val context: Context, private val game: Game, private val prefs: SharedPreferences, private val cv: CareerView) {

    companion object {
        const val HOME = 0
        const val PLAY = 1
        const val GUNS = 2
        const val HELP = 3
        const val EXIT = 4
        const val CAREER = 5
        const val FRIENDS = 6
        const val WEAR = 7
        const val MOVES = 8
        /** Yazının lobide, üst ortadaki küçük hâli. */
        private const val LS = 0.34f
        private const val LY = 14f

        // Açılışın zamanları (saniye); ses dosyasıyla aynı
        private val HIT = floatArrayOf(0.95f, 1.2f, 1.45f, 1.7f, 1.95f)
        private const val BOOM = 2.7f
        /** Harita bu ana kadar yüklenmediyse açılış burada bekler. */
        private const val HOLD = 4.1f
        private const val END = 5f

        // build_logo.py yerleşimi: harflerin logo içindeki yeri
        private const val LW = 1166f
        private const val LH = 418f
        private val LX = floatArrayOf(0f, 236f, 437f, 678f, 904f)
        private const val LTOP = 92f
        private const val RX = 580.5f
        private const val RY = 243f
    }

    /** Açılışın kaçıncı saniyesi; -1: bitti. */
    var introT = 0f
        private set
    var page = HOME
        private set
    var onExit: () -> Unit = {}
    var onSettings: () -> Unit = {}
    /** Açılış sesi başlasın / sussun. */
    var onIntro: (Boolean) -> Unit = {}
    /** Sesin çaldığı saniye (-1: çalmıyor). Animasyon bu saate uyar. */
    var introClock: () -> Float = { -1f }
    private var smoothN = 0
    private var waitT = 0f
    private var soundT = 0f

    private var diff = prefs.getFloat("zorluk", 1f).toInt().coerceIn(0, 2)
    private var pageT = 0f
    private var clock = 0f
    private var last = 0L
    private var started = false

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 3f }
    private val pic = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val font = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Yazi.bold }
    private val thin = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Yazi.thin }
    private val path = Path()
    private val r = RectF()

    private fun open(f: String): Bitmap = context.assets.open(f).use { BitmapFactory.decodeStream(it) }
    private val letters: Array<Bitmap> by lazy { Array(5) { open("logo/${"nexus"[it]}.png") } }
    private val guns: Bitmap by lazy { open("logo/guns.png") }
    private val ring: Bitmap by lazy { open("logo/halka.png") }
    private val logo: Bitmap by lazy { open("logo/logo.png") }
    private val spark: Bitmap by lazy { open("logo/isik.png") }
    private val shade: Bitmap by lazy { open("logo/golge.png") }
    private val maps = arrayOfNulls<Bitmap>(World.COUNT)
    private fun mapPic(i: Int) = maps[i] ?: open("harita/$i.jpg").also { maps[i] = it }
    private val icons = HashMap<Int, Bitmap>()
    private fun icon(i: Int) = icons.getOrPut(i) { open("icons/w$i.png") }

    private var vw = 1600f
    private val home = Array(5) { RectF() }
    private val bFriends = RectF()
    private val bWear = RectF()
    private val bMoves = RectF()
    private val logoX get() = (vw - LW * LS) / 2f
    val lobby = LobbyView(game, prefs) { mapPic(it) }
    private val cards = Array(World.COUNT) { RectF() }
    private val modes = Array(Game.MODES) { RectF() }
    private val big50 = RectF(70f, 612f, 572f, 692f)
    private val teams = Array(4) { RectF() }
    private val diffs = Array(3) { RectF() }
    private val bStart = RectF()
    private val bBack = RectF(60f, 26f, 250f, 92f)
    private val bYes = RectF()
    private val bNo = RectF()

    init {
        // Son seçimler hatırlanır
        game.wantMode = prefs.getFloat("mod", 0f).toInt().coerceIn(0, Game.MODES - 1)
        game.teamSize = prefs.getFloat("takim", game.teamSize.toFloat()).toInt().coerceIn(1, 4)
        game.wantMap = prefs.getFloat("harita", game.wantMap.toFloat()).toInt().coerceIn(0, World.COUNT - 1)
    }

    fun layout(w: Float) {
        vw = w
        cv.layout(w)
        lobby.layout(w)
        // Lobi: seviye sol üstte, ayarlar sağ üstte, başla sol altta, kıyafet ve hareketler sağ altta, asker ortada
        bFriends.set(40f, 180f, 440f, 280f)
        home[0].set(40f, 756f, 560f, 872f)
        home[1].set(40f, 296f, 440f, 374f)
        for (i in 2..4) home[i].set(vw - 130f - (i - 2) * 106f, 30f, vw - 40f - (i - 2) * 106f, 120f)
        bMoves.set(vw - 420f, 636f, vw - 40f, 746f)
        bWear.set(vw - 420f, 762f, vw - 40f, 872f)
        val n = cards.size
        val cw = (vw - 140f - 24f * (n - 1)) / n
        val ch = min(cw / 2.162f, 215f)
        for (i in cards.indices) cards[i].set(70f + i * (cw + 24f), 116f, 70f + i * (cw + 24f) + cw, 116f + ch + 92f)
        val mw = (vw - 140f - 16f * (modes.size - 1)) / modes.size
        for (i in modes.indices) modes[i].set(70f + i * (mw + 16f), 474f, 70f + i * (mw + 16f) + mw, 554f)
        for (i in 0..3) teams[i].set(70f + i * 128f, 612f, 188f + i * 128f, 692f)
        for (i in 0..2) diffs[i].set(640f + i * 195f, 612f, 823f + i * 195f, 692f)
        bStart.set(vw - 420f, 700f, vw - 70f, 812f)
        bYes.set(vw / 2f - 300f, 500f, vw / 2f - 15f, 590f)
        bNo.set(vw / 2f + 15f, 500f, vw / 2f + 300f, 590f)
    }

    private fun go(p: Int) {
        // Çıkış sorusu ana sayfanın üstünde açılır: düğmeler yeniden kaymaz
        if (p != EXIT && page != EXIT) pageT = 0f
        if (page == CAREER || page == WEAR) cv.leave()
        if (page == FRIENDS && p != FRIENDS) lobby.leave()
        page = p
        if (p == FRIENDS) lobby.enter()
        if (p == CAREER || p == WEAR) cv.enter()
        game.menuTurn = 0f
        game.menuMid = p != CAREER && p != WEAR && p != MOVES
    }

    /** Geri tuşu: açık sayfayı kapatır, ana sayfadaysa çıkışı sorar. */
    fun back() {
        if (game.netWait) return
        if (introT >= 0f) skip() else if (page == FRIENDS && game.net.role != Net.OFF) { game.net.leave(); lobby.enter() } else if (page == HOME) go(EXIT) else go(HOME)
    }

    private fun skip() {
        if (game.mapReady && introT < HOLD) { introT = HOLD; started = true; onIntro(false) }
    }

    /** Deneme için: açılışı verilen saniyeye getirir. */
    fun seek(t: Float) { introT = t; started = true; last = 0L }
    /** Deneme için: açılan sayfanın kayma hareketini bitirir. */
    fun settle() { pageT = 5f; last = 0L }

    fun tap(x: Float, y: Float) {
        if (introT >= 0f) { skip(); return }
        if (game.netWait) return
        when (page) {
            HOME -> if (cv.card.contains(x, y)) { game.uiClick(); go(CAREER) } else if (bFriends.contains(x, y)) { game.uiClick(); go(FRIENDS) } else if (bWear.contains(x, y)) { game.uiClick(); go(WEAR) } else if (bMoves.contains(x, y)) { game.uiClick(); go(MOVES) } else if (x in vw / 2f - 170f..vw / 2f + 170f && y in 200f..720f) greet() else for (i in home.indices) if (home[i].contains(x, y)) {
                game.uiClick()
                when (i) {
                    0 -> go(PLAY)
                    1 -> go(GUNS)
                    2 -> onSettings()
                    3 -> go(HELP)
                    else -> go(EXIT)
                }
                return
            }
            EXIT -> {
                if (bYes.contains(x, y)) { game.uiClick(); onExit() }
                if (bNo.contains(x, y)) { game.uiClick(); go(HOME) }
            }
            else -> {
                if (bBack.contains(x, y)) { game.uiClick(); if (page == FRIENDS) back() else go(HOME); return }
                if (page == FRIENDS) lobby.tap(x, y) else if (page == PLAY) tapPlay(x, y) else if (page == CAREER) cv.tapPage(x, y) else if (page == WEAR) cv.tapWear(x, y) else if (page == MOVES) cv.tapMoves(x, y)
            }
        }
    }

    /** Lobideki askere dokununca açık hareketlerinden birini yapar. */
    private fun greet() {
        val l = Career.MOVES.filter { cv.career.open(it) }
        game.showMove(l[(clock * 7f).toInt() % l.size].index)
    }

    /** Parmak kayınca lobideki asker döner. */
    fun drag(dx: Float) { if (introT < 0f && (page == HOME || page == CAREER || page == WEAR || page == MOVES)) game.menuTurn -= dx * 0.008f }

    /** Büyük ada iki üç kişiyle boş kalır: kişi sayısı da yükselir (oyuncu yine değiştirebilir). */
    private fun toSurvive() { game.wantMode = Game.SURVIVE }
    private fun toDrop() {
        if (game.wantMode != Game.DROP && game.teamSize < 3) game.teamSize = 4
        game.wantMode = Game.DROP
    }

    private fun tapPlay(x: Float, y: Float) {
        for (i in cards.indices) if (cards[i].contains(x, y)) {
            game.wantMap = i
            // Karayel Adası yalnız hayatta kalma, Zehirli Ada yalnız paraşüt türünde oynanır, o tür de yalnız orada
            if (i == World.ADA) toDrop() else if (i == World.KARAYEL) toSurvive() else if (game.wantMode == Game.DROP || game.wantMode == Game.SURVIVE) game.wantMode = Game.NORMAL
            // İlk haritada bomba bölgesi yok: seçilirse tür takım savaşına döner
            if (i == World.CARSI && game.wantMode == Game.BOMB) game.wantMode = Game.NORMAL
            chosen()
        }
        for (i in modes.indices) if (modes[i].contains(x, y)) { if (i == Game.DROP) toDrop() else game.wantMode = i; game.wantMap = game.nextMap; chosen() }
        if (game.wantMode != Game.SURVIVE) for (i in 0..3) if (teams[i].contains(x, y)) { game.teamSize = i + 1; chosen() }
        for (i in 0..2) if (diffs[i].contains(x, y)) { diff = i; chosen() }
        if (bStart.contains(x, y)) {
            game.uiClick()
            game.input.commands.add(Input.START_EASY + diff)
            page = HOME
            game.menuMid = true
        }
    }

    private fun chosen() {
        game.uiClick()
        prefs.edit().putFloat("mod", game.wantMode.toFloat()).putFloat("takim", game.teamSize.toFloat()).putFloat("harita", game.wantMap.toFloat()).putFloat("zorluk", diff.toFloat()).apply()
    }

    // ================= Çizim =================

    /** Geçen süre: takılan karede animasyon sıçramaz. */
    private fun tick(): Float {
        val now = System.nanoTime()
        val dt = if (last == 0L) 0f else min(0.05f, (now - last) / 1e9f)
        last = now
        clock += dt
        return dt
    }

    private fun ease(t: Float): Float { val k = 1f - t.coerceIn(0f, 1f); return 1f - k * k * k }

    private fun put(c: Canvas, b: Bitmap, x: Float, y: Float, w: Float, h: Float, a: Float = 1f) {
        if (a <= 0.004f) return
        pic.alpha = (255 * a.coerceIn(0f, 1f)).toInt()
        r.set(x, y, x + w, y + h)
        c.drawBitmap(b, null, r, pic)
    }

    private fun say(c: Canvas, s: String, x: Float, y: Float, size: Float, color: Int = Color.WHITE, align: Paint.Align = Paint.Align.LEFT, bold: Boolean = true) {
        val p = if (bold) font else thin
        p.textSize = size
        p.color = color
        p.textAlign = align
        c.drawText(s, x, y, p)
    }

    /** Uzun yazı verilen genişliğe sığana kadar küçülür. */
    private fun fit(c: Canvas, s: String, x: Float, y: Float, size: Float, w: Float, color: Int, align: Paint.Align = Paint.Align.LEFT, bold: Boolean = false) {
        val p = if (bold) font else thin
        p.textSize = size
        val m = p.measureText(s)
        say(c, s, x, y, if (m > w) size * w / m else size, color, align, bold)
    }

    /** Sağ kenarı eğik kesilmiş düğme. */
    private fun slab(c: Canvas, q: RectF, color: Int, edge: Int = 0, dx: Float = 0f) {
        val k = min(26f, q.height() * 0.3f)
        path.reset()
        path.moveTo(q.left + dx, q.top)
        path.lineTo(q.right + dx, q.top)
        path.lineTo(q.right + dx - k, q.bottom)
        path.lineTo(q.left + dx, q.bottom)
        path.close()
        fill.color = color
        c.drawPath(path, fill)
        if (edge != 0) {
            fill.color = edge
            c.drawRect(q.left + dx, q.top, q.left + dx + 7f, q.bottom, fill)
        }
    }

    private val ORANGE = Color.rgb(255, 132, 24)
    private val DARK = Color.argb(205, 16, 19, 26)
    private val TR = java.util.Locale("tr")
    private val GREY = Color.argb(215, 205, 212, 222)

    fun draw(c: Canvas) {
        val dt = tick()
        if (introT >= 0f) {
            if (!started) {
                // Uygulama açılırken telefon takılır: ekran akmaya başlayınca ses ve görüntü birlikte başlar
                c.drawColor(Color.rgb(7, 8, 11))
                waitT += dt
                smoothN = if (dt in 0.001f..0.034f) smoothN + 1 else 0
                if (smoothN < 8 && waitT < 2.5f) return
                started = true
                soundT = 0f
                onIntro(true)
            }
            val at = introClock()
            if (introT <= 0f && at <= 0f && soundT < 0.8f) {
                // Ses gerçekten çalana kadar ilk karede beklenir
                soundT += dt
                c.drawColor(Color.rgb(7, 8, 11))
                return
            }
            val next = introT + dt
            introT = if (introT < HOLD && next >= HOLD && !game.mapReady) HOLD - 0.001f
                else if (at > 0f && next < HOLD - 0.2f) { if (kotlin.math.abs(at - next) > 0.12f) at else next + (at - next) * 0.15f }
                else next
            if (introT >= END) { introT = -1f; pageT = 5f; game.showMove(0) } else { drawIntro(c, introT); return }
        }
        pageT += dt
        when (page) {
            PLAY -> drawPlay(c)
            GUNS -> drawGuns(c)
            HELP -> drawHelp(c)
            FRIENDS -> { head(c, lobby.title()); lobby.draw(c, clock) }
            CAREER -> { head(c, "KARİYER", vw * 0.6f); cv.drawPage(c) }
            WEAR -> { head(c, "KIYAFETLER", vw * 0.6f); cv.drawWear(c) }
            MOVES -> { head(c, "HAREKETLER", vw * 0.6f); cv.drawMoves(c) }
            else -> { drawHome(c, 1f); if (page == EXIT) drawExit(c) }
        }
    }

    private fun drawHome(c: Canvas, k: Float) {
        put(c, shade, 0f, 0f, min(720f, vw * 0.42f), 900f, k)
        if (introT < 0f) put(c, logo, logoX, LY, LW * LS, (LH + 24f) * LS)
        val names = arrayOf("OYUNA BAŞLA", "SİLAHLAR")
        for (i in 2..4) corner(c, home[i], i, k)
        side(c, bWear, "KIYAFETLER", Career.KITS.first { it.index == cv.career.kit }, Career.KITS, k)
        side(c, bMoves, "HAREKETLER", Career.MOVES[6], Career.MOVES, k)
        if (k >= 0.99f) cv.drawTasks(c, 40f, 392f, 400f)
        for (i in names.indices) {
            // Düğmeler sırayla soldan kayarak gelir
            val a = ease((pageT - i * 0.05f) / 0.3f) * k
            val dx = (a - 1f) * 420f
            val q = home[i]
            if (i == 0) {
                val glow = 0.5f + 0.5f * sin(clock * 2.6f)
                slab(c, q, Color.argb((245 * a).toInt(), 214 + (24 * glow).toInt(), 92 + (22 * glow).toInt(), 12), Color.argb((255 * a).toInt(), 255, 226, 170), dx)
                fit(c, names[i], q.left + dx + 40f, q.centerY() + 17f, 50f, 395f, Color.argb((255 * a).toInt(), 255, 255, 255), bold = true)
                // Oynat üçgeni
                path.reset()
                path.moveTo(q.right + dx - 82f, q.centerY() - 20f)
                path.lineTo(q.right + dx - 48f, q.centerY())
                path.lineTo(q.right + dx - 82f, q.centerY() + 20f)
                path.close()
                fill.color = Color.argb((255 * a).toInt(), 255, 255, 255)
                c.drawPath(path, fill)
            } else {
                slab(c, q, Color.argb((205 * a).toInt(), 16, 19, 26), Color.argb((255 * a).toInt(), 255, 132, 24), dx)
                say(c, names[i], q.left + dx + 40f, q.centerY() + 12f, 34f, Color.argb((240 * a).toInt(), 236, 240, 246))
            }
        }
        // Aynı Wi-Fi'de arkadaşla oyun
        val fa = ease((pageT - 0.1f) / 0.3f) * k
        slab(c, bFriends, Color.argb((240 * fa).toInt(), 28, 98, 168), Color.argb((255 * fa).toInt(), 170, 220, 255), (fa - 1f) * 120f)
        fit(c, "ARKADAŞLA OYNA", bFriends.left + (fa - 1f) * 120f + 32f, bFriends.top + 52f, 36f, bFriends.width() - 74f, Color.argb((255 * fa).toInt(), 255, 255, 255), bold = true)
        fit(c, "Aynı Wi-Fi'de, kodla ya da adla", bFriends.left + (fa - 1f) * 120f + 32f, bFriends.top + 84f, 23f, bFriends.width() - 74f, Color.argb((225 * fa).toInt(), 220, 236, 250))
        cv.drawCard(c, k, clock)
        // Başla düğmesinin üstünde: son seçilen oyun
        val s = World.NAMES[game.nextMap] + "  •  " + Game.MODE_NAMES[game.wantMode] + "  •  " + crowd(game.teamSize)
        val a = (k * 255).toInt()
        r.set(40f, 700f, 560f, 748f)
        fill.color = Color.argb(a * 150 / 255, 10, 12, 18)
        c.drawRect(r.left, r.top, r.right, r.bottom, fill)
        fit(c, s, 60f, 733f, 26f, 480f, Color.argb(a * 230 / 255, 236, 240, 246))
    }

    /** Sağ alttaki resimli düğme; açık olanların sayısı da yazar. */
    private fun side(c: Canvas, q: RectF, s: String, l: Career.Look, all: List<Career.Look>, k: Float) {
        val a = ease((pageT - 0.1f) / 0.3f) * k
        val dx = (1f - a) * 420f
        fill.color = Color.argb((205 * a).toInt(), 16, 19, 26)
        c.drawRect(q.left + dx, q.top, q.right + dx, q.bottom, fill)
        cv.pic(l)?.let { put(c, it, q.left + dx + 6f, q.top + 6f, q.height() - 12f, q.height() - 12f, a) }
        fill.color = Color.argb((255 * a).toInt(), 255, 132, 24)
        c.drawRect(q.right + dx - 7f, q.top, q.right + dx, q.bottom, fill)
        fit(c, s, q.left + dx + 122f, q.top + 52f, 36f, q.width() - 150f, Color.argb((245 * a).toInt(), 240, 243, 248), bold = true)
        fit(c, "${all.count { cv.career.open(it) }} / ${all.size} açık", q.left + dx + 122f, q.top + 86f, 24f, q.width() - 150f, Color.argb((215 * a).toInt(), 205, 212, 222))
    }

    /** Sağ üstteki simgeler: 2 ayarlar, 3 nasıl oynanır, 4 çıkış. */
    private fun corner(c: Canvas, q: RectF, i: Int, k: Float) {
        val a = (255 * ease(pageT / 0.3f) * k).toInt()
        fill.color = Color.argb(a * 205 / 255, 16, 19, 26)
        c.drawRect(q.left, q.top, q.right, q.bottom, fill)
        val x = q.centerX()
        val y = q.centerY()
        val w = Color.argb(a, 240, 243, 248)
        line.color = w
        if (i == 2) {
            fill.color = Color.argb(a, 255, 132, 24)
            c.drawRect(q.left, q.bottom - 6f, q.right, q.bottom, fill)
            line.strokeWidth = 11f
            for (n in 0 until 8) { val t = n * 0.7854f + 0.39f; c.drawLine(x + cos(t) * 20f, y + sin(t) * 20f, x + cos(t) * 30f, y + sin(t) * 30f, line) }
            c.drawCircle(x, y, 17f, line)
        } else if (i == 3) say(c, "?", x, y + 20f, 58f, w, Paint.Align.CENTER)
        else {
            // Kapı ve dışarı ok
            line.strokeWidth = 6f
            path.reset()
            path.moveTo(x + 4f, y - 26f); path.lineTo(x - 24f, y - 26f); path.lineTo(x - 24f, y + 26f); path.lineTo(x + 4f, y + 26f)
            c.drawPath(path, line)
            c.drawLine(x - 8f, y, x + 28f, y, line)
            path.reset()
            path.moveTo(x + 16f, y - 13f); path.lineTo(x + 29f, y); path.lineTo(x + 16f, y + 13f)
            c.drawPath(path, line)
        }
    }

    /** side verilirse sayfa yalnız solu kaplar: sağda duran asker görünür. */
    private fun head(c: Canvas, title: String, side: Float = 0f) {
        if (side > 0f) { fill.color = Color.argb(226, 9, 11, 16); c.drawRect(0f, 0f, side, 900f, fill) } else c.drawColor(Color.argb(216, 9, 11, 16))
        slab(c, bBack, DARK, ORANGE)
        path.reset()
        path.moveTo(104f, 42f); path.lineTo(84f, 59f); path.lineTo(104f, 76f)
        line.color = Color.WHITE
        line.strokeWidth = 5f
        c.drawPath(path, line)
        say(c, "GERİ", 122f, 70f, 30f)
        say(c, title, 290f, 76f, 48f)
        put(c, logo, vw - 60f - LW * 0.19f, 14f, LW * 0.19f, (LH + 24f) * 0.19f)
    }

    private fun choice(c: Canvas, q: RectF, s: String, on: Boolean, size: Float) {
        fill.color = if (on) Color.rgb(222, 100, 14) else DARK
        c.drawRect(q.left, q.top, q.right, q.bottom, fill)
        line.strokeWidth = if (on) 4f else 2f
        line.color = if (on) Color.rgb(255, 214, 150) else Color.argb(90, 255, 255, 255)
        c.drawRect(q.left, q.top, q.right, q.bottom, line)
        fit(c, s, q.centerX(), q.centerY() + size * 0.36f, size, q.width() - 20f, if (on) Color.WHITE else GREY, Paint.Align.CENTER, true)
    }

    /** Takım boyu yazısı; takımsız türlerde sahadaki kişi sayısı. */
    private fun crowd(n: Int) = if (game.wantMode == Game.SURVIVE) "50 kişi" else if (Game.isSolo(game.wantMode)) "${n * 2} kişi" else "${n}v$n"

    private fun drawPlay(c: Canvas) {
        head(c, "OYUN KUR")
        val bomb = game.wantMode == Game.BOMB
        for (i in cards.indices) {
            val q = cards[i]
            val on = game.nextMap == i
            val ph = q.height() - 92f
            put(c, mapPic(i), q.left, q.top, q.width(), ph, if (on) 1f else 0.62f)
            fill.color = if (on) Color.rgb(222, 100, 14) else DARK
            c.drawRect(q.left, q.top + ph, q.right, q.bottom, fill)
            fit(c, World.NAMES[i], q.left + 20f, q.top + ph + 44f, 38f, q.width() - 40f, Color.WHITE, bold = true)
            fit(c, World.NOTES[i], q.left + 20f, q.top + ph + 76f, 23f, q.width() - 40f, Color.argb(225, 255, 255, 255))
            line.strokeWidth = if (on) 6f else 2f
            line.color = if (on) ORANGE else Color.argb(90, 255, 255, 255)
            c.drawRect(q.left, q.top, q.right, q.bottom, line)
            // Köşe etiketi
            val tag = if (i == World.CARSI && bomb) "BOMBA MODU YOK" else if (i == World.ADA) "PARAŞÜT MODU" else if (i == World.KARAYEL) "50 KİŞİ" else World.SIZES[i]
            font.textSize = 22f
            val tw = font.measureText(tag) + 28f
            fill.color = Color.argb(200, 10, 12, 18)
            c.drawRect(q.right - tw - 4f, q.top + 4f, q.right - 4f, q.top + 44f, fill)
            say(c, tag, q.right - tw / 2f - 4f, q.top + 32f, 22f, if (i == World.CARSI && bomb) Color.rgb(255, 150, 120) else Color.WHITE, Paint.Align.CENTER)
        }
        val solo = Game.isSolo(game.wantMode)
        say(c, "OYUN TÜRÜ", 70f, 460f, 24f, GREY)
        say(c, if (solo) "KAÇ KİŞİ" else "TAKIM", 70f, 598f, 24f, GREY)
        say(c, "ZORLUK", 640f, 598f, 24f, GREY)
        for (i in modes.indices) choice(c, modes[i], Game.MODE_NAMES[i].uppercase(TR), game.wantMode == i, 31f)
        if (game.wantMode == Game.SURVIVE) { choice(c, big50, "50 KİŞİ  •  TEK BAŞINA", true, 34f) }
        else for (i in 0..3) choice(c, teams[i], if (solo) "${i * 2 + 2}" else "${i + 1}v${i + 1}", game.teamSize == i + 1, 36f)
        for (i in 0..2) choice(c, diffs[i], arrayOf("KOLAY", "ORTA", "ZOR")[i], diff == i, 32f)
        val note = when (game.wantMode) {
            Game.BOMB -> arrayOf("10 round oynanır: 5'inde sen kurarsın, 5'inde rakip kurar.", "Kuran takım bombayı patlatırsa, savunan takım imha ederse roundu alır.")
            Game.FFA -> arrayOf("Takım yok, herkes birbirine rakip. Ölen birkaç saniye sonra yeniden doğar.", "Bütün silahlar bedava. İlk ${5 + game.teamSize * 5} öldürmeye ulaşan kazanır.")
            Game.PISTOL -> arrayOf("Takım savaşı, ama yalnız tabanca ve bomba var.", "5 roundu ilk alan takım maçı kazanır.")
            Game.DROP -> arrayOf("Uçaktan atla, paraşütle istediğin yere in. Adanın çevresi zehirli gaz!", "Gökten altın silahlı sandık iner. İlk ${Hava.GOAL} öldürme ya da 10 dakikanın lideri kazanır.")
            Game.SURVIVE -> arrayOf("50 kişi uçaktan yalnız kıyafetiyle atlar. Silah, mermi, kask, çanta: hepsi evlerde.", "Alan gittikçe daralır, dışında kalan zehirlenir. Fazla mermiyi çantadan dışarı sürükleyip at. Son kalan kazanır!")
            Game.RACE -> arrayOf("Herkes birbirine rakip. Her öldürmede eline sıradaki silah gelir.", "${Game.LADDER.size} silahın hepsini bitiren kazanır; sonuncusu bıçak!")
            else -> arrayOf("Rakip takımın hepsini vuran roundu alır.", "5 roundu ilk alan takım maçı kazanır.")
        }
        for (k in note.indices) fit(c, note[k], 70f, 760f + k * 40f, 29f, bStart.left - 110f, GREY)
        val glow = 0.5f + 0.5f * sin(clock * 2.6f)
        slab(c, bStart, Color.rgb(36, 132 + (26 * glow).toInt(), 62), Color.rgb(190, 255, 200))
        say(c, "BAŞLAT", bStart.centerX() - 6f, bStart.centerY() + 18f, 52f, Color.WHITE, Paint.Align.CENTER)
    }

    private fun drawGuns(c: Canvas) {
        head(c, "SİLAHLAR")
        // Üç sütun: silahlar ucuzdan pahalıya, bıçak ve bedava tabanca başta; yalnız adalarda bulunanlar sonda
        val list = Weapons.all.sortedBy { if (it.wild) 99999 + it.id else it.price }
        val cw = (vw - 180f) / 3f
        for ((i, w) in list.withIndex()) {
            val x = 70f + (i % 3) * (cw + 20f)
            val y = 130f + (i / 3) * 146f
            val a = ease((pageT - i * 0.03f) / 0.3f)
            r.set(x, y, x + cw, y + 134f)
            slab(c, r, DARK, ORANGE, (a - 1f) * 300f)
            val b = icon(w.id)
            val k = min(132f / b.width, 78f / b.height)
            put(c, b, x + 84f - b.width * k / 2f, y + 67f - b.height * k / 2f, b.width * k, b.height * k)
            say(c, w.name, x + 166f, y + 42f, 32f)
            say(c, if (w.wild) "ADALARDA" else if (w.price == 0) "BEDAVA" else "${w.price} $", x + cw - 26f, y + 40f, 24f, if (w.wild) Color.rgb(255, 190, 110) else Color.rgb(140, 230, 150), Paint.Align.RIGHT)
            fit(c, w.desc, x + 166f, y + 72f, 21f, cw - 194f, GREY)
            val bw = (cw - 190f) / 3f
            for ((q, v) in arrayOf(w.damage * w.pellets / 144f, 0.075f / w.interval, w.range / 120f).withIndex()) {
                say(c, if (q == 0) "HASAR" else if (q == 1) "HIZ" else "MENZİL", x + 166f + q * bw, y + 99f, 17f, GREY)
                bar(c, x + 166f + q * bw, y + 106f, bw - 16f, v.coerceIn(0.04f, 1f))
            }
        }
    }

    private fun bar(c: Canvas, x: Float, y: Float, w: Float, f: Float) {
        fill.color = Color.argb(120, 90, 96, 108)
        c.drawRect(x, y, x + w, y + 16f, fill)
        fill.color = ORANGE
        c.drawRect(x, y, x + w * f * ease(pageT / 0.6f), y + 16f, fill)
    }

    private fun drawHelp(c: Canvas) {
        head(c, "NASIL OYNANIR")
        val t = arrayOf(
            "YÜRÜ" to "Sol alttaki yuvarlağı parmağınla istediğin yöne it",
            "BAK" to "Ekranın sağ yarısında parmağını kaydır",
            "ATEŞ ET" to "Mermi düğmesine bas; basılı tutup kaydırınca nişan da alırsın; köşede sola / sağa EĞİL düğmeleriyle bak",
            "NİŞAN AL" to "Nişan düğmesi yakınlaştırır; büyük haritada mermi düşer: dürbündeki 2, 3, 4 çizgisi 200, 300, 400 metre içindir. Uzakta koşanın biraz önüne sık",
            "SİLAH DEĞİŞTİR" to "Alttaki kutuya dokun; elindeki silaha tekrar dokun: boş el, ateş düğmesi yumruk",
            "BOMBALAR" to "Bomba düğmesine her dokunuş türü değiştirir; ateşe basılı tut, bırak: atılır",
            "SATIN AL" to "Round başında paranla silah al; rakip vurdukça para kazanırsın",
            "BOMBA KURMA" to "A ya da B bölgesine git, KUR düğmesine basılı tut; imha da aynı",
            "ARKADAŞLA" to "Aynı Wi-Fi'de biriniz oda kurar, ötekiler listeden, kodla ya da adla katılır",
            "PARAŞÜT" to "Haritaya dokunup yer işaretle, ATLA, süzül; gazdan kaç, dumanlı sandığı aç; silahlar evlerde, pencere önünde ZIPLA: içeri gir",
            "HAREKETLER" to "Adalarda üstteki gülen yüze dokun: el salla, alkışla, takla at; yürüyünce biter",
            "HAYATTA KALMA" to "50 kişi, eşyasız inilir: eşyalar kendiliğinden toplanır (sınırı AYARLAR'da); pencere önünde ZIPLA: içeri gir; araca yaklaş, BİN"
        )
        for ((i, q) in t.withIndex()) {
            val y = 106f + i * 61.5f
            r.set(70f, y, vw - 70f, y + 56f)
            slab(c, r, DARK, ORANGE, (ease((pageT - i * 0.04f) / 0.3f) - 1f) * 300f)
            say(c, q.first, 104f, y + 38f, 29f, Color.rgb(255, 176, 92))
            fit(c, q.second, 440f, y + 37f, 26f, vw - 560f, Color.rgb(236, 240, 246))
        }
        // Kaynak gösterme koşulu (CC BY 4.0)
        fit(c, "Hareket kayıtları: The 100STYLE Dataset - Ian Mason (CC BY 4.0, uyarlandı)  •  CMU Graphics Lab Motion Capture Database, mocap.cs.cmu.edu  •  Paraşüt sesi: \"tarp flapping\" - Huggy13ear, freesound.org (CC BY 4.0, uyarlandı)", 72f, 876f, 20f, vw - 144f, GREY)
    }

    private fun drawExit(c: Canvas) {
        c.drawColor(Color.argb(170, 6, 8, 12))
        fill.color = Color.argb(245, 20, 24, 32)
        c.drawRect(vw / 2f - 360f, 290f, vw / 2f + 360f, 640f, fill)
        fill.color = ORANGE
        c.drawRect(vw / 2f - 360f, 290f, vw / 2f + 360f, 297f, fill)
        say(c, "Oyundan çıkılsın mı?", vw / 2f, 405f, 46f, Color.WHITE, Paint.Align.CENTER)
        slab(c, bYes, Color.rgb(170, 46, 38))
        say(c, "ÇIK", bYes.centerX() - 8f, bYes.centerY() + 14f, 38f, Color.WHITE, Paint.Align.CENTER)
        slab(c, bNo, Color.rgb(56, 64, 78))
        say(c, "VAZGEÇ", bNo.centerX() - 8f, bNo.centerY() + 14f, 38f, Color.WHITE, Paint.Align.CENTER)
    }

    /** Harita yüklenirken: haritanın resmi, adı ve hareketli çizgi. */
    fun drawLoading(c: Canvas) {
        tick()
        val i = game.nextMap
        val b = mapPic(i)
        val k = max(vw / b.width, 900f / b.height) * 1.02f
        put(c, b, (vw - b.width * k) / 2f, (900f - b.height * k) / 2f, b.width * k, b.height * k)
        fill.color = Color.argb(205, 8, 10, 15)
        c.drawRect(0f, 640f, vw, 900f, fill)
        fill.color = ORANGE
        c.drawRect(0f, 636f, vw, 641f, fill)
        say(c, World.NAMES[i], 70f, 734f, 72f)
        say(c, Game.MODE_NAMES[game.wantMode] + "  •  " + crowd(game.teamSize) + "  •  " + World.NOTES[i], 72f, 784f, 28f, GREY, bold = false)
        say(c, if (game.netWait && game.mapReady && game.loading == 0) "OYUNCULAR BEKLENİYOR" else "HARİTA YÜKLENİYOR", vw - 70f, 784f, 28f, ORANGE, Paint.Align.RIGHT)
        runner(c, 70f, 830f, vw - 140f)
    }

    private fun runner(c: Canvas, x: Float, y: Float, w: Float) {
        fill.color = Color.argb(90, 255, 255, 255)
        c.drawRect(x, y, x + w, y + 8f, fill)
        val f = (clock * 0.7f) % 1.3f - 0.3f
        fill.color = ORANGE
        c.drawRect(x + w * max(0f, f), y, x + w * min(1f, f + 0.3f), y + 8f, fill)
    }

    /**
     * Açılış: nişangâh kayıp kilitlenir, N E X U S harfleri birer atışla çakılır, kurma kolu çekilir,
     * büyük patlamayla GUNS OF oturur; sonra yazı küçülüp menüdeki yerine gider.
     */
    private fun drawIntro(c: Canvas, t: Float) {
        val out = ease((t - HOLD) / (END - HOLD))
        if (out > 0f) drawHome(c, out)
        c.drawColor(Color.argb((255 * (1f - out)).toInt(), 7, 8, 11))
        val s0 = min(1.12f, (vw - 200f) / LW)
        // Yazının ekrandaki yeri: ortadan menüdeki köşeye
        val s = s0 + (LS - s0) * out
        val ox = (vw - LW * s0) / 2f + (logoX - (vw - LW * s0) / 2f) * out
        val oy = 210f + (LY - 210f) * out
        c.save()
        // Atışlarda ekran titrer
        var q = 0f
        for (h in HIT) if (t >= h) q = max(q, 1f - (t - h) / 0.22f)
        if (t >= BOOM) q = max(q, 2.6f * (1f - (t - BOOM) / 0.5f))
        if (q > 0f) c.translate(sin(t * 173f) * 9f * q, cos(t * 211f) * 7f * q)

        embers(c, t, 1f - out)
        // Nişangâh: soldan gelir, hedefi bulur, yerine kilitlenir
        val m = ease((t - 0.15f) / 0.6f)
        if (t > 0.12f) {
            val sway = 1f - m
            val rx = ox + RX * s + (-vw * 0.36f * sway + sin(t * 9f) * 60f * sway)
            val ry = oy + RY * s + cos(t * 7f) * 90f * sway
            val pulse = if (t >= BOOM) 1f + 0.18f * max(0f, 1f - (t - BOOM) / 0.4f) else 1f
            val rs = ring.width * s * (1f + 0.9f * sway) * pulse
            c.save()
            c.translate(rx, ry)
            c.rotate(90f * ease((t - 0.15f) / 0.7f) + if (t in 2.15f..BOOM) 90f * ease((t - 2.15f) / 0.45f) else if (t > BOOM) 90f else 0f)
            put(c, ring, -rs / 2f, -rs / 2f, rs, rs, min(1f, (t - 0.12f) / 0.3f))
            c.restore()
            if (t < HIT[0]) {
                line.strokeWidth = 2f
                line.color = Color.argb((110 * (1f - m * 0.8f)).toInt(), 255, 132, 24)
                c.drawLine(0f, ry, vw, ry, line)
                c.drawLine(rx, 0f, rx, 900f, line)
            }
        }
        for (i in 0..4) {
            val a = t - HIT[i]
            if (a < 0f) continue
            val b = letters[i]
            // Harf büyükten küçüğe çarparak oturur
            val z = 1f + 1.1f * (1f - ease(a / 0.13f))
            val cx = ox + (LX[i] + b.width / 2f) * s
            val cy = oy + (LTOP + b.height / 2f) * s
            put(c, b, cx - b.width * s * z / 2f, cy - b.height * s * z / 2f, b.width * s * z, b.height * s * z, min(1f, a / 0.05f))
            burst(c, cx, cy, a, i, s, 1f)
        }
        val g = t - BOOM
        if (g >= 0f) {
            val z = 1f + 2.4f * (1f - ease(g / 0.16f))
            val cx = ox + (14f + guns.width / 2f) * s
            val cy = oy + (8f + guns.height / 2f) * s
            put(c, guns, cx - guns.width * s * z / 2f, cy - guns.height * s * z / 2f, guns.width * s * z, guns.height * s * z, min(1f, g / 0.06f))
            burst(c, cx, cy, g, 7, s, 1.5f)
            // Patlama halkası ve beyaz parlama
            if (g < 0.7f) {
                val f = g / 0.7f
                line.strokeWidth = 26f * (1f - f) + 1f
                line.color = Color.argb((150 * (1f - f)).toInt(), 255, 170, 80)
                c.drawCircle(ox + RX * s, oy + RY * s, 120f + 1300f * ease(f), line)
            }
            if (g < 0.35f) c.drawColor(Color.argb((215 * (1f - g / 0.35f)).toInt(), 255, 236, 205))
        }
        c.restore()
        if (t < HOLD && t > 3.1f) {
            val a = min(1f, (t - 3.1f) / 0.4f)
            if (game.mapReady) say(c, "Dokun ve başla", vw / 2f, 790f, 30f, Color.argb((190 * a).toInt(), 255, 255, 255), Paint.Align.CENTER, false)
            else {
                say(c, "YÜKLENİYOR", vw / 2f, 780f, 26f, Color.argb((210 * a).toInt(), 255, 190, 120), Paint.Align.CENTER)
                runner(c, vw / 2f - 300f, 810f, 600f)
            }
        }
    }

    private fun rnd(i: Int, k: Int): Float {
        val v = sin((i * 127 + k * 311) * 0.731f + k) * 43758.547f
        return v - kotlin.math.floor(v)
    }

    /** Çarpma kıvılcımları ve namlu parlaması. */
    private fun burst(c: Canvas, x: Float, y: Float, a: Float, seed: Int, s: Float, power: Float) {
        if (a < 0.14f) {
            val f = 1f - a / 0.14f
            val w = 760f * s * power * (0.75f + 0.25f * f)
            put(c, spark, x - w / 2f, y - w / 2f, w, w, f * 1.4f)
        }
        if (a > 0.8f) return
        line.strokeCap = Paint.Cap.ROUND
        for (k in 0 until 22) {
            val life = 0.35f + 0.45f * rnd(seed, k)
            if (a > life) continue
            val an = (rnd(seed + 9, k) * 2f * PI).toFloat()
            val v = (420f + 1100f * rnd(seed + 5, k)) * power
            val f = 1f - a / life
            val d = v * (1f - kotlin.math.exp(-a * 3.2f)) / 3.2f
            val e = v * (1f - kotlin.math.exp(-max(0f, a - 0.03f) * 3.2f)) / 3.2f
            line.strokeWidth = 1.5f + 3.5f * f
            line.color = Color.argb((255 * f).toInt(), 255, 150 + (90 * f).toInt(), 40 + (120 * f).toInt())
            c.drawLine(x + cos(an) * d, y + sin(an) * d + 620f * a * a, x + cos(an) * e, y + sin(an) * e + 620f * max(0f, a - 0.03f) * max(0f, a - 0.03f), line)
        }
        line.strokeCap = Paint.Cap.BUTT
    }

    /** Arkada yavaşça yükselen kor taneleri. */
    private fun embers(c: Canvas, t: Float, k: Float) {
        val a0 = min(1f, t / 1.2f) * k
        for (i in 0 until 46) {
            val sp = 26f + 70f * rnd(i, 3)
            val y = 920f - (rnd(i, 1) * 940f + t * sp) % 940f
            val x = rnd(i, 2) * vw + sin(t * (0.5f + rnd(i, 4)) + i) * 26f
            val f = 0.35f + 0.65f * (0.5f + 0.5f * sin(t * (3f + 5f * rnd(i, 5)) + i * 2f))
            fill.color = Color.argb((200 * a0 * f * (0.3f + 0.7f * y / 900f)).toInt().coerceIn(0, 255), 255, 120 + (70 * f).toInt(), 40)
            c.drawCircle(x, y, 1.6f + 2.6f * rnd(i, 6), fill)
        }
    }
}
