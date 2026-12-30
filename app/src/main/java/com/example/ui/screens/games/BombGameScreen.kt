package com.example.ui.screens.games

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwipeRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ArabicGameBank
import com.example.data.GameId
import com.example.data.gameInfoById
import com.example.ui.components.GradientActionButton
import com.example.ui.components.JamaaTopBar
import com.example.ui.components.PlayerAvatar
import com.example.ui.components.RulesBottomSheet
import com.example.ui.screens.GameSessionConfig
import com.example.ui.theme.BombEnd
import com.example.ui.theme.BombStart
import com.example.ui.theme.DangerRed
import com.example.ui.theme.JamaaGold
import com.example.util.SoundAndHaptics
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import kotlin.random.Random

private enum class BombPhase { READY, TICKING, EXPLODED }

@Composable
fun BombGameScreen(
    config: GameSessionConfig,
    sfx: SoundAndHaptics,
    onRoundComplete: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gameInfo = remember { gameInfoById(GameId.BOMB) }
    var roundKey by remember { mutableIntStateOf(0) }
    var showRules by remember { mutableStateOf(false) }

    val topics = remember { ArabicGameBank.bombTopics.shuffled() }
    val topic = remember(roundKey) { topics[roundKey % topics.size] }
    var phase by remember(roundKey) { mutableStateOf(BombPhase.READY) }
    var currentPlayerIdx by remember(roundKey) { mutableIntStateOf(0) }
    var passesCount by remember(roundKey) { mutableIntStateOf(0) }
    var intensity by remember(roundKey) { mutableIntStateOf(0) } // 0 calm, 1 warm, 2 critical

    val currentPlayerName = config.players[currentPlayerIdx % config.players.size]

    LaunchedEffect(phase, roundKey) {
        if (phase == BombPhase.TICKING) {
            val totalMs = Random.nextLong(15_000L, 38_000L)
            var elapsed = 0L
            while (elapsed < totalMs) {
                val ratio = elapsed.toFloat() / totalMs.toFloat()
                val stepDelay = when {
                    ratio > 0.78f -> {
                        intensity = 2
                        240L
                    }
                    ratio > 0.45f -> {
                        intensity = 1
                        480L
                    }
                    else -> {
                        intensity = 0
                        820L
                    }
                }
                sfx.tick()
                delay(stepDelay)
                elapsed += stepDelay
            }
            sfx.explode()
            onRoundComplete()
            phase = BombPhase.EXPLODED
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "bomb_pulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (intensity) {
                    2 -> 180
                    1 -> 340
                    else -> 600
                },
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )
    val shakeOffset by infiniteTransition.animateFloat(
        initialValue = if (phase == BombPhase.TICKING && intensity == 2) -9f else 0f,
        targetValue = if (phase == BombPhase.TICKING && intensity == 2) 9f else 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(65),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shake"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                if (phase == BombPhase.EXPLODED) Color(0xFF4A0A0A)
                else MaterialTheme.colorScheme.background
            )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            JamaaTopBar(
                title = "القنبلة",
                subtitle = if (phase == BombPhase.TICKING) "تمريرات: $passesCount" else "تحدي السرعة العشوائي",
                onBack = onExit,
                onRulesClick = { showRules = true }
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(20.dp)
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                when (phase) {
                    BombPhase.READY -> {
                        Spacer(Modifier.height(8.dp))
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            AnimatedBombCanvas(scale = 1f, intensity = 0, exploded = false)
                            Spacer(Modifier.height(20.dp))
                            Text(
                                text = "الفئة المطلوبة:",
                                style = MaterialTheme.typography.labelLarge,
                                color = BombEnd
                            )
                            Spacer(Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = topic,
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(20.dp)
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "اذكر مثالاً صحيحاً وغير مكرر ثم اضغط «تم! مرر» وأعطِ الهاتف للي بعدك!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }

                        GradientActionButton(
                            text = "أشعل الفتيل وابدأ!",
                            startColor = BombStart,
                            endColor = BombEnd,
                            onClick = { phase = BombPhase.TICKING },
                            icon = { Icon(Icons.Rounded.LocalFireDepartment, null, tint = Color.White) },
                            modifier = Modifier.testTag("bomb_start_btn")
                        )
                    }

                    BombPhase.TICKING -> {
                        // Current Holder Pill
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = BombStart.copy(alpha = 0.2f),
                            modifier = Modifier.padding(top = 6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                PlayerAvatar(currentPlayerName, currentPlayerIdx, 32.dp)
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "مع $currentPlayerName الآن!",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = BombEnd
                                )
                            }
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.offset { IntOffset(shakeOffset.roundToInt(), 0) }
                        ) {
                            AnimatedBombCanvas(scale = pulse, intensity = intensity, exploded = false)
                            Spacer(Modifier.height(18.dp))
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "اذكر سريعاً:",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = BombEnd
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = topic,
                                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }

                        GradientActionButton(
                            text = "تم! مرر الهاتف",
                            startColor = BombStart,
                            endColor = BombEnd,
                            onClick = {
                                sfx.lightTap()
                                currentPlayerIdx += 1
                                passesCount += 1
                            },
                            height = 72.dp,
                            icon = { Icon(Icons.Rounded.SwipeRight, null, tint = Color.White, modifier = Modifier.size(26.dp)) },
                            modifier = Modifier.testTag("bomb_pass_btn")
                        )
                    }

                    BombPhase.EXPLODED -> {
                        Spacer(Modifier.height(8.dp))
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            AnimatedBombCanvas(scale = 1.15f, intensity = 2, exploded = true)
                            Spacer(Modifier.height(18.dp))
                            Text(
                                text = "بوووووم! 💥",
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 42.sp
                                ),
                                color = JamaaGold
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "انفجرت القنبلة بيد $currentPlayerName!",
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "نجحتوا في تمريرها $passesCount مرة قبل الانفجار!",
                                style = MaterialTheme.typography.bodyLarge,
                                color = Color.White.copy(alpha = 0.85f),
                                textAlign = TextAlign.Center
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            GradientActionButton(
                                text = "جولة جديدة",
                                startColor = BombStart,
                                endColor = BombEnd,
                                onClick = { roundKey += 1 },
                                icon = { Icon(Icons.Rounded.Refresh, null, tint = Color.White) },
                                modifier = Modifier.testTag("bomb_play_again")
                            )
                            Button(
                                onClick = onExit,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White.copy(alpha = 0.16f),
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(16.dp),
                                contentPadding = PaddingValues(vertical = 14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("العودة للرئيسية", style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRules) {
        RulesBottomSheet(game = gameInfo, onDismiss = { showRules = false })
    }
}

@Composable
private fun AnimatedBombCanvas(
    scale: Float,
    intensity: Int,
    exploded: Boolean
) {
    val glowColor = when {
        exploded -> Color(0xFFFFB300)
        intensity == 2 -> DangerRed
        intensity == 1 -> BombEnd
        else -> Color(0xFFFF7A2F)
    }
    Canvas(modifier = Modifier.size(190.dp)) {
        val center = Offset(size.width / 2f, size.height * 0.56f)
        val radius = (size.minDimension * 0.34f) * scale

        // Outer aura
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(glowColor.copy(alpha = if (exploded) 0.75f else 0.32f), Color.Transparent),
                center = center,
                radius = radius * 1.9f
            ),
            radius = radius * 1.9f,
            center = center
        )

        if (!exploded) {
            // Fuse line
            val fusePath = Path().apply {
                moveTo(center.x, center.y - radius)
                quadraticTo(
                    center.x + radius * 0.35f,
                    center.y - radius * 1.55f,
                    center.x + radius * 0.85f,
                    center.y - radius * 1.35f
                )
            }
            drawPath(
                path = fusePath,
                color = Color(0xFFD7CCC8),
                style = Stroke(width = 10f, cap = StrokeCap.Round)
            )
            // Spark
            val sparkPos = Offset(center.x + radius * 0.85f, center.y - radius * 1.35f)
            drawCircle(color = JamaaGold, radius = 16f * scale, center = sparkPos)
            drawCircle(color = Color.White, radius = 7f * scale, center = sparkPos)

            // Bomb body
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF454B6B), Color(0xFF151829)),
                    center = Offset(center.x - radius * 0.3f, center.y - radius * 0.3f),
                    radius = radius * 1.35f
                ),
                radius = radius,
                center = center
            )
            // Metallic cap
            drawRoundRect(
                color = Color(0xFF2B304D),
                topLeft = Offset(center.x - radius * 0.28f, center.y - radius * 1.1f),
                size = androidx.compose.ui.geometry.Size(radius * 0.56f, radius * 0.28f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(10f, 10f)
            )
            // Gloss highlight
            drawCircle(
                color = Color.White.copy(alpha = 0.22f),
                radius = radius * 0.18f,
                center = Offset(center.x - radius * 0.34f, center.y - radius * 0.32f)
            )
        } else {
            // Burst star circles
            drawCircle(color = Color(0xFFFF5722), radius = radius * 1.25f, center = center)
            drawCircle(color = Color(0xFFFFB300), radius = radius * 0.9f, center = center)
            drawCircle(color = Color(0xFFFFF59D), radius = radius * 0.5f, center = center)
        }
    }
}
