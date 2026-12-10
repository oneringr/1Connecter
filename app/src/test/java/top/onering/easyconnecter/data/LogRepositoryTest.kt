package top.onering.easyconnecter.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LogRepositoryTest {
    @Test
    fun evictsOlderEntriesWithoutChangingPreviousSnapshotsOrResettingCounters() {
        val logs = LogRepository()
        logs.add(NETWORK_ABNORMAL_LOG)
        repeat(999) { logs.add(NETWORK_NORMAL_LOG) }
        val before = logs.state.value

        repeat(2) { logs.add(NETWORK_NORMAL_LOG) }

        val after = logs.state.value
        assertEquals(1_000, before.entries.size)
        assertTrue(before.entries.first().endsWith(NETWORK_ABNORMAL_LOG))
        assertEquals(1_000, after.entries.size)
        assertTrue(after.entries.all { it.endsWith(NETWORK_NORMAL_LOG) })
        assertEquals(1_002L, after.sequence)
        assertEquals(1_001, after.consecutiveNormalChecks)
        assertEquals(1L, after.networkFailureCount)
    }
}
