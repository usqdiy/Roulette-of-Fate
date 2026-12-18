package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.ActiveRound
import com.example.domain.model.AppSettings
import com.example.domain.model.ItemType
import com.example.domain.model.Player
import com.example.domain.model.SliceType
import com.example.ui.theme.SliceColorTheme
import kotlin.math.hypot

class ResultActions(
    val onPass: () -> Unit,
    val onTarget: () -> Unit,
    val onDouble: () -> Unit,
    val onVictim: (Long) -> Unit,
    val onRefuse: (Set<Long>) -> Unit,
    val onRespin: () -> Unit,
    val onConfirm: () -> Unit
)

/**
 * 라운드 결과. 멈춘 칸의 색이 룰렛 가운데에서 퍼져 나와 화면을 채운다.
 * 저장된 [round]만으로 그리므로 앱을 껐다 켜도 같은 화면으로 돌아온다.
 */
@Composable
fun ResultScreen(
    round: ActiveRound,
    players: List<Player>,
    settings: AppSettings,
    reduceMotion: Boolean,
    actions: ResultActions
) {
    val spread = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(Unit) { spread.animateTo(1f, tween(520, easing = FastOutSlowInEasing)) }

    SliceColorTheme(Color(round.slice.colorHex)) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val progress = spread.value
                    clip = progress < 1f
                    shape = GenericShape { size, _ ->
                        val r = hypot(size.width, size.height) * 0.62f * progress
                        addOval(Rect(size.width / 2 - r, size.height / 2 - r, size.width / 2 + r, size.height / 2 + r))
                    }
                }
                .background(MaterialTheme.colorScheme.background)
                // 뒤에 있는 게임 화면이 눌리지 않게 한다.
                .pointerInput(Unit) {}
                .testTag("result_screen"),
            contentAlignment = Alignment.TopCenter
        ) {
            AnimatedContent(round.penalty != null, label = "penalty") { refused ->
                if (refused) PenaltyContent(round, players, reduceMotion, actions.onConfirm)
                else ResultContent(round, players, settings, actions)
            }
        }
    }
}

@Composable
private fun ResultContent(round: ActiveRound, players: List<Player>, settings: AppSettings, actions: ResultActions) {
    val type = round.slice.type
    val winners = players.filter { it.id in round.winnerIds }
    val single = winners.firstOrNull().takeIf { type.hasSingleWinner }
    val others = players.filter { !it.resting && it.id !in round.winnerIds }
    val needsVictim = type == SliceType.STEAL && single != null && others.isNotEmpty() && round.victimId == null
    var askRefuse by remember { mutableStateOf(false) }

    Column(
        Modifier
            .widthIn(max = 640.dp)
            .fillMaxSize()
            .safeDrawingPadding()
    ) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(top = 28.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Winners(type, winners)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // "한 번 더!"처럼 큰 제목과 칸 이름이 같으면 한 번만 쓴다.
                val headline = when (type) {
                    SliceType.ALL -> stringResource(R.string.result_everyone)
                    SliceType.BLANK -> stringResource(R.string.result_blank)
                    SliceType.RESPIN -> stringResource(R.string.result_respin_title)
                    else -> null
                }
                if (headline?.trimEnd('!') != round.slice.label.trim()) {
                    Text(round.slice.label, style = MaterialTheme.typography.headlineLarge)
                }
                DetailText(round.slice.detail)
            }
            if (type.usesScore && winners.isNotEmpty()) Amounts(round)
            if (type == SliceType.STEAL && single != null) VictimPicker(others, round.victimId, actions.onVictim)
            if (single != null) Items(single, settings, round.doubled, others.isNotEmpty(), actions)
        }

        Row(
            Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (type == SliceType.RESPIN) {
                BigButton(
                    stringResource(R.string.result_respin), actions.onRespin,
                    Modifier.weight(1f), icon = Icons.Rounded.Replay, minHeight = 68.dp
                )
            } else {
                if (winners.isNotEmpty()) {
                    BigButton(
                        stringResource(R.string.result_refuse), { askRefuse = true },
                        Modifier.weight(1f).testTag("result_refuse_button"), quiet = true, minHeight = 68.dp
                    )
                }
                BigButton(
                    stringResource(R.string.result_confirm_round), actions.onConfirm,
                    Modifier.weight(1.6f).testTag("result_confirm_button"), enabled = !needsVictim, minHeight = 68.dp
                )
            }
        }
    }

    if (askRefuse) {
        RefuseDialog(winners, onRefuse = actions.onRefuse, onDismiss = { askRefuse = false })
    }
}

