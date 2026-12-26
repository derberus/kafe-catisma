package com.kafecatisma.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Hayatta kalma türünün ekranı: kare harita, kalan kişi ve alan süresi, yerdeki eşyaların listesi,
 * sağda açılan çanta (dürbünler sürüklenerek takılır) ve araç göstergesi. Ölçüler HudView ile aynıdır.
 */
class HayattaEkran(context: Context, private val game: Game, private val gunPic: (Weapon) -> Bitmap, private val bagPic: (String) -> Bitmap, private val heal: (Int) -> Unit) {
    private val files = context.assets
    private val input = game.input
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val pics = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val font = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Yazi.bold; setShadowLayer(3f, 0f, 1f, Color.BLACK) }
    private val thin = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Yazi.thin; setShadowLayer(3f, 0f, 1f, Color.BLACK) }
    private val path = Path()
    private val box = RectF()
    private val TR = java.util.Locale("tr")

    private fun say(c: Canvas, s: String, x: Float, y: Float, size: Float, col: Int = Color.WHITE, at: Paint.Align = Paint.Align.LEFT, bold: Boolean = true, w: Float = 0f) {
        val p = if (bold) font else thin
        p.textSize = size
        p.color = col
        p.textAlign = at
        if (w > 0f) { val q = p.measureText(s); if (q > w) p.textSize = size * w / q }
        c.drawText(s, x, y, p)
    }

    private fun pic(c: Canvas, b: Bitmap, x: Float, y: Float, w: Float, h: Float, alpha: Int = 255) {
        val f = min(w / b.width, h / b.height)
        box.set(x - b.width * f / 2f, y - b.height * f / 2f, x + b.width * f / 2f, y + b.height * f / 2f)
        pics.alpha = alpha
        c.drawBitmap(b, null, box, pics)
        pics.alpha = 255
    }

    /** Malzemenin çanta resmi (Hayatta'daki numarasıyla). */
    fun itemPic(k: Int): Bitmap = bagPic(when {
        Hayatta.isNade(k) -> arrayOf("el", "sis", "flas")[k - Hayatta.NADE]
        Hayatta.isAmmo(k) -> "mermi${k - Hayatta.AMMO}"
        k >= Hava.OPTIC -> "durbun${k - Hava.OPTIC}"
        k >= Hava.GEAR -> (if (Hava.bagKind(k)) "canta" else if (Hava.helmetKind(k)) "kask" else "yelek") + Hava.gearLevel(k)
        else -> "ilac$k"
    })

    // ================= Üst kutu: kalan kişi, alanın süresi, öldürme =================

    fun drawTop(c: Canvas, vw: Float) {
        val z = game.zone
        val m = vw / 2f
        fill.color = Color.argb(150, 0, 0, 0)
        c.drawRoundRect(m - 250f, 12f, m + 250f, 110f, 16f, 16f, fill)
        say(c, game.fighters.count { it.alive }.toString(), m - 185f, 62f, 46f, at = Paint.Align.CENTER)
        say(c, "KALAN", m - 185f, 96f, 22f, Color.rgb(170, 215, 255), Paint.Align.CENTER, false)
        say(c, game.player.kills.toString(), m + 185f, 62f, 46f, at = Paint.Align.CENTER)
        say(c, "ÖLDÜRME", m + 185f, 96f, 22f, Color.rgb(255, 190, 150), Paint.Align.CENTER, false)
        if (!z.live || game.phase != Game.LIVE) { say(c, "HAYATTA KALMA", m, 68f, 25f, Color.WHITE, Paint.Align.CENTER, w = 236f); return }
        val hot = z.closing
        val s = max(0, ceil(z.t).toInt())
        val warn = hot && System.nanoTime() / 300000000L % 2L == 0L
        say(c, if (z.done) "SON ALAN" else "%d:%02d".format(s / 60, s % 60), m, 58f, if (z.done) 30f else 42f, if (hot) (if (warn) Color.rgb(255, 120, 90) else Color.rgb(255, 180, 120)) else Color.WHITE, Paint.Align.CENTER)
        say(c, if (z.done) "alan kapandı" else if (hot) "ALAN DARALIYOR" else "alan küçülecek", m, 94f, 21f, if (hot) Color.rgb(255, 180, 120) else Color.argb(220, 255, 255, 255), Paint.Align.CENTER, false)
        // Oyuncu bir sonraki alanın dışındaysa ne kadar uzakta olduğu
        val p = game.player
        val far = hypot(p.x - z.nx, p.z - z.nz) - z.nr
        if (far > 1f && !z.done && p.alive) {
            fill.color = Color.argb(150, 0, 0, 0)
            c.drawRoundRect(m - 170f, 114f, m + 170f, 148f, 10f, 10f, fill)
            say(c, "Güvenli alana ${far.toInt()} m", m, 139f, 23f, Color.rgb(255, 215, 120), Paint.Align.CENTER, false)
        }
    }

    // ================= Kare harita =================

    val mini = RectF(20f, 95f, 310f, 385f)
    private val isle: Bitmap by lazy { files.open("harita/karayel_ust.jpg").use { BitmapFactory.decodeStream(it)!! } }
    private val sea by lazy { isle.getPixel(6, 6) }
    private var span = 1280f
    val PLACES = arrayOf("KASABA" to floatArrayOf(640f, 626f), "FABRİKA" to floatArrayOf(546f, 1138f), "LİMAN" to floatArrayOf(1200f, 316f), "KIŞLA" to floatArrayOf(150f, 500f), "ÇİFTLİK" to floatArrayOf(92f, 900f), "VERİCİ" to floatArrayOf(384f, 112f), "HARABE" to floatArrayOf(400f, 1112f), "ŞEHİR" to floatArrayOf(930f, 214f), "TAPINAK" to floatArrayOf(772f, 1112f), "KARKÖY" to floatArrayOf(222f, 196f), "BUZ GÖLÜ" to floatArrayOf(470f, 398f), "BUZLU KAYALIK" to floatArrayOf(470f, 316f), "KUZEY ŞELALESİ" to floatArrayOf(748f, 160f), "BÜYÜK ŞELALE" to floatArrayOf(440f, 812f), "SIĞ GÖL" to floatArrayOf(344f, 892f), "ORMAN KÖYÜ" to floatArrayOf(340f, 1084f), "ÇÖL KASABASI" to floatArrayOf(920f, 980f), "HAVA ÜSSÜ" to floatArrayOf(1050f, 1150f), "PETROL SAHASI" to floatArrayOf(1180f, 830f), "KARAKOL" to floatArrayOf(1190f, 1054f), "AMBARLAR" to floatArrayOf(520f, 694f), "SAHİL KÖYÜ" to floatArrayOf(1150f, 500f), "DEPOLAR" to floatArrayOf(540f, 130f))

    /** Haritanın kendisi, alan daireleri, uçak, sandık, araçlar ve oyuncu; (ox, oy) dünyanın sol üst köşesi, k metre başına birim. */
    fun drawMap(c: Canvas, area: RectF, ox: Float, oy: Float, k: Float, big: Boolean) {
        val w = game.world
        val p = game.player
        c.save()
        c.clipRect(area)
        c.drawColor(sea)
        box.set(ox, oy, ox + w.W * k, oy + w.D * k)
        c.drawBitmap(isle, null, box, pics)
        val z = game.zone
        // Zehirli bölge
        path.reset()
        path.fillType = Path.FillType.EVEN_ODD
        path.addRect(area.left, area.top, area.right, area.bottom, Path.Direction.CW)
        if (z.r > 0.1f) path.addCircle(ox + z.x * k, oy + z.z * k, z.r * k, Path.Direction.CW)
        fill.color = Color.argb(86, 150, 210, 30)
        c.drawPath(path, fill)
        path.fillType = Path.FillType.WINDING
        if (z.r > 0.1f) {
            line.color = Color.rgb(190, 245, 70)
            line.strokeWidth = if (big) 4f else 3f
            c.drawCircle(ox + z.x * k, oy + z.z * k, z.r * k, line)
        }
        if (z.live && !z.done && z.nr > 0.1f) {
            line.color = Color.WHITE
            line.strokeWidth = if (big) 3.5f else 2.5f
            c.drawCircle(ox + z.nx * k, oy + z.nz * k, z.nr * k, line)
            // Dışarıdaysa en kısa yol
            val d = hypot(p.x - z.nx, p.z - z.nz)
            if (d > z.nr && p.alive && p.air == 0) {
                line.color = Color.argb(190, 255, 255, 255)
                line.strokeWidth = 2f
                c.drawLine(ox + p.x * k, oy + p.z * k, ox + (z.nx + (p.x - z.nx) / d * z.nr) * k, oy + (z.nz + (p.z - z.nz) / d * z.nr) * k, line)
            }
        }
        val l = game.lift
        if (l.on && big) {
            line.color = Color.argb(200, 255, 255, 255)
            line.strokeWidth = 3f
            c.drawLine(ox + (l.x - l.dx * 800f) * k, oy + (l.z - l.dz * 800f) * k, ox + (l.x + l.dx * 800f) * k, oy + (l.z + l.dz * 800f) * k, line)
        }
        for (a in game.cars) {
            c.save()
            c.translate(ox + a.x * k, oy + a.z * k)
            c.rotate(Math.toDegrees(a.yaw.toDouble()).toFloat())
            val s = if (big) 1.15f else 1f
            fill.color = Color.argb(210, 20, 24, 30)
            c.drawRoundRect(-4.6f * s, -7.6f * s, 4.6f * s, 7.6f * s, 3f, 3f, fill)
            fill.color = if (a.moto) Color.rgb(255, 205, 90) else Color.rgb(235, 240, 245)
            val hw = if (a.moto) 1.6f else 3.2f
            c.drawRoundRect(-hw * s, -6.2f * s, hw * s, 6.2f * s, 2f, 2f, fill)
            c.restore()
        }
        if (big) for ((n, at) in PLACES) {
            // Karın üstünde de okunsun: altına koyu gölge
            for (q in 0..3) say(c, n, ox + at[0] * k + (if (q < 2) -1.6f else 1.6f), oy + at[1] * k + (if (q % 2 == 0) -1.6f else 1.6f), 20f, Color.argb(210, 8, 12, 18), at = Paint.Align.CENTER)
            say(c, n, ox + at[0] * k, oy + at[1] * k, 20f, at = Paint.Align.CENTER)
        }
        c.restore()
    }

    /** Oyuncu: içinde numarası yazan yuvarlak, kenarında baktığı yön. */
    fun badge(c: Canvas, x: Float, y: Float, yaw: Float, r: Float) {
        c.save()
        c.translate(x, y)
        c.rotate(Math.toDegrees(yaw.toDouble()).toFloat())
        fill.color = Color.WHITE
        path.reset()
        path.moveTo(0f, -r * 1.85f); path.lineTo(-r * 0.72f, -r * 0.86f); path.lineTo(r * 0.72f, -r * 0.86f); path.close()
        c.drawPath(path, fill)
        c.restore()
        c.drawCircle(x, y, r + 2.5f, fill)
        fill.color = Color.rgb(240, 130, 20)
        c.drawCircle(x, y, r, fill)
        font.setShadowLayer(0f, 0f, 0f, 0)
        say(c, "1", x, y + r * 0.52f, r * 1.5f, Color.WHITE, Paint.Align.CENTER)
        font.setShadowLayer(3f, 0f, 1f, Color.BLACK)
    }

    fun drawMini(c: Canvas) {
        val w = game.world
        val p = game.player
        // Yerdeyken yakın çevre, araçta biraz daha geniş, havadayken adanın tamamı görünür
        val want = if (p.air > 0) w.W else if (p.car != null) 220f else 130f
        span += (want - span) * 0.08f
        val k = mini.width() / span
        val half = span / 2f
        val cx = if (span >= w.W - 1f) w.W / 2f else p.x.coerceIn(half * 0.6f, w.W - half * 0.6f)
        val cz = if (span >= w.D - 1f) w.D / 2f else p.z.coerceIn(half * 0.6f, w.D - half * 0.6f)
        val ox = mini.centerX() - cx * k
        val oy = mini.centerY() - cz * k
        drawMap(c, mini, ox, oy, k, false)
        c.save()
        c.clipRect(mini)
        val cr = game.crate
        if (cr != null && !cr.opened) { fill.color = Color.rgb(255, 170, 50); c.drawRect(ox + cr.x * k - 7f, oy + cr.z * k - 6f, ox + cr.x * k + 7f, oy + cr.z * k + 6f, fill); fill.color = Color.rgb(90, 50, 10); c.drawRect(ox + cr.x * k - 1f, oy + cr.z * k - 6f, ox + cr.x * k + 1f, oy + cr.z * k + 6f, fill) }
        for (f in game.fighters) {
            if (f === p || !f.alive || f.seenT <= 0f) continue
            fill.color = Color.argb((255 * min(1f, f.seenT)).toInt(), 255, 60, 50)
            c.drawCircle(ox + f.x * k, oy + f.z * k, 6f, fill)
        }
        val m = game.marks[4]
        if (m.show) {
            // İşaret haritanın dışındaysa kenarda durur
            val x = (ox + m.x * k).coerceIn(mini.left + 10f, mini.right - 10f)
            val y = (oy + m.z * k).coerceIn(mini.top + 24f, mini.bottom - 4f)
            fill.color = Color.rgb(40, 190, 255)
            path.reset(); path.moveTo(x, y); path.lineTo(x - 6f, y - 11f); path.lineTo(x + 6f, y - 11f); path.close()
            c.drawPath(path, fill)
            c.drawCircle(x, y - 14f, 7f, fill)
            fill.color = Color.WHITE
            c.drawCircle(x, y - 14f, 3f, fill)
        }
        for (a in arrayOf(game.lift, game.cargo)) if (a.on) {
            c.save()
            c.translate(ox + a.x * k, oy + a.z * k)
            c.rotate(Math.toDegrees(a.yaw.toDouble()).toFloat())
            fill.color = Color.WHITE
            c.drawRect(-2f, -11f, 2f, 11f, fill); c.drawRect(-11f, -4f, 11f, 1f, fill); c.drawRect(-5f, 8f, 5f, 11f, fill)
            c.restore()
        }
        if (p.alive) badge(c, ox + p.x * k, oy + p.z * k, p.yaw, 11f)
        c.restore()
        line.color = Color.argb(225, 255, 255, 255)
        line.strokeWidth = 3f
        c.drawRect(mini, line)
        fill.color = Color.argb(170, 12, 15, 20)
        c.drawRect(mini.centerX() - 13f, mini.top, mini.centerX() + 13f, mini.top + 25f, fill)
        say(c, "K", mini.centerX(), mini.top + 20f, 21f, Color.rgb(255, 205, 110), Paint.Align.CENTER)
        if (p.air > 0) say(c, "Haritaya dokun: yer işaretle", mini.left + 2f, mini.bottom + 28f, 23f, bold = false)
    }

    // ================= Yerdeki eşyalar =================

    private val rows = Array(5) { RectF() }
    private var shown: List<Near> = emptyList()

    fun drawList(c: Canvas, vw: Float) {
        val l = game.around
        shown = if (l.size > rows.size) l.subList(0, rows.size) else l
        if (shown.isEmpty()) return
        // Nişangâhın sağından düğmelere kadar
        val x0 = max(vw / 2f + 60f, vw - 940f)
        val w = vw - 520f - x0
        for ((i, n) in shown.withIndex()) {
            val r = rows[i]
            r.set(x0, 176f + i * 94f, x0 + w, 262f + i * 94f)
            fill.color = if (n.useful) Color.argb(196, 16, 20, 27) else Color.argb(120, 16, 20, 27)
            c.drawRoundRect(r, 11f, 11f, fill)
            fill.color = if (n.icon >= 100) Color.rgb(240, 160, 40) else if (Hayatta.isAmmo(n.icon)) Color.rgb(214, 178, 90) else if (n.icon < Hava.GEAR) Color.rgb(120, 220, 130) else Color.rgb(110, 185, 250)
            c.drawRect(r.left, r.top + 8f, r.left + 7f, r.bottom - 8f, fill)
            val a = if (n.useful) 255 else 110
            pic(c, if (n.icon >= 100) gunPic(Weapons.byId(n.icon - 100)!!) else itemPic(n.icon), r.left + 72f, r.centerY(), 118f, 76f, a)
            val col = Color.argb(a, 255, 255, 255)
            val tw = w - 152f
            if (n.sub.isEmpty()) say(c, n.name, r.left + 140f, r.centerY() + 12f, 36f, col, w = tw)
            else { say(c, n.name, r.left + 140f, r.top + 42f, 36f, col, w = tw); say(c, n.sub, r.left + 140f, r.top + 73f, 26f, Color.argb(a * 215 / 255, 255, 255, 255), bold = false, w = tw) }
        }
        say(c, "Almak için dokun", x0 + 6f, 164f, 25f, Color.argb(230, 255, 210, 130), bold = false)
    }

    fun tapList(x: Float, y: Float): Boolean {
        for ((i, n) in shown.withIndex()) if (rows[i].contains(x, y)) {
            input.item = n.item
            input.commands.add(Input.TAKE)
            shown = emptyList()
            return true
        }
        return false
    }

    // ================= Çanta =================

    val bag = RectF()
    private val guns = Array(2) { RectF() }
    private val fits = Array(2) { RectF() }
    private val outs = Array(2) { RectF() }
    private val scopes = Array(6) { RectF() }
    private val meds = Array(3) { RectF() }
    private val close = RectF()
    private val ammoR = Array(4) { RectF() }
    private val nadeR = Array(3) { RectF() }
    /** Yere atmak için sürüklenen mermi, ilaç ya da bomba (Hayatta numarası, -1 yok) ve basıldığı yer. */
    private var load = -1
    private var sx = 0f
    private var sy = 0f
    /** Sürüklenen dürbün (-1 yok), alındığı yer (-1 çanta, 0-1 silah yuvası), parmak ve yeri. */
    private var held = -1
    private var from = -1
    private var finger = -1
    private var fx = 0f
    private var fy = 0f
    private var note = ""
    private var noteAt = 0L

    fun layout(vw: Float) {
        bag.set(vw - 664f, 10f, vw - 14f, 890f)
        val l = bag.left + 16f
        val w = bag.width() - 32f
        close.set(bag.right - 76f, bag.top + 8f, bag.right - 12f, bag.top + 68f)
        for (k in 0..1) {
            guns[k].set(l, 88f + k * 126f, l + w, 206f + k * 126f)
            fits[k].set(l + w - 116f, guns[k].top + 8f, l + w - 8f, guns[k].bottom - 8f)
            outs[k].set(l + 8f, guns[k].bottom - 46f, l + 76f, guns[k].bottom - 8f)
        }
        val sw = (w - 5f * 8f) / 6f
        for (k in 0..5) scopes[k].set(l + k * (sw + 8f), 374f, l + k * (sw + 8f) + sw, 470f)
        val mw = (w - 2f * 10f) / 3f
        for (k in 0..2) meds[k].set(l + k * (mw + 10f), 646f, l + k * (mw + 10f) + mw, 728f)
        val aw = (w - 3f * 8f) / 4f
        for (k in 0..3) ammoR[k].set(l + k * (aw + 8f), 514f, l + k * (aw + 8f) + aw, 602f)
        for (k in 0..2) nadeR[k].set(l + (k + 3) * (sw + 8f), 772f, l + (k + 3) * (sw + 8f) + sw, 878f)
    }

    fun close() { held = -1; load = -1; finger = -1 }
    private fun gun(s: Int): Weapon? = (if (s == 1) game.player.primary else game.player.side)?.takeIf { it.slot < 2 }
    private fun hint(s: String) { note = s; noteAt = System.nanoTime() }

    /** 0: çantanın dışına dokunuldu, 1: çanta kullandı, 2: kapat, 3: eşya sürükleniyor. */
    fun down(id: Int, x: Float, y: Float): Int {
        if (!bag.contains(x, y)) return 0
        if (x > close.left - 8f && y < close.bottom + 6f) { close(); return 2 }
        if (finger >= 0) return 1
        for (k in 0..2) if (meds[k].contains(x, y)) { if (game.player.meds[k] > 0) { lift(id, k, x, y); return 3 }; hint("${Hava.MED_NAMES[k]} yok"); return 1 }
        for (k in 0..3) if (ammoR[k].contains(x, y)) { if (game.player.ammo[k] > 0) { lift(id, Hayatta.AMMO + k, x, y); return 3 }; hint("${Hayatta.CAL_NAMES[k]} mermin yok"); return 1 }
        for (k in 0..2) if (nadeR[k].contains(x, y)) { if (game.player.nades[k] > 0) { lift(id, Hayatta.NADE + k, x, y); return 3 }; hint("${Weapons.NADE_NAMES[k]} yok"); return 1 }
        for (k in 0..5) if (scopes[k].contains(x, y)) { if (game.optics[k] > 0) { grab(id, k, -1, x, y); return 3 }; hint("${Weapons.ZOOM[k]}x dürbünün yok, yerden bul"); return 1 }
        for (k in 0..1) {
            val s = 1 - k
            if (gun(s) == null) continue
            val on = game.optic(game.player, s)
            if (outs[k].contains(x, y)) { input.commands.add(Input.THROW + s); game.uiClick(); hint("${gun(s)?.name} yere bırakıldı"); return 1 }
            if (fits[k].contains(x, y)) { if (on >= 0) { grab(id, on, s, x, y); return 3 }; hint("Aşağıdan bir dürbünü buraya sürükle"); return 1 }
            if (guns[k].contains(x, y)) { input.commands.add(if (s == 1) Input.SLOT_PRIMARY else Input.SLOT_PISTOL); game.uiClick(); return 1 }
        }
        return 1
    }

    private fun grab(id: Int, k: Int, s: Int, x: Float, y: Float) { finger = id; held = k; from = s; fx = x; fy = y; game.uiClick() }
    private fun lift(id: Int, k: Int, x: Float, y: Float) { finger = id; load = k; sx = x; sy = y; fx = x; fy = y }
    fun move(id: Int, x: Float, y: Float) { if (id == finger) { fx = x; fy = y } }
    /** Parmak eşyayı yerinden oynattı mı? */
    private val dragged get() = hypot(fx - sx, fy - sy) > 26f
    private val outside get() = fx < bag.left - 6f

    /** Parmak kalktı: dürbün silahın üstündeyse takılır, silahtan dışarı bırakıldıysa sökülür. */
    fun up(id: Int) {
        if (id != finger) return
        val k = held
        val s0 = from
        val q0 = load
        val moved = dragged
        close()
        if (q0 >= 0) {
            if (outside) { input.commands.add(Input.SHED + q0); game.uiClick(); hint("Yere atıldı") }
            else if (!moved && q0 < 3) heal(q0)
            else hint("Atmak için çantanın dışına sürükle")
            return
        }
        if (k < 0) return
        if (s0 < 0 && outside) { input.commands.add(Input.SHED + Hava.OPTIC + k); game.uiClick(); hint("${Weapons.ZOOM[k]}x dürbün yere atıldı"); return }
        for (q in 0..1) if (guns[q].contains(fx, fy)) {
            val s = 1 - q
            val w = gun(s)
            if (w == null) { hint("Orada silah yok"); return }
            if (s == s0) return
            val top = Weapons.maxOptic(w)
            if (k > top) { hint(if (top == 0) "Tabancaya yalnız 1x takılır" else "${w.name}: en çok ${Weapons.ZOOM[top]}x takılır"); return }
            if (s0 >= 0) input.commands.add(Input.OPTIC + s0 * 10)
            input.commands.add(Input.OPTIC + s * 10 + k + 1)
            game.uiClick()
            return
        }
        if (s0 >= 0) { input.commands.add(Input.OPTIC + s0 * 10); game.uiClick() }
        else hint("Dürbünü yukarıdaki silahın üstüne sürükle")
    }

    private val DARK = Color.argb(255, 27, 31, 39)
    private val LIT = Color.argb(255, 44, 51, 64)
    private fun card(c: Canvas, r: RectF, on: Boolean) { fill.color = if (on) LIT else DARK; c.drawRoundRect(r, 9f, 9f, fill) }
    private fun title(c: Canvas, s: String, y: Float, side: String = "") {
        say(c, s, bag.left + 18f, y, 22f, Color.rgb(255, 178, 90))
        if (side.isNotEmpty()) say(c, side, bag.right - 18f, y, 19f, Color.argb(200, 255, 255, 255), Paint.Align.RIGHT, false)
    }
    private val cell = RectF()

    fun drawBag(c: Canvas) {
        val p = game.player
        fill.color = Color.argb(238, 14, 17, 23)
        c.drawRoundRect(bag, 16f, 16f, fill)
        say(c, "ÇANTA", bag.left + 18f, 58f, 38f)
        val fresh = System.nanoTime() - noteAt < 2400000000L
        say(c, if (fresh) note else arrayOf("Çanta yok: az eşya taşırsın", "1. seviye çanta", "2. seviye çanta", "3. seviye çanta")[p.bag.coerceIn(0, 3)], bag.left + 160f, 54f, 23f, if (fresh) Color.rgb(255, 160, 120) else Color.argb(210, 255, 255, 255), bold = false, w = 400f)
        fill.color = Color.argb(235, 150, 50, 40)
        c.drawCircle(close.centerX(), close.centerY(), 25f, fill)
        line.color = Color.WHITE
        line.strokeWidth = 5f
        c.drawLine(close.centerX() - 9f, close.centerY() - 9f, close.centerX() + 9f, close.centerY() + 9f, line)
        c.drawLine(close.centerX() - 9f, close.centerY() + 9f, close.centerX() + 9f, close.centerY() - 9f, line)
        // Silahlar
        for (k in 0..1) {
            val s = 1 - k
            val r = guns[k]
            val w = gun(s)
            val over = held >= 0 && r.contains(fx, fy)
            card(c, r, w != null && p.slot == s)
            if (w == null) {
                say(c, "${k + 1}. silah yok", r.centerX(), r.centerY() - 2f, 27f, Color.argb(130, 255, 255, 255), Paint.Align.CENTER)
                say(c, "evlerde, ambarlarda ara", r.centerX(), r.centerY() + 26f, 20f, Color.argb(110, 255, 255, 255), Paint.Align.CENTER, false)
                continue
            }
            val good = held in 0..Weapons.maxOptic(w)
            if (held >= 0) {
                line.color = if (good) Color.rgb(100, 230, 120) else Color.rgb(235, 80, 66)
                line.strokeWidth = if (over) 7f else 3f
                c.drawRoundRect(r, 9f, 9f, line)
            }
            say(c, "${k + 1}", r.left + 12f, r.top + 30f, 25f, Color.rgb(255, 178, 90))
            pic(c, gunPic(w), r.left + 176f, r.centerY() - 10f, 230f, 80f)
            val cal = Hayatta.cal(w)
            say(c, w.name, r.left + 300f, r.top + 36f, 28f, if (w.gold) Color.rgb(255, 214, 96) else Color.WHITE, w = 186f)
            say(c, if (cal >= 0) Hayatta.CAL_NAMES[cal] else "", r.left + 300f, r.top + 64f, 21f, Color.rgb(222, 196, 130), bold = false)
            say(c, "${p.mag[s]} / ${if (cal >= 0) p.ammo[cal] else 0}", r.left + 300f, r.top + 98f, 28f, if (p.mag[s] == 0) Color.rgb(255, 110, 100) else Color.WHITE)
            val o = outs[k]
            fill.color = Color.argb(235, 132, 46, 38)
            c.drawRoundRect(o, 8f, 8f, fill)
            say(c, "AT", o.centerX(), o.centerY() + 9f, 25f, at = Paint.Align.CENTER)
            val q = fits[k]
            val on = if (held >= 0 && from == s) -1 else game.optic(p, s)
            fill.color = if (over && good) Color.argb(255, 40, 110, 62) else Color.argb(255, 15, 18, 24)
            c.drawRoundRect(q, 9f, 9f, fill)
            if (on >= 0) { pic(c, bagPic("durbun$on"), q.centerX(), q.centerY() - 10f, 78f, 70f); say(c, "${Weapons.ZOOM[on]}x", q.centerX(), q.bottom - 8f, 21f, at = Paint.Align.CENTER) }
            else {
                line.color = Color.argb(120, 255, 255, 255)
                line.strokeWidth = 2f
                c.drawRoundRect(q.left + 5f, q.top + 5f, q.right - 5f, q.bottom - 5f, 8f, 8f, line)
                say(c, if (held >= 0 && good) "BIRAK" else "dürbün", q.centerX(), q.centerY() + 7f, 20f, Color.argb(170, 255, 255, 255), Paint.Align.CENTER, false)
            }
        }
        title(c, "DÜRBÜNLER", 362f, "silaha sürükle: tak   •   dışarı: at")
        for (k in 0..5) {
            val r = scopes[k]
            val n = game.optics[k] - (if (held == k && from < 0) 1 else 0)
            card(c, r, n > 0)
            pic(c, bagPic("durbun$k"), r.centerX(), r.top + 40f, 76f, 66f, if (n > 0) 255 else 50)
            say(c, "${Weapons.ZOOM[k]}x" + (if (n > 1) " ×$n" else ""), r.centerX(), r.bottom - 8f, 21f, Color.argb(if (n > 0) 255 else 110, 255, 255, 255), Paint.Align.CENTER)
        }
        // Mermiler: elindeki silahların yaktığı çeşitler parlak yazılır
        title(c, "MERMİLER", 504f, if ((0..3).any { p.ammo[it] > 0 && !game.owns(p, it) }) "çarpı: silahın yok   •   dışarı sürükle: at" else "atmak için dışarı sürükle")
        val l = bag.left + 16f
        val c1 = gun(1)?.let { Hayatta.cal(it) } ?: -1
        val c2 = gun(0)?.let { Hayatta.cal(it) } ?: -1
        for (k in 0..3) {
            cell.set(ammoR[k].left, ammoR[k].top, ammoR[k].right, ammoR[k].bottom)
            val n = if (load == Hayatta.AMMO + k && dragged) 0 else p.ammo[k]
            val mine = k == c1 || k == c2
            card(c, cell, n > 0)
            if (mine) { line.color = Color.rgb(222, 170, 80); line.strokeWidth = 2.5f; c.drawRoundRect(cell, 9f, 9f, line) }
            pic(c, bagPic("mermi$k"), cell.left + 38f, cell.top + 36f, 68f, 62f, if (n > 0) 255 else 60)
            // Çarpı: bu mermiyi yakan silah çantada yok
            if (n > 0 && !mine) {
                val x = cell.left + 60f
                val y = cell.top + 18f
                fill.color = Color.rgb(196, 44, 36)
                c.drawCircle(x, y, 13f, fill)
                line.color = Color.WHITE
                line.strokeWidth = 3.5f
                c.drawLine(x - 5f, y - 5f, x + 5f, y + 5f, line)
                c.drawLine(x - 5f, y + 5f, x + 5f, y - 5f, line)
            }
            say(c, "$n", cell.right - 10f, cell.top + 40f, 32f, Color.argb(if (n > 0) 255 else 110, 255, 255, 255), Paint.Align.RIGHT)
            say(c, "/${Hayatta.room(k, p.bag)}", cell.right - 10f, cell.top + 60f, 16f, Color.argb(150, 255, 255, 255), Paint.Align.RIGHT, false)
            say(c, Hayatta.CAL_NAMES[k], cell.centerX(), cell.bottom - 7f, 19f, if (mine) Color.rgb(255, 214, 140) else Color.argb(190, 255, 255, 255), Paint.Align.CENTER, false)
        }
        title(c, "SAĞLIK", 636f, "dokun: kullan   •   dışarı sürükle: at")
        for (k in 0..2) {
            val r = meds[k]
            val n = if (load == k && dragged) 0 else p.meds[k]
            card(c, r, n > 0)
            pic(c, bagPic("ilac$k"), r.left + 42f, r.centerY(), 74f, 70f, if (n > 0) 255 else 60)
            say(c, Hava.MED_NAMES[k], r.left + 84f, r.top + 32f, 21f, Color.argb(if (n > 0) 255 else 130, 255, 255, 255), bold = false, w = r.width() - 92f)
            say(c, "$n/${Hava.medMax(k, p.bag)}", r.left + 84f, r.top + 66f, 27f, Color.argb(if (n > 0) 255 else 130, 255, 255, 255))
        }
        title(c, "KIYAFET VE BOMBALAR", 760f)
        val gw = (bag.width() - 32f - 5f * 8f) / 6f
        for (k in 0..5) {
            cell.set(l + k * (gw + 8f), 772f, l + k * (gw + 8f) + gw, 878f)
            if (k < 3) {
                val lv = if (k == 0) p.helmet else if (k == 1) p.vest else p.bag
                card(c, cell, lv > 0)
                pic(c, bagPic(arrayOf("kask", "yelek", "canta")[k] + max(1, lv)), cell.centerX(), cell.top + 40f, 80f, 70f, if (lv > 0) 255 else 45)
                say(c, if (lv > 0) "$lv. sv." else "yok", cell.centerX(), cell.bottom - 14f, 19f, Color.argb(if (lv > 0) 255 else 120, 255, 255, 255), Paint.Align.CENTER, false)
                if (k < 2 && lv > 0) {
                    val q = ((if (k == 0) p.helmetHp else p.vestHp) / Hava.ARMOR_HP[lv]).coerceIn(0f, 1f)
                    fill.color = Color.argb(255, 12, 14, 18)
                    c.drawRect(cell.left + 8f, cell.bottom - 9f, cell.right - 8f, cell.bottom - 4f, fill)
                    fill.color = if (q > 0.5f) Color.rgb(120, 220, 130) else if (q > 0.25f) Color.rgb(240, 190, 60) else Color.rgb(235, 80, 60)
                    c.drawRect(cell.left + 8f, cell.bottom - 9f, cell.left + 8f + (cell.width() - 16f) * q, cell.bottom - 4f, fill)
                }
            } else {
                val n = if (load == Hayatta.NADE + k - 3 && dragged) 0 else p.nades[k - 3]
                card(c, cell, n > 0)
                pic(c, itemPic(Hayatta.NADE + k - 3), cell.centerX(), cell.top + 40f, 80f, 68f, if (n > 0) 255 else 50)
                say(c, "×$n", cell.centerX(), cell.bottom - 12f, 22f, Color.argb(if (n > 0) 255 else 120, 255, 255, 255), Paint.Align.CENTER)
            }
        }
        // Sürüklerken: yere bırakma alanı ve parmağın altındaki eşya
        if (held >= 0 && from < 0 || load >= 0 && dragged) {
            val on = outside
            cell.set(bag.left - 400f, 330f, bag.left - 24f, 560f)
            fill.color = if (on) Color.argb(205, 150, 58, 34) else Color.argb(165, 16, 20, 27)
            c.drawRoundRect(cell, 18f, 18f, fill)
            line.color = if (on) Color.rgb(255, 190, 110) else Color.argb(190, 255, 255, 255)
            line.strokeWidth = if (on) 6f else 3f
            c.drawRoundRect(cell, 18f, 18f, line)
            // Yere inen ok
            val m = cell.centerX()
            line.strokeWidth = 8f
            c.drawLine(m, 362f, m, 424f, line)
            c.drawLine(m - 22f, 402f, m, 426f, line)
            c.drawLine(m + 22f, 402f, m, 426f, line)
            c.drawLine(m - 54f, 446f, m + 54f, 446f, line)
            say(c, "YERE AT", m, 500f, 42f, at = Paint.Align.CENTER)
            say(c, if (on) "bırakınca düşer" else "buraya sürükle", m, 536f, 25f, Color.argb(225, 255, 255, 255), Paint.Align.CENTER, false)
        }
        if (load >= 0 && dragged) {
            fill.color = Color.argb(150, 255, 170, 60)
            c.drawCircle(fx, fy - 34f, 58f, fill)
            pic(c, itemPic(load), fx, fy - 34f, 104f, 96f)
            val n = if (Hayatta.isAmmo(load)) p.ammo[load - Hayatta.AMMO] else if (Hayatta.isNade(load)) p.nades[load - Hayatta.NADE] else p.meds[load]
            say(c, "×$n", fx + 40f, fy + 16f, 32f)
        }
        if (held >= 0) {
            fill.color = Color.argb(150, 255, 170, 60)
            c.drawCircle(fx, fy - 34f, 58f, fill)
            pic(c, bagPic("durbun$held"), fx, fy - 34f, 112f, 104f)
        }
    }

    // ================= Kendiliğinden toplama ayarları =================

    private val less = Array(10) { RectF() }
    private val more = Array(10) { RectF() }
    private val bAuto = RectF()
    private val bAutoOk = RectF()

    /** Mermiler solda, sağlık malzemeleri ve bombalar sağda. */
    private fun autoRow(vw: Float, i: Int, out: RectF) {
        val left = i < 4
        val x = vw / 2f + (if (left) -590f else 10f)
        val y = 196f + (if (left) i else i - 4) * 92f
        out.set(x, y, x + 580f, y + 82f)
    }

    /** true: sayfa kapanır. */
    fun tapAuto(x: Float, y: Float, save: (Int) -> Unit): Boolean {
        if (bAutoOk.contains(x, y)) { game.uiClick(); return true }
        if (bAuto.contains(x, y)) { game.autoTake = !game.autoTake; game.uiClick(); save(-1); return false }
        for (i in 0..9) {
            val s = if (less[i].contains(x, y)) -1 else if (more[i].contains(x, y)) 1 else continue
            game.limits[i] = (game.limits[i] + s * Hayatta.LIMIT_STEP[i]).coerceIn(0, Hayatta.LIMIT_TOP[i])
            game.uiClick()
            save(i)
        }
        return false
    }

    fun drawAuto(c: Canvas, vw: Float) {
        val m = vw / 2f
        fill.color = Color.argb(250, 16, 20, 27)
        c.drawRect(m - 620f, 40f, m + 620f, 872f, fill)
        fill.color = Color.rgb(255, 132, 24)
        c.drawRect(m - 620f, 34f, m + 620f, 41f, fill)
        say(c, "OTOMATİK TOPLAMA", m - 590f, 104f, 46f)
        say(c, "Yanından geçerken en çok bu kadar toplanır. Yalnız elindeki silahların mermisi alınır.", m - 590f, 150f, 25f, Color.argb(215, 255, 255, 255), bold = false, w = 900f)
        bAuto.set(m + 330f, 60f, m + 590f, 136f)
        fill.color = if (game.autoTake) Color.rgb(40, 128, 64) else Color.rgb(96, 60, 56)
        c.drawRoundRect(bAuto, 12f, 12f, fill)
        say(c, if (game.autoTake) "AÇIK" else "KAPALI", bAuto.centerX(), bAuto.centerY() + 12f, 34f, at = Paint.Align.CENTER)
        val names = Hayatta.LIMIT_NAMES
        val dim = if (game.autoTake) 255 else 120
        for (i in 0..9) {
            autoRow(vw, i, cell)
            fill.color = DARK
            c.drawRoundRect(cell, 10f, 10f, fill)
            pic(c, itemPic(if (i < 4) Hayatta.AMMO + i else if (i < 7) i - 4 else Hayatta.NADE + i - 7), cell.left + 48f, cell.centerY(), 78f, 66f, dim)
            say(c, names[i], cell.left + 96f, cell.centerY() + 10f, 29f, Color.argb(dim, 255, 255, 255), w = 214f)
            less[i].set(cell.right - 258f, cell.top + 8f, cell.right - 182f, cell.bottom - 8f)
            more[i].set(cell.right - 84f, cell.top + 8f, cell.right - 8f, cell.bottom - 8f)
            for ((k, q) in arrayOf(less[i], more[i]).withIndex()) {
                val ok = if (k == 0) game.limits[i] > 0 else game.limits[i] < Hayatta.LIMIT_TOP[i]
                fill.color = if (ok) LIT else Color.argb(120, 40, 44, 52)
                c.drawRoundRect(q, 10f, 10f, fill)
                fill.color = Color.argb(if (ok) 255 else 80, 255, 178, 90)
                c.drawRect(q.centerX() - 15f, q.centerY() - 3f, q.centerX() + 15f, q.centerY() + 3f, fill)
                if (k == 1) c.drawRect(q.centerX() - 3f, q.centerY() - 15f, q.centerX() + 3f, q.centerY() + 15f, fill)
            }
            say(c, if (game.limits[i] == 0) "alma" else game.limits[i].toString(), (less[i].right + more[i].left) / 2f, cell.centerY() + 13f, 36f, Color.argb(dim, 255, 255, 255), Paint.Align.CENTER, w = 92f)
        }
        say(c, "Hiç silahın yoksa ilk bulduğun silah alınır.", m - 590f, 604f, 25f, Color.argb(200, 255, 255, 255), bold = false)
        say(c, "Attığın silahın mermisi çantada kalır, yenisi toplanmaz.", m - 590f, 640f, 25f, Color.argb(200, 255, 255, 255), bold = false, w = 560f)
        say(c, "Daha iyi kask, yelek ve çanta da kendiliğinden giyilir.", m - 590f, 676f, 25f, Color.argb(200, 255, 255, 255), bold = false, w = 560f)
        bAutoOk.set(m - 180f, 772f, m + 180f, 852f)
        fill.color = Color.rgb(40, 128, 64)
        c.drawRoundRect(bAutoOk, 12f, 12f, fill)
        say(c, "TAMAM", m, 824f, 36f, at = Paint.Align.CENTER)
    }

    /** Zıpla düğmesinin üstünde: önünde girilebilecek pencere var. */
    fun drawGapHint(c: Canvas, x: Float, y: Float) {
        font.textSize = 24f
        val s = "PENCEREDEN GEÇ"
        val w = font.measureText(s) + 24f
        fill.color = Color.argb(225, 34, 112, 60)
        c.drawRoundRect(x - w / 2f, y - 22f, x + w / 2f, y + 22f, 12f, 12f, fill)
        say(c, s, x, y + 9f, 24f, at = Paint.Align.CENTER)
    }

    // ================= Araç =================

    /** Hız göstergesi (silah kutularının yerinde). */
    fun drawSpeed(c: Canvas, vw: Float, a: Arac) {
        if (!game.inCab) { speedBox(c, vw, a); return }
        // İçeriden bakarken direksiyonu ve elleri kapatmaz: küçülüp sağa çekilir
        c.save()
        c.translate(vw / 2f + 448f, 836f)
        c.scale(0.62f, 0.62f)
        c.translate(-vw / 2f, -834f)
        speedBox(c, vw, a)
        c.restore()
    }

    private fun speedBox(c: Canvas, vw: Float, a: Arac) {
        val m = vw / 2f
        fill.color = Color.argb(160, 14, 17, 23)
        c.drawRoundRect(m - 200f, 716f, m + 200f, 834f, 16f, 16f, fill)
        carBar(c, m - 184f, 724f, 368f, 14f, a)
        // Lastikler: üstten bakışta dört teker; patlayan kızarır
        val tx = m + 96f
        fill.color = Color.argb(110, 255, 255, 255)
        if (a.moto) c.drawRect(tx - 2.5f, 758f, tx + 2.5f, 804f, fill) else c.drawRoundRect(tx - 11f, 752f, tx + 11f, 810f, 7f, 7f, fill)
        for (i in 0..3) {
            if (a.moto && i % 2 == 1) continue
            val x = if (a.moto) tx else if (i % 2 == 0) tx + 17f else tx - 17f
            val y = if (i >= 2) (if (a.moto) 757f else 764f) else if (a.moto) 805f else 798f
            fill.color = if (a.flat[i] > 0f) Color.rgb(255, 60, 45) else Color.rgb(225, 230, 235)
            c.drawRoundRect(x - 4.5f, y - 10f, x + 4.5f, y + 10f, 3f, 3f, fill)
        }
        if (!a.wreck && a.health < Arac.BURN && System.nanoTime() / 260000000L % 2L == 0L) {
            font.textSize = 30f
            val w = font.measureText("YANIYOR, İN!") + 36f
            fill.color = Color.argb(225, 190, 30, 20)
            c.drawRoundRect(m - w / 2f, 664f, m + w / 2f, 708f, 12f, 12f, fill)
            say(c, "YANIYOR, İN!", m, 696f, 30f, at = Paint.Align.CENTER)
        }
        val v = (abs(a.speed) * 3.6f + 0.3f).toInt()
        say(c, "$v", m - 20f, 806f, 60f, at = Paint.Align.RIGHT)
        say(c, "km/sa", m - 8f, 804f, 25f, Color.argb(210, 255, 255, 255), bold = false)
        say(c, if (a.speed < -0.6f) "R" else if (v < 2) "N" else "${a.gear + 1}", m + 158f, 806f, 46f, Color.rgb(255, 190, 90), Paint.Align.CENTER)
        say(c, Arac.NAMES[a.kind], m - 184f, 766f, 19f, Color.argb(200, 255, 255, 255), bold = false)
        // Devir çizgisi
        fill.color = Color.argb(120, 255, 255, 255)
        c.drawRect(m - 184f, 820f, m + 184f, 826f, fill)
        val q = a.rpm.coerceIn(0f, 1f)
        fill.color = if (q > 0.88f) Color.rgb(255, 90, 60) else Color.rgb(255, 180, 70)
        c.drawRect(m - 184f, 820f, m - 184f + 368f * (0.08f + 0.92f * q), 826f, fill)
    }

    /** Aracın sağlık çubuğu: yeşilden kırmızıya. */
    private fun carBar(c: Canvas, x: Float, y: Float, w: Float, h: Float, a: Arac) {
        val k = if (a.wreck) 0f else a.health
        fill.color = Color.argb(170, 0, 0, 0)
        c.drawRoundRect(x, y, x + w, y + h, h / 2f, h / 2f, fill)
        fill.color = if (k > Arac.SMOKE) Color.rgb(96, 210, 110) else if (k > Arac.BURN) Color.rgb(255, 176, 52) else Color.rgb(255, 66, 46)
        if (k > 0.01f) c.drawRoundRect(x + 2f, y + 2f, x + 2f + (w - 4f) * k, y + h - 2f, h / 2f, h / 2f, fill)
    }

    /** Vurduğun aracın kalan sağlığı, nişangâhın altında kısa süre. */
    fun drawShotCar(c: Canvas, vw: Float) {
        val a = game.shotCar ?: return
        if (game.shotCarT <= 0f || a === game.player.car) return
        val m = vw / 2f
        carBar(c, m - 90f, 556f, 180f, 13f, a)
        say(c, if (a.wreck) "PATLADI" else Arac.NAMES[a.kind], m, 548f, 20f, Color.argb(235, 255, 255, 255), Paint.Align.CENTER)
    }

    /** Direksiyon (BİN) ve kapıdan çıkan ok (İN) simgeleri. */
    fun drawCarIcon(c: Canvas, x: Float, y: Float, s: Float, out: Boolean) {
        line.color = Color.WHITE
        line.strokeWidth = s * 0.16f
        c.drawCircle(x, y, s, line)
        for (k in 0..2) { val q = k * 2.0944f + 1.5708f; c.drawLine(x + cos(q) * s * 0.24f, y + sin(q) * s * 0.24f, x + cos(q) * s, y + sin(q) * s, line) }
        fill.color = if (out) Color.rgb(255, 120, 90) else Color.WHITE
        c.drawCircle(x, y, s * 0.26f, fill)
    }

    fun title(): String = (if (game.champion === game.player) "BİRİNCİ OLDUN!" else "50 KİŞİDE ${max(1, game.ranking().indexOf(game.player) + 1)}. OLDUN").uppercase(TR)
}
