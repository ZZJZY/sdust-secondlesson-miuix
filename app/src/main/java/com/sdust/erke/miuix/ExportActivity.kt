package com.sdust.erke.miuix

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger

data class ActivityExportResult(val file: File, val count: Int, val detailFailed: Int)

object ActivityExporter {
    private const val STATUS = "4,5,6,7,8"
    private const val PAGE_SIZE = 200
    private const val MAX_PAGES = 200
    private const val DETAIL_PARALLELISM = 6

    fun export(context: Context, onProgress: (String) -> Unit): ActivityExportResult {
        val sp = context.getSharedPreferences("erke", Context.MODE_PRIVATE)
        val token = sp.getString("token", "") ?: ""
        if (token.isEmpty()) throw IOException("未登录：缺少 token")
        val api = Api()
        api.setToken(token)
        api.setVpn(sp.getBoolean("use_vpn", false), sp.getString("vpn_cookie", "") ?: "")

        val all = LinkedHashMap<Int, JSONObject>()
        var page = 1
        while (page <= MAX_PAGES) {
            onProgress("获取活动列表：第 $page 页（已 ${all.size} 个）")
            val data = api.listActivitiesData(STATUS, page, PAGE_SIZE)
            val list = data.optJSONArray("list").toJsonList()
            if (list.isEmpty()) break
            var added = 0
            for (o in list) {
                val id = o.optInt("id")
                if (id > 0 && !all.containsKey(id)) {
                    all[id] = o
                    added++
                }
            }
            if (added == 0) break
            val total = data.optInt("total", -1)
            if (total > 0 && all.size >= total) break
            if (total <= 0 && list.size < PAGE_SIZE) break
            page++
        }
        if (all.isEmpty()) throw IOException("未获取到任何活动")
        val entries = all.values.toList()

        val details = arrayOfNulls<JSONObject>(entries.size)
        val errors = arrayOfNulls<String>(entries.size)
        val done = AtomicInteger(0)
        runBlocking {
            val sem = Semaphore(DETAIL_PARALLELISM)
            entries.mapIndexed { idx, o ->
                async(Dispatchers.IO) {
                    sem.withPermit {
                        val id = o.optInt("id")
                        try {
                            var last: Exception? = null
                            for (attempt in 1..2) {
                                try {
                                    details[idx] = api.detail(id)
                                    last = null
                                    break
                                } catch (e: Exception) {
                                    last = e
                                }
                            }
                            if (last != null) throw last
                        } catch (e: Exception) {
                            errors[idx] = e.message ?: e.javaClass.simpleName
                        }
                        val d = done.incrementAndGet()
                        if (d == entries.size || d % 10 == 0) {
                            onProgress("获取活动详情：$d / ${entries.size}")
                        }
                    }
                }
            }.awaitAll()
        }

        val arr = JSONArray()
        var failed = 0
        entries.forEachIndexed { idx, summary ->
            val item = JSONObject(summary.toString())
            val d = details[idx]
            if (d != null) {
                item.put("detail", d)
            } else {
                failed++
                item.put("detail", JSONObject.NULL)
                item.put("detailError", errors[idx] ?: "unknown")
            }
            arr.put(item)
        }

        val versionName = try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""
        } catch (_: Exception) {
            ""
        }
        val versionCode = try {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            if (Build.VERSION.SDK_INT >= 28) info.longVersionCode
            else @Suppress("DEPRECATION") info.versionCode.toLong()
        } catch (_: Exception) {
            -1L
        }
        val now = System.currentTimeMillis()
        val root = JSONObject()
        root.put("exportedAt", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", Locale.CHINA).format(Date(now)))
        root.put("exportedAtMs", now)
        root.put("account", sp.getString("user", "") ?: "")
        root.put("appVersion", versionName)
        root.put("versionCode", versionCode)
        root.put("statusFilter", STATUS)
        root.put("activityCount", arr.length())
        root.put("detailFailed", failed)
        root.put("activities", arr)

        val dir = File(context.getExternalFilesDir(null) ?: context.filesDir, "exports")
        if (!dir.exists() && !dir.mkdirs()) throw IOException("无法创建导出目录：${dir.absolutePath}")
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.CHINA).format(Date(now))
        val file = File(dir, "activities-$stamp.json")
        file.writeText(root.toString(2), Charsets.UTF_8)
        return ActivityExportResult(file, arr.length(), failed)
    }
}

