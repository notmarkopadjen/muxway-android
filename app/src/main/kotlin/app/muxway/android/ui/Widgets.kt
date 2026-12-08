package app.muxway.android.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.content.ReceiveContentListener
import androidx.compose.foundation.content.TransferableContent
import androidx.compose.foundation.content.consume
import androidx.compose.foundation.content.contentReceiver
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.graphics.Brush
import kotlin.math.abs
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.ContentResolver
import android.net.Uri
import app.muxway.android.protocol.Colours
import app.muxway.android.protocol.Input
import app.muxway.android.protocol.Lens
import app.muxway.android.protocol.Pane
import kotlin.math.cos
import kotlin.math.sin

/** `┌─ muxway ─┐ crumb ──── actions`: the header, brand in the pixel font. */
@Composable
fun Frame(title: String, modifier: Modifier = Modifier, crumb: String = "", actions: @Composable RowScope.() -> Unit = {}) {
    val p = LocalPalette.current
    Row(modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("┌─ ", color = p.dim, maxLines = 1)
        Text(title, color = p.ink, maxLines = 1, style = LocalTextStyle.current.copy(fontFamily = Pixel, fontSize = 10.sp, letterSpacing = 1.sp, shadow = textGlow(strong = true)))
        Text(" ─┐", color = p.dim, maxLines = 1)
        if (crumb.isNotEmpty()) Text("  $crumb", color = p.dim, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
        Box(Modifier.weight(1f).height(1.dp).background(p.faint))
        actions()
    }
}

/**
 * A box-drawn panel with its title sitting on the top edge, as the web client draws them;
 * [actions] sit on the same edge at the right.
 */
@Composable
fun Panel(title: String, modifier: Modifier = Modifier, active: Boolean = false, actions: @Composable RowScope.() -> Unit = {}, content: @Composable ColumnScope.() -> Unit) {
    val p = LocalPalette.current
    Box(modifier.fillMaxWidth().padding(top = 7.dp)) {
        Column(
            Modifier.fillMaxWidth().border(1.dp, if (active) p.ink else p.dim).background(p.panel).padding(start = 8.dp, end = 8.dp, top = 12.dp, bottom = 8.dp),
            content = content,
        )
        Row(Modifier.offset(x = 12.dp, y = (-7).dp).background(p.panel).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("─ ", color = p.dim, maxLines = 1)
            Text(title, color = p.ink, maxLines = 1, style = LocalTextStyle.current.copy(fontFamily = Pixel, fontSize = 9.sp, letterSpacing = 1.sp, shadow = textGlow(strong = true)))
            Text(" ─", color = p.dim, maxLines = 1)
        }
        Row(Modifier.align(Alignment.TopEnd).offset(x = (-12).dp, y = (-7).dp).background(p.panel).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            actions()
        }
    }
}

/** A thin rule between rows. */
@Composable
fun Rule(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(LocalPalette.current.faint))
}

/**
 * `[label]`: a bordered button; selected is inverted and glows. A long press may do something
 * else. A [tint] touches the border and the ground, as the key and command rows are grouped.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Btn(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    onDown: (() -> Unit)? = null,
    onUp: ((held: Boolean) -> Unit)? = null,
    tint: Color? = null,
) {
    val p = LocalPalette.current
    val fg = if (selected) p.bg else if (enabled) p.ink else p.faint
    val tinted = tint != null && enabled && !selected
    val bg = if (selected) p.ink else if (tinted) tint!!.copy(alpha = 0.09f).compositeOver(p.bg) else p.bg
    val edge = if (selected) p.ink else if (tinted) lerp(p.faint, tint!!, 0.45f) else if (enabled) p.dim else p.faint
    val down by rememberUpdatedState(onDown)
    val up by rememberUpdatedState(onUp)
    Text(
        label,
        color = fg,
        maxLines = 1,
        style = LocalTextStyle.current.copy(shadow = if (selected) null else textGlow()),
        modifier = modifier
            .padding(2.dp)
            .border(1.dp, edge)
            .background(bg)
            .then(
                when {
                    // The press itself is the gesture: the caller is told when it starts and
                    // whether the finger was held down when it ended.
                    onDown != null -> Modifier.pointerInput(enabled) {
                        if (!enabled) return@pointerInput
                        awaitEachGesture {
                            awaitFirstDown()
                            val at = System.currentTimeMillis()
                            down?.invoke()
                            if (waitForUpOrCancellation() != null) up?.invoke(System.currentTimeMillis() - at >= HOLD_MS)
                        }
                    }
                    onLongClick == null -> Modifier.clickable(enabled = enabled, onClick = onClick)
                    else -> Modifier.combinedClickable(enabled = enabled, onClick = onClick, onLongClick = onLongClick)
                },
            )
            .padding(horizontal = 8.dp, vertical = 4.dp),
    )
}

/** A press longer than this is a hold, not a tap. */
const val HOLD_MS = 400L

