package com.example.alumni_connect_ai_redesign.feature.company.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.createSavedStateHandle
import com.example.alumni_connect_ai_redesign.domain.repository.ApplicantRepository
import com.example.alumni_connect_ai_redesign.domain.repository.CompanyAccessRepository
import com.example.alumni_connect_ai_redesign.domain.repository.CompanyOpportunityRepository
import com.example.alumni_connect_ai_redesign.domain.repository.CompanyRepository
import com.example.alumni_connect_ai_redesign.domain.repository.CompanyTeamRepository

/** مصنع [CompanyDashboardViewModel]. */
class CompanyDashboardViewModelFactory(
    private val companyRepository: CompanyRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CompanyDashboardViewModel::class.java)) {
            return CompanyDashboardViewModel(companyRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}

/** مصنع [CompanyProfileViewModel]. */
class CompanyProfileViewModelFactory(
    private val companyRepository: CompanyRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CompanyProfileViewModel::class.java)) {
            return CompanyProfileViewModel(companyRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}

/** مصنع [CompanyCreateViewModel] (بيحتاج [SavedStateHandle]). */
class CompanyCreateViewModelFactory(
    private val companyRepository: CompanyRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
        if (modelClass.isAssignableFrom(CompanyCreateViewModel::class.java)) {
            return CompanyCreateViewModel(companyRepository, extras.createSavedStateHandle()) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}

/** مصنع [CompanyTeamViewModel]. */
class CompanyTeamViewModelFactory(
    private val teamRepository: CompanyTeamRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
        if (modelClass.isAssignableFrom(CompanyTeamViewModel::class.java)) {
            return CompanyTeamViewModel(teamRepository, extras.createSavedStateHandle()) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}

/** مصنع [CompanyOpportunitiesViewModel]. */
class CompanyOpportunitiesViewModelFactory(
    private val opportunityRepository: CompanyOpportunityRepository,
    private val accessRepository: CompanyAccessRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CompanyOpportunitiesViewModel::class.java)) {
            return CompanyOpportunitiesViewModel(opportunityRepository, accessRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}

/** مصنع [CompanyOpportunityFormViewModel]؛ [opportunityId] null = إنشاء. */
class CompanyOpportunityFormViewModelFactory(
    private val opportunityRepository: CompanyOpportunityRepository,
    private val accessRepository: CompanyAccessRepository,
    private val opportunityId: String?
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
        if (modelClass.isAssignableFrom(CompanyOpportunityFormViewModel::class.java)) {
            return CompanyOpportunityFormViewModel(
                opportunityRepository,
                accessRepository,
                extras.createSavedStateHandle(),
                opportunityId
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}

/** مصنع [ApplicantsViewModel]. */
class ApplicantsViewModelFactory(
    private val applicantRepository: ApplicantRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ApplicantsViewModel::class.java)) {
            return ApplicantsViewModel(applicantRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}

/** مصنع [ApplicantReviewViewModel]. */
class ApplicantReviewViewModelFactory(
    private val applicantRepository: ApplicantRepository,
    private val applicantId: String
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
        if (modelClass.isAssignableFrom(ApplicantReviewViewModel::class.java)) {
            return ApplicantReviewViewModel(applicantRepository, extras.createSavedStateHandle(), applicantId) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
