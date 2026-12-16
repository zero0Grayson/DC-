package com.aistudio.nightpatrol.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.nightpatrol.R
import com.aistudio.nightpatrol.model.AppSettingsState
import com.aistudio.nightpatrol.model.Difficulty
import com.aistudio.nightpatrol.ui.components.AudioValidationPreviewDialog
import com.aistudio.nightpatrol.ui.components.DifficultyButtonGrid
import com.aistudio.nightpatrol.ui.components.FlootMiniButton
import com.aistudio.nightpatrol.ui.components.FlootSecondaryButton
import com.aistudio.nightpatrol.ui.components.FlootSectionCard
import com.aistudio.nightpatrol.ui.components.FlootSlider
import com.aistudio.nightpatrol.ui.components.FlootSubPageScaffold
import com.aistudio.nightpatrol.ui.components.FlootToggleChip
import com.aistudio.nightpatrol.ui.theme.NightBorderStrong
import com.aistudio.nightpatrol.ui.theme.NightControl
import com.aistudio.nightpatrol.ui.theme.NightCreditRule
import com.aistudio.nightpatrol.ui.theme.NightDivider
import com.aistudio.nightpatrol.ui.theme.NightGold
import com.aistudio.nightpatrol.ui.theme.NightInk
import com.aistudio.nightpatrol.ui.theme.NightInkBody
import com.aistudio.nightpatrol.ui.theme.NightInkMuted
import com.aistudio.nightpatrol.ui.theme.NightInkSubtle
import com.aistudio.nightpatrol.viewmodel.AudioUploadKind
import com.aistudio.nightpatrol.viewmodel.PendingAudioUpload
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    appState: AppSettingsState,
    pendingAudioUpload: PendingAudioUpload?,
    onSelectDifficulty: (Difficulty) -> Unit,
    onSetBgmEnabled: (Boolean) -> Unit,
    onSetBgmVolume: (Float) -> Unit,
    onSetSfxEnabled: (Boolean) -> Unit,
    onSetSfxVolume: (Float) -> Unit,
    onSetMasterVolume: (Float) -> Unit,
    onPickAudio: (Uri, AudioUploadKind) -> Unit,
    onConfirmAudioUpload: () -> Unit,
    onDismissAudioUpload: () -> Unit,
    onRestoreDefaultBgm: () -> Unit,
    onRestoreDefaultJumpSfx: () -> Unit,
    onRestoreDefaultCrashSfx: () -> Unit,
    onPlayButtonSfx: () -> Unit,
    onBackToHome: () -> Unit,
) {
    var pendingAudioKind by remember { mutableStateOf<AudioUploadKind?>(null) }
    val audioLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument(),
        ) { uri ->
            val kind = pendingAudioKind
            if (uri != null && kind != null) {
                onPickAudio(uri, kind)
            }
        }

    fun launchAudioPicker(kind: AudioUploadKind) {
        onPlayButtonSfx()
        pendingAudioKind = kind
        audioLauncher.launch(
            arrayOf(
                "audio/mpeg",
                "audio/mp3",
                "audio/wav",
                "audio/x-wav",
                "audio/ogg",
                "application/ogg",
                "audio/*",
            ),
        )
    }

    if (pendingAudioUpload != null) {
        val kind = pendingAudioUpload.kind
        val result = pendingAudioUpload.result
        val confirmTitle =
            when (kind) {
                AudioUploadKind.BGM -> {
                    stringResource(R.string.asset_audio_confirm_title)
                }

                AudioUploadKind.JUMP_SFX -> {
                    stringResource(R.string.settings_confirm_jump_sfx_title)
                }

                AudioUploadKind.CRASH_SFX -> {
                    stringResource(
                        R.string.settings_confirm_crash_sfx_title,
                    )
                }
            }
        AudioValidationPreviewDialog(
            result = result,
            confirmTitle = confirmTitle,
            onConfirm = {
                onPlayButtonSfx()
                onConfirmAudioUpload()
            },
            onDismiss = {
                onPlayButtonSfx()
                onDismissAudioUpload()
            },
        )
    }

    val backAction = {
        onPlayButtonSfx()
        onBackToHome()
    }

    FlootSubPageScaffold(
        backLabel = stringResource(R.string.common_back_to_main_menu),
        kicker = stringResource(R.string.settings_kicker),
        title = stringResource(R.string.settings_title),
        subtitle = stringResource(R.string.settings_subtitle),
        onBack = backAction,
        backTestTag = "settings_back_button",
        onLogoClick = backAction,
        contentPadding = PaddingValues(top = 18.dp, bottom = 36.dp),
    ) {
        // 署名
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .drawBehind {
                        drawLine(
                            color = NightCreditRule,
                            start = Offset(0f, 0f),
                            end = Offset(0f, size.height),
                            strokeWidth = 2.dp.toPx(),
                        )
                    }.padding(start = 12.dp, top = 4.dp, bottom = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_attribution_art_short),
                color = NightInkMuted,
                fontSize = 11.sp,
                modifier = Modifier.testTag("attribution_art"),
            )
            Text(
                text = stringResource(R.string.settings_attribution_dev_detail),
                color = NightInkMuted,
                fontSize = 11.sp,
                lineHeight = 16.sp,
                modifier = Modifier.testTag("attribution_dev"),
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 难度
        FlootSectionCard {
            SettingGroupLabel(stringResource(R.string.settings_difficulty_section_title))
            DifficultyButtonGrid(
                selectedDifficulty = appState.selectedDifficulty,
                onSelect = { level ->
                    onPlayButtonSfx()
                    onSelectDifficulty(level)
                },
                testTagPrefix = "settings_diff",
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 声音
        FlootSectionCard {
            SettingGroupLabel(stringResource(R.string.settings_audio_section_title))

            SettingToggleRow(
                icon = Icons.Filled.MusicNote,
                label = stringResource(R.string.settings_bgm_toggle_label),
                isOn = appState.bgmEnabled,
                onToggle = {
                    onPlayButtonSfx()
                    onSetBgmEnabled(!appState.bgmEnabled)
                },
                testTag = "bgm_switch",
            )

            VolumeSliderBlock(
                label = stringResource(R.string.settings_bgm_volume_title),
                value = appState.bgmVolume,
                onValueChange = onSetBgmVolume,
                testTag = "bgm_volume_slider",
            )

            SettingDivider()

            CustomAudioBlock(
                icon = Icons.Filled.MusicNote,
                title = stringResource(R.string.asset_slot_bgm_title),
                statusText =
                    appState.customBgmFileName?.let {
                        stringResource(R.string.settings_audio_status_current, it)
                    } ?: stringResource(R.string.settings_bgm_status_default),
                specHint = stringResource(R.string.settings_bgm_spec_hint),
                hasCustom = appState.customBgmFileName != null,
                restoreLabel = stringResource(R.string.settings_restore_default_bgm_short),
                onUpload = { launchAudioPicker(AudioUploadKind.BGM) },
                onRestore = {
                    onPlayButtonSfx()
                    onRestoreDefaultBgm()
                },
                uploadTestTag = "upload_custom_bgm_button",
                restoreTestTag = "restore_default_bgm_button",
            )

            SettingDivider()

            CustomAudioBlock(
                icon = Icons.AutoMirrored.Filled.VolumeUp,
                title = stringResource(R.string.settings_jump_sfx_title),
                statusText =
                    appState.customJumpSfxName?.let {
                        stringResource(R.string.settings_audio_status_current, it)
                    } ?: stringResource(R.string.settings_jump_sfx_status_default),
                specHint = stringResource(R.string.settings_sfx_spec_hint),
                hasCustom = appState.customJumpSfxName != null,
                restoreLabel = stringResource(R.string.settings_restore_default_jump_sfx),
                onUpload = { launchAudioPicker(AudioUploadKind.JUMP_SFX) },
                onRestore = {
                    onPlayButtonSfx()
                    onRestoreDefaultJumpSfx()
                },
                uploadTestTag = "upload_custom_jump_sfx_button",
                restoreTestTag = "restore_default_jump_sfx_button",
            )

            SettingDivider()

            CustomAudioBlock(
                icon = Icons.AutoMirrored.Filled.VolumeUp,
                title = stringResource(R.string.settings_crash_sfx_title),
                statusText =
                    appState.customCrashSfxName?.let {
                        stringResource(R.string.settings_audio_status_current, it)
                    } ?: stringResource(R.string.settings_crash_sfx_status_default),
                specHint = stringResource(R.string.settings_sfx_spec_hint),
                hasCustom = appState.customCrashSfxName != null,
                restoreLabel = stringResource(R.string.settings_restore_default_crash_sfx),
                onUpload = { launchAudioPicker(AudioUploadKind.CRASH_SFX) },
                onRestore = {
                    onPlayButtonSfx()
                    onRestoreDefaultCrashSfx()
                },
                uploadTestTag = "upload_custom_crash_sfx_button",
                restoreTestTag = "restore_default_crash_sfx_button",
            )

            SettingDivider()

            SettingToggleRow(
                icon = Icons.AutoMirrored.Filled.VolumeUp,
                label = stringResource(R.string.settings_other_sfx_switch_label),
                isOn = appState.sfxEnabled,
                onToggle = {
                    val next = !appState.sfxEnabled
                    onSetSfxEnabled(next)
                    if (next) onPlayButtonSfx()
                },
                testTag = "sfx_switch",
            )

            VolumeSliderBlock(
                label = stringResource(R.string.settings_sfx_volume_title),
                value = appState.sfxVolume,
                onValueChange = onSetSfxVolume,
                testTag = "sfx_volume_slider",
            )

            VolumeSliderBlock(
                label = stringResource(R.string.settings_master_volume_title),
                value = appState.masterVolume,
                onValueChange = onSetMasterVolume,
                testTag = "master_volume_slider",
            )
        }
    }
}

@Composable
private fun SettingGroupLabel(text: String) {
    Text(
        text = text,
        color = NightInkBody,
        fontSize = 13.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 1.sp,
    )
}

@Composable
private fun SettingDivider() {
    HorizontalDivider(color = NightDivider, thickness = 1.dp)
}

@Composable
private fun SettingRowTitle(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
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
            text = label,
            color = NightInk,
            fontSize = 15.sp,
            fontWeight = FontWeight.ExtraBold,
        )
    }
}

