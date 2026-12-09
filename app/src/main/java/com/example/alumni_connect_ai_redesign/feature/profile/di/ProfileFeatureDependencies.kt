package com.example.alumni_connect_ai_redesign.feature.profile.di

import com.example.alumni_connect_ai_redesign.domain.repository.ProfileRepository
import com.example.alumni_connect_ai_redesign.domain.repository.StudentDashboardRepository

/** اعتماديات حزمة الملف الشخصي (الإطارات ٢٨–٣٣). */
data class ProfileFeatureDependencies(
    val profileRepository: ProfileRepository,
    /** اختياري: أرقام لوحة الطالب على «ملفي» لهوية الطالب. */
    val studentDashboardRepository: StudentDashboardRepository? = null
)
