package com.careycarroll.gymclubidle.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.careycarroll.gymclubidle.domain.GameConfig
import com.careycarroll.gymclubidle.domain.GameEngine
import com.careycarroll.gymclubidle.domain.GameState
import com.careycarroll.gymclubidle.domain.ZoneId
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun RoomStageCanvas(
    state: GameState,
    popups: List<FloatingPopup>,
    onTapStage: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeId = state.activeFloorId
    val floorDef = GameConfig.floorDef(activeId)
    val floorState = state.floors[activeId]
    val bro = GameConfig.gymBros.firstOrNull { it.zoneId == floorDef.zoneId }
    val hasBro = bro != null && bro.id in state.recruitedBros
    val ratePerSec = GameEngine.floorRatePerSec(state, activeId)
    val cycleProgress = (floorState?.cycleProgress ?: 0.0).toFloat().coerceIn(0f, 1f)

    var frameNowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(popups.isNotEmpty()) {
        while (popups.isNotEmpty()) {
            frameNowMs = System.currentTimeMillis()
            delay(33L)
        }
    }

    val palette = zonePalette(floorDef.zoneId)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        tonalElevation = 4.dp,
        color = palette.wall
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val boxW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val boxH = constraints.maxHeight.toFloat().coerceAtLeast(1f)

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(activeId) {
                        detectTapGestures { offset ->
                            val xf = (offset.x / size.width.toFloat()).coerceIn(0.12f, 0.88f)
                            val yf = (offset.y / size.height.toFloat()).coerceIn(0.18f, 0.72f)
                            onTapStage(xf, yf)
                        }
                    }
            ) {
                val w = size.width
                val h = size.height
                val floorY = h * 0.74f

                // Subtle overhead gym spotlight
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            palette.accent.copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = floorY
                    ),
                    size = Size(w, floorY)
                )

                // Floor & baseboard
                drawRect(
                    color = palette.floor,
                    topLeft = Offset(0f, floorY),
                    size = Size(w, h - floorY)
                )
                drawLine(
                    color = palette.accent.copy(alpha = 0.45f),
                    start = Offset(0f, floorY),
                    end = Offset(w, floorY),
                    strokeWidth = 4f
                )

                // Zone-specific equipment props
                drawZoneEquipment(floorDef.zoneId, palette.accent, w, floorY)

                // Animated lifter / athlete
                val phase = sin(cycleProgress * 2f * PI.toFloat())
                drawLifter(
                    centerX = w * 0.46f,
                    floorY = floorY,
                    liftPhase = phase,
                    accent = palette.accent,
                    hasBarbell = floorDef.zoneId in setOf(
                        ZoneId.POWER_RACK,
                        ZoneId.BENCH,
                        ZoneId.DUMBBELL,
                        ZoneId.CROSSFIT
                    )
                )

                // Persistent Gym Bro in right slot
                if (hasBro) {
                    drawGymBro(
                        centerX = w * 0.78f,
                        floorY = floorY,
                        bob = sin(cycleProgress * 4f * PI.toFloat()) * 5f,
                        accent = Color(0xFFFFC107)
                    )
                }
            }

            // Minimal top-left floor badge + top-right bro badge
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${floorDef.zoneId.displayName} • ${floorDef.name}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    val dropMix = if (floorDef.secondaryZone != null) {
                        "${(floorDef.primaryWeight * 100).toInt()}% ${floorDef.primaryZone.currencyName} / ${(floorDef.secondaryWeight * 100).toInt()}% ${floorDef.secondaryZone.currencyName}"
                    } else {
                        "100% ${floorDef.primaryZone.currencyName}"
                    }
                    Text(
                        text = "Lv.${floorState?.level ?: 1} • $${ratePerSec.format()}/s • $dropMix",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }
                if (hasBro) {
                    Surface(
                        color = Color(0xFFFFC107).copy(alpha = 0.22f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "${bro!!.name}: \"${bro.hypeLine}\"",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFFE082),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Floating tap / cycle popups positioned relative to actual canvas dimensions
            for (popup in popups) {
                val age = ((frameNowMs - popup.createdAtMs) / 900f).coerceIn(0f, 1f)
                val alpha = (1f - age).coerceIn(0f, 1f)
                val px = (popup.xFraction * boxW).roundToInt() - 40
                val py = (popup.yFraction * boxH - 90f * age).roundToInt()
                Text(
                    text = popup.text,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (popup.isTap) {
                        Color(0xFF80CBC4).copy(alpha = alpha)
                    } else {
                        Color(0xFFA5D6A7).copy(alpha = alpha)
                    },
                    modifier = Modifier.offset { IntOffset(px, py) }
                )
            }

            // Clean bottom cycle bar
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Floor ${activeId + 1}/${GameConfig.floors.size} • Tap anywhere to rep",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "${(cycleProgress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
                Spacer(modifier = Modifier.height(5.dp))
                LinearProgressIndicator(
                    progress = { cycleProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp),
                    color = palette.accent,
                    trackColor = Color.White.copy(alpha = 0.18f),
                    strokeCap = StrokeCap.Round
                )
            }
        }
    }
}

