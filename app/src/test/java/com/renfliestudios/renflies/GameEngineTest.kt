package com.renfliestudios.renflies

import com.renfliestudios.renflies.game.CollisionSystem
import com.renfliestudios.renflies.game.Difficulty
import com.renfliestudios.renflies.game.DifficultyManager
import com.renfliestudios.renflies.game.GameConfig
import com.renfliestudios.renflies.game.GameEngine
import com.renfliestudios.renflies.game.GamePhase
import com.renfliestudios.renflies.game.Obstacle
import com.renfliestudios.renflies.game.PowerUpType
import com.renfliestudios.renflies.game.audio.AudioFeedback
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.random.Random

/**
 * Unit tests for the pure-Kotlin game engine. The tests drive the engine with
 * a deterministic seed and a simple "autopilot" that pins the bird to the gap
 * center (and clears boss bullets) so runs are reproducible.
 */
class GameEngineTest {

    @Before
    fun resetDifficulty() {
        DifficultyManager.current = Difficulty.MEDIUM
    }

    private val dt = 1f / 60f

    private fun newEngine(
        seed: Long = 42L,
        bestScore: Int = 0,
        audio: AudioFeedback = AudioFeedback.NoOp,
        onRunEnded: ((com.renfliestudios.renflies.game.RunResult) -> Unit)? = null
    ): GameEngine = GameEngine(
        config = GameConfig(),
        initialBestScore = bestScore,
        random = Random(seed),
        audio = audio,
        onRunEnded = onRunEnded
    )

    private fun step(engine: GameEngine) {
        // Autopilot: hover the bird at a fixed height so it never dies.
        engine.player.vy = 0f
        engine.player.y = 400f
        engine.update(dt)
    }

    private fun stepSeconds(engine: GameEngine, seconds: Float) {
        var remaining = seconds
        while (remaining > 0f) {
            step(engine)
            remaining -= dt
        }
    }

    /** Like [stepSeconds] but also clears boss bullets so the bird survives duels. */
    private fun stepSecondsGodMode(engine: GameEngine, seconds: Float) {
        var remaining = seconds
        while (remaining > 0f) {
            step(engine)
            engine.bossBullets.clear()
            remaining -= dt
        }
    }

    /** Autopilot that flies through the gap of the nearest obstacle. */
    private fun stepPlayingUntilScore(engine: GameEngine, targetScore: Int, maxSeconds: Float = 400f) {
        var elapsed = 0f
        while (engine.score < targetScore && elapsed < maxSeconds) {
            val nearest = engine.obstacles
                // Match the engine's score/collision geometry: a pipe is "the
                // current one" until its right edge clears the bird's LEFT edge
                // (player.x - radius), not until it clears the bird's centre.
                .filter { !it.scored && it.x + it.width > engine.player.x - engine.player.radius }
                .minByOrNull { it.x }
            if (nearest != null && nearest.x < 500f) {
                engine.player.y = nearest.gapCenter
                engine.player.vy = 0f
            } else {
                engine.player.y = 640f
                engine.player.vy = 0f
            }
            engine.update(dt)
            elapsed += dt
        }
        assertTrue("Score did not reach $targetScore in time", engine.score >= targetScore)
    }

    // ---- Score ------------------------------------------------------------

    @Test
    fun `score increments when obstacle passes player`() {
        val engine = newEngine()
        engine.startRun()

        val before = engine.score
        engine.spawnObstacle(gapCenter = 400f)
        val o = engine.obstacles.last()

        var frames = 0
        while (!o.scored && frames < 600) {
            engine.player.vy = 0f
            engine.player.y = 400f
            engine.update(dt)
            frames++
        }
        assertEquals(before + 1, engine.score)
        assertEquals(1, engine.obstaclesPassed)
    }

    @Test
    fun `delta time scaling moves obstacles consistently`() {
        val a = newEngine()
        val b = newEngine()
        a.startRun()
        b.startRun()
        a.spawnObstacle(400f)
        b.spawnObstacle(400f)

        // 60 frames at dt=1/60 (1s) vs 20 frames at dt=1/6 (clamped to 0.05 each = 1s).
        repeat(60) {
            a.player.vy = 0f
            a.player.y = 400f
            a.update(dt)
        }
        repeat(20) {
            b.player.vy = 0f
            b.player.y = 400f
            b.update(1f / 6f)
        }
        val ax = a.obstacles.first().x
        val bx = b.obstacles.first().x
        assertTrue("Expected similar obstacle x, got $ax vs $bx", Math.abs(ax - bx) < 2f)
    }

