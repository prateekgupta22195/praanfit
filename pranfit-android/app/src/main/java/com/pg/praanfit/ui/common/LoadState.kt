package com.pg.praanfit.ui.common

import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.coroutines.cancellation.CancellationException

sealed interface LoadState<out T> {
    data object Loading : LoadState<Nothing>

    data class Content<T>(
        val data: T,
        val refreshing: Boolean = false,
        val refreshError: String? = null
    ) : LoadState<T>

    data class Error(val message: String) : LoadState<Nothing>
}

val LoadState<*>.isBusy: Boolean
    get() = this is LoadState.Loading || (this is LoadState.Content && refreshing)

// Content already on screen survives a refresh, whether it succeeds or fails.
suspend fun <T> MutableStateFlow<LoadState<T>>.load(fallbackError: String, block: suspend () -> T) {
    val previous = value as? LoadState.Content<T>
    value = previous?.copy(refreshing = true, refreshError = null) ?: LoadState.Loading
    value = try {
        LoadState.Content(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        val message = e.message ?: fallbackError
        previous?.copy(refreshing = false, refreshError = message) ?: LoadState.Error(message)
    }
}
