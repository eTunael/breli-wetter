/*
 * This file is part of Breli Wetter (fork of Breezy Weather).
 * Glass effect formulas inspired by Morphe Patches (GPLv3).
 */

package org.breezyweather.ui.theme.glass

/**
 * Configuration for a Liquid Glass surface.
 * Navigation bar and weather cards each hold their own independent instance.
 */
data class GlassStyleConfig(
    val blurPercent: Int,
    val readabilityPercent: Int,
    val refractionPercent: Int,
    val opacityPercent: Int,
    val shinePercent: Int,
    val grainPercent: Int,
    val roundedEnds: Boolean,
    val cornerRadiusDp: Float,
) {
    companion object {
        /**
         * Exact preset from the Morphe Reddit "Leistendesign" reference screenshots:
         * Mattglas, Weichzeichner 10%, Lesbarkeit 10%, Refraktion 100%,
         * Deckkraft 20%, Glanz 100%, Körnung 0%, Runde Enden An.
         */
        val DEFAULT_NAVIGATION = GlassStyleConfig(
            blurPercent = 10,
            readabilityPercent = 10,
            refractionPercent = 100,
            opacityPercent = 20,
            shinePercent = 100,
            grainPercent = 0,
            roundedEnds = true,
            cornerRadiusDp = 32f,
        )

        /**
         * More subtle glass preset for weather cards with higher readability.
         */
        val DEFAULT_CARD = GlassStyleConfig(
            blurPercent = 18,
            readabilityPercent = 28,
            refractionPercent = 35,
            opacityPercent = 22,
            shinePercent = 65,
            grainPercent = 0,
            roundedEnds = false,
            cornerRadiusDp = 24f,
        )
    }
}
