package com.example.weatherapp.data

import com.example.weatherapp.data.database.CurrentWeatherDbModel
import com.example.weatherapp.data.database.WeatherDao
import com.example.weatherapp.data.network.ApiService
import com.example.weatherapp.domain.Repository
import com.example.weatherapp.domain.model.CurrentWeather
import com.example.weatherapp.domain.model.ForecastWeather
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import javax.inject.Inject

class RepositoryImpl @Inject constructor(
    private val weatherDao: WeatherDao,
    private val apiService: ApiService
) : Repository {

    override suspend fun getWeatherForecast(q: String, days: Int): ForecastWeather {
        return apiService.getForecast(q, days).mapToEntity()
    }

    override suspend fun getCurrentWeather(q: String): String? {
        val response = apiService.getWeather(q)
        return response.location?.name
    }

    override suspend fun getListOfWeather(): List<CurrentWeather> = coroutineScope {
        // 1. Грузим из базы (кэш)
        val cachedList = weatherDao.getWeatherList()
        val cachedDomainList = cachedList.map { it.toDomainEntity() }

        try {
            // 2. Пытаемся обновить через интернет
            val cities = cachedList.map { it.name }

            val freshData = cities.map { cityName ->
                async {
                    try {
                        val response = apiService.getWeather(cityName)
                        response.toDbModel() // Маппим в модель БД с температурой
                    } catch (e: Exception) {
                        null
                    }
                }
            }.awaitAll().filterNotNull()

            // 3. Если интернет есть - обновляем базу
            if (freshData.isNotEmpty()) {
                freshData.forEach { weatherDao.insertWeatherItem(it) }
                // Возвращаем свежие данные
                return@coroutineScope freshData.map { it.toDomainEntity() }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // 4. Если интернета нет - возвращаем кэш
        return@coroutineScope cachedDomainList
    }

    override suspend fun addToList(name: String) {
        try {
            // Сразу пробуем скачать погоду и сохранить ПОЛНЫЕ данные
            val response = apiService.getWeather(name)
            weatherDao.insertWeatherItem(response.toDbModel())
        } catch (e: Exception) {
            // Если интернета нет прямо сейчас - сохраняем хотя бы имя
            weatherDao.insertWeatherItem(CurrentWeatherDbModel(name = name))
        }
    }

    override suspend fun deleteFromList(name: String) {
        weatherDao.deleteWeatherItem(name)
    }

    override suspend fun isWeatherItemExists(name: String): Boolean {
        return weatherDao.isWeatherItemExists(name) > 0
    }
}