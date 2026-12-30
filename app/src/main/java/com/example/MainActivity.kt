package com.example

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.ALL_GAMES
import com.example.data.AppSettings
import com.example.data.GameId
import com.example.data.SettingsRepository
import com.example.data.WrongAnswerMode
import com.example.data.gameInfoById
import com.example.ui.screens.GameSessionConfig
import com.example.ui.screens.GameSetupScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.games.AnswerWrongScreen
import com.example.ui.screens.games.BombGameScreen
import com.example.ui.screens.games.CharadesScreen
import com.example.ui.screens.games.HeadsUpScreen
import com.example.ui.screens.games.OutOfBoxScreen
import com.example.ui.screens.games.WouldYouRatherScreen
import com.example.ui.theme.JamaaTheme
import com.example.util.SoundAndHaptics
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private object Routes {
    const val HOME = "home"
    const val SETTINGS = "settings"
    const val SETUP = "setup/{gameId}"
    const val PLAY = "play/{gameId}"

    fun setup(gameId: GameId) = "setup/${gameId.routeKey}"
    fun play(gameId: GameId) = "play/${gameId.routeKey}"
}

class JamaaViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = SettingsRepository(application)

    val settings: StateFlow<AppSettings> = repository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppSettings()
    )

    private val _activeConfig = MutableStateFlow<GameSessionConfig?>(null)
    val activeConfig: StateFlow<GameSessionConfig?> = _activeConfig.asStateFlow()

    fun setActiveConfig(config: GameSessionConfig) {
        _activeConfig.value = config
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch { repository.setDarkMode(enabled) }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setSoundEnabled(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setHapticsEnabled(enabled) }
    }

    fun savePlayers(names: List<String>) {
        viewModelScope.launch { repository.savePlayers(names) }
    }

    fun recordRoundComplete() {
        viewModelScope.launch { repository.incrementRoundsPlayed() }
    }

    fun resetStats() {
        viewModelScope.launch { repository.resetStats() }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            JamaaApp()
        }
    }
}

@Composable
fun JamaaApp(viewModel: JamaaViewModel = viewModel()) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val activeConfig by viewModel.activeConfig.collectAsStateWithLifecycle()
    val navController = rememberNavController()

    val sfx = remember(context) { SoundAndHaptics(context.applicationContext) }
    LaunchedEffect(settings.soundEnabled, settings.hapticsEnabled) {
        sfx.soundEnabled = settings.soundEnabled
        sfx.hapticsEnabled = settings.hapticsEnabled
    }
    DisposableEffect(sfx) {
        onDispose { sfx.release() }
    }

    JamaaTheme(darkTheme = settings.isDarkMode) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = Routes.HOME,
                enterTransition = { fadeIn(animationSpec = tween(220)) },
                exitTransition = { fadeOut(animationSpec = tween(180)) },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                composable(Routes.HOME) {
                    HomeScreen(
                        settings = settings,
                        onSelectGame = { gameId ->
                            sfx.lightTap()
                            navController.navigate(Routes.setup(gameId))
                        },
                        onOpenSettings = {
                            sfx.lightTap()
                            navController.navigate(Routes.SETTINGS)
                        },
                        onQuickRandomGame = {
                            sfx.lightTap()
                            val randomGame = ALL_GAMES.random()
                            navController.navigate(Routes.setup(randomGame.id))
                        }
                    )
                }

                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        settings = settings,
                        onBack = { navController.popBackStack() },
                        onToggleDarkMode = viewModel::setDarkMode,
                        onToggleSound = viewModel::setSoundEnabled,
                        onToggleHaptics = viewModel::setHapticsEnabled,
                        onSavePlayers = viewModel::savePlayers,
                        onResetStats = viewModel::resetStats
                    )
                }

                composable(
                    route = Routes.SETUP,
                    arguments = listOf(navArgument("gameId") { type = NavType.StringType })
                ) { entry ->
                    val key = entry.arguments?.getString("gameId")
                    val gameId = GameId.entries.firstOrNull { it.routeKey == key } ?: GameId.OUT_OF_BOX
                    val gameInfo = remember(gameId) { gameInfoById(gameId) }

                    GameSetupScreen(
                        game = gameInfo,
                        savedPlayers = settings.savedPlayers,
                        onBack = { navController.popBackStack() },
                        onSavePlayers = viewModel::savePlayers,
                        onStartGame = { config ->
                            sfx.lightTap()
                            viewModel.setActiveConfig(config)
                            navController.navigate(Routes.play(gameId))
                        }
                    )
                }

                composable(
                    route = Routes.PLAY,
                    arguments = listOf(navArgument("gameId") { type = NavType.StringType })
                ) { entry ->
                    val key = entry.arguments?.getString("gameId")
                    val gameId = GameId.entries.firstOrNull { it.routeKey == key } ?: GameId.OUT_OF_BOX
                    val fallbackConfig = remember(gameId, settings.savedPlayers) {
                        GameSessionConfig(
                            gameId = gameId,
                            players = settings.savedPlayers.ifEmpty { listOf("أحمد", "سارة", "خالد", "نورة") },
                            category = gameInfoById(gameId).categories.firstOrNull() ?: "الكل",
                            timerSeconds = if (gameId == GameId.OUT_OF_BOX) 180 else if (gameId == GameId.ANSWER_WRONG) 8 else 60,
                            rounds = if (gameId == GameId.CHARADES) 4 else 10,
                            spyCount = 1,
                            wrongAnswerMode = WrongAnswerMode.PARTY,
                            teamAName = "الفريق الأزرق",
                            teamBName = "الفريق البرتقالي"
                        )
                    }
                    val config = activeConfig?.takeIf { it.gameId == gameId } ?: fallbackConfig
                    val goHome: () -> Unit = {
                        navController.popBackStack(Routes.HOME, inclusive = false)
                    }

                    when (gameId) {
                        GameId.OUT_OF_BOX -> OutOfBoxScreen(
                            config = config,
                            sfx = sfx,
                            onRoundComplete = viewModel::recordRoundComplete,
                            onExit = goHome
                        )
                        GameId.ANSWER_WRONG -> AnswerWrongScreen(
                            config = config,
                            sfx = sfx,
                            onRoundComplete = viewModel::recordRoundComplete,
                            onExit = goHome
                        )
                        GameId.CHARADES -> CharadesScreen(
                            config = config,
                            sfx = sfx,
                            onRoundComplete = viewModel::recordRoundComplete,
                            onExit = goHome
                        )
                        GameId.HEADS_UP -> HeadsUpScreen(
                            config = config,
                            sfx = sfx,
                            onRoundComplete = viewModel::recordRoundComplete,
                            onExit = goHome
                        )
                        GameId.WOULD_YOU_RATHER -> WouldYouRatherScreen(
                            config = config,
                            sfx = sfx,
                            onRoundComplete = viewModel::recordRoundComplete,
                            onExit = goHome
                        )
                        GameId.BOMB -> BombGameScreen(
                            config = config,
                            sfx = sfx,
                            onRoundComplete = viewModel::recordRoundComplete,
                            onExit = goHome
                        )
                    }
                }
            }
        }
    }
}
