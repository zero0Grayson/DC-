package com.aistudio.nightpatrol.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.nightpatrol.R
import com.aistudio.nightpatrol.ui.theme.NightBorder
import com.aistudio.nightpatrol.ui.theme.NightBorderStrong
import com.aistudio.nightpatrol.ui.theme.NightCard
import com.aistudio.nightpatrol.ui.theme.NightControl
import com.aistudio.nightpatrol.ui.theme.NightGold
import com.aistudio.nightpatrol.ui.theme.NightGoldEdge
import com.aistudio.nightpatrol.ui.theme.NightGoldFill
import com.aistudio.nightpatrol.ui.theme.NightGoldFillPressed
import com.aistudio.nightpatrol.ui.theme.NightInkSecondary
import com.aistudio.nightpatrol.ui.theme.NightInkSubtle
import com.aistudio.nightpatrol.ui.theme.NightOnGold

/**
 * 统一的二级页面骨架：系统返回键处理 + 应用外壳 + 子页页头 + 可滚动内容区 + 可选吸底操作条。
 *
 * 所有「主菜单以外的页面」都走这一条路径，保证页头间距、内容最大宽度与底部留白一致。
 */
@Composable
fun FlootSubPageScaffold(
    backLabel: String,
    kicker: String,
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    backTestTag: String,
    onLogoClick: () -> Unit,
    modifier: Modifier = Modifier,
    maxWidth: Dp = 680.dp,
    contentPadding: PaddingValues = PaddingValues(top = 18.dp, bottom = 32.dp),
    bottomBar: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    BackHandler(onBack = onBack)

    FlootAppShell(onLogoClick = onLogoClick) {
        Column(
            modifier =
                modifier
                    .fillMaxSize()
                    .widthIn(max = maxWidth),
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(contentPadding),
            ) {
                FlootSubPageHeader(
                    backLabel = backLabel,
                    kicker = kicker,
                    title = title,
                    subtitle = subtitle,
                    onBack = onBack,
                    backTestTag = backTestTag,
                )
                content()
            }
            bottomBar?.invoke()
        }
    }
}

/**
 * 统一的内容分组卡片：NightCard 底 + 1dp 描边 + 统一内边距。
 * 设置分组、记录列表、昵称输入区等所有「一块一块」的容器都应使用它。
 */
@Composable
fun FlootSectionCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    backgroundColor: Color = NightCard,
    borderColor: Color = NightBorder,
    borderWidth: Dp = 1.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(14.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .background(backgroundColor)
                .border(borderWidth, borderColor)
                .padding(contentPadding),
        verticalArrangement = verticalArrangement,
    ) {
        if (title != null) {
            Text(
                text = title,
                color = NightGold,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.6.sp,
            )
        }
        content()
    }
}

/**
 * 统一的统计数字卡：图标（可选）+ 说明 + 金色大数字，居中排布。
 * 结算页与记录页的最高分卡片共用同一套视觉。
 */
@Composable
fun FlootStatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    valueFontSize: TextUnit = 34.sp,
) {
    Column(
        modifier =
            modifier
                .background(NightCard)
                .border(1.dp, NightBorder)
                .padding(horizontal = 14.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = NightGold,
                modifier = Modifier.size(20.dp),
            )
        }
        Text(
            text = label,
            color = NightInkSecondary,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            color = NightGold,
            fontSize = valueFontSize,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * 统一的开关胶囊：开启为金色实心，关闭为描边，保证 48dp 点击热区。
 */
@Composable
fun FlootToggleChip(
    isOn: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    onLabel: String = stringResource(R.string.settings_switch_on),
    offLabel: String = stringResource(R.string.settings_switch_off),
    testTag: String? = null,
) {
    Box(
        modifier =
            modifier
                .defaultMinSize(minWidth = 64.dp, minHeight = 48.dp)
                .clickable(role = Role.Switch, onClick = onToggle),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
                Modifier
                    .background(if (isOn) NightGoldFill else Color.Transparent)
                    .border(1.dp, if (isOn) NightGoldEdge else NightBorderStrong)
                    .padding(horizontal = 14.dp, vertical = 7.dp)
                    .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (isOn) onLabel else offLabel,
                color = if (isOn) NightOnGold else NightInkSubtle,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
            )
        }
    }
}

