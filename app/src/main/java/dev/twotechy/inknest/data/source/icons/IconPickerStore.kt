package dev.twotechy.inknest.data.source.icons

import android.util.AtomicFile
import dev.twotechy.inknest.model.IconPack
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.IOException
import java.util.Locale
import java.util.UUID
import java.util.zip.CRC32
import java.util.zip.CheckedInputStream
import java.util.zip.CheckedOutputStream

// The picker serializes reads and writes. Store only validated names, never bitmap data.
internal class IconPickerStore(directory: File) {
    private val root = File(directory, "icon-picker-v1")

    private fun file(pack: IconPack) =
        File(root, UUID.nameUUIDFromBytes(pack.packageName.toByteArray()).toString())

    private fun key(pack: IconPack): String {
        val locale = Locale.getDefault().toLanguageTag()
        val identity = "${pack.packageName}:${pack.version}:$locale:${pack.label}"
        return UUID.nameUUIDFromBytes(identity.toByteArray()).toString()
    }

    fun read(pack: IconPack): List<String>? {
        val target = file(pack)
        if (target.length() !in 1L..MAX_BYTES) return null
        val names = try {
            AtomicFile(target).openRead().use { stream ->
                val crc = CRC32()
                val input = DataInputStream(CheckedInputStream(stream.buffered(), crc))
                decode(input, crc, key(pack))
            }
        } catch (_: IOException) {
            null
        }
        if (names != null) target.setLastModified(System.currentTimeMillis())
        return names
    }

    private fun decode(input: DataInputStream, crc: CRC32, expected: String): List<String>? {
        if (input.readUTF() != expected) return null
        val count = input.readInt()
        if (count !in 1..MAX_NAMES) return null
        val names = ArrayList<String>(count)
        repeat(count) {
            val name = input.readUTF()
            if (!valid(name)) return null
            names.add(name)
        }
        val checksum = crc.value
        return names.takeIf { input.readLong() == checksum && input.read() == -1 }
    }

    fun save(pack: IconPack, names: List<String>) {
        if (names.size !in 1..MAX_NAMES || names.any { !valid(it) }) return
        if (names.sumOf { it.length + 2 } + HEADER_BYTES > MAX_BYTES) return
        val target = file(pack)
        val atomic = AtomicFile(target)
        var stream: java.io.FileOutputStream? = null
        try {
            stream = atomic.startWrite()
            val crc = CRC32()
            val output = DataOutputStream(CheckedOutputStream(stream.buffered(), crc))
            output.writeUTF(key(pack))
            output.writeInt(names.size)
            names.forEach(output::writeUTF)
            output.writeLong(crc.value)
            output.flush()
            atomic.finishWrite(stream)
        } catch (_: IOException) {
            atomic.failWrite(stream)
            return
        }
        root.listFiles()?.filter { it != target }?.sortedByDescending { it.lastModified() }
            ?.drop(MAX_PACKS - 1)?.forEach { it.delete() }
    }

    private fun valid(name: String) = name.length in 1..256 &&
        name.all { it in 'a'..'z' || it in '0'..'9' || it == '_' }

    private companion object {
        const val MAX_PACKS = 4
        const val MAX_NAMES = 50_000
        const val MAX_BYTES = 2L * 1024 * 1024
        const val HEADER_BYTES = 38 + 4 + 8
    }
}
