package com.betona.jebudo.data.remote

import com.betona.jebudo.data.model.WeatherResponse
import retrofit2.http.GET
import retrofit2.http.Query

interface WeatherApi {
    @GET("v1/forecast")
    suspend fun getForecast(
        @Query("latitude") latitude: Double = 37.09,
        @Query("longitude") longitude: Double = 126.69,
        @Query("daily") daily: String = "weather_code,temperature_2m_max,temperature_2m_min,wind_speed_10m_max,sunrise,sunset",
        @Query("wind_speed_unit") windSpeedUnit: String = "ms",
        @Query("timezone") timezone: String = "Asia/Seoul",
        @Query("forecast_days") forecastDays: Int = 16
    ): WeatherResponse
}
