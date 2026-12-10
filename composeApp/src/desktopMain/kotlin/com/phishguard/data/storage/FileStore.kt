package com.phishguard.data.storage

import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Properties

/**
 * Windows preview storage: a properties file in %APPDATA%\PhishGuard (or ~/.phishguard
 * elsewhere). Written to a temp file first and then moved, so a crash can't leave half a file.
 */
class FileStore(private val file: File = defaultFile()) : KeyValueStore {
    private val props = Properties()

    init {
        if (file.exists()) runCatching { file.inputStream().use { props.load(it) } }
    }

    @Synchronized override fun get(key: String): String? = props.getProperty(key)
    @Synchronized override fun put(key: String, value: String) { props.setProperty(key, value); flush() }
    @Synchronized override fun remove(key: String) { props.remove(key); flush() }
    @Synchronized override fun clearAll() { props.clear(); flush() }
    override val location: String get() = file.absolutePath

    private fun flush() {
        file.parentFile?.mkdirs()
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.outputStream().use { props.store(it, "PhishGuard preview data (local only)") }
        try {
            Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        } catch (e: Exception) {
            Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
    }

    companion object {
        fun defaultFile(): File {
            val base = System.getenv("APPDATA")?.let { File(it, "PhishGuard") }
                ?: File(System.getProperty("user.home"), ".phishguard")
            return File(base, "data.properties")
        }
    }
}
