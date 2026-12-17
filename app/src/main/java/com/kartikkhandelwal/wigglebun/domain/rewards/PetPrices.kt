package com.kartikkhandelwal.wigglebun.domain.rewards

import com.kartikkhandelwal.wigglebun.domain.model.PetId

/**
 * Adoption prices in sparks (CLAUDE.md §5.4) and their ledger keys. Approved prices: a normal
 * user (4 break types a day, streak kept) adopts Pip on work day 3, Toast on day 7 (with the 7-day
 * streak bonus) and Nimbus on day 15 (EconomyTest). Ember is never sold: a 14-day streak brings it.
 */
object PetPrices {
    /** The adoption price in sparks, or null for a pet that comes with a streak and is never sold ([STREAK_PETS]). */
    fun of(pet: PetId): Int? = when (pet) {
        PetId.BUN -> 0
        PetId.PIP -> 75
        PetId.TOAST -> 150
        PetId.NIMBUS -> 300
        PetId.CHAI -> 450
        PetId.EMBER -> null
        PetId.SPRIG -> 600
        PetId.COMET -> 800
    }

    /** One unlock row per pet: the UNIQUE ledger key means a pet can never be paid for twice. */
    fun unlockKey(pet: PetId): String = "$UNLOCK_PREFIX${pet.key}"

    /** The pet an unlock key paid for, or null for any other ledger key. */
    fun petForUnlockKey(key: String): PetId? =
        if (key.startsWith(UNLOCK_PREFIX)) PetId.fromKey(key.removePrefix(UNLOCK_PREFIX)) else null

    /**
     * Pets that come with a streak instead of sparks (C2), by the streak length that brings them.
     * Each length is a lifetime milestone ([RewardRules.MILESTONES]), whose ledger row
     * (`milestone:<days>`) is written once and never removed: the pet stays once it has come, even
     * after the streak is lost.
     */
    val STREAK_PETS: Map<PetId, Int> = mapOf(PetId.EMBER to 14)

    /** The streak length that brings [pet], or null for a pet adopted with sparks. */
    fun streakDays(pet: PetId): Int? = STREAK_PETS[pet]

    /**
     * Owned pets: the starter pet, every sparks pet with an unlock row, and every streak pet whose
     * milestone is in [milestoneKeys].
     */
    fun ownedPets(unlockKeys: Collection<String>, milestoneKeys: Collection<String> = emptyList()): Set<PetId> =
        setOf(PetId.Starter) +
            unlockKeys.mapNotNull(::petForUnlockKey).filter { of(it) != null } +
            STREAK_PETS.filterValues { RewardRules.milestoneKey(it) in milestoneKeys }.keys

    const val UNLOCK_PREFIX = "unlock:"
}
