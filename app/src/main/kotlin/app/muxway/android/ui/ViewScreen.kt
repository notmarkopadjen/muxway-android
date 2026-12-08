package app.muxway.android.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.draganddrop.dragAndDropSource
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.LocalOverscrollConfiguration
import android.Manifest
import android.content.ClipData
import android.view.DragEvent
import android.net.Uri
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.DragAndDropTransferData
import androidx.compose.ui.draganddrop.mimeTypes
import androidx.compose.ui.draganddrop.toAndroidDragEvent
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import app.muxway.android.protocol.TileLook
import app.muxway.android.protocol.StripOut
import app.muxway.android.protocol.SomeOfAWindow
import app.muxway.android.protocol.Cards
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import app.muxway.android.AppModel
import app.muxway.android.MailTarget
import app.muxway.android.Naming
import app.muxway.android.PaneState
import app.muxway.android.Screen
import app.muxway.android.audio.Recorder
import app.muxway.android.protocol.AddMenu
import app.muxway.android.protocol.Ansi
import app.muxway.android.protocol.Beside
import app.muxway.android.protocol.Clip
import app.muxway.android.protocol.Commands
import app.muxway.android.protocol.Complete
import app.muxway.android.protocol.Desk
import app.muxway.android.protocol.Desks
import app.muxway.android.protocol.Files
import app.muxway.android.protocol.Groups
import app.muxway.android.protocol.Input
import app.muxway.android.protocol.Keys
import app.muxway.android.protocol.Lens
import app.muxway.android.protocol.Links
import app.muxway.android.protocol.Names
import androidx.compose.ui.text.drawText
import app.muxway.android.protocol.Suggest
import app.muxway.android.protocol.Blocks
import app.muxway.android.protocol.Changes
import app.muxway.android.protocol.Pane
import app.muxway.android.protocol.Tiles
import app.muxway.android.protocol.WindowLayout
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.delay
import kotlin.math.abs

/**
 * One or more panes, side by side in landscape and stacked in portrait. The top row is the tab
 * strip, coloured by each pane's state, `+` for one more, and the controls; a swipe across the
 * page moves to the neighbouring pane; a pane minimised is parked for later and waits in the
 * row above the keys; one input bar serves the focused pane. [addresses] are keys, the tiles.
 */
