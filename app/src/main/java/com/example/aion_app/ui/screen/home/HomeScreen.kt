package com.example.aion_app.ui.screen.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.ui.draw.clip

import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Warning
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.window.Dialog

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.Brush

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material3.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.aion_app.R
import com.example.aion_app.data.messaging.AlertKind
import com.example.aion_app.ui.component.AionBottomNavBar
import com.example.aion_app.ui.home.ChildAvatar
import com.example.aion_app.ui.theme.GreyDarkActive
import com.example.aion_app.ui.theme.GreyLight
import com.example.aion_app.ui.theme.GrayText
import com.example.aion_app.ui.theme.Green
import com.example.aion_app.ui.theme.LightActive
import com.example.aion_app.ui.theme.LightHover
import com.example.aion_app.ui.theme.Normal
import com.example.aion_app.ui.theme.Red
import com.example.aion_app.ui.theme.TextPrimary
import com.example.aion_app.ui.theme.White
import com.example.aion_app.watch.HEART_RATE_DISPLAY_MS
import com.example.aion_app.watch.HeartRateWindow

@Composable
fun HomeScreen(
    classInfo: ClassInfo = ClassInfo(teacherName = "박서연", date = "2026.05.28(목)"),
    recentAlert: HomeAlert? = HomeAlert(
        message = "김지우 학생이 안정 상태에 도달했습니다.",
        timeText = "1분 전"
    ),
    students: List<Student> = defaultStudents(),
    classStats: ClassStats = ClassStats(
        activeCount = 2,
        totalCount = 3,
        cautionCount = 7,
        dangerCount = 2
    ),
    // 팝업으로 알릴 아동. null이 아니면 화면 위에 팝업이 뜬다.
    dangerAlert: Student? = null,
    // 위험 판정인지, 아이가 도움을 요청한 것인지에 따라 팝업 문구와 색이 달라진다
    alertKind: AlertKind = AlertKind.DANGER,
    onDangerAlertConfirm: () -> Unit = {},
    onNotificationClick: () -> Unit = {},
    onAlertClick: () -> Unit = {},
    onStudentClick: (Student) -> Unit = {},
    // 아동 등록 바텀시트에서 고른 항목
    onSearchByIdClick: () -> Unit = {},
    onCreateChildAccountClick: () -> Unit = {},
    onTabSelect: (String) -> Unit = {}

) {
    // 등록하기 바텀시트 표시 여부
    var showRegisterSheet by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            HomeTopBar(
                classInfo = classInfo,
                onNotificationClick = onNotificationClick
            )
        },
        bottomBar = { AionBottomNavBar(selected = "home", onSelect = onTabSelect) },
        containerColor = White
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // 최근 알림 배너 (알림이 없어도 자리는 유지한다)
            RecentAlertBanner(
                alert = recentAlert,
                onClick = onAlertClick
            )

            Spacer(modifier = Modifier.height(24.dp))

// 우리반 아이들 섹션 헤더
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = "우리반 아이들",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${students.size}명",
                    fontSize = 13.sp,
                    color = GrayText,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (students.isEmpty()) {
                // 아직 담당 아동을 연결하지 않은 상태
                EmptyChildrenCard(onRegisterClick = { showRegisterSheet = true })
            } else {
                // 학생 카드 목록
                students.forEach { student ->
                    StudentCard(
                        student = student,
                        onClick = { onStudentClick(student) }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }

                // 아동을 더 연결할 수 있는 진입점
                AddChildButton(onClick = { showRegisterSheet = true })
            }

            Spacer(modifier = Modifier.height(16.dp))

// 오늘의 학급 현황 섹션
            ClassStatsSection(stats = classStats)

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // ===== 아동 등록하기 바텀시트 =====
    if (showRegisterSheet) {
        ChildRegisterBottomSheet(
            onDismiss = { showRegisterSheet = false },
            onSearchByIdClick = {
                showRegisterSheet = false
                onSearchByIdClick()
            },
            onCreateAccountClick = {
                showRegisterSheet = false
                onCreateChildAccountClick()
            }
        )
    }

    // ===== 알림 팝업 (위험 / 도움 요청) =====
    // 화면 위에 덮어서 표시. 교사가 확인 버튼을 눌러야 닫힌다.
    if (dangerAlert != null) {
        AlertPopupDialog(
            student = dangerAlert,
            kind = alertKind,
            onConfirm = onDangerAlertConfirm
        )
    }
}

