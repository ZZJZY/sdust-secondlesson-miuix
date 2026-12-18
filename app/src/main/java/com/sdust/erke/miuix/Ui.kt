package com.sdust.erke.miuix

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.RadioButton
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.ui.state.ToggleableState

/** 当前页面录制的背景图层；为 null 时玻璃组件回退为不透明底色。 */
val LocalGlassBackdrop = staticCompositionLocalOf<Backdrop?> { null }

/** 是否启用液态玻璃；关闭后对话框、底部面板和悬浮底栏回退到非玻璃样式。 */
val LocalGlassEnabled = staticCompositionLocalOf { true }

// ---------------- 基础展示组件 ----------------

@Composable
fun StatusPill(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color)
            .padding(horizontal = 9.dp, vertical = 2.dp),
    ) {
        Text(
            text = text,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MiuixTheme.textStyles.body1,
        fontWeight = FontWeight.Bold,
        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        modifier = Modifier.padding(start = 2.dp, top = 8.dp, bottom = 2.dp),
    )
}

@Composable
fun EmptyHint(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MiuixTheme.textStyles.body2,
        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        modifier = modifier.padding(horizontal = 4.dp, vertical = 18.dp),
    )
}

@Composable
fun MetaText(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MiuixTheme.textStyles.body2,
        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        modifier = modifier.padding(top = 6.dp),
    )
}

@Composable
fun HeaderRow(title: String, onRefresh: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MiuixTheme.textStyles.title3,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
        )
        TextButton(text = "刷新", onClick = onRefresh)
    }
}

@Composable
fun FilterChip(label: String, selected: Boolean = false, onClick: () -> Unit) {
    val scheme = MiuixTheme.colorScheme
    Box(
        modifier = Modifier
            .padding(end = 8.dp)
            .clip(RoundedCornerShape(50))
            .background(if (selected) scheme.primary else scheme.secondaryContainer)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = if (selected) scheme.onPrimary else scheme.onSurface,
        )
    }
}

/** 带下拉箭头的筛选 chip，点击后在下方弹出选项卡片。 */
@Composable
fun DropdownFilterChip(
    label: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    val scheme = MiuixTheme.colorScheme
    val gapPx = with(LocalDensity.current) { 6.dp.roundToPx() }
    Box(modifier = Modifier.padding(end = 8.dp)) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(if (expanded) scheme.primary else scheme.secondaryContainer)
                .clickable { onExpandedChange(!expanded) }
                .padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                color = if (expanded) scheme.onPrimary else scheme.onSurface,
            )
            Spacer(Modifier.width(3.dp))
            Icon(
                imageVector = MiuixIcons.Symbol.ChevronForward.asImageVector(),
                contentDescription = null,
                tint = if (expanded) scheme.onPrimary else scheme.onSurfaceVariantSummary,
                modifier = Modifier
                    .size(14.dp)
                    .rotate(if (expanded) 270f else 90f),
            )
        }
        if (expanded) {
            Popup(
                popupPositionProvider = DropdownPopupPosition(gapPx),
                onDismissRequest = { onExpandedChange(false) },
                properties = PopupProperties(focusable = true),
            ) {
                Card(
                    modifier = Modifier
                        .widthIn(min = 240.dp, max = 320.dp)
                        .shadow(12.dp, RoundedCornerShape(16.dp), clip = false),
                    insideMargin = PaddingValues(12.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .heightIn(max = 360.dp)
                            .verticalScroll(rememberScrollState()),
                        content = content,
                    )
                }
            }
        }
    }
}

private class DropdownPopupPosition(private val gapPx: Int) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val margin = 8
        val maxX = (windowSize.width - popupContentSize.width - margin).coerceAtLeast(margin)
        val x = anchorBounds.left.coerceIn(margin, maxX)
        val maxY = (windowSize.height - popupContentSize.height - margin).coerceAtLeast(margin)
        val y = (anchorBounds.bottom + gapPx).coerceAtMost(maxY)
        return IntOffset(x, y)
    }
}

