package app.muxway.android.protocol

/**
 * The status cards under the pane list (the core's `docs/ui-guideline.md` §1.3, *status cards*):
 * the panes the list shows, read by what the lens says of each. Waiting first, then working,
 * sleeping (the panes parked for later) and quiet: a pane with a harness that neither runs nor
 * asks, a turn that ended among them. A plain shell is in no card, and a status with no panes has
 * no card. Nothing is asked of the hub: the cards are a reading of the listing.
 */
object Cards {
    enum class Kind(val word: String, val glyph: String) { WAITING("waiting", "!"), WORKING("working", "⟳"), SLEEPING("sleeping", "☾"), QUIET("quiet", "·") }

    data class Card(val kind: Kind, val panes: List<Pane>)

    /** The card a pane is in, by its status, or none. */
    fun kindOf(p: Pane, status: Lens.Status): Kind? = when (status) {
        Lens.Status.LATER -> Kind.SLEEPING
        Lens.Status.WAITING -> Kind.WAITING
        Lens.Status.WORKING -> Kind.WORKING
        Lens.Status.DONE -> Kind.QUIET
        Lens.Status.QUIET -> if (Lens.agent(p) != null) Kind.QUIET else null
    }

    /** The cards in reading order: waiting longest first, as the inbox; parked longest first, as the minimised row; the others as listed. */
    fun of(panes: List<Pane>, status: (Pane) -> Lens.Status): List<Card> {
        val by = LinkedHashMap<Kind, MutableList<Pane>>()
        val seen = HashSet<String>()
        for (p in panes) {
            if (!seen.add(p.key)) continue
            val k = kindOf(p, status(p)) ?: continue
            by.getOrPut(k) { ArrayList() }.add(p)
        }
        return Kind.entries.mapNotNull { k ->
            val got = by[k] ?: return@mapNotNull null
            Card(k, when (k) {
                Kind.WAITING -> got.sortedWith(compareBy({ it.attention?.at ?: Long.MAX_VALUE }, { it.key }))
                Kind.SLEEPING -> got.sortedWith(compareBy({ it.laterAt }, { it.key }))
                else -> got
            })
        }
    }

    /** The even arrangement for [n] tiles: a column on a tall screen and a row on a wide one for two or three, a 2×2 grid for four. */
    fun even(n: Int, wide: Boolean): String = if (n >= 4) "grid" else if (wide) "row" else "column"

    /** What a card opens: its panes after [held] when the hold adds them, up to [max]; [left] is how many of the card's did not fit. */
    data class Opening(val keys: List<String>, val left: Int)

    fun opening(card: List<String>, held: List<String> = emptyList(), max: Int = AddMenu.MAX_TILES): Opening {
        val keys = (held + card).distinct().take(max)
        return Opening(keys, card.distinct().count { it !in keys })
    }
}
