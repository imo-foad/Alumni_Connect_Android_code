package com.example.alumni_connect_ai_redesign.domain.model

/**
 * بيانات إنشاء الحساب — شاشة ٠٤.
 *
 * [phone] اختياري، فبيتبعت `null` لو المستخدم سابه فاضي (مش نص فاضي).
 * [referralCode] إلزامي زي إطار ٠٤، ولازم يبدأ بـ `SYNTH-`.
 */
data class RegisterRequest(
    val fullName: String,
    val email: String,
    val phone: String?,
    val password: String,
    val referralCode: String,
    /** طلب إعادة إرسال رسالة التأكيد على نفس التسجيل (`resend_confirmation`). */
    val resendConfirmation: Boolean = false
)
