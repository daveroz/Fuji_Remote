package com.fujiapp.remote.ui

import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import com.fujiapp.remote.ConnState
import com.fujiapp.remote.VitalsState
import com.fujiapp.remote.model.CameraVitals
import java.text.DateFormat
import java.util.Date
import java.util.Locale

/**
 * The camera's shutter count and every usage counter it keeps: the shutter's actuations as a ring of ticks lit up to the share
 * of its rated life.
 */
class EquipmentScreen(private val a: MainActivity) : Screen {
    private val c = a
    private val ring = LedRing(c)
    private val actuations = Kit.figure(c, "—").apply {
        gravity = Gravity.CENTER
        maxLines = 1
        Nova.autoSize(this, 20f, Nova.TOTAL)
    }
    private val lifeText = Kit.text(c, "", Nova.NOTE, Nova.MUTED).apply { gravity = Gravity.CENTER }
    private val figures = FrameLayout(c)
    private val status = Kit.note(c)
    private val progress = Kit.progress(c)
    private val read = Kit.button(c, "Read from camera", Kit.Style.SECONDARY, LineIcon.Kind.REFRESH) { a.session.fetchVitals() }
    private val sections = Kit.column(c)

    override val seam: View = Kit.card(c).apply {
        addView(FrameLayout(c).apply {
            addView(ring, FrameLayout.LayoutParams(Nova.dpi(c, RING_DP), Nova.dpi(c, RING_DP), Gravity.CENTER))
            addView(Kit.column(c).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                addView(Kit.label(c, "Actuations").apply { gravity = Gravity.CENTER })
                addView(actuations, LinearLayout.LayoutParams(Nova.dpi(c, RING_DP - 64), Nova.dpi(c, 36)).apply { topMargin = Nova.dpi(c, 4) })
                addView(lifeText, Kit.lp(top = Nova.dpi(c, 4)))
            }, FrameLayout.LayoutParams(Kit.WRAP, Kit.WRAP, Gravity.CENTER))
        }, Kit.lp(h = Nova.dpi(c, RING_DP - 24))) // the ring is open at its foot
        addView(figures)
        addView(status, Kit.lp(top = Nova.dpi(c, 12)))
        addView(progress, Kit.lp(top = Nova.dpi(c, 12)))
        addView(read, Kit.lp(top = Nova.dpi(c, 16)))
    }

    override val page = Kit.page(c, Kit.column(c).apply {
        addView(seam)
        addView(sections)
    })

    fun render(state: ConnState, vitals: VitalsState) {
        val connected = state as? ConnState.Connected
        val loaded = (vitals as? VitalsState.Loaded)?.vitals
        progress.visibility = if (vitals is VitalsState.Loading) View.VISIBLE else View.GONE
        status.text = when {
            connected == null -> "Connect to the camera to read its counters."
            !connected.capabilities.vitals -> "This camera doesn't share its counters over Bluetooth."
            vitals is VitalsState.Loading -> "Reading the camera's counters…"
            vitals is VitalsState.Failed -> "Couldn't read the counters: ${vitals.message}"
            vitals is VitalsState.Loaded -> if (connected.snapshot.vitalDataChanged) "The camera has newer data: read it again." else ""
            else -> "Not read yet."
        }
        status.visibility = if (status.text.isNullOrEmpty()) View.GONE else View.VISIBLE
        status.setTextColor(if (vitals is VitalsState.Failed) Nova.AMBER else Nova.MUTED)
        val readAt = (vitals as? VitalsState.Loaded)?.let { DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(it.readAt)) }
        Kit.setEnabled(read, connected?.capabilities?.vitals == true && vitals !is VitalsState.Loading)

        if (shownVitals !== loaded || loaded == null) {
            shownVitals = loaded
            showLife(loaded, readAt)
            sections.removeAllViews()
            // not what the card above already says
            loaded?.sections()?.map { it.copy(rows = it.rows.filter { r -> r.label !in SAID }) }?.filter { it.rows.isNotEmpty() }
                ?.forEach { sections.addView(Kit.sectionPanel(c, it)) }
        }
    }

    /** The counters on screen, so they're only rebuilt when a new reading arrives. */
    private var shownVitals: CameraVitals? = null

    /** Shutter actuations against the rated life: the ring lit to the share used, the numbers inside. */
    private fun showLife(v: CameraVitals?, readAt: String?) {
        val used = v?.mechanicalShutter
        val limit = v?.shutterLimit?.takeIf { it > 0 }
        actuations.text = used?.let { String.format(Locale.getDefault(), "%,d", it) } ?: "—"
        figures.removeAllViews()
        if (v != null) figures.addView(
            Layouts.figures(c, listOfNotNull("Shots taken" to (v.totalShots?.let { String.format(Locale.getDefault(), "%,d", it) } ?: "—"), readAt?.let { "Read at" to it })),
        )
        ring.fraction = if (used != null && limit != null) used.toFloat() / limit else null
        lifeText.text = when {
            limit != null -> String.format(Locale.getDefault(), "%d%% of %,d", v.shutterLifeUsedPercent ?: 0, limit)
            used != null -> "Rated life unknown"
            else -> ""
        }
    }

    private companion object {
        const val RING_DP = 200
        /** What the first card says, so the sections don't again. */
        val SAID = setOf("Total shots", "Shutter actuations", "Rated shutter life")
    }
}
