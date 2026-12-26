package io.github.secnewt.weather.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.secnewt.ui.NewtPromptLine

/**
 * The bar across the top of every screen but the first-run one: ← back (on Places and
 * Settings), the title, and a ⋮ menu. It grows with the text, so nothing is cut off at 200%.
 * [onTitle] makes the title a button (the place name ▾ opens Places).
 */
@Composable
fun TopBar(
    title: String,
    command: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    onTitle: (() -> Unit)? = null,
    titleAction: String? = null,
    menu: List<MenuItem> = emptyList(),
) {
    // The app draws edge to edge, so the bar keeps itself clear of the status bar and camera.
    Column(modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))) {
        // In the terminal look each screen opens with its own terminal line (none in the clean one).
        NewtPromptLine("weather", command, title = null, modifier = Modifier.padding(horizontal = 16.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 4.dp),
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack, modifier = Modifier.size(56.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", modifier = Modifier.size(28.dp))
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 56.dp)
                    .then(if (onTitle != null) Modifier.clickable(role = Role.Button, onClickLabel = titleAction, onClick = onTitle) else Modifier)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Text(
                    title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f, fill = false).semantics { heading() },
                )
                if (onTitle != null) Icon(Icons.Filled.ArrowDropDown, contentDescription = null, modifier = Modifier.size(32.dp))
            }
            if (menu.isNotEmpty()) OverflowMenu(menu)
        }
    }
}

/** One item in the ⋮ menu. */
data class MenuItem(val label: String, val onClick: () -> Unit)

@Composable
private fun OverflowMenu(items: List<MenuItem>) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }, modifier = Modifier.size(56.dp)) {
            Icon(Icons.Filled.MoreVert, contentDescription = "More options", modifier = Modifier.size(28.dp))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            items.forEach { item ->
                DropdownMenuItem(
                    text = { Text(item.label, style = MaterialTheme.typography.titleMedium) },
                    onClick = {
                        open = false
                        item.onClick()
                    },
                    modifier = Modifier.heightIn(min = 56.dp),
                )
            }
        }
    }
}