private data class ZonePalette(
    val wall: Color,
    val floor: Color,
    val accent: Color
)

private fun zonePalette(zoneId: ZoneId): ZonePalette = when (zoneId) {
    ZoneId.LOCKER -> ZonePalette(Color(0xFF1A2430), Color(0xFF263545), Color(0xFF4FC3F7))
    ZoneId.BODYWEIGHT -> ZonePalette(Color(0xFF182625), Color(0xFF233836), Color(0xFF4DB6AC))
    ZoneId.CARDIO -> ZonePalette(Color(0xFF1E202E), Color(0xFF2C3042), Color(0xFF81C784))
    ZoneId.CYCLE -> ZonePalette(Color(0xFF241A33), Color(0xFF34254A), Color(0xFFCE93D8))
    ZoneId.DUMBBELL -> ZonePalette(Color(0xFF261F1C), Color(0xFF382C27), Color(0xFFFFB74D))
    ZoneId.BENCH -> ZonePalette(Color(0xFF261C22), Color(0xFF382831), Color(0xFFF06292))
    ZoneId.POWER_RACK -> ZonePalette(Color(0xFF26181A), Color(0xFF382326), Color(0xFFE57373))
    ZoneId.CROSSFIT -> ZonePalette(Color(0xFF221F18), Color(0xFF342F23), Color(0xFFFFCA28))
    ZoneId.YOGA -> ZonePalette(Color(0xFF172825), Color(0xFF223A36), Color(0xFF80CBC4))
    ZoneId.POOL -> ZonePalette(Color(0xFF102838), Color(0xFF183D55), Color(0xFF4DD0E1))
    ZoneId.SAUNA -> ZonePalette(Color(0xFF301E13), Color(0xFF452B1B), Color(0xFFFFCC80))
    ZoneId.TANNING -> ZonePalette(Color(0xFF302116), Color(0xFF473120), Color(0xFFFFAB40))
    ZoneId.POSING -> ZonePalette(Color(0xFF201A29), Color(0xFF30263E), Color(0xFFFFD54F))
}

