package ly.nidaa.app.sensor

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

data class QiblaReading(
    val azimuthDeg: Float = 0f,
    val qiblaBearingDeg: Double = 109.0,
    val relativeAngleDeg: Float = 0f,
    val isAligned: Boolean = false,
    val sensorAvailable: Boolean = true,
    val needsCalibration: Boolean = false,
    val accuracyLevel: Int = SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM
) {
    val accuracyArabicLabel: String
        get() = when {
            !sensorAvailable -> "غير متوفر"
            needsCalibration || accuracyLevel <= SensorManager.SENSOR_STATUS_ACCURACY_LOW -> "تحتاج معايرة"
            accuracyLevel == SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> "متوسطة"
            else -> "عالية"
        }
}

class QiblaSensorManager(
    context: Context,
    private var cityLat: Double,
    private var cityLon: Double,
    private val onReading: (QiblaReading) -> Unit
) : SensorEventListener {

    private val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val rotSensor: Sensor? = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val accelSensor: Sensor? = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magSensor: Sensor? = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    private val rotationMatrix = FloatArray(9)
    private val orientation = FloatArray(3)
    private val lastAccel = FloatArray(3)
    private val lastMag = FloatArray(3)
    private var hasAccel = false
    private var hasMag = false
    private var smoothedAzimuth = 0f
    private var initialized = false
    private var needsCalib = false
    private var currentAccuracy = SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM

    val hasCompassSensor: Boolean
        get() = rotSensor != null || (accelSensor != null && magSensor != null)

    fun updateCity(lat: Double, lon: Double) {
        cityLat = lat
        cityLon = lon
    }

    fun start() {
        if (!hasCompassSensor) {
            onReading(
                QiblaReading(
                    qiblaBearingDeg = calculateQiblaBearing(cityLat, cityLon),
                    sensorAvailable = false,
                    accuracyLevel = SensorManager.SENSOR_STATUS_UNRELIABLE
                )
            )
            return
        }
        if (rotSensor != null) {
            sm.registerListener(this, rotSensor, SensorManager.SENSOR_DELAY_GAME)
        } else {
            accelSensor?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
            magSensor?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
        }
    }

    fun stop() {
        sm.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        val rawAzimuth: Float = when (event.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR -> {
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                SensorManager.getOrientation(rotationMatrix, orientation)
                Math.toDegrees(orientation[0].toDouble()).toFloat()
            }
            Sensor.TYPE_ACCELEROMETER -> {
                System.arraycopy(event.values, 0, lastAccel, 0, 3)
                hasAccel = true
                if (!hasMag) return
                if (!SensorManager.getRotationMatrix(rotationMatrix, null, lastAccel, lastMag)) return
                SensorManager.getOrientation(rotationMatrix, orientation)
                Math.toDegrees(orientation[0].toDouble()).toFloat()
            }
            Sensor.TYPE_MAGNETIC_FIELD -> {
                System.arraycopy(event.values, 0, lastMag, 0, 3)
                hasMag = true
                if (!hasAccel) return
                if (!SensorManager.getRotationMatrix(rotationMatrix, null, lastAccel, lastMag)) return
                SensorManager.getOrientation(rotationMatrix, orientation)
                Math.toDegrees(orientation[0].toDouble()).toFloat()
            }
            else -> return
        }

        val declination = runCatching {
            GeomagneticField(
                cityLat.toFloat(),
                cityLon.toFloat(),
                100f,
                System.currentTimeMillis()
            ).declination
        }.getOrDefault(3.5f)

        val trueAzimuth = ((rawAzimuth + declination) % 360f + 360f) % 360f
        if (!initialized) {
            smoothedAzimuth = trueAzimuth
            initialized = true
        } else {
            var delta = trueAzimuth - smoothedAzimuth
            if (delta > 180f) delta -= 360f
            if (delta < -180f) delta += 360f
            smoothedAzimuth = ((smoothedAzimuth + delta * 0.18f) % 360f + 360f) % 360f
        }

        val bearing = calculateQiblaBearing(cityLat, cityLon)
        var relative = (bearing.toFloat() - smoothedAzimuth) % 360f
        if (relative > 180f) relative -= 360f
        if (relative < -180f) relative += 360f

        onReading(
            QiblaReading(
                azimuthDeg = smoothedAzimuth,
                qiblaBearingDeg = bearing,
                relativeAngleDeg = relative,
                isAligned = abs(relative) <= 3.5f,
                sensorAvailable = true,
                needsCalibration = needsCalib,
                accuracyLevel = currentAccuracy
            )
        )
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        if (sensor?.type == Sensor.TYPE_MAGNETIC_FIELD || sensor?.type == Sensor.TYPE_ROTATION_VECTOR) {
            currentAccuracy = accuracy
            needsCalib = accuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW
        }
    }

    companion object {
        private const val KAABA_LAT = 21.422487
        private const val KAABA_LON = 39.826206

        fun calculateQiblaBearing(latDeg: Double, lonDeg: Double): Double {
            val phi1 = Math.toRadians(latDeg)
            val phi2 = Math.toRadians(KAABA_LAT)
            val deltaLon = Math.toRadians(KAABA_LON - lonDeg)
            val y = sin(deltaLon) * cos(phi2)
            val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(deltaLon)
            val theta = Math.toDegrees(atan2(y, x))
            return (theta + 360.0) % 360.0
        }
    }
}
