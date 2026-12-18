package id.waktusholat.palu

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** Getar langsung lewat motor getar, tidak bergantung pada setelan "getar sentuh" sistem. */
class Haptics(ctx: Context) {
    private val prefs = ctx.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        ctx.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        ctx.getSystemService(Vibrator::class.java)
    }

    var enabled: Boolean
        get() = prefs.getBoolean("vibrate", true)
        set(value) = prefs.edit().putBoolean("vibrate", value).apply()

    /** false di perangkat tanpa motor getar (mis. kebanyakan tablet). */
    val available: Boolean get() = vibrator?.hasVibrator() == true

    /** Getar singkat tiap ketukan. */
    fun tap() = vibrate(VibrationEffect.createOneShot(35, VibrationEffect.DEFAULT_AMPLITUDE))

    /** Getar panjang dua kali saat target tercapai (mis. tiap 33). */
    fun milestone() = vibrate(VibrationEffect.createWaveform(longArrayOf(0, 300, 120, 300), -1))

    private fun vibrate(effect: VibrationEffect) {
        if (!enabled) return
        vibrator?.takeIf { it.hasVibrator() }?.vibrate(effect)
    }
}
