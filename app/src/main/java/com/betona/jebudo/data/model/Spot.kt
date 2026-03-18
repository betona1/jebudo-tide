package com.betona.jebudo.data.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class Spot(
    val name: String,
    val emoji: String,
    val desc: String,
    val tip: String? = null,
    val note: String? = null,
    val hours: String? = null
)
