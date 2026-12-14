package de.eberhardt.unlockcapture.audit

import org.json.JSONObject
import java.nio.charset.StandardCharsets

internal data class AuditRecord(
    val ts: Long,
    val type: String,
    val msg: String,
    val metaJson: String,
    val mac: String,
)

internal data class AuditLine(
    val lineNo: Int,
    val ts: Long?,
    val type: String?,
    val msg: String?,
    val metaJson: String?,
    val prev: String?,
    val mac: String?,
)

internal fun interface AuditMac {
    fun calculate(payload: ByteArray): String
}

internal sealed interface AuditLineParsing {
    data class Parsed(
        val line: AuditLine,
    ) : AuditLineParsing

    data class Invalid(
        val lineNo: Int,
        val reason: String,
    ) : AuditLineParsing
}

internal sealed interface AuditChainVerification {
    data class Valid(
        val records: List<AuditRecord>,
    ) : AuditChainVerification

    data class Tampered(
        val records: List<AuditRecord>,
        val atLine: Int,
        val reason: String,
    ) : AuditChainVerification
}

private sealed interface AuditLineVerification {
    data class Valid(
        val record: AuditRecord,
    ) : AuditLineVerification

    data class Tampered(
        val lineNo: Int,
        val reason: String,
    ) : AuditLineVerification
}

internal fun canonicalAuditPayload(
    ts: Long,
    type: String,
    msg: String,
    metaJson: String,
    prev: String,
): ByteArray = "$ts|$type|$msg|$metaJson|$prev".toByteArray(StandardCharsets.UTF_8)

internal fun parseAuditLine(
    lineNo: Int,
    raw: String,
): AuditLineParsing {
    val obj = runCatching { JSONObject(raw) }.getOrNull()
        ?: return AuditLineParsing.Invalid(lineNo, "Invalid JSON")

    return AuditLineParsing.Parsed(
        AuditLine(
            lineNo = lineNo,
            ts = if (obj.has("ts")) obj.optLong("ts", -1L) else null,
            type = if (obj.has("type")) obj.optString("type") else null,
            msg = if (obj.has("msg")) obj.optString("msg") else null,
            metaJson = if (obj.has("meta")) obj.optString("meta") else null,
            prev = if (obj.has("prev")) obj.optString("prev") else null,
            mac = if (obj.has("mac")) obj.optString("mac") else null,
        ),
    )
}

internal fun verifyAuditChain(
    lines: List<AuditLine>,
    mac: AuditMac,
): AuditChainVerification {
    val records = mutableListOf<AuditRecord>()
    var expectedPrev = ""
    var tampered: AuditChainVerification.Tampered? = null

    for (line in lines) {
        if (tampered != null) break
        when (val verification = verifyAuditLine(line, expectedPrev, mac)) {
            is AuditLineVerification.Tampered -> {
                tampered = AuditChainVerification.Tampered(records, verification.lineNo, verification.reason)
            }

            is AuditLineVerification.Valid -> {
                records.add(verification.record)
                expectedPrev = verification.record.mac
            }
        }
    }

    return tampered ?: AuditChainVerification.Valid(records)
}

private fun verifyAuditLine(
    line: AuditLine,
    expectedPrev: String,
    mac: AuditMac,
): AuditLineVerification {
    val ts = line.ts
    val type = line.type
    val lineMac = line.mac
    return when {
        ts == null || ts <= 0L -> AuditLineVerification.Tampered(line.lineNo, "Missing fields")
        type.isNullOrBlank() || lineMac.isNullOrBlank() -> AuditLineVerification.Tampered(line.lineNo, "Missing fields")
        line.prev.orEmpty() != expectedPrev -> AuditLineVerification.Tampered(line.lineNo, "Broken chain")
        lineMac != mac.calculate(
            canonicalAuditPayload(
                ts = ts,
                type = type,
                msg = line.msg.orEmpty(),
                metaJson = line.metaJson ?: "{}",
                prev = line.prev.orEmpty(),
            ),
        ) -> AuditLineVerification.Tampered(line.lineNo, "MAC mismatch")
        else -> AuditLineVerification.Valid(
            AuditRecord(
                ts = ts,
                type = type,
                msg = line.msg.orEmpty(),
                metaJson = line.metaJson ?: "{}",
                mac = lineMac,
            ),
        )
    }
}

internal fun rebuildAuditChain(
    records: List<AuditRecord>,
    mac: AuditMac,
): List<AuditRecord> {
    val rebuilt = ArrayList<AuditRecord>(records.size)
    var previousMac = ""
    for (record in records) {
        val payload = canonicalAuditPayload(record.ts, record.type, record.msg, record.metaJson, previousMac)
        val rebuiltRecord = record.copy(mac = mac.calculate(payload))
        rebuilt.add(rebuiltRecord)
        previousMac = rebuiltRecord.mac
    }
    return rebuilt
}