@Composable
@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
fun ViewScreen(model: AppModel, addresses: List<String>) {
    val p = LocalPalette.current
    // The minimised row is the panes parked for later, less the tiles: the host's mark, read
    // from the listing like the strip, oldest parking first. Minimise is that mark.
    val minimised = model.panes.filter { it.later && it.key !in addresses }.sortedWith(compareBy({ it.laterAt }, { it.key })).map { it.key }
    val tiles = addresses
    // Whether the pane may be parked from here: a writer's, on a host whose agent parks.
    fun canPark(key: String): Boolean = model.panes.any { it.key == key && it.writable } && model.hostParks(key)
    // The tiles the listing has shown awake: one the listing then says is parked was parked by
    // another client and leaves for the row; one never seen awake was opened parked, and is
    // woken, once (waking), for a writer on a host that parks.
    var awakeTiles by rememberSaveable(saver = listSaver<MutableState<List<String>>, String>({ it.value }, { mutableStateOf(it) })) { mutableStateOf(listOf()) }
    var waking by remember { mutableStateOf(setOf<String>()) }
    var focusedIndex by rememberSaveable { mutableIntStateOf(0) }
    val index = focusedIndex.coerceIn(0, tiles.lastIndex)
    val focused = tiles[index]
    val state = model.view(focused)
    val hardware = model.settings.hardwareKeyboard
    // With a hardware keyboard assumed the on-screen one stays down until asked for.
    var ime by rememberSaveable(hardware) { mutableStateOf(!hardware) }
    val keyboard = LocalSoftwareKeyboardController.current
    val fieldFocus = remember { FieldFocus() }
    val landscape = LocalConfiguration.current.screenWidthDp > LocalConfiguration.current.screenHeightDp
    // Several panes: the arrangement is a preset that cycles with ▦, or a tree made here by a
    // header dropped on a tile's edge or a divider, or taken from the host when the tiles are
    // every pane of one window; every split's shares drag. A new count resets it, unless a zoom
    // out or a closed tile brings the tiles back as they were.
    val preset = if (landscape) Layout.ROW else Layout.COLUMN
    var layout by rememberSaveable { mutableStateOf(preset) }
    var custom by remember { mutableStateOf<WindowLayout.Node?>(null) }
    val weights = remember { mutableStateMapOf<String, List<Float>>() }
    val kept = remember { Remembered().also { it.moves = model.moves } }
    // The host renumbered a tile's pane and the model moved the tile: the tiles seen awake,
    // kept here by key, follow it.
    LaunchedEffect(model.moves) {
        if (model.moves == kept.moves) return@LaunchedEffect
        kept.moves = model.moves
        val by = model.moved
        awakeTiles = awakeTiles.map { by[it] ?: it }
    }
    // A made tree is drawn only while it has a leaf per tile: for the frame between a tile
    // leaving or arriving and the effect below catching up, the preset stands in.
    val shape = if (layout == Layout.CUSTOM) custom?.takeIf { Tiles.leaves(it).size == tiles.size } ?: preset.tree(tiles.size) else layout.tree(tiles.size)
    // This view as a desk, for the focused tile's hub: that hub's tiles, the focus and the
    // arrangement (with its tree and shares when every tile is on the hub). The minimised row
    // is the host's mark, not the desk's.
    fun deskOf(focusKey: String, layoutNow: Layout, customNow: WindowLayout.Node?, weightsNow: Map<String, List<Float>>): Desk {
        val hub = Keys.hub(focusKey)
        val shown = addresses
        val onHub = shown.filter { Keys.hub(it) == hub }
        val whole = onHub.size == shown.size
        val made = customNow?.takeIf { layoutNow == Layout.CUSTOM && whole && Tiles.leaves(it).size == shown.size }
        return Desk(
            view = "panes",
            panes = onHub.map { Keys.address(it) },
            focused = Keys.address(focusKey),
            arrangement = if (whole && shown.size > 1 && (layoutNow != Layout.CUSTOM || made != null)) layoutNow.word else "",
            tree = made,
            weights = if (whole && shown.size > 1) weightsNow.filter { (k, ws) -> Desks.validWeights(mapOf(k to ws)) } else emptyMap(),
        )
    }
    LaunchedEffect(addresses, tiles.size) {
        // A desk opened: its arrangement and focus, taken once; what the view then is becomes
        // the baseline the model writes nothing for.
        model.opening?.takeIf { it.keys == addresses }?.let { o ->
            model.opening = null
            val shown = addresses
            val l = Layout.from(o.arrangement, shown.size)?.takeIf { it != Layout.CUSTOM || o.tree != null } ?: preset
            layout = l
            custom = o.tree.takeIf { l == Layout.CUSTOM }
            weights.clear()
            weights.putAll(o.weights)
            kept.carried = null
            kept.count = shown.size
            val f = o.focused?.let { shown.indexOf(it) }?.takeIf { it >= 0 }
            if (f != null) focusedIndex = f
            model.noteDeskBaseline(deskOf(shown[(f ?: focusedIndex).coerceIn(0, shown.lastIndex)], l, custom, weights.toMap()))
            return@LaunchedEffect
        }
        val back = listOf(kept.carried, kept.unzoomed).firstOrNull { it != null && it.panes == addresses }
        if (back != null) {
            kept.carried = null
            layout = back.layout
            custom = back.custom
            weights.clear()
            weights.putAll(back.weights)
        } else if (tiles.size != kept.count) {
            if (layout == Layout.CUSTOM || layout !in Layout.options(tiles.size)) layout = preset
            custom = null
            weights.clear()
        }
        kept.count = tiles.size
        kept.focusNext?.let { f -> tiles.indexOf(f).takeIf { it >= 0 }?.let { focusedIndex = it }; kept.focusNext = null }
    }
    fun touch() { kept.touched = System.currentTimeMillis(); model.used() }
    // The desk: this view, written half a second after a change (the model skips what the hub
    // has), and the hub's desk followed when another client changed it: the same tiles take
    // the arrangement and the shares here; other tiles open through the model, the focus
    // staying where it is.
    val deskHub = Keys.hub(focused)
    val mine = deskOf(focused, layout, custom, weights.toMap())
    LaunchedEffect(Desks.body(mine), deskHub) { model.writeDesk(deskHub, mine) }
    val theirs = model.deskOf(deskHub)
    // A view in use is not moved: another client's desk waits until half a minute after the
    // last key, text or press here, and the newest one is applied then (a newer desk starts
    // this effect over), judged against the view as it is at that moment, not as it was when
    // the desk arrived; a desk this client wrote in between is older than its own and is let go.
    val mineNow by rememberUpdatedState(mine)
    val tilesNow by rememberUpdatedState(tiles)
    val focusedNow by rememberUpdatedState(focused)
    val deskOfNow by rememberUpdatedState<(String, Layout, WindowLayout.Node?, Map<String, List<Float>>) -> Desk>({ f, l, c, w -> deskOf(f, l, c, w) })
    LaunchedEffect(theirs, deskHub) {
        val d = theirs ?: return@LaunchedEffect
        if (!model.deskFollowable(deskHub, d)) return@LaunchedEffect
        if (!Desks.same(d, mineNow)) {
            while (true) {
                val wait = model.deskHoldMs()
                if (wait <= 0L) break
                delay(wait)
            }
            if (!model.deskFollowable(deskHub, d)) return@LaunchedEffect
        }
        val mine = mineNow
        val tiles = tilesNow
        val focused = focusedNow
        model.noteDeskKnown(deskHub, d)
        if (Desks.same(d, mine)) return@LaunchedEffect
        if (d.view == "window") { if (d.window.isNotEmpty()) model.openDesk(deskHub, focus = false); return@LaunchedEffect }
        val panes = Desks.panesOf(d).map { Keys.make(deskHub, it) }
        if (panes.isEmpty()) return@LaunchedEffect
        if (panes == tiles) {
            val l = Layout.from(d.arrangement, tiles.size)?.takeIf { it != Layout.CUSTOM || d.tree != null } ?: layout
            layout = l
            custom = d.tree.takeIf { l == Layout.CUSTOM }
            weights.clear()
            weights.putAll(d.weights)
            // The focus stays this view's: what the view now is, with its own focus, is the
            // baseline, so the other client's change is not answered with a write of the focus.
            model.noteDeskBaseline(deskOfNow(focused, l, custom, weights.toMap()))
            return@LaunchedEffect
        }
        model.openDesk(deskHub, focus = false)
    }
    // Tiles that are every pane of one window fit it as one, laid out as the tiles are, and
    // follow the host's layout; moving its panes needs every one writable. Tiles that are only
    // some of a window's panes share one fit and the others are held.
    val windowOf = { a: String -> model.panes.firstOrNull { it.key == a }?.let { "${it.hub}/${it.host}/${it.session}/${it.windowIndex}" } ?: a }
    val ids = TileFit.oneWindow(tiles, model.panes, windowOf)
    val movable = ids != null && TileFit.movable(tiles, model.panes)
    val rearrangeable = tiles.size > 1 && (ids == null || movable)
    fun refusedMove() { model.told = "moving these panes needs every pane of the window writable" }
    // A dropped key names a view only when it is a pane of the listing, and not one waiting below.
    fun listed(from: String) = from !in minimised && model.panes.any { it.key == from }
    // A tab of a pane not open, dropped on the view: the pane comes in as one more tile where
    // the drop says. The count is a new view, so the made tree travels as a closed tile's does,
    // and the pane is focused once the tiles are up.
    fun bring(from: String, made: (leaf: Int) -> WindowLayout.Node) {
        kept.carried = Saved(addresses + from, Layout.CUSTOM, made(tiles.size), emptyMap())
        kept.focusNext = from
        touch()
        model.addPane(addresses, index, from, full = false)
    }
    // A pane not open dropped on tile [to]: from the middle it takes the tile's place, from an
    // edge it comes in beside while there is room for one more.
    fun placeNew(from: String, to: Int, zone: Tiles.Zone) {
        run {
            if (zone == Tiles.Zone.SWAP || addresses.size >= AddMenu.MAX_TILES) {
                touch()
                focusedIndex = to
                model.swap(addresses, addresses.indexOf(tiles[to]), from)
            } else bring(from) { leaf -> Tiles.dropOn(shape, leaf, to, zone) }
        }
    }
    // A header or a tab dropped on a tile: its middle swaps the two, an edge splits that tile's
    // place. A pane not open takes the tile's place from the middle, as a tap on its tab would
    // take the focused tile's, or comes in beside from an edge while there is room for one more.
    fun drop(from: String, to: Int, zone: Tiles.Zone) {
        val at = tiles.indexOf(from)
        if (at == to) return
        // A chip of the minimised row: the drop wakes the pane and places it, in one action; a
        // wake the hub refuses leaves it parked, said on the status line.
        if (at < 0 && from in minimised) {
            if (!canPark(from)) return
            waking = waking + from
            model.later(from, false) { ok -> if (ok) placeNew(from, to, zone) else waking = waking - from }
            return
        }
        if (at < 0) {
            if (!listed(from)) return
            placeNew(from, to, zone)
            return
        }
        if (!rearrangeable) { refusedMove(); return }
        touch()
        if (zone == Tiles.Zone.SWAP) { model.swapTiles(addresses, from, tiles[to]); return }
        custom = Tiles.dropOn(shape, at, to, zone)
        layout = Layout.CUSTOM
        weights.clear()
    }
    // A header or a tab dropped on a divider: the pane across that split, first or last.
    fun lay(from: String, key: String, horizontal: Boolean, first: Boolean) {
        val at = tiles.indexOf(from)
        // A chip of the minimised row on a divider: woken, then laid across; none at the cap.
        if (at < 0 && from in minimised) {
            if (!canPark(from)) return
            if (addresses.size >= AddMenu.MAX_TILES) { model.told = "up to ${AddMenu.MAX_TILES} panes side by side"; return }
            waking = waking + from
            model.later(from, false) { ok -> if (ok) bring(from) { leaf -> Tiles.across(shape, leaf, key, horizontal, first) } else waking = waking - from }
            return
        }
        if (at < 0) {
            if (!listed(from)) return
            if (addresses.size >= AddMenu.MAX_TILES) model.told = "up to ${AddMenu.MAX_TILES} panes side by side"
            else bring(from) { leaf -> Tiles.across(shape, leaf, key, horizontal, first) }
            return
        }
        if (!rearrangeable) { refusedMove(); return }
        touch()
        custom = Tiles.across(shape, at, key, horizontal, first)
        layout = Layout.CUSTOM
        weights.clear()
    }
    // The empty tile of `+ pane`, while it asks: it takes the focus, and the line is nobody's
    // while it has it; a press on another tile moves the focus and leaves it standing.
    val empty = model.newPane?.takeIf { it.into == addresses }
    val emptyOverFocused = empty != null && tiles.size >= AddMenu.MAX_TILES
    var emptyFocused by remember(empty) { mutableStateOf(empty != null) }
    BackHandler(enabled = empty != null) { model.dropNewPane() }
    val writable = state.pane?.writable == true && !(empty != null && emptyFocused)
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    val now = ticker()
    // The swipe's order: the listing without the parked panes, which a swipe would only wake.
    val order = model.panes.filter { !it.later || it.key == focused }.map { it.key }.ifEmpty { addresses }
    DisposableEffect(Unit) { onDispose { model.keepFits() } }
    // The `+` menu after the tabs, and the session dialog it may open; the pane menu under a tab
    // or a header held and let go in place, by the pane's key.
    var adding by remember { mutableStateOf(false) }
    var tabMenu by remember { mutableStateOf<String?>(null) }
    var headerMenu by remember { mutableStateOf<String?>(null) }
    var chipMenu by remember { mutableStateOf<String?>(null) }
    // A header or a tab dragged and let go where nothing takes it (its own tile, the strip, the
    // keys) changed nothing: the drag ends as the hold does, with the pane's menu where it
    // started. The root takes every pane drag but no drop, and reads the session's end.
    val ended = remember {
        object : DragAndDropTarget {
            override fun onDrop(event: DragAndDropEvent): Boolean = false
            override fun onEnded(event: DragAndDropEvent) {
                val e = event.toAndroidDragEvent()
                if (e.result) return
                val d = e.localState as? Dragged ?: return
                if (d.chip) chipMenu = d.address else if (d.tab) tabMenu = d.address else headerMenu = d.address
            }
        }
    }
    model.naming?.takeIf { it.into != null }?.let { SessionDialog(it, model) }
    // A file of the host over the pane; the height the text line takes beyond one row, which
    // the tiles lose and the fit must not take for a resize.
    var shown by remember { mutableStateOf<Shown?>(null) }
    var slackPx by remember { mutableIntStateOf(0) }
    shown?.let { FileSheet(model, it, onOpen = { next -> shown = next }) { shown = null } }
    // The name sheet, for one pane: the whole path, the address, the size and a field for a name.
    var namingPane by remember { mutableStateOf<String?>(null) }
    // The changes sheet, for one tile's repository; a file picked there opens over it.
    var changesOf by remember { mutableStateOf<String?>(null) }
    changesOf?.let { ChangesSheet(model, it, onOpen = { next -> shown = next }) { changesOf = null } }
    namingPane?.let { NameSheet(model, it) { namingPane = null } }

    // Direct typing: with the hardware keyboard setting on and the text line not focused, every
    // key of a hardware keyboard goes to the focused writable pane as pressed; a named key goes by
    // its name either way.
    var lineFocused by remember { mutableStateOf(false) }
    val direct = hardware && !lineFocused && writable
    // The ghost word while typing direct: a shadow of the line from the keys sent, shown where
    // the screen's cursor row confirms it; Right takes it whole, Ctrl+Right a word, as text.
    var shadow by remember(focused) { mutableStateOf<String?>("") }
    val shellPane = state.pane?.let { Commands.isShell(it.command) } == true
    val ghost = if (direct && shellPane && model.settings.suggest) {
        val pane = state.pane!!
        val rows = remember(state.content) { state.content.lines().map { Ansi.plain(it) } }
        val screenRows = pane.height - state.trimmed
        val at = rows.size - screenRows + pane.cursorY - 1
        val row = rows.getOrNull(at)
        if (row == null || pane.cursorY < 1) null
        else Suggest.suggest(row, pane.cursorX, shadow, model.recent + Suggest.screenCommands(rows, at) + Commands.SHELL.map { it.text }, state.listing?.let { Names.index(it.entries) })
    } else null
    fun show(key: String) {
        val at = tiles.indexOf(key)
        // A parked pane's tap wakes it: the owner came back.
        val asleep = model.panes.any { it.key == key && it.later }
        if (asleep) { waking = waking + key; model.wake(key) }
        when {
            // The focused tab, tapped once more, names its pane.
            key == focused && at >= 0 -> if (!asleep) namingPane = key
            at >= 0 -> focusedIndex = at
            // The row's tab: back as one more tile, focused; at four open it takes the focused
            // tile's place, as the add menu's pick does.
            key in minimised -> {
                val full = addresses.size >= AddMenu.MAX_TILES
                focusedIndex = if (full) index else tiles.size
                model.addPane(addresses, index, key, full)
            }
            else -> model.swap(addresses, addresses.indexOf(focused), key)
        }
        focus.requestFocus()
    }

    // With several tiles the focus moves to the next one; with one, the strip's next awake pane
    // takes the tile. Either comes round at the end, as ] and [ do in the browser.
    fun neighbour(step: Int) {
        if (tiles.size > 1) {
            focusedIndex = (index + step + tiles.size) % tiles.size
            focus.requestFocus()
            return
        }
        val at = order.indexOf(focused)
        if (at < 0 || order.size < 2) return
        show(order[(at + step + order.size) % order.size])
    }

    fun hardKey(e: KeyEvent): Boolean {
        if (e.type != KeyEventType.KeyDown) return false
        model.used()
        // Ctrl+] and Ctrl+[ go to the next and the previous pane from anywhere, the line and
        // direct typing included, read-only or not, and never reach the pane; the line, when it
        // had the focus, follows the pane.
        HardKeys.paneChord(e).takeIf { it != 0 }?.let { step ->
            val fromLine = lineFocused
            neighbour(step)
            if (fromLine) fieldFocus.request()
            return true
        }
        if (!writable) return false
        HardKeys.name(e)?.let { name ->
            if (direct && ghost != null && (name == "Right" || name == "C-Right")) {
                val taken = if (name == "Right") ghost else Suggest.firstWord(ghost)
                if (taken.isNotEmpty() && model.type(focused, taken, enter = false)) shadow = Suggest.nextShadow(shadow, Suggest.Body.Text(taken))
                return true
            }
            model.key(focused, name)
            if (direct) shadow = Suggest.nextShadow(shadow, Suggest.Body.Key(name))
            return true
        }
        if (!direct) return false
        when (val d = HardKeys.direct(e) ?: return false) {
            is HardKeys.Direct.Chord -> { model.key(focused, d.name); shadow = Suggest.nextShadow(shadow, Suggest.Body.Key(d.name)) }
            is HardKeys.Direct.Text -> { model.type(focused, d.text, enter = false); shadow = Suggest.nextShadow(shadow, Suggest.Body.Text(d.text)) }
        }
        return true
    }

    // An existing pane from the menu, a parked one woken: one more tile, focused; at four open
    // it takes the focused tile's place.
    fun add(key: String) {
        if (model.panes.any { it.key == key && it.later }) waking = waking + key
        model.wake(key)
        val full = addresses.size >= AddMenu.MAX_TILES
        focusedIndex = if (full) index else tiles.size
        model.addPane(addresses, addresses.indexOf(focused), key, full)
        focus.requestFocus()
    }

    // When each pane was focused here last: a partner takes the place of the tile focused
    // longest ago when the view is full.
    val focusedAt = remember { HashMap<String, Long>() }
    LaunchedEffect(focused) { focusedAt[focused] = System.currentTimeMillis() }
    // The pane [key] talked with laid beside it, the browser's rule (see Beside): a tab's pane
    // not open first takes the focused tile, as a tap on the tab would.
    fun beside(key: String, partner: String) {
        val open = if (key in addresses) addresses else addresses.map { if (it == focused) key else it }
        val laid = Beside.lay(open, key, partner, focusedAt)
        model.wake(partner)
        if (laid == addresses) { tiles.indexOf(key).takeIf { it >= 0 }?.let { focusedIndex = it }; focus.requestFocus(); return }
        touch()
        kept.focusNext = key
        model.open(Screen.View(laid))
    }
    // The focused tile across the whole view: the width (stacked over or under the rest) or the
    // height (beside it), on the side its middle is, as the web's e and E.
    fun across(key: String, horizontal: Boolean) {
        val at = tiles.indexOf(key)
        val root = Tiles.rootKey(shape)
        if (at < 0 || root == null) return
        if (!rearrangeable) { refusedMove(); return }
        val r = Tiles.rects(shape, weights)[at] ?: return
        val first = if (horizontal) r.x + r.w / 2 < 0.5f else r.y + r.h / 2 < 0.5f
        touch()
        custom = Tiles.across(shape, at, root, horizontal, first)
        layout = Layout.CUSTOM
        weights.clear()
    }

    // A parked pane's tile leaves, as a closed one, and gives its size back; its tab is the
    // row's. A made tree closes up around the tile that left. The last tile makes way: the next
    // awake pane of the strip takes it, or, with none, the app goes back to the list, the desk
    // saying `list`.
    fun leave(key: String) {
        if (tiles.size < 2) {
            val at = order.indexOf(key)
            val next = (1 until order.size).map { order[(at + it + order.size) % order.size] }.firstOrNull { it !in addresses }
            if (next != null) {
                model.opening = AppModel.Opening(listOf(next), "", null, emptyMap(), next)
                model.open(Screen.View(listOf(next)))
            } else {
                model.writeDesk(deskHub, Desk(view = "list", order = mine.order))
                model.open(Screen.Panes)
            }
            return
        }
        if (layout == Layout.CUSTOM) kept.carried = Saved(addresses - key, layout, Tiles.prune(shape, tiles.indexOf(key)), emptyMap())
        if (key == focused) focusedIndex = 0
        model.closeTile(key)
    }
    // `_`: minimise is the later mark. The pane is parked on its host, which every client sees,
    // and its tile leaves for the row.
    fun minimise(key: String) {
        if (!canPark(key)) return
        awakeTiles = awakeTiles - key
        model.later(key, true)
        leave(key)
    }
    // The listing says a tile's pane is parked: parked by another client, the inbox, a script
    // or the MCP tool (the tile was seen awake), the tile leaves for the row; opened parked
    // (never seen awake), the pane is woken, once; a reader's parked tile stays, with the mark.
    LaunchedEffect(model.panes, addresses) {
        val seen = awakeTiles.filter { it in addresses }.toMutableList()
        var left = false
        for (key in addresses) {
            val pane = model.panes.firstOrNull { it.key == key } ?: continue
            if (!pane.later) {
                if (key !in seen) seen.add(key)
                waking = waking - key
                continue
            }
            if (key in waking) continue
            if (key in seen) {
                if (!left) { seen.remove(key); left = true; leave(key) }
            } else if (canPark(key)) {
                waking = waking + key
                model.wake(key)
            }
        }
        awakeTiles = seen
    }

    fun closeTile(key: String) {
        if (tiles.size > 2 && layout == Layout.CUSTOM) kept.carried = Saved(addresses - key, layout, Tiles.prune(shape, tiles.indexOf(key)), emptyMap())
        model.closeTile(key)
    }

    // Zoom: the focused pane alone, and back to the tiles it came from, in their places and
    // arrangement; from a pane opened alone, the window's panes side by side in its order.
    fun zoom() {
        if (tiles.size > 1) {
            kept.unzoomed = Saved(addresses, layout, custom, weights.toMap())
            kept.focusNext = focused
            model.open(Screen.View(listOf(focused)))
            return
        }
        // The parked panes stay in the minimised row, the pane zoomed from excepted: one parked
        // while the view was zoomed in does not come back with the others, and none is woken.
        val back = TileFit.zoomOut(focused, kept.unzoomed?.panes, model.panes, windowOf, AddMenu.MAX_TILES) ?: return
        kept.focusNext = focused
        // The arrangement comes back only with every tile it was made for.
        if (back != kept.unzoomed?.panes) kept.unzoomed = null
        model.open(Screen.View(back))
    }

    // The arrangement this count of tiles last had, for `▦` from one tile.
    LaunchedEffect(layout, tiles.size) { if (tiles.size > 1 && layout != Layout.CUSTOM) kept.lastFor[tiles.size] = layout }
    // `▦` with one tile: the panes of the strip open as tiles along it from the pane shown,
    // coming round past the end, four at most; the parked panes are the minimised row's and stay
    // there, unwoken. The arrangement the view last had for that many, else an even one.
    fun layOutStrip() {
        val open = StripOut.panes(order, focused, AddMenu.MAX_TILES)
        if (open.size < 2) return
        touch()
        val l = kept.lastFor[open.size]?.takeIf { it in Layout.options(open.size) } ?: Layout.from(Cards.even(open.size, landscape), open.size) ?: preset
        model.opening = AppModel.Opening(open, l.word, null, emptyMap(), focused)
        model.open(Screen.View(open))
    }

    val swipe = with(LocalDensity.current) { 72.dp.toPx() }
    Column(
        Modifier.fillMaxSize().onKeyEvent(::hardKey).focusRequester(focus).focusable()
            .dragAndDropTarget(shouldStartDragAndDrop = { it.mimeTypes().contains(MIME) }, target = ended)
            .pointerInput(order, focused, addresses) {
                var total = 0f
                detectHorizontalDragGestures(
                    onDragStart = { total = 0f },
                    onDragEnd = { if (abs(total) > swipe) neighbour(if (total < 0) 1 else -1) },
                ) { _, dx -> total += dx }
            },
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Btn("‹", { model.open(Screen.Panes) })
            Tabs(model, tiles, minimised, focused, now, Modifier.weight(1f), ::show, onHold = { tabMenu = it }, menu = tabMenu, onMenuClose = { tabMenu = null }, onBeside = ::add, onPartner = ::beside)
            Box {
                Btn("+", { adding = true }, selected = adding, modifier = Modifier.testTag("add"))
                if (adding) AddMenuPopup(model, addresses, tiles, minimised, focused, now, onClose = { adding = false }) { add(it) }
            }
            // ▦: the next preset; held, every split's shares equal. ⊡: the focused pane alone, and back.
            if (tiles.size > 1) Btn("▦", { touch(); layout = layout.next(tiles.size) }, enabled = rearrangeable, onLongClick = { touch(); weights.clear() })
            // With one tile ▦ lays out the strip; off only when the strip holds no other pane.
            else Btn("▦", ::layOutStrip, enabled = order.any { it != focused }, modifier = Modifier.testTag("lay-out"))
            if (tiles.size > 1 || TileFit.zoomOut(focused, kept.unzoomed?.panes, model.panes, windowOf, AddMenu.MAX_TILES) != null) Btn("⊡", ::zoom, modifier = Modifier.testTag("zoom"))
            if (hardware) Btn("abc", { ime = !ime; if (ime) { fieldFocus.request(); keyboard?.show() } else keyboard?.hide() }, selected = ime)
            InboxCount(model)
            MessagesCount(model)
            Btn("⚙", { model.open(Screen.Connect) })
        }
        if (model.inboxOpen) InboxSheet(model, now) { model.inboxOpen = false }
        if (model.messagesOpen) MessagesSheet(model) { model.messagesOpen = false }
        model.mailOpen?.let { MailSheet(model, it) { model.mailOpen = null } }
        model.shareOpen?.let { ShareSheet(model, it) { model.shareOpen = null } }
        Rule()
        Box(Modifier.weight(1f)) {
            // A pane alone in the view sizes its window, zoomed over its siblings when it has any:
            // listed ones, or the ones its window's layout names that the token cannot see.
            val siblings = { a: String -> TileFit.siblings(a, model.panes, windowOf) }
            // The tiles and their window are kept the same both ways: the tiles take the host's
            // layout when it changes there (not over a change made here in the last three
            // seconds, nor the layout this view sent, which comes back with the headers' rows
            // off), and what is changed here goes to the host.
            val hostLayout = if (ids != null) model.panes.firstOrNull { it.key == tiles[0] }?.windowLayout ?: "" else ""
            var synced by remember { mutableStateOf(false) }
            LaunchedEffect(ids, hostLayout) {
                if (ids == null) { synced = false; return@LaunchedEffect }
                val h = Tiles.fromHost(hostLayout, ids) ?: return@LaunchedEffect
                val settled = System.currentTimeMillis() - kept.touched > 3000
                val mine = kept.sent.takeIf { it.isNotEmpty() }?.let { Tiles.fromHost(it, ids) }
                val ours = mine != null && Tiles.sameTree(h.node, mine.node) && Tiles.nearWeights(h.node, h.weights, mine.weights, 0.03f)
                if (!synced || (settled && !ours && (!Tiles.sameTree(h.node, shape) || !Tiles.nearWeights(h.node, h.weights, weights, 0.03f)))) {
                    custom = h.node
                    layout = Layout.CUSTOM
                    weights.clear()
                    weights.putAll(h.weights)
                }
                synced = true
            }
            // Each tile reports its cells; the window's layout is exact to them, the input line's
            // growth counted on the tiles along the bottom only. A writable pane carries the fit.
            val bottom = WindowLayout.bottomLeaves(shape).toSet()
            val sizes = remember { mutableStateMapOf<String, WindowLayout.Size>() }
            LaunchedEffect(tiles) { sizes.keys.retainAll(tiles.toSet()) }
            val exact = if (ids != null && synced && tiles.all { it in sizes }) WindowLayout.exact(shape, tiles.map { sizes.getValue(it) }, ids) else null
            val lead = tiles.firstOrNull { model.panes.any { p -> p.key == it && p.writable } } ?: tiles[0]
            val imeUp = WindowInsets.isImeVisible
            LaunchedEffect(ids, exact?.layout, imeUp) {
                if (ids == null || exact == null || imeUp) return@LaunchedEffect
                kept.sent = exact.layout
                model.fit(lead, exact.cols.coerceIn(20, 500), exact.rows.coerceIn(5, 300), window = true, layout = exact.layout, mates = tiles)
            }
            val sent = ids != null && model.view(lead).fitted
            // Some of a window's panes as tiles (two or more), every pane of it writable: the
            // window is fitted as one too, the open panes laid out as the tiles are and the rest
            // in the other windows' places or a stack at the right, so no tile is held. Every
            // such window of the view; where a pane of it is read-only, the old rule: one tile
            // carries the fit and the others are held.
            val someFits = if (ids != null || !tiles.all { it in sizes }) emptyList() else TileFit.someFits(tiles, model.panes, windowOf).mapNotNull { g ->
                val e = runCatching { SomeOfAWindow.exact(shape, g.keep, tiles.map { sizes.getValue(it) }, g.tileIds, g.hidden) }.getOrNull() ?: return@mapNotNull null
                g to e
            }
            for ((g, e) in someFits) key("some:${g.lead}") {
                LaunchedEffect(e.layout, imeUp) {
                    if (imeUp) return@LaunchedEffect
                    model.fit(g.lead, e.cols.coerceIn(20, 500), e.rows.coerceIn(5, 300), window = true, layout = e.layout, mates = g.keep.map { tiles[it] })
                }
            }
            val someOf = someFits.flatMap { (g, e) -> g.keep.map { i -> tiles[i] to Pair(g.lead, e.sizes[i]) } }.toMap()
            val held = if (ids != null) emptySet() else TileFit.held(tiles.filter { it !in someOf }, focused, windowOf)
            val groups = remember(model.panes) { Groups.of(model.panes) }
            // Each tile's paint among the others: the waiting one glows, the others step back.
            val looks = TileLook.of(tiles.map { k -> (model.view(k).pane ?: model.panes.firstOrNull { it.key == k })?.let { model.status(it, now) } }, index)
            val tile: @Composable (Int, Modifier) -> Unit = { i, m ->
                key(tiles[i]) {
                    PaneTile(
                        model, tiles[i], i == index, tiles.size > 1, tiles[i] in groups, tiles[i] in held, siblings(tiles[i]),
                        tiles.none { it != tiles[i] && windowOf(it) == windowOf(tiles[i]) }, ids != null || tiles[i] in someOf,
                        exact?.sizes?.get(i)?.takeIf { sent } ?: someOf[tiles[i]]?.takeIf { (lead, _) -> model.view(lead).fitted }?.second, now, if (i in bottom) slackPx else 0, looks[i], m,
                        onMeasured = { sizes[tiles[i]] = it },
                        onDrop = { from, zone -> drop(from, i, zone) },
                        onZoom = ::zoom,
                        onClose = { model.closePane(tiles[i]) },
                        onCloseTile = { closeTile(tiles[i]) },
                        onMinimise = if (canPark(tiles[i])) ({ minimise(tiles[i]) }) else null,
                        onFile = { shown = it },
                        onChanges = { changesOf = tiles[i] },
                        onName = { namingPane = tiles[i] },
                        onShare = { model.shareOpen = tiles[i] },
                        onPrompt = { model.used(); focusedIndex = i; fieldFocus.request() },
                        ghost = if (i == index) ghost else null,
                        menu = headerMenu == tiles[i],
                        onMenu = { headerMenu = tiles[i] },
                        onMenuClose = { headerMenu = null },
                        onPartner = { beside(tiles[i], it) },
                        onAcross = if (tiles.size > 1) ({ h -> across(tiles[i], h) }) else null,
                        acrossNow = { h -> Tiles.isAcross(shape, i, h) },
                    ) {
                        // A tap in the tiles: the view is in use.
                        model.used()
                        emptyFocused = false
                        focusedIndex = i
                        focus.requestFocus()
                    }
                }
            }
            // The empty tile: one more tile beside the others (below them on a tall screen), or,
            // with the tiles at their cap, in the focused tile's place.
            val drawn = if (empty != null && !emptyOverFocused) WindowLayout.Node.Split(landscape, listOf(shape, WindowLayout.Node.Leaf(tiles.size)), "empty") else shape
            val withEmpty: @Composable (Int, Modifier) -> Unit = { i, m ->
                if (empty != null && (i == tiles.size || (emptyOverFocused && i == index))) key("empty") {
                    EmptyTile(model, emptyFocused, m) { emptyFocused = true }
                } else tile(i, m)
            }
            Tree(drawn, weights, Modifier.fillMaxSize(), dropping = tiles.size > 1, onAcross = ::lay, groupOf = { groups[tiles.getOrNull(it) ?: ""] }, withEmpty)
        }
        Rule()
        if (minimised.isNotEmpty()) MinimisedRow(model, minimised, ::canPark, menu = chipMenu, onMenuClose = { chipMenu = null }, onHold = { chipMenu = it }) { show(it) }
        // Refusals and notices pass, as the browser's toasts do.
        model.sendError?.let { Text(" ! $it", color = p.alert, modifier = Modifier.padding(horizontal = 4.dp)) }
        model.told?.let { Text(" $it", color = p.dim, modifier = Modifier.padding(horizontal = 4.dp)) }
        LaunchedEffect(model.told) { if (model.told != null) { delay(4000); model.told = null } }
        LaunchedEffect(model.sendError) { if (model.sendError != null) { delay(4000); model.sendError = null } }
        val pane = state.pane
        when {
            empty != null && emptyFocused -> Text(" new pane · pick where it starts", color = p.dim, modifier = Modifier.padding(4.dp))
            pane == null -> Text(" …", color = p.dim, modifier = Modifier.padding(4.dp))
            !pane.writable -> Text(" read-only · ${pane.address}", color = p.dim, modifier = Modifier.padding(4.dp))
            else -> InputBar(model, state, fieldFocus, onGrow = { slackPx = it }) { gained -> lineFocused = gained; if (gained && hardware && !ime) keyboard?.hide() }
        }
        Text(
            (if (direct) "direct · " else "") + (state.error?.let { "! $it" } ?: state.updated.ifEmpty { "connecting" }),
            color = if (state.error != null) p.alert else p.faint, maxLines = 1,
            style = LocalTextStyle.current.copy(fontSize = 10.sp), modifier = Modifier.padding(horizontal = 6.dp),
        )
    }
}

