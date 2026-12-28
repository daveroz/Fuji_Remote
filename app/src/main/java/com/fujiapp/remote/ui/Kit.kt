package com.fujiapp.remote.ui

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.ColorStateList
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.view.isGone
import com.google.android.material.progressindicator.LinearProgressIndicator
import com.google.android.material.slider.LabelFormatter
import com.google.android.material.slider.Slider
import com.fujiapp.remote.model.CameraInfo

/**
 * One of the app's pages. [page] fills the screen, under the status bar and the tab bar; the app's picture stands behind its
 * top, down to halfway of [seam] ([StageView]).
 */
interface Screen {
    val page: ViewGroup
    val seam: View
}

/** Small view builders for the Nova look, so every screen is put together the same way. */
object Kit {

    /** The tab bar, without the phone's own bar under it (dp). */
    const val TAB_BAR = 72
    /** Between the status bar and a page's first thing (dp). */
    private const val HEAD = 8

    val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
    val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

    fun lp(w: Int = MATCH, h: Int = WRAP, top: Int = 0, bottom: Int = 0, weight: Float = 0f) =
        LinearLayout.LayoutParams(w, h, weight).apply {
            topMargin = top
            bottomMargin = bottom
        }

    /** Text: Book, or [medium], in one of Nova's sizes. What is read in lines stands looser. */
    fun text(c: Context, value: CharSequence? = null, size: Float = Nova.NOTE, color: Int = Nova.TEXT, medium: Boolean = false): TextView =
        Theme.FringeText(c).apply {
            text = value
            textSize = size
            setTextColor(color)
            typeface = if (medium) Nova.medium(c) else Nova.regular(c)
        }

    /** A note: 14, the label grey, its lines 1.5 apart. */
    fun note(c: Context, value: CharSequence? = null, color: Int = Nova.MUTED): TextView =
        text(c, value, Nova.NOTE, color).apply { Theme.lines(this, 1.5f) }

    /** A figure: ink, Medium, tabular, a touch closer. */
    fun figure(c: Context, value: CharSequence? = null, size: Float = Nova.TOTAL): TextView =
        Theme.Chrome(c).apply {
            text = value
            textSize = size
            setTextColor(Nova.TEXT)
            typeface = Theme.fig(c)
            letterSpacing = if (size > 20) -0.02f else 0f
        }

    /** What names a figure or a card: 12, Medium capitals, spaced. */
    fun label(c: Context, value: String, color: Int = Nova.MUTED): TextView =
        Theme.FringeText(c).apply {
            text = value
            Theme.label(c, this)
            setTextColor(color)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }

    fun column(c: Context) = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }

    fun row(c: Context) = LinearLayout(c).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }

    /** A hairline, 1 dp, whatever the layout asks (a plain view told to wrap would fill the card). */
    fun hairline(c: Context): View = object : View(c) {
        override fun onMeasure(w: Int, h: Int) =
            setMeasuredDimension(getDefaultSize(0, w), Math.max(1, Math.round(Nova.dp(context, 1f))))
    }.apply {
        setBackgroundColor(Nova.BORDER_SOFT)
        layoutParams = LinearLayout.LayoutParams(MATCH, Math.max(1, Math.round(Nova.dp(c, 1f))))
    }

    /** A section's title over its card: 12, Medium capitals, soft; 32 over it and 12 under. */
    fun sectionTitle(c: Context, title: String): TextView = label(c, title, Nova.TEXT_SOFT).apply {
        letterSpacing = 0.1f
        layoutParams = lp(top = Nova.dpi(c, 32), bottom = Nova.dpi(c, 12))
    }

    /** A card, 16 inside. */
    fun card(c: Context) = column(c).apply {
        background = Nova.card(c)
        val pad = Nova.dpi(c, 16)
        setPadding(pad, pad, pad, pad)
    }

    /** A card to put rows in: 16 at the sides, the rows keep their own room over and under. */
    fun panel(c: Context) = column(c).apply {
        background = Nova.card(c)
        setPadding(Nova.dpi(c, 16), 0, Nova.dpi(c, 16), 0)
    }

    /** What a card is of, small, and at its end a detail. */
    fun head(c: Context, name: TextView, end: View): View = row(c).apply {
        addView(name, lp(0, weight = 1f))
        addView(end, lp(WRAP).apply { marginStart = Nova.dpi(c, 12) })
    }

    /** A row: its name and its value, 56 at least. */
    fun readout(c: Context, label: String, value: String) = row(c).apply {
        minimumHeight = Nova.dpi(c, 56)
        setPadding(0, Nova.dpi(c, 12), 0, Nova.dpi(c, 12))
        addView(text(c, label, Nova.NAME))
        addView(
            text(c, value, Nova.NAME, Nova.TEXT_SOFT).apply {
                gravity = Gravity.END
                setTextIsSelectable(true)
            },
            lp(0, weight = 1f).apply { marginStart = Nova.dpi(c, 16) },
        )
    }

    /** A titled card of readings, two to a line ([Layouts.fieldGrid]). */
    fun sectionPanel(c: Context, section: CameraInfo.Section): View = column(c).apply {
        addView(sectionTitle(c, section.title))
        addView(panel(c).apply {
            setPadding(paddingLeft, Nova.dpi(c, 4), paddingRight, Nova.dpi(c, 4))
            addView(Layouts.fieldGrid(c, section.rows.map { it.label to it.value }))
        })
    }

    enum class Style { PRIMARY, SECONDARY, QUIET }

    /**
     * A button, a pill, 44 tall: in the accent (primary: the page's main action), on the raised ground (secondary), or words
     * alone (quiet). Capitals, 12, Bold, +0.1em, its icon beside them. It ticks.
     */
    fun button(c: Context, title: String, style: Style = Style.PRIMARY, icon: LineIcon.Kind? = null, onClick: () -> Unit): TextView = Centred(c).apply {
        text = title
        val color = if (style == Style.QUIET) Nova.MUTED else Nova.TEXT
        isAllCaps = true
        typeface = Nova.bold(c)
        textSize = Nova.LABEL
        setTextColor(color)
        letterSpacing = 0.1f
        maxLines = 1
        if (icon != null) {
            val size = Nova.dpi(c, 16)
            setCompoundDrawablesRelative(IconDrawable(icon, color, c).apply { setBounds(0, 0, size, size) }, null, null, null)
            compoundDrawablePadding = Nova.dpi(c, 8)
        }
        gravity = Gravity.CENTER
        minHeight = Nova.dpi(c, 44)
        setPadding(Nova.dpi(c, 16), 0, Nova.dpi(c, 16), 0)
        background = when (style) {
            Style.PRIMARY -> Nova.key(c)
            Style.SECONDARY -> Nova.dark(c)
            Style.QUIET -> Nova.pressable(Nova.box(c, 0, 22f), Nova.box(c, Nova.PRESS, 22f))
        }
        isClickable = true
        isFocusable = true
        setOnClickListener {
            Nova.feel(it)
            onClick()
        }
    }

    /** Buttons in a row of equal widths. */
    fun buttons(c: Context, vararg all: View): View = row(c).apply {
        all.forEachIndexed { i, b -> addView(b, lp(0, weight = 1f).apply { if (i > 0) marginStart = Nova.dpi(c, 8) }) }
    }

    /**
     * A button's words with their icon beside them, the two centred together (a plain TextView keeps the icon at the edge); in a
     * narrow button they close up rather than wrap.
     */
    @SuppressLint("ViewConstructor") // made in code only
    private class Centred(c: Context) : Theme.FringeText(c) {
        override fun onDraw(canvas: android.graphics.Canvas) {
            val icon = compoundDrawablesRelative[0]
            val words = transformationMethod?.getTransformation(text, this)?.toString() ?: text.toString()
            val beside = if (icon == null) 0 else icon.bounds.width() + compoundDrawablePadding
            val room = width - 2 * Nova.dp(context, 10f)
            val need = beside + paint.measureText(words)
            val k = if (need > room && need > 0) room / need else 1f
            canvas.save()
            canvas.scale(k, k, width / 2f, height / 2f)
            var x = (width - need) / 2f
            if (icon != null) {
                canvas.save()
                canvas.translate(x, (height - icon.bounds.height()) / 2f)
                icon.draw(canvas)
                canvas.restore()
                x += beside
            }
            val capitals = android.graphics.Rect().also { paint.getTextBounds("H", 0, 1, it) }.height()
            paint.color = currentTextColor
            canvas.drawText(words, x, (height + capitals) / 2f, paint)
            canvas.restore()
        }
    }

    /**
     * A round button for an icon alone (44): for steps, closing, small actions. A disc on the raised ground; pressed, it ticks
     * and a light runs once round it ([RingDrawable]).
     */
    fun iconButton(c: Context, icon: LineIcon.Kind, description: String, sizeDp: Int = 44, onClick: () -> Unit): View =
        LineIcon(c, icon, Nova.TEXT).apply {
            val pad = (Nova.dpi(c, sizeDp) - Nova.dpi(c, 18)) / 2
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

    /** A row's leading icon (22, soft). */
    fun rowIcon(c: Context, icon: LineIcon.Kind): View = LineIcon(c, icon, Nova.TEXT_SOFT).apply {
        layoutParams = LinearLayout.LayoutParams(Nova.dpi(c, 22), Nova.dpi(c, 22)).apply { marginEnd = Nova.dpi(c, 12) }
    }

    /** A status dot, square, 8. */
    fun led(c: Context, color: Int): View = View(c).apply {
        background = Nova.led(color)
        layoutParams = LinearLayout.LayoutParams(Nova.dpi(c, 8), Nova.dpi(c, 8)).apply { marginEnd = Nova.dpi(c, 8) }
    }

    /** A setting that's on or off: an icon, its name and a two-cell switch, what it does under them. */
    class Toggle(c: Context, title: String, detail: String?, icon: LineIcon.Kind, private val onChange: (Boolean) -> Unit) {
        private val switch = Segmented(c, listOf("Off", "On")) { i -> if (view.isEnabled && (i == 1) != checked) onChange(i == 1) }
        var checked = false
            private set

        val view: View = column(c).apply {
            setPadding(0, Nova.dpi(c, 12), 0, Nova.dpi(c, 12))
            addView(row(c).apply {
                addView(rowIcon(c, icon))
                addView(text(c, title, Nova.NAME), lp(0, weight = 1f))
                addView(switch.view.apply { contentDescription = title }, LinearLayout.LayoutParams(Nova.dpi(c, 112), WRAP).apply { marginStart = Nova.dpi(c, 12) })
            })
            if (detail != null) addView(note(c, detail), lp(top = Nova.dpi(c, 8)))
        }

        fun set(on: Boolean?) {
            checked = on == true
            switch.select(if (on == null) null else if (on) 1 else 0)
        }

        fun enable(on: Boolean) {
            setEnabled(view, on)
            switch.enable(on)
        }
    }

    /**
     * The face of a part in a group: parts of one thing stand 4 dp apart as one shape, whose own corners are Nova's (12) and
     * the ones inside it half that. [corners]: which of its four are the group's own, from the top left clockwise.
     */
    fun part(c: Context, fill: Int, corners: String): android.graphics.drawable.Drawable = android.graphics.drawable.GradientDrawable().apply {
        setColor(fill)
        cornerRadii = FloatArray(8) { Nova.dp(c, if (corners[it / 2] == 'o') Nova.CURVE.toFloat() else Nova.CURVE / 2f) }
    }

    /** A switch of one piece, for an action beside words in a card: the piece in the accent in its track, darker while it's held. */
    fun key(c: Context, title: String, icon: LineIcon.Kind): TextView = Centred(c).apply {
        fun piece(fill: Int) = android.graphics.drawable.LayerDrawable(
            arrayOf(Nova.box(c, Nova.RAISED, Nova.CURVE.toFloat()), Nova.box(c, fill, (Nova.CURVE - 4).toFloat())),
        ).apply { Nova.dpi(c, 4).let { setLayerInset(1, it, it, it, it) } }
        text = title
        typeface = Nova.medium(c)
        setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, Nova.px(c, Nova.NOTE))
        setTextColor(Nova.TEXT)
        maxLines = 1
        val size = Nova.dpi(c, 16)
        setCompoundDrawablesRelative(IconDrawable(icon, Nova.TEXT, c).apply { setBounds(0, 0, size, size) }, null, null, null)
        compoundDrawablePadding = Nova.dpi(c, 8)
        gravity = Gravity.CENTER
        background = Nova.pressable(piece(Theme.FILL), piece(Theme.FILL_DOWN))
    }

    /**
     * A choice of a few, Nova's switch: words in a track, the chosen one's piece lighter, its word in ecru ([SegmentTrack]); a page's
     * [leading] one has its piece in the accent. Tap a word or swipe across; a change ticks.
     */
    class Segmented(c: Context, options: List<String>, leading: Boolean = false, private val onPick: (Int) -> Unit) {
        // typed, as each refers to the other
        private val items: List<TextView> = options.mapIndexed { i, o ->
            text(c, o, Nova.NOTE, Nova.OFF, medium = true).apply {
                gravity = Gravity.CENTER
                maxLines = 1
                minHeight = Nova.dpi(c, 44)
                setPadding(Nova.dpi(c, 3), 0, Nova.dpi(c, 3), 0)
                isClickable = true
                setOnClickListener { onPick(i) }
            }
        }
        private val track: SegmentTrack = SegmentTrack(c, items, leading) { onPick(it) }
        val view: View = track.apply { items.forEach { addView(it, lp(0, weight = 1f)) } }

        /** Shows [index] as chosen; none for null. */
        fun select(index: Int?) = track.select(index ?: -1)

        fun enable(on: Boolean) {
            track.isEnabled = on
            items.forEach { it.isEnabled = on }
        }
    }

    /**
     * A set of choices: a switch ([Segmented]) for up to five; more are cells in even rows, each on the raised ground, the chosen
     * one lighter, its word in ecru.
     */
    class Chips(c: Context, options: List<String>, private val onPick: (Int) -> Unit) {
        private val ctx = c
        private var chosen: Int? = null
        private val switch = if (options.size <= 5) Segmented(c, options) { pick(it) } else null
        private val cells = if (switch != null) emptyList() else options.mapIndexed { i, o ->
            text(c, o, Nova.NOTE, Nova.OFF, medium = true).apply {
                gravity = Gravity.CENTER
                maxLines = 1
                background = Nova.box(c, Nova.RAISED, Nova.INSIDE.toFloat())
                isClickable = true
                setOnClickListener {
                    if (i != chosen) Nova.feel(it, Nova.SWITCH)
                    pick(i)
                }
            }
        }
        val view: View = switch?.view ?: ChipGrid(c, Nova.dpi(c, 8), Nova.dpi(c, 44)).apply { cells.forEach { addView(it) } }

        private fun pick(i: Int) = onPick(i)

        fun select(index: Int?) {
            chosen = index
            switch?.select(index)
            cells.forEachIndexed { i, cell ->
                cell.setTextColor(if (i == index) Nova.TEXT else Nova.OFF)
                cell.background = Nova.box(ctx, if (i == index) Nova.PICKED else Nova.RAISED, Nova.INSIDE.toFloat())
            }
        }

        fun enable(on: Boolean) {
            setEnabled(view, on)
            switch?.enable(on)
            cells.forEach { it.isEnabled = on }
        }
    }

    /** A setting on a scale: its name and value over a slim bar, in the accent up to its thumb. */
    class SliderRow(
        c: Context,
        title: String,
        from: Float,
        to: Float,
        step: Float,
        private val format: (Float) -> String,
        private val onChange: (Float) -> Unit,
    ) {
        private val valueText = figure(c, "", Nova.NAME)
        private val slider = Slider(c).apply {
            thumbHeight = Nova.dpi(c, 24)
            valueFrom = from
            valueTo = to
            stepSize = step
            value = from.coerceAtLeast(0f).coerceAtMost(to)
            labelBehavior = LabelFormatter.LABEL_GONE
            isTickVisible = false
            trackHeight = Nova.dpi(c, 4)
            trackActiveTintList = ColorStateList.valueOf(Nova.KEY)
            trackInactiveTintList = ColorStateList.valueOf(Nova.PICKED)
            thumbTintList = ColorStateList.valueOf(Nova.TEXT)
            haloTintList = ColorStateList.valueOf(Scene.alpha(Nova.KEY, 0.12f))
            thumbElevation = 0f
            addOnChangeListener { _, v, fromUser ->
                valueText.text = format(v)
                if (fromUser) onChange(v)
            }
        }
        val view: View = column(c).apply {
            setPadding(0, Nova.dpi(c, 12), 0, 0)
            addView(row(c).apply {
                addView(text(c, title, Nova.NAME), lp(0, weight = 1f))
                addView(valueText)
            })
            // the slider is 48 tall and keeps 14 of its own at its sides: its bar lines up with the words, close under them
            addView(slider, lp(top = -Nova.dpi(c, 8), bottom = -Nova.dpi(c, 8)).apply { marginStart = -Nova.dpi(c, 14); marginEnd = -Nova.dpi(c, 14) })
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

    /** A setting picked from a list: its name, the choice and a chevron; tap to change. */
    class PickerRow(c: Context, title: String, onClick: () -> Unit) {
        private val valueText = text(c, "", Nova.NAME, Nova.TEXT_SOFT).apply { gravity = Gravity.END }
        val view: View = row(c).apply {
            minimumHeight = Nova.dpi(c, 56)
            addView(text(c, title, Nova.NAME), lp(0, weight = 1f))
            addView(valueText, lp(WRAP))
            addView(chevron(c))
            isClickable = true
            setOnClickListener {
                Nova.feel(it)
                onClick()
            }
        }

        fun set(value: String) {
            valueText.text = value
        }
    }

    /** What says a row opens something. */
    fun chevron(c: Context): View = LineIcon(c, LineIcon.Kind.CHEVRON_RIGHT, Nova.TEXT_SOFT).apply {
        layoutParams = LinearLayout.LayoutParams(Nova.dpi(c, 16), Nova.dpi(c, 16)).apply { marginStart = Nova.dpi(c, 8) }
    }

    /** A strip of colours, 8 tall: a recipe's palette at a glance, one bar with its ends round. */
    fun palette(c: Context, colors: List<Int>): View = RoundedFrame(c, Nova.dp(c, 4f), Nova.RAISED).apply {
        addView(row(c).apply {
            colors.forEach { color -> addView(View(c).apply { setBackgroundColor(color) }, LinearLayout.LayoutParams(0, MATCH, 1f)) }
        }, FrameLayout.LayoutParams(MATCH, Nova.dpi(c, 8)))
    }

    /** How far something is: a slim bar in the accent, 4 tall. */
    fun progress(c: Context) = LinearProgressIndicator(c).apply {
        isIndeterminate = true
        setIndicatorColor(Nova.KEY)
        trackColor = Nova.RAISED
        trackThickness = Nova.dpi(c, 4)
        trackCornerRadius = Nova.dpi(c, 2)
        visibility = View.GONE
    }

    /** Keeps [content] clear of the phone's bars and the tab bar, whatever they are now. */
    fun clear(c: Context, content: View, foot: Int) = (c as MainActivity).onInsets { top, bottom ->
        val side = Nova.dpi(c, Nova.page(c))
        content.setPadding(side, top + Nova.dpi(c, HEAD), side, bottom + Nova.dpi(c, TAB_BAR + foot))
    }

    /** A page that scrolls, corner to corner; its foot clears the tab bar. */
    fun page(c: Context, content: LinearLayout): ScrollView = ScrollView(c).apply {
        isFillViewport = true
        isVerticalScrollBarEnabled = false
        clear(c, content, 40)
        addView(content, FrameLayout.LayoutParams(MATCH, WRAP))
    }
}

/**
 * Nova's switch: a track on the ground (a step lighter on a card), and inside it, 4 dp in on every side, the chosen piece, lighter
 * or, for a page's [leading] one, in the accent, its word in ecru at the same weight; the change fades over in 420 ms and ticks. A
 * swipe across picks the option under the finger ([onSwipe]).
 */
@SuppressLint("ViewConstructor") // made in code only
class SegmentTrack(c: Context, private val labels: List<TextView>, private val leading: Boolean = false, private val onSwipe: ((Int) -> Unit)? = null) : LinearLayout(c) {
    private val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    private val slop = android.view.ViewConfiguration.get(c).scaledTouchSlop
    private var target = -2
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
     * Every word in one size: 14, or the biggest at which the longest fits its cell. Each word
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
        val cell = (w - paddingLeft - paddingRight) / labels.size.toFloat()
        val probe = android.text.TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { typeface = Nova.medium(context) }
        var size = Nova.px(context, Nova.NOTE)
        for (t in labels) {
            val word = t.transformationMethod?.getTransformation(t.text, t)?.toString() ?: t.text.toString()
            val room = cell - t.paddingLeft - t.paddingRight - m.density // 1 dp to spare, so two words never break in two
            probe.letterSpacing = t.letterSpacing
            probe.textSize = size
            val width = probe.measureText(word)
            if (width > room && width > 0f) size = size * room / width // a word's width grows with its size
        }
        val fit = kotlin.math.max(Nova.px(context, LEAST), size)
        for (t in labels) if (t.textSize != fit) t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, fit)
    }

    private companion object {
        const val LEAST = 10f
    }

    /** Picks option [index] (none: -1): the old cell darkens as the new one lightens, with a tick; at once the first time. */
    fun select(index: Int) {
        if (index == target) return
        val first = target == -2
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
        if (onSwipe == null || !isEnabled) return false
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

    /** The track, and each option's piece as it is chosen. */
    override fun onDraw(canvas: android.graphics.Canvas) {
        val n = labels.size
        if (width <= 0 || height <= 0 || n == 0) return
        val inset = Nova.dp(context, 4f)
        val r = Nova.dp(context, (if (ground == Theme.GROUND) Nova.CURVE else Nova.INSIDE).toFloat())
        val piece = kotlin.math.max(r - inset, inset)
        paint.color = ground
        canvas.drawRoundRect(0f, 0f, width.toFloat(), height.toFloat(), r, r, paint)
        val cell = width / n.toFloat()
        for (i in 0 until n) {
            if (shown[i] <= 0f) continue
            paint.color = Scene.mix(ground, if (leading) Theme.FILL else Nova.PICKED, shown[i])
            canvas.drawRoundRect(i * cell + (if (i == 0) inset else 0f), inset, (i + 1) * cell - (if (i == n - 1) inset else 0f), height - inset, piece, piece, paint)
        }
    }
}

