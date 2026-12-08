package com.example.alumni_connect_ai_redesign.data.remote.dto

/** هوية في الشبكة. `kind` هو حقل الدور: GRADUATE / STUDENT / FACULTY / COMPANY / ADMIN. */
data class IdentityDto(
    val id: String,
    val kind: String,
    val program: String,
    val verified_at: String?,
    val is_active: Boolean,
    val avatar_initial: String
)

/** رد `get_my_identities`: هويات الحساب و`default_identity_id`. */
data class AccountIdentitiesDto(
    val identities: List<IdentityDto>,
    val default_identity_id: String?
)
