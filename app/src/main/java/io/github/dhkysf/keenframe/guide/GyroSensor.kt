package io.github.dhkysf.keenframe.guide

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import io.github.dhkysf.keenframe.core.guide.GyroTracker

data class GyroAngles(
    val turnRightDeg: Double = 0.0,
    val tiltDownDeg: Double = 0.0
)

class GyroSensor(context: Context) : SensorEventListener {

    private val sensorManager = context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val gyroSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
    private val tracker = GyroTracker()
    private var lastTimestampNs = 0L
    private var frontCamera = false
    private var registered = false

    @Volatile
    var snapshot: GyroAngles = GyroAngles()
        private set

    @Synchronized
    fun start(frontCamera: Boolean) {
        if (gyroSensor == null) return
        this.frontCamera = frontCamera
        if (!registered) {
            lastTimestampNs = 0L
            sensorManager.registerListener(this, gyroSensor, SensorManager.SENSOR_DELAY_GAME)
            registered = true
        }
    }

    @Synchronized
    fun stop() {
        if (registered) {
            sensorManager.unregisterListener(this)
            registered = false
        }
        lastTimestampNs = 0L
    }

    @Synchronized
    fun reset() {
        tracker.reset()
        lastTimestampNs = 0L
        snapshot = GyroAngles()
    }

    @Synchronized
    override fun onSensorChanged(event: SensorEvent) {
        if (lastTimestampNs != 0L) {
            val dtSec = (event.timestamp - lastTimestampNs) / 1_000_000_000.0
            tracker.step(
                wx = event.values[0].toDouble(),
                wy = event.values[1].toDouble(),
                dtSec = dtSec,
                frontCamera = frontCamera
            )
            snapshot = GyroAngles(tracker.turnRightDeg, tracker.tiltDownDeg)
        }
        lastTimestampNs = event.timestamp
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
