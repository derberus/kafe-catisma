package com.kafecatisma.app

import kotlin.math.max
import kotlin.math.min

/**
 * Oyuncunun kariyeri: puan, seviye, rütbe, günlük görevler ve açılan ödüller.
 * Android'e bağlı değildir; kayıt yeri dışarıdan verilir (telefonda ayar dosyası, denemede liste).
 */
class Career(private val store: Store, private val today: () -> Int = { dayOf(System.currentTimeMillis()) }) {

    interface Store {
        fun get(key: String, def: Float): Float
        fun put(values: Map<String, Float>)
    }

    /** Bir maçta oyuncunun yaptıkları; Game doldurur. */
    class Tally {
        var kills = 0
        var heads = 0
        var knife = 0
        var nade = 0
        var sniper = 0
        var shotgun = 0
        var pistol = 0
        var rounds = 0
        var bombs = 0
        fun clear() { kills = 0; heads = 0; knife = 0; nade = 0; sniper = 0; shotgun = 0; pistol = 0; rounds = 0; bombs = 0 }

        fun kill(gun: Weapon, head: Boolean, bomb: Boolean) {
            kills++
            if (bomb) { nade++; return }
            if (head) heads++
            when {
                gun.id == 10 -> knife++
                gun.like == 4 -> sniper++
                gun.like == 3 -> shotgun++
                gun.slot == 0 -> pistol++
            }
        }
    }

    class Task(val text: String, val goal: Int, val xp: Int, val count: (Tally, Boolean, Boolean, Int) -> Int)

    /** Maç sonu ekranında gösterilen kazanç. */
    class Gain(val lines: List<Pair<String, Int>>, val total: Int, val fromXp: Int, val toXp: Int, val unlocked: List<Look>) {
        val fromLevel = levelOf(fromXp)
        val toLevel = levelOf(toXp)
    }

    /** Ödül: kaplama ya da kıyafet; index resim dosyasının numarası. */
    class Look(val gun: Boolean, val index: Int, val name: String, val level: Int, val move: Boolean = false) {
        val kind get() = if (gun) "kaplama" else if (move) "hareket" else "kıyafet"
    }

    @Volatile var xp = store.get("k_puan", 0f).toInt()
        private set
    val level get() = levelOf(xp)
    @Volatile var skin = 0
        private set
    @Volatile var kit = 0
        private set
    var matches = store.get("k_mac", 0f).toInt()
        private set
    var wins = store.get("k_galibiyet", 0f).toInt()
        private set
    var kills = store.get("k_oldurme", 0f).toInt()
        private set
    var heads = store.get("k_kafa", 0f).toInt()
        private set
    /** Son biten maçın kazancı; ekran gösterince boşaltır. */
    @Volatile var last: Gain? = null
    /** Açılmış ama daha bakılmamış ödül var. */
    @Volatile var fresh = store.get("k_yeni", 0f) > 0.5f
        private set
    private var day = store.get("k_gun", -1f).toInt()
    private val done = IntArray(3) { store.get("k_gorev$it", 0f).toInt() }

    init {
        skin = store.get("k_kaplama", 0f).toInt().let { i -> if (SKINS.any { it.index == i && it.level <= level }) i else 0 }
        kit = store.get("k_kiyafet", 0f).toInt().let { i -> if (KITS.any { it.index == i && it.level <= level }) i else 0 }
    }

    fun open(l: Look) = level >= l.level
    fun worn(l: Look) = if (l.move) false else if (l.gun) skin == l.index else kit == l.index
    fun wear(l: Look): Boolean {
        if (!open(l) || l.move) return false
        if (l.gun) skin = l.index else kit = l.index
        store.put(mapOf("k_kaplama" to skin.toFloat(), "k_kiyafet" to kit.toFloat()))
        return true
    }

    fun seen() { if (fresh) { fresh = false; store.put(mapOf("k_yeni" to 0f)) } }

    /** Bugünün üç görevi; gün değişince ilerleme sıfırlanır. */
    fun tasks(): List<Task> = pick(newDay())
    fun progress(i: Int): Int { newDay(); return done[i] }

