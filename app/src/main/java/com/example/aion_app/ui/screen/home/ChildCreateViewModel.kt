package com.example.aion_app.ui.screen.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.aion_app.data.auth.AuthRepository
import com.example.aion_app.data.auth.FirebaseAuthRepository
import com.example.aion_app.ui.screen.login.ChildProfile
import kotlinx.coroutines.launch

// ============================================
// 교사앱 「새 계정 만들기」 화면용 ViewModel
// ============================================
// 기본 정보(1단계)는 화면에서 들고 있다가, 계정 정보(2단계)에서 [등록하기]를 누르면
// 둘을 합쳐 한 번에 계정을 만든다.
class ChildCreateViewModel(
    private val authRepository: AuthRepository = FirebaseAuthRepository()
) : ViewModel() {

    var isCreating by mutableStateOf(false)
        private set

    /** 아이디 칸 아래에 보여줄 문구 (중복 등) */
    var idError by mutableStateOf<String?>(null)
        private set

    /** 비밀번호 칸 아래에 보여줄 문구 (규칙 안 맞음) */
    var passwordError by mutableStateOf<String?>(null)
        private set

    /** 그 외 실패 (네트워크 등) — 버튼 위에 보여준다 */
    var errorMessage by mutableStateOf<String?>(null)
        private set

    fun clearIdError() { idError = null }
    fun clearPasswordError() { passwordError = null }

    fun create(
        profile: ChildProfile,
        loginId: String,
        password: String,
        onSuccess: () -> Unit
    ) {
        // 등록 중에 버튼을 또 눌러도 두 번 만들어지지 않게
        if (isCreating) return

        isCreating = true
        idError = null
        passwordError = null
        errorMessage = null

        viewModelScope.launch {
            authRepository.createChildForTeacher(loginId, password, profile)
                .onSuccess { onSuccess() }
                .onFailure { error ->
                    val message = error.message ?: "등록에 실패했어요. 잠시 후 다시 시도해 주세요."
                    when {
                        "아이디" in message -> idError = message
                        "8자" in message -> passwordError = message
                        else -> errorMessage = message
                    }
                }
            isCreating = false
        }
    }
}
