package com.example.ui.screens.games

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ArabicGameBank
import com.example.data.GameId
import com.example.data.Player
import com.example.data.WrongAnswerMode
import com.example.data.gameInfoById
import com.example.ui.components.CircularTimerRing
import com.example.ui.components.GradientActionButton
import com.example.ui.components.JamaaTopBar
import com.example.ui.components.PlayerAvatar
import com.example.ui.components.RulesBottomSheet
import com.example.ui.components.ScoreboardCard
import com.example.ui.screens.GameSessionConfig
import com.example.ui.theme.DangerRed
import com.example.ui.theme.JamaaGold
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WrongAnswerEnd
import com.example.ui.theme.WrongAnswerStart
import com.example.util.SoundAndHaptics
import kotlinx.coroutines.delay

@Composable
fun AnswerWrongScreen(
    config: GameSessionConfig,
    sfx: SoundAndHaptics,
    onRoundComplete: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gameInfo = remember { gameInfoById(GameId.ANSWER_WRONG) }
    var restartKey by remember { mutableIntStateOf(0) }
    var showRules by remember { mutableStateOf(false) }

    val questions = remember(restartKey) { ArabicGameBank.wrongAnswerQuestions.shuffled() }
    var players by remember(restartKey) {
        mutableStateOf(
            config.players.mapIndexed { idx, name ->
                Player(id = idx, name = name, colorIndex = idx, score = 0, lives = 3)
            }
        )
    }

    var questionIdx by remember(restartKey) { mutableIntStateOf(0) }
    var turnIdx by remember(restartKey) { mutableIntStateOf(0) }
    var remainingSeconds by remember(restartKey) { mutableIntStateOf(config.timerSeconds) }
    var showHint by remember(restartKey) { mutableStateOf(false) }
    var finished by remember(restartKey) { mutableStateOf(false) }
    var streak by remember(restartKey) { mutableIntStateOf(0) }
    var bannerText by remember(restartKey) { mutableStateOf<String?>(null) }

    val activePlayers = players.filter {
        config.wrongAnswerMode == WrongAnswerMode.PARTY || it.lives > 0
    }
    val currentPlayer = if (activePlayers.isNotEmpty()) {
        activePlayers[turnIdx % activePlayers.size]
    } else players.first()
    val currentQuestion = questions[questionIdx % questions.size]

    LaunchedEffect(questionIdx, finished, restartKey) {
        if (!finished) {
            remainingSeconds = config.timerSeconds
            showHint = false
            while (remainingSeconds > 0 && !finished) {
                delay(1000)
                remainingSeconds -= 1
                if (remainingSeconds in 1..3) sfx.tick()
            }
            if (remainingSeconds == 0 && !finished) {
                sfx.fail()
            }
        }
    }

    fun advance(wasGoodWrongAnswer: Boolean) {
        if (wasGoodWrongAnswer) {
            sfx.success()
            streak += 1
            bannerText = if (streak >= 3) "سلسلة نار! 🔥 (+1)" else "إجابة غلط رهيبة! ✓"
            players = players.map {
                if (it.id == currentPlayer.id) it.copy(score = it.score + 1) else it
            }
        } else {
            sfx.fail()
            streak = 0
            bannerText = if (config.wrongAnswerMode == WrongAnswerMode.SURVIVAL) {
                "راحت عليك يا ${currentPlayer.name}! (-❤️)"
            } else {
                "أوبس! جاوبت صح أو تأخرت!"
            }
            if (config.wrongAnswerMode == WrongAnswerMode.SURVIVAL) {
                players = players.map {
                    if (it.id == currentPlayer.id) it.copy(lives = (it.lives - 1).coerceAtLeast(0)) else it
                }
            }
        }

        val nextAlive = players.filter {
            config.wrongAnswerMode == WrongAnswerMode.PARTY || it.lives > 0
        }
        val partyDone = config.wrongAnswerMode == WrongAnswerMode.PARTY && questionIdx + 1 >= config.rounds
        val survivalDone = config.wrongAnswerMode == WrongAnswerMode.SURVIVAL && nextAlive.size <= 1

        if (partyDone || survivalDone) {
            onRoundComplete()
            finished = true
        } else {
            questionIdx += 1
            turnIdx += 1
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        JamaaTopBar(
            title = "جاوب غلط",
            subtitle = if (config.wrongAnswerMode == WrongAnswerMode.PARTY) {
                "سؤال ${(questionIdx + 1).coerceAtMost(config.rounds)} من ${config.rounds}"
            } else {
                "وضع البقاء • المتبقون: ${activePlayers.size}"
            },
            onBack = onExit,
            onRulesClick = { showRules = true }
        )

        if (finished) {
            val winner = if (config.wrongAnswerMode == WrongAnswerMode.SURVIVAL) {
                players.maxByOrNull { it.lives * 100 + it.score } ?: players.first()
            } else {
                players.maxByOrNull { it.score } ?: players.first()
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .background(Brush.linearGradient(listOf(WrongAnswerStart, WrongAnswerEnd)))
                        .padding(28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = JamaaGold,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "بطل الغلط هو:",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                        Text(
                            text = winner.name,
                            style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White
                        )
                    }
                }

                ScoreboardCard(players = players, accentColor = WrongAnswerStart)

                GradientActionButton(
                    text = "العب مرة ثانية",
                    startColor = WrongAnswerStart,
                    endColor = WrongAnswerEnd,
                    onClick = { restartKey += 1 },
                    icon = { Icon(Icons.Rounded.Refresh, null, tint = Color.White) },
                    modifier = Modifier.testTag("wrong_play_again")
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
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Current Player & Timer Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PlayerAvatar(currentPlayer.name, currentPlayer.colorIndex, 52.dp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "دور",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = currentPlayer.name,
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            if (config.wrongAnswerMode == WrongAnswerMode.SURVIVAL) {
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    repeat(3) { h ->
                                        Icon(
                                            imageVector = Icons.Rounded.Favorite,
                                            contentDescription = null,
                                            tint = if (h < currentPlayer.lives) DangerRed else MaterialTheme.colorScheme.outline,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = "${currentPlayer.score} نقطة",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = WrongAnswerStart
                                )
                            }
                        }
                    }

                    CircularTimerRing(
                        remainingSeconds = remainingSeconds,
                        totalSeconds = config.timerSeconds,
                        activeColor = WrongAnswerStart,
                        size = 76.dp
                    )
                }

                // Feedback Banner
                AnimatedVisibility(visible = bannerText != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = bannerText.orEmpty(),
                            style = MaterialTheme.typography.labelLarge,
                            color = JamaaGold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }
                }

                // Question Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(30.dp))
                        .background(Brush.linearGradient(listOf(WrongAnswerStart, WrongAnswerEnd)))
                        .padding(horizontal = 24.dp, vertical = 38.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "جاوب إجابة خاطئة!",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = currentQuestion.question,
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 27.sp,
                                lineHeight = 36.sp
                            ),
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(18.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.Black.copy(alpha = 0.22f),
                            modifier = Modifier.clickable { showHint = !showHint }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Rounded.Lightbulb, null, tint = JamaaGold, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (showHint) "مثال غلط: ${currentQuestion.funnyWrongExample}" else "اعرض مثالاً مضحكاً",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                // Action Buttons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = { advance(wasGoodWrongAnswer = true) },
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                        modifier = Modifier
                            .weight(1f)
                            .height(68.dp)
                            .testTag("wrong_answer_valid_btn")
                    ) {
                        Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "غلط ✓",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White
                        )
                    }
                    Button(
                        onClick = { advance(wasGoodWrongAnswer = false) },
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DangerRed),
                        modifier = Modifier
                            .weight(1f)
                            .height(68.dp)
                            .testTag("wrong_answer_fail_btn")
                    ) {
                        Icon(Icons.Rounded.Close, null, tint = Color.White, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "صح / تأخر",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White
                        )
                    }
                }
            }
        }
    }

    if (showRules) {
        RulesBottomSheet(game = gameInfo, onDismiss = { showRules = false })
    }
}
