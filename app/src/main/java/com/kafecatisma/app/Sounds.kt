package com.kafecatisma.app

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/**
 * Tüm sesler hazır dosya kullanılmadan, kodla sentezlenir (gürültü + filtre + yankı).
 * Açılışta WAV olarak önbelleğe yazılıp SoundPool'a yüklenir; böylece üst üste ve gecikmesiz çalınır.
 */
class Sounds(context: Context) {
    private val app = context

    private val sr = 44100
    private val pool = Mixer(SoundPool.Builder()
        .setMaxStreams(SoundQueue.STREAMS)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build())

    private val shotId: Int
    private val clickId: Int
    private val magDropId: Int
    private val sniperId: Int
    private val impactId: Int
    private val silencedId: Int
    private val smgId: Int
    private val rifleId: Int
    private val shotgunId: Int
    private val lmgId: Int
    // Paraşüt türü
    private val planeId: Int
    private val windId: Int
    private val waterId: Int
    private val chuteId: Int
    private val killId: Int
    private val thudId: Int
    private val crateId: Int
    private val stepIds: IntArray
    private val tickId: Int
    private val dingId: Int
    private val hurtId: Int
    private val heartId: Int
    private val gruntIds: IntArray
    private val deathId: Int
    private val fleshId: Int
    private val boomId: Int
    private val clinkId: Int
    // Gerçek kayıtlar (CC0): res/raw klasöründe
    // Gerçek silah kayıtları (CC0): yakın ve uzak sesler ayrı
    private val realClose: Array<IntArray> = arrayOf(
        intArrayOf(pool.load(context, R.raw.s_pistol_1, 1), pool.load(context, R.raw.s_pistol_2, 1), pool.load(context, R.raw.s_pistol_3, 1)),
        intArrayOf(pool.load(context, R.raw.s_smg_1, 1), pool.load(context, R.raw.s_smg_2, 1), pool.load(context, R.raw.s_smg_3, 1)),
        intArrayOf(pool.load(context, R.raw.s_rifle_1, 1), pool.load(context, R.raw.s_rifle_2, 1), pool.load(context, R.raw.s_rifle_3, 1)),
        intArrayOf(pool.load(context, R.raw.s_shotgun_1, 1), pool.load(context, R.raw.s_shotgun_2, 1)),
        intArrayOf(pool.load(context, R.raw.s_sniper_1, 1), pool.load(context, R.raw.s_sniper_2, 1)),
        intArrayOf(pool.load(context, R.raw.s_tk9_1, 1), pool.load(context, R.raw.s_tk9_2, 1)),
        intArrayOf(pool.load(context, R.raw.s_mk10_1, 1), pool.load(context, R.raw.s_mk10_2, 1)),
        intArrayOf(pool.load(context, R.raw.s_kt21_1, 1), pool.load(context, R.raw.s_kt21_2, 1)),
        intArrayOf(pool.load(context, R.raw.s_md14_1, 1), pool.load(context, R.raw.s_md14_2, 1)),
        intArrayOf(pool.load(context, R.raw.s_zk17_1, 1), pool.load(context, R.raw.s_zk17_2, 1)),
        intArrayOf(pool.load(context, R.raw.s_sm12_1, 1), pool.load(context, R.raw.s_sm12_2, 1)),
        intArrayOf(pool.load(context, R.raw.s_kr7_1, 1), pool.load(context, R.raw.s_kr7_2, 1)),
        intArrayOf(pool.load(context, R.raw.s_sp8_1, 1), pool.load(context, R.raw.s_sp8_2, 1)),
        intArrayOf(pool.load(context, R.raw.s_kuzgun_1, 1), pool.load(context, R.raw.s_kuzgun_2, 1))
    )
    private val knifeIds = intArrayOf(pool.load(context, R.raw.s_bicak_1, 1), pool.load(context, R.raw.s_bicak_2, 1))
    private val knifeHitId = pool.load(context, R.raw.s_bicak_et, 1)
    private val smokeId = pool.load(context, R.raw.s_sis, 1)
    private val bangId = pool.load(context, R.raw.s_flas, 1)
    private val ringId = pool.load(context, R.raw.s_cinlama, 1)
    private val realFar: IntArray = intArrayOf(
        pool.load(context, R.raw.s_pistol_far, 1),
        pool.load(context, R.raw.s_smg_far, 1),
        pool.load(context, R.raw.s_rifle_far, 1),
        pool.load(context, R.raw.s_shotgun_far, 1),
        pool.load(context, R.raw.s_sniper_far, 1)
    ).let { it + intArrayOf(it[0], it[1], it[2], it[4], it[0], it[1], it[2], it[3], it[4]) }
    // Gerçek insan sesleri, İngilizce (Kenney, CC0; araclar/kenney_ses.py)
    private val voiceIds: Array<IntArray> = arrayOf(
        // 0 vurdum, 1 vuruldum, 2 yardım, 3 bomba
        intArrayOf(pool.load(context, R.raw.e_kill_1, 1)),
        intArrayOf(pool.load(context, R.raw.e_hurt_1, 1), pool.load(context, R.raw.e_hurt_2, 1)),
        intArrayOf(pool.load(context, R.raw.e_help_1, 1), pool.load(context, R.raw.e_help_2, 1)),
        intArrayOf(pool.load(context, R.raw.e_nade_1, 1)),
        // 4 kafadan (sözü yok, yalnız özel ses), 5-7 üst üste öldürme
        IntArray(0)
    ).let { a -> val m = intArrayOf(pool.load(context, R.raw.e_multi, 1)); a + arrayOf(m, m, m, intArrayOf(pool.load(context, R.raw.e_go_1, 1))) }
    // Atış yankısı: [hafif silah, ağır silah] (araclar/build_hissi.py)
    private val roomTail = intArrayOf(pool.load(context, R.raw.s_yanki_ic_1, 1), pool.load(context, R.raw.s_yanki_ic_2, 1))
    private val openTail = intArrayOf(pool.load(context, R.raw.s_yanki_dis_1, 1), pool.load(context, R.raw.s_yanki_dis_2, 1))
    private val medalIds = intArrayOf(pool.load(context, R.raw.s_madalya_1, 1), pool.load(context, R.raw.s_madalya_2, 1), pool.load(context, R.raw.s_madalya_3, 1))
    private var tailAt = 0L
    private var farAt = 0L
    /** Berabere, kazandın, kaybettin (oyuncunun takımı hep mavi). */
    private val announceIds = intArrayOf(pool.load(context, R.raw.e_draw, 1), pool.load(context, R.raw.e_win, 1), pool.load(context, R.raw.e_lose, 1))

    /** Game.M_* sırasıyla; 0 olanın sözü yok. */
    private val missionIds = intArrayOf(pool.load(context, R.raw.e_ready, 1)).let { hazir ->
        intArrayOf(hazir[0], hazir[0], pool.load(context, R.raw.e_hurry, 1), pool.load(context, R.raw.e_done, 1), 0,
            pool.load(context, R.raw.e_goal, 1), pool.load(context, R.raw.e_fail, 1))
    }
    private val beepId: Int

    /** Bomba modu anonsları (Game.M_*). */
    fun mission(what: Int) {
        val id = missionIds.getOrElse(what) { 0 }
        if (id != 0) pool.voice(id, 1f, 1f, 6, 0, 1f)
    }

    /** Kurulu bombanın bip sesi. */
    fun beep(volume: Float, rate: Float) { pool.play(beepId, volume, volume, 3, 0, rate) }

    /** Telsiz konuşması (0 vurdum, 1 vuruldum, 2 yardım, 3 bomba): aynı anda tek ses. */
    fun say(what: Int, volume: Float, rate: Float) {
        val ids = voiceIds.getOrNull(what) ?: return
        if (ids.isEmpty()) return
        pool.voice(ids[Random.nextInt(ids.size)], volume, volume, 5, 0, rate)
    }

    /** Round sonucu: 0 berabere, 1 mavi, 2 kırmızı takım kazandı. */
    fun announce(winner: Int) {
        pool.voice(announceIds[winner.coerceIn(0, 2)], 1f, 1f, 6, 0, 1f)
    }

