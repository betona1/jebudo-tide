package com.betona.jebudo.data.repository

import android.util.Log
import com.betona.jebudo.data.model.DayWeather
import com.betona.jebudo.data.remote.WeatherApi
import kotlinx.coroutines.delay
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WeatherRepository @Inject constructor(
    private val weatherApi: WeatherApi
) {
    private var cached: List<DayWeather> = emptyList()
    private var cachedAt = 0L

    /** 16일 날씨. 실패하면 최대 3번 재시도, 성공 결과는 30분 캐시 */
    suspend fun getWeekForecast(): List<DayWeather> {
        if (cached.isNotEmpty() && System.currentTimeMillis() - cachedAt < CACHE_MS) return cached
        repeat(3) { attempt ->
            try {
                val daily = weatherApi.getForecast().daily
                val result = daily.time.mapIndexed { i, date ->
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
                cached = result
                cachedAt = System.currentTimeMillis()
                return result
            } catch (e: Exception) {
                Log.w(TAG, "날씨 불러오기 실패 (${attempt + 1}/3)", e)
                delay(2_000L * (attempt + 1))
            }
        }
        return cached
    }

    private companion object {
        const val TAG = "WeatherRepository"
        const val CACHE_MS = 30 * 60 * 1000L
    }
}
