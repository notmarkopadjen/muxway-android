package app.muxway.android.protocol

/**
 * How a tile is painted among the others (the core's `docs/ui-guideline.md` §1.2 and §1.5): its
 * directory's colour as a tint on the header's ground and a glow inside the screen's edges; a
 * working pane steps back to the lighter tints; a waiting one glows whole in the ink, in place of
 * the directory's glow. While any tile of the view waits, the others step back in three steps:
 * the focused tile not at all, a done tile's screen to eight tenths, every other tile's screen to
 * a half and its header to seven tenths, and every tile that does not wait takes the working
 * tints. Opacity only, so nothing moves; nothing is dimmed when nothing waits, nor with one tile.
 */
object TileLook {
    const val HEADER_TINT = 0.34f
    const val SCREEN_GLOW = 0.30f
    const val WORKING_HEADER_TINT = 0.12f
    const val WORKING_SCREEN_GLOW = 0.14f
    const val WAITING_SCREEN_GLOW = 0.38f

    /** [screen] and [header] are opacities; [headerTint] and [screenGlow] the directory colour's strength (the ink's for a waiting tile). */
    data class Look(val screen: Float, val header: Float, val headerTint: Float, val screenGlow: Float)

    fun of(statuses: List<Lens.Status?>, focused: Int): List<Look> {
        val several = statuses.size > 1
        val anyWaits = several && statuses.any { it == Lens.Status.WAITING }
        return statuses.mapIndexed { i, s ->
            val waiting = s == Lens.Status.WAITING
            val stepped = anyWaits && !waiting
            val tintsDown = s == Lens.Status.WORKING || stepped
            val headerTint = if (tintsDown) WORKING_HEADER_TINT else HEADER_TINT
            val glow = if (waiting) WAITING_SCREEN_GLOW else if (tintsDown) WORKING_SCREEN_GLOW else SCREEN_GLOW
            when {
                !stepped || i == focused -> Look(1f, 1f, headerTint, glow)
                s == Lens.Status.DONE -> Look(0.8f, 1f, headerTint, glow)
                else -> Look(0.5f, 0.7f, headerTint, glow)
            }
        }
    }

    /** How deep the screen's glow reaches: about a twentieth of the tile's shorter side, [minPx] at least. */
    fun glowDepth(widthPx: Float, heightPx: Float, minPx: Float): Float = maxOf(minPx, minOf(widthPx, heightPx) / 20f)
}
