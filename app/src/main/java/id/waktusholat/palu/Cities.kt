package id.waktusholat.palu

import android.content.Context
import java.time.Instant
import java.time.ZoneId
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Kabupaten/kota. [id] = kode wilayah Kemendagri (mis. "72.71" Kota Palu),
 * [alias] = ibu kota kabupaten untuk pencarian (mis. "Cikarang Pusat" untuk Kab. Bekasi).
 * [isGps] = lokasi otomatis: koordinat persis pengguna, nama & zona dari wilayah terdekat.
 */
class City(
    val id: String,
    val name: String,
    val region: String,
    val lat: Double,
    val lng: Double,
    zoneId: String,
    val alias: String = "",
    val isGps: Boolean = false,
) {
    val zone: ZoneId = ZoneId.of(zoneId)
    val zoneLabel = when (zoneId) {
        "Asia/Jakarta" -> "WIB"
        "Asia/Makassar" -> "WITA"
        else -> "WIT"
    }
    /** Indonesia tidak memakai daylight saving, jadi offset tetap sepanjang tahun. */
    val tzOffset = zone.rules.getOffset(Instant.now()).totalSeconds / 3600.0

    /** Nama untuk ditampilkan; lokasi otomatis diberi tanda 📍. */
    val displayName get() = if (isGps) "📍 $name" else name

    fun matches(query: String): Boolean =
        query.isEmpty() || listOf(name, alias, region).any { it.contains(query, ignoreCase = true) }

    /** Jarak (km) ke titik lain, rumus haversine. */
    fun distanceKm(lat2: Double, lng2: Double): Double {
        val r = Math.PI / 180
        val h = sin((lat2 - lat) * r / 2).pow(2) + cos(lat * r) * cos(lat2 * r) * sin((lng2 - lng) * r / 2).pow(2)
        return 12742 * asin(sqrt(h))
    }
}

object Cities {
    /** 514 kabupaten/kota, urut zona (WITA, WIB, WIT) lalu A–Z. Data: data/generate-cities.js */
    val ALL: List<City> get() = CitiesData.ALL

    const val GPS_ID = "gps"
    private const val DEFAULT_ID = "72.71" // Kota Palu
    /** Lebih jauh dari ini dari kabupaten/kota mana pun = di luar Indonesia. */
    private const val MAX_DISTANCE_KM = 250.0

    val DEFAULT: City get() = ALL.first { it.id == DEFAULT_ID }

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun byId(id: String?): City? {
        val code = CitiesData.LEGACY[id] ?: id // pilihan kota dari versi lama tetap terbawa
        return ALL.firstOrNull { it.id == code }
    }

    fun nearest(lat: Double, lng: Double): City = ALL.minBy { it.distanceKm(lat, lng) }

    fun isGpsMode(ctx: Context) = prefs(ctx).getString("city", DEFAULT_ID) == GPS_ID

    fun current(ctx: Context): City {
        val p = prefs(ctx)
        val id = p.getString("city", DEFAULT_ID)
        if (id == GPS_ID) {
            val lat = p.getString("gps_lat", null)?.toDoubleOrNull()
            val lng = p.getString("gps_lng", null)?.toDoubleOrNull()
            val near = byId(p.getString("gps_near", null))
            if (lat != null && lng != null && near != null) {
                return City(GPS_ID, near.name, near.region, lat, lng, near.zone.id, near.alias, isGps = true)
            }
        }
        return byId(id) ?: DEFAULT
    }

    fun set(ctx: Context, city: City) {
        // Memilih kota dari daftar menghapus koordinat lokasi otomatis (sesuai kebijakan privasi)
        prefs(ctx).edit()
            .putString("city", city.id)
            .remove("gps_lat").remove("gps_lng").remove("gps_near").remove("gps_time")
            .apply()
        AzanScheduler.scheduleNext(ctx)
    }

    /**
     * Pakai lokasi otomatis. Mengembalikan false jika di luar Indonesia (lokasi tidak diubah).
     * Jadwal dihitung dari koordinat persis; nama & zona waktu dari kabupaten/kota terdekat.
     */
    fun setGps(ctx: Context, lat: Double, lng: Double): Boolean {
        val near = nearest(lat, lng)
        if (near.distanceKm(lat, lng) > MAX_DISTANCE_KM) return false
        prefs(ctx).edit()
            .putString("city", GPS_ID)
            .putString("gps_lat", lat.toString())
            .putString("gps_lng", lng.toString())
            .putString("gps_near", near.id)
            .putLong("gps_time", System.currentTimeMillis())
            .apply()
        AzanScheduler.scheduleNext(ctx)
        return true
    }

    /** Kapan lokasi otomatis terakhir diperbarui (untuk membatasi seberapa sering dibaca ulang). */
    fun gpsUpdatedAt(ctx: Context): Long = prefs(ctx).getLong("gps_time", 0)
}
