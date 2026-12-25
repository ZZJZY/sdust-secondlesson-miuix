package com.sdust.erke.miuix

import android.os.Build

/** 厂商分组，只读取 Build.MANUFACTURER，规则与保活页的机型提示保持一致。 */
enum class VendorGroup { XIAOMI, HUAWEI, OPPO, VIVO, MEIZU, OTHER }

fun vendorGroup(): VendorGroup {
    val m = (Build.MANUFACTURER ?: "").lowercase()
    return when {
        m.contains("xiaomi") || m.contains("redmi") || m.contains("poco") -> VendorGroup.XIAOMI
        m.contains("huawei") || m.contains("honor") -> VendorGroup.HUAWEI
        m.contains("oppo") || m.contains("realme") || m.contains("oneplus") -> VendorGroup.OPPO
        m.contains("vivo") || m.contains("iqoo") -> VendorGroup.VIVO
        m.contains("meizu") -> VendorGroup.MEIZU
        else -> VendorGroup.OTHER
    }
}

fun manufacturerName(): String = Build.MANUFACTURER ?: "本机"
