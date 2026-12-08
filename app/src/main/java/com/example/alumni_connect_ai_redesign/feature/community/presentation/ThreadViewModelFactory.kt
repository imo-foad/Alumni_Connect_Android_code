package com.example.alumni_connect_ai_redesign.feature.community.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.ViewModelProvider
import com.example.alumni_connect_ai_redesign.domain.repository.CommentRepository
import com.example.alumni_connect_ai_redesign.domain.repository.CommunityRepository

/** مصنع ViewModel الخيط — بياخد معرّف المنشور من المسار. */
class ThreadViewModelFactory(
    private val postId: String,
    private val commentRepository: CommentRepository,
    private val communityRepository: CommunityRepository
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
        if (modelClass.isAssignableFrom(ThreadViewModel::class.java)) {
            return ThreadViewModel(
                postId = postId,
                commentRepository = commentRepository,
                communityRepository = communityRepository,
                savedState = extras.createSavedStateHandle()
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
