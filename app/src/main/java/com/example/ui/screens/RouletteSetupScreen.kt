package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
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
import com.example.domain.model.RouletteSlice
import com.example.ui.components.MidnightArcadeBackground
import com.example.ui.theme.ArcadeCoral
import com.example.ui.theme.ArcadeLime
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.MidnightSurfaceHigh
import com.example.ui.theme.NumericFontFamily
import com.example.util.DefaultData

@Composable
fun RouletteSetupScreen(
    slices: List<RouletteSlice>,
    isEditOnlyMode: Boolean,
    onAddSlice: (String, Int, Int) -> Unit,
    onUpdateSlice: (Int, String, Int, Int) -> Unit,
    onDeleteSlice: (Int) -> Unit,
    onMoveUp: (Int) -> Unit,
    onMoveDown: (Int) -> Unit,
    onBulkAppend: (List<RouletteSlice>) -> Unit,
    onResetDefault: () -> Unit,
    onBack: () -> Unit,
    onSaveAndStart: () -> Unit
) {
    var editingIndex by remember { mutableStateOf<Int?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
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
                    FilledTonalButton(
                        onClick = onResetDefault,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("fill_default_slices_button"),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MidnightSurfaceHigh,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Slices list
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    itemsIndexed(slices, key = { index, s -> "${index}_${s.label}_${s.colorHex}" }) { index, slice ->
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
                                        text = stringResource(
                                            R.string.roulette_slice_meta,
                                            slice.score,
                                            slice.coins
                                        ),
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = NumericFontFamily
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { onMoveUp(index) },
                                    enabled = index > 0
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowUp,
                                        contentDescription = stringResource(R.string.roulette_move_up),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onMoveDown(index) },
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
                                    onClick = { onDeleteSlice(index) },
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
                        enabled = slices.size >= SpinEngine.MIN_SLICES,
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
            initialLabel = "",
            initialScore = 20,
            initialCoins = 10,
            onDismiss = { showAddDialog = false },
            onSave = { label, score, coins ->
                onAddSlice(label, score, coins)
                showAddDialog = false
            }
        )
    }

    val editIdx = editingIndex
    if (editIdx != null && editIdx in slices.indices) {
        val target = slices[editIdx]
        SliceEditorDialog(
            title = stringResource(R.string.roulette_edit_slice_title),
            initialLabel = target.label,
            initialScore = target.score,
            initialCoins = target.coins,
            onDismiss = { editingIndex = null },
            onSave = { label, score, coins ->
                onUpdateSlice(editIdx, label, score, coins)
                editingIndex = null
            }
        )
    }

    if (showBulkDialog) {
        BulkPasteDialog(
            availableSlots = (SpinEngine.MAX_SLICES - slices.size).coerceAtLeast(0),
            existingCount = slices.size,
            onDismiss = { showBulkDialog = false },
            onApply = { imported ->
                onBulkAppend(imported)
                showBulkDialog = false
            }
        )
    }
}

@Composable
private fun SliceEditorDialog(
    title: String,
    initialLabel: String,
    initialScore: Int,
    initialCoins: Int,
    onDismiss: () -> Unit,
    onSave: (String, Int, Int) -> Unit
) {
    var label by remember { mutableStateOf(initialLabel) }
    var scoreText by remember { mutableStateOf(initialScore.toString()) }
    var coinsText by remember { mutableStateOf(initialCoins.toString()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val errLabel = stringResource(R.string.roulette_label_error)
    val errScore = stringResource(R.string.roulette_score_error)
    val errCoins = stringResource(R.string.roulette_coins_error)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightSurfaceHigh,
        title = {
            Text(text = title, style = MaterialTheme.typography.headlineMedium)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = {
                        if (it.length <= 30) label = it
                        errorMsg = null
                    },
                    singleLine = true,
                    label = { Text(stringResource(R.string.roulette_label_field)) },
                    supportingText = { Text("${label.length}/30") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = scoreText,
                    onValueChange = {
                        scoreText = it
                        errorMsg = null
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    label = { Text(stringResource(R.string.roulette_score_field)) },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = coinsText,
                    onValueChange = {
                        coinsText = it
                        errorMsg = null
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    label = { Text(stringResource(R.string.roulette_coins_field)) },
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMsg != null) {
                    Text(
                        text = errorMsg.orEmpty(),
                        color = ArcadeCoral,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = label.trim()
                    val score = scoreText.trim().toIntOrNull()
                    val coins = coinsText.trim().toIntOrNull()
                    when {
                        trimmed.isEmpty() || trimmed.length > 30 -> errorMsg = errLabel
                        score == null || score !in -999..999 -> errorMsg = errScore
                        coins == null || coins !in 0..999 -> errorMsg = errCoins
                        else -> onSave(trimmed, score, coins)
                    }
                }
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
private fun BulkPasteDialog(
    availableSlots: Int,
    existingCount: Int,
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
                    val mapped = preview.slices.mapIndexed { i, draft ->
                        RouletteSlice(
                            orderIndex = existingCount + i,
                            label = draft.label,
                            score = draft.score,
                            coins = draft.coins,
                            colorHex = DefaultData.sliceColorForIndex(existingCount + i)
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
