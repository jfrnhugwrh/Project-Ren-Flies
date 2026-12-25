package com.renfliestudios.renflies.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.renfliestudios.renflies.data.BirdAccessory
import com.renfliestudios.renflies.data.BirdEmote
import com.renfliestudios.renflies.data.BirdSkin
import com.renfliestudios.renflies.ui.theme.DuskIndigo
import com.renfliestudios.renflies.ui.theme.DuskViolet
import com.renfliestudios.renflies.ui.theme.HorizonAmber
import com.renfliestudios.renflies.ui.theme.InkBlack
import com.renfliestudios.renflies.ui.theme.NightBlue
import com.renfliestudios.renflies.ui.theme.PanelBlue
import kotlin.math.cos
import kotlin.math.sin

// ---------------------------------------------------------------------------
// Comic UI primitives: hard offset ink shadows + thick dark borders.
// ---------------------------------------------------------------------------

@Composable
fun ComicCard(
    modifier: Modifier = Modifier,
    containerColor: Color = PanelBlue,
    borderColor: Color = InkBlack,
    shadowColor: Color = InkBlack,
    cornerRadius: Dp = 14.dp,
    borderWidth: Dp = 3.dp,
    shadowOffset: Dp = 4.dp,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = shadowOffset, y = shadowOffset)
                .clip(shape)
                .background(shadowColor)
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(shape)
                .background(containerColor)
                .border(borderWidth, borderColor, shape)
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun ComicPanel(
    modifier: Modifier = Modifier,
    containerColor: Color = PanelBlue,
    borderColor: Color = InkBlack,
    shadowColor: Color = InkBlack,
    cornerRadius: Dp = 14.dp,
    borderWidth: Dp = 3.dp,
    shadowOffset: Dp = 4.dp,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    content: @Composable BoxScope.() -> Unit
) {
    // Wrap-content version (does not force matchParentSize on child content).
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .padding(end = shadowOffset, bottom = shadowOffset),
        propagateMinConstraints = true
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = shadowOffset, y = shadowOffset)
                .clip(shape)
                .background(shadowColor)
        )
        Box(
            modifier = Modifier
                .clip(shape)
                .background(containerColor)
                .border(borderWidth, borderColor, shape)
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun ComicActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color,
    contentColor: Color = InkBlack,
    enabled: Boolean = true,
    fontSize: TextUnit = 16.sp,
    cornerRadius: Dp = 14.dp,
    shadowOffset: Dp = 4.dp,
    borderWidth: Dp = 3.dp,
    padding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
) {
    val shape = RoundedCornerShape(cornerRadius)
    val bg = if (enabled) containerColor else Color(0xFF3E465E)
    val fg = if (enabled) contentColor else Color(0xFF98A3BC)
    Box(
        modifier = modifier
            .padding(end = shadowOffset, bottom = shadowOffset),
        propagateMinConstraints = true
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = shadowOffset, y = shadowOffset)
                .clip(shape)
                .background(InkBlack)
        )
        Box(
            modifier = Modifier
                .clip(shape)
                .background(bg)
                .border(borderWidth, InkBlack, shape)
                .clickable(enabled = enabled, onClick = onClick)
                .padding(padding),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                fontSize = fontSize,
                fontWeight = FontWeight.Black,
                color = fg,
                letterSpacing = 0.6.sp
            )
        }
    }
}

@Composable
fun ComicSkyBackground(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        drawComicSkyBackdrop(
            width = size.width,
            height = size.height,
            groundLineY = size.height * 0.88f,
            scrollOffset = 0f,
            time = 0f
        )
    }
}

@Composable
fun ComicBirdPreview(
    skin: BirdSkin,
    modifier: Modifier = Modifier,
    flapPhase: Float = 0f,
    determined: Boolean = false,
    emote: BirdEmote? = null
) {
    Canvas(modifier = modifier) {
        val radius = (minOf(size.width, size.height) * 0.30f).coerceAtLeast(8f)
        val center = Offset(size.width * 0.5f, size.height * (if (emote != null) 0.58f else 0.52f))
        drawComicBird(
            center = center,
            radius = radius,
            skin = skin,
            flapPhase = flapPhase,
            tiltDegrees = -6f,
            determined = determined,
            inkWidth = (radius * 0.13f).coerceAtLeast(1.8f)
        )
    }
}