    private val magOutId: Int = pool.load(context, R.raw.mag_out, 1)
    private val magInId: Int = pool.load(context, R.raw.mag_in, 1)
    private val rackBackId: Int = pool.load(context, R.raw.rack_back, 1)
    private val slideForwardId: Int = pool.load(context, R.raw.slide_forward, 1)
    private val boltOpenId: Int = pool.load(context, R.raw.s_bolt_open, 1)
    private val boltCloseId: Int = pool.load(context, R.raw.s_bolt_close, 1)
    private val casingIds = intArrayOf(
        pool.load(context, R.raw.casing_1, 1),
        pool.load(context, R.raw.casing_2, 1),
        pool.load(context, R.raw.casing_3, 1),
        pool.load(context, R.raw.casing_4, 1),
        pool.load(context, R.raw.casing_5, 1)
    )

    init {
        val dir = context.cacheDir
        shotId = load(dir, "shot2.wav", synthGunshot())
        clickId = load(dir, "click.wav", synthDryClick())
        magDropId = load(dir, "mag_drop.wav", synthMagDrop())
        sniperId = load(dir, "sniper.wav", synthSniper())
        impactId = load(dir, "impact.wav", synthImpact())
        silencedId = load(dir, "silenced2.wav", synthSilenced())
        // Her silahın kendi sesi: çatlama / gövde / bas oranları ve yankı süresi farklı
        smgId = load(dir, "smg.wav", synthShot(31, 0.9f, 320f, 16f, 7f, 45.0, 160.0, 9.0, 1.0f, 0.8f, 0.55f, 0.6f, 2.2f))
        rifleId = load(dir, "rifle.wav", synthShot(41, 1.3f, 240f, 11f, 5f, 36.0, 140.0, 6.0, 1.0f, 1.0f, 0.8f, 1.0f, 2.6f))
        shotgunId = load(dir, "shotgun.wav", synthShot(51, 1.8f, 140f, 7f, 3.2f, 28.0, 110.0, 3.8, 0.7f, 1.0f, 1.2f, 1.5f, 2.8f))
        // Gerçek ayak sesi kayıtları (CC0, TinyWorlds; araclar/build_sounds.py ile işlendi)
        stepIds = intArrayOf(
            pool.load(context, R.raw.s_step_1, 1), pool.load(context, R.raw.s_step_2, 1), pool.load(context, R.raw.s_step_3, 1),
            pool.load(context, R.raw.s_step_4, 1), pool.load(context, R.raw.s_step_5, 1)
        )
        tickId = load(dir, "tick.wav", synthTick())
        beepId = load(dir, "beep.wav", synthBeep())
        dingId = load(dir, "ding.wav", synthDing())
        hurtId = load(dir, "hurt.wav", synthHurt())
        heartId = load(dir, "kalp.wav", synthHeart())
        gruntIds = IntArray(3) { load(dir, "grunt_$it.wav", synthGrunt(300 + it, false)) }
        deathId = load(dir, "death.wav", synthGrunt(310, true))
        fleshId = load(dir, "flesh.wav", synthFlesh())
        boomId = load(dir, "boom.wav", synthExplosion())
        clinkId = load(dir, "clink.wav", synthClink())
        lmgId = load(dir, "lmg.wav", synthShot(61, 1.2f, 200f, 10f, 4.5f, 32.0, 130.0, 5.0, 1.0f, 1.0f, 0.95f, 1.2f, 2.7f))
        planeId = load(dir, "ucak.wav", synthPlane())
        windId = load(dir, "ruzgar.wav", synthWind())
        waterId = load(dir, "selale.wav", synthWater())
        chuteId = pool.load(context, R.raw.s_parasut, 1)
        killId = load(dir, "oldurdun.wav", synthKill())
        thudId = load(dir, "yere_inis.wav", synthThud())
        crateId = load(dir, "sandik.wav", synthCrate())
    }

    /** Uçak ve rüzgâr kısa parçalar hâlinde art arda çalınır; uçları yumuşaktır, birbirine karışır. */
    fun plane(volume: Float) { pool.play(planeId, volume, volume, 1, 0, 1f) }
    fun wind(volume: Float) { pool.play(windId, volume, volume, 1, 0, 0.92f + Random.nextFloat() * 0.16f) }
    // Karda, kumda ve otta adım (araclar/build_zemin_ses.py)
    private val softIds = intArrayOf(
        pool.load(context, R.raw.s_kar_1, 1), pool.load(context, R.raw.s_kar_2, 1), pool.load(context, R.raw.s_kar_3, 1),
        pool.load(context, R.raw.s_kum_1, 1), pool.load(context, R.raw.s_kum_2, 1), pool.load(context, R.raw.s_kum_3, 1),
        pool.load(context, R.raw.s_cim_1, 1), pool.load(context, R.raw.s_cim_2, 1), pool.load(context, R.raw.s_cim_3, 1))
    // Gerçek branda kaydından (araclar/build_gercek.py; Huggy13ear, CC BY 4.0): gergin paraşüt bezi ve yere sürtünen üniforma
    private val canopyIds = intArrayOf(pool.load(context, R.raw.s_branda_1, 1), pool.load(context, R.raw.s_branda_2, 1), pool.load(context, R.raw.s_branda_3, 1))
    private val crawlIds = intArrayOf(pool.load(context, R.raw.s_surun_1, 1), pool.load(context, R.raw.s_surun_2, 1), pool.load(context, R.raw.s_surun_3, 1))
    private var canopyN = 0
    fun canopy(volume: Float) { canopyN++; pool.play(canopyIds[canopyN % 3], volume, volume, 1, 0, 0.94f + Random.nextFloat() * 0.12f) }
    fun crawl(volume: Float) { pool.play(crawlIds[Random.nextInt(3)], volume, volume, 1, 0, 0.9f + Random.nextFloat() * 0.2f) }
    fun chute(volume: Float) { pool.play(chuteId, volume, volume, 2, 0, 1f) }
    /** Yumruk: kolun hışırtısı ya da tok darbe. */
    fun punch(hit: Boolean, volume: Float = 1f) {
        if (hit) pool.play(punchHitIds[Random.nextInt(3)], volume, volume, 3, 0, 0.93f + Random.nextFloat() * 0.13f)
        else pool.play(punchIds[Random.nextInt(2)], 0.6f * volume, 0.6f * volume, 1, 0, 0.94f + Random.nextFloat() * 0.12f)
    }
    // Gerçek yumruk kayıtlarından (araclar/build_yumruk.py; CC0)
    private val punchIds = intArrayOf(pool.load(context, R.raw.s_savur_1, 1), pool.load(context, R.raw.s_savur_2, 1))
    private val punchHitIds = intArrayOf(pool.load(context, R.raw.s_yumruk_1, 1), pool.load(context, R.raw.s_yumruk_2, 1), pool.load(context, R.raw.s_yumruk_3, 1))
    /** Rakibi düşürdün: isabet sesinden ayrı, kısa ve net. */
    fun kill() { pool.play(killId, 1f, 1f, 4, 0, 1f) }
    /** Paraşütle yere iniş: iki botun toprağa oturması, donanımın sallanması. */
    fun thud(volume: Float) { val v = volume.coerceIn(0f, 1f); pool.play(thudId, v, v, 3, 0, 0.96f + Random.nextFloat() * 0.08f) }
    fun crate(volume: Float) { pool.play(crateId, volume, volume, 2, 0, 1f) }
    /** İlk yardım sesleri (araclar/build_ilac.py): 0 hap, 1 sargı, 2 iğne; her el hareketinin kendi sesi (sıra Game.HEAL_AT ile aynı). */
    private val healIds = run {
        fun l(id: Int) = pool.load(context, id, 1)
        val tap = l(R.raw.s_igne_fiske)
        val a = l(R.raw.s_sargi_1)
        val b = l(R.raw.s_sargi_2)
        arrayOf(
            intArrayOf(l(R.raw.s_hap_kapak), l(R.raw.s_hap_salla), l(R.raw.s_hap_dok), l(R.raw.s_hap_yut)),
            intArrayOf(a, b, a, b, l(R.raw.s_sargi_yirt)),
            intArrayOf(l(R.raw.s_igne_kapak), tap, tap, l(R.raw.s_igne_bat), l(R.raw.s_igne_bas), l(R.raw.s_igne_cek)))
    }
    fun heal(kind: Int, step: Int, volume: Float) { pool.play(healIds[kind][step], volume, volume, 3, 0, 0.97f + Random.nextFloat() * 0.06f) }

