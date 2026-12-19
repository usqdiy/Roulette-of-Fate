package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.BulkLines
import com.example.domain.SpinEngine
import com.example.domain.model.MAX_DETAIL
import com.example.domain.model.RouletteSet
import com.example.domain.model.RouletteSlice
import com.example.domain.model.SliceType
import com.example.ui.components.AppDialog
import com.example.ui.components.AppScreen
import com.example.ui.components.BigButton
import com.example.ui.components.BulkAddDialog
import com.example.ui.components.CheckableBadge
import com.example.ui.components.EditableRow
import com.example.ui.components.Hint
import com.example.ui.components.NumberBadge
import com.example.ui.components.RouletteSetsDialog
import com.example.ui.components.SaveSetDialog
import com.example.ui.components.SelectAllButton
import com.example.ui.components.Selection
import com.example.ui.components.SoftTextField
import com.example.ui.components.TitleAndMeta
import com.example.ui.components.rememberReorderState
import com.example.ui.components.rememberUndoHost
import com.example.ui.viewmodel.MainViewModel
import com.example.util.DefaultData
import kotlin.math.abs

private enum class SlicePopup { BULK, LOAD_SET, SAVE_SET, CHANGE_SELECTED }

@Composable
fun RouletteSetupScreen(
    slices: List<RouletteSlice>,
    isEditOnlyMode: Boolean,
    sets: List<RouletteSet>,
    viewModel: MainViewModel,
    interceptBack: Boolean,
    onBack: () -> Unit,
    onSubmit: () -> Unit
) {
    var editing by remember { mutableStateOf<Int?>(null) }
    var popup by remember { mutableStateOf<SlicePopup?>(null) }
    val playable = MainViewModel.isPlayable(slices)
    val selection = remember { Selection() }
    val undo = rememberUndoHost()
    val list = rememberLazyListState()
    val reorder = rememberReorderState(list, viewModel::moveSliceDraftById)
    val loadedText = stringResource(R.string.sets_loaded)
    val resources = LocalResources.current

    fun delete(ids: Set<Long>) {
        val removed = viewModel.removeSliceDrafts(ids)
        selection.clear()
        if (removed.isNotEmpty()) {
            undo.show(resources.getString(R.string.slices_deleted, removed.size)) { viewModel.restoreSliceDrafts(removed) }
        }
    }

    val hasRoom = slices.size < SpinEngine.MAX_SLICES

    AppScreen(
        title = if (selection.active) stringResource(R.string.selected_count, selection.ids.size)
        else stringResource(R.string.roulette_setup_title),
        subtitle = if (selection.active) null else stringResource(R.string.roulette_setup_subtitle, slices.size),
        onBack = { if (selection.active) selection.clear() else onBack() },
        interceptBack = interceptBack || selection.active,
        snackbar = undo.snackbar,
        trailing = {
            if (selection.active) {
                SelectAllButton(selection, slices.map { it.id })
            } else {
                IconButton(onClick = { popup = SlicePopup.LOAD_SET }) {
                    Icon(Icons.Rounded.Dashboard, stringResource(R.string.sets_load))
                }
                IconButton(onClick = { popup = SlicePopup.SAVE_SET }, enabled = slices.isNotEmpty()) {
                    Icon(Icons.Rounded.BookmarkAdd, stringResource(R.string.sets_save))
                }
            }
        },
        bottomBar = {
            if (selection.active) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BigButton(
                        stringResource(R.string.slice_duplicate),
                        {
                            viewModel.duplicateSliceDrafts(selection.ids)
                            selection.clear()
                        },
                        Modifier.weight(1f), enabled = hasRoom, quiet = true
                    )
                    BigButton(
                        stringResource(R.string.action_edit), { popup = SlicePopup.CHANGE_SELECTED },
                        Modifier.weight(1f), quiet = true
                    )
                    BigButton(
                        stringResource(R.string.action_delete), { delete(selection.ids) },
                        Modifier.weight(1f).testTag("delete_selected_button")
                    )
                }
                return@AppScreen
            }
            if (!playable) {
                Text(
                    stringResource(
                        if (slices.size < SpinEngine.MIN_SLICES) R.string.roulette_too_few_error
                        else R.string.roulette_only_respin_error
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
            BigButton(
                stringResource(if (isEditOnlyMode) R.string.action_save else R.string.action_next),
                onSubmit,
                Modifier.fillMaxWidth().testTag("roulette_save_button"),
                enabled = playable
            )
        }
    ) {
        LazyColumn(
            state = list,
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (!selection.active) item(key = "tools") {
                Row(Modifier.padding(bottom = 9.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BigButton(
                        stringResource(R.string.roulette_add_slice),
                        {
                            viewModel.addSliceDraft(DefaultData.namedSlice(""))
                            editing = slices.size
                        },
                        Modifier.weight(1f), enabled = hasRoom, quiet = true, icon = Icons.Rounded.Add, minHeight = 54.dp
                    )
                    BigButton(
                        stringResource(R.string.bulk_button), { popup = SlicePopup.BULK },
                        Modifier.weight(1f), enabled = hasRoom, quiet = true, icon = Icons.Rounded.PlaylistAdd, minHeight = 54.dp
                    )
                }
            }
            itemsIndexed(slices, key = { _, slice -> slice.id }) { index, slice ->
                EditableRow(
                    slice.id, index, slices.size,
                    onOpen = { editing = index },
                    onDelete = { delete(setOf(slice.id)) },
                    modifier = Modifier.testTag("slice_$index"),
                    selection = selection,
                    reorder = reorder,
                    padding = PaddingValues(start = 18.dp, end = 6.dp, top = 12.dp, bottom = 12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CheckableBadge(index + 1, Color(slice.colorHex), slice.id in selection.ids)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            TitleAndMeta(slice.label.ifEmpty { stringResource(R.string.slice_unnamed) }, sliceMeta(slice))
                            if (slice.detail.isNotBlank()) {
                                Text(
                                    slice.detail.take(200),
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    editing?.takeIf { it in slices.indices }?.let { index ->
        SliceEditorSheet(
            index, slices, viewModel,
            onMove = { editing = it },
            onDelete = {
                editing = null
                delete(setOf(slices[index].id))
            },
            onClose = { editing = null }
        )
    }

    when (popup) {
        SlicePopup.BULK -> BulkAddDialog(
            title = stringResource(R.string.bulk_title),
            description = stringResource(R.string.bulk_slices_desc),
            example = stringResource(R.string.bulk_slices_example),
            parse = BulkLines::parse,
            maxCount = SpinEngine.MAX_SLICES - slices.size,
            onAdd = viewModel::appendSliceNames,
            onDismiss = { popup = null }
        )
        SlicePopup.LOAD_SET -> RouletteSetsDialog(
            sets, viewModel,
            onPick = { set ->
                val before = viewModel.loadSetIntoDraft(set)
                undo.show(loadedText.format(set.name)) { viewModel.replaceSliceDrafts(before) }
            },
            onDismiss = { popup = null }
        )
        SlicePopup.SAVE_SET -> SaveSetDialog(
            sets.filterNot { it.builtIn }.map { it.name }.toSet(), onSave = viewModel::saveDraftAsSet, onDismiss = { popup = null }
        )
        SlicePopup.CHANGE_SELECTED -> ChangeSelectedDialog(
            count = selection.ids.size,
            onApply = { type, score, coins ->
                viewModel.changeSliceDrafts(selection.ids, type, score, coins)
                selection.clear()
            },
            onDismiss = { popup = null }
        )
        null -> Unit
    }
}

@Composable
private fun sliceMeta(slice: RouletteSlice): String {
    val amounts = when {
        !slice.type.usesScore -> null
        slice.type == SliceType.STEAL -> stringResource(R.string.roulette_slice_meta_steal, abs(slice.score), slice.coins)
        else -> stringResource(R.string.roulette_slice_meta, slice.score, slice.coins)
    }
    val special = if (slice.type == SliceType.NORMAL || slice.type == SliceType.STEAL) null else stringResource(slice.type.titleRes())
    return listOfNotNull(special, amounts).joinToString(", ")
}

private fun SliceType.titleRes(): Int = when (this) {
    SliceType.NORMAL -> R.string.type_normal
    SliceType.ALL -> R.string.type_all
    SliceType.TWO -> R.string.type_two
    SliceType.STEAL -> R.string.type_steal
    SliceType.BLANK -> R.string.type_blank
    SliceType.RESPIN -> R.string.type_respin
}

private fun SliceType.descriptionRes(): Int = when (this) {
    SliceType.NORMAL -> R.string.type_normal_desc
    SliceType.ALL -> R.string.type_all_desc
    SliceType.TWO -> R.string.type_two_desc
    SliceType.STEAL -> R.string.type_steal_desc
    SliceType.BLANK -> R.string.type_blank_desc
    SliceType.RESPIN -> R.string.type_respin_desc
}

/** 칸 하나의 모든 설정. 고치는 즉시 목록에 반영되고, "다음 칸"으로 이어서 조정할 수 있다. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SliceEditorSheet(
    index: Int,
    slices: List<RouletteSlice>,
    viewModel: MainViewModel,
    onMove: (Int) -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit
) {
    // 한글 조합이 끊기지 않도록 입력 중인 값은 이 화면이 직접 들고 있는다.
    var slice by remember(index) { mutableStateOf(viewModel.sliceDrafts.value[index]) }
    fun change(updated: RouletteSlice) {
        slice = updated
        viewModel.updateSliceDraft(index, updated)
    }
    // 이름을 비운 채 닫으면 그 칸은 남기지 않는다.
    fun close() {
        if (slice.label.isBlank()) viewModel.removeSliceDrafts(setOf(slice.id))
        onClose()
    }

    ModalBottomSheet(
        onDismissRequest = ::close,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                NumberBadge(index + 1, Color(slice.colorHex), size = 48.dp)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { viewModel.moveSliceDraft(index, index - 1); onMove(index - 1) }, enabled = index > 0) {
                    Icon(Icons.Rounded.ArrowUpward, stringResource(R.string.roulette_move_up))
                }
                IconButton(
                    onClick = { viewModel.moveSliceDraft(index, index + 1); onMove(index + 1) },
                    enabled = index < slices.lastIndex
                ) { Icon(Icons.Rounded.ArrowDownward, stringResource(R.string.roulette_move_down)) }
                IconButton(
                    onClick = { viewModel.duplicateSliceDrafts(setOf(slice.id)); onMove(index + 1) },
                    enabled = slices.size < SpinEngine.MAX_SLICES && slice.label.isNotBlank()
                ) { Icon(Icons.Rounded.ContentCopy, stringResource(R.string.slice_duplicate)) }
                IconButton(onClick = onDelete) { Icon(Icons.Rounded.DeleteOutline, stringResource(R.string.action_delete)) }
            }
            SoftTextField(
                value = slice.label,
                onValueChange = { change(slice.copy(label = it.replace('\n', ' ').take(MAX_DETAIL))) },
                label = stringResource(R.string.roulette_label_field),
                textStyle = MaterialTheme.typography.titleLarge,
                modifier = Modifier.testTag("slice_label_field")
            )
            SoftTextField(
                value = slice.detail,
                onValueChange = { change(slice.copy(detail = it.take(MAX_DETAIL))) },
                label = stringResource(R.string.detail_field),
                placeholder = stringResource(R.string.detail_placeholder),
                singleLine = false,
                minLines = 3,
                maxLines = 10,
                modifier = Modifier.testTag("slice_detail_field")
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SliceType.entries.forEach { option ->
                    FilterChip(
                        selected = option == slice.type,
                        onClick = { change(slice.copy(type = option)) },
                        label = { Text(stringResource(option.titleRes()), style = MaterialTheme.typography.labelLarge) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
            Hint(stringResource(slice.type.descriptionRes()))
            if (slice.type.usesScore) {
                // 칸을 옮겨 가면 입력칸도 새로 시작해야 한다.
                key(index, slice.type == SliceType.STEAL) {
                    val steal = slice.type == SliceType.STEAL
                    AmountField(
                        stringResource(if (steal) R.string.roulette_steal_field else R.string.roulette_score_field),
                        if (steal) abs(slice.score) else slice.score,
                        if (steal) 0..999 else -999..999
                    ) { change(slice.copy(score = it)) }
                    AmountField(stringResource(R.string.roulette_coins_field), slice.coins, 0..999) { change(slice.copy(coins = it)) }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BigButton(
                    stringResource(R.string.slice_next), { onMove(index + 1) }, Modifier.weight(1f),
                    enabled = index < slices.lastIndex && slice.label.isNotBlank(), quiet = true
                )
                BigButton(
                    stringResource(R.string.action_done), ::close, Modifier.weight(1f).testTag("slice_save_button"),
                    enabled = slice.label.isNotBlank()
                )
            }
        }
    }
}

/** 10씩 올리고 내리거나 직접 입력한다. 음수를 쓸 수 있으면 부호 버튼이 함께 나온다. */
@Composable
private fun AmountField(label: String, value: Int, range: IntRange, onValue: (Int) -> Unit) {
    var text by remember { mutableStateOf(abs(value).toString()) }
    var negative by remember { mutableStateOf(value < 0) }

    fun set(next: Int) {
        val clean = next.coerceIn(range)
        text = abs(clean).toString()
        negative = clean < 0
        onValue(clean)
    }

    fun current(): Int = (text.toIntOrNull() ?: 0).let { if (negative) -it else it }

    Row(verticalAlignment = Alignment.CenterVertically) {
        SoftTextField(
            value = text,
            onValueChange = { input ->
                text = input.filter { it.isDigit() }.take(3)
                onValue(current().coerceIn(range))
            },
            label = label,
            keyboardType = KeyboardType.Number,
            textStyle = MaterialTheme.typography.titleLarge,
            prefix = if (range.first < 0) (if (negative) "−" else "+") else null,
            trailingIcon = if (range.first < 0) {
                { TextButton(onClick = { set(-current()) }) { Text(stringResource(R.string.roulette_flip_sign)) } }
            } else {
                null
            },
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = { set(current() - 10) }) {
            Icon(Icons.Rounded.Remove, stringResource(R.string.amount_decrease, label))
        }
        IconButton(onClick = { set(current() + 10) }) {
            Icon(Icons.Rounded.Add, stringResource(R.string.amount_increase, label))
        }
    }
}

/** 고른 칸을 한꺼번에 고친다. 비워 둔 항목은 칸마다 원래 값을 지킨다. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChangeSelectedDialog(count: Int, onApply: (SliceType?, Int?, Int?) -> Unit, onDismiss: () -> Unit) {
    var type by remember { mutableStateOf<SliceType?>(null) }
    var score by remember { mutableStateOf("") }
    var negative by remember { mutableStateOf(false) }
    var coins by remember { mutableStateOf("") }
    val keep = stringResource(R.string.change_keep)

    AppDialog(
        title = stringResource(R.string.change_title, count),
        confirmLabel = stringResource(R.string.change_apply),
        onConfirm = {
            onDismiss()
            onApply(type, score.toIntOrNull()?.let { if (negative) -it else it }, coins.toIntOrNull())
        },
        onDismiss = onDismiss,
        confirmEnabled = type != null || score.isNotEmpty() || coins.isNotEmpty()
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Hint(stringResource(R.string.change_desc))
            SoftTextField(
                value = score,
                onValueChange = { input -> score = input.filter { it.isDigit() }.take(3) },
                label = stringResource(R.string.roulette_score_field),
                placeholder = keep,
                keyboardType = KeyboardType.Number,
                prefix = if (score.isEmpty()) null else if (negative) "−" else "+",
                trailingIcon = { TextButton(onClick = { negative = !negative }) { Text(stringResource(R.string.roulette_flip_sign)) } },
                modifier = Modifier.testTag("change_score_field")
            )
            SoftTextField(
                value = coins,
                onValueChange = { input -> coins = input.filter { it.isDigit() }.take(3) },
                label = stringResource(R.string.roulette_coins_field),
                placeholder = keep,
                keyboardType = KeyboardType.Number
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SliceType.entries.forEach { option ->
                    FilterChip(
                        selected = option == type,
                        onClick = { type = if (type == option) null else option },
                        label = { Text(stringResource(option.titleRes()), style = MaterialTheme.typography.labelLarge) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
        }
    }
}
