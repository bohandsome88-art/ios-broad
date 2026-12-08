package vn.banphim.nhe

import android.content.Context
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.GridView
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView

/** Native, scrollable emoji controls; strings are committed as whole Unicode sequences. */
class EmojiPanel(
    context: Context,
    private val onText: (String) -> Unit,
    private val onKey: (Int) -> Unit,
    private val onGlobeHold: () -> Unit
) : LinearLayout(context) {
    private val dp = resources.displayMetrics.density
    private fun px(value: Int) = (value * dp).toInt()
    private var category = 0
    private val title = TextView(context)
    private val tabs = LinearLayout(context)
    private val grid = GridView(context)
    private val adapter = object : BaseAdapter() {
        override fun getCount() = EmojiCatalog.categories[category].items.size
        override fun getItem(position: Int) = EmojiCatalog.categories[category].items[position]
        override fun getItemId(position: Int) = position.toLong()
        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val item = convertView as? TextView ?: control("", "", 28f).apply {
                layoutParams = android.widget.AbsListView.LayoutParams(LayoutParams.MATCH_PARENT, px(48))
                // GridView owns click/accessibility actions for its items.
                isClickable = false
                isFocusable = false
            }
            item.text = getItem(position)
            item.contentDescription = getItem(position)
            return item
        }
    }

    init {
        orientation = VERTICAL
        setBackgroundColor(context.getColor(R.color.background))
        title.apply {
            textSize = 13f
            gravity = Gravity.CENTER_VERTICAL
            setPadding(px(12), 0, px(12), 0)
            setTextColor(context.getColor(R.color.text))
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        addView(title, LayoutParams(LayoutParams.MATCH_PARENT, px(28)))
        val scroll = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            addView(tabs)
        }
        EmojiCatalog.categories.forEachIndexed { index, group ->
            tabs.addView(control(group.icon, "Nhóm ${group.title}", 23f).apply {
                setOnClickListener { selectCategory(index) }
            }, LayoutParams(px(48), px(44)))
        }
        addView(scroll, LayoutParams(LayoutParams.MATCH_PARENT, px(44)))
        grid.apply {
            numColumns = GridView.AUTO_FIT
            columnWidth = px(42)
            stretchMode = GridView.STRETCH_COLUMN_WIDTH
            verticalSpacing = 0
            setPadding(px(4), 0, px(4), 0)
            clipToPadding = false
            adapter = this@EmojiPanel.adapter
            setOnItemClickListener { _, _, position, _ -> onText(this@EmojiPanel.adapter.getItem(position)) }
        }
        addView(grid, LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f))
        val toolbar = LinearLayout(context)
        toolbar.addView(control("ABC", "Quay về bàn phím chữ").apply {
            setOnClickListener { onKey(-104) }
        }, LayoutParams(0, px(48), 1.2f))
        toolbar.addView(control("🌐", "Đổi VI EN, giữ để chọn ngôn ngữ và Emoji", 24f).apply {
            setOnClickListener { onKey(-101) }
            setOnLongClickListener { onGlobeHold(); true }
        }, LayoutParams(0, px(48), 1f))
        toolbar.addView(control("dấu cách", "Dấu cách").apply {
            setOnClickListener { onKey(32) }
        }, LayoutParams(0, px(48), 2.5f))
        toolbar.addView(control("⌫", "Xóa", 24f).apply {
            setOnClickListener { onKey(-5) }
        }, LayoutParams(0, px(48), 1f))
        toolbar.addView(control("⌄", "Ẩn bàn phím", 24f).apply {
            setOnClickListener { onKey(-103) }
        }, LayoutParams(0, px(48), 1f))
        addView(toolbar, LayoutParams(LayoutParams.MATCH_PARENT, px(48)))
        selectCategory(0)
    }

    private fun control(label: String, description: String, size: Float = 15f) = TextView(context).apply {
        text = label
        contentDescription = description
        textSize = size
        gravity = Gravity.CENTER
        setTextColor(context.getColor(R.color.text))
        setBackgroundResource(android.R.drawable.list_selector_background)
        isClickable = true
        isFocusable = true
        minHeight = px(44)
    }

    private fun selectCategory(index: Int) {
        category = index
        title.text = EmojiCatalog.categories[index].title
        for (i in 0 until tabs.childCount) {
            tabs.getChildAt(i).apply {
                isSelected = i == index
                setBackgroundColor(context.getColor(if (i == index) R.color.modifier else R.color.background))
            }
        }
        adapter.notifyDataSetChanged()
        grid.setSelection(0)
    }
}