// ============================================
// 등록된 아동이 없을 때 보여주는 안내 카드
// ============================================
@Composable
private fun EmptyChildrenCard(onRegisterClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(White)
            .border(
                width = 1.dp,
                color = LightActive,
                shape = RoundedCornerShape(10.dp)
            )
            .padding(horizontal = 16.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "아직 등록된 아동이 없어요",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "실시간으로 아동의 상태를 파악하세요",
            fontSize = 12.sp,
            color = GrayText,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(20.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Normal)
                .clickable(onClick = onRegisterClick),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "+ 등록하기",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = White
            )
        }
    }
}

// ============================================
// 아동 추가 버튼 (목록이 있을 때 아래에 붙는다)
// ============================================
@Composable
private fun AddChildButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(White)
            .border(
                width = 1.dp,
                color = LightActive,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "+ 아동 추가",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = Normal
        )
    }
}

// ============================================
// 알림 팝업 (위험 / 도움 요청)
// ============================================
// 놓치면 안 되는 알림이라 바깥을 눌러도 닫히지 않게 한다.
// (뒤로가기도 막아 두어 확인 버튼으로만 닫히도록)
//
// 홈뿐 아니라 리포트·마이페이지 등 교사앱 어느 화면에서든 뜨도록
// AionNavHost 가 화면 바깥에서 이 팝업을 띄운다.
//
// 위험은 빨강(Red), 도움 요청은 메인 파랑(Normal)을 쓴다.
// 도움 요청은 위험 상황이 아니라 아이가 스스로 부른 것이라 톤을 낮춘다.
@Composable
fun AlertPopupDialog(
    student: Student,
    kind: AlertKind,
    onConfirm: () -> Unit,
    // 알림 한 건을 구분하는 값. 팝업이 떠 있는 동안 이 값이 바뀌면
    // '새 알림이 또 왔다'는 뜻이라 팝업을 흔들고 「새 알림」 표시를 띄운다.
    alertKey: Any? = null
) {
    // ===== 새 알림 애니메이션 =====
    // 팝업이 이미 떠 있는데 알림이 또 오면 내용만 바뀌어서 알아채기 어려웠다.
    // 그래서 좌우로 흔들고 살짝 커졌다 돌아오게 한다.
    val density = LocalDensity.current.density
    val shakeX = remember { Animatable(0f) }
    val bump = remember { Animatable(1f) }
    // 처음 뜰 때는 흔들지 않는다 (그건 원래 팝업이 뜨는 것)
    var isFirstAlert by remember { mutableStateOf(true) }
    // 팝업이 떠 있는 동안 추가로 온 알림 수
    var extraCount by remember { mutableIntStateOf(0) }

    LaunchedEffect(alertKey) {
        if (isFirstAlert) {
            isFirstAlert = false
            return@LaunchedEffect
        }
        extraCount++

        launch {
            bump.animateTo(1.06f, tween(durationMillis = 120))
            bump.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
        }
        shakeX.animateTo(
            targetValue = 0f,
            animationSpec = keyframes {
                durationMillis = 480
                -14f * density at 60
                14f * density at 120
                -10f * density at 180
                10f * density at 240
                -6f * density at 300
                6f * density at 360
                0f at 480
            }
        )
    }

    val accentColor = when (kind) {
        AlertKind.DANGER -> Red
        AlertKind.HELP -> Normal
    }
    val title = when (kind) {
        AlertKind.DANGER -> "위험"
        AlertKind.HELP -> "도움 요청"
    }
    val message = when (kind) {
        AlertKind.DANGER -> "즉시 아이의 상태를 확인하세요."
        AlertKind.HELP -> "아이가 도움을 요청했어요."
    }

    Dialog(onDismissRequest = { /* 확인 버튼으로만 닫는다 */ }) {
        Column(
            modifier = Modifier
                .graphicsLayer {
                    translationX = shakeX.value
                    scaleX = bump.value
                    scaleY = bump.value
                }
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(White),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 팝업이 떠 있는 동안 알림이 또 왔을 때만 보이는 표시
            if (extraCount > 0) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "새 알림 +$extraCount",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = White,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(accentColor)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
                Spacer(modifier = Modifier.height(14.dp))
            } else {
                Spacer(modifier = Modifier.height(28.dp))
            }

            when (kind) {
                AlertKind.DANGER -> Icon(
                    imageVector = Icons.Filled.Warning,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(36.dp)
                )
                // 아동용 「도움이 필요해요」 버튼과 같은 아이콘을 써서 연결을 드러낸다
                AlertKind.HELP -> Image(
                    painter = painterResource(R.drawable.hand_icon),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(36.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = title,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 이름 + 성별·나이
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = student.name,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${student.gender} · ${student.age}세",
                    fontSize = 12.sp,
                    color = GrayText,
                    modifier = Modifier.padding(bottom = 1.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = message,
                fontSize = 14.sp,
                color = TextPrimary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            // 확인 버튼 — 카드 아래쪽에 꽉 차게
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .background(accentColor)
                    .clickable(onClick = onConfirm),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "확인",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = White
                )
            }
        }
    }
}

@Composable
private fun HomeTopBar(
    classInfo: ClassInfo,
    onNotificationClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(White)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 로고
        Image(
            painter = painterResource(id = R.drawable.logo_symbol_gradient),
            contentDescription = "AION 로고",
            contentScale = ContentScale.Fit,
            modifier = Modifier.width(64.dp)
        )

        Spacer(modifier = Modifier.width(16.dp))

        // 교사 이름 + 날짜
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = if (classInfo.teacherName.isBlank()) "AION"
                else "${classInfo.teacherName} 선생님",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Text(
                text = classInfo.date,
                fontSize = 12.sp,
                color = GrayText
            )
        }

        // 알림 아이콘 (박스 안에)
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(GreyLight)
                .clickable(onClick = onNotificationClick),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(R.drawable.alarm_icon_blue),
                contentDescription = "알림",
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun RecentAlertBanner(
    alert: HomeAlert?,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(12.dp))
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(White, LightHover)
                )
            )
            // 알림이 없으면 눌러도 갈 곳이 없다
            .then(
                if (alert != null) Modifier.clickable(onClick = onClick) else Modifier
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 왼쪽 파란 세로 바
        Box(
            modifier = Modifier
                .width(4.dp)
                .fillMaxHeight()
                .background(Normal)
        )

        Spacer(modifier = Modifier.width(12.dp))

        // 종 아이콘 (디자인팀 지정: 메인컬러 #6495ED 스트로크 버전)
        Image(
            painter = painterResource(R.drawable.alarm_icon_blue),
            contentDescription = null,
            modifier = Modifier.size(20.dp)
        )

        Spacer(modifier = Modifier.width(12.dp))

        // 텍스트 영역
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 12.dp)
        ) {
            if (alert != null) {
                // 확인 안 한 알림: "NEW · N분 전" / 확인한 알림: "N분 전"
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (alert.isUnread) {
                        Text(
                            text = "NEW",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Normal
                        )
                        Text(
                            text = " · ",
                            fontSize = 12.sp,
                            color = Normal
                        )
                    }
                    Text(
                        text = alert.timeText,
                        fontSize = 12.sp,
                        color = Normal
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
            }
            Text(
                text = alert?.message ?: "알림 없음",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (alert != null) TextPrimary else GrayText
            )
        }

        // 오른쪽 화살표 (알림이 있을 때만)
        if (alert != null) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = Normal,
                modifier = Modifier
                    .padding(end = 12.dp)
                    .size(24.dp)
            )
        }
    }
}

