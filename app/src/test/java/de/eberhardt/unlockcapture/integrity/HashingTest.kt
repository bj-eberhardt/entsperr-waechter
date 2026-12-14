package de.eberhardt.unlockcapture.integrity

import java.io.ByteArrayInputStream
import java.io.InputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HashingTest {
    private val hashing = Hashing()

    @Test
    fun `hashes empty input`() {
        assertEquals(
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
            hashing.sha256Hex(ByteArrayInputStream(byteArrayOf())),
        )
    }

    @Test
    fun `hashes known text`() {
        assertEquals(
            "2cf24dba5fb0a30e26e83b2ac5b9e29e1b161e5c1fa7425e73043362938b9824",
            hashing.sha256Hex(ByteArrayInputStream("hello".toByteArray())),
        )
    }

    @Test
    fun `hashes data larger than the internal buffer`() {
        val input = ByteArray(102_400) { it.toByte() }

        assertEquals(
            "27783e87963a4efb6829b531c9ba57b44f45797f6770bd637fbf0d807cbdbae0",
            hashing.sha256Hex(ByteArrayInputStream(input)),
        )
    }

    @Test
    fun `closes the input stream`() {
        val input = TrackingInputStream("content".toByteArray())

        hashing.sha256Hex(input)

        assertTrue(input.closed)
    }

    private class TrackingInputStream(data: ByteArray) : ByteArrayInputStream(data) {
        var closed = false

        override fun close() {
            closed = true
            super.close()
        }
    }
}
