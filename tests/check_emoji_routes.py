"""Exercise production emoji routing with Android stand-ins; not a device UI test."""
from pathlib import Path
import subprocess
import tempfile
import xml.etree.ElementTree as ET

root = Path(__file__).resolve().parents[1]
ns = '{http://schemas.android.com/apk/res/android}'
for name in ('letters', 'symbols', 'extra'):
    layout = ET.parse(root / 'res/xml' / f'{name}.xml')
    rows = layout.getroot().findall('Row')
    bottom = rows[-2].findall('Key')
    assert [key.get(ns + 'codes') for key in bottom] == ['-2', '-104', '32', '10'], f'{name}: smiley must sit between 123/ABC and Space'

source = (root / 'src/KeyboardService.kt').read_text()
def method(signature):
    assert signature in source, f'Missing emoji routing: {signature}'
    start = source.index(signature)
    body = source.index('{', start)
    depth = 1
    end = body + 1
    while depth:
        depth += (source[end] == '{') - (source[end] == '}')
        end += 1
    return source[start:end].replace('private fun ', 'fun ')

methods = '\n'.join(method(signature) for signature in (
    'private fun showEmoji()', 'private fun showLetters()',
    'private fun selectLanguage(vi: Boolean)',
    'override fun onStartInput(attribute: EditorInfo, restarting: Boolean)',
    'override fun onKey(primaryCode:Int, keyCodes:IntArray?)',
    'override fun onText(text:CharSequence?)',
))
methods += '\n' + method('{ code ->\n            onPress(code)').replace('{ code ->', 'fun onEmojiKey(code: Int) {', 1)
harness = '''
package vn.banphim.nhe
object View { const val VISIBLE=0; const val INVISIBLE=4; const val GONE=8 }
object InputType { const val TYPE_CLASS_TEXT=1; const val TYPE_TEXT_FLAG_CAP_SENTENCES=0x4000 }
class EditorInfo(val inputType:Int, val imeOptions:Int=0)
object SystemClock { fun uptimeMillis()=1000L }
object KeyEvent { const val KEYCODE_DEL=67 }
class FakeView { var visibility=View.VISIBLE; var closed=0; var isShifted=false; var capsLocked=false
    fun closing(){closed++}; fun invalidateAllKeys(){} }
class Menu { var dismissed=false; fun dismiss(){dismissed=true} }
class Prefs { var vi=true; fun getBoolean(key:String, fallback:Boolean)=vi
    fun edit()=this; fun putBoolean(key:String,value:Boolean):Prefs {vi=value;return this}; fun apply(){} }
class IC { val committed=mutableListOf<String>(); var composing=""
    fun commitText(text:CharSequence, position:Int):Boolean {committed+=text.toString();return true}
    fun getSelectedText(flags:Int):String?=null
    fun getTextBeforeCursor(count:Int, flags:Int):String=""
    fun setComposingText(text:String,position:Int):Boolean {composing=text;return true}
    fun finishComposingText(){}; fun deleteSurroundingText(before:Int,after:Int){}
    fun performEditorAction(action:Int)=true }
open class NativeService {
    open fun onStartInput(attribute:EditorInfo,restarting:Boolean){}
    open fun onKey(primaryCode:Int,keyCodes:IntArray?){}
    open fun onText(text:CharSequence?){}
}
class Service: NativeService() {
    val telex=Telex(); val prefs=Prefs(); val currentInputConnection=IC()
    var keys:FakeView?=FakeView(); var emojiPanel:FakeView?=FakeView().apply {visibility=View.GONE}
    var keyboardMenu:Menu?=null
    var lastSpace=0L; var lastShift=0L; var caps=false; var shifted=false
    var vietnamese=true; var literal=false; var inputType=1; var options=0; var symbols=0; var numeric=false
    var layouts=0; var finishes=0
    fun onPress(code:Int){}
    fun loadLayout(){layouts++}
    fun finishWord(){finishes++;telex.clear()}
    fun updateAutoShift(){}; fun requestHideSelf(flags:Int){}; fun sendDownUpKeyEvents(key:Int){}
''' + methods + '''
}
fun main() {
    var checks=0
    fun verify(ok:Boolean, message:String) {check(ok){message};checks++}
    for(type in listOf(1,0x4001,0x21)) {
        val s=Service();s.inputType=type;s.lastSpace=100;s.telex.feed('a');s.keyboardMenu=Menu()
        s.onKey(-104,null)
        verify(s.emojiPanel!!.visibility==View.VISIBLE && s.keys!!.visibility==View.INVISIBLE,"Smiley opens emoji for text")
        verify(s.lastSpace==0L && s.telex.text.isEmpty() && s.keyboardMenu!!.dismissed,"Emoji finishes composition, resets Space and dismisses menu")
        s.showLetters()
        verify(s.keys!!.visibility==View.VISIBLE && s.emojiPanel!!.visibility==View.GONE,"ABC returns to letters")
    }
    for(type in listOf(0,2,3,4,0x81,0x91,0xe1,0x12,0x40081)) {
        val s=Service();s.inputType=type
        s.onKey(-104,null);s.showEmoji()
        verify(s.emojiPanel!!.visibility==View.GONE && s.keys!!.visibility==View.VISIBLE,"Both emoji entry paths reject restricted fields: $type")
    }
    for(page in 0..2) {
        val s=Service();s.symbols=page;s.showEmoji();s.lastSpace=100;s.onEmojiKey(-104)
        verify(s.symbols==0 && s.layouts==1 && s.lastSpace==0L && s.keys!!.visibility==View.VISIBLE && s.emojiPanel!!.visibility==View.GONE,"Emoji ABC returns to letters from page $page")
    }
    val s=Service();s.showEmoji();s.symbols=2;s.lastSpace=100;s.keyboardMenu=Menu()
    s.selectLanguage(false)
    verify(!s.vietnamese && !s.prefs.vi && s.symbols==0 && s.layouts==1,"English choice persists and restores letter layout")
    verify(s.keys!!.visibility==View.VISIBLE && s.emojiPanel!!.visibility==View.GONE && s.lastSpace==0L && s.keyboardMenu!!.dismissed,"Language choice closes emoji/menu")
    s.selectLanguage(true)
    verify(s.vietnamese && s.prefs.vi,"Vietnamese choice persists")
    for(emoji in listOf("😀","🇻🇳","👍🏽","👨‍👩‍👧‍👦","❤️")) {
        s.lastSpace=100;s.telex.feed('a');s.onText(emoji)
        verify(s.currentInputConnection.committed.last()==emoji && s.telex.text.isEmpty() && s.lastSpace==0L,"Commit whole emoji, finish Telex, clear Space timing")
    }
    s.showEmoji();s.onKey(-101,null)
    verify(!s.vietnamese && s.keys!!.visibility==View.VISIBLE && s.emojiPanel!!.visibility==View.GONE,"Globe tap keeps language toggle and exits emoji")
    s.showEmoji();s.keyboardMenu=Menu();s.lastSpace=100
    s.onStartInput(EditorInfo(0x81),false)
    verify(s.literal && s.lastSpace==0L && s.keys!!.visibility==View.VISIBLE && s.emojiPanel!!.visibility==View.GONE && s.keyboardMenu!!.dismissed,"New/password editor resets panel/menu/Space")
    println("Emoji routes: $checks checks passed (Android stand-ins; native UI unverified)")
}
'''
with tempfile.TemporaryDirectory(prefix='keyboard-emoji-') as temp:
    kt = Path(temp) / 'EmojiRoutes.kt'
    jar = Path(temp) / 'routes.jar'
    kt.write_text(harness)
    subprocess.run(['java', '-Xmx384m', '-cp', str(root / 'tools/*'),
                    'org.jetbrains.kotlin.cli.jvm.K2JVMCompiler', '-no-stdlib', '-no-reflect',
                    '-classpath', str(root / 'tools/kotlin-stdlib.jar'), '-d', str(jar),
                    str(root / 'src/Telex.kt'), str(root / 'src/EditorRules.kt'),
                    str(root / 'src/EmojiCatalog.kt'), str(kt)], check=True)
    subprocess.run(['java', '-cp', f'{jar}:{root}/tools/kotlin-stdlib.jar', 'vn.banphim.nhe.EmojiRoutesKt'], check=True)
