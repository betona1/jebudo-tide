package com.betona.jebudo.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class WeatherResponse(
    val daily: DailyWeather
)

@JsonClass(generateAdapter = true)
data class DailyWeather(
    val time: List<String>,
    @Json(name = "weather_code") val weatherCode: List<Int>,
    @Json(name = "temperature_2m_max") val tempMax: List<Double>,
    @Json(name = "temperature_2m_min") val tempMin: List<Double>,
    @Json(name = "wind_speed_10m_max") val windSpeedMax: List<Double>,
    val sunrise: List<String>,
    val sunset: List<String>
)

data class DayWeather(
    val date: String,
    val weatherCode: Int,
    val tempMax: Double,
    val tempMin: Double,
    val windSpeedMax: Double,
    val sunrise: String,
    val sunset: String
) {
    val weatherEmoji: String get() = when (weatherCode) {
        0 -> "☀️"
        1, 2 -> "🌤"
        3 -> "☁️"
        45, 48 -> "🌫"
        51, 53, 55, 56, 57 -> "🌦"
        61, 63, 65, 66, 67 -> "🌧"
        71, 73, 75, 77 -> "🌨"
        80, 81, 82 -> "🌧"
        85, 86 -> "🌨"
        95, 96, 99 -> "⛈"
        else -> "🌤"
    }

    val weatherLabel: String get() = when (weatherCode) {
        0 -> "맑음"
        1 -> "대체로 맑음"
        2 -> "구름 조금"
        3 -> "흐림"
        45, 48 -> "안개"
        51, 53, 55 -> "이슬비"
        56, 57 -> "얼어붙는 이슬비"
        61, 63, 65 -> "비"
        66, 67 -> "얼어붙는 비"
        71, 73, 75 -> "눈"
        77 -> "진눈깨비"
        80, 81, 82 -> "소나기"
        85, 86 -> "눈보라"
        95 -> "뇌우"
        96, 99 -> "우박 뇌우"
        else -> "맑음"
    }
}