// ---------------------------------------------------------------------------
// Detailed Comic Sky, Halftone & Parallax Background
// ---------------------------------------------------------------------------

fun DrawScope.drawComicSkyBackdrop(
    width: Float,
    height: Float,
    groundLineY: Float,
    scrollOffset: Float,
    time: Float
) {
    // Rich dusk-to-midnight comic gradient.
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(NightBlue, DuskIndigo, DuskViolet, HorizonAmber.copy(alpha = 0.85f)),
            startY = 0f,
            endY = groundLineY
        ),
        size = Size(width, height)
    )

    // Stylized halftone comic print dot pattern across upper sky.
    val dotSpacing = (width / 22f).coerceIn(22f, 42f)
    val dotRows = ((groundLineY * 0.55f) / dotSpacing).toInt()
    val dotCols = (width / dotSpacing).toInt() + 1
    for (row in 0..dotRows) {
        val fade = 1f - (row.toFloat() / (dotRows + 1f))
        val r = (dotSpacing * 0.14f) * fade
        if (r < 0.8f) continue
        val offsetX = if (row % 2 == 0) 0f else dotSpacing * 0.5f
        for (col in -1..dotCols) {
            drawCircle(
                color = Color(0xFF8AB4F8).copy(alpha = 0.08f * fade),
                radius = r,
                center = Offset(col * dotSpacing + offsetX, row * dotSpacing + dotSpacing * 0.5f)
            )
        }
    }

    // Crisp comic crescent moon with glow ring.
    val moonCenter = Offset(width * 0.80f, height * 0.15f)
    val moonR = (minOf(width, height) * 0.075f).coerceIn(24f, 64f)
    drawCircle(Color(0xFFFFF59D).copy(alpha = 0.14f), moonR * 1.9f, moonCenter)
    drawCircle(Color(0xFFFFF59D).copy(alpha = 0.25f), moonR * 1.4f, moonCenter)
    drawCircle(Color(0xFFFFF3C4), moonR, moonCenter)
    drawCircle(Color(0xFFFFE082), moonR * 0.22f, Offset(moonCenter.x - moonR * 0.3f, moonCenter.y - moonR * 0.15f))
    drawCircle(Color(0xFFFFE082), moonR * 0.15f, Offset(moonCenter.x + moonR * 0.25f, moonCenter.y + moonR * 0.32f))
    drawCircle(InkBlack, moonR, moonCenter, style = Stroke(width = 3f))

    // Comic twinkling diamond stars.
    val starSeed = listOf(
        0.10f to 0.08f, 0.24f to 0.14f, 0.38f to 0.07f, 0.52f to 0.19f,
        0.65f to 0.09f, 0.16f to 0.25f, 0.44f to 0.28f, 0.90f to 0.24f,
        0.72f to 0.29f, 0.30f to 0.21f
    )
    for ((idx, pt) in starSeed.withIndex()) {
        val sx = pt.first * width
        val sy = pt.second * height
        val twinkle = 0.65f + 0.35f * sin(time * 2.4f + idx * 1.3f)
        val starSize = (if (idx % 2 == 0) 6f else 4f) * twinkle
        drawComicSpark(Offset(sx, sy), starSize, Color(0xFFFFF8E1).copy(alpha = 0.75f * twinkle))
    }

    // Soft comic-inked clouds drifting slowly.
    val cloudSpan = width + 260f
    val cloudDefs = listOf(
        Triple(0.08f, 0.24f, 1.0f),
        Triple(0.55f, 0.33f, 0.85f),
        Triple(0.88f, 0.40f, 0.7f)
    )
    for ((i, def) in cloudDefs.withIndex()) {
        val cx = ((def.first * cloudSpan - scrollOffset * (0.12f + i * 0.04f)) % cloudSpan + cloudSpan) % cloudSpan - 130f
        val cy = def.second * groundLineY
        drawComicCloud(Offset(cx, cy), 46f * def.third)
    }

    // Far skyline silhouette with lit amber windows.
    val buildingWidth = 74f
    val farShift = ((scrollOffset * 0.2f) % (buildingWidth * 8f) + (buildingWidth * 8f)) % (buildingWidth * 8f)
    val farHeights = listOf(140f, 220f, 165f, 260f, 190f, 130f, 240f, 175f)
    var bx = -farShift - buildingWidth * 2f
    var bIdx = 0
    while (bx < width + buildingWidth * 2f) {
        val bh = farHeights[bIdx % farHeights.size]
        val top = groundLineY - bh
        drawRect(Color(0xFF151C36), Offset(bx, top), Size(buildingWidth + 2f, bh + 40f))
        drawRect(InkBlack, Offset(bx, top), Size(buildingWidth, bh + 40f), style = Stroke(3f))
        // Spire on taller skyscrapers.
        if (bIdx % 3 == 1) {
            drawLine(InkBlack, Offset(bx + buildingWidth * 0.5f, top), Offset(bx + buildingWidth * 0.5f, top - 34f), strokeWidth = 3f)
            drawCircle(Color(0xFFFF5252), 4f, Offset(bx + buildingWidth * 0.5f, top - 34f))
        }
        // Lit comic windows.
        val winCols = 3
        val winRows = (bh / 36f).toInt()
        for (wr in 0 until winRows) {
            for (wc in 0 until winCols) {
                if ((bIdx + wr * 3 + wc * 5) % 4 != 0) {
                    val wx = bx + 12f + wc * 18f
                    val wy = top + 16f + wr * 26f
                    val winColor = if ((bIdx + wr + wc) % 3 == 0) Color(0xFFFFD54F) else Color(0xFF4FC3F7)
                    drawRect(winColor.copy(alpha = 0.55f), Offset(wx, wy), Size(10f, 14f))
                }
            }
        }
        bx += buildingWidth
        bIdx++
    }

    // Midground comic rooftops.
    val midWidth = 110f
    val midShift = ((scrollOffset * 0.45f) % (midWidth * 6f) + (midWidth * 6f)) % (midWidth * 6f)
    val midHeights = listOf(88f, 118f, 70f, 132f, 94f, 108f)
    var mx = -midShift - midWidth * 2f
    var mIdx = 0
    while (mx < width + midWidth * 2f) {
        val mh = midHeights[mIdx % midHeights.size]
        val top = groundLineY - mh
        drawRect(Color(0xFF1F2B4D), Offset(mx, top), Size(midWidth + 2f, mh + 30f))
        drawRect(Color(0xFF314473), Offset(mx, top), Size(midWidth, 10f))
        drawRect(InkBlack, Offset(mx, top), Size(midWidth, mh + 30f), style = Stroke(3.5f))
        mx += midWidth
        mIdx++
    }
}

