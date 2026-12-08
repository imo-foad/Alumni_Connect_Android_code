package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.data.mapper.AcademicMapper
import com.example.alumni_connect_ai_redesign.data.remote.TransportError
import com.example.alumni_connect_ai_redesign.data.remote.TransportFailure
import com.example.alumni_connect_ai_redesign.data.remote.apiCall
import com.example.alumni_connect_ai_redesign.data.remote.dto.AcademicRecordDto
import com.example.alumni_connect_ai_redesign.domain.model.AcademicRecord
import com.example.alumni_connect_ai_redesign.domain.repository.AcademicRepository
import kotlinx.coroutines.delay

/**
 * حالات المستودع:
 * - [DEFAULT]: بيانات الإطار ٣٤.
 * - [ERROR]: فشل شبكة.
 */
enum class AcademicScenario { DEFAULT, ERROR }

/**
 * تنفيذ مؤقت للمعلومات الأكاديمية — DTO ثم mapper، نفس مسار السيرفر.
 *
 * القيم هنا بيانات تجريبية، وده اللي لافتة الشاشة بتقوله للمستخدم.
 */
class FakeAcademicRepository(
    private val dispatchers: AppDispatchers,
    private val latencyMillis: Long = 400L,
    private val scenario: AcademicScenario = AcademicScenario.DEFAULT
) : AcademicRepository {

    override suspend fun loadAcademicRecord(): AppResult<AcademicRecord> = apiCall(dispatchers) {
        delay(latencyMillis)

        if (scenario == AcademicScenario.ERROR) {
            throw TransportFailure(TransportError.NoConnection)
        }

        AcademicMapper.toDomain(
            AcademicRecordDto(
                department = "نظم المعلومات",
                major = "تحليل البيانات",
                track = "scientific",
                level = "fourth",
                gpa = 3.4,
                gpa_scale = 4.0
            )
        )
    }
}
