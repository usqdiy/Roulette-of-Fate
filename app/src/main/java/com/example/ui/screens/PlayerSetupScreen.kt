package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import com.example.domain.SpinEngine
import com.example.ui.components.AppScreen
import com.example.ui.components.BigButton
import com.example.ui.components.EditableRow
import com.example.ui.components.GroupItem
import com.example.ui.components.NumberBadge
import com.example.ui.components.SoftTextField
import com.example.ui.components.rememberUndoHost
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.PlayerDraft

@Composable
fun PlayerSetupScreen(
    drafts: List<PlayerDraft>,
    duplicateName: String?,
    isEditMode: Boolean,
    interceptBack: Boolean,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onSubmit: () -> Unit
) {
    val undo = rememberUndoHost()
    val resources = LocalResources.current

    AppScreen(
        title = stringResource(R.string.player_setup_title),
        subtitle = stringResource(R.string.player_auto_name_hint),
        onBack = onBack,
        interceptBack = interceptBack,
        snackbar = undo.snackbar,
        bottomBar = {
            if (duplicateName != null) {
                Text(
                    stringResource(R.string.player_duplicate_error, duplicateName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
            BigButton(
                stringResource(if (isEditMode) R.string.action_save else R.string.action_next),
                onSubmit,
                Modifier.fillMaxWidth().testTag("player_setup_submit_button"),
                enabled = duplicateName == null
            )
        }
    ) {
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            item {
                GroupItem(0, drafts.size + 1) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(R.string.player_count_value, drafts.size),
                            style = MaterialTheme.typography.headlineLarge,
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalIconButton(
                            onClick = { viewModel.setPlayerCount(drafts.size - 1) },
                            enabled = drafts.size > SpinEngine.MIN_PLAYERS,
                            modifier = Modifier.size(56.dp),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            )
                        ) { Icon(Icons.Rounded.Remove, stringResource(R.string.player_decrease)) }
                        Spacer(Modifier.width(8.dp))
                        FilledIconButton(
                            onClick = { viewModel.setPlayerCount(drafts.size + 1) },
                            enabled = drafts.size < SpinEngine.MAX_PLAYERS,
                            modifier = Modifier.size(56.dp)
                        ) { Icon(Icons.Rounded.Add, stringResource(R.string.player_increase)) }
                    }
                }
            }
            items(drafts, key = { it.id }) { draft ->
                var name by remember { mutableStateOf(draft.name) }
                EditableRow(
                    draft.id, draft.seatIndex + 1, drafts.size + 1,
                    onOpen = null,
                    onDelete = {
                        val removed = viewModel.removePlayerDraft(draft.id)
                        if (removed.isNotEmpty()) {
                            val who = draft.name.ifBlank { resources.getString(R.string.player_name_placeholder, draft.seatIndex + 1) }
                            undo.show(resources.getString(R.string.player_removed, who)) { viewModel.restorePlayerDrafts(removed) }
                        }
                    },
                    canDelete = drafts.size > SpinEngine.MIN_PLAYERS,
                    padding = PaddingValues(start = 18.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        NumberBadge(draft.seatIndex + 1, Color(draft.colorHex))
                        SoftTextField(
                            value = name,
                            onValueChange = {
                                name = it.take(16)
                                viewModel.updatePlayerDraftName(draft.id, name)
                            },
                            placeholder = stringResource(R.string.player_name_placeholder, draft.seatIndex + 1),
                            textStyle = MaterialTheme.typography.titleMedium,
                            container = Color.Transparent,
                            modifier = Modifier.weight(1f).testTag("player_name_input_${draft.seatIndex}")
                        )
                    }
                }
            }
        }
    }
}
