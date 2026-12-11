package pk.homigocare.core.ui

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pk.homigocare.core.design.HomigoColors
import pk.homigocare.core.l10n.HomigoStrings
import pk.homigocare.core.models.LanguageCode
import pk.homigocare.core.services.HomigoConsole
import pk.homigocare.core.services.HomigoLogEntry
import pk.homigocare.core.services.HomigoLogLevel
import pk.homigocare.core.utils.NativeDeviceActions

/**
 * Full-screen recoverable crash overlay shown if an uncaught exception occurs,
 * replacing silent crash-to-close exits.
 */
@Composable
fun HomigoCrashScreen(
    entry: HomigoLogEntry,
    lang: LanguageCode,
    onRetry: () -> Unit,
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HomigoColors.Bg)
            .statusBarsPadding()
            .padding(20.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Surface(
            color = HomigoColors.ErrorTint,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, HomigoColors.Error.copy(alpha = 0.4f)),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(16.dp),
            ) {
                Icon(Icons.Outlined.BugReport, contentDescription = null, tint = HomigoColors.Error)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Recoverable App Error",
                        style = MaterialTheme.typography.titleMedium,
                        color = HomigoColors.Error,
                    )
                    Text(
                        text = "Instead of closing silently, HOMIGO CARE captured this error for diagnostics.",
                        style = MaterialTheme.typography.bodySmall,
                        color = HomigoColors.Ink,
                    )
                }
            }
        }

        HomigoCard(backgroundColor = Color(0xFF0F1F24), borderColor = Color(0xFF20373F)) {
            Text(
                text = entry.toCopyText(),
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                color = Color(0xFFE7F6EC),
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            HomigoSecondaryButton(
                text = HomigoStrings.tr(lang, "copy_error"),
                icon = Icons.Outlined.ContentCopy,
                onClick = {
                    NativeDeviceActions.copyToClipboard(context, "homigo_crash", entry.toCopyText())
                    Toast.makeText(context, HomigoStrings.tr(lang, "copied"), Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.weight(1f),
            )
            HomigoPrimaryButton(
                text = HomigoStrings.tr(lang, "retry"),
                onClick = onRetry,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomigoConsoleOverlay(
    lang: LanguageCode,
    showFloatingPill: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val entries by HomigoConsole.entries.collectAsStateWithLifecycle()
    val panelOpen by HomigoConsole.panelOpen.collectAsStateWithLifecycle()
    val fatalError by HomigoConsole.fatalError.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var filter by remember { mutableStateOf<HomigoLogLevel?>(null) }

    if (fatalError != null) {
        HomigoCrashScreen(
            entry = fatalError!!,
            lang = lang,
            onRetry = { HomigoConsole.clearFatal() },
        )
        return
    }

    val errorCount = entries.count { it.level == HomigoLogLevel.ERROR }

    if (showFloatingPill) {
        Box(
            modifier = modifier
                .statusBarsPadding()
                .padding(top = 6.dp, end = 12.dp),
            contentAlignment = Alignment.TopEnd,
        ) {
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { HomigoConsole.openPanel() }
                    .testTag("console_pill"),
                color = if (errorCount > 0) HomigoColors.Error else Color(0xD90F1F24),
                shape = RoundedCornerShape(999.dp),
                shadowElevation = 4.dp,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Icon(
                        Icons.Outlined.Terminal,
                        contentDescription = HomigoStrings.tr(lang, "open_console"),
                        tint = Color.White,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (errorCount > 0) "Logs · $errorCount err" else "Logs (${entries.size})",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                }
            }
        }
    }

    if (panelOpen) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val filtered = if (filter == null) entries else entries.filter { it.level == filter }
        ModalBottomSheet(
            onDismissRequest = { HomigoConsole.closePanel() },
            sheetState = sheetState,
            containerColor = Color(0xFF0F1F24),
            contentColor = Color.White,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.Terminal, contentDescription = null, tint = HomigoColors.Aqua)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "HOMIGO Diagnostic Console (${filtered.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = {
                        NativeDeviceActions.copyToClipboard(
                            context,
                            "homigo_logs",
                            HomigoConsole.formatAll(filter),
                        )
                        Toast.makeText(context, HomigoStrings.tr(lang, "copied"), Toast.LENGTH_SHORT).show()
                    }) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy all logs", tint = HomigoColors.Aqua)
                    }
                    IconButton(onClick = { HomigoConsole.clear() }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Clear logs", tint = HomigoColors.Warning)
                    }
                    IconButton(onClick = { HomigoConsole.closePanel() }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close console", tint = Color.White)
                    }
                }

                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ConsoleFilterChip("All", filter == null) { filter = null }
                    ConsoleFilterChip("Errors", filter == HomigoLogLevel.ERROR) { filter = HomigoLogLevel.ERROR }
                    ConsoleFilterChip("Network", filter == HomigoLogLevel.NETWORK) { filter = HomigoLogLevel.NETWORK }
                    ConsoleFilterChip("Actions", filter == HomigoLogLevel.ACTION) { filter = HomigoLogLevel.ACTION }
                }

                Spacer(Modifier.height(10.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(380.dp),
                ) {
                    items(filtered, key = { it.id }) { item ->
                        val badgeColor = when (item.level) {
                            HomigoLogLevel.ERROR -> HomigoColors.Error
                            HomigoLogLevel.WARN -> HomigoColors.Warning
                            HomigoLogLevel.NETWORK -> HomigoColors.Aqua
                            HomigoLogLevel.ACTION -> HomigoColors.Success
                            HomigoLogLevel.INFO -> Color(0xFF8AA4AD)
                        }
                        Surface(
                            color = Color(0xFF172C33),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "${item.shortTime()} · ${item.level.name} · ${item.source}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = badgeColor,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = item.message,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                    color = Color.White,
                                )
                                if (!item.details.isNullOrBlank()) {
                                    Text(
                                        text = item.details,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                        color = Color(0xFFB5CDD4),
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun ConsoleFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick),
        color = if (selected) HomigoColors.Aqua else Color(0xFF1B333B),
        shape = RoundedCornerShape(999.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (selected) HomigoColors.Ink else Color.White,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}
