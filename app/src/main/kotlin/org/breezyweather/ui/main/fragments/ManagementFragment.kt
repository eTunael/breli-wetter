/*
 * This file is part of Breli Wetter (fork of Breezy Weather).
 *
 * Breezy Weather is free software: you can redistribute it and/or modify it
 * under the terms of the GNU Lesser General Public License as published by the
 * Free Software Foundation, version 3 of the License.
 *
 * Breezy Weather is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY
 * or FITNESS FOR A PARTICULAR PURPOSE. See the GNU Lesser General Public
 * License for more details.
 */

package org.breezyweather.ui.main.fragments

import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.coordinatorlayout.widget.CoordinatorLayout
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import breezyweather.domain.location.model.Location
import breezyweather.domain.weather.reference.WeatherCode
import kotlinx.coroutines.launch
import org.breezyweather.BreezyWeather
import org.breezyweather.R
import org.breezyweather.common.extensions.currentLocale
import org.breezyweather.common.extensions.formatValue
import org.breezyweather.common.extensions.getFormattedTime
import org.breezyweather.common.extensions.getThemeColor
import org.breezyweather.common.extensions.is12Hour
import org.breezyweather.common.extensions.isDarkMode
import org.breezyweather.common.extensions.isMotionReduced
import org.breezyweather.common.extensions.setSystemBarStyle
import org.breezyweather.common.extensions.toBitmap
import org.breezyweather.common.options.appearance.BackgroundAnimationMode
import org.breezyweather.common.source.getName
import org.breezyweather.common.utils.helpers.IntentHelper
import org.breezyweather.common.utils.helpers.SnackbarHelper
import org.breezyweather.domain.location.model.applyDefaultPreset
import org.breezyweather.domain.location.model.getPlace
import org.breezyweather.domain.location.model.isDaylight
import org.breezyweather.domain.settings.SettingsManager
import org.breezyweather.sources.SourceManager
import org.breezyweather.ui.common.composables.AlertDialogNoPadding
import org.breezyweather.ui.common.composables.SecondarySourcesPreference
import org.breezyweather.ui.common.widgets.Material3ExpressiveCardListItem
import org.breezyweather.ui.common.widgets.defaultCardListItemElevation
import org.breezyweather.ui.main.MainActivity
import org.breezyweather.ui.main.MainActivityViewModel
import org.breezyweather.ui.theme.ThemeManager
import org.breezyweather.ui.theme.compose.BreezyWeatherTheme
import org.breezyweather.ui.theme.glass.GlassCaptureCoordinatorLayout
import org.breezyweather.ui.theme.glass.GlassStyleConfig
import org.breezyweather.ui.theme.glass.liquidGlass
import org.breezyweather.ui.theme.resource.ResourcesProviderFactory
import org.breezyweather.ui.theme.resource.providers.ResourceProvider
import org.breezyweather.ui.theme.weatherView.WeatherView
import org.breezyweather.ui.theme.weatherView.WeatherViewController
import org.breezyweather.unit.formatting.UnitWidth
import org.breezyweather.unit.temperature.TemperatureUnit
import java.util.Date

class PushedManagementFragment : ManagementFragment() {

    companion object {
        fun getInstance() = PushedManagementFragment()
    }
}

open class ManagementFragment : MainModuleFragment() {

    protected lateinit var viewModel: MainActivityViewModel

    private var weatherView: WeatherView? = null
    private val glassConfigVersion = mutableIntStateOf(0)
    private var callback: Callback? = null

    interface Callback {
        fun onSearchBarClicked()
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        viewModel = ViewModelProvider(requireActivity())[MainActivityViewModel::class.java]
        setCallback(requireActivity() as Callback)

        val context = requireContext()
        val mainActivity = requireActivity() as MainActivity
        val registry = mainActivity.glassBackdropRegistry

        val root = GlassCaptureCoordinatorLayout(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            backdropRegistry = registry
        }

        val backdrop = ThemeManager
            .getInstance(context)
            .weatherThemeDelegate
            .getWeatherView(context)
        weatherView = backdrop
        val backdropContainer = FrameLayout(context).apply {
            addView(
                backdrop as View,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            )
            addView(
                View(context).apply {
                    background = GradientDrawable(
                        GradientDrawable.Orientation.TOP_BOTTOM,
                        intArrayOf(
                            0xE6264A75.toInt(),
                            0xD93A699E.toInt(),
                            0xB86C9DD1.toInt()
                        )
                    )
                },
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            )
        }
        root.addView(
            backdropContainer,
            0,
            CoordinatorLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )

        root.addView(
            ComposeView(context).apply {
                layoutParams = CoordinatorLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                setContent {
                    ManagementContent()
                }
            }
        )

        updateBackdrop()

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.currentLocation.collect {
                    updateBackdrop()
                }
            }
        }

        return root
    }

    override fun onResume() {
        super.onResume()
        (view as? GlassCaptureCoordinatorLayout)?.backdropRegistry =
            (activity as? MainActivity)?.glassBackdropRegistry
        weatherView?.setDrawable(true)
        updateBackdrop()
    }

    override fun onPause() {
        super.onPause()
        // Stop capturing the Orte backdrop while this fragment is leaving so it cannot
        // overwrite the Home backdrop during the exit transition.
        (view as? GlassCaptureCoordinatorLayout)?.backdropRegistry = null
        weatherView?.setDrawable(false)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        (view as? GlassCaptureCoordinatorLayout)?.backdropRegistry = null
        weatherView?.setDrawable(false)
        weatherView = null
    }

    private fun updateBackdrop() {
        val context = context ?: return
        val activity = activity as? MainActivity ?: return
        val location = viewModel.currentLocation.value?.location
        val daylight = WeatherViewController.isDaylight(location)
        val settings = SettingsManager.getInstance(context)

        val backgroundWeatherKind = if (settings.mainScreenBackgroundEnabled) {
            WeatherViewController.getWeatherKind(location)
        } else {
            WeatherView.WEATHER_KIND_NULL
        }

        weatherView?.setGravitySensorEnabled(settings.isGravitySensorEnabled)
        weatherView?.setDoAnimate(
            when (settings.backgroundAnimationMode) {
                BackgroundAnimationMode.SYSTEM -> !context.isMotionReduced
                BackgroundAnimationMode.ENABLED -> true
                BackgroundAnimationMode.DISABLED -> false
            }
        )
        weatherView?.setWeather(backgroundWeatherKind, daylight, context.isDarkMode)

        val themeColors = ThemeManager
            .getInstance(context)
            .weatherThemeDelegate
            .getThemeColors(
                context,
                WeatherViewController.getWeatherKind(location),
                daylight
            )
        val registry = activity.glassBackdropRegistry
        registry.isDarkGlass = !ThemeManager.isLightTheme(context, daylight)
        registry.fallbackBackgroundColor = themeColors[0]
    }

    fun notifyGlassSettingsChanged() {
        glassConfigVersion.intValue++
    }

    @Composable
    private fun ManagementContent() {
        val context = LocalContext.current
        val activity = context as? MainActivity ?: return
        val registry = activity.glassBackdropRegistry
        val settings = SettingsManager.getInstance(context)

        // Subscribe to glass setting changes so cards redraw with the new parameters.
        val glassVersion = glassConfigVersion.intValue
        val cardConfig: GlassStyleConfig = remember(glassVersion) {
            settings.cardGlassConfig
        }
        val navBarHeightDp = remember(glassVersion) {
            settings.navGlassHeightDp
        }
        val capsuleConfig = remember(cardConfig) {
            cardConfig.copy(roundedEnds = true, cornerRadiusDp = 28f)
        }

        val validLocations by viewModel.validLocationList.collectAsState()
        val currentLocation by viewModel.currentLocation.collectAsState()
        val selectedLocation by viewModel.selectedLocation.collectAsState()
        val dialogChooseWeatherSourcesOpen by viewModel.dialogChooseWeatherSourcesOpen.collectAsState()
        val dialogChooseDebugLocationOpen by viewModel.dialogChooseDebugLocationOpen.collectAsState()

        var favorites by remember { mutableStateOf(settings.favoriteLocationIds) }
        var actionLocation by remember { mutableStateOf<Location?>(null) }
        var menuExpanded by remember { mutableStateOf(false) }

        // The locations screen always uses the rich blue sky backdrop, so a dark
        // glass tint keeps white text legible in both day and night themes.
        val isDarkGlass = true
        val temperatureUnit = remember { settings.getTemperatureUnit(context) }
        val weatherIconProvider = remember(settings.iconProvider) {
            ResourcesProviderFactory.getNewInstance(settings.iconProvider)
        }

        val currentPositionLocation = validLocations.firstOrNull { it.isCurrentPosition }
        val favoriteLocations = validLocations.filter {
            !it.isCurrentPosition && it.formattedId in favorites
        }
        val recentLocations = validLocations.filter {
            !it.isCurrentPosition && it.formattedId !in favorites
        }
        val hasCurrentPosition = currentPositionLocation != null

        val topPadding = WindowInsets.statusBars
            .asPaddingValues()
            .calculateTopPadding()
        val bottomPadding = WindowInsets.navigationBars
            .asPaddingValues()
            .calculateBottomPadding()

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = topPadding)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Title + overflow menu (add current location / debug location / settings)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.locations),
                        color = Color.White,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier
                                .size(44.dp)
                                .liquidGlass(
                                    registry = registry,
                                    config = capsuleConfig,
                                    isDark = isDarkGlass,
                                    surfaceName = "orte_menu",
                                    useWeatherBackdrop = true
                                )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreHoriz,
                                contentDescription = stringResource(R.string.action_more),
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            if (!hasCurrentPosition) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.action_add_current_location)) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.MyLocation,
                                            contentDescription = null
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        viewModel.openChooseWeatherSourcesDialog(
                                            Location(isCurrentPosition = true)
                                                .applyDefaultPreset(activity.sourceManager)
                                        )
                                    }
                                )
                            }
                            if (BreezyWeather.instance.debugMode) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.action_add_debug_location)) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.BugReport,
                                            contentDescription = null
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        viewModel.openChooseDebugLocationDialog()
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_settings)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Settings,
                                        contentDescription = null
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    IntentHelper.startSettingsActivity(activity)
                                }
                            )
                        }
                    }
                }

                if (validLocations.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.locations_empty),
                                color = Color.White,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = stringResource(R.string.locations_empty_hint),
                                color = Color.White.copy(alpha = 0.8f),
                                fontSize = 14.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 4.dp,
                            bottom = 16.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        currentPositionLocation?.let { location ->
                            item(key = "current_location") {
                                LocationGlassCard(
                                    location = location,
                                    isCurrentLocation = true,
                                    isFavorite = location.formattedId in favorites,
                                    currentLocationId = currentLocation?.location?.formattedId,
                                    temperatureUnit = temperatureUnit,
                                    context = context,
                                    registry = registry,
                                    config = cardConfig,
                                    isDark = isDarkGlass,
                                    weatherIconProvider = weatherIconProvider,
                                    onSelect = {
                                        viewModel.setLocation(location.formattedId)
                                        activity.setManagementFragmentVisibility(false)
                                    },
                                    onToggleFavorite = {
                                        val nowFavorite = !(location.formattedId in favorites)
                                        settings.setLocationFavorite(location.formattedId, nowFavorite)
                                        favorites = settings.favoriteLocationIds
                                        viewModel.refreshSwipeIndicator()
                                    },
                                    onLongClick = { actionLocation = location }
                                )
                            }
                        }
                        item(key = "favorites_header") {
                            LocationSectionHeader(
                                title = stringResource(R.string.locations_favorites)
                            )
                        }
                        if (favoriteLocations.isEmpty()) {
                            item(key = "favorites_empty") {
                                GlassHintCard(
                                    registry = registry,
                                    config = cardConfig,
                                    isDark = isDarkGlass,
                                    text = stringResource(R.string.locations_favorites_empty)
                                )
                            }
                        } else {
                            items(
                                items = favoriteLocations,
                                key = { "fav_${it.formattedId}" }
                            ) { location ->
                                LocationGlassCard(
                                    location = location,
                                    isCurrentLocation = false,
                                    isFavorite = true,
                                    currentLocationId = currentLocation?.location?.formattedId,
                                    temperatureUnit = temperatureUnit,
                                    context = context,
                                    registry = registry,
                                    config = cardConfig,
                                    isDark = isDarkGlass,
                                    weatherIconProvider = weatherIconProvider,
                                    onSelect = {
                                        viewModel.setLocation(location.formattedId)
                                        activity.setManagementFragmentVisibility(false)
                                    },
                                    onToggleFavorite = {
                                        val nowFavorite = !(location.formattedId in favorites)
                                        settings.setLocationFavorite(location.formattedId, nowFavorite)
                                        favorites = settings.favoriteLocationIds
                                        viewModel.refreshSwipeIndicator()
                                    },
                                    onLongClick = { actionLocation = location }
                                )
                            }
                        }

                        if (recentLocations.isNotEmpty()) {
                            item(key = "recent_header") {
                                LocationSectionHeader(
                                    title = stringResource(R.string.locations_recent),
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                            items(
                                items = recentLocations,
                                key = { "recent_${it.formattedId}" }
                            ) { location ->
                                LocationGlassCard(
                                    location = location,
                                    isCurrentLocation = location.isCurrentPosition,
                                    isFavorite = false,
                                    currentLocationId = currentLocation?.location?.formattedId,
                                    temperatureUnit = temperatureUnit,
                                    context = context,
                                    registry = registry,
                                    config = cardConfig,
                                    isDark = isDarkGlass,
                                    weatherIconProvider = weatherIconProvider,
                                    onSelect = {
                                        viewModel.setLocation(location.formattedId)
                                        activity.setManagementFragmentVisibility(false)
                                    },
                                    onToggleFavorite = {
                                        val nowFavorite = !(location.formattedId in favorites)
                                        settings.setLocationFavorite(location.formattedId, nowFavorite)
                                        favorites = settings.favoriteLocationIds
                                        viewModel.refreshSwipeIndicator()
                                    },
                                    onLongClick = { actionLocation = location }
                                )
                            }
                        }
                    }
                }

                // Bottom search bar, floating above the navigation bar
                GlassSearchBar(
                    registry = registry,
                    config = capsuleConfig,
                    isDark = isDarkGlass,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            bottom = bottomPadding + (navBarHeightDp + 32).dp
                        ),
                    onClick = { callback?.onSearchBarClicked() }
                )
            }
        }

        actionLocation?.let { location ->
            AlertDialog(
                onDismissRequest = { actionLocation = null },
                title = {
                    Text(
                        text = location.getPlace(context),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                text = {
                    Column {
                        TextButton(
                            onClick = {
                                actionLocation = null
                                viewModel.openChooseWeatherSourcesDialog(location)
                            }
                        ) {
                            Text(
                                text = stringResource(R.string.settings_weather_sources),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        TextButton(
                            onClick = {
                                actionLocation = null
                                activity.deleteLocation(location)
                            }
                        ) {
                            Text(
                                text = stringResource(R.string.locations_remove),
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = { actionLocation = null }
                    ) {
                        Text(
                            text = stringResource(android.R.string.cancel),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )
        }

        if (dialogChooseWeatherSourcesOpen && selectedLocation != null) {
            SecondarySourcesPreference(
                sourceManager = activity.sourceManager,
                location = selectedLocation!!,
                onClose = { newLocation: Location? ->
                    viewModel.closeChooseWeatherSourcesDialog()

                    if (newLocation != null) {
                        val oldLocation = selectedLocation
                        if (oldLocation != null && viewModel.locationExists(oldLocation)) {
                            if (oldLocation.forecastSource != newLocation.forecastSource &&
                                viewModel.locationExists(newLocation)
                            ) {
                                SnackbarHelper.showSnackbar(context.getString(R.string.location_message_already_exists))
                            } else {
                                viewModel.updateLocation(newLocation, oldLocation)
                                SnackbarHelper.showSnackbar(context.getString(R.string.location_message_updated))
                            }
                        } else {
                            if (viewModel.locationExists(newLocation)) {
                                SnackbarHelper.showSnackbar(context.getString(R.string.location_message_already_exists))
                            } else {
                                viewModel.addLocation(newLocation, null, context)
                                SnackbarHelper.showSnackbar(context.getString(R.string.location_message_added))
                            }
                        }
                    }
                },
                locationExists = { loc: Location ->
                    viewModel.locationExists(loc)
                }
            )
        }

        if (BreezyWeather.instance.debugMode && dialogChooseDebugLocationOpen) {
            DebugLocationScreen(
                sourceManager = activity.sourceManager,
                onClose = { addedLocation: Location? ->
                    viewModel.closeChooseDebugLocationDialog()

                    if (addedLocation != null) {
                        if (viewModel.locationExists(addedLocation)) {
                            SnackbarHelper.showSnackbar(context.getString(R.string.location_message_already_exists))
                        } else {
                            viewModel.addLocation(addedLocation, null, context)
                            SnackbarHelper.showSnackbar(context.getString(R.string.location_message_added))
                        }
                    }
                }
            )
        }
    }

    @Composable
    private fun LocationSectionHeader(
        title: String,
        modifier: Modifier = Modifier,
    ) {
        val headerContext = LocalContext.current
        Text(
            text = title.uppercase(headerContext.currentLocale),
            color = Color.White.copy(alpha = 0.85f),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.2.sp,
            modifier = modifier.padding(start = 4.dp, top = 4.dp, bottom = 2.dp)
        )
    }

    @OptIn(ExperimentalFoundationApi::class)
    @Composable
    private fun LocationGlassCard(
        location: Location,
        isCurrentLocation: Boolean,
        isFavorite: Boolean,
        currentLocationId: String?,
        temperatureUnit: TemperatureUnit,
        context: android.content.Context,
        registry: org.breezyweather.ui.theme.glass.GlassBackdropRegistry,
        config: GlassStyleConfig,
        isDark: Boolean,
        weatherIconProvider: ResourceProvider,
        onSelect: () -> Unit,
        onToggleFavorite: () -> Unit,
        onLongClick: () -> Unit,
    ) {
        val shape = RoundedCornerShape(config.cornerRadiusDp.dp)
        val place = location.getPlace(context)
        val localTime = Date().getFormattedTime(location, context, context.is12Hour)
        val subTitle = if (location.isCurrentPosition) {
            context.getString(R.string.location_current)
        } else {
            localTime
        }
        val weatherText = location.weather?.current?.weatherText?.takeIf { it.isNotEmpty() }
            ?: if (location.isCurrentPosition && !location.isUsable) {
                context.getString(R.string.location_current_not_found_yet)
            } else {
                location.administrationLevels()
            }

        val temperature = location.weather?.current?.temperature?.temperature
        val high = location.weather?.today?.day?.temperature?.temperature
        val low = location.weather?.today?.night?.temperature?.temperature
        val temperatureText = temperature?.let {
            it.formatValue(context, temperatureUnit, UnitWidth.NARROW)
        } ?: "--"
        val highText = high?.let { it.formatValue(context, temperatureUnit, UnitWidth.NARROW) }
        val lowText = low?.let { it.formatValue(context, temperatureUnit, UnitWidth.NARROW) }
        val rangeText = listOfNotNull(
            highText?.let { "H:$it°" },
            lowText?.let { "L:$it°" }
        ).joinToString("  ")

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlass(
                    registry = registry,
                    config = config,
                    isDark = isDark,
                    surfaceName = "orte_card_${location.formattedId}",
                    useWeatherBackdrop = true
                )
                .combinedClickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onSelect,
                    onLongClick = onLongClick
                )
                .padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LocationWeatherIcon(
                weatherCode = location.weather?.current?.weatherCode,
                isDaylight = location.isDaylight,
                provider = weatherIconProvider,
                contentDescription = weatherText
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = place,
                    color = Color.White,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(end = 8.dp)
                )
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = subTitle,
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = weatherText,
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!isCurrentLocation) {
                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = if (isFavorite) {
                                    Icons.Rounded.Star
                                } else {
                                    Icons.Outlined.StarBorder
                                },
                                contentDescription = stringResource(
                                    if (isFavorite) {
                                        R.string.locations_favorite_remove
                                    } else {
                                        R.string.locations_favorite_add
                                    }
                                ),
                                tint = Color.White.copy(alpha = if (isFavorite) 1f else 0.75f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(2.dp))
                    }
                    Row(verticalAlignment = Alignment.Top) {
                        Text(
                            text = temperatureText,
                            color = Color.White,
                            fontSize = 40.sp,
                            fontWeight = FontWeight.Light,
                            lineHeight = 44.sp,
                            maxLines = 1
                        )
                        Text(
                            text = "°",
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Light,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
                if (rangeText.isNotEmpty()) {
                    Text(
                        text = rangeText,
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }

    @Composable
    private fun LocationWeatherIcon(
        weatherCode: WeatherCode?,
        isDaylight: Boolean,
        provider: ResourceProvider,
        contentDescription: String,
    ) {
        Box(
            modifier = Modifier.size(44.dp),
            contentAlignment = Alignment.Center
        ) {
            if (weatherCode != null) {
                val bitmap = remember(weatherCode, isDaylight, provider) {
                    provider.getWeatherIcon(weatherCode, isDaylight).toBitmap().asImageBitmap()
                }
                Image(
                    bitmap = bitmap,
                    contentDescription = contentDescription,
                    modifier = Modifier.size(42.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.Cloud,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.65f),
                    modifier = Modifier.size(30.dp)
                )
            }
        }
    }

    @Composable
    private fun GlassHintCard(
        registry: org.breezyweather.ui.theme.glass.GlassBackdropRegistry,
        config: GlassStyleConfig,
        isDark: Boolean,
        text: String,
    ) {
        Text(
            text = text,
            color = Color.White.copy(alpha = 0.85f),
            fontSize = 13.sp,
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlass(
                    registry = registry,
                    config = config,
                    isDark = isDark,
                    surfaceName = "orte_favorites_hint",
                    useWeatherBackdrop = true
                )
                .padding(horizontal = 18.dp, vertical = 16.dp)
        )
    }

    @Composable
    private fun GlassSearchBar(
        registry: org.breezyweather.ui.theme.glass.GlassBackdropRegistry,
        config: GlassStyleConfig,
        isDark: Boolean,
        modifier: Modifier = Modifier,
        onClick: () -> Unit,
    ) {
        val interactionSource = remember { MutableInteractionSource() }
        Row(
            modifier = modifier
                .height(52.dp)
                .liquidGlass(
                    registry = registry,
                    config = config,
                    isDark = isDark,
                    surfaceName = "orte_search",
                    useWeatherBackdrop = true
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                )
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = stringResource(R.string.action_search),
                tint = Color.White.copy(alpha = 0.9f),
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.locations_search_placeholder),
                color = Color.White.copy(alpha = 0.75f),
                fontSize = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }

    override fun setSystemBarStyle() {
        val context = context ?: return
        val delegate = ThemeManager
            .getInstance(context)
            .weatherThemeDelegate
        val location = if (::viewModel.isInitialized) viewModel.currentLocation.value?.location else null
        val isLightBackground = delegate.isLightBackground(
            context,
            WeatherViewController.getWeatherKind(location),
            WeatherViewController.isDaylight(location)
        )
        requireActivity().window.setSystemBarStyle(isLightBackground)
    }

    fun prepareReenterTransition() {
        // no-op
    }

    private fun setCallback(callback: Callback?) {
        this.callback = callback
    }

    @Composable
    fun DebugLocationScreen(
        sourceManager: SourceManager,
        onClose: ((location: Location?) -> Unit),
        modifier: Modifier = Modifier,
    ) {
        val context = LocalContext.current
        val sourcesWithTestingLocations = sourceManager.getWeatherSources().filter { it.testingLocations.isNotEmpty() }

        AlertDialogNoPadding(
            modifier = modifier,
            onDismissRequest = {
                onClose(null)
            },
            title = {
                Text(
                    text = stringResource(R.string.action_add_debug_location),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.headlineSmall
                )
            },
            text = {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = dimensionResource(R.dimen.small_margin)),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    itemsIndexed(sourcesWithTestingLocations) { sourceIndex, source ->
                        Text(
                            source.name,
                            modifier = Modifier.padding(
                                start = dimensionResource(R.dimen.normal_margin),
                                bottom = dimensionResource(R.dimen.small_margin)
                            )
                        )

                        source.testingLocations.forEachIndexed { locationIndex, location ->
                            val enabled = !viewModel.locationExists(location)
                            Material3ExpressiveCardListItem(
                                elevation = if (enabled) defaultCardListItemElevation else 0.dp,
                                isFirst = locationIndex == 0,
                                isLast = locationIndex == source.testingLocations.lastIndex
                            ) {
                                ListItem(
                                    tonalElevation = if (enabled) defaultCardListItemElevation else 0.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .alpha(if (enabled) 1f else 0.5f)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = { onClose(location) },
                                            enabled = enabled
                                        ),
                                    colors = ListItemDefaults.colors(
                                        containerColor = Color.Transparent
                                    ),
                                    headlineContent = {
                                        Text(
                                            source.getName(context),
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    supportingContent = {
                                        Text(
                                            location.getPlace(context),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                )
                            }
                            if (locationIndex != source.testingLocations.lastIndex) {
                                Spacer(modifier = Modifier.height(2.dp))
                            }
                        }
                        if (sourceIndex != sourcesWithTestingLocations.lastIndex) {
                            Spacer(modifier = Modifier.height(dimensionResource(R.dimen.normal_margin)))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClose(null)
                    }
                ) {
                    Text(
                        text = stringResource(R.string.action_close),
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        )
    }
}