@Composable
fun CheckOption(text: String, checked: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            state = if (checked) ToggleableState.On else ToggleableState.Off,
            onClick = onToggle,
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            style = MiuixTheme.textStyles.body2,
            maxLines = 2,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun RadioOption(text: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Spacer(Modifier.width(8.dp))
        Text(text = text, style = MiuixTheme.textStyles.body2)
    }
}

@Composable
fun QuotaBar(count: Int, max: Int) {
    if (max <= 0) return
    Column(modifier = Modifier.padding(top = 6.dp)) {
        Text(
            text = "已报 $count / 上限 $max",
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        LinearProgressIndicator(
            progress = count.coerceIn(0, max).toFloat() / max.toFloat(),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 5.dp),
        )
    }
}

@Composable
fun FractionBar(fraction: Double) {
    LinearProgressIndicator(
        progress = fraction.coerceIn(0.0, 1.0).toFloat(),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
    )
}

@Composable
fun BadgeDot(count: Int) {
    if (count <= 0) return
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(Color(0xFFE53935))
            .padding(horizontal = 5.dp, vertical = 1.dp),
    ) {
        Text(
            text = if (count > 99) "99+" else count.toString(),
            color = Color.White,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

// ---------------- 设置行 ----------------

@Composable
fun SwitchRow(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = title, style = MiuixTheme.textStyles.body1, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun LinkRow(title: String, summary: String? = null, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MiuixTheme.textStyles.body1)
            if (summary != null) {
                Text(
                    text = summary,
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        Icon(
            imageVector = MiuixIcons.Symbol.ChevronForward.asImageVector(),
            contentDescription = null,
            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
fun AccentDot(color: Color, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .padding(end = 14.dp)
            .size(34.dp)
            .clip(CircleShape)
            .background(color)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Icon(
                imageVector = MiuixIcons.Symbol.Ok.asImageVector(),
                contentDescription = "已选择",
                tint = Color.White,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

// ---------------- 对话框 ----------------

@Composable
internal fun DialogContainer(
    show: Boolean,
    title: String,
    summary: String? = null,
    onDismissRequest: () -> Unit,
    content: @Composable () -> Unit,
) {
    if (LocalGlassEnabled.current) {
        GlassDialog(
            show = show,
            backdrop = LocalGlassBackdrop.current,
            title = title,
            summary = summary,
            onDismissRequest = onDismissRequest,
            content = content,
        )
    } else {
        OverlayDialog(
            show = show,
            title = title,
            summary = summary,
            onDismissRequest = onDismissRequest,
            content = content,
        )
    }
}

@Composable
fun ConfirmDialog(
    show: Boolean,
    title: String,
    message: String? = null,
    confirmText: String = "确定",
    dismissText: String = "取消",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    extra: (@Composable () -> Unit)? = null,
) {
    if (!show) return
    DialogContainer(show, title, message, onDismiss) {
        extra?.invoke()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TextButton(text = dismissText, onClick = onDismiss, modifier = Modifier.weight(1f))
            Button(onClick = onConfirm, modifier = Modifier.weight(1f)) {
                Text(confirmText)
            }
        }
    }
}

@Composable
fun MessageDialog(show: Boolean, title: String, message: String, onDismiss: () -> Unit) {
    if (!show) return
    DialogContainer(show, title, message, onDismiss) {
        Row(modifier = Modifier.fillMaxWidth().padding(top = 14.dp)) {
            TextButton(text = "关闭", onClick = onDismiss, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
fun ReasonDialog(
    show: Boolean,
    title: String,
    message: String? = null,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var reason by remember { mutableStateOf("") }
    LaunchedEffect(show) { if (show) reason = "" }
    ConfirmDialog(
        show = show,
        title = title,
        message = message,
        confirmText = "确定取消",
        dismissText = "再想想",
        onConfirm = { onConfirm(reason.trim()) },
        onDismiss = onDismiss,
        extra = {
            TextField(
                value = reason,
                onValueChange = { reason = it },
                label = "取消原因（可留空）",
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
    )
}

@Composable
fun MultiSelectDialog(
    show: Boolean,
    title: String,
    options: List<String>,
    selected: Set<String>,
    onToggle: (String, Boolean) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    if (!show) return
    DialogContainer(show, title, onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 420.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            options.forEach { option ->
                val checked = selected.contains(option)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggle(option, !checked) }
                        .padding(vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        state = if (checked) ToggleableState.On else ToggleableState.Off,
                        onClick = { onToggle(option, !checked) },
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(text = option, style = MiuixTheme.textStyles.body1)
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TextButton(text = "取消", onClick = onDismiss, modifier = Modifier.weight(1f))
            Button(onClick = onConfirm, modifier = Modifier.weight(1f)) { Text("确定") }
        }
    }
}

@Composable
fun SingleSelectDialog(
    show: Boolean,
    title: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    if (!show) return
    DialogContainer(show, title, onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 420.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            options.forEachIndexed { index, option ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(index) }
                        .padding(vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = index == selectedIndex, onClick = { onSelect(index) })
                    Spacer(Modifier.width(8.dp))
                    Text(text = option, style = MiuixTheme.textStyles.body1)
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
            TextButton(text = "取消", onClick = onDismiss, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
fun HorizontalChips(content: @Composable () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        content()
    }
}

@Composable
fun CenteredTopBar(
    title: String,
    subtitle: String = "",
    modifier: Modifier = Modifier,
    containerColor: Color = MiuixTheme.colorScheme.surface,
    actions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {},
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(containerColor)
            .windowInsetsPadding(androidx.compose.foundation.layout.WindowInsets.statusBars)
            .height(64.dp),
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 72.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = title,
                style = MiuixTheme.textStyles.title3,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            if (subtitle.isNotEmpty()) {
                Text(
                    text = subtitle,
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
        Row(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = actions,
        )
    }
}

/** 等宽操作按钮：文字按可用宽度自动缩放，保证三个按钮能排在同一行。 */
@Composable
fun ActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        minWidth = 0.dp,
        minHeight = 40.dp,
        insideMargin = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
        colors = if (primary) ButtonDefaults.buttonColorsPrimary() else ButtonDefaults.buttonColors(),
    ) {
        Text(
            text = text,
            maxLines = 1,
            softWrap = false,
            autoSize = TextAutoSize.StepBased(
                minFontSize = 9.sp,
                maxFontSize = 14.sp,
                stepSize = 1.sp,
            ),
        )
    }
}

@Composable
fun ActionButtonRow(content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

data class BottomBarItem(val icon: ImageVector, val label: String)

/** 悬浮式底栏（Miuix 风格圆角浮动导航），可选叠加模糊背景。 */
@Composable
fun FloatingBottomBar(
    items: List<BottomBarItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MiuixTheme.colorScheme.surfaceContainer,
    overlayModifier: Modifier = Modifier,
) {
    val scheme = MiuixTheme.colorScheme
    val shape = RoundedCornerShape(28.dp)
    Box(
        modifier = modifier.padding(horizontal = 18.dp, vertical = 12.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(overlayModifier)
                .shadow(8.dp, shape, clip = false)
                .clip(shape)
                .background(containerColor)
                .border(1.dp, scheme.outline.copy(alpha = 0.35f), shape)
                .padding(horizontal = 8.dp, vertical = 6.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                items.forEachIndexed { index, item ->
                    val selected = index == selectedIndex
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (selected) scheme.primary.copy(alpha = 0.12f) else Color.Transparent)
                            .clickable { onSelect(index) }
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = if (selected) scheme.primary else scheme.onSurfaceVariantSummary,
                            modifier = Modifier.size(24.dp),
                        )
                        Text(
                            text = item.label,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            color = if (selected) scheme.primary else scheme.onSurfaceVariantSummary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onLongPress: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    if (onClick != null || onLongPress != null) {
        Card(
            modifier = modifier.fillMaxWidth(),
            insideMargin = contentPadding,
            onClick = onClick,
            onLongPress = onLongPress,
            content = content,
        )
    } else {
        Card(
            modifier = modifier.fillMaxWidth(),
            insideMargin = contentPadding,
            content = content,
        )
    }
}
