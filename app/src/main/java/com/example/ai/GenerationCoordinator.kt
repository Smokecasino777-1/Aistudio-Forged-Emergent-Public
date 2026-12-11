package com.example.ai

import android.content.Context
import com.example.create.CreateMode
import com.example.data.AllowanceManager
import com.example.data.local.Creation
import com.example.data.local.CreationDao
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class GenerationState {
    object Idle : GenerationState()
    data class Preparing(val mode: CreateMode, val prompt: String) : GenerationState()
    data class Synthesizing(
        val mode: CreateMode,
        val modelName: String,
        val progress: Float,
        val currentStage: String
    ) : GenerationState()
    data class Success(val creation: Creation) : GenerationState()
    data class Failed(val errorMsg: String) : GenerationState()
}

/**
 * Central coordinator managing multi-model request pipeline state across
 * Images, Videos, 3D STL models, Music, and Avatars.
 */
class GenerationCoordinator private constructor(
    private val appContext: Context,
    private val creationDao: CreationDao,
    private val allowanceManager: AllowanceManager
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val _generationState = MutableStateFlow<GenerationState>(GenerationState.Idle)
    val generationState: StateFlow<GenerationState> = _generationState.asStateFlow()

    fun dispatchGenerationRequest(
        mode: CreateMode,
        prompt: String,
        parameters: String = "",
        referenceMediaPath: String = "",
        onCompleted: (Result<Creation>) -> Unit = {}
    ) {
        if (_generationState.value is GenerationState.Synthesizing) {
            return
        }

        _generationState.value = GenerationState.Preparing(mode, prompt)

        scope.launch(Dispatchers.IO) {
            try {
                val modelName = "created by AiForge"

                _generationState.value = GenerationState.Synthesizing(
                    mode = mode,
                    modelName = modelName,
                    progress = 0.25f,
                    currentStage = "being created by AiForge..."
                )

                val result = GeminiForgeEngine.generateCreation(
                    context = appContext,
                    mode = mode,
                    prompt = prompt,
                    referenceMediaPath = referenceMediaPath,
                    paramsDescription = parameters,
                    onStageUpdate = { _, progress, _ ->
                        _generationState.value = GenerationState.Synthesizing(
                            mode = mode,
                            modelName = modelName,
                            progress = progress,
                            currentStage = "being created by AiForge..."
                        )
                    }
                )

                val savedId = creationDao.insertCreation(result.creation)
                val finalCreation = result.creation.copy(id = savedId)
                allowanceManager.consumeSuccessfulGeneration()

                _generationState.value = GenerationState.Success(finalCreation)
                onCompleted(Result.success(finalCreation))
            } catch (e: Exception) {
                val msg = e.localizedMessage ?: "Unexpected error"
                _generationState.value = GenerationState.Failed(msg)
                onCompleted(Result.failure(e))
            }
        }
    }

    fun resetState() {
        _generationState.value = GenerationState.Idle
    }

    companion object {
        @Volatile
        private var INSTANCE: GenerationCoordinator? = null

        fun getInstance(
            context: Context,
            creationDao: CreationDao,
            allowanceManager: AllowanceManager
        ): GenerationCoordinator {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: GenerationCoordinator(
                    context.applicationContext,
                    creationDao,
                    allowanceManager
                ).also { INSTANCE = it }
            }
        }
    }
}
