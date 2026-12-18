package id.waktusholat.palu

import android.app.Application
import android.os.SystemClock

class App : Application() {
    companion object {
        /**
         * Kapan aplikasi mulai berjalan di proses ini. Dipakai untuk membedakan pemulihan jadwal yang
         * terjadi otomatis di latar belakang dengan yang baru terjadi karena pengguna membuka aplikasi.
         * (Process.getStartElapsedRealtime() tidak bisa dipakai: sistem sering menyiapkan proses jauh lebih awal.)
         */
        var startedAt = 0L
            private set
    }

    override fun onCreate() {
        super.onCreate()
        startedAt = SystemClock.elapsedRealtime()
        Corrections.load(this) // sebelum jadwal apa pun dihitung (juga saat proses dibangunkan alarm)
    }
}
