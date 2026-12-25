package com.sdust.erke.miuix

import android.app.Activity
import android.app.DownloadManager
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.pm.PackageInfoCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.net.HttpURLConnection
import java.net.URL

private const val UPSTREAM_REPO = "https://github.com/a1544676809/sdust-secondlesson"

private fun openExternal(activity: Activity, url: String) {
    try {
        activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: Exception) {
        Toast.makeText(activity, "无法打开链接", Toast.LENGTH_SHORT).show()
    }
}

private data class UpdateInfo(
    val tag: String,
    val name: String,
    val body: String,
    val apkUrl: String,
    val htmlUrl: String,
)

private const val GH_PROXY_PREFIX = "https://gh-proxy.com/"
private const val RELEASE_API_PATH = "repos/ZZJZY/sdust-secondlesson/releases/latest"

private fun fetchLatestRelease(): UpdateInfo {
    val endpoints = listOf(
        "https://api.github.com/$RELEASE_API_PATH" to false,
        GH_PROXY_PREFIX + "https://api.github.com/$RELEASE_API_PATH" to true,
    )
    var lastError: Exception? = null
    for ((url, viaMirror) in endpoints) {
        try {
            return fetchReleaseFrom(url, viaMirror)
        } catch (e: Exception) {
            lastError = e
        }
    }
    throw lastError ?: java.io.IOException("无法连接 GitHub，直连与镜像均失败")
}

private fun fetchReleaseFrom(url: String, viaMirror: Boolean): UpdateInfo {
    val conn = URL(url).openConnection() as HttpURLConnection
    conn.connectTimeout = 15000
    conn.readTimeout = 20000
    conn.setRequestProperty("Accept", "application/vnd.github+json")
    conn.setRequestProperty("User-Agent", "ErkeMiuix")
    try {
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val text = stream?.bufferedReader()?.use { it.readText() } ?: ""
        if (code !in 200..299) throw java.io.IOException("HTTP $code")
        val j = JSONObject(text)
        val tag = j.optString("tag_name")
        var apk = ""
        val assets = j.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val a = assets.optJSONObject(i) ?: continue
                if (a.optString("name").endsWith(".apk", ignoreCase = true)) {
                    apk = a.optString("browser_download_url")
                    break
                }
            }
        }
        if (viaMirror && apk.isNotEmpty()) apk = GH_PROXY_PREFIX + apk
        return UpdateInfo(
            tag = tag,
            name = j.optString("name").ifBlank { tag },
            body = j.optString("body"),
            apkUrl = apk,
            htmlUrl = j.optString("html_url"),
        )
    } finally {
        conn.disconnect()
    }
}

private fun isNewerVersion(latest: String, current: String): Boolean {
    fun nums(s: String) = Regex("\\d+").findAll(s).map { it.value.toInt() }.toList()
    val a = nums(latest)
    val b = nums(current)
    for (i in 0 until maxOf(a.size, b.size)) {
        val x = a.getOrElse(i) { 0 }
        val y = b.getOrElse(i) { 0 }
        if (x != y) return x > y
    }
    return false
}

private fun downloadUpdate(activity: Activity, info: UpdateInfo) {
    if (info.apkUrl.isBlank()) {
        openExternal(activity, info.htmlUrl)
        return
    }
    try {
        val dm = activity.getSystemService(Activity.DOWNLOAD_SERVICE) as DownloadManager
        val req = DownloadManager.Request(Uri.parse(info.apkUrl))
            .setTitle("二课助手 ${info.tag}")
            .setMimeType("application/vnd.android.package-archive")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalPublicDir(
                Environment.DIRECTORY_DOWNLOADS,
                "erke-${info.tag.replace(Regex("[^0-9A-Za-z._-]"), "_")}.apk",
            )
        dm.enqueue(req)
        Toast.makeText(activity, "已开始下载，可在通知栏查看", Toast.LENGTH_SHORT).show()
    } catch (_: Exception) {
        openExternal(activity, info.apkUrl)
    }
}

