package io.github.dhkysf.keenframe.core.guide

import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.sqrt

enum class LevelState {
    LEVEL,
    ALMOST,
    TILTED,
    FLAT,
    UNKNOWN
}

data class LevelResult(
    val state: LevelState,
    val hint: Hint? = null,
    val roll: Double? = null,
    val orientation: Int? = null,
    val deviation: Double? = null,
    val pitch: Double? = null
)

fun levelRaw(ax: Double, ay: Double, az: Double): LevelResult {
    val g = sqrt(ax * ax + ay * ay + az * az)
    if (g < LEVEL_MIN_GRAVITY) return LevelResult(state = LevelState.UNKNOWN)

    val pitch = Math.toDegrees(asin((az / g).coerceIn(-1.0, 1.0)))
    if (abs(pitch) > LEVEL_FLAT_PITCH_DEG) {
        return LevelResult(state = LevelState.FLAT, pitch = pitch)
    }

    var roll = Math.toDegrees(atan2(-ax, ay))
    if (roll <= -180.0) roll += 360.0
    if (roll == 0.0) roll = 0.0

    val rawOrientation = roundHalfAwayFromZero(roll / 90.0).toInt() * 90
    val orientation = if (rawOrientation == -180) 180 else rawOrientation

    var deviation = roll - orientation
    while (deviation > 180.0) deviation -= 360.0
    while (deviation < -180.0) deviation += 360.0

    return LevelResult(
        state = LevelState.UNKNOWN,
        roll = roll,
        orientation = orientation,
        deviation = deviation,
        pitch = pitch
    )
}

class LevelTracker {
    private var isLevel = false

    fun update(ax: Double, ay: Double, az: Double): LevelResult {
        val raw = levelRaw(ax, ay, az)
        val deviation = raw.deviation
        if (deviation == null) {
            isLevel = false
            return raw
        }

        val absDev = abs(deviation)
        isLevel = if (isLevel) absDev <= LEVEL_EXIT_DEG else absDev <= LEVEL_ENTER_DEG

        val state = when {
            isLevel -> LevelState.LEVEL
            absDev <= LEVEL_ALMOST_DEG -> LevelState.ALMOST
            else -> LevelState.TILTED
        }
        val hint = if (state == LevelState.LEVEL) {
            null
        } else if (deviation > 0.0) {
            Hint.ROTATE_CCW
        } else {
            Hint.ROTATE_CW
        }

        return raw.copy(state = state, hint = hint)
    }
}

fun lowPass(prev: DoubleArray?, cur: DoubleArray, alpha: Double = LOWPASS_ALPHA): DoubleArray {
    if (prev == null) return cur.copyOf()
    require(prev.size == cur.size) { "Low-pass vectors must have the same length" }
    return DoubleArray(cur.size) { i -> prev[i] + alpha * (cur[i] - prev[i]) }
}
