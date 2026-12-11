package com.example.data

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel managing Creations data state for UI components.
 */
class CreationViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: CreationRepository

    init {
        val database = AiForgeDatabase.getDatabase(application)
        repository = CreationRepository(database.creationDao())
    }

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedTypeFilter = MutableStateFlow("ALL")
    val selectedTypeFilter: StateFlow<String> = _selectedTypeFilter.asStateFlow()

    val creations: StateFlow<List<CreationEntity>> = repository.allCreations
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSelectedTypeFilter(type: String) {
        _selectedTypeFilter.value = type
    }

    fun addCreation(
        title: String,
        type: String,
        prompt: String,
        localFilePath: String,
        parameters: String,
        previewColorHex: String
    ) {
        viewModelScope.launch {
            val entity = CreationEntity(
                title = title,
                type = type,
                prompt = prompt,
                localFilePath = localFilePath,
                parameters = parameters,
                previewColorHex = previewColorHex,
                timestamp = System.currentTimeMillis()
            )
            repository.insertCreation(entity)
        }
    }

    fun deleteCreation(creation: CreationEntity) {
        viewModelScope.launch {
            repository.deleteCreation(creation)
        }
    }

    fun deleteCreationById(id: Long) {
        viewModelScope.launch {
            repository.deleteById(id)
        }
    }
}
