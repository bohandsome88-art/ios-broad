package vn.banphim.nhe

object EditorRules {
    fun password(type: Int): Boolean {
        val cls = type and 15; val variation = type and 0xff0
        return (cls == 1 && variation in listOf(0x80, 0x90, 0xe0)) || (cls == 2 && variation == 0x10)
    }
    fun numeric(type: Int): Boolean = type and 15 in 2..3
    fun deleteUnits(before: String): Int = if (before.isEmpty()) 0 else Character.charCount(Character.codePointBefore(before, before.length))
    fun action(options: Int, type: Int): Int {
        val a = options and 255
        return if (options and 0x40000000 != 0 || a !in 2..7) 0 else a
    }
}
