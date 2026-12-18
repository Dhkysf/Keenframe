package io.github.dhkysf.keenframe.guide

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import io.github.dhkysf.keenframe.core.guide.lowPass

data class GravityReading(
    val ax: Double,
    val ay: Double,
    val az: Double
)

class GravitySensor(context: Context) : SensorEventListener {

    private val sensorManager = context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val gravitySensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY)
    private val accelerometer: Sensor? = if (gravitySensor == null) {
        sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    } else {
        null
    }
    private val useLowPass = gravitySensor == null
    private var lowPassPrev: DoubleArray? = null

    @Volatile
    var latest: GravityReading? = null
        private set

    private val _liveReading = mutableStateOf<GravityReading?>(null)
    val liveReading: State<GravityReading?> get() = _liveReading

    fun start() {
        val sensor = gravitySensor ?: accelerometer ?: return
        sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_GAME)
    }

    fun stop() {
        sensorManager.unregisterListener(this)
        lowPassPrev = null
    }

    override fun onSensorChanged(event: SensorEvent) {
        val raw = doubleArrayOf(
            event.values[0].toDouble(),
            event.values[1].toDouble(),
            event.values[2].toDouble()
        )
        val vec = if (useLowPass) {
            lowPass(lowPassPrev, raw).also { lowPassPrev = it }
        } else {
            raw
        }
        val reading = GravityReading(vec[0], vec[1], vec[2])
        latest = reading
        _liveReading.value = reading
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
