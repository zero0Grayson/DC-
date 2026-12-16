package com.aistudio.nightpatrol.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.nightpatrol.R
import com.aistudio.nightpatrol.model.AppSettingsState
import com.aistudio.nightpatrol.model.DifficultyScores
import com.aistudio.nightpatrol.ui.components.DifficultyButtonGrid
import com.aistudio.nightpatrol.ui.components.FlootSectionCard
import com.aistudio.nightpatrol.ui.components.FlootStatCard
import com.aistudio.nightpatrol.ui.components.FlootSubPageScaffold
import com.aistudio.nightpatrol.ui.components.label
import com.aistudio.nightpatrol.ui.theme.NightDivider
import com.aistudio.nightpatrol.ui.theme.NightInk
import com.aistudio.nightpatrol.ui.theme.NightInkMuted

@Composable
fun RecordsScreen(
    appState: AppSettingsState,
    onPlayButtonSfx: () -> Unit,
    onBackToHome: () -> Unit,
) {
    var recordDifficulty by rememberSaveable { mutableStateOf(appState.selectedDifficulty) }
    val diffScores = appState.scoresByDifficulty[recordDifficulty] ?: DifficultyScores()
    val backAction = {
        onPlayButtonSfx()
        onBackToHome()
    }

    FlootSubPageScaffold(
        backLabel = stringResource(R.string.common_back_to_main_menu),
        kicker = stringResource(R.string.records_kicker),
        title = stringResource(R.string.records_title),
        subtitle = stringResource(R.string.records_subtitle),
        onBack = backAction,
        backTestTag = "records_back_button",
        onLogoClick = backAction,
        contentPadding = PaddingValues(top = 18.dp, bottom = 36.dp),
    ) {
        // 难度切换
        DifficultyButtonGrid(
            selectedDifficulty = recordDifficulty,
            onSelect = { level ->
                onPlayButtonSfx()
                recordDifficulty = level
            },
            testTagPrefix = "records_diff",
        )

        Spacer(modifier = Modifier.height(14.dp))

        // 最高分
        FlootStatCard(
            label = stringResource(R.string.records_best_score_label, recordDifficulty.label()),
            value = "${diffScores.highScore}",
            icon = Icons.Filled.EmojiEvents,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .testTag("records_best_score"),
        )

        Spacer(modifier = Modifier.height(14.dp))

        // 历史记录
        FlootSectionCard(
            contentPadding = PaddingValues(0.dp),
            verticalArrangement = Arrangement.Top,
        ) {
            if (diffScores.recentRecords.isEmpty()) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.History,
                        contentDescription = null,
                        tint = NightInkMuted,
                        modifier = Modifier.size(26.dp),
                    )
                    Text(
                        text = stringResource(R.string.records_empty_message),
                        color = NightInkMuted,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                diffScores.recentRecords.forEachIndexed { index, entry ->
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("record_row_$index"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Text(
                            text = "#${(index + 1).toString().padStart(2, '0')}",
                            color = NightInkMuted,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                        )
                        Text(
                            text = stringResource(R.string.common_score_value, entry.score),
                            color = NightInk,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = entry.date,
                            color = NightInkMuted,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                        )
                    }
                    if (index < diffScores.recentRecords.lastIndex) {
                        HorizontalDivider(color = NightDivider, thickness = 1.dp)
                    }
                }
            }
        }
    }
}
