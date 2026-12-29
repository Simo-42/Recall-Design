// SPDX-License-Identifier: GPL-3.0-or-later
package com.ichi2.anki.recall

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.min

@Composable
internal fun Practice(
    data: RecallHistory,
    compact: Boolean,
) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (data.hours.isNotEmpty()) Today(data, compact)
        val color = if (data.streak > 0) Ember else Faint
        val top = if (compact) 14.dp else 24.dp
        val bottom = if (compact) 12.dp else 22.dp
        Row(
            Modifier.padding(top = top, bottom = bottom).semantics(mergeDescendants = true) {
                contentDescription = "${data.streak} day streak"
            },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Glyph(Mark.Fire, color, 31)
            Type(NumberFormat.getIntegerInstance(Locale.US).format(data.streak), 32, color, weight = FontWeight.Bold, tracking = -1f)
        }
        CalendarGrid(data)
    }
}

@Composable
private fun Today(
    data: RecallHistory,
    compact: Boolean,
) {
    val shape = RoundedCornerShape(14.dp)
    val peak = data.hours.max().coerceAtLeast(1)
    var selected by remember(data) { mutableIntStateOf(-1) }
    BoxWithConstraints(Modifier.fillMaxWidth().background(Panel, shape).border(1.dp, Line, shape)) {
        val tight = maxWidth < 390.dp
        val w = if (tight) 16.dp else 24.dp
        val unit = if (tight) 9 else 10
        val number =
            when {
                tight -> 24
                compact -> 26
                else -> 30
            }
        val fit = (maxWidth - w * 2) / data.hours.size
        val barHeight = if (compact) 46f else 54f
        Column(Modifier.padding(horizontal = w, vertical = if (compact) 12.dp else 17.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Type(data.hours.sum().toString(), number, Ink, serif = true)
                Type(" CARDS   ·   ", unit, Faint, weight = FontWeight.SemiBold, tracking = 1.25f)
                Type(data.minutes.toString(), number, Ink, serif = true)
                Type(" MIN", unit, Faint, weight = FontWeight.SemiBold, tracking = 1.25f)
            }
            Row(
                Modifier.fillMaxWidth().height(if (compact) 70.dp else 80.dp).pointerInput(data) {
                    detectTapGestures { point ->
                        val index = (point.x / size.width * data.hours.size).toInt().coerceIn(data.hours.indices)
                        selected = if (index == selected) -1 else index
                    }
                },
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy((fit * .18f).coerceIn(2.dp, 9.dp), Alignment.CenterHorizontally),
            ) {
                data.hours.forEachIndexed { index, count ->
                    Column(
                        Modifier.weight(1f, fill = false).widthIn(max = 52.dp).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (count > 0 && fit > 18.dp) Type(count.toString(), 9, Dim, Modifier.padding(bottom = 3.dp))
                        Spacer(
                            Modifier
                                .fillMaxWidth(if (count > 0) 1f else .62f)
                                .height(if (count > 0) (barHeight * count / peak).coerceAtLeast(3f).dp else 3.dp)
                                .background(
                                    when {
                                        index == selected -> Ink
                                        count > 0 -> Ember
                                        else -> Ink.copy(alpha = .18f)
                                    },
                                    RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp),
                                ),
                        )
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                if (selected >= 0) {
                    Type("${(data.firstHour + selected) % 24}:00   ·   ${data.hours[selected]} CARDS", 10, Dim)
                } else if (data.hours.size > 1) {
                    Type("${data.firstHour}:00", 9, Faint, tracking = 1f)
                }
                Type("NOW", 9, Dim, tracking = 1.25f)
            }
        }
    }
}

@Composable
private fun CalendarGrid(data: RecallHistory) {
    val end = data.today.plusDays(((7 - data.today.dayOfWeek.value) % 7).toLong())
    val start = end.minusDays(370)
    val peak =
        remember(data) {
            data.days
                .filterKeys { !it.isBefore(start) }
                .values
                .maxOrNull()
                ?.coerceAtLeast(1) ?: 1
        }
    val months = remember { DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH) }
    val shades = listOf(Line, Color(0xff492521), Color(0xff743027), Color(0xffa63e2e), Ember)
    var selected by remember(data) { mutableStateOf<LocalDate?>(null) }
    val scroll = rememberScrollState()
    val paint =
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xff9b978a.toInt()
            textSize = with(LocalDensity.current) { 9.sp.toPx() }
        }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val minimum = if (maxWidth >= 345.dp) 6.dp else 10.dp
        val step = ((maxWidth - 26.dp) / 53).coerceIn(minimum, 14.dp)
        val height = step * 7 + 21.dp
        LaunchedEffect(scroll.maxValue) {
            if (scroll.maxValue != Int.MAX_VALUE) scroll.scrollTo(scroll.maxValue)
        }
        Row(Modifier.align(Alignment.TopCenter)) {
            Canvas(Modifier.size(26.dp, height)) {
                listOf("Mon", "Wed", "Fri").forEachIndexed { i, label ->
                    drawContext.canvas.nativeCanvas.drawText(label, 0f, 20.dp.toPx() + (i * 2 + .75f) * step.toPx(), paint)
                }
            }
            Box(Modifier.horizontalScroll(scroll)) {
                Canvas(
                    Modifier
                        .size(step * 53, height)
                        .semantics {
                            contentDescription = "Reviews over 53 weeks, ${data.days[data.today] ?: 0} today"
                        }.pointerInput(start, step) {
                            detectTapGestures { point ->
                                val x = (point.x / step.toPx()).toInt()
                                val y = ((point.y - 20.dp.toPx()) / step.toPx()).toInt()
                                val date = start.plusDays((x * 7 + y).toLong())
                                selected = date.takeIf { y in 0..6 && it <= data.today && it != selected }
                            }
                        },
                ) {
                    val pitch = step.toPx()
                    val cell = pitch * .81f
                    val radius = CornerRadius(cell * .23f)
                    for (week in 0..52) {
                        val monday = start.plusDays(week * 7L)
                        if (monday.dayOfMonth <= 7 && week < 50 && week * pitch >= scroll.value) {
                            drawContext.canvas.nativeCanvas.drawText(monday.format(months), week * pitch, 13.dp.toPx(), paint)
                        }
                        for (row in 0..6) {
                            val date = monday.plusDays(row.toLong())
                            if (date > data.today) break
                            val count = data.days[date] ?: 0
                            val level = if (count == 0) 0 else min(4, 1 + (count.toFloat() / peak * 4).toInt())
                            drawRoundRect(
                                if (date == selected) Ink else shades[level],
                                Offset(week * pitch, 20.dp.toPx() + row * pitch),
                                Size(cell, cell),
                                radius,
                            )
                        }
                    }
                }
            }
        }
    }
    selected?.let { Type("$it   ·   ${data.days[it] ?: 0} cards", 12, Dim, Modifier.padding(top = 10.dp)) }
}
