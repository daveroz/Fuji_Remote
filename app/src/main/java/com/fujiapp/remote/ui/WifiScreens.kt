package com.fujiapp.remote.ui

import android.graphics.Bitmap
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.fujiapp.remote.wifi.CardPhoto
import com.fujiapp.remote.wifi.FujiWifi
import com.fujiapp.remote.wifi.Stops
import com.fujiapp.remote.wifi.WifiPhase
import kotlinx.coroutines.launch

/** Browse the card and download pictures, over the camera's Wi-Fi. */
class PhotosScreen(private val a: MainActivity) : Screen {
    private val c = a
    private val count = Kit.figure(c, "—")
    private val status = Kit.note(c)
    private val progress = Kit.progress(c)
    private val grid = Kit.column(c)
    private val selected = LinkedHashSet<Int>()
    // Chosen pictures are imported even if they were before (a damaged copy can be replaced);
    // "Newest 10" skips the ones already on the phone.
    private val importSelected = Kit.button(c, "Download", icon = LineIcon.Kind.DOWNLOAD) { importNow(selectedPhotos(), again = true) }
    private val importNewest = Kit.button(c, "Newest 10", Kit.Style.SECONDARY, LineIcon.Kind.DOWNLOAD) { importNow(a.wifi.photos.value.take(10).map { it.photo }, again = false) }
    private val more = Kit.button(c, "Load more", Kit.Style.QUIET) { a.wifi.loadMore() }
    private var shown: List<CardPhoto>? = null

    override val seam: View = Kit.card(c).apply {
        addView(Kit.row(c).apply {
            addView(Kit.column(c).apply {
                addView(Kit.label(c, "Pictures on the card"))
                addView(count, Kit.lp(top = Nova.dpi(c, 8)))
            }, Kit.lp(0, weight = 1f))
            addView(Kit.iconButton(c, LineIcon.Kind.CLOSE, "Close") { a.closeCameraPage() })
        })
        addView(status, Kit.lp(top = Nova.dpi(c, 8)))
        addView(progress, Kit.lp(top = Nova.dpi(c, 12)))
        addView(Kit.buttons(c, importSelected, importNewest), Kit.lp(top = Nova.dpi(c, 16)))
    }

    override val page = Kit.page(c, Kit.column(c).apply {
        addView(seam)
        addView(grid, Kit.lp(top = Nova.dpi(c, 12)))
        addView(more, Kit.lp(top = Nova.dpi(c, 8)))
    })

    private fun selectedPhotos() = a.wifi.photos.value.filter { it.photo.handle in selected }.map { it.photo }

    private fun importNow(list: List<com.fujiapp.remote.wifi.FujiWifi.Photo>, again: Boolean) {
        if (list.isEmpty()) {
            a.showNotice("Tap pictures to select them first.")
            return
        }
        a.wifi.importPhotos(list, again)
        selected.clear()
        shown = null
        render()
    }

    fun render() {
        val w = a.wifi
        val phase = w.phase.value
        val busy = phase is WifiPhase.Working || w.progress.value?.endsWith("%") == true || w.progress.value?.startsWith("Reading") == true
        progress.visibility = if (busy) View.VISIBLE else View.GONE
        status.text = when (phase) {
            is WifiPhase.Working -> phase.message
            is WifiPhase.Failed -> "Couldn't connect: ${phase.message}"
            WifiPhase.Photos -> w.progress.value ?: "Tap pictures to select them."
            else -> "Not connected."
        }
        status.setTextColor(if (phase is WifiPhase.Failed) Nova.AMBER else Nova.MUTED)
        val ready = phase == WifiPhase.Photos
        count.text = if (ready) String.format(java.util.Locale.getDefault(), "%,d", w.totalOnCard) else "—"
        Kit.setEnabled(importSelected, ready && selected.isNotEmpty())
        importSelected.text = if (selected.isEmpty()) "Download" else "Download ${selected.size}"
        Kit.setEnabled(importNewest, ready && w.photos.value.isNotEmpty())
        more.visibility = if (ready && w.canLoadMore) View.VISIBLE else View.GONE
        val list = w.photos.value
        if (list !== shown) {
            shown = list
            drawGrid(list)
        }
    }

