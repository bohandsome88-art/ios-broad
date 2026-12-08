package vn.banphim.nhe

import android.content.Context
import android.inputmethodservice.InputMethodService
import android.inputmethodservice.Keyboard
import android.inputmethodservice.KeyboardView.OnKeyboardActionListener
import android.os.SystemClock
import android.text.InputType
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager

@Suppress("DEPRECATION")
class KeyboardService : InputMethodService(), OnKeyboardActionListener {
    private var keys: KeyboardView? = null
    private val telex = Telex()
    private var vietnamese = true
    private var literal = false
    private var inputType = 1
    private var options = 0
    private var symbols = 0
    private var numeric = false
    private var shifted = false
    private var caps = false
    private var lastShift = 0L
    private var lastSpace = 0L
    private val prefs get() = getSharedPreferences("keyboard", Context.MODE_PRIVATE)

    override fun onCreateInputView(): View {
        keys = layoutInflater.inflate(R.layout.keyboard, null) as KeyboardView
        keys!!.setOnKeyboardActionListener(this)
        keys!!.onAccessibleKey = { code -> onPress(code); onKey(code, null); onRelease(code) }
        keys!!.onCursor = { count ->
            finishWord(); lastSpace=0
            repeat(kotlin.math.abs(count).coerceAtMost(30)) {
                sendDownUpKeyEvents(if (count < 0) KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_RIGHT)
            }
        }
        keys!!.onGlobeHold = { finishWord(); (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker() }
        loadLayout()
        return keys!!
    }
    override fun onEvaluateFullscreenMode() = false
    override fun onStartInput(attribute: EditorInfo, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        telex.clear(); lastSpace=0; caps=false; symbols=0
        vietnamese=prefs.getBoolean("vi",true)
        inputType=attribute.inputType; options=attribute.imeOptions
        literal=EditorRules.password(inputType) || inputType and 15 != InputType.TYPE_CLASS_TEXT
        numeric=EditorRules.numeric(inputType)
        shifted=!literal && inputType and InputType.TYPE_TEXT_FLAG_CAP_SENTENCES != 0
        loadLayout()
    }
    override fun onStartInputView(info: EditorInfo, restarting: Boolean) {
        super.onStartInputView(info,restarting); loadLayout()
    }
    private fun loadLayout() {
        val view=keys ?: return
        val layout=when {
            numeric && inputType and 15 == 3 -> R.xml.phone
            numeric -> R.xml.numbers
            symbols==1 -> R.xml.symbols
            symbols==2 -> R.xml.extra
            else -> R.xml.letters
        }
        val keyboard = object : Keyboard(this, layout) {
            // ponytail: scan ~50 keys; spatial grid only if layouts grow substantially.
            override fun getNearestKeys(x: Int, y: Int): IntArray = keys.indices.toList().toIntArray()
            override fun getHeight(): Int = keys.maxOfOrNull { it.y + it.height } ?: super.getHeight()
        }
        for (key in keyboard.keys) {
            when(key.codes[0]) {
                32 -> {
                    key.label = if (vietnamese) "dấu cách · VI" else "space · EN"
                }
                -101 -> key.label = "Đổi VI/EN"
                -103 -> key.label = "⌄"
                10 -> key.label = when(EditorRules.action(options,inputType)) {
                    EditorInfo.IME_ACTION_GO -> "Đi"
                    EditorInfo.IME_ACTION_SEARCH -> "Tìm"
                    EditorInfo.IME_ACTION_SEND -> "Gửi"
                    EditorInfo.IME_ACTION_NEXT -> "Tiếp"
                    EditorInfo.IME_ACTION_DONE -> "Xong"
                    EditorInfo.IME_ACTION_PREVIOUS -> "Trước"
                    else -> if(vietnamese) "Nhập" else "return"
                }
            }
        }
        view.keyboard=keyboard
        view.resizeKeys(prefs.getInt("height",100), !numeric)
        view.characterPreviewEnabled=!literal && !numeric
        view.isPreviewEnabled=false
        view.isShifted=shifted; view.capsLocked=caps
        view.invalidateAllKeys()
    }
    private fun finishWord() {
        currentInputConnection?.finishComposingText()
        telex.clear()
    }
    override fun onUpdateSelection(oldSelStart:Int, oldSelEnd:Int, newSelStart:Int, newSelEnd:Int, candidatesStart:Int, candidatesEnd:Int) {
        super.onUpdateSelection(oldSelStart,oldSelEnd,newSelStart,newSelEnd,candidatesStart,candidatesEnd)
        if(telex.text.isNotEmpty() && (newSelStart != candidatesEnd || newSelEnd != candidatesEnd)) finishWord()
        if(newSelStart != newSelEnd) lastSpace=0
    }
    override fun onFinishInput() { telex.clear(); lastSpace=0; keys?.closing(); super.onFinishInput() }
    override fun onFinishInputView(finishingInput: Boolean) { finishWord(); lastSpace=0; keys?.closing(); super.onFinishInputView(finishingInput) }
    override fun onDestroy() { keys?.closing(); keys=null; super.onDestroy() }
    override fun onPress(primaryCode:Int) {
        if(prefs.getBoolean("haptic",false)) keys?.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
    }
    override fun onRelease(primaryCode:Int) {}
    override fun onKey(primaryCode:Int, keyCodes:IntArray?) {
        val ic=currentInputConnection ?: return
        if(primaryCode != 32) lastSpace=0
        when(primaryCode) {
            -1 -> {
                val now=SystemClock.uptimeMillis()
                caps = !caps && shifted && now-lastShift < 350
                shifted = caps || !shifted
                lastShift=now; keys?.isShifted=shifted; keys?.capsLocked=caps; keys?.invalidateAllKeys()
            }
            -2 -> { finishWord(); numeric=false; symbols=if(symbols==0) 1 else 0; loadLayout() }
            -102 -> { finishWord(); symbols=if(symbols==1) 2 else 1; loadLayout() }
            -101 -> { finishWord(); vietnamese=!vietnamese; prefs.edit().putBoolean("vi",vietnamese).apply(); loadLayout() }
            -103 -> { finishWord(); requestHideSelf(0) }
            -5 -> {
                if(!ic.getSelectedText(0).isNullOrEmpty()) { finishWord(); ic.commitText("",1) }
                else if(telex.text.isNotEmpty()) {
                    val next=telex.backspace()
                    ic.setComposingText(next,1)
                    if(next.isEmpty()) ic.finishComposingText()
                } else {
                    val before=ic.getTextBeforeCursor(2,0)?.toString()
                    if(before == null) sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
                    else { val n=EditorRules.deleteUnits(before); if(n>0) ic.deleteSurroundingText(n,0) }
                }
            }
            10 -> {
                finishWord()
                val action=EditorRules.action(options,inputType)
                if(action==0 || !ic.performEditorAction(action)) ic.commitText("\n",1)
                updateAutoShift()
            }
            32 -> {
                finishWord()
                val now=SystemClock.uptimeMillis()
                val before=if(!literal) ic.getTextBeforeCursor(3,0)?.toString().orEmpty() else ""
                if(lastSpace>0 && now-lastSpace<450 && before.length>=2 && before.last()==' ' && before[before.lastIndex-1].isLetterOrDigit()) {
                    ic.deleteSurroundingText(1,0); ic.commitText(". ",1); lastSpace=0; updateAutoShift()
                } else { ic.commitText(" ",1); lastSpace=now }
            }
            else -> if(primaryCode>0) {
                val ch=primaryCode.toChar().let { if(shifted && symbols==0) it.uppercaseChar() else it }
                if(vietnamese && !literal && ch.isLetter()) {
                    if(telex.text.length >= 64) finishWord()
                    val text=telex.feed(ch)
                    if(!ic.setComposingText(text,1)) { ic.commitText(text,1); telex.clear() }
                } else { finishWord(); ic.commitText(ch.toString(),1) }
                if(!caps && shifted) { shifted=false; keys?.isShifted=false; keys?.invalidateAllKeys() }
            }
        }
    }
    private fun updateAutoShift() {
        if(!caps && !literal && inputType and InputType.TYPE_TEXT_FLAG_CAP_SENTENCES != 0) {
            shifted=true; keys?.isShifted=true; keys?.invalidateAllKeys()
        }
    }
    override fun onText(text:CharSequence?) { finishWord(); if(text!=null) currentInputConnection?.commitText(text,1) }
    override fun swipeLeft() {}
    override fun swipeRight() {}
    override fun swipeDown() {}
    override fun swipeUp() {}
}
