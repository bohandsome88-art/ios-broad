"""Run the production input frame against a minimal Android measurement stand-in.
Catches emoji content inflating the IME beyond its current keyboard height.
This does not replace Android device layout verification.
"""
from pathlib import Path
import subprocess
import tempfile

root = Path(__file__).resolve().parents[1]
source = (root / 'src/KeyboardService.kt').read_text()
start = source.index('return ', source.index('// The invisible letter view')) + len('return ')
end = source.index('\n    private fun showLetters()', start)
frame = source[start:end].rstrip().removesuffix('}').rstrip()
harness = r'''
object MeasureSpec {
    const val EXACTLY=0x40000000; const val AT_MOST=Int.MIN_VALUE
    fun makeMeasureSpec(size:Int, mode:Int)=size or mode
    fun getSize(spec:Int)=spec and 0x3fffffff
    fun getMode(spec:Int)=spec and -0x40000000
}
open class View(var desiredHeight:Int=0) {
    var visibility=0; var measuredHeight=0
    fun measure(w:Int,h:Int) { onMeasure(w,h) }
    open fun onMeasure(w:Int,h:Int) {
        measuredHeight=if(MeasureSpec.getMode(h)==MeasureSpec.EXACTLY) MeasureSpec.getSize(h)
            else minOf(desiredHeight,MeasureSpec.getSize(h))
    }
}
open class FrameLayout(context:Any):View() {
    class LayoutParams(val width:Int,val height:Int) {
        companion object { const val MATCH_PARENT=-1; const val WRAP_CONTENT=-2 }
    }
    val children=mutableListOf<Pair<View,LayoutParams>>()
    fun addView(v:View?,p:LayoutParams) {children+=v!! to p}
    fun measureChild(v:View,w:Int,h:Int) {v.measure(w,MeasureSpec.makeMeasureSpec(MeasureSpec.getSize(h),MeasureSpec.AT_MOST))}
    override fun onMeasure(w:Int,h:Int) {
        // Non-exact FrameLayout first measures MATCH_PARENT children with AT_MOST.
        var height=0
        for((v,p) in children) if(v.visibility!=8) {
            v.measure(w,MeasureSpec.makeMeasureSpec(MeasureSpec.getSize(h),
                if(p.height==-1 && MeasureSpec.getMode(h)==MeasureSpec.EXACTLY) MeasureSpec.EXACTLY else MeasureSpec.AT_MOST))
            height=maxOf(height,v.measuredHeight)
        }
        measuredHeight=if(MeasureSpec.getMode(h)==MeasureSpec.EXACTLY) MeasureSpec.getSize(h) else height
        for((v,p) in children) if(v.visibility!=8 && p.height==-1)
            v.measure(w,MeasureSpec.makeMeasureSpec(measuredHeight,MeasureSpec.EXACTLY))
    }
}
class Service {
    val keys:View?=View(260)
    val emojiPanel:View?=View(900)
    fun create():FrameLayout {
        return FRAME
    }
}
fun main() {
    var checks=0
    val s=Service(); val frame=s.create()
    for((width,available,height) in listOf(Triple(1080,1800,260),Triple(1080,1800,325),Triple(1920,600,210))) {
        s.keys!!.desiredHeight=height
        for(visible in listOf(false,true,false,true)) {
            s.keys.visibility=if(visible) 4 else 0
            s.emojiPanel!!.visibility=if(visible) 0 else 8
            frame.measure(MeasureSpec.makeMeasureSpec(width,MeasureSpec.EXACTLY),MeasureSpec.makeMeasureSpec(available,MeasureSpec.AT_MOST))
            check(frame.measuredHeight==height) {"Emoji must stay keyboard height: wanted $height, got ${frame.measuredHeight}, emoji=$visible"}
            if(visible) check(s.emojiPanel.measuredHeight==height) {"Emoji must fill only the keyboard frame"}
            checks++
        }
    }
    println("Emoji height: $checks checks passed (measurement stand-in; device layout unverified)")
}
'''.replace('FRAME', frame)
with tempfile.TemporaryDirectory(prefix='emoji-height-') as temp:
    kt=Path(temp)/'EmojiHeight.kt'
    jar=Path(temp)/'height.jar'
    kt.write_text(harness)
    subprocess.run(['java','-Xmx384m','-cp',str(root/'tools/*'),'org.jetbrains.kotlin.cli.jvm.K2JVMCompiler','-no-stdlib','-no-reflect','-classpath',str(root/'tools/kotlin-stdlib.jar'),'-d',str(jar),str(kt)],check=True)
    subprocess.run(['java','-cp',f'{jar}:{root}/tools/kotlin-stdlib.jar','EmojiHeightKt'],check=True)
