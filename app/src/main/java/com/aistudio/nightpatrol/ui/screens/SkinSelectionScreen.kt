package com.aistudio.nightpatrol.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.nightpatrol.R
import com.aistudio.nightpatrol.media.CustomAssetSlot
import com.aistudio.nightpatrol.model.AppSettingsState
import com.aistudio.nightpatrol.model.BackgroundSkin
import com.aistudio.nightpatrol.model.CharacterSkin
import com.aistudio.nightpatrol.model.ObstacleSkin
import com.aistudio.nightpatrol.model.SkinCategory
import com.aistudio.nightpatrol.ui.components.AssetSourceSheet
import com.aistudio.nightpatrol.ui.components.CharacterPreviewBox
import com.aistudio.nightpatrol.ui.components.FlootBox
import com.aistudio.nightpatrol.ui.components.FlootPrimaryButton
import com.aistudio.nightpatrol.ui.components.FlootSecondaryButton
import com.aistudio.nightpatrol.ui.components.FlootSubPageScaffold
import com.aistudio.nightpatrol.ui.components.ImageValidationPreviewDialog
import com.aistudio.nightpatrol.ui.components.PipeSkinSideBySidePreview
import com.aistudio.nightpatrol.ui.components.PixelBackgroundBackdrop
import com.aistudio.nightpatrol.ui.components.displayName
import com.aistudio.nightpatrol.ui.components.title
import com.aistudio.nightpatrol.ui.theme.NightBorder
import com.aistudio.nightpatrol.ui.theme.NightBorderInput
import com.aistudio.nightpatrol.ui.theme.NightBorderStrong
import com.aistudio.nightpatrol.ui.theme.NightCard
import com.aistudio.nightpatrol.ui.theme.NightCardRaised
import com.aistudio.nightpatrol.ui.theme.NightControl
import com.aistudio.nightpatrol.ui.theme.NightGold
import com.aistudio.nightpatrol.ui.theme.NightGoldFrame
import com.aistudio.nightpatrol.ui.theme.NightInk
import com.aistudio.nightpatrol.ui.theme.NightInkFaint
import com.aistudio.nightpatrol.ui.theme.NightInkMuted
import com.aistudio.nightpatrol.ui.theme.NightInkSecondary
import com.aistudio.nightpatrol.ui.theme.NightInkStrong
import com.aistudio.nightpatrol.ui.theme.NightInkSubtle
import com.aistudio.nightpatrol.ui.theme.NightInput
import com.aistudio.nightpatrol.ui.theme.NightOnGold
import com.aistudio.nightpatrol.ui.theme.NightSurfaceDeep
import com.aistudio.nightpatrol.viewmodel.PendingImageUpload
import kotlinx.coroutines.flow.drop

/** Cross-fade length when the highlighted skin card changes. */
private const val SKIN_SELECT_TRANSITION_MS = 140

private const val GIF_MIME_TYPE = "image/gif"

/**
 * Mirrors [CustomAssetSlot.documentMimeTypes] for the system photo picker: the animated slot only
 * offers GIFs, while every still-image slot accepts whatever the import pipeline can decode.
 */
private fun CustomAssetSlot.photoPickerRequest(): PickVisualMediaRequest =
    PickVisualMediaRequest(
        if (requiresAnimation) {
            PickVisualMedia.SingleMimeType(GIF_MIME_TYPE)
        } else {
            PickVisualMedia.ImageOnly
        },
    )

