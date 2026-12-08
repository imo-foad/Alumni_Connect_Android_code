package com.example.alumni_connect_ai_redesign.feature.community.di

import com.example.alumni_connect_ai_redesign.domain.repository.CommentRepository
import com.example.alumni_connect_ai_redesign.domain.repository.CommunityRepository

/** اعتماديات حزمة المجتمع (٢٣ و٢٤ و٢٥ وخيط المنشور ٢٦ و٢٧). */
data class CommunityFeatureDependencies(
    val communityRepository: CommunityRepository,
    val commentRepository: CommentRepository
)
