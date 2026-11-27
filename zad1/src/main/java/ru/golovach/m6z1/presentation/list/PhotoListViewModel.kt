package ru.golovach.m6z1.presentation.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ru.golovach.m6z1.di.AppModule
import ru.golovach.m6z1.domain.model.Photo
import ru.golovach.m6z1.presentation.UiState

class PhotoListViewModel : ViewModel() {
    private val _state = MutableStateFlow<UiState<List<Photo>>>(UiState.Loading)
    val state = _state.asStateFlow()

    init { load() }

    fun load() = viewModelScope.launch {
        _state.value = UiState.Loading
        _state.value = try {
            UiState.Success(AppModule.getPhotos())
        } catch (e: Exception) {
            UiState.Error("Не удалось загрузить фото: ${e.message ?: "нет соединения"}")
        }
    }
}
