package de.eberhardt.unlockcapture.audit

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class AuditRetentionTest {
    private data class TestRecord(
        val id: Int,
        val timestampMs: Long,
    )

    @Test
    fun `uses a maximum of ten records`() {
        assertEquals(10, MAX_AUDIT_RECORDS)
    }

    @Test
    fun `returns an empty list when no records exist`() {
        assertEquals(emptyList<String>(), retainLatestAuditRecords(emptyList<String>()))
    }

    @Test
    fun `keeps all records when fewer than the maximum exist`() {
        assertEquals(
            listOf("first", "second"),
            retainLatestAuditRecords(listOf("first", "second")),
        )
    }

    @Test
    fun `keeps all records when exactly the maximum exist`() {
        val records = (1..MAX_AUDIT_RECORDS).map { "record-$it" }

        assertEquals(records, retainLatestAuditRecords(records))
    }

    @Test
    fun `keeps the last appended records regardless of their timestamps`() {
        val records = (1..12).map { id ->
            TestRecord(id = id, timestampMs = 12_000L - id * 1_000L)
        }

        assertEquals(
            (3..12).toList(),
            retainLatestAuditRecords(records).map { it.id },
        )
    }

    @Test
    fun `can reserve space for a new record`() {
        val records = (1..10).map { "record-$it" }

        assertEquals(
            (2..10).map { "record-$it" },
            retainLatestAuditRecords(records, maxRecords = MAX_AUDIT_RECORDS - 1),
        )
    }

    @Test
    fun `returns no records when the requested capacity is zero`() {
        assertEquals(emptyList<String>(), retainLatestAuditRecords(listOf("record"), maxRecords = 0))
    }

    @Test
    fun `rejects a negative capacity`() {
        assertThrows(IllegalArgumentException::class.java) {
            retainLatestAuditRecords(listOf("record"), maxRecords = -1)
        }
    }
}
