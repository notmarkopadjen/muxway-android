package app.muxway.android.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import app.muxway.android.AppModel
import app.muxway.android.Screen
import app.muxway.android.store.SettingsStore
import app.muxway.android.store.Theme
import androidx.compose.ui.platform.testTag
import app.muxway.android.protocol.OpenMode
import app.muxway.android.protocol.Speech
import app.muxway.android.watch.Speaker

@Composable
private fun Toggle(label: String, on: Boolean, tag: String = "", onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Btn(if (on) "[x]" else "[ ]", { onChange(!on) }, modifier = if (tag.isEmpty()) Modifier else Modifier.testTag(tag))
        Text(" $label", color = LocalPalette.current.ink)
    }
}

/**
 * The hubs this phone knows, every one with a token in use, and the form that adds or changes one; then the
 * preferences. With no hub yet it is the form alone, as the first screen.
 */
@Composable
fun ConnectScreen(model: AppModel) {
    val p = LocalPalette.current
    val saved = model.settings
    // The form edits one hub, or with null adds a new one.
    var editing by rememberSaveable { mutableStateOf(saved.hubs.firstOrNull()?.id) }
    val hub = saved.hubs.firstOrNull { it.id == editing }
    var name by rememberSaveable(editing) { mutableStateOf(hub?.name ?: "") }
    var url by rememberSaveable(editing) { mutableStateOf(hub?.url ?: "") }
    // Not saveable: a half-pasted token must not land in the instance state Bundle.
    var token by remember(editing) { mutableStateOf("") }
    var problem by rememberSaveable { mutableStateOf<String?>(null) }
    val stored = hub != null && model.hasTokenFor(hub.id)

    var refresh by rememberSaveable { mutableStateOf(saved.refreshSeconds.toString()) }
    var lines by rememberSaveable { mutableStateOf(saved.lines.toString()) }
    var textSp by rememberSaveable { mutableStateOf(saved.textSp.toString()) }
    var theme by rememberSaveable { mutableStateOf(saved.theme) }
    var block by rememberSaveable { mutableStateOf(saved.blockScreenshots) }
    var hardware by rememberSaveable { mutableStateOf(saved.hardwareKeyboard) }
    var effects by rememberSaveable { mutableStateOf(saved.effects) }
    var reflow by rememberSaveable { mutableStateOf(saved.reflow) }
    var watch by rememberSaveable { mutableStateOf(saved.watch) }
    var notifyText by rememberSaveable { mutableStateOf(saved.notifyText) }
    var watchAnswer by rememberSaveable { mutableStateOf(saved.watchAnswer) }
    var watchBrief by rememberSaveable { mutableStateOf(saved.watchBrief) }
    var names by rememberSaveable { mutableStateOf(saved.names) }
    var openWith by rememberSaveable { mutableStateOf(saved.openWith) }
    var openCommand by rememberSaveable { mutableStateOf(saved.openCommand) }
    var suggest by rememberSaveable { mutableStateOf(saved.suggest) }
    var speak by rememberSaveable { mutableStateOf(saved.speak) }
    var speakKinds by rememberSaveable { mutableStateOf(Speech.store(saved.speakKinds)) }
    var speakLoud by rememberSaveable { mutableStateOf(saved.speakLoud) }
    val context = LocalContext.current
    val askNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}

    fun saveHub() {
        problem = model.saveHub(editing, name, url, token)
        if (problem == null) {
            token = ""
            editing = editing ?: model.settings.hubs.lastOrNull()?.id
        }
    }

    fun saveSettings() {
        model.saveSettings(
            saved.copy(
                refreshSeconds = refresh.toIntOrNull()?.coerceIn(1, 60) ?: saved.refreshSeconds,
                lines = lines.toIntOrNull()?.coerceIn(10, 2000) ?: saved.lines,
                textSp = textSp.toIntOrNull()?.coerceIn(6, 24) ?: saved.textSp,
                theme = theme,
                blockScreenshots = block,
                hardwareKeyboard = hardware,
                effects = effects,
                reflow = reflow,
                watch = watch,
                notifyText = notifyText,
                watchAnswer = watchAnswer,
                watchBrief = watchBrief,
                names = names,
                openWith = openWith,
                openCommand = openCommand.trim(),
                suggest = suggest,
                speak = speak,
                speakKinds = Speech.kinds(speakKinds),
                speakLoud = speakLoud,
            ),
        )
        if (model.hasToken) model.back()
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(4.dp)) {
        Frame("muxway", crumb = "connect") {
            if (model.hasToken) Btn("panes", { model.back() })
        }
        Spacer(Modifier.height(8.dp))
        model.notice?.let { Text("! $it", color = p.alert, modifier = Modifier.padding(vertical = 4.dp)) }
        if (saved.hubs.isNotEmpty()) {
            Panel("hubs", Modifier.padding(vertical = 4.dp), actions = {
                Text("+ hub", color = p.dim, maxLines = 1, modifier = Modifier.clickable { editing = null; problem = null })
            }) {
                for (h in saved.hubs) {
                    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(if (model.hasTokenFor(h.id)) "▸ " else "  ", color = p.accent, maxLines = 1)
                        Text(h.name, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text(if (model.hasTokenFor(h.id)) h.url else "${h.url} · no token", color = p.dim, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(2f))
                        Btn("edit", { editing = h.id; problem = null }, selected = editing == h.id)
                        Btn("×", { if (editing == h.id) editing = null; model.removeHub(h.id) })
                    }
                }
            }
        }
        Text(if (hub == null) "new hub" else "hub ${hub.name}", color = p.dim, modifier = Modifier.padding(top = 6.dp))
        Field(
            "name  ", name, { name = it.lowercase().take(32) }, hint = "home (from the address when empty)",
            keyboard = KeyboardOptions(capitalization = KeyboardCapitalization.None, keyboardType = KeyboardType.Ascii),
        )
        Field("hub   ", url, { url = it }, hint = "https://hub.example.com", keyboard = KeyboardOptions(keyboardType = KeyboardType.Uri))
        Field(
            "token ", token, { token = it }, secret = true,
            hint = if (stored) "stored · paste to replace" else "mxt_…",
            keyboard = KeyboardOptions(keyboardType = KeyboardType.Password),
        )
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Btn("scan code", { model.open(Screen.Scan) })
            Text(" or paste a token from the hub's owner", color = p.dim)
        }
        Text(
            "  muxway hub token create --name phone \\\n    --read 'alice-laptop/*' --write 'alice-laptop/@build' \\\n    | scripts/connect-qr.py https://hub.example.com",
            color = p.dim,
            modifier = Modifier.padding(vertical = 4.dp),
        )
        problem?.let { Text("! $it", color = p.alert, modifier = Modifier.padding(vertical = 4.dp)) }
        Btn("save and connect", ::saveHub)
        Rule(Modifier.padding(vertical = 6.dp))
        Row(Modifier.fillMaxWidth()) {
            Field("every ", refresh, { refresh = it.filter(Char::isDigit).take(2) }, Modifier.weight(1f), hint = "2 s", keyboard = KeyboardOptions(keyboardType = KeyboardType.Number))
            Field(" lines", lines, { lines = it.filter(Char::isDigit).take(4) }, Modifier.weight(1f), hint = "200", keyboard = KeyboardOptions(keyboardType = KeyboardType.Number))
            Field(" text ", textSp, { textSp = it.filter(Char::isDigit).take(2) }, Modifier.weight(1f), hint = "12", keyboard = KeyboardOptions(keyboardType = KeyboardType.Number))
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("theme  ", color = p.dim)
            for (t in Theme.entries) Btn(t.name.lowercase(), { theme = t }, selected = theme == t)
        }
        Toggle("block screenshots of panes", block) { block = it }
        Toggle("assume a hardware keyboard: the on-screen one stays down until asked", hardware) { hardware = it }
        Toggle("effects: glow, scanlines, motion", effects) { effects = it }
        Toggle("reflow long rows to the screen in a pane nothing may size (else scale the pane's width)", reflow) { reflow = it }
        Toggle("names: in a shell pane on a host with preview roots, the names of its directory are links", names) { names = it }
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("a file opens with  ", color = p.dim)
            for (m in OpenMode.entries) Btn(m.name.lowercase(), { openWith = m }, selected = openWith == m, modifier = Modifier.testTag("open-with:${m.name.lowercase()}"))
        }
        if (openWith == OpenMode.COMMAND) {
            Field("  command ", openCommand, { openCommand = it.filter { c -> c >= ' ' }.take(SettingsStore.OPEN_COMMAND_MAX) }, Modifier.fillMaxWidth(), hint = "vim {}  ({} is the quoted name; without it the name follows)")
        }
        Toggle("suggest: the rest of a known line, dim, after what is typed into a shell pane (off for a shell that draws its own)", suggest) { suggest = it }
        Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Btn("forget", { model.forgetRecent() }, enabled = model.recent.isNotEmpty(), modifier = Modifier.testTag("forget"))
            Text(" the ${model.recent.size} lines sent to shells from this phone, kept for the command row and the suggestion", color = p.dim)
        }
        Rule(Modifier.padding(vertical = 6.dp))
        Toggle("watch and notifications: follow the panes in the background, tell the watch, notify when one waits", watch) {
            watch = it
            if (it && Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        Toggle("notification text: show what a pane asks on the phone and the watch (bystanders can read it)", notifyText) { notifyText = it }
        Toggle("watch may answer: the watch can send Enter, Esc, y, n, ^C and a spoken line to a pane while this phone is locked", watchAnswer) { watchAnswer = it }
        // Offered only where some host takes the word; the phone's own line never asks for it.
        if (model.hosts.any { it.brief }) Toggle("brief answers from the watch: a text the watch sends asks Claude Code for a short answer", watchBrief) { watchBrief = it }
        Toggle("speak: say in the headset what a pane needs, while the panes are followed", speak, "speak") { speak = it }
        if (speak) {
            if (!watch) Text("      nothing is said until watch and notifications is on", color = p.dim)
            Speaker.mute?.let { Text("      $it; nothing is said", color = p.dim, modifier = Modifier.testTag("speak-mute")) }
            Row(Modifier.fillMaxWidth().padding(start = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                val on = Speech.kinds(speakKinds)
                for (k in Speech.KINDS) {
                    Btn((if (k in on) "[x] " else "[ ] ") + k, { speakKinds = Speech.store(if (k in on) on - k else on + k) }, modifier = Modifier.testTag("speak-$k"))
                    Spacer(Modifier.width(6.dp))
                }
            }
            Toggle("    also on the phone's loudspeaker (bystanders hear it; the text only with notification text)", speakLoud, "speak-loud") { speakLoud = it }
        }
        Rule(Modifier.padding(vertical = 6.dp))
        var help by remember { mutableStateOf(false) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Btn("save settings", ::saveSettings)
            Btn("help", { help = true }, modifier = Modifier.testTag("help"))
        }
        if (help) HelpSheet { help = false }
        for (c in model.adminHubs) AdminSection(model, c)
        Spacer(Modifier.height(12.dp))
        Text("  https only. plain http reaches localhost alone.\n  each hub's token is kept in the keystore and never shown again.", color = p.dim)
    }
}
