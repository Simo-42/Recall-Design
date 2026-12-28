// SPDX-License-Identifier: GPL-3.0-or-later
package com.ichi2.anki.recall

import com.ichi2.anki.common.time.TimeManager
import com.ichi2.anki.libanki.Collection
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

internal data class RecallHistory(
    val today: LocalDate,
    val days: Map<LocalDate, Int>,
    val hours: List<Int>,
    val firstHour: Int,
    val minutes: Long,
) {
    val streak: Int
        get() {
            var day = if (today in days) today else today.minusDays(1)
            var count = 0
            while ((days[day] ?: 0) > 0) {
                count++
                day = day.minusDays(1)
            }
            return count
        }
}

// Use Anki's rollover and the device zone, including 23/25-hour days.
// Group prior reviews by local study date. Only the current day needs per-review times.
internal fun Collection.recallHistory(): RecallHistory {
    val zone = ZoneId.systemDefault()
    val cutoff = Instant.ofEpochSecond(sched.dayCutoff).atZone(zone)
    val start = cutoff.minusDays(1)
    val today = start.toLocalDate()
    val days = mutableMapOf<LocalDate, Int>()
    val hours = IntArray(26)
    val midnight = start.toInstant().toEpochMilli()
    var duration = 0L
    val current = ((TimeManager.time.intTimeMS() - midnight) / 3600000L).toInt().coerceIn(0, hours.lastIndex)
    // Local SQL time buckets avoid loading the entire revlog into memory.
    db
        .query(
            "SELECT strftime('%Y-%m-%d',id/1000,'unixepoch','localtime',?), count(*) " +
                "FROM revlog WHERE ease > 0 AND id < ? GROUP BY 1",
            "-${start.hour} hours",
            midnight,
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val value = cursor.getString(0) ?: continue
                days[LocalDate.parse(value)] = cursor.getInt(1)
            }
        }
    db
        .query(
            "SELECT id, time FROM revlog WHERE ease > 0 AND id >= ? AND id < ?",
            midnight,
            cutoff.toInstant().toEpochMilli(),
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val i = ((cursor.getLong(0) - midnight) / 3600000L).toInt().coerceIn(0, current)
                hours[i]++
                duration += cursor.getLong(1)
            }
        }
    val first = hours.indexOfFirst { it != 0 }
    if (first < 0) return RecallHistory(today, days, emptyList(), 0, 0)
    val visible = hours.slice(first..current)
    days[today] = visible.sum()
    return RecallHistory(today, days, visible, start.plusHours(first.toLong()).hour, duration / 60000L)
}
