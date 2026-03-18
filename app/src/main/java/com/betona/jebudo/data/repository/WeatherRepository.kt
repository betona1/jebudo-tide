package com.betona.jebudo.data.repository

import com.betona.jebudo.data.model.DayWeather
import com.betona.jebudo.data.remote.WeatherApi
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WeatherRepository @Inject constructor(
    private val weatherApi: WeatherApi
) {
    suspend fun getWeekForecast(): List<DayWeather> {
        return try {
            val response = weatherApi.getForecast()
            val daily = response.daily
            daily.time.mapIndexed { i, date ->
                DayWeather(
                    date = date,
                    weatherCode = daily.weatherCode[i],
                    tempMax = daily.tempMax[i],
                    tempMin = daily.tempMin[i],
                    windSpeedMax = daily.windSpeedMax[i],
                    sunrise = daily.sunrise[i],
                    sunset = daily.sunset[i]
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }
}
