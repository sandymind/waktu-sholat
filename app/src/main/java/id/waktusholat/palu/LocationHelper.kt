package id.waktusholat.palu

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Handler
import android.os.Looper

/**
 * Membaca lokasi perkiraan (izin ACCESS_COARSE_LOCATION) sekali saja, hanya saat aplikasi dipakai.
 * Lokasi hanya diproses di HP untuk menghitung jadwal & arah kiblat, tidak dikirim ke mana pun.
 */
object LocationHelper {
    private const val TIMEOUT_MS = 20_000L
    private const val FRESH_MS = 30 * 60_000L // lokasi terakhir ≤ 30 menit dianggap masih baru

    fun hasPermission(ctx: Context): Boolean =
        ctx.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ctx.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

    /** Apakah layanan lokasi HP (GPS/jaringan) sedang aktif. */
    fun isEnabled(ctx: Context): Boolean {
        val lm = ctx.getSystemService(LocationManager::class.java)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) lm.isLocationEnabled
        else lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) || lm.isProviderEnabled(LocationManager.GPS_PROVIDER)
    }

    /**
     * Ambil lokasi; [callback] dipanggil sekali di thread utama (null jika gagal).
     * Izin sudah dicek di awal dan SecurityException ditangani, jadi peringatan lint bisa diabaikan.
     */
    @SuppressLint("MissingPermission")
    fun fetch(ctx: Context, callback: (Location?) -> Unit) {
        if (!hasPermission(ctx)) return callback(null)
        val lm = ctx.getSystemService(LocationManager::class.java)
        val providers = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) add(LocationManager.FUSED_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
            // GPS hanya boleh dipakai dengan izin lokasi presisi; dengan izin perkiraan pakai fused/jaringan
            if (ctx.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                add(LocationManager.GPS_PROVIDER)
            }
        }.filter { runCatching { lm.isProviderEnabled(it) }.getOrDefault(false) }

        val last = providers.mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.time }
        if (last != null && System.currentTimeMillis() - last.time < FRESH_MS) return callback(last)
        val provider = providers.firstOrNull() ?: return callback(last)

        val handler = Handler(Looper.getMainLooper())
        var done = false
        fun finish(loc: Location?) {
            if (done) return
            done = true
            callback(loc ?: last)
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                lm.getCurrentLocation(provider, null, ctx.mainExecutor) { finish(it) }
            } else {
                val listener = object : LocationListener {
                    override fun onLocationChanged(location: Location) = finish(location)
                    @Deprecated("Deprecated in Java")
                    override fun onStatusChanged(p: String?, s: Int, e: android.os.Bundle?) {}
                    override fun onProviderEnabled(p: String) {}
                    override fun onProviderDisabled(p: String) {}
                }
                @Suppress("DEPRECATION")
                lm.requestSingleUpdate(provider, listener, Looper.getMainLooper())
                handler.postDelayed({ lm.removeUpdates(listener) }, TIMEOUT_MS)
            }
        } catch (e: SecurityException) {
            finish(null)
        }
        handler.postDelayed({ finish(null) }, TIMEOUT_MS)
    }
}
