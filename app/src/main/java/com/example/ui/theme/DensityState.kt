package com.example.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class UiDensityMode {
    COMPACT,
    EXPANDED
}

data class DensityDimensions(
    val cardPadding: Dp,
    val itemSpacing: Dp,
    val sectionMargin: Dp,
    val touchTargetHeight: Dp
)

class DensityStateController(initialMode: UiDensityMode = UiDensityMode.EXPANDED) {
    private val _modeFlow = MutableStateFlow(initialMode)
    val modeFlow: StateFlow<UiDensityMode> = _modeFlow.asStateFlow()

    var mode by mutableStateOf(initialMode)
        private set

    fun toggleMode() {
        val next = if (mode == UiDensityMode.COMPACT) UiDensityMode.EXPANDED else UiDensityMode.COMPACT
        mode = next
        _modeFlow.value = next
    }

    fun applyDensityMode(newMode: UiDensityMode) {
        mode = newMode
        _modeFlow.value = newMode
    }
}

val LocalDensityState = compositionLocalOf { DensityStateController(UiDensityMode.EXPANDED) }

/**
 * StateFlow-driven layout modifiers for spacing and padding transitions.
 */
fun Modifier.densityContainerPadding(dimensions: DensityDimensions): Modifier =
    this.padding(horizontal = dimensions.cardPadding, vertical = dimensions.itemSpacing)

fun Modifier.densityItemSpacing(dimensions: DensityDimensions): Modifier =
    this.padding(vertical = dimensions.itemSpacing)

fun Modifier.densityCardPadding(dimensions: DensityDimensions): Modifier =
    this.padding(dimensions.cardPadding)

/**
 * Animated density dimensions with spring-based transitions for smooth visual spacing refactoring.
 */
@Composable
fun rememberAnimatedDensityDimensions(controller: DensityStateController = LocalDensityState.current): DensityDimensions {
    val isExpanded = controller.mode == UiDensityMode.EXPANDED

    val cardPadding by animateDpAsState(
        targetValue = if (isExpanded) 16.dp else 12.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "anim_card_padding"
    )

    val itemSpacing by animateDpAsState(
        targetValue = if (isExpanded) 12.dp else 8.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "anim_item_spacing"
    )

    val sectionMargin by animateDpAsState(
        targetValue = if (isExpanded) 14.dp else 10.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "anim_section_margin"
    )

    val touchTargetHeight by animateDpAsState(
        targetValue = if (isExpanded) 48.dp else 44.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "anim_touch_target_height"
    )

    return DensityDimensions(
        cardPadding = cardPadding,
        itemSpacing = itemSpacing,
        sectionMargin = sectionMargin,
        touchTargetHeight = touchTargetHeight
    )
}
