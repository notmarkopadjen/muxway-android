package app.muxway.android.protocol

/**
 * A pane's directory on its row of the list: how the path is shortened, and how wide the column
 * is that holds it. The list is not grouped by directory (the core's `docs/ui-guideline.md` §1.3,
 * *directory*, decided by the owner on 2026-12-22): every row says its own. Drawing only: the
 * colour is the whole path's ([Colours]), never the shortened one's.
 */
object Projects {
    /** The widest a directory column gets, in characters: the whole form, and a narrow screen's last segment. */
    const val WIDEST = 36
    const val WIDEST_SHORT = 14

    /** The segments a row keeps of a long path: three, and one on a narrow screen. */
    const val SEGMENTS = 3
    const val SEGMENTS_SHORT = 1

    private val HOME = Regex("^(/home/[^/]+|/Users/[^/]+|/root)(/|$)")

    /** The home directory a path of the usual shape carries; the hub tells no client where home is. */
    fun homeOf(path: String): String? = HOME.find(path)?.groupValues?.get(1)

    /** How a directory reads on a row: `~` for the home directory, the last [segments] when it is long. */
    fun short(path: String, segments: Int = SEGMENTS): String {
        var p = Colours.normalise(path)
        homeOf(p)?.let { p = "~" + p.substring(it.length) }
        val parts = p.split('/')
        if (parts.size <= segments + 1) return p
        return (if (p.startsWith("~")) "~/…/" else "…/") + parts.takeLast(segments).joinToString("/")
    }

    /**
     * The width of one host's directory column, in characters: its longest path as a row draws it
     * ([narrow]: the last segment only), no wider than [WIDEST] ([WIDEST_SHORT]). 0 where no pane
     * has a directory, so a reader's list has no empty column.
     */
    fun column(panes: List<Pane>, narrow: Boolean): Int {
        var widest = 0
        for (p in panes) {
            val cwd = p.cwd
            if (cwd.isNullOrEmpty()) continue
            val s = short(cwd, if (narrow) SEGMENTS_SHORT else SEGMENTS)
            widest = maxOf(widest, s.codePointCount(0, s.length))
        }
        return minOf(widest, if (narrow) WIDEST_SHORT else WIDEST)
    }

    /**
     * A row's cell of the column: the shortened path, exactly [width] characters, padded with
     * spaces or cut with `…`; all spaces for a pane with no directory, so the names stand in one
     * column either way. A character that would break the line (a control character) is a `?`.
     */
    fun cell(cwd: String?, width: Int, narrow: Boolean): String {
        if (width <= 0) return ""
        if (cwd.isNullOrEmpty()) return " ".repeat(width)
        val s = short(cwd, if (narrow) SEGMENTS_SHORT else SEGMENTS).map { if (it < ' ' || it == '\u007f') '?' else it }.joinToString("")
        val n = s.codePointCount(0, s.length)
        if (n <= width) return s + " ".repeat(width - n)
        return s.substring(0, s.offsetByCodePoints(0, width - 1)) + "…"
    }

    /** One window's panes, in the order the listing gives; the windows of a host in the order their first pane comes. */
    data class Window(val session: String, val index: Int, val panes: List<Pane>)

    /** One host's panes by window: a window is drawn once, with all its panes, whatever directories they stand in. */
    fun windows(panes: List<Pane>): List<Window> =
        panes.groupBy { it.session to it.windowIndex }.map { (w, ps) -> Window(w.first, w.second, ps) }
}
