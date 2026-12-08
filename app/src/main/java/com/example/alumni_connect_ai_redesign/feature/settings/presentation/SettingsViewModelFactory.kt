package com.example.alumni_connect_ai_redesign.feature.settings.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.alumni_connect_ai_redesign.core.localization.LanguagePreferences
import com.example.alumni_connect_ai_redesign.domain.repository.SessionRepository
import com.example.alumni_connect_ai_redesign.domain.repository.SettingsRepository

/** مصنع ViewModel الإعدادات. */
class SettingsViewModelFactory(
    private val settingsRepository: SettingsRepository,
    private val languagePreferences: LanguagePreferences,
    private val sessionRepository: SessionRepository
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(SettingsViewModel::class.java)) {
            return SettingsViewModel(
                settingsRepository = settingsRepository,
                languagePreferences = languagePreferences,
                sessionRepository = sessionRepository
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
