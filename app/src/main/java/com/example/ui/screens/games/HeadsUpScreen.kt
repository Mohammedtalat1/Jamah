package com.example.ui.screens.games

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ArabicGameBank
import com.example.data.GameId
import com.example.data.gameInfoById
import com.example.ui.components.CircularTimerRing
import com.example.ui.components.CountdownOverlay
import com.example.ui.components.GradientActionButton
import com.example.ui.components.JamaaTopBar
import com.example.ui.components.RulesBottomSheet
import com.example.ui.screens.GameSessionConfig
import com.example.ui.theme.HeadsUpEnd
import com.example.ui.theme.HeadsUpStart
import com.example.ui.theme.JamaaGold
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.util.SoundAndHaptics
import kotlinx.coroutines.delay

private enum class HeadsUpPhase { READY, COUNTDOWN, PLAYING, SUMMARY }

private data class HeadsUpResultItem(val word: String, val correct: Boolean)

@Composable
fun HeadsUpScreen(
    config: GameSessionConfig,
    sfx: SoundAndHaptics,
    onRoundComplete: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val gameInfo = remember { gameInfoById(GameId.HEADS_UP) }
    var restartKey by remember { mutableIntStateOf(0) }
    var showRules by remember { mutableStateOf(false) }

    val words = remember(restartKey, config.category) {
        ArabicGameBank.getAllWords(ArabicGameBank.headsUpWords, config.category)
    }
    var wordCursor by remember(restartKey) { mutableIntStateOf(0) }
    var phase by remember(restartKey) { mutableStateOf(HeadsUpPhase.READY) }
    var countdown by remember(restartKey) { mutableIntStateOf(3) }
    var remainingSeconds by remember(restartKey) { mutableIntStateOf(config.timerSeconds) }
    var flashColor by remember(restartKey) { mutableStateOf<Color?>(null) }
    var flashLabel by remember(restartKey) { mutableStateOf<String?>(null) }
    val results = remember(restartKey) { mutableStateListOf<HeadsUpResultItem>() }

    val currentWord = words[wordCursor % words.size]

    fun triggerAnswer(isCorrect: Boolean) {
        if (phase != HeadsUpPhase.PLAYING || flashColor != null) return
        if (isCorrect) {
            sfx.success()
            flashColor = SuccessGreen
            flashLabel = "صح! +1"
        } else {
            sfx.skip()
            flashColor = WarningAmber
            flashLabel = "تخطي"
        }
        results.add(HeadsUpResultItem(currentWord, isCorrect))
        wordCursor += 1
    }

    // Clear brief visual flash
    LaunchedEffect(flashColor) {
        if (flashColor != null) {
            delay(520)
            flashColor = null
            flashLabel = null
        }
    }

    // 3-2-1 Countdown
    LaunchedEffect(phase, restartKey) {
        if (phase == HeadsUpPhase.COUNTDOWN) {
            countdown = 3
            while (countdown > 0) {
                sfx.tick()
                delay(900)
                countdown -= 1
            }
            phase = HeadsUpPhase.PLAYING
        }
    }

    // Main round timer
    LaunchedEffect(phase, remainingSeconds) {
        if (phase == HeadsUpPhase.PLAYING && remainingSeconds > 0) {
            delay(1000)
            remainingSeconds -= 1
            if (remainingSeconds in 1..5) sfx.tick()
            if (remainingSeconds == 0) {
                sfx.fail()
                onRoundComplete()
                phase = HeadsUpPhase.SUMMARY
            }
        }
    }

    // Real Accelerometer Tilt Sensor (forehead tilt down = Correct, tilt up = Skip)
    DisposableEffect(phase) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val displayManager = context.getSystemService(DisplayManager::class.java)
        val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        var neutralReady = true
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                if (phase != HeadsUpPhase.PLAYING || event == null) return
                val rotation = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
                // Z axis faces out of screen: when held vertically on forehead, Z is near 0.
                // Tilting screen face down gives negative Z; tilting face up gives positive Z.
                val z = event.values[2]
                // Adjust slightly only if needed for display rotation sanity
                val tiltValue = when (rotation) {
                    Surface.ROTATION_0, Surface.ROTATION_90, Surface.ROTATION_270 -> z
                    else -> z
                }
                if (tiltValue in -3.5f..3.5f) {
                    neutralReady = true
                } else if (neutralReady && tiltValue <= -6.8f) {
                    neutralReady = false
                    triggerAnswer(isCorrect = true)
                } else if (neutralReady && tiltValue >= 6.8f) {
                    neutralReady = false
                    triggerAnswer(isCorrect = false)
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        if (phase == HeadsUpPhase.PLAYING && accelerometer != null) {
            sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_UI)
        }
        onDispose {
            sensorManager?.unregisterListener(listener)
        }
    }

    val bgColor by animateColorAsState(
        targetValue = flashColor ?: MaterialTheme.colorScheme.background,
        label = "headsup_bg"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            JamaaTopBar(
                title = "على راسك",
                subtitle = config.category,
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
                    HeadsUpPhase.READY -> {
                        Spacer(Modifier.height(10.dp))
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(92.dp)
                                    .clip(RoundedCornerShape(26.dp))
                                    .background(Brush.linearGradient(listOf(HeadsUpStart, HeadsUpEnd))),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ScreenRotation,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(48.dp)
                                )
                            }
                            Spacer(Modifier.height(20.dp))
                            Text(
                                text = "ضع الهاتف على جبهتك!",
                                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.ArrowDownward, null, tint = SuccessGreen)
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            "أمِل الشاشة للأسفل (أو اضغط صح) = إجابة صحيحة",
                                            style = MaterialTheme.typography.bodyLarge
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.ArrowUpward, null, tint = WarningAmber)
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            "أمِل الشاشة للأعلى (أو اضغط تخطي) = كلمة جديدة",
                                            style = MaterialTheme.typography.bodyLarge
                                        )
                                    }
                                }
                            }
                        }

                        GradientActionButton(
                            text = "ابدأ العد التنازلي",
                            startColor = HeadsUpStart,
                            endColor = HeadsUpEnd,
                            onClick = {
                                results.clear()
                                remainingSeconds = config.timerSeconds
                                phase = HeadsUpPhase.COUNTDOWN
                            },
                            modifier = Modifier.testTag("headsup_start_btn")
                        )
                    }

                    HeadsUpPhase.COUNTDOWN -> Unit

                    HeadsUpPhase.PLAYING -> {
                        val correctCount = results.count { it.correct }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = SuccessGreen.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = "صح: $correctCount",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (flashColor != null) Color.White else SuccessGreen,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                            CircularTimerRing(
                                remainingSeconds = remainingSeconds,
                                totalSeconds = config.timerSeconds,
                                activeColor = HeadsUpStart,
                                size = 80.dp
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(vertical = 20.dp)
                                .clip(RoundedCornerShape(34.dp))
                                .background(
                                    if (flashColor != null) Brush.linearGradient(listOf(flashColor!!, flashColor!!))
                                    else Brush.linearGradient(listOf(HeadsUpStart, HeadsUpEnd))
                                )
                                .clickable { triggerAnswer(isCorrect = true) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = flashLabel ?: currentWord,
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontSize = 44.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    lineHeight = 54.sp
                                ),
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(24.dp)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Button(
                                onClick = { triggerAnswer(isCorrect = true) },
                                shape = RoundedCornerShape(20.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                                modifier = Modifier
                                    .weight(1.2f)
                                    .height(68.dp)
                                    .testTag("headsup_correct_btn")
                            ) {
                                Icon(Icons.Rounded.Check, null, tint = Color.White)
                                Spacer(Modifier.width(6.dp))
                                Text("صح (+1)", style = MaterialTheme.typography.titleLarge, color = Color.White)
                            }
                            Button(
                                onClick = { triggerAnswer(isCorrect = false) },
                                shape = RoundedCornerShape(20.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = WarningAmber),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(68.dp)
                                    .testTag("headsup_skip_btn")
                            ) {
                                Icon(Icons.Rounded.SkipNext, null, tint = Color.Black)
                                Spacer(Modifier.width(4.dp))
                                Text("تخطي", style = MaterialTheme.typography.titleMedium, color = Color.Black)
                            }
                        }
                    }

                    HeadsUpPhase.SUMMARY -> {
                        val score = results.count { it.correct }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(26.dp))
                                    .background(Brush.linearGradient(listOf(HeadsUpStart, HeadsUpEnd)))
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Rounded.EmojiEvents, null, tint = Color.White, modifier = Modifier.size(56.dp))
                                    Spacer(Modifier.height(6.dp))
                                    Text("مجموع نقاطك", style = MaterialTheme.typography.titleMedium, color = Color.White.copy(alpha = 0.9f))
                                    Text(
                                        text = "$score من ${results.size}",
                                        style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = Color.White
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (results.isEmpty()) {
                                        Text("جرّب مرة ثانية وأسرع في التخمين!", style = MaterialTheme.typography.bodyMedium)
                                    }
                                    results.forEach { item ->
                                        Text(
                                            text = if (item.correct) "✓ ${item.word}" else "— ${item.word}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (item.correct) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            GradientActionButton(
                                text = "جولة جديدة",
                                startColor = HeadsUpStart,
                                endColor = HeadsUpEnd,
                                onClick = { restartKey += 1 },
                                icon = { Icon(Icons.Rounded.Refresh, null, tint = Color.White) }
                            )
                            Button(
                                onClick = onExit,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                    contentColor = MaterialTheme.colorScheme.onSurface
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

        if (phase == HeadsUpPhase.COUNTDOWN) {
            CountdownOverlay(count = countdown, accentColor = JamaaGold, subtitle = "ارفع الجوال على جبهتك!")
        }
    }

    if (showRules) {
        RulesBottomSheet(game = gameInfo, onDismiss = { showRules = false })
    }
}
