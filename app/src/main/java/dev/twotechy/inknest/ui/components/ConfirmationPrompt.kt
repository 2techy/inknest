package dev.twotechy.inknest.ui.components

internal data class ConfirmationPrompt(
    val title: String,
    val message: String,
    val confirmLabel: String,
    val confirmEnabled: Boolean = true,
    val error: String? = null,
)
