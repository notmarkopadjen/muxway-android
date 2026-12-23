package app.muxway.android.protocol

import app.muxway.android.protocol.WindowLayout.Node
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The second parity round's readings of the listing: projects, the status cards, where a pane starts, a window fitted for some of its panes, the strip laid out, the tiles' look. */
class RoundTwoTest {
    private val now = 1_767_225_600L

    private fun pane(address: String, cwd: String? = null, command: String = "bash", kind: String? = null, at: Long = now, later: Boolean = false, laterAt: Long = 0, activity: Long = now, mode: String = "write", id: String = "%1") = Pane(
        host = address.substringBefore('/'), address = address, session = address.split('/')[1], windowIndex = address.split('/')[2].substringBefore('.').toInt(), window = "w",
        paneIndex = address.substringAfterLast('.').toInt(), paneId = id, width = 96, height = 28, title = "", command = command, mode = mode,
        alias = "", activity = activity, attention = kind?.let { Attention(it, at, "") }, cwd = cwd, later = later, laterAt = laterAt,
    )

    // The list's directories (#134, and #151: no groups, every row says its own)

    @Test
    fun aWindowIsDrawnOnceWithAllItsPanesWhateverDirectoriesTheyStandIn() {
        val a = pane("alice-laptop/work/0.0", "/home/alice/src/muxway")
        val b = pane("alice-laptop/work/0.1")
        val c = pane("alice-laptop/work/1.0", "/home/alice/src/muxway/web")
        val d = pane("alice-laptop/work/0.2", "/home/alice/src/app")
        val e = pane("alice-laptop/side/0.0", "/home/alice/src/muxway/")
        val windows = Projects.windows(listOf(a, b, c, d, e))
        // The listing's order, never the directory's: the panes of one directory stay in their windows.
        assertEquals(listOf("work" to 0, "work" to 1, "side" to 0), windows.map { it.session to it.index })
        assertEquals(listOf(a, b, d), windows[0].panes)
        assertEquals(listOf(c), windows[1].panes)
        assertEquals(listOf(e), windows[2].panes)
        assertEquals(emptyList<Projects.Window>(), Projects.windows(emptyList()))
    }

    @Test
    fun theDirectoriesOfAHostStandInOneColumn() {
        val panes = listOf(
            pane("alice-laptop/work/0.0", "/home/alice/src/muxway"),
            pane("alice-laptop/work/0.1"),
            pane("alice-laptop/work/0.2", "/home/alice/src/app"),
        )
        // As wide as the longest: whole on a wide screen, the last segment on a narrow one.
        assertEquals("~/src/muxway".length, Projects.column(panes, narrow = false))
        assertEquals("~/…/muxway".length, Projects.column(panes, narrow = true))
        assertEquals("~/src/app   ", Projects.cell("/home/alice/src/app", 12, narrow = false))
        assertEquals("~/…/app   ", Projects.cell("/home/alice/src/app", 10, narrow = true))
        assertEquals("~/…/muxway", Projects.cell("/home/alice/src/muxway/", 10, narrow = true))
        // A pane with no directory leaves the cell empty, as wide as the others.
        assertEquals("          ", Projects.cell(null, 10, narrow = true))
        assertEquals("          ", Projects.cell("", 10, narrow = true))
        // Where no pane of a host has one the column is not there: a reader's list.
        assertEquals(0, Projects.column(listOf(pane("alice-laptop/work/0.0"), pane("alice-laptop/work/0.1")), narrow = true))
        assertEquals("", Projects.cell(null, 0, narrow = true))
        assertEquals("", Projects.cell("/home/alice/src/app", 0, narrow = true))
    }

    @Test
    fun theColumnHasACapAndALongerDirectoryIsCut() {
        val long = "/srv/" + "a".repeat(30) + "/" + "b".repeat(30) + "/" + "c".repeat(30)
        assertEquals(Projects.WIDEST, Projects.column(listOf(pane("alice-laptop/work/0.0", long)), narrow = false))
        assertEquals(Projects.WIDEST_SHORT, Projects.column(listOf(pane("alice-laptop/work/0.0", long)), narrow = true))
        val cut = Projects.cell(long, Projects.WIDEST_SHORT, narrow = true)
        assertEquals("…/" + "c".repeat(11) + "…", cut)
        assertEquals(Projects.WIDEST_SHORT, cut.length)
        // Counted in characters, not in UTF-16 units; a cut never splits a pair.
        val wide = Projects.cell("/srv/" + "😀".repeat(20), 8, narrow = true)
        assertEquals(8, wide.codePointCount(0, wide.length))
        assertEquals("…/😀😀😀😀😀…", wide)
    }

