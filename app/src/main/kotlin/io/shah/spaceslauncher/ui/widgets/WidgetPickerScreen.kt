package io.shah.spaceslauncher.ui.widgets

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import io.shah.spaceslauncher.ui.common.Form
import io.shah.spaceslauncher.ui.common.FormCard
import io.shah.spaceslauncher.ui.common.FormPage
import io.shah.spaceslauncher.ui.common.FormRow
import io.shah.spaceslauncher.ui.common.SectionTitle

/** One widget an installed app offers: [provider] is its flattened ComponentName. */
data class WidgetChoice(
    val provider: String,
    val label: String,
    val app: String,
    val cells: String,
    val startHeightDp: Int,
    /** The app's preview picture, loaded when the row shows; null for none. */
    val preview: (suspend () -> ImageBitmap?)? = null,
)

/** Every widget on the phone, grouped by app, with its preview and grid size. */
@Composable
fun WidgetPickerScreen(choices: List<WidgetChoice>, onPick: (WidgetChoice) -> Unit, onClose: () -> Unit) {
    val byApp = choices.groupBy { it.app }.toSortedMap(String.CASE_INSENSITIVE_ORDER)
    FormPage("Add a widget", onClose) {
        if (byApp.isEmpty()) item { FormCard { FormRow("No widgets on this phone", "Apps you install may add some") } }
        byApp.forEach { (app, list) ->
            item(key = app) {
                SectionTitle(app)
                FormCard {
                    list.sortedBy { it.label.lowercase() }.forEach { c ->
                        Column(Modifier.fillMaxWidth()) {
                            c.preview?.let { load ->
                                val img by produceState<ImageBitmap?>(null, c.provider) { value = runCatching { load() }.getOrNull() }
                                img?.let {
                                    Box(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp)) {
                                        Image(it, null, Modifier.heightIn(max = 110.dp).size(width = 280.dp, height = 110.dp), contentScale = ContentScale.Fit)
                                    }
                                }
                            }
                            FormRow(c.label, c.cells, onClick = { onPick(c) })
                        }
                    }
                }
            }
        }
        item { Text("Some widgets ask a question first; then they appear on this Space's home.", color = Form.Muted, modifier = Modifier.padding(16.dp)) }
    }
}