    // ---- Boss milestones --------------------------------------------------

    @Test
    fun `hundred point milestone triggers boss intro then boss`() {
        val engine = newEngine()
        engine.startRun()
        stepPlayingUntilScore(engine, targetScore = 100)

        assertEquals("Boss intro should trigger at 100", GamePhase.BOSS_INTRO, engine.phase)
        assertNull(engine.boss)

        stepSeconds(engine, 3f) // intro duration is 2.5s
        assertEquals("Boss phase should start after the intro", GamePhase.BOSS, engine.phase)
        assertNotNull(engine.boss)
        assertEquals("Milestone must not advance before the encounter ends", 100, engine.nextBossMilestone)
    }

    @Test
    fun `boss milestone triggers exactly once and next boss comes at 200`() {
        val engine = newEngine()
        engine.startRun()
        stepPlayingUntilScore(engine, targetScore = 100)

        assertEquals(GamePhase.BOSS_INTRO, engine.phase)
        stepSeconds(engine, 3f)
        assertEquals(GamePhase.BOSS, engine.phase)

        // God-mode duel: clear bullets each frame, keep shooting at the boss.
        var frames = 0
        while (engine.phase == GamePhase.BOSS && frames < 60 * 60) {
            engine.player.vy = 0f
            engine.player.y = 400f
            engine.flap() // fires a player bullet during the boss phase
            engine.update(dt)
            engine.bossBullets.clear()
            frames++
        }
        assertEquals("Boss should be defeated", GamePhase.BOSS_CLEAR, engine.phase)
        assertTrue(engine.bossClearMessage.startsWith("BOSS CLEARED"))
        assertEquals("Milestone advances after the encounter", 200, engine.nextBossMilestone)
        assertEquals(1, engine.bossesDefeated)

        stepSeconds(engine, 2.5f)
        assertEquals("Normal gameplay resumes", GamePhase.PLAYING, engine.phase)

        stepPlayingUntilScore(engine, targetScore = 200)
        assertEquals("Second boss triggers at 200", GamePhase.BOSS_INTRO, engine.phase)
    }

    // ---- Powerups ---------------------------------------------------------

    @Test
    fun `shield absorbs exactly one obstacle hit per stack`() {
        DifficultyManager.current = Difficulty.DEVILISH // 1 life so unshielded hit is fatal
        val engine = newEngine()
        engine.startRun()
        engine.collectPowerUp(PowerUpType.SHIELD)
        assertTrue(engine.player.hasShield)

        // Force a collision: gap well above the bird so it overlaps the pipe.
        val o = Obstacle(engine.config, 700f, 400f)
        o.x = engine.config.playerX - engine.config.obstacleWidth / 2f
        engine.obstacles.add(o)
        step(engine)

        assertEquals("Player should survive the hit", GamePhase.PLAYING, engine.phase)
        assertFalse("Shield stack must be consumed", engine.player.hasShield)
        assertTrue("Obstacle removed on shield break", engine.obstacles.isEmpty())

        // A second hit (after the brief invulnerability) ends the run.
        stepSeconds(engine, 1.2f)
        val o2 = Obstacle(engine.config, 700f, 400f)
        o2.x = engine.config.playerX - engine.config.obstacleWidth / 2f
        engine.obstacles.add(o2)
        step(engine)
        assertEquals("Second hit without shield ends the run", GamePhase.GAME_OVER, engine.phase)
    }

    @Test
    fun `shield stacks cap at five and each pipe hit consumes one stack`() {
        DifficultyManager.current = Difficulty.DEVILISH // 1 life so 6th hit is fatal
        val engine = newEngine()
        engine.startRun()

        // Six pickups, only five stacks stick.
        repeat(6) { engine.collectPowerUp(PowerUpType.SHIELD) }
        assertEquals(5, engine.player.shieldStacks)

        repeat(5) {
            engine.obstacles.clear()
            val o = Obstacle(engine.config, 700f, 400f)
            o.x = engine.config.playerX - engine.config.obstacleWidth / 2f
            engine.obstacles.add(o)
            step(engine)
            stepSeconds(engine, 1.2f) // outlast the invulnerability grace
            assertEquals(GamePhase.PLAYING, engine.phase)
            assertEquals(4 - it, engine.player.shieldStacks)
        }

        // Sixth hit with zero stacks left is fatal.
        engine.obstacles.clear()
        val o = Obstacle(engine.config, 700f, 400f)
        o.x = engine.config.playerX - engine.config.obstacleWidth / 2f
        engine.obstacles.add(o)
        step(engine)
        assertEquals(GamePhase.GAME_OVER, engine.phase)
    }

