package com.example.nabungkuy

data class EventLogModel(
    val action: String? = "",
    val field: String? = "",
    val oldValue: String? = "",
    val newValue: String? = "",
    val timestamp: Long? = 0L
)