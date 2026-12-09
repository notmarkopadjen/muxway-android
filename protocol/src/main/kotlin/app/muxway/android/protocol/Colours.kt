package app.muxway.android.protocol

/**
 * A pane takes a colour from the directory it runs in, worked out from the path alone: one
 * trailing `/` removed unless the path is `/`, FNV-1a over the path's UTF-8 bytes, 32 bit, the
 * entry `hash mod 12` of the table. Nothing is stored for it, so two clients that never met
 * agree. The formula and the table are the core's `docs/ui-guideline.md` §1.5, whose worked
 * examples the tests check. The owner may pin a colour, or `none`, on an exact path: the hub's
 * map ([ColourMap], `GET /v1/colours`), which wins over the formula.
 */
object Colours {
    /** The table, in the order the index runs. */
    val NAMES = listOf("gold", "lemon", "lime", "green", "mint", "cyan", "azure", "blue", "violet", "magenta", "pink", "tan")

    /** A pin that says no colour on a directory the formula would colour. */
    const val NONE = "none"

    /** The hub keeps at most this many pins, under keys of at most this many bytes. */
    const val MAX_ENTRIES = 200
    const val MAX_PATH_BYTES = 1024

    /** The hues, `0xRRGGBB`: one set for amber and green, the dark set of the same hues for paper. */
    private val DARK = listOf(0xffc247, 0xe8e24a, 0x9ee04a, 0x4ad07a, 0x3fd6b0, 0x3ad6ff, 0x4aa8ff, 0x7a8cff, 0xb07aff, 0xe36bd8, 0xff7ab0, 0xc8a06a)
    private val PAPER = listOf(0x8a6b00, 0x6f6a00, 0x4e7a12, 0x0b5d2a, 0x0a5f55, 0x0b5f73, 0x0b4f8a, 0x33408f, 0x5b2d8a, 0x8a2a7a, 0x9a2a55, 0x6b4f1f)

    fun normalise(path: String): String = if (path.length > 1 && path.endsWith('/')) path.dropLast(1) else path

    /** FNV-1a, 32 bit, over the normalised path's UTF-8 bytes. */
    fun hash(path: String): Long {
        var h = 2166136261L
        for (b in normalise(path).toByteArray(Charsets.UTF_8)) {
            h = h xor (b.toLong() and 0xff)
            h = (h * 16777619L) and 0xffffffffL
        }
        return h
    }

    /** The colour a path falls on by the formula alone. */
    fun ofPath(path: String): String = NAMES[(hash(path) % NAMES.size).toInt()]

    /**
     * The colour a directory carries, by name: the pin on that exact path, else the formula;
     * null for a pane with no directory, and where the pin says [NONE]. A pin that is no name
     * of the table is no pin.
     */
    fun of(cwd: String?, pins: Map<String, String> = emptyMap()): String? {
        if (cwd.isNullOrEmpty()) return null
        val pinned = pins[normalise(cwd)] ?: pins[cwd]
        if (pinned == NONE) return null
        if (pinned != null && pinned in NAMES) return pinned
        return ofPath(cwd)
    }

    /** A name's hue as `0xRRGGBB`, for paper or for the two dark themes; null for a word that is no name. */
    fun rgb(name: String?, paper: Boolean): Int? {
        val i = NAMES.indexOf(name)
        return if (i < 0) null else (if (paper) PAPER else DARK)[i]
    }

    /**
     * The map with the owner's pick on [path]: a name of the table pins that colour, [NONE] pins
     * no colour, null takes the pin away so the path's own colour is drawn again.
     */
    fun picked(pins: Map<String, String>, path: String, pick: String?): Map<String, String> {
        val key = normalise(path)
        val out = LinkedHashMap(pins)
        out.remove(key)
        if (pick != null && (pick == NONE || pick in NAMES)) out[key] = pick
        return out
    }

    /** Whether [path] is a key the hub would keep: absolute, within the cap, no `..` segment, no control character. */
    fun validPath(path: String): Boolean =
        path.startsWith("/") && path.toByteArray(Charsets.UTF_8).size <= MAX_PATH_BYTES &&
            path.none { it < ' ' || it == '\u007f' || it in '\u0080'..'\u009f' } && path.split('/').none { it == ".." }
}

/** The colours the owner pinned on directories, by exact path, as the hub holds them at [rev]. */
data class ColourMap(val colours: Map<String, String> = emptyMap(), val rev: Long = 0)
