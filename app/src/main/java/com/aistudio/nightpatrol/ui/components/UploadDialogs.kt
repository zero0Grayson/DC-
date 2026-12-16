package com.aistudio.nightpatrol.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.nightpatrol.R
import com.aistudio.nightpatrol.media.AudioValidationResult
import com.aistudio.nightpatrol.media.CustomAssetSlot
import com.aistudio.nightpatrol.media.ImageValidationResult
import com.aistudio.nightpatrol.ui.theme.NightBg
import com.aistudio.nightpatrol.ui.theme.NightBorder
import com.aistudio.nightpatrol.ui.theme.NightBorderStrong
import com.aistudio.nightpatrol.ui.theme.NightCard
import com.aistudio.nightpatrol.ui.theme.NightControl
import com.aistudio.nightpatrol.ui.theme.NightDanger
import com.aistudio.nightpatrol.ui.theme.NightGold
import com.aistudio.nightpatrol.ui.theme.NightInk
import com.aistudio.nightpatrol.ui.theme.NightInkSecondary
import com.aistudio.nightpatrol.ui.theme.NightWarnSurface

private const val PREVIEW_BOX_SIZE_DP = 150

@Composable
fun ImageValidationPreviewDialog(
    slot: CustomAssetSlot,
    result: ImageValidationResult,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val isInvalid = result is ImageValidationResult.Invalid
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NightCard,
        title = {
            Text(
                text =
                    if (isInvalid) {
                        stringResource(R.string.asset_validation_failed_title)
                    } else {
                        stringResource(
                            R.string.asset_preview_confirm_title,
                            stringResource(slot.titleRes),
                        )
                    },
                color = if (isInvalid) NightDanger else NightGold,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                when (result) {
                    is ImageValidationResult.ValidPng -> {
                        ValidImagePreview(
                            width = result.width,
                            height = result.height,
                            ratioText = result.ratioText,
                            conversionNote = result.conversionNote,
                            warningMessage = result.warningMessage,
                        ) {
                            PixelSquareBitmap(
                                bitmap = result.bitmap,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }

                    is ImageValidationResult.ValidGif -> {
                        ValidImagePreview(
                            width = result.width,
                            height = result.height,
                            ratioText = result.ratioText,
                            footer = {
                                Text(
                                    text =
                                        pluralStringResource(
                                            R.plurals.asset_preview_gif_frames,
                                            result.decoded.frames.size,
                                            result.decoded.frames.size,
                                            result.decoded.totalDurationMs,
                                        ),
                                    color = NightInkSecondary,
                                    fontSize = 12.sp,
                                )
                            },
                        ) {
                            AnimatedGifCanvas(
                                decodedGif = result.decoded,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }

                    is ImageValidationResult.Invalid -> {
                        InvalidAssetMessage(
                            detectedSize =
                                result.actualWidth?.let { width ->
                                    stringResource(
                                        R.string.asset_preview_detected_size,
                                        width,
                                        result.actualHeight ?: 0,
                                        result.actualRatio
                                            ?: stringResource(R.string.common_unknown),
                                    )
                                },
                            errorMessage = result.errorMessage,
                            suggestion = result.suggestion,
                            keptMessage =
                                stringResource(
                                    R.string.asset_preview_existing_assets_kept,
                                ),
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (isInvalid) {
                Button(
                    onClick = onDismiss,
                    colors = dialogButtonColors(),
                ) {
                    Text(stringResource(R.string.common_got_it), fontWeight = FontWeight.Bold)
                }
            } else {
                Button(
                    onClick = onConfirm,
                    modifier = Modifier.testTag("confirm_upload_button"),
                    colors = dialogButtonColors(),
                ) {
                    Text(
                        text = stringResource(R.string.asset_confirm_replace_button),
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        },
        dismissButton = {
            if (!isInvalid) {
                OutlinedButton(onClick = onDismiss, border = BorderStroke(1.dp, NightBorder)) {
                    Text(stringResource(R.string.common_cancel), color = NightInk)
                }
            }
        },
    )
}

@Composable
private fun ValidImagePreview(
    width: Int,
    height: Int,
    ratioText: String,
    conversionNote: String? = null,
    warningMessage: String? = null,
    footer: (@Composable () -> Unit)? = null,
    preview: @Composable () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .size(PREVIEW_BOX_SIZE_DP.dp)
                .background(NightBg, RoundedCornerShape(8.dp))
                .border(1.dp, NightBorder, RoundedCornerShape(8.dp))
                .padding(8.dp),
        contentAlignment = Alignment.Center,
    ) {
        preview()
    }
    Spacer(modifier = Modifier.height(10.dp))
    Text(
        text =
            stringResource(
                R.string.asset_preview_actual_size_and_ratio,
                width,
                height,
                ratioText,
            ),
        color = NightInk,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
    )
    footer?.invoke()
    if (conversionNote != null) {
        Spacer(modifier = Modifier.height(8.dp))
        Surface(
            color = NightControl,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, NightBorderStrong),
        ) {
            Text(
                text = conversionNote,
                color = NightGold,
                fontSize = 12.sp,
                modifier =
                    Modifier
                        .padding(10.dp)
                        .testTag("asset_conversion_note"),
            )
        }
    }
    if (warningMessage != null) {
        Spacer(modifier = Modifier.height(8.dp))
        Surface(
            color = NightWarnSurface,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, NightGold),
        ) {
            Text(
                text = warningMessage,
                color = NightGold,
                fontSize = 12.sp,
                modifier = Modifier.padding(10.dp),
            )
        }
    }
}

@Composable
private fun InvalidAssetMessage(
    detectedSize: String?,
    errorMessage: String,
    suggestion: String,
    keptMessage: String,
) {
    if (detectedSize != null) {
        Text(
            text = detectedSize,
            color = NightInk,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(modifier = Modifier.height(8.dp))
    }
    Text(text = errorMessage, color = NightDanger, fontSize = 13.sp)
    Spacer(modifier = Modifier.height(8.dp))
    Text(
        text = stringResource(R.string.asset_preview_suggestion, suggestion),
        color = NightInkSecondary,
        fontSize = 12.sp,
    )
    Spacer(modifier = Modifier.height(8.dp))
    Text(text = keptMessage, color = NightGold, fontSize = 12.sp)
}

@Composable
fun AudioValidationPreviewDialog(
    result: AudioValidationResult,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    confirmTitle: String? = null,
) {
    val isValid = result is AudioValidationResult.Valid
    val dialogTitle = confirmTitle ?: stringResource(R.string.asset_audio_confirm_title_default)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NightCard,
        title = {
            Text(
                text =
                    if (isValid) {
                        dialogTitle
                    } else {
                        stringResource(R.string.asset_audio_validation_failed_title)
                    },
                color = if (isValid) NightGold else NightDanger,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                when (result) {
                    is AudioValidationResult.Valid -> {
                        Text(
                            text = stringResource(R.string.asset_audio_file_name, result.fileName),
                            color = NightInk,
                            fontSize = 14.sp,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text =
                                stringResource(
                                    R.string.asset_audio_format_and_duration,
                                    result.extension.uppercase(),
                                    formatDuration(result.durationMs),
                                ),
                            color = NightGold,
                            fontSize = 13.sp,
                        )
                        result.formatNote?.let { note ->
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                color = NightControl,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, NightBorderStrong),
                            ) {
                                Text(
                                    text = note,
                                    color = NightGold,
                                    fontSize = 12.sp,
                                    modifier =
                                        Modifier
                                            .padding(10.dp)
                                            .testTag("audio_format_note"),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.asset_audio_confirm_hint_short),
                            color = NightInkSecondary,
                            fontSize = 12.sp,
                        )
                    }

                    is AudioValidationResult.Invalid -> {
                        InvalidAssetMessage(
                            detectedSize = null,
                            errorMessage = result.errorMessage,
                            suggestion = result.suggestion,
                            keptMessage = stringResource(R.string.asset_audio_existing_kept_short),
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (isValid) {
                Button(
                    onClick = onConfirm,
                    modifier = Modifier.testTag("confirm_audio_upload_button"),
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = NightGold,
                            contentColor = NightBg,
                        ),
                ) {
                    Text(stringResource(R.string.common_confirm_use), fontWeight = FontWeight.Bold)
                }
            } else {
                Button(
                    onClick = onDismiss,
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = NightGold,
                            contentColor = NightBg,
                        ),
                ) {
                    Text(stringResource(R.string.common_got_it), fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            if (isValid) {
                OutlinedButton(onClick = onDismiss, border = BorderStroke(1.dp, NightBorder)) {
                    Text(stringResource(R.string.common_cancel), color = NightInk)
                }
            }
        },
    )
}

@Composable
private fun dialogButtonColors(): ButtonColors =
    ButtonDefaults.buttonColors(
        containerColor = NightGold,
        contentColor = NightBg,
    )

@Composable
private fun formatDuration(durationMs: Long): String {
    val totalSeconds = durationMs / 1000f
    if (totalSeconds >= SHORT_CLIP_THRESHOLD_SECONDS) {
        val wholeSeconds = durationMs / 1000
        return stringResource(
            R.string.asset_audio_duration_format,
            wholeSeconds / 60,
            wholeSeconds % 60,
        )
    }
    return stringResource(
        R.string.asset_audio_duration_seconds_short,
        String.format(LocalConfiguration.current.locales[0], "%.1f", totalSeconds),
    )
}

private const val SHORT_CLIP_THRESHOLD_SECONDS = 10f