/**
 * A labelled field with a border; the cursor is the ink colour. With [maxLines] above one it grows
 * with its text to that many rows, then scrolls inside; [onEnter] takes a hardware Enter, and
 * Shift+Enter then starts a new line at the caret.
 */
@Composable
fun Field(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    secret: Boolean = false,
    hint: String = "",
    keyboard: KeyboardOptions = KeyboardOptions.Default,
    actions: KeyboardActions = KeyboardActions.Default,
    focusRequester: FocusRequester? = null,
    onFocus: ((Boolean) -> Unit)? = null,
    maxLines: Int = 1,
    onEnter: (() -> Unit)? = null,
) {
    val p = LocalPalette.current
    var field by remember { mutableStateOf(TextFieldValue(value)) }
    if (field.text != value) field = TextFieldValue(value, TextRange(value.length))
    fun newLine() {
        val s = field.selection
        val text = field.text.replaceRange(s.min, s.max, "\n")
        field = TextFieldValue(text, TextRange(s.min + 1))
        onChange(text)
    }
    val align = if (maxLines > 1) Alignment.Top else Alignment.CenterVertically
    Row(modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = align) {
        Text("$label ", color = p.dim, maxLines = 1)
        Box(Modifier.weight(1f).border(1.dp, p.dim).padding(horizontal = 6.dp, vertical = 6.dp)) {
            if (value.isEmpty()) Text(hint, color = p.faint, maxLines = 1)
            BasicTextField(
                value = field,
                onValueChange = { field = it; if (it.text != value) onChange(it.text) },
                singleLine = maxLines == 1,
                maxLines = maxLines,
                textStyle = LocalTextStyle.current.copy(color = p.ink),
                cursorBrush = SolidColor(p.ink),
                visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
                keyboardOptions = keyboard,
                keyboardActions = actions,
                modifier = Modifier.fillMaxWidth()
                    .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
                    .onFocusChanged { onFocus?.invoke(it.isFocused) }
                    .onPreviewKeyEvent { e ->
                        val enter = e.type == KeyEventType.KeyDown && (e.key == Key.Enter || e.key == Key.NumPadEnter)
                        when {
                            !enter || onEnter == null -> false
                            e.isShiftPressed -> { newLine(); true }
                            else -> { onEnter(); true }
                        }
                    },
            )
        }
    }
}