    @Synchronized private fun newDay(): Int {
        val d = today()
        if (d != day) {
            day = d
            done.fill(0)
            store.put(mapOf("k_gun" to d.toFloat(), "k_gorev0" to 0f, "k_gorev1" to 0f, "k_gorev2" to 0f))
        }
        return d
    }

    /**
     * Maçın puanını yazar. full: maç sonuna kadar oynandı; yarıda bırakılırsa yalnız öldürmeler sayılır.
     * place: takımsız ve paraşüt türünde sıra (yoksa 0). drop: paraşüt türü.
     */
    @Synchronized fun finish(t: Tally, full: Boolean, win: Boolean, diff: Int, place: Int = 0, drop: Boolean = false): Gain {
        val lines = ArrayList<Pair<String, Int>>()
        fun add(s: String, v: Int) { if (v > 0) lines.add(s to v) }
        add("Öldürme  ×${t.kills}", t.kills * 20)
        add("Kafadan  ×${t.heads}", t.heads * 10)
        add("Kazanılan round  ×${t.rounds}", t.rounds * 15)
        add("Bomba kurma / imha  ×${t.bombs}", t.bombs * 40)
        if (full) add("Maçı bitirme", 60)
        if (full && win) add("Galibiyet", 120)
        else if (full && place in 2..3) add("İlk üç", 60)
        val sum = lines.sumOf { it.second }
        // Zor rakip daha çok, kolay rakip daha az puan verir
        val extra = sum * DIFF[diff.coerceIn(0, 2)] / 100
        if (extra > 0) lines.add("Zor rakip" to extra) else if (extra < 0) lines.add("Kolay rakip" to extra)
        var total = sum + extra
        val list = tasks()
        for (i in list.indices) {
            val k = list[i]
            if (done[i] >= k.goal) continue
            done[i] = min(k.goal, done[i] + k.count(t, full, win, if (drop) place else 0))
            if (done[i] >= k.goal) { lines.add("Görev: ${k.text}" to k.xp); total += k.xp }
        }
        val from = xp
        val old = level
        xp = min(from + total, 9_000_000)
        val news = (SKINS + KITS + MOVES).filter { it.level in old + 1..level }.sortedBy { it.level }
        if (news.isNotEmpty()) fresh = true
        kills += t.kills
        heads += t.heads
        if (full) { matches++; if (win) wins++ }
        store.put(mapOf("k_puan" to xp.toFloat(), "k_mac" to matches.toFloat(), "k_galibiyet" to wins.toFloat(), "k_oldurme" to kills.toFloat(), "k_kafa" to heads.toFloat(),
            "k_yeni" to if (fresh) 1f else 0f, "k_gorev0" to done[0].toFloat(), "k_gorev1" to done[1].toFloat(), "k_gorev2" to done[2].toFloat()))
        return Gain(lines, total, from, xp, news)
    }

    /** Sıradaki ödül; hepsi açıldıysa null. */
    val next: Look? get() = (SKINS + KITS + MOVES).filter { it.level > level }.minByOrNull { it.level }
    /** Sırayla açılacak ödüller. */
    fun coming(n: Int) = (SKINS + KITS + MOVES).filter { it.level > level }.sortedBy { it.level }.take(n)

