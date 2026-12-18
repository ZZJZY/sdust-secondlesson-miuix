package com.sdust.erke.miuix

import android.annotation.SuppressLint
import android.content.SharedPreferences
import android.os.Build
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 内置 webVPN 登录：WebView 完成统一认证，成功后保存 webVPN Cookie 供原生网络层使用。
 *
 * 普通模式显示登录页；静默模式（EXTRA_SILENT）用已保存账号密码自动登录，
 * 10 秒内未完成则返回 RESULT_CANCELED，由调用方兜底。
 */
class VpnLoginActivity : BaseActivity() {
    companion object {
        const val EXTRA_SILENT = "silent"
    }

    private lateinit var sp: SharedPreferences
    private lateinit var web: WebView
    private var silent = false
    private var done = false
    private var autoFilled = false
    private var accent = DEFAULT_ACCENT

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sp = getSharedPreferences("erke", MODE_PRIVATE)
        silent = intent.getBooleanExtra(EXTRA_SILENT, false)
        val themeMode = readThemeMode(sp)
        accent = sp.getInt("accent", DEFAULT_ACCENT)
        AppLog.i("VpnLogin.onCreate silent=$silent")
        if (!silent) statusState.value = "请在下方登录学校统一身份认证，登录成功会自动完成。"
        setContent {
            val dark = isDarkMode(themeMode)
            AppTheme(dark, accent) {
                SystemBarAppearance(dark)
                VpnScreen()
            }
        }
    }

    private val statusState = androidx.compose.runtime.mutableStateOf(
        "10 秒内未完成会自动返回，可手动登录 webVPN"
    )

    @SuppressLint("SetJavaScriptEnabled")
    private fun createWebView(): WebView {
        val w = WebView(this)
        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(w, true)
        val s = w.settings
        s.javaScriptEnabled = true
        s.domStorageEnabled = true
        s.databaseEnabled = true
        s.javaScriptCanOpenWindowsAutomatically = true
        s.userAgentString = s.userAgentString
        w.layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
        )
        w.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView, url: String?) {
                if (!autoFilled && url != null && (url.contains("/cas/login") || url.contains("cas_login"))) {
                    autoFillCas()
                }
                maybeAutoDone(url)
            }
        }
        w.loadUrl("https://webvpn.sdust.edu.cn/login?cas_login=true")
        return w
    }

    @Composable
    private fun VpnScreen() {
        BackHandler { finish() }
        val webView = remember { createWebView().also { web = it } }

        DisposableEffect(Unit) {
            onDispose {
                try {
                    web.destroy()
                } catch (_: Exception) {
                }
            }
        }

        if (silent) {
            LaunchedEffect(Unit) {
                delay(10_000)
                if (!done) {
                    done = true
                    AppLog.i("VpnLogin.silent timeout, return to manual login")
                    Toast.makeText(
                        this@VpnLoginActivity,
                        "webVPN 自动续期超时，请手动登录",
                        Toast.LENGTH_LONG,
                    ).show()
                    setResult(RESULT_CANCELED)
                    finish()
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MiuixTheme.colorScheme.background),
            ) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "正在自动续期 webVPN 登录…",
                        style = MiuixTheme.textStyles.body1,
                        color = MiuixTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = statusState.value,
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(1.dp)
                        .align(Alignment.BottomEnd),
                ) {
                    AndroidView(factory = { webView }, modifier = Modifier.size(1.dp))
                }
            }
            return
        }

        Scaffold(
            topBar = {
                SmallTopAppBar(
                    title = "webVPN 登录（校外/流量）",
                    navigationIcon = {
                        IconButton(onClick = { finish() }) {
                            Icon(MiuixIcons.Symbol.ChevronBackward.asImageVector(), contentDescription = "返回")
                        }
                    },
                )
            },
            containerColor = MiuixTheme.colorScheme.surface,
        ) { padding ->
            Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                Text(
                    text = statusState.value,
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
                AndroidView(
                    factory = { webView },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                )
                Row(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                    Button(
                        onClick = { saveCookies() },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("我已完成登录，继续")
                    }
                }
            }
        }
    }

    /** 用网页自带 JS 自动填 CAS 账号密码并提交（密码由页面 login.js 自己 RSA 加密）。 */
    private fun autoFillCas() {
        val u = sp.getString("user", "") ?: ""
        val p = sp.getString("pwd", "") ?: ""
        if (u.isEmpty() || p.isEmpty()) return
        autoFilled = true
        try {
            val ju = org.json.JSONObject.quote(u)
            val jp = org.json.JSONObject.quote(p)
            val js = "(function(){try{var u=document.getElementById('username');" +
                "var p=document.getElementById('ppassword');" +
                "if(u&&p){u.value=$ju;p.value=$jp;" +
                "if(typeof checkForm==='function'){checkForm();}" +
                "else{var f=document.getElementById('fm1');if(f)f.submit();}}}catch(e){}})();"
            web.evaluateJavascript(js, null)
            if (!silent) statusState.value = "已自动填写账号，正在登录…"
        } catch (_: Exception) {
        }
    }

    private fun maybeAutoDone(url: String?) {
        try {
            val ck = CookieManager.getInstance().getCookie("https://webvpn.sdust.edu.cn")
            val hasTicket = ck != null && ck.contains("wengine_vpn_ticketwebvpn_sdust_edu_cn=")
            val notLogin = url != null && url.contains("webvpn.sdust.edu.cn") &&
                !url.contains("cas_login") && !url.contains("/cas/login")
            if (hasTicket && notLogin) saveCookies()
        } catch (_: Exception) {
        }
    }

    private fun saveCookies() {
        if (done) return
        try {
            val ck = CookieManager.getInstance().getCookie("https://webvpn.sdust.edu.cn")
            if (ck == null || !ck.contains("wengine_vpn_ticketwebvpn_sdust_edu_cn=")) {
                if (!silent) {
                    Toast.makeText(this, "还没检测到 webVPN 登录态，请先在页面里完成登录", Toast.LENGTH_LONG).show()
                }
                return
            }
            CookieManager.getInstance().flush()
            sp.edit().putString("vpn_cookie", ck).putBoolean("use_vpn", true).apply()
            Vpn.markSaved(sp)
            done = true
            AppLog.i("VpnLogin.saveCookies: ok silent=$silent cookieLen=${ck.length}")
            Toast.makeText(this, if (silent) "webVPN 已自动续期" else "webVPN 登录已保存", Toast.LENGTH_SHORT).show()
            setResult(RESULT_OK)
            finish()
        } catch (e: Exception) {
            AppLog.e("VpnLogin.saveCookies failed: ${e.message}", e)
            if (!silent) Toast.makeText(this, "保存失败：${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}
