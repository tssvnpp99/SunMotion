package cat.narezany.patcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cat.narezany.patcher.data.Installed
import cat.narezany.patcher.data.Prefs
import cat.narezany.patcher.data.Release
import cat.narezany.patcher.data.Standing
import cat.narezany.patcher.work.Engine

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModWorkspaceScreen(id: String, back: () -> Unit, details: () -> Unit) {
    val words = LocalWords.current
    val context = LocalContext.current
    val catalog by Shelf.catalog.collectAsStateWithLifecycle()
    val looked by Shelf.looked.collectAsStateWithLifecycle()
    val prefs by Prefs.of(context).now.collectAsStateWithLifecycle()
    val state by Engine.state.collectAsStateWithLifecycle()
    val mod = catalog?.mods?.firstOrNull { it.id == id }
    if (mod == null) return
    val standing = remember(mod, looked, prefs.beta) { Standing.of(context, mod, prefs.beta) }
    val release = standing.latest
    var tab by remember { mutableStateOf(WorkspaceTab.OVERVIEW) }
    var progress by remember { mutableFloatStateOf(0.38f) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(mod.name, maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = back) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = words.back)
                    }
                },
                actions = {
                    IconButton(onClick = details) {
                        Icon(Icons.Rounded.Info, contentDescription = words.whatsNew)
                    }
                },
            )
        },
    ) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            WorkspaceTabs(tab = tab, select = { tab = it })
            when (tab) {
                WorkspaceTab.OVERVIEW -> OverviewPanel(
                    modName = mod.name,
                    standing = standing,
                    release = release,
                    state = state,
                    progress = progress,
                    start = { release?.let { Engine.start(context, mod, it) } },
                    open = { Launch.open(context, mod.packageName) },
                    retry = { release?.let { Engine.cancel(); Engine.start(context, mod, it) } },
                )
                WorkspaceTab.CHANGES -> ChangesPanel(release?.notes?.let { words.pick(it) }.orEmpty())
                WorkspaceTab.HELP -> HelpPanel()
            }
        }
    }
}

private enum class WorkspaceTab { OVERVIEW, CHANGES, HELP }

@Composable
private fun WorkspaceTabs(tab: WorkspaceTab, select: (WorkspaceTab) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        WorkspaceTab.entries.forEach { item ->
            val selected = item == tab
            val label = when (item) {
                WorkspaceTab.OVERVIEW -> "Обзор"
                WorkspaceTab.CHANGES -> "Изменения"
                WorkspaceTab.HELP -> "Подсказки"
            }
            Text(
                label,
                modifier = Modifier.weight(1f).clip(CircleShape)
                    .background(if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                    .clickableRow { select(item) }.padding(vertical = 10.dp),
                color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelLarge,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}

@Composable
private fun OverviewPanel(
    modName: String,
    standing: Standing,
    release: Release?,
    state: Engine.State,
    progress: Float,
    start: () -> Unit,
    open: () -> Unit,
    retry: () -> Unit,
) {
    val words = LocalWords.current
    val context = LocalContext.current
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(words.workflowTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        Text(standingText(words, standing), color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
                Text(words.workflowText, color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }

        Card(
            Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (state) {
                    is Engine.State.Working -> {
                        Text(words.stage(state.stage), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        if (state.of > 0) {
                            LinearProgressIndicator(
                                progress = { (state.done.toFloat() / state.of).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                        OutlinedButton(onClick = { Engine.cancel() }) { Text(words.cancel) }
                    }
                    is Engine.State.Ready -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text(words.readyTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        }
                        Button(onClick = { Launch.install(context, state.apk) }) { Text(words.installNow) }
                    }
                    is Engine.State.Failed -> {
                        Text(words.troubleOther, style = MaterialTheme.typography.titleMedium)
                        Button(onClick = retry) { Text(words.retry) }
                    }
                    else -> {
                        if (standing.installed is Installed.Ours && !standing.outdated) {
                            Button(onClick = open, Modifier.fillMaxWidth()) {
                                Icon(Icons.Rounded.OpenInNew, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(words.open)
                            }
                            FilledTonalButton(onClick = start, Modifier.fillMaxWidth()) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(words.reinstall)
                            }
                        } else {
                            Button(onClick = start, modifier = Modifier.fillMaxWidth(), enabled = release != null) {
                                Icon(Icons.Rounded.Download, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(if (standing.installed is Installed.Ours) words.update else words.install)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChangesPanel(notes: String) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(LocalWords.current.whatsNew, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Text(notes.ifEmpty { LocalWords.current.noRelease }, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun HelpPanel() {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(LocalWords.current.workflowTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Text(LocalWords.current.workflowText)
            Text(LocalWords.current.removeOriginalText, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
