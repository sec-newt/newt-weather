package io.github.secnewt.weather.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import io.github.secnewt.ui.CardTitle
import io.github.secnewt.ui.NewtButton
import io.github.secnewt.ui.NewtFonts
import io.github.secnewt.ui.NewtPrimaryButton
import io.github.secnewt.ui.NewtPromptLine
import io.github.secnewt.ui.NewtSettingsCard
import io.github.secnewt.ui.NewtTone
import io.github.secnewt.ui.color
import io.github.secnewt.ui.neonOutline
import io.github.secnewt.ui.newtContainerColor
import io.github.secnewt.ui.newtStripe
import io.github.secnewt.ui.terminalLook
import io.github.secnewt.weather.data.Alert
import io.github.secnewt.weather.data.Day
import io.github.secnewt.weather.data.Forecast
import io.github.secnewt.weather.data.HighLow
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId

/** The main screen: now, alerts, and the 7-day forecast. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeatherScreen(
    forecast: Forecast,
    now: OffsetDateTime,
    zone: ZoneId,
    refreshing: Boolean,
    status: String?,
    /** The Warning alerts switch, and whether Android is blocking the notifications it needs. */
    warningAlertsOn: Boolean,
    notificationsBlocked: Boolean,
    /** Warning alerts haven't been turned on or off yet: the screen asks, once. */
    askWarningAlerts: Boolean,
    onRefresh: () -> Unit,
    onWarningAlertsChange: (Boolean) -> Unit,
    onNotificationSettings: () -> Unit,
    onPlaces: () -> Unit,
    onSettings: () -> Unit,
) {
    // Terminal lines are only list items in the terminal look, so the clean look's spacing
    // stays exactly as it was.
    val terminal = terminalLook()
    // A new list for each place, so switching places starts at the top: its Now and alerts first.
    val list = key(forecast.location.key) { rememberLazyListState() }
    Scaffold(
        containerColor = newtContainerColor(),
        topBar = { ForecastTopBar(forecast.location.label, refreshing, onRefresh, onPlaces, onSettings) },
    ) { padding ->
        // Pulling down is a shortcut for ⋮ → Update now.
        PullToRefreshBox(isRefreshing = refreshing, onRefresh = onRefresh, modifier = Modifier.fillMaxSize().padding(padding)) {
            LazyColumn(
                state = list,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // How old the forecast is comes first, so an old one can't pass for current.
                item(key = "updated") { Updated(forecast, zone, status) }
                // Terminal lines above each section in the terminal look (nothing in the clean one).
                if (terminal) item { NewtPromptLine("weather", "now", title = null) }
                item { NowCard(forecast, now) }
                if (terminal && forecast.alerts.isNotEmpty()) item { NewtPromptLine("weather", "alerts", title = null) }
                items(forecast.alerts, key = { it.id }) { AlertRow(it) }
                // The switch lives in Settings. Here only: the one-time ask, or that warnings can't get through.
                if (askWarningAlerts) {
                    item(key = "warning-alerts") { AskWarningAlerts(onTurnOn = { onWarningAlertsChange(true) }, onNoThanks = { onWarningAlertsChange(false) }) }
                } else if (warningAlertsOn && notificationsBlocked) {
                    item(key = "warning-alerts") {
                        NewtSettingsCard("Severe weather", icon = Icons.Filled.Notifications) { NotificationsOff(onNotificationSettings) }
                    }
                }
                item { NewtPromptLine("weather", "forecast --7d", title = "Next 7 days") }
                item { ForecastCard(forecast.days(now)) }
            }
        }
    }
}

/** The place name ▾ (opens Places), and ⋮ with Update now, Places and Settings. */
@Composable
private fun ForecastTopBar(place: String, refreshing: Boolean, onRefresh: () -> Unit, onPlaces: () -> Unit, onSettings: () -> Unit) =
    TopBar(
        title = place,
        command = "weather",
        onTitle = onPlaces,
        titleAction = "Choose a place",
        menu = listOf(
            // Never greyed out (hard to read): a tap while updating does nothing.
            MenuItem(if (refreshing) "Updating…" else "Update now", onRefresh),
            MenuItem("Places", onPlaces),
            MenuItem("Settings", onSettings),
        ),
    )

