package top.onering.easyconnecter.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

internal const val NETWORK_NORMAL_LOG = "✅ 网络正常"
internal const val NETWORK_ABNORMAL_LOG = "⚠️ 网络异常"

data class LogSnapshot(
    val entries: List<String> = emptyList(),
    val sequence: Long = 0,
    val consecutiveNormalChecks: Int = 0,
    val networkFailureCount: Long = 0,
)

class LogRepository : EventLogger {
    private val _state = MutableStateFlow(LogSnapshot())
    val state: StateFlow<LogSnapshot> = _state.asStateFlow()

    override fun add(message: String) {
        val entry = "[${TIME_FORMAT.format(LocalDateTime.now())}] $message"
        _state.update { current ->
            val sequence = current.sequence + 1
            val retained = current.entries.size.coerceAtMost(MAX_LOG_ENTRIES - 1)
            val entries = ArrayList<String>(retained + 1)
            for (index in current.entries.size - retained until current.entries.size) {
                entries.add(current.entries[index])
            }
            entries.add(entry)
            LogSnapshot(
                entries = entries,
                sequence = sequence,
                consecutiveNormalChecks = if (message == NETWORK_NORMAL_LOG) current.consecutiveNormalChecks + 1 else 0,
                networkFailureCount = current.networkFailureCount + if (message == NETWORK_ABNORMAL_LOG) 1 else 0,
            )
        }
    }

    fun snapshot(): List<String> = _state.value.entries

    private companion object {
        const val MAX_LOG_ENTRIES = 1_000
        val TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("MM-dd HH:mm:ss")
    }
}
