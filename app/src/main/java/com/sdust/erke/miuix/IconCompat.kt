package com.sdust.erke.miuix

import androidx.compose.ui.graphics.vector.ImageVector
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.symbol.toImageVector
import java.util.concurrent.ConcurrentHashMap

// Miuix 0.9.5-rc03 起图标改为 VariableSymbol（连续字重矢量符号），
// 旧 ImageVector 图标集（icons/glass-icons）已移除；这里转成 ImageVector 并缓存。
private val symbolVectorCache = ConcurrentHashMap<VariableSymbol, ImageVector>()

fun VariableSymbol.asImageVector(): ImageVector =
    symbolVectorCache.getOrPut(this) { toImageVector() }
