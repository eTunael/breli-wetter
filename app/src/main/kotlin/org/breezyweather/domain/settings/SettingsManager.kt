/*
 * This file is part of Breezy Weather.
 *
 * Breezy Weather is free software: you can redistribute it and/or modify it
 * under the terms of the GNU Lesser General Public License as published by the
 * Free Software Foundation, version 3 of the License.
 *
 * Breezy Weather is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY
 * or FITNESS FOR A PARTICULAR PURPOSE. See the GNU Lesser General Public
 * License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with Breezy Weather. If not, see <https://www.gnu.org/licenses/>.
 */

package org.breezyweather.domain.settings

import android.content.Context
import android.os.Build
import org.breezyweather.BreezyWeather
import org.breezyweather.BuildConfig
import org.breezyweather.common.bus.EventBus
import org.breezyweather.common.extensions.currentLocale
import org.breezyweather.common.options.DarkMode
import org.breezyweather.common.options.NotificationStyle
import org.breezyweather.common.options.UpdateInterval
import org.breezyweather.common.options.WidgetWeekIconMode
import org.breezyweather.common.options.appearance.BackgroundAnimationMode
import org.breezyweather.common.options.appearance.CardDisplay
import org.breezyweather.common.options.appearance.DailyTrendDisplay
import org.breezyweather.common.options.appearance.HourlyTrendDisplay
import org.breezyweather.ui.theme.glass.GlassStyleConfig
import org.breezyweather.unit.distance.DistanceUnit
import org.breezyweather.unit.precipitation.PrecipitationUnit
import org.breezyweather.unit.pressure.PressureUnit
import org.breezyweather.unit.speed.SpeedUnit
import org.breezyweather.unit.temperature.TemperatureUnit

class SettingsChangedMessage

class GlassSettingsChangedMessage

