package id.waktusholat.palu

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.TextView

/** Tentang aplikasi: logo Sandy Mind, versi, dan cara mendukung (rating, bagikan, masukan). */
class AboutActivity : BaseActivity() {
    private companion object {
        const val PRIVACY_URL = "https://sandymind.github.io/waktusholat/privacy/"
        const val CONTACT_EMAIL = "sandi7777777@gmail.com"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_about)
        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }

        val version = runCatching { packageManager.getPackageInfo(packageName, 0).versionName }.getOrNull().orEmpty()
        findViewById<TextView>(R.id.tvVersion).text = getString(R.string.about_version, version)

        findViewById<TextView>(R.id.tvCredits).text = getString(R.string.about_credits, getString(R.string.muazin_subuh))

        findViewById<View>(R.id.rowRate).setOnClickListener { openStore() }
        findViewById<View>(R.id.rowShare).setOnClickListener {
            val text = getString(R.string.about_share_text, "https://play.google.com/store/apps/details?id=$packageName")
            startActivity(
                Intent.createChooser(
                    Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text),
                    getString(R.string.about_share),
                ),
            )
        }
        findViewById<View>(R.id.rowFeedback).setOnClickListener {
            val subject = getString(R.string.about_feedback_subject, version)
            open(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$CONTACT_EMAIL?subject=${Uri.encode(subject)}")))
        }
        findViewById<View>(R.id.rowPrivacy).setOnClickListener {
            open(Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_URL)))
        }
    }

    private fun openStore() {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")))
        } catch (e: Exception) {
            open(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$packageName")))
        }
    }

    private fun open(intent: Intent) {
        runCatching { startActivity(intent) }
    }
}
