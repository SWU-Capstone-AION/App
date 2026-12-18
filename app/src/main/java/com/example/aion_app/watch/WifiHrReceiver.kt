package com.example.aion_app.watch

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import android.provider.Settings
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.InputStream
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket

private const val TAG = "AionHr"

/** 워치 앱 TabletLink 와 같아야 한다 */
private const val SERVICE_TYPE = "_aionhr._tcp"

/** 이 포트로 받는다. 이미 쓰고 있으면 빈 포트를 받아서 그 번호를 알린다 */
const val HR_WIFI_PORT = 8766

/** 마지막 화면이 떠난 뒤 이만큼 기다렸다가 닫는다. 화면 전환·잠깐 앱 내리기로 끊기지 않게 */
private const val STOP_GRACE_MS = 60_000L

/** 8766 포트가 아직 안 풀렸을 때 다시 시도하는 횟수와 간격 */
private const val BIND_RETRIES = 5
private const val BIND_RETRY_DELAY_MS = 400L

/**
 * 갤럭시 탭은 워치와 페어링이 안 되므로, 워치가 같은 Wi-Fi로 직접 보내는 심박을 받는다.
 *
 *  - 같은 Wi-Fi에 "AION · <기기 이름>" 으로 자신을 알린다 (NSD). 워치 화면의 "보낼 곳" 목록에 이 이름이 보인다
 *  - POST /aion/hr  {"node":"<워치 id>","bpm":78,"at":1759...}  을 받아 WatchHeartRate 로 넘긴다
 *  - 워치는 못 보낸 값을 다시 보내므로, 블루투스 수신과 같은 기준(워치 id + 측정 시각)으로 중복을 거른다
 *
 * 아동 쪽 화면(홈·마이페이지·모니터링·미니게임)에 있는 동안 연다. 여러 곳이 같이 쓰므로 사용 횟수를 세고,
 * 마지막 사용자가 떠나도 [STOP_GRACE_MS] 동안은 열어 둔다.
 * ⚠ 같은 Wi-Fi 안에서 평문 http 로 받는다. 학교망에서 쓰기 전에 암호화·인증을 붙여야 한다.
 */
object WifiHrReceiver {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var users = 0
    private var job: Job? = null
    private var server: ServerSocket? = null
    private var nsd: NsdManager? = null
    /** 지금 걸어 둔 NSD 등록 리스너. 리스너는 한 번 등록에 한 번만 쓸 수 있어서 매번 새로 만든다 */
    private var registration: NsdManager.RegistrationListener? = null
    /** 마지막 사용자가 떠난 뒤 실제로 닫기까지 기다리는 작업 */
    private var pendingStop: Job? = null

    @Synchronized
    fun acquire(context: Context) {
        users++
        // 화면을 옮기는 사이(release → acquire)에는 닫지 않고 그대로 이어 쓴다
        pendingStop?.cancel()
        pendingStop = null
        if (job == null) start(context.applicationContext)
    }

    /**
     * 마지막 사용자가 떠나도 바로 닫지 않고 [STOP_GRACE_MS] 동안 기다린다.
     * 예전에는 화면을 옮길 때마다 닫았다 다시 열면서 NSD 재등록이 실패하거나 포트가 바뀌어,
     * 워치가 태블릿을 다시 찾느라 몇 분씩 끊겼다.
     */
    @Synchronized
    fun release() {
        if (users == 0) return
        users--
        if (users > 0) return
        pendingStop?.cancel()
        pendingStop = scope.launch {
            delay(STOP_GRACE_MS)
            synchronized(this@WifiHrReceiver) {
                if (users == 0) stop()
                pendingStop = null
            }
        }
    }

