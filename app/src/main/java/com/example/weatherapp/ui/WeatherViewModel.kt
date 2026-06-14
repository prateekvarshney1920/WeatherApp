package com.example.weatherapp.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.weatherapp.WeatherApp
import com.example.weatherapp.data.WeatherRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class WeatherUiState {
    object Loading : WeatherUiState()
    data class Success(
        val weather: WeatherApp,
        val isOffline: Boolean = false
    ) : WeatherUiState()
    data class Error(val message: String) : WeatherUiState()
}

class WeatherViewModel : ViewModel() {

    private val repository = WeatherRepository()

    private val _uiState = MutableStateFlow<WeatherUiState>(WeatherUiState.Loading)
    val uiState: StateFlow<WeatherUiState> = _uiState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    init {
        fetchWeather("Ghaziabad")
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun searchCity() {
        val city = _searchQuery.value.trim()
        if (city.isNotEmpty()) {
            fetchWeather(city)
        }
    }

    fun searchCity(cityName: String) {
        _searchQuery.value = cityName
        fetchWeather(cityName)
    }

    private fun fetchWeather(cityName: String) {
        viewModelScope.launch {
            _uiState.value = WeatherUiState.Loading
            val result = repository.getWeather(cityName)
            result.fold(
                onSuccess = { weatherData ->
                    // If the name doesn't match what API returned, it might be mock data
                    val isOffline = weatherData.cod != 200 ||
                            (weatherData.name == cityName && weatherData.id == 1000001)
                    _uiState.value = WeatherUiState.Success(
                        weather = weatherData,
                        isOffline = isOffline
                    )
                },
                onFailure = { error ->
                    _uiState.value = WeatherUiState.Error(
                        message = error.message ?: "Unknown error occurred"
                    )
                }
            )
        }
    }
}
