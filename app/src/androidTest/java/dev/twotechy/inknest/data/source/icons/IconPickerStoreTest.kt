package dev.twotechy.inknest.data.source.icons

import dev.twotechy.inknest.model.IconPack
import java.io.RandomAccessFile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class IconPickerStoreTest {
    @get:Rule val directory = TemporaryFolder()
    private val pack = IconPack("dev.example", "Example", 1)
    private val names = listOf("reader", "library_2")

    @Test fun reopenedStoreRejectsUpdatesAndCorruption() {
        val store = IconPickerStore(directory.root)
        store.save(pack, names)
        assertEquals(names, IconPickerStore(directory.root).read(pack))
        assertNull(store.read(pack.copy(version = 2)))
        assertNull(store.read(pack.copy(label = "Updated")))
        val file = directory.root.walkTopDown().single { it.isFile }
        RandomAccessFile(file, "rw").use {
            it.seek(it.length() - 9)
            it.writeByte('3'.code)
        }
        assertNull(store.read(pack))
        store.save(pack, names)
        assertEquals(names, store.read(pack))
        file.writeBytes(byteArrayOf(1, 2))
        assertNull(store.read(pack))
    }

    @Test fun largeCatalogRoundTripsWithoutLoadingOtherPacks() {
        val store = IconPickerStore(directory.root)
        val large = List(20000) { "reader_icon_$it" }
        store.save(pack, large)
        assertEquals(large, IconPickerStore(directory.root).read(pack))
    }

    @Test fun boundsFilesAndRejectsInvalidNames() {
        val store = IconPickerStore(directory.root)
        store.save(pack, listOf("../bad"))
        assertNull(store.read(pack))
        repeat(6) { store.save(pack.copy(packageName = "pack$it"), names) }
        assertEquals(4, directory.root.walkTopDown().count { it.isFile })
        assertEquals(names, store.read(pack.copy(packageName = "pack5")))
    }
}
