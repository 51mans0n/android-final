package com.example.weatherapp.data


import android.content.Context
import android.content.SharedPreferences
import javax.inject.Inject

class SettingsManager @Inject constructor(private val context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("weather_settings", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_UNIT = "unit_is_celsius"
    }

    fun saveUnit(isCelsius: Boolean) {
        prefs.edit().putBoolean(KEY_UNIT, isCelsius).apply()
    }

    fun isCelsius(): Boolean {
        return prefs.getBoolean(KEY_UNIT, true)
    }
}