package com.fujiapp.remote.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.graphics.PathParser
import androidx.core.graphics.withTranslation
import com.fujiapp.remote.ui.LineIcon.Kind

/** Layout pieces: a card's readings, the setting tiles, the icons. The look is Nova's (see [Nova]). */
object Layouts {
    /** Figures side by side, each under its name ("SHOTS 4,812 · POWER On · WI-FI Off"). */
    fun figures(c: Context, said: List<Pair<String, String>>): View = Kit.row(c).apply {
        gravity = Gravity.TOP
        said.forEach { (name, value) ->
            addView(Kit.column(c).apply {
                addView(Kit.label(c, name))
                addView(Kit.figure(c, value, Nova.NAME).apply {
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                }, Kit.lp(top = Nova.dpi(c, 4)))
            }, Kit.lp(0, weight = 1f))
        }
    }

    /**
     * A tile: an icon, the setting's value, and what it is under them (Leica's Format / Looks / Flash / Timer grid).
     */
    class Tile(c: Context, icon: LineIcon.Kind, caption: String, onClick: () -> Unit) {
        private val valueText = Kit.text(c, "", Nova.LABEL, Nova.TEXT_SOFT).apply {
            gravity = Gravity.CENTER
            maxLines = 1
            Nova.autoSize(this, 8f, Nova.LABEL)
        }
        val view: View = Kit.column(c).apply {
            gravity = Gravity.CENTER
            background = Nova.cardPressable(c)
            setPadding(Nova.dpi(c, 4), Nova.dpi(c, 12), Nova.dpi(c, 4), Nova.dpi(c, 12))
            addView(LineIcon(c, icon, Nova.KEY), LinearLayout.LayoutParams(Nova.dpi(c, 20), Nova.dpi(c, 20)))
            addView(valueText, LinearLayout.LayoutParams(Kit.MATCH, Nova.dpi(c, 16)).apply { topMargin = Nova.dpi(c, 8) })
            isClickable = true
            isFocusable = true
            contentDescription = caption
            setOnClickListener {
                Nova.feel(it)
                onClick()
            }
        }

        fun set(value: String) {
            valueText.text = value
        }

        fun enable(on: Boolean) = Kit.setEnabled(view, on)
    }

    /**
     * Readings: each label over its value, two to a line (a long one takes the line), hairlines between lines.
     */
    fun fieldGrid(c: Context, rows: List<Pair<String, String>>): View = Kit.column(c).apply {
        val m = c.resources.displayMetrics
        val half = (m.widthPixels - 2 * Nova.dpi(c, Nova.page(c)) - 2 * Nova.dpi(c, 16)) / 2 - Nova.dpi(c, 8)
        val label = Kit.label(c, "")
        val value = Kit.text(c, "", Nova.NAME)
        fun wide(r: Pair<String, String>) = value.paint.measureText(r.second) > half || label.paint.measureText(r.first.uppercase()) > half
        val lines = mutableListOf<List<Pair<String, String>>>()
        var pending: Pair<String, String>? = null
        for (r in rows) {
            val held = pending
            when {
                wide(r) -> {
                    held?.let { lines += listOf(it) }
                    pending = null
                    lines += listOf(r)
                }
                held == null -> pending = r
                else -> {
                    lines += listOf(held, r)
                    pending = null
                }
            }
        }
        pending?.let { lines += listOf(it) }
        lines.forEachIndexed { i, line ->
            if (i > 0) addView(Kit.hairline(c))
            addView(Kit.row(c).apply {
                setPadding(0, Nova.dpi(c, 12), 0, Nova.dpi(c, 12))
                gravity = Gravity.TOP
                line.forEachIndexed { k, r -> addView(field(c, r.first, r.second), Kit.lp(0, weight = 1f).apply { if (k > 0) marginStart = Nova.dpi(c, 16) }) }
            })
        }
    }

    private fun field(c: Context, label: String, value: String): View = Kit.column(c).apply {
        addView(Kit.label(c, label))
        addView(Kit.text(c, value, Nova.NAME).apply { setTextIsSelectable(true) }, Kit.lp(top = Nova.dpi(c, 4)))
    }

