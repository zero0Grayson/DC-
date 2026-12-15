package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppSettingsState
import com.example.model.SkinCategory
import com.example.ui.components.FlootAppShell
import com.example.ui.components.FlootBox
import com.example.ui.components.FlootSubPageHeader
import com.example.ui.theme.FlootCard
import com.example.ui.theme.FlootGoldAccent
import com.example.ui.theme.FlootIconBoxBg
import com.example.ui.theme.FlootInkDim
import com.example.ui.theme.FlootInkWarm

@Composable
fun SkinCategoryScreen(
    appState: AppSettingsState,
    onSelectCategory: (SkinCategory) -> Unit,
    onPlayButtonSfx: () -> Unit,
    onBackToHome: () -> Unit
) {
    BackHandler {
        onPlayButtonSfx()
        onBackToHome()
    }

    FlootAppShell(onLogoClick = {
        onPlayButtonSfx()
        onBackToHome()
    }) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(top = 18.dp, bottom = 32.dp)
        ) {
            FlootSubPageHeader(
                backLabel = "返回主菜单",
                kicker = "PERSONALIZE",
                title = "选择皮肤",
                subtitle = "选择想要更换的游戏元素",
                onBack = {
                    onPlayButtonSfx()
                    onBackToHome()
                },
                backTestTag = "category_back_button"
            )

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SkinCategory.entries.forEach { cat ->
                    val currentSelectedName = when (cat) {
                        SkinCategory.VIGILANTE -> appState.resolveActiveCharacter().name
                        SkinCategory.OBSTACLE -> appState.resolveActiveObstacle().name
                        SkinCategory.BACKGROUND -> appState.resolveActiveBackground().name
                    }

                    FlootBox(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 84.dp)
                            .clickable(role = Role.Button) {
                                onPlayButtonSfx()
                                onSelectCategory(cat)
                            }
                            .testTag("category_card_${cat.name.lowercase()}"),
                        backgroundColor = FlootCard,
                        borderColor = Color(0xFF50677D),
                        borderWidth = 1.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .background(FlootIconBoxBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = cat.icon,
                                    fontSize = 24.sp,
                                    color = FlootInkWarm
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = cat.title,
                                    color = FlootInkWarm,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = cat.desc,
                                    color = FlootInkDim,
                                    fontSize = 12.sp
                                )
                                Text(
                                    text = "已选择：$currentSelectedName",
                                    color = FlootGoldAccent,
                                    fontSize = 12.sp
                                )
                            }

                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = FlootInkDim
                            )
                        }
                    }
                }
            }
        }
    }
}
