package com.sdust.erke.miuix

import org.json.JSONObject

/**
 * 判定「思想政治与道德修养」中限定到班级的团日活动/团课。
 * 主判据：主办组织为行政班（如 机械电子工程2026-2_2026），organizationName 以 _四位年份 结尾。
 * 兜底：标题含班级编码等强特征；仅年级限定的院级活动不会被误判。
 */
object ClassLimitedFilter {
    const val TARGET_CLASSIFY = "思想政治与道德修养"

    val ORG_REGEX = Regex("""_\d{4}$""")

    val NAME_REGEX = Regex(
        """【[^】]*\d{2,4}\s*[-－—]\s*\d{1,2}(?:\s*[、,，]\s*\d{1,2})*[^】]*】""" +
            """|\d{2,4}\s*[-－—]\s*\d{1,2}(?:\s*[、,，]\s*\d{1,2})*(?=\s*(?:团支部|班|[】”"“\s]))""" +
            """|\d{2,4}\s*级\s*\d{1,2}\s*班|\d{2,4}\s*级\s*团支部""" +
            """|\d{2,4}\s*[-－—]\s*(?:拔尖|图灵|特色|创新|卓越|实验)班?|\d{2,4}\s*图灵""" +
            """|[一-龥]{2,6}\d{2}(?=】)"""
    )

    fun isClassLimited(o: JSONObject): Boolean {
        if (o.optString("classifyName") != TARGET_CLASSIFY) return false
        val org = o.optString("organizationName")
        if (ORG_REGEX.containsMatchIn(org)) return true
        return NAME_REGEX.containsMatchIn(o.optString("name"))
    }
}
