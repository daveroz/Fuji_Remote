package com.fujiapp.remote.ui

import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import com.fujiapp.remote.ConnState
import com.fujiapp.remote.RecipesState
import com.fujiapp.remote.VitalsState
import com.fujiapp.remote.model.BackupMeta
import com.fujiapp.remote.model.SettingsFile
import java.text.DateFormat
import java.util.Date

/**
 * The C1–C7 custom settings on the camera: names from its settings file over Bluetooth (offline,
 * the newest backup stands in), and every setting of every slot over USB.
 */
class CameraRecipes(private val a: MainActivity) : Screen {
    private val c = a
    private val source = Kit.note(c)
    private val progress = Kit.progress(c)
    private val read = Kit.button(c, "Read", Kit.Style.SECONDARY, LineIcon.Kind.BLUETOOTH) { a.session.readRecipes() }
    private val save = Kit.button(c, "Back up", Kit.Style.SECONDARY, LineIcon.Kind.ARCHIVE) { a.askBackupName(fromRecipes = true) }
    private val slots = Kit.column(c)
    private var shownKey: Any? = null
    private val usbSlots = Kit.column(c)
    private val usbStatus = Kit.note(c)
    private val usbRead = Kit.button(c, "Read over USB", Kit.Style.SECONDARY, LineIcon.Kind.DOWNLOAD) { a.recipeFlow.readSlotsOverUsb() }
    private var usbShown: Any? = null

    /** Where the switch between the three sections stands. */
    val above = FrameLayout(c)

    /** The slots' names, where they were read, and reading them. */
    override val seam: View = Kit.card(c).apply {
        addView(slots)
        addView(source)
        addView(progress, Kit.lp(top = Nova.dpi(c, 12)))
        addView(Kit.buttons(c, read, save), Kit.lp(top = Nova.dpi(c, 12)))
    }

    override val page = Kit.page(c, Kit.column(c).apply {
        addView(above)
        addView(seam, Kit.lp(top = Nova.dpi(c, 12)))
        addView(Kit.sectionTitle(c, "Every setting, over USB"))
        addView(Kit.card(c).apply {
            addView(
                Kit.note(
                    c,
                    "Bluetooth only carries the slot names. With a USB-C cable the app reads each slot's film simulation, " +
                        "white balance, tones and the rest, and can load recipes into a slot. On the camera, set the USB " +
                        "connection mode to USB RAW CONV./BACKUP RESTORE, then connect it to this phone.",
                )
            )
            addView(usbStatus, Kit.lp(top = Nova.dpi(c, 12)))
            addView(usbRead, Kit.lp(top = Nova.dpi(c, 16)))
        })
        addView(usbSlots)
    })

    fun render(state: ConnState, recipes: RecipesState, vitals: VitalsState) {
        val connected = state as? ConnState.Connected
        val canRead = connected?.capabilities?.backup == true
        val busy = a.session.isTransferring

        // Read once per connection when the screen is open, after the shutter count had its turn.
        if (canRead && recipes is RecipesState.Idle && !busy && (vitals !is VitalsState.Idle || !connected!!.capabilities.vitals)) {
            a.session.readRecipes(user = false)
        }

        progress.visibility = if (recipes is RecipesState.Loading) View.VISIBLE else View.GONE
        Kit.setEnabled(read, canRead && recipes !is RecipesState.Loading && !busy)
        save.visibility = if (recipes is RecipesState.Loaded) View.VISIBLE else View.GONE

        val loaded = recipes as? RecipesState.Loaded
        val backup = if (loaded == null) latestBackup(connected?.info?.model) else null
        val file = loaded?.file ?: backup?.second
        val time = DateFormat.getTimeInstance(DateFormat.SHORT)
        val dateTime = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
        source.text = when {
            recipes is RecipesState.Loading -> "Reading the camera's settings file…"
            loaded != null -> "Read from the camera at ${time.format(Date(loaded.readAt))}."
            recipes is RecipesState.Failed && backup != null ->
                "Couldn't read the camera (${recipes.message}). From your backup \"${backup.first.name}\", ${dateTime.format(Date(backup.first.savedAt))}."
            recipes is RecipesState.Failed -> "Couldn't read the camera: ${recipes.message}"
            backup != null -> "From your backup \"${backup.first.name}\", ${dateTime.format(Date(backup.first.savedAt))}."
            connected == null -> "Connect to the camera to read its recipes."
            !canRead -> "This camera doesn't share its settings file over Bluetooth."
            else -> null
        }
        source.visibility = if (source.text.isNullOrEmpty()) View.GONE else View.VISIBLE
        source.setTextColor(if (recipes is RecipesState.Failed) Nova.AMBER else Nova.MUTED)

        val key = loaded ?: backup?.first
        if (key != shownKey) {
            shownKey = key
            drawSlots(file)
        }
        renderUsb()
    }