    @Test
    fun `ceiling collision ends the run regardless of shield stacks`() {
        DifficultyManager.current = Difficulty.DEVILISH // 1 life so ceiling collision ends run
        val engine = newEngine()
        engine.startRun()
        repeat(5) { engine.collectPowerUp(PowerUpType.SHIELD) }
        assertEquals(5, engine.player.shieldStacks)

        // Slam into the ceiling: shields never protect against it. (Not using
        // step(), which would reset the bird's height/velocity before update.)
        engine.player.y = engine.player.radius
        engine.player.vy = -800f
        engine.update(dt)

        assertEquals(GamePhase.GAME_OVER, engine.phase)
    }

    @Test
    fun `each shield stack adds an incremental gravity weight penalty`() {
        val base = newEngine()
        val heavy = newEngine()
        base.startRun()
        heavy.startRun()
        repeat(5) { heavy.collectPowerUp(PowerUpType.SHIELD) }

        base.player.y = 300f
        base.player.vy = 0f
        heavy.player.y = 300f
        heavy.player.vy = 0f
        step(base)
        step(heavy)

        assertTrue(
            "Heavier bird must fall further in the same frame",
            heavy.player.y > base.player.y
        )
    }

    @Test
    fun `speed boost expiry flashes and clears every on-screen obstacle`() {
        val engine = newEngine()
        engine.startRun()
        engine.collectPowerUp(PowerUpType.SPEED_BOOST)

        val o = Obstacle(engine.config, 700f, 400f)
        o.x = engine.config.playerX
        engine.obstacles.add(o)

        // Step until the boost has just expired.
        var frames = 0
        while (engine.isSpeedBoostActive && frames < 600) {
            engine.player.vy = 0f
            engine.player.y = 400f
            engine.update(dt)
            frames++
        }
        assertFalse(engine.isSpeedBoostActive)
        assertTrue("White flash must be visible right after expiry", engine.isSpeedFlashing)
        assertTrue("All on-screen obstacles must despawn", engine.obstacles.isEmpty())
    }

    @Test
    fun `speed boost prevents normal obstacle damage while active`() {
        DifficultyManager.current = Difficulty.DEVILISH // 1 life so post-boost hit is fatal
        val engine = newEngine()
        engine.startRun()
        engine.collectPowerUp(PowerUpType.SPEED_BOOST)
        assertTrue(engine.isSpeedBoostActive)

        val o = Obstacle(engine.config, 700f, 400f)
        o.x = engine.config.playerX - engine.config.obstacleWidth / 2f
        engine.obstacles.add(o)
        step(engine)

        assertEquals("Boost lets the bird pass through obstacles", GamePhase.PLAYING, engine.phase)

        // After the boost expires, the same collision would be lethal.
        stepSeconds(engine, engine.config.speedBoostDuration + 0.2f)
        assertFalse(engine.isSpeedBoostActive)
        val o2 = Obstacle(engine.config, 700f, 400f)
        o2.x = engine.config.playerX - engine.config.obstacleWidth / 2f
        engine.obstacles.add(o2)
        step(engine)
        assertEquals(GamePhase.GAME_OVER, engine.phase)
    }

    @Test
    fun `berserker destroys obstacles inside its radius and awards score`() {
        val engine = newEngine()
        engine.startRun()
        engine.collectPowerUp(PowerUpType.BERSERKER)
        assertTrue(engine.isBerserkActive)

        val before = engine.score
        val o = Obstacle(engine.config, 400f, 400f)
        o.x = engine.player.x + 80f // inside the 230px field radius
        engine.obstacles.add(o)

        var frames = 0
        while (engine.obstacles.isNotEmpty() && frames < 300) {
            engine.player.vy = 0f
            engine.player.y = 400f
            engine.update(dt)
            frames++
        }
        assertTrue("Obstacle should be destroyed by the field", engine.obstacles.isEmpty())
        assertEquals("Destroyed obstacle awards score", before + 1, engine.score)
    }

    // ---- Boss shield & bullets ---------------------------------------------

