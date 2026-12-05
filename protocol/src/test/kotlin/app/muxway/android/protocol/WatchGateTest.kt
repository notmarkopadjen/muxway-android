package app.muxway.android.protocol

import app.muxway.android.e2e.Request
import app.muxway.android.e2e.Response
import app.muxway.android.e2e.TinyServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The phone's gate in front of the hub, against a server that records what reaches it. */
class WatchGateTest {
    private val seen = java.util.Collections.synchronizedList(ArrayList<Request>())
    private var answer: (Request) -> Response = { r ->
        when {
            r.path.endsWith("/input") -> Response(204)
            r.path == "/v1/transcribe" && r.method == "GET" -> Response(204)
            r.path == "/v1/transcribe" -> json(200, """{"text":"yes deploy it"}""")
            r.header("If-None-Match") == "\"a1\"" -> Response(304)
            else -> json(200, """{"pane":$paneJson,"content":"$ make deploy\n\u001b[33mDeploy to prod? (y/N)\u001b[0m "}""", mapOf("ETag" to "\"a1\""))
        }
    }
    private val server = TinyServer { seen.add(it); answer(it) }
    private val token = "mxt_" + "B".repeat(43)
    private val address = "alice-laptop/work/0.1"
    private val paneJson = """{"host":"alice-laptop","address":"$address","session":"work","window_index":0,"pane_index":1,"pane_id":"%5","mode":"write","title":"deploy","command":"bash"}"""
    private var allowed = true
    private var now = 1_767_225_600_000L
    private var panes = listOf(pane(address, "write"), pane("alice-laptop/work/0.2", "read"))

    @After
    fun stop() = server.close()

    private fun pane(address: String, mode: String, choices: List<String> = emptyList()) = Pane(
        host = "alice-laptop", address = address, session = "work", windowIndex = 0, window = "main", paneIndex = 1, paneId = "%5",
        width = 80, height = 24, title = "deploy", command = "bash", mode = mode, alias = "", activity = 0,
        attention = if (choices.isEmpty()) null else Attention("question", 1, "deploy?", choices),
    )

    private fun json(status: Int, body: String, headers: Map<String, String> = emptyMap()) =
        Response(status, body.toByteArray(), mapOf("Content-Type" to "application/json") + headers)

    private fun gate() = WatchGate({ Api(server.url, token, "test") }, { panes }, { allowed }, { now })

    private fun bodies() = seen.filter { it.path.endsWith("/input") }.map { String(it.body) }

    @Test
    fun aKeyOutsideTheWhitelistOrAnUnknownPaneNeverReachesTheHub() {
        val g = gate()
        for (bad in listOf("F1", "C-d", "Left", "\u001b[A", "", "x".repeat(10_000))) {
            assertEquals(WatchGate.REFUSED, g.key(Wire.Key("k-$bad", address, bad)).error)
        }
        assertEquals(WatchGate.REFUSED, g.key(Wire.Key("k-unknown", "alice-laptop/work/9.9", "Enter")).error)
        assertEquals(WatchGate.READ_ONLY, g.key(Wire.Key("k-ro", "alice-laptop/work/0.2", "Enter")).error)
        assertEquals(WatchGate.REFUSED, g.read(Wire.Read("r-unknown", "alice-laptop/work/9.9", "")).error)
        assertTrue(seen.isEmpty())
    }

    @Test
    fun textIsCleanedAndCappedAndAHeardIdMustBeKnown() {
        val g = gate()
        for (bad in listOf("", "\u0007", "\u001b[2J", "a".repeat(5000))) {
            assertEquals(WatchGate.REFUSED, g.text(Wire.Text("t-${bad.hashCode()}", address, bad, "", true)).error)
        }
        assertEquals(WatchGate.REFUSED, g.text(Wire.Text("t-fake", address, "", "never-heard", true)).error)
        assertTrue(seen.isEmpty())
        assertTrue(g.text(Wire.Text("t-y", address, "y", "", true)).ok)
        now += 2_000
        assertTrue(g.text(Wire.Text("t-typed", address, "echo hi\u0007\u001b[2J there", "", false)).ok)
        assertEquals(listOf("""{"text":"y"}""", """{"key":"Enter"}""", """{"text":"echo hi there"}"""), bodies())
    }