    @Test
    fun aDirectoryWithALineBreakInItsNameStaysOnItsRow() {
        val cell = Projects.cell("/srv/a\nb\u001b[31m", 20, narrow = false)
        assertEquals(20, cell.length)
        assertEquals("/srv/a?b?[31m", cell.trimEnd())
        assertTrue(cell.none { it < ' ' })
    }

    @Test
    fun aDirectoryIsShortenedWithTheHomeAsATildeAndTheLastSegments() {
        assertEquals("~/src/muxway", Projects.short("/home/alice/src/muxway"))
        assertEquals("~", Projects.short("/home/alice"))
        assertEquals("/srv/www", Projects.short("/srv/www/"))
        assertEquals("~/…/b/c/d", Projects.short("/home/alice/a/b/c/d"))
        assertEquals("…/c/d/e", Projects.short("/opt/a/b/c/d/e"))
        assertEquals("/", Projects.short("/"))
        // A narrow screen's form: the last segment.
        assertEquals("~/…/muxway", Projects.short("/home/alice/src/muxway", 1))
        assertEquals("~/app", Projects.short("/home/alice/app", 1))
        assertEquals("…/www", Projects.short("/srv/www", 1))
    }

    @Test
    fun aPickPinsAColourNoneOrGivesThePathBack() {
        val pins = mapOf("/home/alice/tmp" to "none")
        assertEquals(mapOf("/home/alice/tmp" to "none", "/home/alice/src/app" to "mint"), Colours.picked(pins, "/home/alice/src/app/", "mint"))
        assertEquals(emptyMap<String, String>(), Colours.picked(pins, "/home/alice/tmp", null))
        assertEquals(mapOf("/home/alice/tmp" to "none"), Colours.picked(emptyMap(), "/home/alice/tmp", "none"))
        // A word outside the table pins nothing.
        assertEquals(emptyMap<String, String>(), Colours.picked(emptyMap(), "/home/alice/tmp", "red"))
    }

    @Test
    fun theMapToWriteCarriesItsRevision() {
        val body = Json.coloursBody(ColourMap(mapOf("/home/alice/src/app" to "mint"), 7))
        assertEquals(ColourMap(mapOf("/home/alice/src/app" to "mint"), 7), Json.colours(body))
    }

    // Status cards (#125)

    @Test
    fun cardsAreWaitingWorkingSleepingQuietWithAPlainShellInNone() {
        val waitLate = pane("h/s/0.0", command = "claude", kind = "question", at = now - 10)
        val waitEarly = pane("h/s/0.1", command = "codex", kind = "permission", at = now - 99)
        val work = pane("h/s/1.0", command = "claude")
        val sleepNew = pane("h/s/2.0", command = "claude", later = true, laterAt = now)
        val sleepOld = pane("h/s/2.1", later = true, laterAt = now - 50)
        val quiet = pane("h/s/3.0", command = "gemini")
        val done = pane("h/s/3.1", command = "claude").copy(doneAt = now)
        val shell = pane("h/s/4.0")
        val status = { p: Pane ->
            when (p) {
                waitLate, waitEarly -> Lens.Status.WAITING
                work -> Lens.Status.WORKING
                sleepNew, sleepOld -> Lens.Status.LATER
                done -> Lens.Status.DONE
                else -> Lens.Status.QUIET
            }
        }
        val cards = Cards.of(listOf(waitLate, waitEarly, work, sleepNew, sleepOld, quiet, done, shell), status)
        assertEquals(listOf(Cards.Kind.WAITING, Cards.Kind.WORKING, Cards.Kind.SLEEPING, Cards.Kind.QUIET), cards.map { it.kind })
        assertEquals(listOf(waitEarly, waitLate), cards[0].panes)
        assertEquals(listOf(sleepOld, sleepNew), cards[2].panes)
        assertEquals(listOf(quiet, done), cards[3].panes)
        assertTrue(cards.none { shell in it.panes })
        // A status with no panes has no card; nothing at all, no row.
        assertEquals(emptyList<Cards.Card>(), Cards.of(listOf(shell), status))
    }

    @Test
    fun aCardOpensItsFirstFourAndAHoldAddsAfterTheOpenOnes() {
        val card = listOf("a", "b", "c", "d", "e", "f")
        assertEquals(Cards.Opening(listOf("a", "b", "c", "d"), 2), Cards.opening(card))
        assertEquals(Cards.Opening(listOf("x", "a", "b", "c"), 3), Cards.opening(card, listOf("x")))
        assertEquals(Cards.Opening(listOf("b", "x", "a", "c"), 3), Cards.opening(card, listOf("b", "x")))
        assertEquals(Cards.Opening(listOf("a"), 0), Cards.opening(listOf("a")))
        assertEquals("column", Cards.even(3, wide = false))
        assertEquals("row", Cards.even(2, wide = true))
        assertEquals("grid", Cards.even(4, wide = false))
    }

