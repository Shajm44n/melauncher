package io.shah.spaceslauncher.ui.settings

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.shah.spaceslauncher.analytics.Event
import io.shah.spaceslauncher.ui.common.Form
import io.shah.spaceslauncher.ui.common.FormCard
import io.shah.spaceslauncher.ui.common.FormRow
import io.shah.spaceslauncher.ui.common.SectionTitle
import io.shah.spaceslauncher.ui.common.SwitchRow

/** The opt-in usage stats, as Settings shows them. [pending] is read when the list is opened. */
class Sharing(val on: Boolean, val configured: Boolean, val pending: () -> List<Event>, val setOn: (Boolean) -> Unit, val resetId: () -> Unit)

const val SHARING_DISCLOSURE =
    "If you turn this on, Spaces sends anonymous usage stats to its developer, so the next versions can focus on what people use.\n\n" +
        "Sent: which features and styles you use (for example “opened the app list in Spiral style”), how many Spaces and rules you have, " +
        "crash types, the app version and Android version, and a random ID that isn't linked to you, your account or your phone.\n\n" +
        "Never sent: which apps you have or open, names of your Spaces, contacts, notification text, what you type or search, " +
        "Wi-Fi or Bluetooth names, or your location.\n\n" +
        "Events go to PostHog (EU) about once a day. You can see them first, turn this off at any time (what's waiting is deleted), or reset the ID."

@Composable
fun UsageSharingSection(s: Sharing) {
    var disclosure by remember { mutableStateOf(false) }
    var showing by remember { mutableStateOf<List<Event>?>(null) }
    SectionTitle("Help improve Spaces")
    FormCard {
        SwitchRow("Share anonymous usage stats", s.on, "Which features get used. Never your apps, names or what you type.") { on ->
            // Play asks for a clear disclosure, and the user's yes, before anything is collected.
            if (on) disclosure = true else s.setOn(false)
        }
        if (s.on) {
            FormRow("See what's waiting to be sent", onClick = { showing = s.pending() })
            FormRow("Reset my analytics ID", "Starts a new random ID and deletes what's waiting", onClick = s.resetId)
        }
        if (!s.configured) FormRow("Sending isn't set up in this build", "Nothing leaves your phone", color = Form.Muted)
    }
    if (disclosure) {
        AlertDialog(
            onDismissRequest = { disclosure = false },
            title = { Text("Share anonymous usage stats?") },
            text = { Text(SHARING_DISCLOSURE) },
            confirmButton = { TextButton(onClick = { disclosure = false; s.setOn(true) }) { Text("Share") } },
            dismissButton = { TextButton(onClick = { disclosure = false }) { Text("Not now") } },
        )
    }
    showing?.let { list ->
        AlertDialog(
            onDismissRequest = { showing = null },
            title = { Text("Waiting to be sent") },
            text = {
                if (list.isEmpty()) Text("Nothing yet.")
                else LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    items(list) { e -> Text(describe(e), Modifier.padding(vertical = 4.dp)) }
                }
            },
            confirmButton = { TextButton(onClick = { showing = null }) { Text("Close") } },
        )
    }
}

fun describe(e: Event): String =
    if (e.props.isEmpty()) e.name else e.name + " · " + e.props.entries.joinToString(", ") { "${it.key}=${it.value}" }
