package com.kafecatisma.app

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs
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
    private val fontReady = Yazi.load(context)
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
        typeface = Yazi.bold
        textAlign = Paint.Align.CENTER
        setShadowLayer(4f, 0f, 2f, Color.BLACK)
    }
    private val small = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Yazi.thin
        color = Color.argb(230, 255, 255, 255)
        textSize = 26f
        textAlign = Paint.Align.CENTER
        setShadowLayer(3f, 0f, 1f, Color.BLACK)
    }
    private val big = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 64f
        typeface = Yazi.bold
        textAlign = Paint.Align.CENTER
        setShadowLayer(6f, 0f, 3f, Color.BLACK)
    }
    private val cross = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(120, 255, 140)
        strokeWidth = 3f
    }

    /** Ölüm mesajındaki silah simgeleri (araclar/build_icons.py): silah numarası; 5 el bombası, 11 sis, 12 flaş, 13 gaz; 14-16 sağlık malzemeleri; 17 yumruk, 18 kuru kafa, 19 araba. */
    private val icons = Array(25) { i -> context.assets.open("icons/w$i.png").use { android.graphics.BitmapFactory.decodeStream(it) } }
    private val iconRect = RectF()
    /** Silah kutularındaki renkli silah görüntüleri (araclar/build_silah_resim.py); ilk gerektiğinde yüklenir. */
    private val files = context.assets
    private val gunPics = HashMap<Int, Bitmap>()
    private fun gunPic(w: Weapon): Bitmap = gunPics.getOrPut(w.id + if (w.gold) 100 else 0) {
        files.open("silah/${w.id}${if (w.gold) "a" else ""}.png").use { android.graphics.BitmapFactory.decodeStream(it)!! }
    }
    /** Ateş biçimini değiştiren küçük düğmeler (kutuların üstünde, yalnız otomatik silahlarda). */
    private val chips = arrayOf(RectF(), RectF())
    /** Paraşüt türünün büyük haritası: açık mı, ekrandaki yeri, kapatma düğmesi ve adanın üstten görüntüsü. */
    private var mapOpen = false
    private var wasAir = false
    private val bigMap = RectF()
    private val miniArea = RectF(20f, 95f, 310f, 385f)
    private val islandPic: Bitmap by lazy { files.open("harita/ada_ust.jpg").use { android.graphics.BitmapFactory.decodeStream(it)!! } }
    private val PLACES = arrayOf("KÖY" to floatArrayOf(80f, 73f), "AMBAR" to floatArrayOf(80f, 34f), "ORMAN" to floatArrayOf(47f, 46f), "ÇİFTLİK" to floatArrayOf(36f, 71f), "KONTEYNER" to floatArrayOf(121f, 79f), "VERİCİ" to floatArrayOf(114f, 48f), "KARAKOL" to floatArrayOf(80f, 123f), "HARABE" to floatArrayOf(114f, 113f), "HELİKOPTER" to floatArrayOf(45f, 112f))
    private val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    // Dokunuşlar
    private val ROLE_JOY = 1
    private val ROLE_LOOK = 2
    private val ROLE_FIRE = 3
    private val ROLE_USE = 4
    private val ROLE_BAG = 5
    private val ROLE_SLIDER = 10
    private val downX = HashMap<Int, Float>()
    private val downY = HashMap<Int, Float>()
    /** Ateş düğmesine basan parmak biraz kaymadan bakışı çevirmez (basarken nişan kaymasın). */
    private val fireLooking = HashSet<Int>()
    private val prefs = context.getSharedPreferences("ayarlar", Context.MODE_PRIVATE)
    private var settingsOpen = false
    private val bBuzz = RectF()
    private val bMusic = RectF()
    private var musicOn = true
    private var musicK = 0f
    private var musicAt = 0L
    /** Lobi müziğinin sesi (0..1): menüde yavaşça açılır, maç yüklenirken kısılır. */
    var onMusic: ((Float) -> Unit)? = null
    private fun music() {
        val now = System.nanoTime()
        val dt = if (musicAt == 0L) 0f else min(0.1f, (now - musicAt) / 1e9f)
        musicAt = now
        val on = musicOn && game.phase == Game.MENU && menu.introT < 0f && game.loading <= 0 && !game.netWait
        val k = if (on) min(1f, musicK + dt / 2.5f) else max(0f, musicK - dt / 0.8f)
        if (k == musicK && k == 0f) return
        musicK = k
        onMusic?.invoke(k)
    }
    private val career = game.career ?: Career(object : Career.Store {
        override fun get(key: String, def: Float) = prefs.getFloat(key, def)
        override fun put(values: Map<String, Float>) { val e = prefs.edit(); for ((k, v) in values) e.putFloat(k, v); e.apply() }
    }).also { game.career = it }
    val careerView = CareerView(context, game, career)
    val menu = Menu(context, game, prefs, careerView).also { it.onSettings = { settingsOpen = true } }
    private val sliders = Array(2) { RectF() }
    private val bResume = RectF()
    private val bQuit = RectF()
    private val SENS_MIN = 0.2f
    private val SENS_MAX = 2.5f

    init {
        game.lookSens = prefs.getFloat("bakma", 1f)
        game.aimSens = prefs.getFloat("nisan", 1f)
        game.buzzOn = prefs.getFloat("titresim", 1f) > 0.5f
        musicOn = prefs.getFloat("muzik", 1f) > 0.5f
        game.thirdPerson = prefs.getFloat("sahis3", 1f) > 0.5f
        for (w in Weapons.all) game.myOptic[w.id] = prefs.getFloat("durbun_${w.id}", game.myOptic[w.id].toFloat()).toInt().coerceIn(-1, 5)
        game.autoTake = prefs.getFloat("top_acik", 1f) > 0.5f
        for (i in game.limits.indices) game.limits[i] = prefs.getFloat(Hayatta.LIMIT_KEYS[i], Hayatta.LIMIT_START[i].toFloat()).toInt().coerceIn(0, Hayatta.LIMIT_TOP[i])
        game.onOptic = { id, k -> prefs.edit().putFloat("durbun_$id", k.toFloat()).apply() }
    }
    private val roles = HashMap<Int, Int>()
    private val lastX = HashMap<Int, Float>()
    private val lastY = HashMap<Int, Float>()
    private var joyX = 0f
    private var joyY = 0f
    private var joyKx = 0f
    private var joyKy = 0f
    private var joyOn = false
    private val JOY_R = 110f

    /** Yeri oyuncu tarafından değiştirilebilen düğme: merkez (x, y), yarım genişlik ve yükseklik. */
    private class Btn(val key: String, val label: String, val hw: Float, val hh: Float = hw) {
        var x = 0f
        var y = 0f
        val r get() = hw
        fun hit(px: Float, py: Float) =
            if (hw == hh) hypot(px - x, py - y) <= hw + 12f else kotlin.math.abs(px - x) <= hw && kotlin.math.abs(py - y) <= hh
        fun touches(o: Btn): Boolean =
            if (hw == hh && o.hw == o.hh) hypot(o.x - x, o.y - y) < hw + o.hw
            else kotlin.math.abs(o.x - x) < hw + o.hw && kotlin.math.abs(o.y - y) < hh + o.hh
    }
    private val bFire = Btn("ates", "Ateş", 100f)
    private val bFire2 = Btn("ates2", "2. ateş", 62f)
    private val bAim = Btn("nisan", "Nişan", 58f)
    private val bCrouch = Btn("comel", "Çömel", 54f)
    private val bProne = Btn("yat", "Yere yat", 54f)
    private val bPeekL = Btn("egilsol", "Sola eğil", 40f)
    private val bPeekR = Btn("egilsag", "Sağa eğil", 40f)
    private val bJump = Btn("zipla", "Zıpla", 58f)
    private val bReload = Btn("doldur", "Doldur", 52f)
    private val bNade = Btn("bomba", "Bomba", 54f)
    private val bKnife = Btn("bicak", "Bıçak", 46f)
    private val bCancel = Btn("iptal", "Bomba iptal", 58f)
    private val bUse = Btn("kur", "Kur / imha", 68f)
    private val bPick = Btn("al", "Yerden al", 64f)
    private val bCar = Btn("arac", "Bin / in", 58f)
    private val bDoor = Btn("kapi", "Kapıyı kapat", 40f)
    private val bJoy = Btn("joystick", "Yürüme", 110f)
    private val bScore = Btn("tablo", "Tablo", 36f)
    private val bSlot1 = Btn("silah1", "Ana silah", 157f, 39f)
    private val bSlot2 = Btn("silah2", "Tabanca", 157f, 39f)
    /** Paraşüt türü: tek sağlık düğmesi (üstündeki ok bütün malzemeleri açar), çanta ve 1. / 3. şahıs düğmesi. */
    private val bMed = Btn("ilac", "Sağlık", 48f)
    private val bBag = Btn("canta", "Çanta", 48f)
    private val bView = Btn("kamera", "1. / 3. şahıs", 36f)
    private val bMove = Btn("hareket", "Hareketler", 36f)
    private val moveCells = Array(Career.MOVES.size) { RectF() }
    private var moveOpen = false
    private var medOpen = false
    private var bagOpen = false
    /** Sağlık düğmesinin gösterdiği malzeme: en son kullanılan. */
    private var medLast = Hava.BANDAGE
    private val medArrow = RectF()
    private val bagRect = RectF(24f, 104f, 704f, 780f)
    private val bagScopes = Array(6) { RectF() }
    private val bagFits = Array(2) { RectF() }
    /** Takılmak üzere seçilen dürbün (-1: yok) ve çantadaki kısa uyarı. */
    private var bagPick = -1
    private var bagNote = ""
    private var bagNoteAt = 0L
    private val bagTop get() = if (game.hava) 104f else 416f
    private val bagMeds = Array(3) { RectF() }
    private val bagItems = Array(3) { RectF() }
    private val bagPics = HashMap<String, Bitmap>()
    private fun bagPic(n: String): Bitmap = bagPics.getOrPut(n) { files.open("canta/$n.png").use { android.graphics.BitmapFactory.decodeStream(it)!! } }
    private val bBuy = Btn("satinal", "Satın al", 150f, 37f)
    /** Dokunuşta öncelik sırası; joystick en altta. */
    private val ctl = arrayOf(bScore, bBuy, bFire, bFire2, bAim, bCrouch, bProne, bPeekL, bPeekR, bJump, bReload, bNade, bKnife, bCancel, bUse, bPick, bCar, bDoor, bMed, bBag, bView, bMove, bSlot1, bSlot2, bJoy)
    private val slotPrimary = RectF()
    private val slotPistol = RectF()
    private val buyRect = RectF()
    /** Herkes tek türünde ölüyken silah seçme düğmesi. */
    private val deadBuy = RectF()

    // Düğme yeri düzenleme
    private var editOpen = false
    private var drag: Btn? = null
    private var dragId = -1
    private var dragDX = 0f
    private var dragDY = 0f
    private val bEdit = RectF()
    private val bAuto = RectF()
    private var autoOpen = false
    private val bEditOk = RectF()
    private val bEditReset = RectF()
    private var scoreOpen = false
    private val bPrev = RectF()
    private val bNext = RectF()
    private val bMenu = RectF(18f, 12f, 98f, 88f)
    /** Üst köşedeki ayar ve para alanı: düğmeler buraya taşınamaz. */
    private val menuZone = RectF(0f, 0f, 250f, 92f)
    private val nadeRows = Array(3) { RectF() }
    private val endBtns = Array(2) { RectF() }
    private val buyRows = Array(Weapons.shop.size) { RectF() }
    private val bReady = RectF()
    private val bClose = RectF()

    private fun layout() {
        defaults()
        for (b in ctl) {
            val px = prefs.getFloat("yer_${b.key}_x", -1f)
            val py = prefs.getFloat("yer_${b.key}_y", -1f)
            // Zıplama eskiden sağ alt köşedeydi: yerini hiç değiştirmemiş olanda köşe yatma düğmesine kalır
            if (b === bJump && abs(px * vw - vw + 92f) < 6f && abs(py - 815f) < 6f || b === bCrouch && abs(px * vw - vw + 238f) < 6f && abs(py - 830f) < 6f) continue
            if (px >= 0f && py >= 0f) { b.x = px * vw; b.y = py; keepInside(b) }
        }
        // Oyuncu düğmelerini taşıdıysa sonradan eklenenler onların üstüne binmesin: en yakın boş yere geçer
        freeSpot(bProne)
        freeSpot(bPeekL)
        freeSpot(bPeekR)
        // Boş yer ararken yer değiştirmesinler: sol hep soldadır
        if (bPeekL.x > bPeekR.x && prefs.getFloat("yer_egilsol_x", -1f) < 0f) { val x = bPeekL.x; val y = bPeekL.y; put(bPeekL, bPeekR.x, bPeekR.y); put(bPeekR, x, y) }
        freeSpot(bUse)
        freeSpot(bKnife)
        freeSpot(bPick)
        freeSpot(bCar)
        freeSpot(bDoor)
        freeSpot(bMed)
        freeSpot(bBag)
        freeSpot(bView)
        freeSpot(bMove)
        for (i in moveCells.indices) { val x = vw / 2f - 446f + (i % 5) * 182f; val y = 226f + (i / 5) * 214f; moveCells[i].set(x, y, x + 164f, y + 164f) }
        syncRects()
        sv.layout(vw)
        menu.layout(vw)
        deadBuy.set(vw / 2f - 190f, 790f, vw / 2f + 190f, 866f)
        bPrev.set(vw / 2f - 330f, 790f, vw / 2f - 20f, 866f)
        bNext.set(vw / 2f + 20f, 790f, vw / 2f + 330f, 866f)
        bBuzz.set(vw / 2f + 212f, 152f, vw / 2f + 434f, 214f)
        bMusic.set(vw / 2f - 434f, 152f, vw / 2f - 212f, 214f)
        bEdit.set(vw / 2f - 434f, 548f, vw / 2f - 8f, 618f)
        bAuto.set(vw / 2f + 8f, 548f, vw / 2f + 434f, 618f)
        bEditOk.set(vw / 2f - 310f, 12f, vw / 2f - 10f, 88f)
        bEditReset.set(vw / 2f + 10f, 12f, vw / 2f + 310f, 88f)
        endBtns[0].set(vw / 2f - 330f, 770f, vw / 2f - 20f, 860f)
        endBtns[1].set(vw / 2f + 20f, 770f, vw / 2f + 330f, 860f)
        // Satın alma: iki sütun silah, altta üç bomba
        for (i in buyRows.indices) {
            val x = vw / 2f + if (i % 2 == 0) -600f else 6f
            buyRows[i].set(x, 178f + i / 2 * 104f, x + 594f, 274f + i / 2 * 104f)
        }
        for (i in 0..2) nadeRows[i].set(vw / 2f - 600f + i * 402f, 602f, vw / 2f - 204f + i * 402f, 684f)
        bReady.set(vw / 2f + 40f, 696f, vw / 2f + 400f, 770f)
        for (i in 0..1) sliders[i].set(vw / 2f - 380f, 285f + i * 145f, vw / 2f + 380f, 345f + i * 145f)
        bResume.set(vw / 2f + 30f, 680f, vw / 2f + 380f, 770f)
        bQuit.set(vw / 2f - 380f, 680f, vw / 2f - 30f, 770f)
        bClose.set(vw / 2f - 400f, 696f, vw / 2f - 40f, 770f)
    }

    private fun freeSpot(b: Btn) {
        if (prefs.getFloat("yer_${b.key}_x", -1f) >= 0f || ctl.none { it !== b && it.touches(b) }) return
        val x0 = b.x
        val y0 = b.y
        var bestD = Float.MAX_VALUE
        var bx = x0
        var by = y0
        var y = 230f
        while (y < 720f) {
            var x = vw * 0.56f
            while (x < vw - 80f) {
                b.x = x
                b.y = y
                val d = hypot(x - x0, y - y0)
                if (d < bestD && ctl.none { it !== b && it.touches(b) }) { bestD = d; bx = x; by = y }
                x += 20f
            }
            y += 20f
        }
        b.x = bx
        b.y = by
    }

    private fun medUp() = bMed.y > 520f

    /** Açılan listedeki malzemenin merkezi: sargı en yakında, sonra ağrı kesici ve kit. */
    private fun medY(row: Int) = if (medUp()) medArrow.top - 58f - row * 102f else medArrow.bottom + 58f + row * 102f
    private val medRows = intArrayOf(Hava.BANDAGE, Hava.PAIN, Hava.KIT)

    /** Tek düğmenin kullanacağı malzeme: son kullanılan; bittiyse elde olan. */
    private fun medNow(): Int {
        val m = game.player.meds
        return if (m[medLast] > 0) medLast else medRows.firstOrNull { m[it] > 0 } ?: medLast
    }

    /** Hayatta kalma türünün ekranı: kare harita, eşya listesi, sağdaki çanta. */
    private val sv = HayattaEkran(context, game, { gunPic(it) }, { bagPic(it) }, { useMed(it) })
    private val survive get() = game.mode == Game.SURVIVE

    private fun useMed(k: Int) {
        if (game.player.meds[k] > 0) medLast = k
        input.commands.add(Input.HEAL + k)
        medOpen = false
        bagOpen = false
    }

    /** Paraşüt türünün düğmeleri: kamera, çanta, sağlık. Dokunuş kullanıldıysa true. */
    private fun dropTap(x: Float, y: Float): Boolean {
        val ground = game.player.air == 0
        if (bagOpen && ground && !survive) {
            bagRect.top = bagTop
            if (hypot(x - bagRect.right + 38f, y - bagRect.top - 38f) < 44f) { bagOpen = false; return true }
            if (game.hava) for (k in 0..2) if (bagMeds[k].contains(x, y)) { useMed(k); return true }
            for (k in 0..5) if (bagScopes[k].contains(x, y)) {
                if (stockOf(k) > 0) { bagPick = if (bagPick == k) -1 else k; game.uiClick() } else note("${Weapons.ZOOM[k]}x dürbünün yok, yerden bul")
                return true
            }
            for (k in 0..1) if (bagItems[k].contains(x, y)) {
                val s = 1 - k
                val w = (if (s == 1) game.player.primary else game.player.side) ?: return true
                val now = game.optic(game.player, s)
                if (bagPick >= 0) {
                    val top = Weapons.maxOptic(w)
                    if (bagPick > top) note(if (top == 0) "Tabancaya yalnız 1x takılır" else "${w.name}: en çok ${Weapons.ZOOM[top]}x takılır")
                    else { input.commands.add(Input.OPTIC + s * 10 + bagPick + 1); bagPick = -1 }
                    return true
                }
                // Takılı dürbüne dokununca sökülür ve elde kalır: öbür silaha dokununca ona takılır
                if (bagFits[k].contains(x, y)) {
                    if (now >= 0) { input.commands.add(Input.OPTIC + s * 10); bagPick = now } else note("Önce yukarıdan dürbün seç")
                    return true
                }
            }
            for (k in 0..2) if (bagItems[k].contains(x, y)) {
                input.commands.add(if (k == 0) Input.SLOT_PRIMARY else if (k == 1) Input.SLOT_PISTOL else Input.GRENADE)
                bagOpen = false
                return true
            }
            if (bagRect.contains(x, y)) return true
        }
        if (!game.hava) {
            if (bBag.hit(x, y)) { bagOpen = !bagOpen; bagPick = -1; mapOpen = false; game.uiClick(); return true }
            return false
        }
        if (bView.hit(x, y)) {
            game.thirdPerson = !game.thirdPerson
            prefs.edit().putFloat("sahis3", if (game.thirdPerson) 1f else 0f).apply()
            game.uiClick()
            return true
        }
        if (!ground) return false
        if (bMove.hit(x, y)) { moveOpen = !moveOpen; medOpen = false; bagOpen = false; mapOpen = false; game.uiClick(); return true }
        if (bBag.hit(x, y)) { bagOpen = !bagOpen; bagPick = -1; medOpen = false; mapOpen = false; game.uiClick(); return true }
        if (medOpen) for (r in 0..2) if (hypot(x - bMed.x, y - medY(r)) < 52f) { useMed(medRows[r]); return true }
        if (x in medArrow.left - 8f..medArrow.right + 8f && y in medArrow.top - 8f..medArrow.bottom + (if (medUp()) 0f else 8f)) { medOpen = !medOpen; game.uiClick(); return true }
        if (bMed.hit(x, y)) { useMed(medNow()); return true }
        return false
    }

    /** Takılabilecek dürbün sayısı: paraşüt türünde çantadakiler, öbür türlerde hepsi açık. */
    private fun stockOf(k: Int) = if (game.hava) game.optics[k] else 1
    private fun note(s: String) { bagNote = s; bagNoteAt = System.nanoTime(); game.uiClick() }

    private fun put(b: Btn, x: Float, y: Float) { b.x = x; b.y = y }

    private fun defaults() {
        put(bFire, vw - 205f, 615f)
        put(bFire2, 120f, 464f)
        put(bAim, vw - 105f, 400f)
        put(bNade, vw - 250f, 330f)
        put(bReload, vw - 375f, 590f)
        put(bKnife, vw - 400f, 296f)
        put(bCancel, 290f, 432f)
        put(bUse, vw - 425f, 420f)
        put(bPick, vw - 560f, 505f)
        put(bCar, vw - 393f, 706f)
        put(bDoor, vw - 545f, 640f)
        put(bJump, vw - 64f, 708f)
        put(bCrouch, vw - 206f, 830f)
        put(bProne, vw - 74f, 830f)
        put(bPeekL, vw - 326f, 468f)
        put(bPeekR, vw - 234f, 462f)
        put(bJoy, 220f, 650f)
        put(bScore, 300f, 50f)
        put(bSlot1, vw / 2f - 163f, 791f)
        put(bSlot2, vw / 2f + 163f, 791f)
        put(bBuy, vw / 2f, 692f)
        put(bMed, vw / 2f - 392f, 762f)
        put(bBag, 74f, 836f)
        put(bView, 388f, 50f)
        put(bMove, 476f, 50f)
    }

    private fun syncRects() {
        slotPrimary.set(bSlot1.x - bSlot1.hw, bSlot1.y - bSlot1.hh, bSlot1.x + bSlot1.hw, bSlot1.y + bSlot1.hh)
        slotPistol.set(bSlot2.x - bSlot2.hw, bSlot2.y - bSlot2.hh, bSlot2.x + bSlot2.hw, bSlot2.y + bSlot2.hh)
        for (k in 0..1) { val r = if (k == 0) slotPrimary else slotPistol; val x = if (k == 0) r.left else r.right - 150f; chips[k].set(x, r.top - 46f, x + 150f, r.top - 6f) }
        // Ok, sağlık düğmesinin hemen üstündedir; düğme tepedeyse altına geçer
        val ay = if (medUp()) bMed.y - bMed.r - 32f else bMed.y + bMed.r + 32f
        medArrow.set(bMed.x - 44f, ay - 24f, bMed.x + 44f, ay + 24f)
        for (k in 0..2) {
            bagMeds[k].set(bagRect.left + 16f + k * 218f, 310f, bagRect.left + 228f + k * 218f, 460f)
            bagItems[k].set(bagRect.left + 16f + k * 218f, 624f, bagRect.left + 228f + k * 218f, 766f)
            if (k < 2) bagFits[k].set(bagItems[k].left + 6f, bagItems[k].bottom - 56f, bagItems[k].right - 6f, bagItems[k].bottom - 6f)
            for (q in 0..1) { val n = k * 2 + q; bagScopes[n].set(bagRect.left + 16f + n * 109f, 494f, bagRect.left + 119f + n * 109f, 590f) }
        }
        buyRect.set(bBuy.x - bBuy.hw, bBuy.y - bBuy.hh, bBuy.x + bBuy.hw, bBuy.y + bBuy.hh)
    }

    /** Düğme ekranın dışına, ayar dişlisinin ya da üstteki skorun üstüne gidemez. */
    private fun keepInside(b: Btn) {
        b.x = b.x.coerceIn(b.hw, max(b.hw, vw - b.hw))
        b.y = b.y.coerceIn(b.hh, 900f - b.hh)
        if (b.x - b.hw < menuZone.right && b.y - b.hh < menuZone.bottom) b.y = menuZone.bottom + b.hh
        if (b.x + b.hw > vw / 2f - 320f && b.x - b.hw < vw / 2f + 320f && b.y - b.hh < 112f) b.y = 112f + b.hh
    }

    private fun savePlaces() {
        val e = prefs.edit()
        for (b in ctl) {
            e.putFloat("yer_${b.key}_x", b.x / vw)
            e.putFloat("yer_${b.key}_y", b.y)
        }
        e.apply()
    }

    private fun resetPlaces() {
        val e = prefs.edit()
        for (b in ctl) {
            e.remove("yer_${b.key}_x")
            e.remove("yer_${b.key}_y")
        }
        e.apply()
        defaults()
        syncRects()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        scale = h / 900f
        vw = w / scale
        mapBmp = null
        sprites.clear()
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

    private fun down(id: Int, x: Float, y: Float) {
        lastX[id] = x
        lastY[id] = y
        downX[id] = x
        downY[id] = y
        if (editOpen) {
            if (bEditOk.contains(x, y)) { drag = null; savePlaces(); editOpen = false; return }
            if (bEditReset.contains(x, y)) { drag = null; resetPlaces(); return }
            if (drag == null) ctl.firstOrNull { it.hit(x, y) }?.let {
                drag = it
                dragId = id
                dragDX = it.x - x
                dragDY = it.y - y
            }
            return
        }
        if (settingsOpen && autoOpen) {
            if (sv.tapAuto(x, y) { i -> prefs.edit().putFloat(if (i < 0) "top_acik" else Hayatta.LIMIT_KEYS[i], if (i < 0) (if (game.autoTake) 1f else 0f) else game.limits[i].toFloat()).apply() }) autoOpen = false
            return
        }
        if (settingsOpen) {
            if (bBuzz.contains(x, y)) {
                game.buzzOn = !game.buzzOn
                prefs.edit().putFloat("titresim", if (game.buzzOn) 1f else 0f).apply()
                if (game.buzzOn) game.onBuzz?.invoke(60, 180)
                return
            }
            if (bMusic.contains(x, y)) {
                musicOn = !musicOn
                prefs.edit().putFloat("muzik", if (musicOn) 1f else 0f).apply()
                game.uiClick()
                return
            }
            if (bEdit.contains(x, y)) { editOpen = true; return }
            if (bAuto.contains(x, y)) { autoOpen = true; game.uiClick(); return }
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
                menu.tap(x, y)
                return
            }
            Game.MATCH_END -> {
                if (career.last != null) { if (careerView.bNext.contains(x, y)) { career.last = null; game.uiClick() }; return }
                if (endBtns[0].contains(x, y)) input.commands.add(if (game.nm != 0) Input.TO_MENU else Input.START_EASY + game.difficulty)
                if (game.nm == 0 && endBtns[1].contains(x, y)) input.commands.add(Input.TO_MENU)
                return
            }
        }
        if (scoreOpen && !bMenu.contains(x, y)) { scoreOpen = false; return }
        if (game.buyOpen && game.canBuy) {
            for (k in buyRows.indices) if (buyRows[k].contains(x, y)) { input.commands.add(Input.BUY + Weapons.shop[k].id); return }
            for (k in 0..2) if (nadeRows[k].contains(x, y)) { input.commands.add(Input.BUY_NADE + k); return }
            if (bReady.contains(x, y)) { input.commands.add(Input.READY); return }
            if (bClose.contains(x, y)) { game.buyOpen = false; return }
        }
        if (survive && bagOpen && !mapOpen && game.player.alive) when (sv.down(id, x, y)) {
            1 -> return
            2 -> { bagOpen = false; game.uiClick(); return }
            3 -> { roles[id] = ROLE_BAG; return }
        }
        // Hareket listesi açıkken: dokunulan hareketi yapar, dışına dokununca kapanır
        if (moveOpen && !bMove.hit(x, y)) {
            for (i in moveCells.indices) if (moveCells[i].contains(x, y)) {
                if (career.open(Career.MOVES[i])) { input.commands.add(Input.EMOTE + i); moveOpen = false }
                game.uiClick()
                return
            }
            if (x in vw / 2f - 470f..vw / 2f + 470f && y in 160f..660f) return
            moveOpen = false
        }
        if (mapOpen && !(bagOpen && bagRect.contains(x, y)) && mapTap(x, y)) return
        when {
            bMenu.contains(x, y) -> {
                settingsOpen = true
                game.paused = true
                input.fire = false
                input.use = false
                input.moveX = 0f
                input.run = false
                input.moveY = 0f
                return
            }
            bScore.hit(x, y) -> { scoreOpen = true; return }
            !game.player.alive -> {
                // Ölüyken yalnızca izlenen kişi değiştirilir
                if (game.canBuy) { if (deadBuy.contains(x, y)) game.buyOpen = true; return }
                if (bPrev.contains(x, y)) input.commands.add(Input.SPEC_PREV)
                if (bNext.contains(x, y)) input.commands.add(Input.SPEC_NEXT)
                return
            }
            survive && game.player.air == 0 && !mapOpen && sv.tapList(x, y) -> return
            survive && (game.nearCar != null || game.player.car != null) && bCar.hit(x, y) -> { input.commands.add(Input.CAR); return }
            survive && game.nearDoor != null && bDoor.hit(x, y) -> { input.commands.add(Input.DOOR); return }
            game.player.car != null && bFire.hit(x, y) -> { roles[id] = ROLE_USE; input.use = true; return }
            dropTap(x, y) -> return
            // Küçük harita: üstüne ya da kenarına gelen ateş düğmesi her zaman önce gelir
            game.hava && miniArea.contains(x, y) && !onButton(x, y) -> { mapOpen = !mapOpen; return }
            game.player.air > 0 -> {
                // Havada yalnız yön, bakış ve ATLA / PARAŞÜT düğmesi vardır
                if (bFire.hit(x, y) || bJump.hit(x, y)) { input.commands.add(Input.LEAP); return }
            }
            game.player.car != null && ctl.any { it !== bJoy && it.x > vw / 2f && it.hit(x, y) } -> { roles[id] = ROLE_LOOK; return }
            game.canBuy && bBuy.hit(x, y) -> { game.buyOpen = !game.buyOpen; return }
            game.canUse > 0 && bUse.hit(x, y) -> { roles[id] = ROLE_USE; input.use = true; return }
            (game.pick != null || game.nearCrate) && bPick.hit(x, y) -> { input.commands.add(Input.PICK); return }
            game.nadeOut && bCancel.hit(x, y) -> { input.commands.add(Input.CANCEL_NADE); return }
            bFire.hit(x, y) || bFire2.hit(x, y) || game.hava && miniArea.contains(x, y) && nearFire(x, y) -> {
                roles[id] = ROLE_FIRE
                input.fire = true
                return
            }
            bAim.hit(x, y) -> { input.aim = !input.aim; return }
            bCrouch.hit(x, y) -> { if (input.prone) { input.prone = false; input.crouch = true } else input.crouch = !input.crouch; return }
            bProne.hit(x, y) -> { input.prone = !input.prone; input.crouch = false; return }
            bPeekL.hit(x, y) -> { input.peek = if (input.peek < 0) 0 else -1; return }
            bPeekR.hit(x, y) -> { input.peek = if (input.peek > 0) 0 else 1; return }
            bJump.hit(x, y) -> { input.commands.add(Input.JUMP); return }
            bReload.hit(x, y) -> { input.commands.add(Input.RELOAD); return }
            bNade.hit(x, y) -> { input.commands.add(Input.GRENADE); return }
            !game.hava && bKnife.hit(x, y) -> { input.commands.add(Input.SLOT_KNIFE); return }
            game.player.weapon.auto && !game.player.melee && chips[1 - game.player.slot].contains(x, y) -> { input.commands.add(Input.FIRE_MODE); return }
            // Elindeki silahın kutusuna yeniden dokununca silah bırakılır: boş el
            bSlot1.hit(x, y) -> { slotTap(1); return }
            bSlot2.hit(x, y) -> { slotTap(0); return }
        }
        // Yürüme bölgesi joystick'in bulunduğu yarıdadır
        val joySide = if (bJoy.x < vw / 2f) x < vw * 0.42f else x > vw * 0.58f
        if (!joyOn && (bJoy.hit(x, y) || joySide && y > 250f && kotlin.math.abs(x - bJoy.x) < 420f)) {
            roles[id] = ROLE_JOY
            // Joystick sabit yerinde durur; dokunulan yöne göre hemen yürünür
            joyOn = true
            joyX = bJoy.x
            joyY = bJoy.y
            joyKx = x
            joyKy = y
            val dx = x - joyX
            val dy = y - joyY
            input.run = false
            joyMove(dx, dy)
        } else {
            roles[id] = ROLE_LOOK
        }
    }

    /** Az itince yürür, çubuk kenara kadar sürüklenince koşar. Hız elle titremez: iki kademelidir. */
    private fun joyMove(dx: Float, dy: Float) {
        val d = hypot(dx, dy)
        if (d < 18f) { input.moveX = 0f; input.moveY = 0f; input.run = false; return }
        input.run = d > JOY_R * (if (input.run) 0.72f else 0.88f)
        // Paraşütte yön yine itildiği kadar verilir
        val k = if (game.player.air > 0) max(JOY_R, d) else d
        input.moveX = dx / k
        input.moveY = dy / k
    }

    /** Ateş düğmesinin kenarını kıl payı kaçıran parmak. */
    private fun nearFire(x: Float, y: Float) = hypot(x - bFire2.x, y - bFire2.y) <= bFire2.r + 45f || hypot(x - bFire.x, y - bFire.y) <= bFire.r + 45f

    /** Dokunulan yerde (yerdeyken) harita yerine çalışması gereken bir düğme var mı? */
    private fun onButton(x: Float, y: Float) = game.player.air == 0 && (nearFire(x, y) || ctl.any { it !== bJoy && it !== bBuy && it !== bCancel && it !== bUse && it !== bPick && it !== bCar && it !== bDoor && it !== bKnife && it.hit(x, y) })

    private fun slotTap(slot: Int) {
        if (game.player.slot != slot) input.commands.add(if (slot == 1) Input.SLOT_PRIMARY else Input.SLOT_PISTOL)
        else if (game.mode != Game.RACE) input.commands.add(Input.SLOT_HANDS)
    }

    /** Büyük haritaya dokunma: yer işaretler, işaretin üstüne dokununca kaldırır. Harita dışındaki dokunuş oyuna gider. */
    private fun mapTap(x: Float, y: Float): Boolean {
        if (hypot(x - bigMap.right - 46f, y - bigMap.top - 34f) < 50f) { mapOpen = false; return true }
        if (!bigMap.contains(x, y)) return false
        val k = bigMap.width() / game.world.W
        val m = game.marks[4]
        if (m.show && hypot(bigMap.left + m.x * k - x, bigMap.top + m.z * k - 18f - y) < 34f) { input.commands.add(Input.UNMARK); return true }
        input.markX = (x - bigMap.left) / k
        input.markZ = (y - bigMap.top) / k
        input.commands.add(Input.MARK)
        return true
    }

    private fun move(id: Int, x: Float, y: Float) {
        if (game.phase == Game.MENU && !settingsOpen && !editOpen) { menu.drag(x - (lastX[id] ?: x)); lastX[id] = x; return }
        val b = drag
        if (editOpen && b != null && id == dragId) {
            b.x = x + dragDX
            b.y = y + dragDY
            keepInside(b)
            syncRects()
            return
        }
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
                joyKx = x
                joyKy = y
                joyMove(dx, dy)
            }
            ROLE_LOOK -> input.look(x - lx, y - ly)
            ROLE_BAG -> sv.move(id, x, y)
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
        if (id == dragId) { drag = null; dragId = -1 }
        when (roles.remove(id)) {
            ROLE_JOY -> {
                joyOn = false
                input.moveX = 0f
                input.run = false
                input.moveY = 0f
            }
            ROLE_USE -> input.use = false
            ROLE_BAG -> sv.up(id)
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

    /** Geri tuşu: açık pencereyi kapatır; maçtaysa false döner. */
    fun back(): Boolean {
        if (editOpen) { drag = null; savePlaces(); editOpen = false; return true }
        if (autoOpen) { autoOpen = false; return true }
        if (settingsOpen) { closeSettings(); return true }
        if (moveOpen) { moveOpen = false; return true }
        if (mapOpen) { mapOpen = false; return true }
        if (bagOpen) { bagOpen = false; return true }
        if (game.phase != Game.MENU) return false
        menu.back()
        return true
    }

    private fun closeSettings() {
        settingsOpen = false
        game.paused = false
    }

    private fun drawSettings(c: Canvas) {
        c.drawColor(Color.argb(150, 6, 8, 12))
        fill.color = Color.argb(245, 20, 24, 32)
        c.drawRect(vw / 2f - 450f, 130f, vw / 2f + 450f, 804f, fill)
        fill.color = Color.rgb(255, 132, 24)
        c.drawRect(vw / 2f - 450f, 124f, vw / 2f + 450f, 131f, fill)
        c.drawText("AYARLAR", vw / 2f, 200f, big)
        button(c, bBuzz, if (game.buzzOn) "TİTREŞİM: AÇIK" else "TİTREŞİM: KAPALI", if (game.buzzOn) Color.argb(230, 40, 120, 60) else Color.argb(240, 70, 74, 84), 21f)
        button(c, bMusic, if (musicOn) "MÜZİK: AÇIK" else "MÜZİK: KAPALI", if (musicOn) Color.argb(230, 40, 120, 60) else Color.argb(240, 70, 74, 84), 21f)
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
            fill.color = Color.rgb(255, 132, 24)
            c.drawRoundRect(r.left, r.centerY() - 8f, r.left + r.width() * f, r.centerY() + 8f, 8f, 8f, fill)
            fill.color = Color.WHITE
            c.drawCircle(r.left + r.width() * f, r.centerY(), 26f, fill)
        }
        small.textAlign = Paint.Align.CENTER
        c.drawText("Düşük değer: daha yavaş ve hassas nişan. 1.00 varsayılan.", vw / 2f, 655f, small)
        button(c, bEdit, "DÜĞMELERİN YERİ", Color.argb(240, 56, 64, 78), 28f)
        button(c, bAuto, "OTOMATİK TOPLAMA", Color.argb(240, 56, 64, 78), 28f)
        button(c, bResume, if (game.phase == Game.MENU) "TAMAM" else "DEVAM", Color.argb(220, 40, 120, 60), 32f)
        if (game.phase != Game.MENU) button(c, bQuit, "MAÇTAN ÇIK", Color.argb(220, 150, 40, 40), 30f)
        if (game.fpsAvg > 0) {
            small.textSize = 20f
            small.color = Color.argb(150, 255, 255, 255)
            c.drawText("Son çatışma: ortalama ${game.fpsAvg} FPS, en düşük ${game.fpsLow} FPS  •  3B genişlik ${game.viewW}", vw / 2f, 793f, small)
            small.textSize = 26f
            small.color = Color.argb(230, 255, 255, 255)
        }
    }

    /** Düğme taşıma ekranı: her düğme parmakla sürüklenir, üst üste binenler kırmızı görünür. */
    private fun drawEdit(c: Canvas) {
        c.drawColor(Color.rgb(34, 38, 48))
        stroke.strokeWidth = 1f
        stroke.color = Color.argb(40, 255, 255, 255)
        var gx = vw / 2f % 100f
        while (gx < vw) { c.drawLine(gx, 0f, gx, 900f, stroke); gx += 100f }
        var gy = 50f
        while (gy < 900f) { c.drawLine(0f, gy, vw, gy, stroke); gy += 100f }
        stroke.strokeWidth = 3f
        stroke.color = Color.argb(200, 255, 255, 255)
        drawMiniMap(c)
        drawSlotsAndHealth(c)
        drawControls(c)
        drawMedBtn(c)
        drawBagBtn(c)
        drawViewBtn(c)
        drawMoveBtn(c)
        drawBuyButton(c)
        for (b in ctl) {
            val bad = ctl.any { it !== b && it.touches(b) }
            stroke.strokeWidth = 5f
            stroke.color = if (b === drag) Color.rgb(255, 210, 70) else if (bad) Color.rgb(255, 80, 70) else Color.rgb(90, 180, 255)
            if (b.hw == b.hh) c.drawCircle(b.x, b.y, b.r + 5f, stroke)
            else c.drawRect(b.x - b.hw - 4f, b.y - b.hh - 4f, b.x + b.hw + 4f, b.y + b.hh + 4f, stroke)
            small.textAlign = Paint.Align.CENTER
            val ly = if (b.y - b.hh < 40f) b.y + b.hh + 32f else b.y - b.hh - 12f
            c.drawText(b.label, b.x, ly, small)
        }
        stroke.strokeWidth = 3f
        stroke.color = Color.argb(200, 255, 255, 255)
        button(c, bEditOk, "KAYDET", Color.argb(240, 40, 120, 60), 32f)
        button(c, bEditReset, "ESKİ HÂLİNE DÖNDÜR", Color.argb(240, 150, 60, 40), 24f)
        c.drawText("Düğmeyi parmağınla tutup istediğin yere sürükle", vw / 2f, 150f, text)
        c.drawText("Kırmızı çerçeve: düğmeler üst üste biniyor", vw / 2f, 188f, small)
    }

    // ================= Çizim =================

    override fun onDraw(c: Canvas) {
        music()
        c.save()
        c.scale(scale, scale)
        when (game.phase) {
            Game.MENU -> menu.draw(c)
            Game.MATCH_END -> {
                val g = career.last
                if (g != null) drawEarned(c, g) else { drawTop(c); drawMatchEnd(c) }
            }
            else -> drawPlay(c)
        }
        if (menu.introT < 0f && (game.loading > 0 || !game.mapReady || game.netWait)) menu.drawLoading(c)
        if (game.netQuiet && game.phase != Game.MENU) c.drawText("Odayı kuran telefondan haber yok, bekleniyor...", vw / 2f, 300f, text)
        if (editOpen) drawEdit(c) else if (settingsOpen && autoOpen) { c.drawColor(Color.argb(150, 6, 8, 12)); sv.drawAuto(c, vw) } else if (settingsOpen) drawSettings(c)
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

    private fun drawTop(c: Canvas) {
        if (survive) { if (!mapOpen) sv.drawTop(c, vw); return }
        val w = 500f
        fill.color = Color.argb(150, 0, 0, 0)
        c.drawRoundRect(vw / 2f - w / 2f, 12f, vw / 2f + w / 2f, 110f, 16f, 16f, fill)
        text.color = Color.rgb(120, 200, 255)
        val solo = game.teamSize == 1 || game.ffa
        if (game.ffa) drawSoloTop(c) else {
            c.drawText("MAVİ ${game.pScore}", vw / 2f - 135f, 58f, text)
            text.color = Color.rgb(255, 120, 110)
            c.drawText("${game.bScore} KIRMIZI", vw / 2f + 135f, 58f, text)
        }
        if (!solo && game.phase != Game.MENU) {
            small.textAlign = Paint.Align.CENTER
            small.color = Color.rgb(150, 210, 255)
            c.drawText("${game.aliveCount(0)} ayakta", vw / 2f - 135f, 98f, small)
            small.color = Color.rgb(255, 150, 140)
            c.drawText("${game.aliveCount(1)} ayakta", vw / 2f + 135f, 98f, small)
            small.color = Color.WHITE
        }
        text.color = Color.WHITE
        val t = max(0f, game.phaseT).toInt()
        val time = when (game.phase) {
            Game.BUY -> if (game.ffa) "$t sn" else if (solo) "Satın alma: $t" else "$t sn"
            Game.LIVE -> "%d:%02d".format(t / 60, t % 60)
            else -> ""
        }
        c.drawText("—", vw / 2f, 58f, text)
        val planted = game.mode == Game.BOMB && game.bomb.state == Bomb.PLANTED && game.phase == Game.LIVE
        if (planted) {
            // Kurulu bombanın kalan süresi
            small.color = if (game.bomb.blink > 0f || game.bomb.fuse < 10f) Color.rgb(255, 90, 70) else Color.rgb(255, 190, 90)
            small.textSize = 34f
            c.drawText("%.0f".format(kotlin.math.ceil(game.bomb.fuse)), vw / 2f, 100f, small)
            small.textSize = 26f
            small.color = Color.WHITE
        } else c.drawText(time, vw / 2f, 98f, small)
        if (game.mode == Game.BOMB && game.phase != Game.MATCH_END) {
            fill.color = Color.argb(150, 0, 0, 0)
            c.drawRoundRect(vw / 2f - w / 2f, 114f, vw / 2f + w / 2f, 148f, 10f, 10f, fill)
            small.textSize = 23f
            c.drawText("Round ${game.round}/${Game.ROUNDS}   •   " + if (planted) (if (game.attacking) "BOMBA KURULU: KORU" else "BOMBA KURULU: İMHA ET") else if (game.attacking) "Görev: bombayı kur" else "Görev: bombayı kurdurma", vw / 2f, 139f, small)
            small.textSize = 26f
        }
    }

    /** Takımsız türlerde üst kutu: solda sen, sağda en öndeki rakip, altta hedef. */
    private fun drawSoloTop(c: Canvas) {
        val race = game.mode == Game.RACE
        val rank = game.ranking()
        val me = game.player
        val foe = rank.first { it !== me }
        fun pts(f: Fighter) = if (race) min(f.level + 1, Game.LADDER.size) else f.kills
        c.drawText("SEN ${pts(me)}", vw / 2f - 145f, 58f, text)
        text.color = Color.rgb(255, 120, 110)
        text.textSize = 30f
        c.drawText("${foe.name} ${pts(foe)}", vw / 2f + 145f, 57f, text)
        text.textSize = 34f
        small.textAlign = Paint.Align.CENTER
        small.color = Color.rgb(150, 210, 255)
        c.drawText("${rank.indexOf(me) + 1}. sıradasın", vw / 2f - 150f, 98f, small)
        small.color = Color.rgb(255, 150, 140)
        c.drawText(if (rank[0] === foe) "lider" else "en yakın rakip", vw / 2f + 150f, 98f, small)
        small.color = Color.WHITE
        if (game.phase == Game.MATCH_END) return
        fill.color = Color.argb(150, 0, 0, 0)
        c.drawRoundRect(vw / 2f - 250f, 114f, vw / 2f + 250f, 148f, 10f, 10f, fill)
        small.textSize = 23f
        val next = if (me.level + 1 < Game.LADDER.size) Weapons.byId(Game.LADDER[me.level + 1])!!.name else null
        c.drawText(if (race) "Silah ${pts(me)}/${Game.LADDER.size}   •   " + (if (next != null) "Sıradaki: $next" else "Bıçakla vur, kazan!") else "Hedef: ${game.goal} öldürme", vw / 2f, 139f, small)
        small.textSize = 26f
    }

    /** Ekranın kenarındaki kan. */
    private val edgePic: Bitmap by lazy { files.open("tex/kan_kenar.png").use { android.graphics.BitmapFactory.decodeStream(it)!! } }
    private val edgePaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val edgeRect = RectF()
    private fun edge(c: Canvas, a: Float) {
        edgePaint.alpha = (255 * a).toInt().coerceIn(0, 255)
        edgeRect.set(0f, 0f, vw, 900f)
        c.drawBitmap(edgePic, null, edgeRect, edgePaint)
    }

    private fun drawPlay(c: Canvas) {
        val p = game.player
        drawTags(c)
        if (game.mode == Game.BOMB || game.hava) drawMarks(c)
        if (game.gasIn > 0f && p.alive) drawGas(c)
        val w = p.weapon
        val scoped = game.scoped && p.alive

        if (scoped) drawScope(c)
        // Vurulma: ekran kenarları kızarır, saldırganın yönünde ok
        if (game.hurtT > 0f && game.gasIn <= 0f) {
            val a = (game.hurtT / 0.6f).coerceIn(0f, 1f)
            edge(c, 0.85f * a)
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
        if (p.hp in 0.1f..55f && game.gasIn <= 0f) edge(c, ((55f - p.hp) / 55f) * (0.62f + 0.38f * game.beat))

        // Sisin içinde göz gözü görmez; flaş ekranı beyaza boğar, düğmeler görünür kalır
        if (game.smokeIn > 0.01f) c.drawColor(Color.argb((game.smokeIn * 250).toInt(), 190, 193, 195))
        if (game.flashT > 0f && p.alive) c.drawColor(Color.argb((255 * (game.flashT / 1.4f).coerceIn(0f, 1f)).toInt(), 255, 255, 255))

        // Nişan alınca artı kaybolur: hedef arpacıkla alınır
        if (p.alive && !scoped && !game.aiming && game.useFrac <= 0f && p.air == 0 && p.landT <= 0f && p.healT <= 0f && p.car == null) {
            drawCrosshair(c)
        }
        if (game.hitMark > 0f) {
            // Öldüren isabette işaret kırmızı ve büyüktür, açılarak söner
            val kill = game.hitKill
            cross.color = if (game.hitHead || kill) Color.rgb(255, 60, 50) else Color.WHITE
            cross.strokeWidth = if (kill) 6f else 4f
            val cx = vw / 2f
            val cy = 450f
            val q = if (kill) 8f + 14f * (1f - game.hitMark / 0.42f) else 0f
            for (sx in intArrayOf(-1, 1)) for (sy in intArrayOf(-1, 1)) {
                c.drawLine(cx + sx * (12f + q), cy + sy * (12f + q), cx + sx * (26f + q * 1.4f), cy + sy * (26f + q * 1.4f), cross)
            }
            cross.strokeWidth = 3f
        }

        if (survive && p.alive) sv.drawShotCar(c, vw)
        if (survive) { if (p.alive && p.air == 0 && p.car == null && !mapOpen && !bagOpen) sv.drawList(c, vw) }
        drawPick(c)
        drawAward(c)
        drawKillPop(c)
        drawDamageTexts(c)
        drawTop(c)
        drawMiniMap(c)
        // Ayar (dişli) ve para
        fill.color = Color.argb(150, 20, 22, 28)
        c.drawCircle(bMenu.centerX(), bMenu.centerY(), 36f, fill)
        sprite(c, "disli", bMenu.centerX(), bMenu.centerY(), 48f) { iconGear(it, 0f, 0f, 26f) }
        text.textAlign = Paint.Align.LEFT
        text.color = Color.rgb(140, 230, 140)
        if (!game.ffa) c.drawText("$${p.money}", 120f, 62f, text)
        text.color = Color.WHITE
        text.textAlign = Paint.Align.CENTER

        drawFeed(c)
        if (p.alive) {
            if (p.air == 0) drawSlotsAndHealth(c)
            drawControls(c)
            if (game.hava) { drawViewBtn(c); if (p.air > 0) { if (!mapOpen) drawAir(c) } else drawMeds(c) } else drawBagBtn(c)
            if (game.mode == Game.BOMB) drawBombUi(c)
            if (game.hava && p.air == 0 && p.car == null) { drawMoveBtn(c); if (moveOpen) drawMoves(c) } else moveOpen = false
            if (game.canBuy) { if (game.buyOpen) drawBuy(c) else drawBuyButton(c) }
            if (p.protT > 0f && p.air == 0 && game.phase == Game.LIVE && !game.buyOpen) {
                small.textAlign = Paint.Align.CENTER
                small.color = Color.rgb(150, 230, 255)
                c.drawText("Koruma: ${kotlin.math.ceil(p.protT).toInt()} sn", vw / 2f, 640f, small)
                small.color = Color.argb(230, 255, 255, 255)
            }
            val an = game.aimName
            if (an.isNotEmpty() && game.phase == Game.LIVE) {
                small.textAlign = Paint.Align.CENTER
                small.color = Color.rgb(255, 130, 120)
                c.drawText(an, vw / 2f, 510f, small)
                small.color = Color.argb(230, 255, 255, 255)
            }
        } else {
            drawScoreButton(c)
            drawSpectate(c)
            if (game.canBuy) {
                if (game.buyOpen) drawBuy(c) else button(c, deadBuy, "SİLAH DEĞİŞTİR", Color.argb(220, 40, 120, 60), 30f)
            }
        }
        if (game.phase == Game.ROUND_END) {
            val win = game.lastWinner
            big.color = when (win) { 1 -> Color.rgb(110, 190, 255); 2 -> Color.rgb(255, 110, 100); else -> Color.WHITE }
            if (survive) c.drawText(if (win == 1) "KAZANDIN!" else sv.title(), vw / 2f, 270f, big)
            else if (game.ffa) c.drawText(if (win == 1) "KAZANDIN!" else "${(game.champion?.name ?: "").uppercase(java.util.Locale("tr"))} KAZANDI", vw / 2f, 270f, big)
            else c.drawText(when (win) { 1 -> "MAVİ TAKIM KAZANDI"; 2 -> "KIRMIZI TAKIM KAZANDI"; else -> "BERABERE" }, vw / 2f, 270f, big)
            big.color = Color.WHITE
        }
        if (game.messageT > 0f && !mapOpen && !(game.canBuy && game.buyOpen)) {
            text.alpha = (255 * min(1f, game.messageT)).toInt()
            c.drawText(game.message, vw / 2f, 200f, text)
            text.alpha = 255
        }
        if (game.taskT > 0f && !(game.canBuy && game.buyOpen) && game.phase != Game.ROUND_END) {
            val a = (255 * min(1f, game.taskT)).toInt()
            fill.color = Color.argb(a * 150 / 255, 0, 0, 0)
            c.drawRoundRect(vw / 2f - 470f, 236f, vw / 2f + 470f, 372f, 20f, 20f, fill)
            big.color = Color.argb(a, 255, 190, 80)
            big.textSize = 54f
            c.drawText(if (game.attacking) "BOMBAYI KUR VE PATLAT!" else "BOMBAYI İMHA ET!", vw / 2f, 300f, big)
            big.textSize = 64f
            big.color = Color.WHITE
            small.alpha = a
            c.drawText(if (game.attacking) "A ya da B bölgesine git, bombayı kur ve patlayana kadar koru" else "A ve B bölgelerini savun; bomba kurulursa süre bitmeden imha et", vw / 2f, 350f, small)
            small.color = Color.argb(230, 255, 255, 255)
        }
        // Yere inince, ölünce ya da maç bitince büyük harita kendiliğinden kapanır
        if (mapOpen && (!game.hava || !p.alive || game.phase != Game.LIVE || wasAir && p.air == 0)) mapOpen = false
        wasAir = p.air > 0
        if (!p.alive || p.air > 0 || game.phase != Game.LIVE && game.phase != Game.BUY || game.buyOpen) { if (bagOpen) sv.close(); bagOpen = false; medOpen = false }
        if (bagOpen) { if (mapOpen) bagOpen = false else if (survive) sv.drawBag(c) else drawBag(c) }
        if (mapOpen) drawBigMap(c)
        if (scoreOpen) drawScores(c, 150f)
    }

    /** Rakibi düşürünce nişangâhın altında beliren kuru kafa ve adı; kafadan vuruşta kırmızı, seride yan yana. */
    private fun drawKillPop(c: Canvas) {
        val t = game.killPopT
        if (t <= 0f) return
        val q = Game.KILL_POP - t
        val a = (min(1f, q / 0.07f) * min(1f, t / 0.45f)).coerceIn(0f, 1f)
        val pop = 1f + 0.8f * (1f - min(1f, q / 0.16f))
        val n = game.killPopN.coerceIn(1, 5)
        val y = 676f
        for (k in 0 until n) {
            val x = vw / 2f + (k - (n - 1) / 2f) * 50f
            val s = if (k == n - 1) pop else 1f
            fill.color = Color.argb((150 * a).toInt(), 10, 12, 16)
            c.drawCircle(x, y, 28f * s, fill)
            ring(c, x, y, 28f * s, if (game.killPopHead && k == n - 1) Color.argb((255 * a).toInt(), 255, 60, 45) else Color.argb((230 * a).toInt(), 255, 170, 50))
            put(c, 18, x, y, 36f * s, 36f * s, (255 * a).toInt())
        }
        small.textAlign = Paint.Align.CENTER
        val old = small.color
        small.textSize = 23f
        small.color = Color.argb((240 * a).toInt(), 255, 214, 190)
        c.drawText("${game.killPopName} öldü", vw / 2f, y + 54f, small)
        small.color = old
        small.textSize = 26f
    }

    /** İşaret bayrağı: ucu noktada duran iğne. */
    private fun iconPin(c: Canvas, x: Float, y: Float, s: Float, a: Float = 1f) {
        val path = tmpPath.also { it.reset() }
        path.moveTo(x, y); path.lineTo(x - s * 0.62f, y - s * 1.15f); path.lineTo(x + s * 0.62f, y - s * 1.15f); path.close()
        fill.color = Color.argb((255 * a).toInt(), 40, 190, 255)
        c.drawPath(path, fill)
        c.drawCircle(x, y - s * 1.45f, s * 0.72f, fill)
        fill.color = Color.argb((255 * a).toInt(), 255, 255, 255)
        c.drawCircle(x, y - s * 1.45f, s * 0.30f, fill)
    }

    private val dash = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 4f; color = Color.argb(210, 255, 255, 255); pathEffect = android.graphics.DashPathEffect(floatArrayOf(16f, 12f), 0f) }
    private val gasPath = Path()

    /** Büyük harita: adanın üstten görüntüsü, yer adları, uçağın yolu, sandık, oyuncu ve koyduğu işaret. */
    private fun drawBigMap(c: Canvas) {
        val p = game.player
        val side = 716f
        bigMap.set(vw / 2f - side / 2f, 108f, vw / 2f + side / 2f, 108f + side)
        val k = side / game.world.W
        val ox = bigMap.left
        val oy = bigMap.top
        fill.color = Color.argb(225, 12, 15, 20)
        c.drawRoundRect(ox - 12f, oy - 58f, bigMap.right + 12f, bigMap.bottom + 48f, 18f, 18f, fill)
        val m = game.marks[4]
        text.textAlign = Paint.Align.CENTER
        text.textSize = 28f
        c.drawText(if (m.show) "İşaretlediğin yer:  ${hypot(m.x - p.x, m.z - p.z).toInt()} m" else "Gitmek istediğin yere dokun", vw / 2f, oy - 19f, text)
        text.textSize = 34f
        small.textAlign = Paint.Align.CENTER
        small.textSize = 21f
        c.drawText(if (m.show) (if (p.air > 0) "Yükseklik ${p.y.toInt()} m   •   " else "") + "İşarete dokun: kaldır" else if (p.air > 0) "Yükseklik ${p.y.toInt()} m" else "İşaret ekranda uzaklığıyla görünür", vw / 2f, bigMap.bottom + 32f, small)
        val l = game.lift
        if (survive) {
            sv.drawMap(c, bigMap, ox, oy, k, true)
            c.save()
            c.clipRect(bigMap)
        } else {
            spritePaint.isFilterBitmap = true
            c.drawBitmap(islandPic, null, bigMap, spritePaint)
            c.save()
            c.clipRect(bigMap)
            gasPath.reset()
            gasPath.fillType = Path.FillType.EVEN_ODD
            gasPath.addRect(bigMap.left, bigMap.top, bigMap.right, bigMap.bottom, Path.Direction.CW)
            gasPath.addCircle(ox + Hava.CX * k, oy + Hava.CZ * k, Hava.GAS_R * k, Path.Direction.CW)
            fill.color = Color.argb(75, 130, 200, 30)
            c.drawPath(gasPath, fill)
            if (l.on) {
                c.drawLine(ox + (Hava.CX - l.dx * 120f) * k, oy + (Hava.CZ - l.dz * 120f) * k, ox + (Hava.CX + l.dx * 120f) * k, oy + (Hava.CZ + l.dz * 120f) * k, dash)
            }
            text.textSize = 21f
            for ((n, at) in PLACES) c.drawText(n, ox + at[0] * k, oy + at[1] * k, text)
            text.textSize = 34f
        }
        val a = if (l.on) l else game.cargo
        if (a.on) mapPlane(c, ox + a.x * k, oy + a.z * k, a.yaw, 2f)
        game.crate?.let { if (!it.opened) iconBox(c, ox + it.x * k, oy + it.z * k, 13f) }
        if (m.show) {
            stroke.strokeWidth = 2.5f
            c.drawLine(ox + p.x * k, oy + p.z * k, ox + m.x * k, oy + m.z * k, stroke)
            stroke.strokeWidth = 3f
            iconPin(c, ox + m.x * k, oy + m.z * k, 19f)
        }
        if (survive) sv.badge(c, ox + p.x * k, oy + p.z * k, p.yaw, 13f) else if (!l.on) mapArrow(c, ox + p.x * k, oy + p.z * k, p.yaw, 1.7f)
        c.restore()
        small.textSize = 26f
        c.drawRect(bigMap, stroke)
        val bx = bigMap.right + 46f
        val by = bigMap.top + 34f
        fill.color = Color.argb(230, 170, 35, 30)
        c.drawCircle(bx, by, 36f, fill)
        ring(c, bx, by, 36f, Color.WHITE)
        icon.color = Color.WHITE
        icon.strokeWidth = 6f
        c.drawLine(bx - 13f, by - 13f, bx + 13f, by + 13f, icon)
        c.drawLine(bx + 13f, by - 13f, bx - 13f, by + 13f, icon)
    }

    private fun mapPlane(c: Canvas, x: Float, y: Float, yaw: Float, s: Float) {
        c.save()
        c.translate(x, y)
        c.rotate(Math.toDegrees(yaw.toDouble()).toFloat())
        c.scale(s, s)
        fill.color = Color.WHITE
        c.drawRect(-1.8f, -9f, 1.8f, 9f, fill)
        c.drawRect(-9f, -3f, 9f, 0.5f, fill)
        c.drawRect(-4f, 6.5f, 4f, 9f, fill)
        c.restore()
    }

    private fun mapArrow(c: Canvas, x: Float, y: Float, yaw: Float, s: Float) {
        c.save()
        c.translate(x, y)
        c.rotate(Math.toDegrees(yaw.toDouble()).toFloat())
        c.scale(s, s)
        fill.color = Color.rgb(80, 180, 255)
        val path = tmpPath.also { it.reset() }
        path.moveTo(0f, -9f)
        path.lineTo(-6f, 6f)
        path.lineTo(6f, 6f)
        path.close()
        c.drawPath(path, fill)
        c.restore()
    }

    /** Bomba bölgelerinin ve bombanın ekrandaki işaretleri, metre olarak uzaklıklarıyla. */
    private fun drawMarks(c: Canvas) {
        for (m in game.marks) {
            if (!m.on) continue
            val bomb = m === game.marks[2]
            val box = m === game.marks[3]
            val pin = m === game.marks[4]
            val r = if (bomb) 23f else 22f
            // Nişan noktasına yaklaştıkça silikleşir: hedefi kapatmaz
            val near = ((kotlin.math.hypot(m.sx - vw / 2f, m.sy - 450f) - 70f) / 150f).coerceIn(0f, 1f)
            val a = (0.22f + 0.78f * near) * (if (game.aiming) 0.6f else 1f)
            fill.color = if (bomb) Color.argb((190 * a).toInt(), 200, 40, 30) else Color.argb((130 * a).toInt(), 20, 24, 30)
            if (pin) iconPin(c, m.sx, m.sy + r, 21f, a)
            else c.drawCircle(m.sx, m.sy, r, fill)
            if (!pin) ring(c, m.sx, m.sy, r, if (bomb) Color.argb((230 * a).toInt(), 255, 255, 255) else Color.argb((210 * a).toInt(), 255, 190, 80))
            if (bomb) iconBomb(c, m.sx, m.sy, 13f, a)
            else if (box) iconBox(c, m.sx, m.sy, 11f, a)
            else if (!pin) {
                text.textSize = 28f
                text.alpha = (255 * a).toInt()
                c.drawText(m.label, m.sx, m.sy + 10f, text)
                text.alpha = 255
                text.textSize = 34f
            }
            small.textSize = 20f
            val sa = small.alpha
            small.alpha = (sa * a).toInt()
            small.textAlign = Paint.Align.CENTER
            c.drawText("${m.dist.toInt()} m", m.sx, m.sy + r + 21f, small)
            small.alpha = sa
            small.textSize = 26f
        }
    }

    /** Yardım sandığı simgesi: bantlı kutu. */
    private fun iconBox(c: Canvas, x: Float, y: Float, s: Float, a: Float = 1f) {
        fill.color = Color.argb((255 * a).toInt(), 255, 170, 50)
        c.drawRect(x - s, y - s * 0.8f, x + s, y + s * 0.8f, fill)
        fill.color = Color.argb((255 * a).toInt(), 90, 50, 10)
        c.drawRect(x - s * 0.15f, y - s * 0.8f, x + s * 0.15f, y + s * 0.8f, fill)
        c.drawRect(x - s, y - s * 0.42f, x + s, y - s * 0.22f, fill)
    }

    /** Gazın içindeyken: yeşil bulanık kenarlar ve adanın içini gösteren ok. */
    private fun drawGas(c: Canvas) {
        val p = game.player
        val a = (60f + game.gasIn * 9f).coerceAtMost(130f)
        fill.color = Color.argb((a * 0.55f).toInt(), 120, 175, 30)
        c.drawRect(0f, 0f, vw, 900f, fill)
        fill.color = Color.argb((a * 0.5f).toInt(), 90, 140, 20)
        for (k in 1..3) { val q = 34f * k; c.drawRect(0f, 0f, q, 900f, fill); c.drawRect(vw - q, 0f, vw, 900f, fill); c.drawRect(q, 0f, vw - q, q * 0.7f, fill); c.drawRect(q, 900f - q * 0.7f, vw - q, 900f, fill) }
        c.save()
        c.translate(vw / 2f, 450f)
        c.rotate(Math.toDegrees((kotlin.math.atan2(game.zone.x - p.x, -(game.zone.z - p.z)) - p.yaw).toDouble()).toFloat())
        fill.color = Color.argb(235, 170, 240, 60)
        val path = tmpPath.also { it.reset() }
        path.moveTo(0f, -200f); path.lineTo(-34f, -150f); path.lineTo(0f, -164f); path.lineTo(34f, -150f); path.close()
        c.drawPath(path, fill)
        c.restore()
        small.textAlign = Paint.Align.CENTER
        small.color = Color.rgb(200, 255, 110)
        c.drawText(if (survive) "ALANIN DIŞINDASIN  •  okun gösterdiği yöne kaç" else "ZEHİRLİ GAZ  •  okun gösterdiği yöne kaç", vw / 2f, 560f, small)
        small.color = Color.argb(230, 255, 255, 255)
    }

    /** Havadayken: yükseklik ve ne yapılacağı. */
    private fun drawAir(c: Canvas) {
        val p = game.player
        small.textAlign = Paint.Align.CENTER
        fill.color = Color.argb(150, 10, 14, 20)
        c.drawRoundRect(vw / 2f - 365f, 762f, vw / 2f + 365f, 862f, 16f, 16f, fill)
        c.drawText("Yükseklik  ${p.y.toInt()} m", vw / 2f, 803f, text)
        c.drawText(when (p.air) {
            Hava.IN_PLANE -> "Parmağınla bak, inmek istediğin yerin üstünde ATLA"
            Hava.FALLING -> "GÖĞE BAK: uzağa süzül  •  YERE BAK: dik dal"
            else -> "SAĞ / SOL: dön  •  İLERİ: hızlan  •  GERİ: frenle"
        }, vw / 2f, 843f, small)
    }

    /** Uçaktan atlama / paraşüt açma düğmesi (ateş düğmesinin yerinde). */
    private fun drawLeap(c: Canvas) {
        val p = game.player
        if (p.air == Hava.CHUTE) return
        val plane = p.air == Hava.IN_PLANE
        fill.color = if (plane) Color.argb(230, 214, 96, 14) else Color.argb(230, 30, 110, 175)
        c.drawCircle(bFire.x, bFire.y, bFire.r, fill)
        ring(c, bFire.x, bFire.y, bFire.r, Color.WHITE)
        iconChute(c, bFire.x, bFire.y - 22f, 40f)
        text.textAlign = Paint.Align.CENTER
        text.textSize = if (plane) 34f else 28f
        c.drawText(if (plane) "ATLA" else "PARAŞÜT", bFire.x, bFire.y + 58f, text)
        text.textSize = 34f
    }

    private fun iconChute(c: Canvas, x: Float, y: Float, s: Float) {
        fill.color = Color.WHITE
        arcRect.set(x - s, y - s, x + s, y + s)
        c.drawArc(arcRect, 180f, 180f, true, fill)
        icon.color = Color.WHITE
        icon.strokeWidth = 3f
        for (k in -1..1) c.drawLine(x + k * s * 0.92f, y, x, y + s * 0.95f, icon)
        c.drawCircle(x, y + s * 1.0f, s * 0.15f, fill)
    }

    private fun pic(c: Canvas, n: String, x: Float, y: Float, s: Float, alpha: Int = 255) {
        iconPaint.alpha = alpha
        iconRect.set(x - s / 2f, y - s / 2f, x + s / 2f, y + s / 2f)
        c.drawBitmap(bagPic(n), null, iconRect, iconPaint)
        iconPaint.alpha = 255
    }

    /** Yuvarlak sağlık düğmesi: malzemenin resmi, sayısı, kullanırken dolan halka. */
    private fun medBtn(c: Canvas, k: Int, x: Float, y: Float, r: Float) {
        val p = game.player
        val has = p.meds[k] > 0
        val on = p.healT > 0f && p.healKind == k
        fill.color = if (on) Color.argb(200, 40, 140, 70) else Color.argb(150, 20, 20, 24)
        c.drawCircle(x, y, r, fill)
        ring(c, x, y, r, if (has) Color.argb(200, 255, 255, 255) else Color.argb(90, 255, 255, 255))
        pic(c, "ilac$k", x, y, r * 1.35f, if (has) 255 else 90)
        badge(c, x + r * 0.74f, y + r * 0.74f, p.meds[k].toString())
        // Ağrı kesicinin etkisi sürerken yeşil halka azalır
        val f = if (on) 1f - p.healT / Hava.MED_TIME[k] else if (k == Hava.PAIN && p.regen > 0f) p.regen / Hava.REGEN else 0f
        if (f > 0f) {
            icon.color = Color.rgb(120, 240, 130)
            icon.strokeWidth = 7f
            arcRect.set(x - r - 6f, y - r - 6f, x + r + 6f, y + r + 6f)
            c.drawArc(arcRect, -90f, 360f * f, false, icon)
            icon.color = Color.WHITE
        }
    }

    /** Tek sağlık düğmesi ve hemen üstündeki ok. */
    private fun drawMedBtn(c: Canvas) {
        val p = game.player
        medBtn(c, if (p.healT > 0f) p.healKind.coerceIn(0, 2) else medNow(), bMed.x, bMed.y, bMed.r)
        fill.color = if (medOpen) Color.argb(210, 40, 140, 70) else Color.argb(150, 20, 20, 24)
        c.drawRoundRect(medArrow, 14f, 14f, fill)
        stroke.strokeWidth = 2f
        c.drawRoundRect(medArrow, 14f, 14f, stroke)
        stroke.strokeWidth = 3f
        icon.color = Color.WHITE
        icon.strokeWidth = 6f
        val s = if (medUp() != medOpen) 1f else -1f
        val ax = medArrow.centerX()
        val ay = medArrow.centerY()
        c.drawLine(ax - 17f, ay + 7f * s, ax, ay - 8f * s, icon)
        c.drawLine(ax, ay - 8f * s, ax + 17f, ay + 7f * s, icon)
    }

    /** Sırt çantası düğmesi. */
    private fun drawBagBtn(c: Canvas) {
        roundBtn(c, bBag, bagOpen)
        sprite(c, "canta", bBag.x, bBag.y, 48f) { iconBag(it, 0f, 0f, 27f) }
    }

    private fun iconBag(c: Canvas, x: Float, y: Float, s: Float) {
        icon.color = Color.WHITE
        icon.strokeWidth = 4f
        arcRect.set(x - s * 0.36f, y - s * 1.12f, x + s * 0.36f, y - s * 0.42f)
        c.drawArc(arcRect, 180f, 180f, false, icon)
        fill.color = Color.WHITE
        c.drawRoundRect(x - s * 0.78f, y - s * 0.80f, x + s * 0.78f, y + s, s * 0.42f, s * 0.42f, fill)
        c.drawRoundRect(x - s * 1.04f, y + s * 0.02f, x - s * 0.86f, y + s * 0.80f, 5f, 5f, fill)
        c.drawRoundRect(x + s * 0.86f, y + s * 0.02f, x + s * 1.04f, y + s * 0.80f, 5f, 5f, fill)
        fill.color = Color.rgb(46, 50, 58)
        c.drawRoundRect(x - s * 0.50f, y + s * 0.12f, x + s * 0.50f, y + s * 0.74f, 6f, 6f, fill)
        c.drawRect(x - s * 0.52f, y - s * 0.34f, x + s * 0.52f, y - s * 0.22f, fill)
        fill.color = Color.WHITE
        c.drawRect(x - s * 0.10f, y + s * 0.12f, x + s * 0.10f, y + s * 0.36f, fill)
    }

    /** Küçük kamera düğmesi: insan simgesi ve şu anki görünüm (1. ya da 3. şahıs). */
    private fun drawViewBtn(c: Canvas) {
        roundBtn(c, bView, false)
        val x = bView.x - 10f
        val y = bView.y
        fill.color = Color.WHITE
        c.drawCircle(x, y - 11f, 7.5f, fill)
        c.drawRoundRect(x - 11f, y - 1f, x + 11f, y + 19f, 8f, 8f, fill)
        text.textAlign = Paint.Align.CENTER
        text.textSize = 28f
        text.color = Color.rgb(255, 210, 120)
        c.drawText(if (game.thirdPerson) "3" else "1", x + 25f, y + 12f, text)
        text.color = Color.WHITE
        text.textSize = 34f
    }

    /** Gülen yüz: hareketler listesini açar. */
    private fun drawMoveBtn(c: Canvas) {
        roundBtn(c, bMove, moveOpen)
        val x = bMove.x
        val y = bMove.y
        icon.strokeWidth = 4f
        c.drawCircle(x, y, 19f, icon)
        fill.color = Color.WHITE
        c.drawCircle(x - 7f, y - 5f, 3.2f, fill)
        c.drawCircle(x + 7f, y - 5f, 3.2f, fill)
        arcRect.set(x - 10f, y - 8f, x + 10f, y + 11f)
        c.drawArc(arcRect, 20f, 140f, false, icon)
    }

    /** Hareket listesi: kilitliler kaçıncı seviyede açılacağını gösterir. */
    private fun drawMoves(c: Canvas) {
        fill.color = Color.argb(214, 12, 14, 20)
        c.drawRect(vw / 2f - 470f, 160f, vw / 2f + 470f, 660f, fill)
        text.textAlign = Paint.Align.CENTER
        text.textSize = 32f
        text.color = Color.rgb(255, 190, 110)
        c.drawText("HAREKETLER", vw / 2f, 204f, text)
        for ((i, l) in Career.MOVES.withIndex()) {
            val q = moveCells[i]
            val open = career.open(l)
            careerView.pic(l)?.let { c.drawBitmap(it, null, q, iconPaint) }
            if (!open) { fill.color = Color.argb(168, 6, 8, 12); c.drawRect(q.left, q.top, q.right, q.bottom, fill) }
            text.textSize = 24f
            text.color = if (open) Color.WHITE else Color.rgb(150, 156, 168)
            c.drawText(if (open) l.name else "Seviye ${l.level}", q.centerX(), q.bottom + 30f, text)
        }
        text.color = Color.WHITE
        text.textSize = 34f
    }

    /** Çanta: kask, yelek, sağlık malzemeleri, silahlar ve bombalar. Malzemeye dokununca kullanılır. */
    private fun drawBag(c: Canvas) {
        val p = game.player
        val r = bagRect
        val drop = game.hava
        r.top = bagTop
        fill.color = Color.argb(236, 18, 22, 29)
        c.drawRoundRect(r, 16f, 16f, fill)
        fill.color = Color.rgb(255, 132, 24)
        c.drawRect(r.left + 16f, r.top + 66f, r.right - 16f, r.top + 69f, fill)
        text.textAlign = Paint.Align.LEFT
        c.drawText("ÇANTA", r.left + 20f, r.top + 49f, text)
        text.textAlign = Paint.Align.CENTER
        fill.color = Color.argb(235, 150, 50, 40)
        c.drawCircle(r.right - 38f, r.top + 35f, 24f, fill)
        icon.color = Color.WHITE
        icon.strokeWidth = 5f
        c.drawLine(r.right - 47f, r.top + 26f, r.right - 29f, r.top + 44f, icon)
        c.drawLine(r.right - 47f, r.top + 44f, r.right - 29f, r.top + 26f, icon)
        fun card(x0: Float, y0: Float, x1: Float, y1: Float, lit: Boolean) {
            fill.color = if (lit) Color.argb(255, 52, 60, 74) else Color.argb(255, 32, 36, 44)
            c.drawRoundRect(x0, y0, x1, y1, 10f, 10f, fill)
        }
        // Kask, yelek ve çantanın kendisi
        if (drop) for (k in 0..2) {
            val lv = if (k == 0) p.helmet else if (k == 1) p.vest else p.bag
            val hp = if (k == 0) p.helmetHp else p.vestHp
            val x0 = r.left + 16f + k * 218f
            card(x0, 182f, x0 + 212f, 276f, lv > 0)
            pic(c, arrayOf("kask", "yelek", "canta")[k] + max(1, lv), x0 + 46f, 229f, 84f, if (lv > 0) 255 else 60)
            small.textAlign = Paint.Align.LEFT
            small.textSize = 21f
            c.drawText((if (lv > 0) "$lv. sv. " else "") + arrayOf("kask", "yelek", "çanta")[k], x0 + 90f, 210f, small)
            small.textSize = 18f
            if (k == 2) c.drawText(if (lv == 1) "Küçük" else if (lv == 2) "Orta" else "Büyük", x0 + 90f, 238f, small)
            else if (lv > 0) {
                c.drawText("Hasar -%${(Hava.ARMOR_CUT[lv] * 100f + 0.5f).toInt()}", x0 + 90f, 236f, small)
                fill.color = Color.argb(255, 16, 18, 22)
                c.drawRoundRect(x0 + 90f, 248f, x0 + 202f, 260f, 6f, 6f, fill)
                val q = (hp / Hava.ARMOR_HP[lv]).coerceIn(0f, 1f)
                fill.color = if (q > 0.5f) Color.rgb(120, 220, 130) else if (q > 0.25f) Color.rgb(240, 190, 60) else Color.rgb(235, 80, 60)
                c.drawRoundRect(x0 + 92f, 250f, x0 + 92f + 108f * max(0.05f, q), 258f, 4f, 4f, fill)
            } else c.drawText("Yerden bul", x0 + 90f, 238f, small)
        }
        small.textAlign = Paint.Align.LEFT
        small.textSize = 22f
        if (drop) c.drawText("SAĞLIK  •  kullanmak için dokun", r.left + 20f, 301f, small)
        val fresh = System.nanoTime() - bagNoteAt < 2200000000L
        small.color = if (fresh) Color.rgb(255, 150, 110) else if (bagPick >= 0) Color.rgb(255, 205, 110) else Color.argb(230, 255, 255, 255)
        c.drawText(if (fresh) bagNote else if (bagPick >= 0) "${Weapons.ZOOM[bagPick]}x seçildi  •  takmak için silaha dokun" else "DÜRBÜNLER  •  seç, sonra silaha dokun", r.left + 20f, 484f, small)
        small.color = Color.argb(230, 255, 255, 255)
        c.drawText("SİLAHLAR  •  sökmek için dürbününe dokun", r.left + 20f, 615f, small)
        small.textAlign = Paint.Align.CENTER
        for (k in 0..5) {
            val b = bagScopes[k]
            val n = stockOf(k)
            card(b.left, b.top, b.right, b.bottom, n > 0)
            if (bagPick == k) { stroke.color = Color.rgb(255, 170, 50); stroke.strokeWidth = 4f; c.drawRoundRect(b, 10f, 10f, stroke) }
            pic(c, "durbun$k", b.centerX(), b.top + 40f, 78f, if (n > 0) 255 else 60)
            small.textSize = 22f
            c.drawText("${Weapons.ZOOM[k]}x" + (if (drop && n > 1) "  ($n)" else ""), b.centerX(), b.bottom - 9f, small)
        }
        if (drop) for (k in 0..2) {
            val b = bagMeds[k]
            val n = p.meds[k]
            card(b.left, b.top, b.right, b.bottom, n > 0)
            pic(c, "ilac$k", b.centerX(), b.top + 42f, 78f, if (n > 0) 255 else 70)
            text.textSize = 27f
            text.textAlign = Paint.Align.RIGHT
            c.drawText("$n/${Hava.medMax(k, p.bag)}", b.right - 10f, b.top + 30f, text)
            text.textAlign = Paint.Align.CENTER
            text.textSize = 34f
            small.textSize = 23f
            c.drawText(Hava.MED_NAMES[k], b.centerX(), b.top + 100f, small)
            small.textSize = 20f
            small.color = Color.rgb(170, 240, 175)
            c.drawText(when (k) { Hava.PAIN -> "+${Hava.REGEN.toInt()} can, yavaş"; Hava.BANDAGE -> "+${Hava.BANDAGE_HP.toInt()} can"; else -> "Canı doldurur" }, b.centerX(), b.top + 122f, small)
            small.color = Color.argb(200, 255, 255, 255)
            small.textSize = 18f
            c.drawText("${Math.round(Hava.MED_TIME[k])} saniye", b.centerX(), b.top + 142f, small)
            small.color = Color.argb(230, 255, 255, 255)
        }
        for (k in 0..2) {
            val b = bagItems[k]
            val w = if (k == 0) p.primary else if (k == 1) p.side else null
            val n = p.nades.sum()
            card(b.left, b.top, b.right, b.bottom, if (k == 2) n > 0 else w != null)
            small.textSize = 21f
            if (k == 2) {
                val kind = (0..2).firstOrNull { p.nades[it] > 0 } ?: 0
                pic(c, arrayOf("el", "sis", "flas")[kind], b.centerX() - 34f, b.top + 44f, 76f, if (n > 0) 255 else 70)
                c.drawText("x$n", b.centerX() + 42f, b.top + 52f, text)
                c.drawText(Weapons.NADE_NAMES[kind], b.centerX(), b.bottom - 14f, small)
            } else if (w != null) {
                val g = gunPic(w)
                val f = min(184f / g.width, 56f / g.height)
                iconRect.set(b.centerX() - g.width * f / 2f, b.top + 42f - g.height * f / 2f, b.centerX() + g.width * f / 2f, b.top + 42f + g.height * f / 2f)
                c.drawBitmap(g, null, iconRect, iconPaint)
                small.textSize = 18f
                c.drawText("${w.name}  •  ${p.mag[1 - k]}", b.centerX(), b.top + 79f, small)
                // Üstündeki dürbün
                val q = bagFits[k]
                val on = game.optic(p, 1 - k)
                val good = bagPick in 0..Weapons.maxOptic(w)
                fill.color = if (bagPick >= 0) (if (good) Color.argb(255, 40, 120, 66) else Color.argb(255, 100, 40, 36)) else Color.argb(255, 20, 23, 29)
                c.drawRoundRect(q, 8f, 8f, fill)
                small.textSize = 20f
                if (bagPick >= 0) c.drawText(if (good) "TAK" else "en çok ${Weapons.ZOOM[Weapons.maxOptic(w)]}x", q.centerX(), q.centerY() + 7f, small)
                else if (on >= 0) {
                    pic(c, "durbun$on", q.left + 36f, q.centerY(), 50f)
                    c.drawText("${Weapons.ZOOM[on]}x", q.centerX() + 8f, q.centerY() + 7f, small)
                    icon.color = Color.rgb(255, 130, 110)
                    icon.strokeWidth = 4f
                    val e = q.right - 24f
                    c.drawLine(e - 8f, q.centerY() - 8f, e + 8f, q.centerY() + 8f, icon)
                    c.drawLine(e - 8f, q.centerY() + 8f, e + 8f, q.centerY() - 8f, icon)
                    icon.color = Color.WHITE
                } else c.drawText("dürbün yok", q.centerX(), q.centerY() + 7f, small)
            }
        }
        small.textSize = 26f
    }

    /** Sağlık ve çanta düğmeleri, açılan liste, kullanma çubuğu. */
    private fun drawMeds(c: Canvas) {
        val p = game.player
        drawBagBtn(c)
        if (!bagOpen) drawMedBtn(c)
        if (medOpen && !bagOpen) {
            val y0 = min(medY(0), medY(2)) - 56f
            fill.color = Color.argb(140, 14, 17, 22)
            c.drawRoundRect(bMed.x - 58f, y0, bMed.x + 58f, y0 + 316f, 26f, 26f, fill)
            for (r in 0..2) medBtn(c, medRows[r], bMed.x, medY(r), 44f)
        }
        small.textAlign = Paint.Align.CENTER
        if (p.healT > 0f) {
            val f = 1f - p.healT / Hava.MED_TIME[p.healKind.coerceIn(0, 2)]
            fill.color = Color.argb(170, 0, 0, 0)
            c.drawRoundRect(vw / 2f - 220f, 652f, vw / 2f + 220f, 680f, 10f, 10f, fill)
            fill.color = Color.rgb(120, 240, 130)
            c.drawRoundRect(vw / 2f - 215f, 657f, vw / 2f - 215f + 430f * f, 675f, 8f, 8f, fill)
            c.drawText("${Hava.MED_NAMES[p.healKind.coerceIn(0, 2)]} kullanılıyor  •  iptal: ateş", vw / 2f, 712f, small)
        } else if (game.medNoteT > 0f) {
            small.color = Color.rgb(170, 255, 170)
            c.drawText(game.medNote, vw / 2f, 680f, small)
            small.color = Color.argb(230, 255, 255, 255)
        }
    }

    /** Fitilli küçük bomba simgesi. */
    private fun iconBomb(c: Canvas, x: Float, y: Float, s: Float, a: Float = 1f) {
        val white = Color.argb((255 * a).toInt(), 255, 255, 255)
        fill.color = white
        c.drawRect(x - s, y - s * 0.45f, x + s, y + s * 0.8f, fill)
        fill.color = Color.argb((255 * a).toInt(), 200, 40, 30)
        c.drawRect(x - s * 0.36f, y - s * 0.45f, x - s * 0.24f, y + s * 0.8f, fill)
        c.drawRect(x + s * 0.24f, y - s * 0.45f, x + s * 0.36f, y + s * 0.8f, fill)
        icon.color = white
        icon.strokeWidth = 3f
        c.drawLine(x, y - s * 0.45f, x + s * 0.35f, y - s * 0.95f, icon)
        c.drawLine(x + s * 0.35f, y - s * 0.95f, x + s * 0.8f, y - s * 0.8f, icon)
        icon.color = Color.WHITE
    }

    /** Bomba kimde yazısı ve basılı tutulan KUR / İMHA ET düğmesi. */
    private fun drawBombUi(c: Canvas) {
        val b = game.bomb
        val who = b.carrier
        if (game.attacking && b.state == Bomb.CARRIED && who != null) {
            val mine = who === game.player
            fill.color = if (mine) Color.argb(220, 190, 95, 20) else Color.argb(150, 20, 24, 30)
            c.drawRoundRect(20f, 322f, 310f, 362f, 12f, 12f, fill)
            iconBomb(c, 48f, 343f, 13f)
            small.textAlign = Paint.Align.LEFT
            small.textSize = 24f
            c.drawText(if (mine) "BOMBA SENDE" else "Bomba: ${who.name}", 78f, 351f, small)
            small.textSize = 26f
            small.textAlign = Paint.Align.CENTER
        }
        if (game.useHint.isNotEmpty() && game.player.alive && game.phase == Game.LIVE) {
            small.textAlign = Paint.Align.CENTER
            val hw = small.measureText(game.useHint) / 2f + 24f
            fill.color = Color.argb(160, 15, 18, 24)
            c.drawRoundRect(vw / 2f - hw, 664f, vw / 2f + hw, 712f, 12f, 12f, fill)
            c.drawText(game.useHint, vw / 2f, 697f, small)
        }
        val u = game.canUse
        if (u == 0 || game.phase != Game.LIVE) return
        val f = game.useFrac
        fill.color = if (u == 1) Color.argb(225, 190, 80, 20) else Color.argb(225, 25, 110, 170)
        c.drawCircle(bUse.x, bUse.y, bUse.r, fill)
        ring(c, bUse.x, bUse.y, bUse.r, Color.WHITE)
        iconBomb(c, bUse.x, bUse.y - 16f, 22f)
        small.textAlign = Paint.Align.CENTER
        c.drawText(if (u == 1) "KUR" else "İMHA ET", bUse.x, bUse.y + 40f, small)
        if (f > 0f) {
            icon.color = Color.rgb(120, 240, 130)
            icon.strokeWidth = 10f
            arcRect.set(bUse.x - bUse.r - 9f, bUse.y - bUse.r - 9f, bUse.x + bUse.r + 9f, bUse.y + bUse.r + 9f)
            c.drawArc(arcRect, -90f, 360f * f, false, icon)
            icon.color = Color.WHITE
            // Ortadaki ilerleme çubuğu
            fill.color = Color.argb(170, 0, 0, 0)
            c.drawRoundRect(vw / 2f - 220f, 212f, vw / 2f + 220f, 240f, 10f, 10f, fill)
            fill.color = Color.rgb(120, 240, 130)
            c.drawRoundRect(vw / 2f - 215f, 217f, vw / 2f - 215f + 430f * f, 235f, 8f, 8f, fill)
            c.drawText(if (u == 1) "Bomba kuruluyor…" else "Bomba imha ediliyor…", vw / 2f, 198f, small)
        } else c.drawText(if (u == 1) "Kurmak için düğmeye basılı tut" else "İmha için düğmeye basılı tut", vw / 2f, 600f, small)
    }

    private fun drawBuyButton(c: Canvas) {
        button(c, buyRect, "      SATIN AL", Color.argb(210, 40, 120, 60), 32f)
        sprite(c, "sepet", buyRect.left + 62f, buyRect.centerY(), 48f) { iconCart(it, 0f, 0f, 26f) }
    }

    /** Skor tablosu düğmesi: üç satırlı liste simgesi. */
    private fun drawScoreButton(c: Canvas) {
        roundBtn(c, bScore, scoreOpen)
        fill.color = Color.WHITE
        for (k in -1..1) {
            c.drawRect(bScore.x - 18f, bScore.y + k * 11f - 3f, bScore.x - 11f, bScore.y + k * 11f + 3f, fill)
            c.drawRect(bScore.x - 6f, bScore.y + k * 11f - 3f, bScore.x + 18f, bScore.y + k * 11f + 3f, fill)
        }
    }

    /** Takım arkadaşlarının başındaki isimler. */
    private fun drawTags(c: Canvas) {
        small.textAlign = Paint.Align.CENTER
        small.textSize = 22f
        small.color = Color.rgb(150, 210, 255)
        for (f in game.fighters) if (f.tagOn) c.drawText(f.name, f.tagX, f.tagY, small)
        small.color = Color.argb(230, 255, 255, 255)
        small.textSize = 26f
    }

    private fun teamColor(t: Int) = if (t == 0) Color.rgb(120, 200, 255) else Color.rgb(255, 125, 115)

    /** Sağ üst: kim kimi neyle vurdu. */
    private fun drawFeed(c: Canvas) {
        small.textSize = 23f
        small.textAlign = Paint.Align.LEFT
        var y = 40f
        for (f in game.feed) {
            val a = (f.life.coerceIn(0f, 1f) * 255).toInt()
            val ic = icons[f.icon]
            val ih = if (f.icon == 5) 30f else 28f
            val iw = ih * ic.width / ic.height
            val w1 = small.measureText(f.killer)
            val w2 = iw + 28f + (if (f.head) 34f else 0f)
            val w3 = small.measureText(f.victim)
            var x = vw - 24f - w1 - w2 - w3
            fill.color = Color.argb(a * 110 / 255, 0, 0, 0)
            c.drawRoundRect(x - 10f, y - 25f, vw - 14f, y + 9f, 8f, 8f, fill)
            small.color = teamColor(f.killerTeam); small.alpha = a
            c.drawText(f.killer, x, y, small); x += w1
            iconPaint.alpha = a
            iconRect.set(x + 14f, y - 8f - ih / 2f, x + 14f + iw, y - 8f + ih / 2f)
            c.drawBitmap(ic, null, iconRect, iconPaint)
            if (f.head) {
                // Kafadan vuruş: kırmızı hedef
                val hx = x + iw + 14f + 19f
                val hy = y - 8f
                cross.color = Color.argb(a, 255, 90, 80)
                stroke.color = Color.argb(a, 255, 90, 80)
                c.drawCircle(hx, hy, 8f, stroke)
                c.drawLine(hx - 13f, hy, hx - 4f, hy, cross); c.drawLine(hx + 4f, hy, hx + 13f, hy, cross)
                c.drawLine(hx, hy - 13f, hx, hy - 4f, cross); c.drawLine(hx, hy + 4f, hx, hy + 13f, cross)
                cross.color = Color.rgb(120, 255, 140)
                stroke.color = Color.argb(200, 255, 255, 255)
            }
            x += w2
            small.color = teamColor(f.victimTeam); small.alpha = a
            c.drawText(f.victim, x, y, small)
            y += 38f
        }
        small.color = Color.argb(230, 255, 255, 255)
        small.textSize = 26f
        small.textAlign = Paint.Align.CENTER
    }

    /** Ölünce: önce öldüren kişi, sonra izlenen takım arkadaşı. */
    private fun drawSpectate(c: Canvas) {
        val k = game.killer
        val s = game.spec
        fill.color = Color.argb(170, 0, 0, 0)
        if (k != null && game.killT > 0f) {
            c.drawRoundRect(vw / 2f - 380f, 640f, vw / 2f + 380f, 775f, 18f, 18f, fill)
            c.drawText("SENİ ÖLDÜREN", vw / 2f, 675f, small)
            big.textSize = 48f
            big.color = teamColor(k.team)
            c.drawText(k.name, vw / 2f, 723f, big)
            big.color = Color.WHITE
            big.textSize = 64f
            c.drawText("${game.killerHow}   •   Kalan canı: ${game.killerHp}   •   ${kotlin.math.ceil(game.killT).toInt()} sn", vw / 2f, 760f, small)
        } else if (s != null && s !== game.player && (survive || s.team == game.player.team)) {
            c.drawRoundRect(vw / 2f - 330f, 672f, vw / 2f + 330f, 775f, 18f, 18f, fill)
            text.color = teamColor(0)
            c.drawText("İzlenen: ${s.name}", vw / 2f, 716f, text)
            text.color = Color.WHITE
            c.drawText(if (s.alive) "Can: ${kotlin.math.ceil(s.hp).toInt()}   •   ${s.weapon.name}" else "Öldü", vw / 2f, 757f, small)
            if (game.phase == Game.LIVE && (survive || game.aliveCount(0) > 1)) {
                button(c, bPrev, "◀  ÖNCEKİ", Color.argb(210, 40, 70, 110), 28f)
                button(c, bNext, "SONRAKİ  ▶", Color.argb(210, 40, 70, 110), 28f)
            }
        } else if (k == null) {
            c.drawRoundRect(vw / 2f - 330f, 690f, vw / 2f + 330f, 760f, 18f, 18f, fill)
            c.drawText(if (game.diedInGas) (if (survive) "Alanın dışında zehirlendin" else "Zehirli gazda öldün") else if (game.mode == Game.BOMB && game.bomb.state == Bomb.EXPLODED) "Bomba patlamasında öldün" else "Kendi bombanla öldün", vw / 2f, 737f, text)
        }
    }

    /** Skor tablosu: iki takım yan yana; isim, öldürme, ölüm ve durum. */
    private fun drawScores(c: Canvas, top: Float) {
        val half = min(640f, vw / 2f - 40f)
        // Takımsız türde sıralama iki sütuna bölünür: önce ilk yarı
        val rank = if (game.ffa) game.ranking() else null
        val race = game.mode == Game.RACE
        // Kalabalık türde yalnız baştakiler; oyuncu daha gerideyse son satırda kendisi
        val rows = if (survive) min(8, (((if (game.phase == Game.MATCH_END) 760f else 890f) - top - 128f) / 62f).toInt()) else game.teamSize
        val table = if (rank == null || rank.size <= rows * 2) rank else rank.subList(0, rows * 2).let { if (game.player in it) it else it.subList(0, rows * 2 - 1) + game.player }
        val bottom = top + 118f + rows * 62f
        fill.color = Color.argb(225, 16, 18, 24)
        c.drawRoundRect(vw / 2f - half - 16f, top - 10f, vw / 2f + half + 16f, bottom + 10f, 20f, 20f, fill)
        for (t in 0..1) {
            val l = if (t == 0) vw / 2f - half else vw / 2f + 8f
            val w = half - 8f
            fill.color = if (rank != null) Color.argb(230, 58, 64, 78) else if (t == 0) Color.argb(230, 30, 80, 140) else Color.argb(230, 140, 45, 40)
            c.drawRoundRect(l, top, l + w, top + 58f, 12f, 12f, fill)
            text.textSize = 34f
            text.color = Color.WHITE
            text.textAlign = Paint.Align.LEFT
            c.drawText(if (rank != null) (if (t == 0) Game.MODE_NAMES[game.mode].uppercase(java.util.Locale("tr")) else "") else if (t == 0) "MAVİ TAKIM" else "KIRMIZI TAKIM", l + 18f, top + 41f, text)
            text.textAlign = Paint.Align.RIGHT
            if (rank == null) c.drawText((if (t == 0) game.pScore else game.bScore).toString(), l + w - 18f, top + 41f, text)
            val cx = floatArrayOf(l + w * 0.50f, l + w * 0.69f, l + w * 0.88f)
            small.textSize = 23f
            small.color = Color.argb(190, 255, 255, 255)
            small.textAlign = Paint.Align.LEFT
            c.drawText("İsim", l + 18f, top + 96f, small)
            small.textAlign = Paint.Align.CENTER
            c.drawText("Öldürme", cx[0], top + 96f, small)
            c.drawText(if (survive) "" else "Ölüm", cx[1], top + 96f, small)
            c.drawText(if (race) "Silah" else "Durum", cx[2], top + 96f, small)
            small.textSize = 26f
            var y = top + 112f
            for (f in table?.subList(min(table.size, t * rows), min(table.size, (t + 1) * rows)) ?: game.fighters.filter { it.team == t }.sortedByDescending { it.kills * 100 - it.deaths }) {
                fill.color = if (f === game.player) Color.argb(120, 60, 130, 210) else Color.argb(70, 255, 255, 255)
                c.drawRoundRect(l, y, l + w, y + 56f, 10f, 10f, fill)
                val a = if (f.alive) 255 else 130
                text.textSize = 30f
                text.color = teamColor(if (rank != null) f.team else t); text.alpha = a
                text.textAlign = Paint.Align.LEFT
                c.drawText((if (rank != null) "${rank.indexOf(f) + 1}. " else "") + f.name, l + 18f, y + 39f, text)
                text.color = Color.WHITE; text.alpha = a
                text.textAlign = Paint.Align.CENTER
                c.drawText(f.kills.toString(), cx[0], y + 39f, text)
                if (!survive) c.drawText(f.deaths.toString(), cx[1], y + 39f, text)
                small.color = if (f.alive) Color.rgb(130, 235, 140) else Color.rgb(255, 120, 110)
                if (race) small.color = Color.rgb(255, 210, 120)
                c.drawText(if (race) "${min(f.level + 1, Game.LADDER.size)}/${Game.LADDER.size}" else if (f.alive) "Hayatta" else "Öldü", cx[2], y + 37f, small)
                y += 62f
            }
        }
        text.textSize = 34f
        text.alpha = 255
        text.color = Color.WHITE
        text.textAlign = Paint.Align.CENTER
        small.color = Color.argb(230, 255, 255, 255)
        small.textAlign = Paint.Align.CENTER
    }

    /** Joystick, ateş ve hareket düğmeleri (oyunda ve düğme taşıma ekranında). */
    private fun drawControls(c: Canvas) {
        val p = game.player
        val w = p.weapon
        drawScoreButton(c)
        val jx = bJoy.x
        val jy = bJoy.y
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
        // Koşarken çubuğun kenarı turuncu yanar
        val runs = joyOn && input.run && p.air == 0
        if (runs) {
            stroke.color = Color.rgb(255, 160, 50)
            stroke.strokeWidth = 8f
            c.drawCircle(jx, jy, 110f, stroke)
            stroke.strokeWidth = 3f
        }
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
        fill.color = if (runs) Color.argb(225, 255, 170, 70) else Color.argb(if (joyOn) 200 else 120, 230, 230, 235)
        c.drawCircle(kx, ky, 48f, fill)
        stroke.color = Color.argb(200, 255, 255, 255)

        if (p.air > 0) { drawLeap(c); return }
        val car = p.car
        if (car != null || game.nearCar != null && survive) {
            fill.color = if (car != null) Color.argb(215, 130, 44, 34) else Color.argb(225, 34, 112, 60)
            c.drawCircle(bCar.x, bCar.y, bCar.r, fill)
            ring(c, bCar.x, bCar.y, bCar.r, Color.WHITE)
            sv.drawCarIcon(c, bCar.x, bCar.y - 12f, 23f, car != null)
            small.textAlign = Paint.Align.CENTER
            c.drawText(if (car != null) "İN" else "BİN", bCar.x, bCar.y + 40f, small)
            if (car == null) { small.textAlign = Paint.Align.RIGHT; c.drawText(Arac.NAMES[game.nearCar?.kind ?: 0], bCar.x - bCar.r - 10f, bCar.y + 6f, small); small.textAlign = Paint.Align.CENTER }
        }
        if (car == null && survive && game.nearDoor != null) {
            // Açık kapıyı kapatma: küçük düğme
            fill.color = Color.argb(170, 24, 28, 34)
            c.drawCircle(bDoor.x, bDoor.y, bDoor.r, fill)
            ring(c, bDoor.x, bDoor.y, bDoor.r, Color.argb(210, 255, 255, 255))
            fill.color = Color.argb(235, 214, 160, 96)
            c.drawRect(bDoor.x - 10f, bDoor.y - 25f, bDoor.x + 10f, bDoor.y + 7f, fill)
            fill.color = Color.argb(255, 40, 30, 20)
            c.drawCircle(bDoor.x + 5f, bDoor.y - 8f, 2.4f, fill)
            small.textAlign = Paint.Align.CENTER
            c.drawText("KAPAT", bDoor.x, bDoor.y + 27f, small)
        }
        if (car != null) {
            fill.color = if (input.use) Color.argb(210, 170, 60, 30) else Color.argb(130, 20, 20, 24)
            c.drawCircle(bFire.x, bFire.y, bFire.r, fill)
            ring(c, bFire.x, bFire.y, bFire.r, Color.argb(220, 255, 255, 255))
            text.textSize = 30f
            c.drawText("EL", bFire.x, bFire.y - 6f, text)
            c.drawText("FRENİ", bFire.x, bFire.y + 28f, text)
            text.textSize = 34f
            return
        }
        // Ateş düğmeleri (mermi simgesi)
        val firing = input.fire
        fill.color = if (firing) Color.argb(200, 70, 70, 76) else Color.argb(120, 20, 20, 24)
        c.drawCircle(bFire.x, bFire.y, bFire.r, fill)
        ring(c, bFire.x, bFire.y, bFire.r, if (firing) Color.rgb(255, 200, 80) else Color.argb(220, 255, 255, 255))
        val nade = game.nadeOut
        if (nade) nadeIcon(c, game.nadeKind, bFire.x, bFire.y, 58f, true) else if (p.melee) put(c, w.id, bFire.x, bFire.y, 130f, if (p.slot == 3) 84f else 60f, 255) else sprite(c, "mermiB", bFire.x, bFire.y, 98f) { iconBullet(it, 0f, 0f, 62f) }
        fill.color = Color.argb(100, 20, 20, 24)
        c.drawCircle(bFire2.x, bFire2.y, bFire2.r, fill)
        ring(c, bFire2.x, bFire2.y, bFire2.r, Color.argb(200, 255, 200, 80))
        if (nade) nadeIcon(c, game.nadeKind, bFire2.x, bFire2.y, 36f, true) else if (p.melee) put(c, w.id, bFire2.x, bFire2.y, 84f, if (p.slot == 3) 54f else 40f, 255) else sprite(c, "mermiK", bFire2.x, bFire2.y, 64f) { iconBullet(it, 0f, 0f, 40f) }

        roundBtn(c, bAim, input.aim)
        val far = game.optic(p) >= 1
        sprite(c, if (far) "durbun" else "nisan", bAim.x, bAim.y, 58f) { iconScope(it, 0f, 0f, 34f, far) }
        roundBtn(c, bReload, p.reloadT > 0f)
        if (p.reloadT > 0f) iconReload(c, bReload.x, bReload.y, 30f, 1f - p.reloadT / w.reload)
        else sprite(c, "doldur", bReload.x, bReload.y, 52f) { iconReload(it, 0f, 0f, 30f, -1f) }
        // Bomba düğmesi: eldeki türü, elde değilse ilk türü gösterir; sayı o türün sayısıdır
        val kind = if (nade) game.nadeKind else (0..2).firstOrNull { p.nades[it] > 0 } ?: 0
        val has = p.nades[kind] > 0
        roundBtn(c, bNade, nade, has)
        nadeIcon(c, kind, bNade.x, bNade.y, 32f, has)
        badge(c, bNade.x + 38f, bNade.y + 38f, (if (nade) p.nades[kind] else p.nades.sum()).toString())
        if (!game.hava) {
            roundBtn(c, bKnife, p.slot == 2)
            put(c, 10, bKnife.x, bKnife.y, 66f, 40f, 235)
        }
        roundBtn(c, bCrouch, input.crouch)
        sprite(c, "comel", bCrouch.x, bCrouch.y, 54f) { iconCrouch(it, 0f, 0f, 32f) }
        roundBtn(c, bProne, input.prone)
        sprite(c, "yat", bProne.x, bProne.y, 54f) { iconProne(it, 0f, 0f, 32f) }
        roundBtn(c, bPeekL, input.peek < 0)
        sprite(c, "egilsol", bPeekL.x, bPeekL.y, 40f) { iconPeek(it, 0f, 0f, 24f, -1f) }
        roundBtn(c, bPeekR, input.peek > 0)
        sprite(c, "egilsag", bPeekR.x, bPeekR.y, 40f) { iconPeek(it, 0f, 0f, 24f, 1f) }
        roundBtn(c, bJump, false)
        sprite(c, "zipla", bJump.x, bJump.y, 58f) { iconJump(it, 0f, 0f, 34f) }
        if (game.hava && game.nearGap != null) sv.drawGapHint(c, bJump.x, bJump.y - bJump.r - 32f)
        if (nade) drawNade(c)
    }

    /** Yakında yerde silah varken çıkan AL düğmesi: silahın simgesi ve adı. */
    private fun drawPick(c: Canvas) {
        if (game.nearCrate) {
            fill.color = Color.argb(235, 200, 120, 20)
            c.drawCircle(bPick.x, bPick.y, bPick.r, fill)
            ring(c, bPick.x, bPick.y, bPick.r, Color.WHITE)
            iconBox(c, bPick.x, bPick.y - 14f, 27f)
            small.textAlign = Paint.Align.CENTER
            c.drawText("AÇ", bPick.x, bPick.y + 40f, small)
            c.drawText("Yardım sandığı", bPick.x, bPick.y + bPick.r + 28f, small)
            return
        }
        val d = game.pick ?: return
        fill.color = Color.argb(225, 150, 100, 20)
        c.drawCircle(bPick.x, bPick.y, bPick.r, fill)
        ring(c, bPick.x, bPick.y, bPick.r, Color.WHITE)
        put(c, d.w.id, bPick.x, bPick.y - 14f, 98f, 44f, 255)
        small.textAlign = Paint.Align.CENTER
        c.drawText(if (game.pickAmmo) "MERMİ" else "AL", bPick.x, bPick.y + 38f, small)
        c.drawText(d.w.name, bPick.x, bPick.y + bPick.r + 28f, small)
    }

    /** Kafadan ve üst üste öldürme yazısı: nişangâhın altında, rakibi kapatmaz; büyük girer, yerine oturur, söner. */
    private fun drawAward(c: Canvas) {
        val t = game.awardT
        if (t <= 0f || game.award.isEmpty()) return
        val q = 1.9f - t
        val k = 1f + 0.7f * (1f - min(1f, q / 0.14f))
        val a = (min(1f, q / 0.08f) * min(1f, t / 0.4f)).coerceIn(0f, 1f)
        val x = vw / 2f
        val y = 588f
        c.save()
        c.translate(x, y)
        c.scale(k, k)
        c.translate(-x, -y)
        big.textSize = 58f
        val w = max(big.measureText(game.award), small.measureText(game.awardSub)) / 2f + 40f
        fill.color = Color.argb((130 * a).toInt(), 10, 12, 16)
        c.drawRect(x - w, y - 52f, x + w, y + 44f, fill)
        fill.color = Color.argb((255 * a).toInt(), 255, 132, 24)
        c.drawRect(x - w, y + 44f, x - w + 2f * w * (t / 1.9f).coerceIn(0f, 1f), y + 49f, fill)
        big.color = Color.argb((255 * a).toInt(), 255, 196, 70)
        c.drawText(game.award, x, y, big)
        small.textAlign = Paint.Align.CENTER
        val old = small.color
        small.color = Color.argb((235 * a).toInt(), 255, 255, 255)
        c.drawText(game.awardSub, x, y + 34f, small)
        small.color = old
        big.color = Color.WHITE
        big.textSize = 64f
        c.restore()
    }

    /** Simge resmini ortalayarak, kutuya sığdırarak çizer. */
    private fun put(c: Canvas, i: Int, x: Float, y: Float, w: Float, h: Float, alpha: Int) {
        val b = icons[i]
        val k = min(w / b.width, h / b.height)
        iconPaint.alpha = alpha
        iconRect.set(x - b.width * k / 2f, y - b.height * k / 2f, x + b.width * k / 2f, y + b.height * k / 2f)
        c.drawBitmap(b, null, iconRect, iconPaint)
    }

    private fun nadeIcon(c: Canvas, kind: Int, x: Float, y: Float, s: Float, on: Boolean) {
        if (kind == 0) sprite(c, "bomba${s.toInt()}$on", x, y, s * 1.7f) { iconGrenade(it, 0f, 0f, s, on) }
        else put(c, 10 + kind, x, y, s * 2f, s * 1.75f, if (on) 255 else 110)
    }

    /** Bomba eldeyken: iptal düğmesi, kullanım yazısı ve patlamaya kalan süre. */
    private fun drawNade(c: Canvas) {
        fill.color = Color.argb(215, 170, 35, 30)
        c.drawCircle(bCancel.x, bCancel.y, bCancel.r, fill)
        ring(c, bCancel.x, bCancel.y, bCancel.r, Color.WHITE)
        icon.strokeWidth = 8f
        icon.color = Color.WHITE
        c.drawLine(bCancel.x - 17f, bCancel.y - 26f, bCancel.x + 17f, bCancel.y + 8f, icon)
        c.drawLine(bCancel.x + 17f, bCancel.y - 26f, bCancel.x - 17f, bCancel.y + 8f, icon)
        small.textAlign = Paint.Align.CENTER
        small.textSize = 22f
        small.color = Color.WHITE
        c.drawText("İPTAL", bCancel.x, bCancel.y + 38f, small)
        small.textSize = 26f
        val t = game.cookT
        val cx = vw / 2f
        if (t < 0f) {
            if (game.awardT <= 0f) c.drawText("${Weapons.NADE_NAMES[game.nadeKind].uppercase(java.util.Locale("tr"))}: ateşe basılı tut, bırakınca atılır", cx, 640f, small)
            if (game.awardT <= 0f && (game.nadeKind + 1..2).any { game.player.nades[it] > 0 }) c.drawText("Bomba düğmesine tekrar dokun: sıradaki bomba", cx, 604f, small)
        } else if (game.nadeKind != Weapons.HE) {
            if (game.awardT <= 0f) c.drawText("${Weapons.NADE_NAMES[game.nadeKind]} hazır: bırakınca atılır", cx, 640f, small)
        } else {
            val hot = t < 2f
            val col = if (hot) Color.rgb(255, 80, 60) else if (t < 4f) Color.rgb(255, 190, 70) else Color.WHITE
            val r = 46f
            val cy = 330f
            fill.color = Color.argb(150, 0, 0, 0)
            c.drawCircle(cx, cy, r + 8f, fill)
            icon.color = Color.argb(70, 255, 255, 255)
            c.drawCircle(cx, cy, r, icon)
            icon.color = col
            arcRect.set(cx - r, cy - r, cx + r, cy + r)
            c.drawArc(arcRect, -90f, 360f * (t / Game.FUSE).coerceIn(0f, 1f), false, icon)
            text.color = col
            c.drawText("%.1f".format(t), cx, cy + 12f, text)
            text.color = Color.WHITE
            if (hot) { small.color = col; c.drawText("AT!", cx, cy + 92f, small) }
        }
        icon.color = Color.WHITE
        small.color = Color.argb(230, 255, 255, 255)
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

    /** Yerde silahıyla sürünen insan. */
    /** Ayakları yerinde, gövdesi yana eğik asker; k: -1 sol, 1 sağ. */
    private fun iconPeek(c: Canvas, x: Float, y: Float, s: Float, k: Float) {
        icon.strokeWidth = 6f
        icon.color = Color.WHITE
        fill.color = Color.WHITE
        c.drawCircle(x + k * s * 0.62f, y - s * 0.78f, s * 0.24f, fill)
        c.drawLine(x + k * s * 0.42f, y - s * 0.42f, x - k * s * 0.10f, y + s * 0.18f, icon)
        c.drawLine(x - k * s * 0.10f, y + s * 0.18f, x - k * s * 0.42f, y + s * 0.95f, icon)
        c.drawLine(x - k * s * 0.10f, y + s * 0.18f, x + k * s * 0.12f, y + s * 0.95f, icon)
        icon.strokeWidth = 4f
        // Yön oku
        c.drawLine(x + k * s * 0.62f, y + s * 0.30f, x + k * s * 1.05f, y + s * 0.30f, icon)
        c.drawLine(x + k * s * 1.05f, y + s * 0.30f, x + k * s * 0.84f, y + s * 0.10f, icon)
        c.drawLine(x + k * s * 1.05f, y + s * 0.30f, x + k * s * 0.84f, y + s * 0.50f, icon)
    }

    private fun iconProne(c: Canvas, x: Float, y: Float, s: Float) {
        icon.strokeWidth = 6f
        icon.color = Color.WHITE
        fill.color = Color.WHITE
        c.drawCircle(x - s * 0.42f, y - s * 0.22f, s * 0.2f, fill)
        val p = tmpPath.also { it.reset() }
        p.moveTo(x - s * 0.2f, y + s * 0.02f)    // omuz
        p.lineTo(x + s * 0.3f, y + s * 0.26f)    // kalça
        p.lineTo(x + s * 0.62f, y + s * 0.02f)   // öne çekilen diz
        p.lineTo(x + s * 0.95f, y + s * 0.3f)
        c.drawPath(p, icon)
        c.drawLine(x + s * 0.3f, y + s * 0.26f, x + s * 0.95f, y + s * 0.34f, icon)
        c.drawLine(x - s * 0.2f, y + s * 0.02f, x - s * 0.36f, y + s * 0.34f, icon)   // dirsek yerde
        c.drawLine(x - s * 0.36f, y + s * 0.34f, x - s * 0.68f, y + s * 0.14f, icon)
        icon.strokeWidth = 4f
        c.drawLine(x - s * 0.55f, y + s * 0.10f, x - s * 1.05f, y + s * 0.10f, icon)  // silah
        c.drawLine(x - s * 0.9f, y + s * 0.52f, x + s * 0.95f, y + s * 0.52f, icon)   // yer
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
        val race = game.mode == Game.RACE
        val knifeOnly = race && p.level >= Game.LADDER.size - 1
        val ride = p.car
        if (ride != null) sv.drawSpeed(c, vw, ride)
        else for (k in 0..1) {
            val r = if (k == 0) slotPrimary else slotPistol
            val w = if (k == 0) prim else if (race && (prim != null || knifeOnly)) null else p.side?.takeIf { it.slot < 2 }
            val active = (k == 0 && p.slot == 1) || (k == 1 && p.slot == 0)
            fill.color = if (active) Color.argb(185, 62, 68, 78) else Color.argb(130, 34, 37, 43)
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
                c.drawText(if (knifeOnly && k == 0) "YALNIZ BIÇAK" else if (race) "—" else if (survive) "${k + 1}. silah yok" else "Ana silah yok", r.centerX(), r.centerY() + 8f, small)
                small.color = Color.argb(230, 255, 255, 255)
                continue
            }
            val slot = if (k == 0) 1 else 0
            // Silahın kendi görüntüsü; altında küçük adı
            val pic = gunPic(w)
            // Kısa silahlar (tabancalar) kutunun boyunca çizilir, adı yanına yazılır
            val kisa = pic.width < pic.height * 1.9f
            val f = if (kisa) 60f / pic.height else min(200f / pic.width, 50f / pic.height)
            val py = r.top + if (kisa) 36f else 28f
            iconPaint.alpha = if (active) 255 else 170
            iconRect.set(r.left + 12f, py - pic.height * f / 2f, r.left + 12f + pic.width * f, py + pic.height * f / 2f)
            c.drawBitmap(pic, null, iconRect, iconPaint)
            small.textAlign = Paint.Align.LEFT
            small.textSize = 18f
            small.color = if (w.gold) Color.rgb(255, 214, 96) else Color.argb(if (active) 230 else 170, 255, 255, 255)
            c.drawText(w.name, if (kisa) iconRect.right + 8f else r.left + 13f, r.bottom - 11f, small)
            small.color = Color.argb(230, 255, 255, 255)
            // Otomatik silahta ateş biçimi düğmesi
            if (active && w.auto) {
                val b = chips[k]
                fill.color = Color.argb(175, 25, 27, 32)
                c.drawRoundRect(b, 12f, 12f, fill)
                small.textAlign = Paint.Align.CENTER
                small.textSize = 21f
                small.color = Color.rgb(255, 210, 120)
                c.drawText(if (p.singleMode) "TEKLİ  ⇄" else "SERİ  ⇄", b.centerX(), b.centerY() + 7f, small)
                small.color = Color.argb(230, 255, 255, 255)
            }
            text.textSize = 26f
            text.textAlign = Paint.Align.RIGHT
            val ammo = if (active && p.reloadT > 0f) "DOLUYOR" else if (game.ffa && !survive) "${p.mag[slot]} / ∞" else "${p.mag[slot]} / ${p.reserve[slot]}"
            text.color = if (p.mag[slot] == 0) Color.rgb(255, 110, 100) else Color.WHITE
            c.drawText(ammo, r.right - 12f, r.centerY() + 10f, text)
            text.color = Color.WHITE
            text.textSize = 34f
            text.textAlign = Paint.Align.CENTER
            small.textSize = 26f
            small.textAlign = Paint.Align.CENTER
        }
        // Can çubuğu
        val l = vw / 2f - 320f
        val rr = vw / 2f + 320f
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
        typeface = Yazi.bold
        textAlign = Paint.Align.CENTER
    }
    private val dmgEdge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 46f
        typeface = Yazi.bold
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
        // Ortadaki rakibin önünde duvar varsa nişangâh solar ve altında nedeni yazar
        val shut = game.blocked && !game.player.melee && !game.nadeOut
        cross.color = if (shut) Color.argb(150, 210, 210, 210) else Color.rgb(120, 255, 140)
        if (shut) {
            small.textAlign = Paint.Align.CENTER
            small.textSize = 22f
            c.drawText("Arada duvar var", cx, cy + 76f, small)
            small.textSize = 26f
        }
        c.drawLine(cx - gap - 16f, cy, cx - gap, cy, cross)
        c.drawLine(cx + gap, cy, cx + gap + 16f, cy, cross)
        c.drawLine(cx, cy - gap - 16f, cx, cy - gap, cross)
        c.drawLine(cx, cy + gap, cx, cy + gap + 16f, cross)
        c.drawCircle(cx, cy, 2f, cross)
    }

    /** Dürbünün içinden görünüş: her büyütmenin çizgileri ayrıdır. */
    private fun drawScope(c: Canvas) {
        val cx = vw / 2f
        val cy = 450f
        val k = game.optic(game.player).coerceIn(1, 5)
        val r = 450f * Weapons.LENS[k]
        val red = Color.rgb(255, 44, 30)
        fun ln(x0: Float, y0: Float, x1: Float, y1: Float, w: Float, col: Int = Color.BLACK) { cross.color = col; cross.strokeWidth = w; c.drawLine(cx + x0, cy + y0, cx + x1, cy + y1, cross) }
        fun dot(x: Float, y: Float, q: Float, col: Int) { fill.color = col; c.drawCircle(cx + x, cy + y, q, fill) }
        fun arc(q: Float, w: Float, a0: Float, a1: Float) { stroke.color = red; stroke.strokeWidth = w; arcRect.set(cx - q, cy - q, cx + q, cy + q); c.drawArc(arcRect, a0, a1, false, stroke) }
        // Çizgiler ince siyah gölgeyle her zeminde seçilir
        val soft = Color.argb(200, 12, 12, 14)
        when (k) {
            1 -> {
                // 2x: ışıklı halka ve nokta
                arc(46f, 4f, 0f, 360f)
                for (q in 0..3) { val s = if (q < 2) 1f else -1f; val h = if (q % 2 == 0) 1f else 0f; ln(46f * s * h, 46f * s * (1f - h), 64f * s * h, 64f * s * (1f - h), 4f, red) }
                dot(0f, 0f, 4f, red)
            }
            2 -> {
                // 3x: ışıklı yarım halka, nokta ve altında uzaklık çizgileri
                arc(40f, 4f, 150f, 240f)
                dot(0f, 0f, 4f, red)
                ln(0f, 22f, 0f, 150f, 2f, soft)
                for (q in 1..4) { val y = 24f + q * 28f; val w = 30f - q * 5f; ln(-w, y, w, y, 2f, soft) }
                ln(-r, 0f, -90f, 0f, 2.5f, soft)
                ln(90f, 0f, r, 0f, 2.5f, soft)
            }
            3 -> {
                // 4x: ışıklı yay ve ok ucu, altında cetvel
                arc(58f, 5f, 200f, 140f)
                ln(0f, 0f, -13f, 17f, 4f, red)
                ln(0f, 0f, 13f, 17f, 4f, red)
                ln(0f, 24f, 0f, 190f, 2.5f, red)
                for (q in 1..5) { val y = 24f + q * 31f; val w = 36f - q * 5f; ln(-w, y, w, y, 2.5f, red) }
                ln(-r, 0f, -110f, 0f, 2.5f, soft)
                ln(110f, 0f, r, 0f, 2.5f, soft)
                ln(0f, 215f, 0f, r, 5f, soft)
            }
            4 -> {
                // 6x: eşit aralıklı noktalar
                ln(-r, 0f, r, 0f, 1.6f, soft)
                ln(0f, -r, 0f, r, 1.6f, soft)
                for (q in 1..6) for (s in -1..1 step 2) { dot(s * q * 28f, 0f, 3.2f, soft); dot(0f, s * q * 28f, 3.2f, soft) }
                ln(-r, 0f, -200f, 0f, 6f, soft)
                ln(200f, 0f, r, 0f, 6f, soft)
                ln(0f, 200f, 0f, r, 6f, soft)
                dot(0f, 0f, 3f, red)
            }
            else -> {
                // 8x: aşağı doğru genişleyen ince cetvel
                ln(-r, 0f, -10f, 0f, 1.5f, soft)
                ln(10f, 0f, r, 0f, 1.5f, soft)
                ln(0f, -r, 0f, -10f, 1.5f, soft)
                ln(0f, 10f, 0f, r, 1.5f, soft)
                for (q in 1..13) { val h = if (q % 5 == 0) 10f else 5.5f; for (s in -1..1 step 2) ln(s * q * 20f, -h, s * q * 20f, h, 1.5f, soft) }
                for (q in 1..6) { val y = q * 38f; val w = 18f + q * 14f; ln(-w, y, w, y, 1.5f, soft); for (m in -1..1 step 2) ln(m * w, y - 5f, m * w, y + 5f, 1.5f, soft) }
                dot(0f, 0f, 3f, red)
            }
        }
        cross.strokeWidth = 3f
        // Camın kenarı içe doğru kararır
        for (q in 0..8) {
            stroke.color = Color.argb(190 - q * 21, 0, 0, 0)
            stroke.strokeWidth = 6.5f
            c.drawCircle(cx, cy, r + 1f - q * 6f, stroke)
        }
        small.textAlign = Paint.Align.CENTER
        small.textSize = 30f
        small.color = Color.argb(230, 225, 225, 225)
        c.drawText("${Weapons.ZOOM[k]}x", cx + r * 1.22f + 30f, cy + r * 1.10f, small)
        if (game.hava) holdOver(c, cx, cy, r)
        small.textSize = 26f
        small.color = Color.argb(230, 255, 255, 255)
        stroke.strokeWidth = 3f
        stroke.color = Color.argb(200, 255, 255, 255)
    }

    /** Uzak atış: bakılan yerin uzaklığı ve merminin 200, 300, 400 metrede ineceği yerler (2, 3, 4). */
    private fun holdOver(c: Canvas, cx: Float, cy: Float, r: Float) {
        val w = game.player.weapon
        if (w.pellets > 1 || w.slot > 1) return
        val half = Math.toRadians(game.aimFov() / (vw / 900f).coerceAtLeast(1f) * 1.25 / 2.0)
        val px = (450.0 / kotlin.math.tan(half)).toFloat()
        small.textSize = 22f
        var last = 0f
        for (q in 2..4) {
            val y = px * Weapons.dropAngle(w, q * 100f)
            if (y - last < 7f || y > r * 0.9f) continue
            last = y
            val s = if (q % 2 == 0) 1f else -1f
            val e = if (q == 4) 52f else 27f
            cross.strokeWidth = 5f; cross.color = Color.argb(190, 0, 0, 0)
            c.drawLine(cx + s * 7f, cy + y, cx + s * e, cy + y, cross)
            cross.strokeWidth = 2.5f; cross.color = Color.rgb(255, 214, 90)
            c.drawLine(cx + s * 7f, cy + y, cx + s * e, cy + y, cross)
            small.color = Color.rgb(255, 214, 90)
            c.drawText("$q", cx + s * (e + 12f), cy + y + (if (q == 2) 2f else 8f), small)
        }
        cross.strokeWidth = 3f
        val d = game.ranged
        small.textSize = 30f
        small.color = Color.argb(235, 255, 214, 90)
        c.drawText(if (d < 0) "--- m" else "$d m", cx + r * 1.22f + 30f, cy + r * 1.10f - 40f, small)
    }

    private fun drawBuy(c: Canvas) {
        val p = game.player
        fill.color = Color.argb(225, 18, 20, 26)
        c.drawRoundRect(vw / 2f - 620f, 112f, vw / 2f + 620f, 790f, 24f, 24f, fill)
        c.drawText(if (game.messageT > 0f && !game.message.startsWith("ROUND")) game.message else (if (game.mode != Game.BOMB) "SATIN AL" else if (game.attacking) "BOMBAYI KUR VE PATLAT" else "BOMBAYI İMHA ET") + (if (game.mode == Game.FFA) "  •  Hepsi bedava" else "  •  Paran: $${p.money}"), vw / 2f, 164f, text)
        for (i in buyRows.indices) {
            val w = Weapons.shop[i]
            val r = buyRows[i]
            val owned = p.primary === w || p.sidearm === w
            val shut = game.mode == Game.PISTOL && w.slot != 0
            val can = !shut && (owned || p.money >= w.price)
            fill.color = if (owned) Color.argb(if (p.weapon === w) 235 else 170, 40, 120, 70) else if (can) Color.argb(200, 45, 50, 62) else Color.argb(160, 50, 30, 30)
            c.drawRoundRect(r, 14f, 14f, fill)
            put(c, w.id, r.left + 100f, r.centerY(), 168f, 66f, if (can) 255 else 120)
            text.textAlign = Paint.Align.LEFT
            text.textSize = 32f
            c.drawText(w.name, r.left + 200f, r.top + 42f, text)
            small.textAlign = Paint.Align.LEFT
            small.textSize = 20f
            fitText(c, w.desc, r.left + 200f, r.top + 76f, 20f, 376f)
            price(c, r.right - 20f, r.top + 42f, if (owned) "SENDE" else if (shut) "KAPALI" else if (game.mode == Game.FFA) "BEDAVA" else "$${w.price}", can)
        }
        for (k in 0..2) {
            val r = nadeRows[k]
            val n = p.nades[k]
            val full = n >= Weapons.NADE_MAX[k]
            val can = !full && p.money >= Weapons.NADE_PRICE[k]
            fill.color = if (full) Color.argb(170, 40, 120, 70) else if (can) Color.argb(200, 45, 50, 62) else Color.argb(160, 50, 30, 30)
            c.drawRoundRect(r, 14f, 14f, fill)
            nadeIcon(c, k, r.left + 40f, r.centerY(), 26f, can || n > 0)
            text.textAlign = Paint.Align.LEFT
            text.textSize = 27f
            c.drawText(Weapons.NADE_NAMES[k], r.left + 78f, r.top + 36f, text)
            small.textAlign = Paint.Align.LEFT
            small.textSize = 19f
            fitText(c, "$n / ${Weapons.NADE_MAX[k]}  •  ${Weapons.NADE_NOTES[k]}", r.left + 78f, r.top + 66f, 19f, 306f)
            if (game.mode == Game.FFA) text.textSize = 20f
            price(c, r.right - 16f, r.top + 36f, if (full) "DOLU" else if (game.mode == Game.FFA) "BEDAVA" else "$${Weapons.NADE_PRICE[k]}", can || full)
        }
        text.textSize = 34f
        text.textAlign = Paint.Align.CENTER
        small.textSize = 26f
        small.textAlign = Paint.Align.CENTER
        button(c, bClose, "KAPAT", Color.argb(200, 60, 60, 66), 30f)
        button(c, bReady, if (game.phase == Game.BUY) "HAZIRIM, BAŞLA" else "TAMAM", Color.argb(220, 170, 60, 40), 30f)
    }

    /** Yazıyı verilen genişliğe sığdırır (gerekirse küçülterek). */
    private fun fitText(c: Canvas, s: String, x: Float, y: Float, size: Float, w: Float) {
        small.textSize = size
        val m = small.measureText(s)
        if (m > w) small.textSize = size * w / m
        c.drawText(s, x, y, small)
        small.textSize = size
    }

    private fun price(c: Canvas, x: Float, y: Float, s: String, ok: Boolean) {
        text.textAlign = Paint.Align.RIGHT
        text.color = if (ok) Color.rgb(140, 230, 140) else Color.rgb(230, 110, 100)
        c.drawText(s, x, y, text)
        text.color = Color.WHITE
    }

    /** Maçın sonucu: yazı ve rengi. */
    private fun verdict(): Pair<String, Int> {
        val place = if (game.ffa) game.ranking().indexOf(game.player) + 1 else 0
        val win = if (game.ffa) game.champion === game.player else game.pScore > game.bScore
        val even = !game.ffa && game.pScore == game.bScore
        val col = if (even) Color.WHITE else if (win) Color.rgb(120, 230, 140) else Color.rgb(255, 100, 90)
        return (if (game.ffa) (if (survive) sv.title() else if (win) "BİRİNCİ OLDUN!" else "$place. OLDUN  •  Kazanan: ${game.champion?.name}") else if (even) "MAÇ BERABERE" else if (win) "MAÇI KAZANDIN!" else "MAÇI KAYBETTİN") to col
    }

    private fun drawEarned(c: Canvas, g: Career.Gain) { val v = verdict(); careerView.drawGain(c, g, v.first, v.second) }

    private fun drawMatchEnd(c: Canvas) {
        fill.color = Color.argb(170, 0, 0, 0)
        c.drawRect(0f, 0f, vw, 900f, fill)
        val v = verdict()
        big.color = v.second
        c.drawText(v.first, vw / 2f, 215f, big)
        big.color = Color.WHITE
        drawScores(c, 290f)
        if (game.nm != 0) { button(c, endBtns[0], "LOBİYE DÖN", Color.argb(220, 40, 120, 60), 34f); return }
        button(c, endBtns[0], "TEKRAR OYNA", Color.argb(220, 40, 120, 60), 34f)
        button(c, endBtns[1], "MENÜ", Color.argb(200, 60, 60, 66), 34f)
    }

    /** Sol üstte haritanın kuşbakışı: duvarlar, sen (mavi ok) ve duyduğun / gördüğün rakip (kırmızı). */
    private var mapBmp: Bitmap? = null
    private var mapOf: World? = null
    private val sprites = HashMap<String, Bitmap>()
    private val spriteRect = RectF()
    private val spritePaint = Paint(Paint.FILTER_BITMAP_FLAG)

    /** Eğrilerden oluşan simgeler bir kez resme çizilip saklanır; her karede yeniden hesaplanmaz. */
    private inline fun sprite(c: Canvas, key: String, x: Float, y: Float, half: Float, draw: (Canvas) -> Unit) {
        var b = sprites[key]
        if (b == null) {
            val px = max(2, kotlin.math.ceil(half * 2f * scale).toInt())
            b = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
            val m = Canvas(b)
            m.scale(px / (half * 2f), px / (half * 2f))
            m.translate(half, half)
            draw(m)
            sprites[key] = b
        }
        spriteRect.set(x - half, y - half, x + half, y + half)
        c.drawBitmap(b, null, spriteRect, spritePaint)
    }

    private fun drawMiniMap(c: Canvas) {
        if (survive) { sv.drawMini(c); miniArea.set(sv.mini.left, sv.mini.top, sv.mini.right, sv.mini.bottom); return }
        val k = min(10f, 290f / game.world.W)
        val ox = 20f
        val oy = 95f
        val world = game.world
        if (mapOf !== world) { mapBmp = null; mapOf = world }
        // Duvarlar hiç değişmez: bir kez resme çizilir (her karede ~200 kutu çizmek arayüzü yoruyordu)
        val bmp = mapBmp ?: Bitmap.createBitmap(max(1, (world.W * k * scale).toInt()), max(1, (world.D * k * scale).toInt()), Bitmap.Config.ARGB_8888).also {
            val m = Canvas(it)
            m.scale(it.width / world.W, it.height / world.D)
            fill.color = Color.argb(130, 0, 0, 0)
            m.drawRect(0f, 0f, world.W, world.D, fill)
            if (world.id == World.ADA) { spritePaint.isFilterBitmap = true; m.drawBitmap(islandPic, null, RectF(0f, 0f, world.W, world.D), spritePaint) }
            else for (b in world.solids) {
                if (b.y1 - b.y0 < 0.6f || b.y0 > 1.5f) continue
                fill.color = if (b.y1 > 2.5f) Color.argb(220, 210, 210, 210) else Color.argb(110, 160, 160, 160)
                m.drawRect(b.x0, b.z0, b.x1, b.z1, fill)
            }
            if (world.id == World.ADA) {
                // Gazın başladığı yer
                val q = Path()
                q.fillType = Path.FillType.EVEN_ODD
                q.addRect(0f, 0f, world.W, world.D, Path.Direction.CW)
                q.addCircle(Hava.CX, Hava.CZ, Hava.GAS_R, Path.Direction.CW)
                fill.color = Color.argb(80, 120, 190, 30)
                m.drawPath(q, fill)
            }
            mapBmp = it
        }
        spriteRect.set(ox, oy, ox + world.W * k, oy + world.D * k)
        c.drawBitmap(bmp, null, spriteRect, spritePaint)
        val p = game.player
        if (game.mode == Game.BOMB) {
            for ((i, s) in world.sites.withIndex()) {
                fill.color = Color.argb(150, 230, 130, 30)
                c.drawRect(ox + s[0] * k, oy + s[1] * k, ox + s[2] * k, oy + s[3] * k, fill)
                small.textSize = 22f
                small.textAlign = Paint.Align.CENTER
                c.drawText(if (i == 0) "A" else "B", ox + (s[0] + s[2]) / 2f * k, oy + (s[1] + s[3]) / 2f * k + 8f, small)
                small.textSize = 26f
            }
            if (game.marks[2].show) {
                fill.color = if (game.bomb.blink > 0f) Color.WHITE else Color.rgb(255, 60, 40)
                c.drawCircle(ox + game.bomb.x * k, oy + game.bomb.z * k, 7f, fill)
            }
        }
        if (game.hava) {
            fill.color = Color.rgb(120, 235, 130)
            for (m in game.meds) if (m.wait <= 0f && m.kind < Hava.GEAR) c.drawCircle(ox + m.x * k, oy + m.z * k, 2.6f, fill)
            // Kask ve yelekler
            fill.color = Color.rgb(110, 190, 255)
            for (m in game.meds) if (m.wait <= 0f && m.kind >= Hava.GEAR) c.drawRect(ox + m.x * k - 3f, oy + m.z * k - 3f, ox + m.x * k + 3f, oy + m.z * k + 3f, fill)
            game.crate?.let { if (!it.opened) iconBox(c, ox + it.x * k, oy + it.z * k, 8f) }
            val a = if (game.lift.on) game.lift else game.cargo
            val ax = ox + a.x * k
            val ay = oy + a.z * k
            if (a.on && ax > ox + 8f && ay > oy + 8f && ax < ox + world.W * k - 8f && ay < oy + world.D * k - 8f) {
                mapPlane(c, ax, ay, a.yaw, 1f)
            }
            val mk = game.marks[4]
            if (mk.show) iconPin(c, ox + mk.x * k, oy + mk.z * k, 9f)
            // Dokununca büyüdüğünü gösteren köşe simgesi ve havadayken kısa yazı
            miniArea.set(ox, oy, ox + world.W * k, oy + world.D * k)
            stroke.strokeWidth = 2f
            c.drawRect(miniArea, stroke)
            fill.color = Color.argb(190, 20, 24, 30)
            c.drawRect(miniArea.right - 36f, oy, miniArea.right, oy + 36f, fill)
            icon.color = Color.WHITE
            icon.strokeWidth = 3f
            val gx = miniArea.right - 18f
            val gy = oy + 18f
            c.drawLine(gx - 10f, gy + 10f, gx + 10f, gy - 10f, icon)
            c.drawLine(gx + 10f, gy - 10f, gx + 1f, gy - 10f, icon)
            c.drawLine(gx + 10f, gy - 10f, gx + 10f, gy - 1f, icon)
            c.drawLine(gx - 10f, gy + 10f, gx - 1f, gy + 10f, icon)
            c.drawLine(gx - 10f, gy + 10f, gx - 10f, gy + 1f, icon)
            stroke.strokeWidth = 3f
            if (p.air > 0 && !mapOpen) {
                small.textAlign = Paint.Align.LEFT
                small.textSize = 23f
                c.drawText("Haritaya dokun: yer işaretle", ox + 2f, miniArea.bottom + 28f, small)
                small.textAlign = Paint.Align.CENTER
                small.textSize = 26f
            }
        }
        mapArrow(c, ox + p.x * k, oy + p.z * k, p.yaw, 1f)
        for (f in game.fighters) {
            if (f === p || !f.alive) continue
            if (f.team == p.team) {
                // Takım arkadaşları hep görünür
                fill.color = Color.rgb(110, 190, 255)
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
