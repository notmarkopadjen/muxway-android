package app.muxway.android.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.muxway.android.AppModel
import app.muxway.android.protocol.Projects
import app.muxway.android.protocol.Starters
import app.muxway.android.protocol.Where

/**
 * The empty tile: a new pane before it is one (the core's `docs/ui-guideline.md` §1.4). Its
 * header says `new pane` and the host, with `×`; under it, where the host names its starters,
 * what the pane begins with as a row of small squares (a shell and each AI CLI, the ones the host
 * has not got set back and dead), one chosen and remembered; then the rows of *where*, the first
 * nine numbered, home last and apart. A tap on a row sends the split and the tile becomes that
 * pane; nothing is made before. A refusal is one line under the rows, and the tile stays.
 */
@Composable
fun EmptyTile(model: AppModel, focused: Boolean, modifier: Modifier = Modifier, onFocus: () -> Unit = {}) {
    val p = LocalPalette.current
    val n = model.newPane ?: return
    val source = model.panes.firstOrNull { it.key == n.source }
    // The pane it would split went away: the tile goes too, and nothing was made.
    LaunchedEffect(source == null) { if (source == null) model.dropNewPane() }
    source ?: return
    val host = model.hostFor(source.key)
    val rows = model.whereRows(source)
    val starters = Starters.of(host)
    val busy = model.newPaneStarting
    Column(
        modifier.padding(2.dp).border(if (focused) 2.dp else 1.dp, if (focused) p.ink else p.faint).background(p.bg)
            .clickable(onClick = onFocus).testTag("empty-tile"),
    ) {
        Row(Modifier.fillMaxWidth().background(p.panel).padding(horizontal = 4.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("new pane · ${source.host}", color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Text(" × ", color = p.ink, maxLines = 1, modifier = Modifier.clickable { model.dropNewPane() }.testTag("empty-close"))
        }
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(Modifier.widthIn(max = 420.dp).verticalScroll(rememberScrollState()).padding(6.dp)) {
                if (starters != null) {
                    Text("start", color = p.dim, maxLines = 1)
                    Row(Modifier.horizontalScroll(rememberScrollState()).padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        val shellChosen = Starters.chosen(model.starter.ifEmpty { null }, host) == null
                        StarterSquare("$", "shell", shellChosen, on = true) { model.chooseStarter("") }
                        for ((s, has) in starters) {
                            StarterSquare(null, s.name, model.starter == s.word && has, on = has, agent = s.agent) { model.chooseStarter(s.word) }
                        }
                    }
                }
                rows.forEachIndexed { i, row ->
                    if (row.home) Text(" ", maxLines = 1)
                    val number = if (!row.home && i < 9) "${i + 1}" else if (row.home) "0" else " "
                    val label = when {
                        row.home -> "~  home"
                        row.here && row.dir.isEmpty() -> "here · where it stands"
                        row.here -> "here · ${Projects.short(row.dir)}"
                        else -> Projects.short(row.dir)
                    }
                    Row(
                        Modifier.fillMaxWidth().clickable(enabled = !busy) { onFocus(); model.startNewPane(row) }.padding(vertical = 6.dp).testTag("where:$i"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("$number  ", color = p.dim, maxLines = 1)
                        if (row.dir.isNotEmpty()) DirMark(model.colourOfDir(source.hub, row.dir)) else Text(" ", maxLines = 1)
                        Text(" $label", color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                when {
                    busy -> Text("starting…", color = p.dim, maxLines = 1, modifier = Modifier.testTag("empty-starting"))
                    model.newPaneError != null -> Text("! ${model.newPaneError}", color = p.alert, maxLines = 2, modifier = Modifier.testTag("empty-error"))
                }
            }
        }
    }
}

/** A small square of what a pane begins with: its mark (or `$` for the shell) and its name; one the host has not got is set back and takes no tap. */
@Composable
private fun StarterSquare(glyph: String?, name: String, chosen: Boolean, on: Boolean, agent: app.muxway.android.protocol.Lens.Agent? = null, onTap: () -> Unit) {
    val p = LocalPalette.current
    Row(
        Modifier.padding(end = 4.dp).border(if (chosen) 2.dp else 1.dp, if (chosen) p.ink else p.faint)
            .then(if (chosen) Modifier.background(p.panel) else Modifier)
            .clickable(enabled = on, onClick = onTap).alpha(if (on) 1f else 0.4f)
            .padding(horizontal = 6.dp, vertical = 4.dp).testTag("starter:$name"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (glyph != null) Text(glyph, color = p.ink, maxLines = 1, style = LocalTextStyle.current.copy(shadow = null))
        else AgentMark(agent)
        Text(" $name", color = if (on) p.ink else p.faint, maxLines = 1)
    }
}

/** The empty tile alone, from the list's `+ pane`: back, or `×`, returns to the list. */
@Composable
fun NewPaneScreen(model: AppModel) {
    if (model.newPane == null) { LaunchedEffect(Unit) { model.open(app.muxway.android.Screen.Panes) }; return }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Btn("‹", { model.dropNewPane() })
            Text(" + pane", color = LocalPalette.current.dim, maxLines = 1)
        }
        Rule()
        EmptyTile(model, focused = true, modifier = Modifier.weight(1f))
    }
}
