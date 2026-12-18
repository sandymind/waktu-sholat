package id.waktusholat.palu

import android.Manifest
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class MainActivity : LocationActivity() {
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var city: City
    private var renderedKey: String? = null
    private var exactDialogShown = false

    private lateinit var tvCity: TextView
    private lateinit var tvDate: TextView
    private lateinit var tvNext: TextView
    private lateinit var tvCountdown: TextView
    private lateinit var list: LinearLayout

    private val ticker = object : Runnable {
        override fun run() {
            refresh()
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Splash (LaunchTheme: latar hijau + ikon aplikasi) diganti tema biasa begitu layar siap
        setTheme(R.style.AppTheme)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        tvCity = findViewById(R.id.tvCity)
        tvDate = findViewById(R.id.tvDate)
        tvNext = findViewById(R.id.tvNext)
        tvCountdown = findViewById(R.id.tvCountdown)
        list = findViewById(R.id.list)

        // Ganti tema cepat: dari gelap → Light, dari terang → Dark (pilihan lain ada di Pengaturan)
        findViewById<ImageButton>(R.id.btnTheme).apply {
            setImageResource(if (isNightTheme) R.drawable.ic_theme_light else R.drawable.ic_theme_dark)
            setOnClickListener {
                ThemeMode.set(this@MainActivity, if (isNightTheme) ThemeMode.LIGHT else ThemeMode.DARK)
                recreate()
            }
        }

        findViewById<View>(R.id.btnSettings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        val swAzan = findViewById<Switch>(R.id.swAzan)
        swAzan.isChecked = AzanScheduler.isEnabled(this)
        swAzan.setOnCheckedChangeListener { _, on ->
            AzanScheduler.setEnabled(this, on)
            renderedKey = null // perbarui ikon 🔔/🔕
        }

        findViewById<Button>(R.id.btnTest).setOnClickListener {
            AzanService.play(this, null)
        }

        findViewById<Button>(R.id.btnZikir).setOnClickListener {
            startActivity(Intent(this, ZikirActivity::class.java))
        }

        findViewById<Button>(R.id.btnMosque).setOnClickListener { openNearbyMosques() }
        findViewById<Button>(R.id.btnQibla).setOnClickListener {
            startActivity(Intent(this, QiblaActivity::class.java))
        }

        val swCountdown = findViewById<Switch>(R.id.swCountdown)
        swCountdown.isChecked = CountdownNotifier.isEnabled(this)
        swCountdown.setOnCheckedChangeListener { _, on -> CountdownNotifier.setEnabled(this, on) }

        findViewById<Button>(R.id.btnExactAlarm).setOnClickListener { openExactAlarmSettings() }
        findViewById<Button>(R.id.btnGuide).setOnClickListener {
            startActivity(Intent(this, AzanGuideActivity::class.java))
        }

        requestNotificationPermission()
        AzanScheduler.scheduleNext(this)
    }

    override fun onResume() {
        super.onResume()
        AzanService.clearFinished(this) // hapus notifikasi azan yang sudah selesai (dan tanda di ikon)
        refreshCity() // lokasi mungkin baru diganti di Pengaturan
        AzanScheduler.scheduleNext(this) // izin alarm mungkin baru saja diberikan

        // Lokasi otomatis: perbarui diam-diam jika pengguna mungkin sudah berpindah kota
        if (Cities.isGpsMode(this) && System.currentTimeMillis() - Cities.gpsUpdatedAt(this) > GPS_REFRESH_MS) {
            useMyLocation(silent = true) { changed -> if (changed) refreshCity() }
        }

        val needExact = !AzanScheduler.canScheduleExact(this)
        findViewById<View>(R.id.cardExactAlarm).visibility = if (needExact) View.VISIBLE else View.GONE
        // HP pernah restart tapi jadwal azan tidak dipulihkan otomatis (mis. MIUI tanpa "Mulai otomatis")
        val missedBoot = RescheduleJobService.consumeMissedBoot(this)
        if (missedBoot && !exactDialogShown && AzanScheduler.isEnabled(this)) {
            exactDialogShown = true
            AlertDialog.Builder(this)
                .setTitle(R.string.boot_missed_title)
                .setMessage(R.string.boot_missed_desc)
                .setPositiveButton(R.string.guide_offer_yes) { _, _ ->
                    startActivity(Intent(this, AzanGuideActivity::class.java))
                }
                .setNegativeButton(R.string.later, null)
                .show()
        } else if (!exactDialogShown && shouldOfferLocation()) {
            // Pertama kali dibuka: tawarkan lokasi otomatis (bawaan Palu belum tentu lokasi pengguna)
            exactDialogShown = true
            prefs().edit().putBoolean("location_offered", true).apply()
            AlertDialog.Builder(this)
                .setTitle(R.string.location_offer_title)
                .setMessage(getString(R.string.location_offer_desc, city.name))
                .setPositiveButton(R.string.location_use) { _, _ ->
                    useMyLocation { changed -> if (changed) refreshCity() }
                }
                .setNegativeButton(R.string.later, null)
                .show()
        } else if (needExact && !exactDialogShown && AzanScheduler.isEnabled(this)) {
            exactDialogShown = true
            AlertDialog.Builder(this)
                .setTitle(R.string.exact_alarm_title)
                .setMessage(R.string.exact_alarm_dialog)
                .setPositiveButton(R.string.exact_alarm_allow) { _, _ -> openExactAlarmSettings() }
                .setNegativeButton(R.string.later, null)
                .show()
        } else if (!exactDialogShown && shouldOfferGuide()) {
            // HP dengan penghemat baterai agresif: tawarkan panduan sekali saja
            exactDialogShown = true
            getSharedPreferences("settings", MODE_PRIVATE).edit().putBoolean("guide_offered", true).apply()
            AlertDialog.Builder(this)
                .setTitle(R.string.guide_title)
                .setMessage(getString(R.string.guide_offer, Build.MANUFACTURER.replaceFirstChar { it.uppercase() }))
                .setPositiveButton(R.string.guide_offer_yes) { _, _ ->
                    startActivity(Intent(this, AzanGuideActivity::class.java))
                }
                .setNegativeButton(R.string.later, null)
                .show()
        }
        handler.post(ticker)
    }

    private fun refreshCity() {
        city = Cities.current(this)
        tvCity.text = getString(R.string.city_zone, city.displayName, city.zoneLabel)
        renderedKey = null
    }

    private fun prefs() = getSharedPreferences("settings", MODE_PRIVATE)

    private fun shouldOfferLocation(): Boolean =
        !Cities.isGpsMode(this) && !prefs().getBoolean("location_offered", false)

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(ticker)
    }

    private fun refresh() {
        val now = ZonedDateTime.now(city.zone)
        // Pilihan Default: berganti terang/gelap otomatis saat Terbit & Maghrib (dicek tiap 30 detik)
        if (now.second % 30 == 0) recreateIfThemeChanged()
        val today = now.toLocalDate()
        val (nextPrayer, nextTime) = PrayerTimes.next(city, now)

        renderList(today, nextPrayer, nextTime)

        tvNext.text = getString(R.string.next_prayer, getString(nextPrayer.label), nextTime.format(HHMM))
        val s = Duration.between(now, nextTime).seconds
        tvCountdown.text = String.format(Locale.US, "-%02d:%02d:%02d", s / 3600, s % 3600 / 60, s % 60)
    }

    private fun renderList(today: LocalDate, nextPrayer: Prayer, nextTime: ZonedDateTime) {
        val key = "${city.id}-$today-$nextPrayer"
        if (key == renderedKey) return
        renderedKey = key

        tvDate.text = today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Lang.dateLocale(this)))
        findViewById<TextView>(R.id.tvHijri).text = Hijri.format(this, today)

        list.removeAllViews()
        val inflater = LayoutInflater.from(this)
        for ((prayer, time) in PrayerTimes.forDate(today, city)) {
            val row = inflater.inflate(R.layout.item_prayer, list, false)
            val name = row.findViewById<TextView>(R.id.tvName)
            val jam = row.findViewById<TextView>(R.id.tvTime)
            name.setText(prayer.label)
            jam.text = time.format(HHMM)
            val isNext = prayer == nextPrayer && time == nextTime
            if (isNext) {
                row.setBackgroundResource(R.drawable.bg_row_active)
                name.setTypeface(null, Typeface.BOLD)
                jam.setTypeface(null, Typeface.BOLD)
            }
            val bell = row.findViewById<TextView>(R.id.tvBell)
            if (!prayer.withAzan) {
                name.alpha = 0.6f
                jam.alpha = 0.6f
            } else {
                // Ketuk untuk mengatur pengingat (tepat waktu / 5 / 10 / 15 menit sebelumnya)
                val active = AzanScheduler.isEnabled(this) && Reminders.anyOn(this, prayer)
                bell.text = if (active) "🔔" else "🔕"
                row.isClickable = true
                row.setOnClickListener { showReminderDialog(prayer, time) }
            }
            list.addView(row)
        }
    }

    /** Kotak pengaturan pengingat untuk satu waktu sholat. */
    private fun showReminderDialog(prayer: Prayer, time: ZonedDateTime) {
        val view = LayoutInflater.from(this).inflate(R.layout.dialog_reminders, null)
        view.findViewById<TextView>(R.id.tvReminderTitle).text =
            getString(R.string.reminder_dialog_header, getString(prayer.label), time.format(HHMM))
        val boxes = mapOf(0 to R.id.cb0, 5 to R.id.cb5, 10 to R.id.cb10, 15 to R.id.cb15)
        for ((offset, id) in boxes) {
            view.findViewById<CheckBox>(id).apply {
                if (offset > 0) text = getString(R.string.reminder_before, offset)
                isChecked = Reminders.isOn(this@MainActivity, prayer, offset)
                setOnCheckedChangeListener { _, on -> Reminders.set(this@MainActivity, prayer, offset, on) }
            }
        }
        if (!AzanScheduler.isEnabled(this)) view.findViewById<TextView>(R.id.tvReminderNote).setText(R.string.reminder_master_off)
        AlertDialog.Builder(this)
            .setView(view)
            .setPositiveButton(android.R.string.ok, null)
            .setOnDismissListener { renderedKey = null } // perbarui ikon 🔔/🔕
            .show()
    }

    private fun shouldOfferGuide(): Boolean =
        AzanScheduler.isEnabled(this) &&
            AzanGuideActivity.brand() != AzanGuideActivity.Brand.OTHER &&
            !AzanGuideActivity.batteryUnrestricted(this) &&
            !getSharedPreferences("settings", MODE_PRIVATE).getBoolean("guide_offered", false)

    /** Buka aplikasi peta untuk mencari masjid di sekitar pengguna (tanpa izin lokasi di aplikasi ini). */
    private fun openNearbyMosques() {
        val query = Uri.encode(getString(R.string.mosque_query))
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$query")))
        } catch (e: Exception) {
            // Tidak ada aplikasi peta: buka Google Maps di browser
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/search/$query")))
        }
    }

    /** Membuka halaman "Alarm & pengingat" untuk aplikasi ini (Android 12+). */
    private fun openExactAlarmSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName")))
        }
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
    }

    companion object {
        private val HHMM = DateTimeFormatter.ofPattern("HH:mm")
        /** Lokasi otomatis dibaca ulang paling sering tiap 15 menit. */
        private const val GPS_REFRESH_MS = 15 * 60_000L
    }
}