/**
 * The pane's input line: [Field]'s look on the text field that takes content, so an image the
 * keyboard inserts, or a file in a pasted clip, reaches [onContent] while text pastes as text.
 * Enter and the keyboard's action call [onSend]; Shift+Enter starts a new line at the caret.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Line(
    label: String,
    state: TextFieldState,
    modifier: Modifier = Modifier,
    hint: String = "",
    keyboard: KeyboardOptions = KeyboardOptions.Default,
    focusRequester: FocusRequester,
    onFocus: (Boolean) -> Unit,
    maxLines: Int = 6,
    ghost: String = "",
    onGhost: (String) -> Unit = {},
    onSend: () -> Unit,
    onContent: (List<Uri>) -> Unit,
) {
    val p = LocalPalette.current
    val send by rememberUpdatedState(onSend)
    val content by rememberUpdatedState(onContent)
    val take by rememberUpdatedState(onGhost)
    // The ghost is drawn after the text from the field's layout, never part of its value; a tap
    // on it, a swipe right across the field, or Right on a hardware keyboard with the caret at
    // the end takes it into the field, Ctrl+Right its first word (Ghost).
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val measurer = rememberTextMeasurer()
    val ghostStyle = LocalTextStyle.current.copy(color = p.dim)
    val swipe = with(LocalDensity.current) { 48.dp.toPx() }
    // Items that are files go to the caller; whatever is left, text, is pasted.
    val receiver = remember {
        object : ReceiveContentListener {
            override fun onReceive(transferableContent: TransferableContent): TransferableContent? {
                val uris = ArrayList<Uri>()
                val rest = transferableContent.consume { item ->
                    val u = item.uri
                    if (u != null && u.scheme == ContentResolver.SCHEME_CONTENT) { uris.add(u); true } else false
                }
                if (uris.isNotEmpty()) content(uris)
                return rest
            }
        }
    }
    val action = remember { object : KeyboardActionHandler { override fun onKeyboardAction(performDefaultAction: () -> Unit) { send() } } }
    Row(modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
        Text("$label ", color = p.dim, maxLines = 1)
        Box(
            Modifier.weight(1f).border(1.dp, p.dim).padding(horizontal = 6.dp, vertical = 6.dp)
                .pointerInput(ghost.isNotEmpty()) {
                    if (ghost.isEmpty()) return@pointerInput
                    // Seen before the field, so a swipe is not a selection: a drag that is mostly
                    // rightward takes the ghost and is consumed; anything else goes on to the field.
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        var dx = 0f
                        var dy = 0f
                        while (true) {
                            val ev = awaitPointerEvent(PointerEventPass.Initial)
                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                            if (!ch.pressed) break
                            dx += ch.positionChange().x
                            dy += ch.positionChange().y
                            if (dx > swipe && abs(dy) < dx / 2) { ch.consume(); take(ghost); break }
                        }
                    }
                },
        ) {
            if (state.text.isEmpty()) Text(hint, color = p.faint, maxLines = 1)
            val end = layout?.takeIf { ghost.isNotEmpty() && it.layoutInput.text.length == state.text.length }?.getCursorRect(state.text.length)
            BasicTextField(
                state = state,
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester).onFocusChanged { onFocus(it.isFocused) }
                    .drawWithContent {
                        drawContent()
                        if (end != null) drawText(measurer, ghost, topLeft = Offset(end.right, end.top), style = ghostStyle, softWrap = false, maxLines = 1)
                    }
                    .contentReceiver(receiver)
                    .onPreviewKeyEvent { e ->
                        if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        // Before the field moves its caret: Right at the end of the text takes the
                        // ghost whole, Ctrl+Right its first word; the field never sees those.
                        val atEnd = state.selection.collapsed && state.selection.end == state.text.length
                        Ghost.take(HardKeys.name(e), atEnd, ghost)?.let { take(it); return@onPreviewKeyEvent true }
                        val enter = e.key == Key.Enter || e.key == Key.NumPadEnter
                        when {
                            !enter -> false
                            e.isShiftPressed -> {
                                state.edit { val at = selection.min; replace(selection.min, selection.max, "\n"); placeCursorAfterCharAt(at) }
                                true
                            }
                            else -> { send(); true }
                        }
                    },
                inputTransformation = Typed,
                onTextLayout = { get -> layout = get() },
                textStyle = LocalTextStyle.current.copy(color = p.ink),
                keyboardOptions = keyboard,
                onKeyboardAction = action,
                lineLimits = TextFieldLineLimits.MultiLine(1, maxLines),
                cursorBrush = SolidColor(p.ink),
            )
            // Over the field, so the tap is the ghost's and not the caret's.
            if (end != null) {
                val w = measurer.measure(ghost, ghostStyle, softWrap = false).size.width
                Box(
                    Modifier.offset { IntOffset(end.right.toInt(), end.top.toInt()) }
                        .size(with(LocalDensity.current) { w.toDp() }, with(LocalDensity.current) { end.height.toDp() })
                        .clickable { take(ghost) }
                        .testTag("ghost"),
                )
            }
        }
    }
}

/** Control characters never reach the line, whichever way they come in. */
private object Typed : InputTransformation {
    override fun TextFieldBuffer.transformInput() {
        val s = asCharSequence().toString()
        val clean = Input.typed(s)
        if (clean != s) replace(0, length, clean)
    }
}

