package com.aistudio.nightpatrol.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.nightpatrol.R
import com.aistudio.nightpatrol.ui.theme.NightBorder
import com.aistudio.nightpatrol.ui.theme.NightCard
import com.aistudio.nightpatrol.ui.theme.NightGold
import com.aistudio.nightpatrol.ui.theme.NightInk
import com.aistudio.nightpatrol.ui.theme.NightInkStrong
import com.aistudio.nightpatrol.ui.theme.NightInkSubtle
import kotlinx.coroutines.launch

private val SHEET_SCRIM = Color.Black.copy(alpha = 0.6f)
private val SOURCE_ROW_MIN_HEIGHT = 62.dp
private val SOURCE_ICON_SIZE = 22.dp

/**
 * Asks where an image asset should be imported from before any system UI opens.
 *
 * Two routes exist because they solve different problems: the system photo picker is the shortest
 * path to a picture that is already in the gallery, while the document picker can reach any folder
 * (Downloads, cloud storage, a project folder on the SD card) and keeps an exact file filter. The
 * sheet hides itself first and only then starts the picker, so the user never sees the system UI
 * slide in behind a still-visible sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssetSourceSheet(
    onDismissRequest: () -> Unit,
    onPickFromGallery: () -> Unit,
    onPickFromFiles: () -> Unit,
) {
    val sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden)
    val scope = rememberCoroutineScope()

    fun hideThenLaunch(launch: () -> Unit) {
        scope.launch { sheetState.hide() }.invokeOnCompletion { launch() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = NightCard,
        contentColor = NightInk,
        scrimColor = SHEET_SCRIM,
        shape = RectangleShape,
        tonalElevation = 0.dp,
        dragHandle = { SheetDragHandle() },
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .testTag("asset_source_sheet")
                    .padding(bottom = 10.dp),
        ) {
            Text(
                text = stringResource(R.string.asset_source_sheet_title),
                color = NightInkStrong,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.asset_source_sheet_subtitle),
                color = NightInkSubtle,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            Spacer(modifier = Modifier.height(12.dp))

            SourceRow(
                icon = Icons.Filled.PhotoLibrary,
                title = stringResource(R.string.asset_source_gallery_title),
                subtitle = stringResource(R.string.asset_source_gallery_subtitle),
                testTag = "asset_source_gallery",
                onClick = { hideThenLaunch(onPickFromGallery) },
            )
            HorizontalDivider(color = NightBorder, thickness = 1.dp)
            SourceRow(
                icon = Icons.Filled.Folder,
                title = stringResource(R.string.asset_source_files_title),
                subtitle = stringResource(R.string.asset_source_files_subtitle),
                testTag = "asset_source_files",
                onClick = { hideThenLaunch(onPickFromFiles) },
            )
            HorizontalDivider(color = NightBorder, thickness = 1.dp)

            Spacer(modifier = Modifier.height(14.dp))
            FlootSecondaryButton(
                text = stringResource(R.string.asset_source_cancel),
                height = 46.dp,
                onClick = onDismissRequest,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .testTag("asset_source_cancel"),
            )
        }
    }
}

@Composable
private fun SourceRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = SOURCE_ROW_MIN_HEIGHT)
                .clickable(role = Role.Button, onClick = onClick)
                .testTag(testTag)
                .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = NightGold,
            modifier = Modifier.size(SOURCE_ICON_SIZE),
        )
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = title,
                color = NightInkStrong,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = subtitle,
                color = NightInkSubtle,
                fontSize = 11.sp,
                lineHeight = 15.sp,
            )
        }
    }
}

@Composable
private fun SheetDragHandle() {
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
                Modifier
                    .size(width = 38.dp, height = 3.dp)
                    .background(NightBorder),
        )
    }
}
