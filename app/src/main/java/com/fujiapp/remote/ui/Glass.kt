package com.fujiapp.remote.ui

import android.animation.ValueAnimator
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
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** A status dot: a small square of its colour, filling its bounds, 8 dp ([Nova.led]). */
class LedDrawable(var color: Int) : Drawable() {
    private val p = Paint()

    override fun draw(canvas: Canvas) {
        val b = bounds
        p.color = color
        canvas.drawRect(b, p)
    }

    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(colorFilter: ColorFilter?) = Unit
    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/**
 * Nova's scale: how much of a limit is used. A ruler across the card, a tick for every 2%, longer at every 10%; the ones used
 * are lit in the accent, brightest where the scale starts, and a thin light line marks the value. Under it, where it starts,
 * its middle and its end. The line slides to its place as the chart comes in, landing with the page.
 */
class Scale(private val c: Context) : View(c) {
    private val d = c.resources.displayMetrics.density
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG)
    private val words = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Nova.medium(c)
        textSize = Nova.px(c, Nova.LABEL)
        color = Nova.MUTED
    }
    private var share = 0f
    private var limit = 0L
    private var grown = 1f
    private var coming: ValueAnimator? = null

    fun set(value: Long, limit: Long) {
        this.limit = limit
        share = (value.toFloat() / limit).coerceIn(0f, 1f)
        contentDescription = "${(share * 100).roundToInt()}% of ${count(limit)}"
        if (isAttachedToWindow) come() else invalidate()
    }

    private fun come() {
        coming?.cancel()
        if (!ValueAnimator.areAnimatorsEnabled()) {
            grown = 1f
            invalidate()
            return
        }
        grown = 0f
        coming = ValueAnimator.ofFloat(0f, 1f).apply {
            startDelay = 380
            duration = 820
            interpolator = Theme.ease()
            addUpdateListener { grown = it.animatedValue as Float; invalidate() }
            start()
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        come()
    }

    override fun onDetachedFromWindow() {
        coming?.cancel()
        super.onDetachedFromWindow()
    }

    override fun onMeasure(w: Int, h: Int) = setMeasuredDimension(MeasureSpec.getSize(w), Nova.dpi(c, HEIGHT))

    override fun onDraw(canvas: Canvas) {
        if (limit <= 0) return
        val line = 2.5f * d
        val from = line / 2
        val span = width - line
        val foot = (OVER + TICK) * d
        val at = share * grown
        for (k in 0..STEPS) {
            val part = k / STEPS.toFloat()
            val long = k % 5 == 0
            ink.color = if (part <= at + 1e-4f) Scene.mix(LIT, SPENT, part * 0.77f) else if (long) Nova.BORDER_STRONG else Nova.PICKED
            val x = from + span * part
            canvas.drawRect(x - 0.75f * d, foot - (if (long) TICK else SHORT) * d, x + 0.75f * d, foot, ink)
        }
        val x = from + span * at
        ink.color = MARK
        canvas.drawRect(x - line / 2, 0f, x + line / 2, foot + OVER * d, ink)

        val base = height - words.fontMetrics.descent
        words.textAlign = Paint.Align.LEFT
        canvas.drawText("0", 0f, base, words)
        words.textAlign = Paint.Align.CENTER
        canvas.drawText(count(limit / 2), width / 2f, base, words)
        words.textAlign = Paint.Align.RIGHT
        canvas.drawText(count(limit), width.toFloat(), base, words)
    }

    private fun count(n: Long) = String.format(Locale.getDefault(), "%,d", n)

    private companion object {
        const val STEPS = 50
        const val TICK = 24
        const val SHORT = 16
        /** How far the value's line reaches over the ticks, and under them. */
        const val OVER = 4
        const val HEIGHT = 54
        val LIT = Scene.mix(Theme.CLAY, Theme.FILL, 0.3f)
        val SPENT = Scene.mix(Theme.FILL, Theme.CARD, 0.55f)
        val MARK = Scene.mix(Theme.CLAY, Theme.TEXT, 0.55f)
    }
}