@Composable
private fun Winners(type: SliceType, winners: List<Player>) {
    val caption = when {
        type == SliceType.BLANK -> stringResource(R.string.result_blank_desc)
        type == SliceType.RESPIN -> stringResource(R.string.result_respin_desc)
        winners.isEmpty() -> stringResource(R.string.result_no_winner_desc)
        else -> null
    }
    val names = when {
        type == SliceType.ALL && winners.isNotEmpty() -> listOf(stringResource(R.string.result_everyone))
        type == SliceType.BLANK -> listOf(stringResource(R.string.result_blank))
        type == SliceType.RESPIN -> listOf(stringResource(R.string.result_respin_title))
        winners.isEmpty() -> listOf(stringResource(R.string.result_no_winner))
        else -> winners.map { it.name }
    }
    Column {
        if (type.drawsPeople && winners.isNotEmpty()) {
            Row(Modifier.padding(bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                winners.forEach { NumberBadge(it.seatIndex + 1, Color.White, size = 64.dp, shape = WavyShape) }
            }
        }
        names.forEach {
            Text(
                it,
                style = MaterialTheme.typography.displayLarge,
                modifier = Modifier
                    .semantics { heading() }
                    .testTag("result_headline")
            )
        }
        if (caption != null) Hint(caption, Modifier.padding(top = 6.dp))
    }
}

/** 설명은 아무리 길어도 모두 보여 준다. 길게 눌러 복사할 수 있다. */
@Composable
private fun DetailText(detail: String) {
    if (detail.isBlank()) return
    SelectionContainer {
        Text(
            detail,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.testTag("result_detail")
        )
    }
}

@Composable
private fun Amounts(round: ActiveRound) {
    val steal = round.slice.type == SliceType.STEAL
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Amount(
                stringResource(if (steal) R.string.result_steal_label else R.string.result_score_label),
                if (steal) "${round.finalScore}" else "%+d".format(round.finalScore),
                Modifier.weight(1f)
            )
            Amount(stringResource(R.string.result_coin_label), "+${round.finalCoins}", Modifier.weight(1f))
        }
        val note = when {
            round.doubled -> stringResource(R.string.result_double_badge)
            round.winnerIds.size > 1 -> stringResource(R.string.result_each_hint)
            else -> null
        }
        if (note != null) Hint(note)
    }
}

@Composable
private fun Amount(label: String, value: String, modifier: Modifier) {
    Surface(modifier, RoundedCornerShape(26.dp), MaterialTheme.colorScheme.surface) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.displaySmall)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VictimPicker(others: List<Player>, selected: Long?, onSelect: (Long) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            stringResource(if (others.isEmpty()) R.string.result_no_other_player else R.string.result_victim_title),
            style = MaterialTheme.typography.titleMedium
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            others.forEach { PersonChip(it, it.id == selected) { onSelect(it.id) } }
        }
    }
}

@Composable
private fun PersonChip(player: Player, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(player.name, style = MaterialTheme.typography.labelLarge) },
        modifier = Modifier.heightIn(min = 48.dp)
    )
}

@Composable
private fun Items(
    winner: Player,
    settings: AppSettings,
    doubled: Boolean,
    hasOthers: Boolean,
    actions: ResultActions
) {
    @Composable
    fun item(type: ItemType, icon: ImageVector, title: Int, usable: Boolean, used: Boolean, onClick: () -> Unit) {
        val owned = winner.ownedCount(type)
        val price = settings.priceOf(type)
        ItemButton(
            icon = icon,
            title = stringResource(title),
            status = when {
                used -> stringResource(R.string.result_item_double_done)
                owned > 0 -> stringResource(R.string.result_item_owned, owned)
                winner.coins >= price -> stringResource(R.string.result_item_buy, price)
                else -> stringResource(R.string.result_item_not_enough)
            },
            enabled = usable && !used && (owned > 0 || winner.coins >= price),
            onClick = onClick
        )
    }
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            stringResource(R.string.result_items_title, winner.coins),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        item(ItemType.PASS, Icons.Rounded.Replay, R.string.result_item_pass, true, false, actions.onPass)
        item(ItemType.TARGET, Icons.Rounded.PersonSearch, R.string.result_item_target, hasOthers, false, actions.onTarget)
        item(ItemType.DOUBLE, Icons.Rounded.Bolt, R.string.result_item_double, true, doubled, actions.onDouble)
    }
}