/**
 * Tags: a few facts as one shape, Nova's group (Koma's tags). Plain words, never bold, 4 dp apart in rows that fill the
 * width; the shape's own four corners are rounder than the ones inside it.
 */
@SuppressLint("ViewConstructor") // made in code only
class Tags(c: Context, words: List<String>) : ViewGroup(c) {
    private val gap = Nova.dpi(c, 4)
    private val high = Nova.dpi(c, 28)
    /** The tags in rows, each with the width it's given. */
    private var rows: List<List<Pair<View, Int>>> = emptyList()

    init {
        for (w in words) {
            addView(Kit.text(c, w, Nova.LABEL, Nova.TEXT_SOFT).apply {
                gravity = Gravity.CENTER
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
                setPadding(Nova.dpi(c, 10), 0, Nova.dpi(c, 10), 0)
            })
        }
    }

    companion object {
        /**
         * A name the camera keeps in capitals, as a name is written: KODACHROME, Kodachrome. Words of one or two letters (BW)
         * and those with a figure in them (HP5) stay as they are.
         */
        fun calm(name: String): String = name.split(' ').joinToString(" ") { w ->
            if (w.length < 3 || w.any { it.isDigit() } || w != w.uppercase()) w else w.take(1) + w.drop(1).lowercase()
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val tall = MeasureSpec.makeMeasureSpec(high, MeasureSpec.EXACTLY)
        val made = mutableListOf<MutableList<View>>()
        var x = 0
        for (i in 0 until childCount) {
            val tag = getChildAt(i)
            tag.measure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.AT_MOST), tall)
            if (made.isEmpty() || x + tag.measuredWidth > width) {
                made.add(mutableListOf())
                x = 0
            }
            made.last().add(tag)
            x += tag.measuredWidth + gap
        }
        rows = made.map { row ->
            // the room left, shared out; the last takes what doesn't divide
            val spare = width - gap * (row.size - 1) - row.sumOf { it.measuredWidth }
            row.mapIndexed { i, tag ->
                val wide = tag.measuredWidth + spare / row.size + if (i == row.lastIndex) spare % row.size else 0
                tag.measure(MeasureSpec.makeMeasureSpec(wide, MeasureSpec.EXACTLY), tall)
                tag to wide
            }
        }
        setMeasuredDimension(width, maxOf(0, rows.size * (high + gap) - gap))
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val out = Nova.dp(context, Nova.INSIDE.toFloat())
        rows.forEachIndexed { k, row ->
            var x = 0
            val y = k * (high + gap)
            row.forEachIndexed { i, (tag, wide) ->
                tag.layout(x, y, x + wide, y + high)
                x += wide + gap
                fun corner(outer: Boolean) = if (outer) out else maxOf(out / 2, Nova.dp(context, 4f)) // never under Nova's least curve
                val tl = corner(k == 0 && i == 0)
                val tr = corner(k == 0 && i == row.lastIndex)
                val br = corner(k == rows.lastIndex && i == row.lastIndex)
                val bl = corner(k == rows.lastIndex && i == 0)
                tag.background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(Nova.RAISED)
                    cornerRadii = floatArrayOf(tl, tl, tr, tr, br, br, bl, bl)
                }
            }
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
