package com.example.aion_app.watch

import kotlin.math.max
import kotlin.math.roundToInt

/*
 * 개인 기준선이 어디까지 왔는지 한눈에 보여주기 위한 계산 (판정 패널·워치 화면 공용).
 *
 * 단계
 *   ① 워치 대기   — 아직 심박이 한 번도 안 옴
 *   ② 평소 심박 모으는 중 — 조용한 값을 90초 보류한 뒤 기준선에 넣는다. 60개 이상 + 2분 이상 걸쳐야 끝
 *      · 잠시 멈춤: 상동행동이 감지되면 보류 값을 버리고, 행동이 끝난 뒤 2분(회복)은 넣지 않는다
 *   ③ 위험도 판단 중 — 평소 심박(M ± S) 대비로 위험도를 낸다. 최근 10분으로 계속 갱신
 *   (연결 끊김) — 20초 넘게 새 값이 없음
 *
 * 남은 시간 = 회복 남은 시간 + 다음 값이 보류를 마칠 때까지 + 남은 모으기(개수·2분 중 긴 쪽).
 * "지금부터 계속 조용하면" 기준의 대략값이라, 행동이 감지되면 다시 늘어난다.
 * Android 의존성이 없어 단위 테스트로 검증한다.
 */

enum class BaselinePhase { WAITING_WATCH, COLLECTING, READY, DISCONNECTED }

data class BaselineProgress(
    val phase: BaselinePhase,
    /** 0~1. 준비되면 1 */
    val progress: Float,
    /** 판단 시작까지 남은 대략 시간(초). 모으는 중일 때만 */
    val remainSec: Int?,
    val count: Int,
    /** 90초 보류 중인 값 개수 */
    val pending: Int,
    val m: Double?,
    val s: Double?,
    /** 상동행동 감지로 기준선 모으기가 잠시 멈춘 상태 */
    val paused: Boolean = false,
    /** 멈춤이 풀릴 때까지 남은 시간(초). 멈춤이 아니면 0 */
    val pausedSec: Int = 0,
)

/** 처음부터 조용히 있을 때 판단 시작까지 걸리는 시간: 보류 90초 + 2분 */
private val TOTAL_SEC = (QUIET_HOLD_MS + MIN_SPAN_MS) / 1000.0

fun baselineProgress(state: HrState, pending: Int, now: Long, gate: GateStatus = GateStatus()): BaselineProgress {
    val b = state.baseline
    val latestAt = state.latestAt
    val ready = b.ready
    val phase = when {
        latestAt == null -> BaselinePhase.WAITING_WATCH
        now - latestAt > HR_STALE_MS -> BaselinePhase.DISCONNECTED
        ready -> BaselinePhase.READY
        else -> BaselinePhase.COLLECTING
    }
    if (ready) {
        return BaselineProgress(phase, 1f, null, b.count, pending, b.m, b.s)
    }
    val cooldownSec = gate.cooldownLeftMs / 1000.0
    val paused = gate.cooldownLeftMs > 0
    // 다음 값이 기준선에 들어가기까지: 회복 중이거나 대기 값이 없으면 보류 90초를 처음부터
    val holdSec = if (paused || gate.holdLeftMs == null) QUIET_HOLD_MS / 1000.0 else gate.holdLeftMs / 1000.0
    // 남은 모으기: 개수(초당 약 1개)와 2분 걸침 중 긴 쪽
    val collectSec = max(
        (MIN_SAMPLES - b.count).coerceAtLeast(0).toDouble(),
        ((MIN_SPAN_MS - b.spanMs).coerceAtLeast(0)) / 1000.0,
    )
    val remain = cooldownSec + holdSec + collectSec
    val progress = (1.0 - remain / TOTAL_SEC).coerceIn(0.0, 0.99)
    return BaselineProgress(
        phase, progress.toFloat(),
        remainSec = if (latestAt == null) null else max(1, remain.roundToInt()),
        count = b.count, pending = pending,
        m = if (b.count > 0) b.m else null, s = if (b.count > 0) b.s else null,
        paused = paused, pausedSec = cooldownSec.roundToInt(),
    )
}

/** "1분 20초" / "40초" */
fun formatRemain(sec: Int): String = if (sec >= 60) "${sec / 60}분 ${sec % 60}초" else "${sec}초"