class ExportActivity : BaseActivity() {
    private var accent = DEFAULT_ACCENT

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val sp = getSharedPreferences("erke", MODE_PRIVATE)
        val themeMode = readThemeMode(sp)
        accent = sp.getInt("accent", DEFAULT_ACCENT)
        if (!Accounts.isDev(this)) {
            finish()
            return
        }
        setContent {
            val dark = isDarkMode(themeMode)
            AppTheme(dark, accent) {
                SystemBarAppearance(dark)
                BackHandler { finish() }
                ExportScreen()
            }
        }
    }

    @Composable
    private fun ExportScreen() {
        val activity = this@ExportActivity
        val scope = rememberCoroutineScope()
        var running by remember { mutableStateOf(false) }
        var progress by remember { mutableStateOf("") }
        var result by remember { mutableStateOf<ActivityExportResult?>(null) }
        var error by remember { mutableStateOf<String?>(null) }

        fun startExport() {
            if (running) return
            running = true
            progress = "准备导出…"
            result = null
            error = null
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    runCatching {
                        ActivityExporter.export(activity) { msg ->
                            activity.runOnUiThread { progress = msg }
                        }
                    }
                }
                running = false
                res.onSuccess {
                    result = it
                    progress = ""
                    AppLog.i("ExportActivity: exported ${it.count} activities, detailFailed=${it.detailFailed}")
                }.onFailure {
                    error = it.message ?: it.javaClass.simpleName
                    progress = ""
                    AppLog.e("ExportActivity failed: ${it.message}", it)
                }
            }
        }

        LaunchedEffect(Unit) { startExport() }

        AppScaffold(
            topBar = {
                AppTopBar(
                    title = "导出所有活动",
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
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AppText(
                        text = "开发者选项：分页拉取活动广场全部活动（状态 4,5,6,7,8），逐个获取详情，合并后保存为 JSON 文件。list 原始字段保留在每项顶层，详情放在 detail 字段。",
                        style = AppDesign.textStyles.footnote1,
                        color = AppDesign.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(horizontal = 2.dp),
                    )
                    if (running) {
                        AppCard {
                            AppText(text = progress.ifEmpty { "导出中…" }, style = AppDesign.textStyles.body1)
                        }
                    }
                    error?.let { msg ->
                        AppCard {
                            AppText(
                                text = "导出失败：$msg",
                                style = AppDesign.textStyles.body1,
                                fontWeight = FontWeight.Bold,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                AppButton(onClick = { startExport() }, modifier = Modifier.weight(1f)) {
                                    AppText("重试")
                                }
                            }
                        }
                    }
                    result?.let { res ->
                        AppCard {
                            AppText(
                                text = "导出成功",
                                style = AppDesign.textStyles.body1,
                                fontWeight = FontWeight.Bold,
                            )
                            AppText(
                                text = "活动数：${res.count}（详情失败 ${res.detailFailed}）",
                                style = AppDesign.textStyles.footnote1,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                            AppText(
                                text = "文件：${res.file.absolutePath}",
                                style = AppDesign.textStyles.footnote1,
                                color = AppDesign.colorScheme.onSurfaceVariantSummary,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                AppButton(
                                    onClick = { shareFile(res.file) },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    AppText("分享 JSON")
                                }
                                AppTextButton(
                                    text = "复制路径",
                                    onClick = {
                                        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("导出路径", res.file.absolutePath))
                                        Toast.makeText(activity, "路径已复制", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                    if (!running) {
                        AppTextButton(
                            text = "重新导出",
                            onClick = { startExport() },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !running,
                        )
                    }
                }
            }
        }
    }

    private fun shareFile(file: File) {
        try {
            val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
            val i = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(i, "分享活动 JSON"))
        } catch (e: Exception) {
            Toast.makeText(this, "分享失败：${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}