private fun DrawScope.drawComicCloud(center: Offset, scale: Float) {
    val cloudColor = Color(0xFF334770).copy(alpha = 0.72f)
    val highlight = Color(0xFF6B85BA).copy(alpha = 0.5f)
    val stroke = Stroke(width = 2.5f)
    drawCircle(cloudColor, scale * 0.72f, Offset(center.x - scale * 0.65f, center.y + scale * 0.1f))
    drawCircle(cloudColor, scale * 0.92f, Offset(center.x, center.y - scale * 0.18f))
    drawCircle(cloudColor, scale * 0.68f, Offset(center.x + scale * 0.68f, center.y + scale * 0.12f))
    drawRoundRect(
        cloudColor,
        topLeft = Offset(center.x - scale * 1.2f, center.y),
        size = Size(scale * 2.4f, scale * 0.62f),
        cornerRadius = CornerRadius(scale * 0.3f, scale * 0.3f)
    )
    drawArc(
        color = highlight,
        startAngle = 195f,
        sweepAngle = 110f,
        useCenter = false,
        topLeft = Offset(center.x - scale * 0.7f, center.y - scale * 0.9f),
        size = Size(scale * 1.4f, scale * 1.1f),
        style = Stroke(width = 4f, cap = StrokeCap.Round)
    )
    drawLine(
        InkBlack.copy(alpha = 0.5f),
        Offset(center.x - scale * 1.1f, center.y + scale * 0.62f),
        Offset(center.x + scale * 1.1f, center.y + scale * 0.62f),
        strokeWidth = 3f
    )
    drawCircle(InkBlack.copy(alpha = 0.35f), scale * 0.92f, Offset(center.x, center.y - scale * 0.18f), style = stroke)
}

