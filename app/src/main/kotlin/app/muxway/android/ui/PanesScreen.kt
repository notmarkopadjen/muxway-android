package app.muxway.android.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import app.muxway.android.AppModel
import app.muxway.android.MailTarget
import app.muxway.android.Naming
import app.muxway.android.Screen
import app.muxway.android.protocol.Desks
import app.muxway.android.protocol.Groups
import app.muxway.android.protocol.Lens
import app.muxway.android.protocol.Pane
import app.muxway.android.protocol.Cards
import app.muxway.android.protocol.AddMenu
import app.muxway.android.protocol.Keys
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.platform.LocalConfiguration
import app.muxway.android.protocol.Projects
import app.muxway.android.protocol.Colours
import androidx.compose.foundation.layout.heightIn
import kotlinx.coroutines.delay

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PanesScreen(model: AppModel) {
    val p = LocalPalette.current
    val now = ticker()
    val conns = model.connections
    val several = conns.size > 1
    // Panes that talked lately, from the listing: their rows are kept together and framed.
    val groups = remember(model.panes) { Groups.of(model.panes) }
    // The pick of a directory's colour, opened by a hold on a row's mark and directory: the hub and the path.
    var picking by remember { mutableStateOf<Pair<String, String>?>(null) }
    // A phone's width holds a directory's last segment; a tablet's or an unfolded screen's the last three.
    val narrow = LocalConfiguration.current.screenWidthDp < 600

    Column(Modifier.fillMaxSize().padding(4.dp)) {
        Frame("muxway", crumb = "panes") {
            InboxCount(model)
            MessagesCount(model)
            Btn(if (model.listing) "…" else "refresh", { model.refreshList() }, enabled = !model.listing)
            Btn("settings", { model.open(Screen.Connect) })
        }
        LazyColumn(Modifier.weight(1f)) {
            if (model.panes.isEmpty() && model.listError == null && !model.listing) {
                item { Text("  no pane is exposed to this token", color = p.dim, modifier = Modifier.padding(8.dp)) }
            }
            // Every hub, one under another; with several each has its own line and its own
            // trouble. A hub that did not answer shows the reason and nothing under it.
            for (c in conns) {
                val failed = c.listError != null
                val byHost = if (failed) emptyMap() else c.panes.groupBy { it.host }
                val offline = if (failed) emptyList() else c.hosts.filter { !it.online && it.name !in byHost }
                val quiet = if (failed) emptyList() else c.hosts.filter { it.online && it.name !in byHost }
                if (several) item(key = "hub:${c.id}") { HubRow(c.name, c.listError) }
                else c.listError?.let { item(key = "error:${c.id}") { Text("! $it", color = p.alert, modifier = Modifier.padding(4.dp)) } }
                // The desk, the view every client shares, at the top of the hub's panes: a tap opens it.
                if (!failed && model.hasDesk(c.id)) item(key = "desk:${c.id}") { DeskRow(model.deskOf(c.id)) { model.openDesk(c.id) } }
                for ((host, panes) in byHost) {
                    val starts = c.hosts.any { it.name == host && it.sessions }
                    item(key = "host:${c.id}:$host") {
                        Panel(host, Modifier.padding(vertical = 4.dp), actions = {
                            if (starts) Text("+ session · ", color = p.dim, maxLines = 1, modifier = Modifier.clickable { model.createError = null; model.naming = Naming(c.id, host) })
                            Text("online", color = p.dim, maxLines = 1)
                        }) {
                            // Inside the host the rows stand in the listing's order, window by window, and
                            // every row says its own directory: no group per directory, no heading. The
                            // directories of a host stand in one column, the last segment on a phone's width.
                            // `+ pane` belongs to the window: once, under its panes, when one is writable.
                            val column = Projects.column(panes, narrow)
                            val picks = model.picksColours(c.id)
                            for (window in Projects.windows(panes)) {
                                // The rows of a talk group side by side, inside one frame in the talk hue.
                                val pulled = Groups.pullTogether(window.panes, groups) { it.key }
                                for (run in Groups.runs(pulled, groups) { it.key }) {
                                    val rows: @Composable () -> Unit = {
                                        for (pane in run.rows) {
                                            val dir = pane.cwd?.takeIf { it.isNotEmpty() }?.let { Colours.normalise(it) }
                                            PaneRow(pane, model.status(pane, now), model.colourOf(pane), pane.key in model.selected,
                                                path = Projects.cell(dir, column, narrow),
                                                onDirHold = if (dir != null && picks) ({ picking = c.id to dir }) else null,
                                                onTap = { if (model.selected.isEmpty()) model.openPane(pane.key) else model.toggleSelected(pane.key) },
                                                onHold = { model.toggleSelected(pane.key) },
                                                onMail = { model.mailOpen = MailTarget(pane.key) })
                                        }
                                    }
                                    if (run.group != null) Column(Modifier.fillMaxWidth().border(1.dp, p.talk).testTag("group:${run.group}")) { rows() } else rows()
                                }
                                window.panes.firstOrNull { it.writable }?.let { source ->
                                    NewPaneRow(enabled = !model.creating) { model.newPane(source) }
                                }
                            }
                        }
                    }
                }
                for (h in quiet) {
                    item(key = "host:${c.id}:${h.name}") {
                        HostRow(h.name, "online · nothing exposed")
                        if (h.sessions) Text("  + session", color = p.dim, modifier = Modifier.clickable { model.createError = null; model.naming = Naming(c.id, h.name) }.padding(4.dp))
                    }
                }
                for (h in offline) item(key = "host:${c.id}:${h.name}") { HostRow(h.name, "offline") }
            }
            // The way to open a selection comes right after the list, not pinned to the screen's foot.
            if (model.selected.isNotEmpty()) item(key = "selection") { SelectionBar(model) }
        }
        // The status cards: one row under the list, scrolling sideways; the list keeps its height.
        val cards = remember(model.panes, now) { Cards.of(model.panes) { model.status(it, now) } }
        if (cards.isNotEmpty()) StatusCards(model, cards, now)
        // A word from the view that ended on the list: the last tile's pane is gone.
        model.told?.let { Text(" $it", color = p.dim, modifier = Modifier.padding(horizontal = 4.dp)) }
        LaunchedEffect(model.told) { if (model.told != null) { delay(4000); model.told = null } }
        Text(if (model.selected.isEmpty()) "  tap to open · hold to pick several" else "  ${model.selected.size}/4 · hold to pick more", color = p.dim, modifier = Modifier.padding(4.dp))
    }
    model.naming?.takeIf { it.into == null }?.let { SessionDialog(it, model) }
    picking?.let { (hub, dir) -> ColourPick(dir, model.pinOf(hub, dir), onPick = { model.pickColour(hub, dir, it); picking = null }) { picking = null } }
    if (model.inboxOpen) InboxSheet(model, now) { model.inboxOpen = false }
    if (model.messagesOpen) MessagesSheet(model) { model.messagesOpen = false }
    model.mailOpen?.let { MailSheet(model, it) { model.mailOpen = null } }
}

