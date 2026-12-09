package app.muxway.android.store

import app.muxway.android.protocol.Starters
import app.muxway.android.protocol.Where

import android.content.Context
import app.muxway.android.protocol.OpenMode
import app.muxway.android.protocol.Speech

enum class Theme { AMBER, GREEN, PAPER }

data class Settings(
    val hubs: List<Hub> = emptyList(),
    val current: String = "",
    val refreshSeconds: Int = 2,
    val lines: Int = 200,
    val textSp: Int = 12,
    val theme: Theme = Theme.AMBER,
    val blockScreenshots: Boolean = false,
    val hardwareKeyboard: Boolean = false,
    val effects: Boolean = true,
    val reflow: Boolean = false,
    val watch: Boolean = false,
    val notifyText: Boolean = false,
    val watchAnswer: Boolean = false,
    /** A text the watch sends to a Claude Code pane asks for a brief answer, on a host that takes the word. */
    val watchBrief: Boolean = true,
    /** The names of a shell pane's directory on its screen are links. */
    val names: Boolean = true,
    /** How a tapped file opens, and the person's own command when that is picked. */
    val openWith: OpenMode = OpenMode.PREVIEW,
    val openCommand: String = "",
    /** The ghost word after what is typed into a shell pane; off for a host shell that draws its own. */
    val suggest: Boolean = true,
    /** The ear: say what a pane needs, which kinds, and whether the loudspeaker may too. */
    val speak: Boolean = false,
    val speakKinds: Set<String> = Speech.DEFAULT_KINDS,
    val speakLoud: Boolean = false,
) {
    /** The hub in use, and its URL; empty until one is added. */
    val hub: Hub? get() = hubs.firstOrNull { it.id == current }
    val hubUrl: String get() = hub?.url ?: ""
}

/** Everything but the token, in plain app-private preferences. */
class SettingsStore(context: Context) {
    companion object {
        const val OPEN_COMMAND_MAX = 200
    }

    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun load(): Settings {
        val d = Settings()
        var hubs = Hubs.decode(prefs.getString("hubs", null))
        var current = prefs.getString("current", "") ?: ""
        // An install from before the list had one hub; it keeps the id its token is adopted under.
        val legacy = prefs.getString("hub_url", "") ?: ""
        if (hubs.isEmpty() && legacy.isNotEmpty()) {
            hubs = listOf(Hub(Hubs.LEGACY_ID, Hubs.defaultName(legacy, emptyList()), legacy))
            current = Hubs.LEGACY_ID
        }
        if (hubs.none { it.id == current }) current = hubs.firstOrNull()?.id ?: ""
        return Settings(
            hubs = hubs,
            current = current,
            refreshSeconds = prefs.getInt("refresh", d.refreshSeconds).coerceIn(1, 60),
            lines = prefs.getInt("lines", d.lines).coerceIn(10, 2000),
            textSp = prefs.getInt("text_sp", d.textSp).coerceIn(6, 24),
            theme = runCatching { Theme.valueOf(prefs.getString("theme", d.theme.name)!!) }.getOrDefault(d.theme),
            blockScreenshots = prefs.getBoolean("block_screenshots", d.blockScreenshots),
            hardwareKeyboard = prefs.getBoolean("hardware_keyboard", d.hardwareKeyboard),
            effects = prefs.getBoolean("effects", d.effects),
            reflow = prefs.getBoolean("reflow", d.reflow),
            watch = prefs.getBoolean("watch", d.watch),
            notifyText = prefs.getBoolean("notify_text", d.notifyText),
            watchAnswer = prefs.getBoolean("watch_answer", d.watchAnswer),
            watchBrief = prefs.getBoolean("watch_brief", d.watchBrief),
            names = prefs.getBoolean("names", d.names),
            openWith = runCatching { OpenMode.valueOf(prefs.getString("open_with", d.openWith.name)!!) }.getOrDefault(d.openWith),
            openCommand = (prefs.getString("open_command", d.openCommand) ?: "").take(OPEN_COMMAND_MAX),
            suggest = prefs.getBoolean("suggest", d.suggest),
            speak = prefs.getBoolean("speak", d.speak),
            speakKinds = Speech.kinds(prefs.getString("speak_kinds", null)),
            speakLoud = prefs.getBoolean("speak_loud", d.speakLoud),
        )
    }

