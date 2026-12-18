package com.sdust.erke.miuix

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 调试日志查看页：查看 app.log / crash.log，支持复制、分享、清空。 */
class LogViewActivity : BaseActivity() {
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
                LogScreen()
            }
        }
    }

    @Composable
    private fun LogScreen() {
        val activity = this@LogViewActivity
        var log by remember { mutableStateOf(AppLog.readAll(activity)) }

        fun toast(s: String) {
            Toast.makeText(activity, s, Toast.LENGTH_SHORT).show()
        }

        fun copyLog() {
            try {
                val cm = activity.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("ErkeLog", log))
                toast("日志已复制")
            } catch (e: Exception) {
                toast("复制失败：${e.message}")
            }
        }

        fun shareLog() {
            try {
                val i = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "二课助手调试日志")
                    putExtra(Intent.EXTRA_TEXT, log)
                }
                activity.startActivity(Intent.createChooser(i, "分享日志"))
            } catch (e: Exception) {
                toast("分享失败：${e.message}")
            }
        }

        BackHandler { finish() }

        Scaffold(
            topBar = {
                SmallTopAppBar(
                    title = "调试日志",
                    navigationIcon = {
                        IconButton(onClick = { finish() }) {
                            Icon(MiuixIcons.Symbol.ChevronBackward.asImageVector(), contentDescription = "返回")
                        }
                    },
                    actions = {
                        TextButton(text = "复制", onClick = { copyLog() })
                        TextButton(text = "分享", onClick = { shareLog() })
                    },
                )
            },
            containerColor = MiuixTheme.colorScheme.surface,
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Text(
                    text = "应用日志：${AppLog.logPath(activity)}\n崩溃日志：${AppLog.crashPath(activity)}",
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                    TextButton(text = "刷新", onClick = { log = AppLog.readAll(activity) })
                    TextButton(text = "清空日志", onClick = {
                        AppLog.clear(activity)
                        log = AppLog.readAll(activity)
                        toast("日志已清空")
                    })
                }
                SelectionContainer {
                    Text(
                        text = log,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = MiuixTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}
