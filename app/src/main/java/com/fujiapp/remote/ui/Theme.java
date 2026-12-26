package com.fujiapp.remote.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.widget.TextView;

/**
 * The look: Nova, the driver display (see the Nova_Visuals repository). A black page; flat #12110F cards, square, with
 * #2A2824 hairlines between rows; warm greys from black to ecru (#E9E0D0), which is for words only; burnt sienna (#8B5333)
 * fills the main action and the shutter, clay (#C18B68) marks the open tab and what's live; sage (#AAA58C) for "fine". Labels in spaced capitals and everything you read in sentence
 * case; a switch after a car's mode selector ({@code Kit.Segmented}) and a near-black tab bar with a light that glides along
 * its top edge ({@link GlassBar}). No glass, no glow, no gradients, no frames: things read by their grounds. Type is Futura 100:
 * Text Medium for reading, Bold for labels, titles and figures. Buttons and switches tick ({@link #feel}).
 */
final class Theme {
    private Theme() {}

    // the greys, black to ink
    static final int BG = 0xFF000000;        // the page: black, all over
    static final int SUNK = 0xFF0B0A09;      // a well (an input)
    /** A card: flat #12110F, square, no line round it. */
    static final int CARD = 0xFF12110F;
    static final int PRESS = 0xFF1B1A17;     // a card, row or button while pressed
    /** What can be tapped: a switch's cells, a button, a round button's disc. */
    static final int GROUND = 0xFF1B1A17;
    /** The same on a card, a box to type in, a number's tile. */
    static final int RAISED = 0xFF22201D;
    /** A box being typed in. */
    static final int TYPING = 0xFF2B2925;
    /** A button while held, a tag on a card. */
    static final int CHOSEN = 0xFF36332D;
    /** Burnt sienna: the main action, the extra number's tile; words on it in ecru. Held, darker. */
    static final int FILL = 0xFF8B5333, FILL_DOWN = 0xFF60402E;
    static final int DIV = 0xFF2A2824;       // hairlines between rows
    static final int EDGE = 0xFF3A3731;      // a button's or a well's line
    static final int RING = 0xFF5C574E;      // a frame round a readout, a round button's ring
    // text
    static final int TEXT = 0xFFE9E0D0;      // ecru, for words and figures only: titles, values
    static final int TEXT_SOFT = 0xFFBDB6A9; // soft: details
    static final int MUTED = 0xFF9C958A;     // label: kickers, hints
    static final int DIM = 0xFF7F796F;       // tick: the quietest text, axis ticks
    /** Chosen and not chosen (the tab bar's: clay and label). */
    static final int ON = 0xFFC18B68, OFF = 0xFF9C958A;
    /** Black on something light. */
    static final int INK = 0xFF000000;
    // the accent and the signals: clay for what's chosen, live or needs a look, sage for "fine"
    static final int CLAY = 0xFFC18B68;
    static final int SAGE = 0xFFAAA58C;
    /** "Needs a look": clay, always with words. */
    static final int AMBER = CLAY;
    /** "Fine": sage, always with words. */
    static final int GREEN = SAGE;

    private static final Scene LIGHT = Scene.idle();

    /** The one accent everything is drawn in: clay. */
    static Scene accent() {
        return LIGHT;
    }

    /** The accent (#C18B68), for what's chosen, live or stands out from fair. */
    static int key() {
        return LIGHT.key;
    }

    /** A hairline between rows: #2A2824. */
    static int hairline() {
        return DIV;
    }

    // ---- haptics ----

    /** A button, a row, a tab: a light tick. */
    static final int TAP = 0;
    /** A switch's choice moves (tap or swipe), not when the chosen one is tapped again. */
    static final int SWITCH = 1;
    /** Each repeat of a held stepper. */
    static final int STEP = 2;

    /**
     * A light tick under the finger, as Nova's haptics: {@link #TAP}, {@link #SWITCH} or {@link #STEP}. It follows the
     * phone's own touch-feedback setting, so someone who turned that off feels nothing.
     */
    static void feel(android.view.View v, int kind) {
        if (v == null) return;
        int k;
        if (kind == SWITCH) k = android.os.Build.VERSION.SDK_INT >= 34 ? android.view.HapticFeedbackConstants.SEGMENT_TICK
                : android.view.HapticFeedbackConstants.CONTEXT_CLICK;
        else if (kind == STEP) k = android.os.Build.VERSION.SDK_INT >= 34 ? android.view.HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
                : android.view.HapticFeedbackConstants.CLOCK_TICK;
        else k = android.view.HapticFeedbackConstants.CONTEXT_CLICK;
        v.performHapticFeedback(k);
    }