/** A slow pulse for marks that want attention; steady when effects are off. */
@Composable
fun pulse(): Float {
    if (!LocalEffects.current) return 1f
    val t = rememberInfiniteTransition(label = "pulse")
    val a by t.animateFloat(1f, 0.4f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "pulse")
    return a
}

/** A directory's colour as the theme draws it: the paper set on paper, the bright one on amber and green; null for no colour. */
fun Palette.dir(name: String?): Color? = Colours.rgb(name, light)?.let { Color(0xFF000000 or it.toLong()) }

/** The directory's mark: `▌` in its colour, before a row's write mark, a tab's name and a chip's; nothing for a pane with no colour. */
@Composable
fun DirMark(name: String?) {
    val c = LocalPalette.current.dir(name) ?: return
    Text("▌", color = c, maxLines = 1, style = LocalTextStyle.current.copy(shadow = null), modifier = Modifier.testTag("dir:$name"))
}

/** The lens's mark: the kind's letter, pulsing, while the pane waits; a turning ring while it works; the check of a turn that ended. */
@Composable
fun Mark(status: Lens.Status, kind: String?, color: Color) {
    when (status) {
        Lens.Status.WAITING -> Text(Lens.glyph(status, kind) ?: "!", color = color, maxLines = 1, modifier = Modifier.alpha(pulse()))
        Lens.Status.WORKING -> WorkingRing(color)
        // A turn that ended: the check in an outlined chip, never filled, still.
        Lens.Status.DONE -> Text("✓", color = color, maxLines = 1, modifier = Modifier.border(1.dp, color).padding(horizontal = 2.dp).testTag("done"))
        Lens.Status.QUIET -> {}
        Lens.Status.LATER -> Text("☾", color = color, maxLines = 1)
    }
}

/** A ring with a gap, drawn rather than typed so it is the same in every font; it turns with effects on. */
@Composable
fun WorkingRing(color: Color, modifier: Modifier = Modifier) {
    val fontSize = LocalTextStyle.current.fontSize
    val size = with(LocalDensity.current) { if (fontSize.isSp) fontSize.toDp() * 0.8f else 10.dp }
    val angle = if (LocalEffects.current) {
        val t = rememberInfiniteTransition(label = "ring")
        t.animateFloat(0f, 360f, infiniteRepeatable(tween(1600, easing = LinearEasing)), label = "ring").value
    } else 0f
    Canvas(modifier.size(size)) {
        val stroke = this.size.width / 6f
        drawArc(color, angle, 270f, false, topLeft = Offset(stroke / 2, stroke / 2), size = Size(this.size.width - stroke, this.size.height - stroke), style = Stroke(stroke))
    }
}

/**
 * The marks of the AI CLIs, drawn with strokes so they are the same in every font, the web's
 * geometry on a 20-unit box: a spark of twelve rays for Claude Code, a hexagon with a dot at
 * its heart for Codex, a chevron lifted off its ground line for Antigravity. Decorative: the
 * name beside them says who. Nothing for the rest.
 */