/** `▤ desk · 2 panes · row`: the hub's desk, the view its clients share; dim and still while it holds nothing. */
@Composable
private fun DeskRow(desk: app.muxway.android.protocol.Desk?, onTap: () -> Unit) {
    val p = LocalPalette.current
    val holds = Desks.holds(desk)
    Row(
        Modifier.fillMaxWidth().clickable(enabled = holds, onClick = onTap).padding(horizontal = 4.dp, vertical = 6.dp).testTag("desk-row"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("▤ ", color = if (holds) p.accent else p.faint, maxLines = 1)
        Text(Desks.words(desk), color = if (holds) p.ink else p.faint, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    Rule()
}

/** `═══ work ═══`, a hub's line over its hosts, with its trouble when it has any. */
@Composable
private fun HubRow(name: String, error: String?) {
    val p = LocalPalette.current
    Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 2.dp).testTag("hub:$name"), verticalAlignment = Alignment.CenterVertically) {
        Text("══ $name ", color = p.accent, maxLines = 1)
        Text("═".repeat(60), color = p.dim, maxLines = 1, overflow = TextOverflow.Clip, modifier = Modifier.weight(1f))
        error?.let { Text(" ! $it ══", color = p.alert, maxLines = 1, overflow = TextOverflow.Ellipsis) }
    }
}

/** `│  + pane`, dim, under the panes of a window where typing is allowed. */
@Composable
private fun NewPaneRow(enabled: Boolean, onTap: () -> Unit) {
    val p = LocalPalette.current
    Text("│  + pane", color = p.faint, maxLines = 1, modifier = Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = onTap).padding(horizontal = 4.dp, vertical = 6.dp))
    Rule()
}