fun DrawScope.drawComicSpark(center: Offset, r: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y - r)
        lineTo(center.x + r * 0.32f, center.y - r * 0.32f)
        lineTo(center.x + r, center.y)
        lineTo(center.x + r * 0.32f, center.y + r * 0.32f)
        lineTo(center.x, center.y + r)
        lineTo(center.x - r * 0.32f, center.y + r * 0.32f)
        lineTo(center.x - r, center.y)
        lineTo(center.x - r * 0.32f, center.y - r * 0.32f)
        close()
    }
    drawPath(path, color)
}

fun DrawScope.drawComicStarburst(
    center: Offset,
    outerR: Float,
    innerR: Float,
    points: Int,
    fillColor: Color,
    strokeColor: Color = InkBlack,
    strokeWidth: Float = 3.5f,
    rotationDeg: Float = 0f
) {
    val path = Path()
    val total = points * 2
    for (i in 0 until total) {
        val r = if (i % 2 == 0) outerR else innerR
        val angle = Math.toRadians((rotationDeg + i * (360f / total)).toDouble())
        val px = center.x + (cos(angle) * r).toFloat()
        val py = center.y + (sin(angle) * r).toFloat()
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    path.close()
    drawPath(path, fillColor)
    if (strokeWidth > 0f) {
        drawPath(path, strokeColor, style = Stroke(width = strokeWidth, join = StrokeJoin.Round))
    }
}

// ---------------------------------------------------------------------------
// Detailed Comic Bird Renderer (supports all 8 wearable Battle Pass skins!)
// ---------------------------------------------------------------------------

fun DrawScope.drawComicBird(
    center: Offset,
    radius: Float,
    skin: BirdSkin,
    flapPhase: Float,
    tiltDegrees: Float,
    determined: Boolean = false,
    inkWidth: Float = 3.5f
) {
    val body = Color(skin.bodyHex)
    val shadow = Color(skin.bodyShadowHex)
    val highlight = Color(skin.bodyHighlightHex)
    val wing = Color(skin.wingHex)
    val wingShadow = Color(skin.wingShadowHex)
    val beak = Color(skin.beakHex)
    val accent = Color(skin.accentHex)
    val inkStroke = Stroke(width = inkWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)

    rotate(degrees = tiltDegrees, pivot = center) {
        // Accessory layers behind body (cape / headband tails).
        if (skin.accessory == BirdAccessory.HEADBAND || skin.accessory == BirdAccessory.LEGEND_HALO) {
            val wave = sin(flapPhase * 1.4f) * radius * 0.16f
            val tailPath = Path().apply {
                moveTo(center.x - radius * 0.72f, center.y - radius * 0.30f)
                lineTo(center.x - radius * 1.65f, center.y - radius * 0.55f + wave)
                lineTo(center.x - radius * 1.45f, center.y - radius * 0.18f + wave)
                lineTo(center.x - radius * 1.72f, center.y + radius * 0.08f - wave * 0.5f)
                lineTo(center.x - radius * 0.75f, center.y + radius * 0.08f)
                close()
            }
            drawPath(tailPath, if (skin.accessory == BirdAccessory.LEGEND_HALO) accent else accent)
            drawPath(tailPath, InkBlack, style = inkStroke)
        }

        // Layered tail feathers.
        val tail = Path().apply {
            moveTo(center.x - radius * 0.85f, center.y - radius * 0.12f)
            lineTo(center.x - radius * 1.48f, center.y - radius * 0.36f)
            lineTo(center.x - radius * 1.24f, center.y + radius * 0.06f)
            lineTo(center.x - radius * 1.44f, center.y + radius * 0.38f)
            lineTo(center.x - radius * 0.78f, center.y + radius * 0.32f)
            close()
        }
        drawPath(tail, wingShadow)
        drawPath(tail, InkBlack, style = inkStroke)

        // Hero body (slightly oval for dynamic comic proportions).
        val bodyTopLeft = Offset(center.x - radius * 1.06f, center.y - radius * 0.96f)
        val bodySize = Size(radius * 2.12f, radius * 1.92f)
        drawOval(body, topLeft = bodyTopLeft, size = bodySize)

        // Cel-shaded belly shadow crescent.
        drawArc(
            color = shadow,
            startAngle = 15f,
            sweepAngle = 155f,
            useCenter = true,
            topLeft = Offset(center.x - radius * 0.96f, center.y - radius * 0.35f),
            size = Size(radius * 1.92f, radius * 1.24f)
        )

        // Belly lighter patch.
        drawOval(
            color = highlight.copy(alpha = 0.55f),
            topLeft = Offset(center.x - radius * 0.35f, center.y + radius * 0.25f),
            size = Size(radius * 1.05f, radius * 0.56f)
        )

        // Neon diagonal lightning stripe accent.
        if (skin.accessory == BirdAccessory.LIGHTNING_STRIPE) {
            val stripe = Path().apply {
                moveTo(center.x - radius * 0.2f, center.y - radius * 0.9f)
                lineTo(center.x + radius * 0.12f, center.y - radius * 0.9f)
                lineTo(center.x - radius * 0.18f, center.y - radius * 0.05f)
                lineTo(center.x + radius * 0.15f, center.y - radius * 0.05f)
                lineTo(center.x - radius * 0.28f, center.y + radius * 0.72f)
                lineTo(center.x - radius * 0.14f, center.y + radius * 0.1f)
                lineTo(center.x - radius * 0.42f, center.y + radius * 0.1f)
                close()
            }
            drawPath(stripe, accent)
            drawPath(stripe, InkBlack, style = Stroke(width = inkWidth * 0.55f))
        }

        // Crisp specular highlight arc on crown of head.
        drawArc(
            color = highlight.copy(alpha = 0.85f),
            startAngle = 205f,
            sweepAngle = 82f,
            useCenter = false,
            topLeft = Offset(center.x - radius * 0.76f, center.y - radius * 0.78f),
            size = Size(radius * 1.35f, radius * 0.95f),
            style = Stroke(width = (radius * 0.14f).coerceAtLeast(2f), cap = StrokeCap.Round)
        )

        // Bold outer ink contour.
        drawOval(InkBlack, topLeft = bodyTopLeft, size = bodySize, style = inkStroke)

        // Top crest / flames / crown / halo accessories.
        when (skin.accessory) {
            BirdAccessory.NONE -> {
                val tuft = Path().apply {
                    moveTo(center.x - radius * 0.1f, center.y - radius * 0.92f)
                    lineTo(center.x + radius * 0.08f, center.y - radius * 1.35f)
                    lineTo(center.x + radius * 0.24f, center.y - radius * 0.96f)
                    lineTo(center.x + radius * 0.36f, center.y - radius * 1.24f)
                    lineTo(center.x + radius * 0.45f, center.y - radius * 0.86f)
                    close()
                }
                drawPath(tuft, body)
                drawPath(tuft, InkBlack, style = Stroke(width = inkWidth * 0.85f, join = StrokeJoin.Round))
            }
            BirdAccessory.HEADBAND -> {
                drawRect(
                    accent,
                    Offset(center.x - radius * 0.96f, center.y - radius * 0.46f),
                    Size(radius * 1.92f, radius * 0.24f)
                )
                drawRect(
                    InkBlack,
                    Offset(center.x - radius * 0.96f, center.y - radius * 0.46f),
                    Size(radius * 1.92f, radius * 0.24f),
                    style = Stroke(width = inkWidth * 0.75f)
                )
            }
            BirdAccessory.FLAME_CREST -> {
                val flame = Path().apply {
                    moveTo(center.x - radius * 0.48f, center.y - radius * 0.80f)
                    lineTo(center.x - radius * 0.22f, center.y - radius * 1.56f)
                    lineTo(center.x + radius * 0.02f, center.y - radius * 1.12f)
                    lineTo(center.x + radius * 0.24f, center.y - radius * 1.66f)
                    lineTo(center.x + radius * 0.42f, center.y - radius * 1.04f)
                    lineTo(center.x + radius * 0.62f, center.y - radius * 1.28f)
                    lineTo(center.x + radius * 0.56f, center.y - radius * 0.74f)
                    close()
                }
                drawPath(flame, accent)
                drawPath(flame, InkBlack, style = Stroke(width = inkWidth * 0.8f, join = StrokeJoin.Round))
            }
            BirdAccessory.CROWN -> {
                val crown = Path().apply {
                    moveTo(center.x - radius * 0.52f, center.y - radius * 0.82f)
                    lineTo(center.x - radius * 0.58f, center.y - radius * 1.48f)
                    lineTo(center.x - radius * 0.2f, center.y - radius * 1.14f)
                    lineTo(center.x, center.y - radius * 1.62f)
                    lineTo(center.x + radius * 0.22f, center.y - radius * 1.14f)
                    lineTo(center.x + radius * 0.58f, center.y - radius * 1.48f)
                    lineTo(center.x + radius * 0.48f, center.y - radius * 0.82f)
                    close()
                }
                drawPath(crown, Color(0xFFFFEA00))
                drawPath(crown, InkBlack, style = Stroke(width = inkWidth * 0.8f, join = StrokeJoin.Round))
                drawCircle(accent, radius * 0.14f, Offset(center.x, center.y - radius * 1.06f))
            }
            BirdAccessory.LEGEND_HALO -> {
                drawOval(
                    color = accent,
                    topLeft = Offset(center.x - radius * 0.64f, center.y - radius * 1.56f),
                    size = Size(radius * 1.28f, radius * 0.34f),
                    style = Stroke(width = (radius * 0.18f).coerceAtLeast(3f))
                )
                drawOval(
                    color = InkBlack,
                    topLeft = Offset(center.x - radius * 0.64f, center.y - radius * 1.56f),
                    size = Size(radius * 1.28f, radius * 0.34f),
                    style = Stroke(width = inkWidth * 0.5f)
                )
                drawComicSpark(Offset(center.x + radius * 0.7f, center.y - radius * 1.25f), radius * 0.28f, accent)
            }
            else -> Unit
        }

        // Articulated comic flapping wing with scalloped feathers.
        val wingSwing = sin(flapPhase) * 26f
        val wingPivot = Offset(center.x - radius * 0.14f, center.y + radius * 0.12f)
        rotate(degrees = wingSwing, pivot = wingPivot) {
            val wingPath = Path().apply {
                moveTo(wingPivot.x + radius * 0.16f, wingPivot.y - radius * 0.20f)
                lineTo(wingPivot.x - radius * 0.76f, wingPivot.y - radius * 0.06f)
                lineTo(wingPivot.x - radius * 0.62f, wingPivot.y + radius * 0.22f)
                lineTo(wingPivot.x - radius * 0.80f, wingPivot.y + radius * 0.38f)
                lineTo(wingPivot.x - radius * 0.36f, wingPivot.y + radius * 0.54f)
                lineTo(wingPivot.x + radius * 0.20f, wingPivot.y + radius * 0.28f)
                close()
            }
            drawPath(wingPath, wing)
            drawLine(
                wingShadow,
                Offset(wingPivot.x - radius * 0.52f, wingPivot.y + radius * 0.22f),
                Offset(wingPivot.x + radius * 0.08f, wingPivot.y + radius * 0.18f),
                strokeWidth = (radius * 0.14f).coerceAtLeast(2f),
                cap = StrokeCap.Round
            )
            drawPath(wingPath, InkBlack, style = inkStroke)
        }

        // Expressive comic eye.
        val eyeCenter = Offset(center.x + radius * 0.42f, center.y - radius * 0.24f)
        val eyeR = radius * 0.34f
        drawCircle(Color.White, eyeR, eyeCenter)
        drawCircle(InkBlack, eyeR, eyeCenter, style = Stroke(width = inkWidth * 0.85f))
        drawCircle(InkBlack, eyeR * 0.46f, Offset(eyeCenter.x + eyeR * 0.24f, eyeCenter.y))
        drawCircle(Color.White, eyeR * 0.17f, Offset(eyeCenter.x + eyeR * 0.36f, eyeCenter.y - eyeR * 0.22f))

        // Visor / Aviator goggles overlays.
        when (skin.accessory) {
            BirdAccessory.VISOR -> {
                drawRoundRect(
                    accent.copy(alpha = 0.88f),
                    topLeft = Offset(center.x + radius * 0.05f, center.y - radius * 0.48f),
                    size = Size(radius * 0.92f, radius * 0.36f),
                    cornerRadius = CornerRadius(radius * 0.14f, radius * 0.14f)
                )
                drawRoundRect(
                    InkBlack,
                    topLeft = Offset(center.x + radius * 0.05f, center.y - radius * 0.48f),
                    size = Size(radius * 0.92f, radius * 0.36f),
                    cornerRadius = CornerRadius(radius * 0.14f, radius * 0.14f),
                    style = Stroke(width = inkWidth * 0.7f)
                )
            }
            BirdAccessory.AVIATOR_GOGGLES -> {
                drawLine(
                    Color(0xFF4E342E),
                    Offset(center.x - radius * 0.92f, center.y - radius * 0.30f),
                    Offset(center.x + radius * 0.20f, center.y - radius * 0.26f),
                    strokeWidth = radius * 0.18f
                )
                drawCircle(accent.copy(alpha = 0.55f), eyeR * 1.12f, eyeCenter)
                drawCircle(InkBlack, eyeR * 1.12f, eyeCenter, style = Stroke(width = inkWidth * 0.9f))
                drawLine(
                    Color.White.copy(alpha = 0.8f),
                    Offset(eyeCenter.x - eyeR * 0.5f, eyeCenter.y - eyeR * 0.3f),
                    Offset(eyeCenter.x - eyeR * 0.15f, eyeCenter.y - eyeR * 0.6f),
                    strokeWidth = 3f,
                    cap = StrokeCap.Round
                )
            }
            else -> {
                // Determined comic brow line when fighting a boss or raging.
                if (determined) {
                    drawLine(
                        InkBlack,
                        Offset(eyeCenter.x - eyeR * 0.8f, eyeCenter.y - eyeR * 0.95f),
                        Offset(eyeCenter.x + eyeR * 0.95f, eyeCenter.y - eyeR * 0.50f),
                        strokeWidth = (radius * 0.18f).coerceAtLeast(2.5f),
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        // Detailed two-part comic beak.
        val upperBeak = Path().apply {
            moveTo(center.x + radius * 0.78f, center.y - radius * 0.08f)
            lineTo(center.x + radius * 1.56f, center.y + radius * 0.12f)
            lineTo(center.x + radius * 0.84f, center.y + radius * 0.24f)
            close()
        }
        val lowerBeak = Path().apply {
            moveTo(center.x + radius * 0.78f, center.y + radius * 0.22f)
            lineTo(center.x + radius * 1.32f, center.y + radius * 0.24f)
            lineTo(center.x + radius * 0.76f, center.y + radius * 0.44f)
            close()
        }
        drawPath(lowerBeak, shadow)
        drawPath(lowerBeak, InkBlack, style = inkStroke)
        drawPath(upperBeak, beak)
        drawPath(upperBeak, InkBlack, style = inkStroke)
    }
}
