package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import com.example.data.Biome
import com.example.data.CarPaint
import com.example.data.CarSpec
import com.example.data.WeatherType
import com.example.engine.DrivingEngine
import com.example.engine.DrivingSnapshot
import com.example.engine.PropKind
import com.example.engine.RoadProp
import com.example.engine.TrafficKind
import com.example.engine.TrafficVehicle
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.sin

private data class ProjectedRow(
    val segIndex: Int,
    val screenY: Float,
    val screenX: Float,
    val halfRoadW: Float,
    val scale: Float,
    val isFinishLine: Boolean,
    val isCheckpoint: Boolean,
    val propLeft: RoadProp?,
    val propRight: RoadProp?,
    val stripeAlt: Boolean,
    val fogFactor: Float
)

@Composable
fun RoadCanvas(
    engine: DrivingEngine,
    snapshot: DrivingSnapshot,
    car: CarSpec,
    paint: CarPaint,
    frameTick: Long,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val biome = engine.level.biome
        val weather = engine.level.weather

        // Screen shake on collision / off-road gravel
        val shakeMag = snapshot.screenShake * 14f
        val shakeX = if (shakeMag > 0.2f) sin(frameTick * 1.9f) * shakeMag else 0f
        val shakeY = if (shakeMag > 0.2f) sin(frameTick * 2.7f) * shakeMag * 0.6f else 0f

        val horizonY = (h * 0.43f + shakeY).coerceIn(h * 0.28f, h * 0.56f)

        // 1. Sky Gradient
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(biome.skyTopHex), Color(biome.skyBottomHex)),
                startY = 0f,
                endY = horizonY + 12f
            ),
            topLeft = Offset.Zero,
            size = Size(w, horizonY + 16f)
        )

        // 2. Celestial body (Sun / Moon / Stars)
        val sunParallax = -snapshot.currentCurve * 65f - snapshot.playerX * 18f
        if (biome.isNight) {
            drawStars(w, horizonY, sunParallax)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFE2E8F0), Color(0xFF94A3B8).copy(alpha = 0.25f), Color.Transparent),
                    center = Offset(w * 0.74f + sunParallax * 0.25f, horizonY * 0.34f),
                    radius = w * 0.14f
                ),
                center = Offset(w * 0.74f + sunParallax * 0.25f, horizonY * 0.34f),
                radius = w * 0.14f
            )
            drawCircle(
                color = Color(0xFFF1F5F9),
                radius = minOf(w, h) * 0.042f,
                center = Offset(w * 0.74f + sunParallax * 0.25f, horizonY * 0.34f)
            )
        } else {
            val sunColor = when (biome) {
                Biome.COASTAL -> Color(0xFFFFFBEB)
                Biome.CANYON -> Color(0xFFFDE047)
                else -> Color(0xFFFFF3C4)
            }
            val sunCenter = Offset(w * 0.5f + sunParallax * 0.3f, horizonY * 0.56f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(sunColor.copy(alpha = 0.85f), Color(biome.skyBottomHex).copy(alpha = 0.12f), Color.Transparent),
                    center = sunCenter,
                    radius = minOf(w, h) * 0.28f
                ),
                center = sunCenter,
                radius = minOf(w, h) * 0.28f
            )
            drawCircle(
                color = sunColor,
                radius = minOf(w, h) * 0.068f,
                center = sunCenter
            )
        }

        // 3. Parallax Horizon (Mountains / Ocean / City Skyline)
        drawHorizonBackdrop(w, horizonY, biome, snapshot.playerX * 22f + snapshot.currentCurve * 85f)

        // Base ground fill beneath horizon
        drawRect(
            color = Color(biome.grassDarkHex),
            topLeft = Offset(0f, horizonY),
            size = Size(w, h - horizonY)
        )

        // 4. Pseudo-3D Road Segment Projection
        val segments = engine.segments
        val baseIndex = engine.getCurrentSegmentIndex()
        val playerZ = engine.getPlayerZ()
        val drawDist = DrivingEngine.DRAW_DISTANCE_SEGMENTS
        val cameraHeight = 950f
        val cameraDepth = 0.84f
        val roadHalfWorld = 1020f
        val segLen = DrivingEngine.SEGMENT_LENGTH_METERS
        val baseElev = segments[baseIndex].elevation

        val projected = ArrayList<ProjectedRow>(drawDist)
        var curveAccum = 0f
        var curveDx = 0f
        var maxVisibleY = h

        for (i in 0 until drawDist) {
            val idx = (baseIndex + i).coerceAtMost(segments.lastIndex)
            val seg = segments[idx]
            val dz = (seg.worldZ - playerZ).coerceAtLeast(1.8f) + if (i == 0) 0.5f else 0f
            val scale = (cameraDepth / (dz * 0.025f)).coerceIn(0.01f, 8f)

            curveDx += seg.curve * 1.45f
            curveAccum += curveDx

            val worldOffsetX = -snapshot.playerX * roadHalfWorld + curveAccum * 13f
            val worldOffsetY = (seg.elevation - baseElev) - cameraHeight

            val screenX = w * 0.5f + shakeX + (worldOffsetX * scale * (w / 1180f))
            val screenY = horizonY - (worldOffsetY * scale * (h / 1850f))
            val halfRoadW = roadHalfWorld * scale * (w / 1280f)

            val fogFactor = (i.toFloat() / drawDist).let { it * it }.coerceIn(0f, 0.92f)
            projected.add(
                ProjectedRow(
                    segIndex = idx,
                    screenY = screenY.coerceAtLeast(horizonY - 6f),
                    screenX = screenX,
                    halfRoadW = halfRoadW,
                    scale = scale,
                    isFinishLine = seg.isFinishLine,
                    isCheckpoint = seg.isCheckpoint,
                    propLeft = seg.propLeft,
                    propRight = seg.propRight,
                    stripeAlt = (idx / 2) % 2 == 0,
                    fogFactor = fogFactor
                )
            )
            if (screenY < maxVisibleY) maxVisibleY = screenY
        }

        val fogColor = Color(biome.fogHex)
        val laneCount = engine.level.laneCount

        // Draw far-to-near so hills and cars occlude naturally!
        for (i in projected.lastIndex downTo 1) {
            val far = projected[i]
            val near = projected[i - 1]
            if (near.screenY <= far.screenY + 0.2f || far.screenY > h) continue

            val stripTop = far.screenY
            val stripBot = near.screenY.coerceAtMost(h)

            val grassBase = if (far.stripeAlt) Color(biome.grassLightHex) else Color(biome.grassDarkHex)
            val roadBase = if (far.stripeAlt) Color(biome.roadLightHex) else Color(biome.roadDarkHex)
            val rumbleBase = if (far.stripeAlt) Color(biome.rumbleLightHex) else Color(biome.rumbleDarkHex)
            val laneBase = Color(biome.laneLineHex)

            val grassCol = lerp(grassBase, fogColor, far.fogFactor)
            val roadCol = lerp(roadBase, fogColor, far.fogFactor * 0.85f)
            val rumbleCol = lerp(rumbleBase, fogColor, far.fogFactor * 0.8f)

            // Grass / Terrain strip
            drawRect(
                color = grassCol,
                topLeft = Offset(0f, stripTop),
                size = Size(w, stripBot - stripTop + 1.5f)
            )

            // Rumble shoulders
            val rumbleFar = far.halfRoadW * 1.11f
            val rumbleNear = near.halfRoadW * 1.11f
            drawQuad(
                color = rumbleCol,
                x1 = far.screenX - rumbleFar, y1 = stripTop,
                x2 = far.screenX + rumbleFar, y2 = stripTop,
                x3 = near.screenX + rumbleNear, y3 = stripBot + 1f,
                x4 = near.screenX - rumbleNear, y4 = stripBot + 1f
            )

            // Asphalt road surface
            drawQuad(
                color = roadCol,
                x1 = far.screenX - far.halfRoadW, y1 = stripTop,
                x2 = far.screenX + far.halfRoadW, y2 = stripTop,
                x3 = near.screenX + near.halfRoadW, y3 = stripBot + 1f,
                x4 = near.screenX - near.halfRoadW, y4 = stripBot + 1f
            )

            // Outer white edge lines
            val edgeThickFar = (far.halfRoadW * 0.025f).coerceAtLeast(1f)
            val edgeThickNear = (near.halfRoadW * 0.025f).coerceAtLeast(1f)
            val edgeCol = lerp(Color.White.copy(alpha = 0.85f), fogColor, far.fogFactor * 0.8f)
            drawQuad(
                color = edgeCol,
                x1 = far.screenX - far.halfRoadW + edgeThickFar, y1 = stripTop,
                x2 = far.screenX - far.halfRoadW + edgeThickFar * 2.3f, y2 = stripTop,
                x3 = near.screenX - near.halfRoadW + edgeThickNear * 2.3f, y3 = stripBot + 1f,
                x4 = near.screenX - near.halfRoadW + edgeThickNear, y4 = stripBot + 1f
            )
            drawQuad(
                color = edgeCol,
                x1 = far.screenX + far.halfRoadW - edgeThickFar * 2.3f, y1 = stripTop,
                x2 = far.screenX + far.halfRoadW - edgeThickFar, y2 = stripTop,
                x3 = near.screenX + near.halfRoadW - edgeThickNear, y3 = stripBot + 1f,
                x4 = near.screenX + near.halfRoadW - edgeThickNear * 2.3f, y4 = stripBot + 1f
            )

            // Dashed lane markings for 3, 4, or 5 lanes
            if (far.stripeAlt && laneCount > 1) {
                val laneCol = lerp(laneBase.copy(alpha = 0.78f), fogColor, far.fogFactor * 0.8f)
                for (lane in 1 until laneCount) {
                    val t = -1f + (2f * lane / laneCount)
                    val lwFar = (far.halfRoadW * 0.020f).coerceAtLeast(1f)
                    val lwNear = (near.halfRoadW * 0.020f).coerceAtLeast(1f)
                    val lxFar = far.screenX + t * far.halfRoadW
                    val lxNear = near.screenX + t * near.halfRoadW
                    drawQuad(
                        color = laneCol,
                        x1 = lxFar - lwFar, y1 = stripTop,
                        x2 = lxFar + lwFar, y2 = stripTop,
                        x3 = lxNear + lwNear, y3 = stripBot + 1f,
                        x4 = lxNear - lwNear, y4 = stripBot + 1f
                    )
                }
            }

            // Finish line checkered asphalt strip
            if (far.isFinishLine) {
                val squares = 10
                val sqWFar = (far.halfRoadW * 2f) / squares
                val sqWNear = (near.halfRoadW * 2f) / squares
                for (sq in 0 until squares) {
                    val c = if (sq % 2 == 0) Color.White else Color(0xFF0F172A)
                    drawQuad(
                        color = c,
                        x1 = far.screenX - far.halfRoadW + sq * sqWFar, y1 = stripTop,
                        x2 = far.screenX - far.halfRoadW + (sq + 1) * sqWFar, y2 = stripTop,
                        x3 = near.screenX - near.halfRoadW + (sq + 1) * sqWNear, y3 = stripBot + 1f,
                        x4 = near.screenX - near.halfRoadW + sq * sqWNear, y4 = stripBot + 1f
                    )
                }
                drawFinishGantry(far.screenX, far.screenY, far.halfRoadW * 1.15f)
            } else if (far.isCheckpoint) {
                drawCheckpointStrip(far.screenX, far.screenY, far.halfRoadW * 1.08f)
            }

            // Roadside Props
            if (i < drawDist - 4) {
                far.propLeft?.let { drawProp(far, it, biome.isNight) }
                far.propRight?.let { drawProp(far, it, biome.isNight) }
            }

            // Traffic vehicles occupying this road segment
            val segStartZ = segments[far.segIndex].worldZ
            val segEndZ = segStartZ + segLen
            for (v in engine.traffic) {
                if (v.worldZ >= segStartZ && v.worldZ < segEndZ) {
                    val carScreenX = far.screenX + v.laneX * far.halfRoadW
                    val carW = (far.halfRoadW * 2f * v.kind.widthUnits).coerceAtLeast(6f)
                    val blinkOn = (frameTick / 12L) % 2L == 0L
                    drawTrafficVehicle(
                        cx = carScreenX,
                        bottomY = far.screenY + (near.screenY - far.screenY) * 0.45f,
                        width = carW,
                        vehicle = v,
                        isNight = biome.isNight || snapshot.headlightsOn,
                        blinkOn = blinkOn
                    )
                }
            }
        }

        // 5. Headlight beam cone projected on asphalt ahead of player car
        val playerBottomY = h * 0.90f + shakeY * 0.4f
        val playerWidth = (minOf(w * 0.34f, h * 0.40f) * car.widthScale).coerceIn(96f, 220f)
        val playerScreenX = w * 0.5f + shakeX

        if (snapshot.headlightsOn && (biome.isNight || weather == WeatherType.RAIN || weather == WeatherType.FOG)) {
            val beamAlpha = if (biome.isNight) 0.28f else 0.14f
            val beamPath = Path().apply {
                moveTo(playerScreenX - playerWidth * 0.36f, playerBottomY - playerWidth * 0.18f)
                lineTo(playerScreenX - playerWidth * 1.45f, horizonY + (playerBottomY - horizonY) * 0.25f)
                lineTo(playerScreenX + playerWidth * 1.45f, horizonY + (playerBottomY - horizonY) * 0.25f)
                lineTo(playerScreenX + playerWidth * 0.36f, playerBottomY - playerWidth * 0.18f)
                close()
            }
            drawPath(
                path = beamPath,
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color(0xFFFFF8D6).copy(alpha = beamAlpha)),
                    startY = horizonY,
                    endY = playerBottomY
                )
            )
        }

        // 6. Fog veil overlay on FOG weather
        if (weather == WeatherType.FOG) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(biome.fogHex).copy(alpha = 0.24f), Color.Transparent),
                    startY = horizonY * 0.6f,
                    endY = h * 0.72f
                ),
                topLeft = Offset.Zero,
                size = Size(w, h)
            )
        }

        // 7. Player Car (Rear-3/4 chase perspective)
        val blinkOn = (frameTick / 10L) % 2L == 0L
        drawRearCarView(
            cx = playerScreenX,
            bottomY = playerBottomY,
            width = playerWidth,
            car = car,
            paint = paint,
            steeringAngle = snapshot.steeringAngle,
            isBraking = snapshot.isBraking,
            headlightsOn = snapshot.headlightsOn,
            turnSignal = snapshot.turnSignal,
            blinkOn = blinkOn,
            isAccelerating = snapshot.speedKmh > 12f && !snapshot.isBraking && snapshot.rpmNormalized > 0.35f
        )

        // 8. Road Particles (sparks / off-road dust)
        for (p in engine.particles) {
            val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
            drawCircle(
                color = Color(p.colorHex).copy(alpha = alpha),
                radius = p.size * alpha + 1.5f,
                center = Offset(w * 0.5f + p.x * w * 0.5f, p.y * h)
            )
        }

        // 9. Rain streaks
        if (weather == WeatherType.RAIN) {
            drawRain(w, h, frameTick)
        }

        // 10. Speed lines above 155 km/h
        if (snapshot.speedKmh > 155f) {
            val intensity = ((snapshot.speedKmh - 155f) / 110f).coerceIn(0f, 0.55f)
            for (s in 0 until 10) {
                val side = if (s % 2 == 0) -1f else 1f
                val progress = ((frameTick * 0.08f + s * 0.19f) % 1f)
                val x1 = w * 0.5f + side * w * (0.28f + progress * 0.28f)
                val y1 = horizonY + progress * (h - horizonY)
                drawLine(
                    color = Color.White.copy(alpha = intensity * (1f - progress)),
                    start = Offset(x1, y1),
                    end = Offset(x1 + side * 24f, y1 + 38f),
                    strokeWidth = 2f
                )
            }
        }

        // 11. Damage Flash Vignette
        if (snapshot.damageFlash > 0.02f) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color(0xFFFF1E1E).copy(alpha = snapshot.damageFlash * 0.48f)),
                    center = Offset(w * 0.5f, h * 0.5f),
                    radius = maxOf(w, h) * 0.65f
                ),
                topLeft = Offset.Zero,
                size = Size(w, h)
            )
        }
    }
}

