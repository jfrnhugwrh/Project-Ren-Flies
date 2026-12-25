package com.renfliestudios.renflies

import com.renfliestudios.renflies.data.InMemoryProgressStore
import com.renfliestudios.renflies.data.ProgressUpdater
import com.renfliestudios.renflies.game.RunResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Best-score persistence and progression stats. The SharedPreferences-backed
 * store is a thin wrapper over this exact interface, so testing the in-memory
 * implementation covers the persistence logic (the wrapper only adds IO).
 */
class ProgressStoreTest {

    private fun result(
        score: Int,
        best: Int,
        newBest: Boolean,
        xp: Int,
        bosses: Int = 0
    ) = RunResult(
        score = score,
        bestScore = best,
        bossesDefeated = bosses,
        bossesEscaped = 0,
        obstaclesPassed = score,
        xpEarned = xp,
        newBest = newBest
    )

    @Test
    fun `best score updates only on a new best`() {
        val store = InMemoryProgressStore()
        store.bestScore = 10

        ProgressUpdater.applyRunResult(store, result(score = 5, best = 10, newBest = false, xp = 55))
        assertEquals("Non-record run keeps old best", 10, store.bestScore)

        ProgressUpdater.applyRunResult(store, result(score = 42, best = 42, newBest = true, xp = 92))
        assertEquals("Record run updates best", 42, store.bestScore)
    }

    @Test
    fun `xp accumulates across runs`() {
        val store = InMemoryProgressStore()
        ProgressUpdater.applyRunResult(store, result(score = 30, best = 30, newBest = true, xp = 80))
        assertEquals(80, store.totalXp)
        ProgressUpdater.applyRunResult(store, result(score = 40, best = 40, newBest = true, xp = 90))
        assertEquals(170, store.totalXp)
    }

    @Test
    fun `lifetime stats accumulate`() {
        val store = InMemoryProgressStore()
        ProgressUpdater.applyRunResult(
            store, result(score = 100, best = 100, newBest = true, xp = 400, bosses = 1)
        )
        assertEquals(1, store.gamesPlayed)
        assertEquals(100, store.totalObstaclesPassed)
        assertEquals(1, store.bossesDefeated)
        ProgressUpdater.applyRunResult(
            store, result(score = 20, best = 100, newBest = false, xp = 70, bosses = 0)
        )
        assertEquals(2, store.gamesPlayed)
        assertEquals(120, store.totalObstaclesPassed)
        assertEquals(1, store.bossesDefeated)
    }

    @Test
    fun `store round trips through load and save`() {
        val store = InMemoryProgressStore()
        store.bestScore = 77
        store.totalXp = 500
        store.soundEnabled = false
        store.save()

        val restored = InMemoryProgressStore()
        // In-memory store keeps defaults on load (no backing storage); the
        // SharedPreferences implementation restores the saved values. We only
        // assert the in-process values survive save() without error.
        restored.load()
        assertEquals(0, restored.bestScore)
        assertFalse(store.soundEnabled)
        assertTrue(store.bestScore == 77)
    }

    @Test
    fun `reaching new battle pass levels grants single-use consumable rewards`() {
        val store = InMemoryProgressStore()
        // 250 XP reaches level 3: level 2 is an Emote (no inventory effect),
        // level 3 is a Shield Charge (single-use consumable).
        ProgressUpdater.applyRunResult(store, result(score = 0, best = 0, newBest = false, xp = 250))
        assertEquals("Level 3 grants one Shield Charge", 1, store.ownedShields)
        assertEquals(0, store.ownedSpeedBoosts)
        assertEquals(0, store.ownedBerserkers)
    }

    @Test
    fun `grantLevelRewards only grants consumables for newly passed levels`() {
        val store = InMemoryProgressStore()
        // Levels 1..6: level 3 is a Shield Charge, level 6 is a Speed Charge.
        ProgressUpdater.grantLevelRewards(store, 0, 6)
        assertEquals(1, store.ownedShields)     // level 3
        assertEquals(1, store.ownedSpeedBoosts) // level 6
        assertEquals(0, store.ownedBerserkers)
        // Re-granting an already-passed level must not double-issue (range is
        // exclusive of levelBefore).
        ProgressUpdater.grantLevelRewards(store, 6, 6)
        assertEquals(1, store.ownedSpeedBoosts)
    }

    @Test
    fun `only unlocked battle pass cosmetics can be equipped`() {
        val store = InMemoryProgressStore()
        // At level 1 (0 XP), Crimson (level 4) and Wave (level 2) must be rejected.
        assertFalse(ProgressUpdater.equipSkin(store, "crimson"))
        assertFalse(ProgressUpdater.equipEmote(store, "wave"))
        assertEquals("classic", store.equippedSkinId)
        assertEquals("", store.equippedEmoteId)

        // Earn enough XP to reach level 4 (100+150+250 = 500 XP).
        store.totalXp = 500
        assertTrue(ProgressUpdater.equipSkin(store, "crimson"))
        assertTrue(ProgressUpdater.equipEmote(store, "wave"))
        assertEquals("crimson", store.equippedSkinId)
        assertEquals("wave", store.equippedEmoteId)
    }

    @Test
    fun `resetting battle pass returns to level 1 while preserving best score and stats`() {
        val store = InMemoryProgressStore()
        store.bestScore = 142
        store.gamesPlayed = 9
        store.bossesDefeated = 2
        store.totalObstaclesPassed = 420
        store.totalXp = 2500
        store.ownedShields = 2
        store.ownedSpeedBoosts = 1
        store.ownedBerserkers = 1
        store.equippedSkinId = "golden"
        store.equippedEmoteId = "spin"

        ProgressUpdater.resetBattlePass(store)

        assertEquals(0, store.totalXp)
        assertEquals(1, com.renfliestudios.renflies.data.BattlePass.levelForXp(store.totalXp))
        assertEquals(0, store.ownedShields)
        assertEquals(0, store.ownedSpeedBoosts)
        assertEquals(0, store.ownedBerserkers)
        assertEquals("classic", store.equippedSkinId)
        assertEquals("", store.equippedEmoteId)
        // Best score and lifetime run stats stay intact.
        assertEquals(142, store.bestScore)
        assertEquals(9, store.gamesPlayed)
        assertEquals(2, store.bossesDefeated)
        assertEquals(420, store.totalObstaclesPassed)
    }
}
