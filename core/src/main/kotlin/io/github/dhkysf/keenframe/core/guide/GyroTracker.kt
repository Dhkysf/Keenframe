package io.github.dhkysf.keenframe.core.guide

import kotlin.math.PI

class GyroTracker {
    var turnRightDeg: Double = 0.0
        private set
    var tiltDownDeg: Double = 0.0
        private set

    fun reset() {
        turnRightDeg = 0.0
        tiltDownDeg = 0.0
    }

    fun step(wx: Double, wy: Double, dtSec: Double, frontCamera: Boolean) {
        if (!dtSec.isFinite() || dtSec <= 0.0 || dtSec > GYRO_MAX_DT_SEC) return
        // Back: right-hand rule around +y/+x gives negative wy/wx for right/down.
        // Front: mirrored preview + opposite lens flips both signs.
        val sign = if (frontCamera) 1.0 else -1.0
        val radToDeg = 180.0 / PI
        turnRightDeg += sign * wy * dtSec * radToDeg
        tiltDownDeg += sign * wx * dtSec * radToDeg
    }
}