private fun DrawScope.drawStars(w: Float, horizonY: Float, parallax: Float) {
    for (i in 0 until 28) {
        val sx = ((i * 97f + parallax * 0.1f) % w + w) % w
        val sy = ((i * 53f) % (horizonY * 0.72f)).coerceAtLeast(8f)
        val r = if (i % 4 == 0) 2.2f else 1.3f
        drawCircle(
            color = Color.White.copy(alpha = if (i % 3 == 0) 0.85f else 0.48f),
            radius = r,
            center = Offset(sx, sy)
        )
    }
}

private fun DrawScope.drawHorizonBackdrop(w: Float, horizonY: Float, biome: Biome, offset: Float) {
    val shift = ((offset % w) + w) % w
    val color = Color(biome.mountainHex)
    if (biome == Biome.NIGHT_CITY) {
        // City skyline silhouettes + glowing windows
        val bWidth = w / 12f
        for (i in -2..14) {
            val bx = i * bWidth - (shift % bWidth)
            val hash = abs(((i + 37) * 73) % 100)
            val bh = horizonY * (0.20f + (hash / 100f) * 0.44f)
            drawRect(
                color = color,
                topLeft = Offset(bx, horizonY - bh),
                size = Size(bWidth * 0.86f, bh + 4f)
            )
            // Lit window grid dots
            val rows = (bh / 14f).toInt().coerceAtMost(8)
            for (r in 1 until rows) {
                if ((hash + r) % 2 == 0) {
                    drawRect(
                        color = if ((hash + r) % 3 == 0) Color(0xFFFDE047).copy(alpha = 0.55f) else Color(0xFF38BDF8).copy(alpha = 0.45f),
                        topLeft = Offset(bx + bWidth * 0.18f, horizonY - bh + r * 12f),
                        size = Size(bWidth * 0.5f, 3f)
                    )
                }
            }
        }
        return
    }

    // Smooth mountain/mesa/hill ridge path
    val path = Path().apply {
        moveTo(0f, horizonY + 2f)
        val steps = 16
        for (i in 0..steps) {
            val x = (w / steps) * i
            val sample = (i * 0.85f) + shift * 0.008f
            val hMul = when (biome) {
                Biome.COASTAL -> 0.09f + abs(sin(sample * 0.7f)) * 0.11f
                Biome.CANYON -> 0.18f + (if (floor(sample).toInt() % 2 == 0) 0.14f else 0.04f)
                Biome.ALPINE -> 0.24f + abs(sin(sample * 1.4f)) * 0.24f
                else -> 0.14f + abs(sin(sample * 0.9f)) * 0.16f
            }
            lineTo(x, horizonY - horizonY * hMul)
        }
        lineTo(w, horizonY + 2f)
        close()
    }
    drawPath(path = path, color = color)
}

