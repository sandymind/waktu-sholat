package id.waktusholat.palu

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.time.ZonedDateTime

/** Menjadwalkan satu alarm untuk kejadian terdekat (azan / pengingat); setelah berbunyi, berikutnya dijadwalkan lagi. */
object AzanScheduler {
    private const val PREFS = "settings"
    private const val KEY_ENABLED = "azan_enabled"
    private const val KEY_LAST_PRAYER = "last_prayer"
    private const val KEY_LAST_SCHEDULED = "last_scheduled"
    private const val KEY_LAST_FIRED = "last_fired"

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isEnabled(ctx: Context) = prefs(ctx).getBoolean(KEY_ENABLED, true)

    fun setEnabled(ctx: Context, enabled: Boolean) {
        prefs(ctx).edit().putBoolean(KEY_ENABLED, enabled).apply()
        scheduleNext(ctx)
    }

    /** Android 12+ memerlukan izin "Alarm & pengingat" agar azan tidak ditunda. */
    fun canScheduleExact(ctx: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            ctx.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    fun scheduleNext(ctx: Context) {
        RescheduleJobService.ensureScheduled(ctx)
        val am = ctx.getSystemService(AlarmManager::class.java)
        am.cancel(pendingIntent(ctx, null, 0))
        CountdownNotifier.update(ctx)
        PrayerWidget.update(ctx)
        // Alarm yang sama dipakai untuk azan, pengingat sebelum sholat, hitung mundur di notifikasi, dan widget
        val azan = isEnabled(ctx)
        val refresh = CountdownNotifier.isEnabled(ctx) || PrayerWidget.hasWidgets(ctx)
        val event = AlarmPlan.next(
            Cities.current(ctx), ZonedDateTime.now(), azan, refresh,
        ) { prayer, offset -> Reminders.isOn(ctx, prayer, offset) } ?: return

        val triggerAt = event.at.toInstant().toEpochMilli()
        val intent = pendingIntent(ctx, event.prayer, event.prayerTime.toInstant().toEpochMilli(), event.offsetMin)

        if (azan && canScheduleExact(ctx)) {
            // Jenis alarm paling kuat (seperti aplikasi jam alarm): tidak ditunda oleh mode hemat daya
            val show = PendingIntent.getActivity(
                ctx, 2, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
            )
            am.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, show), intent)
        } else if (canScheduleExact(ctx)) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, intent)
        } else {
            // Tanpa izin alarm tepat waktu, Android bisa menunda beberapa menit
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, intent)
        }
    }

    /**
     * Tes alarm sungguhan 1 menit lagi (jalur yang sama dengan azan asli), untuk memastikan
     * azan tetap berbunyi saat layar terkunci / aplikasi ditutup di HP pengguna.
     */
    fun scheduleTest(ctx: Context): Long {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val triggerAt = System.currentTimeMillis() + 60_000
        val intent = PendingIntent.getBroadcast(
            ctx, 7,
            Intent(ctx, AzanReceiver::class.java).setAction(AzanReceiver.ACTION_TEST).putExtra(AzanReceiver.EXTRA_TIME, triggerAt),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        if (canScheduleExact(ctx)) {
            val show = PendingIntent.getActivity(ctx, 8, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
            am.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, show), intent)
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, intent)
        }
        prefs(ctx).edit().putLong("test_scheduled", triggerAt).remove("test_fired").apply()
        return triggerAt
    }

    fun recordTestFired(ctx: Context) {
        prefs(ctx).edit().putLong("test_fired", System.currentTimeMillis()).apply()
    }

    /** (dijadwalkan, berbunyi) tes alarm terakhir; berbunyi = 0 jika belum/tidak sampai. */
    fun lastTest(ctx: Context): Pair<Long, Long>? {
        val scheduled = prefs(ctx).getLong("test_scheduled", 0)
        return if (scheduled == 0L) null else scheduled to prefs(ctx).getLong("test_fired", 0)
    }

    /** Dicatat setiap kali azan berbunyi, untuk info diagnosis di Pengaturan. */
    fun recordFired(ctx: Context, prayer: Prayer, scheduledAt: Long) {
        prefs(ctx).edit()
            .putString(KEY_LAST_PRAYER, prayer.name)
            .putLong(KEY_LAST_SCHEDULED, scheduledAt)
            .putLong(KEY_LAST_FIRED, System.currentTimeMillis())
            .apply()
    }

    /** (waktu sholat, dijadwalkan, berbunyi) azan terakhir, atau null jika belum pernah. */
    fun lastFired(ctx: Context): Triple<Prayer, Long, Long>? {
        val p = prefs(ctx)
        val prayer = p.getString(KEY_LAST_PRAYER, null)
            ?.let { runCatching { Prayer.valueOf(it) }.getOrNull() } ?: return null
        return Triple(prayer, p.getLong(KEY_LAST_SCHEDULED, 0), p.getLong(KEY_LAST_FIRED, 0))
    }

    /** [scheduledAt] = jam sholat; [offsetMin] = menit sebelum sholat (0 = azan tepat waktu). */
    private fun pendingIntent(ctx: Context, prayer: Prayer?, scheduledAt: Long, offsetMin: Int = 0): PendingIntent {
        val intent = Intent(ctx, AzanReceiver::class.java).setAction(AzanReceiver.ACTION_AZAN)
        prayer?.let {
            intent.putExtra(AzanReceiver.EXTRA_PRAYER, it.name)
            intent.putExtra(AzanReceiver.EXTRA_TIME, scheduledAt)
            intent.putExtra(AzanReceiver.EXTRA_OFFSET, offsetMin)
        }
        return PendingIntent.getBroadcast(
            ctx, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
