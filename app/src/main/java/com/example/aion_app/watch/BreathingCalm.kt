package com.example.aion_app.watch

/*
 * 심호흡 가이드를 심박으로 끝내기.
 *
 * 끝내는 기준은 호흡을 시작하는 순간 정한다.
 *   ① 기준선 모드: 개인 기준선이 준비돼 있고 심박이 올라가 있으면(위험도 0.3 이상)
 *      위험도가 평소 범위(0.3 미만)로 10초 이어질 때 끝낸다.
 *   ② 시작 심박 모드: 기준선이 아직 없지만 워치 심박이 들어오고 있으면
 *      호흡을 시작할 때의 심박(5초 평균)보다 [CALM_DROP_BPM] 이상 내려간 상태가 10초 이어질 때 끝낸다.
 *      그 사이 기준선이 준비돼 위험도가 평소 범위면 그것도 진정으로 본다.
 *      (상동행동이 감지되면 기준선 모으기가 멈추므로, 호흡이 필요한 처음 몇 분은 기준선이 없을 때가 많다.
 *       예전에는 이때 무조건 4회로 끝나서 심박이 호흡에 전혀 반영되지 않았다)
 *   ③ 기준선이 준비돼 있고 처음부터 평소 범위이거나, 워치 심박이 없으면 기존처럼 정해진 횟수만 한다.
 * Android 의존성이 없어 단위 테스트로 검증한다.
 */

/** 위험도가 이 값보다 낮으면 평소 범위로 본다. 위험도 구간: 초록(평소) < 0.3 ≤ 노랑(상승) < 0.7 ≤ 빨강(높음) */
const val CALM_RISK = 0.3

/** 평소 범위가 이 시간 이상 이어져야 진정으로 본다. 위험도에 쓰는 심박이 5초 평균이라 두 번 연속을 요구한다 */
const val CALM_HOLD_MS = 10_000L

/**
 * 기준선이 없을 때: 시작 심박보다 이만큼(bpm) 내려가면 진정으로 본다.
 * 기준선 S 하한(3 bpm)의 약 2.5배. 5초 평균의 자연스러운 흔들림(±3~4)보다 확실히 크게 잡는다.
 */
const val CALM_DROP_BPM = 8

enum class BreathingMode {
    /** ① 개인 기준선 대비 위험도로 끝낸다 */
    BASELINE,
    /** ② 시작할 때 심박보다 내려가면 끝낸다 (기준선 준비 전) */
    START_BPM,
    /** ③ 정해진 횟수 */
    COUNT,
}

class BreathingCalmTracker(
    startState: HrState?,
    startAt: Long,
    private val holdMs: Long = CALM_HOLD_MS,
    private val dropBpm: Int = CALM_DROP_BPM,
) {
    /** 시작할 때 위험도 (기준선 준비 전·워치 끊김이면 null) */
    val startRisk: Double? = startState?.risk(startAt)

    /** 시작할 때 5초 평균 심박 (워치 끊김이면 null) */
    val startBpm: Int? = startState?.takeIf { fresh(it, startAt) }?.latestBpm

    val mode: BreathingMode = when {
        startRisk != null -> if (startRisk >= CALM_RISK) BreathingMode.BASELINE else BreathingMode.COUNT
        startBpm != null -> BreathingMode.START_BPM
        else -> BreathingMode.COUNT
    }

    /** 심박으로 끝낼지 (①·②) */
    val usesHeartRate: Boolean = mode != BreathingMode.COUNT

    private var calmSince: Long? = null

    /**
     * 지금 심박 상태를 넣는다. 진정 상태가 [holdMs] 이상 이어졌으면 true.
     * 심박을 쓸 수 없거나(끊김) 다시 올라가면 처음부터 다시 잰다.
     */
    fun update(state: HrState?, now: Long): Boolean {
        if (!isCalm(state, now)) {
            calmSince = null
            return false
        }
        val since = calmSince ?: now.also { calmSince = it }
        return now - since >= holdMs
    }

    private fun isCalm(state: HrState?, now: Long): Boolean {
        if (state == null || !fresh(state, now)) return false
        val risk = state.risk(now)
        return when (mode) {
            BreathingMode.BASELINE -> risk != null && risk < CALM_RISK
            BreathingMode.START_BPM -> {
                val bpm = state.latestBpm ?: return false
                val start = startBpm ?: return false
                bpm <= start - dropBpm || (risk != null && risk < CALM_RISK)
            }
            BreathingMode.COUNT -> false
        }
    }

    /** 지금 심박을 쓸 수 있는지. 호흡 중 워치가 끊기면 정해진 횟수 규칙으로 돌아가는 데 쓴다 */
    fun heartRateAvailable(state: HrState?, now: Long): Boolean = when (mode) {
        BreathingMode.BASELINE -> state?.risk(now) != null
        else -> state != null && fresh(state, now)
    }

    private fun fresh(state: HrState, now: Long): Boolean {
        val at = state.latestAt ?: return false
        return state.latestBpm != null && now - at <= HR_STALE_MS
    }
}
