package com.example.alumni_connect_ai_redesign.data.remote.dto

/** لوحة الطالب زي ما الباك إند بيبعتها. */
data class StudentDashboardDto(
    val display_name: String,
    val department: String,
    val initial: String,
    val new_opportunities: Int,
    val training_registrations: Int,
    val career_tools_locked: Boolean
)
