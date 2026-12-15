package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Difficulty
import com.example.ui.components.FlootAppShell
import com.example.ui.components.FlootPrimaryButton
import com.example.ui.components.FlootSecondaryButton
import com.example.ui.theme.FlootBorderCard
import com.example.ui.theme.FlootCard
import com.example.ui.theme.FlootGold
import com.example.ui.theme.FlootGoldKicker
import com.example.ui.theme.FlootInk
import com.example.ui.theme.FlootInkMuted

@Composable
fun ResultScreen(
    score: Int,
    bestScore: Int,
    difficulty: Difficulty,
    isNewRecord: Boolean,
    onRetry: () -> Unit,
    onExitToHome: () -> Unit,
    onPlayButtonSfx: () -> Unit
) {
    BackHandler {
        onPlayButtonSfx()
        onExitToHome()
    }

    FlootAppShell(onLogoClick = {
        onPlayButtonSfx()
        onExitToHome()
    }) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 440.dp)
                .padding(vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "✦",
                color = FlootGold,
                fontSize = 42.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "PATROL COMPLETE",
                color = FlootGoldKicker,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                letterSpacing = 2.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (isNewRecord) "新纪录！" else "本次巡逻结束",
                color = FlootInk,
                fontSize = 30.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("result_title")
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (isNewRecord) "你刷新了自己的最佳成绩。" else "再试一次，向100分进发。",
                color = FlootInkMuted,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(22.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ResultScoreCard(
                    label = "本局得分",
                    value = score,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("gameover_score_text")
                )
                ResultScoreCard(
                    label = "${difficulty.displayName}历史最高分",
                    value = maxOf(bestScore, score),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("gameover_best_text")
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            FlootPrimaryButton(
                text = "重新挑战",
                icon = Icons.Filled.Refresh,
                height = 50.dp,
                fontSize = 16.sp,
                onClick = {
                    onPlayButtonSfx()
                    onRetry()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("gameover_restart_button")
            )

            Spacer(modifier = Modifier.height(10.dp))

            FlootSecondaryButton(
                text = "返回主菜单",
                icon = Icons.Filled.Home,
                height = 48.dp,
                fontSize = 15.sp,
                onClick = {
                    onPlayButtonSfx()
                    onExitToHome()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("gameover_home_button")
            )
        }
    }
}

@Composable
private fun ResultScoreCard(
    label: String,
    value: Int,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(FlootCard)
            .border(1.dp, FlootBorderCard)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            color = FlootInkMuted,
            fontSize = 12.sp,
            textAlign = TextAlign.Center
        )
        Text(
            text = "$value",
            color = FlootGold,
            fontSize = 38.sp,
            fontWeight = FontWeight.Black
        )
    }
}
