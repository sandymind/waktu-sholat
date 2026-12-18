package id.waktusholat.palu

import android.content.Context
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/**
 * Catatan "sudah berzikir" per waktu sholat untuk hari ini.
 * Disimpan sebagai satu string: "2026-09-27|SUBUH@04:50,DZUHUR@12:10" (hanya hari ini, jadi tidak menumpuk).
 */
object ZikirLog {
    private const val KEY = "zikir_log"
    private val HM = DateTimeFormatter.ofPattern("HH:mm")

    /** Waktu sholat yang sedang berjalan; sebelum Subuh masih dihitung Isya kemarin. */
    fun period(city: City, now: ZonedDateTime): Pair<LocalDate, Prayer> {
        val local = now.withZoneSameInstant(city.zone)
        val today = local.toLocalDate()
        val current = PrayerTimes.forDate(today, city)
            .filter { it.key.withAzan && !it.value.isAfter(local) }
            .maxByOrNull { it.value }?.key
        return if (current != null) today to current else today.minusDays(1) to Prayer.ISYA
    }

    /** Entri hari ini (urut sesuai waktu sholat): sholat -> jam selesai berzikir. */
    fun entries(ctx: Context, city: City, now: ZonedDateTime = ZonedDateTime.now()): Map<Prayer, String> {
        val (date, _) = period(city, now)
        return parse(prefs(ctx).getString(KEY, null), date)
    }

    /** Catat bahwa zikir setelah sholat selesai pada waktu sholat saat ini (jam pertama yang disimpan). */
    fun record(ctx: Context, city: City, now: ZonedDateTime = ZonedDateTime.now()) {
        val (date, prayer) = period(city, now)
        val map = parse(prefs(ctx).getString(KEY, null), date).toMutableMap()
        if (prayer in map) return
        map[prayer] = now.withZoneSameInstant(city.zone).format(HM)
        prefs(ctx).edit().putString(KEY, format(date, map)).apply()
    }

    internal fun parse(raw: String?, date: LocalDate): Map<Prayer, String> {
        val parts = raw?.split('|') ?: return emptyMap()
        if (parts.size != 2 || parts[0] != date.toString()) return emptyMap()
        return parts[1].split(',').mapNotNull { e ->
            val (name, time) = e.split('@').takeIf { it.size == 2 } ?: return@mapNotNull null
            runCatching { Prayer.valueOf(name) }.getOrNull()?.let { it to time }
        }.sortedBy { it.first.ordinal }.toMap()
    }

    internal fun format(date: LocalDate, map: Map<Prayer, String>): String =
        date.toString() + "|" + map.entries.sortedBy { it.key.ordinal }.joinToString(",") { "${it.key.name}@${it.value}" }

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("settings", Context.MODE_PRIVATE)
}
