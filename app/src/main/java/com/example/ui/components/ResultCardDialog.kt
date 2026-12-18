package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.domain.model.ActiveRound
import com.example.domain.model.AppSettings
import com.example.domain.model.ItemType
import com.example.domain.model.Player
import com.example.domain.model.SliceType
import com.example.ui.theme.ArcadeCoral
import com.example.ui.theme.ArcadeGold
import com.example.ui.theme.ArcadeLime
import com.example.ui.theme.ArcadeViolet
import com.example.ui.theme.MidnightOutline
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.MidnightSurfaceHigh
import com.example.ui.theme.NumericFontFamily

/** 칸 종류에 맞는 라운드 결과. 앱이 다시 켜져도 저장된 [round]만으로 그대로 그려진다. */
@Composable
fun ResultCardDialog(
    round: ActiveRound,
    players: List<Player>,
    settings: AppSettings,
    onUsePass: () -> Unit,
    onUseTarget: () -> Unit,
    onUseDouble: () -> Unit,
    onSelectVictim: (Long) -> Unit,
    onRespin: () -> Unit,
    onConfirm: () -> Unit
) {
    val type = round.slice.type
    val winners = players.filter { it.id in round.winnerIds }
    val single = winners.firstOrNull().takeIf { type.hasSingleWinner }
    val others = players.filter { !it.resting && it.id !in round.winnerIds }
    val needsVictim = type == SliceType.STEAL && single != null && others.isNotEmpty() && round.victimId == null

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Card(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .testTag("result_card_dialog"),
            shape = RoundedCornerShape(30.dp),
            colors = CardDefaults.cardColors(containerColor = MidnightSurfaceHigh)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                WinnerHeader(type, winners)
                SliceSummary(round)

                if (type == SliceType.STEAL && single != null) {
                    VictimPicker(others, round, onSelectVictim)
                }

                if (single != null) {
                    ItemActions(
                        winner = single,
                        settings = settings,
                        doubled = round.doubled,
                        hasOthers = others.isNotEmpty(),
                        onUsePass = onUsePass,
                        onUseTarget = onUseTarget,
                        onUseDouble = onUseDouble
                    )
                }

                val respin = type == SliceType.RESPIN
                Button(
                    onClick = if (respin) onRespin else onConfirm,
                    enabled = !needsVictim,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 58.dp)
                        .testTag("result_confirm_button"),
                    shape = RoundedCornerShape(26.dp)
                ) {
                    Icon(
                        if (respin) Icons.Rounded.Replay else Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(if (respin) R.string.result_respin else R.string.result_confirm_round),
                        style = MaterialTheme.typography.titleLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun WinnerHeader(type: SliceType, winners: List<Player>) {
    val headline = when {
        type == SliceType.ALL -> stringResource(R.string.result_everyone)
        type == SliceType.BLANK -> stringResource(R.string.result_blank)
        type == SliceType.RESPIN -> stringResource(R.string.result_respin_title)
        winners.isEmpty() -> stringResource(R.string.result_no_winner)
        else -> winners.joinToString(" · ") { it.name }
    }
    val caption = when {
        type == SliceType.BLANK -> stringResource(R.string.result_blank_desc)
        type == SliceType.RESPIN -> stringResource(R.string.result_respin_desc)
        winners.isEmpty() -> stringResource(R.string.result_no_winner_desc)
        else -> stringResource(R.string.result_winner_label)
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (winners.size in 1..2 && type != SliceType.ALL) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                winners.forEach { PlayerBadge(it, size = 50.dp) }
            }
        }
        Text(
            caption,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Text(
            headline,
            style = MaterialTheme.typography.displayMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("result_headline")
        )
    }
}

@Composable
private fun SliceSummary(round: ActiveRound) {
    val type = round.slice.type
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MidnightSurface,
        border = BorderStroke(2.dp, Color(round.slice.colorHex).copy(alpha = 0.8f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                round.slice.label,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            if (round.doubled) {
                Surface(shape = RoundedCornerShape(50), color = ArcadeViolet) {
                    Text(
                        stringResource(R.string.result_double_badge),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }
            if (type.usesScore && round.winnerIds.isNotEmpty()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    val score = round.finalScore
                    SummaryNumber(
                        Icons.Rounded.Stars,
                        stringResource(if (type == SliceType.STEAL) R.string.result_steal_label else R.string.result_score_label),
                        if (type == SliceType.STEAL) "$score" else "%+d".format(score),
                        if (score >= 0) ArcadeLime else ArcadeCoral
                    )
                    SummaryNumber(
                        Icons.Rounded.MonetizationOn,
                        stringResource(R.string.result_coin_label),
                        "+${round.finalCoins}",
                        ArcadeGold
                    )
                }
                if (round.winnerIds.size > 1) {
                    Text(
                        stringResource(R.string.result_each_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryNumber(icon: ImageVector, label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(
            value,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontFamily = NumericFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = color
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VictimPicker(others: List<Player>, round: ActiveRound, onSelect: (Long) -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(if (others.isEmpty()) R.string.result_no_other_player else R.string.result_victim_title),
            style = MaterialTheme.typography.titleSmall,
            color = ArcadeCoral
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            others.forEach { player ->
                FilterChip(
                    selected = player.id == round.victimId,
                    onClick = { onSelect(player.id) },
                    label = { Text(player.name) },
                    leadingIcon = { PlayerBadge(player, size = 22.dp) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("victim_${player.seatIndex}")
                )
            }
        }
    }
}

@Composable
private fun ItemActions(
    winner: Player,
    settings: AppSettings,
    doubled: Boolean,
    hasOthers: Boolean,
    onUsePass: () -> Unit,
    onUseTarget: () -> Unit,
    onUseDouble: () -> Unit
) {
    fun usable(type: ItemType) = winner.ownedCount(type) > 0 || winner.coins >= settings.priceOf(type)

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                stringResource(R.string.result_items_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                stringResource(R.string.shop_coins_format, winner.coins),
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = NumericFontFamily),
                color = ArcadeGold
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ResultItemActionChip(
                icon = Icons.Rounded.Replay,
                title = stringResource(R.string.result_item_pass),
                ownedCount = winner.passCount,
                price = settings.passPrice,
                coins = winner.coins,
                enabled = usable(ItemType.PASS),
                alreadyApplied = false,
                accentColor = ArcadeCoral,
                onClick = onUsePass,
                modifier = Modifier.weight(1f).testTag("result_item_pass_button")
            )
            ResultItemActionChip(
                icon = Icons.Rounded.PersonSearch,
                title = stringResource(R.string.result_item_target),
                ownedCount = winner.targetCount,
                price = settings.targetPrice,
                coins = winner.coins,
                enabled = hasOthers && usable(ItemType.TARGET),
                alreadyApplied = false,
                accentColor = ArcadeViolet,
                onClick = onUseTarget,
                modifier = Modifier.weight(1f).testTag("result_item_target_button")
            )
            ResultItemActionChip(
                icon = Icons.Rounded.Bolt,
                title = stringResource(R.string.result_item_double),
                ownedCount = winner.doubleCount,
                price = settings.doublePrice,
                coins = winner.coins,
                enabled = !doubled && usable(ItemType.DOUBLE),
                alreadyApplied = doubled,
                accentColor = ArcadeLime,
                onClick = onUseDouble,
                modifier = Modifier.weight(1f).testTag("result_item_double_button")
            )
        }
    }
}

@Composable
private fun ResultItemActionChip(
    icon: ImageVector,
    title: String,
    ownedCount: Int,
    price: Int,
    coins: Int,
    enabled: Boolean,
    alreadyApplied: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val statusText = when {
        alreadyApplied -> stringResource(R.string.result_item_double_done)
        ownedCount > 0 -> stringResource(R.string.result_item_owned, ownedCount)
        coins >= price -> stringResource(R.string.result_item_buy, price)
        else -> stringResource(R.string.result_item_not_enough)
    }

    Surface(
        modifier = modifier
            .heightIn(min = 88.dp)
            .clip(RoundedCornerShape(18.dp))
            .border(
                width = 1.dp,
                color = if (enabled) accentColor.copy(alpha = 0.6f) else MidnightOutline.copy(alpha = 0.4f),
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = if (enabled) MidnightSurface else MidnightSurface.copy(alpha = 0.45f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (enabled || alreadyApplied) accentColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled || alreadyApplied) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                maxLines = 2,
                textAlign = TextAlign.Center
            )
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = NumericFontFamily),
                color = if (enabled) accentColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                maxLines = 1
            )
        }
    }
}

@Composable
fun TargetPickerDialog(
    players: List<Player>,
    currentWinnerId: Long,
    onSelect: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val candidates = players.filter { it.id != currentWinnerId && !it.resting }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightSurfaceHigh,
        title = {
            Text(
                text = stringResource(R.string.result_target_picker_title),
                style = MaterialTheme.typography.headlineMedium
            )
        },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(candidates, key = { it.id }) { player ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelect(player.id) },
                        color = MidnightSurface,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PlayerBadge(player)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = player.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayersShopBottomSheet(
    players: List<Player>,
    settings: AppSettings,
    onBuyItem: (Long, ItemType) -> Unit,
    onSetResting: (Long, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val canRest = players.count { !it.resting } > 2
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MidnightSurfaceHigh
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.ShoppingBag,
                    contentDescription = null,
                    tint = ArcadeLime
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.shop_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.shop_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(players, key = { it.id }) { player ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MidnightSurface
                    ) {
                        Column(modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp, top = 8.dp)) {
                            SwitchRow(
                                title = stringResource(if (player.resting) R.string.rest_on else R.string.rest_off),
                                description = if (player.resting || canRest) null else stringResource(R.string.notice_need_two_players),
                                enabled = player.resting || canRest,
                                checked = !player.resting,
                                onChange = { playing -> onSetResting(player.id, !playing) },
                                modifier = Modifier.testTag("rest_${player.seatIndex}")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PlayerBadge(player)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = player.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = stringResource(R.string.shop_score_format, player.score),
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = NumericFontFamily),
                                    color = if (player.score >= 0) ArcadeLime else ArcadeCoral
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = stringResource(R.string.shop_coins_format, player.coins),
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = NumericFontFamily),
                                    color = ArcadeGold
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ShopMiniBuyButton(
                                    label = stringResource(R.string.shop_pass, player.passCount),
                                    price = settings.passPrice,
                                    enabled = player.coins >= settings.passPrice,
                                    onClick = { onBuyItem(player.id, ItemType.PASS) },
                                    modifier = Modifier.weight(1f)
                                )
                                ShopMiniBuyButton(
                                    label = stringResource(R.string.shop_target, player.targetCount),
                                    price = settings.targetPrice,
                                    enabled = player.coins >= settings.targetPrice,
                                    onClick = { onBuyItem(player.id, ItemType.TARGET) },
                                    modifier = Modifier.weight(1f)
                                )
                                ShopMiniBuyButton(
                                    label = stringResource(R.string.shop_double, player.doubleCount),
                                    price = settings.doublePrice,
                                    enabled = player.coins >= settings.doublePrice,
                                    onClick = { onBuyItem(player.id, ItemType.DOUBLE) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShopMiniBuyButton(
    label: String,
    price: Int,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FilledTonalButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 52.dp),
        shape = RoundedCornerShape(14.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 2.dp),
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = MidnightSurfaceHigh,
            contentColor = MaterialTheme.colorScheme.onBackground
        )
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1
            )
            Text(
                text = stringResource(R.string.shop_coins_format, price),
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = NumericFontFamily),
                color = if (enabled) ArcadeGold else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            )
        }
    }
}