    /** Tiles in a row of equal widths, the foot of a group ([Kit.part]). */
    fun tileRow(c: Context, tiles: List<Tile>): View = Kit.row(c).apply {
        tiles.forEachIndexed { i, t ->
            val corners = "ii" + (if (i == tiles.lastIndex) "o" else "i") + (if (i == 0) "o" else "i")
            t.view.background = Nova.pressable(Kit.part(c, Theme.CARD, corners), Kit.part(c, Nova.PRESS, corners))
            addView(t.view, Kit.lp(0, weight = 1f).apply { if (i > 0) marginStart = Nova.dpi(c, 4) })
        }
    }
}

/**
 * The app's icon set, solid: filled shapes with their details cut out (a camera's lens, a film's
 * sprocket holes), and square-capped strokes for the few glyphs that are lines by nature
 * (chevrons, close, plus, check). One colour, drawn in code (no artwork), crisp at any size and
 * taking any tint. Used as a view ([LineIcon]) or inside buttons ([IconDrawable]).
 */
class IconDrawable(private val kind: LineIcon.Kind, color: Int, private val context: Context) : android.graphics.drawable.Drawable() {
    var lineColor: Int = color
        set(value) {
            field = value
            invalidateSelf()
        }

    private val solid = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val bold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.SQUARE
        strokeJoin = Paint.Join.MITER
    }
    /** The filled part, holes cut out; and the bold strokes. Built when the size changes. */
    private val shape = Path()
    private val strokes = Path()
    private var alphaValue = 255

    override fun onBoundsChange(bounds: android.graphics.Rect) {
        build(bounds.width().toFloat(), bounds.height().toFloat())
    }

    override fun draw(canvas: Canvas) {
        val b = bounds
        if (b.width() <= 0 || b.height() <= 0) return
        solid.color = lineColor
        solid.alpha = alphaValue
        bold.color = lineColor
        bold.alpha = alphaValue
        canvas.withTranslation(b.left.toFloat(), b.top.toFloat()) {
            drawPath(shape, solid)
            drawPath(strokes, bold)
        }
    }

    // ---- building, in units of the icon's size from its centre ----
    private var s = 0f
    private var ox = 0f
    private var oy = 0f
    private fun x(u: Float) = ox + u * s
    private fun y(u: Float) = oy + u * s

    private fun rr(l: Float, t: Float, r: Float, b: Float, rad: Float) = Path().apply {
        addRoundRect(RectF(x(l), y(t), x(r), y(b)), rad * s, rad * s, Path.Direction.CW)
    }

    private fun circle(cx: Float, cy: Float, r: Float) = Path().apply { addCircle(x(cx), y(cy), r * s, Path.Direction.CW) }

    private fun poly(vararg pts: Float) = Path().apply {
        moveTo(x(pts[0]), y(pts[1]))
        var i = 2
        while (i < pts.size) {
            lineTo(x(pts[i]), y(pts[i + 1]))
            i += 2
        }
        close()
    }

    /** A bar of [w] from one point to another, as a filled shape (for slits cut into a disc). */
    private fun bar(x0: Float, y0: Float, x1: Float, y1: Float, w: Float): Path {
        val dx = x1 - x0
        val dy = y1 - y0
        val len = kotlin.math.sqrt(dx * dx + dy * dy).coerceAtLeast(1e-4f)
        val nx = -dy / len * w / 2
        val ny = dx / len * w / 2
        return poly(x0 + nx, y0 + ny, x1 + nx, y1 + ny, x1 - nx, y1 - ny, x0 - nx, y0 - ny)
    }

    private fun add(p: Path) = shape.op(p, Path.Op.UNION)
    private fun cut(p: Path) = shape.op(p, Path.Op.DIFFERENCE)
    private fun line(x0: Float, y0: Float, x1: Float, y1: Float) {
        strokes.moveTo(x(x0), y(y0))
        strokes.lineTo(x(x1), y(y1))
    }

    private fun arc(cx: Float, cy: Float, r: Float, start: Float, sweep: Float) {
        strokes.arcTo(RectF(x(cx - r), y(cy - r), x(cx + r), y(cy + r)), start, sweep, true)
    }

    private fun build(w: Float, h: Float) {
        shape.reset()
        strokes.reset()
        if (w <= 0f || h <= 0f) return
        s = minOf(w, h)
        ox = w / 2
        oy = h / 2
        bold.strokeWidth = maxOf(2f, s * 0.12f)
        when (kind) {
            Kind.SHOTS -> {
                add(rr(-0.45f, -0.24f, 0.45f, 0.36f, 0.1f))
                add(poly(-0.2f, -0.23f, -0.12f, -0.38f, 0.12f, -0.38f, 0.2f, -0.23f))
                cut(circle(0f, 0.06f, 0.18f))
                add(circle(0f, 0.06f, 0.09f))
            }
            Kind.POWER -> {
                bold.strokeWidth = maxOf(2f, s * 0.13f)
                arc(0f, 0.04f, 0.36f, -55f, 290f)
                line(0f, -0.44f, 0f, -0.02f)
            }
            Kind.WIFI -> {
                // A fan of three bands, the camera's Wi-Fi.
                for (k in 1..2) arc(0f, 0.3f, 0.2f * k + 0.06f, -135f, 90f)
                add(circle(0f, 0.3f, 0.09f))
            }
            Kind.CHIP -> {
                add(rr(-0.28f, -0.28f, 0.28f, 0.28f, 0.07f))
                cut(rr(-0.11f, -0.11f, 0.11f, 0.11f, 0.03f))
                bold.strokeWidth = maxOf(1.5f, s * 0.08f)
                for (k in -1..1) {
                    val o = k * 0.14f
                    line(o, -0.3f, o, -0.44f); line(o, 0.3f, o, 0.44f)
                    line(-0.3f, o, -0.44f, o); line(0.3f, o, 0.44f, o)
                }
            }
            Kind.FILM -> {
                add(rr(-0.32f, -0.44f, 0.32f, 0.44f, 0.06f))
                cut(rr(-0.13f, -0.32f, 0.13f, 0.32f, 0.03f))
                for (k in -2..2) {
                    val c = k * 0.16f
                    cut(rr(-0.27f, c - 0.04f, -0.19f, c + 0.04f, 0.015f))
                    cut(rr(0.19f, c - 0.04f, 0.27f, c + 0.04f, 0.015f))
                }
            }
            Kind.WB -> {
                add(circle(0f, 0f, 0.21f))
                bold.strokeWidth = maxOf(1.8f, s * 0.1f)
                for (k in 0 until 8) {
                    val a = Math.toRadians(k * 45.0)
                    val c = Math.cos(a).toFloat()
                    val sn = Math.sin(a).toFloat()
                    line(c * 0.32f, sn * 0.32f, c * 0.44f, sn * 0.44f)
                }
            }
            Kind.FLASH -> add(poly(0.1f, -0.46f, -0.24f, 0.08f, 0f, 0.08f, -0.1f, 0.46f, 0.25f, -0.1f, 0.01f, -0.1f))
            Kind.TIMER -> {
                add(circle(0f, 0.07f, 0.37f))
                cut(rr(-0.045f, -0.16f, 0.045f, 0.11f, 0.045f))
                add(rr(-0.11f, -0.47f, 0.11f, -0.37f, 0.04f))
            }
            Kind.FOCUS -> {
                bold.strokeWidth = maxOf(2f, s * 0.11f)
                val e = 0.4f
                val l = 0.16f
                for ((dx, dy) in listOf(-1 to -1, 1 to -1, -1 to 1, 1 to 1)) {
                    val px = dx * e
                    val py = dy * e
                    strokes.moveTo(x(px - dx * l), y(py))
                    strokes.lineTo(x(px), y(py))
                    strokes.lineTo(x(px), y(py - dy * l))
                }
                add(circle(0f, 0f, 0.1f))
            }
            Kind.ISO -> {
                add(rr(-0.45f, -0.28f, 0.45f, 0.28f, 0.08f))
                val text = Path()
                val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = Nova.bold(context)
                    textSize = s * 0.3f
                    textAlign = Paint.Align.CENTER
                }
                tp.getTextPath("ISO", 0, 3, ox, oy + s * 0.105f, text)
                cut(text)
            }
            Kind.BATTERY -> {
                add(rr(-0.44f, -0.22f, 0.34f, 0.22f, 0.07f))
                add(rr(0.36f, -0.09f, 0.45f, 0.09f, 0.03f))
            }
            Kind.MACRO -> {
                for (k in 0 until 5) {
                    val a = Math.toRadians(k * 72.0 - 90)
                    add(circle(Math.cos(a).toFloat() * 0.17f, -0.1f + Math.sin(a).toFloat() * 0.17f, 0.13f))
                }
                cut(circle(0f, -0.1f, 0.06f))
                bold.strokeWidth = maxOf(1.8f, s * 0.09f)
                line(0f, 0.18f, 0f, 0.46f)
            }
            Kind.GAUGE -> {
                val ring = circle(0f, 0.1f, 0.45f).apply { op(circle(0f, 0.1f, 0.28f), Path.Op.DIFFERENCE) }
                val pie = Path().apply {
                    moveTo(x(0f), y(0.1f))
                    arcTo(RectF(x(-0.6f), y(-0.5f), x(0.6f), y(0.7f)), 160f, 220f)
                    close()
                }
                ring.op(pie, Path.Op.INTERSECT)
                add(ring)
                add(bar(0f, 0.1f, 0.19f, -0.11f, 0.09f))
                add(circle(0f, 0.1f, 0.08f))
            }
            Kind.ARCHIVE -> {
                add(rr(-0.45f, -0.38f, 0.45f, -0.15f, 0.06f))
                add(rr(-0.38f, -0.1f, 0.38f, 0.42f, 0.06f))
                cut(rr(-0.13f, 0.03f, 0.13f, 0.11f, 0.04f))
            }
            Kind.GEAR -> {
                add(circle(0f, 0f, 0.31f))
                for (k in 0 until 8) {
                    val a = Math.toRadians(k * 45.0)
                    add(bar(Math.cos(a).toFloat() * 0.22f, Math.sin(a).toFloat() * 0.22f, Math.cos(a).toFloat() * 0.45f, Math.sin(a).toFloat() * 0.45f, 0.15f))
                }
                cut(circle(0f, 0f, 0.13f))
            }
            Kind.CHEVRON_LEFT -> {
                bold.strokeWidth = maxOf(2.4f, s * 0.15f)
                line(0.12f, -0.28f, -0.15f, 0f); line(-0.15f, 0f, 0.12f, 0.28f)
            }
            Kind.CHEVRON_RIGHT -> {
                bold.strokeWidth = maxOf(2.4f, s * 0.15f)
                line(-0.12f, -0.28f, 0.15f, 0f); line(0.15f, 0f, -0.12f, 0.28f)
            }
            Kind.CLOSE -> {
                bold.strokeWidth = maxOf(2.2f, s * 0.13f)
                line(-0.25f, -0.25f, 0.25f, 0.25f); line(0.25f, -0.25f, -0.25f, 0.25f)
            }
            Kind.PLUS -> {
                bold.strokeWidth = maxOf(2.2f, s * 0.13f)
                line(-0.3f, 0f, 0.3f, 0f); line(0f, -0.3f, 0f, 0.3f)
            }
            Kind.MINUS -> {
                bold.strokeWidth = maxOf(2.2f, s * 0.13f)
                line(-0.3f, 0f, 0.3f, 0f)
            }
            Kind.CHECK -> {
                bold.strokeWidth = maxOf(2.2f, s * 0.14f)
                strokes.moveTo(x(-0.3f), y(0.02f))
                strokes.lineTo(x(-0.08f), y(0.23f))
                strokes.lineTo(x(0.31f), y(-0.22f))
            }
            Kind.REFRESH -> {
                arc(0f, 0.02f, 0.32f, -50f, 290f)
                add(poly(0.1f, -0.44f, 0.4f, -0.3f, 0.14f, -0.12f))
            }
            Kind.SHARE -> {
                add(poly(0f, -0.46f, 0.2f, -0.24f, -0.2f, -0.24f))
                add(rr(-0.36f, -0.08f, 0.36f, 0.44f, 0.08f))
                cut(rr(-0.24f, -0.12f, 0.24f, 0.3f, 0.03f))
                add(rr(-0.055f, -0.3f, 0.055f, 0.12f, 0.03f))
            }
            Kind.TRASH -> {
                add(rr(-0.4f, -0.33f, 0.4f, -0.22f, 0.04f))
                add(rr(-0.13f, -0.45f, 0.13f, -0.3f, 0.04f))
                add(poly(-0.31f, -0.17f, 0.31f, -0.17f, 0.25f, 0.44f, -0.25f, 0.44f))
                cut(rr(-0.12f, -0.07f, -0.05f, 0.32f, 0.03f))
                cut(rr(0.05f, -0.07f, 0.12f, 0.32f, 0.03f))
            }
            Kind.DOWNLOAD, Kind.UPLOAD -> {
                val down = kind == Kind.DOWNLOAD
                if (down) {
                    add(rr(-0.07f, -0.44f, 0.07f, 0.0f, 0.04f))
                    add(poly(-0.24f, -0.04f, 0.24f, -0.04f, 0f, 0.22f))
                } else {
                    add(rr(-0.07f, -0.18f, 0.07f, 0.24f, 0.04f))
                    add(poly(-0.24f, -0.14f, 0.24f, -0.14f, 0f, -0.42f))
                }
                add(rr(-0.4f, 0.32f, 0.4f, 0.44f, 0.05f))
            }
            Kind.APERTURE -> {
                add(circle(0f, 0f, 0.45f))
                // Six blades: a hexagon in the middle and a slit from each corner to the rim.
                val hex = FloatArray(12)
                for (k in 0 until 6) {
                    val a = Math.toRadians(k * 60.0 + 30)
                    hex[2 * k] = Math.cos(a).toFloat() * 0.15f
                    hex[2 * k + 1] = Math.sin(a).toFloat() * 0.15f
                }
                cut(poly(*hex))
                for (k in 0 until 6) {
                    val t = Math.toRadians(k * 60.0 + 120)
                    val x0 = hex[2 * k]
                    val y0 = hex[2 * k + 1]
                    cut(bar(x0, y0, x0 + Math.cos(t).toFloat() * 0.5f, y0 + Math.sin(t).toFloat() * 0.5f, 0.05f))
                }
                shape.op(circle(0f, 0f, 0.45f), Path.Op.INTERSECT)
            }
            Kind.BLUETOOTH -> {
                bold.strokeWidth = maxOf(2f, s * 0.11f)
                strokes.moveTo(x(-0.22f), y(-0.2f))
                strokes.lineTo(x(0.2f), y(0.18f))
                strokes.lineTo(x(0f), y(0.42f))
                strokes.lineTo(x(0f), y(-0.42f))
                strokes.lineTo(x(0.2f), y(-0.18f))
                strokes.lineTo(x(-0.22f), y(0.2f))
            }
            Kind.LOG -> {
                add(rr(-0.33f, -0.43f, 0.33f, 0.43f, 0.08f))
                for (k in -1..1) cut(rr(-0.18f, k * 0.17f - 0.035f, 0.18f, k * 0.17f + 0.035f, 0.035f))
            }
            Kind.PIN -> {
                add(Path().apply {
                    moveTo(x(0f), y(0.45f))
                    cubicTo(x(-0.52f), y(-0.02f), x(-0.26f), y(-0.47f), x(0f), y(-0.44f))
                    cubicTo(x(0.26f), y(-0.47f), x(0.52f), y(-0.02f), x(0f), y(0.45f))
                    close()
                })
                cut(circle(0f, -0.12f, 0.12f))
            }
            Kind.LAB -> {
                add(poly(-0.12f, -0.36f, -0.12f, -0.08f, -0.38f, 0.38f, 0.38f, 0.38f, 0.12f, -0.08f, 0.12f, -0.36f))
                add(rr(-0.2f, -0.46f, 0.2f, -0.35f, 0.04f))
                cut(rr(-0.18f, 0.12f, 0.18f, 0.18f, 0.03f))
            }
            Kind.LIBRARY -> {
                add(rr(-0.4f, -0.38f, -0.24f, 0.4f, 0.04f))
                add(rr(-0.18f, -0.38f, -0.02f, 0.4f, 0.04f))
                add(poly(0.06f, -0.33f, 0.2f, -0.37f, 0.42f, 0.36f, 0.28f, 0.4f))
            }
            Kind.PHOTOS -> {
                add(rr(-0.45f, -0.35f, 0.45f, 0.35f, 0.09f))
                cut(rr(-0.33f, -0.23f, 0.33f, 0.23f, 0.03f))
                add(poly(-0.33f, 0.23f, -0.33f, 0.12f, -0.14f, -0.06f, 0.04f, 0.12f, 0.15f, 0.02f, 0.33f, 0.17f, 0.33f, 0.23f))
                add(circle(0.17f, -0.1f, 0.06f))
            }
            Kind.REMOTE -> {
                add(rr(-0.43f, -0.2f, 0.43f, 0.36f, 0.1f))
                cut(circle(0f, 0.08f, 0.15f))
                add(circle(0f, 0.08f, 0.07f))
                add(rr(-0.18f, -0.42f, 0.18f, -0.31f, 0.04f))
            }
        }
    }

    override fun setAlpha(alpha: Int) {
        alphaValue = alpha
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) {
        solid.colorFilter = colorFilter
        bold.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = android.graphics.PixelFormat.TRANSLUCENT
}