    // Where a new pane starts (#130)

    @Test
    fun hereFirstThenTheHostsDirectoriesNewestFirstThenPicksAndHomeLast() {
        val source = pane("h/s/0.0", "/home/alice/src/app")
        val panes = listOf(
            source,
            pane("h/s/0.1", "/home/alice/src/old", activity = now - 100),
            pane("h/s/1.0", "/home/alice/src/new", activity = now + 5),
            pane("h/s/1.1", "/home/alice/src/app", activity = now + 9),
            pane("other/s/0.0", "/home/bob/elsewhere"),
            pane("h/s/2.0", "/home/alice/read", mode = "read"),
        )
        val host = Host("h", true, cwd = true, home = true)
        val rows = Where.rows(panes, source, host, picks = listOf("/home/alice/src/gone", "/home/alice/src/new", "../escape"))
        assertEquals(listOf("/home/alice/src/app", "/home/alice/src/new", "/home/alice/src/old", "/home/alice/src/gone", ""), rows.map { it.dir })
        assertTrue(rows[0].here)
        assertTrue(rows.last().home)
        assertTrue(Where.asks(rows, host))
        // A host that takes no directory offers here, and home where it takes that.
        assertEquals(listOf(Where.Row("/home/alice/src/app", here = true)), Where.rows(panes, source, Host("h", true)))
        assertFalse(Where.asks(Where.rows(panes, source, Host("h", true)), Host("h", true)))
        assertTrue(Where.asks(listOf(Where.Row("", here = true)), Host("h", true, start = true)))
        // Here with no path when the phone was not told the directory.
        assertEquals(Where.Row("", here = true), Where.rows(panes, pane("h/s/5.0"), host)[0])
    }

    @Test
    fun fourteenRowsAtMostHereAmongThem() {
        val source = pane("h/s/0.0", "/d/0")
        val panes = listOf(source) + (1..30).map { pane("h/s/$it.0", "/d/$it") }
        val rows = Where.rows(panes, source, Host("h", true, cwd = true, home = true))
        assertEquals(Where.MAX + 1, rows.size)
        assertTrue(rows.last().home)
    }

    @Test
    fun aPickIsKeptOnlyWhenTheHubWouldTakeItAsADir() {
        assertTrue(Where.validDir("/"))
        assertTrue(Where.validDir("/home/alice/src"))
        for (bad in listOf("", "relative", "/a/../b", "/a/./b", "/a//b", "/a/", "/a\u0007b", "/" + "x".repeat(1024))) assertFalse(bad, Where.validDir(bad))
        assertEquals(listOf("/b", "/a"), Where.noted(listOf("/a", "/b"), "/b"))
        assertEquals(listOf("/a"), Where.noted(listOf("/a"), "nope"))
        assertEquals(Where.MAX, (1..30).fold(emptyList<String>()) { acc, i -> Where.noted(acc, "/d/$i") }.size)
    }

    @Test
    fun theStartersAreTheFixedWordsAndAChoiceTheHostHasNotGotIsTheShell() {
        val host = Host("h", true, start = true, starters = listOf("claude", "codex"))
        val cards = Starters.of(host)!!
        assertEquals(listOf("claude", "codex", "agy", "gemini", "copilot", "opencode"), cards.map { it.first.word })
        assertEquals(listOf(true, true, false, false, false, false), cards.map { it.second })
        assertNull(Starters.of(Host("h", true)))
        assertEquals("codex", Starters.chosen("codex", host))
        assertNull(Starters.chosen("gemini", host))
        assertNull(Starters.chosen(null, host))
    }

    @Test
    fun theSplitCarriesADirOrHomeAndAStarterWord() {
        fun fields(json: String) = org.json.JSONObject(json).let { o -> o.keys().asSequence().associateWith { o.get(it) } }
        assertEquals(mapOf("direction" to "v", "dir" to "/home/alice/src/app", "start" to "claude"), fields(Json.split("v", "/home/alice/src/app", start = "claude")))
        assertEquals(mapOf("direction" to "h", "home" to true), fields(Json.split("h", home = true)))
        assertEquals(mapOf<String, Any>("direction" to "h"), fields(Json.split("h")))
        val hosts = Json.hosts("""{"hosts":[{"name":"h","online":true,"cwd":true,"home":true,"start":true,"starters":["claude","rm -rf","codex","claude"]}]}""")
        assertEquals(Host("h", true, cwd = true, home = true, start = true, starters = listOf("claude", "codex")), hosts[0])
    }

    // Some of a window's panes (#135)

