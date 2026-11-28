package com.example.aion_app.data.alert

import android.content.Context
import android.content.SharedPreferences
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// ============================================================
// 교사가 어디까지 알림을 확인했는지 기억하는 저장소
// ============================================================
// 홈 배너의 NEW 를 '아직 확인 안 한 알림'일 때만 띄우려고 만들었다.
//
// 서버에는 읽음 기록이 없어서 폰 안에 저장한다.
// 알림 id 는 새 알림일수록 커지므로, '마지막으로 확인한 알림 id' 하나만 들고 있으면 된다.
//   최근 알림 id > 저장된 id → 아직 확인 안 함 → NEW 표시
//
// 확인한 것으로 치는 때
//   ① 알림센터에 들어가 목록을 불러왔을 때 (목록에서 가장 큰 id 까지)
//   ② 위험·도움 요청 팝업에서 [확인]을 눌렀을 때 (그 알림 id 까지)
//
// 교사 계정마다 따로 저장한다 (last_read_alert_id_{uid}).
// 한 폰에서 다른 선생님이 로그인해도 서로 섞이지 않는다.
object AlertReadStore {

    private const val PREFS_NAME = "alert_read"

    private var prefs: SharedPreferences? = null

    // 값이 바뀔 때마다 1씩 오른다. 화면은 이 값을 보고 다시 그린다.
    private val _changes = MutableStateFlow(0)
    val changes: StateFlow<Int> = _changes.asStateFlow()

    /** 앱 시작 시 한 번 부른다 (MainActivity.onCreate) */
    fun init(context: Context) {
        if (prefs == null) {
            prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }
    }

    private fun key(): String {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: "guest"
        return "last_read_alert_id_$uid"
    }

    /** 마지막으로 확인한 알림 id. 한 번도 확인한 적 없으면 0 */
    fun lastReadId(): Int = prefs?.getInt(key(), 0) ?: 0

    /** 이 알림이 아직 확인 안 한 알림인지 */
    fun isUnread(alertId: Int): Boolean = alertId > lastReadId()

    /**
     * 이 id 까지 확인한 것으로 저장한다.
     * 이미 더 큰 id 까지 확인했으면 그대로 둔다 (뒤로 돌아가지 않게).
     */
    fun markRead(alertId: Int?) {
        if (alertId == null || alertId <= lastReadId()) return
        prefs?.edit()?.putInt(key(), alertId)?.apply()
        _changes.value++
    }
}
