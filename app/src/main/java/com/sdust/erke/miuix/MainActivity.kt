package com.sdust.erke.miuix

import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarItem
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import androidx.compose.ui.graphics.luminance
import io.github.suqi8.coui.kmp.blur.MaterialBlurDefaults
import io.github.suqi8.coui.kmp.blur.couiMaterialBlur
import io.github.suqi8.coui.kmp.blur.layerBackdrop as couiLayerBackdrop
import io.github.suqi8.coui.kmp.blur.rememberLayerBackdrop as couiRememberLayerBackdrop
import io.github.suqi8.coui.kmp.overlay.OverlayBottomSheet as CouiOverlayBottomSheet
import io.github.suqi8.coui.kmp.shader.isRuntimeShaderSupported as couiShaderSupported
import top.yukonga.miuix.kmp.blur.layerBackdrop as miuixLayerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop as miuixRememberLayerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported as miuixShaderSupported
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.util.Calendar

class MainActivity : BaseActivity() {
    private lateinit var sp: SharedPreferences
    private val api = Api()
    private var myUserId = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sp = getSharedPreferences("erke", MODE_PRIVATE)
        val tk = sp.getString("token", "") ?: ""
        if (tk.isEmpty()) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }
        api.setToken(tk)
        api.setVpn(sp.getBoolean("use_vpn", false), sp.getString("vpn_cookie", ""))
        AppLog.i("Main.onCreate: tokenPresent=true user=${(sp.getString("user", "") ?: "").isNotEmpty()}")
        setContent {
            var themeMode by remember { mutableStateOf(readThemeMode(sp)) }
            var accent by remember { mutableIntStateOf(sp.getInt("accent", DEFAULT_ACCENT)) }
            val dark = isDarkMode(themeMode)
            AppTheme(dark, accent) {
                SystemBarAppearance(dark)
                MainScreen(
                    themeMode = themeMode,
                    onThemeModeChange = { themeMode = it },
                    accent = accent,
                    onAccentChange = { accent = it },
                )
            }
        }
    }

    @Composable
    private fun MainScreen(
        themeMode: String,
        onThemeModeChange: (String) -> Unit,
        accent: Int,
        onAccentChange: (Int) -> Unit,
    ) {
        val activity = this@MainActivity
        val scope = rememberCoroutineScope()
        var tab by remember { mutableIntStateOf(0) }
        var status by remember { mutableStateOf("") }

        var myList by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
        var myDetails by remember { mutableStateOf<Map<Int, JSONObject>>(emptyMap()) }
        var allActivities by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
        var profile by remember { mutableStateOf<JSONObject?>(null) }
        var categories by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
        var favorites by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
        var unread by remember { mutableIntStateOf(0) }

        var keyword by remember { mutableStateOf("") }
        var fClass by remember { mutableStateOf<Set<String>>(emptySet()) }
        var fStatus by remember { mutableStateOf<Set<Int>>(emptySet()) }
        var fOrg by remember { mutableStateOf<Set<String>>(emptySet()) }
        var fHours by remember { mutableStateOf<Set<String>>(emptySet()) }
        var sort by remember { mutableIntStateOf(0) }
        var timeFilter by remember { mutableIntStateOf(0) }
        var hideClassLimited by remember { mutableStateOf(false) }

        var showSettings by remember { mutableStateOf(false) }
        var showVpnPrompt by remember { mutableStateOf(false) }
        var showKeepAlivePrompt by remember { mutableStateOf(false) }
        var enrollTarget by remember { mutableStateOf<JSONObject?>(null) }
        var cancelTarget by remember { mutableStateOf<JSONObject?>(null) }
        var recordsText by remember { mutableStateOf<String?>(null) }
        var signActivity by remember { mutableIntStateOf(0) }
        var vpnOn by remember { mutableStateOf(sp.getBoolean("use_vpn", false)) }
        var floatNav by remember { mutableStateOf(sp.getBoolean("float_nav", true)) }
        var blurBars by remember { mutableStateOf(sp.getBoolean("blur_bars", true)) }
        var glassUi by remember { mutableStateOf(sp.getBoolean("glass_ui", true)) }

        val coui = isCouiStyle()
        val shaderCapable = remember {
            Build.VERSION.SDK_INT >= 33 &&
                if (coui) couiShaderSupported() else miuixShaderSupported()
        }
        val useBlur = !coui && !glassUi && blurBars && floatNav && Build.VERSION.SDK_INT >= 33
        val effectsNeeded = (glassUi || useBlur) && shaderCapable
        val miuixBackdrop = if (!coui && effectsNeeded) miuixRememberLayerBackdrop() else null
        val couiBackdrop = if (coui && effectsNeeded) couiRememberLayerBackdrop() else null
        val barBlurModifier = when {
            !floatNav -> Modifier
            coui && glassUi && couiBackdrop != null ->
                Modifier.couiMaterialBlur(
                    couiBackdrop,
                    MaterialBlurDefaults.bottomSheet(AppDesign.colorScheme.background.luminance() < 0.5f),
                    RoundedCornerShape(28.dp),
                )
            !coui && !glassUi && blurBars && miuixBackdrop != null ->
                Modifier.textureBlur(miuixBackdrop, RoundedCornerShape(28.dp), blurRadius = 55f)
            else -> Modifier
        }

        fun toast(s: String) {
            Toast.makeText(activity, s, Toast.LENGTH_SHORT).show()
        }

        fun updateBell() {
            unread = Notify.unread(activity)
        }

        fun loadFavorites() {
            favorites = Favorites.list(activity).toJsonList()
        }

        fun refreshMy() {
            AppLog.i("Main.refreshMy: start")
            scope.launch {
                try {
                    if (myUserId == 0) {
                        val info = withContext(Dispatchers.IO) { api.myInfo() }
                        myUserId = info.optJSONObject("data")?.optInt("id", 0) ?: 0
                        AppLog.i("Main.refreshMy: myUserId=$myUserId")
                    }
                    val data = withContext(Dispatchers.IO) { api.myList() }
                    val list = data.optJSONArray("list").toJsonList()
                    myList = list
                    status = "我的活动：${list.size} 个"
                    AppLog.i("Main.refreshMy: ${list.size} items")
                    myDetails = emptyMap()
                    list.forEach { o ->
                        val id = o.optInt("id")
                        if (id > 0) scope.launch {
                            try {
                                val d = withContext(Dispatchers.IO) { api.detail(id) }
                                myDetails = myDetails + (id to d)
                            } catch (e: Exception) {
                                AppLog.w("Main.refreshMy detail($id) failed: ${e.message}")
                            }
                        }
                    }
                } catch (e: Exception) {
                    val m = e.message
                    AppLog.e("Main.refreshMy failed: $m", e)
                    if (isBlocked(m)) {
                        status = "我的活动：网络受限"
                        showVpnPrompt = true
                    } else {
                        status = "我的活动刷新失败：$m"
                    }
                }
            }
        }

        fun refreshActivities() {
            AppLog.i("Main.refreshActivities: start")
            scope.launch {
                try {
                    val arr = withContext(Dispatchers.IO) { api.listActivities("4,5,6,7,8") }
                    val list = arr.toJsonList()
                    allActivities = list
                    status = "活动数：${list.size}"
                    AppLog.i("Main.refreshActivities: ${list.size} items")
                } catch (e: Exception) {
                    val m = e.message
                    AppLog.e("Main.refreshActivities failed: $m", e)
                    if (isBlocked(m)) {
                        status = "活动广场：网络受限"
                        showVpnPrompt = true
                    } else {
                        status = "刷新失败：$m"
                    }
                }
            }
        }

        fun refreshProfile() {
            AppLog.i("Main.refreshProfile: start")
            loadFavorites()
            scope.launch {
                try {
                    // 收藏活动也重新拉取详情（状态/名额/时间），单个失败不影响其他刷新
                    val favIds = Favorites.list(activity).let { arr ->
                        (0 until arr.length()).mapNotNull { i ->
                            arr.optJSONObject(i)?.optInt("id")?.takeIf { it > 0 }
                        }
                    }
                    if (favIds.isNotEmpty()) {
                        val details = favIds.map { fid ->
                            async(Dispatchers.IO) {
                                fid to try {
                                    api.detail(fid)
                                } catch (_: Exception) {
                                    null
                                }
                            }
                        }.awaitAll()
                        details.forEach { (fid, d) ->
                            if (d != null) Favorites.refreshIfSaved(activity, d, fid)
                        }
                        loadFavorites()
                        AppLog.i("Main.refreshProfile: favorites=${favIds.size}")
                    }

                    val info = withContext(Dispatchers.IO) { api.myInfo() }
                    val cats = withContext(Dispatchers.IO) { api.achievementByClassify() }
                    profile = info.optJSONObject("data")
                    categories = cats.toJsonList()
                    status = ""
                    AppLog.i("Main.refreshProfile: categories=${categories.size}")
                } catch (e: Exception) {
                    val m = e.message
                    AppLog.e("Main.refreshProfile failed: $m", e)
                    if (isBlocked(m)) {
                        status = "我的：网络受限"
                        showVpnPrompt = true
                    } else {
                        status = "我的加载失败：$m"
                    }
                }
            }
        }

        fun setTab(i: Int) {
            AppLog.i("Main.setTab: $i")
            tab = i
            when (i) {
                0 -> refreshMy()
                1 -> refreshActivities()
                2 -> refreshProfile()
            }
        }

        fun showSignQr(id: Int) {
            if (myUserId == 0) {
                scope.launch {
                    try {
                        val info = withContext(Dispatchers.IO) { api.myInfo() }
                        myUserId = info.optJSONObject("data")?.optInt("id", 0) ?: 0
                    } catch (_: Exception) {
                    }
                    signActivity = id
                }
            } else {
                signActivity = id
            }
        }

        fun showRecords(id: Int) {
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
                    status = "打卡记录获取失败：${e.message}"
                }
            }
        }

        fun doEnroll(o: JSONObject) {
            scope.launch {
                try {
                    val r = withContext(Dispatchers.IO) { api.enroll(o.optInt("id"), JSONArray()) }
                    val code = r.optInt("code")
                    val msg = r.optString("msg")
                    val ok = code == 0 || msg.contains("已报") || msg.contains("重复")
                    val out = if (ok) "报名成功" else "报名失败：$msg（code=$code）"
                    toast(out)
                    status = out
                    Notify.post(
                        activity,
                        if (ok) "✅ 报名成功" else "报名未成功",
                        "${o.optString("name")}：$out",
                        o.optInt("id"),
                        true,
                    )
                    refreshMy()
                } catch (e: Exception) {
                    status = "报名失败：${e.message}"
                }
            }
        }

        fun doCancel(o: JSONObject, reason: String) {
            scope.launch {
                try {
                    val r = withContext(Dispatchers.IO) { api.cancel(o.optInt("id"), reason) }
                    val code = r.optInt("code")
                    val msg = r.optString("msg")
                    val out = if (code == 0) "已取消报名" else "取消失败：$msg（code=$code）"
                    toast(out)
                    status = out
                    Notify.post(activity, "报名状态更新", "活动 ${o.optInt("id")}：$out", o.optInt("id"), true)
                    refreshMy()
                } catch (e: Exception) {
                    status = "取消失败：${e.message}"
                }
            }
        }

        fun doLogout() {
            AppLog.i("Main.doLogout")
            sp.edit().remove("token").remove("user").remove("pwd").apply()
            api.setToken(null)
            val i = Intent(activity, LoginActivity::class.java)
            i.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            activity.startActivity(i)
            activity.finish()
        }

        fun syncVpn() {
            api.setVpn(sp.getBoolean("use_vpn", false), sp.getString("vpn_cookie", ""))
        }

        val vpnLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
            AppLog.i("Main.vpnResult: code=${r.resultCode}")
            if (r.resultCode == android.app.Activity.RESULT_OK) {
                api.setVpn(true, sp.getString("vpn_cookie", ""))
                vpnOn = sp.getBoolean("use_vpn", false)
                toast("webVPN 已刷新，正在重试…")
                setTab(tab)
            } else {
                toast("webVPN 未刷新（可稍后在设置里重试）")
            }
        }

        val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            AppLog.i("Main.notificationPermission=$granted")
        }

        LaunchedEffect(Unit) {
            AppLog.i("MainScreen: first composition tab=$tab")
            updateBell()
            refreshMy()
            loadFavorites()
            if (Build.VERSION.SDK_INT >= 33 &&
                activity.checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED
            ) {
                AppLog.i("Main: request POST_NOTIFICATIONS")
                notifLauncher.launch("android.permission.POST_NOTIFICATIONS")
            }
            if (Vpn.needsRefresh(sp) && Vpn.hasCreds(sp)) {
                AppLog.i("Main: silent VPN refresh on start")
                vpnLauncher.launch(
                    Intent(activity, VpnLoginActivity::class.java)
                        .putExtra(VpnLoginActivity.EXTRA_SILENT, true)
                )
            }
            // 延后保活提示，避免首帧同时弹窗
            delay(700)
            if (!sp.getBoolean("keepalive_prompted", false)) {
                val ignore = try {
                    if (Build.VERSION.SDK_INT >= 23) {
                        val pm = activity.getSystemService(android.content.Context.POWER_SERVICE) as? PowerManager
                        pm?.isIgnoringBatteryOptimizations(activity.packageName) ?: true
                    } else true
                } catch (_: Throwable) {
                    true
                }
                if (ignore) sp.edit().putBoolean("keepalive_prompted", true).apply()
                else {
                    AppLog.i("Main: show keepalive prompt")
                    showKeepAlivePrompt = true
                }
            }
        }

        DisposableEffect(activity) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    syncVpn()
                    updateBell()
                    onThemeModeChange(readThemeMode(sp))
                    onAccentChange(sp.getInt("accent", DEFAULT_ACCENT))
                    glassUi = sp.getBoolean("glass_ui", true)
                    floatNav = sp.getBoolean("float_nav", true)
                    blurBars = sp.getBoolean("blur_bars", true)
                    if (tab == 2) loadFavorites()
                }
            }
            activity.lifecycle.addObserver(observer)
            onDispose { activity.lifecycle.removeObserver(observer) }
        }

        val classOnlySelected = fClass.size == 1 && fClass.contains(ClassLimitedFilter.TARGET_CLASSIFY)
        LaunchedEffect(classOnlySelected) {
            if (!classOnlySelected) hideClassLimited = false
        }
        val filtered = remember(allActivities, keyword, fClass, fStatus, fOrg, fHours, sort, timeFilter) {
            filterActivities(allActivities, keyword, fClass, fStatus, fOrg, fHours, sort, timeFilter)
        }
        val applyClassFilter = hideClassLimited && classOnlySelected
        val visibleActivities = remember(filtered, applyClassFilter) {
            if (applyClassFilter) filtered.filterNot { ClassLimitedFilter.isClassLimited(it) } else filtered
        }
        val filteredOutActivities = remember(filtered, applyClassFilter) {
            if (applyClassFilter) filtered.filter { ClassLimitedFilter.isClassLimited(it) } else emptyList()
        }
        val classOptions = remember(allActivities) { allActivities.distinctOf("classifyName") }
        val orgOptions = remember(allActivities) { allActivities.distinctOf("organizationName") }
        val hourOptions = remember(allActivities) {
            allActivities.map { it.optString("hours").trim() }
                .filter { it.isNotEmpty() }
                .distinct()
                .sortedBy { it.toDoubleOrNull() ?: Double.MAX_VALUE }
        }

        CompositionLocalProvider(
            LocalMiuixBackdrop provides miuixBackdrop,
            LocalCouiBackdrop provides couiBackdrop,
            LocalMaterialEffects provides glassUi,
        ) {
        AppScaffold(
            topBar = {
                CenteredTopBar(
                    title = "二课助手",
                    subtitle = sp.getString("user", "") ?: "",
                    actions = {
                        Box(modifier = Modifier.padding(end = 4.dp), contentAlignment = Alignment.Center) {
                            AppIconButton(onClick = {
                                activity.startActivity(Intent(activity, NotificationActivity::class.java))
                            }) {
                                AppIcon(AppIcons.messages, contentDescription = "消息")
                            }
                            if (unread > 0) {
                                Box(modifier = Modifier.align(Alignment.TopEnd)) {
                                    BadgeDot(unread)
                                }
                            }
                        }
                        AppIconButton(onClick = { showSettings = true }) {
                            AppIcon(AppIcons.settings, contentDescription = "设置")
                        }
                    },
                )
            },
            bottomBar = {
                if (!floatNav) {
                    AppNavigationBar {
                        AppNavigationItem(
                            selected = tab == 0,
                            onClick = { setTab(0) },
                            icon = AppIcons.tasks,
                            label = "我的活动",
                        )
                        AppNavigationItem(
                            selected = tab == 1,
                            onClick = { setTab(1) },
                            icon = AppIcons.community,
                            label = "活动广场",
                        )
                        AppNavigationItem(
                            selected = tab == 2,
                            onClick = { setTab(2) },
                            icon = AppIcons.contacts,
                            label = "我的",
                        )
                    }
                }
            },
            containerColor = AppDesign.colorScheme.surface,
        ) { padding ->
            Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            when {
                                coui && couiBackdrop != null -> Modifier.couiLayerBackdrop(couiBackdrop)
                                !coui && miuixBackdrop != null -> Modifier.miuixLayerBackdrop(miuixBackdrop)
                                else -> Modifier
                            }
                        )
                        .background(AppDesign.colorScheme.surface),
                ) {
                    if (status.isNotEmpty()) {
                        AppText(
                            text = status,
                            style = AppDesign.textStyles.footnote1,
                            color = AppDesign.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        when (tab) {
                            0 -> MyActivitiesTab(
                                list = myList,
                                details = myDetails,
                                bottomInset = if (floatNav) 92.dp else 0.dp,
                                onRefresh = { refreshMy() },
                                onOpen = { id, name ->
                                    activity.startActivity(Intent(activity, ActivityDetailActivity::class.java).apply {
                                        putExtra("id", id)
                                        putExtra("name", name)
                                    })
                                },
                                onSign = { showSignQr(it) },
                                onRecords = { showRecords(it) },
                                onCancel = { cancelTarget = it },
                            )
                            1 -> ActivityPlazaTab(
                                filtered = visibleActivities,
                                filteredOut = filteredOutActivities,
                                total = allActivities.size,
                                bottomInset = if (floatNav) 92.dp else 0.dp,
                                keyword = keyword,
                                onKeyword = { keyword = it },
                                onRefresh = { refreshActivities() },
                                classOptions = classOptions,
                                selectedClasses = fClass,
                                onToggleClass = { name, checked ->
                                    fClass = if (checked) fClass + name else fClass - name
                                },
                                onClearClasses = { fClass = emptySet() },
                                orgOptions = orgOptions,
                                selectedOrgs = fOrg,
                                onToggleOrg = { name, checked ->
                                    fOrg = if (checked) fOrg + name else fOrg - name
                                },
                                onClearOrgs = { fOrg = emptySet() },
                                hourOptions = hourOptions,
                                selectedHours = fHours,
                                onToggleHour = { h, checked ->
                                    fHours = if (checked) fHours + h else fHours - h
                                },
                                onClearHours = { fHours = emptySet() },
                                sort = sort,
                                onSortChange = { sort = it },
                                time = timeFilter,
                                onTimeChange = { timeFilter = it },
                                hideClassLimited = hideClassLimited,
                                onToggleHideClassLimited = { hideClassLimited = !hideClassLimited },
                                onReset = {
                                    keyword = ""
                                    fClass = emptySet()
                                    fStatus = emptySet()
                                    fOrg = emptySet()
                                    fHours = emptySet()
                                    sort = 0
                                    timeFilter = 0
                                    hideClassLimited = false
                                },
                                selectedStatuses = fStatus,
                                onToggleStatus = { v ->
                                    fStatus = if (fStatus.contains(v)) fStatus - v else fStatus + v
                                },
                                onOpen = { id, name ->
                                    activity.startActivity(Intent(activity, ActivityDetailActivity::class.java).apply {
                                        putExtra("id", id)
                                        putExtra("name", name)
                                    })
                                },
                                onEnroll = { enrollTarget = it },
                            )
                            else -> ProfileTab(
                                profile = profile,
                                categories = categories,
                                favorites = favorites,
                                bottomInset = if (floatNav) 92.dp else 0.dp,
                                onRefresh = { refreshProfile() },
                                onOpen = { id, name ->
                                    activity.startActivity(Intent(activity, ActivityDetailActivity::class.java).apply {
                                        putExtra("id", id)
                                        putExtra("name", name)
                                    })
                                },
                                onRemoveFavorite = { o ->
                                    Favorites.remove(activity, o.optInt("id"))
                                    toast("已取消收藏")
                                    loadFavorites()
                                },
                            )
                        }
                    }
                }

                if (floatNav) {
                    if (coui) {
                        FloatingBottomBar(
                            items = listOf(
                                BottomBarItem(AppIcons.tasks, "我的活动"),
                                BottomBarItem(AppIcons.community, "活动广场"),
                                BottomBarItem(AppIcons.contacts, "我的"),
                            ),
                            selectedIndex = tab,
                            onSelect = { setTab(it) },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth(),
                            containerColor = if (glassUi) {
                                AppDesign.colorScheme.surfaceContainer.copy(alpha = 0.72f)
                            } else {
                                AppDesign.colorScheme.surfaceContainer
                            },
                            overlayModifier = barBlurModifier,
                        )
                    } else if (glassUi) {
                        GlassNavigationBar(
                            items = listOf(
                                GlassNavigationItem(AppIcons.glassTasks, "我的活动"),
                                GlassNavigationItem(AppIcons.glassCommunity, "活动广场"),
                                GlassNavigationItem(AppIcons.glassContacts, "我的"),
                            ),
                            selectedIndex = tab,
                            onSelect = { setTab(it) },
                            backdrop = if (blurBars) miuixBackdrop else null,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp),
                        )
                    } else {
                        FloatingBottomBar(
                            items = listOf(
                                BottomBarItem(AppIcons.tasks, "我的活动"),
                                BottomBarItem(AppIcons.community, "活动广场"),
                                BottomBarItem(AppIcons.contacts, "我的"),
                            ),
                            selectedIndex = tab,
                            onSelect = { setTab(it) },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth(),
                            containerColor = if (useBlur) {
                                AppDesign.colorScheme.surfaceContainer.copy(alpha = 0.72f)
                            } else {
                                AppDesign.colorScheme.surfaceContainer
                            },
                            overlayModifier = barBlurModifier,
                        )
                    }
                }

                // ---------------- 对话框 ----------------
                ConfirmDialog(
                    show = showVpnPrompt,
                    title = "网络受限 / webVPN 可能失效",
                    message = "访问被拒绝，可能是 webVPN 会话过期。是否重新登录 webVPN？",
                    confirmText = "重新登录",
                    dismissText = "取消",
                    onConfirm = {
                        showVpnPrompt = false
                        vpnLauncher.launch(Intent(activity, VpnLoginActivity::class.java))
                    },
                    onDismiss = { showVpnPrompt = false },
                )

                ConfirmDialog(
                    show = showKeepAlivePrompt,
                    title = "建议开启后台保活",
                    message = "为保证报名结果通知能正常在后台弹出，建议开启电池优化白名单、自启动等权限。是否现在去设置？",
                    confirmText = "去设置",
                    dismissText = "稍后",
                    onConfirm = {
                        sp.edit().putBoolean("keepalive_prompted", true).apply()
                        showKeepAlivePrompt = false
                        activity.startActivity(Intent(activity, KeepAliveActivity::class.java))
                    },
                    onDismiss = {
                        sp.edit().putBoolean("keepalive_prompted", true).apply()
                        showKeepAlivePrompt = false
                    },
                )

                val enroll = enrollTarget
                ConfirmDialog(
                    show = enroll != null,
                    title = "立即报名",
                    message = enroll?.let { "确定立即为以下活动报名？\n${it.optString("name")}（id=${it.optInt("id")}）" },
                    confirmText = "立即报名",
                    dismissText = "取消",
                    onConfirm = {
                        enrollTarget = null
                        enroll?.let { doEnroll(it) }
                    },
                    onDismiss = { enrollTarget = null },
                )

                val cancel = cancelTarget
                ReasonDialog(
                    show = cancel != null,
                    title = "取消报名",
                    message = cancel?.let { "确定取消活动 ${it.optInt("id")} 的报名吗？" },
                    onConfirm = { reason ->
                        val c = cancel
                        cancelTarget = null
                        c?.let { doCancel(it, reason) }
                    },
                    onDismiss = { cancelTarget = null },
                )

                MessageDialog(
                    show = recordsText != null,
                    title = "打卡记录",
                    message = recordsText ?: "",
                    onDismiss = { recordsText = null },
                )

                if (signActivity > 0) {
                    SignQrDialog(
                        activityId = signActivity,
                        userId = myUserId,
                        api = api,
                        onDismiss = { signActivity = 0 },
                        onChanged = { refreshMy() },
                    )
                }

                if (showSettings) {
                    val settingsContent: @Composable () -> Unit = {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 560.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp)
                                .padding(bottom = 18.dp),
                        ) {
                            LinkRow(
                                title = "外观与主题",
                                summary = "${uiStyleLabel(readUiStyle(sp))} · ${themeModeLabel(themeMode)}",
                                onClick = {
                                    showSettings = false
                                    activity.startActivity(
                                        Intent(activity, AppearanceActivity::class.java)
                                    )
                                },
                            )
                            SwitchRow(
                                title = "webVPN 模式（校外 / 流量）",
                                checked = vpnOn,
                                onCheckedChange = { on ->
                                    AppLog.i("Settings.vpn=$on")
                                    sp.edit().putBoolean("use_vpn", on).apply()
                                    vpnOn = on
                                    if (on && (sp.getString("vpn_cookie", "") ?: "").isEmpty()) {
                                        vpnLauncher.launch(Intent(activity, VpnLoginActivity::class.java))
                                    } else {
                                        syncVpn()
                                        setTab(tab)
                                    }
                                },
                            )
                            AppText(
                                text = Vpn.statusText(sp),
                                style = AppDesign.textStyles.footnote2,
                                color = AppDesign.colorScheme.onSurfaceVariantSummary,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                            LinkRow(
                                title = "立即静默续期 webVPN（自动登录）",
                                onClick = {
                                    if (!Vpn.hasCreds(sp)) {
                                        toast("请先在登录页填写学号和密码")
                                    } else {
                                        showSettings = false
                                        vpnLauncher.launch(
                                            Intent(activity, VpnLoginActivity::class.java)
                                                .putExtra(VpnLoginActivity.EXTRA_SILENT, true)
                                        )
                                    }
                                },
                            )
                            LinkRow(
                                title = "手动重新登录 webVPN（校外/流量用）",
                                onClick = {
                                    showSettings = false
                                    vpnLauncher.launch(Intent(activity, VpnLoginActivity::class.java))
                                },
                            )
                            LinkRow(
                                title = "后台保活设置（通知 / 电池 / 自启动）",
                                onClick = {
                                    showSettings = false
                                    activity.startActivity(Intent(activity, KeepAliveActivity::class.java))
                                },
                            )
                            LinkRow(
                                title = "查看调试 / 崩溃日志",
                                summary = "崩溃后会自动保存到此日志，可复制或分享",
                                onClick = {
                                    showSettings = false
                                    activity.startActivity(Intent(activity, LogViewActivity::class.java))
                                },
                            )
                            if (sp.getBoolean("dev_options", false)) {
                                LinkRow(
                                    title = "账号切换（实验性）",
                                    summary = "多账号登录、切换与数据隔离",
                                    onClick = {
                                        showSettings = false
                                        activity.startActivity(Intent(activity, AccountsActivity::class.java))
                                    },
                                )
                                LinkRow(
                                    title = "自定义脚本（实验性）",
                                    summary = "添加并运行 JavaScript，可读写当前账号本地设置",
                                    onClick = {
                                        showSettings = false
                                        activity.startActivity(Intent(activity, ScriptsActivity::class.java))
                                    },
                                )
                                LinkRow(
                                    title = "导出所有活动（JSON）",
                                    summary = "抓取活动广场全部活动与详情，保存为 JSON 文件",
                                    onClick = {
                                        showSettings = false
                                        activity.startActivity(Intent(activity, ExportActivity::class.java))
                                    },
                                )
                            }
                            LinkRow(
                                title = "关于",
                                summary = "版本信息、上游开源项目与致谢",
                                onClick = {
                                    showSettings = false
                                    activity.startActivity(Intent(activity, AboutActivity::class.java))
                                },
                            )
                            LinkRow(
                                title = "退出登录",
                                summary = "清除本机保存的账号与 token",
                                onClick = {
                                    showSettings = false
                                    doLogout()
                                },
                            )
                        }
                    }
                    val isDark = AppDesign.colorScheme.background.luminance() < 0.5f
                    if (coui) {
                        val backdrop = LocalCouiBackdrop.current
                        if (glassUi && LocalMaterialEffects.current && backdrop != null) {
                            CouiOverlayBottomSheet(
                                show = showSettings,
                                title = "设置",
                                backgroundColor = Color.Transparent,
                                backgroundModifier = Modifier.couiMaterialBlur(
                                    backdrop,
                                    MaterialBlurDefaults.bottomSheet(isDark),
                                ),
                                materialStroke = true,
                                onDismissRequest = { showSettings = false },
                            ) { settingsContent() }
                        } else {
                            CouiOverlayBottomSheet(
                                show = showSettings,
                                title = "设置",
                                onDismissRequest = { showSettings = false },
                            ) { settingsContent() }
                        }
                    } else if (glassUi) {
                        GlassBottomSheet(
                            show = showSettings,
                            title = "设置",
                            backdrop = LocalMiuixBackdrop.current,
                            onDismissRequest = { showSettings = false },
                        ) { _ -> settingsContent() }
                    } else {
                        OverlayBottomSheet(
                            show = showSettings,
                            title = "设置",
                            onDismissRequest = { showSettings = false },
                        ) { settingsContent() }
                    }
                }
            }
        }
        }
    }
}

