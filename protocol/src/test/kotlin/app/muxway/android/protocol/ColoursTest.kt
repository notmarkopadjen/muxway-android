package app.muxway.android.protocol

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ColoursTest {
    /** The worked examples of the core's `docs/ui-guideline.md` §1.5, which every client's tests check. */
    @Test
    fun theWorkedExamplesFallWhereTheGuidelineSays() {
        val examples = listOf(
            Triple("/home/alice/src/muxway", 0x97146dcdL, "cyan"),
            Triple("/home/alice/src/muxway/web", 0xb9a82070L, "violet"),
            Triple("/home/alice/src/app", 0x6d61a597L, "green"),
            Triple("/home/alice", 0x9b3a5b7aL, "azure"),
            Triple("/", 0x2a0c975eL, "lime"),
            Triple("/srv/www", 0x3128c48fL, "tan"),
            Triple("/home/bob/notes", 0x6312890bL, "blue"),
        )
        for ((path, hash, name) in examples) {
            assertEquals(path, hash, Colours.hash(path))
            assertEquals(path, name, Colours.ofPath(path))
            assertEquals(path, name, Colours.of(path))
        }
    }

    @Test
    fun oneTrailingSlashIsRemovedAndNothingElseIsNormalised() {
        assertEquals(Colours.hash("/home/alice"), Colours.hash("/home/alice/"))
        assertEquals("/", Colours.normalise("/"))
        assertEquals("/home/alice/", Colours.normalise("/home/alice//"))
        // No case folding and no ~ expansion: another path, hashed as it stands.
        assertFalse(Colours.hash("/home/Alice") == Colours.hash("/home/alice"))
        // The bytes are UTF-8: a path outside ASCII is hashed by them, not by its characters.
        var h = 2166136261L
        for (b in "/home/alice/café".toByteArray(Charsets.UTF_8)) { h = h xor (b.toLong() and 0xff); h = (h * 16777619L) and 0xffffffffL }
        assertEquals(h, Colours.hash("/home/alice/café"))
        assertEquals(12, Colours.NAMES.size)
    }

    @Test
    fun aPinWinsNoneTakesTheColourAwayAndAPaneWithoutADirectoryHasNone() {
        val path = "/home/alice/src/app"
        assertEquals("mint", Colours.of(path, mapOf(path to "mint")))
        // The pin is on the exact path: with or without the slash the listing gave, never a prefix.
        assertEquals("mint", Colours.of("$path/", mapOf(path to "mint")))
        assertEquals("violet", Colours.of("/home/alice/src/muxway/web", mapOf("/home/alice/src/muxway" to "mint")))
        assertNull(Colours.of(path, mapOf(path to "none")))
        // A word that is no name of the table is no pin: the formula stands.
        assertEquals("green", Colours.of(path, mapOf(path to "crimson")))
        assertNull(Colours.of(null))
        assertNull(Colours.of(""))
    }

    @Test
    fun everyNameHasAHueForTheDarkThemesAndOneForPaper() {
        assertEquals(0x3ad6ff, Colours.rgb("cyan", paper = false))
        assertEquals(0x0b5f73, Colours.rgb("cyan", paper = true))
        assertEquals(0xffc247, Colours.rgb("gold", paper = false))
        assertEquals(0x6b4f1f, Colours.rgb("tan", paper = true))
        for (n in Colours.NAMES) { assertTrue(Colours.rgb(n, false) != null); assertTrue(Colours.rgb(n, true) != null) }
        assertNull(Colours.rgb("none", false))
        assertNull(Colours.rgb(null, false))
        assertNull(Colours.rgb("crimson", true))
    }

    @Test
    fun theMapKeepsOnlyWhatTheHubWouldAndNoMoreThanItHolds() {
        val m = Json.colours("""{"colours":{"/home/alice/src/app":"mint","/home/alice/tmp":"none","relative/path":"gold","/home/alice/../bob":"gold",
            "/home/alice/x":"crimson","/home/alice/n":7,"/home/al\u0007ice":"gold","/${"p".repeat(1100)}":"gold"},"rev":7}""")
        assertEquals(mapOf("/home/alice/src/app" to "mint", "/home/alice/tmp" to "none"), m.colours)
        assertEquals(7L, m.rev)
        assertEquals(ColourMap(), Json.colours("""{"colours":{},"rev":0}"""))
        assertEquals(ColourMap(), Json.colours("""{"rev":-4}"""))
        val many = (1..300).joinToString(",") { """"/home/alice/d$it":"gold"""" }
        assertEquals(Colours.MAX_ENTRIES, Json.colours("""{"colours":{$many},"rev":1}""").colours.size)
        assertTrue(Colours.validPath("/"))
        assertFalse(Colours.validPath(""))
        assertFalse(Colours.validPath("/a/../b"))
        assertTrue(Colours.validPath("/a/..b"))
    }
}