    @Test
    fun anAnswerMustBeAChoiceTheListingCarriesForThatPane() {
        answer = { r -> if (r.path.endsWith("/answer")) Response(204) else Response(404) }
        panes = listOf(pane(address, "write", listOf("yes", "no")), pane("alice-laptop/work/0.2", "write"))
        val g = gate()
        assertEquals(WatchGate.REFUSED, g.answer(Wire.Answer("a1", address, "maybe")).error)
        assertEquals(WatchGate.REFUSED, g.answer(Wire.Answer("a2", "alice-laptop/work/0.2", "yes")).error)
        assertEquals(WatchGate.REFUSED, g.answer(Wire.Answer("a3", "alice-laptop/work/9.9", "yes")).error)
        assertTrue(seen.isEmpty())
        assertTrue(g.answer(Wire.Answer("a4", address, "yes")).ok)
        assertEquals("/v1/panes/$address/answer", seen.single().path)
        assertEquals("""{"choice":"yes"}""", String(seen.single().body))
        allowed = false
        now += 2_000
        assertEquals(WatchGate.NOT_ALLOWED, g.answer(Wire.Answer("a5", address, "no")).error)
        allowed = true
        answer = { json(409, """{"error":"no_question"}""") }
        assertEquals(WatchGate.NO_QUESTION, g.answer(Wire.Answer("a6", address, "no")).error)
    }

    @Test
    fun writesAreRefusedWhileTheOwnerHasNotAllowedThem() {
        allowed = false
        val g = gate()
        assertEquals(WatchGate.NOT_ALLOWED, g.key(Wire.Key("k1", address, "Enter")).error)
        assertEquals(WatchGate.NOT_ALLOWED, g.text(Wire.Text("t1", address, "y", "", false)).error)
        assertEquals(WatchGate.NOT_ALLOWED, g.transcribe("c1", Clip.wav(ByteArray(Clip.SAMPLE_RATE * 2))).error)
        assertTrue(seen.none { it.method == "POST" })
        // The tail still comes: the screen shows, it cannot answer.
        val t = g.read(Wire.Read("r1", address, ""))
        assertEquals("", t.error)
        assertEquals(listOf("$ make deploy", "\u001b[33mDeploy to prod? (y/N)\u001b[0m "), t.lines)
        assertTrue(t.writable)
    }

    @Test
    fun theRateLimitHoldsAtOneASecondAndTenAMinute() {
        val g = gate()
        assertTrue(g.key(Wire.Key("k0", address, "Enter")).ok)
        assertEquals(WatchGate.REFUSED, g.key(Wire.Key("k0b", address, "Enter")).error)
        for (i in 1 until WatchGate.PER_MINUTE) {
            now += 1_000
            assertTrue("write $i", g.key(Wire.Key("k$i", address, "Enter")).ok)
        }
        now += 1_000
        assertEquals(WatchGate.REFUSED, g.key(Wire.Key("k-over", address, "Enter")).error)
        assertEquals(WatchGate.PER_MINUTE, bodies().size)
        now += 60_000
        assertTrue(g.key(Wire.Key("k-later", address, "Enter")).ok)
    }

    @Test
    fun aRepeatedIdWritesOnceAndAnswersTheSame() {
        val g = gate()
        val first = g.key(Wire.Key("k1", address, "Enter"))
        now += 5_000
        assertEquals(first, g.key(Wire.Key("k1", address, "Enter")))
        assertEquals(1, bodies().size)
    }

    @Test
    fun theTailIsPlainAndUnchangedMeansNoLines() {
        val g = gate()
        val t = g.read(Wire.Read("r1", address, ""))
        assertEquals("\"a1\"", t.etag)
        assertEquals(listOf("$ make deploy", "\u001b[33mDeploy to prod? (y/N)\u001b[0m "), t.lines)
        assertEquals("bash", t.command)
        assertTrue(t.writable)
        assertTrue(t.transcriber)
        val same = g.read(Wire.Read("r2", address, "\"a1\""))
        assertNull(same.lines)
        assertEquals("\"a1\"", same.etag)
        // The transcriber was asked once.
        assertEquals(1, seen.count { it.path == "/v1/transcribe" })
        val ro = g.read(Wire.Read("r3", "alice-laptop/work/0.2", ""))
        assertFalse(ro.writable)
        assertFalse(ro.transcriber)
    }

    @Test
    fun aClipIsSizeCheckedBeforeTheHubAndItsTextTypedOnlyByItsId() {
        val g = gate()
        assertEquals(WatchGate.TOO_SHORT, g.transcribe("c-short", ByteArray(100)).error)
        assertEquals(WatchGate.REFUSED, g.transcribe("c-big", ByteArray(Wire.MAX_CLIP_BYTES + 1)).error)
        assertTrue(seen.none { it.method == "POST" })
        val h = g.transcribe("c1", Clip.wav(ByteArray(Clip.SAMPLE_RATE * 2)))
        assertEquals("yes deploy it", h.text)
        assertTrue(g.text(Wire.Text("t1", address, "", "c1", true)).ok)
        assertEquals(listOf("""{"text":"yes deploy it"}""", """{"key":"Enter"}"""), bodies())
        // Heard once, typed once.
        now += 2_000
        assertEquals(WatchGate.REFUSED, g.text(Wire.Text("t2", address, "", "c1", true)).error)
        assertEquals(2, bodies().size)
        val clip = seen.first { it.path == "/v1/transcribe" && it.method == "POST" }
        assertEquals("audio/wav", clip.header("Content-Type"))
    }