class SettingsManager private constructor(
    context: Context,
) {

    companion object {

        @Volatile
        private var instance: SettingsManager? = null

        fun getInstance(context: Context): SettingsManager {
            if (instance == null) {
                synchronized(SettingsManager::class) {
                    if (instance == null) {
                        instance = SettingsManager(context)
                    }
                }
            }
            return instance!!
        }

        const val DEFAULT_CARD_DISPLAY = "nowcast" +
            "&daily_forecast" +
            "&hourly_forecast" +
            "&precipitation" +
            "&wind" +
            "&air_quality" +
            "&pollen" +
            "&humidity" +
            "&uv" +
            "&visibility" +
            "&pressure" +
            "&sun" +
            "&moon"
        const val DEFAULT_DAILY_TREND_DISPLAY = "temperature" +
            "&air_quality" +
            "&wind" +
            "&uv_index" +
            "&precipitation" +
            "&sunshine" +
            "&feels_like"
        const val DEFAULT_HOURLY_TREND_DISPLAY = "temperature" +
            "&air_quality" +
            "&wind" +
            "&uv_index" +
            "&precipitation" +
            "&feels_like" +
            "&humidity" +
            "&pressure" +
            "&cloud_cover" +
            "&visibility"

        const val DEFAULT_TODAY_FORECAST_TIME = "07:00"
        const val DEFAULT_TOMORROW_FORECAST_TIME = "21:00"
    }

    private val config = ConfigStore(context)

    // App updates
    var lastVersionCode: Int
        set(value) {
            config.edit().putInt("last_version_code", value).apply()
        }
        get() = config.getInt("last_version_code", 0)

    var isAppUpdateCheckEnabled: Boolean
        set(value) {
            config.edit().putBoolean("app_update_check_switch", value).apply()
        }
        get() = config.getBoolean("app_update_check_switch", false)

    var isAppUpdateCheckPromptAlreadyAsked: Boolean
        set(value) {
            config.edit().putBoolean("app_update_check_prompt", value).apply()
        }
        get() = config.getBoolean("app_update_check_prompt", false)

    var appUpdateCheckLastTimestamp: Long
        set(value) {
            config.edit().putLong("app_update_check_last_timestamp", value).apply()
        }
        get() = config.getLong("app_update_check_last_timestamp", 0)

    // Weather updates
    var weatherUpdateLastTimestamp: Long
        set(value) {
            config.edit().putLong("weather_update_last_timestamp", value).apply()
        }
        get() = config.getLong("weather_update_last_timestamp", 0)

    var weatherManualUpdateLastTimestamp: Long
        set(value) {
            config.edit().putLong("weather_manual_update_last_timestamp", value).apply()
        }
        get() = config.getLong("weather_manual_update_last_timestamp", 0)

    var weatherManualUpdateLastLocationId: String
        set(value) {
            config.edit().putString("weather_manual_update_last_location_id", value).apply()
        }
        get() = config.getString("weather_manual_update_last_location_id", null) ?: ""

    // basic.
    var isAlertPushEnabled: Boolean
        set(value) {
            config.edit().putBoolean("alert_notification_switch", value).apply()
            notifySettingsChanged()
        }
        get() = config.getBoolean("alert_notification_switch", true)

    var isPrecipitationPushEnabled: Boolean
        set(value) {
            config.edit().putBoolean("precipitation_notification_switch", value).apply()
            notifySettingsChanged()
        }
        get() = config.getBoolean("precipitation_notification_switch", false)

    var updateInterval: UpdateInterval
        set(value) {
            config.edit().putString("refresh_rate", value.id).apply()
            notifySettingsChanged()
        }
        get() = UpdateInterval.getInstance(
            config.getString("refresh_rate", null)
                ?: (if (BreezyWeather.instance.debugMode) "never" else "1:30")
        )

    var ignoreUpdatesWhenBatteryLow: Boolean
        set(value) {
            config.edit().putBoolean("refresh_ignore_battery_low", value).apply()
            notifySettingsChanged()
        }
        get() = config.getBoolean("refresh_ignore_battery_low", true)

    var darkMode: DarkMode
        set(value) {
            config.edit().putString("dark_mode", value.id).apply()
            notifySettingsChanged()
        }
        get() = DarkMode.getInstance(
            config.getString("dark_mode", null) ?: "system"
        )

    // Default config is: follow system on Android 10+ (disabled), automatic day/night switch (enabled)
    // on Android < 10 where dark mode doesn’t exist natively
    var dayNightModeForLocations: Boolean
        set(value) {
            config.edit().putBoolean("day_night_mode_locations", value).apply()
            notifySettingsChanged()
        }
        get() = config.getBoolean("day_night_mode_locations", Build.VERSION.SDK_INT < Build.VERSION_CODES.Q)

    // service providers.
    var locationSource: String
        set(value) {
            config.edit().putString("location_service", value).apply()
            notifySettingsChanged()
        }
        get() = config.getString("location_service", null) ?: BuildConfig.DEFAULT_LOCATION_SOURCE

    var defaultForecastSource: String
        set(value) {
            config.edit().putString("default_weather_source", value).apply()
            notifySettingsChanged()
        }
        get() = config.getString("default_weather_source", null) ?: BuildConfig.DEFAULT_FORECAST_SOURCE

    // unit.
    var temperatureUnit: TemperatureUnit?
        set(value) {
            config.edit().putString("temperature_unit", value?.id ?: "auto").apply()
            notifySettingsChanged()
        }
        get() = TemperatureUnit.getUnit(config.getString("temperature_unit", "auto") ?: "auto")

    fun getTemperatureUnit(context: Context): TemperatureUnit {
        return temperatureUnit ?: TemperatureUnit.getDefaultUnit(context.currentLocale)
    }

    var distanceUnit: DistanceUnit?
        set(value) {
            config.edit().putString("distance_unit", value?.id ?: "auto").apply()
            notifySettingsChanged()
        }
        get() = DistanceUnit.getUnit(config.getString("distance_unit", "auto") ?: "auto")

    fun getDistanceUnit(context: Context): DistanceUnit {
        return distanceUnit ?: DistanceUnit.getDefaultUnit(context.currentLocale)
    }

    var precipitationUnit: PrecipitationUnit?
        set(value) {
            config.edit().putString("precipitation_unit", value?.id ?: "auto").apply()
            notifySettingsChanged()
        }
        get() = PrecipitationUnit.getUnit(config.getString("precipitation_unit", "auto") ?: "auto")

    fun getPrecipitationUnit(context: Context): PrecipitationUnit {
        return precipitationUnit ?: PrecipitationUnit.getDefaultUnit(context.currentLocale)
    }

    fun getSnowfallUnit(context: Context): PrecipitationUnit {
        return precipitationUnit ?: PrecipitationUnit.getDefaultSnowfallUnit(context.currentLocale)
    }

    var speedUnit: SpeedUnit?
        set(value) {
            config.edit().putString("speed_unit", value?.id ?: "auto").apply()
            notifySettingsChanged()
        }
        get() = SpeedUnit.getUnit(config.getString("speed_unit", "auto") ?: "auto")

    fun getSpeedUnit(context: Context): SpeedUnit {
        return speedUnit ?: SpeedUnit.getDefaultUnit(context.currentLocale)
    }

    var pressureUnit: PressureUnit?
        set(value) {
            config.edit().putString("pressure_unit", value?.id ?: "auto").apply()
            notifySettingsChanged()
        }
        get() = PressureUnit.getUnit(config.getString("pressure_unit", "auto") ?: "auto")

    fun getPressureUnit(context: Context): PressureUnit {
        return pressureUnit ?: PressureUnit.getDefaultUnit(context.currentLocale)
    }

    // appearance.
    var iconProvider: String
        set(value) {
            config
                .edit()
                .putString("iconProvider", value)
                .apply()
            notifySettingsChanged()
        }
        get() = config.getString("iconProvider", BreezyWeather.instance.packageName) ?: ""

    var cardDisplayList: List<CardDisplay>
        set(value) {
            config
                .edit()
                .putString("card_display", CardDisplay.toValue(value))
                .apply()
        }
        get() = CardDisplay
            .toCardDisplayList(
                config.getString("card_display", DEFAULT_CARD_DISPLAY)
            )
            .toMutableList()

    var dailyTrendDisplayList: List<DailyTrendDisplay>
        set(value) {
            config
                .edit()
                .putString("daily_trend_display", DailyTrendDisplay.toValue(value))
                .apply()
            notifySettingsChanged()
        }
        get() = DailyTrendDisplay
            .toDailyTrendDisplayList(
                config.getString("daily_trend_display", DEFAULT_DAILY_TREND_DISPLAY)
            )
            .toMutableList()

    var hourlyTrendDisplayList: List<HourlyTrendDisplay>
        set(value) {
            config
                .edit()
                .putString("hourly_trend_display", HourlyTrendDisplay.toValue(value))
                .apply()
            notifySettingsChanged()
        }
        get() = HourlyTrendDisplay
            .toHourlyTrendDisplayList(
                config.getString("hourly_trend_display", DEFAULT_HOURLY_TREND_DISPLAY)
            )
            .toMutableList()

    var mainScreenBackgroundEnabled: Boolean
        set(value) {
            config.edit().putBoolean("main_screen_background", value).apply()
            notifySettingsChanged()
        }
        get() = config.getBoolean("main_screen_background", true)

    var isTrendHorizontalLinesEnabled: Boolean
        set(value) {
            config.edit().putBoolean("trend_horizontal_line_switch", value).apply()
            notifySettingsChanged()
        }
        get() = config.getBoolean("trend_horizontal_line_switch", true)

    var backgroundAnimationMode: BackgroundAnimationMode
        set(value) {
            config.edit().putString("background_animation_mode", value.id).apply()
            notifySettingsChanged()
        }
        get() = BackgroundAnimationMode.getInstance(
            config.getString("background_animation_mode", "system") ?: ""
        )

    var isGravitySensorEnabled: Boolean
        set(value) {
            config.edit().putBoolean("gravity_sensor_switch", value).apply()
            notifySettingsChanged()
        }
        get() = config.getBoolean("gravity_sensor_switch", true)

    var isCardsFadeInEnabled: Boolean
        set(value) {
            config.edit().putBoolean("list_animation_switch", value).apply()
            notifySettingsChanged()
        }
        get() = config.getBoolean("list_animation_switch", true)

    var isElementsAnimationEnabled: Boolean
        set(value) {
            config.edit().putBoolean("item_animation_switch", value).apply()
            notifySettingsChanged()
        }
        get() = config.getBoolean("item_animation_switch", true)

    var languageUpdateLastTimestamp: Long
        set(value) {
            config.edit().putLong("language_update_last_timestamp", value).apply()
        }
        get() = config.getLong("language_update_last_timestamp", 0)

    var alternateCalendar: String
        set(value) {
            config.edit().putString("calendar_alternate", value).apply()
        }
        get() = config.getString("calendar_alternate", null) ?: ""

    // forecast.
    var isTodayForecastEnabled: Boolean
        set(value) {
            config.edit().putBoolean("timing_forecast_switch_today", value).apply()
            notifySettingsChanged()
        }
        get() = config.getBoolean("timing_forecast_switch_today", false)

    var todayForecastTime: String
        set(value) {
            config.edit().putString("forecast_time_today", value).apply()
            notifySettingsChanged()
        }
        get() = config
            .getString("forecast_time_today", DEFAULT_TODAY_FORECAST_TIME)
            ?: DEFAULT_TODAY_FORECAST_TIME

    var isTomorrowForecastEnabled: Boolean
        set(value) {
            config.edit().putBoolean("timing_forecast_switch_tomorrow", value).apply()
            notifySettingsChanged()
        }
        get() = config.getBoolean("timing_forecast_switch_tomorrow", false)

    var tomorrowForecastTime: String
        set(value) {
            config.edit().putString("forecast_time_tomorrow", value).apply()
            notifySettingsChanged()
        }
        get() = config
            .getString("forecast_time_tomorrow", DEFAULT_TOMORROW_FORECAST_TIME)
            ?: DEFAULT_TOMORROW_FORECAST_TIME

    // widget.

    var widgetWeekIconMode: WidgetWeekIconMode
        set(value) {
            config.edit().putString("widget_week_icon_mode", value.id).apply()
            notifySettingsChanged()
        }
        get() = WidgetWeekIconMode.getInstance(
            config.getString("widget_week_icon_mode", "auto") ?: ""
        )

    var isWidgetUsingMonochromeIcons: Boolean
        set(value) {
            config.edit().putBoolean("widget_monochrome_icons", value).apply()
            notifySettingsChanged()
        }
        get() = config.getBoolean("widget_monochrome_icons", false)

    // notification widget
    var isWidgetNotificationEnabled: Boolean
        set(value) {
            config.edit().putBoolean("notification_widget_switch", value).apply()
            notifySettingsChanged()
        }
        get() = config.getBoolean("notification_widget_switch", false)

    var isWidgetNotificationPersistent: Boolean
        set(value) {
            config.edit().putBoolean("notification_widget_persistent_switch", value).apply()
            notifySettingsChanged()
        }
        get() = config.getBoolean("notification_widget_persistent_switch", true)

    var widgetNotificationStyle: NotificationStyle
        set(value) {
            config.edit().putString("notification_widget_style", value.id).apply()
            notifySettingsChanged()
        }
        get() = NotificationStyle.getInstance(
            config.getString("notification_widget_style", "daily") ?: ""
        )

    var isWidgetNotificationTemperatureIconEnabled: Boolean
        set(value) {
            config.edit().putBoolean("notification_widget_temp_icon_switch", value).apply()
            notifySettingsChanged()
        }
        get() = config.getBoolean("notification_widget_temp_icon_switch", false)

    var isWidgetNotificationUsingFeelsLike: Boolean
        set(value) {
            config.edit().putBoolean("notification_widget_feelslike", value).apply()
            notifySettingsChanged()
        }
        get() = config.getBoolean("notification_widget_feelslike", false)

    var useNumberFormatter: Boolean
        set(value) {
            config.edit().putBoolean("use_number_formatter", value).apply()
            notifySettingsChanged()
        }
        get() = config.getBoolean("use_number_formatter", true)

    var useMeasureFormat: Boolean
        set(value) {
            config.edit().putBoolean("use_measure_format", value).apply()
            notifySettingsChanged()
        }
        get() = config.getBoolean("use_measure_format", true)

    // Liquid Glass: Navigation Bar (separate from cards)
    var navGlassBlur: Int
        set(value) {
            config.edit().putInt("nav_glass_blur", value.coerceIn(0, 100)).apply()
            notifyGlassSettingsChanged()
        }
        get() = config.getInt("nav_glass_blur", GlassStyleConfig.DEFAULT_NAVIGATION.blurPercent)

    var navGlassReadability: Int
        set(value) {
            config.edit().putInt("nav_glass_readability", value.coerceIn(0, 100)).apply()
            notifyGlassSettingsChanged()
        }
        get() = config.getInt("nav_glass_readability", GlassStyleConfig.DEFAULT_NAVIGATION.readabilityPercent)

    var navGlassRefraction: Int
        set(value) {
            config.edit().putInt("nav_glass_refraction", value.coerceIn(0, 100)).apply()
            notifyGlassSettingsChanged()
        }
        get() = config.getInt("nav_glass_refraction", GlassStyleConfig.DEFAULT_NAVIGATION.refractionPercent)

    var navGlassOpacity: Int
        set(value) {
            config.edit().putInt("nav_glass_opacity", value.coerceIn(0, 100)).apply()
            notifyGlassSettingsChanged()
        }
        get() = config.getInt("nav_glass_opacity", GlassStyleConfig.DEFAULT_NAVIGATION.opacityPercent)

    var navGlassShine: Int
        set(value) {
            config.edit().putInt("nav_glass_shine", value.coerceIn(0, 100)).apply()
            notifyGlassSettingsChanged()
        }
        get() = config.getInt("nav_glass_shine", GlassStyleConfig.DEFAULT_NAVIGATION.shinePercent)

    var navGlassGrain: Int
        set(value) {
            config.edit().putInt("nav_glass_grain", value.coerceIn(0, 100)).apply()
            notifyGlassSettingsChanged()
        }
        get() = config.getInt("nav_glass_grain", GlassStyleConfig.DEFAULT_NAVIGATION.grainPercent)

    var navGlassRoundedEnds: Boolean
        set(value) {
            config.edit().putBoolean("nav_glass_rounded_ends", value).apply()
            notifyGlassSettingsChanged()
        }
        get() = config.getBoolean("nav_glass_rounded_ends", GlassStyleConfig.DEFAULT_NAVIGATION.roundedEnds)

    // Navigation bar dimensions; width is relative to screen width, height in dp.
    var navGlassWidthPercent: Int
        set(value) {
            config.edit().putInt("nav_glass_width_percent", value.coerceIn(60, 100)).apply()
            notifyGlassSettingsChanged()
        }
        get() = config.getInt("nav_glass_width_percent", 86)

    var navGlassHeightDp: Int
        set(value) {
            config.edit().putInt("nav_glass_height_dp", value.coerceIn(48, 88)).apply()
            notifyGlassSettingsChanged()
        }
        get() = config.getInt("nav_glass_height_dp", 62)

    val navGlassConfig: GlassStyleConfig
        get() = GlassStyleConfig(
            blurPercent = navGlassBlur,
            readabilityPercent = navGlassReadability,
            refractionPercent = navGlassRefraction,
            opacityPercent = navGlassOpacity,
            shinePercent = navGlassShine,
            grainPercent = navGlassGrain,
            roundedEnds = navGlassRoundedEnds,
            cornerRadiusDp = GlassStyleConfig.DEFAULT_NAVIGATION.cornerRadiusDp
        )

    // Liquid Glass: Weather Cards (separate from navigation bar)
    var cardGlassBlur: Int
        set(value) {
            config.edit().putInt("card_glass_blur", value.coerceIn(0, 100)).apply()
            notifyGlassSettingsChanged()
        }
        get() = config.getInt("card_glass_blur", GlassStyleConfig.DEFAULT_CARD.blurPercent)

    var cardGlassReadability: Int
        set(value) {
            config.edit().putInt("card_glass_readability", value.coerceIn(0, 100)).apply()
            notifyGlassSettingsChanged()
        }
        get() = config.getInt("card_glass_readability", GlassStyleConfig.DEFAULT_CARD.readabilityPercent)

    var cardGlassRefraction: Int
        set(value) {
            config.edit().putInt("card_glass_refraction", value.coerceIn(0, 100)).apply()
            notifyGlassSettingsChanged()
        }
        get() = config.getInt("card_glass_refraction", GlassStyleConfig.DEFAULT_CARD.refractionPercent)

    var cardGlassOpacity: Int
        set(value) {
            config.edit().putInt("card_glass_opacity", value.coerceIn(0, 100)).apply()
            notifyGlassSettingsChanged()
        }
        get() = config.getInt("card_glass_opacity", GlassStyleConfig.DEFAULT_CARD.opacityPercent)

    var cardGlassShine: Int
        set(value) {
            config.edit().putInt("card_glass_shine", value.coerceIn(0, 100)).apply()
            notifyGlassSettingsChanged()
        }
        get() = config.getInt("card_glass_shine", GlassStyleConfig.DEFAULT_CARD.shinePercent)

    var cardGlassGrain: Int
        set(value) {
            config.edit().putInt("card_glass_grain", value.coerceIn(0, 100)).apply()
            notifyGlassSettingsChanged()
        }
        get() = config.getInt("card_glass_grain", GlassStyleConfig.DEFAULT_CARD.grainPercent)

    var cardGlassRoundedEnds: Boolean
        set(value) {
            config.edit().putBoolean("card_glass_rounded_ends", value).apply()
            notifyGlassSettingsChanged()
        }
        get() = config.getBoolean("card_glass_rounded_ends", GlassStyleConfig.DEFAULT_CARD.roundedEnds)

    val cardGlassConfig: GlassStyleConfig
        get() = GlassStyleConfig(
            blurPercent = cardGlassBlur,
            readabilityPercent = cardGlassReadability,
            refractionPercent = cardGlassRefraction,
            opacityPercent = cardGlassOpacity,
            shinePercent = cardGlassShine,
            grainPercent = cardGlassGrain,
            roundedEnds = cardGlassRoundedEnds,
            cornerRadiusDp = GlassStyleConfig.DEFAULT_CARD.cornerRadiusDp
        )

    // Favorites (used by the locations screen)
    val favoriteLocationIds: Set<String>
        get() = config.getStringSet("favorite_location_ids", emptySet())?.toSet() ?: emptySet()

    fun setLocationFavorite(formattedId: String, favorite: Boolean) {
        val current = favoriteLocationIds.toMutableSet()
        if (favorite) current.add(formattedId) else current.remove(formattedId)
        config.edit().putStringSet("favorite_location_ids", current).apply()
    }

    private fun notifyGlassSettingsChanged() {
        EventBus
            .instance
            .with(GlassSettingsChangedMessage::class.java)
            .postValue(GlassSettingsChangedMessage())
    }

    private fun notifySettingsChanged() {
        EventBus
            .instance
            .with(SettingsChangedMessage::class.java)
            .postValue(SettingsChangedMessage())
    }
}
