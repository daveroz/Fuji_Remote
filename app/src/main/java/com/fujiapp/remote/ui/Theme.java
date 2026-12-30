package com.fujiapp.remote.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.widget.TextView;

/**
 * The app's look: Nova (see the Nova_Visuals repository) in a ground of its own, as dark as Budgetwise's, the trip planner's and
 * the other apps'. Each page's top stands on the app's picture ({@link StageView}); flat cards with one curve ({@link #R}),
 * hairlines between rows; ecru (#E9E0D0) for words and figures; one accent for what's chosen or live, the main action, the
 * shutter and what needs a look: 60 / 30 / 10; sage for "fine". Labels are spaced capitals, everything you read and a switch's
 * words sentence case. Buttons with words are pills. Type is Futura 100, or Jost where the build has no licence for it: Book for
 * what you read, Medium for labels, switches and figures, Bold for a button's words. Buttons and switches tick ({@link #feel}).
 */
final class Theme {
    private Theme() {}

    /** Nova's one curve (12), a shape's inside a card (6), and a picture's in a card (4). */
    static final int R = 12, INSIDE = 6, CELL = 4;

    // the grounds, near black to ink
    static final int BG = 0xFF060404;        // the page: a near black of the app's own
    /** A card: flat, no line round it. */
    static final int CARD = 0xFF150D0D;
    static final int PRESS = 0xFF201617;     // a card or row while pressed
    /** What can be tapped: a switch, a round button's disc. */
    static final int GROUND = 0xFF1B1212;
    /** The same on a card: a button, a box to type in. */
    static final int RAISED = 0xFF23191A;
    /** A button while held. */
    static final int CHOSEN = 0xFF2C2323;
    /** The chosen cell of a switch, its word in ecru. */
    static final int PICKED = 0xFF3E3334;
    /** The accent, filled: a page's leading switch, the main action, the shutter; words on it in ecru. Held, darker. */
    static final int FILL = 0xFF5C6248, FILL_DOWN = 0xFF3F4431;
    static final int DIV = 0xFF23191A;       // hairlines between rows
    static final int RING = 0xFF5B4F50;      // a dot that's off
    // text
    static final int TEXT = 0xFFE9E0D0;      // ecru, for words and figures only: titles, values
    static final int TEXT_SOFT = 0xFFBDB6A9; // soft: details
    static final int MUTED = 0xFF9C958A;     // label: kickers, hints
    static final int DIM = 0xFF7F796F;       // tick: the quietest text, axis ticks
    /** Chosen and not chosen (the tab bar's): the accent and label. */
    static final int ON = 0xFFA3A98C, OFF = 0xFF9C958A;
    // the accent and the signals: the accent for what's chosen, live or needs a look, sage for "fine"
    static final int CLAY = 0xFFA3A98C;
    static final int SAGE = 0xFFAAA58C;
    /** "Needs a look": the accent, always with words. */
    static final int AMBER = CLAY;
    /** "Fine": sage, always with words. */
    static final int GREEN = SAGE;

    private static final Scene LIGHT = Scene.idle();

    /** The one accent everything is drawn in. */
    static Scene accent() {
        return LIGHT;
    }

    /** The accent, for what's chosen, live or stands out from fair. */
    static int key() {
        return LIGHT.key;
    }

    /** A hairline between rows. */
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

    private static Typeface uiMedium, uiSemi, uiDemi, uiBold, fig;

    private static float asDrawn;

    /**
     * What the app's sizes are drawn at, as in every Nova app (docs/03): Futura 100's capitals are 0.754 of its size and
     * Nova's sizes were set for capitals of 0.70 (Jost's), so it is drawn at 92.8% of them; Jost at 1.
     */
    static float asDrawn(Context c) {
        if (asDrawn == 0) {
            Paint p = new Paint();
            p.setTypeface(uiSemi(c));
            p.setTextSize(1000);
            Rect h = new Rect();
            p.getTextBounds("H", 0, 1, h);
            asDrawn = h.height() > 735 ? 0.928f : 1f;
        }
        return asDrawn;
    }

