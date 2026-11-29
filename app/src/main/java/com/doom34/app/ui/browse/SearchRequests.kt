package com.doom34.app.ui.browse

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Lets any screen start a search in the Search tab, for example tapping a tag in scroll mode or "Search artist".
 * The caller calls [request] and then navigates to the Search tab. SearchViewModel consumes the pending query.
 * It's a StateFlow, so a request isn't lost if SearchViewModel doesn't exist yet.
 */
@Singleton
class SearchRequests @Inject constructor() {
    private val _pending = MutableStateFlow<String?>(null)
    val pending: StateFlow<String?> = _pending.asStateFlow()

    fun request(query: String) {
        _pending.value = query.trim()
    }

    /** Returns the pending query and clears it. */
    fun consume(): String? = _pending.getAndSet(null)
}

private fun <T> MutableStateFlow<T>.getAndSet(value: T): T {
    while (true) {
        val current = this.value
        if (compareAndSet(current, value)) return current
    }
}
