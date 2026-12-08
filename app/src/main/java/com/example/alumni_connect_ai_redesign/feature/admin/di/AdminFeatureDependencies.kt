package com.example.alumni_connect_ai_redesign.feature.admin.di

import com.example.alumni_connect_ai_redesign.domain.repository.AdminCompanyReviewRepository
import com.example.alumni_connect_ai_redesign.domain.repository.AdminDashboardRepository
import com.example.alumni_connect_ai_redesign.domain.repository.AdminDeletionRepository
import com.example.alumni_connect_ai_redesign.domain.repository.AdminIdentityReviewRepository
import com.example.alumni_connect_ai_redesign.domain.repository.AdminModerationRepository
import com.example.alumni_connect_ai_redesign.domain.repository.AdminOwnershipRepository
import com.example.alumni_connect_ai_redesign.domain.repository.AdminPermissionRepository
import com.example.alumni_connect_ai_redesign.domain.repository.AdminPlatformJobRepository

/** اعتماديات شاشات الإدارة: كل شاشة واجهتها الصغيرة، ومفيش حاجة من الـFakes هنا. */
data class AdminFeatureDependencies(
    val dashboardRepository: AdminDashboardRepository,
    val companyReviewRepository: AdminCompanyReviewRepository,
    val identityReviewRepository: AdminIdentityReviewRepository,
    val moderationRepository: AdminModerationRepository,
    val platformJobRepository: AdminPlatformJobRepository,
    val deletionRepository: AdminDeletionRepository,
    val permissionRepository: AdminPermissionRepository,
    val ownershipRepository: AdminOwnershipRepository
)
