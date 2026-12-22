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
    private val JOY_CX = 220f
    private val JOY_CY = 650f
    private val JOY_R = 110f

    // Düğmeler (vw'ye göre her çizimde yerleşir)
    private var fireX = 0f
    private var fireY = 0f
    private val fireR = 100f
    private var fire2X = 0f
    private var fire2Y = 0f
    private val fire2R = 62f
    /** Yuvarlak, simgeli düğme. */
    private class Btn { var x = 0f; var y = 0f; var r = 50f; fun hit(px: Float, py: Float) = hypot(px - x, py - y) <= r + 12f }
    private val bAim = Btn()
    private val bCrouch = Btn()
    private val bJump = Btn()
    private val bReload = Btn()
    private val bNade = Btn()
    private val slotPrimary = RectF()
    private val slotPistol = RectF()
    private val bBuy = RectF()
    private val bMenu = RectF(18f, 12f, 98f, 88f)
    private val nadeRow = RectF()
    private val menuBtns = Array(3) { RectF() }
    private val teamBtns = Array(4) { RectF() }
    private val endBtns = Array(2) { RectF() }
    private val buyRows = Array(Weapons.all.size) { RectF() }
    private val bReady = RectF()
    private val bClose = RectF()

    private fun layout() {
        fireX = vw - 205f
        fireY = 615f
        fire2X = 120f
        fire2Y = 405f
        bAim.apply { x = vw - 105f; y = 400f; r = 58f }
        bNade.apply { x = vw - 250f; y = 330f; r = 54f }
        bReload.apply { x = vw - 375f; y = 590f; r = 52f }
        bJump.apply { x = vw - 92f; y = 815f; r = 58f }
        bCrouch.apply { x = vw - 238f; y = 830f; r = 54f }
        slotPrimary.set(vw / 2f - 320f, 752f, vw / 2f - 6f, 830f)
        slotPistol.set(vw / 2f + 6f, 752f, vw / 2f + 320f, 830f)
        bBuy.set(vw / 2f - 150f, 655f, vw / 2f + 150f, 730f)
        for (i in 0..2) menuBtns[i].set(vw / 2f - 220f, 445f + i * 108f, vw / 2f + 220f, 535f + i * 108f)
        for (i in 0..3) teamBtns[i].set(vw / 2f - 340f + i * 172f, 305f, vw / 2f - 180f + i * 172f, 375f)
        endBtns[0].set(vw / 2f - 330f, 600f, vw / 2f - 20f, 700f)
        endBtns[1].set(vw / 2f + 20f, 600f, vw / 2f + 330f, 700f)
        val pw = 900f
        for (i in buyRows.indices) buyRows[i].set(vw / 2f - pw / 2f + 30f, 186f + i * 84f, vw / 2f + pw / 2f - 30f, 262f + i * 84f)
        nadeRow.set(vw / 2f - pw / 2f + 30f, 186f + buyRows.size * 84f, vw / 2f + pw / 2f - 30f, 262f + buyRows.size * 84f)
        bReady.set(vw / 2f + 40f, 696f, vw / 2f + 400f, 770f)
        for (i in 0..1) sliders[i].set(vw / 2f - 380f, 300f + i * 170f, vw / 2f + 380f, 360f + i * 170f)
        bResume.set(vw / 2f + 30f, 680f, vw / 2f + 380f, 770f)
        bQuit.set(vw / 2f - 380f, 680f, vw / 2f - 30f, 770f)
        bSettings.set(vw / 2f - 220f, 780f, vw / 2f + 220f, 860f)
        bClose.set(vw / 2f - 400f, 696f, vw / 2f - 40f, 770f)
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
                for (k in 0..3) if (teamBtns[k].contains(x, y)) input.commands.add(Input.TEAM + k)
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
            if (nadeRow.contains(x, y)) { input.commands.add(Input.BUY + Input.BUY_GRENADE); return }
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
            bAim.hit(x, y) -> { input.aim = !input.aim; return }
            bCrouch.hit(x, y) -> { input.crouch = !input.crouch; return }
            bJump.hit(x, y) -> { input.commands.add(Input.JUMP); return }
            bReload.hit(x, y) -> { input.commands.add(Input.RELOAD); return }
            bNade.hit(x, y) -> { input.commands.add(Input.GRENADE); return }
            slotPrimary.contains(x, y) -> {
                input.commands.add(if (game.player.slot == 1) Input.FIRE_MODE else Input.SLOT_PRIMARY)
                return
            }
            slotPistol.contains(x, y) -> { input.commands.add(Input.SLOT_PISTOL); return }
        }
        if (x < vw * 0.42f && y > 250f && !joyOn) {
            roles[id] = ROLE_JOY
            // Joystick sabit yerinde durur; dokunulan yöne göre hemen yürünür
            joyOn = true
            joyX = JOY_CX
            joyY = JOY_CY
            joyKx = x
            joyKy = y
            val dx = x - joyX
            val dy = y - joyY
            val d = max(JOY_R, hypot(dx, dy))
            input.moveX = if (hypot(dx, dy) > 18f) dx / d else 0f
            input.moveY = if (hypot(dx, dy) > 18f) dy / d else 0f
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
                // Taban yerinden oynamaz; parmak dışarı taşsa da yön korunur
                val dx = x - joyX
                val dy = y - joyY
                val d = max(JOY_R, hypot(dx, dy))
                joyKx = x
                joyKy = y
                input.moveX = dx / d
                input.moveY = dy / d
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
        c.drawText("Mahallede takım çatışması  •  Takım boyunu ve zorluğu seç  •  5 roundu ilk alan kazanır", vw / 2f, 275f, small)
        for (i in 0..3) {
            val on = game.teamSize == i + 1
            button(c, teamBtns[i], "${i + 1}v${i + 1}", if (on) Color.argb(235, 40, 110, 200) else Color.argb(170, 50, 55, 70), 36f)
            if (on) {
                stroke.color = Color.WHITE
                c.drawRoundRect(teamBtns[i], 14f, 14f, stroke)
            }
        }
        c.drawText("Zorluk seç:", vw / 2f, 425f, text)
        val names = arrayOf("KOLAY", "ORTA", "ZOR")
        val cols = intArrayOf(Color.argb(220, 40, 120, 60), Color.argb(220, 170, 120, 30), Color.argb(220, 160, 40, 40))
        for (i in 0..2) button(c, menuBtns[i], names[i], cols[i], 40f)
        button(c, bSettings, "AYARLAR", Color.argb(200, 50, 55, 70), 32f)
        small.textAlign = Paint.Align.CENTER
        c.drawText("Sol: yürü  •  Sağ: bak  •  Mermi düğmesine basılı tutup kaydırarak ateş ederken nişan al  •  Silah kutusuna dokun: değiştir / tekli-otomatik", vw / 2f, 885f, small)
    }

    private fun drawTop(c: Canvas) {
        val w = 420f
        fill.color = Color.argb(150, 0, 0, 0)
        c.drawRoundRect(vw / 2f - w / 2f, 12f, vw / 2f + w / 2f, 110f, 16f, 16f, fill)
        text.color = Color.rgb(120, 200, 255)
        val solo = game.teamSize == 1
        c.drawText((if (solo) "SEN " else "TAKIM ") + game.pScore, vw / 2f - 120f, 58f, text)
        text.color = Color.rgb(255, 120, 110)
        c.drawText("${game.bScore} RAKİP", vw / 2f + 120f, 58f, text)
        if (!solo && game.phase != Game.MENU) {
            small.textAlign = Paint.Align.CENTER
            small.color = Color.rgb(150, 210, 255)
            c.drawText("${game.aliveCount(0)} ayakta", vw / 2f - 120f, 98f, small)
            small.color = Color.rgb(255, 150, 140)
            c.drawText("${game.aliveCount(1)} ayakta", vw / 2f + 120f, 98f, small)
            small.color = Color.WHITE
        }
        text.color = Color.WHITE
        val t = max(0f, game.phaseT).toInt()
        val time = when (game.phase) {
            Game.BUY -> if (solo) "Satın alma: $t" else "$t sn"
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
            val path = tmpPath.also { it.reset() }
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

        // Nişan alınca artı kaybolur: hedef arpacıkla alınır
        if (p.alive && !scoped && !game.aiming) drawCrosshair(c)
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

        drawDamageTexts(c)
        drawTop(c)
        drawMiniMap(c)
        // Ayar (dişli) ve para
        fill.color = Color.argb(150, 20, 22, 28)
        c.drawCircle(bMenu.centerX(), bMenu.centerY(), 36f, fill)
        iconGear(c, bMenu.centerX(), bMenu.centerY(), 26f)
        text.textAlign = Paint.Align.LEFT
        text.color = Color.rgb(140, 230, 140)
        c.drawText("$${p.money}", 120f, 62f, text)
        text.color = Color.WHITE
        text.textAlign = Paint.Align.CENTER

        drawSlotsAndHealth(c)

        // Joystick: sabit yerinde
        val jx = JOY_CX
        val jy = JOY_CY
        var kx = jx
        var ky = jy
        if (joyOn) {
            val dx = joyKx - jx
            val dy = joyKy - jy
            val d = max(JOY_R, hypot(dx, dy))
            kx = jx + dx / d * JOY_R
            ky = jy + dy / d * JOY_R
        }
        fill.color = Color.argb(if (joyOn) 70 else 40, 255, 255, 255)
        c.drawCircle(jx, jy, 110f, fill)
        stroke.color = Color.argb(120, 255, 255, 255)
        c.drawCircle(jx, jy, 110f, stroke)
        fill.color = Color.argb(170, 255, 255, 255)
        for (k in 0 until 4) {
            c.save()
            c.translate(jx, jy)
            c.rotate(k * 90f)
            val tri = tmpPath.also { it.reset() }
            tri.moveTo(0f, -98f); tri.lineTo(-11f, -82f); tri.lineTo(11f, -82f); tri.close()
            c.drawPath(tri, fill)
            c.restore()
        }
        fill.color = Color.argb(if (joyOn) 200 else 120, 230, 230, 235)
        c.drawCircle(kx, ky, 48f, fill)
        stroke.color = Color.argb(200, 255, 255, 255)

        // Ateş düğmeleri (mermi simgesi)
        val firing = input.fire
        fill.color = if (firing) Color.argb(200, 70, 70, 76) else Color.argb(120, 20, 20, 24)
        c.drawCircle(fireX, fireY, fireR, fill)
        ring(c, fireX, fireY, fireR, if (firing) Color.rgb(255, 200, 80) else Color.argb(220, 255, 255, 255))
        iconBullet(c, fireX, fireY, 62f)
        fill.color = Color.argb(100, 20, 20, 24)
        c.drawCircle(fire2X, fire2Y, fire2R, fill)
        ring(c, fire2X, fire2Y, fire2R, Color.argb(200, 255, 200, 80))
        iconBullet(c, fire2X, fire2Y, 40f)

        roundBtn(c, bAim, input.aim)
        iconScope(c, bAim.x, bAim.y, 34f, w.scope)
        roundBtn(c, bReload, p.reloadT > 0f)
        iconReload(c, bReload.x, bReload.y, 30f, if (p.reloadT > 0f) 1f - p.reloadT / w.reload else -1f)
        roundBtn(c, bNade, false, p.grenades > 0)
        iconGrenade(c, bNade.x, bNade.y, 32f, p.grenades > 0)
        badge(c, bNade.x + 38f, bNade.y + 38f, p.grenades.toString())
        roundBtn(c, bCrouch, input.crouch)
        iconCrouch(c, bCrouch.x, bCrouch.y, 32f)
        roundBtn(c, bJump, false)
        iconJump(c, bJump.x, bJump.y, 34f)

        if (game.phase == Game.BUY) {
            if (game.buyOpen) drawBuy(c) else {
                button(c, bBuy, "      SATIN AL", Color.argb(210, 40, 120, 60), 32f)
                iconCart(c, bBuy.left + 62f, bBuy.centerY(), 26f)
            }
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

    // ================= Simgeler =================

    private val tmpPath = Path()
    private val arcRect = RectF()

    private val icon = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = Color.WHITE
    }

    private fun ring(c: Canvas, x: Float, y: Float, r: Float, color: Int) {
        stroke.color = color
        stroke.strokeWidth = 4f
        c.drawCircle(x, y, r, stroke)
        stroke.strokeWidth = 3f
        stroke.color = Color.argb(200, 255, 255, 255)
    }

    private fun roundBtn(c: Canvas, b: Btn, on: Boolean, enabled: Boolean = true) {
        fill.color = if (on) Color.argb(200, 40, 140, 70) else Color.argb(120, 20, 20, 24)
        c.drawCircle(b.x, b.y, b.r, fill)
        ring(c, b.x, b.y, b.r, if (enabled) Color.argb(200, 255, 255, 255) else Color.argb(90, 255, 255, 255))
    }

    private fun badge(c: Canvas, x: Float, y: Float, s: String) {
        fill.color = Color.rgb(230, 150, 40)
        c.drawCircle(x, y, 18f, fill)
        small.textSize = 24f
        small.textAlign = Paint.Align.CENTER
        c.drawText(s, x, y + 8f, small)
        small.textSize = 26f
    }

    /** Fişek: pirinç kovan, bakır çekirdek; 45 derece eğik. */
    private fun iconBullet(c: Canvas, x: Float, y: Float, s: Float) {
        c.save()
        c.translate(x, y)
        c.rotate(45f)
        val w = s * 0.32f
        fill.color = Color.rgb(212, 168, 70)
        c.drawRoundRect(-w / 2f, -s * 0.05f, w / 2f, s * 0.62f, 4f, 4f, fill)
        fill.color = Color.rgb(170, 130, 50)
        c.drawRect(-w / 2f - 2f, s * 0.54f, w / 2f + 2f, s * 0.62f, fill)
        fill.color = Color.rgb(196, 110, 70)
        val tip = tmpPath.also { it.reset() }
        tip.moveTo(-w / 2f, -s * 0.04f)
        tip.cubicTo(-w / 2f, -s * 0.42f, -w * 0.12f, -s * 0.62f, 0f, -s * 0.66f)
        tip.cubicTo(w * 0.12f, -s * 0.62f, w / 2f, -s * 0.42f, w / 2f, -s * 0.04f)
        tip.close()
        c.drawPath(tip, fill)
        fill.color = Color.argb(110, 255, 255, 255)
        c.drawRect(-w / 2f + 3f, 0f, -w / 2f + 7f, s * 0.5f, fill)
        c.restore()
    }

    /** Nişan / dürbün: daire ve artı. */
    private fun iconScope(c: Canvas, x: Float, y: Float, s: Float, scope: Boolean) {
        icon.strokeWidth = 4f
        icon.color = Color.WHITE
        c.drawCircle(x, y, s * 0.72f, icon)
        c.drawLine(x - s, y, x - s * 0.3f, y, icon)
        c.drawLine(x + s * 0.3f, y, x + s, y, icon)
        c.drawLine(x, y - s, x, y - s * 0.3f, icon)
        c.drawLine(x, y + s * 0.3f, x, y + s, icon)
        fill.color = if (scope) Color.rgb(255, 80, 70) else Color.WHITE
        c.drawCircle(x, y, 4f, fill)
    }

    /** Doldurma: dönen ok (doldururken ilerlemeyi gösterir) ve ortada şarjör. */
    private fun iconReload(c: Canvas, x: Float, y: Float, s: Float, progress: Float) {
        icon.strokeWidth = 5f
        icon.color = Color.WHITE
        val r = arcRect.also { it.set(x - s, y - s, x + s, y + s) }
        c.drawArc(r, -60f, 300f, false, icon)
        val ang = Math.toRadians(-60.0)
        val ax = x + s * kotlin.math.cos(ang).toFloat()
        val ay = y + s * kotlin.math.sin(ang).toFloat()
        val head = tmpPath.also { it.reset() }
        head.moveTo(ax + 12f, ay - 2f)
        head.lineTo(ax - 4f, ay - 12f)
        head.lineTo(ax - 6f, ay + 8f)
        head.close()
        fill.color = Color.WHITE
        c.drawPath(head, fill)
        if (progress >= 0f) {
            icon.color = Color.rgb(255, 200, 80)
            c.drawArc(r, -90f, 360f * progress, false, icon)
            icon.color = Color.WHITE
        }
        fill.color = Color.rgb(200, 200, 205)
        val m = tmpPath.also { it.reset() }
        m.moveTo(x - 8f, y - 13f); m.lineTo(x + 6f, y - 13f); m.lineTo(x + 10f, y + 14f); m.lineTo(x - 4f, y + 14f); m.close()
        c.drawPath(m, fill)
    }

    /** El bombası: yeşil gövde, kol ve pim halkası. */
    private fun iconGrenade(c: Canvas, x: Float, y: Float, s: Float, enabled: Boolean) {
        val a = if (enabled) 255 else 110
        fill.color = Color.argb(a, 92, 112, 62)
        c.drawOval(x - s * 0.55f, y - s * 0.35f, x + s * 0.55f, y + s * 0.85f, fill)
        icon.strokeWidth = 2.5f
        icon.color = Color.argb(a / 2, 30, 40, 20)
        c.drawLine(x - s * 0.5f, y + s * 0.25f, x + s * 0.5f, y + s * 0.25f, icon)
        c.drawLine(x, y - s * 0.3f, x, y + s * 0.8f, icon)
        fill.color = Color.argb(a, 150, 150, 155)
        c.drawRect(x - s * 0.22f, y - s * 0.6f, x + s * 0.22f, y - s * 0.3f, fill)
        icon.color = Color.argb(a, 190, 190, 195)
        icon.strokeWidth = 5f
        c.drawLine(x + s * 0.15f, y - s * 0.55f, x + s * 0.55f, y - s * 0.1f, icon)
        icon.strokeWidth = 3f
        c.drawCircle(x - s * 0.42f, y - s * 0.62f, s * 0.2f, icon)
        icon.color = Color.WHITE
    }

    /** Çömelmiş insan. */
    private fun iconCrouch(c: Canvas, x: Float, y: Float, s: Float) {
        icon.strokeWidth = 6f
        icon.color = Color.WHITE
        fill.color = Color.WHITE
        c.drawCircle(x + s * 0.1f, y - s * 0.62f, s * 0.2f, fill)
        val p = tmpPath.also { it.reset() }
        p.moveTo(x - s * 0.15f, y - s * 0.35f)   // omuz
        p.lineTo(x - s * 0.3f, y + s * 0.15f)    // kalça
        p.lineTo(x + s * 0.3f, y + s * 0.2f)     // diz
        p.lineTo(x + s * 0.15f, y + s * 0.75f)   // ayak
        c.drawPath(p, icon)
        c.drawLine(x - s * 0.15f, y - s * 0.25f, x + s * 0.5f, y - s * 0.2f, icon) // kol
        c.drawLine(x - s * 0.3f, y + s * 0.15f, x - s * 0.5f, y + s * 0.75f, icon)
    }

    /** Zıplayan insan ve yukarı ok. */
    private fun iconJump(c: Canvas, x: Float, y: Float, s: Float) {
        icon.strokeWidth = 6f
        icon.color = Color.WHITE
        fill.color = Color.WHITE
        c.drawCircle(x - s * 0.1f, y - s * 0.62f, s * 0.2f, fill)
        c.drawLine(x - s * 0.1f, y - s * 0.38f, x - s * 0.1f, y + s * 0.15f, icon)
        c.drawLine(x - s * 0.1f, y - s * 0.3f, x - s * 0.5f, y - s * 0.65f, icon)
        c.drawLine(x - s * 0.1f, y - s * 0.3f, x + s * 0.3f, y - s * 0.65f, icon)
        c.drawLine(x - s * 0.1f, y + s * 0.15f, x - s * 0.4f, y + s * 0.45f, icon)
        c.drawLine(x - s * 0.4f, y + s * 0.45f, x - s * 0.2f, y + s * 0.75f, icon)
        c.drawLine(x - s * 0.1f, y + s * 0.15f, x + s * 0.2f, y + s * 0.5f, icon)
        icon.strokeWidth = 4f
        c.drawLine(x + s * 0.62f, y + s * 0.6f, x + s * 0.62f, y - s * 0.2f, icon)
        val a = tmpPath.also { it.reset() }
        a.moveTo(x + s * 0.62f, y - s * 0.45f); a.lineTo(x + s * 0.42f, y - s * 0.15f); a.lineTo(x + s * 0.82f, y - s * 0.15f); a.close()
        c.drawPath(a, fill)
    }

    /** Ayar dişlisi. */
    private fun iconGear(c: Canvas, x: Float, y: Float, s: Float) {
        fill.color = Color.WHITE
        for (k in 0 until 8) {
            c.save()
            c.translate(x, y)
            c.rotate(k * 45f)
            c.drawRect(-s * 0.16f, -s, s * 0.16f, -s * 0.6f, fill)
            c.restore()
        }
        c.drawCircle(x, y, s * 0.72f, fill)
        fill.color = Color.argb(255, 40, 42, 50)
        c.drawCircle(x, y, s * 0.3f, fill)
    }

    /** Alışveriş arabası. */
    private fun iconCart(c: Canvas, x: Float, y: Float, s: Float) {
        icon.strokeWidth = 4f
        icon.color = Color.WHITE
        val p = tmpPath.also { it.reset() }
        p.moveTo(x - s, y - s * 0.7f)
        p.lineTo(x - s * 0.6f, y - s * 0.7f)
        p.lineTo(x - s * 0.3f, y + s * 0.35f)
        p.lineTo(x + s * 0.8f, y + s * 0.35f)
        p.lineTo(x + s, y - s * 0.4f)
        p.lineTo(x - s * 0.5f, y - s * 0.4f)
        c.drawPath(p, icon)
        fill.color = Color.WHITE
        c.drawCircle(x - s * 0.2f, y + s * 0.7f, s * 0.15f, fill)
        c.drawCircle(x + s * 0.65f, y + s * 0.7f, s * 0.15f, fill)
    }

    /** Alt ortada silah yuvaları (ateş biçimi ve mermi) ve büyük can çubuğu. */
    private fun drawSlotsAndHealth(c: Canvas) {
        val p = game.player
        val prim = p.primary
        for (k in 0..1) {
            val r = if (k == 0) slotPrimary else slotPistol
            val w = if (k == 0) prim else Weapons.pistol
            val active = (k == 0 && p.slot == 1) || (k == 1 && p.slot == 0)
            fill.color = if (active) Color.argb(170, 25, 27, 32) else Color.argb(110, 10, 10, 12)
            c.drawRect(r, fill)
            // üstteki ince çerçeve ve etkin yuvanın turuncu alt çizgisi
            stroke.color = Color.argb(if (active) 220 else 90, 255, 255, 255)
            stroke.strokeWidth = 2f
            c.drawRect(r, stroke)
            stroke.strokeWidth = 3f
            stroke.color = Color.argb(200, 255, 255, 255)
            if (active) {
                fill.color = Color.rgb(240, 160, 40)
                val segW = (r.width() - 8f) / 4f
                for (q in 0 until 4) c.drawRect(r.left + 4f + q * segW + 2f, r.bottom - 7f, r.left + 4f + (q + 1) * segW - 2f, r.bottom - 2f, fill)
            }
            if (w == null) {
                small.textAlign = Paint.Align.CENTER
                small.color = Color.argb(120, 255, 255, 255)
                c.drawText("Ana silah yok", r.centerX(), r.centerY() + 8f, small)
                small.color = Color.argb(230, 255, 255, 255)
                continue
            }
            val slot = if (k == 0) 1 else 0
            // Ateş biçimi: "Otomatik ››" veya "Tekli ›"
            val auto = w.auto && !p.singleMode
            val mode = when {
                w.pellets > 1 -> "Pompalı"
                w.scope -> "Tekli • Dürbün"
                auto -> "Otomatik  ⇄"
                w.auto -> "Tekli  ⇄"
                else -> "Tekli"
            }
            small.textAlign = Paint.Align.LEFT
            small.textSize = 24f
            small.color = if (active) Color.rgb(255, 210, 120) else Color.argb(180, 255, 255, 255)
            c.drawText(mode, r.left + 14f, r.top + 30f, small)
            small.color = Color.argb(230, 255, 255, 255)
            text.textAlign = Paint.Align.LEFT
            text.textSize = 30f
            c.drawText(w.name, r.left + 14f, r.bottom - 18f, text)
            text.textAlign = Paint.Align.RIGHT
            val ammo = if (active && p.reloadT > 0f) "DOLUYOR" else "${p.mag[slot]} / ${p.reserve[slot]}"
            text.color = if (p.mag[slot] == 0) Color.rgb(255, 110, 100) else Color.WHITE
            c.drawText(ammo, r.right - 14f, r.bottom - 18f, text)
            text.color = Color.WHITE
            text.textSize = 34f
            text.textAlign = Paint.Align.CENTER
            small.textSize = 26f
            small.textAlign = Paint.Align.CENTER
        }
        // Can çubuğu
        val l = slotPrimary.left
        val rr = slotPistol.right
        val top = 846f
        fill.color = Color.argb(150, 0, 0, 0)
        c.drawRect(l, top, rr, top + 26f, fill)
        val f = (p.hp / 100f).coerceIn(0f, 1f)
        fill.color = when {
            p.hp > 50f -> Color.rgb(240, 240, 240)
            p.hp > 25f -> Color.rgb(240, 190, 60)
            else -> Color.rgb(235, 60, 50)
        }
        if (game.hurtT > 0.4f) fill.color = Color.rgb(255, 90, 80)
        c.drawRect(l + 3f, top + 3f, l + 3f + (rr - l - 6f) * f, top + 23f, fill)
        text.textAlign = Paint.Align.RIGHT
        text.textSize = 34f
        text.color = if (p.hp > 25f) Color.WHITE else Color.rgb(255, 110, 100)
        c.drawText("✚ ${p.hp.toInt()}", l - 14f, top + 25f, text)
        text.color = Color.WHITE
        text.textAlign = Paint.Align.CENTER
    }

    // Hasar yazısı: boyutu sabit (her karede farklı boyut yazı önbelleğini doldurup oyunu takıltıyordu),
    // büyüme efekti tuvali ölçekleyerek yapılır; gölge yerine ucuz siyah kontur.
    private val dmgFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 46f
        typeface = Typeface.DEFAULT_BOLD
        textAlign = Paint.Align.CENTER
    }
    private val dmgEdge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 46f
        typeface = Typeface.DEFAULT_BOLD
        textAlign = Paint.Align.CENTER
        style = Paint.Style.STROKE
        strokeWidth = 5f
        color = Color.BLACK
    }

    /** Rakibin üstünde yükselip kaybolan hasar sayıları. */
    private fun drawDamageTexts(c: Canvas) {
        for (d in game.dmgTexts) {
            if (!d.visible) continue
            val a = (255 * (d.life / 0.4f).coerceIn(0f, 1f)).toInt()
            val pop = (if (d.head) 1.25f else 1f) * (1f + (d.life - 0.9f).coerceAtLeast(0f) * 2.5f)
            dmgFill.color = if (d.head) Color.rgb(255, 70, 60) else Color.rgb(255, 230, 120)
            dmgFill.alpha = a
            dmgEdge.alpha = a
            c.save()
            c.translate(d.sx, d.sy)
            c.scale(pop, pop)
            val s = d.amount.toString()
            c.drawText(s, 0f, 0f, dmgEdge)
            c.drawText(s, 0f, 0f, dmgFill)
            c.restore()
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
        c.drawRoundRect(vw / 2f - 450f, 116f, vw / 2f + 450f, 790f, 24f, 24f, fill)
        c.drawText("SATIN AL  •  Paran: $${p.money}", vw / 2f, 164f, text)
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
        run {
            val r = nadeRow
            val full = p.grenades >= 2
            val can = !full && p.money >= 300
            fill.color = if (can) Color.argb(200, 45, 50, 62) else Color.argb(160, 50, 30, 30)
            c.drawRoundRect(r, 14f, 14f, fill)
            iconGrenade(c, r.left + 50f, r.centerY(), 26f, true)
            text.textAlign = Paint.Align.LEFT
            c.drawText("El bombası", r.left + 90f, r.centerY() + 2f, text)
            small.textAlign = Paint.Align.LEFT
            small.textSize = 22f
            c.drawText("Sende: ${p.grenades} / 2   •   5 metreye kadar hasar verir", r.left + 290f, r.centerY() + 8f, small)
            small.textSize = 26f
            text.textAlign = Paint.Align.RIGHT
            text.color = if (can) Color.rgb(140, 230, 140) else Color.rgb(230, 110, 100)
            c.drawText(if (full) "DOLU" else "$300", r.right - 24f, r.centerY() + 12f, text)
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
        val k = min(10f, 290f / game.world.W)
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
        val path = tmpPath.also { it.reset() }
        path.moveTo(0f, -9f)
        path.lineTo(-6f, 6f)
        path.lineTo(6f, 6f)
        path.close()
        c.drawPath(path, fill)
        c.restore()
        for (f in game.fighters) {
            if (f === p || !f.alive) continue
            if (f.team == p.team) {
                // Takım arkadaşları hep görünür
                fill.color = Color.rgb(80, 230, 120)
                c.drawCircle(ox + f.x * k, oy + f.z * k, 5f, fill)
            } else if (f.seenT > 0f) {
                fill.color = Color.argb((255 * min(1f, f.seenT)).toInt(), 255, 60, 50)
                c.drawCircle(ox + f.x * k, oy + f.z * k, 6f, fill)
            }
        }
        // bak yönünü gösteren küçük koni çizgisi
        stroke.strokeWidth = 1.5f
        val yaw = p.yaw
        c.drawLine(ox + p.x * k, oy + p.z * k, ox + (p.x + sin(yaw) * 2.5f) * k, oy + (p.z - cos(yaw) * 2.5f) * k, stroke)
        stroke.strokeWidth = 3f
    }
}
