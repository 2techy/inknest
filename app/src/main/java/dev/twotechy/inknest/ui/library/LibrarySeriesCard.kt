package dev.twotechy.inknest.ui.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import dev.twotechy.inknest.R
import dev.twotechy.inknest.ui.components.BookCover
import dev.twotechy.inknest.ui.theme.InkLibraryTokens
import dev.twotechy.inknest.ui.theme.InkSpacing

@Composable
internal fun LibrarySeriesCard(series: LibrarySeries, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.clickable(
            interactionSource = null,
            indication = null,
            role = Role.Button,
            onClick = onClick,
        ),
        verticalArrangement = Arrangement.spacedBy(InkSpacing.sm),
    ) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            BoxWithConstraints(
                Modifier.widthIn(max = InkLibraryTokens.maxCoverWidth)
                    .fillMaxWidth().aspectRatio(0.7f),
            ) {
                val covers = series.coverUris.ifEmpty { listOf(null) }
                // Static overlapping covers keep the first volume in front, without shadows.
                val step = InkLibraryTokens.seriesCoverOffsetFraction
                val coverWidth = maxWidth * (1f - step * (covers.size - 1))
                covers.indices.reversed().forEach { index ->
                    BookCover(
                        covers[index],
                        Modifier.offset(x = maxWidth * step * index, y = maxHeight * step * index)
                            .width(coverWidth).aspectRatio(0.7f),
                    )
                }
            }
        }
        Text(
            series.name ?: stringResource(R.string.library_no_series),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            pluralStringResource(R.plurals.library_author_count, series.count, series.count),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
