package com.renfliestudios.renflies.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.renfliestudios.renflies.data.BattlePass
import com.renfliestudios.renflies.data.BirdEmote
import com.renfliestudios.renflies.data.BirdSkin
import com.renfliestudios.renflies.data.Cosmetics
import com.renfliestudios.renflies.data.ProgressStore
import com.renfliestudios.renflies.data.ProgressUpdater
import com.renfliestudios.renflies.game.Boss
import com.renfliestudios.renflies.game.Bullet
import com.renfliestudios.renflies.game.DifficultyManager
import com.renfliestudios.renflies.game.ExtraLifePickup
import com.renfliestudios.renflies.game.GameEngine
import com.renfliestudios.renflies.game.GamePhase
import com.renfliestudios.renflies.game.Obstacle
import com.renfliestudios.renflies.game.PowerUp
import com.renfliestudios.renflies.game.PowerUpType
import com.renfliestudios.renflies.game.audio.AudioFeedback
import com.renfliestudios.renflies.ui.theme.AccentCyan
import com.renfliestudios.renflies.ui.theme.AccentGreen
import com.renfliestudios.renflies.ui.theme.AccentOrange
import com.renfliestudios.renflies.ui.theme.AccentPurple
import com.renfliestudios.renflies.ui.theme.AccentRed
import com.renfliestudios.renflies.ui.theme.AccentYellow
import com.renfliestudios.renflies.ui.theme.ComicPaper
import com.renfliestudios.renflies.ui.theme.InkBlack
import com.renfliestudios.renflies.ui.theme.PanelBlue
import kotlinx.coroutines.isActive
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight visual FX containers owned by the UI layer so the pure-Kotlin
 * engine remains completely free of rendering state.
 */
private class ComicParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var radius: Float,
    var life: Float,
    val maxLife: Float,
    val color: Color,
    val star: Boolean = false
)

private class ComicCallout(
    var x: Float,
    var y: Float,
    val text: String,
    val bgColor: Color,
    val textColor: Color,
    var life: Float,
    val maxLife: Float,
    val rotation: Float
)

private class GameVfxState {
    val particles = ArrayList<ComicParticle>(64)
    val callouts = ArrayList<ComicCallout>(16)
    var scrollDistance = 0f
    var worldTime = 0f
    var shakeTimer = 0f
    var shakeStrength = 0f

    fun update(dt: Float, scrollingSpeed: Float) {
        worldTime += dt
        scrollDistance += scrollingSpeed * dt
        if (shakeTimer > 0f) shakeTimer = (shakeTimer - dt).coerceAtLeast(0f)

        val pit = particles.iterator()
        while (pit.hasNext()) {
            val p = pit.next()
            p.life -= dt
            if (p.life <= 0f) {
                pit.remove()
                continue
            }
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.vy += 420f * dt
        }

        val cit = callouts.iterator()
        while (cit.hasNext()) {
            val c = cit.next()
            c.life -= dt
            if (c.life <= 0f) {
                cit.remove()
                continue
            }
            c.y -= 55f * dt
        }
    }

    fun handleEvent(kind: GameEngine.ComicEventKind, x: Float, y: Float, label: String, skin: BirdSkin) {
        when (kind) {
            GameEngine.ComicEventKind.FLAP -> {
                val featherColor = Color(skin.wingHex)
                repeat(3) {
                    val angle = Random.nextFloat() * Math.PI.toFloat() * 0.7f + 2.2f
                    val spd = 80f + Random.nextFloat() * 110f
                    particles.add(
                        ComicParticle(
                            x = x - 18f,
                            y = y + 6f,
                            vx = cos(angle) * spd,
                            vy = sin(angle) * spd,
                            radius = 5f + Random.nextFloat() * 4f,
                            life = 0.35f,
                            maxLife = 0.35f,
                            color = if (it == 0) Color(skin.bodyHighlightHex) else featherColor
                        )
                    )
                }
            }
            GameEngine.ComicEventKind.POWERUP -> {
                spawnBurst(x, y, AccentYellow, 10, 220f, star = true)
                if (label.isNotBlank()) addCallout(x, y - 16f, label, AccentYellow, InkBlack)
            }
            GameEngine.ComicEventKind.SHIELD_BREAK -> {
                spawnBurst(x, y, AccentCyan, 14, 290f, star = true)
                triggerShake(0.18f, 9f)
                addCallout(x + 12f, y - 28f, label.ifBlank { "BLOCKED!" }, AccentCyan, InkBlack)
            }
            GameEngine.ComicEventKind.BERSERK_ABSORB -> {
                spawnBurst(x, y, AccentRed, 5, 160f, star = true)
                if (Random.nextFloat() < 0.35f) {
                    addCallout(x, y - 12f, "ZAP!", AccentRed, Color.White, maxLife = 0.45f)
                }
            }
            GameEngine.ComicEventKind.SCORE -> {
                spawnBurst(x, y, AccentOrange, 9, 210f, star = true)
                if (label.isNotBlank()) addCallout(x, y - 20f, label, AccentOrange, InkBlack, maxLife = 0.55f)
            }
            GameEngine.ComicEventKind.BOSS_HIT -> {
                val isCrit = label == "CRIT!"
                spawnBurst(x, y, if (isCrit) AccentRed else AccentYellow, if (isCrit) 12 else 7, 250f, star = true)
                triggerShake(0.08f, if (isCrit) 7f else 4f)
                addCallout(x, y - 18f, label, if (isCrit) AccentRed else AccentYellow, if (isCrit) Color.White else InkBlack, maxLife = 0.5f)
            }
            GameEngine.ComicEventKind.BOSS_SHIELD_BREAK -> {
                spawnBurst(x, y, AccentCyan, 20, 340f, star = true)
                triggerShake(0.28f, 12f)
                addCallout(x, y - 28f, "SHATTER!", AccentCyan, InkBlack, maxLife = 0.9f)
            }
            GameEngine.ComicEventKind.BOSS_CLEAR -> {
                spawnBurst(x, y, AccentYellow, 28, 380f, star = true)
                spawnBurst(x, y, AccentOrange, 18, 280f, star = false)
                triggerShake(0.35f, 14f)
                addCallout(x, y - 24f, "KO!", AccentYellow, InkBlack, maxLife = 1.1f)
            }
            GameEngine.ComicEventKind.SPEED_CLEAR -> {
                spawnBurst(x, y, Color.White, 16, 300f, star = true)
                addCallout(x + 20f, y - 30f, "WHOOSH!", AccentYellow, InkBlack, maxLife = 0.65f)
            }
            GameEngine.ComicEventKind.STAGGER -> {
                spawnBurst(x, y, AccentOrange, 12, 240f, star = true)
                triggerShake(0.16f, 8f)
                addCallout(x, y - 28f, label.ifBlank { "STAGGER!" }, AccentOrange, InkBlack, maxLife = 0.65f)
            }
            GameEngine.ComicEventKind.BOING -> {
                spawnBurst(x, y + 18f, AccentGreen, 9, 190f, star = false)
                addCallout(x, y - 22f, label.ifBlank { "BOING!" }, AccentGreen, InkBlack, maxLife = 0.5f)
            }
            GameEngine.ComicEventKind.RESPAWN -> {
                spawnBurst(x, y, AccentCyan, 18, 280f, star = true)
                triggerShake(0.22f, 10f)
                addCallout(x, y - 32f, label.ifBlank { "RESPAWN!" }, AccentCyan, InkBlack, maxLife = 0.85f)
            }
            GameEngine.ComicEventKind.EXTRA_LIFE -> {
                spawnBurst(x, y, Color(0xFFFF4D6D), 16, 260f, star = true)
                addCallout(x, y - 28f, label.ifBlank { "+1 LIFE!" }, Color(0xFFFF4D6D), Color.White, maxLife = 0.8f)
            }
            GameEngine.ComicEventKind.SAFE -> {
                spawnBurst(x, y, AccentGreen, 6, 150f, star = false)
                addCallout(x, y - 22f, label.ifBlank { "SAFE!" }, AccentGreen, InkBlack, maxLife = 0.45f)
            }
        }
        // Keep particle lists bounded even on long intense boss fights.
        if (particles.size > 110) {
            particles.subList(0, particles.size - 110).clear()
        }
        if (callouts.size > 10) {
            callouts.subList(0, callouts.size - 10).clear()
        }
    }