private fun DrawScope.drawZoneEquipment(
    zoneId: ZoneId,
    accent: Color,
    w: Float,
    floorY: Float
) {
    when (zoneId) {
        ZoneId.LOCKER -> {
            for (i in 0..3) {
                val x = w * (0.08f + i * 0.08f)
                drawRoundRect(
                    color = accent.copy(alpha = 0.25f),
                    topLeft = Offset(x, floorY - 140f),
                    size = Size(38f, 140f),
                    cornerRadius = CornerRadius(6f, 6f)
                )
            }
        }
        ZoneId.BODYWEIGHT -> {
            // Pull-up rig
            drawLine(accent.copy(alpha = 0.5f), Offset(w * 0.28f, floorY), Offset(w * 0.28f, floorY - 165f), strokeWidth = 10f)
            drawLine(accent.copy(alpha = 0.5f), Offset(w * 0.64f, floorY), Offset(w * 0.64f, floorY - 165f), strokeWidth = 10f)
            drawLine(accent.copy(alpha = 0.6f), Offset(w * 0.28f, floorY - 165f), Offset(w * 0.64f, floorY - 165f), strokeWidth = 10f)
        }
        ZoneId.CARDIO, ZoneId.CYCLE -> {
            // Treadmill / Bike base + console
            drawRoundRect(
                color = accent.copy(alpha = 0.30f),
                topLeft = Offset(w * 0.34f, floorY - 24f),
                size = Size(w * 0.26f, 24f),
                cornerRadius = CornerRadius(8f, 8f)
            )
            drawLine(accent.copy(alpha = 0.45f), Offset(w * 0.56f, floorY - 24f), Offset(w * 0.60f, floorY - 110f), strokeWidth = 9f)
        }
        ZoneId.POWER_RACK, ZoneId.BENCH, ZoneId.DUMBBELL, ZoneId.CROSSFIT -> {
            drawRect(accent.copy(alpha = 0.42f), Offset(w * 0.32f, floorY - 165f), Size(12f, 165f))
            drawRect(accent.copy(alpha = 0.42f), Offset(w * 0.60f, floorY - 165f), Size(12f, 165f))
            drawRect(accent.copy(alpha = 0.42f), Offset(w * 0.32f, floorY - 165f), Size(w * 0.28f + 12f, 10f))
        }
        ZoneId.POOL -> {
            drawRect(Color(0xFF29B6F6).copy(alpha = 0.35f), Offset(w * 0.06f, floorY - 28f), Size(w * 0.88f, 28f))
        }
        ZoneId.TANNING, ZoneId.SAUNA -> {
            drawRoundRect(
                color = accent.copy(alpha = 0.24f),
                topLeft = Offset(w * 0.12f, floorY - 140f),
                size = Size(85f, 140f),
                cornerRadius = CornerRadius(12f, 12f)
            )
        }
        ZoneId.POSING -> {
            // Stage mirror frame
            drawRoundRect(
                color = accent.copy(alpha = 0.20f),
                topLeft = Offset(w * 0.22f, floorY - 175f),
                size = Size(w * 0.48f, 160f),
                cornerRadius = CornerRadius(8f, 8f)
            )
        }
        ZoneId.YOGA -> {
            drawRoundRect(
                color = accent.copy(alpha = 0.35f),
                topLeft = Offset(w * 0.32f, floorY - 12f),
                size = Size(w * 0.28f, 12f),
                cornerRadius = CornerRadius(6f, 6f)
            )
        }
    }
}

private fun DrawScope.drawLifter(
    centerX: Float,
    floorY: Float,
    liftPhase: Float,
    accent: Color,
    hasBarbell: Boolean
) {
    val squatDrop = (1f - liftPhase) * 14f
    val headY = floorY - 122f + squatDrop
    val shoulderY = floorY - 96f + squatDrop
    val hipY = floorY - 50f + squatDrop * 0.6f

    drawLine(Color.White, Offset(centerX - 16f, floorY), Offset(centerX - 8f, hipY), strokeWidth = 9f, cap = StrokeCap.Round)
    drawLine(Color.White, Offset(centerX + 16f, floorY), Offset(centerX + 8f, hipY), strokeWidth = 9f, cap = StrokeCap.Round)
    drawLine(accent, Offset(centerX, hipY), Offset(centerX, shoulderY), strokeWidth = 13f, cap = StrokeCap.Round)

    val handY = shoulderY - 22f + liftPhase * 15f
    drawLine(Color.White, Offset(centerX - 8f, shoulderY), Offset(centerX - 32f, handY), strokeWidth = 8f, cap = StrokeCap.Round)
    drawLine(Color.White, Offset(centerX + 8f, shoulderY), Offset(centerX + 32f, handY), strokeWidth = 8f, cap = StrokeCap.Round)
    drawCircle(color = Color(0xFFFFCCBC), radius = 15f, center = Offset(centerX, headY))

    if (hasBarbell) {
        drawLine(Color.LightGray, Offset(centerX - 62f, handY), Offset(centerX + 62f, handY), strokeWidth = 6f, cap = StrokeCap.Round)
        drawCircle(color = accent, radius = 11f, center = Offset(centerX - 62f, handY))
        drawCircle(color = accent, radius = 11f, center = Offset(centerX + 62f, handY))
    }
}

private fun DrawScope.drawGymBro(
    centerX: Float,
    floorY: Float,
    bob: Float,
    accent: Color
) {
    val headY = floorY - 108f + bob
    val shoulderY = floorY - 84f + bob
    val hipY = floorY - 44f
    drawLine(Color.White, Offset(centerX - 11f, floorY), Offset(centerX - 5f, hipY), strokeWidth = 7f, cap = StrokeCap.Round)
    drawLine(Color.White, Offset(centerX + 11f, floorY), Offset(centerX + 5f, hipY), strokeWidth = 7f, cap = StrokeCap.Round)
    drawLine(accent, Offset(centerX, hipY), Offset(centerX, shoulderY), strokeWidth = 11f, cap = StrokeCap.Round)
    drawCircle(color = Color(0xFFFFE0B2), radius = 13f, center = Offset(centerX, headY))
}
