package com.fujiapp.remote.ui

import android.text.format.Formatter
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import com.fujiapp.remote.BackupState
import com.fujiapp.remote.ConnState
import com.fujiapp.remote.RestoreState
import com.fujiapp.remote.model.BackupMeta
import java.text.DateFormat
import java.util.Date

/** Back up the camera's settings (with the C1–C7 recipes), restore them, and manage backups. */
class BackupsScreen(private val a: MainActivity) : Screen {
    private val c = a
    private val backupButton = Kit.button(c, "Back up now", icon = LineIcon.Kind.ARCHIVE) { a.askBackupName() }
    private val count = Kit.figure(c, "0")
    private val progress = Kit.progress(c)
    private val status = Kit.note(c)
    private val list = Kit.column(c)
    private var shownDone: BackupMeta? = null
    private var restoreAllowed = false
    private var items: List<BackupMeta> = emptyList()

    override val seam: View = Kit.card(c).apply {
        addView(Kit.label(c, "Backups on this phone"))
        addView(count, Kit.lp(top = Nova.dpi(c, 8)))
        addView(status, Kit.lp(top = Nova.dpi(c, 8)))
        addView(progress, Kit.lp(top = Nova.dpi(c, 12)))
        addView(Kit.buttons(c, backupButton, Kit.button(c, "Import", Kit.Style.SECONDARY, LineIcon.Kind.DOWNLOAD) { a.pickBackupToImport() }), Kit.lp(top = Nova.dpi(c, 16)))
    }

    override val page = Kit.page(c, Kit.column(c).apply {
        addView(seam)
        addView(list)
        addView(
            Kit.note(
                c,
                "A backup is the camera's own settings file: every setting, including your C1–C7 custom " +
                    "settings with your film-simulation recipes. Restoring puts all of them back, onto the same model.",
            ),
            Kit.lp(top = Nova.dpi(c, 16)),
        )
    })

    fun refreshList() {
        items = a.session.store.list()
        count.text = items.size.toString()
        drawList()
    }

    fun render(conn: ConnState, backup: BackupState, restore: RestoreState) {
        val connected = conn as? ConnState.Connected
        val running = backup is BackupState.Running || restore is RestoreState.Running
        Kit.setEnabled(backupButton, connected?.capabilities?.backup == true && !running && !a.session.isTransferring)

        progress.visibility = if (running) View.VISIBLE else View.GONE
        if (restore is RestoreState.Running && restore.total > 0) {
            progress.isIndeterminate = false
            progress.setProgressCompat(restore.sent * 100 / restore.total, true)
        } else if (backup is BackupState.Running) {
            progress.isIndeterminate = true
        }

        val text = when {
            restore is RestoreState.Running ->
                "Restoring \"${restore.name}\"… ${if (restore.total > 0) restore.sent * 100 / restore.total else 0}%"
            restore is RestoreState.Done -> "Restored \"${restore.name}\". The camera may restart to apply the settings."
            restore is RestoreState.Failed -> "Restore failed: ${restore.message}"
            backup is BackupState.Running -> "Receiving backup… ${Formatter.formatShortFileSize(c, backup.bytes.toLong())}"
            backup is BackupState.Done -> "Saved \"${backup.meta.name}\" (${Formatter.formatShortFileSize(c, backup.meta.size.toLong())})"
            backup is BackupState.Failed -> "Backup failed: ${backup.message}"
            connected == null -> if (items.isEmpty()) "Connect to the camera to back up its settings, or import a backup file." else "Connect to the camera to back up or restore."
            !connected.capabilities.backup -> "This camera doesn't offer a settings backup over Bluetooth."
            else -> null
        }
        status.text = text
        status.visibility = if (text == null) View.GONE else View.VISIBLE
        status.setTextColor(if (backup is BackupState.Failed || restore is RestoreState.Failed) Nova.AMBER else Nova.MUTED)

        val allowed = connected != null && !running && !a.session.isTransferring
        if (allowed != restoreAllowed) {
            restoreAllowed = allowed
            drawList()
        }
        if (backup is BackupState.Done && shownDone != backup.meta) {
            shownDone = backup.meta
            refreshList()
        }
    }

    private fun drawList() {
        list.removeAllViews()
        val times = DateFormat.getTimeInstance(DateFormat.SHORT)
        val months = java.text.SimpleDateFormat("MMM", java.util.Locale.getDefault())
        val dayOfMonth = java.text.SimpleDateFormat("dd", java.util.Locale.getDefault())
        // Each backup: its date, what it's called and holds, the recipes inside, then what to do with it.
        for (meta in items) {
            val saved = Date(meta.savedAt)
            list.addView(Kit.card(c).apply {
                contentDescription = DateFormat.getDateInstance(DateFormat.MEDIUM).format(saved)
                addView(Kit.row(c).apply {
                    addView(Kit.column(c).apply {
                        gravity = Gravity.CENTER_HORIZONTAL
                        addView(Kit.figure(c, dayOfMonth.format(saved), Nova.SUB).apply { gravity = Gravity.CENTER })
                        addView(Kit.label(c, months.format(saved)).apply { gravity = Gravity.CENTER }, Kit.lp(top = Nova.dpi(c, 4)))
                    }, LinearLayout.LayoutParams(Nova.dpi(c, 36), Kit.WRAP).apply { marginEnd = Nova.dpi(c, 12) })
                    addView(Kit.column(c).apply {
                        addView(Kit.text(c, meta.name, Nova.NAME).apply { maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END })
                        addView(Kit.text(c, listOf(times.format(saved), meta.cameraModel.ifBlank { null }, meta.firmware.ifBlank { null }?.let { "firmware $it" })
                            .filterNotNull().joinToString(" · "), Nova.NOTE, Nova.MUTED).apply { maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END }, Kit.lp(top = Nova.dpi(c, 2)))
                    }, Kit.lp(0, weight = 1f))
                })
                val recipes = a.session.store.settings(meta)?.customSlots.orEmpty().filter { it.name.isNotBlank() }
                addView(FlowLayout(c, Nova.dpi(c, 4), Nova.dpi(c, 4)).apply {
                    if (recipes.isEmpty()) addView(Kit.text(c, "No custom recipes", Nova.NOTE, Nova.MUTED))
                    recipes.forEach { r ->
                        addView(Kit.text(c, "${r.label}  ${r.name}", Nova.LABEL, Nova.TEXT_SOFT, medium = true).apply {
                            gravity = Gravity.CENTER
                            minHeight = Nova.dpi(c, 24)
                            setPadding(Nova.dpi(c, 8), 0, Nova.dpi(c, 8), 0)
                            background = Nova.box(c, Nova.RAISED, Nova.INSIDE.toFloat())
                        })
                    }
                }, Kit.lp(top = Nova.dpi(c, 12)))
                val restore = Kit.button(c, "Restore", Kit.Style.SECONDARY, LineIcon.Kind.UPLOAD) { a.confirmRestore(meta) }
                Kit.setEnabled(restore, restoreAllowed)
                addView(Kit.row(c).apply {
                    addView(restore, Kit.lp(0, weight = 1f))
                    addView(Kit.iconButton(c, LineIcon.Kind.SHARE, "Share") { a.shareBackup(meta) }.gap())
                    addView(Kit.iconButton(c, LineIcon.Kind.TRASH, "Delete") { a.confirmDelete(meta) }.gap())
                }, Kit.lp(top = Nova.dpi(c, 12)))
            }, Kit.lp(top = Nova.dpi(c, 12)))
        }
    }

    private fun View.gap() = apply { (layoutParams as LinearLayout.LayoutParams).marginStart = Nova.dpi(c, 8) }
}
