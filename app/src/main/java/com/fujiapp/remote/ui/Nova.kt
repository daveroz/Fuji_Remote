package com.fujiapp.remote.ui

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.StateListDrawable
import android.util.TypedValue
import android.view.View
import android.widget.TextView
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Nova (see the Nova_Visuals repository), as this app wears it: each page's top on the app's picture ([StageView]), flat
 * cards with one curve, ecru for words and figures, one accent for what's chosen or live, the main action and the shutter.
 *
 * The drawing and the colours are Nova's Android classes' ([Theme], [Scene], [GlassBar]); this object is the app's way in.
 * Type is Futura 100, or Jost where the build has no licence for it, in Nova's five sizes and no others: a card's total
 * ([TOTAL]), a figure on its own ([SUB]), a row's name and its value ([NAME]), what explains it ([NOTE]), what names it ([LABEL]).
 */
object Nova {
    // the grounds, near black to ink
    const val BG = Theme.BG
    /** What a picture sits on until it loads. */
    const val SURFACE = Theme.GROUND
    const val CARD = Theme.CARD
    /** What can be tapped, and shows on a card: a button, a disc, a tag. */
    const val RAISED = Theme.RAISED
    /** The chosen cell of a switch, its word in ecru. */
    const val PICKED = Theme.PICKED
    /** Pressed: a card or a row. */
    const val PRESS = Theme.PRESS
    // lines: between rows, and a mark that's off
    const val BORDER_SOFT = Theme.DIV
    const val BORDER_STRONG = Theme.RING
    // text
    const val TEXT = Theme.TEXT
    const val TEXT_SOFT = Theme.TEXT_SOFT
    const val MUTED = Theme.MUTED
    const val DIM = Theme.DIM
    /** Chosen and not chosen: tabs (a switch's chosen word is ecru). */
    const val ON = Theme.ON
    const val OFF = Theme.OFF
    /** The one accent, for what's chosen and what's live. */
    const val KEY = Theme.CLAY
    // signals, always with words: the accent "needs a look", sage "fine"
    const val AMBER = Theme.AMBER
    const val GREEN = Theme.GREEN
    /** The parts of a figure: a ring's lit ticks. */
    const val STONE = 0xFFBCB7AC.toInt()

    const val TOTAL = 34f
    const val SUB = 22f
    const val NAME = 16f
    const val NOTE = 14f
    const val LABEL = 12f

    /** Nova's one curve (dp), and a shape's inside a card. */
    const val CURVE = Theme.R
    const val INSIDE = Theme.INSIDE

    /** Haptics: a button, a row, a tab; a switch's choice moving ([Theme.feel]). */
    const val TAP = Theme.TAP
    const val SWITCH = Theme.SWITCH

    /** A light tick under the finger ([TAP] or [SWITCH]), following the phone's touch-feedback setting. */
    fun feel(v: View?, kind: Int = TAP) = Theme.feel(v, kind)

    /** Book, for what you read; Medium, for labels, switches and figures; Bold, for a button's words only. */
    fun regular(c: Context): Typeface = Theme.uiMedium(c)
    fun medium(c: Context): Typeface = Theme.uiSemi(c)
    fun bold(c: Context): Typeface = Theme.uiBold(c)

    fun dp(c: Context, v: Float): Float = v * c.resources.displayMetrics.density
    fun dpi(c: Context, v: Int): Int = Math.round(dp(c, v.toFloat()))

    /** The page's margin (dp): 5.6% of the screen's width, 16 to 24, as the other apps'. */
    fun page(c: Context): Int {
        val m = c.resources.displayMetrics
        return Math.round(m.widthPixels / m.density * 0.056f).coerceIn(16, 24)
    }

    /** One of Nova's sizes, in pixels, as this font is drawn at it ([Theme.asDrawn]). */
    fun px(c: Context, size: Float): Float = dp(c, size) * Theme.asDrawn(c)

    /** Text that shrinks from [most] to fit its line, never under [least]. */
    fun autoSize(t: TextView, least: Float, most: Float) {
        val low = px(t.context, least).roundToInt()
        t.setAutoSizeTextTypeUniformWithConfiguration(low, max(low + 1, px(t.context, most).roundToInt()), 1, TypedValue.COMPLEX_UNIT_PX)
    }

    /** A flat box with a curve. */
    fun box(c: Context, fill: Int, radiusDp: Float): Drawable = Theme.box(c, fill, radiusDp)

    /** A card, and one that answers a touch. */
    fun card(c: Context): Drawable = Theme.card(c)
    fun cardPressable(c: Context): Drawable = pressable(Theme.card(c), box(c, PRESS, CURVE.toFloat()))

    /** A quieter action: a pill on the raised ground. */
    fun dark(c: Context): Drawable = pressable(Theme.button(c, false, false), Theme.button(c, false, true))

    /** The main action: a pill in the accent. Words on it are ecru. */
    fun key(c: Context): Drawable = pressable(Theme.button(c, true, false), Theme.button(c, true, true))

    /** A box to type in; [active] while typing. */
    fun well(c: Context, active: Boolean): Drawable = Theme.well(c, active)

    /** A status dot, square, 8 (sage fine, the accent a look or live, [BORDER_STRONG] off). */
    fun led(color: Int): Drawable = LedDrawable(color)

    fun pressable(normal: Drawable, pressed: Drawable): StateListDrawable = Theme.pressable(normal, pressed)
}
