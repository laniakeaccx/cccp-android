package app.pocketfoundry.ui.kit

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.util.Log
import app.pocketfoundry.core.system.Paths
import app.pocketfoundry.core.system.TAG
import app.pocketfoundry.R
import java.io.File
import java.io.FileNotFoundException

/** The launcher's palette, taken from Cortex Command's own blue menu skin (SkinBlue.png). */
object Cccp {
    const val PANEL = 0xFF3B4153.toInt()
    const val FRAME = 0xFF6C76A8.toInt()
    const val FRAME_DARK = 0xFF181C37.toInt()
    const val INSET_DARK = 0xFF0C1427.toInt()
    const val INSET_LIGHT = 0xFF1B253A.toInt()
    const val HEADING = 0xFFFCD113.toInt()
    const val TEXT = 0xFFFCD113.toInt()
    const val MUTED = 0xFFB9C0D6.toInt()
    const val FAINT = 0xFF8A92B0.toInt()
    const val LINK = 0xFF9FB4FF.toInt()
    const val ERROR = 0xFFFF8F7A.toInt()
    const val BAR = 0xFFFCD113.toInt()
    const val BODY = 0xFF0C1427.toInt()
    const val NOTE_ON_GREY = 0xFF48280A.toInt()
    const val SHADOW = 0xFF48280A.toInt()

    // The game's own bitmap fonts as TTF (tools: mkfont.py). Latin only; Android falls back for other scripts.
    const val LARGE_EM = 14
    const val SMALL_EM = 9

    fun font(context: Context, weight: Int): Typeface = context.resources.getFont(R.font.cc_large)
    fun smallFont(context: Context): Typeface = context.resources.getFont(R.font.cc_small)

    /** [sp] as the nearest whole multiple of the font's pixel grid, so every font pixel is the same size. */
    fun snap(context: Context, sp: Float, em: Int = LARGE_EM): Float {
        val px = sp * context.resources.displayMetrics.scaledDensity
        // Rounded up: the game draws its menus this large, and rounding down left them small on a phone.
        return (Math.ceil(px / em.toDouble()).toInt().coerceAtLeast(3) * em).toFloat()
    }

    /** The game's one-pixel drop shadow. */
    fun shade(view: android.widget.TextView) {
        val dot = view.textSize / LARGE_EM
        view.setShadowLayer(0.01f, dot, dot, SHADOW)
    }
}

enum class Tone(val face: Int, val light: Int, val dark: Int, val glow: Int) {
    GREY(0xFF3B4153.toInt(), 0xFF6C76A8.toInt(), 0xFF181C37.toInt(), 0xFFFCD113.toInt()),
    GREEN(0xFF0C1427.toInt(), 0xFF6C76A8.toInt(), 0xFF181C37.toInt(), 0xFFFCD113.toInt()),
    ORANGE(0xFF1B253A.toInt(), 0xFFFCD113.toInt(), 0xFF181C37.toInt(), 0xFFFCD113.toInt()),
    RED(0xFF0C1427.toInt(), 0xFFFF8F7A.toInt(), 0xFF181C37.toInt(), 0xFFFF8F7A.toInt()),
}

object GuiSprites {
    private var sheet: GuiSheet? = null
    private var read = false

    fun get(context: Context): GuiSheet? {
        if (!read) {
            read = true
            sheet = runCatching { GuiSheet(File(Paths(context).gameDataFolder, "Base.rte/GUIs/Skins/Menus")) }
                .onFailure { if (it !is FileNotFoundException) Log.w(TAG, "The game's GUI skin unusable, drawing the look instead", it) }
                .getOrNull()
        }
        return sheet
    }

    fun reload() {
        read = false
    }
}

/**
 * Cortex Command's menu skin: a 128x128 atlas whose regions are named in MainMenuSubMenuSkin.ini. Each control is a
 * 9-slice (corner, edge, filler) cut from SkinBlue.png. Read from the imported Data, never bundled in the APK.
 */
class GuiSheet(dir: File) {
    private val png = BitmapFactory.decodeFile(File(dir, "SkinBlue.png").path) ?: throw FileNotFoundException("SkinBlue.png")

