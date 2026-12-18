package com.example.aion_app

import android.content.Context
import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.example.aion_app.navigation.AionNavHost
import com.example.aion_app.ui.theme.AionTheme

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.example.aion_app.data.messaging.AionMessagingService

import android.content.Intent
import com.example.aion_app.data.messaging.AlertBus
import com.example.aion_app.data.messaging.DangerAlert
import com.example.aion_app.data.messaging.AlertKind

import androidx.lifecycle.lifecycleScope
import com.example.aion_app.data.alert.AlertReadStore
import com.example.aion_app.data.alert.AlertRepository
import kotlinx.coroutines.launch
import com.google.firebase.auth.FirebaseAuth
import com.example.aion_app.watch.WatchHeartRate

import android.view.MotionEvent
import com.example.aion_app.monitor.rule.RuleV3TouchBus

// ============================================
// 기기 판별 기준
// ============================================
// 안드로이드 표준인 sw600dp 를 그대로 쓴다.
// smallestScreenWidthDp 는 '화면의 짧은 변' 이라 기기를 어떻게 돌려도 값이 바뀌지 않는다.
// → 회전 고정을 걸어둔 뒤에 읽어도 결과가 흔들리지 않는다.
const val TabletSmallestWidthDp = 600

fun isTabletDevice(context: Context): Boolean =
    context.resources.configuration.smallestScreenWidthDp >= TabletSmallestWidthDp

class MainActivity : ComponentActivity() {

    // 권한 결과는 따로 처리하지 않는다.
    // 거부해도 앱은 정상 동작하고, 알림만 표시되지 않는다.
    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 홈 배너 NEW 표시용 '확인한 알림' 저장소
        AlertReadStore.init(this)

        // 로그인한 계정이 바뀌면(다른 아동·로그아웃) 심박 개인 기준선을 새로 모은다
        watchAuthForBaseline()

        createNotificationChannel()
        requestNotificationPermission()

        // 알림을 눌러서 앱이 열린 경우
        handleAlertIntent(intent)

        // 서버를 미리 깨워둔다 (Render 무료 플랜 콜드 스타트 대비)
        lifecycleScope.launch {
            AlertRepository().warmUp()
        }

        // 시스템바(상태바/내비게이션바) 여백은 AionNavHost 에서 처리한다.
        // 스플래시만 풀블리드로 둬야 해서 현재 라우트를 아는 쪽에 두는 게 맞다.
        setContent {
            AionTheme {
                AionNavHost()
            }
        }
    }

    /**
     * 모든 화면 터치를 상동행동 규칙모델 v3 에도 알린다 (기능적 행동 제외 규칙).
     * 태블릿을 두드리는 동안의 손·팔 반복은 상동행동으로 세지 않기 위함이다.
     * 기록만 하고 터치는 원래대로 화면에 전달한다.
     */
    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        RuleV3TouchBus.onMotionEvent(ev)
        return super.dispatchTouchEvent(ev)
    }

    /**
     * 알림 채널을 앱 시작 시 미리 만들어 둔다.
     *
     * 앱이 백그라운드일 때는 시스템이 알림을 직접 띄우는데,
     * 그 시점에 채널이 없으면 알림이 조용히 무시된다.
     */
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(AionMessagingService.CHANNEL_ID) != null) return

        val channel = NotificationChannel(
            AionMessagingService.CHANNEL_ID,
            "상동행동 알림",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "아동에게 상동행동이 감지되면 알려줍니다."
            enableVibration(true)
        }
        manager.createNotificationChannel(channel)
    }

    /** 안드로이드 13부터는 알림 권한을 사용자에게 받아야 한다. */
    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return

        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED

        if (!granted) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    /** 화면 회전 등으로 액티비티가 다시 만들어져도 리스너는 한 번만 건다 */
    private fun watchAuthForBaseline() {
        if (authListenerAdded) return
        authListenerAdded = true
        FirebaseAuth.getInstance().addAuthStateListener { auth ->
            WatchHeartRate.onUserChanged(auth.currentUser?.uid)
        }
    }

    // 앱이 이미 떠 있는 상태에서 알림을 누르면 onCreate 대신 여기로 온다
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleAlertIntent(intent)
    }

    override fun onStart() {
        super.onStart()
        AlertBus.isAppForeground = true
    }

    override fun onStop() {
        super.onStop()
        AlertBus.isAppForeground = false
    }

    /** 알림에 실려 온 알림 정보를 팝업으로 넘긴다. */
    private fun handleAlertIntent(intent: Intent?) {
        val childId = intent?.getStringExtra(AionMessagingService.EXTRA_CHILD_ID) ?: return
        val childName = intent.getStringExtra(AionMessagingService.EXTRA_CHILD_NAME) ?: return
        val kind = runCatching {
            AlertKind.valueOf(intent.getStringExtra(AionMessagingService.EXTRA_KIND).orEmpty())
        }.getOrDefault(AlertKind.DANGER)

        AlertBus.push(
            DangerAlert(
                kind = kind,
                childId = childId,
                childName = childName,
                gender = intent.getStringExtra(AionMessagingService.EXTRA_GENDER).orEmpty(),
                age = intent.getIntExtra(AionMessagingService.EXTRA_AGE, 0),
                // 이미 팝업으로 본 알림이면 AlertBus 가 다시 띄우지 않는다
                alertId = intent.getStringExtra(AionMessagingService.EXTRA_ALERT_ID).orEmpty(),
            )
        )
    }


    private companion object {
        /** 계정 변경 리스너를 프로세스에서 한 번만 걸었는지 */
        var authListenerAdded = false
    }
}
