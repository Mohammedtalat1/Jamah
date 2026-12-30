package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import com.example.data.GameId
import com.example.data.GameInfo
import com.example.data.WrongAnswerMode
import com.example.ui.components.CategorySelector
import com.example.ui.components.GradientActionButton
import com.example.ui.components.JamaaTopBar
import com.example.ui.components.PlayerRosterEditor
import com.example.ui.components.RulesBottomSheet
import com.example.ui.components.StepperRow

data class GameSessionConfig(
    val gameId: GameId,
    val players: List<String>,
    val category: String,
    val timerSeconds: Int,
    val rounds: Int,
    val spyCount: Int,
    val wrongAnswerMode: WrongAnswerMode,
    val teamAName: String,
    val teamBName: String
)

@Composable
fun GameSetupScreen(
    game: GameInfo,
    savedPlayers: List<String>,
    onBack: () -> Unit,
    onSavePlayers: (List<String>) -> Unit,
    onStartGame: (GameSessionConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    var players by remember(savedPlayers, game.id) {
        val base = savedPlayers.ifEmpty { listOf("أحمد", "سارة", "خالد", "نورة") }
        mutableStateOf(
            if (base.size >= game.minPlayers) base.take(game.maxPlayers)
            else base + (1..(game.minPlayers - base.size)).map { "لاعب ${base.size + it}" }
        )
    }
    var selectedCategory by remember(game.id) {
        mutableStateOf(game.categories.firstOrNull() ?: "الكل")
    }
    var timerSeconds by remember(game.id) {
        mutableIntStateOf(
            when (game.id) {
                GameId.OUT_OF_BOX -> 180
                GameId.ANSWER_WRONG -> 8
                GameId.CHARADES -> 60
                GameId.HEADS_UP -> 60
                else -> 60
            }
        )
    }
    var rounds by remember(game.id) {
        mutableIntStateOf(
            when (game.id) {
                GameId.ANSWER_WRONG -> 10
                GameId.CHARADES -> 4
                GameId.WOULD_YOU_RATHER -> 12
                else -> 3
            }
        )
    }
    var spyCount by remember(game.id) { mutableIntStateOf(1) }
    var wrongMode by remember(game.id) { mutableStateOf(WrongAnswerMode.PARTY) }
    var teamAName by remember { mutableStateOf("الفريق الأزرق") }
    var teamBName by remember { mutableStateOf("الفريق البرتقالي") }
    var showRules by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        JamaaTopBar(
            title = game.title,
            subtitle = "إعداد الجولة",
            onBack = onBack,
            onRulesClick = { showRules = true }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Game Intro Hero Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(game.startColor, game.endColor)))
                    .padding(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = game.icon,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = game.title,
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = game.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.92f)
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Groups, null, tint = Color.White, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(game.playersLabel, style = MaterialTheme.typography.labelSmall, color = Color.White)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Timer, null, tint = Color.White, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(game.durationLabel, style = MaterialTheme.typography.labelSmall, color = Color.White)
                            }
                        }
                    }
                }
            }

            // Players or Teams section depending on game
            when (game.id) {
                GameId.OUT_OF_BOX, GameId.ANSWER_WRONG, GameId.BOMB -> {
                    SectionBlock(title = "اللاعبون المشاركون") {
                        PlayerRosterEditor(
                            players = players,
                            minPlayers = game.minPlayers,
                            maxPlayers = game.maxPlayers,
                            accentColor = game.startColor,
                            onPlayersChanged = {
                                players = it
                                if (spyCount >= 2 && it.size < 5) spyCount = 1
                                onSavePlayers(it)
                            }
                        )
                    }
                }
                GameId.CHARADES -> {
                    SectionBlock(title = "أسماء الفريقين") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = teamAName,
                                onValueChange = { if (it.length <= 20) teamAName = it },
                                label = { Text("الفريق الأول") },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color(0xFF0099FF),
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier.fillMaxWidth().testTag("team_a_input")
                            )
                            OutlinedTextField(
                                value = teamBName,
                                onValueChange = { if (it.length <= 20) teamBName = it },
                                label = { Text("الفريق الثاني") },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color(0xFFFF7A2F),
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier.fillMaxWidth().testTag("team_b_input")
                            )
                        }
                    }
                }
                else -> Unit
            }

            // Mode selector for جاوب غلط
            if (game.id == GameId.ANSWER_WRONG) {
                SectionBlock(title = "نمط اللعب") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        WrongAnswerMode.entries.forEach { mode ->
                            val selected = mode == wrongMode
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (selected) game.startColor.copy(alpha = 0.16f)
                                else MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) game.startColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { wrongMode = mode }
                                    .testTag("mode_${mode.name}")
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = mode.title,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) game.startColor else MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = mode.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Category selector
            if (game.categories.size > 1) {
                SectionBlock(title = "اختر الفئة") {
                    CategorySelector(
                        categories = game.categories,
                        selectedCategory = selectedCategory,
                        accentColor = game.startColor,
                        onSelect = { selectedCategory = it }
                    )
                }
            }

            // Steppers for timer / rounds / spies
            SectionBlock(title = "ضبط الجولة") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    when (game.id) {
                        GameId.OUT_OF_BOX -> {
                            StepperRow(
                                label = "عدد المندسين (برا الموضوع)",
                                valueText = if (spyCount == 1) "١ لاعب" else "٢ لاعبين",
                                accentColor = game.startColor,
                                onDecrease = { spyCount = 1 },
                                onIncrease = { spyCount = 2 },
                                canDecrease = spyCount > 1,
                                canIncrease = spyCount < 2 && players.size >= 5
                            )
                            StepperRow(
                                label = "مدة النقاش والأسئلة",
                                valueText = "${timerSeconds / 60} د",
                                accentColor = game.startColor,
                                onDecrease = { timerSeconds = (timerSeconds - 60).coerceAtLeast(60) },
                                onIncrease = { timerSeconds = (timerSeconds + 60).coerceAtMost(360) },
                                canDecrease = timerSeconds > 60,
                                canIncrease = timerSeconds < 360
                            )
                        }
                        GameId.ANSWER_WRONG -> {
                            StepperRow(
                                label = "مدة الإجابة لكل سؤال",
                                valueText = "$timerSeconds ث",
                                accentColor = game.startColor,
                                onDecrease = { timerSeconds = (timerSeconds - 2).coerceAtLeast(4) },
                                onIncrease = { timerSeconds = (timerSeconds + 2).coerceAtMost(16) },
                                canDecrease = timerSeconds > 4,
                                canIncrease = timerSeconds < 16
                            )
                            if (wrongMode == WrongAnswerMode.PARTY) {
                                StepperRow(
                                    label = "عدد الأسئلة",
                                    valueText = "$rounds سؤال",
                                    accentColor = game.startColor,
                                    onDecrease = { rounds = (rounds - 2).coerceAtLeast(6) },
                                    onIncrease = { rounds = (rounds + 2).coerceAtMost(24) },
                                    canDecrease = rounds > 6,
                                    canIncrease = rounds < 24
                                )
                            }
                        }
                        GameId.CHARADES -> {
                            StepperRow(
                                label = "مدة كل دور",
                                valueText = "$timerSeconds ث",
                                accentColor = game.startColor,
                                onDecrease = { timerSeconds = (timerSeconds - 15).coerceAtLeast(30) },
                                onIncrease = { timerSeconds = (timerSeconds + 15).coerceAtMost(120) },
                                canDecrease = timerSeconds > 30,
                                canIncrease = timerSeconds < 120
                            )
                            StepperRow(
                                label = "عدد الجولات (لكل فريق)",
                                valueText = "$rounds جولات",
                                accentColor = game.startColor,
                                onDecrease = { rounds = (rounds - 1).coerceAtLeast(2) },
                                onIncrease = { rounds = (rounds + 1).coerceAtMost(8) },
                                canDecrease = rounds > 2,
                                canIncrease = rounds < 8
                            )
                        }
                        GameId.HEADS_UP -> {
                            StepperRow(
                                label = "مدة التحدي",
                                valueText = "$timerSeconds ث",
                                accentColor = game.startColor,
                                onDecrease = { timerSeconds = (timerSeconds - 15).coerceAtLeast(30) },
                                onIncrease = { timerSeconds = (timerSeconds + 15).coerceAtMost(120) },
                                canDecrease = timerSeconds > 30,
                                canIncrease = timerSeconds < 120
                            )
                        }
                        GameId.WOULD_YOU_RATHER -> {
                            StepperRow(
                                label = "عدد الأسئلة في الجلسة",
                                valueText = "$rounds سؤال",
                                accentColor = game.startColor,
                                onDecrease = { rounds = (rounds - 4).coerceAtLeast(8) },
                                onIncrease = { rounds = (rounds + 4).coerceAtMost(28) },
                                canDecrease = rounds > 8,
                                canIncrease = rounds < 28
                            )
                        }
                        GameId.BOMB -> {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer
                            ) {
                                Text(
                                    text = "مؤقت القنبلة عشوائي وسري (بين ١٥ و ٤٠ ثانية) لضمان أعلى مستوى من الحماس والمفاجأة!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Brief rules preview
            SectionBlock(title = "ملخص القوانين") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        game.rules.take(3).forEachIndexed { i, rule ->
                            Row(verticalAlignment = Alignment.Top) {
                                Text(
                                    text = "${i + 1}.",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = game.startColor,
                                    modifier = Modifier.width(22.dp)
                                )
                                Text(
                                    text = rule,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
        }

        // Sticky Start Button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.96f))
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            GradientActionButton(
                text = "ابدأ اللعب",
                startColor = game.startColor,
                endColor = game.endColor,
                onClick = {
                    onStartGame(
                        GameSessionConfig(
                            gameId = game.id,
                            players = players,
                            category = selectedCategory,
                            timerSeconds = timerSeconds,
                            rounds = rounds,
                            spyCount = spyCount,
                            wrongAnswerMode = wrongMode,
                            teamAName = teamAName.trim().ifEmpty { "الفريق الأزرق" },
                            teamBName = teamBName.trim().ifEmpty { "الفريق البرتقالي" }
                        )
                    )
                },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                },
                modifier = Modifier.testTag("start_game_button")
            )
        }
    }

    if (showRules) {
        RulesBottomSheet(game = game, onDismiss = { showRules = false })
    }
}

@Composable
private fun SectionBlock(
    title: String,
    content: @Composable () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(bottom = 10.dp)
        )
        content()
    }
}
