package pk.homigocare.core.services

import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.atomic.AtomicInteger

enum class HomigoLogLevel { INFO, ACTION, NETWORK, WARN, ERROR }

data class HomigoLogEntry(
    val id: Int,
    val timestampMs: Long,
    val level: HomigoLogLevel,
    val source: String,
    val message: String,
    val details: String? = null,
    val stackTrace: String? = null,
) {
    fun formattedTimestamp(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return sdf.format(Date(timestampMs))
    }

    fun shortTime(): String {
        val sdf = SimpleDateFormat("HH:mm:ss", Locale.US)
        return sdf.format(Date(timestampMs))
    }

    fun toCopyText(): String = buildString {
        appendLine("[${formattedTimestamp()}] [${level.name}] [$source] $message")
        if (!details.isNullOrBlank()) {
            appendLine("Details: ${details.trim()}")
        }
        if (!stackTrace.isNullOrBlank()) {
            appendLine("StackTrace:\n${stackTrace.trim()}")
        }
    }.trimEnd()
}

/**
 * Shared in-app diagnostic console & crash buffer across Patient and Professional apps.
 * Retains up to 300 structured log entries and prevents silent crash-to-close failures.
 */
object HomigoConsole {
    private const val MAX_ENTRIES = 300
    private val nextId = AtomicInteger(1)
    private val lock = Any()

    private val _entries = MutableStateFlow<List<HomigoLogEntry>>(emptyList())
    val entries: StateFlow<List<HomigoLogEntry>> = _entries.asStateFlow()

    private val _panelOpen = MutableStateFlow(false)
    val panelOpen: StateFlow<Boolean> = _panelOpen.asStateFlow()

    private val _launcherVisible = MutableStateFlow(true)
    val launcherVisible: StateFlow<Boolean> = _launcherVisible.asStateFlow()

    private val _fatalError = MutableStateFlow<HomigoLogEntry?>(null)
    val fatalError: StateFlow<HomigoLogEntry?> = _fatalError.asStateFlow()

    fun log(
        level: HomigoLogLevel,
        source: String,
        message: String,
        details: String? = null,
        stackTrace: String? = null,
    ) {
        val entry = HomigoLogEntry(
            id = nextId.getAndIncrement(),
            timestampMs = System.currentTimeMillis(),
            level = level,
            source = source,
            message = message,
            details = details,
            stackTrace = stackTrace,
        )
        synchronized(lock) {
            _entries.value = (listOf(entry) + _entries.value).take(MAX_ENTRIES)
        }
        Log.d("HomigoConsole", "[${level.name}][$source] $message")
    }

    fun info(source: String, message: String, details: String? = null) =
        log(HomigoLogLevel.INFO, source, message, details = details)

    fun action(source: String, message: String, details: String? = null) =
        log(HomigoLogLevel.ACTION, source, message, details = details)

    fun network(source: String, message: String, details: String? = null) =
        log(HomigoLogLevel.NETWORK, source, message, details = details)

    fun warn(source: String, message: String, details: String? = null) =
        log(HomigoLogLevel.WARN, source, message, details = details)

    fun error(
        source: String,
        throwable: Throwable,
        details: String? = null,
    ) {
        log(
            level = HomigoLogLevel.ERROR,
            source = source,
            message = throwable.message?.takeIf { it.isNotBlank() } ?: throwable.toString(),
            details = details,
            stackTrace = throwable.stackTraceToString(),
        )
    }

    fun errorMessage(
        source: String,
        message: String,
        details: String? = null,
    ) {
        log(HomigoLogLevel.ERROR, source, message, details = details)
    }

    fun reportFatal(
        throwable: Throwable,
        source: String = "UncaughtException",
        details: String? = null,
    ) {
        val entry = HomigoLogEntry(
            id = nextId.getAndIncrement(),
            timestampMs = System.currentTimeMillis(),
            level = HomigoLogLevel.ERROR,
            source = source,
            message = throwable.message?.takeIf { it.isNotBlank() } ?: throwable.toString(),
            details = details,
            stackTrace = throwable.stackTraceToString(),
        )
        synchronized(lock) {
            _entries.value = (listOf(entry) + _entries.value).take(MAX_ENTRIES)
        }
        _fatalError.value = entry
        _launcherVisible.value = true
        Log.e("HomigoConsole", "[FATAL][$source] ${entry.message}", throwable)
    }

    fun openPanel() {
        _launcherVisible.value = true
        _panelOpen.value = true
    }

    fun closePanel() {
        _panelOpen.value = false
    }

    fun togglePanel() {
        _panelOpen.value = !_panelOpen.value
    }

    fun clearFatal() {
        _fatalError.value = null
    }

    fun clear() {
        synchronized(lock) {
            _entries.value = emptyList()
        }
        _fatalError.value = null
    }

    fun formatAll(filter: HomigoLogLevel? = null): String {
        val filtered = if (filter == null) _entries.value else _entries.value.filter { it.level == filter }
        if (filtered.isEmpty()) return "No logs recorded."
        return filtered.joinToString("\n---\n") { it.toCopyText() }
    }
}
