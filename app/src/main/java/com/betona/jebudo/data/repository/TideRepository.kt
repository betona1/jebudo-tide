package com.betona.jebudo.data.repository

import com.betona.jebudo.data.local.TideDataSource
import com.betona.jebudo.data.model.TideData
import com.betona.jebudo.data.model.TideEntry
import com.betona.jebudo.data.model.Restaurant
import com.betona.jebudo.data.model.Spot
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TideRepository @Inject constructor(
    private val dataSource: TideDataSource
) {
    private var cachedData: TideData? = null
    private var cachedRestaurant: Restaurant? = null
    private var cachedSpots: List<Spot>? = null

    fun getTideData(): TideData {
        if (cachedData == null) {
            cachedData = dataSource.loadTideData()
        }
        return cachedData!!
    }

    fun findEntry(dateStr: String): TideEntry? {
        return getTideData().data.find { it.date == dateStr }
    }

    fun getMonthEntries(year: Int, month: Int): List<TideEntry> {
        val prefix = "$year-${month.toString().padStart(2, '0')}"
        return getTideData().data.filter { it.date.startsWith(prefix) }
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
}