    // ---- Hayatta kalma: kapı, eşya alma, araç (araclar/build_motorses.py; CC0 kayıtlardan) ----
    private val doorIds = intArrayOf(pool.load(context, R.raw.s_kapi_ac_1, 1), pool.load(context, R.raw.s_kapi_ac_2, 1), pool.load(context, R.raw.s_kapi_kapa, 1))
    private val takeIds = intArrayOf(pool.load(context, R.raw.s_al_mermi, 1), pool.load(context, R.raw.s_al_kumas, 1), pool.load(context, R.raw.s_al_kask, 1), pool.load(context, R.raw.s_al_durbun, 1), pool.load(context, R.raw.s_al_silah, 1))
    private val carDoorId = pool.load(context, R.raw.s_arac_kapi, 1)
    private val starterId = pool.load(context, R.raw.s_mars, 1)
    private val crashIds = intArrayOf(pool.load(context, R.raw.s_carpma, 1), pool.load(context, R.raw.s_carpma_2, 1))
    /** Sürekli çalan sesler: araba ve motosiklet motoru (düşük, orta, yüksek devir), yol uğultusu, lastik. */
    private val loopIds = intArrayOf(pool.load(context, R.raw.d_oto_1, 1), pool.load(context, R.raw.d_oto_2, 1), pool.load(context, R.raw.d_oto_3, 1),
        pool.load(context, R.raw.d_mot_1, 1), pool.load(context, R.raw.d_mot_2, 1), pool.load(context, R.raw.d_mot_3, 1), pool.load(context, R.raw.d_yol, 1), pool.load(context, R.raw.d_lastik, 1),
        pool.load(context, R.raw.d_jant, 1), pool.load(context, R.raw.d_ates, 1))
    /** Kayıtlardaki ateşleme sıklıkları. */
    private val CAR_HZ = floatArrayOf(25.8f, 47.3f, 65.6f)
    private val MOTO_HZ = floatArrayOf(35.5f, 47.8f, 68.4f)
    private val loopVol = FloatArray(10)
    private val loopRate = FloatArray(10) { 1f }
    private var loopAt = 0L
    private var loopOn = false
    fun door(open: Boolean, volume: Float) { val v = volume.coerceIn(0f, 1f); pool.play(if (open) doorIds[Random.nextInt(2)] else doorIds[2], v, v, 2, 0, 0.95f + Random.nextFloat() * 0.1f) }
    /** 0 mermi, 1 kumaş, 2 kask, 3 dürbün, 4 silah. */
    fun pickup(kind: Int, volume: Float) { pool.play(takeIds[kind.coerceIn(0, 4)], volume, volume, 3, 0, 0.96f + Random.nextFloat() * 0.08f) }
    fun carDoor(volume: Float) { pool.play(carDoorId, volume, volume, 3, 0, 1f) }
    fun starter(moto: Boolean) { pool.play(starterId, 0.95f, 0.95f, 4, 0, if (moto) 1.32f else 1f) }
    /** Saca saplanan mermi. */
    fun carHit(volume: Float) { pool.play(crashIds[0], volume * 0.55f, volume * 0.55f, 2, 0, 1.75f + Random.nextFloat() * 0.25f) }
    fun crash(volume: Float, hard: Boolean) { pool.play(crashIds[if (hard) 1 else 0], volume, volume, 4, 0, 0.94f + Random.nextFloat() * 0.12f) }

    /** Motor sesi: üç devir kaydı birbirine karışır, perdesi devirle yükselir. rpm ve gas 0..1, speed 0..1, skid lastiğin kayması, limp inik lastiğin yeri dövmesi. */
    fun engine(on: Boolean, moto: Boolean, rpm: Float, gas: Float, speed: Float, skid: Float, limp: Float = 0f) {
        if (!on) { if (loopOn) { loopOn = false; loopVol.fill(0f, 0, 9); pool.loops(loopIds, loopVol, loopRate) }; return }
        val now = System.nanoTime() / 1000000L
        if (now - loopAt < 35L) return
        loopAt = now
        loopOn = true
        loopVol.fill(0f, 0, 9)
        val hz = if (moto) MOTO_HZ else CAR_HZ
        val f = hz[0] * 0.98f + (hz[2] * 1.32f - hz[0]) * rpm.coerceIn(0f, 1f)
        val o = if (moto) 3 else 0
        val loud = (if (moto) 0.62f else 0.55f) * (0.62f + 0.38f * gas) * (0.72f + 0.28f * rpm)
        for (i in 0..2) {
            val k = if (f <= hz[0]) (if (i == 0) 1f else 0f) else if (f >= hz[2]) (if (i == 2) 1f else 0f)
                else if (i == 0) ((hz[1] - f) / (hz[1] - hz[0])).coerceIn(0f, 1f)
                else if (i == 2) ((f - hz[1]) / (hz[2] - hz[1])).coerceIn(0f, 1f)
                else if (f < hz[1]) (f - hz[0]) / (hz[1] - hz[0]) else (hz[2] - f) / (hz[2] - hz[1])
            loopVol[o + i] = loud * kotlin.math.sqrt(k.coerceIn(0f, 1f))
            loopRate[o + i] = (f / hz[i]).coerceIn(0.5f, 2f)
        }
        val s = speed.coerceIn(0f, 1.2f)
        loopVol[6] = min(0.5f, s * 0.55f)
        loopRate[6] = 0.75f + 0.5f * s
        loopVol[7] = if (skid > 0.15f) min(0.7f, skid * 0.75f) else 0f
        loopRate[7] = 0.92f + 0.16f * s
        loopVol[8] = limp * min(0.85f, 0.35f + s)
        loopRate[8] = (0.55f + 1.5f * s).coerceIn(0.5f, 2f)
        pool.loops(loopIds, loopVol, loopRate)
    }

    // Araç hasarı (araclar/build_arachasar.py)
    private val tyreId = pool.load(context, R.raw.s_lastik_pat, 1)
    private val igniteId = pool.load(context, R.raw.s_alev, 1)
    private val carBlastId = pool.load(context, R.raw.s_arac_patla, 1)
    private var fireAt = 0L
    fun tyre(volume: Float) { pool.play(tyreId, volume, volume, 4, 0, 0.94f + Random.nextFloat() * 0.12f) }
    fun ignite(volume: Float) { pool.play(igniteId, volume, volume, 3, 0, 0.95f + Random.nextFloat() * 0.1f) }
    fun carBlast(volume: Float) { pool.play(carBlastId, volume, volume, 5, 0, 0.94f + Random.nextFloat() * 0.1f) }
    /** En yakın yangının sesi; 0'da susar. */
    fun fire(volume: Float) {
        val v = if (volume < 0.03f) 0f else volume * 0.8f
        val now = System.nanoTime() / 1000000L
        if (v == loopVol[9] || v > 0f && now - fireAt < 60L) return
        fireAt = now
        loopVol[9] = v
        loopRate[9] = 1f
        pool.loops(loopIds, loopVol, loopRate)
    }

    fun shot() { pool.play(shotId, 1f, 1f, 3, 0, 0.9f + Random.nextFloat() * 0.08f) }
    fun click(volume: Float = 1f) { pool.play(clickId, volume, volume, 1, 0, 1f) }
    /** Kovanın yere düşüp sekmesi: beş gerçek kayıttan biri rastgele, hafif perde farkıyla. */
    fun casing(volume: Float) {
        val id = casingIds[Random.nextInt(casingIds.size)]
        pool.play(id, volume, volume, 0, 0, 0.92f + Random.nextFloat() * 0.16f)
    }
    fun magDrop(volume: Float) {
        pool.play(magDropId, volume, volume, 0, 0, 0.9f + Random.nextFloat() * 0.2f)
    }

