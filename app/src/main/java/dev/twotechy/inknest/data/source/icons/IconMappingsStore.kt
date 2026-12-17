package dev.twotechy.inknest.data.source.icons

import android.util.AtomicFile
import dev.twotechy.inknest.model.IconPack
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.IOException
import java.security.MessageDigest

// Disposable single-entry index. The repository serializes catalog reads on its IO path.
internal class IconMappingsStore(directory: File) {
    private val file = AtomicFile(File(directory, "icon-mappings-v1"))

    fun key(pack: IconPack, packages: Set<String>): ByteArray {
        val input = packages.sorted().joinToString("\n", "${pack.packageName}:${pack.version}\n")
        return MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
    }

    fun load(key: ByteArray): Map<String, String>? = try {
        DataInputStream(file.openRead().buffered()).use { input ->
            val stored = ByteArray(key.size)
            input.readFully(stored)
            if (!stored.contentEquals(key)) return null
            val size = input.readInt()
            if (size !in 0..MAX_ENTRIES) return null
            buildMap { repeat(size) { put(input.readUTF(), input.readUTF()) } }
        }
    } catch (_: IOException) {
        null
    }

    fun save(key: ByteArray, mappings: Map<String, String>) {
        if (mappings.size > MAX_ENTRIES) return
        var stream: java.io.FileOutputStream? = null
        try {
            stream = file.startWrite()
            val output = DataOutputStream(stream.buffered())
            output.write(key)
            output.writeInt(mappings.size)
            mappings.forEach { (component, name) ->
                output.writeUTF(component)
                output.writeUTF(name)
            }
            output.flush()
            file.finishWrite(stream)
        } catch (_: IOException) {
            // An unavailable cache must not prevent applying a successfully parsed pack.
            file.failWrite(stream)
        }
    }

    private companion object {
        const val MAX_ENTRIES = 4096
    }
}
