package com.example.aion_app.ui.screen.notification

// 알림 유형
enum class NotificationType(val label: String) {
    DANGER("위험"),
    CAUTION("주의"),
    STABLE("안정"),
    HELP("도움 요청")   // 아동앱 「도움이 필요해요」 버튼
}

// 알림 아이템
data class NotificationItem(
    val id: String,
    val type: NotificationType,         // 위험/주의/안정/도움 요청
    val message: String,                // 알림 내용
    val studentName: String,            // 관련 학생 이름 (필터용)
    val childId: String = "",           // 필터 매칭용 (동명이인 대비)
    val dateGroup: String,              // "5월 28일" (날짜만)
    val timeText: String,               // "2분 전"
    val isRead: Boolean = false         // 읽음 여부 (시안: 읽은 알림은 회색 배경)
)

// 필터 옵션
sealed class NotificationFilter {
    object All : NotificationFilter()                            // 전체
    data class Student(val childId: String) : NotificationFilter()  // 특정 학생
}