    fun sniperShot() { pool.play(sniperId, 1f, 1f, 3, 0, 0.95f + Random.nextFloat() * 0.06f) }
    fun impact() { pool.play(impactId, 1f, 1f, 2, 0, 1f) }
    /** Düşmanın uzaktan ateşi: sesin gücü mesafeyle azalır. */
    fun enemyShot(volume: Float) {
        pool.play(rifleId, volume, volume, 2, 0, 0.82f + Random.nextFloat() * 0.1f)
    }
    /** Arkaya ve yakına, toprağa gömülen mermi: alçak, tok vuruş (araclar/build_iska.py). */
    private val passIds = intArrayOf(pool.load(context, R.raw.s_vizz_1, 1), pool.load(context, R.raw.s_vizz_2, 1), pool.load(context, R.raw.s_vizz_3, 1))
    private val ricoIds = intArrayOf(pool.load(context, R.raw.s_sek_1, 1), pool.load(context, R.raw.s_sek_2, 1), pool.load(context, R.raw.s_sek_3, 1))
    fun bulletPass(volume: Float) { val v = volume.coerceIn(0f, 1f); pool.play(passIds[Random.nextInt(passIds.size)], v, v, 4, 0, 0.92f + Random.nextFloat() * 0.18f) }
    fun bulletHit(volume: Float) { val v = volume.coerceIn(0f, 1f); pool.play(ricoIds[Random.nextInt(ricoIds.size)], v, v, 3, 0, 0.9f + Random.nextFloat() * 0.22f) }
    fun nearMiss(volume: Float) { pool.play(impactId, volume, volume, 2, 0, 1.6f + Random.nextFloat() * 0.3f) }
    fun silencedShot() { pool.play(silencedId, 1f, 1f, 3, 0, 0.95f + Random.nextFloat() * 0.1f) }

    /** Uzun silahların atış sesi (0 makineli, 1 piyade tüfeği, 2 pompalı, 3 ağır makineli). */
    fun gunShot(kind: Int) {
        val id = when (kind) {
            0 -> smgId
            1 -> rifleId
            2 -> shotgunId
            else -> lmgId
        }
        pool.play(id, 1f, 1f, 3, 0, 0.94f + Random.nextFloat() * 0.1f)
    }

    /** Mekanik sesler perdesi değiştirilerek farklı silahlarda da kullanılır. */
    fun rackBack(rate: Float, volume: Float = 1f) = mech(rackBackId, rate, volume)
    /** volume 1: oyuncunun kendi silahı; başkasınınki yakındaysa kısık duyulur. */
    private fun mech(id: Int, rate: Float, v: Float) { if (v > 0.03f) pool.play(id, v, v, if (v >= 1f) 3 else 1, 0, rate) }
    /** Kartal'ın kurma kolu: kaldırıp çekme, itip kilitleme. */
    fun boltOpen(volume: Float) = mech(boltOpenId, 0.98f + Random.nextFloat() * 0.04f, volume)
    fun boltClose(volume: Float) = mech(boltCloseId, 0.98f + Random.nextFloat() * 0.04f, volume)
    fun slideForward(rate: Float, volume: Float = 1f) = mech(slideForwardId, rate, volume)
    fun magIn(rate: Float, volume: Float = 1f) = mech(magInId, rate, volume)
    fun magOut(rate: Float, volume: Float = 1f) = mech(magOutId, rate, volume)
    fun casing(volume: Float, rate: Float) {
        val id = casingIds[Random.nextInt(casingIds.size)]
        pool.play(id, volume, volume, 0, 0, rate * (0.92f + Random.nextFloat() * 0.16f))
    }

    /** Silah sesi, mesafeye göre kısılır: 0 tabanca, 1 makineli, 2 piyade tüfeği, 3 pompalı, 4 keskin nişancı. */
    fun weapon(kind: Int, volume: Float, own: Boolean = false, pan: Float = 0f) {
        val v0 = volume.coerceIn(0f, 1f)
        val prio = if (own) 4 else 3
        if (!own && v0 < 0.45f) {
            // Uzakta birkaç kişi birden tararken hepsini tek tek açmaya gerek yok
            val now = System.nanoTime() / 1000000L
            if (now - farAt in 0L until 55L) return
            farAt = now
        }
        val close = realClose.getOrNull(kind)
        if (close != null && close.isNotEmpty()) {
            // uzaktaki silah: boğuk uzak kayıt
            val id = if (v0 < 0.45f && realFar[kind] != 0) realFar[kind] else close[Random.nextInt(close.size)]
            val vv = if (v0 < 0.45f) (v0 * 1.8f).coerceAtMost(1f) else v0
            pool.at(id, vv, prio, 0.97f + Random.nextFloat() * 0.06f, pan)
            return
        }
        val id = when (kind) {
            0 -> shotId
            1 -> smgId
            2 -> rifleId
            3 -> shotgunId
            else -> sniperId
        }
        val v = volume.coerceIn(0f, 1f)
        pool.play(id, v, v, prio, 0, 0.94f + Random.nextFloat() * 0.1f)
    }

    /** Atıştan sonra çevreden dönen ses: indoor 1 oda, 0 açık alan. Seri atışta üst üste yığılmaz. */
    fun tail(kind: Int, indoor: Float, volume: Float) {
        if (volume < 0.12f) return
        val now = System.nanoTime() / 1000000L
        val gap = if (indoor > 0.5f) 170L else 330L
        if (now - tailAt in 0L until gap) return
        tailAt = now
        val heavy = if (kind == 2 || kind == 3 || kind == 4 || kind == 7 || kind == 8 || kind >= 11) 1 else 0
        val v = volume.coerceAtMost(1f) * (if (indoor > 0.5f) 0.62f else 0.4f)
        pool.play((if (indoor > 0.5f) roomTail else openTail)[heavy], v, v, 1, 0, 0.95f + Random.nextFloat() * 0.1f)
    }

    /** Atışın tepelerden ve binalardan geri dönen yankısı: boğuk, kalın, gecikmeli. */
    fun echo(kind: Int, volume: Float, pan: Float) {
        val id = realFar.getOrElse(kind) { 0 }
        if (id != 0 && volume > 0.02f) pool.at(id, volume.coerceAtMost(1f), 1, 0.80f + Random.nextFloat() * 0.05f, pan)
    }
    /** Şelalenin uğultusu: rüzgâr gibi kısa parçalar art arda. */
    fun water(volume: Float, pan: Float) { pool.at(waterId, volume.coerceIn(0f, 1f), 1, 0.95f + Random.nextFloat() * 0.1f, pan) }

    /** Kafadan ve üst üste öldürme (1..3). */
    fun medal(level: Int) { pool.play(medalIds[(level - 1).coerceIn(0, 2)], 0.85f, 0.85f, 4, 0, 1f) }

    /** Adım; ground: World.under (0 sert, 1 kar, 2 kum, 3 çimen). */
    fun step(volume: Float, ground: Int = 0) {
        val v = volume.coerceIn(0f, 1f)
        if (v < 0.02f) return
        if (ground in 1..3) { pool.play(softIds[(ground - 1) * 3 + Random.nextInt(3)], v, v, 0, 0, 0.92f + Random.nextFloat() * 0.16f); return }
        pool.play(stepIds[Random.nextInt(stepIds.size)], v, v, 0, 0, 0.9f + Random.nextFloat() * 0.2f)
    }
    fun hitTick() { pool.play(tickId, 0.8f, 0.8f, 2, 0, 1f) }
    fun headDing() { pool.play(dingId, 0.9f, 0.9f, 2, 0, 1f) }
    /** Rakip vurulunca: ete giren mermi ve acı inlemesi (ölünce uzun). */
    fun enemyPain(volume: Float, death: Boolean, voice: Boolean, flesh: Boolean) {
        val v = volume.coerceIn(0.15f, 1f)
        if (flesh) pool.play(fleshId, v, v, 1, 0, 0.9f + Random.nextFloat() * 0.2f)
        if (voice) {
            val id = if (death) deathId else gruntIds[Random.nextInt(gruntIds.size)]
            pool.play(id, v * 0.9f, v * 0.9f, 2, 0, 0.92f + Random.nextFloat() * 0.14f)
        }
    }

    /** Bıçak: savurma hışırtısı ya da isabet. */
    fun knife(hit: Boolean) {
        if (hit) pool.play(knifeHitId, 1f, 1f, 2, 0, 0.95f + Random.nextFloat() * 0.1f)
        else pool.play(knifeIds[Random.nextInt(2)], 0.8f, 0.8f, 1, 0, 0.94f + Random.nextFloat() * 0.12f)
    }
    fun smokeHiss(volume: Float) { val v = volume.coerceIn(0f, 1f); if (v > 0.03f) pool.play(smokeId, v, v, 2, 0, 1f) }
    /** Flaş: patlama herkese, çınlama gözü kamaşana. */
    fun flashBang(volume: Float) { val v = volume.coerceIn(0f, 1f); pool.play(bangId, v, v, 4, 0, 1f) }
    fun earRing(volume: Float) { val v = volume.coerceIn(0f, 1f); pool.play(ringId, v, v, 4, 0, 1f) }