    @Test
    fun twoOfThreePanesOfAWindowFitItWithTheThirdInAStack() {
        // Two tiles side by side, both of one window; its third pane is not open.
        val tree = Node.Split(true, listOf(Node.Leaf(0), Node.Leaf(1)), "r")
        val sizes = listOf(WindowLayout.Size(40, 20), WindowLayout.Size(40, 20))
        val e = SomeOfAWindow.exact(tree, listOf(0, 1), sizes, listOf("%1", "%2"), listOf("%3"))
        val host = WindowLayout.parse(e.layout)!!
        assertEquals(listOf("%1", "%2", "%3"), WindowLayout.panes(host).map { it.id })
        val panes = WindowLayout.panes(host).associateBy { it.id }
        assertEquals(40, panes.getValue("%1").w)
        assertEquals(40, panes.getValue("%2").w)
        assertEquals(SomeOfAWindow.HIDDEN_COLS, panes.getValue("%3").w)
        assertEquals(WindowLayout.Size(40, 20), e.sizes[0])
    }

    @Test
    fun aHiddenPaneTakesTheOtherWindowsPlaceSoAGridRowKeepsItsWidth() {
        // A grid: top row tiles 0 and 1 (window A), bottom row tiles 2 (window A) and 3 (window B).
        val tree = Node.Split(false, listOf(Node.Split(true, listOf(Node.Leaf(0), Node.Leaf(1)), "r.0"), Node.Split(true, listOf(Node.Leaf(2), Node.Leaf(3)), "r.1")), "r")
        val sizes = List(4) { WindowLayout.Size(30, 10) }
        val e = SomeOfAWindow.exact(tree, listOf(0, 1, 2), sizes, listOf("%1", "%2", "%3", "%9"), listOf("%4"))
        val panes = WindowLayout.panes(WindowLayout.parse(e.layout)!!).associateBy { it.id }
        assertEquals(setOf("%1", "%2", "%3", "%4"), panes.keys)
        assertEquals(30, panes.getValue("%3").w)
        assertEquals(30, panes.getValue("%4").w)
        assertEquals(61, e.cols)
    }

    @Test
    fun withNothingHiddenTheTilesAreTheLayout() {
        val tree = Node.Split(true, listOf(Node.Leaf(0), Node.Leaf(1), Node.Leaf(2)), "r")
        val t = SomeOfAWindow.tree(tree, listOf(0, 2), 3, 0)
        assertEquals(listOf(0, 2), Tiles.leaves(t))
    }

    // The strip laid out (#126)

    @Test
    fun theStripOpensAlongFromThePaneShownComingRound() {
        val order = listOf("a", "b", "c", "d", "e", "f")
        assertEquals(listOf("e", "f", "a", "b"), StripOut.panes(order, "e", 4))
        assertEquals(listOf("b", "c"), StripOut.panes(listOf("a", "b", "c").filter { it != "a" }, "b", 4))
        assertEquals(listOf("x"), StripOut.panes(order, "x", 4))
    }

    // The tiles' look (#127, #128, #129)

    @Test
    fun amongSeveralTilesTheOneThatWaitsGlowsAndTheOthersStepBack() {
        val w = Lens.Status.WAITING
        val looks = TileLook.of(listOf(Lens.Status.QUIET, w, Lens.Status.DONE, Lens.Status.WORKING), focused = 0)
        assertEquals(TileLook.Look(1f, 1f, TileLook.WORKING_HEADER_TINT, TileLook.WORKING_SCREEN_GLOW), looks[0])
        assertEquals(TileLook.Look(1f, 1f, TileLook.HEADER_TINT, TileLook.WAITING_SCREEN_GLOW), looks[1])
        assertEquals(TileLook.Look(0.8f, 1f, TileLook.WORKING_HEADER_TINT, TileLook.WORKING_SCREEN_GLOW), looks[2])
        assertEquals(TileLook.Look(0.5f, 0.7f, TileLook.WORKING_HEADER_TINT, TileLook.WORKING_SCREEN_GLOW), looks[3])
    }

    @Test
    fun nothingStepsBackWhenNothingWaitsNorWithOneTile() {
        val quiet = TileLook.of(listOf(Lens.Status.QUIET, Lens.Status.WORKING, null), focused = 1)
        assertEquals(listOf(1f, 1f, 1f), quiet.map { it.screen })
        assertEquals(TileLook.HEADER_TINT, quiet[0].headerTint)
        assertEquals(TileLook.WORKING_HEADER_TINT, quiet[1].headerTint)
        val alone = TileLook.of(listOf(Lens.Status.WAITING), focused = 0)
        assertEquals(TileLook.Look(1f, 1f, TileLook.HEADER_TINT, TileLook.WAITING_SCREEN_GLOW), alone[0])
        assertEquals(30f, TileLook.glowDepth(600f, 900f, 8f))
        assertEquals(8f, TileLook.glowDepth(100f, 90f, 8f))
    }
}
