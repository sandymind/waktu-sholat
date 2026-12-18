package id.waktusholat.palu

import android.app.NotificationChannel
import android.app.NotificationManager
import android.util.Log
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/**
 * PROTOTIPE (hanya build debug): membuktikan push FCM bisa membangunkan aplikasi yang dibekukan
 * sistem HP (mis. Hiber di Infinix/Tecno) saat layar mati.
 *
 * - Pesan uji dari Firebase Console (notification) → ditampilkan oleh Firebase di channel "push_test".
 * - Pesan data {"type":"azan"} → langsung memutar azan uji (untuk tahap berikutnya dengan server).
 */
class PushPrototypeService : FirebaseMessagingService() {
    companion object {
        const val TAG = "WaktuSholatPush"
        const val CHANNEL = "push_test"
    }

    override fun onCreate() {
        super.onCreate()
        // Channel prioritas tinggi agar notifikasi uji berbunyi & bisa menyalakan layar
        val nm = getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, "Tes push", NotificationManager.IMPORTANCE_HIGH),
            )
        }
    }

    override fun onNewToken(token: String) {
        Log.i(TAG, "FCM token: $token")
    }

    override fun onMessageReceived(message: RemoteMessage) {
        Log.i(TAG, "Pesan diterima: data=${message.data} notification=${message.notification?.title}")
        AzanScheduler.recordTestFired(this)
        if (message.data["type"] == "azan" || message.notification != null) {
            // Nama sholat dari server (mis. "ASHAR"); kosong = azan uji
            val prayer = message.data["prayer"]?.let { runCatching { Prayer.valueOf(it) }.getOrNull() }
            AzanService.play(this, prayer)
        }
    }
}
