package com.example.ui.screens

import android.view.WindowManager
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.R
import com.example.domain.model.AppSettings
import com.example.domain.model.Player
import com.example.domain.model.ScreenCorner
import com.example.ui.components.MidnightArcadeBackground
import com.example.ui.components.ScreenTopBar
import com.example.ui.components.SectionCard
import com.example.ui.components.SwitchRow
import kotlin.math.roundToInt

/** 딜러 설정. 최근 앱 화면에 남지 않도록 가리고, 앱을 벗어나면 저절로 닫힌다. */
@Composable
fun SeatSetupScreen(
    players: List<Player>,
    settings: AppSettings,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit,
    onBack: () -> Unit
) {
    val activity = LocalActivity.current
    DisposableEffect(activity) {
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose { activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE) }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { onBack() }

    MidnightArcadeBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ScreenTopBar(stringResource(R.string.seat_title), onBack)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                SectionCard(stringResource(R.string.seat_skip_title)) {
                    Hint(stringResource(R.string.seat_skip_desc))
                    SeatChips(players, settings.dealerSeat) { seat ->
                        onUpdate { it.copy(dealerSeat = seat ?: 0) }
                    }
                    Hint(stringResource(R.string.seat_corner))
                    CornerChips(settings.dealerCorner) { corner ->
                        // 두 기능이 같은 모서리를 쓰지 않도록 자리를 맞바꾼다.
                        onUpdate {
                            it.copy(
                                dealerCorner = corner,
                                trickCorner = if (it.trickCorner == corner) it.dealerCorner else it.trickCorner
                            )
                        }
                    }
                }
                SectionCard(stringResource(R.string.seat_pick_title)) {
                    Hint(stringResource(R.string.seat_pick_desc))
                    SeatChips(players, settings.trickSeat, allowNone = true) { seat ->
                        onUpdate { it.copy(trickSeat = seat) }
                    }
                    Hint(stringResource(R.string.seat_corner))
                    CornerChips(settings.trickCorner) { corner ->
                        onUpdate {
                            it.copy(
                                trickCorner = corner,
                                dealerCorner = if (it.dealerCorner == corner) it.trickCorner else it.dealerCorner
                            )
                        }
                    }
                }
                SectionCard(stringResource(R.string.seat_touch_title)) {
                    var size by remember { mutableFloatStateOf(settings.cornerSizeDp.toFloat()) }
                    Hint(stringResource(R.string.seat_size, size.roundToInt()))
                    Slider(
                        value = size,
                        onValueChange = { size = it },
                        onValueChangeFinished = { onUpdate { it.copy(cornerSizeDp = size.roundToInt()) } },
                        valueRange = 56f..88f
                    )
                    SwitchRow(
                        stringResource(R.string.seat_hold_only),
                        stringResource(R.string.seat_hold_only_desc),
                        settings.holdOnly,
                        { on -> onUpdate { it.copy(holdOnly = on) } }
                    )
                }
                Hint(stringResource(R.string.seat_note))
            }
        }
    }
}

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SeatChips(
    players: List<Player>,
    selected: Int?,
    allowNone: Boolean = false,
    onSelect: (Int?) -> Unit
) {
    // 아직 게임이 없으면 자리 번호만 보여 준다.
    val seats = if (players.isEmpty()) {
        List(8) { stringResource(R.string.player_seat_label, it + 1) }
    } else {
        players.map { stringResource(R.string.seat_name, it.seatIndex + 1, it.name) }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (allowNone) {
            FilterChip(
                selected = selected == null,
                onClick = { onSelect(null) },
                label = { Text(stringResource(R.string.seat_none)) },
                modifier = Modifier.heightIn(min = 48.dp)
            )
        }
        seats.forEachIndexed { index, label ->
            FilterChip(
                selected = selected == index,
                onClick = { onSelect(index) },
                label = { Text(label) },
                modifier = Modifier.heightIn(min = 48.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CornerChips(selected: ScreenCorner, onSelect: (ScreenCorner) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ScreenCorner.entries.forEach { corner ->
            FilterChip(
                selected = corner == selected,
                onClick = { onSelect(corner) },
                label = {
                    Text(
                        stringResource(
                            when (corner) {
                                ScreenCorner.TOP_LEFT -> R.string.corner_top_left
                                ScreenCorner.TOP_RIGHT -> R.string.corner_top_right
                                ScreenCorner.BOTTOM_LEFT -> R.string.corner_bottom_left
                                ScreenCorner.BOTTOM_RIGHT -> R.string.corner_bottom_right
                            }
                        )
                    )
                },
                modifier = Modifier.heightIn(min = 48.dp)
            )
        }
    }
}
