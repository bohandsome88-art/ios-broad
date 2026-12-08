package vn.banphim.nhe

fun main() {
    check(!previewForKey(32, true)) { "Space must not open a feedback popup" }
    check(!previewForKey(32, false)) { "Password/numeric space preview must stay disabled" }
    for (code in listOf(10, -1, -5, -101, -103, -2, -102, 0)) check(!previewForKey(code, true))
    for (code in listOf(97, 65, 49, 46)) {
        check(previewForKey(code, true))
        check(!previewForKey(code, false)) { "Password/numeric preview must stay disabled" }
    }
    // Finger moving letter -> space -> letter hides then restores feedback.
    check(listOf(97, 32, 98).map { previewForKey(it, true) } == listOf(true, false, true))
    println("Key feedback: 19 checks passed")
}