    @Test
    fun hubErrorsBecomeShortReasonsWithoutTheirText() {
        answer = { json(403, """{"error":"read_only","message":"secret-detail mxt_zzz"}""") }
        val g = gate()
        val d = g.key(Wire.Key("k1", address, "Enter"))
        assertEquals(WatchGate.READ_ONLY, d.error)
        assertFalse(String(Wire.done(d)).contains("secret"))
        answer = { json(429, """{"error":"rate_limited"}""") }
        now += 2_000
        assertEquals(WatchGate.RATE_LIMITED, g.key(Wire.Key("k2", address, "Enter")).error)
    }


    @Test
    fun theLaterMarkIsAWriteWithAnAnswersRules() {
        answer = { r -> if (r.path.endsWith("/later")) Response(204) else Response(404) }
        val g = gate()
        assertEquals(WatchGate.READ_ONLY, g.later(Wire.Later("l1", "alice-laptop/work/0.2", true)).error)
        assertEquals(WatchGate.REFUSED, g.later(Wire.Later("l2", "alice-laptop/work/9.9", true)).error)
        assertTrue(seen.isEmpty())
        assertTrue(g.later(Wire.Later("l3", address, true)).ok)
        assertEquals("/v1/panes/$address/later", seen.single().path)
        assertEquals("""{"later":true}""", String(seen.single().body))
        now += 2_000
        assertTrue(g.later(Wire.Later("l4", address, false)).ok)
        assertEquals("""{"later":false}""", String(seen.last().body))
        allowed = false
        now += 2_000
        assertEquals(WatchGate.NOT_ALLOWED, g.later(Wire.Later("l5", address, true)).error)
    }

    @Test
    fun aTextFromTheWatchAsksClaudeCodeForABriefAnswerWhereTheSettingAndTheHostSaySo() {
        val claude = "alice-laptop/work/0.3"
        val shell = address
        panes = listOf(pane(shell, "write"), pane(claude, "write").copy(command = "claude", title = "✳ fixing the build"))
        var setting = true
        var listed = true
        val asked = ArrayList<String>()
        val g = WatchGate({ Api(server.url, token, "test") }, { panes }, { allowed }, { now }, { p -> asked.add(p.address); setting && listed })
        fun inputs() = seen.filter { it.path.endsWith("/input") }.map { it.path to org.json.JSONObject(String(it.body)) }
        // The text carries the flag; the Enter after it is a key and carries nothing.
        assertTrue(g.text(Wire.Text("t-1", claude, "why did the build fail", "", true)).ok)
        val first = inputs()
        assertEquals(2, first.size)
        assertEquals("why did the build fail", first[0].second.getString("text"))
        assertEquals(true, first[0].second.getBoolean("brief"))
        assertEquals("Enter", first[1].second.getString("key"))
        assertFalse(first[1].second.has("brief"))
        // Nothing is added to the text.
        assertEquals(setOf("text", "brief"), first[0].second.keySet())
        // A pane that does not run Claude Code is never asked about, and gets no flag.
        seen.clear(); now += 2_000
        assertTrue(g.text(Wire.Text("t-2", shell, "ls", "", false)).ok)
        assertFalse(inputs().single().second.has("brief"))
        assertFalse(shell in asked)
        // The setting off, or a host that does not list brief: the text as it always went.
        seen.clear(); now += 2_000; setting = false
        assertTrue(g.text(Wire.Text("t-3", claude, "and now", "", false)).ok)
        assertFalse(inputs().single().second.has("brief"))
        seen.clear(); now += 2_000; setting = true; listed = false
        assertTrue(g.text(Wire.Text("t-4", claude, "and now", "", false)).ok)
        assertFalse(inputs().single().second.has("brief"))
        // A key from the reply menu never carries it.
        seen.clear(); now += 2_000; listed = true
        assertTrue(g.key(Wire.Key("k-1", claude, "Enter")).ok)
        assertFalse(inputs().single().second.has("brief"))
        // A heard clip is a text like any other.
        seen.clear(); now += 2_000
        assertEquals("yes deploy it", g.transcribe("clip-1", ByteArray(44 + Clip.SAMPLE_RATE)).text)
        now += 2_000
        assertTrue(g.text(Wire.Text("t-5", claude, "", "clip-1", false)).ok)
        assertEquals(true, inputs().single().second.getBoolean("brief"))
        // The gate without the word (the default) never sends it.
        seen.clear(); now += 2_000
        assertTrue(gate().text(Wire.Text("t-6", claude, "plain", "", false)).ok)
        assertFalse(inputs().single().second.has("brief"))
    }
}
