package id.waktusholat.palu

import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Arah kiblat dengan kompas HP. Sudut kiblat dihitung dari koordinat lokasi (akurat),
 * arah HP dari sensor (bisa meleset beberapa derajat bila dekat logam/magnet atau belum dikalibrasi).
 */
class QiblaActivity : BaseActivity(), SensorEventListener {
    private companion object {
        const val ALIGN_DEG = 3f // dianggap menghadap kiblat jika selisih ≤ 3°
        const val SMOOTHING = 0.15f
    }

    private lateinit var sensors: SensorManager
    private lateinit var compass: QiblaCompassView
    private lateinit var tvDirection: TextView
    private val haptics by lazy { Haptics(this) }

    private var qibla = 0f
    private var declination = 0f
    private var smoothSin = 0f
    private var smoothCos = 1f
    private var hasHeading = false
    private var wasAligned = false

    private val rotation = FloatArray(9)
    private val orientation = FloatArray(3)
    private var gravity: FloatArray? = null
    private var geomagnetic: FloatArray? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_qibla)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }

        sensors = getSystemService(SensorManager::class.java)
        compass = findViewById(R.id.compass)
        tvDirection = findViewById(R.id.tvDirection)
    }

    override fun onResume() {
        super.onResume()
        val city = Cities.current(this)
        qibla = Qibla.bearing(city.lat, city.lng).toFloat()
        declination = GeomagneticField(city.lat.toFloat(), city.lng.toFloat(), 0f, System.currentTimeMillis()).declination
        compass.qibla = qibla

        findViewById<TextView>(R.id.tvLocation).text = getString(R.string.city_zone, city.displayName, city.region)
        val km = String.format(Locale.forLanguageTag("id-ID"), "%,d", Qibla.distanceKm(city.lat, city.lng).roundToInt())
        findViewById<TextView>(R.id.tvBearing).text =
            getString(R.string.qibla_bearing, String.format(Locale.US, "%.1f", qibla), km)

        val rotationVector = sensors.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accel = sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnet = sensors.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        val hasCompass = magnet != null && (rotationVector != null || accel != null)
        findViewById<View>(R.id.cardNoSensor).visibility = if (hasCompass) View.GONE else View.VISIBLE
        if (!hasCompass) {
            compass.heading = null
            tvDirection.text = getString(R.string.qibla_no_sensor_short, String.format(Locale.US, "%.0f", qibla))
            return
        }
        if (rotationVector != null) {
            sensors.registerListener(this, rotationVector, SensorManager.SENSOR_DELAY_UI)
        } else {
            sensors.registerListener(this, accel, SensorManager.SENSOR_DELAY_UI)
        }
        // Magnetometer juga didaftarkan untuk memantau akurasi (perlu kalibrasi atau tidak)
        sensors.registerListener(this, magnet, SensorManager.SENSOR_DELAY_UI)
    }

    override fun onPause() {
        super.onPause()
        sensors.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR -> {
                SensorManager.getRotationMatrixFromVector(rotation, event.values)
                updateHeading()
            }
            Sensor.TYPE_ACCELEROMETER -> gravity = event.values.clone()
            Sensor.TYPE_MAGNETIC_FIELD -> {
                geomagnetic = event.values.clone()
                val g = gravity
                if (sensors.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) == null && g != null &&
                    SensorManager.getRotationMatrix(rotation, null, g, event.values)
                ) {
                    updateHeading()
                }
            }
        }
    }

    private fun updateHeading() {
        SensorManager.getOrientation(rotation, orientation)
        // Utara magnetis → utara sejati
        val trueHeading = Math.toDegrees(orientation[0].toDouble()).toFloat() + declination
        // Penghalusan lewat sin/cos agar tidak melompat saat melewati 0°/360°
        val rad = Math.toRadians(trueHeading.toDouble())
        if (!hasHeading) {
            smoothSin = sin(rad).toFloat(); smoothCos = cos(rad).toFloat(); hasHeading = true
        } else {
            smoothSin += SMOOTHING * (sin(rad).toFloat() - smoothSin)
            smoothCos += SMOOTHING * (cos(rad).toFloat() - smoothCos)
        }
        val heading = ((Math.toDegrees(atan2(smoothSin, smoothCos).toDouble()) + 360) % 360).toFloat()
        compass.heading = heading

        // Selisih arah HP ke kiblat: positif = putar ke kanan
        val diff = ((qibla - heading + 540) % 360) - 180
        val aligned = abs(diff) <= ALIGN_DEG
        compass.aligned = aligned
        tvDirection.text = when {
            aligned -> getString(R.string.qibla_aligned)
            diff > 0 -> getString(R.string.qibla_turn_right, abs(diff).roundToInt())
            else -> getString(R.string.qibla_turn_left, abs(diff).roundToInt())
        }
        tvDirection.setTextColor(getColor(if (aligned) R.color.green else R.color.text))
        if (aligned && !wasAligned) haptics.tap()
        wasAligned = aligned
    }

    override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
        if (sensor.type != Sensor.TYPE_MAGNETIC_FIELD) return
        val needCalibration = accuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW
        findViewById<View>(R.id.cardCalibrate).visibility = if (needCalibration) View.VISIBLE else View.GONE
    }
}
