package com.example.alumni_connect_ai_redesign.feature.admin.domain

import com.example.alumni_connect_ai_redesign.domain.model.AdminReasonLimits
import com.example.alumni_connect_ai_redesign.domain.model.PlatformJobDraft
import com.example.alumni_connect_ai_redesign.domain.model.PlatformJobFieldError
import com.example.alumni_connect_ai_redesign.domain.model.ReasonError
import com.example.alumni_connect_ai_redesign.domain.model.UserIdError

/** تحقق "السبب" بالحدود من [com.example.alumni_connect_ai_redesign.domain.model.AdminReasonLimits]. دوال نقية، والسيرفر بيتحقق تاني. */
object AdminReasonRules {
    fun validate(text: String, min: Int, max: Int = AdminReasonLimits.MAX): ReasonError? {
        val length = text.trim().length
        return when {
            length == 0 -> ReasonError.REQUIRED
            length < min -> ReasonError.TOO_SHORT
            length > max -> ReasonError.TOO_LONG
            else -> null
        }
    }
}

object AdminUserIdRules {
    private val uuid = Regex(
        "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$"
    )

    fun validate(text: String): UserIdError? {
        val id = text.trim()
        return when {
            id.isEmpty() -> UserIdError.REQUIRED
            !uuid.matches(id) -> UserIdError.INVALID
            else -> null
        }
    }
}

/** تحقق وظيفة المنصة: العنوان والوصف إلزاميين. */
object PlatformJobValidation {
    fun validate(draft: PlatformJobDraft): Set<PlatformJobFieldError> {
        val errors = linkedSetOf<PlatformJobFieldError>()
        if (draft.title.isBlank()) errors += PlatformJobFieldError.TITLE_REQUIRED
        if (draft.description.isBlank()) errors += PlatformJobFieldError.DESCRIPTION_REQUIRED
        return errors
    }
}
