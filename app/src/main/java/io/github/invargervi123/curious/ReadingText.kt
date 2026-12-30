package io.github.invargervi123.curious

import android.graphics.Typeface
import android.view.*
import android.widget.TextView
import androidx.compose.runtime.*
import androidx.compose.ui.viewinterop.AndroidView

// Let Android handle selection handles, magnification and copying.
@Composable
fun ReadingText(body: String, size: Int, translate: (String) -> Unit) {
    val onTranslate by rememberUpdatedState(translate)
    AndroidView(factory = { context ->
        TextView(context).apply {
            text = body
            typeface = Typeface.SERIF
            setTextColor(0xffe7e4dd.toInt())
            setLineSpacing(0f, 1.36f)
            setTextIsSelectable(true)
            customSelectionActionModeCallback = object : ActionMode.Callback {
                override fun onCreateActionMode(mode: ActionMode, menu: Menu): Boolean {
                    menu.add(0, 987, 0, "Translate selection")
                    return true
                }
                override fun onPrepareActionMode(mode: ActionMode, menu: Menu) = false
                override fun onDestroyActionMode(mode: ActionMode) {}
                override fun onActionItemClicked(mode: ActionMode, item: MenuItem): Boolean {
                    if (item.itemId != 987) return false
                    val start = minOf(selectionStart, selectionEnd)
                    val end = maxOf(selectionStart, selectionEnd)
                    if (start >= 0 && end > start) onTranslate(body.substring(start, end))
                    mode.finish()
                    return true
                }
            }
            val words = Regex("[A-Za-z]+(?:[’'-][A-Za-z]+)*")
            val taps = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
                override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                    val offset = getOffsetForPosition(e.x, e.y)
                    words.findAll(body).firstOrNull { offset in it.range }?.let { onTranslate(it.value) }
                    return true
                }
            })
            setOnTouchListener { _, event -> taps.onTouchEvent(event); false }
        }
    }, update = { it.textSize = size.toFloat() })
}