/** An icon from the set as a view; it draws inside its padding, so a bubble background can frame it. */
@SuppressLint("ViewConstructor") // made in code only
class LineIcon(c: Context, kind: Kind, color: Int = Nova.TEXT_SOFT) : View(c) {
    enum class Kind {
        SHOTS, POWER, WIFI, CHIP, FILM, WB, FLASH, TIMER, FOCUS, ISO, BATTERY, MACRO, GAUGE, ARCHIVE, GEAR,
        CHEVRON_LEFT, CHEVRON_RIGHT, CLOSE, PLUS, MINUS, REFRESH, SHARE, TRASH, DOWNLOAD, UPLOAD, APERTURE,
        BLUETOOTH, LOG, PIN, LAB, LIBRARY, CHECK, PHOTOS, REMOTE,
    }

    private val icon = IconDrawable(kind, color, c)

    /** The line colour (the tab bar dims the icons it isn't on). */
    var tint: Int
        get() = icon.lineColor
        set(value) {
            icon.lineColor = value
            invalidate()
        }

    override fun onDraw(canvas: Canvas) {
        icon.setBounds(paddingLeft, paddingTop, width - paddingRight, height - paddingBottom)
        icon.draw(canvas)
    }
}

/**
 * Nova 2's line icons (the Nova_Visuals repository, icons/): drawn on a 24 grid in 1.5 lines, 2 when [chosen], with
 * square ends and mitre joins, in one colour; a few have dots that are always filled (a film's perforations). The tab
 * bar draws its tabs with these, as the other apps do.
 */