    fun explosion(volume: Float) {
        val v = volume.coerceIn(0f, 1f)
        pool.play(boomId, v, v, 4, 0, 0.95f + Random.nextFloat() * 0.1f)
    }

    fun grenadeBounce(volume: Float) {
        val v = volume.coerceIn(0f, 1f)
        pool.play(clinkId, v, v, 1, 0, 0.9f + Random.nextFloat() * 0.25f)
    }

    fun heart(volume: Float) { val v = volume.coerceIn(0f, 1f); pool.play(heartId, v, v, 1, 0, 1f) }
    /** Kalp atışı: iki boğuk vuruş. */
    private fun synthHeart(): FloatArray {
        val a = FloatArray((sr * 0.42f).toInt())
        for (k in 0..1) {
            val s = (sr * (if (k == 0) 0f else 0.17f)).toInt()
            for (i in s until a.size) {
                val t = (i - s) / sr.toFloat()
                val e = min(1f, t / 0.008f) * kotlin.math.exp(-t * 26f)
                val f = 62f + 46f * kotlin.math.exp(-t * 30f)
                a[i] += e * (kotlin.math.sin(6.2832f * f * t) + 0.35f * kotlin.math.sin(6.2832f * f * 2f * t)) * (if (k == 0) 0.72f else 0.55f)
            }
        }
        return a
    }
    fun hurt() { pool.play(hurtId, 1f, 1f, 2, 0, 0.9f + Random.nextFloat() * 0.2f) }
    fun reloadSound(rate: Float) {
        magOut(rate)
    }

    fun release() { introStop(); musicStop(); pool.release() }

    /** Açılış sesinin şu anki saniyesi; çalmıyorsa -1. Animasyon bu saati izler, ses ile görüntü ayrılmaz. */
    fun introAt(): Float = try { intro?.let { if (it.isPlaying) it.currentPosition / 1000f else -1f } ?: -1f } catch (_: Exception) { -1f }
    @Volatile private var intro: android.media.MediaPlayer? = null
    /** Açılış animasyonunun sesi (araclar/build_intro.py). */
    fun introStart() {
        try {
            intro = android.media.MediaPlayer.create(app, R.raw.s_intro)?.also { p ->
                p.setOnCompletionListener { introStop() }
                p.start()
            }
        } catch (_: Exception) { introStop() }
    }
    fun introStop() {
        val p = intro ?: return
        intro = null
        try { p.release() } catch (_: Exception) {}
    }

    private var lobby: android.media.MediaPlayer? = null
    private var lobbyHold = false
    /** Lobi müziği (araclar/build_lobi.py): k 0..1 ses; 0'da durur. */
    fun music(k: Float) {
        if (lobbyHold) return
        try {
            if (k <= 0f) { lobby?.let { if (it.isPlaying) it.pause() }; return }
            val p = lobby ?: (android.media.MediaPlayer.create(app, R.raw.m_lobi) ?: return).also { it.isLooping = true; lobby = it }
            p.setVolume(k * k * 0.6f, k * k * 0.6f)
            if (!p.isPlaying) p.start()
        } catch (_: Exception) { musicStop() }
    }
    /** Uygulama arka plana geçince susar, dönünce kaldığı yerden sürer. */
    fun musicHold(on: Boolean) {
        if (on) engine(false, false, 0f, 0f, 0f, 0f)
        lobbyHold = on
        if (on) try { lobby?.let { if (it.isPlaying) it.pause() } } catch (_: Exception) { musicStop() }
    }
    private fun musicStop() {
        val p = lobby ?: return
        lobby = null
        try { p.release() } catch (_: Exception) {}
    }

    /** Ayak sesi: yumuşak bas darbe + kısa sürtünme. */
    private fun synthStep(seed: Int): FloatArray {
        val out = FloatArray((sr * 0.18f).toInt())
        val rnd = Random(seed)
        hit(out, 0f, floatArrayOf(70f + rnd.nextFloat() * 20f, 120f), 45f, 0f, 1f, rnd)
        var lp = 0f
        for (i in out.indices) {
            val t = i.toFloat() / sr
            lp += ((rnd.nextFloat() * 2f - 1f) - lp) * 0.25f
            out[i] += lp * exp(-t * 60f) * 1.2f
        }
        return normalize(out, 1.3f)
    }

    /**
     * İnsan inlemesi: ses telleri gibi darbe dizisi, ağız boşluğu gibi iki rezonansla süzülür.
     * Perde düşerek biter; ölüm sesi daha uzun ve kısık.
     */
    private fun synthGrunt(seed: Int, death: Boolean): FloatArray {
        val rnd = Random(seed)
        val len = if (death) 0.85f else 0.32f + rnd.nextFloat() * 0.08f
        val out = FloatArray((sr * len).toInt())
        val f0a = if (death) 150f else 175f + rnd.nextFloat() * 40f
        val f0b = if (death) 78f else 115f + rnd.nextFloat() * 20f
        val formants = floatArrayOf(560f + rnd.nextFloat() * 120f, 1050f + rnd.nextFloat() * 200f, 2500f)
        val gains = floatArrayOf(1f, 0.6f, 0.18f)
        val y1 = FloatArray(3)
        val y2 = FloatArray(3)
        var phase = 0f
        for (i in out.indices) {
            val t = i.toFloat() / sr
            val k = t / len
            val f0 = f0a + (f0b - f0a) * k + (rnd.nextFloat() - 0.5f) * 6f
            phase += f0 / sr
            var src = 0f
            if (phase >= 1f) { phase -= 1f; src = 1f }
            src += (rnd.nextFloat() * 2f - 1f) * 0.12f // nefes
            val env = min(1f, t * 60f) * exp(-k * (if (death) 2.2f else 3.0f)) * (1f - k * 0.3f)
            var o = 0f
            for (j in 0..2) {
                val w = 2f * PI.toFloat() * formants[j] / sr
                val r = 0.985f
                val y = src + 2f * r * cos(w) * y1[j] - r * r * y2[j]
                y2[j] = y1[j]
                y1[j] = y
                o += y * gains[j]
            }
            out[i] = o * env
        }
        return normalize(out, 1.6f)
    }

    /** Mermi ete girer: boğuk, ıslak darbe. */
    private fun synthFlesh(): FloatArray {
        val out = FloatArray((sr * 0.16f).toInt())
        val rnd = Random(11)
        hit(out, 0f, floatArrayOf(90f, 140f), 30f, 0f, 1f, rnd)
        var lp = 0f
        for (i in out.indices) {
            val t = i.toFloat() / sr
            lp += ((rnd.nextFloat() * 2f - 1f) - lp) * 0.18f
            out[i] += lp * exp(-t * 35f) * 1.6f
        }
        return normalize(out, 1.8f)
    }

    /** El bombası patlaması: sert çatlama, derin gümbürtü ve uzun yankı. */
    private fun synthExplosion(): FloatArray {
        val len = 2.4f
        val out = FloatArray((sr * len).toInt())
        val rnd = Random(21)
        var lp1 = 0f
        var lp2 = 0f
        var ph = 0.0
        for (i in out.indices) {
            val t = i.toFloat() / sr
            val n = rnd.nextFloat() * 2f - 1f
            lp1 += (n - lp1) * 0.06f
            lp2 += (lp1 - lp2) * 0.05f
            val crack = n * exp(-t * 90f) * 0.9f
            val rumble = lp2 * 9f * exp(-t * 1.7f)
            val body = lp1 * 2.5f * exp(-t * 6f)
            val f = 55.0 * exp(-t * 1.5f).toDouble() + 28.0
            ph += 2.0 * PI * f / sr
            val boom = sin(ph).toFloat() * exp(-t * 3.2f) * 0.9f
            out[i] = crack + rumble + body + boom
        }
        return normalize(out, 2.4f)
    }

    /** El bombası yere çarpar: metal tıngırtı. */
    private fun synthClink(): FloatArray {
        val out = FloatArray((sr * 0.18f).toInt())
        val rnd = Random(22)
        hit(out, 0f, floatArrayOf(1450f, 2380f, 3700f), 32f, 0.3f, 1f, rnd)
        hit(out, 0.03f, floatArrayOf(180f, 260f), 45f, 0.2f, 0.6f, rnd)
        return normalize(out, 1.3f)
    }

