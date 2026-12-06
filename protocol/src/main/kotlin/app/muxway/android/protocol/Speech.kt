package app.muxway.android.protocol

/**
 * What the ear says: the lines for the panes that started to wait since the last board, whether
 * anything may be said at all and through what, and the bounded queue the lines wait in. Pure,
 * so the phone's speech engine gets nothing this did not bound and filter.
 */
object Speech {
    const val MAX_NAME = 40
    const val MAX_TEXT = 200

    /** The most panes one board names; the rest are counted. */
    const val MAX_NEW = 4

    /** The most lines that wait to be said. */
    const val MAX_QUEUE = 8

    /** A line this old when its turn comes is no longer news. */
    const val STALE_MS = 60_000L

    /** The kinds a pane waits with, in the order the settings list them. */
    val KINDS: List<String> = listOf("question", "permission", "done", "idle")
    val DEFAULT_KINDS: Set<String> = setOf("question", "permission", "done")

    /** The kinds from their stored form: known ones only. */
    fun kinds(stored: String?): Set<String> = stored?.split(',')?.filter { it in KINDS }?.toSet() ?: DEFAULT_KINDS

    fun store(kinds: Set<String>): String = KINDS.filter { it in kinds }.joinToString(",")

    /** What was last seen of a waiting pane: said once per kind and time, as it is posted once. */
    data class Seen(val kind: String, val at: Long)

    data class Turn(val lines: List<String>, val seen: Map<String, Seen>)

    /**
     * The lines for [board] after [seen]. A pane whose kind is not in [kinds] is seen and not
     * said; a parked one neither. Rows that [first] names come from a hub's first listing: they
     * are counted in one line, not read out one by one. [withText] says whether the notice's
     * text may be said (see [gate]); the board must have been ranked with its text for that.
     */
    fun next(seen: Map<String, Seen>, board: Board, kinds: Set<String>, withText: Boolean, first: (String) -> Boolean = { false }): Turn {
        val now = LinkedHashMap<String, Seen>()
        val fresh = ArrayList<Row>()
        var counted = 0
        for (r in board.rows) {
            if (r.state != Board.WAITING || r.later) continue
            val s = Seen(r.kind, r.at)
            now[r.address] = s
            if (seen[r.address] == s || r.kind !in kinds) continue
            if (first(r.address)) counted++ else fresh.add(r)
        }
        val lines = ArrayList<String>()
        if (counted > 0) lines.add(if (counted == 1) "One pane waits." else "${number(counted)} panes wait.")
        val said = fresh.sortedBy { it.at }.take(MAX_NEW)
        for (r in said) lines.add(line(r, withText))
        val more = fresh.size - said.size
        if (more > 0) lines.add(if (more == 1) "And one more waits." else "And ${number(more).lowercase()} more wait.")
        return Turn(lines, now)
    }

    /** One pane's line: its name, what it wants, the text and a question's choices. */
    fun line(row: Row, withText: Boolean): String {
        val name = plain(row.name, MAX_NAME).ifEmpty { "A pane" }
        val text = if (withText) sentence(plain(row.text, MAX_TEXT)) else ""
        return when (row.kind) {
            "question" -> {
                val choices = Input.choices(row.choices).map { plain(it, Input.MAX_CHOICE) }.filter { it.isNotEmpty() }
                val head = if (text.isEmpty()) "$name asks a question." else "$name asks: $text"
                if (choices.size < 2) head else "$head ${options(choices)}"
            }
            "permission" -> if (text.isEmpty()) "$name wants a permission." else "$name wants a permission: $text"
            "done" -> if (text.isEmpty()) "$name is done." else "$name is done. $text"
            "idle" -> "$name is idle."
            else -> "$name waits."
        }
    }

    /** "Yes, or no." */
    private fun options(c: List<String>): String {
        val all = c.dropLast(1).joinToString(", ") + ", or " + c.last() + "."
        return all.replaceFirstChar { it.uppercase() }
    }

    private fun sentence(s: String): String = if (s.isEmpty() || s.last() in ".?!") s else "$s."

    private val WORDS = listOf("Zero", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine", "Ten", "Eleven", "Twelve")

    private fun number(n: Int): String = WORDS.getOrNull(n) ?: n.toString()

    private const val KEPT = ".,?!':;-()%+"

    /**
     * Text an engine reads as words: printable, letters, digits and plain punctuation kept, all
     * else a space (markup, box drawing, paths' slashes, marks that turn the reading direction),
     * runs of spaces one, cut to [max].
     */
    fun plain(s: String, max: Int): String {
        val out = StringBuilder()
        var space = true
        for (c in Input.printable(s.take(max * 8))) {
            val keep = c.isLetterOrDigit() || c in KEPT
            if (keep) {
                out.append(c)
                space = false
            } else if (!space) {
                out.append(' ')
                space = true
            }
        }
        return out.toString().take(max).trim()
    }

    enum class Out { HEADSET, LOUD }

    /** Through what a line may be said, or why not. */
    data class Gate(val out: Out?, val why: String = "")

    /**
     * Whether the ear may speak now: with a [voice] on the device, never during a [call], into
     * a [headset] when one is the output, else on the loudspeaker only when the owner allowed it
     * ([loud]) and the phone is not [silent].
     */
    fun gate(voice: Boolean, call: Boolean, headset: Boolean, loud: Boolean, silent: Boolean): Gate = when {
        !voice -> Gate(null, NO_VOICE)
        call -> Gate(null, "a call is on")
        headset -> Gate(Out.HEADSET)
        !loud -> Gate(null, "no headset")
        silent -> Gate(null, "the phone is silent")
        else -> Gate(Out.LOUD)
    }

    const val NO_VOICE = "no voice on this phone that speaks without a network"

    /** The notice's text is the lock screen's problem aloud: on the loudspeaker only with the notification-text setting. */
    fun withText(out: Out, notifyText: Boolean): Boolean = out == Out.HEADSET || notifyText

    /** The lines that wait to be said: [MAX_QUEUE] at most, the newest dropped when full, a stale one skipped. */
    class Queue {
        private val lines = ArrayDeque<Pair<String, Long>>()

        @Synchronized
        fun add(new: List<String>, now: Long) {
            for (l in new) if (lines.size < MAX_QUEUE) lines.addLast(l to now)
        }

        /** The next line that is still news, or null. */
        @Synchronized
        fun take(now: Long): String? {
            while (true) {
                val (line, at) = lines.removeFirstOrNull() ?: return null
                if (now - at <= STALE_MS) return line
            }
        }

        @Synchronized
        fun clear() = lines.clear()

        val size: Int @Synchronized get() = lines.size
    }
}
