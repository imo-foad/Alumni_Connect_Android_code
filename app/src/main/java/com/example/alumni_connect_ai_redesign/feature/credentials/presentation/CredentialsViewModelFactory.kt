package com.example.alumni_connect_ai_redesign.feature.credentials.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.alumni_connect_ai_redesign.domain.repository.CredentialsRepository
import com.example.alumni_connect_ai_redesign.domain.repository.ProjectsRepository

/** مصنع شاشة الإنجازات (٣٣). */
class CredentialsViewModelFactory(
    private val credentialsRepository: CredentialsRepository,
    private val projectsRepository: ProjectsRepository
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return CredentialsViewModel(
            credentialsRepository = credentialsRepository,
            projectsRepository = projectsRepository
        ) as T
    }
}
