package de.eberhardt.unlockcapture.audit

internal const val MAX_AUDIT_RECORDS = 10

internal fun <T> retainLatestAuditRecords(
    records: List<T>,
    maxRecords: Int = MAX_AUDIT_RECORDS,
): List<T> {
    require(maxRecords >= 0) { "maxRecords must not be negative" }
    return records.takeLast(maxRecords)
}
