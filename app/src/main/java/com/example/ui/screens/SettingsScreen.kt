package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.SpinEngine
import com.example.domain.model.AppSettings
import com.example.ui.components.MidnightArcadeBackground
import com.example.ui.components.NumberField
import com.example.ui.components.SavedTextField
import com.example.ui.components.ScreenTopBar
import com.example.ui.components.SectionCard
import com.example.ui.components.SwitchRow

/** 모든 항목은 바꾸는 즉시 저장된다. */
@Composable
fun SettingsScreen(
    settings: AppSettings,
    hasSavedGame: Boolean,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit,
    onEditPlayers: () -> Unit,
    onEditRoulette: () -> Unit,
    onBack: () -> Unit
) {
    MidnightArcadeBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .navigationBarsPadding()
                .imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ScreenTopBar(stringResource(R.string.settings_title), onBack)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (hasSavedGame) {
                    SectionCard(stringResource(R.string.settings_manage_section)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            EditButton(stringResource(R.string.settings_edit_players), onEditPlayers, Modifier.weight(1f))
                            EditButton(stringResource(R.string.settings_edit_roulette), onEditRoulette, Modifier.weight(1f))
                        }
                    }
                }
                EndConditionSection(settings, onUpdate)
                AwardSection(settings, onUpdate)
                SectionCard(stringResource(R.string.settings_feedback_section)) {
                    SwitchRow(
                        stringResource(R.string.settings_sound),
                        stringResource(R.string.settings_sound_desc),
                        settings.soundEnabled,
                        { on -> onUpdate { it.copy(soundEnabled = on) } }
                    )
                    SwitchRow(
                        stringResource(R.string.settings_vibration),
                        stringResource(R.string.settings_vibration_desc),
                        settings.vibrationEnabled,
                        { on -> onUpdate { it.copy(vibrationEnabled = on) } }
                    )
                }
                SectionCard(stringResource(R.string.settings_prices_section)) {
                    NumberField(stringResource(R.string.settings_price_pass), settings.passPrice, 0..999, { v -> onUpdate { it.copy(passPrice = v) } })
                    NumberField(stringResource(R.string.settings_price_target), settings.targetPrice, 0..999, { v -> onUpdate { it.copy(targetPrice = v) } })
                    NumberField(stringResource(R.string.settings_price_double), settings.doublePrice, 0..999, { v -> onUpdate { it.copy(doublePrice = v) } })
                }
                Text(
                    stringResource(R.string.settings_offline_note),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(4.dp)
                )
            }
        }
    }
}

@Composable
private fun EditButton(label: String, onClick: () -> Unit, modifier: Modifier) {
    FilledTonalButton(onClick, modifier.heightIn(min = 50.dp), shape = RoundedCornerShape(16.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun EndConditionSection(settings: AppSettings, onUpdate: ((AppSettings) -> AppSettings) -> Unit) {
    // 조건을 바꾸면 "계속하기"로 미뤄 둔 종료 판정을 다시 시작한다.
    fun update(change: (AppSettings) -> AppSettings) = onUpdate { change(it).copy(endDismissed = false) }

    SectionCard(stringResource(R.string.end_section)) {
        SwitchRow(
            stringResource(R.string.end_enabled),
            stringResource(R.string.end_enabled_desc),
            settings.endEnabled,
            { on -> update { it.copy(endEnabled = on) } },
            Modifier.testTag("end_enabled_switch")
        )
        if (settings.endEnabled) {
            SwitchRow(
                stringResource(R.string.end_by_score), null, settings.endByScore,
                { on -> update { it.copy(endByScore = on) } }
            )
            if (settings.endByScore) {
                NumberField(stringResource(R.string.end_score_field), settings.endScore, 1..99999, { v -> update { it.copy(endScore = v) } })
            }
            SwitchRow(
                stringResource(R.string.end_by_rounds), null, settings.endByRounds,
                { on -> update { it.copy(endByRounds = on) } },
                Modifier.testTag("end_rounds_switch")
            )
            if (settings.endByRounds) {
                NumberField(
                    stringResource(R.string.end_rounds_field), settings.endRounds, 1..999,
                    { v -> update { it.copy(endRounds = v) } },
                    Modifier.testTag("end_rounds_field")
                )
            }
            if (!settings.endByScore && !settings.endByRounds) {
                Text(
                    stringResource(R.string.end_none_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun AwardSection(settings: AppSettings, onUpdate: ((AppSettings) -> AppSettings) -> Unit) {
    SectionCard(stringResource(R.string.award_section)) {
        SavedTextField(stringResource(R.string.award_title_field), settings.awardTitle, 20) { v -> onUpdate { it.copy(awardTitle = v) } }
        SavedTextField(stringResource(R.string.award_first_field), settings.awardFirst, 16) { v -> onUpdate { it.copy(awardFirst = v) } }
        SavedTextField(stringResource(R.string.award_second_field), settings.awardSecond, 16) { v -> onUpdate { it.copy(awardSecond = v) } }
        SavedTextField(stringResource(R.string.award_third_field), settings.awardThird, 16) { v -> onUpdate { it.copy(awardThird = v) } }
        SwitchRow(
            stringResource(R.string.award_show_last), null, settings.awardShowLast,
            { on -> onUpdate { it.copy(awardShowLast = on) } }
        )
        if (settings.awardShowLast) {
            SavedTextField(stringResource(R.string.award_last_field), settings.awardLast, 16) { v -> onUpdate { it.copy(awardLast = v) } }
        }
        SwitchRow(
            stringResource(R.string.award_show_coins), null, settings.awardShowCoins,
            { on -> onUpdate { it.copy(awardShowCoins = on) } }
        )
        NumberField(
            stringResource(R.string.award_count_field),
            settings.awardCount,
            0..SpinEngine.MAX_PLAYERS,
            { v -> onUpdate { it.copy(awardCount = v) } }
        )
    }
}
