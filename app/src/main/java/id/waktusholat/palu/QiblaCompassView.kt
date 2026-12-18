package id.waktusholat.palu

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import kotlin.math.min

/**
 * Piringan kompas: berputar mengikuti arah HP ([heading]), dengan jarum hijau ke arah kiblat ([qibla]).
 * Segitiga di atas menandai arah depan HP. Jika [heading] null (tanpa sensor), piringan tidak berputar.
 */
class QiblaCompassView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    var qibla = 0f
        set(value) { field = value; invalidate() }
    var heading: Float? = null
        set(value) { field = value; invalidate() }
    var aligned = false
        set(value) { field = value; invalidate() }

    private val green = context.getColor(R.color.green)
    private val dark = context.getColor(R.color.text)
    private val muted = context.getColor(R.color.text_muted)
    private val light = context.getColor(R.color.green_light)
    private val card = context.getColor(R.color.card)

    private val dialPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = card }
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = muted }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; isFakeBoldText = true }
    private val needlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = green; strokeCap = Paint.Cap.ROUND }
    private val markerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val path = Path()

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val size = MeasureSpec.getSize(widthMeasureSpec)
        setMeasuredDimension(size, size) // selalu persegi
    }

    override fun onDraw(canvas: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val r = min(cx, cy) * 0.86f
        val density = resources.displayMetrics.density

        // Penanda arah depan HP (tetap di atas)
        markerPaint.color = if (aligned) green else dark
        path.reset()
        path.moveTo(cx, cy - r - 4 * density)
        path.lineTo(cx - 10 * density, cy - r - 20 * density)
        path.lineTo(cx + 10 * density, cy - r - 20 * density)
        path.close()
        canvas.drawPath(path, markerPaint)

        canvas.save()
        canvas.rotate(-(heading ?: 0f), cx, cy)

        dialPaint.color = if (aligned) light else card
        canvas.drawCircle(cx, cy, r, dialPaint)
        ringPaint.color = if (aligned) green else muted
        ringPaint.strokeWidth = (if (aligned) 4 else 2) * density
        canvas.drawCircle(cx, cy, r, ringPaint)

        // Garis derajat tiap 10°, lebih panjang tiap 30°
        for (deg in 0 until 360 step 10) {
            val long = deg % 30 == 0
            tickPaint.strokeWidth = (if (long) 2f else 1f) * density
            canvas.save()
            canvas.rotate(deg.toFloat(), cx, cy)
            canvas.drawLine(cx, cy - r, cx, cy - r + (if (long) 14 else 7) * density, tickPaint)
            canvas.restore()
        }

        // Mata angin (U merah)
        textPaint.textSize = 18 * density
        for ((deg, label) in listOf(0 to context.getString(R.string.compass_n), 90 to context.getString(R.string.compass_e),
            180 to context.getString(R.string.compass_s), 270 to context.getString(R.string.compass_w))) {
            textPaint.color = if (deg == 0) 0xFFD32F2F.toInt() else dark
            canvas.save()
            canvas.rotate(deg.toFloat(), cx, cy)
            canvas.drawText(label, cx, cy - r + 36 * density, textPaint)
            canvas.restore()
        }

        // Jarum kiblat
        canvas.save()
        canvas.rotate(qibla, cx, cy)
        needlePaint.strokeWidth = 6 * density
        canvas.drawLine(cx, cy, cx, cy - r * 0.62f, needlePaint)
        textPaint.textSize = 30 * density
        canvas.drawText("🕋", cx, cy - r * 0.62f - 6 * density, textPaint)
        canvas.restore()

        canvas.restore()
        needlePaint.strokeWidth = 0f
        canvas.drawCircle(cx, cy, 8 * density, needlePaint)
    }
}
