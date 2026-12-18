package id.waktusholat.palu

import android.app.AlertDialog
import android.content.Intent
import android.media.MediaPlayer
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import java.time.Instant
import java.time.format.DateTimeFormatter

class SettingsActivity : BaseActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }

        setupSound()

        findViewById<View>(R.id.rowAbout).setOnClickListener {
            startActivity(Intent(this, AboutActivity::class.java))
        }

        // Bahasa
        val group = findViewById<RadioGroup>(R.id.langGroup)
        val current = Lang.get(this)
        Lang.OPTIONS.forEachIndexed { i, (code, label) ->
            val rb = RadioButton(this).apply {
                id = View.generateViewId()
                text = label
                textSize = 16f
                setTextColor(getColor(R.color.text))
                setPadding(paddingLeft, 16, paddingRight, 16)
                isChecked = code == current
            }
            group.addView(rb)
            rb.setOnCheckedChangeListener { _, checked ->
                if (checked && Lang.get(this) != code) {
                    Lang.set(this, code)
                    recreate()
                }
            }
        }

        // Tema: Default (siang/malam), System, Light, Dark
        val themeGroup = findViewById<RadioGroup>(R.id.themeGroup)
        val currentTheme = ThemeMode.get(this)
        for (mode in ThemeMode.entries) {
            val rb = RadioButton(this).apply {
                id = View.generateViewId()
                setText(mode.label)
                textSize = 16f
                setTextColor(getColor(R.color.text))
                setPadding(paddingLeft, 16, paddingRight, 16)
                isChecked = mode == currentTheme
            }
            themeGroup.addView(rb)
            rb.setOnCheckedChangeListener { _, checked ->
                if (checked && ThemeMode.get(this) != mode) {
                    ThemeMode.set(this, mode)
                    recreate()
                }
            }
        }

        // Lokasi: pilih dari 514 kabupaten/kota di halaman tersendiri
        findViewById<View>(R.id.rowCity).setOnClickListener {
            startActivity(Intent(this, CityPickerActivity::class.java))
        }

        findViewById<View>(R.id.rowCorrection).setOnClickListener { showCorrections() }
    }

    /** Ringkasan koreksi aktif, mis. "Subuh +2 mnt • Hijriah -1 hari". */
    private fun renderCorrectionSummary() {
        val parts = Corrections.PRAYERS.mapNotNull { p ->
            Corrections.minutes(this, p).takeIf { it != 0 }?.let { "${getString(p.label)} ${getString(R.string.correction_minutes, it)}" }
        } + listOfNotNull(
            Corrections.hijriDays(this).takeIf { it != 0 }?.let { "${getString(R.string.correction_hijri)} ${getString(R.string.correction_days, it)}" },
        )
        findViewById<TextView>(R.id.tvCorrectionSummary).text =
            if (parts.isEmpty()) getString(R.string.correction_none) else parts.joinToString(" • ")
    }

    /** Dialog berisi baris − nilai + untuk tiap waktu sholat dan tanggal Hijriah. */
    private fun showCorrections() {
        val dp = resources.displayMetrics.density
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((24 * dp).toInt(), (8 * dp).toInt(), (24 * dp).toInt(), 0)
        }
        val refreshers = mutableListOf<() -> Unit>()
        fun addRow(label: String, get: () -> Int, set: (Int) -> Unit, max: Int, format: Int) {
            val value = TextView(this).apply {
                gravity = Gravity.CENTER
                textSize = 16f
                setTextColor(getColor(R.color.text))
                minWidth = (84 * dp).toInt()
            }
            fun refresh() {
                val v = get()
                value.text = if (v == 0) "0" else getString(format, v)
                value.setTypeface(null, if (v == 0) android.graphics.Typeface.NORMAL else android.graphics.Typeface.BOLD)
            }
            fun stepper(text: String, desc: Int, delta: Int) = TextView(this).apply {
                this.text = text
                contentDescription = "${getString(desc)} $label"
                gravity = Gravity.CENTER
                textSize = 22f
                setTextColor(getColor(R.color.accent_text))
                setBackgroundResource(R.drawable.bg_chip)
                layoutParams = LinearLayout.LayoutParams((48 * dp).toInt(), (48 * dp).toInt())
                setOnClickListener {
                    set((get() + delta).coerceIn(-max, max))
                    refresh()
                }
            }
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, (6 * dp).toInt(), 0, (6 * dp).toInt())
                addView(TextView(this@SettingsActivity).apply {
                    this.text = label
                    textSize = 16f
                    setTextColor(getColor(R.color.text))
                }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
                addView(stepper("−", R.string.correction_decrease, -1))
                addView(value)
                addView(stepper("+", R.string.correction_increase, 1))
            }
            refresh()
            refreshers += ::refresh
            box.addView(row)
        }
        for (p in Corrections.PRAYERS) {
            addRow(getString(p.label), { Corrections.minutes(this, p) }, { Corrections.setMinutes(this, p, it) }, Corrections.MAX_MINUTES, R.string.correction_minutes)
        }
        addRow(getString(R.string.correction_hijri), { Corrections.hijriDays(this) }, { Corrections.setHijriDays(this, it) }, Corrections.MAX_HIJRI_DAYS, R.string.correction_days)
        box.addView(TextView(this).apply {
            setText(R.string.correction_dialog_note)
            textSize = 12f
            setTextColor(getColor(R.color.text_muted))
            setPadding(0, (8 * dp).toInt(), 0, 0)
        })

        val dlg = AlertDialog.Builder(this)
            .setTitle(R.string.correction_dialog_title)
            .setView(box)
            .setPositiveButton(R.string.zikir_info_close, null)
            .setNeutralButton(R.string.correction_reset, null)
            .setOnDismissListener {
                // Jadwal, alarm, notifikasi hitung mundur dan widget ikut waktu yang baru
                AzanScheduler.scheduleNext(this)
                renderCorrectionSummary()
            }
            .create()
        dlg.show()
        dlg.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
            Corrections.reset(this)
            refreshers.forEach { it() }
        }
    }

    private fun setupSound() {
        findViewById<RadioButton>(
            if (AzanSound.choice(this) == AzanSound.ALARM) R.id.rbAlarm else R.id.rbAzan,
        ).isChecked = true
        findViewById<RadioGroup>(R.id.soundGroup).setOnCheckedChangeListener { _, id ->
            AzanSound.setChoice(this, if (id == R.id.rbAlarm) AzanSound.ALARM else AzanSound.AZAN)
            if (preview != null) startPreview() // langsung dengarkan suara yang baru dipilih
        }

        val tvVolume = findViewById<TextView>(R.id.tvVolume)
        val seek = findViewById<SeekBar>(R.id.seekVolume)
        seek.progress = AzanSound.volume(this)
        tvVolume.text = "${seek.progress}%"
        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar, value: Int, fromUser: Boolean) {
                tvVolume.text = "$value%"
                AzanSound.setVolume(this@SettingsActivity, value)
                AzanSound.gain(value).let { preview?.setVolume(it, it) }
            }
            override fun onStartTrackingTouch(sb: SeekBar) {}
            override fun onStopTrackingTouch(sb: SeekBar) {}
        })

        btnPreview = findViewById(R.id.btnPreview)
        btnPreviewSubuh = findViewById(R.id.btnPreviewSubuh)
        btnPreview.setOnClickListener { if (preview != null && !previewSubuh) stopPreview() else startPreview(false) }
        btnPreviewSubuh.setOnClickListener { if (preview != null && previewSubuh) stopPreview() else startPreview(true) }

        // Azan Subuh khusus (dengan "Ash-shalātu khairum minan naum")
        findViewById<TextView>(R.id.tvSubuhDesc).text = getString(R.string.subuh_desc, getString(R.string.muazin_subuh))
        val swSubuh = findViewById<Switch>(R.id.swSubuh)
        swSubuh.isChecked = AzanSound.subuhSpecial(this)
        swSubuh.setOnCheckedChangeListener { _, on -> AzanSound.setSubuhSpecial(this, on) }

        findViewById<Button>(R.id.btnGuide).setOnClickListener {
            startActivity(Intent(this, AzanGuideActivity::class.java))
        }
    }

    private var preview: MediaPlayer? = null
    private var previewSubuh = false
    private lateinit var btnPreview: Button
    private lateinit var btnPreviewSubuh: Button

    /** Pratinjau azan biasa atau azan Subuh ([subuh]). */
    private fun startPreview(subuh: Boolean = previewSubuh) {
        stopPreview()
        previewSubuh = subuh
        preview = AzanSound.start(this, forceSubuh = subuh) { stopPreview() }
        if (preview != null) (if (subuh) btnPreviewSubuh else btnPreview).setText(R.string.preview_stop)
    }

    private fun stopPreview() {
        preview?.run { runCatching { stop() }; release() }
        preview = null
        btnPreview.setText(R.string.preview)
        btnPreviewSubuh.setText(R.string.preview_subuh)
    }

    override fun onPause() {
        super.onPause()
        stopPreview()
    }

    override fun onResume() {
        super.onResume()
        val city = Cities.current(this)
        findViewById<TextView>(R.id.tvCurrentCity).text = city.displayName
        findViewById<TextView>(R.id.tvCurrentRegion).text = "${city.region} • ${city.zoneLabel}"
        renderCorrectionSummary()
        renderDiagnosis()
    }

    /** Menampilkan status izin alarm dan ketepatan azan terakhir, untuk membantu mencari penyebab azan terlambat. */
    private fun renderDiagnosis() {
        val city = Cities.current(this)
        val hhmm = DateTimeFormatter.ofPattern("HH:mm")
        val exact = getString(
            if (AzanScheduler.canScheduleExact(this)) R.string.diag_exact_ok else R.string.diag_exact_missing,
        )
        val last = AzanScheduler.lastFired(this)?.let { (prayer, scheduled, fired) ->
            val lateMin = (fired - scheduled) / 60_000
            val status = if (lateMin < 1) getString(R.string.diag_on_time) else getString(R.string.diag_late, lateMin)
            getString(
                R.string.diag_last,
                getString(prayer.label),
                Instant.ofEpochMilli(scheduled).atZone(city.zone).format(hhmm),
                Instant.ofEpochMilli(fired).atZone(city.zone).format(hhmm),
                status,
            )
        } ?: getString(R.string.diag_last_none)
        val battery = getString(
            if (AzanGuideActivity.batteryUnrestricted(this)) R.string.diag_battery_ok else R.string.diag_battery_missing,
        )
        val widget = getString(if (PrayerWidget.hasWidgets(this)) R.string.diag_widget_ok else R.string.diag_widget_missing)
        findViewById<TextView>(R.id.tvDiagnosis).text = "$exact\n$battery\n$widget\n$last"
    }

}
