package ru.golovach.m6z2.presentation.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ru.golovach.m6z2.di.AppModule
import ru.golovach.m6z2.domain.model.Category
import ru.golovach.m6z2.domain.model.Laureate
import ru.golovach.m6z2.presentation.UiState
import ru.golovach.m6z2.presentation.toUserMessage

class LaureatesViewModel : ViewModel() {
    private val _state = MutableStateFlow<UiState<List<Laureate>>>(UiState.Loading)
    val state = _state.asStateFlow()
    val year = MutableStateFlow<Int?>(null)
    val category = MutableStateFlow<Category?>(null)
    private var job: Job? = null

    init { load() }

    fun setYear(y: Int?) { year.value = y; load() }
    fun setCategory(c: Category?) { category.value = c; load() }

    fun load() {
        job?.cancel()
        job = viewModelScope.launch {
            _state.value = UiState.Loading
            _state.value = try {
                UiState.Success(AppModule.getLaureates(year.value, category.value?.code))
            } catch (e: Exception) {
                UiState.Error(e.toUserMessage())
            }
        }
    }
}
