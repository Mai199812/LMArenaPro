package com.nh.lmarenapro.data

import com.nh.lmarenapro.model.ConsoleLogEntry
import com.nh.lmarenapro.model.LogLevel
import com.nh.lmarenapro.model.LogSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicLong

class ConsoleRepository {

    private val idGenerator = AtomicLong(1L)
    private val _logs = MutableStateFlow<List<ConsoleLogEntry>>(emptyList())
    val logs: StateFlow<List<ConsoleLogEntry>> = _logs.asStateFlow()

    fun log(source: LogSource, level: LogLevel, message: String) {
        val clean = message.trim()
        if (clean.isEmpty()) return
        val entry = ConsoleLogEntry(
            id = idGenerator.getAndIncrement(),
            timestampMs = System.currentTimeMillis(),
            source = source,
            level = level,
            message = clean
        )
        _logs.update { current ->
            val updated = current + entry
            if (updated.size > MAX_ENTRIES) {
                updated.takeLast(MAX_ENTRIES)
            } else {
                updated
            }
        }
    }

    fun logApp(message: String, level: LogLevel = LogLevel.INFO) {
        log(LogSource.APP, level, message)
    }

    fun logScript(message: String, level: LogLevel = LogLevel.INFO) {
        log(LogSource.SCRIPT, level, message)
    }

    fun logNetwork(message: String, level: LogLevel = LogLevel.INFO) {
        log(LogSource.NETWORK, level, message)
    }

    fun logError(message: String) {
        log(LogSource.ERROR, LogLevel.ERROR, message)
    }

    fun clear() {
        _logs.value = emptyList()
    }

    private companion object {
        const val MAX_ENTRIES = 500
    }
}
