package com.sdust.erke.miuix

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.basic.Button as CouiButton
import io.github.suqi8.coui.kmp.basic.ButtonDefaults as CouiButtonDefaults
import io.github.suqi8.coui.kmp.basic.Card as CouiCard
import io.github.suqi8.coui.kmp.basic.Checkbox as CouiCheckbox
import io.github.suqi8.coui.kmp.basic.Icon as CouiIcon
import io.github.suqi8.coui.kmp.basic.IconButton as CouiIconButton
import io.github.suqi8.coui.kmp.basic.LinearProgressIndicator as CouiLinearProgress
import io.github.suqi8.coui.kmp.basic.NavigationBar as CouiNavigationBar
import io.github.suqi8.coui.kmp.basic.NavigationBarItem as CouiNavigationItem
import io.github.suqi8.coui.kmp.basic.RadioButton as CouiRadioButton
import io.github.suqi8.coui.kmp.basic.Scaffold as CouiScaffold
import io.github.suqi8.coui.kmp.basic.SmallTopAppBar as CouiSmallTopAppBar
import io.github.suqi8.coui.kmp.basic.Switch as CouiSwitch
import io.github.suqi8.coui.kmp.basic.Text as CouiText
import io.github.suqi8.coui.kmp.basic.TextButton as CouiTextButton
import io.github.suqi8.coui.kmp.basic.TextField as CouiTextField
import io.github.suqi8.coui.kmp.icon.COUIIcons
import io.github.suqi8.coui.kmp.icon.extended.ChevronBackward as CouiChevronBackward
import io.github.suqi8.coui.kmp.icon.extended.ChevronForward as CouiChevronForward
import io.github.suqi8.coui.kmp.icon.extended.Community as CouiCommunity
import io.github.suqi8.coui.kmp.icon.extended.Contacts as CouiContacts
import io.github.suqi8.coui.kmp.icon.extended.Favorites as CouiFavorites
import io.github.suqi8.coui.kmp.icon.extended.FavoritesFill as CouiFavoritesFill
import io.github.suqi8.coui.kmp.icon.extended.Messages as CouiMessages
import io.github.suqi8.coui.kmp.icon.extended.Ok as CouiOk
import io.github.suqi8.coui.kmp.icon.extended.Refresh as CouiRefresh
import io.github.suqi8.coui.kmp.icon.extended.Search as CouiSearch
import io.github.suqi8.coui.kmp.icon.extended.Settings as CouiSettings
import io.github.suqi8.coui.kmp.icon.extended.Tasks as CouiTasks
import io.github.suqi8.coui.kmp.theme.COUITheme
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults as MiuixButtonDefaults
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.Checkbox as MiuixCheckbox
import top.yukonga.miuix.kmp.basic.Icon as MiuixIcon
import top.yukonga.miuix.kmp.basic.IconButton as MiuixIconButton
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator as MiuixLinearProgress
import top.yukonga.miuix.kmp.basic.NavigationBar as MiuixNavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarItem as MiuixNavigationItem
import top.yukonga.miuix.kmp.basic.RadioButton as MiuixRadioButton
import top.yukonga.miuix.kmp.basic.Scaffold as MiuixScaffold
import top.yukonga.miuix.kmp.basic.SmallTopAppBar as MiuixSmallTopAppBar
import top.yukonga.miuix.kmp.basic.Switch as MiuixSwitch
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.basic.TextButton as MiuixTextButton
import top.yukonga.miuix.kmp.basic.TextField as MiuixTextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Search as MiuixSearch
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward as MiuixChevronBackward
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward as MiuixChevronForward
import top.yukonga.miuix.kmp.icon.symbol.Community as MiuixCommunity
import top.yukonga.miuix.kmp.icon.symbol.Contacts as MiuixContacts
import top.yukonga.miuix.kmp.icon.symbol.Favorites as MiuixFavorites
import top.yukonga.miuix.kmp.icon.symbol.FavoritesFill as MiuixFavoritesFill
import top.yukonga.miuix.kmp.icon.symbol.Messages as MiuixMessages
import top.yukonga.miuix.kmp.icon.symbol.Ok as MiuixOk
import top.yukonga.miuix.kmp.icon.symbol.Refresh as MiuixRefresh
import top.yukonga.miuix.kmp.icon.symbol.Settings as MiuixSettings
import top.yukonga.miuix.kmp.icon.symbol.Tasks as MiuixTasks
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 统一色槽：字段名沿用页面现有的命名，内部映射到当前组件库。 */
class AppColorScheme(
    val primary: Color,
    val onPrimary: Color,
    val surface: Color,
    val background: Color,
    val onSurface: Color,
    val onSurfaceVariantSummary: Color,
    val surfaceContainer: Color,
    val secondaryContainer: Color,
    val outline: Color,
)

