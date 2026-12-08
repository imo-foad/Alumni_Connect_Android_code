package com.example.alumni_connect_ai_redesign.data.remote.dto

/**
 * أشكال البيانات زي ما الباك إند بيرجّعها (Supabase لاحقاً).
 *
 * القاعدة: أي حقل هنا بيتبدّل اسمه أو نوعه، التغيير بيقف عند الـ mapper ومش
 * بيوصل للدومين ولا للشاشات. التواريخ نصوص ISO-8601، والمعرّفات نصوص.
 */
data class ProgramDto(
    val id: String,
    val title: String,
    val organization_name: String,
    val organization_short_name: String,
    val organization_initial: String,
    val kind: String,
    val starts_at: String,
    val place: String,
    val mode_short: String,
    val seats_note: String,
    val seats_confirmed: Boolean,
    val skills: List<String>
)

data class ProgramDetailDto(
    val program: ProgramDto,
    val registration_status: String,
    val registration_id: String?
)

data class RegistrationEventDto(
    val title: String,
    val body: String,
    val at: String
)

data class RegistrationDto(
    val id: String,
    val program: ProgramDto,
    val status: String,
    val can_cancel: Boolean,
    val events: List<RegistrationEventDto>
)
