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
 * The camera's shutter count and every usage counter it keeps: the shutter's actuations on a scale up to its rated life.
 */
class EquipmentScreen(private val a: MainActivity) : Screen {
    private val c = a
    private val scale = Scale(c)
    private val actuations = Kit.figure(c, "—").apply {
        maxLines = 1
        Nova.autoSize(this, 20f, Nova.TOTAL)
    }
    private val lifeText = Kit.text(c, "", Nova.NOTE, Nova.MUTED)
    private val figures = FrameLayout(c)
    private val status = Kit.note(c)
    private val progress = Kit.progress(c)
    private val read = Kit.button(c, "Read from camera", Kit.Style.SECONDARY, LineIcon.Kind.REFRESH) { a.session.fetchVitals() }
    private val sections = Kit.column(c)

    override val seam: View = Kit.card(c).apply {
        addView(Kit.label(c, "Actuations"))
        addView(Kit.row(c).apply {
            gravity = Gravity.BOTTOM
            addView(actuations, Kit.lp(0, h = Nova.dpi(c, 36), weight = 1f))
            addView(lifeText, Kit.lp(Kit.WRAP, bottom = Nova.dpi(c, 4)))
        }, Kit.lp(top = Nova.dpi(c, 8)))
        addView(scale, Kit.lp(top = Nova.dpi(c, 16)))
        addView(figures, Kit.lp(top = Nova.dpi(c, 16)))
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

    /** Shutter actuations against the rated life: the count, the share used, and both on the scale. */
    private fun showLife(v: CameraVitals?, readAt: String?) {
        val used = v?.mechanicalShutter
        val limit = v?.shutterLimit?.takeIf { it > 0 }
        actuations.text = used?.let { String.format(Locale.getDefault(), "%,d", it) } ?: "—"
        figures.removeAllViews()
        if (v != null) figures.addView(
            Layouts.figures(c, listOfNotNull("Shots taken" to (v.totalShots?.let { String.format(Locale.getDefault(), "%,d", it) } ?: "—"), readAt?.let { "Read at" to it })),
        )
        figures.visibility = if (v != null) View.VISIBLE else View.GONE
        scale.visibility = if (used != null && limit != null) View.VISIBLE else View.GONE
        if (used != null && limit != null) scale.set(used, limit)
        lifeText.text = when {
            limit != null -> "${v.shutterLifeUsedPercent ?: 0}% of its rated life"
            used != null -> "Rated life unknown"
            else -> ""
        }
    }

    private companion object {
        /** What the first card says, so the sections don't again. */
        val SAID = setOf("Total shots", "Shutter actuations", "Rated shutter life")
    }
}
