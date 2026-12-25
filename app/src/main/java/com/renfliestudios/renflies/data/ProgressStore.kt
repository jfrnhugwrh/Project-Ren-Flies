package com.renfliestudios.renflies.data

import android.content.Context

/**
 * Local persistence for player progression. The interface is pure Kotlin so
 * tests can use [InMemoryProgressStore]; the app wires the SharedPreferences
 * implementation in [SharedPreferencesProgressStore].
 */
interface ProgressStore {
    var bestScore: Int
    var totalXp: Int
    var gamesPlayed: Int
    var totalObstaclesPassed: Int
    var bossesDefeated: Int
    var soundEnabled: Boolean

    // Single-use consumable inventory (granted by battle pass rewards).
    var ownedShields: Int
    var ownedSpeedBoosts: Int
    var ownedBerserkers: Int

    // Wearable Battle Pass cosmetics.
    var equippedSkinId: String
    var equippedEmoteId: String

    fun load()
    fun save()
}

/** Simple in-memory store used by unit tests (and as a safe fallback). */
class InMemoryProgressStore : ProgressStore {
    override var bestScore: Int = 0
    override var totalXp: Int = 0
    override var gamesPlayed: Int = 0
    override var totalObstaclesPassed: Int = 0
    override var bossesDefeated: Int = 0
    override var soundEnabled: Boolean = true
    override var ownedShields: Int = 0
    override var ownedSpeedBoosts: Int = 0
    override var ownedBerserkers: Int = 0
    override var equippedSkinId: String = Cosmetics.DEFAULT_SKIN_ID
    override var equippedEmoteId: String = Cosmetics.NO_EMOTE_ID

    override fun load() = Unit
    override fun save() = Unit
}

/** Persists progression locally with SharedPreferences. No account needed. */
class SharedPreferencesProgressStore(context: Context) : ProgressStore {

    private val prefs = context.getSharedPreferences("renflies_progress", Context.MODE_PRIVATE)

    override var bestScore: Int = 0
    override var totalXp: Int = 0
    override var gamesPlayed: Int = 0
    override var totalObstaclesPassed: Int = 0
    override var bossesDefeated: Int = 0
    override var soundEnabled: Boolean = true
    override var ownedShields: Int = 0
    override var ownedSpeedBoosts: Int = 0
    override var ownedBerserkers: Int = 0
    override var equippedSkinId: String = Cosmetics.DEFAULT_SKIN_ID
    override var equippedEmoteId: String = Cosmetics.NO_EMOTE_ID

    override fun load() {
        bestScore = prefs.getInt(KEY_BEST_SCORE, 0)
        totalXp = prefs.getInt(KEY_TOTAL_XP, 0)
        gamesPlayed = prefs.getInt(KEY_GAMES_PLAYED, 0)
        totalObstaclesPassed = prefs.getInt(KEY_OBSTACLES, 0)
        bossesDefeated = prefs.getInt(KEY_BOSSES, 0)
        soundEnabled = prefs.getBoolean(KEY_SOUND, true)
        ownedShields = prefs.getInt(KEY_OWNED_SHIELDS, 0)
        ownedSpeedBoosts = prefs.getInt(KEY_OWNED_SPEEDS, 0)
        ownedBerserkers = prefs.getInt(KEY_OWNED_BERSERKERS, 0)
        equippedSkinId = prefs.getString(KEY_EQUIPPED_SKIN, Cosmetics.DEFAULT_SKIN_ID)
            ?: Cosmetics.DEFAULT_SKIN_ID
        equippedEmoteId = prefs.getString(KEY_EQUIPPED_EMOTE, Cosmetics.NO_EMOTE_ID)
            ?: Cosmetics.NO_EMOTE_ID
    }

    override fun save() {
        prefs.edit()
            .putInt(KEY_BEST_SCORE, bestScore)
            .putInt(KEY_TOTAL_XP, totalXp)
            .putInt(KEY_GAMES_PLAYED, gamesPlayed)
            .putInt(KEY_OBSTACLES, totalObstaclesPassed)
            .putInt(KEY_BOSSES, bossesDefeated)
            .putBoolean(KEY_SOUND, soundEnabled)
            .putInt(KEY_OWNED_SHIELDS, ownedShields)
            .putInt(KEY_OWNED_SPEEDS, ownedSpeedBoosts)
            .putInt(KEY_OWNED_BERSERKERS, ownedBerserkers)
            .putString(KEY_EQUIPPED_SKIN, equippedSkinId)
            .putString(KEY_EQUIPPED_EMOTE, equippedEmoteId)
            .apply()
    }

