package com.sdust.erke.miuix

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 后台保活引导页：引导用户开启通知权限、忽略电池优化、允许精确闹钟，
 * 并给出各品牌"自启动/后台运行"的设置路径。
 */
class KeepAliveActivity : BaseActivity() {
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
                KeepAliveScreen()
            }
        }
    }

    @Composable
    private fun KeepAliveScreen() {
        val activity = this@KeepAliveActivity
        var tick by remember { mutableIntStateOf(0) }
        val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            tick++
        }

        fun toast(s: String) {
            Toast.makeText(activity, s, Toast.LENGTH_LONG).show()
        }

        fun notifEnabled(): Boolean = try {
            if (Build.VERSION.SDK_INT >= 33) {
                activity.checkSelfPermission("android.permission.POST_NOTIFICATIONS") ==
                    android.content.pm.PackageManager.PERMISSION_GRANTED
            } else {
                val nm = activity.getSystemService(NOTIFICATION_SERVICE) as? NotificationManager
                nm?.areNotificationsEnabled() ?: false
            }
        } catch (_: Throwable) {
            false
        }

        fun batteryEnabled(): Boolean = try {
            if (Build.VERSION.SDK_INT >= 23) {
                val pm = activity.getSystemService(POWER_SERVICE) as? PowerManager
                pm?.isIgnoringBatteryOptimizations(activity.packageName) ?: true
            } else true
        } catch (_: Throwable) {
            false
        }

        fun exactEnabled(): Boolean = try {
            if (Build.VERSION.SDK_INT >= 31) {
                val am = activity.getSystemService(ALARM_SERVICE) as? AlarmManager
                am == null || am.canScheduleExactAlarms()
            } else true
        } catch (_: Throwable) {
            false
        }

        fun openAppDetails() {
            try {
                activity.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                        .setData(Uri.parse("package:${activity.packageName}"))
                )
            } catch (_: Throwable) {
                toast("请到系统设置→应用→二课助手 手动设置")
            }
        }

        fun openNotificationSettings() {
            try {
                activity.startActivity(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, activity.packageName)
                )
            } catch (_: Throwable) {
                openAppDetails()
            }
        }

        fun requestNotifPermission() {
            try {
                if (Build.VERSION.SDK_INT >= 33 &&
                    activity.checkSelfPermission("android.permission.POST_NOTIFICATIONS") !=
                    android.content.pm.PackageManager.PERMISSION_GRANTED
                ) {
                    notifLauncher.launch("android.permission.POST_NOTIFICATIONS")
                } else {
                    openNotificationSettings()
                }
            } catch (_: Throwable) {
                openNotificationSettings()
            }
        }

        fun requestIgnoreBattery() {
            try {
                if (Build.VERSION.SDK_INT >= 23) {
                    activity.startActivity(
                        Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                            .setData(Uri.parse("package:${activity.packageName}"))
                    )
                } else {
                    openAppDetails()
                }
            } catch (_: Throwable) {
                toast("请到 设置→电池→电池优化 里把本应用设为“不限制”")
                openAppDetails()
            }
        }

        fun requestExactAlarm() {
            try {
                if (Build.VERSION.SDK_INT >= 31) {
                    activity.startActivity(
                        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                            .setData(Uri.parse("package:${activity.packageName}"))
                    )
                } else {
                    toast("当前系统无需单独授权精确闹钟")
                }
            } catch (_: Throwable) {
                openAppDetails()
            }
        }

        DisposableEffect(activity) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) tick++
            }
            activity.lifecycle.addObserver(observer)
            onDispose { activity.lifecycle.removeObserver(observer) }
        }

        val notifOk = remember(tick) { notifEnabled() }
        val battOk = remember(tick) { batteryEnabled() }
        val exactOk = remember(tick) { exactEnabled() }

        BackHandler { finish() }

        Scaffold(
            topBar = {
                SmallTopAppBar(
                    title = "后台保活设置",
                    navigationIcon = {
                        IconButton(onClick = { finish() }) {
                            Icon(MiuixIcons.Symbol.ChevronBackward.asImageVector(), contentDescription = "返回")
                        }
                    },
                )
            },
            containerColor = MiuixTheme.colorScheme.surface,
        ) { padding ->
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    Text(
                        text = "为保证「报名结果通知」等在被切到后台、锁屏、清理内存后仍能正常弹出，" +
                            "请把下面几项都打开。国产手机（小米/华为/OPPO/vivo 等）系统会限制后台，" +
                            "通常还需要手动允许“自启动/后台运行”，并在最近任务里锁定本应用。",
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }

                item {
                    KeepAliveCard(
                        title = "通知权限",
                        state = if (notifOk) 1 else 0,
                        status = if (notifOk) "已开启" else "未开启，收不到结果通知",
                        actionText = if (notifOk) "去系统设置" else "去开启",
                        onAction = { requestNotifPermission() },
                    )
                }
                item {
                    KeepAliveCard(
                        title = "忽略电池优化",
                        state = if (battOk) 1 else 0,
                        status = if (battOk) "已开启，后台不被省电限制" else "未开启，后台可能被杀",
                        actionText = "去设置",
                        onAction = { requestIgnoreBattery() },
                    )
                }
                item {
                    KeepAliveCard(
                        title = "精确闹钟",
                        state = if (exactOk) 1 else 0,
                        status = if (exactOk) "已允许，提醒更准时" else "未允许，通知可能延迟",
                        actionText = "去允许",
                        onAction = { requestExactAlarm() },
                    )
                }
                item {
                    KeepAliveCard(
                        title = "自启动 / 后台运行",
                        state = -1,
                        status = "需手动开启（各品牌路径不同，见下方说明）",
                        actionText = "打开应用设置",
                        onAction = { openAppDetails() },
                    )
                }
                item {
                    KeepAliveCard(
                        title = "最近任务锁定（可选）",
                        state = -1,
                        status = "在最近任务里下拉/长按本应用卡片 → 点“锁定”",
                        actionText = null,
                        onAction = null,
                    )
                }

                item {
                    Text(
                        text = vendorHint(),
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
                item {
                    Button(
                        onClick = { openAppDetails() },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("打开本应用设置（自启动/权限/通知都在这里）")
                    }
                }
                item {
                    Text(
                        text = "提示：不同品牌路径不一致，本页只能帮你一键打开系统对应页面；" +
                            "“自启动/后台运行/锁定后台”需要你在系统设置里手动允许。",
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }
        }
    }

    /** state: 1=已开启(绿) 0=未开启(橙) -1=需手动(灰) */
    @Composable
    private fun KeepAliveCard(
        title: String,
        state: Int,
        status: String,
        actionText: String?,
        onAction: (() -> Unit)?,
    ) {
        AppCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MiuixTheme.textStyles.body1,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                val (label, color) = when (state) {
                    1 -> "✔ 已开启" to MiuixTheme.colorScheme.primary
                    0 -> "✘ 未开启" to androidx.compose.ui.graphics.Color(0xFFE6882F)
                    else -> "需手动" to MiuixTheme.colorScheme.onSurfaceVariantSummary
                }
                Text(text = label, style = MiuixTheme.textStyles.footnote1, color = color)
            }
            Text(
                text = status,
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.padding(top = 4.dp),
            )
            if (actionText != null && onAction != null) {
                TextButton(
                    text = actionText,
                    onClick = onAction,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }

    /** 按品牌给出“自启动/后台运行”的具体路径。 */
    private fun vendorHint(): String {
        val m = (Build.MANUFACTURER ?: "").lowercase()
        val brandLine = when {
            m.contains("xiaomi") || m.contains("redmi") || m.contains("poco") ->
                "小米/Redmi：设置→应用设置→应用管理→二课助手→自启动 打开；省电策略→无限制；最近任务里下拉卡片锁定。"
            m.contains("huawei") || m.contains("honor") ->
                "华为/荣耀：手机管家→应用启动管理→找到二课助手→关闭“自动管理”→勾选 自启动/关联启动/后台活动。"
            m.contains("oppo") || m.contains("realme") || m.contains("oneplus") ->
                "OPPO/realme/一加：设置→电池→应用耗电管理→二课助手→允许后台运行；设置→应用管理→自启动 打开。"
            m.contains("vivo") || m.contains("iqoo") ->
                "vivo/iQOO：设置→电池→后台耗电管理→二课助手→允许后台高耗电；i管家→应用管理→自启动/后台运行 打开。"
            m.contains("meizu") ->
                "魅族：手机管家→权限管理→后台管理→二课助手→允许后台运行；设置→应用管理→自启动 打开。"
            else ->
                "通用：设置→应用→二课助手→电池→选择“不限制/允许后台活动”；再在系统的“自启动管理”里允许本应用。"
        }
        return "【${Build.MANUFACTURER ?: "本机"}】$brandLine"
    }
}
