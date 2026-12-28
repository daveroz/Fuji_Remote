package com.fujiapp.remote.ui

import android.annotation.SuppressLint
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import com.fujiapp.remote.ConnState
import com.fujiapp.remote.VitalsState
import com.fujiapp.remote.ble.FoundCamera
import com.fujiapp.remote.ble.FujiAdvert
import com.fujiapp.remote.ble.FujiGatt
import com.fujiapp.remote.ble.FujiProtocol
import com.fujiapp.remote.ble.PowerState
import java.util.Locale

/** Find and pair a camera, or reconnect to a paired one. */
@SuppressLint("MissingPermission")
class ConnectScreen(private val a: MainActivity) : Screen {
    private val c = a
    private val head = CameraHead(c)
    private val status = Kit.note(c, null, Nova.TEXT_SOFT)
    private val progress = Kit.progress(c)
    private val find = Kit.button(c, "Find camera", icon = LineIcon.Kind.BLUETOOTH) { a.onFindPressed() }
    private val pairedTitle = Kit.sectionTitle(c, "Paired cameras")
    private val paired = Kit.panel(c)
    private val foundTitle = Kit.sectionTitle(c, "Nearby")
    private val found = Kit.panel(c)
    private val nothing = Kit.note(c, "No camera found. Is it in PAIRING REGISTRATION, or just switched on?")

    override val seam: View = Kit.card(c).apply {
        clipChildren = false
        addView(head.view)
        addView(status, Kit.lp(top = Nova.dpi(c, 8)))
        addView(progress, Kit.lp(top = Nova.dpi(c, 12)))
        addView(find, Kit.lp(top = Nova.dpi(c, 16)))
    }

    override val page = Kit.page(c, Kit.column(c).apply {
        addView(seam)
        addView(foundTitle)
        addView(found)
        addView(nothing, Kit.lp(top = Nova.dpi(c, 12)))
        addView(pairedTitle)
        addView(paired)
        addView(Kit.sectionTitle(c, "First time"))
        addView(Kit.card(c).apply {
            addView(
                Kit.note(
                    c,
                    "On the camera, open PAIRING REGISTRATION in the Bluetooth settings, tap Find camera and pick it, then " +
                        "confirm the six-digit code on the camera (MENU/OK) and on the phone.\n\nAfter that, tap your camera under " +
                        "Paired cameras and switch the camera on.",
                    Nova.TEXT_SOFT,
                )
            )
        })
    })