/** 统一文本样式：沿用现有名字，COUI 侧映射到 BodyXL/BodyS 等。 */
class AppTextStyles(
    val body1: TextStyle,
    val body2: TextStyle,
    val footnote1: TextStyle,
    val footnote2: TextStyle,
    val title1: TextStyle,
    val title2: TextStyle,
    val title3: TextStyle,
)

@Composable
@ReadOnlyComposable
fun isCouiStyle(): Boolean = LocalUiStyle.current == UiStyle.COUI

object AppDesign {
    val colorScheme: AppColorScheme
        @Composable @ReadOnlyComposable get() = if (isCouiStyle()) {
            val c = COUITheme.colorScheme
            AppColorScheme(
                primary = c.primary,
                onPrimary = c.onPrimary,
                surface = c.surface,
                background = c.background,
                onSurface = c.labelPrimary,
                onSurfaceVariantSummary = c.labelSecondaryVariant,
                surfaceContainer = c.bottomBar,
                secondaryContainer = c.secondaryContainer,
                outline = c.outline,
            )
        } else {
            val c = MiuixTheme.colorScheme
            AppColorScheme(
                primary = c.primary,
                onPrimary = c.onPrimary,
                surface = c.surface,
                background = c.background,
                onSurface = c.onSurface,
                onSurfaceVariantSummary = c.onSurfaceVariantSummary,
                surfaceContainer = c.surfaceContainer,
                secondaryContainer = c.secondaryContainer,
                outline = c.outline,
            )
        }

    val textStyles: AppTextStyles
        @Composable @ReadOnlyComposable get() = if (isCouiStyle()) {
            val t = COUITheme.textStyles
            AppTextStyles(
                body1 = t.bodyXL,
                body2 = t.bodyM,
                footnote1 = t.bodyS,
                footnote2 = t.bodyXS,
                title1 = t.displayS,
                title2 = t.displayXS,
                title3 = t.headlineM,
            )
        } else {
            val t = MiuixTheme.textStyles
            AppTextStyles(
                body1 = t.body1,
                body2 = t.body2,
                footnote1 = t.footnote1,
                footnote2 = t.footnote2,
                title1 = t.title1,
                title2 = t.title2,
                title3 = t.title3,
            )
        }
}