/** 关于页：版本信息、上游开源项目与致谢入口。 */
class AboutActivity : BaseActivity() {
    private var accent = DEFAULT_ACCENT
    private var versionName = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val sp = getSharedPreferences("erke", MODE_PRIVATE)
        val themeMode = readThemeMode(sp)
        accent = sp.getInt("accent", DEFAULT_ACCENT)
        val version = try {
            val info = packageManager.getPackageInfo(packageName, 0)
            versionName = info.versionName ?: ""
            "v${info.versionName} (${PackageInfoCompat.getLongVersionCode(info)})"
        } catch (_: Exception) {
            ""
        }
        setContent {
            val dark = isDarkMode(themeMode)
            AppTheme(dark, accent) {
                SystemBarAppearance(dark)
                BackHandler { finish() }
                AboutScreen(version) {
                    startActivity(Intent(this, OssCreditsActivity::class.java))
                }
            }
        }
    }

    @Composable
    private fun AboutScreen(version: String, onOpenCredits: () -> Unit) {
        val activity = this@AboutActivity
        var versionTaps by remember { mutableStateOf(0) }
        var checking by remember { mutableStateOf(false) }
        var updateInfo by remember { mutableStateOf<UpdateInfo?>(null) }
        val scope = rememberCoroutineScope()

        fun checkUpdate() {
            if (checking) return
            checking = true
            scope.launch {
                try {
                    val info = withContext(Dispatchers.IO) { fetchLatestRelease() }
                    if (isNewerVersion(info.tag, versionName)) {
                        updateInfo = info
                    } else {
                        Toast.makeText(
                            activity,
                            "已是最新版本 ${version.ifBlank { versionName }}",
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                } catch (e: Exception) {
                    Toast.makeText(activity, "检查更新失败：${e.message}", Toast.LENGTH_LONG).show()
                } finally {
                    checking = false
                }
            }
        }

        AppScaffold(
            topBar = {
                AppTopBar(
                    title = "关于",
                    navigationIcon = {
                        AppIconButton(onClick = { finish() }) {
                            AppIcon(AppIcons.chevronBackward, contentDescription = "返回")
                        }
                    },
                )
            },
            containerColor = AppDesign.colorScheme.surface,
        ) { padding ->
            Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AppCard {
                    AppText(
                        text = "二课助手",
                        style = AppDesign.textStyles.title3,
                        fontWeight = FontWeight.Bold,
                    )
                    AppText(
                        text = version,
                        style = AppDesign.textStyles.footnote1,
                        color = AppDesign.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .clickable {
                                if (Accounts.isDev(activity)) {
                                    Toast.makeText(activity, "开发者选项已开启", Toast.LENGTH_SHORT).show()
                                    return@clickable
                                }
                                versionTaps++
                                val left = 7 - versionTaps
                                when {
                                    left <= 0 -> {
                                        Accounts.setDev(activity, true)
                                        Toast.makeText(activity, "开发者选项已开启", Toast.LENGTH_LONG).show()
                                    }
                                    versionTaps >= 4 -> Toast.makeText(
                                        activity,
                                        "再点 $left 次开启开发者选项",
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                            },
                    )
                    AppText(
                        text = "山东科技大学第二课堂活动查询与报名工具，Miuix 材质界面分支。",
                        style = AppDesign.textStyles.body2,
                        color = AppDesign.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(top = 10.dp),
                    )
                }

                AppCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
                    LinkRow(
                        title = if (checking) "正在检查更新…" else "检查更新",
                        summary = "从 GitHub Release 获取最新版本与更新日志",
                        onClick = { checkUpdate() },
                    )
                }

                AppCard {
                    AppText(
                        text = "二课助手的诞生离不开 a1544676809/sdust-secondlesson 开放源代码项目以及其他开放源代码软件。",
                        style = AppDesign.textStyles.body2,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                    LinkRow(
                        title = "上游开放源代码项目",
                        summary = "github.com/a1544676809/sdust-secondlesson",
                        onClick = { openExternal(activity, UPSTREAM_REPO) },
                    )
                }

                AppCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
                    LinkRow(
                        title = "开放源代码致谢",
                        summary = "本应用使用的开源项目与许可",
                        onClick = onOpenCredits,
                    )
                }

                AppText(
                    text = "本应用仅供学习与个人使用，与学校官方无关。",
                    style = AppDesign.textStyles.footnote2,
                    color = AppDesign.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                )
            }

            updateInfo?.let { info ->
                ConfirmDialog(
                    show = true,
                    title = "发现新版本 ${info.tag}",
                    confirmText = "下载更新",
                    dismissText = "取消",
                    onConfirm = {
                        downloadUpdate(activity, info)
                        updateInfo = null
                    },
                    onDismiss = { updateInfo = null },
                    extra = {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 360.dp)
                                .verticalScroll(rememberScrollState()),
                        ) {
                            AppText(
                                text = info.body.ifBlank { "本次发布没有填写更新说明。" },
                                style = AppDesign.textStyles.footnote1,
                            )
                        }
                    },
                )
            }
            }
        }
    }
}

