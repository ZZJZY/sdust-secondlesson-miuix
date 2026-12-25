package com.sdust.erke.miuix

import android.app.Activity
import android.content.SharedPreferences
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.theme.ColorSchemeMode
import io.github.suqi8.coui.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

const val DEFAULT_ACCENT = 0xFF0B8F6A.toInt()

/** 深色模式三档：跟随系统 / 浅色 / 深色。 */
const val THEME_MODE_SYSTEM = "system"
const val THEME_MODE_LIGHT = "light"
const val THEME_MODE_DARK = "dark"

fun readThemeMode(sp: SharedPreferences): String =
    sp.getString("theme_mode", THEME_MODE_SYSTEM) ?: THEME_MODE_SYSTEM

fun themeModeLabel(mode: String): String = when (mode) {
    THEME_MODE_LIGHT -> "浅色"
    THEME_MODE_DARK -> "深色"
    else -> "跟随系统"
}

fun themeModeIndex(mode: String): Int = when (mode) {
    THEME_MODE_LIGHT -> 1
    THEME_MODE_DARK -> 2
    else -> 0
}

fun themeModeValue(index: Int): String = when (index) {
    1 -> THEME_MODE_LIGHT
    2 -> THEME_MODE_DARK
    else -> THEME_MODE_SYSTEM
}

@Composable
fun isDarkMode(mode: String): Boolean = when (mode) {
    THEME_MODE_DARK -> true
    THEME_MODE_LIGHT -> false
    else -> isSystemInDarkTheme()
}

val ACCENT_OPTIONS = listOf(
    "绿色" to 0xFF0B8F6A.toInt(),
    "蓝色" to 0xFF2F6FED.toInt(),
    "紫色" to 0xFF7B4FE0.toInt(),
    "橙色" to 0xFFE6882F.toInt(),
)

@Composable
fun AppTheme(dark: Boolean, accent: Int, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val style = remember { currentUiStyle(context) }
    CompositionLocalProvider(LocalUiStyle provides style) {
        if (style == UiStyle.COUI) {
            val controller = remember(dark, accent) {
                AppLog.i("Theme: style=COUI dark=$dark accent=#${Integer.toHexString(accent)}")
                ThemeController(
                    colorSchemeMode = if (dark) ColorSchemeMode.MonetDark else ColorSchemeMode.MonetLight,
                    keyColor = Color(accent),
                )
            }
            COUITheme(controller = controller, content = content)
        } else {
            val colors = remember(dark, accent) {
                AppLog.i("Theme: style=MIUIX dark=$dark accent=#${Integer.toHexString(accent)}")
                val a = Color(accent)
                if (dark) {
                    darkColorScheme(
                        primary = a,
                        primaryVariant = a,
                        primaryContainer = a,
                        onPrimaryContainer = Color.White,
                        tertiaryContainer = a.copy(alpha = 0.20f),
                        onTertiaryContainer = a,
                        disabledPrimary = a.copy(alpha = 0.35f),
                        disabledPrimaryButton = a.copy(alpha = 0.35f),
                        sliderKeyPointForeground = a,
                    )
                } else {
                    lightColorScheme(
                        primary = a,
                        primaryVariant = a,
                        primaryContainer = a,
                        onPrimaryContainer = Color.White,
                        tertiaryContainer = a.copy(alpha = 0.12f),
                        onTertiaryContainer = a,
                        disabledPrimary = a.copy(alpha = 0.35f),
                        disabledPrimaryButton = a.copy(alpha = 0.35f),
                        sliderKeyPointForeground = a,
                    )
                }
            }
            MiuixTheme(colors = colors, content = content)
        }
    }
}

@Composable
fun SystemBarAppearance(dark: Boolean) {
    val view = LocalView.current
    SideEffect {
        val activity = view.context as? Activity ?: return@SideEffect
        val controller = WindowCompat.getInsetsController(activity.window, view)
        controller.isAppearanceLightStatusBars = !dark
        controller.isAppearanceLightNavigationBars = !dark
    }
}

// ---------------- 状态与格式 ----------------
fun statusName(st: Int): String = when (st) {
    1 -> "草稿"; 2 -> "待审核"; 3 -> "审核通过"
    4 -> "报名未开始"; 5 -> "报名中"; 6 -> "待开始"
    7 -> "进行中"; 8 -> "已结束"; else -> "状态$st"
}

fun statusColor(st: Int): Color = when (st) {
    4 -> Color(0xFFE6A23C)
    5 -> Color(0xFF0B8F6A)
    6 -> Color(0xFFE6A23C)
    7 -> Color(0xFF409EFF)
    8 -> Color(0xFF909399)
    else -> Color(0xFF909399)
}

fun fmt(ms: Long): String =
    if (ms <= 0) "-" else SimpleDateFormat("MM-dd HH:mm", Locale.CHINA).format(Date(ms))

fun fmtFull(ms: Long): String =
    if (ms <= 0) "-" else SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA).format(Date(ms))

/** 服务器时间字段可能是毫秒/秒时间戳或已格式化字符串，统一转成「yyyy-MM-dd HH:mm」。 */
fun fmtTs(raw: String?): String {
    val s = raw?.trim().orEmpty()
    if (s.isEmpty() || s == "null" || s == "undefined") return "-"
    val v = s.toLongOrNull() ?: return s
    val ms = if (v in 1 until 100_000_000_000L) v * 1000 else v
    return fmtFull(ms)
}

fun fmtNum(d: Double): String =
    if (Math.abs(d - Math.round(d)) < 1e-9) Math.round(d).toString()
    else (Math.round(d * 100) / 100.0).toString()

fun parseD(s: String?): Double =
    s?.trim()?.toDoubleOrNull() ?: 0.0

fun safe(s: String?): String = s ?: ""

fun isBlocked(m: String?): Boolean {
    if (m == null) return false
    return m.contains("403") || m.contains("访问策略") || m.contains("返回网页") ||
        m.contains("非JSON") || m.contains("<!DOCTYPE") || m.contains("返回非JSON")
}