/** Asked once, until it's answered: after that the switch is only in Settings. */
@Composable
private fun AskWarningAlerts(onTurnOn: () -> Unit, onNoThanks: () -> Unit) {
    NewtSettingsCard("Severe weather", icon = Icons.Filled.Notifications) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                "Get a notification when a tornado, storm, flood or freeze warning is issued here? Android asks first.",
                style = MaterialTheme.typography.bodyLarge,
            )
            NewtPrimaryButton("Turn on warning alerts", onClick = onTurnOn, modifier = Modifier.fillMaxWidth())
            NewtButton("No thanks", onClick = onNoThanks, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun NowCard(forecast: Forecast, now: OffsetDateTime) {
    val temp = forecast.currentTemperature(now)
    val condition = forecast.currentCondition(now)
    val description = forecast.currentDescription(now)
    val highLow = forecast.highLow(now)
    val isDaytime = forecast.currentIsDaytime(now)
    val spoken = buildString {
        append("Now ")
        append(temp?.let { "$it degrees" } ?: "temperature unknown")
        if (description.isNotEmpty()) append(", ${description.lowercase()}")
        append(".")
        highLow?.let { append(" ${highLowSpoken(it)}.") }
    }
    Card(
        border = neonOutline(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = spoken },
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            if (condition != null) WeatherIcon(condition, isDaytime, size = 72.dp, tint = MaterialTheme.colorScheme.primary)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = temp?.let { "$it°" } ?: "--°",
                    style = MaterialTheme.typography.displayMedium,
                    fontFamily = NewtFonts.Mono,
                    fontWeight = FontWeight.Bold,
                )
                if (description.isNotEmpty()) Text(description, style = MaterialTheme.typography.titleMedium)
                highLow?.let { HighLowLabel(it) }
            }
        }
    }
}

@Composable
private fun HighLowLabel(highLow: HighLow) {
    Text(
        text = highLowText(highLow),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = if (highLow.isHigh) TemperatureColors.high() else TemperatureColors.low(),
    )
}

/**
 * One alert as a one-line row: a colored stripe, an icon and the alert's name (red for a
 * Warning, blue for a Watch or advisory), and when it ends. Tap for what to do and the details.
 */
