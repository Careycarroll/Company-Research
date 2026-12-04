package com.careycarroll.gymclubidle.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.careycarroll.gymclubidle.domain.GameConfig
import com.careycarroll.gymclubidle.domain.GameEngine
import com.careycarroll.gymclubidle.domain.GameState
import com.careycarroll.gymclubidle.domain.RoomId
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun RoomStageCanvas(
    state: GameState,
    popups: List<FloatingPopup>,
    onTapStage: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeId = state.activeRoom
    val roomDef = GameConfig.roomDef(activeId)
    val roomState = state.rooms[activeId]
    val bro = GameConfig.gymBros.firstOrNull { it.roomId == activeId }
    val hasBro = bro != null && roomState?.broRecruited == true
    val ratePerSec = GameEngine.roomRatePerSec(state, activeId)
    val cycleProgress = (roomState?.cycleProgress ?: 0.0).toFloat().coerceIn(0f, 1f)

    var frameNowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(popups.isNotEmpty()) {
        while (popups.isNotEmpty()) {
            frameNowMs = System.currentTimeMillis()
            delay(33L)
        }
    }

    val palette = roomPalette(activeId)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 4.dp,
        color = palette.wall
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(activeId) {
                        detectTapGestures { offset ->
                            val xf = (offset.x / size.width.toFloat()).coerceIn(0.1f, 0.9f)
                            val yf = (offset.y / size.height.toFloat()).coerceIn(0.15f, 0.75f)
                            onTapStage(xf, yf)
                        }
                    }
            ) {
                val w = size.width
                val h = size.height
                val floorY = h * 0.76f

                // Floor
                drawRect(
                    color = palette.floor,
                    topLeft = Offset(0f, floorY),
                    size = Size(w, h - floorY)
                )
                drawLine(
                    color = palette.accent.copy(alpha = 0.4f),
                    start = Offset(0f, floorY),
                    end = Offset(w, floorY),
                    strokeWidth = 3f
                )

                // Room-specific equipment backdrop
                drawRoomEquipment(activeId, palette.accent, w, floorY)

                // Animated lifter / member
                val phase = sin(cycleProgress * 2f * PI.toFloat())
                drawLifter(
                    centerX = w * 0.50f,
                    floorY = floorY,
                    liftPhase = phase,
                    accent = palette.accent,
                    hasBarbell = activeId == RoomId.HEAVY_LIFT || activeId == RoomId.DUMBBELL
                )

                // Optional Gym Bro slot on the right
                if (hasBro) {
                    drawGymBro(
                        centerX = w * 0.80f,
                        floorY = floorY,
                        bob = sin(cycleProgress * 4f * PI.toFloat()) * 4f,
                        accent = Color(0xFFFFC107)
                    )
                }
            }

            // Room header overlay
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${roomDef.name} • Lv.${roomState?.level ?: 1}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "${roomDef.subtitle} • $${ratePerSec.format()}/s",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }
                if (hasBro) {
                    Surface(
                        color = Color(0xFFFFC107).copy(alpha = 0.2f),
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

            // Floating tap / cycle popups
            Box(modifier = Modifier.fillMaxSize()) {
                for (popup in popups) {
                    val age = ((frameNowMs - popup.createdAtMs) / 900f).coerceIn(0f, 1f)
                    val alpha = (1f - age).coerceIn(0f, 1f)
                    val yOffset = -42f * age
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                start = (popup.xFraction * 240).dp,
                                top = ((popup.yFraction * 160) + yOffset).dp
                            )
                    ) {
                        Text(
                            text = popup.text,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (popup.isTap) {
                                Color(0xFF80CBC4).copy(alpha = alpha)
                            } else {
                                Color(0xFFA5D6A7).copy(alpha = alpha)
                            }
                        )
                    }
                }
            }

            // Bottom cycle progress + tap hint
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Tap stage to rep faster",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "${(cycleProgress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { cycleProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp),
                    color = palette.accent,
                    trackColor = Color.White.copy(alpha = 0.2f),
                    strokeCap = StrokeCap.Round
                )
            }
        }
    }
}

private data class RoomPalette(
    val wall: Color,
    val floor: Color,
    val accent: Color
)

private fun roomPalette(roomId: RoomId): RoomPalette = when (roomId) {
    RoomId.LOCKER -> RoomPalette(Color(0xFF1F2A36), Color(0xFF2B3A4A), Color(0xFF4FC3F7))
    RoomId.CARDIO -> RoomPalette(Color(0xFF232533), Color(0xFF323548), Color(0xFF81C784))
    RoomId.CYCLE -> RoomPalette(Color(0xFF281D38), Color(0xFF39294F), Color(0xFFCE93D8))
    RoomId.DUMBBELL -> RoomPalette(Color(0xFF2B2320), Color(0xFF3E312C), Color(0xFFFFB74D))
    RoomId.HEAVY_LIFT -> RoomPalette(Color(0xFF2B1C1E), Color(0xFF3D272A), Color(0xFFE57373))
    RoomId.YOGA -> RoomPalette(Color(0xFF1B2E2B), Color(0xFF26403C), Color(0xFF80CBC4))
    RoomId.POOL -> RoomPalette(Color(0xFF132D3E), Color(0xFF1B455F), Color(0xFF4DD0E1))
    RoomId.SAUNA -> RoomPalette(Color(0xFF362216), Color(0xFF4D3120), Color(0xFFFFCC80))
    RoomId.POSING -> RoomPalette(Color(0xFF241D2E), Color(0xFF352A44), Color(0xFFFFD54F))
}

