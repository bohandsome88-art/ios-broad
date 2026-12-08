package vn.banphim.nhe

fun checkEditorRules() {
    check(EditorRules.password(0x81))
    check(EditorRules.password(0xe1))
    check(EditorRules.password(0x91))
    check(EditorRules.password(0x12))
    check(!EditorRules.password(1))
    check(!EditorRules.password(2))
    check(EditorRules.numeric(2)); check(EditorRules.numeric(3)); check(!EditorRules.numeric(1))
    check(EditorRules.deleteUnits("😀") == 2)
    check(EditorRules.deleteUnits("a") == 1)
    check(EditorRules.deleteUnits("") == 0)
    check(EditorRules.action(6, 1) == 6)
    check(EditorRules.action(0x40000006, 1) == 0)
    check(EditorRules.action(1, 0x20001) == 0)
    println("Editor rules: 15 checks passed")
}
