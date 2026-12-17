package dev.twotechy.inknest.data.source.icons

import dev.twotechy.inknest.data.source.io.SourceLimitExceededException
import java.io.IOException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserException

internal class IconPackParser(
    private val drawableValue: (XmlPullParser) -> String?,
    private val drawableAvailable: (String) -> Boolean,
    private val packages: Set<String>? = null,
) {
    private val available = mutableMapOf<String, Boolean>()

    suspend fun readMappings(parser: XmlPullParser): Map<String, String> = buildMap {
        readItems(parser) {
            val component = normalizeComponent(parser.getAttributeValue(null, "component"))
                ?: return@readItems
            val drawable = drawableName(parser) ?: return@readItems
            putIfAbsent(component, drawable)
        }
    }

    suspend fun readNames(parser: XmlPullParser): List<String> = buildSet {
        readItems(parser) {
            drawableName(parser)?.let(::add)
        }
    }.toList()

    suspend fun pickerNames(parser: XmlPullParser, publish: (List<String>) -> Unit): List<String> {
        val names = linkedSetOf<String>()
        readItems(parser) {
            val name = drawableName(parser) ?: return@readItems
            if (names.size >= MAX_PICKER_NAMES) throw SourceLimitExceededException()
            if (names.add(name) && shouldPublish(names.size)) {
                publish(names.toList())
            }
        }
        return names.toList()
    }

    private fun shouldPublish(size: Int) = size == 48 || size == 256 || size % 2048 == 0

    private fun drawableName(parser: XmlPullParser): String? {
        val value = drawableValue(parser)?.trim() ?: return null
        val name = value.removePrefix("@drawable/").removePrefix("@mipmap/")
        if (!validDrawableName(name)) return null
        return name.takeIf { available.getOrPut(it) { drawableAvailable(it) } }
    }

    private fun validDrawableName(name: String) =
        name.length in 1..MAX_DRAWABLE_LENGTH && DRAWABLE_NAME.matches(name)

    private suspend inline fun readItems(parser: XmlPullParser, onItem: () -> Unit) {
        val coroutine = currentCoroutineContext()
        repeat(MAX_XML_EVENTS) {
            coroutine.ensureActive()
            val token = nextToken(parser)
            if (token == XmlPullParser.END_DOCUMENT) return
            if (token == XmlPullParser.START_TAG && isCatalogItem(parser)) onItem()
        }
        throw SourceLimitExceededException()
    }

    private fun nextToken(parser: XmlPullParser): Int = try {
        parser.nextToken().also {
            if (it == XmlPullParser.DOCDECL) throw IOException("Icon pack DTDs are unsupported")
        }
    } catch (error: XmlPullParserException) {
        throw IOException("Invalid icon pack XML", error)
    }

    private fun isCatalogItem(parser: XmlPullParser): Boolean {
        if (parser.depth > MAX_XML_DEPTH) throw SourceLimitExceededException()
        if (parser.attributeCount > MAX_XML_ATTRIBUTES) throw SourceLimitExceededException()
        return parser.depth == 2 && parser.name == "item"
    }

    private fun normalizeComponent(value: String?): String? {
        val raw = value?.trim()?.takeIf { it.length in 1..MAX_COMPONENT_LENGTH } ?: return null
        val component = raw.removeSurrounding("ComponentInfo{", "}")
        // Skip unrelated activities before validating class names or resolving APK resources.
        if (packages != null && component.substringBefore('/') !in packages) return null
        val parts = component.split('/', limit = 2)
        if (parts.size != 2) return null
        val (packageName, activity) = parts
        val activityName = when {
            activity.startsWith('.') -> packageName + activity
            activity.isNotEmpty() && '.' !in activity -> "$packageName.$activity"
            else -> activity
        }
        return "$packageName/$activityName".takeIf {
            packageName.isQualifiedName() && activityName.isQualifiedName()
        }
    }

    private fun String.isQualifiedName(): Boolean = split('.').all { segment ->
        segment.isNotEmpty() && Character.isJavaIdentifierStart(segment.first()) &&
            segment.all { Character.isJavaIdentifierPart(it) }
    }

    private companion object {
        const val MAX_PICKER_NAMES = 50_000
        const val MAX_XML_EVENTS = 200_000
        const val MAX_XML_DEPTH = 32
        const val MAX_XML_ATTRIBUTES = 32
        const val MAX_COMPONENT_LENGTH = 512
        const val MAX_DRAWABLE_LENGTH = 256
        val DRAWABLE_NAME = Regex("[a-z0-9_]+")
    }
}
