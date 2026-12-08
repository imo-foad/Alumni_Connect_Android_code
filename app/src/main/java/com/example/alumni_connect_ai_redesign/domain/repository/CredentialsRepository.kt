package com.example.alumni_connect_ai_redesign.domain.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.domain.model.Certification
import com.example.alumni_connect_ai_redesign.domain.model.Course

/**
 * عقد الشهادات والدورات (الإطار ٣٣).
 *
 * كل أمر كتابة بيرجّع القائمة كاملة بعد التغيير، زي باقي المستودعات، فالـ
 * ViewModel بيستبدل الحالة بالرد بدل ما يعدّلها محليًا.
 */
interface CredentialsRepository {

    suspend fun loadCertifications(): AppResult<List<Certification>>

    suspend fun addCertification(
        title: String,
        issuer: String,
        year: Int?
    ): AppResult<List<Certification>>

    suspend fun deleteCertification(id: String): AppResult<List<Certification>>

    suspend fun loadCourses(): AppResult<List<Course>>

    suspend fun addCourse(
        title: String,
        provider: String,
        year: Int?
    ): AppResult<List<Course>>

    suspend fun deleteCourse(id: String): AppResult<List<Course>>
}