/** An arrangement the view came from, to go back to: after a zoom out, or a tile closed. */
private class Saved(val panes: List<String>, val layout: Layout, val custom: WindowLayout.Node?, val weights: Map<String, List<Float>>)

/** What the view keeps across its own changes of panes: the arrangement to go back to, who is focused next, when it was last changed here, the layout last sent. */
private class Remembered {
    var unzoomed: Saved? = null
    var carried: Saved? = null
    var focusNext: String? = null
    var touched = 0L
    var sent = ""
    var count = 0
    var moves = 0
    /** The arrangement the view last had for each count of tiles, for `▦` from one tile. */
    val lastFor = HashMap<Int, Layout>()
}

/** How several panes share the screen: a preset by count, or a tree made here ([CUSTOM]). */
enum class Layout(val word: String) {
    ROW("row"), COLUMN("column"), GRID("grid"), MAIN_LEFT("main-left"), MAIN_TOP("main-top"), CUSTOM("custom");

    companion object {
        /** The arrangement a desk names, when it is one of ours and fits [n] tiles; null otherwise. */
        fun from(word: String, n: Int): Layout? = entries.firstOrNull { it.word == word }?.takeIf { it == CUSTOM || it in options(n) }

        /** Two panes split one way or the other; three and four add a main pane and, for four, a grid. */
        fun options(n: Int): List<Layout> = when {
            n <= 2 -> listOf(ROW, COLUMN)
            n == 3 -> listOf(ROW, COLUMN, MAIN_LEFT, MAIN_TOP)
            else -> listOf(ROW, COLUMN, GRID, MAIN_LEFT, MAIN_TOP)
        }
    }

