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
        "thuys" to "thuý", "thuyx" to "thuỹ", "thuyj" to "thuỵ",
        "anhday" to "anhday", "ANHDAY" to "ANHDAY", "anhdang" to "anhdang",
        "emyeuanh" to "emyeuanh", "facebook" to "facebook", "google" to "google",
        "coffee" to "coffee", "password" to "password", "keyboard" to "keyboard",
        "vietej" to "việt", "dduowcj" to "được", "nguowif" to "người",
        "tiengse" to "tiếng", "dduowngf" to "đường"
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
    var editingChecks = 0
    for (input in listOf("anhday", "ANHDAY", "facebook", "google")) {
        t.clear(); input.forEach { t.feed(it) }
        check(t.backspace() == input.dropLast(1))
        check(t.feed(input.last()) == input)
        repeat(input.length) { t.backspace() }
        check(t.text.isEmpty())
        "aas".forEach { t.feed(it) }; check(t.text == "ấ")
        t.clear(); "tieengs".forEach { t.feed(it) }; check(t.text == "tiếng")
        editingChecks += 5
    }
    for ((input, deletes) in listOf("anht" to 1, "anhday" to 3)) {
        t.clear(); input.forEach { t.feed(it) }; repeat(deletes) { t.backspace() }
        check(t.feed('s') == "ánh") { "Telex must resume after deleting invalid suffix: $input" }
        editingChecks++
    }
    t.clear(); "tieengs".forEach { t.feed(it) }
    check(t.backspace() == "tiến")
    check(t.feed('d') == "tiếnd") // Do not resurrect deleted g or its raw modifier keys.
    t.clear()
    val repeatedModifiers = "a" + "sf".repeat(32)
    repeatedModifiers.forEach { t.feed(it) }
    check(t.text == repeatedModifiers)
    println("Telex: ${cases.size + vowelChecks + editingChecks + 6} checks passed")
}
