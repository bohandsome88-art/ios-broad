package vn.banphim.nhe

import java.text.Normalizer

class Telex {
    private val letters = StringBuilder()
    private val raw = StringBuilder()
    private var literal = false
    private var escaped = false
    private var tone = 0
    private var shortW = false
    private val vowels = "aăâeêioôơuưy"
    private val initials = "b c ch d đ g gh h k kh l m n ng ngh nh p ph q r s t th tr v x".split(' ')
    // Structural check only: allow unfinished vowels and delayed Telex modifiers.
    private val syllable = Regex("(?:${initials.joinToString("|")})?[$vowels]{1,3}(?:c|ch|m|n|ng|nh|p|t)?")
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
    fun clear() { letters.setLength(0); raw.setLength(0); tone = 0; shortW = false; literal = false }
    fun backspace(): String {
        shortW = false
        if (letters.isNotEmpty()) letters.deleteCharAt(letters.lastIndex)
        if (toneIndex() < 0) tone = 0
        // Deletion edits visible letters; future restoration starts from that edited text.
        raw.setLength(0); raw.append(text)
        if (literal && possibleSyllable()) literal = false
        if (letters.isEmpty()) clear()
        return text
    }
    fun feed(c: Char): String {
        raw.append(c)
        if (literal) { letters.append(c); return text }
        escaped = false
        convert(c)
        if (raw.length >= 64 || (!escaped && !possibleSyllable())) {
            letters.setLength(0); letters.append(raw)
            tone = 0; shortW = false; literal = true
        }
        return text
    }
    private fun convert(c: Char): String {
        val k = c.lowercaseChar()
        if (shortW && k == 'w') {
            shortW = false; escaped = true; replace(letters.lastIndex, 'w'); return text
        }
        shortW = false
        val t = "sfrxj".indexOf(k) + 1
        if (t > 0 && toneIndex() >= 0) {
            if (tone == t) { tone = 0; escape(c) } else tone = t
            return text
        }
        if (k == 'z' && tone != 0) { tone = 0; return text }
        if (k == 'd' && letters.isNotEmpty()) {
            val i = letters.indexOfFirst { it.lowercaseChar() in "dđ" }
            val prev = if (i >= 0) letters[i].lowercaseChar() else ' '
            if (prev == 'd') { replace(i, 'đ'); return text }
            if (prev == 'đ') { replace(i, 'd'); escape(c); return text }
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
                    if (escaped) escape(c)
                    return text
                }
                val uo = indices.zipWithNext().lastOrNull { (u, o) ->
                    o == u + 1 && letters[u].lowercaseChar() in "uư" && letters[o].lowercaseChar() in "oơ"
                }
                if (uo != null) {
                    val (u, o) = uo
                    val escaped = letters[u].lowercaseChar() == 'ư' && letters[o].lowercaseChar() == 'ơ'
                    replace(u, if (escaped) 'u' else 'ư'); replace(o, if (escaped) 'o' else 'ơ')
                    if (escaped) escape(c)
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
                if (reverse >= 0) { replace(i, from[reverse]); escape(c); return text }
            }
        }
        if (k == 'w') {
            letters.append(if (c.isUpperCase()) 'Ư' else 'ư')
            shortW = true
        } else letters.append(c)
        return text
    }
    private fun possibleSyllable(): Boolean {
        val s = letters.toString().lowercase()
        return s.isEmpty() || s in initials || syllable.matches(s)
    }
    private fun escape(c: Char) { letters.append(c); escaped = true }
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
