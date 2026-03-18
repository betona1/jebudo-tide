package com.betona.jebudo.data.local

import android.content.Context
import com.betona.jebudo.data.model.Restaurant
import com.betona.jebudo.data.model.Spot
import com.betona.jebudo.data.model.TideData
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TideDataSource @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()

    fun loadTideData(): TideData {
        val json = context.assets.open("data/tides-2026.json").bufferedReader().readText()
        return moshi.adapter(TideData::class.java).fromJson(json)!!
    }

    fun loadRestaurant(): Restaurant {
        val json = context.assets.open("data/restaurant.json").bufferedReader().readText()
        return moshi.adapter(Restaurant::class.java).fromJson(json)!!
    }

    fun loadSpots(): List<Spot> {
        val json = context.assets.open("data/spots.json").bufferedReader().readText()
        val type = Types.newParameterizedType(List::class.java, Spot::class.java)
        return moshi.adapter<List<Spot>>(type).fromJson(json)!!
    }
}
