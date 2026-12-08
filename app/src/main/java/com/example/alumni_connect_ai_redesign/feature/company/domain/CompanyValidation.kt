package com.example.alumni_connect_ai_redesign.feature.company.domain

import com.example.alumni_connect_ai_redesign.domain.model.CompanyDraft
import com.example.alumni_connect_ai_redesign.domain.model.CompanyFieldError
import com.example.alumni_connect_ai_redesign.domain.model.CompanyOpportunityDraft
import com.example.alumni_connect_ai_redesign.domain.model.CompanyOpportunityFieldError
import com.example.alumni_connect_ai_redesign.domain.model.CompanyRole
import com.example.alumni_connect_ai_redesign.domain.model.DeadlineText
import com.example.alumni_connect_ai_redesign.domain.model.MemberFieldError
import com.example.alumni_connect_ai_redesign.domain.model.NewMemberDraft

/** تحقق نموذج إنشاء شركة (إطار ٤١): الاسم إلزامي والموقع اختياري. دوال نقية. */
object CompanyValidation {

    fun validate(draft: CompanyDraft): Set<CompanyFieldError> {
        val errors = linkedSetOf<CompanyFieldError>()
        if (draft.name.isBlank()) errors += CompanyFieldError.NAME_REQUIRED
        if (isMeaningfulWebsite(draft.website) && !isWebsite(draft.website.trim())) {
            errors += CompanyFieldError.WEBSITE_INVALID
        }
        return errors
    }

    /** الحقل بيبدأ بـ`https://` كتلميح؛ فاضي أو البادئة وحدها = مفيش موقع. */
    fun isMeaningfulWebsite(value: String): Boolean {
        val trimmed = value.trim()
        return trimmed.isNotEmpty() && trimmed != "https://" && trimmed != "http://"
    }

    /** رابط http/https بدومين فيه نقطة ومن غير مسافات. */
    fun isWebsite(value: String): Boolean {
        if (value.any { it.isWhitespace() }) return false
        val host = when {
            value.startsWith("https://") -> value.removePrefix("https://")
            value.startsWith("http://") -> value.removePrefix("http://")
            else -> return false
        }.substringBefore('/')
        return host.contains('.') && !host.startsWith('.') && !host.endsWith('.')
    }
}

/** تحقق إضافة عضو (إطار ٤٣): UUID إلزامي، والدور RECRUITER أو VIEWER. */
object MemberValidation {

    private val uuid = Regex(
        "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$"
    )

    fun validate(draft: NewMemberDraft): Set<MemberFieldError> {
        val errors = linkedSetOf<MemberFieldError>()
        val id = draft.userId.trim()
        if (id.isEmpty()) {
            errors += MemberFieldError.USER_ID_REQUIRED
        } else if (!uuid.matches(id)) {
            errors += MemberFieldError.USER_ID_INVALID
        }
        if (draft.role !in NewMemberDraft.AssignableRoles) {
            errors += MemberFieldError.ROLE_NOT_ASSIGNABLE
        }
        return errors
    }

    fun isOwnerRole(role: CompanyRole): Boolean = role == CompanyRole.OWNER
}

/** تحقق نموذج الفرصة (إطارا ٤٦ و٤٧): العنوان والوصف إلزاميين، والموعد اختياري بصيغة ثابتة. */
object CompanyOpportunityValidation {

    fun validate(draft: CompanyOpportunityDraft): Set<CompanyOpportunityFieldError> {
        val errors = linkedSetOf<CompanyOpportunityFieldError>()
        if (draft.title.isBlank()) errors += CompanyOpportunityFieldError.TITLE_REQUIRED
        if (draft.description.isBlank()) errors += CompanyOpportunityFieldError.DESCRIPTION_REQUIRED
        if (draft.deadlineText.isNotBlank() && DeadlineText.parse(draft.deadlineText) == null) {
            errors += CompanyOpportunityFieldError.DEADLINE_INVALID
        }
        return errors
    }
}