    private fun drawGrid(list: List<CardPhoto>) {
        grid.removeAllViews()
        list.chunked(3).forEach { rowItems ->
            grid.addView(Kit.row(c).apply {
                rowItems.forEachIndexed { i, cp ->
                    addView(tile(cp), LinearLayout.LayoutParams(0, Kit.WRAP, 1f).apply { if (i > 0) marginStart = Nova.dpi(c, 8) })
                }
                repeat(3 - rowItems.size) { addView(View(c), LinearLayout.LayoutParams(0, 1, 1f).apply { marginStart = Nova.dpi(c, 8) }) }
            }, Kit.lp(bottom = Nova.dpi(c, 8)))
        }
    }

    private fun tile(cp: CardPhoto): View = Kit.column(c).apply {
        val on = cp.photo.handle in selected
        background = if (on) Nova.box(c, Nova.PICKED, Nova.CURVE.toFloat()) else Nova.card(c)
        val inset = Nova.dpi(c, 4)
        setPadding(inset, inset, inset, Nova.dpi(c, 8))
        addView(RoundedFrame(c, Nova.dp(c, 8f), Nova.SURFACE).apply {
            addView(ImageView(c).apply {
                scaleType = ImageView.ScaleType.CENTER_CROP
                if (cp.thumb != null) setImageBitmap(cp.thumb)
            }, FrameLayout.LayoutParams(Kit.MATCH, Kit.MATCH))
        }, LinearLayout.LayoutParams(Kit.MATCH, Nova.dpi(c, 78)))
        addView(Kit.text(c, cp.photo.name, Nova.LABEL, if (cp.imported) Nova.GREEN else if (on) Nova.TEXT else Nova.MUTED, medium = true).apply { maxLines = 1; gravity = Gravity.CENTER }, Kit.lp(top = Nova.dpi(c, 6)))
        isClickable = true
        setOnClickListener {
            if (!selected.remove(cp.photo.handle)) selected.add(cp.photo.handle)
            shown = null
            render()
        }
    }
}

/**
 * Remote shooting over Wi-Fi, on one screen: the live view with the mode, focus mode, shots left and battery over it; the
 * aperture, shutter speed, exposure and ISO, with one dial that turns the chosen one; film simulation, white balance, flash
 * and timer; focus and the shutter.
 */
class RemoteScreen(private val a: MainActivity) : Screen {
    private val c = a
    /** A short phone: a smaller picture and no hint, so the shutter is in reach without scrolling. */
    private val short = c.resources.configuration.screenHeightDp < 720
    private val status = Kit.text(c, null, Nova.NOTE, Nova.TEXT_SOFT)
    private val progress = Kit.progress(c)
    private val live = TapImageView(c).apply {
        scaleType = ImageView.ScaleType.FIT_CENTER
        setBackgroundColor(Nova.BG)
        contentDescription = "Live view. Tap to focus there."
    }
    private val marker = View(c).apply {
        background = RoundedDrawable(0, Nova.KEY, Nova.dp(c, 1.5f), 0f) // where it focuses: a square in the accent
        visibility = View.GONE
    }
    /** The picture just taken, shown for a moment over the live view. */
    private val postview = ImageView(c).apply {
        scaleType = ImageView.ScaleType.FIT_CENTER
        setBackgroundColor(Nova.BG)
        visibility = View.GONE
        contentDescription = "The picture just taken"
    }
    /** "Saving", over the live view while the camera finishes a shot. */
    private val saving = Kit.text(c, "Saving…", Nova.NOTE, Nova.TEXT, medium = true).apply {
        gravity = Gravity.CENTER
        background = Nova.box(c, Nova.PICKED, Nova.INSIDE.toFloat())
        setPadding(Nova.dpi(c, 16), Nova.dpi(c, 10), Nova.dpi(c, 16), Nova.dpi(c, 10))
        visibility = View.GONE
    }
    /** The live view set into its card: an even margin, its corners to match. */
    private val frame = FrameLayout(c).apply {
        val pad = Nova.dpi(c, FRAME_PAD_DP)
        setPadding(pad, pad, pad, pad)
        addView(RoundedFrame(c, Nova.dp(c, (Nova.CURVE - FRAME_PAD_DP).toFloat())).apply {
            addView(live, FrameLayout.LayoutParams(Kit.MATCH, Kit.MATCH))
            addView(postview, FrameLayout.LayoutParams(Kit.MATCH, Kit.MATCH))
            addView(marker, FrameLayout.LayoutParams(Nova.dpi(c, MARKER_DP), Nova.dpi(c, MARKER_DP)))
            addView(saving, FrameLayout.LayoutParams(Kit.WRAP, Kit.WRAP, Gravity.CENTER))
        }, FrameLayout.LayoutParams(Kit.MATCH, Kit.MATCH))
    }

