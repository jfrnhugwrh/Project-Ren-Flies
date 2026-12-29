package com.renfliestudios.renflies.game

import com.renfliestudios.renflies.game.audio.AudioFeedback
import com.renfliestudios.renflies.data.BattlePass
import kotlin.random.Random

/**
 * The pure-Kotlin game engine. Owns all gameplay state and advances it with
 * delta-time updates. Contains no Android dependencies so it can be unit
 * tested directly (see app/src/test).
 *
 * The world is simulated in a fixed virtual coordinate system defined by
 * [GameConfig]; the renderer maps it onto the real screen.
 */
class GameEngine(
    val config: GameConfig = GameConfig(),
    initialBestScore: Int = 0,
    private val random: Random = Random(System.nanoTime()),
    val audio: AudioFeedback = AudioFeedback.NoOp,
    private val onRunEnded: ((RunResult) -> Unit)? = null
) {
    // ---- Core state -------------------------------------------------------
    var phase: GamePhase = GamePhase.MENU
        private set
    var score: Int = 0
        private set
    var bestScore: Int = initialBestScore
        private set
    var obstaclesPassed: Int = 0
        private set
    var bossesDefeated: Int = 0
        private set
    var bossesEscaped: Int = 0
        private set
    var lastRunResult: RunResult? = null
        private set

    val player = Player(config)
    val obstacles = ArrayList<Obstacle>()
    val bossBullets = ArrayList<Bullet>()
    val playerBullets = ArrayList<Bullet>()
    val powerups = ArrayList<PowerUp>()
    val extraLives = ArrayList<ExtraLifePickup>()

    var boss: Boss? = null
        private set

    // ---- Mode & life counter state ----------------------------------------
    var isPracticeMode: Boolean = false
        private set
    var lives: Int = Difficulty.MEDIUM.startingLives
        private set
    var maxLives: Int = Difficulty.MEDIUM.maxLives
        private set
    val hasInfiniteLives: Boolean get() = isPracticeMode || maxLives < 0

    // ---- Powerup state ----------------------------------------------------
    var activePowerup: PowerUpType? = null
        private set
    var speedBoostTimer: Float = 0f
        private set
    var berserkTimer: Float = 0f
        private set

    // ---- Internal timers --------------------------------------------------
    private var phaseTimer = 0f
    private var obstacleTimer = 0f
    private var powerupTimer = 0f
    private var extraLifeTimer = 0f
    private var bulletCooldown = 0f
    private var nextMilestone = 100
    private var bossClearWasDefeat = false
    private var lastSpawnedPowerUp: PowerUpType? = null
    private var sameSpawnStreak = 0
    private var safeCalloutCooldown = 0f
    private var jelloCalloutCooldown = 0f

    // ---- Practice Mode power-up test toggles ------------------------------
    private val practicePowerupToggles = HashSet<PowerUpType>()
    private val practiceSpawnTimers = HashMap<PowerUpType, Float>()

    // ---- Loadout & effect state --------------------------------------------
    /** Single-use charges granted from the pre-game loadout. Reset each run. */
    private val storedPowerups = HashMap<PowerUpType, Int>()

    /** Counts down while the Speed Boost safe-expiry white flash is visible. */
    var speedFlashTimer: Float = 0f
        private set
    val isSpeedFlashing: Boolean get() = speedFlashTimer > 0f

    /** Counts down while the equipped Battle Pass comic emote bubble is visible. */
    var emoteTimer: Float = 0f
        private set
    val isEmoteVisible: Boolean get() = emoteTimer > 0f

    /** Projectiles vaporized by the Berserker field this run. */
    var projectilesAbsorbed: Int = 0
        private set

    /**
     * Framework hook for Milestone 3 boss systems: invoked whenever an incoming
     * projectile entity is absorbed (e.g. by the Berserker field).
     */
    var onProjectileAbsorbed: ((x: Float, y: Float) -> Unit)? = null

    /** Optional UI hook for comic action callouts and particles. */
    var onComicEvent: ((kind: ComicEventKind, x: Float, y: Float, label: String) -> Unit)? = null

    /** Triggers a brief comic emote pop-up bubble over the bird. */
    fun triggerEmote(duration: Float = 1.6f) {
        if (phase == GamePhase.MENU || phase == GamePhase.GAME_OVER) return
        emoteTimer = duration
    }

    // ---- Procedural obstacle generation state -------------------------------
    private var lastGapCenter: Float = 640f
    private var patternFlip: Boolean = false

    /** The active global difficulty (switchable from the menu at any time). */
    private val difficulty: Difficulty get() = DifficultyManager.current

    val isSpeedBoostActive: Boolean get() = speedBoostTimer > 0f
    val isBerserkActive: Boolean get() = berserkTimer > 0f
    val nextBossMilestone: Int get() = nextMilestone

    /** Message shown during BOSS_CLEAR, e.g. "BOSS CLEARED! +25". */
    var bossClearMessage: String = ""
        private set

    enum class ComicEventKind {
        FLAP, SCORE, POWERUP, SHIELD_BREAK, BERSERK_ABSORB, BOSS_HIT, BOSS_SHIELD_BREAK, BOSS_CLEAR, SPEED_CLEAR,
        STAGGER, BOING, RESPAWN, EXTRA_LIFE, SAFE
    }

    private enum class HitOutcome {
        KEEP_OBSTACLE,
        REMOVE_OBSTACLE,
        RESPAWNED_OR_ENDED
    }

    // ---- Lifecycle --------------------------------------------------------

    /** Starts a fresh run from the menu or after game over. */
    fun startRun(loadout: Map<PowerUpType, Int> = emptyMap(), practiceMode: Boolean = false) {
        isPracticeMode = practiceMode
        lives = if (practiceMode) Difficulty.INFINITE_LIVES else difficulty.startingLives
        maxLives = if (practiceMode) Difficulty.INFINITE_LIVES else difficulty.maxLives
        score = 0
        obstaclesPassed = 0
        bossesDefeated = 0
        bossesEscaped = 0
        obstacles.clear()
        bossBullets.clear()
        playerBullets.clear()
        powerups.clear()
        extraLives.clear()
        practicePowerupToggles.clear()
        practiceSpawnTimers.clear()
        boss = null
        activePowerup = null
        speedBoostTimer = 0f
        berserkTimer = 0f
        speedFlashTimer = 0f
        emoteTimer = 0f
        projectilesAbsorbed = 0
        phaseTimer = 0f
        obstacleTimer = 1.2f
        powerupTimer = random.nextFloat() * (config.powerupMaxInterval - config.powerupMinInterval) +
            config.powerupMinInterval
        extraLifeTimer = random.nextFloat() * (config.extraLifeMaxInterval - config.extraLifeMinInterval) +
            config.extraLifeMinInterval
        bulletCooldown = 0f
        safeCalloutCooldown = 0f
        jelloCalloutCooldown = 0f
        nextMilestone = 100
        bossClearMessage = ""
        lastSpawnedPowerUp = null
        sameSpawnStreak = 0
        // Deterministic procedural generation state.
        lastGapCenter = config.worldHeight / 2f
        patternFlip = false
        // Loadout: single-use consumable charges, reset every run.
        storedPowerups.clear()
        for ((type, count) in loadout) {
            if (count > 0) storedPowerups[type] = (storedPowerups[type] ?: 0) + count
        }
        player.reset()
        lastRunResult = null
        phase = GamePhase.PLAYING
    }

    /** True when the given Practice Mode test-spawn toggle is active. */
    fun isPracticePowerUpEnabled(type: PowerUpType): Boolean = type in practicePowerupToggles

    /**
     * Toggles a Practice Mode power-up test spawner on/off. When enabled, it
     * immediately spawns a pickup in front of the bird and keeps spawning more
     * periodically until toggled off.
     */
    fun togglePracticePowerUp(type: PowerUpType): Boolean {
        if (!isPracticeMode) return false
        return if (practicePowerupToggles.remove(type)) {
            practiceSpawnTimers.remove(type)
            false
        } else {
            practicePowerupToggles.add(type)
            spawnPracticePowerUp(type)
            practiceSpawnTimers[type] = config.practicePowerupRepeatInterval
            true
        }
    }

    /** Immediately spawns a specific power-up ahead of the player (Practice Mode). */
    fun spawnPracticePowerUp(type: PowerUpType) {
        if (!isPracticeMode) return
        val p = PowerUp(type)
        val minY = config.powerupRadius + 60f
        val maxY = config.groundY - config.powerupRadius - 60f
        val targetY = obstacles
            .filter { it.x + it.width >= player.x }
            .minByOrNull { it.x }?.gapCenter ?: player.y
        val y = if (maxY <= minY) (minY + maxY) / 2f else targetY.coerceIn(minY, maxY)
        val spawnX = (player.x + 280f).coerceAtMost(config.worldWidth - config.powerupRadius - 12f)
        p.spawn(spawnX, y)
        powerups.add(p)
    }

    /**
     * A tap on the screen. The player ALWAYS keeps flap control across every
     * active phase (including BOSS_INTRO and BOSS_CLEAR so the transition
     * overlay never locks out controls). During the boss fight, flapping also
     * fires a shot at the boss.
     */
    fun flap() {
        when (phase) {
            GamePhase.PLAYING,
            GamePhase.BOSS_INTRO,
            GamePhase.BOSS_CLEAR -> {
                player.flap()
                audio.flap()
                onComicEvent?.invoke(ComicEventKind.FLAP, player.x, player.y, "")
            }
            GamePhase.BOSS -> {
                player.flap()
                audio.flap()
                firePlayerBullet()
                onComicEvent?.invoke(ComicEventKind.FLAP, player.x, player.y, "")
            }
            GamePhase.MENU,
            GamePhase.GAME_OVER -> Unit
        }
    }

    // ---- Main update ------------------------------------------------------

    /** Advances the simulation. [dt] is the frame delta time in seconds. */
    fun update(dt: Float) {
        if (dt <= 0f) return
        val clamped = dt.coerceAtMost(config.maxDeltaTime)
        when (phase) {
            GamePhase.MENU, GamePhase.GAME_OVER -> Unit
            GamePhase.PLAYING -> updatePlaying(clamped)
            GamePhase.BOSS_INTRO -> updateBossIntro(clamped)
            GamePhase.BOSS -> updateBossPhase(clamped)
            GamePhase.BOSS_CLEAR -> updateBossClear(clamped)
        }
    }

    private fun updatePlaying(dt: Float) {
        updateAmbient(dt)
        if (phase != GamePhase.PLAYING) return
        updateBerserkField(dt)
        if (phase != GamePhase.PLAYING) return

        val staggerSlowdown = if (isPracticeMode && player.isStaggered) 0.45f else 1f
        val speed = scrollSpeed() * staggerSlowdown

        // Spawn obstacles with a difficulty-driven, always-navigable pattern.
        obstacleTimer -= dt
        if (obstacleTimer <= 0f) {
            obstacles.add(Obstacle(config, nextGapCenter(), currentGapSize()))
            obstacleTimer = config.obstacleSpacing / speed.coerceAtLeast(1f)
        }

        // Move obstacles, award pass scores.
        val it1 = obstacles.iterator()
        while (it1.hasNext()) {
            val o = it1.next()
            if (!o.pulled) o.update(dt, speed)
            if (o.isOffScreen) {
                it1.remove()
                continue
            }
            if (!o.scored && o.x + o.width < player.x - player.radius) {
                o.scored = true
                score++
                obstaclesPassed++
                audio.score()
                checkMilestone()
                if (phase != GamePhase.PLAYING) return
            }
        }

        // Berserker environment shifting: upcoming pipes drift away from the bird.
        if (isBerserkActive) shiftUpcomingObstacles(dt)

        // Bird vs obstacles. Iterate with an explicit iterator because a
        // shield hit removes the obstacle from the list mid-loop, and a
        // respawn clears obstacles safely before returning.
        val hitIt = obstacles.iterator()
        while (hitIt.hasNext()) {
            val o = hitIt.next()
            if (isSpeedBoostActive || o.pulled) continue
            if (playerHitsObstacle(o)) {
                when (onPlayerHitByObstacle(o)) {
                    HitOutcome.KEEP_OBSTACLE -> Unit
                    HitOutcome.REMOVE_OBSTACLE -> hitIt.remove()
                    HitOutcome.RESPAWNED_OR_ENDED -> return
                }
                if (phase != GamePhase.PLAYING) return
            }
        }

        // Powerup & extra life pickups.
        collectPowerUpCollisions()
        collectExtraLifeCollisions()

        // Spawn powerups (frequency scaled by difficulty; disabled on Devilish and during manual Practice toggles).
        powerupTimer -= dt
        if (powerupTimer <= 0f) {
            if (!isPracticeMode && difficulty.powerupsEnabled && obstacles.isNotEmpty()) {
                spawnPowerUp()
                powerupTimer = (random.nextFloat() *
                    (config.powerupMaxInterval - config.powerupMinInterval) +
                    config.powerupMinInterval) * difficulty.powerupIntervalMultiplier
            } else {
                // Devilish never spawns powerups; Practice uses its 3 manual toggles; empty fields retry soon.
                powerupTimer = 1f
            }
        }

        // Spawn Extra Life hearts on Medium and above (capped at difficulty max).
        extraLifeTimer -= dt
        if (extraLifeTimer <= 0f) {
            if (!isPracticeMode && difficulty.extraLifeEnabled && obstacles.isNotEmpty()) {
                spawnExtraLife()
                extraLifeTimer = random.nextFloat() *
                    (config.extraLifeMaxInterval - config.extraLifeMinInterval) +
                    config.extraLifeMinInterval
            } else {
                extraLifeTimer = 1f
            }
        }
    }

    private fun updateBossIntro(dt: Float) {
        updateAmbient(dt, allowBoundaryDeath = false)
        phaseTimer -= dt
        if (phaseTimer <= 0f) {
            boss = Boss(config, nextMilestone)
            phase = GamePhase.BOSS
        }
    }

    private fun updateBossPhase(dt: Float) {
        updateAmbient(dt)
        if (phase != GamePhase.BOSS) return
        bulletCooldown -= dt
        if (bulletCooldown < 0f) bulletCooldown = 0f

        val b = boss ?: return
        b.update(dt)
        if (b.shieldJustBroken) {
            b.shieldJustBroken = false
            onComicEvent?.invoke(ComicEventKind.BOSS_SHIELD_BREAK, b.x, b.y - b.radius, "SHATTER!")
        }

        // Boss fires bullet patterns.
        if (b.wantsToFire) {
            for (intent in b.performFire(player.x, player.y)) {
                val bullet = Bullet()
                bullet.launch(intent.x, intent.y, intent.vx, intent.vy, 11f, fromPlayer = false)
                bossBullets.add(bullet)
            }
            audio.bossShoot()
        }

        // Berserker field clears nearby boss bullets (defensive only).
        updateBerserkField(dt)
        if (phase != GamePhase.BOSS) return

        // In Practice Mode, allow collecting toggled test power-ups during the boss fight too.
        if (isPracticeMode) {
            collectPowerUpCollisions()
        }

        // Player bullets vs boss (Berserker empowers shots to deal extra damage!).
        val bit = playerBullets.iterator()
        while (bit.hasNext()) {
            val bullet = bit.next()
            bullet.update(dt)
            if (bullet.isOffScreen) {
                bit.remove()
                continue
            }
            if (CollisionSystem.circlesOverlap(
                    bullet.x, bullet.y, bullet.radius, b.x, b.y, b.radius
                )
            ) {
                bit.remove()
                val dmg = if (isBerserkActive) config.berserkBossDamage else 1
                if (b.hit(dmg)) {
                    audio.bossHit()
                    val label = if (dmg > 1) "CRIT!" else "POW!"
                    onComicEvent?.invoke(ComicEventKind.BOSS_HIT, b.x - b.radius * 0.4f, bullet.y, label)
                }
            }
        }

        // Boss bullets vs player.
        val bbit = bossBullets.iterator()
        while (bbit.hasNext()) {
            val bullet = bbit.next()
            bullet.update(dt)
            if (bullet.isOffScreen || !bullet.active) {
                bbit.remove()
                continue
            }
            if (CollisionSystem.circlesOverlap(
                    bullet.x, bullet.y, bullet.radius, player.x, player.y, player.radius
                )
            ) {
                bbit.remove()
                onPlayerHitByBullet()
                if (phase != GamePhase.BOSS) return
            }
        }

        // Encounter resolution.
        when (b.visualState) {
            Boss.BossVisualState.DEFEATED -> {
                bossesDefeated++
                score += config.bossScoreBonus
                bossClearWasDefeat = true
                bossClearMessage = "BOSS CLEARED! +${config.bossScoreBonus}"
                nextMilestone += 100
                audio.bossClear()
                triggerEmote(1.8f)
                onComicEvent?.invoke(ComicEventKind.BOSS_CLEAR, b.x, b.y, "KO!")
                phase = GamePhase.BOSS_CLEAR
                phaseTimer = config.bossClearDuration
                boss = null
                bossBullets.clear()
                playerBullets.clear()
            }
            Boss.BossVisualState.RETREATING -> {
                if (b.isOffScreen) {
                    bossesEscaped++
                    bossClearWasDefeat = false
                    bossClearMessage = "BOSS ESCAPED!"
                    nextMilestone += 100
                    phase = GamePhase.BOSS_CLEAR
                    phaseTimer = config.bossClearDuration
                    boss = null
                    bossBullets.clear()
                    playerBullets.clear()
                }
            }
            else -> Unit
        }
    }

    private fun updateBossClear(dt: Float) {
        updateAmbient(dt, allowBoundaryDeath = false)
        phaseTimer -= dt
        if (phaseTimer <= 0f) {
            bossClearMessage = ""
            phase = GamePhase.PLAYING
            obstacleTimer = 0.8f
        }
    }

    // ---- Shared per-frame systems ------------------------------------------

    /** Player physics, powerup timers, powerup drift; runs in all active phases. */
    private fun updateAmbient(dt: Float, allowBoundaryDeath: Boolean = true) {
        if (safeCalloutCooldown > 0f) safeCalloutCooldown = (safeCalloutCooldown - dt).coerceAtLeast(0f)
        if (jelloCalloutCooldown > 0f) jelloCalloutCooldown = (jelloCalloutCooldown - dt).coerceAtLeast(0f)

        val gravityScale = (if (isSpeedBoostActive) config.speedBoostGravityScale else 1f) *
            player.weightMultiplier
        player.update(dt, gravityScale)

        // Floor & ceiling handling:
        //  - Practice Mode: Jello elastic bounce on floor & soft bounce on ceiling (never dies!).
        //  - PLAYING / BOSS: consumes a life & respawns safely past obstacles (or ends run at 0 lives).
        //  - BOSS_INTRO / BOSS_CLEAR: safe bounce so transition banners never kill unfairly.
        if (isPracticeMode) {
            if (player.isOnGround) {
                player.y = config.groundY - player.radius
                player.applyJelloBounce(config.jelloBounceSpeed, config.jelloDuration)
                if (jelloCalloutCooldown <= 0f) {
                    jelloCalloutCooldown = 0.25f
                    onComicEvent?.invoke(ComicEventKind.BOING, player.x, player.y, "BOING!")
                }
            } else if (player.hitCeiling) {
                player.y = player.radius
                player.applyJelloBounce(config.jelloCeilingBounceSpeed, config.jelloDuration * 0.7f)
                if (jelloCalloutCooldown <= 0f) {
                    jelloCalloutCooldown = 0.25f
                    onComicEvent?.invoke(ComicEventKind.BOING, player.x, player.y + 12f, "BOING!")
                }
            }
        } else if (allowBoundaryDeath) {
            if (player.hitCeiling || player.isOnGround) {
                handleLethalHit(hitObstacle = null)
                if (phase != GamePhase.PLAYING && phase != GamePhase.BOSS) return
            }
        } else {
            val floorY = config.groundY - player.radius
            if (player.y > floorY) {
                player.y = floorY
                if (player.vy > 0f) player.vy = -120f
            }
        }

        if (speedBoostTimer > 0f) {
            speedBoostTimer -= dt
            if (speedBoostTimer <= 0f) {
                speedBoostTimer = 0f
                refreshActivePowerup()
                // Safe expiry: white flash + instantly despawn every obstacle
                // on screen so the player never dies to a pipe they could not
                // react to after the boost ended.
                speedFlashTimer = config.speedFlashDuration
                obstacles.clear()
                onComicEvent?.invoke(ComicEventKind.SPEED_CLEAR, player.x, player.y, "WHOOSH!")
            }
        }
        if (speedFlashTimer > 0f) {
            speedFlashTimer = (speedFlashTimer - dt).coerceAtLeast(0f)
        }
        if (emoteTimer > 0f) {
            emoteTimer = (emoteTimer - dt).coerceAtLeast(0f)
        }
        if (berserkTimer > 0f) {
            berserkTimer -= dt
            if (berserkTimer <= 0f) {
                berserkTimer = 0f
                refreshActivePowerup()
                // Release obstacles still being dragged mid-pull so they resume
                // scrolling instead of lingering on the player forever.
                for (o in obstacles) o.pulled = false
            }
        }

        // Practice Mode toggled power-up auto-spawners.
        if (isPracticeMode && (phase == GamePhase.PLAYING || phase == GamePhase.BOSS)) {
            for (type in practicePowerupToggles) {
                val remaining = (practiceSpawnTimers[type] ?: config.practicePowerupRepeatInterval) - dt
                if (remaining <= 0f) {
                    spawnPracticePowerUp(type)
                    practiceSpawnTimers[type] = config.practicePowerupRepeatInterval
                } else {
                    practiceSpawnTimers[type] = remaining
                }
            }
        }

        val speed = if (phase == GamePhase.BOSS) config.obstacleBaseSpeed * 0.65f else scrollSpeed()
        val pit = powerups.iterator()
        while (pit.hasNext()) {
            val p = pit.next()
            p.update(dt, speed)
            if (p.isOffScreen) pit.remove()
        }

        val eit = extraLives.iterator()
        while (eit.hasNext()) {
            val life = eit.next()
            life.update(dt, scrollSpeed())
            if (life.isOffScreen) eit.remove()
        }
    }

    /**
     * The Berserker field: pulls obstacles in and destroys them for score,
     * and vaporizes boss bullets (defensively) without damaging the boss.
     */
    private fun updateBerserkField(dt: Float) {
        if (!isBerserkActive) return

        val radius = config.berserkFieldRadius
        val oit = obstacles.iterator()
        while (oit.hasNext()) {
            val o = oit.next()
            val dist = minOf(
                CollisionSystem.distanceToRect(
                    player.x, player.y, o.topRect[0], o.topRect[1], o.topRect[2], o.topRect[3]
                ),
                CollisionSystem.distanceToRect(
                    player.x, player.y, o.bottomRect[0], o.bottomRect[1], o.bottomRect[2], o.bottomRect[3]
                )
            )
            if (dist <= radius) {
                if (!o.pulled) o.pulled = true
                o.pullToward(player.x, player.y, dt, config.berserkPullSpeed)
                // The pull centres the obstacle's GAP on the player, so the pipe
                // rects always stay ~halfGap away; measure the obstacle's centre
                // instead and swallow it once it converges on the player.
                val ox = o.x + o.width / 2f
                val dx = player.x - ox
                val dy = player.y - o.gapCenter
                // Use a generous swallow radius (> one pull step) so fast pull speeds never overshoot.
                if (dx * dx + dy * dy <= 256f) {
                    // Obstacle consumed by the field: reward the player.
                    oit.remove()
                    score++
                    obstaclesPassed++
                    audio.score()
                    onComicEvent?.invoke(ComicEventKind.SCORE, ox, o.gapCenter, "SMASH!")
                    checkMilestone()
                    if (phase != GamePhase.PLAYING && phase != GamePhase.BOSS) return
                }
            }
        }

        val bit = bossBullets.iterator()
        while (bit.hasNext()) {
            val bullet = bit.next()
            val dx = bullet.x - player.x
            val dy = bullet.y - player.y
            if (dx * dx + dy * dy <= radius * radius) {
                bit.remove()
                // Absorb the projectile (rebalanced: every 3rd awards +1 score).
                projectilesAbsorbed++
                if (config.berserkAbsorbScoreEvery > 0 &&
                    projectilesAbsorbed % config.berserkAbsorbScoreEvery == 0
                ) {
                    score++
                    audio.score()
                }
                onComicEvent?.invoke(ComicEventKind.BERSERK_ABSORB, bullet.x, bullet.y, "ZAP!")
                onProjectileAbsorbed?.invoke(bullet.x, bullet.y)
            }
        }
    }

    private fun collectPowerUpCollisions() {
        val it = powerups.iterator()
        while (it.hasNext()) {
            val p = it.next()
            if (CollisionSystem.circlesOverlap(
                    player.x, player.y, player.radius, p.x, p.displayY, p.radius
                )
            ) {
                it.remove()
                collectPowerUp(p.type)
            }
        }
    }

    private fun collectExtraLifeCollisions() {
        val it = extraLives.iterator()
        while (it.hasNext()) {
            val life = it.next()
            if (CollisionSystem.circlesOverlap(
                    player.x, player.y, player.radius, life.x, life.displayY, life.radius
                )
            ) {
                it.remove()
                collectExtraLife()
            }
        }
    }

    /** Grants an Extra Life pickup, capped at the active difficulty's maximum. */
    fun collectExtraLife() {
        audio.powerupPickup()
        if (hasInfiniteLives || lives >= maxLives) {
            score += config.extraLifeOvercapScoreBonus
            onComicEvent?.invoke(
                ComicEventKind.EXTRA_LIFE, player.x, player.y - 24f,
                "+${config.extraLifeOvercapScoreBonus}!"
            )
            if (phase == GamePhase.PLAYING) checkMilestone()
        } else {
            lives = (lives + 1).coerceAtMost(maxLives)
            onComicEvent?.invoke(
                ComicEventKind.EXTRA_LIFE, player.x, player.y - 24f,
                "+1 LIFE!"
            )
        }
    }

    private fun spawnPowerUp() {
        var type = rollPowerUpType()
        // Soft pity: avoid spawning the exact same type 3 times in a row.
        if (type == lastSpawnedPowerUp && sameSpawnStreak >= 2) {
            val alternatives = PowerUpType.values().filter { it != type }
            type = alternatives[random.nextInt(alternatives.size)]
        }
        if (type == lastSpawnedPowerUp) {
            sameSpawnStreak++
        } else {
            lastSpawnedPowerUp = type
            sameSpawnStreak = 1
        }
        val p = PowerUp(type)
        // Restrict spawns strictly to valid path corridors: align the powerup
        // with the gap centre of the farthest (newest) pipe so it can always be
        // collected while flying through the gap. Falls back to mid-height when
        // no pipe exists yet.
        val corridor = obstacles.maxByOrNull { it.x }
        val minY = config.powerupRadius + 60f
        val maxY = config.groundY - config.powerupRadius - 60f
        val rawY = corridor?.gapCenter ?: config.worldHeight / 2f
        val y = if (maxY <= minY) (minY + maxY) / 2f else rawY.coerceIn(minY, maxY)
        p.spawn(config.worldWidth + config.powerupRadius, y)
        powerups.add(p)
    }

    private fun spawnExtraLife() {
        val life = ExtraLifePickup(config.extraLifeRadius)
        val corridor = obstacles.maxByOrNull { it.x }
        val minY = config.extraLifeRadius + 60f
        val maxY = config.groundY - config.extraLifeRadius - 60f
        val rawY = corridor?.gapCenter ?: config.worldHeight / 2f
        val y = if (maxY <= minY) (minY + maxY) / 2f else rawY.coerceIn(minY, maxY)
        life.spawn(config.worldWidth + config.extraLifeRadius, y)
        extraLives.add(life)
    }

    private fun rollPowerUpType(): PowerUpType {
        val roll = random.nextFloat()
        return when {
            roll < 0.38f -> PowerUpType.SHIELD
            roll < 0.72f -> PowerUpType.SPEED_BOOST
            else -> PowerUpType.BERSERKER
        }
    }

    private fun playerHitsObstacle(o: Obstacle): Boolean {
        val r = player.radius
        return CollisionSystem.circleIntersectsRect(
            player.x, player.y, r,
            o.topRect[0], o.topRect[1], o.topRect[2], o.topRect[3]
        ) || CollisionSystem.circleIntersectsRect(
            player.x, player.y, r,
            o.bottomRect[0], o.bottomRect[1], o.bottomRect[2], o.bottomRect[3]
        )
    }

    /**
     * Handles a bird-vs-obstacle hit with Practice Mode stagger/invulnerability,
     * Shield stack absorption, and difficulty life-based respawning.
     */
    private fun onPlayerHitByObstacle(hitObstacle: Obstacle): HitOutcome {
        if (isPracticeMode) {
            if (player.invulnTimer > 0f) return HitOutcome.KEEP_OBSTACLE
            player.applyStagger(config.practiceStaggerDuration, config.practiceInvulnDuration, -180f)
            onComicEvent?.invoke(ComicEventKind.STAGGER, player.x, player.y - 20f, "STAGGER!")
            return HitOutcome.KEEP_OBSTACLE
        }
        if (player.hasShield) {
            // Stacking heavy armor: each hit consumes exactly one stack.
            player.consumeShieldStack()
            player.invulnTimer = config.invulnerabilityDuration
            refreshActivePowerup()
            audio.shieldBreak()
            onComicEvent?.invoke(ComicEventKind.SHIELD_BREAK, player.x, player.y, "BLOCKED!")
            return HitOutcome.REMOVE_OBSTACLE
        }
        if (player.invulnTimer > 0f) {
            // Brief grace period after a shield break or respawn.
            return HitOutcome.KEEP_OBSTACLE
        }
        handleLethalHit(hitObstacle)
        return HitOutcome.RESPAWNED_OR_ENDED
    }

    private fun onPlayerHitByBullet() {
        // Practice Mode: boss projectiles are completely ineffective.
        if (isPracticeMode) {
            if (safeCalloutCooldown <= 0f) {
                safeCalloutCooldown = 0.35f
                onComicEvent?.invoke(ComicEventKind.SAFE, player.x, player.y - 22f, "SAFE!")
            }
            return
        }
        if (player.invulnTimer > 0f) return
        // Shields now protect against boss projectiles as well as pipes!
        if (player.hasShield) {
            player.consumeShieldStack()
            player.invulnTimer = config.invulnerabilityDuration
            refreshActivePowerup()
            audio.shieldBreak()
            onComicEvent?.invoke(ComicEventKind.SHIELD_BREAK, player.x, player.y, "BLOCKED!")
            return
        }
        handleLethalHit(hitObstacle = null)
    }

    /**
     * Handles an unshielded lethal hit: deducts a life (unless Easy infinite),
     * respawns the player past the obstacle they hit/passed when lives remain,
     * or ends the run on the last life.
     */
    private fun handleLethalHit(hitObstacle: Obstacle?) {
        if (hasInfiniteLives || lives > 1) {
            val label = if (hasInfiniteLives) {
                "RESPAWN!"
            } else {
                lives--
                "-1 LIFE!"
            }
            // Clear the hit obstacle and anything already behind/overlapping the
            // player so they cleanly respawn past the tubes they passed.
            val clearCutoffX = if (hitObstacle != null) {
                maxOf(player.x + config.obstacleWidth * 1.5f, hitObstacle.x + hitObstacle.width + player.radius)
            } else {
                player.x + config.obstacleWidth * 1.5f
            }
            obstacles.removeAll { it === hitObstacle || it.x <= clearCutoffX }
            bossBullets.clear()
            // Place the player inside the next upcoming pipe's gap (or world midpoint).
            val nextGapY = obstacles.minByOrNull { it.x }?.gapCenter ?: (config.worldHeight / 2f)
            val safeMin = player.radius + 80f
            val safeMax = config.groundY - player.radius - 80f
            player.y = if (safeMax <= safeMin) (safeMin + safeMax) / 2f else nextGapY.coerceIn(safeMin, safeMax)
            player.vy = -120f
            player.invulnTimer = config.respawnInvulnDuration
            audio.shieldBreak()
            onComicEvent?.invoke(ComicEventKind.RESPAWN, player.x, player.y - 24f, label)
        } else {
            lives = 0
            endRun()
        }
    }

    private fun checkMilestone() {
        if (score >= nextMilestone) startBossIntro()
    }

    private fun startBossIntro() {
        phase = GamePhase.BOSS_INTRO
        phaseTimer = config.bossIntroDuration
        // Sweep the play field so the duel starts clean.
        obstacles.clear()
        bossBullets.clear()
        audio.bossWarning()
    }

    private fun endRun() {
        phase = GamePhase.GAME_OVER
        audio.gameOver()
        val newBest = !isPracticeMode && score > bestScore
        if (newBest) bestScore = score
        val result = RunResult(
            score = score,
            bestScore = bestScore,
            bossesDefeated = bossesDefeated,
            bossesEscaped = bossesEscaped,
            obstaclesPassed = obstaclesPassed,
            xpEarned = if (isPracticeMode) 0 else BattlePass.xpForRun(score, bossesDefeated),
            newBest = newBest
        )
        lastRunResult = result
        if (!isPracticeMode) {
            onRunEnded?.invoke(result)
        }
    }

    /** Grants a powerup directly (also used by the pickup collision path). */
    fun collectPowerUp(type: PowerUpType) {
        audio.powerupPickup()
        when (type) {
            PowerUpType.SHIELD -> {
                val gained = player.addShieldStack()
                if (gained == 0) {
                    // Already at max stacks: award a bonus score surge instead of wasting it!
                    score += config.shieldOvercapScoreBonus
                    onComicEvent?.invoke(
                        ComicEventKind.POWERUP, player.x, player.y - 24f,
                        "+${config.shieldOvercapScoreBonus}!"
                    )
                    if (phase == GamePhase.PLAYING) checkMilestone()
                } else {
                    onComicEvent?.invoke(ComicEventKind.POWERUP, player.x, player.y - 24f, "SHIELD!")
                }
                activePowerup = PowerUpType.SHIELD
            }
            PowerUpType.SPEED_BOOST -> {
                speedBoostTimer = config.speedBoostDuration
                activePowerup = PowerUpType.SPEED_BOOST
                onComicEvent?.invoke(ComicEventKind.POWERUP, player.x, player.y - 24f, "ZOOM!")
            }
            PowerUpType.BERSERKER -> {
                berserkTimer = config.berserkDuration
                activePowerup = PowerUpType.BERSERKER
                audio.berserkActivate()
                onComicEvent?.invoke(ComicEventKind.POWERUP, player.x, player.y - 24f, "RAGE!")
            }
        }
    }

    /** Keeps [activePowerup] pointing at a still-active effect when one ends. */
    private fun refreshActivePowerup() {
        activePowerup = when {
            isBerserkActive -> PowerUpType.BERSERKER
            isSpeedBoostActive -> PowerUpType.SPEED_BOOST
            player.hasShield -> PowerUpType.SHIELD
            else -> null
        }
    }

    // ---- Loadout: stored single-use charges --------------------------------

    /** Number of stored single-use charges for [type] (granted from the loadout). */
    fun storedPowerupCount(type: PowerUpType): Int = storedPowerups[type] ?: 0

    /** Consumes one stored charge and applies its effect. Returns true on success. */
    fun useStoredPowerUp(type: PowerUpType): Boolean {
        val count = storedPowerups[type] ?: return false
        if (count <= 0) return false
        if (count == 1) storedPowerups.remove(type) else storedPowerups[type] = count - 1
        collectPowerUp(type)
        return true
    }

    // ---- Difficulty-aware generation helpers -------------------------------

    /** Current scroll speed: base curve x difficulty x speed-boost multiplier. */
    private fun scrollSpeed(): Float =
        config.obstacleSpeedFor(score) * difficulty.speedMultiplier *
            (if (isSpeedBoostActive) config.speedBoostMultiplier else 1f)

    /** Current gap size: score-based curve x difficulty, hard-clamped. */
    private fun currentGapSize(): Float =
        (config.gapSizeFor(score) * difficulty.gapSizeMultiplier)
            .coerceAtLeast(config.minGapSize * 0.8f)

    /**
     * Deterministic, always-navigable gap centre generation.
     *
     * Guarantees:
     *  - the gap never overlaps the ceiling/floor ([GameConfig]-clamped corridor
     *    with a difficulty-defined margin),
     *  - consecutive gaps never require an impossible vertical jump
     *    ([Difficulty.maxGapShift] clamp).
     */
    private fun nextGapCenter(): Float {
        val d = difficulty
        val halfGap = currentGapSize() / 2f
        val low = halfGap + d.edgeMargin
        val high = config.groundY - halfGap - d.edgeMargin
        if (high <= low) return (low + high) / 2f

        val shiftLow = (lastGapCenter - d.maxGapShift).coerceAtLeast(low)
        val shiftHigh = (lastGapCenter + d.maxGapShift).coerceAtMost(high)

        val center = when (d.complexity) {
            // Simple: alternate between exactly two patterns (upper / lower third).
            PipeComplexity.SIMPLE -> {
                patternFlip = !patternFlip
                val t = if (patternFlip) 0.3f else 0.7f
                shiftLow + (shiftHigh - shiftLow) * t
            }
            // Standard: uniform procedural.
            PipeComplexity.STANDARD -> shiftLow + random.nextFloat() * (shiftHigh - shiftLow)
            // High complexity: frequent extreme (but reachable) placements.
            PipeComplexity.HIGH -> {
                if (random.nextFloat() < 0.35f) {
                    if (random.nextBoolean()) shiftLow else shiftHigh
                } else {
                    shiftLow + random.nextFloat() * (shiftHigh - shiftLow)
                }
            }
            // Maximum complexity: mostly extreme placements.
            PipeComplexity.MAXIMUM -> {
                if (random.nextFloat() < 0.6f) {
                    if (random.nextBoolean()) shiftLow else shiftHigh
                } else {
                    shiftLow + random.nextFloat() * (shiftHigh - shiftLow)
                }
            }
        }
        val clamped = center.coerceIn(low, high)
        lastGapCenter = clamped
        return clamped
    }

    /**
     * Berserker environment shifting: while the field is active, the gaps of
     * upcoming pipes drift away from the bird's current vertical position
     * (clamped to the navigable corridor).
     */
    private fun shiftUpcomingObstacles(dt: Float) {
        val halfGap = currentGapSize() / 2f
        val low = halfGap + 60f
        val high = config.groundY - halfGap - 60f
        if (high <= low) return
        val newest = obstacles.maxByOrNull { it.x }
        for (o in obstacles) {
            if (o.pulled || o.x + o.width < player.x) continue
            val delta = o.gapCenter - player.y
            if (kotlin.math.abs(delta) < config.berserkShiftDeadZone) {
                val dir = if (delta >= 0f) 1f else -1f
                o.gapCenter = (o.gapCenter + dir * config.berserkShiftRate * dt)
                    .coerceIn(low, high)
                o.refreshRects()
                // Keep subsequent spawns clamped relative to the shifted newest gap.
                if (o === newest) {
                    lastGapCenter = o.gapCenter
                }
            }
        }
    }

    /** Spawns an obstacle pair with the given gap center (public for tests). */
    fun spawnObstacle(gapCenter: Float) {
        val gap = currentGapSize()
        val halfGap = gap / 2f
        val low = halfGap + 60f
        val high = config.groundY - halfGap - 60f
        val clamped = if (high <= low) (low + high) / 2f else gapCenter.coerceIn(low, high)
        lastGapCenter = clamped
        obstacles.add(Obstacle(config, clamped, gap))
    }

    private fun firePlayerBullet() {
        if (bulletCooldown > 0f) return
        val b = boss ?: return
        val cooldownScale = if (isSpeedBoostActive) config.speedBoostFireCooldownScale else 1f
        bulletCooldown = config.playerBulletCooldown * cooldownScale
        val dx = b.x - player.x
        val dy = b.y - player.y
        val len = kotlin.math.hypot(dx, dy).coerceAtLeast(0.001f)
        val radius = if (isBerserkActive) config.playerBulletRadius * 1.45f else config.playerBulletRadius
        val bullet = Bullet()
        bullet.launch(
            player.x + dx / len * (player.radius + 6f),
            player.y + dy / len * (player.radius + 6f),
            dx / len * config.playerBulletSpeed,
            dy / len * config.playerBulletSpeed,
            radius,
            fromPlayer = true
        )
        playerBullets.add(bullet)
        audio.playerShoot()
    }
}