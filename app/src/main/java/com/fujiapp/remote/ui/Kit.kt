package com.fujiapp.remote.ui

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.ColorStateList
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.isGone
import com.google.android.material.progressindicator.LinearProgressIndicator
import com.google.android.material.slider.LabelFormatter
import com.google.android.material.slider.Slider
import com.fujiapp.remote.model.CameraInfo

/** Small view builders for the Nova look, so every screen is put together the same way. */
object Kit {

    /** Nova's page: 16 at the sides. */
    const val PAGE_MARGIN = 16
    private const val PANEL_RADIUS = Nova.CARD_RADIUS
    /** Room at the foot of a page for the tab bar docked under it (72 dp, and a little air). */
    const val TAB_SPACE = 92
    /** The least room that clears the tab bar (72 dp and a little), for screens short of height. */
    const val TAB_CLEAR = 80

    val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
    val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

    fun lp(w: Int = MATCH, h: Int = WRAP, top: Int = 0, bottom: Int = 0, weight: Float = 0f) =
        LinearLayout.LayoutParams(w, h, weight).apply {
            topMargin = top
            bottomMargin = bottom
        }

    /** Text in Futura: Text Medium, or Bold for titles; [sizeSp] as tuned for Carbon+ ([Nova.sp]). */
    fun text(c: Context, value: CharSequence? = null, sizeSp: Float = 15f, color: Int = Nova.TEXT, bold: Boolean = false) =
        TextView(c).apply {
            text = value
            setTextSize(TypedValue.COMPLEX_UNIT_SP, Nova.sp(sizeSp))
            setTextColor(color)
            typeface = if (bold) Nova.bold(c) else Nova.regular(c)
            includeFontPadding = false
            setLineSpacing(Nova.dp(c, 3f), 1f)
        }

