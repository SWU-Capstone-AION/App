package com.example.aion_app.watch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BaselineStageTest {
    private val now = 1_000_000L

    @Test
    fun `심박이 없으면 워치 대기`() {
        val p = baselineProgress(HrState(Baseline(0.0, 3.0, 0), null, null), 0, now)
        assertEquals(BaselinePhase.WAITING_WATCH, p.phase)
        assertNull(p.remainSec)
    }

    @Test
    fun `처음 45초 보류 중이면 약 2분 45초 남음`() {
        val p = baselineProgress(
            HrState(Baseline(0.0, 3.0, 0), 80, now - 1_000), 45, now,
            GateStatus(holdLeftMs = 45_000),
        )
        assertEquals(BaselinePhase.COLLECTING, p.phase)
        assertEquals(165, p.remainSec)
        assertFalse(p.paused)
    }

    @Test
    fun `30개 1분이 들어가고 값이 계속 흐르면 1분 남음`() {
        val p = baselineProgress(
            HrState(Baseline(76.0, 4.0, 30, 60_000), 80, now - 1_000), 90, now,
            GateStatus(holdLeftMs = 0),
        )
        assertEquals(60, p.remainSec)
        assertTrue(p.progress in 0.7f..0.72f)
    }

    @Test
    fun `행동이 감지되면 잠시 멈춤이고 회복 시간만큼 남은 시간이 늘어난다`() {
        val p = baselineProgress(
            HrState(Baseline(73.0, 3.0, 34, 33_000), 90, now - 1_000), 0, now,
            GateStatus(cooldownLeftMs = 80_000, holdLeftMs = null),
        )
        assertTrue(p.paused)
        assertEquals(80, p.pausedSec)
        // 회복 80 + 보류 90 + 남은 걸침 87 = 257초
        assertEquals(257, p.remainSec)
    }

    @Test
    fun `준비되면 판단 중이고 진행 1`() {
        val p = baselineProgress(HrState(Baseline(76.0, 4.4, 177, 600_000), 86, now - 1_000), 90, now)
        assertEquals(BaselinePhase.READY, p.phase)
        assertEquals(1f, p.progress)
        assertEquals(76.0, p.m!!, 0.0)
    }

    @Test
    fun `20초 넘게 값이 없으면 연결 끊김`() {
        val p = baselineProgress(HrState(Baseline(76.0, 4.4, 177, 600_000), 86, now - 25_000), 0, now)
        assertEquals(BaselinePhase.DISCONNECTED, p.phase)
    }
}
