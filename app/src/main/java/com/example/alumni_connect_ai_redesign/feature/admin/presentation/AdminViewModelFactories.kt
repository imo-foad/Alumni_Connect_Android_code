package com.example.alumni_connect_ai_redesign.feature.admin.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import com.example.alumni_connect_ai_redesign.domain.model.OwnershipKind
import com.example.alumni_connect_ai_redesign.domain.repository.AdminCompanyReviewRepository
import com.example.alumni_connect_ai_redesign.domain.repository.AdminDashboardRepository
import com.example.alumni_connect_ai_redesign.domain.repository.AdminDeletionRepository
import com.example.alumni_connect_ai_redesign.domain.repository.AdminIdentityReviewRepository
import com.example.alumni_connect_ai_redesign.domain.repository.AdminModerationRepository
import com.example.alumni_connect_ai_redesign.domain.repository.AdminOwnershipRepository
import com.example.alumni_connect_ai_redesign.domain.repository.AdminPermissionRepository
import com.example.alumni_connect_ai_redesign.domain.repository.AdminPlatformJobRepository

/** مصنع [AdminDashboardViewModel]. */
class AdminDashboardViewModelFactory(
    private val repository: AdminDashboardRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AdminDashboardViewModel::class.java)) {
            return AdminDashboardViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}

/** مصنع [AdminCompaniesViewModel]. */
class AdminCompaniesViewModelFactory(
    private val repository: AdminCompanyReviewRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
        if (modelClass.isAssignableFrom(AdminCompaniesViewModel::class.java)) {
            return AdminCompaniesViewModel(repository, extras.createSavedStateHandle()) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}

/** مصنع [AdminIdentitiesViewModel]. */
class AdminIdentitiesViewModelFactory(
    private val repository: AdminIdentityReviewRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
        if (modelClass.isAssignableFrom(AdminIdentitiesViewModel::class.java)) {
            return AdminIdentitiesViewModel(repository, extras.createSavedStateHandle()) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}

/** مصنع [AdminModerationViewModel]. */
class AdminModerationViewModelFactory(
    private val repository: AdminModerationRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
        if (modelClass.isAssignableFrom(AdminModerationViewModel::class.java)) {
            return AdminModerationViewModel(repository, extras.createSavedStateHandle()) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}

/** مصنع [AdminPlatformJobsViewModel]. */
class AdminPlatformJobsViewModelFactory(
    private val repository: AdminPlatformJobRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AdminPlatformJobsViewModel::class.java)) {
            return AdminPlatformJobsViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}

/** مصنع [AdminJobFormViewModel]: [jobId] null للإنشاء. */
class AdminJobFormViewModelFactory(
    private val repository: AdminPlatformJobRepository,
    private val jobId: String?
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
        if (modelClass.isAssignableFrom(AdminJobFormViewModel::class.java)) {
            return AdminJobFormViewModel(repository, extras.createSavedStateHandle(), jobId) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}

/** مصنع [AdminDeletionsViewModel]. */
class AdminDeletionsViewModelFactory(
    private val repository: AdminDeletionRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
        if (modelClass.isAssignableFrom(AdminDeletionsViewModel::class.java)) {
            return AdminDeletionsViewModel(repository, extras.createSavedStateHandle()) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}

/** مصنع [AdminPermissionsViewModel]. */
class AdminPermissionsViewModelFactory(
    private val repository: AdminPermissionRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
        if (modelClass.isAssignableFrom(AdminPermissionsViewModel::class.java)) {
            return AdminPermissionsViewModel(repository, extras.createSavedStateHandle()) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}

/** مصنع [AdminOwnershipViewModel]. */
class AdminOwnershipViewModelFactory(
    private val repository: AdminOwnershipRepository,
    private val kind: OwnershipKind
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
        if (modelClass.isAssignableFrom(AdminOwnershipViewModel::class.java)) {
            return AdminOwnershipViewModel(repository, extras.createSavedStateHandle(), kind) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
