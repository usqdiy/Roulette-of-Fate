package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.BulkSliceParser
import com.example.domain.SpinEngine
import com.example.domain.model.RouletteSet
import com.example.domain.model.RouletteSlice
import com.example.domain.model.SliceType
import com.example.ui.components.MidnightArcadeBackground
import com.example.ui.components.RouletteSetsDialog
import com.example.ui.components.SaveSetDialog
import com.example.ui.theme.ArcadeCoral
import com.example.ui.theme.ArcadeLime
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.MidnightSurfaceHigh
import com.example.ui.theme.NumericFontFamily
import com.example.ui.viewmodel.MainViewModel
import kotlin.math.abs

@Composable
fun RouletteSetupScreen(
    slices: List<RouletteSlice>,
    isEditOnlyMode: Boolean,
    savedSets: List<RouletteSet>,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onSaveAndStart: () -> Unit
) {
    var editingIndex by remember { mutableStateOf<Int?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showSets by remember { mutableStateOf(false) }
    var showSaveSet by remember { mutableStateOf(false) }
    val playable = MainViewModel.isPlayable(slices)
    var showBulkDialog by remember { mutableStateOf(false) }

    MidnightArcadeBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .navigationBarsPadding()
                .imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("roulette_setup_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.roulette_setup_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.roulette_setup_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MidnightSurfaceHigh,
                    modifier = Modifier.padding(end = 10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.roulette_slice_count, slices.size),
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = NumericFontFamily),
                        color = ArcadeLime,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 16.dp)
            ) {
                // Action toolbar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = { showAddDialog = true },
                        enabled = slices.size < SpinEngine.MAX_SLICES,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("add_slice_button"),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.roulette_add_slice),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                    }
                    FilledTonalButton(
                        onClick = { showBulkDialog = true },
                        enabled = slices.size < SpinEngine.MAX_SLICES,
                        modifier = Modifier
                            .weight(1.25f)
                            .height(48.dp)
                            .testTag("bulk_paste_button"),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MidnightSurfaceHigh,
                            contentColor = MaterialTheme.colorScheme.onBackground
                        )
                    ) {
                        Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.roulette_bulk_paste),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ToolbarButton(
                        Icons.Rounded.Dashboard,
                        stringResource(R.string.sets_load),
                        onClick = { showSets = true },
                        modifier = Modifier.weight(1f).testTag("load_set_button")
                    )
                    ToolbarButton(
                        Icons.Rounded.BookmarkAdd,
                        stringResource(R.string.sets_save),
                        onClick = { showSaveSet = true },
                        modifier = Modifier.weight(1f).testTag("save_set_button")
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Slices list
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    itemsIndexed(slices, key = { index, _ -> index }) { index, slice ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("slice_card_$index"),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MidnightSurface)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color(slice.colorHex)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${index + 1}",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = NumericFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = Color(0xFF0C1226)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = slice.label,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = sliceMeta(slice),
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = NumericFontFamily
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.moveSliceDraft(index, index - 1) },
                                    enabled = index > 0
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowUp,
                                        contentDescription = stringResource(R.string.roulette_move_up),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.moveSliceDraft(index, index + 1) },
                                    enabled = index < slices.lastIndex
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = stringResource(R.string.roulette_move_down),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { editingIndex = index }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = stringResource(R.string.action_edit),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.removeSliceDraft(index) },
                                    enabled = slices.size > SpinEngine.MIN_SLICES
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = stringResource(R.string.action_delete),
                                        tint = if (slices.size > SpinEngine.MIN_SLICES) ArcadeCoral else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (!playable) {
                Text(
                    stringResource(R.string.roulette_only_respin_error),
                    style = MaterialTheme.typography.bodyMedium,
                    color = ArcadeCoral,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
            }

            // Bottom Save CTA
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.background.copy(alpha = 0.94f)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Button(
                        onClick = onSaveAndStart,
                        enabled = playable,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .height(58.dp)
                            .testTag("roulette_save_button"),
                        shape = RoundedCornerShape(26.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Text(
                            text = stringResource(
                                if (isEditOnlyMode) R.string.action_save else R.string.roulette_save_and_start
                            ),
                            style = MaterialTheme.typography.titleLarge,
                            fontSize = 20.sp
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        SliceEditorDialog(
            title = stringResource(R.string.roulette_add_slice_title),
            initial = null,
            onDismiss = { showAddDialog = false },
            onSave = {
                viewModel.addSliceDraft(it)
                showAddDialog = false
            }
        )
    }

    editingIndex?.takeIf { it in slices.indices }?.let { index ->
        SliceEditorDialog(
            title = stringResource(R.string.roulette_edit_slice_title),
            initial = slices[index],
            onDismiss = { editingIndex = null },
            onSave = {
                viewModel.updateSliceDraft(index, it)
                editingIndex = null
            }
        )
    }

    if (showSets) {
        RouletteSetsDialog(
            savedSets = savedSets,
            onPick = viewModel::loadSetIntoDraft,
            onDelete = viewModel::deleteSet,
            onDismiss = { showSets = false }
        )
    }

    if (showSaveSet) {
        SaveSetDialog(
            existingNames = savedSets.map { it.name }.toSet(),
            onSave = viewModel::saveDraftAsSet,
            onDismiss = { showSaveSet = false }
        )
    }

    if (showBulkDialog) {
        BulkPasteDialog(
            availableSlots = (SpinEngine.MAX_SLICES - slices.size).coerceAtLeast(0),
            onDismiss = { showBulkDialog = false },
            onApply = { imported ->
                viewModel.appendSliceDrafts(imported)
                showBulkDialog = false
            }
        )
    }
}

@Composable
private fun sliceMeta(slice: RouletteSlice): String {
    val amounts = when {
        !slice.type.usesScore -> null
        slice.type == SliceType.STEAL ->
            stringResource(R.string.roulette_slice_meta_steal, abs(slice.score), slice.coins)
        else -> stringResource(R.string.roulette_slice_meta, slice.score, slice.coins)
    }
    val special = if (slice.type == SliceType.NORMAL || slice.type == SliceType.STEAL) null else stringResource(slice.type.titleRes())
    return listOfNotNull(special, amounts).joinToString(" · ")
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

@Composable
private fun ToolbarButton(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(horizontal = 8.dp),
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = MidnightSurfaceHigh,
            contentColor = MaterialTheme.colorScheme.onBackground
        )
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SliceEditorDialog(
    title: String,
    initial: RouletteSlice?,
    onDismiss: () -> Unit,
    onSave: (RouletteSlice) -> Unit
) {
    var type by remember { mutableStateOf(initial?.type ?: SliceType.NORMAL) }
    var label by remember { mutableStateOf(initial?.label.orEmpty()) }
    var negative by remember { mutableStateOf((initial?.score ?: 0) < 0) }
    var scoreText by remember { mutableStateOf(abs(initial?.score ?: 20).toString()) }
    var coinsText by remember { mutableStateOf((initial?.coins ?: 10).toString()) }
    val score = scoreText.toIntOrNull()
    val coins = coinsText.toIntOrNull()
    val valid = label.isNotBlank() && score != null && coins != null
    // 뺏기 칸은 뺏는 양만 정하므로 부호가 없다.
    val signed = type != SliceType.STEAL

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightSurfaceHigh,
        title = { Text(title, style = MaterialTheme.typography.headlineMedium) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it.take(30) },
                    singleLine = true,
                    label = { Text(stringResource(R.string.roulette_label_field)) },
                    supportingText = { Text("${label.length}/30") },
                    modifier = Modifier.fillMaxWidth().testTag("slice_label_field")
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SliceType.entries.forEach { option ->
                        FilterChip(
                            selected = option == type,
                            onClick = { type = option },
                            label = { Text(stringResource(option.titleRes())) },
                            modifier = Modifier.testTag("type_${option.name}")
                        )
                    }
                }
                Text(
                    stringResource(type.descriptionRes()),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (type.usesScore) {
                    OutlinedTextField(
                        value = scoreText,
                        onValueChange = { input -> scoreText = input.filter { it.isDigit() }.take(3) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        label = {
                            Text(stringResource(if (signed) R.string.roulette_score_field else R.string.roulette_steal_field))
                        },
                        prefix = if (signed) {
                            { Text(if (negative) "−" else "+") }
                        } else {
                            null
                        },
                        trailingIcon = if (signed) {
                            {
                                TextButton(onClick = { negative = !negative }) {
                                    Text(stringResource(R.string.roulette_flip_sign))
                                }
                            }
                        } else {
                            null
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = coinsText,
                        onValueChange = { input -> coinsText = input.filter { it.isDigit() }.take(3) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        label = { Text(stringResource(R.string.roulette_coins_field)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = score ?: 0
                    onSave(
                        RouletteSlice(
                            orderIndex = 0,
                            label = label.trim(),
                            score = if (signed && negative) -amount else amount,
                            coins = coins ?: 0,
                            colorHex = 0L,
                            type = type
                        )
                    )
                },
                enabled = valid,
                modifier = Modifier.testTag("slice_save_button")
            ) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
    )
}

@Composable
private fun BulkPasteDialog(
    availableSlots: Int,
    onDismiss: () -> Unit,
    onApply: (List<RouletteSlice>) -> Unit
) {
    var rawText by remember { mutableStateOf("") }
    val preview = remember(rawText, availableSlots) {
        BulkSliceParser.parse(rawText, availableSlots)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightSurfaceHigh,
        title = {
            Text(
                text = stringResource(R.string.roulette_bulk_title),
                style = MaterialTheme.typography.headlineMedium
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.roulette_bulk_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = rawText,
                    onValueChange = { rawText = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    placeholder = {
                        Text(
                            text = stringResource(R.string.roulette_bulk_example),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                        )
                    },
                    maxLines = 12
                )
                if (rawText.isNotBlank()) {
                    Text(
                        text = stringResource(R.string.roulette_bulk_preview, preview.slices.size),
                        style = MaterialTheme.typography.labelLarge,
                        color = ArcadeLime
                    )
                    if (preview.skippedLineCount > 0) {
                        Text(
                            text = stringResource(R.string.roulette_bulk_skipped, preview.skippedLineCount),
                            style = MaterialTheme.typography.bodyMedium,
                            color = ArcadeCoral
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val mapped = preview.slices.map { draft ->
                        RouletteSlice(
                            orderIndex = 0,
                            label = draft.label,
                            score = draft.score,
                            coins = draft.coins,
                            colorHex = 0L,
                            type = draft.type
                        )
                    }
                    onApply(mapped)
                },
                enabled = preview.slices.isNotEmpty()
            ) {
                Text(stringResource(R.string.roulette_bulk_apply))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
