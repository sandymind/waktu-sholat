package id.waktusholat.palu

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.PowerManager

/** Pilihan suara (azan / alarm bawaan HP) dan volumenya, plus pemutar yang dipakai notifikasi & pratinjau. */
object AzanSound {
    const val AZAN = "azan"
    const val ALARM = "alarm"

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun choice(ctx: Context): String = prefs(ctx).getString("sound", AZAN) ?: AZAN
    fun setChoice(ctx: Context, value: String) = prefs(ctx).edit().putString("sound", value).apply()

    /** Volume 0–100, relatif terhadap volume alarm HP. */
    fun volume(ctx: Context): Int = prefs(ctx).getInt("volume", 80)
    fun setVolume(ctx: Context, value: Int) = prefs(ctx).edit().putInt("volume", value).apply()

    /** Skala kuadrat supaya perubahan volume terasa rata di telinga. */
    fun gain(volume: Int): Float = (volume / 100f).let { it * it }

    /** Azan Subuh khusus ("Ash-shalātu khairum minan naum") untuk waktu Subuh; bawaan aktif. */
    fun subuhSpecial(ctx: Context): Boolean = prefs(ctx).getBoolean("azan_subuh", true)
    fun setSubuhSpecial(ctx: Context, on: Boolean) = prefs(ctx).edit().putBoolean("azan_subuh", on).apply()

    /** File azan: res/raw/azan.mp3, atau res/raw/azan_subuh.mp3 untuk Subuh. */
    private fun azanUri(ctx: Context, subuh: Boolean): Uri =
        Uri.parse("android.resource://${ctx.packageName}/${if (subuh) R.raw.azan_subuh else R.raw.azan}")

    private fun alarmUri(): Uri? =
        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)

    /**
     * Mulai memutar suara pilihan. Azan diputar sekali; alarm bawaan diulang terus
     * (pemanggil yang menghentikannya). Mengembalikan null kalau gagal diputar.
     * [prayer] = waktu sholat (Subuh memakai azan Subuh jika diaktifkan); [forceSubuh] untuk pratinjau.
     */
    fun start(ctx: Context, prayer: Prayer? = null, forceSubuh: Boolean = false, onDone: () -> Unit): MediaPlayer? {
        val subuh = forceSubuh || (prayer == Prayer.SUBUH && subuhSpecial(ctx))
        val azan = if (choice(ctx) == AZAN) azanUri(ctx, subuh) else null
        val uri = azan ?: alarmUri() ?: return null
        val mp = MediaPlayer()
        return try {
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build(),
            )
            mp.setWakeMode(ctx, PowerManager.PARTIAL_WAKE_LOCK)
            mp.setDataSource(ctx, uri)
            mp.isLooping = azan == null
            gain(volume(ctx)).let { mp.setVolume(it, it) }
            mp.setOnCompletionListener { onDone() }
            mp.prepare()
            mp.start()
            mp
        } catch (e: Exception) {
            mp.release()
            null
        }
    }
}
