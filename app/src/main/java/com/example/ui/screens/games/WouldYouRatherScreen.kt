package com.example.ui.screens.games

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.ui.components.GradientActionButton
import com.example.ui.components.JamaaTopBar
import com.example.ui.components.RulesBottomSheet
import com.example.ui.screens.GameSessionConfig
import com.example.ui.theme.DangerRed
import com.example.ui.theme.JamaaGold
import com.example.ui.theme.WouldYouRatherEnd
import com.example.ui.theme.WouldYouRatherStart
import com.example.util.SoundAndHaptics

@Composable
fun WouldYouRatherScreen(
    config: GameSessionConfig,
    sfx: SoundAndHaptics,
    onRoundComplete: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gameInfo = remember { gameInfoById(GameId.WOULD_YOU_RATHER) }
    var restartKey by remember { mutableIntStateOf(0) }
    var showRules by remember { mutableStateOf(false) }

    val prompts = remember(restartKey, config.category) {
        val base = if (config.category == "الكل") {
            ArabicGameBank.wouldYouRatherPrompts
        } else {
            ArabicGameBank.wouldYouRatherPrompts.filter { it.category == config.category }
                .ifEmpty { ArabicGameBank.wouldYouRatherPrompts }
        }
        base.shuffled().take(config.rounds)
    }

    var index by remember(restartKey) { mutableIntStateOf(0) }
    var votesA by remember(index, restartKey) { mutableIntStateOf(0) }
    var votesB by remember(index, restartKey) { mutableIntStateOf(0) }
    var finished by remember(restartKey) { mutableStateOf(false) }
    val favorites = remember { mutableStateListOf<Int>() }

    val prompt = prompts[index.coerceIn(0, prompts.lastIndex)]
    val totalVotes = votesA + votesB
    val pctA by animateFloatAsState(
        targetValue = if (totalVotes > 0) votesA.toFloat() / totalVotes else 0.5f,
        label = "pct_a"
    )
    val isFav = prompt.id in favorites

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        JamaaTopBar(
            title = "لو خيروك",
            subtitle = if (finished) "انتهت الجلسة" else "سؤال ${index + 1} من ${prompts.size}",
            onBack = onExit,
            onRulesClick = { showRules = true },
            trailingContent = {
                if (!finished) {
                    IconButton(
                        onClick = {
                            sfx.lightTap()
                            if (isFav) favorites.remove(prompt.id) else favorites.add(prompt.id)
                        }
                    ) {
                        Icon(
                            imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "حفظ للمفضلة",
                            tint = if (isFav) DangerRed else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        )

        if (!finished) {
            LinearProgressIndicator(
                progress = { (index + 1).toFloat() / prompts.size.toFloat() },
                color = WouldYouRatherStart,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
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
            if (finished) {
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .background(Brush.linearGradient(listOf(WouldYouRatherStart, WouldYouRatherEnd)))
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.AutoAwesome, null, tint = JamaaGold, modifier = Modifier.size(60.dp))
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "نقاش نار! 🔥",
                            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "أكملتم ${prompts.size} سؤالاً من لو خيروك، وحفظتم ${favorites.size} أسئلة في المفضلة.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White.copy(alpha = 0.92f),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    GradientActionButton(
                        text = "جلسة جديدة",
                        startColor = WouldYouRatherStart,
                        endColor = WouldYouRatherEnd,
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
            } else {
                Text(
                    text = "اضغط على خيارك للتصويت الجماعي!",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                AnimatedContent(
                    targetState = prompt,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    modifier = Modifier.weight(1f).padding(vertical = 16.dp),
                    label = "wyr_prompt"
                ) { current ->
                    Box(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Option A
                            ChoiceCard(
                                label = "الخيار الأول",
                                text = current.optionA,
                                votes = votesA,
                                showPercentage = totalVotes > 0,
                                percentage = (pctA * 100).toInt(),
                                startColor = Color(0xFF6B63FF),
                                endColor = Color(0xFF8B5CF6),
                                onClick = {
                                    sfx.lightTap()
                                    votesA += 1
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("wyr_option_a")
                            )

                            // Option B
                            ChoiceCard(
                                label = "الخيار الثاني",
                                text = current.optionB,
                                votes = votesB,
                                showPercentage = totalVotes > 0,
                                percentage = 100 - (pctA * 100).toInt(),
                                startColor = Color(0xFF00B4D8),
                                endColor = Color(0xFF0096C7),
                                onClick = {
                                    sfx.lightTap()
                                    votesB += 1
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("wyr_option_b")
                            )
                        }

                        // Floating VS Badge
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .align(Alignment.Center)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.background)
                                .border(3.dp, JamaaGold, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "أو",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = JamaaGold
                            )
                        }
                    }
                }

                // Live Vote Split Bar
                if (totalVotes > 0) {
                    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(14.dp)
                                .clip(RoundedCornerShape(50))
                        ) {
                            if (votesA > 0) {
                                Box(
                                    modifier = Modifier
                                        .weight(pctA.coerceAtLeast(0.08f))
                                        .fillMaxHeight()
                                        .background(Color(0xFF6B63FF))
                                )
                            }
                            if (votesB > 0) {
                                Box(
                                    modifier = Modifier
                                        .weight((1f - pctA).coerceAtLeast(0.08f))
                                        .fillMaxHeight()
                                        .background(Color(0xFF00B4D8))
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "إجمالي الأصوات: $totalVotes",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .height(56.dp)
                            .clickable {
                                sfx.lightTap()
                                votesA = 0
                                votesB = 0
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        ) {
                            Icon(Icons.Rounded.Shuffle, null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("تصفير", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    GradientActionButton(
                        text = if (index < prompts.lastIndex) "السؤال التالي" else "إنهاء الجلسة",
                        startColor = WouldYouRatherStart,
                        endColor = WouldYouRatherEnd,
                        onClick = {
                            sfx.lightTap()
                            if (index < prompts.lastIndex) {
                                index += 1
                            } else {
                                onRoundComplete()
                                finished = true
                            }
                        },
                        height = 56.dp,
                        modifier = Modifier.weight(1f).testTag("wyr_next_btn")
                    )
                }
            }
        }
    }

    if (showRules) {
        RulesBottomSheet(game = gameInfo, onDismiss = { showRules = false })
    }
}

@Composable
private fun ChoiceCard(
    label: String,
    text: String,
    votes: Int,
    showPercentage: Boolean,
    percentage: Int,
    startColor: Color,
    endColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(listOf(startColor, endColor)))
            .clickable(onClick = onClick)
            .padding(22.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.2f))
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White)
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 22.sp,
                    lineHeight = 30.sp
                ),
                color = Color.White,
                textAlign = TextAlign.Center
            )
            if (showPercentage) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "$percentage%  ($votes أصوات)",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = JamaaGold
                )
            }
        }
    }
}