@Composable
fun AgentMark(agent: Lens.Agent?, modifier: Modifier = Modifier) {
    if (agent != Lens.Agent.CLAUDE && agent != Lens.Agent.CODEX && agent != Lens.Agent.ANTIGRAVITY) return
    val color = LocalPalette.current.markOf(agent)
    val fontSize = LocalTextStyle.current.fontSize
    val size = with(LocalDensity.current) { if (fontSize.isSp) fontSize.toDp() else 12.dp }
    Canvas(modifier.size(size)) {
        val u = this.size.width / 20f
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        val stroke = Stroke(width = 1.6f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun at(x: Float, y: Float) = Offset(c.x + x * u, c.y + y * u)
        when (agent) {
            Lens.Agent.CLAUDE -> for (i in 0 until 12) {
                val a = i * 30.0 * Math.PI / 180
                val r = if (i % 2 == 1) 7f else 9f
                drawLine(color, at((cos(a) * 3).toFloat(), (sin(a) * 3).toFloat()), at((cos(a) * r).toFloat(), (sin(a) * r).toFloat()), stroke.width, StrokeCap.Round)
            }
            Lens.Agent.CODEX -> {
                val hex = Path()
                for (i in 0 until 6) {
                    val a = (i * 60 - 90) * Math.PI / 180
                    val pt = at((cos(a) * 8).toFloat(), (sin(a) * 8).toFloat())
                    if (i == 0) hex.moveTo(pt.x, pt.y) else hex.lineTo(pt.x, pt.y)
                }
                hex.close()
                drawPath(hex, color, style = stroke)
                drawCircle(color, 1.6f * u, c)
            }
            else -> {
                val chevron = Path().apply { moveTo(at(-7f, 2f).x, at(-7f, 2f).y); lineTo(at(0f, -7f).x, at(0f, -7f).y); lineTo(at(7f, 2f).x, at(7f, 2f).y) }
                drawPath(chevron, color, style = stroke)
                drawLine(color, at(-5f, 7.5f), at(5f, 7.5f), stroke.width, StrokeCap.Round)
            }
        }
    }
}

/**
 * The pane's name, the agent's mark before it, and its status after it in italics and dimmer;
 * as a [tab], an agent's status alone (Claude's codename). `✉ n` after the name while the pane's
 * process has unread mail, in [mail]: the talk hue on plain ground, the surface's ink where the
 * state paints it; with [onMail] the count is a link that opens the pane's mail, the rest of the
 * name keeping its own tap.
 */
@Composable
fun PaneName(pane: Pane, ink: Color, dim: Color, bold: Boolean = false, tab: Boolean = false, mail: Color? = null, folder: String? = null, italic: Boolean = false, onMail: (() -> Unit)? = null, modifier: Modifier = Modifier) {
    val d = Lens.describe(pane)
    // The alias is the name in bold wherever it shows; the focus adds its bold where it has to.
    val weight = if (bold || pane.alias.isNotEmpty()) FontWeight.Bold else FontWeight.Normal
    // A parked pane's header name leans, so the sleep shows in the name itself.
    val slant = if (italic) FontStyle.Italic else FontStyle.Normal
    val hue = mail ?: LocalPalette.current.talk
    // A tab shows an agent's status alone, unless the pane is named: then the alias, as everywhere.
    val short = tab && d.agent != null && pane.alias.isEmpty()
    val text = buildAnnotatedString {
        withStyle(SpanStyle(fontWeight = weight, fontStyle = slant)) { append(if (short) d.status.ifEmpty { d.name } else d.name) }
        if (folder != null) withStyle(SpanStyle(color = dim, fontStyle = FontStyle.Italic)) { append(" · $folder") }
        pane.mail?.let {
            if (onMail != null) withLink(LinkAnnotation.Clickable("mail", TextLinkStyles(SpanStyle(color = hue))) { onMail() }) { append(" ✉ ${it.unread}") }
            else withStyle(SpanStyle(color = hue)) { append(" ✉ ${it.unread}") }
        }
        if (!short && d.status.isNotEmpty()) withStyle(SpanStyle(color = dim, fontStyle = FontStyle.Italic)) { append(" · ${d.status}") }
    }
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        if (d.agent != null) { AgentMark(d.agent); if (d.agent == Lens.Agent.CLAUDE || d.agent == Lens.Agent.CODEX || d.agent == Lens.Agent.ANTIGRAVITY) Text(" ", maxLines = 1) }
        Text(text, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis, style = LocalTextStyle.current.copy(shadow = null))
    }
}

