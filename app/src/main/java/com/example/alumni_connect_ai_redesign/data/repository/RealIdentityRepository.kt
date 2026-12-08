package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.network.ApiAuth
import com.example.alumni_connect_ai_redesign.core.network.ApiClient
import com.example.alumni_connect_ai_redesign.data.mapper.AuthMapper
import com.example.alumni_connect_ai_redesign.data.remote.apiCall
import com.example.alumni_connect_ai_redesign.data.remote.dto.AuthDtoParser
import com.example.alumni_connect_ai_redesign.domain.model.AccountIdentities
import com.example.alumni_connect_ai_redesign.domain.model.Identity
import com.example.alumni_connect_ai_redesign.domain.repository.AccountEntryRepository
import com.example.alumni_connect_ai_redesign.domain.repository.IdentityRepository

/**
 * الهويات الحقيقية من `rpc/list_my_identities`.
 *
 * السيرفر بيرجّع النوع والحالة بس. مفيش id ولا برنامج ولا هوية نشطة ولا endpoint
 * للتفعيل، فالهوية النشطة قرار محلي على الجهاز:
 * - هوية موثّقة واحدة = هي النشطة.
 * - أكتر من واحدة = مفيش نشطة لحد ما المستخدم يختار ([activateIdentity]).
 * - [reset] بيتنادى عند تسجيل الخروج.
 */
class RealIdentityRepository(
    private val api: ApiClient,
    private val dispatchers: AppDispatchers
) : IdentityRepository, AccountEntryRepository {

    @Volatile
    private var activeId: String? = null

    fun reset() {
        activeId = null
    }

    override suspend fun loadIdentities(): AppResult<List<Identity>> = fetch().let { result ->
        when (result) {
            is AppResult.Failure -> result
            is AppResult.Success -> AppResult.Success(withActive(result.value))
        }
    }

    override suspend fun activateIdentity(identityId: String): AppResult<List<Identity>> {
        val fetched = fetch()
        if (fetched is AppResult.Failure) return fetched
        val identities = (fetched as AppResult.Success).value
        if (identities.none { it.id == identityId }) {
            return AppResult.Failure(AppError.Validation(code = IDENTITY_NOT_FOUND_CODE))
        }
        activeId = identityId
        return AppResult.Success(withActive(identities))
    }

    override suspend fun loadAccountIdentities(): AppResult<AccountIdentities> {
        val fetched = fetch()
        if (fetched is AppResult.Failure) return fetched
        val identities = withActive((fetched as AppResult.Success).value)
        return AppResult.Success(
            AccountIdentities(
                identities = identities,
                defaultIdentityId = identities.firstOrNull { it.isActive }?.id
            )
        )
    }

    private suspend fun fetch(): AppResult<List<Identity>> {
        val raw = apiCall(dispatchers) { api.post(LIST_PATH, emptyMap(), ApiAuth.Session) }
        val json = when (raw) {
            is AppResult.Failure -> return AppResult.Failure(raw.error)
            is AppResult.Success -> raw.value
        }
        val rows = AuthDtoParser.identities(json) ?: return AppResult.Failure(AppError.MalformedResponse)
        return AppResult.Success(AuthMapper.toIdentities(rows))
    }

    private fun withActive(identities: List<Identity>): List<Identity> {
        val chosen = when {
            identities.size == 1 -> identities.first().id
            else -> identities.firstOrNull { it.id == activeId }?.id
        }
        return identities.map { it.copy(isActive = it.id == chosen) }
    }

    companion object {
        const val LIST_PATH = "rest/v1/rpc/list_my_identities"
        const val IDENTITY_NOT_FOUND_CODE = "identity_not_found"
    }
}
