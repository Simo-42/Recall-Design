// SPDX-License-Identifier: GPL-3.0-or-later
package com.ichi2.anki.recall

import android.app.Activity
import android.content.res.ColorStateList
import android.graphics.drawable.RippleDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.widget.Toolbar
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toDrawable
import com.ichi2.anki.R

private val PAPER = 0xff0b0c0f.toInt()
private val DIM = 0xff9b978a.toInt()

internal data class ReviewInfo(
    val deck: String = "",
    val fresh: Int = 0,
    val learn: Int = 0,
    val due: String = "0",
    val progress: Float = 0f,
)

@Composable
internal fun RecallHeader(
    data: ReviewInfo,
    back: () -> Unit,
    edit: () -> Unit,
) {
    val progress by animateFloatAsState(data.progress, label = "Review progress")
    Column(Modifier.fillMaxWidth().background(Paper)) {
        Box(Modifier.fillMaxWidth().height(3.dp).background(Line)) {
            Spacer(Modifier.fillMaxHeight().fillMaxWidth(progress.coerceIn(0f, 1f)).background(Ember))
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val wide = maxWidth >= 500.dp
            Row(Modifier.fillMaxWidth().heightIn(min = 53.dp), verticalAlignment = Alignment.CenterVertically) {
                IconAction(Mark.Back, "Back", action = back)
                Type(data.deck, if (wide) 14 else 12, Dim, Modifier.weight(1f).padding(end = 6.dp), lines = 2)
                listOf(
                    Triple(data.fresh.toString(), Fresh, "new"),
                    Triple(data.learn.toString(), Learn, "learn"),
                    Triple(data.due, Due, "due"),
                ).forEach { (n, color, label) ->
                    Row(
                        Modifier.padding(horizontal = if (wide) 6.dp else 3.dp).semantics(mergeDescendants = true) {
                            contentDescription = "$n $label"
                        },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Spacer(Modifier.size(if (wide) 7.dp else 5.dp).background(color, CircleShape))
                        Type(" $n", if (wide) 13 else 11, Ink)
                        if (wide) Type(" $label", 12, Faint)
                    }
                }
                IconAction(Mark.Edit, "Edit", action = edit)
            }
        }
    }
}

// Keep AnkiDroid's menu presenter and move the native actions to its overflow.
// The header leaves the final 48 dp for that menu, including its touch target.
internal fun Activity.installRecallHeader(
    toolbar: Toolbar,
    data: State<ReviewInfo>,
    back: () -> Unit,
    edit: () -> Unit,
) {
    val parent = findViewById<FrameLayout>(R.id.toolbar_container)
    parent.setBackgroundColor(PAPER)
    toolbar.setBackgroundColor(PAPER)
    toolbar.setTitleTextColor(android.graphics.Color.TRANSPARENT)
    toolbar.setSubtitleTextColor(android.graphics.Color.TRANSPARENT)
    toolbar.overflowIcon?.mutate()?.setTint(DIM)
    val params = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    params.marginEnd = (48 * resources.displayMetrics.density).toInt()
    parent.addView(
        ComposeView(this).apply {
            id = R.id.recall_review
            setContent { RecallHeader(data.value, back, edit) }
        },
        params,
    )
    findViewById<View>(R.id.top_bar).visibility = View.GONE
    findViewById<View>(R.id.answer_options_layout).setBackgroundColor(PAPER)
    val reveal = findViewById<FrameLayout>(R.id.flashcard_layout_flip)
    reveal.background = recallRipple()
    (reveal.getChildAt(0) as? TextView)?.apply {
        setTextColor(DIM)
        isAllCaps = false
        textSize = 14f
        setBackgroundColor(PAPER)
    }
}

private fun recallRipple() =
    RippleDrawable(
        ColorStateList.valueOf(0x24eceae2),
        PAPER.toDrawable(),
        null,
    )

// These are the existing grading controls: keep the original listeners, debounce,
// automatic answer logic, keyboard bindings and Android accessibility names.
internal fun Activity.styleIntervals(intervals: Boolean) {
    val layouts = listOf(R.id.flashcard_layout_ease1, R.id.flashcard_layout_ease2, R.id.flashcard_layout_ease3, R.id.flashcard_layout_ease4)
    val names = listOf(R.id.ease1, R.id.ease2, R.id.ease3, R.id.ease4)
    val times = listOf(R.id.nextTime1, R.id.nextTime2, R.id.nextTime3, R.id.nextTime4)
    val colors = listOf(0xffe07466, 0xffd4a35d, 0xff79b69b, 0xff6fa9d8)
    layouts.forEachIndexed { index, id ->
        val container = findViewById<LinearLayout>(id)
        val name = findViewById<TextView>(names[index])
        val time = findViewById<TextView>(times[index])
        val useTime = intervals && time.text.isNotBlank()
        container.background = recallRipple()
        container.gravity = Gravity.CENTER
        container.contentDescription = if (useTime) "${name.text}, ${time.text}" else name.text
        name.visibility = if (useTime) View.GONE else View.VISIBLE
        time.visibility = if (useTime) View.VISIBLE else View.GONE
        val label = if (useTime) time else name
        label.textSize = 15f
        label.gravity = Gravity.CENTER
        label.isAllCaps = false
        label.setTextColor(colors[index].toInt())
    }
}

private const val RECALL_CSS = """
<style id="recall-card">
html, body { background: #0b0c0f !important; color: #eceae2 !important; margin: 0 !important; padding: 0 !important; }
body, body.card, #qa, #qa.card {
  font-family: ui-serif, "New York", "Hoefler Text", "Iowan Old Style", Charter, Georgia, serif !important;
  color: #eceae2 !important; line-height: 1.5 !important; text-align: center;
  font-size: clamp(22px,3.8vw,28px) !important; letter-spacing: -.005em;
}
#qa {
  display:block; box-sizing:border-box; width:100%; max-width:680px;
  margin:0 auto; padding:clamp(24px,6vh,48px) clamp(18px,5vw,32px) 32px;
  overflow-wrap:anywhere; background:transparent !important;
}
#qa > *, #qa img, #qa video { max-width:100%; }
#qa img, #qa video { height:auto; }
#qa hr { border:0 !important; height:1px !important; background:rgba(236,234,226,.09) !important; }
#qa hr#answer { display:block; width:70%; max-width:320px; background:rgba(236,234,226,.18) !important; margin:32px auto 28px !important; }
#qa a { color:#8bb0e6; }
#qa .cloze { color:#8bb0e6; }
@media (max-height: 380px) { #qa { padding-top:14px; } #qa hr#answer { margin:16px auto !important; } }
</style>
"""

internal fun recallDocument(html: String): String {
    val end = html.indexOf("</head>", ignoreCase = true)
    return if (end < 0) RECALL_CSS + html else html.substring(0, end) + RECALL_CSS + html.substring(end)
}
