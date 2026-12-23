package com.kafecatisma.app

/**
 * 3B görüntünün çözünürlüğü. Ekranın kendi çözünürlüğüyle başlar; oyun yavaşlarsa bir kademe iner,
 * rahatlayınca geri çıkar. Düşürmek hızlandırmıyorsa (iş ekran kartında değilse) boşuna bulanık kalmaz.
 */
class Netlik(screen: Int, saved: Int = 0) {
    private val full = minOf(screen, 1920)
    val steps = intArrayOf(full, full * 85 / 100, full * 72 / 100, full * 60 / 100)
    var level = saved.coerceIn(0, steps.size - 1)
        private set
    val width get() = steps[level]

    private var wait = 1
    private var slow = 0
    private var good = 0
    private var before = 0f
    private var from = -1
    private var sum = 0f
    private var n = 0
    private var rose = false
    private var fails = 0
    private var useless = 0
    private var again = 15

    /** İki saniyelik ölçüm; çözünürlük değiştiyse true. */
    fun measure(fps: Float): Boolean {
        if (wait > 0) { wait--; return false }
        if (useless > 0) useless--
        if (from >= 0) {
            // Az önce düşürüldü: işe yaradı mı?
            sum += fps
            if (++n < 2) return false
            val old = from
            from = -1
            if (sum / n < before + 3f) { useless = again; again *= 2; return go(old) }
            return false
        }
        if (fps < 48f) {
            good = 0
            slow++
            if (useless > 0 || level == steps.size - 1 || slow < 2) return false
            if (rose) { fails++; rose = false }
            before = fps
            from = level
            sum = 0f
            n = 0
            return go(level + if (fps < 30f) 2 else 1)
        }
        slow = 0
        if (fps < 56f) { good = 0; return false }
        if (++good < 10) return false
        good = 0
        rose = false
        if (level == 0 || fails >= 2) return false
        rose = true
        return go(level - 1)
    }

    private fun go(to: Int): Boolean {
        val t = to.coerceIn(0, steps.size - 1)
        slow = 0
        good = 0
        wait = 1
        if (t == level) return false
        level = t
        return true
    }
}
