package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.data.remote.TransportError
import com.example.alumni_connect_ai_redesign.data.remote.TransportFailure
import com.example.alumni_connect_ai_redesign.data.remote.apiCall
import com.example.alumni_connect_ai_redesign.domain.model.Certification
import com.example.alumni_connect_ai_redesign.domain.model.Course
import com.example.alumni_connect_ai_redesign.domain.repository.CredentialsRepository
import kotlinx.coroutines.delay

/**
 * حالات المستودع:
 * - [DEFAULT]: شهادة ودورة زي ما التصميم بيعرضهم.
 * - [EMPTY]: مفيش أي حاجة، عشان تتجرب الحالة الفاضية.
 * - [ERROR]: فشل شبكة.
 */
enum class CredentialsScenario { DEFAULT, EMPTY, ERROR }

/**
 * تنفيذ مؤقت للشهادات والدورات — نفس عقد السيرفر، والقوايم في الذاكرة.
 */
class FakeCredentialsRepository(
    private val dispatchers: AppDispatchers,
    private val latencyMillis: Long = 350L,
    private val scenario: CredentialsScenario = CredentialsScenario.DEFAULT
) : CredentialsRepository {

    private var certifications: List<Certification> = when (scenario) {
        CredentialsScenario.EMPTY -> emptyList()
        else -> listOf(
            Certification(
                id = "cert-1",
                title = "Google Data Analytics",
                issuer = "Google",
                year = 2025
            )
        )
    }

    private var courses: List<Course> = when (scenario) {
        CredentialsScenario.EMPTY -> emptyList()
        else -> listOf(
            Course(
                id = "course-1",
                title = "Python لتحليل البيانات",
                provider = "Coursera",
                year = 2024,
                duration = "6 أسابيع"
            )
        )
    }

    private var counter = 0

    override suspend fun loadCertifications(): AppResult<List<Certification>> =
        read { certifications }

    override suspend fun addCertification(
        title: String,
        issuer: String,
        year: Int?
    ): AppResult<List<Certification>> = write {
        if (title.isBlank()) throw TransportFailure(TransportError.Validation("blank_title"))
        counter += 1
        certifications = listOf(
            Certification(
                id = "cert-new-" + counter,
                title = title.trim(),
                issuer = issuer.trim(),
                year = year
            )
        ) + certifications
        certifications
    }

    override suspend fun deleteCertification(id: String): AppResult<List<Certification>> = write {
        certifications = certifications.filterNot { it.id == id }
        certifications
    }

    override suspend fun loadCourses(): AppResult<List<Course>> = read { courses }

    override suspend fun addCourse(
        title: String,
        provider: String,
        year: Int?
    ): AppResult<List<Course>> = write {
        if (title.isBlank()) throw TransportFailure(TransportError.Validation("blank_title"))
        counter += 1
        courses = listOf(
            Course(
                id = "course-new-" + counter,
                title = title.trim(),
                provider = provider.trim(),
                year = year,
                duration = ""
            )
        ) + courses
        courses
    }

    override suspend fun deleteCourse(id: String): AppResult<List<Course>> = write {
        courses = courses.filterNot { it.id == id }
        courses
    }

    private suspend fun <T> read(block: () -> T): AppResult<T> = apiCall(dispatchers) {
        delay(latencyMillis)
        if (scenario == CredentialsScenario.ERROR) {
            throw TransportFailure(TransportError.NoConnection)
        }
        block()
    }

    private suspend fun <T> write(block: () -> T): AppResult<T> = apiCall(dispatchers) {
        delay(latencyMillis)
        if (scenario != CredentialsScenario.DEFAULT) {
            throw TransportFailure(TransportError.NoConnection)
        }
        block()
    }
}
