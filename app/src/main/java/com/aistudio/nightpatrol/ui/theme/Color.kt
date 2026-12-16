package com.aistudio.nightpatrol.ui.theme

import androidx.compose.ui.graphics.Color

// ---------------------------------------------------------------------------
// 夜巡模拟器 · 颜色 token
//
// 分四层，任何容器只用相邻两层，不允许跨级：
//   1. Surface  表面阶梯 —— 屏幕底 → 次级底 → 面板 → 抬升卡 → 控件底 → 输入框 → 预览槽
//   2. Line     描边       —— 装饰分隔 / 控件描边 / 输入描边 / 强描边
//   3. Gold     金色       —— 填充、按下、文字、外框、柔光
//   4. Ink      文字       —— 主文字 → 次文字 → 弱文字 → 极弱文字
// 另有两组场景色（Hero 夜空、远处城市剪影）与语义色（危险）。
//
// 命名规则：Night<Role>，不带具体用途前缀；同一角色只允许一个 token。
// 数值与 floot 原型一致，接近重复的取色已合并（见文末说明）。
// ---------------------------------------------------------------------------

// ---------------------------------------------------------------------------
// 1. Surface — 表面阶梯
// ---------------------------------------------------------------------------

/** 屏幕底色，最暗的一层。 */
val NightBg = Color(0xFF101A29)

/** 次级底：底部预览条、内嵌凹槽这类贴在屏幕底上的条带。 */
val NightSurfaceDeep = Color(0xFF111E2F)

/** 面板：Hero 外框内、设置分组这类大块容器。 */
val NightSurface = Color(0xFF1C2A3B)

/** 卡片：列表项与中号容器。 */
val NightCard = Color(0xFF1D2C3E)

/** 抬升卡：卡片里的次级块（说明行、统计块）。 */
val NightCardRaised = Color(0xFF25384D)

/** 控件底：选项 chip、开关底、皮肤缩略图槽。 */
val NightControl = Color(0xFF26384C)

/** 输入框底。 */
val NightInput = Color(0xFF172538)

/** 全屏遮罩（暂停 / 结算）。已带 85% 不透明度。 */
val NightScrim = Color(0xD9091321)

/** 硬阴影色（无模糊，偏移在组件里给）。 */
val NightShadow = Color(0xFF080F1B)

// ---------------------------------------------------------------------------
// 2. Line — 描边
// ---------------------------------------------------------------------------

/** 控件与卡片描边。 */
val NightBorder = Color(0xFF52677B)

/** 强调描边（输入框聚焦、次级按钮）。 */
val NightBorderStrong = Color(0xFF65798C)

/** 输入框内描边。 */
val NightBorderInput = Color(0xFF71869A)

/** 纯装饰分隔线（1dp、12% 白）。 */
val NightDivider = Color(0x20FFFFFF)

// ---------------------------------------------------------------------------
// 3. Gold — 金色
// ---------------------------------------------------------------------------

/** 金色文字与图标（标题、数字、眉标）。 */
val NightGold = Color(0xFFF3CA62)

/** 主按钮填充。 */
val NightGoldFill = Color(0xFFE9B94F)

/** 主按钮按下态填充。 */
val NightGoldFillPressed = Color(0xFFF6D477)

/** 主按钮描边（比填充更亮的金边）。 */
val NightGoldEdge = Color(0xFFFFE39A)

/** 面板外框 / 选中卡描边 / 关卡边框。 */
val NightGoldFrame = Color(0xFFD4AE58)

/** 月亮与柔光。 */
val NightGoldLight = Color(0xFFF5D78B)

/** 品牌字的外圈阴影。 */
val NightLogoShadow = Color(0xFF754A34)

/** 品牌字的内圈高光。 */
val NightLogoHighlight = Color(0xFFFFF0B7)

/** 署名条左侧竖线。 */
val NightCreditRule = Color(0xFFB99A58)

// ---------------------------------------------------------------------------
// 4. Ink — 文字
// ---------------------------------------------------------------------------

/** 金色底上的文字。 */
val NightOnGold = Color(0xFF172033)

/** 主文字。 */
val NightInk = Color(0xFFF7F1DF)

/** 卡片内的名称 / 小标题文字（米白）。 */
val NightInkStrong = Color(0xFFF7EDD4)

/** 正文与说明文字（浅蓝灰）。 */
val NightInkBody = Color(0xFFD6E0E7)

/** 次级说明 / 提示文字（灰蓝）。 */
val NightInkSubtle = Color(0xFFAAB8C4)

/** 次文字：副标题、说明、未选中标签。 */
val NightInkSecondary = Color(0xFFC6D0D8)

/** 弱文字：注释、状态补充。 */
val NightInkMuted = Color(0xFF9FB0BD)

/** 极弱文字：页脚、署名。仅 12sp 以上可读。 */
val NightInkFaint = Color(0xFF73889A)

// ---------------------------------------------------------------------------
// 场景色 — Hero 夜空与城市剪影
// ---------------------------------------------------------------------------

val NightHeroTop = Color(0xFF1A2B43)
val NightHeroMid = Color(0xFF293C54)
val NightHeroBottom = Color(0xFF172338)
val NightCityDark = Color(0xFF0E192A)
val NightCityMid = Color(0xFF111D30)

// ---------------------------------------------------------------------------
// 语义色
// ---------------------------------------------------------------------------

/** 失败 / 危险提示。 */
val NightDanger = Color(0xFFFF6B6E)

/** 浮在画面上的提示条底色（已含 87% 不透明度）。 */
val NightOverlaySurface = Color(0xDD101A29)

/** 警告 / 提示框底色。 */
val NightWarnSurface = Color(0xFF3A280A)
