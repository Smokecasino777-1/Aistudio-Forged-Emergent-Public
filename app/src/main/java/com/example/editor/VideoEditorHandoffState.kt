package com.example.editor

import com.example.data.local.Creation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Carries a newly generated video (or image) directly from Create Studio or Library
 * into [VideoEditorScreen] so the user can extend (+5s/+15s/+30s), trim, apply AI fixes,
 * and export their actual creation without manually re-importing it.
 */
object VideoEditorHandoffState {
    private val _activeCreation = MutableStateFlow<Creation?>(null)
    val activeCreation: StateFlow<Creation?> = _activeCreation.asStateFlow()

    fun sendToVideoEditor(creation: Creation) {
        _activeCreation.value = creation
    }

    fun clear() {
        _activeCreation.value = null
    }
}
