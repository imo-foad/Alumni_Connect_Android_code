package com.example.alumni_connect_ai_redesign.data.remote.dto

import com.example.alumni_connect_ai_redesign.core.json.MiniJson

/** رد `auth/v1/token`. كل الحقول nullable: الـ mapper هو اللي بيحكم على الصلاحية. */
data class AuthSessionDto(
    val access_token: String?,
    val refresh_token: String?,
    val expires_in: Long?,
    val expires_at: Long?,
    /** موجود = لازم finalize-registration قبل حفظ الجلسة. */
    val registration_synthetic_digest: String?
)

/** صف من `rpc/list_my_identities`. مفيش id ولا برنامج ولا is_active من السيرفر. */
data class RemoteIdentityDto(
    val identity_type: String?,
    val status: String?,
    val verification_source: String?,
    val verified_at: String?
)

/** قراءة الـ JSON العام لـ DTOs. بترجّع null لو الشكل مش المتوقع. */
object AuthDtoParser {

    fun session(json: Any?): AuthSessionDto? {
        val root = MiniJson.asObject(json) ?: return null
        val appMetadata = MiniJson.asObject(MiniJson.asObject(root["user"])?.get("app_metadata"))
        return AuthSessionDto(
            access_token = root["access_token"] as? String,
            refresh_token = root["refresh_token"] as? String,
            expires_in = MiniJson.asLong(root["expires_in"]),
            expires_at = MiniJson.asLong(root["expires_at"]),
            registration_synthetic_digest = appMetadata?.get("registration_synthetic_digest") as? String
        )
    }

    fun identities(json: Any?): List<RemoteIdentityDto>? {
        val rows = MiniJson.asList(json) ?: return null
        return rows.map { row ->
            val item = MiniJson.asObject(row) ?: return null
            RemoteIdentityDto(
                identity_type = item["identity_type"] as? String,
                status = item["status"] as? String,
                verification_source = item["verification_source"] as? String,
                verified_at = item["verified_at"] as? String
            )
        }
    }
}