@SuppressLint("ViewConstructor") // made in code only
class NovaIcon(c: Context, kind: NovaIcon.Kind, color: Int = Nova.TEXT_SOFT) : View(c) {
    /** Each icon's lines, and its dots, as SVG path data on the 24 grid. */
    enum class Kind(val lines: String, val dots: String? = null) {
        /** Nova's camera. */
        CAMERA("M3 7.5h4l1.5-2.5h7L17 7.5h4v12H3z M8.2 13.5a3.8 3.8 0 1 0 7.6 0a3.8 3.8 0 1 0 -7.6 0Z"),
        /** A strip of film: a frame between two rows of perforations (the recipes). */
        FILM("M3.5 4.5h17v15h-17z M3.5 8.5h17 M3.5 15.5h17",
            "M6 5.75h1.5v1.5H6z M11.25 5.75h1.5v1.5h-1.5z M16.5 5.75H18v1.5h-1.5z " +
                "M6 16.75h1.5v1.5H6z M11.25 16.75h1.5v1.5h-1.5z M16.5 16.75H18v1.5h-1.5z"),
        /** A gauge: three quarters of a dial and its needle (the shutter's wear). */
        GAUGE("M6.3 18.7A8 8 0 1 1 17.7 18.7 M12 13l3.5-3.5"),
        /** An archive box: its lid, the box and a handle (the backups). */
        ARCHIVE("M3.5 4.5h17v4h-17z M5 8.5v11h14v-11 M10 12h4"),
        /** Nova's settings: two sliders. */
        SETTINGS("M4 7h10M18 7h2M4 17h2M10 17h10 M14 4.5h4v5h-4zM6 14.5h4v5H6z"),
    }

    private val lines: Path = PathParser.createPathFromPathData(kind.lines)
    private val dots: Path? = kind.dots?.let { PathParser.createPathFromPathData(it) }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.SQUARE
        strokeJoin = Paint.Join.MITER
        strokeMiter = 10f
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

    /** The colour (the tab bar dims the tabs that aren't open). */
    var tint: Int = color
        set(value) {
            field = value
            invalidate()
        }

    /** Chosen: the lines 2 instead of 1.5 (the open tab). */
    var chosen = false
        set(value) {
            field = value
            invalidate()
        }

    override fun onDraw(canvas: Canvas) {
        val w = width - paddingLeft - paddingRight
        val h = height - paddingTop - paddingBottom
        if (w <= 0 || h <= 0) return
        val s = kotlin.math.min(w, h) / 24f
        canvas.withTranslation(paddingLeft + (w - 24 * s) / 2, paddingTop + (h - 24 * s) / 2) {
            scale(s, s)
            stroke.color = tint
            stroke.strokeWidth = if (chosen) 2f else 1.5f
            drawPath(lines, stroke)
            dots?.let {
                fill.color = tint
                drawPath(it, fill)
            }
        }
    }
}