    /** The next preset; from a made tree, the first. */
    fun next(n: Int): Layout {
        val all = options(n)
        return all[(all.indexOf(this) + 1) % all.size]
    }

    /** The arrangement as the tree of splits [Tree] draws, its leaves the tile indexes, every split keyed. */
    fun tree(n: Int): WindowLayout.Node {
        val all: List<WindowLayout.Node> = (0 until n).map { WindowLayout.Node.Leaf(it) }
        fun split(horizontal: Boolean, kids: List<WindowLayout.Node>) = if (kids.size == 1) kids[0] else WindowLayout.Node.Split(horizontal, kids)
        if (n <= 1) return all.firstOrNull() ?: WindowLayout.Node.Leaf(0)
        return Tiles.relabel(when (this) {
            ROW, CUSTOM -> split(true, all)
            COLUMN -> split(false, all)
            MAIN_LEFT -> split(true, listOf(all[0], split(false, all.drop(1))))
            MAIN_TOP -> split(false, listOf(all[0], split(true, all.drop(1))))
            GRID -> split(false, listOf(split(true, all.take((n + 1) / 2)), split(true, all.drop((n + 1) / 2))))
        })
    }
}

/**
 * The tree of splits: a leaf is a tile, a split a row or a column sharing the space by its
 * shares, with a bar between neighbours that drags the split and, while a header is dragged,
 * takes it to lay the pane across the split, first or last by which half it lands on. The bar
 * between two tiles of one group (see [Groups]) carries the chain in the talk hue.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Tree(
    node: WindowLayout.Node, weights: SnapshotStateMap<String, List<Float>>, modifier: Modifier, dropping: Boolean,
    onAcross: (from: String, key: String, horizontal: Boolean, first: Boolean) -> Unit, groupOf: (Int) -> Int? = { null }, tile: @Composable (Int, Modifier) -> Unit,
) {
    val p = LocalPalette.current
    when (node) {
        is WindowLayout.Node.Leaf -> tile(node.index, modifier)
        is WindowLayout.Node.Split -> BoxWithConstraints(modifier) {
            val n = node.children.size
            val total = (if (node.horizontal) constraints.maxWidth else constraints.maxHeight).toFloat().coerceAtLeast(1f)
            val w = weights[node.key]?.takeIf { it.size == n } ?: Tiles.equal(n)
            fun drag(k: Int, px: Float) { weights[node.key] = Tiles.drag(weights[node.key]?.takeIf { it.size == n } ?: Tiles.equal(n), k, px / total) }
            val bar: @Composable (Int) -> Unit = { k ->
                var bounds by remember { mutableStateOf<Rect?>(null) }
                // Two tiles of one group side by side: the chain between them.
                val a = node.children[k] as? WindowLayout.Node.Leaf
                val b = node.children[k + 1] as? WindowLayout.Node.Leaf
                val chained = a != null && b != null && groupOf(a.index) != null && groupOf(a.index) == groupOf(b.index)
                // The target outlives the tree it was made for: it drops into the latest one.
                val across by rememberUpdatedState(onAcross)
                val target = remember(node.key, k) {
                    object : DragAndDropTarget {
                        override fun onDrop(event: DragAndDropEvent): Boolean {
                            val e = event.toAndroidDragEvent()
                            val from = dragged(e) ?: return false
                            val b = bounds ?: return false
                            across(from, node.key, !node.horizontal, if (node.horizontal) e.y < b.center.y else e.x < b.center.x)
                            return true
                        }
                    }
                }
                Box(
                    Modifier.then(if (node.horizontal) Modifier.fillMaxHeight().width(10.dp) else Modifier.fillMaxWidth().height(10.dp))
                        .background(p.bg)
                        .onGloballyPositioned { bounds = it.boundsInRoot() }
                        .then(if (dropping) Modifier.dragAndDropTarget(shouldStartDragAndDrop = { it.mimeTypes().contains(MIME) }, target = target) else Modifier)
                        .pointerInput(node.key, k) { detectDragGestures { change, delta -> change.consume(); drag(k, if (node.horizontal) delta.x else delta.y) } },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.then(if (node.horizontal) Modifier.fillMaxHeight(0.3f).width(2.dp) else Modifier.fillMaxWidth(0.3f).height(2.dp)).background(if (chained) p.talk.copy(alpha = 0.4f) else p.dim))
                    if (chained) Chain(p.talk, node.horizontal, Modifier.testTag("divider-chain"))
                }
            }
            if (node.horizontal) {
                Row(Modifier.fillMaxSize()) {
                    node.children.forEachIndexed { k, c ->
                        Tree(c, weights, Modifier.fillMaxHeight().weight(w[k].coerceAtLeast(0.01f)), dropping, onAcross, groupOf, tile)
                        if (k < n - 1) bar(k)
                    }
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    node.children.forEachIndexed { k, c ->
                        Tree(c, weights, Modifier.fillMaxWidth().weight(w[k].coerceAtLeast(0.01f)), dropping, onAcross, groupOf, tile)
                        if (k < n - 1) bar(k)
                    }
                }
            }
        }
    }
}

/**
 * The ink a pane's state writes a tab's or a header's name in: a waiting pane's in the theme's
 * brightest ink, every other in the ink. Waiting is a glow, never a filled ground.
 */
@Composable
private fun inkOf(status: Lens.Status?): Color {
    val p = LocalPalette.current
    return if (status == Lens.Status.WAITING) p.bright else p.ink
}

/** The dimmer ink for a status and the folder. */
@Composable
private fun dimOf(status: Lens.Status?, ink: Color): Color = LocalPalette.current.dim

/** The mail count's colour: the talk hue, on a waiting header too. */
@Composable
private fun mailOf(status: Lens.Status?, ink: Color): Color = LocalPalette.current.talk

/** A colour laid over the ground at [alpha], as one opaque colour. */
private fun tinted(c: Color, alpha: Float, ground: Color): Color = c.copy(alpha = alpha).compositeOver(ground)