    private companion object {
        const val KEY_BEST_SCORE = "best_score"
        const val KEY_TOTAL_XP = "total_xp"
        const val KEY_GAMES_PLAYED = "games_played"
        const val KEY_OBSTACLES = "obstacles_passed"
        const val KEY_BOSSES = "bosses_defeated"
        const val KEY_SOUND = "sound_enabled"
        const val KEY_OWNED_SHIELDS = "owned_shields"
        const val KEY_OWNED_SPEEDS = "owned_speed_boosts"
        const val KEY_OWNED_BERSERKERS = "owned_berserkers"
        const val KEY_EQUIPPED_SKIN = "equipped_skin_id"
        const val KEY_EQUIPPED_EMOTE = "equipped_emote_id"
    }
}

/**
 * Applies a finished run to the store: best score, XP, lifetime stats, plus
 * single-use consumables granted by any newly reached battle pass levels.
 * Pure logic lives here so it can be tested without Android.
 */
object ProgressUpdater {
    fun applyRunResult(store: ProgressStore, result: com.renfliestudios.renflies.game.RunResult) {
        val levelBefore = BattlePass.levelForXp(store.totalXp)
        if (result.newBest) store.bestScore = result.bestScore
        store.totalXp += result.xpEarned
        store.gamesPlayed += 1
        store.totalObstaclesPassed += result.obstaclesPassed
        store.bossesDefeated += result.bossesDefeated
        grantLevelRewards(store, levelBefore, BattlePass.levelForXp(store.totalXp))
        store.save()
    }

    /**
     * Grants single-use consumable rewards for every battle pass level passed
     * between [levelBefore] (exclusive) and [levelAfter] (inclusive).
     */
    fun grantLevelRewards(store: ProgressStore, levelBefore: Int, levelAfter: Int) {
        for (level in (levelBefore + 1)..levelAfter) {
            val info = BattlePass.LEVELS.getOrNull(level - 1) ?: continue
            when (info.reward.consumable) {
                com.renfliestudios.renflies.game.PowerUpType.SHIELD -> store.ownedShields += 1
                com.renfliestudios.renflies.game.PowerUpType.SPEED_BOOST -> store.ownedSpeedBoosts += 1
                com.renfliestudios.renflies.game.PowerUpType.BERSERKER -> store.ownedBerserkers += 1
                null -> Unit
            }
        }
    }

    /** Equips a bird skin if unlocked at the player's current Battle Pass level. */
    fun equipSkin(store: ProgressStore, skinId: String): Boolean {
        val level = BattlePass.levelForXp(store.totalXp)
        val skin = Cosmetics.SKINS.firstOrNull { it.id == skinId } ?: return false
        if (level < skin.unlockLevel) return false
        store.equippedSkinId = skin.id
        store.save()
        return true
    }

    /** Equips (or clears when blank) an emote if unlocked at the current Battle Pass level. */
    fun equipEmote(store: ProgressStore, emoteId: String): Boolean {
        if (emoteId.isBlank()) {
            store.equippedEmoteId = Cosmetics.NO_EMOTE_ID
            store.save()
            return true
        }
        val level = BattlePass.levelForXp(store.totalXp)
        val emote = Cosmetics.EMOTES.firstOrNull { it.id == emoteId } ?: return false
        if (level < emote.unlockLevel) return false
        store.equippedEmoteId = emote.id
        store.save()
        return true
    }

    /**
     * Resets the mock Battle Pass back to Level 1 (0 XP), clearing pass-granted
     * consumables and re-locking cosmetics back to Classic. Best score, sound
     * preference, and lifetime run stats are preserved.
     */
    fun resetBattlePass(store: ProgressStore) {
        store.totalXp = 0
        store.ownedShields = 0
        store.ownedSpeedBoosts = 0
        store.ownedBerserkers = 0
        store.equippedSkinId = Cosmetics.DEFAULT_SKIN_ID
        store.equippedEmoteId = Cosmetics.NO_EMOTE_ID
        store.save()
    }
}
