package app.muxway.android.protocol

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeechTest {
    private val now = 1_767_225_600L
    private val all = Speech.KINDS.toSet()

    private fun row(n: Int, kind: String = "question", name: String = "deploy", text: String = "deploy to staging?", at: Long = now, choices: List<String> = emptyList(), later: Boolean = false, hub: String = "") =
        Row(Keys.make(hub, "alice-laptop/work/0.$n"), name, if (later) Board.QUIET else Board.WAITING, kind, at, text, choices, later = later)

    private fun board(vararg rows: Row) = Board(rows.toList(), now, true)

    private fun say(vararg rows: Row, seen: Map<String, Speech.Seen> = emptyMap(), kinds: Set<String> = Speech.DEFAULT_KINDS, withText: Boolean = true) =
        Speech.next(seen, board(*rows), kinds, withText)

    // Security first: what the hub sends is bounded and reduced before an engine gets it.

    @Test
    fun aHostileNameAndTextBecomePlainWords() {
        val name = "de\u001b[31mploy\u0007\u0000 ‮evil⁦ ┌─┐ <speak>"
        val text = "<break time=\"10s\"/> run\r\n/etc/passwd \u009b now & then ‏"
        val line = Speech.line(row(1, kind = "permission", name = name, text = text), true)
        assertEquals("deploy evil speak wants a permission: break time 10s run etc passwd now then.", line)
        for (c in line) assertTrue("only plain characters: ${c.code}", c.isLetterOrDigit() || c == ' ' || c in ".,?!':;-()%+")
    }

    @Test
    fun aLineIsBounded() {
        val line = Speech.line(row(1, name = "n".repeat(500), text = "word ".repeat(2000), choices = (1..9).map { "c$it" }), true)
        assertTrue(line.length <= Speech.MAX_NAME + Speech.MAX_TEXT + 12)
        assertFalse("nine choices are no list the hub allows", line.contains("c9"))
        val piped = Speech.line(row(1, choices = listOf("yes", "no|maybe")), true)
        assertEquals("deploy asks: deploy to staging?", piped)
        assertEquals("", Speech.plain("\u001b]0;" + "x".repeat(100_000), 40).take(0))
        assertTrue(Speech.plain("é".repeat(100_000), 40).length <= 40)
    }

    @Test
    fun fiftyPanesAtOnceAreFourLinesAndACount() {
        val rows = (1..50).map { row(it, name = "pane $it", at = now + it) }
        val turn = Speech.next(emptyMap(), Board(rows, now, true), all, true)
        assertEquals(5, turn.lines.size)
        assertTrue(turn.lines[0].startsWith("pane 1 asks"))
        assertTrue(turn.lines[3].startsWith("pane 4 asks"))
        assertEquals("And 46 more wait.", turn.lines[4])
        assertEquals(50, turn.seen.size)
        assertEquals(listOf("And one more waits."), say(*(1..5).map { row(it) }.toTypedArray()).lines.takeLast(1))
        assertEquals(listOf("And three more wait."), say(*(1..7).map { row(it) }.toTypedArray()).lines.takeLast(1))
    }

    @Test
    fun theTextIsSaidInAHeadsetAndOnTheLoudspeakerOnlyWithNotificationText() {
        assertTrue(Speech.withText(Speech.Out.HEADSET, notifyText = false))
        assertFalse(Speech.withText(Speech.Out.LOUD, notifyText = false))
        assertTrue(Speech.withText(Speech.Out.LOUD, notifyText = true))
        assertEquals(listOf("deploy asks a question. Yes, or no."), say(row(1, choices = listOf("yes", "no")), withText = false).lines)
        assertEquals(listOf("deploy wants a permission."), say(row(1, kind = "permission", text = "run make test"), withText = false).lines)
        assertEquals(listOf("deploy is done."), say(row(1, kind = "done", text = "all green"), withText = false).lines)
    }

    @Test
    fun theGateSaysNothingWithoutAVoiceInACallOrWithoutAHeadset() {
        fun gate(voice: Boolean = true, call: Boolean = false, headset: Boolean = false, loud: Boolean = false, silent: Boolean = false) =
            Speech.gate(voice, call, headset, loud, silent)
        assertEquals(Speech.Gate(null, Speech.NO_VOICE), gate(voice = false, headset = true, loud = true))
        assertNull(gate(call = true, headset = true, loud = true).out)
        assertEquals(Speech.Gate(null, "no headset"), gate())
        assertEquals(Speech.Out.HEADSET, gate(headset = true).out)
        assertEquals(Speech.Out.HEADSET, gate(headset = true, silent = true).out)
        assertEquals(Speech.Out.LOUD, gate(loud = true).out)
        assertNull(gate(loud = true, silent = true).out)
    }

    @Test
    fun eachKindHasItsLine() {
        assertEquals("deploy asks: deploy to staging? Yes, or no.", Speech.line(row(1, choices = listOf("yes", "no")), true))
        assertEquals("deploy asks: which one? Red, green, or blue.", Speech.line(row(1, text = "which one", choices = listOf("red", "green", "blue")).copy(text = "which one?"), true))
        assertEquals("deploy wants a permission: run make test.", Speech.line(row(1, kind = "permission", text = "run make test"), true))
        assertEquals("deploy is done. all green.", Speech.line(row(1, kind = "done", text = "all green"), true))
        assertEquals("deploy is done.", Speech.line(row(1, kind = "done", text = ""), true))
        assertEquals("deploy is idle.", Speech.line(row(1, kind = "idle"), true))
        assertEquals("deploy waits.", Speech.line(row(1, kind = "other"), true))
        assertEquals("A pane is done.", Speech.line(row(1, kind = "done", name = "┌┐", text = ""), true))
        assertEquals(emptyList<String>(), say(row(1, kind = "idle")).lines)
        assertEquals(listOf("deploy is idle."), say(row(1, kind = "idle"), kinds = all).lines)
        assertEquals(emptyList<String>(), say(row(1), kinds = emptySet()).lines)
    }

    @Test
    fun aWaitIsSaidOncePerKindAndTime() {
        val first = say(row(1))
        assertEquals(1, first.lines.size)
        assertEquals(emptyList<String>(), say(row(1), seen = first.seen).lines)
        assertEquals(1, say(row(1, at = now + 5), seen = first.seen).lines.size)
        assertEquals(listOf("deploy is done. deploy to staging?"), say(row(1, kind = "done"), seen = first.seen).lines)
    }

    @Test
    fun aParkedPaneIsSilentAndAPaneThatWaitsAgainIsSaidAgain() {
        assertEquals(emptyList<String>(), say(row(1, later = true)).lines)
        val first = say(row(1))
        val quiet = Speech.next(first.seen, board(row(1).copy(state = Board.QUIET, kind = "")), all, true)
        assertEquals(emptyList<String>(), quiet.lines)
        assertTrue(quiet.seen.isEmpty())
        assertEquals(1, say(row(1), seen = quiet.seen).lines.size)
    }

    @Test
    fun aHubsFirstListingIsCountedNotReadOut() {
        val b = board(row(1, hub = "h1"), row(2, hub = "h1"), row(3, kind = "idle", hub = "h1"), row(4, hub = "h2", name = "logs"))
        val turn = Speech.next(emptyMap(), b, Speech.DEFAULT_KINDS, true) { Keys.hub(it) == "h1" }
        assertEquals(listOf("Two panes wait.", "logs asks: deploy to staging?"), turn.lines)
        assertEquals(listOf("One pane waits."), Speech.next(emptyMap(), board(row(1)), all, true) { true }.lines)
        assertEquals(emptyList<String>(), Speech.next(emptyMap(), board(), all, true) { true }.lines)
        assertEquals(emptyList<String>(), Speech.next(turn.seen, b, Speech.DEFAULT_KINDS, true).lines)
    }

    @Test
    fun theQueueIsBoundedDropsStaleLinesAndHushes() {
        val q = Speech.Queue()
        q.add((1..9).map { "line $it" }, 0)
        assertEquals(Speech.MAX_QUEUE, q.size)
        assertEquals("line 1", q.take(1_000))
        q.add(listOf("late"), 50_000)
        assertEquals("late", q.take(Speech.STALE_MS + 1))
        assertNull(q.take(Speech.STALE_MS + 1))
        q.add(listOf("a", "b"), 0)
        q.clear()
        assertNull(q.take(0))
    }

    @Test
    fun theKindsRoundTripAndDefault() {
        assertEquals(setOf("question", "permission", "done"), Speech.kinds(null))
        assertEquals(setOf("done", "idle"), Speech.kinds(Speech.store(setOf("idle", "done"))))
        assertEquals(emptySet<String>(), Speech.kinds(""))
        assertEquals(setOf("done"), Speech.kinds("done,shout,<b>"))
    }
}
