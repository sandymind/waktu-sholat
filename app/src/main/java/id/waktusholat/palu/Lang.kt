package id.waktusholat.palu

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import java.util.Locale

/** Bahasa aplikasi, dipilih sendiri di Pengaturan (tidak mengikuti bahasa HP). */
object Lang {
    /** Kode bahasa → nama bahasa dalam bahasanya sendiri. */
    val OPTIONS = listOf(
        "id" to "Bahasa Indonesia",
        "en" to "English",
        "lew" to "Basa Kaili", // Kaili Ledo, resource di values-b+lew
    )

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun get(ctx: Context): String = prefs(ctx).getString("lang", "id") ?: "id"

    fun set(ctx: Context, code: String) {
        prefs(ctx).edit().putString("lang", code).apply()
    }

    /** Context yang memakai bahasa pilihan pengguna (dan, jika [night] diisi, tema terang/gelap). */
    fun wrap(ctx: Context, night: Boolean? = null): Context {
        val config = Configuration(ctx.resources.configuration)
        config.setLocale(Locale.forLanguageTag(get(ctx)))
        if (night != null) ThemeMode.apply(config, night)
        return ctx.createConfigurationContext(config)
    }

    /** Locale untuk nama hari & bulan (Kaili memakai nama bulan Indonesia). */
    fun dateLocale(ctx: Context): Locale =
        if (get(ctx) == "en") Locale.ENGLISH else Locale.forLanguageTag("id-ID")
}

/**
 * Semua halaman turunan kelas ini otomatis memakai bahasa & tema (terang/gelap) pilihan pengguna,
 * dan ikut berganti saat salah satunya berubah.
 */
open class BaseActivity : Activity() {
    private var langAtCreate: String? = null

    /** Tema gelap sedang dipakai halaman ini. */
    protected var isNightTheme = false
        private set

    override fun attachBaseContext(newBase: Context) {
        // Context dasar (belum diubah aplikasi) agar pilihan "System" membaca tema HP yang sebenarnya
        isNightTheme = ThemeMode.isNight(newBase)
        super.attachBaseContext(Lang.wrap(newBase, isNightTheme))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        langAtCreate = Lang.get(this)
    }

    override fun onResume() {
        super.onResume()
        if (langAtCreate != Lang.get(this)) recreate() else recreateIfThemeChanged()
    }

    /** Muat ulang halaman jika tema seharusnya berganti (mis. masuk Maghrib pada pilihan Default). */
    protected fun recreateIfThemeChanged() {
        if (ThemeMode.isNight(applicationContext) != isNightTheme) recreate()
    }
}
