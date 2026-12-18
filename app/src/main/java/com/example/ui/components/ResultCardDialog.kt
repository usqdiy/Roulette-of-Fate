package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.domain.model.AppSettings
import com.example.domain.model.ItemType
import com.example.domain.model.Player
import com.example.domain.model.RouletteSlice
import com.example.ui.theme.ArcadeCoral
import com.example.ui.theme.ArcadeGold
import com.example.ui.theme.ArcadeLime
import com.example.ui.theme.ArcadeViolet
import com.example.ui.theme.MidnightOutline
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.MidnightSurfaceHigh
import com.example.ui.theme.NumericFontFamily

@Composable
fun ResultCardDialog(
    winner: Player,
    slice: RouletteSlice,
    doubled: Boolean,
    settings: AppSettings,
    hasOtherPlayers: Boolean,
    onUsePass: () -> Unit,
    onUseTarget: () -> Unit,
    onUseDouble: () -> Unit,
    onConfirm: () -> Unit
) {
    val displayedScore = if (doubled) slice.score * 2 else slice.score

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
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .testTag("result_card_dialog"),
            shape = RoundedCornerShape(30.dp),
            colors = CardDefaults.cardColors(containerColor = MidnightSurfaceHigh),
            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.result_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Winner avatar & name
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(Color(winner.colorHex)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${winner.seatIndex + 1}",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = NumericFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color(0xFF0C1226)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.result_winner_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = winner.name,
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Slice result hero box
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = MidnightSurface
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = 2.dp,
                                color = Color(slice.colorHex).copy(alpha = 0.8f),
                                shape = RoundedCornerShape(22.dp)
                            )
                            .padding(horizontal = 16.dp, vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = slice.label,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center
                        )

                        if (doubled) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = ArcadeViolet
                            ) {
                                Text(
                                    text = stringResource(R.string.result_double_badge),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.Stars,
                                        contentDescription = null,
                                        tint = if (displayedScore >= 0) ArcadeLime else ArcadeCoral,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.result_score_label),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "%+d".format(displayedScore),
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFamily = NumericFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (displayedScore >= 0) ArcadeLime else ArcadeCoral
                                )
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.MonetizationOn,
                                        contentDescription = null,
                                        tint = ArcadeGold,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.result_coin_label),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "+${slice.coins}",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFamily = NumericFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = ArcadeGold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Winner's wallet + item actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.result_items_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(R.string.shop_coins_format, winner.coins),
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = NumericFontFamily),
                        color = ArcadeGold
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ResultItemActionChip(
                        icon = Icons.Rounded.Replay,
                        title = stringResource(R.string.result_item_pass),
                        ownedCount = winner.passCount,
                        price = settings.passPrice,
                        coins = winner.coins,
                        enabled = winner.passCount > 0 || winner.coins >= settings.passPrice,
                        alreadyApplied = false,
                        accentColor = ArcadeCoral,
                        onClick = onUsePass,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("result_item_pass_button")
                    )
                    ResultItemActionChip(
                        icon = Icons.Rounded.PersonSearch,
                        title = stringResource(R.string.result_item_target),
                        ownedCount = winner.targetCount,
                        price = settings.targetPrice,
                        coins = winner.coins,
                        enabled = hasOtherPlayers && (winner.targetCount > 0 || winner.coins >= settings.targetPrice),
                        alreadyApplied = false,
                        accentColor = ArcadeViolet,
                        onClick = onUseTarget,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("result_item_target_button")
                    )
                    ResultItemActionChip(
                        icon = Icons.Rounded.Bolt,
                        title = stringResource(R.string.result_item_double),
                        ownedCount = winner.doubleCount,
                        price = settings.doublePrice,
                        coins = winner.coins,
                        enabled = !doubled && (winner.doubleCount > 0 || winner.coins >= settings.doublePrice),
                        alreadyApplied = doubled,
                        accentColor = ArcadeLime,
                        onClick = onUseDouble,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("result_item_double_button")
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = onConfirm,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .testTag("result_confirm_button"),
                    shape = RoundedCornerShape(26.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.result_confirm_round),
                        style = MaterialTheme.typography.titleLarge,
                        fontSize = 20.sp
                    )
                }
            }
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
            .height(84.dp)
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
                maxLines = 1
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
    val candidates = players.filter { it.id != currentWinnerId }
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
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(player.colorHex)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${player.seatIndex + 1}",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = NumericFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color(0xFF0C1226)
                                )
                            }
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

@Composable
fun NoCandidatesDialog(
    slice: RouletteSlice,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        containerColor = MidnightSurfaceHigh,
        title = {
            Text(
                text = stringResource(R.string.game_no_candidates_title),
                style = MaterialTheme.typography.headlineMedium
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = slice.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = ArcadeLime
                )
                Text(
                    text = stringResource(R.string.game_no_candidates_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.testTag("no_candidates_confirm_button")
            ) {
                Text(stringResource(R.string.action_confirm))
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
    onDismiss: () -> Unit
) {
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
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color(player.colorHex)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${player.seatIndex + 1}",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = NumericFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = Color(0xFF0C1226)
                                    )
                                }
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
                                    color = ArcadeLime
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
                                    label = "PASS(${player.passCount})",
                                    price = settings.passPrice,
                                    enabled = player.coins >= settings.passPrice,
                                    onClick = { onBuyItem(player.id, ItemType.PASS) },
                                    modifier = Modifier.weight(1f)
                                )
                                ShopMiniBuyButton(
                                    label = "지목(${player.targetCount})",
                                    price = settings.targetPrice,
                                    enabled = player.coins >= settings.targetPrice,
                                    onClick = { onBuyItem(player.id, ItemType.TARGET) },
                                    modifier = Modifier.weight(1f)
                                )
                                ShopMiniBuyButton(
                                    label = "더블(${player.doubleCount})",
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
        modifier = modifier.height(48.dp),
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
                text = "${price}C",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = NumericFontFamily),
                color = if (enabled) ArcadeGold else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            )
        }
    }
}
