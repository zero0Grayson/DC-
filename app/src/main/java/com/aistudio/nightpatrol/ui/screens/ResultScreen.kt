package com.aistudio.nightpatrol.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.nightpatrol.R
import com.aistudio.nightpatrol.model.Difficulty
import com.aistudio.nightpatrol.ui.components.FlootAppShell
import com.aistudio.nightpatrol.ui.components.FlootPrimaryButton
import com.aistudio.nightpatrol.ui.components.FlootSecondaryButton
import com.aistudio.nightpatrol.ui.components.FlootStatCard
import com.aistudio.nightpatrol.ui.components.label
import com.aistudio.nightpatrol.ui.theme.NightGold
import com.aistudio.nightpatrol.ui.theme.NightInk
import com.aistudio.nightpatrol.ui.theme.NightInkSecondary

@Composable
fun ResultScreen(
    score: Int,
    bestScore: Int,
    difficulty: Difficulty,
    isNewRecord: Boolean,
    onRetry: () -> Unit,
    onExitToHome: () -> Unit,
    onPlayButtonSfx: () -> Unit,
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
            modifier =
                Modifier
                    .fillMaxSize()
                    .widthIn(max = 440.dp)
                    .padding(vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = stringResource(R.string.common_star_ornament),
                color = NightGold,
                fontSize = 42.sp,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.result_kicker),
                color = NightGold,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                letterSpacing = 2.sp,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text =
                    if (isNewRecord) {
                        stringResource(R.string.game_over_new_best)
                    } else {
                        stringResource(R.string.result_title_finished)
                    },
                color = NightInk,
                fontSize = 30.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("result_title"),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text =
                    if (isNewRecord) {
                        stringResource(R.string.result_subtitle_new_best)
                    } else {
                        stringResource(R.string.result_subtitle_try_again)
                    },
                color = NightInkSecondary,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(22.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                FlootStatCard(
                    label = stringResource(R.string.game_over_score_label),
                    value = "$score",
                    valueFontSize = 36.sp,
                    modifier =
                        Modifier
                            .weight(1f)
                            .testTag("gameover_score_text"),
                )
                FlootStatCard(
                    label = stringResource(R.string.result_best_score_label, difficulty.label()),
                    value = "${maxOf(bestScore, score)}",
                    valueFontSize = 36.sp,
                    modifier =
                        Modifier
                            .weight(1f)
                            .testTag("gameover_best_text"),
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            FlootPrimaryButton(
                text = stringResource(R.string.result_retry_button),
                icon = Icons.Filled.Refresh,
                height = 50.dp,
                fontSize = 16.sp,
                onClick = {
                    onPlayButtonSfx()
                    onRetry()
                },
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .testTag("gameover_restart_button"),
            )

            Spacer(modifier = Modifier.height(10.dp))

            FlootSecondaryButton(
                text = stringResource(R.string.common_back_to_main_menu),
                icon = Icons.Filled.Home,
                height = 48.dp,
                fontSize = 15.sp,
                onClick = {
                    onPlayButtonSfx()
                    onExitToHome()
                },
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .testTag("gameover_home_button"),
            )
        }
    }
}
