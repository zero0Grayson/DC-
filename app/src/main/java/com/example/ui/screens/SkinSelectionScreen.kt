package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Upload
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.media.BitmapLoader
import com.example.media.CustomAssetSlot
import com.example.media.ImageValidationResult
import com.example.model.AppSettingsState
import com.example.model.BackgroundSkin
import com.example.model.CharacterSkin
import com.example.model.ObstacleSkin
import com.example.model.SkinCategory
import com.example.ui.components.CharacterPreviewBox
import com.example.ui.components.FlootAppShell
import com.example.ui.components.FlootBox
import com.example.ui.components.FlootPrimaryButton
import com.example.ui.components.FlootSecondaryButton
import com.example.ui.components.FlootSubPageHeader
import com.example.ui.components.ImageValidationPreviewDialog
import com.example.ui.components.PipeSkinSideBySidePreview
import com.example.ui.components.PixelBackgroundBackdrop
import com.example.ui.theme.FlootBorder
import com.example.ui.theme.FlootBorderCard
import com.example.ui.theme.FlootBorderInput
import com.example.ui.theme.FlootBorderLight
import com.example.ui.theme.FlootBtnInk
import com.example.ui.theme.FlootCard
import com.example.ui.theme.FlootControlBg
import com.example.ui.theme.FlootGold
import com.example.ui.theme.FlootGoldAccent
import com.example.ui.theme.FlootInkBright
import com.example.ui.theme.FlootInkDim
import com.example.ui.theme.FlootInkMuted
import com.example.ui.theme.FlootInputBg
import com.example.ui.theme.FlootSkinArtBg
import com.example.ui.theme.FlootSurfaceDeep
import kotlin.math.roundToInt