object AppIcons {
    val chevronBackward: ImageVector
        @Composable @ReadOnlyComposable get() =
            if (isCouiStyle()) COUIIcons.CouiChevronBackward else MiuixIcons.Symbol.MiuixChevronBackward.asImageVector()
    val chevronForward: ImageVector
        @Composable @ReadOnlyComposable get() =
            if (isCouiStyle()) COUIIcons.CouiChevronForward else MiuixIcons.Symbol.MiuixChevronForward.asImageVector()
    val ok: ImageVector
        @Composable @ReadOnlyComposable get() =
            if (isCouiStyle()) COUIIcons.CouiOk else MiuixIcons.Symbol.MiuixOk.asImageVector()
    val search: ImageVector
        @Composable @ReadOnlyComposable get() =
            if (isCouiStyle()) COUIIcons.CouiSearch else MiuixIcons.Symbol.MiuixSearch.asImageVector()
    val tasks: ImageVector
        @Composable @ReadOnlyComposable get() =
            if (isCouiStyle()) COUIIcons.CouiTasks else MiuixIcons.Symbol.MiuixTasks.asImageVector()
    val community: ImageVector
        @Composable @ReadOnlyComposable get() =
            if (isCouiStyle()) COUIIcons.CouiCommunity else MiuixIcons.Symbol.MiuixCommunity.asImageVector()
    val contacts: ImageVector
        @Composable @ReadOnlyComposable get() =
            if (isCouiStyle()) COUIIcons.CouiContacts else MiuixIcons.Symbol.MiuixContacts.asImageVector()
    val settings: ImageVector
        @Composable @ReadOnlyComposable get() =
            if (isCouiStyle()) COUIIcons.CouiSettings else MiuixIcons.Symbol.MiuixSettings.asImageVector()
    val refresh: ImageVector
        @Composable @ReadOnlyComposable get() =
            if (isCouiStyle()) COUIIcons.CouiRefresh else MiuixIcons.Symbol.MiuixRefresh.asImageVector()
    val messages: ImageVector
        @Composable @ReadOnlyComposable get() =
            if (isCouiStyle()) COUIIcons.CouiMessages else MiuixIcons.Symbol.MiuixMessages.asImageVector()
    val favorites: ImageVector
        @Composable @ReadOnlyComposable get() =
            if (isCouiStyle()) COUIIcons.CouiFavorites else MiuixIcons.Symbol.MiuixFavorites.asImageVector()
    val favoritesFill: ImageVector
        @Composable @ReadOnlyComposable get() =
            if (isCouiStyle()) COUIIcons.CouiFavoritesFill else MiuixIcons.Symbol.MiuixFavoritesFill.asImageVector()
    val glassTasks: ImageVector
        @Composable @ReadOnlyComposable get() =
            if (isCouiStyle()) COUIIcons.CouiTasks else MiuixIcons.Symbol.MiuixTasks.asImageVector()
    val glassCommunity: ImageVector
        @Composable @ReadOnlyComposable get() =
            if (isCouiStyle()) COUIIcons.CouiCommunity else MiuixIcons.Symbol.MiuixCommunity.asImageVector()
    val glassContacts: ImageVector
        @Composable @ReadOnlyComposable get() =
            if (isCouiStyle()) COUIIcons.CouiContacts else MiuixIcons.Symbol.MiuixContacts.asImageVector()
}

// ---------------- 组件封装 ----------------

@Composable
fun AppText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    style: TextStyle? = null,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = TextOverflow.Clip,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    softWrap: Boolean = true,
    autoSize: TextAutoSize? = null,
) {
    if (isCouiStyle()) {
        if (style != null) {
            CouiText(
                text = text, modifier = modifier, color = color, fontSize = fontSize,
                fontWeight = fontWeight, fontFamily = fontFamily, style = style, textAlign = textAlign,
                overflow = overflow, maxLines = maxLines, minLines = minLines, softWrap = softWrap, autoSize = autoSize,
            )
        } else {
            CouiText(
                text = text, modifier = modifier, color = color, fontSize = fontSize,
                fontWeight = fontWeight, fontFamily = fontFamily, textAlign = textAlign, overflow = overflow,
                maxLines = maxLines, minLines = minLines, softWrap = softWrap, autoSize = autoSize,
            )
        }
    } else {
        if (style != null) {
            MiuixText(
                text = text, modifier = modifier, color = color, fontSize = fontSize,
                fontWeight = fontWeight, fontFamily = fontFamily, style = style, textAlign = textAlign,
                overflow = overflow, maxLines = maxLines, minLines = minLines, softWrap = softWrap, autoSize = autoSize,
            )
        } else {
            MiuixText(
                text = text, modifier = modifier, color = color, fontSize = fontSize,
                fontWeight = fontWeight, fontFamily = fontFamily, textAlign = textAlign, overflow = overflow,
                maxLines = maxLines, minLines = minLines, softWrap = softWrap, autoSize = autoSize,
            )
        }
    }
}

