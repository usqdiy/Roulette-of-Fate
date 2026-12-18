package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.AppSettings
import com.example.domain.model.ItemType
import com.example.domain.model.Player
import com.example.domain.model.RouletteSlice
import com.example.ui.components.ConfettiBurstOverlay
import com.example.ui.components.MidnightArcadeBackground
import com.example.ui.components.NoCandidatesDialog
import com.example.ui.components.PlayersShopBottomSheet
import com.example.ui.components.ResultCardDialog
import com.example.ui.components.RouletteWheelBoard
import com.example.ui.components.TargetPickerDialog
import com.example.ui.theme.ArcadeLime
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.MidnightSurfaceHigh
import com.example.ui.theme.NumericFontFamily
import com.example.ui.viewmodel.GamePhase
import com.example.ui.viewmodel.SpinGameState

@Composable
fun GameScreen(
    players: List<Player>,
    slices: List<RouletteSlice>,
    roundNumber: Int,
    settings: AppSettings,
    gameState: SpinGameState,
    reduceMotion: Boolean,
    onBack: () -> Unit,
    onOpenRankings: () -> Unit,
    onEditSlices: () -> Unit,
    onStartClick: () -> Unit,
    onLeftCornerDown: () -> Unit,
    onLeftCornerUp: () -> Unit,
    onRightCornerDown: () -> Unit,
    onRightCornerUp: () -> Unit,
    onSliceBoundaryCrossed: () -> Unit,
    onSpinComplete: (Float) -> Unit,
    onUsePass: () -> Unit,
    onOpenTargetPicker: () -> Unit,
    onDismissTargetPicker: () -> Unit,
    onSelectTargetPlayer: (Long) -> Unit,
    onUseDouble: () -> Unit,
    onConfirmRound: () -> Unit,
    onBuyItemInShop: (Long, ItemType, (Boolean) -> Unit) -> Unit,
    onConsumeNotice: () -> Unit
) {
    // Prevent accidental exit while spinning wheel or drawing winner name
    BackHandler(enabled = gameState.isBusy) {}

    var livePointerSliceIndex by remember { mutableIntStateOf(0) }
    var showShopSheet by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(gameState.userNotice) {
        val notice = gameState.userNotice ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(notice)
        onConsumeNotice()
    }

    val currentPointerSlice = slices.getOrNull(livePointerSliceIndex.coerceIn(0, (slices.size - 1).coerceAtLeast(0)))
    val isLargeWheel = slices.size > 16

    MidnightArcadeBackground {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Minimal top bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        enabled = !gameState.isBusy,
                        modifier = Modifier.testTag("game_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = if (gameState.isBusy) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                            else MaterialTheme.colorScheme.onBackground
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MidnightSurfaceHigh
                    ) {
                        Text(
                            text = stringResource(R.string.game_round_badge, roundNumber),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = NumericFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = ArcadeLime,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    IconButton(
                        onClick = onEditSlices,
                        enabled = !gameState.isBusy,
                        modifier = Modifier.testTag("game_edit_slices_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = stringResource(R.string.game_edit_slices),
                            tint = if (gameState.isBusy) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                            else MaterialTheme.colorScheme.onBackground
                        )
                    }
                    IconButton(
                        onClick = { showShopSheet = true },
                        enabled = !gameState.isBusy,
                        modifier = Modifier.testTag("game_shop_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ShoppingBag,
                            contentDescription = stringResource(R.string.game_players_shop),
                            tint = if (gameState.isBusy) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                            else MaterialTheme.colorScheme.onBackground
                        )
                    }
                    IconButton(
                        onClick = onOpenRankings,
                        enabled = !gameState.isBusy,
                        modifier = Modifier.testTag("game_rankings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Leaderboard,
                            contentDescription = stringResource(R.string.home_rankings),
                            tint = if (gameState.isBusy) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                            else MaterialTheme.colorScheme.onBackground
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Live readout directly above the wheel (big & bold when > 16 slices)
                if (currentPointerSlice != null) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 520.dp)
                            .padding(horizontal = 20.dp)
                            .testTag("live_pointer_slice_banner"),
                        shape = RoundedCornerShape(22.dp),
                        color = MidnightSurface
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    width = 1.5.dp,
                                    color = Color(currentPointerSlice.colorHex).copy(alpha = 0.75f),
                                    shape = RoundedCornerShape(22.dp)
                                )
                                .padding(
                                    horizontal = 16.dp,
                                    vertical = if (isLargeWheel) 14.dp else 10.dp
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(currentPointerSlice.colorHex)
                            ) {
                                Text(
                                    text = "${livePointerSliceIndex + 1}",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = NumericFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color(0xFF0C1226),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = currentPointerSlice.label,
                                style = if (isLargeWheel) MaterialTheme.typography.headlineMedium
                                else MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(0.5f))

                // Hero Roulette Wheel
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 460.dp)
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    RouletteWheelBoard(
                        slices = slices,
                        startRotationDeg = gameState.wheelStartRotationDeg,
                        targetRotationDeg = gameState.wheelTargetRotationDeg,
                        durationMs = gameState.wheelAnimationDurationMs,
                        spinSequenceToken = gameState.spinSequenceToken,
                        onPointerSliceChanged = { livePointerSliceIndex = it },
                        onSliceBoundaryCrossed = onSliceBoundaryCrossed,
                        onSpinComplete = onSpinComplete,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Dramatic name-cycling reveal overlay (cycles ALL names equally)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = gameState.phase == GamePhase.DRAWING_NAME,
                        enter = fadeIn() + scaleIn(initialScale = 0.85f),
                        exit = fadeOut() + scaleOut(targetScale = 0.9f)
                    ) {
                        Card(
                            shape = RoundedCornerShape(28.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MidnightSurfaceHigh.copy(alpha = 0.96f)
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
                            modifier = Modifier
                                .padding(horizontal = 24.dp)
                                .border(
                                    width = 2.dp,
                                    color = ArcadeLime,
                                    shape = RoundedCornerShape(28.dp)
                                )
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 32.dp, vertical = 22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = stringResource(R.string.game_drawing_name),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ArcadeLime
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = gameState.drawDisplayName,
                                    style = MaterialTheme.typography.displayMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(0.6f))

                // Bottom action area with isolated silent 72dp corner trigger zones
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .height(84.dp)
                ) {
                    // Left-bottom silent zone (72dp, zero ripple/sound/vibration/color, no overlap with button or nav bar)
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .size(72.dp)
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    onLeftCornerDown()
                                    try {
                                        waitForUpOrCancellation()
                                    } finally {
                                        onLeftCornerUp()
                                    }
                                }
                            }
                    )

                    // Right-bottom silent zone (72dp, zero ripple/sound/vibration/color, no overlap with button or nav bar)
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(72.dp)
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    onRightCornerDown()
                                    try {
                                        waitForUpOrCancellation()
                                    } finally {
                                        onRightCornerUp()
                                    }
                                }
                            }
                    )

                    // Primary Start Button (strictly separated from 72dp corners)
                    Button(
                        onClick = onStartClick,
                        enabled = gameState.phase == GamePhase.IDLE && players.isNotEmpty() && slices.size >= 2,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .fillMaxWidth()
                            .padding(horizontal = 88.dp)
                            .widthIn(max = 260.dp)
                            .height(64.dp)
                            .testTag("game_start_button"),
                        shape = RoundedCornerShape(30.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            disabledContainerColor = MidnightSurfaceHigh,
                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    ) {
                        if (gameState.phase == GamePhase.IDLE) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(
                            text = when (gameState.phase) {
                                GamePhase.SPINNING_WHEEL, GamePhase.DRAWING_NAME -> stringResource(R.string.game_spinning)
                                else -> stringResource(R.string.game_start)
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontSize = 23.sp
                        )
                    }
                }
            }

            // Celebratory confetti overlay
            ConfettiBurstOverlay(
                triggerToken = gameState.confettiToken,
                reduceMotion = reduceMotion
            )

            // Snackbar host positioned above bottom controls
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 96.dp, start = 20.dp, end = 20.dp)
            )
        }
    }

    // Winner Result Card
    if (gameState.phase == GamePhase.RESULT_READY) {
        val winner = players.firstOrNull { it.id == gameState.currentWinnerId }
        val slice = gameState.selectedSlice
        if (winner != null && slice != null) {
            ResultCardDialog(
                winner = winner,
                slice = slice,
                doubled = gameState.doubledThisRound,
                settings = settings,
                hasOtherPlayers = players.any { it.id != winner.id },
                onUsePass = onUsePass,
                onUseTarget = onOpenTargetPicker,
                onUseDouble = onUseDouble,
                onConfirm = onConfirmRound
            )
        }
    }

    // Target Picker Dialog
    if (gameState.showTargetPicker && gameState.currentWinnerId != null) {
        TargetPickerDialog(
            players = players,
            currentWinnerId = gameState.currentWinnerId,
            onSelect = onSelectTargetPlayer,
            onDismiss = onDismissTargetPicker
        )
    }

    // Round ended with no candidates left (everyone passed)
    if (gameState.phase == GamePhase.ROUND_ENDED_NO_WINNER && gameState.selectedSlice != null) {
        NoCandidatesDialog(
            slice = gameState.selectedSlice,
            onConfirm = onConfirmRound
        )
    }

    // Players & Pre-round Shop Modal
    if (showShopSheet) {
        PlayersShopBottomSheet(
            players = players,
            settings = settings,
            onBuyItem = { playerId, itemType ->
                onBuyItemInShop(playerId, itemType) { }
            },
            onDismiss = { showShopSheet = false }
        )
    }
}
