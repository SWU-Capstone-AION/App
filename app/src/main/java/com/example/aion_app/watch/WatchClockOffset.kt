package com.example.aion_app.watch

/**
 * 워치 시계와 태블릿 시계의 차이를 추정한다.
 *
 * 끊김 판정(20초)과 화면 숫자는 "지금(태블릿 시계) - 잰 시각(워치 시계)"으로 계산하는데,
 * 워치가 폰과 떨어져 있으면 시간 동기화가 안 돼 워치 시계가 몇 초씩 뒤처진다.
 * 그러면 막 받은 값도 오래된 것으로 보여 "연결 끊김"/"--"가 깜빡였다.
 *
 * 방법: 최근 [windowMs] 동안 (받은 시각 - 잰 시각)의 최솟값 = 시계 차이 + 가장 짧은 전송 지연.
 * 실시간으로 온 값은 지연이 1초 안팎이라 최솟값이 시계 차이에 가깝다.
 * 연결이 끊겼다 몰려온 옛날 값은 차이가 커서 최솟값에 영향을 주지 않는다.
 * Android 의존성이 없어 단위 테스트로 검증한다.
 */
class WatchClockOffset(private val windowMs: Long = 5 * 60_000L) {
    private val samples = ArrayDeque<Pair<Long, Long>>()   // (받은 시각, 받은 시각 - 잰 시각)

    /** 값 하나를 반영하고, 그 값의 잰 시각을 태블릿 시계로 바꿔 돌려준다. 받은 시각보다 늦을 수는 없다 */
    fun toLocal(at: Long, receivedAt: Long): Long {
        samples.addLast(receivedAt to (receivedAt - at))
        while (samples.isNotEmpty() && receivedAt - samples.first().first > windowMs) samples.removeFirst()
        val offset = samples.minOf { it.second }
        return minOf(at + offset, receivedAt)
    }

    fun clear() = samples.clear()
}
