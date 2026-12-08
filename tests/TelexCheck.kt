package vn.banphim.nhe

fun main() {
    checkEditorRules()
    val cases = linkedMapOf(
        "tieengs" to "tiếng", "Vieetj" to "Việt", "dduwowngf" to "đường",
        "quyeenf" to "quyền", "gif" to "gì", "tieengsz" to "tiêng",
        "hoaf" to "hoà", "hoangf" to "hoàng", "thuyr" to "thuỷ",
        "nghieengx" to "nghiễng", "muoons" to "muốn", "duwowis" to "dưới",
        "aws" to "ắ", "aas" to "ấ", "oos" to "ố", "uwj" to "ự",
        "ass" to "as", "aaa" to "aa", "ddd" to "dd", "DD" to "Đ",
        "TOOIS" to "TỐI", "asf" to "à", "ddawngj" to "đặng",
        "nguyeenx" to "nguyễn", "khuyur" to "khuỷu", "gias" to "giá",
        "giufs" to "giú", "uows" to "ướ", "uown" to "ươn",
        "w" to "ư", "W" to "Ư", "ww" to "w", "WW" to "W",
        "ws" to "ứ", "wf" to "ừ", "wr" to "ử", "wx" to "ữ", "wj" to "ự",
        "duongwf" to "dường", "duongwfd" to "đường", "cuoiwf" to "cười",
        "quow" to "quơ", "quows" to "quớ", "daua" to "dâu",
        "thuwowng" to "thương", "tuowng" to "tương", "uoww" to "uow",
        "thuaw" to "thưa", "muaw" to "mưa", "quaw" to "quă", "uaww" to "uaw",
        "Tuaans" to "Tuấn", "Thuowng" to "Thương", "Duowng" to "Dương",
        "moij" to "mọi", "neeus" to "nếu", "lieeuf" to "liều", "khoef" to "khòe",
        "hoas" to "hoá", "thuyf" to "thuỳ", "HOAJ" to "HOẠ",
        "chuaws" to "chứa", "chuwas" to "chứa", "chuawf" to "chừa",
        "chuasw" to "chứa", "CHUAWS" to "CHỨA", "THUAWW" to "THUAW",
        "hoar" to "hoả", "hoax" to "hoã", "hoaj" to "hoạ",
        "thuys" to "thuý", "thuyx" to "thuỹ", "thuyj" to "thuỵ"
    )
    for ((input, expected) in cases) {
        val t = Telex(); input.forEach { t.feed(it) }
        check(t.text == expected) { "$input: expected $expected, got ${t.text}" }
    }
    val vowelCases = linkedMapOf(
        "a" to "aáàảãạ", "aw" to "ăắằẳẵặ", "aa" to "âấầẩẫậ",
        "e" to "eéèẻẽẹ", "ee" to "êếềểễệ", "i" to "iíìỉĩị",
        "o" to "oóòỏõọ", "oo" to "ôốồổỗộ", "ow" to "ơớờởỡợ",
        "u" to "uúùủũụ", "uw" to "ưứừửữự", "y" to "yýỳỷỹỵ"
    )
    var vowelChecks = 0
    for ((input, expected) in vowelCases) for ((toneIndex, suffix) in listOf("", "s", "f", "r", "x", "j").withIndex()) {
        for (upper in listOf(false, true)) {
            val typed = (input + suffix).let { if (upper) it.uppercase() else it }
            val want = expected[toneIndex].let { if (upper) it.uppercaseChar() else it }.toString()
            val engine = Telex(); typed.forEach { engine.feed(it) }
            check(engine.text == want) { "$typed: expected $want, got ${engine.text}" }
            vowelChecks++
        }
    }
    val t = Telex(); "tieengs".forEach { t.feed(it) }
    check(t.backspace() == "tiến")
    t.clear(); check(t.text.isEmpty())
    "aw".forEach { t.feed(it) }; check(t.backspace().isEmpty())
    println("Telex: ${cases.size + vowelChecks + 3} checks passed")
}
