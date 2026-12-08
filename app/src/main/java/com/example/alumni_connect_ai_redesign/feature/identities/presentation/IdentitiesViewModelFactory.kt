package com.example.alumni_connect_ai_redesign.feature.identities.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.alumni_connect_ai_redesign.domain.repository.IdentityRepository

/** مصنع شاشة الهويات. */
class IdentitiesViewModelFactory(
    private val identityRepository: IdentityRepository
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(IdentitiesViewModel::class.java)) {
            return IdentitiesViewModel(identityRepository = identityRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
