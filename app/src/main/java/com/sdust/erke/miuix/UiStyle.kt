package com.sdust.erke.miuix

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.staticCompositionLocalOf

enum class UiStyle { MIUIX, COUI }

const val UI_STYLE_AUTO = "auto"
const val UI_STYLE_MIUIX = "miuix"
const val UI_STYLE_COUI = "coui"

fun readUiStyle(sp: SharedPreferences): String =
    sp.getString("ui_style", UI_STYLE_AUTO) ?: UI_STYLE_AUTO

/** auto 时按厂商选择：OPPO / realme / 一加 → COUI，其余 → MIUIX。 */
fun resolvedUiStyle(raw: String = UI_STYLE_AUTO): UiStyle = when (raw) {
    UI_STYLE_MIUIX -> UiStyle.MIUIX
    UI_STYLE_COUI -> UiStyle.COUI
    else -> if (vendorGroup() == VendorGroup.OPPO) UiStyle.COUI else UiStyle.MIUIX
}

private object UiStyleCache {
    @Volatile
    var value: UiStyle? = null
}

/** 进程内固定：同一进程所有 Activity 使用同一风格，切换后需重启进程生效。 */
fun currentUiStyle(context: Context): UiStyle =
    UiStyleCache.value ?: synchronized(UiStyleCache) {
        UiStyleCache.value ?: resolvedUiStyle(
            readUiStyle(context.getSharedPreferences("erke", Context.MODE_PRIVATE))
        ).also { UiStyleCache.value = it }
    }

fun resolveUiStyle(context: Context): UiStyle = currentUiStyle(context)

fun uiStyleIndex(style: String): Int = when (style) {
    UI_STYLE_MIUIX -> 1
    UI_STYLE_COUI -> 2
    else -> 0
}

fun uiStyleValue(index: Int): String = when (index) {
    1 -> UI_STYLE_MIUIX
    2 -> UI_STYLE_COUI
    else -> UI_STYLE_AUTO
}

fun uiStyleLabel(style: String): String = when (style) {
    UI_STYLE_MIUIX -> "MIUIX"
    UI_STYLE_COUI -> "COUI"
    else -> "自动（${if (resolvedUiStyle(style) == UiStyle.COUI) "COUI" else "MIUIX"}）"
}

val LocalUiStyle = staticCompositionLocalOf { UiStyle.MIUIX }