// ---------------- 列表页 ----------------

@Composable
private fun MyActivitiesTab(
    list: List<JSONObject>,
    details: Map<Int, JSONObject>,
    bottomInset: androidx.compose.ui.unit.Dp,
    onRefresh: () -> Unit,
    onOpen: (Int, String) -> Unit,
    onSign: (Int) -> Unit,
    onRecords: (Int) -> Unit,
    onCancel: (JSONObject) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, top = 10.dp, end = 14.dp, bottom = 10.dp + bottomInset),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { HeaderRow("我的活动", onRefresh) }
        if (list.isEmpty()) {
            item { EmptyHint("暂无已报名活动，去“活动广场”报名后再刷新") }
        } else {
            val order = intArrayOf(5, 4, 6, 7, 8, 3, 2, 1)
            val any = order.any { g -> list.any { it.optInt("status") == g } }
            if (!any) {
                items(list) { o -> MyActivityCard(o, details, onOpen, onSign, onRecords, onCancel) }
            } else {
                order.forEach { g ->
                    val group = list.filter { it.optInt("status") == g }
                    if (group.isNotEmpty()) {
                        item { SectionTitle(statusName(g)) }
                        items(group) { o -> MyActivityCard(o, details, onOpen, onSign, onRecords, onCancel) }
                    }
                }
            }
        }
    }
}

