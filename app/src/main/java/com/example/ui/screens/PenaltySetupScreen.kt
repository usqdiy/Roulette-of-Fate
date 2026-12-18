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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
import com.example.ui.components.GroupItem
import com.example.ui.components.SoftTextField
import com.example.ui.viewmodel.MainViewModel

/** 결과를 거부한 사람이 받을 벌칙 목록. 거부하면 이 중 하나가 뽑힌다. */
@Composable
fun PenaltySetupScreen(
    penalties: List<Penalty>,
    isNewGame: Boolean,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onSubmit: () -> Unit
) {
    var editing by remember { mutableStateOf<Int?>(null) }
    var bulk by remember { mutableStateOf(false) }

    AppScreen(
        title = stringResource(R.string.penalty_title),
        subtitle = stringResource(R.string.penalty_subtitle),
        onBack = onBack,
        bottomBar = {
            BigButton(
                stringResource(if (isNewGame) R.string.penalty_start_game else R.string.action_save),
                onSubmit,
                Modifier.fillMaxWidth().testTag("penalty_save_button")
            )
        }
    ) {
        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            item {
                Row(Modifier.padding(bottom = 9.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BigButton(
                        stringResource(R.string.penalty_add),
                        {
                            viewModel.appendPenalties(listOf(""))
                            editing = penalties.size
                        },
                        Modifier.weight(1f), quiet = true, icon = Icons.Rounded.Add, minHeight = 54.dp
                    )
                    BigButton(
                        stringResource(R.string.bulk_button), { bulk = true },
                        Modifier.weight(1f), quiet = true, icon = Icons.Rounded.PlaylistAdd, minHeight = 54.dp
                    )
                }
            }
            itemsIndexed(penalties, key = { i, _ -> i }) { index, penalty ->
                GroupItem(index, penalties.size, onClick = { editing = index }) {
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

    editing?.takeIf { it in penalties.indices }?.let { index ->
        PenaltySheet(
            initial = penalties[index],
            canDelete = penalties.size > 1,
            onChange = { viewModel.updatePenalty(index, it) },
            onDelete = { viewModel.removePenalty(index); editing = null },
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
    canDelete: Boolean,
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
                BigButton(stringResource(R.string.action_delete), onDelete, Modifier.weight(1f), enabled = canDelete, quiet = true)
                BigButton(stringResource(R.string.action_done), onClose, Modifier.weight(1f), enabled = penalty.name.isNotBlank())
            }
        }
    }
}
