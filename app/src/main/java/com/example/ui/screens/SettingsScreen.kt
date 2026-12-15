package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.media.AudioValidationResult
import com.example.model.AppSettingsState
import com.example.model.Difficulty
import com.example.ui.components.AudioValidationPreviewDialog
import com.example.ui.components.FlootAppShell
import com.example.ui.components.FlootSecondaryButton
import com.example.ui.components.FlootSubPageHeader
import com.example.ui.theme.FlootBorderCard
import com.example.ui.theme.FlootBorderLight
import com.example.ui.theme.FlootBtnInk
import com.example.ui.theme.FlootCard
import com.example.ui.theme.FlootControlBg
import com.example.ui.theme.FlootGold
import com.example.ui.theme.FlootGoldAccent
import com.example.ui.theme.FlootGoldCredit
import com.example.ui.theme.FlootInk
import com.example.ui.theme.FlootInkCredit
import com.example.ui.theme.FlootInkWarm
import com.example.viewmodel.AudioUploadKind
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    appState: AppSettingsState,
    pendingAudioUpload: Pair<AudioUploadKind, AudioValidationResult>?,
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
    onBackToHome: () -> Unit
) {
    BackHandler {
        onPlayButtonSfx()
        onBackToHome()
    }

    var pendingAudioKind by remember { mutableStateOf<AudioUploadKind?>(null) }
    val audioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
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
                "audio/*"
            )
        )
    }

    if (pendingAudioUpload != null) {
        val (kind, result) = pendingAudioUpload
        val confirmTitle = when (kind) {
            AudioUploadKind.BGM -> "确认更换背景音乐"
            AudioUploadKind.JUMP_SFX -> "确认更换跳跃音效"
            AudioUploadKind.CRASH_SFX -> "确认更换撞墙音效"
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
            }
        )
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
                .padding(top = 18.dp, bottom = 36.dp)
        ) {
            FlootSubPageHeader(
                backLabel = "返回主菜单",
                kicker = "PREFERENCES",
                title = "设置",
                subtitle = "调整背景音乐与各类游戏音效",
                onBack = {
                    onPlayButtonSfx()
                    onBackToHome()
                },
                backTestTag = "settings_back_button"
            )

            // Creator credit block
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawBehind {
                        drawLine(
                            color = FlootGoldCredit,
                            start = Offset(0f, 0f),
                            end = Offset(0f, size.height),
                            strokeWidth = 2.dp.toPx()
                        )
                    }
                    .padding(start = 12.dp, top = 8.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = "小红书/画加：零度制作",
                    color = FlootInkCredit,
                    fontSize = 11.sp,
                    modifier = Modifier.testTag("attribution_art")
                )
                Text(
                    text = "游戏制作：GPT（AI 仅协助制作代码，美术资源人画的，音效免费的）",
                    color = FlootInkCredit,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    modifier = Modifier.testTag("attribution_dev")
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Setting Panel
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(FlootCard)
                    .border(1.dp, FlootBorderCard)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Difficulty selector
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "游戏难度",
                        color = Color(0xFFF3E8CB),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    DifficultyButtonGrid(
                        selectedDifficulty = appState.selectedDifficulty,
                        onSelect = { level ->
                            onPlayButtonSfx()
                            onSelectDifficulty(level)
                        },
                        testTagPrefix = "settings_diff"
                    )
                }

                // BGM toggle + volume
                SettingToggleRow(
                    icon = Icons.Filled.MusicNote,
                    label = "背景音乐",
                    isOn = appState.bgmEnabled,
                    onToggle = {
                        onPlayButtonSfx()
                        onSetBgmEnabled(!appState.bgmEnabled)
                    },
                    testTag = "bgm_switch"
                )

                VolumeSliderBlock(
                    label = "背景音乐音量",
                    value = appState.bgmVolume,
                    onValueChange = onSetBgmVolume,
                    testTag = "bgm_volume_slider"
                )

                // Custom BGM upload + info
                CustomAudioBlock(
                    icon = Icons.Filled.MusicNote,
                    title = "自定义背景音乐",
                    statusText = appState.customBgmFileName?.let { "当前：$it" } ?: "当前使用游戏默认音乐",
                    specHint = "MP3 / WAV / OGG · 10 秒～5 分钟",
                    hasCustom = appState.customBgmFileName != null,
                    restoreLabel = "恢复默认音乐",
                    onUpload = { launchAudioPicker(AudioUploadKind.BGM) },
                    onRestore = {
                        onPlayButtonSfx()
                        onRestoreDefaultBgm()
                    },
                    uploadTestTag = "upload_custom_bgm_button",
                    restoreTestTag = "restore_default_bgm_button"
                )

                // Custom Jump SFX
                CustomAudioBlock(
                    icon = Icons.AutoMirrored.Filled.VolumeUp,
                    title = "跳跃音效（全局）",
                    statusText = appState.customJumpSfxName?.let { "当前：$it" } ?: "当前使用默认跳跃音效",
                    specHint = "MP3 / WAV / OGG · 0.1～3 秒；替换后对所有角色生效",
                    hasCustom = appState.customJumpSfxName != null,
                    restoreLabel = "恢复默认跳跃音效",
                    onUpload = { launchAudioPicker(AudioUploadKind.JUMP_SFX) },
                    onRestore = {
                        onPlayButtonSfx()
                        onRestoreDefaultJumpSfx()
                    },
                    uploadTestTag = "upload_custom_jump_sfx_button",
                    restoreTestTag = "restore_default_jump_sfx_button"
                )

                // Custom Crash SFX
                CustomAudioBlock(
                    icon = Icons.AutoMirrored.Filled.VolumeUp,
                    title = "撞墙音效（全局）",
                    statusText = appState.customCrashSfxName?.let { "当前：$it" } ?: "当前使用默认撞墙音效",
                    specHint = "MP3 / WAV / OGG · 0.1～3 秒；替换后对所有角色生效",
                    hasCustom = appState.customCrashSfxName != null,
                    restoreLabel = "恢复默认撞墙音效",
                    onUpload = { launchAudioPicker(AudioUploadKind.CRASH_SFX) },
                    onRestore = {
                        onPlayButtonSfx()
                        onRestoreDefaultCrashSfx()
                    },
                    uploadTestTag = "upload_custom_crash_sfx_button",
                    restoreTestTag = "restore_default_crash_sfx_button"
                )

                // Other SFX toggle
                SettingToggleRow(
                    icon = Icons.AutoMirrored.Filled.VolumeUp,
                    label = "其他游戏音效（按钮、结束）",
                    isOn = appState.sfxEnabled,
                    onToggle = {
                        val next = !appState.sfxEnabled
                        onSetSfxEnabled(next)
                        if (next) onPlayButtonSfx()
                    },
                    testTag = "sfx_switch"
                )

                VolumeSliderBlock(
                    label = "游戏音效音量",
                    value = appState.sfxVolume,
                    onValueChange = onSetSfxVolume,
                    testTag = "sfx_volume_slider"
                )

                VolumeSliderBlock(
                    label = "总音量",
                    value = appState.masterVolume,
                    onValueChange = onSetMasterVolume,
                    testTag = "master_volume_slider"
                )
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    icon: ImageVector,
    label: String,
    isOn: Boolean,
    onToggle: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = FlootGoldAccent,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                color = FlootInk,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }

        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = 64.dp, minHeight = 40.dp)
                .background(if (isOn) FlootGoldAccent else Color.Transparent)
                .border(1.dp, if (isOn) FlootGoldAccent else Color(0xFF62758A))
                .clickable(role = Role.Switch, onClick = onToggle)
                .padding(horizontal = 14.dp, vertical = 7.dp)
                .testTag(testTag),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isOn) "开启" else "关闭",
                color = if (isOn) FlootBtnInk else Color(0xFFAAB8C4),
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun VolumeSliderBlock(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    testTag: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                color = Color(0xFFB9C6D0),
                fontSize = 13.sp
            )
            Text(
                text = "${(value * 100).roundToInt()}%",
                color = FlootGold,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = value.coerceIn(0f, 1f),
            onValueChange = onValueChange,
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = FlootGoldAccent,
                activeTrackColor = FlootGoldAccent,
                inactiveTrackColor = FlootControlBg
            ),
            modifier = Modifier.testTag(testTag)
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
    restoreTestTag: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = FlootGoldAccent,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = title,
                    color = FlootInk,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 40.dp)
                    .background(FlootGoldAccent)
                    .border(1.dp, FlootGoldAccent)
                    .clickable(role = Role.Button, onClick = onUpload)
                    .padding(horizontal = 12.dp, vertical = 7.dp)
                    .testTag(uploadTestTag)
            ) {
                Icon(
                    imageVector = Icons.Filled.Upload,
                    contentDescription = null,
                    tint = FlootBtnInk,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "上传",
                    color = FlootBtnInk,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(FlootControlBg)
                .border(1.dp, FlootBorderLight)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = statusText,
                color = Color(0xFFD6E0E7),
                fontSize = 12.sp
            )
            Text(
                text = specHint,
                color = Color(0xFFAAB8C4),
                fontSize = 11.sp
            )
            if (hasCustom) {
                Spacer(modifier = Modifier.height(2.dp))
                FlootSecondaryButton(
                    text = restoreLabel,
                    height = 38.dp,
                    fontSize = 12.sp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    onClick = onRestore,
                    modifier = Modifier.testTag(restoreTestTag)
                )
            }
        }
    }
}
