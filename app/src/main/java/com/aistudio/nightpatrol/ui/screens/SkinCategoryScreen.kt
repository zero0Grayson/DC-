package com.aistudio.nightpatrol.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.nightpatrol.R
import com.aistudio.nightpatrol.model.AppSettingsState
import com.aistudio.nightpatrol.model.SkinCategory
import com.aistudio.nightpatrol.ui.components.CharacterPreviewBox
import com.aistudio.nightpatrol.ui.components.FlootBox
import com.aistudio.nightpatrol.ui.components.FlootSubPageScaffold
import com.aistudio.nightpatrol.ui.components.FlootTag
import com.aistudio.nightpatrol.ui.components.PipeSkinSideBySidePreview
import com.aistudio.nightpatrol.ui.components.PixelBackgroundBackdrop
import com.aistudio.nightpatrol.ui.components.description
import com.aistudio.nightpatrol.ui.components.displayName
import com.aistudio.nightpatrol.ui.components.title
import com.aistudio.nightpatrol.ui.theme.NightBorder
import com.aistudio.nightpatrol.ui.theme.NightControl
import com.aistudio.nightpatrol.ui.theme.NightInk
import com.aistudio.nightpatrol.ui.theme.NightInkMuted

@Composable
fun SkinCategoryScreen(
    appState: AppSettingsState,
    onSelectCategory: (SkinCategory) -> Unit,
    onPlayButtonSfx: () -> Unit,
    onBackToHome: () -> Unit,
) {
    val backAction = {
        onPlayButtonSfx()
        onBackToHome()
    }

    FlootSubPageScaffold(
        backLabel = stringResource(R.string.common_back_to_main_menu),
        kicker = stringResource(R.string.skin_category_kicker),
        title = stringResource(R.string.skins_title),
        subtitle = stringResource(R.string.skin_category_subtitle),
        onBack = backAction,
        backTestTag = "category_back_button",
        onLogoClick = backAction,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SkinCategory.entries.forEach { cat ->
                val activeName =
                    when (cat) {
                        SkinCategory.VIGILANTE -> appState.resolveActiveCharacter().displayName()
                        SkinCategory.OBSTACLE -> appState.resolveActiveObstacle().displayName()
                        SkinCategory.BACKGROUND -> appState.resolveActiveBackground().displayName()
                    }

                FlootBox(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 88.dp)
                            .clickable(role = Role.Button) {
                                onPlayButtonSfx()
                                onSelectCategory(cat)
                            }.testTag("category_card_${cat.name.lowercase()}"),
                ) {
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        // Thumbnail of the skin currently applied in this category.
                        Box(
                            modifier =
                                Modifier
                                    .size(58.dp)
                                    .background(NightControl)
                                    .border(1.dp, NightBorder)
                                    .padding(4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            when (cat) {
                                SkinCategory.VIGILANTE -> {
                                    CharacterPreviewBox(
                                        character = appState.resolveActiveCharacter(),
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }

                                SkinCategory.OBSTACLE -> {
                                    PipeSkinSideBySidePreview(
                                        obstacle = appState.resolveActiveObstacle(),
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }

                                SkinCategory.BACKGROUND -> {
                                    PixelBackgroundBackdrop(
                                        backgroundSkin = appState.resolveActiveBackground(),
                                        modifier = Modifier.fillMaxSize(),
                                        scrimAlpha = 0f,
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Text(
                                text = cat.title(),
                                color = NightInk,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = cat.description(),
                                color = NightInkMuted,
                                fontSize = 12.sp,
                            )
                            FlootTag(
                                text =
                                    stringResource(
                                        R.string.skin_category_selected_format,
                                        activeName,
                                    ),
                            )
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = NightInkMuted,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}
