package com.example.alumni_connect_ai_redesign.domain.model

/**
 * حالة تأكيد البريد — شاشتا ٠٥ (بانتظار) و٠٦ (مؤكَّد) في التصميم.
 *
 * الحالة دي بتيجي من الخادم، مش من الشاشة: الشاشة بتسأل وبتعرض اللي يرجع.
 */
enum class EmailVerificationStatus {
    /** اتبعت البريد ولسه محدش فتح الرابط. */
    PENDING,

    /** البريد اتأكد، والحساب اتفعّل. */
    CONFIRMED
}

/**
 * نتيجة فحص تأكيد البريد.
 *
 * [confirmedAtEpochMillis] بيكون `null` في حالة [EmailVerificationStatus.PENDING]،
 * ووقت التأكيد الحقيقي في حالة التأكيد — الشاشة هي اللي بتنسّقه للعرض.
 */
data class EmailVerification(
    val email: String,
    val status: EmailVerificationStatus,
    val confirmedAtEpochMillis: Long? = null
)

/**
 * نتيجة طلب إعادة إرسال رسالة التأكيد.
 *
 * [retryAfterSeconds] هي المهلة اللي حددها الخادم قبل المحاولة الجاية
 * (نفس فكرة `retry_after_seconds` في التصميم)، و[attemptsLeft] المحاولات
 * المتبقية من الحد الأقصى.
 */
data class ResendOutcome(
    val retryAfterSeconds: Int,
    /**
     * المحاولات المتبقية لو الخادم بيعدّها بنفسه. `null` معناها إن الشاشة
     * بتعدّها محلياً (دالة register ما بترجّعش عدد المحاولات).
     */
    val attemptsLeft: Int? = null
)
