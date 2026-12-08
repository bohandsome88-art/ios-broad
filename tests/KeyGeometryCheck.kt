package vn.banphim.nhe

import kotlin.math.abs
import kotlin.math.roundToInt

fun main() {
    var checks = 0
    for (density in listOf(1f, 2f, 2.75f, 3f)) {
        for (widthDp in listOf(320, 360, 390, 412, 740)) {
            val slot = (widthDp * density / 10f).roundToInt()
            val face = slot - 6f * density
            check(abs(keyHeightPx(slot, density, 100) - face * 1.05f) <= .5f) {
                "Letter face must be 5% taller at 100%: slot=$slot density=$density"
            }
            check(abs(keyHeightPx(slot, density, 85) - face * .85f * 1.05f) <= .5f)
            check(abs(keyHeightPx(slot, density, 125) - face * 1.25f * 1.05f) <= .5f)
            check(keyHeightPx(slot, density, -1) == keyHeightPx(slot, density, 85))
            check(keyHeightPx(slot, density, 999) == keyHeightPx(slot, density, 125))
            checks += 5
        }
    }
    check(keyHeightPx(0, 3f, 100) >= 1); checks++
    println("Key geometry: $checks checks passed")
}
