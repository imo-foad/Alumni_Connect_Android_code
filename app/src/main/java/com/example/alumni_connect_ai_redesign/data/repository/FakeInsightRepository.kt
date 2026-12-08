package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.data.mapper.InsightMapper
import com.example.alumni_connect_ai_redesign.data.remote.Iso8601
import com.example.alumni_connect_ai_redesign.data.remote.TransportError
import com.example.alumni_connect_ai_redesign.data.remote.TransportFailure
import com.example.alumni_connect_ai_redesign.data.remote.apiCall
import com.example.alumni_connect_ai_redesign.data.remote.dto.CareerInsightsDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.SkillDemandDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.SkillGapDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.SuggestedLearningDto
import com.example.alumni_connect_ai_redesign.domain.model.CareerInsights
import com.example.alumni_connect_ai_redesign.domain.repository.InsightRepository
import java.util.Calendar
import java.util.TimeZone
import kotlinx.coroutines.delay

/**
 * حالات المستودع:
 * - [DEFAULT]: أرقام الإطار ٢٠.
 * - [EMPTY]: مفيش فجوات ولا مقترحات.
 * - [ERROR]: فشل شبكة.
 */
enum class InsightScenario { DEFAULT, EMPTY, ERROR }

/**
 * تنفيذ مؤقت لرؤى مهنية — DTOs ثم mapper، نفس مسار السيرفر.
 *
 * الأرقام هنا مشتقة من الفرص المنشورة على المنصة (زي ما الملاحظة في التصميم
 * بتقول)، ومش إحصاءات سوق عمل خارجية.
 */
class FakeInsightRepository(
    private val dispatchers: AppDispatchers,
    private val latencyMillis: Long = 500L,
    private val scenario: InsightScenario = InsightScenario.DEFAULT
) : InsightRepository {

    override suspend fun loadInsights(): AppResult<CareerInsights> = apiCall(dispatchers) {
        delay(latencyMillis)

        if (scenario == InsightScenario.ERROR) {
            throw TransportFailure(TransportError.NoConnection)
        }
        if (scenario == InsightScenario.EMPTY) {
            return@apiCall InsightMapper.toDomain(
                CareerInsightsDto(gaps = emptyList(), demand = emptyList(), suggested = null)
            )
        }

        InsightMapper.toDomain(
            CareerInsightsDto(
                gaps = listOf(
                    SkillGapDto(
                        skill = "Python",
                        note = "مطلوبة في 4 فرص لم تتقدّم لها",
                        severity = "gap"
                    ),
                    SkillGapDto(
                        skill = "Statistics",
                        note = "تحتاج مستوى أعلى من الحالي",
                        severity = "medium"
                    )
                ),
                demand = listOf(
                    SkillDemandDto(label = "SQL", open_roles = 12, highlighted = false),
                    SkillDemandDto(label = "PBI", open_roles = 9, highlighted = false),
                    SkillDemandDto(label = "PY", open_roles = 8, highlighted = false),
                    SkillDemandDto(label = "STAT", open_roles = 4, highlighted = true)
                ),
                suggested = SuggestedLearningDto(
                    program_id = FakeProgramRepository.PROGRAM_ID,
                    title = "Python لتحليل البيانات",
                    kind = "training",
                    starts_at = Iso8601.format(date(2027, Calendar.JANUARY, 5))
                )
            )
        )
    }

    private fun date(year: Int, month: Int, day: Int): Long {
        val calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        calendar.set(Calendar.YEAR, year)
        calendar.set(Calendar.MONTH, month)
        calendar.set(Calendar.DAY_OF_MONTH, day)
        calendar.set(Calendar.HOUR_OF_DAY, 9)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }
}