    private fun spawnBurst(x: Float, y: Float, color: Color, count: Int, maxSpeed: Float, star: Boolean) {
        repeat(count) {
            val angle = Random.nextFloat() * (Math.PI.toFloat() * 2f)
            val spd = 70f + Random.nextFloat() * maxSpeed
            val life = 0.28f + Random.nextFloat() * 0.28f
            particles.add(
                ComicParticle(
                    x = x,
                    y = y,
                    vx = cos(angle) * spd,
                    vy = sin(angle) * spd - 40f,
                    radius = 5f + Random.nextFloat() * 8f,
                    life = life,
                    maxLife = life,
                    color = color,
                    star = star && it % 2 == 0
                )
            )
        }
    }

    private fun addCallout(
        x: Float,
        y: Float,
        text: String,
        bg: Color,
        fg: Color,
        maxLife: Float = 0.7f
    ) {
        callouts.add(
            ComicCallout(
                x = x,
                y = y,
                text = text,
                bgColor = bg,
                textColor = fg,
                life = maxLife,
                maxLife = maxLife,
                rotation = (Random.nextFloat() - 0.5f) * 20f
            )
        )
    }

    private fun triggerShake(duration: Float, strength: Float) {
        shakeTimer = maxOf(shakeTimer, duration)
        shakeStrength = maxOf(shakeStrength, strength)
    }

    fun clear() {
        particles.clear()
        callouts.clear()
        shakeTimer = 0f
        shakeStrength = 0f
    }
}

/**
 * The gameplay screen: hosts the delta-time loop, comic-book Canvas renderer
 * (with wearable Battle Pass skins & emotes, particles, action callouts, parallax
 * skyline, detailed pipes & mecha-owl boss), and responsive HUD overlays.
 */
