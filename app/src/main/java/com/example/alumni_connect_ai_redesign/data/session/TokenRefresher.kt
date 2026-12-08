package com.example.alumni_connect_ai_redesign.data.session

import com.example.alumni_connect_ai_redesign.core.common.AppClock
import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.network.ApiClient
import com.example.alumni_connect_ai_redesign.data.mapper.AuthMapper
import com.example.alumni_connect_ai_redesign.data.remote.apiCall
import com.example.alumni_connect_ai_redesign.data.remote.asAuthRejection
import com.example.alumni_connect_ai_redesign.data.remote.dto.AuthDtoParser
import com.example.alumni_connect_ai_redesign.domain.model.AccountTokens

/** تجديد التوكن. الفشل المرفوض نهائياً = [AppError.Unauthorized]؛ أي فشل تاني مؤقت. */
interface TokenRefresher {
    suspend fun refresh(refreshToken: String): AppResult<AccountTokens>
}

class SupabaseTokenRefresher(
    private val api: ApiClient,
    private val clock: AppClock,
    private val dispatchers: AppDispatchers
) : TokenRefresher {

    override suspend fun refresh(refreshToken: String): AppResult<AccountTokens> {
        val raw = apiCall(dispatchers) {
            api.post(REFRESH_PATH, mapOf("refresh_token" to refreshToken))
        }
        val json = when (raw) {
            is AppResult.Failure -> return AppResult.Failure(raw.error.asAuthRejection())
            is AppResult.Success -> raw.value
        }
        val tokens = AuthDtoParser.session(json)?.let { AuthMapper.toTokens(it, clock.nowEpochSeconds()) }
            ?: return AppResult.Failure(AppError.MalformedResponse)
        return AppResult.Success(tokens)
    }

    private companion object {
        const val REFRESH_PATH = "auth/v1/token?grant_type=refresh_token"
    }
}