private fun DrawScope.drawProp(row: ProjectedRow, prop: RoadProp, isNight: Boolean) {
    val px = row.screenX + prop.offsetX * row.halfRoadW
    val py = row.screenY
    val s = (row.halfRoadW * 0.34f).coerceIn(3f, 120f)

    when (prop.kind) {
        PropKind.TREE_PINE -> {
            drawRect(Color(0xFF4A2E1B), Offset(px - s * 0.09f, py - s * 0.38f), Size(s * 0.18f, s * 0.40f))
            val path = Path().apply {
                moveTo(px, py - s * 1.45f)
                lineTo(px - s * 0.48f, py - s * 0.30f)
                lineTo(px + s * 0.48f, py - s * 0.30f)
                close()
            }
            drawPath(path, Color(0xFF1B4332))
            val topPath = Path().apply {
                moveTo(px, py - s * 1.72f)
                lineTo(px - s * 0.34f, py - s * 0.85f)
                lineTo(px + s * 0.34f, py - s * 0.85f)
                close()
            }
            drawPath(topPath, Color(0xFF2D6A4F))
        }
        PropKind.TREE_PALM -> {
            drawRect(Color(0xFF6B4F35), Offset(px - s * 0.08f, py - s * 1.25f), Size(s * 0.16f, s * 1.25f))
            drawOval(Color(0xFF15803D), Offset(px - s * 0.56f, py - s * 1.45f), Size(s * 1.12f, s * 0.42f))
        }
        PropKind.CACTUS -> {
            drawRoundRect(
                Color(0xFF2E6F40),
                Offset(px - s * 0.11f, py - s * 1.05f),
                Size(s * 0.22f, s * 1.05f),
                CornerRadius(s * 0.1f)
            )
            drawRoundRect(
                Color(0xFF2E6F40),
                Offset(px - s * 0.32f, py - s * 0.68f),
                Size(s * 0.24f, s * 0.16f),
                CornerRadius(s * 0.08f)
            )
        }
        PropKind.ROCK -> {
            val rock = Path().apply {
                moveTo(px - s * 0.45f, py)
                lineTo(px - s * 0.22f, py - s * 0.58f)
                lineTo(px + s * 0.18f, py - s * 0.48f)
                lineTo(px + s * 0.46f, py)
                close()
            }
            drawPath(rock, Color(0xFF6B442A))
        }
        PropKind.LAMP_POST -> {
            drawRect(Color(0xFF475569), Offset(px - s * 0.05f, py - s * 1.65f), Size(s * 0.10f, s * 1.65f))
            val armDir = if (prop.offsetX < 0) 1f else -1f
            drawRect(Color(0xFF475569), Offset(px, py - s * 1.65f), Size(s * 0.38f * armDir, s * 0.08f))
            val bulbX = px + s * 0.35f * armDir
            if (isNight) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFD166).copy(alpha = 0.72f), Color.Transparent),
                        center = Offset(bulbX, py - s * 1.60f),
                        radius = s * 0.68f
                    ),
                    center = Offset(bulbX, py - s * 1.60f),
                    radius = s * 0.68f
                )
            }
            drawCircle(Color(0xFFFFF8D6), radius = (s * 0.10f).coerceAtLeast(2f), center = Offset(bulbX, py - s * 1.60f))
        }
        PropKind.BUILDING -> {
            val bw = s * 1.2f
            val bh = s * 2.5f
            drawRect(Color(0xFF151C2C), Offset(px - bw * 0.5f, py - bh), Size(bw, bh))
            drawRect(Color(0xFF38BDF8).copy(alpha = 0.28f), Offset(px - bw * 0.32f, py - bh * 0.80f), Size(bw * 0.64f, bh * 0.08f))
            drawRect(Color(0xFFFACC15).copy(alpha = 0.26f), Offset(px - bw * 0.32f, py - bh * 0.55f), Size(bw * 0.64f, bh * 0.08f))
        }
        PropKind.SIGN_BOARD -> {
            drawRect(Color(0xFF64748B), Offset(px - s * 0.05f, py - s * 1.15f), Size(s * 0.10f, s * 1.15f))
            drawRoundRect(
                color = Color(0xFF065F46),
                topLeft = Offset(px - s * 0.42f, py - s * 1.48f),
                size = Size(s * 0.84f, s * 0.48f),
                cornerRadius = CornerRadius(4f)
            )
            drawRect(Color.White.copy(alpha = 0.7f), Offset(px - s * 0.28f, py - s * 1.29f), Size(s * 0.56f, s * 0.10f))
        }
    }
}

