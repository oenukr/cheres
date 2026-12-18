// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.transaction.ui.components

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imeAnimationTarget
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.selectAll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged

private val DefaultBringIntoViewMargin = 12.dp

internal fun computeBringIntoViewRect(
    size: IntSize,
    extraBottomMarginPx: Float,
): Rect? = if (size.width <= 0 || size.height <= 0) {
    null
} else {
    Rect(
        left = 0f,
        top = 0f,
        right = size.width.toFloat(),
        bottom = size.height.toFloat() + extraBottomMarginPx.coerceAtLeast(0f),
    )
}

internal fun shouldRequestBringIntoView(
    isFocused: Boolean,
    currentHeightPx: Int,
    lastRequestedHeightPx: Int,
    focusJustGained: Boolean,
    imeJustSettled: Boolean,
): Boolean = isFocused &&
    currentHeightPx > 0 &&
    (focusJustGained || imeJustSettled || currentHeightPx > lastRequestedHeightPx)

internal fun shouldAutoFocusOnExpandTransition(
    previousExpanded: Boolean,
    currentExpanded: Boolean,
    isInspectionMode: Boolean,
): Boolean = !isInspectionMode && !previousExpanded && currentExpanded

internal fun shouldSelectAllOnFocusTransition(
    previousFocused: Boolean,
    currentFocused: Boolean,
    hasText: Boolean,
    isInspectionMode: Boolean,
): Boolean = !isInspectionMode && !previousFocused && currentFocused && hasText

internal fun shouldSelectAllAfterFrame(
    textBeforeFrame: String,
    textAfterFrame: String,
): Boolean = textBeforeFrame.isNotEmpty() && textAfterFrame == textBeforeFrame

internal class ImeBringIntoViewState(
    val requester: BringIntoViewRequester,
    val extraBottomMarginPx: Float,
) {
    var isFocused by mutableStateOf(false)
    var containerSize by mutableStateOf(IntSize.Zero)
}

private data class ImeBringIntoViewSnapshot(
    val isFocused: Boolean,
    val isImeSettledOpen: Boolean,
    val containerSize: IntSize,
)

private class ImeBringIntoViewTracker {
    var wasFocused: Boolean = false
    var wasImeSettledOpen: Boolean = false
    var lastRequestedHeightPx: Int = 0

    fun shouldRequest(snapshot: ImeBringIntoViewSnapshot): Boolean {
        val currentHeightPx = snapshot.containerSize.height
        if (!snapshot.isFocused) {
            wasFocused = false
            wasImeSettledOpen = snapshot.isImeSettledOpen
            lastRequestedHeightPx = currentHeightPx
            return false
        }
        val focusJustGained = !wasFocused
        val imeJustSettled = snapshot.isImeSettledOpen && !wasImeSettledOpen
        val shouldRequest = shouldRequestBringIntoView(
            isFocused = true,
            currentHeightPx = currentHeightPx,
            lastRequestedHeightPx = lastRequestedHeightPx,
            focusJustGained = focusJustGained,
            imeJustSettled = imeJustSettled,
        )
        wasFocused = true
        wasImeSettledOpen = snapshot.isImeSettledOpen
        if (shouldRequest) {
            lastRequestedHeightPx = currentHeightPx
        }
        return shouldRequest
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun rememberImeBringIntoViewState(
    extraBottomMargin: Dp = DefaultBringIntoViewMargin,
): ImeBringIntoViewState {
    val density = LocalDensity.current
    val extraBottomMarginPx = with(density) { extraBottomMargin.toPx() }
    val state = remember(extraBottomMarginPx) {
        ImeBringIntoViewState(
            requester = BringIntoViewRequester(),
            extraBottomMarginPx = extraBottomMarginPx,
        )
    }
    val tracker = remember(state) { ImeBringIntoViewTracker() }
    val ime = WindowInsets.ime
    val imeAnimationTarget = WindowInsets.imeAnimationTarget

    LaunchedEffect(state, tracker, ime, imeAnimationTarget, density) {
        snapshotFlow {
            val imeBottomPx = ime.getBottom(density)
            val imeTargetBottomPx = imeAnimationTarget.getBottom(density)
            ImeBringIntoViewSnapshot(
                isFocused = state.isFocused,
                isImeSettledOpen = imeBottomPx > 0 && imeBottomPx >= imeTargetBottomPx,
                containerSize = state.containerSize,
            )
        }
            .distinctUntilChanged()
            .collectLatest { snapshot ->
                if (tracker.shouldRequest(snapshot)) {
                    computeBringIntoViewRect(snapshot.containerSize, state.extraBottomMarginPx)?.let { rect ->
                        state.requester.bringIntoView(rect)
                    }
                }
            }
    }

    return state
}

internal fun Modifier.imeBringIntoViewContainer(state: ImeBringIntoViewState): Modifier =
    bringIntoViewRequester(state.requester)
        .onSizeChanged { state.containerSize = it }

internal fun Modifier.imeBringIntoViewTrigger(
    state: ImeBringIntoViewState,
    focusRequester: FocusRequester? = null,
): Modifier {
    val base = if (focusRequester != null) focusRequester(focusRequester) else this
    return base.onFocusChanged { state.isFocused = it.isFocused }
}

private class BooleanRef(var value: Boolean)

@Composable
internal fun rememberAutoFocusOnExpandRequester(
    isExpanded: Boolean,
    enabled: Boolean = true,
): FocusRequester {
    val focusRequester = remember { FocusRequester() }
    val isInspectionMode = LocalInspectionMode.current
    val previousExpanded = remember { BooleanRef(isExpanded) }

    LaunchedEffect(isExpanded, enabled, isInspectionMode) {
        val shouldFocus = enabled && shouldAutoFocusOnExpandTransition(
            previousExpanded = previousExpanded.value,
            currentExpanded = isExpanded,
            isInspectionMode = isInspectionMode,
        )
        previousExpanded.value = isExpanded
        if (shouldFocus) {
            withFrameNanos { }
            focusRequester.requestFocus()
        }
    }

    return focusRequester
}

@Composable
internal fun rememberImeDismissRunner(): (() -> Unit) -> Unit {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    return remember(focusManager, keyboardController) {
        val runner: (() -> Unit) -> Unit = { action ->
            focusManager.clearFocus()
            keyboardController?.hide()
            action()
        }
        runner
    }
}

@Composable
internal fun SelectAllOnFocusEffect(
    textFieldState: TextFieldState,
    isFocused: Boolean,
) {
    val isInspectionMode = LocalInspectionMode.current
    val previousFocused = remember { BooleanRef(isFocused) }

    LaunchedEffect(isFocused, textFieldState, isInspectionMode) {
        val shouldSelect = shouldSelectAllOnFocusTransition(
            previousFocused = previousFocused.value,
            currentFocused = isFocused,
            hasText = textFieldState.text.isNotEmpty(),
            isInspectionMode = isInspectionMode,
        )
        previousFocused.value = isFocused
        if (shouldSelect) {
            val textBeforeFrame = textFieldState.text.toString()
            withFrameNanos { }
            if (shouldSelectAllAfterFrame(textBeforeFrame, textFieldState.text.toString())) {
                textFieldState.edit { selectAll() }
            }
        }
    }
}