    /** İsabet işareti sesi: kısa, kuru tık. */
    private fun synthBeep(): FloatArray {
        val n = (sr * 0.085f).toInt()
        return FloatArray(n) { i ->
            val t = i / sr.toFloat()
            val env = min(1f, min(i / 90f, (n - i) / 260f))
            (kotlin.math.sin(2.0 * Math.PI * 2350.0 * t) + 0.3 * kotlin.math.sin(2.0 * Math.PI * 4700.0 * t)).toFloat() * env * 0.55f
        }
    }

    private fun synthTick(): FloatArray {
        val out = FloatArray((sr * 0.06f).toInt())
        val rnd = Random(5)
        hit(out, 0f, floatArrayOf(2600f, 3900f), 120f, 0.4f, 1f, rnd)
        return normalize(out, 1.2f)
    }

    /** Kafadan vuruş: metalik çınlama. */
    private fun synthDing(): FloatArray {
        val out = FloatArray((sr * 0.35f).toInt())
        val rnd = Random(6)
        hit(out, 0f, floatArrayOf(1850f, 2770f, 4100f), 14f, 0.2f, 1f, rnd)
        return normalize(out, 1.2f)
    }

    /** Oyuncu vurulunca: tok darbe. */
    private fun synthHurt(): FloatArray {
        val out = FloatArray((sr * 0.25f).toInt())
        val rnd = Random(7)
        hit(out, 0f, floatArrayOf(60f, 95f), 18f, 0f, 1f, rnd)
        var lp = 0f
        for (i in out.indices) {
            val t = i.toFloat() / sr
            lp += ((rnd.nextFloat() * 2f - 1f) - lp) * 0.15f
            out[i] += lp * exp(-t * 35f) * 2f
        }
        return normalize(out, 1.5f)
    }

    // ---------- Sentez ----------

    /**
     * Kalın ve güçlü silah sesi; dört katman ayrı ayrı üretilip karıştırılır:
     * keskin çatlama, orta frekanslı "havlama", alçak gövde gürlemesi ve göğüste hissedilen bas darbe.
     * Ardından doyurma (distorsiyon) ve kapalı atış poligonu yankısı eklenir.
     */
    private fun synthGunshot(): FloatArray {
        val n = (sr * 1.7f).toInt()
        val rnd = Random(11)
        val crack = FloatArray(n)
        val bark = FloatArray(n)
        val body = FloatArray(n)
        val boom = FloatArray(n)

        var bpHi = 0f
        var bpLo = 0f
        var lp1 = 0f
        var lp2 = 0f
        var phase = 0.0
        for (i in 0 until n) {
            val t = i.toFloat() / sr
            val noise = rnd.nextFloat() * 2f - 1f

            crack[i] = noise * exp(-t * 260f)

            bpHi += (noise - bpHi) * 0.2f
            bpLo += (bpHi - bpLo) * 0.03f
            bark[i] = (bpHi - bpLo) * exp(-t * 10f)

            val k = 0.012f + 0.15f * exp(-t * 14f)
            lp1 += (noise - lp1) * k
            lp2 += (lp1 - lp2) * k
            body[i] = lp2 * exp(-t * 4.2f)

            val f = 30.0 + 120.0 * exp(-t * 16.0)
            phase += 2 * PI * f / sr
            boom[i] = (sin(phase) * exp(-t * 5.0)).toFloat()
        }
        peak(crack); peak(bark); peak(body); peak(boom)

        val dry = FloatArray(n)
        for (i in 0 until n) {
            val t = i.toFloat() / sr
            val attack = min(1f, t / 0.0004f)
            val mix = crack[i] * 0.75f + bark[i] * 1.0f + body[i] * 0.9f + boom[i] * 1.2f
            dry[i] = tanh(mix * attack * 2.4f)
        }

        // Kapalı atış poligonu: Schroeder yankısı + erken yansımalar
        val wet = FloatArray(n)
        val combs = floatArrayOf(0.0297f, 0.0371f, 0.0411f, 0.0437f)
        for (d in combs) {
            val c = comb(dry, (d * sr).toInt(), 0.8f, 0.35f)
            for (i in 0 until n) wet[i] += c[i] * 0.25f
        }
        val ap = allpass(allpass(wet, (0.005f * sr).toInt(), 0.7f), (0.0017f * sr).toInt(), 0.7f)
        val out = FloatArray(n)
        val taps = arrayOf(0.019f to 0.45f, 0.043f to 0.32f, 0.071f to 0.22f)
        for (i in 0 until n) out[i] = dry[i] + ap[i] * 0.5f
        for ((delay, gain) in taps) {
            val off = (delay * sr).toInt()
            for (i in off until n) out[i] += dry[i - off] * gain
        }
        // Sonunda yumuşak kesilme
        val fade = (0.25f * sr).toInt()
        for (j in 0 until fade) out[n - 1 - j] *= j.toFloat() / fade
        return normalize(out, 2.6f)
    }

    /**
     * Keskin nişancı tüfeği: tabancadan daha uzun ve kalın patlama;
     * açık havada uzaktaki binalardan geri dönen, boğuklaşmış yankılar.
     */
    private fun synthSniper(): FloatArray {
        val n = (sr * 2.8f).toInt()
        val rnd = Random(21)
        val crack = FloatArray(n)
        val bark = FloatArray(n)
        val body = FloatArray(n)
        val boom = FloatArray(n)
        var bpHi = 0f
        var bpLo = 0f
        var lp1 = 0f
        var lp2 = 0f
        var phase = 0.0
        for (i in 0 until n) {
            val t = i.toFloat() / sr
            val noise = rnd.nextFloat() * 2f - 1f
            crack[i] = noise * exp(-t * 200f)
            bpHi += (noise - bpHi) * 0.15f
            bpLo += (bpHi - bpLo) * 0.02f
            bark[i] = (bpHi - bpLo) * exp(-t * 7f)
            val k = 0.008f + 0.12f * exp(-t * 10f)
            lp1 += (noise - lp1) * k
            lp2 += (lp1 - lp2) * k
            body[i] = lp2 * exp(-t * 3f)
            val f = 26.0 + 100.0 * exp(-t * 12.0)
            phase += 2 * PI * f / sr
            boom[i] = (sin(phase) * exp(-t * 3.5)).toFloat()
        }
        peak(crack); peak(bark); peak(body); peak(boom)
        val dry = FloatArray(n)
        for (i in 0 until n) {
            val t = i.toFloat() / sr
            val attack = min(1f, t / 0.0003f)
            dry[i] = tanh((crack[i] * 0.9f + bark[i] + body[i] + boom[i] * 1.3f) * attack * 2.6f)
        }
        // Yankılar uzaktan geldiği için tizleri kaybolmuş olur
        val dark = FloatArray(n)
        var lp = 0f
        for (i in 0 until n) { lp += (dry[i] - lp) * 0.08f; dark[i] = lp }
        peak(dark)
        val out = dry.copyOf()
        val echoes = arrayOf(0.29f to 0.42f, 0.47f to 0.3f, 0.74f to 0.22f, 1.05f to 0.15f, 1.45f to 0.09f)
        for ((delay, gain) in echoes) {
            val off = (delay * sr).toInt()
            for (i in off until n) out[i] += dark[i - off] * gain
        }
        val fade = (0.4f * sr).toInt()
        for (j in 0 until fade) out[n - 1 - j] *= j.toFloat() / fade
        return normalize(out, 2.4f)
    }

