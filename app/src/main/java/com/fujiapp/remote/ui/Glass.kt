package com.fujiapp.remote.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.view.View
import androidx.core.graphics.withClip
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * The ground under the chosen one of a few: #4A463E, no line, filling its bounds, square; its word in ecru. (Until 0.21
 * the lit frame, a line over a breath of white; the name is older still.)
 */
class RaisedDrawable(@Suppress("unused") context: Context, @Suppress("unused") private val radius: Float) : Drawable() {
    private val p = Paint().apply { color = Nova.PICKED }

    override fun draw(canvas: Canvas) = canvas.drawRect(bounds, p)

    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(colorFilter: ColorFilter?) = Unit
    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/**
 * A bar that floats over the page (a notice, a "Saving…" tag): #2B2925, a step above the cards it covers, square, no
 * line. (Until 3.0 frosted glass.)
 */
class BarDrawable(@Suppress("unused") context: Context, @Suppress("unused") private val radius: Float) : Drawable() {
    private val p = Paint().apply { color = 0xFF2B2925.toInt() }

    override fun draw(canvas: Canvas) = canvas.drawRect(bounds, p)

    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(colorFilter: ColorFilter?) = Unit
    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/**
 * A status dot: a small square of its colour, a third of its bounds, centred, no glow. Sage when fine, clay when it
 * needs a look or while something's live, #7F796F when off.
 */
class LedDrawable(var color: Int) : Drawable() {
    private val p = Paint()

    override fun draw(canvas: Canvas) {
        val b = bounds
        val r = min(b.width(), b.height()) / 6f
        if (r <= 0f) return
        p.color = color
        canvas.drawRect(b.exactCenterX() - r, b.exactCenterY() - r, b.exactCenterX() + r, b.exactCenterY() + r, p)
    }

    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(colorFilter: ColorFilter?) = Unit
    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/**
 * The shutter: the page's main action, so the round button filled in burnt sienna (#8B5333), inside a 1 px #5C574E
 * ring at the view's edge, filling its bounds. Pressed, the disc is #60402E; busy, the caller fades it.
 */
class ShutterDrawable(context: Context, private val pressed: Boolean = false) : Drawable() {
    private val d = context.resources.displayMetrics.density
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = max(1f, Math.round(d).toFloat())
        color = Nova.BORDER_STRONG
    }
    private val disc = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (pressed) Nova.FILL_DOWN else Nova.FILL }

    override fun draw(canvas: Canvas) {
        val b = bounds
        if (b.width() <= 0 || b.height() <= 0) return
        val cx = b.exactCenterX()
        val cy = b.exactCenterY()
        val outer = min(b.width(), b.height()) / 2f
        canvas.drawCircle(cx, cy, outer - ring.strokeWidth / 2, ring)
        canvas.drawCircle(cx, cy, outer * 0.8f, disc)
    }

    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(colorFilter: ColorFilter?) = Unit
    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/**
 * An on/off switch, square, after Nova's switch: off, a #2B2925 cell with a grey square at its start; on,
 * #4A463E with a clay square at its end. No line. The square slides between them (240 ms).
 * It fills its bounds.
 */
@SuppressLint("ViewConstructor") // made in code only
class GlassSwitch(c: Context) : View(c) {
    private val d = c.resources.displayMetrics.density
    private val track = RectF()
    private val knob = RectF()
    private val p = Paint()
    private var at = 0f
    private var slide: android.animation.ValueAnimator? = null

    var checked = false
        set(value) {
            if (field == value) return
            field = value
            slide?.cancel()
            val to = if (value) 1f else 0f
            if (isAttachedToWindow && isShown) {
                slide = android.animation.ValueAnimator.ofFloat(at, to).apply {
                    duration = 240
                    interpolator = Theme.ease()
                    addUpdateListener {
                        at = it.animatedValue as Float
                        invalidate()
                    }
                    start()
                }
            } else {
                at = to
                invalidate()
            }
        }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension((48 * d).roundToInt(), (28 * d).roundToInt())
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        track.set(0f, 0f, w.toFloat(), h.toFloat())
    }

    override fun onDraw(canvas: Canvas) {
        p.color = Scene.mix(0xFF2B2925.toInt(), Nova.PICKED, at)
        canvas.drawRect(track, p)
        val k = track.height() - 10 * d
        val x = track.left + 5 * d + (track.width() - 10 * d - k) * at
        knob.set(x, track.centerY() - k / 2, x + k, track.centerY() + k / 2)
        p.color = Scene.mix(Nova.DIM, Nova.KEY, at)
        canvas.drawRect(knob, p)
    }
}

/**
 * A ring of ticks, like a gauge on the driver display: [COUNT] ticks over 270°, lit in stone up to [fraction], the last
 * lit one in clay; the rest #2A2824. Square ends, no glow.
 */
@SuppressLint("ViewConstructor") // made in code only
class LedRing(c: Context) : View(c) {
    private val d = c.resources.displayMetrics.density
    private val lamp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.BUTT
    }

    var fraction: Float? = null
        set(value) {
            field = value
            invalidate()
        }

    init {
        lamp.strokeWidth = 2.4f * d
    }

