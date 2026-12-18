package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Leaderboard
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.R
import com.example.domain.model.AppSettings
import com.example.domain.model.Player
import com.example.domain.model.RouletteSet
import com.example.domain.model.RouletteSlice
import com.example.domain.model.ScreenCorner
import com.example.ui.components.BigButton
import com.example.ui.components.ConfettiBurstOverlay
import com.example.ui.components.PlayersSheet
import com.example.ui.components.ResultActions
import com.example.ui.components.ResultScreen
import com.example.ui.components.RouletteSetsDialog
import com.example.ui.components.RouletteWheelBoard
import com.example.ui.components.TargetPickerDialog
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

    val phase = gameState.phase
    val pointed = slices.getOrNull(livePointerSliceIndex.coerceIn(0, (slices.size - 1).coerceAtLeast(0)))
    val colors = MaterialTheme.colorScheme
    // 도는 동안은 차분한 바탕, 멈추면 가리킨 칸의 색이 은은하게 깔린다.
    val page by animateColorAsState(
        if (pointed == null || gameState.isBusy) colors.background
        else lerp(colors.background, Color(pointed.colorHex), if (isSystemInDarkTheme()) 0.18f else 0.34f),
        tween(600),
        label = "page"
    )
    val showResult = phase == GamePhase.RESULT_READY && gameState.round != null
    StatusBarIcons(darkIcons = showResult || !isSystemInDarkTheme())

    Box(
        Modifier
            .fillMaxSize()
            .drawBehind { drawRect(page) }
            .observeCorners(settings.cornerSizeDp, viewModel)
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 12.dp, top = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, enabled = !gameState.isBusy) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.action_back))
                }
                Text(
                    stringResource(R.string.game_round_title, roundNumber),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.onBackground,
                    maxLines = 1,
                    modifier = Modifier.weight(1f).padding(start = 4.dp)
                )
                // 떠 있는 도구 모음
                Surface(shape = CircleShape, color = colors.surface) {
                    Row {
                        ToolIcon(Icons.Rounded.Dashboard, R.string.sets_title, !gameState.isBusy) { showSets = true }
                        ToolIcon(Icons.Rounded.Edit, R.string.game_edit_slices, !gameState.isBusy, onEditSlices)
                        ToolIcon(Icons.Rounded.Group, R.string.shop_title, !gameState.isBusy) { showShopSheet = true }
                        ToolIcon(Icons.Rounded.Leaderboard, R.string.home_rankings, !gameState.isBusy, onOpenRankings)
                    }
                }
            }

            // 바늘이 가리키는 칸. 도는 동안에도 실시간으로 바뀐다.
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 108.dp)
                    .padding(horizontal = 28.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                val drawing = phase == GamePhase.DRAWING_NAME
                Text(
                    if (drawing) gameState.drawDisplayName else pointed?.label.orEmpty(),
                    style = MaterialTheme.typography.displayMedium,
                    color = colors.onBackground,
                    textAlign = TextAlign.Center,
                    maxLines = if (gameState.isBusy) 1 else 2,
                    overflow = TextOverflow.Ellipsis
                )
                val note = when {
                    drawing -> stringResource(R.string.game_drawing_name)
                    gameState.isBusy -> null
                    else -> pointed?.detail?.take(120)?.takeIf { it.isNotBlank() }
                }
                if (note != null) {
                    Text(
                        note,
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }

            Box(
                Modifier
                    .weight(1f)
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                RouletteWheelBoard(
                    slices = slices,
                    startRotationDeg = gameState.wheelStartRotationDeg,
                    targetRotationDeg = gameState.wheelTargetRotationDeg,
                    durationMs = gameState.wheelAnimationDurationMs,
                    spinning = phase == GamePhase.SPINNING_WHEEL,
                    spinSequenceToken = gameState.spinSequenceToken,
                    onPointerSliceChanged = { livePointerSliceIndex = it },
                    onSliceBoundaryCrossed = viewModel::onWheelTick,
                    onSpinComplete = viewModel::onWheelSpinFinished
                )
            }

            val canSpin = players.count { !it.resting } >= 2 && slices.size >= 2
            BigButton(
                text = stringResource(
                    when {
                        gameState.isBusy -> R.string.game_spinning
                        gameFinished -> R.string.game_open_award
                        else -> R.string.game_start
                    }
                ),
                onClick = if (gameFinished) onOpenAward else viewModel::startSpin,
                enabled = phase == GamePhase.IDLE && (gameFinished || canSpin),
                minHeight = 76.dp,
                modifier = Modifier
                    .padding(horizontal = 92.dp)
                    .padding(top = 12.dp, bottom = 22.dp)
                    .widthIn(max = 280.dp)
                    .fillMaxWidth()
                    .testTag("game_start_button")
            )
        }

        val round = gameState.round
        if (showResult && round != null) {
            ResultScreen(
                round = round,
                players = players,
                settings = settings,
                reduceMotion = reduceMotion,
                actions = ResultActions(
                    onPass = viewModel::usePassItem,
                    onTarget = { viewModel.showTargetPicker(true) },
                    onDouble = viewModel::useDoubleItem,
                    onVictim = viewModel::selectVictim,
                    onRefuse = viewModel::refuse,
                    onRespin = viewModel::respin,
                    onConfirm = viewModel::confirmRound
                )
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

        ConfettiBurstOverlay(triggerToken = gameState.confettiToken, reduceMotion = reduceMotion)
        SnackbarHost(
            snackbarHostState,
            Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 110.dp, start = 20.dp, end = 20.dp)
        )
    }

    if (showShopSheet) {
        PlayersSheet(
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

@Composable
private fun ToolIcon(icon: ImageVector, label: Int, enabled: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = enabled) { Icon(icon, stringResource(label)) }
}

/** 밝은 색이 깔리는 화면에서는 상태 표시줄 아이콘을 어둡게 한다. */
@Composable
fun StatusBarIcons(darkIcons: Boolean) {
    val window = LocalActivity.current?.window ?: return
    val systemDark = isSystemInDarkTheme()
    DisposableEffect(window, darkIcons) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.isAppearanceLightStatusBars = darkIcons
        controller.isAppearanceLightNavigationBars = darkIcons
        onDispose {
            controller.isAppearanceLightStatusBars = !systemDark
            controller.isAppearanceLightNavigationBars = !systemDark
        }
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
