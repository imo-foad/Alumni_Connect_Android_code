package com.example.alumni_connect_ai_redesign.feature.community.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.alumni_connect_ai_redesign.domain.repository.CommunityRepository

/** مصنع ViewModel تغذية المجتمع. */
class CommunityFeedViewModelFactory(
    private val communityRepository: CommunityRepository
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CommunityFeedViewModel::class.java)) {
            return CommunityFeedViewModel(communityRepository = communityRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
