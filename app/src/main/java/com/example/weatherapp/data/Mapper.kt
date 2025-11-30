package com.example.weatherapp.data

import com.example.weatherapp.data.database.CurrentWeatherDbModel
import com.example.weatherapp.data.network.model.*
import com.example.weatherapp.domain.model.*

private fun fixIconUrl(url: String?): String? {
    return if (url?.startsWith("//") == true) "https:$url" else url
}

internal fun CurrentWeatherResponse.toDbModel(): CurrentWeatherDbModel {
    return CurrentWeatherDbModel(
        name = location?.name ?: "",
        tempC = current?.temp_c,
        tempF = current?.temp_f,
        conditionText = current?.condition?.text,
        conditionIcon = fixIconUrl(current?.condition?.icon),
        lastUpdated = current?.last_updated
    )
}

internal fun CurrentWeatherDbModel.toDomainEntity(): CurrentWeather {
    return CurrentWeather(
        location = Location(name = name),
        current = Current(
            tempC = tempC,
            tempF = tempF,
            condition = Condition(text = conditionText, icon = conditionIcon),
            lastUpdated = lastUpdated
        )
    )
}

internal fun ForecastWeatherResponse.mapToEntity(): ForecastWeather {
    return ForecastWeather(
        location = location?.mapToEntity(),
        current = current?.mapToEntity(),
        forecast = forecast?.mapToEntity()
    )
}

internal fun LocationDto.mapToEntity(): Location {
    return Location(name, region, country, localtime)
}

internal fun CurrentDto.mapToEntity(): Current {
    return Current(
        last_updated, temp_c, temp_f, is_day, condition?.mapToEntity(), feelslike_c, feelslike_f
    )
}

internal fun ForecastDto.mapToEntity(): Forecast {
    return Forecast(forecastDay = forecastday?.map { it.mapToEntity() })
}

internal fun ConditionDto.mapToEntity(): Condition {
    return Condition(text = text, icon = fixIconUrl(icon))
}

internal fun ForecastDayDto.mapToEntity(): ForecastDay {
    return ForecastDay(date, day?.mapToEntity(), hour?.map { it.mapToEntity() })
}

internal fun DayDto.mapToEntity(): Day {
    return Day(
        maxtemp_c,
        maxtemp_f,
        mintemp_c,
        mintemp_f,
        avgtemp_c,
        avgtemp_f,
        condition?.mapToEntity()
    )
}

internal fun HourDto.mapToEntity(): Hour {
    return Hour(time, temp_c, temp_f, is_day, condition?.mapToEntity())
}