// SPDX-License-Identifier: GPL-3.0-or-later
package com.ichi2.anki.recall

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ichi2.anki.deckpicker.DisplayDeckNode

internal data class LedgerDeck(
    val id: Long,
    val name: String,
    val depth: Int,
    val expandable: Boolean,
    val collapsed: Boolean,
    val fresh: Int,
    val learn: Int,
    val due: Int,
)

internal fun DisplayDeckNode.ledgerDeck() =
    LedgerDeck(did, lastDeckNameComponent, depth, canCollapse, collapsed, newCount, lrnCount, revCount)

internal enum class Destination(
    val label: String,
    val mark: Mark,
) {
    Decks("Decks", Mark.Decks),
    Add("Add", Mark.Add),
    Browse("Browse", Mark.Browse),
    Stats("Stats", Mark.Stats),
    New("New deck", Mark.Add),
    Import("Import file", Mark.Import),
    Classic("More", Mark.More),
    Sync("Sync", Mark.Sync),
    Settings("Settings", Mark.Settings),
}

internal class LedgerActions(
    val study: (Long) -> Unit,
    val expand: (Long) -> Unit,
    val options: (Long) -> Unit,
    val search: (String) -> Unit,
    val navigate: (Destination) -> Unit,
)

@Composable
internal fun RecallHome(
    decks: List<LedgerDeck>,
    totals: List<Int>,
    history: RecallHistory?,
    initialSearch: String,
    actions: LedgerActions,
) {
    var drawer by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf(initialSearch) }
    val list = rememberLazyListState()
    val focus = LocalFocusManager.current

    fun search(value: String) {
        query = value
        actions.search(value)
    }

    fun go(dest: Destination) {
        drawer = false
        focus.clearFocus()
        if (dest == Destination.Decks || dest == Destination.Classic) search("")
        actions.navigate(dest)
    }
    BackHandler(drawer || query.isNotEmpty()) {
        if (drawer) drawer = false else search("")
        focus.clearFocus()
    }
    LaunchedEffect(query) {
        if (query.isNotEmpty()) list.scrollToItem(0)
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(Paper).safeDrawingPadding()) {
        val spread = maxWidth >= 600.dp
        val side = (maxWidth * .225f).coerceIn(178.dp, 264.dp)
        val compact = maxHeight < 790.dp
        val gutter = if (spread) (maxWidth * .063f).coerceIn(24.dp, 78.dp) else 16.dp
        LaunchedEffect(spread) { if (spread) drawer = false }
        Row(Modifier.fillMaxSize()) {
            if (spread) {
                Sidebar(Modifier.width(side), totals, query, compact, ::search, ::go)
                Spacer(Modifier.fillMaxHeight().width(1.dp).background(Line))
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                if (!spread) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 4.dp).height(58.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconAction(Mark.Menu, "Menu") { drawer = true }
                        Wordmark()
                        Spacer(Modifier.weight(1f))
                        IconAction(Mark.Add, "Add") { go(Destination.Add) }
                        IconAction(Mark.Sync, "Sync") { go(Destination.Sync) }
                    }
                    Rule()
                    if (query.isNotEmpty()) {
                        Row(Modifier.padding(start = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                            Type(query, 14, Dim, Modifier.weight(1f))
                            IconAction(Mark.Close, "Clear search") { search("") }
                        }
                    }
                }
                val hero = decks.firstOrNull()?.takeIf { query.isEmpty() && decks.count { it.depth == 0 } == 1 }
                LazyColumn(
                    state = list,
                    modifier = Modifier.widthIn(max = 784.dp).fillMaxHeight().fillMaxWidth(),
                    contentPadding =
                        PaddingValues(
                            horizontal = gutter,
                            vertical = if (spread && !compact) 32.dp else 18.dp,
                        ),
                ) {
                    if (decks.isEmpty()) {
                        item {
                            Column(Modifier.fillMaxWidth().padding(vertical = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                if (query.isEmpty()) {
                                    Type("New deck", 26, Ink, Modifier.clickable { go(Destination.New) }.padding(12.dp), serif = true)
                                    Type("Import file", 14, Dim, Modifier.clickable { go(Destination.Import) }.padding(14.dp))
                                } else {
                                    Type("No matching decks", 16, Dim)
                                }
                            }
                        }
                    }
                    items(decks, key = { it.id }) { d ->
                        if (d == hero) SingleDeck(d, actions) else DeckRow(d, actions, dense = spread)
                    }
                    if (history != null && query.isEmpty()) {
                        item(key = "practice") {
                            Spacer(Modifier.height(if (compact) 18.dp else 38.dp))
                            Practice(history, compact = spread && compact)
                        }
                    }
                }
            }
        }
        if (drawer && !spread) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .62f)).clickable { drawer = false })
            Sidebar(Modifier.width(268.dp).background(Paper), totals, query, compact, ::search, ::go)
        }
    }
}

@Composable
internal fun IconAction(
    mark: Mark,
    name: String,
    angle: Float = 0f,
    action: () -> Unit,
) {
    Box(
        Modifier.size(48.dp).semantics { contentDescription = name }.clickable(role = Role.Button, onClick = action),
        contentAlignment = Alignment.Center,
    ) { Glyph(mark, Dim, 18, angle) }
}

@Composable
private fun Rule() = Spacer(Modifier.fillMaxWidth().height(1.dp).background(Line))