/** The name of a session to start on a host: Enter or `start` asks the hub, back or `cancel` drops it. */
@Composable
internal fun SessionDialog(naming: Naming, model: AppModel) {
    val p = LocalPalette.current
    val host = naming.host
    var name by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    val start = { model.startSession(naming.hub, host, name, naming.into) }
    Dialog(onDismissRequest = { model.naming = null }) {
        Panel("+ session · $host", active = true) {
            Field("name", name, { name = it; model.createError = null }, hint = "a-z, 0-9, _ and -", focusRequester = focus, onEnter = start,
                keyboard = KeyboardOptions(imeAction = ImeAction.Done), actions = KeyboardActions(onDone = { start() }))
            Text(model.createError?.let { "! $it" } ?: "  the host's shell, in a new session", color = if (model.createError != null) p.alert else p.dim, maxLines = 1, modifier = Modifier.padding(bottom = 4.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Btn("cancel", { model.naming = null })
                Btn(if (model.creating) "…" else "start", start, enabled = !model.creating)
            }
        }
    }
    LaunchedEffect(host) { focus.requestFocus() }
}

/** `[clear] ………… [open N side by side]`, shown under the whole list while something is selected. */
@Composable
private fun SelectionBar(model: AppModel) {
    val n = model.selected.size
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Btn("clear", { model.selected.clear() })
        Btn(if (n == 1) "open" else "open $n side by side", { model.openSelected() })
    }
}

@Composable
private fun HostRow(name: String, state: String) {
    val p = LocalPalette.current
    Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("── $name ", color = if (state == "offline") p.dim else p.ink, maxLines = 1)
        Rule(Modifier.weight(1f))
        Text(" $state ──", color = p.dim, maxLines = 1)
    }
}

/**
 * `▌ ~/…/muxway * ⟳ name  place  word`: a pane's row. It starts with its directory's mark and the
 * directory ([path], the host's column wide), both in the directory's colour; a hold on them
 * ([onDirHold]) picks that directory's colour. A pane with no directory has a faint `│` and an
 * empty cell.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PaneRow(pane: Pane, status: Lens.Status, colour: String?, selected: Boolean, path: String, onDirHold: (() -> Unit)?, onTap: () -> Unit, onHold: () -> Unit, onMail: () -> Unit) {
    val p = LocalPalette.current
    val fg = if (selected) p.bg else p.ink
    val bg = if (selected) p.ink else p.bg
    Row(
        Modifier.fillMaxWidth().background(bg).combinedClickable(onClick = onTap, onLongClick = onHold).padding(horizontal = 4.dp, vertical = 6.dp).testTag("row:${pane.address}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val dim = if (selected) p.bg.copy(alpha = 0.7f) else p.dim
        val plain = LocalTextStyle.current.copy(shadow = null)
        if (pane.cwd.isNullOrEmpty()) {
            Text(if (path.isEmpty()) "│ " else "│ $path ", color = if (selected) dim else p.faint, maxLines = 1, softWrap = false, style = plain, modifier = Modifier.testTag("row-nodir"))
        } else {
            // A directory pinned to no colour keeps its mark, dim, so the pick can be opened again.
            val hue = p.dir(colour)
            Row(
                Modifier.then(if (onDirHold != null) Modifier.combinedClickable(onClick = onTap, onLongClick = onDirHold) else Modifier).testTag("row-dir"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("▌", color = if (selected) fg else hue ?: p.faint, maxLines = 1, style = plain, modifier = Modifier.testTag(if (hue != null) "dir:$colour" else "dir-none"))
                if (path.isNotEmpty()) Text(" $path", color = if (selected) fg else hue ?: fg, maxLines = 1, softWrap = false, style = if (hue == null) LocalTextStyle.current else plain, modifier = Modifier.testTag("row-path"))
                Text(" ", maxLines = 1)
            }
        }
        Text(if (pane.writable) "* " else "  ", color = fg)
        if (status != Lens.Status.QUIET) {
            // A turn that ended keeps its check in the full ink; working and later stay dim.
            Mark(status, pane.attention?.kind, if (selected) p.bg else if (status == Lens.Status.WAITING) p.attention else if (status == Lens.Status.DONE) p.ink else p.dim)
            Text(" ", maxLines = 1)
        }
        PaneName(pane, fg, dim, mail = if (selected) fg else null, onMail = onMail, modifier = Modifier.weight(1f, fill = false))
        Text("  ${pane.place}", color = dim, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Lens.word(status, pane.attention?.kind)?.let { w ->
            Text(" $w", color = if (selected) p.bg else if (status == Lens.Status.WAITING) p.attention else p.dim, maxLines = 1)
        }
        // What waits under a parked pane, dimmed after the word, as the header and the inbox show it.
        pane.attention?.kind?.takeIf { status == Lens.Status.LATER }?.let { kind ->
            Text(" · ${Lens.glyph(Lens.Status.WAITING, kind)} $kind", color = dim, maxLines = 1)
        }
    }
    Rule()
}

/**
 * The pick of a directory's colour: the twelve names in their hue, *as the path says* (the pin
 * taken away) and *no colour* (`none`). The path is shown whole, as text. Back leaves it.
 */
