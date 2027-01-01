package dev.twotechy.inknest.data.source.books

import dev.twotechy.inknest.data.source.books.impl.SafBookDataSource
import dev.twotechy.inknest.data.source.formats.BookMetadataProbeResult
import dev.twotechy.inknest.data.source.probe.ProbeIssue
import dev.twotechy.inknest.data.source.probe.ProbeRead
import dev.twotechy.inknest.data.source.probe.readCapability
import dev.twotechy.inknest.data.source.saf.fingerprint
import dev.twotechy.inknest.model.ReadingItem
import dev.twotechy.inknest.model.ReadingSourceConfig
import dev.twotechy.inknest.model.ReadingStatus
import java.util.UUID
import kotlin.math.roundToInt

internal class BookMetadataReader(
    private val books: SafBookDataSource,
    private val covers: FileBookCoverStore,
    private val previous: suspend (ReadingSourceConfig, String) -> BookMetadata?,
) {
    suspend fun readReadingMetadata(
        config: ReadingSourceConfig,
        book: ResolvedBook,
        item: ReadingItem,
    ): ReadingMetadataResult {
        val sidecar = (readCapability { books.sidecar(book) }.result as? ProbeRead.Success)?.value
        val metadata = readBookMetadata(config, book, item)
        return ReadingMetadataResult(
            item.copy(
                title = metadata.title,
                description = metadata.description,
                series = metadata.series,
                seriesIndex = metadata.seriesIndex,
                author = metadata.author,
                coverUri = metadata.coverUri,
                progress = sidecar?.percent?.let { (it * 100).roundToInt() },
                status = readingStatus(sidecar?.status),
                currentPage = sidecar?.currentPage,
                totalPages = sidecar?.totalPages,
            ),
            metadata,
        )
    }

    suspend fun readMetadata(
        config: ReadingSourceConfig,
        book: ResolvedBook,
        item: ReadingItem,
    ): ReadingMetadataResult {
        val metadata = readBookMetadata(config, book, item)
        return ReadingMetadataResult(
            item.copy(
                title = metadata.title,
                description = metadata.description,
                series = metadata.series,
                seriesIndex = metadata.seriesIndex,
                author = metadata.author,
                coverUri = metadata.coverUri,
            ),
            metadata,
        )
    }

    private suspend fun readBookMetadata(
        config: ReadingSourceConfig,
        book: ResolvedBook,
        item: ReadingItem,
    ): BookMetadata {
        val fingerprint = book.document.fingerprint()
        val old = previous(config, item.id.path)
        if (canReuse(old, fingerprint)) return checkNotNull(old)
        val key = covers.key(config, item.id.path, fingerprint ?: UUID.randomUUID().toString())
        var cover: String? = null
        val result = readCapability {
            books.metadata(book) { bytes -> cover = covers.write(key, bytes) }
        }.result
        checkMetadataSource(result)
        val parsed = (result as? ProbeRead.Success)?.value
        if (parsed == null && sameFingerprint(old, fingerprint)) {
            val retained = checkNotNull(old)
            return retained.copy(coverUri = retained.coverUri.takeIf { covers.exists(it) })
        }
        return BookMetadata(
            fingerprint = fingerprint.takeIf { parsed != null },
            title = parsed?.title ?: item.title,
            author = parsed?.author,
            coverUri = cover,
            description = parsed?.description,
            series = parsed?.series,
            seriesIndex = parsed?.seriesIndex,
        )
    }

    private fun checkMetadataSource(result: ProbeRead<BookMetadataProbeResult>) {
        if (result !is ProbeRead.Failed) return
        if (result.issue in setOf(ProbeIssue.ProviderError, ProbeIssue.PermissionLost)) {
            throw java.io.IOException("Book metadata source unavailable: ${result.issue}")
        }
    }

    private fun sameFingerprint(old: BookMetadata?, fingerprint: String?): Boolean {
        if (fingerprint == null) return false
        return old?.fingerprint == fingerprint
    }

    private suspend fun canReuse(old: BookMetadata?, fingerprint: String?): Boolean {
        if (old == null) return false
        if (fingerprint == null) return false
        if (old.fingerprint != fingerprint) return false
        return covers.exists(old.coverUri)
    }
}

private fun readingStatus(status: String?): ReadingStatus = when (status) {
    "reading" -> ReadingStatus.Reading
    "complete" -> ReadingStatus.Finished
    "abandoned" -> ReadingStatus.Abandoned
    else -> ReadingStatus.Unknown
}
