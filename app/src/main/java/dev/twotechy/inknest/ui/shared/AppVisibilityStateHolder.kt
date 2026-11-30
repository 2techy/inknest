package dev.twotechy.inknest.ui.shared

import dev.twotechy.inknest.data.repository.apps.InstalledAppsRepository
import dev.twotechy.inknest.model.HiddenApp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal class AppVisibilityStateHolder(
    private val repository: InstalledAppsRepository,
    private val scope: CoroutineScope,
) {
    private val current = MutableStateFlow(AppVisibilityState())

    val state = current.asStateFlow()
    val hide = HideAppActions(::requestHide, ::confirmHide, ::dismissHide)

    fun hideApp(componentId: String) = save { repository.hideApp(componentId) }

    fun showApp(app: HiddenApp) {
        if (current.value.hideTarget != null) return
        save { repository.showApp(app.packageName) }
    }

    private fun requestHide(componentId: String, label: String) {
        if (current.value.saving) return
        current.value = AppVisibilityState(AppVisibilityState.HideTarget(componentId, label))
    }

    private fun confirmHide() {
        val target = current.value.hideTarget ?: return
        hideApp(target.componentId)
    }

    private fun dismissHide() {
        val state = current.value
        if (state.hideTarget != null) {
            current.value = AppVisibilityState(saving = state.saving)
        }
    }

    private fun save(write: suspend () -> Unit) {
        val previous = current.value
        if (previous.saving) return
        val pending = previous.copy(saving = true, saveFailed = false)
        current.value = pending
        scope.launch {
            var result = previous.copy(saveFailed = false)
            try {
                write()
                result = AppVisibilityState()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                result = previous.copy(saveFailed = true)
            } finally {
                // Dismissing the dialog lets the write finish without reopening the dialog.
                current.value = if (current.value == pending) result else AppVisibilityState()
            }
        }
    }
}