@Composable
fun SkinSelectionScreen(
    category: SkinCategory,
    appState: AppSettingsState,
    pendingImageUpload: PendingImageUpload?,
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
    onBackToHome: () -> Unit,
) {
    // Keyed on the category only: appState changes on every preference write (for example while
    // typing a nickname), and re-keying on it would snap the preview back to the applied skin.
    var previewId by rememberSaveable(category) {
        mutableStateOf(
            when (category) {
                SkinCategory.VIGILANTE -> appState.selectedCharacterId
                SkinCategory.OBSTACLE -> appState.selectedObstacleId
                SkinCategory.BACKGROUND -> appState.selectedBackgroundId
            },
        )
    }

    // The slot is remembered across a configuration change, because the system picker runs in front
    // of this screen and can outlive it.
    var pendingSlotForPicker by rememberSaveable { mutableStateOf<CustomAssetSlot?>(null) }
    var sourceSheetVisible by rememberSaveable { mutableStateOf(false) }

    fun acceptPickedImage(uri: Uri?) {
        val slot = pendingSlotForPicker
        pendingSlotForPicker = null
        if (uri != null && slot != null) {
            onPickImage(uri, slot)
        }
    }

    // Gallery route: the system photo picker needs no storage permission and shows recent shots.
    val galleryLauncher =
        rememberLauncherForActivityResult(
            contract = PickVisualMedia(),
            onResult = ::acceptPickedImage,
        )

    // File route: the document picker reaches any folder, filtered to the formats the slot accepts.
    val documentLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument(),
            onResult = ::acceptPickedImage,
        )

    fun launchPicker(slot: CustomAssetSlot) {
        onPlayButtonSfx()
        pendingSlotForPicker = slot
        sourceSheetVisible = true
    }

    if (sourceSheetVisible) {
        val slot = pendingSlotForPicker
        AssetSourceSheet(
            onDismissRequest = { sourceSheetVisible = false },
            onPickFromGallery = {
                sourceSheetVisible = false
                slot?.let { galleryLauncher.launch(it.photoPickerRequest()) }
            },
            onPickFromFiles = {
                sourceSheetVisible = false
                slot?.let { documentLauncher.launch(it.documentMimeTypes) }
            },
        )
    }

    pendingImageUpload?.let { pending ->
        val slot = pending.slot
        val result = pending.result
        ImageValidationPreviewDialog(
            slot = slot,
            result = result,
            onConfirm = {
                onPlayButtonSfx()
                onConfirmImageUpload()
                previewId =
                    when (slot) {
                        CustomAssetSlot.CHARACTER_PNG -> {
                            CharacterSkin.CUSTOM_PNG_ID
                        }

                        CustomAssetSlot.CHARACTER_GIF -> {
                            CharacterSkin.CUSTOM_GIF_ID
                        }

                        CustomAssetSlot.PIPE_CAP, CustomAssetSlot.PIPE_BODY -> {
                            // Both halves must exist for the custom obstacle to be selectable. The
                            // half that was just confirmed counts as present, because the save is
                            // still in flight when this runs.
                            val hasCap =
                                appState.customPipeCapPath != null ||
                                    slot == CustomAssetSlot.PIPE_CAP
                            val hasBody =
                                appState.customPipeBodyPath != null ||
                                    slot == CustomAssetSlot.PIPE_BODY
                            if (hasCap && hasBody) ObstacleSkin.CUSTOM_ID else previewId
                        }

                        CustomAssetSlot.BACKGROUND_PNG -> {
                            BackgroundSkin.CUSTOM_ID
                        }

                        CustomAssetSlot.BGM_AUDIO -> {
                            previewId
                        }
                    }
            },
            onDismiss = {
                onPlayButtonSfx()
                onDismissImageUpload()
            },
        )
    }

    val defaultCustomPngName = stringResource(CharacterSkin.DEFAULT_CUSTOM_PNG_NAME)
    val defaultCustomGifName = stringResource(CharacterSkin.DEFAULT_CUSTOM_GIF_NAME)
    val previewName =
        when (category) {
            SkinCategory.VIGILANTE -> {
                when (previewId) {
                    CharacterSkin.CUSTOM_PNG_ID -> {
                        appState.customPngName.trim().ifEmpty { defaultCustomPngName }
                    }

                    CharacterSkin.CUSTOM_GIF_ID -> {
                        appState.customGifName.trim().ifEmpty { defaultCustomGifName }
                    }

                    else -> {
                        (
                            CharacterSkin.builtIns.find { it.id == previewId }
                                ?: CharacterSkin.builtIns.first()
                        ).displayName()
                    }
                }
            }

            SkinCategory.OBSTACLE -> {
                when (previewId) {
                    ObstacleSkin.CUSTOM_ID -> {
                        stringResource(R.string.skin_custom_obstacle_name)
                    }

                    else -> {
                        (
                            ObstacleSkin.builtIns.find { it.id == previewId }
                                ?: ObstacleSkin.builtIns.first()
                        ).displayName()
                    }
                }
            }

            SkinCategory.BACKGROUND -> {
                when (previewId) {
                    BackgroundSkin.CUSTOM_ID -> {
                        stringResource(R.string.skin_custom_background_name)
                    }

                    else -> {
                        (
                            BackgroundSkin.builtIns.find { it.id == previewId }
                                ?: BackgroundSkin.builtIns.first()
                        ).displayName()
                    }
                }
            }
        }

    val canConfirm =
        remember(category, previewId, appState) {
            when (category) {
                SkinCategory.VIGILANTE -> {
                    when (previewId) {
                        CharacterSkin.CUSTOM_PNG_ID -> appState.customPngPath != null
                        CharacterSkin.CUSTOM_GIF_ID -> appState.customGifPath != null
                        else -> true
                    }
                }

                SkinCategory.OBSTACLE -> {
                    when (previewId) {
                        ObstacleSkin.CUSTOM_ID -> {
                            appState.customPipeCapPath != null &&
                                appState.customPipeBodyPath != null
                        }

                        else -> {
                            true
                        }
                    }
                }

                SkinCategory.BACKGROUND -> {
                    when (previewId) {
                        BackgroundSkin.CUSTOM_ID -> appState.customBgPath != null
                        else -> true
                    }
                }
            }
        }

    val backAction = {
        onPlayButtonSfx()
        onBackToCategory()
    }

    FlootSubPageScaffold(
        backLabel = stringResource(R.string.skins_back_to_category),
        kicker = stringResource(R.string.skins_picker_kicker),
        title = stringResource(R.string.skins_picker_title, category.title()),
        subtitle = stringResource(R.string.skins_picker_subtitle),
        onBack = backAction,
        backTestTag = "skins_back_button",
        onLogoClick = {
            onPlayButtonSfx()
            onBackToHome()
        },
        contentPadding = PaddingValues(top = 18.dp, bottom = 18.dp),
        bottomBar = {
            SkinPreviewBar(
                previewName = previewName,
                canConfirm = canConfirm,
                onCancel = backAction,
                onConfirm = {
                    onPlayButtonSfx()
                    when (category) {
                        SkinCategory.VIGILANTE -> onApplyCharacter(previewId)
                        SkinCategory.OBSTACLE -> onApplyObstacle(previewId)
                        SkinCategory.BACKGROUND -> onApplyBackground(previewId)
                    }
                    onBackToCategory()
                },
            )
        },
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val columns =
                when {
                    maxWidth >= 620.dp -> 4
                    maxWidth >= 460.dp -> 3
                    else -> 2
                }

            when (category) {
                SkinCategory.VIGILANTE -> {
                    VigilanteGridContent(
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
                        onUploadGif = { launchPicker(CustomAssetSlot.CHARACTER_GIF) },
                    )
                }

                SkinCategory.OBSTACLE -> {
                    ObstacleGridContent(
                        columns = columns,
                        appState = appState,
                        previewId = previewId,
                        onSelectPreview = { id ->
                            onPlayButtonSfx()
                            previewId = id
                        },
                        onUploadCap = { launchPicker(CustomAssetSlot.PIPE_CAP) },
                        onUploadBody = { launchPicker(CustomAssetSlot.PIPE_BODY) },
                    )
                }

                SkinCategory.BACKGROUND -> {
                    BackgroundGridContent(
                        columns = columns,
                        appState = appState,
                        previewId = previewId,
                        onSelectPreview = { id ->
                            onPlayButtonSfx()
                            previewId = id
                        },
                        onUploadBg = { launchPicker(CustomAssetSlot.BACKGROUND_PNG) },
                    )
                }
            }
        }
    }
}

