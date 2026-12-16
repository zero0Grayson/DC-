package com.aistudio.nightpatrol.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.nightpatrol.R
import com.aistudio.nightpatrol.model.AppSettingsState
import com.aistudio.nightpatrol.ui.components.CharacterPreviewBox
import com.aistudio.nightpatrol.ui.components.FlootAppShell
import com.aistudio.nightpatrol.ui.components.FlootBox
import com.aistudio.nightpatrol.ui.components.FlootPrimaryButton
import com.aistudio.nightpatrol.ui.components.displayName
import com.aistudio.nightpatrol.ui.components.label
import com.aistudio.nightpatrol.ui.theme.NightBg
import com.aistudio.nightpatrol.ui.theme.NightBorder
import com.aistudio.nightpatrol.ui.theme.NightCityDark
import com.aistudio.nightpatrol.ui.theme.NightCityMid
import com.aistudio.nightpatrol.ui.theme.NightGold
import com.aistudio.nightpatrol.ui.theme.NightGoldFrame
import com.aistudio.nightpatrol.ui.theme.NightGoldLight
import com.aistudio.nightpatrol.ui.theme.NightHeroBottom
import com.aistudio.nightpatrol.ui.theme.NightHeroMid
import com.aistudio.nightpatrol.ui.theme.NightHeroTop
import com.aistudio.nightpatrol.ui.theme.NightInk
import com.aistudio.nightpatrol.ui.theme.NightInkFaint
import com.aistudio.nightpatrol.ui.theme.NightInkMuted
import com.aistudio.nightpatrol.ui.theme.NightInkSecondary
import com.aistudio.nightpatrol.ui.theme.NightInkStrong
import com.aistudio.nightpatrol.ui.theme.NightInkSubtle
import com.aistudio.nightpatrol.ui.theme.NightOverlaySurface
import com.aistudio.nightpatrol.ui.theme.NightSurface

