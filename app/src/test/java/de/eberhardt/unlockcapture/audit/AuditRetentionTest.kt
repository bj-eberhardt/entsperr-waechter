package de.eberhardt.unlockcapture.audit

import org.junit.Assert.assertEquals
import org.junit.Test

class AuditRetentionTest {
    @Test
    fun `keeps all records when fewer than the maximum exist`() {
        assertEquals(listOf("first", "second"), retainLatestAuditRecords(listOf("first", "second")))
    }

    @Test
    fun `keeps the ten newest records regardless of their age`() {
        val records = (1..12).map { "record-$it" }

        assertEquals(
            (3..12).map { "record-$it" },
            retainLatestAuditRecords(records),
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
}
