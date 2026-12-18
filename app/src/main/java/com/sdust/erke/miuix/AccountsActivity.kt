package com.sdust.erke.miuix

import android.app.NotificationManager
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 实验性多账号切换页：账号注册表与数据快照见 [Accounts]。 */
class AccountsActivity : BaseActivity() {
    private var accent = DEFAULT_ACCENT

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val sp = getSharedPreferences("erke", MODE_PRIVATE)
        val themeMode = readThemeMode(sp)
        accent = sp.getInt("accent", DEFAULT_ACCENT)
        Accounts.ensureInit(this)
        setContent {
            val dark = isDarkMode(themeMode)
            AppTheme(dark, accent) {
                SystemBarAppearance(dark)
                BackHandler { finish() }
                AccountsScreen()
            }
        }
    }

    @Composable
    private fun AccountsScreen() {
        val activity = this@AccountsActivity
        var accounts by remember { mutableStateOf(Accounts.ids(activity)) }
        var current by remember { mutableStateOf(Accounts.currentId(activity)) }
        var primary by remember { mutableStateOf(Accounts.primaryId(activity)) }
        var deleteTarget by remember { mutableStateOf<String?>(null) }

        fun restart() {
            val i = Intent(activity, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            activity.startActivity(i)
            activity.finish()
        }

        fun switchAccount(id: String) {
            if (id == current) return
            Accounts.switchTo(activity, id)
            try {
                (activity.getSystemService(NOTIFICATION_SERVICE) as? NotificationManager)?.cancelAll()
            } catch (_: Exception) {
            }
            Toast.makeText(activity, "已切换账号", Toast.LENGTH_SHORT).show()
            restart()
        }

        fun addAccount() {
            val previous = current
            Accounts.addNew(activity)
            val i = Intent(activity, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                putExtra(LoginActivity.EXTRA_BACK_ACCOUNT, previous)
            }
            activity.startActivity(i)
            activity.finish()
        }

        fun makePrimary(id: String) {
            Accounts.setPrimary(activity, id)
            primary = Accounts.primaryId(activity)
            Toast.makeText(activity, "已设为主账号，下次启动自动进入", Toast.LENGTH_SHORT).show()
        }

        fun deleteAccount(id: String) {
            val wasCurrent = id == current
            Accounts.remove(activity, id)
            accounts = Accounts.ids(activity)
            current = Accounts.currentId(activity)
            primary = Accounts.primaryId(activity)
            if (wasCurrent) restart()
        }

        Scaffold(
            topBar = {
                SmallTopAppBar(
                    title = "账号切换",
                    navigationIcon = {
                        IconButton(onClick = { finish() }) {
                            Icon(MiuixIcons.Symbol.ChevronBackward.asImageVector(), contentDescription = "返回")
                        }
                    },
                )
            },
            containerColor = MiuixTheme.colorScheme.surface,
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
                    Text(
                        text = "实验性功能：每个账号独立保存登录状态、webVPN 会话、消息与本地收藏。点击账号切换。",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(horizontal = 2.dp),
                    )
                    accounts.forEachIndexed { index, id ->
                        val isCurrent = id == current
                        val isPrimary = id == primary
                        AppCard {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { switchAccount(id) }
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = Accounts.label(activity, id),
                                            style = MiuixTheme.textStyles.body1,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                        )
                                        if (isPrimary) {
                                            Text(
                                                text = "主账号",
                                                style = MiuixTheme.textStyles.footnote2,
                                                color = MiuixTheme.colorScheme.primary,
                                                modifier = Modifier.padding(start = 8.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = when {
                                            isCurrent && isPrimary -> "当前账号 · 启动默认"
                                            isCurrent -> "当前账号"
                                            isPrimary -> "主账号 · 点击切换"
                                            else -> "账号 ${index + 1} · 点击切换"
                                        },
                                        style = MiuixTheme.textStyles.footnote1,
                                        color = if (isCurrent) MiuixTheme.colorScheme.primary
                                        else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        modifier = Modifier.padding(top = 4.dp),
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (!isPrimary) {
                                    TextButton(
                                        text = "设为主账号",
                                        onClick = { makePrimary(id) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                if (accounts.size > 1) {
                                    TextButton(
                                        text = "删除账号",
                                        onClick = { deleteTarget = id },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                    Button(onClick = { addAccount() }, modifier = Modifier.fillMaxWidth()) {
                        Text("添加账号")
                    }
                    Text(
                        text = "添加账号会打开登录页，用新的学号登录即可；登录页左上角可返回原账号。主账号会在每次应用冷启动时自动进入。",
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(horizontal = 2.dp, vertical = 4.dp),
                    )
                }

                deleteTarget?.let { target ->
                    ConfirmDialog(
                        show = true,
                        title = "删除账号",
                        message = "将删除 ${Accounts.label(activity, target)} 在本机的登录状态、消息与收藏，无法恢复。",
                        confirmText = "删除",
                        dismissText = "取消",
                        onConfirm = {
                            deleteTarget = null
                            deleteAccount(target)
                        },
                        onDismiss = { deleteTarget = null },
                    )
                }
            }
        }
    }
}