@Composable
private fun MyActivityCard(
    o: JSONObject,
    details: Map<Int, JSONObject>,
    onOpen: (Int, String) -> Unit,
    onSign: (Int) -> Unit,
    onRecords: (Int) -> Unit,
    onCancel: (JSONObject) -> Unit,
) {
    val id = o.optInt("id")
    val st = o.optInt("status")
    val name = o.optString("name")
    val d = details[id]
    val signedIn = d?.let { it.optInt("isSigner", 0) == 1 || it.optInt("signInCount", 0) > 0 }
        ?: (o.optInt("isSigner", 0) == 1)
    val signedOut = (d?.optInt("signOutCount", 0) ?: 0) > 0
    val phase = when (o.optInt("signSwitch", 0)) {
        1 -> "签到阶段"
        2 -> "签退阶段"
        else -> "未开始/无需"
    }

    AppCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = { onOpen(id, name) },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppText(
                text = name,
                style = AppDesign.textStyles.body1,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            StatusPill(statusName(st), statusColor(st))
        }
        MetaText(
            "种类：${o.optString("classifyName")}\n" +
                "时间：${fmt(o.optLong("startTime"))} ~ ${fmt(o.optLong("endTime"))}\n" +
                "地点：${o.optString("address")}\n" +
                "打卡：$phase\n" +
                "学时：${o.optString("hours")}"
        )
        val signColor = when {
            signedOut || signedIn -> Color(0xFF0BBD69)
            else -> Color(0xFFE67E22)
        }
        val signText = when {
            signedOut -> "签到状态：已签退 ✅"
            signedIn -> "签到状态：已签到 ✅"
            else -> "签到状态：未签到"
        }
        AppText(
            text = signText,
            style = AppDesign.textStyles.footnote1,
            color = signColor,
            modifier = Modifier.padding(top = 4.dp),
        )
        d?.let {
            QuotaBar(it.optInt("joinMemberCount"), it.optInt("peopleLimit"))
        }
        ActionButtonRow {
            ActionButton("出示签到码", { onSign(id) }, Modifier.weight(1f), primary = true)
            ActionButton("打卡记录", { onRecords(id) }, Modifier.weight(1f))
            if (st == 5) {
                ActionButton("取消报名", { onCancel(o) }, Modifier.weight(1f))
            }
        }
        if (st != 5) {
            AppText(
                text = "报名阶段已结束，不可取消报名",
                style = AppDesign.textStyles.footnote2,
                color = AppDesign.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

@Composable
private fun ActivityPlazaTab(
    filtered: List<JSONObject>,
    filteredOut: List<JSONObject>,
    total: Int,
    bottomInset: androidx.compose.ui.unit.Dp,
    keyword: String,
    onKeyword: (String) -> Unit,
    onRefresh: () -> Unit,
    classOptions: List<String>,
    selectedClasses: Set<String>,
    onToggleClass: (String, Boolean) -> Unit,
    onClearClasses: () -> Unit,
    orgOptions: List<String>,
    selectedOrgs: Set<String>,
    onToggleOrg: (String, Boolean) -> Unit,
    onClearOrgs: () -> Unit,
    hourOptions: List<String>,
    selectedHours: Set<String>,
    onToggleHour: (String, Boolean) -> Unit,
    onClearHours: () -> Unit,
    sort: Int,
    onSortChange: (Int) -> Unit,
    time: Int,
    onTimeChange: (Int) -> Unit,
    hideClassLimited: Boolean,
    onToggleHideClassLimited: () -> Unit,
    onReset: () -> Unit,
    selectedStatuses: Set<Int>,
    onToggleStatus: (Int) -> Unit,
    onOpen: (Int, String) -> Unit,
    onEnroll: (JSONObject) -> Unit,
) {
    val sortOptions = listOf("综合排序", "报名人数最多", "开抢时间最近", "活动时间最近")
    val sortLabels = listOf("排序", "报名人数", "开抢时间", "活动时间")
    val timeOptions = listOf("全部时间", "今天", "本周", "本月")
    val timeLabels = listOf("时间", "今天", "本周", "本月")
    var openFilter by remember { mutableStateOf<String?>(null) }
    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(start = 14.dp, end = 14.dp)) {
            HeaderRow("活动广场", onRefresh)
            AppTextField(
                value = keyword,
                onValueChange = onKeyword,
                label = "搜索活动名称 / 种类…",
                singleLine = true,
                leadingIcon = { AppIcon(AppIcons.search, contentDescription = null) },
                modifier = Modifier.fillMaxWidth(),
            )
            HorizontalChips {
                DropdownFilterChip(
                    label = if (selectedClasses.isEmpty()) "种类" else "种类·${selectedClasses.size}",
                    expanded = openFilter == "class",
                    onExpandedChange = { openFilter = if (it) "class" else null },
                ) {
                    if (classOptions.isEmpty()) {
                        EmptyHint("暂无可筛选的种类")
                    } else {
                        CheckOption(
                            text = "全部",
                            checked = selectedClasses.isEmpty(),
                            onToggle = {
                                onClearClasses()
                                openFilter = null
                            },
                        )
                        classOptions.forEach { option ->
                            CheckOption(
                                text = option,
                                checked = selectedClasses.contains(option),
                                onToggle = { onToggleClass(option, !selectedClasses.contains(option)) },
                            )
                        }
                    }
                }
                DropdownFilterChip(
                    label = if (selectedOrgs.isEmpty()) "学院" else "学院·${selectedOrgs.size}",
                    expanded = openFilter == "org",
                    onExpandedChange = { openFilter = if (it) "org" else null },
                ) {
                    if (orgOptions.isEmpty()) {
                        EmptyHint("暂无可筛选的学院/组织")
                    } else {
                        CheckOption(
                            text = "全部",
                            checked = selectedOrgs.isEmpty(),
                            onToggle = {
                                onClearOrgs()
                                openFilter = null
                            },
                        )
                        orgOptions.forEach { option ->
                            CheckOption(
                                text = option,
                                checked = selectedOrgs.contains(option),
                                onToggle = { onToggleOrg(option, !selectedOrgs.contains(option)) },
                            )
                        }
                    }
                }
                DropdownFilterChip(
                    label = if (selectedHours.isEmpty()) "学时" else "学时·${selectedHours.size}",
                    expanded = openFilter == "hours",
                    onExpandedChange = { openFilter = if (it) "hours" else null },
                ) {
                    if (hourOptions.isEmpty()) {
                        EmptyHint("暂无可筛选的学时")
                    } else {
                        CheckOption(
                            text = "全部",
                            checked = selectedHours.isEmpty(),
                            onToggle = {
                                onClearHours()
                                openFilter = null
                            },
                        )
                        hourOptions.forEach { hour ->
                            CheckOption(
                                text = "$hour 学时",
                                checked = selectedHours.contains(hour),
                                onToggle = { onToggleHour(hour, !selectedHours.contains(hour)) },
                            )
                        }
                    }
                }
                DropdownFilterChip(
                    label = if (sort == 0) "排序" else sortLabels[sort],
                    expanded = openFilter == "sort",
                    onExpandedChange = { openFilter = if (it) "sort" else null },
                ) {
                    sortOptions.forEachIndexed { index, option ->
                        RadioOption(option, selected = sort == index) {
                            onSortChange(index)
                            openFilter = null
                        }
                    }
                }
                DropdownFilterChip(
                    label = timeLabels[time],
                    expanded = openFilter == "time",
                    onExpandedChange = { openFilter = if (it) "time" else null },
                ) {
                    timeOptions.forEachIndexed { index, option ->
                        RadioOption(option, selected = time == index) {
                            onTimeChange(index)
                            openFilter = null
                        }
                    }
                }
                FilterChip("重置", onClick = {
                    onReset()
                    openFilter = null
                })
            }
            HorizontalChips {
                if (selectedClasses.size == 1 && selectedClasses.contains(ClassLimitedFilter.TARGET_CLASSIFY)) {
                    FilterChip("过滤班级限定", selected = hideClassLimited, onClick = onToggleHideClassLimited)
                }
                val vals = intArrayOf(4, 5, 6, 7, 8)
                val labels = arrayOf("报名未开始", "报名中", "待开始", "进行中", "已结束")
                vals.forEachIndexed { i, v ->
                    FilterChip(labels[i], selected = selectedStatuses.contains(v), onClick = { onToggleStatus(v) })
                }
            }
            AppText(
                text = if (filteredOut.isEmpty()) "筛选结果 ${filtered.size} / 全部 $total"
                else "筛选结果 ${filtered.size} / 全部 $total（已过滤 ${filteredOut.size}）",
                style = AppDesign.textStyles.footnote1,
                color = AppDesign.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.padding(bottom = 6.dp),
            )
        }
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 14.dp + bottomInset),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (filtered.isEmpty() && filteredOut.isEmpty()) {
                item { EmptyHint("没有符合条件的活动，试试调整筛选") }
            } else {
                items(filtered) { o -> ActivityCard(o, onOpen, onEnroll) }
                if (filteredOut.isNotEmpty()) {
                    item {
                        AppText(
                            text = "已过滤的班级限定活动（${filteredOut.size}）",
                            style = AppDesign.textStyles.footnote1,
                            color = AppDesign.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
                        )
                    }
                    items(filteredOut) { o -> ActivityCard(o, onOpen, onEnroll, filteredOut = true) }
                }
            }
        }
    }
}