/**
 * Every pane the token may read, each painted with its state: attention colour when it waits for
 * you, plain otherwise with the ring while it works; the parked panes are the minimised row's,
 * not the strip's. Open panes have a thick border, the focused one the thickest and its name in bold.
 * Tapping a closed one swaps it into the focused tile; held and let go in place, the
 * drag-and-drop long press without a move, it opens its menu, whose first row opens it beside, as the browser's Shift+click does; held and moved, it drags as a
 * header does, to be dropped on a tile or a divider.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Tabs(
    model: AppModel, open: List<String>, minimised: List<String>, focused: String, now: Long, modifier: Modifier,
    onTap: (String) -> Unit, onHold: (String) -> Unit, menu: String?, onMenuClose: () -> Unit, onBeside: (String) -> Unit, onPartner: (String, String) -> Unit,
) {
    val p = LocalPalette.current
    val panes = ArrayList<Pair<String, Pane?>>()
    for (pane in model.panes) if (pane.key !in minimised) panes.add(pane.key to pane)
    for (a in open) if (panes.none { it.first == a }) panes.add(a to model.view(a).pane)
    // The tabs of a group side by side inside one frame in the talk hue; a parked tab (a reader's
    // open tile) last and outside any frame; the strip's items are the runs.
    val groups = remember(model.panes) { Groups.of(model.panes) }
    val runs = Groups.strip(panes, groups, { it.first }) { it.second?.later == true }
    val list = rememberLazyListState()
    LaunchedEffect(focused, runs.size) { runs.indexOfFirst { r -> r.rows.any { it.first == focused } }.takeIf { it >= 0 }?.let { list.animateScrollToItem(it) } }
    // The drag handler runs on from the tab's first composition: it holds the latest view.
    val hold by rememberUpdatedState(onHold)
    LazyRow(modifier.background(p.bg), state = list, verticalAlignment = Alignment.CenterVertically) {
        items(runs, key = { it.rows.first().first }) { run ->
            val frame = if (run.group != null) Modifier.padding(end = 4.dp).border(1.dp, p.talk).padding(1.dp).testTag("group:${run.group}") else Modifier
            Row(frame, verticalAlignment = Alignment.CenterVertically) {
                for ((address, pane) in run.rows) {
                    val isOpen = address in open
                    val isFocused = address == focused
                    val status = pane?.let { model.status(it, now) }
                    val ink = inkOf(status)
                    val waiting = status == Lens.Status.WAITING
                    // In the view: a box, its border and its ground (34 %) in the directory's
                    // colour, the ink where there is none. Not in the view: no box, stepped back to
                    // six tenths. Waiting, in the view or not: the ink's glow, never dimmed. No tab is
                    // bold; the focused one has the accent's bar under it.
                    val dir = p.dir(model.colourOf(pane)) ?: p.ink
                    val box = if (isOpen) Modifier.border(1.dp, dir).background(tinted(dir, TileLook.HEADER_TINT, p.bg)) else Modifier
                    val bar = if (isFocused) Modifier.drawBehind { drawRect(p.accent, topLeft = Offset(0f, size.height - 3.dp.toPx()), size = Size(size.width, 3.dp.toPx())) } else Modifier
                    // The drag source comes before the border and the ground, so the whole painted
                    // tab is what travels under the finger.
                    Row(
                        Modifier.padding(4.dp)
                            .then(if (waiting) Modifier.glow(p.ink, pulse()) else Modifier)
                            .clickable { onTap(address) }
                            .dragAndDropSource {
                                // The drag starts with the first movement after the long press; let
                                // go in place, the hold opens the pane's menu, as does a drag nothing
                                // took (the view's root reads how it ended).
                                var moved = false
                                detectDragGesturesAfterLongPress(
                                    onDragStart = { moved = false },
                                    onDragEnd = { if (!moved) hold(address) },
                                ) { _, _ -> if (!moved) { moved = true; startTransfer(DragAndDropTransferData(paneClip(address), localState = Dragged(address, tab = true))) } }
                            }
                            .then(box).then(if (waiting) Modifier.border(1.dp, p.ink) else Modifier).then(bar)
                            .alpha(if (isOpen || waiting) 1f else 0.6f)
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                            .testTag("tab:${Keys.address(address)}"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // The directory's mark ties a tab back to its project: the strip is never grouped.
                        DirMark(model.colourOf(pane))
                        if (status != null && status != Lens.Status.QUIET) { StatusCell(status, pane?.attention?.kind, p.ink) }
                        if (pane != null) PaneName(pane, ink, dimOf(status, ink), tab = true, mail = mailOf(status, ink), onMail = { model.mailOpen = MailTarget(address) })
                        else Text(Keys.address(address).substringAfter('/'), color = ink, maxLines = 1, style = LocalTextStyle.current.copy(shadow = null))
                        if (menu == address) PaneMenu(model, address, onBeside = { onBeside(address) }, onClose = onMenuClose, onPartner = { onPartner(address, it) })
                    }
                }
            }
        }
    }
}

/**
 * The minimised row: the panes parked for later, less the tiles, as tabs right above the keys,
 * each with the moon, the glyph of what waits underneath dimmed and its name, painted from the
 * listing (nothing of its own is read); a tap wakes the pane and brings it back as a tile.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MinimisedRow(model: AppModel, keys: List<String>, canWake: (String) -> Boolean, menu: String?, onMenuClose: () -> Unit, onHold: (String) -> Unit, onTap: (String) -> Unit) {
    val p = LocalPalette.current
    Row(Modifier.fillMaxWidth().background(p.bg).horizontalScroll(rememberScrollState()).testTag("minimised"), verticalAlignment = Alignment.CenterVertically) {
        Text(" _ ", color = p.faint, maxLines = 1)
        for (k in keys) key(k) {
            val pane = model.panes.firstOrNull { it.key == k }
            val kind = pane?.attention?.kind
            // A chip the token can wake lifts on a long press and drags into the view as a tab
            // does: the drop wakes it and places it. Let go in place, its menu opens, *wake* first.
            val hold by rememberUpdatedState(onHold)
            Row(
                Modifier.padding(2.dp).clickable { onTap(k) }
                    .then(if (canWake(k)) Modifier.dragAndDropSource {
                        var moved = false
                        detectDragGesturesAfterLongPress(
                            onDragStart = { moved = false },
                            onDragEnd = { if (!moved) hold(k) },
                        ) { _, _ -> if (!moved) { moved = true; startTransfer(DragAndDropTransferData(paneClip(k), localState = Dragged(k, tab = true, chip = true))) } }
                    } else Modifier)
                    .border(1.dp, p.ink).background(p.panel).padding(horizontal = 8.dp, vertical = 4.dp).testTag("minimised:${Keys.address(k)}"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Mark(Lens.Status.LATER, kind, p.ink)
                if (kind != null) Text(" · ${Lens.glyph(Lens.Status.WAITING, kind)}", color = p.dim, maxLines = 1)
                Text(" ", maxLines = 1)
                DirMark(model.colourOf(pane))
                if (pane != null) PaneName(pane, p.ink, p.dim, tab = true, mail = p.talk, onMail = { model.mailOpen = MailTarget(k) })
                else Text(Keys.address(k).substringAfter('/'), color = p.ink, maxLines = 1, style = LocalTextStyle.current.copy(shadow = null))
                if (menu == k) PaneMenu(model, k, onBeside = null, onClose = onMenuClose, onWake = { onTap(k) })
            }
        }
    }
    Rule()
}

/**
 * The `+` menu: one more pane beside the focused one, a session on its host, the minimised
 * panes, then every other pane by hub, host and session; a pick becomes a tile.
 */
@Composable
private fun AddMenuPopup(model: AppModel, addresses: List<String>, tiles: List<String>, minimised: List<String>, focused: String, now: Long, onClose: () -> Unit, onPick: (String) -> Unit) {
    val p = LocalPalette.current
    val rows = AddMenu.rows(model.panes, model.hosts, tiles, minimised, focused) { model.hubName(it) }
    BackHandler(onBack = onClose)
    Popup(alignment = Alignment.TopEnd, onDismissRequest = onClose, properties = PopupProperties(focusable = true)) {
        Column(
            Modifier.width(300.dp).border(1.dp, p.ink).background(p.panel).padding(4.dp).testTag("add-menu")
                .then(Modifier.heightIn(max = 420.dp)).verticalScroll(rememberScrollState()),
        ) {
            val item: @Composable (String, String?, String?, Lens.Agent?, () -> Unit) -> Unit = { label, place, reason, agent, act ->
                Row(
                    Modifier.fillMaxWidth().clickable(enabled = reason == null, onClick = act).padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (agent != null) { AgentMark(agent); Text(" ", maxLines = 1) }
                    // The name keeps its width; the place after it takes the rest, cut with an ellipsis.
                    Text(label, color = if (reason == null) p.ink else p.faint, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    (reason ?: place)?.let { Text("  $it", color = p.dim, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false)) }
                }
            }
            for (row in rows) when (row) {
                is AddMenu.Row.NewPane -> item("+ pane", "beside ${row.pane.tab}", row.reason, null) {
                    onClose(); model.newPane(row.pane, into = addresses)
                }
                is AddMenu.Row.NewSession -> item("+ session", "on ${row.host}", row.reason, null) {
                    onClose(); model.createError = null; model.naming = Naming(row.hub, row.host, into = addresses)
                }
                is AddMenu.Row.Rule -> Rule(Modifier.padding(vertical = 2.dp))
                is AddMenu.Row.Heading -> Text(row.text, color = p.dim, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp))
                is AddMenu.Row.Item -> {
                    val g = Lens.glyph(model.status(row.pane, now), row.pane.attention?.kind)?.let { "$it " } ?: ""
                    item("$g${row.pane.tab}", row.pane.place, null, Lens.agent(row.pane)) { onClose(); onPick(row.pane.key) }
                }
            }
            if (rows.isEmpty()) Text("nothing to add", color = p.dim, modifier = Modifier.padding(4.dp))
        }
    }
}

/** The current time in seconds, refreshed every few seconds so working marks age out. */
@Composable
fun ticker(): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis() / 1000) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(5_000)
            now = System.currentTimeMillis() / 1000
        }
    }
    return now
}

/**
 * Focus for the text field, which leaves the screen while a clip records or is heard. Asked for
 * then, it is given once the field is back; asking the requester directly would throw.
 */
private class FieldFocus {
    val requester = FocusRequester()
    var wanted by mutableStateOf(false)
        private set

    fun request() { wanted = true }

    fun give() {
        wanted = false
        requester.requestFocus()
    }
}

/**
 * Esc pinned left, Enter pinned right, the other keys scrolling between; under them the command
 * row for the program in the pane, when it has one; then the text line, with the file button
 * where the host has an inbox and the microphone button when the hub has a transcriber.
 */
@Composable
private fun InputBar(model: AppModel, state: PaneState, fieldFocus: FieldFocus, onGrow: (Int) -> Unit, onFieldFocus: (Boolean) -> Unit) {
    val p = LocalPalette.current
    val line = key(state.address) { rememberTextFieldState() }
    // Typing into the line is use of the view, whether or not it is sent: another client's desk waits.
    LaunchedEffect(line) { snapshotFlow { line.text.toString() }.drop(1).collect { model.used() } }
    val text = line.text.toString()
    // The ghost word on the line: the rest of a known line after the text, for a shell pane,
    // taken by a tap on it, a swipe right, → in the key row or a hardware Right at the end of
    // the text; send sends the text as typed.
    val shellPane = state.pane?.let { Commands.isShell(it.command) && it.writable } == true
    val ghost = if (shellPane && model.settings.suggest && text.isNotEmpty() && '\n' !in text) {
        val rows = remember(state.content) { state.content.lines().map { Ansi.plain(it) } }
        Suggest.completion(text, model.recent + Suggest.screenCommands(rows) + Commands.SHELL.map { it.text }, state.listing?.let { Names.index(it.entries) }) ?: ""
    } else ""
    fun send(enter: Boolean) {
        if (text.isEmpty() && !enter) return
        model.type(state.key, text, enter)
        line.clearText()
    }
    // A ghost, or its first word, taken into the field: the caret after it, the line focused, nothing sent.
    fun take(part: String) {
        line.setTextAndPlaceCursorAtEnd(text + part)
        fieldFocus.request()
    }
    val busy = state.busy

    // Files for the pane's program: from the keyboard or a pasted clip through the line, from
    // the picker through ⇪, from a share through the chooser. Each path lands on the line with
    // a space after it, focused; nothing is sent. A host without an inbox is told about.
    LaunchedEffect(state.address) { model.probeInbox(state.key) }
    val takes = model.takesFiles(state.key)
    val sending = state.sending
    fun files(uris: List<Uri>) {
        if (uris.isEmpty()) return
        if (takes == false) model.sendError = "No inbox on ${state.pane?.host ?: state.address.substringBefore('/')}: its agent needs --inbox"
        else model.sendFiles(state.key, uris)
    }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { files(it) }
    LaunchedEffect(state.landed) {
        if (state.landed.isEmpty()) return@LaunchedEffect
        var t = line.text.toString()
        for (path in state.landed) t = Files.onLine(t, path)
        state.landed = emptyList()
        line.setTextAndPlaceCursorAtEnd(t)
        fieldFocus.request()
    }

    // The microphone: a clip for the hub's transcriber, its words onto the line to be read
    // before send. The recorder reports from its own thread; the main one draws.
    val context = LocalContext.current
    val main = remember { Handler(Looper.getMainLooper()) }
    var recorder by remember(state.address) { mutableStateOf<Recorder?>(null) }
    var meter by remember { mutableStateOf(Clip.meter(emptyList())) }
    var seconds by remember { mutableIntStateOf(0) }
    var hearing by remember { mutableStateOf(false) }
    LaunchedEffect(busy) { if (!busy) hearing = false }
    fun stopClip() {
        val r = recorder ?: return
        recorder = null
        val clip = r.stop()
        if (!clip.sendable) {
            model.sendError = "Too short"
            return
        }
        hearing = model.transcribe(state.key, clip.wav()) { heard ->
            val t = line.text.toString()
            line.setTextAndPlaceCursorAtEnd(if (t.isEmpty()) heard else "$t $heard")
            fieldFocus.request()
        }
    }
    fun startClip() {
        if (recorder != null) return
        meter = Clip.meter(emptyList())
        seconds = 0
        val r = Recorder(
            onFrame = { c -> main.post { meter = Clip.meter(c.levels); seconds = c.seconds.toInt() } },
            onFull = { main.post { stopClip() } },
        )
        if (r.start()) recorder = r else model.sendError = "No microphone"
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startClip() else model.sendError = "Microphone refused"
    }
    fun speak() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) startClip()
        else ask.launch(Manifest.permission.RECORD_AUDIO)
    }
    fun dropClip() {
        recorder?.cancel()
        recorder = null
    }
    // The keyboard panel, for this pane; back closes it.
    var board by rememberSaveable(state.address) { mutableStateOf(false) }
    val writable = state.pane?.mode == "write"
    BackHandler(enabled = board && recorder == null) { board = false }
    BackHandler(enabled = recorder != null) { dropClip() }
    DisposableEffect(state.address) { onDispose { dropClip() } }
    if (board && writable) state.pane?.let { KeyboardPanel(model, state.key, it.host) { board = false } }
    // The keys tinted by group, the commands by tone: border and ground, never the ink.
    Row(Modifier.fillMaxWidth().padding(horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Btn("Esc", { model.key(state.key, "Escape") }, enabled = !busy, tint = p.tint(Input.group("Escape")))
        LazyRow(Modifier.weight(1f)) {
            items(Input.KEYS.filter { it.first != "Escape" && it.first != "Enter" }, key = { it.first }) { (name, label) ->
                // → takes the line's ghost into the field while one is drawn; a console key otherwise.
                Btn(label, { Ghost.take(name, atEnd = true, ghost = ghost)?.let(::take) ?: model.key(state.key, name) }, enabled = !busy, tint = p.tint(Input.group(name)))
            }
        }
        Btn("Enter", { model.key(state.key, "Enter") }, enabled = !busy, tint = p.tint(Input.group("Enter")))
    }
    state.pane?.let { Commands.forPane(it, model.recent) }?.let { (kind, commands) ->
        val shell = kind == Commands.Kind.SHELL
        val fixed = if (shell) Commands.SHELL.size else commands.size
        Row(Modifier.fillMaxWidth().padding(horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            if (shell) Text(" $ ", color = p.dim, maxLines = 1)
            else { Text(" ", maxLines = 1); AgentMark(Lens.agent(state.pane!!)); Text(" ", maxLines = 1) }
            LazyRow(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                itemsIndexed(commands, key = { _, c -> c.text }) { i, c ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (i == fixed) Text(" │ ", color = p.faint, maxLines = 1)
                        if (c.agent != null) { Text(" ", maxLines = 1); AgentMark(c.agent) }
                        Btn(c.label, {
                            if (c.send) model.type(state.key, c.text, enter = true)
                            else { line.setTextAndPlaceCursorAtEnd(c.text); fieldFocus.request() }
                        }, enabled = !busy, tint = p.tint(c.tone))
                    }
                }
            }
        }
    }
    // While a word is being typed, what the program takes is offered above the line, then the
    // words on the pane's screen, dimmer; a tap takes one. Nothing the hub said is ever offered.
    val words = remember(state.content) { Complete.screenWords(state.content) }
    val picks = if (recorder != null || hearing || sending != null) emptyList() else state.pane?.let { Complete.offers(it, text, text.length, model.recent, words) }.orEmpty()
    if (picks.isNotEmpty()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(" ⇥ ", color = p.faint, maxLines = 1)
            LazyRow(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                items(picks, key = { it.text }) { c ->
                    Btn(if (c.word) "${c.text} ⇥" else c.text, { line.setTextAndPlaceCursorAtEnd(Complete.take(text, text.length, c.text).first); fieldFocus.request() }, enabled = !busy)
                }
            }
        }
    }
    // The field's height beyond one row is the view's to know: it is not a resize.
    var oneRow by remember { mutableIntStateOf(Int.MAX_VALUE) }
    // The microphone sits between the line and the sending keys in every state, so a press and
    // its release are one gesture even though the line gives way to the meter in between.
    var pressedIdle by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        when {
            recorder != null -> {
                Text("● ", color = p.alert, maxLines = 1)
                Text(
                    "$meter $seconds s · tap to stop", color = p.ink, maxLines = 1,
                    modifier = Modifier.weight(1f).padding(vertical = 4.dp).border(1.dp, p.ink).clickable { stopClip() }.padding(horizontal = 6.dp, vertical = 6.dp),
                )
            }
            hearing -> {
                Text("> ", color = p.dim, maxLines = 1)
                Text("⟳ hearing…", color = p.dim, maxLines = 1, modifier = Modifier.weight(1f).padding(vertical = 4.dp).border(1.dp, p.dim).padding(horizontal = 6.dp, vertical = 6.dp))
            }
            sending != null -> {
                Text("> ", color = p.dim, maxLines = 1)
                Text(sending, color = p.dim, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(vertical = 4.dp).border(1.dp, p.dim).padding(horizontal = 6.dp, vertical = 6.dp))
            }
            else -> {
                LaunchedEffect(fieldFocus.wanted) { if (fieldFocus.wanted) fieldFocus.give() }
                Line(
                    ">", line,
                    Modifier.weight(1f).onSizeChanged { size -> oneRow = minOf(oneRow, size.height); onGrow((size.height - oneRow).coerceAtLeast(0)) },
                    hint = state.pane?.label ?: "",
                    keyboard = KeyboardOptions(capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false, imeAction = ImeAction.Send),
                    focusRequester = fieldFocus.requester,
                    onFocus = onFieldFocus,
                    maxLines = 6,
                    ghost = ghost,
                    onGhost = ::take,
                    onSend = { send(true) },
                    onContent = ::files,
                )
            }
        }
        Btn("⌨\uFE0E", { board = !board }, selected = board, enabled = writable, modifier = Modifier.testTag("keyboard-open"))
        if (takes == true) Btn("⇪", { pick.launch(arrayOf("*/*")) }, enabled = !busy && sending == null, modifier = Modifier.testTag("files"))
        // Held, it records until the finger lifts; tapped, it records and the next tap stops.
        if (model.transcriber(state.key)) {
            Btn(
                if (recorder != null) "■" else "◉", {}, enabled = !busy && !hearing,
                onDown = { pressedIdle = recorder == null; if (pressedIdle) speak() },
                onUp = { held -> if (held || !pressedIdle) stopClip() },
            )
        }
        when {
            recorder != null -> Btn("cancel", { dropClip() })
            hearing || sending != null -> Btn("⏎", {}, enabled = false)
            else -> {
                Btn("type", { send(false) }, enabled = !busy && text.isNotEmpty())
                Btn("⏎", { send(true) }, enabled = !busy, modifier = Modifier.testTag("send"))
            }
        }
    }
}

