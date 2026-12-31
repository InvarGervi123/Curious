package io.github.invargervi123.curious

import android.graphics.Typeface
import android.text.Spannable
import android.text.style.BackgroundColorSpan
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import android.view.*
import android.widget.TextView
import androidx.compose.runtime.*
import androidx.compose.ui.viewinterop.AndroidView

// Let Android handle selection handles, magnification and copying.
@Composable
fun ReadingText(body: String, size: Int, range: IntRange?, scroll: ScrollState, translate: (String) -> Unit) {
    val onTranslate by rememberUpdatedState(translate)
    var view by remember { mutableStateOf<TextView?>(null) }
    var top by remember { mutableFloatStateOf(0f) }
    val marker = remember { BackgroundColorSpan(0xff795315.toInt()) }
    val line = range?.let { view?.layout?.getLineForOffset(it.first) }
    LaunchedEffect(line, top, size, scroll.viewportSize) {
        val text = view ?: return@LaunchedEffect
        val layout = text.layout ?: return@LaunchedEffect
        if (line == null || scroll.viewportSize <= 0) return@LaunchedEffect
        val y = top + text.totalPaddingTop + layout.getLineTop(line) - scroll.value
        val height = layout.getLineBottom(line) - layout.getLineTop(line)
        if (y < 0 || y + height * 2 > scroll.viewportSize)
            scroll.animateScrollBy(y - scroll.viewportSize * .32f)
    }
    AndroidView(modifier = Modifier.onGloballyPositioned { top = it.positionInParent().y }, factory = { context ->
        TextView(context).apply {
            view = this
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
    }, update = {
        it.textSize = size.toFloat()
        val text = it.text as Spannable
        text.removeSpan(marker)
        if (range != null) text.setSpan(marker, range.first, range.last + 1, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
    })
}
