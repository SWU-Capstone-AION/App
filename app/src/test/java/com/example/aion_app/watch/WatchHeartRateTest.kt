package com.example.aion_app.watch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** 워치가 모아 뒀다가 한 번에 보낸 값도 "잰 시각" 기준으로 처리되는지 */
class WatchHeartRateTest {

    private val t0 = 1_000_000_000L

    @Before
    fun reset() = WatchHeartRate.resetBaseline()

    @Test
    fun `다른 아동으로 로그인하면 기준선을 새로 모은다`() {
        WatchHeartRate.onUserChanged("childA")
        val arrived = t0 + 200_500
        for (i in 0 until 200) WatchHeartRate.onReceived(70, at = t0 + i * 1_000L, receivedAt = arrived)
        assertTrue(WatchHeartRate.hrState.value.baseline.count > 0)

        // 같은 계정이면 그대로
        assertEquals(false, WatchHeartRate.onUserChanged("childA"))
        assertTrue(WatchHeartRate.hrState.value.baseline.count > 0)

        // 로그아웃 → 다른 아동 로그인: 초기화
        assertEquals(true, WatchHeartRate.onUserChanged(null))
        assertEquals(0, WatchHeartRate.hrState.value.baseline.count)
        assertEquals(false, WatchHeartRate.onUserChanged(null))
        assertEquals(true, WatchHeartRate.onUserChanged("childB"))
        assertEquals(0, WatchHeartRate.hrState.value.baseline.count)
    }

    @Test
    fun `한꺼번에 받은 200초치 값도 잰 시각대로 기준선에 들어간다`() {
        // 실기기 상황: 연결이 끊긴 동안 모인 값이 1초 안에 한 번에 도착
        val arrived = t0 + 200_500
        for (i in 0 until 200) WatchHeartRate.onReceived(70, at = t0 + i * 1_000L, receivedAt = arrived)

        val b = WatchHeartRate.hrState.value.baseline
        // 마지막 값(199초)보다 90초 넘게 앞선 0~109초 값 110개가 보류를 넘겨 기준선에 들어간다
        // (받은 시각으로 처리하면 모두 같은 순간이라 0개였다)
        assertEquals(110, b.count)
        assertEquals(109_000L, b.spanMs)
    }

    @Test
    fun `늦게 온 옛날 값으로는 지금 위험도를 내지 않는다`() {
        val arrived = t0 + 300_000
        for (i in 0 until 200) WatchHeartRate.onReceived(70, at = t0 + i * 1_000L, receivedAt = arrived)
        // 마지막 값이 101초 전에 잰 것이므로 연결 끊김(20초)으로 보고 판단 보류
        assertNull(WatchHeartRate.hrState.value.risk(arrived))
    }

    @Test
    fun `기준선이 잡힌 뒤 오래 높은 심박은 상동행동이 아니어도 기준선을 밀어 올리지 않는다`() {
        // 실기기 상황: 평소 70으로 기준선이 잡힌 뒤, 상동행동이 아닌 움직임으로 5분 동안 120
        for (i in 0 until 300) WatchHeartRate.onReceived(70, at = t0 + i * 1_000L, receivedAt = t0 + i * 1_000L)
        assertTrue(WatchHeartRate.hrState.value.baseline.ready)

        for (i in 300 until 600) WatchHeartRate.onReceived(120, at = t0 + i * 1_000L, receivedAt = t0 + i * 1_000L)

        val b = WatchHeartRate.hrState.value.baseline
        assertEquals(70.0, b.m, 1e-9)                 // 고치기 전에는 120 쪽으로 밀려 올라갔다
        assertEquals(S_FLOOR, b.s, 1e-9)
        // 그래서 지금 120은 여전히 "높음"으로 읽힌다
        assertEquals(1.0, WatchHeartRate.hrState.value.risk(t0 + 599_000)!!, 1e-9)
    }

    @Test
    fun `평소보다 조금 높은 값은 기준선에 들어간다 (평소 심박이 서서히 바뀌는 경우)`() {
        for (i in 0 until 300) WatchHeartRate.onReceived(70, at = t0 + i * 1_000L, receivedAt = t0 + i * 1_000L)
        // 72 = 위험도 (72 − 70) ÷ 6 = 0.33 < 0.7 → 들어간다
        for (i in 300 until 900) WatchHeartRate.onReceived(72, at = t0 + i * 1_000L, receivedAt = t0 + i * 1_000L)
        assertEquals(72.0, WatchHeartRate.hrState.value.baseline.m, 1e-9)
    }

    @Test
    fun `잰 시각에 상동행동 중이었으면 늦게 와도 기준선에서 뺀다`() {
        // 50초 무렵 비전 AI가 상동행동을 봤다
        WatchHeartRate.onVision(1.0, now = t0 + 50_000)
        val arrived = t0 + 200_500
        for (i in 0 until 200) WatchHeartRate.onReceived(70, at = t0 + i * 1_000L, receivedAt = arrived)

        // 50초 전 대기 값은 버리고, 52초부터 2분은 회복 구간 → 172초 이후 값은 아직 보류 중
        assertEquals(0, WatchHeartRate.hrState.value.baseline.count)
        assertTrue(WatchHeartRate.pending.value > 0)
    }
}