    @Test
    fun `boss shield prevents boss damage while active`() {
        val engine = newEngine()
        engine.startRun()
        stepPlayingUntilScore(engine, targetScore = 100)
        stepSeconds(engine, 3f)
        assertEquals(GamePhase.BOSS, engine.phase)
        val boss = engine.boss!!
        assertTrue(boss.shieldActive)

        val maxHp = boss.maxHp
        // Shoot at the shielded boss.
        repeat(10) {
            engine.player.vy = 0f
            engine.player.y = 400f
            engine.flap()
            engine.update(dt)
            engine.bossBullets.clear()
        }
        assertEquals("Shield must block all damage", maxHp, boss.hp)
        assertTrue(boss.shieldActive)

        // Let the shield drain (fight starts ~0.3s into this step; shield lasts 5s).
        stepSecondsGodMode(engine, 6.5f)
        assertFalse(boss.shieldActive)
        var frames = 0
        while (boss.hp == maxHp && frames < 300) {
            engine.player.vy = 0f
            engine.player.y = 400f
            engine.flap()
            engine.update(dt)
            engine.bossBullets.clear()
            frames++
        }
        assertTrue("Boss should take damage after shield breaks", boss.hp < maxHp)
    }

    @Test
    fun `boss bullets are blocked by shield stacks and unshielded hits cost a life`() {
        DifficultyManager.current = Difficulty.DEVILISH // 1 life
        val engine = newEngine()
        engine.startRun()
        stepPlayingUntilScore(engine, targetScore = 100)
        stepSeconds(engine, 3f)
        assertEquals(GamePhase.BOSS, engine.phase)
        engine.collectPowerUp(PowerUpType.SHIELD)
        engine.collectPowerUp(PowerUpType.SHIELD)
        assertEquals(2, engine.player.shieldStacks)

        // Shield absorbs the first boss bullet.
        val b1 = com.renfliestudios.renflies.game.Bullet()
        b1.launch(engine.player.x, 400f, 0f, 0f, 11f, fromPlayer = false)
        engine.bossBullets.add(b1)
        engine.player.vy = 0f
        engine.player.y = 400f
        engine.update(dt)
        assertEquals("Shield must block boss bullet", GamePhase.BOSS, engine.phase)
        assertEquals(1, engine.player.shieldStacks)

        // Wait out grace period, shield absorbs the second boss bullet.
        stepSecondsGodMode(engine, 1.2f)
        val b2 = com.renfliestudios.renflies.game.Bullet()
        b2.launch(engine.player.x, 400f, 0f, 0f, 11f, fromPlayer = false)
        engine.bossBullets.add(b2)
        engine.player.vy = 0f
        engine.player.y = 400f
        engine.update(dt)
        assertEquals(GamePhase.BOSS, engine.phase)
        assertEquals(0, engine.player.shieldStacks)

        // Unshielded hit on 1-life Devilish ends the run.
        stepSecondsGodMode(engine, 1.2f)
        val b3 = com.renfliestudios.renflies.game.Bullet()
        b3.launch(engine.player.x, 400f, 0f, 0f, 11f, fromPlayer = false)
        engine.bossBullets.add(b3)
        engine.player.vy = 0f
        engine.player.y = 400f
        engine.update(dt)
        assertEquals("Unshielded hit with 1 life ends run", GamePhase.GAME_OVER, engine.phase)
    }

    // ---- Difficulty system ---------------------------------------------------

    @Test
    fun `difficulty scales scroll speed`() {
        val easy = newEngine()
        DifficultyManager.current = Difficulty.EASY
        easy.startRun()
        easy.spawnObstacle(400f)

        // The engine reads the global DifficultyManager on every frame, so the
        // two runs must be simulated one at a time, each while its own
        // difficulty is set.
        repeat(60) {
            easy.player.vy = 0f; easy.player.y = 400f; easy.update(dt)
        }
        val easyX = easy.obstacles.first().x

        val hard = newEngine()
        DifficultyManager.current = Difficulty.HARD
        hard.startRun()
        hard.spawnObstacle(400f)
        repeat(60) {
            hard.player.vy = 0f; hard.player.y = 400f; hard.update(dt)
        }
        val hardX = hard.obstacles.first().x
        assertTrue("Hard (1.25x) must scroll faster than Easy (0.75x)", hardX < easyX)
        DifficultyManager.current = Difficulty.MEDIUM
    }