@Composable
private fun ActivityCard(
    o: JSONObject,
    onOpen: (Int, String) -> Unit,
    onEnroll: (JSONObject) -> Unit,
    filteredOut: Boolean = false,
) {
    val st = o.optInt("activityStatus")
    val id = o.optInt("id")
    val name = o.optString("name")
    AppCard(
        modifier = Modifier.fillMaxWidth().alpha(if (filteredOut) 0.55f else 1f),
        onClick = { onOpen(id, name) },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppText(
                text = name,
                style = AppDesign.textStyles.body1,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (filteredOut) {
                StatusPill("已过滤", Color(0xFF9E9E9E))
            } else {
                StatusPill(statusName(st), statusColor(st))
            }
        }
        MetaText(
            "种类：${o.optString("classifyName")}\n" +
                "主办：${o.optString("organizationName")}\n" +
                "学时：${o.optString("hours")}\n" +
                "报名：${fmt(o.optLong("enrollStartTime"))} ~ ${fmt(o.optLong("enrollEndTime"))}\n" +
                "活动：${fmt(o.optLong("startTime"))} ~ ${fmt(o.optLong("endTime"))}"
        )
        QuotaBar(o.optInt("enrollCount"), o.optInt("peopleLimit"))
        if (!filteredOut) {
            ActionButtonRow {
                ActionButton("立即抢", { onEnroll(o) }, primary = true)
            }
        }
    }
}