    /**
     * Genel atış sesi: çatlama, havlama, gövde ve bas darbe katmanları; ardından kısa poligon yankısı.
     * dur: saniye, crackD/barkD/bodyD: sönme hızları, f0/f1: bas darbenin başlangıç/bitiş frekansı,
     * boomD: bas sönmesi, wCrack/wBark/wBody/wBoom: karışım ağırlıkları, drive: doyurma.
     */
    private fun synthShot(
        seed: Int, dur: Float, crackD: Float, barkD: Float, bodyD: Float,
        f1: Double, f0: Double, boomD: Double,
        wCrack: Float, wBark: Float, wBody: Float, wBoom: Float, drive: Float
    ): FloatArray {
        val n = (sr * dur).toInt()
        val rnd = Random(seed)
        val crack = FloatArray(n)
        val bark = FloatArray(n)
        val body = FloatArray(n)
        val boom = FloatArray(n)
        var bpHi = 0f
        var bpLo = 0f
        var lp1 = 0f
        var lp2 = 0f
        var phase = 0.0
        for (i in 0 until n) {
            val t = i.toFloat() / sr
            val noise = rnd.nextFloat() * 2f - 1f
            crack[i] = noise * exp(-t * crackD)
            bpHi += (noise - bpHi) * 0.2f
            bpLo += (bpHi - bpLo) * 0.03f
            bark[i] = (bpHi - bpLo) * exp(-t * barkD)
            val k = 0.012f + 0.15f * exp(-t * 14f)
            lp1 += (noise - lp1) * k
            lp2 += (lp1 - lp2) * k
            body[i] = lp2 * exp(-t * bodyD)
            val f = f1 + (f0 - f1) * exp(-t * 16.0)
            phase += 2 * PI * f / sr
            boom[i] = (sin(phase) * exp(-t * boomD)).toFloat()
        }
        peak(crack); peak(bark); peak(body); peak(boom)
        val dry = FloatArray(n)
        for (i in 0 until n) {
            val t = i.toFloat() / sr
            val attack = min(1f, t / 0.0004f)
            dry[i] = tanh((crack[i] * wCrack + bark[i] * wBark + body[i] * wBody + boom[i] * wBoom) * attack * drive)
        }
        val out = dry.copyOf()
        val taps = arrayOf(0.021f to 0.4f, 0.047f to 0.28f, 0.083f to 0.18f, 0.13f to 0.1f)
        var lp = 0f
        val dark = FloatArray(n)
        for (i in 0 until n) { lp += (dry[i] - lp) * 0.25f; dark[i] = lp }
        for ((delay, gain) in taps) {
            val off = (delay * sr).toInt()
            for (i in off until n) out[i] += dark[i - off] * gain
        }
        val fade = (0.2f * sr).toInt()
        for (j in 0 until fade) out[n - 1 - j] *= j.toFloat() / fade
        return normalize(out, 2.4f)
    }

    /**
     * Susturuculu tüfek: gerçekte de sessiz değildir. Merminin ses hızını aşmasından gelen keskin
     * bir çatlama, susturucudan çıkan tok bir "tak" ve hemen ardından mekanizmanın metalik sesi.
     */
    private fun synthSilenced(): FloatArray {
        val shot = synthShot(71, 0.7f, 520f, 34f, 16f, 70.0, 210.0, 22.0, 1.0f, 0.45f, 0.75f, 0.55f, 2.0f)
        val rnd = Random(77)
        for (i in shot.indices) shot[i] *= 0.8f
        hit(shot, 0.035f, floatArrayOf(1700f, 2900f, 4300f), 90f, 0.6f, 0.35f, rnd)
        hit(shot, 0.07f, floatArrayOf(1200f, 2300f), 110f, 0.5f, 0.2f, rnd)
        return normalize(shot, 1.4f)
    }

    /** Uzaktaki hedefe isabet: boğuk bir "tok" ses. */
    private fun synthImpact(): FloatArray {
        val out = FloatArray((sr * 0.3f).toInt())
        val rnd = Random(8)
        hit(out, 0f, floatArrayOf(85f, 140f), 22f, 0f, 1f, rnd)
        var lp = 0f
        for (i in out.indices) {
            val t = i.toFloat() / sr
            lp += ((rnd.nextFloat() * 2f - 1f) - lp) * 0.1f
            out[i] += lp * exp(-t * 40f) * 2.5f
        }
        return normalize(out, 1.5f)
    }

    private fun synthDryClick(): FloatArray {
        val out = FloatArray((sr * 0.08f).toInt())
        hit(out, 0f, floatArrayOf(3100f, 4700f, 6900f), 220f, 0.8f, 1f, Random(1))
        return normalize(out, 1f)
    }

    private fun synthMagDrop(): FloatArray {
        val out = FloatArray((sr * 0.35f).toInt())
        val rnd = Random(7)
        hit(out, 0f, floatArrayOf(120f, 260f), 25f, 0f, 0.8f, rnd)
        hit(out, 0f, floatArrayOf(700f, 1300f, 2100f, 3300f), 40f, 0.6f, 0.8f, rnd)
        hit(out, 0.05f, floatArrayOf(900f, 1800f), 60f, 0.4f, 0.4f, rnd)
        return normalize(out, 1.3f)
    }

    // ---------- Yardımcılar ----------

    private fun comb(input: FloatArray, delay: Int, feedback: Float, damp: Float): FloatArray {
        val out = FloatArray(input.size)
        val buf = FloatArray(delay)
        var idx = 0
        var filt = 0f
        for (i in input.indices) {
            val y = buf[idx]
            filt = y * (1f - damp) + filt * damp
            buf[idx] = input[i] + filt * feedback
            idx = (idx + 1) % delay
            out[i] = y
        }
        return out
    }

    private fun allpass(input: FloatArray, delay: Int, g: Float): FloatArray {
        val out = FloatArray(input.size)
        val buf = FloatArray(delay)
        var idx = 0
        for (i in input.indices) {
            val b = buf[idx]
            out[i] = -input[i] + b
            buf[idx] = input[i] + b * g
            idx = (idx + 1) % delay
        }
        return out
    }

    /** Başı ve sonu yumuşak: üst üste binen parçalar kesintisiz duyulur. */
    private fun soften(a: FloatArray, t: Float) {
        val n = (t * sr).toInt()
        for (i in 0 until n) { val k = i.toFloat() / n; a[i] *= k; a[a.size - 1 - i] *= k }
    }

    /** Pervaneli uçak: iki motorun homurtusu ve pervane çırpması. */
    private fun synthPlane(): FloatArray {
        val out = FloatArray((1.2f * sr).toInt())
        val rnd = Random(71)
        val w = (2 * PI).toFloat()
        var lp = 0f
        for (i in out.indices) {
            val t = i.toFloat() / sr
            var v = 0f
            for (h in 1..7) v += (sin(w * 75f * h * t) + sin(w * 77.5f * h * t + h)) / (h + 0.6f)
            lp += (rnd.nextFloat() * 2f - 1f - lp) * 0.12f
            out[i] = v * (0.75f + 0.25f * sin(w * 25f * t)) + lp * 1.4f
        }
        normalize(out, 1.2f)
        soften(out, 0.4f)
        return out
    }

    /** Dökülen su: geniş bantlı hışırtı ile alttan gelen kalın gürleme. */
    private fun synthWater(): FloatArray {
        val out = FloatArray((2f * sr).toInt())
        val rnd = Random(91)
        var a = 0f
        var b = 0f
        var c = 0f
        for (i in out.indices) {
            val n = rnd.nextFloat() * 2f - 1f
            a += (n - a) * 0.42f
            b += (n - b) * 0.10f
            c += (n - c) * 0.018f
            out[i] = a * 0.30f + b * 0.55f + c * 1.6f
        }
        normalize(out, 1f)
        soften(out, 0.6f)
        return out
    }

    private fun synthWind(): FloatArray {
        val out = FloatArray((1.2f * sr).toInt())
        val rnd = Random(72)
        var lp = 0f
        var lp2 = 0f
        for (i in out.indices) {
            lp += (rnd.nextFloat() * 2f - 1f - lp) * 0.09f
            lp2 += (lp - lp2) * 0.2f
            out[i] = lp2 * (0.8f + 0.2f * sin(i.toFloat() / sr * 9f))
        }
        normalize(out, 1f)
        soften(out, 0.45f)
        return out
    }

    /** Kumaşın hışırdayıp gerilmesi. */
    private fun synthPunch(seed: Int): FloatArray {
        val out = FloatArray((0.24f * sr).toInt())
        swish(out, 0.01f, 0.17f, 1f, Random(seed))
        return normalize(out, 0.9f)
    }

    private fun synthPunchHit(): FloatArray {
        val out = FloatArray((0.26f * sr).toInt())
        val rnd = Random(83)
        hit(out, 0f, floatArrayOf(78f, 118f, 190f), 26f, 0.9f, 1.4f, rnd)
        hit(out, 0.012f, floatArrayOf(240f, 410f), 60f, 1.2f, 0.5f, rnd)
        return normalize(out, 1.9f)
    }

