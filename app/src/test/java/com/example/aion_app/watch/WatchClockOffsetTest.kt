package com.example.aion_app.watch

import org.junit.Assert.assertEquals
import org.junit.Test

class WatchClockOffsetTest {

    @Test
    fun `워치 시계가 10초 늦어도 실시간 값은 지금 시각으로 바뀐다`() {
        val c = WatchClockOffset()
        val now = 1_000_000L
        // 워치 시계 = 태블릿 - 10초, 전송 지연 500ms
        assertEquals(now, c.toLocal(at = now - 10_500, receivedAt = now))
        assertEquals(now + 1_000 - 0, c.toLocal(at = now + 1_000 - 10_500, receivedAt = now + 1_000))
    }

    @Test
    fun `몰려온 옛날 값은 옛날 시각 그대로 남는다`() {
        val c = WatchClockOffset()
        val now = 1_000_000L
        c.toLocal(at = now - 10_500, receivedAt = now)            // 실시간 값으로 차이(10.5초) 학습
        // 3분 전에 잰 값이 이제야 도착
        val local = c.toLocal(at = now - 180_000 - 10_500, receivedAt = now + 100)
        assertEquals(now - 180_000, local)
    }

    @Test
    fun `워치 시계가 앞서도 받은 시각을 넘지 않는다`() {
        val c = WatchClockOffset()
        val now = 1_000_000L
        assertEquals(now, c.toLocal(at = now + 30_000, receivedAt = now))
    }
}
