package id.waktusholat.palu

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast

/**
 * Panduan agar azan tetap berbunyi saat aplikasi di-minimize / ditutup.
 * Banyak merek HP (Infinix/Tecno, Xiaomi, Oppo, Vivo, dll.) mematikan aplikasi di latar belakang,
 * sehingga alarm azan tidak sampai. Pengaturan ini hanya bisa diubah oleh pengguna.
 */
class AzanGuideActivity : BaseActivity() {

    enum class Brand { TRANSSION, XIAOMI, OPPO, VIVO, SAMSUNG, HUAWEI, OTHER }

    companion object {
        fun brand(): Brand = when (Build.MANUFACTURER.lowercase()) {
            "infinix", "tecno", "itel" -> Brand.TRANSSION
            "xiaomi", "redmi", "poco" -> Brand.XIAOMI
            "oppo", "realme", "oneplus" -> Brand.OPPO
            "vivo", "iqoo" -> Brand.VIVO
            "samsung" -> Brand.SAMSUNG
            "huawei", "honor" -> Brand.HUAWEI
            else -> Brand.OTHER
        }

        /** Apakah optimasi baterai Android sudah dimatikan untuk aplikasi ini. */
        fun batteryUnrestricted(ctx: Context): Boolean =
            ctx.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(ctx.packageName)

        /** Halaman "mulai otomatis" bawaan tiap merek (tidak resmi, jadi dicoba satu per satu). */
        private val AUTOSTART = mapOf(
            Brand.TRANSSION to listOf(
                ComponentName("com.transsion.phonemaster", "com.cyin.himgr.autostart.AutoStartActivity"),
            ),
            Brand.XIAOMI to listOf(
                ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"),
            ),
            Brand.OPPO to listOf(
                ComponentName("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity"),
                ComponentName("com.coloros.safecenter", "com.coloros.safecenter.startupapp.StartupAppListActivity"),
                ComponentName("com.oplus.safecenter", "com.oplus.safecenter.permission.startup.StartupAppListActivity"),
            ),
            Brand.VIVO to listOf(
                ComponentName("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"),
                ComponentName("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity"),
            ),
            Brand.HUAWEI to listOf(
                ComponentName("com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"),
            ),
            Brand.SAMSUNG to listOf(
                ComponentName("com.samsung.android.lool", "com.samsung.android.sm.ui.battery.BatteryActivity"),
            ),
        )
    }

    private val brand = brand()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_azan_guide)
        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }

        findViewById<TextView>(R.id.tvDevice).text =
            getString(R.string.guide_device, Build.MANUFACTURER.replaceFirstChar { it.uppercase() }, Build.MODEL, Build.VERSION.RELEASE)

        findViewById<TextView>(R.id.tvBatteryDesc).setText(
            when (brand) {
                Brand.TRANSSION -> R.string.guide_battery_transsion
                Brand.XIAOMI -> R.string.guide_battery_xiaomi
                Brand.OPPO -> R.string.guide_battery_oppo
                Brand.VIVO -> R.string.guide_battery_vivo
                Brand.SAMSUNG -> R.string.guide_battery_samsung
                else -> R.string.guide_battery_other
            },
        )
        findViewById<TextView>(R.id.tvAutostartDesc).setText(
            when (brand) {
                Brand.TRANSSION -> R.string.guide_autostart_transsion
                Brand.XIAOMI -> R.string.guide_autostart_xiaomi
                Brand.OPPO -> R.string.guide_autostart_oppo
                Brand.VIVO -> R.string.guide_autostart_vivo
                else -> R.string.guide_autostart_other
            },
        )

        findViewById<Button>(R.id.btnExact).setOnClickListener {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                open(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName")))
            }
        }
        findViewById<Button>(R.id.btnBattery).setOnClickListener { openAppInfo() }
        findViewById<TextView>(R.id.tvWidgetDesc).setText(
            if (brand == Brand.TRANSSION) R.string.guide_widget_desc_transsion else R.string.guide_widget_desc,
        )
        findViewById<Button>(R.id.btnWidget).setOnClickListener {
            if (!PrayerWidget.requestPin(this)) {
                Toast.makeText(this, R.string.guide_widget_manual, Toast.LENGTH_LONG).show()
            }
        }
        findViewById<Button>(R.id.btnAutostart).setOnClickListener { openAutostart() }
        findViewById<Button>(R.id.btnTest).setOnClickListener {
            AzanService.play(this, null)
        }
        findViewById<Button>(R.id.btnTestAlarm).setOnClickListener {
            AzanScheduler.scheduleTest(this)
            Toast.makeText(this, R.string.guide_test_alarm_started, Toast.LENGTH_LONG).show()
            renderTestResult()
        }
    }

    override fun onResume() {
        super.onResume()
        // Status diperbarui setiap kembali dari halaman pengaturan HP
        status(R.id.tvExactStatus, AzanScheduler.canScheduleExact(this))
        status(R.id.tvBatteryStatus, batteryUnrestricted(this))
        status(R.id.tvWidgetStatus, PrayerWidget.hasWidgets(this))
        findViewById<View>(R.id.cardExact).visibility =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) View.VISIBLE else View.GONE
        renderTestResult()
    }

    /** Hasil tes alarm 1 menit: tepat waktu, terlambat, atau belum berbunyi. */
    private fun renderTestResult() {
        val tv = findViewById<TextView>(R.id.tvTestResult)
        val (scheduled, fired) = AzanScheduler.lastTest(this) ?: return run { tv.visibility = View.GONE }
        val fmt = java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss")
        val zone = java.time.ZoneId.systemDefault()
        val at = java.time.Instant.ofEpochMilli(scheduled).atZone(zone).format(fmt)
        tv.visibility = View.VISIBLE
        tv.text = when {
            fired == 0L && System.currentTimeMillis() < scheduled + 5_000 -> getString(R.string.guide_test_waiting, at)
            fired == 0L -> getString(R.string.guide_test_missed, at)
            else -> {
                val late = (fired - scheduled) / 1000
                if (late <= 10) getString(R.string.guide_test_ok, at)
                else getString(R.string.guide_test_late, at, late)
            }
        }
    }

    private fun status(id: Int, ok: Boolean) {
        findViewById<TextView>(id).apply {
            setText(if (ok) R.string.guide_status_ok else R.string.guide_status_todo)
            setTextColor(getColor(if (ok) R.color.green else R.color.warning_text))
        }
    }

    private fun openAppInfo() {
        open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
    }

    private fun openAutostart() {
        for (component in AUTOSTART[brand].orEmpty()) {
            try {
                startActivity(Intent().setComponent(component).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return
            } catch (e: Exception) {
                // Halaman ini tidak ada di versi HP ini, coba berikutnya
            }
        }
        openAppInfo()
    }

    private fun open(intent: Intent) {
        try {
            startActivity(intent)
        } catch (e: Exception) {
            startActivity(Intent(Settings.ACTION_SETTINGS))
        }
    }
}
