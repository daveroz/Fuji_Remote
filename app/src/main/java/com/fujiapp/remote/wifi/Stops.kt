package com.fujiapp.remote.wifi

import kotlin.math.ln
import kotlin.math.roundToInt

/** Where a value stands on its dial, in thirds of a stop from the dial's start, from the words the remote shows. */
object Stops {
    /** f/1 to f/32. */
    const val APERTURES = 31
    /** 30 s to 1/32000. */
    const val SHUTTERS = 61
    /** -5 to +5. */
    const val EXPOSURES = 31

    fun aperture(text: String?): Int? = text?.removePrefix("f/")?.toDoubleOrNull()?.takeIf { it > 0 }?.let { thirds(it * it).coerceIn(0, APERTURES - 1) }

    fun shutter(text: String?): Int? {
        val t = text ?: return null
        val perSecond = when {
            t.startsWith("1/") -> t.drop(2).toDoubleOrNull()
            t.endsWith("s") -> t.dropLast(1).toDoubleOrNull()?.takeIf { it > 0 }?.let { 1 / it }
            else -> null
        }?.takeIf { it > 0 } ?: return null
        return (thirds(perSecond) + 15).coerceIn(0, SHUTTERS - 1)
    }

    /** A camera that says nothing of it is at 0, the middle. */
    fun exposure(text: String?): Int = (((text?.toDoubleOrNull() ?: 0.0) * 3).roundToInt() + 15).coerceIn(0, EXPOSURES - 1)

    /** Thirds of a doubling. */
    private fun thirds(v: Double) = (3 * ln(v) / ln(2.0)).roundToInt()
}