    // The readout (Hasselblad rear screen).
    private val topLine = Kit.text(c, "", Nova.NOTE, Nova.TEXT_SOFT).apply { maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END }
    private val battery = Kit.text(c, "", Nova.NOTE, Nova.TEXT_SOFT).apply { gravity = Gravity.END }
    private val batteryLed = Kit.led(c, Nova.GREEN)
    private val modeValue = Kit.figure(c, "—", Nova.NAME)
    private val shotsValue = Kit.figure(c, "", Nova.NAME).apply {
        gravity = Gravity.END or Gravity.CENTER_VERTICAL
        val size = Nova.dpi(c, 16)
        setCompoundDrawablesRelative(IconDrawable(LineIcon.Kind.SHOTS, Nova.MUTED, c).apply { setBounds(0, 0, size, size) }, null, null, null)
        compoundDrawablePadding = Nova.dpi(c, 8)
    }
    /** What the dial can turn, and the one it's on: what was picked, or the first the camera leaves to you. */
    private enum class Turns(val label: String) { APERTURE("Aperture"), SHUTTER("Shutter"), EXPOSURE("Exposure"), ISO("ISO") }
    private var picked: Turns? = null
    private var shownOn: Turns? = null
    /** An ISO turned to, sent once the dial rests. */
    private var isoAt: Int? = null
    private val sendIso = Runnable {
        isoAt?.let { i -> a.wifi.isoChoices.getOrNull(i)?.let(a.wifi::setIso) }
        isoAt = null
        showLater()
    }

    /** Once the camera has had time to answer, its own value again: it may have refused. */
    private fun showLater() {
        dial.postDelayed({ if (isoAt == null) render() }, 1500)
    }

    /** A value over the dial: what it is and where it stands; tap it to turn it. */
    private inner class Cell(val turns: Turns, private val corners: String) {
        private val label = Kit.text(c, turns.label, Nova.LABEL, Nova.MUTED).apply { gravity = Gravity.CENTER; maxLines = 1; Nova.autoSize(this, 8f, Nova.LABEL) }
        private val value = Kit.figure(c, "—", Nova.NAME).apply { gravity = Gravity.CENTER; maxLines = 1; Nova.autoSize(this, 10f, Nova.NAME) }
        private var on: Boolean? = null
        val view: View = Kit.column(c).apply {
            setPadding(Nova.dpi(c, 4), Nova.dpi(c, 10), Nova.dpi(c, 4), Nova.dpi(c, 10))
            addView(label, Kit.lp(h = Nova.dpi(c, 16)))
            addView(value, Kit.lp(h = Nova.dpi(c, 22), top = Nova.dpi(c, 2)))
            isClickable = true
            isFocusable = true
            setOnClickListener {
                if (picked != turns) Nova.feel(it, Nova.SWITCH)
                picked = turns
                render()
            }
        }

        fun show(text: String, auto: Boolean, chosen: Boolean) {
            value.text = text
            label.text = if (auto) "${turns.label} auto" else turns.label
            label.setTextColor(if (auto) Nova.KEY else if (chosen) Nova.TEXT_SOFT else Nova.MUTED)
            if (chosen == on) return
            on = chosen
            view.isSelected = chosen
            view.background = Nova.pressable(Kit.part(c, if (chosen) Nova.PICKED else Theme.CARD, corners), Kit.part(c, if (chosen) Nova.PICKED else Nova.PRESS, corners))
        }
    }

    private val cells = Turns.entries.mapIndexed { i, t -> Cell(t, if (i == 0) "oiii" else if (i == Turns.entries.lastIndex) "ioii" else "iiii") }
    private val dial: Dial = Dial(c) { steps ->
        when (shownOn) {
            Turns.APERTURE -> a.wifi.turnAperture(steps)
            Turns.SHUTTER -> a.wifi.turnShutter(steps)
            Turns.EXPOSURE -> a.wifi.turnExposure(steps)
            Turns.ISO -> turnIso(steps)
            null -> Unit
        }
    }
    private val less = Kit.iconButton(c, LineIcon.Kind.MINUS, "Less") { dial.nudge(-1) }
    private val more = Kit.iconButton(c, LineIcon.Kind.PLUS, "More") { dial.nudge(1) }

