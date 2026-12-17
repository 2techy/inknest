package dev.twotechy.inknest.data.source.icons

import android.content.res.Resources
import android.content.res.XmlResourceParser
import dev.twotechy.inknest.data.source.io.copyBounded
import java.io.ByteArrayOutputStream
import java.io.FileNotFoundException
import java.io.IOException
import java.io.InputStream
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserException
import org.xmlpull.v1.XmlPullParserFactory

internal class IconPackResources(
    private val resources: Resources,
    private val packageName: String,
) {
    fun hasDrawable(name: String): Boolean = DRAWABLE_TYPES.any { identifier(name, it) != 0 }

    fun drawableValue(parser: XmlPullParser): String? {
        val resourceId = (parser as? XmlResourceParser)
            ?.getAttributeResourceValue(null, "drawable", 0) ?: 0
        if (resourceId == 0) return parser.getAttributeValue(null, "drawable")
        return try {
            if (resources.getResourcePackageName(resourceId) != packageName) return null
            if (resources.getResourceTypeName(resourceId) !in DRAWABLE_TYPES) return null
            resources.getResourceEntryName(resourceId)
        } catch (_: Resources.NotFoundException) {
            null
        }
    }

    suspend fun <T> readXml(name: String, parse: suspend (XmlPullParser) -> T): T? {
        val candidates = listOf<suspend () -> T?>(
            {
                val id = identifier(name, "xml")
                if (id == 0) null else resources.getXml(id).use { parse(it) }
            },
            {
                identifier(name, "raw").takeUnless { it == 0 }?.let { id ->
                    resources.openRawResource(id).use { parse(readTextXml(it)) }
                }
            },
            { openAsset(name)?.use { parse(readTextXml(it)) } },
        )
        var failure: IOException? = null
        for (read in candidates) {
            try {
                read()?.let { return it }
            } catch (error: IOException) {
                failure = error
            } catch (error: Resources.NotFoundException) {
                failure = IOException("Unable to open icon pack XML", error)
            }
        }
        failure?.let { throw it }
        return null
    }

    private fun openAsset(name: String): InputStream? = try {
        resources.assets.open("$name.xml")
    } catch (_: FileNotFoundException) {
        null
    }

    private suspend fun readTextXml(input: InputStream): XmlPullParser {
        val output = ByteArrayOutputStream()
        copyBounded(input, output, MAX_TEXT_XML_BYTES)
        return try {
            XmlPullParserFactory.newInstance().newPullParser().apply {
                setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
                setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL, false)
                setInput(output.toByteArray().inputStream(), null)
            }
        } catch (error: XmlPullParserException) {
            throw IOException("Unable to initialize icon pack XML parser", error)
        }
    }

    private fun identifier(name: String, type: String): Int =
        resources.getIdentifier("$packageName:$type/$name", null, null)

    private companion object {
        const val MAX_TEXT_XML_BYTES = 8L * 1024 * 1024
        val DRAWABLE_TYPES = setOf("drawable", "mipmap")
    }
}