/**
 * 紧凑型主行动按钮（金色实心），用于分组内部的行内操作，如「上传」「恢复默认」。
 */
@Composable
fun FlootMiniButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    height: Dp = 40.dp,
    fontSize: TextUnit = 13.sp,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val background =
        when {
            !enabled -> NightBorder
            pressed -> NightGoldFillPressed
            else -> NightGoldFill
        }
    val contentColor = if (enabled) NightOnGold else NightInkSubtle
    val borderColor = if (enabled) NightGoldEdge else NightBorderStrong

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier =
            modifier
                .defaultMinSize(minHeight = height)
                .background(background)
                .border(1.dp, borderColor)
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                ).padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(5.dp))
        }
        Text(
            text = text,
            color = contentColor,
            fontSize = fontSize,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * 像素街机风滑块：方角滑槽 + 方角滑块，点击或拖动都能调值，与全局硬边描边语言一致。
 *
 * @param onValueChangeFinished called once a tap or drag settles, so callers can hold the value
 *   locally while the finger moves and persist it only once per gesture.
 */
@Composable
fun FlootSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    sliderRange: ClosedFloatingPointRange<Float> = 0f..1f,
    testTag: String? = null,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    val span = sliderRange.endInclusive - sliderRange.start
    val fraction =
        if (span > 0f) {
            ((value - sliderRange.start) / span).coerceIn(0f, 1f)
        } else {
            0f
        }
    // Read through holders so a new callback instance from recomposition neither goes stale nor
    // restarts the in-flight pointer gesture.
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentOnValueChangeFinished by rememberUpdatedState(onValueChangeFinished)

    fun valueAt(
        x: Float,
        width: Int,
    ): Float {
        if (width <= 0) return sliderRange.start
        val next = sliderRange.start + (x / width).coerceIn(0f, 1f) * span
        return next.coerceIn(sliderRange.start, sliderRange.endInclusive)
    }

    BoxWithConstraints(
        modifier =
            modifier
                .fillMaxWidth()
                .height(40.dp)
                .pointerInput(sliderRange) {
                    detectTapGestures { offset ->
                        currentOnValueChange(valueAt(offset.x, size.width))
                        currentOnValueChangeFinished?.invoke()
                    }
                }.pointerInput(sliderRange) {
                    detectDragGestures(
                        onDragEnd = { currentOnValueChangeFinished?.invoke() },
                        onDragCancel = { currentOnValueChangeFinished?.invoke() },
                    ) { change, _ ->
                        change.consume()
                        currentOnValueChange(valueAt(change.position.x, size.width))
                    }
                }.then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
                .semantics { progressBarRangeInfo = ProgressBarRangeInfo(fraction, sliderRange) },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .background(NightControl)
                    .border(1.dp, NightBorderStrong),
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth(fraction)
                        .fillMaxHeight()
                        .background(NightGoldFill),
            )
        }
        Box(
            modifier =
                Modifier
                    .offset(x = (maxWidth - ThumbSize) * fraction)
                    .size(ThumbSize)
                    .background(NightGoldFill)
                    .border(1.dp, NightGoldEdge),
        )
    }
}

private val ThumbSize = 18.dp

/**
 * 金色小标签：用于「已选择：XXX」这类状态说明，与正文描述行形成层次。
 */
@Composable
fun FlootTag(
    text: String,
    modifier: Modifier = Modifier,
    textColor: Color = NightGold,
    borderColor: Color = NightBorderStrong,
) {
    Box(
        modifier =
            modifier
                .border(1.dp, borderColor)
                .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