@Composable
fun AppIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color? = null,
) {
    if (isCouiStyle()) {
        if (tint != null) {
            CouiIcon(imageVector = imageVector, contentDescription = contentDescription, modifier = modifier, tint = tint)
        } else {
            CouiIcon(imageVector = imageVector, contentDescription = contentDescription, modifier = modifier)
        }
    } else {
        if (tint != null) {
            MiuixIcon(imageVector = imageVector, contentDescription = contentDescription, modifier = modifier, tint = tint)
        } else {
            MiuixIcon(imageVector = imageVector, contentDescription = contentDescription, modifier = modifier)
        }
    }
}

@Composable
fun AppIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    if (isCouiStyle()) {
        CouiIconButton(onClick = onClick, modifier = modifier, content = content)
    } else {
        MiuixIconButton(onClick = onClick, modifier = modifier, content = content)
    }
}

@Composable
fun AppButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    primary: Boolean = false,
    minWidth: Dp? = null,
    minHeight: Dp? = null,
    insideMargin: PaddingValues? = null,
    content: @Composable RowScope.() -> Unit,
) {
    if (isCouiStyle()) {
        CouiButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            minWidth = minWidth ?: CouiButtonDefaults.MinWidth,
            minHeight = minHeight ?: CouiButtonDefaults.MinHeight,
            insideMargin = insideMargin ?: CouiButtonDefaults.InsideMargin,
            colors = if (primary) CouiButtonDefaults.buttonColorsPrimary() else CouiButtonDefaults.buttonColors(),
            content = content,
        )
    } else {
        MiuixButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            minWidth = minWidth ?: MiuixButtonDefaults.MinWidth,
            minHeight = minHeight ?: MiuixButtonDefaults.MinHeight,
            insideMargin = insideMargin ?: MiuixButtonDefaults.InsideMargin,
            colors = if (primary) MiuixButtonDefaults.buttonColorsPrimary() else MiuixButtonDefaults.buttonColors(),
            content = content,
        )
    }
}

@Composable
fun AppTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    if (isCouiStyle()) {
        CouiTextButton(text = text, onClick = onClick, modifier = modifier, enabled = enabled)
    } else {
        MiuixTextButton(text = text, onClick = onClick, modifier = modifier, enabled = enabled)
    }
}

@Composable
fun AppSwitch(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?, modifier: Modifier = Modifier) {
    if (isCouiStyle()) {
        CouiSwitch(checked = checked, onCheckedChange = onCheckedChange, modifier = modifier)
    } else {
        MiuixSwitch(checked = checked, onCheckedChange = onCheckedChange, modifier = modifier)
    }
}

@Composable
fun AppCheckbox(state: ToggleableState, onClick: (() -> Unit)?, modifier: Modifier = Modifier) {
    if (isCouiStyle()) {
        CouiCheckbox(state = state, onClick = onClick, modifier = modifier)
    } else {
        MiuixCheckbox(state = state, onClick = onClick, modifier = modifier)
    }
}

@Composable
fun AppRadioButton(selected: Boolean, onClick: (() -> Unit)?, modifier: Modifier = Modifier) {
    if (isCouiStyle()) {
        CouiRadioButton(selected = selected, onClick = onClick, modifier = modifier)
    } else {
        MiuixRadioButton(selected = selected, onClick = onClick, modifier = modifier)
    }
}

@Composable
fun AppLinearProgress(progress: Float, modifier: Modifier = Modifier) {
    if (isCouiStyle()) {
        CouiLinearProgress(progress = progress, modifier = modifier)
    } else {
        MiuixLinearProgress(progress = progress, modifier = modifier)
    }
}