@Composable
private fun AlertRow(alert: Alert) {
    var open by rememberSaveable(alert.id) { mutableStateOf(false) }
    val tone = if (alert.isWarning) NewtTone.Danger else NewtTone.Info
    val color = tone.color()
    val shape = RoundedCornerShape(16.dp)
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .newtStripe(color)
            .clickable(role = Role.Button, onClickLabel = if (open) "Hide details" else "Show details") { open = !open }
            .heightIn(min = 64.dp)
            .padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(if (alert.isWarning) Icons.Filled.Warning else Icons.Filled.Info, contentDescription = null, tint = color, modifier = Modifier.size(28.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = alert.event,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = color,
                    modifier = Modifier.semantics { heading() },
                )
                alert.ends?.let { Text("until ${dayTimeText(it)}", style = MaterialTheme.typography.bodyLarge) }
            }
            Icon(
                if (open) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (open) {
            if (alert.instruction.isNotBlank()) {
                Text("What to do", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(alert.instruction, style = MaterialTheme.typography.bodyLarge)
            }
            Text(alert.description, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** The 7 days as one card of compact rows, so they fit on the first screen. */
@Composable
private fun ForecastCard(days: List<Day>) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(neonOutline(), shape),
    ) {
        days.forEachIndexed { index, day ->
            if (index > 0) HorizontalDivider(thickness = 2.dp, color = MaterialTheme.colorScheme.outlineVariant)
            DayCard(day)
        }
    }
}

@Composable
private fun DayCard(day: Day) {
    var open by rememberSaveable(day.name) { mutableStateOf(false) }
    val main = day.day ?: day.night ?: return
    val rain = listOfNotNull(day.day?.precipChance, day.night?.precipChance).maxOrNull()
    val spoken = buildString {
        append("${day.name}: ${main.shortForecast.lowercase()}.")
        day.day?.let { append(" High ${it.temperature}.") }
        day.night?.let { append(" Low ${it.temperature}.") }
        if (rain != null && rain > 0) append(" $rain percent chance of rain.")
    }
    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(role = Role.Button, onClickLabel = if (open) "Hide details" else "Show details") { open = !open }
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val highLows = listOfNotNull(
                day.day?.let { HighLow(it.temperature, isHigh = true) },
                day.night?.let { HighLow(it.temperature, isHigh = false) },
            )
            val rainText = if (rain != null && rain > 0) "$rain% chance of rain" else null
            BoxWithConstraints(Modifier.clearAndSetSemantics { contentDescription = spoken }) {
                // With big text, High/Low beside the name can squeeze it until words break
                // ("Tuesda / y"). Then High/Low goes under the name instead.
                val beside = fitsBesideHighLow(day.name, main.shortForecast, rainText, highLows, constraints.maxWidth)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(DAY_GAP)) {
                    WeatherIcon(main.condition, main.isDaytime, size = DAY_ICON, tint = MaterialTheme.colorScheme.primary)
                    Column(Modifier.weight(1f)) {
                        Text(day.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(main.shortForecast, style = MaterialTheme.typography.bodyMedium)
                        rainText?.let { Text(it, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold) }
                        if (!beside) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                highLows.forEach { HighLowLabel(it) }
                            }
                        }
                    }
                    if (beside) {
                        Column(horizontalAlignment = Alignment.End) {
                            highLows.forEach { HighLowLabel(it) }
                        }
                    }
                }
            }
            if (open) {
                listOfNotNull(day.day, day.night).forEach { period ->
                    Text(period.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(period.detailedForecast, style = MaterialTheme.typography.bodyLarge)
                    if (period.wind.isNotBlank()) Text("Wind: ${period.wind}", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

private val DAY_ICON = 34.dp
private val DAY_GAP = 12.dp

/**
 * True when every word of the day's name, forecast and rain line still fits on a line with the
 * High/Low column beside it, in [maxWidth] pixels. Words that don't fit would be broken mid-word.
 */
@Composable
private fun fitsBesideHighLow(name: String, forecast: String, rain: String?, highLows: List<HighLow>, maxWidth: Int): Boolean {
    val measurer = rememberTextMeasurer()
    val typography = MaterialTheme.typography
    val density = LocalDensity.current
    return remember(name, forecast, rain, highLows, maxWidth, typography, density) {
        fun widest(texts: List<String>, style: TextStyle) =
            texts.filter { it.isNotEmpty() }.maxOfOrNull { measurer.measure(it, style, softWrap = false).size.width } ?: 0
        val bold = FontWeight.Bold
        val words = maxOf(
            widest(name.split(' '), typography.titleLarge.copy(fontWeight = bold)),
            widest(forecast.split(' '), typography.bodyMedium),
            widest(rain.orEmpty().split(' '), typography.bodyMedium.copy(fontWeight = bold)),
        )
        val temps = widest(highLows.map(::highLowText), typography.titleMedium.copy(fontWeight = bold))
        val fixed = with(density) { (DAY_ICON + DAY_GAP * 2).roundToPx() }
        fixed + words + temps <= maxWidth
    }
}

/** "Updated 14:05 · National Weather Service", and why the last update failed, if it did. */
@Composable
private fun Updated(forecast: Forecast, zone: ZoneId, status: String?) {
    // Turns over at midnight, so a screen left open overnight adds the date to "Updated".
    val today by produceState(LocalDate.now(zone), zone) {
        while (true) {
            val next = LocalDate.now(zone).plusDays(1).atStartOfDay(zone)
            delay(Duration.between(java.time.ZonedDateTime.now(zone), next).toMillis() + 1_000)
            value = LocalDate.now(zone)
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            "Updated ${updatedText(forecast.fetchedAt.atZone(zone).toOffsetDateTime(), today)} · National Weather Service",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (status != null) Text(status, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.error)
    }
}

/**
 * Shown until a place's first forecast arrives, or if it can't. The place name ▾ opens Places,
 * so another place is one tap away.
 */
@Composable
fun LoadingScreen(
    placeName: String,
    status: String?,
    refreshing: Boolean,
    onRetry: () -> Unit,
    onPlaces: () -> Unit,
    onSettings: () -> Unit,
) {
    Scaffold(
        containerColor = newtContainerColor(),
        topBar = {
            TopBar(
                title = placeName,
                command = "weather",
                onTitle = onPlaces,
                titleAction = "Choose a place",
                menu = listOf(MenuItem("Places", onPlaces), MenuItem("Settings", onSettings)),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text(
                status ?: "Getting the forecast…",
                style = MaterialTheme.typography.bodyLarge,
                color = if (status != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onBackground,
            )
            Button(onClick = onRetry, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                Text(if (refreshing) "Updating…" else "Try again", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
