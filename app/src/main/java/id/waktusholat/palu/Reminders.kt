package id.waktusholat.palu

import android.content.Context
import java.time.ZonedDateTime

/**
 * Pengaturan pengingat per waktu sholat: tepat waktu (azan) dan/atau 5, 10, 15 menit sebelumnya.
 * Bawaan: hanya "tepat waktu" yang aktif.
 */
object Reminders {
    /** Menit sebelum waktu sholat. 0 = tepat waktu (azan). */
    val OFFSETS = listOf(0, 5, 10, 15)

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private fun key(prayer: Prayer, offset: Int) = "remind_${prayer.name}_$offset"

    fun isOn(ctx: Context, prayer: Prayer, offset: Int): Boolean =
        prefs(ctx).getBoolean(key(prayer, offset), offset == 0)

    fun set(ctx: Context, prayer: Prayer, offset: Int, on: Boolean) {
        prefs(ctx).edit().putBoolean(key(prayer, offset), on).apply()
        AzanScheduler.scheduleNext(ctx)
    }

    fun anyOn(ctx: Context, prayer: Prayer): Boolean = OFFSETS.any { isOn(ctx, prayer, it) }
}

/** Satu kejadian alarm: waktu sholat [prayer] ([prayerTime]) dikurangi [offsetMin] menit. */
data class AlarmEvent(val prayer: Prayer, val offsetMin: Int, val prayerTime: ZonedDateTime) {
    val at: ZonedDateTime get() = prayerTime.minusMinutes(offsetMin.toLong())
}

/** Menentukan alarm terdekat berikutnya dari semua pengingat yang aktif (logika murni, bisa diuji). */
object AlarmPlan {
    /**
     * @param azanEnabled sakelar utama "Notifikasi & suara azan"
     * @param refreshAtPrayer true jika tiap waktu sholat tetap perlu alarm (hitung mundur di notifikasi / widget)
     * @param isOn pengaturan pengingat per sholat & menit
     */
    fun next(
        city: City,
        now: ZonedDateTime,
        azanEnabled: Boolean,
        refreshAtPrayer: Boolean,
        isOn: (Prayer, Int) -> Boolean,
    ): AlarmEvent? {
        val today = now.withZoneSameInstant(city.zone).toLocalDate()
        val events = mutableListOf<AlarmEvent>()
        for (date in listOf(today, today.plusDays(1))) {
            for ((prayer, time) in PrayerTimes.forDate(date, city)) {
                if (!prayer.withAzan) continue
                for (offset in Reminders.OFFSETS) {
                    val wanted = if (offset == 0) {
                        (azanEnabled && isOn(prayer, 0)) || refreshAtPrayer
                    } else {
                        azanEnabled && isOn(prayer, offset)
                    }
                    val event = AlarmEvent(prayer, offset, time)
                    if (wanted && event.at.isAfter(now)) events += event
                }
            }
        }
        return events.minByOrNull { it.at }
    }
}
