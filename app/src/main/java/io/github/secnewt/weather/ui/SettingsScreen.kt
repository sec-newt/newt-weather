package io.github.secnewt.weather.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.secnewt.ui.NewtSettingsCard
import io.github.secnewt.ui.NewtSwitchRow
import io.github.secnewt.ui.NewtTone
import io.github.secnewt.ui.NewtValueRow
import io.github.secnewt.ui.color
import io.github.secnewt.ui.newtContainerColor

/** Settings: the Warning alerts switch, and where the forecast comes from. */
@Composable
fun SettingsScreen(
    warningAlertsOn: Boolean,
    notificationsBlocked: Boolean,
    onBack: () -> Unit,
    onWarningAlertsChange: (Boolean) -> Unit,
    onNotificationSettings: () -> Unit,
) {
    Scaffold(
        containerColor = newtContainerColor(),
        topBar = { TopBar("Settings", command = "config", onBack = onBack) },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            WarningAlertsCard(warningAlertsOn, notificationsBlocked, onWarningAlertsChange, onNotificationSettings)
            NewtSettingsCard("Privacy", icon = Icons.Filled.Lock) {
                Column(Modifier.padding(14.dp)) { PrivacyNote() }
            }
        }
    }
}

/**
 * The Warning alerts setting: one ON/OFF row. Before it's on and allowed, the hint says Android
 * will ask, so the reason is there at the moment it asks. If Android blocks notifications while
 * it's on, it says so and offers the fix, rather than pretending warnings will arrive.
 */
@Composable
fun WarningAlertsCard(on: Boolean, blocked: Boolean, onChange: (Boolean) -> Unit, onOpenSettings: () -> Unit) {
    NewtSettingsCard("Severe weather", icon = Icons.Filled.Notifications) {
        NewtSwitchRow(
            "Warning alerts",
            checked = on,
            onCheckedChange = onChange,
            hint = if (on) "Tornado · storm · flood · freeze" else "Tornado · storm · flood · freeze. Android asks first",
        )
        if (on && blocked) NotificationsOff(onOpenSettings)
    }
}

/** Said wherever it matters: Warning alerts are on, but Android won't let them through. */
@Composable
fun NotificationsOff(onOpenSettings: () -> Unit) {
    Text(
        "Android has notifications off for Newt Weather",
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.Bold,
        color = NewtTone.Danger.color(),
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
    )
    NewtValueRow("Fix in settings", null, onClick = onOpenSettings, tone = NewtTone.Danger)
}