@Composable
private fun StudentCard(
    student: Student,
    onClick: () -> Unit
) {
    val isActive = student.status == StudentStatus.ACTIVE
    val cardAlpha = if (isActive) 1f else 0.6f  // 비활동은 흐릿하게

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(White)
            .border(
                width = 1.dp,
                color = LightActive,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(StudentCardPadding)
            .alpha(cardAlpha)
    ) {
        Column {
            // 상단: 프로필 + 이름/성별/나이 + 상태 뱃지
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 프로필 사진 (초록 점 인디케이터 포함)
                // 아이마다 다른 사진을 보여주기 위해 이름을 함께 넘긴다
                ProfileWithIndicator(
                    isActive = isActive,
                    childName = student.name
                )

                Spacer(modifier = Modifier.width(12.dp))

                // 이름 + 성별·나이 (세로 가운데 정렬)
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = student.name,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${student.gender} · ${student.age}세",
                        fontSize = 12.sp,
                        color = GrayText
                    )
                }

                // 활동 상태 뱃지
                StatusBadge(isActive = isActive)
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 스트레스 지수 진행 바 + 숫자
            StressBar(
                score = student.stressScore,
                level = student.stressLevel,
                isActive = isActive
            )

            // 심박수 (활동중일 때만). 값이 없거나 20초 넘게 끊기면 "-- bpm"으로 보여서 끊김을 알 수 있다
            if (isActive) {
                Spacer(modifier = Modifier.height(12.dp))
                // 선만 카드 안쪽 여백을 무시하고 좌우 끝(테두리)까지 닿게 늘린다
                HorizontalDivider(
                    color = LightActive,
                    thickness = 1.dp,
                    modifier = Modifier.ignoreHorizontalPadding(StudentCardPadding)
                )
                Spacer(modifier = Modifier.height(12.dp))

                // 숫자는 5초마다 최근 5초 평균으로 바뀐다 (HeartRateDisplay.kt)
                HeartRateRow(bpm = student.heartRate)
            }
        }
    }
}

