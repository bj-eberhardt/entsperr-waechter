package de.eberhardt.unlockcapture.integrity

import android.content.Context
import org.json.JSONObject
import java.io.File
import java.io.IOException

class IntegrityStore private constructor(
    private val fileOverride: File?,
    private val testOnly: Boolean,
) {
    constructor() : this(fileOverride = null, testOnly = false)

    internal constructor(file: File) : this(fileOverride = file, testOnly = true)

    companion object {
        private const val FILE_NAME = "integrity.jsonl"
    }

    data class Record(
        val uri: String,
        val sha256: String,
        val sizeBytes: Long,
        val tsMs: Long,
    )

    private val lock = Any()

    fun upsert(
        context: Context,
        record: Record,
    ) {
        val appContext = context.applicationContext
        val file = fileFor(appContext)
        synchronized(lock) {
            val map = loadAllLocked(file).toMutableMap()
            map[record.uri] = record
            writeAllLocked(file, map.values.sortedBy { it.tsMs })
        }
    }

    fun get(
        context: Context,
        uri: String,
    ): Record? {
        val appContext = context.applicationContext
        val file = fileFor(appContext)
        synchronized(lock) {
            return loadAllLocked(file)[uri]
        }
    }

    fun list(context: Context): List<Record> {
        val appContext = context.applicationContext
        val file = fileFor(appContext)
        synchronized(lock) {
            return loadAllLocked(file).values.sortedByDescending { it.tsMs }
        }
    }

    internal fun upsert(record: Record) {
        val file = testFile()
        synchronized(lock) {
            val map = loadAllLocked(file).toMutableMap()
            map[record.uri] = record
            writeAllLocked(file, map.values.sortedBy { it.tsMs })
        }
    }

    internal fun get(uri: String): Record? {
        synchronized(lock) {
            return loadAllLocked(testFile())[uri]
        }
    }

    internal fun list(): List<Record> {
        synchronized(lock) {
            return loadAllLocked(testFile()).values.sortedByDescending { it.tsMs }
        }
    }

    private fun fileFor(context: Context): File = fileOverride ?: File(context.filesDir, FILE_NAME)

    private fun testFile(): File = check(testOnly) { "Test file is not configured" }
        .let { checkNotNull(fileOverride) }

    private fun loadAllLocked(file: File): Map<String, Record> {
        if (!file.exists()) return emptyMap()
        val out = LinkedHashMap<String, Record>()
        file.forEachLine(Charsets.UTF_8) { line ->
            if (line.isBlank()) return@forEachLine
            val obj = runCatching { JSONObject(line) }.getOrNull() ?: return@forEachLine
            val uri = obj.optString("uri", "")
            val sha = obj.optString("sha256", "")
            val size = obj.optLong("sizeBytes", -1L)
            val ts = obj.optLong("tsMs", -1L)
            if (uri.isBlank() || sha.isBlank() || size < 0L || ts < 0L) return@forEachLine
            out[uri] = Record(uri = uri, sha256 = sha, sizeBytes = size, tsMs = ts)
        }
        return out
    }

    private fun writeAllLocked(
        file: File,
        records: List<Record>,
    ) {
        val tmp = File(file.parentFile, "${file.name}.tmp")
        val sb = StringBuilder()
        for (r in records) {
            val obj =
                JSONObject().apply {
                    put("uri", r.uri)
                    put("sha256", r.sha256)
                    put("sizeBytes", r.sizeBytes)
                    put("tsMs", r.tsMs)
                }
            sb.append(obj.toString()).append('\n')
        }
        tmp.writeText(sb.toString(), Charsets.UTF_8)
        if (file.exists() && !file.delete()) {
            throw IOException("Failed to delete ${file.name}")
        }
        if (!tmp.renameTo(file)) {
            throw IOException("Failed to replace ${file.name}")
        }
    }
}