    /** A big figure: ink, Bold, tabular, tracked in a little (−0.02em), as the display's. */
    fun figure(c: Context, value: CharSequence? = null, sizeSp: Float = 56f): TextView =
        Theme.Chrome(c).apply {
            text = value
            setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp) // Chrome draws it at Futura's size itself
            setTextColor(Nova.TEXT)
            typeface = Nova.bold(c)
            includeFontPadding = false
            letterSpacing = -0.02f
        }

    fun label(c: Context, value: String, color: Int = Nova.MUTED, sizeSp: Float = 11f) =
        TextView(c).apply {
            text = value
            Nova.label(c, this, sizeSp, color)
            includeFontPadding = false
        }

    fun column(c: Context) = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }

    fun row(c: Context) = LinearLayout(c).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }

    /** A hairline: #2A2824, 1 px, whatever the layout asks (a plain view told to wrap would fill the card). */
    fun hairline(c: Context, color: Int = Nova.BORDER_SOFT): View = object : View(c) {
        override fun onMeasure(w: Int, h: Int) =
            setMeasuredDimension(getDefaultSize(0, w), Math.max(1, Math.round(Nova.dp(context, 1f))))
    }.apply {
        setBackgroundColor(color)
        layoutParams = LinearLayout.LayoutParams(MATCH, Math.max(1, Math.round(Nova.dp(c, 1f))))
    }

    /** A section heading: 13, Bold, spaced capitals (+0.1em), soft; 28 above and 12 below. */
    fun sectionTitle(c: Context, title: String) = TextView(c).apply {
        text = title
        isAllCaps = true
        typeface = Nova.bold(c)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
        letterSpacing = 0.1f
        setTextColor(Nova.TEXT_SOFT)
        includeFontPadding = false
        layoutParams = lp(top = Nova.dpi(c, 28), bottom = Nova.dpi(c, 12))
    }

    /** A card to put rows in: flat #12110F, square. */
    fun panel(c: Context, padH: Int = 16, padV: Int = 4) = column(c).apply {
        background = Nova.glass(c, PANEL_RADIUS)
        setPadding(Nova.dpi(c, padH), Nova.dpi(c, padV), Nova.dpi(c, padH), Nova.dpi(c, padV))
    }

    /** A reading: label on the left, value on the right. */
    fun readout(c: Context, label: String, value: String) = row(c).apply {
        setPadding(0, Nova.dpi(c, 13), 0, Nova.dpi(c, 13))
        addView(text(c, label, 14f, Nova.MUTED), lp(0, weight = 1f))
        addView(
            text(c, value, 14f, Nova.TEXT).apply {
                gravity = Gravity.END
                setTextIsSelectable(true)
            },
            lp(0, weight = 1.3f),
        )
    }

    /**
     * A titled card of readings, laid out like the references' details: each label above its value, two to a line (a
     * long value takes the line), hairlines between lines.
     */
    fun sectionPanel(c: Context, section: CameraInfo.Section): View = column(c).apply {
        addView(sectionTitle(c, section.title))
        addView(panel(c, padV = 6).apply {
            addView(Layouts.fieldGrid(c, section.rows.map { it.label to it.value }))
        })
    }

    /** A strip of readouts side by side, as the display's: a label (10, capitals) over its figure (17), #2A2824 between. */
    fun readoutStrip(c: Context, items: List<Pair<String, String>>): View = row(c).apply {
        background = Nova.glass(c, PANEL_RADIUS)
        setPadding(0, Nova.dpi(c, 16), 0, Nova.dpi(c, 16))
        items.forEachIndexed { i, (label, value) ->
            if (i > 0) addView(View(c).apply { setBackgroundColor(Nova.BORDER_SOFT) }, LinearLayout.LayoutParams(Math.max(1, Nova.dpi(c, 1)), Nova.dpi(c, 36)))
            addView(column(c).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                addView(label(c, label, Nova.MUTED, 10f))
                addView(
                    text(c, value, 17f / Nova.FONT_SCALE, Nova.TEXT).apply {
                        gravity = Gravity.CENTER
                        maxLines = 1
                        ellipsize = TextUtils.TruncateAt.END
                    },
                    lp(top = Nova.dpi(c, 8)),
                )
            }, lp(0, weight = 1f))
        }
    }

    enum class Style { PRIMARY, SECONDARY, QUIET }

    /**
     * A button, a pill: filled in burnt sienna with ecru words (primary: the page's main action), on the raised ground (secondary),
     * or words alone (quiet). Capitals, 12, Bold, +0.1em. Its label stays on one line, shrinking to fit a narrow button
     * rather than wrapping. [compact] is 44 dp tall instead of 48. It ticks.
     */
    fun button(c: Context, title: String, style: Style = Style.PRIMARY, icon: LineIcon.Kind? = null, compact: Boolean = false, onClick: () -> Unit) = TextView(c).apply {
        text = title
        val color = when (style) {
            Style.PRIMARY -> Nova.TEXT
            Style.SECONDARY -> Nova.TEXT
            Style.QUIET -> Nova.MUTED
        }
        isAllCaps = true
        typeface = Nova.bold(c)
        setTextColor(color)
        letterSpacing = 0.1f
        maxLines = 1
        Nova.autoSize(this, 7, 16)
        if (icon != null) {
            val size = Nova.dpi(c, if (compact) 16 else 18)
            setCompoundDrawablesRelative(IconDrawable(icon, color, c).apply { setBounds(0, 0, size, size) }, null, null, null)
            compoundDrawablePadding = Nova.dpi(c, 8)
        }
        gravity = Gravity.CENTER
        minHeight = Nova.dpi(c, if (compact) 44 else 48)
        setPadding(Nova.dpi(c, 18), 0, Nova.dpi(c, 18), 0)
        background = when (style) {
            Style.PRIMARY -> Nova.key(c)
            Style.SECONDARY -> Nova.dark(c)
            Style.QUIET -> Nova.pressable(Nova.box(c, 0, 0, 0f), Nova.box(c, Nova.PRESS, 0, 0f))
        }
        isClickable = true
        isFocusable = true
        setOnClickListener {
            Nova.feel(it)
            onClick()
        }
    }

    /**
     * A round button for an icon alone: for steps, closing, small actions (44 dp, thumb-sized). A 1 px #5C574E ring;
     * pressed, it ticks and a light runs once round the ring ([RingDrawable]).
     */
    fun iconButton(c: Context, icon: LineIcon.Kind, description: String, sizeDp: Int = 44, onClick: () -> Unit): View =
        LineIcon(c, icon, Nova.TEXT).apply {
            val pad = Nova.dpi(c, sizeDp) * 3 / 10
            setPadding(pad, pad, pad, pad)
            val ring = RingDrawable(c)
            background = ring
            isClickable = true
            isFocusable = true
            contentDescription = description
            setOnClickListener {
                Nova.feel(it)
                ring.run()
                onClick()
            }
            layoutParams = LinearLayout.LayoutParams(Nova.dpi(c, sizeDp), Nova.dpi(c, sizeDp))
        }

    /** Something that can't be used just now: 40% opacity, never another colour. */
    fun setEnabled(v: View, enabled: Boolean) {
        v.isEnabled = enabled
        v.alpha = if (enabled) 1f else 0.4f
    }

    /** A row's leading icon (22, soft), at the start of a settings row. */
    fun iconSquare(c: Context, icon: LineIcon.Kind): View = LineIcon(c, icon, Nova.TEXT_SOFT).apply {
        val pad = Nova.dpi(c, 6)
        setPadding(pad, pad, pad, pad)
        layoutParams = LinearLayout.LayoutParams(Nova.dpi(c, 34), Nova.dpi(c, 34)).apply { marginEnd = Nova.dpi(c, 14) }
    }

    /** A status dot, square: [sizeDp] is its view (the dot is a third of it). */
    fun led(c: Context, color: Int, sizeDp: Int = 18): View = View(c).apply {
        background = Nova.led(color)
        layoutParams = LinearLayout.LayoutParams(Nova.dpi(c, sizeDp), Nova.dpi(c, sizeDp))
    }

    /** A setting that's on or off: an icon, title and explanation, and a switch. */
    class Toggle(c: Context, title: String, detail: String?, icon: LineIcon.Kind? = null, private val onChange: (Boolean) -> Unit) {
        private val switch = GlassSwitch(c)
        var checked = false
            private set

        val view: View = row(c).apply {
            setPadding(0, Nova.dpi(c, 14), 0, Nova.dpi(c, 14))
            if (icon != null) addView(iconSquare(c, icon))
            addView(column(c).apply {
                addView(text(c, title, 15f, Nova.TEXT))
                if (detail != null) addView(text(c, detail, 12f, Nova.MUTED), lp(top = Nova.dpi(c, 5)))
            }, lp(0, weight = 1f).apply { marginEnd = Nova.dpi(c, 16) })
            addView(switch, LinearLayout.LayoutParams(WRAP, WRAP))
            isClickable = true
            setOnClickListener {
                if (isEnabled) {
                    Nova.feel(it, Nova.SWITCH)
                    onChange(!checked)
                }
            }
        }

        fun set(on: Boolean?) {
            checked = on == true
            switch.checked = checked
            switch.alpha = if (on == null) 0.4f else 1f
        }

        fun enable(on: Boolean) = setEnabled(view, on)
    }

    /**
     * A choice of a few, Nova's switch after a car's mode selector: cells side by side on one ground, the chosen
     * one lighter with its word in ecru, the others #9C958A. Every word is the same
     * size, the biggest up to 16 sp at which the longest fits its cell (see [SegmentTrack]). Tap a word or swipe
     * across; a change ticks.
     */
    class Segmented(c: Context, options: List<String>, private val onPick: (Int) -> Unit) {
        // typed, as each refers to the other
        private val items: List<TextView> = options.mapIndexed { i, o ->
            TextView(c).apply {
                text = o
                isAllCaps = true
                typeface = Nova.regular(c)
                setTextColor(Nova.OFF)
                includeFontPadding = false
                gravity = Gravity.CENTER
                maxLines = 1
                letterSpacing = 0.1f
                minHeight = Nova.dpi(c, 44)
                setPadding(Nova.dpi(c, 6), 0, Nova.dpi(c, 6), 0)
                isClickable = true
                setOnClickListener { onPick(i) }
            }
        }
        private val track: SegmentTrack = SegmentTrack(c, items) { onPick(it) }
        val view: View = track.apply { items.forEach { addView(it, lp(0, weight = 1f)) } }

        fun select(index: Int) = track.select(index)
    }

    /**
     * A set of choices as equal cells: every option the same width and height, edge to edge across the row with equal
     * gaps (in as many even rows as it takes), square, on the raised ground; the chosen one lighter, its word
     * in ecru, never bigger or smaller than the rest. Labels shrink to fit their cell. A change ticks.
     */
    class Chips(c: Context, private val options: List<String>, heightDp: Int = 38, private val onPick: (Int) -> Unit) {
        private val ctx = c
        private val grid = ChipGrid(c, Nova.dpi(c, CHIP_GAP), Nova.dpi(c, heightDp))
        private var chosen: Int? = null
        private val chips = options.mapIndexed { i, o ->
            label(c, o, Nova.OFF, 11f).apply {
                gravity = Gravity.CENTER
                maxLines = 1
                letterSpacing = 0.1f
                Nova.autoSize(this, 7, 12)
                setPadding(Nova.dpi(c, 8), 0, Nova.dpi(c, 8), 0)
                background = Theme.dark(c, Nova.CONTROL_RADIUS, false)
                isClickable = true
                setOnClickListener {
                    if (i != chosen) Nova.feel(it, Nova.SWITCH)
                    onPick(i)
                }
            }.also { grid.addView(it) }
        }
        val view: View = grid

        fun select(index: Int?) {
            chosen = index
            chips.forEachIndexed { i, chip ->
                val on = i == index
                chip.setTextColor(if (on) Nova.TEXT else Nova.TEXT_SOFT)
                chip.background = if (on) RaisedDrawable(ctx, 0f) else Theme.dark(ctx, Nova.CONTROL_RADIUS, false)
            }
        }

        fun enable(on: Boolean) {
            setEnabled(view, on)
            chips.forEach { it.isEnabled = on }
        }
    }

    private const val CHIP_GAP = 8

    /** A setting on a scale: title and value above, a slider below, clay up to its square ink thumb. */
    class SliderRow(
        c: Context,
        title: String,
        from: Float,
        to: Float,
        step: Float,
        private val format: (Float) -> String,
        private val onChange: (Float) -> Unit,
    ) {
        private val valueText = label(c, "", Nova.TEXT_SOFT, 11f)
        private val slider = Slider(c).apply {
            valueFrom = from
            valueTo = to
            stepSize = step
            value = from.coerceAtLeast(0f).coerceAtMost(to)
            labelBehavior = LabelFormatter.LABEL_GONE
            isTickVisible = false
            trackActiveTintList = ColorStateList.valueOf(Nova.KEY)
            trackInactiveTintList = ColorStateList.valueOf(Nova.BORDER)
            thumbTintList = ColorStateList.valueOf(Nova.ON)
            haloTintList = ColorStateList.valueOf(Scene.alpha(Nova.KEY, 0.12f))
            // A square clay thumb (if the slider won't take it, its own stays, tinted clay).
            runCatching { setCustomThumbDrawable(RoundedDrawable(Nova.ON, 0, 0f, 0f)) }
                .onFailure { com.fujiapp.remote.util.AppLog.add("slider thumb: ${it.message}") }
            addOnChangeListener { _, v, fromUser ->
                valueText.text = format(v)
                if (fromUser) onChange(v)
            }
        }
        val view: View = column(c).apply {
            setPadding(0, Nova.dpi(c, 10), 0, Nova.dpi(c, 2))
            addView(row(c).apply {
                addView(text(c, title, 14f, Nova.TEXT_SOFT), lp(0, weight = 1f))
                addView(valueText)
            })
            addView(slider, lp(top = Nova.dpi(c, 2)))
        }

        fun set(v: Float) {
            // The slider refuses a value off its step grid (a slot can hold, say, 5250K on a 100K grid).
            val from = slider.valueFrom
            val step = slider.stepSize
            val snapped = (from + Math.round((v - from) / step) * step).coerceIn(from, slider.valueTo)
            if (slider.value != snapped) slider.value = snapped
            valueText.text = format(snapped)
        }

        fun show(on: Boolean) {
            view.visibility = if (on) View.VISIBLE else View.GONE
        }
    }

    /** A setting picked from a list: an icon, the title, the choice and a chevron; tap to change. */
    class PickerRow(c: Context, title: String, icon: LineIcon.Kind? = null, onClick: () -> Unit) {
        private val valueText = text(c, "", 13f, Nova.MUTED).apply { gravity = Gravity.END }
        val view: View = row(c).apply {
            setPadding(0, Nova.dpi(c, 14), 0, Nova.dpi(c, 14))
            if (icon != null) addView(iconSquare(c, icon))
            addView(text(c, title, 15f, Nova.TEXT), lp(0, weight = 1f))
            addView(valueText, lp(Kit.WRAP))
            addView(LineIcon(c, LineIcon.Kind.CHEVRON_RIGHT, Nova.DIM), LinearLayout.LayoutParams(Nova.dpi(c, 18), Nova.dpi(c, 18)).apply { marginStart = Nova.dpi(c, 6) })
            isClickable = true
            setOnClickListener {
                Nova.feel(it)
                onClick()
            }
        }

        fun set(value: String) {
            valueText.text = value
        }

        fun show(on: Boolean) {
            view.visibility = if (on) View.VISIBLE else View.GONE
        }
    }

    /** A strip of color blocks: a recipe's palette at a glance. */
    fun palette(c: Context, colors: List<Int>, heightDp: Int = 8): View = row(c).apply {
        colors.forEachIndexed { i, color ->
            addView(View(c).apply { background = Nova.box(c, color, 0, 3f) }, LinearLayout.LayoutParams(0, Nova.dpi(c, heightDp), 1f).apply {
                if (i > 0) marginStart = Nova.dpi(c, 4)
            })
        }
    }

    /** A thin progress line in clay on #2A2824. */
    fun progress(c: Context) = LinearProgressIndicator(c).apply {
        isIndeterminate = true
        setIndicatorColor(Nova.KEY)
        trackColor = Nova.BORDER_SOFT
        trackThickness = Nova.dpi(c, 2)
        visibility = View.GONE
    }

    /** A scrolling page with Nova's margins; its foot clears the docked tab bar. */
    fun page(c: Context, content: LinearLayout): View = android.widget.ScrollView(c).apply {
        isFillViewport = true
        isVerticalScrollBarEnabled = false
        content.setPadding(Nova.dpi(c, PAGE_MARGIN), Nova.dpi(c, 8), Nova.dpi(c, PAGE_MARGIN), Nova.dpi(c, TAB_SPACE + 16))
        addView(content, FrameLayout.LayoutParams(MATCH, WRAP))
    }

    /** A big reading ([figure]): ink, Bold. */
    fun big(c: Context, value: String?, sizeSp: Float = 56f) = figure(c, value, sizeSp)
}

