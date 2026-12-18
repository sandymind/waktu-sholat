package id.waktusholat.palu

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.time.format.DateTimeFormatter

/**
 * Notifikasi tetap "Menuju Ashar • 15:03" dengan hitung mundur.
 * Hitung mundur dijalankan sistem (chronometer), jadi aplikasi tidak perlu terus berjalan;
 * notifikasi cukup diperbarui setiap masuk waktu sholat (lewat alarm yang sama dengan azan).
 */
object CountdownNotifier {
    private const val CHANNEL_ID = "countdown"
    private const val NOTIF_ID = 2
    private const val KEY = "countdown_notif"

    fun isEnabled(ctx: Context) =
        ctx.getSharedPreferences("settings", Context.MODE_PRIVATE).getBoolean(KEY, false)

    fun setEnabled(ctx: Context, enabled: Boolean) {
        ctx.getSharedPreferences("settings", Context.MODE_PRIVATE).edit().putBoolean(KEY, enabled).apply()
        AzanScheduler.scheduleNext(ctx) // juga memanggil update()
    }

    fun update(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        if (!isEnabled(context)) {
            nm.cancel(NOTIF_ID)
            return
        }
        val ctx = Lang.wrap(context)
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, ctx.getString(R.string.countdown_channel), NotificationManager.IMPORTANCE_LOW).apply {
                    setShowBadge(false)
                    setSound(null, null)
                },
            )
        }
        val city = Cities.current(ctx)
        val (prayer, time) = PrayerTimes.next(city)
        val open = PendingIntent.getActivity(
            ctx, 3, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val notif = Notification.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle(
                ctx.getString(R.string.next_prayer, ctx.getString(prayer.label), time.format(DateTimeFormatter.ofPattern("HH:mm"))),
            )
            .setContentText(ctx.getString(R.string.city_zone, city.name, city.zoneLabel))
            .setWhen(time.toInstant().toEpochMilli())
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setContentIntent(open)
            .build()
        nm.notify(NOTIF_ID, notif)
    }
}
