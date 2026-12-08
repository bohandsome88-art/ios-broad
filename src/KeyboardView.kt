package vn.banphim.nhe

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.inputmethodservice.Keyboard
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.widget.PopupWindow
import android.widget.TextView
import android.view.MotionEvent
import android.view.accessibility.AccessibilityManager
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityNodeProvider
import android.view.accessibility.AccessibilityEvent
import android.graphics.Rect
import android.os.Bundle

@Suppress("DEPRECATION")
class KeyboardView(context: Context, attrs: AttributeSet) : android.inputmethodservice.KeyboardView(context, attrs) {
    var onCursor: ((Int) -> Unit)? = null
    var onGlobeHold: (() -> Unit)? = null
    var capsLocked = false
    var characterPreviewEnabled = true
    var emojiEnabled = true
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.create("sans-serif", Typeface.NORMAL) }
    private val box = RectF()
    private val icon = Path()
    private val dp = resources.displayMetrics.density
    private var spaceTouch = false
    private var drag = false
    private var lastX = 0f
    private var startX = 0f
    private var keyHeight = 52f * dp
    private val accessibility = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
    private var previewPopup: PopupWindow? = null
    private var previewText: TextView? = null
    private var previewKey: Keyboard.Key? = null
    private val hidePreview = Runnable { dismissKeyPreview() }

    private fun dismissKeyPreview() {
        removeCallbacks(hidePreview)
        previewPopup?.dismiss()
        previewKey = null
    }
    private fun updateKeyPreview(key: Keyboard.Key) {
        if (!key.pressed) {
            if (previewKey === key) {
                removeCallbacks(hidePreview)
                postDelayed(hidePreview, 70)
            }
            return
        }
        removeCallbacks(hidePreview)
        if (!previewForKey(key.codes[0], characterPreviewEnabled) || !isShown ||
                accessibility.isTouchExplorationEnabled) {
            dismissKeyPreview()
            return
        }
        val text = previewText ?: (LayoutInflater.from(context).inflate(R.layout.preview, null) as TextView)
            .also { previewText = it }
        text.text = key.label?.toString().orEmpty().let {
            if (isShifted && it.length == 1) it.uppercase() else it
        }
        text.setTextSize(TypedValue.COMPLEX_UNIT_PX, (34 * resources.displayMetrics.scaledDensity).toInt().toFloat())
        text.measure(MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED),
            MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED))
        // Keep Android's old width measurement before fitting the text to the shorter height.
        val popupWidth = maxOf(text.measuredWidth, key.width + text.paddingLeft + text.paddingRight)
        val fontHeight = text.paint.fontMetrics.let { it.bottom - it.top }
        if (fontHeight > key.height) text.setTextSize(TypedValue.COMPLEX_UNIT_PX, text.textSize * key.height / fontHeight)
        val popup = previewPopup ?: PopupWindow(context).also {
            it.contentView = text
            it.setBackgroundDrawable(null)
            it.isTouchable = false
            it.inputMethodMode = PopupWindow.INPUT_METHOD_NOT_NEEDED
            previewPopup = it
        }
        val location = IntArray(2)
        getLocationInWindow(location)
        val x = location[0] + key.x + paddingLeft - text.paddingLeft
        val y = location[1] + key.y - key.height - (10 * dp).toInt()
        if (popup.isShowing) popup.update(x, y, popupWidth, key.height)
        else {
            popup.width = popupWidth
            popup.height = key.height
            popup.showAtLocation(this, Gravity.NO_GRAVITY, x, y)
        }
        previewKey = key
    }
    override fun setKeyboard(keyboard: Keyboard) {
        super.setKeyboard(keyboard)
        dismissKeyPreview()
    }
    override fun closing() {
        dismissKeyPreview()
        super.closing()
    }

    private var heightPercent = 100
    private var squareKeys = true

    fun resizeKeys(heightPercent: Int, squareKeys: Boolean = this.squareKeys) {
        this.heightPercent = heightPercent.coerceIn(85, 125)
        this.squareKeys = squareKeys
        val keys = keyboard?.keys ?: return
        val rows = keys.map { it.y }.distinct().sorted()
        val slotWidth = keys.firstOrNull()?.width ?: return
        val h = if (squareKeys) keyHeightPx(slotWidth, dp, this.heightPercent).toFloat()
            else 52f * dp * 1.05f * this.heightPercent / 100f
        keyHeight = h
        for (key in keys) {
            val row = rows.indexOf(key.y)
            key.y = (row * (h + 7 * dp)).toInt()
            key.height = h.toInt()
        }
        requestLayout(); invalidateAllKeys()
    }
    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        resizeKeys(heightPercent)
    }
    // onDraw uses Canvas directly; native invalidation renders an unused bitmap.
    // Invalidate the whole view to include key shadows and both pressed/released keys.
    override fun invalidateKey(keyIndex: Int) {
        keyboard?.keys?.getOrNull(keyIndex)?.let { updateKeyPreview(it) }
        invalidate()
    }
    override fun invalidateAllKeys() { invalidate() }
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        val rows = keyboard?.keys?.map { it.y }?.distinct()?.size ?: 5
        setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), (rows * (keyHeight + 7 * dp)).toInt() + paddingTop + paddingBottom)
    }
    override fun onDraw(canvas: Canvas) {
        val bg = context.getColor(R.color.background)
        val fg = context.getColor(R.color.text)
        val keyColor = context.getColor(R.color.key)
        val modifier = context.getColor(R.color.modifier)
        canvas.drawColor(bg)
        val keys = keyboard?.keys ?: return
        for (key in keys) {
            val code = key.codes[0]
            val utility = code == -101 || code == -103
            val x = key.x.toFloat() + paddingLeft
            val y = key.y.toFloat() + paddingTop
            box.set(x + 3*dp, y, x + key.width - 3*dp, y + key.height)
            if (!utility || key.pressed) {
                ink.color = context.getColor(R.color.shadow)
                canvas.drawRoundRect(box.left, box.top+dp, box.right, box.bottom+dp, 5*dp,5*dp,ink)
                ink.color = if (key.pressed) context.getColor(R.color.pressed) else if (code < 0 || code == 10) modifier else keyColor
                if (code == -1 && isShifted && !key.pressed) ink.color = keyColor
                canvas.drawRoundRect(box,5*dp,5*dp,ink)
            }
            ink.color = fg
            ink.alpha = if (code == -104 && !emojiEnabled) 90 else 255
            ink.textAlign = Paint.Align.CENTER
            val label = when {
                code > 0 && code != 32 && isShifted && key.label?.length == 1 -> key.label.toString().uppercase()
                else -> key.label?.toString() ?: ""
            }
            if (code == -101) {
                drawGlobe(canvas, box.centerX(), box.centerY(), fg)
            } else if (code == -104) {
                drawSmiley(canvas, box.centerX(), box.centerY())
            } else if (code == -1 || code == -5) {
                drawIcon(canvas, code, box.centerX(), box.centerY())
            } else {
                ink.textSize = if (label.length > 1 || code == 10) 15*dp else 25*dp
                canvas.drawText(label, box.centerX(), box.centerY() - (ink.ascent()+ink.descent())/2, ink)
            }
        }
    }
    private fun drawIcon(canvas: Canvas, code: Int, x: Float, y: Float) {
        canvas.save(); canvas.translate(x, y); canvas.scale(dp, dp)
        ink.style = Paint.Style.STROKE; ink.strokeWidth = 1.6f
        ink.strokeJoin = Paint.Join.ROUND
        icon.reset()
        if (code == -1) {
            icon.moveTo(0f, -11f); icon.lineTo(11f, 0f); icon.lineTo(5f, 0f)
            icon.lineTo(5f, 9f); icon.lineTo(-5f, 9f); icon.lineTo(-5f, 0f)
            icon.lineTo(-11f, 0f); icon.close()
            if (isShifted) ink.style = Paint.Style.FILL_AND_STROKE
            canvas.drawPath(icon, ink)
            if (capsLocked) canvas.drawRect(-5f, 12f, 5f, 14f, ink)
        } else {
            icon.moveTo(-13f, 0f); icon.lineTo(-5f, -8f); icon.lineTo(12f, -8f)
            icon.lineTo(12f, 8f); icon.lineTo(-5f, 8f); icon.close()
            canvas.drawPath(icon, ink)
            canvas.drawLine(-2f, -4f, 6f, 4f, ink)
            canvas.drawLine(-2f, 4f, 6f, -4f, ink)
        }
        ink.style = Paint.Style.FILL
        canvas.restore()
    }
    private fun drawSmiley(canvas: Canvas, x: Float, y: Float) {
        ink.style = Paint.Style.STROKE; ink.strokeWidth = 1.6f * dp
        canvas.drawCircle(x, y, 11 * dp, ink)
        canvas.drawArc(x - 6 * dp, y - 4 * dp, x + 6 * dp, y + 6 * dp, 15f, 150f, false, ink)
        ink.style = Paint.Style.FILL
        canvas.drawCircle(x - 4 * dp, y - 3 * dp, 1.2f * dp, ink)
        canvas.drawCircle(x + 4 * dp, y - 3 * dp, 1.2f * dp, ink)
    }
    private fun drawGlobe(canvas: Canvas, x: Float, y: Float, color: Int) {
        ink.color=color; ink.style=Paint.Style.STROKE; ink.strokeWidth=1.5f*dp
        val r=12*dp
        canvas.drawCircle(x,y,r,ink)
        canvas.drawOval(x-r*.45f,y-r,x+r*.45f,y+r,ink)
        canvas.drawLine(x-r,y,x+r,y,ink)
        canvas.drawOval(x-r,y-r*.45f,x+r,y+r*.45f,ink)
        ink.style=Paint.Style.FILL
    }
    override fun onLongPress(key: Keyboard.Key): Boolean {
        if (key.codes[0] == -101) { onGlobeHold?.invoke(); return true }
        return super.onLongPress(key)
    }
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.pointerCount > 1) { spaceTouch = false; drag = false }
        if (event.pointerCount == 1 && event.actionMasked == MotionEvent.ACTION_DOWN) {
            val k = keyboard?.keys?.firstOrNull { it.isInside((event.x-paddingLeft).toInt(), (event.y-paddingTop).toInt()) }
            spaceTouch = k?.codes?.get(0) == 32
            drag = false; startX=event.x; lastX=event.x
        }
        if (accessibility.isTouchExplorationEnabled) return super.onTouchEvent(event)
        if (spaceTouch && event.actionMasked == MotionEvent.ACTION_MOVE) {
            if (!drag && kotlin.math.abs(event.x-startX)>16*dp) {
                val cancel=MotionEvent.obtain(event); cancel.action=MotionEvent.ACTION_CANCEL
                super.onTouchEvent(cancel); cancel.recycle(); dismissKeyPreview(); drag=true
            }
            if (drag) {
                val steps=((event.x-lastX)/(12*dp)).toInt()
                if (steps != 0) { onCursor?.invoke(steps); lastX=event.x }
                return true
            }
        }
        if (event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL) {
            spaceTouch=false
            if (drag) { drag=false; return true }
        }
        val handled = super.onTouchEvent(event)
        if (event.actionMasked == MotionEvent.ACTION_CANCEL) dismissKeyPreview()
        return handled
    }
    var onAccessibleKey: ((Int) -> Unit)? = null
    private var accessibilityFocus = -1
    private var hoverKey = -1
    private fun keyDescription(key: Keyboard.Key): String = when(key.codes[0]) {
        -1 -> if(capsLocked) "Tắt khóa chữ hoa" else "Shift, viết hoa"
        -5 -> "Xóa"
        -101 -> "Đổi VI EN, giữ để chọn ngôn ngữ và Emoji"
        -104 -> "Emoji"
        -103 -> "Ẩn bàn phím"
        else -> key.label?.toString().orEmpty().let { if(isShifted && it.length==1) it.uppercase() else it }
    }
    private fun accessibilityEvent(id: Int, type: Int) {
        val key=keyboard?.keys?.getOrNull(id) ?: return
        val event=AccessibilityEvent.obtain(type)
        event.setSource(this,id); event.packageName=context.packageName
        event.className="android.widget.Button"; event.contentDescription=keyDescription(key)
        parent?.requestSendAccessibilityEvent(this,event)
    }
    private val nodes=object: AccessibilityNodeProvider() {
        override fun createAccessibilityNodeInfo(id: Int): AccessibilityNodeInfo? {
            if(id == HOST_VIEW_ID) return AccessibilityNodeInfo.obtain(this@KeyboardView).also { node ->
                onInitializeAccessibilityNodeInfo(node)
                keyboard?.keys?.indices?.forEach { node.addChild(this@KeyboardView,it) }
            }
            val key=keyboard?.keys?.getOrNull(id) ?: return null
            return AccessibilityNodeInfo.obtain().also { node ->
                node.setSource(this@KeyboardView,id); node.setParent(this@KeyboardView)
                node.packageName=context.packageName; node.className="android.widget.Button"
                val enabled = key.codes[0] != -104 || emojiEnabled
                node.contentDescription=keyDescription(key); node.isEnabled=enabled
                node.isFocusable=true; node.isClickable=enabled; node.isVisibleToUser=isShown
                node.isAccessibilityFocused=accessibilityFocus==id
                val rect=Rect(key.x+paddingLeft,key.y+paddingTop,key.x+paddingLeft+key.width,key.y+paddingTop+key.height)
                node.setBoundsInParent(rect)
                val location=IntArray(2); getLocationOnScreen(location); rect.offset(location[0],location[1]); node.setBoundsInScreen(rect)
                if (enabled) node.addAction(AccessibilityNodeInfo.ACTION_CLICK)
                node.addAction(if(accessibilityFocus==id) AccessibilityNodeInfo.ACTION_CLEAR_ACCESSIBILITY_FOCUS else AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS)
                if(key.codes[0]==-101) { node.isLongClickable=true; node.addAction(AccessibilityNodeInfo.ACTION_LONG_CLICK) }
            }
        }
        override fun findFocus(focus: Int): AccessibilityNodeInfo? = if(accessibilityFocus>=0) createAccessibilityNodeInfo(accessibilityFocus) else null
        override fun performAction(id: Int, action: Int, args: Bundle?): Boolean {
            val key=keyboard?.keys?.getOrNull(id) ?: return false
            when(action) {
                AccessibilityNodeInfo.ACTION_CLICK -> {
                    if (key.codes[0] == -104 && !emojiEnabled) return false
                    onAccessibleKey?.invoke(key.codes[0]); accessibilityEvent(id,AccessibilityEvent.TYPE_VIEW_CLICKED)
                }
                AccessibilityNodeInfo.ACTION_LONG_CLICK -> if(key.codes[0]==-101) onGlobeHold?.invoke() else return false
                AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS -> {
                    if(accessibilityFocus>=0) accessibilityEvent(accessibilityFocus,AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUS_CLEARED)
                    accessibilityFocus=id; accessibilityEvent(id,AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUSED)
                }
                AccessibilityNodeInfo.ACTION_CLEAR_ACCESSIBILITY_FOCUS -> { accessibilityFocus=-1; accessibilityEvent(id,AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUS_CLEARED) }
                else -> return false
            }
            invalidate(); return true
        }
    }
    override fun getAccessibilityNodeProvider(): AccessibilityNodeProvider = nodes
    override fun dispatchHoverEvent(event: MotionEvent): Boolean {
        if(!accessibility.isTouchExplorationEnabled) return super.dispatchHoverEvent(event)
        val id=if(event.actionMasked==MotionEvent.ACTION_HOVER_EXIT) -1 else keyboard?.keys?.indexOfFirst {
            it.isInside((event.x-paddingLeft).toInt(),(event.y-paddingTop).toInt())
        } ?: -1
        if(id!=hoverKey) {
            if(hoverKey>=0) accessibilityEvent(hoverKey,AccessibilityEvent.TYPE_VIEW_HOVER_EXIT)
            hoverKey=id
            if(id>=0) accessibilityEvent(id,AccessibilityEvent.TYPE_VIEW_HOVER_ENTER)
        }
        return true
    }
    override fun onDetachedFromWindow() { closing(); super.onDetachedFromWindow() }
}
