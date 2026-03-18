package com.betona.jebudo.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class Restaurant(
    val name: String,
    val tagline: String,
    val address: String,
    @Json(name = "address_jibun") val addressJibun: String,
    val phone: String,
    @Json(name = "naver_place_id") val naverPlaceId: String,
    val hours: String,
    val parking: String,
    val rating: Double,
    val years: Int,
    val menu: List<MenuItem>,
    @Json(name = "menu_notice") val menuNotice: String
)

@JsonClass(generateAdapter = true)
data class MenuItem(
    val name: String,
    val category: String,
    val price: Int,
    val featured: Boolean,
    val desc: String
)
