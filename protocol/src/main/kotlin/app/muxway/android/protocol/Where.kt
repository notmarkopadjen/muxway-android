package app.muxway.android.protocol

/**
 * Where a new pane starts, which the empty tile asks (the core's `docs/ui-guideline.md` §1.3,
 * *where*, and §1.4, *empty tile*): *here*, where the pane being split stands; the host's other
 * directories, newest activity first, read from the listing the client holds; the directories
 * this phone started a pane in lately on that host; each once, [MAX] at most, *here* among them;
 * and last, apart, *home*, a word the host's agent resolves: the client is never told where it
 * is. A directory is offered only on a host whose entry has `cwd`, home only where it has `home`.
 */
object Where {
    const val MAX = 14
    const val PATH_MAX = 1024

    /** [dir] is empty for *here* on a pane whose directory the phone was not told, and for home. */
    data class Row(val dir: String, val here: Boolean = false, val home: Boolean = false)

    /** Beside on a wide pane, below on a tall one: a cell is about twice as tall as it is wide. */
    fun direction(p: Pane): String = if (p.width > 2 * p.height) "h" else "v"

    fun rows(panes: List<Pane>, source: Pane?, host: Host?, picks: List<String> = emptyList(), max: Int = MAX): List<Row> {
        if (source == null) return emptyList()
        val out = arrayListOf(Row(source.cwd?.takeIf { it.isNotEmpty() }?.let { Colours.normalise(it) } ?: "", here = true))
        if (host?.cwd == true) {
            val listed = panes.withIndex()
                .filter { (_, p) -> p.host == source.host && p.hub == source.hub && p.writable && !p.cwd.isNullOrEmpty() }
                .sortedWith(compareBy({ -it.value.activity }, { it.index }))
                .map { Colours.normalise(it.value.cwd!!) }
            val seen = hashSetOf(out[0].dir)
            for (d in listed + picks.map { Colours.normalise(it) }) {
                if (out.size >= max) break
                if (d.isEmpty() || !validDir(d) || !seen.add(d)) continue
                out.add(Row(d))
            }
        }
        if (host?.home == true) out.add(Row("", home = true))
        return out
    }

    /** Whether `+ pane` has a question to ask on this host; otherwise it splits at once, where the source stands. */
    fun asks(rows: List<Row>, host: Host?): Boolean = host?.home == true || host?.start == true || (host?.cwd == true && rows.size > 1)

    /** The hub's check of a split's `dir`: absolute, at most 1024 bytes, no control character, no empty, `.` or `..` segment, no trailing slash. */
    fun validDir(dir: String): Boolean {
        if (!dir.startsWith("/") || dir.toByteArray(Charsets.UTF_8).size > PATH_MAX) return false
        if (dir.any { it < ' ' || it == '\u007f' }) return false
        if (dir == "/") return true
        return dir.substring(1).split('/').all { it.isNotEmpty() && it != "." && it != ".." }
    }

    /** The picks kept for a host, newest first: [dir] put first, the list capped; nothing kept that could not be sent. */
    fun noted(picks: List<String>, dir: String): List<String> =
        if (!validDir(dir)) picks else (listOf(dir) + picks.filter { it != dir }).filter { validDir(it) }.take(MAX)
}

/**
 * What a new pane begins with: a shell, or one of the AI CLIs the host's agent found installed,
 * each by a word of the protocol's fixed list, never a command. The agent types the CLI's command
 * itself. [key] chooses the card from a hardware keyboard.
 */
object Starters {
    data class Starter(val word: String, val name: String, val agent: Lens.Agent?, val key: Char)

    val ALL = listOf(
        Starter("claude", "Claude", Lens.Agent.CLAUDE, 'c'),
        Starter("codex", "Codex", Lens.Agent.CODEX, 'x'),
        Starter("agy", "Antigravity", Lens.Agent.ANTIGRAVITY, 'a'),
        Starter("gemini", "Gemini", Lens.Agent.GEMINI, 'g'),
        Starter("copilot", "Copilot", Lens.Agent.COPILOT, 'p'),
        Starter("opencode", "OpenCode", Lens.Agent.OPENCODE, 'o'),
    )
    val WORDS = ALL.map { it.word }.toSet()
    const val SHELL_KEY = 's'

    /** The cards a host offers, each with whether the host has it; null for a host that begins a pane with a shell only. */
    fun of(host: Host?): List<Pair<Starter, Boolean>>? = if (host?.start != true) null else ALL.map { it to (it.word in host.starters) }

    /** What a pick starts with on [host]: the chosen word where the host has it, else the shell (null). */
    fun chosen(word: String?, host: Host?): String? = word?.takeIf { host?.start == true && it in host.starters }
}
