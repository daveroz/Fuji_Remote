package com.fujiapp.remote.ui

import android.widget.FrameLayout
import com.fujiapp.remote.ConnState
import com.fujiapp.remote.RecipesState
import com.fujiapp.remote.VitalsState
import com.fujiapp.remote.recipe.Recipe

/** Recipes: what's on the camera, the library, and the lab, one at a time. */
class RecipesScreen(private val a: MainActivity) {
    private val c = a
    val camera = CameraRecipes(a)
    val library = LibraryScreen(a)
    val lab = LabScreen(a)
    private val sections = listOf(camera, library, lab)
    private val slots = listOf(camera.above, library.above, lab.above)
    private val names = listOf("Camera", "Library", "Lab")
    private var current = 0
    private val switcher = Kit.Segmented(c, names, leading = true) { select(it) }

    /** The open section: it's the page, with the switch between the three at its top. */
    val shown: Screen get() = sections[current]

    init {
        select(0)
    }

    fun select(i: Int) {
        val changed = i != current
        if (changed) com.fujiapp.remote.util.AppLog.ui("recipes: ${names[i]}")
        current = i
        (switcher.view.parent as? FrameLayout)?.removeView(switcher.view)
        slots[i].addView(switcher.view, FrameLayout.LayoutParams(Kit.MATCH, Kit.WRAP))
        if (i == 1) library.refresh()
        if (changed) a.render()
        switcher.select(i)
    }

    fun openInLab(recipe: Recipe) {
        lab.load(recipe)
        select(2)
    }

    fun render(state: ConnState, recipes: RecipesState, vitals: VitalsState) {
        if (current == 0) camera.render(state, recipes, vitals)
    }
}