// 아이 카드 안쪽 여백
private val StudentCardPadding = 16.dp

// 부모의 좌우 여백(padding)만큼 양옆으로 늘려서 그린다.
// 카드 안의 구분선을 카드 테두리까지 닿게 할 때 쓴다.
private fun Modifier.ignoreHorizontalPadding(padding: Dp): Modifier =
    this.layout { measurable, constraints ->
        val extra = (padding * 2).roundToPx()
        val width = constraints.maxWidth + extra
        val placeable = measurable.measure(
            constraints.copy(minWidth = width, maxWidth = width)
        )
        layout(constraints.maxWidth, placeable.height) {
            placeable.place(x = -extra / 2, y = 0)
        }
    }

// 아이들 리스트 활동 상태 점 크기.
// 리포트 화면(ReportDetailScreen)의 상태 점과 같은 값을 쓴다.
private val IndicatorOuterSize = 8.dp
private val IndicatorInnerSize = 4.dp

// 프로필 네모 크기와 모서리 반경
private val ProfileBoxSize = 48.dp
private val ProfileCornerRadius = 8.dp

// 점의 중심을 둥근 모서리의 '곡선 위'(45° 지점)에 올리기 위한 보정값.
// 곡선의 45° 지점은 모서리 원 중심에서 r/√2 만큼 떨어져 있으므로,
// BottomEnd(= 네모 안쪽 끝)에 붙인 상태에서 아래만큼 더 밀어주면 된다.
//   보정 = 점지름/2 - r * (1 - 1/√2)
// 8dp 점 / 8dp 반경 기준으로 약 1.66dp.
private val IndicatorCornerOffset =
    IndicatorOuterSize / 2 - ProfileCornerRadius * 0.2929f