    private fun turnIso(steps: Int) {
        val choices = a.wifi.isoChoices
        val from = isoAt ?: choices.indexOf(a.wifi.currentValue(FujiWifi.ISO) ?: -1L)
        isoAt = (from + steps).coerceIn(0, choices.lastIndex)
        cells.first { it.turns == Turns.ISO }.show(isoName(choices[isoAt!!]), auto = false, chosen = true)
        dial.removeCallbacks(sendIso)
        dial.postDelayed(sendIso, ISO_REST_MS)
    }

    // The tiles, as XApp's remote offers these settings.
    private val filmTile = Layouts.Tile(c, LineIcon.Kind.FILM, "Film sim") { pickSetting(FujiWifi.FILM_SIMULATION, "Film simulation") }
    private val wbTile = Layouts.Tile(c, LineIcon.Kind.WB, "White bal.") { pickSetting(FujiWifi.WHITE_BALANCE, "White balance") }
    private val flashTile = Layouts.Tile(c, LineIcon.Kind.FLASH, "Flash") { pickSetting(FujiWifi.FLASH, "Flash") }
    private val timerTile = Layouts.Tile(c, LineIcon.Kind.TIMER, "Timer") { pickSetting(FujiWifi.SELF_TIMER, "Self-timer") }

    private val focusButton = Kit.button(c, "Focus", Kit.Style.SECONDARY, LineIcon.Kind.FOCUS) {
        if (a.wifi.focused.value) a.wifi.releaseFocus() else {
            placeMarker(null)
            a.wifi.focus()
        }
    }
    private var shownReadings: Map<String, String>? = null
    private var markerAt: Pair<Float, Float>? = null
    private val shutterButton by lazy { shutter() }

    /** The live view's card: how the camera stands and the way out over it, what's happening under it. */
    override val seam: View = Kit.column(c).apply {
        background = Nova.card(c)
        addView(Kit.row(c).apply {
            setPadding(Nova.dpi(c, 16), Nova.dpi(c, 8), Nova.dpi(c, 8), Nova.dpi(c, 4))
            addView(modeValue, Kit.lp(Kit.WRAP).apply { marginEnd = Nova.dpi(c, 12) })
            addView(topLine, Kit.lp(0, weight = 1f))
            addView(shotsValue, Kit.lp(Kit.WRAP).apply { marginStart = Nova.dpi(c, 8) })
            addView(batteryLed.apply { (layoutParams as LinearLayout.LayoutParams).marginStart = Nova.dpi(c, 12) })
            addView(battery, Kit.lp(Kit.WRAP).apply { marginEnd = Nova.dpi(c, 12) })
            addView(Kit.iconButton(c, LineIcon.Kind.CLOSE, "Close the remote") { a.closeCameraPage() })
        })
        // as wide as the page (less on a short phone) and as tall as the sensor's 3:2 makes it
        val rim = 2 * Nova.dpi(c, FRAME_PAD_DP)
        val high = (resources.displayMetrics.widthPixels - 2 * Nova.dpi(c, Nova.page(c)) - rim) * 2 / 3 - if (short) Nova.dpi(c, 44) else 0
        addView(frame, LinearLayout.LayoutParams(high * 3 / 2 + rim, high + rim).apply { gravity = Gravity.CENTER_HORIZONTAL })
        addView(progress, Kit.lp(top = Nova.dpi(c, 4)).apply { marginStart = Nova.dpi(c, 16); marginEnd = Nova.dpi(c, 16) })
        addView(status, Kit.lp(top = Nova.dpi(c, 4), bottom = Nova.dpi(c, 10)).apply { marginStart = Nova.dpi(c, 16); marginEnd = Nova.dpi(c, 16) })
    }

