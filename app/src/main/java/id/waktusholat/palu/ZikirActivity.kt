package id.waktusholat.palu

import android.app.AlertDialog
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.text.InputFilter
import android.text.InputType
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher

private val PRESET_TARGETS = listOf(33, 99, 100, 1000)
private const val MAX_TARGET = 9999

class ZikirActivity : BaseActivity() {
    private val counts = IntArray(ZIKIR_SETELAH_SHOLAT.size)
    private val cards = mutableListOf<View>()
    private var tasbih = 0
    private lateinit var tvTasbih: TextView
    private lateinit var tvFsCount: TextView
    private lateinit var fs: View

    private val prefs by lazy { getSharedPreferences("settings", Context.MODE_PRIVATE) }
    private val haptics by lazy { Haptics(this) }

    /** Getar panjang / kedip setiap kelipatan angka ini (default 33, bisa diganti pengguna). */
    private var target: Int
        get() = prefs.getInt("tasbih_target", 33).coerceIn(1, MAX_TARGET)
        set(v) = prefs.edit().putInt("tasbih_target", v).apply()

    // Android 13+: gestur kembali menutup layar penuh dulu, bukan menutup halaman
    private var backCallback: Any? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_zikir)
        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }

        val swGetar = findViewById<Switch>(R.id.swGetar)
        if (haptics.available) {
            swGetar.isChecked = haptics.enabled
            swGetar.setOnCheckedChangeListener { _, on ->
                haptics.enabled = on
                if (on) haptics.tap()
            }
        } else {
            // Kebanyakan tablet tidak punya motor getar: jelaskan, hitungan ditandai dengan animasi
            swGetar.isChecked = false
            swGetar.isEnabled = false
            findViewById<TextView>(R.id.tvGetarDesc).setText(R.string.vibrate_unavailable)
        }

        // Tasbih digital bebas (tersimpan walau aplikasi ditutup)
        tasbih = prefs.getInt("tasbih", 0)
        tvTasbih = findViewById(R.id.tvTasbih)
        tvFsCount = findViewById(R.id.tvFsCount)
        fs = findViewById(R.id.fsTasbih)
        val pad = findViewById<View>(R.id.btnTasbih)
        pad.setOnClickListener { countTasbih(pad, tvTasbih) }
        fs.setOnClickListener { countTasbih(tvFsCount, tvFsCount) }
        findViewById<Button>(R.id.btnResetTasbih).setOnClickListener { resetTasbih() }
        findViewById<View>(R.id.btnFsReset).setOnClickListener { resetTasbih() }
        findViewById<Button>(R.id.btnTarget).setOnClickListener { chooseTarget() }
        findViewById<View>(R.id.btnFullscreen).setOnClickListener { setFullscreen(true) }
        findViewById<View>(R.id.btnFsClose).setOnClickListener { setFullscreen(false) }
        renderTasbih()

        // Daftar zikir setelah sholat: ketuk kartu untuk menghitung
        val list = findViewById<LinearLayout>(R.id.zikirList)
        val inflater = LayoutInflater.from(this)
        ZIKIR_SETELAH_SHOLAT.forEachIndexed { i, z ->
            val card = inflater.inflate(R.layout.item_zikir, list, false)
            card.findViewById<TextView>(R.id.tvTitle).setText(z.title)
            card.findViewById<TextView>(R.id.tvArab).text = z.arab
            card.findViewById<TextView>(R.id.tvLatin).text = z.latin
            card.findViewById<TextView>(R.id.tvArti).setText(z.arti)
            z.info?.let { info ->
                card.findViewById<View>(R.id.btnInfo).apply {
                    visibility = View.VISIBLE
                    setOnClickListener { showInfo(z.title, info) }
                }
            }
            card.setOnClickListener {
                if (counts[i] < z.target) {
                    counts[i]++
                    render(i)
                    if (counts[i] == z.target) {
                        haptics.milestone()
                        flash(card)
                        if (ZIKIR_SETELAH_SHOLAT.indices.all { counts[it] >= ZIKIR_SETELAH_SHOLAT[it].target }) {
                            ZikirLog.record(this, Cities.current(this))
                            renderLog()
                            flash(findViewById(R.id.tvZikirLog))
                        }
                    } else {
                        haptics.tap()
                        pulse(card.findViewById(R.id.tvCount), 1.2f, 120)
                    }
                }
            }
            card.findViewById<View>(R.id.btnUlangi).setOnClickListener {
                counts[i] = 0
                render(i)
            }
            cards += card
            list.addView(card)
            render(i)
        }
        findViewById<Button>(R.id.btnResetZikir).setOnClickListener {
            counts.fill(0)
            cards.indices.forEach(::render)
        }
    }

    private fun countTasbih(flashView: View, countView: TextView) {
        tasbih++
        prefs.edit().putInt("tasbih", tasbih).apply()
        renderTasbih()
        if (tasbih % target == 0) {
            haptics.milestone()
            flash(flashView)
        } else {
            haptics.tap()
            pulse(countView, 1.12f, 120)
        }
    }

    private fun resetTasbih() {
        tasbih = 0
        prefs.edit().putInt("tasbih", 0).apply()
        renderTasbih()
    }

    private fun renderTasbih() {
        val t = target
        tvTasbih.text = tasbih.toString()
        tvFsCount.text = tasbih.toString()
        // "dari 33" pada putaran pertama, lalu "2 putaran selesai (×33)"
        val rounds = tasbih / t
        val of = if (rounds > 0) getString(R.string.tasbih_rounds, rounds, t) else getString(R.string.tasbih_fs_target, t)
        findViewById<TextView>(R.id.tvTasbihOf).text = of
        findViewById<TextView>(R.id.tvFsOf).text = of
        findViewById<Button>(R.id.btnTarget).text = getString(R.string.tasbih_target, t)
        findViewById<TextView>(R.id.tvTasbihHint).text =
            getString(if (haptics.available) R.string.tasbih_hint else R.string.tasbih_hint_visual, t)
    }

    private fun chooseTarget() {
        val labels = PRESET_TARGETS.map { it.toString() } + getString(R.string.tasbih_target_custom)
        val checked = PRESET_TARGETS.indexOf(target).let { if (it >= 0) it else PRESET_TARGETS.size }
        AlertDialog.Builder(this)
            .setTitle(R.string.tasbih_target_title)
            .setSingleChoiceItems(labels.toTypedArray(), checked) { d, which ->
                d.dismiss()
                if (which < PRESET_TARGETS.size) {
                    target = PRESET_TARGETS[which]
                    renderTasbih()
                } else {
                    askCustomTarget()
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun askCustomTarget() {
        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            filters = arrayOf(InputFilter.LengthFilter(4))
            hint = getString(R.string.tasbih_target_input)
            setText(target.toString())
            selectAll()
        }
        val gap = (20 * resources.displayMetrics.density).toInt()
        val box = FrameLayout(this).apply {
            setPadding(gap, gap / 2, gap, 0)
            addView(input)
        }
        val dlg = AlertDialog.Builder(this)
            .setTitle(R.string.tasbih_target_title)
            .setView(box)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                input.text.toString().toIntOrNull()?.takeIf { it in 1..MAX_TARGET }?.let {
                    target = it
                    renderTasbih()
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .create()
        dlg.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE)
        dlg.show()
        input.requestFocus()
    }

    private fun setFullscreen(on: Boolean) {
        if ((fs.visibility == View.VISIBLE) == on) return
        fs.visibility = if (on) View.VISIBLE else View.GONE
        // Layar tidak mati sendiri selama berzikir di layar penuh
        if (on) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (Build.VERSION.SDK_INT >= 30) {
            window.insetsController?.let {
                if (on) {
                    it.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    it.hide(WindowInsets.Type.systemBars())
                } else {
                    it.show(WindowInsets.Type.systemBars())
                }
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = if (on) {
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            } else 0
        }
        if (Build.VERSION.SDK_INT >= 33) {
            if (on) {
                val cb = OnBackInvokedCallback { setFullscreen(false) }
                onBackInvokedDispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, cb)
                backCallback = cb
            } else {
                (backCallback as? OnBackInvokedCallback)?.let(onBackInvokedDispatcher::unregisterOnBackInvokedCallback)
                backCallback = null
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        // Tombol kembali keluar dari layar penuh dulu. Android 8-15 lewat sini; Android 16+
        // (predictive back) tidak mengirim KEYCODE_BACK dan memakai OnBackInvokedCallback.
        if (keyCode == KeyEvent.KEYCODE_BACK && fs.visibility == View.VISIBLE) {
            setFullscreen(false)
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun showInfo(title: Int, info: Int) {
        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(getText(info))
            .setPositiveButton(R.string.zikir_info_close, null)
            .show()
    }

    private fun renderLog() {
        val tv = findViewById<TextView>(R.id.tvZikirLog)
        val log = ZikirLog.entries(this, Cities.current(this))
        tv.visibility = if (log.isEmpty()) View.GONE else View.VISIBLE
        tv.text = getString(R.string.zikir_log, log.entries.joinToString(", ") { (p, t) -> "${getString(p.label)} ($t)" })
    }

    override fun onResume() {
        super.onResume()
        renderLog()
    }

    private fun render(i: Int) {
        val z = ZIKIR_SETELAH_SHOLAT[i]
        val card = cards[i]
        val done = counts[i] >= z.target
        card.findViewById<TextView>(R.id.tvCount).text =
            if (done) getString(R.string.zikir_done, z.target) else "${counts[i]} / ${z.target}"
        card.findViewById<View>(R.id.btnUlangi).visibility = if (counts[i] > 0) View.VISIBLE else View.INVISIBLE
        card.setBackgroundResource(if (done) R.drawable.bg_card_done else R.drawable.bg_card)
    }

    /** Denyut kecil di setiap ketukan (terlihat juga di perangkat tanpa getar). */
    private fun pulse(v: View, scale: Float, duration: Long) {
        v.animate().cancel()
        v.scaleX = scale
        v.scaleY = scale
        v.animate().scaleX(1f).scaleY(1f).setDuration(duration).start()
    }

    /** Kedip + denyut saat kelipatan target tercapai (mis. tiap 33). */
    private fun flash(v: View) {
        v.animate().cancel()
        v.alpha = 0.35f
        v.scaleX = 1.04f
        v.scaleY = 1.04f
        v.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(450).start()
    }
}
