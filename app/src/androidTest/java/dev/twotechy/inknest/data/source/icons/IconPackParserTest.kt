package dev.twotechy.inknest.data.source.icons

import java.io.IOException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory

class IconPackParserTest {
    private val parser = IconPackParser(
        drawableValue = { it.getAttributeValue(null, "drawable") },
        drawableAvailable = { it in setOf("reader", "books", "alternate") },
    )

    @Test fun parsesAvailableStaticMappingsForNormalizedComponents() = runBlocking {
        val xml = """
            <resources>
              <item component="ComponentInfo{dev.read/.Main}" drawable="@drawable/reader" />
              <item component="dev.read/dev.read.Main" drawable="alternate" />
              <item component="dev.read/Books" drawable="@mipmap/books" />
              <item component="dev.read/.Missing" drawable="missing" />
              <item component="dev.read/." drawable="reader" />
              <item component="dev.read/" drawable="reader" />
              <item component="dev.read/.Foreign" drawable="@other:drawable/reader" />
              <calendar component="dev.read/.Calendar" drawable="reader" />
              <iconback img1="reader" />
            </resources>
        """.trimIndent()

        assertEquals(
            mapOf("dev.read/dev.read.Main" to "reader", "dev.read/dev.read.Books" to "books"),
            parser.readMappings(xmlParser(xml)),
        )
    }

    @Test fun listsUniqueAvailableDrawablesInCatalogOrder() = runBlocking {
        val xml = """
            <resources>
              <category title="Reading" />
              <item drawable="books" />
              <item drawable="missing" />
              <item drawable="reader" />
              <item drawable="@drawable/books" />
            </resources>
        """.trimIndent()

        assertEquals(listOf("books", "reader"), parser.readNames(xmlParser(xml)))
    }

    @Test fun skipsUninstalledPackagesBeforeResolvingDrawables() = runBlocking {
        val resolved = mutableListOf<String>()
        val filtered = IconPackParser(
            drawableValue = { it.getAttributeValue(null, "drawable") },
            drawableAvailable = { resolved.add(it) },
            packages = setOf("dev.read"),
        )
        val xml = """
            <resources>
                <item component="dev.other/.Main" drawable="unused"/>
                <item component="ComponentInfo{dev.read/.Main}" drawable="reader"/>
            </resources>
        """.trimIndent()
        assertEquals(
            mapOf("dev.read/dev.read.Main" to "reader"),
            filtered.readMappings(xmlParser(xml)),
        )
        assertEquals(listOf("reader"), resolved)
    }

    @Test fun rejectsDtdAndExcessiveNesting() {
        val documents = listOf(
            "<!DOCTYPE resources [<!ENTITY name 'reader'>]><resources />",
            "<resources>${"<group>".repeat(33)}${"</group>".repeat(33)}</resources>",
        )

        documents.forEach { xml ->
            assertThrows(IOException::class.java) {
                runBlocking { parser.readMappings(xmlParser(xml)) }
            }
        }
    }

    private fun xmlParser(xml: String): XmlPullParser =
        XmlPullParserFactory.newInstance().newPullParser().apply {
            setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL, false)
            setInput(xml.reader())
        }
}