private fun DrawScope.drawRoomEquipment(
    roomId: RoomId,
    accent: Color,
    w: Float,
    floorY: Float
) {
    when (roomId) {
        RoomId.LOCKER -> {
            for (i in 0..3) {
                val x = w * (0.10f + i * 0.08f)
                drawRoundRect(
                    color = accent.copy(alpha = 0.28f),
                    topLeft = Offset(x, floorY - 110f),
                    size = Size(32f, 110f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }
        }
        RoomId.HEAVY_LIFT, RoomId.DUMBBELL -> {
            // Power rack uprights
            drawRect(
                color = accent.copy(alpha = 0.45f),
                topLeft = Offset(w * 0.36f, floorY - 135f),
                size = Size(10f, 135f)
            )
            drawRect(
                color = accent.copy(alpha = 0.45f),
                topLeft = Offset(w * 0.62f, floorY - 135f),
                size = Size(10f, 135f)
            )
            drawRect(
                color = accent.copy(alpha = 0.45f),
                topLeft = Offset(w * 0.36f, floorY - 135f),
                size = Size(w * 0.26f + 10f, 8f)
            )
        }
        RoomId.POOL -> {
            drawRect(
                color = Color(0xFF29B6F6).copy(alpha = 0.35f),
                topLeft = Offset(w * 0.08f, floorY - 22f),
                size = Size(w * 0.84f, 22f)
            )
        }
        else -> {
            drawRoundRect(
                color = accent.copy(alpha = 0.22f),
                topLeft = Offset(w * 0.12f, floorY - 85f),
                size = Size(70f, 85f),
                cornerRadius = CornerRadius(8f, 8f)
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
    val squatDrop = (1f - liftPhase) * 10f
    val headY = floorY - 96f + squatDrop
    val shoulderY = floorY - 76f + squatDrop
    val hipY = floorY - 40f + squatDrop * 0.6f

    // Legs
    drawLine(Color.White, Offset(centerX - 12f, floorY), Offset(centerX - 6f, hipY), strokeWidth = 7f, cap = StrokeCap.Round)
    drawLine(Color.White, Offset(centerX + 12f, floorY), Offset(centerX + 6f, hipY), strokeWidth = 7f, cap = StrokeCap.Round)

    // Torso
    drawLine(accent, Offset(centerX, hipY), Offset(centerX, shoulderY), strokeWidth = 10f, cap = StrokeCap.Round)

    // Arms
    val handY = shoulderY - 18f + liftPhase * 12f
    drawLine(Color.White, Offset(centerX - 6f, shoulderY), Offset(centerX - 24f, handY), strokeWidth = 6f, cap = StrokeCap.Round)
    drawLine(Color.White, Offset(centerX + 6f, shoulderY), Offset(centerX + 24f, handY), strokeWidth = 6f, cap = StrokeCap.Round)

    // Head
    drawCircle(color = Color(0xFFFFCCBC), radius = 12f, center = Offset(centerX, headY))

    if (hasBarbell) {
        drawLine(Color.LightGray, Offset(centerX - 48f, handY), Offset(centerX + 48f, handY), strokeWidth = 5f, cap = StrokeCap.Round)
        drawCircle(color = accent, radius = 9f, center = Offset(centerX - 48f, handY))
        drawCircle(color = accent, radius = 9f, center = Offset(centerX + 48f, handY))
    }
}

private fun DrawScope.drawGymBro(
    centerX: Float,
    floorY: Float,
    bob: Float,
    accent: Color
) {
    val headY = floorY - 86f + bob
    val shoulderY = floorY - 68f + bob
    val hipY = floorY - 36f
    drawLine(Color.White, Offset(centerX - 9f, floorY), Offset(centerX - 4f, hipY), strokeWidth = 6f, cap = StrokeCap.Round)
    drawLine(Color.White, Offset(centerX + 9f, floorY), Offset(centerX + 4f, hipY), strokeWidth = 6f, cap = StrokeCap.Round)
    drawLine(accent, Offset(centerX, hipY), Offset(centerX, shoulderY), strokeWidth = 9f, cap = StrokeCap.Round)
    drawCircle(color = Color(0xFFFFE0B2), radius = 11f, center = Offset(centerX, headY))
}
