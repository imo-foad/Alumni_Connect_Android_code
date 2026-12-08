package com.example.alumni_connect_ai_redesign.domain.model

/** شهادة في تبويب "الشهادات" (الإطار ٣٣). */
data class Certification(
    val id: String,
    val title: String,
    val issuer: String,
    val year: Int?
)

/** دورة في تبويب "الدورات" (الإطار ٣٣). */
data class Course(
    val id: String,
    val title: String,
    val provider: String,
    val year: Int?,
    val duration: String
)
