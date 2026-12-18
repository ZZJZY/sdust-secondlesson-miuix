package com.sdust.erke.miuix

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 开发者选项里的自定义脚本：新增、编辑、删除并用 Rhino 运行。 */
class ScriptsActivity : BaseActivity() {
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
                ScriptsScreen()
            }
        }
    }

    @Composable
    private fun ScriptsScreen() {
        val activity = this@ScriptsActivity
        val scope = rememberCoroutineScope()
        var scripts by remember { mutableStateOf(DevScripts.names(activity)) }
        var editing by remember { mutableStateOf(false) }
        var originalName by remember { mutableStateOf("") }
        var draftName by remember { mutableStateOf("") }
        var draftCode by remember { mutableStateOf("") }
        var output by remember { mutableStateOf<String?>(null) }
        var running by remember { mutableStateOf(false) }
        var deleteTarget by remember { mutableStateOf<String?>(null) }

        fun runScript(code: String) {
            if (running) return
            running = true
            output = "运行中…"
            scope.launch {
                val res = withContext(Dispatchers.IO) { ScriptRunner.run(activity, code) }
                running = false
                output = res
            }
        }

        fun newScript() {
            originalName = ""
            draftName = "script-${System.currentTimeMillis() % 100000}"
            draftCode = "log(\"账号: \" + account.user());\nlog(\"收藏: \" + prefs.get(\"favorites\"));\n"
            editing = true
        }

        fun editScript(name: String) {
            originalName = name
            draftName = name
            draftCode = DevScripts.read(activity, name)
            editing = true
        }

        fun saveDraft() {
            val name = draftName.trim()
            if (name.isEmpty()) {
                Toast.makeText(activity, "请填写脚本名称", Toast.LENGTH_SHORT).show()
                return
            }
            if (!DevScripts.save(activity, name, draftCode)) {
                Toast.makeText(activity, "保存失败", Toast.LENGTH_SHORT).show()
                return
            }
            if (originalName.isNotEmpty() && originalName != name) {
                DevScripts.delete(activity, originalName)
            }
            scripts = DevScripts.names(activity)
            editing = false
            Toast.makeText(activity, "已保存", Toast.LENGTH_SHORT).show()
        }

        Scaffold(
            topBar = {
                SmallTopAppBar(
                    title = "自定义脚本",
                    navigationIcon = {
                        IconButton(onClick = {
                            if (editing) editing = false else finish()
                        }) {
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
                    if (!editing) {
                        Text(
                            text = "实验性功能：脚本使用 JavaScript（Rhino）在本机运行。可用对象：log(...)、prefs.get/set/getBool/getInt/remove、account.current/user/list、app.version/packageName。脚本可读写当前账号的本地设置，请只运行自己信任的代码。",
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.padding(horizontal = 2.dp),
                        )
                        if (scripts.isEmpty()) {
                            Text(
                                text = "还没有脚本，点下方「新建脚本」添加一个。",
                                style = MiuixTheme.textStyles.footnote1,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                modifier = Modifier.padding(horizontal = 2.dp, vertical = 8.dp),
                            )
                        }
                        scripts.forEach { name ->
                            AppCard {
                                Text(
                                    text = name,
                                    style = MiuixTheme.textStyles.body1,
                                    fontWeight = FontWeight.Bold,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    TextButton(
                                        text = "运行",
                                        onClick = { runScript(DevScripts.read(activity, name)) },
                                        modifier = Modifier.weight(1f),
                                        enabled = !running,
                                    )
                                    TextButton(
                                        text = "编辑",
                                        onClick = { editScript(name) },
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(
                                        text = "删除",
                                        onClick = { deleteTarget = name },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                        Button(onClick = { newScript() }, modifier = Modifier.fillMaxWidth()) {
                            Text("新建脚本")
                        }
                    } else {
                        AppCard {
                            TextField(
                                value = draftName,
                                onValueChange = { draftName = it },
                                label = "脚本名称",
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            TextField(
                                value = draftCode,
                                onValueChange = { draftCode = it },
                                label = "JavaScript 代码",
                                singleLine = false,
                                minLines = 12,
                                maxLines = 24,
                                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            TextButton(
                                text = "取消",
                                onClick = { editing = false },
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                text = "运行",
                                onClick = { runScript(draftCode) },
                                modifier = Modifier.weight(1f),
                                enabled = !running,
                            )
                            Button(
                                onClick = { saveDraft() },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("保存")
                            }
                        }
                    }
                }

                output?.let { text ->
                    DialogContainer(
                        show = true,
                        title = "运行结果",
                        onDismissRequest = { if (!running) output = null },
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 380.dp)
                                .verticalScroll(rememberScrollState()),
                        ) {
                            Text(text = text, style = MiuixTheme.textStyles.footnote1)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            TextButton(
                                text = "关闭",
                                onClick = { output = null },
                                modifier = Modifier.weight(1f),
                                enabled = !running,
                            )
                        }
                    }
                }

                deleteTarget?.let { target ->
                    ConfirmDialog(
                        show = true,
                        title = "删除脚本",
                        message = "删除「$target」？",
                        confirmText = "删除",
                        dismissText = "取消",
                        onConfirm = {
                            deleteTarget = null
                            DevScripts.delete(activity, target)
                            scripts = DevScripts.names(activity)
                        },
                        onDismiss = { deleteTarget = null },
                    )
                }
            }
        }
    }
}
