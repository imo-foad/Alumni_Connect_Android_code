package com.example.alumni_connect_ai_redesign.data.remote.dto

data class ApplicantSummaryDto(
    val id: String,
    val number: Int,
    val opportunity_title: String,
    val applied_at: String,
    val status: String
)

data class ApplicantCvDto(
    val file_name: String,
    val size_kb: Int,
    val active: Boolean
)

/** [status] null في سجل الحالات = حدث "تم الإرسال". */
data class ApplicantEventDto(
    val status: String?,
    val at: String
)

data class ApplicantDetailDto(
    val id: String,
    val number: Int,
    val opportunity_title: String,
    val applied_at: String,
    val status: String,
    val cv: ApplicantCvDto?,
    val history: List<ApplicantEventDto>,
    val allowed_next: List<String>,
    val can_decide: Boolean
)
