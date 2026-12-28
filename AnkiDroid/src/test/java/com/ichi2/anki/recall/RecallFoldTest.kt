// SPDX-License-Identifier: GPL-3.0-or-later
package com.ichi2.anki.recall

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.ichi2.anki.ComposeScreenshotTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.annotation.Config
import java.time.LocalDate

class RecallFoldTest : ComposeScreenshotTest() {
    private val today = LocalDate.of(2026, 8, 8)
    private val data =
        RecallHistory(
            today,
            (0L..370L).associate { today.minusDays(it) to (it * 17 % 81 + 1).toInt() },
            listOf(22, 45, 73, 58, 27, 0, 35, 54, 41, 15, 26, 48, 36, 17),
            7,
            78,
        )
    private val decks =
        listOf(
            LedgerDeck(1, "Languages", 0, true, false, 26, 7, 198),
            LedgerDeck(2, "French — Top words", 1, false, false, 5, 1, 31),
            LedgerDeck(3, "Japanese — JLPT N5", 1, false, false, 8, 2, 57),
            LedgerDeck(4, "Spanish — Top words", 1, false, false, 13, 4, 110),
            LedgerDeck(5, "Medicine", 0, true, false, 19, 5, 151),
            LedgerDeck(6, "Anatomy — Bones", 1, false, false, 4, 1, 28),
            LedgerDeck(7, "Pathology & Clinical", 1, false, false, 10, 3, 82),
            LedgerDeck(8, "Pharmacology", 1, false, false, 5, 1, 41),
            LedgerDeck(9, "Science", 0, true, false, 8, 2, 63),
            LedgerDeck(10, "Chemistry — Constants & Laws", 1, false, false, 3, 1, 25),
            LedgerDeck(11, "Periodic Table", 1, false, false, 5, 1, 38),
        )
    private var selected = -1L
    private var action: Destination? = null
    private val actions = LedgerActions({ selected = it }, {}, {}, {}, { action = it })

    @Test
    @Config(qualifiers = "w840dp-h760dp-land-mdpi")
    fun passport() {
        capture("passport", beforeCapture = {
            composeRule.onNodeWithText("Decks").assertIsDisplayed()
            composeRule.onNodeWithContentDescription("Menu").assertDoesNotExist()
            val grid = composeRule.onNodeWithContentDescription("Reviews over 53 weeks", substring = true)
            val bounds = grid.getUnclippedBoundsInRoot()
            assertTrue("The whole calendar should fit on the passport screen", bounds.bottom <= 760.dp && bounds.right <= 840.dp)
            composeRule.onNodeWithText("Languages").performClick()
            assertEquals(1L, selected)
        }) {
            RecallHome(decks, listOf(412, 53, 14), data, "", actions)
        }
    }

    @Test
    @Config(qualifiers = "w720dp-h820dp-mdpi")
    fun innerPortrait() {
        capture("inner", beforeCapture = {
            composeRule.onNodeWithText("LEARNING").assertIsDisplayed()
            composeRule.onNodeWithText("Languages").assertIsDisplayed()
        }) {
            RecallHome(decks.take(4), listOf(198, 26, 7), data, "", actions)
        }
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp-mdpi")
    fun cover() {
        capture("cover", beforeCapture = {
            composeRule.onNodeWithText("Decks").assertDoesNotExist()
            composeRule.onNodeWithContentDescription("Menu").performClick()
            composeRule.onNodeWithText("Browse").performClick()
            assertEquals(Destination.Browse, action)
            composeRule.onNodeWithContentDescription("Menu").assertIsDisplayed()
        }) {
            RecallHome(decks.take(4), listOf(198, 26, 7), data, "", actions)
        }
    }

    @Test
    @Config(qualifiers = "w840dp-h760dp-land-mdpi")
    fun resizeInPlace() {
        val width = mutableIntStateOf(360)
        capture("reopened", beforeCapture = {
            composeRule.onNodeWithContentDescription("Menu").assertIsDisplayed()
            composeRule.runOnIdle { width.intValue = 720 }
            composeRule.onNodeWithText("Decks").assertIsDisplayed()
            composeRule.runOnIdle { width.intValue = 360 }
            composeRule.onNodeWithContentDescription("Menu").assertIsDisplayed()
            composeRule.runOnIdle { width.intValue = 840 }
            composeRule.onNodeWithText("Decks").assertIsDisplayed()
            composeRule.onNodeWithText("Languages").performClick()
            assertEquals(1L, selected)
        }) {
            Box(Modifier.width(width.intValue.dp).fillMaxHeight()) {
                RecallHome(decks.take(4), listOf(198, 26, 7), data, "", actions)
            }
        }
    }

    @Test
    @Config(qualifiers = "w720dp-h820dp-mdpi")
    fun reader() {
        capture("review", beforeCapture = {
            composeRule.onNodeWithContentDescription("Edit").performClick()
            assertEquals(Destination.Add, action)
            assertTrue(recallDocument("<html><head></head><body>test</body></html>").contains("</style>\n</head>"))
            assertEquals(371, data.streak)
            assertEquals(370, data.copy(days = data.days - today).streak)
            assertEquals(0, data.copy(days = emptyMap()).streak)
        }) {
            RecallHeader(ReviewInfo("Medicine::Pathology & Clinical", 10, 3, "82", .3f), {}, { action = Destination.Add })
        }
    }
}
