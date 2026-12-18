package com.example.aion_app.ui.screen.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.aion_app.ui.component.AionPasswordField
import com.example.aion_app.ui.component.AionTextField
import com.example.aion_app.ui.screen.login.BasicInfoStep
import com.example.aion_app.ui.screen.login.ChildProfile
import com.example.aion_app.ui.screen.login.OnboardingCompleteScreen
import com.example.aion_app.ui.screen.login.SectionLabel
import com.example.aion_app.ui.screen.login.StepScaffold
import com.example.aion_app.ui.theme.AionTheme
import com.example.aion_app.ui.theme.Red

// ============================================
// 교사앱 「새 계정 만들기」
// ============================================
// 선생님이 아이 계정을 대신 만든다. (피그마 '프로필 설정_비밀번호_...' 화면 기준, 보호자 단계는 뺌)
//   1/2 기본 정보 : 이름 · 성별 · 생년월일   ← 회원가입 1단계 화면을 그대로 재사용
//   2/2 계정 정보 : 아이디 · 임시 비밀번호 → [등록하기]
//   완료          : "등록이 완료되었습니다." → [확인] 누르면 홈으로
//
// 감각특성·상동행동은 받지 않는다. 비어 있는 채로 만들고 아이 마이페이지에서 채운다.
private const val TopBarTitle = "새 계정 만들기"
private const val TotalSteps = 2

// 비밀번호 규칙 (서버 쪽 검사와 같은 규칙) — 칸 옆 체크 표시용
private val PasswordPattern = Regex("^(?=.*[A-Za-z])(?=.*\\d).{8,}$")

@Composable
fun ChildCreateScreen(
    isCreating: Boolean,
    idError: String?,
    passwordError: String?,
    errorMessage: String?,
    onIdChange: () -> Unit,
    onPasswordChange: () -> Unit,
    onCreate: (profile: ChildProfile, loginId: String, password: String, onDone: () -> Unit) -> Unit,
    onExit: () -> Unit,        // 1단계에서 뒤로가기
    onFinish: () -> Unit       // 완료 화면 [확인]
) {
    // 1 = 기본 정보, 2 = 계정 정보, 3 = 완료
    var step by remember { mutableIntStateOf(1) }
    var profile by remember { mutableStateOf(ChildProfile()) }
    var loginId by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    // 휴대폰 뒤로가기도 화면의 < 버튼과 똑같이 동작하게
    BackHandler(enabled = step == 2 && !isCreating) { step = 1 }
    BackHandler(enabled = step == 3) { onFinish() }

    when (step) {
        1 -> BasicInfoStep(
            current = profile,
            onBackClick = onExit,
            onNext = { updated ->
                profile = updated
                step = 2
            },
            topBarTitle = TopBarTitle,
            stepLabel = "1 / $TotalSteps",
            heading = "기본 정보"
        )

        2 -> StepScaffold(
            nextEnabled = loginId.isNotBlank() && password.isNotBlank() && !isCreating,
            onBackClick = { if (!isCreating) step = 1 },
            onNext = { onCreate(profile, loginId, password) { step = 3 } },
            topBarTitle = TopBarTitle,
            stepLabel = "2 / $TotalSteps",
            heading = "계정 정보",
            nextText = if (isCreating) "등록 중..." else "등록하기"
        ) {
            // ===== 아이디 =====
            SectionLabel("아이디를 입력해주세요.")
            Spacer(modifier = Modifier.height(8.dp))
            AionTextField(
                value = loginId,
                onValueChange = {
                    loginId = it
                    onIdChange()
                },
                isError = idError != null
            )
            if (idError != null) {
                Spacer(modifier = Modifier.height(6.dp))
                ErrorText(idError)
            }

            Spacer(modifier = Modifier.height(28.dp))

            // ===== 임시 비밀번호 =====
            SectionLabel("임시 비밀번호를 입력해주세요.")
            Spacer(modifier = Modifier.height(8.dp))
            AionPasswordField(
                value = password,
                onValueChange = {
                    password = it
                    onPasswordChange()
                },
                isError = passwordError != null,
                errorMessage = passwordError,
                showValidCheck = PasswordPattern.matches(password)
            )

            // ===== 그 외 실패 (네트워크 등) =====
            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(16.dp))
                ErrorText(errorMessage)
            }
        }

        else -> OnboardingCompleteScreen(
            message = "등록이 완료되었습니다.",
            centeredLayout = true,
            onConfirmClick = onFinish
        )
    }
}

@Composable
private fun ErrorText(text: String) {
    Text(
        text = text,
        fontSize = 12.sp,
        color = Red,
        modifier = Modifier.fillMaxWidth()
    )
}

// ============================================
// Preview
// ============================================
@Preview(showBackground = true, device = "id:pixel_7", name = "새 계정 만들기")
@Composable
private fun ChildCreateScreenPreview() {
    AionTheme {
        ChildCreateScreen(
            isCreating = false,
            idError = null,
            passwordError = null,
            errorMessage = null,
            onIdChange = {},
            onPasswordChange = {},
            onCreate = { _, _, _, onDone -> onDone() },
            onExit = {},
            onFinish = {}
        )
    }
}
