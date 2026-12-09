package app.muxway.android.ui

import app.muxway.android.protocol.Pane
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TileFitTest {
    private val windows = mapOf("a/w/0.0" to "a/w/0", "a/w/0.1" to "a/w/0", "a/w/0.2" to "a/w/0", "a/w/1.0" to "a/w/1", "b/w/0.0" to "b/w/0")
    private fun held(open: List<String>, focused: String) = TileFit.held(open, focused, windows::getValue)

    private fun pane(address: String, id: String, mode: String = "write") = Pane(
        host = address.substringBefore('/'), address = address, session = "w", windowIndex = address.substringAfter("w/").substringBefore('.').toInt(),
        window = "shell", paneIndex = address.substringAfterLast('.').toInt(), paneId = id, width = 80, height = 24, title = "", command = "bash",
        mode = mode, alias = "", activity = 0L, attention = null,
    )
    private val listed = listOf(pane("a/w/0.0", "%1"), pane("a/w/0.1", "%2"), pane("a/w/0.2", "%3", mode = "read"), pane("a/w/1.0", "%4"), pane("b/w/0.0", "%5"))
    private fun one(open: List<String>, panes: List<Pane> = listed) = TileFit.oneWindow(open, panes, windows::getValue)

    @Test
    fun everyPaneOfOneWindowOpenAsTilesGivesTheirIdsInTileOrder() {
        val two = listOf(pane("a/w/0.0", "%1"), pane("a/w/0.1", "%2"), pane("b/w/0.0", "%5"))
        assertEquals(listOf("%1", "%2"), one(listOf("a/w/0.0", "a/w/0.1"), two))
        assertEquals(listOf("%2", "%1"), one(listOf("a/w/0.1", "a/w/0.0"), two))
    }

    @Test
    fun aPaneMissingOrOfAnotherWindowKeepsTheHeldPathAndAReadOnlyOneOnlyFollows() {
        assertNull(one(listOf("a/w/0.0", "a/w/0.1")))
        assertEquals(listOf("%1", "%2", "%3"), one(listOf("a/w/0.0", "a/w/0.1", "a/w/0.2")))
        assertEquals(false, TileFit.movable(listOf("a/w/0.0", "a/w/0.1", "a/w/0.2"), listed))
        assertEquals(true, TileFit.movable(listOf("a/w/0.0", "a/w/0.1"), listed))
        assertNull(one(listOf("a/w/0.0", "b/w/0.0")))
        assertNull(one(listOf("a/w/0.0")))
        assertNull(one(listOf("a/w/0.0", "a/w/0.1"), listOf(pane("a/w/0.0", "1"), pane("a/w/0.1", "%2"))))
    }

    @Test
    fun tilesOfOtherWindowsAreNeverHeld() {
        assertEquals(emptySet<String>(), held(listOf("a/w/0.0", "a/w/1.0", "b/w/0.0"), "a/w/0.0"))
        assertEquals(emptySet<String>(), held(listOf("a/w/0.0"), "a/w/0.0"))
    }

    @Test
    fun theFocusedTileOfAWindowFitsAndTheOthersAreHeld() {
        assertEquals(setOf("a/w/0.0"), held(listOf("a/w/0.0", "a/w/0.1"), "a/w/0.1"))
        assertEquals(setOf("a/w/0.1"), held(listOf("a/w/0.0", "a/w/0.1"), "a/w/0.0"))
    }

    private fun siblings(key: String, panes: List<Pane>) = TileFit.siblings(key, panes, windowOf = { it.substringBeforeLast('.') })

    @Test
    fun aListedPaneOfTheSameWindowIsASibling() {
        assertEquals(true, siblings("a/w/0.0", listOf(pane("a/w/0.0", "%1"), pane("a/w/0.1", "%2"))))
        assertEquals(false, siblings("a/w/0.0", listOf(pane("a/w/0.0", "%1"), pane("a/w/1.0", "%4"))))
    }

    @Test
    fun theWindowsLayoutCountsThePanesTheTokenCannotSee() {
        val two = pane("a/w/0.3", "%7").copy(windowLayout = "c3a1,62x42,0,0{31x42,0,0,7,30x42,32,0,8}")
        assertEquals(true, siblings("a/w/0.3", listOf(two)))
        val one = pane("a/w/0.0", "%1").copy(windowLayout = "c3a1,62x42,0,0,1")
        assertEquals(false, siblings("a/w/0.0", listOf(one)))
    }

    @Test
    fun noLayoutOrABrokenOneMeansNoSiblingsKnown() {
        assertEquals(false, siblings("a/w/0.0", listOf(pane("a/w/0.0", "%1"))))
        assertEquals(false, siblings("a/w/0.0", listOf(pane("a/w/0.0", "%1").copy(windowLayout = "not a layout"))))
        assertEquals(false, siblings("a/w/0.0", emptyList()))
    }

    @Test
    fun withTheFocusElsewhereTheFirstOfTheWindowFits() {
        assertEquals(setOf("a/w/0.1"), held(listOf("a/w/1.0", "a/w/0.0", "a/w/0.1"), "a/w/1.0"))
        assertEquals(setOf("a/w/0.0"), held(listOf("a/w/0.1", "a/w/0.0", "b/w/0.0"), "b/w/0.0"))
    }

    @Test
    fun zoomOutLeavesTheParkedPanesParkedThePaneZoomedFromExcepted() {
        fun out(focused: String, saved: List<String>?, panes: List<Pane>) = TileFit.zoomOut(focused, saved, panes, windows::getValue, 4)
        // The window's panes side by side in the listing's order, the pane shown among them.
        assertEquals(listOf("a/w/0.0", "a/w/0.1", "a/w/0.2"), out("a/w/0.1", null, listed))
        // A parked neighbour stays in the minimised row: no tile for it, so nothing wakes it.
        val parked = listed.map { if (it.address == "a/w/0.2") it.copy(later = true) else it }
        assertEquals(listOf("a/w/0.0", "a/w/0.1"), out("a/w/0.0", null, parked))
        // The pane zoomed from is shown whatever its mark says.
        assertEquals(listOf("a/w/0.0", "a/w/0.2"), out("a/w/0.2", null, parked.map { if (it.address == "a/w/0.1") it.copy(later = true) else it }))
        // Every other pane of the window parked, or none there: the pane stays alone.
        assertNull(out("a/w/0.0", null, listed.map { if (it.address != "a/w/0.0") it.copy(later = true) else it }))
        assertNull(out("a/w/1.0", null, listed))
        // Back to the tiles the zoom came from, less one parked while the view was zoomed in.
        val from = listOf("a/w/0.0", "a/w/1.0", "b/w/0.0")
        assertEquals(from, out("a/w/1.0", from, listed))
        assertEquals(listOf("a/w/0.0", "a/w/1.0"), out("a/w/1.0", from, listed.map { if (it.address == "b/w/0.0") it.copy(later = true) else it }))
        // With every other of them parked the window's own panes are what is left to open, if any.
        val gone = listed.map { if (it.address == "a/w/1.0" || it.address == "b/w/0.0") it.copy(later = true) else it }
        assertEquals(listOf("a/w/0.0", "a/w/0.1", "a/w/0.2"), out("a/w/0.0", from, gone))
        // Four at most.
        val five = (0..4).map { pane("a/w/0.$it", "%1$it") }
        val w = { k: String -> "a/w/0" }
        assertEquals(4, TileFit.zoomOut("a/w/0.4", null, five, w, 4)!!.size)
        assertEquals(true, "a/w/0.4" in TileFit.zoomOut("a/w/0.4", null, five, w, 4)!!)
    }

    @Test
    fun twoOfThreeWritablePanesOfAWindowFitItAsOneWithTheThirdHidden() {
        val all = listOf(pane("a/w/0.0", "%1"), pane("a/w/0.1", "%2"), pane("a/w/0.2", "%3"), pane("b/w/0.0", "%5"))
        val some = TileFit.someFits(listOf("a/w/0.0", "b/w/0.0", "a/w/0.1"), all, windows::getValue)
        assertEquals(listOf(TileFit.Some(listOf(0, 2), "a/w/0.0", listOf("%1", "%5", "%2"), listOf("%3"))), some)
        // Every pane of the window open is the whole-window fit's, not this one's.
        assertEquals(emptyList<TileFit.Some>(), TileFit.someFits(listOf("a/w/0.0", "a/w/0.1", "a/w/0.2"), all, windows::getValue))
    }

    @Test
    fun aReadOnlyPaneOrOneTheTokenCannotSeeKeepsTheOldRule() {
        // The listing's third pane is read-only.
        assertEquals(emptyList<TileFit.Some>(), TileFit.someFits(listOf("a/w/0.0", "a/w/0.1"), listed, windows::getValue))
        // The window's layout names a pane the listing does not.
        val hidden = listOf(pane("a/w/0.0", "%1"), pane("a/w/0.1", "%2"), pane("a/w/0.2", "%3")).map { it.copy(windowLayout = "c5a1,120x30,0,0{40x30,0,0,1,39x30,41,0,2,19x30,81,0,3,19x30,101,0,7}") }
        assertEquals(emptyList<TileFit.Some>(), TileFit.someFits(listOf("a/w/0.0", "a/w/0.1"), hidden, windows::getValue))
    }
}
