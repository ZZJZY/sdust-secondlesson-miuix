package com.sdust.erke.miuix

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import org.json.JSONObject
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 应用内消息中心：展示历史通知，点按可跳到对应活动详情。 */
class NotificationActivity : BaseActivity() {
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
                NotificationScreen()
            }
        }
    }

    @Composable
    private fun NotificationScreen() {
        val activity = this@NotificationActivity
        var version by remember { mutableIntStateOf(0) }
        val history = remember(version) { Notify.history(activity).toJsonList() }

        BackHandler { finish() }

        DisposableEffect(activity) {
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(c: Context?, i: Intent?) {
                    version++
                }
            }
            val filter = IntentFilter(Notify.ACTION_HISTORY)
            ContextCompat.registerReceiver(activity, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    Notify.markAllRead(activity)
                    version++
                }
            }
            activity.lifecycle.addObserver(observer)
            onDispose {
                try {
                    activity.unregisterReceiver(receiver)
                } catch (_: Exception) {
                }
                activity.lifecycle.removeObserver(observer)
            }
        }

        Scaffold(
            topBar = {
                SmallTopAppBar(
                    title = "消息中心",
                    navigationIcon = {
                        IconButton(onClick = { finish() }) {
                            Icon(MiuixIcons.Symbol.ChevronBackward.asImageVector(), contentDescription = "返回")
                        }
                    },
                    actions = {
                        TextButton(text = "清空", onClick = {
                            Notify.clear(activity)
                            version++
                        })
                    },
                )
            },
            containerColor = MiuixTheme.colorScheme.surface,
        ) { padding ->
            Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (history.isEmpty()) {
                        item { EmptyHint("暂无消息") }
                    } else {
                        val reversed = history.asReversed()
                        items(reversed) { o -> MessageCard(o) }
                    }
                }
            }
        }
    }

    @Composable
    private fun MessageCard(o: JSONObject) {
        val df = SimpleDateFormat("MM-dd HH:mm", Locale.CHINA)
        val ts = o.optLong("ts", System.currentTimeMillis())
        val aid = o.optInt("id", 0)
        AppCard(
            modifier = Modifier.fillMaxWidth(),
            onClick = if (aid > 0) {
                {
                    startActivity(Intent(this@NotificationActivity, ActivityDetailActivity::class.java).apply {
                        putExtra("id", aid)
                    })
                }
            } else null,
        ) {
            Text(
                text = o.optString("t"),
                style = MiuixTheme.textStyles.body1,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = o.optString("m"),
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.padding(top = 6.dp),
            )
            Row(modifier = Modifier.padding(top = 6.dp)) {
                Text(
                    text = df.format(Date(ts)),
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }
    }
}
