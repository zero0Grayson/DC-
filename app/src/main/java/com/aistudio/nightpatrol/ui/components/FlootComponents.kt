package com.aistudio.nightpatrol.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.nightpatrol.R
import com.aistudio.nightpatrol.ui.theme.NightBg
import com.aistudio.nightpatrol.ui.theme.NightBorder
import com.aistudio.nightpatrol.ui.theme.NightBorderStrong
import com.aistudio.nightpatrol.ui.theme.NightCard
import com.aistudio.nightpatrol.ui.theme.NightCardRaised
import com.aistudio.nightpatrol.ui.theme.NightControl
import com.aistudio.nightpatrol.ui.theme.NightDivider
import com.aistudio.nightpatrol.ui.theme.NightGold
import com.aistudio.nightpatrol.ui.theme.NightGoldEdge
import com.aistudio.nightpatrol.ui.theme.NightGoldFill
import com.aistudio.nightpatrol.ui.theme.NightGoldFillPressed
import com.aistudio.nightpatrol.ui.theme.NightInk
import com.aistudio.nightpatrol.ui.theme.NightInkBody
import com.aistudio.nightpatrol.ui.theme.NightInkMuted
import com.aistudio.nightpatrol.ui.theme.NightInkSubtle
import com.aistudio.nightpatrol.ui.theme.NightLogoHighlight
import com.aistudio.nightpatrol.ui.theme.NightLogoShadow
import com.aistudio.nightpatrol.ui.theme.NightOnGold
import com.aistudio.nightpatrol.ui.theme.NightShadow

/** Press feedback duration shared by every Floot button so the whole app depresses in sync. */
internal const val FLOOT_PRESS_ANIMATION_MS = 70

@Composable
fun FlootAppShell(
    onLogoClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(NightBg)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        FlootHeader(onLogoClick = onLogoClick)
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = content,
        )
    }
}

@Composable
fun FlootHeader(
    onLogoClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 74.dp)
                    .clickable(role = Role.Button, onClick = onLogoClick)
                    .padding(vertical = 10.dp, horizontal = 6.dp)
                    .testTag("floot_header_logo"),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                BatWingMark(modifier = Modifier.size(width = 26.dp, height = 14.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(R.string.app_name),
                            color = NightLogoHighlight.copy(alpha = 0.7f),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            fontSize = 20.sp,
                            letterSpacing = 1.sp,
                            modifier = Modifier.offset(x = (-0.5).dp, y = (-0.5).dp),
                        )
                        Text(
                            text = stringResource(R.string.app_name),
                            color = NightLogoShadow,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            fontSize = 20.sp,
                            letterSpacing = 1.sp,
                            modifier = Modifier.offset(x = 2.dp, y = 2.dp),
                        )
                        Text(
                            text = stringResource(R.string.app_name),
                            color = NightGold,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            fontSize = 20.sp,
                            letterSpacing = 1.sp,
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.home_logo_subtitle),
                        color = NightInkSubtle,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        letterSpacing = 1.5.sp,
                    )
                }
                BatWingMark(modifier = Modifier.size(width = 26.dp, height = 14.dp))
            }
        }
        HorizontalDivider(color = NightDivider, thickness = 1.dp)
    }
}

@Composable
private fun BatWingMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val sx = size.width / 64f
        val sy = size.height / 28f
        val offX = 2.dp.toPx()
        val offY = 2.dp.toPx()

        fun buildBatPath(
            dx: Float,
            dy: Float,
        ): Path =
            Path().apply {
                moveTo(2f * sx + dx, 5f * sy + dy)
                lineTo(12f * sx + dx, 10f * sy + dy)
                lineTo(18f * sx + dx, 2f * sy + dy)
                lineTo(26f * sx + dx, 12f * sy + dy)
                quadraticTo(32f * sx + dx, 17f * sy + dy, 38f * sx + dx, 12f * sy + dy)
                lineTo(46f * sx + dx, 2f * sy + dy)
                lineTo(52f * sx + dx, 10f * sy + dy)
                lineTo(62f * sx + dx, 5f * sy + dy)
                lineTo(57f * sx + dx, 25f * sy + dy)
                lineTo(43f * sx + dx, 20f * sy + dy)
                lineTo(32f * sx + dx, 26f * sy + dy)
                lineTo(21f * sx + dx, 20f * sy + dy)
                lineTo(7f * sx + dx, 25f * sy + dy)
                close()
            }

        drawPath(path = buildBatPath(offX, offY), color = NightLogoShadow)
        drawPath(path = buildBatPath(0f, 0f), color = NightGold)
    }
}

