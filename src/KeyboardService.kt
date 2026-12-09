package vn.banphim.nhe

import android.content.Context
import android.graphics.drawable.ColorDrawable
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.TextView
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
    private var emojiPanel: EmojiPanel? = null
    private var keyboardMenu: PopupWindow? = null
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
        keys!!.onGlobeHold = { showKeyboardMenu() }
        emojiPanel = EmojiPanel(this, { text -> onPress(0); onText(text) }, { code ->
            onPress(code)
            if (code == -104) { symbols=0; showLetters(); loadLayout() } else onKey(code, null)
        }, { showKeyboardMenu() }).apply { visibility = View.GONE }
        loadLayout()
        // The invisible letter view keeps its measured height while emoji is open.
        return object : FrameLayout(this) {
            override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
                val keyboardView = keys!!
                measureChild(keyboardView, widthMeasureSpec, heightMeasureSpec)
                super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(keyboardView.measuredHeight, MeasureSpec.EXACTLY))
            }
        }.apply {
            addView(keys, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT))
            addView(emojiPanel, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        }
    }
    private fun showLetters() {
        emojiPanel?.visibility = View.GONE
        keys?.visibility = View.VISIBLE
        lastSpace = 0
    }
    private fun showEmoji() {
        if (!EmojiCatalog.allowed(inputType)) return
        finishWord(); lastSpace = 0
        keyboardMenu?.dismiss()
        keys?.closing()
        keys?.visibility = View.INVISIBLE
        emojiPanel?.visibility = View.VISIBLE
    }
    private fun selectLanguage(vi: Boolean) {
        finishWord(); lastSpace = 0
        keyboardMenu?.dismiss()
        vietnamese = vi
        prefs.edit().putBoolean("vi", vi).apply()
        symbols = 0
        showLetters(); loadLayout()
    }
    private fun showKeyboardMenu() {
        val anchor = keys ?: return
        if (!anchor.isAttachedToWindow) return
        finishWord(); lastSpace = 0; anchor.closing()
        keyboardMenu?.dismiss()
        val dp = resources.displayMetrics.density
        val items = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(getColor(R.color.key))
            setPadding((8 * dp).toInt(), (4 * dp).toInt(), (8 * dp).toInt(), (4 * dp).toInt())
        }
        val popup = PopupWindow(items, (280 * dp).toInt().coerceAtMost(resources.displayMetrics.widthPixels), LinearLayout.LayoutParams.WRAP_CONTENT, true)
        fun item(label: String, action: () -> Unit) {
            items.addView(TextView(this).apply {
                text = label; textSize = 17f
                setTextColor(getColor(R.color.text))
                gravity = Gravity.CENTER_VERTICAL
                setPadding((12 * dp).toInt(), 0, (12 * dp).toInt(), 0)
                setBackgroundResource(android.R.drawable.list_selector_background)
                isFocusable = true
                setOnClickListener { popup.dismiss(); action() }
            }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, (52 * dp).toInt()))
        }
        item("🇻🇳  Tiếng Việt${if (vietnamese) "  ✓" else ""}") { selectLanguage(true) }
        item("🌐  English${if (!vietnamese) "  ✓" else ""}") { selectLanguage(false) }
        if (EmojiCatalog.allowed(inputType)) item("☺  Emoji") { showEmoji() }
        item("⌨  Bàn phím khác…") { (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker() }
        popup.setBackgroundDrawable(ColorDrawable(getColor(R.color.key)))
        popup.isOutsideTouchable = true
        popup.elevation = 12 * dp
        popup.inputMethodMode = PopupWindow.INPUT_METHOD_NOT_NEEDED
        keyboardMenu = popup
        popup.showAtLocation(anchor, Gravity.BOTTOM or Gravity.START, (8 * dp).toInt(), (8 * dp).toInt())
    }
    override fun onEvaluateFullscreenMode() = false
    override fun onStartInput(attribute: EditorInfo, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        keyboardMenu?.dismiss(); showLetters()
        telex.clear(); lastSpace=0; caps=false; symbols=0
        vietnamese=prefs.getBoolean("vi",true)
        inputType=attribute.inputType; options=attribute.imeOptions
        literal=EditorRules.password(inputType) || inputType and 15 != InputType.TYPE_CLASS_TEXT
        numeric=EditorRules.numeric(inputType)
        shifted=!literal && inputType and InputType.TYPE_TEXT_FLAG_CAP_SENTENCES != 0
        loadLayout()
    }
    override fun onStartInputView(info: EditorInfo, restarting: Boolean) {
        super.onStartInputView(info,restarting); keyboardMenu?.dismiss(); showLetters(); loadLayout()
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
        view.emojiEnabled=EmojiCatalog.allowed(inputType)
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
    override fun onFinishInput() { keyboardMenu?.dismiss(); showLetters(); telex.clear(); lastSpace=0; keys?.closing(); super.onFinishInput() }
    override fun onFinishInputView(finishingInput: Boolean) { keyboardMenu?.dismiss(); showLetters(); finishWord(); lastSpace=0; keys?.closing(); super.onFinishInputView(finishingInput) }
    override fun onDestroy() { keyboardMenu?.dismiss(); keyboardMenu=null; emojiPanel=null; keys?.closing(); keys=null; super.onDestroy() }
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
            -2 -> { finishWord(); showLetters(); numeric=false; symbols=if(symbols==0) 1 else 0; loadLayout() }
            -102 -> { finishWord(); showLetters(); symbols=if(symbols==1) 2 else 1; loadLayout() }
            -101 -> { selectLanguage(!vietnamese) }
            -104 -> showEmoji()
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
    override fun onText(text:CharSequence?) { finishWord(); lastSpace=0; if(text!=null) currentInputConnection?.commitText(text,1) }
    override fun swipeLeft() {}
    override fun swipeRight() {}
    override fun swipeDown() {}
    override fun swipeUp() {}
}
