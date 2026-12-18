package com.example.aion_app.ui.screen.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.aion_app.ui.theme.AionTheme
import com.example.aion_app.ui.theme.GreyDarkHover
import com.example.aion_app.ui.theme.GreyLightHover
import com.example.aion_app.ui.theme.LightActive
import com.example.aion_app.ui.theme.LightHover
import com.example.aion_app.ui.theme.Normal
import com.example.aion_app.ui.theme.TextPrimary
import com.example.aion_app.ui.theme.White
import kotlinx.coroutines.launch

// ============================================
// 아동 등록하기 바텀시트
// ============================================
// 홈에서 [+ 등록하기]를 누르면 화면 아래에서 올라온다.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChildRegisterBottomSheet(
    onDismiss: () -> Unit,
    onSearchByIdClick: () -> Unit,
    onCreateAccountClick: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState()
    val scope = rememberCoroutineScope()

    // 시트를 먼저 내리고(애니메이션 끝까지) 다음 화면으로 넘어간다.
    // 시트를 내리지 않은 채 바로 화면을 바꾸면, 사라지는 시트 창이 터치·키보드 입력을 붙잡고 있어서
    // 다음 화면에서 입력칸을 눌러도 키보드가 안 뜨고 '응답하지 않음'이 날 수 있다.
    fun closeThen(action: () -> Unit) {
        scope.launch { sheetState.hide() }.invokeOnCompletion {
            if (!sheetState.isVisible) action()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = White,
        // 기본값(1dp)이면 테마 파랑이 살짝 섞여 시트가 연파랑으로 보인다 → 0 으로 순수 흰색
        tonalElevation = 0.dp,
        // 시트 뒤 화면을 덮는 색 (피그마: #585B60, 15%)
        scrimColor = Color(0x26585B60),
        // 상단 회색 손잡이 바 가로 60dp
        dragHandle = { BottomSheetDefaults.DragHandle(width = 60.dp) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            Text(
                text = "아동 등록하기",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )

            Spacer(modifier = Modifier.height(16.dp))

            RegisterOptionItem(
                icon = Icons.Default.Search,
                title = "아이디로 찾기",
                description = "아동이 쓰고 있는 아이디를 검색해서 연결해요.",
                onClick = { closeThen(onSearchByIdClick) }
            )

            Spacer(modifier = Modifier.height(12.dp))

            RegisterOptionItem(
                icon = Icons.Default.PersonAdd,
                title = "새 계정 만들기",
                description = "선생님이 대신 가입해줄 수 있어요.",
                onClick = { closeThen(onCreateAccountClick) }
            )
        }
    }
}

// 피그마 'GUI 최종' 컴포넌트 색
//   기본   : 카드 흰색 + 테두리 Light :active / 아이콘 칸 회색(GreyLightHover) + 테두리 Light :hover
//   누를 때: 카드 Light :hover + 테두리 Normal / 아이콘 칸 흰색
@Composable
private fun RegisterOptionItem(
    icon: ImageVector,
    title: String,
    description: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val cardShape = RoundedCornerShape(10.dp)
    val cardColor = if (isPressed) LightHover else White
    val cardBorder = if (isPressed) Normal else LightActive
    val iconBoxColor = if (isPressed) White else GreyLightHover

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(cardColor)
            .border(1.dp, cardBorder, cardShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,   // 누를 때 색은 위 cardColor 로 표시한다
                onClick = onClick
            )
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 아이콘 칸 (둥근 네모)
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconBoxColor)
                .border(1.dp, LightHover, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Normal,
                modifier = Modifier.size(24.dp)
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = description,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = GreyDarkHover
            )
        }
    }
}

@Preview(showBackground = true, device = "id:pixel_7")
@Composable
private fun ChildRegisterBottomSheetPreview() {
    AionTheme {
        ChildRegisterBottomSheet(
            onDismiss = {},
            onSearchByIdClick = {},
            onCreateAccountClick = {}
        )
    }
}