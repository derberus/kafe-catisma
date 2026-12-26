package com.kafecatisma.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Kariyer ekranları: ana menüdeki rütbe kartı, kariyer sayfası ve maç sonu kazancı. Ölçüler HudView ile aynı (yükseklik 900). */
class CareerView(private val context: Context, private val game: Game, val career: Career) {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val pic = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val bold = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Yazi.bold }
    private val thin = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Yazi.thin }
    private val path = Path()
    private val r = RectF()
    private val tiles = HashMap<String, Bitmap>()
    private fun tile(l: Career.Look): Bitmap? = if (l.gun && l.index == 0) null else (if (l.gun) "s" else if (l.move) "h" else "g").plus(l.index).let { n -> tiles.getOrPut(n) { context.assets.open("desen/$n.jpg").use { BitmapFactory.decodeStream(it)!! } } }

    private val ORANGE = Color.rgb(255, 132, 24)
    private val GREY = Color.argb(215, 205, 212, 222)
    private val GREEN = Color.rgb(140, 230, 150)
    private val TR = java.util.Locale("tr")

    private var vw = 1600f
    val card = RectF()
    private val boxes = Array(Career.SKINS.size) { RectF() }
    private val looks = Career.SKINS
    private val wear = Array(Career.KITS.size) { RectF() }
    private val moves = Array(Career.MOVES.size) { RectF() }
    private var pickMove = Career.MOVES[0]
    fun pic(l: Career.Look): Bitmap? = tile(l)
    val bNext = RectF()
    /** Sayfada denenen görünüm (kilitli olan da askerin üstünde görülebilir). */
    private var pickGun = Career.SKINS[0]
    private var pickKit = Career.KITS[0]
    /** Asker sağda durur; sol taraf sayfanın. */
    private val right get() = vw * 0.6f

    fun layout(w: Float) {
        vw = w
        card.set(40f, 30f, 560f, 156f)
        val g5 = min((right - 94f - 4 * 14f) / 5f, 200f)
        for (i in wear.indices) { val x = 70f + (i % 5) * (g5 + 14f); val y = 122f + (i / 5) * (g5 + 48f); wear[i].set(x, y, x + g5, y + g5) }
        for (i in moves.indices) { val x = 70f + (i % 5) * (g5 + 14f); val y = 160f + (i / 5) * (g5 + 80f); moves[i].set(x, y, x + g5, y + g5) }
        val s = (right - 70f - 24f - 9 * 12f) / 10f
        for (i in boxes.indices) { val g = looks[i].gun; val k = if (g) i else i - Career.SKINS.size; val b = min(s, 96f); boxes[i].set(70f + k * (b + 12f), if (g) 530f else 716f, 70f + k * (b + 12f) + b, (if (g) 530f else 716f) + b) }
        bNext.set(vw / 2f - 190f, 780f, vw / 2f + 190f, 866f)
    }

    private fun say(c: Canvas, s: String, x: Float, y: Float, size: Float, color: Int = Color.WHITE, align: Paint.Align = Paint.Align.LEFT, w: Float = 0f, p: Paint = bold) {
        p.textSize = size
        if (w > 0f) { val m = p.measureText(s); if (m > w) p.textSize = size * w / m }
        p.color = color
        p.textAlign = align
        c.drawText(s, x, y, p)
    }

    private fun box(c: Canvas, l: Float, t: Float, rr: Float, b: Float, color: Int) { fill.color = color; c.drawRect(l, t, rr, b, fill) }

    private fun bar(c: Canvas, x: Float, y: Float, w: Float, h: Float, f: Float, color: Int = ORANGE) {
        box(c, x, y, x + w, y + h, Color.argb(150, 90, 96, 108))
        if (f > 0f) box(c, x, y, x + w * f.coerceIn(0f, 1f), y + h, color)
    }

    /** Rütbe işareti: erler ve çavuşlar için kol şeridi, subaylar için yıldız. */
    fun badge(c: Canvas, rank: Int, cx: Float, cy: Float, s: Float) {
        val gold = Color.rgb(255, 200, 84)
        path.reset()
        path.moveTo(cx - s * 0.42f, cy - s * 0.5f); path.lineTo(cx + s * 0.42f, cy - s * 0.5f); path.lineTo(cx + s * 0.42f, cy + s * 0.18f)
        path.lineTo(cx, cy + s * 0.52f); path.lineTo(cx - s * 0.42f, cy + s * 0.18f); path.close()
        fill.color = if (rank >= 8) Color.rgb(122, 34, 26) else if (rank >= 5) Color.rgb(30, 62, 104) else Color.rgb(52, 66, 42)
        c.drawPath(path, fill)
        line.color = gold
        line.strokeWidth = s * 0.035f
        c.drawPath(path, line)
        if (rank < 5) {
            line.strokeWidth = s * 0.075f
            for (k in 0..min(rank, 3)) {
                val y = cy + s * (0.17f - k * 0.14f)
                path.reset()
                path.moveTo(cx - s * 0.25f, y); path.lineTo(cx, y - s * 0.13f); path.lineTo(cx + s * 0.25f, y)
                c.drawPath(path, line)
            }
            if (rank == 4) star(c, cx, cy + s * 0.27f, s * 0.09f, gold)
        } else if (rank == 11) {
            star(c, cx, cy - s * 0.06f, s * 0.33f, gold)
        } else {
            val n = if (rank >= 8) rank - 7 else rank - 4
            for (k in 0 until n) star(c, cx + (if (n == 1) 0f else if (k == 0) 0f else if (k == 1) -s * 0.18f else s * 0.18f), cy + (if (n == 1) -s * 0.05f else if (k == 0) -s * 0.24f else s * 0.06f), s * (if (n == 1) 0.24f else 0.16f), gold)
            if (rank >= 8) { line.strokeWidth = s * 0.05f; c.drawLine(cx - s * 0.2f, cy + s * 0.27f, cx + s * 0.2f, cy + s * 0.27f, line) }
        }
    }

    private fun star(c: Canvas, x: Float, y: Float, s: Float, color: Int) {
        path.reset()
        for (k in 0 until 10) {
            val a = (-PI / 2 + k * PI / 5).toFloat()
            val q = if (k % 2 == 0) s else s * 0.42f
            if (k == 0) path.moveTo(x + cos(a) * q, y + sin(a) * q) else path.lineTo(x + cos(a) * q, y + sin(a) * q)
        }
        path.close()
        fill.color = color
        c.drawPath(path, fill)
    }

    private fun points(xp: Int): String { val l = Career.levelOf(xp); return if (l >= Career.MAX_LEVEL) "$xp puan" else "${xp - Career.start(l)} / ${Career.need(l)}" }

    /** Ana menünün sağ üstündeki kart. */
    fun drawCard(c: Canvas, k: Float, clock: Float) {
        if (k < 0.99f) return
        val l = career.level
        val rank = Career.rankOf(l)
        box(c, card.left, card.top, card.right, card.bottom, Color.argb(215, 16, 19, 26))
        box(c, card.right - 7f, card.top, card.right, card.bottom, ORANGE)
        badge(c, rank, card.left + 66f, card.centerY(), 100f)
        say(c, Career.RANKS[rank].uppercase(TR), card.left + 130f, card.top + 48f, 34f, w = 230f)
        say(c, "SEVİYE $l", card.right - 30f, card.top + 46f, 26f, Color.rgb(255, 176, 92), Paint.Align.RIGHT)
        bar(c, card.left + 130f, card.top + 64f, 360f, 14f, Career.part(career.xp))
        val left = career.tasks().withIndex().count { career.progress(it.index) < it.value.goal }
        if (career.fresh) {
            val g = 0.5f + 0.5f * sin(clock * 4f)
            say(c, "YENİ ÖDÜL!", card.left + 130f, card.bottom - 16f, 24f, Color.argb(150 + (105 * g).toInt(), 140, 240, 150))
        } else say(c, if (left == 0) "Günün görevleri tamam" else "Bugün $left görev var", card.left + 130f, card.bottom - 16f, 23f, GREY, p = thin)
        say(c, "KARİYER  ›", card.right - 30f, card.bottom - 16f, 24f, Color.WHITE, Paint.Align.RIGHT)
    }

    /** Sayfa açılınca: takılı görünümler seçili gelir. */
    fun enter() {
        pickGun = Career.SKINS.first { it.index == career.skin }
        pickKit = Career.KITS.first { it.index == career.kit }
        career.seen()
        try1()
    }

    // ---------------- Kıyafetler ve hareketler sayfaları (lobi) ----------------

    fun tapWear(x: Float, y: Float) {
        for (i in wear.indices) if (wear[i].contains(x, y)) { pickKit = Career.KITS[i]; career.wear(pickKit); try1(); game.uiClick(); return }
    }

    fun drawWear(c: Canvas) {
        for (i in wear.indices) cell(c, Career.KITS[i], wear[i], Career.KITS[i] === pickKit)
        val ok = career.open(pickKit)
        under(c, pickKit.name, if (ok) "Giyildi" else "Seviye ${pickKit.level} olunca açılır", ok)
    }

    fun tapMoves(x: Float, y: Float) {
        for (i in moves.indices) if (moves[i].contains(x, y)) { pickMove = Career.MOVES[i]; game.showMove(i); game.uiClick(); return }
    }

    fun drawMoves(c: Canvas) {
        for (i in moves.indices) cell(c, Career.MOVES[i], moves[i], Career.MOVES[i] === pickMove)
        val y = moves[9].bottom + 96f
        say(c, "Dokun: asker hareketi gösterir.", 70f, y, 27f, Color.WHITE, w = right - 94f, p = thin)
        say(c, "Paraşüt ve Hayatta Kalma'da üstteki gülen yüz düğmesiyle yapılır; yürüyünce biter.", 70f, y + 38f, 27f, GREY, w = right - 94f, p = thin)
        val ok = career.open(pickMove)
        under(c, pickMove.name, if (ok) "Açık" else "Seviye ${pickMove.level} olunca açılır", ok)
    }

    private fun cell(c: Canvas, l: Career.Look, q: RectF, on: Boolean) {
        look(c, l, q, on)
        say(c, l.name, q.centerX(), q.bottom + 32f, 25f, if (on) Color.rgb(255, 190, 110) else Color.WHITE, Paint.Align.CENTER, q.width())
    }

    /** Sağda duran askerin altındaki ad ve durum. */
    private fun under(c: Canvas, name: String, note: String, ok: Boolean) {
        val x = (right + vw) / 2f
        box(c, x - 210f, 780f, x + 210f, 872f, Color.argb(200, 12, 14, 20))
        say(c, name, x, 820f, 38f, Color.WHITE, Paint.Align.CENTER, 390f)
        say(c, note, x, 856f, 26f, if (ok) GREEN else Color.rgb(255, 170, 140), Paint.Align.CENTER, 390f)
    }

    /** Lobideki günlük görevler. */
    fun drawTasks(c: Canvas, x: Float, y: Float, w: Float) {
        box(c, x, y, x + w, y + 226f, Color.argb(175, 12, 14, 20))
        say(c, "GÜNÜN GÖREVLERİ", x + 18f, y + 34f, 23f, ORANGE)
        for ((i, t) in career.tasks().withIndex()) {
            val d = career.progress(i)
            val ok = d >= t.goal
            val ty = y + 50f + i * 58f
            say(c, t.text, x + 18f, ty + 24f, 24f, if (ok) GREEN else Color.WHITE, w = w - 110f, p = thin)
            say(c, if (ok) "TAMAM" else "$d/${t.goal}", x + w - 16f, ty + 24f, 22f, if (ok) GREEN else GREY, Paint.Align.RIGHT)
            bar(c, x + 18f, ty + 34f, w - 34f, 7f, d / t.goal.toFloat(), if (ok) GREEN else ORANGE)
        }
    }

    private fun try1() { game.tryGun = pickGun.index; game.tryKit = pickKit.index }
    fun leave() { game.tryGun = -1; game.tryKit = -1 }

    fun tapPage(x: Float, y: Float) {
        for (i in boxes.indices) if (boxes[i].contains(x, y)) {
            val l = looks[i]
            pickGun = l
            career.wear(l)
            try1()
            game.uiClick()
            return
        }
    }

    fun drawPage(c: Canvas) {
        val w = right - 94f
        val x1 = 70f + w
        val l = career.level
        val rank = Career.rankOf(l)
        badge(c, rank, 124f, 178f, 118f)
        say(c, Career.RANKS[rank].uppercase(TR), 204f, 162f, 44f, w = w * 0.55f)
        say(c, "SEVİYE $l", x1, 162f, 36f, Color.rgb(255, 176, 92), Paint.Align.RIGHT)
        bar(c, 204f, 180f, x1 - 204f, 18f, Career.part(career.xp))
        say(c, points(career.xp), 204f, 228f, 24f, GREY, p = thin)
        val n = career.next
        say(c, if (n == null) "Bütün ödüller açıldı" else "Sıradaki ödül: ${n.name} ${n.kind} (seviye ${n.level})", x1, 228f, 24f, GREY, Paint.Align.RIGHT, x1 - 204f - 180f, thin)

        say(c, "GÜNÜN GÖREVLERİ", 70f, 284f, 24f, ORANGE)
        for ((i, t) in career.tasks().withIndex()) {
            val y = 298f + i * 58f
            val d = career.progress(i)
            val ok = d >= t.goal
            box(c, 70f, y, x1, y + 50f, Color.argb(205, 24, 28, 38))
            box(c, 70f, y, 76f, y + 50f, if (ok) GREEN else ORANGE)
            say(c, t.text, 94f, y + 34f, 27f, if (ok) GREEN else Color.WHITE, w = w * 0.52f)
            bar(c, 70f + w * 0.60f, y + 19f, w * 0.16f, 12f, d / t.goal.toFloat(), if (ok) GREEN else ORANGE)
            say(c, "$d/${t.goal}", 70f + w * 0.82f, y + 34f, 24f, GREY, Paint.Align.CENTER)
            say(c, if (ok) "TAMAM" else "+${t.xp}", x1 - 14f, y + 34f, 25f, if (ok) GREEN else Color.rgb(255, 210, 120), Paint.Align.RIGHT, w * 0.11f)
        }

        row(c, "SİLAH KAPLAMASI", 512f, pickGun, x1)
        for (i in boxes.indices) look(c, looks[i], boxes[i], looks[i] === pickGun)
        val soon = career.coming(10)
        say(c, if (soon.isEmpty()) "BÜTÜN ÖDÜLLER AÇILDI" else "SIRADAKİ ÖDÜLLER", 70f, 698f, 24f, ORANGE)
        for ((i, u) in soon.withIndex()) { val q = boxes[i]; r.set(q.left, 716f, q.right, 716f + q.height()); look(c, u, r, false) }
        val rate = if (career.matches == 0) 0 else career.wins * 100 / career.matches
        say(c, "Maç ${career.matches}   •   Galibiyet ${career.wins} (%$rate)   •   Öldürme ${career.kills}   •   Kafadan ${career.heads}", 70f, 868f, 24f, GREY, w = w, p = thin)
    }

    private fun row(c: Canvas, title: String, y: Float, l: Career.Look, x1: Float) {
        say(c, title, 70f, y, 24f, ORANGE)
        val open = career.open(l)
        say(c, if (open) "${l.name}  •  takılı" else "${l.name}  •  seviye ${l.level} olunca açılır", x1, y, 24f, if (open) GREEN else Color.rgb(255, 170, 140), Paint.Align.RIGHT, (x1 - 70f) * 0.6f)
    }

    private fun look(c: Canvas, l: Career.Look, q: RectF, on: Boolean) {
        val b = tile(l)
        val open = career.open(l)
        if (b == null) {
            box(c, q.left, q.top, q.right, q.bottom, Color.rgb(58, 60, 64))
            box(c, q.left, q.top + q.height() * 0.62f, q.right, q.bottom, Color.rgb(116, 70, 34))
        } else { pic.alpha = if (open) 255 else 190; c.drawBitmap(b, null, q, pic) }
        if (!open) {
            box(c, q.left, q.top, q.right, q.bottom, Color.argb(100, 6, 8, 12))
            // Kilit
            val x = q.centerX(); val y = q.centerY() - q.height() * 0.08f; val s = q.height() * 0.16f
            line.color = Color.WHITE; line.strokeWidth = s * 0.3f
            c.drawRect(x - s * 0.6f, y - s * 1.1f, x + s * 0.6f, y + s * 0.4f, line)
            box(c, x - s, y, x + s, y + s * 1.4f, Color.WHITE)
            say(c, "${l.level}", x, q.bottom - q.height() * 0.08f, q.height() * 0.24f, Color.rgb(255, 210, 120), Paint.Align.CENTER)
        }
        line.strokeWidth = if (on) 6f else 2f
        line.color = if (on) ORANGE else Color.argb(110, 255, 255, 255)
        c.drawRect(q.left, q.top, q.right, q.bottom, line)
        if (career.worn(l)) {
            fill.color = GREEN
            c.drawCircle(q.right - 14f, q.top + 14f, 11f, fill)
            line.color = Color.rgb(16, 50, 24); line.strokeWidth = 3.5f
            path.reset(); path.moveTo(q.right - 20f, q.top + 14f); path.lineTo(q.right - 15f, q.top + 19f); path.lineTo(q.right - 8f, q.top + 9f)
            c.drawPath(path, line)
        }
    }

    // ---------------- Maç sonu ----------------

    private var gainOf: Career.Gain? = null
    private var t0 = 0L
    /** Deneme için: sayaç hareketini bitirir. */
    var skipAnim = false

    /** Maçın kazancı: satırlar sırayla gelir, çizgi dolar, seviye atlanınca ödül görünür. */
    fun drawGain(c: Canvas, g: Career.Gain, title: String, titleColor: Int) {
        if (gainOf !== g) { gainOf = g; t0 = System.nanoTime() }
        val t = if (skipAnim) 99f else (System.nanoTime() - t0) / 1e9f
        c.drawColor(Color.argb(224, 9, 11, 16))
        say(c, title, vw / 2f, 100f, 60f, titleColor, Paint.Align.CENTER, vw - 160f)
        val lx = vw / 2f - 640f
        val lw = 560f
        val n = g.lines.size
        val step = min(50f, 470f / max(1, n))
        for ((i, q) in g.lines.withIndex()) {
            val a = ((t - 0.15f - i * 0.12f) / 0.2f).coerceIn(0f, 1f)
            if (a <= 0f) continue
            val y = 168f + i * step
            box(c, lx, y, lx + lw, y + step - 6f, Color.argb((205 * a).toInt(), 24, 28, 38))
            val task = q.first.startsWith("Görev")
            say(c, q.first, lx + 18f, y + step * 0.62f, step * 0.52f, if (task) Color.argb((255 * a).toInt(), 140, 230, 150) else Color.argb((255 * a).toInt(), 236, 240, 246), w = lw - 140f)
            say(c, (if (q.second > 0) "+" else "") + q.second, lx + lw - 18f, y + step * 0.62f, step * 0.54f, Color.argb((255 * a).toInt(), 255, 210, 120), Paint.Align.RIGHT)
        }
        val from = 0.4f + n * 0.12f
        val k = ((t - from) / 1.4f).coerceIn(0f, 1f).let { 1f - (1f - it) * (1f - it) }
        val now = g.fromXp + ((g.toXp - g.fromXp) * k).toInt()
        val ly = 168f + max(1, n) * step + 40f
        say(c, "TOPLAM", lx + 18f, ly, 34f)
        say(c, "+${(g.total * k).toInt()} PUAN", lx + lw - 18f, ly, 40f, ORANGE, Paint.Align.RIGHT)

        // Sağda rütbe ve çizgi
        val rx = vw / 2f + 40f
        val rw = 600f
        val l = Career.levelOf(now)
        val rank = Career.rankOf(l)
        badge(c, rank, rx + 90f, 260f, 170f)
        say(c, Career.RANKS[rank].uppercase(TR), rx + 200f, 236f, 46f, w = rw - 200f)
        say(c, "SEVİYE $l", rx + 200f, 288f, 38f, Color.rgb(255, 176, 92))
        bar(c, rx, 372f, rw, 24f, Career.part(now))
        say(c, points(now), rx, 428f, 26f, GREY, p = thin)
        if (l > g.fromLevel) {
            val f = 0.5f + 0.5f * sin(t * 5f)
            say(c, "SEVİYE ATLADIN!", rx + rw, 428f, 32f, Color.rgb(140, 200 + (55 * f).toInt(), 150), Paint.Align.RIGHT)
        }
        if (k >= 1f && g.unlocked.isNotEmpty()) {
            say(c, "YENİ ÖDÜL", rx, 492f, 26f, ORANGE)
            for ((i, u) in g.unlocked.take(4).withIndex()) {
                r.set(rx + i * 150f, 508f, rx + i * 150f + 130f, 638f)
                look(c, u, r, true)
                say(c, u.name, r.centerX(), 672f, 24f, align = Paint.Align.CENTER, w = 140f)
                say(c, u.kind, r.centerX(), 700f, 21f, GREY, Paint.Align.CENTER, p = thin)
            }
            say(c, "Lobide KIYAFETLER, HAREKETLER ve KARİYER sayfalarında", rx, 742f, 24f, GREY, w = rw, p = thin)
        } else if (k >= 1f) career.next?.let { u ->
            say(c, "SIRADAKİ ÖDÜL", rx, 492f, 26f, ORANGE)
            r.set(rx, 508f, rx + 130f, 638f)
            look(c, u, r, false)
            say(c, u.name, rx + 154f, 566f, 34f, w = rw - 160f)
            say(c, (if (u.gun) "Silah kaplaması" else if (u.move) "Hareket" else "Kıyafet") + "  •  seviye ${u.level}", rx + 154f, 606f, 26f, GREY, w = rw - 160f, p = thin)
        }
        box(c, bNext.left, bNext.top, bNext.right, bNext.bottom, Color.rgb(36, 140, 62))
        say(c, "DEVAM", bNext.centerX(), bNext.centerY() + 15f, 42f, align = Paint.Align.CENTER)
    }
}