    @Test
    fun `devilish mode never spawns powerups`() {
        DifficultyManager.current = Difficulty.DEVILISH
        val engine = newEngine()
        engine.startRun()
        var elapsed = 0f
        while (engine.phase == GamePhase.PLAYING && elapsed < 40f) {
            // Gap-following autopilot keeps the bird alive indefinitely.
            val nearest = engine.obstacles
                .filter { !it.scored && it.x + it.width > engine.player.x - engine.player.radius }
                .minByOrNull { it.x }
            if (nearest != null && nearest.x < 500f) {
                engine.player.y = nearest.gapCenter
            } else {
                engine.player.y = 640f
            }
            engine.player.vy = 0f
            engine.update(dt)
            elapsed += dt
        }
        assertEquals(GamePhase.PLAYING, engine.phase)
        assertTrue("Devilish must have zero powerup spawns", engine.powerups.isEmpty())
        DifficultyManager.current = Difficulty.MEDIUM
    }

    @Test
    fun `consecutive gap centers stay within the max shift clamp`() {
        DifficultyManager.current = Difficulty.HARD
        val engine = newEngine()
        engine.startRun()
        val centers = ArrayList<Float>()
        var elapsed = 0f
        while (elapsed < 50f && engine.phase == GamePhase.PLAYING) {
            val nearest = engine.obstacles
                .filter { !it.scored && it.x + it.width > engine.player.x - engine.player.radius }
                .minByOrNull { it.x }
            if (nearest != null && nearest.x < 500f) {
                engine.player.y = nearest.gapCenter
            } else {
                engine.player.y = 640f
            }
            engine.player.vy = 0f
            engine.update(dt)
            elapsed += dt
            // A fresh spawn starts at the right edge but is scrolled left inside
            // the same frame, so the rightmost obstacle is always the newest one.
            // Record its gap centre whenever it changes to sample consecutive gaps.
            engine.obstacles.maxByOrNull { it.x }?.let { newest ->
                if (centers.isEmpty() || centers.last() != newest.gapCenter) {
                    centers.add(newest.gapCenter)
                }
            }
        }
        assertTrue("Expected many spawns, got ${centers.size}", centers.size >= 10)
        val maxShift = Difficulty.HARD.maxGapShift
        for (i in 1 until centers.size) {
            assertTrue(
                "Gap moved " + Math.abs(centers[i] - centers[i - 1]) + "px > $maxShift",
                Math.abs(centers[i] - centers[i - 1]) <= maxShift + 1f
            )
        }
        DifficultyManager.current = Difficulty.MEDIUM
    }

    // ---- Loadout ---------------------------------------------------------

    @Test
    fun `loadout charges are stored once per run and usable mid-run`() {
        val engine = newEngine()
        engine.startRun(
            mapOf(PowerUpType.SHIELD to 2, PowerUpType.SPEED_BOOST to 1)
        )
        assertEquals(2, engine.storedPowerupCount(PowerUpType.SHIELD))
        assertEquals(1, engine.storedPowerupCount(PowerUpType.SPEED_BOOST))

        assertTrue(engine.useStoredPowerUp(PowerUpType.SPEED_BOOST))
        assertFalse("Charges are single-use", engine.useStoredPowerUp(PowerUpType.SPEED_BOOST))
        assertTrue(engine.isSpeedBoostActive)

        assertTrue(engine.useStoredPowerUp(PowerUpType.SHIELD))
        assertEquals(1, engine.player.shieldStacks)
        assertEquals(1, engine.storedPowerupCount(PowerUpType.SHIELD))

        // A fresh run resets the loadout charges.
        engine.startRun()
        assertEquals(0, engine.storedPowerupCount(PowerUpType.SHIELD))
    }

    @Test
    fun `berserker shifts upcoming pipes away from the bird and absorbs projectiles`() {
        val engine = newEngine()
        engine.startRun()
        engine.collectPowerUp(PowerUpType.BERSERKER)

        // Pin the bird at the height the loop below uses so the scene geometry
        // is consistent: the gap must sit inside the shift dead zone and the
        // projectile inside the field radius.
        engine.player.vy = 0f
        engine.player.y = 400f

        val o = Obstacle(engine.config, engine.player.y + 20f, 400f)
        o.x = engine.player.x + 700f // upcoming, outside the field radius
        engine.obstacles.add(o)
        val before = o.gapCenter

        var hookCalls = 0
        engine.onProjectileAbsorbed = { _, _ -> hookCalls++ }
        val bullet = com.renfliestudios.renflies.game.Bullet()
        bullet.launch(engine.player.x, engine.player.y, 0f, 0f, 11f, fromPlayer = false)
        engine.bossBullets.add(bullet)

        repeat(30) {
            engine.player.vy = 0f
            engine.player.y = 400f
            engine.update(dt)
        }

        assertTrue("Upcoming gap must drift away from the bird", o.gapCenter > before)
        assertEquals(1, engine.projectilesAbsorbed)
        assertEquals(1, hookCalls)
        assertTrue(engine.bossBullets.isEmpty())
    }

