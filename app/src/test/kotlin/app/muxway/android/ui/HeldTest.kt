package app.muxway.android.ui

import app.muxway.android.protocol.SizedBy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HeldTest {
    private val me = "Pixel 9"
    private val mine = SizedBy("phone", me, 1L, mine = true)

    @Test
    fun theHostTookThisPhonesSizeNobodyHoldsAnything() {
        assertEquals(Held.NONE, Held.of(heldSize = false, sized = mine, label = me))
        assertEquals(Held.NONE, Held.of(heldSize = false, sized = null, label = me))
    }

    @Test
    fun aDriftNobodyIsNamedForIsTheHosts() {
        assertEquals(Held.HOST, Held.of(heldSize = true, sized = null, label = me))
        assertEquals("held", Held.words(Held.HOST))
    }

    @Test
    fun thisVeryClientHoldingItIsTheHostsToo() {
        assertEquals(Held.HOST, Held.of(heldSize = true, sized = mine, label = me))
    }

    @Test
    fun anotherTokenOrThisTokenFromAnotherDeviceIsAnother() {
        val web = SizedBy("web", "Chrome", 1L, mine = false)
        assertEquals(Held.OTHER("web", "Chrome"), Held.of(heldSize = true, sized = web, label = me))
        assertEquals("held by web · Chrome", Held.words(Held.OTHER("web", "Chrome")))
        val fold = SizedBy("phone", "SM-F956B", 1L, mine = true)
        assertEquals(Held.OTHER("phone", "SM-F956B"), Held.of(heldSize = true, sized = fold, label = me))
        assertEquals("held by phone", Held.words(Held.OTHER("phone", "")))
    }

    @Test
    fun aTouchRefitsOnlyAgainstAnotherTwoSecondsApart() {
        val other = Held.OTHER("web", "Chrome")
        assertTrue(Refit.wanted(other, 0L, Refit.GAP_MS))
        assertFalse(Refit.wanted(other, 1_000L, 1_000L + Refit.GAP_MS - 1))
        assertFalse(Refit.wanted(Held.HOST, 0L, 100_000L))
        assertFalse(Refit.wanted(Held.NONE, 0L, 100_000L))
    }

    @Test
    fun heldIsTheHostsWordAndWithoutItTheSizesAreCompared() {
        val share = app.muxway.android.protocol.WindowLayout.Size(60, 20)
        // The host said so: held, whatever the sizes say.
        assertTrue(TileFit.heldSize(shared = false, said = true, windowFit = false, expected = null, width = 80, height = 24, fitKey = "80x24"))
        assertTrue(TileFit.heldSize(shared = false, said = true, windowFit = true, expected = share, width = 60, height = 20, fitKey = ""))
        // No word (the size was given, or an older agent): the size that came back decides, as before.
        assertFalse(TileFit.heldSize(shared = false, said = false, windowFit = false, expected = null, width = 80, height = 24, fitKey = "80x24"))
        assertTrue(TileFit.heldSize(shared = false, said = false, windowFit = false, expected = null, width = 59, height = 24, fitKey = "80x24 window zoom"))
        assertFalse(TileFit.heldSize(shared = false, said = false, windowFit = false, expected = null, width = 59, height = 24, fitKey = ""))
        assertFalse(TileFit.heldSize(shared = false, said = false, windowFit = true, expected = share, width = 60, height = 20, fitKey = ""))
        assertTrue(TileFit.heldSize(shared = false, said = false, windowFit = true, expected = share, width = 60, height = 19, fitKey = ""))
        assertFalse(TileFit.heldSize(shared = false, said = false, windowFit = true, expected = null, width = 60, height = 19, fitKey = ""))
        // A tile another tile of the window carries the fit for is held either way.
        assertTrue(TileFit.heldSize(shared = true, said = false, windowFit = false, expected = null, width = 80, height = 24, fitKey = "80x24"))
    }
}
