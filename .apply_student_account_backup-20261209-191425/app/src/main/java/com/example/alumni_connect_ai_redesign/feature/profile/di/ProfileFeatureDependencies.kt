package com.example.alumni_connect_ai_redesign.feature.profile.di

import com.example.alumni_connect_ai_redesign.domain.repository.ProfileRepository

/** اعتماديات حزمة الملف الشخصي (الإطارات ٢٨–٣٣). */
data class ProfileFeatureDependencies(
    val profileRepository: ProfileRepository
)
