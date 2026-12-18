package com.sdust.erke.miuix

import android.app.Activity
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.KeyboardOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 独立登录页：本地有登录信息则自动登录，失败或未登录才展示登录表单。 */
class LoginActivity : BaseActivity() {
    companion object {
        /** 添加账号时传入原账号 id，登录页显示返回键，返回时恢复该账号。 */
        const val EXTRA_BACK_ACCOUNT = "back_account"
    }

    private lateinit var sp: SharedPreferences
    private val api = Api()
    private var backAccountId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sp = getSharedPreferences("erke", MODE_PRIVATE)
        backAccountId = intent.getStringExtra(EXTRA_BACK_ACCOUNT)
        api.setVpn(sp.getBoolean("use_vpn", false), sp.getString("vpn_cookie", ""))
        val themeMode = readThemeMode(sp)
        val accent = sp.getInt("accent", DEFAULT_ACCENT)
        AppLog.i("Login.onCreate: tokenPresent=${(sp.getString("token", "") ?: "").isNotEmpty()}")
        setContent {
            val dark = isDarkMode(themeMode)
            AppTheme(dark, accent) {
                SystemBarAppearance(dark)
                LoginScreen()
            }
        }
    }

    @Composable
    private fun LoginScreen() {
        val scope = rememberCoroutineScope()
        var user by remember { mutableStateOf(sp.getString("user", "") ?: "") }
        var pwd by remember { mutableStateOf(sp.getString("pwd", "") ?: "") }
        var busy by remember { mutableStateOf(false) }
        var status by remember { mutableStateOf("") }
        var vpnStatus by remember { mutableStateOf(Vpn.statusText(sp)) }
        var showVpnPrompt by remember { mutableStateOf(false) }
        var showCrashPrompt by remember { mutableStateOf(false) }
        var refreshTried by remember { mutableStateOf(false) }
        var vpnResult by remember { mutableStateOf<Pair<Boolean, Boolean>?>(null) }

        val silentLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
            vpnResult = (r.resultCode == Activity.RESULT_OK) to true
        }
        val normalLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
            vpnResult = (r.resultCode == Activity.RESULT_OK) to false
        }

        fun refreshVpnStatus() {
            vpnStatus = Vpn.statusText(sp)
        }

        fun setBusy(b: Boolean, text: String? = null) {
            busy = b
            if (text != null) status = text
        }

        fun goMain() {
            AppLog.i("Login: goMain -> MainActivity")
            startActivity(Intent(this@LoginActivity, MainActivity::class.java))
            finish()
        }

        /** 添加账号时返回：删除刚建的空账号并恢复原账号。 */
        fun backToPreviousAccount() {
            val target = backAccountId ?: return
            val newId = Accounts.currentId(this@LoginActivity)
            Accounts.switchTo(this@LoginActivity, target)
            if (newId != target) Accounts.remove(this@LoginActivity, newId)
            val i = Intent(this@LoginActivity, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(i)
            finish()
        }

        fun startVpnLogin() {
            sp.edit().putString("user", user.trim()).putString("pwd", pwd).apply()
            normalLauncher.launch(Intent(this@LoginActivity, VpnLoginActivity::class.java))
        }

        fun promptVpn() {
            showVpnPrompt = true
        }

        fun attemptAutoLogin() {
            val token = sp.getString("token", "") ?: ""
            val u = sp.getString("user", "") ?: ""
            val p = sp.getString("pwd", "") ?: ""
            AppLog.i("Login.auto: token=${token.isNotEmpty()} user=${u.isNotEmpty()} pwd=${p.isNotEmpty()}")
            if (token.isEmpty() && (u.isEmpty() || p.isEmpty())) {
                AppLog.i("Login.auto: no saved credentials, show form")
                status = "请登录"
                return
            }
            setBusy(true, "检测到本地登录信息，正在自动登录…")
            scope.launch {
                try {
                    if (token.isNotEmpty()) {
                        api.setToken(token)
                        val info = withContext(Dispatchers.IO) { api.myInfo() }
                        AppLog.i("Login.auto: myInfo code=${info.optInt("code", -1)}")
                        if (info.optInt("code", -1) == 0) {
                            withContext(Dispatchers.Main) { goMain() }
                            return@launch
                        }
                    }
                    if (u.isEmpty() || p.isEmpty()) throw Exception("本地没有完整账号密码")
                    AppLog.i("Login.auto: token invalid, CAS login with saved credentials")
                    val t = withContext(Dispatchers.IO) { api.login(u, p) }
                    sp.edit().putString("token", t).putString("user", u).putString("pwd", p).apply()
                    withContext(Dispatchers.Main) { goMain() }
                } catch (e: Exception) {
                    val m = e.message
                    AppLog.e("Login.auto failed: $m", e)
                    withContext(Dispatchers.Main) {
                        if (looksBlocked(m)) {
                            if (Vpn.on(sp) && Vpn.hasCreds(sp) && !refreshTried) {
                                refreshTried = true
                                setBusy(true, "webVPN 会话可能已过期，正在自动续期…")
                                AppLog.i("Login.auto: blocked, launch silent VPN refresh")
                                silentLauncher.launch(
                                    Intent(this@LoginActivity, VpnLoginActivity::class.java)
                                        .putExtra(VpnLoginActivity.EXTRA_SILENT, true)
                                )
                            } else {
                                setBusy(false, "当前网络无法直连，请使用 webVPN 登录")
                                promptVpn()
                            }
                        } else {
                            setBusy(false, "自动登录失败，请手动登录：$m")
                        }
                    }
                }
            }
        }

        fun doLogin() {
            if (busy) return
            val u = user.trim()
            val p = pwd
            if (u.isEmpty() || p.isEmpty()) {
                Toast.makeText(this@LoginActivity, "请填写学号和密码", Toast.LENGTH_SHORT).show()
                return
            }
            AppLog.i("Login.doLogin: start user=${u.isNotEmpty()}")
            setBusy(true, "登录中…")
            scope.launch {
                try {
                    val t = withContext(Dispatchers.IO) { api.login(u, p) }
                    AppLog.i("Login.doLogin: success tokenLen=${t.length}")
                    sp.edit().putString("token", t).putString("user", u).putString("pwd", p).apply()
                    withContext(Dispatchers.Main) { goMain() }
                } catch (e: Exception) {
                    val m = e.message
                    AppLog.e("Login.doLogin failed: $m", e)
                    withContext(Dispatchers.Main) {
                        if (looksBlocked(m)) {
                            setBusy(false, "当前网络无法直连，请使用 webVPN 登录")
                            promptVpn()
                        } else {
                            setBusy(false, "登录失败：$m")
                        }
                    }
                }
            }
        }

        fun startupFlow() {
            if (Vpn.needsRefresh(sp) && Vpn.hasCreds(sp)) {
                refreshTried = true
                setBusy(true, "webVPN 会话即将过期，正在自动续期…")
                AppLog.i("Login.startup: silent VPN refresh required")
                silentLauncher.launch(
                    Intent(this@LoginActivity, VpnLoginActivity::class.java)
                        .putExtra(VpnLoginActivity.EXTRA_SILENT, true)
                )
            } else {
                attemptAutoLogin()
            }
        }

        LaunchedEffect(Unit) {
            val pending = AppLog.hasPendingCrash(this@LoginActivity)
            AppLog.i(
                "Login.startup: token=${(sp.getString("token", "") ?: "").isNotEmpty()}" +
                    " user=${(sp.getString("user", "") ?: "").isNotEmpty()}" +
                    " vpnOn=${Vpn.on(sp)} pendingCrash=$pending"
            )
            if (pending) {
                showCrashPrompt = true
                setBusy(false, "检测到上次运行崩溃，可查看日志或继续登录")
            } else {
                startupFlow()
            }
        }

        LaunchedEffect(vpnResult) {
            val r = vpnResult ?: return@LaunchedEffect
            vpnResult = null
            AppLog.i("Login.vpnResult: ok=${r.first} silent=${r.second}")
            if (r.second) {
                api.setVpn(Vpn.on(sp), Vpn.cookie(sp))
                refreshVpnStatus()
                if (r.first) setBusy(true, "webVPN 已自动续期，正在登录…")
                else setBusy(true, "webVPN 续期未完成，正在尝试直连/登录…")
                attemptAutoLogin()
            } else {
                if (r.first) {
                    api.setVpn(true, sp.getString("vpn_cookie", ""))
                    refreshVpnStatus()
                    setBusy(true, "webVPN 已登录，正在重试…")
                    attemptAutoLogin()
                } else {
                    setBusy(false, "已取消 webVPN 登录")
                }
            }
        }

        if (backAccountId != null) {
            BackHandler { backToPreviousAccount() }
        }
        Scaffold(containerColor = MiuixTheme.colorScheme.background) { padding ->
            Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(MiuixTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "二课",
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "二课助手",
                    style = MiuixTheme.textStyles.title1,
                    fontWeight = FontWeight.Bold,
                    color = MiuixTheme.colorScheme.primary,
                )
                Text(
                    text = "山东科技大学 · 第二课堂",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(top = 4.dp, bottom = 18.dp),
                )

                AppCard(modifier = Modifier.fillMaxWidth()) {
                    TextField(
                        value = user,
                        onValueChange = { user = it },
                        label = "学号",
                        singleLine = true,
                        enabled = !busy,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Next),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    TextField(
                        value = pwd,
                        onValueChange = { pwd = it },
                        label = "统一身份认证密码",
                        singleLine = true,
                        enabled = !busy,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = { doLogin() },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(if (busy) "请稍候…" else "登 录")
                    }
                    if (status.isNotEmpty()) {
                        Text(
                            text = status,
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp),
                        )
                    }
                }

                Text(
                    text = "校外 / 手机流量访问：请先在上方输入学号和密码。登录时如需 webVPN 会弹出提示，按提示登录即可。",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 16.dp),
                )
                Text(
                    text = vpnStatus,
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 10.dp),
                )
                TextButton(
                    text = "查看调试 / 崩溃日志",
                    onClick = {
                        startActivity(Intent(this@LoginActivity, LogViewActivity::class.java))
                    },
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            if (backAccountId != null) {
                IconButton(
                    onClick = { backToPreviousAccount() },
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                ) {
                    Icon(MiuixIcons.Symbol.ChevronBackward.asImageVector(), contentDescription = "返回原账号")
                }
            }
            }

            ConfirmDialog(
                show = showVpnPrompt,
                title = "需要 webVPN",
                message = "检测到当前网络（如手机流量）无法直连第二课堂，需要用学校 webVPN 登录一次。是否现在登录？",
                confirmText = "去登录 webVPN",
                dismissText = "取消",
                onConfirm = {
                    showVpnPrompt = false
                    startVpnLogin()
                },
                onDismiss = { showVpnPrompt = false },
            )

            ConfirmDialog(
                show = showCrashPrompt,
                title = "上次运行崩溃",
                message = "崩溃日志已保存：\n${AppLog.crashPath(this@LoginActivity)}\n\n先查看并复制给开发者，或直接继续登录。",
                confirmText = "查看日志",
                dismissText = "继续登录",
                onConfirm = {
                    AppLog.clearPending(this@LoginActivity)
                    showCrashPrompt = false
                    startActivity(Intent(this@LoginActivity, LogViewActivity::class.java))
                },
                onDismiss = {
                    AppLog.clearPending(this@LoginActivity)
                    showCrashPrompt = false
                    startupFlow()
                },
            )
        }
    }
}

private fun looksBlocked(m: String?): Boolean = isBlocked(m)