@Composable
fun GameScreen(
    progressStore: ProgressStore,
    audio: AudioFeedback,
    loadout: Map<PowerUpType, Int> = emptyMap(),
    practiceMode: Boolean = false,
    onExitToMenu: () -> Unit
) {
    val bpLevel = BattlePass.levelForXp(progressStore.totalXp)
    val equippedSkin = remember(progressStore.equippedSkinId, bpLevel) {
        Cosmetics.resolveEquippedSkin(progressStore.equippedSkinId, bpLevel)
    }
    val equippedEmote = remember(progressStore.equippedEmoteId, bpLevel) {
        Cosmetics.resolveEquippedEmote(progressStore.equippedEmoteId, bpLevel)
    }

    val vfx = remember { GameVfxState() }
    val textMeasurer = rememberTextMeasurer()

    val engine = remember(loadout, practiceMode) {
        GameEngine(
            initialBestScore = progressStore.bestScore,
            audio = audio,
            onRunEnded = { result -> ProgressUpdater.applyRunResult(progressStore, result) }
        ).also {
            it.onComicEvent = { kind, x, y, label -> vfx.handleEvent(kind, x, y, label, equippedSkin) }
            it.startRun(loadout, practiceMode = practiceMode)
            if (equippedEmote != null) it.triggerEmote(1.5f)
        }
    }

    // Recomposition trigger bumped once per rendered frame.
    var tick by remember { mutableLongStateOf(0L) }

    LaunchedEffect(engine) {
        var lastFrameNanos = androidx.compose.runtime.withFrameNanos { it }
        while (isActive) {
            androidx.compose.runtime.withFrameNanos { now ->
                val dt = ((now - lastFrameNanos) / 1_000_000_000f).coerceAtMost(0.05f)
                lastFrameNanos = now
                engine.update(dt)
                val scroll = when (engine.phase) {
                    GamePhase.MENU, GamePhase.GAME_OVER -> 0f
                    GamePhase.BOSS, GamePhase.BOSS_INTRO, GamePhase.BOSS_CLEAR -> 160f
                    GamePhase.PLAYING -> engine.config.obstacleSpeedFor(engine.score) *
                        DifficultyManager.current.speedMultiplier *
                        (if (engine.isSpeedBoostActive) engine.config.speedBoostMultiplier else 1f)
                }
                vfx.update(dt, scroll)
            }
            tick++
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(engine) {
                // Instant flap on touch-down (not waiting for finger release) so
                // controls stay ultra-snappy across all phases including boss intro.
                detectTapGestures(
                    onPress = {
                        engine.flap()
                        tryAwaitRelease()
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawWorld(engine, vfx, equippedSkin, equippedEmote, textMeasurer, tick)
        }
        Hud(
            engine = engine,
            equippedEmote = equippedEmote,
            onTriggerEmote = { engine.triggerEmote(1.6f) },
            onRetry = {
                vfx.clear()
                engine.startRun(practiceMode = practiceMode)
                if (equippedEmote != null) engine.triggerEmote(1.5f)
            },
            onExitToMenu = onExitToMenu,
            tick = tick
        )
    }
}

// ---------------------------------------------------------------------------
// Comic World Renderer (720 x 1280 virtual coordinate space)
// ---------------------------------------------------------------------------

private const val WORLD_W = 720f
private const val WORLD_H = 1280f
private const val BOUND_EXT = 2000f

private fun DrawScope.drawWorld(
    engine: GameEngine,
    vfx: GameVfxState,
    skin: BirdSkin,
    emote: BirdEmote?,
    textMeasurer: TextMeasurer,
    tick: Long
) {
    val cfg = engine.config
    val scale = min(size.width / WORLD_W, size.height / WORLD_H)
    if (scale <= 0f) return
    val offsetX = (size.width - WORLD_W * scale) / 2f
    val offsetY = (size.height - WORLD_H * scale) / 2f
    val groundScreenY = offsetY + cfg.groundY * scale

    // Subtle micro screen-shake on big comic impacts.
    val shakeX = if (vfx.shakeTimer > 0f) (Random.nextFloat() - 0.5f) * 2f * vfx.shakeStrength else 0f
    val shakeY = if (vfx.shakeTimer > 0f) (Random.nextFloat() - 0.5f) * 2f * vfx.shakeStrength else 0f

    // Full-bleed comic night-city parallax sky across the entire physical screen.
    drawComicSkyBackdrop(
        width = size.width,
        height = size.height,
        groundLineY = groundScreenY,
        scrollOffset = vfx.scrollDistance * scale * 0.45f,
        time = vfx.worldTime
    )

    // Kinetic comic speed-lines during Speed Boost or Boss Intro!
    if (engine.isSpeedBoostActive || engine.phase == GamePhase.BOSS_INTRO) {
        drawComicSpeedLines(
            time = vfx.worldTime,
            color = if (engine.isSpeedBoostActive) AccentYellow else AccentRed
        )
    }

    withTransform({
        scale(scale, scale, pivot = Offset.Zero)
        translate(offsetX / scale + shakeX, offsetY / scale + shakeY)
    }) {
        drawComicGround(cfg.groundY, vfx.scrollDistance)
        for (o in engine.obstacles) drawComicObstacle(o, vfx.worldTime)
        for (p in engine.powerups) drawComicPowerUp(p, vfx.worldTime)
        for (life in engine.extraLives) drawComicExtraLife(life, vfx.worldTime)
        engine.boss?.let { drawComicBoss(it, vfx.worldTime) }
        for (b in engine.bossBullets) drawBossBullet(b, vfx.worldTime)
        for (b in engine.playerBullets) drawPlayerBullet(b, engine.isBerserkActive)
        if (engine.isBerserkActive) drawBerserkField(engine, vfx.worldTime)
        drawPlayerBird(engine, skin, emote, textMeasurer, vfx.worldTime)
        drawParticles(vfx.particles)
        drawCallouts(vfx.callouts, textMeasurer)
    }

    // Speed-up safe expiry flash.
    if (engine.isSpeedFlashing) {
        val alpha = (engine.speedFlashTimer / engine.config.speedFlashDuration).coerceIn(0f, 1f)
        drawRect(Color.White.copy(alpha = alpha * 0.85f), size = size)
    }

    // Subtle red comic vignette pulse during BOSS_INTRO warning.
    if (engine.phase == GamePhase.BOSS_INTRO) {
        val pulse = 0.14f + 0.10f * sin(tick.toFloat() * 0.25f)
        drawRect(
            color = AccentRed.copy(alpha = pulse),
            size = size,
            style = Stroke(width = 28f)
        )
    }
}

private fun DrawScope.drawComicSpeedLines(time: Float, color: Color) {
    val lineCount = 14
    for (i in 0 until lineCount) {
        val y = ((i * 97f + time * 40f) % size.height)
        val len = 120f + (i % 4) * 70f
        val x = size.width - ((time * (1400f + i * 90f) + i * 230f) % (size.width + len))
        drawLine(
            color = color.copy(alpha = 0.22f + (i % 3) * 0.08f),
            start = Offset(x, y),
            end = Offset(x + len, y),
            strokeWidth = 3f + (i % 3) * 2f,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawComicGround(groundY: Float, scrollDistance: Float) {
    // Dirt/street base extending well past viewport bounds.
    drawRect(
        Color(0xFF28423B),
        Offset(-BOUND_EXT, groundY),
        Size(WORLD_W + 2f * BOUND_EXT, WORLD_H - groundY + BOUND_EXT)
    )
    // Bright cel-shaded turf strip.
    drawRect(
        Color(0xFF43A047),
        Offset(-BOUND_EXT, groundY),
        Size(WORLD_W + 2f * BOUND_EXT, 30f)
    )
    drawRect(
        Color(0xFF66BB6A),
        Offset(-BOUND_EXT, groundY),
        Size(WORLD_W + 2f * BOUND_EXT, 10f)
    )
    // Angled comic turf chevrons scrolling with world speed.
    val stripe = 80f
    val shift = ((scrollDistance % stripe) + stripe) % stripe
    var x = -BOUND_EXT - shift
    while (x < WORLD_W + BOUND_EXT) {
        val chevron = Path().apply {
            moveTo(x, groundY + 30f)
            lineTo(x + 22f, groundY + 30f)
            lineTo(x + 40f, groundY)
            lineTo(x + 18f, groundY)
            close()
        }
        drawPath(chevron, Color(0xFF2E7D32))
        // Subtle comic hatch lines in dirt layer.
        drawLine(
            InkBlack.copy(alpha = 0.28f),
            Offset(x + 10f, groundY + 46f),
            Offset(x + 36f, groundY + 46f),
            strokeWidth = 4f,
            cap = StrokeCap.Round
        )
        drawLine(
            InkBlack.copy(alpha = 0.22f),
            Offset(x + 42f, groundY + 72f),
            Offset(x + 62f, groundY + 72f),
            strokeWidth = 3f,
            cap = StrokeCap.Round
        )
        x += stripe
    }
    // Bold comic ink horizon line.
    drawLine(InkBlack, Offset(-BOUND_EXT, groundY), Offset(WORLD_W + BOUND_EXT, groundY), strokeWidth = 6f)
    drawLine(InkBlack, Offset(-BOUND_EXT, groundY + 30f), Offset(WORLD_W + BOUND_EXT, groundY + 30f), strokeWidth = 4f)
}

private fun DrawScope.drawComicObstacle(o: Obstacle, time: Float) {
    val baseColor = if (o.pulled) Color(0xFFE53935) else Color(0xFF43A047)
    val lightColor = if (o.pulled) Color(0xFFFF8A80) else Color(0xFF81C784)
    val darkColor = if (o.pulled) Color(0xFF8E0000) else Color(0xFF1B5E20)
    val capColor = if (o.pulled) Color(0xFFFF5252) else Color(0xFF2E7D32)
    val ink = Stroke(width = 5f, join = StrokeJoin.Round)

    fun drawPipeShaft(left: Float, top: Float, width: Float, height: Float) {
        if (height <= 0f) return
        drawRect(baseColor, Offset(left, top), Size(width, height))
        // Cel-shaded highlight & shadow bands.
        drawRect(lightColor, Offset(left + 10f, top), Size(width * 0.22f, height))
        drawRect(darkColor, Offset(left + width * 0.70f, top), Size(width * 0.30f, height))
        // Specular comic gleam line.
        drawLine(
            Color.White.copy(alpha = 0.45f),
            Offset(left + 18f, top),
            Offset(left + 18f, top + height),
            strokeWidth = 5f
        )
        drawRect(InkBlack, Offset(left, top), Size(width, height), style = ink)
    }

    fun drawPipeCap(left: Float, top: Float, width: Float, height: Float, hazardFlip: Boolean) {
        val capRectTop = Offset(left - 10f, top)
        val capSize = Size(width + 20f, height)
        drawRoundRect(capColor, capRectTop, capSize, CornerRadius(8f, 8f))
        // Highlight lip.
        drawRoundRect(
            lightColor.copy(alpha = 0.7f),
            Offset(capRectTop.x + 8f, capRectTop.y + 5f),
            Size(capSize.width * 0.24f, capSize.height - 10f),
            CornerRadius(4f, 4f)
        )
        // Dark underside band.
        drawRect(
            darkColor.copy(alpha = 0.75f),
            Offset(capRectTop.x + capSize.width * 0.70f, capRectTop.y + 3f),
            Size(capSize.width * 0.28f, capSize.height - 6f)
        )
        // Hazard notch stripe on the lip edge.
        val stripeY = if (hazardFlip) capRectTop.y + 4f else capRectTop.y + capSize.height - 10f
        var sx = capRectTop.x + 12f
        while (sx < capRectTop.x + capSize.width - 16f) {
            drawRect(AccentYellow.copy(alpha = 0.8f), Offset(sx, stripeY), Size(14f, 5f))
            sx += 26f
        }
        // Rivets on corners.
        val rivetPositions = listOf(
            Offset(capRectTop.x + 12f, capRectTop.y + height * 0.5f),
            Offset(capRectTop.x + capSize.width - 12f, capRectTop.y + height * 0.5f)
        )
        for (rp in rivetPositions) {
            drawCircle(InkBlack, 4.5f, rp)
            drawCircle(Color(0xFFB0BEC5), 2.5f, Offset(rp.x - 0.5f, rp.y - 0.5f))
        }
        drawRoundRect(InkBlack, capRectTop, capSize, CornerRadius(8f, 8f), style = ink)
    }

    // Top pipe extends far past top edge for tall aspect ratios.
    drawPipeShaft(o.topRect[0], o.topRect[1] - BOUND_EXT, o.width, o.topRect[3] - o.topRect[1] + BOUND_EXT)
    // Bottom pipe.
    drawPipeShaft(o.bottomRect[0], o.bottomRect[1], o.width, o.bottomRect[3] - o.bottomRect[1])

    // Riveted mouth collars.
    drawPipeCap(o.topRect[0], o.topRect[3] - 38f, o.width, 38f, hazardFlip = false)
    drawPipeCap(o.bottomRect[0], o.bottomRect[1], o.width, 38f, hazardFlip = true)

    // Extra crack lines when grabbed by Berserker vortex!
    if (o.pulled) {
        val jitter = sin(time * 38f) * 3f
        drawLine(AccentYellow, Offset(o.x + 16f + jitter, o.topRect[3] - 58f), Offset(o.x + 48f, o.topRect[3] - 28f), 3.5f)
        drawLine(AccentYellow, Offset(o.x + 48f, o.topRect[3] - 28f), Offset(o.x + 32f, o.topRect[3] - 6f), 3.5f)
    }
}

private fun DrawScope.drawComicPowerUp(p: PowerUp, time: Float) {
    val center = Offset(p.x, p.displayY)
    val pulse = 1f + 0.09f * sin(time * 6f)
    val r = p.radius * pulse
    when (p.type) {
        PowerUpType.SHIELD -> {
            drawComicStarburst(center, r * 1.32f, r * 0.96f, 10, AccentCyan.copy(alpha = 0.85f), InkBlack, 3f, time * 24f)
            drawCircle(Color(0xFF0284C7), r * 0.86f, center)
            drawCircle(InkBlack, r * 0.86f, center, style = Stroke(3.5f))
            // Faceted comic kite shield emblem.
            val shield = Path().apply {
                moveTo(center.x, center.y - r * 0.56f)
                lineTo(center.x + r * 0.48f, center.y - r * 0.34f)
                lineTo(center.x + r * 0.36f, center.y + r * 0.18f)
                lineTo(center.x, center.y + r * 0.60f)
                lineTo(center.x - r * 0.36f, center.y + r * 0.18f)
                lineTo(center.x - r * 0.48f, center.y - r * 0.34f)
                close()
            }
            drawPath(shield, Color.White)
            drawPath(shield, InkBlack, style = Stroke(3.5f, join = StrokeJoin.Round))
            drawLine(AccentCyan, Offset(center.x, center.y - r * 0.4f), Offset(center.x, center.y + r * 0.4f), 4f)
        }
        PowerUpType.SPEED_BOOST -> {
            drawComicStarburst(center, r * 1.36f, r * 0.92f, 8, AccentYellow, InkBlack, 3f, -time * 40f)
            val bolt = Path().apply {
                moveTo(center.x - r * 0.2f, center.y - r * 0.64f)
                lineTo(center.x + r * 0.42f, center.y - r * 0.64f)
                lineTo(center.x + r * 0.04f, center.y - r * 0.08f)
                lineTo(center.x + r * 0.50f, center.y - r * 0.08f)
                lineTo(center.x - r * 0.26f, center.y + r * 0.68f)
                lineTo(center.x - r * 0.02f, center.y + r * 0.08f)
                lineTo(center.x - r * 0.44f, center.y + r * 0.08f)
                close()
            }
            drawPath(bolt, AccentOrange)
            drawPath(bolt, InkBlack, style = Stroke(3.5f, join = StrokeJoin.Round))
        }
        PowerUpType.BERSERKER -> {
            drawComicStarburst(center, r * 1.42f, r * 0.88f, 12, AccentRed, InkBlack, 3.2f, time * 55f)
            drawCircle(Color(0xFF8E0000), r * 0.78f, center)
            drawCircle(InkBlack, r * 0.78f, center, style = Stroke(3.5f))
            // Furious glowing eye-slits.
            val leftEye = Path().apply {
                moveTo(center.x - r * 0.44f, center.y - r * 0.24f)
                lineTo(center.x - r * 0.06f, center.y - r * 0.02f)
                lineTo(center.x - r * 0.36f, center.y + r * 0.14f)
                close()
            }
            val rightEye = Path().apply {
                moveTo(center.x + r * 0.44f, center.y - r * 0.24f)
                lineTo(center.x + r * 0.06f, center.y - r * 0.02f)
                lineTo(center.x + r * 0.36f, center.y + r * 0.14f)
                close()
            }
            drawPath(leftEye, AccentYellow)
            drawPath(rightEye, AccentYellow)
        }
    }
}

private fun DrawScope.drawComicExtraLife(life: ExtraLifePickup, time: Float) {
    val c = Offset(life.x, life.displayY)
    val pulse = 1f + 0.12f * sin(time * 7f)
    val r = life.radius * pulse
    drawComicStarburst(c, r * 1.38f, r * 0.96f, 8, AccentYellow.copy(alpha = 0.85f), InkBlack, 2.6f, time * 30f)
    // Comic heart silhouette.
    val heart = Path().apply {
        moveTo(c.x, c.y + r * 0.72f)
        cubicTo(
            c.x - r * 1.05f, c.y + r * 0.08f,
            c.x - r * 0.95f, c.y - r * 0.82f,
            c.x, c.y - r * 0.30f
        )
        cubicTo(
            c.x + r * 0.95f, c.y - r * 0.82f,
            c.x + r * 1.05f, c.y + r * 0.08f,
            c.x, c.y + r * 0.72f
        )
        close()
    }
    drawPath(heart, Color(0xFFFF4D6D))
    drawPath(heart, InkBlack, style = Stroke(3.6f, join = StrokeJoin.Round))
    drawCircle(Color.White.copy(alpha = 0.85f), r * 0.18f, Offset(c.x - r * 0.28f, c.y - r * 0.22f))
}

private fun DrawScope.drawComicBoss(boss: Boss, time: Float) {
    if (boss.visualState == Boss.BossVisualState.DEFEATED) return
    val center = Offset(boss.x, boss.y)
    val r = boss.radius
    val ink = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val isHit = boss.hitFlashTimer > 0f
    val armorColor = if (isHit) Color.White else Color(0xFF7E22CE)
    val armorDark = if (isHit) Color(0xFFFFCDD2) else Color(0xFF4C1D95)
    val armorLight = if (isHit) Color.White else Color(0xFFC084FC)

    // Twin armored swept mecha-owl wings flapping behind the chassis.
    val wingFlap = sin(time * 7f) * 18f
    for (dir in listOf(-1f, 1f)) {
        val pivot = Offset(center.x + dir * r * 0.45f, center.y - r * 0.15f)
        rotate(degrees = dir * wingFlap, pivot = pivot) {
            val wing = Path().apply {
                moveTo(pivot.x, pivot.y)
                lineTo(pivot.x + dir * r * 1.1f, pivot.y - r * 0.85f)
                lineTo(pivot.x + dir * r * 1.32f, pivot.y - r * 0.1f)
                lineTo(pivot.x + dir * r * 0.92f, pivot.y + r * 0.38f)
                lineTo(pivot.x + dir * r * 0.12f, pivot.y + r * 0.50f)
                close()
            }
            drawPath(wing, armorDark)
            drawPath(wing, InkBlack, style = ink)
            // Wing thruster flame.
            val flameLen = 22f + sin(time * 32f + dir) * 10f
            val flame = Path().apply {
                moveTo(pivot.x + dir * r * 0.45f, pivot.y + r * 0.36f)
                lineTo(pivot.x + dir * r * 0.65f, pivot.y + r * 0.36f + flameLen)
                lineTo(pivot.x + dir * r * 0.88f, pivot.y + r * 0.25f)
                close()
            }
            drawPath(flame, AccentOrange)
            drawPath(flame, InkBlack, style = Stroke(2.5f))
        }
    }

    // Main armored spherical hull.
    drawCircle(armorColor, r, center)
    // Cel-shaded shadow crescent.
    drawArc(
        color = armorDark,
        startAngle = 15f,
        sweepAngle = 150f,
        useCenter = true,
        topLeft = Offset(center.x - r * 0.96f, center.y - r * 0.25f),
        size = Size(r * 1.92f, r * 1.2f)
    )
    // Upper sheen highlight.
    drawArc(
        color = armorLight.copy(alpha = 0.7f),
        startAngle = 205f,
        sweepAngle = 78f,
        useCenter = false,
        topLeft = Offset(center.x - r * 0.78f, center.y - r * 0.82f),
        size = Size(r * 1.48f, r * 1.0f),
        style = Stroke(width = 10f, cap = StrokeCap.Round)
    )
    // Horned owl ear-plates.
    for (dir in listOf(-1f, 1f)) {
        val horn = Path().apply {
            moveTo(center.x + dir * r * 0.40f, center.y - r * 0.72f)
            lineTo(center.x + dir * r * 0.84f, center.y - r * 1.30f)
            lineTo(center.x + dir * r * 0.88f, center.y - r * 0.45f)
            close()
        }
        drawPath(horn, armorDark)
        drawPath(horn, InkBlack, style = ink)
    }
    // Outer ink shell.
    drawCircle(InkBlack, r, center, style = ink)

    // Armor plate seam & rivets.
    drawArc(
        InkBlack.copy(alpha = 0.6f),
        startAngle = 210f,
        sweepAngle = 120f,
        useCenter = false,
        topLeft = Offset(center.x - r * 0.85f, center.y - r * 0.65f),
        size = Size(r * 1.7f, r * 0.85f),
        style = Stroke(3.5f)
    )

    // Glowing angry eyes & angled visor brows.
    val eyeY = center.y - r * 0.16f
    val eyeColor = if (boss.shieldActive) AccentCyan else AccentRed
    for (dir in listOf(-1f, 1f)) {
        val eyeC = Offset(center.x + dir * r * 0.36f, eyeY)
        drawCircle(Color(0xFF1A1025), 16f, eyeC)
        drawCircle(eyeColor, 11f, eyeC)
        drawCircle(Color.White, 4.5f, Offset(eyeC.x - 3f, eyeC.y - 3f))
        // Angled fierce brow plate.
        drawLine(
            InkBlack,
            Offset(eyeC.x - dir * 18f, eyeC.y - 6f),
            Offset(eyeC.x + dir * 20f, eyeC.y - 18f),
            strokeWidth = 7f,
            cap = StrokeCap.Round
        )
    }

    // Iron grille jaw (opens briefly when firing!).
    val jawOpen = if (boss.fireFlashTimer > 0f) 10f else 0f
    val jawRect = Offset(center.x - 30f, center.y + r * 0.30f)
    val jawSize = Size(60f, 18f + jawOpen)
    drawRoundRect(Color(0xFF1A1025), jawRect, jawSize, CornerRadius(6f, 6f))
    if (boss.fireFlashTimer > 0f) {
        drawRoundRect(AccentYellow, Offset(jawRect.x + 6f, jawRect.y + 5f), Size(jawSize.width - 12f, jawSize.height - 10f), CornerRadius(3f, 3f))
    } else {
        for (i in 0..3) {
            val tx = jawRect.x + 12f + i * 12f
            drawLine(Color(0xFFE2E8F0), Offset(tx, jawRect.y + 3f), Offset(tx, jawRect.y + jawSize.height - 3f), 3f)
        }
    }
    drawRoundRect(InkBlack, jawRect, jawSize, CornerRadius(6f, 6f), style = Stroke(3.5f))

    // Shield energy ring (flickers warningly in its final 1.2s before shatter!).
    if (boss.shieldActive) {
        val flickering = boss.shieldTimer < 1.2f && sin(time * 36f) > 0.2f
        val alpha = if (flickering) 0.3f else 0.72f + 0.2f * sin(time * 10f)
        rotate(degrees = time * 42f, pivot = center) {
            drawCircle(AccentCyan.copy(alpha = alpha * 0.16f), r + 18f, center)
            for (i in 0 until 6) {
                drawArc(
                    color = AccentCyan.copy(alpha = alpha),
                    startAngle = i * 60f + 8f,
                    sweepAngle = 44f,
                    useCenter = false,
                    topLeft = Offset(center.x - (r + 18f), center.y - (r + 18f)),
                    size = Size((r + 18f) * 2f, (r + 18f) * 2f),
                    style = Stroke(width = 8f, cap = StrokeCap.Round)
                )
            }
            drawCircle(InkBlack.copy(alpha = 0.55f), r + 24f, center, style = Stroke(2.5f))
        }
    }
}

private fun DrawScope.drawBossBullet(b: Bullet, time: Float) {
    val c = Offset(b.x, b.y)
    drawComicStarburst(c, b.radius * 1.45f, b.radius * 0.9f, 6, AccentRed, InkBlack, 2.5f, time * 180f)
    drawCircle(Color(0xFFFFE57F), b.radius * 0.52f, c)
}

private fun DrawScope.drawPlayerBullet(b: Bullet, empowered: Boolean) {
    val c = Offset(b.x, b.y)
    val mainColor = if (empowered) AccentRed else AccentYellow
    val coreColor = if (empowered) AccentYellow else Color.White
    // Comic motion streak.
    drawLine(
        mainColor.copy(alpha = 0.65f),
        Offset(c.x - b.vx * 0.03f, c.y - b.vy * 0.03f),
        c,
        strokeWidth = b.radius * 1.1f,
        cap = StrokeCap.Round
    )
    drawCircle(mainColor, b.radius, c)
    drawCircle(InkBlack, b.radius, c, style = Stroke(3f))
    drawCircle(coreColor, b.radius * 0.45f, c)
}

private fun DrawScope.drawPlayerBird(
    engine: GameEngine,
    skin: BirdSkin,
    emote: BirdEmote?,
    textMeasurer: TextMeasurer,
    time: Float
) {
    val p = engine.player
    val center = Offset(p.x, p.y)
    val r = p.radius

    // Blazing Speed Boost afterimages behind the bird.
    if (engine.isSpeedBoostActive) {
        val fading = engine.speedBoostTimer < 1.0f && sin(time * 28f) > 0f
        if (!fading) {
            for (i in 1..3) {
                drawCircle(
                    AccentYellow.copy(alpha = 0.30f / i),
                    r * (1f - i * 0.16f),
                    Offset(center.x - i * 26f, center.y)
                )
            }
        }
    }

    // Dynamic pitch tilt based on vertical velocity + stagger wobble.
    val staggerWobble = if (p.isStaggered) sin(time * 42f) * 18f else 0f
    val tilt = (p.vy * 0.055f + staggerWobble).coerceIn(-38f, 46f)
    val flapPhase = time * (if (engine.isSpeedBoostActive) 20f else 13f)
    val determined = engine.phase == GamePhase.BOSS || engine.isBerserkActive

    // Elastic Jello squash-and-stretch on Practice Mode floor/ceiling bounce!
    var scaleX = 1f
    var scaleY = 1f
    if (p.isJelloBouncing) {
        val ratio = (p.jelloTimer / engine.config.jelloDuration).coerceIn(0f, 1f)
        val wobble = sin((1f - ratio) * 20f) * ratio * 0.36f
        scaleX = (1f + wobble).coerceIn(0.68f, 1.42f)
        scaleY = (1f - wobble).coerceIn(0.68f, 1.42f)
    }

    // Post-hit invulnerability flicker.
    val skipBlink = p.invulnTimer > 0f && sin(time * 32f) > 0.35f
    if (!skipBlink) {
        withTransform({
            scale(scaleX, scaleY, pivot = center)
        }) {
            drawComicBird(
                center = center,
                radius = r,
                skin = skin,
                flapPhase = flapPhase,
                tiltDegrees = tilt,
                determined = determined,
                inkWidth = 3.8f
            )
        }
    }

    // Stacking comic shield rings (one segmented ring per active stack!).
    if (p.hasShield) {
        val alpha = 0.65f + 0.25f * sin(time * 10f)
        for (i in 0 until p.shieldStacks) {
            val sr = r + 10f + i * 6f
            drawCircle(InkBlack.copy(alpha = 0.45f), sr + 2f, center, style = Stroke(3f))
            drawCircle(AccentCyan.copy(alpha = alpha), sr, center, style = Stroke(4.5f))
        }
    }

    // Equipped Battle Pass Emote speech bubble above the bird!
    if (engine.isEmoteVisible && emote != null) {
        val alpha = (engine.emoteTimer / 0.35f).coerceIn(0f, 1f)
        drawComicEmoteBubble(center, r, emote, textMeasurer, alpha)
    }
}

private fun DrawScope.drawComicEmoteBubble(
    birdCenter: Offset,
    birdRadius: Float,
    emote: BirdEmote,
    textMeasurer: TextMeasurer,
    alpha: Float
) {
    val style = TextStyle(
        color = Color(emote.textHex).copy(alpha = alpha),
        fontSize = 18.sp,
        fontWeight = FontWeight.Black
    )
    val measured = textMeasurer.measure(emote.callout, style = style)
    val bw = measured.size.width + 26f
    val bh = measured.size.height + 16f
    val bx = (birdCenter.x - bw * 0.2f).coerceIn(16f, WORLD_W - bw - 16f)
    val by = (birdCenter.y - birdRadius - bh - 24f).coerceAtLeast(16f)

    // Pointer tail.
    val tail = Path().apply {
        moveTo(bx + 18f, by + bh - 2f)
        lineTo(bx + 10f, by + bh + 16f)
        lineTo(bx + 34f, by + bh - 2f)
        close()
    }
    // Offset ink shadow.
    drawRoundRect(
        InkBlack.copy(alpha = alpha),
        Offset(bx + 4f, by + 4f),
        Size(bw, bh),
        CornerRadius(14f, 14f)
    )
    drawPath(tail, Color(emote.bubbleHex).copy(alpha = alpha))
    drawPath(tail, InkBlack.copy(alpha = alpha), style = Stroke(3.5f, join = StrokeJoin.Round))
    drawRoundRect(
        Color(emote.bubbleHex).copy(alpha = alpha),
        Offset(bx, by),
        Size(bw, bh),
        CornerRadius(14f, 14f)
    )
    drawRoundRect(
        InkBlack.copy(alpha = alpha),
        Offset(bx, by),
        Size(bw, bh),
        CornerRadius(14f, 14f),
        style = Stroke(3.5f)
    )
    drawText(measured, topLeft = Offset(bx + 13f, by + 8f))
}

private fun DrawScope.drawBerserkField(engine: GameEngine, time: Float) {
    val p = engine.player
    val center = Offset(p.x, p.y)
    val radius = engine.config.berserkFieldRadius
    val angle = (time * 130f) % 360f
    rotate(degrees = angle, pivot = center) {
        drawCircle(AccentRed.copy(alpha = 0.14f), radius, center)
        for (i in 0 until 8) {
            rotate(degrees = i * 45f, pivot = center) {
                drawArc(
                    color = AccentRed.copy(alpha = 0.72f),
                    startAngle = 0f,
                    sweepAngle = 24f,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2f, radius * 2f),
                    style = Stroke(8f, cap = StrokeCap.Round)
                )
            }
        }
    }
    drawCircle(InkBlack.copy(alpha = 0.55f), radius + 3f, center, style = Stroke(4f))
    drawCircle(AccentYellow.copy(alpha = 0.65f), radius - 4f, center, style = Stroke(2.5f))
}

private fun DrawScope.drawParticles(particles: List<ComicParticle>) {
    for (p in particles) {
        val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
        val c = Offset(p.x, p.y)
        val r = p.radius * (0.5f + 0.5f * alpha)
        if (p.star) {
            drawComicSpark(c, r * 1.4f, p.color.copy(alpha = alpha))
        } else {
            drawCircle(p.color.copy(alpha = alpha), r, c)
            drawCircle(InkBlack.copy(alpha = alpha * 0.7f), r, c, style = Stroke(1.8f))
        }
    }
}

private fun DrawScope.drawCallouts(callouts: List<ComicCallout>, textMeasurer: TextMeasurer) {
    for (c in callouts) {
        val alpha = (c.life / c.maxLife).coerceIn(0f, 1f)
        val scalePop = if (c.life > c.maxLife * 0.75f) 1.25f else 1f
        val style = TextStyle(
            color = c.textColor.copy(alpha = alpha),
            fontSize = 20.sp,
            fontWeight = FontWeight.Black
        )
        val measured = textMeasurer.measure(c.text, style = style)
        val bw = measured.size.width + 20f
        val bh = measured.size.height + 10f
        val center = Offset(c.x, c.y)
        withTransform({
            rotate(degrees = c.rotation, pivot = center)
            scale(scalePop, scalePop, pivot = center)
        }) {
            drawRoundRect(
                InkBlack.copy(alpha = alpha),
                Offset(center.x - bw / 2f + 3f, center.y - bh / 2f + 3f),
                Size(bw, bh),
                CornerRadius(10f, 10f)
            )
            drawRoundRect(
                c.bgColor.copy(alpha = alpha),
                Offset(center.x - bw / 2f, center.y - bh / 2f),
                Size(bw, bh),
                CornerRadius(10f, 10f)
            )
            drawRoundRect(
                InkBlack.copy(alpha = alpha),
                Offset(center.x - bw / 2f, center.y - bh / 2f),
                Size(bw, bh),
                CornerRadius(10f, 10f),
                style = Stroke(3f)
            )
            drawText(
                measured,
                topLeft = Offset(center.x - measured.size.width / 2f, center.y - measured.size.height / 2f)
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Comic HUD Overlays
// ---------------------------------------------------------------------------

@Composable
private fun Hud(
    engine: GameEngine,
    equippedEmote: BirdEmote?,
    onTriggerEmote: () -> Unit,
    onRetry: () -> Unit,
    onExitToMenu: () -> Unit,
    tick: Long
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Top-left: comic score plaque + lives counter.
        Column(
            modifier = Modifier.padding(top = 20.dp, start = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ComicPanel(
                containerColor = PanelBlue.copy(alpha = 0.92f),
                borderWidth = 3.dp,
                shadowOffset = 4.dp,
                cornerRadius = 12.dp,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Column {
                    Text(
                        text = engine.score.toString(),
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Black,
                        color = AccentYellow,
                        lineHeight = 40.sp
                    )
                    Text(
                        text = if (engine.isPracticeMode) {
                            "PRACTICE · NO GAME OVER"
                        } else {
                            "BEST ${engine.bestScore} · ${DifficultyManager.current.displayName}"
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (engine.isPracticeMode) AccentGreen else ComicPaper
                    )
                }
            }
            // Dedicated Life Counter plaque.
            val livesText = when {
                engine.isPracticeMode -> "♥ JELLO SAFE"
                engine.hasInfiniteLives -> "LIVES: ∞"
                else -> buildString {
                    val filled = engine.lives.coerceIn(0, engine.maxLives)
                    repeat(filled) { append("♥ ") }
                    repeat((engine.maxLives - filled).coerceAtLeast(0)) { append("♡ ") }
                    append("($filled/${engine.maxLives})")
                }
            }
            ComicPanel(
                containerColor = if (engine.isPracticeMode) AccentGreen else Color(0xFFFF4D6D),
                borderWidth = 2.5.dp,
                shadowOffset = 3.dp,
                cornerRadius = 10.dp,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = livesText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    color = if (engine.isPracticeMode) InkBlack else Color.White
                )
            }
        }

        // Top-right: next boss milestone badge + quick emote button + Practice EXIT button.
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 20.dp, end = 16.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ComicPanel(
                containerColor = AccentPurple,
                borderWidth = 2.5.dp,
                shadowOffset = 3.dp,
                cornerRadius = 10.dp,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = "BOSS AT ${engine.nextBossMilestone}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    color = InkBlack
                )
            }
            if (equippedEmote != null && engine.phase != GamePhase.GAME_OVER) {
                ComicActionButton(
                    text = "EMOTE",
                    onClick = onTriggerEmote,
                    containerColor = Color(equippedEmote.bubbleHex),
                    contentColor = Color(equippedEmote.textHex),
                    fontSize = 11.sp,
                    cornerRadius = 10.dp,
                    shadowOffset = 3.dp,
                    borderWidth = 2.5.dp,
                    padding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                )
            }
            if (engine.isPracticeMode && engine.phase != GamePhase.GAME_OVER) {
                ComicActionButton(
                    text = "EXIT",
                    onClick = onExitToMenu,
                    containerColor = AccentRed,
                    contentColor = Color.White,
                    fontSize = 11.sp,
                    cornerRadius = 10.dp,
                    shadowOffset = 3.dp,
                    borderWidth = 2.5.dp,
                    padding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        // Active power-ups stack (supports simultaneous active effects!).
        val hasAnyPowerup = engine.player.hasShield || engine.isSpeedBoostActive || engine.isBerserkActive
        if (hasAnyPowerup && engine.phase != GamePhase.GAME_OVER) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (engine.player.hasShield) {
                    val weightPct = (engine.player.shieldStacks * engine.config.shieldWeightModifier * 100f).toInt()
                    PowerupHudChip(
                        label = "SHIELD ×${engine.player.shieldStacks} (+${weightPct}% WT)",
                        color = AccentCyan
                    )
                }
                if (engine.isSpeedBoostActive) {
                    val suffix = if (engine.phase == GamePhase.BOSS) " · RAPID FIRE" else ""
                    PowerupHudChip(
                        label = "SPEED ${"%.1f".format(engine.speedBoostTimer)}s$suffix",
                        color = AccentYellow
                    )
                }
                if (engine.isBerserkActive) {
                    val suffix = if (engine.phase == GamePhase.BOSS) " · 2X DMG" else ""
                    PowerupHudChip(
                        label = "BERSERK ${"%.1f".format(engine.berserkTimer)}s$suffix",
                        color = AccentRed,
                        textColor = Color.White
                    )
                }
            }
        }

        // Boss health bar & shield status.
        engine.boss?.let { boss ->
            if (boss.visualState == Boss.BossVisualState.FIGHTING ||
                boss.visualState == Boss.BossVisualState.ENTERING
            ) {
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 122.dp)
                        .fillMaxWidth(0.74f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ComicPanel(
                        containerColor = PanelBlue.copy(alpha = 0.94f),
                        borderWidth = 3.dp,
                        shadowOffset = 4.dp,
                        cornerRadius = 12.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = boss.name,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Black,
                                    color = AccentYellow
                                )
                                Text(
                                    text = "${boss.hp}/${boss.maxHp} HP · ${"%.0f".format(boss.encounterTimer)}s",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ComicPaper
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(14.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(InkBlack)
                                    .border(2.dp, InkBlack, RoundedCornerShape(7.dp))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((boss.hp.toFloat() / boss.maxHp).coerceIn(0f, 1f))
                                        .height(14.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(
                                            Brush.horizontalGradient(listOf(AccentRed, AccentOrange))
                                        )
                                )
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = if (boss.shieldActive)
                                    "SHIELD ${"%.1f".format(boss.shieldTimer)}s · TAP TO DODGE & FLY"
                                else "SHIELD DOWN! TAP TO FIRE!",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                color = if (boss.shieldActive) AccentCyan else AccentGreen
                            )
                        }
                    }
                }
            }
        }

        BossMessages(engine, tick)
        GameOverOverlay(engine, onRetry, onExitToMenu)

        // Practice Mode: 3 interactive toggles to spawn power-ups for testing.
        if (engine.isPracticeMode && engine.phase != GamePhase.GAME_OVER) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 18.dp, start = 12.dp, end = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "SPAWN POWER-UPS (TAP TO TOGGLE)",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    color = ComicPaper
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PowerUpType.values().forEach { type ->
                        val enabled = engine.isPracticePowerUpEnabled(type)
                        val activeColor = when (type) {
                            PowerUpType.SHIELD -> AccentCyan
                            PowerUpType.SPEED_BOOST -> AccentYellow
                            PowerUpType.BERSERKER -> AccentRed
                        }
                        val shortName = when (type) {
                            PowerUpType.SHIELD -> "SHIELD"
                            PowerUpType.SPEED_BOOST -> "SPEED"
                            PowerUpType.BERSERKER -> "BERSERK"
                        }
                        ComicActionButton(
                            text = if (enabled) "$shortName: ON" else "$shortName: OFF",
                            onClick = { engine.togglePracticePowerUp(type) },
                            containerColor = if (enabled) activeColor else PanelBlue,
                            contentColor = if (enabled && type != PowerUpType.BERSERKER) InkBlack else Color.White,
                            fontSize = 11.sp,
                            cornerRadius = 12.dp,
                            shadowOffset = 3.dp,
                            padding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        } else {
            // Stored single-use loadout charges: tap to trigger mid-run.
            val storedTypes = PowerUpType.values().filter { engine.storedPowerupCount(it) > 0 }
            if (storedTypes.isNotEmpty() && engine.phase != GamePhase.GAME_OVER) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    storedTypes.forEach { type ->
                        val bg = when (type) {
                            PowerUpType.SHIELD -> AccentCyan
                            PowerUpType.SPEED_BOOST -> AccentYellow
                            PowerUpType.BERSERKER -> AccentRed
                        }
                        val fg = if (type == PowerUpType.BERSERKER) Color.White else InkBlack
                        ComicActionButton(
                            text = "${type.displayName} ×${engine.storedPowerupCount(type)}",
                            onClick = { engine.useStoredPowerUp(type) },
                            containerColor = bg,
                            contentColor = fg,
                            fontSize = 12.sp,
                            cornerRadius = 12.dp,
                            shadowOffset = 3.dp,
                            padding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PowerupHudChip(
    label: String,
    color: Color,
    textColor: Color = InkBlack
) {
    ComicPanel(
        containerColor = color,
        borderWidth = 2.dp,
        shadowOffset = 2.dp,
        cornerRadius = 9.dp,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 3.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            color = textColor
        )
    }
}

@Composable
private fun BoxScope.BossMessages(engine: GameEngine, tick: Long) {
    // Upper-arena comic banner (NEVER covers the bird or steals control!).
    if (engine.phase == GamePhase.BOSS_INTRO) {
        val pulse = 0.85f + 0.15f * sin(tick.toFloat() * 0.35f)
        ComicPanel(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 122.dp),
            containerColor = AccentRed.copy(alpha = pulse),
            borderWidth = 3.dp,
            shadowOffset = 5.dp,
            cornerRadius = 14.dp,
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "⚠ BOSS INCOMING! ⚠",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black,
                    color = ComicPaper,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "KEEP FLAPPING · TAP TO CONTROL",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = AccentYellow
                )
            }
        }
    }

    if (engine.phase == GamePhase.BOSS_CLEAR) {
        val defeated = engine.bossClearMessage.startsWith("BOSS CLEARED")
        ComicPanel(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 122.dp),
            containerColor = if (defeated) AccentGreen else AccentYellow,
            borderWidth = 3.dp,
            shadowOffset = 5.dp,
            cornerRadius = 14.dp,
            contentPadding = PaddingValues(horizontal = 22.dp, vertical = 10.dp)
        ) {
            Text(
                text = engine.bossClearMessage,
                fontSize = 22.sp,
                fontWeight = FontWeight.Black,
                color = InkBlack,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun GameOverOverlay(
    engine: GameEngine,
    onRetry: () -> Unit,
    onExitToMenu: () -> Unit
) {
    if (engine.phase != GamePhase.GAME_OVER) return
    val result = engine.lastRunResult
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(InkBlack.copy(alpha = 0.72f)),
        contentAlignment = Alignment.Center
    ) {
        ComicPanel(
            containerColor = PanelBlue,
            borderColor = InkBlack,
            borderWidth = 4.dp,
            shadowOffset = 7.dp,
            cornerRadius = 20.dp,
            contentPadding = PaddingValues(horizontal = 28.dp, vertical = 26.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(260.dp)
            ) {
                Text(
                    text = "GAME OVER!",
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Black,
                    color = AccentRed
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "SCORE: ${result?.score ?: 0}",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Black,
                    color = ComicPaper
                )
                Text(
                    text = "BEST: ${result?.bestScore ?: engine.bestScore}" +
                        if (result?.newBest == true) "  ★ NEW!" else "",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = AccentYellow
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "+${result?.xpEarned ?: 0} XP  ·  BOSSES KO: ${result?.bossesDefeated ?: 0}",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = AccentGreen
                )
                Spacer(Modifier.height(22.dp))
                ComicActionButton(
                    text = "RETRY",
                    onClick = onRetry,
                    containerColor = AccentYellow,
                    contentColor = InkBlack,
                    fontSize = 20.sp,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                ComicActionButton(
                    text = "MAIN MENU",
                    onClick = onExitToMenu,
                    containerColor = AccentCyan,
                    contentColor = InkBlack,
                    fontSize = 16.sp,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