/**
 * Nova's switch: the options' cells on one ground (#1B1A17; #22201D on a card), no line, the chosen one lighter (#4A463E)
 * with its word in ecru at the same weight, the change fading over in 420 ms. A change ticks. A swipe across the switch
 * picks the option under the finger ([onSwipe]).
 */
@SuppressLint("ViewConstructor") // made in code only
class SegmentTrack(c: Context, private val labels: List<TextView>, private val onSwipe: ((Int) -> Unit)? = null) : LinearLayout(c) {
    private val paint = android.graphics.Paint()
    private val slop = android.view.ViewConfiguration.get(c).scaledTouchSlop
    private var target = -1
    /** How chosen each cell looks (0 to 1). */
    private val shown = FloatArray(labels.size)
    private var ground = Theme.GROUND
    private var change: android.animation.ValueAnimator? = null
    private var downX = 0f
    private var swiping = false

    init {
        orientation = HORIZONTAL
        // the cells side by side as boxes, not lined up on their words' baselines (which pushed a smaller word down)
        isBaselineAligned = false
        setWillNotDraw(false)
    }

    /*
     * Every word in one size: the biggest, up to MAX_SP, at which the longest fits its cell. Each word
     * shrinking on its own made the long ones smaller than the short ones.
     */
    private var fittedTo = -1

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        if (w > 0 && w != fittedTo && labels.isNotEmpty()) {
            fittedTo = w
            fitLabels(w)
        }
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }

    private fun fitLabels(w: Int) {
        val m = resources.displayMetrics
        fun px(sp: Float) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, Nova.sp(sp), m)
        val cell = (w - paddingLeft - paddingRight) / labels.size.toFloat()
        val probe = android.text.TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { typeface = Nova.regular(context) }
        var size = px(MAX_SP)
        for (t in labels) {
            val word = t.transformationMethod?.getTransformation(t.text, t)?.toString() ?: t.text.toString() // in capitals
            val room = cell - t.paddingLeft - t.paddingRight - m.density // 1 dp to spare, so two words never break in two
            probe.letterSpacing = t.letterSpacing
            probe.textSize = size
            val width = probe.measureText(word)
            if (width > room && width > 0f) size = size * room / width // a word's width grows with its size
        }
        val fit = kotlin.math.floor(kotlin.math.max(px(MIN_SP), size))
        for (t in labels) if (t.textSize != fit) t.setTextSize(TypedValue.COMPLEX_UNIT_PX, fit)
    }

    private companion object {
        const val MIN_SP = 7f
        const val MAX_SP = 16f
    }

    /** Picks option [index]: the old cell darkens as the new one lightens, with a tick; at once the first time. */
    fun select(index: Int) {
        if (index == target) return
        val first = target < 0
        target = index
        change?.cancel()
        if (!first && isAttachedToWindow && isShown) {
            Nova.feel(this, Nova.SWITCH)
            val from = shown.clone()
            change = android.animation.ValueAnimator.ofFloat(0f, 1f).apply {
                duration = 420
                addUpdateListener {
                    val f = it.animatedValue as Float
                    for (i in shown.indices) shown[i] = from[i] + ((if (i == target) 1f else 0f) - from[i]) * f
                    paintLabels()
                    invalidate()
                }
                start()
            }
        } else {
            for (i in shown.indices) shown[i] = if (i == index) 1f else 0f
            paintLabels()
            invalidate()
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        // on a card the ground would hardly show: a step lighter there
        val onCard = generateSequence(parent) { it.parent }.any { (it as? View)?.background is Theme.Card }
        ground = if (onCard) Nova.RAISED else Theme.GROUND
    }

    /** The words: label grey to ecru as their cell lightens, at one weight. */
    private fun paintLabels() {
        labels.forEachIndexed { i, t -> t.setTextColor(Scene.mix(Nova.OFF, Nova.TEXT, shown[i])) }
    }

    override fun onInterceptTouchEvent(e: android.view.MotionEvent): Boolean {
        if (onSwipe == null) return false
        when (e.actionMasked) {
            android.view.MotionEvent.ACTION_DOWN -> {
                downX = e.x
                swiping = false
            }
            android.view.MotionEvent.ACTION_MOVE -> if (!swiping && kotlin.math.abs(e.x - downX) > slop) {
                swiping = true
                parent?.requestDisallowInterceptTouchEvent(true)
            }
        }
        return swiping
    }

    @SuppressLint("ClickableViewAccessibility") // the options stay clickable; this only follows a swipe across them
    override fun onTouchEvent(e: android.view.MotionEvent): Boolean {
        if (!swiping) return super.onTouchEvent(e)
        val n = labels.size
        val cell = (width - paddingLeft - paddingRight) / n.toFloat()
        val i = ((e.x - paddingLeft) / cell).toInt().coerceIn(0, n - 1)
        if (i != target) onSwipe?.invoke(i)
        if (e.actionMasked == android.view.MotionEvent.ACTION_UP || e.actionMasked == android.view.MotionEvent.ACTION_CANCEL) swiping = false
        return true
    }

    /** Each cell on the ground, lighter as it is chosen. */
    override fun onDraw(canvas: android.graphics.Canvas) {
        val n = labels.size
        if (width <= 0 || height <= 0 || n == 0) return
        val cell = width / n.toFloat()
        for (i in 0 until n) {
            paint.color = Scene.mix(ground, Nova.PICKED, shown[i])
            canvas.drawRect(Math.round(i * cell).toFloat(), 0f, Math.round((i + 1) * cell).toFloat(), height.toFloat(), paint)
        }
    }
}

