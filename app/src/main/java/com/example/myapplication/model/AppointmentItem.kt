package com.example.myapplication.model

data class AppointmentItem(
    val id: Long = 0,
    val code: String,
    val name: String,
    val targetMonth: Int,
    val calculatedDateMillis: Long,
    val isCompleted: Boolean = false,
    val completedDateMillis: Long? = null,
    val description: String = "",
    val isCustom: Boolean = false,
    val attachmentPath: String? = null // Ultrason fotoğrafı veya PDF raporu dosya yolu
)