@Composable
fun FlootBox(
    modifier: Modifier = Modifier,
    backgroundColor: Color = NightCard,
    backgroundBrush: Brush? = null,
    borderColor: Color = NightBorder,
    borderWidth: Dp = 1.dp,
    shadowOffset: Dp = 0.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val boxMod =
        modifier
            .let { m ->
                if (shadowOffset >
                    0.dp
                ) {
                    m.padding(end = shadowOffset, bottom = shadowOffset)
                } else {
                    m
                }
            }.drawBehind {
                if (shadowOffset > 0.dp) {
                    val off = shadowOffset.toPx()
                    drawRect(
                        color = NightShadow,
                        topLeft = Offset(off, off),
                        size = Size(size.width, size.height),
                    )
                }
            }.let { m ->
                if (backgroundBrush !=
                    null
                ) {
                    m.background(backgroundBrush)
                } else {
                    m.background(backgroundColor)
                }
            }.let { m ->
                if (borderWidth > 0.dp) m.border(BorderStroke(borderWidth, borderColor)) else m
            }

    Box(modifier = boxMod, content = content)
}

@Composable
fun FlootPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    height: Dp = 56.dp,
    fontSize: TextUnit = 17.sp,
    enabled: Boolean = true,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val shift by
        animateDpAsState(
            targetValue = if (pressed && enabled) (-1).dp else 0.dp,
            animationSpec = tween(FLOOT_PRESS_ANIMATION_MS),
            label = "primaryButtonShift",
        )
    val bg =
        when {
            !enabled -> NightControl
            pressed -> NightGoldFillPressed
            else -> NightGoldFill
        }
    val fg = if (enabled) NightOnGold else NightInkMuted
    val borderCol = if (enabled) NightGoldEdge else NightBorder

    Box(
        modifier =
            modifier
                .padding(end = 4.dp, bottom = 4.dp)
                .drawBehind {
                    val off = 4.dp.toPx()
                    drawRect(
                        color = NightShadow,
                        topLeft = Offset(off, off),
                        size = Size(size.width, size.height),
                    )
                }.offset { IntOffset(shift.roundToPx(), shift.roundToPx()) }
                .defaultMinSize(minHeight = height)
                .background(bg)
                .border(2.dp, borderCol)
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                ).padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                color = fg,
                fontSize = fontSize,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun FlootSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    height: Dp = 48.dp,
    fontSize: TextUnit = 14.sp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 15.dp, vertical = 8.dp),
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val shift by
        animateDpAsState(
            targetValue = if (pressed) (-1).dp else 0.dp,
            animationSpec = tween(FLOOT_PRESS_ANIMATION_MS),
            label = "secondaryButtonShift",
        )

    Box(
        modifier =
            modifier
                .padding(end = 4.dp, bottom = 4.dp)
                .drawBehind {
                    val off = 4.dp.toPx()
                    drawRect(
                        color = NightShadow,
                        topLeft = Offset(off, off),
                        size = Size(size.width, size.height),
                    )
                }.offset { IntOffset(shift.roundToPx(), shift.roundToPx()) }
                .defaultMinSize(minHeight = height)
                .background(if (pressed) NightControl else NightCardRaised)
                .border(1.dp, NightBorderStrong)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                ).padding(contentPadding),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = NightInk,
                    modifier = Modifier.size(17.dp),
                )
                Spacer(modifier = Modifier.width(7.dp))
            }
            Text(
                text = text,
                color = NightInk,
                fontSize = fontSize,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun FlootSubPageHeader(
    backLabel: String,
    kicker: String,
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    backTestTag: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier =
                Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .clickable(role = Role.Button, onClick = onBack)
                    .padding(vertical = 8.dp, horizontal = 2.dp)
                    .testTag(backTestTag),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = backLabel,
                tint = NightInkBody,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = backLabel,
                color = NightInkBody,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = kicker,
            color = NightGold,
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            letterSpacing = 2.sp,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = title,
            color = NightInk,
            fontSize = 27.sp,
            fontWeight = FontWeight.ExtraBold,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            color = NightInkMuted,
            fontSize = 14.sp,
        )
        Spacer(modifier = Modifier.height(20.dp))
    }
}
