package de.eberhardt.unlockcapture.integrity

import java.io.File
import java.nio.file.Files
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IntegrityStoreTest {
    private val tempDirectory = Files.createTempDirectory("unlock-capture-integrity-test").toFile()
    private val file = File(tempDirectory, "integrity.jsonl")
    private val store = IntegrityStore(file)

    @After
    fun tearDown() {
        tempDirectory.deleteRecursively()
    }

    @Test
    fun `missing store is empty`() {
        assertEquals(emptyList<IntegrityStore.Record>(), store.list())
        assertNull(store.get("content://missing"))
    }

    @Test
    fun `upsert stores and retrieves a record`() {
        val record = record(uri = "content://one", timestamp = 100L)

        store.upsert(record)

        assertEquals(record, store.get(record.uri))
        assertEquals(listOf(record), store.list())
    }

    @Test
    fun `upsert replaces an existing record with the same uri`() {
        store.upsert(record(uri = "content://one", timestamp = 100L, sha256 = "old"))
        val updated = record(uri = "content://one", timestamp = 200L, sha256 = "new")

        store.upsert(updated)

        assertEquals(listOf(updated), store.list())
    }

    @Test
    fun `list returns records newest first`() {
        val older = record(uri = "content://old", timestamp = 100L)
        val newer = record(uri = "content://new", timestamp = 200L)

        store.upsert(newer)
        store.upsert(older)

        assertEquals(listOf(newer, older), store.list())
    }

    @Test
    fun `ignores malformed and invalid records`() {
        file.writeText(
            """
            {"uri":"content://valid","sha256":"abc","sizeBytes":3,"tsMs":100}
            not-json
            {"uri":"","sha256":"missing-uri","sizeBytes":3,"tsMs":101}
            {"uri":"content://negative","sha256":"bad-size","sizeBytes":-1,"tsMs":102}
            """.trimIndent() + "\n",
        )

        assertEquals(
            listOf(record(uri = "content://valid", timestamp = 100L, sha256 = "abc", sizeBytes = 3L)),
            store.list(),
        )
    }

    private fun record(
        uri: String,
        timestamp: Long,
        sha256: String = "hash",
        sizeBytes: Long = 42L,
    ) = IntegrityStore.Record(uri, sha256, sizeBytes, timestamp)
}