/** Children laid out left to right, wrapping onto new lines: chips that all stay in view. */
@SuppressLint("ViewConstructor") // made in code only
class FlowLayout(c: Context, private val gapX: Int, private val gapY: Int) : ViewGroup(c) {
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val maxWidth = MeasureSpec.getSize(widthMeasureSpec) - paddingLeft - paddingRight
        var x = 0
        var y = 0
        var lineHeight = 0
        var widest = 0
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            if (child.isGone) continue
            measureChild(child, MeasureSpec.makeMeasureSpec(maxWidth, MeasureSpec.AT_MOST), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED))
            if (x > 0 && x + child.measuredWidth > maxWidth) {
                x = 0
                y += lineHeight + gapY
                lineHeight = 0
            }
            x += child.measuredWidth + gapX
            widest = maxOf(widest, x - gapX)
            lineHeight = maxOf(lineHeight, child.measuredHeight)
        }
        val width = if (MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.UNSPECIFIED) widest else maxWidth
        setMeasuredDimension(width + paddingLeft + paddingRight, resolveSize(y + lineHeight + paddingTop + paddingBottom, heightMeasureSpec))
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val maxWidth = r - l - paddingLeft - paddingRight
        var x = 0
        var y = 0
        var lineHeight = 0
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            if (child.isGone) continue
            if (x > 0 && x + child.measuredWidth > maxWidth) {
                x = 0
                y += lineHeight + gapY
                lineHeight = 0
            }
            child.layout(paddingLeft + x, paddingTop + y, paddingLeft + x + child.measuredWidth, paddingTop + y + child.measuredHeight)
            x += child.measuredWidth + gapX
            lineHeight = maxOf(lineHeight, child.measuredHeight)
        }
    }
}