/**
 * The chain between two tiles that talk, as the web draws it: two links, strokes like the
 * agents' marks, along a divider that runs [vertical] (between tiles side by side) or across.
 */
@Composable
fun Chain(color: Color, vertical: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier.size(14.dp)) {
        val u = size.width / 14f
        val stroke = Stroke(width = 1.4f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun link(x: Float, y: Float) {
            val w = if (vertical) 5f * u else 8f * u
            val h = if (vertical) 8f * u else 5f * u
            drawRoundRect(color, topLeft = Offset(x - w / 2, y - h / 2), size = Size(w, h), cornerRadius = CornerRadius(2f * u), style = stroke)
        }
        val c = Offset(size.width / 2f, size.height / 2f)
        if (vertical) { link(c.x, c.y - 2.5f * u); link(c.x, c.y + 2.5f * u) } else { link(c.x - 2.5f * u, c.y); link(c.x + 2.5f * u, c.y) }
    }
}

/**
 * The status cell a tile's header begins with (the core's `docs/ui-guideline.md` §1.2): the
 * filled chip of a waiting pane (ink ground, background letter), the ring of a working one, the
 * check of a turn that ended in its outlined chip, else the cell's place kept empty so names line
 * up. A parked pane's moon. Always the same width.
 */
@Composable
fun StatusCell(status: Lens.Status?, kind: String?, ink: Color, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val style = LocalTextStyle.current.copy(shadow = null)
    Box(modifier.padding(end = 4.dp).testTag("status-cell"), contentAlignment = Alignment.Center) {
        // The widest of them holds the place.
        Text("✓", color = Color.Transparent, maxLines = 1, style = style, modifier = Modifier.padding(horizontal = 2.dp))
        when (status) {
            Lens.Status.WAITING -> Text(Lens.glyph(status, kind) ?: "!", color = p.bg, maxLines = 1, style = style, modifier = Modifier.background(ink).padding(horizontal = 2.dp).testTag("chip"))
            Lens.Status.WORKING -> WorkingRing(ink)
            Lens.Status.DONE -> Text("✓", color = ink, maxLines = 1, style = style, modifier = Modifier.border(1.dp, ink).padding(horizontal = 2.dp).testTag("done"))
            Lens.Status.LATER -> Text("☾", color = ink, maxLines = 1, style = style)
            else -> {}
        }
    }
}

/**
 * The glow of a colour inside a box's edges, drawn over what is in it: [strength] at the edge,
 * fading to nothing [depth] in, so the middle stays the theme's ground and a program's own
 * colours are as they are.
 */
fun Modifier.innerGlow(color: Color, strength: Float, depth: Dp): Modifier = drawWithContent {
    drawContent()
    val d = depth.toPx().coerceAtMost(minOf(size.width, size.height) / 2f)
    if (d <= 0f || strength <= 0f) return@drawWithContent
    val edge = color.copy(alpha = strength)
    val none = color.copy(alpha = 0f)
    drawRect(Brush.verticalGradient(listOf(edge, none), 0f, d), size = Size(size.width, d))
    drawRect(Brush.verticalGradient(listOf(none, edge), size.height - d, size.height), topLeft = Offset(0f, size.height - d), size = Size(size.width, d))
    drawRect(Brush.horizontalGradient(listOf(edge, none), 0f, d), size = Size(d, size.height))
    drawRect(Brush.horizontalGradient(listOf(none, edge), size.width - d, size.width), topLeft = Offset(size.width - d, 0f), size = Size(d, size.height))
}

/** A shadow in [color] around the box, outside it, so no neighbour moves; [strength] fades it. */
fun Modifier.glow(color: Color, strength: Float): Modifier = drawBehind {
    val step = 3.dp.toPx()
    for (i in 1..4) {
        val d = step * i
        drawRect(color.copy(alpha = strength * 0.28f / i), topLeft = Offset(-d, -d), size = Size(size.width + 2 * d, size.height + 2 * d), style = Stroke(step))
    }
}
