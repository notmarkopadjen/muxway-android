package app.muxway.android.protocol

/**
 * [sessions]: the host's agent lets clients start sessions; [close]: and close writable panes;
 * [preview]: it serves files under roots its owner named, to writers, when a pane prints their paths;
 * [dir]: and lists a shell pane's directory under them, so its names on the screen are links;
 * [rename]: and names panes for a writer; [later]: and parks panes for later; [mail]: and holds
 * mail for its panes' processes; [move]: a fit never moves panes on it, so a sized layout that
 * means to move them says so; [brief]: a text may carry the wish for a brief answer; [cwd]: a
 * split may name the directory the new pane starts in; [home]: or start it in the home
 * directory of the agent's user; [start]: or begin it with one of the AI CLIs in [starters].
 */
data class Host(val name: String, val online: Boolean, val sessions: Boolean = false, val close: Boolean = false, val keys: Int = 0, val preview: Boolean = false, val hub: String = "", val ask: Boolean = false, val dir: Boolean = false, val rename: Boolean = false, val later: Boolean = false, val mail: Boolean = false, val move: Boolean = false, val brief: Boolean = false, val cwd: Boolean = false, val home: Boolean = false, val start: Boolean = false, val starters: List<String> = emptyList())

/** A pane this one wrote or mailed to, or was written to by, in the last ten minutes; [way] is `to`, `from` or `both`. */
data class Talk(val address: String, val paneId: String, val at: Long, val way: String)

/** Unread mail held for the pane's process: how much, and when the newest came. */
data class Mail(val unread: Int, val at: Long)

/** One end of a write or a mail: the pane as it was addressed then, with the id to follow when it moves. */
data class End(val host: String, val address: String, val paneId: String, val alias: String = "")

/**
 * One mail of a pane's mailbox, as `GET /v1/panes/{address}/mail` lists it. [from] is null for a
 * client that is not a pane, and for an origin the token may not read; [readAt] is 0 until the
 * process read it; [replyTo] names the mail this one answers, [replied] says the pane answered it.
 */
data class Letter(val id: Long, val at: Long, val actor: String, val from: End?, val text: String, val readAt: Long = 0, val replyTo: Long = 0, val replied: Boolean = false) {
    val unread get() = readAt == 0L
}

/**
 * One entry of the talk feed, `GET /v1/talk`: a write that named its origin, or a mail, from one
 * pane to another. [text] is the first 200 characters, [bytes] the whole length; [from] is null
 * for a mail from a client that is not a pane; [hub] is the app's id for the hub that listed it.
 */
data class TalkEntry(val seq: Long, val at: Long, val actor: String, val from: End?, val to: End, val kind: String, val bytes: Int, val text: String, val id: Long = 0, val replyTo: Long = 0, val hub: String = "")

/** [choices]: the fixed answers of a question asked with `muxway ask`, empty for any other notification. */
data class Attention(val kind: String, val at: Long, val text: String, val choices: List<String> = emptyList())

data class Pane(
    val host: String,
    val address: String,
    val session: String,
    val windowIndex: Int,
    val window: String,
    val paneIndex: Int,
    val paneId: String,
    val width: Int,
    val height: Int,
    val title: String,
    val command: String,
    val mode: String,
    val alias: String,
    val activity: Long,
    val attention: Attention?,
    /** Whether the program asked its terminal for the mouse; null when the hub does not say. */
    val mouse: Boolean? = null,
    /** The cursor's cell, 1-based, where the program waits for input; 0 when the hub does not say. */
    val cursorX: Int = 0,
    val cursorY: Int = 0,
    /** The app's id for the hub that listed the pane; "" before the app set it. */
    val hub: String = "",
    /** tmux's layout string for the pane's window, as the listing carries it; "" from an older hub. */
    val windowLayout: String = "",
    /** The panes this one talked with lately, as the hub lists them; empty when it did not. */
    val talk: List<Talk> = emptyList(),
    /** Unread mail for the pane's process; null while there is none. */
    val mail: Mail? = null,
    /** The pane's directory under a preview root, for a writer; null otherwise. The header shows its last segment. */
    val cwd: String? = null,
    /** Whether the owner parked the pane for later, and when; the attention stays underneath. */
    val later: Boolean = false,
    val laterAt: Long = 0,
    /** How many live read-only shares this token made of the pane; 0 for everyone else. */
    val shared: Int = 0,
    /** The only pane of its session, exposed or not: closing it ends the session. */
    val last: Boolean = false,
    /** The last muxway fit that sized the pane's window, while one holds it; null when nobody does, or from an older hub. */
    val sizedBy: SizedBy? = null,
    /** When the pane's harness last ended a turn, by the host's clock, until it works again; 0 when the listing carries none. */
    val doneAt: Long = 0,
) {
    val writable get() = mode == "write"

    /** What the app knows the pane by: the hub and the address (see [Keys]). */
    val key get() = Keys.make(hub, address)

    /** The alias when there is one, else session/window.pane. */
    val label get() = alias.ifEmpty { "$session/$windowIndex.$paneIndex" }

    /** The name with its status: the command and what the program says of itself, or Claude and its codename. */
    val name get() = Lens.name(this)

    /** A tab's name: Claude's codename alone, else [name]. */
    val tab get() = Lens.tab(this)

    /** The tmux address, `host/session/window.pane`, second to the name. */
    val place get() = "$host/$session/$windowIndex.$paneIndex"
}

