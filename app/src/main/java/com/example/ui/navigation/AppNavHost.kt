package com.example.ui.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ui.components.rememberLeaveGuard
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
    val sets by viewModel.sets.collectAsStateWithLifecycle()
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
            val editing = setupMode == SetupFlowMode.EDIT_PLAYERS
            // 새 게임을 만드는 중이면 뒤 단계에서 고친 내용까지 함께 살핀다.
            val changed = remember(playerDrafts, sliceDrafts, penaltyDrafts) { viewModel.hasUnsavedChanges() }
            val submit: () -> Unit = {
                viewModel.commitPlayerDrafts {
                    if (editing) navController.popBackStack() else navController.navigate(Routes.ROULETTE_SETUP)
                }
            }
            PlayerSetupScreen(
                drafts = playerDrafts,
                duplicateName = duplicate,
                isEditMode = editing,
                interceptBack = changed,
                viewModel = viewModel,
                onBack = rememberLeaveGuard(changed, duplicate == null, submit.takeIf { editing }) { navController.popBackStack() },
                onSubmit = submit
            )
        }

        composable(Routes.ROULETTE_SETUP) {
            val editing = setupMode == SetupFlowMode.EDIT_SLICES
            val changed = editing && remember(sliceDrafts) { viewModel.hasUnsavedChanges() }
            val submit: () -> Unit = {
                if (editing) viewModel.saveEditedSlices { navController.popBackStack() }
                else navController.navigate(Routes.PENALTY_SETUP)
            }
            RouletteSetupScreen(
                slices = sliceDrafts,
                isEditOnlyMode = editing,
                sets = sets,
                viewModel = viewModel,
                interceptBack = changed,
                onBack = rememberLeaveGuard(changed, MainViewModel.isPlayable(sliceDrafts), submit) { navController.popBackStack() },
                onSubmit = submit
            )
        }

        composable(Routes.PENALTY_SETUP) {
            val isNewGame = setupMode == SetupFlowMode.NEW_GAME
            val changed = !isNewGame && remember(penaltyDrafts) { viewModel.hasUnsavedChanges() }
            val submit: () -> Unit = {
                viewModel.savePenalties {
                    if (isNewGame) navController.navigate(Routes.GAME) { popUpTo(Routes.HOME) }
                    else navController.popBackStack()
                }
            }
            PenaltySetupScreen(
                penalties = penaltyDrafts,
                isNewGame = isNewGame,
                viewModel = viewModel,
                interceptBack = changed,
                onBack = rememberLeaveGuard(changed, penaltyDrafts.isNotEmpty(), submit) { navController.popBackStack() },
                onSubmit = submit
            )
        }

        composable(Routes.GAME) {
            GameScreen(
                players = players,
                slices = slices,
                sets = sets,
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
