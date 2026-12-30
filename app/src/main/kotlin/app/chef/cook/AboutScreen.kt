package app.chef.cook

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

const val PROMISE = "No account. No subscription.\nCompletely offline."

/** Work by others that is inside the app, with the file that holds its licence. */
enum class Notice(val title: String, val about: String, val file: String) {
    MODEL("Photo model", "LFM2.5-VL-450M by Liquid AI, LFM Open License", "vision-LICENSE.txt"),
    RUNTIME("Model runtime", "LiteRT-LM by Google and the libraries inside it", "litert-NOTICES.txt"),
    LIBRARIES("Android libraries", "AndroidX, Compose, Kotlin and LiteRT-LM, Apache License 2.0", "apache-LICENSE.txt"),
    FONTS("Typefaces", "Gabarito and Figtree, SIL Open Font License", "fonts-LICENSE.txt"),
}

@Composable
fun AboutScreen(onBack: () -> Unit, onNotice: (Notice) -> Unit) {
    val context = LocalContext.current
    val version = remember { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
    StatusBarIcons()
    Scaffold { insets ->
        LazyColumn(Modifier.fillMaxSize().padding(top = insets.calculateTopPadding()), contentPadding = PaddingValues(top = 8.dp, bottom = insets.calculateBottomPadding() + 28.dp)) {
            item {
                Column(Modifier.padding(horizontal = 20.dp)) {
                    RoundButton(Glyph.BACK, "Back", onClick = onBack)
                    Text("About Chef", Modifier.padding(top = 16.dp).semantics { heading() }, style = MaterialTheme.typography.displayMedium)
                    Note("Version $version", Modifier.padding(top = 6.dp))
                    Heading(PROMISE, Modifier.padding(top = 28.dp, bottom = 6.dp))
                    Text("Chef has no way to go online. Your photos and your list of ingredients never leave this phone.", style = MaterialTheme.typography.bodyLarge)
                    Heading("Check before you eat", Modifier.padding(top = 28.dp, bottom = 6.dp))
                    Text(
                        "The photo model makes mistakes, and recipes don't list allergens. If you have an allergy, read the packets. " +
                            "Times are a guide: make sure meat, fish and eggs are cooked through.",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Heading("Made with", Modifier.padding(top = 28.dp, bottom = 4.dp))
                }
            }
            items(Notice.entries) { notice ->
                Row(
                    Modifier.fillMaxWidth().clickable(role = Role.Button) { onNotice(notice) }.padding(horizontal = 20.dp, vertical = 12.dp),
                    Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(notice.title, style = MaterialTheme.typography.titleMedium)
                        Text(notice.about, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Glyph.NEXT, size = 20.dp, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
fun NoticeScreen(notice: Notice, onBack: () -> Unit) {
    val context = LocalContext.current
    // Some of these run to tens of thousands of lines, so only the visible ones are laid out.
    val lines by produceState(emptyList<String>(), notice) {
        value = withContext(Dispatchers.IO) { context.assets.open(notice.file).bufferedReader().use { it.readLines() } }
    }
    StatusBarIcons()
    Scaffold { insets ->
        LazyColumn(Modifier.fillMaxSize().padding(top = insets.calculateTopPadding()), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = insets.calculateBottomPadding() + 28.dp)) {
            item {
                RoundButton(Glyph.BACK, "Back", onClick = onBack)
                Text(notice.title, Modifier.padding(top = 16.dp, bottom = 14.dp).semantics { heading() }, style = MaterialTheme.typography.headlineLarge)
            }
            items(lines) { Text(it.trim(), style = MaterialTheme.typography.bodySmall) }
        }
    }
}