    // ---- Level-100 boss transition control fix & power-up rework -----------

    @Test
    fun `player keeps flap control and cannot die during boss intro banner`() {
        val engine = newEngine()
        engine.startRun()
        stepPlayingUntilScore(engine, targetScore = 100)
        assertEquals(GamePhase.BOSS_INTRO, engine.phase)

        // Flap during BOSS_INTRO must apply upward impulse (previously ignored!).
        engine.player.vy = 200f
        engine.flap()
        assertEquals(engine.config.flapImpulse, engine.player.vy, 0.01f)

        // Letting the bird drop without flapping during BOSS_INTRO must bounce
        // safely instead of causing an unfair game over before the boss appears.
        repeat(140) {
            engine.update(dt)
        }
        assertEquals("Player must survive intro transition safely", GamePhase.BOSS_INTRO, engine.phase)
    }

    @Test
    fun `shield pickup at max stacks awards bonus score instead of wasting it`() {
        val engine = newEngine()
        engine.startRun()
        repeat(5) { engine.collectPowerUp(PowerUpType.SHIELD) }
        assertEquals(5, engine.player.shieldStacks)
        val before = engine.score

        engine.collectPowerUp(PowerUpType.SHIELD)
        assertEquals(5, engine.player.shieldStacks)
        assertEquals(before + engine.config.shieldOvercapScoreBonus, engine.score)
    }

    @Test
    fun `berserker empowers player bullets to deal extra boss damage`() {
        val engine = newEngine()
        engine.startRun()
        stepPlayingUntilScore(engine, targetScore = 100)
        stepSeconds(engine, 3f)
        val boss = engine.boss!!
        stepSecondsGodMode(engine, 6.0f) // shatter boss shield
        assertFalse(boss.shieldActive)

        val hpBefore = boss.hp
        engine.collectPowerUp(PowerUpType.BERSERKER)
        engine.player.vy = 0f
        engine.player.y = 400f
        engine.flap()
        repeat(45) {
            engine.player.vy = 0f
            engine.player.y = 400f
            engine.update(dt)
            engine.bossBullets.clear()
        }
        assertEquals(hpBefore - engine.config.berserkBossDamage, boss.hp)
    }

    @Test
    fun `berserker grants bonus score every third absorbed boss bullet`() {
        val engine = newEngine()
        engine.startRun()
        engine.collectPowerUp(PowerUpType.BERSERKER)
        val before = engine.score
        engine.player.vy = 0f
        engine.player.y = 400f
        repeat(3) {
            val bullet = com.renfliestudios.renflies.game.Bullet()
            bullet.launch(engine.player.x, engine.player.y, 0f, 0f, 11f, fromPlayer = false)
            engine.bossBullets.add(bullet)
        }
        engine.update(dt)
        assertEquals(3, engine.projectilesAbsorbed)
        assertEquals(before + 1, engine.score)
    }

    @Test
    fun `boss retreats cleanly when encounter timer expires`() {
        val engine = newEngine()
        engine.startRun()
        stepPlayingUntilScore(engine, targetScore = 100)
        stepSeconds(engine, 3f)
        assertEquals(GamePhase.BOSS, engine.phase)

        // Survive until encounterTimer (25s) expires + retreat fly-off.
        stepSecondsGodMode(engine, engine.config.bossEncounterLimit + 4f)
        assertEquals(1, engine.bossesEscaped)
        assertEquals(200, engine.nextBossMilestone)
    }

    // ---- Practice Mode, Lives, Extra Life & Berserker crash regression ------

    @Test
    fun `practice mode tube hit staggers and grants invincibility pass through`() {
        val engine = newEngine()
        engine.startRun(practiceMode = true)
        assertTrue(engine.isPracticeMode)

        val o = Obstacle(engine.config, 700f, 400f)
        o.x = engine.config.playerX - engine.config.obstacleWidth / 2f
        engine.obstacles.add(o)
        step(engine)

        assertEquals("Practice tube hit never ends run", GamePhase.PLAYING, engine.phase)
        assertTrue("Player must stagger briefly", engine.player.isStaggered)
        assertTrue("Player must gain invincibility frames", engine.player.invulnTimer > 0f)
        assertTrue("Tube stays in place so player passes through", engine.obstacles.contains(o))
    }

