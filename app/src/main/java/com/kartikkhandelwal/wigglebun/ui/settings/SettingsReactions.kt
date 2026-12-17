package com.kartikkhandelwal.wigglebun.ui.settings

import com.kartikkhandelwal.wigglebun.ui.setup.SetupCard

/**
 * The setup steps that just turned on (D2): on in [now], not in [seen], and opened from this
 * Settings screen ([armed]), so a step turned on elsewhere (Home's card) and found on coming back
 * to the tab never cheers. Bun hops and their "On" chip pops, once.
 */
internal fun newlyOn(seen: Set<SetupCard>, now: Set<SetupCard>, armed: Set<SetupCard>): Set<SetupCard> =
    (now - seen).intersect(armed)

/** Each setup step's chip-pop count (by [SetupCard] ordinal), one higher for every step in [cards]. */
internal fun bumpChipPops(pops: List<Int>, cards: Set<SetupCard>): List<Int> =
    SetupCard.entries.map { card -> pops.getOrElse(card.ordinal) { 0 } + if (card in cards) 1 else 0 }

/**
 * The interval sheet's pet stretches when the choice moves from [initial] (the saved interval) or
 * longer to something shorter: more breaks reads as more time together. Moving within the shorter
 * range, or to a longer interval, gets no reaction, so a longer one never feels like a telling-off.
 */
internal fun pickedShorter(initial: Int, before: Int, after: Int): Boolean = after < initial && before >= initial