    companion object {
        const val MAX_LEVEL = 40
        private val DIFF = intArrayOf(-20, 0, 30)

        /** Bu seviyeden sonrakine geçmek için gereken puan. */
        fun need(level: Int) = 300 + 60 * (level - 1)
        /** Seviyenin başladığı toplam puan. */
        fun start(level: Int) = (level - 1) * 300 + 30 * (level - 1) * (level - 2)
        fun levelOf(xp: Int): Int { var l = 1; while (l < MAX_LEVEL && xp >= start(l + 1)) l++; return l }
        /** Seviye içindeki ilerleme 0..1. */
        fun part(xp: Int): Float { val l = levelOf(xp); return if (l >= MAX_LEVEL) 1f else (xp - start(l)) / need(l).toFloat() }

        private val RANK_AT = intArrayOf(1, 3, 6, 9, 12, 15, 18, 21, 25, 29, 34, 40)
        val RANKS = arrayOf("Er", "Onbaşı", "Çavuş", "Üstçavuş", "Astsubay", "Teğmen", "Üsteğmen", "Yüzbaşı", "Binbaşı", "Yarbay", "Albay", "General")
        fun rankOf(level: Int) = max(0, RANK_AT.indexOfLast { it <= level })

        val SKINS = listOf(Look(true, 0, "Fabrika", 1), Look(true, 1, "Orman", 2), Look(true, 2, "Çöl", 5), Look(true, 3, "Kar", 8), Look(true, 4, "Kızıl Kaplan", 12),
            Look(true, 5, "Dijital Gece", 16), Look(true, 6, "Karbon", 20), Look(true, 7, "Buz", 25), Look(true, 8, "Ejder", 31), Look(true, 9, "Nexus", 40))
        val KITS = listOf(Look(false, 0, "Lacivert", 1), Look(false, 1, "Orman", 3), Look(false, 2, "Çöl", 7), Look(false, 3, "Kar", 10), Look(false, 5, "Şehir", 14),
            Look(false, 4, "Gece", 22), Look(false, 6, "Altın Birlik", 35),
            Look(false, 7, "Sokak", 2), Look(false, 8, "Eşofman", 4), Look(false, 9, "Yaz Tatili", 6), Look(false, 10, "Deri Ceket", 9), Look(false, 11, "Oduncu", 12),
            Look(false, 12, "Takım Elbise", 17), Look(false, 13, "Kutup Montu", 20), Look(false, 14, "Altın Smokin", 28)).sortedBy { it.level }
        /** Sivil kıyafetlerin dosya adları (araclar/sivil_giysi.py): 7. kıyafetten başlar. */
        val CIVIL = arrayOf("sokak", "esofman", "yaz", "deri", "oduncu", "takim", "parka", "altin")
        const val FIRST_CIVIL = 7
        /** Hareketler (araclar/hareketler.py): h_0 .. h_9. */
        val MOVES = listOf(Look(false, 0, "El Salla", 1, true), Look(false, 1, "Alkış", 1, true), Look(false, 2, "Öpücük", 2, true), Look(false, 3, "Asker Selamı", 4, true), Look(false, 4, "Reverans", 6, true),
            Look(false, 5, "Şınav", 8, true), Look(false, 6, "Dans", 11, true), Look(false, 7, "Öne Takla", 15, true), Look(false, 8, "Ters Takla", 19, true), Look(false, 9, "Çift Çark", 26, true))

        private val EASY = listOf(
            Task("15 rakip vur", 15, 150) { t, _, _, _ -> t.kills },
            Task("Bir maç kazan", 1, 150) { _, _, w, _ -> if (w) 1 else 0 },
            Task("2 maçı sonuna kadar oyna", 2, 150) { _, f, _, _ -> if (f) 1 else 0 })
        private val SKILL = listOf(
            Task("5 rakibi kafadan vur", 5, 180) { t, _, _, _ -> t.heads },
            Task("Kartal ile 4 rakip vur", 4, 180) { t, _, _, _ -> t.sniper },
            Task("8 round kazan", 8, 180) { t, _, _, _ -> t.rounds },
            Task("Tabancayla 5 rakip vur", 5, 180) { t, _, _, _ -> t.pistol },
            Task("Pompalıyla 4 rakip vur", 4, 180) { t, _, _, _ -> t.shotgun })
        private val SPECIAL = listOf(
            Task("Bıçakla 1 rakip vur", 1, 220) { t, _, _, _ -> t.knife },
            Task("El bombasıyla 2 rakip vur", 2, 220) { t, _, _, _ -> t.nade },
            Task("Bomba kur ya da imha et", 1, 220) { t, _, _, _ -> t.bombs },
            Task("Paraşüt türünde ilk 3'e gir", 1, 220) { _, f, _, p -> if (f && p in 1..3) 1 else 0 })

        /** Her günün üç görevi: biri kolay, biri beceri, biri özel. Takvim ilerledikçe her gün değişir. */
        fun pick(day: Int) = listOf(EASY[Math.floorMod(day, 3)], SKILL[Math.floorMod(day * 2, 5)], SPECIAL[Math.floorMod(day * 3 + 1, 4)])

        /** Telefonun saatine göre günün sıra numarası: gece yarısı değişir. */
        fun dayOf(ms: Long): Int = Math.floorDiv(ms + java.util.TimeZone.getDefault().getOffset(ms), 86_400_000L).toInt()
    }
}