/**
 * Who holds a window's size: the fitting principal's name as the hub names tokens, the label its
 * client gave itself (may be empty), when the fit landed, and whether this token sent it.
 */
data class SizedBy(val token: String, val client: String, val at: Long, val mine: Boolean)

/**
 * A resize's answer: the pane as listed, and every pane of its window when the host took the
 * layout. [layoutDropped]: the fit's layout had another shape than the window and did not say
 * move, so the host took the size alone and moved nothing. [held]: the host's own word that it
 * could not give the size asked; false where it gave it, and from an agent that never says.
 */
data class Resized(val pane: Pane, val panes: List<Pane> = emptyList(), val layoutDropped: Boolean = false, val held: Boolean = false)

/** [trimmed]: blank rows at the bottom of the screen the host left out of [content]. */
data class PaneRead(val pane: Pane, val content: String, val etag: String, val trimmed: Int = 0) {
    /** How many of [content]'s last rows are the screen: the pane's rows less the blank ones left out. */
    val screenRows get() = (pane.height - trimmed).coerceAtLeast(0)
}

data class Event(
    val seq: Long,
    val at: Long,
    val host: String,
    val address: String,
    val paneId: String,
    val alias: String,
    val kind: String,
    val text: String,
    val choices: List<String> = emptyList(),
)

data class Events(val events: List<Event>, val next: Long)

/** One line of the hub's log, for an admin. */
data class LogLine(val seq: Long, val at: Long, val level: String, val msg: String, val attrs: Map<String, String>) {
    val warning get() = level != "INFO"
}

/**
 * Someone connected to the hub: a browser session, which [id] names for ending it, or a
 * bearer client. [who] is the token's name or the user's address.
 */
data class AdminClient(val kind: String, val id: String, val client: String, val who: String, val addr: String, val since: Long, val seen: Long) {
    val endable get() = kind == "session" && id.isNotEmpty()
}

/** The hub said no, or did not answer. [code] is the protocol's error code. */
class ApiException(val status: Int, val code: String) : Exception(messageFor(status, code)) {
    companion object {
        fun messageFor(status: Int, code: String): String = when (code) {
            "unauthorized" -> "Token refused"
            "read_only" -> "Read only"
            "forbidden" -> "Not allowed"
            "not_found" -> "Not found"
            "too_large" -> "Too long"
            "locked_out" -> "Too many failed logins from this network. Wait ten minutes"
            "rate_limited" -> "Too many requests, slow down"
            "host_offline" -> "Host offline"
            "exists" -> "That name is taken"
            "alias_taken" -> "Another pane on the host has that name"
            "bad_alias" -> "A name is a-z, 0-9 and -, up to 32"
            "too_many" -> "Too many already: 8 panes a window, 32 sessions"
            "provider_unavailable" -> "Transcriber unavailable"
            "unsupported" -> "Not a type the host takes"
            "inbox_full" -> "The host's inbox is full"
            "no_question" -> "Nothing waits there any more"
            "bad_json", "bad_input", "bad_parameter" -> "The hub refused the request"
            "no_mouse_hub" -> "This hub has no mouse support yet"
            "no_mouse_pane" -> "No mouse in this pane"
            "offline" -> "No connection"
            "keystore" -> "The keystore did not open the token, try again"
            "bad_answer" -> "The hub's answer made no sense"
            else -> if (status > 0) "Unexpected answer $status" else "No connection"
        }
    }
}
