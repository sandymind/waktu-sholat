package id.waktusholat.palu

import android.Manifest
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import android.widget.Toast

/** Halaman yang bisa memakai lokasi otomatis: minta izin → cek GPS aktif → baca lokasi → simpan. */
abstract class LocationActivity : BaseActivity() {
    private companion object {
        const val REQ_LOCATION = 100
    }

    private var pending: ((Boolean) -> Unit)? = null
    private var silent = false

    /**
     * Pakai lokasi saat ini sebagai lokasi jadwal. [onDone] menerima true jika lokasi berhasil diperbarui.
     * [silent] = pembaruan otomatis saat aplikasi dibuka: tanpa dialog/toast dan tanpa meminta izin.
     */
    protected fun useMyLocation(silent: Boolean = false, onDone: (Boolean) -> Unit = {}) {
        this.silent = silent
        if (!LocationHelper.hasPermission(this)) {
            if (silent) return onDone(false)
            pending = onDone
            // Pengguna bisa memilih "Perkiraan" atau "Presisi" (Android 12+); presisi memungkinkan GPS
            requestPermissions(
                arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION),
                REQ_LOCATION,
            )
            return
        }
        if (!LocationHelper.isEnabled(this)) {
            if (!silent) {
                AlertDialog.Builder(this)
                    .setTitle(R.string.location_off_title)
                    .setMessage(R.string.location_off_desc)
                    .setPositiveButton(R.string.guide_open_setting) { _, _ ->
                        startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                    }
                    .setNegativeButton(R.string.later, null)
                    .show()
            }
            return onDone(false)
        }
        if (!silent) Toast.makeText(this, R.string.location_searching, Toast.LENGTH_SHORT).show()
        LocationHelper.fetch(this) { loc ->
            when {
                isFinishing || isDestroyed -> Unit
                loc == null -> {
                    if (!silent) Toast.makeText(this, R.string.location_failed, Toast.LENGTH_LONG).show()
                    onDone(false)
                }
                !Cities.setGps(this, loc.latitude, loc.longitude) -> {
                    if (!silent) Toast.makeText(this, R.string.location_outside, Toast.LENGTH_LONG).show()
                    onDone(false)
                }
                else -> {
                    if (!silent) {
                        val city = Cities.current(this)
                        Toast.makeText(this, getString(R.string.location_set, city.name), Toast.LENGTH_SHORT).show()
                    }
                    onDone(true)
                }
            }
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, results: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, results)
        if (requestCode != REQ_LOCATION) return
        val callback = pending ?: return
        pending = null
        if (results.any { it == PackageManager.PERMISSION_GRANTED }) {
            useMyLocation(silent, callback)
        } else {
            Toast.makeText(this, R.string.location_denied, Toast.LENGTH_LONG).show()
            callback(false)
        }
    }
}
