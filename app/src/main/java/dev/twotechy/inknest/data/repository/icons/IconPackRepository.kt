package dev.twotechy.inknest.data.repository.icons

import dev.twotechy.inknest.model.AppAppearance
import dev.twotechy.inknest.model.IconPack
import dev.twotechy.inknest.model.IconTheme
import dev.twotechy.inknest.model.PackIcon
import kotlinx.coroutines.flow.StateFlow

internal interface IconPackRepository {
    val theme: StateFlow<IconTheme?>
    val readError: StateFlow<Boolean>
    fun refresh()
    suspend fun pickerNames(pack: IconPack, publish: (List<String>) -> Unit = {}): List<String>
    fun clearPicker() = Unit
    suspend fun preview(appearance: AppAppearance): IconTheme
    suspend fun apply(appearance: AppAppearance)
    suspend fun change(active: String, component: String, icon: PackIcon?)
    suspend fun reset(active: String)
}