@Composable
fun SkinSelectionScreen(
    category: SkinCategory,
    appState: AppSettingsState,
    pendingImageUpload: Pair<CustomAssetSlot, ImageValidationResult>?,
    onApplyCharacter: (String) -> Unit,
    onApplyObstacle: (String) -> Unit,
    onApplyBackground: (String) -> Unit,
    onSaveCustomPngName: (String) -> Unit,
    onSaveCustomGifName: (String) -> Unit,
    onPickImage: (Uri, CustomAssetSlot) -> Unit,
    onConfirmImageUpload: () -> Unit,
    onDismissImageUpload: () -> Unit,
    onPlayButtonSfx: () -> Unit,
    onBackToCategory: () -> Unit,
    onBackToHome: () -> Unit
) {
    BackHandler {
        onPlayButtonSfx()
        onBackToCategory()
    }

    var previewId by remember(category, appState) {
        mutableStateOf(
            when (category) {
                SkinCategory.VIGILANTE -> appState.selectedCharacterId
                SkinCategory.OBSTACLE -> appState.selectedObstacleId
                SkinCategory.BACKGROUND -> appState.selectedBackgroundId
            }
        )
    }

    var pendingSlotForPicker by remember { mutableStateOf<CustomAssetSlot?>(null) }
    val documentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val slot = pendingSlotForPicker
        if (uri != null && slot != null) {
            onPickImage(uri, slot)
        }
    }

    fun launchPicker(slot: CustomAssetSlot) {
        onPlayButtonSfx()
        pendingSlotForPicker = slot
        val mime = if (slot == CustomAssetSlot.CHARACTER_GIF) arrayOf("image/gif") else arrayOf("image/png")
        documentLauncher.launch(mime)
    }

    if (pendingImageUpload != null) {
        val (slot, result) = pendingImageUpload
        ImageValidationPreviewDialog(
            slot = slot,
            result = result,
            onConfirm = {
                onPlayButtonSfx()
                onConfirmImageUpload()
                previewId = when (slot) {
                    CustomAssetSlot.CHARACTER_PNG -> CharacterSkin.CUSTOM_PNG_ID
                    CustomAssetSlot.CHARACTER_GIF -> CharacterSkin.CUSTOM_GIF_ID
                    CustomAssetSlot.PIPE_CAP, CustomAssetSlot.PIPE_BODY -> {
                        if (appState.customPipeCapPath != null || slot == CustomAssetSlot.PIPE_CAP) {
                            if (appState.customPipeBodyPath != null || slot == CustomAssetSlot.PIPE_BODY) {
                                ObstacleSkin.CUSTOM_ID
                            } else previewId
                        } else previewId
                    }
                    CustomAssetSlot.BACKGROUND_PNG -> BackgroundSkin.CUSTOM_ID
                    else -> previewId
                }
            },
            onDismiss = {
                onPlayButtonSfx()
                onDismissImageUpload()
            }
        )
    }

    val previewName = remember(category, previewId, appState) {
        when (category) {
            SkinCategory.VIGILANTE -> when (previewId) {
                CharacterSkin.CUSTOM_PNG_ID -> appState.customPngName.trim().ifEmpty { CharacterSkin.DEFAULT_CUSTOM_PNG_NAME }
                CharacterSkin.CUSTOM_GIF_ID -> appState.customGifName.trim().ifEmpty { CharacterSkin.DEFAULT_CUSTOM_GIF_NAME }
                else -> CharacterSkin.builtIns.find { it.id == previewId }?.name ?: CharacterSkin.builtIns.first().name
            }
            SkinCategory.OBSTACLE -> when (previewId) {
                ObstacleSkin.CUSTOM_ID -> "自定义障碍"
                else -> ObstacleSkin.builtIns.find { it.id == previewId }?.name ?: ObstacleSkin.builtIns.first().name
            }
            SkinCategory.BACKGROUND -> when (previewId) {
                BackgroundSkin.CUSTOM_ID -> "自定义背景"
                else -> BackgroundSkin.builtIns.find { it.id == previewId }?.name ?: BackgroundSkin.builtIns.first().name
            }
        }
    }

    val canConfirm = remember(category, previewId, appState) {
        when (category) {
            SkinCategory.VIGILANTE -> when (previewId) {
                CharacterSkin.CUSTOM_PNG_ID -> appState.customPngPath != null
                CharacterSkin.CUSTOM_GIF_ID -> appState.customGifPath != null
                else -> true
            }
            SkinCategory.OBSTACLE -> when (previewId) {
                ObstacleSkin.CUSTOM_ID -> appState.customPipeCapPath != null && appState.customPipeBodyPath != null
                else -> true
            }
            SkinCategory.BACKGROUND -> when (previewId) {
                BackgroundSkin.CUSTOM_ID -> appState.customBgPath != null
                else -> true
            }
        }
    }

    FlootAppShell(onLogoClick = {
        onPlayButtonSfx()
        onBackToHome()
    }) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(top = 18.dp, bottom = 18.dp)
            ) {
                FlootSubPageHeader(
                    backLabel = "返回分类",
                    kicker = "CHOOSE YOUR STYLE",
                    title = "选择${category.title}",
                    subtitle = "点选项目进行预览，确认后才会应用",
                    onBack = {
                        onPlayButtonSfx()
                        onBackToCategory()
                    },
                    backTestTag = "skins_back_button"
                )

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val columns = when {
                        maxWidth >= 620.dp -> 4
                        maxWidth >= 460.dp -> 3
                        else -> 2
                    }

                    when (category) {
                        SkinCategory.VIGILANTE -> VigilanteGridContent(
                            columns = columns,
                            appState = appState,
                            previewId = previewId,
                            onSelectPreview = { id ->
                                onPlayButtonSfx()
                                previewId = id
                            },
                            onSaveCustomPngName = onSaveCustomPngName,
                            onSaveCustomGifName = onSaveCustomGifName,
                            onUploadPng = { launchPicker(CustomAssetSlot.CHARACTER_PNG) },
                            onUploadGif = { launchPicker(CustomAssetSlot.CHARACTER_GIF) }
                        )

                        SkinCategory.OBSTACLE -> ObstacleGridContent(
                            columns = columns,
                            appState = appState,
                            previewId = previewId,
                            onSelectPreview = { id ->
                                onPlayButtonSfx()
                                previewId = id
                            },
                            onUploadCap = { launchPicker(CustomAssetSlot.PIPE_CAP) },
                            onUploadBody = { launchPicker(CustomAssetSlot.PIPE_BODY) }
                        )

                        SkinCategory.BACKGROUND -> BackgroundGridContent(
                            columns = columns,
                            appState = appState,
                            previewId = previewId,
                            onSelectPreview = { id ->
                                onPlayButtonSfx()
                                previewId = id
                            },
                            onUploadBg = { launchPicker(CustomAssetSlot.BACKGROUND_PNG) }
                        )
                    }
                }
            }

            // Sticky bottom previewBar
            HorizontalDivider(color = FlootBorder, thickness = 1.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(FlootSurfaceDeep)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "当前预览",
                        color = FlootInkDim,
                        fontSize = 10.sp
                    )
                    Text(
                        text = previewName,
                        color = Color(0xFFF7EDD4),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                FlootSecondaryButton(
                    text = "取消",
                    height = 44.dp,
                    onClick = {
                        onPlayButtonSfx()
                        onBackToCategory()
                    },
                    modifier = Modifier.testTag("cancel_skin_preview")
                )

                FlootPrimaryButton(
                    text = "确认使用",
                    icon = Icons.Filled.Check,
                    height = 44.dp,
                    fontSize = 14.sp,
                    enabled = canConfirm,
                    onClick = {
                        onPlayButtonSfx()
                        when (category) {
                            SkinCategory.VIGILANTE -> onApplyCharacter(previewId)
                            SkinCategory.OBSTACLE -> onApplyObstacle(previewId)
                            SkinCategory.BACKGROUND -> onApplyBackground(previewId)
                        }
                        onBackToCategory()
                    },
                    modifier = Modifier.testTag("confirm_skin_apply")
                )
            }
        }
    }
}

