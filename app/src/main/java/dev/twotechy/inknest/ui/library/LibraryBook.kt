package dev.twotechy.inknest.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import dev.twotechy.inknest.R
import dev.twotechy.inknest.model.ReadingItem
import dev.twotechy.inknest.model.ReadingStatus
import dev.twotechy.inknest.ui.components.BookCover
import dev.twotechy.inknest.ui.theme.InkBorder
import dev.twotechy.inknest.ui.theme.InkLibraryTokens
import dev.twotechy.inknest.ui.theme.InkSpacing

@Composable
internal fun LibraryGridBook(
    book: ReadingItem,
    onClick: () -> Unit,
    onDetails: () -> Unit,
    inSeries: Boolean = false,
) {
    Column(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {
        }.bookActions(onClick, onDetails),
        verticalArrangement = Arrangement.spacedBy(InkSpacing.sm),
    ) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            LibraryBookCover(
                book,
                Modifier.widthIn(
                    max = InkLibraryTokens.maxCoverWidth,
                ).fillMaxWidth().aspectRatio(0.7f),
            )
        }
        LibraryBookDetails(book, inSeries)
    }
}

@Composable
internal fun LibraryListBook(
    book: ReadingItem,
    onClick: () -> Unit,
    onDetails: () -> Unit,
    inSeries: Boolean = false,
) {
    Column {
        Row(
            Modifier.fillMaxWidth().semantics(mergeDescendants = true) {
            }.bookActions(onClick, onDetails)
                .padding(vertical = InkSpacing.sm),
            horizontalArrangement = Arrangement.spacedBy(InkSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BookCover(
                book.coverUri,
                Modifier.width(InkLibraryTokens.listCoverWidth).aspectRatio(0.7f),
            )
            LibraryBookDetails(book, inSeries, Modifier.weight(1f), compact = false)
            LibraryProgressBadge(book)
        }
        HorizontalDivider(
            thickness = InkBorder.thin,
            color = MaterialTheme.colorScheme.outlineVariant,
        )
    }
}

@Composable
private fun LibraryBookCover(book: ReadingItem, modifier: Modifier = Modifier) {
    Box(modifier) {
        BookCover(book.coverUri, Modifier.fillMaxSize())
        LibraryProgressBadge(book, Modifier.align(Alignment.BottomEnd))
    }
}

@Composable
private fun LibraryProgressBadge(book: ReadingItem, modifier: Modifier = Modifier) {
    val label: String
    val description: String
    if (book.status == ReadingStatus.Finished) {
        label = stringResource(R.string.library_filter_finished)
        description = label
    } else {
        val progress = book.progress ?: return
        label = stringResource(R.string.library_cover_progress_percent, progress)
        description = stringResource(R.string.reading_progress_percent, progress)
    }
    Text(
        label,
        modifier = modifier.background(MaterialTheme.colorScheme.surface)
            .border(InkBorder.thin, MaterialTheme.colorScheme.outline)
            .padding(horizontal = InkSpacing.xs)
            .clearAndSetSemantics { contentDescription = description },
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun LibraryBookDetails(
    book: ReadingItem,
    inSeries: Boolean,
    modifier: Modifier = Modifier,
    compact: Boolean = true,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(InkSpacing.xs)) {
        Text(
            book.title,
            style = if (compact) {
                MaterialTheme.typography.labelLarge
            } else {
                MaterialTheme.typography.titleSmall
            },
            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        seriesCaption(book, inSeries)?.let { caption ->
            Text(
                caption,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        book.author?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun seriesCaption(book: ReadingItem, inSeries: Boolean): String? {
    val series = book.series ?: return null
    val position = book.seriesIndex?.takeIf { it.isFinite() && it >= 0 }
        ?.let { java.math.BigDecimal.valueOf(it).stripTrailingZeros().toPlainString() }
    return when {
        inSeries -> position?.let { stringResource(R.string.library_volume, it) }
        position == null -> series
        else -> stringResource(R.string.library_series_position, series, position)
    }
}

@Composable
private fun Modifier.bookActions(onClick: () -> Unit, onDetails: () -> Unit): Modifier =
    combinedClickable(
        interactionSource = null,
        indication = null,
        role = Role.Button,
        onLongClickLabel = stringResource(R.string.library_details),
        onLongClick = onDetails,
        onClick = onClick,
    )
