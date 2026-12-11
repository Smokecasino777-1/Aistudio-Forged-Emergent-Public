package com.example.ui.theme

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class GraphicsRenderProfile(
    val label: String,
    val fpsTarget: Int,
    val gridSubdivisions: Float,
    val resolutionScale: String,
    val shaderQuality: String
) {
    BALANCED_HD("Balanced 1080p • 60 FPS", 60, 1.5f, "1.5x Supersampling", "Standard Electric Storm"),
    HIGH_2K_90FPS("High 2K QHD • 90 FPS", 90, 2.2f, "2.2x Supersampling", "Enhanced Arc Shader"),
    ULTRA_4K_120FPS("ULTRA 4K UHD • 120 FPS MAX", 120, 3.0f, "3.0x Max Hardware GPU", "Ultra 4K Electric Storm + Bloom")
}

/**
 * Global CinematicMode state manager driving Ultra 4K hardware rendering settings,
 * Electric Blue storm animation pacing, neon edge lighting intensity, and responsive zero-bottleneck defaults.
 */
object CinematicModeState {
    private val _isCinematicModeEnabled = MutableStateFlow(true)
    val isCinematicModeEnabled: StateFlow<Boolean> = _isCinematicModeEnabled.asStateFlow()

    private val _edgeLightingIntensity = MutableStateFlow(1.35f)
    val edgeLightingIntensity: StateFlow<Float> = _edgeLightingIntensity.asStateFlow()

    private val _typographyScaleOffset = MutableStateFlow(3)
    val typographyScaleOffset: StateFlow<Int> = _typographyScaleOffset.asStateFlow()

    private val _graphicsRenderProfile = MutableStateFlow(GraphicsRenderProfile.ULTRA_4K_120FPS)
    val graphicsRenderProfile: StateFlow<GraphicsRenderProfile> = _graphicsRenderProfile.asStateFlow()

    private val _isMaxAnimationsEnabled = MutableStateFlow(true)
    val isMaxAnimationsEnabled: StateFlow<Boolean> = _isMaxAnimationsEnabled.asStateFlow()

    private val _animationSpeedMultiplier = MutableStateFlow(1.25f)
    val animationSpeedMultiplier: StateFlow<Float> = _animationSpeedMultiplier.asStateFlow()

    fun toggleCinematicMode(enabled: Boolean) {
        _isCinematicModeEnabled.value = enabled
    }

    fun setEdgeLightingIntensity(intensity: Float) {
        _edgeLightingIntensity.value = intensity.coerceIn(0f, 2f)
    }

    fun setTypographyScaleOffset(offset: Int) {
        _typographyScaleOffset.value = offset.coerceIn(0, 8)
    }

    fun setGraphicsRenderProfile(profile: GraphicsRenderProfile) {
        _graphicsRenderProfile.value = profile
    }

    fun toggleMaxAnimations(enabled: Boolean) {
        _isMaxAnimationsEnabled.value = enabled
        _animationSpeedMultiplier.value = if (enabled) 1.35f else 0.9f
    }

    fun setAnimationSpeedMultiplier(multiplier: Float) {
        _animationSpeedMultiplier.value = multiplier.coerceIn(0.5f, 3.0f)
    }

    fun setMaxVisualAndPerformancePreset() {
        _isCinematicModeEnabled.value = true
        _graphicsRenderProfile.value = GraphicsRenderProfile.ULTRA_4K_120FPS
        _isMaxAnimationsEnabled.value = true
        _animationSpeedMultiplier.value = 1.45f
        _edgeLightingIntensity.value = 1.5f
    }
}
