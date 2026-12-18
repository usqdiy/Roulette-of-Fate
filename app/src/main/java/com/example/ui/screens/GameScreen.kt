package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Leaderboard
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.AppSettings
import com.example.domain.model.Player
import com.example.domain.model.RouletteSet
import com.example.domain.model.RouletteSlice
import com.example.domain.model.ScreenCorner
import com.example.ui.components.ConfettiBurstOverlay
import com.example.ui.components.MidnightArcadeBackground
import com.example.ui.components.PlayersShopBottomSheet
import com.example.ui.components.ResultCardDialog
import com.example.ui.components.RouletteSetsDialog
import com.example.ui.components.RouletteWheelBoard
import com.example.ui.components.TargetPickerDialog
import com.example.ui.theme.ArcadeLime
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.MidnightSurfaceHigh
import com.example.ui.theme.NumericFontFamily
import com.example.ui.viewmodel.GamePhase
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.SpinGameState

@Composable
fun GameScreen(
    players: List<Player>,
    slices: List<RouletteSlice>,
    savedSets: List<RouletteSet>,
    roundNumber: Int,
    settings: AppSettings,
    gameState: SpinGameState,
    gameFinished: Boolean,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenRankings: () -> Unit,
    onOpenAward: () -> Unit,
    onEditSlices: () -> Unit
) {
    // 결과가 나오기 전에는 뒤로 가기를 막는다.
    BackHandler(enabled = gameState.isBusy) {}

    var livePointerSliceIndex by remember { mutableIntStateOf(0) }
    var showShopSheet by remember { mutableStateOf(false) }
    var showSets by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val reduceMotion = remember { viewModel.isReduceMotionEnabled() }

    // 게임 화면에서는 화면이 저절로 꺼지지 않는다.
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    LaunchedEffect(gameState.userNotice) {
        val notice = gameState.userNotice ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(notice)
        viewModel.consumeNotice()
    }

    val currentPointerSlice = slices.getOrNull(livePointerSliceIndex.coerceIn(0, (slices.size - 1).coerceAtLeast(0)))
    val isLargeWheel = slices.size > 16

    MidnightArcadeBackground {
        Box(modifier = Modifier.fillMaxSize().observeCorners(settings.cornerSizeDp, viewModel)) {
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
                        onClick = { showSets = true },
                        enabled = !gameState.isBusy,
                        modifier = Modifier.testTag("game_sets_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Dashboard,
                            contentDescription = stringResource(R.string.sets_title),
                            tint = if (gameState.isBusy) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                            else MaterialTheme.colorScheme.onBackground
                        )
                    }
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
                            .widthIn(max = 520.dp)
                            .fillMaxWidth()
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

                // Hero Roulette Wheel
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(max = 460.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    RouletteWheelBoard(
                        slices = slices,
                        startRotationDeg = gameState.wheelStartRotationDeg,
                        targetRotationDeg = gameState.wheelTargetRotationDeg,
                        durationMs = gameState.wheelAnimationDurationMs,
                        spinning = gameState.phase == GamePhase.SPINNING_WHEEL,
                        spinSequenceToken = gameState.spinSequenceToken,
                        onPointerSliceChanged = { livePointerSliceIndex = it },
                        onSliceBoundaryCrossed = viewModel::onWheelTick,
                        onSpinComplete = viewModel::onWheelSpinFinished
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

                val canSpin = players.count { !it.resting } >= 2 && slices.size >= 2
                Button(
                    onClick = if (gameFinished) onOpenAward else viewModel::startSpin,
                    enabled = gameState.phase == GamePhase.IDLE && (gameFinished || canSpin),
                    modifier = Modifier
                        .padding(horizontal = 92.dp)
                        .padding(top = 4.dp, bottom = 20.dp)
                        .widthIn(max = 260.dp)
                        .fillMaxWidth()
                        .heightIn(min = 64.dp)
                        .testTag("game_start_button"),
                    shape = RoundedCornerShape(32.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    colors = ButtonDefaults.buttonColors(
                        disabledContainerColor = MidnightSurfaceHigh,
                        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                ) {
                    Text(
                        text = stringResource(
                            when {
                                gameState.isBusy -> R.string.game_spinning
                                gameFinished -> R.string.game_open_award
                                else -> R.string.game_start
                            }
                        ),
                        style = MaterialTheme.typography.titleLarge,
                        fontSize = 23.sp,
                        maxLines = 1
                    )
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

    val round = gameState.round
    if (gameState.phase == GamePhase.RESULT_READY && round != null) {
        ResultCardDialog(
            round = round,
            players = players,
            settings = settings,
            onUsePass = viewModel::usePassItem,
            onUseTarget = { viewModel.showTargetPicker(true) },
            onUseDouble = viewModel::useDoubleItem,
            onSelectVictim = viewModel::selectVictim,
            onRespin = viewModel::respin,
            onConfirm = viewModel::confirmRound
        )
        val winnerId = round.singleWinnerId
        if (gameState.showTargetPicker && winnerId != null) {
            TargetPickerDialog(
                players = players,
                currentWinnerId = winnerId,
                onSelect = viewModel::selectTargetPlayer,
                onDismiss = { viewModel.showTargetPicker(false) }
            )
        }
    }

    if (showShopSheet) {
        PlayersShopBottomSheet(
            players = players,
            settings = settings,
            onBuyItem = viewModel::buyItem,
            onSetResting = viewModel::setResting,
            onDismiss = { showShopSheet = false }
        )
    }

    if (showSets) {
        RouletteSetsDialog(
            savedSets = savedSets,
            onPick = viewModel::applySetToGame,
            onDelete = viewModel::deleteSet,
            onDismiss = { showSets = false }
        )
    }
}

/**
 * 화면 네 모서리의 터치 위치만 지켜본다. 터치를 가로채지 않고 아무 반응도 그리지 않으므로
 * 버튼은 평소처럼 눌리고 화면에는 변화가 없다. 시스템 막대 높이를 더해 기기마다 다른
 * 하단 제스처 영역 위에서도 같은 크기로 눌린다.
 */
@Composable
private fun Modifier.observeCorners(sizeDp: Int, viewModel: MainViewModel): Modifier {
    val density = LocalDensity.current
    val bottomInset = WindowInsets.navigationBars.getBottom(density)
    val topInset = WindowInsets.statusBars.getTop(density)
    return pointerInput(sizeDp, bottomInset, topInset) {
        val zone = sizeDp.dp.toPx()
        // 위쪽 모서리는 상단 버튼 줄 바로 아래에서 시작한다.
        val topStart = topInset + 60.dp.toPx()
        val owners = mutableMapOf<PointerId, ScreenCorner>()

        fun cornerAt(x: Float, y: Float): ScreenCorner? {
            val left = x <= zone
            val right = x >= size.width - zone
            val bottom = y >= size.height - bottomInset - zone
            val top = y in topStart..(topStart + zone)
            return when {
                bottom && left -> ScreenCorner.BOTTOM_LEFT
                bottom && right -> ScreenCorner.BOTTOM_RIGHT
                top && left -> ScreenCorner.TOP_LEFT
                top && right -> ScreenCorner.TOP_RIGHT
                else -> null
            }
        }

        awaitPointerEventScope {
            while (true) {
                awaitPointerEvent(PointerEventPass.Initial).changes.forEach { change ->
                    if (change.changedToDownIgnoreConsumed()) {
                        cornerAt(change.position.x, change.position.y)?.let {
                            owners[change.id] = it
                            viewModel.onCornerDown(it)
                        }
                    } else if (change.changedToUpIgnoreConsumed()) {
                        owners.remove(change.id)?.let(viewModel::onCornerUp)
                    }
                }
            }
        }
    }
}
