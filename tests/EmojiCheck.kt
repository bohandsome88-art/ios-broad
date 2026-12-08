package vn.banphim.nhe

fun main() {
    var checks = 0
    fun verify(value: Boolean, message: String) { check(value) { message }; checks++ }
    val categories = EmojiCatalog.categories
    verify(categories.size == 9, "Nine emoji categories")
    verify(categories.map { it.title }.toSet().size == 9, "Distinct category titles")
    val all = categories.flatMap { it.items }
    verify(all.toSet().size >= 350, "At least 350 distinct emoji")
    for (category in categories) {
        verify(category.icon.isNotBlank() && category.title.isNotBlank(), "Category label")
        verify(category.items.size >= 20, "Category too small: ${category.title}")
        verify(category.items.size == category.items.toSet().size, "Duplicate in ${category.title}")
        for (emoji in category.items + category.icon) {
            verify(emoji.isNotEmpty() && emoji.none { it.isWhitespace() }, "Empty or split emoji")
            var index = 0
            while (index < emoji.length) {
                val char = emoji[index]
                if (Character.isHighSurrogate(char)) {
                    verify(index + 1 < emoji.length && Character.isLowSurrogate(emoji[index + 1]), "Unpaired high surrogate")
                    index += 2
                } else {
                    verify(!Character.isLowSurrogate(char), "Unpaired low surrogate")
                    index++
                }
            }
        }
    }
    for (emoji in listOf(
        "😀", "👍🏻", "👍🏼", "👍🏽", "👍🏾", "👍🏿", "👋🏻", "👋🏼", "👋🏽", "👋🏾", "👋🏿",
        "👏🏻", "👏🏼", "👏🏽", "👏🏾", "👏🏿", "🙏🏻", "🙏🏼", "🙏🏽", "🙏🏾", "🙏🏿",
        "👨‍👩‍👧‍👦", "👩‍👩‍👦", "👨‍👨‍👧", "👩‍❤️‍👨", "👨‍❤️‍💋‍👨",
        "🇻🇳", "🇺🇸", "🇯🇵", "❤️", "🏳️‍🌈"
    )) {
        verify(emoji in all, "Missing complete sequence: $emoji")
    }
    verify("🛟" !in all && "🛼" !in all && "🧋" !in all && "🧌" !in all, "Emoji newer than Android 10-era set")
    val inputCases = listOf(
        1 to true, 0x21 to true, 0x41 to true, 0x20001 to true,
        0x80001 to true, 0x80021 to true,
        0x81 to false, 0x91 to false, 0xe1 to false, 0x80081 to false,
        2 to false, 0x1002 to false, 0x2002 to false, 0x12 to false,
        3 to false, 0x1003 to false, 0 to false, 4 to false
    )
    for ((inputType, expected) in inputCases) {
        verify(EmojiCatalog.allowed(inputType) == expected, "Emoji visibility for inputType=$inputType")
    }
    println("Emoji: $checks checks passed; ${categories.size} categories; ${all.size} entries; ${all.toSet().size} distinct")
    println(categories.joinToString { "${it.title}=${it.items.size}" })
}