@Composable
private fun SettingToggleRow(
    icon: ImageVector,
    label: String,
    isOn: Boolean,
    onToggle: () -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingRowTitle(
            icon = icon,
            label = label,
            modifier =
                Modifier
                    .weight(1f)
                    .padding(end = 10.dp),
        )
        FlootToggleChip(
            isOn = isOn,
            onToggle = onToggle,
            testTag = testTag,
        )
    }
}

@Composable
private fun VolumeSliderBlock(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    testTag: String,
) {
    // Follow the finger locally and commit once when the gesture ends: writing the preference on
    // every pointer move would push a DataStore write and a full settings re-map per frame.
    var pendingValue by remember { mutableStateOf<Float?>(null) }
    val shownValue = pendingValue ?: value
    LaunchedEffect(value) {
        if (pendingValue == value) pendingValue = null
    }

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                color = NightInkSubtle,
                fontSize = 13.sp,
            )
            Text(
                text = "${(shownValue * 100).roundToInt()}%",
                color = NightGold,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        FlootSlider(
            value = shownValue,
            onValueChange = { pendingValue = it },
            onValueChangeFinished = {
                pendingValue?.let(onValueChange)
            },
            testTag = testTag,
        )
    }
}

@Composable
private fun CustomAudioBlock(
    icon: ImageVector,
    title: String,
    statusText: String,
    specHint: String,
    hasCustom: Boolean,
    restoreLabel: String,
    onUpload: () -> Unit,
    onRestore: () -> Unit,
    uploadTestTag: String,
    restoreTestTag: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SettingRowTitle(
                icon = icon,
                label = title,
                modifier =
                    Modifier
                        .weight(1f)
                        .padding(end = 10.dp),
            )

            FlootMiniButton(
                text = stringResource(R.string.settings_upload_button),
                icon = Icons.Filled.Upload,
                onClick = onUpload,
                modifier = Modifier.testTag(uploadTestTag),
            )
        }

        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .background(NightControl)
                    .border(1.dp, NightBorderStrong)
                    .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = statusText,
                color = NightInkBody,
                fontSize = 12.sp,
            )
            Text(
                text = specHint,
                color = NightInkSubtle,
                fontSize = 11.sp,
            )
            if (hasCustom) {
                Spacer(modifier = Modifier.height(2.dp))
                FlootSecondaryButton(
                    text = restoreLabel,
                    height = 38.dp,
                    fontSize = 12.sp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    onClick = onRestore,
                    modifier = Modifier.testTag(restoreTestTag),
                )
            }
        }
    }
}
