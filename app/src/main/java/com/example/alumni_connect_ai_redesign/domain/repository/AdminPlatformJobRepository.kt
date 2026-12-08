package com.example.alumni_connect_ai_redesign.domain.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.domain.model.PlatformJob
import com.example.alumni_connect_ai_redesign.domain.model.PlatformJobDraft

/** وظائف المنصة (٥٥): نوع JOB بس. التعديل للمسودة، والإغلاق للمنشورة. */
interface AdminPlatformJobRepository {
    suspend fun loadJobs(): AppResult<List<PlatformJob>>
    suspend fun loadJob(jobId: String): AppResult<PlatformJob>
    suspend fun create(draft: PlatformJobDraft, publish: Boolean): AppResult<PlatformJob>
    suspend fun update(jobId: String, draft: PlatformJobDraft, publish: Boolean): AppResult<PlatformJob>
    suspend fun close(jobId: String): AppResult<List<PlatformJob>>
}
