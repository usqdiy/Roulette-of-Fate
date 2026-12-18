package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.RouletteSet
import com.example.util.DefaultData

/** 저장한 세트와 기본 세트를 작은 룰렛 그림과 함께 보여 준다. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RouletteSetsDialog(
    savedSets: List<RouletteSet>,
    onPick: (RouletteSet) -> Unit,
    onDelete: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    var deleting by remember { mutableStateOf<RouletteSet?>(null) }
    val sets = savedSets + DefaultData.builtInSets

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Text(
            stringResource(R.string.sets_title),
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.padding(start = 24.dp, bottom = 14.dp)
        )
        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            itemsIndexed(sets, key = { _, set -> set.id }) { index, set ->
                GroupItem(
                    index, sets.size,
                    onClick = {
                        onDismiss()
                        onPick(set)
                    },
                    padding = PaddingValues(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MiniWheel(set.slices.size)
                        Spacer(Modifier.width(14.dp))
                        TitleAndMeta(
                            set.name,
                            stringResource(if (set.builtIn) R.string.sets_meta_builtin else R.string.sets_meta, set.slices.size),
                            Modifier.weight(1f)
                        )
                        if (!set.builtIn) {
                            IconButton(onClick = { deleting = set }) {
                                Icon(Icons.Rounded.DeleteOutline, stringResource(R.string.sets_delete, set.name))
                            }
                        }
                    }
                }
            }
        }
    }

    deleting?.let { set ->
        ConfirmDialog(
            title = stringResource(R.string.sets_delete_title),
            body = stringResource(R.string.sets_delete_body, set.name),
            confirmLabel = stringResource(R.string.action_delete),
            onConfirm = { onDelete(set.id) },
            onDismiss = { deleting = null },
            danger = true
        )
    }
}

@Composable
private fun MiniWheel(count: Int) {
    val blank = remember(count) {
        DefaultData.reindex(List(count.coerceAtMost(24)) { DefaultData.namedSlice("") })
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
