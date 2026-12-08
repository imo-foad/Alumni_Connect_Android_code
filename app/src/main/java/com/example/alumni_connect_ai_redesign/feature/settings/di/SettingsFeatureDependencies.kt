package com.example.alumni_connect_ai_redesign.feature.settings.di

import com.example.alumni_connect_ai_redesign.core.localization.LanguagePreferences
import com.example.alumni_connect_ai_redesign.domain.repository.SessionRepository
import com.example.alumni_connect_ai_redesign.domain.repository.SettingsRepository

/**
 * اعتماديات حزمة الإعدادات (الإطار ٣٦).
 *
 * [languagePreferences] هو نفس تفضيل اللغة اللي التطبيق كله بيقرا منه، مش
 * آلية تانية؛ و[sessionRepository] بيستخدمه تسجيل الخروج بس.
 */
data class SettingsFeatureDependencies(
    val settingsRepository: SettingsRepository,
    val languagePreferences: LanguagePreferences,
    val sessionRepository: SessionRepository
)
