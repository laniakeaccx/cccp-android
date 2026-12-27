package app.pocketfoundry.ui.kit

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.util.TypedValue
import android.view.Gravity
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import androidx.core.graphics.withClip

enum class Arrow { NONE, LEFT, RIGHT }

open class ButtonDrawable(context: Context, tone: Tone, private val arrow: Arrow = Arrow.NONE) : PlainDrawable() {
    private val app = context.applicationContext
    protected val density = context.resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    protected val sprite = Paint().apply { isFilterBitmap = false }   // new paints filter by default: blurred pixels
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val outline = Path()
    protected val face = RectF()
    private val caretBox = RectF()
    private val caretPath = Path()
    private var sides: LinearGradient? = null
    var caret = false
    var tone = tone
        set(value) { field = value; invalidateSelf() }

    private val pressed get() = android.R.attr.state_pressed in state
    private val hovered get() = android.R.attr.state_focused in state || android.R.attr.state_hovered in state
    private val enabled get() = android.R.attr.state_enabled in state

    override fun isStateful() = true
    override fun onStateChange(state: IntArray) = true

    override fun onBoundsChange(bounds: Rect) {
        val m = MARGIN * density
        face.set(bounds.left + m, bounds.top + m, bounds.right - m, bounds.bottom - m)
        caretBox.set(face.right - 22 * density, face.centerY() - 8 * density, face.right - 6 * density, face.centerY() + 8 * density)
        val w = 9 * density
        val h = 5.5f * density
        val x = face.right - 14 * density
        val y = face.centerY() - h / 3
        caretPath.reset()
        caretPath.moveTo(x - w / 2, y); caretPath.lineTo(x + w / 2, y); caretPath.lineTo(x, y + h); caretPath.close()
        val edge = 5 * density / face.width()
        sides = LinearGradient(face.left, 0f, face.right, 0f, intArrayOf(SIDE, 0, 0, SIDE),
                               floatArrayOf(0f, edge, 1 - edge, 1f), Shader.TileMode.CLAMP)
    }

    override fun draw(canvas: Canvas) {
        val sheet = GuiSprites.get(app)
        if (sheet != null) drawSprites(canvas, sheet) else drawPlain(canvas)
    }

    protected fun sheetState() = when {
        !enabled -> GuiSheet.DISABLED
        pressed -> GuiSheet.PRESSED
        hovered -> GuiSheet.HOVERED
        else -> GuiSheet.IDLE
    }

    private fun outline(tip: Float): Path {
        val left = face.left + if (arrow == Arrow.LEFT) tip else 0f
        val right = face.right - if (arrow == Arrow.RIGHT) tip else 0f
        outline.rewind()
        outline.moveTo(left, face.top)
        outline.lineTo(right, face.top)
        if (arrow == Arrow.RIGHT) outline.lineTo(face.right, face.centerY())
        outline.lineTo(right, face.bottom)
        outline.lineTo(left, face.bottom)
        if (arrow == Arrow.LEFT) outline.lineTo(face.left, face.centerY())
        outline.close()
        return outline
    }

    protected open fun drawSprites(canvas: Canvas, sheet: GuiSheet) {
        val state = sheetState()
        // The skin has one look per state, so the chosen button borrows the lit one and gets a gold edge.
        val chosen = tone == Tone.ORANGE
        val shownState = if (chosen && state == GuiSheet.IDLE) GuiSheet.HOVERED else state
        sheet.button(tone, shownState).draw(canvas, face, GuiSheet.CORNER * density, sprite)
        if (chosen) {
            paint.shader = null
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2 * density
            paint.color = Cccp.HEADING
            canvas.drawRect(face, paint)
            paint.style = Paint.Style.FILL
        }
        if (caret) sheet.caret?.let { canvas.drawBitmap(it, null, caretBox, sprite) }
        if (arrow != Arrow.NONE) drawArrowCaret(canvas)
    }

    private fun drawArrowCaret(canvas: Canvas) {
        val h = face.height() * 0.20f
        val w = h * 0.72f
        val cy = face.centerY()
        val path = Path()
        if (arrow == Arrow.LEFT) {
            val x = face.left + 13 * density
            path.moveTo(x + w, cy - h); path.lineTo(x, cy); path.lineTo(x + w, cy + h)
        } else {
            val x = face.right - 13 * density
            path.moveTo(x - w, cy - h); path.lineTo(x, cy); path.lineTo(x - w, cy + h)
        }
        path.close()
        paint.shader = null
        paint.color = Cccp.HEADING
        canvas.drawPath(path, paint)
    }

    protected open fun drawPlain(canvas: Canvas) {
        val path = outline(TIP * density)
        val lit = hovered && !pressed && enabled
        val shown = if ((pressed || lit) && tone == Tone.GREY) Tone.ORANGE else tone
        canvas.drawPath(path, glow(shown.face, lit))
        paint.shader = null
        paint.color = when {
            tone == Tone.GREY -> shown.face
            pressed -> darken(tone.face)
            lit -> tone.light
            else -> tone.face
        }
        canvas.drawPath(path, paint)
        canvas.withClip(path) {
            paint.shader = sides
            canvas.drawRect(face, paint)
            paint.shader = null
            val line = 2 * density
            paint.color = if (pressed) shown.dark else shown.light
            canvas.drawRect(face.left, face.top, face.right, face.top + line, paint)
            paint.color = SHADOW
            canvas.drawRect(face.left, face.bottom - line * 0.75f, face.right, face.bottom, paint)
        }
        if (caret) {
            paint.color = Cccp.HEADING
            canvas.drawPath(caretPath, paint)
        }
    }

