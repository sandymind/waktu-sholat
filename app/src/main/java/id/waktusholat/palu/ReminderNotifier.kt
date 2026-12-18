package id.waktusholat.palu

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.time.Instant
import java.time.format.DateTimeFormatter

/** Notifikasi pengingat sebelum waktu sholat ("Ashar 10 menit lagi"), dengan bunyi notifikasi biasa. */
object ReminderNotifier {
    private const val CHANNEL_ID = "reminder"
    private const val NOTIF_ID = 3

    fun show(context: Context, prayer: Prayer, offsetMin: Int, prayerTime: Long) {
        val ctx = Lang.wrap(context)
        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, ctx.getString(R.string.reminder_channel), NotificationManager.IMPORTANCE_HIGH).apply {
                    description = ctx.getString(R.string.reminder_channel_desc)
                    setShowBadge(false)
                },
            )
        }
        val city = Cities.current(ctx)
        val name = ctx.getString(prayer.label)
        val jam = Instant.ofEpochMilli(prayerTime).atZone(city.zone).format(DateTimeFormatter.ofPattern("HH:mm"))
        val open = PendingIntent.getActivity(ctx, 5, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val notif = Notification.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle(ctx.getString(R.string.reminder_title, name, offsetMin))
            .setContentText(ctx.getString(R.string.reminder_text, name, jam, city.zoneLabel))
            .setCategory(Notification.CATEGORY_REMINDER)
            .setContentIntent(open)
            .setAutoCancel(true)
            // Hilang sendiri saat waktu sholat tiba (digantikan notifikasi azan)
            .setTimeoutAfter(offsetMin * 60_000L)
            .build()
        nm.notify(NOTIF_ID, notif)
    }
}
