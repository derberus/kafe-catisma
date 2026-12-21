package com.kafecatisma.app

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.view.MotionEvent
import android.view.View
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * 3B görüntünün üstündeki saydam katman: düğmeler, joystick, nişangâh, can, mermi, skor,
 * satın alma menüsü ve mini harita. Ölçüler 900 birim yüksekliğe göre; genişlik ekrana uyar.
 */
@SuppressLint("ViewConstructor")
class HudView(context: Context, private val game: Game) : View(context) {

    private var scale = 1f
    private var vw = 1600f
    private val input = game.input

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        color = Color.argb(200, 255, 255, 255)
    }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 34f
        typeface = Typeface.DEFAULT_BOLD
        textAlign = Paint.Align.CENTER
        setShadowLayer(4f, 0f, 2f, Color.BLACK)
    }
    private val small = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(230, 255, 255, 255)
        textSize = 26f
        textAlign = Paint.Align.CENTER
        setShadowLayer(3f, 0f, 1f, Color.BLACK)
    }
    private val big = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 64f
        typeface = Typeface.DEFAULT_BOLD
        textAlign = Paint.Align.CENTER
        setShadowLayer(6f, 0f, 3f, Color.BLACK)
    }
    private val cross = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(120, 255, 140)
        strokeWidth = 3f
    }

    // Dokunuşlar
    private val ROLE_JOY = 1
    private val ROLE_LOOK = 2
    private val ROLE_FIRE = 3
    private val ROLE_SLIDER = 10
    private val downX = HashMap<Int, Float>()
    private val downY = HashMap<Int, Float>()
    /** Ateş düğmesine basan parmak biraz kaymadan bakışı çevirmez (basarken nişan kaymasın). */
    private val fireLooking = HashSet<Int>()
    private val prefs = context.getSharedPreferences("ayarlar", Context.MODE_PRIVATE)
    private var settingsOpen = false
    private val sliders = Array(2) { RectF() }
    private val bResume = RectF()
    private val bQuit = RectF()
    private val bSettings = RectF()
    private val SENS_MIN = 0.2f
    private val SENS_MAX = 2.5f

    init {
        game.lookSens = prefs.getFloat("bakma", 1f)
        game.aimSens = prefs.getFloat("nisan", 1f)
    }
    private val roles = HashMap<Int, Int>()
    private val lastX = HashMap<Int, Float>()
    private val lastY = HashMap<Int, Float>()
    private var joyX = 0f
    private var joyY = 0f
    private var joyKx = 0f
    private var joyKy = 0f
    private var joyOn = false

    // Düğmeler (vw'ye göre her çizimde yerleşir)
    private var fireX = 0f
    private var fireY = 0f
    private val fireR = 100f
    private var fire2X = 0f
    private var fire2Y = 0f
    private val fire2R = 62f
    private val bAim = RectF()
    private val bCrouch = RectF()
    private val bJump = RectF()
    private val bReload = RectF()
    private val bSwap = RectF()
    private val bBuy = RectF()
    private val bMenu = RectF(20f, 20f, 150f, 80f)
    private val menuBtns = Array(3) { RectF() }
    private val endBtns = Array(2) { RectF() }
    private val buyRows = Array(Weapons.all.size) { RectF() }
    private val bReady = RectF()
    private val bClose = RectF()

    private fun layout() {
        fireX = vw - 190f
        fireY = 610f
        fire2X = 120f
        fire2Y = 330f
        bAim.set(vw - 150f, 360f, vw - 30f, 450f)
        bJump.set(vw - 150f, 770f, vw - 30f, 870f)
        bCrouch.set(vw - 300f, 790f, vw - 175f, 880f)
        bReload.set(vw - 400f, 560f, vw - 300f, 650f)
        bSwap.set(vw - 330f, 150f, vw - 30f, 230f)
        bBuy.set(vw / 2f - 140f, 780f, vw / 2f + 140f, 860f)
        for (i in 0..2) menuBtns[i].set(vw / 2f - 220f, 420f + i * 120f, vw / 2f + 220f, 515f + i * 120f)
        endBtns[0].set(vw / 2f - 330f, 600f, vw / 2f - 20f, 700f)
        endBtns[1].set(vw / 2f + 20f, 600f, vw / 2f + 330f, 700f)
        val pw = 900f
        for (i in buyRows.indices) buyRows[i].set(vw / 2f - pw / 2f + 30f, 190f + i * 92f, vw / 2f + pw / 2f - 30f, 270f + i * 92f)
        bReady.set(vw / 2f + 40f, 680f, vw / 2f + 400f, 760f)
        for (i in 0..1) sliders[i].set(vw / 2f - 380f, 300f + i * 170f, vw / 2f + 380f, 360f + i * 170f)
        bResume.set(vw / 2f + 30f, 680f, vw / 2f + 380f, 770f)
        bQuit.set(vw / 2f - 380f, 680f, vw / 2f - 30f, 770f)
        bSettings.set(vw / 2f - 220f, 780f, vw / 2f + 220f, 860f)
        bClose.set(vw / 2f - 400f, 680f, vw / 2f - 40f, 760f)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        scale = h / 900f
        vw = w / scale
        layout()
    }

    // ================= Dokunma =================

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val i = e.actionIndex
                down(e.getPointerId(i), e.getX(i) / scale, e.getY(i) / scale)
            }
            MotionEvent.ACTION_MOVE -> {
                for (i in 0 until e.pointerCount) move(e.getPointerId(i), e.getX(i) / scale, e.getY(i) / scale)
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> up(e.getPointerId(e.actionIndex))
            MotionEvent.ACTION_CANCEL -> {
                for (id in roles.keys.toList()) up(id)
            }
        }
        return true
    }

    private fun inCircle(x: Float, y: Float, cx: Float, cy: Float, r: Float) = hypot(x - cx, y - cy) <= r

    private fun down(id: Int, x: Float, y: Float) {
        lastX[id] = x
        lastY[id] = y
        downX[id] = x
        downY[id] = y
        if (settingsOpen) {
            for (k in 0..1) {
                val r = sliders[k]
                if (x in r.left - 30f..r.right + 30f && y in r.top - 40f..r.bottom + 40f) {
                    roles[id] = ROLE_SLIDER + k
                    setSlider(k, x)
                    return
                }
            }
            if (bResume.contains(x, y)) closeSettings()
            if (game.phase != Game.MENU && bQuit.contains(x, y)) {
                closeSettings()
                input.commands.add(Input.TO_MENU)
            }
            return
        }
        when (game.phase) {
            Game.MENU -> {
                for (k in 0..2) if (menuBtns[k].contains(x, y)) input.commands.add(Input.START_EASY + k)
                if (bSettings.contains(x, y)) settingsOpen = true
                return
            }
            Game.MATCH_END -> {
                if (endBtns[0].contains(x, y)) input.commands.add(Input.START_EASY + game.difficulty)
                if (endBtns[1].contains(x, y)) input.commands.add(Input.TO_MENU)
                return
            }
        }
        if (game.buyOpen && game.phase == Game.BUY) {
            for (k in buyRows.indices) if (buyRows[k].contains(x, y)) { input.commands.add(Input.BUY + k); return }
            if (bReady.contains(x, y)) { input.commands.add(Input.READY); return }
            if (bClose.contains(x, y)) { game.buyOpen = false; return }
        }
        when {
            bMenu.contains(x, y) -> {
                settingsOpen = true
                game.paused = true
                input.fire = false
                input.moveX = 0f
                input.moveY = 0f
                return
            }
            game.phase == Game.BUY && bBuy.contains(x, y) -> { game.buyOpen = !game.buyOpen; return }
            inCircle(x, y, fireX, fireY, fireR) || inCircle(x, y, fire2X, fire2Y, fire2R) -> {
                roles[id] = ROLE_FIRE
                input.fire = true
                return
            }
            bAim.contains(x, y) -> { input.aim = !input.aim; return }
            bCrouch.contains(x, y) -> { input.crouch = !input.crouch; return }
            bJump.contains(x, y) -> { input.commands.add(Input.JUMP); return }
            bReload.contains(x, y) -> { input.commands.add(Input.RELOAD); return }
            bSwap.contains(x, y) -> { input.commands.add(Input.SWAP); return }
        }
        if (x < vw * 0.42f && y > 250f && !joyOn) {
            roles[id] = ROLE_JOY
            joyOn = true
            joyX = x
            joyY = y
            joyKx = x
            joyKy = y
        } else {
            roles[id] = ROLE_LOOK
        }
    }

    private fun move(id: Int, x: Float, y: Float) {
        val role = roles[id] ?: return
        val lx = lastX[id] ?: x
        val ly = lastY[id] ?: y
        lastX[id] = x
        lastY[id] = y
        when (role) {
            ROLE_JOY -> {
                var dx = x - joyX
                var dy = y - joyY
                val d = hypot(dx, dy)
                val maxR = 110f
                if (d > maxR) {
                    // Parmak uzaklaşınca taban peşinden gelir
                    joyX += dx * (1f - maxR / d)
                    joyY += dy * (1f - maxR / d)
                    dx = x - joyX
                    dy = y - joyY
                }
                joyKx = x
                joyKy = y
                input.moveX = dx / maxR
                input.moveY = dy / maxR
            }
            ROLE_LOOK -> input.look(x - lx, y - ly)
            ROLE_FIRE -> {
                if (id !in fireLooking) {
                    val ox = downX[id] ?: x
                    val oy = downY[id] ?: y
                    if (hypot(x - ox, y - oy) > 14f) fireLooking.add(id)
                }
                if (id in fireLooking) input.look(x - lx, y - ly)
            }
            ROLE_SLIDER, ROLE_SLIDER + 1 -> setSlider(role - ROLE_SLIDER, x)
        }
    }

    private fun up(id: Int) {
        when (roles.remove(id)) {
            ROLE_JOY -> {
                joyOn = false
                input.moveX = 0f
                input.moveY = 0f
            }
            ROLE_FIRE -> if (!roles.containsValue(ROLE_FIRE)) input.fire = false
        }
        lastX.remove(id)
        lastY.remove(id)
        downX.remove(id)
        downY.remove(id)
        fireLooking.remove(id)
    }

    private fun setSlider(k: Int, x: Float) {
        val r = sliders[k]
        val f = ((x - r.left) / r.width()).coerceIn(0f, 1f)
        val v = ((SENS_MIN + f * (SENS_MAX - SENS_MIN)) * 20f).toInt() / 20f
        if (k == 0) game.lookSens = v else game.aimSens = v
        prefs.edit().putFloat(if (k == 0) "bakma" else "nisan", v).apply()
    }

    private fun closeSettings() {
        settingsOpen = false
        game.paused = false
    }

    private fun drawSettings(c: Canvas) {
        fill.color = Color.argb(235, 18, 20, 26)
        c.drawRoundRect(vw / 2f - 450f, 130f, vw / 2f + 450f, 800f, 24f, 24f, fill)
        c.drawText("AYARLAR", vw / 2f, 200f, big)
        val labels = arrayOf("Bakma hassasiyeti", "Nişan / dürbün hassasiyeti")
        val vals = floatArrayOf(game.lookSens, game.aimSens)
        for (k in 0..1) {
            val r = sliders[k]
            text.textAlign = Paint.Align.LEFT
            c.drawText(labels[k], r.left, r.top - 22f, text)
            text.textAlign = Paint.Align.RIGHT
            c.drawText("%.2f".format(vals[k]), r.right, r.top - 22f, text)
            text.textAlign = Paint.Align.CENTER
            fill.color = Color.argb(160, 90, 90, 100)
            c.drawRoundRect(r.left, r.centerY() - 8f, r.right, r.centerY() + 8f, 8f, 8f, fill)
            val f = (vals[k] - SENS_MIN) / (SENS_MAX - SENS_MIN)
            fill.color = Color.rgb(90, 180, 255)
            c.drawRoundRect(r.left, r.centerY() - 8f, r.left + r.width() * f, r.centerY() + 8f, 8f, 8f, fill)
            fill.color = Color.WHITE
            c.drawCircle(r.left + r.width() * f, r.centerY(), 26f, fill)
        }
        small.textAlign = Paint.Align.CENTER
        c.drawText("Düşük değer: daha yavaş ve hassas nişan. 1.00 varsayılan.", vw / 2f, 640f, small)
        button(c, bResume, if (game.phase == Game.MENU) "TAMAM" else "DEVAM", Color.argb(220, 40, 120, 60), 32f)
        if (game.phase != Game.MENU) button(c, bQuit, "MAÇTAN ÇIK", Color.argb(220, 150, 40, 40), 30f)
    }

    // ================= Çizim =================

    override fun onDraw(c: Canvas) {
        c.save()
        c.scale(scale, scale)
        when (game.phase) {
            Game.MENU -> drawMenu(c)
            Game.MATCH_END -> {
                drawTop(c)
                drawMatchEnd(c)
            }
            else -> drawPlay(c)
        }
        if (settingsOpen) drawSettings(c)
        c.restore()
        postInvalidateOnAnimation()
    }

    private fun button(c: Canvas, r: RectF, label: String, color: Int, size: Float = 30f) {
        fill.color = color
        c.drawRoundRect(r, 18f, 18f, fill)
        c.drawRoundRect(r, 18f, 18f, stroke)
        small.textSize = size
        c.drawText(label, r.centerX(), r.centerY() + size * 0.36f, small)
        small.textSize = 26f
    }

    private fun drawMenu(c: Canvas) {
        c.drawColor(Color.argb(120, 0, 0, 0))
        big.textSize = 92f
        c.drawText("KAFE ÇATIŞMA", vw / 2f, 210f, big)
        big.textSize = 64f
        c.drawText("İnternet kafede birebir çatışma  •  5 roundu ilk alan kazanır", vw / 2f, 280f, small)
        c.drawText("Zorluk seç:", vw / 2f, 385f, text)
        val names = arrayOf("KOLAY", "ORTA", "ZOR")
        val cols = intArrayOf(Color.argb(220, 40, 120, 60), Color.argb(220, 170, 120, 30), Color.argb(220, 160, 40, 40))
        for (i in 0..2) button(c, menuBtns[i], names[i], cols[i], 40f)
        button(c, bSettings, "AYARLAR", Color.argb(200, 50, 55, 70), 32f)
        small.textAlign = Paint.Align.CENTER
        c.drawText("Sol taraf: yürü   •   Sağ taraf: bak   •   ATEŞ'e basılı tutup kaydırarak hem ateş et hem nişan al", vw / 2f, 885f, small)
    }

    private fun drawTop(c: Canvas) {
        val w = 420f
        fill.color = Color.argb(150, 0, 0, 0)
        c.drawRoundRect(vw / 2f - w / 2f, 12f, vw / 2f + w / 2f, 110f, 16f, 16f, fill)
        text.color = Color.rgb(120, 200, 255)
        c.drawText("SEN ${game.pScore}", vw / 2f - 120f, 58f, text)
        text.color = Color.rgb(255, 120, 110)
        c.drawText("${game.bScore} RAKİP", vw / 2f + 120f, 58f, text)
        text.color = Color.WHITE
        val t = max(0f, game.phaseT).toInt()
        val time = when (game.phase) {
            Game.BUY -> "Satın alma: $t"
            Game.LIVE -> "%d:%02d".format(t / 60, t % 60)
            else -> ""
        }
        c.drawText("—", vw / 2f, 58f, text)
        c.drawText(time, vw / 2f, 98f, small)
    }

    private fun drawPlay(c: Canvas) {
        val p = game.player
        val w = p.weapon
        val scoped = game.aiming && w.scope && p.alive

        if (scoped) drawScope(c)
        // Vurulma: ekran kenarları kızarır, saldırganın yönünde ok
        if (game.hurtT > 0f) {
            val a = (game.hurtT / 0.6f).coerceIn(0f, 1f)
            fill.color = Color.argb((110 * a).toInt(), 200, 0, 0)
            c.drawRect(0f, 0f, vw, 900f, fill)
            val ang = game.hurtAngle
            c.save()
            c.translate(vw / 2f, 450f)
            c.rotate(Math.toDegrees(ang.toDouble()).toFloat())
            fill.color = Color.argb((230 * a).toInt(), 255, 40, 30)
            val path = Path()
            path.moveTo(0f, -260f)
            path.lineTo(-40f, -200f)
            path.lineTo(40f, -200f)
            path.close()
            c.drawPath(path, fill)
            c.restore()
        }
        if (p.hp in 0.1f..30f) {
            fill.color = Color.argb(50, 160, 0, 0)
            c.drawRect(0f, 0f, vw, 900f, fill)
        }

        if (p.alive && !scoped) drawCrosshair(c)
        if (game.hitMark > 0f) {
            cross.color = if (game.hitHead) Color.rgb(255, 60, 50) else Color.WHITE
            cross.strokeWidth = 4f
            val cx = vw / 2f
            val cy = 450f
            for (sx in intArrayOf(-1, 1)) for (sy in intArrayOf(-1, 1)) {
                c.drawLine(cx + sx * 12f, cy + sy * 12f, cx + sx * 26f, cy + sy * 26f, cross)
            }
            cross.strokeWidth = 3f
        }

        drawTop(c)
        drawMiniMap(c)
        button(c, bMenu, "AYAR", Color.argb(150, 30, 30, 35))

        // Can ve para
        fill.color = Color.argb(150, 0, 0, 0)
        c.drawRoundRect(20f, 820f, 330f, 885f, 14f, 14f, fill)
        fill.color = if (p.hp > 50f) Color.rgb(90, 210, 110) else if (p.hp > 25f) Color.rgb(230, 180, 50) else Color.rgb(230, 60, 50)
        c.drawRect(36f, 862f, 36f + 280f * p.hp / 100f, 874f, fill)
        text.textAlign = Paint.Align.LEFT
        c.drawText("✚ ${p.hp.toInt()}", 36f, 855f, text)
        text.color = Color.rgb(140, 230, 140)
        c.drawText("$${p.money}", 190f, 855f, text)
        text.color = Color.WHITE

        // Mermi
        text.textAlign = Paint.Align.RIGHT
        val ammo = if (p.reloadT > 0f) "DOLDURULUYOR" else "${p.mag[p.slot]} / ${p.reserve[p.slot]}"
        c.drawText(ammo, vw - 330f, 860f, text)
        small.textAlign = Paint.Align.RIGHT
        c.drawText(w.name, vw - 330f, 820f, small)
        small.textAlign = Paint.Align.CENTER
        text.textAlign = Paint.Align.CENTER

        // Joystick
        if (joyOn) {
            fill.color = Color.argb(60, 255, 255, 255)
            c.drawCircle(joyX, joyY, 110f, fill)
            fill.color = Color.argb(150, 255, 255, 255)
            c.drawCircle(joyKx.coerceIn(joyX - 110f, joyX + 110f), joyKy.coerceIn(joyY - 110f, joyY + 110f), 50f, fill)
        } else {
            fill.color = Color.argb(35, 255, 255, 255)
            c.drawCircle(220f, 650f, 110f, fill)
            c.drawText("YÜRÜ", 220f, 662f, small)
        }

        // Düğmeler
        val firing = input.fire
        fill.color = if (firing) Color.argb(220, 230, 60, 40) else Color.argb(170, 190, 40, 30)
        c.drawCircle(fireX, fireY, fireR, fill)
        c.drawCircle(fireX, fireY, fireR, stroke)
        c.drawText("ATEŞ", fireX, fireY + 12f, text)
        fill.color = Color.argb(120, 190, 40, 30)
        c.drawCircle(fire2X, fire2Y, fire2R, fill)
        c.drawCircle(fire2X, fire2Y, fire2R, stroke)
        c.drawText("ATEŞ", fire2X, fire2Y + 10f, small)
        button(c, bAim, if (w.scope) "DÜRBÜN" else "NİŞAN", if (input.aim) Color.argb(200, 40, 140, 70) else Color.argb(140, 30, 30, 35), 26f)
        button(c, bCrouch, "EĞİL", if (input.crouch) Color.argb(200, 40, 140, 70) else Color.argb(140, 30, 30, 35), 26f)
        button(c, bJump, "ZIPLA", Color.argb(140, 30, 30, 35), 26f)
        button(c, bReload, "DOLDUR", Color.argb(140, 30, 30, 35), 24f)
        val other = if (p.slot == 1) "Tabanca" else (p.primary?.name ?: "—")
        button(c, bSwap, "⇄ $other", Color.argb(140, 30, 30, 35), 26f)

        if (game.phase == Game.BUY) {
            if (game.buyOpen) drawBuy(c) else button(c, bBuy, "SATIN AL", Color.argb(210, 40, 120, 60), 32f)
        }
        if (!p.alive) {
            big.color = Color.rgb(255, 90, 80)
            c.drawText("ÖLDÜN", vw / 2f, 360f, big)
            big.color = Color.WHITE
        }
        if (game.messageT > 0f) {
            text.alpha = (255 * min(1f, game.messageT)).toInt()
            c.drawText(game.message, vw / 2f, 200f, text)
            text.alpha = 255
        }
    }

    private fun drawCrosshair(c: Canvas) {
        val cx = vw / 2f
        val cy = 450f
        val gap = 8f + game.spreadNow * 7f
        cross.color = Color.rgb(120, 255, 140)
        c.drawLine(cx - gap - 16f, cy, cx - gap, cy, cross)
        c.drawLine(cx + gap, cy, cx + gap + 16f, cy, cross)
        c.drawLine(cx, cy - gap - 16f, cx, cy - gap, cross)
        c.drawLine(cx, cy + gap, cx, cy + gap + 16f, cross)
        c.drawCircle(cx, cy, 2f, cross)
    }

    private val scopePath = Path()

    private fun drawScope(c: Canvas) {
        val cx = vw / 2f
        val cy = 450f
        val r = 420f
        scopePath.reset()
        scopePath.fillType = Path.FillType.EVEN_ODD
        scopePath.addRect(0f, 0f, vw, 900f, Path.Direction.CW)
        scopePath.addCircle(cx, cy, r, Path.Direction.CW)
        fill.color = Color.BLACK
        c.drawPath(scopePath, fill)
        cross.color = Color.BLACK
        cross.strokeWidth = 2f
        c.drawLine(cx - r, cy, cx + r, cy, cross)
        c.drawLine(cx, cy - r, cx, cy + r, cross)
        cross.strokeWidth = 3f
        stroke.color = Color.BLACK
        stroke.strokeWidth = 8f
        c.drawCircle(cx, cy, r, stroke)
        stroke.strokeWidth = 3f
        stroke.color = Color.argb(200, 255, 255, 255)
    }

    private fun drawBuy(c: Canvas) {
        val p = game.player
        fill.color = Color.argb(225, 18, 20, 26)
        c.drawRoundRect(vw / 2f - 450f, 120f, vw / 2f + 450f, 780f, 24f, 24f, fill)
        c.drawText("SATIN AL  •  Paran: $${p.money}", vw / 2f, 170f, text)
        for (i in buyRows.indices) {
            val w = Weapons.all[i]
            val r = buyRows[i]
            val owned = (w.slot == 0) || p.primary === w
            val can = owned || p.money >= w.price
            fill.color = when {
                owned && ((w.slot == 0 && p.slot == 0) || (w.slot == 1 && p.slot == 1)) -> Color.argb(220, 40, 120, 70)
                can -> Color.argb(200, 45, 50, 62)
                else -> Color.argb(160, 50, 30, 30)
            }
            c.drawRoundRect(r, 14f, 14f, fill)
            text.textAlign = Paint.Align.LEFT
            c.drawText(w.name, r.left + 24f, r.centerY() + 2f, text)
            small.textAlign = Paint.Align.LEFT
            small.textSize = 22f
            c.drawText(w.desc, r.left + 230f, r.centerY() + 8f, small)
            small.textSize = 26f
            text.textAlign = Paint.Align.RIGHT
            text.color = if (can) Color.rgb(140, 230, 140) else Color.rgb(230, 110, 100)
            c.drawText(if (owned) "SENDE" else "$${w.price}", r.right - 24f, r.centerY() + 12f, text)
            text.color = Color.WHITE
            text.textAlign = Paint.Align.CENTER
            small.textAlign = Paint.Align.CENTER
        }
        button(c, bClose, "KAPAT", Color.argb(200, 60, 60, 66), 30f)
        button(c, bReady, "HAZIRIM, BAŞLA", Color.argb(220, 170, 60, 40), 30f)
    }

    private fun drawMatchEnd(c: Canvas) {
        fill.color = Color.argb(170, 0, 0, 0)
        c.drawRect(0f, 0f, vw, 900f, fill)
        val win = game.pScore > game.bScore
        big.color = if (win) Color.rgb(120, 230, 140) else Color.rgb(255, 100, 90)
        c.drawText(if (win) "MAÇI KAZANDIN!" else "MAÇI KAYBETTİN", vw / 2f, 360f, big)
        big.color = Color.WHITE
        c.drawText("Skor: ${game.pScore} - ${game.bScore}   •   Vuruşların: ${game.player.kills}", vw / 2f, 450f, text)
        button(c, endBtns[0], "TEKRAR OYNA", Color.argb(220, 40, 120, 60), 34f)
        button(c, endBtns[1], "MENÜ", Color.argb(200, 60, 60, 66), 34f)
    }

    /** Sol üstte haritanın kuşbakışı: duvarlar, sen (mavi ok) ve duyduğun / gördüğün rakip (kırmızı). */
    private fun drawMiniMap(c: Canvas) {
        val k = 10f
        val ox = 20f
        val oy = 95f
        val world = game.world
        fill.color = Color.argb(130, 0, 0, 0)
        c.drawRect(ox, oy, ox + world.W * k, oy + world.D * k, fill)
        fill.color = Color.argb(200, 200, 200, 200)
        for (b in world.solids) {
            if (b.y1 - b.y0 < 0.6f || b.y0 > 1.5f) continue
            if (b.y1 > 2.5f) fill.color = Color.argb(220, 210, 210, 210) else fill.color = Color.argb(110, 160, 160, 160)
            c.drawRect(ox + b.x0 * k, oy + b.z0 * k, ox + b.x1 * k, oy + b.z1 * k, fill)
        }
        val p = game.player
        c.save()
        c.translate(ox + p.x * k, oy + p.z * k)
        c.rotate(Math.toDegrees(p.yaw.toDouble()).toFloat())
        fill.color = Color.rgb(80, 180, 255)
        val path = Path()
        path.moveTo(0f, -9f)
        path.lineTo(-6f, 6f)
        path.lineTo(6f, 6f)
        path.close()
        c.drawPath(path, fill)
        c.restore()
        if (game.botSeenT > 0f && game.bot.alive) {
            fill.color = Color.argb((255 * min(1f, game.botSeenT)).toInt(), 255, 60, 50)
            c.drawCircle(ox + game.bot.x * k, oy + game.bot.z * k, 6f, fill)
        }
        // bak yönünü gösteren küçük koni çizgisi
        stroke.strokeWidth = 1.5f
        val yaw = p.yaw
        c.drawLine(ox + p.x * k, oy + p.z * k, ox + (p.x + sin(yaw) * 2.5f) * k, oy + (p.z - cos(yaw) * 2.5f) * k, stroke)
        stroke.strokeWidth = 3f
    }
}
