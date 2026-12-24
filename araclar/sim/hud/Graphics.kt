// Android çizim sınıflarının masaüstü taklidi: arayüzü bulutta PNG'ye çizmek için (oyuna girmez).
package android.graphics

import java.awt.BasicStroke
import java.awt.Font
import java.awt.Graphics2D
import java.awt.RenderingHints
import java.awt.geom.*

object Color {
    const val WHITE = -1
    const val BLACK = -0x1000000
    fun argb(a: Int, r: Int, g: Int, b: Int) = (a shl 24) or (r shl 16) or (g shl 8) or b
    fun rgb(r: Int, g: Int, b: Int) = argb(255, r, g, b)
}
class Typeface(val f: Font) { companion object {
    val DEFAULT_BOLD = Typeface(Font(Font.SANS_SERIF, Font.BOLD, 100)); val DEFAULT = Typeface(Font(Font.SANS_SERIF, Font.PLAIN, 100))
    fun createFromAsset(a: android.content.Assets, p: String) = Typeface(a.open(p).use { Font.createFont(Font.TRUETYPE_FONT, it) })
} }
class RectF(@JvmField var left: Float = 0f, @JvmField var top: Float = 0f, @JvmField var right: Float = 0f, @JvmField var bottom: Float = 0f) {
    fun set(l: Float, t: Float, r: Float, b: Float) { left = l; top = t; right = r; bottom = b }
    fun contains(x: Float, y: Float) = x >= left && x < right && y >= top && y < bottom
    fun width() = right - left
    fun height() = bottom - top
    fun centerX() = (left + right) / 2
    fun centerY() = (top + bottom) / 2
}
class Bitmap(val im: java.awt.image.BufferedImage) { val width get() = im.width; val height get() = im.height
    fun getPixel(x: Int, y: Int) = im.getRGB(x, y)
    enum class Config { ARGB_8888 }
    companion object { fun createBitmap(w: Int, h: Int, c: Config) = Bitmap(java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_ARGB)) }
}
object BitmapFactory { fun decodeStream(s: java.io.InputStream) = Bitmap(javax.imageio.ImageIO.read(s)) }
open class PathEffect
class DashPathEffect(val a: FloatArray, val f: Float) : PathEffect()
class Path {
    enum class FillType { WINDING, EVEN_ODD }
    enum class Direction { CW, CCW }
    val p = Path2D.Float()
    var fillType = FillType.WINDING
        set(v) { field = v; p.windingRule = if (v == FillType.EVEN_ODD) Path2D.WIND_EVEN_ODD else Path2D.WIND_NON_ZERO }
    fun reset() = p.reset()
    fun moveTo(x: Float, y: Float) = p.moveTo(x, y)
    fun lineTo(x: Float, y: Float) = p.lineTo(x, y)
    fun cubicTo(a: Float, b: Float, c: Float, d: Float, e: Float, f: Float) = p.curveTo(a, b, c, d, e, f)
    fun close() = p.closePath()
    fun addRect(l: Float, t: Float, r: Float, b: Float, d: Direction) = p.append(Rectangle2D.Float(l, t, r - l, b - t), false)
    fun addCircle(x: Float, y: Float, r: Float, d: Direction) = p.append(Ellipse2D.Float(x - r, y - r, 2 * r, 2 * r), false)
}
class Paint(flags: Int = 0) {
    enum class Style { FILL, STROKE }
    enum class Cap { BUTT, ROUND }
    enum class Join { MITER, ROUND }
    enum class Align { LEFT, CENTER, RIGHT }
    companion object { const val ANTI_ALIAS_FLAG = 1; const val FILTER_BITMAP_FLAG = 2 }
    var style = Style.FILL
    var strokeWidth = 1f
    var isFilterBitmap = false
    var pathEffect: PathEffect? = null
    var strokeCap = Cap.BUTT
    var strokeJoin = Join.MITER
    var color = Color.BLACK
    var alpha: Int
        get() = color ushr 24
        set(v) { color = (color and 0xffffff) or (v shl 24) }
    var textSize = 12f
    var textAlign = Align.LEFT
    var typeface: Typeface? = null
    fun setShadowLayer(r: Float, x: Float, y: Float, c: Int) {}
    fun font(): Font = (typeface ?: Typeface.DEFAULT).f.deriveFont(textSize)
    fun measureText(s: String): Float = font().getStringBounds(s, java.awt.font.FontRenderContext(null, true, true)).width.toFloat()
}
class Canvas(val g: Graphics2D, val w: Int, val h: Int) {
    constructor(b: Bitmap) : this(b.im.createGraphics(), b.width, b.height)
    private val st = ArrayDeque<Pair<AffineTransform, java.awt.Shape?>>()
    init { g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON) }
    fun save(): Int { val t = g.transform; g.transform = AffineTransform(); st.addLast(t to g.clip); g.transform = t; return 0 }
    fun restore() { val (t, c) = st.removeLast(); g.transform = AffineTransform(); g.clip = c; g.transform = t }
    fun clipRect(r: RectF): Boolean { g.clip(Rectangle2D.Float(r.left, r.top, r.width(), r.height())); return true }
    fun scale(x: Float, y: Float) = g.scale(x.toDouble(), y.toDouble())
    fun translate(x: Float, y: Float) = g.translate(x.toDouble(), y.toDouble())
    fun rotate(d: Float) = g.rotate(Math.toRadians(d.toDouble()))
    private fun s(sh: java.awt.Shape, p: Paint, line: Boolean = false) {
        g.color = java.awt.Color(p.color, true)
        if (line || p.style == Paint.Style.STROKE) {
            val e = p.pathEffect as? DashPathEffect
            g.stroke = if (e != null) BasicStroke(p.strokeWidth, 0, 0, 10f, e.a, e.f) else BasicStroke(p.strokeWidth, if (p.strokeCap == Paint.Cap.ROUND) 1 else 0, if (p.strokeJoin == Paint.Join.ROUND) 1 else 0)
            g.draw(sh)
        } else g.fill(sh)
    }
    fun drawBitmap(b: Bitmap, src: Any?, r: RectF, p: Paint) {
        val o = g.composite
        g.composite = java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, p.alpha / 255f)
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
        g.drawImage(b.im, AffineTransform(r.width() / b.width, 0f, 0f, r.height() / b.height, r.left, r.top), null)
        g.composite = o
    }
    fun drawColor(c: Int) { val t = g.transform; g.transform = AffineTransform(); g.color = java.awt.Color(c, true); g.fillRect(0, 0, w, h); g.transform = t }
    fun drawRect(l: Float, t: Float, r: Float, b: Float, p: Paint) = s(Rectangle2D.Float(l, t, r - l, b - t), p)
    fun drawRect(r: RectF, p: Paint) = drawRect(r.left, r.top, r.right, r.bottom, p)
    fun drawRoundRect(l: Float, t: Float, r: Float, b: Float, x: Float, y: Float, p: Paint) = s(RoundRectangle2D.Float(l, t, r - l, b - t, 2 * x, 2 * y), p)
    fun drawRoundRect(r: RectF, x: Float, y: Float, p: Paint) = drawRoundRect(r.left, r.top, r.right, r.bottom, x, y, p)
    fun drawCircle(x: Float, y: Float, r: Float, p: Paint) = s(Ellipse2D.Float(x - r, y - r, 2 * r, 2 * r), p)
    fun drawOval(l: Float, t: Float, r: Float, b: Float, p: Paint) = s(Ellipse2D.Float(l, t, r - l, b - t), p)
    fun drawLine(a: Float, b: Float, c: Float, d: Float, p: Paint) = s(Line2D.Float(a, b, c, d), p, true)
    fun drawArc(r: RectF, a: Float, sw: Float, c: Boolean, p: Paint) = s(Arc2D.Float(r.left, r.top, r.width(), r.height(), -a, -sw, Arc2D.OPEN), p)
    fun drawPath(q: Path, p: Paint) = s(q.p, p)
    fun drawText(t: String, x: Float, y: Float, p: Paint) {
        val w = p.measureText(t)
        val ox = when (p.textAlign) { Paint.Align.LEFT -> 0f; Paint.Align.CENTER -> w / 2; else -> w }
        g.color = java.awt.Color(p.color, true)
        s(p.font().createGlyphVector(g.fontRenderContext, t).getOutline(x - ox, y), p)
    }
}
