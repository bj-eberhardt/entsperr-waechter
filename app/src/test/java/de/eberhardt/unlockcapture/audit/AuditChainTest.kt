package de.eberhardt.unlockcapture.audit

import java.util.Base64
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AuditChainTest {
    private val mac = AuditMac { payload ->
        val hmac = Mac.getInstance("HmacSHA256")
        hmac.init(SecretKeySpec("audit-test-key".toByteArray(), "HmacSHA256"))
        Base64.getEncoder().encodeToString(hmac.doFinal(payload))
    }

    @Test
    fun parsesValidJsonLine() {
        val result = parseAuditLine(
            lineNo = 3,
            raw = "{\"ts\":123,\"type\":\"UNLOCK\",\"msg\":\"\",\"meta\":\"{}\",\"prev\":\"\",\"mac\":\"abc\"}",
        )

        assertEquals(
            AuditLineParsing.Parsed(
                AuditLine(3, 123L, "UNLOCK", "", "{}", "", "abc"),
            ),
            result,
        )
    }

    @Test
    fun rejectsInvalidJson() {
        assertEquals(
            AuditLineParsing.Invalid(7, "Invalid JSON"),
            parseAuditLine(7, "not-json"),
        )
    }

    @Test
    fun `accepts a valid chain`() {
        val rebuilt = rebuildAuditChain(records(), mac)

        val result = verifyAuditChain(rebuilt.toLines(), mac)

        assertEquals(AuditChainVerification.Valid(rebuilt), result)
    }

    @Test
    fun `rejects missing required fields`() {
        val result = verifyAuditChain(
            listOf(
                AuditLine(
                    lineNo = 4,
                    ts = null,
                    type = "UNLOCK",
                    msg = "",
                    metaJson = "{}",
                    prev = "",
                    mac = "mac",
                ),
            ),
            mac,
        )

        assertEquals(AuditChainVerification.Tampered(emptyList(), 4, "Missing fields"), result)
    }

    @Test
    fun `rejects a broken previous mac link`() {
        val lines = rebuildAuditChain(records(), mac).toLines().toMutableList()
        lines[1] = lines[1].copy(prev = "wrong-prev")

        val result = verifyAuditChain(lines, mac)

        assertTrue(result is AuditChainVerification.Tampered)
        assertEquals(2, (result as AuditChainVerification.Tampered).atLine)
        assertEquals("Broken chain", result.reason)
        assertEquals(1, result.records.size)
    }

    @Test
    fun `rejects a mismatched mac`() {
        val lines = rebuildAuditChain(records(), mac).toLines().toMutableList()
        lines[0] = lines[0].copy(mac = "wrong-mac")

        val result = verifyAuditChain(lines, mac)

        assertEquals(AuditChainVerification.Tampered(emptyList(), 1, "MAC mismatch"), result)
    }

    @Test
    fun `rebuild starts a retained chain from an empty previous mac`() {
        val retained = records()
        val rebuilt = rebuildAuditChain(retained, mac)

        val expectedFirstPayload = canonicalAuditPayload(
            ts = retained.first().ts,
            type = retained.first().type,
            msg = retained.first().msg,
            metaJson = retained.first().metaJson,
            prev = "",
        )

        assertEquals(mac.calculate(expectedFirstPayload), rebuilt.first().mac)
        val expectedSecondPayload = canonicalAuditPayload(
            ts = rebuilt[1].ts,
            type = rebuilt[1].type,
            msg = rebuilt[1].msg,
            metaJson = rebuilt[1].metaJson,
            prev = rebuilt.first().mac,
        )
        assertEquals(mac.calculate(expectedSecondPayload), rebuilt[1].mac)
    }

    private fun records() = listOf(
        AuditRecord(1L, "UNLOCK", "", "{\"eventKey\":\"unlock_failed\"}", ""),
        AuditRecord(2L, "UNLOCK", "", "{\"eventKey\":\"unlock_success\"}", ""),
    )

    private fun List<AuditRecord>.toLines(): List<AuditLine> = mapIndexed { index, record ->
        AuditLine(
            lineNo = index + 1,
            ts = record.ts,
            type = record.type,
            msg = record.msg,
            metaJson = record.metaJson,
            prev = if (index == 0) "" else this[index - 1].mac,
            mac = record.mac,
        )
    }

}