private data class OssEntry(
    val name: String,
    val license: String,
    val description: String,
    val url: String,
)

private val OSS_ENTRIES = listOf(
    OssEntry(
        name = "sdust-secondlesson",
        license = "GPL-3.0",
        description = "二课助手原项目，接口调用方式与交互设计的重要参考。",
        url = UPSTREAM_REPO,
    ),
    OssEntry(
        name = "Miuix",
        license = "Apache-2.0",
        description = "HyperOS 风格的 Compose UI 组件、图标、模糊与 OS4 玻璃材质。",
        url = "https://github.com/compose-miuix-ui/miuix",
    ),
    OssEntry(
        name = "COUI",
        license = "Apache-2.0",
        description = "ColorOS 17 风格的 Compose UI 组件、图标与材质模糊。",
        url = "https://github.com/suqi8/COUI",
    ),
    OssEntry(
        name = "material-color-utilities",
        license = "Apache-2.0",
        description = "COUI 动态取色使用的 Material 颜色工具库。",
        url = "https://github.com/material-foundation/material-color-utilities",
    ),
    OssEntry(
        name = "Jetpack Compose / Compose Multiplatform",
        license = "Apache-2.0",
        description = "声明式界面框架与运行时，本应用全部界面基于它构建。",
        url = "https://www.jetbrains.com/compose-multiplatform/",
    ),
    OssEntry(
        name = "AndroidX",
        license = "Apache-2.0",
        description = "Activity、Core 等 Android 官方基础库。",
        url = "https://developer.android.com/jetpack/androidx",
    ),
    OssEntry(
        name = "Kotlin / kotlinx.coroutines",
        license = "Apache-2.0",
        description = "开发语言与协程库，负责异步网络与界面逻辑。",
        url = "https://kotlinlang.org",
    ),
    OssEntry(
        name = "ZXing",
        license = "Apache-2.0",
        description = "二维码生成，用于活动签到码展示。",
        url = "https://github.com/zxing/zxing",
    ),
    OssEntry(
        name = "Rhino",
        license = "MPL-2.0",
        description = "开发者选项中的 JavaScript 脚本引擎。",
        url = "https://github.com/mozilla/rhino",
    ),
)

/** 开放源代码致谢页。 */
class OssCreditsActivity : BaseActivity() {
    private var accent = DEFAULT_ACCENT

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val sp = getSharedPreferences("erke", MODE_PRIVATE)
        val themeMode = readThemeMode(sp)
        accent = sp.getInt("accent", DEFAULT_ACCENT)
        setContent {
            val dark = isDarkMode(themeMode)
            AppTheme(dark, accent) {
                SystemBarAppearance(dark)
                BackHandler { finish() }
                CreditsScreen()
            }
        }
    }

    @Composable
    private fun CreditsScreen() {
        val activity = this@OssCreditsActivity
        AppScaffold(
            topBar = {
                AppTopBar(
                    title = "开源致谢",
                    navigationIcon = {
                        AppIconButton(onClick = { finish() }) {
                            AppIcon(AppIcons.chevronBackward, contentDescription = "返回")
                        }
                    },
                )
            },
            containerColor = AppDesign.colorScheme.surface,
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AppText(
                    text = "感谢以下开放源代码项目的作者与贡献者。二课助手能够运行，离不开他们持续而慷慨的付出。",
                    style = AppDesign.textStyles.body2,
                    color = AppDesign.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                )
                OSS_ENTRIES.forEach { entry ->
                    AppCard(onClick = { openExternal(activity, entry.url) }) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            AppText(
                                text = entry.name,
                                style = AppDesign.textStyles.body1,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                            )
                            AppText(
                                text = entry.license,
                                style = AppDesign.textStyles.footnote2,
                                color = AppDesign.colorScheme.primary,
                            )
                        }
                        AppText(
                            text = entry.description,
                            style = AppDesign.textStyles.footnote1,
                            color = AppDesign.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                AppText(
                    text = "以上项目的完整许可文本可在各自的项目主页查看。",
                    style = AppDesign.textStyles.footnote2,
                    color = AppDesign.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }
    }
}