/**
 * Equal cells in even rows: each child is given the same width and [cellHeight], spread edge to
 * edge with [gap] between them. With a fixed width it fills it, choosing the fewest rows whose cells
 * stay wide enough; given room to spare, it takes only what its widest label needs.
 */
@SuppressLint("ViewConstructor") // made in code only
class ChipGrid(c: Context, private val gap: Int, private val cellHeight: Int) : ViewGroup(c) {
    private val minCell = (56 * c.resources.displayMetrics.density).toInt()
    private var cols = 1
    private var cellWidth = 0

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val kids = (0 until childCount).map { getChildAt(it) }.filter { !it.isGone }
        val n = kids.size
        if (n == 0) {
            setMeasuredDimension(0, 0)
            return
        }
        val mode = MeasureSpec.getMode(widthMeasureSpec)
        val size = MeasureSpec.getSize(widthMeasureSpec) - paddingLeft - paddingRight
        val natural = kids.maxOf {
            it.measure(MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED), MeasureSpec.makeMeasureSpec(cellHeight, MeasureSpec.EXACTLY))
            it.measuredWidth
        }
        var width: Int
        if (mode == MeasureSpec.EXACTLY || (mode == MeasureSpec.AT_MOST && natural * n + gap * (n - 1) > size)) {
            width = size
            cols = n
            for (rows in 1..n) {
                val c = (n + rows - 1) / rows
                if (c <= MAX_COLUMNS && (width - gap * (c - 1)) / c >= minCell) {
                    cols = c
                    break
                }
                cols = 1
            }
            cellWidth = (width - gap * (cols - 1)) / cols
        } else {
            cols = n
            cellWidth = natural
            width = natural * n + gap * (n - 1)
        }
        val rows = (n + cols - 1) / cols
        kids.forEach { it.measure(MeasureSpec.makeMeasureSpec(cellWidth, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(cellHeight, MeasureSpec.EXACTLY)) }
        setMeasuredDimension(width + paddingLeft + paddingRight, rows * cellHeight + (rows - 1) * gap + paddingTop + paddingBottom)
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        var i = 0
        for (k in 0 until childCount) {
            val child = getChildAt(k)
            if (child.isGone) continue
            val x = paddingLeft + (i % cols) * (cellWidth + gap)
            val y = paddingTop + (i / cols) * (cellHeight + gap)
            child.layout(x, y, x + cellWidth, y + cellHeight)
            i++
        }
    }

    private companion object {
        const val MAX_COLUMNS = 5
    }
}
