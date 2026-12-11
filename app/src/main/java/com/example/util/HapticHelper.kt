package com.example.util

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView

/**
 * System-wide Haptic Feedback helper using Android's [HapticFeedbackConstants] and Compose HapticFeedback API.
 * Enhances tactile response for buttons, card items, sliders, selection chips, and long-press actions.
 */
object HapticHelper {

    fun performTap(view: View) {
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
    }

    fun performLongPress(view: View) {
        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }

    fun performVirtualKey(view: View) {
        view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
    }

    fun performSuccess(haptic: HapticFeedback) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    fun performSelection(haptic: HapticFeedback) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }
}

/**
 * Clickable modifier extension that triggers system haptic tactile feedback on click.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun Modifier.hapticClickable(
    enabled: Boolean = true,
    onClickLabel: String? = null,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit
): Modifier {
    val haptic = LocalHapticFeedback.current
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }

    return if (onLongClick != null) {
        this.combinedClickable(
            enabled = enabled,
            onClickLabel = onClickLabel,
            interactionSource = interactionSource,
            indication = null,
            onLongClick = {
                HapticHelper.performLongPress(view)
                onLongClick()
            },
            onClick = {
                HapticHelper.performTap(view)
                onClick()
            }
        )
    } else {
        this.clickable(
            enabled = enabled,
            onClickLabel = onClickLabel,
            interactionSource = interactionSource,
            indication = null,
            onClick = {
                HapticHelper.performTap(view)
                onClick()
            }
        )
    }
}
