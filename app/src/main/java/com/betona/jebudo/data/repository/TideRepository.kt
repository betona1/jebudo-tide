package com.betona.jebudo.data.repository

import android.content.Context
import com.betona.jebudo.data.local.TideDataSource
import com.betona.jebudo.data.model.Restaurant
import com.betona.jebudo.data.model.Spot
import com.betona.jebudo.data.model.TideData
import com.betona.jebudo.data.model.TideEntry
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TideRepository @Inject constructor(
    private val dataSource: TideDataSource,
    @ApplicationContext context: Context
) {
    /** 연도별 캐시. 데이터 없는 연도는 NONE 으로 표시해 재조회 방지 */
    private val yearCache = ConcurrentHashMap<Int, Any>()
    private val prefs = context.getSharedPreferences("tide_sync", Context.MODE_PRIVATE)
    private var cachedRestaurant: Restaurant? = null
    private var cachedSpots: List<Spot>? = null

    private fun getYear(year: Int): TideData? {
        val cached = yearCache.getOrPut(year) { dataSource.loadTideData(year) ?: NONE }
        return cached as? TideData
    }

    fun findEntry(dateStr: String): TideEntry? {
        val year = dateStr.take(4).toIntOrNull() ?: return null
        return getYear(year)?.data?.find { it.date == dateStr }
    }

    fun getMonthEntries(year: Int, month: Int): List<TideEntry> {
        val prefix = "$year-${month.toString().padStart(2, '0')}"
        return getYear(year)?.data?.filter { it.date.startsWith(prefix) } ?: emptyList()
    }

    /**
     * 올해·내년 물때를 GitHub에서 확인해 새 데이터가 있으면 반영.
     * 6시간에 한 번만 실제로 확인. 반영된 게 있으면 true.
     */
    suspend fun refreshFromRemote(force: Boolean = false): Boolean = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        if (!force && now - prefs.getLong(KEY_LAST_CHECK, 0) < CHECK_INTERVAL_MS) {
            return@withContext false
        }
        val thisYear = Calendar.getInstance().get(Calendar.YEAR)
        var changed = false
        for (year in listOf(thisYear, thisYear + 1)) {
            if (dataSource.downloadTideData(year)) {
                yearCache.remove(year)
                changed = true
            }
        }
        prefs.edit().putLong(KEY_LAST_CHECK, now).apply()
        changed
    }

    fun getRestaurant(): Restaurant {
        if (cachedRestaurant == null) {
            cachedRestaurant = dataSource.loadRestaurant()
        }
        return cachedRestaurant!!
    }

    fun getSpots(): List<Spot> {
        if (cachedSpots == null) {
            cachedSpots = dataSource.loadSpots()
        }
        return cachedSpots!!
    }

    private companion object {
        val NONE = Any()
        const val KEY_LAST_CHECK = "last_check"
        const val CHECK_INTERVAL_MS = 6 * 60 * 60 * 1000L
    }
}
