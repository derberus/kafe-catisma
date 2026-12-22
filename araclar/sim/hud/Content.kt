package android.content

class SharedPreferences {
    val m = HashMap<String, Float>()
    fun getFloat(k: String, d: Float) = m[k] ?: d
    fun edit() = this
    fun putFloat(k: String, v: Float): SharedPreferences { m[k] = v; return this }
    fun remove(k: String): SharedPreferences { m.remove(k); return this }
    fun apply() {}
}
class Context {
    private val p = SharedPreferences()
    fun getSharedPreferences(n: String, mode: Int) = p
    companion object { const val MODE_PRIVATE = 0 }
}
