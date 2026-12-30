package com.example.ui.screens.games

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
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
import com.example.ui.theme.OutOfBoxEnd
import com.example.ui.theme.OutOfBoxStart
import com.example.ui.theme.SuccessGreen
import com.example.util.SoundAndHaptics
import kotlinx.coroutines.delay

private enum class OutOfBoxPhase {
    REVEAL_WAIT,
    REVEAL_SHOWN,
    DISCUSS,
    VOTE,
    SPY_GUESS,
    RESULT
}

@Composable
fun OutOfBoxScreen(
    config: GameSessionConfig,
    sfx: SoundAndHaptics,
    onRoundComplete: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gameInfo = remember { gameInfoById(GameId.OUT_OF_BOX) }
    var roundKey by remember { mutableIntStateOf(0) }
    var showRules by remember { mutableStateOf(false) }

    var players by remember {
        mutableStateOf(
            config.players.mapIndexed { idx, name -> Player(id = idx, name = name, colorIndex = idx) }
        )
    }

    val chosenCategory = remember(roundKey, config.category) {
        if (config.category == "عشوائي" || !ArabicGameBank.outOfBoxWords.containsKey(config.category)) {
            ArabicGameBank.outOfBoxWords.keys.random()
        } else {
            config.category
        }
    }
    val categoryWords = remember(chosenCategory) {
        ArabicGameBank.outOfBoxWords[chosenCategory].orEmpty()
    }
    val secretWord = remember(roundKey, chosenCategory) {
        categoryWords.randomOrNull() ?: "كبسة"
    }
    val spyIds = remember(roundKey, players.size, config.spyCount) {
        val count = config.spyCount.coerceIn(1, (players.size - 1).coerceAtLeast(1))
        players.shuffled().take(count).map { it.id }.toSet()
    }
    val guessOptions = remember(roundKey, secretWord, categoryWords) {
        (listOf(secretWord) + categoryWords.filter { it != secretWord }.shuffled().take(7)).shuffled()
    }

    var phase by remember(roundKey) { mutableStateOf(OutOfBoxPhase.REVEAL_WAIT) }
    var currentRevealIdx by remember(roundKey) { mutableIntStateOf(0) }
    var remainingSeconds by remember(roundKey) { mutableIntStateOf(config.timerSeconds) }
    var isPaused by remember(roundKey) { mutableStateOf(false) }
    var promptIdx by remember(roundKey) { mutableIntStateOf(0) }
    var questionPairIdx by remember(roundKey) { mutableIntStateOf(0) }

    // Voting state
    var voterIdx by remember(roundKey) { mutableIntStateOf(0) }
    val votes = remember(roundKey) { mutableStateMapOf<Int, Int>() } // targetPlayerId -> voteCount
    var accusedIds by remember(roundKey) { mutableStateOf<Set<Int>>(emptySet()) }
    var spyGuessWord by remember(roundKey) { mutableStateOf<String?>(null) }
    var spyCaught by remember(roundKey) { mutableStateOf(false) }
    var spyGuessedRight by remember(roundKey) { mutableStateOf(false) }

    LaunchedEffect(phase, isPaused, remainingSeconds) {
        if (phase == OutOfBoxPhase.DISCUSS && !isPaused && remainingSeconds > 0) {
            delay(1000)
            remainingSeconds -= 1
            if (remainingSeconds in 1..5) sfx.tick()
            if (remainingSeconds == 0) sfx.fail()
        }
    }

    fun finalizeResult(guessedWord: String?) {
        val caught = accusedIds.any { it in spyIds }
        spyCaught = caught
        spyGuessWord = guessedWord
        spyGuessedRight = guessedWord == secretWord

        players = players.map { p ->
            val isSpy = p.id in spyIds
            val gain = when {
                isSpy && (!caught || guessedWord == secretWord) -> 2
                !isSpy && caught && guessedWord != secretWord -> 1
                else -> 0
            }
            p.copy(score = p.score + gain)
        }
        if (caught && !spyGuessedRight) sfx.success() else sfx.fail()
        onRoundComplete()
        phase = OutOfBoxPhase.RESULT
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        JamaaTopBar(
            title = "برا الموضوع",
            subtitle = "الفئة: $chosenCategory",
            onBack = onExit,
            onRulesClick = { showRules = true }
        )

        AnimatedContent(
            targetState = phase,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally),
            label = "out_of_box_phase"
        ) { currentPhase ->
            val currentPlayer = players.getOrNull(currentRevealIdx) ?: players.first()
            val isCurrentSpy = currentPlayer.id in spyIds

            when (currentPhase) {
                OutOfBoxPhase.REVEAL_WAIT -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "اللاعب ${currentRevealIdx + 1} من ${players.size}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            PlayerAvatar(name = currentPlayer.name, colorIndex = currentPlayer.colorIndex, size = 96.dp)
                            Spacer(Modifier.height(18.dp))
                            Text(
                                text = "مرّر الهاتف إلى",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = currentPlayer.name,
                                style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(Modifier.height(16.dp))
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer
                            ) {
                                Text(
                                    text = "تأكد أن لا أحد يرى الشاشة غيرك، ثم اضغط لإظهار دورك.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }

                        GradientActionButton(
                            text = "اعرض دوري",
                            startColor = OutOfBoxStart,
                            endColor = OutOfBoxEnd,
                            onClick = {
                                sfx.lightTap()
                                phase = OutOfBoxPhase.REVEAL_SHOWN
                            },
                            icon = { Icon(Icons.Rounded.Visibility, null, tint = Color.White) },
                            modifier = Modifier.testTag("oob_reveal_button")
                        )
                    }
                }

                OutOfBoxPhase.REVEAL_SHOWN -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "دور ${currentPlayer.name}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(30.dp))
                                .background(
                                    if (isCurrentSpy) Brush.linearGradient(listOf(DangerRed, Color(0xFFB71C1C)))
                                    else Brush.linearGradient(listOf(SuccessGreen, Color(0xFF00897B)))
                                )
                                .padding(horizontal = 24.dp, vertical = 44.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = if (isCurrentSpy) Icons.Rounded.VisibilityOff else Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(64.dp)
                                )
                                Spacer(Modifier.height(16.dp))
                                if (isCurrentSpy) {
                                    Text(
                                        text = "أنت برا الموضوع!",
                                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = Color.White,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = "الفئة: $chosenCategory\nتظاهر أنك تعرف الكلمة واكشفها من أسئلتهم!",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = Color.White.copy(alpha = 0.94f),
                                        textAlign = TextAlign.Center
                                    )
                                } else {
                                    Text(
                                        text = "الكلمة السرية هي:",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White.copy(alpha = 0.9f)
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = secretWord,
                                        style = MaterialTheme.typography.displayLarge.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 42.sp
                                        ),
                                        color = Color.White,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = "حاول كشف الشخص الذي لا يعرف الكلمة دون فضحها!",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.9f),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }

                        GradientActionButton(
                            text = if (currentRevealIdx < players.lastIndex) "أخفِ ومرر للتالي" else "ابدأ الأسئلة والنقاش",
                            startColor = OutOfBoxStart,
                            endColor = OutOfBoxEnd,
                            onClick = {
                                sfx.lightTap()
                                if (currentRevealIdx < players.lastIndex) {
                                    currentRevealIdx += 1
                                    phase = OutOfBoxPhase.REVEAL_WAIT
                                } else {
                                    phase = OutOfBoxPhase.DISCUSS
                                }
                            },
                            modifier = Modifier.testTag("oob_hide_next_button")
                        )
                    }
                }

                OutOfBoxPhase.DISCUSS -> {
                    val asker = players[questionPairIdx % players.size]
                    val answerer = players[(questionPairIdx + 1) % players.size]
                    val prompt = ArabicGameBank.outOfBoxSuggestedQuestions[
                        promptIdx % ArabicGameBank.outOfBoxSuggestedQuestions.size
                    ]

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            CircularTimerRing(
                                remainingSeconds = remainingSeconds,
                                totalSeconds = config.timerSeconds,
                                activeColor = OutOfBoxStart,
                                size = 94.dp
                            )
                            IconButton(onClick = { isPaused = !isPaused }) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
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

                        // Guided turn card
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "دور السؤال المقترح",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = OutOfBoxStart
                                )
                                Spacer(Modifier.height(12.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        PlayerAvatar(asker.name, asker.colorIndex, 52.dp)
                                        Spacer(Modifier.height(4.dp))
                                        Text(asker.name, style = MaterialTheme.typography.labelLarge)
                                    }
                                    Text(
                                        text = "يسأل ←",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = JamaaGold
                                    )
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        PlayerAvatar(answerer.name, answerer.colorIndex, 52.dp)
                                        Spacer(Modifier.height(4.dp))
                                        Text(answerer.name, style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                                Spacer(Modifier.height(14.dp))
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface
                                ) {
                                    Text(
                                        text = "«$prompt»",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                                Spacer(Modifier.height(12.dp))
                                OutlinedButton(
                                    onClick = {
                                        sfx.lightTap()
                                        promptIdx += 1
                                        questionPairIdx += 1
                                    },
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("اقتراح سؤال وثنائي جديد")
                                }
                            }
                        }

                        Spacer(Modifier.weight(1f))

                        GradientActionButton(
                            text = "ابدأ التصويت الآن",
                            startColor = OutOfBoxStart,
                            endColor = OutOfBoxEnd,
                            onClick = {
                                sfx.lightTap()
                                phase = OutOfBoxPhase.VOTE
                            },
                            icon = { Icon(Icons.Rounded.HowToVote, null, tint = Color.White) },
                            modifier = Modifier.testTag("oob_start_vote_button")
                        )
                    }
                }

                OutOfBoxPhase.VOTE -> {
                    val voter = players[voterIdx]
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "تصويت ${voterIdx + 1} من ${players.size}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "يا ${voter.name}، من تعتقد أنه برا الموضوع؟",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(20.dp))
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(players.filter { it.id != voter.id }) { candidate ->
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(1.dp, OutOfBoxStart.copy(alpha = 0.35f)),
                                    modifier = Modifier
                                        .clickable {
                                            sfx.lightTap()
                                            votes[candidate.id] = (votes[candidate.id] ?: 0) + 1
                                            if (voterIdx < players.lastIndex) {
                                                voterIdx += 1
                                            } else {
                                                val maxVotes = votes.values.maxOrNull() ?: 0
                                                accusedIds = votes.filterValues { it == maxVotes }.keys
                                                val caught = accusedIds.any { it in spyIds }
                                                if (caught) {
                                                    phase = OutOfBoxPhase.SPY_GUESS
                                                } else {
                                                    finalizeResult(guessedWord = null)
                                                }
                                            }
                                        }
                                        .testTag("vote_${candidate.id}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 18.dp, horizontal = 10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        PlayerAvatar(candidate.name, candidate.colorIndex, 54.dp)
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = candidate.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                OutOfBoxPhase.SPY_GUESS -> {
                    val spyNames = players.filter { it.id in spyIds }.joinToString(" و ") { it.name }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(DangerRed.copy(alpha = 0.18f))
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "تم كشفك يا $spyNames!",
                                style = MaterialTheme.typography.labelLarge,
                                color = DangerRed
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "فرصتك الأخيرة: خمّن الكلمة السرية!",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(18.dp))
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(guessOptions) { word ->
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(1.dp, JamaaGold.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .height(66.dp)
                                        .clickable { finalizeResult(word) }
                                        .testTag("spy_guess_$word")
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
                                        Text(
                                            text = word,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                OutOfBoxPhase.RESULT -> {
                    val spyNames = players.filter { it.id in spyIds }.joinToString(" و ") { it.name }
                    val spyWon = !spyCaught || spyGuessedRight
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(26.dp))
                                .background(
                                    if (spyWon) Brush.linearGradient(listOf(OutOfBoxStart, DangerRed))
                                    else Brush.linearGradient(listOf(SuccessGreen, Color(0xFF009688)))
                                )
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEvents,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(56.dp)
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = if (spyWon) "فاز من كان برا الموضوع!" else "فاز الفريق بكشف المندس!",
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "برا الموضوع: $spyNames\nالكلمة السرية: $secretWord",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Color.White.copy(alpha = 0.95f),
                                    textAlign = TextAlign.Center
                                )
                                if (spyGuessWord != null) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "تخمينه: $spyGuessWord (${if (spyGuessedRight) "صح!" else "غلط!"})",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        ScoreboardCard(players = players, accentColor = OutOfBoxStart)

                        GradientActionButton(
                            text = "جولة جديدة",
                            startColor = OutOfBoxStart,
                            endColor = OutOfBoxEnd,
                            onClick = { roundKey += 1 },
                            icon = { Icon(Icons.Rounded.Refresh, null, tint = Color.White) },
                            modifier = Modifier.testTag("oob_play_again_button")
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