    /** Every animation a touch starts has ended this long after the finger touched (ms). */
    static final long SETTLED = 1200;
    /** When the finger last touched the screen ({@code SystemClock.uptimeMillis}), set by the activity. */
    static long touchedAt = -1;

    /** Nova's ease: quick out of the gate, landing softly without a long tail (cubic-bezier(0.2, 0.8, 0.2, 1)). */
    static android.animation.TimeInterpolator ease() {
        return new android.view.animation.PathInterpolator(0.2f, 0.8f, 0.2f, 1f);
    }

    private static Typeface uiMedium, uiSemi, uiBold, monoMedium, monoSemi, monoBold;

    /**
     * How large text is drawn for a given size. Every size was tuned for Carbon+, the font before Futura, whose capitals
     * are 0.58 of its size; Futura's are 0.754, so sizes are scaled by this to keep the same capital height.
     */
    static final float FONT_SCALE = 0.58f / 0.754f;

    private static synchronized void init(Context c) {
        if (uiMedium != null) return;
        Context app = c.getApplicationContext();
        // Futura 100 everywhere: Text Medium (cut for small sizes) for text and numbers, Bold for titles and labels.
        Typeface regular = load(app, "fonts/futura100-text-medium.otf", Typeface.create("sans-serif-medium", Typeface.NORMAL));
        Typeface bold = load(app, "fonts/futura100-bold.otf", Typeface.create("sans-serif", Typeface.BOLD));
        uiMedium = regular;
        uiSemi = regular;
        uiBold = bold;
        monoMedium = regular;
        monoSemi = regular;
        monoBold = bold;
    }

    private static Typeface load(Context c, String asset, Typeface fallback) {
        try {
            return Typeface.createFromAsset(c.getAssets(), asset);
        } catch (Exception e) {
            return fallback;
        }
    }

    static Typeface uiMedium(Context c) { init(c); return uiMedium; }
    static Typeface uiSemi(Context c) { init(c); return uiSemi; }
    static Typeface uiBold(Context c) { init(c); return uiBold; }
    static Typeface monoMedium(Context c) { init(c); return monoMedium; }
    static Typeface monoSemi(Context c) { init(c); return monoSemi; }
    static Typeface monoBold(Context c) { init(c); return monoBold; }

    // ---- drawables ----

    static float dp(Context c, float v) { return v * c.getResources().getDisplayMetrics().density; }

    /** A line's width: 1 dp, never under one pixel. */
    private static int line(Context c) {
        return Math.max(1, Math.round(dp(c, 1)));
    }

    /**
     * A plain box with an optional 1 dp line (stroke = 0 for none). Square, as everything in Nova; only a radius of 50 dp
     * or more (a pill's) is kept.
     */
    static GradientDrawable box(Context c, int fill, int stroke, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(radiusDp >= 50 ? dp(c, radiusDp) : 0);
        if (stroke != 0) g.setStroke(line(c), stroke);
        return g;
    }

    /** A card: flat #12110F, square, no line round it (the radius is kept for the callers; Nova's corners are square). */
    static Drawable card(Context c, float radiusDp) {
        return new Card(0, dp(c, 1), CARD);
    }

