package com.betona.jebudo.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class TideData(
    val year: Int,
    val source: String,
    val license: String,
    @Json(name = "updated_at") val updatedAt: String,
    @Json(name = "total_days") val totalDays: Int,
    val data: List<TideEntry>
)

@JsonClass(generateAdapter = true)
data class TideEntry(
    val date: String,
    @Json(name = "s1_open") val s1Open: String?,
    @Json(name = "s1_close") val s1Close: String?,
    @Json(name = "s2_open") val s2Open: String?,
    @Json(name = "s2_close") val s2Close: String?,
    @Json(name = "is_allday") val isAllday: Boolean,
    @Json(name = "s1_from_prev") val s1FromPrev: Boolean,
    @Json(name = "s2_to_next") val s2ToNext: Boolean
)