@Composable
fun AppCardBase(
    modifier: Modifier = Modifier,
    insideMargin: PaddingValues = PaddingValues(0.dp),
    onClick: (() -> Unit)? = null,
    onLongPress: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (isCouiStyle()) {
        if (onClick != null || onLongPress != null) {
            CouiCard(
                modifier = modifier,
                insideMargin = insideMargin,
                onClick = onClick,
                onLongPress = onLongPress,
                content = content,
            )
        } else {
            CouiCard(modifier = modifier, insideMargin = insideMargin, content = content)
        }
    } else {
        if (onClick != null || onLongPress != null) {
            MiuixCard(
                modifier = modifier,
                insideMargin = insideMargin,
                onClick = onClick,
                onLongPress = onLongPress,
                content = content,
            )
        } else {
            MiuixCard(modifier = modifier, insideMargin = insideMargin, content = content)
        }
    }
}

@Composable
fun AppNavigationBar(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    if (isCouiStyle()) {
        CouiNavigationBar(modifier = modifier, content = content)
    } else {
        MiuixNavigationBar(modifier = modifier, content = content)
    }
}

@Composable
fun RowScope.AppNavigationItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector,
    label: String,
) {
    if (isCouiStyle()) {
        CouiNavigationItem(selected = selected, onClick = onClick, icon = icon, label = label)
    } else {
        MiuixNavigationItem(selected = selected, onClick = onClick, icon = icon, label = label)
    }
}

@Composable
fun AppScaffold(
    modifier: Modifier = Modifier,
    containerColor: Color = AppDesign.colorScheme.background,
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    if (isCouiStyle()) {
        CouiScaffold(
            modifier = modifier,
            containerColor = containerColor,
            topBar = topBar,
            bottomBar = bottomBar,
            content = content,
        )
    } else {
        MiuixScaffold(
            modifier = modifier,
            containerColor = containerColor,
            topBar = topBar,
            bottomBar = bottomBar,
            content = content,
        )
    }
}

@Composable
fun AppTopBar(
    title: String,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
) {
    if (isCouiStyle()) {
        CouiSmallTopAppBar(title = title, navigationIcon = navigationIcon, actions = actions)
    } else {
        MiuixSmallTopAppBar(title = title, navigationIcon = navigationIcon, actions = actions)
    }
}

@Composable
fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "",
    enabled: Boolean = true,
    singleLine: Boolean = false,
    minLines: Int = 1,
    maxLines: Int = Int.MAX_VALUE,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    if (isCouiStyle()) {
        if (leadingIcon != null) {
            CouiTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = modifier,
                label = label,
                enabled = enabled,
                singleLine = singleLine,
                minLines = minLines,
                maxLines = maxLines,
                keyboardOptions = keyboardOptions,
                visualTransformation = visualTransformation,
                leadingIcon = leadingIcon,
            )
        } else {
            CouiTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = modifier,
                label = label,
                enabled = enabled,
                singleLine = singleLine,
                minLines = minLines,
                maxLines = maxLines,
                keyboardOptions = keyboardOptions,
                visualTransformation = visualTransformation,
            )
        }
    } else {
        if (leadingIcon != null) {
            MiuixTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = modifier,
                label = label,
                enabled = enabled,
                singleLine = singleLine,
                minLines = minLines,
                maxLines = maxLines,
                keyboardOptions = keyboardOptions,
                visualTransformation = visualTransformation,
                leadingIcon = leadingIcon,
            )
        } else {
            MiuixTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = modifier,
                label = label,
                enabled = enabled,
                singleLine = singleLine,
                minLines = minLines,
                maxLines = maxLines,
                keyboardOptions = keyboardOptions,
                visualTransformation = visualTransformation,
            )
        }
    }
}
