package app.pocketfoundry.ui.stage

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.graphics.withTranslation
import app.pocketfoundry.R
import java.io.File
import kotlin.math.PI
import kotlin.math.sin

/**
 * Cortex Command's title backdrop: a starfield, a planet with its moon, and the cracked logo with a breathing glow.
 * With the game imported it draws the real Title/ sprites; before that it draws the same scene from the palette.
 */
class TitleScene(private val data: File?, private val showLogo: Boolean) : Drawing() {
    override val fps = 30

    private class Star(val x: Float, val y: Float, val r: Float, val base: Float, val speed: Float, val phase: Float, val gold: Boolean)

    private val stars = ArrayList<Star>()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bmpPaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val add = PorterDuffXfermode(PorterDuff.Mode.ADD)
    private val rect = RectF()
    private var bgFor = -1
    private var bgShader: LinearGradient? = null
    private var planetShader: RadialGradient? = null
    private var planetR = 0f

    private val nebula = load("Nebula.png", 1024)
    private val planet = load("Planet.png", 1024)
    private val moon = load("Moon.png", 512)
    private val logo = if (showLogo) load("Title.png", 1024) else null
    private val glow = if (showLogo) load("TitleGlow.png", 1024) else null
    private val logoType: Typeface? = null

    init {
        val rnd = java.util.Random(20261225L)
        for (i in 0 until 150) {
            val big = rnd.nextFloat() < 0.12f
            stars.add(Star(rnd.nextFloat(), rnd.nextFloat(),
                if (big) 1.6f + rnd.nextFloat() * 1.4f else 0.6f + rnd.nextFloat() * 1.0f,
                0.25f + rnd.nextFloat() * 0.75f, 0.4f + rnd.nextFloat() * 1.6f, rnd.nextFloat() * 6.28f,
                rnd.nextFloat() < 0.10f))
        }
    }

