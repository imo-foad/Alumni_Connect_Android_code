package com.example.alumni_connect_ai_redesign.data.mapper

import com.example.alumni_connect_ai_redesign.data.remote.Iso8601
import com.example.alumni_connect_ai_redesign.data.remote.TransportError
import com.example.alumni_connect_ai_redesign.data.remote.TransportFailure
import com.example.alumni_connect_ai_redesign.data.remote.dto.AccountIdentitiesDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.IdentityDto
import com.example.alumni_connect_ai_redesign.domain.model.AccountIdentities
import com.example.alumni_connect_ai_redesign.domain.model.Identity
import com.example.alumni_connect_ai_redesign.domain.model.IdentityKind

/** التحويل من شكل الشبكة لهويات الحساب. دور غير معروف = فشل تحليل. */
object AccountEntryMapper {

    fun toDomain(dto: IdentityDto): Identity = Identity(
        id = dto.id,
        kind = runCatching { IdentityKind.valueOf(dto.kind) }
            .getOrElse { throw TransportFailure(TransportError.Parse) },
        program = dto.program,
        verifiedAtEpochMillis = dto.verified_at?.let { Iso8601.parseMillis(it) } ?: 0L,
        isActive = dto.is_active,
        avatarInitial = dto.avatar_initial
    )

    fun toDomain(dto: AccountIdentitiesDto): AccountIdentities = AccountIdentities(
        identities = dto.identities.map { toDomain(it) },
        defaultIdentityId = dto.default_identity_id
    )
}