    fun render(state: ConnState) {
        val busy = state is ConnState.Connecting || (state is ConnState.Scanning && state.active)
        progress.visibility = if (busy) View.VISIBLE else View.GONE
        val known = if (a.hasConnectPermission()) a.session.pairedCameras() else emptyList()
        // one X100VI and nothing else paired: the page is that camera's, connected or not
        val mine = runCatching { known.singleOrNull()?.name }.getOrNull()
        head.set(state, if (CameraHead.pictured(mine)) CameraHead.X100VI else "No camera")
        status.text = when (state) {
            is ConnState.Idle -> null // said above
            is ConnState.Scanning -> if (state.active) "Searching for Fujifilm cameras…" else "Search finished. Tap a camera or search again."
            is ConnState.Connecting -> state.message
            is ConnState.Connected -> null
            is ConnState.Error -> state.message
        }
        status.visibility = if (status.text.isNullOrEmpty()) View.GONE else View.VISIBLE
        status.setTextColor(if (state is ConnState.Error) Nova.AMBER else Nova.TEXT_SOFT)
        find.text = when {
            state is ConnState.Scanning && state.active -> "Stop searching"
            state is ConnState.Scanning -> "Search again"
            state is ConnState.Connecting -> "Cancel"
            else -> "Find camera"
        }

        val showLists = state !is ConnState.Connecting && state !is ConnState.Connected
        val pairedDevices = if (showLists) known else emptyList()
        pairedTitle.visibility = if (pairedDevices.isEmpty()) View.GONE else View.VISIBLE
        paired.removeAllViews()
        paired.visibility = pairedTitle.visibility
        pairedDevices.forEach { d ->
            paired.row(runCatching { d.name }.getOrNull() ?: "Fujifilm camera", "Tap, then switch the camera on") {
                a.connectTo(d, waitForCamera = true)
            }
        }

        val cams = (state as? ConnState.Scanning)?.cameras.orEmpty().sortedByDescending { it.rssi }
        foundTitle.visibility = if (cams.isEmpty()) View.GONE else View.VISIBLE
        found.visibility = foundTitle.visibility
        found.removeAllViews()
        cams.forEach { cam -> found.row(title(cam), subtitle(cam)) { a.onCameraPicked(cam) } }
        nothing.visibility = if (state is ConnState.Scanning && !state.active && cams.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun title(cam: FoundCamera) = listOf(cam.name, cam.advert.tag).filter { it.isNotBlank() }.distinct().joinToString(" · ")

    private fun subtitle(cam: FoundCamera) = when {
        cam.advert.kind == FujiAdvert.Kind.LEGACY -> "Older Bluetooth firmware · update the camera"
        cam.bonded -> "Paired with this phone · tap to connect"
        cam.advert.pairingMode -> "Ready to pair · tap to pair"
        else -> "Not in pairing mode"
    }

    /** A camera in a card's rows: its name, what to do, and that it opens. */
    private fun LinearLayout.row(title: String, subtitle: String, onClick: () -> Unit) {
        if (childCount > 0) addView(Kit.hairline(c))
        addView(Kit.row(c).apply {
            setPadding(0, Nova.dpi(c, 12), 0, Nova.dpi(c, 12))
            addView(Kit.rowIcon(c, LineIcon.Kind.SHOTS))
            addView(Kit.column(c).apply {
                addView(Kit.text(c, title, Nova.NAME))
                addView(Kit.text(c, subtitle, Nova.NOTE, Nova.MUTED), Kit.lp(top = Nova.dpi(c, 2)))
            }, Kit.lp(0, weight = 1f))
            addView(Kit.chevron(c))
            isClickable = true
            setOnClickListener {
                Nova.feel(it)
                onClick()
            }
        })
    }
}

/** What the Camera tab opens with: how the camera is reached, over its name. */
class CameraHead(private val c: MainActivity) {
    private val dot = Kit.led(c, Nova.BORDER_STRONG)
    private val link = Kit.label(c, "Offline")
    private val end = Kit.text(c, "", Nova.NOTE, Nova.TEXT_SOFT)
    private val name = Kit.figure(c, "").apply { maxLines = 1; Nova.autoSize(this, 20f, Nova.TOTAL) }
    private val body = android.widget.ImageView(c).apply {
        setImageResource(com.fujiapp.remote.R.drawable.x100vi)
        scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
        visibility = View.GONE
    }

    val view: View = Kit.row(c).apply {
        clipChildren = false // the picture's foot stands under the row; the card it's in lets it too
        addView(Kit.column(c).apply {
            addView(Kit.row(c).apply {
                addView(dot)
                addView(link, Kit.lp(0, weight = 1f))
                addView(end, Kit.lp(Kit.WRAP))
            })
            addView(name, Kit.lp(h = Nova.dpi(c, 36), top = Nova.dpi(c, 8)))
        }, Kit.lp(0, weight = 1f))
        // a little higher than the two lines beside it: it may use some of the card's own room, and the card stays as low
        val small = c.resources.configuration.screenWidthDp < 360
        addView(body, LinearLayout.LayoutParams(Nova.dpi(c, if (small) 116 else 144), Nova.dpi(c, if (small) 64 else 80)).apply {
            marginStart = Nova.dpi(c, 12)
            topMargin = -Nova.dpi(c, 8)
            bottomMargin = -Nova.dpi(c, if (small) 4 else 12)
        })
    }

    /** The dot: sage when connected, the accent while something's under way or needs a look. */
    fun set(state: ConnState, called: String, detail: String = "") {
        val (colour, words) = when (state) {
            is ConnState.Connected -> Nova.GREEN to "Connected"
            is ConnState.Connecting -> Nova.KEY to "Connecting"
            is ConnState.Scanning -> if (state.active) Nova.KEY to "Searching" else Nova.BORDER_STRONG to "Offline"
            is ConnState.Error -> Nova.AMBER to "Not connected"
            is ConnState.Idle -> Nova.BORDER_STRONG to "Offline"
        }
        dot.background = Nova.led(colour)
        link.text = words
        val pictured = pictured(called)
        body.visibility = if (pictured) View.VISIBLE else View.GONE
        end.text = if (pictured) "" else detail
        name.text = called
    }

    companion object {
        const val X100VI = "X100VI"

        /** Whether there's a picture of this camera, by its model or its name. */
        fun pictured(called: String?) = called?.contains(X100VI, ignoreCase = true) == true
    }
}

/** Everything the connected camera reports, live, plus the remote release. */
class StatusScreen(private val a: MainActivity) : Screen {
    private val c = a
    private val head = CameraHead(c)
    private val strip = FrameLayout(c)
    private val sections = Kit.column(c)
    private val releaseName = Kit.text(c, "", Nova.NAME)
    private val releaseHint = Kit.text(c, "", Nova.NOTE, Nova.MUTED)
    private val shutter = shutterKey()
    private val release: View = Kit.card(c).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        addView(Kit.column(c).apply {
            addView(releaseName)
            addView(releaseHint, Kit.lp(top = Nova.dpi(c, 2)))
        }, Kit.lp(0, weight = 1f).apply { marginEnd = Nova.dpi(c, 12) })
        addView(shutter, LinearLayout.LayoutParams(Nova.dpi(c, 104), Nova.dpi(c, 44)))
    }

    /** The camera: its name, and what's looked at most. */
    override val seam: View = Kit.card(c).apply {
        clipChildren = false
        addView(head.view)
        addView(strip, Kit.lp(top = Nova.dpi(c, 16)))
    }

    override val page = Kit.page(c, Kit.column(c).apply {
        addView(seam)
        addView(Kit.row(c).apply {
            addView(tile("Photos", "Browse, download", LineIcon.Kind.PHOTOS) { a.openCameraPage(MainActivity.CameraPage.PHOTOS) }, Kit.lp(0, h = Kit.MATCH, weight = 1f).apply { marginEnd = Nova.dpi(c, 12) })
            addView(tile("Remote", "Live view, shutter", LineIcon.Kind.REMOTE) { a.openCameraPage(MainActivity.CameraPage.REMOTE) }, Kit.lp(0, h = Kit.MATCH, weight = 1f))
        }, Kit.lp(top = Nova.dpi(c, 12)))
        addView(release, Kit.lp(top = Nova.dpi(c, 12)))
        addView(sections)
        addView(Kit.buttons(
            c,
            Kit.button(c, "Refresh", Kit.Style.SECONDARY, LineIcon.Kind.REFRESH) { a.session.refreshAll() },
            Kit.button(c, "Disconnect", Kit.Style.SECONDARY, LineIcon.Kind.CLOSE) { a.session.disconnect() },
        ), Kit.lp(top = Nova.dpi(c, 24)))
    })

    private var shown: Pair<ConnState.Connected, VitalsState>? = null

    init {
        hold(false)
    }

    fun render(state: ConnState.Connected, vitals: VitalsState) {
        // Render runs on every change anywhere in the app (transfer progress too); only rebuild
        // when the camera has told us something new.
        if (shown == (state to vitals)) return
        shown = state to vitals
        val s = state.snapshot
        val shots = (vitals as? VitalsState.Loaded)?.vitals?.totalShots
        val power = when (FujiProtocol.powerState(s[FujiGatt.POWER_KEY_STATE])) {
            PowerState.ON -> "On"
            PowerState.OFF -> "Off"
            PowerState.ASLEEP_STANDBY, PowerState.OFF_STANDBY -> "Standby"
            null -> "—"
        }
        val wifi = FujiProtocol.apState(s[FujiGatt.AP_STATE])
        val called = state.info.model ?: state.info.displayName
        head.set(state, called, state.info.firmware?.let { "Firmware $it" }.orEmpty())
        strip.removeAllViews()
        strip.addView(
            Layouts.figures(
                c,
                listOf(
                    "Shots" to (shots?.let { String.format(Locale.getDefault(), "%,d", it) } ?: "—"),
                    "Power" to power,
                    "Wi-Fi" to (wifi?.substringBefore(',') ?: "—"),
                ),
            )
        )
        release.visibility = if (state.hasShutter) View.VISIBLE else View.GONE
        sections.removeAllViews()
        // Not what the card above already says, nor the camera's settings, which are in the Settings tab.
        val said = mapOf("Model" to state.info.model, "Firmware" to state.info.firmware.takeUnless { CameraHead.pictured(called) }, "Power" to power, "Wi-Fi" to wifi?.substringBefore(','))
        s.sections().map { it.copy(rows = it.rows.filter { r -> r.label !in SETTINGS && said[r.label] != r.value }) }
            .filter { it.rows.isNotEmpty() }
            .forEach { sections.addView(Kit.sectionPanel(c, it)) }
    }

    /** A card to go somewhere: its icon, the name, what it's for. */
    private fun tile(title: String, detail: String, icon: LineIcon.Kind, onClick: () -> Unit): View = Kit.card(c).apply {
        background = Nova.cardPressable(c)
        addView(LineIcon(c, icon, Nova.KEY), LinearLayout.LayoutParams(Nova.dpi(c, 22), Nova.dpi(c, 22)))
        addView(Kit.text(c, title, Nova.NAME), Kit.lp(top = Nova.dpi(c, 12)))
        addView(Kit.text(c, detail, Nova.NOTE, Nova.MUTED), Kit.lp(top = Nova.dpi(c, 2)))
        isClickable = true
        contentDescription = title
        setOnClickListener {
            Nova.feel(it)
            onClick()
        }
    }

    /** The shutter: half press on touch, full press on release; a finger that slides off it lets go without a picture. */
    @SuppressLint("ClickableViewAccessibility")
    private fun shutterKey(): android.widget.TextView = Kit.key(c, "Shoot", LineIcon.Kind.FOCUS).apply {
        contentDescription = "Shutter"
        setOnTouchListener { v, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    hold(true)
                    v.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
                    a.session.shutterPress()
                }
                MotionEvent.ACTION_UP -> {
                    hold(false)
                    val inside = e.x in 0f..v.width.toFloat() && e.y in 0f..v.height.toFloat()
                    a.session.shutterRelease(shoot = inside)
                    if (inside) v.performClick()
                }
                MotionEvent.ACTION_CANCEL -> {
                    hold(false)
                    a.session.shutterRelease(shoot = false)
                }
            }
            true
        }
    }

    private fun hold(on: Boolean) {
        shutter.isPressed = on
        // the page mustn't take the finger for a scroll: that would let go of the focus
        shutter.parent?.requestDisallowInterceptTouchEvent(on)
        shutter.text = if (on) "Let go" else "Shoot"
        releaseName.text = if (on) "Focusing" else "Remote release"
        releaseHint.text = if (on) "Let go to shoot." else "Hold to focus, let go to shoot."
    }

    private companion object {
        /** The camera's own settings, which the Settings tab shows and changes. */
        val SETTINGS = setOf("Connect while off", "Location sync", "Location interval")
    }
}
