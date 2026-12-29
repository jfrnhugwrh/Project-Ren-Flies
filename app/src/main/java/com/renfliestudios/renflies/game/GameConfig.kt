package com.renfliestudios.renflies.game

/**
 * Central tuning constants for the game.
 *
 * The game simulates in a fixed virtual coordinate system (720 x 1280) so the
 * gameplay is identical on every device. The renderer scales this world onto
 * the actual screen.
 */
data class GameConfig(
    // Virtual world
    val worldWidth: Float = 720f,
    val worldHeight: Float = 1280f,
    val groundHeight: Float = 100f,

    // Player
    val playerX: Float = 180f,
    val playerRadius: Float = 26f,
    val gravity: Float = 1900f,
    val flapImpulse: Float = -620f,
    val maxFallSpeed: Float = 1000f,
    val ceilingBounceSpeed: Float = 120f,

    // Obstacles
    val obstacleWidth: Float = 96f,
    val obstacleBaseSpeed: Float = 260f,
    val obstacleMaxSpeed: Float = 480f,
    val obstacleSpeedPerPoint: Float = 2f,
    val baseGapSize: Float = 430f,
    val minGapSize: Float = 330f,
    val gapShrinkPerPoint: Float = 1f,
    val obstacleSpacing: Float = 380f,

    // Powerups (reworked & balanced)
    val powerupRadius: Float = 30f,
    val powerupMinInterval: Float = 8.5f,
    val powerupMaxInterval: Float = 13.5f,
    val speedBoostDuration: Float = 5.0f,
    val speedBoostMultiplier: Float = 1.55f,
    val speedBoostGravityScale: Float = 0.80f,
    val speedBoostFireCooldownScale: Float = 0.55f,
    val berserkDuration: Float = 6.0f,
    val berserkFieldRadius: Float = 235f,
    val berserkPullSpeed: Float = 560f,
    val berserkBossDamage: Int = 2,
    val berserkAbsorbScoreEvery: Int = 3,

    // Shield stacking (rebalanced heavy armor)
    val shieldMaxStacks: Int = 5,
    /** Incremental gravity multiplier added per active shield stack (max +30%). */
    val shieldWeightModifier: Float = 0.06f,
    /** Bonus score awarded when picking up a shield at full stacks. */
    val shieldOvercapScoreBonus: Int = 5,

    // Speed-up safe expiry
    val speedFlashDuration: Float = 0.28f,

    // Berserker environment shifting
    val berserkShiftRate: Float = 160f,
    val berserkShiftDeadZone: Float = 60f,

    // Boss
    val bossIntroDuration: Float = 2.5f,
    val bossClearDuration: Float = 2f,
    val bossRadius: Float = 62f,
    val bossHomeX: Float = 560f,
    val bossEnterSpeed: Float = 320f,
    val bossBobAmplitude: Float = 90f,
    val bossBobSpeed: Float = 1.6f,
    val bossBaseHp: Int = 10,
    val bossHpPerMilestone: Int = 3,
    val bossShieldDuration: Float = 4.5f,
    val bossEncounterLimit: Float = 25f,
    val bossPatternDuration: Float = 3.5f,
    val bossScoreBonus: Int = 25,
    val playerBulletSpeed: Float = 840f,
    val playerBulletCooldown: Float = 0.15f,
    val playerBulletRadius: Float = 10f,

    // Post-hit grace period after a shield absorbs a hit.
    val invulnerabilityDuration: Float = 1.0f,

    // Respawn grace period after losing a life (or Easy infinite respawn).
    val respawnInvulnDuration: Float = 1.6f,

    // Practice Mode feel
    val practiceStaggerDuration: Float = 0.45f,
    val practiceInvulnDuration: Float = 1.35f,
    val jelloBounceSpeed: Float = -720f,
    val jelloCeilingBounceSpeed: Float = 220f,
    val jelloDuration: Float = 0.45f,
    val practicePowerupRepeatInterval: Float = 2.8f,

    // Extra life pickup (Medium and above, capped at difficulty max)
    val extraLifeRadius: Float = 26f,
    val extraLifeMinInterval: Float = 16.0f,
    val extraLifeMaxInterval: Float = 24.0f,
    val extraLifeOvercapScoreBonus: Int = 5,

    // Delta-time clamp so a stalled frame never teleports entities.
    val maxDeltaTime: Float = 0.05f
) {
    val groundY: Float get() = worldHeight - groundHeight

    fun obstacleSpeedFor(score: Int): Float =
        (obstacleBaseSpeed + score * obstacleSpeedPerPoint).coerceAtMost(obstacleMaxSpeed)

    fun gapSizeFor(score: Int): Float =
        (baseGapSize - score * gapShrinkPerPoint).coerceAtLeast(minGapSize)
}
