package com.example.alumni_connect_ai_redesign.domain.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.domain.model.CareerInsights

/** عقد الرؤى المهنية (الإطار ٢٠). */
interface InsightRepository {

    suspend fun loadInsights(): AppResult<CareerInsights>
}