/**
 * 吸底预览操作条：左侧当前预览名称，右侧取消 / 确认。
 */
@Composable
private fun SkinPreviewBar(
    previewName: String,
    canConfirm: Boolean,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    Column {
        HorizontalDivider(color = NightBorder, thickness = 1.dp)
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .background(NightSurfaceDeep)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(R.string.skins_current_preview_label),
                    color = NightInkMuted,
                    fontSize = 10.sp,
                )
                Text(
                    text = previewName,
                    color = NightInkStrong,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            FlootSecondaryButton(
                text = stringResource(R.string.common_cancel),
                height = 44.dp,
                onClick = onCancel,
                modifier = Modifier.testTag("cancel_skin_preview"),
            )

            FlootPrimaryButton(
                text = stringResource(R.string.common_confirm_use),
                icon = Icons.Filled.Check,
                height = 44.dp,
                fontSize = 14.sp,
                enabled = canConfirm,
                onClick = onConfirm,
                modifier = Modifier.testTag("confirm_skin_apply"),
            )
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
    onUploadGif: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        CharacterSkin.builtIns.chunked(columns).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                rowItems.forEach { skin ->
                    SkinGridCard(
                        name = skin.displayName(),
                        isSelected = previewId == skin.id,
                        onClick = { onSelectPreview(skin.id) },
                        modifier =
                            Modifier
                                .weight(1f)
                                .testTag("char_card_${skin.id}"),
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
            label = stringResource(R.string.skins_picker_custom_static_nickname_label),
            value = appState.customPngName,
            onValueChange = onSaveCustomPngName,
            testTag = "custom_png_nickname_input",
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CustomUploadTile(
                title = stringResource(R.string.skins_picker_upload_static_title),
                subtitle = stringResource(R.string.skins_picker_upload_static_subtitle),
                onClick = onUploadPng,
                modifier =
                    Modifier
                        .weight(1f)
                        .testTag("upload_custom_png_button"),
            )
            if (appState.customPngPath != null) {
                val pngSkin =
                    CharacterSkin.CustomStaticPng(
                        name = appState.customPngName.trim(),
                        filePath = appState.customPngPath,
                    )
                SkinGridCard(
                    name = pngSkin.displayName(),
                    isSelected = previewId == CharacterSkin.CUSTOM_PNG_ID,
                    onClick = { onSelectPreview(CharacterSkin.CUSTOM_PNG_ID) },
                    modifier =
                        Modifier
                            .weight(1f)
                            .testTag("char_card_${CharacterSkin.CUSTOM_PNG_ID}"),
                ) {
                    CharacterPreviewBox(character = pngSkin, modifier = Modifier.fillMaxSize())
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }
        }

        // Custom dynamic GIF nickname + upload + preview card
        CustomNicknameEditorCard(
            label = stringResource(R.string.skins_picker_custom_gif_nickname_label),
            value = appState.customGifName,
            onValueChange = onSaveCustomGifName,
            testTag = "custom_gif_nickname_input",
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CustomUploadTile(
                title = stringResource(R.string.skins_picker_upload_gif_title),
                subtitle = stringResource(R.string.skins_picker_upload_gif_subtitle),
                onClick = onUploadGif,
                modifier =
                    Modifier
                        .weight(1f)
                        .testTag("upload_custom_gif_button"),
            )
            if (appState.customGifPath != null) {
                val gifSkin =
                    CharacterSkin.CustomDynamicGif(
                        name = appState.customGifName.trim(),
                        filePath = appState.customGifPath,
                    )
                SkinGridCard(
                    name = gifSkin.displayName(),
                    isSelected = previewId == CharacterSkin.CUSTOM_GIF_ID,
                    onClick = { onSelectPreview(CharacterSkin.CUSTOM_GIF_ID) },
                    modifier =
                        Modifier
                            .weight(1f)
                            .testTag("char_card_${CharacterSkin.CUSTOM_GIF_ID}"),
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
    onUploadBody: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ObstacleSkin.builtIns.chunked(columns).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                rowItems.forEach { obs ->
                    SkinGridCard(
                        name = obs.displayName(),
                        isSelected = previewId == obs.id,
                        onClick = { onSelectPreview(obs.id) },
                        modifier =
                            Modifier
                                .weight(1f)
                                .testTag("obstacle_card_${obs.id}"),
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
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val uploadedLabel = stringResource(R.string.common_uploaded)
            val notUploadedLabel = stringResource(R.string.common_not_uploaded)
            val capStatus =
                if (appState.customPipeCapPath !=
                    null
                ) {
                    uploadedLabel
                } else {
                    notUploadedLabel
                }
            val bodyStatus =
                if (appState.customPipeBodyPath !=
                    null
                ) {
                    uploadedLabel
                } else {
                    notUploadedLabel
                }
            CustomUploadTile(
                title = stringResource(R.string.skins_picker_upload_pipe_cap_title),
                subtitle =
                    stringResource(
                        R.string.skins_picker_upload_pipe_cap_subtitle,
                        capStatus,
                    ),
                onClick = onUploadCap,
                modifier =
                    Modifier
                        .weight(1f)
                        .testTag("upload_custom_pipe_cap_button"),
            )
            CustomUploadTile(
                title = stringResource(R.string.skins_picker_upload_pipe_body_title),
                subtitle =
                    stringResource(
                        R.string.skins_picker_upload_pipe_body_subtitle,
                        bodyStatus,
                    ),
                onClick = onUploadBody,
                modifier =
                    Modifier
                        .weight(1f)
                        .testTag("upload_custom_pipe_body_button"),
            )
        }

        if (appState.customPipeCapPath != null && appState.customPipeBodyPath != null) {
            val customPipe =
                ObstacleSkin.Custom(
                    appState.customPipeCapPath,
                    appState.customPipeBodyPath,
                )
            SkinGridCard(
                name = customPipe.displayName(),
                isSelected = previewId == ObstacleSkin.CUSTOM_ID,
                onClick = { onSelectPreview(ObstacleSkin.CUSTOM_ID) },
                modifier =
                    Modifier
                        .fillMaxWidth(0.5f)
                        .testTag("obstacle_card_custom_pipe"),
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
    onUploadBg: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        BackgroundSkin.builtIns.chunked(columns).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                rowItems.forEach { bg ->
                    SkinGridCard(
                        name = bg.displayName(),
                        isSelected = previewId == bg.id,
                        onClick = { onSelectPreview(bg.id) },
                        modifier =
                            Modifier
                                .weight(1f)
                                .testTag("bg_card_${bg.id}"),
                    ) {
                        PixelBackgroundBackdrop(
                            backgroundSkin = bg,
                            modifier = Modifier.fillMaxSize(),
                            scrimAlpha = 0f,
                        )
                    }
                }
                repeat(columns - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CustomUploadTile(
                title = stringResource(R.string.skin_custom_background_name),
                subtitle = stringResource(R.string.skins_picker_upload_background_subtitle),
                onClick = onUploadBg,
                modifier =
                    Modifier
                        .weight(1f)
                        .testTag("upload_custom_bg_button"),
            )
            if (appState.customBgPath != null) {
                val customBg = BackgroundSkin.Custom(appState.customBgPath)
                SkinGridCard(
                    name = customBg.displayName(),
                    isSelected = previewId == BackgroundSkin.CUSTOM_ID,
                    onClick = { onSelectPreview(BackgroundSkin.CUSTOM_ID) },
                    modifier =
                        Modifier
                            .weight(1f)
                            .testTag("bg_card_custom_bg"),
                ) {
                    PixelBackgroundBackdrop(
                        backgroundSkin = customBg,
                        modifier = Modifier.fillMaxSize(),
                        scrimAlpha = 0f,
                    )
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }
        }

        if (previewId == BackgroundSkin.CUSTOM_ID && appState.customBgPath != null) {
            FlootBox(
                backgroundColor = NightCard,
                borderColor = NightBorder,
                borderWidth = 1.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(modifier = Modifier.size(width = 88.dp, height = 64.dp)) {
                        PixelBackgroundBackdrop(
                            backgroundSkin = BackgroundSkin.Custom(appState.customBgPath),
                            modifier = Modifier.fillMaxSize(),
                            scrimAlpha = 0f,
                        )
                    }
                    Text(
                        text = stringResource(R.string.skins_picker_background_preview_label),
                        color = NightGold,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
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
    artContent: @Composable () -> Unit,
) {
    val backgroundColor by
        animateColorAsState(
            targetValue = if (isSelected) NightCardRaised else NightCard,
            animationSpec = tween(SKIN_SELECT_TRANSITION_MS),
            label = "skinCardBackground",
        )
    val borderColor by
        animateColorAsState(
            targetValue = if (isSelected) NightGoldFrame else NightBorder,
            animationSpec = tween(SKIN_SELECT_TRANSITION_MS),
            label = "skinCardBorder",
        )
    val badgeColor by
        animateColorAsState(
            targetValue = if (isSelected) NightGold else NightInput,
            animationSpec = tween(SKIN_SELECT_TRANSITION_MS),
            label = "skinCardBadge",
        )
    Box(
        modifier =
            modifier
                .background(backgroundColor)
                .border(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = borderColor,
                ).clickable(role = Role.Button, onClick = onClick)
                .padding(if (isSelected) 7.dp else 8.dp),
    ) {
        Column {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .background(NightControl)
                        .clipToBounds()
                        .padding(4.dp),
                contentAlignment = Alignment.Center,
            ) {
                artContent()
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = name,
                color = NightInkStrong,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp),
            )
        }

        Box(
            modifier =
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(22.dp)
                    .background(badgeColor)
                    .then(
                        if (isSelected) Modifier else Modifier.border(1.dp, NightBorder),
                    ),
            contentAlignment = Alignment.Center,
        ) {
            if (isSelected) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription =
                        stringResource(
                            R.string.skins_card_selected_content_description,
                        ),
                    tint = NightOnGold,
                    modifier = Modifier.size(14.dp),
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
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .defaultMinSize(minHeight = 148.dp)
                .background(NightCard)
                .border(1.dp, NightBorder)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Upload,
                contentDescription = null,
                tint = NightGold,
                modifier = Modifier.size(24.dp),
            )
            Text(
                text = title,
                color = NightInkStrong,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Text(
                text = subtitle,
                color = NightInkSubtle,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * Caps the nickname at [CharacterSkin.MAX_CUSTOM_NICKNAME_LENGTH] characters before the edit lands
 * in the field, so the stored value and the visible value can never drift apart.
 */
private val NicknameInputTransformation =
    InputTransformation {
        if (length > CharacterSkin.MAX_CUSTOM_NICKNAME_LENGTH) {
            replace(CharacterSkin.MAX_CUSTOM_NICKNAME_LENGTH, length, "")
        }
    }

@Composable
private fun CustomNicknameEditorCard(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    testTag: String,
) {
    val state = rememberTextFieldState(initialText = value)
    // The stored nickname is adopted until the user starts typing. After that the field owns the
    // text: every keystroke is persisted asynchronously, and an earlier write can echo back after
    // a later one, which would otherwise drop characters.
    var userTyped by remember { mutableStateOf(false) }
    val storedName = rememberUpdatedState(value)

    LaunchedEffect(value) {
        if (!userTyped && state.text.toString() != value) {
            state.setTextAndPlaceCursorAtEnd(value)
        }
    }

    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }
            // The text the field was created with is not a change the user made.
            .drop(1)
            .collect { text ->
                if (text == storedName.value) return@collect
                userTyped = true
                onValueChange(text)
            }
    }

    val text = state.text
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(NightControl)
                .border(1.dp, NightBorderStrong)
                .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Text(
            text = label,
            color = NightGold,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier =
                    Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 44.dp)
                        .background(NightInput)
                        .border(BorderStroke(1.dp, NightBorderInput))
                        .padding(horizontal = 11.dp, vertical = 10.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (text.isEmpty()) {
                    Text(
                        text = stringResource(R.string.skins_picker_nickname_placeholder),
                        color = NightInkFaint,
                        fontSize = 13.sp,
                    )
                }
                BasicTextField(
                    state = state,
                    inputTransformation = NicknameInputTransformation,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    textStyle = TextStyle(color = NightInk, fontSize = 14.sp),
                    cursorBrush = SolidColor(NightGold),
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .testTag(testTag),
                )
            }
            Text(
                text = "${text.length}/${CharacterSkin.MAX_CUSTOM_NICKNAME_LENGTH}",
                color = NightInkSubtle,
                fontSize = 11.sp,
            )
        }
    }
}
