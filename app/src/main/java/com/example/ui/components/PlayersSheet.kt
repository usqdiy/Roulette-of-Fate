package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.AppSettings
import com.example.domain.model.ItemType
import com.example.domain.model.Player

/** 참가자 현황. 오른쪽 스위치로 잠시 쉬게 하고, 코인으로 아이템을 미리 산다. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayersSheet(
    players: List<Player>,
    settings: AppSettings,
    onBuyItem: (Long, ItemType) -> Unit,
    onSetResting: (Long, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val canRest = players.count { !it.resting } > 2
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(Modifier.padding(start = 24.dp, end = 24.dp, bottom = 14.dp)) {
            Text(stringResource(R.string.shop_title), style = MaterialTheme.typography.headlineLarge)
            Hint(stringResource(if (canRest) R.string.shop_subtitle else R.string.shop_subtitle_no_rest))
        }
        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            itemsIndexed(players, key = { _, p -> p.id }) { index, player ->
                GroupItem(index, players.size) {
                    val restLabel = stringResource(R.string.rest_switch, player.name)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PlayerBadge(player)
                        Spacer(Modifier.width(14.dp))
                        TitleAndMeta(
                            if (player.resting) stringResource(R.string.rest_name, player.name) else player.name,
                            stringResource(R.string.shop_wallet, player.score, player.coins),
                            Modifier.weight(1f)
                        )
                        Switch(
                            checked = !player.resting,
                            onCheckedChange = { onSetResting(player.id, !it) },
                            enabled = player.resting || canRest,
                            modifier = Modifier
                                .semantics { contentDescription = restLabel }
                                .testTag("rest_${player.seatIndex}")
                        )
                    }
                    Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        BuyButton(R.string.result_item_pass, ItemType.PASS, player, settings, onBuyItem, Modifier.weight(1f))
                        BuyButton(R.string.result_item_target, ItemType.TARGET, player, settings, onBuyItem, Modifier.weight(1f))
                        BuyButton(R.string.result_item_double, ItemType.DOUBLE, player, settings, onBuyItem, Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun BuyButton(
    title: Int,
    type: ItemType,
    player: Player,
    settings: AppSettings,
    onBuy: (Long, ItemType) -> Unit,
    modifier: Modifier
) {
    val price = settings.priceOf(type)
    val affordable = player.coins >= price
    Surface(
        onClick = { onBuy(player.id, type) },
        enabled = affordable,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier.graphicsLayer { alpha = if (affordable) 1f else 0.5f }
    ) {
        Column(
            Modifier
                .heightIn(min = 52.dp)
                .padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                if (player.ownedCount(type) > 0) "${stringResource(title)} ${player.ownedCount(type)}" else stringResource(title),
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center
            )
            Text(
                stringResource(R.string.shop_coins_format, price),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
