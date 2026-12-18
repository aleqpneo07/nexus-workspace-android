package dev.quintero.nexus.feature.hub

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.quintero.nexus.core.util.DateTimeHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class HubDashboardViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = HubDashboardRepository(application)

    private val _uiState = MutableStateFlow(buildInitialState())
    val uiState: StateFlow<HubDashboardUiState> = _uiState.asStateFlow()

    init {
        refreshIfNeeded(force = false)
    }

    private fun buildInitialState(): HubDashboardUiState {
        val today = DateTimeHelper.todayIso()
        val cachedWeather = repo.loadCachedWeather()
        val habits = repo.loadHabits()
        val completed = habits.count { it.isCompletedOn(today) }
        val total = habits.size
        val fraction = if (total > 0) completed.toFloat() / total.toFloat() else 0f
        return HubDashboardUiState(
            weather = cachedWeather,
            isLoadingWeather = false,
            habits = habits,
            todayIso = today,
            habitsCompletedCount = completed,
            habitsTotalCount = total,
            habitsProgressFraction = fraction
        )
    }

    fun refreshIfNeeded(force: Boolean = false) {
        val today = DateTimeHelper.todayIso()
        val currentHabits = repo.loadHabits()
        val cached = repo.loadCachedWeather()
        applyHabitsAndDate(currentHabits, today)

        if (!force && repo.isWeatherCacheFresh(cached)) return
        if (_uiState.value.isLoadingWeather) return

        _uiState.update { it.copy(isLoadingWeather = true, cityFeedback = null) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                repo.fetchWeatherForSavedCity()
            }
            result.onSuccess { snapshot ->
                _uiState.update {
                    it.copy(
                        weather = snapshot,
                        isLoadingWeather = false,
                        cityFeedback = null
                    )
                }
            }.onFailure { err ->
                _uiState.update { prev ->
                    prev.copy(
                        weather = prev.weather.copy(isError = prev.weather.temperatureC == null),
                        isLoadingWeather = false,
                        cityFeedback = if (force) (err.message ?: "Sin conexión para actualizar el clima") else null
                    )
                }
            }
        }
    }

    fun updateCityByName(query: String) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) {
            _uiState.update { it.copy(cityFeedback = "Introduce el nombre de una ciudad") }
            return
        }
        _uiState.update { it.copy(isLoadingWeather = true, cityFeedback = null) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                repo.updateCityAndFetchWeather(trimmed)
            }
            result.onSuccess { snapshot ->
                _uiState.update {
                    it.copy(
                        weather = snapshot,
                        isLoadingWeather = false,
                        cityFeedback = "Clima actualizado · ${snapshot.cityName}"
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoadingWeather = false,
                        cityFeedback = err.message ?: "No se pudo cambiar la ciudad"
                    )
                }
            }
        }
    }

    fun toggleHabit(id: String) {
        val today = DateTimeHelper.todayIso()
        val updated = repo.toggleHabit(id, today)
        applyHabitsAndDate(updated, today)
    }

    fun addHabit(title: String) {
        val today = DateTimeHelper.todayIso()
        val updated = repo.addHabit(title)
        applyHabitsAndDate(updated, today)
    }

    fun deleteHabit(id: String) {
        val today = DateTimeHelper.todayIso()
        val updated = repo.deleteHabit(id)
        applyHabitsAndDate(updated, today)
    }

    fun clearFeedback() {
        _uiState.update { it.copy(cityFeedback = null) }
    }

    private fun applyHabitsAndDate(habits: List<HubHabitItem>, todayIso: String) {
        val completed = habits.count { it.isCompletedOn(todayIso) }
        val total = habits.size
        val fraction = if (total > 0) completed.toFloat() / total.toFloat() else 0f
        _uiState.update {
            it.copy(
                habits = habits,
                todayIso = todayIso,
                habitsCompletedCount = completed,
                habitsTotalCount = total,
                habitsProgressFraction = fraction
            )
        }
    }
}
