package com.mohamedshehata.store.feature.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mohamedshehata.store.core.data.model.Developer
import com.mohamedshehata.store.core.data.repository.ProfileRepository
import com.mohamedshehata.store.core.di.AppContainerProvider
import com.mohamedshehata.store.core.error.StoreError
import com.mohamedshehata.store.core.result.AppResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DevelopersUiState(
    val query: String = "",
    val developers: List<Developer> = emptyList(),
    val isLoading: Boolean = false,
    val error: StoreError? = null
)

/** قائمة صفحات المطوّرين مع البحث بالاسم أو اسم المستخدم. */
class DevelopersViewModel(
    private val profileRepository: ProfileRepository
) : ViewModel() {

    private val _state = MutableStateFlow(DevelopersUiState())
    val state: StateFlow<DevelopersUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun onQueryChange(value: String) = _state.update { it.copy(query = value) }

    fun load() {
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            when (val result = profileRepository.publicDevelopers(_state.value.query)) {
                is AppResult.Failure -> _state.update { it.copy(isLoading = false, error = result.error) }
                is AppResult.Success -> _state.update {
                    it.copy(isLoading = false, developers = result.data, error = null)
                }
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { DevelopersViewModel(AppContainerProvider.container.profileRepository) }
        }
    }
}
