package com.sdust.erke.miuix

import android.content.SharedPreferences
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** 外观与主题：界面风格、深色模式、主题色与材质效果。 */
class AppearanceActivity : BaseActivity() {
    private lateinit var sp: SharedPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sp = getSharedPreferences("erke", MODE_PRIVATE)
        setContent {
            var themeMode by remember { mutableStateOf(readThemeMode(sp)) }
            var accent by remember { mutableIntStateOf(sp.getInt("accent", DEFAULT_ACCENT)) }
            var glassUi by remember { mutableStateOf(sp.getBoolean("glass_ui", true)) }
            var floatNav by remember { mutableStateOf(sp.getBoolean("float_nav", true)) }
            var blurBars by remember { mutableStateOf(sp.getBoolean("blur_bars", true)) }
            var uiStyle by remember { mutableStateOf(readUiStyle(sp)) }
            var showThemeMode by remember { mutableStateOf(false) }
            var showUiStyle by remember { mutableStateOf(false) }
            val dark = isDarkMode(themeMode)
            AppTheme(dark, accent) {
                SystemBarAppearance(dark)
                val style = resolvedUiStyle(uiStyle)
                AppScaffold(
                    topBar = {
                        AppTopBar(
                            title = "外观与主题",
                            navigationIcon = {
                                AppIconButton(onClick = { finish() }) {
                                    AppIcon(AppIcons.chevronBackward, contentDescription = "返回")
                                }
                            },
                        )
                    },
                    containerColor = AppDesign.colorScheme.background,
                ) { padding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                    ) {
                        AppCard(modifier = Modifier.fillMaxWidth()) {
                            LinkRow(
                                title = "界面风格",
                                summary = uiStyleLabel(uiStyle),
                                onClick = { showUiStyle = true },
                            )
                            LinkRow(
                                title = "深色模式",
                                summary = themeModeLabel(themeMode),
                                onClick = { showThemeMode = true },
                            )
                            AppText(
                                text = "主题色",
                                style = AppDesign.textStyles.body1,
                                modifier = Modifier.padding(top = 10.dp, bottom = 8.dp),
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ACCENT_OPTIONS.forEach { (_, color) ->
                                    AccentDot(
                                        color = Color(color),
                                        selected = accent == color,
                                        onClick = {
                                            AppLog.i("Appearance.accent=#${Integer.toHexString(color)}")
                                            sp.edit().putInt("accent", color).apply()
                                            accent = color
                                        },
                                    )
                                }
                            }
                            AppText(
                                text = ACCENT_OPTIONS.firstOrNull { it.second == accent }?.first ?: "",
                                style = AppDesign.textStyles.footnote2,
                                color = AppDesign.colorScheme.onSurfaceVariantSummary,
                                modifier = Modifier.padding(top = 2.dp, bottom = 8.dp),
                            )
                        }

                        AppCard(modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                            SwitchRow(
                                title = "悬浮底栏",
                                checked = floatNav,
                                onCheckedChange = { on ->
                                    AppLog.i("Appearance.floatNav=$on")
                                    sp.edit().putBoolean("float_nav", on).apply()
                                    floatNav = on
                                    if (!on && blurBars) {
                                        blurBars = false
                                        sp.edit().putBoolean("blur_bars", false).apply()
                                    }
                                },
                            )
                            if (style == UiStyle.MIUIX) {
                                SwitchRow(
                                    title = "背景模糊（Android 13+）",
                                    checked = blurBars,
                                    onCheckedChange = { on ->
                                        if (on && Build.VERSION.SDK_INT < 33) {
                                            toast("当前系统不支持背景模糊（需 Android 13+）")
                                        } else {
                                            AppLog.i("Appearance.blurBars=$on")
                                            sp.edit().putBoolean("blur_bars", on).apply()
                                            blurBars = on
                                            if (on && !floatNav) {
                                                floatNav = true
                                                sp.edit().putBoolean("float_nav", true).apply()
                                            }
                                        }
                                    },
                                )
                            }
                            SwitchRow(
                                title = if (style == UiStyle.COUI) "COUI 材质模糊" else "液态玻璃（OS4 玻璃效果）",
                                checked = glassUi,
                                onCheckedChange = { on ->
                                    if (on && Build.VERSION.SDK_INT < 33) {
                                        toast("当前系统不支持（需 Android 13+）")
                                    } else {
                                        AppLog.i("Appearance.glassUi=$on")
                                        sp.edit().putBoolean("glass_ui", on).apply()
                                        glassUi = on
                                    }
                                },
                            )
                            AppText(
                                text = if (style == UiStyle.COUI) {
                                    "COUI 模式使用 ColorOS 17 材质模糊，作用于对话框、底部面板与悬浮底栏；关闭后使用不透明样式。"
                                } else {
                                    "Miuix 模式为 OS4 玻璃材质（Android 13+ 生效），作用于悬浮底栏、对话框与设置面板；关闭后回到普通样式。"
                                },
                                style = AppDesign.textStyles.footnote2,
                                color = AppDesign.colorScheme.onSurfaceVariantSummary,
                            )
                        }

                        AppText(
                            text = "界面风格自动模式按机型选择：OPPO / realme / 一加默认 COUI，其他默认 MIUIX。切换界面风格需重启应用生效。",
                            style = AppDesign.textStyles.footnote2,
                            color = AppDesign.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.padding(top = 16.dp),
                        )
                    }

                    SingleSelectDialog(
                        show = showThemeMode,
                        title = "深色模式",
                        options = listOf("跟随系统", "浅色", "深色"),
                        selectedIndex = themeModeIndex(themeMode),
                        onSelect = { index ->
                            val mode = themeModeValue(index)
                            AppLog.i("Appearance.themeMode=$mode")
                            sp.edit().putString("theme_mode", mode).remove("dark").apply()
                            themeMode = mode
                            showThemeMode = false
                        },
                        onDismiss = { showThemeMode = false },
                    )
                    SingleSelectDialog(
                        show = showUiStyle,
                        title = "界面风格",
                        options = listOf("自动（跟随机型）", "MIUIX", "COUI"),
                        selectedIndex = uiStyleIndex(uiStyle),
                        onSelect = { index ->
                            val value = uiStyleValue(index)
                            AppLog.i("Appearance.uiStyle=$value")
                            sp.edit().putString("ui_style", value).apply()
                            uiStyle = value
                            showUiStyle = false
                            toast("重启应用后生效")
                        },
                        onDismiss = { showUiStyle = false },
                    )
                }
            }
        }
    }

    private fun toast(s: String) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
    }
}
