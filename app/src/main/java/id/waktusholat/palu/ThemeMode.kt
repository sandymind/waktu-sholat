package id.waktusholat.palu

import android.content.Context
import android.content.res.Configuration
import java.time.ZonedDateTime

/** Pilihan tema aplikasi. Bawaan: mengikuti siang (Terbit–Maghrib) dan malam di lokasi jadwal. */
enum class ThemeMode(val label: Int) {
    DEFAULT(R.string.theme_default),
    SYSTEM(R.string.theme_system),
    LIGHT(R.string.theme_light),
    DARK(R.string.theme_dark);

    companion object {
        private const val KEY = "theme"

        fun get(ctx: Context): ThemeMode =
            ctx.getSharedPreferences("settings", Context.MODE_PRIVATE).getString(KEY, null)
                ?.let { runCatching { valueOf(it) }.getOrNull() } ?: DEFAULT

        fun set(ctx: Context, mode: ThemeMode) {
            ctx.getSharedPreferences("settings", Context.MODE_PRIVATE).edit().putString(KEY, mode.name).apply()
        }

        /**
         * Apakah tema gelap yang dipakai sekarang. [ctx] harus context yang konfigurasinya belum diubah aplikasi
         * (mis. applicationContext / context dasar), agar pilihan "System" membaca tema HP yang sebenarnya.
         */
        fun isNight(ctx: Context): Boolean = when (get(ctx)) {
            LIGHT -> false
            DARK -> true
            SYSTEM -> ctx.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
            DEFAULT -> {
                // Malam = sebelum Terbit atau sejak Maghrib, menurut jadwal lokasi yang dipilih
                val city = Cities.current(ctx)
                val now = ZonedDateTime.now(city.zone)
                val times = PrayerTimes.forDate(now.toLocalDate(), city)
                now.isBefore(times.getValue(Prayer.TERBIT)) || !now.isBefore(times.getValue(Prayer.MAGHRIB))
            }
        }

        /** Terapkan terang/gelap ke konfigurasi (dipakai bersama bahasa di [Lang.wrap]). */
        fun apply(config: Configuration, night: Boolean) {
            val mode = if (night) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
            config.uiMode = (config.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or mode
        }
    }
}
