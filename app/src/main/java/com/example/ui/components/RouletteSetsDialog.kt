package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.RouletteSet
import com.example.ui.theme.ArcadeCoral
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.MidnightSurfaceHigh
import com.example.util.DefaultData

/** 저장한 세트와 기본 세트 중에서 골라 불러온다. */
@Composable
fun RouletteSetsDialog(
    savedSets: List<RouletteSet>,
    onPick: (RouletteSet) -> Unit,
    onDelete: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    var deleting by remember { mutableStateOf<RouletteSet?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightSurfaceHigh,
        title = { Text(stringResource(R.string.sets_title), style = MaterialTheme.typography.headlineMedium) },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(savedSets + DefaultData.builtInSets, key = { it.id }) { set ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                onDismiss()
                                onPick(set)
                            }
                            .testTag("set_${set.id}"),
                        color = MidnightSurface
                    ) {
                        Row(
                            Modifier.padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                Modifier
                                    .weight(1f)
                                    .padding(vertical = 6.dp)
                            ) {
                                Text(
                                    set.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    stringResource(
                                        if (set.builtIn) R.string.sets_meta_builtin else R.string.sets_meta,
                                        set.slices.size
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (!set.builtIn) {
                                IconButton(onClick = { deleting = set }) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = stringResource(R.string.sets_delete, set.name),
                                        tint = ArcadeCoral
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) } }
    )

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
fun SaveSetDialog(existingNames: Set<String>, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    val overwrites = name.trim() in existingNames

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightSurfaceHigh,
        title = { Text(stringResource(R.string.sets_save_title), style = MaterialTheme.typography.headlineMedium) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(20) },
                label = { Text(stringResource(R.string.sets_name_field)) },
                supportingText = {
                    Text(
                        if (overwrites) stringResource(R.string.sets_overwrite_hint) else "${name.length}/20",
                        color = if (overwrites) ArcadeCoral else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("set_name_field")
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    onDismiss()
                    onSave(name)
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("set_save_confirm")
            ) {
                Text(stringResource(if (overwrites) R.string.sets_overwrite else R.string.action_save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
    )
}
