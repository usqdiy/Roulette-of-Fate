package com.example.ui.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.GameScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PlayerSetupScreen
import com.example.ui.screens.RankingScreen
import com.example.ui.screens.RouletteSetupScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TrickTargetScreen
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.SetupFlowMode

object Routes {
    const val HOME = "home"
    const val PLAYER_SETUP = "player_setup"
    const val ROULETTE_SETUP = "roulette_setup"
    const val GAME = "game"
    const val RANKINGS = "rankings"
    const val SETTINGS = "settings"
    const val HIDDEN_TARGET = "target_select"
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
    val gameState by viewModel.gameState.collectAsStateWithLifecycle()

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
                playerCount = players.size,
                sliceCount = slices.size,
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
                onOpenHiddenTarget = {
                    navController.navigate(Routes.HIDDEN_TARGET)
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
                onAddSlice = viewModel::addSliceDraft,
                onUpdateSlice = viewModel::updateSliceDraft,
                onDeleteSlice = viewModel::removeSliceDraft,
                onMoveUp = viewModel::moveSliceDraftUp,
                onMoveDown = viewModel::moveSliceDraftDown,
                onBulkAppend = viewModel::appendBulkSlices,
                onResetDefault = viewModel::resetSlicesToDefault,
                onBack = { navController.popBackStack() },
                onSaveAndStart = {
                    viewModel.saveSetupAndStart {
                        if (setupMode == SetupFlowMode.EDIT_SLICES) {
                            navController.popBackStack()
                        } else {
                            navController.navigate(Routes.GAME) {
                                popUpTo(Routes.HOME) { inclusive = false }
                            }
                        }
                    }
                }
            )
        }

        composable(Routes.GAME) {
            GameScreen(
                players = players,
                slices = slices,
                roundNumber = nextRoundNumber,
                settings = settings,
                gameState = gameState,
                reduceMotion = viewModel.isReduceMotionEnabled(),
                onBack = {
                    navController.popBackStack(Routes.HOME, inclusive = false)
                },
                onOpenRankings = {
                    navController.navigate(Routes.RANKINGS)
                },
                onEditSlices = {
                    viewModel.beginEditSlicesSetup()
                    navController.navigate(Routes.ROULETTE_SETUP)
                },
                onStartClick = viewModel::startSpinFromButton,
                onLeftCornerDown = viewModel::onLeftCornerDown,
                onLeftCornerUp = viewModel::onLeftCornerUp,
                onRightCornerDown = viewModel::onRightCornerDown,
                onRightCornerUp = viewModel::onRightCornerUp,
                onSliceBoundaryCrossed = viewModel::onWheelSliceTick,
                onSpinComplete = viewModel::onWheelSpinFinished,
                onUsePass = viewModel::usePassItem,
                onOpenTargetPicker = viewModel::openTargetPicker,
                onDismissTargetPicker = viewModel::dismissTargetPicker,
                onSelectTargetPlayer = viewModel::selectTargetPlayer,
                onUseDouble = viewModel::useDoubleItem,
                onConfirmRound = viewModel::confirmCurrentRound,
                onBuyItemInShop = viewModel::buyItemForPlayer,
                onConsumeNotice = viewModel::consumeNotice
            )
        }

        composable(Routes.RANKINGS) {
            RankingScreen(
                players = players,
                roundRecords = roundRecords,
                onBack = { navController.popBackStack() },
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
                onSave = viewModel::saveSettings,
                onEditPlayers = {
                    viewModel.beginEditPlayersSetup()
                    navController.navigate(Routes.PLAYER_SETUP)
                },
                onEditRoulette = {
                    viewModel.beginEditSlicesSetup()
                    navController.navigate(Routes.ROULETTE_SETUP)
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.HIDDEN_TARGET) {
            TrickTargetScreen(
                players = players,
                selectedPlayerId = settings.trickTargetPlayerId,
                onSelectPlayer = { playerId ->
                    viewModel.setTrickTargetPlayer(playerId)
                    navController.popBackStack()
                },
                onBack = { navController.popBackStack() }
            )
        }
    }
}
