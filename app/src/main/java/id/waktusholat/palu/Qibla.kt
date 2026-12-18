package id.waktusholat.palu

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/** Arah kiblat (lingkaran besar / great circle) dari suatu titik ke Ka'bah. */
object Qibla {
    const val KAABA_LAT = 21.422487
    const val KAABA_LNG = 39.826206

    /** Sudut kiblat dalam derajat dari utara sejati, searah jarum jam (0–360). */
    fun bearing(lat: Double, lng: Double): Double {
        val r = Math.PI / 180
        val phi1 = lat * r
        val phi2 = KAABA_LAT * r
        val dLng = (KAABA_LNG - lng) * r
        val y = sin(dLng) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLng)
        return (Math.toDegrees(atan2(y, x)) + 360) % 360
    }

    /** Jarak ke Ka'bah dalam km. */
    fun distanceKm(lat: Double, lng: Double): Double =
        City("", "", "", lat, lng, "Asia/Jakarta").distanceKm(KAABA_LAT, KAABA_LNG)
}
