package com.betona.jebudo.data.model

data class NextAction(
    val type: String, // "open" or "close"
    val time: String,
    val session: Int, // 1 or 2
    val date: String
)

data class TideStatus(
    val isOpen: Boolean,
    val status: String, // "open", "closed", "closing_soon", "allday", "unknown"
    val message: String,
    val currentSession: String? = null,
    val remainingMinutes: Int? = null,
    val nextOpen: String? = null,
    val nextAction: NextAction? = null
)