@Composable
private fun ProfileWithIndicator(
    isActive: Boolean,
    childName: String? = null
) {
    Box(
        modifier = Modifier.size(ProfileBoxSize)
    ) {
        // 프로필 자리
        ChildAvatar(
            size = ProfileBoxSize,
            cornerRadius = ProfileCornerRadius,
            childName = childName
        )

        // 우하단 활동 인디케이터 (활동/비활동 모두 표시, 색만 다름)
        val indicatorColor = if (isActive) Green else GrayText

        // 상단 알림 배너의 알림 아이콘(20dp)보다 확실히 작게.
        // 리포트 StudentHeaderCard 의 상태 점도 같은 값(8/4)으로 맞춰뒀다.
        //
        // 원의 '중심'이 프로필 네모의 둥근 모서리 곡선 위에 오도록 배치한다.
        // (Box 는 기본적으로 자식을 자르지 않으므로 튀어나온 부분도 그대로 그려진다)
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = IndicatorCornerOffset, y = IndicatorCornerOffset)
                .size(IndicatorOuterSize),
            contentAlignment = Alignment.Center
        ) {
            // 뒷 원 (큰, 반투명)
            Box(
                modifier = Modifier
                    .size(IndicatorOuterSize)
                    .clip(CircleShape)
                    .background(indicatorColor.copy(alpha = 0.5f))
            )
            // 앞 원 (작은, 진한)
            Box(
                modifier = Modifier
                    .size(IndicatorInnerSize)
                    .clip(CircleShape)
                    .background(indicatorColor)
            )
        }
    }
}

// 활동중 / 비활동 배지.
// 배경·점·글자가 모두 포함된 디자인팀 에셋을 통째로 쓴다.
// 높이만 지정하면 가로는 원본 비율대로 따라온다.
private val StatusBadgeHeight = 24.dp

@Composable
private fun StatusBadge(isActive: Boolean) {
    Image(
        painter = painterResource(
            if (isActive) R.drawable.activity_chip else R.drawable.nonactivity_chip
        ),
        contentDescription = if (isActive) "활동중" else "비활동",
        modifier = Modifier.height(StatusBadgeHeight)
    )
}

@Composable
private fun StressBar(
    score: Int,
    level: StressLevel,
    isActive: Boolean
) {
    val barColor = when {
        !isActive -> Color(0xFFBDBDBD)
        level == StressLevel.STABLE -> Color(0xFF4CAF50)
        level == StressLevel.CAUTION -> Color(0xFFFF9800)
        level == StressLevel.DANGER -> Color(0xFFE53935)
        else -> Color(0xFFBDBDBD)
    }
    val textColor = if (isActive) barColor else GrayText

    Row(
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 진행 바
        Box(
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color(0xFFE0E0E0))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction = (score / 100f).coerceIn(0f, 1f))
                    .clip(RoundedCornerShape(3.dp))
                    .background(barColor)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        // 숫자와 라벨
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = score.toString(),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = textColor
            )
            Text(
                text = level.label,
                fontSize = 11.sp,
                color = textColor
            )
        }
    }
}

@Composable
private fun ClassStatsSection(
    stats: ClassStats
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        // 섹션 헤더
        Text(
            text = "오늘의 학급 현황",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )

        Spacer(modifier = Modifier.height(12.dp))

        // 3개 통계 카드
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatsCard(
                label = "활동",
                value = "${stats.activeCount}",
                suffix = "/${stats.totalCount}",
                modifier = Modifier.weight(1f)
            )
            StatsCard(
                label = "주의 감지",
                value = "${stats.cautionCount}",
                suffix = "건",
                modifier = Modifier.weight(1f)
            )
            StatsCard(
                label = "위험 감지",
                value = "${stats.dangerCount}",
                suffix = "건",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StatsCard(
    label: String,
    value: String,
    suffix: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(White, LightHover)
                )
            )
            .border(
                width = 1.dp,
                color = LightActive,
                shape = RoundedCornerShape(10.dp)
            )
            // 아래 치수는 리포트(일간~월간)의 SummaryCard 와 동일하게 맞춘 값이다.
            // 세로 여백·라벨·간격·숫자 크기가 모두 같아야 두 카드 높이가 일치한다.
            .padding(vertical = 16.dp, horizontal = 14.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = GreyDarkActive
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = value,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Text(
                text = " $suffix",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = TextPrimary,
                modifier = Modifier.padding(vertical = 3.dp, horizontal = 8.dp)
            )
        }
    }
}

/** "2026.11.26(목)" 형태로 오늘 날짜를 만든다 */
fun todayText(): String {
    val format = java.text.SimpleDateFormat("yyyy.MM.dd(E)", java.util.Locale.KOREA)
    return format.format(java.util.Date())
}