    fun save(s: Settings) {
        prefs.edit()
            .putString("hubs", Hubs.encode(s.hubs))
            .putString("current", s.current)
            .remove("hub_url")
            .putInt("refresh", s.refreshSeconds)
            .putInt("lines", s.lines)
            .putInt("text_sp", s.textSp)
            .putString("theme", s.theme.name)
            .putBoolean("block_screenshots", s.blockScreenshots)
            .putBoolean("hardware_keyboard", s.hardwareKeyboard)
            .putBoolean("effects", s.effects)
            .putBoolean("reflow", s.reflow)
            .putBoolean("watch", s.watch)
            .putBoolean("notify_text", s.notifyText)
            .putBoolean("watch_answer", s.watchAnswer)
            .putBoolean("watch_brief", s.watchBrief)
            .putBoolean("names", s.names)
            .putString("open_with", s.openWith.name)
            .putString("open_command", s.openCommand.take(OPEN_COMMAND_MAX))
            .putBoolean("suggest", s.suggest)
            .putBoolean("speak", s.speak)
            .putString("speak_kinds", Speech.store(s.speakKinds))
            .putBoolean("speak_loud", s.speakLoud)
            .apply()
    }

    /** Where the app was last: `view` or `list`; started on the list after a view, it opens the desk. */
    fun lastPlace(): String = prefs.getString("last_place", "list") ?: "list"

    fun saveLastPlace(place: String) {
        prefs.edit().putString("last_place", place).apply()
    }

    /** The last lines sent to a shell, newest first, for the command row. */
    fun recent(): List<String> = prefs.getString("recent", "")!!.split('\n').filter { it.isNotEmpty() }

    fun saveRecent(lines: List<String>) {
        prefs.edit().putString("recent", lines.joinToString("\n")).apply()
    }

    /**
     * The directories this phone started a pane in lately, per hub and host (`hub~host`), newest
     * first: the empty tile offers them after the listing's. Kept on the device only, read back
     * through the shape the hub asks of a split's `dir`.
     */
    fun picks(key: String): List<String> = prefs.getString("where:$key", "")!!.split('\n').filter { it.isNotEmpty() && Where.validDir(it) }.take(Where.MAX)

    fun savePicks(key: String, dirs: List<String>) {
        prefs.edit().apply { if (dirs.isEmpty()) remove("where:$key") else putString("where:$key", dirs.joinToString("\n")) }.apply()
    }

    /** Forgets every hub's picks, or one hub's: on sign-out. */
    fun forgetPicks(hub: String? = null) {
        val e = prefs.edit()
        for (k in prefs.all.keys) if (k.startsWith("where:") && (hub == null || k.startsWith("where:$hub~"))) e.remove(k)
        e.apply()
    }

    /** What the empty tile's chosen card begins a pane with: a starter's word, or "" for the shell. */
    fun starter(): String = prefs.getString("starter", "")!!.takeIf { it in Starters.WORDS } ?: ""

    fun saveStarter(word: String) {
        prefs.edit().putString("starter", word.takeIf { it in Starters.WORDS } ?: "").apply()
    }

    /** The newest talk entry looked at, per hub id, so the messages count survives a restart. */
    fun talkSeen(): Map<String, Long> = prefs.getString("talk_seen", "")!!.split('\n').filter { '=' in it }
        .associate { it.substringBefore('=') to (it.substringAfter('=').toLongOrNull() ?: 0L) }

    fun saveTalkSeen(seen: Map<String, Long>) {
        prefs.edit().putString("talk_seen", seen.entries.joinToString("\n") { "${it.key}=${it.value}" }).apply()
    }
}
