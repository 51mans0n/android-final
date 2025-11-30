package com.example.weatherapp.presentation

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.weatherapp.data.SettingsManager
import com.example.weatherapp.domain.model.CurrentWeather
import com.example.weatherapp.domain.model.ForecastWeather
import com.example.weatherapp.domain.useCase.AddToListUseCase
import com.example.weatherapp.domain.useCase.DeleteFromListUseCase
import com.example.weatherapp.domain.useCase.GetCurrentWeatherUseCase
import com.example.weatherapp.domain.useCase.GetListOfWeather
import com.example.weatherapp.domain.useCase.GetWeatherForecastUseCase
import com.example.weatherapp.domain.useCase.IsWeatherItemExistsUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

class WeatherViewModel @Inject constructor(
    private val getCurrentWeatherUseCase: GetCurrentWeatherUseCase,
    private val getWeatherForecastUseCase: GetWeatherForecastUseCase,
    private val getListOfWeather: GetListOfWeather,
    private val addToListUseCase: AddToListUseCase,
    private val deleteFromListUseCase: DeleteFromListUseCase,
    private val isWeatherItemExistsUseCase: IsWeatherItemExistsUseCase,
    private val networkChecker: NetworkChecker,
    private val settingsManager: SettingsManager
) : ViewModel() {

    private val _listOfWeather = MutableLiveData<List<CurrentWeather>>()
    val listOfWeather: LiveData<List<CurrentWeather>> = _listOfWeather

    private val _forecast = MutableLiveData<ForecastWeather>()
    val forecast: LiveData<ForecastWeather> = _forecast

    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading

    private val _errorMessages = MutableLiveData<String?>()
    val errorMessages: LiveData<String?> = _errorMessages

    private val _suggestions = MutableLiveData<List<String>>()
    val suggestions: LiveData<List<String>> = _suggestions

    private val _internetConnection = MutableLiveData<Boolean>(true)
    val internetConnection: LiveData<Boolean> = _internetConnection

    private val _isCelsius = MutableLiveData<Boolean>(settingsManager.isCelsius())
    val isCelsius: LiveData<Boolean> = _isCelsius

    private val _shouldCloseScreen = MutableLiveData<Boolean>()
    val shouldCloseScreen: LiveData<Boolean> = _shouldCloseScreen

    init {
        refreshList()
    }

    fun refreshList() {
        _isLoading.postValue(true)
        val hasInternet = isInternetAvailable()
        _internetConnection.postValue(hasInternet)

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val listOfWeather = getListOfWeather()
                _listOfWeather.postValue(listOfWeather)
                if (listOfWeather.isEmpty() && !hasInternet) {
                    postErrorMessage("No internet and no cached data")
                }
            } catch (e: Exception) {
                postErrorMessage("Error loading data: ${e.message}")
            } finally {
                _isLoading.postValue(false)
            }
        }
    }

    private fun isInternetAvailable(): Boolean {
        return networkChecker.isInternetAvailable()
    }

    fun getWeatherForecast(location: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _isLoading.postValue(true)
            try {
                val result = getWeatherForecastUseCase(location, 7)
                _forecast.postValue(result)
            } catch (e: Exception) {
                postErrorMessage("Error loading forecast: ${e.message}")
            } finally {
                _isLoading.postValue(false)
            }
        }
    }

    private fun postErrorMessage(message: String) {
        _errorMessages.postValue(message)
    }

    fun getCurrentWeather(query: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val weatherResponse = getCurrentWeatherUseCase.invoke(query)
                val suggestions = weatherResponse?.let { listOf(it) } ?: emptyList()
                _suggestions.postValue(suggestions)
            } catch (e: Exception) {
            }
        }
    }

    fun toggleUnit() {
        val newState = !(_isCelsius.value ?: true)
        settingsManager.saveUnit(newState)
        _isCelsius.value = newState
    }

    fun addToList(name: String) = viewModelScope.launch(Dispatchers.IO) {
        try {
            addToListUseCase(name)
            refreshList()
            _shouldCloseScreen.postValue(true)
        } catch (e: Exception) {
            postErrorMessage("Error adding to list: ${e.message}")
        }
    }

    fun resetCloseScreen() {
        _shouldCloseScreen.value = false
    }

    fun deleteFromList(name: String) = viewModelScope.launch(Dispatchers.IO) {
        try {
            deleteFromListUseCase(name)
            refreshList()
        } catch (e: Exception) {
            postErrorMessage("Error deleting from list: ${e.message}")
        }
    }

    suspend fun isWeatherItemExists(name: String): Boolean {
        return withContext(Dispatchers.IO) {
            isWeatherItemExistsUseCase(name)
        }
    }

    fun clearErrorMessage() {
        _errorMessages.value = null
    }

    fun clearSuggestions() {
        _suggestions.value = emptyList()
    }
}