@Composable
private fun VigilanteGridContent(
    columns: Int,
    appState: AppSettingsState,
    previewId: String,
    onSelectPreview: (String) -> Unit,
    onSaveCustomPngName: (String) -> Unit,
    onSaveCustomGifName: (String) -> Unit,
    onUploadPng: () -> Unit,
    onUploadGif: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        CharacterSkin.builtIns.chunked(columns).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { skin ->
                    SkinGridCard(
                        name = skin.name,
                        isSelected = previewId == skin.id,
                        onClick = { onSelectPreview(skin.id) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("char_card_${skin.id}")
                    ) {
                        CharacterPreviewBox(character = skin, modifier = Modifier.fillMaxSize())
                    }
                }
                repeat(columns - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        // Custom static PNG nickname + upload + preview card
        CustomNicknameEditorCard(
            label = "静态自定义角色昵称（最多8字）",
            value = appState.customPngName,
            onValueChange = onSaveCustomPngName,
            testTag = "custom_png_nickname_input"
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CustomUploadTile(
                title = "上传静态自定义角色",
                subtitle = "256×256 · 透明 PNG",
                onClick = onUploadPng,
                modifier = Modifier
                    .weight(1f)
                    .testTag("upload_custom_png_button")
            )
            if (appState.customPngPath != null) {
                val pngSkin = CharacterSkin.CustomStaticPng(
                    name = appState.customPngName.trim().ifEmpty { CharacterSkin.DEFAULT_CUSTOM_PNG_NAME },
                    filePath = appState.customPngPath
                )
                SkinGridCard(
                    name = pngSkin.name,
                    isSelected = previewId == CharacterSkin.CUSTOM_PNG_ID,
                    onClick = { onSelectPreview(CharacterSkin.CUSTOM_PNG_ID) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("char_card_${CharacterSkin.CUSTOM_PNG_ID}")
                ) {
                    CharacterPreviewBox(character = pngSkin, modifier = Modifier.fillMaxSize())
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }
        }

        // Custom dynamic GIF nickname + upload + preview card
        CustomNicknameEditorCard(
            label = "动态自定义角色昵称（最多8字）",
            value = appState.customGifName,
            onValueChange = onSaveCustomGifName,
            testTag = "custom_gif_nickname_input"
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CustomUploadTile(
                title = "上传动态自定义角色",
                subtitle = "256×256 · GIF · 最大5 MB · 循环播放",
                onClick = onUploadGif,
                modifier = Modifier
                    .weight(1f)
                    .testTag("upload_custom_gif_button")
            )
            if (appState.customGifPath != null) {
                val gifSkin = CharacterSkin.CustomDynamicGif(
                    name = appState.customGifName.trim().ifEmpty { CharacterSkin.DEFAULT_CUSTOM_GIF_NAME },
                    filePath = appState.customGifPath
                )
                SkinGridCard(
                    name = gifSkin.name,
                    isSelected = previewId == CharacterSkin.CUSTOM_GIF_ID,
                    onClick = { onSelectPreview(CharacterSkin.CUSTOM_GIF_ID) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("char_card_${CharacterSkin.CUSTOM_GIF_ID}")
                ) {
                    CharacterPreviewBox(character = gifSkin, modifier = Modifier.fillMaxSize())
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ObstacleGridContent(
    columns: Int,
    appState: AppSettingsState,
    previewId: String,
    onSelectPreview: (String) -> Unit,
    onUploadCap: () -> Unit,
    onUploadBody: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ObstacleSkin.builtIns.chunked(columns).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { obs ->
                    SkinGridCard(
                        name = obs.name,
                        isSelected = previewId == obs.id,
                        onClick = { onSelectPreview(obs.id) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("obstacle_card_${obs.id}")
                    ) {
                        PipeSkinSideBySidePreview(obstacle = obs, modifier = Modifier.fillMaxSize())
                    }
                }
                repeat(columns - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val capStatus = if (appState.customPipeCapPath != null) "已上传" else "未上传"
            val bodyStatus = if (appState.customPipeBodyPath != null) "已上传" else "未上传"
            CustomUploadTile(
                title = "上传障碍端头",
                subtitle = "128×256 · 透明 PNG · $capStatus",
                onClick = onUploadCap,
                modifier = Modifier
                    .weight(1f)
                    .testTag("upload_custom_pipe_cap_button")
            )
            CustomUploadTile(
                title = "上传障碍柱身",
                subtitle = "128×128 · 透明 PNG · $bodyStatus",
                onClick = onUploadBody,
                modifier = Modifier
                    .weight(1f)
                    .testTag("upload_custom_pipe_body_button")
            )
        }

        if (appState.customPipeCapPath != null && appState.customPipeBodyPath != null) {
            val customPipe = ObstacleSkin.Custom(appState.customPipeCapPath, appState.customPipeBodyPath)
            SkinGridCard(
                name = customPipe.name,
                isSelected = previewId == ObstacleSkin.CUSTOM_ID,
                onClick = { onSelectPreview(ObstacleSkin.CUSTOM_ID) },
                modifier = Modifier
                    .fillMaxWidth(0.5f)
                    .testTag("obstacle_card_custom_pipe")
            ) {
                PipeSkinSideBySidePreview(obstacle = customPipe, modifier = Modifier.fillMaxSize())
            }
        }
    }
}

@Composable
private fun BackgroundGridContent(
    columns: Int,
    appState: AppSettingsState,
    previewId: String,
    onSelectPreview: (String) -> Unit,
    onUploadBg: () -> Unit
) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        BackgroundSkin.builtIns.chunked(columns).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { bg ->
                    val bmp = remember(bg.resId) { BitmapLoader.loadDrawable(context, bg.resId) }
                    SkinGridCard(
                        name = bg.name,
                        isSelected = previewId == bg.id,
                        onClick = { onSelectPreview(bg.id) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("bg_card_${bg.id}")
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawImage(
                                image = bmp,
                                srcOffset = IntOffset.Zero,
                                srcSize = IntSize(bmp.width, bmp.height),
                                dstOffset = IntOffset.Zero,
                                dstSize = IntSize(size.width.roundToInt().coerceAtLeast(1), size.height.roundToInt().coerceAtLeast(1)),
                                filterQuality = FilterQuality.None
                            )
                        }
                    }
                }
                repeat(columns - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CustomUploadTile(
                title = "自定义背景",
                subtitle = "PNG · 推荐 2160×1920（9:8）\n最低建议 1080×960",
                onClick = onUploadBg,
                modifier = Modifier
                    .weight(1f)
                    .testTag("upload_custom_bg_button")
            )
            if (appState.customBgPath != null) {
                val customBg = BackgroundSkin.Custom(appState.customBgPath)
                SkinGridCard(
                    name = customBg.name,
                    isSelected = previewId == BackgroundSkin.CUSTOM_ID,
                    onClick = { onSelectPreview(BackgroundSkin.CUSTOM_ID) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("bg_card_custom_bg")
                ) {
                    PixelBackgroundBackdrop(
                        backgroundSkin = customBg,
                        modifier = Modifier.fillMaxSize(),
                        scrimAlpha = 0f
                    )
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }
        }

        if (previewId == BackgroundSkin.CUSTOM_ID && appState.customBgPath != null) {
            FlootBox(
                backgroundColor = FlootCard,
                borderColor = FlootBorderCard,
                borderWidth = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(modifier = Modifier.size(width = 88.dp, height = 64.dp)) {
                        PixelBackgroundBackdrop(
                            backgroundSkin = BackgroundSkin.Custom(appState.customBgPath),
                            modifier = Modifier.fillMaxSize(),
                            scrimAlpha = 0f
                        )
                    }
                    Text(
                        text = "自定义背景 · 预览",
                        color = FlootGoldAccent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun SkinGridCard(
    name: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    artContent: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .background(FlootCard)
            .border(1.dp, if (isSelected) FlootGoldAccent else FlootBorderCard)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(8.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .background(FlootSkinArtBg)
                    .clipToBounds()
                    .padding(4.dp),
                contentAlignment = Alignment.Center
            ) {
                artContent()
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = name,
                color = Color(0xFFF7EDD4),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp)
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp)
                .size(22.dp)
                .background(if (isSelected) FlootGoldAccent else Color(0xAA172033))
                .then(
                    if (isSelected) Modifier else Modifier.border(1.dp, Color(0x55FFFFFF))
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isSelected) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = "已选中",
                    tint = FlootBtnInk,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun CustomUploadTile(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 148.dp)
            .background(FlootCard)
            .border(1.dp, FlootBorderCard)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Upload,
                contentDescription = null,
                tint = FlootGoldAccent,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = title,
                color = Color(0xFFF7EDD4),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                color = Color(0xFFAAB8C4),
                fontSize = 11.sp,
                lineHeight = 15.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun CustomNicknameEditorCard(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    testTag: String
) {
    var draft by remember(value) { mutableStateOf(value) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(FlootControlBg)
            .border(1.dp, FlootBorderLight)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Text(
            text = label,
            color = FlootGold,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 44.dp)
                    .background(FlootInputBg)
                    .border(BorderStroke(1.dp, FlootBorderInput))
                    .padding(horizontal = 11.dp, vertical = 10.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (draft.isEmpty()) {
                    Text(
                        text = "先填写昵称，也可以稍后修改",
                        color = Color(0xFF91A1B0),
                        fontSize = 13.sp
                    )
                }
                BasicTextField(
                    value = draft,
                    onValueChange = { input ->
                        val trimmed = input.take(CharacterSkin.MAX_CUSTOM_NICKNAME_LENGTH)
                        draft = trimmed
                        onValueChange(trimmed)
                    },
                    singleLine = true,
                    textStyle = TextStyle(color = FlootInkBright, fontSize = 14.sp),
                    cursorBrush = SolidColor(FlootGold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(testTag)
                )
            }
            Text(
                text = "${draft.length}/8",
                color = Color(0xFFAAB8C4),
                fontSize = 11.sp
            )
        }
    }
}
