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
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.data.CarPaint
import com.example.data.CarSpec

/**
 * Reusable crisp rear-quarter / showcase vector car rendered on Canvas.
 * Used both in the Garage bay and on the live driving road.
 */
@Composable
fun GarageCarShowcase(
    car: CarSpec,
    paint: CarPaint,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.60f
        val scale = (minOf(size.width * 0.72f, size.height * 1.15f)) * (0.94f + (car.widthScale - 1f) * 0.6f)

        // Floor shadow & spotlight reflection
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color.Black.copy(alpha = 0.78f), Color.Transparent),
                center = Offset(cx, cy + scale * 0.24f),
                radius = scale * 0.58f
            ),
            topLeft = Offset(cx - scale * 0.58f, cy + scale * 0.14f),
            size = Size(scale * 1.16f, scale * 0.22f)
        )
        drawRearCarView(
            cx = cx,
            bottomY = cy + scale * 0.22f,
            width = scale * 0.80f,
            car = car,
            paint = paint,
            steeringAngle = 0f,
            isBraking = false,
            headlightsOn = true,
            turnSignal = 0,
            blinkOn = false,
            isAccelerating = false
        )
    }
}

fun DrawScope.drawRearCarView(
    cx: Float,
    bottomY: Float,
    width: Float,
    car: CarSpec,
    paint: CarPaint,
    steeringAngle: Float,
    isBraking: Boolean,
    headlightsOn: Boolean,
    turnSignal: Int,
    blinkOn: Boolean,
    isAccelerating: Boolean
) {
    val bodyColor = Color(paint.bodyHex)
    val shadeColor = Color(paint.shadeHex)
    val stripeColor = Color(paint.stripeHex)

    val height = when {
        car.id == "canyon_suv" -> width * 0.64f
        car.isCoupe -> width * 0.44f
        else -> width * 0.50f
    }
    val topY = bottomY - height
    val tilt = steeringAngle * width * 0.045f

    // Ground contact shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.55f),
        topLeft = Offset(cx - width * 0.56f, bottomY - height * 0.12f),
        size = Size(width * 1.12f, height * 0.26f)
    )

    // Wide rear tires (left & right)
    val tireW = width * 0.19f
    val tireH = height * 0.36f
    val tireTop = bottomY - tireH * 0.90f
    drawRoundRect(
        color = Color(0xFF0E1117),
        topLeft = Offset(cx - width * 0.49f, tireTop + tilt * 0.12f),
        size = Size(tireW, tireH),
        cornerRadius = CornerRadius(tireW * 0.28f)
    )
    drawRoundRect(
        color = Color(0xFF0E1117),
        topLeft = Offset(cx + width * 0.49f - tireW, tireTop - tilt * 0.12f),
        size = Size(tireW, tireH),
        cornerRadius = CornerRadius(tireW * 0.28f)
    )
    // Tire tread subtle highlights
    drawLine(
        color = Color(0xFF2B3240),
        start = Offset(cx - width * 0.44f, tireTop + tireH * 0.2f),
        end = Offset(cx - width * 0.44f, tireTop + tireH * 0.8f),
        strokeWidth = 2f
    )
    drawLine(
        color = Color(0xFF2B3240),
        start = Offset(cx + width * 0.44f, tireTop + tireH * 0.2f),
        end = Offset(cx + width * 0.44f, tireTop + tireH * 0.8f),
        strokeWidth = 2f
    )

    // Lower chassis / body shell
    val lowerTop = topY + height * 0.32f
    val bodyPath = Path().apply {
        moveTo(cx - width * 0.46f, bottomY - height * 0.14f)
        lineTo(cx - width * 0.48f, lowerTop + height * 0.16f + tilt * 0.3f)
        quadraticTo(cx - width * 0.46f, lowerTop + tilt * 0.3f, cx - width * 0.38f, lowerTop + tilt * 0.25f)
        lineTo(cx + width * 0.38f, lowerTop - tilt * 0.25f)
        quadraticTo(cx + width * 0.46f, lowerTop - tilt * 0.3f, cx + width * 0.48f, lowerTop + height * 0.16f - tilt * 0.3f)
        lineTo(cx + width * 0.46f, bottomY - height * 0.14f)
        quadraticTo(cx, bottomY + height * 0.04f, cx - width * 0.46f, bottomY - height * 0.14f)
        close()
    }
    drawPath(
        path = bodyPath,
        brush = Brush.verticalGradient(
            colors = listOf(bodyColor, bodyColor, shadeColor),
            startY = lowerTop,
            endY = bottomY
        )
    )

    // Cabin / greenhouse
    val cabinBottomY = lowerTop + height * 0.06f
    val cabinWidthBottom = width * (if (car.id == "canyon_suv") 0.78f else 0.72f)
    val cabinWidthTop = width * (if (car.id == "canyon_suv") 0.64f else 0.50f)
    val cabinPath = Path().apply {
        moveTo(cx - cabinWidthBottom * 0.5f, cabinBottomY + tilt * 0.25f)
        lineTo(cx - cabinWidthTop * 0.5f + tilt * 0.4f, topY + height * 0.05f)
        quadraticTo(cx + tilt * 0.3f, topY - height * 0.02f, cx + cabinWidthTop * 0.5f + tilt * 0.4f, topY + height * 0.05f)
        lineTo(cx + cabinWidthBottom * 0.5f, cabinBottomY - tilt * 0.25f)
        close()
    }
    drawPath(path = cabinPath, color = shadeColor)

    // Rear windshield
    val glassPath = Path().apply {
        moveTo(cx - cabinWidthBottom * 0.43f, cabinBottomY - height * 0.02f + tilt * 0.22f)
        lineTo(cx - cabinWidthTop * 0.42f + tilt * 0.35f, topY + height * 0.10f)
        lineTo(cx + cabinWidthTop * 0.42f + tilt * 0.35f, topY + height * 0.10f)
        lineTo(cx + cabinWidthBottom * 0.43f, cabinBottomY - height * 0.02f - tilt * 0.22f)
        close()
    }
    drawPath(
        path = glassPath,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF0F172A), Color(0xFF1E293B), Color(0xFF334155)),
            startY = topY,
            endY = cabinBottomY
        )
    )
    // Glass diagonal sheen reflection
    drawLine(
        color = Color.White.copy(alpha = 0.22f),
        start = Offset(cx - cabinWidthTop * 0.24f, topY + height * 0.13f),
        end = Offset(cx - cabinWidthBottom * 0.08f, cabinBottomY - height * 0.06f),
        strokeWidth = width * 0.028f
    )

    // Center racing stripe (on coupes & hypercar)
    if (car.isCoupe || car.id == "vortex_rs") {
        val sw = width * 0.045f
        drawRect(
            color = stripeColor.copy(alpha = 0.90f),
            topLeft = Offset(cx - sw * 1.35f, lowerTop + tilt * 0.08f),
            size = Size(sw, height * 0.46f)
        )
        drawRect(
            color = stripeColor.copy(alpha = 0.90f),
            topLeft = Offset(cx + sw * 0.35f, lowerTop - tilt * 0.08f),
            size = Size(sw, height * 0.46f)
        )
    }

    // Rear diffuser / bumper skirt
    drawRoundRect(
        color = Color(0xFF0E131B),
        topLeft = Offset(cx - width * 0.42f, bottomY - height * 0.23f),
        size = Size(width * 0.84f, height * 0.16f),
        cornerRadius = CornerRadius(width * 0.03f)
    )

    // License plate subtle glow
    drawRoundRect(
        color = Color(0xFFE2E8F0),
        topLeft = Offset(cx - width * 0.11f, bottomY - height * 0.32f),
        size = Size(width * 0.22f, height * 0.10f),
        cornerRadius = CornerRadius(3f)
    )

    // Twin exhaust tips (warm flame hint under acceleration!)
    val exOffsets = listOf(-0.27f, -0.20f, 0.20f, 0.27f)
    val exY = bottomY - height * 0.14f
    val showQuad = car.id == "hyperion_v12" || car.id == "stratos_r"
    val usedEx = if (showQuad) exOffsets else listOf(-0.24f, 0.24f)
    for (ox in usedEx) {
        drawCircle(
            color = Color(0xFF475569),
            radius = width * 0.028f,
            center = Offset(cx + width * ox, exY)
        )
        drawCircle(
            color = if (isAccelerating) Color(0xFFFF8C42).copy(alpha = 0.65f) else Color(0xFF05070B),
            radius = width * 0.017f,
            center = Offset(cx + width * ox, exY)
        )
    }

    // Taillights & Brake Glow
    val tlColor = when {
        isBraking -> Color(0xFFFF1E1E)
        headlightsOn -> Color(0xFFEF4444)
        else -> Color(0xFF7F1D1D)
    }
    val tlY = lowerTop + height * 0.18f
    val tlW = width * 0.20f
    val tlH = height * 0.12f

    if (isBraking || headlightsOn) {
        val glowAlpha = if (isBraking) 0.55f else 0.22f
        val glowRadius = if (isBraking) width * 0.22f else width * 0.14f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFF1E1E).copy(alpha = glowAlpha), Color.Transparent),
                center = Offset(cx - width * 0.34f, tlY + tlH * 0.5f),
                radius = glowRadius
            ),
            center = Offset(cx - width * 0.34f, tlY + tlH * 0.5f),
            radius = glowRadius
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFF1E1E).copy(alpha = glowAlpha), Color.Transparent),
                center = Offset(cx + width * 0.34f, tlY + tlH * 0.5f),
                radius = glowRadius
            ),
            center = Offset(cx + width * 0.34f, tlY + tlH * 0.5f),
            radius = glowRadius
        )
    }

    drawRoundRect(
        color = tlColor,
        topLeft = Offset(cx - width * 0.43f, tlY + tilt * 0.18f),
        size = Size(tlW, tlH),
        cornerRadius = CornerRadius(tlH * 0.35f)
    )
    drawRoundRect(
        color = tlColor,
        topLeft = Offset(cx + width * 0.43f - tlW, tlY - tilt * 0.18f),
        size = Size(tlW, tlH),
        cornerRadius = CornerRadius(tlH * 0.35f)
    )

    // Turn signal blinkers
    if (blinkOn && turnSignal < 0) {
        drawRoundRect(
            color = Color(0xFFFFB020),
            topLeft = Offset(cx - width * 0.46f, tlY + tilt * 0.18f),
            size = Size(width * 0.08f, tlH),
            cornerRadius = CornerRadius(tlH * 0.35f)
        )
    }
    if (blinkOn && turnSignal > 0) {
        drawRoundRect(
            color = Color(0xFFFFB020),
            topLeft = Offset(cx + width * 0.38f, tlY - tilt * 0.18f),
            size = Size(width * 0.08f, tlH),
            cornerRadius = CornerRadius(tlH * 0.35f)
        )
    }

    // Center LED brake light strip on hypercar/GT
    if (car.id == "hyperion_v12" || car.id == "stratos_r") {
        drawRect(
            color = if (isBraking) Color(0xFFFF3B30) else Color(0xFFB91C1C),
            topLeft = Offset(cx - width * 0.23f, tlY + tlH * 0.35f),
            size = Size(width * 0.46f, tlH * 0.32f)
        )
    }

    // Rear wing spoiler for sport coupes
    if (car.isCoupe) {
        val wingY = lowerTop - height * 0.04f
        drawRect(
            color = Color(0xFF111827),
            topLeft = Offset(cx - width * 0.30f, wingY + tilt * 0.2f),
            size = Size(width * 0.04f, height * 0.12f)
        )
        drawRect(
            color = Color(0xFF111827),
            topLeft = Offset(cx + width * 0.26f, wingY - tilt * 0.2f),
            size = Size(width * 0.04f, height * 0.12f)
        )
        drawRoundRect(
            color = if (car.id == "hyperion_v12") Color(0xFF0F172A) else shadeColor,
            topLeft = Offset(cx - width * 0.46f, wingY - height * 0.05f + tilt * 0.18f),
            size = Size(width * 0.92f, height * 0.075f),
            cornerRadius = CornerRadius(height * 0.03f)
        )
        drawLine(
            color = Color.White.copy(alpha = 0.28f),
            start = Offset(cx - width * 0.43f, wingY - height * 0.04f + tilt * 0.18f),
            end = Offset(cx + width * 0.43f, wingY - height * 0.04f - tilt * 0.18f),
            strokeWidth = 2f
        )
    }

    // Side mirrors
    val mirrorY = topY + height * 0.32f
    drawRoundRect(
        color = bodyColor,
        topLeft = Offset(cx - width * 0.47f, mirrorY + tilt * 0.25f),
        size = Size(width * 0.10f, height * 0.09f),
        cornerRadius = CornerRadius(8f)
    )
    drawRoundRect(
        color = bodyColor,
        topLeft = Offset(cx + width * 0.37f, mirrorY - tilt * 0.25f),
        size = Size(width * 0.10f, height * 0.09f),
        cornerRadius = CornerRadius(8f)
    )

    // Subtle metallic body edge outline
    drawPath(
        path = bodyPath,
        color = Color.White.copy(alpha = 0.10f),
        style = Stroke(width = 1.5f)
    )
}
