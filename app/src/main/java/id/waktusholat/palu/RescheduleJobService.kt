package id.waktusholat.palu

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.os.SystemClock
import android.provider.Settings

/**
 * Penjaga jadwal: tugas berkala yang disimpan sistem (tetap ada setelah HP restart) untuk memasang ulang
 * alarm azan. Cadangan bila sinyal "HP selesai menyala" diblokir (mis. MIUI tanpa izin Mulai otomatis).
 */
class RescheduleJobService : JobService() {
    companion object {
        private const val JOB_ID = 42
        private const val INTERVAL_MS = 60 * 60_000L // ± setiap jam (Android bisa menggeser)

        fun ensureScheduled(ctx: Context) {
            val js = ctx.getSystemService(JobScheduler::class.java)
            if (js.getPendingJob(JOB_ID) != null) return
            js.schedule(
                JobInfo.Builder(JOB_ID, ComponentName(ctx, RescheduleJobService::class.java))
                    .setPeriodic(INTERVAL_MS)
                    .setPersisted(true) // butuh RECEIVE_BOOT_COMPLETED
                    .build(),
            )
        }

        // ---- Deteksi: HP restart tapi jadwal tidak dipulihkan otomatis ----

        private fun bootCount(ctx: Context): Int =
            Settings.Global.getInt(ctx.contentResolver, Settings.Global.BOOT_COUNT, -1)

        private fun prefs(ctx: Context) = ctx.getSharedPreferences("settings", Context.MODE_PRIVATE)

        /** Dipanggil dari jalur latar belakang (sinyal boot / tugas ini): jadwal sudah dipulihkan untuk boot ini. */
        fun markBootHandled(ctx: Context) {
            // Simpan hanya pemulihan PERTAMA di boot ini (yang menentukan apakah pulih otomatis atau tidak)
            if (prefs(ctx).getInt("boot_handled", -1) == bootCount(ctx)) return
            prefs(ctx).edit()
                .putInt("boot_handled", bootCount(ctx))
                .putLong("boot_handled_at", SystemClock.elapsedRealtime())
                .apply()
        }

        /**
         * true jika sejak HP terakhir menyala, jadwal azan TIDAK dipulihkan otomatis di latar belakang,
         * melainkan baru pulih saat pengguna membuka aplikasi. Dicek sekali per boot.
         */
        fun consumeMissedBoot(ctx: Context): Boolean {
            val current = bootCount(ctx)
            if (current < 0) return false
            val p = prefs(ctx)
            val firstCheck = !p.contains("boot_checked")
            if (p.getInt("boot_checked", -1) == current) return false // boot ini sudah dicek
            p.edit().putInt("boot_checked", current).apply()
            if (firstCheck) return false // baru dipasang / baru update: belum ada pembanding

            val handledBoot = p.getInt("boot_handled", -1)
            if (handledBoot < current) return true // tidak ada yang memulihkan sejak HP menyala

            // Sudah dipulihkan di boot ini, tapi apakah baru terjadi karena aplikasi dibuka?
            // (penjaga jadwal langsung berjalan begitu proses aplikasi dimulai)
            val now = SystemClock.elapsedRealtime()
            val processStart = App.startedAt
            val handledAt = p.getLong("boot_handled_at", 0)
            return now - processStart < 30_000 && handledAt >= processStart
        }
    }

    override fun onStartJob(params: JobParameters?): Boolean {
        AzanScheduler.scheduleNext(this)
        markBootHandled(this)
        return false
    }

    override fun onStopJob(params: JobParameters?): Boolean = true
}
