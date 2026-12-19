package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.RouletteSet
import com.example.ui.viewmodel.MainViewModel
import com.example.util.DefaultData

/** 저장한 세트와 기본 세트를 작은 룰렛 그림과 함께 보여 준다. 기본 세트도 지울 수 있다. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RouletteSetsDialog(
    sets: List<RouletteSet>,
    viewModel: MainViewModel,
    onPick: (RouletteSet) -> Unit,
    onDismiss: () -> Unit
) {
    var renaming by remember { mutableStateOf<RouletteSet?>(null) }
    val selection = remember { Selection() }
    val undo = rememberUndoHost()
    val resources = LocalResources.current

    fun delete(ids: Set<Long>) {
        val removed = sets.filter { it.id in ids }
        selection.clear()
        viewModel.deleteSets(removed)
        undo.show(resources.getString(R.string.sets_deleted, removed.size)) { viewModel.restoreSets(removed) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background
    ) {
        BackHandler(selection.active) { selection.clear() }
        Box {
            Column {
                Row(
                    Modifier
                        .heightIn(min = 48.dp)
                        .padding(start = 24.dp, end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (selection.active) stringResource(R.string.selected_count, selection.ids.size)
                        else stringResource(R.string.sets_title),
                        style = MaterialTheme.typography.headlineLarge,
                        modifier = Modifier.weight(1f)
                    )
                    if (selection.active) SelectAllButton(selection, sets.map { it.id })
                }
                Hint(
                    stringResource(if (sets.isEmpty()) R.string.sets_empty else R.string.sets_hint),
                    Modifier.padding(start = 24.dp, end = 24.dp, bottom = 14.dp)
                )
                LazyColumn(
                    Modifier.weight(1f, fill = false),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    itemsIndexed(sets, key = { _, set -> set.id }) { index, set ->
                        EditableRow(
                            set.id, index, sets.size,
                            onOpen = {
                                onDismiss()
                                onPick(set)
                            },
                            onDelete = { delete(setOf(set.id)) },
                            selection = selection,
                            padding = PaddingValues(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (set.id in selection.ids) {
                                    Box(Modifier.size(52.dp), contentAlignment = Alignment.Center) {
                                        CheckableBadge(0, Color.Transparent, checked = true)
                                    }
                                } else {
                                    MiniWheel(set.slices.size)
                                }
                                Spacer(Modifier.width(14.dp))
                                TitleAndMeta(
                                    set.name,
                                    stringResource(if (set.builtIn) R.string.sets_meta_builtin else R.string.sets_meta, set.slices.size),
                                    Modifier.weight(1f)
                                )
                                if (!selection.active) {
                                    IconButton(onClick = { renaming = set }) {
                                        Icon(Icons.Rounded.Edit, stringResource(R.string.sets_rename, set.name))
                                    }
                                }
                            }
                        }
                    }
                    // 실행 취소 막대가 마지막 줄을 가리지 않게 자리를 비워 둔다.
                    item(key = "space") { Spacer(Modifier.height(56.dp)) }
                }
                if (selection.active) {
                    BigButton(
                        stringResource(R.string.action_delete), { delete(selection.ids) },
                        Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 20.dp, bottom = 16.dp)
                            .testTag("delete_selected_button")
                    )
                }
            }
            SnackbarHost(undo.snackbar, Modifier.align(Alignment.BottomCenter).padding(12.dp))
        }
    }

    renaming?.let { set ->
        RenameSetDialog(
            set.name,
            taken = sets.filter { it.id != set.id }.map { it.name }.toSet(),
            onRename = { viewModel.renameSet(set, it) },
            onDismiss = { renaming = null }
        )
    }
}

@Composable
private fun RenameSetDialog(current: String, taken: Set<String>, onRename: (String) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(current) }
    val clean = name.trim()
    AppDialog(
        title = stringResource(R.string.sets_rename_title),
        confirmLabel = stringResource(R.string.action_save),
        onConfirm = {
            onDismiss()
            onRename(clean)
        },
        onDismiss = onDismiss,
        confirmEnabled = clean.isNotEmpty() && clean != current && clean !in taken
    ) {
        SoftTextField(
            value = name,
            onValueChange = { name = it.take(20) },
            label = stringResource(R.string.sets_name_field),
            isError = clean in taken,
            supportingText = if (clean in taken) stringResource(R.string.sets_name_taken) else null,
            modifier = Modifier.testTag("set_rename_field")
        )
    }
}

@Composable
private fun MiniWheel(count: Int) {
    val blank = remember(count) {
        DefaultData.reindex(List(count.coerceIn(1, 24)) { DefaultData.namedSlice("") })
    }
    MiniWheelFace(blank, Modifier.size(52.dp))
}

@Composable
fun SaveSetDialog(existingNames: Set<String>, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    val overwrites = name.trim() in existingNames

    AppDialog(
        title = stringResource(R.string.sets_save_title),
        confirmLabel = stringResource(if (overwrites) R.string.sets_overwrite else R.string.action_save),
        onConfirm = {
            onDismiss()
            onSave(name)
        },
        onDismiss = onDismiss,
        confirmEnabled = name.isNotBlank()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SoftTextField(
                value = name,
                onValueChange = { name = it.take(20) },
                label = stringResource(R.string.sets_name_field),
                supportingText = if (overwrites) stringResource(R.string.sets_overwrite_hint) else null,
                modifier = Modifier.testTag("set_name_field")
            )
        }
    }
}
