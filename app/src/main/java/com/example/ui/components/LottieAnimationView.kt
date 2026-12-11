package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition

/**
 * Reusable Lottie animation component supporting smooth motion transitions for loading states
 * and user feedback actions.
 */
@Composable
fun LottieLoadingIndicator(
    modifier: Modifier = Modifier,
    iterations: Int = LottieConstants.IterateForever
) {
    val compositionResult = rememberLottieComposition(
        spec = LottieCompositionSpec.Url("https://assets2.lottiefiles.com/packages/lf20_p8bfnkyh.json")
    )
    val progress = animateLottieCompositionAsState(
        composition = compositionResult.value,
        iterations = iterations,
        isPlaying = true
    )

    if (compositionResult.value != null) {
        LottieAnimation(
            composition = compositionResult.value,
            progress = { progress.value },
            modifier = modifier
        )
    } else {
        ShimmerBox(modifier = modifier)
    }
}
