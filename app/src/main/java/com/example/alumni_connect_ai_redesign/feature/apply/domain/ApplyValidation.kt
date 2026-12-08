package com.example.alumni_connect_ai_redesign.feature.apply.domain

import com.example.alumni_connect_ai_redesign.domain.model.ApplicationDraft

/** أخطاء التحقق في شاشة التقديم (١٢). */
enum class ApplyFieldError { CV_REQUIRED, NOTE_TOO_LONG, CONSENT_REQUIRED }

/**
 * تحقق شاشة التقديم — دالة نقية بتتختبر على JVM بدون Android.
 *
 * القواعد:
 * - السيرة إلزامية بس لما `requires_cv` مفعّل على الفرصة؛ غير كده اختيارية
 *   زي ما المستند بينص في نص المساعدة.
 * - الملاحظة لحد [NOTE_MAX_LENGTH] حرف.
 * - الإقرار شرط إرسال (المستند بيرسمه محدَّد افتراضياً، والشاشة بتبدأ من غير
 *   تحديد عشان المستخدم يقرأه ويوافق بنفسه).
 */
object ApplyValidation {

    const val NOTE_MAX_LENGTH = 500

    fun validate(draft: ApplicationDraft, requiresCv: Boolean): Set<ApplyFieldError> {
        val errors = mutableSetOf<ApplyFieldError>()

        if (requiresCv && draft.cvDocumentId == null) {
            errors += ApplyFieldError.CV_REQUIRED
        }
        if (draft.note.length > NOTE_MAX_LENGTH) {
            errors += ApplyFieldError.NOTE_TOO_LONG
        }
        if (!draft.consentAccepted) {
            errors += ApplyFieldError.CONSENT_REQUIRED
        }
        return errors
    }
}