/**
 * A pane: a header painted with its state, then its rows in colour, newest at the bottom, scrolling
 * back through what the hub sent. With fit the host pane is sized to the tile at the text setting;
 * otherwise the pane's own width is scaled to fit (or reflowed, by setting), pinch zooms.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun PaneTile(
    model: AppModel, address: String, focused: Boolean, several: Boolean, grouped: Boolean, shared: Boolean, siblings: Boolean,
    sole: Boolean, windowFit: Boolean, expected: WindowLayout.Size?, now: Long, slackPx: Int, look: TileLook.Look, modifier: Modifier,
    onMeasured: (WindowLayout.Size) -> Unit, onDrop: (String, Tiles.Zone) -> Unit, onZoom: () -> Unit, onClose: () -> Unit, onCloseTile: () -> Unit,
    onMinimise: (() -> Unit)?, onFile: (Shown) -> Unit, onChanges: () -> Unit, onName: () -> Unit, onShare: () -> Unit, onPrompt: () -> Unit, ghost: String? = null,
    menu: Boolean = false, onMenu: () -> Unit = {}, onMenuClose: () -> Unit = {}, onPartner: (String) -> Unit = {},
    onAcross: ((Boolean) -> Unit)? = null, acrossNow: (Boolean) -> Boolean = { false }, onFocus: () -> Unit,
) {
    // Another tile of this window carries the size: this one is held. With the window fitted as
    // one ([windowFit]) the view sends the size and this tile is [expected] to be its share.
    // [sole] says this is the only open tile of its window, which sizes the window itself.
    var asking by remember(address) { mutableStateOf(false) }
    val p = LocalPalette.current
    val state = model.view(address)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    // The focused tile reads at the setting, the others at half the pace.
    val every = model.settings.refreshSeconds * (if (focused) 1 else 2)
    LaunchedEffect(address, every) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                model.pollOnce(address)
                delay(every * 1000L)
            }
        }
    }

    val pane = state.pane
    val status = pane?.let { model.status(it, now) }
    val ink = inkOf(status)
    // A writable pane on a host with preview roots is asked for its repository's changes every
    // ten seconds, for the count in the header.
    val tracks = pane?.writable == true && model.hostPreviews(address)
    LaunchedEffect(address, tracks) {
        if (!tracks) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                model.fetchChanges(address)
                delay(10_000)
            }
        }
    }
    // A writer's shell pane under a root has its directory listed, so the names on its screen
    // are links: every two seconds when focused, five otherwise, and at once when it changes.
    val cwd = if (model.settings.names && pane != null && Commands.isShell(pane.command) && model.hostLists(address)) model.cwdOf(address) else null
    LaunchedEffect(address, cwd, focused) {
        if (cwd == null) { model.dropListing(address); return@LaunchedEffect }
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                model.fetchListing(address)
                delay(if (focused) 2_000L else 5_000L)
            }
        }
    }
    val names = remember(state.listing, cwd) { if (cwd != null) state.listing?.let { Names.index(it.entries) } ?: Names.Index.EMPTY else Names.Index.EMPTY }
    // A header or a tab dropped here: on the middle it swaps the two panes, on an edge it splits
    // this tile's place that way. The target outlives the view it was made for: it drops into
    // the latest one. Its own pane it refuses: that drag changed nothing, and the view's root
    // opens the menu where it started.
    var bounds by remember { mutableStateOf<Rect?>(null) }
    val dropped by rememberUpdatedState(onDrop)
    val target = remember(address) {
        object : DragAndDropTarget {
            override fun onDrop(event: DragAndDropEvent): Boolean {
                val e = event.toAndroidDragEvent()
                val from = dragged(e) ?: return false
                if (from == address) return false
                val b = bounds
                val zone = if (b == null || b.width <= 0f || b.height <= 0f) Tiles.Zone.SWAP else Tiles.zoneAt((e.x - b.left) / b.width, (e.y - b.top) / b.height)
                dropped(from, zone)
                return true
            }
        }
    }
    val waiting = status == Lens.Status.WAITING
    val dirColour = p.dir(model.colourOf(model.panes.firstOrNull { it.key == address } ?: state.pane))
    // Among several tiles the waiting tile's is the only frame that glows: its shadow in the ink,
    // outside its box so nothing around it moves, and its border in the ink (on paper, which has
    // no glow, a line of the ink twice as thick). The focused tile has the accent's bar and the
    // bold name, and a border in the dim ink like the rest; one tile is never framed.
    val glow = if (waiting && several && !p.light) Modifier.glow(p.ink, pulse()) else Modifier
    // A tile of a group wears one thin dimmed edge in the talk hue.
    val edgeColour = if (waiting && several) p.ink else if (grouped) p.talk.copy(alpha = 0.4f) else p.faint
    val edge: Dp = if (waiting && several && p.light) 2.dp else 1.dp
    Column(
        modifier.padding(2.dp).then(glow).border(edge, edgeColour).clickable(onClick = onFocus)
            .onGloballyPositioned { bounds = it.boundsInRoot() }
            .dragAndDropTarget(shouldStartDragAndDrop = { it.mimeTypes().contains(MIME) }, target = target)
            .testTag("tile:${Keys.address(address)}"),
    ) {
        // The header drags by a long press, with another tile to drop it on, the whole painted
        // header under the finger; held and let go in place, it opens the pane's menu, as does a
        // drag nothing took (the view's root reads how it ended); a double tap zooms the pane.
        val held by rememberUpdatedState(onMenu)
        val header = Modifier.fillMaxWidth()
            .then(if (several) Modifier.dragAndDropSource {
                var moved = false
                detectDragGesturesAfterLongPress(
                    onDragStart = { moved = false },
                    onDragEnd = { if (!moved) held() },
                ) { _, _ -> if (!moved) { moved = true; startTransfer(DragAndDropTransferData(paneClip(address), localState = Dragged(address, tab = false))) } }
            } else Modifier.pointerInput(address) {
                // Alone, the header has nowhere to go: the hold opens the menu when let go, moved or not.
                detectDragGesturesAfterLongPress(onDragEnd = { held() }) { _, _ -> }
            })
            // The header's ground tinted with the directory's colour, a line of it under the
            // header, and a rule two pixels wide at its left edge; the focused tile's accent bar
            // along its top. A waiting header keeps its tint: the state is the glow and the chip.
            .background(dirColour?.let { tinted(it, look.headerTint, p.panel) } ?: p.panel)
            .then(dirColour?.let { c -> Modifier.drawBehind {
                drawRect(c, size = Size(2.dp.toPx(), size.height))
                drawRect(c, topLeft = Offset(0f, size.height - 1.dp.toPx()), size = Size(size.width, 1.dp.toPx()))
            } } ?: Modifier)
            .then(if (several && focused) Modifier.drawBehind { drawRect(p.accent, size = Size(size.width, 3.dp.toPx())) } else Modifier)
            .alpha(look.header)
            .padding(horizontal = 4.dp, vertical = 2.dp)
            .pointerInput(address) { detectTapGestures(onDoubleTap = { onZoom() }, onTap = { onFocus() }) }
            .testTag("header")
        // Held: the host did not keep this phone's size. Another terminal holds the window, its
        // floor (20 columns a pane) is wider than the tile, another tile of the window carries the
        // fit, or a one-window fit gave this pane another share. The header says so, in the alert
        // colour, and the screen is drawn scaled to the tile, as with fit off (TileScale).
        // Held is the host's word, on the last fit's answer; an agent that never says it leaves
        // the size that came back to be compared with the one asked.
        val heldSize = pane?.writable == true && TileFit.heldSize(shared, state.fitHeld, windowFit, expected, pane.width, pane.height, state.fitKey)
        // Who holds it: another client's fit is named, and the client touched last wins (below).
        val holder = Held.of(heldSize && !shared, pane?.sizedBy, model.clientLabel)
        // Drawn at the floor and clipped: the header's size says so (set by the screen below).
        var clipped by remember(address) { mutableStateOf(false) }
        Row(header, verticalAlignment = Alignment.CenterVertically) {
            // The status first, before the mark: its place kept when there is none.
            StatusCell(status?.takeIf { it != Lens.Status.QUIET }, pane?.attention?.kind, p.ink)
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                DirMark(model.colourOf(pane))
                if (pane != null) {
                    // The name, tapped on the focused tile, opens the name sheet; it keeps the header's double tap.
                    val name = Modifier.weight(1f, fill = false).pointerInput(address, focused) {
                        detectTapGestures(onDoubleTap = { onZoom() }, onTap = { if (focused) onName() else onFocus() })
                    }.testTag("name")
                    PaneName(pane, ink, dimOf(status, ink), bold = several && focused, mail = mailOf(status, ink), folder = Lens.folder(pane), italic = status == Lens.Status.LATER, onMail = { model.mailOpen = MailTarget(address) }, modifier = name)
                    if (!pane.writable) Text(" · read-only", color = ink, maxLines = 1, style = LocalTextStyle.current.copy(shadow = null))
                } else Text(address, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis, style = LocalTextStyle.current.copy(shadow = null))
            }
            if (status != null && status != Lens.Status.QUIET) {
                val kind = pane?.attention?.kind
                // The word at the header's end, without a second glyph: the status cell has it.
                Text(" ${Lens.word(status, kind)} ", color = ink, maxLines = 1)
                // What waits under a parked pane's mark, dimmed, so it is not lost.
                if (status == Lens.Status.LATER && kind != null) Text("· ${Lens.glyph(Lens.Status.WAITING, kind)} $kind ", color = dimOf(status, ink), maxLines = 1)
                // A question's or a permission's own words, in the room the name leaves.
                val said = pane?.attention?.text?.takeIf { waiting && (kind == "question" || kind == "permission") && it.isNotBlank() }
                if (said != null) Text("· $said ", color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false).testTag("notice"))
                // A question asked with fixed answers: its choices, answered here.
                if (pane != null && waiting) Choices(model, pane)
            }
            if (menu) PaneMenu(model, address, onBeside = null, onClose = onMenuClose, onPartner = onPartner, onAcross = onAcross, acrossNow = acrossNow)
            if (pane?.writable == true) {
                Text(" ${pane.width}×${pane.height}${if (heldSize) " " + Held.words(holder) else ""}${if (clipped) " · wider than the tile" else ""} ", color = if (heldSize) p.alert else ink, maxLines = 1, modifier = Modifier.testTag("size"))
            }
            // The pane's live shares made by this token, counted and dim; a tap opens the share sheet.
            if (pane != null && pane.shared > 0) {
                Text(" ⇗ ${pane.shared} ", color = dimOf(status, ink), maxLines = 1, modifier = Modifier.clickable(onClick = onShare).testTag("share-count"))
            }
            // The repository's changes, counted, where the host shows one; a tap opens the sheet.
            state.changes?.let { c ->
                Text(" ⎇ ${Changes.summary(Changes.counts(c.entries))} ", color = ink, maxLines = 1, modifier = Modifier.clickable(onClick = onChanges).testTag("changes-count"))
            }
            // Minimising parks the pane for later and puts its tab in the row above the keys; dim
            // where the pane cannot be parked (read-only, or a host without the mark).
            Text(" _ ", color = if (onMinimise != null) ink else p.faint, maxLines = 1, modifier = Modifier.clickable(enabled = onMinimise != null) { onMinimise?.invoke() }.testTag("minimise"))
            // Closing ends what runs in the pane on the host, where the agent allows it and the
            // pane is writable: the header asks first. Elsewhere × closes the tile.
            if (pane?.writable == true && model.hostCloses(address)) {
                if (asking) {
                    // The only pane of its session: closing it ends the session, and the question says so.
                    Text(if (pane.last) " end session ${pane.session} on ${pane.host}? " else " close the pane on ${pane.host}? ", color = ink, maxLines = 1, fontWeight = FontWeight.Bold, modifier = Modifier.testTag("close-question"))
                    Text(" y ", color = ink, maxLines = 1, modifier = Modifier.border(1.dp, ink).clickable { asking = false; onClose() })
                    Text(" n ", color = ink, maxLines = 1, modifier = Modifier.padding(start = 4.dp).border(1.dp, ink).clickable { asking = false })
                } else {
                    Text(" × ", color = ink, maxLines = 1, modifier = Modifier.clickable { asking = true }.testTag("close"))
                }
            } else {
                Text(" × ", color = ink, maxLines = 1, modifier = Modifier.clickable(onClick = onCloseTile).testTag("close"))
            }
        }
        // The screen: the directory's glow inside its edges (the ink's, stronger, while the pane
        // waits), about a twentieth of the tile's shorter side deep, the middle the theme's own
        // ground; stepped back by opacity while another tile waits.
        val glowColour = if (waiting) p.ink else dirColour
        var screenPx by remember { mutableStateOf(Size(0f, 0f)) }
        val depth = with(LocalDensity.current) { TileLook.glowDepth(screenPx.width, screenPx.height, 6.dp.toPx()).toDp() }
        BoxWithConstraints(
            Modifier.fillMaxWidth().weight(1f).background(p.panel)
                .onSizeChanged { screenPx = Size(it.width.toFloat(), it.height.toFloat()) }
                .then(if (glowColour != null && !p.light) Modifier.innerGlow(glowColour, look.screenGlow, depth) else if (glowColour != null) Modifier.innerGlow(glowColour, look.screenGlow * 0.6f, depth) else Modifier)
                .then(if (waiting && several) Modifier.border(1.dp, p.ink) else Modifier)
                .alpha(look.screen),
        ) {
            val base = LocalTextStyle.current
            val measurer = rememberTextMeasurer()
            val density = LocalDensity.current
            // Glyph advance at 100 sp; the size that fits a number of columns is then a division.
            val advance100 = remember(base) { measurer.measure("M", base.copy(fontSize = 100.sp)).size.width.toFloat().coerceAtLeast(1f) }
            val widthPx = (constraints.maxWidth - with(density) { 4.dp.roundToPx() }).coerceAtLeast(1)
            val heightPx = constraints.maxHeight.coerceAtLeast(1)
            var zoom by remember(address) { mutableFloatStateOf(1f) }
            val maxSp = model.settings.textSp.toFloat()
            // A writable pane always follows its tile; one the token cannot write is drawn
            // scaled, since nothing may size it, and one another tile carries is held.
            val fitting = !shared && pane?.writable == true
            val reflow = model.settings.reflow
            val unwrapped = remember(state.content) { Ansi.rows(state.content, 0) }
            val paneCols = pane?.width?.takeIf { it > 0 } ?: unwrapped.maxOf { r -> r.sumOf { it.text.length } }.coerceIn(1, 400)
            val fitSp = widthPx * 100f / (advance100 * paneCols)
            // A held tile is drawn scaled to the pane's columns, as with fit off; the cells the fit
            // asks for are measured at the text setting whatever the tile is drawn at, so a tile
            // scaled to the host's columns never asks for them.
            val scale = TileScale.of(fitting, heldSize, reflow, maxSp, fitSp, zoom)
            val sizeSp = scale.drawSp
            LaunchedEffect(scale.clipped) { clipped = scale.clipped }
            val lineSp = sizeSp * 1.2f
            val colPx = advance100 * sizeSp / 100f
            val rowPx = with(density) { lineSp.sp.toPx() }
            val cellPx = advance100 * scale.cellSp / 100f
            val cellRowPx = with(density) { (scale.cellSp * 1.2f).sp.toPx() }
            val visibleCols = (widthPx / cellPx).toInt().coerceAtLeast(8)
            // The rows the text line took while a message is written are counted as if they were here.
            val visibleRows = ((heightPx + slackPx) / cellRowPx).toInt().coerceAtLeast(1)
            val shownRows = ((heightPx + slackPx) / rowPx).toInt().coerceAtLeast(1)
            val cols = if (scale.paneCols) paneCols else visibleCols
            val rows = remember(state.content, cols) { if (cols == paneCols && pane?.width == null) unwrapped else Ansi.rows(state.content, cols) }
            // The on-screen keyboard halves the tile for a moment; the host keeps its size then.
            val imeUp = WindowInsets.isImeVisible
            val listed = pane?.let { "${it.width}x${it.height}" }
            // The only open tile of its window sizes the *window*, with the pane zoomed over
            // its siblings, so none of them is squeezed and the window is never grown for a
            // pane the view does not show.
            val fitWindow = sole
            val fitZoom = fitWindow && siblings
            LaunchedEffect(visibleCols, visibleRows) { onMeasured(WindowLayout.Size(visibleCols, visibleRows)) }
            // A held tile keeps the size it has; fit turned off gives it back.
            // The client touched last wins: typing into the pane here, a key sent, the tile taken
            // into focus or the keyboard going away with it focused sends this phone's fit again
            // while another client holds the window, two seconds apart at most (Refit).
            var lastRefit by remember(address) { mutableLongStateOf(0L) }
            var wasFocused by remember(address) { mutableStateOf(false) }
            val touch = state.touchedAt
            var seenTouch by remember(address) { mutableLongStateOf(touch) }
            val touchedNow = touch != seenTouch || (focused && !wasFocused)
            LaunchedEffect(fitting, visibleCols, visibleRows, imeUp, listed, fitWindow, fitZoom, windowFit, shared, touch, focused) {
                val now = System.currentTimeMillis()
                val refit = touchedNow && !imeUp && Refit.wanted(holder, lastRefit, now)
                // A touch made while the keyboard is up waits for it to go: the fit is deferred
                // then, so the touch is not spent until it can be acted on.
                if (!imeUp) {
                    seenTouch = touch
                    wasFocused = focused
                }
                when {
                    windowFit -> {}
                    // A pane nothing here may size keeps the size it has: nothing is handed back.
                    !fitting -> model.keep(address)
                    !imeUp -> {
                        if (refit) lastRefit = now
                        model.fit(address, visibleCols.coerceIn(20, 500), visibleRows.coerceIn(5, 300), again = refit, window = fitWindow, zoom = fitZoom)
                    }
                }
            }
            // A tile that gives way to another pane leaves its own at size, and so does the
            // view when it is left: a window keeps the size it was given.
            DisposableEffect(address) { onDispose { model.keep(address) } }
            val clickable = pane?.writable == true
            val previews = clickable && model.hostPreviews(address)
            val lines = remember(rows, p, previews) { rows.map { styled(it, p, previews) }.asReversed() }
            val dash = with(density) { 2.dp.toPx() }
            val style = base.copy(fontSize = sizeSp.sp, lineHeight = lineSp.sp)
            val sideways = scale.paneCols
            val horizontal = rememberScrollState()
            val body = Modifier.fillMaxHeight().then(if (sideways) Modifier.width(with(density) { (cols * colPx).toDp() } + 4.dp) else Modifier.fillMaxWidth())
            // A program that has the mouse gets the wheel on a vertical drag: a notch per row,
            // the rows since the last request counted into one. A full-screen program without
            // it (alternate screen) leaves nothing to scroll locally, so a drag pages it instead,
            // a third of the tile per PageUp or PageDown; anything else scrolls here, through the
            // history the hub sent. The list takes no drags that are the program's, and never
            // its stretch effect, so the gesture reaches us and sideways swipes reach the page.
            val wheel = pane?.mouse == true
            val scrolls = rows.size > shownRows && !wheel
            val paging = pane?.writable == true && (wheel || !scrolls)
            val page = if (wheel) rowPx else heightPx / 3f
            // A tap is a click at the cell under the finger; the rows sit at the bottom, and the
            // screen is the content's last rows less the blank ones the host left out. A tap on
            // a link is the browser's: the text opens it and the host hears nothing; an inbox
            // file or, on a host with roots, a printed path opens over the pane. A tap on the
            // cursor's row (or the last row shown, when the cursor is on a blank one below) is a
            // wish to type: the line takes the focus, after the click the program gets. A long
            // press on a block copies it without its markers.
            val shown by rememberUpdatedState(rows)
            val screenRows = (pane?.height ?: 0) - state.trimmed
            val cursorRow = pane?.cursorY?.takeIf { it > 0 }?.coerceAtMost(screenRows) ?: screenRows
            // The rows as the list laid them out, by their index in [rows]: the finger is matched
            // against them, not against the font's nominal pitch, which the list does not keep to.
            // The gesture reads the pane's facts as they are now, so a repaint does not cancel it.
            val laid = remember(address) { HashMap<Int, LaidRow>() }
            val ghostMeasurer = rememberTextMeasurer()
            val facts by rememberUpdatedState(TapFacts(colPx, previews, names, clickable, wheel, screenRows, cursorRow, pane?.width ?: 0, pane?.height ?: 0, sideways))
            // The row under the finger, as an index into the rows shown and as a row of the pane.
            fun rowAt(py: Float): Pair<Int, Int>? {
                val index = laid.entries.firstOrNull { (_, r) -> py >= r.top && py < r.bottom }?.key ?: return null
                if (index !in shown.indices) return null
                return index to facts.screenRows - (shown.size - 1 - index)
            }
            // The column under the finger: the character the row's layout has there, else the cell.
            fun colAt(index: Int, px: Float): Int {
                val r = laid[index]
                val t = r?.layout
                if (t == null || px < r.left || px >= r.left + t.size.width) return (px / facts.colPx).toInt()
                val o = t.getOffsetForPosition(Offset(px - r.left, 1f))
                return if (o > 0 && t.getHorizontalPosition(o, true) > px - r.left) o - 1 else o
            }
            Box(Modifier.fillMaxSize().pointerInput(address) { pinch { z -> zoom = (zoom * z).coerceIn(0.5f, 4f) } }
                .pointerInput(address) {
                    detectTapGestures(
                        onLongPress = { at ->
                            val (index, _) = rowAt(at.y) ?: return@detectTapGestures
                            val f = facts
                            val px = at.x + if (f.sideways) horizontal.value else 0
                            // Held on a link a program named, the address shows: the label may say anything.
                            Ansi.hrefAt(shown[index], colAt(index, px))?.let { model.told = it.take(200); return@detectTapGestures }
                            // Held on a name of the directory, the quoted name lands on the line, nothing sent.
                            Names.at(shown[index].joinToString("") { it.text }, colAt(index, px), f.names)?.let { m ->
                                state.landed = state.landed + Names.shellQuote(m.name)
                                return@detectTapGestures
                            }
                            val plain = shown.map { r -> r.joinToString("") { it.text } }
                            val b = Blocks.at(Blocks.find(plain), index) ?: return@detectTapGestures
                            model.copyBlock(b.text, b.end - b.start + 1)
                        },
                    ) { at ->
                        val f = facts
                        val px = at.x + if (f.sideways) horizontal.value else 0
                        val (index, y) = rowAt(at.y) ?: return@detectTapGestures
                        val col = colAt(index, px)
                        val row = shown[index].joinToString("") { it.text }
                        // A link, printed or named by the program, opens through its annotation and sends nothing.
                        if (Links.at(row, col) != null || Ansi.hrefAt(shown[index], col) != null) return@detectTapGestures
                        Links.fileAt(row, col)?.let { onFile(Shown(address, name = it.name)); return@detectTapGestures }
                        if (f.previews) Links.pathAt(row, col)?.let { onFile(Shown(address, path = it.path)); return@detectTapGestures }
                        // A name of the pane's directory: a directory is entered, a file opened as set;
                        // the text typed is built from the host's listing, never from the screen.
                        Names.at(row, col, f.names)?.let { m ->
                            val s = model.settings
                            val line = Names.lineFor(m.kind, m.name, s.openWith, s.openCommand)
                            if (line == null) onFile(Shown(address, path = m.name))
                            else if (model.type(address, line, enter = true)) model.told = Names.titleFor(m.kind, m.name, s.openWith, s.openCommand)
                            return@detectTapGestures
                        }
                        if (!f.clickable) return@detectTapGestures
                        // A click only where the program asked for the mouse; elsewhere a tap focuses.
                        val x = (px / f.colPx).toInt() + 1
                        if (f.wheel && x in 1..f.cols && y in 1..f.rows) model.click(address, x, y)
                        if (y == f.cursorRow) onPrompt()
                    }
                }
                .then(if (sideways) Modifier.horizontalScroll(horizontal) else Modifier)
                .pointerInput(address, page, paging, wheel) {
                    if (!paging) return@pointerInput
                    var acc = 0f
                    detectVerticalDragGestures(onDragStart = { acc = 0f }) { change, dy ->
                        change.consume()
                        acc += dy
                        if (wheel) {
                            // Whole rows go now, at the cell under the finger; the rest waits.
                            val notches = (acc / page).toInt()
                            if (notches != 0) {
                                val at = change.position
                                val cx = ((at.x / colPx).toInt() + 1).coerceIn(1, (pane?.width ?: 1).coerceAtLeast(1))
                                val cy = (rowAt(at.y)?.second ?: screenRows).coerceIn(1, (pane?.height ?: 1).coerceAtLeast(1))
                                model.wheel(address, notches > 0, cx, cy, abs(notches))
                                acc -= notches * page
                            }
                        } else {
                            acc = acc.coerceIn(-3 * page, 3 * page)
                            val up = acc >= page
                            val down = acc <= -page
                            if ((up || down) && model.key(address, if (up) "PageUp" else "PageDown")) acc += if (up) -page else page
                        }
                    }
                }) {
                // Newest row first in a reversed list: the bottom stays in view until you scroll up.
                @OptIn(ExperimentalFoundationApi::class)
                CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
                    LazyColumn(body, reverseLayout = true, userScrollEnabled = scrolls) {
                        items(lines.size, key = { lines.size - it }) { i ->
                            val l = lines[i]
                            val at = lines.size - 1 - i
                            val mine = remember { LaidRow() }
                            DisposableEffect(at) {
                                laid[at] = mine
                                onDispose { if (laid[at] === mine) laid.remove(at) }
                            }
                            // Links are underlined dotted, drawn under the row from its layout.
                            var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
                            // The ghost word, dim, from the cursor's cell on its row.
                            val ghostHere = ghost?.takeIf { it.isNotEmpty() && at == rows.size - screenRows + cursorRow - 1 && (pane?.cursorX ?: 0) >= 1 }
                            Text(
                                l.text, color = p.ink, style = style, softWrap = false, maxLines = 1,
                                onTextLayout = { layout = it; mine.layout = it },
                                modifier = Modifier.padding(horizontal = 2.dp).onGloballyPositioned { c ->
                                    val o = c.positionInParent()
                                    mine.top = o.y
                                    mine.bottom = o.y + c.size.height
                                    mine.left = o.x
                                }.drawBehind {
                                    if (ghostHere != null) drawText(ghostMeasurer, ghostHere, topLeft = Offset(((pane?.cursorX ?: 1) - 1) * colPx, 0f), style = style.copy(color = p.dim), softWrap = false, maxLines = 1)
                                    val t = layout ?: return@drawBehind
                                    if (t.lineCount == 0) return@drawBehind
                                    val y = t.getLineBottom(0) - dash / 2
                                    for (u in l.links) {
                                        val end = minOf(u.end, t.layoutInput.text.length)
                                        if (u.start >= end) continue
                                        drawLine(u.color, Offset(t.getHorizontalPosition(u.start, true), y), Offset(t.getHorizontalPosition(end, true), y), strokeWidth = dash / 2, pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash)))
                                    }
                                },
                            )
                        }
                    }
                }
            }
            // While the tile has nothing of its own to draw, the tube warms up over the box; the
            // first frame comes up under it. Never a borrowed screen, never a spinner.
            Warmup(hasOwn = state.read, Modifier.matchParentSize())
        }
    }
}

/** A dragged header or tab carries its pane's key under a type of this app's own, so no text from elsewhere is taken for a pane. */
private const val MIME = "application/x-muxway-pane"

