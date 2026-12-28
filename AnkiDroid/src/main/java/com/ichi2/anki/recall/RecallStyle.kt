// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from Anki Design, Noah Lloyd Robson (MIT). See RECALL-NOTICES.md.
package com.ichi2.anki.recall

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ichi2.anki.R

internal val Paper = Color(0xff0b0c0f)
internal val Panel = Color(0xff121319)
internal val Ink = Color(0xffeceae2)
internal val Dim = Color(0xff9b978a)
internal val Faint = Color(0xff837f73)
internal val Line = Ink.copy(alpha = .09f)
internal val Due = Color(0xff79b69b)
internal val Fresh = Color(0xff8bb0e6)
internal val Learn = Color(0xffd7a76c)
internal val Ember = Color(0xffdc533d)

@Composable
internal fun Type(
    text: String,
    size: Int = 14,
    color: Color = Ink,
    modifier: Modifier = Modifier,
    weight: FontWeight = FontWeight.Normal,
    serif: Boolean = false,
    tracking: Float = 0f,
    lines: Int = 1,
) {
    BasicText(
        text,
        modifier,
        style =
            TextStyle(
                color = color,
                fontSize = size.sp,
                fontWeight = weight,
                fontFamily = if (serif) FontFamily.Serif else FontFamily.SansSerif,
                letterSpacing = tracking.sp,
                fontFeatureSettings = "tnum",
            ),
        maxLines = lines,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
internal fun Wordmark() {
    val script = remember { FontFamily(Font(R.font.recall_architects)) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Type("anki", 20, weight = FontWeight.SemiBold, tracking = -.4f)
        Type(".", 20, Color(0xffc84431), weight = FontWeight.Bold)
        val angles = listOf(-3f, -1f, 1f, 3f, -2f, 0f)
        val heights = listOf(23, 24, 24, 23, 24, 23)
        "DESIGN".forEachIndexed { i, c ->
            BasicText(
                c.toString(),
                Modifier.rotate(angles[i]),
                style = TextStyle(fontFamily = script, fontSize = heights[i].sp, color = Ink, letterSpacing = (-1).sp),
            )
        }
    }
}

internal enum class Mark(
    val data: String,
) {
    Decks("M3 7l9-4 9 4-9 4-9-4z M3 12l9 4 9-4 M3 17l9 4 9-4"),
    Add("M12 5v14 M5 12h14"),
    Browse("M17.5 11a6.5 6.5 0 1 1-13 0a6.5 6.5 0 1 1 13 0 M20 20l-4.3-4.3"),
    Stats("M4 19V9 M10 19V5 M16 19v-8 M22 19h-22"),
    Import("M12 4v12 M6 10l6-6 6 6 M4 20h16"),
    Sync("M21 12a9 9 0 1 1-3-6.7 M21 4v5h-5"),
    Settings(
        "M15 12a3 3 0 1 1-6 0a3 3 0 1 1 6 0 M19.4 15a1.6 1.6 0 0 0 .3 1.8l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a" +
            "1.6 1.6 0 0 0-1.8-.3 1.6 1.6 0 0 0-1 1.5V21a2 2 0 0 1-4 0v-.1a1.6 1.6 0 0 0-1-1.5 1.6 1.6 0 0 0" +
            "-1.8.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.6 1.6 0 0 0 .3-1.8 1.6 1.6 0 0 0-1.5-1H3a2 2 0 0 1 0-4h." +
            "1a1.6 1.6 0 0 0 1.5-1 1.6 1.6 0 0 0-.3-1.8l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.6 1.6 0 0 0 1.8.3h0a" +
            "1.6 1.6 0 0 0 1-1.5V3a2 2 0 0 1 4 0v.1a1.6 1.6 0 0 0 1 1.5h0a1.6 1.6 0 0 0 1.8-.3l.1-.1a2 2 0 1" +
            " 1 2.8 2.8l-.1.1a1.6 1.6 0 0 0-.3 1.8v0a1.6 1.6 0 0 0 1.5 1H21a2 2 0 0 1 0 4h-.1a1.6 1.6 0 0 0-" +
            "1.5 1z",
    ),
    Fold("M9 6l6 6-6 6"),
    Back("M15 6l-6 6 6 6"),
    Menu("M3 6h18 M3 12h18 M3 18h18"),
    Close("M6 6l12 12 M18 6L6 18"),
    Edit("M4 20l4-1L21 6l-3-3L5 16z M14 7l3 3 M12 21h9"),
    More("M4 12h1 M11.5 12h1 M19 12h1"),
    Fire(
        "M12.963 2.286a.75.75 0 0 0-1.071-.136 9.742 9.742 0 0 0-3.539 6.177A7.547 7.547 0 0 1 6.648 6.6" +
            "1a.75.75 0 0 0-1.152-.082A9 9 0 1 0 15.68 4.534a7.46 7.46 0 0 1-2.717-2.248zM15.75 14.25a3.75 3" +
            ".75 0 1 1-7.313-1.172c.628.465 1.35.81 2.133 1A5.99 5.99 0 0 1 12.366 10.4a3.75 3.75 0 0 1 3.38" +
            "4 3.85z",
    ),
}

@Composable
internal fun Glyph(
    mark: Mark,
    color: Color = Dim,
    size: Int = 16,
    angle: Float = 0f,
) {
    val path =
        remember(mark) {
            PathParser().parsePathString(mark.data).toPath().apply { fillType = PathFillType.EvenOdd }
        }
    Canvas(Modifier.size(size.dp).rotate(angle)) {
        scale(this.size.width / 24f, pivot = androidx.compose.ui.geometry.Offset.Zero) {
            drawPath(
                path,
                color,
                style = if (mark == Mark.Fire) Fill else Stroke(1.65f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}