    private fun load(name: String, max: Int): Bitmap? {
        val dir = data ?: return null
        val f = File(dir, "Base.rte/GUIs/Title/$name")
        if (!f.isFile) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(f.path, bounds)
            var sample = 1
            while (bounds.outWidth / sample > max || bounds.outHeight / sample > max) sample *= 2
            BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = sample })
        }.getOrNull()
    }

    override fun draw(canvas: Canvas, width: Int, height: Int, time: Double) {
        val w = width.toFloat(); val h = height.toFloat()
        if (bgFor != width * 31 + height) {
            bgFor = width * 31 + height
            bgShader = LinearGradient(0f, 0f, 0f, h, intArrayOf(0xFF04060E.toInt(), 0xFF0A1226.toInt(), 0xFF0C1427.toInt()),
                floatArrayOf(0f, 0.6f, 1f), Shader.TileMode.CLAMP)
        }
        paint.shader = bgShader
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null

        drawNebula(canvas, w, h, time)
        drawStars(canvas, w, h, time)
        drawPlanet(canvas, w, h)
        if (showLogo) drawLogo(canvas, w, h, time)
    }

    private fun drawNebula(canvas: Canvas, w: Float, h: Float, time: Double) {
        val n = nebula
        if (n != null) {
            val scale = maxOf(w / n.width, h / n.height) * 1.15f
            val dw = n.width * scale; val dh = n.height * scale
            val drift = (sin(time * 0.02) * 0.02f * h).toFloat()
            bmpPaint.alpha = 110
            rect.set((w - dw) / 2, (h - dh) / 2 + drift, (w + dw) / 2, (h + dh) / 2 + drift)
            canvas.drawBitmap(n, null, rect, bmpPaint)
            bmpPaint.alpha = 255
        } else {
            paint.shader = RadialGradient(w * 0.7f, h * 0.35f, w * 0.6f,
                intArrayOf(0x2A3A2A6A, 0x14202A50, 0x00000000), floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
            canvas.drawRect(0f, 0f, w, h, paint)
            paint.shader = null
        }
    }

    private fun drawStars(canvas: Canvas, w: Float, h: Float, time: Double) {
        for (s in stars) {
            val tw = 0.6f + 0.4f * sin(time * s.speed + s.phase).toFloat()
            val a = (s.base * tw * 255).toInt().coerceIn(0, 255)
            paint.color = if (s.gold) Color.argb(a, 252, 209, 19) else Color.argb(a, 235, 240, 255)
            canvas.drawCircle(s.x * w, s.y * h, s.r, paint)
        }
    }

    private fun drawPlanet(canvas: Canvas, w: Float, h: Float) {
        val r = w * 0.42f
        val cx = w * 0.5f
        val cy = h + r * 0.42f
        val p = planet
        if (p != null) {
            val d = r * 2
            rect.set(cx - r, cy - r, cx + r, cy + r)
            canvas.drawBitmap(p, null, rect, bmpPaint)
        } else {
            if (planetR != r) {
                planetR = r
                planetShader = RadialGradient(cx - r * 0.35f, cy - r * 0.45f, r * 1.5f,
                    intArrayOf(0xFF6A7A9E.toInt(), 0xFF3A4A6E.toInt(), 0xFF1A2440.toInt(), 0xFF0A1226.toInt()),
                    floatArrayOf(0f, 0.35f, 0.7f, 1f), Shader.TileMode.CLAMP)
            }
            paint.shader = planetShader
            canvas.drawCircle(cx, cy, r, paint)
            paint.shader = null
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = r * 0.02f
            paint.color = 0x506C76A8
            canvas.drawCircle(cx, cy, r * 1.01f, paint)
            paint.style = Paint.Style.FILL
        }
        // moon
        val mr = r * 0.16f
        val mx = w * 0.87f
        val my = h * 0.40f
        val m = moon
        if (m != null) {
            rect.set(mx - mr, my - mr, mx + mr, my + mr)
            canvas.drawBitmap(m, null, rect, bmpPaint)
        } else {
            paint.shader = RadialGradient(mx - mr * 0.3f, my - mr * 0.3f, mr * 1.4f,
                intArrayOf(0xFFC8CDD8.toInt(), 0xFF8A92A8.toInt(), 0xFF3A4258.toInt()), null, Shader.TileMode.CLAMP)
            canvas.drawCircle(mx, my, mr, paint)
            paint.shader = null
        }
    }

    private fun drawLogo(canvas: Canvas, w: Float, h: Float, time: Double) {
        val lw = minOf(w * 0.52f, h * 1.4f)
        val lh = lw * 114f / 524f
        val cx = w * 0.5f
        val top = h * 0.07f
        val l = logo
        if (l != null) {
            rect.set(cx - lw / 2, top, cx + lw / 2, top + lh)
            val g = glow
            if (g != null) {
                val pulse = (0.45f + 0.45f * sin(time * 1.1)).toFloat()
                bmpPaint.alpha = (pulse * 220).toInt().coerceIn(0, 255)
                bmpPaint.xfermode = add
                canvas.drawBitmap(g, null, rect, bmpPaint)
                bmpPaint.xfermode = null
                bmpPaint.alpha = 255
            }
            canvas.drawBitmap(l, null, rect, bmpPaint)
        } else {
            val text = "CORTEX COMMAND"
            paint.typeface = Typeface.DEFAULT_BOLD
            paint.textAlign = Paint.Align.CENTER
            paint.textSize = lw / 8.2f
            val y = top + lh * 0.62f
            paint.setShadowLayer(lw * 0.012f, lw * 0.006f, lw * 0.008f, 0xFF48280A.toInt())
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = lw * 0.012f
            paint.color = 0xFFFCD20E.toInt()
            canvas.drawText(text, cx, y, paint)
            paint.style = Paint.Style.FILL
            paint.color = 0xFF8D0404.toInt()
            canvas.drawText(text, cx, y, paint)
            paint.clearShadowLayer()
            paint.textAlign = Paint.Align.LEFT
        }
    }

    override fun release() {
        listOf(nebula, planet, moon, logo, glow).forEach { it?.recycle() }
    }
}