    private fun synthKill(): FloatArray {
        val out = FloatArray((0.42f * sr).toInt())
        val rnd = Random(84)
        hit(out, 0f, floatArrayOf(150f, 220f), 34f, 0.5f, 0.9f, rnd)
        hit(out, 0.05f, floatArrayOf(1180f, 1770f, 2960f), 15f, 0.05f, 0.55f, rnd)
        hit(out, 0.13f, floatArrayOf(1570f, 2355f, 3930f), 11f, 0.03f, 0.6f, rnd)
        return normalize(out, 1.2f)
    }

    private fun synthThud(): FloatArray {
        val out = FloatArray((0.62f * sr).toInt())
        val rnd = Random(85)
        hit(out, 0f, floatArrayOf(52f, 84f, 130f), 17f, 1.0f, 1.3f, rnd)
        hit(out, 0.075f, floatArrayOf(60f, 98f), 20f, 0.9f, 1.0f, rnd)
        swish(out, 0.05f, 0.30f, 0.28f, rnd)
        hit(out, 0.20f, floatArrayOf(900f, 1450f), 55f, 0.5f, 0.16f, rnd)
        hit(out, 0.29f, floatArrayOf(760f, 1300f), 55f, 0.5f, 0.12f, rnd)
        return normalize(out, 1.6f)
    }

    /** Ağır tahta sandığın yere oturması. */
    private fun synthCrate(): FloatArray {
        val out = FloatArray((0.8f * sr).toInt())
        val rnd = Random(74)
        hit(out, 0f, floatArrayOf(58f, 92f, 171f), 10f, 0.8f, 1.6f, rnd)
        hit(out, 0.01f, floatArrayOf(310f, 455f, 720f), 26f, 0.6f, 0.6f, rnd)
        hit(out, 0.17f, floatArrayOf(75f, 240f, 390f), 20f, 0.5f, 0.5f, rnd)
        return normalize(out, 1.8f)
    }

    /** Metal parçaların çarpması: sönümlenen sinüsler + kısa gürültü. */
    private fun hit(
        out: FloatArray, start: Float, freqs: FloatArray,
        decay: Float, noiseAmt: Float, amp: Float, rnd: Random
    ) {
        val s0 = (start * sr).toInt()
        val twoPi = (2 * PI).toFloat()
        for (i in s0 until out.size) {
            val t = (i - s0).toFloat() / sr
            val env = exp(-t * decay)
            if (env < 0.0005f) break
            var v = 0f
            for (f in freqs) v += sin(twoPi * f * t)
            v /= freqs.size
            v += (rnd.nextFloat() * 2f - 1f) * noiseAmt * exp(-t * decay * 3f)
            out[i] += v * env * amp
        }
    }

    /** Sürtünme / kayma sesi: filtrelenmiş gürültü. */
    private fun swish(out: FloatArray, start: Float, dur: Float, amp: Float, rnd: Random) {
        val s0 = (start * sr).toInt()
        val n = (dur * sr).toInt()
        var lp = 0f
        var prev = 0f
        for (j in 0 until n) {
            val i = s0 + j
            if (i >= out.size) break
            val noise = rnd.nextFloat() * 2f - 1f
            lp += (noise - lp) * 0.35f
            val band = lp - prev
            prev = lp
            val env = sin(PI.toFloat() * j / n)
            out[i] += band * env * amp * 3f
        }
    }

    private fun peak(a: FloatArray) {
        var m = 0f
        for (v in a) m = max(m, abs(v))
        if (m > 0f) for (i in a.indices) a[i] /= m
    }

    private fun normalize(a: FloatArray, drive: Float): FloatArray {
        peak(a)
        val d = tanh(drive)
        for (i in a.indices) a[i] = tanh(a[i] * drive) / d * 0.98f
        return a
    }

    private fun load(dir: File, name: String, data: FloatArray): Int {
        val file = File(dir, name)
        writeWav(file, data)
        return pool.load(file.absolutePath, 1)
    }

    private fun writeWav(file: File, data: FloatArray) {
        val bytes = data.size * 2
        val bb = ByteBuffer.allocate(44 + bytes).order(ByteOrder.LITTLE_ENDIAN)
        bb.put("RIFF".toByteArray()); bb.putInt(36 + bytes); bb.put("WAVE".toByteArray())
        bb.put("fmt ".toByteArray()); bb.putInt(16); bb.putShort(1); bb.putShort(1)
        bb.putInt(sr); bb.putInt(sr * 2); bb.putShort(2); bb.putShort(16)
        bb.put("data".toByteArray()); bb.putInt(bytes)
        for (v in data) bb.putShort((v.coerceIn(-1f, 1f) * 32767f).toInt().toShort())
        file.writeBytes(bb.array())
    }
}

/** Çalma komutlarını ayrı iş parçacığında, önem sırasıyla verir: ses sistemi yavaşlarsa ne çizim ne de silah sesi bekler. */
private class Mixer(private val sp: SoundPool) {
    private val queue = SoundQueue()
    private val lock = Object()
    private var closed = false
    private var voiceStream = 0
    private val thread = Thread({
        android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_AUDIO)
        run()
    }, "ses").also { it.start() }

    private fun run() {
        while (true) {
            val c = synchronized(lock) {
                var x: SoundCmd? = null
                while (!closed) {
                    x = queue.take(now())
                    if (x != null || loopNew) break
                    lock.wait()
                }
                if (closed) return
                if (loopNew) { loopNew = false; for (i in 0 until loopN) { nowV[i] = wantV[i]; nowR[i] = wantR[i] }; turn = true }
                x
            }
            if (turn) { turn = false; turnLoops() }
            if (c == null) continue
            if (c.voice && voiceStream != 0) sp.stop(voiceStream)
            val s = sp.play(c.id, c.vol * min(1f, 1f - c.pan), c.vol * min(1f, 1f + c.pan), c.prio, 0, c.rate)
            if (c.voice) voiceStream = s
        }
    }

    // Sürekli sesler: istenen ses ve perde burada uygulanır
    private var loopNew = false
    private var turn = false
    private var loopN = 0
    private var loopId = IntArray(0)
    private val wantV = FloatArray(10)
    private val wantR = FloatArray(10)
    private val nowV = FloatArray(10)
    private val nowR = FloatArray(10)
    private val streams = IntArray(10)
    fun loops(ids: IntArray, vol: FloatArray, rate: FloatArray) = synchronized(lock) {
        loopId = ids
        loopN = ids.size
        for (i in ids.indices) { wantV[i] = vol[i]; wantR[i] = rate[i] }
        loopNew = true
        lock.notify()
    }

    private fun turnLoops() {
        for (i in 0 until loopN) {
            val v = nowV[i]
            if (v < 0.012f) { if (streams[i] != 0) { sp.stop(streams[i]); streams[i] = 0 }; continue }
            if (streams[i] == 0) streams[i] = sp.play(loopId[i], v, v, 7, -1, nowR[i])
            else { sp.setVolume(streams[i], v, v); sp.setRate(streams[i], nowR[i]) }
        }
    }

    private fun now() = System.nanoTime() / 1000000L
    private fun add(id: Int, v: Float, prio: Int, rate: Float, voice: Boolean, pan: Float = 0f) = synchronized(lock) {
        if (!closed) { queue.offer(SoundCmd(id, v, prio, rate, voice, now(), pan)); lock.notify() }
    }

    fun load(c: Context, id: Int, p: Int) = sp.load(c, id, p)
    fun load(path: String, p: Int) = sp.load(path, p)
    fun play(id: Int, l: Float, r: Float, prio: Int, loop: Int, rate: Float) = add(id, l, prio, rate, false)
    /** Yönü belli ses: pan -1 sol, 1 sağ. */
    fun at(id: Int, v: Float, prio: Int, rate: Float, pan: Float) = add(id, v, prio, rate, false, pan.coerceIn(-0.85f, 0.85f))
    /** Konuşma: aynı anda tek ses. */
    fun voice(id: Int, l: Float, r: Float, prio: Int, loop: Int, rate: Float) = add(id, l, prio, rate, true)
    fun release() {
        synchronized(lock) { closed = true; lock.notifyAll() }
        thread.join(300)
        sp.release()
    }
}