@Composable
private fun ColourPick(dir: String, pinned: String?, onPick: (String?) -> Unit, onClose: () -> Unit) {
    val p = LocalPalette.current
    Dialog(onDismissRequest = onClose) {
        Panel("colour", active = true) {
            Text(dir, color = p.dim, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(bottom = 4.dp))
            LazyColumn(Modifier.heightIn(max = 420.dp)) {
                item {
                    val own = Colours.ofPath(dir)
                    PickRow("▌ as the path says · $own", "path", p.dir(own) ?: p.ink, pinned == null) { onPick(null) }
                }
                items(Colours.NAMES) { name -> PickRow("▌ $name", name, p.dir(name) ?: p.ink, pinned == name) { onPick(name) } }
                item { PickRow("  no colour", Colours.NONE, p.ink, pinned == Colours.NONE) { onPick(Colours.NONE) } }
            }
            Btn("cancel", onClose)
        }
    }
}

@Composable
private fun PickRow(label: String, tag: String, colour: androidx.compose.ui.graphics.Color, chosen: Boolean, onTap: () -> Unit) {
    val p = LocalPalette.current
    Row(Modifier.fillMaxWidth().clickable(onClick = onTap).padding(horizontal = 4.dp, vertical = 6.dp).testTag("pick:$tag"), verticalAlignment = Alignment.CenterVertically) {
        Text(if (chosen) "● " else "  ", color = p.ink, maxLines = 1)
        Text(label, color = colour, maxLines = 1)
    }
}

/**
 * The status cards (the core's `docs/ui-guideline.md` §1.3): a card per status that has panes,
 * its heading the glyph, the word and the count, a row per pane under it. A tap on a card opens
 * its first four panes as tiles in an even split and replaces the view; a hold adds them after
 * the panes the desk holds, up to four; a tap on a row opens that pane alone.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StatusCards(model: AppModel, cards: List<Cards.Card>, now: Long) {
    val p = LocalPalette.current
    val wide = LocalConfiguration.current.screenWidthDp > LocalConfiguration.current.screenHeightDp
    fun open(card: Cards.Card, adding: Boolean) {
        val keys = card.panes.map { it.key }
        val held = if (!adding) emptyList() else card.panes.firstOrNull()?.hub?.let { hub -> Desks.panesOf(model.deskOf(hub) ?: return@let emptyList()).map { Keys.make(hub, it) } }.orEmpty()
        val o = Cards.opening(keys, held)
        if (o.keys.isEmpty()) return
        if (o.left > 0) model.told = "opened the first ${AddMenu.MAX_TILES}; not opened: " + card.panes.filter { it.key !in o.keys }.joinToString(", ") { it.tab }
        model.opening = AppModel.Opening(o.keys, Cards.even(o.keys.size, wide), null, emptyMap(), o.keys.first())
        model.open(Screen.View(o.keys))
    }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 4.dp).testTag("cards"), verticalAlignment = Alignment.Top) {
        for (card in cards) {
            val more = card.panes.size > AddMenu.MAX_TILES
            Column(
                Modifier.padding(end = 6.dp).widthIn(max = 260.dp).border(1.dp, if (card.kind == Cards.Kind.WAITING) p.ink else p.faint)
                    .combinedClickable(onClick = { open(card, false) }, onLongClick = { open(card, true) })
                    .padding(4.dp).testTag("card:${card.kind.word}"),
            ) {
                Text("${card.kind.glyph} ${card.kind.word} · ${card.panes.size}${if (more) " · opens the first ${AddMenu.MAX_TILES}" else ""}", color = if (card.kind == Cards.Kind.WAITING) p.bright else p.ink, maxLines = 1)
                for (pane in card.panes) {
                    val status = model.status(pane, now)
                    Row(Modifier.clickable { model.openPane(pane.key) }.padding(vertical = 2.dp).testTag("card-row:${pane.address}"), verticalAlignment = Alignment.CenterVertically) {
                        DirMark(model.colourOf(pane))
                        Text(if (pane.writable) "* " else "  ", color = p.ink, maxLines = 1)
                        if (status != Lens.Status.QUIET) { Mark(status, pane.attention?.kind, if (status == Lens.Status.LATER) p.dim else p.ink); Text(" ", maxLines = 1) }
                        if (status == Lens.Status.LATER) pane.attention?.kind?.let { Text("· ${Lens.glyph(Lens.Status.WAITING, it)} ", color = p.dim, maxLines = 1) }
                        Text(pane.tab, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 140.dp))
                        Text("  ${pane.host}", color = p.dim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}
