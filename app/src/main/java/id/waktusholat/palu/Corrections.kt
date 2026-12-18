package id.waktusholat.palu

import android.content.Context
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

/**
 * Koreksi pengguna agar jadwal sama dengan masjid setempat:
 * menit per waktu sholat (Imsak ikut Subuh) dan hari untuk tanggal Hijriah.
 */
object Corrections {
    val PRAYERS = listOf(Prayer.SUBUH, Prayer.DZUHUR, Prayer.ASHAR, Prayer.MAGHRIB, Prayer.ISYA)
    const val MAX_MINUTES = 10
    const val MAX_HIJRI_DAYS = 2

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private fun key(p: Prayer) = "corr_${p.name}"

    fun minutes(ctx: Context, p: Prayer): Int = prefs(ctx).getInt(key(p), 0)

    /** Muat koreksi ke [PrayerTimes] (dipanggil saat proses mulai dan setiap kali diubah). */
    fun load(ctx: Context) {
        PrayerTimes.corrections = PRAYERS.associateWith { minutes(ctx, it) }.filterValues { it != 0 }
    }

    fun setMinutes(ctx: Context, p: Prayer, value: Int) {
        prefs(ctx).edit().putInt(key(p), value.coerceIn(-MAX_MINUTES, MAX_MINUTES)).apply()
        load(ctx)
    }

    fun hijriDays(ctx: Context): Int = prefs(ctx).getInt("corr_hijri", 0)

    fun setHijriDays(ctx: Context, value: Int) {
        prefs(ctx).edit().putInt("corr_hijri", value.coerceIn(-MAX_HIJRI_DAYS, MAX_HIJRI_DAYS)).apply()
    }

    fun reset(ctx: Context) {
        prefs(ctx).edit().apply {
            PRAYERS.forEach { remove(key(it)) }
            remove("corr_hijri")
        }.apply()
        load(ctx)
    }
}

/** Tanggal Hijriah (kalender Umm al-Qura bawaan Java) dengan koreksi hari dari pengguna. */
object Hijri {
    data class Parts(val day: Int, val month: Int, val year: Int)

    fun parts(date: LocalDate, adjustDays: Int = 0): Parts {
        val h = HijrahDate.from(date.plusDays(adjustDays.toLong()))
        return Parts(h.get(ChronoField.DAY_OF_MONTH), h.get(ChronoField.MONTH_OF_YEAR), h.get(ChronoField.YEAR))
    }

    /** Mis. "19 Jumadil Awal 1448 H", nama bulan mengikuti bahasa aplikasi. */
    fun format(ctx: Context, date: LocalDate): String {
        val p = parts(date, Corrections.hijriDays(ctx))
        val months = ctx.resources.getStringArray(R.array.hijri_months)
        return ctx.getString(R.string.hijri_date, p.day, months[p.month - 1], p.year)
    }
}
