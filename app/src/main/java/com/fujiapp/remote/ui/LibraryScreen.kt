package com.fujiapp.remote.ui

import android.view.View
import android.widget.FrameLayout
import com.fujiapp.remote.recipe.LibraryRecipe
import com.fujiapp.remote.recipe.RecipeLibrary

/** Recipes after film stocks and films, plus the ones made in the Lab. */
class LibraryScreen(private val a: MainActivity) : Screen {
    private val c = a
    private val groups = listOf(null, LibraryRecipe.Group.FILM, LibraryRecipe.Group.CINEMA, LibraryRecipe.Group.MINE)
    private var group: LibraryRecipe.Group? = null
    // Which recipes show, as a segmented control like Camera / Library / Lab: the chosen one is lit.
    private lateinit var filter: Kit.Segmented

    init {
        filter = Kit.Segmented(c, listOf("All", "Film stocks", "Cinema", "My recipes")) { i ->
            group = groups[i]
            filter.select(i)
            refresh()
        }
    }
    private val list = Kit.column(c)
    private val expanded = HashSet<String>()

    /** Where the switch between the three sections stands. */
    val above = FrameLayout(c)
    override val seam: View get() = filter.view

    override val page = Kit.page(c, Kit.column(c).apply {
        addView(above)
        addView(filter.view, Kit.lp(top = Nova.dpi(c, 12)))
        addView(list)
        addView(
            Kit.note(
                c,
                "Recipes written for this app from the way each film stock and each film handles color: skin, skies, greens, contrast " +
                    "and grain. Try one in the Lab, or load it into one of the camera's slots.",
            ),
            Kit.lp(top = Nova.dpi(c, 16)),
        )
    })

    init {
        filter.select(0)
        refresh()
    }

    fun refresh() {
        val items = (RecipeLibrary.all + a.myRecipes.list()).filter { group == null || it.group == group }
        list.removeAllViews()
        if (items.isEmpty()) {
            list.addView(Kit.note(c, "Nothing here yet. Recipes you save in the Lab show up here."), Kit.lp(top = Nova.dpi(c, 16)))
            return
        }
        var lastGroup: LibraryRecipe.Group? = null
        for ((i, item) in items.withIndex()) {
            val named = group == null && item.group != lastGroup
            if (named) {
                list.addView(Kit.sectionTitle(c, item.group.label))
                lastGroup = item.group
            }
            list.addView(card(item), Kit.lp(top = if (named) 0 else Nova.dpi(c, if (i == 0) 16 else 12)))
        }
    }

    /** A recipe: its palette, its name and film simulation, what the look is, then what to do with it. */
    private fun card(item: LibraryRecipe): View = Kit.card(c).apply {
        val open = item.id in expanded
        if (item.palette.isNotEmpty()) addView(Kit.palette(c, item.palette), Kit.lp(bottom = Nova.dpi(c, 12)))
        addView(Kit.text(c, item.title, Nova.NAME))
        addView(Kit.text(c, listOf(item.recipe.filmSim.label, item.recipe.dynamicRange.label).joinToString(" · "), Nova.NOTE, Nova.KEY), Kit.lp(top = Nova.dpi(c, 2)))
        if (item.look.isNotBlank()) addView(Kit.note(c, item.look, Nova.TEXT_SOFT), Kit.lp(top = Nova.dpi(c, 8)))
        if (open) {
            addView(Kit.hairline(c), Kit.lp(top = Nova.dpi(c, 12)))
            // the film simulation and the range are said above
            addView(Layouts.fieldGrid(c, item.recipe.rows().filter { it.first != "Film simulation" && it.first != "Dynamic range" }))
            addView(Kit.hairline(c))
            addView(Kit.label(c, "After"), Kit.lp(top = Nova.dpi(c, 12)))
            addView(Kit.note(c, item.source, Nova.TEXT_SOFT), Kit.lp(top = Nova.dpi(c, 4)))
            if (item.how.isNotBlank()) {
                addView(Kit.label(c, "How it gets there"), Kit.lp(top = Nova.dpi(c, 12)))
                addView(Kit.note(c, item.how, Nova.TEXT_SOFT), Kit.lp(top = Nova.dpi(c, 4)))
            }
            if (item.tips.isNotBlank()) {
                addView(Kit.label(c, "Shooting it"), Kit.lp(top = Nova.dpi(c, 12)))
                addView(Kit.note(c, item.tips, Nova.TEXT_SOFT), Kit.lp(top = Nova.dpi(c, 4)))
            }
        }
        addView(Kit.buttons(
            c,
            Kit.button(c, "Load", icon = LineIcon.Kind.UPLOAD) { a.recipeFlow.load(item.recipe) },
            Kit.button(c, "Lab", Kit.Style.SECONDARY, LineIcon.Kind.LAB) { a.recipeFlow.openInLab(item.recipe) },
            Kit.button(c, if (open) "Less" else "Details", Kit.Style.SECONDARY) {
                if (!expanded.remove(item.id)) expanded.add(item.id)
                refresh()
            },
        ), Kit.lp(top = Nova.dpi(c, 12)))
        if (item.group == LibraryRecipe.Group.MINE) {
            addView(Kit.button(c, "Delete", Kit.Style.QUIET, LineIcon.Kind.TRASH) { a.recipeFlow.deleteMine(item) }, Kit.lp(top = Nova.dpi(c, 4)))
        }
    }
}
