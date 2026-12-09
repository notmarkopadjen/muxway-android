package app.muxway.android.protocol

/**
 * A project is a directory: the panes of one host that run in the same `cwd`, in the order the
 * listing gives, as the core's `docs/ui-guideline.md` §1.3 (*project*) says. The grouping never
 * crosses a host, which is why this takes one host's panes and nothing more. Panes with no
 * directory (a pane the token may not write, a host without preview roots) go in one last group
 * that has no heading. Drawing only: the colour is the whole path's ([Colours]), never the
 * shortened heading's.
 */
object Projects {
    /** [dir] is the normalised path, null for the last group, the panes with none. */
    data class Project(val dir: String?, val panes: List<Pane>)

    fun of(panes: List<Pane>): List<Project> {
        val byDir = LinkedHashMap<String, MutableList<Pane>>()
        val loose = ArrayList<Pane>()
        for (p in panes) {
            val cwd = p.cwd
            if (cwd.isNullOrEmpty()) { loose.add(p); continue }
            byDir.getOrPut(Colours.normalise(cwd)) { ArrayList() }.add(p)
        }
        val out = byDir.map { (d, ps) -> Project(d, ps) }.toMutableList()
        if (loose.isNotEmpty()) out.add(Project(null, loose))
        return out
    }

    private val HOME = Regex("^(/home/[^/]+|/Users/[^/]+|/root)(/|$)")

    /** The home directory a path of the usual shape carries; the hub tells no client where home is. */
    fun homeOf(path: String): String? = HOME.find(path)?.groupValues?.get(1)

    /** How a directory reads as a heading: `~` for the home directory, the last [segments] when it is long. */
    fun short(path: String, segments: Int = 3): String {
        var p = Colours.normalise(path)
        homeOf(p)?.let { p = "~" + p.substring(it.length) }
        val parts = p.split('/')
        if (parts.size <= segments + 1) return p
        return (if (p.startsWith("~")) "~/…/" else "…/") + parts.takeLast(segments).joinToString("/")
    }
}
