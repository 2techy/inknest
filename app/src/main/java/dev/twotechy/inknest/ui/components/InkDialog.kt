package dev.twotechy.inknest.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.window.Dialog
import dev.twotechy.inknest.ui.theme.InkBorder

@Composable
internal fun InkDialog(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    BlockContentGestures()
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(InkBorder.default, MaterialTheme.colorScheme.outlineVariant),
            content = content,
        )
    }
}
