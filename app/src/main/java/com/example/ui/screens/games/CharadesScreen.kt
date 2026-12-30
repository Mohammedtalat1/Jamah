package com.example.ui.screens.games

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ArabicGameBank
import com.example.data.GameId
import com.example.data.gameInfoById
import com.example.ui.components.CircularTimerRing
import com.example.ui.components.GradientActionButton
import com.example.ui.components.JamaaTopBar
import com.example.ui.components.RulesBottomSheet
import com.example.ui.screens.GameSessionConfig
import com.example.ui.theme.CharadesEnd
import com.example.ui.theme.CharadesStart
import com.example.ui.theme.JamaaGold
import com.example.ui.theme.SuccessGreen
import com.example.util.SoundAndHaptics
import kotlinx.coroutines.delay

private enum class CharadesPhase { READY, PLAYING, TURN_SUMMARY, FINAL }

@Composable
fun CharadesScreen(
    config: GameSessionConfig,
    sfx: SoundAndHaptics,
    onRoundComplete: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gameInfo = remember { gameInfoById(GameId.CHARADES) }
    var restartKey by remember { mutableIntStateOf(0) }
    var showRules by remember { mutableStateOf(false) }

    val words = remember(restartKey, config.category) {
        ArabicGameBank.getAllWords(ArabicGameBank.charadesWords, config.category)
    }
    var wordCursor by remember(restartKey) { mutableIntStateOf(0) }
    var phase by remember(restartKey) { mutableStateOf(CharadesPhase.READY) }

    val totalTurns = config.rounds * 2
    var turnIndex by remember(restartKey) { mutableIntStateOf(0) }
    var teamAScore by remember(restartKey) { mutableIntStateOf(0) }
    var teamBScore by remember(restartKey) { mutableIntStateOf(0) }

    var remainingSeconds by remember(restartKey) { mutableIntStateOf(config.timerSeconds) }
    var isPaused by remember(restartKey) { mutableStateOf(false) }
    val guessedWords = remember(restartKey) { mutableStateListOf<String>() }
    val skippedWords = remember(restartKey) { mutableStateListOf<String>() }

    val isTeamA = turnIndex % 2 == 0
    val activeTeamName = if (isTeamA) config.teamAName else config.teamBName
    val activeTeamColor = if (isTeamA) Color(0xFF0099FF) else Color(0xFFFF7A2F)
    val currentWord = words[wordCursor % words.size]

    LaunchedEffect(phase, isPaused, remainingSeconds) {
        if (phase == CharadesPhase.PLAYING && !isPaused && remainingSeconds > 0) {
            delay(1000)
            remainingSeconds -= 1
            if (remainingSeconds in 1..5) sfx.tick()
            if (remainingSeconds == 0) {
                sfx.fail()
                if (isTeamA) teamAScore += guessedWords.size else teamBScore += guessedWords.size
                phase = CharadesPhase.TURN_SUMMARY
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        JamaaTopBar(
            title = "ولا كلمة",
            subtitle = "الجولة ${(turnIndex / 2) + 1} من ${config.rounds}",
            onBack = onExit,
            onRulesClick = { showRules = true }
        )

        // Live Scoreboard Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TeamScoreBadge(
                name = config.teamAName,
                score = teamAScore,
                color = Color(0xFF0099FF),
                isActive = isTeamA && phase != CharadesPhase.FINAL,
                modifier = Modifier.weight(1f)
            )
            TeamScoreBadge(
                name = config.teamBName,
                score = teamBScore,
                color = Color(0xFFFF7A2F),
                isActive = !isTeamA && phase != CharadesPhase.FINAL,
                modifier = Modifier.weight(1f)
            )
        }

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
                CharadesPhase.READY -> {
                    Spacer(Modifier.height(10.dp))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(activeTeamColor.copy(alpha = 0.2f))
                                .padding(horizontal = 18.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "دور $activeTeamName",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = activeTeamColor
                            )
                        }
                        Spacer(Modifier.height(18.dp))
                        Text(
                            text = "اختاروا ممثل واحد من الفريق!",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "مثّل الكلمة بالإشارة وتعابير الوجه فقط بدون أي صوت أو كلام.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                    GradientActionButton(
                        text = "ابدأ التمثيل!",
                        startColor = CharadesStart,
                        endColor = CharadesEnd,
                        onClick = {
                            sfx.lightTap()
                            guessedWords.clear()
                            skippedWords.clear()
                            remainingSeconds = config.timerSeconds
                            isPaused = false
                            phase = CharadesPhase.PLAYING
                        },
                        modifier = Modifier.testTag("charades_start_turn")
                    )
                }

                CharadesPhase.PLAYING -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        CircularTimerRing(
                            remainingSeconds = remainingSeconds,
                            totalSeconds = config.timerSeconds,
                            activeColor = activeTeamColor,
                            size = 90.dp
                        )
                        IconButton(onClick = { isPaused = !isPaused }) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                    contentDescription = if (isPaused) "استئناف" else "إيقاف مؤقت",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(30.dp))
                            .background(Brush.linearGradient(listOf(CharadesStart, CharadesEnd)))
                            .padding(horizontal = 24.dp, vertical = 54.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "مثّل بدون صوت:",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = if (isPaused) "مُتوقف مؤقتاً" else currentWord,
                                style = MaterialTheme.typography.displayMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 32.sp,
                                    lineHeight = 42.sp
                                ),
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(16.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.Black.copy(alpha = 0.22f)
                            ) {
                                Text(
                                    text = "نقاط هذا الدور: ${guessedWords.size}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = {
                                if (!isPaused) {
                                    sfx.success()
                                    guessedWords.add(currentWord)
                                    wordCursor += 1
                                }
                            },
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                            modifier = Modifier
                                .weight(1.2f)
                                .height(68.dp)
                                .testTag("charades_correct_btn")
                        ) {
                            Icon(Icons.Rounded.Check, null, tint = Color.White)
                            Spacer(Modifier.width(6.dp))
                            Text("صح! (+1)", style = MaterialTheme.typography.titleLarge, color = Color.White)
                        }
                        Button(
                            onClick = {
                                if (!isPaused) {
                                    sfx.skip()
                                    skippedWords.add(currentWord)
                                    wordCursor += 1
                                }
                            },
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(68.dp)
                                .testTag("charades_skip_btn")
                        ) {
                            Icon(Icons.Rounded.SkipNext, null)
                            Spacer(Modifier.width(4.dp))
                            Text("تخطي", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }

                CharadesPhase.TURN_SUMMARY -> {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "انتهى دور $activeTeamName!",
                            style = MaterialTheme.typography.headlineMedium,
                            color = activeTeamColor
                        )
                        Text(
                            text = "حصدتم +${guessedWords.size} نقطة",
                            style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (guessedWords.isEmpty() && skippedWords.isEmpty()) {
                                    Text("لم تُحسم أي كلمة في هذا الدور.", style = MaterialTheme.typography.bodyMedium)
                                }
                                guessedWords.forEach { w ->
                                    Text("✓ $w", style = MaterialTheme.typography.titleMedium, color = SuccessGreen)
                                }
                                skippedWords.forEach { w ->
                                    Text("— $w", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }

                    GradientActionButton(
                        text = if (turnIndex + 1 < totalTurns) "الدور التالي" else "اعرض النتيجة النهائية",
                        startColor = CharadesStart,
                        endColor = CharadesEnd,
                        onClick = {
                            if (turnIndex + 1 < totalTurns) {
                                turnIndex += 1
                                wordCursor += 1
                                phase = CharadesPhase.READY
                            } else {
                                onRoundComplete()
                                phase = CharadesPhase.FINAL
                            }
                        },
                        modifier = Modifier.testTag("charades_next_turn")
                    )
                }

                CharadesPhase.FINAL -> {
                    val winnerText = when {
                        teamAScore > teamBScore -> "فاز ${config.teamAName}!"
                        teamBScore > teamAScore -> "فاز ${config.teamBName}!"
                        else -> "تعادل رائع بين الفريقين!"
                    }
                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(28.dp))
                            .background(Brush.linearGradient(listOf(CharadesStart, CharadesEnd)))
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.EmojiEvents, null, tint = JamaaGold, modifier = Modifier.size(68.dp))
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = winnerText,
                                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "$teamAScore - $teamBScore",
                                style = MaterialTheme.typography.displayLarge,
                                color = Color.White
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        GradientActionButton(
                            text = "لعب مباراة جديدة",
                            startColor = CharadesStart,
                            endColor = CharadesEnd,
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

    if (showRules) {
        RulesBottomSheet(game = gameInfo, onDismiss = { showRules = false })
    }
}

@Composable
private fun TeamScoreBadge(
    name: String,
    score: Int,
    color: Color,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isActive) color.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainer,
        border = androidx.compose.foundation.BorderStroke(
            width = if (isActive) 2.dp else 1.dp,
            color = if (isActive) color else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
        ),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = name,
                style = MaterialTheme.typography.labelLarge,
                color = if (isActive) color else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = "$score",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = if (isActive) color else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
