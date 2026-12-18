package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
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
import com.example.ui.components.AppScreen
import com.example.ui.components.GroupItem
import com.example.ui.components.Hint
import com.example.ui.components.NumberField
import com.example.ui.components.SavedTextField
import com.example.ui.components.SettingsGroup
import com.example.ui.components.SwitchRow

/** 모든 항목은 바꾸는 즉시 저장된다. */
@Composable
fun SettingsScreen(
    settings: AppSettings,
    hasSavedGame: Boolean,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit,
    onEditPlayers: () -> Unit,
    onEditRoulette: () -> Unit,
    onEditPenalties: () -> Unit,
    onBack: () -> Unit
) {
    AppScreen(stringResource(R.string.settings_title), onBack) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(30.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                val links = listOfNotNull(
                    (R.string.settings_edit_players to onEditPlayers).takeIf { hasSavedGame },
                    (R.string.settings_edit_roulette to onEditRoulette).takeIf { hasSavedGame },
                    R.string.settings_edit_penalties to onEditPenalties
                )
                links.forEachIndexed { i, (label, open) ->
                    GroupItem(i, links.size, onClick = open) {
                        Row(Modifier.heightIn(min = 28.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(label), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
                        }
                    }
                }
            }
            EndConditionGroup(settings, onUpdate)
            AwardGroup(settings, onUpdate)
            SettingsGroup(
                stringResource(R.string.settings_prices_section),
                listOf(
                    { NumberField(stringResource(R.string.result_item_pass), settings.passPrice, 0..999, { v -> onUpdate { it.copy(passPrice = v) } }) },
                    { NumberField(stringResource(R.string.result_item_target), settings.targetPrice, 0..999, { v -> onUpdate { it.copy(targetPrice = v) } }) },
                    { NumberField(stringResource(R.string.result_item_double), settings.doublePrice, 0..999, { v -> onUpdate { it.copy(doublePrice = v) } }) }
                )
            )
            SettingsGroup(
                stringResource(R.string.settings_feedback_section),
                listOf(
                    {
                        SwitchRow(
                            stringResource(R.string.settings_sound), stringResource(R.string.settings_sound_desc),
                            settings.soundEnabled, { on -> onUpdate { it.copy(soundEnabled = on) } }
                        )
                    },
                    {
                        SwitchRow(
                            stringResource(R.string.settings_vibration), stringResource(R.string.settings_vibration_desc),
                            settings.vibrationEnabled, { on -> onUpdate { it.copy(vibrationEnabled = on) } }
                        )
                    }
                )
            )
            Hint(stringResource(R.string.settings_offline_note), Modifier.padding(horizontal = 4.dp))
        }
    }
}

@Composable
private fun EndConditionGroup(settings: AppSettings, onUpdate: ((AppSettings) -> AppSettings) -> Unit) {
    // 조건을 바꾸면 "계속하기"로 미뤄 둔 종료 판정을 다시 시작한다.
    fun update(change: (AppSettings) -> AppSettings) = onUpdate { change(it).copy(endDismissed = false) }

    val rows = buildList<@Composable ColumnScope.() -> Unit> {
        add {
            SwitchRow(
                stringResource(R.string.end_enabled), stringResource(R.string.end_enabled_desc), settings.endEnabled,
                { on -> update { it.copy(endEnabled = on) } }, Modifier.testTag("end_enabled_switch")
            )
        }
        if (settings.endEnabled) {
            add {
                SwitchRow(stringResource(R.string.end_by_score), null, settings.endByScore, { on -> update { it.copy(endByScore = on) } })
                if (settings.endByScore) {
                    NumberField(
                        stringResource(R.string.end_score_field), settings.endScore, 1..99999,
                        { v -> update { it.copy(endScore = v) } }, Modifier.padding(top = 10.dp)
                    )
                }
            }
            add {
                SwitchRow(stringResource(R.string.end_by_rounds), null, settings.endByRounds, { on -> update { it.copy(endByRounds = on) } })
                if (settings.endByRounds) {
                    NumberField(
                        stringResource(R.string.end_rounds_field), settings.endRounds, 1..999,
                        { v -> update { it.copy(endRounds = v) } }, Modifier.padding(top = 10.dp)
                    )
                }
            }
            if (!settings.endByScore && !settings.endByRounds) {
                add {
                    Text(
                        stringResource(R.string.end_none_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
    SettingsGroup(stringResource(R.string.end_section), rows)
}

@Composable
private fun AwardGroup(settings: AppSettings, onUpdate: ((AppSettings) -> AppSettings) -> Unit) {
    SettingsGroup(
        stringResource(R.string.award_section),
        listOf(
            {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SavedTextField(stringResource(R.string.award_title_field), settings.awardTitle, 20) { v -> onUpdate { it.copy(awardTitle = v) } }
                    SavedTextField(stringResource(R.string.award_first_field), settings.awardFirst, 16) { v -> onUpdate { it.copy(awardFirst = v) } }
                    SavedTextField(stringResource(R.string.award_second_field), settings.awardSecond, 16) { v -> onUpdate { it.copy(awardSecond = v) } }
                    SavedTextField(stringResource(R.string.award_third_field), settings.awardThird, 16) { v -> onUpdate { it.copy(awardThird = v) } }
                }
            },
            {
                SwitchRow(stringResource(R.string.award_show_last), null, settings.awardShowLast, { on -> onUpdate { it.copy(awardShowLast = on) } })
                if (settings.awardShowLast) {
                    Spacer(Modifier.height(10.dp))
                    SavedTextField(stringResource(R.string.award_last_field), settings.awardLast, 16) { v -> onUpdate { it.copy(awardLast = v) } }
                }
            },
            { SwitchRow(stringResource(R.string.award_show_coins), null, settings.awardShowCoins, { on -> onUpdate { it.copy(awardShowCoins = on) } }) },
            {
                NumberField(
                    stringResource(R.string.award_count_field), settings.awardCount, 0..SpinEngine.MAX_PLAYERS,
                    { v -> onUpdate { it.copy(awardCount = v) } }
                )
            }
        )
    )
}