@Composable
private fun Sidebar(
    modifier: Modifier,
    totals: List<Int>,
    query: String,
    compact: Boolean,
    search: (String) -> Unit,
    go: (Destination) -> Unit,
) {
    val labels = listOf("DUE", "NEW", "LEARNING")
    val colors = listOf(Due, Fresh, Learn)
    val corner = RoundedCornerShape(7.dp)
    val gap = if (compact) 8.dp else 15.dp
    BoxWithConstraints(modifier.fillMaxHeight()) {
        val height = maxHeight
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = height)
                .padding(horizontal = 14.dp, vertical = gap),
        ) {
            Box(Modifier.padding(start = 5.dp, bottom = gap)) { Wordmark() }
            Rule()
            Spacer(Modifier.height(gap))
            labels.forEachIndexed { index, label ->
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 24.dp).padding(horizontal = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Type(label, 10, Faint, weight = FontWeight.SemiBold, tracking = 1.35f)
                    Type(totals[index].toString(), 15, colors[index], weight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.height(gap))
            Rule()
            Spacer(Modifier.height(gap))
            BasicTextField(
                value = query,
                onValueChange = search,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .background(Panel, corner)
                        .border(1.dp, Line, corner)
                        .semantics { contentDescription = "Search decks" },
                singleLine = true,
                textStyle = TextStyle(color = Ink, fontSize = 13.sp),
                cursorBrush = SolidColor(Ink),
                decorationBox = { input ->
                    Row(Modifier.heightIn(min = 39.dp).padding(start = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                        Glyph(Mark.Browse, Faint, 14)
                        Box(Modifier.padding(start = 7.dp).weight(1f)) {
                            if (query.isEmpty()) Type("Search anything…", 12, Faint)
                            input()
                        }
                        if (query.isNotEmpty()) {
                            Box(Modifier.size(34.dp).clickable { search("") }, contentAlignment = Alignment.Center) {
                                Glyph(Mark.Close, Dim, 14)
                            }
                        }
                    }
                },
            )
            Spacer(Modifier.height(gap))
            Destination.entries.forEach { dest ->
                if (dest == Destination.New || dest == Destination.Sync) {
                    Spacer(Modifier.height(gap))
                    Rule()
                    Spacer(Modifier.height(gap))
                }
                val active = dest == Destination.Decks
                val color =
                    when (dest) {
                        Destination.Decks -> Ink
                        Destination.New, Destination.Import, Destination.Classic -> Faint
                        else -> Dim
                    }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(corner)
                        .background(if (active) Ink.copy(alpha = .035f) else Paper)
                        .clickable(role = Role.Button) { go(dest) }
                        .heightIn(min = if (compact) 40.dp else 44.dp)
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(11.dp),
                ) {
                    Glyph(dest.mark, if (active) Ink else Faint, 15)
                    Type(dest.label, 13, color, weight = if (active) FontWeight.Medium else FontWeight.Normal)
                }
                if (dest == Destination.Classic) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun DeckRow(
    deck: LedgerDeck,
    actions: LedgerActions,
    dense: Boolean,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .combinedClickable(onClick = { actions.study(deck.id) }, onLongClick = { actions.options(deck.id) })
            .heightIn(min = if (dense) 33.dp else 48.dp)
            .padding(start = (deck.depth.coerceIn(0, 3) * 16).dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (deck.expandable) {
            IconAction(Mark.Fold, if (deck.collapsed) "Expand" else "Collapse", if (deck.collapsed) 0f else 90f) {
                actions.expand(deck.id)
            }
        } else {
            Spacer(Modifier.width(if (deck.depth == 0) 12.dp else 40.dp))
        }
        Type(deck.name, if (dense) 14 else 15, if (deck.depth == 0) Ink else Dim, Modifier.weight(1f).padding(end = 4.dp), lines = 2)
        listOf(deck.fresh to Fresh, deck.learn to Learn, deck.due to Due).forEach { (count, color) ->
            Box(Modifier.widthIn(min = if (dense) 38.dp else 34.dp).padding(horizontal = 3.dp), contentAlignment = Alignment.CenterEnd) {
                Type(count.toString(), 13, if (count > 0) color else Faint)
            }
        }
    }
}

@Composable
private fun SingleDeck(
    d: LedgerDeck,
    actions: LedgerActions,
) {
    Column(Modifier.fillMaxWidth().padding(bottom = 14.dp)) {
        Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (d.expandable) {
                IconAction(Mark.Fold, if (d.collapsed) "Expand" else "Collapse", if (d.collapsed) 0f else 90f) {
                    actions.expand(d.id)
                }
            }
            Type(d.name, 21, Ink, Modifier.weight(1f).clickable { actions.study(d.id) }.padding(vertical = 10.dp), serif = true, lines = 2)
            IconAction(Mark.Settings, "Deck options") { actions.options(d.id) }
        }
        val shape = RoundedCornerShape(16.dp)
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(Panel)
                .border(1.dp, Line, shape)
                .combinedClickable(onClick = { actions.study(d.id) }, onLongClick = { actions.options(d.id) }),
        ) {
            val large = maxWidth >= 440.dp
            Row(Modifier.fillMaxWidth().padding(vertical = if (large) 30.dp else 22.dp)) {
                listOf(
                    Triple(d.due, Due, "DUE"),
                    Triple(d.fresh, Fresh, "NEW"),
                    Triple(d.learn, Learn, "LEARN"),
                ).forEach { (n, color, label) ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Type(
                            n.toString(),
                            if (large) {
                                46
                            } else if (n >= 1000) {
                                26
                            } else {
                                36
                            },
                            color,
                            weight = FontWeight.Medium,
                            tracking = -1f,
                        )
                        Type(label, 10, Dim, Modifier.padding(top = 5.dp), weight = FontWeight.SemiBold, tracking = 1.4f)
                    }
                }
            }
        }
    }
}