    override fun onDraw(canvas: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val outer = min(cx, cy) - 8 * d
        val inner = outer - 14 * d
        val lit = ((fraction ?: 0f).coerceIn(0f, 1f) * COUNT).roundToInt()
        for (k in 0 until COUNT) {
            val a = Math.toRadians(-225.0 + k * 270.0 / (COUNT - 1))
            val x1 = cx + inner * cos(a).toFloat()
            val y1 = cy + inner * sin(a).toFloat()
            val x2 = cx + outer * cos(a).toFloat()
            val y2 = cy + outer * sin(a).toFloat()
            lamp.color = when {
                k == lit - 1 -> Nova.KEY
                k < lit -> Nova.STONE
                else -> Nova.BORDER_SOFT
            }
            canvas.drawLine(x1, y1, x2, y2, lamp)
        }
    }

    private companion object {
        const val COUNT = 60
    }
}

/**
 * A round button's face (44): a disc on the raised ground, #36332D while held, no ring; and, when [run], a clay light
 * that runs once round its edge (760 ms), fading as it goes: Nova's round button.
 */
class RingDrawable(context: Context) : Drawable() {
    private val d = context.resources.displayMetrics.density
    private val face = Paint(Paint.ANTI_ALIAS_FLAG)
    private val light = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = max(1.5f, 1.5f * d)
    }
    private val oval = RectF()
    private var pressed = false
    private var started = -1L

    /** Runs the light once round the ring. */
    fun run() {
        started = android.os.SystemClock.uptimeMillis()
        invalidateSelf()
    }

    override fun isStateful() = true

    override fun onStateChange(state: IntArray): Boolean {
        val now = state.contains(android.R.attr.state_pressed)
        if (now == pressed) return false
        pressed = now
        invalidateSelf()
        return true
    }

    override fun draw(canvas: Canvas) {
        val b = bounds
        if (b.width() <= 0 || b.height() <= 0) return
        val r = min(b.width(), b.height()) / 2f
        oval.set(b.exactCenterX() - r, b.exactCenterY() - r, b.exactCenterX() + r, b.exactCenterY() + r)
        face.color = if (pressed) Nova.CHOSEN else Nova.RAISED
        canvas.drawOval(oval, face)
        if (started < 0) return
        val t = (android.os.SystemClock.uptimeMillis() - started) / RUN
        if (t >= 1f) {
            started = -1
            return
        }
        val e = 1f - (1f - t) * (1f - t) // ease-out
        val head = -90f + 360f * e
        oval.inset(light.strokeWidth / 2, light.strokeWidth / 2)
        val fade = if (t < 0.75f) 1f else 1f - (t - 0.75f) / 0.25f
        light.shader = android.graphics.SweepGradient(oval.centerX(), oval.centerY(),
            intArrayOf(0x00C18B68, Scene.alpha(Nova.KEY, fade)), floatArrayOf(0f, 0.25f))
        canvas.save()
        canvas.rotate(head - 90f, oval.centerX(), oval.centerY())
        canvas.drawArc(oval, 0f, 90f, false, light)
        canvas.restore()
        invalidateSelf()
    }

    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(colorFilter: ColorFilter?) = Unit
    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    private companion object {
        const val RUN = 760f
    }
}

/** A rectangle with rounded corners of [radius] (reduced to fit). */
fun roundedPath(path: android.graphics.Path, r: RectF, radius: Float) {
    path.reset()
    if (r.width() <= 0f || r.height() <= 0f) return
    val rad = min(radius, min(r.width(), r.height()) / 2).coerceAtLeast(0f)
    path.addRoundRect(r, rad, rad, android.graphics.Path.Direction.CW)
}

/**
 * A plain rounded box: a fill and an optional hairline (Nova.box), for small solid shapes. It can be copied
 * ([getConstantState]): Material's slider copies the thumb it's given, and a drawable that can't be copied crashes it.
 */
class RoundedDrawable(private val fill: Int, private val stroke: Int, private val strokeWidth: Float, private val radius: Float) : Drawable() {
    private val state = object : ConstantState() {
        override fun newDrawable(): Drawable = RoundedDrawable(fill, stroke, strokeWidth, radius)
        override fun getChangingConfigurations(): Int = 0
    }

    override fun getConstantState(): ConstantState = state

    private val path = android.graphics.Path()
    private val edge = android.graphics.Path()
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onBoundsChange(bounds: Rect) {
        val r = RectF(bounds)
        roundedPath(path, r, radius)
        val h = strokeWidth / 2
        roundedPath(edge, RectF(r.left + h, r.top + h, r.right - h, r.bottom - h), max(0f, radius - h))
    }

    override fun draw(canvas: Canvas) {
        if (fill ushr 24 != 0) {
            p.style = Paint.Style.FILL
            p.color = fill
            canvas.drawPath(path, p)
        }
        if (stroke ushr 24 != 0 && strokeWidth > 0f) {
            p.style = Paint.Style.STROKE
            p.strokeWidth = strokeWidth
            p.color = stroke
            canvas.drawPath(edge, p)
        }
    }

    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(colorFilter: ColorFilter?) = Unit
    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/** A frame whose children are clipped to rounded corners, on a ground colour (pictures set into glass). */
@SuppressLint("ViewConstructor") // made in code only
class RoundedFrame(c: Context, private val radius: Float, ground: Int = 0xFF000000.toInt()) : android.widget.FrameLayout(c) {
    private val clip = android.graphics.Path()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ground }

    init {
        setWillNotDraw(false)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        roundedPath(clip, RectF(0f, 0f, w.toFloat(), h.toFloat()), radius)
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawPath(clip, paint)
    }

    override fun dispatchDraw(canvas: Canvas) {
        canvas.withClip(clip) { super.dispatchDraw(this) }
    }
}
