package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.GameRules
import com.example.domain.model.Player
import com.example.domain.model.RoundRecord
import com.example.domain.model.SliceType
import com.example.ui.components.AppScreen
import com.example.ui.components.BigButton
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.GroupItem
import com.example.ui.components.Hint
import com.example.ui.components.PlayerBadge
import com.example.ui.components.TitleAndMeta

@Composable
fun RankingScreen(
    players: List<Player>,
    roundRecords: List<RoundRecord>,
    onBack: () -> Unit,
    onOpenAward: () -> Unit,
    onResetGame: () -> Unit
) {
    var showHistory by remember { mutableStateOf(false) }
    var askReset by remember { mutableStateOf(false) }
    val ranked = remember(players) { GameRules.ranked(players) }

    AppScreen(
        title = stringResource(R.string.ranking_title),
        onBack = onBack,
        bottomBar = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BigButton(
                    stringResource(R.string.ranking_reset_game), { askReset = true },
                    Modifier.weight(1f).testTag("ranking_reset_game_button"), quiet = true
                )
                BigButton(
                    stringResource(R.string.award_open), onOpenAward,
                    Modifier.weight(1f).testTag("ranking_award_button")
                )
            }
        }
    ) {
        Surface(
            Modifier.padding(start = 20.dp, end = 20.dp, bottom = 14.dp),
            CircleShape,
            MaterialTheme.colorScheme.surfaceVariant
        ) {
            Row(Modifier.padding(4.dp)) {
                Segment(stringResource(R.string.ranking_tab_scores), !showHistory, Modifier.weight(1f)) { showHistory = false }
                Segment(stringResource(R.string.ranking_tab_history), showHistory, Modifier.weight(1f)) { showHistory = true }
            }
        }
        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (!showHistory) {
                itemsIndexed(ranked, key = { _, entry -> entry.second.id }) { index, (rank, player) ->
                    GroupItem(index, ranked.size) { RankRow(rank, player) }
                }
            } else if (roundRecords.isEmpty()) {
                item { Hint(stringResource(R.string.ranking_empty_history), Modifier.padding(4.dp)) }
            } else {
                itemsIndexed(roundRecords, key = { _, r -> r.id }) { index, record ->
                    GroupItem(index, roundRecords.size) { RecordRow(record) }
                }
            }
        }
    }

    if (askReset) {
        ConfirmDialog(
            title = stringResource(R.string.ranking_reset_confirm_title),
            body = stringResource(R.string.ranking_reset_confirm_body),
            confirmLabel = stringResource(R.string.action_reset),
            onConfirm = onResetGame,
            onDismiss = { askReset = false },
            danger = true
        )
    }
}

@Composable
private fun Segment(text: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = if (selected) colors.primary else colors.surfaceVariant,
        modifier = modifier
            .clip(CircleShape)
            .selectable(selected, role = Role.Tab, onClick = onClick)
    ) {
        Box(Modifier.heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
            Text(text, style = MaterialTheme.typography.titleSmall)
        }
    }
}

@Composable
private fun RankRow(rank: Int, player: Player) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("$rank", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.widthIn(min = 36.dp))
        PlayerBadge(player)
        Spacer(Modifier.width(14.dp))
        val owned = player.passCount + player.targetCount + player.doubleCount
        val coins = stringResource(R.string.shop_coins_format, player.coins)
        TitleAndMeta(
            if (player.resting) stringResource(R.string.rest_name, player.name) else player.name,
            if (owned > 0) "$coins, ${stringResource(R.string.ranking_items, owned)}" else coins,
            Modifier.weight(1f)
        )
        Text(stringResource(R.string.shop_score_format, player.score), style = MaterialTheme.typography.headlineMedium)
    }
}

@Composable
private fun RecordRow(record: RoundRecord) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
            Text(
                "${record.roundNumber}",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp)
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            TitleAndMeta(
                when {
                    record.sliceType == SliceType.ALL && record.winnerName != null -> stringResource(R.string.result_everyone)
                    record.victimName != null -> stringResource(R.string.ranking_stole, record.winnerName.orEmpty(), record.victimName)
                    else -> record.winnerName ?: stringResource(R.string.ranking_no_winner)
                },
                record.sliceLabel
            )
            if (record.refusedNames != null) {
                Text(
                    stringResource(R.string.ranking_refused, record.refusedNames, record.penaltyName.orEmpty()),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
        if (record.winnerName != null) {
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text("%+d".format(record.finalScore), style = MaterialTheme.typography.titleMedium)
                Hint(stringResource(R.string.coins_plus, record.finalCoins))
                if (record.doubled) Hint(stringResource(R.string.result_item_double))
            }
        }
    }
}