private fun DrawScope.drawFinishGantry(cx: Float, baseY: Float, halfW: Float) {
    val pillarW = (halfW * 0.08f).coerceAtLeast(4f)
    val gantryH = (halfW * 0.78f).coerceAtLeast(18f)
    drawRect(Color(0xFFE2E8F0), Offset(cx - halfW, baseY - gantryH), Size(pillarW, gantryH))
    drawRect(Color(0xFFE2E8F0), Offset(cx + halfW - pillarW, baseY - gantryH), Size(pillarW, gantryH))
    // Checkered overhead banner
    val barH = (gantryH * 0.26f).coerceAtLeast(8f)
    drawRect(Color(0xFF0F172A), Offset(cx - halfW, baseY - gantryH), Size(halfW * 2f, barH))
    val cells = 12
    val cw = (halfW * 2f) / cells
    for (c in 0 until cells) {
        if (c % 2 == 0) {
            drawRect(Color.White, Offset(cx - halfW + c * cw, baseY - gantryH), Size(cw, barH * 0.5f))
        } else {
            drawRect(Color(0xFFFF3B30), Offset(cx - halfW + c * cw, baseY - gantryH + barH * 0.5f), Size(cw, barH * 0.5f))
        }
    }
}

private fun DrawScope.drawCheckpointStrip(cx: Float, baseY: Float, halfW: Float) {
    drawRect(
        color = Color(0xFF00E59B).copy(alpha = 0.65f),
        topLeft = Offset(cx - halfW, baseY - 2f),
        size = Size(halfW * 2f, 4f)
    )
}