private fun paneClip(address: String) = ClipData("pane", arrayOf(MIME), ClipData.Item(address))

/** What a drag carries inside the app: the pane's key and whether a tab or a tile's header started it. */
private class Dragged(val address: String, val tab: Boolean, val chip: Boolean = false)

private fun dragged(e: DragEvent): String? =
    e.clipData?.takeIf { it.description.hasMimeType(MIME) && it.itemCount > 0 }?.getItemAt(0)?.text?.toString()

/** Where the list put a row, in its coordinates, and the row's text as laid out. */
private class LaidRow {
    var top = 0f
    var bottom = 0f
    var left = 0f
    var layout: TextLayoutResult? = null
}

/** What a tap on the pane needs to know, as it is at the moment of the tap. */
private data class TapFacts(
    val colPx: Float, val previews: Boolean, val names: Names.Index, val clickable: Boolean, val wheel: Boolean,
    val screenRows: Int, val cursorRow: Int, val cols: Int, val rows: Int, val sideways: Boolean,
)

/** Two fingers zoom; one finger is left to the scroll underneath. */
private suspend fun PointerInputScope.pinch(onZoom: (Float) -> Unit) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        do {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            if (event.changes.count { it.pressed } >= 2) {
                val z = event.calculateZoom()
                if (z != 1f) onZoom(z)
                event.changes.forEach { it.consume() }
            }
        } while (event.changes.any { it.pressed })
    }
}

