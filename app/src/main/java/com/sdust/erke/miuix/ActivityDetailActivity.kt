package com.sdust.erke.miuix

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.CalendarContract
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import io.github.suqi8.coui.kmp.blur.layerBackdrop as couiLayerBackdrop
import io.github.suqi8.coui.kmp.blur.rememberLayerBackdrop as couiRememberLayerBackdrop
import io.github.suqi8.coui.kmp.shader.isRuntimeShaderSupported as couiShaderSupported
import top.yukonga.miuix.kmp.blur.layerBackdrop as miuixLayerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop as miuixRememberLayerBackdrop
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported as miuixShaderSupported
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/** 活动详情页。 */
class ActivityDetailActivity : BaseActivity() {
    private lateinit var sp: SharedPreferences
    private val api = Api()
    private var id = 0
    private var fallbackName = ""
    private var myUserId = 0
    private var vpnOn = false
    private var vpnCookie = ""
    private val previewBmp = mutableStateOf<Bitmap?>(null)
    private val previewName = mutableStateOf("")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sp = getSharedPreferences("erke", MODE_PRIVATE)
        vpnOn = sp.getBoolean("use_vpn", false)
        vpnCookie = sp.getString("vpn_cookie", "") ?: ""
        api.setToken(sp.getString("token", ""))
        api.setVpn(sp.getBoolean("use_vpn", false), sp.getString("vpn_cookie", ""))
        id = intent.getIntExtra("id", 0)
        fallbackName = intent.getStringExtra("name") ?: ""
        val themeMode = readThemeMode(sp)
        val accent = sp.getInt("accent", DEFAULT_ACCENT)
        setContent {
            val dark = isDarkMode(themeMode)
            AppTheme(dark, accent) {
                SystemBarAppearance(dark)
                DetailScreen()
            }
        }
    }

    @Composable
    private fun DetailScreen() {
        val activity = this@ActivityDetailActivity
        val scope = rememberCoroutineScope()
        var detail by remember { mutableStateOf<JSONObject?>(null) }
        var loading by remember { mutableStateOf(false) }
        var loadError by remember { mutableStateOf<String?>(null) }
        var favSaved by remember { mutableStateOf(false) }
        var countdown by remember { mutableStateOf<String?>(null) }
        var countdownActive by remember { mutableStateOf(true) }
        var showEnrollConfirm by remember { mutableStateOf(false) }
        var showCancelConfirm by remember { mutableStateOf(false) }
        var cancelReason by remember { mutableStateOf("") }
        var recordsText by remember { mutableStateOf<String?>(null) }
        var showSign by remember { mutableStateOf(false) }
        var attachTarget by remember { mutableStateOf<JSONObject?>(null) }

        fun toast(s: String) {
            Toast.makeText(activity, s, Toast.LENGTH_SHORT).show()
        }

        fun load() {
            if (loading) return
            loading = true
            AppLog.i("Detail.load: id=$id")
            scope.launch {
                try {
                    if (myUserId == 0) {
                        try {
                            val info = withContext(Dispatchers.IO) { api.myInfo() }
                            myUserId = info.optJSONObject("data")?.optInt("id", 0) ?: 0
                        } catch (_: Exception) {
                        }
                    }
                    val d = withContext(Dispatchers.IO) { api.detail(id) }
                    detail = d
                    loadError = null
                    favSaved = Favorites.refreshIfSaved(activity, d, id)
                    AppLog.i("Detail.load: ok status=${d.optInt("status")} applyStatus=${d.optInt("applyStatus")}")
                } catch (e: Exception) {
                    AppLog.e("Detail.load failed: ${e.message}", e)
                    loadError = "加载详情失败：${e.message}"
                } finally {
                    loading = false
                }
            }
        }

        fun toggleFavorite() {
            val d = detail ?: return
            val saved = Favorites.toggle(activity, d, id)
            favSaved = saved
            toast(if (saved) "已收藏，可在「我的」里查看" else "已取消收藏")
        }

        fun manualEnroll() {
            val d = detail ?: return
            scope.launch {
                try {
                    val r = withContext(Dispatchers.IO) { api.enroll(id, JSONArray()) }
                    val code = r.optInt("code")
                    val msg = r.optString("msg")
                    val ok = code == 0 || msg.contains("已报") || msg.contains("重复")
                    val out = if (ok) "报名成功" else "报名失败：$msg（code=$code）"
                    toast(out)
                    Notify.post(activity, if (ok) "✅ 报名成功" else "报名未成功", out, id, true)
                    load()
                } catch (e: Exception) {
                    toast("报名失败：${e.message}")
                }
            }
        }

        fun cancelEnroll(reason: String) {
            scope.launch {
                try {
                    val r = withContext(Dispatchers.IO) { api.cancel(id, reason) }
                    val code = r.optInt("code")
                    val msg = r.optString("msg")
                    val out = if (code == 0) "已取消报名" else "取消失败：$msg（code=$code）"
                    toast(out)
                    Notify.post(activity, "报名状态更新", out, id, true)
                    load()
                } catch (e: Exception) {
                    toast("取消失败：${e.message}")
                }
            }
        }

        fun showRecords() {
            scope.launch {
                try {
                    val arr = withContext(Dispatchers.IO) { api.signRecords(myUserId, id) }
                    val sb = StringBuilder()
                    for (i in 0 until arr.length()) {
                        val r = arr.optJSONObject(i) ?: continue
                        val t = fmtTs(r.optString("signTime", r.optString("createTime", r.optString("time", ""))))
                        sb.append("• ").append(t).append('\n')
                    }
                    recordsText = if (sb.isEmpty()) "暂无签到/签退记录" else sb.toString()
                } catch (e: Exception) {
                    toast("打卡记录获取失败：${e.message}")
                }
            }
        }

        LaunchedEffect(id) { load() }

        LaunchedEffect(detail) {
            val d = detail ?: return@LaunchedEffect
            while (true) {
                val now = System.currentTimeMillis()
                val start = d.optLong("enrollStartTime")
                val end = d.optLong("enrollEndTime")
                if (start > 0 && now < start) {
                    countdownActive = true
                    countdown = "报名开始倒计时  ${fmtLeft(start - now)}"
                } else if (end > 0 && now < end) {
                    countdownActive = true
                    countdown = "报名截止倒计时  ${fmtLeft(end - now)}"
                } else if (start <= 0 && end <= 0) {
                    countdown = null
                    return@LaunchedEffect
                } else {
                    countdownActive = false
                    countdown = if (d.optInt("status") == 8) "报名已结束，活动已结束" else "报名已结束"
                    return@LaunchedEffect
                }
                delay(1000)
            }
        }

        BackHandler { finish() }

        val coui = isCouiStyle()
        val glassEnabled = sp.getBoolean("glass_ui", true)
        val glassSupported = remember {
            Build.VERSION.SDK_INT >= 33 &&
                if (coui) couiShaderSupported() else miuixShaderSupported()
        }
        val miuixBackdrop = if (!coui && glassEnabled && glassSupported) miuixRememberLayerBackdrop() else null
        val couiBackdrop = if (coui && glassEnabled && glassSupported) couiRememberLayerBackdrop() else null

        val d = detail
        val status = d?.optInt("status") ?: 0
        val applyStatus = d?.optInt("applyStatus") ?: 0

        AppScaffold(
            topBar = {
                AppTopBar(
                    title = "活动详情",
                    navigationIcon = {
                        AppIconButton(onClick = { finish() }) {
                            AppIcon(AppIcons.chevronBackward, contentDescription = "返回")
                        }
                    },
                    actions = {
                        if (d != null && applyStatus != 2) {
                            AppTextButton(text = "立即抢", onClick = { showEnrollConfirm = true })
                        }
                        AppIconButton(onClick = {
                            if (!loading) {
                                toast("刷新中…")
                                load()
                            }
                        }) {
                            AppIcon(AppIcons.refresh, contentDescription = "刷新")
                        }
                    },
                )
            },
            containerColor = AppDesign.colorScheme.surface,
        ) { padding ->
            CompositionLocalProvider(
                LocalMiuixBackdrop provides miuixBackdrop,
                LocalCouiBackdrop provides couiBackdrop,
                LocalMaterialEffects provides glassEnabled,
            ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .then(
                        when {
                            coui && couiBackdrop != null -> Modifier.couiLayerBackdrop(couiBackdrop)
                            !coui && miuixBackdrop != null -> Modifier.miuixLayerBackdrop(miuixBackdrop)
                            else -> Modifier
                        }
                    )
                    .background(AppDesign.colorScheme.surface),
            ) {
                when {
                    loadError != null -> AppText(
                        text = loadError ?: "",
                        color = AppDesign.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(18.dp),
                    )
                    d == null -> AppText(
                        text = "加载中…",
                        color = AppDesign.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(18.dp),
                    )
                    else -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item {
                            AppCard(modifier = Modifier.fillMaxWidth()) {
                                AppText(
                                    text = d.optString("name", fallbackName),
                                    style = AppDesign.textStyles.title3,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Row(
                                    modifier = Modifier.padding(top = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    StatusPill(statusName(status), statusColor(status))
                                    val classify = d.optString("classifyName")
                                    if (classify.isNotEmpty()) {
                                        TintChip(
                                            text = classify,
                                            fg = AppDesign.colorScheme.primary,
                                            bg = AppDesign.colorScheme.primary.copy(alpha = 0.12f),
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(modifier = Modifier.weight(1f)) {
                                        countdown?.let {
                                            AppText(
                                                text = it,
                                                style = AppDesign.textStyles.body1,
                                                fontWeight = FontWeight.Bold,
                                                color = if (countdownActive) AppDesign.colorScheme.primary
                                                else AppDesign.colorScheme.onSurfaceVariantSummary,
                                                maxLines = 1,
                                                softWrap = false,
                                                autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(
                                                    minFontSize = 10.sp,
                                                    maxFontSize = 17.sp,
                                                    stepSize = 1.sp,
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(
                                                        if (countdownActive) AppDesign.colorScheme.primary.copy(alpha = 0.12f)
                                                        else AppDesign.colorScheme.secondaryContainer
                                                    )
                                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                            )
                                        }
                                    }
                                    AppTextButton(
                                        text = if (favSaved) "★ 已收藏" else "☆ 收藏",
                                        onClick = { toggleFavorite() },
                                    )
                                }
                                DetailLine("举办单位：", d.optString("organizationName"))
                            }
                        }

                        item {
                            AppCard(modifier = Modifier.fillMaxWidth()) {
                                DetailLine("学时：", d.optString("hours"))
                                DetailLine(
                                    "报名时间：",
                                    "${fmtFull(d.optLong("enrollStartTime"))} ~ ${fmtFull(d.optLong("enrollEndTime"))}",
                                )
                                DetailLine(
                                    "活动时间：",
                                    "${fmtFull(d.optLong("startTime"))} ~ ${fmtFull(d.optLong("endTime"))}",
                                )
                                DetailLine("地点：", d.optString("address"))
                                DetailLine("学院限制：", namesOf(d.optJSONArray("collegeList")))
                                DetailLine("年级限制：", namesOf(d.optJSONArray("gradeList")))
                                DetailLine("性别限制：", genderText(d.optInt("genderLimit")))
                                val honest = d.optInt("honestLimit", 0)
                                if (honest > 0) DetailLine("诚信分要求：", "≥ $honest")
                                if (d.optString("unionOrganizer").isNotEmpty()) {
                                    DetailLine("联合主办：", d.optString("unionOrganizer"))
                                }
                                val mgr = d.optJSONObject("manager")
                                val contact = d.optString("contact")
                                DetailLine(
                                    "联系人：",
                                    (mgr?.optString("name") ?: "") +
                                        (if (contact.isEmpty()) "" else "（$contact）"),
                                )
                                QuotaBar(d.optInt("joinMemberCount"), d.optInt("peopleLimit"))
                            }
                        }

                        item {
                            AppCard(modifier = Modifier.fillMaxWidth()) {
                                AppText(
                                    text = "添加到系统日历",
                                    style = AppDesign.textStyles.body1,
                                    fontWeight = FontWeight.Bold,
                                )
                                AppText(
                                    text = "抢活动日程用报名时间，参加活动日程用活动时间",
                                    style = AppDesign.textStyles.footnote2,
                                    color = AppDesign.colorScheme.onSurfaceVariantSummary,
                                    modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
                                )
                                val actName = d.optString("name", fallbackName)
                                ActionButtonRow {
                                    ActionButton(
                                        text = "抢活动日程",
                                        onClick = {
                                            addCalendarEvent(
                                                "抢PU\"$actName\"",
                                                d.optLong("enrollStartTime"),
                                                d.optLong("enrollEndTime"),
                                                null,
                                            )
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                    ActionButton(
                                        text = "参加活动日程",
                                        onClick = {
                                            addCalendarEvent(
                                                "参加\"$actName\"",
                                                d.optLong("startTime"),
                                                d.optLong("endTime"),
                                                d.optString("address"),
                                            )
                                        },
                                        modifier = Modifier.weight(1f),
                                        primary = true,
                                    )
                                }
                            }
                        }

                        val intro = d.optString("introduce")
                        if (intro.isNotEmpty()) {
                            item {
                                AppCard(modifier = Modifier.fillMaxWidth()) {
                                    AppText(
                                        text = "活动简介",
                                        style = AppDesign.textStyles.body1,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    AppText(
                                        text = intro,
                                        style = AppDesign.textStyles.body2,
                                        color = AppDesign.colorScheme.onSurfaceVariantSummary,
                                        modifier = Modifier.padding(top = 6.dp),
                                    )
                                }
                            }
                        }

                        val att = d.optJSONArray("attachment")
                        if (att != null && att.length() > 0) {
                            item {
                                AppCard(modifier = Modifier.fillMaxWidth()) {
                                    AppText(
                                        text = "附件（${att.length()}）",
                                        style = AppDesign.textStyles.body1,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    for (i in 0 until att.length()) {
                                        val a = att.optJSONObject(i) ?: continue
                                        AppText(
                                            text = "· ${a.optString("name")}",
                                            color = AppDesign.colorScheme.primary,
                                            style = AppDesign.textStyles.body2,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { attachTarget = a }
                                                .padding(vertical = 7.dp),
                                        )
                                    }
                                }
                            }
                        }

                        if (applyStatus == 2) {
                            item {
                                AppCard(modifier = Modifier.fillMaxWidth()) {
                                    ActionButtonRow {
                                        ActionButton(
                                            text = "出示签到码",
                                            onClick = {
                                                if (myUserId == 0) {
                                                    toast("正在获取账号信息，请稍后再试")
                                                    load()
                                                } else {
                                                    showSign = true
                                                }
                                            },
                                            modifier = Modifier.weight(1f),
                                            primary = true,
                                        )
                                        ActionButton(
                                            text = "打卡记录",
                                            onClick = { showRecords() },
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (status == 5) {
                                            ActionButton(
                                                text = "取消报名",
                                                onClick = {
                                                    cancelReason = ""
                                                    showCancelConfirm = true
                                                },
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                    }
                                    if (status != 5) {
                                        AppText(
                                            text = "报名阶段已结束，不可取消报名",
                                            style = AppDesign.textStyles.footnote2,
                                            color = AppDesign.colorScheme.onSurfaceVariantSummary,
                                            modifier = Modifier.padding(top = 6.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                ConfirmDialog(
                    show = showEnrollConfirm,
                    title = "立即报名",
                    message = "确定立即报名该活动？",
                    confirmText = "立即报名",
                    dismissText = "取消",
                    onConfirm = {
                        showEnrollConfirm = false
                        manualEnroll()
                    },
                    onDismiss = { showEnrollConfirm = false },
                )

                ConfirmDialog(
                    show = showCancelConfirm,
                    title = "取消报名",
                    confirmText = "确定取消",
                    dismissText = "再想想",
                    onConfirm = {
                        showCancelConfirm = false
                        cancelEnroll(cancelReason.trim())
                    },
                    onDismiss = { showCancelConfirm = false },
                    extra = {
                        AppTextField(
                            value = cancelReason,
                            onValueChange = { cancelReason = it },
                            label = "取消原因（可留空）",
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    },
                )

                MessageDialog(
                    show = recordsText != null,
                    title = "打卡记录",
                    message = recordsText ?: "",
                    onDismiss = { recordsText = null },
                )

                if (showSign) {
                    SignQrDialog(
                        activityId = id,
                        userId = myUserId,
                        api = api,
                        onDismiss = { showSign = false },
                        onChanged = { load() },
                    )
                }

                val a = attachTarget
                SingleSelectDialog(
                    show = a != null,
                    title = a?.optString("name", "附件") ?: "附件",
                    options = listOf("预览 / 打开（不保存）", "下载到本机", "取消"),
                    selectedIndex = -1,
                    onSelect = { which ->
                        val target = a
                        attachTarget = null
                        when (which) {
                            0 -> target?.let { previewAttach(it) }
                            1 -> target?.let { downloadAttach(it) }
                        }
                    },
                    onDismiss = { attachTarget = null },
                )

                previewBmp.value?.let { bmp ->
                    DialogContainer(
                        show = true,
                        title = previewName.value,
                        onDismissRequest = { previewBmp.value = null },
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = previewName.value,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                                AppTextButton(
                                    text = "关闭",
                                    onClick = { previewBmp.value = null },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
            }
        }
    }

    private fun namesOf(arr: JSONArray?): String {
        if (arr == null || arr.length() == 0) return "不限"
        val sb = StringBuilder()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i)
            val n = o?.optString("name") ?: arr.optString(i)
            if (n.isNotEmpty()) {
                if (sb.isNotEmpty()) sb.append("、")
                sb.append(n)
            }
        }
        return if (sb.isEmpty()) "不限" else sb.toString()
    }

    private fun genderText(g: Int): String = when (g) {
        1 -> "男"
        2 -> "女"
        else -> "不限"
    }

    private fun addCalendarEvent(title: String, begin: Long, end: Long, location: String?) {
        if (begin <= 0 || end <= 0 || end <= begin) {
            Toast.makeText(this, "该活动时间信息不完整，无法创建日程", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val i = Intent(Intent.ACTION_INSERT)
                .setData(CalendarContract.Events.CONTENT_URI)
                .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, begin)
                .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, end)
                .putExtra(CalendarContract.Events.TITLE, title)
                .putExtra(CalendarContract.Events.DESCRIPTION, "来自二课助手")
            if (location != null) i.putExtra(CalendarContract.Events.EVENT_LOCATION, location)
            startActivity(i)
        } catch (e: Exception) {
            Toast.makeText(this, "未找到可用的日历应用", Toast.LENGTH_SHORT).show()
        }
    }

    private fun absUrl(u: String?): String {
        if (u == null) return ""
        if (u.startsWith("http")) return u
        if (u.startsWith("/")) return "https://ekta.sdust.edu.cn$u"
        return "https://ekta.sdust.edu.cn/$u"
    }

    private fun attachmentUrl(u: String?): String {
        val abs = absUrl(u)
        return if (vpnOn) VpnUrls.rewrite(abs) else abs
    }

    private fun extOf(name: String): String {
        val i = name.lastIndexOf('.')
        return if (i >= 0) name.substring(i + 1).lowercase(Locale.US) else ""
    }

    private fun guessMime(name: String): String = when (extOf(name)) {
        "jpg", "jpeg" -> "image/jpeg"
        "png" -> "image/png"
        "gif" -> "image/gif"
        "webp" -> "image/webp"
        "pdf" -> "application/pdf"
        "doc" -> "application/msword"
        "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        "xls" -> "application/vnd.ms-excel"
        "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        "ppt" -> "application/vnd.ms-powerpoint"
        "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
        "zip" -> "application/zip"
        "txt" -> "text/plain"
        else -> MimeTypeMap.getSingleton().getMimeTypeFromExtension(extOf(name)) ?: "application/octet-stream"
    }

    private fun downloadToCache(url: String, nm: String): File {
        var cur = attachmentUrl(url)
        var hops = 0
        val dir = File(cacheDir, "attach")
        if (!dir.exists()) dir.mkdirs()
        val safeName = nm.replace(Regex("[\\\\/:*?\"<>|]"), "_")
        val f = File(dir, safeName)
        while (true) {
            val c = URL(cur).openConnection() as HttpURLConnection
            c.connectTimeout = 15000
            c.readTimeout = 60000
            c.instanceFollowRedirects = false
            c.setRequestProperty("User-Agent", "Mozilla/5.0")
            if (vpnOn && vpnCookie.isNotEmpty() && cur.contains("webvpn.sdust.edu.cn")) {
                c.setRequestProperty("Cookie", vpnCookie)
                c.setRequestProperty("Referer", "https://webvpn.sdust.edu.cn/")
            }
            val tk = sp.getString("token", "") ?: ""
            if (tk.isNotEmpty()) c.setRequestProperty("Authorization", tk)
            val code = c.responseCode
            if (code in 300..399) {
                val loc = c.getHeaderField("Location")
                c.disconnect()
                if (loc.isNullOrEmpty() || ++hops > 6) throw IOException("附件重定向失败（HTTP $code）")
                cur = URL(URL(cur), loc).toString()
                continue
            }
            if (code >= 400) {
                c.disconnect()
                throw IOException("附件加载失败：HTTP $code")
            }
            c.inputStream.use { input: InputStream ->
                FileOutputStream(f).use { out ->
                    val buf = ByteArray(8192)
                    var n: Int
                    while (input.read(buf).also { n = it } > 0) out.write(buf, 0, n)
                }
            }
            c.disconnect()
            break
        }
        return f
    }

    private fun previewAttach(a: JSONObject) {
        val url = a.optString("url")
        val nm = a.optString("name", "附件")
        Toast.makeText(this, "加载中…", Toast.LENGTH_SHORT).show()
        Thread {
            try {
                val f = downloadToCache(url, nm)
                val mime = guessMime(nm)
                if (mime.startsWith("image/")) {
                    val bm = BitmapFactory.decodeFile(f.absolutePath)
                    runOnUiThread {
                        if (bm == null) Toast.makeText(this, "图片解析失败", Toast.LENGTH_SHORT).show()
                        else {
                            previewBmp.value = bm
                            previewName.value = nm
                        }
                    }
                } else {
                    runOnUiThread { openFile(f, mime, url) }
                }
            } catch (e: Exception) {
                runOnUiThread { Toast.makeText(this, "预览失败：${e.message}", Toast.LENGTH_SHORT).show() }
            }
        }.start()
    }

    private fun openFile(f: File, mime: String, url: String) {
        try {
            val u = FileProvider.getUriForFile(this, "$packageName.fileprovider", f)
            val i = Intent(Intent.ACTION_VIEW)
            i.setDataAndType(u, mime)
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(Intent.createChooser(i, "选择打开方式"))
        } catch (e: Exception) {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(attachmentUrl(url))))
            } catch (e2: Exception) {
                Toast.makeText(this, "无法打开：${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun downloadAttach(a: JSONObject) {
        try {
            val url = a.optString("url")
            val nm = a.optString("name", "附件")
            val req = DownloadManager.Request(Uri.parse(attachmentUrl(url)))
            val safeName = nm.replace(Regex("[\\\\/:*?\"<>|]"), "_")
            req.setTitle(nm)
            req.addRequestHeader("User-Agent", "Mozilla/5.0")
            if (vpnOn && vpnCookie.isNotEmpty()) {
                req.addRequestHeader("Cookie", vpnCookie)
                req.addRequestHeader("Referer", "https://webvpn.sdust.edu.cn/")
            }
            req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            req.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, safeName)
            val dm = getSystemService(DOWNLOAD_SERVICE) as DownloadManager
            dm.enqueue(req)
            Toast.makeText(this, "已开始下载到“下载”目录", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "下载失败：${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    // Compose 状态在 Activity 字段中安全读写
}

private fun fmtLeft(ms: Long): String {
    var s = Math.max(0, ms / 1000)
    val d = s / 86400
    s %= 86400
    val h = s / 3600
    s %= 3600
    val m = s / 60
    s %= 60
    val sb = StringBuilder()
    if (d > 0) sb.append(d).append("天 ")
    sb.append(String.format(Locale.US, "%02d:%02d:%02d", h, m, s))
    return sb.toString()
}

@Composable
private fun DetailLine(label: String, value: String) {
    AppText(
        text = label + value,
        style = AppDesign.textStyles.body2,
        color = AppDesign.colorScheme.onSurface,
        modifier = Modifier.padding(vertical = 3.dp),
    )
}

@Composable
private fun TintChip(text: String, fg: Color, bg: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .padding(horizontal = 9.dp, vertical = 2.dp),
    ) {
        AppText(text = text, color = fg, fontSize = 11.sp)
    }
}