@Composable
fun HomeScreen(
    appState: AppSettingsState,
    onStartGame: () -> Unit,
    onOpenVigilanteSkins: () -> Unit,
    onOpenRecords: () -> Unit,
    onOpenSkinCategory: () -> Unit,
    onOpenSettings: () -> Unit,
    onPlayButtonSfx: () -> Unit,
) {
    val activeChar = remember(appState) { appState.resolveActiveCharacter() }
    val bestForCurrentDifficulty =
        appState.scoresByDifficulty[appState.selectedDifficulty]?.highScore ?: 0

    FlootAppShell(onLogoClick = { onPlayButtonSfx() }) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(top = 18.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Hero Banner Card
            FlootBox(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
                        .height(272.dp),
                backgroundBrush =
                    Brush.verticalGradient(
                        0f to NightHeroTop,
                        0.58f to NightHeroMid,
                        1f to NightHeroBottom,
                    ),
                borderColor = NightGoldFrame,
                borderWidth = 3.dp,
                shadowOffset = 7.dp,
            ) {
                // City skyline + glowing moon + subtle bat diamond
                Box(modifier = Modifier.fillMaxSize()) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        data class SkyBand(
                            val start: Float,
                            val end: Float,
                            val color: Color,
                            val heightRatio: Float,
                        )
                        val bands =
                            listOf(
                                SkyBand(0.00f, 0.06f, NightCityDark, 0.72f),
                                SkyBand(0.08f, 0.15f, NightCityMid, 0.88f),
                                SkyBand(0.18f, 0.26f, NightCityDark, 0.65f),
                                SkyBand(0.29f, 0.42f, NightCityMid, 0.94f),
                                SkyBand(0.45f, 0.56f, NightCityDark, 0.78f),
                                SkyBand(0.59f, 0.71f, NightCityMid, 0.84f),
                                SkyBand(0.74f, 0.86f, NightCityDark, 0.92f),
                                SkyBand(0.89f, 1.00f, NightCityMid, 0.76f),
                            )
                        val skyH = 92.dp.toPx()
                        val baseY = size.height
                        bands.forEach { band ->
                            val left = size.width * band.start
                            val w = size.width * (band.end - band.start)
                            val h = skyH * band.heightRatio
                            drawRect(
                                color = band.color.copy(alpha = 0.95f),
                                topLeft = Offset(left, baseY - h),
                                size = Size(w, h),
                            )
                        }
                    }

                    // Glowing moon, parked clear of the character so nothing overlaps it
                    Box(
                        modifier =
                            Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 20.dp, end = 112.dp)
                                .size(44.dp)
                                .shadow(
                                    20.dp,
                                    CircleShape,
                                    ambientColor = NightGoldLight,
                                    spotColor = NightGoldLight,
                                ).background(NightGoldLight, CircleShape),
                    )

                    // Bottom gradient veil
                    Box(
                        modifier =
                            Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(42.dp)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, NightBg.copy(alpha = 0.67f)),
                                    ),
                                ),
                    )

                    // Inner gold thin frame
                    Box(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .padding(10.dp)
                                .border(1.dp, NightGoldFrame.copy(alpha = 0.40f)),
                    )
                }

                // Hero foreground: Left copy + Right floating vigilante
                Row(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp, vertical = 22.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier =
                            Modifier
                                .weight(1f)
                                .padding(end = 8.dp),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.home_hero_kicker),
                            color = NightGold,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            letterSpacing = 1.6.sp,
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        val heroTitleLine1 = stringResource(R.string.home_hero_title_line1)
                        val heroTitleLine2 = stringResource(R.string.home_hero_title_line2)
                        Text(
                            text =
                                buildAnnotatedString {
                                    withStyle(SpanStyle(color = NightInk)) {
                                        append("$heroTitleLine1\n")
                                    }
                                    withStyle(SpanStyle(color = NightGold)) {
                                        append(heroTitleLine2)
                                    }
                                },
                            fontSize = 26.sp,
                            lineHeight = 35.sp,
                            fontWeight = FontWeight.Black,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.home_hero_subtitle),
                            color = NightInkSecondary,
                            fontSize = 13.sp,
                        )
                    }

                    // Floating character + nameplate
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                        modifier =
                            Modifier
                                .width(102.dp)
                                .padding(top = 34.dp),
                    ) {
                        CharacterPreviewBox(
                            character = activeChar,
                            modifier = Modifier.size(86.dp),
                        )
                        Spacer(modifier = Modifier.height(5.dp))
                        Box(
                            modifier =
                                Modifier
                                    .background(NightOverlaySurface)
                                    .border(BorderStroke(1.dp, NightGoldFrame))
                                    .padding(horizontal = 7.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = activeChar.displayName(),
                                color = NightGoldLight,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Home Play Card
            FlootBox(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp),
                backgroundColor = NightSurface,
                borderColor = NightBorder,
                borderWidth = 2.dp,
                shadowOffset = 4.dp,
            ) {
                Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.home_ready_label),
                            color = NightInkSecondary,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            letterSpacing = 1.sp,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = null,
                                tint = NightGold,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text =
                                    stringResource(
                                        R.string.home_best_score_with_value,
                                        appState.selectedDifficulty.label(),
                                        bestForCurrentDifficulty,
                                    ),
                                color = NightGold,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("home_best_score"),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    FlootPrimaryButton(
                        text = stringResource(R.string.home_start_button),
                        icon = Icons.Filled.PlayArrow,
                        onClick = {
                            onPlayButtonSfx()
                            onStartGame()
                        },
                        height = 56.dp,
                        fontSize = 18.sp,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .testTag("start_game_button"),
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.home_current_character_label),
                            color = NightInkSubtle,
                            fontSize = 13.sp,
                        )
                        Text(
                            text = activeChar.displayName(),
                            color = NightInkStrong,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier =
                                Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clickable(role = Role.Button) {
                                        onPlayButtonSfx()
                                        onOpenVigilanteSkins()
                                    }.padding(horizontal = 4.dp)
                                    .testTag("home_change_bird_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.home_change_character_action),
                                color = NightGold,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription =
                                    stringResource(
                                        R.string.home_change_character_content_description,
                                    ),
                                tint = NightGold,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 2x2 Menu Grid
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HomeMenuTile(
                        title = stringResource(R.string.scores_high_title),
                        icon = Icons.Filled.EmojiEvents,
                        onClick = {
                            onPlayButtonSfx()
                            onOpenRecords()
                        },
                        modifier =
                            Modifier
                                .weight(1f)
                                .testTag("menu_high_scores"),
                    )
                    HomeMenuTile(
                        title = stringResource(R.string.home_menu_recent_scores),
                        icon = Icons.Filled.History,
                        onClick = {
                            onPlayButtonSfx()
                            onOpenRecords()
                        },
                        modifier =
                            Modifier
                                .weight(1f)
                                .testTag("menu_recent_scores"),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HomeMenuTile(
                        title = stringResource(R.string.skins_title),
                        icon = Icons.Filled.Palette,
                        onClick = {
                            onPlayButtonSfx()
                            onOpenSkinCategory()
                        },
                        modifier =
                            Modifier
                                .weight(1f)
                                .testTag("menu_skins"),
                    )
                    HomeMenuTile(
                        title = stringResource(R.string.settings_title),
                        icon = Icons.Filled.Settings,
                        onClick = {
                            onPlayButtonSfx()
                            onOpenSettings()
                        },
                        modifier =
                            Modifier
                                .weight(1f)
                                .testTag("menu_settings"),
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            val footerPrefix = stringResource(R.string.home_footer)
            val footerStar = stringResource(R.string.common_star_ornament)
            val footerSuffix = stringResource(R.string.home_footer_hint)
            Text(
                text =
                    buildAnnotatedString {
                        withStyle(SpanStyle(color = NightInkFaint)) {
                            append("$footerPrefix  ")
                        }
                        withStyle(SpanStyle(color = NightGold)) {
                            append(footerStar)
                        }
                        withStyle(SpanStyle(color = NightInkFaint)) {
                            append("  $footerSuffix")
                        }
                    },
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                letterSpacing = 2.sp,
            )
        }
    }
}

@Composable
private fun HomeMenuTile(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FlootBox(
        modifier =
            modifier
                .defaultMinSize(minHeight = 68.dp)
                .clickable(role = Role.Button, onClick = onClick),
        backgroundColor = NightSurface,
        borderColor = NightBorder,
        borderWidth = 1.dp,
        shadowOffset = 3.dp,
    ) {
        // 保持左对齐的图标 + 文字 + 箭头；
        // align(CenterStart) 让内容在 68dp 最小高度里垂直居中，不会因上下 padding 不均而偏上。
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .align(Alignment.CenterStart)
                    .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = NightGold,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = title,
                color = NightInk,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = NightInkMuted,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}
