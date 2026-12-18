package id.waktusholat.palu

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import java.time.Instant
import java.time.format.DateTimeFormatter

/** Memutar suara azan/alarm sambil menampilkan notifikasi waktu sholat dengan tombol "Hentikan azan". */
class AzanService : Service() {
    companion object {
        private const val ACTION_PLAY = "play"
        private const val ACTION_STOP = "stop"
        private const val EXTRA_PRAYER = "prayer"
        private const val EXTRA_TIME = "time"
        // v3: tanpa tanda (badge) di ikon aplikasi. Setelan channel tidak bisa diubah, jadi pakai ID baru.
        private const val CHANNEL_ID = "azan_v3"
        private const val FALLBACK_CHANNEL_ID = "azan_fallback_v2"
        private val OLD_CHANNELS = listOf("azan_custom", "azan_default", "azan_v2", "azan_fallback")
        private const val NOTIF_ID = 1
        /** Alarm bawaan diulang, jadi dibatasi maksimal 1 menit. */
        private const val MAX_ALARM_MS = 60_000L

        /**
         * Putar azan. [prayer] null = tombol "Tes suara azan" (notifikasi tidak menyebut nama sholat).
         * [scheduledAt] = jam sholat yang dijadwalkan (bukan jam alarm berbunyi).
         */
        fun play(ctx: Context, prayer: Prayer?, scheduledAt: Long = System.currentTimeMillis()) {
            val intent = Intent(ctx, AzanService::class.java)
                .setAction(ACTION_PLAY)
                .putExtra(EXTRA_TIME, scheduledAt)
            prayer?.let { intent.putExtra(EXTRA_PRAYER, it.name) }
            try {
                ctx.startForegroundService(intent)
            } catch (e: IllegalStateException) {
                // Android menolak memutar dari latar belakang: tetap beri tahu dengan suara alarm
                showFallback(Lang.wrap(ctx), prayer, scheduledAt)
            }
        }

        /** Hapus notifikasi azan yang sudah selesai berbunyi (dipanggil saat aplikasi dibuka). */
        fun clearFinished(ctx: Context) {
            val nm = ctx.getSystemService(NotificationManager::class.java)
            val finished = nm.activeNotifications.any {
                it.id == NOTIF_ID && it.notification.flags and Notification.FLAG_ONGOING_EVENT == 0
            }
            if (finished) nm.cancel(NOTIF_ID)
        }

        private fun createChannels(ctx: Context) {
            val nm = ctx.getSystemService(NotificationManager::class.java)
            OLD_CHANNELS.forEach { nm.deleteNotificationChannel(it) }
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(CHANNEL_ID, ctx.getString(R.string.channel_name), NotificationManager.IMPORTANCE_HIGH).apply {
                        description = ctx.getString(R.string.channel_desc)
                        setSound(null, null) // suara diputar oleh service ini
                        enableVibration(true)
                        setShowBadge(false)
                    },
                )
            }
            if (nm.getNotificationChannel(FALLBACK_CHANNEL_ID) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(FALLBACK_CHANNEL_ID, ctx.getString(R.string.channel_name), NotificationManager.IMPORTANCE_HIGH).apply {
                        description = ctx.getString(R.string.channel_desc)
                        setSound(
                            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
                            AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build(),
                        )
                        setShowBadge(false)
                    },
                )
            }
        }

        private fun showFallback(ctx: Context, prayer: Prayer?, scheduledAt: Long) {
            createChannels(ctx)
            ctx.getSystemService(NotificationManager::class.java).notify(
                NOTIF_ID,
                notificationBuilder(ctx, FALLBACK_CHANNEL_ID, prayer, scheduledAt).setAutoCancel(true).build(),
            )
        }

        /** Isi notifikasi waktu sholat, dipakai oleh service maupun notifikasi cadangan. */
        private fun notificationBuilder(ctx: Context, channelId: String, prayer: Prayer?, scheduledAt: Long): Notification.Builder {
            val city = Cities.current(ctx)
            val open = PendingIntent.getActivity(
                ctx, 0, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
            )
            val builder = Notification.Builder(ctx, channelId)
                .setSmallIcon(R.drawable.ic_notif)
                .setCategory(Notification.CATEGORY_ALARM)
                .setContentIntent(open)
            if (prayer == null) {
                builder.setContentTitle(ctx.getString(R.string.test_notif_title))
                    .setContentText(ctx.getString(R.string.test_notif_text))
            } else {
                val name = ctx.getString(prayer.label)
                val jam = Instant.ofEpochMilli(scheduledAt).atZone(city.zone).format(DateTimeFormatter.ofPattern("HH:mm"))
                builder.setContentTitle(ctx.getString(R.string.notif_title, name, jam, city.zoneLabel))
                    .setContentText(ctx.getString(R.string.notif_text, name, city.name))
            }
            return builder
        }

        private fun stopIntent(ctx: Context): PendingIntent = PendingIntent.getService(
            ctx, 1, Intent(ctx, AzanService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private val handler = Handler(Looper.getMainLooper())
    private val timeout = Runnable { finishPlayback() }
    private var player: MediaPlayer? = null
    private var prayer: Prayer? = null
    private var scheduledAt: Long = 0

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(Lang.wrap(newBase))
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action != ACTION_PLAY) {
            // Tombol "Hentikan azan" atau notifikasi digeser
            releasePlayer()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        prayer = intent.getStringExtra(EXTRA_PRAYER)?.let { runCatching { Prayer.valueOf(it) }.getOrNull() }
        scheduledAt = intent.getLongExtra(EXTRA_TIME, System.currentTimeMillis())
        createChannels(this)

        val notif = buildNotification(playing = true)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
            } else {
                startForeground(NOTIF_ID, notif)
            }
        } catch (e: RuntimeException) {
            // Mis. dibatasi sistem di latar belakang: tampilkan notifikasi cadangan bersuara alarm
            showFallback(this, prayer, scheduledAt)
            stopSelf()
            return START_NOT_STICKY
        }

        releasePlayer()
        player = AzanSound.start(this, prayer) { finishPlayback() }
        if (player == null) {
            finishPlayback()
        } else if (player?.isLooping == true) {
            handler.postDelayed(timeout, MAX_ALARM_MS)
        }
        return START_NOT_STICKY
    }

    /** Suara selesai: notifikasi tetap tampil (bisa digeser), service berhenti. */
    private fun finishPlayback() {
        releasePlayer()
        stopForeground(STOP_FOREGROUND_DETACH)
        getSystemService(NotificationManager::class.java).notify(NOTIF_ID, buildNotification(playing = false))
        stopSelf()
    }

    private fun releasePlayer() {
        handler.removeCallbacks(timeout)
        player?.run { runCatching { stop() }; release() }
        player = null
    }

    override fun onDestroy() {
        releasePlayer()
        super.onDestroy()
    }

    private fun buildNotification(playing: Boolean): Notification {
        val builder = notificationBuilder(this, CHANNEL_ID, prayer, scheduledAt)
            .setDeleteIntent(stopIntent(this))
        if (playing) {
            builder.setOngoing(true).addAction(
                Notification.Action.Builder(null, getString(R.string.stop_azan), stopIntent(this)).build(),
            )
        } else {
            builder.setAutoCancel(true).setOnlyAlertOnce(true)
        }
        return builder.build()
    }
}
