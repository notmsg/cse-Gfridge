package com.example.gproject.data

import java.util.Date

data class NotificationItem(
    val id: String = "",
    val title: String = "",
    val message: String = "",
    val timestamp: Date? = null, // Firestore의 Timestamp는 Date로 자동 변환됨
    val type: String = ""
)