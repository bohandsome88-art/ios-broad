package vn.banphim.nhe

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.inputmethod.InputMethodManager
import android.widget.*

class SetupActivity : Activity() {
    private val prefs get() = getSharedPreferences("keyboard", MODE_PRIVATE)
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val dp=resources.displayMetrics.density
        val column=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            setPadding((20*dp).toInt(),(24*dp).toInt(),(20*dp).toInt(),(24*dp).toInt())
        }
        val scroll=ScrollView(this); scroll.addView(column); setContentView(scroll)
        fun text(s:String,size:Float=16f) { column.addView(TextView(this).apply { text=s; textSize=size; setPadding(0,(8*dp).toInt(),0,(8*dp).toInt()) }) }
        text("ios broad",27f)
        text("Telex · VI/EN · Giao diện lấy cảm hứng từ iPhone")
        text("Không dự đoán từ, không quảng cáo, không quyền mạng. Nội dung nhập không được lưu hoặc ghi log.")
        column.addView(Button(this).apply { text="1. Bật bàn phím"; setOnClickListener { startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) } })
        column.addView(Button(this).apply { text="2. Chọn bàn phím"; setOnClickListener { (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker() } })
        text("Chạm quả địa cầu góc dưới trái để đổi VI/EN. Giữ quả địa cầu để chọn bàn phím khác. Chạm Shift hai lần để khóa chữ hoa. Kéo ngang trên phím cách để di chuyển con trỏ. Chạm cách hai lần để thêm dấu chấm.")
        val height=TextView(this).apply { text="Chiều cao: ${prefs.getInt("height",100)}%"; textSize=16f }
        column.addView(height)
        column.addView(SeekBar(this).apply {
            max=40; progress=prefs.getInt("height",100)-85
            setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar:SeekBar?, value:Int, user:Boolean) {
                    height.text="Chiều cao: ${value+85}%"
                    if(user) prefs.edit().putInt("height",value+85).apply()
                }
                override fun onStartTrackingTouch(bar:SeekBar?) {}
                override fun onStopTrackingTouch(bar:SeekBar?) {}
            })
        })
        column.addView(Switch(this).apply {
            text="Rung khi nhấn phím"; isChecked=prefs.getBoolean("haptic",false)
            setOnCheckedChangeListener { _,checked -> prefs.edit().putBoolean("haptic",checked).apply() }
        })
        text("Thử bàn phím",20f)
        column.addView(EditText(this).apply {
            hint="Gõ: Tooi ddang gox tieengs Vieetj"
            inputType=InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            minLines=3; setTextIsSelectable(false)
        })
        text("Telex: aa→â, aw→ă, ee→ê, oo→ô, ow→ơ, uw→ư, dd→đ. Dấu: s sắc, f huyền, r hỏi, x ngã, j nặng; z bỏ dấu thanh. Lặp lại phím dấu để nhập chữ đó. Mật khẩu luôn nhập nguyên ký tự.")
        text("Muốn quay lại Gboard: giữ quả địa cầu hoặc mở nút Chọn bàn phím ở trên. Android hiển thị cảnh báo chung khi bật bất kỳ bàn phím mới nào.",14f)
    }
}
