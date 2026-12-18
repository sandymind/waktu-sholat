package id.waktusholat.palu

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.widget.RemoteViews
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/**
 * Widget layar utama: sholat berikutnya + hitung mundur + jadwal 5 waktu.
 * Diperbarui setiap masuk waktu sholat (lewat alarm yang sama dengan azan); hitung mundur dijalankan sistem.
 * Catatan: di HP tertentu (mis. Infinix/Tecno XOS), aplikasi dengan widget terpasang tidak dibekukan
 * oleh sistem, sehingga alarm azan tetap sampai tepat waktu.
 */
class PrayerWidget : AppWidgetProvider() {

    override fun onUpdate(ctx: Context, manager: AppWidgetManager, ids: IntArray) {
        update(ctx)
    }

    override fun onEnabled(ctx: Context) {
        // Widget pertama dipasang: pastikan alarm berjalan walau azan & hitung mundur dimatikan
        AzanScheduler.scheduleNext(ctx)
    }

    companion object {
        private val HHMM = DateTimeFormatter.ofPattern("HH:mm")

        private val COLUMNS = listOf(
            Triple(Prayer.SUBUH, R.id.wSubuh, R.id.wSubuhTime),
            Triple(Prayer.DZUHUR, R.id.wDzuhur, R.id.wDzuhurTime),
            Triple(Prayer.ASHAR, R.id.wAshar, R.id.wAsharTime),
            Triple(Prayer.MAGHRIB, R.id.wMaghrib, R.id.wMaghribTime),
            Triple(Prayer.ISYA, R.id.wIsya, R.id.wIsyaTime),
        )
        private val CELLS = mapOf(
            Prayer.SUBUH to R.id.wCellSubuh, Prayer.DZUHUR to R.id.wCellDzuhur, Prayer.ASHAR to R.id.wCellAshar,
            Prayer.MAGHRIB to R.id.wCellMaghrib, Prayer.ISYA to R.id.wCellIsya,
        )

        private fun ids(ctx: Context): IntArray =
            AppWidgetManager.getInstance(ctx).getAppWidgetIds(ComponentName(ctx, PrayerWidget::class.java))

        fun hasWidgets(ctx: Context): Boolean = ids(ctx).isNotEmpty()

        /** Minta launcher memasang widget (muncul dialog "Tambahkan ke layar utama"). */
        fun requestPin(ctx: Context): Boolean {
            val manager = AppWidgetManager.getInstance(ctx)
            if (!manager.isRequestPinAppWidgetSupported) return false
            return manager.requestPinAppWidget(ComponentName(ctx, PrayerWidget::class.java), null, null)
        }

        fun update(context: Context) {
            val ids = ids(context)
            if (ids.isEmpty()) return
            val ctx = Lang.wrap(context)
            val city = Cities.current(ctx)
            val now = ZonedDateTime.now(city.zone)
            val (nextPrayer, nextTime) = PrayerTimes.next(city, now)
            val times = PrayerTimes.forDate(nextTime.toLocalDate(), city)

            val views = RemoteViews(ctx.packageName, R.layout.widget_prayer)
            views.setTextViewText(R.id.wCity, ctx.getString(R.string.city_zone, city.displayName, city.zoneLabel))
            views.setTextViewText(
                R.id.wNext,
                ctx.getString(R.string.widget_next, ctx.getString(nextPrayer.label), nextTime.format(HHMM)),
            )
            val remaining = nextTime.toInstant().toEpochMilli() - System.currentTimeMillis()
            views.setChronometer(R.id.wCountdown, SystemClock.elapsedRealtime() + remaining, null, true)
            views.setChronometerCountDown(R.id.wCountdown, true)

            for ((prayer, nameId, timeId) in COLUMNS) {
                views.setTextViewText(nameId, ctx.getString(prayer.label))
                views.setTextViewText(timeId, times.getValue(prayer).format(HHMM))
                views.setInt(
                    CELLS.getValue(prayer), "setBackgroundResource",
                    if (prayer == nextPrayer) R.drawable.widget_cell_active else 0,
                )
            }

            val open = PendingIntent.getActivity(
                ctx, 4, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.wRoot, open)
            AppWidgetManager.getInstance(ctx).updateAppWidget(ids, views)
        }
    }
}