    @Test
    fun `practice mode floor and ceiling bounce like jello without dying`() {
        val engine = newEngine()
        engine.startRun(practiceMode = true)

        // Floor bounce
        engine.player.y = engine.config.groundY - engine.player.radius + 4f
        engine.player.vy = 500f
        engine.update(dt)
        assertEquals(GamePhase.PLAYING, engine.phase)
        assertTrue("Jello bounce sends player upward", engine.player.vy < -500f)
        assertTrue("Jello squash/stretch timer activates", engine.player.isJelloBouncing)

        // Ceiling bounce
        engine.player.y = engine.player.radius
        engine.player.vy = -600f
        engine.update(dt)
        assertEquals(GamePhase.PLAYING, engine.phase)
        assertTrue("Ceiling bounce nudges player downward", engine.player.vy > 0f)
    }

    @Test
    fun `practice mode ignores boss projectiles`() {
        val engine = newEngine()
        engine.startRun(practiceMode = true)
        stepPlayingUntilScore(engine, targetScore = 100)
        stepSeconds(engine, 3f)
        assertEquals(GamePhase.BOSS, engine.phase)

        val bullet = com.renfliestudios.renflies.game.Bullet()
        bullet.launch(engine.player.x, 400f, 0f, 0f, 11f, fromPlayer = false)
        engine.bossBullets.add(bullet)
        engine.player.vy = 0f
        engine.player.y = 400f
        engine.update(dt)
        assertEquals("Boss bullets must be ineffective in Practice Mode", GamePhase.BOSS, engine.phase)
    }

    @Test
    fun `practice mode powerup toggles spawn pickups for testing`() {
        val engine = newEngine()
        engine.startRun(practiceMode = true)

        assertTrue(engine.togglePracticePowerUp(PowerUpType.SHIELD))
        assertTrue(engine.isPracticePowerUpEnabled(PowerUpType.SHIELD))
        assertEquals(1, engine.powerups.count { it.type == PowerUpType.SHIELD })

        assertTrue(engine.togglePracticePowerUp(PowerUpType.SPEED_BOOST))
        assertTrue(engine.togglePracticePowerUp(PowerUpType.BERSERKER))
        assertEquals(3, engine.powerups.size)

        // Toggling off disables auto-respawn.
        assertFalse(engine.togglePracticePowerUp(PowerUpType.SHIELD))
        assertFalse(engine.isPracticePowerUpEnabled(PowerUpType.SHIELD))
    }

    @Test
    fun `difficulty starting lives and easy infinite respawn past hit tube`() {
        DifficultyManager.current = Difficulty.EASY
        val easy = newEngine()
        easy.startRun()
        assertTrue(easy.hasInfiniteLives)

        val hitPipe = Obstacle(easy.config, 700f, 400f)
        hitPipe.x = easy.config.playerX - easy.config.obstacleWidth / 2f
        val nextPipe = Obstacle(easy.config, 420f, 400f)
        nextPipe.x = easy.config.playerX + 420f
        easy.obstacles.add(hitPipe)
        easy.obstacles.add(nextPipe)

        step(easy)
        assertEquals("Easy infinite lives must keep playing", GamePhase.PLAYING, easy.phase)
        assertFalse("Hit pipe must be cleared on respawn", easy.obstacles.contains(hitPipe))
        assertTrue("Next upcoming pipe remains", easy.obstacles.contains(nextPipe))
        assertTrue("Respawn grants invulnerability", easy.player.invulnTimer > 0f)

        DifficultyManager.current = Difficulty.MEDIUM
        val medium = newEngine()
        medium.startRun()
        assertEquals(3, medium.lives)
        assertEquals(3, medium.maxLives)

        DifficultyManager.current = Difficulty.HARD
        val hard = newEngine()
        hard.startRun()
        assertEquals(2, hard.lives)
        assertEquals(2, hard.maxLives)

        DifficultyManager.current = Difficulty.DEVILISH
        val devilish = newEngine()
        devilish.startRun()
        assertEquals(1, devilish.lives)
        assertEquals(1, devilish.maxLives)
    }

