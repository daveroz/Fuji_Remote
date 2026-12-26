package com.fujiapp.remote.ui

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.view.View
import android.graphics.drawable.StateListDrawable
import android.util.TypedValue
import android.widget.TextView
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Nova, the driver display (see the Nova_Visuals repository), as the trip planner, SAB Monitor, LotoLab, Worldly and
 * the TV launcher wear it: a black page; flat #12110F cards, square, #2A2824 hairlines between rows; warm greys from black
 * to ecru (#E9E0D0, words only); burnt sienna (#8B5333) fills the main action, clay (#C18B68) marks what's live; sage (#AAA58C) means fine and
 * clay "needs a look", always with words. No glass, no glow, no gradients, no frames: things read by their grounds.
 *
 * The drawing is Nova's Android classes ([Theme], [Stage], [Scene], [GlassBar]); this object is the app's way in. Type
 * is Futura 100 (`assets/fonts/`): Text Medium for reading, Bold for titles, figures and what's chosen. Sizes are given
 * as they were tuned for Carbon+, the font before, and drawn at the same capital height ([FONT_SCALE]). Buttons,
 * tabs and switches tick ([feel]).
 */
object Nova {
    // the greys, black to ink
    const val BG = 0xFF000000.toInt()
    /** What a picture sits on until it loads, and a switch's first cell. */
    const val SURFACE = 0xFF1B1A17.toInt()
    /** A card: flat #12110F. */
    const val CARD = 0xFF12110F.toInt()
    /** What can be tapped, and shows on a card: a button, a chip, a disc. */
    const val RAISED = 0xFF22201D.toInt()
    /** A button held, a tag. */
    const val CHOSEN = 0xFF36332D.toInt()
    /** The chosen cell of a switch or a set, its word in ecru. */
    const val PICKED = 0xFF4A463E.toInt()
    /** Burnt sienna: the main button and the shutter, words on it in ecru; held, darker. */
    const val FILL = 0xFF8B5333.toInt()
    const val FILL_DOWN = 0xFF60402E.toInt()
    /** The parts of a figure: a ring's lit ticks. */
    const val STONE = 0xFFBCB7AC.toInt()
    /** Pressed: a card or a row. */
    const val PRESS = 0xFF1B1A17.toInt()
    /** Ink: what lines were drawn in as fractions of (kept so `Scene.alpha(ICE, a)` still gives a grey). */
    const val ICE = 0xFFE9E0D0.toInt()
    // lines: between rows, round buttons and wells, round frames and readouts
    const val BORDER_SOFT = 0xFF2A2824.toInt()
    const val BORDER = 0xFF3A3731.toInt()
    const val BORDER_STRONG = 0xFF5C574E.toInt()
    // text
    const val TEXT = 0xFFE9E0D0.toInt()
    const val TEXT_SOFT = 0xFFBDB6A9.toInt()
    const val MUTED = 0xFF9C958A.toInt()
    const val DIM = 0xFF7F796F.toInt()
    /** Chosen and not chosen: tabs (a switch's chosen word is ecru). */
    const val ON = 0xFFC18B68.toInt()
    const val OFF = 0xFF9C958A.toInt()
    /** Black on something light. */
    const val INK = 0xFF000000.toInt()
    // the one accent: clay, for what's chosen and what's live
    const val KEY = 0xFFC18B68.toInt()
    const val KEY_DEEP = 0xFF8E6248.toInt()
    const val KEY_HOT = 0xFFE6C7B1.toInt()
    const val CLAY = KEY
    // signals, always with words: clay "needs a look", sage "fine"
    const val AMBER = 0xFFC18B68.toInt()
    const val GREEN = 0xFFAAA58C.toInt()
    const val SAGE = GREEN

    /**
     * How large text is drawn for a given size: sizes were tuned for Carbon+, whose capitals are 0.58 of its size;
     * Futura's are 0.754.
     */
    const val FONT_SCALE = 0.58f / 0.754f

    /** A control's corner (buttons, wells), and a card's: square, as everything in Nova. */
    const val CONTROL_RADIUS = 0f
    const val CARD_RADIUS = 0f

    /** Haptics: a button, a row, a tab; a switch's choice moving; a held stepper's repeat ([Theme.feel]). */
    const val TAP = Theme.TAP
    const val SWITCH = Theme.SWITCH
    const val STEP = Theme.STEP

    /** A light tick under the finger ([TAP], [SWITCH] or [STEP]), following the phone's touch-feedback setting. */
    fun feel(v: View?, kind: Int = TAP) = Theme.feel(v, kind)

    fun regular(c: Context): Typeface = Theme.uiMedium(c)
    fun bold(c: Context): Typeface = Theme.uiBold(c)

    fun dp(c: Context, v: Float): Float = v * c.resources.displayMetrics.density
    fun dpi(c: Context, v: Int): Int = Math.round(dp(c, v.toFloat()))

    /** A text size as tuned for Carbon+, in Futura (sp). */
    fun sp(v: Float): Float = v * FONT_SCALE

    /** Text that shrinks to fit, between sizes tuned for Carbon+ ([sp]). */
    fun autoSize(t: TextView, minSp: Int, maxSp: Int) {
        val m = t.resources.displayMetrics
        fun px(v: Int) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp(v.toFloat()), m).roundToInt()
        t.setAutoSizeTextTypeUniformWithConfiguration(px(minSp), max(px(minSp) + 1, px(maxSp)), 1, TypedValue.COMPLEX_UNIT_PX)
    }

    /** A box with an optional 1 dp line (stroke = 0 for none): square, unless [radiusDp] is a pill's (50 or more). */
    fun box(c: Context, fill: Int, stroke: Int, radiusDp: Float): Drawable =
        RoundedDrawable(fill, stroke, if (stroke != 0) max(1f, dp(c, 1f)) else 0f, if (radiusDp >= 50f) dp(c, radiusDp) else 0f)

    /** What a surface is: a card, the ground under a choice, a box to type in, or a bar that floats (a notice). */
    enum class Tone { CARD, RAISED, WELL, BAR }

    /**
     * A surface ([Tone]): a card is flat #12110F, #1B1A17 pressed; a choice is on #4A463E; a well is
     * #22201D with a 2 dp bar at its foot, clay while [pressed] (an input while typing); a bar is #2B2925. No frames. All
     * square.
     */
    fun glass(c: Context, radiusDp: Float, tone: Tone = Tone.CARD, pressed: Boolean = false): Drawable {
        val r = if (radiusDp < 0) CONTROL_RADIUS else radiusDp
        return when (tone) {
            Tone.CARD -> if (pressed) box(c, PRESS, 0, 0f) else Theme.card(c, r)
            Tone.RAISED -> RaisedDrawable(c, dp(c, r))
            Tone.WELL -> Theme.well(c, r, pressed)
            Tone.BAR -> BarDrawable(c, dp(c, r))
        }
    }

    /** A surface that answers a touch: #1B1A17 while pressed. */
    fun glassPressable(c: Context, radiusDp: Float, tone: Tone = Tone.CARD): Drawable =
        pressable(glass(c, radiusDp, tone), glass(c, radiusDp, tone, pressed = true))

    /** A quieter action: a pill on the raised ground, #36332D held. */
    fun dark(c: Context): Drawable = pressable(Theme.button(c, false, false), Theme.button(c, false, true))

    /** A round button for an icon alone (44): a disc on the raised ground; held, #36332D. */
    fun bubble(c: Context, pressed: Boolean = false): Drawable = Theme.darkRound(c, pressed)

    /** The main action: a pill filled in burnt sienna (#8B5333), #60402E held. Words on it are ecru. */
    fun key(c: Context): Drawable = pressable(Theme.button(c, true, false), Theme.button(c, true, true))

    /** Something that's on: filled in burnt sienna, filling its bounds, so it's the same size as what's beside it. */
    fun lit(c: Context, radiusDp: Float, pressed: Boolean = false): Drawable = Theme.lit(c, radiusDp, pressed)

    /** A round button's face (a disc on the ground), and a ring alone. */
    fun disc(c: Context): Drawable = Theme.disc(c)
    fun ring(c: Context): Drawable = Theme.ring(c)

    /** A status dot, square, a third of the view's size (sage fine, clay a look, #5C574E off). */
    fun led(color: Int): Drawable = LedDrawable(color)

    fun pressable(normal: Drawable, pressed: Drawable): StateListDrawable = StateListDrawable().apply {
        addState(intArrayOf(android.R.attr.state_pressed), pressed)
        addState(intArrayOf(), normal)
    }

    /**
     * A label (a kicker): capitals, Text Medium, spaced +0.08em, as Nova's labels; the default 11 (as tuned for
     * Carbon+) is Nova's 12.
     */
    fun label(c: Context, t: TextView, sizeSp: Float = 11f, color: Int = MUTED) {
        t.isAllCaps = true
        t.typeface = regular(c)
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp * 12f / 11f)
        t.letterSpacing = 0.08f
        t.setTextColor(color)
    }
}
