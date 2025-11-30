package com.example.weatherapp.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "weather_items")
data class CurrentWeatherDbModel(
    @PrimaryKey
    val name: String,
    val tempC: Double? = null,
    val tempF: Double? = null,
    val conditionText: String? = null,
    val conditionIcon: String? = null,
    val lastUpdated: String? = null
)