@Composable
private fun ProfileTab(
    profile: JSONObject?,
    categories: List<JSONObject>,
    favorites: List<JSONObject>,
    bottomInset: androidx.compose.ui.unit.Dp,
    onRefresh: () -> Unit,
    onOpen: (Int, String) -> Unit,
    onRemoveFavorite: (JSONObject) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, top = 10.dp, end = 14.dp, bottom = 10.dp + bottomInset),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { HeaderRow("我的", onRefresh) }

        if (profile == null) {
            item { EmptyHint("暂无个人信息") }
        } else {
            item {
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    AppText(
                        text = safe(profile.optString("name")),
                        style = AppDesign.textStyles.title2,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    val grade = if (profile.optInt("grade", 0) > 0) "${profile.optInt("grade")}级" else ""
                    AppText(
                        text = "学号 ${safe(profile.optString("code"))} · ${safe(profile.optString("collegeName"))}",
                        style = AppDesign.textStyles.footnote1,
                        color = AppDesign.colorScheme.onSurfaceVariantSummary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 3.dp),
                    )
                    AppText(
                        text = "${safe(profile.optString("majorName"))} · ${safe(profile.optString("className"))}" +
                            (if (grade.isEmpty()) "" else " · $grade"),
                        style = AppDesign.textStyles.footnote1,
                        color = AppDesign.colorScheme.onSurfaceVariantSummary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 3.dp),
                    )
                }
            }

            var total = 0.0
            var req = 0.0
            categories.forEach {
                total += parseD(it.optString("classifyHours", "0"))
                req += it.optDouble("minHours", 0.0)
            }
            if (total == 0.0) {
                val h = profile.optDouble("hours", 0.0)
                if (h > 0) total = h
            }
            item {
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    AppText(
                        text = "已获学时",
                        style = AppDesign.textStyles.footnote1,
                        color = AppDesign.colorScheme.onSurfaceVariantSummary,
                        fontWeight = FontWeight.Bold,
                    )
                    AppText(
                        text = fmtNum(total),
                        style = AppDesign.textStyles.title1,
                        color = AppDesign.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                    )
                    val unit = safe(profile.optString("hourUnit"))
                    AppText(
                        text = "单位：${if (unit.isEmpty()) "学时" else unit}",
                        style = AppDesign.textStyles.footnote2,
                        color = AppDesign.colorScheme.onSurfaceVariantSummary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        item { SectionTitle("我的收藏（${favorites.size}）") }
        if (favorites.isEmpty()) {
            item { EmptyHint("还没有收藏活动。打开活动详情，点标题右侧的“☆ 收藏”即可加入这里。") }
        } else {
            items(favorites) { o -> FavoriteCard(o, onOpen, onRemoveFavorite) }
        }

        item { SectionTitle("学时种类（已获 / 要求）") }
        if (categories.isEmpty()) {
            item { EmptyHint("暂无学时数据") }
        } else {
            items(categories) { c ->
                val got = parseD(c.optString("classifyHours", "0"))
                val need = c.optDouble("minHours", 0.0)
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AppText(
                            text = safe(c.optString("classifyName")),
                            style = AppDesign.textStyles.body1,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        AppText(
                            text = fmtNum(got) + (if (need > 0) " / ${fmtNum(need)}" else ""),
                            style = AppDesign.textStyles.body1,
                            color = AppDesign.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (need > 0) {
                        FractionBar(got / need)
                    }
                }
            }
        }
    }
}

@Composable
private fun FavoriteCard(
    o: JSONObject,
    onOpen: (Int, String) -> Unit,
    onRemove: (JSONObject) -> Unit,
) {
    var confirm by remember { mutableStateOf(false) }
    val id = o.optInt("id")
    val name = o.optString("name")
    val st = o.optInt("status")
    AppCard(modifier = Modifier.fillMaxWidth(), onClick = { onOpen(id, name) }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppText(
                text = name,
                style = AppDesign.textStyles.body1,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            StatusPill(statusName(st), statusColor(st))
        }
        MetaText(
            "种类：${o.optString("classifyName")}\n" +
                "主办：${o.optString("organizationName")}\n" +
                "报名：${fmt(o.optLong("enrollStartTime"))} ~ ${fmt(o.optLong("enrollEndTime"))}\n" +
                "活动：${fmt(o.optLong("startTime"))} ~ ${fmt(o.optLong("endTime"))}\n" +
                "地点：${o.optString("address")}　学时：${o.optString("hours")}"
        )
        QuotaBar(o.optInt("enrollCount"), o.optInt("peopleLimit"))
        ActionButtonRow {
            ActionButton("查看详情", { onOpen(id, name) }, Modifier.weight(1f), primary = true)
            ActionButton("取消收藏", { confirm = true }, Modifier.weight(1f))
        }
    }
    ConfirmDialog(
        show = confirm,
        title = "取消收藏",
        message = "确定取消收藏「$name」？",
        confirmText = "取消收藏",
        dismissText = "再想想",
        onConfirm = {
            confirm = false
            onRemove(o)
        },
        onDismiss = { confirm = false },
    )
}

// ---------------- 筛选逻辑 ----------------

private fun filterActivities(
    all: List<JSONObject>,
    keyword: String,
    classes: Set<String>,
    statuses: Set<Int>,
    orgs: Set<String>,
    hours: Set<String>,
    sort: Int,
    time: Int,
): List<JSONObject> {
    val kw = keyword.lowercase()
    val out = ArrayList<JSONObject>()
    for (o in all) {
        val nm = (o.optString("name") + " " + o.optString("classifyName")).lowercase()
        if (kw.isNotEmpty() && !nm.contains(kw)) continue
        if (classes.isNotEmpty() && !classes.contains(o.optString("classifyName"))) continue
        if (statuses.isNotEmpty() && !statuses.contains(o.optInt("activityStatus"))) continue
        if (orgs.isNotEmpty() && !orgs.contains(o.optString("organizationName"))) continue
        if (hours.isNotEmpty() && !hours.contains(o.optString("hours").trim())) continue
        if (time > 0) {
            val rg = timeRange(time)
            val st = o.optLong("startTime")
            if (st < rg[0] || st > rg[1]) continue
        }
        out.add(o)
    }
    when (sort) {
        1 -> out.sortByDescending { it.optInt("enrollCount") }
        2 -> out.sortBy { it.optLong("enrollStartTime") }
        3 -> out.sortBy { it.optLong("startTime") }
    }
    return out
}

private fun timeRange(type: Int): LongArray {
    val c = Calendar.getInstance()
    c.set(Calendar.HOUR_OF_DAY, 0)
    c.set(Calendar.MINUTE, 0)
    c.set(Calendar.SECOND, 0)
    c.set(Calendar.MILLISECOND, 0)
    if (type == 1) {
        val s = c.timeInMillis
        return longArrayOf(s, s + 24L * 3600 * 1000)
    }
    if (type == 2) {
        val dow = c.get(Calendar.DAY_OF_WEEK)
        val diff = if (dow == Calendar.SUNDAY) 6 else dow - 2
        c.add(Calendar.DAY_OF_MONTH, -diff)
        val s = c.timeInMillis
        return longArrayOf(s, s + 7L * 24 * 3600 * 1000)
    }
    c.set(Calendar.DAY_OF_MONTH, 1)
    val s = c.timeInMillis
    c.add(Calendar.MONTH, 1)
    return longArrayOf(s, c.timeInMillis)
}
