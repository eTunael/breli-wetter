/*
 * This file is part of Breli Wetter (fork of Breezy Weather).
 */

package org.breezyweather.ui.settings.compose

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.breezyweather.R
import org.breezyweather.common.extensions.plus
import org.breezyweather.domain.settings.SettingsManager
import org.breezyweather.ui.common.widgets.Material3ExpressiveCardListItem
import org.breezyweather.ui.common.widgets.Material3Scaffold
import org.breezyweather.ui.common.widgets.generateCollapsedScrollBehavior
import org.breezyweather.ui.common.widgets.insets.FitStatusBarTopAppBar
import org.breezyweather.ui.settings.preference.bottomInsetItem
import org.breezyweather.ui.settings.preference.composables.PreferenceScreen
import org.breezyweather.ui.settings.preference.largeSeparatorItem
import org.breezyweather.ui.settings.preference.sectionFooterItem
import org.breezyweather.ui.settings.preference.sectionHeaderItem
import org.breezyweather.ui.settings.preference.smallSeparatorItem
import org.breezyweather.ui.theme.glass.GlassStyleConfig
import kotlin.math.roundToInt

@Composable
fun LiquidGlassSettingsScreen(
    context: Context,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollBehavior = generateCollapsedScrollBehavior()
    val settings = remember { SettingsManager.getInstance(context) }

    // Navigation Bar state
    var navBlur by remember { mutableIntStateOf(settings.navGlassBlur) }
    var navReadability by remember { mutableIntStateOf(settings.navGlassReadability) }
    var navRefraction by remember { mutableIntStateOf(settings.navGlassRefraction) }
    var navOpacity by remember { mutableIntStateOf(settings.navGlassOpacity) }
    var navShine by remember { mutableIntStateOf(settings.navGlassShine) }
    var navGrain by remember { mutableIntStateOf(settings.navGlassGrain) }
    var navRoundedEnds by remember { mutableStateOf(settings.navGlassRoundedEnds) }
    var navWidthPercent by remember { mutableIntStateOf(settings.navGlassWidthPercent) }
    var navHeightDp by remember { mutableIntStateOf(settings.navGlassHeightDp) }

    // Weather Cards state
    var cardBlur by remember { mutableIntStateOf(settings.cardGlassBlur) }
    var cardReadability by remember { mutableIntStateOf(settings.cardGlassReadability) }
    var cardRefraction by remember { mutableIntStateOf(settings.cardGlassRefraction) }
    var cardOpacity by remember { mutableIntStateOf(settings.cardGlassOpacity) }
    var cardShine by remember { mutableIntStateOf(settings.cardGlassShine) }
    var cardGrain by remember { mutableIntStateOf(settings.cardGlassGrain) }
    var cardRoundedEnds by remember { mutableStateOf(settings.cardGlassRoundedEnds) }

    Material3Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            FitStatusBarTopAppBar(
                title = stringResource(R.string.settings_liquid_glass),
                onBackPressed = onNavigateBack,
                scrollBehavior = scrollBehavior
            )
        }
    ) { paddings ->
        PreferenceScreen(
            paddingValues = paddings.plus(PaddingValues(horizontal = dimensionResource(R.dimen.normal_margin)))
        ) {
            // Section 1: Navigation Bar
            sectionHeaderItem(R.string.settings_liquid_glass_section_nav)
            item(key = "nav_width") {
                GlassSliderCard(
                    title = stringResource(R.string.settings_liquid_glass_nav_width),
                    summary = stringResource(R.string.settings_liquid_glass_nav_width_summary),
                    value = navWidthPercent,
                    valueSuffix = "%",
                    valueRange = 60f..100f,
                    isFirst = true,
                    onValueChange = {
                        navWidthPercent = it
                        settings.navGlassWidthPercent = it
                    }
                )
            }
            smallSeparatorItem()
            item(key = "nav_height") {
                GlassSliderCard(
                    title = stringResource(R.string.settings_liquid_glass_nav_height),
                    summary = stringResource(R.string.settings_liquid_glass_nav_height_summary),
                    value = navHeightDp,
                    valueSuffix = " dp",
                    valueRange = 48f..88f,
                    onValueChange = {
                        navHeightDp = it
                        settings.navGlassHeightDp = it
                    }
                )
            }
            smallSeparatorItem()
            item(key = "nav_blur") {
                GlassSliderCard(
                    title = stringResource(R.string.settings_liquid_glass_blur),
                    summary = stringResource(R.string.settings_liquid_glass_blur_summary),
                    value = navBlur,
                    isFirst = true,
                    onValueChange = {
                        navBlur = it
                        settings.navGlassBlur = it
                    }
                )
            }
            smallSeparatorItem()
            item(key = "nav_readability") {
                GlassSliderCard(
                    title = stringResource(R.string.settings_liquid_glass_readability),
                    summary = stringResource(R.string.settings_liquid_glass_readability_summary),
                    value = navReadability,
                    onValueChange = {
                        navReadability = it
                        settings.navGlassReadability = it
                    }
                )
            }
            smallSeparatorItem()
            item(key = "nav_refraction") {
                GlassSliderCard(
                    title = stringResource(R.string.settings_liquid_glass_refraction),
                    summary = stringResource(R.string.settings_liquid_glass_refraction_summary),
                    value = navRefraction,
                    onValueChange = {
                        navRefraction = it
                        settings.navGlassRefraction = it
                    }
                )
            }
            smallSeparatorItem()
            item(key = "nav_opacity") {
                GlassSliderCard(
                    title = stringResource(R.string.settings_liquid_glass_opacity),
                    summary = stringResource(R.string.settings_liquid_glass_opacity_summary),
                    value = navOpacity,
                    onValueChange = {
                        navOpacity = it
                        settings.navGlassOpacity = it
                    }
                )
            }
            smallSeparatorItem()
            item(key = "nav_shine") {
                GlassSliderCard(
                    title = stringResource(R.string.settings_liquid_glass_shine),
                    summary = stringResource(R.string.settings_liquid_glass_shine_summary),
                    value = navShine,
                    onValueChange = {
                        navShine = it
                        settings.navGlassShine = it
                    }
                )
            }
            smallSeparatorItem()
            item(key = "nav_grain") {
                GlassSliderCard(
                    title = stringResource(R.string.settings_liquid_glass_grain),
                    summary = stringResource(R.string.settings_liquid_glass_grain_summary),
                    value = navGrain,
                    onValueChange = {
                        navGrain = it
                        settings.navGlassGrain = it
                    }
                )
            }
            smallSeparatorItem()
            item(key = "nav_rounded_ends") {
                GlassSwitchCard(
                    title = stringResource(R.string.settings_liquid_glass_rounded_ends),
                    summary = stringResource(R.string.settings_liquid_glass_rounded_ends_summary),
                    checked = navRoundedEnds,
                    onCheckedChange = {
                        navRoundedEnds = it
                        settings.navGlassRoundedEnds = it
                    },
                    isLast = true
                )
            }
            item(key = "nav_reset") {
                Material3ExpressiveCardListItem(isLast = true) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = {
                                val def = GlassStyleConfig.DEFAULT_NAVIGATION
                                navBlur = def.blurPercent
                                navReadability = def.readabilityPercent
                                navRefraction = def.refractionPercent
                                navOpacity = def.opacityPercent
                                navShine = def.shinePercent
                                navGrain = def.grainPercent
                                navRoundedEnds = def.roundedEnds
                                navWidthPercent = 86
                                navHeightDp = 62
                                settings.navGlassBlur = def.blurPercent
                                settings.navGlassReadability = def.readabilityPercent
                                settings.navGlassRefraction = def.refractionPercent
                                settings.navGlassOpacity = def.opacityPercent
                                settings.navGlassShine = def.shinePercent
                                settings.navGlassGrain = def.grainPercent
                                settings.navGlassRoundedEnds = def.roundedEnds
                                settings.navGlassWidthPercent = 86
                                settings.navGlassHeightDp = 62
                            }
                        ) {
                            Text(text = stringResource(R.string.action_reset_to_default))
                        }
                    }
                }
            }
            sectionFooterItem(R.string.settings_liquid_glass_section_nav)

            largeSeparatorItem()

            // Section 2: Weather Cards
            sectionHeaderItem(R.string.settings_liquid_glass_section_cards)
            item(key = "card_blur") {
                GlassSliderCard(
                    title = stringResource(R.string.settings_liquid_glass_blur),
                    summary = stringResource(R.string.settings_liquid_glass_blur_summary),
                    value = cardBlur,
                    isFirst = true,
                    onValueChange = {
                        cardBlur = it
                        settings.cardGlassBlur = it
                    }
                )
            }
            smallSeparatorItem()
            item(key = "card_readability") {
                GlassSliderCard(
                    title = stringResource(R.string.settings_liquid_glass_readability),
                    summary = stringResource(R.string.settings_liquid_glass_readability_summary),
                    value = cardReadability,
                    onValueChange = {
                        cardReadability = it
                        settings.cardGlassReadability = it
                    }
                )
            }
            smallSeparatorItem()
            item(key = "card_refraction") {
                GlassSliderCard(
                    title = stringResource(R.string.settings_liquid_glass_refraction),
                    summary = stringResource(R.string.settings_liquid_glass_refraction_summary),
                    value = cardRefraction,
                    onValueChange = {
                        cardRefraction = it
                        settings.cardGlassRefraction = it
                    }
                )
            }
            smallSeparatorItem()
            item(key = "card_opacity") {
                GlassSliderCard(
                    title = stringResource(R.string.settings_liquid_glass_opacity),
                    summary = stringResource(R.string.settings_liquid_glass_opacity_summary),
                    value = cardOpacity,
                    onValueChange = {
                        cardOpacity = it
                        settings.cardGlassOpacity = it
                    }
                )
            }
            smallSeparatorItem()
            item(key = "card_shine") {
                GlassSliderCard(
                    title = stringResource(R.string.settings_liquid_glass_shine),
                    summary = stringResource(R.string.settings_liquid_glass_shine_summary),
                    value = cardShine,
                    onValueChange = {
                        cardShine = it
                        settings.cardGlassShine = it
                    }
                )
            }
            smallSeparatorItem()
            item(key = "card_grain") {
                GlassSliderCard(
                    title = stringResource(R.string.settings_liquid_glass_grain),
                    summary = stringResource(R.string.settings_liquid_glass_grain_summary),
                    value = cardGrain,
                    onValueChange = {
                        cardGrain = it
                        settings.cardGlassGrain = it
                    }
                )
            }
            smallSeparatorItem()
            item(key = "card_rounded_ends") {
                GlassSwitchCard(
                    title = stringResource(R.string.settings_liquid_glass_rounded_ends),
                    summary = stringResource(R.string.settings_liquid_glass_rounded_ends_summary),
                    checked = cardRoundedEnds,
                    onCheckedChange = {
                        cardRoundedEnds = it
                        settings.cardGlassRoundedEnds = it
                    },
                    isLast = true
                )
            }
            item(key = "card_reset") {
                Material3ExpressiveCardListItem(isLast = true) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = {
                                val def = GlassStyleConfig.DEFAULT_CARD
                                cardBlur = def.blurPercent
                                cardReadability = def.readabilityPercent
                                cardRefraction = def.refractionPercent
                                cardOpacity = def.opacityPercent
                                cardShine = def.shinePercent
                                cardGrain = def.grainPercent
                                cardRoundedEnds = def.roundedEnds
                                settings.cardGlassBlur = def.blurPercent
                                settings.cardGlassReadability = def.readabilityPercent
                                settings.cardGlassRefraction = def.refractionPercent
                                settings.cardGlassOpacity = def.opacityPercent
                                settings.cardGlassShine = def.shinePercent
                                settings.cardGlassGrain = def.grainPercent
                                settings.cardGlassRoundedEnds = def.roundedEnds
                            }
                        ) {
                            Text(text = stringResource(R.string.action_reset_to_default))
                        }
                    }
                }
            }
            sectionFooterItem(R.string.settings_liquid_glass_section_cards)

            bottomInsetItem()
        }
    }
}

@Composable
private fun GlassSliderCard(
    title: String,
    summary: String,
    value: Int,
    onValueChange: (Int) -> Unit,
    isFirst: Boolean = false,
    isLast: Boolean = false,
    valueRange: ClosedFloatingPointRange<Float> = 0f..100f,
    valueSuffix: String = "%",
) {
    Material3ExpressiveCardListItem(
        isFirst = isFirst,
        isLast = isLast
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = dimensionResource(R.dimen.normal_margin),
                    vertical = 12.dp
                )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$value$valueSuffix",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Slider(
                value = value.toFloat(),
                onValueChange = {
                    onValueChange(
                        it.roundToInt().coerceIn(
                            valueRange.start.toInt(),
                            valueRange.endInclusive.toInt()
                        )
                    )
                },
                valueRange = valueRange
            )
        }
    }
}

@Composable
private fun GlassSwitchCard(
    title: String,
    summary: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    isFirst: Boolean = false,
    isLast: Boolean = false,
) {
    Material3ExpressiveCardListItem(
        isFirst = isFirst,
        isLast = isLast
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = dimensionResource(R.dimen.normal_margin),
                    vertical = 12.dp
                ),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange
            )
        }
    }
}