    override val page = Kit.page(c, Kit.column(c).apply {
        addView(seam)
        // One shape: the four values, the dial that turns the chosen one, and the settings picked from a list.
        addView(Kit.row(c).apply {
            cells.forEachIndexed { i, cell -> addView(cell.view, Kit.lp(0, weight = 1f).apply { if (i > 0) marginStart = Nova.dpi(c, 4) }) }
        }, Kit.lp(top = Nova.dpi(c, 12)))
        addView(Kit.row(c).apply {
            background = Kit.part(c, Theme.CARD, "iiii")
            val pad = Nova.dpi(c, 12)
            val over = if (short) Nova.dpi(c, 6) else pad
            setPadding(pad, over, pad, over)
            addView(less)
            addView(dial, Kit.lp(0, h = Nova.dpi(c, 32), weight = 1f).apply { marginStart = pad; marginEnd = pad })
            addView(more)
        }, Kit.lp(top = Nova.dpi(c, 4)))
        addView(Layouts.tileRow(c, listOf(filmTile, wbTile, flashTile, timerTile)), Kit.lp(top = Nova.dpi(c, 4)))
        addView(Kit.row(c).apply {
            addView(focusButton, Kit.lp(0, weight = 1f).apply { marginEnd = Nova.dpi(c, 8) })
            addView(shutterButton, Kit.lp(0, weight = 1f))
        }, Kit.lp(top = Nova.dpi(c, 12)))
    })

    init {
        live.setOnClickListener {
            imagePoint(live.tapX, live.tapY)?.let { p ->
                placeMarker(p)
                a.wifi.focus(p)
            }
        }
    }

    private fun pickSetting(property: Int, title: String) {
        if (a.wifi.phase.value != WifiPhase.Remote) return
        a.lifecycleScope.launch {
            val desc = a.wifi.describeSetting(property)
            val values = desc?.values.orEmpty()
            if (desc == null || values.isEmpty()) {
                a.showNotice("The camera doesn't offer $title right now. A custom setting (C1–C7) or a dial may decide it.")
                return@launch
            }
            val current = a.wifi.currentValue(property) ?: desc.current
            a.choose(title, values.map { settingLabel(property, it) }, values.indexOf(current)) { i ->
                a.wifi.setSetting(property, values[i], desc.width, title)
            }
        }
    }

    private fun shutter(): View = Kit.button(c, "Shutter", icon = LineIcon.Kind.SHOTS) { a.wifi.shoot() }.apply { contentDescription = "Take a picture" }

    /** Where a tap lands on the picture itself (0–1 across and down), or null outside it. */
    private fun imagePoint(x: Float, y: Float): Pair<Float, Float>? {
        val d = live.drawable ?: return null
        val vw = live.width.toFloat()
        val vh = live.height.toFloat()
        val iw = d.intrinsicWidth.toFloat()
        val ih = d.intrinsicHeight.toFloat()
        if (vw <= 0 || vh <= 0 || iw <= 0 || ih <= 0) return null
        val scale = minOf(vw / iw, vh / ih)
        val left = (vw - iw * scale) / 2
        val top = (vh - ih * scale) / 2
        val fx = (x - left) / (iw * scale)
        val fy = (y - top) / (ih * scale)
        return if (fx in 0f..1f && fy in 0f..1f) fx to fy else null
    }

    private fun placeMarker(at: Pair<Float, Float>?) {
        markerAt = at
        val size = Nova.dpi(c, MARKER_DP)
        val d = live.drawable
        var x = (live.width - size) / 2f
        var y = (live.height - size) / 2f
        if (at != null && d != null && d.intrinsicWidth > 0 && d.intrinsicHeight > 0) {
            val scale = minOf(live.width.toFloat() / d.intrinsicWidth, live.height.toFloat() / d.intrinsicHeight)
            val left = (live.width - d.intrinsicWidth * scale) / 2
            val top = (live.height - d.intrinsicHeight * scale) / 2
            x = left + at.first * d.intrinsicWidth * scale - size / 2f
            y = top + at.second * d.intrinsicHeight * scale - size / 2f
        }
        marker.translationX = x
        marker.translationY = y
        marker.alpha = 0.6f
        marker.visibility = View.VISIBLE
    }

    fun showFrame(frame: Bitmap?) {
        if (frame != null) live.setImageBitmap(frame)
    }

    /** The picture just taken, over the live view for a moment; null hides it. */
    fun showPostview(shot: Bitmap?) {
        if (shot != null) postview.setImageBitmap(shot) else postview.setImageDrawable(null)
        postview.isVisible = shot != null
    }



