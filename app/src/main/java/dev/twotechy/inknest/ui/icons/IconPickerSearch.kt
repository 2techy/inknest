package dev.twotechy.inknest.ui.icons

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import dev.twotechy.inknest.R
import dev.twotechy.inknest.ui.components.HeaderIconButton
import dev.twotechy.inknest.ui.components.HeaderIconPlacement
import dev.twotechy.inknest.ui.theme.InkBorder
import dev.twotechy.inknest.ui.theme.InkHeaderTokens
import dev.twotechy.inknest.ui.theme.InkRadius
import dev.twotechy.inknest.ui.theme.InkSpacing

@Composable
internal fun IconPickerSearch(
    query: String,
    enabled: Boolean,
    onQuery: (String) -> Unit,
    placeholder: String = stringResource(R.string.icon_pack_search),
) {
    val colors = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current
    Row(
        Modifier.fillMaxWidth()
            .border(InkBorder.default, colors.outline, RoundedCornerShape(InkRadius.medium))
            .padding(start = InkSpacing.md),
        horizontalArrangement = Arrangement.spacedBy(InkSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(R.drawable.ic_search), null, Modifier.size(InkHeaderTokens.iconSize))
        BasicTextField(
            value = query,
            onValueChange = onQuery,
            modifier = Modifier.weight(1f).semantics { contentDescription = placeholder },
            enabled = enabled,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
            cursorBrush = SolidColor(colors.onSurface),
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
            decorationBox = { field ->
                Box(
                    Modifier.fillMaxWidth().heightIn(min = InkHeaderTokens.touchTarget)
                        .padding(end = InkSpacing.sm, top = InkSpacing.sm, bottom = InkSpacing.sm),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (query.isEmpty()) {
                        Text(
                            placeholder,
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    field()
                }
            },
        )
        if (query.isNotEmpty() && enabled) {
            HeaderIconButton(
                R.drawable.ic_clear_query,
                stringResource(R.string.clear_search_query),
                placement = HeaderIconPlacement.Centered,
                onClick = { onQuery("") },
            )
        }
    }
}
