package vn.banphim.nhe

import java.text.Normalizer

class Telex {
    private val letters = StringBuilder()
    private var tone = 0
    private var shortW = false
    private val vowels = "aăâeêioôơuưy"
    private val accented = arrayOf("aáàảãạ", "ăắằẳẵặ", "âấầẩẫậ", "eéèẻẽẹ", "êếềểễệ", "iíìỉĩị", "oóòỏõọ", "ôốồổỗộ", "ơớờởỡợ", "uúùủũụ", "ưứừửữự", "yýỳỷỹỵ")
    val text: String get() {
        val out = letters.toString().toCharArray()
        val index = toneIndex()
        if (tone > 0 && index >= 0) {
            val c = out[index]; val v = vowels.indexOf(c.lowercaseChar())
            val a = accented[v][tone]
            out[index] = if (c.isUpperCase()) a.uppercaseChar() else a
        }
        return Normalizer.normalize(String(out), Normalizer.Form.NFC)
    }
    fun clear() { letters.setLength(0); tone = 0; shortW = false }
    fun backspace(): String {
        shortW = false
        if (letters.isNotEmpty()) letters.deleteCharAt(letters.lastIndex)
        if (toneIndex() < 0) tone = 0
        return text
    }
    fun feed(c: Char): String {
        val k = c.lowercaseChar()
        if (shortW && k == 'w') {
            shortW = false; replace(letters.lastIndex, 'w'); return text
        }
        shortW = false
        val t = "sfrxj".indexOf(k) + 1
        if (t > 0 && toneIndex() >= 0) {
            if (tone == t) { tone = 0; letters.append(c) } else tone = t
            return text
        }
        if (k == 'z' && tone != 0) { tone = 0; return text }
        if (k == 'd' && letters.isNotEmpty()) {
            val i = letters.indexOfFirst { it.lowercaseChar() in "dđ" }
            val prev = if (i >= 0) letters[i].lowercaseChar() else ' '
            if (prev == 'd') { replace(i, 'đ'); return text }
            if (prev == 'đ') { replace(i, 'd'); letters.append(c); return text }
        }
        if (k in "aeow") {
            val indices = letters.indices.filter {
                letters[it].lowercaseChar() in vowels && !(it == 1 && letters[0].lowercaseChar() == 'q' && letters[it].lowercaseChar() == 'u')
            }
            if (k == 'w') {
                val ua = indices.zipWithNext().lastOrNull { (u, a) ->
                    a == u + 1 && letters[u].lowercaseChar() in "uư" && letters[a].lowercaseChar() == 'a'
                }
                if (ua != null) {
                    val (u, _) = ua
                    val escaped = letters[u].lowercaseChar() == 'ư'
                    replace(u, if (escaped) 'u' else 'ư')
                    if (escaped) letters.append(c)
                    return text
                }
                val uo = indices.zipWithNext().lastOrNull { (u, o) ->
                    o == u + 1 && letters[u].lowercaseChar() in "uư" && letters[o].lowercaseChar() in "oơ"
                }
                if (uo != null) {
                    val (u, o) = uo
                    val escaped = letters[u].lowercaseChar() == 'ư' && letters[o].lowercaseChar() == 'ơ'
                    replace(u, if (escaped) 'u' else 'ư'); replace(o, if (escaped) 'o' else 'ơ')
                    if (escaped) letters.append(c)
                    return text
                }
            }
            val i = indices.lastOrNull { if (k == 'w') letters[it].lowercaseChar() in "aăoơuư" else letters[it].lowercaseChar() in when (k) { 'a' -> "aâ"; 'e' -> "eê"; else -> "oô" } }
            if (i != null) {
                val old = letters[i].lowercaseChar()
                val from = if (k == 'w') "aou" else k.toString()
                val to = if (k == 'w') "ăơư" else when (k) { 'a' -> "â"; 'e' -> "ê"; else -> "ô" }
                val f = from.indexOf(old); val reverse = to.indexOf(old)
                if (f >= 0) { replace(i, to[f]); return text }
                if (reverse >= 0) { replace(i, from[reverse]); letters.append(c); return text }
            }
        }
        if (k == 'w') {
            letters.append(if (c.isUpperCase()) 'Ư' else 'ư')
            shortW = true
        } else letters.append(c)
        return text
    }
    private fun replace(i: Int, c: Char) { letters.setCharAt(i, if (letters[i].isUpperCase()) c.uppercaseChar() else c) }
    private fun toneIndex(): Int {
        val s = letters.toString().lowercase()
        val all = s.indices.filter { s[it] in vowels }.toMutableList()
        if (all.size > 1 && s.startsWith("qu")) all.remove(1)
        if (all.size > 1 && s.startsWith("gi")) all.remove(1)
        if (all.isEmpty()) return -1
        all.lastOrNull { s[it] in "êơ" }?.let { return it }
        if (all.size >= 3) return all[all.size - 2]
        if (all.size == 2 && (all.last() < s.lastIndex || s.endsWith("oa") || s.endsWith("uy"))) return all.last()
        return all.first()
    }
}
