"""Run the production touch override with minimal Android stand-ins, not an Android UI test."""
from pathlib import Path
import subprocess
import tempfile

root = Path(__file__).resolve().parents[1]
source = (root / 'src/KeyboardView.kt').read_text()
method = source.split('    override fun onTouchEvent(event: MotionEvent): Boolean {', 1)[1].split('    var onAccessibleKey:', 1)[0]
harness = '''
class MotionEvent(val pointerCount: Int, var action: Int, val x: Float, val y: Float = 0f) {
    val actionMasked get() = action
    fun recycle() {}
    companion object {
        const val ACTION_DOWN=0; const val ACTION_UP=1; const val ACTION_MOVE=2
        const val ACTION_CANCEL=3; const val ACTION_POINTER_DOWN=5; const val ACTION_POINTER_UP=6
        fun obtain(e: MotionEvent) = MotionEvent(e.pointerCount,e.action,e.x,e.y)
    }
}
class Key(val codes: IntArray) { fun isInside(x: Int, y: Int) = x < 100 }
class Keyboard { val keys = listOf(Key(intArrayOf(32))) }
class Accessibility { val isTouchExplorationEnabled = false }
open class NativeView {
    var cancellations=0
    open fun onTouchEvent(event: MotionEvent): Boolean {
        if(event.actionMasked==MotionEvent.ACTION_CANCEL) cancellations++
        return true
    }
}
class TouchView: NativeView() {
    val keyboard: Keyboard? = Keyboard()
    val accessibility=Accessibility()
    val paddingLeft=0; val paddingTop=0; val dp=1f
    var spaceTouch=false; var drag=false; var startX=0f; var lastX=0f
    var cursor=0
    val onCursor: ((Int)->Unit)? = { cursor+=it }
    fun dismissKeyPreview() {}
    override fun onTouchEvent(event: MotionEvent): Boolean {
''' + method + '''
}
fun main() {
    for(remainingX in listOf(10f, 200f)) {
        val view=TouchView()
        view.onTouchEvent(MotionEvent(1,MotionEvent.ACTION_DOWN,10f))
        view.onTouchEvent(MotionEvent(2,MotionEvent.ACTION_POINTER_DOWN,10f))
        view.onTouchEvent(MotionEvent(2,MotionEvent.ACTION_POINTER_UP,10f))
        view.onTouchEvent(MotionEvent(1,MotionEvent.ACTION_MOVE,remainingX+30f))
        check(view.cursor==0 && view.cancellations==0) { "Remaining finger must not inherit Space drag" }
    }
    val view=TouchView()
    view.onTouchEvent(MotionEvent(1,MotionEvent.ACTION_DOWN,10f))
    view.onTouchEvent(MotionEvent(1,MotionEvent.ACTION_MOVE,40f))
    check(view.cursor==2 && view.cancellations==1) { "Single-finger Space drag must still work" }
    view.onTouchEvent(MotionEvent(2,MotionEvent.ACTION_POINTER_DOWN,40f))
    view.onTouchEvent(MotionEvent(2,MotionEvent.ACTION_MOVE,100f))
    view.onTouchEvent(MotionEvent(2,MotionEvent.ACTION_POINTER_UP,100f))
    view.onTouchEvent(MotionEvent(1,MotionEvent.ACTION_MOVE,200f))
    check(view.cursor==2) { "Multitouch must stop an active Space drag" }
    println("Space touch: 4 checks passed (Android stand-ins; native dispatch unverified)")
}
'''
with tempfile.TemporaryDirectory(prefix='keyboard-touch-') as temp:
    kotlin = Path(temp) / 'TouchCheck.kt'
    jar = Path(temp) / 'touch.jar'
    kotlin.write_text(harness)
    subprocess.run(['java', '-Xmx384m', '-cp', str(root / 'tools/*'),
                    'org.jetbrains.kotlin.cli.jvm.K2JVMCompiler', '-no-stdlib', '-no-reflect',
                    '-classpath', str(root / 'tools/kotlin-stdlib.jar'), '-d', str(jar), str(kotlin)], check=True)
    subprocess.run(['java', '-cp', f'{jar}:{root}/tools/kotlin-stdlib.jar', 'TouchCheckKt'], check=True)
