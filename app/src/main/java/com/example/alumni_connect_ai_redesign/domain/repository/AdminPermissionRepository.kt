package com.example.alumni_connect_ai_redesign.domain.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.domain.model.AdminGrantAction
import com.example.alumni_connect_ai_redesign.domain.model.AdminGrantReceipt

/** منح وسحب صلاحية الأدمن بمعرّف المستخدم (٥٧). السبب إلزامي، والعملية بتتسجّل. */
interface AdminPermissionRepository {
    suspend fun setAdmin(action: AdminGrantAction, userId: String, reason: String): AppResult<AdminGrantReceipt>
}
