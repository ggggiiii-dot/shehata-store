package com.mohamedshehata.store.feature.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mohamedshehata.store.core.data.repository.ReviewRepository
import com.mohamedshehata.store.core.di.AppContainerProvider
import com.mohamedshehata.store.core.error.StoreError
import com.mohamedshehata.store.core.result.AppResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ReviewUiState(
    val rating: Int = 0,
    val notes: String = "",
    val isSaving: Boolean = false,
    val error: StoreError? = null,
    val isSent: Boolean = false
)

/** كتابة مراجعة: اختيار تقييم من 1 إلى 10 + ملاحظات. */
class ReviewViewModel(
    private val reviewRepository: ReviewRepository
) : ViewModel() {

    private val _state = MutableStateFlow(ReviewUiState())
    val state: StateFlow<ReviewUiState> = _state.asStateFlow()

    fun onRatingChange(value: Int) = _state.update { it.copy(rating = value, error = null) }

    fun onNotesChange(value: String) = _state.update { it.copy(notes = value, error = null) }

    fun submit(appId: String) {
        val current = _state.value
        if (current.rating == 0) {
            _state.update { it.copy(error = StoreError.Validation(com.mohamedshehata.store.core.R.string.error_rating_range)) }
            return
        }
        _state.update { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            when (val result = reviewRepository.submit(appId, current.rating, current.notes)) {
                is AppResult.Failure -> _state.update { it.copy(isSaving = false, error = result.error) }
                is AppResult.Success -> _state.update { it.copy(isSaving = false, isSent = true) }
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { ReviewViewModel(AppContainerProvider.container.reviewRepository) }
        }
    }
}
