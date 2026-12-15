package com.example.ui.components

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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.FlootBg
import com.example.ui.theme.FlootBorder
import com.example.ui.theme.FlootBorderLight
import com.example.ui.theme.FlootBtnInk
import com.example.ui.theme.FlootCard
import com.example.ui.theme.FlootCardAlt
import com.example.ui.theme.FlootControlBg
import com.example.ui.theme.FlootDivider
import com.example.ui.theme.FlootGold
import com.example.ui.theme.FlootGoldAccent
import com.example.ui.theme.FlootGoldBorder
import com.example.ui.theme.FlootGoldBtn
import com.example.ui.theme.FlootGoldBtnHover
import com.example.ui.theme.FlootGoldHighlight
import com.example.ui.theme.FlootGoldShadow
import com.example.ui.theme.FlootInkBright
import com.example.ui.theme.FlootInkDim
import com.example.ui.theme.FlootInkLight
import com.example.ui.theme.FlootShadow

@Composable
fun FlootAppShell(
    onLogoClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(FlootBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        FlootHeader(onLogoClick = onLogoClick)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = content
        )
    }
}

@Composable
fun FlootHeader(
    onLogoClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 760.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 74.dp)
                .clickable(role = Role.Button, onClick = onLogoClick)
                .padding(vertical = 10.dp, horizontal = 6.dp)
                .testTag("floot_header_logo"),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BatWingMark(modifier = Modifier.size(width = 26.dp, height = 14.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "夜巡模拟器",
                            color = FlootGoldHighlight.copy(alpha = 0.7f),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            fontSize = 20.sp,
                            letterSpacing = 1.sp,
                            modifier = Modifier.offset(x = (-0.5).dp, y = (-0.5).dp)
                        )
                        Text(
                            text = "夜巡模拟器",
                            color = FlootGoldShadow,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            fontSize = 20.sp,
                            letterSpacing = 1.sp,
                            modifier = Modifier.offset(x = 2.dp, y = 2.dp)
                        )
                        Text(
                            text = "夜巡模拟器",
                            color = FlootGold,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            fontSize = 20.sp,
                            letterSpacing = 1.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "NIGHT PATROL SIMULATOR",
                        color = Color(0xFFAAB6C5),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        letterSpacing = 1.5.sp
                    )
                }
                BatWingMark(modifier = Modifier.size(width = 26.dp, height = 14.dp))
            }
        }
        HorizontalDivider(color = FlootDivider, thickness = 1.dp)
    }
}

@Composable
private fun BatWingMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val sx = size.width / 64f
        val sy = size.height / 28f
        val offX = 2.dp.toPx()
        val offY = 2.dp.toPx()

        fun buildBatPath(dx: Float, dy: Float): Path = Path().apply {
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

        drawPath(path = buildBatPath(offX, offY), color = Color(0xFF6B402E))
        drawPath(path = buildBatPath(0f, 0f), color = FlootGold)
    }
}

@Composable
fun FlootBox(
    modifier: Modifier = Modifier,
    backgroundColor: Color = FlootCard,
    backgroundBrush: Brush? = null,
    borderColor: Color = FlootBorder,
    borderWidth: Dp = 1.dp,
    shadowOffset: Dp = 0.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val boxMod = modifier
        .let { m -> if (shadowOffset > 0.dp) m.padding(end = shadowOffset, bottom = shadowOffset) else m }
        .drawBehind {
            if (shadowOffset > 0.dp) {
                val off = shadowOffset.toPx()
                drawRect(
                    color = FlootShadow,
                    topLeft = Offset(off, off),
                    size = Size(size.width, size.height)
                )
            }
        }
        .let { m ->
            if (backgroundBrush != null) m.background(backgroundBrush) else m.background(backgroundColor)
        }
        .let { m ->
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
    enabled: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val shift = if (pressed && enabled) (-1).dp else 0.dp
    val bg = when {
        !enabled -> FlootControlBg
        pressed -> FlootGoldBtnHover
        else -> FlootGoldBtn
    }
    val fg = if (enabled) FlootBtnInk else FlootInkDim
    val borderCol = if (enabled) FlootGoldBorder else FlootBorder

    Box(
        modifier = modifier
            .padding(end = 4.dp, bottom = 4.dp)
            .drawBehind {
                val off = 4.dp.toPx()
                drawRect(
                    color = FlootShadow,
                    topLeft = Offset(off, off),
                    size = Size(size.width, size.height)
                )
            }
            .offset(x = shift, y = shift)
            .defaultMinSize(minHeight = height)
            .background(bg)
            .border(2.dp, borderCol)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(18.dp)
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
                textAlign = TextAlign.Center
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
    contentPadding: PaddingValues = PaddingValues(horizontal = 15.dp, vertical = 8.dp)
) {
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = height)
            .background(FlootCardAlt)
            .border(1.dp, FlootBorderLight)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = FlootInkLight,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(7.dp))
            }
            Text(
                text = text,
                color = FlootInkLight,
                fontSize = fontSize,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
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
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .clickable(role = Role.Button, onClick = onBack)
                .padding(vertical = 8.dp, horizontal = 2.dp)
                .testTag(backTestTag)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = backLabel,
                tint = Color(0xFFC3D0D8),
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = backLabel,
                color = Color(0xFFC3D0D8),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = kicker,
            color = FlootGoldAccent,
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            letterSpacing = 2.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = title,
            color = FlootInkBright,
            fontSize = 27.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            color = FlootInkDim,
            fontSize = 14.sp
        )
        Spacer(modifier = Modifier.height(20.dp))
    }
}