    private fun glow(fill: Int, lit: Boolean) = glowPaint.also {
        it.color = fill
        it.setShadowLayer(MARGIN * density, 0f, 0f, if (lit) tone.glow else SHADOW)
    }

    private fun darken(color: Int) = Color.rgb((Color.red(color) * DARKEN).toInt(), (Color.green(color) * DARKEN).toInt(),
                                                (Color.blue(color) * DARKEN).toInt())

    companion object {
        const val MARGIN = 3f
        const val TIP = 12f
        private const val SIDE = 0x88000000.toInt()
        private const val SHADOW = 0xCC000000.toInt()
        private const val DARKEN = 0.82f
    }
}

@SuppressLint("ViewConstructor", "AppCompatCustomView")
open class FButton(context: Context, label: CharSequence, tone: Tone = Tone.GREY, arrow: Arrow = Arrow.NONE,
                   size: Float = 16f) : Button(context) {
    protected val bevel = ButtonDrawable(context, tone, arrow)
    var tone by bevel::tone
    var caret by bevel::caret

    init {
        background = bevel
        text = label
        isAllCaps = false
        stateListAnimator = null
        minHeight = 0; minimumHeight = 0; minWidth = 0; minimumWidth = 0
        includeFontPadding = false
        gravity = Gravity.CENTER
        setTextColor(Cccp.HEADING)
        typeface = Cccp.font(context, if (tone == Tone.GREY) 600 else 700)
        setTextSize(TypedValue.COMPLEX_UNIT_PX, Cccp.snap(context, size))
        maxLines = 1
        Cccp.shade(this)
        val side = context.dpi(8)
        val tip = context.dpi(ButtonDrawable.TIP.toInt())
        setPadding(side + if (arrow == Arrow.LEFT) tip else 0, 0, side + if (arrow == Arrow.RIGHT) tip else 0, 0)
    }

    override fun setEnabled(enabled: Boolean) {
        super.setEnabled(enabled)
        val sprites = GuiSprites.get(context) != null
        alpha = if (enabled || sprites) 1f else 0.45f
        setTextColor(if (enabled || !sprites) Cccp.HEADING else Cccp.FAINT)
    }
}

fun button(context: Context, text: CharSequence, tone: Tone = Tone.GREY, arrow: Arrow = Arrow.NONE, size: Float = 16f,
           onClick: () -> Unit) = FButton(context, text, tone, arrow, size).apply { setOnClickListener { onClick() } }

@SuppressLint("ViewConstructor")
class Choice(context: Context, labels: List<String>, width: Int = 112, onSelect: (Int) -> Unit) : LinearLayout(context) {
    private val buttons = labels.mapIndexed { i, label ->
        add(button(context, label, size = 15f) { selected = i; onSelect(i) }, width, SMALL_HEIGHT, start = if (i > 0) 2 else 0)
    }
    var selected = -1
        set(value) {
            field = value
            buttons.forEachIndexed { i, button ->
                button.tone = if (i == value) Tone.ORANGE else Tone.GREY
                button.setTextColor(if (i == value) Cccp.HEADING else Cccp.FAINT)
            }
        }
}

fun checkBox(context: Context, checked: Boolean, onChange: (Boolean) -> Unit) = CheckBox(context).apply {
    buttonDrawable = CheckDrawable(context)
    background = null
    minimumHeight = context.dpi(34)   // the box is small, the place to tap isn't
    minimumWidth = context.dpi(34)
    isChecked = checked
    setOnCheckedChangeListener { _, value -> onChange(value) }
}

private class CheckDrawable(context: Context) : ButtonDrawable(context, Tone.GREY) {
    private val size = 7 * Math.round(context.dpi(16) / 7f)   // a whole multiple of the skin's 7 px box
    private val checked get() = android.R.attr.state_checked in state
    private val tick = Path()
    private val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Cccp.HEADING
        style = Paint.Style.STROKE
        strokeWidth = 3.2f * density
        strokeCap = Paint.Cap.SQUARE
    }

    override fun getIntrinsicWidth() = size
    override fun getIntrinsicHeight() = size

    override fun onBoundsChange(bounds: Rect) {
        super.onBoundsChange(bounds)
        val s = face.width()
        tick.reset()
        tick.moveTo(face.left + s * 0.22f, face.top + s * 0.52f)
        tick.lineTo(face.left + s * 0.42f, face.top + s * 0.71f)
        tick.lineTo(face.left + s * 0.79f, face.top + s * 0.31f)
    }

    override fun drawSprites(canvas: Canvas, sheet: GuiSheet) {
        canvas.drawBitmap(sheet.checkbox[sheetState()], null, bounds, sprite)
        if (checked) canvas.drawBitmap(sheet.check, null, bounds, sprite)
    }

    override fun drawPlain(canvas: Canvas) {
        super.drawPlain(canvas)
        if (checked) canvas.drawPath(tick, tickPaint)
    }
}
