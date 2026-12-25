package com.sdust.erke.miuix

import android.content.Context
import android.graphics.Bitmap
import android.os.Vibrator
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun hms(): String =
    SimpleDateFormat("HH:mm:ss", Locale.CHINA).format(Date())

private fun qrBitmap(content: String, size: Int): Bitmap? = try {
    val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size)
    val px = IntArray(size * size)
    for (y in 0 until size) for (x in 0 until size) {
        px[y * size + x] = if (matrix.get(x, y)) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
    }
    Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
        setPixels(px, 0, size, 0, 0, size, size)
    }
} catch (e: Exception) {
    null
}

/**
 * 「我的签到/签退二维码」弹窗（由工作人员扫码）。
 *
 * 与原版逻辑一致：二维码里的 sp 用服务器时间戳累加真实经过时间；类型未签到 → waitSign，
 * 已签到 → sign；每 2 秒轮询 detail 判断签到/签退回执。
 */
@Composable
fun SignQrDialog(
    activityId: Int,
    userId: Int,
    api: Api,
    onDismiss: () -> Unit,
    onChanged: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sizePx = with(LocalDensity.current) { 250.dp.roundToPx() }
    val openedAt = remember(activityId) { System.currentTimeMillis() }

    var qr by remember(activityId) { mutableStateOf<Bitmap?>(null) }
    var status by remember(activityId) { mutableStateOf("正在获取签到状态…") }
    var statusColor by remember(activityId) { mutableStateOf(Color(0xFF333333)) }
    var tip by remember(activityId) { mutableStateOf("") }
    var signedIn by remember(activityId) { mutableStateOf(false) }
    var serverBase by remember(activityId) { mutableLongStateOf(0L) }
    var baseIn by remember(activityId) { mutableIntStateOf(-1) }
    var baseOut by remember(activityId) { mutableIntStateOf(-1) }
    var baseSigner by remember(activityId) { mutableStateOf(false) }
    var done by remember(activityId) { mutableStateOf(false) }
    var allIn by remember(activityId) { mutableIntStateOf(-1) }
    var member by remember(activityId) { mutableIntStateOf(-1) }

    suspend fun refreshQr() {
        val base = if (serverBase > 0) serverBase else openedAt
        val sp = base + (System.currentTimeMillis() - openedAt)
        val kind = if (signedIn) "sign" else "waitSign"
        val content = "qutuo://$kind?activityId=$activityId&userId=$userId&sp=$sp?yiban=yiban_scan_result"
        val bmp = withContext(Dispatchers.Default) { qrBitmap(content, sizePx) }
        if (bmp != null) qr = bmp
    }

    suspend fun pollOnce() {
        if (done) return
        val d: JSONObject = try {
            withContext(Dispatchers.IO) { api.detail(activityId) }
        } catch (e: Exception) {
            status = "状态查询失败，正在重试…（${e.message}）"
            statusColor = Color(0xFFE67E22)
            return
        }
        val ins = d.optInt("signInCount", 0)
        val outs = d.optInt("signOutCount", 0)
        val signer = d.optInt("isSigner", 0) == 1
        signedIn = signer
        if (baseIn < 0) {
            baseIn = ins; baseOut = outs; baseSigner = signer
            if (signer) {
                statusColor = Color(0xFF0BBF9A)
                status = "✅ 已签到（如需签退可再让工作人员扫码）"
            } else {
                statusColor = Color(0xFF333333)
                status = "等待工作人员扫码…（二维码请保持打开）"
            }
            return
        }
        val signInOk = ins > baseIn || (!baseSigner && signer && ins == baseIn)
        val signOutOk = outs > baseOut
        if (signOutOk) {
            done = true
            statusColor = Color(0xFF0BBD69)
            status = "✅ 签退成功  ${hms()}"
            toast(context, "✅ 签退成功")
            Notify.post(context, "✅ 签退成功", "活动 $activityId 签退成功（${hms()}）", activityId, false)
            vibrate(context)
            onChanged()
        } else if (signInOk && !baseSigner) {
            baseSigner = true
            baseIn = maxOf(baseIn, ins)
            statusColor = Color(0xFF0BBD69)
            status = "✅ 签到成功  ${hms()}（如需签退，请再次出示）"
            toast(context, "✅ 签到成功")
            Notify.post(context, "✅ 签到成功", "活动 $activityId 签到成功（${hms()}）", activityId, false)
            vibrate(context)
            onChanged()
        } else {
            val sec = (System.currentTimeMillis() - openedAt) / 1000
            if (sec >= 20) {
                statusColor = Color(0xFFE67E22)
                status = "尚未收到签到回执…请确认工作人员已成功扫码"
            } else {
                statusColor = Color(0xFF333333)
                status = "等待工作人员扫码…（${sec}s）"
            }
        }
    }

    LaunchedEffect(activityId) {
        // 打开时先拿服务器时间与我的签到状态
        try {
            val r = withContext(Dispatchers.IO) { api.signCount(activityId) }
            val ts = r.optLong("timestamp", 0)
            if (ts > 0) serverBase = ts
            val data = r.optJSONObject("data")
            if (data != null) {
                allIn = data.optInt("signInCount", -1)
                member = data.optInt("memberCount", -1)
            }
        } catch (_: Exception) {
        }
        try {
            val d = withContext(Dispatchers.IO) { api.detail(activityId) }
            signedIn = d.optInt("isSigner", 0) == 1
            baseSigner = signedIn
            baseIn = d.optInt("signInCount", 0)
            baseOut = d.optInt("signOutCount", 0)
        } catch (_: Exception) {
        }
        tip = buildString {
            append("活动 $activityId")
            if (allIn >= 0 && member > 0) append(" · 全场已签到 $allIn/$member")
            append("\n请保持本页打开，工作人员扫码即可完成签到/签退")
        }
        statusColor = if (signedIn) Color(0xFF0BBF9A) else Color(0xFF333333)
        status = if (signedIn) "✅ 已签到（如需签退可再让工作人员扫码）"
        else "等待工作人员扫码…（二维码请保持打开）"
        refreshQr()
        launch {
            while (isActive) {
                delay(8000)
                refreshQr()
            }
        }
        launch {
            delay(600)
            while (isActive && !done) {
                pollOnce()
                delay(2000)
            }
        }
    }

    DialogContainer(
        show = true,
        title = "请把此二维码出示给工作人员扫描",
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            qr?.let {
                Image(
                    bitmap = it.asImageBitmap(),
                    contentDescription = "签到二维码",
                    modifier = Modifier
                        .size(250.dp)
                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
                        .background(Color.White),
                )
            }
            AppText(
                text = status,
                color = statusColor,
                fontSize = 15.sp,
                modifier = Modifier.padding(top = 12.dp),
            )
            AppText(
                text = tip,
                style = AppDesign.textStyles.footnote1,
                color = AppDesign.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.padding(top = 6.dp),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AppTextButton(
                    text = "刷新状态",
                    onClick = { scope.launch { pollOnce(); refreshQr() } },
                    modifier = Modifier.weight(1f),
                )
                AppButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    AppText("关闭")
                }
            }
        }
    }
}

private fun toast(context: Context, s: String) {
    Toast.makeText(context, s, Toast.LENGTH_LONG).show()
}

private fun vibrate(context: Context) {
    try {
        val v = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        v?.vibrate(200)
    } catch (_: Throwable) {
    }
}