private fun DrawScope.drawTrafficVehicle(
    cx: Float,
    bottomY: Float,
    width: Float,
    vehicle: TrafficVehicle,
    isNight: Boolean,
    blinkOn: Boolean
) {
    val height = width * when (vehicle.kind) {
        TrafficKind.TRUCK -> 1.18f
        TrafficKind.SUV -> 0.80f
        TrafficKind.SPORTS -> 0.52f
        else -> 0.66f
    }
    val topY = bottomY - height
    val bodyCol = Color(vehicle.colorHex)

    // Ground shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.42f),
        topLeft = Offset(cx - width * 0.52f, bottomY - height * 0.12f),
        size = Size(width * 1.04f, height * 0.22f)
    )

    // Tires
    val tw = width * 0.16f
    val th = (height * 0.24f).coerceAtLeast(3f)
    drawRect(Color(0xFF0B0E14), Offset(cx - width * 0.48f, bottomY - th), Size(tw, th))
    drawRect(Color(0xFF0B0E14), Offset(cx + width * 0.48f - tw, bottomY - th), Size(tw, th))

    // Main body
    drawRoundRect(
        color = bodyCol,
        topLeft = Offset(cx - width * 0.47f, topY + height * 0.28f),
        size = Size(width * 0.94f, height * 0.66f),
        cornerRadius = CornerRadius(width * 0.08f)
    )

    if (vehicle.kind == TrafficKind.TRUCK) {
        // Cargo box
        drawRoundRect(
            color = Color(0xFFF1F5F9),
            topLeft = Offset(cx - width * 0.48f, topY),
            size = Size(width * 0.96f, height * 0.78f),
            cornerRadius = CornerRadius(width * 0.05f)
        )
        drawRect(
            color = Color(0xFFCBD5E1),
            topLeft = Offset(cx - width * 0.42f, topY + height * 0.06f),
            size = Size(width * 0.84f, height * 0.64f)
        )
    } else {
        // Roof / cabin
        drawRoundRect(
            color = bodyCol,
            topLeft = Offset(cx - width * 0.36f, topY),
            size = Size(width * 0.72f, height * 0.38f),
            cornerRadius = CornerRadius(width * 0.10f)
        )
        // Rear glass
        drawRoundRect(
            color = Color(0xFF1E293B),
            topLeft = Offset(cx - width * 0.30f, topY + height * 0.08f),
            size = Size(width * 0.60f, height * 0.24f),
            cornerRadius = CornerRadius(width * 0.05f)
        )
    }

    // Police lightbar
    if (vehicle.kind == TrafficKind.POLICE) {
        val leftCol = if (blinkOn) Color(0xFFEF4444) else Color(0xFF1E3A8A)
        val rightCol = if (blinkOn) Color(0xFF3B82F6) else Color(0xFF7F1D1D)
        drawRect(leftCol, Offset(cx - width * 0.22f, topY - height * 0.08f), Size(width * 0.22f, height * 0.10f))
        drawRect(rightCol, Offset(cx, topY - height * 0.08f), Size(width * 0.22f, height * 0.10f))
    }

    // Taillights
    val tlColor = when {
        vehicle.braking -> Color(0xFFFF1E1E)
        isNight -> Color(0xFFEF4444)
        else -> Color(0xFFB91C1C)
    }
    val tlW = (width * 0.20f).coerceAtLeast(3f)
    val tlH = (height * 0.12f).coerceAtLeast(2.5f)
    val tlY = bottomY - height * 0.34f
    drawRect(tlColor, Offset(cx - width * 0.42f, tlY), Size(tlW, tlH))
    drawRect(tlColor, Offset(cx + width * 0.42f - tlW, tlY), Size(tlW, tlH))

    // Amber turn signal blinker if changing lanes
    if (vehicle.blinkerTimer > 0f && blinkOn) {
        val bx = if (vehicle.blinkerDir < 0) cx - width * 0.46f else cx + width * 0.34f
        drawRect(Color(0xFFFFB020), Offset(bx, tlY), Size(width * 0.12f, tlH))
    }
}

private fun DrawScope.drawRain(w: Float, h: Float, frameTick: Long) {
    val dropColor = Color(0xFFCBD5E1).copy(alpha = 0.28f)
    for (i in 0 until 40) {
        val x = ((i * 73f + frameTick * 6f) % w)
        val y = ((i * 119f + frameTick * 26f) % h)
        drawLine(
            color = dropColor,
            start = Offset(x, y),
            end = Offset(x - 10f, y + 32f),
            strokeWidth = 1.6f
        )
    }
}

private fun DrawScope.drawQuad(
    color: Color,
    x1: Float, y1: Float,
    x2: Float, y2: Float,
    x3: Float, y3: Float,
    x4: Float, y4: Float
) {
    val p = Path().apply {
        moveTo(x1, y1)
        lineTo(x2, y2)
        lineTo(x3, y3)
        lineTo(x4, y4)
        close()
    }
    drawPath(p, color)
}
