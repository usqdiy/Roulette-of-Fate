package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.BulkLines
import com.example.domain.model.MAX_DETAIL
import com.example.domain.model.Penalty
import com.example.ui.components.AppScreen
import com.example.ui.components.BigButton
import com.example.ui.components.BulkAddDialog
import com.example.ui.components.EditableRow
import com.example.ui.components.SelectAllButton
import com.example.ui.components.Selection
import com.example.ui.components.SoftTextField
import com.example.ui.components.rememberReorderState
import com.example.ui.components.rememberUndoHost
import com.example.ui.viewmodel.MainViewModel

/** 결과를 거부한 사람이 받을 벌칙 목록. 거부하면 이 중 하나가 뽑힌다. */
@Composable
fun PenaltySetupScreen(
    penalties: List<Penalty>,
    isNewGame: Boolean,
    viewModel: MainViewModel,
    interceptBack: Boolean,
    onBack: () -> Unit,
    onSubmit: () -> Unit
) {
    var editing by remember { mutableStateOf<Long?>(null) }
    // 방금 추가한 줄은 목록에 나타나는 대로 연다.
    var openLast by remember { mutableStateOf(false) }
    val selection = remember { Selection() }
    val undo = rememberUndoHost()
    val list = rememberLazyListState()
    val reorder = rememberReorderState(list, viewModel::movePenaltyById)
    val resources = LocalResources.current

    fun delete(ids: Set<Long>) {
        val removed = viewModel.removePenalties(ids)
        selection.clear()
        if (removed.isNotEmpty()) {
            undo.show(resources.getString(R.string.penalties_deleted, removed.size)) { viewModel.restorePenalties(removed) }
        }
    }

    LaunchedEffect(openLast, penalties.size) {
        if (openLast) {
            openLast = false
            editing = penalties.lastOrNull()?.takeIf { it.name.isEmpty() }?.id
        }
    }

    var bulk by remember { mutableStateOf(false) }

    AppScreen(
        title = if (selection.active) stringResource(R.string.selected_count, selection.ids.size)
        else stringResource(R.string.penalty_title),
        subtitle = if (selection.active) null else stringResource(R.string.penalty_subtitle),
        onBack = { if (selection.active) selection.clear() else onBack() },
        interceptBack = interceptBack || selection.active,
        snackbar = undo.snackbar,
        trailing = { if (selection.active) SelectAllButton(selection, penalties.map { it.id }) },
        bottomBar = {
            if (selection.active) {
                BigButton(
                    stringResource(R.string.action_delete), { delete(selection.ids) },
                    Modifier.fillMaxWidth().testTag("delete_selected_button")
                )
                return@AppScreen
            }
            if (penalties.isEmpty()) {
                Text(
                    stringResource(R.string.penalty_empty_error),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
            BigButton(
                stringResource(if (isNewGame) R.string.penalty_start_game else R.string.action_save),
                onSubmit,
                Modifier.fillMaxWidth().testTag("penalty_save_button"),
                enabled = penalties.isNotEmpty()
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
                        stringResource(R.string.penalty_add),
                        {
                            viewModel.appendPenalties(listOf(""))
                            openLast = true
                        },
                        Modifier.weight(1f), quiet = true, icon = Icons.Rounded.Add, minHeight = 54.dp
                    )
                    BigButton(
                        stringResource(R.string.bulk_button), { bulk = true },
                        Modifier.weight(1f), quiet = true, icon = Icons.Rounded.PlaylistAdd, minHeight = 54.dp
                    )
                }
            }
            itemsIndexed(penalties, key = { _, penalty -> penalty.id }) { index, penalty ->
                EditableRow(
                    penalty.id, index, penalties.size,
                    onOpen = { editing = penalty.id },
                    onDelete = { delete(setOf(penalty.id)) },
                    selection = selection,
                    reorder = reorder,
                    padding = PaddingValues(start = 18.dp, end = 6.dp, top = 12.dp, bottom = 12.dp)
                ) {
                    Text(
                        penalty.name.ifEmpty { stringResource(R.string.slice_unnamed) },
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (penalty.detail.isNotBlank()) {
                        Text(
                            penalty.detail.take(200),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    penalties.firstOrNull { it.id == editing }?.let { penalty ->
        PenaltySheet(
            initial = penalty,
            onChange = { viewModel.updatePenalty(penalty.id, it) },
            onDelete = {
                editing = null
                // 이름 없이 닫은 새 줄은 조용히 치운다.
                if (penalty.name.isBlank()) viewModel.removePenalties(setOf(penalty.id)) else delete(setOf(penalty.id))
            },
            onClose = { editing = null }
        )
    }

    if (bulk) {
        BulkAddDialog(
            title = stringResource(R.string.bulk_title),
            description = stringResource(R.string.bulk_penalties_desc),
            example = stringResource(R.string.bulk_penalties_example),
            parse = BulkLines::parse,
            maxCount = 200,
            onAdd = viewModel::appendPenalties,
            onDismiss = { bulk = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PenaltySheet(
    initial: Penalty,
    onChange: (Penalty) -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit
) {
    var penalty by remember { mutableStateOf(initial) }
    fun change(updated: Penalty) {
        penalty = updated
        onChange(updated)
    }

    ModalBottomSheet(
        onDismissRequest = { if (penalty.name.isBlank()) onDelete() else onClose() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            Modifier
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SoftTextField(
                value = penalty.name,
                onValueChange = { change(penalty.copy(name = it.take(MAX_DETAIL))) },
                label = stringResource(R.string.penalty_name_field),
                textStyle = MaterialTheme.typography.titleLarge,
                modifier = Modifier.testTag("penalty_name_field")
            )
            SoftTextField(
                value = penalty.detail,
                onValueChange = { change(penalty.copy(detail = it.take(MAX_DETAIL))) },
                label = stringResource(R.string.detail_field),
                placeholder = stringResource(R.string.detail_placeholder),
                singleLine = false,
                minLines = 4,
                maxLines = 10
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BigButton(stringResource(R.string.action_delete), onDelete, Modifier.weight(1f), quiet = true)
                BigButton(stringResource(R.string.action_done), onClose, Modifier.weight(1f), enabled = penalty.name.isNotBlank())
            }
        }
    }
}
