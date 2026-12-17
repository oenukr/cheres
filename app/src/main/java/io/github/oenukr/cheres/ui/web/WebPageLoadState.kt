// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.ui.web

sealed interface WebPageLoadState {
    data object Loading : WebPageLoadState
    data object Loaded : WebPageLoadState
    data class Error(
        val reason: WebPageErrorReason,
        val detail: String? = null,
    ) : WebPageLoadState
}

enum class WebPageErrorReason {
    LOAD_FAILED,
    RENDERER_CRASHED,
}