    /** A ring round something round: 1 dp, #5C574E, nothing inside it. */
    static Drawable ring(Context c) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(0);
        g.setStroke(line(c), RING);
        return g;
    }

    /** A round button's face: a disc on the ground (#1B1A17), no ring. */
    static Drawable disc(Context c) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(GROUND);
        return g;
    }

    /** A pill (the floating action): round ends, {@code fill}, and a 1 dp #3A3731 line round it when {@code edged}. */
    static GradientDrawable pill(Context c, int fill, boolean edged) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(c, 100));
        if (edged) g.setStroke(line(c), EDGE);
        return g;
    }

    /** A small tag: round ends on #36332D, which shows on a card, no line (its words carry {@code colour}). */
    static GradientDrawable tag(Context c, int colour) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(CHOSEN);
        g.setCornerRadius(dp(c, 100));
        return g;
    }

    /**
     * A box to type in: #22201D with a 2 dp #5C574E bar along its foot; while typing, #2B2925 with the bar in clay. No
     * frame. Square.
     */
    static Drawable well(Context c, float radiusDp, boolean active) {
        GradientDrawable g = new GradientDrawable();
        GradientDrawable bar = new GradientDrawable();
        g.setColor(active ? TYPING : RAISED);
        bar.setColor(active ? CLAY : RING);
        android.graphics.drawable.LayerDrawable l = new android.graphics.drawable.LayerDrawable(new Drawable[]{g, bar});
        l.setLayerGravity(1, android.view.Gravity.BOTTOM | android.view.Gravity.FILL_HORIZONTAL);
        l.setLayerHeight(1, Math.max(2, Math.round(dp(c, 2))));
        return l;
    }

    /** A card ({@link #card}): a flat fill in its shape. */
    static final class Card extends Drawable {
        private final float radius;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF box = new RectF();

        Card(float radius, float px, int fill) {
            this.radius = radius;
            paint.setColor(fill);
        }

        @Override
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            if (b.width() <= 0 || b.height() <= 0) return;
            box.set(b);
            float r = Math.min(radius, b.height() / 2f);
            if (r <= 0) canvas.drawRect(box, paint);
            else canvas.drawRoundRect(box, r, r, paint);
        }

        @Override
        public void getOutline(android.graphics.Outline outline) {
            outline.setRect(getBounds());
        }

        @Override public void setAlpha(int alpha) { paint.setAlpha(alpha); }
        @Override public void setColorFilter(ColorFilter cf) { paint.setColorFilter(cf); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    /**
     * The screen's main action, or something that's on: filled in burnt sienna (#8B5333) with ecru words;
     * pressed, #60402E. Square; a button with words is {@link #button}.
     */
    static Drawable lit(Context c, float radiusDp, boolean pressed) {
        int fill = pressed ? FILL_DOWN : FILL;
        return box(c, fill, fill, 0);
    }

    /** A quiet button's fill: the raised ground, which shows on a card and on the page; held, #36332D. */
    static int darkFill() {
        return RAISED;
    }

    /** A quiet button's line: none (kept for the callers). */
    static int darkEdge() {
        return 0;
    }

    /**
     * A button with words: a pill, on the raised ground or, for the screen's main action, filled in burnt sienna; held, a
     * step lighter (sienna, darker).
     */
    static Drawable button(Context c, boolean lit, boolean pressed) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(lit ? (pressed ? FILL_DOWN : FILL) : (pressed ? CHOSEN : RAISED));
        g.setCornerRadius(dp(c, 24));
        return g;
    }

    /** A button's fill, flat (Nova has no gradients): {@code fill} all over {@code box}. */
    static android.graphics.Shader crystal(RectF box, int fill) {
        return new android.graphics.LinearGradient(box.left, box.top, box.right, box.bottom, fill, fill,
                android.graphics.Shader.TileMode.CLAMP);
    }

    /** Kept for the callers: lines are even all round in Nova, so these only say the line is there. */
    static final float[] DARK_RIM = {1f, 1f, 1f, 1f, 1f, 1f, 1f};
    static final float[] LIT_RIM = DARK_RIM;

    /** A line's colour along its length: in Nova an even 1 px line in {@code colour}, as strong as the strongest of {@code alphas}. */
    static android.graphics.Shader glassEdge(RectF box, int colour, float[] alphas) {
        float a = 0;
        for (float x : alphas) a = Math.max(a, x);
        int c = Scene.alpha(colour, Math.min(1f, a));
        return new android.graphics.LinearGradient(box.left, box.top, box.right, box.bottom, c, c,
                android.graphics.Shader.TileMode.CLAMP);
    }

    /** Something that's off (a chip): on the raised ground, no line; held, #36332D. Square; a button with words is {@link #button}. */
    static Drawable dark(Context c, float radiusDp, boolean pressed) {
        return box(c, pressed ? CHOSEN : darkFill(), 0, 0);
    }

    /** A round button for an icon alone (44): a disc on the raised ground, no ring; held, #36332D. */
    static Drawable darkRound(Context c, boolean pressed) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(pressed ? CHOSEN : RAISED);
        return g;
    }

    /** A TextView in Futura, its size set for it ({@link #FONT_SCALE}). No fringe, no glow. */
    static class FringeText extends TextView {
        /** Sizes as tuned for Carbon+, drawn at the same capital height in Futura ({@link #FONT_SCALE}). */
        @Override
        public void setTextSize(int unit, float size) {
            super.setTextSize(unit, size * FONT_SCALE);
        }

        FringeText(Context c) {
            super(c);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            Lens.text(this, canvas);
            super.onDraw(canvas);
        }
    }

    /** Figures: plain ink, tabular, never letter-spaced (the name is from when they were polished silver). */
    static class Chrome extends TextView {
        Chrome(Context c) {
            super(c);
            setFontFeatureSettings("tnum");
        }

        @Override
        public void setTextSize(int unit, float size) {
            super.setTextSize(unit, size * FONT_SCALE);
        }
    }

    /** An input in Futura, as {@link FringeText}. */
    static class FringeEdit extends android.widget.EditText {
        @Override
        public void setTextSize(int unit, float size) {
            super.setTextSize(unit, size * FONT_SCALE);
        }

        FringeEdit(Context c) {
            super(c);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            Lens.text(this, canvas);
            super.onDraw(canvas);
        }
    }

    /** Small label (a kicker): capitals, 12, spaced +0.08em, as Nova's labels. */
    static void label(Context c, TextView t) {
        t.setAllCaps(true);
        t.setTypeface(uiMedium(c));
        t.setTextSize(12);
        t.setLetterSpacing(0.08f);
    }

    static StateListDrawable pressable(Drawable normal, Drawable pressed) {
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_pressed}, pressed);
        s.addState(new int[]{}, normal);
        return s;
    }

    /**
     * A 1 dp frame that traces itself in, as the display's start-up: the line runs round from the top left, clockwise,
     * in {@code ms}, starting {@code delayMs} after it was made, in {@code colour}, over {@code fill} (0 for none).
     * Square. Made just after a touch, it's squeezed to end by {@link #SETTLED} after that touch, however long the
     * screen took to build.
     */
    static final class Frame extends Drawable {
        private final Paint fill = new Paint(), stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float width;
        private final long born = android.os.SystemClock.uptimeMillis();
        private final long start, end;
        private final android.animation.TimeInterpolator ease = ease();
        private final Path path = new Path(), part = new Path();
        private final android.graphics.PathMeasure measure = new android.graphics.PathMeasure();

        Frame(Context c, int colour, int fillColour, long delayMs, long ms) {
            width = line(c);
            fill.setColor(fillColour);
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeWidth(width);
            stroke.setStrokeCap(Paint.Cap.SQUARE);
            stroke.setStrokeJoin(Paint.Join.MITER);
            stroke.setColor(colour);
            long delay = Math.max(0, delayMs), length = Math.max(1, ms);
            long limit = touchedAt + SETTLED - 50, left = limit - born;
            if (touchedAt >= 0 && born - touchedAt < SETTLED && delay + length > left) { // squeeze it into what's left
                float k = Math.max(240f, left) / (delay + length);
                delay = Math.round(delay * k);
                length = Math.max(1, Math.round(length * k));
            }
            start = born + delay;
            end = start + length;
        }

        @Override
        protected void onBoundsChange(Rect b) {
            float in = width / 2f;
            path.rewind();
            path.moveTo(b.left + in, b.top + in);
            path.lineTo(b.right - in, b.top + in);
            path.lineTo(b.right - in, b.bottom - in);
            path.lineTo(b.left + in, b.bottom - in);
            path.close();
            measure.setPath(path, true);
        }

        @Override
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            if (b.width() <= 0 || b.height() <= 0) return;
            if ((fill.getColor() >>> 24) != 0) canvas.drawRect(b, fill);
            float t = (android.os.SystemClock.uptimeMillis() - start) / (float) (end - start);
            if (t >= 1f) {
                canvas.drawPath(path, stroke);
                return;
            }
            if (t > 0f) {
                part.rewind();
                measure.getSegment(0, measure.getLength() * ease.getInterpolation(t), part, true);
                canvas.drawPath(part, stroke);
            }
            invalidateSelf();
        }

        @Override public void setAlpha(int alpha) { stroke.setAlpha(alpha); fill.setAlpha(alpha); }
        @Override public void setColorFilter(ColorFilter cf) { stroke.setColorFilter(cf); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
}
