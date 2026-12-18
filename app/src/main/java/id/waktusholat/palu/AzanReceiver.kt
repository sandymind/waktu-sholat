package id.waktusholat.palu

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class AzanReceiver : BroadcastReceiver() {
    companion object {
        const val ACTION_AZAN = "id.waktusholat.palu.AZAN"
        const val ACTION_TEST = "id.waktusholat.palu.AZAN_TEST"
        const val EXTRA_PRAYER = "prayer"
        const val EXTRA_TIME = "time"
        const val EXTRA_OFFSET = "offset"
        private val BOOT_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            "android.intent.action.QUICKBOOT_POWERON",
            "com.htc.intent.action.QUICKBOOT_POWERON",
        )
    }

    override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.action == ACTION_TEST) {
            AzanScheduler.recordTestFired(ctx)
            AzanService.play(ctx, null, intent.getLongExtra(EXTRA_TIME, System.currentTimeMillis()))
            return
        }
        if (intent.action == ACTION_AZAN) {
            val prayer = intent.getStringExtra(EXTRA_PRAYER)?.let { runCatching { Prayer.valueOf(it) }.getOrNull() }
            // Alarm juga dipakai untuk hitung mundur & widget: azan/pengingat hanya jika diaktifkan
            val offset = intent.getIntExtra(EXTRA_OFFSET, 0)
            val scheduledAt = intent.getLongExtra(EXTRA_TIME, System.currentTimeMillis())
            if (prayer != null && AzanScheduler.isEnabled(ctx)) {
                if (offset > 0) {
                    if (Reminders.isOn(ctx, prayer, offset)) ReminderNotifier.show(ctx, prayer, offset, scheduledAt)
                } else if (Reminders.isOn(ctx, prayer, 0)) {
                    AzanScheduler.recordFired(ctx, prayer, scheduledAt)
                    AzanService.play(ctx, prayer, scheduledAt)
                }
            }
        }
        // Untuk alarm azan, boot, ganti jam/zona waktu, izin alarm berubah, atau update aplikasi:
        // jadwalkan azan berikutnya
        AzanScheduler.scheduleNext(ctx)
        if (intent.action in BOOT_ACTIONS) RescheduleJobService.markBootHandled(ctx)
    }
}
