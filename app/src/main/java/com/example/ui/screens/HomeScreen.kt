package com.example.ui.screens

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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppSettingsState
import com.example.ui.components.CharacterPreviewBox
import com.example.ui.components.FlootAppShell
import com.example.ui.components.FlootBox
import com.example.ui.components.FlootPrimaryButton
import com.example.ui.theme.FlootBg
import com.example.ui.theme.FlootBorder
import com.example.ui.theme.FlootBorderCard
import com.example.ui.theme.FlootCityDark
import com.example.ui.theme.FlootCityMid
import com.example.ui.theme.FlootGold
import com.example.ui.theme.FlootGoldFrame
import com.example.ui.theme.FlootGoldKicker
import com.example.ui.theme.FlootGoldLight
import com.example.ui.theme.FlootGoldPill
import com.example.ui.theme.FlootHeroBottom
import com.example.ui.theme.FlootHeroMid
import com.example.ui.theme.FlootHeroTop
import com.example.ui.theme.FlootInkHero
import com.example.ui.theme.FlootInkMuted
import com.example.ui.theme.FlootInkSecondary
import com.example.ui.theme.FlootInkSubtle
import com.example.ui.theme.FlootInkWarm
import com.example.ui.theme.FlootSurface

@Composable
fun HomeScreen(
    appState: AppSettingsState,
    onStartGame: () -> Unit,
    onOpenVigilanteSkins: () -> Unit,
    onOpenRecords: () -> Unit,
    onOpenSkinCategory: () -> Unit,
    onOpenSettings: () -> Unit,
    onPlayButtonSfx: () -> Unit
) {
    val activeChar = remember(appState) { appState.resolveActiveCharacter() }
    val bestForCurrentDifficulty = appState.scoresByDifficulty[appState.selectedDifficulty]?.highScore ?: 0

    FlootAppShell(onLogoClick = { onPlayButtonSfx() }) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(top = 18.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Hero Banner Card
            FlootBox(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .height(272.dp),
                backgroundBrush = Brush.verticalGradient(
                    0f to FlootHeroTop,
                    0.58f to FlootHeroMid,
                    1f to FlootHeroBottom
                ),
                borderColor = FlootGoldFrame,
                borderWidth = 3.dp,
                shadowOffset = 7.dp
            ) {
                // City skyline + glowing moon + subtle bat diamond
                Box(modifier = Modifier.fillMaxSize()) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        data class SkyBand(val start: Float, val end: Float, val color: Color, val heightRatio: Float)
                        val bands = listOf(
                            SkyBand(0.00f, 0.06f, FlootCityDark, 0.72f),
                            SkyBand(0.08f, 0.15f, FlootCityMid, 0.88f),
                            SkyBand(0.18f, 0.26f, FlootCityDark, 0.65f),
                            SkyBand(0.29f, 0.42f, FlootCityMid, 0.94f),
                            SkyBand(0.45f, 0.56f, FlootCityDark, 0.78f),
                            SkyBand(0.59f, 0.71f, FlootCityMid, 0.84f),
                            SkyBand(0.74f, 0.86f, FlootCityDark, 0.92f),
                            SkyBand(0.89f, 1.00f, FlootCityMid, 0.76f)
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
                                size = Size(w, h)
                            )
                        }
                    }

                    // Glowing moon
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 34.dp, end = 64.dp)
                            .size(52.dp)
                            .shadow(22.dp, CircleShape, ambientColor = FlootGoldLight, spotColor = FlootGoldLight)
                            .background(FlootGoldLight, CircleShape)
                    )

                    // Subtle bat silhouette mark
                    Text(
                        text = "◆",
                        color = FlootBg.copy(alpha = 0.55f),
                        fontSize = 26.sp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 32.dp, end = 108.dp)
                            .graphicsLayer { scaleX = 2.8f }
                    )

                    // Bottom gradient veil
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(42.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color(0xAA0B1424))
                                )
                            )
                    )

                    // Inner gold thin frame
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp)
                            .border(1.dp, FlootGoldFrame.copy(alpha = 0.40f))
                    )
                }

                // Hero foreground: Left copy + Right floating vigilante
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 22.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "GOTHAM CITY · NIGHT WATCH",
                            color = FlootGoldKicker,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            letterSpacing = 1.6.sp
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = FlootInkHero)) {
                                    append("夜巡小游戏，\n")
                                }
                                withStyle(SpanStyle(color = FlootGold)) {
                                    append("开始夜巡吧！")
                                }
                            },
                            fontSize = 26.sp,
                            lineHeight = 35.sp,
                            fontWeight = FontWeight.Black
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "选择你的义警，穿越哥谭夜空。",
                            color = FlootInkSecondary,
                            fontSize = 13.sp
                        )
                    }

                    // Floating character + nameplate
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                        modifier = Modifier
                            .width(102.dp)
                            .padding(top = 34.dp)
                    ) {
                        CharacterPreviewBox(
                            character = activeChar,
                            modifier = Modifier.size(86.dp)
                        )
                        Spacer(modifier = Modifier.height(5.dp))
                        Box(
                            modifier = Modifier
                                .background(Color(0xDD101A29))
                                .border(BorderStroke(1.dp, FlootGoldFrame))
                                .padding(horizontal = 7.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = activeChar.name,
                                color = Color(0xFFF6D77F),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Home Play Card
            FlootBox(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                backgroundColor = FlootSurface,
                borderColor = FlootBorder,
                borderWidth = 2.dp,
                shadowOffset = 4.dp
            ) {
                Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "READY, VIGILANTE?",
                            color = FlootInkMuted,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            letterSpacing = 1.sp
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = null,
                                tint = FlootGoldPill,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${appState.selectedDifficulty.displayName}最高分 $bestForCurrentDifficulty",
                                color = FlootGoldPill,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("home_best_score")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    FlootPrimaryButton(
                        text = "开始游戏",
                        icon = Icons.Filled.PlayArrow,
                        onClick = {
                            onPlayButtonSfx()
                            onStartGame()
                        },
                        height = 56.dp,
                        fontSize = 18.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("start_game_button")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "当前义警：",
                            color = Color(0xFFB8C5D0),
                            fontSize = 13.sp
                        )
                        Text(
                            text = activeChar.name,
                            color = Color(0xFFF6E9C6),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable(role = Role.Button) {
                                    onPlayButtonSfx()
                                    onOpenVigilanteSkins()
                                }
                                .padding(horizontal = 4.dp)
                                .testTag("home_change_bird_button")
                        ) {
                            Text(
                                text = "更换",
                                color = FlootGold,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "更换义警",
                                tint = FlootGold,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 2x2 Menu Grid
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HomeMenuTile(
                        title = "历史最高分",
                        icon = Icons.Filled.EmojiEvents,
                        onClick = {
                            onPlayButtonSfx()
                            onOpenRecords()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("menu_high_scores")
                    )
                    HomeMenuTile(
                        title = "最近20次记录",
                        icon = Icons.Filled.History,
                        onClick = {
                            onPlayButtonSfx()
                            onOpenRecords()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("menu_recent_scores")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HomeMenuTile(
                        title = "选择皮肤",
                        icon = Icons.Filled.Palette,
                        onClick = {
                            onPlayButtonSfx()
                            onOpenSkinCategory()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("menu_skins")
                    )
                    HomeMenuTile(
                        title = "设置",
                        icon = Icons.Filled.Settings,
                        onClick = {
                            onPlayButtonSfx()
                            onOpenSettings()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("menu_settings")
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = FlootInkSubtle)) {
                        append("GOTHAM IS WATCHING  ")
                    }
                    withStyle(SpanStyle(color = FlootGold)) {
                        append("✦")
                    }
                    withStyle(SpanStyle(color = FlootInkSubtle)) {
                        append("  TAP TO FLY")
                    }
                },
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                letterSpacing = 2.sp
            )
        }
    }
}

@Composable
private fun HomeMenuTile(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FlootBox(
        modifier = modifier
            .defaultMinSize(minHeight = 68.dp)
            .clickable(role = Role.Button, onClick = onClick),
        backgroundColor = FlootSurface,
        borderColor = FlootBorderCard,
        borderWidth = 1.dp,
        shadowOffset = 3.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color(0xFFF2C75E),
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = title,
                color = FlootInkWarm,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
