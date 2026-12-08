package com.example.alumni_connect_ai_redesign.feature.splash.di

import com.example.alumni_connect_ai_redesign.domain.repository.SessionRepository

/**
 * اعتماديات حزمة شاشة البداية.
 *
 * الحزمة بتاخد اللي محتاجاه بس، مش `AppContainer` كله — فتقدر تتختبر وحدها
 * وتتضاف لأي NavHost من غير ما تعرف حاجة عن بقية التطبيق.
 */
data class SplashFeatureDependencies(
    val sessionRepository: SessionRepository
)