    /** Lines {@code k} times the text's size apart, for text that wants others than its size's own ({@link Ruled#usual}). */
    static void lines(TextView t, float k) {
        ((Ruled) t).lines(k);
    }

    /**
     * A text of the app's. Its size is in dp, as Nova's type is set to its layout (the phone's own text size would break it), and
     * its lines are as tall as Budgetwise's and the trip planner's, whatever the font's own: so a card is as tall as theirs.
     */
    static class Ruled extends TextView {
        private Line line; // made when first needed: the first text is set before this class's own fields are
        private float by, size;

        Ruled(Context c) {
            super(c);
            setIncludeFontPadding(false);
        }

        /** In pixels, the size is as drawn (one measured with the text's own paint); otherwise it's Nova's. */
        @Override
        public void setTextSize(int unit, float v) {
            boolean drawn = unit == android.util.TypedValue.COMPLEX_UNIT_PX;
            float d = getResources().getDisplayMetrics().density, k = asDrawn(getContext());
            size = drawn ? v / k : v * d;
            line().tall = Math.round(size * (by == 0 ? usual(size / d) : by));
            super.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, size * k);
        }

        /** Lines {@code times} the size. */
        void lines(float times) {
            by = times;
            line().tall = Math.round(size * by);
            setText(getText());
        }

        /** How tall its lines are, in sizes: what is read is looser, a label tighter. */
        float usual(float dp) { return dp > 15 ? 1.25f : dp > 13 ? 1.4f : dp > 11.5f ? 1.2f : 1f; }

        private Line line() {
            if (line == null) line = new Line();
            return line;
        }

