package id.waktusholat.palu

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

enum class Prayer(val label: Int, val withAzan: Boolean) {
    IMSAK(R.string.prayer_imsak, false),
    SUBUH(R.string.prayer_subuh, true),
    TERBIT(R.string.prayer_terbit, false),
    DZUHUR(R.string.prayer_dzuhur, true),
    ASHAR(R.string.prayer_ashar, true),
    MAGHRIB(R.string.prayer_maghrib, true),
    ISYA(R.string.prayer_isya, true),
}

/**
 * Perhitungan waktu sholat metode Kemenag RI:
 * Subuh 20°, Isya 18°, Ashar mazhab Syafi'i, ihtiyat +2 menit, Imsak = Subuh - 10 menit.
 */
object PrayerTimes {
    private const val FAJR_ANGLE = 20.0
    private const val ISHA_ANGLE = 18.0
    private const val IHTIYAT_MIN = 2

    /** Koreksi menit per sholat dari pengguna (lihat [Corrections]); Imsak ikut koreksi Subuh. */
    @Volatile
    var corrections: Map<Prayer, Int> = emptyMap()

    fun forDate(date: LocalDate, city: City): Map<Prayer, ZonedDateTime> {
        val lat = city.lat
        val jd = julian(date.year, date.monthValue, date.dayOfMonth) - city.lng / (15 * 24)

        // Tebakan awal (jam), lalu diperhalus dua kali iterasi
        var fajr = 5.0; var sunrise = 6.0; var dhuhr = 12.0
        var asr = 13.0; var sunset = 18.0; var isha = 18.0
        repeat(2) {
            fajr = sunAngleTime(jd, lat, FAJR_ANGLE, fajr / 24, ccw = true)
            sunrise = sunAngleTime(jd, lat, 0.833, sunrise / 24, ccw = true)
            dhuhr = midDay(jd, dhuhr / 24)
            asr = asrTime(jd, lat, 1.0, asr / 24)
            sunset = sunAngleTime(jd, lat, 0.833, sunset / 24, ccw = false)
            isha = sunAngleTime(jd, lat, ISHA_ANGLE, isha / 24, ccw = false)
        }

        val shift = city.tzOffset - city.lng / 15
        fun toMinutes(h: Double, ihtiyat: Int, roundUp: Boolean): Int {
            val m = (h + shift) * 60
            return (if (roundUp) ceil(m) else floor(m)).toInt() + ihtiyat
        }

        val fix = corrections
        fun c(p: Prayer) = fix[p] ?: 0
        val subuh = toMinutes(fajr, IHTIYAT_MIN, true) + c(Prayer.SUBUH)
        val minutes = linkedMapOf(
            Prayer.IMSAK to subuh - 10,
            Prayer.SUBUH to subuh,
            Prayer.TERBIT to toMinutes(sunrise, -IHTIYAT_MIN, false),
            Prayer.DZUHUR to toMinutes(dhuhr, IHTIYAT_MIN, true) + c(Prayer.DZUHUR),
            Prayer.ASHAR to toMinutes(asr, IHTIYAT_MIN, true) + c(Prayer.ASHAR),
            Prayer.MAGHRIB to toMinutes(sunset, IHTIYAT_MIN, true) + c(Prayer.MAGHRIB),
            Prayer.ISYA to toMinutes(isha, IHTIYAT_MIN, true) + c(Prayer.ISYA),
        )
        return minutes.mapValues { (_, m) ->
            ZonedDateTime.of(date, LocalTime.MIDNIGHT, city.zone).plusMinutes(m.toLong())
        }
    }

    /** Waktu sholat berikutnya (yang ada azannya) setelah [now]. */
    fun next(city: City, now: ZonedDateTime = ZonedDateTime.now(city.zone)): Pair<Prayer, ZonedDateTime> {
        val today = now.withZoneSameInstant(city.zone).toLocalDate()
        for (date in listOf(today, today.plusDays(1))) {
            forDate(date, city).entries
                .firstOrNull { it.key.withAzan && it.value.isAfter(now) }
                ?.let { return it.key to it.value }
        }
        error("unreachable")
    }

    // ---- Astronomi (berdasarkan algoritma PrayTimes.org) ----

    private fun sunPosition(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * dsin(g) + 0.020 * dsin(2 * g))
        val e = 23.439 - 0.00000036 * d
        val ra = fixHour(datan2(dcos(e) * dsin(l), dcos(l)) / 15)
        val eqt = q / 15 - ra
        val decl = dasin(dsin(e) * dsin(l))
        return decl to eqt
    }

    private fun midDay(jd: Double, t: Double): Double = fixHour(12 - sunPosition(jd + t).second)

    private fun sunAngleTime(jd: Double, lat: Double, angle: Double, t: Double, ccw: Boolean): Double {
        val decl = sunPosition(jd + t).first
        val noon = midDay(jd, t)
        val x = dacos((-dsin(angle) - dsin(decl) * dsin(lat)) / (dcos(decl) * dcos(lat))) / 15
        return noon + if (ccw) -x else x
    }

    private fun asrTime(jd: Double, lat: Double, factor: Double, t: Double): Double {
        val decl = sunPosition(jd + t).first
        val angle = -darccot(factor + dtan(abs(lat - decl)))
        return sunAngleTime(jd, lat, angle, t, ccw = false)
    }

    private fun julian(year: Int, month: Int, day: Int): Double {
        var y = year; var m = month
        if (m <= 2) { y -= 1; m += 12 }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun rad(d: Double) = d * Math.PI / 180
    private fun deg(r: Double) = r * 180 / Math.PI
    private fun dsin(d: Double) = sin(rad(d))
    private fun dcos(d: Double) = cos(rad(d))
    private fun dtan(d: Double) = tan(rad(d))
    private fun dasin(x: Double) = deg(asin(x))
    private fun dacos(x: Double) = deg(acos(x))
    private fun datan2(y: Double, x: Double) = deg(atan2(y, x))
    private fun darccot(x: Double) = deg(atan(1 / x))
    private fun fixAngle(a: Double) = a - 360 * floor(a / 360)
    private fun fixHour(h: Double) = h - 24 * floor(h / 24)
}