    init {
        check(png.width >= 128 && png.height >= 128) { "SkinBlue.png is ${png.width}x${png.height}, too small" }
    }

    val frame = skinNine(PANEL_R)
    val deepFrame = skinNine(BUTTON_UP)
    val shallowFrame = skinNine(BUTTON_OVER)

    private val up = skinNine(BUTTON_UP)
    private val over = skinNine(BUTTON_OVER)
    private val down = skinNine(BUTTON_DOWN)
    // IDLE, PRESSED, DISABLED, HOVERED. The skin has no disabled cut; the idle one is dimmed by the caller.
    private val states = listOf(up, down, up, over)

    val checkbox = listOf(piece(16, 60, 7, 7), piece(24, 60, 7, 7), piece(16, 60, 7, 7), piece(24, 60, 7, 7))
    val check = piece(16, 67, 7, 7)
    val caret = piece(76, 70, 7, 5)
    val slot = states

    fun button(tone: Tone, state: Int) = states[state]
    fun arrow(tone: Tone, state: Int) = ArrowSlices(states[state])

    private fun piece(x: Int, y: Int, w: Int, h: Int): Bitmap = Bitmap.createBitmap(png, x, y, w, h)

    private fun skinNine(r: IntArray): NineSlice =
        NineSlice(List(9) { i -> piece(r[i * 4], r[i * 4 + 1], r[i * 4 + 2], r[i * 4 + 3]) })

    init {
        png.recycle()
    }

    companion object {
        const val IDLE = 0
        const val PRESSED = 1
        const val DISABLED = 2
        const val HOVERED = 3
        const val CORNER = 3f
        const val ARROW_TIP = 0f
        // Row-major TL, T, TR, L, Filler, R, BL, B, BR as x, y, w, h from the skin's INI.
        private val PANEL_R = intArrayOf(0,24,2,2, 3,24,1,2, 7,24,2,2, 0,27,2,1, 12,24,8,8, 6,27,3,1, 0,31,2,2, 3,30,1,3, 7,31,2,2)
        private val BUTTON_UP = intArrayOf(0,36,2,2, 3,36,3,2, 7,36,2,2, 0,39,2,3, 0,48,8,8, 7,39,2,3, 0,43,2,2, 3,43,3,2, 7,43,2,2)
        private val BUTTON_OVER = intArrayOf(12,36,2,2, 15,36,3,2, 19,36,2,2, 12,39,2,3, 12,48,8,8, 19,39,2,3, 12,43,2,2, 15,43,3,2, 19,43,2,2)
        private val BUTTON_DOWN = intArrayOf(24,36,3,3, 27,36,3,3, 31,36,2,2, 24,39,3,3, 24,48,8,8, 31,39,2,3, 24,43,2,2, 27,43,3,2, 31,43,2,2)
    }
}

class NineSlice(private val parts: List<Bitmap>) {
    private val cell = RectF()
    private val xs = FloatArray(4)
    private val ys = FloatArray(4)

    fun draw(canvas: Canvas, r: RectF, corner: Float, paint: Paint) {
        val c = minOf(corner, r.width() / 2, r.height() / 2)
        xs[0] = r.left
        xs[1] = r.left + c
        xs[2] = r.right - c
        xs[3] = r.right
        ys[0] = r.top
        ys[1] = r.top + c
        ys[2] = r.bottom - c
        ys[3] = r.bottom
        for (i in 0 until 9) {
            cell.set(xs[i % 3], ys[i / 3], xs[i % 3 + 1], ys[i / 3 + 1])
            canvas.drawBitmap(parts[i], null, cell, paint)
        }
    }
}

/** The game's buttons are rectangular; an arrow is only a caret on the label, so this draws the plain face. */
class ArrowSlices(private val face: NineSlice) {
    fun draw(canvas: Canvas, r: RectF, left: Boolean, paint: Paint) {
        face.draw(canvas, r, minOf(GuiSheet.CORNER * 2f, r.height() / 2), paint)
    }
}

