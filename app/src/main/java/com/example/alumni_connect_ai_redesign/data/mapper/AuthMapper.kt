package com.example.alumni_connect_ai_redesign.data.mapper

import com.example.alumni_connect_ai_redesign.data.remote.Iso8601
import com.example.alumni_connect_ai_redesign.data.remote.dto.AuthSessionDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.RemoteIdentityDto
import com.example.alumni_connect_ai_redesign.domain.model.AccountTokens
import com.example.alumni_connect_ai_redesign.domain.model.Identity
import com.example.alumni_connect_ai_redesign.domain.model.IdentityKind
import com.example.alumni_connect_ai_redesign.domain.model.IdentityNote
import com.example.alumni_connect_ai_redesign.domain.model.IdentityPermission

/** التحويل الوحيد من ردود Supabase لنماذج الدومين. */
object AuthMapper {

    /** null لو الرد ناقص توكن الوصول أو توكن التجديد (= رد مش سليم). */
    fun toTokens(dto: AuthSessionDto, nowEpochSeconds: Long): AccountTokens? {
        val access = dto.access_token?.takeIf { it.isNotBlank() } ?: return null
        val refresh = dto.refresh_token?.takeIf { it.isNotBlank() } ?: return null
        val expiresAt = dto.expires_at ?: dto.expires_in?.let { nowEpochSeconds + it }
        return AccountTokens(
            accessToken = access,
            refreshToken = refresh,
            expiresAtEpochSeconds = expiresAt
        )
    }

    /**
     * الهويات الموثّقة بس (VERIFIED) ومن الأنواع اللي السيرفر بيرجّعها
     * (طالب/خريج/هيئة تدريس/شركة/أدمن). أي نوع أو حالة غير معروفة بتتجاهل،
     * ومحدش بيتخمّن دوره من البريد. الهوية isActive = false؛ التفعيل قرار الجهاز.
     */
    fun toIdentities(dtos: List<RemoteIdentityDto>): List<Identity> =
        dtos.filter { it.status == STATUS_VERIFIED }
            .mapNotNull { dto -> kindOf(dto.identity_type)?.let { kind -> toIdentity(kind, dto) } }
            .distinctBy { it.kind }

    private fun kindOf(type: String?): IdentityKind? = when (type) {
        "STUDENT" -> IdentityKind.STUDENT
        "GRADUATE" -> IdentityKind.GRADUATE
        "FACULTY" -> IdentityKind.FACULTY
        "COMPANY" -> IdentityKind.COMPANY
        "ADMIN" -> IdentityKind.ADMIN
        else -> null
    }

    private fun toIdentity(kind: IdentityKind, dto: RemoteIdentityDto): Identity = Identity(
        id = idFor(kind),
        kind = kind,
        // السيرفر ما بيرجّعش البرنامج الدراسي.
        program = "",
        verifiedAtEpochMillis = dto.verified_at?.let { Iso8601.parseMillisOrNull(it) } ?: 0L,
        isActive = false,
        permissions = when (kind) {
            IdentityKind.GRADUATE -> listOf(
                IdentityPermission.VIEW_OPPORTUNITIES,
                IdentityPermission.APPLY,
                IdentityPermission.RECOMMENDATIONS
            )
            IdentityKind.STUDENT -> listOf(
                IdentityPermission.VIEW_OPPORTUNITIES,
                IdentityPermission.TRAINING
            )
            else -> listOf(IdentityPermission.VIEW_OPPORTUNITIES)
        },
        note = if (kind == IdentityKind.STUDENT) IdentityNote.NO_NEW_ACCOUNT else null,
        avatarInitial = when (kind) {
            IdentityKind.GRADUATE -> "خ"
            IdentityKind.STUDENT -> "ط"
            IdentityKind.COMPANY -> "ش"
            IdentityKind.ADMIN -> "أ"
            else -> "م"
        },
        avatarTint = if (kind == IdentityKind.STUDENT) 0xFFE2DACA else null
    )

    fun idFor(kind: IdentityKind): String = "identity-" + kind.name.lowercase()

    private const val STATUS_VERIFIED = "VERIFIED"
}