    fun render() {
        val w = a.wifi
        val phase = w.phase.value
        progress.visibility = if (phase is WifiPhase.Working) View.VISIBLE else View.GONE
        status.text = when (phase) {
            is WifiPhase.Working -> phase.message
            is WifiPhase.Failed -> "Couldn't connect: ${phase.message}"
            WifiPhase.Remote -> w.note.value ?: if (short) "" else "Tap the picture to focus there."
            else -> "Not connected."
        }
        status.isVisible = status.text.isNotEmpty()
        status.setTextColor(if (phase is WifiPhase.Failed) Nova.AMBER else Nova.MUTED)
        val ready = phase == WifiPhase.Remote
        Kit.setEnabled(focusButton, ready)
        listOf(filmTile to FujiWifi.FILM_SIMULATION, wbTile to FujiWifi.WHITE_BALANCE, flashTile to FujiWifi.FLASH, timerTile to FujiWifi.SELF_TIMER).forEach { (t, p) ->
            t.enable(ready && w.offers(p))
            t.set(w.currentValue(p)?.let { shortLabel(p, it) } ?: "—")
        }
        showValues(ready)
        // While a shot saves the camera is left alone (as XApp does): say so on the picture.
        val capturing = w.capturing.value
        saving.isVisible = capturing
        shutterButton.alpha = if (capturing) 0.4f else 1f
        val focused = w.focused.value
        focusButton.text = if (focused) "Let go" else "Focus"
        if (focused) marker.alpha = 1f else if (!ready) marker.isVisible = false
        val r = w.readings.value
        if (r != shownReadings) {
            shownReadings = r
            modeValue.text = r["Mode"] ?: "—"
            shotsValue.text = r["Shots"] ?: ""
            battery.text = r["Battery"].orEmpty()
            batteryLed.isVisible = r["Battery"] != null
            topLine.text = listOfNotNull(
                // the rest stands under the picture
                w.currentValue(FujiWifi.FOCUS_MODE)?.let { settingLabel(FujiWifi.FOCUS_MODE, it) },
            ).joinToString("   ")
        }
    }

    /** The four values, and the dial on the chosen one. */
    private fun showValues(ready: Boolean) {
        val w = a.wifi
        val r = w.readings.value
        // In P and A the camera picks the shutter speed; in P and S, the aperture: say so, plainly.
        val mode = w.currentValue(FujiWifi.SHOOTING_MODE)
        val auto = buildSet {
            if (mode == 2L || mode == 4L) add(Turns.APERTURE)
            if (mode == 2L || mode == 3L) add(Turns.SHUTTER)
        }
        val on = picked ?: Turns.entries.first { it !in auto }
        val iso = isoAt ?: w.isoChoices.indexOf(w.currentValue(FujiWifi.ISO) ?: -1L)
        for (cell in cells) {
            val text = when (cell.turns) {
                Turns.APERTURE -> r["Aperture"] ?: "f/—"
                Turns.SHUTTER -> r["Shutter"]
                Turns.EXPOSURE -> r["Exposure"] ?: "0"
                Turns.ISO -> (w.isoChoices.getOrNull(iso) ?: w.currentValue(FujiWifi.ISO))?.let(::isoName)
            }
            cell.show(text ?: "—", cell.turns in auto, cell.turns == on)
        }
        val (count, at) = when (on) {
            Turns.APERTURE -> Stops.APERTURES to Stops.aperture(r["Aperture"])
            Turns.SHUTTER -> Stops.SHUTTERS to Stops.shutter(r["Shutter"])
            Turns.EXPOSURE -> Stops.EXPOSURES to Stops.exposure(r["Exposure"])
            Turns.ISO -> w.isoChoices.size to iso.takeIf { it >= 0 }
        }
        dial.set(count, at ?: (count / 2), fresh = on != shownOn)
        shownOn = on
        dial.contentDescription = on.label
        less.contentDescription = "Less ${on.label.lowercase()}"
        more.contentDescription = "More ${on.label.lowercase()}"
        val turnable = ready && on !in auto && count > 1
        listOf(dial, less, more).forEach { Kit.setEnabled(it, turnable) }
    }

    private companion object {
        /** How long the ISO dial rests before its value is sent. */
        const val ISO_REST_MS = 350L
        const val MARKER_DP = 44
        const val FRAME_PAD_DP = 4
    }
}

