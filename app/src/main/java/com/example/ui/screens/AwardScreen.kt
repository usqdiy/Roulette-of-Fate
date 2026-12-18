package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.GameRules
import com.example.domain.model.AppSettings
import com.example.domain.model.Player
import com.example.ui.components.ConfettiBurstOverlay
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.MidnightArcadeBackground
import com.example.ui.components.PlayerBadge
import com.example.ui.theme.ArcadeCoral
import com.example.ui.theme.ArcadeGold
import com.example.ui.theme.ArcadeLime
import com.example.ui.theme.MidnightOutlineSubtle
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.MidnightSurfaceHigh
import com.example.ui.theme.NumericFontFamily
import kotlinx.coroutines.delay

/** 시상식. 낮은 순위부터 차례로 공개하고 1등이 나오면 색종이가 터진다. */
@Composable
fun AwardScreen(
    players: List<Player>,
    settings: AppSettings,
    roundCount: Int,
    reduceMotion: Boolean,
    onContinue: () -> Unit,
    onRestart: () -> Unit,
    onHome: () -> Unit
) {
    val ranked = remember(players) { GameRules.ranked(players) }
    val lastPlace = ranked.lastOrNull()?.takeIf {
        settings.awardShowLast && it.first > 3
    }
    val shown = remember(ranked, settings.awardCount, lastPlace) {
        val top = if (settings.awardCount == 0) ranked else ranked.take(settings.awardCount)
        if (lastPlace != null && lastPlace !in top) top + lastPlace else top
    }
    // 이미 본 시상식은 화면을 다시 열어도 처음부터 공개하지 않는다.
    var revealed by rememberSaveable { mutableIntStateOf(0) }
    var confetti by remember { mutableIntStateOf(0) }
    var askRestart by remember { mutableStateOf(false) }

    LaunchedEffect(shown.size) {
        if (shown.isEmpty() || revealed >= shown.size) return@LaunchedEffect
        if (reduceMotion) {
            revealed = shown.size
            return@LaunchedEffect
        }
        val step = (3200L / shown.size).coerceIn(160L, 700L)
        delay(350)
        while (revealed < shown.size) {
            revealed++
            delay(if (revealed == shown.size - 1) step + 500 else step)
        }
        confetti++
    }

    MidnightArcadeBackground {
        Box(Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(top = 28.dp, bottom = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        settings.awardTitle.ifBlank { stringResource(R.string.award_default_title) },
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("award_title")
                    )
                    Text(
                        stringResource(R.string.award_summary, roundCount, players.size),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                    shown.forEachIndexed { index, entry ->
                        val (rank, player) = entry
                        val award = when {
                            rank == 1 -> settings.awardFirst
                            rank == 2 -> settings.awardSecond
                            rank == 3 -> settings.awardThird
                            entry == lastPlace -> settings.awardLast
                            else -> ""
                        }
                        AwardRow(rank, player, award, settings.awardShowCoins, visible = index >= shown.size - revealed)
                    }
                }

                Column(
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .padding(bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Button(
                        onClick = { askRestart = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 58.dp)
                            .testTag("award_restart_button"),
                        shape = RoundedCornerShape(26.dp)
                    ) { Text(stringResource(R.string.award_restart), style = MaterialTheme.typography.titleLarge) }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = onHome, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text(stringResource(R.string.award_home), style = MaterialTheme.typography.labelLarge)
                        }
                        FilledTonalButton(
                            onClick = onContinue,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("award_continue_button")
                        ) { Text(stringResource(R.string.award_continue), style = MaterialTheme.typography.labelLarge) }
                    }
                }
            }
            ConfettiBurstOverlay(triggerToken = confetti, reduceMotion = reduceMotion)
        }
    }

    if (askRestart) {
        ConfirmDialog(
            title = stringResource(R.string.award_restart_title),
            body = stringResource(R.string.award_restart_body),
            confirmLabel = stringResource(R.string.award_restart),
            onConfirm = onRestart,
            onDismiss = { askRestart = false }
        )
    }
}

@Composable
private fun AwardRow(rank: Int, player: Player, award: String, showCoins: Boolean, visible: Boolean) {
    val appear by animateFloatAsState(
        if (visible) 1f else 0f,
        spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow),
        label = "award"
    )
    val champion = rank == 1
    val accent = when (rank) {
        1 -> ArcadeGold
        2 -> Color(0xFFD0D8F0)
        3 -> Color(0xFFE09F6D)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = appear.coerceIn(0f, 1f)
                scaleX = 0.85f + 0.15f * appear
                scaleY = 0.85f + 0.15f * appear
            },
        shape = RoundedCornerShape(if (champion) 28.dp else 20.dp),
        color = if (champion) MidnightSurfaceHigh else MidnightSurface,
        border = BorderStroke(if (champion) 2.dp else 1.dp, if (rank <= 3) accent else MidnightOutlineSubtle)
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = if (champion) 22.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "$rank",
                style = if (champion) MaterialTheme.typography.displayLarge else MaterialTheme.typography.headlineMedium,
                color = accent,
                modifier = Modifier.widthIn(min = 38.dp)
            )
            PlayerBadge(player, size = if (champion) 48.dp else 34.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                if (award.isNotBlank()) {
                    Text(award, style = MaterialTheme.typography.labelLarge, color = accent)
                }
                Text(
                    player.name,
                    style = if (champion) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    stringResource(R.string.shop_score_format, player.score),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = NumericFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (player.score >= 0) ArcadeLime else ArcadeCoral
                )
                if (showCoins) {
                    Text(
                        stringResource(R.string.shop_coins_format, player.coins),
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = NumericFontFamily),
                        color = ArcadeGold
                    )
                }
            }
        }
    }
}