    private fun renderUsb() {
        val t = a.transfer
        Kit.setEnabled(usbRead, !t.busy)
        val job = t.state.value
        usbStatus.text = when (job) {
            is com.fujiapp.remote.usb.UsbJob.Working -> job.message
            is com.fujiapp.remote.usb.UsbJob.SlotsRead -> "Read over USB at ${DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(job.readAt))}."
            else -> if (t.lastSlots.isEmpty()) null else "Last read over USB."
        }
        usbStatus.visibility = if (usbStatus.text.isNullOrEmpty()) View.GONE else View.VISIBLE
        val slotsNow = t.lastSlots
        if (slotsNow !== usbShown) {
            usbShown = slotsNow
            usbSlots.removeAllViews()
            for (slot in slotsNow) usbSlots.addView(usbSlot(slot), Kit.lp(top = Nova.dpi(c, 12)))
        }
    }

    private fun usbSlot(slot: com.fujiapp.remote.recipe.BankCodec.Slot): View = Kit.card(c).apply {
        val recipe = slot.recipe
        addView(slotRow("C${slot.number}", slot.name))
        if (recipe == null) {
            addView(Kit.note(c, "This slot's settings couldn't be decoded."), Kit.lp(top = Nova.dpi(c, 8)))
            return@apply
        }
        addView(Kit.hairline(c), Kit.lp(top = Nova.dpi(c, 12)))
        addView(Layouts.fieldGrid(c, recipe.rows()))
        addView(Kit.button(c, "Open in Lab", Kit.Style.SECONDARY, LineIcon.Kind.LAB) { a.recipeFlow.openInLab(recipe) }, Kit.lp(top = Nova.dpi(c, 4)))
    }

    /** A slot: its number, small, and the name it has on the camera. */
    private fun slotRow(number: String, name: String): View = Kit.row(c).apply {
        addView(Kit.label(c, number, Nova.KEY), LinearLayout.LayoutParams(Nova.dpi(c, 40), Kit.WRAP))
        addView(Kit.text(c, name.ifBlank { "Not named" }, Nova.NAME, if (name.isBlank()) Nova.DIM else Nova.TEXT), Kit.lp(0, weight = 1f))
    }

    private var backupLookup: Pair<String?, Int>? = null
    private var backupFound: Pair<BackupMeta, SettingsFile>? = null

    /** The newest backup that holds recipes (from the connected model, when there is one). */
    private fun latestBackup(model: String?): Pair<BackupMeta, SettingsFile>? {
        val store = a.session.store
        val lookup = model to store.revision
        if (lookup != backupLookup) {
            backupLookup = lookup
            backupFound = store.list()
                .filter { model == null || it.cameraModel.isBlank() || it.cameraModel.equals(model, ignoreCase = true) }
                .firstNotNullOfOrNull { meta -> store.settings(meta)?.takeIf { it.customSlots.isNotEmpty() }?.let { meta to it } }
        }
        return backupFound
    }

    private fun drawSlots(file: SettingsFile?) {
        slots.removeAllViews()
        val list = file?.customSlots.orEmpty()
        slots.setPadding(0, 0, 0, if (file == null) 0 else Nova.dpi(c, 12))
        if (file != null && list.isEmpty()) {
            slots.addView(Kit.note(c, "The custom settings in this file couldn't be found (${file.model}, ${file.size} bytes)."))
            return
        }
        list.forEachIndexed { i, slot ->
            if (i > 0) slots.addView(Kit.hairline(c))
            slots.addView(slotRow(slot.label, slot.name).apply { setPadding(0, Nova.dpi(c, if (i == 0) 0 else 12), 0, Nova.dpi(c, 12)) })
        }
    }
}