/** ISO as XApp shows it: Auto with its ceiling, or the value (0x40000000 marks L/H). */
internal fun isoName(v: Long): String {
    val n = v and 0x00FFFFFF
    return when {
        v and 0x80000000L != 0L -> "Auto $n"
        v and 0x40000000L != 0L -> if (n <= 400) "L $n" else "H $n"
        else -> "$n"
    }
}

/** The live view: remembers where it was tapped, so a click can focus there. */
private class TapImageView(c: android.content.Context) : androidx.appcompat.widget.AppCompatImageView(c) {
    var tapX = 0f
        private set
    var tapY = 0f
        private set

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                tapX = event.x
                tapY = event.y
            }
            MotionEvent.ACTION_UP -> performClick()
        }
        return true
    }

    override fun performClick(): Boolean = super.performClick()
}

/** Film simulations by the codes the remote uses, named as XApp names them. */
private val FILM_NAMES = mapOf(
    1L to "Provia / Standard", 2L to "Velvia / Vivid", 3L to "Astia / Soft", 4L to "Monochrome", 5L to "Sepia",
    20L to "Reala Ace", 6L to "Pro Neg. Hi", 7L to "Pro Neg. Std", 8L to "Monochrome + Ye", 9L to "Monochrome + R",
    10L to "Monochrome + G", 11L to "Classic Chrome", 17L to "Classic Neg.", 16L to "Eterna / Cinema", 12L to "Acros",
    13L to "Acros + Ye", 14L to "Acros + R", 15L to "Acros + G", 18L to "Eterna Bleach Bypass", 19L to "Nostalgic Neg.",
)

/** White balance by the remote's codes (not the custom-setting ones), named as XApp names them. */
private val WB_NAMES = mapOf(
    2L to "Auto", 0x800DL to "Auto, white priority", 0x800EL to "Auto, ambience priority", 4L to "Daylight",
    0x8006L to "Shade", 0x8001L to "Fluorescent 1", 0x8002L to "Fluorescent 2", 0x8003L to "Fluorescent 3",
    6L to "Incandescent", 0x800AL to "Underwater", 0x800BL to "Color temperature", 0x800CL to "Custom 1",
)

/** A readable name for a camera setting's value (XApp's names); the number when it isn't known. */
internal fun settingLabel(property: Int, v: Long): String = when (property) {
    FujiWifi.FILM_SIMULATION -> FILM_NAMES[v]
    FujiWifi.WHITE_BALANCE -> WB_NAMES[v]
    FujiWifi.FOCUS_MODE -> when (v) {
        1L -> "Manual focus"
        0x8001L -> "Single AF"
        0x8002L -> "Continuous AF"
        else -> null
    }
    FujiWifi.FLASH -> when (v) {
        0x8009L -> "Off"
        0x800AL -> "On"
        else -> null
    }
    FujiWifi.SELF_TIMER -> when (v) {
        0L -> "Off"
        2L -> "2 seconds"
        4L -> "10 seconds"
        else -> null
    }
    FujiWifi.IMAGE_QUALITY -> when (v) {
        1L -> "RAW"
        2L -> "Fine"
        3L -> "Normal"
        4L -> "RAW + Fine"
        5L -> "RAW + Normal"
        else -> null
    }
    else -> null
} ?: "Value %X".format(v)

/** The short form a tile or the readout's top line shows. */
internal fun shortLabel(property: Int, v: Long): String = when (property) {
    FujiWifi.FILM_SIMULATION -> FILM_NAMES[v]?.substringBefore(" /")?.replace(" + ", "+")?.removeSuffix(".")
    FujiWifi.WHITE_BALANCE -> when (v) {
        2L -> "Auto"
        0x800DL -> "Auto W"
        0x800EL -> "Auto A"
        0x800BL -> "K"
        0x800CL -> "C1"
        else -> WB_NAMES[v]
    }
    FujiWifi.FOCUS_MODE -> when (v) {
        1L -> "MF"
        0x8001L -> "AF-S"
        0x8002L -> "AF-C"
        else -> null
    }
    FujiWifi.FLASH -> settingLabel(property, v)
    FujiWifi.SELF_TIMER -> when (v) {
        0L -> "Off"
        2L -> "2 s"
        4L -> "10 s"
        else -> null
    }
    else -> null
} ?: "%X".format(v)