        @Override
        public void setText(CharSequence text, BufferType type) {
            if (text == null || text.length() == 0) {
                super.setText(text, type);
                return;
            }
            android.text.SpannableString s = new android.text.SpannableString(text.toString());
            s.setSpan(line(), 0, s.length(), android.text.Spanned.SPAN_INCLUSIVE_INCLUSIVE);
            super.setText(s, type);
        }
    }

    /** A line of a height of its own, what the font leaves or lacks shared over and under it, as CSS does. */
    private static final class Line implements android.text.style.LineHeightSpan {
        int tall;

        @Override
        public void chooseHeight(CharSequence text, int start, int end, int from, int at, Paint.FontMetricsInt fm) {
            if (tall <= 0) return;
            fm.descent += Math.round((tall - (fm.descent - fm.ascent)) / 2f);
            fm.ascent = fm.descent - tall;
            fm.top = fm.ascent;
            fm.bottom = fm.descent;
        }
    }

    private static synchronized void init(Context c) {
        if (uiMedium != null) return;
        Context app = c.getApplicationContext();
        // Futura 100, which the build unlocks into assets/fonts from .github/futura100.tar.enc with the FUTURA100_KEY secret, else Jost,
        // Nova's stand-in: Book (400) for what you read, Medium (500) for tabs and figures, Demibold (600) for titles and what's chosen, Bold (700) for a button's words alone.
        Typeface regular = load(app, "fonts/futura100-text-400.otf", load(app, "fonts/jost-400.ttf", Typeface.create("sans-serif", Typeface.NORMAL)));
        Typeface jost = load(app, "fonts/jost-500.ttf", Typeface.create("sans-serif-medium", Typeface.NORMAL));
        Typeface medium = load(app, "fonts/futura100-text-500.otf", jost);
        fig = load(app, "fonts/futura100-figures-500.otf", medium);
        uiMedium = regular;
        uiSemi = medium;
        uiDemi = load(app, "fonts/futura100-text-600.otf", load(app, "fonts/jost-600.ttf", Typeface.create("sans-serif", Typeface.BOLD)));
        uiBold = load(app, "fonts/futura100-text-700.otf", load(app, "fonts/jost-700.ttf", Typeface.create("sans-serif", Typeface.BOLD)));
    }

    private static Typeface load(Context c, String asset, Typeface fallback) {
        try {
            return Typeface.createFromAsset(c.getAssets(), asset);
        } catch (Exception e) {
            return fallback;
        }
    }

    /** Book (400): what you read, a row's name and its value. */
    static Typeface uiMedium(Context c) { init(c); return uiMedium; }
    /** Medium (500): tabs, small capitals. */
    static Typeface uiSemi(Context c) { init(c); return uiSemi; }
    /** Demibold (600): a title, a section, what's chosen, a sum. */
    static Typeface uiDemi(Context c) { init(c); return uiDemi; }
    /** Bold (700): a button's words, nothing else. */
    static Typeface uiBold(Context c) { init(c); return uiBold; }
    /** Medium (500, the display cut): figures that stand out. Numbers are never bold. */
    static Typeface fig(Context c) { init(c); return fig; }

    // ---- drawables ----

    static float dp(Context c, float v) { return v * c.getResources().getDisplayMetrics().density; }

    /** A flat box with a curve of {@code radiusDp}. */
    static GradientDrawable box(Context c, int fill, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(c, radiusDp));
        return g;
    }

    /** A card: flat, Nova's curve, no line round it. */
    static Drawable card(Context c) {
        return new Card(dp(c, R), CARD);
    }

    /** A card ({@link #card}): a flat fill in its shape. */
    static final class Card extends Drawable {
        private final float radius;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF box = new RectF();

        Card(float radius, int fill) {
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
            outline.setRoundRect(getBounds(), radius);
        }

        @Override public void setAlpha(int alpha) { paint.setAlpha(alpha); }
        @Override public void setColorFilter(ColorFilter cf) { paint.setColorFilter(cf); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    /** A button with words: a pill, in the accent for the page's main action, else on the raised ground; held, a step on. */
    static Drawable button(Context c, boolean lit, boolean pressed) {
        return box(c, lit ? (pressed ? FILL_DOWN : FILL) : (pressed ? CHOSEN : RAISED), 22);
    }

    /** A box to type in: the raised ground, a shape's curve, a 2 dp bar along its foot, in the accent while typing. */
    static Drawable well(Context c, boolean active) {
        final float r = dp(c, INSIDE), bar = Math.max(2, dp(c, 2));
        return new Drawable() {
            private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

            @Override
            public void draw(Canvas k) {
                Rect b = getBounds();
                p.setColor(active ? CLAY : RING);
                k.drawRoundRect(b.left, b.top, b.right, b.bottom, r, r, p);
                k.save();
                k.clipRect(b.left, b.top, b.right, b.bottom - bar);
                p.setColor(RAISED);
                k.drawRoundRect(b.left, b.top, b.right, b.bottom, r, r, p);
                k.restore();
            }

            @Override public void setAlpha(int alpha) { }
            @Override public void setColorFilter(ColorFilter cf) { }
            @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
        };
    }

    /** Words ({@link Ruled}). No fringe, no glow. */
    static class FringeText extends Ruled {
        FringeText(Context c) {
            super(c);
        }
    }

    /** Figures: plain ink, tabular, never letter-spaced (the name is from when they were polished silver). */
    static class Chrome extends Ruled {
        Chrome(Context c) {
            super(c);
            setFontFeatureSettings("tnum");
        }

        @Override
        float usual(float dp) { return dp > 17 ? 1f : 1.2f; }
    }

    /** What names a card or a figure: a sentence, 14, regular. */
    static void label(Context c, TextView t) {
        t.setTypeface(uiMedium(c));
        t.setTextSize(14);
    }

    static StateListDrawable pressable(Drawable normal, Drawable pressed) {
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_pressed}, pressed);
        s.addState(new int[]{}, normal);
        return s;
    }
}