@Composable
private fun ItemButton(icon: ImageVector, title: String, status: String, enabled: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (enabled) 0.5f else 0.2f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier
                .heightIn(min = 52.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .graphicsLayer { alpha = if (enabled) 1f else 0.6f },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Text(status, style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** 당첨자가 여럿이면 거부할 사람을 고르고, 한 명이면 한 번 더 확인만 받는다. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RefuseDialog(winners: List<Player>, onRefuse: (Set<Long>) -> Unit, onDismiss: () -> Unit) {
    var chosen by remember { mutableStateOf(if (winners.size == 1) setOf(winners.first().id) else emptySet()) }
    AppDialog(
        title = stringResource(R.string.refuse_title),
        confirmLabel = stringResource(R.string.refuse_confirm),
        onConfirm = {
            onDismiss()
            onRefuse(chosen)
        },
        onDismiss = onDismiss,
        confirmEnabled = chosen.isNotEmpty()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.refuse_body), style = MaterialTheme.typography.bodyLarge)
            if (winners.size > 1) {
                Text(stringResource(R.string.refuse_who), style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    winners.forEach { player ->
                        val selected = player.id in chosen
                        PersonChip(player, selected) { chosen = if (selected) chosen - player.id else chosen + player.id }
                    }
                }
            }
        }
    }
}

@Composable
private fun PenaltyContent(round: ActiveRound, players: List<Player>, reduceMotion: Boolean, onConfirm: () -> Unit) {
    val penalty = round.penalty ?: return
    val refused = players.filter { it.id in round.refusedIds }
    val paid = players.filter { it.id in round.paidWinnerIds }
    val pop = remember { Animatable(if (reduceMotion) 1f else 0.7f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, spring(0.45f, 320f)) }

    Column(
        Modifier
            .widthIn(max = 640.dp)
            .fillMaxSize()
            .safeDrawingPadding()
    ) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(top = 28.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Text(
                stringResource(R.string.penalty_for, refused.joinToString(", ") { it.name }),
                style = MaterialTheme.typography.headlineMedium
            )
            Surface(
                Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = pop.value
                        scaleY = pop.value
                    },
                RoundedCornerShape(36.dp),
                MaterialTheme.colorScheme.primary
            ) {
                Column(Modifier.padding(horizontal = 24.dp, vertical = 30.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        penalty.name,
                        style = MaterialTheme.typography.displayMedium,
                        modifier = Modifier.testTag("penalty_headline")
                    )
                    if (penalty.detail.isNotBlank()) Text(penalty.detail, style = MaterialTheme.typography.bodyLarge)
                }
            }
            Text(stringResource(R.string.penalty_no_reward), style = MaterialTheme.typography.bodyLarge)
            if (paid.isNotEmpty() && round.slice.type.usesScore) {
                Text(
                    stringResource(
                        R.string.penalty_others_paid, paid.joinToString(", ") { it.name }, round.finalScore, round.finalCoins
                    ),
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }
        BigButton(
            stringResource(R.string.penalty_done), onConfirm,
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .testTag("penalty_done_button"),
            minHeight = 68.dp
        )
    }
}

@Composable
fun TargetPickerDialog(players: List<Player>, currentWinnerId: Long, onSelect: (Long) -> Unit, onDismiss: () -> Unit) {
    val candidates = players.filter { it.id != currentWinnerId && !it.resting }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background,
        title = { Text(stringResource(R.string.result_target_picker_title), style = MaterialTheme.typography.headlineMedium) },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                items(candidates, key = { it.id }) { player ->
                    GroupItem(candidates.indexOf(player), candidates.size, onClick = { onSelect(player.id) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            PlayerBadge(player)
                            Spacer(Modifier.width(14.dp))
                            Text(player.name, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel), textAlign = TextAlign.Center) }
        }
    )
}
