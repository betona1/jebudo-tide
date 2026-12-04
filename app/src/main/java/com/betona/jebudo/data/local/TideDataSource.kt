package com.betona.jebudo.data.local

import android.content.Context
import com.betona.jebudo.data.model.Restaurant
import com.betona.jebudo.data.model.Spot
import com.betona.jebudo.data.model.TideData
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TideDataSource @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
    private val tideAdapter = moshi.adapter(TideData::class.java)
    private val downloadDir = File(context.filesDir, "tides")

    /**
     * 해당 연도 물때 데이터.
     * 1순위: GitHub에서 내려받은 파일 (filesDir/tides/tides-YYYY.json)
     * 2순위: 앱 내장 파일 (assets/data/tides-YYYY.json)
     * 둘 다 없으면 null.
     */
    fun loadTideData(year: Int): TideData? {
        downloadedFile(year).takeIf { it.exists() }?.let { file ->
            parse(file.readText(), year)?.let { return it }
        }
        return try {
            val json = context.assets.open(assetPath(year)).bufferedReader().readText()
            parse(json, year)
        } catch (_: Exception) {
            null
        }
    }

    /**
     * GitHub 저장소의 tides-YYYY.json 을 내려받아 저장.
     * 내용이 바뀌었으면 true. 파일이 아직 없거나(404) 네트워크 오류면 false.
     * 반드시 IO 스레드에서 호출.
     */
    fun downloadTideData(year: Int): Boolean {
        return try {
            val conn = URL(REMOTE_URL.format(year)).openConnection() as HttpURLConnection
            conn.connectTimeout = 10_000
            conn.readTimeout = 15_000
            try {
                if (conn.responseCode != 200) return false
                val json = conn.inputStream.bufferedReader().readText()
                parse(json, year) ?: return false

                val file = downloadedFile(year)
                if (file.exists() && file.readText() == json) return false
                downloadDir.mkdirs()
                val tmp = File(downloadDir, "${file.name}.tmp")
                tmp.writeText(json)
                tmp.renameTo(file) || run { file.delete(); tmp.renameTo(file) }
            } finally {
                conn.disconnect()
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun parse(json: String, year: Int): TideData? = try {
        tideAdapter.fromJson(json)?.takeIf { it.year == year && it.data.isNotEmpty() }
    } catch (_: Exception) {
        null
    }

    private fun downloadedFile(year: Int) = File(downloadDir, "tides-$year.json")
    private fun assetPath(year: Int) = "data/tides-$year.json"

    fun loadRestaurant(): Restaurant {
        val json = context.assets.open("data/restaurant.json").bufferedReader().readText()
        return moshi.adapter(Restaurant::class.java).fromJson(json)!!
    }

    fun loadSpots(): List<Spot> {
        val json = context.assets.open("data/spots.json").bufferedReader().readText()
        val type = Types.newParameterizedType(List::class.java, Spot::class.java)
        return moshi.adapter<List<Spot>>(type).fromJson(json)!!
    }

    companion object {
        /** 새 연도 데이터는 이 경로에 커밋/푸시하면 앱이 자동으로 받아감 */
        private const val REMOTE_URL =
            "https://raw.githubusercontent.com/betona1/jebudo-tide/main/app/src/main/assets/data/tides-%d.json"
    }
}