    private fun start(context: Context) {
        HrRecordLog.init(context)
        job = scope.launch {
            val ss = bindServer() ?: run {
                synchronized(this@WifiHrReceiver) { job = null }
                return@launch
            }
            // 소켓을 여는 사이에 stop 됐으면 바로 닫는다 (예전에는 포트를 잡은 채 남아 다음엔 다른 포트로 열렸다)
            val stillWanted = synchronized(this@WifiHrReceiver) {
                if (job == coroutineContext[Job] ) { server = ss; true } else false
            }
            if (!stillWanted) { runCatching { ss.close() }; return@launch }

            advertise(context, ss.localPort)
            Log.d(TAG, "Wi-Fi 수신 대기: 포트 ${ss.localPort}")
            try {
                while (isActive) {
                    val socket = runCatching { ss.accept() }.getOrNull() ?: break
                    launch { runCatching { handle(socket) }.onFailure { Log.w(TAG, "Wi-Fi 요청 처리 실패: ${it.message}") } }
                }
            } finally {
                runCatching { ss.close() }
            }
        }
    }

    /**
     * 워치가 기억한 주소(포트 8766)가 계속 맞도록 같은 포트를 몇 번 더 시도한다.
     * 그래도 안 되면 빈 포트를 받는다 (NSD 로 새 포트를 알리므로 워치가 다시 찾을 수 있다).
     */
    private suspend fun bindServer(): ServerSocket? {
        repeat(BIND_RETRIES) { attempt ->
            val ss = runCatching {
                ServerSocket().apply { reuseAddress = true; bind(InetSocketAddress(HR_WIFI_PORT)) }
            }.getOrNull()
            if (ss != null) return ss
            if (attempt < BIND_RETRIES - 1) delay(BIND_RETRY_DELAY_MS)
        }
        Log.w(TAG, "포트 $HR_WIFI_PORT 사용 중 → 빈 포트로 연다")
        return runCatching { ServerSocket(0) }
            .onFailure { Log.w(TAG, "Wi-Fi 수신 시작 실패: ${it.message}") }
            .getOrNull()
    }

    @Synchronized
    private fun stop() {
        // 등록 결과가 오기 전이어도 지금 리스너로 해제한다 (예전에는 registered=false 라 해제를 건너뛰었다)
        registration?.let { listener -> runCatching { nsd?.unregisterService(listener) } }
        registration = null
        runCatching { server?.close() }
        server = null
        job?.cancel()
        job = null
        Log.d(TAG, "Wi-Fi 수신 종료")
    }

    // ---- 같은 Wi-Fi에 알리기 ----

    private fun newRegistrationListener() = object : NsdManager.RegistrationListener {
        override fun onServiceRegistered(info: NsdServiceInfo) {
            Log.d(TAG, "Wi-Fi 알림 등록: ${info.serviceName}")
        }
        override fun onRegistrationFailed(info: NsdServiceInfo, errorCode: Int) {
            Log.w(TAG, "Wi-Fi 알림 등록 실패: $errorCode")
        }
        override fun onServiceUnregistered(info: NsdServiceInfo) {}
        override fun onUnregistrationFailed(info: NsdServiceInfo, errorCode: Int) {}
    }

    private fun advertise(context: Context, port: Int) {
        val manager = context.getSystemService(NsdManager::class.java) ?: return
        nsd = manager
        val info = NsdServiceInfo().apply {
            serviceName = "AION · ${deviceName(context)}"
            serviceType = SERVICE_TYPE
            setPort(port)
        }
        val listener = newRegistrationListener()
        synchronized(this) {
            // 그사이 stop 됐으면 알리지 않는다
            if (job == null) return
            registration = listener
        }
        runCatching { manager.registerService(info, NsdManager.PROTOCOL_DNS_SD, listener) }
            .onFailure {
                Log.w(TAG, "Wi-Fi 알림 실패: ${it.message}")
                synchronized(this) { if (registration === listener) registration = null }
            }
    }

    /** 설정 > 휴대전화 정보의 기기 이름 (예: "은서의 Galaxy Tab S9"). 없으면 모델명 */
    private fun deviceName(context: Context): String =
        runCatching { Settings.Global.getString(context.contentResolver, "device_name") }.getOrNull()
            ?.takeIf { it.isNotBlank() } ?: Build.MODEL

