package io.github.secnewt.weather.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import io.github.secnewt.test.newtScreenshot
import io.github.secnewt.ui.NewtLook
import io.github.secnewt.ui.NewtLookTheme
import io.github.secnewt.weather.data.Coordinates
import io.github.secnewt.weather.data.Fixtures
import io.github.secnewt.weather.data.Location
import io.github.secnewt.weather.data.PlaceFinder
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.ZoneId

/** Screenshots (light, dark, 200% text) and accessibility checks for every screen. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = RobolectricDeviceQualifiers.Pixel7)
class ScreensTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val zone = ZoneId.of("America/Chicago")

    private fun weather(
        dark: Boolean,
        name: String,
        fontScale: Float = 1f,
        alerts: Boolean = true,
        evening: Boolean = false,
        ice: Boolean = false,
        ask: Boolean = false,
        blocked: Boolean = false,
    ) =
        composeRule.newtScreenshot(
            name,
            dark = dark,
            fontScale = fontScale,
            theme = { d, c -> io.github.secnewt.ui.NewtTheme(darkTheme = d, palette = if (ice) io.github.secnewt.ui.NewtPalette.BLACK_ICE else io.github.secnewt.ui.NewtPalette.TOKYO, content = c) },
        ) { WeatherNow(alerts = alerts, evening = evening, ask = ask, blocked = blocked) }

    /** Black ICE: the colors Newt Home shares with `ice on`. */
    @Test
    fun weatherIce() = weather(dark = true, name = "weather-ice-dark", ice = true)

    @Test
    fun weatherIceLargeText() = weather(dark = true, name = "weather-ice-200pct", fontScale = 2f, ice = true)

    @Test
    fun weatherDark() {
        weather(dark = true, name = "weather-dark")
        // The Now card reads as one sentence to a screen reader, so that's what is checked.
        composeRule.onNodeWithContentDescription("Now 82 degrees, mostly sunny. High 90.").assertIsDisplayed()
        composeRule.onNodeWithText("Flood Warning").assertIsDisplayed()
    }

    @Test
    fun weatherLight() = weather(dark = false, name = "weather-light")

    @Test
    fun weatherLargeText() = weather(dark = true, name = "weather-200pct", fontScale = 2f)

    /**
     * Long day names at 200% text. On a real phone "Tuesday" broke into "Tuesda / y" because the
     * High/Low column squeezed the name; now High/Low moves under the name instead.
     */
    @Test
    fun weatherLongDayNamesLargeText() {
        val names = listOf("This Afternoon", "Wednesday", "New Year's Day", "Thursday", "Saturday", "Wednesday", "Thursday")
        val base = Fixtures.forecast(alerts = false)
        var day = 0
        val periods = base.periods.map { if (it.isDaytime) it.copy(name = names[day++ % names.size]) else it }
        composeRule.newtScreenshot("weather-long-days-200pct", dark = true, fontScale = 2f) {
            WeatherScreen(
                forecast = base.copy(periods = periods),
                now = Fixtures.NOON,
                zone = zone,
                refreshing = false,
                status = null,
                warningAlertsOn = true,
                notificationsBlocked = false,
                askWarningAlerts = false,
                onRefresh = {},
                onWarningAlertsChange = {},
                onNotificationSettings = {},
                onPlaces = {},
                onSettings = {},
            )
        }
        composeRule.onNodeWithContentDescription("New Year's Day:", substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun weatherEveningShowsTheLow() {
        weather(dark = true, name = "weather-evening", alerts = false, evening = true)
        // The Now card (not today's row, which also says it) ends with tonight's low.
        composeRule.onNode(hasContentDescription("Now ", substring = true) and hasContentDescription("Low 75.", substring = true))
            .assertIsDisplayed()
    }

    @Test
    fun placeFirstTimeDark() = composeRule.newtScreenshot("place-dark", dark = true) {
        PlaceScreen(PlaceSearch(), onSearch = {}, onPick = {}, onTyped = {})
    }

    @Test
    fun placeChoicesLight() {
        composeRule.newtScreenshot("place-choices-light", dark = false) {
            PlaceScreen(PlaceSearch(choices = springfields), onSearch = {}, onPick = {}, onTyped = {})
        }
        composeRule.onNodeWithText("Which one?").assertIsDisplayed()
        composeRule.onNodeWithText("Springfield, IL").assertIsDisplayed()
    }

    @Test
    fun placeUnknownLargeText() = composeRule.newtScreenshot("place-error-200pct", dark = true, fontScale = 2f) {
        PlaceScreen(PlaceSearch(error = PlaceFinder.unknownCity("Gotham")), onSearch = {}, onPick = {}, onTyped = {})
    }

    @Test
    fun placeSearchSendsWhatWasTyped() {
        var searched: String? = null
        composeRule.setContent {
            io.github.secnewt.ui.NewtTheme(darkTheme = true) {
                PlaceScreen(PlaceSearch(), onSearch = { searched = it }, onPick = {}, onTyped = {})
            }
        }
        composeRule.onNodeWithText("City or ZIP code").performTextInput("Paris, TX")
        composeRule.onNodeWithText("Show the forecast").performClick()
        org.junit.Assert.assertEquals("Paris, TX", searched)
    }

    private val paris = Location("Paris, TX", null, Coordinates("33.67", "-95.55"))
    private val springfields = listOf("IL" to "39.79", "MA" to "42.12", "MO" to "37.19")
        .map { (state, lat) -> Location("Springfield, $state", null, Coordinates(lat, "-90")) }

    @androidx.compose.runtime.Composable
    private fun Places(
        locations: List<Location> = listOf(Fixtures.OKC),
        active: Location = Fixtures.OKC,
        adding: Boolean = false,
        search: PlaceSearch = PlaceSearch(),
        onShow: (Location) -> Unit = {},
        onRemove: (Location) -> Unit = {},
    ) = PlacesScreen(
        locations = locations, active = active, adding = adding, search = search, onBack = {},
        onShow = onShow, onRemove = onRemove, onAdd = {}, onSearch = {}, onPick = {}, onTyped = {},
    )

    @Test
    fun placesOneDark() {
        composeRule.newtScreenshot("places-one-dark", dark = true) { Places() }
        composeRule.onNodeWithText("Oklahoma City, OK").assertIsDisplayed()
        // The place showing has a check mark, and says so to a screen reader.
        composeRule.onNode(androidx.compose.ui.test.hasStateDescription("Showing")).assertIsDisplayed()
        // The only place can't be removed: there'd be nothing to show.
        composeRule.onNodeWithContentDescription("Remove", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Add a place").assertExists()
    }

    @Test
    fun placesTwoLight() = composeRule.newtScreenshot("places-two-light", dark = false) {
        Places(locations = listOf(Fixtures.OKC, paris))
    }

    @Test
    fun placesTwoLargeText() = composeRule.newtScreenshot("places-two-200pct", dark = true, fontScale = 2f) {
        Places(locations = listOf(Fixtures.OKC, paris))
    }

    @Test
    fun placesAddingDark() = composeRule.newtScreenshot("places-adding-dark", dark = true) {
        Places(adding = true, search = PlaceSearch(error = PlaceFinder.UNKNOWN_ZIP))
    }

    @Test
    fun placesTapToShowAndRemove() {
        var shown: Location? = null
        var removed: Location? = null
        composeRule.setContent {
            io.github.secnewt.ui.NewtTheme(darkTheme = true) {
                Places(locations = listOf(Fixtures.OKC, paris), onShow = { shown = it }, onRemove = { removed = it })
            }
        }
        composeRule.onNodeWithText("Paris, TX").performClick()
        org.junit.Assert.assertEquals(paris, shown)
        // Each Remove names its place, so no two read out the same.
        composeRule.onNodeWithContentDescription("Remove Oklahoma City, OK · ZIP 73102").performClick()
        org.junit.Assert.assertEquals(Fixtures.OKC, removed)
        composeRule.onNodeWithContentDescription("Remove Paris, TX").assertExists()
    }

    @Test
    fun warningsOffDark() {
        composeRule.newtScreenshot("warnings-off-dark", dark = true) { WarningAlertsCard(on = false, blocked = false, onChange = {}, onOpenSettings = {}) }
        composeRule.onNodeWithText("Warning alerts").assertIsOff()
    }

    @Test
    fun warningsOnLight() {
        composeRule.newtScreenshot("warnings-on-light", dark = false) { WarningAlertsCard(on = true, blocked = false, onChange = {}, onOpenSettings = {}) }
        composeRule.onNodeWithText("Warning alerts").assertIsOn()
    }

    @Test
    fun warningsOffLargeText() =
        composeRule.newtScreenshot("warnings-off-200pct", dark = true, fontScale = 2f) { WarningAlertsCard(on = false, blocked = false, onChange = {}, onOpenSettings = {}) }

    // The terminal look, as when Newt Home is set to `look terminal`.
    @Test
    fun terminalWeatherDark() = composeRule.newtScreenshot("terminal-weather-dark", dark = true) {
        NewtLookTheme(NewtLook.TERMINAL) { WeatherNow() }
    }

    @Test
    fun terminalWeatherLight() = composeRule.newtScreenshot("terminal-weather-light", dark = false) {
        NewtLookTheme(NewtLook.TERMINAL) { WeatherNow() }
    }

    @Test
    fun terminalWeatherLargeText() = composeRule.newtScreenshot("terminal-weather-200pct", dark = true, fontScale = 2f) {
        NewtLookTheme(NewtLook.TERMINAL) { WeatherNow() }
    }

    @Test
    fun terminalPlaceDark() = composeRule.newtScreenshot("terminal-place-dark", dark = true) {
        NewtLookTheme(NewtLook.TERMINAL) { PlaceScreen(PlaceSearch(), onSearch = {}, onPick = {}, onTyped = {}) }
    }

    @androidx.compose.runtime.Composable
    private fun WeatherNow(
        alerts: Boolean = true,
        evening: Boolean = false,
        ask: Boolean = false,
        blocked: Boolean = false,
        onWarningAlertsChange: (Boolean) -> Unit = {},
        onPlaces: () -> Unit = {},
        onSettings: () -> Unit = {},
        onRefresh: () -> Unit = {},
    ) = WeatherScreen(
        forecast = Fixtures.forecast(alerts),
        now = if (evening) Fixtures.EVENING else Fixtures.NOON,
        zone = zone,
        refreshing = false,
        status = null,
        warningAlertsOn = blocked,
        notificationsBlocked = blocked,
        askWarningAlerts = ask,
        onRefresh = onRefresh,
        onWarningAlertsChange = onWarningAlertsChange,
        onNotificationSettings = {},
        onPlaces = onPlaces,
        onSettings = onSettings,
    )

    @Test
    fun loadingFailedDark() = composeRule.newtScreenshot("loading-failed-dark", dark = true) {
        LoadingScreen(
            placeName = "Paris, TX",
            status = "Couldn't reach the National Weather Service.",
            refreshing = false,
            onRetry = {},
            onPlaces = {},
            onSettings = {},
        )
    }

    @Test
    fun warningAlertsSwitchFlips() {
        var changed: Boolean? = null
        composeRule.setContent { io.github.secnewt.ui.NewtTheme(darkTheme = true) { WarningAlertsCard(on = false, blocked = false, onChange = { changed = it }, onOpenSettings = {}) } }
        composeRule.onNodeWithText("Warning alerts").performClick()
        org.junit.Assert.assertEquals(true, changed)
    }

    @Test
    fun warningAlertsOnButBlockedSaysSoAndOffersAFix() {
        var opened = 0
        composeRule.newtScreenshot("warnings-blocked-dark", dark = true) {
            WarningAlertsCard(on = true, blocked = true, onChange = {}, onOpenSettings = { opened++ })
        }
        composeRule.onNodeWithText("Android has notifications off for Newt Weather").assertExists()
        composeRule.onNodeWithText("Fix in settings").performClick()
        org.junit.Assert.assertEquals(1, opened)
    }

    @Test
    fun settingsDark() {
        composeRule.newtScreenshot("settings-dark", dark = true) { Settings() }
        composeRule.onNodeWithText("Warning alerts").assertIsOff()
        composeRule.onNodeWithContentDescription("Back").assertExists()
    }

    @Test
    fun settingsLargeText() = composeRule.newtScreenshot("settings-200pct", dark = true, fontScale = 2f) { Settings() }

    @androidx.compose.runtime.Composable
    private fun Settings() = SettingsScreen(
        warningAlertsOn = false,
        notificationsBlocked = false,
        onBack = {},
        onWarningAlertsChange = {},
        onNotificationSettings = {},
    )

    /** The switch is in Settings now: the forecast has no switch, only the ⋮ menu's way there. */
    @Test
    fun forecastHasNoSwitchButMenuLeadsToPlacesAndSettings() {
        var places = 0
        var settings = 0
        var refreshed = 0
        composeRule.setContent {
            io.github.secnewt.ui.NewtTheme(darkTheme = true) {
                WeatherNow(onPlaces = { places++ }, onSettings = { settings++ }, onRefresh = { refreshed++ })
            }
        }
        composeRule.onNodeWithText("Warning alerts").assertDoesNotExist()
        composeRule.onNodeWithText("Oklahoma City, OK").performClick()
        composeRule.onNodeWithContentDescription("More options").performClick()
        composeRule.onNodeWithText("Update now").performClick()
        composeRule.onNodeWithContentDescription("More options").performClick()
        composeRule.onNodeWithText("Settings").performClick()
        org.junit.Assert.assertEquals(1, places)
        org.junit.Assert.assertEquals(1, settings)
        org.junit.Assert.assertEquals(1, refreshed)
    }

    @Test
    fun forecastAsksOnceAfterTheAlerts() {
        var chosen: Boolean? = null
        composeRule.newtScreenshot("warnings-ask-dark", dark = true) { WeatherNow(ask = true, onWarningAlertsChange = { chosen = it }) }
        // Alerts come first: the ask never pushes a warning down.
        val alert = composeRule.onNodeWithText("Flood Warning").fetchSemanticsNode().boundsInRoot
        val ask = composeRule.onNodeWithText("Turn on warning alerts").fetchSemanticsNode().boundsInRoot
        org.junit.Assert.assertTrue(ask.top > alert.bottom)
        composeRule.onNodeWithText("Turn on warning alerts").performClick()
        org.junit.Assert.assertEquals(true, chosen)
    }

    @Test
    fun forecastSaysWhenWarningsCantGetThrough() {
        weather(dark = true, name = "weather-blocked-dark", blocked = true)
        composeRule.onNodeWithText("Android has notifications off for Newt Weather").assertExists()
        composeRule.onNodeWithText("Fix in settings").assertExists()
    }
}
