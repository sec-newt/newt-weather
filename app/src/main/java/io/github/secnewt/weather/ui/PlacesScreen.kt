package io.github.secnewt.weather.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import io.github.secnewt.ui.NewtSettingRow
import io.github.secnewt.ui.NewtSettingsCard
import io.github.secnewt.ui.NewtTone
import io.github.secnewt.ui.color
import io.github.secnewt.ui.newtContainerColor
import io.github.secnewt.weather.data.Location

/**
 * The saved places, a screen of their own. Tap a place to show its forecast; the one showing
 * has a check mark. Each has a 🗑 while there's more than one. "Add a place" (the floating
 * button) opens the City or ZIP box; ← closes it, and nothing changes until a place is picked.
 */
@Composable
fun PlacesScreen(
    locations: List<Location>,
    active: Location,
    adding: Boolean,
    search: PlaceSearch,
    onBack: () -> Unit,
    onShow: (Location) -> Unit,
    onRemove: (Location) -> Unit,
    onAdd: () -> Unit,
    onSearch: (String) -> Unit,
    onPick: (Location) -> Unit,
    onTyped: () -> Unit,
) {
    Scaffold(
        containerColor = newtContainerColor(),
        topBar = { TopBar(if (adding) "Add a place" else "Places", command = "places", onBack = onBack) },
        floatingActionButton = {
            if (!adding) {
                // Not ExtendedFloatingActionButton: its words don't reach a screen reader.
                FloatingActionButton(onClick = onAdd, modifier = Modifier.heightIn(min = 56.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Text("Add a place", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                // Room under the list, so the floating button never covers the last place.
                .padding(PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp)),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (adding) {
                PlaceEntry(search, saveLabel = "Add", onSearch = onSearch, onPick = onPick, onTyped = onTyped, onCancel = null)
            } else {
                PlaceList(locations, active, onBack, onShow, onRemove)
            }
        }
    }
}

@Composable
private fun PlaceList(locations: List<Location>, active: Location, onBack: () -> Unit, onShow: (Location) -> Unit, onRemove: (Location) -> Unit) {
    NewtSettingsCard("Saved places", icon = Icons.Filled.Place) {
        locations.forEach { place ->
            val showing = place.key == active.key
            val removable = locations.size > 1
            // Reads "Remove Paris, TX · ZIP 75460", so no two Remove buttons sound the same.
            val removeLabel = "Remove ${place.fullLabel}"
            NewtSettingRow(
                title = place.label,
                // The ZIP tells apart two places NOAA gives the same name.
                hint = place.zip?.let { "ZIP $it" },
                modifier = Modifier
                    // The place already showing just goes back to its forecast, as it is.
                    .clickable(role = Role.Button, onClickLabel = "Show the forecast") { if (showing) onBack() else onShow(place) }
                    .semantics {
                        if (showing) stateDescription = "Showing"
                    },
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (showing) Icon(Icons.Filled.Check, contentDescription = null, tint = NewtTone.Good.color(), modifier = Modifier.size(32.dp))
                        if (removable) {
                            IconButton(onClick = { onRemove(place) }, modifier = Modifier.size(56.dp)) {
                                Icon(Icons.Filled.Delete, contentDescription = removeLabel, modifier = Modifier.size(28.dp))
                            }
                        }
                    }
                },
            )
        }
    }
}
