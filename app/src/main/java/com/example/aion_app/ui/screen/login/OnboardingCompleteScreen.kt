package com.example.aion_app.ui.screen.login  // ← 본인 패키지명

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.aion_app.R
import com.example.aion_app.ui.component.AionPrimaryButton
import com.example.aion_app.ui.theme.TextPrimary

@Composable
fun OnboardingCompleteScreen(
    isSubmitting: Boolean = false,
    // 교사앱 「새 계정 만들기」 완료 화면에서는 "등록이 완료되었습니다." 로 바꿔 쓴다
    message: String = "아이와 함께 성장할 준비가\n완료되었습니다.",
    onConfirmClick: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(120.dp))

        // ===== 로고: 심볼(∞) + 워드마크(AION) 한 장 =====
        // 디자인팀 11/3 수정: 심볼+텍스트를 같이 쓸 때는 심볼이 그라데이션인 새 로고 사용
        Image(
            painter = painterResource(R.drawable.logo_symbol_text_blue),
            contentDescription = "AION 로고",
            contentScale = ContentScale.Fit,
            modifier = Modifier.width(72.dp)
        )

        Spacer(modifier = Modifier.height(100.dp))

        // fillMaxWidth 를 줘야 textAlign 이 화면 전체 기준으로 적용된다.
        // (없으면 Text 폭이 가장 긴 줄에 맞춰져, 줄 사이만 가운데 정렬된다)
        Text(
            message,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            textAlign = TextAlign.Center,
            lineHeight = 30.sp,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.weight(1f))

        // ===== 공용 AionPrimaryButton으로 통일 + 제출 중 로딩 표시 =====
        AionPrimaryButton(
            text = if (isSubmitting) "저장 중..." else "확인",
            onClick = onConfirmClick,
            enabled = !isSubmitting
        )

        Spacer(modifier = Modifier.height(40.dp))
    }
}

@Preview(showBackground = true, device = "id:pixel_7")
@Composable
fun OnboardingCompleteScreenPreview() {
    OnboardingCompleteScreen()
}