private val linkStyles = TextLinkStyles(SpanStyle())

/** A row as drawn: its styled text and the ranges underlined as links, each in the colour the pane gave it. */
private class StyledRow(val text: AnnotatedString, val links: List<Underline>)

private class Underline(val start: Int, val end: Int, val color: Color)

// Colours as the pane gave them; a web address in the row, or a link the program named, opens
// through the system, and an inbox file or, where the host previews, a printed path is
// underlined the same way, dotted. The program's link comes first where they overlap.
private fun styled(row: List<Ansi.Span>, p: Palette, paths: Boolean): StyledRow {
    val links = ArrayList<Underline>()
    // The builder's own toString is not its text.
    val text = row.joinToString("") { it.text }
    val named = ArrayList<IntRange>()
    fun inNamed(at: Int) = named.any { at in it }
    fun colourAt(at: Int): Color {
        var off = 0
        for (s in row) {
            if (at < off + s.text.length) return (Colours.resolve(s.style.fg, p) ?: p.ink).let { if (s.style.dim) it.copy(alpha = 0.6f) else it }
            off += s.text.length
        }
        return p.ink
    }
    val built = buildAnnotatedString {
        for (s in row) {
            val st = spanStyle(s.style, p)
            val href = s.style.href
            if (href != null && s.text.isNotEmpty()) {
                val start = length
                named.add(start until start + s.text.length)
                addLink(LinkAnnotation.Url(href, linkStyles), start, start + s.text.length)
                links.add(Underline(start, start + s.text.length, colourAt(start)))
            }
            if (st == null) append(s.text) else withStyle(st) { append(s.text) }
        }
        for (l in Links.find(text)) if (!inNamed(l.start)) { addLink(LinkAnnotation.Url(l.href, linkStyles), l.start, l.end); links.add(Underline(l.start, l.end, colourAt(l.start))) }
        for (f in Links.findFiles(text)) if (Links.at(text, f.start) == null && !inNamed(f.start)) links.add(Underline(f.start, f.end, colourAt(f.start)))
        if (paths) for (l in Links.findPaths(text)) if (Links.at(text, l.start) == null && Links.fileAt(text, l.start) == null && !inNamed(l.start)) links.add(Underline(l.start, l.end, colourAt(l.start)))
        if (length == 0) append(" ")
    }
    return StyledRow(built, links)
}

private fun spanStyle(s: Ansi.Style, p: Palette): SpanStyle? {
    if (s == Ansi.Style.PLAIN) return null
    var fg = Colours.resolve(s.fg, p) ?: p.ink
    var bg = Colours.resolve(s.bg, p)
    if (s.inverse) { val t = fg; fg = bg ?: p.panel; bg = t }
    if (s.dim) fg = fg.copy(alpha = 0.6f)
    return SpanStyle(
        color = fg,
        background = bg ?: Color.Unspecified,
        fontWeight = if (s.bold) FontWeight.Bold else null,
        fontStyle = if (s.italic) FontStyle.Italic else null,
        textDecoration = if (s.underline) TextDecoration.Underline else null,
    )
}
