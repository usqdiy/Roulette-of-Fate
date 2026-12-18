package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.example.R
import com.example.domain.model.RouletteSlice
import com.example.ui.components.BigButton
import com.example.ui.components.WheelFace
import com.example.util.DefaultData
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** 화면 오른쪽 위로 넘치는 큰 룰렛이 첫인상을 맡는다. 저장된 게임이 있으면 그 룰렛을 보여 준다. */
@Composable
fun HomeScreen(
    hasSavedGame: Boolean,
    slices: List<RouletteSlice>,
    playerCount: Int,
    roundCount: Int,
    onNewGame: () -> Unit,
    onContinueGame: () -> Unit,
    onOpenRankings: () -> Unit,
    onOpenSettings: () -> Unit,
    onLogoHeld: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val wheel = slices.ifEmpty { DefaultData.defaultSlices() }
    val wheelLabel = stringResource(R.string.home_logo_desc)

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(Modifier.widthIn(max = 640.dp).fillMaxSize()) {
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val diameter = min(maxHeight * 1.12f, maxWidth * 1.34f)
                WheelFace(
                    wheel,
                    Modifier
                        .align(Alignment.BottomCenter)
                        .offset(x = maxWidth * 0.2f, y = (-8).dp)
                        .requiredSize(diameter)
                        .rotate(-24f)
                        .semantics { contentDescription = wheelLabel }
                        .testTag("home_logo")
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                val timer = scope.launch {
                                    delay(3000L)
                                    onLogoHeld()
                                }
                                waitForUpOrCancellation()
                                timer.cancel()
                            }
                        }
                )
                Row(
                    Modifier
                        .align(Alignment.TopStart)
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RoundIcon(Icons.Rounded.Settings, stringResource(R.string.home_settings), onOpenSettings)
                    if (hasSavedGame) {
                        RoundIcon(Icons.Rounded.Leaderboard, stringResource(R.string.home_rankings), onOpenRankings)
                    }
                }
            }
            Column(
                Modifier
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 16.dp)
            ) {
                Text(
                    stringResource(R.string.home_title),
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    if (hasSavedGame) {
                        stringResource(R.string.home_saved_summary, playerCount, slices.size, roundCount)
                    } else {
                        stringResource(R.string.app_tagline)
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp, bottom = 24.dp)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BigButton(
                        stringResource(R.string.home_new_game), onNewGame,
                        Modifier.weight(1f).testTag("new_game_button"), quiet = hasSavedGame, minHeight = 68.dp
                    )
                    if (hasSavedGame) {
                        BigButton(
                            stringResource(R.string.home_continue_game), onContinueGame,
                            Modifier.weight(1.5f).testTag("continue_game_button"), minHeight = 68.dp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RoundIcon(icon: ImageVector, label: String, onClick: () -> Unit) {
    Surface(onClick, Modifier.size(52.dp), shape = CircleShape, color = MaterialTheme.colorScheme.surface) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, label) }
    }
}