    @Test
    fun `medium life counter respawns past hit tube and ends run at zero lives`() {
        DifficultyManager.current = Difficulty.MEDIUM
        val engine = newEngine()
        engine.startRun()
        assertEquals(3, engine.lives)

        // Hits 1 and 2 deduct lives and respawn safely.
        repeat(2) {
            engine.obstacles.clear()
            val o = Obstacle(engine.config, 700f, 400f)
            o.x = engine.config.playerX - engine.config.obstacleWidth / 2f
            engine.obstacles.add(o)
            step(engine)
            assertEquals(GamePhase.PLAYING, engine.phase)
            assertEquals(2 - it, engine.lives)
            stepSeconds(engine, 1.8f) // wait out respawn invulnerability
        }

        // Hit 3 ends the run.
        engine.obstacles.clear()
        val finalPipe = Obstacle(engine.config, 700f, 400f)
        finalPipe.x = engine.config.playerX - engine.config.obstacleWidth / 2f
        engine.obstacles.add(finalPipe)
        step(engine)
        assertEquals(0, engine.lives)
        assertEquals(GamePhase.GAME_OVER, engine.phase)
    }

    @Test
    fun `extra life pickup restores life capped at difficulty maximum`() {
        DifficultyManager.current = Difficulty.MEDIUM // max 3
        val engine = newEngine()
        engine.startRun()
        assertEquals(3, engine.lives)

        // Collecting while full awards bonus score instead of exceeding cap.
        val beforeScore = engine.score
        engine.collectExtraLife()
        assertEquals(3, engine.lives)
        assertEquals(beforeScore + engine.config.extraLifeOvercapScoreBonus, engine.score)

        // Lose 1 life, then collect Extra Life to restore back to 3.
        val o = Obstacle(engine.config, 700f, 400f)
        o.x = engine.config.playerX - engine.config.obstacleWidth / 2f
        engine.obstacles.add(o)
        step(engine)
        assertEquals(2, engine.lives)
        engine.collectExtraLife()
        assertEquals(3, engine.lives)

        // Devilish cap is 1.
        DifficultyManager.current = Difficulty.DEVILISH
        val devilish = newEngine()
        devilish.startRun()
        assertEquals(1, devilish.lives)
        devilish.collectExtraLife()
        assertEquals(1, devilish.lives)
    }

    @Test
    fun `berserker pull clamps obstacle bounds and never crashes collision system`() {
        val engine = newEngine()
        engine.startRun()
        engine.collectPowerUp(PowerUpType.BERSERKER)

        // Create an obstacle whose gapCenter is dragged above ceiling & below floor.
        val topPipe = Obstacle(engine.config, 60f, 400f)
        topPipe.pullToward(engine.player.x, 40f, 0.25f, engine.config.berserkPullSpeed)
        assertTrue("topRect must remain valid", topPipe.topRect[1] <= topPipe.topRect[3])
        assertTrue("bottomRect must remain valid", topPipe.bottomRect[1] <= topPipe.bottomRect[3])
        val dTop = CollisionSystem.distanceToRect(
            engine.player.x, 40f,
            topPipe.topRect[0], topPipe.topRect[1], topPipe.topRect[2], topPipe.topRect[3]
        )
        assertTrue(dTop.isFinite())

        val bottomPipe = Obstacle(engine.config, engine.config.groundY - 40f, 400f)
        bottomPipe.pullToward(engine.player.x, engine.config.groundY - 10f, 0.25f, engine.config.berserkPullSpeed)
        assertTrue(bottomPipe.topRect[1] <= bottomPipe.topRect[3])
        assertTrue(bottomPipe.bottomRect[1] <= bottomPipe.bottomRect[3])

        // Full inverted rect guard on CollisionSystem directly.
        assertFalse(CollisionSystem.circleIntersectsRect(10f, 10f, 5f, 0f, 100f, 10f, 50f))
        assertEquals(Float.POSITIVE_INFINITY, CollisionSystem.distanceToRect(10f, 10f, 0f, 100f, 10f, 50f), 0f)
    }

    @Test
    fun `berserker swallowing obstacle at milestone transitions cleanly to boss intro`() {
        val engine = newEngine()
        engine.startRun()
        stepPlayingUntilScore(engine, targetScore = 99)
        engine.collectPowerUp(PowerUpType.BERSERKER)
        val o = Obstacle(engine.config, 400f, 400f)
        o.x = engine.player.x - o.width / 2f + 10f
        o.refreshRects()
        engine.obstacles.clear()
        engine.obstacles.add(o)

        engine.player.vy = 0f
        engine.player.y = 400f
        engine.update(dt)

        assertEquals(GamePhase.BOSS_INTRO, engine.phase)
        assertTrue("Obstacles must stay cleared after boss intro trigger", engine.obstacles.isEmpty())
    }
}
