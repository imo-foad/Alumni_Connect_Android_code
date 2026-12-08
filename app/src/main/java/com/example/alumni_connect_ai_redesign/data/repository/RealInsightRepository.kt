package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppClock
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.json.MiniJson
import com.example.alumni_connect_ai_redesign.data.mapper.InsightMapper
import com.example.alumni_connect_ai_redesign.data.mapper.InsightRowMapper
import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.remote.Iso8601
import com.example.alumni_connect_ai_redesign.data.remote.getOrReturn
import com.example.alumni_connect_ai_redesign.domain.model.CareerInsights
import com.example.alumni_connect_ai_redesign.domain.repository.InsightRepository

/**
 * الرؤى المهنية (٢٠): `rpc/get_skill_gaps` للفجوات، `rpc/get_career_market_insights` للطلب،
 * وأقرب برنامج تدريب مفتوح بيبدأ في المستقبل ويغطي فجوة كمقترح.
 * الأرقام مشتقة من الوظائف والتدريبات المنشورة على المنصة (مش إحصاءات سوق خارجية).
 */
class RealInsightRepository(
    private val gateway: BackendGateway,
    private val clock: AppClock
) : InsightRepository {

    override suspend fun loadInsights(): AppResult<CareerInsights> {
        val gapsJson = gateway.rpcJson("get_skill_gaps", emptyMap()).getOrReturn { return it }
        val marketJson = gateway.rpcJson("get_career_market_insights", emptyMap()).getOrReturn { return it }
        val gaps = AppRows.rows(gapsJson) ?: return AppResult.Failure(AppError.MalformedResponse)
        val market = MiniJson.asObject(marketJson) ?: return AppResult.Failure(AppError.MalformedResponse)

        val candidates = InsightRowMapper.learningIds(gaps)
        val upcoming = if (candidates.isEmpty()) {
            null
        } else {
            gateway.rows(
                "rest/v1/opportunities",
                linkedMapOf(
                    "select" to "id,title,start_at",
                    "id" to "in.(" + candidates.joinToString(",") + ")",
                    "start_at" to "gte." + Iso8601.format(clock.nowEpochSeconds() * 1_000L),
                    "order" to "start_at.asc",
                    "limit" to "1"
                )
            ).getOrReturn { return it }.firstOrNull()
        }
        return AppResult.Success(InsightMapper.toDomain(InsightRowMapper.insights(gaps, market, upcoming)))
    }
}
