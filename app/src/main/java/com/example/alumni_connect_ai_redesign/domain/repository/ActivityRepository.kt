package com.example.alumni_connect_ai_redesign.domain.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.domain.model.ActivityFeed

/** عقد نشاطي (الإطار ١٤) — تحميل واحد بيرجّع التلات قوائم. */
interface ActivityRepository {

    suspend fun loadFeed(): AppResult<ActivityFeed>
}
