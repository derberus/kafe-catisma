package com.kafecatisma.app

/** Sırada bekleyen ses. */
class SoundCmd(val id: Int, val vol: Float, val prio: Int, val rate: Float, val voice: Boolean, val at: Long, /** -1 sol, 1 sağ kulak. */ val pan: Float = 0f)

/**
 * Çalınacak seslerin sırası. Taramada saniyede onlarca ses istenir; telefon hepsini aynı anda açamaz.
 * Önce önemli olan çalınır (oyuncunun kendi atışı kovandan ve yankıdan önce), bekleyip bayatlayan ses
 * geç çalınmak yerine atılır, çok ses açıkken süs sesleri hiç açılmaz.
 * Öncelik: 0 kovan ve adım, 1 yankı ve başkasının mekanik sesi, 2 isabet, 3 bot atışı ve kendi mekanik sesin, 4 kendi atışın ve patlama, 5-6 konuşma.
 */
class SoundQueue {
    private val list = ArrayList<SoundCmd>()
    /** Açık seslerin tahminî bitişleri (ms). */
    private val ends = ArrayList<Long>()

    fun offer(c: SoundCmd) {
        if (list.size >= 40) {
            var w = 0
            for (i in list.indices) if (list[i].prio < list[w].prio) w = i
            if (list[w].prio >= c.prio) return
            list.removeAt(w)
        }
        list.add(c)
    }

    fun take(now: Long): SoundCmd? {
        var i = ends.size
        while (--i >= 0) if (ends[i] <= now) ends.removeAt(i)
        var best: SoundCmd? = null
        i = list.size
        while (--i >= 0) {
            val c = list[i]
            if (now - c.at > maxAge(c.prio) || ends.size >= room(c.prio)) { list.removeAt(i); continue }
            // Eşit öncelikte eski olan önce (sondan başa taranıyor)
            if (best == null || c.prio >= best.prio) best = c
        }
        if (best != null) { list.remove(best); ends.add(now + LEN) }
        return best
    }

    private fun maxAge(p: Int) = if (p >= 5) 1200L else if (p == 4) 200L else 100L
    private fun room(p: Int) = when (p) { 0 -> 8; 1 -> 11; 2 -> 14; 3 -> 17; else -> 1000 }

    companion object {
        /** Bir sesin duyulur uzunluğu (ms, ortalama). */
        const val LEN = 450L
        const val STREAMS = 22
    }
}
