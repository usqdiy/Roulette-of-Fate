package com.example.ui.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.AwardScreen
import com.example.ui.screens.GameScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PenaltySetupScreen
import com.example.ui.screens.PlayerSetupScreen
import com.example.ui.screens.RankingScreen
import com.example.ui.screens.RouletteSetupScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SeatSetupScreen
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.SetupFlowMode

object Routes {
    const val HOME = "home"
    const val PLAYER_SETUP = "player_setup"
    const val ROULETTE_SETUP = "roulette_setup"
    const val PENALTY_SETUP = "penalty_setup"
    const val GAME = "game"
    const val RANKINGS = "rankings"
    const val SETTINGS = "settings"
    const val AWARD = "award"
    const val SEATS = "seats"
}

@Composable
fun AppNavHost(
    viewModel: MainViewModel,
    navController: NavHostController = rememberNavController()
) {
    val players by viewModel.players.collectAsStateWithLifecycle()
    val slices by viewModel.slices.collectAsStateWithLifecycle()
    val roundRecords by viewModel.roundRecords.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val setupMode by viewModel.setupFlowMode.collectAsStateWithLifecycle()
    val playerDrafts by viewModel.playerDrafts.collectAsStateWithLifecycle()
    val sliceDrafts by viewModel.sliceDrafts.collectAsStateWithLifecycle()
    val penaltyDrafts by viewModel.penaltyDrafts.collectAsStateWithLifecycle()
    val gameState by viewModel.gameState.collectAsStateWithLifecycle()
    val savedSets by viewModel.savedSets.collectAsStateWithLifecycle()
    val gameFinished by viewModel.gameFinished.collectAsStateWithLifecycle()

    LaunchedEffect(navController) {
        viewModel.openAward.collect { navController.navigate(Routes.AWARD) { launchSingleTop = true } }
    }

    val hasValidSavedGame = settings.hasSavedGame && players.isNotEmpty() && slices.size >= 2
    val nextRoundNumber = (roundRecords.maxOfOrNull { it.roundNumber } ?: 0) + 1

    NavHost(
        navController = navController,
        startDestination = Routes.HOME,
        enterTransition = { fadeIn() },
        exitTransition = { fadeOut() }
    ) {
        composable(Routes.HOME) {
            HomeScreen(
                hasSavedGame = hasValidSavedGame,
                slices = slices,
                playerCount = players.size,
                roundCount = roundRecords.size,
                onNewGame = {
                    viewModel.beginNewGameSetup()
                    navController.navigate(Routes.PLAYER_SETUP)
                },
                onContinueGame = {
                    navController.navigate(Routes.GAME)
                },
                onOpenRankings = {
                    navController.navigate(Routes.RANKINGS)
                },
                onOpenSettings = {
                    navController.navigate(Routes.SETTINGS)
                },
                onLogoHeld = {
                    navController.navigate(Routes.SEATS) { launchSingleTop = true }
                }
            )
        }

        composable(Routes.PLAYER_SETUP) {
            val duplicate = viewModel.findDuplicatePlayerName(playerDrafts)
            PlayerSetupScreen(
                drafts = playerDrafts,
                duplicateName = duplicate,
                isEditMode = setupMode == SetupFlowMode.EDIT_PLAYERS,
                onCountChange = viewModel::setPlayerCount,
                onNameChange = viewModel::updatePlayerDraftName,
                onBack = { navController.popBackStack() },
                onSubmit = {
                    viewModel.commitPlayerDrafts {
                        if (setupMode == SetupFlowMode.EDIT_PLAYERS) {
                            navController.popBackStack()
                        } else {
                            navController.navigate(Routes.ROULETTE_SETUP)
                        }
                    }
                }
            )
        }

        composable(Routes.ROULETTE_SETUP) {
            RouletteSetupScreen(
                slices = sliceDrafts,
                isEditOnlyMode = setupMode == SetupFlowMode.EDIT_SLICES,
                savedSets = savedSets,
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onSubmit = {
                    if (setupMode == SetupFlowMode.EDIT_SLICES) {
                        viewModel.saveEditedSlices { navController.popBackStack() }
                    } else {
                        navController.navigate(Routes.PENALTY_SETUP)
                    }
                }
            )
        }

        composable(Routes.PENALTY_SETUP) {
            val isNewGame = setupMode == SetupFlowMode.NEW_GAME
            PenaltySetupScreen(
                penalties = penaltyDrafts,
                isNewGame = isNewGame,
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onSubmit = {
                    viewModel.savePenalties {
                        if (isNewGame) navController.navigate(Routes.GAME) { popUpTo(Routes.HOME) }
                        else navController.popBackStack()
                    }
                }
            )
        }

        composable(Routes.GAME) {
            GameScreen(
                players = players,
                slices = slices,
                savedSets = savedSets,
                roundNumber = nextRoundNumber,
                settings = settings,
                gameState = gameState,
                gameFinished = gameFinished,
                viewModel = viewModel,
                onBack = { navController.popBackStack(Routes.HOME, inclusive = false) },
                onOpenRankings = { navController.navigate(Routes.RANKINGS) },
                onOpenAward = { navController.navigate(Routes.AWARD) },
                onEditSlices = {
                    viewModel.beginEditSlicesSetup()
                    navController.navigate(Routes.ROULETTE_SETUP)
                }
            )
        }

        composable(Routes.RANKINGS) {
            RankingScreen(
                players = players,
                roundRecords = roundRecords,
                onBack = { navController.popBackStack() },
                onOpenAward = { navController.navigate(Routes.AWARD) },
                onResetGame = {
                    viewModel.resetEntireGame {
                        navController.navigate(Routes.HOME) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                }
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                settings = settings,
                hasSavedGame = hasValidSavedGame,
                onUpdate = viewModel::updateSettings,
                onEditPlayers = {
                    viewModel.beginEditPlayersSetup()
                    navController.navigate(Routes.PLAYER_SETUP)
                },
                onEditRoulette = {
                    viewModel.beginEditSlicesSetup()
                    navController.navigate(Routes.ROULETTE_SETUP)
                },
                onEditPenalties = {
                    viewModel.beginEditPenaltiesSetup()
                    navController.navigate(Routes.PENALTY_SETUP)
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.AWARD) {
            AwardScreen(
                players = players,
                settings = settings,
                roundCount = roundRecords.size,
                reduceMotion = viewModel.isReduceMotionEnabled(),
                onContinue = {
                    // 종료 조건을 채워 열린 시상식이면 조건을 넘기고 게임을 이어간다.
                    if (gameFinished) viewModel.continueAfterEnd { navController.popBackStack() }
                    else navController.popBackStack()
                },
                onRestart = {
                    viewModel.restartWithSamePlayers {
                        navController.navigate(Routes.GAME) { popUpTo(Routes.HOME) }
                    }
                },
                onHome = { navController.popBackStack(Routes.HOME, inclusive = false) }
            )
        }

        composable(Routes.SEATS) {
            SeatSetupScreen(
                players = players,
                settings = settings,
                onUpdate = viewModel::updateSettings,
                onBack = { navController.popBackStack(Routes.HOME, inclusive = false) }
            )
        }
    }
}