    // ---- 요청 하나 처리 ----

    private fun handle(socket: Socket) = socket.use { s ->
        val now = System.currentTimeMillis()
        s.soTimeout = 5_000
        val input = s.getInputStream().buffered()
        val requestLine = input.readLine() ?: return
        var length = 0
        while (true) {
            val line = input.readLine() ?: return
            if (line.isEmpty()) break
            if (line.startsWith("Content-Length:", ignoreCase = true)) {
                length = line.substringAfter(':').trim().toIntOrNull() ?: 0
            }
        }
        val ok = requestLine.startsWith("POST /aion/hr") && length in 1..4_096 &&
            runCatching { accept(String(input.readExactly(length), Charsets.UTF_8), now) }
                .onFailure { Log.w(TAG, "Wi-Fi 수신 파싱 실패: ${it.message}") }
                .isSuccess
        val status = if (ok) "200 OK" else "400 Bad Request"
        // 응답 본문에 개인 기준선 단계를 실어 보낸다. 워치가 화면에 "평소 심박 모으는 중 · 1분 20초"처럼 보여 준다
        val body = if (ok) stageJson(System.currentTimeMillis()).toByteArray(Charsets.UTF_8) else ByteArray(0)
        val head = "HTTP/1.1 $status\r\nContent-Type: application/json; charset=utf-8\r\n" +
            "Content-Length: ${body.size}\r\nConnection: close\r\n\r\n"
        val out = s.getOutputStream()
        out.write(head.toByteArray())
        out.write(body)
        out.flush()
    }

    /**
     * {"phase":"READY","progress":1.0,"count":312,"m":76.0,"s":4.4,"risk":0.35}
     * m·s 는 모으는 중이면 지금까지 모은 값으로 낸 중간값이다. risk 는 기준선이 준비된 뒤에만 있다.
     */
    private fun stageJson(now: Long): String {
        val state = WatchHeartRate.hrState.value
        val p = baselineProgress(state, WatchHeartRate.pending.value, now, WatchHeartRate.gateStatus.value)
        return JSONObject().apply {
            put("phase", p.phase.name)
            put("progress", Math.round(p.progress * 100) / 100.0)
            p.remainSec?.let { put("remainSec", it) }
            put("count", p.count)
            if (p.paused) { put("paused", true); put("pausedSec", p.pausedSec) }
            p.m?.let { put("m", Math.round(it * 10) / 10.0) }
            p.s?.let { put("s", Math.round(it * 10) / 10.0) }
            state.risk(now)?.let { put("risk", Math.round(it * 100) / 100.0) }
        }.toString()
    }

    private fun accept(json: String, now: Long) {
        val obj = JSONObject(json)
        val node = obj.getString("node")
        val bpm = obj.getInt("bpm")
        val at = obj.getLong("at")
        if (!RecentKeys.firstTime("$node:$at")) return
        Log.d(TAG, "Wi-Fi 수신: bpm=$bpm, 지연=${now - at}ms")
        WatchHeartRate.onReceived(bpm, at = at, receivedAt = now)
    }

    /** HTTP 머리글 한 줄 (CRLF 제외). 스트림이 끝나면 null */
    private fun InputStream.readLine(): String? {
        val sb = StringBuilder()
        while (true) {
            val c = read()
            if (c == -1) return if (sb.isEmpty()) null else sb.toString()
            if (c == '\n'.code) return sb.toString().trimEnd('\r')
            sb.append(c.toChar())
        }
    }

    private fun InputStream.readExactly(n: Int): ByteArray {
        val buf = ByteArray(n)
        var off = 0
        while (off < n) {
            val r = read(buf, off, n - off)
            if (r == -1) error("본문이 짧음")
            off += r
        }
        return buf
    }
}
