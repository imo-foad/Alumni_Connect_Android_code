package com.example.alumni_connect_ai_redesign.feature.company.di

import com.example.alumni_connect_ai_redesign.domain.repository.ApplicantRepository
import com.example.alumni_connect_ai_redesign.domain.repository.CompanyAccessRepository
import com.example.alumni_connect_ai_redesign.domain.repository.CompanyOpportunityRepository
import com.example.alumni_connect_ai_redesign.domain.repository.CompanyRepository
import com.example.alumni_connect_ai_redesign.domain.repository.CompanyTeamRepository

/** اعتماديات حزمة الشركة: مستودعات صغيرة، وكل شاشة بتاخد اللي بتحتاجه. */
data class CompanyFeatureDependencies(
    val companyRepository: CompanyRepository,
    val accessRepository: CompanyAccessRepository,
    val teamRepository: CompanyTeamRepository,
    val opportunityRepository: CompanyOpportunityRepository,
    val applicantRepository: ApplicantRepository
)