/**
 * A round button's face (44): a disc on the raised ground, a step lighter while held; and, when [run], a light in the accent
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
        face.color = if (pressed) Theme.CHOSEN else Nova.RAISED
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
            intArrayOf(Nova.KEY and 0xFFFFFF, Scene.alpha(Nova.KEY, fade)), floatArrayOf(0f, 0.25f))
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
 * A plain rounded box: a fill and an optional line, for small solid shapes. It can be copied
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

/** A frame whose children are clipped to rounded corners, on a ground colour (pictures set into a card). */
@SuppressLint("ViewConstructor") // made in code only
class RoundedFrame(c: Context, private val radius: Float, ground: Int = Nova.BG) : android.widget.FrameLayout(c) {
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

/**
 * A dial: a ruler that turns under a mark, a tick a step, every third (a whole stop) longer. It follows the finger sideways,
 * ticks at each step it passes and settles on the nearest; [onTurn] gets the steps as they pass, up or down.
 */
@SuppressLint("ViewConstructor") // made in code only
class Dial(c: Context, private val onTurn: (Int) -> Unit) : View(c) {
    private val d = c.resources.displayMetrics.density
    private val slop = android.view.ViewConfiguration.get(c).scaledTouchSlop
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG)
    private var count = 0
    /** Where the mark stands, in steps from the start. */
    private var at = 0f
    /** The step last told of. */
    private var step = 0
    private var truth = 0
    private var moving: ValueAnimator? = null
    private var downX = 0f
    private var lastX = 0f
    private var held = false
    private val settle = Runnable { glide(truth) }

    /** [count] steps, standing at [index]: at once for another dial ([fresh]), else it turns there, unless it's being turned. */
    fun set(count: Int, index: Int, fresh: Boolean) {
        val to = index.coerceIn(0, max(0, count - 1))
        val same = !fresh && count == this.count
        this.count = count
        truth = to
        if (!same) {
            removeCallbacks(settle)
            moving?.cancel()
            held = false
            at = to.toFloat()
            step = to
            invalidate()
        } else if (!held && !waiting) glide(to)
    }

    /** Turned here a moment ago: the camera may still be on its way there. */
    private var turnedAt = 0L
    private val waiting get() = android.os.SystemClock.uptimeMillis() - turnedAt < PATIENCE_MS

    /** A step up or down from a button beside it. */
    fun nudge(by: Int) {
        val to = (step + by).coerceIn(0, max(0, count - 1))
        if (to == step) return
        turned(to)
        glide(to)
        rest()
    }

    private fun turned(to: Int) {
        val by = to - step
        step = to
        turnedAt = android.os.SystemClock.uptimeMillis()
        onTurn(by)
    }

    /** Left alone, it goes back to what the camera says: it may have refused. */
    private fun rest() {
        removeCallbacks(settle)
        postDelayed(settle, PATIENCE_MS)
    }

    private fun glide(to: Int) {
        step = to
        moving?.cancel()
        if (at == to.toFloat()) return
        if (!isAttachedToWindow || !ValueAnimator.areAnimatorsEnabled()) {
            at = to.toFloat()
            invalidate()
            return
        }
        moving = ValueAnimator.ofFloat(at, to.toFloat()).apply {
            duration = 220
            interpolator = Theme.ease()
            addUpdateListener { at = it.animatedValue as Float; invalidate() }
            start()
        }
    }

    @SuppressLint("ClickableViewAccessibility") // the buttons beside it do the same
    override fun onTouchEvent(e: android.view.MotionEvent): Boolean {
        if (!isEnabled || count < 2) return false
        when (e.actionMasked) {
            android.view.MotionEvent.ACTION_DOWN -> {
                downX = e.x
                lastX = e.x
            }
            android.view.MotionEvent.ACTION_MOVE -> {
                if (!held) {
                    if (kotlin.math.abs(e.x - downX) < slop) return true
                    held = true
                    lastX = e.x
                    moving?.cancel()
                    removeCallbacks(settle)
                    parent?.requestDisallowInterceptTouchEvent(true)
                }
                at = (at - (e.x - lastX) / (STEP * d)).coerceIn(0f, count - 1f)
                lastX = e.x
                val now = at.roundToInt()
                if (now != step) {
                    Nova.feel(this, Nova.SWITCH)
                    turned(now)
                }
                invalidate()
            }
            android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> if (held) {
                held = false
                glide(step)
                rest()
            }
        }
        return true
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(settle)
        moving?.cancel()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        val mid = width / 2f
        val foot = height - 4 * d
        for (k in 0 until count) {
            val x = mid + (k - at) * STEP * d
            if (x < 0 || x > width) continue
            val long = k % 3 == 0
            // fainter toward the sides, where it turns away
            val near = 1f - (kotlin.math.abs(x - mid) / mid).let { it * it }
            ink.color = Scene.mix(Theme.CARD, if (long) Nova.DIM else Nova.BORDER_STRONG, near)
            canvas.drawRect(x - 0.75f * d, foot - (if (long) 24 else 16) * d, x + 0.75f * d, foot, ink)
        }
        ink.color = Scene.mix(Theme.CLAY, Theme.TEXT, 0.55f)
        canvas.drawRect(mid - 1.25f * d, 0f, mid + 1.25f * d, height.toFloat(), ink)
    }

    private companion object {
        /** How far apart the steps are, and how far a finger goes for one. */
        const val STEP = 10
        const val PATIENCE_MS = 1500L
    }
}
