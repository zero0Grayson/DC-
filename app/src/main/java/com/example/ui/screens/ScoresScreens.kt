package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppSettingsState
import com.example.model.Difficulty
import com.example.model.DifficultyScores
import com.example.ui.components.FlootAppShell
import com.example.ui.components.FlootSubPageHeader
import com.example.ui.theme.FlootBorderLight
import com.example.ui.theme.FlootBtnInk
import com.example.ui.theme.FlootCard
import com.example.ui.theme.FlootCardAlt
import com.example.ui.theme.FlootControlBg
import com.example.ui.theme.FlootGold
import com.example.ui.theme.FlootGoldBorder
import com.example.ui.theme.FlootGoldBtn
import com.example.ui.theme.FlootGoldResult
import com.example.ui.theme.FlootInk
import com.example.ui.theme.FlootInkDim
import com.example.ui.theme.FlootInkMuted

@Composable
fun RecordsScreen(
    appState: AppSettingsState,
    onPlayButtonSfx: () -> Unit,
    onBackToHome: () -> Unit
) {
    BackHandler {
        onPlayButtonSfx()
        onBackToHome()
    }

    var recordDifficulty by remember { mutableStateOf(appState.selectedDifficulty) }
    val diffScores = appState.scoresByDifficulty[recordDifficulty] ?: DifficultyScores()

    FlootAppShell(onLogoClick = {
        onPlayButtonSfx()
        onBackToHome()
    }) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(top = 18.dp, bottom = 36.dp)
        ) {
            FlootSubPageHeader(
                backLabel = "返回主菜单",
                kicker = "FLIGHT LOG",
                title = "巡逻记录",
                subtitle = "最近20次挑战成绩",
                onBack = {
                    onPlayButtonSfx()
                    onBackToHome()
                },
                backTestTag = "records_back_button"
            )

            // Difficulty tabs
            DifficultyButtonGrid(
                selectedDifficulty = recordDifficulty,
                onSelect = { level ->
                    onPlayButtonSfx()
                    recordDifficulty = level
                },
                testTagPrefix = "records_diff"
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Best Score Highlight Card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(FlootCardAlt)
                    .border(1.dp, Color(0xFF63788C))
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = null,
                    tint = FlootGold,
                    modifier = Modifier.size(30.dp)
                )
                Column {
                    Text(
                        text = "${recordDifficulty.displayName} · 历史最高分",
                        color = FlootInkMuted,
                        fontSize = 13.sp
                    )
                    Text(
                        text = "${diffScores.highScore}",
                        color = FlootGoldResult,
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.testTag("records_best_score")
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // History list
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(FlootCard)
            ) {
                if (diffScores.recentRecords.isEmpty()) {
                    Text(
                        text = "这个难度还没有记录，开始第一次挑战吧。",
                        color = FlootInkDim,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(30.dp)
                    )
                } else {
                    diffScores.recentRecords.forEachIndexed { index, entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(15.dp)
                                .testTag("record_row_$index"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                text = "#${(index + 1).toString().padStart(2, '0')}",
                                color = FlootInkDim,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp
                            )
                            Text(
                                text = "${entry.score} 分",
                                color = FlootInk,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = entry.date,
                                color = FlootInkDim,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp
                            )
                        }
                        if (index < diffScores.recentRecords.lastIndex) {
                            HorizontalDivider(color = Color(0x16FFFFFF), thickness = 1.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DifficultyButtonGrid(
    selectedDifficulty: Difficulty,
    onSelect: (Difficulty) -> Unit,
    testTagPrefix: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Difficulty.entries.forEach { level ->
            val active = level == selectedDifficulty
            Box(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .background(if (active) FlootGoldBtn else FlootControlBg)
                    .border(
                        width = if (active) 2.dp else 1.dp,
                        color = if (active) FlootGoldBorder else FlootBorderLight
                    )
                    .clickable(role = Role.Button) { onSelect(level) }
                    .padding(horizontal = 4.dp, vertical = 8.dp)
                    .testTag("${testTagPrefix}_${level.id}"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = level.displayName,
                    color = if (active) FlootBtnInk else Color(0xFFD6E0E7),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}