// 테스트용 더미 데이터
private fun defaultStudents(): List<Student> = listOf(
    Student(
        id = "1",
        name = "김지우",
        gender = "남",
        age = 9,
        status = StudentStatus.ACTIVE,
        stressScore = 68,
        stressLevel = StressLevel.CAUTION,
        heartRate = 110
    ),
    Student(
        id = "2",
        name = "이주미",
        gender = "여",
        age = 9,
        status = StudentStatus.ACTIVE,
        stressScore = 21,
        stressLevel = StressLevel.STABLE,
        heartRate = 78
    ),
    Student(
        id = "3",
        name = "주우시",
        gender = "남",
        age = 9,
        status = StudentStatus.INACTIVE,
        stressScore = 0,
        stressLevel = StressLevel.NO_DATA,
        heartRate = null
    )
)

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun HomeScreenPreview() {
    MaterialTheme {
        HomeScreen()
    }
}

// 심박이 1초마다 들어오고, 카드의 숫자는 5초마다 최근 5초 평균으로 바뀌는 모습.
// 미리보기에서 ▶(Start Interactive Mode)를 누르면 움직인다.
@Preview(showBackground = true, showSystemUi = true, name = "심박 5초 갱신 (실시간)")
@Composable
fun HomeScreenLiveHeartRatePreview() {
    val base = remember { defaultStudents() }
    val windows = remember { base.associate { it.id to HeartRateWindow() } }
    var shown by remember { mutableStateOf(base.associate { it.id to it.heartRate }) }

    // 활동 중인 아이마다 1초에 한 번 심박이 들어온다
    androidx.compose.runtime.LaunchedEffect(Unit) {
        val current = base.associate { it.id to (it.heartRate ?: 80) }.toMutableMap()
        while (true) {
            val now = System.currentTimeMillis()
            base.filter { it.status == StudentStatus.ACTIVE }.forEach { s ->
                current[s.id] = (current.getValue(s.id) + kotlin.random.Random.nextInt(-3, 4)).coerceIn(60, 130)
                windows.getValue(s.id).add(current.getValue(s.id), now)
            }
            kotlinx.coroutines.delay(1_000)
        }
    }
    // 화면 숫자는 5초에 한 번만 바뀐다
    androidx.compose.runtime.LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(HEART_RATE_DISPLAY_MS)
            val now = System.currentTimeMillis()
            shown = base.associate { s ->
                s.id to if (s.status == StudentStatus.ACTIVE) windows.getValue(s.id).tick(now) else null
            }
        }
    }

    MaterialTheme {
        HomeScreen(students = base.map { it.copy(heartRate = shown[it.id]) })
    }
}

// 교사가 이미 확인한 알림 (NEW 없이 'N분 전'만)
@Preview(showBackground = true, showSystemUi = true, name = "알림 확인함")
@Composable
fun HomeScreenReadAlertPreview() {
    MaterialTheme {
        HomeScreen(
            recentAlert = HomeAlert(
                message = "김지우 학생이 안정 상태에 도달했습니다.",
                timeText = "1분 전",
                isUnread = false
            )
        )
    }
}

// 등록된 아동이 없는 상태
@Preview(showBackground = true, showSystemUi = true, name = "아동 없음")
@Composable
fun HomeScreenEmptyPreview() {
    MaterialTheme {
        HomeScreen(
            recentAlert = null,
            students = emptyList(),
            classStats = ClassStats(0, 0, 0, 0)
        )
    }
}

// 위험 알림 팝업이 뜬 상태
@Preview(showBackground = true, showSystemUi = true, name = "위험 알림")
@Composable
fun HomeScreenDangerAlertPreview() {
    MaterialTheme {
        HomeScreen(
            dangerAlert = defaultStudents().first(),
            alertKind = AlertKind.DANGER
        )
    }
}

// 도움 요청 팝업이 뜬 상태
@Preview(showBackground = true, showSystemUi = true, name = "도움 요청")
@Composable
fun HomeScreenHelpAlertPreview() {
    MaterialTheme {
        HomeScreen(
            dangerAlert = defaultStudents().first(),
            alertKind = AlertKind.HELP
        )
    }
}